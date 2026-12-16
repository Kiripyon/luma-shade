package com.supershade.util

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityWindowInfo
import com.supershade.diagnostics.ShadeDiagnostics
import com.supershade.domain.media.MediaRepository
import com.supershade.overlay.DismissReason
import com.supershade.overlay.ShadeMotionController
import com.supershade.service.SuperShadeAccessibilityService
import com.supershade.shizuku.StatusBarGovernor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

/**
 * Opens Android's own output switcher ("play on": phone speaker, Bluetooth, cast) for the app
 * that's playing, like the Pixel's Media output pill.
 *
 * System UI opens it on a broadcast (its receiver is exported; Settings and System UI's own media
 * player use it). Android versions differ in which action they accept and whether an ordinary app
 * may send it, so Luma tries, in order: the newer "show output switcher" action, then the
 * original one, each sent directly and then through Shizuku. After each try it checks (through
 * its accessibility service) whether a System UI window actually appeared, and only falls back to
 * Sound settings when none did. Every attempt is recorded in diagnostics.
 */
object MediaOutput {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private const val SYSTEMUI = "com.android.systemui"
    private const val ACTION_SHOW_OUTPUT_SWITCHER = "android.intent.action.SHOW_OUTPUT_SWITCHER"
    private const val ACTION_LAUNCH_DIALOG = "com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG"
    private const val EXTRA_PACKAGE = "package_name"

    fun open(context: Context, packageName: String) {
        val koin = runCatching { GlobalContext.get() }.getOrNull()
        val governor = koin?.getOrNull<StatusBarGovernor>()
        val motion = koin?.getOrNull<ShadeMotionController>()
        val pkg = packageName.ifBlank { koin?.getOrNull<MediaRepository>()?.media?.value?.packageName.orEmpty() }
        val app = context.applicationContext
        scope.launch {
            motion?.dismiss(DismissReason.PROGRAMMATIC)
            delay(350) // let the shade get out of the way so a new window can be seen
            val before = systemWindowIds()
            val canCheck = before != null

            val attempts = buildList<Pair<String, suspend () -> Boolean>> {
                for (action in listOf(ACTION_SHOW_OUTPUT_SWITCHER, ACTION_LAUNCH_DIALOG)) {
                    add("direct:$action" to {
                        runCatching {
                            app.sendBroadcast(
                                Intent(action).setPackage(SYSTEMUI)
                                    .putExtra(EXTRA_PACKAGE, pkg)
                                    .addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
                            )
                        }.isSuccess
                    })
                    if (governor != null && governor.canRunPrivileged) {
                        add("shizuku:$action" to {
                            withContext(Dispatchers.IO) {
                                governor.runShell("am", "broadcast", "-a", action, "-p", SYSTEMUI, "--es", EXTRA_PACKAGE, pkg)
                            }
                        })
                    }
                }
            }

            if (pkg.isNotBlank()) {
                for ((name, attempt) in attempts) {
                    val sent = attempt()
                    if (!sent) { ShadeDiagnostics.event("media_output", "$name sent=false"); continue }
                    if (!canCheck) {
                        // Can't see windows (accessibility service off): trust the first send.
                        ShadeDiagnostics.event("media_output", "$name sent=true unverified")
                        return@launch
                    }
                    delay(600)
                    val appeared = systemWindowIds()?.let { it - before.orEmpty() }?.isNotEmpty() == true
                    ShadeDiagnostics.event("media_output", "$name appeared=$appeared")
                    if (appeared) return@launch
                }
            } else {
                ShadeDiagnostics.event("media_output", "no playing app")
            }

            ShadeDiagnostics.event("media_output", "fallback settings")
            val intents = listOf(
                Intent("com.android.settings.panel.action.MEDIA_OUTPUT")
                    .putExtra("com.android.settings.panel.extra.PACKAGE_NAME", pkg),
                Intent(Settings.ACTION_SOUND_SETTINGS),
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
            )
            for (intent in intents) {
                if (runCatching { app.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return@launch
            }
        }
    }

    /**
     * Ids of every on-screen window, or null if they can't be read. Any new one after a send means
     * the switcher opened: on a Pixel 11 Pro Fold it isn't a "system" type window, so checking only
     * those missed it and Luma opened Sound settings behind the switcher.
     */
    private fun systemWindowIds(): Set<Int>? {
        val svc = SuperShadeAccessibilityService.instance ?: return null
        return runCatching {
            svc.windows.filter { it.type != AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY }.map { it.id }.toSet()
        }.getOrNull()
    }
}
