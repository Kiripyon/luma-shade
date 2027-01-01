package com.supershade.viewmodel

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.supershade.domain.brightness.BrightnessRepository
import com.supershade.domain.media.MediaRepository
import com.supershade.domain.media.MediaState
import com.supershade.domain.notification.NotificationRepository
import com.supershade.domain.notification.model.ShadeCategory
import com.supershade.domain.tile.DEFAULT_TILES
import com.supershade.domain.tile.KNOWN_TILES
import com.supershade.domain.tile.TileCapability
import com.supershade.domain.tile.TILE_COMPONENTS
import com.supershade.domain.tile.TILE_SETTINGS_ACTIONS
import com.supershade.domain.tile.TileDefinition
import com.supershade.domain.tile.TileRepository
import com.supershade.domain.tile.TileToggler
import com.supershade.domain.tile.canonicalTileId
import com.supershade.domain.tile.humanizeTileLabel
import com.supershade.settings.ShadeSettings
import com.supershade.shizuku.StatusBarGovernor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ShadeViewModel(
    private val context: Context,
    private val notificationRepo: NotificationRepository,
    private val tileRepo: TileRepository,
    private val tileToggler: TileToggler,
    private val mediaRepo: MediaRepository,
    private val brightnessRepo: BrightnessRepository,
    private val settings: ShadeSettings,
    private val governor: StatusBarGovernor,
    private val audioRepo: com.supershade.domain.audio.AudioRepository? = null,
    private val systemStatusRepo: com.supershade.domain.system.SystemStatusRepository? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(ShadeState())
    val state: StateFlow<ShadeState> = _state.asStateFlow()

    private var positionTickerJob: Job? = null
    private var brightnessJob: Job? = null

    // These must stay above init: its collectors can run at once, and even a lazy property
    // is null until the constructor reaches its line.
    private val quietDnd by lazy { com.supershade.domain.rules.QuietHoursDnd(context) }
    private val historyStore by lazy {
        com.supershade.domain.notification.DismissedHistoryStore(java.io.File(context.filesDir, "dismissed_history.json"))
    }

    init {
        brightnessRepo.brightness
            .onEach { b -> _state.update { it.copy(brightness = b) } }
            .launchIn(viewModelScope)

        systemStatusRepo?.batteryState
            ?.onEach { bs ->
                _state.update { current ->
                    current.copy(
                        statusBar = current.statusBar.copy(
                            batteryPct = bs.levelPct,
                            isCharging = bs.isCharging
                        )
                    )
                }
            }
            ?.launchIn(viewModelScope)

        notificationRepo.notifications
            .onEach { notifications ->
                _state.update { current ->
                    current.copy(
                        allNotifications = notifications,
                        visibleNotifications = filterFor(notifications, current.selectedCategory, current.hiddenChannels, current.hideOngoingNotifications)
                    )
                }
            }
            .launchIn(viewModelScope)

        notificationRepo.dismissedHistory
            .onEach { history -> _state.update { it.copy(dismissedHistory = history) } }
            .launchIn(viewModelScope)

        notificationRepo.pinnedKeys
            .onEach { pins -> _state.update { it.copy(pinnedKeys = pins) } }
            .launchIn(viewModelScope)

        notificationRepo.lastDismissed
            .onEach { last -> _state.update { it.copy(lastDismissedNotification = last) } }
            .launchIn(viewModelScope)

        notificationRepo.snoozedRecords
            .onEach { snoozes -> _state.update { it.copy(snoozedRecords = snoozes) } }
            .launchIn(viewModelScope)

        settings.hiddenChannels
            .onEach { channels ->
                _state.update { current ->
                    current.copy(
                        hiddenChannels = channels,
                        visibleNotifications = filterFor(current.allNotifications, current.selectedCategory, channels, current.hideOngoingNotifications)
                    )
                }
            }
            .launchIn(viewModelScope)

        // Digest times; at each one, re-filter so held notifications appear together.
        settings.digestTimes
            .onEach { t ->
                com.supershade.domain.rules.Digest.times = t
                _state.update { current ->
                    current.copy(visibleNotifications = filterFor(current.allNotifications, current.selectedCategory))
                }
            }
            .launchIn(viewModelScope)
        viewModelScope.launch {
            while (true) {
                val wait = (com.supershade.domain.rules.Digest.nextRelease() - System.currentTimeMillis()).coerceIn(1_000L, 6 * 60 * 60_000L)
                kotlinx.coroutines.delay(wait + 500L)
                _state.update { current ->
                    current.copy(visibleNotifications = filterFor(current.allNotifications, current.selectedCategory))
                }
            }
        }

        settings.appRules
            .onEach { rules ->
                com.supershade.domain.rules.AppRules.current = rules
                _state.update { current ->
                    current.copy(visibleNotifications = filterFor(current.allNotifications, current.selectedCategory))
                }
            }
            .launchIn(viewModelScope)

        startHistoryPersistence()
        startQuietHoursDnd()

        settings.keywordRules
            .onEach { rules ->
                com.supershade.domain.rules.KeywordRules.current = rules
                _state.update { current ->
                    current.copy(visibleNotifications = filterFor(current.allNotifications, current.selectedCategory))
                }
            }
            .launchIn(viewModelScope)

        settings.swipeSensitivity
            .onEach { com.supershade.ui.shade.SwipeTuning.sensitivity = it }
            .launchIn(viewModelScope)

        settings.groupByApp
            .onEach { com.supershade.ui.shade.NotificationGrouping.byApp = it }
            .launchIn(viewModelScope)
        settings.nowBarEnabled
            .onEach { com.supershade.ui.shade.NotificationGrouping.nowBar = it }
            .launchIn(viewModelScope)

        settings.hideSilentNotifications
            .onEach { hide ->
                _state.update { current ->
                    current.copy(
                        hideSilentNotifications = hide,
                        visibleNotifications = filterFor(current.allNotifications, current.selectedCategory,
                            current.hiddenChannels, current.hideOngoingNotifications, hideSilent = hide)
                    )
                }
            }
            .launchIn(viewModelScope)

        settings.hideOngoingNotifications
            .onEach { hide ->
                _state.update { current ->
                    current.copy(
                        hideOngoingNotifications = hide,
                        visibleNotifications = filterFor(current.allNotifications, current.selectedCategory, current.hiddenChannels, hide)
                    )
                }
            }
            .launchIn(viewModelScope)

        tileRepo.tiles
            .onEach { tiles -> _state.update { it.copy(tiles = tiles) } }
            .launchIn(viewModelScope)

        combine(mediaRepo.media, notificationRepo.voiceRecorderNotification) { media, voiceNote ->
            if (media != null && media.isPlaying) {
                media
            } else if (voiceNote != null) {
                val isPaused = voiceNote.title.contains("Pause", ignoreCase = true) ||
                    voiceNote.text.contains("Pause", ignoreCase = true) ||
                    voiceNote.actions.any { it.label.contains("Resume", ignoreCase = true) || it.label.contains("Record", ignoreCase = true) }
                val playPauseAction = voiceNote.actions.firstOrNull {
                    it.label.contains("Pause", ignoreCase = true) ||
                        it.label.contains("Resume", ignoreCase = true) ||
                        it.label.contains("Record", ignoreCase = true)
                } ?: voiceNote.actions.firstOrNull()
                val stopAction = voiceNote.actions.firstOrNull {
                    it.label.contains("Stop", ignoreCase = true) ||
                        it.label.contains("Save", ignoreCase = true) ||
                        it.label.contains("Done", ignoreCase = true)
                }

                MediaState(
                    title = voiceNote.title.ifBlank { "Voice Recorder" },
                    artist = voiceNote.text.ifBlank { "Recording" },
                    album = "Voice Note",
                    albumArt = voiceNote.picture,
                    isPlaying = !isPaused,
                    packageName = voiceNote.packageName,
                    isRecording = true,
                    customPlayPauseAction = {
                        com.supershade.util.PendingIntents.send(playPauseAction?.pendingIntent, what = "recorder play/pause")
                    },
                    customStopAction = {
                        com.supershade.util.PendingIntents.send(stopAction?.pendingIntent, what = "recorder stop")
                    },
                )
            } else {
                media
            }
        }
        .onEach { media ->
            val shown = visibleMedia(media)
            _state.update { it.copy(media = shown) }
            updatePositionTicker(shown)
        }
        .launchIn(viewModelScope)

        settings.theme
            .onEach { t -> _state.update { it.copy(theme = t) } }
            .launchIn(viewModelScope)

        settings.darkThemeMode
            .onEach { m -> _state.update { it.copy(darkThemeMode = m) } }
            .launchIn(viewModelScope)

        settings.accentColor
            .onEach { a -> _state.update { it.copy(accentColor = a) } }
            .launchIn(viewModelScope)

        settings.tileShape
            .onEach { shape -> _state.update { it.copy(tileShape = shape) } }
            .launchIn(viewModelScope)

        settings.tileSize
            .onEach { size -> _state.update { it.copy(tileSize = size) } }
            .launchIn(viewModelScope)

        settings.tileColumns
            .onEach { cols -> _state.update { it.copy(tileColumns = cols) } }
            .launchIn(viewModelScope)

        settings.showWideCards
            .onEach { show -> _state.update { it.copy(showWideCards = show) } }
            .launchIn(viewModelScope)

        settings.cardBorderWidth
            .onEach { width -> _state.update { it.copy(cardBorderWidth = width) } }
            .launchIn(viewModelScope)

        settings.splitGestureMode
            .onEach { mode -> _state.update { it.copy(splitGestureMode = mode) } }
            .launchIn(viewModelScope)

        settings.showPanelSwitcherPill
            .onEach { show -> _state.update { it.copy(showPanelSwitcherPill = show) } }
            .launchIn(viewModelScope)

        settings.backdropTheme
            .onEach { backdrop -> _state.update { it.copy(backdropTheme = backdrop) } }
            .launchIn(viewModelScope)

        settings.backdropOpacity
            .onEach { opacity -> _state.update { it.copy(backdropOpacity = opacity) } }
            .launchIn(viewModelScope)

        settings.notificationDensity
            .onEach { density -> _state.update { it.copy(notificationDensity = density) } }
            .launchIn(viewModelScope)

        settings.deviceControlMode
            .onEach { mode -> _state.update { it.copy(deviceControlMode = mode) } }
            .launchIn(viewModelScope)

        settings.monetAccentStrength
            .onEach { strength -> _state.update { it.copy(monetAccentStrength = strength) } }
            .launchIn(viewModelScope)

        governor.isCommanderConnected
            .onEach { connected -> _state.update { it.copy(isShizukuConnected = connected) } }
            .launchIn(viewModelScope)

        settings.classificationMode
            .onEach { mode ->
                _state.update { it.copy(classificationMode = mode) }
                notificationRepo.updateClassificationConfig(mode, _state.value.appCategoryOverrides)
                val validCats = com.supershade.settings.categoriesForMode(mode)
                if (validCats.isNotEmpty() && _state.value.selectedCategory !in validCats) {
                    _state.update { it.copy(selectedCategory = ShadeCategory.All) }
                }
            }
            .launchIn(viewModelScope)

        settings.showCategoryBar
            .onEach { show -> _state.update { it.copy(showCategoryBar = show) } }
            .launchIn(viewModelScope)

        settings.appCategoryOverrides
            .onEach { overrides ->
                _state.update { it.copy(appCategoryOverrides = overrides) }
                notificationRepo.updateClassificationConfig(_state.value.classificationMode, overrides)
            }
            .launchIn(viewModelScope)
    }

    /**
     * Media cards now advance the playback position locally (see rememberLivePosition), so
     * the shade-wide state no longer changes every second while music plays. Kept as a
     * stopper for any ticker still running.
     */
    @Suppress("UNUSED_PARAMETER")
    private fun updatePositionTicker(media: MediaState?) {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    @Suppress("unused")
    private fun legacyPositionTicker(media: MediaState?) {
        if (media == null || !media.isPlaying || media.duration <= 0 || !_state.value.isOpen) {
            positionTickerJob?.cancel()
            positionTickerJob = null
            return
        }
        // Always cancel and restart to re-seed position from the latest MediaState
        positionTickerJob?.cancel()
        positionTickerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                if (!_state.value.isOpen) break
                _state.update { s ->
                    val current = s.media ?: return@update s
                    if (!current.isPlaying) return@update s
                    val newPos = (current.position + 1000L).coerceAtMost(current.duration)
                    s.copy(media = current.copy(position = newPos))
                }
            }
        }
    }

    private var lastOpenRefreshMs = 0L

    fun open(expandQs: Boolean = false) {
        _state.update {
            it.copy(
                isOpen = true,
                isQsExpanded = expandQs,
                activePanel = if (expandQs) ShadePanel.QUICK_SETTINGS else ShadePanel.NOTIFICATIONS,
            )
        }
        // Nothing below may block the frame that starts the opening motion: state already
        // arrives through listeners, so these are consistency refreshes. They run after
        // the current main-thread message (or off the main thread) instead of inline.
        viewModelScope.launch(Dispatchers.IO) {
            val b = brightnessRepo.getCurrent()
            _state.update { it.copy(brightness = b) }
        }
        viewModelScope.launch {
            mediaRepo.refresh()
            tileRepo.reload()
            // A full notification re-scan is only a safety net for missed listener
            // callbacks; do it at most every 30 s instead of on every swipe.
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - lastOpenRefreshMs > 30_000L) {
                lastOpenRefreshMs = now
                notificationRepo.refresh()
            }
        }
    }

    fun setQsExpanded(expanded: Boolean) {
        _state.update {
            it.copy(
                isQsExpanded = expanded,
                activePanel = if (expanded) ShadePanel.QUICK_SETTINGS else ShadePanel.NOTIFICATIONS,
            )
        }
    }

    fun setActivePanel(panel: ShadePanel) {
        _state.update {
            it.copy(
                activePanel = panel,
                isQsExpanded = (panel == ShadePanel.QUICK_SETTINGS),
            )
        }
    }

    fun close() {
        // The long-press panel doesn't carry over to the next time the shade opens.
        _state.update { it.copy(isOpen = false, isQsExpanded = false, activeTileDetail = null) }
        positionTickerJob?.cancel()
        positionTickerJob = null
        brightnessJob?.cancel()
        brightnessJob = null
    }

    fun selectCategory(category: ShadeCategory) {
        _state.update { current ->
            current.copy(
                selectedCategory = category,
                visibleNotifications = filterFor(current.allNotifications, category, current.hiddenChannels)
            )
        }
    }

    fun hideNotificationChannel(pkg: String, channelId: String) {
        viewModelScope.launch { settings.hideChannel("$pkg/$channelId") }
    }

    fun unhideNotificationChannel(pkg: String, channelId: String) {
        viewModelScope.launch { settings.unhideChannel("$pkg/$channelId") }
    }

    init {
        // A tile that opens a screen (Wallet, settings panels, …) closes the shade so the
        // screen isn't hidden behind it.
        tileToggler.onActivityLaunched = { viewModelScope.launch { close() } }
    }

    fun toggleTile(tile: TileDefinition) {
        viewModelScope.launch { tileToggler.toggle(tile) }
    }

    fun moveTile(fromIndex: Int, toIndex: Int) {
        val currentTiles = _state.value.tiles.toMutableList()
        if (fromIndex in currentTiles.indices && toIndex in currentTiles.indices && fromIndex != toIndex) {
            val moved = currentTiles.removeAt(fromIndex)
            currentTiles.add(toIndex, moved)
            _state.update { it.copy(tiles = currentTiles) }
            viewModelScope.launch {
                settings.setEnabledTiles(currentTiles.map { it.id })
            }
        }
    }

    fun removeTile(tileId: String) {
        val canonical = canonicalTileId(tileId)
        val currentTiles = _state.value.tiles.filter { canonicalTileId(it.id) != canonical }
        _state.update { it.copy(tiles = currentTiles) }
        viewModelScope.launch {
            settings.setEnabledTiles(currentTiles.map { canonicalTileId(it.id) })
        }
    }

    fun addTile(tileId: String) {
        val canonical = canonicalTileId(tileId)
        if (_state.value.tiles.any { canonicalTileId(it.id) == canonical }) return
        val (label, capability) = KNOWN_TILES[canonical]
            ?: KNOWN_TILES[tileId]
            ?: (humanizeTileLabel(canonical) to TileCapability.FULL_TOGGLE)
        val newTile = TileDefinition(
            id = canonical,
            label = label,
            isActive = false,
            capability = capability,
            componentName = TILE_COMPONENTS[canonical] ?: TILE_COMPONENTS[tileId]
                ?: com.supershade.domain.tile.AppTiles.componentOf(tileId),
            settingsAction = TILE_SETTINGS_ACTIONS[canonical] ?: TILE_SETTINGS_ACTIONS[tileId],
            subtitle = null,
        )
        val updated = _state.value.tiles + newTile
        _state.update { it.copy(tiles = updated) }
        viewModelScope.launch {
            settings.setEnabledTiles(updated.map { canonicalTileId(it.id) })
            // Reload so app tiles get their real name and icon.
            if (com.supershade.domain.tile.AppTiles.componentOf(tileId) != null) tileRepo.reload()
        }
    }

    fun resetTiles() {
        viewModelScope.launch {
            settings.setEnabledTiles(DEFAULT_TILES.map { canonicalTileId(it) }.distinct())
        }
    }

    fun setDeviceControlMode(mode: com.supershade.settings.DeviceControlMode) {
        viewModelScope.launch {
            settings.setDeviceControlMode(mode)
        }
    }

    fun openTileDetail(tile: TileDefinition) {
        val id = tile.id.lowercase()
        when {
            id.contains("flashlight") -> {
                val max = tileToggler.getTorchMaxStrength()
                val current = if (_state.value.activeTileDetail?.type == TileDetailType.FLASHLIGHT) {
                    _state.value.activeTileDetail?.torchLevel ?: (if (tile.isActive) max else 1)
                } else {
                    if (tile.isActive) max else 1
                }
                _state.update {
                    it.copy(
                        activeTileDetail = TileDetailState(
                            type = TileDetailType.FLASHLIGHT,
                            title = "Flashlight",
                            subtitle = if (tile.isActive) "On • Level $current" else "Off",
                            isActive = tile.isActive,
                            torchLevel = current,
                            maxTorchLevel = max,
                            settingsAction = tile.settingsAction,
                        )
                    )
                }
            }
            id.contains("reducebright") || id.contains("extradim") || id.contains("extra_dim") -> {
                val level = runCatching {
                    android.provider.Settings.Secure.getInt(context.contentResolver, "reduce_bright_colors_level", 25)
                }.getOrDefault(25).coerceIn(0, 100)
                _state.update {
                    it.copy(
                        activeTileDetail = TileDetailState(
                            type = TileDetailType.EXTRA_DIM,
                            title = "Extra Dim",
                            subtitle = if (tile.isActive) "On • $level%" else "Off",
                            isActive = tile.isActive,
                            extraDimLevel = level,
                            settingsAction = tile.settingsAction,
                        )
                    )
                }
            }
            id.contains("wifi") || id.contains("internet") -> {
                val wm = context.getSystemService(WifiManager::class.java)
                val cm = context.getSystemService(ConnectivityManager::class.java)
                val info = try { wm?.connectionInfo } catch (_: Exception) { null }
                val rawSsid = info?.ssid?.trim('"')
                val ssid = if (rawSsid == "<unknown ssid>" || rawSsid.isNullOrBlank()) {
                    // The tile already knows the name through Shizuku, no location needed.
                    tile.subtitle?.takeUnless { it == "Connected" || it == "On" || it == "Off" }?.takeIf { tile.isActive }
                        ?: if (tile.isActive) "Connected Wi-Fi" else "Wi-Fi Disconnected"
                } else rawSsid

                val freq = info?.frequency ?: 0
                val band = when {
                    freq > 5925 -> "6 GHz (Wi-Fi 6E/7)"
                    freq > 4900 -> "5 GHz"
                    freq > 2400 -> "2.4 GHz"
                    else -> if (tile.isActive) "Wi-Fi" else "Disconnected"
                }
                val speed = if (info != null && info.linkSpeed > 0) "${info.linkSpeed} Mbps" else null
                val rssi = info?.rssi ?: -100
                val ip = try {
                    val activeNet = cm?.activeNetwork
                    val linkProps = cm?.getLinkProperties(activeNet)
                    linkProps?.linkAddresses?.firstOrNull { it.address is java.net.Inet4Address }?.address?.hostAddress
                } catch (_: Exception) { null }

                _state.update {
                    it.copy(
                        activeTileDetail = TileDetailState(
                            type = TileDetailType.WIFI,
                            title = "Wi-Fi",
                            subtitle = if (tile.isActive) ssid else "Off",
                            isActive = tile.isActive,
                            wifiSsid = ssid,
                            wifiBand = band,
                            wifiIp = ip,
                            wifiLinkSpeed = speed,
                            wifiRssi = rssi,
                            settingsAction = tile.settingsAction ?: Settings.ACTION_WIFI_SETTINGS,
                        )
                    )
                }
            }
            id.contains("bt") || id.contains("bluetooth") -> {
                val am = context.getSystemService(AudioManager::class.java)
                val audioDevice = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    try {
                        am?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.firstOrNull {
                            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                            it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
                        }
                    } catch (_: Exception) { null }
                } else null

                val deviceName = audioDevice?.productName?.toString()
                    ?: if (tile.isActive) "Bluetooth Active" else "Bluetooth Off"

                _state.update {
                    it.copy(
                        activeTileDetail = TileDetailState(
                            type = TileDetailType.BLUETOOTH,
                            title = "Bluetooth",
                            subtitle = if (tile.isActive) deviceName else "Off",
                            isActive = tile.isActive,
                            btDeviceName = deviceName,
                            btAudioConnected = audioDevice != null,
                            settingsAction = tile.settingsAction ?: Settings.ACTION_BLUETOOTH_SETTINGS,
                        )
                    )
                }
            }
            id.contains("mute") || id.contains("sound") || id.contains("volume") -> {
                openSoundModeDetail()
            }
            id.contains("dnd") || id.contains("donotdisturb") -> {
                val nm = context.getSystemService(android.app.NotificationManager::class.java)
                val isDnd = if (nm?.isNotificationPolicyAccessGranted == true) {
                    nm.currentInterruptionFilter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL
                } else tile.isActive

                _state.update {
                    it.copy(
                        activeTileDetail = TileDetailState(
                            type = TileDetailType.DND,
                            title = "Do Not Disturb",
                            subtitle = if (isDnd) "Active • Calls and alerts muted" else "Off",
                            isActive = isDnd,
                            settingsAction = Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS,
                        )
                    )
                }
            }
            id.contains("hotspot") || id.contains("tether") -> {
                _state.update {
                    it.copy(
                        activeTileDetail = TileDetailState(
                            type = TileDetailType.HOTSPOT,
                            title = "Mobile Hotspot",
                            subtitle = if (tile.isActive) "Hotspot is active" else "Off",
                            isActive = tile.isActive,
                            hotspotSsid = "AndroidAP",
                            hotspotBand = "5 GHz",
                            settingsAction = "android.settings.TETHER_SETTINGS",
                        )
                    )
                }
            }
            else -> {
                tile.settingsAction?.let { action ->
                    try {
                        context.startActivity(Intent(action).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
                    } catch (_: Exception) {}
                }
            }
        }
    }

    fun setRingerModeInDetail(mode: Int) {
        val updated = audioRepo?.setRingerMode(mode) ?: mode
        val modeLabel = when (updated) {
            AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            AudioManager.RINGER_MODE_SILENT -> "Mute"
            else -> "Sound"
        }
        _state.update { current ->
            val detail = current.activeTileDetail ?: return@update current
            if (detail.type == TileDetailType.SOUND_MODE) {
                current.copy(
                    activeTileDetail = detail.copy(
                        ringerMode = updated,
                        subtitle = modeLabel,
                        isActive = updated != AudioManager.RINGER_MODE_SILENT,
                    )
                )
            } else current
        }
        viewModelScope.launch {
            tileRepo.reload()
        }
    }

    fun setStreamVolumeInDetail(stream: Int, volume: Int) {
        audioRepo?.setStreamVolume(stream, volume)
        _state.update { current ->
            val detail = current.activeTileDetail ?: return@update current
            if (detail.type == TileDetailType.SOUND_MODE) {
                current.copy(
                    activeTileDetail = when (stream) {
                        AudioManager.STREAM_MUSIC -> detail.copy(mediaVol = volume)
                        AudioManager.STREAM_RING -> detail.copy(ringVol = volume)
                        AudioManager.STREAM_NOTIFICATION -> detail.copy(notifVol = volume)
                        AudioManager.STREAM_SYSTEM -> detail.copy(sysVol = volume)
                        AudioManager.STREAM_ALARM -> detail.copy(alarmVol = volume)
                        else -> detail
                    }
                )
            } else current
        }
    }

    fun toggleDndInDetail() {
        val currentDetail = _state.value.activeTileDetail ?: return
        val newActive = !currentDetail.isActive
        val dndTile = _state.value.tiles.firstOrNull { it.id.lowercase().contains("dnd") }
        if (dndTile != null) {
            toggleTile(dndTile)
        }
        _state.update { current ->
            val detail = current.activeTileDetail ?: return@update current
            current.copy(
                activeTileDetail = detail.copy(
                    isActive = newActive,
                    subtitle = if (newActive) "Active • Calls and alerts muted" else "Off"
                )
            )
        }
    }

    fun setDndDuration(minutes: Int) {
        _state.update { current ->
            val detail = current.activeTileDetail ?: return@update current
            current.copy(
                activeTileDetail = detail.copy(dndDurationMinutes = minutes)
            )
        }
    }

    fun toggleHotspotInDetail() {
        val currentDetail = _state.value.activeTileDetail ?: return
        val newActive = !currentDetail.isActive
        val hotspotTile = _state.value.tiles.firstOrNull { it.id.lowercase().contains("hotspot") }
        if (hotspotTile != null) {
            toggleTile(hotspotTile)
        }
        _state.update { current ->
            val detail = current.activeTileDetail ?: return@update current
            current.copy(
                activeTileDetail = detail.copy(
                    isActive = newActive,
                    subtitle = if (newActive) "Hotspot is active" else "Off"
                )
            )
        }
    }

    fun openSoundModeDetail() {
        val am = context.getSystemService(AudioManager::class.java)
        val currentRinger = audioRepo?.getCurrentRingerMode() ?: (am?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL)
        val mediaVol = audioRepo?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0)
        val mediaMax = audioRepo?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: (am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15)
        val ringVol = audioRepo?.getStreamVolume(AudioManager.STREAM_RING) ?: (am?.getStreamVolume(AudioManager.STREAM_RING) ?: 0)
        val ringMax = audioRepo?.getStreamMaxVolume(AudioManager.STREAM_RING) ?: (am?.getStreamMaxVolume(AudioManager.STREAM_RING) ?: 15)
        val notifVol = audioRepo?.getStreamVolume(AudioManager.STREAM_NOTIFICATION) ?: (am?.getStreamVolume(AudioManager.STREAM_NOTIFICATION) ?: 0)
        val notifMax = audioRepo?.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION) ?: (am?.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION) ?: 15)
        val sysVol = audioRepo?.getStreamVolume(AudioManager.STREAM_SYSTEM) ?: (am?.getStreamVolume(AudioManager.STREAM_SYSTEM) ?: 0)
        val sysMax = audioRepo?.getStreamMaxVolume(AudioManager.STREAM_SYSTEM) ?: (am?.getStreamMaxVolume(AudioManager.STREAM_SYSTEM) ?: 15)
        val alarmVol = audioRepo?.getStreamVolume(AudioManager.STREAM_ALARM) ?: (am?.getStreamVolume(AudioManager.STREAM_ALARM) ?: 0)
        val alarmMax = audioRepo?.getStreamMaxVolume(AudioManager.STREAM_ALARM) ?: (am?.getStreamMaxVolume(AudioManager.STREAM_ALARM) ?: 15)

        val modeLabel = when (currentRinger) {
            AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            AudioManager.RINGER_MODE_SILENT -> "Mute"
            else -> "Sound"
        }

        _state.update {
            it.copy(
                activeTileDetail = TileDetailState(
                    type = TileDetailType.SOUND_MODE,
                    title = "Sound Mode",
                    subtitle = modeLabel,
                    isActive = currentRinger != AudioManager.RINGER_MODE_SILENT,
                    ringerMode = currentRinger,
                    mediaVol = mediaVol,
                    mediaMaxVol = mediaMax,
                    ringVol = ringVol,
                    ringMaxVol = ringMax,
                    notifVol = notifVol,
                    notifMaxVol = notifMax,
                    sysVol = sysVol,
                    sysMaxVol = sysMax,
                    alarmVol = alarmVol,
                    alarmMaxVol = alarmMax,
                    settingsAction = Settings.ACTION_SOUND_SETTINGS,
                )
            )
        }
    }

    fun closeTileDetail() {
        _state.update { it.copy(activeTileDetail = null) }
    }

    fun setTorchStrength(level: Int) {
        tileToggler.setTorchStrength(level)
        _state.update { current ->
            val detail = current.activeTileDetail ?: return@update current
            if (detail.type == TileDetailType.FLASHLIGHT) {
                current.copy(
                    activeTileDetail = detail.copy(
                        torchLevel = level,
                        subtitle = if (detail.isActive) "On • Level $level" else "Off"
                    )
                )
            } else current
        }
    }

    fun setExtraDimLevel(level: Int) {
        tileToggler.setExtraDimLevel(level)
        _state.update { current ->
            val detail = current.activeTileDetail ?: return@update current
            if (detail.type == TileDetailType.EXTRA_DIM) {
                current.copy(
                    activeTileDetail = detail.copy(
                        extraDimLevel = level,
                        subtitle = if (detail.isActive) "On • $level%" else "Off",
                    )
                )
            } else current
        }
    }

    fun toggleExtraDimInDetail() {
        val currentDetail = _state.value.activeTileDetail ?: return
        val newActive = !currentDetail.isActive
        val dimTile = _state.value.tiles.firstOrNull {
            val t = it.id.lowercase()
            t.contains("reducebright") || t.contains("extradim") || t.contains("extra_dim")
        }
        if (dimTile != null) toggleTile(dimTile)
        _state.update { current ->
            val detail = current.activeTileDetail ?: return@update current
            current.copy(
                activeTileDetail = detail.copy(
                    isActive = newActive,
                    subtitle = if (newActive) "On • ${detail.extraDimLevel}%" else "Off",
                )
            )
        }
    }

    fun toggleTorchInDetail() {
        val currentDetail = _state.value.activeTileDetail ?: return
        val newActive = !currentDetail.isActive
        val flashlightTile = _state.value.tiles.firstOrNull { it.id.lowercase().contains("flashlight") }
        if (flashlightTile != null) {
            toggleTile(flashlightTile)
        }
        if (newActive) {
            tileToggler.setTorchStrength(currentDetail.torchLevel)
        }
        _state.update { current ->
            val detail = current.activeTileDetail ?: return@update current
            current.copy(
                activeTileDetail = detail.copy(
                    isActive = newActive,
                    subtitle = if (newActive) "On • Level ${detail.torchLevel}" else "Off"
                )
            )
        }
    }

    fun dismissNotification(key: String) {
        notificationRepo.cancelAndRemove(key)
    }

    fun clearAllNotifications() {
        notificationRepo.cancelAll()
    }

    fun togglePinNotification(key: String) {
        notificationRepo.togglePin(key)
    }

    fun undoDismissNotification() {
        notificationRepo.undoLastDismiss()
    }

    fun clearUndoNotification() {
        notificationRepo.clearLastDismissed()
    }

    fun unsnoozeNotification(key: String) {
        notificationRepo.unsnooze(key)
    }

    fun snoozeNotification(key: String, delayMs: Long) {
        notificationRepo.snooze(key, delayMs)
        // Android normally reposts it; this and opening the shade cover the times it doesn't.
        viewModelScope.launch {
            kotlinx.coroutines.delay(delayMs + 35_000L)
            notificationRepo.wakeOverdueSnoozes()
        }
        viewModelScope.launch {
            delay(delayMs)
            notificationRepo.refresh()
        }
    }

    fun launchNotification(notification: com.supershade.domain.notification.model.ShadeNotification) {
        notificationRepo.recordLaunch(notification)
        // Diagnostics: no package name or content, only whether the open was accepted.
        com.supershade.diagnostics.ShadeDiagnostics.event("notif_tap",
            "has_intent=${notification.contentIntent != null}")
        val ok = com.supershade.util.PendingIntents.openNotification(context, notification.contentIntent, notification.packageName)
        com.supershade.diagnostics.ShadeDiagnostics.event("notif_open", if (ok) "sent" else "failed")
        if (ok) notificationRepo.onOpened(notification)
        close()
    }

    fun recordReply(notification: com.supershade.domain.notification.model.ShadeNotification) {
        notificationRepo.recordReply(notification)
    }

    // --- Media transport controls ---

    fun mediaPlayPause() {
        val current = state.value.media
        if (current?.customPlayPauseAction != null) {
            current.customPlayPauseAction.invoke()
        } else {
            if (current?.isPlaying == true) mediaRepo.pause() else mediaRepo.play()
        }
    }

    // ---- Media player dismissal (swipe the card away, like Android's own controls) ----
    private var dismissedMedia: Pair<String, String>? = null
    private var dismissedAtMs = 0L

    /** Hides a dismissed player until something else plays (or it plays again later). */
    private fun visibleMedia(media: MediaState?): MediaState? {
        val d = dismissedMedia ?: return media
        if (media == null) { dismissedMedia = null; return null }
        val sameSession = media.packageName == d.first && media.title == d.second
        // Ignore the brief "still playing" update that can arrive right after we pause.
        val resumedLater = media.isPlaying && android.os.SystemClock.uptimeMillis() - dismissedAtMs > 1500L
        if (!sameSession || resumedLater) { dismissedMedia = null; return media }
        return null
    }

    /** Swipe-to-dismiss on the media card: pauses playback and removes the player. */
    fun dismissMedia() {
        val m = state.value.media ?: return
        if (m.isPlaying) {
            if (m.customPlayPauseAction != null) m.customPlayPauseAction.invoke() else mediaRepo.pause()
        }
        dismissedMedia = m.packageName to m.title
        dismissedAtMs = android.os.SystemClock.uptimeMillis()
        _state.update { it.copy(media = null) }
        updatePositionTicker(null)
    }

    fun mediaStop() {
        state.value.media?.customStopAction?.invoke()
    }

    fun mediaSkipNext() { mediaRepo.skipNext() }

    fun mediaSkipPrevious() { mediaRepo.skipPrevious() }

    fun mediaSeek(positionMs: Long) {
        mediaRepo.seekTo(positionMs)
        // Immediately reflect the seek in the UI so the thumb snaps to the
        // new position without waiting for the next MediaController callback.
        _state.update { s ->
            s.copy(media = s.media?.copy(position = positionMs))
        }
    }

    // --- Brightness ---

    fun setBrightness(value: Int) {
        _state.update { it.copy(brightness = value) }
        brightnessJob?.cancel()
        brightnessJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            brightnessRepo.set(value)
        }
    }

    // --- Audio & Volume ---

    fun setMusicVolume(value: Int) {
        audioRepo?.setMusicVolume(value)
    }

    fun cycleRingerMode(): Int {
        val next = audioRepo?.cycleRingerMode() ?: 0
        tileRepo.reload()
        return next
    }

    // --- Notification History ---

    fun openHistorySheet() {
        _state.update { it.copy(isHistorySheetOpen = true) }
    }

    fun closeHistorySheet() {
        _state.update { it.copy(isHistorySheetOpen = false) }
    }

    fun clearDismissedHistory() {
        notificationRepo.clearDismissedHistory()
    }

    /** Quiet hours can also switch Do Not Disturb on for the window (opt-in, see QuietHoursDnd). */
    private fun startQuietHoursDnd() {
        viewModelScope.launch {
            settings.quietHours.collectLatest { q ->
                if (!q.enabled || !q.dnd) {
                    quietDnd.release()
                    return@collectLatest
                }
                while (true) {
                    quietDnd.update(q.isActive())
                    // Sleep until the window changes; recheck at least every 15 minutes in case the clock moves.
                    kotlinx.coroutines.delay(minOf(q.millisUntilChange() + 1_000L, 15 * 60_000L))
                }
            }
        }
    }

    /**
     * Optional: keep the dismissed list across restarts. Off by default. Turning it off deletes
     * the file at once; while on, the list is written a second after it last changed.
     */
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    private fun startHistoryPersistence() {
        viewModelScope.launch {
            combine(settings.historyPersist, settings.historyRetentionDays) { on, days -> on to days }
                .collectLatest { (on, days) ->
                    if (!on) {
                        withContext(Dispatchers.IO) { historyStore.delete() }
                        return@collectLatest
                    }
                    val saved = withContext(Dispatchers.IO) { historyStore.load(days) }
                    notificationRepo.restoreHistory(saved)
                    notificationRepo.dismissedHistory.debounce(1_000).collect { list ->
                        withContext(Dispatchers.IO) { historyStore.save(list, days) }
                    }
                }
        }
    }

    // --- Power & Security actions ---

    fun lockScreen() {
        viewModelScope.launch {
            close()
            val handled = com.supershade.service.SuperShadeAccessibilityService.instance?.performGlobalAction(
                android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN
            ) == true
            if (!handled) {
                governor.runShell("input", "keyevent", "26")
            }
        }
    }

    fun restartDevice() {
        viewModelScope.launch {
            close()
            governor.reboot()
        }
    }

    fun powerOffDevice() {
        viewModelScope.launch {
            close()
            governor.shutdown()
        }
    }

    fun restartSystemUI() {
        viewModelScope.launch {
            close()
            governor.restartSystemUI()
        }
    }

    fun rebootRecovery() {
        viewModelScope.launch {
            close()
            governor.reboot("recovery")
        }
    }

    fun rebootBootloader() {
        viewModelScope.launch {
            close()
            governor.reboot("bootloader")
        }
    }

    fun openSystemPowerDialog() {
        viewModelScope.launch {
            close()
            val handled = com.supershade.service.SuperShadeAccessibilityService.instance?.performGlobalAction(
                android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_POWER_DIALOG
            ) == true
            if (!handled) {
                governor.runShell("input", "keyevent", "--longpress", "26")
            }
        }
    }

    fun unhideNotificationChannel(channelKey: String) {
        viewModelScope.launch {
            settings.unhideChannel(channelKey)
        }
    }

    fun setHideOngoingNotifications(hide: Boolean) {
        viewModelScope.launch {
            settings.setHideOngoingNotifications(hide)
        }
    }

    fun takeScreenshot() {
        close()
        viewModelScope.launch {
            kotlinx.coroutines.delay(350L)
            val a11y = com.supershade.service.SuperShadeAccessibilityService.instance
            if (a11y != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                a11y.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
            } else if (governor.canRunPrivileged) {
                governor.runShell("input", "keyevent", "120")
            }
        }
    }

    fun setClassificationMode(mode: com.supershade.settings.ClassificationMode) {
        viewModelScope.launch { settings.setClassificationMode(mode) }
    }

    fun setShowCategoryBar(show: Boolean) {
        viewModelScope.launch { settings.setShowCategoryBar(show) }
    }

    fun setAppCategoryOverride(packageName: String, category: ShadeCategory?) {
        viewModelScope.launch { settings.setAppCategoryOverride(packageName, category) }
    }

    fun clearAppCategoryOverrides() {
        viewModelScope.launch { settings.clearAppCategoryOverrides() }
    }

    // --- Lifecycle ---

    override fun onCleared() {
        super.onCleared()
        positionTickerJob?.cancel()
        mediaRepo.dispose()
    }

    // ---------------------------------------------------------------------------

    private fun filterFor(
        notifications: List<com.supershade.domain.notification.model.ShadeNotification>,
        category: ShadeCategory,
        hiddenChannels: Set<String> = _state.value.hiddenChannels,
        hideOngoing: Boolean = _state.value.hideOngoingNotifications,
        hideSilent: Boolean = _state.value.hideSilentNotifications,
    ): List<com.supershade.domain.notification.model.ShadeNotification> {
        // Music players appear as the media card, not as a second notification (as on Android).
        // Live items (Now bar: timers, calls, navigation…) are never "background noise": they skip
        // Hide ongoing / Hide silent. A running Clock timer is a quiet, ongoing notification, so
        // with Hide silent on it used to vanish before the Now bar could show it.
        // Per-app rules: Hidden apps never show; Silent apps join the Silent section.
        val rules = com.supershade.domain.rules.AppRules.current
        val ruled = if (rules.isEmpty()) notifications else notifications.mapNotNull { n ->
            when (rules[n.packageName]?.alert) {
                com.supershade.domain.rules.AppAlert.HIDDEN -> if (n.nowKind != null) n else null
                // Digest apps: hidden until the next digest time after they arrived.
                com.supershade.domain.rules.AppAlert.DIGEST ->
                    if (n.nowKind != null || !com.supershade.domain.rules.Digest.isHeld(n.postTime)) n else null
                com.supershade.domain.rules.AppAlert.SILENT ->
                    if (n.nowKind != null) n else n.copy(category = ShadeCategory.Silent, userSilenced = true)
                else -> n
            }
        }
        // Keyword rules: a matching word hides the notification or sends it to Silent. Live items
        // (calls, timers, navigation) are never touched, same as for app rules.
        val keywords = com.supershade.domain.rules.KeywordRules.current
        val keyed = if (keywords.isEmpty()) ruled else ruled.mapNotNull { n ->
            if (n.nowKind != null || n.isUrgent) return@mapNotNull n
            when (com.supershade.domain.rules.KeywordRules.match(keywords, n.packageName, n.title, n.text)) {
                com.supershade.domain.rules.KeywordAction.HIDE -> null
                com.supershade.domain.rules.KeywordAction.SILENT -> n.copy(category = ShadeCategory.Silent, userSilenced = true)
                else -> n
            }
        }
        val byOngoing = keyed
            .filter { !it.isMediaStyle }
            .filter { n ->
                n.nowKind != null ||
                    ((!hideOngoing || !n.isOngoing) && (!hideSilent || n.category != ShadeCategory.Silent))
            }
        val byCategory = if (category == ShadeCategory.All) byOngoing
            else byOngoing.filter { it.category == category }
        if (hiddenChannels.isEmpty()) return byCategory
        return byCategory.filter { n ->
            val channelKey = "${n.packageName}/${n.channelId.orEmpty()}"
            val pkgKey = n.packageName
            channelKey !in hiddenChannels && pkgKey !in hiddenChannels
        }
    }
}
