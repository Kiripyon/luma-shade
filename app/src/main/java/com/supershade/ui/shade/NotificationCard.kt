package com.supershade.ui.shade

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.text.font.FontFamily
import com.supershade.ui.theme.LocalShadeTheme
import com.supershade.ui.theme.ShadeTheme
import com.supershade.ui.theme.ChamferedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.graphicsLayer
import android.content.Intent
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Tune
import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import com.supershade.ui.theme.getCardBorder
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.Brush
import kotlin.math.roundToInt
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supershade.haptics.LocalSuperHaptics
import com.supershade.domain.notification.model.NotificationAction
import com.supershade.domain.notification.model.ShadeNotification

import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.core.graphics.drawable.toBitmap
import com.supershade.ui.theme.LocalShadeShapeScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationCard(
    notification: ShadeNotification,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onSnooze: ((Long) -> Unit)? = null,
    onHideChannel: (pkg: String, channelId: String) -> Unit = { _, _ -> },
    isPinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
    compact: Boolean = false,
    onReply: ((ShadeNotification, String) -> Unit)? = null,
    /**
     * Shown inside an expanded group card (One UI / Glass): no card of its own (background,
     * outline, shadow) and no picture, which would only repeat the group's app icon. Messages
     * read as plain rows under the group header, like Samsung's.
     */
    embedded: Boolean = false,
    /**
     * Silent notifications (One UI / Glass): one line with a small icon, like Android's minimised
     * notifications. Tapping the chevron shows it in full.
     */
    minimised: Boolean = false,
) {
    val context = LocalContext.current
    val haptics = LocalSuperHaptics.current ?: remember(context) { com.supershade.haptics.SuperHaptics(context) }
    val shapes = LocalShadeShapeScheme.current
    val shadeTheme = LocalShadeTheme.current
    // Plain row inside an expanded group (only the One UI / Glass layouts have one).
    val embeddedRow = embedded && (shadeTheme is ShadeTheme.OneUI || shadeTheme is ShadeTheme.Glass)
    var expanded by remember { mutableStateOf(false) }
    var replyingAction by remember { mutableStateOf<NotificationAction?>(null) }
    var showSettingsMenu by remember { mutableStateOf(false) }
    // Close the menu whenever the shade is hidden (its lifecycle drops below RESUMED).
    val menuLifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(menuLifecycle) {
        menuLifecycle.currentStateFlow.collect { st ->
            if (!st.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) showSettingsMenu = false
        }
    }

    // Resolve readable app name from the package
    val appName = rememberAppLabel(notification.packageName)

    val appIconBitmap = rememberAppIcon(notification.packageName)

    val largeIconBitmap = rememberLargeIcon(notification.key, notification.postTime, notification.largeIcon)

    val postTimeLabel by produceState(
        initialValue = relativeTime(notification.postTime),
        key1 = notification.postTime,
    ) {
        // A repost changes postTime, but produceState keeps the old label: refresh it now.
        value = relativeTime(notification.postTime)
        while (true) {
            delay(60_000L)
            value = relativeTime(notification.postTime)
        }
    }

    val displayTitle = when {
        notification.title.isNotBlank() -> notification.title
        notification.text.isNotBlank() -> appName
        else -> appName
    }
    // Timers that send no text (Android 17 MetricStyle) show their ticking time instead.
    val clock = rememberLiveClock(
        notification.chronometerBase.takeIf { notification.text.isBlank() }, notification.chronometerCountDown,
    )
    val displayText = when {
        clock != null -> clock
        notification.title.isNotBlank() -> notification.text
        else -> ""
    }
    // Expanded: the app's longer text when it gives one (as Samsung/Android show it).
    val expandedText = notification.bigText.takeIf { it.length > displayText.length } ?: displayText

    val swipeState = rememberFluidSwipeState(key = notification.key)
    // Same rule as the chevron below.
    val canExpandByDrag = notification.actions.isNotEmpty() || notification.picture != null || displayText.length > 50 || expandedText.length > displayText.length

    FluidSwipeToDismiss(
        state = swipeState,
        onDismissed = { onDismiss() },
        // Every card can be swiped away; non-dismissable ones are hidden in Luma instead.
        enableStartToEnd = true,
        enableEndToStart = true,
        revealWidth = if (onSnooze != null) SnoozeRevealWidth else null,
        modifier = modifier
            .fillMaxWidth()
            .pullDownToExpand(enabled = canExpandByDrag && !expanded) {
                haptics.lightTap()
                expanded = true
            },
        backgroundContent = {
            val isSwiping = !swipeState.isAtRest
            if (!isSwiping) return@FluidSwipeToDismiss
            val currentOffset = swipeState.offsetPx
            val alignment = if (currentOffset > 0f) Alignment.CenterStart else Alignment.CenterEnd
            val progress = swipeState.progress
            val isPastDismissThreshold = kotlin.math.abs(currentOffset) > swipeState.thresholdPx
            // Short of the dismiss point: the snooze button (swipe to snooze).
            if (onSnooze != null && !isPastDismissThreshold) {
                SwipeSnoozeBackground(
                    state = swipeState,
                    shape = shapes.card,
                    glass = shadeTheme is ShadeTheme.Glass,
                    onSnooze = { ms -> onSnooze(ms) },
                )
                return@FluidSwipeToDismiss
            }

            val badgeScale by animateFloatAsState(
                targetValue = if (isPastDismissThreshold) 1.08f else (0.80f + progress * 0.40f).coerceIn(0.80f, 1.0f),
                animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
                label = "swipeBadgeScale",
            )
            val iconRotation by animateFloatAsState(
                targetValue = if (isPastDismissThreshold) 0f else if (currentOffset > 0f) -12f else 12f,
                animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
                label = "swipeIconRotation",
            )
            val trackBgColor = when (shadeTheme) {
                is ShadeTheme.Cyberpunk -> Color(0xFFFF0055).copy(alpha = (progress * 0.40f).coerceIn(0f, 0.35f))
                is ShadeTheme.Nothing -> Color(0xFFD71920).copy(alpha = (progress * 0.45f).coerceIn(0f, 0.40f))
                else -> Color(0xFFE53935).copy(alpha = (progress * 0.45f).coerceIn(0f, 0.40f))
            }
            val badgeColor = when (shadeTheme) {
                is ShadeTheme.Cyberpunk -> if (isPastDismissThreshold) Color(0xFFFF0055) else Color(0xFFFF0055).copy(alpha = 0.85f)
                is ShadeTheme.Nothing -> if (isPastDismissThreshold) Color(0xFFD71920) else Color(0xFFD71920).copy(alpha = 0.85f)
                else -> if (isPastDismissThreshold) Color(0xFFE53935) else Color(0xFFE53935).copy(alpha = 0.85f)
            }
            val badgeShape = when (shadeTheme) {
                is ShadeTheme.Cyberpunk -> ChamferedCornerShape(6.dp)
                is ShadeTheme.Nothing -> RoundedCornerShape(8.dp)
                is ShadeTheme.Pixel -> RoundedCornerShape(50)
                else -> RoundedCornerShape(20.dp)
            }
            val badgeBorder = when (shadeTheme) {
                is ShadeTheme.Cyberpunk -> BorderStroke(1.dp, Color(0xFFFF007F))
                is ShadeTheme.Nothing -> BorderStroke(1.dp, Color.White.copy(alpha = 0.30f))
                else -> null
            }
            val label = when (shadeTheme) {
                is ShadeTheme.Cyberpunk -> "[PURGE]"
                is ShadeTheme.Nothing -> "DISMISS"
                else -> "Dismiss"
            }
            val icon = Icons.Default.Delete

            val iconSlideOffset by animateDpAsState(
                targetValue = if (currentOffset > 0f) {
                    ((progress.coerceIn(0f, 0.35f) / 0.35f - 1f) * 16f).dp
                } else {
                    ((1f - progress.coerceIn(0f, 0.35f) / 0.35f) * 16f).dp
                },
                animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
                label = "swipeIconSlide",
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shapes.card)
                    .background(trackBgColor),
                contentAlignment = alignment,
            ) {
                Surface(
                    shape = badgeShape,
                    color = badgeColor,
                    border = badgeBorder,
                    shadowElevation = if (isPastDismissThreshold) 6.dp else 1.dp,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .offset(x = iconSlideOffset)
                        .graphicsLayer {
                            scaleX = badgeScale
                            scaleY = badgeScale
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (currentOffset > 0f) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = Color.White,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = iconRotation },
                            )
                            if (progress > 0.25f) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = if (shadeTheme is ShadeTheme.Cyberpunk) FontFamily.Monospace else FontFamily.Default,
                                        fontSize = 12.5.sp,
                                    ),
                                    color = Color.White,
                                )
                            }
                        } else {
                            if (progress > 0.25f) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = if (shadeTheme is ShadeTheme.Cyberpunk) FontFamily.Monospace else FontFamily.Default,
                                        fontSize = 12.5.sp,
                                    ),
                                    color = Color.White,
                                )
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = Color.White,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = iconRotation },
                            )
                        }
                    }
                }
            }
        },
    ) {
        val dragProgress = swipeState.progress
        val isSwiping = !swipeState.isAtRest
        val cardScale = (1.0f - dragProgress * 0.04f).coerceIn(0.95f, 1.0f)
        val cardAlpha = if (dragProgress > 0.75f) (1f - (dragProgress - 0.75f) * 2.5f).coerceIn(0.4f, 1.0f) else 1.0f
        val cardElevation = (dragProgress * 8f).dp
        val baseThemeShape = when (shadeTheme) {
            is ShadeTheme.OneUI -> RoundedCornerShape(if (expanded) 30.dp else if (compact) 32.dp else 38.dp)
            is ShadeTheme.Glass -> RoundedCornerShape(if (compact) 22.dp else 26.dp)
            is ShadeTheme.Cyberpunk -> ChamferedCornerShape(10.dp)
            is ShadeTheme.Nothing -> RoundedCornerShape(16.dp)
            is ShadeTheme.Pixel -> RoundedCornerShape(26.dp)
            else -> shapes.card
        }

        val dynamicCardShape = if (isSwiping && dragProgress > 0.05f && baseThemeShape is RoundedCornerShape) {
            RoundedCornerShape(24.dp + (dragProgress * 6f).dp)
        } else {
            baseThemeShape
        }

        // "None" means none in every style.
        val cardBorder = if (com.supershade.ui.theme.LocalCardBorderWidth.current == com.supershade.settings.CardBorderWidth.NONE) null else when (shadeTheme) {
            is ShadeTheme.Cyberpunk -> BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.45f))
            is ShadeTheme.Nothing -> BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
            is ShadeTheme.OneUI -> if (com.supershade.ui.theme.LocalCardBorderWidth.current == com.supershade.settings.CardBorderWidth.NONE) null else BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
            is ShadeTheme.Pixel -> null
            // Same bright specular rim as the Glass Control Center modules.
            is ShadeTheme.Glass -> BorderStroke(1.dp, Glass.rim)
            else -> getCardBorder(alpha = 0.25f)
        }

        val cardBg = when (shadeTheme) {
            is ShadeTheme.Cyberpunk -> Color(0xFF0A0E1A)
            is ShadeTheme.Nothing -> Color(0xFF0D0F12)
            is ShadeTheme.OneUI -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f)
            is ShadeTheme.Glass -> Glass.module
            else -> MaterialTheme.colorScheme.surfaceContainer
        }

        Card(
            // Rows inside a group: gentle corners only (the big card radius clipped the first letters).
            shape = if (embeddedRow) RoundedCornerShape(12.dp) else dynamicCardShape,
            colors = CardDefaults.cardColors(
                containerColor = if (embeddedRow) Color.Transparent else cardBg,
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = if (embeddedRow) 0.dp else cardElevation),
            border = if (embeddedRow) null else cardBorder,
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                    alpha = cardAlpha
                }
                .combinedClickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = LocalIndication.current,
                    onClick = {
                        haptics.lightTap()
                        onClick()
                    },
                    onLongClick = {
                        haptics.sheetDetent()
                        showSettingsMenu = true
                    },
                ),
        ) {
            val oneUiPill = shadeTheme is ShadeTheme.OneUI || shadeTheme is ShadeTheme.Glass
            val hPadding = if (embeddedRow) 10.dp else if (oneUiPill) 16.dp else if (compact) 10.dp else 14.dp
            val minimisedRow = minimised && oneUiPill && !embeddedRow && !expanded
            val vPadding = if (embeddedRow || minimisedRow) 8.dp else if (oneUiPill) (if (compact) 9.dp else 13.dp) else if (compact) 6.dp else 12.dp
            val iconBoxSize = if (compact) 30.dp else 38.dp
            val iconRadius = if (compact) 8.dp else 12.dp
            val iconImgSize = if (compact) 26.dp else 34.dp
            val columnSpacing = if (compact) 9.dp else 12.dp

            val iconShape = when (shadeTheme) {
                is ShadeTheme.Cyberpunk -> ChamferedCornerShape(if (compact) 4.dp else 6.dp)
                is ShadeTheme.Nothing -> RoundedCornerShape(if (compact) 6.dp else 8.dp)
                is ShadeTheme.Pixel -> CircleShape
                else -> RoundedCornerShape(iconRadius)
            }

            Column(modifier = Modifier.padding(horizontal = hPadding, vertical = vPadding)) {
                val batteryParts = remember(displayText) { parseDeviceBattery(displayText) }
                val downloadDone = remember(displayTitle, displayText) { parseDownloadDone(displayTitle, displayText) }
                if ((shadeTheme is ShadeTheme.OneUI || shadeTheme is ShadeTheme.Glass) &&
                    batteryParts != null && notification.customView == null) {
                    // Earbuds battery ("Left 96% Case 85% Right 94%"): gauges instead of a text line.
                    DeviceBatteryRow(
                        title = displayTitle,
                        time = postTimeLabel,
                        parts = batteryParts,
                        glass = shadeTheme is ShadeTheme.Glass,
                    )
                } else if ((shadeTheme is ShadeTheme.OneUI || shadeTheme is ShadeTheme.Glass) &&
                    downloadDone != null && !expanded && notification.customView == null
                ) {
                    // Finished download: file-type tile, "Download complete", full file name, Open.
                    DownloadDoneRow(
                        done = downloadDone,
                        time = postTimeLabel,
                        appIcon = appIconBitmap,
                        glass = shadeTheme is ShadeTheme.Glass,
                        onOpen = onClick,
                    )
                } else if (shadeTheme is ShadeTheme.OneUI || shadeTheme is ShadeTheme.Glass) {
                    // One UI 8 card: big app icon (or contact photo), bold title with the time
                    // beside it, two lines of text, thumbnail + chevron on the right.
                    OneUiNotificationRow(
                        embedded = embeddedRow,
                        minimised = minimisedRow,
                        largeIcon = largeIconBitmap,
                        appIcon = appIconBitmap,
                        appName = appName,
                        title = displayTitle,
                        text = if (expanded) expandedText else displayText,
                        time = postTimeLabel,
                        picture = if (!expanded && !minimisedRow) notification.picture?.asImageBitmap() else null,
                        expanded = expanded,
                        canExpand = minimisedRow || notification.actions.isNotEmpty() || notification.picture != null || displayText.length > 50 || expandedText.length > displayText.length,
                        onToggleExpand = {
                            haptics.lightTap()
                            expanded = !expanded
                        },
                        compact = compact,
                        customView = notification.customView,
                        isPinned = isPinned,
                    )
                } else {
                // One UI / Multi-Theme notification row: Left icon badge + right content column
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(columnSpacing),
                    verticalAlignment = Alignment.Top,
                ) {
                    // App icon / avatar container
                    Box(
                        modifier = Modifier
                            .size(iconBoxSize)
                            .clip(iconShape)
                            .then(
                                if (shadeTheme is ShadeTheme.Cyberpunk) {
                                    Modifier
                                        .background(Color(0xFF00F0FF).copy(alpha = 0.10f))
                                        .border(BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.40f)), iconShape)
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            largeIconBitmap != null -> {
                                Image(
                                    bitmap = largeIconBitmap!!,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(iconBoxSize),
                                )
                                if (appIconBitmap != null) {
                                    val badgeBorderShape = when (shadeTheme) {
                                        is ShadeTheme.Cyberpunk -> ChamferedCornerShape(3.dp)
                                        is ShadeTheme.Nothing -> RoundedCornerShape(4.dp)
                                        is ShadeTheme.Pixel -> CircleShape
                                        else -> RoundedCornerShape(6.dp)
                                    }
                                    val badgeBorderStroke = when (shadeTheme) {
                                        is ShadeTheme.Cyberpunk -> BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.70f))
                                        is ShadeTheme.Nothing -> BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                                        else -> null
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(if (compact) 14.dp else 18.dp)
                                            .clip(badgeBorderShape)
                                            .background(
                                                when (shadeTheme) {
                                                    is ShadeTheme.Cyberpunk -> Color(0xFF060914)
                                                    is ShadeTheme.Nothing -> Color(0xFF101216)
                                                    else -> MaterialTheme.colorScheme.surfaceContainer
                                                }
                                            )
                                            .then(if (badgeBorderStroke != null) Modifier.border(badgeBorderStroke, badgeBorderShape) else Modifier)
                                            .padding(1.5.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Image(
                                            bitmap = appIconBitmap!!,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(badgeBorderShape),
                                        )
                                    }
                                }
                            }
                            appIconBitmap != null -> {
                                Image(
                                    bitmap = appIconBitmap!!,
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(iconImgSize)
                                        .clip(RoundedCornerShape(if (compact) 6.dp else 8.dp)),
                                )
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .size(iconBoxSize)
                                        .clip(RoundedCornerShape(iconRadius))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = appName.take(1).uppercase(),
                                        style = if (compact)
                                            MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        else
                                            MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                    }

                    // Content column: App header (name · time, expand chevron), Title, Text body
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
                                modifier = Modifier.weight(1f, fill = false),
                            ) {
                                Text(
                                    text = if (notification.isConversation && notification.conversationTitle != null)
                                        "$appName · ${notification.conversationTitle}"
                                    else if (shadeTheme is ShadeTheme.Cyberpunk) "[${appName.uppercase()}]"
                                    else if (shadeTheme is ShadeTheme.Nothing) appName.uppercase()
                                    else appName,
                                    style = if (compact)
                                        MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = if (shadeTheme is ShadeTheme.Cyberpunk) FontFamily.Monospace else FontFamily.Default,
                                            fontSize = 11.sp,
                                        )
                                    else
                                        MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = if (shadeTheme is ShadeTheme.Cyberpunk) FontFamily.Monospace else FontFamily.Default,
                                        ),
                                    color = if (shadeTheme is ShadeTheme.Cyberpunk) Color(0xFF00F0FF) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (shadeTheme is ShadeTheme.Nothing) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFD71920)),
                                    )
                                } else {
                                    Text(
                                        text = if (shadeTheme is ShadeTheme.Cyberpunk) "//" else "·",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = if (shadeTheme is ShadeTheme.Cyberpunk) FontFamily.Monospace else FontFamily.Default,
                                            fontSize = if (compact) 10.sp else 11.sp,
                                        ),
                                        color = if (shadeTheme is ShadeTheme.Cyberpunk) Color(0xFFFF007F) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    )
                                }
                                Text(
                                    text = if (shadeTheme is ShadeTheme.Cyberpunk) "[$postTimeLabel]" else postTimeLabel,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = if (shadeTheme is ShadeTheme.Cyberpunk) FontFamily.Monospace else FontFamily.Default,
                                        fontSize = if (compact) 10.sp else 11.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                )
                                if (isPinned) {
                                    Surface(
                                        shape = when (shadeTheme) {
                                            is ShadeTheme.Cyberpunk -> ChamferedCornerShape(3.dp)
                                            is ShadeTheme.Nothing -> RoundedCornerShape(4.dp)
                                            else -> RoundedCornerShape(50)
                                        },
                                        color = when (shadeTheme) {
                                            is ShadeTheme.Cyberpunk -> Color(0xFF00F0FF).copy(alpha = 0.20f)
                                            is ShadeTheme.Nothing -> Color(0xFFD71920).copy(alpha = 0.20f)
                                            else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.70f)
                                        },
                                        border = when (shadeTheme) {
                                            is ShadeTheme.Cyberpunk -> BorderStroke(0.5.dp, Color(0xFF00F0FF).copy(alpha = 0.60f))
                                            is ShadeTheme.Nothing -> BorderStroke(0.5.dp, Color(0xFFD71920).copy(alpha = 0.50f))
                                            else -> null
                                        },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PushPin,
                                                contentDescription = "Pinned",
                                                tint = when (shadeTheme) {
                                                    is ShadeTheme.Cyberpunk -> Color(0xFF00F0FF)
                                                    is ShadeTheme.Nothing -> Color(0xFFD71920)
                                                    else -> MaterialTheme.colorScheme.primary
                                                },
                                                modifier = Modifier.size(if (compact) 9.dp else 11.dp),
                                            )
                                            Text(
                                                text = when (shadeTheme) {
                                                    is ShadeTheme.Cyberpunk -> "PINNED"
                                                    is ShadeTheme.Nothing -> "PIN"
                                                    else -> "Pinned"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = if (compact) 8.5.sp else 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = if (shadeTheme is ShadeTheme.Cyberpunk) FontFamily.Monospace else FontFamily.Default,
                                                ),
                                                color = when (shadeTheme) {
                                                    is ShadeTheme.Cyberpunk -> Color(0xFF00F0FF)
                                                    is ShadeTheme.Nothing -> Color.White
                                                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            if (notification.isVipAlert) {
                                Surface(
                                    shape = shapes.chip,
                                    color = when (shadeTheme) {
                                        is ShadeTheme.Cyberpunk -> Color(0xFFFF0055).copy(alpha = 0.20f)
                                        is ShadeTheme.Nothing -> Color(0xFFD71920).copy(alpha = 0.20f)
                                        else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        when (shadeTheme) {
                                            is ShadeTheme.Cyberpunk -> Color(0xFFFF0055).copy(alpha = 0.60f)
                                            is ShadeTheme.Nothing -> Color(0xFFD71920).copy(alpha = 0.50f)
                                            else -> MaterialTheme.colorScheme.error.copy(alpha = 0.40f)
                                        }
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = "VIP Alert",
                                            tint = when (shadeTheme) {
                                                is ShadeTheme.Cyberpunk -> Color(0xFFFF0055)
                                                is ShadeTheme.Nothing -> Color(0xFFD71920)
                                                else -> MaterialTheme.colorScheme.error
                                            },
                                            modifier = Modifier.size(if (compact) 9.dp else 11.dp),
                                        )
                                        Text(
                                            text = when (shadeTheme) {
                                                is ShadeTheme.Cyberpunk -> "[VIP // ALERT]"
                                                is ShadeTheme.Nothing -> "VIP"
                                                else -> "Urgent"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = if (compact) 8.5.sp else 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = if (shadeTheme is ShadeTheme.Cyberpunk) FontFamily.Monospace else FontFamily.Default,
                                            ),
                                            color = when (shadeTheme) {
                                                is ShadeTheme.Cyberpunk -> Color(0xFFFF0055)
                                                is ShadeTheme.Nothing -> Color.White
                                                else -> MaterialTheme.colorScheme.onErrorContainer
                                            },
                                        )
                                    }
                                }
                            }

                            val canExpand = notification.actions.isNotEmpty() || notification.picture != null || displayText.length > 50
                            val chevronRotation by animateFloatAsState(
                                targetValue = if (expanded) 180f else 0f,
                                animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
                                label = "chevronRotation",
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 2.dp),
                            ) {
                                if (onSnooze != null) {
                                    IconButton(
                                        onClick = {
                                            haptics.lightTap()
                                            showSettingsMenu = true
                                        },
                                        modifier = Modifier.size(if (compact) 28.dp else 38.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Snooze,
                                            contentDescription = "Snooze notification",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.70f),
                                            modifier = Modifier.size(if (compact) 15.dp else 18.dp),
                                        )
                                    }
                                }
                                if (canExpand) {
                                    IconButton(
                                        onClick = {
                                            haptics.lightTap()
                                            expanded = !expanded
                                        },
                                        modifier = Modifier.size(if (compact) 28.dp else 36.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = if (expanded) "Collapse notification details" else "Expand notification details",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(if (compact) 18.dp else 22.dp)
                                                .graphicsLayer { rotationZ = chevronRotation },
                                        )
                                    }
                                }
                            }
                        }

                        if (!compact) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (displayText.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = displayText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            // Compact mode: ultra-sleek layout fitting more context in minimal height
                            if (!expanded && displayText.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = displayTitle,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Text(
                                        text = "— $displayText",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            } else {
                                Text(
                                    text = displayTitle,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 1.dp),
                                )
                                if (expanded && displayText.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = displayText,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = Int.MAX_VALUE,
                                    )
                                }
                            }
                        }
                    }
                }

                }

                // Notification progress bar (downloads, installs, etc.)
                val hasProgress = notification.isProgressIndeterminate ||
                    (notification.progressMax > 0 && notification.progress >= 0)
                if (hasProgress) {
                    Spacer(Modifier.height(8.dp))
                    ThemedNotificationProgressBar(
                        progress = notification.progress,
                        progressMax = notification.progressMax,
                        isIndeterminate = notification.isProgressIndeterminate,
                        shadeTheme = shadeTheme,
                    )
                }

                // Smart OTP / 2FA Verification Code Action Chip (NotiStar & Android 16 SystemUI style)
                if (notification.otpCode != null) {
                    val otp = notification.otpCode
                    var isCopied by remember(otp) { mutableStateOf(false) }
                    Surface(
                        onClick = {
                            haptics.tileToggleOn()
                            try {
                                com.supershade.util.OtpClipboard.copy(context, otp)
                                isCopied = true
                                Toast.makeText(context, "Copied $otp to clipboard", Toast.LENGTH_SHORT).show()
                            } catch (_: Exception) {}
                        },
                        shape = when (shadeTheme) {
                            is ShadeTheme.Cyberpunk -> ChamferedCornerShape(4.dp)
                            is ShadeTheme.Nothing -> RoundedCornerShape(8.dp)
                            is ShadeTheme.Pixel -> RoundedCornerShape(50)
                            else -> RoundedCornerShape(12.dp)
                        },
                        color = when (shadeTheme) {
                            is ShadeTheme.Cyberpunk -> if (isCopied) Color(0xFF00F0FF).copy(alpha = 0.25f) else Color(0xFF00F0FF).copy(alpha = 0.12f)
                            is ShadeTheme.Nothing -> if (isCopied) Color(0xFFD71920) else Color(0xFF1E2126)
                            else -> if (isCopied) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                        },
                        border = BorderStroke(
                            1.dp,
                            when (shadeTheme) {
                                is ShadeTheme.Cyberpunk -> Color(0xFF00F0FF).copy(alpha = 0.80f)
                                is ShadeTheme.Nothing -> Color.White.copy(alpha = 0.25f)
                                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)
                            }
                        ),
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = "Copy code",
                                tint = when (shadeTheme) {
                                    is ShadeTheme.Cyberpunk -> Color(0xFF00F0FF)
                                    is ShadeTheme.Nothing -> Color.White
                                    else -> if (isCopied) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (isCopied) "Copied $otp" else "Copy code: $otp",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = if (shadeTheme is ShadeTheme.Cyberpunk || shadeTheme is ShadeTheme.Nothing) FontFamily.Monospace else FontFamily.Default,
                                    fontSize = 12.sp,
                                ),
                                color = when (shadeTheme) {
                                    is ShadeTheme.Cyberpunk -> Color(0xFF00F0FF)
                                    is ShadeTheme.Nothing -> Color.White
                                    else -> if (isCopied) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                },
                            )
                        }
                    }
                }

                // Settings & Snooze dropdown — shown on long-press (OS-style)
                DropdownMenu(
                    expanded = showSettingsMenu,
                    onDismissRequest = { showSettingsMenu = false },
                    // Don't take focus: the shade closes when its window loses focus, which used to hide
                    // the shade under a still-open (invisible) menu.
                    properties = androidx.compose.ui.window.PopupProperties(focusable = false, dismissOnClickOutside = true),
                ) {
                    if (notification.title.isNotBlank() || notification.text.isNotBlank() || notification.bigText.isNotBlank()) {
                        DropdownMenuItem(
                            text = { Text("Copy text", style = MaterialTheme.typography.bodyMedium) },
                            leadingIcon = {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(20.dp))
                            },
                            onClick = {
                                showSettingsMenu = false
                                val body = notification.bigText.ifBlank { notification.text }
                                val copied = listOf(notification.title, body).filter { it.isNotBlank() }.joinToString("\n")
                                runCatching {
                                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                        as android.content.ClipboardManager
                                    val clip = android.content.ClipData.newPlainText("Notification", copied)
                                    // A one-time code is marked sensitive so the system hides it in the clipboard preview.
                                    if (com.supershade.domain.notification.OtpDetector.extractOtp(notification.title, body) != null) {
                                        clip.description.extras = android.os.PersistableBundle().apply {
                                            putBoolean("android.content.extra.IS_SENSITIVE", true)
                                        }
                                    }
                                    clipboard.setPrimaryClip(clip)
                                }
                            },
                        )
                    }
                    // With a channel there is an "Open notification settings" entry below.
                    if (notification.channelId == null) {
                        DropdownMenuItem(
                            text = { Text("Notification settings", style = MaterialTheme.typography.bodyMedium) },
                            leadingIcon = {
                                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(20.dp))
                            },
                            onClick = {
                                showSettingsMenu = false
                                try {
                                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, notification.packageName)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Luma rules for this app", style = MaterialTheme.typography.bodyMedium) },
                        leadingIcon = {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(20.dp))
                        },
                        onClick = {
                            showSettingsMenu = false
                            runCatching {
                                context.startActivity(
                                    Intent(context, com.supershade.MainActivity::class.java)
                                        .putExtra(com.supershade.ui.settings.SettingsNav.EXTRA_PAGE, "apps")
                                        .putExtra(com.supershade.ui.settings.SettingsNav.EXTRA_APP, notification.packageName)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                                )
                            }
                        },
                    )
                    if (notification.isOngoing) {
                        DropdownMenuItem(
                            text = { Text("Hide sticky notification", style = MaterialTheme.typography.bodyMedium) },
                            leadingIcon = {
                                Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(20.dp))
                            },
                            onClick = {
                                showSettingsMenu = false
                                onHideChannel(notification.packageName, notification.channelId ?: "sticky")
                            },
                        )
                    }
                    if (notification.channelId != null) {
                        DropdownMenuItem(
                            text = { Text("Turn off notifications", style = MaterialTheme.typography.bodyMedium) },
                            leadingIcon = {
                                Icon(Icons.Default.NotificationsOff, contentDescription = null, modifier = Modifier.size(20.dp))
                            },
                            onClick = {
                                showSettingsMenu = false
                                onHideChannel(notification.packageName, notification.channelId)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Open notification settings →", style = MaterialTheme.typography.bodyMedium) },
                            leadingIcon = {
                                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(20.dp))
                            },
                            onClick = {
                                showSettingsMenu = false
                                try {
                                    val intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, notification.packageName)
                                        putExtra(Settings.EXTRA_CHANNEL_ID, notification.channelId)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            },
                        )
                    } else if (!notification.isOngoing) {
                        DropdownMenuItem(
                            text = { Text("Turn off notifications from app", style = MaterialTheme.typography.bodyMedium) },
                            leadingIcon = {
                                Icon(Icons.Default.NotificationsOff, contentDescription = null, modifier = Modifier.size(20.dp))
                            },
                            onClick = {
                                showSettingsMenu = false
                                onHideChannel(notification.packageName, "default")
                            },
                        )
                    }
                    if (onTogglePin != null) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isPinned) "Unpin from top" else "Pin to top",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.PushPin,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            onClick = {
                                showSettingsMenu = false
                                haptics.lightTap()
                                onTogglePin()
                            },
                        )
                    }
                    if (onSnooze != null) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        val smartSnoozePresets = remember {
                            val now = java.util.Calendar.getInstance()
                            val evening = java.util.Calendar.getInstance().apply {
                                set(java.util.Calendar.HOUR_OF_DAY, 18)
                                set(java.util.Calendar.MINUTE, 0)
                                set(java.util.Calendar.SECOND, 0)
                                set(java.util.Calendar.MILLISECOND, 0)
                                if (before(now)) {
                                    add(java.util.Calendar.DAY_OF_YEAR, 1)
                                }
                            }
                            val eveningMs = (evening.timeInMillis - now.timeInMillis).coerceAtLeast(15 * 60 * 1000L)
                            val eveningLabel = if (evening.get(java.util.Calendar.DAY_OF_YEAR) == now.get(java.util.Calendar.DAY_OF_YEAR))
                                "This Evening (6 PM)" else "Tomorrow Evening (6 PM)"

                            val morning = java.util.Calendar.getInstance().apply {
                                add(java.util.Calendar.DAY_OF_YEAR, 1)
                                set(java.util.Calendar.HOUR_OF_DAY, 9)
                                set(java.util.Calendar.MINUTE, 0)
                                set(java.util.Calendar.SECOND, 0)
                                set(java.util.Calendar.MILLISECOND, 0)
                            }
                            val morningMs = (morning.timeInMillis - now.timeInMillis).coerceAtLeast(30 * 60 * 1000L)

                            listOf(
                                "Snooze 15 minutes" to 15 * 60 * 1_000L,
                                "Snooze 1 hour"     to 60 * 60 * 1_000L,
                                "Snooze 2 hours"    to 2 * 60 * 60 * 1_000L,
                                eveningLabel        to eveningMs,
                                "Tomorrow (9 AM)"   to morningMs,
                            )
                        }
                        smartSnoozePresets.forEach { (label, delayMs) ->
                            DropdownMenuItem(
                                text = { Text(label, style = MaterialTheme.typography.bodyMedium) },
                                leadingIcon = {
                                    Icon(Icons.Default.Snooze, contentDescription = null, modifier = Modifier.size(20.dp))
                                },
                                onClick = {
                                    haptics.sheetDetent()
                                    onSnooze.invoke(delayMs)
                                    showSettingsMenu = false
                                },
                            )
                        }
                    }
                }

                // BigPicture preview — shown in expanded state
                if (expanded && notification.picture != null) {
                    Spacer(Modifier.height(8.dp))
                    val bigPicShape = when (shadeTheme) {
                        is ShadeTheme.Cyberpunk -> ChamferedCornerShape(8.dp)
                        is ShadeTheme.Nothing -> RoundedCornerShape(10.dp)
                        is ShadeTheme.Pixel -> RoundedCornerShape(18.dp)
                        else -> RoundedCornerShape(14.dp)
                    }
                    val bigPicBorder = when (shadeTheme) {
                        is ShadeTheme.Cyberpunk -> BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.40f))
                        is ShadeTheme.Nothing -> BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                        else -> null
                    }
                    Image(
                        bitmap = notification.picture.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .clip(bigPicShape)
                            .then(if (bigPicBorder != null) Modifier.border(bigPicBorder, bigPicShape) else Modifier),
                    )
                }

                // One-tap replies (the app's suggestions + Android's), sent straight away.
                val quickReplyAction = notification.actions.firstOrNull { it.replyInput != null }
                if (expanded && quickReplyAction != null && notification.smartReplies.isNotEmpty() && replyingAction == null) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    ) {
                        notification.smartReplies.forEach { suggestion ->
                            Surface(
                                onClick = {
                                    val ri = quickReplyAction.replyInput ?: return@Surface
                                    haptics.tileToggleOn()
                                    val intent = android.content.Intent().addFlags(android.content.Intent.FLAG_RECEIVER_FOREGROUND)
                                    android.app.RemoteInput.addResultsToIntent(
                                        arrayOf(ri), intent,
                                        android.os.Bundle().apply { putCharSequence(ri.resultKey, suggestion) },
                                    )
                                    com.supershade.util.PendingIntents.send(quickReplyAction.pendingIntent, context, intent, what = "smart_reply")
                                    onReply?.invoke(notification, suggestion)
                                },
                                shape = RoundedCornerShape(50),
                                color = if (shadeTheme is ShadeTheme.Glass) Glass.bubbleOff else MaterialTheme.colorScheme.secondaryContainer,
                                border = if (shadeTheme is ShadeTheme.Glass) BorderStroke(1.dp, Glass.rim) else null,
                            ) {
                                Text(
                                    suggestion,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                    color = if (shadeTheme is ShadeTheme.Glass) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }

                if (expanded && notification.actions.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        notification.actions.take(3).forEach { action ->
                            val actionInteraction = remember { MutableInteractionSource() }
                            val isActionPressed by actionInteraction.collectIsPressedAsState()
                            val actionScale by animateFloatAsState(
                                targetValue = if (isActionPressed) 0.94f else 1.0f,
                                animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
                                label = "actionScale",
                            )

                            val actionShape = when (shadeTheme) {
                                is ShadeTheme.Cyberpunk -> ChamferedCornerShape(6.dp)
                                is ShadeTheme.Nothing -> RoundedCornerShape(8.dp)
                                is ShadeTheme.Pixel -> RoundedCornerShape(50)
                                is ShadeTheme.OneUI -> RoundedCornerShape(14.dp)
                                else -> shapes.chip
                            }
                            val actionBorder = when (shadeTheme) {
                                is ShadeTheme.Cyberpunk -> BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.40f))
                                is ShadeTheme.Nothing -> BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
                                is ShadeTheme.Pixel -> null
                                is ShadeTheme.OneUI -> if (com.supershade.ui.theme.LocalCardBorderWidth.current == com.supershade.settings.CardBorderWidth.NONE) null else BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                else -> getCardBorder(alpha = 0.35f)
                            }
                            val actionBg = when (shadeTheme) {
                                is ShadeTheme.Cyberpunk -> Color(0xFF050B14)
                                is ShadeTheme.Nothing -> Color(0xFF14171C)
                                is ShadeTheme.Pixel -> MaterialTheme.colorScheme.secondaryContainer
                                is ShadeTheme.OneUI -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.75f)
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                            val actionText = when (shadeTheme) {
                                is ShadeTheme.Cyberpunk -> "[${action.label.uppercase()}]"
                                is ShadeTheme.Nothing -> action.label.uppercase()
                                else -> action.label
                            }

                            Surface(
                                onClick = {
                                    haptics.lightTap()
                                    if (action.replyInput != null) {
                                        replyingAction = action
                                    } else {
                                        com.supershade.util.PendingIntents.send(action.pendingIntent, what = "action")
                                    }
                                },
                                interactionSource = actionInteraction,
                                shape = actionShape,
                                color = actionBg,
                                border = actionBorder,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (compact) 30.dp else 38.dp)
                                    .graphicsLayer {
                                        scaleX = actionScale
                                        scaleY = actionScale
                                    },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp),
                                ) {
                                    val actionFontSize = if (action.label.length > 12) 10.sp else 11.sp
                                    Text(
                                        text = actionText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = if (shadeTheme is ShadeTheme.Cyberpunk) FontFamily.Monospace else FontFamily.Default,
                                            fontSize = actionFontSize,
                                        ),
                                        color = when (shadeTheme) {
                                            is ShadeTheme.Cyberpunk -> Color(0xFF00F0FF)
                                            is ShadeTheme.Pixel -> MaterialTheme.colorScheme.onSecondaryContainer
                                            is ShadeTheme.Nothing -> Color.White
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                    AnimatedVisibility(visible = replyingAction != null) {
                        replyingAction?.let { action ->
                            var replyText by remember(action) { mutableStateOf("") }
                            fun sendReply() {
                                val ri = action.replyInput ?: return
                                if (replyText.isBlank()) return
                                haptics.tileToggleOn()
                                val intent = android.content.Intent().addFlags(android.content.Intent.FLAG_RECEIVER_FOREGROUND)
                                android.app.RemoteInput.addResultsToIntent(
                                    arrayOf(ri), intent,
                                    android.os.Bundle().apply { putCharSequence(ri.resultKey, replyText) }
                                )
                                com.supershade.util.PendingIntents.send(action.pendingIntent, context, intent, what = "reply")
                                onReply?.invoke(notification, replyText)
                                replyingAction = null
                            }

                            val replyShape = when (shadeTheme) {
                                is ShadeTheme.Cyberpunk -> ChamferedCornerShape(6.dp)
                                is ShadeTheme.Nothing -> RoundedCornerShape(8.dp)
                                is ShadeTheme.Pixel -> RoundedCornerShape(24.dp)
                                else -> RoundedCornerShape(18.dp)
                            }
                            val replyBg = when (shadeTheme) {
                                is ShadeTheme.Cyberpunk -> Color(0xFF050B14)
                                is ShadeTheme.Nothing -> Color(0xFF12151A)
                                else -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
                            }
                            val placeholderText = when (shadeTheme) {
                                is ShadeTheme.Cyberpunk -> "[INPUT_TRANSMISSION...]"
                                is ShadeTheme.Nothing -> "REPLY..."
                                else -> "Reply…"
                            }

                            val sendBtnShape = when (shadeTheme) {
                                is ShadeTheme.Cyberpunk -> ChamferedCornerShape(6.dp)
                                is ShadeTheme.Nothing -> CircleShape
                                is ShadeTheme.Pixel -> CircleShape
                                else -> RoundedCornerShape(14.dp)
                            }
                            val sendBtnColor = when (shadeTheme) {
                                is ShadeTheme.Cyberpunk -> if (replyText.isNotBlank()) Color(0xFF00F0FF) else Color(0xFF00F0FF).copy(alpha = 0.15f)
                                is ShadeTheme.Nothing -> if (replyText.isNotBlank()) Color(0xFFD71920) else Color(0xFF20242C)
                                else -> if (replyText.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                            val sendBtnTint = when (shadeTheme) {
                                is ShadeTheme.Cyberpunk -> if (replyText.isNotBlank()) Color.Black else Color(0xFF00F0FF).copy(alpha = 0.5f)
                                is ShadeTheme.Nothing -> if (replyText.isNotBlank()) Color.White else Color.White.copy(alpha = 0.4f)
                                else -> if (replyText.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = replyText,
                                    onValueChange = { replyText = it },
                                    placeholder = {
                                        Text(
                                            text = placeholderText,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = if (shadeTheme is ShadeTheme.Cyberpunk) FontFamily.Monospace else FontFamily.Default,
                                            ),
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    shape = replyShape,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = if (shadeTheme is ShadeTheme.Cyberpunk) FontFamily.Monospace else FontFamily.Default,
                                        color = if (shadeTheme is ShadeTheme.Cyberpunk) Color(0xFF00F0FF) else MaterialTheme.colorScheme.onSurface,
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = when (shadeTheme) {
                                            is ShadeTheme.Cyberpunk -> Color(0xFF00F0FF)
                                            is ShadeTheme.Nothing -> Color.White
                                            else -> MaterialTheme.colorScheme.primary
                                        },
                                        unfocusedBorderColor = when (shadeTheme) {
                                            is ShadeTheme.Cyberpunk -> Color(0xFF00F0FF).copy(alpha = 0.40f)
                                            is ShadeTheme.Nothing -> Color.White.copy(alpha = 0.25f)
                                            else -> MaterialTheme.colorScheme.outlineVariant
                                        },
                                        focusedContainerColor = replyBg,
                                        unfocusedContainerColor = replyBg,
                                    ),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(onSend = { sendReply() }),
                                )
                                Surface(
                                    onClick = { sendReply() },
                                    shape = sendBtnShape,
                                    color = sendBtnColor,
                                    modifier = Modifier.size(42.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Send reply",
                                            tint = sendBtnTint,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemedNotificationProgressBar(
    progress: Int,
    progressMax: Int,
    isIndeterminate: Boolean,
    shadeTheme: ShadeTheme,
) {
    val pct = if (progressMax > 0) ((progress.toFloat() / progressMax) * 100).roundToInt().coerceIn(0, 100) else 0
    val fraction = if (progressMax > 0) (progress.toFloat() / progressMax).coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "notifProgress",
    )

    when (shadeTheme) {
        is ShadeTheme.Cyberpunk -> {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isIndeterminate) "[SYNC_IN_PROGRESS]" else "[PROCESS // $pct%]",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        ),
                        color = Color(0xFF00F0FF),
                    )
                    Text(
                        text = if (isIndeterminate) ">> ACTIVE <<" else "$progress / $progressMax",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.5.sp,
                        ),
                        color = Color(0xFFFF007F),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(ChamferedCornerShape(3.dp))
                        .background(Color(0xFF050B14))
                        .border(BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.35f)), ChamferedCornerShape(3.dp)),
                ) {
                    if (isIndeterminate) {
                        val transition = rememberInfiniteTransition(label = "cyberScan")
                        val offsetRatio by transition.animateFloat(
                            initialValue = 0f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1200, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse,
                            ),
                            label = "cyberScanRatio",
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(0.35f)
                                .offset(x = (offsetRatio * 200).dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, Color(0xFF00F0FF), Color(0xFFFF007F), Color.Transparent)
                                    )
                                ),
                        )
                    } else if (animatedFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedFraction)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF00F0FF), Color(0xFFFF007F))
                                    )
                                ),
                        )
                    }
                }
            }
        }
        is ShadeTheme.Nothing -> {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isIndeterminate) "DOWNLOADING..." else "$pct%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        ),
                        color = Color.White,
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFD71920)),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF1D2026)),
                ) {
                    if (isIndeterminate) {
                        LinearProgressIndicator(
                            color = Color.White,
                            trackColor = Color(0xFF1D2026),
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else if (animatedFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedFraction)
                                .background(Color.White),
                        )
                    }
                }
            }
        }
        is ShadeTheme.OneUI -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(7.dp)
                        .clip(RoundedCornerShape(3.5.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.70f)),
                ) {
                    if (isIndeterminate) {
                        LinearProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = Color.Transparent,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else if (animatedFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedFraction)
                                .clip(RoundedCornerShape(3.5.dp))
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
                if (!isIndeterminate && progressMax > 0) {
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        else -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                ) {
                    if (isIndeterminate) {
                        LinearProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = Color.Transparent,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else if (animatedFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedFraction)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
                if (!isIndeterminate && progressMax > 0) {
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

internal fun relativeTime(postTime: Long): String {
    val delta = System.currentTimeMillis() - postTime
    return when {
        delta < 60_000L    -> "now"
        delta < 3_600_000L -> "${delta / 60_000}m ago"
        delta < 86_400_000L -> com.supershade.util.ClockFormat.time(java.util.Date(postTime))
        else -> com.supershade.util.ClockFormat.dayTime(java.util.Date(postTime))
    }
}


@Composable
private fun OneUiNotificationRow(
    embedded: Boolean = false,
    minimised: Boolean = false,
    largeIcon: androidx.compose.ui.graphics.ImageBitmap?,
    appIcon: androidx.compose.ui.graphics.ImageBitmap?,
    appName: String,
    title: String,
    text: String,
    time: String,
    picture: androidx.compose.ui.graphics.ImageBitmap?,
    expanded: Boolean,
    canExpand: Boolean,
    onToggleExpand: () -> Unit,
    compact: Boolean = false,
    customView: android.widget.RemoteViews? = null,
    isPinned: Boolean = false,
) {
    // Inside an expanded group the header already shows the app, so each message shows just the
    // sender: their photo, or the app icon when the app sends no photo.
    val iconSize = if (minimised) 32.dp else if (embedded) (if (compact) 34.dp else 40.dp) else if (compact) 42.dp else 50.dp
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
        label = "oneUiChevron",
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Icon: contact photo (round) or the app's own icon at full size.
        if (embedded) Box(Modifier.size(iconSize), contentAlignment = Alignment.Center) {
            if (largeIcon != null) {
                Image(
                    bitmap = largeIcon,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(iconSize).clip(CircleShape),
                )
            } else if (appIcon != null) {
                // No sender photo (ChatGPT, Gmail, …): the app's own icon reads better than a letter.
                Image(bitmap = appIcon, contentDescription = null, modifier = Modifier.size(iconSize))
            } else {
                Box(
                    Modifier.size(iconSize).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        title.ifBlank { appName }.substringAfterLast(": ").trim().take(1).uppercase(),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        } else Box(Modifier.size(iconSize), contentAlignment = Alignment.Center) {
            when {
                largeIcon != null && largeIconIsLogo(largeIcon) -> {
                    // A logo on a see-through background (RAA, Excel): fit it inside a soft circle
                    // instead of cropping its edges, and skip the badge, which is the same logo.
                    Box(
                        Modifier.size(iconSize).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            .padding(iconSize * 0.16f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(bitmap = largeIcon, contentDescription = null, contentScale = ContentScale.Fit)
                    }
                }
                largeIcon != null -> {
                    Image(
                        bitmap = largeIcon,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(iconSize).clip(CircleShape),
                    )
                    if (appIcon != null) {
                        Image(
                            bitmap = appIcon,
                            contentDescription = null,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(20.dp)
                                .clip(CircleShape),
                        )
                    }
                }
                appIcon != null -> Image(
                    bitmap = appIcon,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(iconSize),
                )
                else -> Box(
                    Modifier.size(iconSize).clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        appName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
        if (customView != null) {
            // The app draws its own content (no title/text): show its layout as-is.
            Box(Modifier.weight(1f)) {
                androidx.compose.ui.viewinterop.AndroidView(
                    factory = { ctx ->
                        android.widget.FrameLayout(ctx).apply {
                            runCatching { addView(customView.apply(ctx, this)) }
                        }
                    },
                    update = { frame ->
                        frame.removeAllViews()
                        runCatching { frame.addView(customView.apply(frame.context, frame)) }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(max = 160.dp),
                )
            }
        } else if (minimised) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title.ifBlank { appName },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 200.dp),
                )
                if (text.isNotBlank()) {
                    Text(
                        text = "  " + text.lineSequence().first(),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (isPinned) OneUiPinMark()
                Text(
                    text = "  $time",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        } else
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title.ifBlank { appName },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (expanded) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(8.dp))
                if (isPinned) OneUiPinMark()
                Text(
                    text = time,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1,
                )
            }
            if (text.isNotBlank()) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 20.sp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (picture != null) {
            Image(
                bitmap = picture,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)),
            )
        }
        if (canExpand) {
            IconButton(onClick = onToggleExpand, modifier = Modifier.size(28.dp).offset(x = 4.dp)) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse notification details" else "Expand notification details",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = chevronRotation },
                )
            }
        }
    }
}


@Composable
private fun OneUiPinMark() {
    Icon(
        imageVector = Icons.Default.PushPin,
        contentDescription = "Pinned",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(end = 4.dp).size(12.dp),
    )
}

/**
 * True when a notification's large icon is a logo with a see-through background rather than a
 * photo: see-through corners *and* edge middles (a circle-cut photo has solid edge middles).
 * Cached per bitmap; reads eight pixels.
 */
private val logoCache = java.util.WeakHashMap<ImageBitmap, Boolean>()

internal fun largeIconIsLogo(icon: ImageBitmap): Boolean = synchronized(logoCache) {
    logoCache.getOrPut(icon) {
        runCatching {
            val b = icon.asAndroidBitmap()
            if (!b.hasAlpha()) return@runCatching false
            val w = b.width - 1
            val h = b.height - 1
            fun clear(x: Int, y: Int) = android.graphics.Color.alpha(b.getPixel(x, y)) < 128
            val corners = listOf(clear(1, 1), clear(w - 1, 1), clear(1, h - 1), clear(w - 1, h - 1)).count { it }
            // A photo already cut into a circle has clear corners but solid edge middles.
            val edges = listOf(clear(w / 2, 3), clear(w / 2, h - 3), clear(3, h / 2), clear(w - 3, h / 2)).count { it }
            corners >= 2 && edges >= 2
        }.getOrDefault(false)
    }
}
