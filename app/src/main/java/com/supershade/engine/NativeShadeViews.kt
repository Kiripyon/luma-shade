package com.supershade.engine

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.supershade.domain.notification.model.ShadeNotification
import com.supershade.domain.tile.TileDefinition
import com.supershade.haptics.SuperHaptics
import com.supershade.overlay.DismissReason
import com.supershade.overlay.ShadeMotionController
import com.supershade.ui.shade.AppInfoCache
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

internal fun Context.dp(v: Float): Float = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)
internal fun Context.dpi(v: Float): Int = dp(v).roundToInt()

private val iconExecutor = Executors.newSingleThreadExecutor { r -> Thread(r, "LumaIconLoader").apply { priority = Thread.MIN_PRIORITY } }

/** Round Quick Settings button (collapsed row). Pure custom drawing, no child views. */
@SuppressLint("ViewConstructor")
class CircleToggleView(context: Context) : View(context) {
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private var icon: VectorPathDrawable? = null
    private var palette: ProtoPalette? = null
    var tile: TileDefinition? = null; private set

    init { isClickable = true; isHapticFeedbackEnabled = false }

    fun bind(t: TileDefinition, p: ProtoPalette) {
        if (t == tile && p == palette) return
        val iconChanged = tile?.id != t.id
        tile = t; palette = p
        if (iconChanged || icon == null) icon = VectorPathDrawable(iconForTile(t.id), 0)
        bg.color = if (t.isActive) p.primary else p.tileOff
        icon?.setColor(if (t.isActive) p.onPrimary else p.text)
        contentDescription = t.label
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val s = (w * 0.42f).toInt()
        icon?.setBounds((w - s) / 2, (h - s) / 2, (w + s) / 2, (h + s) / 2)
    }

    override fun onDraw(canvas: Canvas) {
        val r = width.coerceAtMost(height) / 2f
        canvas.drawCircle(width / 2f, height / 2f, r, bg)
        icon?.let {
            if (it.bounds.isEmpty) onSizeChanged(width, height, 0, 0)
            it.draw(canvas)
        }
    }
}

/** Wide tile (expanded grid): rounded rect, icon, label, state. Custom drawn. */
@SuppressLint("ViewConstructor")
class WideTileView(context: Context) : View(context) {
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val iconBg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = context.dp(14f); typeface = Typeface.DEFAULT_BOLD }
    private val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = context.dp(12f) }
    private val rect = RectF()
    private var icon: VectorPathDrawable? = null
    var tile: TileDefinition? = null; private set
    private var palette: ProtoPalette? = null

    init { isClickable = true; isHapticFeedbackEnabled = false }

    fun bind(t: TileDefinition, p: ProtoPalette) {
        if (t == tile && p == palette) return
        if (tile?.id != t.id || icon == null) icon = VectorPathDrawable(iconForTile(t.id), 0)
        tile = t; palette = p
        bg.color = if (t.isActive) p.primary else p.card
        iconBg.color = if (t.isActive) p.onPrimary and 0x33FFFFFF else p.tileOff
        icon?.setColor(if (t.isActive) p.onPrimary else p.text)
        label.color = if (t.isActive) p.onPrimary else p.text
        sub.color = if (t.isActive) p.onPrimary else p.textSecondary
        contentDescription = t.label
        requestIconBounds = true
        invalidate()
    }

    private var requestIconBounds = true

    override fun onDraw(canvas: Canvas) {
        val c = context
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(rect, c.dp(22f), c.dp(22f), bg)
        val circle = c.dp(36f)
        val cx = c.dp(12f) + circle / 2; val cy = height / 2f
        canvas.drawCircle(cx, cy, circle / 2, iconBg)
        icon?.let {
            if (requestIconBounds) {
                val s = c.dpi(20f)
                it.setBounds((cx - s / 2).toInt(), (cy - s / 2).toInt(), (cx + s / 2).toInt(), (cy + s / 2).toInt())
                requestIconBounds = false
            }
            it.draw(canvas)
        }
        val t = tile ?: return
        val x = cx + circle / 2 + c.dp(10f)
        val avail = width - x - c.dp(10f)
        val title = TextUtils.ellipsize(t.label, android.text.TextPaint(label), avail, TextUtils.TruncateAt.END)
        canvas.drawText(title, 0, title.length, x, cy - c.dp(2f), label)
        val state = t.subtitle ?: if (t.isActive) "On" else "Off"
        val st = TextUtils.ellipsize(state, android.text.TextPaint(sub), avail, TextUtils.TruncateAt.END)
        canvas.drawText(st, 0, st.length, x, cy + c.dp(15f), sub)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { requestIconBounds = true }
}

/** One UI pill brightness slider. Handles its own drag; never lets the panel steal it. */
@SuppressLint("ViewConstructor")
class BrightnessBarView(context: Context, private val haptics: SuperHaptics?, private val onChange: (Int) -> Unit) : View(context) {
    private val track = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val icon = VectorPathDrawable(Icons.Filled.BrightnessMedium, 0)
    private var level = 128
    private var lastStep = -1

    fun bind(brightness: Int, p: ProtoPalette) {
        track.color = p.tileOff
        fill.color = p.primary
        icon.setColor(p.onPrimary)
        if (brightness != level) { level = brightness; invalidate() }
    }

    override fun onDraw(canvas: Canvas) {
        val r = height / 2f
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(rect, r, r, track)
        val fw = (height + (width - height) * (level / 255f)).coerceIn(height.toFloat(), width.toFloat())
        rect.set(0f, 0f, fw, height.toFloat())
        canvas.drawRoundRect(rect, r, r, fill)
        val s = (height * 0.5f).toInt()
        val l = ((height - s) / 2)
        icon.setBounds(l, l, l + s, l + s)
        icon.draw(canvas)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> parent?.requestDisallowInterceptTouchEvent(true)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { lastStep = -1; return true }
        }
        val f = ((event.x - height / 2f) / (width - height).coerceAtLeast(1)).coerceIn(0f, 1f)
        val v = (1 + f * 254).roundToInt()
        if (v != level) {
            level = v; invalidate(); onChange(v)
            val step = v / 13
            if (step != lastStep) { if (lastStep >= 0) haptics?.sliderTick(isBoundary = v <= 1 || v >= 255); lastStep = step }
        }
        return true
    }
}

/** Notification card view holder (plain Views; layout once, rebind only text/icons). */
private class NotificationHolder(val root: LinearLayout) : RecyclerView.ViewHolder(root) {
    val icon = ImageView(root.context)
    val app = TextView(root.context)
    val time = TextView(root.context)
    val title = TextView(root.context)
    val body = TextView(root.context)
    var boundKey: String? = null
}

private val diff = object : DiffUtil.ItemCallback<ShadeNotification>() {
    override fun areItemsTheSame(a: ShadeNotification, b: ShadeNotification) = a.key == b.key
    override fun areContentsTheSame(a: ShadeNotification, b: ShadeNotification) =
        a.title == b.title && a.text == b.text && a.postTime == b.postTime && a.packageName == b.packageName
}

class NotificationCardsAdapter(
    private val onClick: (ShadeNotification) -> Unit,
) : ListAdapter<ShadeNotification, RecyclerView.ViewHolder>(diff) {
    var palette: ProtoPalette? = null

    init { setHasStableIds(true) }
    override fun getItemId(position: Int): Long = getItem(position).key.hashCode().toLong()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val c = parent.context
        val root = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(c.dpi(16f), c.dpi(12f), c.dpi(16f), c.dpi(14f))
            layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { setMargins(c.dpi(10f), c.dpi(3f), c.dpi(10f), c.dpi(3f)) }
            isClickable = true
        }
        val h = NotificationHolder(root)
        val header = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(h.icon, LinearLayout.LayoutParams(c.dpi(20f), c.dpi(20f)))
        h.app.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        h.app.setPadding(c.dpi(8f), 0, c.dpi(6f), 0)
        h.app.maxLines = 1
        header.addView(h.app, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        h.time.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        header.addView(h.time)
        root.addView(header)
        h.title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        h.title.typeface = Typeface.DEFAULT_BOLD
        h.title.maxLines = 1; h.title.ellipsize = TextUtils.TruncateAt.END
        h.title.setPadding(0, c.dpi(6f), 0, 0)
        root.addView(h.title)
        h.body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        h.body.maxLines = 2; h.body.ellipsize = TextUtils.TruncateAt.END
        root.addView(h.body)
        return h
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val h = holder as NotificationHolder
        val n = getItem(position)
        val p = palette ?: return
        val c = h.root.context
        (h.root.background as? GradientDrawable)?.setColor(p.card) ?: run {
            h.root.background = GradientDrawable().apply { cornerRadius = c.dp(24f); setColor(p.card) }
        }
        h.app.setTextColor(p.textSecondary); h.time.setTextColor(p.textSecondary)
        h.title.setTextColor(p.text); h.body.setTextColor(p.textSecondary)
        h.title.text = n.title
        h.body.text = n.text
        h.body.visibility = if (n.text.isBlank()) View.GONE else View.VISIBLE
        h.time.text = relativeTime(n.postTime)
        h.root.setOnClickListener { onClick(n) }
        h.boundKey = n.key
        val cachedLabel = AppInfoCache.cachedLabel(n.packageName)
        val cachedIcon = AppInfoCache.cachedIcon(n.packageName, 48)
        h.app.text = cachedLabel ?: ""
        if (cachedIcon != null) h.icon.setImageBitmap(cachedIcon.asAndroidBitmap()) else h.icon.setImageDrawable(null)
        if (cachedLabel == null || cachedIcon == null) {
            val key = n.key; val pkg = n.packageName; val app = c.applicationContext
            iconExecutor.execute {
                val label = AppInfoCache.label(app, pkg)
                val icon = AppInfoCache.icon(app, pkg, 48)
                h.root.post {
                    if (h.boundKey == key) {
                        h.app.text = label
                        icon?.let { h.icon.setImageBitmap(it.asAndroidBitmap()) }
                    }
                }
            }
        }
    }

    private fun relativeTime(t: Long): String {
        val m = (System.currentTimeMillis() - t) / 60000
        return when { m < 1 -> "now"; m < 60 -> "${m}m"; m < 1440 -> "${m / 60}h"; else -> "${m / 1440}d" }
    }
}

/**
 * The prototype panel. Positions are computed once per size change; collapsing and
 * expanding Quick Settings only changes alpha/translation (RenderNode properties), never
 * layout. Touch arbitration follows SystemUI's model: the list scrolls while it can; once
 * it is at its edge, the panel (or the QS expansion) takes the gesture.
 */
@SuppressLint("ViewConstructor")
class NativeShadePanel(
    context: Context,
    private val motion: ShadeMotionController,
    private val haptics: SuperHaptics?,
    onToggle: (TileDefinition) -> Unit,
    onBrightness: (Int) -> Unit,
    onNotification: (ShadeNotification) -> Unit,
    onNotificationDismissed: (String) -> Unit,
) : ViewGroup(context) {

    private val time = TextClock(context).apply {
        format12Hour = "h:mm"; format24Hour = "H:mm"
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 38f); typeface = Typeface.DEFAULT_BOLD
    }
    private val date = TextClock(context).apply {
        format12Hour = "EEE, MMM d"; format24Hour = "EEE, d MMM"
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
    }
    private val circles = List(6) { CircleToggleView(context) }
    private val wides = List(6) { WideTileView(context) }
    val brightness = BrightnessBarView(context, haptics, onBrightness)
    val adapter = NotificationCardsAdapter(onNotification)
    val list = RecyclerView(context).apply {
        layoutManager = LinearLayoutManager(context)
        adapter = this@NativeShadePanel.adapter
        overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        clipToPadding = false
        setPadding(0, 0, 0, context.dpi(8f))
        itemAnimator?.changeDuration = 0
    }
    private val handle = View(context)
    private val panelBg = GradientDrawable()
    private var palette: ProtoPalette? = null

    // geometry
    private var insetTop = 0
    private var insetBottom = 0
    private var rowBottom = 0
    private var gridBottom = 0
    private var expansion = 0f
    private val qsSpring = CriticalSpring(stiffness = 500f) { applyExpansion(it) }

    init {
        clipChildren = true
        background = panelBg
        addView(time); addView(date)
        circles.forEach { v -> addView(v); v.setOnClickListener { press(v.tile, onToggle) } }
        wides.forEach { v -> addView(v); v.setOnClickListener { press(v.tile, onToggle) } }
        addView(brightness); addView(list); addView(handle)
        handle.setOnClickListener { haptics?.sheetDetent(); motion.dismiss(DismissReason.SWIPE) }
        ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, t: RecyclerView.ViewHolder) = false
            override fun onSwiped(vh: RecyclerView.ViewHolder, direction: Int) {
                val pos = vh.bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    haptics?.notificationDismissCommit()
                    onNotificationDismissed(adapter.currentList[pos].key)
                }
            }
        }).attachToRecyclerView(list)
        applyExpansion(0f)
    }

    private fun press(t: TileDefinition?, onToggle: (TileDefinition) -> Unit) {
        t ?: return
        if (t.isActive) haptics?.tileToggleOff() else haptics?.tileToggleOn()
        onToggle(t)
    }

    // A translucent ViewGroup with alpha < 1 would otherwise be rendered into an offscreen
    // layer during the fade-in (same reasoning as ModulateAlpha in the Compose shade).
    override fun hasOverlappingRendering(): Boolean = false

    fun setInsets(top: Int, bottom: Int) {
        if (top != insetTop || bottom != insetBottom) { insetTop = top; insetBottom = bottom; requestLayout() }
    }

    fun bind(tiles: List<TileDefinition>, notifications: List<ShadeNotification>, level: Int, p: ProtoPalette) {
        if (p != palette) {
            palette = p
            panelBg.setColor(p.panel)
            time.setTextColor(p.text); date.setTextColor(p.textSecondary)
            handle.background = GradientDrawable().apply { cornerRadius = context.dp(3f); setColor(p.textSecondary) }
            adapter.palette = p
            adapter.notifyItemRangeChanged(0, adapter.itemCount)
        }
        val six = tiles.take(6)
        circles.forEachIndexed { i, v -> if (i < six.size) { v.visibility = VISIBLE; v.bind(six[i], p) } else v.visibility = GONE }
        wides.forEachIndexed { i, v -> if (i < six.size) v.bind(six[i], p) }
        brightness.bind(level, p)
        adapter.submitList(notifications.take(60))
    }

    // ------------------------------------------------------------ layout (once per size)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = MeasureSpec.getSize(heightMeasureSpec)
        val c = context
        val inner = w - c.dpi(28f)
        fun exact(v: Int) = MeasureSpec.makeMeasureSpec(v, MeasureSpec.EXACTLY)
        val wrap = MeasureSpec.makeMeasureSpec(inner, MeasureSpec.AT_MOST)
        time.measure(wrap, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
        date.measure(wrap, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
        val circle = c.dpi(52f)
        circles.forEach { it.measure(exact(circle), exact(circle)) }
        val wideW = (inner - c.dpi(10f)) / 2
        wides.forEach { it.measure(exact(wideW), exact(c.dpi(64f))) }
        brightness.measure(exact(inner), exact(c.dpi(46f)))
        handle.measure(exact(c.dpi(44f)), exact(c.dpi(5f)))
        val headerBottom = insetTop + c.dpi(8f) + time.measuredHeight
        rowBottom = headerBottom + c.dpi(14f) + circle
        gridBottom = headerBottom + c.dpi(14f) + 3 * c.dpi(64f) + 2 * c.dpi(10f)
        val listTop = rowBottom + c.dpi(12f) + c.dpi(46f) + c.dpi(10f)
        val listBottom = h - insetBottom - c.dpi(36f)
        list.measure(exact(w), exact(max(0, listBottom - listTop)))
        setMeasuredDimension(w, h)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val c = context
        val w = r - l; val h = b - t
        val left = c.dpi(14f)
        val top = insetTop + c.dpi(8f)
        time.layout(left, top, left + time.measuredWidth, top + time.measuredHeight)
        val dx = left + time.measuredWidth + c.dpi(10f)
        val dy = top + time.measuredHeight - date.measuredHeight - c.dpi(6f)
        date.layout(dx, dy, dx + date.measuredWidth, dy + date.measuredHeight)
        val rowTop = top + time.measuredHeight + c.dpi(14f)
        val visibleCircles = circles.count { it.visibility != GONE }.coerceAtLeast(1)
        val gap = if (visibleCircles > 1) (w - 2 * left - visibleCircles * circles[0].measuredWidth) / (visibleCircles - 1) else 0
        var x = left
        circles.forEach { v ->
            if (v.visibility == GONE) return@forEach
            v.layout(x, rowTop, x + v.measuredWidth, rowTop + v.measuredHeight); x += v.measuredWidth + gap
        }
        wides.forEachIndexed { i, v ->
            val col = i % 2; val row = i / 2
            val vx = left + col * (v.measuredWidth + c.dpi(10f))
            val vy = rowTop + row * (v.measuredHeight + c.dpi(10f))
            v.layout(vx, vy, vx + v.measuredWidth, vy + v.measuredHeight)
        }
        val bTop = rowBottom + c.dpi(12f)
        brightness.layout(left, bTop, left + brightness.measuredWidth, bTop + brightness.measuredHeight)
        val listTop = bTop + brightness.measuredHeight + c.dpi(10f)
        list.layout(0, listTop, w, listTop + list.measuredHeight)
        val hx = (w - handle.measuredWidth) / 2
        val hy = h - insetBottom - c.dpi(20f)
        handle.layout(hx, hy, hx + handle.measuredWidth, hy + handle.measuredHeight)
        applyExpansion(expansion)
    }

    // ------------------------------------------------------------ QS expansion (no layout)

    private fun applyExpansion(e: Float) {
        expansion = e.coerceIn(0f, 1f)
        val push = (gridBottom - rowBottom) * expansion
        circles.forEach { it.alpha = 1f - expansion; it.visibility = if (it.visibility == GONE) GONE else if (expansion >= 1f) INVISIBLE else VISIBLE }
        wides.forEach {
            it.alpha = expansion
            it.translationY = -context.dp(16f) * (1f - expansion)
            it.visibility = if (expansion <= 0f) INVISIBLE else VISIBLE
        }
        brightness.translationY = push
        list.translationY = push
    }

    fun collapseQs() { qsSpring.snapTo(0f) }

    // ------------------------------------------------------------ touch arbitration

    private enum class Drag { NONE, PANEL, QS }
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var drag = Drag.NONE
    private var downX = 0f
    private var downY = 0f
    private var lastY = 0f
    private var tracker: VelocityTracker? = null
    private var qsHapticAtHalf = false

    private fun inList(y: Float) = y >= list.top + list.translationY && y <= list.bottom

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x; downY = ev.y; lastY = ev.y; drag = Drag.NONE
                tracker?.recycle(); tracker = VelocityTracker.obtain().also { it.addMovement(ev) }
            }
            MotionEvent.ACTION_MOVE -> {
                tracker?.addMovement(ev)
                val dy = ev.y - downY; val dx = ev.x - downX
                if (abs(dy) > slop && abs(dy) > abs(dx)) {
                    val overList = inList(downY)
                    val listAtEnd = !list.canScrollVertically(1)
                    val listAtTop = !list.canScrollVertically(-1)
                    drag = when {
                        dy < 0 && (!overList || listAtEnd) -> if (expansion > 0f && !overList) Drag.QS else Drag.PANEL
                        dy > 0 && (!overList || listAtTop) -> if (expansion < 1f) Drag.QS else Drag.PANEL
                        else -> Drag.NONE
                    }
                    if (drag != Drag.NONE) {
                        lastY = ev.y
                        if (drag == Drag.PANEL) motion.beginCloseDrag() else { qsSpring.stop(); qsHapticAtHalf = expansion >= 0.5f }
                        parent?.requestDisallowInterceptTouchEvent(true)
                        return true
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { tracker?.recycle(); tracker = null }
        }
        return false
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(ev: MotionEvent): Boolean {
        tracker?.addMovement(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x; downY = ev.y; lastY = ev.y
                if (tracker == null) tracker = VelocityTracker.obtain().also { it.addMovement(ev) }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (drag == Drag.NONE) {
                    val dy = ev.y - downY
                    if (abs(dy) > slop) {
                        drag = if (dy > 0 && expansion < 1f) Drag.QS else if (dy < 0 && expansion > 0f) Drag.QS else Drag.PANEL
                        if (drag == Drag.PANEL) motion.beginCloseDrag() else qsSpring.stop()
                        lastY = ev.y
                    }
                    return true
                }
                val d = ev.y - lastY
                lastY = ev.y
                if (drag == Drag.PANEL) motion.dragBy(d) else {
                    applyExpansion(expansion + d / (gridBottom - rowBottom).coerceAtLeast(1))
                    val half = expansion >= 0.5f
                    if (half != qsHapticAtHalf) { qsHapticAtHalf = half; haptics?.sheetDetent() }
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                tracker?.computeCurrentVelocity(1000)
                val vy = tracker?.yVelocity ?: 0f
                when (drag) {
                    Drag.PANEL -> if (ev.actionMasked == MotionEvent.ACTION_UP) motion.endDrag(vy) else motion.cancelDrag()
                    Drag.QS -> {
                        val v = vy / (gridBottom - rowBottom).coerceAtLeast(1)
                        val fling = context.dp(350f) / (gridBottom - rowBottom).coerceAtLeast(1)
                        val target = when { v > fling -> 1f; v < -fling -> 0f; expansion >= 0.5f -> 1f; else -> 0f }
                        qsSpring.snapTo(expansion)
                        qsSpring.animateTo(target, v)
                    }
                    Drag.NONE -> Unit
                }
                drag = Drag.NONE
                tracker?.recycle(); tracker = null
                return true
            }
        }
        return true
    }
}
