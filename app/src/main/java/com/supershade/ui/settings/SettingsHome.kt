package com.supershade.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import kotlinx.coroutines.launch
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Battery5Bar
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DoNotDisturb
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings as SettingsIcon
import androidx.compose.ui.text.font.FontFamily
import com.supershade.ui.theme.ChamferedCornerShape
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SwipeDown
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.roundToInt
import com.supershade.settings.CardBorderWidth
import com.supershade.settings.DeviceControlMode
import com.supershade.settings.SplitGestureMode
import com.supershade.settings.TileGridColumns
import com.supershade.settings.TileShape
import com.supershade.settings.TileSize
import com.supershade.ui.theme.LocalBackdropTheme
import com.supershade.ui.theme.LocalCardBorderWidth
import com.supershade.ui.theme.LocalShadeShapeScheme
import com.supershade.ui.theme.ShadeShapeScheme
import com.supershade.ui.theme.getCardBorder
import com.supershade.ui.theme.toComposeShape
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import com.supershade.R
import com.supershade.domain.notification.model.ShadeCategory
import com.supershade.settings.AccentColor
import com.supershade.settings.ClassificationMode
import com.supershade.settings.NotificationDensity
import com.supershade.ui.theme.BackdropTheme
import com.supershade.ui.theme.DarkThemeMode
import com.supershade.ui.theme.ShadeTheme

// The settings home grid, its category cards, and the header each category page shows.

internal fun themeDisplayName(theme: ShadeTheme): String = when (theme) {
    is ShadeTheme.OneUI -> "One UI"
    is ShadeTheme.Pixel -> "Pixel"
    is ShadeTheme.PureMaterial -> "Material"
    is ShadeTheme.Nothing -> "Nothing"
    is ShadeTheme.Cyberpunk -> "Cyberpunk"
    is ShadeTheme.Glass -> "Glass"
}

internal fun settingsPageTitle(page: String): String = when (page) {
    "appearance" -> "Look & feel"
    "tiles" -> "Quick tiles"
    "notifications" -> "Notifications"
    "live" -> "Now bar & pop-ups"
    "gestures" -> "Gestures"
    "motion" -> "Motion & performance"
    "system" -> "Permissions & access"
    "about" -> "About & updates"
    else -> "Settings"
}

internal data class SettingsCategory(
    val page: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tint: Color,
    val summary: String,
)

@Composable
internal fun SettingsHome(
    appVersion: String,
    shadeActive: Boolean,
    allEssentialGranted: Boolean,
    readyCount: Int,
    onToggleShade: (Boolean) -> Unit,
    onPreviewShade: () -> Unit,
    themeLabel: String,
    tilesSummary: String,
    notificationsSummary: String,
    gesturesSummary: String,
    onOpen: (String) -> Unit,
) {
    val context = LocalContext.current
    val haptics = com.supershade.haptics.LocalSuperHaptics.current
    val scheme = MaterialTheme.colorScheme
    val running = shadeActive && allEssentialGranted

    fun toggle(next: Boolean) {
        if (!allEssentialGranted) {
            haptics?.sliderBoundary()
            android.widget.Toast.makeText(
                context, "Grant Notification access and Display over other apps first",
                android.widget.Toast.LENGTH_SHORT,
            ).show()
            onOpen("system")
        } else {
            if (next) haptics?.tileToggleOn() else haptics?.tileToggleOff()
            onToggleShade(next)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Title row: wordmark + version, master switch on the right.
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("Luma", style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold))
                    Text(" Shade", style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Light),
                        color = scheme.primary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape)
                        .background(if (running) Color(0xFF34C759) else scheme.outline))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (running) "Running · v$appVersion" else "Off · v$appVersion",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            Switch(checked = running, onCheckedChange = { toggle(it) })
        }

        // Primary action + setup status side by side.
        Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onPreviewShade,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                Icon(Icons.Default.TouchApp, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open shade", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
            }
            val ok = readyCount >= 5
            Surface(
                onClick = { onOpen("system") },
                shape = RoundedCornerShape(28.dp),
                color = if (ok) scheme.secondaryContainer else scheme.errorContainer,
                modifier = Modifier.fillMaxHeight(),
            ) {
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (ok) Icons.Default.CheckCircle else Icons.Default.Warning, null,
                        tint = if (ok) scheme.onSecondaryContainer else scheme.onErrorContainer,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "$readyCount/5 ready",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (ok) scheme.onSecondaryContainer else scheme.onErrorContainer,
                    )
                }
            }
        }

        val categories = listOf(
            SettingsCategory("appearance", Icons.Default.Palette, Color(0xFFFF6B9A), themeLabel),
            SettingsCategory("tiles", Icons.Default.GridView, Color(0xFF4F8DFF), tilesSummary),
            SettingsCategory("notifications", Icons.Default.Notifications, Color(0xFFFF9F43), notificationsSummary),
            SettingsCategory("live", Icons.Default.Bolt, Color(0xFFFF5C5C), "Live pills, pop-ups, codes"),
            SettingsCategory("gestures", Icons.Default.TouchApp, Color(0xFF2ED47A), gesturesSummary),
            SettingsCategory("motion", Icons.Default.Speed, Color(0xFFA66BFF), "Animations, haptics, diagnostics"),
            SettingsCategory("system", Icons.Default.Security, Color(0xFF1FC8C8), "$readyCount of 5 ready"),
            SettingsCategory("about", Icons.Default.Info, Color(0xFF9AA0A6), "Version $appVersion"),
        )
        categories.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { c -> SettingsCategoryCard(c, Modifier.weight(1f)) { haptics?.lightTap(); onOpen(c.page) } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun SettingsCategoryCard(c: SettingsCategory, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        color = scheme.surfaceContainerHigh,
        modifier = modifier.height(124.dp),
    ) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(c.tint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) { Icon(c.icon, null, tint = c.tint, modifier = Modifier.size(24.dp)) }
            Column {
                Text(settingsPageTitle(c.page), maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Text(c.summary, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            }
        }
    }
}

/** Icon and colour of each settings category, shared by the home grid and page headers. */
internal fun settingsPageIcon(page: String): Pair<ImageVector, Color> = when (page) {
    "appearance" -> Icons.Default.Palette to Color(0xFFFF6B9A)
    "tiles" -> Icons.Default.GridView to Color(0xFF4F8DFF)
    "notifications" -> Icons.Default.Notifications to Color(0xFFFF9F43)
    "live" -> Icons.Default.Bolt to Color(0xFFFF5C5C)
    "gestures" -> Icons.Default.TouchApp to Color(0xFF2ED47A)
    "motion" -> Icons.Default.Speed to Color(0xFFA66BFF)
    "system" -> Icons.Default.Security to Color(0xFF1FC8C8)
    else -> Icons.Default.Info to Color(0xFF9AA0A6)
}

@Composable
internal fun SettingsSubPageHeader(title: String, page: String, onBack: () -> Unit) {
    val (icon, tint) = settingsPageIcon(page)
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
        }
        Spacer(Modifier.width(6.dp))
        // Same tinted icon tile as the category card on the home screen.
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold))
    }
}
