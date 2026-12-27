package io.github.velabrowser.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.expressivekit.components.ExpressiveCtaButton
import io.github.expressivekit.components.ExpressiveEdgePosition
import io.github.expressivekit.components.ExpressiveProgressiveEdgeBlur
import io.github.expressivekit.components.ExpressiveStateView
import io.github.expressivekit.haptics.HapticFeedbackKind
import io.github.expressivekit.haptics.LocalExpressiveHaptics
import io.github.expressivekit.motion.MorphingShapeContainer
import io.github.expressivekit.tokens.ExpressiveShapes
import io.github.expressivekit.tokens.LocalWindowWidthClass
import io.github.velabrowser.engine.BrowserController
import io.github.velabrowser.engine.BrowserTab
import io.github.velabrowser.engine.TabGroup
import io.github.velabrowser.privacy.AdBlockEngine
import kotlinx.coroutines.launch
import kotlin.math.abs

private val TAB_GROUP_COLORS = listOf(
    0xFF4F52D6L, // Cobalt
    0xFF006E9CL, // Ocean
    0xFF1F7A3EL, // Forest
    0xFFB84C19L, // Terracotta
    0xFF9A3E82L, // Orchid
    0xFFD97706L, // Amber
    0xFF0F766EL, // Teal
    0xFFDC2626L, // Crimson
)

/**
 * Full-screen Chrome-style visual tab switcher in Material 3 Expressive:
 * - 2-column grid with live captured page thumbnails & favicons
 * - Horizontal swipe to close a tab (with Undo snackbar)
 * - Long-press & drag a tab onto another tab to create or join a colored Tab Group
 * - Customizable Tab Group name & primary color
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TabsGridScreen(
    controller: BrowserController,
    onNewTab: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalExpressiveHaptics.current
    var showPrivate by remember { mutableStateOf(controller.activeTab.isPrivate) }
    val filtered = controller.tabs.filter { it.isPrivate == showPrivate }

    // Drag-to-group tracking state
    val tabBounds = remember { mutableStateMapOf<String, Rect>() }
    var draggingTabId by remember { mutableStateOf<String?>(null) }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }
    var hoveredTargetTabId by remember { mutableStateOf<String?>(null) }
    var editingGroup by remember { mutableStateOf<TabGroup?>(null) }

    val groupsForMode = remember(filtered, controller.tabGroups) {
        val usedGroupIds = filtered.mapNotNull { it.groupId }.toSet()
        controller.tabGroups.filter { it.id in usedGroupIds }
    }
    val ungroupedTabs = remember(filtered, groupsForMode) {
        val groupIds = groupsForMode.map { it.id }.toSet()
        filtered.filter { it.groupId == null || it.groupId !in groupIds }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = cs.surface) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalIconButton(onClick = onDismiss, shapes = IconButtonDefaults.shapes()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ToggleButton(
                        checked = !showPrivate,
                        onCheckedChange = {
                            haptics.perform(HapticFeedbackKind.SELECTION)
                            showPrivate = false
                        },
                        modifier = Modifier.weight(1f),
                        shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    ) {
                        Icon(Icons.Rounded.Tab, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Onglets (${controller.tabs.count { !it.isPrivate }})", maxLines = 1)
                    }
                    ToggleButton(
                        checked = showPrivate,
                        onCheckedChange = {
                            haptics.perform(HapticFeedbackKind.SELECTION)
                            showPrivate = true
                        },
                        modifier = Modifier.weight(1f),
                        shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    ) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Privés (${controller.tabs.count { it.isPrivate }})", maxLines = 1)
                    }
                }

                if (filtered.isNotEmpty()) {
                    FilledTonalIconButton(
                        onClick = {
                            haptics.perform(HapticFeedbackKind.MEDIUM)
                            controller.closeAllTabs(privateOnly = showPrivate)
                        },
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Tout fermer")
                    }
                }
            }

            if (filtered.size >= 2) {
                Text(
                    text = "Astuce : glissez pour fermer · appui long + glissez sur un autre onglet pour grouper",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
            }

            // 2-column visual grid with Progressive Edge Blur top & bottom
            Box(Modifier.weight(1f)) {
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ExpressiveStateView(
                            icon = if (showPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Tab,
                            title = if (showPrivate) "Aucun onglet privé" else "Aucun onglet",
                            description = if (showPrivate) {
                                "Les onglets privés n'enregistrent aucun historique ni cookie."
                            } else {
                                "Ouvrez un nouvel onglet pour démarrer votre navigation."
                            },
                            actionLabel = if (showPrivate) "Ouvrir un onglet privé" else "Nouvel onglet",
                            onAction = {
                                onDismiss()
                                onNewTab(showPrivate)
                            },
                        )
                    }
                } else {
                    val isWideGrid = LocalWindowWidthClass.current.isWide
                    LazyVerticalGrid(
                        columns = if (isWideGrid) GridCells.Adaptive(minSize = 210.dp) else GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = 12.dp,
                            bottom = 96.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Render each Tab Group with its colored header + tabs
                        groupsForMode.forEach { group ->
                            val groupTabs = filtered.filter { it.groupId == group.id }
                            item(key = "header_${group.id}", span = { GridItemSpan(maxLineSpan) }) {
                                TabGroupHeader(
                                    group = group,
                                    count = groupTabs.size,
                                    onEdit = { editingGroup = group },
                                    onAddTab = {
                                        controller.createNewTabInGroup(group.id, isPrivate = showPrivate)
                                        onDismiss()
                                    },
                                )
                            }
                            items(groupTabs, key = { it.id }) { tab ->
                                VisualTabCard(
                                    tab = tab,
                                    groupColor = Color(group.colorArgb),
                                    isSelected = tab.id == controller.activeTabId,
                                    isDragging = draggingTabId == tab.id,
                                    dragOffset = if (draggingTabId == tab.id) dragDelta else Offset.Zero,
                                    isDropTarget = hoveredTargetTabId == tab.id,
                                    controller = controller,
                                    onBoundsChanged = { rect -> tabBounds[tab.id] = rect },
                                    onDragGroupStart = {
                                        haptics.perform(HapticFeedbackKind.MEDIUM)
                                        draggingTabId = tab.id
                                        dragDelta = Offset.Zero
                                    },
                                    onDragGroupMove = { delta ->
                                        dragDelta += delta
                                        val origin = tabBounds[tab.id]?.center
                                        if (origin != null) {
                                            val pointer = origin + dragDelta
                                            hoveredTargetTabId = tabBounds.entries
                                                .firstOrNull { (id, rect) -> id != tab.id && rect.contains(pointer) }
                                                ?.key
                                        }
                                    },
                                    onDragGroupEnd = {
                                        val src = draggingTabId
                                        val dst = hoveredTargetTabId
                                        if (src != null && dst != null) {
                                            haptics.perform(HapticFeedbackKind.SUCCESS)
                                            controller.groupTabs(src, dst)
                                        }
                                        draggingTabId = null
                                        dragDelta = Offset.Zero
                                        hoveredTargetTabId = null
                                    },
                                    onSelect = {
                                        haptics.perform(HapticFeedbackKind.SELECTION)
                                        controller.selectTab(tab.id)
                                        onDismiss()
                                    },
                                    onClose = {
                                        haptics.perform(HapticFeedbackKind.LIGHT)
                                        controller.closeTab(tab.id)
                                    },
                                )
                            }
                        }

                        if (groupsForMode.isNotEmpty() && ungroupedTabs.isNotEmpty()) {
                            item(key = "ungrouped_header", span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    text = "Autres onglets",
                                    style = MaterialTheme.typography.labelLargeEmphasized,
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                                )
                            }
                        }

                        items(ungroupedTabs, key = { it.id }) { tab ->
                            VisualTabCard(
                                tab = tab,
                                groupColor = null,
                                isSelected = tab.id == controller.activeTabId,
                                isDragging = draggingTabId == tab.id,
                                dragOffset = if (draggingTabId == tab.id) dragDelta else Offset.Zero,
                                isDropTarget = hoveredTargetTabId == tab.id,
                                controller = controller,
                                onBoundsChanged = { rect -> tabBounds[tab.id] = rect },
                                onDragGroupStart = {
                                    haptics.perform(HapticFeedbackKind.MEDIUM)
                                    draggingTabId = tab.id
                                    dragDelta = Offset.Zero
                                },
                                onDragGroupMove = { delta ->
                                    dragDelta += delta
                                    val origin = tabBounds[tab.id]?.center
                                    if (origin != null) {
                                        val pointer = origin + dragDelta
                                        hoveredTargetTabId = tabBounds.entries
                                            .firstOrNull { (id, rect) -> id != tab.id && rect.contains(pointer) }
                                            ?.key
                                    }
                                },
                                onDragGroupEnd = {
                                    val src = draggingTabId
                                    val dst = hoveredTargetTabId
                                    if (src != null && dst != null) {
                                        haptics.perform(HapticFeedbackKind.SUCCESS)
                                        controller.groupTabs(src, dst)
                                    }
                                    draggingTabId = null
                                    dragDelta = Offset.Zero
                                    hoveredTargetTabId = null
                                },
                                onSelect = {
                                    haptics.perform(HapticFeedbackKind.SELECTION)
                                    controller.selectTab(tab.id)
                                    onDismiss()
                                },
                                onClose = {
                                    haptics.perform(HapticFeedbackKind.LIGHT)
                                    controller.closeTab(tab.id)
                                },
                            )
                        }
                    }
                }

                ExpressiveProgressiveEdgeBlur(
                    edge = ExpressiveEdgePosition.TOP,
                    height = 20.dp,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                ExpressiveProgressiveEdgeBlur(
                    edge = ExpressiveEdgePosition.BOTTOM,
                    height = 88.dp,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )

                // Floating bottom CTA
                ExpressiveCtaButton(
                    text = if (showPrivate) "Nouvel onglet privé" else "Nouvel onglet",
                    icon = Icons.Rounded.Add,
                    onClick = {
                        onDismiss()
                        onNewTab(showPrivate)
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }
        }
    }

    editingGroup?.let { group ->
        EditTabGroupDialog(
            group = group,
            onDismiss = { editingGroup = null },
            onSave = { name, colorArgb ->
                controller.updateTabGroup(group.id, name, colorArgb)
                editingGroup = null
            },
            onUngroup = {
                controller.ungroupAll(group.id)
                editingGroup = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TabGroupHeader(
    group: TabGroup,
    count: Int,
    onEdit: () -> Unit,
    onAddTab: () -> Unit,
) {
    val groupColor = Color(group.colorArgb)
    Surface(
        shape = ExpressiveShapes.Pill,
        color = groupColor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, groupColor.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(groupColor),
            )
            Text(
                text = "${group.name} ($count)",
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onAddTab, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = "Ajouter un onglet au groupe", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Edit, contentDescription = "Modifier le groupe", modifier = Modifier.size(17.dp))
            }
        }
    }
}

@Composable
private fun EditTabGroupDialog(
    group: TabGroup,
    onDismiss: () -> Unit,
    onSave: (String, Long) -> Unit,
    onUngroup: () -> Unit,
) {
    var name by remember { mutableStateOf(group.name) }
    var selectedColor by remember { mutableStateOf(group.colorArgb) }
    val cs = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Personnaliser le groupe") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nom du groupe") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Couleur principale", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TAB_GROUP_COLORS.chunked(4).forEach { rowColors ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            rowColors.forEach { argb ->
                                val isSel = argb == selectedColor
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(
                                            width = if (isSel) 3.dp else 1.dp,
                                            color = if (isSel) cs.onSurface else cs.outlineVariant,
                                            shape = CircleShape,
                                        )
                                        .clickable { selectedColor = argb },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSel) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, selectedColor) }) { Text("Enregistrer") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onUngroup) { Text("Dissoudre") }
                TextButton(onClick = onDismiss) { Text("Annuler") }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VisualTabCard(
    tab: BrowserTab,
    groupColor: Color?,
    isSelected: Boolean,
    isDragging: Boolean,
    dragOffset: Offset,
    isDropTarget: Boolean,
    controller: BrowserController,
    onBoundsChanged: (Rect) -> Unit,
    onDragGroupStart: () -> Unit,
    onDragGroupMove: (Offset) -> Unit,
    onDragGroupEnd: () -> Unit,
    onSelect: () -> Unit,
    onClose: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalExpressiveHaptics.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 110.dp.toPx() }
    val offsetX = remember(tab.id) { Animatable(0f) }
    val snapSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val swipeEnabled = controller.settings.swipeTabsToClose

    val preview = controller.tabPreviews[tab.id]
    val favicon = controller.getFaviconFor(tab.url, tab.id)
    val accentBorder = when {
        isDropTarget -> BorderStroke(3.dp, cs.primary)
        groupColor != null && isSelected -> BorderStroke(3.dp, groupColor)
        groupColor != null -> BorderStroke(1.8.dp, groupColor.copy(alpha = 0.75f))
        isSelected && tab.isPrivate -> BorderStroke(2.5.dp, cs.tertiary)
        isSelected -> BorderStroke(2.5.dp, cs.primary)
        else -> BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
    }

    Surface(
        onClick = onSelect,
        shape = ExpressiveShapes.HeroCard,
        color = when {
            isDropTarget -> cs.primaryContainer
            groupColor != null -> groupColor.copy(alpha = 0.14f)
            tab.isPrivate -> cs.tertiaryContainer.copy(alpha = 0.35f)
            else -> cs.surfaceContainerHigh
        },
        border = accentBorder,
        shadowElevation = if (isDragging) 12.dp else if (isSelected) 4.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.76f)
            .zIndex(if (isDragging) 20f else 0f)
            .onGloballyPositioned { coords ->
                if (!isDragging) onBoundsChanged(coords.boundsInRoot())
            }
            .graphicsLayer {
                translationX = if (isDragging) dragOffset.x else offsetX.value
                translationY = if (isDragging) dragOffset.y else 0f
                scaleX = if (isDragging) 1.05f else 1f
                scaleY = if (isDragging) 1.05f else 1f
                rotationZ = if (isDragging) 1.5f else (offsetX.value / dismissThresholdPx) * 6f
                alpha = if (isDragging) 0.94f else (1f - (abs(offsetX.value) / (dismissThresholdPx * 2.2f))).coerceIn(0.25f, 1f)
            }
            .pointerInput(tab.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragGroupStart() },
                    onDragEnd = { onDragGroupEnd() },
                    onDragCancel = { onDragGroupEnd() },
                    onDrag = { change, amount ->
                        change.consume()
                        onDragGroupMove(amount)
                    },
                )
            }
            .pointerInput(tab.id, swipeEnabled) {
                if (!swipeEnabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (abs(offsetX.value) >= dismissThresholdPx) {
                                haptics.perform(HapticFeedbackKind.MEDIUM)
                                val target = if (offsetX.value > 0f) dismissThresholdPx * 3f else -dismissThresholdPx * 3f
                                offsetX.animateTo(target, snapSpec)
                                onClose()
                            } else {
                                offsetX.animateTo(0f, snapSpec)
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { offsetX.animateTo(0f, snapSpec) }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        scope.launch { offsetX.snapTo(offsetX.value + dragAmount) }
                    },
                )
            },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Card header: Favicon + Title + Close
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (tab.isHome) {
                        Icon(
                            imageVector = if (tab.isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = groupColor ?: if (tab.isPrivate) cs.tertiary else cs.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        SiteFavicon(favicon = favicon, url = tab.url, size = 18.dp)
                    }
                    Text(
                        text = tab.title,
                        style = if (isSelected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fermer l'onglet",
                            modifier = Modifier.size(16.dp),
                            tint = cs.onSurfaceVariant,
                        )
                    }
                }

                // Visual page preview area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 6.dp, bottom = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(cs.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    if (preview != null && !tab.isHome) {
                        Image(
                            bitmap = preview,
                            contentDescription = "Aperçu de ${tab.title}",
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            MorphingShapeContainer(
                                shapes = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Sunny),
                                activeIndex = if (tab.isPrivate) 1 else 0,
                                size = 46.dp,
                                containerColor = groupColor?.copy(alpha = 0.22f)
                                    ?: if (tab.isPrivate) cs.tertiaryContainer else cs.primaryContainer,
                            ) {
                                Icon(
                                    imageVector = if (tab.isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = groupColor ?: if (tab.isPrivate) cs.onTertiaryContainer else cs.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Text(
                                text = if (tab.isHome) {
                                    if (tab.isPrivate) "Vela Privé" else "Page d'accueil"
                                } else {
                                    AdBlockEngine.extractHost(tab.url) ?: tab.url
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (isDropTarget) {
                Surface(
                    shape = ExpressiveShapes.Pill,
                    color = cs.primary,
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.FolderCopy, contentDescription = null, tint = cs.onPrimary, modifier = Modifier.size(16.dp))
                        Text("+ Grouper", style = MaterialTheme.typography.labelMediumEmphasized, color = cs.onPrimary)
                    }
                }
            }
        }
    }
}
