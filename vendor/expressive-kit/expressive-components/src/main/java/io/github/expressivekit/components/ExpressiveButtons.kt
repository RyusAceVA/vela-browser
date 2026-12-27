/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.expressivekit.haptics.HapticFeedbackKind
import io.github.expressivekit.haptics.LocalExpressiveHaptics
import io.github.expressivekit.theme.TonalPaletteGenerator
import io.github.expressivekit.theme.isLight
import io.github.expressivekit.tokens.ExpressiveSpacing
import io.github.expressivekit.tokens.LocalWindowWidthClass

/**
 * Primary or tonal Material 3 Expressive CTA button (Medium 56dp height by default) with
 * official press-morph shapes, integrated [LoadingIndicator], and synchronized haptics.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveCtaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tonal: Boolean = false,
    loading: Boolean = false,
    containerHeight: Dp = ButtonDefaults.MediumContainerHeight,
) {
    val haptics = LocalExpressiveHaptics.current
    val buttonContent: @Composable RowScope.() -> Unit = {
        if (loading) {
            LoadingIndicator(
                modifier = Modifier.size(ButtonDefaults.iconSizeFor(containerHeight) + 6.dp),
                color = LocalContentColor.current,
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.iconSizeFor(containerHeight)),
            )
        }
        if (loading || icon != null) {
            Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(containerHeight)))
        }
        Text(
            text = text,
            style = ButtonDefaults.textStyleFor(containerHeight),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    val sizedModifier = modifier.heightIn(min = containerHeight)
    val clickHandler = {
        haptics.perform(HapticFeedbackKind.MEDIUM)
        onClick()
    }

    if (tonal) {
        FilledTonalButton(
            onClick = clickHandler,
            modifier = sizedModifier,
            enabled = enabled && !loading,
            shapes = ButtonDefaults.shapesFor(containerHeight),
            contentPadding = ButtonDefaults.contentPaddingFor(containerHeight),
            content = buttonContent,
        )
    } else {
        Button(
            onClick = clickHandler,
            modifier = sizedModifier,
            enabled = enabled && !loading,
            shapes = ButtonDefaults.shapesFor(containerHeight),
            contentPadding = ButtonDefaults.contentPaddingFor(containerHeight),
            content = buttonContent,
        )
    }
}

/**
 * Adaptive Material 3 Expressive filter / mode toggle button.
 * Automatically scales up on Medium/Expanded windows for comfortable visual balance.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveToggleChoice(
    checked: Boolean,
    label: String,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val haptics = LocalExpressiveHaptics.current
    val wide = LocalWindowWidthClass.current.isWide
    val iconSlot: (@Composable () -> Unit)? = icon?.let {
        {
            Icon(
                imageVector = it,
                contentDescription = null,
                modifier = Modifier.size(if (wide) 22.dp else ToggleButtonDefaults.IconSize),
            )
        }
    }
    val onChange: (Boolean) -> Unit = { next ->
        haptics.perform(HapticFeedbackKind.SELECTION)
        onCheckedChange(next)
    }

    if (!wide) {
        ToggleButton(
            checked = checked,
            onCheckedChange = onChange,
            modifier = modifier,
            shapes = ToggleButtonDefaults.shapesFor(ToggleButtonDefaults.size),
        ) {
            if (iconSlot != null) {
                iconSlot()
                Spacer(Modifier.width(ToggleButtonDefaults.IconSpacing))
            }
            Text(text = label, maxLines = 1)
        }
    } else {
        ToggleButton(
            checked = checked,
            onCheckedChange = onChange,
            modifier = modifier.heightIn(min = 48.dp),
            shapes = ToggleButtonDefaults.shapesFor(48.dp),
            contentPadding = PaddingValues(horizontal = 20.dp),
        ) {
            if (iconSlot != null) {
                iconSlot()
                Spacer(Modifier.width(ToggleButtonDefaults.IconSpacing))
            }
            Text(text = label, maxLines = 1, style = MaterialTheme.typography.titleSmall)
        }
    }
}

/**
 * Expressive section header using emphasized typography with optional subtitle and trailing action.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onSeeAll: (() -> Unit)? = null,
    seeAllContentDescription: String = "See all $title",
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val haptics = LocalExpressiveHaptics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = ExpressiveSpacing.Large,
                end = ExpressiveSpacing.Medium,
                top = ExpressiveSpacing.Small,
                bottom = ExpressiveSpacing.Small,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLargeEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailingContent?.invoke()
        if (onSeeAll != null) {
            FilledTonalIconButton(
                onClick = {
                    haptics.perform(HapticFeedbackKind.LIGHT)
                    onSeeAll()
                },
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = seeAllContentDescription)
            }
        }
    }
}

/**
 * 40dp tonal icon badge derived automatically from any [accentColor] so arbitrary feature hues
 * maintain proper Material 3 contrast in both light and dark modes.
 */
@Composable
fun TonalIconBadge(
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    size: Dp = 40.dp,
    shape: Shape = CircleShape,
) {
    val (bg, fg) = TonalPaletteGenerator.tonalPair(accentColor, isLight = MaterialTheme.colorScheme.isLight)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(size * 0.55f),
            tint = fg,
        )
    }
}
