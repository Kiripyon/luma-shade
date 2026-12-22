package com.supershade.ui.shade

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.supershade.haptics.LocalSuperHaptics
import com.supershade.haptics.SuperHaptics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/**
 * How deliberate a swipe must be to dismiss a notification (Settings → Gestures).
 * [dismissFraction]: share of the card's width to drag before release dismisses.
 * [flingDpPerSec] / [flingMinFraction]: a quick flick only dismisses when it is this fast *and*
 * has already moved this far, so a slightly sideways scroll no longer throws a card away.
 */
enum class SwipeSensitivity(
    val id: String,
    val label: String,
    val description: String,
    val dismissFraction: Float,
    val flingDpPerSec: Float,
    val flingMinFraction: Float,
) {
    GENTLE("gentle", "Gentle", "A long, deliberate swipe to dismiss", 0.50f, 2200f, 0.30f),
    NORMAL("normal", "Normal", "A clear swipe to dismiss", 0.40f, 1500f, 0.18f),
    RESPONSIVE("responsive", "Responsive", "A short flick dismisses (the old behaviour)", 0.28f, 900f, 0.02f);

    companion object {
        fun from(id: String?) = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

/** Current sensitivity, set from settings by the view model; read by every swipeable card. */
object SwipeTuning {
    var sensitivity by androidx.compose.runtime.mutableStateOf(SwipeSensitivity.NORMAL)
}

/**
 * Finger-tracked horizontal swipe with release + fling physics:
 *  - 1:1 tracking while dragging, subtle tilt, rubber-band when a direction is disabled
 *  - fling velocity or distance past the threshold commits the dismissal, carrying the
 *    release velocity into the exit spring
 *  - otherwise springs back with a lively overshoot, again seeded with the release velocity
 *  - haptic tick when crossing the commit threshold in either direction
 */
@Stable
class FluidSwipeState internal constructor(
    internal val scope: CoroutineScope,
) {
    internal val offset = Animatable(0f)
    internal var widthPx by mutableFloatStateOf(1f)

    /** Where the finger has put the card; several moves can arrive before a frame is drawn. */
    internal var dragTarget = 0f

    /** Current horizontal translation in px (positive = to the right). */
    val offsetPx: Float get() = offset.value

    /** Distance after which a release commits the dismissal. */
    val thresholdPx: Float get() = widthPx * SwipeTuning.sensitivity.dismissFraction

    /**
     * Swipe to snooze: a shorter swipe (past [revealStartPx], short of [thresholdPx]) leaves the
     * card resting at [revealPx] with the snooze button showing behind it. Sign = side.
     */
    var revealedDir by mutableFloatStateOf(0f)
        internal set
    internal var revealPx by mutableFloatStateOf(0f)
    val revealStartPx: Float get() = widthPx * 0.14f
    val isRevealed: Boolean get() = revealedDir != 0f

    /** Slides a revealed card back. */
    fun close() {
        revealedDir = 0f
        scope.launch { offset.animateTo(0f, spring(0.8f, 420f)) }
    }

    /** 0..1 progress towards the commit threshold-ish range, used for background effects. */
    val progress: Float get() = (abs(offset.value) / (widthPx * 0.5f)).coerceIn(0f, 1f)

    val isAtRest: Boolean get() = abs(offset.value) < 4f
}

@Composable
fun rememberFluidSwipeState(key: Any?): FluidSwipeState {
    val scope = rememberCoroutineScope()
    return remember(key) { FluidSwipeState(scope) }
}

@Composable
fun FluidSwipeToDismiss(
    state: FluidSwipeState,
    onDismissed: (towardsEnd: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enableStartToEnd: Boolean = true,
    enableEndToStart: Boolean = true,
    /** When set, a shorter swipe reveals the snooze button instead of springing back. */
    revealWidth: androidx.compose.ui.unit.Dp? = null,
    backgroundContent: @Composable BoxScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val context = LocalContext.current
    val haptics: SuperHaptics = LocalSuperHaptics.current ?: remember(context) { SuperHaptics(context) }
    val density = LocalDensity.current
    val tuning = SwipeTuning.sensitivity
    val flingVelocityPx = with(density) { tuning.flingDpPerSec.dp.toPx() }
    state.revealPx = revealWidth?.let { with(density) { it.toPx() } } ?: 0f
    val currentOnDismissed by rememberUpdatedState(onDismissed)
    val allowStart by rememberUpdatedState(enableStartToEnd)
    val allowEnd by rememberUpdatedState(enableEndToStart)

    LaunchedEffect(state) {
        snapshotFlow { abs(state.offset.value) > state.thresholdPx }
            .distinctUntilChanged()
            .collect { past -> if (past && !state.isAtRest) haptics.notificationDismissTick() }
    }

    fun allowed(dir: Float) = if (dir > 0f) allowStart else allowEnd

    val draggableState = rememberDraggableState { delta ->
        val cur = state.dragTarget
        val dir = if (cur != 0f) sign(cur) else sign(delta)
        // Rubber-band when the direction is disabled.
        val effective = if (allowed(if (delta != 0f) sign(cur + delta) else dir)) delta else delta * 0.18f
        state.dragTarget = cur + effective
        val target = state.dragTarget
        // Undispatched: a snap still queued at release would cancel the exit animation.
        state.scope.launch(start = CoroutineStart.UNDISPATCHED) { state.offset.snapTo(target) }
    }

    Box(modifier = modifier) {
        Box(modifier = Modifier.matchParentSize()) { backgroundContent() }
        Box(
            modifier = Modifier
                .onSizeChanged { state.widthPx = it.width.toFloat().coerceAtLeast(1f) }
                .graphicsLayer {
                    translationX = state.offset.value
                    rotationZ = (state.offset.value / state.widthPx) * 3.5f
                }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = draggableState,
                    onDragStarted = {
                        state.offset.stop()
                        state.dragTarget = state.offset.value
                    },
                    onDragStopped = { velocity ->
                        val o = state.dragTarget
                        val dir = sign(o)
                        val flung = abs(velocity) > flingVelocityPx && sign(velocity) == dir &&
                            abs(o) > state.widthPx * tuning.flingMinFraction
                        val commit = dir != 0f && allowed(dir) && (abs(o) > state.thresholdPx || flung)
                        // Moving back towards the middle closes a revealed card.
                        val closing = state.isRevealed && (sign(velocity) == -state.revealedDir || abs(o) < state.revealPx * 0.6f)
                        val reveal = !commit && !closing && state.revealPx > 0f && dir != 0f && allowed(dir) &&
                            abs(o) > state.revealStartPx
                        if (reveal) {
                            state.revealedDir = dir
                            state.offset.animateTo(dir * state.revealPx, spring(0.75f, 500f), initialVelocity = velocity)
                        } else if (commit) {
                            state.revealedDir = 0f
                            haptics.notificationDismissCommit()
                            state.scope.launch {
                                try {
                                    state.offset.animateTo(
                                        dir * state.widthPx * 1.2f,
                                        spring(Spring.DampingRatioNoBouncy, 420f),
                                        initialVelocity = velocity,
                                    )
                                } finally {
                                    // A touch or scroll-away mid-exit must not lose the dismissal.
                                    currentOnDismissed(dir > 0f)
                                }
                                // If the item survives (e.g. dismissal rejected), glide back.
                                state.offset.animateTo(0f, spring(0.8f, 300f))
                            }
                        } else {
                            state.revealedDir = 0f
                            state.offset.animateTo(
                                0f,
                                spring(0.62f, 450f),
                                initialVelocity = velocity,
                            )
                        }
                    },
                ),
        ) {
            content()
            // A revealed card: tapping it slides it back instead of opening it.
            if (state.isRevealed) {
                Box(
                    Modifier.matchParentSize().pointerInput(state) {
                        detectTapGestures { state.close() }
                    },
                )
            }
        }
    }
}
