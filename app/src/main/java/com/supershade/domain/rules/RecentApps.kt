package com.supershade.domain.rules

import android.content.Context

/**
 * When each app last posted a notification, so App rules can list the apps that notify you first.
 * Only package names and times, kept in this app's private storage (not in backups or
 * diagnostics). Writes at most once every 10 minutes per app.
 */
object RecentApps {
    private const val PREFS = "recent_notifying_apps"
    private const val MIN_GAP_MS = 10 * 60_000L
    private const val KEEP_MS = 7 * 24 * 60 * 60_000L
    private val lastWrite = HashMap<String, Long>()

    fun record(context: Context, packageName: String, now: Long = System.currentTimeMillis()) {
        if (packageName == context.packageName) return
        synchronized(lastWrite) {
            val prev = lastWrite[packageName]
            if (prev != null && now - prev < MIN_GAP_MS) return
            lastWrite[packageName] = now
        }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val edit = prefs.edit().putLong(packageName, now)
        // Forget apps that haven't notified for a week.
        prefs.all.forEach { (k, v) -> if (v is Long && now - v > KEEP_MS) edit.remove(k) }
        edit.apply()
    }

    /** Package → last notification time, for apps seen in the last week. */
    fun all(context: Context): Map<String, Long> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).all
            .mapNotNull { (k, v) -> (v as? Long)?.let { k to it } }.toMap()
}
