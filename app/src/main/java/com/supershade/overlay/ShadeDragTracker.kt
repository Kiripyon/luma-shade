package com.supershade.overlay

import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import com.supershade.settings.SplitGestureMode
import kotlin.math.abs

/**
 * Touch handler for the invisible capture strips (service overlay and accessibility
 * overlay). As soon as a downward drag passes the platform touch slop the shade is shown
 * and follows the finger 1:1; on release the motion controller completes or cancels the
 * gesture from the finger's velocity. Horizontal scrubs keep the existing brightness
 * gesture.
 */
class ShadeDragTracker(
    private val context: Context,
    private val motion: ShadeMotionController,
    private val splitGestureMode: () -> SplitGestureMode,
    private val onBrightnessSwipe: ((Int) -> Unit)? = null,
    /**
     * Set for the strip that sits ON the status bar. Android's own status-bar gesture code can
     * still steal (cancel) a swipe there right after it starts; for that strip a cancel means
     * "the user is pulling down", so the shade finishes opening instead of snapping shut.
     */
    private val openOnSystemCancel: Boolean = false,
    /** Called when the system takes a swipe away from the status-bar strip. */
    private val onSystemTakeover: (() -> Unit)? = null,
) : View.OnTouchListener {

    companion object {
        private const val TAG = "LumaMotion"

        /** When the finger last went down on the status-bar strip (see SuperShadeAccessibilityService). */
        @Volatile
        var lastTopStripDownMs: Long = 0L
    }

    private enum class Mode { NONE, DRAG, BRIGHTNESS, IGNORED }

    private val density = context.resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private var mode = Mode.NONE
    private var startX = 0f
    private var startY = 0f
    private var lastY = 0f
    private var downEventTime = 0L
    private var downRawY = 0f
    private var lastRawY = 0f
    private var lastBrightnessStep = -1
    private var velocityTracker: VelocityTracker? = null

    override fun onTouch(v: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (openOnSystemCancel) lastTopStripDownMs = android.os.SystemClock.uptimeMillis()
                com.supershade.diagnostics.ShadeDiagnostics.event("strip_down", "${stripName(v)} y=${event.rawY.toInt()} phase=${motion.phase}")
                if (motion.phase == ShadePhase.OPEN || motion.phase == ShadePhase.OPENING) {
                    android.util.Log.d(TAG, "down ignored: phase=${motion.phase}")
                    return false
                }
                startX = event.rawX
                startY = event.rawY
                lastY = event.rawY
                lastBrightnessStep = -1
                velocityTracker?.recycle()
                velocityTracker = VelocityTracker.obtain().also { it.addMovement(event) }
                val edge = 10f * density
                val width = v.rootView.width.takeIf { it > 0 } ?: context.resources.displayMetrics.widthPixels
                mode = if (startX < edge || startX > width - edge) Mode.IGNORED else Mode.NONE
                android.util.Log.d(TAG, "down x=$startX y=$startY mode=$mode phase=${motion.phase}")
                downEventTime = event.eventTime
                downRawY = event.rawY
                lastRawY = event.rawY
                // Resume the (hidden) shade's UI now, while the finger is still inside the
                // touch slop, so the first visible frame has no composition backlog.
                if (mode == Mode.NONE) motion.onPotentialOpen()
                return mode != Mode.IGNORED
            }
            MotionEvent.ACTION_MOVE -> {
                lastRawY = event.rawY
                velocityTracker?.addMovement(event)
                when (mode) {
                    Mode.NONE -> {
                        val dx = abs(event.rawX - startX)
                        val dy = event.rawY - startY
                        val isHorizontalScrub = onBrightnessSwipe != null &&
                            dx > 22f * density && dx > abs(dy) * 1.75f
                        if (isHorizontalScrub) {
                            mode = Mode.BRIGHTNESS
                            scrubBrightness(v, event)
                        } else if (dy > touchSlop && dy > dx) {
                            mode = Mode.DRAG
                            android.util.Log.d(TAG, "drag start dy=$dy phase=${motion.phase}")
                            if (motion.beginOpenDrag(resolveExpandQs(v))) {
                                com.supershade.diagnostics.ShadeDiagnostics.onGestureRecognised(downEventTime, event.eventTime)
                            } else {
                                com.supershade.diagnostics.ShadeDiagnostics.event("open_refused", "phase=${motion.phase} dragging=${motion.isDragging} canOpen=${motion.canOpen()}")
                            }
                            // Catch up with the finger immediately: no slop-sized lag.
                            motion.dragBy(dy)
                            lastY = event.rawY
                        }
                    }
                    Mode.DRAG -> {
                        motion.dragBy(event.rawY - lastY)
                        lastY = event.rawY
                    }
                    Mode.BRIGHTNESS -> scrubBrightness(v, event)
                    Mode.IGNORED -> return false
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (mode != Mode.DRAG) motion.onPotentialOpenAborted()
                if (mode == Mode.DRAG) {
                    velocityTracker?.addMovement(event)
                    velocityTracker?.computeCurrentVelocity(1000)
                    android.util.Log.d(TAG, "up vy=${velocityTracker?.yVelocity} progress=${motion.progress}")
                    motion.endDrag(velocityTracker?.yVelocity ?: 0f)
                }
                reset()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                android.util.Log.d(TAG, "cancel mode=$mode")
                com.supershade.diagnostics.ShadeDiagnostics.event("strip_cancel", "${stripName(v)} mode=$mode")
                val quick = event.eventTime - downEventTime < 600
                when {
                    openOnSystemCancel && mode == Mode.DRAG -> {
                        onSystemTakeover?.invoke()
                        motion.completeOpenAfterSystemTakeover(resolveExpandQs(v))
                    }
                    // Stolen before our slop was reached: still a pull from the status bar —
                    // but only if the finger had started moving down. A cancel with no
                    // movement is something else (e.g. an app opening from a tap on a pop-up).
                    openOnSystemCancel && mode == Mode.NONE && quick && lastRawY - downRawY > 1f -> {
                        onSystemTakeover?.invoke()
                        motion.completeOpenAfterSystemTakeover(resolveExpandQs(v))
                    }
                    mode == Mode.DRAG -> motion.cancelDrag()
                    else -> motion.onPotentialOpenAborted()
                }
                reset()
                return true
            }
        }
        return false
    }

    private fun stripName(v: View): String =
        (v.rootView.layoutParams as? android.view.WindowManager.LayoutParams)?.title?.toString() ?: "strip"

    private fun reset() {
        mode = Mode.NONE
        lastBrightnessStep = -1
        velocityTracker?.recycle()
        velocityTracker = null
    }

    private fun scrubBrightness(v: View, event: MotionEvent) {
        val callback = onBrightnessSwipe ?: return
        val width = (v.rootView.width.takeIf { it > 0 } ?: context.resources.displayMetrics.widthPixels).coerceAtLeast(1)
        val level = ((event.rawX / width.toFloat()).coerceIn(0.04f, 1f) * 255).toInt()
        val step = level / 20
        if (step != lastBrightnessStep) {
            lastBrightnessStep = step
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        callback(level)
    }

    private fun resolveExpandQs(v: View): Boolean {
        val width = (v.rootView.width.takeIf { it > 0 } ?: context.resources.displayMetrics.widthPixels).coerceAtLeast(1)
        val ratio = startX / width.toFloat()
        val mode = splitGestureMode()
        val inCutoutDeadband = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val top = v.rootWindowInsets?.displayCutout?.boundingRectTop
            top != null && !top.isEmpty && startX >= top.left - 12 * density && startX <= top.right + 12 * density
        } else false
        return when {
            mode == SplitGestureMode.ALWAYS_NOTIFICATIONS -> false
            mode == SplitGestureMode.ALWAYS_QUICK_SETTINGS -> true
            mode.isTogether -> false
            inCutoutDeadband -> false
            mode == SplitGestureMode.SEPARATE_30_70 -> ratio < 0.30f
            mode == SplitGestureMode.SEPARATE_50_50 -> ratio > 0.50f
            mode == SplitGestureMode.SEPARATE_70_30 -> ratio > 0.70f
            else -> false
        }
    }
}
