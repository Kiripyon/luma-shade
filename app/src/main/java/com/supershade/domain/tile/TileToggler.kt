package com.supershade.domain.tile

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.provider.Settings
import com.supershade.service.NotificationCollector
import com.supershade.settings.ShadeSettings
import com.supershade.shizuku.StatusBarGovernor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val STATEFUL_EXACT = setOf("night", "extra_dim", "datasaver", "wifi", "cameratoggle", "mictoggle")

class TileToggler(
    private val context: Context,
    private val governor: StatusBarGovernor,
    private val tileRepo: TileRepository? = null,
    private val settings: ShadeSettings? = null,
    private val audioRepo: com.supershade.domain.audio.AudioRepository? = null,
) {
    private val coroutineScope = CoroutineScope(Dispatchers.IO)
    @Volatile private var preferredTorchLevel: Int = 0

    init {
        settings?.let { s ->
            coroutineScope.launch {
                s.torchStrengthLevel.collect { preferredTorchLevel = it }
            }
        }
    }
    suspend fun toggle(tile: TileDefinition) {
        val id = tile.id.lowercase()
        val newState = !tile.isActive

        // Optimistically update visual state immediately so touch feels instant
        // (App tiles have no state Luma can read, so they don't flip.)
        if (id != "wallet" && !tile.id.startsWith("custom(")) tileRepo?.setTileActiveOptimistic(tile.id, newState)

        try {
            // Another app's tile: press it the way Android's Quick Settings would.
            AppTiles.componentOf(tile.id)?.let { component ->
                toggleAppTile(component)
                return
            }
            // Tiles matched by exact id first: the loose name checks below used to send
            // Night Light → Dark Mode, Data Saver → Mobile Data, Protect Battery → Battery
            // Saver, and never reached Extra Dim. Anything handled here returns.
            if (handleExact(canonicalTileId(tile.id), tile, newState)) return
            when {
                // Flashlight: direct CameraManager
                id.contains("flashlight") -> toggleFlashlight(newState)

                // Auto-Rotate: direct Settings.System if WRITE_SETTINGS granted, else Shizuku or Settings
                id.contains("rotation") || id.contains("rotationlock") -> {
                    if (governor.canRunPrivileged) {
                        governor.runShell("settings", "put", "system", "accelerometer_rotation", if (newState) "1" else "0")
                    } else if (Settings.System.canWrite(context)) {
                        try {
                            Settings.System.putInt(
                                context.contentResolver,
                                Settings.System.ACCELEROMETER_ROTATION,
                                if (newState) 1 else 0
                            )
                        } catch (_: Exception) {}
                    } else {
                        launchWriteSettingsOrSettings(tile)
                    }
                    tileRepo?.reload()
                }

                // Do Not Disturb: direct NotificationManager or NotificationCollector listener
                id.contains("dnd") || id.contains("donotdisturb") -> {
                    if (governor.canRunPrivileged) {
                        governor.runShell("cmd", "notification", "set_dnd", if (newState) "on" else "off")
                    } else {
                        val filter = if (newState) android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY
                                     else android.app.NotificationManager.INTERRUPTION_FILTER_ALL
                        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
                        if (nm?.isNotificationPolicyAccessGranted == true) {
                            try { nm.setInterruptionFilter(filter) } catch (_: Exception) {}
                        } else {
                            try {
                                NotificationCollector.instance?.requestInterruptionFilter(filter)
                            } catch (_: Exception) {
                                openSettings(tile)
                            }
                        }
                    }
                }

                // Sound Mode / Mute: direct AudioRepository ringer cycling (Normal -> Vibrate -> Silent)
                id.contains("mute") || id.contains("sound") -> {
                    if (audioRepo != null) {
                        audioRepo.cycleRingerMode()
                    } else {
                        val am = context.getSystemService(android.media.AudioManager::class.java)
                        val nm = context.getSystemService(android.app.NotificationManager::class.java)
                        val hasDnd = nm?.isNotificationPolicyAccessGranted == true
                        try {
                            when (am.ringerMode) {
                                android.media.AudioManager.RINGER_MODE_NORMAL -> am.ringerMode = android.media.AudioManager.RINGER_MODE_VIBRATE
                                android.media.AudioManager.RINGER_MODE_VIBRATE -> {
                                    if (hasDnd) {
                                        am.ringerMode = android.media.AudioManager.RINGER_MODE_SILENT
                                    } else {
                                        am.ringerMode = android.media.AudioManager.RINGER_MODE_NORMAL
                                    }
                                }
                                else -> am.ringerMode = android.media.AudioManager.RINGER_MODE_NORMAL
                            }
                        } catch (_: Exception) {
                            openSettings(tile)
                        }
                    }
                    tileRepo?.reload()
                }

                // Battery / Power Saver mode
                id.contains("battery") || id.contains("batterymode") -> {
                    if (governor.canRunPrivileged) {
                        governor.runShell("cmd", "power", "set-mode", if (newState) "1" else "0")
                    } else {
                        val intent = Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try { launch(intent) } catch (_: Exception) { openSettings(tile) }
                    }
                    tileRepo?.reload()
                }

                // Master Sync: direct ContentResolver
                id.contains("sync") -> {
                    try {
                        android.content.ContentResolver.setMasterSyncAutomatically(newState)
                    } catch (_: Exception) {
                        openSettings(tile)
                    }
                }

                // Internet / Wi-Fi / Mobile Data: Shizuku privileged or native Floating Internet Panel
                id.contains("wifi") || id.contains("internet") || id.contains("cell") || id.contains("data") -> {
                    if (governor.canRunPrivileged) {
                        if (id.contains("cell") || id.contains("data")) {
                            governor.runShell("svc", "data", if (newState) "enable" else "disable")
                        } else {
                            governor.runShell("svc", "wifi", if (newState) "enable" else "disable")
                        }
                    } else {
                        try {
                            val panelIntent = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            launch(panelIntent)
                        } catch (_: Exception) {
                            openSettings(tile)
                        }
                    }
                }

                // NFC: Shizuku privileged or native Floating NFC Panel
                id.contains("nfc") -> {
                    if (governor.canRunPrivileged) {
                        governor.runShell("svc", "nfc", if (newState) "enable" else "disable")
                    } else {
                        try {
                            val panelIntent = Intent(Settings.Panel.ACTION_NFC)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            launch(panelIntent)
                        } catch (_: Exception) {
                            openSettings(tile)
                        }
                    }
                }

                // Volume: native Floating Volume Panel
                id.contains("volume") -> {
                    try {
                        val panelIntent = Intent(Settings.Panel.ACTION_VOLUME)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        launch(panelIntent)
                    } catch (_: Exception) {
                        openSettings(tile)
                    }
                }

                // Bluetooth: Shizuku privileged (svc bluetooth) or Intent request enable
                id.contains("bt") || id.contains("bluetooth") -> {
                    if (governor.canRunPrivileged) {
                        governor.runShell("svc", "bluetooth", if (newState) "enable" else "disable")
                    } else if (newState) {
                        try {
                            val intent = Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            launch(intent)
                        } catch (_: Exception) {
                            openSettings(tile)
                        }
                    } else {
                        openSettings(tile)
                    }
                }

                // Airplane Mode: Shizuku privileged or internet connectivity panel
                id.contains("airplane") -> {
                    if (governor.canRunPrivileged) {
                        governor.runShell("cmd", "connectivity", "airplane-mode", if (newState) "enable" else "disable")
                    } else {
                        try {
                            val panelIntent = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            launch(panelIntent)
                        } catch (_: Exception) {
                            openSettings(tile)
                        }
                    }
                }

                // Hotspot / Tethering: Shizuku privileged or native tether settings
                id.contains("hotspot") -> {
                    if (governor.canRunPrivileged) {
                        governor.runShell("cmd", "connectivity", "tether", if (newState) "start-tethering" else "stop-tethering")
                    } else {
                        try {
                            val tetherIntent = Intent("android.settings.TETHER_SETTINGS")
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            launch(tetherIntent)
                        } catch (_: Exception) {
                            openSettings(tile)
                        }
                    }
                }

                // Dark Mode: Shizuku privileged or display settings
                id.contains("dark") || id.contains("uimodenight") -> {
                    if (governor.canRunPrivileged) {
                        governor.runShell("cmd", "uimode", "night", if (newState) "yes" else "no")
                    } else {
                        openSettings(tile)
                    }
                }

                // Location: Shizuku privileged or location source settings
                id.contains("location") -> {
                    if (governor.canRunPrivileged) {
                        governor.runShell("cmd", "location", "set-location-enabled", if (newState) "true" else "false")
                    } else {
                        openSettings(tile)
                    }
                }

                // Battery Saver: Shizuku privileged or battery settings
                id.contains("battery") || id.contains("batterymode") -> {
                    if (governor.canRunPrivileged) {
                        governor.setBatterySaver(newState)
                    } else {
                        openSettings(tile)
                    }
                }

                // Extra Dim / Reduce Bright Colors
                id.contains("reducebright") || id.contains("extradim") -> {
                    if (governor.canRunPrivileged) {
                        governor.setExtraDim(newState)
                    } else {
                        openSettings(tile)
                    }
                }

                // Eye Comfort Shield / Blue Light Filter
                id.contains("bluelight") || id.contains("eyecomfort") -> {
                    if (governor.canRunPrivileged) {
                        governor.putSetting("system", "blue_light_filter", if (newState) "1" else "0")
                        governor.putSetting("secure", "night_display_activated", if (newState) "1" else "0")
                    } else {
                        openSettings(tile)
                    }
                }

                // Always On Display
                id.contains("aod") || id.contains("alwayson") -> {
                    if (governor.canRunPrivileged) {
                        governor.setAlwaysOnDisplay(newState)
                    } else {
                        val component = tile.componentName ?: tile.id
                        governor.clickTile(component)
                    }
                }

                // Dolby Atmos
                id.contains("dolby") -> {
                    if (governor.canRunPrivileged) {
                        governor.clickTile("com.sec.android.app.soundalive/.DolbyTile")
                    } else {
                        openSettings(tile)
                    }
                }

                // Caffeinate / Screen Timeout cycle (30s -> 2m -> 5m -> 10m -> 30m -> 30s)
                id.contains("caffeinate") || id.contains("caffeine") -> {
                    val currentTimeout = try {
                        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30000)
                    } catch (_: Exception) { 30000 }
                    val nextTimeout = when {
                        currentTimeout < 120_000   -> 120_000    // to 2m
                        currentTimeout < 300_000   -> 300_000    // to 5m
                        currentTimeout < 600_000   -> 600_000    // to 10m
                        currentTimeout < 1_800_000 -> 1_800_000  // to 30m
                        else                       -> 30_000     // wrap to 30s
                    }
                    if (governor.canRunPrivileged) {
                        governor.runShell("settings", "put", "system", "screen_off_timeout", nextTimeout.toString())
                    } else if (Settings.System.canWrite(context)) {
                        try {
                            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, nextTimeout)
                        } catch (_: Exception) {}
                    } else {
                        launchWriteSettingsOrSettings(tile)
                    }
                    tileRepo?.reload()
                }

                tile.capability == TileCapability.FULL_TOGGLE && governor.canRunPrivileged -> {
                    togglePrivileged(tile)
                }

                tile.id.equals("wallet", ignoreCase = true) -> openWallet(tile)

                else -> openSettings(tile)
            }
        } finally {
            // Confirm actual hardware state after driver applies change
            delay(250L)
            tileRepo?.refreshActiveStates()
        }
    }

    private fun launchWriteSettingsOrSettings(tile: TileDefinition) {
        try {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = android.net.Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            launch(intent)
        } catch (_: Exception) {
            openSettings(tile)
        }
    }

    private fun toggleFlashlight(on: Boolean) {
        try {
            val cm = context.getSystemService(CameraManager::class.java)
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                val chars = cm.getCameraCharacteristics(cameraId)
                val maxStrength = chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                if (maxStrength > 1) {
                    if (on) {
                        val level = torchLevel(maxStrength)
                        cm.turnOnTorchWithStrengthLevel(cameraId, level)
                    } else {
                        cm.setTorchMode(cameraId, false)
                    }
                    return
                }
            }
            cm.setTorchMode(cameraId, on)
        } catch (_: Exception) {}
    }

    /** Extra Dim strength (0..100) via the secure setting the system tile uses; needs Shizuku. */
    fun setExtraDimLevel(level: Int) {
        if (!governor.canRunPrivileged) return
        coroutineScope.launch {
            governor.putSetting("secure", "reduce_bright_colors_level", level.coerceIn(0, 100).toString())
        }
    }

    /** The level the torch turns on at: the one picked on the slider, else full. */
    fun torchLevel(max: Int): Int = if (preferredTorchLevel <= 0) max else preferredTorchLevel.coerceAtMost(max)

    fun setTorchStrength(level: Int) {
        preferredTorchLevel = level
        settings?.let { s ->
            coroutineScope.launch { s.setTorchStrengthLevel(level) }
        }
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) return
        try {
            val cm = context.getSystemService(CameraManager::class.java)
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return
            val chars = cm.getCameraCharacteristics(cameraId)
            val maxStrength = chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
            if (maxStrength > 1) {
                val clamped = level.coerceIn(1, maxStrength)
                cm.turnOnTorchWithStrengthLevel(cameraId, clamped)
            }
        } catch (_: Exception) {}
    }

    fun getTorchMaxStrength(): Int {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) return 1
        return try {
            val cm = context.getSystemService(CameraManager::class.java)
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return 1
            cm.getCameraCharacteristics(cameraId)
                .get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
        } catch (_: Exception) {
            1
        }
    }

    private suspend fun togglePrivileged(tile: TileDefinition) {
        val id = tile.id.lowercase()
        val newState = !tile.isActive

        when {
            id.contains("wifi") || id.contains("internet") -> {
                governor.runShell("svc", "wifi", if (newState) "enable" else "disable")
            }
            id.contains("bt") || id.contains("bluetooth") -> {
                governor.runShell("svc", "bluetooth", if (newState) "enable" else "disable")
            }
            id.contains("dark") || id.contains("uimodenight") || id.contains("night") -> {
                governor.runShell("cmd", "uimode", "night", if (newState) "yes" else "no")
            }
            id.contains("rotation") || id.contains("rotationlock") -> {
                governor.runShell("settings", "put", "system", "accelerometer_rotation", if (newState) "1" else "0")
            }
            id.contains("airplane") -> {
                governor.runShell("cmd", "connectivity", "airplane-mode", if (newState) "enable" else "disable")
            }
            id.contains("location") -> {
                governor.runShell("cmd", "location", "set-location-enabled", if (newState) "true" else "false")
            }
            id.contains("nfc") -> {
                governor.runShell("svc", "nfc", if (newState) "enable" else "disable")
            }
            id.contains("cell") || id.contains("cellular") || id.contains("data") -> {
                governor.runShell("svc", "data", if (newState) "enable" else "disable")
            }
            id.contains("dnd") || id.contains("donotdisturb") -> {
                governor.runShell("cmd", "notification", "set_dnd", if (newState) "on" else "off")
            }
            id.contains("battery") || id.contains("batterymode") -> {
                governor.runShell("cmd", "power", "set-mode", if (newState) "1" else "0")
            }
            else -> {
                val component = tile.componentName ?: tile.id
                governor.clickTile(component)
            }
        }
    }

    private val addedToSystemQs = HashSet<String>()

    /**
     * With Shizuku: make sure Android's own Quick Settings has the tile (its "click" only reaches
     * tiles it has), then click it, so the app's tile does exactly what it does there. Without
     * Shizuku: open the app instead.
     */
    private suspend fun toggleAppTile(component: String) {
        if (governor.canRunPrivileged) {
            if (component !in addedToSystemQs) {
                val current = governor.getCurrentTiles()
                if (!current.contains("custom($component)")) governor.runShell("cmd", "statusbar", "add-tile", component)
                addedToSystemQs += component
            }
            if (governor.clickTile(component)) return
        }
        val pkg = component.substringBefore('/')
        if (!launchFirstApp(pkg)) {
            launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$pkg")))
        }
    }

    private val isSamsung = android.os.Build.MANUFACTURER.equals("samsung", ignoreCase = true)

    /** Opens the first of [packages] that is installed. */
    private fun launchFirstApp(vararg packages: String): Boolean {
        val pm = context.packageManager
        for (pkg in packages) {
            val intent = pm.getLaunchIntentForPackage(pkg) ?: continue
            if (runCatching { launch(intent.addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)) }.isSuccess) return true
        }
        return false
    }

    /** Starts the first intent that resolves and launches. */
    private fun launchFirst(vararg intents: Intent?): Boolean {
        for (intent in intents) {
            if (intent == null) continue
            if (runCatching { launch(intent) }.isSuccess) return true
        }
        return false
    }

    private suspend fun handleExact(cid: String, tile: TileDefinition, newState: Boolean): Boolean {
        val priv = governor.canRunPrivileged
        when (cid) {
            "night" -> {
                // Night Light (warm screen) — not Dark Mode.
                if (!(priv && governor.putSetting("secure", "night_display_activated", if (newState) "1" else "0"))) {
                    launchFirst(Intent("android.settings.NIGHT_DISPLAY_SETTINGS"), Intent(Settings.ACTION_DISPLAY_SETTINGS))
                }
            }
            "extra_dim" -> {
                if (!(priv && governor.setExtraDim(newState))) {
                    launchFirst(Intent("android.settings.REDUCE_BRIGHT_COLORS_SETTINGS"), Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            }
            "datasaver" -> {
                if (!(priv && governor.runShell("cmd", "netpolicy", "set", "restrict-background", if (newState) "true" else "false"))) {
                    launchFirst(Intent("android.settings.DATA_SAVER_SETTINGS"), Intent(Settings.ACTION_DATA_USAGE_SETTINGS))
                }
            }
            "hotspot" -> {
                // There is no shell command that starts the hotspot with the user's saved
                // settings, so open the hotspot screen.
                launchFirst(Intent("android.settings.TETHER_SETTINGS"), Intent(Settings.ACTION_WIRELESS_SETTINGS))
            }
            "alarm" -> launchFirst(Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS))
            "controls" -> {
                launchFirst(Intent("android.intent.action.VIEW_CONTROLS")) ||
                    launchFirstApp("com.google.android.apps.chromecast.app", "com.samsung.android.oneconnect") ||
                    launchFirst(Intent(Settings.ACTION_SETTINGS))
            }
            "quick_share" -> {
                launchFirst(Intent("com.google.android.gms.RECEIVE_NEARBY")) ||
                    launchFirstApp("com.samsung.android.app.sharelive") ||
                    launchFirst(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            }
            "link_to_windows" -> {
                launchFirstApp("com.microsoft.appmanager") ||
                    launchFirst(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=com.microsoft.appmanager")))
            }
            "qr_code_scanner" -> {
                // The system's own QR scanner (as used by Android's QR tile), then Lens, then camera.
                val systemScanner = if (priv) {
                    governor.runShellOutput("cmd", "device_config", "get", "systemui", "default_qr_code_scanner")
                        .trim().takeIf { it.contains('/') }
                        ?.let { android.content.ComponentName.unflattenFromString(it) }
                        ?.let { Intent().setComponent(it) }
                } else null
                launchFirst(systemScanner) ||
                    launchFirstApp("com.google.ar.lens") ||
                    launchFirst(Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            }
            "notes" -> {
                launchFirst(Intent("android.intent.action.CREATE_NOTE")) ||
                    launchFirstApp("com.samsung.android.app.notes", "com.google.android.keep")
            }
            "cameratoggle", "mictoggle" -> {
                // With Shizuku, flip Android's Camera/Mic access switch directly; otherwise (or
                // if this phone doesn't allow it) open the privacy settings.
                val sensor = if (cid == "cameratoggle") SensorPrivacyState.CAMERA else SensorPrivacyState.MICROPHONE
                if (!(priv && SensorPrivacyState.setAccessAllowed(governor, sensor, newState))) {
                    launchFirst(Intent(Settings.ACTION_PRIVACY_SETTINGS), Intent(Settings.ACTION_SECURITY_SETTINGS))
                }
            }
            "sensors_off" -> {
                launchFirst(
                    Intent(if (cid == "sensors_off") Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS else Settings.ACTION_PRIVACY_SETTINGS),
                    Intent(Settings.ACTION_SECURITY_SETTINGS),
                )
            }
            "screenrecord" -> {
                // Android's own recorder can only be started from its own Quick Settings, so
                // Luma records itself. Tapping again while recording stops it.
                if (com.supershade.recording.ScreenRecordService.isRecording.value) {
                    com.supershade.recording.ScreenRecordService.stop(context)
                } else {
                    launch(com.supershade.recording.ScreenRecordActivity.intent(context))
                }
            }
            "protect_battery", "powershare" -> launchFirst(Intent(Intent.ACTION_POWER_USAGE_SUMMARY), Intent(Settings.ACTION_SETTINGS))
            "work" -> launchFirst(Intent(Settings.ACTION_SYNC_SETTINGS))
            "onehanded" -> launchFirst(Intent("android.settings.action.ONE_HANDED_SETTINGS"), Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            "hearing_devices" -> launchFirst(Intent("android.settings.HEARING_DEVICES_SETTINGS"), Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            "font_scaling" -> launchFirst(Intent("android.settings.TEXT_READING_SETTINGS"), Intent(Settings.ACTION_DISPLAY_SETTINGS))
            "modes" -> {
                launchFirstApp("com.samsung.android.app.routines") ||
                    launchFirst(Intent("android.settings.AUTOMATIC_ZEN_RULE_SETTINGS"), Intent("android.settings.ZEN_MODE_SETTINGS"))
            }
            "smart_view" -> launchFirstApp("com.samsung.android.smartmirroring") || launchFirst(Intent(Settings.ACTION_CAST_SETTINGS))
            "secure_folder" -> launchFirstApp("com.samsung.knox.securefolder")
            "kids_mode" -> launchFirstApp("com.samsung.android.kidsinstaller")
            "voicenote" -> launchFirstApp("com.sec.android.app.voicenote", "com.google.android.apps.recorder")
            "smartthings" -> launchFirstApp("com.samsung.android.oneconnect")
            "wallet" -> openWallet(tile)
            "wifi" -> if (priv && governor.runShell("cmd", "wifi", "set-wifi-enabled", if (newState) "enabled" else "disabled")) Unit else return false
            else -> return false
        }
        if (cid in STATEFUL_EXACT) tileRepo?.refreshActiveStates()
        return true
    }

    /** Samsung-only tiles: hidden from the "add tiles" list on other phones. */
    val samsungOnlyTiles = setOf(
        "smart_view", "dolby", "secure_folder", "protect_battery", "kids_mode", "dex", "music_share", "powershare",
    )
    fun isTileAvailable(cid: String): Boolean = isSamsung || cid !in samsungOnlyTiles

    /**
     * Set by the shade: called whenever a tile opens a screen, so the shade closes instead of
     * covering what was just opened.
     */
    @Volatile
    var onActivityLaunched: (() -> Unit)? = null

    /** Starts an activity from the shade (background-start opt-in) and closes the shade. */
    private fun launch(intent: Intent) {
        context.startActivity(
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            com.supershade.util.PendingIntents.launchOptions(),
        )
        onActivityLaunched?.invoke()
    }

    /**
     * Wallet: open the default tap-to-pay app (Settings → Contactless payments), falling back
     * to Google Wallet / Samsung Wallet if one is installed.
     */
    private fun openWallet(tile: TileDefinition) {
        val pm = context.packageManager
        val defaultPkg = runCatching {
            Settings.Secure.getString(context.contentResolver, "nfc_payment_default_component")
                ?.let { android.content.ComponentName.unflattenFromString(it)?.packageName }
        }.getOrNull()
        val candidates = listOfNotNull(
            defaultPkg,
            "com.google.android.apps.walletnfcrel",   // Google Wallet
            "com.samsung.android.spay",                // Samsung Wallet
        )
        for (pkg in candidates) {
            val intent = pm.getLaunchIntentForPackage(pkg) ?: continue
            try {
                launch(intent.addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))
                return
            } catch (_: Exception) {}
        }
        try {
            launch(Intent(Settings.ACTION_NFC_PAYMENT_SETTINGS))
        } catch (_: Exception) {
            openSettings(tile)
        }
    }

    private fun openSettings(tile: TileDefinition) {
        val action = tile.settingsAction ?: when (tile.id.lowercase()) {
            "location" -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
            "battery", "batterymode" -> Intent.ACTION_POWER_USAGE_SUMMARY
            "vpn" -> Settings.ACTION_VPN_SETTINGS
            "cast" -> Settings.ACTION_CAST_SETTINGS
            "volume" -> Settings.ACTION_SOUND_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        try {
            launch(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {}
    }
}
