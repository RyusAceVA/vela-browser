package io.github.velabrowser.ui

import android.content.MutableContextWrapper
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.expressivekit.components.ExpressiveEdgePosition
import io.github.expressivekit.components.ExpressiveProgressiveEdgeBlur
import io.github.expressivekit.components.ExpressiveSectionHeader
import io.github.expressivekit.components.ExpressiveStateView
import io.github.expressivekit.components.SegmentedListCard
import io.github.expressivekit.components.TonalIconBadge
import io.github.expressivekit.haptics.HapticFeedbackKind
import io.github.expressivekit.haptics.LocalExpressiveHaptics
import io.github.expressivekit.motion.LocalExpressiveMotionConfig
import io.github.expressivekit.motion.MorphingShapeContainer
import io.github.expressivekit.theme.ExpressiveColorMode
import io.github.expressivekit.tokens.ExpressiveShapes
import io.github.expressivekit.tokens.LocalWindowWidthClass
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.velabrowser.data.AddressBarStyle
import io.github.velabrowser.data.BookmarkDisplayStyle
import io.github.velabrowser.data.BookmarkTileSize
import io.github.velabrowser.data.ToolbarDoubleTapAction
import io.github.velabrowser.data.ToolbarPosition
import io.github.velabrowser.data.ToolbarVerticalSwipeAction
import io.github.velabrowser.engine.BrowserController
import io.github.velabrowser.engine.BrowserTab
import io.github.velabrowser.engine.ReaderArticle
import io.github.velabrowser.i18n.LocalVelaStrings
import io.github.velabrowser.privacy.AdBlockEngine

/**
 * Displays a site's cached favicon, or a crisp M3E tonal monogram fallback.
 */
@Composable
fun SiteFavicon(
    favicon: ImageBitmap?,
    url: String?,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    val cs = MaterialTheme.colorScheme
    if (favicon != null) {
        Image(
            bitmap = favicon,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(6.dp)),
        )
    } else {
        val letter = (AdBlockEngine.extractHost(url)?.firstOrNull()?.uppercaseChar() ?: 'V').toString()
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(cs.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = letter,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSecondaryContainer,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BrowserViewport(
    controller: BrowserController,
    onOpenOmnibox: () -> Unit,
    onNewTab: (Boolean) -> Unit,
    onOpenTabs: () -> Unit,
    onOpenMainMenu: () -> Unit,
    onOpenShield: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenMenuCustomizer: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tab = controller.activeTab
    val isWideScreen = LocalWindowWidthClass.current.isWide
    val isTopToolbar = controller.settings.toolbarPosition == ToolbarPosition.TOP
    val isFloating = controller.settings.addressBarStyle == AddressBarStyle.FLOATING_PILL
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    if (isWideScreen) {
        // Adaptive Tablet / ChromeOS / Android Desktop / BookOS layout!
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .navigationBarsPadding(),
        ) {
            DesktopBrowserChrome(
                controller = controller,
                onOpenOmnibox = onOpenOmnibox,
                onNewTab = onNewTab,
                onOpenTabsGrid = onOpenTabs,
                onOpenMainMenu = onOpenMainMenu,
                onOpenShield = onOpenShield,
                onOpenExtensions = onOpenExtensions,
                onOpenSettings = onOpenSettings,
            )

            AnimatedVisibility(
                visible = controller.findInPageActive,
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut(),
            ) {
                FindInPageBar(controller = controller)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                ViewportContent(
                    controller = controller,
                    tab = tab,
                    homeTopExtraPad = 12.dp,
                    homeBottomExtraPad = 24.dp,
                    onOpenOmnibox = onOpenOmnibox,
                    onNewPrivateTab = { onNewTab(true) },
                    onOpenShield = onOpenShield,
                    onOpenExtensions = onOpenExtensions,
                    onOpenMenuCustomizer = onOpenMenuCustomizer,
                    onOpenSettings = onOpenSettings,
                )
            }
        }
        return
    }

    if (isFloating) {
        // Floating Pill mode:
        // Wrapped in Surface so LocalContentColor is ALWAYS cs.onSurface (crisp white in dark mode, never black!).
        // Web pages sit cleanly below the status bar so fixed overlays (Google Search input, headers, menus) NEVER overlap the clock!
        val isDarkUi = MaterialTheme.colorScheme.surface.red < 0.3f
        val isOledMode = controller.settings.colorMode == ExpressiveColorMode.OLED && !tab.isPrivate
        val webTopBarBg = when {
            tab.isHome -> MaterialTheme.colorScheme.surface
            isOledMode -> Color.Black
            isDarkUi -> Color(0xFF1F1F1F)
            else -> Color.White
        }

        Surface(
            modifier = modifier.fillMaxSize(),
            color = webTopBarBg,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val homeTopPad = statusTop + if (isTopToolbar) 78.dp else 10.dp
                val homeBottomPad = navBottom + if (!isTopToolbar) 88.dp else 14.dp

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (!tab.isHome) Modifier.statusBarsPadding().navigationBarsPadding().imePadding() else Modifier)
                        .then(
                            when {
                                !tab.isHome && isTopToolbar -> Modifier.padding(top = 64.dp)
                                !tab.isHome && !isTopToolbar -> Modifier.padding(bottom = 66.dp)
                                else -> Modifier
                            },
                        ),
                ) {
                    ViewportContent(
                        controller = controller,
                        tab = tab,
                        homeTopExtraPad = homeTopPad,
                        homeBottomExtraPad = homeBottomPad,
                        onOpenOmnibox = onOpenOmnibox,
                        onNewPrivateTab = { onNewTab(true) },
                        onOpenShield = onOpenShield,
                        onOpenExtensions = onOpenExtensions,
                        onOpenMenuCustomizer = onOpenMenuCustomizer,
                        onOpenSettings = onOpenSettings,
                    )
                }

                // On Compose Home Page: soft tonal edge fade.
                // On WebView pages: real GPU CSS backdrop-filter progressive blur is rendered inside Chromium!
                if (tab.isHome) {
                    ExpressiveProgressiveEdgeBlur(
                        edge = ExpressiveEdgePosition.TOP,
                        height = statusTop + if (isTopToolbar) 68.dp else 20.dp,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                    if (!isTopToolbar) {
                        ExpressiveProgressiveEdgeBlur(
                            edge = ExpressiveEdgePosition.BOTTOM,
                            height = navBottom + 80.dp,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }

                // Floating Audio Page Reader Bar (when active)
                AnimatedVisibility(
                    visible = controller.audioPlayer.isVisible,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = if (!isTopToolbar) 76.dp else 12.dp),
                ) {
                    AudioPlayerBar(controller = controller)
                }

                // Find in page bar
                AnimatedVisibility(
                    visible = controller.findInPageActive,
                    enter = slideInVertically() + fadeIn(),
                    exit = slideOutVertically() + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = if (isTopToolbar) 74.dp else 8.dp, start = 12.dp, end = 12.dp),
                ) {
                    FindInPageBar(controller = controller)
                }

                // Floating Pill Toolbar
                ExpressiveBrowserToolbar(
                    controller = controller,
                    tab = tab,
                    isTop = isTopToolbar,
                    isFloating = true,
                    onOpenOmnibox = onOpenOmnibox,
                    onNewTab = onNewTab,
                    onOpenTabs = {
                        controller.captureTabPreview()
                        onOpenTabs()
                    },
                    onOpenMainMenu = onOpenMainMenu,
                    onOpenShield = onOpenShield,
                    modifier = Modifier.align(if (isTopToolbar) Alignment.TopCenter else Alignment.BottomCenter),
                )
            }
        }
    } else {
        // Docked mode: classic edge-to-edge bar + Progressive Edge Blur on Home/scroll content
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .statusBarsPadding(),
        ) {
            if (isTopToolbar) {
                ExpressiveBrowserToolbar(
                    controller = controller,
                    tab = tab,
                    isTop = true,
                    isFloating = false,
                    onOpenOmnibox = onOpenOmnibox,
                    onNewTab = onNewTab,
                    onOpenTabs = {
                        controller.captureTabPreview()
                        onOpenTabs()
                    },
                    onOpenMainMenu = onOpenMainMenu,
                    onOpenShield = onOpenShield,
                )
            }

            AnimatedVisibility(
                visible = controller.findInPageActive,
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut(),
            ) {
                FindInPageBar(controller = controller)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                ViewportContent(
                    controller = controller,
                    tab = tab,
                    homeTopExtraPad = 8.dp,
                    homeBottomExtraPad = 24.dp,
                    onOpenOmnibox = onOpenOmnibox,
                    onNewPrivateTab = { onNewTab(true) },
                    onOpenShield = onOpenShield,
                    onOpenExtensions = onOpenExtensions,
                    onOpenMenuCustomizer = onOpenMenuCustomizer,
                    onOpenSettings = onOpenSettings,
                )
                ExpressiveProgressiveEdgeBlur(
                    edge = ExpressiveEdgePosition.TOP,
                    height = 28.dp,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                ExpressiveProgressiveEdgeBlur(
                    edge = ExpressiveEdgePosition.BOTTOM,
                    height = 36.dp,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            if (!isTopToolbar) {
                ExpressiveBrowserToolbar(
                    controller = controller,
                    tab = tab,
                    isTop = false,
                    isFloating = false,
                    onOpenOmnibox = onOpenOmnibox,
                    onNewTab = onNewTab,
                    onOpenTabs = {
                        controller.captureTabPreview()
                        onOpenTabs()
                    },
                    onOpenMainMenu = onOpenMainMenu,
                    onOpenShield = onOpenShield,
                )
            }
        }
    }
}

@Composable
private fun ViewportContent(
    controller: BrowserController,
    tab: BrowserTab,
    homeTopExtraPad: Dp,
    homeBottomExtraPad: Dp,
    onOpenOmnibox: () -> Unit,
    onNewPrivateTab: () -> Unit,
    onOpenShield: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenMenuCustomizer: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val reader = controller.readerArticle
    when {
        reader != null -> {
            ReaderModeView(
                article = reader,
                onClose = { controller.readerArticle = null },
            )
        }

        tab.isHome -> {
            ExpressiveHomePage(
                controller = controller,
                isPrivate = tab.isPrivate,
                topExtraPadding = homeTopExtraPad,
                bottomExtraPadding = homeBottomExtraPad,
                onOpenOmnibox = onOpenOmnibox,
                onNewPrivateTab = onNewPrivateTab,
                onOpenShield = onOpenShield,
                onOpenExtensions = onOpenExtensions,
                onOpenMenuCustomizer = onOpenMenuCustomizer,
                onOpenSettings = onOpenSettings,
            )
        }

        else -> {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                        isFocusable = true
                        isFocusableInTouchMode = true
                    }
                },
                update = { container ->
                    val targetWv = controller.getOrCreateWebView(tab)
                    // Bind real Activity context so Android IME keyboard opens instantaneously on first tap!
                    val mcw = targetWv.context as? MutableContextWrapper
                    if (mcw != null && mcw.baseContext !== container.context) {
                        mcw.baseContext = container.context
                    }
                    if (container.childCount != 1 || container.getChildAt(0) !== targetWv) {
                        (targetWv.parent as? ViewGroup)?.removeView(targetWv)
                        container.removeAllViews()
                        container.addView(targetWv)
                        targetWv.requestFocus()
                    }
                },
                onRelease = { container ->
                    val appCtx = container.context.applicationContext
                    for (i in 0 until container.childCount) {
                        (container.getChildAt(i).context as? MutableContextWrapper)?.baseContext = appCtx
                    }
                    container.removeAllViews()
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ExpressiveBrowserToolbar(
    controller: BrowserController,
    tab: BrowserTab,
    isTop: Boolean,
    isFloating: Boolean,
    onOpenOmnibox: () -> Unit,
    onNewTab: (Boolean) -> Unit,
    onOpenTabs: () -> Unit,
    onOpenMainMenu: () -> Unit,
    onOpenShield: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val str = LocalVelaStrings.current
    val haptics = LocalExpressiveHaptics.current
    val isPrivate = tab.isPrivate
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val favicon = controller.getFaviconFor(tab.url, tab.id)

    val barContainerColor = when {
        isPrivate && isFloating -> cs.tertiaryContainer.copy(alpha = 0.90f)
        isPrivate -> cs.tertiaryContainer.copy(alpha = 0.45f)
        isFloating -> cs.surfaceContainerHigh.copy(alpha = 0.90f)
        else -> cs.surfaceContainer
    }

    val outerMod = modifier
        .fillMaxWidth()
        .then(if (isTop) Modifier.statusBarsPadding() else Modifier.navigationBarsPadding())
        .then(if (isFloating) Modifier.padding(horizontal = 12.dp, vertical = 10.dp) else Modifier)

    fun performVerticalAction(action: ToolbarVerticalSwipeAction) {
        when (action) {
            ToolbarVerticalSwipeAction.OPEN_TABS -> onOpenTabs()
            ToolbarVerticalSwipeAction.NEW_TAB -> onNewTab(tab.isPrivate)
            ToolbarVerticalSwipeAction.GO_HOME -> controller.goHome()
            ToolbarVerticalSwipeAction.RELOAD -> if (!tab.isHome) controller.reloadOrStop()
            ToolbarVerticalSwipeAction.CLOSE_TAB -> controller.closeTab(tab.id)
            ToolbarVerticalSwipeAction.NONE -> Unit
        }
    }

    fun performDoubleTapAction() {
        when (controller.settings.toolbarDoubleTapAction) {
            ToolbarDoubleTapAction.COPY_URL -> if (!tab.isHome) controller.copyToClipboard("URL", tab.url)
            ToolbarDoubleTapAction.RELOAD -> if (!tab.isHome) controller.reloadOrStop()
            ToolbarDoubleTapAction.BOOKMARK -> if (!tab.isHome) controller.toggleBookmarkCurrentPage()
            ToolbarDoubleTapAction.READER_MODE -> if (!tab.isHome) controller.extractReaderMode()
            ToolbarDoubleTapAction.NONE -> Unit
        }
    }

    Surface(
        modifier = outerMod,
        shape = if (isFloating) ExpressiveShapes.Pill else RoundedCornerShape(0.dp),
        color = barContainerColor,
        contentColor = if (isPrivate) cs.onTertiaryContainer else cs.onSurface,
        shadowElevation = if (isFloating) 8.dp else 0.dp,
        border = if (isFloating) BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)) else null,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (tab.isLoading && !isTop && !isFloating) {
                LinearWavyProgressIndicator(
                    progress = { (tab.progress / 100f).coerceIn(0.05f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isFloating) 6.dp else 8.dp, vertical = if (isFloating) 6.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Shield button with live blocked count
                IconButton(
                    onClick = {
                        haptics.perform(HapticFeedbackKind.SELECTION)
                        onOpenShield()
                    },
                    modifier = Modifier.size(38.dp),
                ) {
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
                            contentDescription = "Bouclier confidentialité",
                            tint = if (shieldActive) cs.primary else cs.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Pill URL Bar: 0ms instant tap when double-tap is disabled; long-press copies URL; swipe H/V!
                val doubleTapEnabled = controller.settings.toolbarDoubleTapAction != ToolbarDoubleTapAction.NONE
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(ExpressiveShapes.Pill)
                        .combinedClickable(
                            onClick = {
                                haptics.perform(HapticFeedbackKind.LIGHT)
                                onOpenOmnibox()
                            },
                            onDoubleClick = if (doubleTapEnabled) {
                                {
                                    haptics.perform(HapticFeedbackKind.MEDIUM)
                                    performDoubleTapAction()
                                }
                            } else {
                                null
                            },
                            onLongClick = {
                                if (!tab.isHome) {
                                    haptics.perform(HapticFeedbackKind.MEDIUM)
                                    controller.copyToClipboard("URL", tab.url)
                                }
                            },
                        )
                        .pointerInput(
                            controller.settings.swipeUrlToSwitchTabs,
                            controller.settings.toolbarVerticalSwipeAction,
                            controller.settings.toolbarSwipeDownAction,
                        ) {
                            detectDragGestures(
                                onDragEnd = {
                                    val absX = kotlin.math.abs(dragX)
                                    val absY = kotlin.math.abs(dragY)
                                    if (absX > absY && absX > 65f && controller.settings.swipeUrlToSwitchTabs) {
                                        haptics.perform(HapticFeedbackKind.SELECTION)
                                        controller.switchAdjacentTab(if (dragX > 0f) -1 else 1)
                                    } else if (absY > absX && absY > 50f) {
                                        if (dragY < -50f && controller.settings.toolbarVerticalSwipeAction != ToolbarVerticalSwipeAction.NONE) {
                                            haptics.perform(HapticFeedbackKind.MEDIUM)
                                            performVerticalAction(controller.settings.toolbarVerticalSwipeAction)
                                        } else if (dragY > 50f && controller.settings.toolbarSwipeDownAction != ToolbarVerticalSwipeAction.NONE) {
                                            haptics.perform(HapticFeedbackKind.MEDIUM)
                                            performVerticalAction(controller.settings.toolbarSwipeDownAction)
                                        }
                                    }
                                    dragX = 0f
                                    dragY = 0f
                                },
                                onDragCancel = {
                                    dragX = 0f
                                    dragY = 0f
                                },
                                onDrag = { _, dragAmount ->
                                    dragX += dragAmount.x
                                    dragY += dragAmount.y
                                },
                            )
                        },
                    shape = ExpressiveShapes.Pill,
                    color = if (isPrivate) cs.surface.copy(alpha = 0.55f) else cs.surfaceContainerHighest,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!tab.isHome && favicon != null) {
                            SiteFavicon(favicon = favicon, url = tab.url, size = 18.dp)
                        } else {
                            Icon(
                                imageVector = when {
                                    isPrivate -> Icons.Rounded.VisibilityOff
                                    tab.url.startsWith("https://") -> Icons.Rounded.Lock
                                    tab.isHome -> Icons.Rounded.Search
                                    else -> Icons.Rounded.Public
                                },
                                contentDescription = null,
                                tint = if (isPrivate) cs.tertiary else cs.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        val str = LocalVelaStrings.current
                        Text(
                            text = when {
                                tab.isHome -> str.searchOrUrl
                                else -> AdBlockEngine.extractHost(tab.url) ?: tab.url
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (tab.isHome) cs.onSurfaceVariant else cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (!tab.isHome) {
                            Icon(
                                imageVector = if (tab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                contentDescription = if (tab.isLoading) "Arrêter" else "Actualiser",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable {
                                        haptics.perform(HapticFeedbackKind.LIGHT)
                                        controller.reloadOrStop()
                                    },
                            )
                        }
                    }
                }

                // 1-Tap New Tab button (opens search + keyboard directly!)
                IconButton(
                    onClick = {
                        haptics.perform(HapticFeedbackKind.SELECTION)
                        onNewTab(tab.isPrivate)
                    },
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Nouvel onglet",
                        tint = if (isPrivate) cs.onTertiaryContainer else cs.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }

                // Tab count button (tap: visual grid, long-press: new private tab!)
                Surface(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .combinedClickable(
                            onClick = {
                                haptics.perform(HapticFeedbackKind.SELECTION)
                                onOpenTabs()
                            },
                            onLongClick = {
                                haptics.perform(HapticFeedbackKind.MEDIUM)
                                onNewTab(true)
                            },
                        ),
                    shape = RoundedCornerShape(11.dp),
                    color = if (isPrivate) cs.tertiary else cs.secondaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${controller.tabs.size}",
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = if (isPrivate) cs.onTertiary else cs.onSecondaryContainer,
                        )
                    }
                }

                IconButton(
                    onClick = {
                        haptics.perform(HapticFeedbackKind.LIGHT)
                        onOpenMainMenu()
                    },
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Menu",
                        tint = if (isPrivate) cs.onTertiaryContainer else cs.onSurface,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }

            if (tab.isLoading && (isTop || isFloating)) {
                LinearWavyProgressIndicator(
                    progress = { (tab.progress / 100f).coerceIn(0.05f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isFloating) 20.dp else 0.dp)
                        .height(3.dp),
                )
            }
        }
    }
}

/**
 * Redesigned Vela Home Page: refined editorial M3E identity, zero horizontal scroll
 * (2x2 quick actions grid), clickable privacy status pill, and favicons on bookmarks.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveHomePage(
    controller: BrowserController,
    isPrivate: Boolean,
    topExtraPadding: Dp,
    bottomExtraPadding: Dp,
    onOpenOmnibox: () -> Unit,
    onNewPrivateTab: () -> Unit,
    onOpenShield: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenMenuCustomizer: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val str = LocalVelaStrings.current
    val haptics = LocalExpressiveHaptics.current
    val motion = LocalExpressiveMotionConfig.current
    val scope = rememberCoroutineScope()
    val totalBlocked = controller.settings.totalBlockedAds + controller.settings.totalBlockedTrackers
    val enabledExtCount = controller.extensions.count { it.enabled }

    val homeShapes = remember(isPrivate) {
        if (isPrivate) {
            listOf(MaterialShapes.Sunny, MaterialShapes.Gem, MaterialShapes.Cookie12Sided)
        } else {
            listOf(
                MaterialShapes.Cookie9Sided,
                MaterialShapes.Clover4Leaf,
                MaterialShapes.Sunny,
                MaterialShapes.Flower,
                MaterialShapes.SoftBurst,
            )
        }
    }
    var activeShapeIdx by remember(isPrivate) { mutableIntStateOf(0) }
    val tapScale = remember { Animatable(1f) }
    val fastSpring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    LaunchedEffect(isPrivate, motion.isCalm) {
        if (motion.isCalm) return@LaunchedEffect
        while (true) {
            delay(2600L)
            activeShapeIdx = (activeShapeIdx + 1) % homeShapes.size
        }
    }

    val floatOffsetY: Float
    val gentleRotation: Float
    if (motion.isCalm) {
        floatOffsetY = 0f
        gentleRotation = 0f
    } else {
        val infinite = rememberInfiniteTransition(label = "vela-emblem-float")
        floatOffsetY = infinite.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "vela-float-y",
        ).value
        gentleRotation = infinite.animateFloat(
            initialValue = -7f,
            targetValue = 7f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "vela-rot",
        ).value
    }

    val isWide = LocalWindowWidthClass.current.isWide
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isWide) Modifier.widthIn(max = 840.dp) else Modifier),
            contentPadding = PaddingValues(
                top = topExtraPadding + 28.dp,
                bottom = bottomExtraPadding + 28.dp,
                start = 18.dp,
                end = 18.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
        // Editorial Vela Identity Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MorphingShapeContainer(
                    shapes = homeShapes,
                    activeIndex = activeShapeIdx,
                    size = 74.dp,
                    containerColor = if (isPrivate) cs.tertiaryContainer else cs.primaryContainer,
                    modifier = Modifier
                        .graphicsLayer {
                            translationY = floatOffsetY
                            rotationZ = gentleRotation
                            scaleX = tapScale.value
                            scaleY = tapScale.value
                        }
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                        ) {
                            haptics.perform(HapticFeedbackKind.SELECTION)
                            activeShapeIdx = (activeShapeIdx + 1) % homeShapes.size
                            scope.launch {
                                tapScale.snapTo(0.86f)
                                tapScale.animateTo(1f, fastSpring)
                            }
                        },
                ) {
                    Icon(
                        imageVector = if (isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = if (isPrivate) cs.onTertiaryContainer else cs.onPrimaryContainer,
                        modifier = Modifier
                            .size(32.dp)
                            .graphicsLayer { rotationZ = -gentleRotation * 0.6f },
                    )
                }

                Text(
                    text = if (isPrivate) "Vela Privé" else "Vela",
                    style = MaterialTheme.typography.displaySmallEmphasized,
                    color = cs.onSurface,
                )

                // Subtle clickable privacy badge
                Surface(
                    onClick = {
                        haptics.perform(HapticFeedbackKind.SELECTION)
                        onOpenShield()
                    },
                    shape = ExpressiveShapes.Pill,
                    color = if (isPrivate) cs.tertiaryContainer.copy(alpha = 0.6f) else cs.surfaceContainerHigh,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (isPrivate) cs.tertiary else cs.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (isPrivate) {
                                str.privateSessionNote
                            } else {
                                "$totalBlocked ${str.blockedZeroTelemetry}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Fixed 2x2 Quick Actions Grid — ZERO horizontal scrolling! (Single unique address bar — no duplicate search bar)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HomeQuickTile(
                        icon = Icons.Rounded.VisibilityOff,
                        title = str.privateTab,
                        subtitle = str.privateTabSubtitle,
                        accent = cs.tertiary,
                        onClick = onNewPrivateTab,
                        modifier = Modifier.weight(1f),
                    )
                    HomeQuickTile(
                        icon = Icons.Rounded.Extension,
                        title = str.extensions,
                        subtitle = "$enabledExtCount ${str.extensionsActiveFormat}",
                        accent = cs.primary,
                        onClick = onOpenExtensions,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HomeQuickTile(
                        icon = Icons.Rounded.Tune,
                        title = str.menus,
                        subtitle = str.menusSubtitle,
                        accent = cs.secondary,
                        onClick = onOpenMenuCustomizer,
                        modifier = Modifier.weight(1f),
                    )
                    HomeQuickTile(
                        icon = Icons.Rounded.Settings,
                        title = str.settings,
                        subtitle = str.settingsSubtitle,
                        accent = cs.primary,
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Bookmarks section with customizable display style & tile size
        item {
            ExpressiveSectionHeader(
                title = str.bookmarks,
                subtitle = if (controller.bookmarks.isEmpty()) null else "${controller.bookmarks.size}",
                modifier = Modifier.padding(horizontal = 0.dp),
            )
        }

        if (controller.bookmarks.isEmpty()) {
            item {
                ExpressiveStateView(
                    icon = Icons.Rounded.BookmarkBorder,
                    title = str.noBookmarksTitle,
                    description = str.noBookmarksDesc,
                )
            }
        } else if (controller.settings.bookmarkDisplayStyle == BookmarkDisplayStyle.LIST_FULL) {
            itemsIndexed(controller.bookmarks, key = { _, b -> b.id }) { index, item ->
                val iconSize = when (controller.settings.bookmarkTileSize) {
                    BookmarkTileSize.SMALL -> 26.dp
                    BookmarkTileSize.MEDIUM -> 34.dp
                    BookmarkTileSize.LARGE -> 42.dp
                }
                SegmentedListCard(
                    index = index,
                    count = controller.bookmarks.size,
                    onClick = { controller.navigate(item.url) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SiteFavicon(
                            favicon = controller.getFaviconFor(item.url),
                            url = item.url,
                            size = iconSize,
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = AdBlockEngine.extractHost(item.url) ?: item.url,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { controller.deleteBookmark(item.id) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Supprimer", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        } else {
            // Grid layout (Icon Only / Icon + Title / Icon + URL) with Small / Medium / Large tiles
            val columns = when (controller.settings.bookmarkTileSize) {
                BookmarkTileSize.SMALL -> 5
                BookmarkTileSize.MEDIUM -> 4
                BookmarkTileSize.LARGE -> 3
            }
            val iconSize = when (controller.settings.bookmarkTileSize) {
                BookmarkTileSize.SMALL -> 28.dp
                BookmarkTileSize.MEDIUM -> 36.dp
                BookmarkTileSize.LARGE -> 46.dp
            }
            val style = controller.settings.bookmarkDisplayStyle
            val rows = controller.bookmarks.chunked(columns)
            itemsIndexed(rows) { _, rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { item ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(ExpressiveShapes.HeroCard)
                                .combinedClickable(
                                    onClick = {
                                        haptics.perform(HapticFeedbackKind.SELECTION)
                                        controller.navigate(item.url)
                                    },
                                    onLongClick = {
                                        haptics.perform(HapticFeedbackKind.MEDIUM)
                                        controller.deleteBookmark(item.id)
                                        controller.notify("Favori supprimé")
                                    },
                                ),
                            shape = ExpressiveShapes.HeroCard,
                            color = cs.surfaceContainerHigh,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SiteFavicon(
                                    favicon = controller.getFaviconFor(item.url),
                                    url = item.url,
                                    size = iconSize,
                                )
                                if (style != BookmarkDisplayStyle.ICON_ONLY) {
                                    Text(
                                        text = if (style == BookmarkDisplayStyle.ICON_URL) {
                                            AdBlockEngine.extractHost(item.url) ?: item.url
                                        } else {
                                            item.title
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeQuickTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalExpressiveHaptics.current
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = {
            haptics.perform(HapticFeedbackKind.SELECTION)
            onClick()
        },
        modifier = modifier,
        shape = ExpressiveShapes.HeroCard,
        color = cs.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TonalIconBadge(icon = icon, accentColor = accent, size = 38.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OmniboxOverlay(
    controller: BrowserController,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val str = LocalVelaStrings.current
    val haptics = LocalExpressiveHaptics.current
    val currentTab = controller.activeTab
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val clipboardUrl = remember { controller.getClipboardUrl() }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    val matchingBookmarks = remember(query, controller.bookmarks) {
        if (query.isBlank()) controller.bookmarks.take(4)
        else controller.bookmarks.filter {
            it.title.contains(query, true) || it.url.contains(query, true)
        }.take(5)
    }
    val matchingHistory = remember(query, controller.history) {
        if (query.isBlank()) controller.history.take(5)
        else controller.history.filter {
            it.title.contains(query, true) || it.url.contains(query, true)
        }.take(6)
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        color = cs.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalIconButton(
                    onClick = onDismiss,
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Fermer")
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = ExpressiveShapes.Pill,
                    color = cs.surfaceContainerHighest,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface),
                            cursorBrush = SolidColor(cs.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    controller.navigate(query)
                                    onDismiss()
                                },
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester),
                            decorationBox = { inner ->
                                if (query.isEmpty()) {
                                    Text(
                                        "URL ou recherche (${controller.settings.searchEngine.label})",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                                inner()
                            },
                        )
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Effacer", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                FilledTonalIconButton(
                    onClick = {
                        controller.navigate(query)
                        onDismiss()
                    },
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Aller")
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // 1-Tap Current URL Copy / Share / Edit Card!
                if (!currentTab.isHome) {
                    item {
                        Surface(
                            shape = ExpressiveShapes.HeroCard,
                            color = cs.primaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SiteFavicon(
                                    favicon = controller.getFaviconFor(currentTab.url, currentTab.id),
                                    url = currentTab.url,
                                    size = 30.dp,
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = currentTab.title,
                                        style = MaterialTheme.typography.titleSmallEmphasized,
                                        color = cs.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = currentTab.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onPrimaryContainer.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics.perform(HapticFeedbackKind.MEDIUM)
                                        controller.copyToClipboard("URL", currentTab.url)
                                        onDismiss()
                                    },
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copier l'URL", tint = cs.onPrimaryContainer)
                                }
                                IconButton(
                                    onClick = {
                                        haptics.perform(HapticFeedbackKind.LIGHT)
                                        controller.shareText(currentTab.url, currentTab.title)
                                        onDismiss()
                                    },
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Partager", tint = cs.onPrimaryContainer)
                                }
                                IconButton(
                                    onClick = {
                                        haptics.perform(HapticFeedbackKind.LIGHT)
                                        query = currentTab.url
                                    },
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Modifier l'URL", tint = cs.onPrimaryContainer)
                                }
                            }
                        }
                    }
                }

                if (clipboardUrl != null) {
                    item {
                        Surface(
                            onClick = {
                                controller.navigate(clipboardUrl)
                                onDismiss()
                            },
                            shape = ExpressiveShapes.Card,
                            color = cs.secondaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = cs.onSecondaryContainer)
                                Column(Modifier.weight(1f)) {
                                    Text("Lien copié", style = MaterialTheme.typography.labelMediumEmphasized, color = cs.onSecondaryContainer)
                                    Text(clipboardUrl, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = cs.onSecondaryContainer)
                                }
                            }
                        }
                    }
                }

                if (matchingBookmarks.isNotEmpty()) {
                    item {
                        Text(
                            "Favoris",
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = cs.primary,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                        )
                    }
                    itemsIndexed(matchingBookmarks) { idx, b ->
                        SegmentedListCard(
                            index = idx,
                            count = matchingBookmarks.size,
                            onClick = {
                                controller.navigate(b.url)
                                onDismiss()
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SiteFavicon(favicon = controller.getFaviconFor(b.url), url = b.url, size = 28.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(b.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(b.url, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                if (matchingHistory.isNotEmpty()) {
                    item {
                        Text(
                            "Historique local",
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                        )
                    }
                    itemsIndexed(matchingHistory) { idx, h ->
                        SegmentedListCard(
                            index = idx,
                            count = matchingHistory.size,
                            onClick = {
                                controller.navigate(h.url)
                                onDismiss()
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SiteFavicon(favicon = controller.getFaviconFor(h.url), url = h.url, size = 28.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(h.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(h.url, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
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
fun AudioPlayerBar(controller: BrowserController) {
    val cs = MaterialTheme.colorScheme
    val player = controller.audioPlayer
    val haptics = LocalExpressiveHaptics.current

    Surface(
        shape = ExpressiveShapes.HeroCard,
        color = cs.primaryContainer,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.VolumeUp,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(20.dp),
            )
            Column(Modifier.weight(1f).padding(horizontal = 6.dp)) {
                Text(
                    text = player.pageTitle.ifBlank { "Lecture audio" },
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = cs.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${player.currentIndex + 1} / ${player.totalParagraphs} · ${player.speed}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onPrimaryContainer.copy(alpha = 0.8f),
                )
            }
            IconButton(
                onClick = {
                    haptics.perform(HapticFeedbackKind.LIGHT)
                    player.previousParagraph()
                },
                modifier = Modifier.size(34.dp),
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Précédent", tint = cs.onPrimaryContainer)
            }
            FilledTonalIconButton(
                onClick = {
                    haptics.perform(HapticFeedbackKind.SELECTION)
                    player.togglePlayPause()
                },
                modifier = Modifier.size(38.dp),
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    imageVector = if (player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (player.isPlaying) "Pause" else "Lire",
                )
            }
            IconButton(
                onClick = {
                    haptics.perform(HapticFeedbackKind.LIGHT)
                    player.nextParagraph()
                },
                modifier = Modifier.size(34.dp),
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Suivant", tint = cs.onPrimaryContainer)
            }
            Surface(
                onClick = {
                    haptics.perform(HapticFeedbackKind.SELECTION)
                    player.cycleSpeed()
                },
                shape = ExpressiveShapes.Pill,
                color = cs.surface.copy(alpha = 0.55f),
            ) {
                Text(
                    text = "${player.speed}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            IconButton(
                onClick = {
                    haptics.perform(HapticFeedbackKind.LIGHT)
                    player.stopAndHide()
                },
                modifier = Modifier.size(32.dp),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Fermer le lecteur", tint = cs.onPrimaryContainer, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun FindInPageBar(controller: BrowserController) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surfaceContainerHigh,
        shape = ExpressiveShapes.Card,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            BasicTextField(
                value = controller.findQuery,
                onValueChange = { controller.updateFindQuery(it) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface),
                cursorBrush = SolidColor(cs.primary),
                modifier = Modifier
                    .weight(1f)
                    .clip(ExpressiveShapes.Pill)
                    .background(cs.surfaceContainerHighest)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                decorationBox = { inner ->
                    if (controller.findQuery.isEmpty()) {
                        Text("Rechercher dans la page…", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    }
                    inner()
                },
            )
            Text(
                text = "${controller.findCurrentMatch}/${controller.findTotalMatches}",
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
            )
            IconButton(onClick = { controller.findNext(false) }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Précédent")
            }
            IconButton(onClick = { controller.findNext(true) }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Suivant")
            }
            IconButton(onClick = { controller.closeFindInPage() }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Fermer")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReaderModeView(
    article: ReaderArticle,
    onClose: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var fontSizeSp by remember { mutableFloatStateOf(18f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(shape = ExpressiveShapes.Pill, color = cs.secondaryContainer) {
                    Text(
                        "Mode lecture",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = cs.onSecondaryContainer,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledTonalIconButton(onClick = { fontSizeSp = (fontSizeSp - 2f).coerceAtLeast(14f) }) {
                        Text("A-", style = MaterialTheme.typography.labelMediumEmphasized)
                    }
                    FilledTonalIconButton(onClick = { fontSizeSp = (fontSizeSp + 2f).coerceAtMost(26f) }) {
                        Text("A+", style = MaterialTheme.typography.labelMediumEmphasized)
                    }
                    FilledTonalIconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Quitter le mode lecture")
                    }
                }
            }

            Text(
                text = article.title,
                style = MaterialTheme.typography.headlineMediumEmphasized,
                color = cs.onSurface,
            )
            Text(
                text = AdBlockEngine.extractHost(article.url) ?: article.url,
                style = MaterialTheme.typography.labelMedium,
                color = cs.primary,
            )
            article.paragraphs.forEach { para ->
                Text(
                    text = para,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.55f).sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = cs.onSurface,
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}
