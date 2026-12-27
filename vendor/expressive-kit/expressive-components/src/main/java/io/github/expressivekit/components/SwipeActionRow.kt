/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.expressivekit.haptics.HapticFeedbackKind
import io.github.expressivekit.haptics.LocalExpressiveHaptics
import io.github.expressivekit.tokens.ExpressiveShapes
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/**
 * Configuration for a swipe-to-action gesture on [SwipeActionRow].
 *
 * @property removes When true, triggering the action slides the row away and collapses it vertically
 *   before invoking [onTrigger]. When false, the action triggers immediately and the row springs back.
 */
@Immutable
data class SwipeActionSpec(
    val icon: ImageVector,
    val label: String,
    val containerColor: Color,
    val contentColor: Color,
    val removes: Boolean = false,
    val onTrigger: () -> Unit,
)

/**
 * Expressive 1:1 swipeable row with:
 * - Zero-recomposition horizontal translation in `graphicsLayer`.
 * - Elastic rubber-band resistance past the trigger threshold for non-destructive actions.
 * - Armed haptic tick and color fill transition once the swipe threshold is crossed.
 * - Accessible [CustomAccessibilityAction] exposure for TalkBack / switch-access users.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SwipeActionRow(
    modifier: Modifier = Modifier,
    shape: Shape = ExpressiveShapes.Card,
    startAction: SwipeActionSpec? = null,
    endAction: SwipeActionSpec? = null,
    triggerThreshold: Dp = 88.dp,
    content: @Composable () -> Unit,
) {
    val haptics = LocalExpressiveHaptics.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    val thresholdPx = with(LocalDensity.current) { triggerThreshold.toPx() }

    var offsetX by remember { mutableFloatStateOf(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    var rowWidth by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    val visibleState = remember { MutableTransitionState(true) }
    var pendingRemoval by remember { mutableStateOf<SwipeActionSpec?>(null) }

    val spatialSpring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()

    val direction by remember { derivedStateOf { sign(offsetX) } }
    val isArmed by remember { derivedStateOf { abs(offsetX) >= thresholdPx } }

    fun animateOffsetTo(target: Float, spec: AnimationSpec<Float>, onEnd: () -> Unit = {}) {
        settleJob?.cancel()
        settleJob = scope.launch {
            animate(initialValue = offsetX, targetValue = target, animationSpec = spec) { v, _ ->
                offsetX = v
            }
            onEnd()
        }
    }

    LaunchedEffect(isArmed) {
        if (isArmed) haptics.perform(HapticFeedbackKind.SELECTION)
    }

    LaunchedEffect(visibleState.isIdle, visibleState.currentState) {
        if (visibleState.isIdle && !visibleState.currentState) {
            pendingRemoval?.onTrigger?.invoke()
            pendingRemoval = null
        }
    }

    val dragState = rememberDraggableState { delta ->
        val action = if (offsetX + delta >= 0f) startAction else endAction
        val resistance = if (action?.removes == false && abs(offsetX) > thresholdPx) 0.35f else 1f
        val minBound = if (endAction != null) -rowWidth else 0f
        val maxBound = if (startAction != null) rowWidth else 0f
        offsetX = (offsetX + delta * resistance).coerceIn(minBound, maxBound)
    }

    val a11yActions = remember(startAction, endAction) {
        buildList {
            startAction?.let { act ->
                add(CustomAccessibilityAction(act.label) { act.onTrigger(); true })
            }
            endAction?.let { act ->
                add(CustomAccessibilityAction(act.label) { act.onTrigger(); true })
            }
        }
    }

    AnimatedVisibility(
        visibleState = visibleState,
        modifier = modifier.semantics {
            if (a11yActions.isNotEmpty()) customActions = a11yActions
        },
        exit = shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
            fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
    ) {
        val activeAction = when {
            direction > 0f -> startAction
            direction < 0f -> endAction
            else -> null
        }
        val bgColor by animateColorAsState(
            targetValue = if (isArmed && activeAction != null) activeAction.containerColor else cs.surfaceContainerHighest,
            animationSpec = effectsSpec,
            label = "swipe-bg",
        )
        val iconColor by animateColorAsState(
            targetValue = if (isArmed && activeAction != null) activeAction.contentColor else cs.onSurfaceVariant,
            animationSpec = effectsSpec,
            label = "swipe-fg",
        )

        Box(
            Modifier
                .clip(shape)
                .onSizeChanged { rowWidth = it.width.toFloat().coerceAtLeast(1f) }
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStarted = { settleJob?.cancel() },
                    onDragStopped = { velocity ->
                        val chosen = if (offsetX > 0f) startAction else if (offsetX < 0f) endAction else null
                        val flung = abs(velocity) > 1600f && sign(velocity) == sign(offsetX) && abs(offsetX) > thresholdPx * 0.4f
                        when {
                            chosen == null || !(abs(offsetX) >= thresholdPx || flung) -> {
                                animateOffsetTo(0f, spatialSpring)
                            }
                            chosen.removes -> {
                                haptics.perform(HapticFeedbackKind.MEDIUM)
                                animateOffsetTo(
                                    target = sign(offsetX) * rowWidth,
                                    spec = tween(160, easing = FastOutLinearInEasing),
                                ) {
                                    pendingRemoval = chosen
                                    visibleState.targetState = false
                                }
                            }
                            else -> {
                                haptics.perform(HapticFeedbackKind.SUCCESS)
                                chosen.onTrigger()
                                animateOffsetTo(0f, spatialSpring)
                            }
                        }
                    },
                ),
        ) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .background(bgColor)
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (direction < 0f) Arrangement.End else Arrangement.Start,
            ) {
                if (activeAction != null) {
                    Icon(
                        imageVector = activeAction.icon,
                        contentDescription = activeAction.label,
                        tint = iconColor,
                        modifier = Modifier.graphicsLayer {
                            val k = (abs(offsetX) / thresholdPx).coerceIn(0f, 1f)
                            val s = 0.45f + 0.55f * k
                            scaleX = s
                            scaleY = s
                            alpha = k
                            rotationZ = (1f - k) * -40f * direction
                        },
                    )
                }
            }
            Box(Modifier.graphicsLayer { translationX = offsetX }) {
                content()
            }
        }
    }
}
