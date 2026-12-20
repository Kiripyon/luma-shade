package com.supershade.domain.rules

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuietHoursTest {

    private val overnight = QuietHours(enabled = true, startMin = 22 * 60, endMin = 7 * 60)
    private val daytime = QuietHours(enabled = true, startMin = 9 * 60, endMin = 17 * 60)

    @Test
    fun overnightWindowWrapsPastMidnight() {
        assertTrue(overnight.isActive(LocalTime.of(22, 0)))
        assertTrue(overnight.isActive(LocalTime.of(23, 59)))
        assertTrue(overnight.isActive(LocalTime.of(0, 0)))
        assertTrue(overnight.isActive(LocalTime.of(6, 59)))
        assertFalse(overnight.isActive(LocalTime.of(7, 0)))
        assertFalse(overnight.isActive(LocalTime.of(12, 0)))
        assertFalse(overnight.isActive(LocalTime.of(21, 59)))
    }

    @Test
    fun sameDayWindowEndIsExclusive() {
        assertFalse(daytime.isActive(LocalTime.of(8, 59)))
        assertTrue(daytime.isActive(LocalTime.of(9, 0)))
        assertTrue(daytime.isActive(LocalTime.of(16, 59)))
        assertFalse(daytime.isActive(LocalTime.of(17, 0)))
    }

    @Test
    fun disabledOrEmptyWindowIsNeverActive() {
        assertFalse(overnight.copy(enabled = false).isActive(LocalTime.of(23, 0)))
        assertFalse(QuietHours(enabled = true, startMin = 600, endMin = 600).isActive(LocalTime.of(10, 0)))
    }

    @Test
    fun encodeDecodeRoundTrip() {
        assertEquals(overnight, QuietHours.decode(overnight.encode()))
        assertEquals(daytime.copy(enabled = false), QuietHours.decode(daytime.copy(enabled = false).encode()))
    }

    @Test
    fun badInputFallsBackToDefaults() {
        assertEquals(QuietHours(), QuietHours.decode(null))
        assertEquals(QuietHours(), QuietHours.decode(""))
        assertEquals(QuietHours(), QuietHours.decode("1,2"))
        assertEquals(QuietHours(), QuietHours.decode("a,b,c"))
    }

    @Test
    fun decodeClampsOutOfRangeMinutes() {
        val q = QuietHours.decode("1,1500,-5")
        assertEquals(1439, q.startMin)
        assertEquals(0, q.endMin)
    }
}
