/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.motion

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.IntOffset

/**
 * Shared transition scope propagated from the root [androidx.compose.animation.SharedTransitionLayout]
 * for seamless card-to-detail shared-element hand-offs.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/**
 * Standard Material 3 Expressive screen-level transitions powered by [MaterialTheme.motionScheme].
 */
object ExpressiveTransitions {

    /**
     * Fade-through transition using `effectsSpec` (no spring wobble on full-screen containers).
     */
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    fun fadeThrough(): ContentTransform {
        val enterFx = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        val exitFx = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        return (fadeIn(enterFx) + scaleIn(enterFx, initialScale = 0.98f)) togetherWith fadeOut(exitFx)
    }

    /**
     * Horizontal shared-axis transition for directional navigation (e.g., tabs or stepped flows).
     */
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    fun sharedAxisHorizontal(forward: Boolean): ContentTransform {
        val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
        val enterFx = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        val exitFx = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        val sign = if (forward) 1 else -1
        return (slideInHorizontally(spatial) { sign * it / 4 } + fadeIn(enterFx)) togetherWith
            (slideOutHorizontally(spatial) { -sign * it / 4 } + fadeOut(exitFx))
    }
}
