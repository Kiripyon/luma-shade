package com.supershade.domain.rules

import android.app.NotificationManager
import android.content.Context

/**
 * Switches Do Not Disturb (priority only) on for the quiet-hours window and back off at its end.
 *
 * It only touches the filter when it is the one that changed it: if Do Not Disturb is already on
 * when the window starts it is left alone, and if you change it yourself during the window Luma
 * does not undo that. Needs Do Not Disturb access; without it nothing happens.
 */
class QuietHoursDnd(context: Context) {
    private val app = context.applicationContext
    private val nm = app.getSystemService(NotificationManager::class.java)
    private val prefs = app.getSharedPreferences("luma_quiet_dnd", Context.MODE_PRIVATE)

    fun update(active: Boolean) {
        val nm = nm ?: return
        if (!nm.isNotificationPolicyAccessGranted) return
        if (!active) {
            release()
            return
        }
        val owned = prefs.getBoolean(KEY_OWNED, false)
        if (!owned && nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL) {
            val ok = runCatching { nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY) }.isSuccess
            if (ok) prefs.edit().putBoolean(KEY_OWNED, true).apply()
        }
    }

    /** Ends Do Not Disturb only if Luma started it and it is still the filter Luma set. */
    fun release() {
        if (!prefs.getBoolean(KEY_OWNED, false)) return
        val nm = nm
        if (nm != null && nm.isNotificationPolicyAccessGranted &&
            nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_PRIORITY
        ) {
            runCatching { nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL) }
        }
        prefs.edit().putBoolean(KEY_OWNED, false).apply()
    }

    private companion object {
        const val KEY_OWNED = "owned"
    }
}
