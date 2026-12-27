package io.github.velabrowser.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.expressivekit.components.ExpressiveCtaButton
import io.github.expressivekit.components.ExpressiveEdgePosition
import io.github.expressivekit.components.ExpressiveProgressiveEdgeBlur
import io.github.expressivekit.components.ExpressiveSectionHeader
import io.github.expressivekit.components.ExpressiveToggleChoice
import io.github.expressivekit.components.SegmentedListCard
import io.github.expressivekit.components.TonalIconBadge
import io.github.expressivekit.haptics.HapticFeedbackKind
import io.github.expressivekit.haptics.LocalExpressiveHaptics
import io.github.expressivekit.theme.ExpressiveColorMode
import io.github.expressivekit.theme.ExpressivePalettes
import io.github.expressivekit.theme.LocalThemeReveal
import io.github.expressivekit.theme.trackRevealOrigin
import io.github.expressivekit.tokens.ExpressiveShapes
import io.github.velabrowser.data.AddressBarStyle
import io.github.velabrowser.data.BookmarkDisplayStyle
import io.github.velabrowser.data.BookmarkTileSize
import io.github.velabrowser.data.BrowserSettings
import io.github.velabrowser.data.ImageMenuAction
import io.github.velabrowser.data.LinkMenuAction
import io.github.velabrowser.data.MainMenuAction
import io.github.velabrowser.data.MenuItemEntry
import io.github.velabrowser.data.MotionPreference
import io.github.velabrowser.data.SearchEngine
import io.github.velabrowser.data.ToolbarDoubleTapAction
import io.github.velabrowser.data.ToolbarPosition
import io.github.velabrowser.data.ToolbarVerticalSwipeAction
import io.github.velabrowser.engine.BrowserController
import io.github.velabrowser.i18n.AppLanguage
import io.github.velabrowser.i18n.LocalVelaStrings
import io.github.velabrowser.privacy.AdBlockEngine

enum class SettingsSection {
    HUB,
    APPEARANCE,
    MENUS,
    GESTURES_SEARCH,
    PRIVACY,
    SYSTEM,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    controller: BrowserController,
    initialSection: SettingsSection = SettingsSection.HUB,
    onOpenExtensions: () -> Unit,
    onBack: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val str = LocalVelaStrings.current
    val haptics = LocalExpressiveHaptics.current
    var currentPage by rememberSaveable { mutableStateOf(initialSection) }
    var isReorderingMenu by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showCustomBlocklistDialog by remember { mutableStateOf(false) }
    val s = controller.settings

    val headerTitle = when (currentPage) {
        SettingsSection.HUB -> str.settings
        SettingsSection.APPEARANCE -> str.appearanceAndBar
        SettingsSection.MENUS -> str.menusAndShortcuts
        SettingsSection.GESTURES_SEARCH -> str.gesturesAndSearch
        SettingsSection.PRIVACY -> str.privacyAndShield
        SettingsSection.SYSTEM -> str.extensionsAndSystem
    }
    val headerSubtitle = when (currentPage) {
        SettingsSection.HUB -> str.settingsTagline
        SettingsSection.APPEARANCE -> str.appearanceSubtitle
        SettingsSection.MENUS -> str.menusHubSubtitle
        SettingsSection.GESTURES_SEARCH -> str.gesturesSubtitle
        SettingsSection.PRIVACY -> "${s.totalBlockedAds + s.totalBlockedTrackers} ${str.blockedCountSuffix}"
        SettingsSection.SYSTEM -> "v${io.github.velabrowser.BuildConfig.VERSION_NAME} · ${AppLanguage.fromCode(s.languageCode).nativeLabel}"
    }

    fun navigateBack() {
        haptics.perform(HapticFeedbackKind.LIGHT)
        if (currentPage != SettingsSection.HUB && initialSection == SettingsSection.HUB) {
            currentPage = SettingsSection.HUB
        } else {
            onBack()
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = cs.surface) {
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
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FilledTonalIconButton(onClick = { navigateBack() }, shapes = IconButtonDefaults.shapes()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                }
                Column(Modifier.weight(1f)) {
                    Text(headerTitle, style = MaterialTheme.typography.headlineSmallEmphasized)
                    Text(headerSubtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }

            Box(Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = currentPage,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "settings-page",
                ) { page ->
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        userScrollEnabled = !isReorderingMenu,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        when (page) {
                            SettingsSection.HUB -> {
                                item {
                                    val categories = listOf(
                                        Triple(
                                            SettingsSection.APPEARANCE,
                                            Icons.Rounded.Palette,
                                            str.appearanceAndBar to str.appearanceSubtitle,
                                        ),
                                        Triple(
                                            SettingsSection.MENUS,
                                            Icons.Rounded.Tune,
                                            str.menusAndShortcuts to str.menusHubSubtitle,
                                        ),
                                        Triple(
                                            SettingsSection.GESTURES_SEARCH,
                                            Icons.Rounded.Gesture,
                                            str.gesturesAndSearch to "${s.searchEngine.label} · ${str.gesturesSubtitle}",
                                        ),
                                        Triple(
                                            SettingsSection.PRIVACY,
                                            Icons.Rounded.Security,
                                            str.privacyAndShield to "${s.totalBlockedAds + s.totalBlockedTrackers} ${str.blockedCountSuffix}",
                                        ),
                                        Triple(
                                            SettingsSection.SYSTEM,
                                            Icons.Rounded.Extension,
                                            str.extensionsAndSystem to "${AppLanguage.fromCode(s.languageCode).nativeLabel} · v${io.github.velabrowser.BuildConfig.VERSION_NAME}",
                                        ),
                                    )
                                    Column {
                                        categories.forEachIndexed { idx, (dest, icon, copy) ->
                                            SegmentedListCard(
                                                index = idx,
                                                count = categories.size,
                                                onClick = { currentPage = dest },
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 16.dp, vertical = 15.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                ) {
                                                    TonalIconBadge(icon = icon, accentColor = cs.primary, size = 42.dp)
                                                    Column(Modifier.weight(1f)) {
                                                        Text(copy.first, style = MaterialTheme.typography.titleMediumEmphasized)
                                                        Text(
                                                            copy.second,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = cs.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                    Icon(
                                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                        contentDescription = null,
                                                        tint = cs.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            SettingsSection.APPEARANCE -> {
                                item { AppearancePageContent(controller = controller) }
                            }

                            SettingsSection.MENUS -> {
                                item {
                                    MenuCustomizerBlock(
                                        controller = controller,
                                        onDraggingChange = { isReorderingMenu = it },
                                    )
                                }
                            }

                            SettingsSection.GESTURES_SEARCH -> {
                                item { GesturesAndSearchPageContent(controller = controller) }
                            }

                            SettingsSection.PRIVACY -> {
                                item {
                                    PrivacyPageContent(
                                        controller = controller,
                                        onOpenCustomBlocklist = { showCustomBlocklistDialog = true },
                                    )
                                }
                            }

                            SettingsSection.SYSTEM -> {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        SegmentedListCard(
                                            index = 0,
                                            count = 3,
                                            onClick = onOpenExtensions,
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 15.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            ) {
                                                TonalIconBadge(icon = Icons.Rounded.Extension, accentColor = cs.primary)
                                                Column(Modifier.weight(1f)) {
                                                    Text(str.extensions, style = MaterialTheme.typography.titleSmallEmphasized)
                                                    Text(
                                                        "${controller.extensions.count { it.enabled }} ${str.extensionsActiveFormat} · .zip / .crx / .user.js",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = cs.onSurfaceVariant,
                                                    )
                                                }
                                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                                            }
                                        }
                                        SegmentedListCard(
                                            index = 1,
                                            count = 3,
                                            onClick = { controller.checkForUpdates(userInitiated = true) },
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 15.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            ) {
                                                TonalIconBadge(icon = Icons.Rounded.SystemUpdate, accentColor = cs.primary)
                                                Column(Modifier.weight(1f)) {
                                                    Text(str.checkForUpdates, style = MaterialTheme.typography.titleSmallEmphasized)
                                                    Text(
                                                        if (controller.checkingForUpdates) "GitHub Releases…" else "v${io.github.velabrowser.BuildConfig.VERSION_NAME} · github.com/RyusAceVA/vela-browser",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = cs.onSurfaceVariant,
                                                    )
                                                }
                                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                                            }
                                        }
                                        SegmentedListCard(
                                            index = 2,
                                            count = 3,
                                            onClick = {
                                                controller.updateSettings { it.copy(onboardingCompleted = false) }
                                                onBack()
                                            },
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 15.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            ) {
                                                TonalIconBadge(icon = Icons.Rounded.Palette, accentColor = cs.secondary)
                                                Column(Modifier.weight(1f)) {
                                                    Text("Revoir la présentation de bienvenue", style = MaterialTheme.typography.titleSmallEmphasized)
                                                    Text(
                                                        "Relancer l'assistant de premier démarrage",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = cs.onSurfaceVariant,
                                                    )
                                                }
                                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                                            }
                                        }

                                        ExpressiveSectionHeader(
                                            title = str.language,
                                            subtitle = AppLanguage.fromCode(s.languageCode).nativeLabel,
                                            modifier = Modifier.padding(horizontal = 0.dp),
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            AppLanguage.entries.chunked(2).forEach { pair ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    pair.forEach { lang ->
                                                        ExpressiveToggleChoice(
                                                            checked = s.languageCode == lang.code,
                                                            label = lang.nativeLabel,
                                                            onCheckedChange = {
                                                                controller.updateSettings { it.copy(languageCode = lang.code) }
                                                            },
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(Modifier.height(6.dp))
                                        ExpressiveCtaButton(
                                            text = "Réinitialisation globale de Vela",
                                            icon = Icons.Rounded.RestartAlt,
                                            onClick = { showResetConfirm = true },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }

                        item { Spacer(Modifier.height(24.dp)) }
                    }
                }

                ExpressiveProgressiveEdgeBlur(
                    edge = ExpressiveEdgePosition.TOP,
                    height = 20.dp,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                ExpressiveProgressiveEdgeBlur(
                    edge = ExpressiveEdgePosition.BOTTOM,
                    height = 32.dp,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Réinitialiser Vela ?") },
            text = {
                Text("Cette action remettra à zéro le thème, les menus personnalisés, les favoris, l'historique, les cookies et les extensions installées.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        controller.resetEverything()
                        onBack()
                    },
                ) { Text("Réinitialiser") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Annuler") }
            },
        )
    }

    if (showCustomBlocklistDialog) {
        var domainsText by remember { mutableStateOf(s.customBlockDomains.joinToString("\n")) }
        AlertDialog(
            onDismissRequest = { showCustomBlocklistDialog = false },
            title = { Text("Domaines bloqués personnalisés") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Collez des domaines (un par ligne) ou des règles style EasyList (||domaine.com^) ou hosts (0.0.0.0 domaine.com).",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = domainsText,
                        onValueChange = { domainsText = it },
                        minLines = 6,
                        maxLines = 12,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = AdBlockEngine.parseCustomFilterList(domainsText)
                        controller.updateSettings { it.copy(customBlockDomains = parsed) }
                        controller.notify("${parsed.size} domaines personnalisés enregistrés")
                        showCustomBlocklistDialog = false
                    },
                ) { Text("Enregistrer") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomBlocklistDialog = false }) { Text("Annuler") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppearancePageContent(controller: BrowserController) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalExpressiveHaptics.current
    val themeReveal = LocalThemeReveal.current
    val s = controller.settings

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ExpressiveSectionHeader(
            title = "Mode d'affichage",
            modifier = Modifier.padding(horizontal = 0.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ExpressiveColorMode.entries.chunked(3).forEach { rowModes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowModes.forEach { mode ->
                        val origin = remember { mutableStateOf(Offset.Zero) }
                        ExpressiveToggleChoice(
                            checked = s.colorMode == mode,
                            label = when (mode) {
                                ExpressiveColorMode.SYSTEM -> "Système"
                                ExpressiveColorMode.LIGHT -> "Clair"
                                ExpressiveColorMode.DARK -> "Sombre"
                                ExpressiveColorMode.DUSK -> "Crépuscule"
                                ExpressiveColorMode.OLED -> "OLED"
                            },
                            onCheckedChange = {
                                val apply = { controller.updateSettings { it.copy(colorMode = mode) } }
                                if (themeReveal != null) themeReveal.trigger(origin.value, apply) else apply()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .trackRevealOrigin(origin),
                        )
                    }
                }
            }
        }

        ExpressiveSectionHeader(
            title = "Couleurs",
            subtitle = if (s.dynamicColor) "Material You actif — touchez une palette pour basculer" else "6 palettes OKLCH",
            modifier = Modifier.padding(horizontal = 0.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ExpressivePalettes.All.forEach { pal ->
                val selected = !s.dynamicColor && s.paletteId == pal.id
                val origin = remember { mutableStateOf(Offset.Zero) }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .trackRevealOrigin(origin)
                        .clickable {
                            haptics.perform(HapticFeedbackKind.SELECTION)
                            val apply = { controller.updateSettings { it.copy(paletteId = pal.id, dynamicColor = false) } }
                            if (themeReveal != null) themeReveal.trigger(origin.value, apply) else apply()
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(pal.light.primary)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) cs.onSurface else cs.outlineVariant,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = cs.surface, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(pal.name, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Column {
            SettingSwitchCard(
                index = 0,
                count = 6,
                title = "Couleur dynamique (Material You)",
                subtitle = "Suit les couleurs de votre fond d'écran",
                checked = s.dynamicColor,
                onCheckedChange = { v -> controller.updateSettings { it.copy(dynamicColor = v) } },
            )
            SegmentedListCard(index = 1, count = 6) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Style de la barre d'adresse", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AddressBarStyle.entries.forEach { style ->
                            ExpressiveToggleChoice(
                                checked = s.addressBarStyle == style,
                                label = style.label,
                                onCheckedChange = { controller.updateSettings { it.copy(addressBarStyle = style) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            SegmentedListCard(index = 2, count = 6) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Position de la barre d'adresse", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ToolbarPosition.entries.forEach { pos ->
                            ExpressiveToggleChoice(
                                checked = s.toolbarPosition == pos,
                                label = pos.label,
                                onCheckedChange = { controller.updateSettings { it.copy(toolbarPosition = pos) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            SegmentedListCard(index = 3, count = 6) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Animations M3E", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MotionPreference.entries.forEach { pref ->
                            ExpressiveToggleChoice(
                                checked = s.motionPreference == pref,
                                label = pref.label,
                                onCheckedChange = { controller.updateSettings { it.copy(motionPreference = pref) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            SettingSwitchCard(
                index = 4,
                count = 6,
                title = "Mode sombre forcé sur les sites web",
                subtitle = "Assombrit automatiquement les pages claires",
                checked = s.forceDarkWebPages,
                onCheckedChange = { v -> controller.updateSettings { it.copy(forceDarkWebPages = v) } },
            )
            SettingSwitchCard(
                index = 5,
                count = 6,
                title = "Retours haptiques Expressive",
                subtitle = "Vibrations fines sur les interactions",
                checked = s.hapticsEnabled,
                onCheckedChange = { v -> controller.updateSettings { it.copy(hapticsEnabled = v) } },
            )
        }

        SegmentedListCard(index = 0, count = 1) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Zoom du texte web : ${s.textZoom} %", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = s.textZoom.toFloat(),
                    onValueChange = { v -> controller.updateSettings { it.copy(textZoom = v.toInt()) } },
                    valueRange = 75f..150f,
                    steps = 14,
                )
            }
        }

        ExpressiveSectionHeader(
            title = "Favoris sur l'accueil",
            subtitle = "Choisissez le format et la taille des vignettes",
            modifier = Modifier.padding(horizontal = 0.dp),
        )
        Column {
            SegmentedListCard(index = 0, count = 2) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Affichage des favoris", style = MaterialTheme.typography.titleSmall)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BookmarkDisplayStyle.entries.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pair.forEach { st ->
                                    ExpressiveToggleChoice(
                                        checked = s.bookmarkDisplayStyle == st,
                                        label = st.label,
                                        onCheckedChange = { controller.updateSettings { it.copy(bookmarkDisplayStyle = st) } },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            SegmentedListCard(index = 1, count = 2) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Taille des vignettes", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BookmarkTileSize.entries.forEach { sz ->
                            ExpressiveToggleChoice(
                                checked = s.bookmarkTileSize == sz,
                                label = sz.label,
                                onCheckedChange = { controller.updateSettings { it.copy(bookmarkTileSize = sz) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GesturesAndSearchPageContent(controller: BrowserController) {
    val cs = MaterialTheme.colorScheme
    val s = controller.settings

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ExpressiveSectionHeader(
            title = "Moteur de recherche",
            subtitle = "Aucune frappe envoyée en arrière-plan",
            modifier = Modifier.padding(horizontal = 0.dp),
        )
        Column {
            SearchEngine.entries.forEachIndexed { idx, engine ->
                SegmentedListCard(
                    index = idx,
                    count = SearchEngine.entries.size,
                    selected = s.searchEngine == engine,
                    onClick = { controller.updateSettings { it.copy(searchEngine = engine) } },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(engine.label, style = MaterialTheme.typography.titleSmallEmphasized)
                            Text(engine.privacyNote, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        if (s.searchEngine == engine) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = cs.primary)
                        }
                    }
                }
            }
        }
        if (s.searchEngine == SearchEngine.CUSTOM) {
            OutlinedTextField(
                value = s.customSearchUrl,
                onValueChange = { url -> controller.updateSettings { it.copy(customSearchUrl = url) } },
                label = { Text("URL personnalisée (avec %s)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        ExpressiveSectionHeader(
            title = "Gestes & Raccourcis tactiles",
            modifier = Modifier.padding(horizontal = 0.dp),
        )
        Column {
            SettingSwitchCard(
                index = 0,
                count = 6,
                title = "Ouvrir la recherche sur Nouvel onglet",
                subtitle = "Affiche le clavier directement au clic sur +",
                checked = s.openSearchOnNewTab,
                onCheckedChange = { v -> controller.updateSettings { it.copy(openSearchOnNewTab = v) } },
            )
            SettingSwitchCard(
                index = 1,
                count = 6,
                title = "Glisser un onglet pour le fermer",
                subtitle = "Swipe gauche ou droite dans la grille d'onglets",
                checked = s.swipeTabsToClose,
                onCheckedChange = { v -> controller.updateSettings { it.copy(swipeTabsToClose = v) } },
            )
            SettingSwitchCard(
                index = 2,
                count = 6,
                title = "Glisser la barre d'adresse gauche/droite",
                subtitle = "Change rapidement d'onglet",
                checked = s.swipeUrlToSwitchTabs,
                onCheckedChange = { v -> controller.updateSettings { it.copy(swipeUrlToSwitchTabs = v) } },
            )
            SegmentedListCard(index = 3, count = 6) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Glisser vers le haut sur la barre d'adresse", style = MaterialTheme.typography.titleSmall)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ToolbarVerticalSwipeAction.entries.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pair.forEach { act ->
                                    ExpressiveToggleChoice(
                                        checked = s.toolbarVerticalSwipeAction == act,
                                        label = act.label,
                                        onCheckedChange = { controller.updateSettings { it.copy(toolbarVerticalSwipeAction = act) } },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            SegmentedListCard(index = 4, count = 6) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Glisser vers le bas sur la barre d'adresse", style = MaterialTheme.typography.titleSmall)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ToolbarVerticalSwipeAction.entries.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pair.forEach { act ->
                                    ExpressiveToggleChoice(
                                        checked = s.toolbarSwipeDownAction == act,
                                        label = act.label,
                                        onCheckedChange = { controller.updateSettings { it.copy(toolbarSwipeDownAction = act) } },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            SegmentedListCard(index = 5, count = 6) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Double-tap sur la barre d'adresse", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Désactivé par défaut pour une ouverture instantanée (0 ms) au clic simple.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ToolbarDoubleTapAction.entries.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pair.forEach { act ->
                                    ExpressiveToggleChoice(
                                        checked = s.toolbarDoubleTapAction == act,
                                        label = act.label,
                                        onCheckedChange = { controller.updateSettings { it.copy(toolbarDoubleTapAction = act) } },
                                        modifier = Modifier.weight(1f),
                                    )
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
private fun PrivacyPageContent(
    controller: BrowserController,
    onOpenCustomBlocklist: () -> Unit,
) {
    val s = controller.settings
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column {
            SettingSwitchCard(
                index = 0,
                count = 7,
                title = "Bloqueur de pubs intégré",
                subtitle = "Filtrage réseau haute vitesse (EasyList / AdGuard)",
                checked = s.adBlockEnabled,
                onCheckedChange = { v -> controller.updateSettings { it.copy(adBlockEnabled = v) } },
            )
            SettingSwitchCard(
                index = 1,
                count = 7,
                title = "Bloqueur de trackers",
                subtitle = "Pixels sociaux, analytics et mineurs",
                checked = s.blockTrackers,
                onCheckedChange = { v -> controller.updateSettings { it.copy(blockTrackers = v) } },
            )
            SettingSwitchCard(
                index = 2,
                count = 7,
                title = "Filtrage cosmétique CSS",
                subtitle = "Masque les encarts publicitaires vides",
                checked = s.cosmeticFiltering,
                onCheckedChange = { v -> controller.updateSettings { it.copy(cosmeticFiltering = v) } },
            )
            SettingSwitchCard(
                index = 3,
                count = 7,
                title = "Masquer les bannières cookies",
                subtitle = "Réduit les popups RGPD intrusifs",
                checked = s.blockCookieBanners,
                onCheckedChange = { v -> controller.updateSettings { it.copy(blockCookieBanners = v) } },
            )
            SettingSwitchCard(
                index = 4,
                count = 7,
                title = "Nettoyer les paramètres UTM / fbclid",
                subtitle = "Retire les traceurs des URLs",
                checked = s.stripTrackingParams,
                onCheckedChange = { v -> controller.updateSettings { it.copy(stripTrackingParams = v) } },
            )
            SettingSwitchCard(
                index = 5,
                count = 7,
                title = "Mise à niveau HTTPS automatique",
                subtitle = "Convertit http:// en https://",
                checked = s.httpsUpgrade,
                onCheckedChange = { v -> controller.updateSettings { it.copy(httpsUpgrade = v) } },
            )
            SettingSwitchCard(
                index = 6,
                count = 7,
                title = "Bloquer cookies tiers + Sec-GPC",
                subtitle = "Envoie Global Privacy Control et DNT",
                checked = s.blockThirdPartyCookies,
                onCheckedChange = { v -> controller.updateSettings { it.copy(blockThirdPartyCookies = v, sendGpcAndDnt = v) } },
            )
        }

        ExpressiveCtaButton(
            text = "Liste de blocage personnalisée (${s.customBlockDomains.size})",
            tonal = true,
            onClick = onOpenCustomBlocklist,
            modifier = Modifier.fillMaxWidth(),
        )
        ExpressiveCtaButton(
            text = "Effacer cookies, cache & historique",
            icon = Icons.Rounded.DeleteForever,
            tonal = true,
            onClick = {
                controller.clearBrowsingData(clearCookies = true, clearCache = true, clearHistory = true)
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private enum class MenuEditorTarget { MAIN, LINK, IMAGE }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MenuCustomizerBlock(
    controller: BrowserController,
    onDraggingChange: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalExpressiveHaptics.current
    var target by remember { mutableStateOf(MenuEditorTarget.MAIN) }
    val s = controller.settings

    val items: List<MenuItemEntry> = when (target) {
        MenuEditorTarget.MAIN -> s.mainMenuItems
        MenuEditorTarget.LINK -> s.linkMenuItems
        MenuEditorTarget.IMAGE -> s.imageMenuItems
    }

    fun updateList(next: List<MenuItemEntry>) {
        controller.updateSettings {
            when (target) {
                MenuEditorTarget.MAIN -> it.copy(mainMenuItems = next)
                MenuEditorTarget.LINK -> it.copy(linkMenuItems = next)
                MenuEditorTarget.IMAGE -> it.copy(imageMenuItems = next)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ToggleButton(
                checked = target == MenuEditorTarget.MAIN,
                onCheckedChange = { target = MenuEditorTarget.MAIN },
                modifier = Modifier.weight(1f),
                shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
            ) { Text("Menu ⋮", maxLines = 1) }
            ToggleButton(
                checked = target == MenuEditorTarget.LINK,
                onCheckedChange = { target = MenuEditorTarget.LINK },
                modifier = Modifier.weight(1f),
                shapes = ButtonGroupDefaults.connectedMiddleButtonShapes(),
            ) { Text("Liens", maxLines = 1) }
            ToggleButton(
                checked = target == MenuEditorTarget.IMAGE,
                onCheckedChange = { target = MenuEditorTarget.IMAGE },
                modifier = Modifier.weight(1f),
                shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
            ) { Text("Images", maxLines = 1) }
        }

        // Helper banner + Reset button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (target == MenuEditorTarget.MAIN) {
                    "Glissez ⋮⋮ pour réordonner · épingle = icône en haut"
                } else {
                    "Glissez ⋮⋮ de haut en bas pour réordonner"
                },
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = {
                    haptics.perform(HapticFeedbackKind.MEDIUM)
                    updateList(
                        when (target) {
                            MenuEditorTarget.MAIN -> BrowserSettings.defaultMainMenu()
                            MenuEditorTarget.LINK -> BrowserSettings.defaultLinkMenu()
                            MenuEditorTarget.IMAGE -> BrowserSettings.defaultImageMenu()
                        },
                    )
                },
            ) { Text("Par défaut") }
        }

        // Live preview of pinned icon row for Menu ⋮
        if (target == MenuEditorTarget.MAIN) {
            val pinned = items.filter { it.enabled && it.pinned }.mapNotNull { MainMenuAction.fromId(it.id) }
            Surface(
                shape = ExpressiveShapes.HeroCard,
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Aperçu des boutons épinglés (${pinned.size})",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = cs.primary,
                    )
                    if (pinned.isEmpty()) {
                        Text(
                            "Touchez l'icône épingle sur une action ci-dessous pour l'épingler ici.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    } else {
                        pinned.chunked(5).forEach { rowActs ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowActs.forEach { act ->
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(cs.secondaryContainer),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = mainActionIcon(act),
                                                contentDescription = null,
                                                tint = cs.onSecondaryContainer,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Text(
                                            mainActionShortLabel(act),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val density = LocalDensity.current
        var rowHeightPx by remember { mutableFloatStateOf(with(density) { 58.dp.toPx() }) }
        var draggedItemId by remember(target) { mutableStateOf<String?>(null) }
        var dragAccumY by remember(target) { mutableFloatStateOf(0f) }
        val latestItems by rememberUpdatedState(items)

        Column {
            items.forEachIndexed { index, entry ->
                key(entry.id) {
                    val isDraggingThis = draggedItemId == entry.id
                    val label = when (target) {
                        MenuEditorTarget.MAIN -> MainMenuAction.fromId(entry.id)?.label ?: entry.id
                        MenuEditorTarget.LINK -> LinkMenuAction.fromId(entry.id)?.label ?: entry.id
                        MenuEditorTarget.IMAGE -> ImageMenuAction.fromId(entry.id)?.label ?: entry.id
                    }
                    SegmentedListCard(
                        index = index,
                        count = items.size,
                        selected = isDraggingThis,
                        modifier = Modifier
                            .zIndex(if (isDraggingThis) 10f else 0f)
                            .onSizeChanged { if (it.height > 0) rowHeightPx = it.height.toFloat() }
                            .graphicsLayer {
                                translationY = if (isDraggingThis) dragAccumY else 0f
                                scaleX = if (isDraggingThis) 1.02f else 1f
                                scaleY = if (isDraggingThis) 1.02f else 1f
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            // Draggable 6-dots handle (locks parent scroll while active!)
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .pointerInput(entry.id, target) {
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                haptics.perform(HapticFeedbackKind.MEDIUM)
                                                onDraggingChange(true)
                                                draggedItemId = entry.id
                                                dragAccumY = 0f
                                            },
                                            onDragEnd = {
                                                onDraggingChange(false)
                                                draggedItemId = null
                                                dragAccumY = 0f
                                            },
                                            onDragCancel = {
                                                onDraggingChange(false)
                                                draggedItemId = null
                                                dragAccumY = 0f
                                            },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                dragAccumY += dragAmount
                                                val currentList = latestItems
                                                val curIdx = currentList.indexOfFirst { it.id == entry.id }
                                                if (curIdx != -1) {
                                                    val stepThreshold = rowHeightPx * 0.65f
                                                    if (dragAccumY > stepThreshold && curIdx < currentList.lastIndex) {
                                                        haptics.perform(HapticFeedbackKind.SELECTION)
                                                        val mutable = currentList.toMutableList()
                                                        val moved = mutable.removeAt(curIdx)
                                                        mutable.add(curIdx + 1, moved)
                                                        updateList(mutable)
                                                        dragAccumY -= rowHeightPx
                                                    } else if (dragAccumY < -stepThreshold && curIdx > 0) {
                                                        haptics.perform(HapticFeedbackKind.SELECTION)
                                                        val mutable = currentList.toMutableList()
                                                        val moved = mutable.removeAt(curIdx)
                                                        mutable.add(curIdx - 1, moved)
                                                        updateList(mutable)
                                                        dragAccumY += rowHeightPx
                                                    }
                                                }
                                            },
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DragIndicator,
                                    contentDescription = "Glisser pour réordonner",
                                    tint = if (isDraggingThis) cs.primary else cs.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (entry.enabled) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (target == MenuEditorTarget.MAIN) {
                                IconButton(
                                    onClick = {
                                        haptics.perform(HapticFeedbackKind.SELECTION)
                                        updateList(
                                            latestItems.map { it ->
                                                if (it.id == entry.id) it.copy(pinned = !it.pinned, enabled = true) else it
                                            },
                                        )
                                    },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = if (entry.pinned) "Désépingler" else "Épingler en haut",
                                        tint = if (entry.pinned) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Switch(
                                checked = entry.enabled,
                                onCheckedChange = { checked ->
                                    haptics.perform(HapticFeedbackKind.SELECTION)
                                    updateList(latestItems.map { it -> if (it.id == entry.id) it.copy(enabled = checked) else it })
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchCard(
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
