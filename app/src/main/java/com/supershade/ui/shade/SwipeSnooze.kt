package com.supershade.ui.shade

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs

/** Width a card slides to when a short swipe reveals the snooze button. */
val SnoozeRevealWidth = 108.dp

/** Snooze choices offered behind a swiped card, worked out from the current time. */
internal fun snoozeChoices(now: LocalDateTime = LocalDateTime.now()): List<Pair<String, Long>> {
    fun until(t: LocalDateTime) = java.time.Duration.between(now, t).toMillis()
    val evening = now.toLocalDate().atTime(LocalTime.of(18, 0))
    val morning = now.toLocalDate().plusDays(1).atTime(LocalTime.of(8, 0))
    return buildList {
        add("15 minutes" to 15 * 60_000L)
        add("1 hour" to 60 * 60_000L)
        // "This evening" only while it's still a while away; later it's tomorrow morning.
        if (until(evening) > 90 * 60_000L) add("This evening" to until(evening))
        else add("Tomorrow morning" to until(morning))
    }
}

/**
 * What sits behind a card being swiped: while the swipe is short of the dismiss point, a
 * snooze button on the side being uncovered (tap it for the choices); past that point, the
 * caller's dismiss badge takes over.
 */
@Composable
internal fun SwipeSnoozeBackground(
    state: FluidSwipeState,
    shape: Shape,
    glass: Boolean,
    onSnooze: (Long) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val offset = state.offsetPx
    val fromStart = offset > 0f
    val shown = (abs(offset) / state.revealPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
    var menu by remember { mutableStateOf(false) }
    val accent = if (glass) Color.White.copy(alpha = 0.26f) else scheme.secondaryContainer
    val onAccent = if (glass) Color.White else scheme.onSecondaryContainer
    Box(
        Modifier.fillMaxSize().clip(shape).background(scheme.onSurface.copy(alpha = 0.05f * shown)),
        contentAlignment = if (fromStart) Alignment.CenterStart else Alignment.CenterEnd,
    ) {
        Box(
            Modifier.width(SnoozeRevealWidth).fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                onClick = { if (state.isRevealed) menu = true },
                shape = RoundedCornerShape(22.dp),
                color = accent,
                modifier = Modifier.graphicsLayer {
                    alpha = shown
                    scaleX = 0.8f + 0.2f * shown
                    scaleY = 0.8f + 0.2f * shown
                },
            ) {
                Column(
                    Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(Icons.Default.Snooze, contentDescription = null, tint = onAccent, modifier = Modifier.size(22.dp))
                    Text("Snooze", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = onAccent)
                }
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                snoozeChoices().forEach { (label, ms) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        leadingIcon = { Icon(Icons.Default.Snooze, null, Modifier.size(20.dp)) },
                        onClick = {
                            menu = false
                            onSnooze(ms)
                            state.close()
                        },
                    )
                }
            }
        }
    }
}
