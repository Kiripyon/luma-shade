package com.supershade.domain.rules

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Notification digest: apps whose rule is [AppAlert.DIGEST] are held back quietly and released
 * together at the digest times (minutes after midnight, default 12:00 and 18:00). A notification
 * is held while no digest time has passed since it was posted. Purely time arithmetic, no alarms:
 * the view model re-filters the feed at each digest time.
 */
object Digest {
    var times by mutableStateOf(listOf(12 * 60, 18 * 60))

    fun encode(t: List<Int>): String = t.sorted().joinToString(",")
    fun decode(raw: String?): List<Int> =
        raw?.split(",")?.mapNotNull { it.trim().toIntOrNull()?.takeIf { m -> m in 0..1439 } }?.distinct()?.sorted()
            ?.takeIf { it.isNotEmpty() } ?: listOf(12 * 60, 18 * 60)

    private val zone: ZoneId get() = ZoneId.systemDefault()

    private fun at(date: LocalDate, minute: Int): Long =
        LocalDateTime.of(date, LocalTime.of(minute / 60, minute % 60)).atZone(zone).toInstant().toEpochMilli()

    /** The most recent digest time at or before [now]. */
    fun lastRelease(now: Long = System.currentTimeMillis()): Long {
        val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val candidates = times.map { at(today, it) } + times.map { at(today.minusDays(1), it) }
        return candidates.filter { it <= now }.maxOrNull() ?: 0L
    }

    /** The next digest time after [now]. */
    fun nextRelease(now: Long = System.currentTimeMillis()): Long {
        val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val candidates = times.map { at(today, it) } + times.map { at(today.plusDays(1), it) }
        return candidates.filter { it > now }.minOrNull() ?: (now + 24 * 60 * 60_000L)
    }

    /** Still waiting for its digest: posted after the last release. */
    fun isHeld(postTime: Long, now: Long = System.currentTimeMillis()): Boolean = postTime > lastRelease(now)
}
