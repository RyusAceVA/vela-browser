/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.tokens

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Material 3 Expressive corner radius scale and shape helpers.
 */
@Immutable
object ExpressiveShapes {
    val None: Dp = 0.dp
    val ExtraSmall: Dp = 4.dp
    val Small: Dp = 8.dp
    val Medium: Dp = 12.dp
    val Large: Dp = 16.dp
    val LargeIncreased: Dp = 20.dp
    val ExtraLarge: Dp = 28.dp
    val ExtraLargeIncreased: Dp = 32.dp
    val ExtraExtraLarge: Dp = 48.dp

    val Pill: Shape = CircleShape
    val Card: RoundedCornerShape = RoundedCornerShape(LargeIncreased)
    val HeroCard: RoundedCornerShape = RoundedCornerShape(ExtraLarge)
    val Sheet: RoundedCornerShape = RoundedCornerShape(topStart = ExtraLarge, topEnd = ExtraLarge)
    val Dialog: RoundedCornerShape = RoundedCornerShape(ExtraLarge)
    val Dock: RoundedCornerShape = RoundedCornerShape(ExtraLarge)

    /** Default Material 3 Expressive [Shapes] table. */
    val DefaultMaterialShapes: Shapes = Shapes(
        extraSmall = RoundedCornerShape(ExtraSmall),
        small = RoundedCornerShape(Small),
        medium = RoundedCornerShape(Medium),
        large = RoundedCornerShape(Large),
        extraLarge = RoundedCornerShape(ExtraLarge),
    )

    /**
     * Computes the corner shape for an item at [index] in a vertical segmented group of [count] items.
     * Outer ends receive [outerRadius], while adjacent inner edges receive [innerRadius].
     */
    fun segmentedVertical(
        index: Int,
        count: Int,
        outerRadius: Dp = LargeIncreased,
        innerRadius: Dp = ExtraSmall,
    ): RoundedCornerShape {
        val top = if (index <= 0) outerRadius else innerRadius
        val bottom = if (index >= count - 1) outerRadius else innerRadius
        return RoundedCornerShape(
            topStart = top,
            topEnd = top,
            bottomEnd = bottom,
            bottomStart = bottom,
        )
    }

    /**
     * Computes the corner shape for an item at [index] in a horizontal segmented group of [count] items.
     */
    fun segmentedHorizontal(
        index: Int,
        count: Int,
        outerRadius: Dp = LargeIncreased,
        innerRadius: Dp = ExtraSmall,
    ): RoundedCornerShape {
        val start = if (index <= 0) outerRadius else innerRadius
        val end = if (index >= count - 1) outerRadius else innerRadius
        return RoundedCornerShape(
            topStart = start,
            bottomStart = start,
            topEnd = end,
            bottomEnd = end,
        )
    }
}
