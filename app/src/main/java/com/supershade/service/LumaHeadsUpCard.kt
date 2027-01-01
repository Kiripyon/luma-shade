package com.supershade.service

import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.supershade.domain.notification.model.NotificationAction
import com.supershade.domain.notification.model.ShadeNotification
import com.supershade.haptics.LocalSuperHaptics
import com.supershade.haptics.SuperHaptics
import com.supershade.ui.theme.ChamferedCornerShape
import com.supershade.ui.theme.LocalShadeTheme
import com.supershade.ui.theme.ShadeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Luma Shade's notification pop-up.
 *
 * Modelled on the Android 16 / One UI heads-up layout (avatar, app · time, title, two lines),
 * plus what those don't do:
 *  - drag down to expand in place (full text, picture, actions) — it then stays until handled
 *  - a hairline countdown shows how long it will stay; touching it pauses the countdown
 *  - urgent alerts (timer/alarm going off, calls) never time out and show their buttons
 *  - spring in, slide out (no abrupt removal), swipe up to tuck away, sideways to clear
 *  - inline reply that can actually type (the window becomes focusable only while replying)
 *
 * The card owns its own lifetime: it calls [onGone] after its exit animation has finished,
 * and the overlay removes the window then.
 */
@Composable
internal fun LumaHeadsUpCard(
    notification: ShadeNotification,
    isAmoled: Boolean,
    timeoutMs: Long,
    exitRequested: State<Boolean>,
    onOpen: () -> Unit,
    onClear: () -> Unit,
    onSnooze: (Long) -> Unit,
    onNeedsKeyboard: (Boolean) -> Unit,
    onGone: () -> Unit,
) {
    val ctx = LocalContext.current
    val theme = LocalShadeTheme.current
    val haptics = LocalSuperHaptics.current ?: remember(ctx) { SuperHaptics(ctx) }
    val viewConfig = LocalViewConfiguration.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val appIcon by produceState<ImageBitmap?>(null, notification.packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                ctx.packageManager.getApplicationIcon(notification.packageName)
                    .toBitmap(96, 96, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
            }.getOrNull()
        }
    }
    val avatar by produceState<ImageBitmap?>(null, notification.largeIcon) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                notification.largeIcon?.loadDrawable(ctx)
                    ?.toBitmap(144, 144, android.graphics.Bitmap.Config.ARGB_8888)?.asImageBitmap()
            }.getOrNull()
        }
    }
    val picture = remember(notification.picture) { notification.picture?.asImageBitmap() }
    val appName = remember(notification.packageName) {
        runCatching {
            val info = ctx.packageManager.getApplicationInfo(notification.packageName, 0)
            ctx.packageManager.getApplicationLabel(info).toString()
        }.getOrElse { notification.packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() } }
    }

    // ── State ────────────────────────────────────────────────────────────────
    var expanded by remember { mutableStateOf(notification.isUrgent) }
    var settingsMode by remember { mutableStateOf(false) }
    var replyingAction by remember { mutableStateOf<NotificationAction?>(null) }
    var replyText by remember { mutableStateOf("") }
    var touching by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    var cardHeightPx by remember { mutableStateOf(0) }

    val enter = remember { Animatable(0f) }          // 0 → 1 spring in
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    val countdown = remember { Animatable(1f) }      // 1 → 0 remaining time

    val hideThresholdPx = with(density) { 40.dp.toPx() }
    val clearThresholdPx = with(density) { 110.dp.toPx() }
    val expandThresholdPx = with(density) { 20.dp.toPx() }

    fun leave(toX: Float = 0f, then: () -> Unit = {}) {
        if (leaving) return
        leaving = true
        scope.launch {
            then()
            if (toX != 0f) {
                offsetX.animateTo(toX, tween(180))
            } else {
                val up = -(cardHeightPx.toFloat() + with(density) { 48.dp.toPx() })
                launch { enter.animateTo(0f, tween(200)) }
                offsetY.animateTo(up, tween(220))
            }
            onGone()
        }
    }

    LaunchedEffect(Unit) {
        enter.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 420f))
    }
    LaunchedEffect(Unit) {
        snapshotFlow { exitRequested.value }.first { it }
        leave()
    }
    // Countdown: runs while nobody is touching, the card is collapsed and not urgent.
    val countdownActive = !notification.isUrgent && !touching && !expanded && !settingsMode &&
        replyingAction == null && !leaving
    LaunchedEffect(countdownActive) {
        if (!countdownActive) {
            countdown.stop()
            return@LaunchedEffect
        }
        val remaining = (countdown.value * timeoutMs).toLong().coerceAtLeast(1L)
        countdown.animateTo(0f, tween(remaining.toInt(), easing = LinearEasing))
        leave()
    }
    LaunchedEffect(replyingAction) { onNeedsKeyboard(replyingAction != null) }

    // ── Look ─────────────────────────────────────────────────────────────────
    val cardShape: Shape = when (theme) {
        is ShadeTheme.Cyberpunk -> ChamferedCornerShape(12.dp)
        is ShadeTheme.Nothing -> RoundedCornerShape(16.dp)
        else -> RoundedCornerShape(30.dp)
    }
    val cardBg = when {
        isAmoled -> Color(0xF7050608)
        theme is ShadeTheme.Cyberpunk -> Color(0xF0060A14)
        theme is ShadeTheme.Nothing -> Color(0xF00A0B0E)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.985f)
    }
    val border = when (theme) {
        is ShadeTheme.Cyberpunk -> BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.5f))
        is ShadeTheme.Nothing -> BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        else -> BorderStroke(0.5.dp, Color.White.copy(alpha = 0.10f))
    }
    val mono = if (theme is ShadeTheme.Cyberpunk) FontFamily.Monospace else FontFamily.Default
    val accent = when (theme) {
        is ShadeTheme.Cyberpunk -> Color(0xFF00F0FF)
        is ShadeTheme.Nothing -> Color(0xFFD71920)
        else -> MaterialTheme.colorScheme.primary
    }

    Box(
        Modifier
            .fillMaxWidth()
            .displayCutoutPadding()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Surface(
            shape = cardShape,
            color = cardBg,
            border = border,
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { cardHeightPx = it.height }
                .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                .graphicsLayer {
                    val e = enter.value
                    // Spring in from above with a slight grow; fade with sideways travel.
                    translationY += (1f - e) * -(cardHeightPx + 48.dp.toPx())
                    val s = 0.94f + 0.06f * e.coerceIn(0f, 1.05f)
                    scaleX = s
                    scaleY = s
                    alpha = (e.coerceIn(0f, 1f) * (1f - abs(offsetX.value) / (clearThresholdPx * 2.2f)))
                        .coerceIn(0f, 1f)
                }
                .shadow(14.dp, cardShape, clip = false, ambientColor = Color.Black.copy(alpha = 0.4f), spotColor = Color.Black.copy(alpha = 0.45f))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (leaving) return@awaitEachGesture
                        touching = true
                        var dragging = false
                        var longPressed = false
                        val longPress = scope.launch {
                            kotlinx.coroutines.delay(viewConfig.longPressTimeoutMillis)
                            if (!dragging && replyingAction == null) {
                                longPressed = true
                                haptics.sheetDetent()
                                settingsMode = !settingsMode
                            }
                        }
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                val dx = change.position.x - down.position.x
                                val dy = change.position.y - down.position.y
                                if (!change.pressed) {
                                    longPress.cancel()
                                    when {
                                        longPressed -> Unit
                                        !dragging -> {
                                            if (!settingsMode && replyingAction == null) {
                                                haptics.lightTap()
                                                leave(then = onOpen)
                                            }
                                        }
                                        offsetY.value < -hideThresholdPx -> {
                                            haptics.sheetDetent()
                                            leave()
                                        }
                                        abs(offsetX.value) > clearThresholdPx && notification.isClearable -> {
                                            haptics.tileToggleOff()
                                            leave(toX = if (offsetX.value > 0) 1600f else -1600f, then = onClear)
                                        }
                                        else -> {
                                            if (dy > expandThresholdPx && !expanded) {
                                                haptics.lightTap()
                                                expanded = true
                                            }
                                            scope.launch { offsetX.animateTo(0f, spring(0.75f, 420f)) }
                                            scope.launch { offsetY.animateTo(0f, spring(0.75f, 420f)) }
                                        }
                                    }
                                    break
                                }
                                if (!dragging && (abs(dx) > viewConfig.touchSlop || abs(dy) > viewConfig.touchSlop)) {
                                    if (replyingAction != null) break
                                    dragging = true
                                    longPress.cancel()
                                }
                                if (dragging) {
                                    change.consume()
                                    scope.launch {
                                        // Up follows the finger; down only stretches a little
                                        // (it expands on release); sideways follows freely.
                                        offsetY.snapTo(if (dy < 0f) dy else dy * 0.25f)
                                        offsetX.snapTo(if (abs(dx) > abs(dy)) dx else 0f)
                                    }
                                }
                            }
                        } finally {
                            touching = false
                        }
                    }
                },
        ) {
            Column(Modifier.fillMaxWidth()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
                ) {
                    if (settingsMode) {
                        HeadsUpSettings(
                            notification = notification,
                            appName = appName,
                            accent = accent,
                            onDone = { settingsMode = false },
                            onSnooze = { ms -> leave(then = { onSnooze(ms) }) },
                            onLeave = { leave() },
                        )
                    } else {
                        Row(verticalAlignment = Alignment.Top) {
                            HeadsUpAvatar(avatar = avatar, appIcon = appIcon, ringColor = cardBg, theme = theme)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = buildString {
                                            append(if (theme is ShadeTheme.Nothing) appName.uppercase() else appName)
                                            notification.conversationTitle?.takeIf { it.isNotBlank() && it != notification.title }
                                                ?.let { append(" · ").append(it) }
                                            append(" · now")
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = mono),
                                        color = if (theme is ShadeTheme.Cyberpunk) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    val hasMore = notification.actions.isNotEmpty() || picture != null ||
                                        notification.text.length > 80 || notification.text.count { it == '\n' } > 1
                                    if (hasMore && !notification.isUrgent) {
                                        Icon(
                                            Icons.Default.KeyboardArrowDown,
                                            contentDescription = if (expanded) "Collapse" else "Expand",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .graphicsLayer { rotationZ = if (expanded) 180f else 0f },
                                        )
                                    }
                                }
                                if (notification.title.isNotBlank()) {
                                    Text(
                                        notification.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold, fontFamily = mono, fontSize = 15.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = if (expanded) 2 else 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                val clock = com.supershade.ui.shade.rememberLiveClock(
                                    notification.chronometerBase.takeIf { notification.text.isBlank() },
                                    notification.chronometerCountDown,
                                )
                                if (clock != null || notification.text.isNotBlank()) {
                                    Text(
                                        clock ?: notification.text,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = mono, lineHeight = 19.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = if (expanded) 10 else 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (picture != null && !expanded) {
                                Spacer(Modifier.width(10.dp))
                                Image(
                                    bitmap = picture,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
                                )
                            }
                        }

                        // One-time code: copy straight from the pop-up.
                        notification.otpCode?.let { code ->
                            var copied by remember(code) { mutableStateOf(false) }
                            FilledTonalButton(
                                onClick = {
                                    if (com.supershade.util.OtpClipboard.copy(ctx, code)) {
                                        haptics.tileToggleOn()
                                        copied = true
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.padding(top = 10.dp).fillMaxWidth().height(42.dp),
                            ) {
                                Text(
                                    if (copied) "Copied $code" else "Copy code  $code",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, fontSize = 15.sp,
                                    ),
                                )
                            }
                        }

                        // One-tap replies, visible without expanding (the app's + Android's suggestions).
                        val quickReply = notification.actions.firstOrNull { it.replyInput != null }
                        if (quickReply != null && notification.smartReplies.isNotEmpty() && replyingAction == null && !settingsMode) {
                            Row(
                                Modifier.padding(top = 10.dp).fillMaxWidth()
                                    .horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                notification.smartReplies.forEach { suggestion ->
                                    Surface(
                                        onClick = {
                                            val ri = quickReply.replyInput ?: return@Surface
                                            haptics.tileToggleOn()
                                            val intent = Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
                                            RemoteInput.addResultsToIntent(
                                                arrayOf(ri), intent,
                                                Bundle().apply { putCharSequence(ri.resultKey, suggestion) },
                                            )
                                            com.supershade.util.PendingIntents.send(quickReply.pendingIntent, ctx, intent, what = "heads-up smart reply")
                                            leave()
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            suggestion,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium, fontFamily = mono),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = expanded,
                            enter = expandVertically(spring(1f, 500f)) + fadeIn(tween(160)),
                            exit = shrinkVertically(spring(1f, 600f)) + fadeOut(tween(120)),
                        ) {
                            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (picture != null) {
                                    Image(
                                        bitmap = picture,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 200.dp)
                                            .clip(RoundedCornerShape(18.dp)),
                                    )
                                }
                                val action = replyingAction
                                if (action != null) {
                                    ReplyRow(
                                        replyText = replyText,
                                        onTextChange = { replyText = it },
                                        accent = accent,
                                        onSend = {
                                            haptics.tileToggleOn()
                                            val ri = action.replyInput
                                            if (ri != null) {
                                                val intent = Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
                                                RemoteInput.addResultsToIntent(
                                                    arrayOf(ri), intent,
                                                    Bundle().apply { putCharSequence(ri.resultKey, replyText) },
                                                )
                                                com.supershade.util.PendingIntents.send(action.pendingIntent, ctx, intent, what = "heads-up reply")
                                            }
                                            replyingAction = null
                                            leave()
                                        },
                                    )
                                } else if (notification.actions.isNotEmpty()) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        notification.actions.take(3).forEach { a ->
                                            FilledTonalButton(
                                                onClick = {
                                                    haptics.tileToggleOn()
                                                    if (a.replyInput != null) {
                                                        replyText = ""
                                                        replyingAction = a
                                                    } else {
                                                        com.supershade.util.PendingIntents.send(a.pendingIntent, what = "heads-up action")
                                                        leave()
                                                    }
                                                },
                                                shape = RoundedCornerShape(50),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                modifier = Modifier.weight(1f).height(40.dp),
                                            ) {
                                                Text(
                                                    if (theme is ShadeTheme.Nothing) a.label.uppercase() else a.label,
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.SemiBold, fontFamily = mono,
                                                        fontSize = if (a.label.length > 12) 12.sp else 14.sp,
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Countdown hairline: how long the pop-up will stay (pauses while touched).
                if (!notification.isUrgent && !expanded && !settingsMode) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 26.dp)
                            .padding(bottom = 6.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(countdown.value.coerceIn(0f, 1f))
                                .height(2.dp)
                                .background(accent.copy(alpha = 0.55f)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeadsUpAvatar(avatar: ImageBitmap?, appIcon: ImageBitmap?, ringColor: Color, theme: ShadeTheme) {
    val bigShape: Shape = if (theme is ShadeTheme.Nothing) RoundedCornerShape(10.dp) else CircleShape
    Box(Modifier.size(44.dp)) {
        when {
            avatar != null -> {
                Image(
                    bitmap = avatar,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(bigShape),
                )
                if (appIcon != null) {
                    // App badge on the contact photo, ringed in the card colour (as in Android's
                    // conversation notifications).
                    Image(
                        bitmap = appIcon,
                        contentDescription = null,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 3.dp, y = 3.dp)
                            .size(20.dp)
                            .border(2.dp, ringColor, CircleShape)
                            .padding(2.dp)
                            .clip(CircleShape),
                    )
                }
            }
            appIcon != null -> Image(
                bitmap = appIcon,
                contentDescription = null,
                modifier = Modifier.size(44.dp).clip(bigShape),
            )
            else -> Box(
                Modifier.size(44.dp).clip(bigShape).background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Default.Notifications, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun ReplyRow(replyText: String, onTextChange: (String) -> Unit, accent: Color, onSend: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = replyText,
            onValueChange = onTextChange,
            placeholder = { Text("Reply…") },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.weight(1f).focusRequester(focus),
        )
        IconButton(onClick = onSend, enabled = replyText.isNotBlank()) {
            Icon(
                Icons.AutoMirrored.Filled.Send,
                contentDescription = "Send reply",
                tint = if (replyText.isNotBlank()) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            )
        }
    }
}

@Composable
private fun HeadsUpSettings(
    notification: ShadeNotification,
    appName: String,
    accent: Color,
    onDone: () -> Unit,
    onSnooze: (Long) -> Unit,
    onLeave: () -> Unit,
) {
    val ctx = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "$appName notifications",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                "Done",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onDone() }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = {
                    runCatching {
                        ctx.startActivity(
                            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, notification.packageName)
                                .putExtra(Settings.EXTRA_CHANNEL_ID, notification.channelId.orEmpty())
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }.onFailure {
                        runCatching {
                            ctx.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, notification.packageName)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    }
                    onLeave()
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Default.NotificationsOff, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Turn off", maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    runCatching {
                        ctx.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, notification.packageName)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                    onLeave()
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Default.Settings, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Settings", maxLines = 1)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.Snooze, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Text("Snooze", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf("15 min" to 15 * 60_000L, "1 hour" to 60 * 60_000L, "4 hours" to 4 * 60 * 60_000L).forEach { (label, ms) ->
                OutlinedButton(
                    onClick = { onSnooze(ms) },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(32.dp),
                ) { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) }
            }
        }
    }
}
