package com.supershade.overlay

import android.os.Build
import android.view.View
import android.view.WindowInsets

/** Shared sizing for the invisible swipe-capture strips. */
object CaptureStrip {
    /**
     * Height while an app hides the status bar (games, video): just the very edge, so the app's
     * own buttons along the top stay tappable and a swipe from the edge still opens the shade.
     */
    private const val FULLSCREEN_DP = 6

    fun height(normalPx: Int, fullscreen: Boolean, density: Float): Int =
        if (fullscreen) minOf(normalPx, (FULLSCREEN_DP * density).toInt()) else normalPx

    /** Reports when the status bar is hidden or shown. Android 11+; older versions never report. */
    fun watchFullscreen(view: View, onChange: (Boolean) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        view.setOnApplyWindowInsetsListener { _, insets ->
            onChange(!insets.isVisible(WindowInsets.Type.statusBars()))
            insets
        }
    }
}
