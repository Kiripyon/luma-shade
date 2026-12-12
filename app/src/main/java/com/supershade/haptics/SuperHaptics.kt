package com.supershade.haptics

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.compositionLocalOf
import java.lang.ref.WeakReference

/**
 * Subtle, system-standard haptics.
 *
 * 1.1 and earlier drove the Vibrator directly with custom waveforms. The app does not hold
 * the VIBRATE permission, so those calls threw and were silently ignored, and the one View
 * path explicitly ignored the user's system haptic setting.
 *
 * Now every effect is a [HapticFeedbackConstants] constant performed on the visible view
 * (the shade overlay or the settings activity):
 *  - no permission needed,
 *  - Android's "Touch feedback" / vibration-intensity settings are respected (no ignore flags),
 *  - the device's own tuned effects are used (they feel native on each phone),
 *  - an app-level switch ([enabled]) turns them off entirely,
 *  - a short rate limit prevents buzzing during fast repeated events.
 *
 * Public method names are unchanged so existing call sites keep working.
 */
class SuperHaptics(@Suppress("UNUSED_PARAMETER") context: Context) {

    /** Mirrors the "Haptic feedback" setting. */
    @Volatile var enabled: Boolean = true

    private var hostRef: WeakReference<View>? = null
    private var lastPerformMs = 0L
    private var lastSliderTickMs = 0L

    /** The view used to perform feedback; set to whichever Luma Shade window is visible. */
    fun attachHost(view: View) {
        hostRef = WeakReference(view)
    }

    // --------------------------------------------------------------- semantic API

    /** Quick Settings tile switched on. */
    fun tileToggleOn() = perform(if (api34) TOGGLE_ON else HapticFeedbackConstants.CONTEXT_CLICK)

    /** Quick Settings tile switched off. */
    fun tileToggleOff() = perform(if (api34) TOGGLE_OFF else HapticFeedbackConstants.CLOCK_TICK)

    /** Brightness / volume detent. Rate-limited so fast drags stay subtle. */
    fun sliderTick(velocity: Float = 0f, isBoundary: Boolean = false) {
        if (isBoundary) { sliderBoundary(); return }
        val now = SystemClock.uptimeMillis()
        if (now - lastSliderTickMs < 35L) return
        lastSliderTickMs = now
        perform(if (api34) SEGMENT_FREQUENT_TICK else HapticFeedbackConstants.CLOCK_TICK, rateLimit = false)
    }

    /** Slider reached 0% or 100%. */
    fun sliderBoundary() = perform(if (api34) GESTURE_THRESHOLD_ACTIVATE else HapticFeedbackConstants.CONTEXT_CLICK)

    /** Discrete state change: collapsed <-> expanded, sheet snapped, panel switched. */
    fun sheetDetent() = perform(if (api34) GESTURE_THRESHOLD_ACTIVATE else HapticFeedbackConstants.CLOCK_TICK)

    fun sheetSnap(@Suppress("UNUSED_PARAMETER") expanded: Boolean = true) = sheetDetent()

    fun sheetSpringBounce() = Unit // no feedback for purely decorative motion

    /** A drag crossed the point where releasing would commit (open/close). */
    fun gestureThreshold() = perform(if (api34) GESTURE_THRESHOLD_ACTIVATE else HapticFeedbackConstants.CLOCK_TICK)

    /** Successful long press (when the component does not already provide one). */
    fun longPress() = perform(HapticFeedbackConstants.LONG_PRESS)

    fun heavyClick() = longPress()

    fun doubleTap() = perform(HapticFeedbackConstants.CONTEXT_CLICK)

    fun tileGrab() = perform(if (api34) DRAG_START else HapticFeedbackConstants.LONG_PRESS)

    fun tileDrop() = perform(if (api30) GESTURE_END else HapticFeedbackConstants.CLOCK_TICK)

    fun notificationDismissTick() = perform(if (api34) GESTURE_THRESHOLD_ACTIVATE else HapticFeedbackConstants.CLOCK_TICK)

    fun notificationDismissCommit() = perform(if (api30) GESTURE_END else HapticFeedbackConstants.CLOCK_TICK)

    fun actionDenied() = perform(if (api30) REJECT else HapticFeedbackConstants.LONG_PRESS)

    fun actionSuccess() = perform(if (api30) CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK)

    fun lightTap() = perform(HapticFeedbackConstants.CLOCK_TICK)

    fun segmentTick() = perform(if (api34) SEGMENT_TICK else HapticFeedbackConstants.CLOCK_TICK)

    fun gestureStart() = perform(if (api30) GESTURE_START else HapticFeedbackConstants.CLOCK_TICK)

    fun gestureEnd() = perform(if (api30) GESTURE_END else HapticFeedbackConstants.CLOCK_TICK)

    /** Perform a specific constant on a specific view (respects system settings). */
    fun performViewFeedback(view: View, constant: Int): Boolean =
        enabled && try { view.performHapticFeedback(constant) } catch (_: Exception) { false }

    // --------------------------------------------------------------- internals

    private fun perform(constant: Int, rateLimit: Boolean = true) {
        if (!enabled) return
        val view = hostRef?.get() ?: return
        if (!view.isAttachedToWindow || view.visibility != View.VISIBLE) return
        val now = SystemClock.uptimeMillis()
        if (rateLimit && now - lastPerformMs < 30L) return
        lastPerformMs = now
        try { view.performHapticFeedback(constant) } catch (_: Exception) {}
    }

    private companion object {
        val api30 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        val api34 = Build.VERSION.SDK_INT >= 34
        // Literal values so the class compiles against any SDK; only used behind api checks.
        const val CONFIRM = 16                    // API 30
        const val REJECT = 17                     // API 30
        const val GESTURE_START = 12              // API 30
        const val GESTURE_END = 13                // API 30
        const val TOGGLE_ON = 21                  // API 34
        const val TOGGLE_OFF = 22                 // API 34
        const val GESTURE_THRESHOLD_ACTIVATE = 23 // API 34
        const val DRAG_START = 25                 // API 34
        const val SEGMENT_TICK = 26               // API 34
        const val SEGMENT_FREQUENT_TICK = 27      // API 34
    }
}

val LocalSuperHaptics = compositionLocalOf<SuperHaptics?> { null }
