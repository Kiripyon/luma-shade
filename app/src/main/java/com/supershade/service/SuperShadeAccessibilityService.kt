package com.supershade.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.supershade.settings.ShadeSettings
import com.supershade.shizuku.StatusBarGovernor
import com.supershade.viewmodel.ShadeViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/**
 * Privileged accessibility service that intercepts the system status bar / notification
 * panel and seamlessly presents SuperShade.
 *
 * It combines:
 * 1. A top [WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY] touch capture strip.
 *    Because TYPE_ACCESSIBILITY_OVERLAY sits at window layer ~33 (above TYPE_STATUS_BAR
 *    layer ~28), swipes down on the status bar are captured before SystemUI sees them.
 * 2. Window state monitoring to immediately dismiss any system shade expansions that
 *    originate from launcher swipe-down gestures, home-screen widgets, or hardware keys.
 */
class SuperShadeAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: SuperShadeAccessibilityService? = null
            private set

        fun isRunning(): Boolean = instance != null

        /** A game is on screen, so the swipe strips shrink to leave its top buttons tappable. */
        val gameInFront = kotlinx.coroutines.flow.MutableStateFlow(false)

        /** Height of the strips over a game: just the screen's edge. */
        const val GAME_STRIP_DP = 6
    }

    private val governor: StatusBarGovernor by inject()
    private val shadeViewModel: ShadeViewModel by inject()
    private val settings: ShadeSettings by inject()
    private val shadeWindowManager: com.supershade.overlay.ShadeWindowManager by inject()
    private val headsUpOverlay: HeadsUpOverlay by inject()
    private val notificationRepo: com.supershade.domain.notification.NotificationRepository by inject()
    private val brightnessRepo: com.supershade.domain.brightness.BrightnessRepository by inject()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val motion: com.supershade.overlay.ShadeMotionController by inject()

    /** Packages that host the home screen / Recents (resolved at connect time, not hard-coded only). */
    private var homePackages: Set<String> = setOf("com.google.android.apps.nexuslauncher", "com.android.launcher3")

    private var windowManager: WindowManager? = null
    private var touchCaptureView: View? = null
    private var touchCaptureParams: WindowManager.LayoutParams? = null

    private var stripFullHeightPx = 0
    private var stripBarOnlyHeightPx = 0

    /**
     * While a pop-up is showing, shrink the strip to the status bar itself: the pop-up sits
     * just below it and stays tappable, and a swipe from the status bar still opens the shade.
     * (Switching the strip off instead blocked the shade for as long as an alarm pop-up stayed.)
     */
    private fun updateStripHeight() {
        val v = touchCaptureView ?: return
        val p = touchCaptureParams ?: return
        if (stripFullHeightPx <= 0 || stripBarOnlyHeightPx <= 0) return
        val h = when {
            gameInFront.value -> (GAME_STRIP_DP * resources.displayMetrics.density).toInt()
            PopupVisibility.showing.value -> stripBarOnlyHeightPx
            else -> stripFullHeightPx
        }
        if (p.height == h) return
        p.height = h
        runCatching { (getSystemService(WINDOW_SERVICE) as WindowManager).updateViewLayout(v, p) }
    }
    @Volatile private var isSuperShadeActive = false
    @Volatile private var isBlockingSystemShade = false
    @Volatile private var currentSplitGestureMode = com.supershade.settings.SplitGestureMode.SEPARATE_70_30
    /** Epoch-ms of the last time Luma Shade was opened via TYPE_WINDOWS_CHANGED; used to debounce false triggers. */
    @Volatile private var lastShadeOpenTimeMs = 0L

    override fun onServiceConnected() {
        PopupVisibility.showing.onEach { updateStripHeight() }.launchIn(scope)
        scope.launch { watchForGames() }
        super.onServiceConnected()
        instance = this
        android.util.Log.i("SuperShadeA11y", "onServiceConnected: initializing settings observer")

        // Observe isOpen state from ViewModel so opening shade from gesture or system intercept
        // immediately presents the overlay window.
        shadeViewModel.state
            .map { it.isOpen }
            .distinctUntilChanged()
            .onEach { isOpen ->
                if (isOpen) shadeWindowManager.show() else shadeWindowManager.hide()
            }
            .launchIn(scope)

        // Notification pop-ups are handled (and gated by a setting) in ShadeService only.

        combine(settings.isActive, settings.blockSystemShade) { active, block ->
            active to block
        }
            .distinctUntilChanged()
            .onEach { (active, block) ->
                isSuperShadeActive = active
                isBlockingSystemShade = active && block
                if (active) {
                    attachAccessibilityTouchCapture()
                    if (block) {
                        governor.disableExpansion()
                    } else {
                        governor.enableExpansion()
                    }
                } else {
                    detachAccessibilityTouchCapture()
                    governor.restoreSystemStatusBar()
                }
            }
            .launchIn(scope)

        settings.splitGestureMode
            .distinctUntilChanged()
            .onEach { mode ->
                currentSplitGestureMode = mode
            }
            .launchIn(scope)

        homePackages = homePackages + resolveHomePackages()

        // This capture window sits above the shade. Hide it while the shade is settled open
        // so it never eats touches on the shade's header; it comes back as soon as the
        // shade starts closing (and is never hidden mid-drag, which would cancel the touch).
        androidx.compose.runtime.snapshotFlow {
            motion.phase == com.supershade.overlay.ShadePhase.OPEN ||
                motion.phase == com.supershade.overlay.ShadePhase.OPENING
        }
            .distinctUntilChanged()
            .onEach { shadeOpen ->
                touchCaptureView?.visibility = if (shadeOpen) View.INVISIBLE else View.VISIBLE
                com.supershade.diagnostics.ShadeDiagnostics.setStatus("a11y_strip_visible", (!shadeOpen).toString())
            }
            .launchIn(scope)
    }

    private fun resolveHomePackages(): Set<String> = try {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { it.activityInfo?.packageName }
            .filter { it != packageName }
            .toSet()
    } catch (_: Exception) { emptySet() }


    private fun attachAccessibilityTouchCapture() {
        if (touchCaptureView != null) return

        val wm = getSystemService(WindowManager::class.java) ?: return
        windowManager = wm

        val statusBarHeightPx = run {
            val extra = (20 * resources.displayMetrics.density).toInt()
            stripBarOnlyHeightPx = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    val insets = wm.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(
                        android.view.WindowInsets.Type.statusBars()
                    )
                    val top = insets?.top ?: 0
                    if (top > 0) { stripBarOnlyHeightPx = top; return@run top + extra }
                } catch (_: Throwable) {}
            }
            val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
            val h = if (resId > 0) resources.getDimensionPixelSize(resId) else 0
            val bar = h.coerceAtLeast((28 * resources.displayMetrics.density).toInt())
            stripBarOnlyHeightPx = bar
            bar + extra
        }
        stripFullHeightPx = statusBarHeightPx

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            statusBarHeightPx,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
            // Since Android 11 a window is laid out *inside* the system bars unless it opts out,
            // which put this strip just below the status bar — swipes starting on the status bar
            // never reached it. It must cover the status bar itself.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
                fitInsetsSides = 0
                isFitInsetsIgnoringVisibility = true
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
            title = "LumaShadeA11yGestureStrip"
        }

        val tracker = com.supershade.overlay.ShadeDragTracker(
            context = this,
            motion = motion,
            splitGestureMode = { currentSplitGestureMode },
            onBrightnessSwipe = { level -> scope.launch(Dispatchers.IO) { brightnessRepo.set(level) } },
            openOnSystemCancel = true,
            onSystemTakeover = { chaseSystemShade("takeover") },
        )
        val view = View(this).apply {
            setOnTouchListener(tracker)
            val m = motion.phase
            visibility = if (m == com.supershade.overlay.ShadePhase.OPEN) View.INVISIBLE else View.VISIBLE
        }

        touchCaptureView = view
        touchCaptureParams = params
        try {
            wm.addView(view, params)
            android.util.Log.i("SuperShadeA11y", "TYPE_ACCESSIBILITY_OVERLAY touch window added successfully at height $statusBarHeightPx px")
            com.supershade.diagnostics.ShadeDiagnostics.event("a11y_strip", "attached height=$statusBarHeightPx")
            com.supershade.diagnostics.ShadeDiagnostics.setStatus("a11y_service", "connected")
            updateStripHeight() // re-attached on rotation, possibly with a game on screen
            view.post {
                val loc = IntArray(2); view.getLocationOnScreen(loc)
                com.supershade.diagnostics.ShadeDiagnostics.setStatus(
                    "a11y_strip", "attached top=${loc[1]}px height=${view.height}px (status bar should start at 0)")
            }
        } catch (e: Exception) {
            android.util.Log.e("SuperShadeA11y", "Failed to add TYPE_ACCESSIBILITY_OVERLAY window", e)
        }
    }

    private fun detachAccessibilityTouchCapture() {
        touchCaptureView?.let { view ->
            try {
                if (view.isAttachedToWindow) {
                    windowManager?.removeViewImmediate(view)
                }
            } catch (t: Throwable) {
                android.util.Log.w("SuperShadeA11y", "Error removing touch window", t)
            }
        }
        touchCaptureView = null
        com.supershade.diagnostics.ShadeDiagnostics.setStatus("a11y_strip", "detached")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isSuperShadeActive || event == null) return
        noteFrontApp(event)

        when (event.eventType) {
            // Real system shade expansion updates the window list.
            // Guard: require isActive + layer >= 3 to avoid false positives from transient UI.
            // Debounce: skip re-triggers within 2 s of a previous open.
            AccessibilityEvent.TYPE_WINDOWS_CHANGED -> {
                // With the system shade allowed, a swipe from the top opens Luma (on takeover)
                // AND starts Android's own shade above it: keep closing Android's.
                if (!isBlockingSystemShade && isSuperShadeActive && recentTopSwipe() && systemShadeVisible()) {
                    chaseSystemShade("windows_changed")
                }
                if (shadeViewModel.state.value.isOpen) return
                // Debounce: don't re-trigger if we just opened within 2 s
                val now = System.currentTimeMillis()
                if (now - lastShadeOpenTimeMs < 2000L) return
                try {
                    val windowList = try { windows } catch (t: Throwable) { null } ?: emptyList()
                    val isSystemShadeVisible = windowList.any { w ->
                        try {
                            w.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM &&
                                w.title?.toString() == "NotificationShade" &&
                                w.layer >= 2
                        } catch (t: Throwable) { false }
                    }
                    // Heads-up pop-ups are drawn in the same system window. Only treat it as
                    // the system shade when the user just swiped down from the status bar.
                    val sinceStripTouch = android.os.SystemClock.uptimeMillis() -
                        com.supershade.overlay.ShadeDragTracker.lastTopStripDownMs
                    val userPulled = sinceStripTouch in 0..1500
                    if (isSystemShadeVisible && userPulled) {
                        lastShadeOpenTimeMs = now
                        android.util.Log.d("SuperShadeA11y", "Intercepted native NotificationShade window expansion")
                        scope.launch { governor.runShell("cmd", "statusbar", "collapse") }
                        openSuperShade(expandQs = false)
                    }
                } catch (t: Throwable) {}
            }

            // Strictly filter TYPE_WINDOW_STATE_CHANGED to genuine shade controllers
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                val pkg = event.packageName?.toString().orEmpty()
                val cls = event.className?.toString().orEmpty()

                // Pixel Launcher/Recents may announce navigation without a hardware key event.
                // Only a settled-open shade reacts, and only to the launcher's own home/recents
                // activities: showing the shade over the home screen can itself make the
                // launcher announce a window change, which must not close it again.
                val isHomeOrRecents = cls.contains("Launcher", ignoreCase = true) ||
                    cls.contains("Recents", ignoreCase = true) || cls.contains("Overview", ignoreCase = true) ||
                    cls.contains("Home", ignoreCase = true)
                // Any other app coming to the front closes the shade (opened from a pop-up,
                // a notification, an alarm…). Activities only: system UI, keyboards and our
                // own windows are ignored, as is the app that was in front when it opened.
                val isActivity = cls.endsWith("Activity") || cls.contains(".activity.", ignoreCase = true) ||
                    cls.contains("Activity\$")
                if (motion.phase != com.supershade.overlay.ShadePhase.OPEN) {
                    if (isActivity && pkg.isNotEmpty() && pkg !in ignoredForegroundPackages()) foregroundPkgAtOpen = pkg
                } else if (isActivity && pkg.isNotEmpty() && pkg != foregroundPkgAtOpen &&
                    pkg !in ignoredForegroundPackages() && pkg !in homePackages) {
                    com.supershade.diagnostics.ShadeDiagnostics.event("app_opened", "closing shade")
                    foregroundPkgAtOpen = pkg
                    motion.dismiss(com.supershade.overlay.DismissReason.PROGRAMMATIC)
                    return
                }
                if (motion.phase == com.supershade.overlay.ShadePhase.OPEN && pkg in homePackages && isHomeOrRecents) {
                    val recents = cls.contains("Recents", ignoreCase = true) || cls.contains("Overview", ignoreCase = true)
                    motion.dismiss(
                        if (recents) com.supershade.overlay.DismissReason.RECENTS
                        else com.supershade.overlay.DismissReason.HOME
                    )
                    return
                }
                if (pkg != "com.android.systemui") return

                // Explicitly ignore volume panels, heads up, edge panels, keyguard, clipboard, toasts
                if (cls.contains("Volume", ignoreCase = true) ||
                    cls.contains("HeadsUp", ignoreCase = true) ||
                    cls.contains("Keyguard", ignoreCase = true) ||
                    cls.contains("Edge", ignoreCase = true) ||
                    cls.contains("Clipboard", ignoreCase = true) ||
                    cls.contains("NavigationBar", ignoreCase = true) ||
                    cls.contains("Biometric", ignoreCase = true) ||
                    cls.contains("Toast", ignoreCase = true)
                ) {
                    return
                }

                val isExactShadeController = cls == "com.android.systemui.shade.NotificationShadeWindowView" ||
                    cls == "com.android.systemui.shade.SecNotificationShadeWindowView" ||
                    cls == "com.android.systemui.shade.NotificationPanelViewController" ||
                    cls == "com.android.systemui.shade.SecNotificationPanelViewController"

                // With the system shade allowed, this window also hosts heads-up pop-ups: only
                // react right after a swipe from the status bar.
                val recentTopSwipe = (android.os.SystemClock.uptimeMillis() -
                    com.supershade.overlay.ShadeDragTracker.lastTopStripDownMs) in 0..1500
                if (isExactShadeController && !shadeViewModel.state.value.isOpen &&
                    (isBlockingSystemShade || recentTopSwipe)) {
                    android.util.Log.d("SuperShadeA11y", "Intercepted exact shade controller: $cls")
                    openSuperShade(expandQs = false)
                }
            }

            // Fallback for Good Lock One Hand Operation+ (com.samsung.android.sidegesturepad).
            // OHO+ may dispatch a view-click or gesture-detection event in the sidegesturepad
            // process before the window list changes, giving us an earlier intercept point.
            AccessibilityEvent.TYPE_VIEW_CLICKED, AccessibilityEvent.TYPE_GESTURE_DETECTION_START -> {
                val pkg = event.packageName?.toString().orEmpty()
                if (pkg == "com.samsung.android.sidegesturepad" && !shadeViewModel.state.value.isOpen) {
                    android.util.Log.d("SuperShadeA11y", "OHO+ gesture/click event intercepted from $pkg")
                    openSuperShade(expandQs = false)
                }
            }
        }
    }

    /**
     * Whether Android currently routes keys to the shade window. Asks the window manager (via
     * the interactive-windows list) instead of the view's cached focus flag, which lags behind:
     * after a status-bar swipe Android's own pull-down can keep focus for a moment after it
     * has collapsed, and Back then went to it while the shade stayed open.
     */
    private fun shadeHoldsSystemFocus(): Boolean {
        val focused = runCatching { windows.firstOrNull { it.isFocused } }.getOrNull()
            ?: return shadeWindowManager.hasInputFocus()
        val title = focused.title?.toString() ?: return shadeWindowManager.hasInputFocus()
        return title == "LumaShade"
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (!isSuperShadeActive || event == null) return super.onKeyEvent(event)
        val keyCode = event.keyCode

        // Close Luma Shade when Home or App Switch is pressed while shade is open
        if (motion.isVisible) {
            if (keyCode == KeyEvent.KEYCODE_HOME || keyCode == KeyEvent.KEYCODE_APP_SWITCH) {
                // React on key-down so the panel starts leaving as the system navigates.
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    motion.dismiss(
                        if (keyCode == KeyEvent.KEYCODE_HOME) com.supershade.overlay.DismissReason.HOME
                        else com.supershade.overlay.DismissReason.RECENTS
                    )
                }
                // Let Android complete the actual navigation as well.
                return false
            }
            // Back while the shade is showing but doesn't have focus (e.g. Android's own
            // pull-down briefly took it after a status-bar swipe): close the shade here. When
            // the shade has focus it handles Back itself (closing edit mode etc. first).
            if (keyCode == KeyEvent.KEYCODE_BACK) {
                val shadeFocused = shadeHoldsSystemFocus()
                if (event.action == KeyEvent.ACTION_UP) {
                    com.supershade.diagnostics.ShadeDiagnostics.event(
                        "a11y_back", "shade_focused=$shadeFocused canceled=${event.isCanceled}",
                    )
                }
                if (!shadeFocused) {
                    if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                        motion.dismiss(com.supershade.overlay.DismissReason.BACK)
                    }
                    return true
                }
            }
        }

        // Samsung Good Lock One Hand Operation+ and Knox inject keycodes:
        // - 1003: Samsung One UI SEM_KEYCODE_EXPAND_NOTI_PANEL
        // - 1004: Samsung One UI SEM_KEYCODE_EXPAND_QUICK_PANEL
        // - 83:   KeyEvent.KEYCODE_NOTIFICATION (Stock AOSP notification panel key)
        // - 217:  KEYCODE_MEDIA_CLOSE — used by some OHO+ variants on One UI 8
        // - 0 w/ scanCode 766: Samsung custom scan code for notification panel (some OHO+ builds)
        if (keyCode == 1003 || keyCode == 83 || keyCode == 217 ||
            (keyCode == 0 && event.scanCode == 766)) {
            if (event.action == KeyEvent.ACTION_UP) {
                android.util.Log.d("SuperShadeA11y", "Intercepted notification panel keyevent (keyCode=$keyCode scanCode=${event.scanCode}) from Good Lock / System")
                openSuperShade(expandQs = false)
            }
            return true
        } else if (keyCode == 1004) {
            if (event.action == KeyEvent.ACTION_UP) {
                android.util.Log.d("SuperShadeA11y", "Intercepted quick panel keyevent ($keyCode) from Good Lock / System")
                openSuperShade(expandQs = true)
            }
            return true
        }

        return super.onKeyEvent(event)
    }

    @Suppress("DEPRECATION")
    override fun onGesture(gestureId: Int): Boolean {
        if (shadeViewModel.state.value.isOpen) {
            when (gestureId) {
                GESTURE_SWIPE_UP,
                GESTURE_SWIPE_UP_AND_LEFT,
                GESTURE_SWIPE_UP_AND_RIGHT -> {
                    motion.dismiss(com.supershade.overlay.DismissReason.SWIPE)
                    return true
                }
            }
        }
        return super.onGesture(gestureId)
    }

    private fun openSuperShade(expandQs: Boolean = false) {
        // Collapse native system panel via Shizuku without injecting synthetic BACK keycodes
        scope.launch {
            governor.collapse()
        }

        val intent = Intent(this, ShadeService::class.java).apply {
            action = ShadeService.ACTION_OPEN_SHADE
            putExtra(ShadeService.EXTRA_EXPAND_QS, expandQs)
        }
        try {
            startForegroundService(intent)
        } catch (_: Exception) {
            try { startService(intent) } catch (_: Exception) {}
        }
        shadeViewModel.open(expandQs)
        shadeWindowManager.show(expandQs)
    }

    @Volatile private var foregroundPkgAtOpen: String? = null

    private val frontApp = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    /** The app last seen coming to the front, from event names alone (no window content is read). */
    var frontAppPackage: String?
        get() = frontApp.value
        private set(value) { frontApp.value = value }

    private suspend fun watchForGames() {
        frontApp.map { isGame(it) }.distinctUntilChanged().collectLatest { game ->
            gameInFront.value = game
            com.supershade.diagnostics.ShadeDiagnostics.setStatus("game_in_front", game.toString())
            updateStripHeight()
            // Leaving a game doesn't always send an event, so keep checking while one is up.
            while (game) {
                kotlinx.coroutines.delay(2_000L)
                governor.resumedPackage()?.let { frontAppPackage = it }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun isGame(pkg: String?): Boolean {
        if (pkg == null) return false
        val info = runCatching { packageManager.getApplicationInfo(pkg, 0) }.getOrNull() ?: return false
        return info.category == android.content.pm.ApplicationInfo.CATEGORY_GAME ||
            info.flags and android.content.pm.ApplicationInfo.FLAG_IS_GAME != 0
    }

    /** Home or Recents: whatever was in front no longer is, even if no event says so. */
    fun forgetFrontApp() {
        frontAppPackage = null
    }

    private fun noteFrontApp(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString()?.takeIf { it.isNotEmpty() } ?: return
        // Our own shade and pop-ups don't count, but Luma's settings screen does.
        val ownScreen = pkg == packageName && event.className?.toString()?.endsWith("Activity") == true
        if (ownScreen || pkg == "com.android.permissioncontroller" || pkg !in ignoredForegroundPackages()) {
            frontAppPackage = pkg
        }
    }
    private var imePackages: Set<String>? = null

    private fun ignoredForegroundPackages(): Set<String> {
        val ime = imePackages ?: runCatching {
            getSystemService(android.view.inputmethod.InputMethodManager::class.java)
                ?.inputMethodList?.map { it.packageName }?.toSet()
        }.getOrNull().orEmpty().also { imePackages = it }
        return ime + setOf(packageName, "com.android.systemui", "android", "com.android.permissioncontroller")
    }

    private fun recentTopSwipe(): Boolean =
        (android.os.SystemClock.uptimeMillis() - com.supershade.overlay.ShadeDragTracker.lastTopStripDownMs) in 0..1500

    private fun systemShadeVisible(): Boolean = try {
        (windows ?: emptyList()).any { w ->
            w.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM &&
                w.title?.toString() == "NotificationShade"
        }
    } catch (_: Throwable) { false }

    private var chaseJob: kotlinx.coroutines.Job? = null

    /**
     * Close Android's own pull-down after a swipe from the status bar while it isn't blocked.
     * The system keeps its shade under the finger until release, so collapse is repeated for a
     * short window (~2 s) — only after a top swipe, never otherwise (heads-up pop-ups live in
     * the same system window and must be left alone).
     */
    private fun chaseSystemShade(reason: String) {
        // The block only works through Shizuku; without it Android's shade still comes down.
        val reallyBlocked = isBlockingSystemShade && runCatching { rikka.shizuku.Shizuku.pingBinder() }.getOrDefault(false)
        if (!isSuperShadeActive) return
        // Even when expansion is blocked, Android still grabs the swipe and leaves part of its
        // pull-down on top of Luma (seen on a Pixel 11 Pro Fold: the shade's backdrop blur wasn't
        // drawn, and Back didn't reach Luma, until the panel was touched). So always collapse it
        // after a takeover; a few tries are enough when it can't actually expand.
        if (reallyBlocked && reason != "takeover") return
        if (reallyBlocked) {
            // Once Luma has settled open (finger up, so Android can't pull its own shade down
            // under it), clear the half-alive system pull-down properly.
            scope.launch {
                val settled = kotlinx.coroutines.withTimeoutOrNull(3000) {
                    androidx.compose.runtime.snapshotFlow { motion.phase }
                        .first { it == com.supershade.overlay.ShadePhase.OPEN || it == com.supershade.overlay.ShadePhase.HIDDEN }
                }
                if (settled == com.supershade.overlay.ShadePhase.OPEN) {
                    val ok = withContext(Dispatchers.IO) { governor.releaseLingeringSystemShade() }
                    com.supershade.diagnostics.ShadeDiagnostics.event("system_shade_release", "ok=$ok")
                }
            }
        }
        if (chaseJob?.isActive == true) return
        com.supershade.diagnostics.ShadeDiagnostics.event("system_shade_chase", "$reason blocked=$reallyBlocked")
        val tries = if (reallyBlocked) 4 else 14
        chaseJob = scope.launch {
            var collapses = 0
            repeat(tries) {
                if (rikka.shizuku.Shizuku.pingBinder()) {
                    withContext(Dispatchers.IO) { governor.collapse() }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    // Without Shizuku: the accessibility action that closes the notification
                    // shade (collapses the panel; it isn't a Back press).
                    performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
                } else {
                    return@launch
                }
                collapses++
                kotlinx.coroutines.delay(150)
            }
            com.supershade.diagnostics.ShadeDiagnostics.event("system_shade_chase",
                "done collapses=$collapses still_visible=${systemShadeVisible()}")
        }
    }

    fun dismissSystemShade(): Boolean {
        // Never trigger system dismiss actions if Luma Shade is already open or showing,
        // as Android global actions can route KEYCODE_BACK directly into our overlay window.
        if (shadeViewModel.state.value.isOpen || shadeWindowManager.isShowing()) {
            scope.launch { governor.collapse() }
            return true
        }
        val result = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
        scope.launch { governor.collapse() }
        return result
    }

    /**
     * Called by [ShadeOpenReceiver] when an external broadcast (Good Lock,
     * Tasker, Bixby, ADB, etc.) requests Luma Shade to open.
     */
    fun openSuperShadeFromReceiver(expandQs: Boolean = false) {
        if (!isSuperShadeActive) return
        if (shadeViewModel.state.value.isOpen) return
        openSuperShade(expandQs)
    }

    override fun onInterrupt() {}

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        if (isSuperShadeActive) {
            detachAccessibilityTouchCapture()
            attachAccessibilityTouchCapture()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        detachAccessibilityTouchCapture()
        gameInFront.value = false
        shadeWindowManager.hide()
        governor.restoreSystemStatusBarBlocking()
        scope.cancel()
        instance = null
    }
}

