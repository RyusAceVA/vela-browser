package io.github.velabrowser.ui

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.expressivekit.components.ExpressiveBottomSheet
import io.github.expressivekit.components.ExpressiveCtaButton
import io.github.expressivekit.components.ExpressiveStateView
import io.github.expressivekit.components.SegmentedListCard
import io.github.expressivekit.components.TonalIconBadge
import io.github.expressivekit.haptics.HapticFeedbackKind
import io.github.expressivekit.haptics.LocalExpressiveHaptics
import io.github.expressivekit.motion.MorphingShapeContainer
import io.github.expressivekit.tokens.ExpressiveShapes
import io.github.velabrowser.data.ImageMenuAction
import io.github.velabrowser.data.LinkMenuAction
import io.github.velabrowser.data.MainMenuAction
import io.github.velabrowser.engine.BrowserController
import io.github.velabrowser.engine.ContextMenuRequest
import io.github.velabrowser.engine.ContextMenuTargetType
import io.github.velabrowser.i18n.LocalVelaStrings
import io.github.velabrowser.privacy.AdBlockEngine
import io.github.velabrowser.privacy.BlockCategory
import io.github.velabrowser.update.AvailableUpdate

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UpdateAvailableSheet(
    update: AvailableUpdate,
    onInstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val str = LocalVelaStrings.current
    val cleanHighlights = remember(update.releaseNotes) {
        update.releaseNotes
            .lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("- ") || it.startsWith("* ") }
            .map { line ->
                line.removePrefix("- ")
                    .removePrefix("* ")
                    .replace("**", "")
                    .replace("`", "")
                    .trim()
            }
            .filter { it.isNotBlank() }
            .take(5)
            .toList()
    }

    ExpressiveBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                MorphingShapeContainer(
                    shapes = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Sunny),
                    activeIndex = 0,
                    size = 56.dp,
                    containerColor = cs.primaryContainer,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = str.updateAvailableTitle,
                        style = MaterialTheme.typography.titleLargeEmphasized,
                    )
                    Surface(
                        shape = ExpressiveShapes.Pill,
                        color = cs.secondaryContainer,
                    ) {
                        Text(
                            text = "v${io.github.velabrowser.BuildConfig.VERSION_NAME} → ${update.tagName}",
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = cs.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            if (cleanHighlights.isNotEmpty()) {
                Surface(
                    shape = ExpressiveShapes.HeroCard,
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        cleanHighlights.forEach { bullet ->
                            val parts = bullet.split(":", limit = 2)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text("•", style = MaterialTheme.typography.titleSmallEmphasized, color = cs.primary)
                                Column(Modifier.weight(1f)) {
                                    if (parts.size == 2) {
                                        Text(
                                            text = parts[0].trim(),
                                            style = MaterialTheme.typography.titleSmallEmphasized,
                                            color = cs.onSurface,
                                        )
                                        Text(
                                            text = parts[1].trim(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                        )
                                    } else {
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = cs.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(0.4f),
                ) {
                    Text("Plus tard")
                }
                ExpressiveCtaButton(
                    text = str.downloadUpdate,
                    icon = Icons.Rounded.Download,
                    onClick = onInstall,
                    modifier = Modifier.weight(0.6f),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CustomContextMenuSheet(
    request: ContextMenuRequest,
    controller: BrowserController,
    onCustomizeMenu: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    ExpressiveBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TonalIconBadge(
                    icon = if (request.type == ContextMenuTargetType.LINK) Icons.Rounded.Link else Icons.Rounded.Image,
                    accentColor = cs.primary,
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (request.type == ContextMenuTargetType.LINK) "Menu du lien" else "Menu de l'image",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                    )
                    Text(
                        text = request.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                FilledTonalIconButton(
                    onClick = {
                        onDismiss()
                        onCustomizeMenu()
                    },
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Personnaliser ce menu")
                }
            }

            if (request.type == ContextMenuTargetType.LINK) {
                val activeActions = controller.settings.linkMenuItems
                    .filter { it.enabled }
                    .mapNotNull { LinkMenuAction.fromId(it.id) }

                if (activeActions.isEmpty()) {
                    ExpressiveStateView(
                        icon = Icons.Rounded.Tune,
                        title = "Toutes les actions sont masquées",
                        description = "Réactivez des actions dans la personnalisation des menus.",
                        actionLabel = "Personnaliser",
                        onAction = {
                            onDismiss()
                            onCustomizeMenu()
                        },
                    )
                } else {
                    Column {
                        activeActions.forEachIndexed { index, action ->
                            SegmentedListCard(
                                index = index,
                                count = activeActions.size,
                                onClick = {
                                    when (action) {
                                        LinkMenuAction.SNEAK_PEEK -> controller.openSneakPeek(request.url)
                                        LinkMenuAction.OPEN_NEW_TAB -> controller.createNewTab(request.url, select = true)
                                        LinkMenuAction.OPEN_BACKGROUND -> {
                                            controller.createNewTab(request.url, select = false)
                                            controller.notify("Ouvert en arrière-plan")
                                        }
                                        LinkMenuAction.OPEN_PRIVATE -> controller.createNewTab(request.url, isPrivate = true, select = true)
                                        LinkMenuAction.COPY_LINK -> controller.copyToClipboard("Lien", request.url)
                                        LinkMenuAction.SHARE_LINK -> controller.shareText(request.url, "Partager le lien")
                                        LinkMenuAction.DOWNLOAD_LINK -> controller.enqueueDownload(request.url)
                                    }
                                    onDismiss()
                                },
                            ) {
                                MenuActionRow(icon = linkActionIcon(action), label = action.label)
                            }
                        }
                    }
                }
            } else {
                // Large immersive image preview card + actions right below!
                var previewBitmap by remember(request.url) { mutableStateOf<ImageBitmap?>(null) }
                var loadingPreview by remember(request.url) { mutableStateOf(true) }

                LaunchedEffect(request.url) {
                    loadingPreview = true
                    controller.loadImagePreview(request.url) { bmp ->
                        previewBitmap = bmp
                        loadingPreview = false
                    }
                }

                Surface(
                    shape = ExpressiveShapes.HeroCard,
                    color = cs.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 280.dp),
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            previewBitmap != null -> {
                                Image(
                                    bitmap = previewBitmap!!,
                                    contentDescription = "Aperçu de l'image",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 160.dp, max = 280.dp)
                                        .clip(ExpressiveShapes.HeroCard),
                                )
                            }
                            loadingPreview -> {
                                LoadingIndicator(modifier = Modifier.size(44.dp))
                            }
                            else -> {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(40.dp), tint = cs.onSurfaceVariant)
                                    Text("Aperçu indisponible", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                val activeActions = controller.settings.imageMenuItems
                    .filter { it.enabled }
                    .mapNotNull { ImageMenuAction.fromId(it.id) }

                if (activeActions.isEmpty()) {
                    ExpressiveStateView(
                        icon = Icons.Rounded.Tune,
                        title = "Toutes les actions sont masquées",
                        actionLabel = "Personnaliser",
                        onAction = {
                            onDismiss()
                            onCustomizeMenu()
                        },
                    )
                } else {
                    Column {
                        activeActions.forEachIndexed { index, action ->
                            SegmentedListCard(
                                index = index,
                                count = activeActions.size,
                                onClick = {
                                    when (action) {
                                        ImageMenuAction.COPY_IMAGE -> controller.copyImageToClipboard(request.url)
                                        ImageMenuAction.OPEN_IMAGE -> controller.createNewTab(request.url, select = true)
                                        ImageMenuAction.DOWNLOAD_IMAGE -> controller.enqueueDownload(request.url)
                                        ImageMenuAction.COPY_IMAGE_URL -> controller.copyToClipboard("URL de l'image", request.url)
                                        ImageMenuAction.SHARE_IMAGE -> controller.shareText(request.url, "Partager l'image")
                                    }
                                    onDismiss()
                                },
                            ) {
                                MenuActionRow(icon = imageActionIcon(action), label = action.label)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainMenuSheet(
    controller: BrowserController,
    onNewTab: (Boolean) -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenMenuCustomizer: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tab = controller.activeTab
    val bookmarked = controller.isCurrentPageBookmarked()
    val pinnedItems = controller.settings.mainMenuItems
        .filter { it.enabled && it.pinned }
        .mapNotNull { MainMenuAction.fromId(it.id) }
    val listItems = controller.settings.mainMenuItems
        .filter { it.enabled && !it.pinned }
        .mapNotNull { MainMenuAction.fromId(it.id) }

    fun executeAction(action: MainMenuAction) {
        onDismiss()
        when (action) {
            MainMenuAction.HOME -> controller.goHome()
            MainMenuAction.BOOKMARK_TOGGLE -> if (!tab.isHome) controller.toggleBookmarkCurrentPage()
            MainMenuAction.RELOAD -> if (!tab.isHome) controller.reloadOrStop()
            MainMenuAction.COPY_URL -> if (!tab.isHome) controller.copyToClipboard("URL", tab.url)
            MainMenuAction.FORWARD -> controller.goForward()
            MainMenuAction.NEW_TAB -> onNewTab(false)
            MainMenuAction.NEW_PRIVATE_TAB -> onNewTab(true)
            MainMenuAction.BOOKMARKS -> onOpenBookmarks()
            MainMenuAction.HISTORY -> onOpenHistory()
            MainMenuAction.DOWNLOADS -> onOpenDownloads()
            MainMenuAction.EXTENSIONS -> onOpenExtensions()
            MainMenuAction.FIND_IN_PAGE -> if (!tab.isHome) controller.findInPageActive = true
            MainMenuAction.DESKTOP_MODE -> if (!tab.isHome) controller.toggleDesktopMode()
            MainMenuAction.READER_MODE -> if (!tab.isHome) controller.extractReaderMode()
            MainMenuAction.LISTEN_PAGE -> if (!tab.isHome) controller.startAudioReadingCurrentPage()
            MainMenuAction.FORCE_DARK -> controller.updateSettings {
                it.copy(forceDarkWebPages = !it.forceDarkWebPages)
            }
            MainMenuAction.SHARE -> if (!tab.isHome) controller.shareText(tab.url, tab.title)
            MainMenuAction.SETTINGS -> onOpenSettings()
        }
    }

    fun isActionEnabled(action: MainMenuAction): Boolean = when (action) {
        MainMenuAction.FORWARD -> tab.canGoForward
        MainMenuAction.BOOKMARK_TOGGLE,
        MainMenuAction.RELOAD,
        MainMenuAction.COPY_URL,
        MainMenuAction.FIND_IN_PAGE,
        MainMenuAction.DESKTOP_MODE,
        MainMenuAction.READER_MODE,
        MainMenuAction.LISTEN_PAGE,
        MainMenuAction.SHARE,
        -> !tab.isHome
        else -> true
    }

    ExpressiveBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header row with direct "Personnaliser" shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Menu", style = MaterialTheme.typography.titleMediumEmphasized)
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenMenuCustomizer()
                    },
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Personnaliser")
                }
            }

            // Dynamic Pinned Icon Bar (user can pin ANY action here!)
            if (pinnedItems.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pinnedItems.chunked(5).forEach { rowActions ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowActions.forEach { action ->
                                val active = isActionEnabled(action)
                                val icon = if (action == MainMenuAction.BOOKMARK_TOGGLE) {
                                    if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder
                                } else {
                                    mainActionIcon(action)
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    FilledTonalIconButton(
                                        onClick = { executeAction(action) },
                                        enabled = active,
                                        shapes = IconButtonDefaults.shapes(),
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = action.label,
                                            tint = if (action == MainMenuAction.BOOKMARK_TOGGLE && bookmarked) {
                                                cs.primary
                                            } else {
                                                cs.onSecondaryContainer
                                            },
                                        )
                                    }
                                    Text(
                                        text = mainActionShortLabel(action),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) cs.onSurfaceVariant else cs.onSurfaceVariant.copy(alpha = 0.45f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                itemsIndexed(listItems) { index, action ->
                    val activeBadge = when (action) {
                        MainMenuAction.DESKTOP_MODE -> if (tab.isDesktopMode) "Actif" else null
                        MainMenuAction.FORCE_DARK -> if (controller.settings.forceDarkWebPages) "Actif" else null
                        MainMenuAction.EXTENSIONS -> "${controller.extensions.count { it.enabled }} actives"
                        else -> null
                    }
                    SegmentedListCard(
                        index = index,
                        count = listItems.size,
                        selected = (action == MainMenuAction.DESKTOP_MODE && tab.isDesktopMode) ||
                            (action == MainMenuAction.FORCE_DARK && controller.settings.forceDarkWebPages),
                        onClick = { executeAction(action) },
                    ) {
                        MenuActionRow(
                            icon = mainActionIcon(action),
                            label = action.label,
                            trailingText = activeBadge,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PrivacyShieldSheet(
    controller: BrowserController,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tab = controller.activeTab
    val host = AdBlockEngine.extractHost(tab.url)
    val whitelisted = AdBlockEngine.isWhitelisted(tab.url, controller.settings)
    val s = controller.settings

    ExpressiveBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                MorphingShapeContainer(
                    shapes = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf),
                    activeIndex = if (s.adBlockEnabled && !whitelisted) 0 else 1,
                    size = 52.dp,
                    containerColor = if (s.adBlockEnabled && !whitelisted) cs.primary else cs.surfaceContainerHighest,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = if (s.adBlockEnabled && !whitelisted) cs.onPrimary else cs.onSurfaceVariant,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = host ?: "Bouclier Vela",
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${tab.blockedOnPage} bloqués ici · ${s.totalBlockedAds + s.totalBlockedTrackers} au total",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            if (host != null) {
                Surface(
                    shape = ExpressiveShapes.Card,
                    color = if (whitelisted) cs.errorContainer else cs.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Protection sur ce site",
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = if (whitelisted) cs.onErrorContainer else cs.onPrimaryContainer,
                            )
                            Text(
                                text = if (whitelisted) "Désactivée (liste blanche)" else "Active — pubs & trackers bloqués",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (whitelisted) cs.onErrorContainer else cs.onPrimaryContainer,
                            )
                        }
                        Switch(
                            checked = !whitelisted,
                            onCheckedChange = { controller.toggleCurrentSiteWhitelist() },
                        )
                    }
                }
            }

            Column {
                ShieldSwitchRow(
                    index = 0,
                    count = 4,
                    title = "Bloqueur de publicités",
                    subtitle = "Filtre réseau + masquage cosmétique",
                    checked = s.adBlockEnabled,
                    onCheckedChange = { v -> controller.updateSettings { it.copy(adBlockEnabled = v) } },
                )
                ShieldSwitchRow(
                    index = 1,
                    count = 4,
                    title = "Bloqueur de trackers",
                    subtitle = "Analytics, pixels sociaux, fingerprinting",
                    checked = s.blockTrackers,
                    onCheckedChange = { v -> controller.updateSettings { it.copy(blockTrackers = v) } },
                )
                ShieldSwitchRow(
                    index = 2,
                    count = 4,
                    title = "Masquer bannières cookies",
                    subtitle = "Cache les popups de consentement intrusifs",
                    checked = s.blockCookieBanners,
                    onCheckedChange = { v -> controller.updateSettings { it.copy(blockCookieBanners = v) } },
                )
                ShieldSwitchRow(
                    index = 3,
                    count = 4,
                    title = "Nettoyer les liens (UTM / fbclid)",
                    subtitle = "Retire les paramètres de pistage des URLs",
                    checked = s.stripTrackingParams,
                    onCheckedChange = { v -> controller.updateSettings { it.copy(stripTrackingParams = v) } },
                )
            }
        }
    }
}

@Composable
private fun ShieldSwitchRow(
    index: Int,
    count: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SegmentedListCard(index = index, count = count) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TabsSwitcherSheet(
    controller: BrowserController,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalExpressiveHaptics.current
    var showPrivate by remember { mutableStateOf(controller.activeTab.isPrivate) }
    val filtered = controller.tabs.filter { it.isPrivate == showPrivate }

    ExpressiveBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    Icon(Icons.Rounded.Tab, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Onglets (${controller.tabs.count { !it.isPrivate }})")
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
                    Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Privés (${controller.tabs.count { it.isPrivate }})")
                }
            }

            if (filtered.isEmpty()) {
                ExpressiveStateView(
                    icon = if (showPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Tab,
                    title = if (showPrivate) "Aucun onglet privé ouvert" else "Aucun onglet ouvert",
                    actionLabel = if (showPrivate) "Ouvrir un onglet privé" else "Nouvel onglet",
                    onAction = {
                        controller.createNewTab(isPrivate = showPrivate)
                        onDismiss()
                    },
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                ) {
                    itemsIndexed(filtered, key = { _, t -> t.id }) { index, tab ->
                        val isSelected = tab.id == controller.activeTabId
                        SegmentedListCard(
                            index = index,
                            count = filtered.size,
                            selected = isSelected,
                            onClick = {
                                controller.selectTab(tab.id)
                                onDismiss()
                            },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                TonalIconBadge(
                                    icon = if (tab.isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Tab,
                                    accentColor = if (tab.isPrivate) cs.tertiary else cs.primary,
                                    size = 36.dp,
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = tab.title,
                                        style = if (isSelected) MaterialTheme.typography.titleSmallEmphasized else MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (tab.isHome) "Page d'accueil" else (AdBlockEngine.extractHost(tab.url) ?: tab.url),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics.perform(HapticFeedbackKind.LIGHT)
                                        controller.closeTab(tab.id)
                                    },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Fermer l'onglet", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExpressiveCtaButton(
                    text = if (showPrivate) "Nouvel onglet privé" else "Nouvel onglet",
                    icon = Icons.Rounded.Add,
                    onClick = {
                        controller.createNewTab(isPrivate = showPrivate)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                )
                if (filtered.isNotEmpty()) {
                    FilledTonalIconButton(
                        onClick = { controller.closeAllTabs(privateOnly = showPrivate) },
                        modifier = Modifier.size(56.dp),
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Tout fermer")
                    }
                }
            }
        }
    }
}

enum class LibraryTab { BOOKMARKS, HISTORY, DOWNLOADS }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LibrarySheet(
    initialTab: LibraryTab,
    controller: BrowserController,
    onDismiss: () -> Unit,
) {
    var activeTab by remember { mutableStateOf(initialTab) }
    val cs = MaterialTheme.colorScheme

    ExpressiveBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ToggleButton(
                    checked = activeTab == LibraryTab.BOOKMARKS,
                    onCheckedChange = { activeTab = LibraryTab.BOOKMARKS },
                    modifier = Modifier.weight(1f),
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                ) { Text("Favoris", maxLines = 1) }
                ToggleButton(
                    checked = activeTab == LibraryTab.HISTORY,
                    onCheckedChange = { activeTab = LibraryTab.HISTORY },
                    modifier = Modifier.weight(1f),
                    shapes = ButtonGroupDefaults.connectedMiddleButtonShapes(),
                ) { Text("Historique", maxLines = 1) }
                ToggleButton(
                    checked = activeTab == LibraryTab.DOWNLOADS,
                    onCheckedChange = { activeTab = LibraryTab.DOWNLOADS },
                    modifier = Modifier.weight(1f),
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                ) { Text("Fichiers", maxLines = 1) }
            }

            when (activeTab) {
                LibraryTab.BOOKMARKS -> {
                    if (controller.bookmarks.isEmpty()) {
                        ExpressiveStateView(
                            icon = Icons.Rounded.BookmarkBorder,
                            title = "Aucun favori",
                            description = "Ajoutez des sites en appuyant sur l'icône favori du menu.",
                        )
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                            itemsIndexed(controller.bookmarks, key = { _, b -> b.id }) { idx, item ->
                                SegmentedListCard(
                                    index = idx,
                                    count = controller.bookmarks.size,
                                    onClick = {
                                        controller.navigate(item.url)
                                        onDismiss()
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        SiteFavicon(favicon = controller.getFaviconFor(item.url), url = item.url, size = 30.dp)
                                        Column(Modifier.weight(1f)) {
                                            Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(item.url, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        IconButton(onClick = { controller.deleteBookmark(item.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.HISTORY -> {
                    if (controller.history.isEmpty()) {
                        ExpressiveStateView(
                            icon = Icons.Rounded.History,
                            title = "Historique vide",
                            description = "Votre historique reste 100 % local et n'est jamais synchronisé sans votre accord.",
                        )
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { controller.clearHistory() }) {
                                Text("Tout effacer")
                            }
                        }
                        LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                            itemsIndexed(controller.history, key = { _, h -> h.id }) { idx, item ->
                                SegmentedListCard(
                                    index = idx,
                                    count = controller.history.size,
                                    onClick = {
                                        controller.navigate(item.url)
                                        onDismiss()
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        SiteFavicon(favicon = controller.getFaviconFor(item.url), url = item.url, size = 30.dp)
                                        Column(Modifier.weight(1f)) {
                                            Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(item.url, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        IconButton(onClick = { controller.deleteHistoryEntry(item.id) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Supprimer")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.DOWNLOADS -> {
                    if (controller.downloads.isEmpty()) {
                        ExpressiveStateView(
                            icon = Icons.Rounded.Download,
                            title = "Aucun téléchargement",
                            description = "Vos fichiers téléchargés apparaîtront ici.",
                        )
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                            itemsIndexed(controller.downloads, key = { _, d -> d.id }) { idx, item ->
                                SegmentedListCard(index = idx, count = controller.downloads.size) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(item.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(item.url, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        IconButton(onClick = { controller.deleteDownloadRecord(item.id) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Retirer")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuActionRow(
    icon: ImageVector,
    label: String,
    trailingText: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (trailingText != null) {
            Text(trailingText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

fun linkActionIcon(action: LinkMenuAction): ImageVector = when (action) {
    LinkMenuAction.SNEAK_PEEK -> Icons.Rounded.Preview
    LinkMenuAction.OPEN_NEW_TAB -> Icons.Rounded.OpenInNew
    LinkMenuAction.OPEN_BACKGROUND -> Icons.Rounded.Tab
    LinkMenuAction.OPEN_PRIVATE -> Icons.Rounded.VisibilityOff
    LinkMenuAction.COPY_LINK -> Icons.Rounded.ContentCopy
    LinkMenuAction.SHARE_LINK -> Icons.Rounded.Share
    LinkMenuAction.DOWNLOAD_LINK -> Icons.Rounded.Download
}

fun imageActionIcon(action: ImageMenuAction): ImageVector = when (action) {
    ImageMenuAction.COPY_IMAGE -> Icons.Rounded.ContentCopy
    ImageMenuAction.OPEN_IMAGE -> Icons.Rounded.Image
    ImageMenuAction.DOWNLOAD_IMAGE -> Icons.Rounded.Download
    ImageMenuAction.COPY_IMAGE_URL -> Icons.Rounded.Link
    ImageMenuAction.SHARE_IMAGE -> Icons.Rounded.Share
}

fun mainActionIcon(action: MainMenuAction): ImageVector = when (action) {
    MainMenuAction.HOME -> Icons.Rounded.Home
    MainMenuAction.BOOKMARK_TOGGLE -> Icons.Rounded.BookmarkBorder
    MainMenuAction.RELOAD -> Icons.Rounded.Refresh
    MainMenuAction.COPY_URL -> Icons.Rounded.ContentCopy
    MainMenuAction.FORWARD -> Icons.AutoMirrored.Rounded.ArrowForward
    MainMenuAction.NEW_TAB -> Icons.Rounded.Add
    MainMenuAction.NEW_PRIVATE_TAB -> Icons.Rounded.VisibilityOff
    MainMenuAction.BOOKMARKS -> Icons.Rounded.Bookmark
    MainMenuAction.HISTORY -> Icons.Rounded.History
    MainMenuAction.DOWNLOADS -> Icons.Rounded.Download
    MainMenuAction.EXTENSIONS -> Icons.Rounded.Extension
    MainMenuAction.FIND_IN_PAGE -> Icons.Rounded.FindInPage
    MainMenuAction.DESKTOP_MODE -> Icons.Rounded.DesktopWindows
    MainMenuAction.READER_MODE -> Icons.Rounded.MenuBook
    MainMenuAction.LISTEN_PAGE -> Icons.Rounded.VolumeUp
    MainMenuAction.FORCE_DARK -> Icons.Rounded.DarkMode
    MainMenuAction.SHARE -> Icons.Rounded.Share
    MainMenuAction.SETTINGS -> Icons.Rounded.Settings
}

fun mainActionShortLabel(action: MainMenuAction): String = when (action) {
    MainMenuAction.HOME -> "Accueil"
    MainMenuAction.BOOKMARK_TOGGLE -> "Favori"
    MainMenuAction.RELOAD -> "Actualiser"
    MainMenuAction.COPY_URL -> "Copier"
    MainMenuAction.FORWARD -> "Suivant"
    MainMenuAction.NEW_TAB -> "Nouveau"
    MainMenuAction.NEW_PRIVATE_TAB -> "Privé"
    MainMenuAction.BOOKMARKS -> "Favoris"
    MainMenuAction.HISTORY -> "Historique"
    MainMenuAction.DOWNLOADS -> "Fichiers"
    MainMenuAction.EXTENSIONS -> "Extensions"
    MainMenuAction.FIND_IN_PAGE -> "Chercher"
    MainMenuAction.DESKTOP_MODE -> "PC"
    MainMenuAction.READER_MODE -> "Lecture"
    MainMenuAction.LISTEN_PAGE -> "Écouter"
    MainMenuAction.FORCE_DARK -> "Sombre"
    MainMenuAction.SHARE -> "Partager"
    MainMenuAction.SETTINGS -> "Réglages"
}
