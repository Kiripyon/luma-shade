package com.supershade.domain.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DismissedHistoryCodecTest {

    private val day = 86_400_000L
    private val now = 100 * day

    private fun rec(key: String, ageDays: Double, title: String = "Chat", text: String = "hello") =
        StoredDismissal(
            key = key, packageName = "pkg", title = title, text = text,
            postTime = now - (ageDays * day).toLong() - 1000,
            dismissedTime = now - (ageDays * day).toLong(),
        )

    @Test
    fun dropsEntriesOlderThanRetention() {
        val kept = DismissedHistoryCodec.select(listOf(rec("new", 1.0), rec("old", 4.0)), 3, now)
        assertEquals(listOf("new"), kept.map { it.key })
    }

    @Test
    fun entryExactlyAtTheCutoffIsKept() {
        val kept = DismissedHistoryCodec.select(listOf(rec("edge", 3.0)), 3, now)
        assertEquals(listOf("edge"), kept.map { it.key })
    }

    @Test
    fun neverKeepsNotificationsWithOneTimeCodes() {
        val kept = DismissedHistoryCodec.select(
            listOf(rec("otp", 0.1, "Bank", "Your verification code is 123456"), rec("ok", 0.1)),
            7, now,
        )
        assertEquals(listOf("ok"), kept.map { it.key })
    }

    @Test
    fun newestFirstAndOneEntryPerKey() {
        val kept = DismissedHistoryCodec.select(
            listOf(rec("a", 2.0), rec("b", 0.5), rec("a", 0.2, text = "again")),
            7, now,
        )
        assertEquals(listOf("a", "b"), kept.map { it.key })
        assertEquals("again", kept.first().text)
    }

    @Test
    fun capsTheNumberOfEntries() {
        val many = (1..300).map { rec("k$it", 0.001 * it) }
        assertEquals(DismissedHistoryCodec.MAX_RECORDS, DismissedHistoryCodec.select(many, 7, now).size)
    }

    @Test
    fun retentionIsClampedToAllowedRange() {
        val tooLow = DismissedHistoryCodec.select(listOf(rec("x", 0.5), rec("y", 2.0)), 0, now)
        assertEquals(listOf("x"), tooLow.map { it.key })
        val tooHigh = DismissedHistoryCodec.select(listOf(rec("z", 29.0), rec("w", 31.0)), 999, now)
        assertEquals(listOf("z"), tooHigh.map { it.key })
    }

    @Test
    fun encodeDecodeRoundTrip() {
        val records = listOf(rec("a", 1.0), rec("b", 2.0).copy(channelId = "chan", removalReason = 2, isClearable = false))
        assertEquals(records, DismissedHistoryCodec.decode(DismissedHistoryCodec.encode(records)))
    }

    @Test
    fun badOrEmptyFileDecodesToEmpty() {
        assertTrue(DismissedHistoryCodec.decode(null).isEmpty())
        assertTrue(DismissedHistoryCodec.decode("").isEmpty())
        assertTrue(DismissedHistoryCodec.decode("{broken").isEmpty())
    }
}
