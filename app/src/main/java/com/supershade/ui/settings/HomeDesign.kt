package com.supershade.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supershade.ui.theme.ChamferedCornerShape
import com.supershade.ui.theme.ShadeTheme

// Pieces of the app's home screen: the hero card with a live preview of the chosen style,
// the setup nudge, and the style strip. Previews are drawn with plain shapes (no screenshots),
// so they cost nothing and always match the current choice.

/** Colours and tile shape that sum up one shade style in a small drawing. */
private data class MiniPalette(
    val background: Brush,
    val tileOn: Color,
    val iconOn: Color,
    val tileOff: Color,
    val iconOff: Color,
    val slider: Color,
    val track: Color,
    val card: Color,
    val text: Color,
    val tileShape: Shape,
    val cardShape: Shape,
    val tileBorder: Color? = null,
    val mono: Boolean = false,
)

private fun miniPalette(theme: ShadeTheme): MiniPalette = when (theme) {
    is ShadeTheme.OneUI -> MiniPalette(
        background = Brush.verticalGradient(listOf(Color(0xFF2A3140), Color(0xFF151922))),
        tileOn = Color(0xFFF3F1F0), iconOn = Color(0xFF303036),
        tileOff = Color.White.copy(alpha = 0.14f), iconOff = Color.White.copy(alpha = 0.85f),
        slider = Color(0xFF3E91FF), track = Color.White.copy(alpha = 0.14f),
        card = Color.White.copy(alpha = 0.10f), text = Color.White,
        tileShape = CircleShape, cardShape = RoundedCornerShape(14.dp),
    )
    is ShadeTheme.Pixel -> MiniPalette(
        background = Brush.verticalGradient(listOf(Color(0xFF2B2630), Color(0xFF18151C))),
        tileOn = Color(0xFFD0BCFF), iconOn = Color(0xFF381E72),
        tileOff = Color(0xFF3A3540), iconOff = Color(0xFFE6E0E9),
        slider = Color(0xFFD0BCFF), track = Color(0xFF3A3540),
        card = Color(0xFF2E2A33), text = Color(0xFFE6E0E9),
        tileShape = RoundedCornerShape(30), cardShape = RoundedCornerShape(16.dp),
    )
    is ShadeTheme.PureMaterial -> MiniPalette(
        background = Brush.verticalGradient(listOf(Color(0xFF232830), Color(0xFF15181D))),
        tileOn = Color(0xFFA8C7FA), iconOn = Color(0xFF062E6F),
        tileOff = Color(0xFF30353D), iconOff = Color(0xFFE2E2E9),
        slider = Color(0xFFA8C7FA), track = Color(0xFF30353D),
        card = Color(0xFF262A31), text = Color(0xFFE2E2E9),
        tileShape = RoundedCornerShape(22), cardShape = RoundedCornerShape(12.dp),
    )
    is ShadeTheme.Nothing -> MiniPalette(
        background = Brush.verticalGradient(listOf(Color(0xFF0B0B0B), Color.Black)),
        tileOn = Color.White, iconOn = Color.Black,
        tileOff = Color(0xFF1E1E1E), iconOff = Color.White,
        slider = Color(0xFFD71921), track = Color(0xFF1E1E1E),
        card = Color(0xFF161616), text = Color.White,
        tileShape = CircleShape, cardShape = RoundedCornerShape(10.dp), mono = true,
    )
    is ShadeTheme.Cyberpunk -> MiniPalette(
        background = Brush.verticalGradient(listOf(Color(0xFF14101F), Color(0xFF07070C))),
        tileOn = Color(0xFFFCEE0A), iconOn = Color.Black,
        tileOff = Color(0xFF151526), iconOff = Color(0xFF00F0FF),
        slider = Color(0xFF00F0FF), track = Color(0xFF1C1C30),
        card = Color(0xFF121222), text = Color(0xFFE8F8FF),
        tileShape = ChamferedCornerShape(6.dp, 0.dp, 6.dp, 0.dp),
        cardShape = ChamferedCornerShape(10.dp, 0.dp, 10.dp, 0.dp),
        tileBorder = Color(0xFF00F0FF).copy(alpha = 0.6f), mono = true,
    )
    is ShadeTheme.Glass.Dark -> MiniPalette(
        // Real glass takes its colour from what is behind it, usually reading as grey.
        background = Brush.verticalGradient(listOf(Color(0xFF55555C), Color(0xFF2A2A30))),
        tileOn = Color(0xFF0A84FF), iconOn = Color.White,
        tileOff = Color(0xFF0B0B1E).copy(alpha = 0.55f), iconOff = Color.White,
        slider = Color.White, track = Color(0xFF0B0B1E).copy(alpha = 0.55f),
        card = Color(0xFF0B0B1E).copy(alpha = 0.55f), text = Color.White,
        tileShape = RoundedCornerShape(28), cardShape = RoundedCornerShape(16.dp),
        tileBorder = Color.White.copy(alpha = 0.14f),
    )
    is ShadeTheme.Glass.Frosted -> MiniPalette(
        // Real glass takes its colour from what is behind it, usually reading as grey.
        background = Brush.verticalGradient(listOf(Color(0xFF8A8A92), Color(0xFF55555E))),
        tileOn = Color(0xFF0A84FF), iconOn = Color.White,
        tileOff = Color.White.copy(alpha = 0.26f), iconOff = Color.White,
        slider = Color.White, track = Color.White.copy(alpha = 0.26f),
        card = Color.White.copy(alpha = 0.24f), text = Color.White,
        tileShape = CircleShape, cardShape = RoundedCornerShape(16.dp),
        tileBorder = Color.White.copy(alpha = 0.45f),
    )
}

private val previewIcons: List<ImageVector> =
    listOf(Icons.Default.Wifi, Icons.Default.Bluetooth, Icons.Default.FlashOn, Icons.Default.DarkMode)

/**
 * A small drawing of the shade in [theme]: a clock, four tiles (two on), a brightness slider and,
 * when [detailed], one notification. Purely decorative.
 */
@Composable
internal fun ThemeMiniPreview(theme: ShadeTheme, modifier: Modifier = Modifier, detailed: Boolean = false) {
    val p = miniPalette(theme)
    val tile: Dp = if (detailed) 34.dp else 18.dp
    val gap: Dp = if (detailed) 10.dp else 5.dp
    Box(modifier.background(p.background)) {
        Column(
            Modifier.fillMaxSize().padding(if (detailed) 16.dp else 9.dp),
            verticalArrangement = Arrangement.spacedBy(if (detailed) 12.dp else 6.dp),
        ) {
            if (detailed) {
                Text(
                    "12:30",
                    color = p.text,
                    fontSize = 22.sp,
                    fontWeight = if (p.mono) FontWeight.Normal else FontWeight.SemiBold,
                    fontFamily = if (p.mono) FontFamily.Monospace else null,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                previewIcons.forEachIndexed { i, icon ->
                    val on = i < 2
                    Box(
                        Modifier.size(tile).clip(p.tileShape)
                            .background(if (on) p.tileOn else p.tileOff)
                            .let { m -> if (p.tileBorder != null && !on) m.border(1.dp, p.tileBorder, p.tileShape) else m },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, null, tint = if (on) p.iconOn else p.iconOff, modifier = Modifier.size(tile * 0.52f))
                    }
                }
            }
            // Brightness slider, about 60% full.
            Box(Modifier.fillMaxWidth().height(if (detailed) 12.dp else 6.dp).clip(RoundedCornerShape(50)).background(p.track)) {
                Box(Modifier.fillMaxWidth(0.6f).fillMaxHeight().clip(RoundedCornerShape(50)).background(p.slider))
            }
            if (detailed) {
                Row(
                    Modifier.fillMaxWidth().clip(p.cardShape).background(p.card).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(p.tileOn))
                    Spacer(Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.width(90.dp).height(7.dp).clip(RoundedCornerShape(50)).background(p.text.copy(alpha = 0.85f)))
                        Box(Modifier.width(140.dp).height(6.dp).clip(RoundedCornerShape(50)).background(p.text.copy(alpha = 0.40f)))
                    }
                }
            }
        }
    }
}

/** Top of the home screen: the chosen style in miniature, the on/off switch and "Open shade". */
@Composable
internal fun HomeHero(
    theme: ShadeTheme,
    running: Boolean,
    canRun: Boolean,
    onToggle: (Boolean) -> Unit,
    onOpenShade: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(30.dp), color = scheme.surfaceContainerHigh) {
        Column(Modifier.padding(10.dp)) {
            AnimatedContent(
                targetState = theme,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "heroPreview",
            ) { t ->
                ThemeMiniPreview(
                    t,
                    Modifier.fillMaxWidth().height(204.dp).clip(RoundedCornerShape(22.dp)),
                    detailed = true,
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp, top = 14.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val dot by animateColorAsState(if (running) Color(0xFF34C759) else scheme.outline, label = "dot")
                Box(Modifier.size(10.dp).clip(CircleShape).background(dot))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (running) "Luma is on" else "Luma is off",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        when {
                            running -> "Swipe down from the top to open it"
                            !canRun -> "Allow access below to turn it on"
                            else -> "Turn on to use it instead of the system shade"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Switch(checked = running, onCheckedChange = onToggle)
            }
            Button(
                onClick = onOpenShade,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(50.dp),
            ) {
                Icon(Icons.Default.TouchApp, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open shade", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
            }
        }
    }
}

/**
 * What's left to set up. Required access (notifications, overlay) gets a strong card; optional
 * extras get a quiet row. Nothing shows when everything is allowed.
 */
@Composable
internal fun SetupNudge(required: List<String>, optional: List<String>, onOpen: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    when {
        required.isNotEmpty() -> Surface(
            onClick = onOpen,
            shape = RoundedCornerShape(24.dp),
            color = scheme.errorContainer,
        ) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, null, tint = scheme.onErrorContainer)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Finish setup", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = scheme.onErrorContainer)
                    Text("Luma needs ${required.joinToString(" and ")}", style = MaterialTheme.typography.bodySmall,
                        color = scheme.onErrorContainer)
                }
                Icon(Icons.Default.ChevronRight, null, tint = scheme.onErrorContainer)
            }
        }
        optional.isNotEmpty() -> Surface(
            onClick = onOpen,
            shape = RoundedCornerShape(20.dp),
            color = scheme.surfaceContainer,
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (optional.size == 1) "1 extra to turn on" else "${optional.size} extras to turn on",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(optional.joinToString(", "), style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.Default.ChevronRight, null, tint = scheme.onSurfaceVariant)
            }
        }
    }
}

/** Every style side by side; tap one to switch straight away. */
@Composable
internal fun ThemeStrip(selected: ShadeTheme, onSelect: (ShadeTheme) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val themes = listOf(
        ShadeTheme.OneUI, ShadeTheme.Glass.Frosted, ShadeTheme.Glass.Dark, ShadeTheme.Pixel,
        ShadeTheme.PureMaterial, ShadeTheme.Nothing, ShadeTheme.Cyberpunk,
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Style", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(start = 4.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            themes.forEach { t ->
                val isSelected = t == selected
                val ring by animateColorAsState(if (isSelected) scheme.primary else Color.Transparent, label = "ring")
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        onClick = { onSelect(t) },
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Transparent,
                        border = BorderStroke(2.5.dp, ring),
                    ) {
                        Box(Modifier.padding(4.dp)) {
                            ThemeMiniPreview(t, Modifier.size(width = 106.dp, height = 64.dp).clip(RoundedCornerShape(16.dp)))
                            if (isSelected) {
                                Box(
                                    Modifier.align(Alignment.BottomEnd).padding(6.dp).size(18.dp)
                                        .clip(CircleShape).background(scheme.primary),
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.Default.Check, null, tint = scheme.onPrimary, modifier = Modifier.size(12.dp)) }
                            }
                        }
                    }
                    Text(
                        themeDisplayName(t),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = if (isSelected) scheme.onSurface else scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}
