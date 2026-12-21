package com.supershade.domain.rules

import java.time.LocalTime

/**
 * Pop-up quiet hours: between [startMin] and [endMin] (minutes after midnight, may wrap past
 * midnight) Luma shows no pop-ups, except urgent ones (calls, alarms). Notifications still
 * arrive in the shade as usual.
 */
data class QuietHours(
    val enabled: Boolean = false,
    val startMin: Int = 22 * 60,
    val endMin: Int = 7 * 60,
    /** Also switch Do Not Disturb (priority only) on for the window. Needs Do Not Disturb access. */
    val dnd: Boolean = false,
) {

    fun isActive(now: LocalTime = LocalTime.now()): Boolean {
        if (!enabled || startMin == endMin) return false
        val m = now.hour * 60 + now.minute
        return if (startMin < endMin) m in startMin until endMin else m >= startMin || m < endMin
    }

    /** Milliseconds from [now] until the window next starts or ends. */
    fun millisUntilChange(now: java.time.LocalDateTime = java.time.LocalDateTime.now()): Long {
        val today = now.toLocalDate()
        val next = listOf(startMin, endMin)
            .flatMap { m -> listOf(0L, 1L).map { d -> today.plusDays(d).atStartOfDay().plusMinutes(m.toLong()) } }
            .filter { it.isAfter(now) }
            .minOrNull() ?: now.plusDays(1)
        return java.time.Duration.between(now, next).toMillis()
    }

    fun encode(): String = "${if (enabled) 1 else 0},$startMin,$endMin,${if (dnd) 1 else 0}"

    companion object {
        fun decode(raw: String?): QuietHours {
            val p = raw?.split(",")?.mapNotNull { it.trim().toIntOrNull() } ?: return QuietHours()
            if (p.size != 3 && p.size != 4) return QuietHours()
            return QuietHours(p[0] == 1, p[1].coerceIn(0, 1439), p[2].coerceIn(0, 1439), dnd = p.getOrNull(3) == 1)
        }
    }
}
