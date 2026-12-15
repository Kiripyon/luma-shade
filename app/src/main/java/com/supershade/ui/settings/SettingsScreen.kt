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

private data class MiniToggleItem(
    val icon: ImageVector,
    val label: String,
    val active: Boolean,
    val onToggle: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    shizukuConnected: Boolean,
    shizukuPermGranted: Boolean,
    notificationAccessGranted: Boolean,
    overlayGranted: Boolean,
    writeSettingsGranted: Boolean = false,
    accessibilityGranted: Boolean = false,
    shadeActive: Boolean,
    blockSystemShade: Boolean = true,
    selectedTheme: ShadeTheme,
    selectedAccentColor: AccentColor = AccentColor.GALAXY_BLUE,
    backdropTheme: BackdropTheme = BackdropTheme.FROSTED_GLASS,
    backdropOpacity: Float = 0.78f,
    notificationDensity: NotificationDensity = NotificationDensity.BALANCED,
    onNotificationDensityChange: (NotificationDensity) -> Unit = {},
    classificationMode: ClassificationMode = ClassificationMode.ONE_UI,
    onClassificationModeChange: (ClassificationMode) -> Unit = {},
    showCategoryBar: Boolean = true,
    onShowCategoryBarChange: (Boolean) -> Unit = {},
    appCategoryOverrides: Map<String, ShadeCategory> = emptyMap(),
    onSetAppCategoryOverride: (String, ShadeCategory?) -> Unit = { _, _ -> },
    onClearAppCategoryOverrides: () -> Unit = {},
    hiddenChannels: Set<String> = emptySet(),
    onUnhideChannel: (String) -> Unit = {},
    hideOngoingNotifications: Boolean = false,
    hideSilentNotifications: Boolean = false,
    hideStatusBarWhenOpen: Boolean = true,
    showOtpCodes: Boolean = false,
    onShowOtpCodesChange: (Boolean) -> Unit = {},
    autoSilencedApps: List<String> = emptyList(),
    onRestoreAutoSilenced: (String) -> Unit = {},
    onHideStatusBarWhenOpenChange: (Boolean) -> Unit = {},
    onHideSilentNotificationsChange: (Boolean) -> Unit = {},
    onHideOngoingNotificationsChange: (Boolean) -> Unit = {},
    notificationPopupsEnabled: Boolean = false,
    onNotificationPopupsEnabledChange: (Boolean) -> Unit = {},
    ambientMediaWidgetEnabled: Boolean = false,
    onAmbientMediaWidgetEnabledChange: (Boolean) -> Unit = {},
    appVersion: String,
    darkThemeMode: DarkThemeMode = DarkThemeMode.SYSTEM,
    onToggleShade: (Boolean) -> Unit,
    onBlockSystemShadeChange: (Boolean) -> Unit = {},
    onThemeChange: (ShadeTheme) -> Unit,
    onAccentColorChange: (AccentColor) -> Unit = {},
    monetAccentStrength: Float = 1.0f,
    onMonetAccentStrengthChange: (Float) -> Unit = {},
    onDarkModeChange: (DarkThemeMode) -> Unit = {},
    onBackdropThemeChange: (BackdropTheme) -> Unit = {},
    onBackdropOpacityChange: (Float) -> Unit = {},
    onGrantOverlay: () -> Unit,
    onGrantWriteSettings: () -> Unit = {},
    onGrantAccessibility: () -> Unit = {},
    onRequestShizukuPermission: () -> Unit = {},
    onOpenShizukuManager: () -> Unit = {},
    setupDone: Boolean = true,
    onSetupDone: (Boolean) -> Unit = {},
    onCheckUpdate: () -> Unit,
    isCheckingUpdate: Boolean = false,
    onShowWhatsNew: () -> Unit,
    onPreviewShade: () -> Unit = {},
    tileShape: TileShape = TileShape.SQUIRCLE,
    onTileShapeChange: (TileShape) -> Unit = {},
    tileSize: TileSize = TileSize.STANDARD,
    onTileSizeChange: (TileSize) -> Unit = {},
    tileColumns: TileGridColumns = TileGridColumns.STANDARD,
    onTileColumnsChange: (TileGridColumns) -> Unit = {},
    showWideCards: Boolean = true,
    onShowWideCardsChange: (Boolean) -> Unit = {},
    showTapsWhileRecording: Boolean = false,
    onShowTapsWhileRecordingChange: (Boolean) -> Unit = {},
    splitGestureMode: SplitGestureMode = SplitGestureMode.SEPARATE_70_30,
    onSplitGestureModeChange: (SplitGestureMode) -> Unit = {},
    showPanelSwitcherPill: Boolean = false,
    onShowPanelSwitcherPillChange: (Boolean) -> Unit = {},
    cardBorderWidth: CardBorderWidth = CardBorderWidth.THIN,
    onCardBorderWidthChange: (CardBorderWidth) -> Unit = {},
    deviceControlMode: DeviceControlMode = DeviceControlMode.SHOW_WHEN_EXPANDED,
    onDeviceControlModeChange: (DeviceControlMode) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = com.supershade.haptics.LocalSuperHaptics.current
    val allEssentialGranted = notificationAccessGranted && overlayGranted
    val shizukuOk = shizukuConnected && shizukuPermGranted

    val activeServiceCount = listOf(
        notificationAccessGranted,
        overlayGranted,
        accessibilityGranted,
        writeSettingsGranted,
        shizukuOk,
    ).count { it }

    val shapeScheme = remember(tileShape) { ShadeShapeScheme.fromTileShape(tileShape) }

    // Home grid → one page per category (back returns to the grid).
    val settingsPage = androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    androidx.activity.compose.BackHandler(enabled = settingsPage.value != null) { settingsPage.value = null }
    val pageScroll = rememberScrollState()
    LaunchedEffect(settingsPage.value) { pageScroll.scrollTo(0) }

    CompositionLocalProvider(
        LocalBackdropTheme provides backdropTheme,
        LocalCardBorderWidth provides cardBorderWidth,
        LocalShadeShapeScheme provides shapeScheme,
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .verticalScroll(pageScroll)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {

        val page = settingsPage.value
        if (page == null && !setupDone) {
            SetupGuide(
                notificationAccessGranted = notificationAccessGranted,
                overlayGranted = overlayGranted,
                accessibilityGranted = accessibilityGranted,
                writeSettingsGranted = writeSettingsGranted,
                shizukuOk = shizukuOk,
                shizukuConnected = shizukuConnected,
                shadeActive = shadeActive,
                onNotificationAccess = {
                    context.startActivity(
                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                },
                onOverlay = onGrantOverlay,
                onAccessibility = onGrantAccessibility,
                onAppInfo = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${context.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                },
                onWriteSettings = onGrantWriteSettings,
                onShizuku = if (shizukuConnected && !shizukuPermGranted) onRequestShizukuPermission else onOpenShizukuManager,
                onStartShade = { onToggleShade(true) },
                onFinish = { onSetupDone(true) },
            )
        } else if (page == null) {
            SettingsHome(
                appVersion = appVersion,
                shadeActive = shadeActive,
                allEssentialGranted = allEssentialGranted,
                readyCount = activeServiceCount,
                onToggleShade = onToggleShade,
                onPreviewShade = onPreviewShade,
                themeLabel = themeDisplayName(selectedTheme),
                tilesSummary = "${tileColumns.count} columns · ${tileShape.label}",
                notificationsSummary = notificationDensity.label.substringBefore(" ("),
                gesturesSummary = splitGestureMode.label,
                onOpen = { settingsPage.value = it },
            )
        } else {
            SettingsSubPageHeader(title = settingsPageTitle(page), page = page, onBack = { settingsPage.value = null })
        }
        if (page == "system") {
        // =======================================================================
        // 3. SYSTEM INTEGRATION & PERMISSIONS HUB
        // =======================================================================
        var permissionsExpanded by remember { mutableStateOf(activeServiceCount < 5) }

        SectionHeader(
            title = "System Integration",
            badge = "$activeServiceCount of 5 ready",
            badgeColor = if (allEssentialGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )

        Surface(
            // Same card style as the settings home (raised, no outline).
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (activeServiceCount == 5) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { permissionsExpanded = !permissionsExpanded }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    text = "All System Permissions Active",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Notifications, Overlay, Accessibility, Settings, & Shizuku ready",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = { permissionsExpanded = !permissionsExpanded }) {
                            Icon(
                                imageVector = if (permissionsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (permissionsExpanded) "Collapse" else "Expand",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (permissionsExpanded) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))
                    }
                }

                AnimatedVisibility(visible = permissionsExpanded) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // 1. Notification Access (Required)
                        PermissionRow(
                            icon = Icons.Default.Notifications,
                            title = "Notification Access",
                            subtitle = "Reads & categorizes notifications with bidirectional swipe dismiss",
                            isGranted = notificationAccessGranted,
                            isRequired = true,
                            actionText = "Grant",
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            },
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                        // 2. Display Over Other Apps (Required)
                        PermissionRow(
                            icon = Icons.Default.Layers,
                            title = "Display Over Other Apps",
                            subtitle = "Enables drawing the full-screen shade and Quick Settings window",
                            isGranted = overlayGranted,
                            isRequired = true,
                            actionText = "Grant",
                            onClick = onGrantOverlay,
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                        // 3. Accessibility Service (Zero-ADB - Recommended)
                        PermissionRow(
                            icon = Icons.Default.TouchApp,
                            title = "Accessibility Service",
                            subtitle = if (accessibilityGranted)
                                "On — swiping down from the status bar opens Luma Shade"
                            else
                                "Needed for swiping down from the status bar. If the switch is greyed out " +
                                    "(\"Restricted setting\"), open App info → ⋮ → Allow restricted settings, then try again.",
                            isGranted = accessibilityGranted,
                            isRequired = false,
                            isRecommended = true,
                            actionText = "Enable",
                            onClick = onGrantAccessibility,
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                        // 4. Modify System Settings (Recommended)
                        PermissionRow(
                            icon = Icons.Default.BrightnessMedium,
                            title = "Modify System Settings",
                            subtitle = "Direct screen brightness and auto-rotation control without Shizuku",
                            isGranted = writeSettingsGranted,
                            isRequired = false,
                            isRecommended = true,
                            actionText = "Grant",
                            onClick = onGrantWriteSettings,
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                        // 5. Shizuku Privileged API (Advanced)
                        PermissionRow(
                            icon = Icons.Default.Smartphone,
                            title = "Shizuku Privileged API",
                            subtitle = when {
                                shizukuOk -> "Connected — privileged hardware controls & system panel suppression"
                                shizukuConnected && !shizukuPermGranted -> "Connected — tap to authorize permission"
                                else -> "Tap to open Shizuku/ShizukuPlus to start service & set up rootless toggles"
                            },
                            isGranted = shizukuOk,
                            isRequired = false,
                            actionText = when {
                                shizukuConnected && !shizukuPermGranted -> "Authorize"
                                !shizukuConnected -> "Set up"
                                else -> "Active"
                            },
                            onClick = when {
                                shizukuConnected && !shizukuPermGranted -> onRequestShizukuPermission
                                !shizukuOk -> onOpenShizukuManager
                                else -> onOpenShizukuManager
                            },
                        )
                    }
                }
            }
        }

        }
        if (page == "gestures") {
        // =======================================================================
        // 4. GESTURES & CONTROLS
        // =======================================================================
        SectionHeader(
            title = "Gestures & Controls",
            badge = splitGestureMode.label,
        )

        Surface(
            // Same card style as the settings home (raised, no outline).
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Primary Layout Mode Header & 2-Card Mode Selector (Together vs Separate)
                val isTogether = splitGestureMode.isTogether

                Text(
                    text = "Panel Layout Mode",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Card 1: Together (Combined)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isTogether) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = if (isTogether) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                        else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                haptics?.sheetDetent()
                                onSplitGestureModeChange(SplitGestureMode.TOGETHER)
                            },
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Layers,
                                    contentDescription = null,
                                    tint = if (isTogether) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp),
                                )
                                if (isTogether) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("✓", color = MaterialTheme.colorScheme.onPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text(
                                text = "Together",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                                color = if (isTogether) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "One UI unified feed. Compact QS tiles on top, notifications below. Drag down expands QS.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Card 2: Separate (Split)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (!isTogether) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = if (!isTogether) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                        else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                haptics?.sheetDetent()
                                if (isTogether) {
                                    onSplitGestureModeChange(SplitGestureMode.SEPARATE_70_30)
                                }
                            },
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DashboardCustomize,
                                    contentDescription = null,
                                    tint = if (!isTogether) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp),
                                )
                                if (!isTogether) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("✓", color = MaterialTheme.colorScheme.onPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text(
                                text = "Separate",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                                color = if (!isTogether) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Open panels independently from top right or left. Swipe horizontally between pages.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (isTogether) {
                    // Together Mode Gesture Guide
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwipeDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Together Gestures (Swipe Down Anywhere)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(
                                text = "• Swiping down anywhere along status bar opens the combined panel.\n" +
                                    "• Pulling down on compact Quick Settings tiles expands full Quick Settings.\n" +
                                    "• Swiping up when QS is expanded smoothly collapses it back to compact.\n" +
                                    "• Swiping up on notifications or bottom handle dismisses the shade.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 18.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    // Split status bar visual guide
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Status Bar Pull Split",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            Text(
                                text = splitGestureMode.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    // Dynamic visual split diagram
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    ) {
                        when (splitGestureMode) {
                            SplitGestureMode.ALWAYS_NOTIFICATIONS -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.70f))
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SwipeDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Entire Status Bar: Notifications & Full Shade",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                            SplitGestureMode.ALWAYS_QUICK_SETTINGS -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.70f))
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SwipeDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Entire Status Bar: Quick Settings Expanded",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.tertiary,
                                        )
                                    }
                                }
                            }
                            SplitGestureMode.SEPARATE_30_70 -> {
                                Box(
                                    modifier = Modifier
                                        .weight(0.30f)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f))
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "QS (30%)",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.tertiary,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(0.70f)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                                        .padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text(
                                        text = "Notifications (Right 70%)",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            SplitGestureMode.SEPARATE_50_50 -> {
                                Box(
                                    modifier = Modifier
                                        .weight(0.50f)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Notifications (50%)",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(0.50f)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f))
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Quick Settings (50%)",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.tertiary,
                                    )
                                }
                            }
                            SplitGestureMode.SEPARATE_70_30, SplitGestureMode.TOGETHER -> {
                                Box(
                                    modifier = Modifier
                                        .weight(0.70f)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                                        .padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text(
                                        text = "Notifications (Left 70%)",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(0.30f)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f))
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "QS (30%)",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.tertiary,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = splitGestureMode.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    // Selectable Split Presets
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SplitGestureMode.entries.filter { !it.isTogether }.forEach { mode ->
                            val isSelected = splitGestureMode == mode
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSplitGestureModeChange(mode) },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 13.sp,
                                            ),
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = mode.subtitle,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "✓",
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // Bottom Panel Switcher Pill Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val next = !showPanelSwitcherPill
                            if (next) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onShowPanelSwitcherPillChange(next)
                        }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bottom Panel Switcher Pill",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = "Display accessible dock pill at the bottom to switch between Notifications and Quick Settings (swipe gestures are always active)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = showPanelSwitcherPill,
                        onCheckedChange = { enabled ->
                            if (enabled) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onShowPanelSwitcherPillChange(enabled)
                        },
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // Haptic feedback info row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Vibration,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tactile Haptic Feedback",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = "Mechanical clock tick feedback on crossing pull threshold",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    ) {
                        Text(
                            text = "Active",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // Block system shade toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val next = !blockSystemShade
                            if (next) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onBlockSystemShadeChange(next)
                        }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Block native system shade",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = when {
                                !shizukuOk && blockSystemShade -> "Panel suppression will enforce as soon as Shizuku connects"
                                !shizukuOk -> "Requires Shizuku connection to enforce native panel suppression"
                                blockSystemShade -> "On: no system pull-down at all. Android also hides its own notification pop-ups while this is on, so Luma shows its own"
                                else -> "Off: your phone's own notification pop-ups work. A swipe from the top may briefly show the system pull-down before Luma takes over"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = blockSystemShade,
                        onCheckedChange = { enabled ->
                            if (enabled) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onBlockSystemShadeChange(enabled)
                        },
                        enabled = true,
                    )
                }
            }
        }

        }
        if (page == "appearance") {
        // =======================================================================
        // 5. APPEARANCE & THEMING
        // =======================================================================
        SectionHeader(title = "Appearance")

        Surface(
            // Same card style as the settings home (raised, no outline).
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Live Interactive Appearance Studio Canvas
                val activeAccent = if (selectedAccentColor == AccentColor.MONET || selectedAccentColor.hex == 0L) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color(selectedAccentColor.hex)
                }
                val previewShapeScheme = remember(selectedTheme, tileShape) {
                    com.supershade.ui.theme.ShadeShapeScheme.forTheme(selectedTheme, tileShape)
                }
                val previewTileShape = previewShapeScheme.tile

                var previewWifiActive by remember { mutableStateOf(true) }
                var previewBtActive by remember { mutableStateOf(true) }
                var previewSoundActive by remember { mutableStateOf(false) }
                var previewTorchActive by remember { mutableStateOf(false) }
                var previewPortraitActive by remember { mutableStateOf(false) }
                var previewDarkModeActive by remember { mutableStateOf(true) }
                var previewBrightnessFraction by remember { mutableFloatStateOf(0.72f) }
                var previewVolumeFraction by remember { mutableFloatStateOf(0.55f) }
                var previewUse24Hour by remember { mutableStateOf(false) }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = when {
                        backdropOpacity >= 0.99f -> if (darkThemeMode == DarkThemeMode.AMOLED) Color(0xFF000000) else MaterialTheme.colorScheme.surface
                        darkThemeMode == DarkThemeMode.AMOLED -> Color(0xFF05070A).copy(alpha = backdropOpacity)
                        else -> MaterialTheme.colorScheme.surface.copy(alpha = backdropOpacity)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        brush = if (backdropTheme == BackdropTheme.LIQUID_GLASS) {
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.60f),
                                    activeAccent.copy(alpha = 0.40f),
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f),
                                ),
                                start = Offset.Zero,
                                end = Offset(300f, 300f),
                            )
                        } else {
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f),
                                )
                            )
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(264.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (backdropTheme == BackdropTheme.LIQUID_GLASS) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.15f),
                                                Color.White.copy(alpha = 0.04f),
                                                Color.Transparent,
                                                activeAccent.copy(alpha = 0.09f),
                                                Color.Transparent,
                                            ),
                                            start = Offset.Zero,
                                            end = Offset(400f, 600f),
                                        )
                                    )
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            // Mini status header with real controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (previewUse24Hour) "21:41" else "9:41",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            haptics?.lightTap()
                                            previewUse24Hour = !previewUse24Hour
                                        },
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Wifi,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = if (previewWifiActive) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Battery5Bar,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(11.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    )
                                    Icon(
                                        imageVector = Icons.Default.SettingsIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(11.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    )
                                    Icon(
                                        imageVector = Icons.Default.PowerSettingsNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(11.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = activeAccent.copy(alpha = 0.20f),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                haptics?.sliderTick()
                                                val nextTheme = when (selectedTheme) {
                                                    is ShadeTheme.OneUI -> ShadeTheme.Pixel
                                                    is ShadeTheme.Pixel -> ShadeTheme.PureMaterial
                                                    is ShadeTheme.PureMaterial -> ShadeTheme.Nothing
                                                    is ShadeTheme.Nothing -> ShadeTheme.Cyberpunk
                                                    is ShadeTheme.Cyberpunk -> ShadeTheme.Glass
                                                    is ShadeTheme.Glass -> ShadeTheme.OneUI
                                                }
                                                onThemeChange(nextTheme)
                                            },
                                    ) {
                                        Text(
                                            text = when (selectedTheme) {
                                                is ShadeTheme.OneUI -> "One UI 9 ↻"
                                                is ShadeTheme.Pixel -> "Pixel ↻"
                                                is ShadeTheme.PureMaterial -> "Material ↻"
                                                is ShadeTheme.Nothing -> "Nothing ↻"
                                                is ShadeTheme.Cyberpunk -> "Cyberpunk ↻"
                                                is ShadeTheme.Glass -> "Glass ↻"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                                            color = activeAccent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }

                            // Theme-Specific Layout Preview
                            when (selectedTheme) {
                                is ShadeTheme.OneUI -> {
                                    // One UI: Top 2 Connectivity Cards (Wi-Fi, Bluetooth) with Chevrons
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Surface(
                                            shape = previewTileShape,
                                            color = if (previewWifiActive) activeAccent else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clickable {
                                                    if (!previewWifiActive) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                                                    previewWifiActive = !previewWifiActive
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (previewWifiActive) Color.White.copy(alpha = 0.22f)
                                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Wifi,
                                                        contentDescription = null,
                                                        tint = if (previewWifiActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Wi-Fi",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                        color = if (previewWifiActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                    )
                                                    Text(
                                                        text = if (previewWifiActive) "Connected" else "Off",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 8.sp),
                                                        color = (if (previewWifiActive) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.7f),
                                                        maxLines = 1,
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Default.ChevronRight,
                                                    contentDescription = null,
                                                    tint = (if (previewWifiActive) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.6f),
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = previewTileShape,
                                            color = if (previewBtActive) activeAccent else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clickable {
                                                    if (!previewBtActive) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                                                    previewBtActive = !previewBtActive
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (previewBtActive) Color.White.copy(alpha = 0.22f)
                                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Bluetooth,
                                                        contentDescription = null,
                                                        tint = if (previewBtActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Bluetooth",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                        color = if (previewBtActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                    )
                                                    Text(
                                                        text = if (previewBtActive) "Active" else "Off",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 8.sp),
                                                        color = (if (previewBtActive) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.7f),
                                                        maxLines = 1,
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Default.ChevronRight,
                                                    contentDescription = null,
                                                    tint = (if (previewBtActive) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.6f),
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            }
                                        }
                                    }

                                    // One UI: 4 Quick Toggles Row (Sound, Torch, Rotate, Dark)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        val toggles = listOf(
                                            MiniToggleItem(
                                                icon = Icons.AutoMirrored.Filled.VolumeUp,
                                                label = "Sound",
                                                active = previewSoundActive,
                                                onToggle = {
                                                    if (!previewSoundActive) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                                                    previewSoundActive = !previewSoundActive
                                                },
                                            ),
                                            MiniToggleItem(
                                                icon = Icons.Default.FlashOn,
                                                label = "Torch",
                                                active = previewTorchActive,
                                                onToggle = {
                                                    if (!previewTorchActive) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                                                    previewTorchActive = !previewTorchActive
                                                },
                                            ),
                                            MiniToggleItem(
                                                icon = Icons.Default.ScreenLockPortrait,
                                                label = "Rotate",
                                                active = previewPortraitActive,
                                                onToggle = {
                                                    if (!previewPortraitActive) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                                                    previewPortraitActive = !previewPortraitActive
                                                },
                                            ),
                                            MiniToggleItem(
                                                icon = Icons.Default.DarkMode,
                                                label = "Dark",
                                                active = previewDarkModeActive,
                                                onToggle = {
                                                    if (!previewDarkModeActive) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                                                    previewDarkModeActive = !previewDarkModeActive
                                                },
                                            ),
                                        )
                                        toggles.forEach { item ->
                                            Surface(
                                                shape = previewTileShape,
                                                color = if (item.active) activeAccent else MaterialTheme.colorScheme.surfaceContainerHighest,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(36.dp)
                                                    .clickable { item.onToggle() },
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxSize(),
                                                    verticalArrangement = Arrangement.Center,
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                ) {
                                                    Icon(
                                                        imageVector = item.icon,
                                                        contentDescription = null,
                                                        tint = if (item.active) Color.White else MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    Text(
                                                        text = item.label,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = if (item.active) FontWeight.Bold else FontWeight.Normal),
                                                        color = if (item.active) Color.White else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // One UI: Dual Sliders (Brightness with 'A' badge + Volume)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        // Brightness Slider
                                        Surface(
                                            shape = previewShapeScheme.slider,
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(26.dp)
                                                .pointerInput(Unit) {
                                                    detectTapGestures { offset ->
                                                        haptics?.sliderTick()
                                                        previewBrightnessFraction = (offset.x / size.width).coerceIn(0.08f, 1.0f)
                                                    }
                                                }
                                                .pointerInput(Unit) {
                                                    detectHorizontalDragGestures { change, _ ->
                                                        change.consume()
                                                        val newFrac = (change.position.x / size.width).coerceIn(0.08f, 1.0f)
                                                        if ((previewBrightnessFraction * 12).roundToInt() != (newFrac * 12).roundToInt()) {
                                                            haptics?.sliderTick()
                                                        }
                                                        previewBrightnessFraction = newFrac
                                                    }
                                                },
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxHeight()
                                                        .fillMaxWidth(previewBrightnessFraction)
                                                        .background(
                                                            Brush.horizontalGradient(
                                                                listOf(Color(0xFFF57C00), Color(0xFFFF9800), Color(0xFFFFCA28))
                                                            )
                                                        )
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.BrightnessMedium,
                                                        contentDescription = null,
                                                        tint = if (previewBrightnessFraction > 0.20f) Color.White else MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.size(12.dp),
                                                    )
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Text(
                                                            text = "${(previewBrightnessFraction * 100).roundToInt()}%",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                                            color = if (previewBrightnessFraction > 0.80f) Color.White else MaterialTheme.colorScheme.onSurface,
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .size(width = 13.dp, height = 12.dp)
                                                                .clip(RoundedCornerShape(3.dp))
                                                                .background(Color.White.copy(alpha = 0.25f)),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            Text("A", style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Black), color = Color.White)
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Volume Slider
                                        Surface(
                                            shape = previewShapeScheme.slider,
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(26.dp)
                                                .pointerInput(Unit) {
                                                    detectTapGestures { offset ->
                                                        haptics?.sliderTick()
                                                        previewVolumeFraction = (offset.x / size.width).coerceIn(0.08f, 1.0f)
                                                    }
                                                }
                                                .pointerInput(Unit) {
                                                    detectHorizontalDragGestures { change, _ ->
                                                        change.consume()
                                                        val newFrac = (change.position.x / size.width).coerceIn(0.08f, 1.0f)
                                                        if ((previewVolumeFraction * 12).roundToInt() != (newFrac * 12).roundToInt()) {
                                                            haptics?.sliderTick()
                                                        }
                                                        previewVolumeFraction = newFrac
                                                    }
                                                },
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxHeight()
                                                        .fillMaxWidth(previewVolumeFraction)
                                                        .background(
                                                            Brush.horizontalGradient(
                                                                listOf(Color(0xFF1976D2), Color(0xFF2196F3), Color(0xFF64B5F6))
                                                            )
                                                        )
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                        contentDescription = null,
                                                        tint = if (previewVolumeFraction > 0.20f) Color.White else MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.size(12.dp),
                                                    )
                                                    Text(
                                                        text = "${(previewVolumeFraction * 100).roundToInt()}%",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                                        color = if (previewVolumeFraction > 0.80f) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // One UI: Mini Notification Card
                                    Surface(
                                        shape = previewShapeScheme.card,
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth().height(42.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(activeAccent.copy(alpha = 0.20f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Notifications,
                                                    contentDescription = null,
                                                    tint = activeAccent,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text("Messages", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold))
                                                    Text("• 2m", style = MaterialTheme.typography.bodySmall.copy(fontSize = 8.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Text(
                                                    "Alex: The new shade layout looks authentic!",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 8.5.sp),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }

                                is ShadeTheme.Pixel -> {
                                    // Pixel 2-column wide stadium pills (Internet, BT, Torch, DND)
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            // Pill 1: Internet
                                            Surface(
                                                shape = previewTileShape,
                                                color = if (previewWifiActive) activeAccent else MaterialTheme.colorScheme.surfaceContainerHighest,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(38.dp)
                                                    .clickable {
                                                        if (!previewWifiActive) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                                                        previewWifiActive = !previewWifiActive
                                                    },
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clip(CircleShape)
                                                            .background(if (previewWifiActive) Color.White.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceContainerHigh),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(Icons.Default.Wifi, contentDescription = null, tint = if (previewWifiActive) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(13.dp))
                                                    }
                                                    Column {
                                                        Text("Internet", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold), color = if (previewWifiActive) Color.White else MaterialTheme.colorScheme.onSurface)
                                                        Text(if (previewWifiActive) "Connected" else "Off", style = MaterialTheme.typography.bodySmall.copy(fontSize = 7.5.sp), color = (if (previewWifiActive) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.7f))
                                                    }
                                                }
                                            }
                                            // Pill 2: Bluetooth
                                            Surface(
                                                shape = previewTileShape,
                                                color = if (previewBtActive) activeAccent else MaterialTheme.colorScheme.surfaceContainerHighest,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(38.dp)
                                                    .clickable {
                                                        if (!previewBtActive) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                                                        previewBtActive = !previewBtActive
                                                    },
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clip(CircleShape)
                                                            .background(if (previewBtActive) Color.White.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceContainerHigh),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(Icons.Default.Bluetooth, contentDescription = null, tint = if (previewBtActive) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(13.dp))
                                                    }
                                                    Column {
                                                        Text("Bluetooth", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold), color = if (previewBtActive) Color.White else MaterialTheme.colorScheme.onSurface)
                                                        Text(if (previewBtActive) "Active" else "Off", style = MaterialTheme.typography.bodySmall.copy(fontSize = 7.5.sp), color = (if (previewBtActive) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.7f))
                                                    }
                                                }
                                            }
                                        }

                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            // Pill 3: Flashlight
                                            Surface(
                                                shape = previewTileShape,
                                                color = if (previewTorchActive) activeAccent else MaterialTheme.colorScheme.surfaceContainerHighest,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(38.dp)
                                                    .clickable {
                                                        if (!previewTorchActive) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                                                        previewTorchActive = !previewTorchActive
                                                    },
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clip(CircleShape)
                                                            .background(if (previewTorchActive) Color.White.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceContainerHigh),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(Icons.Default.FlashOn, contentDescription = null, tint = if (previewTorchActive) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(13.dp))
                                                    }
                                                    Column {
                                                        Text("Flashlight", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold), color = if (previewTorchActive) Color.White else MaterialTheme.colorScheme.onSurface)
                                                        Text(if (previewTorchActive) "On" else "Off", style = MaterialTheme.typography.bodySmall.copy(fontSize = 7.5.sp), color = (if (previewTorchActive) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.7f))
                                                    }
                                                }
                                            }
                                            // Pill 4: DND
                                            Surface(
                                                shape = previewTileShape,
                                                color = if (previewSoundActive) activeAccent else MaterialTheme.colorScheme.surfaceContainerHighest,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(38.dp)
                                                    .clickable {
                                                        if (!previewSoundActive) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                                                        previewSoundActive = !previewSoundActive
                                                    },
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clip(CircleShape)
                                                            .background(if (previewSoundActive) Color.White.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceContainerHigh),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(Icons.Default.DoNotDisturb, contentDescription = null, tint = if (previewSoundActive) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(13.dp))
                                                    }
                                                    Column {
                                                        Text("Do Not Disturb", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold), color = if (previewSoundActive) Color.White else MaterialTheme.colorScheme.onSurface)
                                                        Text(if (previewSoundActive) "Active" else "Off", style = MaterialTheme.typography.bodySmall.copy(fontSize = 7.5.sp), color = (if (previewSoundActive) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.7f))
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Pixel Brightness Slider: Thick pill with Sun embedded
                                    Surface(
                                        shape = previewShapeScheme.slider,
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(26.dp)
                                            .pointerInput(Unit) {
                                                detectTapGestures { offset ->
                                                    haptics?.sliderTick()
                                                    previewBrightnessFraction = (offset.x / size.width).coerceIn(0.08f, 1.0f)
                                                }
                                            }
                                            .pointerInput(Unit) {
                                                detectHorizontalDragGestures { change, _ ->
                                                    change.consume()
                                                    val newFrac = (change.position.x / size.width).coerceIn(0.08f, 1.0f)
                                                    if ((previewBrightnessFraction * 12).roundToInt() != (newFrac * 12).roundToInt()) {
                                                        haptics?.sliderTick()
                                                    }
                                                    previewBrightnessFraction = newFrac
                                                }
                                            },
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .fillMaxWidth(previewBrightnessFraction)
                                                    .background(activeAccent)
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.BrightnessMedium,
                                                    contentDescription = null,
                                                    tint = if (previewBrightnessFraction > 0.15f) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Text(
                                                    text = "${(previewBrightnessFraction * 100).roundToInt()}%",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                    color = if (previewBrightnessFraction > 0.85f) Color.White else MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                    }

                                    // Pixel Notification Card
                                    Surface(
                                        shape = previewShapeScheme.card,
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth().height(40.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(activeAccent.copy(alpha = 0.20f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(Icons.Default.Notifications, contentDescription = null, tint = activeAccent, modifier = Modifier.size(13.dp))
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Calendar • In 15m", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold))
                                                Text("Design Review: Material 3 Expressive", style = MaterialTheme.typography.bodySmall.copy(fontSize = 8.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                            }
                                        }
                                    }
                                }

                                is ShadeTheme.Nothing -> {
                                    // Nothing OS 3.0: High-contrast monochrome cards with red glyph dot
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Surface(
                                            shape = previewTileShape,
                                            color = if (previewWifiActive) Color.White else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            border = if (!previewWifiActive) BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)) else null,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clickable {
                                                    if (!previewWifiActive) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                                                    previewWifiActive = !previewWifiActive
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFD71920)))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("WI-FI", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp), color = if (previewWifiActive) Color.Black else Color.White)
                                                    Text(if (previewWifiActive) "CONNECTED" else "OFF", style = MaterialTheme.typography.bodySmall.copy(fontSize = 8.sp), color = if (previewWifiActive) Color.Black.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.5f))
                                                }
                                            }
                                        }

                                        Surface(
                                            shape = previewTileShape,
                                            color = if (previewBtActive) Color.White else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            border = if (!previewBtActive) BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)) else null,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clickable {
                                                    if (!previewBtActive) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                                                    previewBtActive = !previewBtActive
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(if (previewBtActive) Color(0xFFD71920) else Color.Gray))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("BLUETOOTH", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp), color = if (previewBtActive) Color.Black else Color.White)
                                                    Text(if (previewBtActive) "ACTIVE" else "OFF", style = MaterialTheme.typography.bodySmall.copy(fontSize = 8.sp), color = if (previewBtActive) Color.Black.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.5f))
                                                }
                                            }
                                        }
                                    }

                                    // Nothing 4 toggles row
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val nothingToggles = listOf("TORCH" to previewTorchActive, "SOUND" to previewSoundActive, "ROTATE" to previewPortraitActive, "DARK" to previewDarkModeActive)
                                        nothingToggles.forEach { (lbl, act) ->
                                            Surface(
                                                shape = previewTileShape,
                                                color = if (act) Color.White else MaterialTheme.colorScheme.surfaceContainerHighest,
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                                                modifier = Modifier.weight(1f).height(34.dp),
                                            ) {
                                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                    Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold), color = if (act) Color.Black else Color.White)
                                                }
                                            }
                                        }
                                    }

                                    // Nothing Slider
                                    Surface(
                                        shape = previewShapeScheme.slider,
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                                        modifier = Modifier.fillMaxWidth().height(26.dp),
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(previewBrightnessFraction).background(Color.White))
                                            Row(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                                Icon(Icons.Default.BrightnessMedium, contentDescription = null, tint = if (previewBrightnessFraction > 0.15f) Color.Black else Color.White, modifier = Modifier.size(13.dp))
                                                Text("${(previewBrightnessFraction * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp), color = if (previewBrightnessFraction > 0.85f) Color.Black else Color.White)
                                            }
                                        }
                                    }

                                    // Nothing Notification
                                    Surface(
                                        shape = previewShapeScheme.card,
                                        color = Color.Black.copy(alpha = 0.7f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                                        modifier = Modifier.fillMaxWidth().height(40.dp),
                                    ) {
                                        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFD71920)))
                                            Column {
                                                Text("NOTHING OS • GLYPH READY", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp), color = Color.White)
                                                Text("Monochrome minimal interface active", style = MaterialTheme.typography.bodySmall.copy(fontSize = 7.5.sp), color = Color.Gray)
                                            }
                                        }
                                    }
                                }

                                is ShadeTheme.Cyberpunk -> {
                                    // Cyberpunk HUD: Chamfered cards with neon cyan/magenta telemetry
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Surface(
                                            shape = previewTileShape,
                                            color = if (previewWifiActive) Color(0xFF00F0FF).copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            border = BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = if (previewWifiActive) 0.85f else 0.35f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clickable {
                                                    if (!previewWifiActive) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                                                    previewWifiActive = !previewWifiActive
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(Icons.Default.Wifi, contentDescription = null, tint = Color(0xFF00F0FF), modifier = Modifier.size(14.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("[WIFI.NET]", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold), color = Color(0xFF00F0FF))
                                                    Text(if (previewWifiActive) "// ACTIVE" else "// OFFLINE", style = MaterialTheme.typography.bodySmall.copy(fontSize = 8.sp, fontFamily = FontFamily.Monospace), color = Color.White.copy(alpha = 0.7f))
                                                }
                                            }
                                        }

                                        Surface(
                                            shape = previewTileShape,
                                            color = if (previewBtActive) Color(0xFFFF0055).copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            border = BorderStroke(1.dp, Color(0xFFFF0055).copy(alpha = if (previewBtActive) 0.85f else 0.35f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clickable {
                                                    if (!previewBtActive) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                                                    previewBtActive = !previewBtActive
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(Icons.Default.Bluetooth, contentDescription = null, tint = Color(0xFFFF0055), modifier = Modifier.size(14.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("[BT.LINK]", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold), color = Color(0xFFFF0055))
                                                    Text(if (previewBtActive) "// PAIRED" else "// STANDBY", style = MaterialTheme.typography.bodySmall.copy(fontSize = 8.sp, fontFamily = FontFamily.Monospace), color = Color.White.copy(alpha = 0.7f))
                                                }
                                            }
                                        }
                                    }

                                    // Cyberpunk Toggles Row
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val cyberToggles = listOf("[TORCH]" to Color(0xFF00F0FF), "[SOUND]" to Color(0xFFFF0055), "[ROT]" to Color(0xFF00F0FF), "[DARK]" to Color(0xFFFF0055))
                                        cyberToggles.forEach { (tag, clr) ->
                                            Surface(
                                                shape = previewTileShape,
                                                color = clr.copy(alpha = 0.15f),
                                                border = BorderStroke(1.dp, clr.copy(alpha = 0.5f)),
                                                modifier = Modifier.weight(1f).height(34.dp),
                                            ) {
                                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                    Text(tag, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold), color = clr)
                                                }
                                            }
                                        }
                                    }

                                    // Cyberpunk Neon Slider
                                    Surface(
                                        shape = previewShapeScheme.slider,
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                                        border = BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.40f)),
                                        modifier = Modifier.fillMaxWidth().height(26.dp),
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(previewBrightnessFraction).background(Brush.horizontalGradient(listOf(Color(0xFF00F0FF), Color(0xFFFF0055)))))
                                            Row(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                                Icon(Icons.Default.BrightnessMedium, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                                Text("LUM // ${(previewBrightnessFraction * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold), color = Color.White)
                                            }
                                        }
                                    }

                                    // Cyberpunk Notification
                                    Surface(
                                        shape = previewShapeScheme.card,
                                        color = Color(0xFF0A0E17),
                                        border = BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.60f)),
                                        modifier = Modifier.fillMaxWidth().height(40.dp),
                                    ) {
                                        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("[SYS.MSG // 01]", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold), color = Color(0xFF00F0FF))
                                            Text("Telemetry nominal. Shield 100%.", style = MaterialTheme.typography.bodySmall.copy(fontSize = 8.sp, fontFamily = FontFamily.Monospace), color = Color.White.copy(alpha = 0.8f))
                                        }
                                    }
                                }

                                else -> {
                                    // Pure Material 3: 4 Toggles + Dual Sliders + M3 Notification Card
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val m3Toggles = listOf(
                                            Triple(Icons.Default.Wifi, "Wi-Fi", previewWifiActive),
                                            Triple(Icons.Default.Bluetooth, "BT", previewBtActive),
                                            Triple(Icons.AutoMirrored.Filled.VolumeUp, "Sound", previewSoundActive),
                                            Triple(Icons.Default.FlashOn, "Torch", previewTorchActive),
                                        )
                                        m3Toggles.forEach { (icon, label, active) ->
                                            Surface(
                                                shape = previewTileShape,
                                                color = if (active) activeAccent else MaterialTheme.colorScheme.surfaceContainerHighest,
                                                modifier = Modifier.weight(1f).height(42.dp),
                                            ) {
                                                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Icon(icon, contentDescription = null, tint = if (active) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(15.dp))
                                                    Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = if (active) Color.White else MaterialTheme.colorScheme.onSurface)
                                                }
                                            }
                                        }
                                    }

                                    // M3 Brightness Slider
                                    Surface(
                                        shape = previewShapeScheme.slider,
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                                        modifier = Modifier.fillMaxWidth().height(26.dp),
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(previewBrightnessFraction).background(activeAccent))
                                            Row(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                                Icon(Icons.Default.BrightnessMedium, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                                Text("${(previewBrightnessFraction * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                                            }
                                        }
                                    }

                                    // M3 Notification Card
                                    Surface(
                                        shape = previewShapeScheme.card,
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth().height(42.dp),
                                    ) {
                                        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Default.Notifications, contentDescription = null, tint = activeAccent, modifier = Modifier.size(15.dp))
                                            Column {
                                                Text("Material You • Expressive", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold))
                                                Text("Dynamic color palette matching system wallpaper", style = MaterialTheme.typography.bodySmall.copy(fontSize = 8.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // Shade Style
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Shade Style & OS Design",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    val themes = listOf(
                        ShadeTheme.OneUI,
                        ShadeTheme.Pixel,
                        ShadeTheme.PureMaterial,
                        ShadeTheme.Nothing,
                        ShadeTheme.Cyberpunk,
                        ShadeTheme.Glass,
                    )
                    val labels = listOf("One UI 8", "Pixel", "Material", "Nothing", "Cyberpunk", "Glass")
                    // Chips wrap onto a second line instead of clipping long names.
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        themes.forEachIndexed { index, theme ->
                            val selected = selectedTheme == theme
                            androidx.compose.material3.FilterChip(
                                selected = selected,
                                onClick = { onThemeChange(theme) },
                                label = {
                                    Text(
                                        text = labels[index],
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // Dark Theme Mode
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Theme Mode",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    val darkModes = listOf(
                        DarkThemeMode.SYSTEM to "System",
                        DarkThemeMode.DARK to "Dark",
                        DarkThemeMode.LIGHT to "Light",
                        DarkThemeMode.AMOLED to "AMOLED",
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        darkModes.forEachIndexed { index, (mode, label) ->
                            SegmentedButton(
                                selected = darkThemeMode == mode,
                                onClick = { onDarkModeChange(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index, darkModes.size),
                                icon = {},
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // Glass & Backdrop Theme
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Glass & Backdrop Theme",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            ) {
                                Text(
                                    text = backdropTheme.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            ) {
                                Text(
                                    text = "${(backdropOpacity * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = backdropTheme.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    // Is the system's window blur actually on right now? (Battery Saver and some
                    // accessibility settings turn it off for every app.)
                    val windowBlurOn = remember(backdropTheme, backdropOpacity) {
                        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && runCatching {
                            context.getSystemService(android.view.WindowManager::class.java)?.isCrossWindowBlurEnabled == true
                        }.getOrDefault(false)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (windowBlurOn) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(
                            text = if (windowBlurOn) "Window blur is on — styles blur what's behind the shade"
                                else "Android has window blur turned off right now (Battery Saver or Reduce transparency), " +
                                    "so the shade can't blur what's behind it. Styles still differ in tint.",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (windowBlurOn) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    val backdropOptions = listOf(
                        BackdropTheme.FROSTED_GLASS,
                        BackdropTheme.LIQUID_GLASS,
                        BackdropTheme.BLURRY,
                        BackdropTheme.OPAQUE,
                        BackdropTheme.TRANSPARENT,
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        backdropOptions.forEachIndexed { index, option ->
                            SegmentedButton(
                                selected = backdropTheme == option,
                                onClick = { onBackdropThemeChange(option) },
                                shape = SegmentedButtonDefaults.itemShape(index, backdropOptions.size),
                                icon = {},
                            ) {
                                Text(
                                    text = when (option) {
                                        BackdropTheme.FROSTED_GLASS -> "Frosted"
                                        BackdropTheme.LIQUID_GLASS -> "Liquid"
                                        BackdropTheme.BLURRY -> "Blurry"
                                        BackdropTheme.OPAQUE -> "Opaque"
                                        BackdropTheme.TRANSPARENT -> "Clear"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // Expressive Transparency Slider
                    var isDraggingSlider by remember { mutableStateOf(false) }
                    var liveSliderValue by remember(backdropOpacity) { mutableFloatStateOf(backdropOpacity) }
                    val currentDisplayOpacity = if (isDraggingSlider) liveSliderValue else backdropOpacity

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Opacity,
                            contentDescription = "Transparency",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Slider(
                            value = currentDisplayOpacity,
                            onValueChange = { newValue ->
                                isDraggingSlider = true
                                val lastStep = (liveSliderValue * 20).roundToInt()
                                val newStep = (newValue * 20).roundToInt()
                                if (lastStep != newStep) {
                                    haptics?.sliderTick()
                                }
                                liveSliderValue = newValue
                                onBackdropOpacityChange(newValue)
                            },
                            onValueChangeFinished = {
                                isDraggingSlider = false
                                onBackdropOpacityChange(liveSliderValue)
                            },
                            valueRange = 0.20f..1.00f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            ),
                        )
                        Text(
                            text = "${(currentDisplayOpacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(38.dp),
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // Color Palette
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Accent Color Palette",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AccentColor.entries.forEach { accent ->
                            ColorPaletteSwatch(
                                accent = accent,
                                isSelected = selectedAccentColor == accent,
                                onClick = { onAccentColorChange(accent) },
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = selectedAccentColor == AccentColor.MONET || selectedTheme is ShadeTheme.Pixel || selectedTheme is ShadeTheme.Nothing || selectedTheme is ShadeTheme.Cyberpunk,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Wallpaper Monet Strength",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(
                                    text = "${(monetAccentStrength * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(
                                text = "Blends Android wallpaper extraction into quick tiles and system surface cards",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Slider(
                                value = monetAccentStrength,
                                onValueChange = { newVal ->
                                    haptics?.sliderTick()
                                    onMonetAccentStrengthChange(newVal)
                                },
                                valueRange = 0f..1f,
                                steps = 19,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // Card Borders & Outlines
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Card Border Stroke",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = "Outline thickness around shade cards, sliders, and tiles",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        CardBorderWidth.entries.forEachIndexed { index, width ->
                            SegmentedButton(
                                selected = cardBorderWidth == width,
                                onClick = {
                                    haptics?.sliderTick()
                                    onCardBorderWidthChange(width)
                                },
                                shape = SegmentedButtonDefaults.itemShape(index, CardBorderWidth.entries.size),
                                icon = {},
                            ) {
                                Text(
                                    text = width.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                )
                            }
                        }
                    }
                }
            }
        }

        }
        if (page == "tiles") {
        // =======================================================================
        // 6. QUICK TILES & GRID CUSTOMIZATION
        // =======================================================================
        SectionHeader(
            title = "Quick Tiles & Grid",
            badge = "${tileShape.label} • ${tileColumns.count} cols",
        )

        Surface(
            // Same card style as the settings home (raised, no outline).
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Tile Shape Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tile Shape & Rounding",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = "Select your preferred quick tile contour and corner radius",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TileShape.entries.forEach { shape ->
                            val isSelected = tileShape == shape
                            val previewCorner = when (shape) {
                                TileShape.SQUIRCLE -> RoundedCornerShape(22.dp)
                                TileShape.ROUNDED -> RoundedCornerShape(16.dp)
                                TileShape.CIRCLE -> CircleShape
                                TileShape.PILL -> RoundedCornerShape(28.dp)
                                TileShape.SOFT -> RoundedCornerShape(12.dp)
                                TileShape.LEAF -> RoundedCornerShape(topStart = 24.dp, bottomEnd = 24.dp, topEnd = 8.dp, bottomStart = 8.dp)
                                TileShape.SHARP -> RoundedCornerShape(6.dp)
                                TileShape.CLOVER -> com.supershade.ui.theme.M3ExpressiveShapes.Clover4.toComposeShape()
                                TileShape.BURST -> com.supershade.ui.theme.M3ExpressiveShapes.SoftBurst8.toComposeShape()
                            }
                            Surface(
                                shape = previewCorner,
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f),
                                ),
                                modifier = Modifier
                                    .width(112.dp)
                                    .height(68.dp)
                                    .clickable { onTileShapeChange(shape) },
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Widgets,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary),
                                            )
                                        }
                                    }
                                    Text(
                                        text = shape.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 10.5.sp,
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // Tile Size & Touch Ergonomics
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tile Size & Height",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = when (tileSize) {
                            TileSize.COMPACT -> "Compact (58dp): Streamlined profile leaving extra space for notifications and media"
                            TileSize.COMFORTABLE -> "Tall & Spacious (84dp): Large touch targets and enhanced thumb readability"
                            else -> "Standard (72dp): Balanced One UI 8 height with clear icon, label & status"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val sizeOptions = listOf(
                        TileSize.COMPACT to "Compact 58dp",
                        TileSize.STANDARD to "Standard 72dp",
                        TileSize.COMFORTABLE to "Tall 84dp",
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        sizeOptions.forEachIndexed { index, (sizeOption, label) ->
                            SegmentedButton(
                                selected = tileSize == sizeOption,
                                onClick = { onTileSizeChange(sizeOption) },
                                shape = SegmentedButtonDefaults.itemShape(index, sizeOptions.size),
                                icon = {},
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // Grid Columns Density
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tile Grid Density",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = when (tileColumns) {
                            TileGridColumns.COMFORTABLE -> "3 Columns: Extra-large cards for comfortable thumb reach & readability"
                            TileGridColumns.COMPACT -> "5 Columns: Dense layout showing maximum toggles per row"
                            else -> "4 Columns: Standard balanced One UI 8 grid density"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val colsList = listOf(
                        TileGridColumns.COMFORTABLE to "3 Large",
                        TileGridColumns.STANDARD to "4 Standard",
                        TileGridColumns.COMPACT to "5 Dense",
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        colsList.forEachIndexed { index, (colOption, label) ->
                            SegmentedButton(
                                selected = tileColumns == colOption,
                                onClick = { onTileColumnsChange(colOption) },
                                shape = SegmentedButtonDefaults.itemShape(index, colsList.size),
                                icon = {},
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // Dual Connectivity Pills Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val next = !showWideCards
                            if (next) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onShowWideCardsChange(next)
                        }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Prominent Connectivity Pills",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = "Display dedicated top Wi-Fi & Bluetooth island cards in expanded Quick Settings",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = showWideCards,
                        onCheckedChange = { enabled ->
                            if (enabled) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onShowWideCardsChange(enabled)
                        },
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // Screen Record tile: show taps in recordings
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = shizukuOk) { onShowTapsWhileRecordingChange(!showTapsWhileRecording) }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Show Taps While Recording",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = if (shizukuOk) {
                                "When you record with the Screen Record tile, show a dot wherever you touch. Turned back off when recording stops."
                            } else {
                                "Needs Shizuku. Shows a dot wherever you touch while the Screen Record tile is recording."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = showTapsWhileRecording && shizukuOk,
                        enabled = shizukuOk,
                        onCheckedChange = { onShowTapsWhileRecordingChange(it) },
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // Device Control & Media Mode (One UI 8.5/9 style)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Device control & Media",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Text(
                                text = "When to show device/media output buttons",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DeviceControlMode.entries.forEach { mode ->
                            val isSelected = deviceControlMode == mode
                            Surface(
                                onClick = {
                                    haptics?.sliderTick()
                                    onDeviceControlModeChange(mode)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected)
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f)
                                else
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = if (isSelected)
                                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                else
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 10.sp,
                                    ),
                                    color = if (isSelected)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "💡 Tip: Customize, reorder, and add tiles directly in Luma Shade by tapping the edit pencil in the header.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        }
        if (page == "notifications") {
        // =======================================================================
        // 6. NOTIFICATIONS
        // =======================================================================
        SectionHeader(
            title = "Notifications",
            badge = notificationDensity.label.substringBefore(" ("),
        )

        Surface(
            // Same card style as the settings home (raised, no outline).
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Notification Density
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column {
                        Text(
                            text = "Notification Density",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = notificationDensity.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val densities = NotificationDensity.entries
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        densities.forEachIndexed { index, density ->
                            SegmentedButton(
                                selected = notificationDensity == density,
                                onClick = { onNotificationDensityChange(density) },
                                shape = SegmentedButtonDefaults.itemShape(index, densities.size),
                                icon = {},
                            ) {
                                Text(
                                    text = density.label.substringBefore(" ("),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // Classification Engine
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Classification Engine",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Text(
                                text = "Independent of active theme — choose how alerts are categorized & grouped",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        ) {
                            Text(
                                text = classificationMode.label.substringBefore(" ("),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClassificationMode.entries.forEach { mode ->
                            val isSelected = classificationMode == mode
                            Surface(
                                onClick = {
                                    haptics?.lightTap()
                                    onClassificationModeChange(mode)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected)
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else
                                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.40f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .border(
                                                2.dp,
                                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = mode.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // Show Category Filter Bar Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val next = !showCategoryBar
                            if (next) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onShowCategoryBarChange(next)
                        }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Category Filter Tabs",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = "Show horizontal category chips above the feed for instant filtering",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = showCategoryBar,
                        onCheckedChange = { enabled ->
                            if (enabled) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onShowCategoryBarChange(enabled)
                        },
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // App Category Overrides
                var showAddOverrideDialog by remember { mutableStateOf(false) }
                var expandedOverrides by remember { mutableStateOf(false) }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                haptics?.lightTap()
                                expandedOverrides = !expandedOverrides
                            }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Custom App Routing",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                                if (appCategoryOverrides.isNotEmpty()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = "${appCategoryOverrides.size}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Explicitly assign individual apps to specific categories",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = if (expandedOverrides) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    AnimatedVisibility(visible = expandedOverrides) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (appCategoryOverrides.isEmpty()) {
                                Text(
                                    text = "No custom app routing rules configured yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            } else {
                                appCategoryOverrides.forEach { (pkg, cat) ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = pkg,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "Routed to: ${cat.label}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    haptics?.lightTap()
                                                    onSetAppCategoryOverride(pkg, null)
                                                },
                                                modifier = Modifier.size(28.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove override",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                TextButton(
                                    onClick = {
                                        haptics?.lightTap()
                                        onClearAppCategoryOverrides()
                                    },
                                    modifier = Modifier.align(Alignment.End),
                                ) {
                                    Text("Clear All Rules", color = MaterialTheme.colorScheme.error)
                                }
                            }

                            FilledTonalButton(
                                onClick = {
                                    haptics?.lightTap()
                                    showAddOverrideDialog = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Custom App Route")
                            }
                        }
                    }
                }

                if (showAddOverrideDialog) {
                    var pkgInput by remember { mutableStateOf("") }
                    var selectedTargetCategory by remember { mutableStateOf(ShadeCategory.Messages) }

                    AlertDialog(
                        onDismissRequest = { showAddOverrideDialog = false },
                        title = { Text("Route App to Category") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedTextField(
                                    value = pkgInput,
                                    onValueChange = { pkgInput = it },
                                    label = { Text("Package Name (e.g. com.slack)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                Text("Select Destination Category:", style = MaterialTheme.typography.labelMedium)

                                val availableCats = remember {
                                    ShadeCategory.entries.filter { it != ShadeCategory.All }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    availableCats.forEach { cat ->
                                        val isCatSelected = selectedTargetCategory == cat
                                        Surface(
                                            onClick = { selectedTargetCategory = cat },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isCatSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                            border = if (isCatSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                        ) {
                                            Text(
                                                text = cat.label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isCatSelected) FontWeight.Bold else FontWeight.Normal),
                                                color = if (isCatSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    if (pkgInput.isNotBlank()) {
                                        onSetAppCategoryOverride(pkgInput.trim(), selectedTargetCategory)
                                        showAddOverrideDialog = false
                                    }
                                },
                                enabled = pkgInput.isNotBlank(),
                            ) {
                                Text("Add Route")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showAddOverrideDialog = false }) {
                                Text("Cancel")
                            }
                        },
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                // Sticky / Ongoing Notifications toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val next = !hideOngoingNotifications
                            if (next) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onHideOngoingNotificationsChange(next)
                        }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hide Sticky Notifications",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = "Hide persistent background and ongoing system notifications from the feed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = hideOngoingNotifications,
                        onCheckedChange = { enabled ->
                            if (enabled) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onHideOngoingNotificationsChange(enabled)
                        },
                    )
                }

                // One-time codes (Android 15+ hides them from notification listeners)
                if (android.os.Build.VERSION.SDK_INT >= 35) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onShowOtpCodesChange(!showOtpCodes) }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Show One-Time Codes",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Text(
                                text = "Android hides 2FA codes from apps with notification access to stop code theft. " +
                                    "Turn on to let Luma show them with a Copy code button (needs Shizuku). " +
                                    "Codes stay on this phone and are never in diagnostics.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = showOtpCodes, onCheckedChange = { onShowOtpCodesChange(it) })
                    }
                }

                // Hide the status bar while the shade is open
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val next = !hideStatusBarWhenOpen
                            if (next) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onHideStatusBarWhenOpenChange(next)
                        }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hide Status Bar When Open",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = "Clear the clock and icons at the top of the screen while the shade is pulled down (needs Shizuku)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = hideStatusBarWhenOpen,
                        onCheckedChange = { enabled ->
                            if (enabled) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onHideStatusBarWhenOpenChange(enabled)
                        },
                    )
                }

                // Silent notifications toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val next = !hideSilentNotifications
                            if (next) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onHideSilentNotificationsChange(next)
                        }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hide Silent Notifications",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = "Hide notifications from quiet channels (the Silent section) from the shade",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = hideSilentNotifications,
                        onCheckedChange = { enabled ->
                            if (enabled) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onHideSilentNotificationsChange(enabled)
                        },
                    )
                }

                // Luma pop-up cards for new notifications (off = system notifications untouched)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val next = !notificationPopupsEnabled
                            if (next) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onNotificationPopupsEnabledChange(next)
                        }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Luma Shade Pop-ups",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = if (blockSystemShade)
                                "Always on while \"Block system shade\" is on — Android hides its own notification pop-ups whenever the system pull-down is blocked, so Luma shows them instead"
                            else
                                "Show Luma's own pop-up card for new notifications. Off: your phone's normal pop-ups are used",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = notificationPopupsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onNotificationPopupsEnabledChange(enabled)
                        },
                    )
                }

                // Lockscreen & Ambient Media Widget
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val next = !ambientMediaWidgetEnabled
                            if (next) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onAmbientMediaWidgetEnabledChange(next)
                        }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lockscreen & Ambient Media Widget",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = "Show compact media controls when track changes on lockscreen or over apps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = ambientMediaWidgetEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) haptics?.tileToggleOn() else haptics?.tileToggleOff()
                            onAmbientMediaWidgetEnabledChange(enabled)
                        },
                    )
                }

                // Apps Luma quieted automatically (after you kept swiping their notifications away)
                if (autoSilencedApps.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Quieted Automatically",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = "You often swiped these apps' notifications away, so Luma files them under Silent. Tap Restore to bring an app back.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        autoSilencedApps.forEach { pkg ->
                            val label = remember(pkg) {
                                runCatching {
                                    context.packageManager.getApplicationLabel(
                                        context.packageManager.getApplicationInfo(pkg, 0)).toString()
                                }.getOrDefault(pkg)
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                androidx.compose.material3.FilledTonalButton(onClick = { onRestoreAutoSilenced(pkg) }) {
                                    Text("Restore")
                                }
                            }
                        }
                    }
                }

                // Hidden Categories manager
                if (hiddenChannels.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Hidden Categories",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "${hiddenChannels.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "Categories hidden via long-press. Tap an item to restore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            hiddenChannels.forEach { channelKey ->
                                val displayLabel = channelKey.substringAfterLast("/")
                                    .ifBlank { channelKey.substringBefore("/") }
                                Surface(
                                    onClick = { onUnhideChannel(channelKey) },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = getCardBorder(alpha = 0.35f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Visibility,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = displayLabel,
                                            style = MaterialTheme.typography.labelSmall,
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
        if (page == "motion") {
        // =======================================================================
        // PERFORMANCE & MOTION
        // =======================================================================
        PerformanceMotionSection()
        DiagnosticsSection()

        }
        if (page == "about") {
        // =======================================================================
        // 7. ABOUT & UPDATES
        // =======================================================================
        var devTapCount by remember { mutableIntStateOf(0) }

        SectionHeader(title = "About")

        androidx.compose.material3.OutlinedButton(
            onClick = { onSetupDone(false); settingsPage.value = null },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Run the setup guide again") }

        Surface(
            // Same card style as the settings home (raised, no outline).
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header with logo and tap-for-dev version
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            devTapCount++
                            if (devTapCount == 7) {
                                android.widget.Toast.makeText(context, "Experimental & Developer Options Unlocked! 🚀", android.widget.Toast.LENGTH_SHORT).show()
                            } else if (devTapCount in 4..6) {
                                android.widget.Toast.makeText(context, "${7 - devTapCount} more taps to unlock developer options", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_notification_shade),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Luma Shade",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "Version $appVersion • Modern One UI 8 / Android 16",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Action buttons row: What's New & Updates side-by-side with no text overlap
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = onShowWhatsNew,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("What's new", style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onCheckUpdate,
                        enabled = !isCheckingUpdate,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Checking…", style = MaterialTheme.typography.labelMedium)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Updates", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Developer & Experimental Options (revealed only after 7 taps!)
        AnimatedVisibility(
            visible = devTapCount >= 7,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SectionHeader(
                    title = "Experimental & Developer Options",
                    badge = "Unlocked",
                    badgeColor = MaterialTheme.colorScheme.tertiary,
                )

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.40f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    text = "Developer Diagnostics",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                                Text(
                                    text = "Runtime system information & active service telemetry",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Device: ${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "OS: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Shizuku: ${if (shizukuOk) "Authorized & Active" else if (shizukuConnected) "Connected (Awaiting Perm)" else "Not Running"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (shizukuOk) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            )
                            Text(
                                text = "Accessibility Interceptor: ${if (accessibilityGranted) "Active" else "Disabled"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (accessibilityGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        }
        Spacer(Modifier.height(16.dp))
    }
}
}

// ===========================================================================
// HELPER COMPOSABLES
// ===========================================================================

@Composable
private fun SectionHeader(
    title: String,
    badge: String? = null,
    badgeColor: Color = MaterialTheme.colorScheme.primary,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            ),
            color = MaterialTheme.colorScheme.primary,
        )
        if (badge != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = badgeColor.copy(alpha = 0.15f),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isGranted: Boolean,
    isRequired: Boolean = false,
    isRecommended: Boolean = false,
    actionText: String = "Grant",
    onClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null, onClick = { onClick?.invoke() })
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(
                    if (isGranted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                )
                if (isRequired && !isGranted) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(
                            text = "Required",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                            ),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                } else if (isRecommended && !isGranted) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    ) {
                        Text(
                            text = "Recommended",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (isGranted) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Granted",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        } else if (onClick != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isRequired) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isRequired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun ColorPaletteSwatch(
    accent: AccentColor,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val displayColor = if (accent == AccentColor.MONET) {
        MaterialTheme.colorScheme.primary
    } else {
        androidx.compose.ui.graphics.Color(accent.hex)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .then(
                    if (isSelected) {
                        Modifier.border(
                            width = 2.5.dp,
                            color = MaterialTheme.colorScheme.onSurface,
                            shape = CircleShape,
                        )
                    } else Modifier
                )
                .padding(3.5.dp)
                .clip(CircleShape)
                .background(displayColor),
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.size(18.dp),
                )
            } else if (accent == AccentColor.MONET) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = when (accent) {
                AccentColor.GALAXY_BLUE -> "Galaxy"
                AccentColor.EMERALD -> "Emerald"
                AccentColor.VIOLET -> "Violet"
                AccentColor.AMBER -> "Amber"
                AccentColor.CORAL -> "Coral"
                AccentColor.MONET -> "Monet"
            },
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            ),
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ===========================================================================
// HOME + CATEGORY PAGES
// ===========================================================================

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
    "gestures" -> "Gestures"
    "motion" -> "Motion & performance"
    "system" -> "Permissions & access"
    "about" -> "About & updates"
    else -> "Settings"
}

private data class SettingsCategory(
    val page: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tint: Color,
    val summary: String,
)

@Composable
private fun SettingsHome(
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
private fun SettingsCategoryCard(c: SettingsCategory, modifier: Modifier, onClick: () -> Unit) {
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
private fun settingsPageIcon(page: String): Pair<ImageVector, Color> = when (page) {
    "appearance" -> Icons.Default.Palette to Color(0xFFFF6B9A)
    "tiles" -> Icons.Default.GridView to Color(0xFF4F8DFF)
    "notifications" -> Icons.Default.Notifications to Color(0xFFFF9F43)
    "gestures" -> Icons.Default.TouchApp to Color(0xFF2ED47A)
    "motion" -> Icons.Default.Speed to Color(0xFFA66BFF)
    "system" -> Icons.Default.Security to Color(0xFF1FC8C8)
    else -> Icons.Default.Info to Color(0xFF9AA0A6)
}

@Composable
private fun SettingsSubPageHeader(title: String, page: String, onBack: () -> Unit) {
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

/**
 * First-run setup: the permissions Luma needs, as numbered steps that tick off as they're
 * granted, then a button to start the shade. Shown until the user taps Finish; reopened from
 * About. Nothing here is new: the same checks as the System page, in order.
 */
@Composable
private fun SetupGuide(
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
private fun SetupStep(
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
