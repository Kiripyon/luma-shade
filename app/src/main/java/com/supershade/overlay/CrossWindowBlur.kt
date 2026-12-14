package com.supershade.overlay

import android.content.Context
import android.os.Build
import android.view.WindowManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Whether Android currently allows window blur. It can switch off and on at runtime (Battery
 * Saver, heat, some video playback, a developer option), so this follows Android's listener
 * instead of checking once. Luma used to check only when the shade opened: if blur was off at
 * that instant, the shade stayed sharp until something else made it re-check (on a real phone,
 * nudging the open panel).
 */
object CrossWindowBlur {
    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled

    @Volatile private var started = false

    fun start(context: Context) {
        if (started || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val wm = context.getSystemService(WindowManager::class.java) ?: return
        started = true
        _enabled.value = runCatching { wm.isCrossWindowBlurEnabled }.getOrDefault(false)
        // Called right away with the current value, then on every change.
        runCatching {
            wm.addCrossWindowBlurEnabledListener(context.mainExecutor) { on ->
                _enabled.value = on
                if (com.supershade.diagnostics.ShadeDiagnostics.isRecording) {
                    com.supershade.diagnostics.ShadeDiagnostics.event("blur_enabled", "enabled=$on")
                }
            }
        }
    }
}
