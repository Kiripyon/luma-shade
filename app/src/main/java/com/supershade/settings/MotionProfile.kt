package com.supershade.settings

/**
 * Performance & Motion presets. A preset supplies defaults; any individual value the
 * user changes is stored as an override on top of it (see [ShadeSettings.motionProfile]).
 */
enum class MotionPreset(val id: String, val label: String, val summary: String) {
    QUALITY("quality", "Quality", "Full blur and more expressive motion"),
    BALANCED("balanced", "Balanced", "Moderate blur, responsive motion"),
    PERFORMANCE("performance", "Performance", "Minimal effects, fastest dismissal");

    companion object {
        fun fromId(id: String?): MotionPreset = entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

data class MotionProfile(
    val preset: MotionPreset = MotionPreset.BALANCED,
    /** Multiplies how long open/close springs take to settle (1.0 = default). */
    val durationScale: Float = 1.0f,
    /** 0 = window blur off (translucent tint only), 1 = full blur radius. */
    val blurIntensity: Float = 0.75f,
    /** Keep the shade's window and UI composed while hidden so opening is warm. */
    val preloadOverlay: Boolean = true,
    /** Ask for the display's highest refresh rate while the shade is visible. */
    val preferHighRefresh: Boolean = true,
    /** Replace slides with short fades and remove overshoot. */
    val reducedMotion: Boolean = false,
    /** True when one or more values differ from the preset's defaults. */
    val isCustomised: Boolean = false,
) {
    /** How many blur radius steps are applied while a gesture is in flight (0 = only when settled). */
    val blurStepsDuringGesture: Int
        get() = when (preset) {
            MotionPreset.QUALITY -> 6
            MotionPreset.BALANCED -> 3
            MotionPreset.PERFORMANCE -> 0
        }

    /** Light parallax/scale during gestures (Quality only). */
    val expressive: Boolean get() = preset == MotionPreset.QUALITY && !reducedMotion

    /** Spring damping: slight life in Quality, none otherwise. */
    val dampingRatio: Float get() = if (expressive) 0.86f else 1.0f

    /** Spring stiffness scaled so settle time grows linearly with [durationScale]. */
    val stiffness: Float
        get() {
            val s = durationScale.coerceIn(MIN_DURATION_SCALE, MAX_DURATION_SCALE)
            val base = if (reducedMotion) 1600f else 700f
            return base / (s * s)
        }

    companion object {
        const val MIN_DURATION_SCALE = 0.5f
        const val MAX_DURATION_SCALE = 1.6f

        fun defaultsFor(preset: MotionPreset): MotionProfile = when (preset) {
            MotionPreset.QUALITY -> MotionProfile(preset, 1.15f, 1.0f, true, true, false)
            MotionPreset.BALANCED -> MotionProfile(preset, 1.0f, 0.75f, true, true, false)
            MotionPreset.PERFORMANCE -> MotionProfile(preset, 0.75f, 0.0f, true, true, false)
        }
    }
}
