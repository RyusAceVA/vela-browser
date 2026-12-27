/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/**
 * Clean-room perceptual color engine using OKLCH hue/chroma paired with CIELAB L* lightness tones.
 *
 * Generates WCAG-consistent Material 3 Light, Dark, Dusk, and OLED [ColorScheme]s from any seed color,
 * allowing every application to establish its own brand identity without sacrificing M3 contrast.
 */
object TonalPaletteGenerator {

    private fun srgbToLinear(channel: Double): Double =
        if (channel <= 0.04045) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)

    private fun linearToSrgb(channel: Double): Double =
        if (channel <= 0.0031308) 12.92 * channel else 1.055 * channel.pow(1.0 / 2.4) - 0.055

    /** Extracts (chroma, hueDegrees) in OKLCH space from an sRGB [Color]. */
    fun toOklchChromaHue(color: Color): Pair<Double, Double> {
        val argb = color.toArgb()
        val r = srgbToLinear(((argb shr 16) and 0xFF) / 255.0)
        val g = srgbToLinear(((argb shr 8) and 0xFF) / 255.0)
        val b = srgbToLinear((argb and 0xFF) / 255.0)

        val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
        val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
        val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)

        val a = 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s
        val bb = 0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
        val chroma = hypot(a, bb)
        val hue = (Math.toDegrees(atan2(bb, a)) + 360.0) % 360.0
        return chroma to hue
    }

    private fun oklabToLinearRgb(lStar: Double, a: Double, b: Double): DoubleArray {
        val l = (lStar + 0.3963377774 * a + 0.2158037573 * b).let { it * it * it }
        val m = (lStar - 0.1055613458 * a - 0.0638541728 * b).let { it * it * it }
        val s = (lStar - 0.0894841775 * a - 1.2914855480 * b).let { it * it * it }
        return doubleArrayOf(
            +4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
            -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
            -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s,
        )
    }

    /**
     * Resolves an in-gamut sRGB [Color] at the requested OKLCH [hueDegrees], [chroma],
     * and CIELAB [tone] (0..100).
     */
    fun colorAtTone(hueDegrees: Double, chroma: Double, tone: Int): Color {
        if (tone <= 0) return Color.Black
        if (tone >= 100) return Color.White
        val t = tone.toDouble()
        val targetY = if (t > 8.0) ((t + 16.0) / 116.0).pow(3.0) else t / 903.2962962
        val rad = Math.toRadians(hueDegrees)
        val cosH = cos(rad)
        val sinH = sin(rad)

        fun solveLightness(c: Double): DoubleArray {
            var lo = 0.0
            var hi = 1.0
            var rgb = oklabToLinearRgb(0.5, c * cosH, c * sinH)
            repeat(22) {
                val mid = (lo + hi) * 0.5
                rgb = oklabToLinearRgb(mid, c * cosH, c * sinH)
                val y = 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2]
                if (y < targetY) lo = mid else hi = mid
            }
            return rgb
        }

        fun inGamut(rgb: DoubleArray): Boolean =
            rgb[0] in -1e-4..1.0001 && rgb[1] in -1e-4..1.0001 && rgb[2] in -1e-4..1.0001

        var candidate = solveLightness(chroma)
        if (!inGamut(candidate)) {
            candidate = solveLightness(0.0)
            var lo = 0.0
            var hi = chroma
            repeat(14) {
                val mid = (lo + hi) * 0.5
                val test = solveLightness(mid)
                if (inGamut(test)) {
                    candidate = test
                    lo = mid
                } else {
                    hi = mid
                }
            }
        }
        val r = (linearToSrgb(candidate[0].coerceIn(0.0, 1.0)) * 255.0).toInt().coerceIn(0, 255)
        val g = (linearToSrgb(candidate[1].coerceIn(0.0, 1.0)) * 255.0).toInt().coerceIn(0, 255)
        val b = (linearToSrgb(candidate[2].coerceIn(0.0, 1.0)) * 255.0).toInt().coerceIn(0, 255)
        return Color(red = r, green = g, blue = b)
    }

    private class ToneRamp(private val hue: Double, private val chroma: Double) {
        private val cache = HashMap<Int, Color>()
        operator fun get(tone: Int): Color = cache.getOrPut(tone) { colorAtTone(hue, chroma, tone) }
    }

    private fun adjustChroma(baseChroma: Double, style: PaletteStyle): Double = when (style) {
        PaletteStyle.SOFT -> baseChroma * 0.55
        PaletteStyle.VIBRANT -> if (baseChroma > 0.03) maxOf(baseChroma * 1.28, 0.15) else baseChroma
        PaletteStyle.TONAL -> if (baseChroma > 0.03) maxOf(baseChroma, 0.10) else baseChroma
    }.coerceAtMost(0.32)

    /**
     * Generates a complete [ExpressivePalette] from a [seed] color.
     */
    fun fromSeed(
        id: String,
        name: String,
        seed: Color,
        secondarySeed: Color? = null,
        tertiarySeed: Color? = null,
        style: PaletteStyle = PaletteStyle.TONAL,
        contrast: ExpressiveContrastLevel = ExpressiveContrastLevel.STANDARD,
    ): ExpressivePalette {
        val (baseChroma, hue) = toOklchChromaHue(seed)
        val primaryChroma = adjustChroma(baseChroma, style)
        val p = ToneRamp(hue, primaryChroma)

        val s = secondarySeed?.let {
            val (c, h) = toOklchChromaHue(it)
            ToneRamp(h, adjustChroma(c, style) * 0.8)
        } ?: ToneRamp(hue, (primaryChroma * 0.35).coerceAtMost(0.06))

        val t = tertiarySeed?.let {
            val (c, h) = toOklchChromaHue(it)
            ToneRamp(h, adjustChroma(c, style))
        } ?: ToneRamp((hue + 60.0) % 360.0, primaryChroma * 0.82)

        val neutralChroma = when (style) {
            PaletteStyle.SOFT -> 0.006
            PaletteStyle.VIBRANT -> 0.018
            PaletteStyle.TONAL -> 0.012
        }.coerceAtMost(primaryChroma)

        val n = ToneRamp(hue, neutralChroma)
        val nv = ToneRamp(hue, neutralChroma * 2.0)
        val err = ToneRamp(27.0, 0.18)

        val lightPrimaryTone = when (contrast) {
            ExpressiveContrastLevel.STANDARD -> 40
            ExpressiveContrastLevel.MEDIUM -> 30
            ExpressiveContrastLevel.HIGH -> 22
        }
        val darkPrimaryTone = when (contrast) {
            ExpressiveContrastLevel.STANDARD -> 80
            ExpressiveContrastLevel.MEDIUM -> 87
            ExpressiveContrastLevel.HIGH -> 94
        }
        val lightOnSurfaceVariantTone = when (contrast) {
            ExpressiveContrastLevel.STANDARD -> 30
            ExpressiveContrastLevel.MEDIUM -> 22
            ExpressiveContrastLevel.HIGH -> 14
        }
        val darkOnSurfaceVariantTone = when (contrast) {
            ExpressiveContrastLevel.STANDARD -> 80
            ExpressiveContrastLevel.MEDIUM -> 88
            ExpressiveContrastLevel.HIGH -> 95
        }

        val light = lightColorScheme(
            primary = p[lightPrimaryTone],
            onPrimary = p[100],
            primaryContainer = p[90],
            onPrimaryContainer = p[10],
            inversePrimary = p[80],
            secondary = s[lightPrimaryTone],
            onSecondary = s[100],
            secondaryContainer = s[90],
            onSecondaryContainer = s[10],
            tertiary = t[lightPrimaryTone],
            onTertiary = t[100],
            tertiaryContainer = t[90],
            onTertiaryContainer = t[10],
            background = n[98],
            onBackground = n[10],
            surface = n[98],
            onSurface = n[10],
            surfaceVariant = nv[90],
            onSurfaceVariant = nv[lightOnSurfaceVariantTone],
            surfaceTint = p[lightPrimaryTone],
            inverseSurface = n[20],
            inverseOnSurface = n[95],
            error = err[lightPrimaryTone],
            onError = err[100],
            errorContainer = err[90],
            onErrorContainer = err[10],
            outline = nv[50],
            outlineVariant = nv[80],
            scrim = Color.Black,
            surfaceBright = n[98],
            surfaceContainerLowest = n[100],
            surfaceContainerLow = n[96],
            surfaceContainer = n[94],
            surfaceContainerHigh = n[92],
            surfaceContainerHighest = n[90],
            surfaceDim = n[87],
            primaryFixed = p[90],
            primaryFixedDim = p[80],
            onPrimaryFixed = p[10],
            onPrimaryFixedVariant = p[30],
            secondaryFixed = s[90],
            secondaryFixedDim = s[80],
            onSecondaryFixed = s[10],
            onSecondaryFixedVariant = s[30],
            tertiaryFixed = t[90],
            tertiaryFixedDim = t[80],
            onTertiaryFixed = t[10],
            onTertiaryFixedVariant = t[30],
        )

        val dark = darkColorScheme(
            primary = p[darkPrimaryTone],
            onPrimary = p[20],
            primaryContainer = p[30],
            onPrimaryContainer = p[90],
            inversePrimary = p[40],
            secondary = s[darkPrimaryTone],
            onSecondary = s[20],
            secondaryContainer = s[30],
            onSecondaryContainer = s[90],
            tertiary = t[darkPrimaryTone],
            onTertiary = t[20],
            tertiaryContainer = t[30],
            onTertiaryContainer = t[90],
            background = n[6],
            onBackground = n[90],
            surface = n[6],
            onSurface = n[90],
            surfaceVariant = nv[30],
            onSurfaceVariant = nv[darkOnSurfaceVariantTone],
            surfaceTint = p[darkPrimaryTone],
            inverseSurface = n[90],
            inverseOnSurface = n[20],
            error = err[80],
            onError = err[20],
            errorContainer = err[30],
            onErrorContainer = err[90],
            outline = nv[60],
            outlineVariant = nv[30],
            scrim = Color.Black,
            surfaceBright = n[24],
            surfaceContainerLowest = n[4],
            surfaceContainerLow = n[10],
            surfaceContainer = n[12],
            surfaceContainerHigh = n[17],
            surfaceContainerHighest = n[22],
            surfaceDim = n[6],
            primaryFixed = p[90],
            primaryFixedDim = p[80],
            onPrimaryFixed = p[10],
            onPrimaryFixedVariant = p[30],
            secondaryFixed = s[90],
            secondaryFixedDim = s[80],
            onSecondaryFixed = s[10],
            onSecondaryFixedVariant = s[30],
            tertiaryFixed = t[90],
            tertiaryFixedDim = t[80],
            onTertiaryFixed = t[10],
            onTertiaryFixedVariant = t[30],
        )

        return ExpressivePalette(
            id = id,
            name = name,
            light = light,
            dark = dark,
            dusk = dark.toDuskScheme(),
            oled = dark.toOledScheme(),
        )
    }

    /**
     * Derives a harmonious `(containerColor, contentColor)` tonal pair from any arbitrary [accent] color
     * so custom category badges or feature cards read naturally in both light and dark themes.
     */
    fun tonalPair(accent: Color, isLight: Boolean): Pair<Color, Color> {
        val (chroma, hue) = toOklchChromaHue(accent)
        val c = chroma.coerceIn(0.05, 0.22)
        return if (isLight) {
            colorAtTone(hue, c * 0.72, 90) to colorAtTone(hue, c, 28)
        } else {
            colorAtTone(hue, c * 0.75, 28) to colorAtTone(hue, c * 0.85, 88)
        }
    }
}
