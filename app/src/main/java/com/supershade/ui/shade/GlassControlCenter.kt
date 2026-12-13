package com.supershade.ui.shade

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supershade.domain.media.MediaState
import com.supershade.domain.tile.TileDefinition
import com.supershade.domain.tile.canonicalTileId
import com.supershade.haptics.LocalSuperHaptics

/**
 * "Glass" theme: a Control Center-style block — frosted rounded modules, a connectivity
 * square, a square media player, a tall brightness slider and rounded-square tiles.
 * Inspired by iOS's layout, drawn with Android's own icons.
 */

/** Frosted module colours: translucent white over the blurred shade background. */
internal object Glass {
    val module = Color.White.copy(alpha = 0.16f)
    val moduleBorder = Color.White.copy(alpha = 0.10f)
    val bubbleOff = Color.White.copy(alpha = 0.22f)
    val onOff = Color.White
    val activeLight = Color.White
    val onActiveLight = Color(0xFF1C1C1E)
    val blue = Color(0xFF0A84FF)
    val green = Color(0xFF30D158)
    val orange = Color(0xFFFF9F0A)
    val indigo = Color(0xFF5E5CE6)
    val yellow = Color(0xFFFFD60A)
    val red = Color(0xFFFF453A)
    val pink = Color(0xFFFF375F)
    val teal = Color(0xFF40C8E0)
    val purple = Color(0xFFBF5AF2)
    val shape = RoundedCornerShape(26.dp)

    /** Each switch lights up in its own colour when on, as in Control Center. */
    fun activeColorFor(tile: TileDefinition): Color = when (canonicalTileId(tile.id)) {
        "wifi", "bt", "nfc", "location", "quick_share", "cast" -> blue
        "cell", "hotspot", "datasaver" -> green
        "airplane", "night" -> orange
        "dnd", "modes", "work" -> indigo
        "battery", "powershare", "protect_battery" -> yellow
        "screenrecord", "mictoggle", "cameratoggle", "sensors_off" -> red
        "rotation" -> red
        "extra_dim", "dark" -> purple
        "alarm", "caffeinate" -> pink
        "sync", "qr_code_scanner" -> teal
        else -> activeLight
    }
}

private fun Modifier.glassModule(shape: androidx.compose.ui.graphics.Shape = Glass.shape) =
    this.clip(shape).background(Glass.module).border(0.5.dp, Glass.moduleBorder, shape)

@Composable
fun GlassControlCenter(
    tiles: List<TileDefinition>,
    media: MediaState?,
    brightness: Int,
    onBrightnessChange: (Int) -> Unit,
    onTileClick: (TileDefinition) -> Unit,
    onTileLongClick: (TileDefinition) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier,
) {
    fun find(vararg ids: String) = tiles.firstOrNull { canonicalTileId(it.id) in ids }
    val airplane = find("airplane")
    val cell = find("cell")
    val wifi = find("wifi")
    val bt = find("bt")
    val rotation = find("rotation")
    val cast = find("cast")
    val dnd = find("dnd")
    val torch = find("flashlight")
    val used = setOfNotNull(airplane, cell, wifi, bt, rotation, cast, dnd, torch).map { it.id }.toSet()
    val rest = tiles.filter { it.id !in used }
    val gap = 12.dp

    Column(
        modifier
            .fillMaxWidth()
            .drawBehind {
                // Soft colour wash behind the modules (Control Center sits on a vivid,
                // blurred wallpaper; the shade's own backdrop is neutral).
                val w = size.width; val h = size.height
                drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(
                    listOf(Glass.blue.copy(alpha = 0.55f), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(w * 0.15f, h * 0.15f), radius = w * 0.75f),
                    radius = w * 0.75f, center = androidx.compose.ui.geometry.Offset(w * 0.15f, h * 0.15f))
                drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(
                    listOf(Glass.pink.copy(alpha = 0.45f), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(w * 0.9f, h * 0.3f), radius = w * 0.7f),
                    radius = w * 0.7f, center = androidx.compose.ui.geometry.Offset(w * 0.9f, h * 0.3f))
                drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(
                    listOf(Glass.purple.copy(alpha = 0.45f), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.85f), radius = w * 0.8f),
                    radius = w * 0.8f, center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.85f))
            }
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        // Row 1: connectivity square | media square
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            Box(Modifier.weight(1f).aspectRatio(1f).glassModule().padding(14.dp)) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        GlassBubble(airplane, Glass.orange, onTileClick, onTileLongClick)
                        GlassBubble(cell, Glass.green, onTileClick, onTileLongClick)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        GlassBubble(wifi, Glass.blue, onTileClick, onTileLongClick)
                        GlassBubble(bt, Glass.blue, onTileClick, onTileLongClick)
                    }
                }
            }
            GlassMedia(media, onPlayPause, onNext, onPrevious, Modifier.weight(1f).aspectRatio(1f))
        }

        // Row 2: [rotation][cast] / [Do Not Disturb pill]  |  [brightness][torch]
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    GlassSquareTile(rotation, Glass.activeLight, onTileClick, onTileLongClick, Modifier.weight(1f))
                    GlassSquareTile(cast, Glass.activeLight, onTileClick, onTileLongClick, Modifier.weight(1f))
                }
                GlassFocusPill(dnd, onTileClick, onTileLongClick)
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                GlassBrightness(brightness, onBrightnessChange, Modifier.weight(1f))
                GlassSquareTile(torch, Glass.activeLight, onTileClick, onTileLongClick, Modifier.weight(1f), tall = true)
            }
        }

        // Every other tile as rounded squares, four per row.
        rest.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { tile ->
                    GlassSquareTile(tile, Glass.activeLight, onTileClick, onTileLongClick, Modifier.weight(1f))
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun GlassBubble(
    tile: TileDefinition?,
    activeColor: Color,
    onClick: (TileDefinition) -> Unit,
    onLongClick: (TileDefinition) -> Unit,
    size: Dp = 56.dp,
) {
    if (tile == null) {
        Spacer(Modifier.size(size))
        return
    }
    val haptics = LocalSuperHaptics.current
    val bg by animateColorAsState(if (tile.isActive) activeColor else Glass.bubbleOff, label = "bubble")
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .combinedClickable(
                onClick = { haptics?.lightTap(); onClick(tile) },
                onLongClick = { haptics?.sheetDetent(); onLongClick(tile) },
                role = Role.Switch,
            )
            .semantics { contentDescription = tile.label; stateDescription = if (tile.isActive) "On" else "Off" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(tileIcon(tile.id, tile.isActive, tile.subtitle), null, tint = Color.White, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun GlassSquareTile(
    tile: TileDefinition?,
    activeColor: Color,
    onClick: (TileDefinition) -> Unit,
    onLongClick: (TileDefinition) -> Unit,
    modifier: Modifier = Modifier,
    tall: Boolean = false,
) {
    if (tile == null) {
        Spacer(modifier.aspectRatio(if (tall) 0.48f else 1f))
        return
    }
    val haptics = LocalSuperHaptics.current
    val color = if (activeColor == Glass.activeLight) Glass.activeColorFor(tile) else activeColor
    val bg by animateColorAsState(if (tile.isActive) color else Glass.module, label = "square")
    val fg = if (tile.isActive && color == Glass.activeLight) Glass.onActiveLight else Glass.onOff
    Box(
        modifier
            .aspectRatio(if (tall) 0.48f else 1f)
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .border(0.5.dp, Glass.moduleBorder, RoundedCornerShape(22.dp))
            .combinedClickable(
                onClick = { haptics?.lightTap(); onClick(tile) },
                onLongClick = { haptics?.sheetDetent(); onLongClick(tile) },
                role = Role.Switch,
            )
            .semantics { contentDescription = tile.label; stateDescription = if (tile.isActive) "On" else "Off" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(tileIcon(tile.id, tile.isActive, tile.subtitle), null, tint = fg, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun GlassFocusPill(
    tile: TileDefinition?,
    onClick: (TileDefinition) -> Unit,
    onLongClick: (TileDefinition) -> Unit,
) {
    val haptics = LocalSuperHaptics.current
    val active = tile?.isActive == true
    Row(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .glassModule(RoundedCornerShape(32.dp))
            .background(if (active) Glass.indigo.copy(alpha = 0.55f) else Color.Transparent)
            .then(
                if (tile != null) Modifier.combinedClickable(
                    onClick = { haptics?.lightTap(); onClick(tile) },
                    onLongClick = { haptics?.sheetDetent(); onLongClick(tile) },
                    role = Role.Switch,
                ) else Modifier,
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(if (active) Color.White else Glass.bubbleOff),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Default.DoNotDisturbOn, null, tint = if (active) Glass.indigo else Color.White, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("Do Not Disturb", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp))
            if (active) {
                Text("On", color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp))
            }
        }
    }
}

/** Tall vertical brightness slider: drag anywhere on it, the fill follows the finger. */
@Composable
private fun GlassBrightness(brightness: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    var frac by remember { mutableFloatStateOf(((brightness - 1) / 254f).coerceIn(0f, 1f)) }
    var dragging by remember { mutableFloatStateOf(0f) }
    if (dragging == 0f) frac = ((brightness - 1) / 254f).coerceIn(0f, 1f)
    val haptics = LocalSuperHaptics.current
    Box(
        modifier
            .aspectRatio(0.48f)
            .clip(RoundedCornerShape(22.dp))
            .background(Glass.module)
            .border(0.5.dp, Glass.moduleBorder, RoundedCornerShape(22.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    dragging = 1f
                    var lastY = down.position.y
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!c.pressed) break
                        val dy = c.position.y - lastY
                        lastY = c.position.y
                        val newFrac = (frac - dy / size.height).coerceIn(0f, 1f)
                        if ((newFrac == 0f || newFrac == 1f) && newFrac != frac) haptics?.segmentTick()
                        frac = newFrac
                        onChange((1f + frac * 254f).toInt().coerceIn(1, 255))
                        c.consume()
                    }
                    dragging = 0f
                }
            }
            .semantics { contentDescription = "Brightness"; stateDescription = "${(frac * 100).toInt()}%" },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(Modifier.fillMaxWidth().fillMaxHeight(frac.coerceAtLeast(0.001f)).background(Color.White))
        Icon(
            Icons.Default.WbSunny, null,
            tint = if (frac > 0.12f) Color(0xFF8E8E93) else Color.White,
            modifier = Modifier.padding(bottom = 14.dp).size(24.dp),
        )
    }
}

@Composable
private fun GlassMedia(
    media: MediaState?,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalSuperHaptics.current
    // Tint the module with the album art's average colour.
    val artTint = remember(media?.albumArt) {
        media?.albumArt?.let { bmp ->
            runCatching {
                val px = android.graphics.Bitmap.createScaledBitmap(bmp, 1, 1, true).getPixel(0, 0)
                Color(px)
            }.getOrNull()
        }
    }
    val tintBrush = androidx.compose.ui.graphics.Brush.linearGradient(
        listOf((artTint ?: Glass.pink).copy(alpha = 0.75f), (artTint ?: Glass.purple).copy(alpha = 0.35f)),
    )
    Column(
        modifier.glassModule().background(tintBrush).padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val art = remember(media?.albumArt) { media?.albumArt?.asImageBitmap() }
            if (art != null) {
                Image(art, null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
            } else {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(Glass.bubbleOff),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.MusicNote, null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
        Column {
            Text(
                media?.title?.ifBlank { null } ?: "Not Playing",
                color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
            )
            if (!media?.artist.isNullOrBlank()) {
                Text(media!!.artist, color = Color.White.copy(alpha = 0.65f), maxLines = 1,
                    overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            val enabled = media != null
            GlassMediaButton(Icons.Default.SkipPrevious, "Previous", enabled) { haptics?.lightTap(); onPrevious() }
            GlassMediaButton(if (media?.isPlaying == true) Icons.Default.Pause else Icons.Default.PlayArrow,
                if (media?.isPlaying == true) "Pause" else "Play", enabled, big = true) { haptics?.lightTap(); onPlayPause() }
            GlassMediaButton(Icons.Default.SkipNext, "Next", enabled) { haptics?.lightTap(); onNext() }
        }
    }
}

@Composable
private fun GlassMediaButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    big: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(if (big) 40.dp else 34.dp)
            .clip(CircleShape)
            .combinedClickable(enabled = enabled, onClick = onClick, role = Role.Button)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = Color.White.copy(alpha = if (enabled) 1f else 0.4f),
            modifier = Modifier.size(if (big) 32.dp else 26.dp))
    }
}
