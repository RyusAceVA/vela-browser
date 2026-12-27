/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.expressivekit.haptics.HapticFeedbackKind
import io.github.expressivekit.haptics.LocalExpressiveHaptics
import io.github.expressivekit.motion.ExpressiveTransitions
import io.github.expressivekit.motion.LocalExpressiveMotionConfig
import io.github.expressivekit.motion.MorphingShapeContainer
import io.github.expressivekit.tokens.ExpressiveShapes
import io.github.expressivekit.tokens.LocalWindowWidthClass

/**
 * Generic navigation destination descriptor for [FloatingExpressiveDock] and [AdaptiveNavigationScaffold].
 */
@Immutable
data class ExpressiveNavDestination(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
    val badgeCount: Int = 0,
)

/**
 * Visual presentation styles for [FloatingExpressiveDock].
 */
enum class DockStyle {
    /** Floating pill where the selected tab smoothly expands horizontally to reveal its label. */
    PILL,

    /** Floating rounded bar showing persistent labels with an emphasized active pill indicator. */
    LABELS,

    /** Each destination owns an expressive [MaterialShapes] polygon that morphs from a circle when active. */
    SHAPES,

    /** Official Material 3 Expressive [HorizontalFloatingToolbar] with toggleable icon buttons. */
    TOOLBAR,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val DOCK_POLYGONS by lazy {
    listOf(
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Clover4Leaf,
        MaterialShapes.Sunny,
        MaterialShapes.Flower,
        MaterialShapes.Gem,
        MaterialShapes.Pentagon,
    )
}

/**
 * Floating Material 3 Expressive navigation dock with 4 built-in styles, icon pop micro-interaction,
 * and smooth hide-on-scroll translation applied in `graphicsLayer`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FloatingExpressiveDock(
    destinations: List<ExpressiveNavDestination>,
    selectedId: String,
    onSelect: (ExpressiveNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    style: DockStyle = DockStyle.PILL,
    visible: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalExpressiveHaptics.current
    val motion = LocalExpressiveMotionConfig.current
    val density = LocalDensity.current

    val hideProgress by animateFloatAsState(
        targetValue = if (visible) 0f else 1f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "dock-hide",
    )
    val navBarInsetPx = WindowInsets.navigationBars.getBottom(density)
    val slideMod = Modifier.graphicsLayer {
        translationY = hideProgress * (size.height + navBarInsetPx + 32.dp.toPx())
    }
    val containerMod = modifier
        .navigationBarsPadding()
        .padding(bottom = 12.dp)
        .then(slideMod)

    if (style == DockStyle.TOOLBAR) {
        HorizontalFloatingToolbar(
            expanded = true,
            modifier = containerMod,
            colors = FloatingToolbarDefaults.standardFloatingToolbarColors(),
        ) {
            destinations.forEach { dest ->
                val selected = dest.id == selectedId
                FilledIconToggleButton(
                    checked = selected,
                    onCheckedChange = {
                        haptics.perform(HapticFeedbackKind.SELECTION)
                        onSelect(dest)
                    },
                    modifier = Modifier.size(if (destinations.size >= 6) 48.dp else 52.dp),
                    shapes = IconButtonDefaults.toggleableShapes(),
                    colors = IconButtonDefaults.filledIconToggleButtonColors(
                        containerColor = Color.Transparent,
                    ),
                ) {
                    PopNavIcon(dest, selected)
                }
            }
        }
        return
    }

    val tight = destinations.size >= 6
    val dockShape = if (style == DockStyle.LABELS) ExpressiveShapes.Dock else ExpressiveShapes.Pill
    val isOled = cs.surface == Color.Black

    Surface(
        modifier = containerMod,
        shape = dockShape,
        color = if (isOled) Color.Black else cs.surfaceContainerHigh,
        shadowElevation = if (motion.isCalm) 2.dp else 8.dp,
        border = if (isOled) BorderStroke(1.dp, cs.outline.copy(alpha = 0.5f)) else null,
    ) {
        Row(
            modifier = Modifier.padding(if (tight) 4.dp else 6.dp),
            horizontalArrangement = Arrangement.spacedBy(if (style == DockStyle.PILL) 2.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEachIndexed { idx, dest ->
                val selected = dest.id == selectedId
                val colorSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
                val spatialSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()

                val itemBg by animateColorAsState(
                    targetValue = if (selected) cs.secondaryContainer else Color.Transparent,
                    animationSpec = colorSpec,
                    label = "dock-bg",
                )
                val itemFg by animateColorAsState(
                    targetValue = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant,
                    animationSpec = colorSpec,
                    label = "dock-fg",
                )
                val src = remember(dest.id) { MutableInteractionSource() }
                val tapMod = Modifier.selectable(
                    selected = selected,
                    interactionSource = src,
                    indication = null,
                    role = Role.Tab,
                    onClick = {
                        haptics.perform(HapticFeedbackKind.SELECTION)
                        onSelect(dest)
                    },
                )

                when (style) {
                    DockStyle.PILL -> {
                        Box(
                            modifier = Modifier
                                .height(if (tight) 48.dp else 52.dp)
                                .then(tapMod),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .clip(ExpressiveShapes.Pill)
                                    .background(itemBg)
                                    .indication(src, ripple()),
                            )
                            Row(
                                modifier = Modifier.padding(horizontal = if (tight) 10.dp else 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CompositionLocalProvider(LocalContentColor provides itemFg) {
                                    PopNavIcon(dest, selected)
                                }
                                AnimatedVisibility(
                                    visible = selected,
                                    enter = expandHorizontally(spatialSizeSpec) + fadeIn(),
                                    exit = shrinkHorizontally(spatialSizeSpec) + fadeOut(),
                                ) {
                                    Text(
                                        text = dest.label,
                                        modifier = Modifier.padding(start = if (tight) 4.dp else 8.dp),
                                        style = if (tight) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                                        color = itemFg,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    DockStyle.LABELS -> {
                        Column(
                            modifier = Modifier
                                .then(tapMod)
                                .padding(horizontal = if (tight) 4.dp else 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier.size(
                                    width = if (tight) 46.dp else 56.dp,
                                    height = if (tight) 30.dp else 32.dp,
                                ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier
                                        .matchParentSize()
                                        .clip(ExpressiveShapes.Pill)
                                        .background(itemBg)
                                        .indication(src, ripple()),
                                )
                                CompositionLocalProvider(LocalContentColor provides itemFg) {
                                    PopNavIcon(dest, selected)
                                }
                            }
                            Text(
                                text = dest.label,
                                modifier = Modifier.padding(top = if (tight) 2.dp else 4.dp),
                                style = when {
                                    tight -> MaterialTheme.typography.labelSmall
                                    selected -> MaterialTheme.typography.labelMediumEmphasized
                                    else -> MaterialTheme.typography.labelMedium
                                },
                                color = if (selected) cs.onSurface else cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    DockStyle.SHAPES -> {
                        val polyPair = remember(idx) {
                            listOf(MaterialShapes.Circle, DOCK_POLYGONS[idx % DOCK_POLYGONS.size])
                        }
                        MorphingShapeContainer(
                            shapes = polyPair,
                            activeIndex = if (selected) 1 else 0,
                            size = if (tight) 48.dp else 52.dp,
                            containerColor = itemBg,
                            modifier = tapMod,
                            surfaceModifier = Modifier.indication(src, ripple()),
                        ) {
                            CompositionLocalProvider(LocalContentColor provides itemFg) {
                                PopNavIcon(dest, selected)
                            }
                        }
                    }

                    DockStyle.TOOLBAR -> Unit
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PopNavIcon(dest: ExpressiveNavDestination, selected: Boolean) {
    val motion = LocalExpressiveMotionConfig.current
    val scale = remember { Animatable(1f) }
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    LaunchedEffect(selected, motion.isCalm) {
        if (selected && !motion.isCalm) {
            scale.snapTo(0.72f)
            scale.animateTo(1f, spec)
        }
    }

    val iconComposable: @Composable () -> Unit = {
        Icon(
            imageVector = if (selected) dest.selectedIcon else dest.icon,
            contentDescription = dest.label,
            modifier = Modifier.graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            },
        )
    }

    if (dest.badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(Modifier.offset(x = (-2).dp, y = 3.dp)) {
                    Text(if (dest.badgeCount > 99) "99+" else "${dest.badgeCount}")
                }
            },
        ) {
            iconComposable()
        }
    } else {
        iconComposable()
    }
}

/**
 * Adaptive navigation shell that automatically renders:
 * - [FloatingExpressiveDock] on Compact windows (phones), hiding smoothly on downward scroll.
 * - [NavigationRail] on Medium and Expanded windows (tablets, foldables, desktops).
 *
 * Preserves per-destination state via [rememberSaveableStateHolder] and transitions tabs
 * cleanly with [ExpressiveTransitions.fadeThrough].
 */
@Composable
fun AdaptiveNavigationScaffold(
    destinations: List<ExpressiveNavDestination>,
    selectedId: String,
    onSelect: (ExpressiveNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    dockStyle: DockStyle = DockStyle.PILL,
    hideDockOnScroll: Boolean = true,
    snackbarHost: @Composable () -> Unit = {},
    railHeader: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val widthClass = LocalWindowWidthClass.current
    val useRail = widthClass.isWide
    var dockVisible by remember { mutableStateOf(true) }
    val haptics = LocalExpressiveHaptics.current

    LaunchedEffect(selectedId) { dockVisible = true }

    val scrollConnection = remember(hideDockOnScroll) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (hideDockOnScroll) {
                    if (available.y < -8f) dockVisible = false
                    else if (available.y > 8f) dockVisible = true
                }
                return Offset.Zero
            }
        }
    }

    val stateHolder = rememberSaveableStateHolder()

    Row(modifier.fillMaxSize()) {
        if (useRail) {
            NavigationRail(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                header = railHeader?.let { header ->
                    {
                        Spacer(Modifier.height(12.dp))
                        header()
                    }
                },
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    destinations.forEach { dest ->
                        val selected = dest.id == selectedId
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                haptics.perform(HapticFeedbackKind.SELECTION)
                                onSelect(dest)
                            },
                            icon = { PopNavIcon(dest, selected) },
                            label = { Text(dest.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }
        }

        Box(Modifier.weight(1f)) {
            Scaffold(
                modifier = Modifier.nestedScroll(scrollConnection),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0),
                snackbarHost = snackbarHost,
            ) { _ ->
                val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val innerPadding = PaddingValues(
                    bottom = navBottom + if (!useRail) 92.dp else 16.dp,
                )
                val tabTransition = ExpressiveTransitions.fadeThrough()
                AnimatedContent(
                    targetState = selectedId,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = { tabTransition },
                    label = "adaptive-nav-content",
                ) { activeId ->
                    stateHolder.SaveableStateProvider(activeId) {
                        content(innerPadding)
                    }
                }
            }

            if (!useRail) {
                FloatingExpressiveDock(
                    destinations = destinations,
                    selectedId = selectedId,
                    onSelect = onSelect,
                    style = dockStyle,
                    visible = dockVisible,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}
