/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.theme

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.hypot

/**
 * Controller for triggering an on-demand circular reveal when switching themes or palettes.
 * Captures the current screen only when invoked, avoiding any idle GPU offscreen layer cost.
 */
@Stable
class ThemeRevealController internal constructor(
    private val view: View,
    private val scope: CoroutineScope,
    private val animationSpec: AnimationSpec<Float>,
    private val reducedMotion: Boolean,
) {
    internal var snapshot by mutableStateOf<ImageBitmap?>(null)
    internal var origin by mutableStateOf(Offset.Zero)
    internal val progress = Animatable(0f)

    /**
     * Executes [onThemeChange] inside a circular reveal expanding from [centerInRoot].
     */
    fun trigger(centerInRoot: Offset, onThemeChange: () -> Unit) {
        if (reducedMotion || snapshot != null || view.width <= 0 || view.height <= 0) {
            onThemeChange()
            return
        }
        scope.launch {
            snapshot = runCatching {
                withTimeoutOrNull(140L) { captureWindowBitmap(view) }
            }.getOrNull()
            origin = centerInRoot
            onThemeChange()
            progress.snapTo(0f)
            if (snapshot != null) {
                progress.animateTo(1f, animationSpec)
            }
            snapshot = null
        }
    }
}

val LocalThemeReveal = staticCompositionLocalOf<ThemeRevealController?> { null }

/** Records the center of a composable in root coordinates for use as a [ThemeRevealController] origin. */
fun Modifier.trackRevealOrigin(target: MutableState<Offset>): Modifier =
    onGloballyPositioned { coords -> target.value = coords.boundsInRoot().center }

/**
 * Wraps the root UI so theme switches can expand smoothly in a circular reveal from the tapped control.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThemeRevealHost(
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val spec = MaterialTheme.motionScheme.slowEffectsSpec<Float>()
    val controller = remember(view, reducedMotion, spec) {
        ThemeRevealController(view, scope, spec, reducedMotion)
    }

    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalThemeReveal provides controller, content = content)
        controller.snapshot?.let { captured ->
            Canvas(Modifier.fillMaxSize()) {
                val maxRadius = hypot(size.width, size.height) * 1.05f
                val radius = controller.progress.value * maxRadius
                val cutout = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(controller.origin, radius))
                }
                clipPath(cutout, clipOp = ClipOp.Difference) {
                    drawImage(captured)
                }
            }
        }
    }
}

private suspend fun captureWindowBitmap(view: View): ImageBitmap? {
    val width = view.width
    val height = view.height
    if (width <= 0 || height <= 0) return null
    val bitmap = runCatching {
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    }.getOrNull() ?: return null

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val window = view.context.findActivity()?.window
        if (window != null) {
            val location = IntArray(2).also(view::getLocationInWindow)
            val rect = Rect(location[0], location[1], location[0] + width, location[1] + height)
            val success = suspendCancellableCoroutine<Boolean> { cont ->
                val handler = Handler(Looper.getMainLooper())
                runCatching {
                    PixelCopy.request(
                        window,
                        rect,
                        bitmap,
                        { result ->
                            if (cont.isActive) {
                                cont.resumeWith(Result.success(result == PixelCopy.SUCCESS))
                            }
                        },
                        handler,
                    )
                }.onFailure {
                    if (cont.isActive) cont.resumeWith(Result.success(false))
                }
            }
            if (success) return bitmap.asImageBitmap()
            bitmap.recycle()
            return null
        }
    }
    return runCatching {
        view.draw(android.graphics.Canvas(bitmap))
        bitmap.asImageBitmap()
    }.getOrElse {
        bitmap.recycle()
        null
    }
}
