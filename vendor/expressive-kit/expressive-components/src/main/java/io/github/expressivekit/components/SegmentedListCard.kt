/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import io.github.expressivekit.haptics.HapticFeedbackKind
import io.github.expressivekit.haptics.LocalExpressiveHaptics
import io.github.expressivekit.tokens.ExpressiveShapes
import io.github.expressivekit.tokens.ExpressiveSpacing

/**
 * Material 3 Expressive segmented list item container.
 *
 * Uses `20dp` outer corners on the first/last item and `4dp` inner corners separated by a `2dp` gap.
 * When [selected] is true, all corners smoothly morph to [outerRadius] using `fastSpatialSpec` and
 * the surface shifts to `secondaryContainer` using `fastEffectsSpec`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SegmentedListCard(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    outerRadius: Dp = ExpressiveShapes.LargeIncreased,
    innerRadius: Dp = ExpressiveShapes.ExtraSmall,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    selectedContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val haptics = LocalExpressiveHaptics.current
    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val colorSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()

    val topRadius by animateDpAsState(
        targetValue = if (index <= 0 || selected) outerRadius else innerRadius,
        animationSpec = spatialSpec,
        label = "seg-top-radius",
    )
    val bottomRadius by animateDpAsState(
        targetValue = if (index >= count - 1 || selected) outerRadius else innerRadius,
        animationSpec = spatialSpec,
        label = "seg-bottom-radius",
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) selectedContainerColor else containerColor,
        animationSpec = colorSpec,
        label = "seg-bg-color",
    )

    val shape = RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomEnd = bottomRadius,
        bottomStart = bottomRadius,
    )
    val itemModifier = modifier
        .fillMaxWidth()
        .padding(bottom = if (index < count - 1) ExpressiveSpacing.SegmentedGap else ExpressiveSpacing.None)

    if (onClick != null) {
        Surface(
            onClick = {
                haptics.perform(HapticFeedbackKind.SELECTION)
                onClick()
            },
            modifier = itemModifier,
            shape = shape,
            color = bgColor,
            content = content,
        )
    } else {
        Surface(
            modifier = itemModifier,
            shape = shape,
            color = bgColor,
            content = content,
        )
    }
}
