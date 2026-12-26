package com.supershade.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WifiGenerationTest {
    @Test fun namesEachGeneration() {
        assertEquals("Wi-Fi 5", wifiGenerationLabel(5, 5180))
        assertEquals("Wi-Fi 6", wifiGenerationLabel(6, 5180))
        assertEquals("Wi-Fi 6E", wifiGenerationLabel(6, 6115))
        assertEquals("Wi-Fi 7", wifiGenerationLabel(8, 6115))
    }

    @Test fun unknownAndSixtyGigahertzHaveNoLabel() {
        assertNull(wifiGenerationLabel(1, 2412))
        assertNull(wifiGenerationLabel(7, 60000))
    }
}
