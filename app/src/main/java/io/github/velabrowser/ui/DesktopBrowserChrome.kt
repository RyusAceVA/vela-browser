package io.github.velabrowser.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.expressivekit.haptics.HapticFeedbackKind
import io.github.expressivekit.haptics.LocalExpressiveHaptics
import io.github.expressivekit.tokens.ExpressiveShapes
import io.github.velabrowser.engine.BrowserController
import io.github.velabrowser.privacy.AdBlockEngine

/**
 * Adaptive Material 3 Expressive Desktop / Tablet browser chrome for ChromeOS, Android Desktop,
 * BookOS, tablets, and unfolded foldables (`LocalWindowWidthClass.current.isWide`).
 *
 * Features a horizontal pill Tab Strip (with favicons & group color dots) + a full desktop
 * navigation toolbar with 1-tap Copy URL, Bookmark star, Shield, Extensions, and Settings.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DesktopBrowserChrome(
    controller: BrowserController,
    onOpenOmnibox: () -> Unit,
    onNewTab: (Boolean) -> Unit,
    onOpenTabsGrid: () -> Unit,
    onOpenMainMenu: () -> Unit,
    onOpenShield: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalExpressiveHaptics.current
    val tab = controller.activeTab
    val isPrivate = tab.isPrivate
    val bookmarked = controller.isCurrentPageBookmarked()
    val groupsById = controller.tabGroups.associateBy { it.id }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isPrivate) cs.tertiaryContainer.copy(alpha = 0.35f) else cs.surfaceContainer)
            .statusBarsPadding(),
    ) {
        // 1. Desktop Horizontal Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(end = 6.dp),
            ) {
                items(controller.tabs, key = { it.id }) { item ->
                    val selected = item.id == controller.activeTabId
                    val groupColor = item.groupId?.let { groupsById[it]?.colorArgb }?.let { Color(it) }
                    Surface(
                        onClick = {
                            haptics.perform(HapticFeedbackKind.SELECTION)
                            controller.selectTab(item.id)
                        },
                        shape = ExpressiveShapes.Pill,
                        color = when {
                            selected && item.isPrivate -> cs.tertiaryContainer
                            selected -> cs.surface
                            else -> cs.surfaceContainerHigh.copy(alpha = 0.7f)
                        },
                        border = when {
                            groupColor != null -> BorderStroke(1.5.dp, groupColor)
                            selected -> BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f))
                            else -> null
                        },
                        modifier = Modifier
                            .height(36.dp)
                            .widthIn(min = 120.dp, max = 220.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (groupColor != null) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(groupColor),
                                )
                            }
                            if (item.isHome) {
                                Icon(
                                    imageVector = if (item.isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = if (item.isPrivate) cs.tertiary else cs.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                            } else {
                                SiteFavicon(
                                    favicon = controller.getFaviconFor(item.url, item.id),
                                    url = item.url,
                                    size = 16.dp,
                                )
                            }
                            Text(
                                text = item.title,
                                style = if (selected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { controller.closeTab(item.id) },
                                modifier = Modifier.size(26.dp),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Fermer l'onglet", modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }

            IconButton(
                onClick = { onNewTab(isPrivate) },
                modifier = Modifier.size(34.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Nouvel onglet (Ctrl+T)", modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = { onNewTab(true) },
                modifier = Modifier.size(34.dp),
            ) {
                Icon(Icons.Rounded.VisibilityOff, contentDescription = "Nouvel onglet privé", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    controller.captureTabPreview()
                    onOpenTabsGrid()
                },
                modifier = Modifier.size(34.dp),
            ) {
                Icon(Icons.Rounded.GridView, contentDescription = "Vue grille des onglets", modifier = Modifier.size(18.dp))
            }
        }

        // 2. Desktop Navigation & Omnibox Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = { controller.goBack() },
                enabled = tab.canGoBack || !tab.isHome,
                modifier = Modifier.size(38.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = { controller.goForward() },
                enabled = tab.canGoForward,
                modifier = Modifier.size(38.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Suivant", modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = { controller.reloadOrStop() },
                enabled = !tab.isHome,
                modifier = Modifier.size(38.dp),
            ) {
                Icon(
                    imageVector = if (tab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                    contentDescription = "Actualiser (Ctrl+R)",
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = { controller.goHome() },
                modifier = Modifier.size(38.dp),
            ) {
                Icon(Icons.Rounded.Home, contentDescription = "Accueil", modifier = Modifier.size(20.dp))
            }

            // Shield
            IconButton(onClick = onOpenShield, modifier = Modifier.size(38.dp)) {
                val whitelisted = AdBlockEngine.isWhitelisted(tab.url, controller.settings)
                val shieldActive = controller.settings.adBlockEnabled && !whitelisted
                BadgedBox(
                    badge = {
                        if (tab.blockedOnPage > 0 && shieldActive) {
                            Badge(containerColor = cs.primary, contentColor = cs.onPrimary) {
                                Text(if (tab.blockedOnPage > 99) "99+" else "${tab.blockedOnPage}")
                            }
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "Bouclier",
                        tint = if (shieldActive) cs.primary else cs.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Wide Desktop Pill Omnibox
            Surface(
                onClick = onOpenOmnibox,
                shape = ExpressiveShapes.Pill,
                color = cs.surfaceContainerHighest,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = when {
                            isPrivate -> Icons.Rounded.VisibilityOff
                            tab.url.startsWith("https://") -> Icons.Rounded.Lock
                            tab.isHome -> Icons.Rounded.Search
                            else -> Icons.Rounded.Public
                        },
                        contentDescription = null,
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (tab.isHome) "Rechercher avec ${controller.settings.searchEngine.label} ou saisir une URL (Ctrl+L)" else tab.url,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (tab.isHome) cs.onSurfaceVariant else cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (!tab.isHome) {
                        IconButton(
                            onClick = { controller.copyToClipboard("URL", tab.url) },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copier l'URL", modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = { controller.toggleBookmarkCurrentPage() },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Favori",
                                tint = if (bookmarked) cs.primary else cs.onSurfaceVariant,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }

            IconButton(onClick = onOpenExtensions, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.Extension, contentDescription = "Extensions", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.Settings, contentDescription = "Paramètres", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onOpenMainMenu, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Menu", modifier = Modifier.size(20.dp))
            }
        }

        if (tab.isLoading) {
            LinearWavyProgressIndicator(
                progress = { (tab.progress / 100f).coerceIn(0.05f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
            )
        }
    }
}
