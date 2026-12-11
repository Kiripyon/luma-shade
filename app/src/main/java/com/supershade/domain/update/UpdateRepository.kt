package com.supershade.domain.update

import com.supershade.BuildConfig
import com.supershade.settings.ShadeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: UpdateInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

class UpdateRepository(
    private val checker: UpdateChecker,
    private val settings: ShadeSettings,
) {

    private val _availableUpdate = MutableStateFlow<UpdateInfo?>(null)
    val availableUpdate: StateFlow<UpdateInfo?> = _availableUpdate.asStateFlow()

    private val _isChecking = MutableStateFlow(false)
    val isChecking: StateFlow<Boolean> = _isChecking.asStateFlow()

    private val _showWhatsNew = MutableStateFlow(false)
    val showWhatsNew: StateFlow<Boolean> = _showWhatsNew.asStateFlow()

    private val _previousVersion = MutableStateFlow<String?>(null)
    val previousVersion: StateFlow<String?> = _previousVersion.asStateFlow()

    private val checkMutex = Mutex()

    suspend fun initSession() {
        val lastSeen = settings.lastSeenVersion.first()
        val current = BuildConfig.VERSION_NAME
        if (lastSeen.isNotBlank() && lastSeen != current) {
            _previousVersion.value = lastSeen
            _showWhatsNew.value = true
        }
        settings.setLastSeenVersion(current)
    }

    suspend fun checkForUpdate(): UpdateCheckResult {
        return UpdateCheckResult.Error("Luma Shade is a separate fork. Install updates from your own builds.")
    }

    fun showWhatsNewManual() {
        _showWhatsNew.value = true
    }

    fun dismissUpdate() {
        _availableUpdate.value = null
    }

    fun dismissWhatsNew() {
        _showWhatsNew.value = false
    }
}
