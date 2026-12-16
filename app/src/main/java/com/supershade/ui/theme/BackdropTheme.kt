package com.supershade.ui.theme

import androidx.compose.runtime.compositionLocalOf

enum class BackdropTheme(
    val id: String,
    val label: String,
    val subtitle: String,
) {
    FROSTED_GLASS(
        id = "frosted",
        label = "Frosted Glass",
        subtitle = "Soft frosted glass",
    ),
    LIQUID_GLASS(
        id = "liquid",
        label = "Liquid Glass",
        subtitle = "Clear glass with a light sheen",
    ),
    BLURRY(
        id = "blurry",
        label = "Blurry",
        subtitle = "Heavy blur, easiest to read",
    ),
    OPAQUE(
        id = "opaque",
        label = "Opaque",
        subtitle = "Solid, no see-through",
    ),
    TRANSPARENT(
        id = "transparent",
        label = "Transparent",
        subtitle = "See-through, lightly tinted",
    );

    companion object {
        fun fromId(id: String?): BackdropTheme =
            entries.firstOrNull { it.id == id } ?: FROSTED_GLASS
    }
}

val LocalBackdropTheme = compositionLocalOf { BackdropTheme.FROSTED_GLASS }
