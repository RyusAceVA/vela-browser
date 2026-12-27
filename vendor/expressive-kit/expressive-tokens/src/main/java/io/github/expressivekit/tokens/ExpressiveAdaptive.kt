/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.tokens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Material 3 adaptive window width classes derived from the actual container window width
 * (handling split-screen, freeform windows, tablets, and foldables accurately).
 */
enum class WindowWidthClass {
    /** Phones in portrait (< 600dp). */
    COMPACT,

    /** Tablets in portrait, unfolded foldables, large phones in landscape (600dp..839dp). */
    MEDIUM,

    /** Tablets in landscape, desktops, large displays (>= 840dp). */
    EXPANDED;

    val isWide: Boolean get() = this != COMPACT
}

/** Resolves the [WindowWidthClass] for a given window [width]. */
fun windowWidthClassFor(width: Dp): WindowWidthClass = when {
    width < 600.dp -> WindowWidthClass.COMPACT
    width < 840.dp -> WindowWidthClass.MEDIUM
    else -> WindowWidthClass.EXPANDED
}

/** Provides the current [WindowWidthClass] down the composition tree. */
val LocalWindowWidthClass = compositionLocalOf { WindowWidthClass.COMPACT }

/** Computes the live [WindowWidthClass] from [LocalWindowInfo]. */
@Composable
fun rememberWindowWidthClass(): WindowWidthClass {
    val widthDp = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    return windowWidthClassFor(widthDp)
}

/**
 * Centers content horizontally and caps its width to [maxWidth] (default 840dp) on wide screens
 * so lists, forms, and cards never stretch into unreadable ribbons.
 */
fun Modifier.readableContentWidth(maxWidth: Dp = 840.dp): Modifier =
    this
        .fillMaxWidth()
        .wrapContentWidth()
        .widthIn(max = maxWidth)
        .fillMaxWidth()

/**
 * Allows a horizontally scrolling child inside a padded column to bleed edge-to-edge
 * by expanding its measured width by `2 * horizontalPadding`.
 */
fun Modifier.horizontalBleed(horizontalPadding: Dp): Modifier = layout { measurable, constraints ->
    val px = horizontalPadding.roundToPx()
    val expandedConstraints = if (constraints.hasBoundedWidth) {
        constraints.copy(
            minWidth = constraints.minWidth + 2 * px,
            maxWidth = constraints.maxWidth + 2 * px,
        )
    } else {
        constraints
    }
    val placeable = measurable.measure(expandedConstraints)
    val reportedWidth = if (constraints.hasBoundedWidth) placeable.width - 2 * px else placeable.width
    layout(reportedWidth, placeable.height) {
        placeable.place(if (constraints.hasBoundedWidth) -px else 0, 0)
    }
}
