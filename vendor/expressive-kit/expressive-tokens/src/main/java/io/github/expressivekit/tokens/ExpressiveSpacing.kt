/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Semantic spacing scale aligned with Material 3 Expressive 4dp baseline grid.
 */
@Immutable
object ExpressiveSpacing {
    val None: Dp = 0.dp
    val Micro: Dp = 2.dp
    val ExtraSmall: Dp = 4.dp
    val Small: Dp = 8.dp
    val Medium: Dp = 12.dp
    val Default: Dp = 16.dp
    val Large: Dp = 20.dp
    val ExtraLarge: Dp = 24.dp
    val Section: Dp = 32.dp
    val Huge: Dp = 48.dp

    /** Gap between consecutive items in a segmented list or button group. */
    val SegmentedGap: Dp = 2.dp

    /** Minimum accessible touch target dimension per WCAG / Material 3 guidelines. */
    val MinTouchTarget: Dp = 48.dp
}

/**
 * Semantic elevation levels (tonal-first in Material 3 Expressive).
 */
@Immutable
object ExpressiveElevation {
    val Level0: Dp = 0.dp
    val Level1: Dp = 1.dp
    val Level2: Dp = 3.dp
    val Level3: Dp = 6.dp
    val Level4: Dp = 8.dp
    val Level5: Dp = 12.dp
}
