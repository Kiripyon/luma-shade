package com.supershade.engine

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.supershade.domain.notification.model.ShadeNotification
import com.supershade.domain.tile.TileDefinition
import com.supershade.haptics.LocalSuperHaptics
import com.supershade.overlay.DismissReason
import com.supershade.overlay.ShadeMotionController
import com.supershade.ui.shade.rememberAppIcon
import com.supershade.ui.shade.rememberAppLabel
import com.supershade.viewmodel.ShadeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Prototype A: the minimal shade (same content as the View prototypes) in Compose, built
 * with the same rules — motion and QS expansion are graphics-layer transforms only.
 */
@Composable
fun ProtoComposeShade(viewModel: ShadeViewModel, motion: ShadeMotionController) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val palette = remember(state.backdropOpacity) { ProtoPalette.of(context, state.backdropOpacity) }
    val haptics = LocalSuperHaptics.current
    val scope = rememberCoroutineScope()
    val expansion = remember { Animatable(0f) }
    val density = LocalDensity.current
    val pushPx = with(density) { (3 * 64 + 2 * 10 - 52).dp.toPx() }
    val tiles = state.tiles.take(6)

    LaunchedEffect(state.isOpen) { if (!state.isOpen) expansion.snapTo(0f) }
    // Recomposes only when the grid appears/disappears, not on every expansion frame.
    val gridVisible by remember { androidx.compose.runtime.derivedStateOf { expansion.value > 0f } }

    val nested = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (motion.isDragging && source == NestedScrollSource.UserInput) {
                    motion.dragBy(available.y); return Offset(0f, available.y)
                }
                return Offset.Zero
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f && source == NestedScrollSource.UserInput) {
                    if (!motion.isDragging) motion.beginCloseDrag()
                    motion.dragBy(available.y); return Offset(0f, available.y)
                }
                return Offset.Zero
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (motion.isDragging) { motion.endDrag(available.y); return available }
                return Velocity.Zero
            }
        }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind { drawRect(Color.Black, alpha = 0.32f * motion.progress.coerceIn(0f, 1f)) }
                .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) {
                    if (motion.isSettledOpen) motion.dismiss(DismissReason.SCRIM_TAP)
                },
        )
        Box(
            Modifier
                .fillMaxHeight()
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .onSizeChanged { motion.travelPx = it.height.toFloat() }
                .graphicsLayer {
                    val p = motion.progress
                    val shown = p.coerceIn(0f, 1f)
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    if (motion.profile.reducedMotion) {
                        translationY = -(1f - shown) * size.height * 0.06f; alpha = shown
                    } else {
                        translationY = -(1f - shown) * size.height
                        alpha = (shown / 0.08f).coerceIn(0f, 1f)
                        scaleY = 1f + (p - 1f).coerceAtLeast(0f) * 1.2f
                    }
                }
                .background(Color(palette.panel))
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { motion.dragBy(it) },
                    onDragStarted = { motion.beginCloseDrag() },
                    onDragStopped = { motion.endDrag(it) },
                ),
        ) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(top = 8.dp)) {
                // Header + QS area: vertical drags here expand/collapse Quick Settings.
                Box(
                    Modifier.fillMaxWidth().pointerInput(Unit) {
                        var half = false
                        detectDragGestures(
                            onDragStart = { half = expansion.value >= 0.5f; scope.launch { expansion.stop() } },
                            onDragEnd = {
                                val target = if (expansion.value >= 0.5f) 1f else 0f
                                scope.launch { expansion.animateTo(target, spring(1f, 500f)) }
                            },
                            onDragCancel = { scope.launch { expansion.animateTo(if (expansion.value >= 0.5f) 1f else 0f, spring(1f, 500f)) } },
                        ) { change, drag ->
                            change.consume()
                            scope.launch { expansion.snapTo((expansion.value + drag.y / pushPx).coerceIn(0f, 1f)) }
                            val h = expansion.value >= 0.5f
                            if (h != half) { half = h; haptics?.sheetDetent() }
                        }
                    },
                ) {
                    Column {
                        Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.Bottom) {
                            ClockText(palette)
                        }
                        Spacer(Modifier.height(14.dp))
                        Box {
                            // Collapsed row
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 14.dp)
                                    .graphicsLayer { alpha = 1f - expansion.value },
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                tiles.forEach { t -> CircleTile(t, palette) { toggle(t, viewModel, haptics) } }
                            }
                            // Expanded grid
                            if (gridVisible) {
                                Column(
                                    Modifier.fillMaxWidth().padding(horizontal = 14.dp).graphicsLayer {
                                        alpha = expansion.value
                                        translationY = -16.dp.toPx() * (1f - expansion.value)
                                    },
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    tiles.chunked(2).forEach { row ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            row.forEach { t -> WideTile(t, palette, Modifier.weight(1f)) { toggle(t, viewModel, haptics) } }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Box(Modifier.graphicsLayer { translationY = pushPx * expansion.value }.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Brightness(state.brightness, palette) { viewModel.setBrightness(it) }
                }
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth()
                        .graphicsLayer { translationY = pushPx * expansion.value }
                        .nestedScroll(nested),
                ) {
                    items(state.visibleNotifications.take(60), key = { it.key }) { n ->
                        Card(n, palette) { viewModel.launchNotification(n); motion.dismiss(DismissReason.LAUNCH) }
                    }
                }
                Box(
                    Modifier.fillMaxWidth().height(36.dp).clickable { haptics?.sheetDetent(); motion.dismiss(DismissReason.SWIPE) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.width(44.dp).height(5.dp).clip(CircleShape).background(Color(palette.textSecondary)))
                }
            }
        }
    }
}

private fun toggle(t: TileDefinition, vm: ShadeViewModel, haptics: com.supershade.haptics.SuperHaptics?) {
    if (t.isActive) haptics?.tileToggleOff() else haptics?.tileToggleOn()
    vm.toggleTile(t)
}

@Composable
private fun ClockText(p: ProtoPalette) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(60_000 - now % 60_000); now = System.currentTimeMillis() } }
    val time = remember(now) { SimpleDateFormat("H:mm", Locale.getDefault()).format(Date(now)) }
    val date = remember(now) { SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(now)) }
    Text(time, color = Color(p.text), fontSize = 38.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.width(10.dp))
    Text(date, color = Color(p.textSecondary), fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
private fun CircleTile(t: TileDefinition, p: ProtoPalette, onClick: () -> Unit) {
    Box(
        Modifier.size(52.dp).clip(CircleShape)
            .background(Color(if (t.isActive) p.primary else p.tileOff))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(iconForTile(t.id), t.label, tint = Color(if (t.isActive) p.onPrimary else p.text), modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun WideTile(t: TileDefinition, p: ProtoPalette, modifier: Modifier, onClick: () -> Unit) {
    val on = t.isActive
    Row(
        modifier.height(64.dp).clip(RoundedCornerShape(22.dp))
            .background(Color(if (on) p.primary else p.card))
            .clickable(onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(Color(if (on) p.onPrimary and 0x33FFFFFF else p.tileOff)), contentAlignment = Alignment.Center) {
            Icon(iconForTile(t.id), null, tint = Color(if (on) p.onPrimary else p.text), modifier = Modifier.size(20.dp))
        }
        Column(Modifier.padding(start = 10.dp)) {
            Text(t.label, color = Color(if (on) p.onPrimary else p.text), fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(t.subtitle ?: if (on) "On" else "Off", color = Color(if (on) p.onPrimary else p.textSecondary), fontSize = 12.sp, maxLines = 1)
        }
    }
}

@Composable
private fun Brightness(level: Int, p: ProtoPalette, onChange: (Int) -> Unit) {
    var local by remember { mutableStateOf(level) }
    LaunchedEffect(level) { local = level }
    val haptics = LocalSuperHaptics.current
    Box(
        Modifier.fillMaxWidth().height(46.dp)
            .pointerInput(Unit) {
                var lastStep = -1
                detectDragGestures(onDragEnd = { lastStep = -1 }) { change, _ ->
                    change.consume()
                    val f = ((change.position.x - size.height / 2f) / (size.width - size.height).coerceAtLeast(1)).coerceIn(0f, 1f)
                    val v = (1 + f * 254).toInt()
                    if (v != local) {
                        local = v; onChange(v)
                        val step = v / 13
                        if (step != lastStep) { if (lastStep >= 0) haptics?.sliderTick(isBoundary = v <= 1 || v >= 255); lastStep = step }
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = CornerRadius(size.height / 2, size.height / 2)
            drawRoundRect(Color(p.tileOff), cornerRadius = r)
            val fw = (size.height + (size.width - size.height) * (local / 255f)).coerceIn(size.height, size.width)
            drawRoundRect(Color(p.primary), size = Size(fw, size.height), cornerRadius = r)
        }
        Icon(Icons.Filled.BrightnessMedium, null, tint = Color(p.onPrimary), modifier = Modifier.padding(start = 11.dp).size(24.dp).align(Alignment.CenterStart))
    }
}

@Composable
private fun Card(n: ShadeNotification, p: ProtoPalette, onClick: () -> Unit) {
    val label = rememberAppLabel(n.packageName)
    val icon = rememberAppIcon(n.packageName)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(24.dp)).background(Color(p.card))
            .clickable(onClick = onClick).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) Image(icon, null, Modifier.size(20.dp)) else Spacer(Modifier.size(20.dp))
            Text(label, color = Color(p.textSecondary), fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp).weight(1f))
            Text(relative(n.postTime), color = Color(p.textSecondary), fontSize = 12.sp)
        }
        Text(n.title, color = Color(p.text), fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        if (n.text.isNotBlank()) Text(n.text, color = Color(p.textSecondary), fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

private fun relative(t: Long): String {
    val m = (System.currentTimeMillis() - t) / 60000
    return when { m < 1 -> "now"; m < 60 -> "${m}m"; m < 1440 -> "${m / 60}h"; else -> "${m / 1440}d" }
}
