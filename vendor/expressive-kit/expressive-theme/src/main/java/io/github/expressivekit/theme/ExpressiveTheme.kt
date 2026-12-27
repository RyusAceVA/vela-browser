/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.core.view.WindowCompat
import io.github.expressivekit.tokens.ExpressiveShapes
import io.github.expressivekit.tokens.LocalWindowWidthClass
import io.github.expressivekit.tokens.rememberWindowWidthClass

/** Current application font scale multiplier applied inside [ExpressiveTheme]. */
val LocalExpressiveFontScale = compositionLocalOf { 1f }

private fun TextStyle.scaledWith(fontFamily: FontFamily?, scale: Float): TextStyle {
    var result = if (fontFamily != null) copy(fontFamily = fontFamily) else this
    if (scale != 1f) {
        result = result.copy(
            fontSize = if (result.fontSize.isSp) result.fontSize * scale else result.fontSize,
            lineHeight = if (result.lineHeight.isSp) result.lineHeight * scale else result.lineHeight,
        )
    }
    return result
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun expressiveTypography(
    fontFamily: FontFamily? = null,
    fontScale: Float = 1f,
): Typography = Typography().run {
    Typography(
        displayLarge = displayLarge.scaledWith(fontFamily, fontScale),
        displayMedium = displayMedium.scaledWith(fontFamily, fontScale),
        displaySmall = displaySmall.scaledWith(fontFamily, fontScale),
        headlineLarge = headlineLarge.scaledWith(fontFamily, fontScale),
        headlineMedium = headlineMedium.scaledWith(fontFamily, fontScale),
        headlineSmall = headlineSmall.scaledWith(fontFamily, fontScale),
        titleLarge = titleLarge.scaledWith(fontFamily, fontScale),
        titleMedium = titleMedium.scaledWith(fontFamily, fontScale),
        titleSmall = titleSmall.scaledWith(fontFamily, fontScale),
        bodyLarge = bodyLarge.scaledWith(fontFamily, fontScale),
        bodyMedium = bodyMedium.scaledWith(fontFamily, fontScale),
        bodySmall = bodySmall.scaledWith(fontFamily, fontScale),
        labelLarge = labelLarge.scaledWith(fontFamily, fontScale),
        labelMedium = labelMedium.scaledWith(fontFamily, fontScale),
        labelSmall = labelSmall.scaledWith(fontFamily, fontScale),
        displayLargeEmphasized = displayLargeEmphasized.scaledWith(fontFamily, fontScale),
        displayMediumEmphasized = displayMediumEmphasized.scaledWith(fontFamily, fontScale),
        displaySmallEmphasized = displaySmallEmphasized.scaledWith(fontFamily, fontScale),
        headlineLargeEmphasized = headlineLargeEmphasized.scaledWith(fontFamily, fontScale),
        headlineMediumEmphasized = headlineMediumEmphasized.scaledWith(fontFamily, fontScale),
        headlineSmallEmphasized = headlineSmallEmphasized.scaledWith(fontFamily, fontScale),
        titleLargeEmphasized = titleLargeEmphasized.scaledWith(fontFamily, fontScale),
        titleMediumEmphasized = titleMediumEmphasized.scaledWith(fontFamily, fontScale),
        titleSmallEmphasized = titleSmallEmphasized.scaledWith(fontFamily, fontScale),
        bodyLargeEmphasized = bodyLargeEmphasized.scaledWith(fontFamily, fontScale),
        bodyMediumEmphasized = bodyMediumEmphasized.scaledWith(fontFamily, fontScale),
        bodySmallEmphasized = bodySmallEmphasized.scaledWith(fontFamily, fontScale),
        labelLargeEmphasized = labelLargeEmphasized.scaledWith(fontFamily, fontScale),
        labelMediumEmphasized = labelMediumEmphasized.scaledWith(fontFamily, fontScale),
        labelSmallEmphasized = labelSmallEmphasized.scaledWith(fontFamily, fontScale),
    )
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Root theme composable built strictly on [MaterialExpressiveTheme].
 *
 * Supports Dynamic Color (Android 12+), Light / Dark / Dusk / OLED modes, custom palettes,
 * optional font family & scale, synchronized system bar icon appearance, and [LocalWindowWidthClass].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveTheme(
    colorMode: ExpressiveColorMode = ExpressiveColorMode.SYSTEM,
    palette: ExpressivePalette = ExpressivePalettes.Cobalt,
    dynamicColor: Boolean = true,
    fontFamily: FontFamily? = null,
    fontScale: Float = 1f,
    motionScheme: MotionScheme = MotionScheme.expressive(),
    shapes: Shapes = ExpressiveShapes.DefaultMaterialShapes,
    syncSystemBars: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val colorScheme: ColorScheme = remember(colorMode, palette, useDynamic, systemDark) {
        if (!useDynamic) {
            palette.resolve(colorMode, systemDark)
        } else {
            val resolvedLight = colorMode == ExpressiveColorMode.LIGHT ||
                (colorMode == ExpressiveColorMode.SYSTEM && !systemDark)
            val base = if (resolvedLight) {
                dynamicLightColorScheme(context)
            } else {
                dynamicDarkColorScheme(context)
            }
            when (colorMode) {
                ExpressiveColorMode.DUSK -> base.toDuskScheme()
                ExpressiveColorMode.OLED -> base.toOledScheme()
                else -> base
            }
        }
    }

    val clampedFontScale = fontScale.takeIf { it.isFinite() }?.coerceIn(0.8f, 1.4f) ?: 1f
    val typography = remember(fontFamily, clampedFontScale) {
        expressiveTypography(fontFamily, clampedFontScale)
    }
    val widthClass = rememberWindowWidthClass()

    if (syncSystemBars) {
        val view = LocalView.current
        val isLight = colorScheme.isLight
        if (!view.isInEditMode) {
            SideEffect {
                view.context.findActivity()?.window?.let { window ->
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = isLight
                        isAppearanceLightNavigationBars = isLight
                    }
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalExpressiveFontScale provides clampedFontScale,
        LocalWindowWidthClass provides widthClass,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = motionScheme,
            shapes = shapes,
            typography = typography,
            content = content,
        )
    }
}
