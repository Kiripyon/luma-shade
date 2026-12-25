package com.supershade.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import com.supershade.settings.SplitGestureMode

/**
 * An invisible touch-capture strip covering the status bar height plus a small margin.
 * The status bar window sits above it, so in practice it receives swipes that start just
 * below the status bar. Touches are handled by [ShadeDragTracker], which makes the shade
 * follow the finger from the first few pixels.
 *
 * The strip deliberately does not request a refresh rate: an always-visible window with a
 * refresh-rate vote would hold the display at its maximum rate all day.
 */
class GestureOverlay(
    private val context: Context,
    motion: ShadeMotionController,
    splitGestureMode: () -> SplitGestureMode = { SplitGestureMode.SEPARATE_70_30 },
    onBrightnessSwipe: ((Int) -> Unit)? = null,
) {

    private val windowManager = context.getSystemService(WindowManager::class.java)
    private var overlayView: View? = null
    private var fullscreen = false
    private val tracker = ShadeDragTracker(context, motion, splitGestureMode, onBrightnessSwipe)

    private fun captureHeight(): Int {
        val extra = (20 * context.resources.displayMetrics.density).toInt()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val top = windowManager?.currentWindowMetrics?.windowInsets
                    ?.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars())?.top ?: 0
                if (top > 0) return top + extra
            } catch (_: Throwable) {}
        }
        val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        val h = if (resId > 0) context.resources.getDimensionPixelSize(resId) else 0
        return h.coerceAtLeast((28 * context.resources.displayMetrics.density).toInt()) + extra
    }

    private fun buildParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        CaptureStrip.height(captureHeight(), fullscreen, context.resources.displayMetrics.density),
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        title = "LumaShadeGestureStrip"
    }

    fun attach() {
        if (overlayView != null) return
        val view = View(context).apply { setOnTouchListener(tracker) }
        overlayView = view
        CaptureStrip.watchFullscreen(view) { hidden ->
            if (hidden != fullscreen) {
                fullscreen = hidden
                // Posted: resizing a window from inside its own insets pass is not safe.
                view.post { onConfigurationChanged() }
            }
        }
        try {
            windowManager?.addView(view, buildParams())
            view.post {
                val loc = IntArray(2); view.getLocationOnScreen(loc)
                com.supershade.diagnostics.ShadeDiagnostics.setStatus(
                    "below_bar_strip", "attached top=${loc[1]}px height=${view.height}px")
            }
        } catch (_: Exception) {}
    }

    /** Hidden while the shade is settled open so it can never sit on top of the panel. */
    fun setVisible(visible: Boolean) {
        overlayView?.visibility = if (visible) View.VISIBLE else View.INVISIBLE
    }

    /** Fold/unfold or rotation: the status bar height may have changed. */
    fun onConfigurationChanged() {
        val view = overlayView ?: return
        if (!view.isAttachedToWindow) return
        try { windowManager?.updateViewLayout(view, buildParams()) } catch (_: Exception) {}
    }

    fun detach() {
        overlayView?.let { view ->
            try {
                if (view.isAttachedToWindow) windowManager?.removeViewImmediate(view)
            } catch (_: Throwable) {}
        }
        overlayView = null
    }
}
