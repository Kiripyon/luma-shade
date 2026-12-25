package com.supershade.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf

sealed class ShadeTheme {
    data object OneUI : ShadeTheme()
    data object Pixel : ShadeTheme()
    data object PureMaterial : ShadeTheme()
    data object Nothing : ShadeTheme()
    data object Cyberpunk : ShadeTheme()
    /** Control Center-style modules. `is ShadeTheme.Glass` matches both looks. */
    sealed class Glass : ShadeTheme() {
        /** Frosted white modules. */
        data object Frosted : Glass()
        /** Smoky dark modules, rounded-square tiles, a volume bar and a media card that expands. */
        data object Dark : Glass()
    }
}

enum class DarkThemeMode {
    SYSTEM,
    DARK,
    LIGHT,
    AMOLED
}

val LocalShadeTheme = staticCompositionLocalOf<ShadeTheme> { ShadeTheme.OneUI }
