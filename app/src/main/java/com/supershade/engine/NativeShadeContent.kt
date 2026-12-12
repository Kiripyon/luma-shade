package com.supershade.engine

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.view.Gravity
import android.view.SurfaceControl
import android.view.SurfaceControlViewHost
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.FrameLayout
import com.supershade.haptics.SuperHaptics
import com.supershade.overlay.DismissReason
import com.supershade.overlay.ShadeMotionController
import com.supershade.viewmodel.ShadeState
import com.supershade.viewmodel.ShadeViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Shared state binding for the View-based prototypes. Collects only while visible. */
private class PanelBinder(
    private val context: Context,
    private val viewModel: ShadeViewModel,
    private val panel: NativeShadePanel,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null
    private var last: ShadeState? = null

    fun start() {
        if (job != null) return
        job = scope.launch {
            viewModel.state.collect { s ->
                val prev = last
                if (prev == null || prev.tiles !== s.tiles || prev.visibleNotifications !== s.visibleNotifications ||
                    prev.brightness != s.brightness || prev.backdropOpacity != s.backdropOpacity
                ) {
                    panel.bind(s.tiles, s.visibleNotifications, s.brightness, ProtoPalette.of(context, s.backdropOpacity))
                }
                if (prev?.isOpen == true && !s.isOpen) panel.collapseQs()
                last = s
            }
        }
    }

    fun stop() { job?.cancel(); job = null }
    fun release() { stop(); scope.cancel() }
}

private fun makePanel(context: Context, viewModel: ShadeViewModel, motion: ShadeMotionController, haptics: SuperHaptics?) =
    NativeShadePanel(
        context, motion, haptics,
        onToggle = { viewModel.toggleTile(it) },
        onBrightness = { viewModel.setBrightness(it) },
        onNotification = { viewModel.launchNotification(it); motion.dismiss(DismissReason.LAUNCH) },
        onNotificationDismissed = { viewModel.dismissNotification(it) },
    )

/** Scrim behind the panel; tapping it (visible beside the panel on wide screens) closes. */
@SuppressLint("ViewConstructor")
private class ScrimView(context: Context, motion: ShadeMotionController) : View(context) {
    init {
        setBackgroundColor(0xFF000000.toInt())
        alpha = 0f
        setOnClickListener { if (motion.isSettledOpen) motion.dismiss(DismissReason.SCRIM_TAP) }
    }
}

private const val SCRIM_MAX = 0.32f

@Suppress("DEPRECATION")
private fun applyInsets(panel: NativeShadePanel, insets: WindowInsets) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val bars = insets.getInsets(WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout())
        val nav = insets.getInsets(WindowInsets.Type.navigationBars())
        panel.setInsets(bars.top, nav.bottom)
    } else {
        panel.setInsets(insets.systemWindowInsetTop, insets.systemWindowInsetBottom)
    }
}

/**
 * Prototype B: persistent View hierarchy. Motion is applied as RenderNode properties
 * (translationY/alpha/scale) from the motion controller's synchronous listener, so a
 * motion frame re-records nothing: RenderThread only re-composites the cached layers.
 */
@SuppressLint("ViewConstructor")
class NativeShadeContent(
    context: Context,
    viewModel: ShadeViewModel,
    private val motion: ShadeMotionController,
    haptics: SuperHaptics?,
) : ShadeEngineContent {

    private val panel = makePanel(context, viewModel, motion, haptics)
    private val scrim = ScrimView(context, motion)
    private val binder = PanelBinder(context, viewModel, panel)
    private val maxWidth = context.dpi(720f)

    private val root = object : FrameLayout(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val w = MeasureSpec.getSize(widthMeasureSpec)
            (panel.layoutParams as LayoutParams).width = if (w > maxWidth) maxWidth else LayoutParams.MATCH_PARENT
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }
    }.apply {
        addView(scrim, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        addView(panel, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER_HORIZONTAL))
        setOnApplyWindowInsetsListener { _, insets -> applyInsets(panel, insets); insets }
    }

    private val listener: (Float) -> Unit = { p -> apply(p) }

    private fun apply(p: Float) {
        val shown = p.coerceIn(0f, 1f)
        val h = panel.height.toFloat().takeIf { it > 0 } ?: root.height.toFloat()
        if (motion.profile.reducedMotion) {
            panel.translationY = -(1f - shown) * h * 0.06f
            panel.alpha = shown
        } else {
            panel.translationY = -(1f - shown) * h
            panel.alpha = (shown / 0.08f).coerceIn(0f, 1f)
            panel.pivotY = 0f
            panel.scaleY = 1f + (p - 1f).coerceAtLeast(0f) * 1.2f
        }
        scrim.alpha = SCRIM_MAX * shown
    }

    init {
        panel.addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            if (bottom - top != oldBottom - oldTop) {
                motion.travelPx = (bottom - top).toFloat()
                apply(motion.progress)
            }
        }
    }

    override val rootView: View get() = root
    override val frameView: View get() = root

    override fun onShown() {
        binder.start()
        motion.addProgressListener(listener)
    }

    override fun onHidden() {
        motion.removeProgressListener(listener)
        binder.stop()
    }

    override fun release() {
        motion.removeProgressListener(listener)
        binder.release()
    }
}

/**
 * Prototype C: the same View hierarchy rendered into a SurfaceControlViewHost (API 30+)
 * whose surface is a child of a SurfaceView in the overlay window. Motion moves that
 * surface with SurfaceControl.Transaction (position/alpha) — the app neither redraws nor
 * re-records anything per motion frame; SurfaceFlinger composes the cached buffer at a
 * new position. Input reaches the embedded hierarchy through its own embedded window.
 */
@SuppressLint("ViewConstructor")
class SurfaceShadeContent(
    private val context: Context,
    viewModel: ShadeViewModel,
    private val motion: ShadeMotionController,
    haptics: SuperHaptics?,
) : ShadeEngineContent {

    private val panel = makePanel(context, viewModel, motion, haptics)
    private val scrim = ScrimView(context, motion)
    private val binder = PanelBinder(context, viewModel, panel)
    private val surfaceView = SurfaceView(context).apply {
        setZOrderOnTop(true)
        holder.setFormat(android.graphics.PixelFormat.TRANSLUCENT)
    }
    private var host: SurfaceControlViewHost? = null
    private var childSurface: SurfaceControl? = null
    private val tx = SurfaceControl.Transaction()
    private var panelHeight = 0

    private val root = FrameLayout(context).apply {
        addView(scrim, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        addView(surfaceView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setOnApplyWindowInsetsListener { _, insets -> applyInsets(panel, insets); insets }
    }

    private val listener: (Float) -> Unit = { p -> apply(p) }

    private fun apply(p: Float) {
        val shown = p.coerceIn(0f, 1f)
        scrim.alpha = SCRIM_MAX * shown
        val h = panelHeight.toFloat().takeIf { it > 0 } ?: surfaceView.height.toFloat()
        val y = if (motion.profile.reducedMotion) -(1f - shown) * h * 0.06f else -(1f - shown) * h
        val a = if (motion.profile.reducedMotion) shown else (shown / 0.08f).coerceIn(0f, 1f)
        val sc = childSurface
        if (sc != null && sc.isValid) {
            tx.setPosition(sc, 0f, y).setAlpha(sc, a).apply()
        } else {
            surfaceView.translationY = y
            surfaceView.alpha = a
        }
    }

    private val callback = object : SurfaceHolder.Callback {
        override fun surfaceCreated(holder: SurfaceHolder) = attachHost()
        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            panelHeight = height
            motion.travelPx = height.toFloat()
            host?.relayout(width, height)
            apply(motion.progress)
        }
        override fun surfaceDestroyed(holder: SurfaceHolder) = Unit
    }

    init { surfaceView.holder.addCallback(callback) }

    private fun attachHost() {
        if (host != null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val display = surfaceView.display ?: return
        val h = SurfaceControlViewHost(context, display, surfaceView.hostToken)
        h.setView(panel, surfaceView.width.coerceAtLeast(1), surfaceView.height.coerceAtLeast(1))
        val pkg = h.surfacePackage ?: return
        surfaceView.setChildSurfacePackage(pkg)
        // SurfacePackage's SurfaceControl: public accessor where available; otherwise fall
        // back to moving the SurfaceView itself (RenderThread-applied, still no redraw).
        childSurface = try {
            pkg.javaClass.getMethod("getSurfaceControl").invoke(pkg) as? SurfaceControl
        } catch (_: Throwable) { null }
        com.supershade.diagnostics.ShadeDiagnostics.event("engine_surface", if (childSurface != null) "transactions" else "surfaceview-fallback")
        host = h
        panelHeight = surfaceView.height
        motion.travelPx = surfaceView.height.toFloat()
        apply(motion.progress)
    }

    override val rootView: View get() = root
    override val frameView: View get() = panel
    override val tolerateFocusLoss: Boolean get() = true

    override fun onShown() {
        binder.start()
        motion.addProgressListener(listener)
    }

    override fun onHidden() {
        motion.removeProgressListener(listener)
        binder.stop()
    }

    override fun release() {
        motion.removeProgressListener(listener)
        binder.release()
        try { host?.release() } catch (_: Exception) {}
        host = null
        childSurface = null
    }
}
