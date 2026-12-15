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

// First-run setup guide.

/**
 * First-run setup: the permissions Luma needs, as numbered steps that tick off as they're
 * granted, then a button to start the shade. Shown until the user taps Finish; reopened from
 * About. Nothing here is new: the same checks as the System page, in order.
 */
@Composable
internal fun SetupGuide(
    notificationAccessGranted: Boolean,
    overlayGranted: Boolean,
    accessibilityGranted: Boolean,
    writeSettingsGranted: Boolean,
    shizukuOk: Boolean,
    shizukuConnected: Boolean,
    shadeActive: Boolean,
    onNotificationAccess: () -> Unit,
    onOverlay: () -> Unit,
    onAccessibility: () -> Unit,
    onAppInfo: () -> Unit,
    onWriteSettings: () -> Unit,
    onShizuku: () -> Unit,
    onStartShade: () -> Unit,
    onFinish: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val required = notificationAccessGranted && overlayGranted
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.padding(top = 12.dp, start = 4.dp, end = 4.dp)) {
            Text("Welcome to Luma Shade", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(
                "A few permissions and it's ready. Steps 1 and 2 are needed; the rest make it work like the real thing.",
                style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Surface(shape = RoundedCornerShape(26.dp), color = scheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = 6.dp)) {
                SetupStep(1, "Notification access", "Lets Luma show and clear your notifications.", notificationAccessGranted, "Allow", onNotificationAccess)
                SetupStep(2, "Display over other apps", "Lets Luma draw the shade on top of everything.", overlayGranted, "Allow", onOverlay)
                SetupStep(
                    3, "Swipe from the status bar",
                    "Turns on Luma's accessibility service so swiping down at the top opens Luma. " +
                        "If the switch is greyed out, tap App info → ⋮ → Allow restricted settings first.",
                    accessibilityGranted, "Turn on", onAccessibility,
                    secondaryLabel = if (accessibilityGranted) null else "App info", onSecondary = onAppInfo,
                )
                SetupStep(4, "Brightness and rotation", "Lets the brightness slider and auto-rotate tile work.", writeSettingsGranted, "Allow", onWriteSettings)
                SetupStep(
                    5, "Shizuku (optional)",
                    "Unlocks the most: blocking Android's own pull-down, Wi-Fi and mobile data switches, and more. " +
                        "Install Shizuku and start it, then authorise Luma.",
                    shizukuOk, if (shizukuConnected) "Authorise" else "Set up", onShizuku,
                )
            }
        }
        Button(
            onClick = { if (!shadeActive) onStartShade(); onFinish() },
            enabled = required,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(26.dp),
        ) { Text(if (shadeActive) "Finish" else "Start Luma Shade") }
        if (!required) {
            Text(
                "Steps 1 and 2 are needed before Luma can start.",
                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        androidx.compose.material3.TextButton(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
            Text("Skip for now")
        }
    }
}

@Composable
internal fun SetupStep(
    number: Int,
    title: String,
    subtitle: String,
    done: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(if (done) Color(0xFF2ED47A) else scheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            if (done) Icon(Icons.Default.Check, "Done", tint = Color.White, modifier = Modifier.size(18.dp))
            else Text("$number", color = scheme.primary, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            if (!done && secondaryLabel != null) {
                androidx.compose.material3.TextButton(onClick = onSecondary, contentPadding = PaddingValues(0.dp)) {
                    Text(secondaryLabel)
                }
            }
        }
        if (!done) {
            Spacer(Modifier.width(8.dp))
            androidx.compose.material3.FilledTonalButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}
