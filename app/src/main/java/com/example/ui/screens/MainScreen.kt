package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.components.ExpressiveBottomBar
import com.example.ui.components.ExpressiveNavigationRail
import com.example.ui.screens.digitizer.DigitizerStudioScreen
import com.example.ui.screens.outfit.OutfitCanvasScreen
import com.example.ui.screens.palette.HiddenSimplePaletteScreen
import com.example.ui.screens.palette.RecreatablePalettesScreen
import com.example.ui.screens.settings.LanguageSelectorScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.startup.StartupAskScreen
import com.example.ui.screens.wardrobe.WardrobeClosetScreen
import com.example.ui.theme.WadaTheme
import com.example.util.AdaptiveNavigationType
import com.example.util.HingeGeometry
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.LocalAdaptiveLayoutSpec
import com.example.util.ProvideAdaptiveLayout
import com.example.util.ProvideAppLocale
import com.example.util.ProvideSystemAccessibility
import com.example.util.SystemAccessibilityBridge
import com.example.util.accessibleEnterTransition
import com.example.util.accessibleExitTransition
import com.example.viewmodel.WardrobeViewModel

private enum class LaunchStage {
    ASK_WINDOW,
    RECREATABLE_PALETTES,
    ALL_PALETTES,
    NORMAL_APP
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * MainScreen is the primary top-level coordinator for Wada.
 *
 * It hosts the Startup Ask Window (unless skipped in Settings), the Closet-Recreatable
 * Palettes feature mode, the normal 4-tab Scaffold, and the preserved 7-tap Easter Egg
 * ([HiddenSimplePaletteScreen]).
 */
@Composable
fun MainScreen(
    viewModel: WardrobeViewModel,
    initialBypassStartupPrompt: Boolean = false,
    overrideHingeGeometry: HingeGeometry? = null,
    widgetDeepLinkNonce: Int = 0
) {
    val themeSetting by viewModel.themeSetting.collectAsState()
    val monetMode by viewModel.monetMode.collectAsState()
    val selectedCombination by viewModel.selectedCombination.collectAsState()
    val wadaCombinations by viewModel.wadaCombinations.collectAsState()
    val allAvailablePalettes by viewModel.allAvailablePalettes.collectAsState()
    val dailyInspiration by viewModel.dailyInspiration.collectAsState()
    val wadaColors by viewModel.wadaColors.collectAsState()
    val allClothing by viewModel.allClothing.collectAsState()
    val recreatablePalettes by viewModel.recreatablePalettes.collectAsState()
    val showStartupAskPrompt by viewModel.showStartupAskPrompt.collectAsState()
    val selectedLanguage by viewModel.selectedLanguage.collectAsState()
    val favoritePaletteIds by viewModel.favoritePaletteIds.collectAsState()

    // Launch stage: Ask Window on startup & on reopen from background (unless disabled in Settings)
    var launchStage by rememberSaveable {
        mutableStateOf(
            if (!initialBypassStartupPrompt && viewModel.showStartupAskPrompt.value) {
                LaunchStage.ASK_WINDOW
            } else {
                LaunchStage.NORMAL_APP
            }
        )
    }

    // Screen tab state: 0 -> Outfit, 1 -> Closet, 2 -> Digitize, 3 -> Settings
    var activeTab by rememberSaveable { mutableIntStateOf(0) }

    // Easter Egg: Hidden Simple Palette Mode state (unlocked via 7 taps on Looks icon)
    var showHiddenSimplePaletteMode by rememberSaveable { mutableStateOf(false) }

    // Searchable 28-language selector overlay (accessible from Startup Ask & Settings)
    var showLanguageSelector by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(widgetDeepLinkNonce) {
        if (widgetDeepLinkNonce > 0) {
            showHiddenSimplePaletteMode = false
            showLanguageSelector = false
            activeTab = 0
            launchStage = LaunchStage.NORMAL_APP
        }
    }

    val snapshotContext = LocalContext.current
    LaunchedEffect(dailyInspiration, selectedCombination, allAvailablePalettes) {
        viewModel.syncWidgetSnapshot(snapshotContext)
    }

    // Re-show the "What would you like to open?" ask window every time the user backgrounds
    // and reopens the app (while ignoring configuration changes like screen rotation).
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var wasStoppedInBackground by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, initialBypassStartupPrompt) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    val isConfigChange = context.findActivity()?.isChangingConfigurations == true
                    if (!isConfigChange) {
                        wasStoppedInBackground = true
                    }
                }
                Lifecycle.Event.ON_START -> {
                    if (wasStoppedInBackground) {
                        wasStoppedInBackground = false
                        val suppressed = viewModel.consumeSuppressNextBackgroundPrompt()
                        if (!suppressed && !initialBypassStartupPrompt && viewModel.showStartupAskPrompt.value) {
                            showHiddenSimplePaletteMode = false
                            showLanguageSelector = false
                            launchStage = LaunchStage.ASK_WINDOW
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Resolve system vs manual theme preference
    val isSystemDark = isSystemInDarkTheme()
    val useDarkTheme = when (themeSetting) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemDark
    }

    BackHandler(enabled = showLanguageSelector) {
        showLanguageSelector = false
    }

    BackHandler(enabled = !showLanguageSelector && showHiddenSimplePaletteMode) {
        showHiddenSimplePaletteMode = false
    }

    BackHandler(enabled = !showLanguageSelector && !showHiddenSimplePaletteMode && (launchStage == LaunchStage.RECREATABLE_PALETTES || launchStage == LaunchStage.ALL_PALETTES)) {
        launchStage = LaunchStage.ASK_WINDOW
    }

    BackHandler(enabled = !showLanguageSelector && !showHiddenSimplePaletteMode && launchStage == LaunchStage.NORMAL_APP && activeTab != 0) {
        activeTab = 0
    }

    BackHandler(
        enabled = !showLanguageSelector &&
            !showHiddenSimplePaletteMode &&
            launchStage == LaunchStage.NORMAL_APP &&
            activeTab == 0 &&
            !initialBypassStartupPrompt &&
            showStartupAskPrompt
    ) {
        launchStage = LaunchStage.ASK_WINDOW
    }

    ProvideSystemAccessibility {
        ProvideAdaptiveLayout(overrideHingeGeometry = overrideHingeGeometry) {
            val accessibility = LocalAccessibilityCapabilities.current
            val adaptive = LocalAdaptiveLayoutSpec.current
            val rootView = LocalView.current
            ProvideAppLocale(selectedLanguage = selectedLanguage) {
                val activeLayoutDirection = LocalLayoutDirection.current
                key(activeLayoutDirection) {
                    WadaTheme(
                        wadaCombination = selectedCombination,
                        darkTheme = useDarkTheme,
                        useMonet = monetMode == "MONET"
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                        ) {
                when (launchStage) {
                    LaunchStage.ASK_WINDOW -> {
                        val previewHexes = recreatablePalettes
                            .firstOrNull { it.combination.colors.distinct().size >= 2 }
                            ?.combination?.colors
                            ?: selectedCombination?.colors?.takeIf { it.distinct().size >= 2 }
                            ?: wadaCombinations.firstOrNull { it.colors.distinct().size >= 2 }?.colors
                            ?: listOf("#1D2A44", "#E5BFB1", "#4E6D53")
                        val catalogDisplayCount = maxOf(
                            wadaCombinations.size,
                            wadaCombinations.maxOfOrNull { it.id } ?: 0
                        )
                        StartupAskScreen(
                            recreatablePaletteCount = recreatablePalettes.size,
                            totalPaletteCount = catalogDisplayCount,
                            closetItemCount = allClothing.size,
                            previewPaletteHexes = previewHexes,
                            selectedLanguage = selectedLanguage,
                            onOpenLanguageSelector = { showLanguageSelector = true },
                            onChoosePalettes = { launchStage = LaunchStage.RECREATABLE_PALETTES },
                            onChooseAllPalettes = { launchStage = LaunchStage.ALL_PALETTES },
                            onChooseCloset = {
                                activeTab = 0
                                launchStage = LaunchStage.NORMAL_APP
                            }
                        )
                    }

                LaunchStage.RECREATABLE_PALETTES -> {
                    RecreatablePalettesScreen(
                        recreatablePalettes = recreatablePalettes,
                        wadaColors = wadaColors,
                        selectedCombination = selectedCombination,
                        onApplyAndOpenMatch = { combo ->
                            viewModel.selectCombination(combo)
                            activeTab = 0
                            launchStage = LaunchStage.NORMAL_APP
                        },
                        onAddItemsToCloset = {
                            activeTab = 2
                            launchStage = LaunchStage.NORMAL_APP
                        },
                        onExitToNormalApp = {
                            activeTab = 0
                            launchStage = LaunchStage.NORMAL_APP
                        },
                        onBackToAsk = {
                            launchStage = LaunchStage.ASK_WINDOW
                        },
                        selectedLanguage = selectedLanguage,
                        favoritePaletteIds = favoritePaletteIds,
                        onToggleFavoritePalette = { combo -> viewModel.toggleFavoritePalette(combo) },
                        onBeforeExternalLaunch = { viewModel.suppressNextBackgroundPrompt() }
                    )
                }

                LaunchStage.ALL_PALETTES -> {
                    HiddenSimplePaletteScreen(
                        combinations = allAvailablePalettes.ifEmpty { wadaCombinations },
                        wadaColors = wadaColors,
                        selectedCombination = selectedCombination,
                        onSelectPalette = { combo ->
                            viewModel.selectCombination(combo)
                        },
                        onExit = {
                            activeTab = 0
                            launchStage = LaunchStage.NORMAL_APP
                        },
                        onBack = {
                            launchStage = LaunchStage.ASK_WINDOW
                        },
                        startInListView = true,
                        selectedLanguage = selectedLanguage,
                        favoritePaletteIds = favoritePaletteIds,
                        onToggleFavoritePalette = { combo -> viewModel.toggleFavoritePalette(combo) },
                        onBeforeExternalLaunch = { viewModel.suppressNextBackgroundPrompt() }
                    )
                }

                LaunchStage.NORMAL_APP -> {
                    val useNavigationRail = adaptive.navigationType == AdaptiveNavigationType.NAVIGATION_RAIL
                    val contentTopInsets = if (useNavigationRail) {
                        WindowInsets.statusBars.union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Top + WindowInsetsSides.End)
                    } else {
                        WindowInsets.statusBars.union(WindowInsets.displayCutout)
                    }

                    if (useNavigationRail) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            ExpressiveNavigationRail(
                                selectedTab = activeTab,
                                onTabSelected = { activeTab = it }
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                AnimatedContent(
                                    targetState = activeTab,
                                    transitionSpec = {
                                        if (accessibility.isReducedMotionEnabled) {
                                            EnterTransition.None togetherWith ExitTransition.None
                                        } else {
                                            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .windowInsetsPadding(contentTopInsets)
                                        .padding(top = 16.dp),
                                    label = "screen_crossfade"
                                ) { tab ->
                                    when (tab) {
                                        0 -> OutfitCanvasScreen(
                                            viewModel = viewModel,
                                            onNavigateToCloset = { activeTab = 1 },
                                            onNavigateToDigitizer = { activeTab = 2 },
                                            onOpenHiddenPaletteMode = { showHiddenSimplePaletteMode = true },
                                            onBrowseAllPalettes = { launchStage = LaunchStage.ALL_PALETTES }
                                        )
                                        1 -> WardrobeClosetScreen(
                                            viewModel = viewModel,
                                            onNavigateToDigitizer = { activeTab = 2 }
                                        )
                                        2 -> DigitizerStudioScreen(
                                            viewModel = viewModel,
                                            onDigitizeSuccess = { activeTab = 0 }
                                        )
                                        3 -> SettingsScreen(
                                            viewModel = viewModel,
                                            onOpenLanguageSelector = { showLanguageSelector = true }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Animated crossfade between the 4 modular screens, padded below system status bar
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = {
                                if (accessibility.isReducedMotionEnabled) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(contentTopInsets)
                                .padding(top = 24.dp),
                            label = "screen_crossfade"
                        ) { tab ->
                            when (tab) {
                                0 -> OutfitCanvasScreen(
                                    viewModel = viewModel,
                                    onNavigateToCloset = { activeTab = 1 },
                                    onNavigateToDigitizer = { activeTab = 2 },
                                    onOpenHiddenPaletteMode = { showHiddenSimplePaletteMode = true },
                                    onBrowseAllPalettes = { launchStage = LaunchStage.ALL_PALETTES }
                                )
                                1 -> WardrobeClosetScreen(
                                    viewModel = viewModel,
                                    onNavigateToDigitizer = { activeTab = 2 }
                                )
                                2 -> DigitizerStudioScreen(
                                    viewModel = viewModel,
                                    onDigitizeSuccess = { activeTab = 0 }
                                )
                                3 -> SettingsScreen(
                                    viewModel = viewModel,
                                    onOpenLanguageSelector = { showLanguageSelector = true }
                                )
                            }
                        }

                        // Truly floating bottom navigation bar: floats naturally above app content with zero white container
                        ExpressiveBottomBar(
                            selectedTab = activeTab,
                            onTabSelected = { activeTab = it },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    // Preserved Hidden Simple Palette Mode Easter Egg: unlocked via 7 taps on Looks icon
                    AnimatedVisibility(
                        visible = showHiddenSimplePaletteMode,
                        enter = accessibleEnterTransition(
                            accessibility.isReducedMotionEnabled,
                            fadeIn(tween(260)) + slideInVertically(tween(300)) { it / 6 }
                        ),
                        exit = accessibleExitTransition(
                            accessibility.isReducedMotionEnabled,
                            fadeOut(tween(200)) + slideOutVertically(tween(240)) { it / 6 }
                        )
                    ) {
                        HiddenSimplePaletteScreen(
                            combinations = allAvailablePalettes.ifEmpty { wadaCombinations },
                            wadaColors = wadaColors,
                            selectedCombination = selectedCombination,
                            onSelectPalette = { combo ->
                                viewModel.selectCombination(combo)
                            },
                            onExit = { showHiddenSimplePaletteMode = false },
                            startInListView = false,
                            selectedLanguage = selectedLanguage,
                            favoritePaletteIds = favoritePaletteIds,
                            onToggleFavoritePalette = { combo -> viewModel.toggleFavoritePalette(combo) },
                            onBeforeExternalLaunch = { viewModel.suppressNextBackgroundPrompt() }
                        )
                    }
                }
            }

                // Full-screen searchable Language Selector overlay
                AnimatedVisibility(
                    visible = showLanguageSelector,
                    enter = accessibleEnterTransition(
                        accessibility.isReducedMotionEnabled,
                        fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 8 }
                    ),
                    exit = accessibleExitTransition(
                        accessibility.isReducedMotionEnabled,
                        fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 8 }
                    )
                ) {
                        LanguageSelectorScreen(
                            selectedLanguage = selectedLanguage,
                            onSelectLanguage = { lang ->
                                viewModel.setAppLanguage(lang)
                                showLanguageSelector = false
                                SystemAccessibilityBridge.announce(
                                    rootView,
                                    context.getString(R.string.a11y_announce_language_changed, lang.nativeName)
                                )
                            },
                            onBack = { showLanguageSelector = false }
                        )
                    }
                }
            }
        }
    }
}
}
}

