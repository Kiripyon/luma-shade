package com.supershade.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.supershade.domain.notification.model.ShadeCategory
import com.supershade.ui.theme.BackdropTheme
import com.supershade.ui.theme.ShadeTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class QsTileTapAction {
    TOGGLE_ACTIVE,
    OPEN_SHADE,
    SHOW_MENU,
}

enum class TileShape(val id: String, val label: String, val cornerRadiusDp: Int) {
    SQUIRCLE("squircle", "Squircle", 22),
    ROUNDED("rounded", "Rounded", 16),
    CIRCLE("circle", "Circle", 50),
    PILL("pill", "Stadium Pill", 28),
    SOFT("soft", "Soft Minimal", 12),
    LEAF("leaf", "Asymmetric Leaf", 24),
    SHARP("sharp", "Sharp Modern", 6),
    CLOVER("clover", "Clover 4-Leaf", 20),
    BURST("burst", "M3E SoftBurst", 20);
}

enum class CardBorderWidth(val id: String, val label: String, val widthDp: Float) {
    NONE("none", "None", 0f),
    THIN("thin", "Thin", 1f),
    DISTINCT("distinct", "Medium", 1.5f),
    BOLD("bold", "Bold", 2f);
}

enum class TileSize(
    val id: String,
    val label: String,
    val subtitle: String,
    val heightDp: Int,
    val iconSizeDp: Int,
) {
    COMPACT("compact", "Compact (58dp)", "Shorter tiles, more room for notifications", 58, 20),
    STANDARD("standard", "Standard (72dp)", "The usual One UI size", 72, 22),
    COMFORTABLE("comfortable", "Comfortable (84dp)", "Bigger tiles, easier to tap", 84, 26);
}

enum class TileGridColumns(val id: String, val label: String, val count: Int) {
    COMFORTABLE("comfortable", "Comfortable (3)", 3),
    STANDARD("standard", "Standard (4)", 4),
    COMPACT("compact", "Compact (5)", 5),
    /** One UI: six across when closed, four when opened. */
    SIX("six", "Six (6)", 6);
}

enum class NotificationDensity(
    val id: String,
    val label: String,
    val subtitle: String,
) {
    COMPACT("compact", "Compact (Space-saving)", "Fits the most notifications"),
    BALANCED("balanced", "Balanced (Standard)", "Comfortable spacing with full previews"),
    EXPANSIVE("expansive", "Expansive (Detailed)", "Roomy, with more text per notification");
}

enum class ClassificationMode(
    val id: String,
    val label: String,
    val subtitle: String,
) {
    ONE_UI(
        id = "one_ui",
        label = "By type (One UI)",
        subtitle = "Messages, social, email, calls, tasks, media and more",
    ),
    AOSP(
        id = "aosp",
        label = "By priority (Pixel)",
        subtitle = "Conversations, important and silent",
    ),
    ESSENTIAL(
        id = "essential",
        label = "Essential first (Nothing)",
        subtitle = "Key people, calls and alarms, then everything else",
    ),
    CYBERPUNK(
        id = "cyberpunk",
        label = "Cyberpunk",
        subtitle = "Comms, tasks, audio and system, themed",
    ),
    UNIFIED(
        id = "unified",
        label = "One list",
        subtitle = "No categories, newest first",
    );

    companion object {
        fun fromId(id: String?): ClassificationMode = entries.find { it.id == id } ?: ONE_UI
    }
}

fun categoriesForMode(mode: ClassificationMode): List<ShadeCategory> = when (mode) {
    ClassificationMode.ONE_UI -> listOf(
        ShadeCategory.All,
        ShadeCategory.Messages,
        ShadeCategory.Social,
        ShadeCategory.Email,
        ShadeCategory.Calls,
        ShadeCategory.Productivity,
        ShadeCategory.Media,
        ShadeCategory.Alarms,
        ShadeCategory.System,
        ShadeCategory.Apps,
    )
    ClassificationMode.AOSP -> listOf(
        ShadeCategory.All,
        ShadeCategory.Conversations,
        ShadeCategory.Alerting,
        ShadeCategory.Silent,
    )
    ClassificationMode.ESSENTIAL -> listOf(
        ShadeCategory.All,
        ShadeCategory.Essential,
        ShadeCategory.General,
    )
    ClassificationMode.CYBERPUNK -> listOf(
        ShadeCategory.All,
        ShadeCategory.Messages,
        ShadeCategory.Productivity,
        ShadeCategory.Media,
        ShadeCategory.System,
    )
    ClassificationMode.UNIFIED -> emptyList()
}

enum class AccentColor(val label: String, val hex: Long) {
    GALAXY_BLUE("Galaxy Blue", 0xFF2575FC),
    EMERALD("Emerald", 0xFF10B981),
    VIOLET("Violet", 0xFF8B5CF6),
    AMBER("Amber", 0xFFF59E0B),
    CORAL("Coral", 0xFFF43F5E),
    WHITE("White", 0xFFF3F1F0),
    MONET("Dynamic", 0L);

    /** White turns to charcoal on light backgrounds so it stays visible. */
    fun hexFor(isDark: Boolean): Long = if (this == WHITE && !isDark) 0xFF34343A else hex
}

enum class SplitGestureMode(
    val id: String,
    val label: String,
    val subtitle: String,
    val qsThreshold: Float,
    val isLeftQs: Boolean = false,
) {
    SEPARATE_70_30(
        "split_70_30",
        "Right 30% (Standard)",
        "Pull right 30% for Quick Settings, left 70% for Notifications",
        0.70f,
    ),
    SEPARATE_50_50(
        "split_50_50",
        "Half & Half (50/50)",
        "One UI 8 / iOS style: pull right half for Quick Settings, left half for Notifications",
        0.50f,
    ),
    SEPARATE_30_70(
        "split_30_70",
        "Left-Handed (30/70)",
        "Pull left 30% for Quick Settings, right 70% for Notifications",
        0.30f,
        isLeftQs = true,
    ),
    ALWAYS_NOTIFICATIONS(
        "always_notifs",
        "Notifications Only",
        "Pulling anywhere along the status bar always opens Notifications first",
        1.01f,
    ),
    ALWAYS_QUICK_SETTINGS(
        "always_qs",
        "Quick Settings Only",
        "Pulling anywhere along the status bar directly expands Quick Settings",
        -0.01f,
    ),
    TOGETHER(
        "together",
        "Together (One UI style)",
        "One feed: compact QS tiles on top, notifications below — swipe down expands QS, swipe up collapses",
        0.50f,
    );

    /** True when both panels coexist in a single vertical scroll (no horizontal split). */
    val isTogether: Boolean get() = this == TOGETHER
}

/**
 * Official Samsung One UI 8.5/9 Quick Panel Device control & Media output layout modes.
 */
enum class DeviceControlMode(
    val id: String,
    val label: String,
    val subtitle: String,
) {
    SHOW_WHEN_EXPANDED(
        "show_when_expanded",
        "When open",
        "Show buttons when the Quick Panel is fully expanded",
    ),
    SHOW_ALWAYS(
        "show_always",
        "Always",
        "Always show buttons in compact and expanded views",
    ),
    DONT_SHOW(
        "dont_show",
        "Never",
        "Remove buttons from the Quick Panel",
    );
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "supershade_prefs")

class ShadeSettings(private val context: Context) {

    companion object {
        private val THEME_KEY = stringPreferencesKey("theme")
        private val DARK_MODE_KEY = stringPreferencesKey("dark_mode")
        private val ACCENT_COLOR_KEY = stringPreferencesKey("accent_color")
        private val IS_ACTIVE_KEY = booleanPreferencesKey("is_active")
        private val ENABLED_TILES_KEY = stringPreferencesKey("enabled_tiles")
        private val LAST_SEEN_VERSION_KEY = stringPreferencesKey("last_seen_version")
        private val LAST_UPDATE_CHECK_KEY = longPreferencesKey("last_update_check_ms")
        private val BLOCK_SYSTEM_SHADE_KEY = booleanPreferencesKey("block_system_shade")
        private val QS_TILE_TAP_ACTION_KEY = stringPreferencesKey("qs_tile_tap_action")
        private val TILE_SHAPE_KEY = stringPreferencesKey("tile_shape")
        private val TILE_SIZE_KEY = stringPreferencesKey("tile_size")
        private val TILE_COLUMNS_KEY = stringPreferencesKey("tile_columns")
        private val SHOW_WIDE_CARDS_KEY = booleanPreferencesKey("show_wide_cards")
        private val SPLIT_GESTURE_MODE_KEY = stringPreferencesKey("split_gesture_mode")
        private val TORCH_STRENGTH_LEVEL_KEY = intPreferencesKey("torch_strength_level_v2")
        private val CARD_BORDER_WIDTH_KEY = stringPreferencesKey("card_border_width")
        private val SHOW_PANEL_SWITCHER_PILL_KEY = booleanPreferencesKey("show_panel_switcher_pill")
        private val NOTIFICATION_DENSITY_KEY = stringPreferencesKey("notification_density")
        private val BACKDROP_THEME_KEY = stringPreferencesKey("backdrop_theme")
        private val BACKDROP_OPACITY_KEY = floatPreferencesKey("backdrop_opacity")
        private val HIDDEN_CHANNELS_KEY = stringPreferencesKey("hidden_notification_channels")
        private val HIDE_ONGOING_NOTIFICATIONS_KEY = booleanPreferencesKey("hide_ongoing_notifications")
        private val HIDE_SILENT_NOTIFICATIONS_KEY = booleanPreferencesKey("hide_silent_notifications")
        private val HIDE_STATUS_BAR_WHEN_OPEN_KEY = booleanPreferencesKey("hide_status_bar_when_open")
        private val SHOW_OTP_CODES_KEY = booleanPreferencesKey("show_otp_codes")
        private val SHOW_TAPS_WHILE_RECORDING_KEY = booleanPreferencesKey("show_taps_while_recording")
        private val SETUP_DONE_KEY = booleanPreferencesKey("setup_done")
        private val GROUP_BY_APP_KEY = booleanPreferencesKey("group_by_app")
        private val SWIPE_SENSITIVITY_KEY = stringPreferencesKey("swipe_sensitivity")
        private val EDGE_LIGHTING_KEY = stringPreferencesKey("edge_lighting")
        private val APP_RULES_KEY = stringPreferencesKey("app_rules")
        private val KEYWORD_RULES_KEY = stringPreferencesKey("keyword_rules")
        private val LAYOUT_PRESETS_KEY = stringPreferencesKey("layout_presets")
        private val HISTORY_PERSIST_KEY = booleanPreferencesKey("history_persist")
        private val HISTORY_RETENTION_KEY = androidx.datastore.preferences.core.intPreferencesKey("history_retention_days")
        private val QUIET_HOURS_KEY = stringPreferencesKey("quiet_hours")
        private val DIGEST_TIMES_KEY = stringPreferencesKey("digest_times")
        private val NOW_BAR_KEY = booleanPreferencesKey("now_bar_enabled")
        private val NOW_PILL_KEY = booleanPreferencesKey("now_pill_enabled")
        private val DEVICE_CONTROL_MODE_KEY = stringPreferencesKey("device_control_mode")
        private val MONET_ACCENT_STRENGTH_KEY = floatPreferencesKey("monet_accent_strength")
        private val AMBIENT_MEDIA_WIDGET_KEY = booleanPreferencesKey("ambient_media_widget_enabled")
        private val NOTIFICATION_POPUPS_KEY = booleanPreferencesKey("notification_popups_enabled")
        private val CLASSIFICATION_MODE_KEY = stringPreferencesKey("classification_mode")
        private val SHOW_CATEGORY_BAR_KEY = booleanPreferencesKey("show_category_bar")
        private val APP_CATEGORY_OVERRIDES_KEY = stringPreferencesKey("app_category_overrides")

        // Performance & Motion
        private val MOTION_PRESET_KEY = stringPreferencesKey("motion_preset")
        private val MOTION_DURATION_SCALE_KEY = floatPreferencesKey("motion_duration_scale")
        private val MOTION_BLUR_INTENSITY_KEY = floatPreferencesKey("motion_blur_intensity")
        private val MOTION_PRELOAD_KEY = booleanPreferencesKey("motion_preload_overlay")
        private val MOTION_HIGH_REFRESH_KEY = booleanPreferencesKey("motion_prefer_high_refresh")
        private val MOTION_REDUCED_KEY = booleanPreferencesKey("motion_reduced_motion")
        private val HAPTICS_ENABLED_KEY = booleanPreferencesKey("haptics_enabled")
        private val DIAGNOSTICS_ENABLED_KEY = booleanPreferencesKey("diagnostics_enabled")
    }

    /** Subtle system-standard haptics (on by default; Android's own setting still applies). */
    val hapticsEnabled: Flow<Boolean> = context.dataStore.data.map { it[HAPTICS_ENABLED_KEY] ?: true }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[HAPTICS_ENABLED_KEY] = enabled }
    }

    /** Shows the developer diagnostics controls. Off by default; nothing is recorded until started. */
    val diagnosticsEnabled: Flow<Boolean> = context.dataStore.data.map { it[DIAGNOSTICS_ENABLED_KEY] ?: false }

    suspend fun setDiagnosticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[DIAGNOSTICS_ENABLED_KEY] = enabled }
    }

    /** Effective Performance & Motion profile: preset defaults plus any user overrides. */
    val motionProfile: Flow<MotionProfile> = context.dataStore.data.map { prefs ->
        val preset = MotionPreset.fromId(prefs[MOTION_PRESET_KEY])
        val d = MotionProfile.defaultsFor(preset)
        val duration = prefs[MOTION_DURATION_SCALE_KEY]
        val blur = prefs[MOTION_BLUR_INTENSITY_KEY]
        val preload = prefs[MOTION_PRELOAD_KEY]
        val refresh = prefs[MOTION_HIGH_REFRESH_KEY]
        val reduced = prefs[MOTION_REDUCED_KEY]
        MotionProfile(
            preset = preset,
            durationScale = (duration ?: d.durationScale)
                .coerceIn(MotionProfile.MIN_DURATION_SCALE, MotionProfile.MAX_DURATION_SCALE),
            blurIntensity = (blur ?: d.blurIntensity).coerceIn(0f, 1f),
            preloadOverlay = preload ?: d.preloadOverlay,
            preferHighRefresh = refresh ?: d.preferHighRefresh,
            reducedMotion = reduced ?: d.reducedMotion,
            isCustomised = listOf(duration, blur, preload, refresh, reduced).any { it != null },
        )
    }

    /** Selecting a preset clears individual overrides so the preset applies in full. */
    suspend fun setMotionPreset(preset: MotionPreset) {
        context.dataStore.edit { prefs ->
            prefs[MOTION_PRESET_KEY] = preset.id
            prefs.remove(MOTION_DURATION_SCALE_KEY)
            prefs.remove(MOTION_BLUR_INTENSITY_KEY)
            prefs.remove(MOTION_PRELOAD_KEY)
            prefs.remove(MOTION_HIGH_REFRESH_KEY)
            prefs.remove(MOTION_REDUCED_KEY)
        }
    }

    suspend fun setMotionDurationScale(scale: Float) {
        context.dataStore.edit {
            it[MOTION_DURATION_SCALE_KEY] = scale.coerceIn(MotionProfile.MIN_DURATION_SCALE, MotionProfile.MAX_DURATION_SCALE)
        }
    }

    suspend fun setMotionBlurIntensity(intensity: Float) {
        context.dataStore.edit { it[MOTION_BLUR_INTENSITY_KEY] = intensity.coerceIn(0f, 1f) }
    }

    suspend fun setMotionPreloadOverlay(enabled: Boolean) {
        context.dataStore.edit { it[MOTION_PRELOAD_KEY] = enabled }
    }

    suspend fun setMotionPreferHighRefresh(enabled: Boolean) {
        context.dataStore.edit { it[MOTION_HIGH_REFRESH_KEY] = enabled }
    }

    suspend fun setMotionReducedMotion(enabled: Boolean) {
        context.dataStore.edit { it[MOTION_REDUCED_KEY] = enabled }
    }

    val backdropTheme: Flow<BackdropTheme> = context.dataStore.data.map { prefs ->
        BackdropTheme.fromId(prefs[BACKDROP_THEME_KEY])
    }

    val backdropOpacity: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[BACKDROP_OPACITY_KEY] ?: when (prefs[BACKDROP_THEME_KEY]) {
            "opaque" -> 1.00f
            "blurry" -> 0.90f
            "frosted" -> 0.78f
            "liquid" -> 0.68f
            "transparent" -> 0.50f
            else -> 0.78f
        }
    }

    val theme: Flow<ShadeTheme> = context.dataStore.data.map { prefs ->
        when (prefs[THEME_KEY]) {
            "pixel" -> ShadeTheme.Pixel
            "material" -> ShadeTheme.PureMaterial
            "nothing" -> ShadeTheme.Nothing
            "cyberpunk" -> ShadeTheme.Cyberpunk
            "glass" -> ShadeTheme.Glass.Frosted
            "dark_glass" -> ShadeTheme.Glass.Dark
            else -> ShadeTheme.OneUI
        }
    }

    val notificationDensity: Flow<NotificationDensity> = context.dataStore.data.map { prefs ->
        when (prefs[NOTIFICATION_DENSITY_KEY]) {
            "compact" -> NotificationDensity.COMPACT
            "expansive" -> NotificationDensity.EXPANSIVE
            else -> NotificationDensity.BALANCED
        }
    }

    val darkThemeMode: Flow<com.supershade.ui.theme.DarkThemeMode> = context.dataStore.data.map { prefs ->
        when (prefs[DARK_MODE_KEY]) {
            "dark" -> com.supershade.ui.theme.DarkThemeMode.DARK
            "light" -> com.supershade.ui.theme.DarkThemeMode.LIGHT
            "amoled" -> com.supershade.ui.theme.DarkThemeMode.AMOLED
            else -> com.supershade.ui.theme.DarkThemeMode.SYSTEM
        }
    }

    val accentColor: Flow<AccentColor> = context.dataStore.data.map { prefs ->
        when (prefs[ACCENT_COLOR_KEY]) {
            "emerald" -> AccentColor.EMERALD
            "violet" -> AccentColor.VIOLET
            "amber" -> AccentColor.AMBER
            "coral" -> AccentColor.CORAL
            "monet" -> AccentColor.MONET
            "white" -> AccentColor.WHITE
            "galaxy_blue" -> AccentColor.GALAXY_BLUE
            else -> if (isOneUi(prefs[THEME_KEY])) AccentColor.WHITE else AccentColor.GALAXY_BLUE
        }
    }

    val isActive: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[IS_ACTIVE_KEY] ?: false
    }

    val enabledTiles: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[ENABLED_TILES_KEY] ?: ""
        if (raw.isBlank()) emptyList() else raw.split(",").map { it.trim() }
    }

    val lastSeenVersion: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[LAST_SEEN_VERSION_KEY] ?: ""
    }

    val lastUpdateCheckMs: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[LAST_UPDATE_CHECK_KEY] ?: 0L
    }

    val blockSystemShade: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[BLOCK_SYSTEM_SHADE_KEY] ?: true
    }

    val qsTileTapAction: Flow<QsTileTapAction> = context.dataStore.data.map { prefs ->
        when (prefs[QS_TILE_TAP_ACTION_KEY]) {
            "open_shade", "show_menu" -> QsTileTapAction.OPEN_SHADE
            else -> QsTileTapAction.TOGGLE_ACTIVE
        }
    }

    /** One UI is also what an unset or unknown theme falls back to. */
    private fun isOneUi(theme: String?): Boolean =
        theme !in setOf("pixel", "material", "nothing", "cyberpunk", "glass", "dark_glass")

    val tileShape: Flow<TileShape> = context.dataStore.data.map { prefs ->
        when (prefs[TILE_SHAPE_KEY]) {
            "rounded" -> TileShape.ROUNDED
            "circle" -> TileShape.CIRCLE
            "pill" -> TileShape.PILL
            "soft" -> TileShape.SOFT
            "leaf" -> TileShape.LEAF
            "sharp" -> TileShape.SHARP
            "squircle" -> TileShape.SQUIRCLE
            "clover" -> TileShape.CLOVER
            "burst" -> TileShape.BURST
            else -> if (isOneUi(prefs[THEME_KEY])) TileShape.CIRCLE else TileShape.SQUIRCLE
        }
    }

    val tileSize: Flow<TileSize> = context.dataStore.data.map { prefs ->
        when (prefs[TILE_SIZE_KEY]) {
            "compact" -> TileSize.COMPACT
            "comfortable" -> TileSize.COMFORTABLE
            else -> TileSize.STANDARD
        }
    }

    val torchStrengthLevel: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[TORCH_STRENGTH_LEVEL_KEY] ?: 0 // 0 = not chosen: full brightness
    }

    val tileColumns: Flow<TileGridColumns> = context.dataStore.data.map { prefs ->
        when (prefs[TILE_COLUMNS_KEY]) {
            "comfortable" -> TileGridColumns.COMFORTABLE
            "compact" -> TileGridColumns.COMPACT
            "six" -> TileGridColumns.SIX
            "standard" -> TileGridColumns.STANDARD
            else -> if (isOneUi(prefs[THEME_KEY])) TileGridColumns.SIX else TileGridColumns.STANDARD
        }
    }

    val showWideCards: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[SHOW_WIDE_CARDS_KEY] ?: true
    }

    val splitGestureMode: Flow<SplitGestureMode> = context.dataStore.data.map { prefs ->
        // Match every mode by its own id (SEPARATE_70_30 used to fall through to TOGETHER,
        // so "Separate" could never be selected).
        val id = prefs[SPLIT_GESTURE_MODE_KEY]
        SplitGestureMode.entries.firstOrNull { it.id == id } ?: SplitGestureMode.TOGETHER
    }

    val cardBorderWidth: Flow<CardBorderWidth> = context.dataStore.data.map { prefs ->
        when (prefs[CARD_BORDER_WIDTH_KEY]) {
            "none" -> CardBorderWidth.NONE
            "distinct" -> CardBorderWidth.DISTINCT
            "bold" -> CardBorderWidth.BOLD
            else -> CardBorderWidth.THIN
        }
    }

    val showPanelSwitcherPill: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[SHOW_PANEL_SWITCHER_PILL_KEY] ?: false
    }

    val deviceControlMode: Flow<DeviceControlMode> = context.dataStore.data.map { prefs ->
        when (prefs[DEVICE_CONTROL_MODE_KEY]) {
            "show_always" -> DeviceControlMode.SHOW_ALWAYS
            "dont_show" -> DeviceControlMode.DONT_SHOW
            else -> DeviceControlMode.SHOW_WHEN_EXPANDED
        }
    }

    suspend fun setDeviceControlMode(mode: DeviceControlMode) {
        context.dataStore.edit { prefs ->
            prefs[DEVICE_CONTROL_MODE_KEY] = mode.id
        }
    }

    suspend fun setTheme(theme: ShadeTheme) {
        context.dataStore.edit { prefs ->
            prefs[THEME_KEY] = when (theme) {
                is ShadeTheme.Pixel -> "pixel"
                is ShadeTheme.PureMaterial -> "material"
                is ShadeTheme.Nothing -> "nothing"
                is ShadeTheme.Cyberpunk -> "cyberpunk"
                is ShadeTheme.Glass.Frosted -> "glass"
                is ShadeTheme.Glass.Dark -> "dark_glass"
                else -> "oneui"
            }
        }
    }

    suspend fun setNotificationDensity(density: NotificationDensity) {
        context.dataStore.edit { prefs ->
            prefs[NOTIFICATION_DENSITY_KEY] = density.id
        }
    }

    suspend fun setDarkThemeMode(mode: com.supershade.ui.theme.DarkThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[DARK_MODE_KEY] = when (mode) {
                com.supershade.ui.theme.DarkThemeMode.DARK -> "dark"
                com.supershade.ui.theme.DarkThemeMode.LIGHT -> "light"
                com.supershade.ui.theme.DarkThemeMode.AMOLED -> "amoled"
                com.supershade.ui.theme.DarkThemeMode.SYSTEM -> "system"
            }
        }
    }

    suspend fun setAccentColor(accent: AccentColor) {
        context.dataStore.edit { prefs ->
            prefs[ACCENT_COLOR_KEY] = when (accent) {
                AccentColor.EMERALD -> "emerald"
                AccentColor.VIOLET -> "violet"
                AccentColor.AMBER -> "amber"
                AccentColor.CORAL -> "coral"
                AccentColor.MONET -> "monet"
                AccentColor.WHITE -> "white"
                AccentColor.GALAXY_BLUE -> "galaxy_blue"
            }
        }
    }

    suspend fun setActive(active: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[IS_ACTIVE_KEY] = active
        }
    }

    suspend fun setQsTileTapAction(action: QsTileTapAction) {
        context.dataStore.edit { prefs ->
            prefs[QS_TILE_TAP_ACTION_KEY] = when (action) {
                QsTileTapAction.OPEN_SHADE -> "open_shade"
                QsTileTapAction.SHOW_MENU -> "show_menu"
                QsTileTapAction.TOGGLE_ACTIVE -> "toggle_active"
            }
        }
    }

    suspend fun setTileShape(shape: TileShape) {
        context.dataStore.edit { prefs ->
            prefs[TILE_SHAPE_KEY] = shape.id
        }
    }

    suspend fun setTileSize(size: TileSize) {
        context.dataStore.edit { prefs ->
            prefs[TILE_SIZE_KEY] = size.id
        }
    }

    suspend fun setTorchStrengthLevel(level: Int) {
        context.dataStore.edit { prefs ->
            prefs[TORCH_STRENGTH_LEVEL_KEY] = level
        }
    }

    suspend fun setTileColumns(columns: TileGridColumns) {
        context.dataStore.edit { prefs ->
            prefs[TILE_COLUMNS_KEY] = columns.id
        }
    }

    suspend fun setShowWideCards(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[SHOW_WIDE_CARDS_KEY] = show
        }
    }

    suspend fun setEnabledTiles(tileIds: List<String>) {
        context.dataStore.edit { prefs ->
            prefs[ENABLED_TILES_KEY] = tileIds.joinToString(",")
        }
    }

    suspend fun setLastSeenVersion(version: String) {
        context.dataStore.edit { prefs ->
            prefs[LAST_SEEN_VERSION_KEY] = version
        }
    }

    suspend fun setLastUpdateCheckMs(ms: Long) {
        context.dataStore.edit { prefs ->
            prefs[LAST_UPDATE_CHECK_KEY] = ms
        }
    }

    suspend fun setBlockSystemShade(block: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[BLOCK_SYSTEM_SHADE_KEY] = block
        }
    }

    suspend fun setSplitGestureMode(mode: SplitGestureMode) {
        context.dataStore.edit { prefs ->
            prefs[SPLIT_GESTURE_MODE_KEY] = mode.id
        }
    }

    suspend fun setCardBorderWidth(width: CardBorderWidth) {
        context.dataStore.edit { prefs ->
            prefs[CARD_BORDER_WIDTH_KEY] = width.id
        }
    }

    suspend fun setShowPanelSwitcherPill(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[SHOW_PANEL_SWITCHER_PILL_KEY] = show
        }
    }

    suspend fun setBackdropTheme(theme: BackdropTheme) {
        context.dataStore.edit { prefs ->
            prefs[BACKDROP_THEME_KEY] = theme.id
            prefs[BACKDROP_OPACITY_KEY] = when (theme) {
                BackdropTheme.OPAQUE -> 1.00f
                BackdropTheme.BLURRY -> 0.90f
                BackdropTheme.FROSTED_GLASS -> 0.78f
                BackdropTheme.LIQUID_GLASS -> 0.68f
                BackdropTheme.TRANSPARENT -> 0.50f
            }
        }
    }

    suspend fun setBackdropOpacity(opacity: Float) {
        // The slider only changes transparency. It used to also rewrite the chosen style from the
        // value, so nudging it silently switched e.g. Frosted to Liquid or Transparent.
        val clamped = opacity.coerceIn(0.20f, 1.00f)
        context.dataStore.edit { prefs -> prefs[BACKDROP_OPACITY_KEY] = clamped }
    }

    val hiddenChannels: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[HIDDEN_CHANNELS_KEY] ?: ""
        if (raw.isBlank()) emptySet()
        else raw.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
    }

    suspend fun hideChannel(channelKey: String) {
        context.dataStore.edit { prefs ->
            val current = (prefs[HIDDEN_CHANNELS_KEY] ?: "").split(",").map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
            current.add(channelKey)
            prefs[HIDDEN_CHANNELS_KEY] = current.joinToString(",")
        }
    }

    suspend fun unhideChannel(channelKey: String) {
        context.dataStore.edit { prefs ->
            val current = (prefs[HIDDEN_CHANNELS_KEY] ?: "").split(",").map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
            current.remove(channelKey)
            prefs[HIDDEN_CHANNELS_KEY] = current.joinToString(",")
        }
    }

    val hideOngoingNotifications: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[HIDE_ONGOING_NOTIFICATIONS_KEY] ?: false
    }

    /** Hide notifications filed as Silent (low-importance / quiet channels) from the shade. */
    val hideSilentNotifications: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[HIDE_SILENT_NOTIFICATIONS_KEY] ?: false
    }

    suspend fun setHideSilentNotifications(hide: Boolean) {
        context.dataStore.edit { prefs -> prefs[HIDE_SILENT_NOTIFICATIONS_KEY] = hide }
    }

    /** Hide the system status bar's clock and icons while the shade is open (needs Shizuku). */
    val hideStatusBarWhenOpen: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[HIDE_STATUS_BAR_WHEN_OPEN_KEY] ?: true
    }

    suspend fun setHideStatusBarWhenOpen(hide: Boolean) {
        context.dataStore.edit { prefs -> prefs[HIDE_STATUS_BAR_WHEN_OPEN_KEY] = hide }
    }

    /**
     * The user allowed Luma to see one-time codes (Android 15+ hides them from notification
     * listeners). The real switch is the RECEIVE_SENSITIVE_NOTIFICATIONS app-op, set via Shizuku.
     */
    val showOtpCodes: Flow<Boolean> = context.dataStore.data.map { prefs -> prefs[SHOW_OTP_CODES_KEY] ?: false }

    /** Screen recording: turn on Android's touch indicators while recording (needs Shizuku). */
    val showTapsWhileRecording: Flow<Boolean> = context.dataStore.data.map { prefs -> prefs[SHOW_TAPS_WHILE_RECORDING_KEY] ?: false }

    /**
     * First-run setup finished (or skipped). Existing installs that already have the essentials
     * never see it: MainActivity marks it done for them.
     */
    val setupDone: Flow<Boolean?> = context.dataStore.data.map { prefs -> prefs[SETUP_DONE_KEY] }

    /** Live items as pills above the notifications (Now bar). */
    /** Now bar pill on the status bar while the shade is closed. */
    val nowPillEnabled: Flow<Boolean> = context.dataStore.data.map { prefs -> prefs[NOW_PILL_KEY] ?: true }

    suspend fun setNowPillEnabled(on: Boolean) {
        context.dataStore.edit { prefs -> prefs[NOW_PILL_KEY] = on }
    }

    val nowBarEnabled: Flow<Boolean> = context.dataStore.data.map { prefs -> prefs[NOW_BAR_KEY] ?: true }

    suspend fun setNowBarEnabled(on: Boolean) {
        context.dataStore.edit { prefs -> prefs[NOW_BAR_KEY] = on }
    }

    /** Stack several notifications from one app into one card (Samsung-style). */
    /** Per-app rules (pop-ups, silent, hidden, always group); see [com.supershade.domain.rules.AppRules]. */
    val appRules: Flow<Map<String, com.supershade.domain.rules.AppRule>> =
        context.dataStore.data.map { prefs -> com.supershade.domain.rules.AppRules.decode(prefs[APP_RULES_KEY]) }

    suspend fun setAppRule(packageName: String, rule: com.supershade.domain.rules.AppRule) {
        context.dataStore.edit { prefs ->
            val rules = com.supershade.domain.rules.AppRules.decode(prefs[APP_RULES_KEY]).toMutableMap()
            if (rule.isDefault) rules.remove(packageName) else rules[packageName] = rule
            prefs[APP_RULES_KEY] = com.supershade.domain.rules.AppRules.encode(rules)
        }
    }

    /** Remember dismissed notifications across restarts. Off by default: the list holds notification text. */
    val historyPersist: Flow<Boolean> = context.dataStore.data.map { prefs -> prefs[HISTORY_PERSIST_KEY] ?: false }

    suspend fun setHistoryPersist(on: Boolean) {
        context.dataStore.edit { prefs -> prefs[HISTORY_PERSIST_KEY] = on }
    }

    /** How many days the saved history is kept. */
    val historyRetentionDays: Flow<Int> = context.dataStore.data.map { prefs ->
        (prefs[HISTORY_RETENTION_KEY] ?: 3).coerceIn(
            com.supershade.domain.notification.DismissedHistoryCodec.MIN_DAYS,
            com.supershade.domain.notification.DismissedHistoryCodec.MAX_DAYS,
        )
    }

    suspend fun setHistoryRetentionDays(days: Int) {
        context.dataStore.edit { prefs -> prefs[HISTORY_RETENTION_KEY] = days }
    }

    /** Keyword rules (hide / silent / no pop-ups when a notification contains a word); see [com.supershade.domain.rules.KeywordRules]. */
    val keywordRules: Flow<List<com.supershade.domain.rules.KeywordRule>> =
        context.dataStore.data.map { prefs -> com.supershade.domain.rules.KeywordRules.decode(prefs[KEYWORD_RULES_KEY]) }

    suspend fun setKeywordRules(rules: List<com.supershade.domain.rules.KeywordRule>) {
        context.dataStore.edit { prefs ->
            val cleaned = com.supershade.domain.rules.KeywordRules.clean(rules)
            if (cleaned.isEmpty()) prefs.remove(KEYWORD_RULES_KEY)
            else prefs[KEYWORD_RULES_KEY] = com.supershade.domain.rules.KeywordRules.encode(cleaned)
        }
    }

    /** Digest release times, minutes after midnight (default 12:00 and 18:00). */
    val digestTimes: Flow<List<Int>> =
        context.dataStore.data.map { prefs -> com.supershade.domain.rules.Digest.decode(prefs[DIGEST_TIMES_KEY]) }

    suspend fun setDigestTimes(times: List<Int>) {
        context.dataStore.edit { prefs -> prefs[DIGEST_TIMES_KEY] = com.supershade.domain.rules.Digest.encode(times) }
    }

    val quietHours: Flow<com.supershade.domain.rules.QuietHours> =
        context.dataStore.data.map { prefs -> com.supershade.domain.rules.QuietHours.decode(prefs[QUIET_HOURS_KEY]) }

    suspend fun setQuietHours(q: com.supershade.domain.rules.QuietHours) {
        context.dataStore.edit { prefs -> prefs[QUIET_HOURS_KEY] = q.encode() }
    }

    /** Edge lighting on new notifications; off by default. */
    val edgeLighting: Flow<com.supershade.service.EdgeLightingMode> =
        context.dataStore.data.map { prefs -> com.supershade.service.EdgeLightingMode.from(prefs[EDGE_LIGHTING_KEY]) }

    suspend fun setEdgeLighting(value: com.supershade.service.EdgeLightingMode) {
        context.dataStore.edit { prefs -> prefs[EDGE_LIGHTING_KEY] = value.id }
    }

    /** How deliberate a swipe must be to dismiss a notification. */
    val swipeSensitivity: Flow<com.supershade.ui.shade.SwipeSensitivity> =
        context.dataStore.data.map { prefs -> com.supershade.ui.shade.SwipeSensitivity.from(prefs[SWIPE_SENSITIVITY_KEY]) }

    suspend fun setSwipeSensitivity(value: com.supershade.ui.shade.SwipeSensitivity) {
        context.dataStore.edit { prefs -> prefs[SWIPE_SENSITIVITY_KEY] = value.id }
    }

    val groupByApp: Flow<Boolean> = context.dataStore.data.map { prefs -> prefs[GROUP_BY_APP_KEY] ?: true }

    suspend fun setGroupByApp(on: Boolean) {
        context.dataStore.edit { prefs -> prefs[GROUP_BY_APP_KEY] = on }
    }

    // ── Back up / restore ──
    // A readable JSON file of Luma's settings (themes, tiles, layout, notification rules).
    // Holds no notification content. Left out: on/off state, setup progress, update checks and
    // diagnostics (which must always start switched off).

    private val backupExcluded = setOf(
        "is_active", "last_seen_version", "last_update_check_ms", "setup_done", "diagnostics_enabled",
    )

    suspend fun exportBackup(): String {
        val prefs = context.dataStore.data.first()
        val settings = org.json.JSONObject()
        prefs.asMap().forEach { (key, value) ->
            if (key.name in backupExcluded) return@forEach
            val e = org.json.JSONObject()
            when (value) {
                is Boolean -> e.put("t", "b").put("v", value)
                is Int -> e.put("t", "i").put("v", value)
                is Long -> e.put("t", "l").put("v", value)
                is Float -> e.put("t", "f").put("v", value.toDouble())
                is Double -> e.put("t", "d").put("v", value)
                is String -> e.put("t", "s").put("v", value)
                is Set<*> -> e.put("t", "ss").put("v", org.json.JSONArray(value.map { it.toString() }))
                else -> return@forEach
            }
            settings.put(key.name, e)
        }
        return org.json.JSONObject()
            .put("app", "luma-shade")
            .put("format", 1)
            .put("exported", java.time.Instant.now().toString())
            .put("settings", settings)
            .toString(2)
    }

    /** Applies a backup. Returns how many settings were restored; throws if it isn't a Luma backup. */
    suspend fun importBackup(json: String): Int {
        val root = org.json.JSONObject(json)
        require(root.optString("app") == "luma-shade") { "Not a Luma Shade backup" }
        val settings = root.getJSONObject("settings")
        var count = 0
        context.dataStore.edit { prefs ->
            settings.keys().forEach { name ->
                if (name in backupExcluded) return@forEach
                val e = settings.optJSONObject(name) ?: return@forEach
                runCatching {
                    when (e.getString("t")) {
                        "b" -> prefs[booleanPreferencesKey(name)] = e.getBoolean("v")
                        "i" -> prefs[androidx.datastore.preferences.core.intPreferencesKey(name)] = e.getInt("v")
                        "l" -> prefs[androidx.datastore.preferences.core.longPreferencesKey(name)] = e.getLong("v")
                        "f" -> prefs[androidx.datastore.preferences.core.floatPreferencesKey(name)] = e.getDouble("v").toFloat()
                        "d" -> prefs[androidx.datastore.preferences.core.doublePreferencesKey(name)] = e.getDouble("v")
                        "s" -> prefs[androidx.datastore.preferences.core.stringPreferencesKey(name)] = e.getString("v")
                        "ss" -> {
                            val arr = e.getJSONArray("v")
                            prefs[androidx.datastore.preferences.core.stringSetPreferencesKey(name)] =
                                (0 until arr.length()).map { arr.getString(it) }.toSet()
                        }
                        else -> return@forEach
                    }
                    count++
                }
            }
        }
        return count
    }

    // ── Layout presets ──
    // A preset is the look and layout settings below, captured with the same typed JSON entries as
    // the backup. Behaviour (rules, pop-ups, quiet hours, permissions) is not part of a preset.

    private val lookKeys = setOf(
        "theme", "dark_mode", "accent_color", "tile_shape", "tile_size", "tile_columns", "show_wide_cards",
        "card_border_width", "show_panel_switcher_pill", "notification_density", "backdrop_theme",
        "backdrop_opacity", "monet_accent_strength", "show_category_bar", "enabled_tiles", "group_by_app",
    )

    val layoutPresets: Flow<List<com.supershade.domain.rules.LayoutPreset>> =
        context.dataStore.data.map { prefs -> com.supershade.domain.rules.LayoutPresets.decode(prefs[LAYOUT_PRESETS_KEY]) }

    private suspend fun captureLook(): String {
        val all = org.json.JSONObject(exportBackup()).getJSONObject("settings")
        val look = org.json.JSONObject()
        lookKeys.forEach { k -> all.optJSONObject(k)?.let { look.put(k, it) } }
        return look.toString()
    }

    suspend fun saveLayoutPreset(name: String) {
        val look = captureLook()
        context.dataStore.edit { prefs ->
            val current = com.supershade.domain.rules.LayoutPresets.decode(prefs[LAYOUT_PRESETS_KEY])
            val next = com.supershade.domain.rules.LayoutPresets.upsert(
                current, com.supershade.domain.rules.LayoutPreset(name, look),
            )
            prefs[LAYOUT_PRESETS_KEY] = com.supershade.domain.rules.LayoutPresets.encode(next)
        }
    }

    suspend fun deleteLayoutPreset(name: String) {
        context.dataStore.edit { prefs ->
            val next = com.supershade.domain.rules.LayoutPresets.remove(
                com.supershade.domain.rules.LayoutPresets.decode(prefs[LAYOUT_PRESETS_KEY]), name,
            )
            if (next.isEmpty()) prefs.remove(LAYOUT_PRESETS_KEY)
            else prefs[LAYOUT_PRESETS_KEY] = com.supershade.domain.rules.LayoutPresets.encode(next)
        }
    }

    /** Switches to a saved preset. Returns false if there is no preset with that name. */
    suspend fun applyLayoutPreset(name: String): Boolean {
        val preset = layoutPresets.first().firstOrNull { it.name.equals(name, ignoreCase = true) } ?: return false
        applyLook(preset.data)
        return true
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun applyLook(data: String) {
        val look = org.json.JSONObject(data)
        val filtered = org.json.JSONObject()
        look.keys().forEach { k -> if (k in lookKeys) filtered.put(k, look.getJSONObject(k)) }
        // A setting at its default isn't stored, so the preset has no entry for it: clear those so
        // applying the preset really resets them.
        context.dataStore.edit { prefs ->
            prefs.asMap().keys
                .filter { it.name in lookKeys && !filtered.has(it.name) }
                .forEach { k -> prefs.remove(k as androidx.datastore.preferences.core.Preferences.Key<Any>) }
        }
        importBackup(org.json.JSONObject().put("app", "luma-shade").put("settings", filtered).toString())
    }

    suspend fun setSetupDone(done: Boolean) {
        context.dataStore.edit { prefs -> prefs[SETUP_DONE_KEY] = done }
    }

    suspend fun setShowTapsWhileRecording(show: Boolean) {
        context.dataStore.edit { prefs -> prefs[SHOW_TAPS_WHILE_RECORDING_KEY] = show }
    }

    suspend fun setShowOtpCodes(show: Boolean) {
        context.dataStore.edit { prefs -> prefs[SHOW_OTP_CODES_KEY] = show }
    }

    suspend fun setHideOngoingNotifications(hide: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[HIDE_ONGOING_NOTIFICATIONS_KEY] = hide
        }
    }

    val monetAccentStrength: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[MONET_ACCENT_STRENGTH_KEY] ?: 1.0f
    }

    suspend fun setMonetAccentStrength(strength: Float) {
        context.dataStore.edit { prefs ->
            prefs[MONET_ACCENT_STRENGTH_KEY] = strength.coerceIn(0.0f, 1.0f)
        }
    }

    val ambientMediaWidgetEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[AMBIENT_MEDIA_WIDGET_KEY] ?: false
    }

    /**
     * Luma Shade's own pop-up cards for new notifications. Off by default: Android's own
     * heads-up notifications are left alone and Luma Shade only replaces the pull-down shade.
     */
    val notificationPopupsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[NOTIFICATION_POPUPS_KEY] ?: false
    }

    suspend fun setNotificationPopupsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[NOTIFICATION_POPUPS_KEY] = enabled }
    }

    suspend fun setAmbientMediaWidgetEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[AMBIENT_MEDIA_WIDGET_KEY] = enabled
        }
    }

    val classificationMode: Flow<ClassificationMode> = context.dataStore.data.map { prefs ->
        ClassificationMode.fromId(prefs[CLASSIFICATION_MODE_KEY])
    }

    suspend fun setClassificationMode(mode: ClassificationMode) {
        context.dataStore.edit { prefs ->
            prefs[CLASSIFICATION_MODE_KEY] = mode.id
        }
    }

    val showCategoryBar: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[SHOW_CATEGORY_BAR_KEY] ?: false
    }

    suspend fun setShowCategoryBar(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[SHOW_CATEGORY_BAR_KEY] = enabled
        }
    }

    val appCategoryOverrides: Flow<Map<String, ShadeCategory>> = context.dataStore.data.map { prefs ->
        val raw = prefs[APP_CATEGORY_OVERRIDES_KEY].orEmpty()
        if (raw.isBlank()) emptyMap()
        else {
            raw.split(",").mapNotNull { entry ->
                val parts = entry.split("=")
                if (parts.size == 2) {
                    val pkg = parts[0].trim()
                    val catName = parts[1].trim()
                    val cat = ShadeCategory.entries.find { it.name.equals(catName, ignoreCase = true) }
                    if (cat != null) pkg to cat else null
                } else null
            }.toMap()
        }
    }

    suspend fun setAppCategoryOverride(packageName: String, category: ShadeCategory?) {
        context.dataStore.edit { prefs ->
            val raw = prefs[APP_CATEGORY_OVERRIDES_KEY].orEmpty()
            val current = if (raw.isBlank()) mutableMapOf()
            else {
                raw.split(",").mapNotNull { entry ->
                    val parts = entry.split("=")
                    if (parts.size == 2) parts[0].trim() to parts[1].trim() else null
                }.toMap().toMutableMap()
            }
            if (category != null) {
                current[packageName] = category.name
            } else {
                current.remove(packageName)
            }
            prefs[APP_CATEGORY_OVERRIDES_KEY] = current.entries.joinToString(",") { "${it.key}=${it.value}" }
        }
    }

    suspend fun clearAppCategoryOverrides() {
        context.dataStore.edit { prefs ->
            prefs.remove(APP_CATEGORY_OVERRIDES_KEY)
        }
    }
}
