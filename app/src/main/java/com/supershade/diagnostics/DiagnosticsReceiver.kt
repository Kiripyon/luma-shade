package com.supershade.diagnostics

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.supershade.settings.MotionPreset
import com.supershade.settings.ShadeSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Automation hooks for benchmarks and on-device testing over adb.
 *
 * Protected in the manifest by android.permission.DUMP, which only the shell (adb) and the
 * system hold, so ordinary apps cannot drive it. Examples:
 *   adb shell am broadcast -a com.lumashade.personal.debug.DIAG_START -p com.lumashade.personal
 *   adb shell am broadcast -a com.lumashade.personal.debug.DIAG_STOP  -p com.lumashade.personal
 *   adb shell am broadcast -a com.lumashade.personal.debug.ACTIVATE   -p com.lumashade.personal
 *   adb shell am broadcast -a com.lumashade.personal.debug.SET_MOTION -p com.lumashade.personal \
 *       --es preset performance --ez preload false --ef blur 0
 * DIAG_STOP writes the (sanitised) report to logcat under the tag "LumaDiag".
 */
class DiagnosticsReceiver : BroadcastReceiver(), KoinComponent {

    private val controller: DiagnosticsController by inject()
    private val settings: ShadeSettings by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
            try {
                when (intent.action) {
                    ACTION_START -> controller.start()
                    ACTION_STOP -> {
                        val report = controller.stop()
                        report.lineSequence().forEach { Log.i(TAG, it) }
                        Log.i(TAG, "END_OF_REPORT")
                    }
                    ACTION_ACTIVATE -> {
                        settings.setActive(true)
                        val i = Intent(context, com.supershade.service.ShadeService::class.java)
                        try { context.startForegroundService(i) } catch (_: Exception) { context.startService(i) }
                        Log.i(TAG, "activated")
                    }
                    ACTION_SET_MOTION -> {
                        intent.getStringExtra("preset")?.let { settings.setMotionPreset(MotionPreset.fromId(it)) }
                        if (intent.hasExtra("preload")) settings.setMotionPreloadOverlay(intent.getBooleanExtra("preload", true))
                        if (intent.hasExtra("blur")) settings.setMotionBlurIntensity(intent.getFloatExtra("blur", 0.75f))
                        if (intent.hasExtra("reduced")) settings.setMotionReducedMotion(intent.getBooleanExtra("reduced", false))
                        intent.getStringExtra("backdrop")?.let {
                            settings.setBackdropTheme(com.supershade.ui.theme.BackdropTheme.fromId(it))
                        }
                        Log.i(TAG, "motion settings applied")
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "debug action failed: ${e.javaClass.simpleName}")
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val TAG = "LumaDiag"
        const val ACTION_START = "com.lumashade.personal.debug.DIAG_START"
        const val ACTION_STOP = "com.lumashade.personal.debug.DIAG_STOP"
        const val ACTION_SET_MOTION = "com.lumashade.personal.debug.SET_MOTION"
        const val ACTION_ACTIVATE = "com.lumashade.personal.debug.ACTIVATE"
    }
}
