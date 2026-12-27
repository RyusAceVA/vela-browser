/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.components

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.expressivekit.motion.LocalExpressiveMotionConfig
import io.github.expressivekit.motion.LocalSharedTransitionScope
import io.github.expressivekit.motion.MorphingShapeContainer
import io.github.expressivekit.tokens.ExpressiveShapes
import io.github.expressivekit.tokens.ExpressiveSpacing
import kotlinx.coroutines.launch

/**
 * Triggers a smooth animated sheet hide before invoking `onDismissRequest`.
 */
val LocalSheetDismiss = staticCompositionLocalOf<() -> Unit> { {} }

/**
 * Standardized Material 3 Expressive modal bottom sheet that skips partial expansion,
 * caps width cleanly on tablets (`640dp`), and provides [LocalSheetDismiss].
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun ExpressiveBottomSheet(
    onDismissRequest: () -> Unit,
    dismissible: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val canHide by rememberUpdatedState(dismissible)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden || canHide },
    )
    val scope = rememberCoroutineScope()
    val latestDismiss by rememberUpdatedState(onDismissRequest)
    val animatedClose: () -> Unit = remember {
        {
            scope.launch { sheetState.hide() }.invokeOnCompletion { latestDismiss() }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        sheetMaxWidth = 640.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        CompositionLocalProvider(
            LocalSheetDismiss provides animatedClose,
            LocalSharedTransitionScope provides null,
        ) {
            content()
        }
    }
}

/**
 * Expressive snackbar card with a MaterialShapes polygon icon badge, optional action, and close button.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveSnackbarCard(
    data: SnackbarData,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.Info,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveShapes.HeroCard,
        color = cs.primaryContainer,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MorphingShapeContainer(
                shapes = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Sunny),
                activeIndex = 0,
                size = 40.dp,
                containerColor = cs.primary,
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = cs.onPrimary)
            }
            Text(
                text = data.visuals.message,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onPrimaryContainer,
                maxLines = 4,
            )
            data.visuals.actionLabel?.let { actionLabel ->
                FilledTonalButton(
                    onClick = { data.performAction() },
                    contentPadding = ButtonDefaults.ContentPadding,
                ) {
                    Text(actionLabel, maxLines = 1)
                }
            }
            IconButton(onClick = { data.dismiss() }) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = cs.onPrimaryContainer)
            }
        }
    }
}

/**
 * Calm-aware pulsing skeleton loader that preserves target layout geometry without layout shifts.
 */
@Composable
fun ExpressiveSkeleton(
    modifier: Modifier = Modifier,
    shape: Shape = ExpressiveShapes.Card,
) {
    val calm = LocalExpressiveMotionConfig.current.isCalm
    val alphaValue = if (calm) {
        0.65f
    } else {
        rememberInfiniteTransition(label = "expressive-skeleton")
            .animateFloat(
                initialValue = 0.45f,
                targetValue = 0.90f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 900),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "skeleton-alpha",
            ).value
    }
    Box(
        modifier = modifier
            .clip(shape)
            .graphicsLayer { alpha = alphaValue }
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    )
}

/**
 * Expressive empty, error, or success state block with a [MaterialShapes.Cookie9Sided] polygon backing.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveStateView(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    isError: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val containerColor = if (isError) cs.errorContainer else cs.surfaceContainerHigh
    val iconColor = if (isError) cs.onErrorContainer else cs.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = ExpressiveSpacing.Huge, horizontal = ExpressiveSpacing.Section),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .background(containerColor, MaterialShapes.Cookie9Sided.toShape()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(40.dp), tint = iconColor)
        }
        Spacer(Modifier.height(ExpressiveSpacing.Default))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            textAlign = TextAlign.Center,
        )
        if (description != null) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(ExpressiveSpacing.Large))
            ExpressiveCtaButton(
                text = actionLabel,
                onClick = onAction,
                tonal = !isError,
            )
        }
    }
}
