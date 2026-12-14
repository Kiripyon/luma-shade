package com.supershade.domain.tile

import android.os.SystemClock
import com.supershade.shizuku.StatusBarGovernor

/**
 * Camera access / Mic access (Android 12+ sensor privacy). Apps can't read or change these;
 * through Shizuku, `cmd sensor_privacy` changes them and `dumpsys sensor_privacy` reports them.
 * "Privacy on" means access is BLOCKED, so the tiles show active when access is ALLOWED,
 * the same as Android's own tiles.
 *
 * The dumpsys runs a Shizuku process, so states are cached and re-read at most every 60 s
 * (or right after a toggle).
 */
object SensorPrivacyState {
    const val MICROPHONE = 1
    const val CAMERA = 2

    @Volatile private var blocked: Map<Int, Boolean> = emptyMap()
    @Volatile private var readAtMs = 0L

    /** null = unknown (no Shizuku, or the dump couldn't be read). */
    fun isAccessAllowed(sensor: Int): Boolean? = blocked[sensor]?.not()

    suspend fun refreshIfStale(governor: StatusBarGovernor, force: Boolean = false) {
        if (!governor.canRunPrivileged) return
        val now = SystemClock.elapsedRealtime()
        if (!force && readAtMs != 0L && now - readAtMs < 60_000) return
        readAtMs = now
        val dump = governor.runShellOutput("dumpsys", "sensor_privacy")
        if (dump.isNotBlank()) blocked = parse(dump)
    }

    /**
     * Sets access for [sensor]. Tries the current command form (with a user id) and then the
     * Android 12 form, and checks the result by reading the state back.
     * Returns false if it couldn't be changed (the caller then opens Settings).
     */
    suspend fun setAccessAllowed(governor: StatusBarGovernor, sensor: Int, allowed: Boolean): Boolean {
        if (!governor.canRunPrivileged) return false
        val verb = if (allowed) "disable" else "enable" // enabling privacy blocks access
        val name = if (sensor == CAMERA) "camera" else "microphone"
        val attempts = listOf(
            arrayOf("cmd", "sensor_privacy", verb, "0", name),
            arrayOf("cmd", "sensor_privacy", verb, name),
        )
        for (cmd in attempts) {
            governor.runShell(*cmd)
            refreshIfStale(governor, force = true)
            if (isAccessAllowed(sensor) == allowed) return true
        }
        return false
    }

    /**
     * The dump is nested "key=value" lines; each software toggle lists `sensor=N` followed by
     * `is_enabled=true|false` (older builds: `enabled=`). Hardware switches (toggle_type=2,
     * physical camera shutters) are skipped.
     */
    internal fun parse(dump: String): Map<Int, Boolean> {
        val out = HashMap<Int, Boolean>()
        var toggleType: Int? = null
        var sensor: Int? = null
        for (raw in dump.lineSequence()) {
            val line = raw.trim()
            when {
                line.startsWith("toggle_type=") -> toggleType = line.substringAfter('=').trim().toIntOrNull()
                line.startsWith("sensor=") -> {
                    val v = line.substringAfter('=').trim().substringBefore(' ')
                    sensor = v.toIntOrNull() ?: when {
                        v.contains("MIC", ignoreCase = true) -> MICROPHONE
                        v.contains("CAMERA", ignoreCase = true) -> CAMERA
                        else -> null
                    }
                }
                line.startsWith("is_enabled=") || line.startsWith("enabled=") -> {
                    val s = sensor
                    val value = line.substringAfter('=').trim().startsWith("true")
                    if (s != null && toggleType != 2) {
                        // Any user/toggle blocking it counts as blocked.
                        out[s] = (out[s] ?: false) || value
                    }
                    sensor = null
                    toggleType = null
                }
            }
        }
        if (MICROPHONE !in out && out.isNotEmpty()) out[MICROPHONE] = false
        if (CAMERA !in out && out.isNotEmpty()) out[CAMERA] = false
        // A dump that lists no sensors at all just means nothing is blocked.
        if (out.isEmpty() && dump.contains("sensor_privacy", ignoreCase = true)) {
            out[MICROPHONE] = false; out[CAMERA] = false
        }
        return out
    }
}
