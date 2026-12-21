package com.supershade.domain.rules

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DigestTest {

    private val zone = ZoneId.systemDefault()
    private var saved: List<Int> = emptyList()

    private fun ms(day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(2026, 12, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    @Before
    fun setUp() {
        saved = Digest.times
        Digest.times = listOf(12 * 60, 18 * 60)
    }

    @After
    fun tearDown() {
        Digest.times = saved
    }

    @Test
    fun betweenReleases() {
        val now = ms(20, 13)
        assertEquals(ms(20, 12), Digest.lastRelease(now))
        assertEquals(ms(20, 18), Digest.nextRelease(now))
    }

    @Test
    fun afterLastReleaseOfTheDayNextIsTomorrowMorning() {
        val now = ms(20, 19)
        assertEquals(ms(20, 18), Digest.lastRelease(now))
        assertEquals(ms(21, 12), Digest.nextRelease(now))
    }

    @Test
    fun beforeFirstReleaseLastIsYesterdayEvening() {
        val now = ms(20, 8)
        assertEquals(ms(19, 18), Digest.lastRelease(now))
        assertEquals(ms(20, 12), Digest.nextRelease(now))
    }

    @Test
    fun exactlyAtDigestTimeCountsAsReleased() {
        val now = ms(20, 12)
        assertEquals(now, Digest.lastRelease(now))
        assertEquals(ms(20, 18), Digest.nextRelease(now))
    }

    @Test
    fun heldUntilTheNextDigest() {
        val now = ms(20, 13)
        assertTrue(Digest.isHeld(ms(20, 12, 30), now))
        assertFalse(Digest.isHeld(ms(20, 11), now))
        assertFalse(Digest.isHeld(ms(20, 12), now))
    }

    @Test
    fun encodeSortsAndDecodeCleans() {
        assertEquals("720,1080", Digest.encode(listOf(1080, 720)))
        assertEquals(listOf(720, 1080), Digest.decode("1080, 720,720,2000,abc"))
    }

    @Test
    fun emptyOrUnusableDecodeFallsBackToDefault() {
        val default = listOf(12 * 60, 18 * 60)
        assertEquals(default, Digest.decode(null))
        assertEquals(default, Digest.decode(""))
        assertEquals(default, Digest.decode("x,y,3000"))
    }
}
