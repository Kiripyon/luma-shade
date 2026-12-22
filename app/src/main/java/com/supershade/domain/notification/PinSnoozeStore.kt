package com.supershade.domain.notification

import android.content.Context

/** How snoozes are written: "until:key". Pure, so it can be unit-tested. */
object PinSnoozeCodec {
    fun encodeSnoozes(snoozes: Map<String, Long>): Set<String> =
        snoozes.map { (key, until) -> "$until:$key" }.toSet()

    /** Skips anything expired or unreadable. */
    fun decodeSnoozes(entries: Set<String>, now: Long): Map<String, Long> =
        entries.mapNotNull { entry ->
            val until = entry.substringBefore(':').toLongOrNull() ?: return@mapNotNull null
            val key = entry.substringAfter(':', "")
            if (key.isEmpty() || until <= now) null else key to until
        }.toMap()

    /** Notification keys look like "user|package|id|tag|uid". */
    fun packageOf(key: String): String = key.split('|').getOrElse(1) { "" }
}

/** Pinned and snoozed notification keys, kept across restarts. No notification text. */
class PinSnoozeStore(context: Context) {
    private val prefs = context.getSharedPreferences("luma_pins_snoozes", Context.MODE_PRIVATE)

    fun loadPins(): Set<String> = prefs.getStringSet(PINS, null)?.toSet() ?: emptySet()

    fun savePins(keys: Set<String>) {
        prefs.edit().putStringSet(PINS, keys).apply()
    }

    fun loadSnoozes(now: Long): Map<String, Long> =
        PinSnoozeCodec.decodeSnoozes(prefs.getStringSet(SNOOZES, null) ?: emptySet(), now)

    fun saveSnoozes(snoozes: Map<String, Long>) {
        prefs.edit().putStringSet(SNOOZES, PinSnoozeCodec.encodeSnoozes(snoozes)).apply()
    }

    private companion object {
        const val PINS = "pins"
        const val SNOOZES = "snoozes"
    }
}
