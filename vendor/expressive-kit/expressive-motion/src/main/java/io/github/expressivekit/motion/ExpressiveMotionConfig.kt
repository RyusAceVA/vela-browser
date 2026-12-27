/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.motion

import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlin.math.roundToInt

/**
 * High-level motion behavior profiles supported by the kit.
 */
enum class ExpressiveMotionProfile {
    /** Full Material 3 Expressive spring physics with expressive spatial overshoot. */
    EXPRESSIVE,

    /** Subdued Material 3 Standard motion for dense utilitarian workflows. */
    STANDARD,

    /** Reduced motion: snaps transitions and disables decorative/infinite animations. */
    REDUCED,

    /** Lightweight mode for constrained devices: keeps essential feedback, skips heavy entrances & infinite loops. */
    LITE,
}

/**
 * Immutable motion configuration propagated via [LocalExpressiveMotionConfig].
 */
@Immutable
data class ExpressiveMotionConfig(
    val profile: ExpressiveMotionProfile = ExpressiveMotionProfile.EXPRESSIVE,
    val systemReducedMotion: Boolean = false,
    /**
     * Time scale multiplier for inspection/playground use (1f = normal, 0.25f = 4x slower).
     * Clamped to [0.1f, 1.0f].
     */
    val timeScale: Float = 1f,
) {
    /** True when decorative, staggered, and infinite animations should be bypassed. */
    val isCalm: Boolean
        get() = systemReducedMotion ||
            profile == ExpressiveMotionProfile.REDUCED ||
            profile == ExpressiveMotionProfile.LITE

    /** True when all animations should snap instantaneously. */
    val isInstant: Boolean
        get() = systemReducedMotion || profile == ExpressiveMotionProfile.REDUCED

    /** Resolves the corresponding Material 3 [MotionScheme]. */
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    fun toMotionScheme(): MotionScheme {
        if (isInstant) return InstantMotionScheme
        val base = when (profile) {
            ExpressiveMotionProfile.EXPRESSIVE -> MotionScheme.expressive()
            ExpressiveMotionProfile.STANDARD, ExpressiveMotionProfile.LITE -> MotionScheme.standard()
            ExpressiveMotionProfile.REDUCED -> InstantMotionScheme
        }
        val clampedScale = timeScale.coerceIn(0.1f, 1f)
        return if (clampedScale < 0.99f) TimeScaledMotionScheme(base, clampedScale) else base
    }
}

/**
 * [MotionScheme] where every spatial and effects specification snaps immediately (0ms).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object InstantMotionScheme : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = snap()
}

/**
 * Wraps a [MotionScheme] and slows down spring/tween physics by [timeScale] (e.g. 0.25f = 4x slower)
 * for Motion Playground inspection and QA verification.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class TimeScaledMotionScheme(
    private val delegate: MotionScheme,
    private val timeScale: Float,
) : MotionScheme {
    private val clamped = timeScale.coerceIn(0.1f, 1f)

    private fun <T> scale(spec: FiniteAnimationSpec<T>): FiniteAnimationSpec<T> = when (spec) {
        is SpringSpec<T> -> spring(
            dampingRatio = spec.dampingRatio,
            stiffness = spec.stiffness * clamped * clamped,
            visibilityThreshold = spec.visibilityThreshold,
        )
        is TweenSpec<T> -> tween(
            durationMillis = (spec.durationMillis / clamped).roundToInt(),
            delayMillis = (spec.delay / clamped).roundToInt(),
            easing = spec.easing,
        )
        else -> spec
    }

    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = scale(delegate.defaultSpatialSpec())
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = scale(delegate.fastSpatialSpec())
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = scale(delegate.slowSpatialSpec())
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = scale(delegate.defaultEffectsSpec())
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = scale(delegate.fastEffectsSpec())
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = scale(delegate.slowEffectsSpec())
}

val LocalExpressiveMotionConfig = compositionLocalOf { ExpressiveMotionConfig() }

/**
 * Reads the system `ANIMATOR_DURATION_SCALE` accessibility preference.
 * Returns true if system animations are disabled (`0f`).
 */
@Composable
fun rememberSystemReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}
