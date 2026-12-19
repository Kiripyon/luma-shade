package com.supershade.service

import android.app.KeyguardManager
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.Chronometer
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.supershade.domain.notification.model.NowKind
import com.supershade.domain.notification.model.ShadeNotification

/**
 * Now bar on the status bar: while the shade is closed, a small black pill at the top of the
 * screen shows the most important live item (call, screen recording, timer, navigation) with a
 * ticking time. Tap it to open the shade, where the full card is. On a phone with a camera hole at
 * the top centre the pill wraps around it, icon on one side and time on the other.
 *
 * It uses the accessibility service's overlay (which sits above the status bar) when that's
 * running, otherwise an ordinary overlay just below the status bar. Nothing runs while no live
 * item exists; the Chronometer only ticks while the pill is on screen.
 */
class StatusBarNowPill(private val context: Context, private val onTap: () -> Unit) {

    private var wm: WindowManager? = null
    private var root: LinearLayout? = null
    private var icon: ImageView? = null
    private var clock: Chronometer? = null
    private var label: TextView? = null
    private var shownKey: String? = null
    private var barHidden = false

    private val density = context.resources.displayMetrics.density
    private fun dp(v: Float) = (v * density).toInt()

    /** Shows [item] (or hides the pill for null). Call on the main thread. */
    fun update(item: ShadeNotification?) {
        val keyguard = context.getSystemService(KeyguardManager::class.java)
        if (item == null || keyguard?.isKeyguardLocked == true) {
            hide()
            return
        }
        if (root == null) attach() ?: return
        bind(item)
        root?.visibility = if (barHidden) View.GONE else View.VISIBLE
    }

    fun hide() {
        val r = root ?: return
        clock?.stop()
        runCatching { wm?.removeViewImmediate(r) }
        root = null; icon = null; clock = null; label = null; shownKey = null
    }

    private fun attach(): Unit? {
        val a11y = SuperShadeAccessibilityService.instance
        val host: Context = a11y ?: context
        val windowManager = host.getSystemService(WindowManager::class.java) ?: return null
        val overStatusBar = a11y != null
        val statusBar = statusBarHeight(windowManager)
        val pillHeight = (statusBar - dp(6f)).coerceIn(dp(22f), dp(32f))
        val cutout = centreCutout(windowManager)

        val bg = GradientDrawable().apply {
            setColor(Color.BLACK)
            cornerRadius = pillHeight / 2f
        }
        val iv = ImageView(host)
        val ch = Chronometer(host).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
            fontFeatureSettings = "tnum"
        }
        val tv = TextView(host).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            maxWidth = dp(110f)
        }
        val layout = LinearLayout(host).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = bg
            setPadding(dp(8f), 0, dp(8f), 0)
            // Equal halves either side, so a centre camera hole sits in the gap between them.
            val half = dp(if (cutout != null) 64f else 0f)
            addView(android.widget.FrameLayout(host).apply {
                addView(iv, android.widget.FrameLayout.LayoutParams(dp(16f), dp(16f), Gravity.CENTER_VERTICAL or Gravity.END))
            }, LinearLayout.LayoutParams(if (cutout != null) half else LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT))
            addView(View(host), LinearLayout.LayoutParams(if (cutout != null) cutout + dp(14f) else dp(6f), 1))
            addView(android.widget.FrameLayout(host).apply {
                addView(ch, android.widget.FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_VERTICAL or Gravity.START))
                addView(tv, android.widget.FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_VERTICAL or Gravity.START))
            }, LinearLayout.LayoutParams(if (cutout != null) half else LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT))
            setOnClickListener { onTap() }
            contentDescription = "Live activity. Tap to open the shade."
            // Hide while an app has the status bar hidden (videos, games).
            setOnApplyWindowInsetsListener { v, insets ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    barHidden = !insets.isVisible(WindowInsets.Type.statusBars())
                    v.visibility = if (barHidden) View.GONE else View.VISIBLE
                }
                insets
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            pillHeight,
            if (overStatusBar) WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            else WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = if (overStatusBar) ((statusBar - pillHeight) / 2).coerceAtLeast(0) else statusBar + dp(4f)
            title = "LumaNowPill"
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
                fitInsetsSides = 0
            }
        }
        return runCatching {
            windowManager.addView(layout, params)
            wm = windowManager; root = layout; icon = iv; clock = ch; label = tv
            com.supershade.diagnostics.ShadeDiagnostics.event("now_pill", "shown over_status_bar=$overStatusBar")
        }.onFailure {
            com.supershade.diagnostics.ShadeDiagnostics.event("now_pill", "failed ${it.javaClass.simpleName}")
        }.getOrNull()
    }

    private fun bind(item: ShadeNotification) {
        val ch = clock ?: return
        val tv = label ?: return
        val iv = icon ?: return
        if (shownKey != item.key) {
            shownKey = item.key
            val accent = when (item.nowKind) {
                NowKind.CALL -> 0xFF34C759.toInt()
                NowKind.RECORDING -> 0xFFFF453A.toInt()
                NowKind.TIMER -> 0xFFFF9F0A.toInt()
                else -> 0xFF4F8DFF.toInt()
            }
            val smallIcon = runCatching { item.smallIcon?.loadDrawable(context) }.getOrNull()
            iv.setImageDrawable(smallIcon)
            iv.setColorFilter(accent)
        }
        // A ticking time when the notification has one; otherwise its short text (navigation).
        val base = item.chronometerBase
        val countdown = item.chronometerCountDown
        val elapsedBase = when {
            base != null -> SystemClock.elapsedRealtime() + (base - System.currentTimeMillis())
            item.nowKind == NowKind.CALL || item.nowKind == NowKind.RECORDING ->
                SystemClock.elapsedRealtime() - (System.currentTimeMillis() - item.postTime).coerceAtLeast(0)
            else -> null
        }
        if (elapsedBase != null) {
            tv.visibility = View.GONE
            ch.visibility = View.VISIBLE
            ch.isCountDown = countdown
            ch.base = elapsedBase
            ch.start()
        } else {
            ch.stop()
            ch.visibility = View.GONE
            tv.visibility = View.VISIBLE
            tv.text = item.title.ifBlank { item.text }
        }
    }

    private fun statusBarHeight(windowManager: WindowManager): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val top = windowManager.currentWindowMetrics.windowInsets
                    .getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
                if (top > 0) return top
            }
        }
        val id = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) context.resources.getDimensionPixelSize(id) else dp(28f)
    }

    /** Width of a camera hole at the top centre of the screen, if there is one. */
    private fun centreCutout(windowManager: WindowManager): Int? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return runCatching {
            val metrics = windowManager.currentWindowMetrics
            val rect = metrics.windowInsets.displayCutout?.boundingRectTop ?: return null
            if (rect.isEmpty) return null
            val centre = metrics.bounds.width() / 2
            if (kotlin.math.abs(rect.centerX() - centre) < dp(24f)) rect.width() else null
        }.getOrNull()
    }

    companion object {
        /** Which live item the pill shows: calls first, then recordings, timers, navigation. */
        fun pick(items: List<ShadeNotification>): ShadeNotification? {
            val order = listOf(NowKind.CALL, NowKind.RECORDING, NowKind.TIMER, NowKind.NAVIGATION)
            return items.filter { it.nowKind in order }.minByOrNull { order.indexOf(it.nowKind) }
        }
    }
}
