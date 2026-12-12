package com.supershade.diagnostics

import android.content.ContentValues
import android.content.Context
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
        ShadeDiagnostics.engineText = settings.shadeEngine.first().id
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
        return ShadeDiagnostics.stop(context, system)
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
