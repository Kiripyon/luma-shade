package com.supershade.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import android.os.IBinder
import com.supershade.R
import com.supershade.overlay.GestureOverlay
import com.supershade.overlay.ShadeWindowManager
import com.supershade.settings.ShadeSettings
import com.supershade.shizuku.ShizukuPlusConnector
import com.supershade.shizuku.StatusBarGovernor
import com.supershade.viewmodel.ShadeViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/**
 * Foreground service that is the backbone of SuperShade.
 *
 * Lifecycle:
 *   onCreate  → attaches the gesture overlay (1 px strip below status bar),
 *               calls [StatusBarGovernor.disableExpansion] so the system shade
 *               cannot be pulled down, then calls [ShadeWindowManager.show] in
 *               response to swipe-down gestures detected by [GestureOverlay].
 *   onDestroy → detaches the gesture overlay, hides any open shade window,
 *               re-enables system expansion.
 */
class ShadeService : Service() {

    private val governor: StatusBarGovernor by inject()
    private val connector: ShizukuPlusConnector by inject()
    private val settings: ShadeSettings by inject()
    private val notificationRepo: com.supershade.domain.notification.NotificationRepository by inject()
    private val brightnessRepo: com.supershade.domain.brightness.BrightnessRepository by inject()

    // ShadeViewModel is a Koin singleton — resolved here so the service and the
    // ComposeView overlay share the exact same instance.
    private val shadeViewModel: ShadeViewModel by inject()

    /** Supervisor scope kept alive for the lifetime of the service. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val windowManager: ShadeWindowManager by inject()
    private val headsUpOverlay: HeadsUpOverlay by inject()
    private val edgeLighting by lazy { EdgeLightingOverlay(this) }
    private var gestureOverlay: GestureOverlay? = null

    private val motion: com.supershade.overlay.ShadeMotionController by inject()

    // Home / Recents / assistant: the system asks transient system UI to close.
    private val navigationReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != Intent.ACTION_CLOSE_SYSTEM_DIALOGS) return
            val reason = intent.getStringExtra("reason") ?: return
            val dismissReason = when (reason) {
                "homekey", "gestureNav", "assist", "voiceinteraction", "dream", "lock" ->
                    com.supershade.overlay.DismissReason.HOME
                "recentapps", "recents" -> com.supershade.overlay.DismissReason.RECENTS
                else -> return
            }
            motion.dismiss(dismissReason)
            SuperShadeAccessibilityService.instance?.forgetFrontApp()
        }
    }

    // Screen off / lock: hide immediately, without an animation nobody can see.
    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                motion.dismiss(com.supershade.overlay.DismissReason.SCREEN_OFF, animate = false)
            }
            // Locked/unlocked: the status-bar pill hides on the lock screen.
            refreshNowPill()
        }
    }

    private val nowPill by lazy { StatusBarNowPill(this) { motion.animateOpen() } }
    private var nowPillWanted = true
    private var frontAppJob: kotlinx.coroutines.Job? = null
    private var nowBarOn = true

    /** The app on screen, tracked only during a call. Null until first checked. */
    private var frontApp: String? = null

    /** Android gives apps no "Home pressed" event, so ask which app is in front while on a call. */
    private suspend fun readFrontApp(): String {
        val line = governor.runShellOutput("sh", "-c", "dumpsys activity activities | grep -m1 topResumedActivity")
        return Regex("\\su\\d+\\s([\\w.]+)/").find(line)?.groupValues?.get(1)
            ?: SuperShadeAccessibilityService.instance?.frontAppPackage
            ?: "" // can't tell: show the pill rather than hide it for the whole call
    }

    private fun refreshNowPill() {
        val st = shadeViewModel.state.value
        // A call gets no pill while its own call screen is what you're looking at.
        val items = st.allNotifications.filterNot { it.isOngoingCall && (frontApp == null || frontApp == it.packageName) }
        val item = if (nowPillWanted && nowBarOn && !st.isOpen) StatusBarNowPill.pick(items) else null
        nowPill.update(item)
    }

    companion object {
        const val CHANNEL_ID = "supershade_service"
        const val NOTIFICATION_ID = 1001
        const val ACTION_OPEN_SHADE = "com.lumashade.personal.action.OPEN_SHADE"
        const val EXTRA_EXPAND_QS = "expand_qs"
    }

    // ---------------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------------

    override fun onCreate() {
        super.onCreate()
        ContextCompat.registerReceiver(
            this, navigationReceiver, IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS),
            ContextCompat.RECEIVER_EXPORTED,
        )
        ContextCompat.registerReceiver(
            this, screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_USER_PRESENT) },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())

        var currentSplitMode = com.supershade.settings.SplitGestureMode.SEPARATE_70_30
        settings.splitGestureMode
            .onEach { currentSplitMode = it }
            .launchIn(scope)

        // Attach the gesture capture overlay. When a downward swipe is detected
        // the overlay tells the ShadeWindowManager to show the full shade UI.
        gestureOverlay = GestureOverlay(
            context = this,
            motion = motion,
            splitGestureMode = { currentSplitMode },
            onBrightnessSwipe = { brightness ->
                scope.launch(Dispatchers.IO) {
                    brightnessRepo.set(brightness)
                }
            },
        )
        gestureOverlay?.attach()
        // Build the shade window and composition now so the first swipe is warm.
        windowManager.preload()
        androidx.compose.runtime.snapshotFlow {
            motion.phase == com.supershade.overlay.ShadePhase.OPEN ||
                motion.phase == com.supershade.overlay.ShadePhase.OPENING
        }
            .distinctUntilChanged()
            .onEach { open -> gestureOverlay?.setVisible(!open) }
            .launchIn(scope)

        // Luma pop-up cards for new notifications.
        // Android hides its own heads-up pop-ups while status-bar expansion is disabled
        // (SystemUI: "the panel shouldn't allow peek while disabled"), which is exactly what
        // "Block system shade" does via Shizuku. So whenever that block is in force, Luma's
        // pop-ups stand in automatically; otherwise they follow the user's switch (default off).
        var popupsByUser = false
        var blockingShade = false
        combine(settings.notificationPopupsEnabled, settings.blockSystemShade, settings.isActive) { user, block, active ->
            popupsByUser = user
            blockingShade = block && active
        }.launchIn(scope)
        // Now bar on the status bar: follows live items and hides while the shade is open.
        combine(settings.nowPillEnabled, settings.nowBarEnabled) { pill, bar -> pill to bar }
            .onEach { (pill, bar) -> nowPillWanted = pill; nowBarOn = bar; refreshNowPill() }
            .launchIn(scope)
        shadeViewModel.state
            .map { st -> Triple(st.isOpen, StatusBarNowPill.pick(st.allNotifications)?.let { it.key to it.chronometerBase }, st.allNotifications.size) }
            .distinctUntilChanged()
            .onEach { refreshNowPill() }
            .launchIn(scope)
        // Drop a ringing call's pop-up once it has been answered.
        notificationRepo.notifications
            .map { list -> list.filter { it.isOngoingCall }.map { it.key } }
            .distinctUntilChanged()
            .onEach { keys -> keys.forEach { headsUpOverlay.dismissFor(it) } }
            .launchIn(scope)
        shadeViewModel.state
            .map { st -> st.allNotifications.any { it.isOngoingCall } && !st.isOpen }
            .distinctUntilChanged()
            .onEach { onCall ->
                frontAppJob?.cancel()
                frontApp = null
                refreshNowPill()
                if (onCall) frontAppJob = scope.launch {
                    while (true) {
                        val now = readFrontApp()
                        if (now != frontApp) { frontApp = now; refreshNowPill() }
                        kotlinx.coroutines.delay(1_500L)
                    }
                }
            }
            .launchIn(scope)
        var quietHours = com.supershade.domain.rules.QuietHours()
        settings.quietHours.onEach { quietHours = it }.launchIn(scope)
        var edgeMode = EdgeLightingMode.OFF
        settings.edgeLighting.onEach { edgeMode = it; if (it == EdgeLightingMode.OFF) edgeLighting.remove() }.launchIn(scope)
        notificationRepo.newNotifications
            .onEach { notification ->
                val systemPopupsSuppressed = blockingShade &&
                    runCatching { rikka.shizuku.Shizuku.pingBinder() }.getOrDefault(false)
                val shadeOpen = shadeViewModel.state.value.isOpen
                val rule = com.supershade.domain.rules.AppRules.of(notification.packageName).alert
                // Keyword rules: any match (hide, silent or no pop-ups) keeps it from popping up.
                // Calls, alarms and other live items are never blocked.
                val blockedByKeyword = !notification.isUrgent && notification.nowKind == null &&
                    com.supershade.domain.rules.KeywordRules.matchCurrent(
                        notification.packageName, notification.title, notification.text,
                    ) != null
                val blockedByRule = rule != com.supershade.domain.rules.AppAlert.DEFAULT || blockedByKeyword
                // Quiet hours hold back pop-ups, but calls and alarms (urgent) still come through.
                val quiet = quietHours.isActive() &&
                    !notification.isUrgent && notification.nowKind != com.supershade.domain.notification.model.NowKind.CALL
                val allowed = !shadeOpen && !blockedByRule && !quiet
                // Edge lighting follows the same rules; "Instead" keeps only urgent pop-ups (calls).
                val edge = allowed && edgeMode != EdgeLightingMode.OFF
                if (edge) edgeLighting.flash(notification.packageName)
                val show = (popupsByUser || systemPopupsSuppressed) && allowed &&
                    (edgeMode != EdgeLightingMode.INSTEAD || notification.isUrgent)
                com.supershade.diagnostics.ShadeDiagnostics.event("popup",
                    if (show) "shown urgent=${notification.isUrgent}"
                    else "skipped by_user=$popupsByUser blocking=$blockingShade shade_open=$shadeOpen rule=${rule.id} quiet=$quiet edge=${edgeMode.id}")
                // A call can be hung up or screened out before its pop-up gets to show.
                if (show && !notification.isOngoingCall && notificationRepo.isActive(notification.key)) {
                    headsUpOverlay.show(notification)
                }
            }
            .launchIn(scope)
        notificationRepo.removedKeys.onEach { key -> headsUpOverlay.dismissFor(key) }.launchIn(scope)

        // Show ambient media card when track changes and shade is closed
        var lastMediaKey: Pair<String, String>? = null
        combine(shadeViewModel.state.map { it.media }, settings.ambientMediaWidgetEnabled) { media, ambientEnabled ->
            media to ambientEnabled
        }
        .onEach { (media, ambientEnabled) ->
            if (ambientEnabled && media != null && media.isPlaying && !shadeViewModel.state.value.isOpen) {
                val key = media.title to media.artist
                if (key != lastMediaKey && media.title.isNotBlank()) {
                    lastMediaKey = key
                    headsUpOverlay.showMedia(
                        media = media,
                        onPlayPause = { shadeViewModel.mediaPlayPause() },
                        onSkipNext = { shadeViewModel.mediaSkipNext() },
                        onSkipPrevious = { shadeViewModel.mediaSkipPrevious() },
                    )
                }
            } else if (media == null || !media.isPlaying) {
                lastMediaKey = null
            }
        }
        .launchIn(scope)

        // Observe isOpen state from ViewModel so opening shade from any component
        // presents the overlay window.
        shadeViewModel.state
            .map { it.isOpen }
            .distinctUntilChanged()
            .onEach { isOpen ->
                // A pop-up moves into the shade when it opens (as on Android).
                if (isOpen) headsUpOverlay.requestHide()
                if (isOpen) windowManager.show() else windowManager.hide()
            }
            .launchIn(scope)

        // Start the Shizuku UserService so tile-click and status-bar commands work.
        governor.bindService()

        // Stop foreground service whenever Luma Shade is disabled.
        settings.isActive
            .distinctUntilChanged()
            .onEach { active ->
                if (!active) {
                    stopSelf()
                }
            }
            .launchIn(scope)

        // Apply or lift the system-shade block whenever the setting changes.
        combine(settings.isActive, settings.blockSystemShade) { active, block ->
            active && block
        }
            .distinctUntilChanged()
            .onEach { shouldBlock ->
                if (shouldBlock) governor.disableExpansion() else governor.enableExpansion()
            }
            .launchIn(scope)

        // Hide the status bar's clock and icons while the shade is showing.
        combine(
            androidx.compose.runtime.snapshotFlow { motion.phase != com.supershade.overlay.ShadePhase.HIDDEN },
            settings.hideStatusBarWhenOpen,
            settings.isActive,
        ) { showing, hideWanted, active -> showing && hideWanted && active }
            .distinctUntilChanged()
            .onEach { hide -> governor.setStatusBarContentHidden(hide) }
            .launchIn(scope)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_OPEN_SHADE) {
            val expandQs = intent.getBooleanExtra(EXTRA_EXPAND_QS, false)
            shadeViewModel.open(expandQs)
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        // Fold/unfold and rotation: window sizes are recomputed without recreating anything.
        gestureOverlay?.onConfigurationChanged()
        windowManager.onConfigurationChanged()
    }

    override fun onDestroy() {
        edgeLighting.remove()
        nowPill.hide()
        unregisterReceiver(navigationReceiver)
        try { unregisterReceiver(screenOffReceiver) } catch (_: Exception) {}
        super.onDestroy()
        gestureOverlay?.detach()
        gestureOverlay = null
        headsUpOverlay.destroy()
        windowManager.destroy()

        // Re-enable the native system status bar synchronously before unbinding service.
        governor.enableExpansionBlocking()

        // Tear down the Shizuku UserService and clean up binder listeners.
        governor.unbindService()
        connector.cleanup()
        scope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ---------------------------------------------------------------------------
    // Notification channel + foreground notification
    // ---------------------------------------------------------------------------

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Luma Shade",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Luma Shade notification shade service"
            setShowBadge(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification =
        Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Luma Shade active")
            .setContentText("Swipe down to open the shade")
            .setSmallIcon(R.drawable.ic_notification_shade)
            .setOngoing(true)
            .build()
}
