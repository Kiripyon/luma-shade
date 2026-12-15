package com.supershade.util

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.supershade.overlay.DismissReason
import com.supershade.overlay.ShadeMotionController
import com.supershade.shizuku.StatusBarGovernor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

/**
 * Opens Android's own output switcher ("play on": phone speaker, Bluetooth, cast) for the app
 * that's playing, like the Pixel's Media output pill. With Shizuku it asks System UI for the
 * switcher directly (the way System UI's own media player does); otherwise it falls back to the
 * old Settings panel, then Sound / Bluetooth settings. The shade closes so the switcher is
 * visible.
 */
object MediaOutput {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun open(context: Context, packageName: String) {
        val koin = runCatching { GlobalContext.get() }.getOrNull()
        val governor = koin?.getOrNull<StatusBarGovernor>()
        val motion = koin?.getOrNull<ShadeMotionController>()
        scope.launch {
            if (governor != null && governor.canRunPrivileged && packageName.isNotBlank()) {
                val ok = withContext(Dispatchers.IO) {
                    governor.runShell(
                        "am", "broadcast",
                        "-a", "com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG",
                        "-p", "com.android.systemui",
                        "--es", "package_name", packageName,
                    )
                }
                if (ok) {
                    motion?.dismiss(DismissReason.PROGRAMMATIC)
                    return@launch
                }
            }
            motion?.dismiss(DismissReason.LAUNCH)
            val intents = listOf(
                Intent("com.android.settings.panel.action.MEDIA_OUTPUT")
                    .putExtra("com.android.settings.panel.extra.PACKAGE_NAME", packageName),
                Intent("com.samsung.android.app.soundalive.action.MEDIA_OUTPUT"),
                Intent(Settings.ACTION_SOUND_SETTINGS),
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
            )
            for (intent in intents) {
                if (runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return@launch
            }
        }
    }
}
