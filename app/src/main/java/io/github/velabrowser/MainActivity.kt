package io.github.velabrowser

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.expressivekit.components.ExpressiveSnackbarCard
import io.github.expressivekit.haptics.ProvideExpressiveHaptics
import io.github.expressivekit.motion.ExpressiveMotionConfig
import io.github.expressivekit.motion.ExpressiveMotionProfile
import io.github.expressivekit.motion.LocalExpressiveMotionConfig
import io.github.expressivekit.motion.rememberSystemReducedMotion
import io.github.expressivekit.theme.ExpressiveColorMode
import io.github.expressivekit.theme.ExpressivePalettes
import io.github.expressivekit.theme.ExpressiveTheme
import io.github.expressivekit.theme.ThemeRevealHost
import io.github.velabrowser.data.MotionPreference
import io.github.velabrowser.engine.BrowserController
import io.github.velabrowser.i18n.LocalVelaStrings
import io.github.velabrowser.i18n.resolveVelaStrings
import java.util.Locale
import io.github.velabrowser.ui.BrowserViewport
import io.github.velabrowser.ui.CustomContextMenuSheet
import io.github.velabrowser.ui.ExtensionsScreen
import io.github.velabrowser.ui.LibrarySheet
import io.github.velabrowser.ui.LibraryTab
import io.github.velabrowser.ui.MainMenuSheet
import io.github.velabrowser.ui.OmniboxOverlay
import io.github.velabrowser.ui.OnboardingScreen
import io.github.velabrowser.ui.PrivacyShieldSheet
import io.github.velabrowser.ui.SettingsScreen
import io.github.velabrowser.ui.SettingsSection
import io.github.velabrowser.ui.SneakPeekSheet
import io.github.velabrowser.ui.TabsGridScreen

private enum class ActiveOverlayScreen {
    NONE,
    OMNIBOX,
    TABS,
    EXTENSIONS,
    SETTINGS,
}

class MainActivity : ComponentActivity() {

    private lateinit var controller: BrowserController
    private var openOmniboxTrigger: (() -> Unit)? = null
    private var openNewTabTrigger: ((Boolean) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        controller = BrowserController(applicationContext)
        controller.syncAppNightMode()
        handleIncomingIntent(intent)

        setContent {
            VelaBrowserApp(
                controller = controller,
                onRegisterShortcutHandlers = { openOmnibox, openNewTab ->
                    openOmniboxTrigger = openOmnibox
                    openNewTabTrigger = openNewTab
                },
            )
        }
    }

    override fun onKeyShortcut(keyCode: Int, event: KeyEvent): Boolean {
        if (event.isCtrlPressed) {
            when (keyCode) {
                KeyEvent.KEYCODE_T -> {
                    openNewTabTrigger?.invoke(false)
                    return true
                }
                KeyEvent.KEYCODE_N -> if (event.isShiftPressed) {
                    openNewTabTrigger?.invoke(true)
                    return true
                }
                KeyEvent.KEYCODE_W -> {
                    controller.closeTab(controller.activeTabId)
                    return true
                }
                KeyEvent.KEYCODE_L -> {
                    openOmniboxTrigger?.invoke()
                    return true
                }
                KeyEvent.KEYCODE_R -> {
                    controller.reloadOrStop()
                    return true
                }
                KeyEvent.KEYCODE_F -> {
                    if (!controller.activeTab.isHome) controller.findInPageActive = true
                    return true
                }
            }
        }
        return super.onKeyShortcut(keyCode, event)
    }

    override fun onResume() {
        super.onResume()
        if (::controller.isInitialized) {
            controller.resumePendingUpdateInstallIfPermitted()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val data = intent?.dataString ?: return
        if (data.startsWith("http://") || data.startsWith("https://")) {
            controller.createNewTab(url = data, isPrivate = false, select = true)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::controller.isInitialized) {
            controller.dispose()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VelaBrowserApp(
    controller: BrowserController,
    onRegisterShortcutHandlers: ((() -> Unit), ((Boolean) -> Unit)) -> Unit,
) {
    val settings = controller.settings
    val systemReduced = rememberSystemReducedMotion()

    val motionConfig = remember(settings.motionPreference, systemReduced) {
        val profile = when (settings.motionPreference) {
            MotionPreference.EXPRESSIVE -> ExpressiveMotionProfile.EXPRESSIVE
            MotionPreference.BALANCED -> ExpressiveMotionProfile.STANDARD
            MotionPreference.CALM -> ExpressiveMotionProfile.LITE
        }
        ExpressiveMotionConfig(profile = profile, systemReducedMotion = systemReduced)
    }
    val motionScheme = remember(motionConfig) { motionConfig.toMotionScheme() }

    var activeScreen by remember { mutableStateOf(ActiveOverlayScreen.NONE) }
    var settingsStartSection by remember { mutableStateOf(SettingsSection.HUB) }
    var showMainMenu by remember { mutableStateOf(false) }
    var showShieldSheet by remember { mutableStateOf(false) }
    var librarySheetTab by remember { mutableStateOf<LibraryTab?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(controller.statusToast) {
        val msg = controller.statusToast ?: return@LaunchedEffect
        val actionLabel = controller.statusToastActionLabel
        val actionCallback = controller.statusToastAction
        controller.consumeToast()
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = actionLabel,
            duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) {
            actionCallback?.invoke()
        }
    }

    fun openNewTab(isPrivate: Boolean) {
        controller.createNewTab(isPrivate = isPrivate, select = true)
        if (controller.settings.openSearchOnNewTab) {
            activeScreen = ActiveOverlayScreen.OMNIBOX
        }
    }

    LaunchedEffect(Unit) {
        onRegisterShortcutHandlers(
            { activeScreen = ActiveOverlayScreen.OMNIBOX },
            { isPriv -> openNewTab(isPriv) },
        )
    }

    BackHandler(enabled = activeScreen != ActiveOverlayScreen.NONE || controller.activeTab.canGoBack || !controller.activeTab.isHome || controller.readerArticle != null || controller.findInPageActive) {
        if (activeScreen != ActiveOverlayScreen.NONE) {
            activeScreen = ActiveOverlayScreen.NONE
        } else {
            controller.goBack()
        }
    }

    val velaStrings = remember(settings.languageCode) { resolveVelaStrings(settings.languageCode) }
    val isRtl = remember(settings.languageCode) {
        val eff = if (settings.languageCode == "system") Locale.getDefault().language.lowercase() else settings.languageCode
        eff.startsWith("ar")
    }
    val isPrivateActive = settings.onboardingCompleted && controller.activeTab.isPrivate
    val activity = LocalContext.current as? ComponentActivity

    // Protect Private tabs from system screenshots & Android Recents preview (FLAG_SECURE)
    DisposableEffect(isPrivateActive) {
        if (isPrivateActive) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    ProvideExpressiveHaptics(enabled = settings.hapticsEnabled) {
        CompositionLocalProvider(
            LocalExpressiveMotionConfig provides motionConfig,
            LocalVelaStrings provides velaStrings,
            LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            // Distinct deep purple-night theme when browsing in Private mode so it's unmistakable!
            ExpressiveTheme(
                colorMode = if (isPrivateActive) ExpressiveColorMode.DARK else settings.colorMode,
                palette = if (isPrivateActive) ExpressivePalettes.Orchid else settings.palette,
                dynamicColor = if (isPrivateActive) false else settings.dynamicColor,
                motionScheme = motionScheme,
            ) {
            ThemeRevealHost(reducedMotion = motionConfig.isCalm) {
                Box(Modifier.fillMaxSize()) {
                    if (!settings.onboardingCompleted) {
                        OnboardingScreen(
                            controller = controller,
                            onFinish = {},
                        )
                    } else {
                        BrowserViewport(
                            controller = controller,
                            onOpenOmnibox = { activeScreen = ActiveOverlayScreen.OMNIBOX },
                            onNewTab = { isPriv -> openNewTab(isPriv) },
                            onOpenTabs = { activeScreen = ActiveOverlayScreen.TABS },
                            onOpenMainMenu = { showMainMenu = true },
                            onOpenShield = { showShieldSheet = true },
                            onOpenExtensions = { activeScreen = ActiveOverlayScreen.EXTENSIONS },
                            onOpenMenuCustomizer = {
                                settingsStartSection = SettingsSection.MENUS
                                activeScreen = ActiveOverlayScreen.SETTINGS
                            },
                            onOpenSettings = {
                                settingsStartSection = SettingsSection.HUB
                                activeScreen = ActiveOverlayScreen.SETTINGS
                            },
                        )

                        AnimatedVisibility(
                            visible = activeScreen == ActiveOverlayScreen.OMNIBOX,
                            enter = fadeIn(tween(80)),
                            exit = fadeOut(tween(80)),
                        ) {
                            OmniboxOverlay(
                                controller = controller,
                                onDismiss = { activeScreen = ActiveOverlayScreen.NONE },
                            )
                        }

                        AnimatedVisibility(
                            visible = activeScreen == ActiveOverlayScreen.TABS,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            TabsGridScreen(
                                controller = controller,
                                onNewTab = { isPriv -> openNewTab(isPriv) },
                                onDismiss = { activeScreen = ActiveOverlayScreen.NONE },
                            )
                        }

                        AnimatedVisibility(
                            visible = activeScreen == ActiveOverlayScreen.EXTENSIONS,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            ExtensionsScreen(
                                controller = controller,
                                onBack = { activeScreen = ActiveOverlayScreen.NONE },
                            )
                        }

                        AnimatedVisibility(
                            visible = activeScreen == ActiveOverlayScreen.SETTINGS,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            SettingsScreen(
                                controller = controller,
                                initialSection = settingsStartSection,
                                onOpenExtensions = { activeScreen = ActiveOverlayScreen.EXTENSIONS },
                                onBack = { activeScreen = ActiveOverlayScreen.NONE },
                            )
                        }

                        if (showMainMenu) {
                            MainMenuSheet(
                                controller = controller,
                                onNewTab = { isPriv -> openNewTab(isPriv) },
                                onOpenBookmarks = { librarySheetTab = LibraryTab.BOOKMARKS },
                                onOpenHistory = { librarySheetTab = LibraryTab.HISTORY },
                                onOpenDownloads = { librarySheetTab = LibraryTab.DOWNLOADS },
                                onOpenExtensions = { activeScreen = ActiveOverlayScreen.EXTENSIONS },
                                onOpenMenuCustomizer = {
                                    settingsStartSection = SettingsSection.MENUS
                                    activeScreen = ActiveOverlayScreen.SETTINGS
                                },
                                onOpenSettings = {
                                    settingsStartSection = SettingsSection.HUB
                                    activeScreen = ActiveOverlayScreen.SETTINGS
                                },
                                onDismiss = { showMainMenu = false },
                            )
                        }

                        if (showShieldSheet) {
                            PrivacyShieldSheet(
                                controller = controller,
                                onDismiss = { showShieldSheet = false },
                            )
                        }

                        librarySheetTab?.let { tab ->
                            LibrarySheet(
                                initialTab = tab,
                                controller = controller,
                                onDismiss = { librarySheetTab = null },
                            )
                        }

                        controller.activeContextMenu?.let { req ->
                            CustomContextMenuSheet(
                                request = req,
                                controller = controller,
                                onCustomizeMenu = {
                                    settingsStartSection = SettingsSection.MENUS
                                    activeScreen = ActiveOverlayScreen.SETTINGS
                                },
                                onDismiss = { controller.activeContextMenu = null },
                            )
                        }

                        controller.sneakPeekUrl?.let { peekUrl ->
                            SneakPeekSheet(
                                initialUrl = peekUrl,
                                controller = controller,
                                onDismiss = { controller.sneakPeekUrl = null },
                            )
                        }

                        controller.availableUpdate?.let { update ->
                            AlertDialog(
                                onDismissRequest = { controller.dismissAvailableUpdate() },
                                title = { Text("${velaStrings.updateAvailableTitle} (${update.tagName})") },
                                text = {
                                    Text(
                                        text = update.releaseNotes.ifBlank { update.title }.take(600),
                                    )
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            val dl = update.apkDownloadUrl
                                            if (dl != null) {
                                                controller.downloadAndInstallUpdateApk(dl)
                                            } else {
                                                controller.createNewTab(url = update.releasePageUrl, select = true)
                                            }
                                            controller.dismissAvailableUpdate()
                                        },
                                    ) { Text(velaStrings.downloadUpdate) }
                                },
                                dismissButton = {
                                    TextButton(onClick = { controller.dismissAvailableUpdate() }) { Text("Plus tard") }
                                },
                            )
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 72.dp),
                    ) { data ->
                        ExpressiveSnackbarCard(data = data)
                    }
                }
            }
        }
        }
    }
}
