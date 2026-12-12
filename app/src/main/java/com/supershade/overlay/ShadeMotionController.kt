package com.supershade.overlay

import android.animation.ValueAnimator
import android.app.KeyguardManager
import android.content.Context
import android.os.Trace
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.AndroidUiDispatcher
import com.supershade.diagnostics.ShadeDiagnostics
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
 * Progress runs from 0 (hidden) to 1 (fully open), with a small rubber-banded stretch past
 * 1. While a finger is down the value is written directly from touch deltas (1:1); on
 * release a spring takes over from the exact position and speed of the finger. Retargeting
 * an animation (e.g. Home arrives while opening) keeps the current velocity, so neither
 * position nor speed jumps. Rules live in [ShadePhysics].
 *
 * Progress is snapshot state read only inside graphicsLayer/draw lambdas, so a frame of
 * motion costs a layer redraw, not a recomposition. Main thread only.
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
        /** A touch might become an opening drag: get the UI ready without showing it. */
        fun prewarm() {}
        /** The touch did not become a drag. */
        fun cooldown() {}
    }

    var host: Host? = null

    private val density = context.resources.displayMetrics.density
    private val keyguard = context.getSystemService(KeyguardManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + AndroidUiDispatcher.Main)
    private val anim = Animatable(0f, visibilityThreshold = 0.0005f)
    private val dragValue = mutableFloatStateOf(0f)
    private var dragFinger = 0f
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

    /** Current position, 0..1 (slightly above 1 while over-pulled). */
    val progress: Float get() = if (dragging) dragValue.floatValue else anim.value

    val isDragging: Boolean get() = dragging

    /** True once the shade is settled open; used to gate taps that should not fire mid-motion. */
    val isSettledOpen: Boolean get() = phase == ShadePhase.OPEN

    val isVisible: Boolean get() = phase != ShadePhase.HIDDEN

    private val flingThreshold: Float get() = (ShadePhysics.FLING_DP_PER_SEC * density) / travelPx

    /** The lock screen owns the shade while locked: never open over (or under) the keyguard. */
    fun canOpen(): Boolean = keyguard?.isKeyguardLocked != true

    private fun enterPhase(p: ShadePhase) {
        if (phase == p) return
        phase = p
        ShadeDiagnostics.motionActive = p == ShadePhase.DRAGGING || p == ShadePhase.OPENING || p == ShadePhase.CLOSING
        ShadeDiagnostics.event("phase", p.name)
    }

    // ------------------------------------------------------------------ drags

    /** Finger went down on a capture strip; a drag may follow. */
    fun onPotentialOpen() {
        if (phase == ShadePhase.HIDDEN && canOpen()) host?.prewarm()
    }

    /** The finger lifted without starting a drag. */
    fun onPotentialOpenAborted() {
        if (phase == ShadePhase.HIDDEN) host?.cooldown()
    }

    /** A downward drag started on the capture strip below the status bar. */
    fun beginOpenDrag(expandQs: Boolean): Boolean {
        if (phase == ShadePhase.OPEN || phase == ShadePhase.OPENING || dragging) return false
        if (!canOpen()) {
            ShadeDiagnostics.event("open_blocked", "keyguard")
            return false
        }
        Trace.beginSection("LumaShade:beginOpenDrag")
        startDrag()
        host?.ensureVisible()
        if (!viewModel.state.value.isOpen) viewModel.open(expandQs)
        Trace.endSection()
        return true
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
        val from = progress.coerceIn(0f, 1f + ShadePhysics.MAX_OVERPULL)
        dragFinger = ShadePhysics.fingerFor(from)
        dragValue.floatValue = from
        dragStartProgress = from
        committedHapticFired = false
        dragging = true
        enterPhase(ShadePhase.DRAGGING)
    }

    /** Positive [dyPx] moves the panel down (towards open). */
    fun dragBy(dyPx: Float) {
        if (!dragging || dyPx == 0f) return
        // Unresisted finger position; displayed value is rubber-banded past fully open.
        dragFinger = (dragFinger + dyPx / travelPx).coerceAtLeast(0f)
        val next = ShadePhysics.rubberBand(dragFinger)
        dragValue.floatValue = next
        // Publish now so this frame's draw sees it (writes happen outside composition).
        Snapshot.sendApplyNotifications()
        val startedClosed = dragStartProgress < 0.5f
        val wouldOpen = next >= ShadePhysics.commitThreshold(startedClosed)
        if (wouldOpen == startedClosed && !committedHapticFired) {
            committedHapticFired = true
            haptics?.gestureThreshold()
        } else if (wouldOpen != startedClosed) {
            committedHapticFired = false
        }
    }

    /** Finger lifted. [velocityPxPerSec] is positive downward. */
    fun endDrag(velocityPxPerSec: Float) {
        if (!dragging) return
        val v = velocityPxPerSec / travelPx
        val p = dragValue.floatValue
        val open = ShadePhysics.shouldOpenOnRelease(
            p, v, startedClosed = dragStartProgress < 0.5f, flingThreshold = flingThreshold,
        )
        if (ShadeDiagnostics.isRecording) {
            ShadeDiagnostics.event("release", "v=${velocityPxPerSec.toInt()}px/s p=${(p * 100).toInt()}% open=$open")
        }
        if (open) settle(1f, v, ShadePhysics.Transition.OPEN) else {
            lastDismissReason = DismissReason.SWIPE
            ShadeDiagnostics.onDismissRequested(DismissReason.SWIPE.name)
            settle(0f, v, ShadePhysics.Transition.CLOSE)
        }
    }

    /**
     * The system took a swipe away from the status-bar strip (Android's own status-bar gesture
     * handling pilfers the pointer a few ms after it is recognised). The user was pulling the
     * shade down, so finish opening from wherever the panel is instead of backing out.
     */
    fun completeOpenAfterSystemTakeover(expandQs: Boolean) {
        ShadeDiagnostics.event("system_takeover", "completing open dragging=$dragging phase=$phase")
        if (dragging) {
            settle(1f, 0f, ShadePhysics.Transition.OPEN)
            return
        }
        if (phase == ShadePhase.OPEN || phase == ShadePhase.OPENING) return
        if (!canOpen()) {
            ShadeDiagnostics.event("open_blocked", "keyguard")
            return
        }
        host?.ensureVisible()
        if (!viewModel.state.value.isOpen) viewModel.open(expandQs)
        animateOpen()
    }

    /** Drag was cancelled by the system (e.g. it took over for a navigation gesture). */
    fun cancelDrag() {
        if (!dragging) return
        val open = dragStartProgress >= 0.5f || dragValue.floatValue >= 0.5f
        ShadeDiagnostics.event("drag_cancelled", if (open) "restore open" else "restore closed")
        settle(if (open) 1f else 0f, 0f, if (open) ShadePhysics.Transition.OPEN else ShadePhysics.Transition.CLOSE)
    }

    // ------------------------------------------------------------ transitions

    /** Animate open from wherever the panel is (programmatic open, key, broadcast). */
    fun animateOpen() {
        if (dragging || phase == ShadePhase.OPEN || phase == ShadePhase.OPENING) return
        if (!canOpen()) {
            ShadeDiagnostics.event("open_blocked", "keyguard")
            if (viewModel.state.value.isOpen) viewModel.close()
            return
        }
        host?.ensureVisible()
        settle(1f, null, ShadePhysics.Transition.OPEN)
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
                ShadeDiagnostics.event("dismiss_ignored", "${reason.name} (already closing)")
                if (!animate) jumpToHidden()
                return
            }
            else -> Unit
        }
        lastDismissReason = reason
        ShadeDiagnostics.onDismissRequested(reason.name)
        if (!animate || !ValueAnimator.areAnimatorsEnabled()) {
            jumpToHidden()
        } else {
            val v = if (velocityPxPerSec != 0f) velocityPxPerSec / travelPx else null
            settle(0f, v, ShadePhysics.transitionFor(reason))
        }
    }

    private fun jumpToHidden() {
        animJob?.cancel()
        dragging = false
        enterPhase(ShadePhase.CLOSING)
        if (viewModel.state.value.isOpen) viewModel.close()
        animJob = scope.launch {
            anim.snapTo(0f)
            finishHidden()
        }
    }

    /**
     * @param velocity release velocity (progress/s). Null = keep the velocity of whatever
     *   animation is running, so retargeting is smooth in both position and speed.
     */
    private fun settle(target: Float, velocity: Float?, transition: ShadePhysics.Transition) {
        val inheritedVelocity = if (!dragging) anim.velocity else 0f
        animJob?.cancel()
        val from = progress
        val opening = target >= 1f
        enterPhase(if (opening) ShadePhase.OPENING else ShadePhase.CLOSING)
        if (!opening && viewModel.state.value.isOpen) viewModel.close()
        val spec = ShadePhysics.springFor(transition, profile)
        val v0 = (velocity ?: inheritedVelocity).coerceIn(-14f, 14f)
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
                            dampingRatio = spec.dampingRatio,
                            stiffness = spec.stiffness,
                            visibilityThreshold = 0.0005f,
                        ),
                        initialVelocity = v0,
                    )
                }
                if (opening) enterPhase(ShadePhase.OPEN) else finishHidden()
            } finally {
                Trace.endSection()
            }
        }
    }

    private fun finishHidden() {
        enterPhase(ShadePhase.HIDDEN)
        host?.onFullyHidden()
    }

    /** The window was removed by the system (permission revoked, etc.): reset cleanly. */
    fun onWindowLost() {
        animJob?.cancel()
        dragging = false
        scope.launch { anim.snapTo(0f) }
        enterPhase(ShadePhase.HIDDEN)
        if (viewModel.state.value.isOpen) viewModel.close()
        ShadeDiagnostics.event("error", "overlay window lost")
    }
}
