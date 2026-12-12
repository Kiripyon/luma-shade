package com.supershade.ui.shade

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import com.supershade.haptics.LocalSuperHaptics
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/**
 * Swipe the media player sideways to close it (pauses playback and hides the card until
 * something plays again), matching Android's own media controls. Controls inside the card
 * (seek bar, buttons) keep their own gestures.
 */
@Composable
fun SwipeToDismissMedia(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalSuperHaptics.current
    var width by remember { mutableIntStateOf(1) }
    Box(
        Modifier
            .fillMaxWidth()
            .onSizeChanged { width = it.width.coerceAtLeast(1) }
            .graphicsLayer {
                translationX = offset.value
                alpha = 1f - (abs(offset.value) / width).coerceIn(0f, 1f) * 0.85f
            }
            .draggable(
                orientation = Orientation.Horizontal,
                state = rememberDraggableState { d -> scope.launch { offset.snapTo(offset.value + d) } },
                onDragStopped = { velocity ->
                    val w = width.toFloat()
                    val flung = abs(velocity) > 1200f && sign(velocity) == sign(offset.value)
                    if (abs(offset.value) > w * 0.35f || flung) {
                        haptics?.notificationDismissCommit()
                        val dir = if (offset.value == 0f) sign(velocity) else sign(offset.value)
                        offset.animateTo(dir * w * 1.1f, tween(160))
                        onDismiss()
                        offset.snapTo(0f)
                    } else {
                        offset.animateTo(0f, spring(dampingRatio = 1f, stiffness = 600f))
                    }
                },
            ),
    ) { content() }
}
