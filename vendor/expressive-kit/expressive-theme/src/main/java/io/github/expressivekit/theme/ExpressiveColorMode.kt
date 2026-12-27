/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Supported surface brightness modes for [ExpressiveTheme].
 */
enum class ExpressiveColorMode {
    /** Follows system dark mode setting. */
    SYSTEM,

    /** Standard Material 3 light surfaces. */
    LIGHT,

    /** Standard Material 3 dark surfaces. */
    DARK,

    /** Elevated softer dark mode lifting surfaces slightly toward onSurface. */
    DUSK,

    /** Pure black (#000000) background and lowest containers for AMOLED displays. */
    OLED,
}

/**
 * Contrast levels aligned with Material 3 accessibility guidance.
 */
enum class ExpressiveContrastLevel {
    STANDARD,
    MEDIUM,
    HIGH,
}

/**
 * Chromatic intensity style used when generating palettes from seed colors.
 */
enum class PaletteStyle {
    TONAL,
    SOFT,
    VIBRANT,
}

/**
 * Complete multi-mode Material 3 [ColorScheme] bundle.
 */
@Immutable
data class ExpressivePalette(
    val id: String,
    val name: String,
    val light: ColorScheme,
    val dark: ColorScheme,
    val dusk: ColorScheme = dark.toDuskScheme(),
    val oled: ColorScheme = dark.toOledScheme(),
) {
    fun resolve(mode: ExpressiveColorMode, systemDark: Boolean): ColorScheme = when (mode) {
        ExpressiveColorMode.LIGHT -> light
        ExpressiveColorMode.DARK -> dark
        ExpressiveColorMode.DUSK -> dusk
        ExpressiveColorMode.OLED -> oled
        ExpressiveColorMode.SYSTEM -> if (systemDark) dark else light
    }
}

/** True when the scheme's surface has light luminance. */
val ColorScheme.isLight: Boolean
    get() = (0.299f * surface.red + 0.587f * surface.green + 0.114f * surface.blue) > 0.5f

/** Converts a dark [ColorScheme] into a softer Dusk variant by lifting surfaces toward `onSurface`. */
fun ColorScheme.toDuskScheme(): ColorScheme {
    fun lift(c: Color, factor: Float): Color = lerp(c, onSurface, factor)
    return copy(
        background = lift(surface, 0.07f),
        surface = lift(surface, 0.07f),
        surfaceDim = lift(surfaceDim, 0.07f),
        surfaceContainerLowest = lift(surfaceContainerLowest, 0.05f),
        surfaceContainerLow = lift(surfaceContainerLow, 0.08f),
        surfaceContainer = lift(surfaceContainer, 0.08f),
        surfaceContainerHigh = lift(surfaceContainerHigh, 0.09f),
        surfaceContainerHighest = lift(surfaceContainerHighest, 0.10f),
        surfaceVariant = lift(surfaceVariant, 0.10f),
        surfaceBright = lift(surfaceBright, 0.10f),
    )
}

/** Converts a dark [ColorScheme] into a true-black OLED variant. */
fun ColorScheme.toOledScheme(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = lerp(Color.Black, surfaceContainerLow, 0.55f),
    surfaceContainer = lerp(Color.Black, surfaceContainer, 0.72f),
)
