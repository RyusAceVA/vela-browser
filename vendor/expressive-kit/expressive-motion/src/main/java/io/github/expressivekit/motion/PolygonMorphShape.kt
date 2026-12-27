/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.motion

import android.graphics.Matrix
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath

/**
 * Compose [Shape] backed by an [androidx.graphics.shapes.Morph] at a given interpolation [progress] (`0f..1f`).
 * Reuses its internal transform [Matrix] to avoid unnecessary per-frame object allocations.
 */
class PolygonMorphShape(
    private val morph: Morph,
    private val progress: Float,
) : Shape {
    private val scaleMatrix = Matrix()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = morph.toPath(progress.coerceIn(0f, 1f))
        scaleMatrix.reset()
        scaleMatrix.setScale(size.width, size.height)
        path.transform(scaleMatrix)
        return Outline.Generic(path.asComposePath())
    }
}

/**
 * Expressive container that organically morphs between a list of [RoundedPolygon]s using
 * Material 3 Expressive's `slowSpatialSpec` and an optional quarter-turn rotation.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MorphingShapeContainer(
    shapes: List<RoundedPolygon>,
    activeIndex: Int,
    size: Dp,
    containerColor: Color,
    modifier: Modifier = Modifier,
    surfaceModifier: Modifier = Modifier,
    rotateOnMorph: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {},
) {
    require(shapes.isNotEmpty()) { "MorphingShapeContainer requires at least one RoundedPolygon." }
    val motion = LocalExpressiveMotionConfig.current
    val normalizedTarget = ((activeIndex % shapes.size) + shapes.size) % shapes.size

    var fromIndex by remember { mutableIntStateOf(normalizedTarget) }
    var toIndex by remember { mutableIntStateOf(normalizedTarget) }
    val progress = remember { Animatable(1f) }
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()

    LaunchedEffect(normalizedTarget, motion.isInstant) {
        if (normalizedTarget != toIndex) {
            fromIndex = toIndex
            toIndex = normalizedTarget
            if (motion.isInstant) {
                progress.snapTo(1f)
            } else {
                progress.snapTo(0f)
                progress.animateTo(1f, spec)
            }
        }
    }

    val morph = remember(shapes, fromIndex, toIndex) {
        Morph(shapes[fromIndex % shapes.size], shapes[toIndex % shapes.size])
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        val currentShape = PolygonMorphShape(morph, progress.value)
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    if (rotateOnMorph && !motion.isCalm) {
                        rotationZ = (toIndex + progress.value - 1f) * 90f
                    }
                    shape = currentShape
                    clip = surfaceModifier !== Modifier
                }
                .background(containerColor, currentShape)
                .then(surfaceModifier),
        )
        content()
    }
}
