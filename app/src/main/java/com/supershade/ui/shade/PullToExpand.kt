package com.supershade.ui.shade

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalViewConfiguration
import kotlin.math.abs

/**
 * True while the notification list it belongs to is scrolled to the very top. A downward
 * drag on a notification then expands it (as in Android's own shade); while the list is
 * scrolled, a downward drag keeps scrolling the list back up.
 */
val LocalFeedAtTop = compositionLocalOf<State<Boolean>> { mutableStateOf(true) }

/**
 * Drag down on a collapsed notification to expand it. Runs in the Initial pass so it wins
 * arbitration over the list scroll / Quick Settings pull once a clearly downward drag passes
 * touch slop; sideways (swipe-to-dismiss) and upward drags are left untouched.
 */
fun Modifier.pullDownToExpand(enabled: Boolean, onExpand: () -> Unit): Modifier = composed {
    val atTop = LocalFeedAtTop.current
    val slop = LocalViewConfiguration.current.touchSlop
    val currentEnabled = rememberUpdatedState(enabled)
    val currentOnExpand = rememberUpdatedState(onExpand)
    pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (!currentEnabled.value || !atTop.value) return@awaitEachGesture
            var dx = 0f
            var dy = 0f
            var claimed = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                if (claimed) {
                    // Keep the rest of this gesture from also scrolling / pulling the panel.
                    change.consume()
                    continue
                }
                if (change.isConsumed) break
                val delta = change.positionChange()
                dx += delta.x
                dy += delta.y
                if (abs(dx) > slop && abs(dx) > abs(dy)) break      // swipe-to-dismiss
                if (dy < -slop) break                              // upward: scroll / close
                if (dy > slop && dy > abs(dx) * 1.5f) {
                    claimed = true
                    change.consume()
                    currentOnExpand.value()
                }
            }
        }
    }
}
