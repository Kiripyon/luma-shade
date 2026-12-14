package com.supershade.diagnostics

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.supershade.settings.MotionProfile
import com.supershade.settings.ShadeSettings
import com.supershade.shizuku.StatusBarGovernor
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Starts/stops [ShadeDiagnostics] recordings and exports reports.
 *
 * When Shizuku is connected, the system's own frame statistics for this app
 * (`dumpsys gfxinfo`, which includes FrameTimeline deadline misses) are reset at start and
 * read at stop; only aggregate lines are kept. Without Shizuku the report contains the
 * in-app measurements only and says so.
 */
class DiagnosticsController(
    private val context: Context,
    private val settings: ShadeSettings,
    private val governor: StatusBarGovernor,
) {
    private var displayListener: DisplayManager.DisplayListener? = null

    val isRecording: Boolean get() = ShadeDiagnostics.isRecording

    suspend fun start() {
        val profile: MotionProfile = settings.motionProfile.first()
        ShadeDiagnostics.start(context, profile)
        if (governor.canRunPrivileged) {
            val ok = governor.runShell("dumpsys", "gfxinfo", context.packageName, "reset")
            ShadeDiagnostics.event("system_metrics", if (ok) "gfxinfo reset" else "gfxinfo reset failed")
        } else {
            ShadeDiagnostics.event("system_metrics", "unavailable (no Shizuku)")
        }
        // Refresh-rate / fold changes while recording (no polling).
        val dm = context.getSystemService(DisplayManager::class.java)
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = ShadeDiagnostics.event("display", "added $displayId")
            override fun onDisplayRemoved(displayId: Int) = ShadeDiagnostics.event("display", "removed $displayId")
            override fun onDisplayChanged(displayId: Int) {
                val d = dm?.getDisplay(displayId) ?: return
                ShadeDiagnostics.event(
                    "display",
                    "changed $displayId ${d.mode.physicalWidth}x${d.mode.physicalHeight} ${d.refreshRate.toInt()}Hz state=${d.state}",
                )
            }
        }
        dm?.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
        displayListener = listener
    }

    suspend fun stop(): String {
        displayListener?.let { context.getSystemService(DisplayManager::class.java)?.unregisterDisplayListener(it) }
        displayListener = null
        val system = if (governor.canRunPrivileged) {
            val raw = governor.runShellOutput("dumpsys", "gfxinfo", context.packageName)
            ShadeDiagnostics.sanitiseGfxInfo(raw).ifBlank { null }
        } else null
        return ShadeDiagnostics.stop(context, system) + blurSection()
    }

    /**
     * Why the backdrop is or isn't blurred: Luma's own view, Android's, and the usual reasons
     * Android switches window blur off. Settings values only; nothing personal.
     */
    private suspend fun blurSection(): String = buildString {
        appendLine()
        appendLine("## Window blur [MEASURED (app/system)]")
        runCatching {
            appendLine("backdrop_style=${settings.backdropTheme.first().id} opacity=${settings.backdropOpacity.first()}")
            appendLine("shade_theme=${settings.theme.first()::class.simpleName}")
        }
        appendLine("luma_thinks_blur_enabled=${com.supershade.overlay.CrossWindowBlur.enabled.value}")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val wm = context.getSystemService(android.view.WindowManager::class.java)
            appendLine("android_isCrossWindowBlurEnabled=${runCatching { wm?.isCrossWindowBlurEnabled }.getOrNull()}")
        }
        val pm = context.getSystemService(android.os.PowerManager::class.java)
        appendLine("battery_saver=${runCatching { pm?.isPowerSaveMode }.getOrNull()}")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appendLine("thermal_status=${runCatching { pm?.currentThermalStatus }.getOrNull()} (0=none … 6=shutdown)")
        }
        if (governor.canRunPrivileged) {
            // Developer option "Allow window-level blurs" off => disable_window_blurs=1
            appendLine("disable_window_blurs=" + governor.runShellOutput("settings", "get", "global", "disable_window_blurs").trim())
            appendLine("sf_supports_background_blur=" + governor.runShellOutput("getprop", "ro.surface_flinger.supports_background_blur").trim())
            appendLine("sysui_disable_blur=" + governor.runShellOutput("getprop", "persist.sysui.disableBlur").trim())
            val wmBlur = governor.runShellOutput("dumpsys", "window").lines()
                .filter { it.contains("mBlurEnabled", true) || it.contains("BlurController", true) }
                .take(4).joinToString(" | ") { it.trim() }
            appendLine("wm_blur_state=$wmBlur")
        } else {
            appendLine("(Shizuku not connected: system blur settings not read)")
        }
    }

    /** Saves the report to Downloads/LumaShade (no storage permission needed on API 29+). */
    fun saveToDownloads(report: String): String? = try {
        val name = "luma-shade-report-" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date()) + ".txt"
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, "text/plain")
            put(MediaStore.Downloads.RELATIVE_PATH, "Download/LumaShade")
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        uri?.let { resolver.openOutputStream(it)?.use { out -> out.write(report.toByteArray()) } }
        if (uri != null) "Download/LumaShade/$name" else null
    } catch (_: Exception) { null }

    /** Share sheet with the report as plain text. */
    fun shareIntent(report: String): Intent =
        Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Luma Shade performance report")
                putExtra(Intent.EXTRA_TEXT, report)
            },
            "Share performance report",
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
