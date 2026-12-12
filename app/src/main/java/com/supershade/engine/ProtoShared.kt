package com.supershade.engine

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.view.Choreographer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import kotlin.math.exp

/** Colours shared by prototypes A/B/C (taken from the One UI shade theme). */
data class ProtoPalette(
    val panel: Int,
    val card: Int,
    val tileOff: Int,
    val primary: Int,
    val onPrimary: Int,
    val text: Int,
    val textSecondary: Int,
    val dark: Boolean,
) {
    companion object {
        fun of(context: Context, opacity: Float): ProtoPalette {
            val dark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            val a = (opacity.coerceIn(0.2f, 1f) * 255).toInt() shl 24
            return if (dark) ProtoPalette(
                panel = a or 0x55545A, card = (0x99 shl 24) or 0x303139, tileOff = (0x99 shl 24) or 0x777780,
                primary = 0xFF2575FC.toInt(), onPrimary = 0xFFFFFFFF.toInt(),
                text = 0xFFF2F4F8.toInt(), textSecondary = 0xFFA5ACB8.toInt(), dark = true,
            ) else ProtoPalette(
                panel = a or 0xF8FAFD, card = (0x99 shl 24) or 0xE8EDF4, tileOff = (0xCC shl 24) or 0xD6DBE4,
                primary = 0xFF006495.toInt(), onPrimary = 0xFFFFFFFF.toInt(),
                text = 0xFF191C20.toInt(), textSecondary = 0xFF43474E.toInt(), dark = false,
            )
        }
    }
}

/** Same icon choice for every engine. */
fun iconForTile(id: String): ImageVector {
    val t = id.lowercase()
    return when {
        "wifi" in t || "internet" in t -> Icons.Filled.Wifi
        "bt" in t || "bluetooth" in t -> Icons.Filled.Bluetooth
        "flash" in t || "torch" in t -> Icons.Filled.FlashlightOn
        "rotat" in t -> Icons.Filled.ScreenRotation
        "dnd" in t -> Icons.Filled.DoNotDisturbOn
        "sound" in t || "volume" in t || "ringer" in t -> Icons.Filled.VolumeUp
        "airplane" in t -> Icons.Filled.Flight
        "location" in t -> Icons.Filled.LocationOn
        "hotspot" in t -> Icons.Filled.WifiTethering
        "cell" in t || "data" in t -> Icons.Filled.SignalCellularAlt
        "bright" in t -> Icons.Filled.BrightnessMedium
        else -> Icons.Filled.Tune
    }
}

/**
 * Draws a Material ImageVector as a plain Drawable (path data only; no composition), so
 * the View engine uses the identical icons without a ComposeView.
 */
class VectorPathDrawable(vector: ImageVector, color: Int) : Drawable() {
    private val path = Path()
    private val scaled = Path()
    private val matrix = Matrix()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private val viewport = vector.viewportWidth

    init {
        fun walk(group: VectorGroup) {
            for (i in 0 until group.size) {
                when (val node = group[i]) {
                    is VectorPath -> path.addPath(node.pathData.toPath().asAndroidPath())
                    is VectorGroup -> walk(node)
                }
            }
        }
        walk(vector.root)
    }

    fun setColor(c: Int) { if (paint.color != c) { paint.color = c; invalidateSelf() } }

    override fun onBoundsChange(bounds: android.graphics.Rect) {
        val s = bounds.width() / viewport
        matrix.setScale(s, s)
        matrix.postTranslate(bounds.left.toFloat(), bounds.top.toFloat())
        path.transform(matrix, scaled)
    }

    override fun draw(canvas: Canvas) = canvas.drawPath(scaled, paint)
    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * Critically damped spring (no overshoot) driven by Choreographer, used for the Quick
 * Settings expansion in the View engine. Starts from the current value and the finger's
 * velocity; [animateTo] can be called again mid-flight without a jump.
 */
class CriticalSpring(private val stiffness: Float = 500f, private val onUpdate: (Float) -> Unit) {
    var value = 0f; private set
    private var target = 0f
    private var startValue = 0f
    private var startVelocity = 0f
    private var startNanos = 0L
    private var running = false
    private val omega get() = kotlin.math.sqrt(stiffness)

    private val callback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            if (startNanos == 0L) startNanos = frameTimeNanos
            val t = (frameTimeNanos - startNanos) / 1e9f
            val x0 = startValue - target
            val w = omega
            val e = exp(-w * t)
            val x = (x0 + (startVelocity + w * x0) * t) * e
            value = target + x
            if (kotlin.math.abs(x) < 0.0008f && t > 0.05f) {
                value = target; running = false
            } else {
                Choreographer.getInstance().postFrameCallback(this)
            }
            onUpdate(value)
        }
    }

    /** Velocity in units per second at the current value (for handing over to a drag). */
    fun velocityNow(): Float {
        if (!running) return 0f
        val t = (System.nanoTime() - startNanos) / 1e9f
        val x0 = startValue - target
        val w = omega
        return ((startVelocity + w * x0) - w * (x0 + (startVelocity + w * x0) * t)) * exp(-w * t)
    }

    fun snapTo(v: Float) { stop(); value = v; onUpdate(v) }

    fun stop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(callback)
    }

    fun animateTo(to: Float, velocity: Float = velocityNow()) {
        stop()
        target = to; startValue = value; startVelocity = velocity; startNanos = 0L
        running = true
        Choreographer.getInstance().postFrameCallback(callback)
    }
}
