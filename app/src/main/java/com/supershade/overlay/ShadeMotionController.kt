package com.supershade.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.os.Trace
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.AndroidUiDispatcher
import com.supershade.haptics.SuperHaptics
import com.supershade.settings.MotionProfile
import com.supershade.viewmodel.ShadeViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Where the shade is in its open/close cycle. Only one transition can be in flight. */
enum class ShadePhase { HIDDEN, DRAGGING, OPENING, OPEN, CLOSING }

/** Why a dismissal was requested; kept for diagnostics and reason-specific behaviour. */
enum class DismissReason { SWIPE, BACK, HOME, RECENTS, FOCUS_LOST, SCREEN_OFF, LAUNCH, SCRIM_TAP, PROGRAMMATIC }

/**
 * Single source of truth for the shade's position and the only place that starts
 * open/close animations.
 *
 * Progress runs from 0 (hidden) to 1 (fully open). While a finger is down the value is
 * written directly from touch deltas (1:1 tracking); on release a velocity-aware spring
 * takes over from the exact position and speed of the finger. Starting a new drag or a
 * new transition cancels whatever animation is running, so gestures can always interrupt
 * motion and competing dismissals collapse into one.
 *
 * Progress is snapshot state: UI reads it inside graphicsLayer/draw lambdas, so a frame
 * of motion costs a layer redraw, not a recomposition. All methods must be called on the
 * main thread.
 */
class ShadeMotionController(
    context: Context,
    private val viewModel: ShadeViewModel,
    private val haptics: SuperHaptics? = null,
) {
    /** Implemented by [ShadeWindowManager]. */
    interface Host {
        /** Make the (preloaded) window visible and interactive. */
        fun ensureVisible()
        /** The closing transition finished: hide the window and suspend its UI. */
        fun onFullyHidden()
    }

    var host: Host? = null

    private val density = context.resources.displayMetrics.density
    private val scope = CoroutineScope(SupervisorJob() + AndroidUiDispatcher.Main)
    private val anim = Animatable(0f, visibilityThreshold = 0.0005f)
    private val dragValue = mutableFloatStateOf(0f)
    private var dragging by mutableStateOf(false)
    private var animJob: Job? = null
    private var dragStartProgress = 0f
    private var committedHapticFired = false

    var phase by mutableStateOf(ShadePhase.HIDDEN)
        private set

    var lastDismissReason: DismissReason? = null
        private set

    var profile: MotionProfile = MotionProfile()

    /** Distance (px) the finger travels between hidden and fully open: the panel height. */
    var travelPx: Float = context.resources.displayMetrics.heightPixels.toFloat().coerceAtLeast(1f)
        set(value) { if (value > 0f) field = value }

    /** Current position, 0..1 (may very slightly exceed the range during a spring). */
    val progress: Float get() = if (dragging) dragValue.floatValue else anim.value

    val isDragging: Boolean get() = dragging

    /** True once the shade is settled open; used to gate taps that should not fire mid-motion. */
    val isSettledOpen: Boolean get() = phase == ShadePhase.OPEN

    val isVisible: Boolean get() = phase != ShadePhase.HIDDEN

    private val flingThreshold: Float get() = (350f * density) / travelPx

    // ------------------------------------------------------------------ drags

    /** A downward drag started on the capture strip below the status bar. */
    fun beginOpenDrag(expandQs: Boolean) {
        if (phase == ShadePhase.OPEN || phase == ShadePhase.OPENING || dragging) return
        Trace.beginSection("LumaShade:beginOpenDrag")
        startDrag()
        host?.ensureVisible()
        if (!viewModel.state.value.isOpen) viewModel.open(expandQs)
        Trace.endSection()
    }

    /** A drag started on the panel itself (header, handle, or an over-scrolled list). */
    fun beginCloseDrag() {
        if (phase == ShadePhase.HIDDEN || dragging) return
        if (phase == ShadePhase.CLOSING) {
            // Finger caught the panel while it was closing: reverse without a jump.
            host?.ensureVisible()
            if (!viewModel.state.value.isOpen) viewModel.open(viewModel.state.value.isQsExpanded)
        }
        startDrag()
    }

    private fun startDrag() {
        animJob?.cancel()
        animJob = null
        val from = progress.coerceIn(0f, 1f)
        dragValue.floatValue = from
        dragStartProgress = from
        committedHapticFired = false
        dragging = true
        phase = ShadePhase.DRAGGING
    }

    /** Positive [dyPx] moves the panel down (towards open). */
    fun dragBy(dyPx: Float) {
        if (!dragging) return
        val raw = dragValue.floatValue + dyPx / travelPx
        val next = if (raw > 1f) 1f + (raw - 1f) * 0.15f else raw
        dragValue.floatValue = next.coerceIn(0f, 1.03f)
        val wouldOpen = next >= commitThreshold()
        val startedClosed = dragStartProgress < 0.5f
        if (wouldOpen == startedClosed && !committedHapticFired) {
            committedHapticFired = true
            haptics?.sheetDetent()
        } else if (wouldOpen != startedClosed) {
            committedHapticFired = false
        }
    }

    private fun commitThreshold(): Float = if (dragStartProgress < 0.5f) 0.30f else 0.82f

    /** Finger lifted. [velocityPxPerSec] is positive downward. */
    fun endDrag(velocityPxPerSec: Float) {
        if (!dragging) return
        val v = velocityPxPerSec / travelPx
        val p = dragValue.floatValue
        val open = when {
            v > flingThreshold -> true
            v < -flingThreshold -> false
            else -> p >= commitThreshold()
        }
        if (open) settle(1f, v) else {
            lastDismissReason = DismissReason.SWIPE
            settle(0f, v)
        }
    }

    /** Drag was cancelled by the system (e.g. it took over for a navigation gesture). */
    fun cancelDrag() {
        if (!dragging) return
        settle(if (dragStartProgress >= 0.5f || dragValue.floatValue >= 0.5f) 1f else 0f, 0f)
    }

    // ------------------------------------------------------------ transitions

    /** Animate open from wherever the panel is (programmatic open, key, broadcast). */
    fun animateOpen() {
        if (dragging || phase == ShadePhase.OPEN || phase == ShadePhase.OPENING) return
        host?.ensureVisible()
        settle(1f, 0f)
    }

    /**
     * The one entry point for every dismissal. Repeated or concurrent requests while a
     * close is already running are ignored, so Home + focus loss + Back arriving together
     * produce a single animation.
     */
    fun dismiss(reason: DismissReason, animate: Boolean = true, velocityPxPerSec: Float = 0f) {
        when (phase) {
            ShadePhase.HIDDEN -> {
                if (viewModel.state.value.isOpen) viewModel.close()
                return
            }
            ShadePhase.CLOSING -> {
                if (!animate) jumpToHidden()
                return
            }
            else -> Unit
        }
        lastDismissReason = reason
        android.util.Log.d("LumaMotion", "dismiss $reason phase=$phase progress=$progress")
        if (!animate || !ValueAnimator.areAnimatorsEnabled()) {
            jumpToHidden()
        } else {
            settle(0f, velocityPxPerSec / travelPx)
        }
    }

    private fun jumpToHidden() {
        animJob?.cancel()
        dragging = false
        phase = ShadePhase.CLOSING
        if (viewModel.state.value.isOpen) viewModel.close()
        animJob = scope.launch {
            anim.snapTo(0f)
            finishHidden()
        }
    }

    private fun settle(target: Float, velocity: Float) {
        animJob?.cancel()
        val from = progress
        val opening = target >= 1f
        android.util.Log.d("LumaMotion", "settle to $target from $from v=$velocity")
        phase = if (opening) ShadePhase.OPENING else ShadePhase.CLOSING
        if (!opening && viewModel.state.value.isOpen) viewModel.close()
        animJob = scope.launch {
            Trace.beginSection(if (opening) "LumaShade:settleOpen" else "LumaShade:settleClose")
            try {
                anim.snapTo(from)
                dragging = false
                if (!ValueAnimator.areAnimatorsEnabled()) {
                    anim.snapTo(target)
                } else {
                    anim.animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = profile.dampingRatio,
                            stiffness = profile.stiffness,
                            visibilityThreshold = 0.0005f,
                        ),
                        initialVelocity = velocity.coerceIn(-14f, 14f),
                    )
                }
                if (opening) phase = ShadePhase.OPEN else finishHidden()
            } finally {
                Trace.endSection()
            }
        }
    }

    private fun finishHidden() {
        phase = ShadePhase.HIDDEN
        host?.onFullyHidden()
    }
}
