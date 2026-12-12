package com.supershade.overlay

import com.supershade.settings.MotionProfile

/**
 * Pure gesture/animation rules for the shade, kept free of Android types so they can be
 * unit-tested. Progress is 0 (hidden) .. 1 (open); velocities are progress units per
 * second (positive = towards open).
 */
object ShadePhysics {
    /** Opening drag commits once the panel is this far down. */
    const val OPEN_COMMIT = 0.30f
    /** Closing drag commits once the panel has moved up past this point (12% of travel). */
    const val CLOSE_COMMIT = 0.88f
    /** Release speed (dp/s) that decides the outcome regardless of position. */
    const val FLING_DP_PER_SEC = 350f
    /** Largest stretch past fully open, as a fraction of travel. */
    const val MAX_OVERPULL = 0.03f

    enum class Transition { OPEN, CLOSE, DISMISS_FAST, EXPAND, COLLAPSE }

    data class Spring(val dampingRatio: Float, val stiffness: Float)

    /**
     * Maps unresisted finger travel to displayed progress. Inside 0..1 it is 1:1; past
     * fully open it approaches [MAX_OVERPULL] asymptotically (no hard stop, no jump), and
     * it never goes below 0.
     */
    fun rubberBand(finger: Float): Float {
        if (finger <= 1f) return finger.coerceAtLeast(0f)
        val excess = finger - 1f
        // Rational curve: slope 0.55 at the boundary, saturating at MAX_OVERPULL.
        val k = 0.55f / MAX_OVERPULL
        return 1f + MAX_OVERPULL * (1f - 1f / (1f + excess * k))
    }

    /** Inverse of [rubberBand] for picking up a drag from an over-pulled position. */
    fun fingerFor(displayed: Float): Float {
        if (displayed <= 1f) return displayed.coerceAtLeast(0f)
        val y = ((displayed - 1f) / MAX_OVERPULL).coerceAtMost(0.999f)
        val k = 0.55f / MAX_OVERPULL
        return 1f + (1f / (1f - y) - 1f) / k
    }

    fun commitThreshold(startedClosed: Boolean): Float = if (startedClosed) OPEN_COMMIT else CLOSE_COMMIT

    /**
     * Release decision: velocity first (a flick always wins), position otherwise.
     * [flingThreshold] is [FLING_DP_PER_SEC] converted to progress/s for the current panel.
     */
    fun shouldOpenOnRelease(progress: Float, velocity: Float, startedClosed: Boolean, flingThreshold: Float): Boolean =
        when {
            velocity > flingThreshold -> true
            velocity < -flingThreshold -> false
            else -> progress >= commitThreshold(startedClosed)
        }

    /**
     * Spring per transition. Opening may keep a trace of life in Quality; closing is
     * critically damped and a little stiffer so it gets out of the way; dismissals caused
     * by the system (Home, Recents, app launch) are faster still; QS expand/collapse never
     * bounce.
     */
    fun springFor(transition: Transition, profile: MotionProfile): Spring {
        val k = profile.stiffness
        return when (transition) {
            Transition.OPEN -> Spring(profile.dampingRatio, k)
            Transition.CLOSE -> Spring(1f, k * 1.35f)
            Transition.DISMISS_FAST -> Spring(1f, k * 2.0f)
            Transition.EXPAND -> Spring(1f, k * 0.9f)
            Transition.COLLAPSE -> Spring(1f, k * 1.1f)
        }
    }

    fun transitionFor(reason: DismissReason): Transition = when (reason) {
        DismissReason.HOME, DismissReason.RECENTS, DismissReason.LAUNCH, DismissReason.FOCUS_LOST -> Transition.DISMISS_FAST
        else -> Transition.CLOSE
    }
}
