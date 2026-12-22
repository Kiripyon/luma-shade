package com.supershade.domain.notification

import org.junit.Assert.assertEquals
import org.junit.Test

class PinSnoozeCodecTest {
    @Test fun roundTripKeepsKeysWithSeparators() {
        val snoozes = mapOf("0|com.chat|7|room:12|10001" to 5_000L)
        assertEquals(snoozes, PinSnoozeCodec.decodeSnoozes(PinSnoozeCodec.encodeSnoozes(snoozes), now = 1_000L))
    }

    @Test fun expiredAndBrokenEntriesAreDropped() {
        val entries = setOf("500:old", "nonsense", "9000:", "9000:live")
        assertEquals(mapOf("live" to 9_000L), PinSnoozeCodec.decodeSnoozes(entries, now = 1_000L))
    }

    @Test fun packageComesFromTheKey() {
        assertEquals("com.chat", PinSnoozeCodec.packageOf("0|com.chat|7|null|10001"))
        assertEquals("", PinSnoozeCodec.packageOf("plain"))
    }
}
