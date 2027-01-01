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
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.supershade.domain.audio.AudioRepository
import com.supershade.ui.theme.LocalShadeTheme
import com.supershade.ui.theme.ShadeTheme
import kotlin.math.roundToInt
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Speaker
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.draw.clipToBounds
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
 * "Glass" theme: a Control Center-style block — frosted modules with a thin specular rim,
 * a connectivity square, a square media player, a capsule brightness slider and round tiles.
 * Inspired by iOS's layout, drawn with Android's own icons.
 */

/** Frosted module colours: translucent white over the blurred shade background. */
internal object Glass {
    /** True while the Dark Glass style is selected. */
    val dark: Boolean
        @Composable @ReadOnlyComposable get() = LocalShadeTheme.current is ShadeTheme.Glass.Dark

    private val smoke = Color(0xFF0B0B1E)
    val module: Color
        @Composable @ReadOnlyComposable get() = if (dark) smoke.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.20f)
    val moduleBorder = Color.White.copy(alpha = 0.10f)
    val bubbleOff: Color
        @Composable @ReadOnlyComposable get() = Color.White.copy(alpha = if (dark) 0.14f else 0.24f)

    /**
     * Thin specular rim: bright at the top-left, almost gone through the middle, a soft
     * catch-light at the bottom-right. This edge is most of what makes the glass look crisp.
     */
    private val frostedRim = androidx.compose.ui.graphics.Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.62f),
            Color.White.copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.05f),
            Color.White.copy(alpha = 0.30f),
        ),
    )
    private val darkRim = androidx.compose.ui.graphics.Brush.linearGradient(
        listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.03f), Color.White.copy(alpha = 0.08f)),
    )
    val rim: androidx.compose.ui.graphics.Brush
        @Composable @ReadOnlyComposable get() = if (dark) darkRim else frostedRim
    val capsule = RoundedCornerShape(percent = 50)
    val tileShape: androidx.compose.ui.graphics.Shape
        @Composable @ReadOnlyComposable get() = if (dark) RoundedCornerShape(percent = 28) else CircleShape
    val barShape: androidx.compose.ui.graphics.Shape
        @Composable @ReadOnlyComposable get() = if (dark) RoundedCornerShape(22.dp) else capsule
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

@Composable
private fun Modifier.glassModule(shape: androidx.compose.ui.graphics.Shape = Glass.shape) =
    this.clip(shape).background(Glass.module).border(1.dp, Glass.rim, shape)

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
    val dark = Glass.dark
    // In Dark Glass the volume bar takes the torch's place; torch joins the small tiles.
    val used = setOfNotNull(airplane, cell, wifi, bt, rotation, cast, dnd, torch.takeUnless { dark }).map { it.id }.toSet()
    val rest = tiles.filter { it.id !in used }
    val gap = 12.dp
    var mediaExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val audio = remember { AudioRepository(context.applicationContext) }
    val volumeState by remember(audio) { audio.musicVolume }.collectAsState(initial = null)
    val volumeMax = (volumeState?.max ?: 15).coerceAtLeast(1)
    val volume = (volumeState?.current ?: 0).toFloat() / volumeMax
    val setVolume: (Float) -> Unit = { audio.setMusicVolume((it * volumeMax).roundToInt()) }

    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        if (dark && mediaExpanded) {
            GlassMediaExpanded(media, volume, setVolume, onPlayPause, onNext, onPrevious) { mediaExpanded = false }
        } else {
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
                GlassMedia(media, onPlayPause, onNext, onPrevious, Modifier.weight(1f).aspectRatio(1f),
                    onExpand = if (dark) ({ mediaExpanded = true }) else null)
            }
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
                GlassSlider(
                    value = (brightness - 1) / 254f,
                    onChange = { onBrightnessChange((1f + it * 254f).toInt().coerceIn(1, 255)) },
                    icon = Icons.Default.WbSunny, label = "Brightness", activeIconTint = Glass.orange,
                    modifier = Modifier.weight(1f),
                )
                if (dark) {
                    GlassSlider(volume, setVolume, Icons.AutoMirrored.Filled.VolumeUp, "Media volume", Glass.blue, Modifier.weight(1f))
                } else {
                    GlassSquareTile(torch, Glass.activeLight, onTileClick, onTileLongClick, Modifier.weight(1f), tall = true)
                }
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
    size: Dp = 60.dp,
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
            .border(1.dp, Glass.rim, CircleShape)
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
    val shape = if (tall) Glass.barShape else Glass.tileShape
    Box(
        modifier
            .aspectRatio(if (tall) 0.48f else 1f)
            .clip(shape)
            .background(bg)
            .border(1.dp, Glass.rim, shape)
            .combinedClickable(
                onClick = { haptics?.lightTap(); onClick(tile) },
                onLongClick = { haptics?.sheetDetent(); onLongClick(tile) },
                role = Role.Switch,
            )
            .semantics { contentDescription = tile.label; stateDescription = if (tile.isActive) "On" else "Off" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(tileIcon(tile.id, tile.isActive, tile.subtitle), null, tint = fg, modifier = Modifier.size(if (tall) 28.dp else 25.dp))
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
            .glassModule(Glass.barShape)
            .background(if (active) Glass.indigo.copy(alpha = 0.85f) else Color.Transparent)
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
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp))
            if (active) {
                Text("On", color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp))
            }
        }
    }
}

/** Tall vertical brightness slider: drag anywhere on it, the fill follows the finger. */
@Composable
private fun GlassSlider(
    value: Float,
    onChange: (Float) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    activeIconTint: Color,
    modifier: Modifier = Modifier,
) {
    // The gesture block outlives recompositions, so it must call the latest callback.
    val latestOnChange by rememberUpdatedState(onChange)
    var frac by remember { mutableFloatStateOf(value.coerceIn(0f, 1f)) }
    var dragging by remember { mutableFloatStateOf(0f) }
    if (dragging == 0f) frac = value.coerceIn(0f, 1f)
    val haptics = LocalSuperHaptics.current
    val shape = Glass.barShape
    val rim = Glass.rim
    val module = Glass.module
    Box(
        modifier
            .aspectRatio(0.48f)
            .clip(shape)
            .background(module)
            .border(1.dp, rim, shape)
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
                        latestOnChange(frac)
                        c.consume()
                    }
                    dragging = 0f
                }
            }
            .semantics { contentDescription = label; stateDescription = "${(frac * 100).toInt()}%" },
        contentAlignment = Alignment.BottomCenter,
    ) {
        // White icon on the dark part; the fill draws a tinted copy over it, clipped to its height,
        // so the icon stays visible at every level.
        Icon(icon, null, tint = Color.White, modifier = Modifier.padding(bottom = 18.dp).size(26.dp))
        Box(
            Modifier.fillMaxWidth().fillMaxHeight(frac.coerceAtLeast(0.001f))
                .clipToBounds().background(Color.White.copy(alpha = 0.96f)),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Icon(
                icon, null, tint = activeIconTint,
                modifier = Modifier.wrapContentHeight(Alignment.Bottom, unbounded = true)
                    .padding(bottom = 18.dp).size(26.dp),
            )
        }
    }
}

/** Large player shown after long-pressing the media card in Dark Glass. */
@Composable
private fun GlassMediaExpanded(
    media: MediaState?,
    volume: Float,
    onVolume: (Float) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onCollapse: () -> Unit,
) {
    val haptics = LocalSuperHaptics.current
    Column(
        Modifier.fillMaxWidth().glassModule().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val art = remember(media?.albumArt) { media?.albumArt?.asImageBitmap() }
            if (art != null) {
                Image(art, null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)))
            } else {
                Box(Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)).background(Glass.bubbleOff),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.MusicNote, null, tint = Color.White, modifier = Modifier.size(32.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(media?.title?.ifBlank { null } ?: "Not Playing", color = Color.White, maxLines = 2,
                    overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                if (!media?.artist.isNullOrBlank()) {
                    Text(media!!.artist, color = Color.White.copy(alpha = 0.7f), maxLines = 1,
                        overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(Glass.bubbleOff)
                    .clickable { haptics?.lightTap(); onCollapse() },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Default.Close, "Close player", tint = Color.White, modifier = Modifier.size(20.dp)) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically) {
            val enabled = media != null
            GlassMediaButton(Icons.Default.SkipPrevious, "Previous", enabled) { haptics?.lightTap(); onPrevious() }
            GlassMediaButton(if (media?.isPlaying == true) Icons.Default.Pause else Icons.Default.PlayArrow,
                if (media?.isPlaying == true) "Pause" else "Play", enabled, big = true) { haptics?.lightTap(); onPlayPause() }
            GlassMediaButton(Icons.Default.SkipNext, "Next", enabled) { haptics?.lightTap(); onNext() }
        }
        Slider(
            value = volume,
            onValueChange = onVolume,
            modifier = Modifier.semantics { contentDescription = "Media volume" },
            colors = SliderDefaults.colors(
                thumbColor = Color.White, activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.2f),
            ),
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
    onExpand: (() -> Unit)? = null,
) {
    val haptics = LocalSuperHaptics.current
    Column(
        modifier.glassModule()
            .then(
                if (onExpand != null) Modifier.combinedClickable(
                    onClick = {},
                    onLongClickLabel = "Expand player",
                    onLongClick = { haptics?.sheetDetent(); onExpand() },
                ) else Modifier,
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val art = remember(media?.albumArt) { media?.albumArt?.asImageBitmap() }
            if (art != null) {
                Image(art, null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, Glass.rim, RoundedCornerShape(12.dp)))
            } else {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(Glass.bubbleOff),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.MusicNote, null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            // Where the sound plays (speaker, Bluetooth, cast): Android's own switcher.
            if (media != null) {
                val ctx = androidx.compose.ui.platform.LocalContext.current
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(Glass.bubbleOff)
                        .border(1.dp, Glass.rim, CircleShape)
                        .clickable { haptics?.lightTap(); com.supershade.util.MediaOutput.open(ctx, media.packageName) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Speaker, "Media output", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
        Column {
            Text(
                media?.title?.ifBlank { null } ?: "Not Playing",
                color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
            )
            if (!media?.artist.isNullOrBlank()) {
                Text(media!!.artist, color = Color.White.copy(alpha = 0.8f), maxLines = 1,
                    overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium, fontSize = 13.sp))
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
