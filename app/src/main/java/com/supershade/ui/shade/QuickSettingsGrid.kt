package com.supershade.ui.shade

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.BorderStroke
import com.supershade.ui.theme.BackdropTheme
import com.supershade.ui.theme.LocalBackdropTheme
import com.supershade.ui.theme.LocalShadeShapeScheme
import com.supershade.ui.theme.getCardBorder
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.supershade.haptics.LocalSuperHaptics
import com.supershade.haptics.SuperHaptics
import com.supershade.domain.tile.TileDefinition
import com.supershade.settings.TileGridColumns
import com.supershade.settings.TileShape
import com.supershade.ui.theme.toComposeShape
import com.supershade.settings.TileSize
import com.supershade.ui.theme.ShadeTheme
import com.supershade.ui.theme.ChamferedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import com.supershade.settings.DeviceControlMode
import com.supershade.domain.tile.CANONICAL_TILES
import com.supershade.domain.tile.KNOWN_TILES
import com.supershade.domain.tile.canonicalTileId
import com.supershade.domain.tile.humanizeTileLabel
import kotlin.math.roundToInt

/**
 * Quick settings grid supporting compact mode (1 row, dynamic columns)
 * and expanded mode enclosed in a modern One UI 8 island container.
 * In expanded mode, optional prominent dual connectivity pills (Wi-Fi & Bluetooth)
 * sit at the top of the island matching Samsung One UI 8.
 * In edit mode: freehand drag-and-drop reorder (like home screen), no arrows.
 * Edit mode only entered via the Edit pencil button — NOT by long press.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickSettingsGrid(
    tiles: List<TileDefinition>,
    theme: ShadeTheme,
    isShizukuConnected: Boolean,
    isExpanded: Boolean = false,
    tileShape: TileShape = TileShape.SQUIRCLE,
    tileSize: TileSize = TileSize.STANDARD,
    tileColumns: TileGridColumns = TileGridColumns.STANDARD,
    showWideCards: Boolean = true,
    isEditing: Boolean = false,
    onToggleEdit: () -> Unit = {},
    onMoveTile: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> },
    onRemoveTile: (String) -> Unit = {},
    onAddTile: (String) -> Unit = {},
    onResetTiles: () -> Unit = {},
    onTileClick: (TileDefinition) -> Unit,
    onTileLongClick: ((TileDefinition) -> Unit)? = null,
    deviceControlMode: DeviceControlMode = DeviceControlMode.SHOW_WHEN_EXPANDED,
    onRestoreDeviceControl: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptics = LocalSuperHaptics.current ?: remember(context) { SuperHaptics(context) }
    if (theme is ShadeTheme.OneUI && !isEditing) {
        PhotoOneUiGrid(tiles, isExpanded, showWideCards, tileColumns, tileShape, onTileClick, onTileLongClick)
        return
    }
    // The tile editor stays at four across for One UI's six, so names stay readable.
    val colCount = if (theme is ShadeTheme.OneUI && tileColumns == com.supershade.settings.TileGridColumns.SIX) 4 else tileColumns.count
    val showOneUiIslandCards = !isEditing && isExpanded && showWideCards
    val wifiTile = if (showOneUiIslandCards) tiles.firstOrNull { it.id == "wifi" || it.id == "internet" } else null
    val btTile   = if (showOneUiIslandCards) tiles.firstOrNull { it.id == "bt"   || it.id == "bluetooth" } else null
    val airplaneFound = if (showOneUiIslandCards) tiles.firstOrNull { it.id == "airplane" } else null
    val hotspotFound = if (showOneUiIslandCards) tiles.firstOrNull { it.id == "hotspot" || it.id.contains("tether") } else null
    // Airplane and Hotspot get their own row only as a pair; one alone stays in the grid.
    val airplaneTile = airplaneFound.takeIf { hotspotFound != null }
    val hotspotTile = hotspotFound.takeIf { airplaneFound != null }
    val hasCluster = wifiTile != null && btTile != null

    // One UI shows Wi-Fi and Bluetooth as their own cards, so they're not offered in the
    // tile editor (can't be removed or moved there). Only hidden while both are present.
    val pinnedIds: Set<String> = if (theme is ShadeTheme.OneUI && showWideCards) {
        val ids = tiles.map { it.id }
        val w = ids.firstOrNull { it == "wifi" || it == "internet" }
        val b = ids.firstOrNull { it == "bt" || it == "bluetooth" }
        if (w != null && b != null) setOf(w, b) else emptySet()
    } else emptySet()

    val displayedTiles = when {
        isEditing  -> tiles.filter { it.id !in pinnedIds }
        hasCluster -> {
            val clusterIds = setOfNotNull(wifiTile?.id, btTile?.id, airplaneTile?.id, hotspotTile?.id)
            tiles.filter { it.id !in clusterIds }.take(colCount * 2)
        }
        isExpanded -> tiles.take(colCount * 3)
        else       -> tiles.take(colCount)
    }

    Surface(
        shape = LocalShadeShapeScheme.current.container,
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f),
        border = getCardBorder(alpha = 0.30f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    // Expand/collapse: no overshoot (matches the shade's own springs).
                    animationSpec = spring<IntSize>(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = 500f,
                    )
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // ── Edit mode header ───────────────────────────────────────────────
            if (isEditing) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Edit buttons",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Drag to reorder",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TextButton(
                            onClick = {
                                haptics.tileToggleOff()
                                onResetTiles()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.size(4.dp))
                            Text("Reset", style = MaterialTheme.typography.labelMedium)
                        }
                        Surface(
                            onClick = {
                                haptics.tileToggleOn()
                                onToggleEdit()
                            },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Done",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Done",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                }
            }

            // ── Connectivity Cluster (Wi-Fi, BT, Hotspot, Airplane) ───────────
            if (!isEditing && wifiTile != null && btTile != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Row 1: Wi-Fi & Bluetooth
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ConnectivityWideCard(
                            tile = wifiTile,
                            theme = theme,
                            tileShape = tileShape,
                            onClick = { onTileClick(wifiTile) },
                            onLongClick = onTileLongClick?.let { cb -> { cb(wifiTile) } },
                            modifier = Modifier.weight(1f),
                        )
                        ConnectivityWideCard(
                            tile = btTile,
                            theme = theme,
                            tileShape = tileShape,
                            onClick = { onTileClick(btTile) },
                            onLongClick = onTileLongClick?.let { cb -> { cb(btTile) } },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Row 2: Hotspot & Airplane (2x2 cluster)
                    if (airplaneTile != null && hotspotTile != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ConnectivityWideCard(
                                tile = airplaneTile,
                                theme = theme,
                                tileShape = tileShape,
                                onClick = { onTileClick(airplaneTile) },
                                onLongClick = onTileLongClick?.let { cb -> { cb(airplaneTile) } },
                                modifier = Modifier.weight(1f),
                            )
                            ConnectivityWideCard(
                                tile = hotspotTile,
                                theme = theme,
                                tileShape = tileShape,
                                onClick = { onTileClick(hotspotTile) },
                                onLongClick = onTileLongClick?.let { cb -> { cb(hotspotTile) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else if (airplaneTile != null || hotspotTile != null) {
                        val secondary = airplaneTile ?: hotspotTile!!
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ConnectivityWideCard(
                                tile = secondary,
                                theme = theme,
                                tileShape = tileShape,
                                onClick = { onTileClick(secondary) },
                                onLongClick = onTileLongClick?.let { cb -> { cb(secondary) } },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            // ── Tile grid — normal or drag-to-reorder ─────────────────────────
            if (isEditing) {
                DraggableTileGrid(
                    tiles = displayedTiles,
                    theme = theme,
                    tileShape = tileShape,
                    tileSize = tileSize,
                    colCount = colCount,
                    haptics = haptics,
                    onMoveTile = { from, to ->
                        // Editor indices skip the pinned tiles; translate back to the full list.
                        val f = displayedTiles.getOrNull(from)?.let { tiles.indexOf(it) } ?: -1
                        val t = displayedTiles.getOrNull(to)?.let { tiles.indexOf(it) } ?: -1
                        if (f >= 0 && t >= 0) onMoveTile(f, t)
                    },
                    onRemoveTile = onRemoveTile,
                )
            } else {
                displayedTiles.chunked(colCount).forEach { rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (colCount >= 5) 6.dp else 8.dp),
                    ) {
                        rowTiles.forEach { tile ->
                            Box(modifier = Modifier.weight(1f)) {
                                TileCard(
                                    tile = tile,
                                    theme = theme,
                                    isShizukuConnected = isShizukuConnected,
                                    tileShape = tileShape,
                                    tileSize = tileSize,
                                    columns = colCount,
                                    onClick = { onTileClick(tile) },
                                    onLongClick = onTileLongClick?.let { cb -> { cb(tile) } },
                                    isEditing = false,
                                )
                            }
                        }
                        repeat(colCount - rowTiles.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // ── Available Buttons drawer ───────────────────────────────────────
            if (isEditing) {
                val availableTileIds = remember(tiles, pinnedIds) {
                    val activeCanonical = tiles.map { canonicalTileId(it.id) }.toSet()
                    val pinnedCanonical = pinnedIds.map { canonicalTileId(it) }.toSet()
                    val isSamsung = android.os.Build.MANUFACTURER.equals("samsung", ignoreCase = true)
                    val samsungOnly = setOf("smart_view", "dolby", "secure_folder", "protect_battery", "kids_mode", "dex", "music_share", "powershare")
                    CANONICAL_TILES.filter {
                        val c = canonicalTileId(it)
                        c !in activeCanonical && c !in pinnedCanonical && (isSamsung || c !in samsungOnly)
                    }
                }
                // Tiles from other installed apps (pressed via Shizuku like Android's own QS).
                val ctx = androidx.compose.ui.platform.LocalContext.current
                val appTiles = remember(tiles) {
                    val active = tiles.map { it.id }.toSet()
                    com.supershade.domain.tile.AppTiles.installed(ctx).filter { it.id !in active }
                }
                if (appTiles.isNotEmpty()) {
                    Text(
                        text = "App tiles",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        appTiles.forEach { t ->
                            Surface(
                                onClick = { haptics.tileToggleOn(); onAddTile(t.id) },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = getCardBorder(alpha = 0.35f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Default.Add, "Add ${t.label}", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (t.label.equals(t.appLabel, true)) t.label else "${t.label} · ${t.appLabel}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
                if (availableTileIds.isNotEmpty()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                    )
                    Text(
                        text = "Available buttons (tap + to add)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (deviceControlMode == DeviceControlMode.DONT_SHOW) {
                            Surface(
                                onClick = {
                                    haptics.tileToggleOn()
                                    onRestoreDeviceControl()
                                },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = getCardBorder(alpha = 0.35f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add Device control & Media",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.Devices,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Device control & Media",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                        availableTileIds.forEach { tileId ->
                            val label = com.supershade.domain.tile.humanizeTileLabel(tileId)
                            Surface(
                                onClick = {
                                    haptics.tileToggleOn()
                                    onAddTile(tileId)
                                },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = getCardBorder(alpha = 0.35f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add $label",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Icon(
                                        imageVector = tileIcon(tileId, false, null),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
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

/**
 * Freehand drag-to-reorder grid for tile editing.
 * Works like home screen app reordering:
 * - Press and hold a tile → it lifts and follows your finger
 * - Drag over another tile slot → that tile shifts to make room (preview swap)
 * - Release → swap commits via [onMoveTile]
 *
 * No arrow buttons. No sliders.
 */
@Composable
private fun DraggableTileGrid(
    tiles: List<TileDefinition>,
    theme: ShadeTheme,
    tileShape: TileShape,
    tileSize: TileSize,
    colCount: Int,
    haptics: SuperHaptics,
    onMoveTile: (Int, Int) -> Unit,
    onRemoveTile: (String) -> Unit,
) {
    // Track each tile's position in the grid so we can hit-test during drag
    val tileRects = remember { mutableMapOf<Int, androidx.compose.ui.geometry.Rect>() }
    val density = LocalDensity.current.density
    var gridCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    // Drag state
    var dragIndex   by remember { mutableIntStateOf(-1) }
    var targetIndex by remember { mutableIntStateOf(-1) }
    // Finger offset relative to the grid Box origin
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    val hapticFeedback = LocalHapticFeedback.current
    val lastTargetRef  = remember { mutableIntStateOf(-1) }

    // Build a reordered preview list while dragging
    val previewTiles: List<TileDefinition> = remember(tiles, dragIndex, targetIndex) {
        if (dragIndex < 0 || targetIndex < 0 || dragIndex == targetIndex) {
            tiles
        } else {
            val mutable = tiles.toMutableList()
            val moved = mutable.removeAt(dragIndex)
            mutable.add(targetIndex, moved)
            mutable
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                gridCoordinates = coords
            }
            .pointerInput(tiles.size, colCount) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPos = down.position

                    // Find which tile was pressed
                    val pressedIndex = tileRects.entries.firstOrNull { (_, rect) ->
                        rect.contains(downPos)
                    }?.key ?: return@awaitEachGesture

                    // Wait briefly for long-press threshold (like home screen)
                    var isLongPress = false
                    var elapsedMs   = 0L
                    val longPressMs = viewConfiguration.longPressTimeoutMillis

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val moved = (change.position - downPos).getDistance()

                        elapsedMs += 16L // approximate frame time

                        if (!change.pressed) {
                            // Released before long-press — not a drag
                            break
                        }

                        if (!isLongPress && elapsedMs >= longPressMs) {
                            // Long press threshold reached — start drag with tactile arc
                            isLongPress = true
                            dragIndex   = pressedIndex
                            targetIndex = pressedIndex
                            dragX = change.position.x
                            dragY = change.position.y
                            haptics.gestureStart()
                            haptics.tileGrab()
                            change.consume()
                        }

                        if (isLongPress) {
                            change.consume()
                            dragX = change.position.x
                            dragY = change.position.y

                            // Hit-test to find which slot the finger is over
                            val hovered = tileRects.entries.minByOrNull { (_, rect) ->
                                val cx = rect.center.x
                                val cy = rect.center.y
                                val dx = cx - change.position.x
                                val dy = cy - change.position.y
                                dx * dx + dy * dy
                            }?.key ?: -1

                            if (hovered >= 0 && hovered != targetIndex) {
                                targetIndex = hovered
                                if (lastTargetRef.intValue != hovered) {
                                    lastTargetRef.intValue = hovered
                                    haptics.segmentTick()
                                }
                            }
                        }
                    }

                    // Commit the swap with decisive landing thud and tactile arc resolution
                    if (isLongPress) {
                        haptics.tileDrop()
                        haptics.gestureEnd()
                        if (dragIndex >= 0 && targetIndex >= 0 && dragIndex != targetIndex) {
                            onMoveTile(dragIndex, targetIndex)
                        }
                    }
                    dragIndex   = -1
                    targetIndex = -1
                }
            },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            previewTiles.chunked(colCount).forEachIndexed { rowIdx, rowTiles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (colCount >= 5) 6.dp else 8.dp),
                ) {
                    rowTiles.forEachIndexed { colIdx, tile ->
                        val globalIndex = rowIdx * colCount + colIdx
                        // Actual index in the original tiles list (for remove)
                        val originalIndex = tiles.indexOf(tile)
                        val isDragging = dragIndex >= 0 && tiles.getOrNull(dragIndex) == tile

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .onGloballyPositioned { coords ->
                                    val grid = gridCoordinates
                                    val pos = if (grid != null && grid.isAttached && coords.isAttached) {
                                        grid.localPositionOf(coords, Offset.Zero)
                                    } else {
                                        coords.positionInParent()
                                    }
                                    val size = coords.size
                                    tileRects[globalIndex] = androidx.compose.ui.geometry.Rect(
                                        offset = pos,
                                        size   = androidx.compose.ui.geometry.Size(
                                            size.width.toFloat(),
                                            size.height.toFloat(),
                                        ),
                                    )
                                }
                                // Fade non-dragged tiles slightly when drag is active
                                .graphicsLayer {
                                    alpha = if (dragIndex >= 0 && isDragging) 0.35f else 1f
                                },
                        ) {
                            TileCard(
                                tile = tile,
                                theme = theme,
                                isShizukuConnected = false,
                                tileShape = tileShape,
                                tileSize = tileSize,
                                columns = colCount,
                                onClick = {},
                                onLongClick = null,
                                isEditing = true,
                                isDragging = isDragging,
                                onRemove = if (originalIndex >= 0) {
                                    { onRemoveTile(tile.id) }
                                } else null,
                            )
                        }
                    }
                    repeat(colCount - rowTiles.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // ── Floating ghost tile that follows the finger ───────────────────────
        if (dragIndex >= 0 && dragIndex < previewTiles.size) {
            val ghostTile   = tiles.getOrNull(dragIndex)
            val ghostRect   = tileRects[dragIndex]
            if (ghostTile != null && ghostRect != null) {
                val ghostW = ghostRect.width
                val ghostH = ghostRect.height
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (dragX - ghostW / 2).roundToInt(),
                                y = (dragY - ghostH / 2).roundToInt(),
                            )
                        }
                        .size(
                            width  = (ghostW / density).dp,
                            height = (ghostH / density).dp,
                        )
                        .graphicsLayer {
                            scaleX = 1.12f
                            scaleY = 1.12f
                            shadowElevation = 32f
                            alpha = 0.95f
                        },
                ) {
                    TileCard(
                        tile = ghostTile,
                        theme = theme,
                        isShizukuConnected = false,
                        tileShape = tileShape,
                        tileSize = tileSize,
                        columns = colCount,
                        onClick = {},
                        onLongClick = null,
                        isEditing = false,
                        isDragging = true,
                        onRemove = null,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectivityWideCard(
    tile: TileDefinition,
    theme: ShadeTheme,
    tileShape: TileShape = TileShape.SQUIRCLE,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val haptics = LocalSuperHaptics.current ?: remember(context) { SuperHaptics(context) }

    // Icon button interaction
    val iconInteractionSource = remember { MutableInteractionSource() }
    val isIconPressed by iconInteractionSource.collectIsPressedAsState()
    val iconScale by animateFloatAsState(
        targetValue = if (isIconPressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "iconScale",
    )

    // Body interaction
    val bodyInteractionSource = remember { MutableInteractionSource() }
    val isBodyPressed by bodyInteractionSource.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isBodyPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "cardScale",
    )

    val containerColor by animateColorAsState(
        targetValue = when {
            theme is ShadeTheme.OneUI -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.60f)
            tile.isActive -> when (theme) {
                is ShadeTheme.Nothing -> Color.White
                is ShadeTheme.Cyberpunk -> Color(0xFF00F0FF).copy(alpha = 0.22f)
                else -> MaterialTheme.colorScheme.primary
            }
            else -> when (theme) {
                is ShadeTheme.Cyberpunk -> Color(0xFF080D1A)
                is ShadeTheme.Nothing -> Color(0xFF14171C)
                else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
            }
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "connContainer",
    )

    val contentColor by animateColorAsState(
        targetValue = when {
            theme is ShadeTheme.OneUI -> MaterialTheme.colorScheme.onSurface
            tile.isActive -> when (theme) {
                is ShadeTheme.Nothing -> Color.Black
                is ShadeTheme.Cyberpunk -> Color(0xFF00F0FF)
                else -> MaterialTheme.colorScheme.onPrimary
            }
            else -> when (theme) {
                is ShadeTheme.Cyberpunk -> Color(0xFF00F0FF).copy(alpha = 0.90f)
                else -> MaterialTheme.colorScheme.onSurface
            }
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "connContent",
    )

    val borderStroke = when {
        theme is ShadeTheme.OneUI -> if (com.supershade.ui.theme.LocalCardBorderWidth.current == com.supershade.settings.CardBorderWidth.NONE) null
            else BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f))
        theme is ShadeTheme.Cyberpunk -> BorderStroke(
            1.2.dp,
            if (tile.isActive) Color(0xFF00F0FF) else Color(0xFF00F0FF).copy(alpha = 0.35f),
        )
        theme is ShadeTheme.Nothing -> if (tile.isActive) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
        theme is ShadeTheme.Pixel -> null
        tile.isActive -> null
        else -> getCardBorder(alpha = 0.35f)
    }
    val dynamicCornerRadius by animateDpAsState(
        targetValue = when {
            isBodyPressed || isIconPressed -> 18.dp
            tile.isActive -> 26.dp
            else -> 22.dp
        },
        animationSpec = com.supershade.ui.theme.M3ExpressiveMotion.spatialDefault(),
        label = "connCornerRadius",
    )
    val wideCardShape = when (theme) {
        is ShadeTheme.OneUI -> RoundedCornerShape(50)
        is ShadeTheme.Cyberpunk -> ChamferedCornerShape(8.dp)
        is ShadeTheme.Nothing -> RoundedCornerShape(16.dp)
        is ShadeTheme.Pixel -> RoundedCornerShape(26.dp)
        else -> RoundedCornerShape(dynamicCornerRadius)
    }

    val iconRotation by animateFloatAsState(
        targetValue = when {
            tile.id.contains("airplane") -> if (tile.isActive) 45f else 0f
            tile.id.contains("rotate") -> if (tile.isActive) 90f else 0f
            tile.id.contains("sync") -> if (tile.isActive) 180f else 0f
            isIconPressed -> -5f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 800f),
        label = "connIconRotation",
    )
    val stateDesc = tile.subtitle ?: if (tile.isActive) "Connected" else "Off"

    Surface(
        shape = wideCardShape,
        color = containerColor,
        border = borderStroke,
        modifier = modifier
            .height(66.dp)
            .graphicsLayer { scaleX = cardScale; scaleY = cardScale },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (tile.isActive && LocalBackdropTheme.current == BackdropTheme.LIQUID_GLASS) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.22f),
                                    Color.White.copy(alpha = 0.05f),
                                    Color.Transparent,
                                ),
                                start = Offset.Zero,
                                end = Offset(300f, 200f),
                            )
                        )
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Decoupled Left Icon Badge: toggles state with signature haptics
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                        .clip(if (theme is ShadeTheme.OneUI) oneUiOutline(tileShape) else CircleShape)
                        .background(
                            if (theme is ShadeTheme.OneUI && tile.isActive)
                                MaterialTheme.colorScheme.primary
                            else if (theme is ShadeTheme.OneUI)
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.23f)
                            else if (tile.isActive)
                                Color.White.copy(alpha = 0.22f)
                            else
                                MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                        .combinedClickable(
                            interactionSource = iconInteractionSource,
                            indication = LocalIndication.current,
                            onClick = {
                                if (!tile.isActive) haptics.tileToggleOn() else haptics.tileToggleOff()
                                onClick()
                            },
                            onLongClick = {
                                haptics.sheetDetent()
                                // Wi-Fi and Bluetooth open Luma's own picker.
                                val picker = tile.id.contains("wifi") || tile.id == "bt"
                                if (picker && onLongClick != null) onLongClick()
                                else tile.settingsAction?.let { action ->
                                    try {
                                        context.startActivity(
                                            Intent(action).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                                        )
                                    } catch (_: Exception) {}
                                } ?: onLongClick?.invoke()
                            },
                            role = Role.Switch,
                        )
                        .semantics {
                            role = Role.Switch
                            contentDescription = "Toggle ${tile.label}"
                            stateDescription = stateDesc
                        },
                ) {
                    Icon(
                        imageVector = tileIcon(tile.id, tile.isActive, null),
                        contentDescription = null,
                        tint = if (theme is ShadeTheme.OneUI && tile.isActive) MaterialTheme.colorScheme.onPrimary else contentColor,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { rotationZ = iconRotation },
                    )
                }

                // Decoupled Body & Chevron: opens details / quick settings
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            interactionSource = bodyInteractionSource,
                            indication = LocalIndication.current,
                            onClick = {
                                haptics.lightTap()
                                if (onLongClick != null) {
                                    onLongClick()
                                } else if (tile.settingsAction != null) {
                                    try {
                                        context.startActivity(
                                            Intent(tile.settingsAction).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                                        )
                                    } catch (_: Exception) {
                                        onClick()
                                    }
                                } else {
                                    onClick()
                                }
                            },
                            onLongClick = {
                                haptics.sheetDetent()
                                val picker = tile.id.contains("wifi") || tile.id == "bt"
                                if (tile.settingsAction != null && !(picker && onLongClick != null)) {
                                    try {
                                        context.startActivity(
                                            Intent(tile.settingsAction).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                                        )
                                    } catch (_: Exception) {
                                        onLongClick?.invoke()
                                    }
                                } else {
                                    onLongClick?.invoke()
                                }
                            },
                            role = Role.Button,
                        )
                        .semantics {
                            role = Role.Button
                            contentDescription = "${tile.label} details: $stateDesc"
                        }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        val displayLabel = tile.label.ifBlank { com.supershade.domain.tile.humanizeTileLabel(tile.id) }
                        val formattedConnLabel = when (theme) {
                            is ShadeTheme.Cyberpunk -> "// ${displayLabel.uppercase()}"
                            is ShadeTheme.Nothing -> displayLabel.uppercase()
                            else -> displayLabel
                        }
                        val formattedConnSub = when {
                            theme is ShadeTheme.Cyberpunk -> if (tile.isActive) "SYS // CONNECTED" else "SYS // STANDBY"
                            theme is ShadeTheme.Nothing -> (tile.subtitle ?: if (tile.isActive) "CONNECTED" else "OFF").uppercase()
                            else -> tile.subtitle ?: if (tile.isActive) "Connected" else "Off"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            // Shrink a long name before cutting it off.
                            var fit by remember(formattedConnLabel) { mutableFloatStateOf(1f) }
                            Text(
                                text = formattedConnLabel,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (theme is ShadeTheme.Nothing) FontWeight.Bold else FontWeight.SemiBold,
                                    fontSize = 14.sp * fit,
                                    fontFamily = if (theme is ShadeTheme.Cyberpunk) androidx.compose.ui.text.font.FontFamily.Monospace else null,
                                    letterSpacing = if (theme is ShadeTheme.Nothing) 0.8.sp else 0.sp,
                                ),
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                onTextLayout = { r -> if (r.isLineEllipsized(0) && fit > 0.65f) fit -= 0.07f },
                            )
                            if (theme is ShadeTheme.Nothing && tile.isActive) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFD71920)),
                                )
                            }
                        }
                        Text(
                            text = formattedConnSub,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                                fontFamily = if (theme is ShadeTheme.Cyberpunk) androidx.compose.ui.text.font.FontFamily.Monospace else null,
                                letterSpacing = if (theme is ShadeTheme.Nothing) 0.6.sp else 0.sp,
                            ),
                            color = contentColor.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    val chevronNudge by animateDpAsState(
                        targetValue = if (isBodyPressed) 4.dp else 0.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "connChevronNudge",
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = contentColor.copy(alpha = 0.55f),
                        modifier = Modifier
                            .size(18.dp)
                            .offset(x = chevronNudge),
                    )
                }
            }
        }
    }
}


@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PhotoOneUiGrid(
    tiles: List<TileDefinition>, expanded: Boolean, wide: Boolean,
    tileColumns: TileGridColumns, shape: TileShape,
    onClick: (TileDefinition) -> Unit, onLongClick: ((TileDefinition) -> Unit)?,
) {
    val wifi = tiles.firstOrNull { it.id == "wifi" || it.id == "internet" }
    val bt = tiles.firstOrNull { it.id == "bt" || it.id == "bluetooth" }
    val cluster = expanded && wide && wifi != null && bt != null
    val remaining = if (cluster) tiles.filter { it.id != wifi?.id && it.id != bt?.id } else tiles
    val six = tileColumns == TileGridColumns.SIX
    val columns = if (six && expanded) 4 else tileColumns.count
    // All tiles, in pages you can swipe through sideways: one row collapsed, two expanded,
    // with the column count chosen in Settings. Order follows the tile editor (pencil).
    val perPage = if (expanded) columns * 2 else columns
    val pages = remaining.chunked(perPage).ifEmpty { listOf(emptyList()) }
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { pages.size })
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (cluster && wifi != null && bt != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(wifi, bt).forEach { tile ->
                    ConnectivityWideCard(tile, ShadeTheme.OneUI, tileShape = shape, onClick = { onClick(tile) },
                        onLongClick = onLongClick?.let { cb -> { cb(tile) } }, modifier = Modifier.weight(1f))
                }
            }
        }
        // Expanded Quick Settings: drag the tile panel (or its handle) down to open every
        // tile with its name, as on One UI; drag up — or tap the handle — to fold it back.
        var fullGrid by remember(expanded) { mutableStateOf(false) }
        val showAll = expanded && fullGrid
        val handleSlop = with(androidx.compose.ui.platform.LocalDensity.current) { 36.dp.toPx() }
        Surface(shape = RoundedCornerShape(28.dp),
            color = if (expanded) scheme.surfaceContainer.copy(alpha = 0.58f) else Color.Transparent,
            border = if (expanded && com.supershade.ui.theme.LocalCardBorderWidth.current != com.supershade.settings.CardBorderWidth.NONE)
                BorderStroke(1.dp, scheme.onSurface.copy(alpha = 0.20f)) else null,
            modifier = Modifier
                .animateContentSize(spring(dampingRatio = 0.9f, stiffness = 500f))
                .then(if (!expanded) Modifier else Modifier.pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var dy = 0f
                        var dx = 0f
                        var claimed = false
                        while (true) {
                            val ev = awaitPointerEvent()
                            val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!c.pressed) {
                                if (claimed) {
                                    if (dy > handleSlop && !fullGrid) fullGrid = true
                                    else if (dy < -handleSlop && fullGrid) fullGrid = false
                                }
                                break
                            }
                            if (c.isConsumed && !claimed) break
                            val d = c.position - c.previousPosition
                            dx += d.x; dy += d.y
                            if (!claimed && kotlin.math.abs(dy) > viewConfiguration.touchSlop &&
                                kotlin.math.abs(dy) > kotlin.math.abs(dx)) {
                                // Only take the drag when it changes the grid: down to open it
                                // out, up to fold it. Otherwise the panel keeps its own gestures.
                                claimed = (dy > 0 && !fullGrid) || (dy < 0 && fullGrid)
                                if (!claimed) break
                            }
                            if (claimed) c.consume()
                        }
                    }
                })) {
            Column(Modifier.fillMaxWidth().padding(top = if (expanded) 14.dp else 2.dp, bottom = if (expanded) 6.dp else 2.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (showAll) {
                    // Every tile, in rows, with its name underneath.
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        remaining.chunked(columns).forEach { row ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                row.forEach { tile ->
                                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                        OneUiTileCircle(tile, 48.dp, shape, onClick, onLongClick)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            tile.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp, lineHeight = 15.sp),
                                            color = scheme.onSurface,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                            maxLines = 2,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 2.dp),
                                        )
                                        tile.subtitle?.takeIf { it.isNotBlank() }?.let { sub ->
                                            Text(sub, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                color = scheme.onSurfaceVariant, maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                } else {
                    androidx.compose.foundation.pager.HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) { pageIndex ->
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            pages[pageIndex].chunked(columns).forEach { row ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    row.forEach { tile ->
                                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                            OneUiTileCircle(tile, if (expanded) 48.dp else 40.dp, shape, onClick, onLongClick)
                                        }
                                    }
                                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                    if (pages.size > 1) {
                        Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(pages.size) { i ->
                                val selected = i == pagerState.currentPage
                                Box(Modifier.size(if (selected) 16.dp else 6.dp, 6.dp).clip(CircleShape)
                                    .background(scheme.onSurface.copy(alpha = if (selected) 0.75f else 0.30f)))
                            }
                        }
                    }
                }
                if (expanded) {
                    // Handle: tap to open out / fold the grid.
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClickLabel = if (fullGrid) "Show fewer tiles" else "Show all tiles") { fullGrid = !fullGrid }
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                    ) {
                        Box(Modifier.size(28.dp, 4.dp).clip(RoundedCornerShape(2.dp))
                            .background(scheme.onSurface.copy(alpha = 0.45f)))
                    }
                }
            }
        }
    }
}


/** The chosen tile shape, for One UI's round buttons of any size. */
internal fun oneUiOutline(shape: TileShape): androidx.compose.ui.graphics.Shape = when (shape) {
    TileShape.CIRCLE, TileShape.PILL -> CircleShape
    TileShape.SQUIRCLE -> RoundedCornerShape(34)
    TileShape.ROUNDED -> RoundedCornerShape(26)
    TileShape.SOFT -> RoundedCornerShape(20)
    TileShape.SHARP -> RoundedCornerShape(10)
    TileShape.LEAF -> RoundedCornerShape(50, 16, 50, 16)
    TileShape.CLOVER -> com.supershade.ui.theme.M3ExpressiveShapes.Clover4.toComposeShape()
    TileShape.BURST -> com.supershade.ui.theme.M3ExpressiveShapes.SoftBurst8.toComposeShape()
}

@Composable
private fun OneUiTileCircle(
    tile: TileDefinition,
    size: androidx.compose.ui.unit.Dp,
    shape: TileShape,
    onClick: (TileDefinition) -> Unit,
    onLongClick: ((TileDefinition) -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    val outline = oneUiOutline(shape)
    Box(
        Modifier.size(size).clip(outline)
            .background(if (tile.isActive) scheme.primary else scheme.onSurface.copy(alpha = 0.23f))
            .combinedClickable(onClick = { onClick(tile) },
                onLongClick = onLongClick?.let { cb -> { cb(tile) } }, role = Role.Switch)
            .semantics { contentDescription = tile.label; stateDescription = if (tile.isActive) "On" else "Off" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(tileIcon(tile.id, tile.isActive, tile.subtitle), null,
            tint = if (tile.isActive) scheme.onPrimary else scheme.onSurface,
            modifier = Modifier.size(23.dp))
    }
}
