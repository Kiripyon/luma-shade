package com.supershade.ui.shade

import android.graphics.drawable.Drawable
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.supershade.domain.notification.model.NowKind
import com.supershade.domain.notification.model.ShadeNotification
import com.supershade.ui.theme.LocalShadeTheme
import com.supershade.ui.theme.ShadeTheme
import kotlinx.coroutines.delay

/**
 * Whether this live item is shown as a Now bar pill. Plain progress items (downloads, uploads,
 * installs) stay as full cards in the feed: their progress bar and actions are the point, and a
 * pill hid them until they finished.
 */
internal val ShadeNotification.showsAsNowPill: Boolean
    get() = nowKind != null && nowKind != NowKind.PROGRESS

/**
 * Now bar (One UI 7 style): a slim row of pills for what's live right now (a running timer, a
 * call, navigation, a download or delivery, a screen recording, Android's Live Updates), above
 * the notifications. Tap a pill to open its full card underneath (actions like Stop or Pause are
 * there); tap again to fold it away. Clocks tick only while the shade is visible.
 */
@Composable
fun NowBar(
    items: List<ShadeNotification>,
    card: @Composable (ShadeNotification) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val shadeTheme = LocalShadeTheme.current
    var openKey by rememberSaveable { mutableStateOf<String?>(null) }
    if (openKey != null && items.none { it.key == openKey }) openKey = null

    // One shared clock for all pills; ticks once a second, only while the shade is RESUMED.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    val needsClock = items.any { it.chronometerBase != null }
    LaunchedEffect(lifecycle, needsClock) {
        if (!needsClock) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                now = System.currentTimeMillis()
                delay(1000L - (SystemClock.uptimeMillis() % 1000L))
            }
        }
    }

    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items.forEach { n ->
                NowPill(
                    notification = n,
                    now = now,
                    selected = openKey == n.key,
                    glass = shadeTheme is ShadeTheme.Glass,
                    onClick = { openKey = if (openKey == n.key) null else n.key },
                )
            }
        }
        val open = items.firstOrNull { it.key == openKey }
        AnimatedVisibility(
            visible = open != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            if (open != null) Box(Modifier.padding(top = 8.dp)) { card(open) }
        }
    }
}

@Composable
private fun NowPill(
    notification: ShadeNotification,
    now: Long,
    selected: Boolean,
    glass: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = when (notification.nowKind) {
        NowKind.CALL -> Color(0xFF34C759)
        NowKind.RECORDING -> Color(0xFFFF3B30)
        NowKind.NAVIGATION -> Color(0xFF0A84FF)
        NowKind.TIMER -> Color(0xFFFF9F0A)
        else -> scheme.primary
    }
    val iconTint = when (notification.nowKind) {
        NowKind.CALL, NowKind.RECORDING, NowKind.NAVIGATION, NowKind.TIMER -> Color.White
        else -> scheme.onPrimary
    }
    val bg = when {
        glass -> if (selected) Color.White.copy(alpha = 0.40f) else Glass.bubbleOff
        selected -> scheme.primaryContainer
        else -> scheme.surfaceContainerHigh
    }
    val fg = when {
        glass -> Color.White
        selected -> scheme.onPrimaryContainer
        else -> scheme.onSurface
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        border = if (glass) BorderStroke(1.dp, Glass.rim) else null,
    ) {
        Row(
            Modifier.padding(start = 8.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // App's own small icon on a coloured dot for the kind of live item.
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(accent),
                contentAlignment = Alignment.Center,
            ) {
                val icon = rememberSmallIcon(notification)
                if (icon != null) {
                    Image(icon, null, modifier = Modifier.size(16.dp), colorFilter = ColorFilter.tint(iconTint))
                }
            }
            if (notification.nowKind == NowKind.PROGRESS && notification.progressMax > 0) {
                CircularProgressIndicator(
                    progress = { (notification.progress.toFloat() / notification.progressMax).coerceIn(0f, 1f) },
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.5.dp,
                    color = accent,
                    trackColor = fg.copy(alpha = 0.2f),
                )
            }
            Text(
                text = pillText(notification, now),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 210.dp),
            )
        }
    }
}

/** Short pill label: a ticking clock where the app shows one, else the most useful line. */
private fun pillText(n: ShadeNotification, now: Long): String {
    val clock = n.chronometerBase?.let { base ->
        val ms = if (n.chronometerCountDown) (base - now) else (now - base)
        val s = (kotlin.math.abs(ms) / 1000).toInt()
        val text = if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
        if (ms < 0 && n.chronometerCountDown) "-$text" else text
    }
    val title = n.title.ifBlank { n.text }
    return when (n.nowKind) {
        NowKind.CALL -> listOfNotNull(title.ifBlank { "Call" }, clock).joinToString("  ")
        NowKind.TIMER -> clock ?: title.ifBlank { "Timer" }
        NowKind.RECORDING -> listOfNotNull("Recording", clock).joinToString("  ")
        NowKind.PROGRESS -> {
            val pct = if (n.progressMax > 0) " ${(n.progress * 100 / n.progressMax).coerceIn(0, 100)}%" else ""
            title.ifBlank { "In progress" } + pct
        }
        NowKind.NAVIGATION -> n.title.ifBlank { n.text }.ifBlank { "Navigating" }
        else -> listOfNotNull(title.ifBlank { null }, clock).joinToString("  ").ifBlank { "Live" }
    }
}

@Composable
private fun rememberSmallIcon(n: ShadeNotification): androidx.compose.ui.graphics.ImageBitmap? {
    val context = LocalContext.current
    return remember(n.key, n.smallIcon) {
        runCatching {
            val d: Drawable? = n.smallIcon?.loadDrawable(context)
            d?.toBitmap(48, 48)?.asImageBitmap()
        }.getOrNull()
    }
}
