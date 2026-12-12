package com.supershade.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionProfileTest {

    @Test
    fun presetsOrderedByEffectCost() {
        val q = MotionProfile.defaultsFor(MotionPreset.QUALITY)
        val b = MotionProfile.defaultsFor(MotionPreset.BALANCED)
        val p = MotionProfile.defaultsFor(MotionPreset.PERFORMANCE)
        assertTrue(q.blurIntensity > b.blurIntensity && b.blurIntensity > p.blurIntensity)
        assertEquals(0f, p.blurIntensity, 0f)
        assertTrue(q.blurStepsDuringGesture > b.blurStepsDuringGesture)
        assertEquals(0, p.blurStepsDuringGesture)
    }

    @Test
    fun performanceSettlesFastestAndNoPresetOvershootsMuch() {
        val stiff = MotionPreset.entries.associateWith { MotionProfile.defaultsFor(it).stiffness }
        assertTrue(stiff.getValue(MotionPreset.PERFORMANCE) > stiff.getValue(MotionPreset.BALANCED))
        assertTrue(stiff.getValue(MotionPreset.BALANCED) > stiff.getValue(MotionPreset.QUALITY))
        MotionPreset.entries.forEach { assertTrue(MotionProfile.defaultsFor(it).dampingRatio >= 0.85f) }
    }

    @Test
    fun durationScaleIsClampedAndMonotonic() {
        val slow = MotionProfile(durationScale = 99f).stiffness
        val max = MotionProfile(durationScale = MotionProfile.MAX_DURATION_SCALE).stiffness
        assertEquals(max, slow, 0.001f)
        assertTrue(MotionProfile(durationScale = 0.6f).stiffness > MotionProfile(durationScale = 1.2f).stiffness)
    }

    @Test
    fun reducedMotionDisablesExpressiveEffects() {
        val q = MotionProfile.defaultsFor(MotionPreset.QUALITY)
        assertTrue(q.expressive)
        val reduced = q.copy(reducedMotion = true)
        assertFalse(reduced.expressive)
        assertEquals(1f, reduced.dampingRatio, 0f)
        assertTrue(reduced.stiffness > q.stiffness)
    }

    @Test
    fun unknownPresetIdFallsBackToBalanced() {
        assertEquals(MotionPreset.BALANCED, MotionPreset.fromId("nonsense"))
        assertEquals(MotionPreset.QUALITY, MotionPreset.fromId("quality"))
    }
}
