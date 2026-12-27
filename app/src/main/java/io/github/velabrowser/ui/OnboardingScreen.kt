package io.github.velabrowser.ui

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.expressivekit.components.ExpressiveCtaButton
import io.github.expressivekit.components.ExpressiveEdgePosition
import io.github.expressivekit.components.ExpressiveProgressiveEdgeBlur
import io.github.expressivekit.components.ExpressiveToggleChoice
import io.github.expressivekit.components.SegmentedListCard
import io.github.expressivekit.haptics.HapticFeedbackKind
import io.github.expressivekit.haptics.LocalExpressiveHaptics
import io.github.expressivekit.motion.MorphingShapeContainer
import io.github.expressivekit.theme.ExpressiveColorMode
import io.github.expressivekit.theme.ExpressivePalettes
import io.github.expressivekit.theme.LocalThemeReveal
import io.github.expressivekit.theme.trackRevealOrigin
import io.github.expressivekit.tokens.ExpressiveShapes
import io.github.velabrowser.data.AddressBarStyle
import io.github.velabrowser.data.SearchEngine
import io.github.velabrowser.data.ToolbarPosition
import io.github.velabrowser.engine.BrowserController
import io.github.velabrowser.i18n.LocalVelaStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingScreen(
    controller: BrowserController,
    onFinish: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val str = LocalVelaStrings.current
    val haptics = LocalExpressiveHaptics.current
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 4
    var showGoogleSignInModal by remember { mutableStateOf(false) }
    var googleSignedIn by remember { mutableStateOf(false) }

    fun completeOnboarding() {
        haptics.perform(HapticFeedbackKind.SUCCESS)
        controller.updateSettings { it.copy(onboardingCompleted = true) }
        onFinish()
    }

    val haloColor = when (step) {
        0 -> cs.primaryContainer.copy(alpha = 0.55f)
        1 -> cs.tertiaryContainer.copy(alpha = 0.50f)
        2 -> cs.secondaryContainer.copy(alpha = 0.55f)
        else -> cs.primaryContainer.copy(alpha = 0.45f)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = cs.surface) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(haloColor, Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.16f),
                            radius = size.width * 0.95f,
                        ),
                    )
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                // Top progress pills + Skip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(totalSteps) { index ->
                            val width by animateDpAsState(
                                targetValue = if (index == step) 32.dp else 8.dp,
                                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                label = "step-dot",
                            )
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(if (index <= step) cs.primary else cs.surfaceContainerHighest),
                            )
                        }
                    }
                    TextButton(onClick = { completeOnboarding() }) {
                        Text(str.skip)
                    }
                }

                Box(Modifier.weight(1f)) {
                    val spatialOffsetSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            val dir = if (targetState > initialState) 1 else -1
                            (slideInHorizontally(spatialOffsetSpec) { it / 3 * dir } + fadeIn())
                                .togetherWith(slideOutHorizontally(spatialOffsetSpec) { -it / 3 * dir } + fadeOut())
                        },
                        label = "onboarding-v7-step",
                    ) { currentStep ->
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            when (currentStep) {
                                0 -> item { StepHeroGreeting() }
                                1 -> item { StepLiveThemeAndBarStudio(controller = controller) }
                                2 -> item { StepInteractiveBrowserSandbox() }
                                3 -> item {
                                    StepEngineAndGoogle(
                                        controller = controller,
                                        googleSignedIn = googleSignedIn,
                                        onOpenGoogleSignIn = { showGoogleSignInModal = true },
                                    )
                                }
                            }
                            item { Spacer(Modifier.height(20.dp)) }
                        }
                    }

                    // Bottom progressive fade only — top stays seamless with the full-bleed radial halo!
                    ExpressiveProgressiveEdgeBlur(
                        edge = ExpressiveEdgePosition.BOTTOM,
                        height = 36.dp,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }

                // Bottom CTA bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (step > 0) {
                        FilledTonalIconButton(
                            onClick = {
                                haptics.perform(HapticFeedbackKind.LIGHT)
                                step -= 1
                            },
                            modifier = Modifier.size(56.dp),
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Précédent")
                        }
                    }
                    ExpressiveCtaButton(
                        text = when {
                            step == 0 -> str.customizeVela
                            step < totalSteps - 1 -> str.continueLabel
                            googleSignedIn -> str.openVela
                            else -> str.startBrowsing
                        },
                        icon = if (step < totalSteps - 1) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.Check,
                        onClick = {
                            if (step < totalSteps - 1) step += 1 else completeOnboarding()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (showGoogleSignInModal) {
                InlineGoogleSignInOverlay(
                    onSuccess = {
                        googleSignedIn = true
                        showGoogleSignInModal = false
                    },
                    onClose = { showGoogleSignInModal = false },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StepHeroGreeting() {
    val cs = MaterialTheme.colorScheme
    val str = LocalVelaStrings.current
    val haptics = LocalExpressiveHaptics.current
    val scope = rememberCoroutineScope()
    val heroShapes = remember {
        listOf(
            MaterialShapes.Cookie9Sided,
            MaterialShapes.Clover4Leaf,
            MaterialShapes.Sunny,
            MaterialShapes.Flower,
            MaterialShapes.SoftBurst,
        )
    }
    var shapeIdx by remember { mutableIntStateOf(0) }
    var demoBlocked by remember { mutableIntStateOf(12) }
    val heroScale = remember { Animatable(0.55f) }

    LaunchedEffect(Unit) {
        heroScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 280f))
        while (true) {
            delay(2000L)
            shapeIdx = (shapeIdx + 1) % heroShapes.size
            demoBlocked += 3
        }
    }

    val infinite = rememberInfiniteTransition(label = "ob-hero")
    val floatY by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ob-float-y",
    )
    val rot by infinite.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(3800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ob-rot",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        MorphingShapeContainer(
            shapes = heroShapes,
            activeIndex = shapeIdx,
            size = 132.dp,
            containerColor = cs.primaryContainer,
            modifier = Modifier
                .graphicsLayer {
                    scaleX = heroScale.value
                    scaleY = heroScale.value
                    translationY = floatY
                    rotationZ = rot
                }
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                ) {
                    haptics.perform(HapticFeedbackKind.SELECTION)
                    shapeIdx = (shapeIdx + 1) % heroShapes.size
                    scope.launch {
                        heroScale.snapTo(0.86f)
                        heroScale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 360f))
                    }
                },
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = cs.onPrimaryContainer,
                modifier = Modifier
                    .size(54.dp)
                    .graphicsLayer { rotationZ = -rot * 0.5f },
            )
        }

        val str = LocalVelaStrings.current
        Text(
            text = str.heroGreeting,
            style = MaterialTheme.typography.displaySmallEmphasized,
            textAlign = TextAlign.Center,
        )
        Text(
            text = str.heroTagline,
            style = MaterialTheme.typography.bodyLarge,
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        // Live animated Privacy & Features Showcase Card
        Surface(
            shape = ExpressiveShapes.HeroCard,
            color = cs.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(cs.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = cs.onPrimary)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(str.shieldTitle, style = MaterialTheme.typography.titleSmallEmphasized)
                        Text(
                            str.shieldDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    Surface(shape = ExpressiveShapes.Pill, color = cs.primaryContainer) {
                        Text(
                            "-$demoBlocked",
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HeroCapabilityBadge(Icons.Rounded.Preview, "Sneak Peek", Modifier.weight(1f))
                    HeroCapabilityBadge(Icons.Rounded.Extension, "Extensions", Modifier.weight(1f))
                    HeroCapabilityBadge(Icons.Rounded.Tune, "Menus 100%", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HeroCapabilityBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = cs.surface,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StepLiveThemeAndBarStudio(controller: BrowserController) {
    val cs = MaterialTheme.colorScheme
    val str = LocalVelaStrings.current
    val haptics = LocalExpressiveHaptics.current
    val themeReveal = LocalThemeReveal.current
    val s = controller.settings
    val isFloating = s.addressBarStyle == AddressBarStyle.FLOATING_PILL
    val isTop = s.toolbarPosition == ToolbarPosition.TOP

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(str.styleStepTitle, style = MaterialTheme.typography.headlineSmallEmphasized)
        Text(
            str.styleStepSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
        )

        // Realistic Mini-Browser Frame reacting live!
        Surface(
            shape = ExpressiveShapes.HeroCard,
            color = cs.surfaceContainerHigh,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cs.surface),
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Vela", style = MaterialTheme.typography.titleLargeEmphasized, color = cs.primary)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainerHighest),
                    )
                }

                Surface(
                    shape = if (isFloating) ExpressiveShapes.Pill else RoundedCornerShape(0.dp),
                    color = cs.primaryContainer,
                    shadowElevation = if (isFloating) 6.dp else 0.dp,
                    modifier = Modifier
                        .align(if (isTop) Alignment.TopCenter else Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = if (isFloating) 14.dp else 0.dp, vertical = if (isFloating) 10.dp else 0.dp)
                        .height(42.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                        Text("vela.browser", style = MaterialTheme.typography.labelMedium, color = cs.onPrimaryContainer)
                        Text("+  1  ⋮", style = MaterialTheme.typography.labelMediumEmphasized, color = cs.primary)
                    }
                }
            }
        }

        // Color Mode (2 rows, zero horizontal scroll)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ExpressiveColorMode.entries.chunked(3).forEach { rowModes ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

        // 6 OKLCH Palettes + Material You toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ExpressivePalettes.All.forEach { pal ->
                val selected = !s.dynamicColor && s.paletteId == pal.id
                val origin = remember { mutableStateOf(Offset.Zero) }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .trackRevealOrigin(origin)
                        .clip(CircleShape)
                        .background(pal.light.primary)
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) cs.onSurface else cs.outlineVariant,
                            shape = CircleShape,
                        )
                        .clickable {
                            haptics.perform(HapticFeedbackKind.SELECTION)
                            val apply = { controller.updateSettings { it.copy(paletteId = pal.id, dynamicColor = false) } }
                            if (themeReveal != null) themeReveal.trigger(origin.value, apply) else apply()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = cs.surface, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Address Bar Style & Position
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

/**
 * Interactive simulated Vela browser where the user experiences Sneak Peek + Bar Gestures live!
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
private fun StepInteractiveBrowserSandbox() {
    val cs = MaterialTheme.colorScheme
    val str = LocalVelaStrings.current
    val haptics = LocalExpressiveHaptics.current

    val demoTabs = remember {
        listOf(
            "google.com" to "Résultats de recherche",
            "fr.wikipedia.org" to "Material Design 3 Expressive",
            "github.com" to "expressive-kit · Open Source",
        )
    }
    var activeDemoTab by remember { mutableIntStateOf(0) }
    var showSneakPeekPreview by remember { mutableStateOf(false) }
    var sneakPeekTried by remember { mutableStateOf(false) }
    var swipeTried by remember { mutableStateOf(false) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(str.sandboxStepTitle, style = MaterialTheme.typography.headlineSmallEmphasized)
        Text(
            str.sandboxStepSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
        )

        // Interactive checklist pills
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = ExpressiveShapes.Pill,
                color = if (sneakPeekTried) cs.primaryContainer else cs.surfaceContainerHigh,
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        if (sneakPeekTried) Icons.Rounded.Check else Icons.Rounded.Preview,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text("1. Maintenir le lien", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
            Surface(
                shape = ExpressiveShapes.Pill,
                color = if (swipeTried) cs.primaryContainer else cs.surfaceContainerHigh,
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        if (swipeTried) Icons.Rounded.Check else Icons.Rounded.SwipeLeft,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text("2. Glisser la barre", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }

        // Simulated Live Browser Window!
        Surface(
            shape = ExpressiveShapes.HeroCard,
            color = cs.surfaceContainerHigh,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Simulated web page content
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = cs.primary, modifier = Modifier.size(14.dp))
                        Text(
                            text = demoTabs[activeDemoTab].first,
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.primary,
                        )
                    }
                    Text(
                        text = demoTabs[activeDemoTab].second,
                        style = MaterialTheme.typography.titleMediumEmphasized,
                    )

                    // Interactive Link Card to try Sneak Peek!
                    Surface(
                        shape = ExpressiveShapes.Card,
                        color = cs.surface,
                        border = BorderStroke(1.5.dp, cs.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ExpressiveShapes.Card)
                            .combinedClickable(
                                onClick = {
                                    haptics.perform(HapticFeedbackKind.LIGHT)
                                    showSneakPeekPreview = true
                                    sneakPeekTried = true
                                },
                                onLongClick = {
                                    haptics.perform(HapticFeedbackKind.SUCCESS)
                                    showSneakPeekPreview = true
                                    sneakPeekTried = true
                                },
                            ),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                "Découvrir Sneak Peek sur un lien →",
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = cs.primary,
                            )
                            Text(
                                "Maintenez (ou touchez) ce résultat pour ouvrir un aperçu instantané de la page sans quitter vos résultats !",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }

                    Text(
                        "Glissez la barre en bas à gauche/droite pour changer d'onglet, ou vers le haut pour vos groupes d'onglets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }

                // Live Sneak Peek floating card overlay inside the sandbox!
                androidx.compose.animation.AnimatedVisibility(
                    visible = showSneakPeekPreview,
                    enter = fadeIn() + scaleIn(initialScale = 0.92f),
                    exit = fadeOut() + scaleOut(targetScale = 0.92f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(14.dp),
                ) {
                    Surface(
                        shape = ExpressiveShapes.HeroCard,
                        color = cs.primaryContainer,
                        shadowElevation = 10.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.Preview, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                    Text("Sneak Peek actif !", style = MaterialTheme.typography.titleSmallEmphasized, color = cs.onPrimaryContainer)
                                }
                                TextButton(onClick = { showSneakPeekPreview = false }) { Text("Fermer") }
                            }
                            Text(
                                "Vous consultez l'article directement en surimpression — bloqueur de pubs actif — sans jamais perdre votre page Google en arrière-plan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onPrimaryContainer,
                            )
                        }
                    }
                }

                // Live draggable Vela Floating Pill at bottom of sandbox
                Surface(
                    shape = ExpressiveShapes.Pill,
                    color = cs.surface,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(12.dp)
                        .height(46.dp)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = {
                                    if (abs(dragX) > 40f) {
                                        activeDemoTab = (activeDemoTab + if (dragX < 0f) 1 else -1).mod(demoTabs.size)
                                        swipeTried = true
                                        haptics.perform(HapticFeedbackKind.SUCCESS)
                                    } else if (abs(dragY) > 35f) {
                                        swipeTried = true
                                        haptics.perform(HapticFeedbackKind.SUCCESS)
                                    }
                                    dragX = 0f
                                    dragY = 0f
                                },
                                onDragCancel = {
                                    dragX = 0f
                                    dragY = 0f
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragX += amount.x
                                    dragY += amount.y
                                },
                            )
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "← ${demoTabs[activeDemoTab].first} →",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                        )
                        Surface(shape = RoundedCornerShape(8.dp), color = cs.secondaryContainer) {
                            Text(
                                "${activeDemoTab + 1}/3",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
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
private fun StepEngineAndGoogle(
    controller: BrowserController,
    googleSignedIn: Boolean,
    onOpenGoogleSignIn: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val s = controller.settings
    val engines = SearchEngine.entries.filter { it != SearchEngine.CUSTOM }

    val str = LocalVelaStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(str.finalStepTitle, style = MaterialTheme.typography.headlineSmallEmphasized)

        Text(str.searchEngine, style = MaterialTheme.typography.titleSmallEmphasized)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            engines.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { engine ->
                        ExpressiveToggleChoice(
                            checked = s.searchEngine == engine,
                            label = engine.label,
                            onCheckedChange = { controller.updateSettings { it.copy(searchEngine = engine) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        SegmentedListCard(index = 0, count = 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Bouclier pubs, trackers & cookies", style = MaterialTheme.typography.titleSmall)
                    Text("Actif dès votre première recherche", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                Switch(
                    checked = s.adBlockEnabled,
                    onCheckedChange = { v ->
                        controller.updateSettings {
                            it.copy(adBlockEnabled = v, blockTrackers = v, blockCookieBanners = v)
                        }
                    },
                )
            }
        }

        Surface(
            shape = ExpressiveShapes.HeroCard,
            color = if (googleSignedIn) cs.primaryContainer else cs.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    if (googleSignedIn) "✓ Session Google enregistrée" else "Compte Google (optionnel)",
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = if (googleSignedIn) cs.onPrimaryContainer else cs.onSurface,
                )
                Text(
                    if (googleSignedIn) {
                        "Vos services Google sont prêts. Appuyez sur « Ouvrir Vela » ci-dessous."
                    } else {
                        "Connectez-vous ici sans quitter l'assistant pour retrouver Gmail, YouTube ou Drive, ou ignorez."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (googleSignedIn) cs.onPrimaryContainer.copy(alpha = 0.85f) else cs.onSurfaceVariant,
                )
                ExpressiveCtaButton(
                    text = if (googleSignedIn) "Gérer la connexion Google" else "Se connecter à Google",
                    icon = Icons.AutoMirrored.Rounded.Login,
                    tonal = !googleSignedIn,
                    onClick = onOpenGoogleSignIn,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun InlineGoogleSignInOverlay(
    onSuccess: () -> Unit,
    onClose: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalIconButton(onClick = onClose, shapes = IconButtonDefaults.shapes()) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fermer")
                }
                Column(Modifier.weight(1f)) {
                    Text("Connexion Google", style = MaterialTheme.typography.titleMediumEmphasized)
                    Text("accounts.google.com", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                TextButton(onClick = onSuccess) {
                    Text("Terminé")
                }
            }

            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                val u = url.orEmpty()
                                if (u.startsWith("https://myaccount.google.com")) {
                                    CookieManager.getInstance().flush()
                                    onSuccess()
                                }
                            }
                        }
                        loadUrl("https://accounts.google.com/")
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
    }
}
