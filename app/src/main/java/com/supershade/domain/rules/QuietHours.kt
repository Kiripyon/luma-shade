package com.supershade.domain.rules

import java.time.LocalTime

/**
 * Pop-up quiet hours: between [startMin] and [endMin] (minutes after midnight, may wrap past
 * midnight) Luma shows no pop-ups, except urgent ones (calls, alarms). Notifications still
 * arrive in the shade as usual.
 */
data class QuietHours(val enabled: Boolean = false, val startMin: Int = 22 * 60, val endMin: Int = 7 * 60) {

    fun isActive(now: LocalTime = LocalTime.now()): Boolean {
        if (!enabled || startMin == endMin) return false
        val m = now.hour * 60 + now.minute
        return if (startMin < endMin) m in startMin until endMin else m >= startMin || m < endMin
    }

    fun encode(): String = "${if (enabled) 1 else 0},$startMin,$endMin"

    companion object {
        fun decode(raw: String?): QuietHours {
            val p = raw?.split(",")?.mapNotNull { it.trim().toIntOrNull() } ?: return QuietHours()
            if (p.size != 3) return QuietHours()
            return QuietHours(p[0] == 1, p[1].coerceIn(0, 1439), p[2].coerceIn(0, 1439))
        }
    }
}
