package com.supershade.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.SystemClock
import android.os.Trace
import android.view.Display
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowInsets
import android.view.WindowManager
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.setViewTreeOnBackPressedDispatcherOwner
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.getSystemService
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.supershade.settings.MotionProfile
import com.supershade.settings.ShadeSettings
import com.supershade.ui.shade.ShadeRoot
import com.supershade.ui.theme.BackdropTheme
import com.supershade.viewmodel.ShadeViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Owns the full-screen [WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY] window that
 * renders [ShadeRoot].
 *
 * The window and its composition are created once and then kept: closing the shade hides
 * the root view (a hidden window gets no input, no surface and no refresh-rate vote) and
 * moves the lifecycle to CREATED so flows stop collecting and nothing recomposes while
 * hidden. Opening only flips visibility and resumes the lifecycle, so there is no cold
 * start on swipe. The lifecycle is never DESTROYED except in [destroy] (or when the user
 * turns preloading off), which is the only state a LifecycleRegistry cannot leave.
 *
 * All motion goes through [ShadeMotionController]; [show] and [hide] are thin wrappers
 * kept for existing callers.
 */

/**
 * Highest blur radius Luma asks for. On a Pixel (Block system shade on) Android drew no blur at
 * 100 or more (the screen showed through unblurred) while 75 and below worked, so every style
 * is capped here; the heavier styles get their weight from the glass tint instead.
 */
private const val MAX_BLUR_RADIUS = 80

/** Repaint interval for the blur keep-alive while the shade is open (about 10 frames a second). */
private const val BLUR_KEEPALIVE_MS = 100L

private val OVERLAY_HIDING_PACKAGES = setOf(
    "com.android.settings",
    "com.android.permissioncontroller",
    "com.google.android.permissioncontroller",
)

class ShadeWindowManager(
    private val context: Context,
    private val viewModel: ShadeViewModel,
    private val governor: com.supershade.shizuku.StatusBarGovernor? = null,
    private val haptics: com.supershade.haptics.SuperHaptics? = null,
    private val motion: ShadeMotionController,
    private val settings: ShadeSettings? = null,
) : ShadeMotionController.Host {

    private val appWindowManager: WindowManager = context.getSystemService()!!
    /** The window manager the current window was added with (the accessibility one over Settings). */
    private var windowManager: WindowManager = appWindowManager
    private var trusted = false
    private var overlayView: ComposeView? = null
    private var statusBarBlockerView: View? = null
    private var blockerParams: WindowManager.LayoutParams? = null
    private var lifecycleOwner: ShadeLifecycleOwner? = null
    private var visible = false
    private var hadFocusSinceShow = false
    private var showUptimeMs = 0L
    private var profile = MotionProfile()
    private var backdrop: BackdropTheme = BackdropTheme.FROSTED_GLASS
    private var backdropOpacity = 0.78f
    private var darkGlass = false
    private var appliedBlurRadius = -1
    private var prewarmed = false
    private var removingWindow = false
    private var stopFrameTracking: (() -> Unit)? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        title = "LumaShade"
        // Reply fields inside the shade: let the IME resize the content instead of covering it.
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
    }

    /** What the window fits by default, restored after an accessibility window. */
    private val defaultFitTypes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) params.fitInsetsTypes else 0

    private val focusListener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
        if (hasFocus) {
            hadFocusSinceShow = true
        } else if (hadFocusSinceShow && motion.phase == ShadePhase.OPEN) {
            // Another window (system shade, keyguard, a system dialog) took input focus.
            // Right after a swipe from the status bar that's Android's own pull-down coming down
            // (when it isn't blocked) — it gets closed for us, so stay open.
            val sinceTopSwipe = android.os.SystemClock.uptimeMillis() - ShadeDragTracker.lastTopStripDownMs
            if (sinceTopSwipe in 0..2500) {
                com.supershade.diagnostics.ShadeDiagnostics.event("focus_lost_ignored", "system shade after top swipe")
            } else {
                motion.dismiss(DismissReason.FOCUS_LOST)
            }
        }
    }

    init {
        motion.host = this
        CrossWindowBlur.start(context)
        // Follow Android switching window blur off/on, instead of only checking when opening.
        scope.launch {
            CrossWindowBlur.enabled.collect {
                appliedBlurRadius = -1
                updateBlur()
            }
        }
        scope.launch {
            viewModel.state
                .map { Triple(it.backdropTheme, it.backdropOpacity, it.theme is com.supershade.ui.theme.ShadeTheme.Glass.Dark) }
                .distinctUntilChanged()
                .collect { (b, o, dark) ->
                    darkGlass = dark
                    backdrop = b
                    backdropOpacity = o
                    updateBlur()
                }
        }
        settings?.let { s ->
            scope.launch {
                s.hapticsEnabled.distinctUntilChanged().collect { haptics?.enabled = it }
            }
            scope.launch {
                s.motionProfile.distinctUntilChanged().collect { p ->
                    val preloadChanged = p.preloadOverlay != profile.preloadOverlay
                    profile = p
                    motion.profile = p
                    updateBlur()
                    if (preloadChanged && !visible) {
                        if (p.preloadOverlay) preload() else destroyWindow()
                    }
                }
            }
        }
        // Blur follows the panel in a few coarse steps; each step is one window update,
        // so the number of window-manager round trips per gesture stays small.
        scope.launch {
            snapshotFlow { blurFractionFor(motion.progress, motion.phase) }
                .distinctUntilChanged()
                .collect { updateBlur() }
        }
        // Each time the shade settles open, apply the blur again. On a real phone the blur set
        // while the window was appearing never reached the screen: the shade sat open and sharp
        // until the panel was nudged (which changed the radius again), so every style but
        // Opaque looked broken. Re-applying a changed value forces Android to take it.
        scope.launch {
            snapshotFlow { motion.phase }
                .distinctUntilChanged()
                .collect { phase -> if (phase == ShadePhase.OPEN) reassertBlur() }
        }
    }

    // ---------------------------------------------------------------------------
    // Public API
    // ---------------------------------------------------------------------------

    /** Present the shade with an animation (no-op while a drag owns the motion). */
    fun show(expandQs: Boolean = false) {
        if (!viewModel.state.value.isOpen) viewModel.open(expandQs)
        motion.animateOpen()
    }

    /** Request a dismissal through the single coordinator. */
    fun hide() {
        motion.dismiss(DismissReason.PROGRAMMATIC)
    }

    fun isShowing(): Boolean = visible

    /** Whether the shade's window currently has input focus (and so receives Back itself). */
    fun hasInputFocus(): Boolean = overlayView?.hasWindowFocus() == true

    /** Build the window and composition ahead of the first swipe. Safe to call repeatedly. */
    fun preload() {
        if (!profile.preloadOverlay) return
        ensureAttached()
    }

    /** Tear everything down (service destroyed). */
    fun destroy() {
        motion.dismiss(DismissReason.PROGRAMMATIC, animate = false)
        destroyWindow()
    }

    /** Display size/fold state changed: refresh sizes that are not driven by layout. */
    fun onConfigurationChanged() {
        if (visible) {
            applyRefreshRate()
            updateBlockerHeight()
        }
        // The Settings-screen window has a fixed size, so it must be re-measured on rotation.
        if (trusted && overlayView != null) {
            if (!visible) destroyWindow()
            else if (needsTrustedWindow()) { configureWindowType(); relayout() }
        }
    }

    // ---------------------------------------------------------------------------
    // ShadeMotionController.Host
    // ---------------------------------------------------------------------------

    override fun prewarm() {
        if (visible || prewarmed) return
        // Never create windows on touch-down; only resume an already-built (preloaded) UI.
        if (overlayView == null) return
        prewarmed = true
        // RESUMED while still INVISIBLE: pending recompositions run now, inside the touch
        // slop, instead of on the first visible frame. Nothing is drawn or shown.
        lifecycleOwner?.resume()
        com.supershade.diagnostics.ShadeDiagnostics.event("overlay", "prewarm")
    }

    override fun cooldown() {
        if (visible || !prewarmed) return
        prewarmed = false
        lifecycleOwner?.suspend()
    }

    override fun ensureVisible() {
        if (visible) return
        Trace.beginSection("LumaShade:ensureVisible")
        // Rebuild if the app underneath needs the other kind of window.
        if (overlayView != null && trusted != needsTrustedWindow()) destroyWindow()
        val view = ensureAttached() ?: run { Trace.endSection(); return }
        visible = true
        prewarmed = false
        hadFocusSinceShow = false
        showUptimeMs = SystemClock.uptimeMillis()
        lifecycleOwner?.resume()
        applyRefreshRate()
        haptics?.attachHost(view)
        // Visible first, then the blur: setting the blur on the still-hidden window worked on
        // the very first opening (fresh window) but not on later ones (reused window).
        view.visibility = View.VISIBLE
        updateBlur()
        view.requestFocus()
        showBlocker()
        com.supershade.diagnostics.ShadeDiagnostics.onWindowShown()
        if (com.supershade.diagnostics.ShadeDiagnostics.isRecording) {
            val refresh = com.supershade.diagnostics.ShadeDiagnostics.currentRefreshRate(context)
            com.supershade.diagnostics.ShadeDiagnostics.event(
                "refresh_rate", "requested=${params.preferredRefreshRate.toInt()} actual_at_show=${refresh.toInt()}",
            )
            stopFrameTracking?.invoke()
            stopFrameTracking = com.supershade.diagnostics.ShadeDiagnostics.trackFrames(view) {
                (1_000_000_000.0 / com.supershade.diagnostics.ShadeDiagnostics.currentRefreshRate(context)).toLong()
            }
        }
        scope.launch { governor?.collapse() }
        Trace.endSection()
    }

    override fun onFullyHidden() {
        if (!visible) return
        visible = false
        stopFrameTracking?.invoke()
        stopFrameTracking = null
        hideBlocker()
        stopBlurKeepAlive()
        // Clear the blur on the window as it hides, so the next opening sends it to Android
        // as a real change instead of re-using a value Android may have dropped.
        clearBlurParams()
        overlayView?.visibility = View.INVISIBLE
        lifecycleOwner?.suspend()
        appliedBlurRadius = -1
        com.supershade.diagnostics.ShadeDiagnostics.onWindowHidden()
        if (!profile.preloadOverlay) destroyWindow()
    }

    // ---------------------------------------------------------------------------
    // Window construction
    // ---------------------------------------------------------------------------

    private fun ensureAttached(): ComposeView? {
        overlayView?.let { return it }
        Trace.beginSection("LumaShade:createOverlay")
        configureWindowType()
        val owner = ShadeLifecycleOwner().also { lifecycleOwner = it }
        owner.create()
        val view = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeOnBackPressedDispatcherOwner(owner)
            visibility = View.INVISIBLE
            isFocusable = true
            isFocusableInTouchMode = true
            setOnKeyListener { _, keyCode, event ->
                if (keyCode != KeyEvent.KEYCODE_BACK) return@setOnKeyListener false
                // A Back press that began before the shade appeared belongs to whatever was
                // underneath (e.g. the system dismissing its own shade), not to us.
                if (event.downTime < showUptimeMs) return@setOnKeyListener true
                if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                    if (owner.onBackPressedDispatcher.hasEnabledCallbacks()) {
                        owner.onBackPressedDispatcher.onBackPressed()
                    } else {
                        motion.dismiss(DismissReason.BACK)
                    }
                }
                true
            }
            setContent {
                androidx.compose.runtime.CompositionLocalProvider(
                    com.supershade.haptics.LocalSuperHaptics provides (haptics ?: com.supershade.haptics.SuperHaptics(context))
                ) {
                    ShadeRoot(
                        viewModel = viewModel,
                        motion = motion,
                        onDismiss = { motion.dismiss(DismissReason.PROGRAMMATIC) },
                    )
                }
            }
        }
        view.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {}
            override fun onViewDetachedFromWindow(v: View) {
                // Removed by the system (overlay permission revoked, etc.), not by us:
                // forget the window so the next open rebuilds it, and reset the motion state.
                if (!removingWindow && overlayView === v) {
                    overlayView = null
                    visible = false
                    prewarmed = false
                    stopFrameTracking?.invoke(); stopFrameTracking = null
                    lifecycleOwner?.destroy(); lifecycleOwner = null
                    detachBlocker()
                    motion.onWindowLost()
                }
            }
        })
        try {
            windowManager.addView(view, params)
            com.supershade.diagnostics.ShadeDiagnostics.event("overlay", "window created")
        } catch (e: Exception) {
            android.util.Log.e("ShadeWindowManager", "Failed to add overlay window", e)
            com.supershade.diagnostics.ShadeDiagnostics.event("error", "addView failed: ${e.javaClass.simpleName}")
            lifecycleOwner = null
            owner.destroy()
            Trace.endSection()
            return null
        }
        overlayView = view
        attachBlocker()
        view.requestApplyInsets()
        Trace.endSection()
        return view
    }

    /**
     * Android Settings and permission screens hide ordinary app overlays, so the shade would
     * open invisibly there. Accessibility overlays stay visible.
     */
    private fun needsTrustedWindow(): Boolean {
        val service = com.supershade.service.SuperShadeAccessibilityService.instance ?: return false
        return service.frontAppPackage in OVERLAY_HIDING_PACKAGES
    }

    /**
     * An accessibility window is used only where needed: it sits above the navigation bar and
     * keyboard, so it is also laid out to stop short of the navigation bar.
     */
    private fun configureWindowType() {
        val service = com.supershade.service.SuperShadeAccessibilityService.instance
        trusted = service != null && needsTrustedWindow()
        windowManager = if (trusted) service!!.getSystemService(WindowManager::class.java) else appWindowManager
        params.type = if (trusted) WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            else WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            params.fitInsetsTypes = if (trusted) 0 else defaultFitTypes
        }
        params.flags = if (trusted) {
            params.flags and WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS.inv()
        } else {
            params.flags or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        }
        // Touches outside the window (the navigation buttons) must reach what is under them.
        params.flags = if (trusted) params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            else params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL.inv()
        // An accessibility window draws above the navigation bar, so size it to stop short of it.
        params.x = 0
        params.y = 0
        params.width = WindowManager.LayoutParams.MATCH_PARENT
        params.height = WindowManager.LayoutParams.MATCH_PARENT
        if (trusted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            val nav = metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars())
            params.x = nav.left
            params.width = metrics.bounds.width() - nav.left - nav.right
            params.height = metrics.bounds.height() - nav.bottom
        }
    }

    private fun destroyWindow() {
        stopBlurKeepAlive()
        val view = overlayView ?: return
        overlayView = null
        visible = false
        prewarmed = false
        stopFrameTracking?.invoke(); stopFrameTracking = null
        try { view.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener) } catch (_: Exception) {}
        removingWindow = true
        try { windowManager.removeView(view) } catch (_: Exception) {}
        removingWindow = false
        com.supershade.diagnostics.ShadeDiagnostics.event("overlay", "window destroyed")
        lifecycleOwner?.destroy()
        lifecycleOwner = null
        detachBlocker()
        appliedBlurRadius = -1
    }

    // ---------------------------------------------------------------------------
    // Refresh rate & blur
    // ---------------------------------------------------------------------------

    private fun applyRefreshRate() {
        val target = if (profile.preferHighRefresh) maxRefreshRateForCurrentMode() else 0f
        if (params.preferredRefreshRate != target) {
            params.preferredRefreshRate = target
            relayout()
        }
    }

    /** Highest refresh rate available at the current resolution (inner and outer panels differ). */
    private fun maxRefreshRateForCurrentMode(): Float = try {
        val display = context.getSystemService<DisplayManager>()?.getDisplay(Display.DEFAULT_DISPLAY)
        val mode = display?.mode
        display?.supportedModes
            ?.filter { mode == null || (it.physicalWidth == mode.physicalWidth && it.physicalHeight == mode.physicalHeight) }
            ?.maxOfOrNull { it.refreshRate } ?: 0f
    } catch (_: Throwable) { 0f }

    private fun fullBlurRadius(): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return 0
        if (backdropOpacity >= 0.99f || backdrop == BackdropTheme.OPAQUE) return 0
        if (profile.blurIntensity <= 0.01f) return 0
        if (!CrossWindowBlur.enabled.value) return 0
        val density = context.resources.displayMetrics.density
        val radius = when (backdrop) {
            BackdropTheme.TRANSPARENT -> (16 * density).toInt().coerceIn(35, 60)
            BackdropTheme.LIQUID_GLASS -> (24 * density).toInt().coerceIn(60, 95)
            BackdropTheme.FROSTED_GLASS -> (28 * density).toInt().coerceIn(75, 115)
            // Blurry stays the heaviest through its thicker dark glass (ShadeRoot), not a bigger
            // radius: see MAX_BLUR_RADIUS.
            BackdropTheme.BLURRY -> (32 * density).toInt().coerceIn(70, 80)
            else -> ((15f + (backdropOpacity * 34f)) * density).toInt().coerceIn(35, 160)
        }
        // Dark Glass relies on the wallpaper melting into soft colour: use the full allowance.
        val wanted = if (darkGlass) maxOf(radius, MAX_BLUR_RADIUS) else radius
        return (wanted * profile.blurIntensity).roundToInt().coerceAtMost(MAX_BLUR_RADIUS)
    }

    /** 0..1 share of the full blur radius for the current motion state. */
    private fun blurFractionFor(progress: Float, phase: ShadePhase): Float {
        if (phase == ShadePhase.HIDDEN) return 0f
        if (phase == ShadePhase.OPEN) return 1f
        val steps = profile.blurStepsDuringGesture
        if (steps <= 0) return 0f
        return ((progress.coerceIn(0f, 1f) * steps).roundToInt() / steps.toFloat())
    }

    private fun updateBlur() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val radius = if (!visible || trusted) 0 else (fullBlurRadius() * blurFractionFor(motion.progress, motion.phase)).roundToInt()
        if (radius == appliedBlurRadius) return
        appliedBlurRadius = radius
        @Suppress("DEPRECATION")
        params.flags = if (radius > 0) {
            params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
        } else {
            params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
        }
        params.blurBehindRadius = radius
        relayout()
        // Android applies window attribute changes (like the blur radius) together with the
        // window's next drawn frame. Once the panel has settled nothing redraws, so the new
        // blur only showed up when something else drew (a notification arriving, a slow drag).
        // Draw one frame now, and one on the next vsync in case the relayout lands after it.
        overlayView?.let { v ->
            v.invalidate()
            v.postInvalidateOnAnimation()
        }
        if (com.supershade.diagnostics.ShadeDiagnostics.isRecording) {
            com.supershade.diagnostics.ShadeDiagnostics.event("blur", "radius=$radius")
        }
        if (radius > 0) startBlurKeepAlive() else stopBlurKeepAlive()
    }

    /**
     * Blur keep-alive. On some devices (seen on a Pixel with "Block system shade" on) Android
     * only draws the blur behind the shade on frames where the shade itself drew; once the open
     * shade sat still, the blur vanished, and it came back for a moment whenever something
     * redrew (a slow drag, a notification) or for good while screen recording. So while the
     * shade is visible with a blur, draw a frame every [BLUR_KEEPALIVE_MS] (every frame was tried
 * and helped no more). Not motion and not
     * timed around animations: it only repaints the settled panel, and stops when hidden.
     */
    private val blurKeepAlive = object : Runnable {
        override fun run() {
            val v = overlayView ?: return
            if (!visible || appliedBlurRadius <= 0) { keepAliveRunning = false; return }
            v.invalidate()
            v.postDelayed(this, BLUR_KEEPALIVE_MS)
        }
    }
    private var keepAliveRunning = false

    /**
     * What diagnostics recording does, and the blur always worked while it ran (it also works
     * while screen recording): a Choreographer callback on every vsync, and a frame-commit
     * callback after each drawn frame, which changes how the frame is handed to Android. Neither
     * draws anything. Mirrored here while the shade is open with a blur.
     */
    private val blurVsync = object : android.view.Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (keepAliveRunning) android.view.Choreographer.getInstance().postFrameCallback(this)
        }
    }
    private val blurCommitOnDraw = android.view.ViewTreeObserver.OnDrawListener {
        val v = overlayView
        if (keepAliveRunning && v != null) v.viewTreeObserver.registerFrameCommitCallback { }
    }

    private fun startBlurKeepAlive() {
        if (keepAliveRunning) return
        val v = overlayView ?: return
        keepAliveRunning = true
        v.postDelayed(blurKeepAlive, BLUR_KEEPALIVE_MS)
        android.view.Choreographer.getInstance().postFrameCallback(blurVsync)
        runCatching { v.viewTreeObserver.addOnDrawListener(blurCommitOnDraw) }
        if (com.supershade.diagnostics.ShadeDiagnostics.isRecording) {
            com.supershade.diagnostics.ShadeDiagnostics.event("blur_keepalive", "start")
        }
    }

    private fun stopBlurKeepAlive() {
        if (!keepAliveRunning) return
        keepAliveRunning = false
        overlayView?.removeCallbacks(blurKeepAlive)
        android.view.Choreographer.getInstance().removeFrameCallback(blurVsync)
        overlayView?.let { v -> runCatching { v.viewTreeObserver.removeOnDrawListener(blurCommitOnDraw) } }
        if (com.supershade.diagnostics.ShadeDiagnostics.isRecording) {
            com.supershade.diagnostics.ShadeDiagnostics.event("blur_keepalive", "stop")
        }
    }

    private fun clearBlurParams() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        @Suppress("DEPRECATION")
        val hadBlur = params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND != 0 || params.blurBehindRadius != 0
        if (!hadBlur) return
        @Suppress("DEPRECATION")
        params.flags = params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
        params.blurBehindRadius = 0
        relayout()
        if (com.supershade.diagnostics.ShadeDiagnostics.isRecording) {
            com.supershade.diagnostics.ShadeDiagnostics.event("blur", "cleared on hide")
        }
    }

    /**
     * Re-sends the current blur to the window manager as a real change (one pixel less, then
     * the actual radius on the next frame), so it can't be skipped as "nothing changed".
     */
    private fun reassertBlur() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val view = overlayView ?: return
        val radius = appliedBlurRadius
        if (!visible || radius <= 1) return
        params.blurBehindRadius = radius - 1
        relayout()
        view.postOnAnimation {
            if (visible && appliedBlurRadius == radius) {
                params.blurBehindRadius = radius
                relayout()
                view.invalidate()
                if (com.supershade.diagnostics.ShadeDiagnostics.isRecording) {
                    com.supershade.diagnostics.ShadeDiagnostics.event("blur_reassert", "radius=$radius")
                }
            }
        }
    }

    private fun relayout() {
        val view = overlayView ?: return
        if (!view.isAttachedToWindow) return
        try { windowManager.updateViewLayout(view, params) } catch (_: Exception) {}
    }

    // ---------------------------------------------------------------------------
    // Status bar touch blocker (kept attached; toggled with the shade)
    // ---------------------------------------------------------------------------

    private fun statusBarHeight(): Int {
        val fromInsets = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                windowManager.currentWindowMetrics.windowInsets
                    .getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
            } catch (_: Throwable) { 0 }
        } else 0
        val height = if (fromInsets > 0) fromInsets else {
            val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
            if (resId > 0) runCatching { context.resources.getDimensionPixelSize(resId) }.getOrDefault(48) else 48
        }
        return height.coerceAtLeast(48)
    }

    private fun attachBlocker() {
        if (statusBarBlockerView != null) return
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            statusBarHeight(),
            params.type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            title = "LumaShadeStatusBarBlocker"
        }
        val blocker = View(context).apply {
            visibility = View.INVISIBLE
            setOnTouchListener { _, event ->
                event.actionMasked == MotionEvent.ACTION_DOWN || event.actionMasked == MotionEvent.ACTION_MOVE ||
                    event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL
            }
        }
        try {
            windowManager.addView(blocker, p)
            statusBarBlockerView = blocker
            blockerParams = p
        } catch (_: Exception) {}
    }

    private fun updateBlockerHeight() {
        val v = statusBarBlockerView ?: return
        val p = blockerParams ?: return
        val h = statusBarHeight()
        if (p.height != h) {
            p.height = h
            try { windowManager.updateViewLayout(v, p) } catch (_: Exception) {}
        }
    }

    private fun showBlocker() {
        updateBlockerHeight()
        statusBarBlockerView?.visibility = View.VISIBLE
    }

    private fun hideBlocker() {
        statusBarBlockerView?.visibility = View.INVISIBLE
    }

    private fun detachBlocker() {
        val v = statusBarBlockerView ?: return
        statusBarBlockerView = null
        blockerParams = null
        try { windowManager.removeView(v) } catch (_: Exception) {}
    }
}

/**
 * Lifecycle/ViewModel/SavedState/OnBackPressed owner for a ComposeView hosted in a
 * WindowManager overlay. It moves between CREATED (hidden) and RESUMED (visible) and is
 * DESTROYED only when the window itself is torn down.
 */
private class ShadeLifecycleOwner :
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner,
    OnBackPressedDispatcherOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val viewModelStoreInstance = ViewModelStore()
    private val onBackPressedDispatcherInstance = OnBackPressedDispatcher()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = viewModelStoreInstance
    override val onBackPressedDispatcher: OnBackPressedDispatcher
        get() = onBackPressedDispatcherInstance

    fun create() {
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    fun resume() {
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }
    }

    fun suspend() {
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
        }
    }

    fun destroy() {
        if (lifecycleRegistry.currentState == Lifecycle.State.DESTROYED) return
        if (lifecycleRegistry.currentState == Lifecycle.State.INITIALIZED) {
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
        }
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        viewModelStoreInstance.clear()
    }
}
