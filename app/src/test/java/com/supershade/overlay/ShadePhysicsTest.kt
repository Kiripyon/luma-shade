package com.supershade.overlay

import com.supershade.settings.MotionPreset
import com.supershade.settings.MotionProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShadePhysicsTest {

    @Test
    fun rubberBandIsIdentityInsideRangeAndContinuousAtBoundary() {
        assertEquals(0f, ShadePhysics.rubberBand(-0.2f), 0f)
        assertEquals(0.5f, ShadePhysics.rubberBand(0.5f), 0f)
        assertEquals(1f, ShadePhysics.rubberBand(1f), 0f)
        // No jump just past the boundary
        assertEquals(1f, ShadePhysics.rubberBand(1.0001f), 0.001f)
    }

    @Test
    fun rubberBandIsMonotonicAndBounded() {
        var last = 1f
        var x = 1f
        while (x < 5f) {
            val y = ShadePhysics.rubberBand(x)
            assertTrue("monotonic at $x", y >= last)
            assertTrue("bounded at $x", y < 1f + ShadePhysics.MAX_OVERPULL)
            last = y
            x += 0.05f
        }
    }

    @Test
    fun fingerForInvertsRubberBand() {
        listOf(0f, 0.3f, 1f, 1.05f, 1.3f, 2f).forEach { f ->
            assertEquals(f, ShadePhysics.fingerFor(ShadePhysics.rubberBand(f)), 0.01f)
        }
    }

    @Test
    fun flickWinsOverPosition() {
        val fling = 0.2f
        assertTrue(ShadePhysics.shouldOpenOnRelease(0.05f, 0.5f, startedClosed = true, flingThreshold = fling))
        assertFalse(ShadePhysics.shouldOpenOnRelease(0.98f, -0.5f, startedClosed = false, flingThreshold = fling))
    }

    @Test
    fun slowReleaseUsesDirectionalThresholds() {
        val fling = 0.2f
        // Opening: past 30% stays open
        assertTrue(ShadePhysics.shouldOpenOnRelease(0.31f, 0f, startedClosed = true, flingThreshold = fling))
        assertFalse(ShadePhysics.shouldOpenOnRelease(0.29f, 0f, startedClosed = true, flingThreshold = fling))
        // Closing: 12% upward travel closes
        assertFalse(ShadePhysics.shouldOpenOnRelease(0.87f, 0f, startedClosed = false, flingThreshold = fling))
        assertTrue(ShadePhysics.shouldOpenOnRelease(0.90f, 0f, startedClosed = false, flingThreshold = fling))
    }

    @Test
    fun closingIsStifferAndNeverBounces() {
        MotionPreset.entries.forEach { preset ->
            val p = MotionProfile.defaultsFor(preset)
            val open = ShadePhysics.springFor(ShadePhysics.Transition.OPEN, p)
            val close = ShadePhysics.springFor(ShadePhysics.Transition.CLOSE, p)
            val fast = ShadePhysics.springFor(ShadePhysics.Transition.DISMISS_FAST, p)
            assertEquals(1f, close.dampingRatio, 0f)
            assertEquals(1f, fast.dampingRatio, 0f)
            assertTrue(close.stiffness > open.stiffness)
            assertTrue(fast.stiffness > close.stiffness)
            assertEquals(1f, ShadePhysics.springFor(ShadePhysics.Transition.EXPAND, p).dampingRatio, 0f)
            assertEquals(1f, ShadePhysics.springFor(ShadePhysics.Transition.COLLAPSE, p).dampingRatio, 0f)
        }
    }

    @Test
    fun systemDismissalsUseFastSpring() {
        assertEquals(ShadePhysics.Transition.DISMISS_FAST, ShadePhysics.transitionFor(DismissReason.HOME))
        assertEquals(ShadePhysics.Transition.DISMISS_FAST, ShadePhysics.transitionFor(DismissReason.LAUNCH))
        assertEquals(ShadePhysics.Transition.CLOSE, ShadePhysics.transitionFor(DismissReason.BACK))
        assertEquals(ShadePhysics.Transition.CLOSE, ShadePhysics.transitionFor(DismissReason.SWIPE))
    }
}
