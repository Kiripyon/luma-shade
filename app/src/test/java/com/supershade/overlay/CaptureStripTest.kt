package com.supershade.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class CaptureStripTest {
    @Test fun normalHeightUnlessFullscreen() {
        assertEquals(150, CaptureStrip.height(150, fullscreen = false, density = 3f))
        assertEquals(18, CaptureStrip.height(150, fullscreen = true, density = 3f))
    }
}
