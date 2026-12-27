/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.expressivekit.haptics.HapticFeedbackKind
import io.github.expressivekit.haptics.LocalExpressiveHaptics
import io.github.expressivekit.tokens.ExpressiveShapes
import kotlinx.coroutines.delay

/**
 * Expressive interactive modifier combining:
 * - Interruptible squash-on-press spring applied in [graphicsLayer] (zero layout pass).
 * - Optional focus lift and primary focus ring for keyboard / D-pad navigation.
 * - Material 3 ripple clipped cleanly to [shape].
 * - Synchronized semantic haptic feedback via [LocalExpressiveHaptics].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
fun Modifier.expressiveClickable(
    shape: Shape = ExpressiveShapes.Card,
    pressedScale: Float = 0.94f,
    focusedScale: Float = 1.03f,
    haptic: HapticFeedbackKind? = HapticFeedbackKind.SELECTION,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    onClickLabel: String? = null,
    interactionSource: MutableInteractionSource? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val src = interactionSource ?: remember { MutableInteractionSource() }
    val motion = LocalExpressiveMotionConfig.current
    val haptics = LocalExpressiveHaptics.current

    val scaleMod = if (motion.isCalm || !enabled) {
        Modifier
    } else {
        val pressed by src.collectIsPressedAsState()
        val focused by src.collectIsFocusedAsState()
        val targetScale = when {
            pressed -> pressedScale
            focused -> focusedScale
            else -> 1f
        }
        val scale by animateFloatAsState(
            targetValue = targetScale,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "expressive-press-scale",
        )
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    }

    this
        .then(scaleMod)
        .expressiveFocusRing(src, shape)
        .clip(shape)
        .combinedClickable(
            interactionSource = src,
            indication = ripple(),
            enabled = enabled,
            onClickLabel = onClickLabel,
            onLongClickLabel = onLongClickLabel,
            onLongClick = onLongClick?.let { longAction ->
                {
                    haptics.perform(HapticFeedbackKind.MEDIUM)
                    longAction()
                }
            },
            onClick = {
                haptic?.let(haptics::perform)
                onClick()
            },
        )
}

/**
 * Draws an animated Material 3 primary focus ring around a composable when focused via keyboard or D-pad.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.expressiveFocusRing(
    interactionSource: InteractionSource,
    shape: Shape,
    strokeWidth: Dp = 3.dp,
): Modifier = composed {
    val focused by interactionSource.collectIsFocusedAsState()
    if (!focused) return@composed this
    val animatedWidth by animateDpAsState(
        targetValue = strokeWidth,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "expressive-focus-ring",
    )
    this.border(animatedWidth, MaterialTheme.colorScheme.primary, shape)
}

/**
 * Staggered rise-and-fade entrance for the first screenful of items in a list or grid.
 *
 * - Runs at most once per item (state survives Lazy recycling via [rememberSaveable]).
 * - Items beyond [maxAnimatedIndex] appear immediately so rapid flinging never feels sluggish.
 * - Automatically bypassed in Reduced Motion or Lite performance profiles.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.staggeredReveal(
    index: Int = 0,
    maxAnimatedIndex: Int = 8,
    staggerDelayMs: Long = 45L,
    travelDistance: Dp = 28.dp,
): Modifier = composed {
    val motion = LocalExpressiveMotionConfig.current
    if (index > maxAnimatedIndex || motion.isCalm) return@composed this
    var completed by rememberSaveable { mutableStateOf(false) }
    if (completed) return@composed this

    val progress = remember { Animatable(0f) }
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    val effectiveDelay = (index.coerceIn(0, maxAnimatedIndex) * staggerDelayMs / motion.timeScale.coerceIn(0.1f, 1f)).toLong()

    LaunchedEffect(Unit) {
        if (effectiveDelay > 0L) delay(effectiveDelay)
        progress.animateTo(1f, spec)
        completed = true
    }

    this.graphicsLayer {
        val v = progress.value
        alpha = v.coerceIn(0f, 1f)
        translationY = (1f - v) * travelDistance.toPx()
    }
}
