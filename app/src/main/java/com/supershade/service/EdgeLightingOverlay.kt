package com.supershade.service

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.SweepGradient
import android.os.Build
import android.os.PowerManager
import android.view.View
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap

/** When edge lighting plays, relative to Luma's pop-up cards. */
enum class EdgeLightingMode(val id: String, val label: String, val description: String) {
    OFF("off", "Off", "No edge lighting"),
    WITH_POPUPS("with", "With pop-ups", "The edges glow as a pop-up appears"),
    INSTEAD("instead", "Instead", "Only the edges glow; calls still pop up");

    companion object {
        fun from(id: String?) = entries.firstOrNull { it.id == id } ?: OFF
    }
}

/**
 * One UI-style edge lighting: a soft glow traced around the screen's rounded edges in the app's
 * colour when a notification arrives. A short-lived, untouchable overlay window that is only
 * added while it plays (about two seconds) and removed straight after, so it costs nothing idle.
 */
class EdgeLightingOverlay(private val context: Context) {

    private val wm = context.getSystemService(WindowManager::class.java)
    private var view: GlowView? = null
    private val colours = HashMap<String, Int>()

    fun flash(packageName: String) {
        val power = context.getSystemService(PowerManager::class.java)
        if (power?.isInteractive == false) return
        val colour = colours.getOrPut(packageName) { appColour(packageName) }
        val existing = view
        if (existing != null) {
            existing.restart(colour)
            return
        }
        val v = GlowView(context, colour, cornerRadiusPx()) { remove() }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            title = "LumaEdgeLighting"
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) fitInsetsTypes = 0
        }
        runCatching {
            wm.addView(v, params)
            view = v
            v.start()
            com.supershade.diagnostics.ShadeDiagnostics.event("edge_lighting", "shown")
        }.onFailure { com.supershade.diagnostics.ShadeDiagnostics.event("edge_lighting", "failed ${it.javaClass.simpleName}") }
    }

    fun remove() {
        val v = view ?: return
        view = null
        v.stop()
        runCatching { wm.removeViewImmediate(v) }
    }

    /** The screen's own corner radius where Android reports it, so the glow hugs the glass. */
    private fun cornerRadiusPx(): Float {
        val fallback = 40f * context.resources.displayMetrics.density
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return fallback
        return runCatching {
            val insets = wm.currentWindowMetrics.windowInsets
            insets.getRoundedCorner(android.view.RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat()
        }.getOrNull()?.takeIf { it > 0f } ?: fallback
    }

    /** A bright, saturated colour from the app's icon (Discord blue, Instagram pink…). */
    private fun appColour(packageName: String): Int = runCatching {
        val bmp = context.packageManager.getApplicationIcon(packageName).toBitmap(32, 32)
        var best = 0
        var bestScore = 0f
        val hsl = FloatArray(3)
        for (y in 0 until bmp.height step 2) for (x in 0 until bmp.width step 2) {
            val c = bmp.getPixel(x, y)
            if (Color.alpha(c) < 200) continue
            ColorUtils.colorToHSL(c, hsl)
            val score = hsl[1] * (1f - kotlin.math.abs(hsl[2] - 0.55f))
            if (score > bestScore) { bestScore = score; best = c }
        }
        if (bestScore < 0.15f) DEFAULT_COLOUR else {
            ColorUtils.colorToHSL(best, hsl)
            hsl[2] = hsl[2].coerceIn(0.50f, 0.65f)
            ColorUtils.HSLToColor(hsl)
        }
    }.getOrDefault(DEFAULT_COLOUR)

    private class GlowView(
        context: Context,
        private var colour: Int,
        private val radius: Float,
        private val onDone: () -> Unit,
    ) : View(context) {
        private val density = context.resources.displayMetrics.density
        private val rect = RectF()
        private val matrix = Matrix()
        private val paints = listOf(14f to 0.18f, 8f to 0.35f, 3.5f to 1f).map { (w, a) ->
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * density
                alpha = (a * 255).toInt()
            }
        }
        private var shader: SweepGradient? = null
        private var progress = 0f
        private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = TOTAL_MS
            interpolator = LinearInterpolator()
            addUpdateListener { progress = it.animatedValue as Float; invalidate() }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) { onDone() }
            })
        }

        fun start() = animator.start()
        fun stop() = animator.cancel().also { animator.removeAllListeners() }
        fun restart(newColour: Int) {
            colour = newColour
            shader = null
            animator.currentPlayTime = (TOTAL_MS * 0.1f).toLong()
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { shader = null }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return
            val inset = 2f * density
            rect.set(inset, inset, w - inset, h - inset)
            val s = shader ?: SweepGradient(w / 2f, h / 2f,
                intArrayOf(colour, Color.WHITE, colour, ColorUtils.setAlphaComponent(colour, 90), colour),
                floatArrayOf(0f, 0.08f, 0.2f, 0.6f, 1f),
            ).also { shader = it }
            // Two laps of the bright spot; fade in over the first 12%, out over the last 25%.
            matrix.setRotate(progress * 720f - 90f, w / 2f, h / 2f)
            s.setLocalMatrix(matrix)
            val fade = when {
                progress < 0.12f -> progress / 0.12f
                progress > 0.75f -> (1f - progress) / 0.25f
                else -> 1f
            }.coerceIn(0f, 1f)
            val r = (radius - inset).coerceAtLeast(0f)
            paints.forEachIndexed { i, p ->
                p.shader = s
                p.alpha = (fade * 255 * listOf(0.18f, 0.35f, 1f)[i]).toInt()
                canvas.drawRoundRect(rect, r, r, p)
            }
        }
    }

    private companion object {
        const val TOTAL_MS = 2_200L
        const val DEFAULT_COLOUR = 0xFF4F8DFF.toInt()
    }
}
