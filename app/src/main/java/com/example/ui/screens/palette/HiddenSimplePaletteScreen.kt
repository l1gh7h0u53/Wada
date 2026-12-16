package com.example.ui.screens.palette

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.WadaColor
import com.example.data.WadaCombination
import com.example.ui.components.AdaptiveChipStrip
import com.example.ui.components.AdaptiveTwoPaneLayout
import com.example.ui.components.DaltonizerSwatchPatternOverlay
import com.example.ui.components.computePaletteBarSegments
import com.example.ui.theme.WadaShapes
import com.example.util.AccessibilityDescriptionBuilder
import com.example.util.AppLocaleManager
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.LocalAdaptiveLayoutSpec
import com.example.util.PaletteExportHelper
import com.example.util.PaletteSortMode
import com.example.util.SupportedLanguage
import com.example.util.SystemAccessibilityBridge
import com.example.util.TraditionalWadaColor
import com.example.util.WadaColorLocalizer
import com.example.util.WadaColorRegistry

/**
 * Immutable precomputed UI row model for 60–144Hz jank-free scrolling in [AllPalettesListView].
 * Zero hex parsing, string splitting, or Delta-E color math happens during scroll composition.
 */
@Immutable
private data class PaletteRowUiModel(
    val combination: WadaCombination,
    val parsedColors: List<Color>,
    val subtitle: String,
    val partBadgeText: String,
    val a11ySummary: String
)

private val LIST_CARD_SHAPE = RoundedCornerShape(24.dp)
private val DETAIL_CARD_SHAPE = RoundedCornerShape(28.dp)

/**
 * HiddenSimplePaletteScreen: Showcases Sanzo Wada's 1930s color combinations.
 *
 * - When launched via "Show All Palettes" ([startInListView] = true), displays a 60–144Hz
 *   searchable list of all 348 palettes with Canvas horizontal primary-color bars and a smooth
 *   shared-element transition into each palette's full detail view.
 * - When unlocked via the 7-tap Easter Egg ([startInListView] = false), opens directly on
 *   Palette #1 in minimalist card mode with swipe/button boundary protection.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HiddenSimplePaletteScreen(
    combinations: List<WadaCombination>,
    wadaColors: List<WadaColor>,
    selectedCombination: WadaCombination?,
    onSelectPalette: (WadaCombination) -> Unit,
    onExit: () -> Unit,
    onBack: (() -> Unit)? = null,
    startInListView: Boolean = true,
    selectedLanguage: SupportedLanguage = SupportedLanguage.EN,
    favoritePaletteIds: Set<Int> = emptySet(),
    onToggleFavoritePalette: (WadaCombination) -> Unit = {},
    onBeforeExternalLaunch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val accessibility = LocalAccessibilityCapabilities.current
    val adaptive = LocalAdaptiveLayoutSpec.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()

    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember(startInListView) { mutableStateOf(PaletteSortMode.NUMERIC) }
    var showFavoritesOnly by remember(startInListView) { mutableStateOf(false) }
    var selectedDetailId by remember(startInListView) {
        mutableStateOf(if (startInListView) null else combinations.firstOrNull()?.id)
    }
    var activeTransitionId by remember(startInListView) {
        mutableStateOf<Int?>(null)
    }
    var pendingDetailId by remember { mutableStateOf<Int?>(null) }

    val handleToggleFavorite: (WadaCombination) -> Unit = { combo ->
        val willFavorite = combo.id !in favoritePaletteIds
        onToggleFavoritePalette(combo)
        val formattedId = AppLocaleManager.ltrIsolate(
            AppLocaleManager.formatInteger(combo.id, selectedLanguage)
        )
        val plainId = AppLocaleManager.formatInteger(combo.id, selectedLanguage)
        Toast.makeText(
            context,
            context.getString(
                if (willFavorite) R.string.toast_palette_bookmarked else R.string.toast_palette_unbookmarked,
                formattedId
            ),
            Toast.LENGTH_SHORT
        ).show()
        SystemAccessibilityBridge.announce(
            view,
            context.getString(
                if (willFavorite) R.string.a11y_announce_palette_bookmarked else R.string.a11y_announce_palette_unbookmarked,
                plainId
            )
        )
    }

    LaunchedEffect(combinations, startInListView) {
        if (!startInListView && selectedDetailId == null && combinations.isNotEmpty()) {
            selectedDetailId = combinations.first().id
        }
    }

    LaunchedEffect(pendingDetailId) {
        val target = pendingDetailId ?: return@LaunchedEffect
        // Wait one frame so only the tapped row attaches shared-element modifiers cleanly
        withFrameNanos { }
        selectedDetailId = target
        pendingDetailId = null
    }

    val isLimitExceeded = remember(searchQuery) {
        WadaColorRegistry.isPaletteIdLimitExceeded(searchQuery)
    }
    val filteredCombinations = remember(combinations, wadaColors, searchQuery, isLimitExceeded, selectedLanguage, context) {
        if (isLimitExceeded) emptyList()
        else WadaColorRegistry.filterCombinations(combinations, wadaColors, searchQuery, selectedLanguage, context)
    }

    // Precompute all palette row models once using O(1) hex lookup + cached fallback
    val rowModelsById = remember(
        combinations,
        wadaColors,
        selectedLanguage,
        context,
        accessibility.isColorCorrectionEnabled
    ) {
        val directLookup = WadaColorRegistry.buildTraditionalColorLookup(wadaColors, selectedLanguage, context)
        val fallbackCache = HashMap<String, TraditionalWadaColor>(64)
        val parsedColorCache = HashMap<String, Color>(256)

        combinations.associate { combo ->
            val parsedColors = combo.colors.map { hex ->
                parsedColorCache.getOrPut(hex) { ColorUtils.parseSafeColor(hex) }
            }
            val resolvedTraditional = combo.colors.map { hex ->
                val upper = hex.trim().uppercase()
                directLookup[upper] ?: fallbackCache.getOrPut(upper) {
                    WadaColorRegistry.findClosestTraditionalColor(hex, wadaColors, selectedLanguage, context)
                }
            }
            val subtitle = if (selectedLanguage == SupportedLanguage.EN && combo.name.isNotBlank()) {
                combo.name
            } else {
                AppLocaleManager.formatBidiSeparated(
                    resolvedTraditional.map { it.wadaName },
                    selectedLanguage
                )
            }
            val formattedId = AppLocaleManager.formatInteger(combo.id, selectedLanguage)
            val formattedPart = AppLocaleManager.formatInteger(combo.part, selectedLanguage)
            val swatchSpeech = combo.colors.mapIndexed { idx, hex ->
                AccessibilityDescriptionBuilder.describeSwatch(
                    context = context,
                    hex = hex,
                    traditional = resolvedTraditional[idx],
                    language = selectedLanguage,
                    includeFamily = accessibility.isColorCorrectionEnabled
                )
            }.joinToString(", ")
            val contrastDesc = AccessibilityDescriptionBuilder.describeContrastPair(context, combo.colors)
            val a11ySummary = context.getString(
                R.string.a11y_palette_card_desc,
                formattedId,
                formattedPart,
                swatchSpeech,
                contrastDesc
            )
            combo.id to PaletteRowUiModel(
                combination = combo,
                parsedColors = parsedColors,
                subtitle = subtitle,
                partBadgeText = context.getString(
                    R.string.recreatable_part_badge,
                    formattedPart
                ),
                a11ySummary = a11ySummary
            )
        }
    }

    val sortMetricsById = remember(combinations, wadaColors) {
        WadaColorRegistry.computePaletteSortMetrics(combinations, wadaColors)
    }

    val sortedCombinations = remember(filteredCombinations, sortMode, sortMetricsById) {
        WadaColorRegistry.sortCombinations(filteredCombinations, sortMode, sortMetricsById)
    }

    val displayedCombinations = remember(sortedCombinations, showFavoritesOnly, favoritePaletteIds) {
        if (showFavoritesOnly) {
            sortedCombinations.filter { it.id in favoritePaletteIds }
        } else {
            sortedCombinations
        }
    }

    val filteredRowModels = remember(displayedCombinations, rowModelsById) {
        displayedCombinations.mapNotNull { rowModelsById[it.id] }
    }

    // Use highest catalog ID (348) when displaying the complete Sanzo Wada collection
    val displayCatalogTotal = remember(combinations) {
        val maxId = combinations.maxOfOrNull { it.id } ?: 0
        if (combinations.size >= 346) maxOf(combinations.size, maxId) else combinations.size
    }

    // Keep list scroll at top when search query, favorites filter, or sort order changes
    LaunchedEffect(searchQuery, sortMode, showFavoritesOnly) {
        if (listState.firstVisibleItemIndex != 0 || listState.firstVisibleItemScrollOffset != 0) {
            listState.scrollToItem(0)
        }
    }

    val activeDetailCombo = remember(selectedDetailId, sortedCombinations, combinations) {
        selectedDetailId?.let { id ->
            sortedCombinations.firstOrNull { it.id == id }
                ?: combinations.firstOrNull { it.id == id }
        }
    }

    // Back gesture returns to list on compact detail view; on two-pane or list/Easter Egg returns to caller
    BackHandler {
        if (startInListView && !adaptive.isTwoPaneEnabled && activeDetailCombo != null) {
            activeTransitionId = activeDetailCombo.id
            selectedDetailId = null
        } else {
            (onBack ?: onExit).invoke()
        }
    }

    val transition = updateTransition(
        targetState = activeDetailCombo,
        label = "all_palettes_shared_transition"
    )

    // Clear activeTransitionId as soon as we settle back onto the list so scrolling stays 100% overhead-free
    LaunchedEffect(transition.isRunning, transition.currentState, transition.targetState) {
        if (!transition.isRunning && transition.currentState == null && transition.targetState == null) {
            activeTransitionId = null
        }
    }

    val savedFavoriteCountInCatalog = remember(combinations, favoritePaletteIds) {
        combinations.count { it.id in favoritePaletteIds }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("hidden_simple_palette_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        if (startInListView && adaptive.isTwoPaneEnabled) {
            val splitDetailCombo = remember(activeDetailCombo, displayedCombinations, sortedCombinations) {
                activeDetailCombo
                    ?: displayedCombinations.firstOrNull()
                    ?: sortedCombinations.firstOrNull()
            }
            val navigationList = remember(displayedCombinations, sortedCombinations, combinations, splitDetailCombo) {
                when {
                    splitDetailCombo == null -> displayedCombinations
                    displayedCombinations.any { it.id == splitDetailCombo.id } -> displayedCombinations
                    sortedCombinations.any { it.id == splitDetailCombo.id } -> sortedCombinations
                    else -> combinations
                }
            }
            val splitCurrentIndex = remember(navigationList, splitDetailCombo) {
                if (splitDetailCombo == null) 0
                else navigationList.indexOfFirst { it.id == splitDetailCombo.id }.coerceAtLeast(0)
            }
            val isUnfilteredFullCatalog = navigationList.size == combinations.size && combinations.size >= 346
            val showCatalogIdInCounter = isUnfilteredFullCatalog && sortMode == PaletteSortMode.NUMERIC

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
            ) {
                AdaptiveTwoPaneLayout(
                    startPaneWeight = 0.44f,
                    allowTabletopSplit = false,
                    startPane = {
                        AllPalettesListView(
                            totalPaletteCount = displayCatalogTotal,
                            filteredRows = filteredRowModels,
                            selectedPaletteId = splitDetailCombo?.id ?: selectedCombination?.id,
                            favoritePaletteIds = favoritePaletteIds,
                            favoriteCount = savedFavoriteCountInCatalog,
                            showFavoritesOnly = showFavoritesOnly,
                            activeTransitionId = null,
                            searchQuery = searchQuery,
                            sortMode = sortMode,
                            selectedLanguage = selectedLanguage,
                            isLimitExceeded = isLimitExceeded,
                            listState = listState,
                            sharedTransitionScope = null,
                            animatedVisibilityScope = null,
                            onSearchQueryChange = { rawInput ->
                                searchQuery = WadaColorRegistry.sanitizePaletteSearchInput(rawInput)
                            },
                            onSortModeChange = { newMode -> sortMode = newMode },
                            onToggleFavoritesOnly = {
                                val nextState = !showFavoritesOnly
                                showFavoritesOnly = nextState
                                if (nextState) {
                                    SystemAccessibilityBridge.announce(
                                        view,
                                        context.getString(
                                            R.string.a11y_announce_favorites_filter,
                                            AppLocaleManager.formatInteger(savedFavoriteCountInCatalog, selectedLanguage)
                                        )
                                    )
                                }
                            },
                            onShowAllPalettes = {
                                showFavoritesOnly = false
                                searchQuery = ""
                            },
                            onToggleFavoritePalette = handleToggleFavorite,
                            onClearSearch = { searchQuery = "" },
                            onJumpTo348 = {
                                showFavoritesOnly = false
                                searchQuery = "348"
                                focusManager.clearFocus()
                            },
                            onOpenDetail = { combo ->
                                focusManager.clearFocus()
                                selectedDetailId = combo.id
                            },
                            onExit = onExit
                        )
                    },
                    endPane = {
                        if (splitDetailCombo != null) {
                            PaletteDetailView(
                                combination = splitDetailCombo,
                                parsedColors = rowModelsById[splitDetailCombo.id]?.parsedColors
                                    ?: splitDetailCombo.colors.map { ColorUtils.parseSafeColor(it) },
                                currentIndex = splitCurrentIndex,
                                totalCount = if (isUnfilteredFullCatalog) displayCatalogTotal else navigationList.size.coerceAtLeast(1),
                                usePaletteIdInCounter = showCatalogIdInCounter,
                                wadaColors = wadaColors,
                                selectedLanguage = selectedLanguage,
                                isSelected = selectedCombination?.id == splitDetailCombo.id,
                                isFavorite = splitDetailCombo.id in favoritePaletteIds,
                                showBackToList = false,
                                enableSharedTransition = false,
                                allowInternalTwoPane = false,
                                sharedTransitionScope = null,
                                animatedVisibilityScope = null,
                                onBackToList = { selectedDetailId = null },
                                onExit = onExit,
                                onPrev = {
                                    if (splitCurrentIndex > 0) {
                                        selectedDetailId = navigationList[splitCurrentIndex - 1].id
                                    }
                                },
                                onNext = {
                                    if (splitCurrentIndex < navigationList.lastIndex) {
                                        selectedDetailId = navigationList[splitCurrentIndex + 1].id
                                    }
                                },
                                onApply = {
                                    onSelectPalette(splitDetailCombo)
                                    SystemAccessibilityBridge.announce(
                                        view,
                                        context.getString(
                                            R.string.a11y_announce_palette_applied,
                                            AppLocaleManager.formatInteger(splitDetailCombo.id, selectedLanguage)
                                        )
                                    )
                                },
                                onToggleFavorite = { handleToggleFavorite(splitDetailCombo) },
                                onExportPng = {
                                    onBeforeExternalLaunch()
                                    PaletteExportHelper.exportAndSharePalette(
                                        context,
                                        splitDetailCombo,
                                        wadaColors,
                                        selectedLanguage
                                    )
                                    Toast.makeText(
                                        context,
                                        context.getString(
                                            R.string.toast_exporting_palette,
                                            AppLocaleManager.formatInteger(splitDetailCombo.id, selectedLanguage)
                                        ),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(28.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.widthIn(max = 380.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Palette,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = stringResource(R.string.all_palettes_empty_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    },
                    singlePaneContent = {}
                )
            }
        } else {
            SharedTransitionLayout(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
            ) {
                transition.AnimatedContent(
                    transitionSpec = {
                        if (accessibility.isReducedMotionEnabled) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            (fadeIn(animationSpec = tween(240)) +
                                scaleIn(
                                    initialScale = 0.96f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )) togetherWith fadeOut(animationSpec = tween(160))
                        }
                    },
                    contentKey = { it?.id ?: -1 }
                ) { detailCombo ->
                    if (detailCombo == null) {
                        AllPalettesListView(
                            totalPaletteCount = displayCatalogTotal,
                            filteredRows = filteredRowModels,
                            selectedPaletteId = selectedCombination?.id,
                            favoritePaletteIds = favoritePaletteIds,
                            favoriteCount = savedFavoriteCountInCatalog,
                            showFavoritesOnly = showFavoritesOnly,
                            activeTransitionId = if (accessibility.isReducedMotionEnabled) null else activeTransitionId,
                            searchQuery = searchQuery,
                            sortMode = sortMode,
                            selectedLanguage = selectedLanguage,
                            isLimitExceeded = isLimitExceeded,
                            listState = listState,
                            sharedTransitionScope = this@SharedTransitionLayout,
                            animatedVisibilityScope = this@AnimatedContent,
                            onSearchQueryChange = { rawInput ->
                                searchQuery = WadaColorRegistry.sanitizePaletteSearchInput(rawInput)
                            },
                            onSortModeChange = { newMode -> sortMode = newMode },
                            onToggleFavoritesOnly = {
                                val nextState = !showFavoritesOnly
                                showFavoritesOnly = nextState
                                if (nextState) {
                                    SystemAccessibilityBridge.announce(
                                        view,
                                        context.getString(
                                            R.string.a11y_announce_favorites_filter,
                                            AppLocaleManager.formatInteger(savedFavoriteCountInCatalog, selectedLanguage)
                                        )
                                    )
                                }
                            },
                            onShowAllPalettes = {
                                showFavoritesOnly = false
                                searchQuery = ""
                            },
                            onToggleFavoritePalette = handleToggleFavorite,
                            onClearSearch = { searchQuery = "" },
                            onJumpTo348 = {
                                showFavoritesOnly = false
                                searchQuery = "348"
                                focusManager.clearFocus()
                            },
                            onOpenDetail = { combo ->
                                focusManager.clearFocus()
                                activeTransitionId = combo.id
                                pendingDetailId = combo.id
                            },
                            onExit = onExit
                        )
                    } else {
                        val navigationList = if (displayedCombinations.any { it.id == detailCombo.id }) {
                            displayedCombinations
                        } else if (sortedCombinations.any { it.id == detailCombo.id }) {
                            sortedCombinations
                        } else {
                            combinations
                        }
                        val currentIndex = navigationList.indexOfFirst { it.id == detailCombo.id }
                            .coerceAtLeast(0)

                        val isUnfilteredFullCatalog = navigationList.size == combinations.size && combinations.size >= 346
                        val showCatalogIdInCounter = isUnfilteredFullCatalog && sortMode == PaletteSortMode.NUMERIC
                        PaletteDetailView(
                            combination = detailCombo,
                            parsedColors = rowModelsById[detailCombo.id]?.parsedColors
                                ?: detailCombo.colors.map { ColorUtils.parseSafeColor(it) },
                            currentIndex = currentIndex,
                            totalCount = if (isUnfilteredFullCatalog) displayCatalogTotal else navigationList.size.coerceAtLeast(1),
                            usePaletteIdInCounter = showCatalogIdInCounter,
                            wadaColors = wadaColors,
                            selectedLanguage = selectedLanguage,
                            isSelected = selectedCombination?.id == detailCombo.id,
                            isFavorite = detailCombo.id in favoritePaletteIds,
                            showBackToList = startInListView,
                            enableSharedTransition = (activeTransitionId == detailCombo.id) && !accessibility.isReducedMotionEnabled,
                            allowInternalTwoPane = !startInListView,
                            sharedTransitionScope = this@SharedTransitionLayout,
                            animatedVisibilityScope = this@AnimatedContent,
                            onBackToList = {
                                activeTransitionId = detailCombo.id
                                selectedDetailId = null
                            },
                            onExit = onExit,
                            onPrev = {
                                if (currentIndex > 0) {
                                    val prevId = navigationList[currentIndex - 1].id
                                    activeTransitionId = prevId
                                    selectedDetailId = prevId
                                }
                            },
                            onNext = {
                                if (currentIndex < navigationList.lastIndex) {
                                    val nextId = navigationList[currentIndex + 1].id
                                    activeTransitionId = nextId
                                    selectedDetailId = nextId
                                }
                            },
                            onApply = {
                                onSelectPalette(detailCombo)
                                SystemAccessibilityBridge.announce(
                                    view,
                                    context.getString(
                                        R.string.a11y_announce_palette_applied,
                                        AppLocaleManager.formatInteger(detailCombo.id, selectedLanguage)
                                    )
                                )
                            },
                            onToggleFavorite = { handleToggleFavorite(detailCombo) },
                            onExportPng = {
                                onBeforeExternalLaunch()
                                PaletteExportHelper.exportAndSharePalette(
                                    context,
                                    detailCombo,
                                    wadaColors,
                                    selectedLanguage
                                )
                                Toast.makeText(
                                    context,
                                    context.getString(
                                        R.string.toast_exporting_palette,
                                        AppLocaleManager.formatInteger(detailCombo.id, selectedLanguage)
                                    ),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalLayoutApi::class)
@Composable
private fun AllPalettesListView(
    totalPaletteCount: Int,
    filteredRows: List<PaletteRowUiModel>,
    selectedPaletteId: Int?,
    favoritePaletteIds: Set<Int>,
    favoriteCount: Int,
    showFavoritesOnly: Boolean,
    activeTransitionId: Int?,
    searchQuery: String,
    sortMode: PaletteSortMode,
    selectedLanguage: SupportedLanguage,
    isLimitExceeded: Boolean,
    listState: LazyListState,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    onSearchQueryChange: (String) -> Unit,
    onSortModeChange: (PaletteSortMode) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onShowAllPalettes: () -> Unit,
    onToggleFavoritePalette: (WadaCombination) -> Unit,
    onClearSearch: () -> Unit,
    onJumpTo348: () -> Unit,
    onOpenDetail: (WadaCombination) -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val accessibility = LocalAccessibilityCapabilities.current
    val focusManager = LocalFocusManager.current

    var didEmitInitialSearchAnnouncement by remember { mutableStateOf(false) }
    LaunchedEffect(searchQuery, sortMode, isLimitExceeded, filteredRows.size) {
        if (!didEmitInitialSearchAnnouncement) {
            didEmitInitialSearchAnnouncement = true
            return@LaunchedEffect
        }
        val msg = when {
            isLimitExceeded -> context.getString(R.string.a11y_announce_limit_349)
            filteredRows.isEmpty() -> context.getString(R.string.a11y_announce_palettes_zero)
            else -> context.getString(
                R.string.a11y_announce_palettes_count,
                AppLocaleManager.formatInteger(filteredRows.size, selectedLanguage)
            )
        }
        SystemAccessibilityBridge.announce(view, msg)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 12.dp, bottom = 12.dp)
    ) {
        // Top App Bar: Exit button, Counter Pill, Total Badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onExit,
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                    .testTag("exit_hidden_mode_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.cd_exit_all_palettes),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }

            val counterBorder = ColorUtils.ensureHighContrastBorderColor(
                MaterialTheme.colorScheme.surfaceContainerHighest,
                MaterialTheme.colorScheme.outlineVariant,
                accessibility.isHighContrastActive,
                defaultAlpha = 0.5f
            )
            Surface(
                shape = WadaShapes.FilterPill,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(if (accessibility.isHighContrastActive) 1.5.dp else 1.dp, counterBorder),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 8.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag("hidden_palette_counter")
            ) {
                val counterLabel = when {
                    isLimitExceeded || filteredRows.isEmpty() -> stringResource(R.string.all_palettes_zero_matches)
                    searchQuery.isNotBlank() || showFavoritesOnly -> stringResource(
                        R.string.all_palettes_matches_count,
                        AppLocaleManager.formatInteger(filteredRows.size, selectedLanguage)
                    )
                    else -> stringResource(
                        R.string.all_palettes_all_count,
                        AppLocaleManager.formatInteger(totalPaletteCount.coerceAtLeast(1), selectedLanguage)
                    )
                }
                Text(
                    text = counterLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                val badgeCount = if (searchQuery.isBlank() && !showFavoritesOnly && !isLimitExceeded) {
                    totalPaletteCount
                } else {
                    filteredRows.size
                }
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = AppLocaleManager.formatInteger(badgeCount, selectedLanguage),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Pill Search Bar: Filter by palette ID (#1..#348, capped at 349) or color names
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.all_palettes_search_placeholder),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = stringResource(R.string.cd_search_palettes),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = onClearSearch,
                        modifier = Modifier.testTag("all_palettes_search_clear_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            shape = CircleShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("all_palettes_search_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Expressive Sort & Favorites Filter Pills — compact scroll on mobile, wrapping FlowRow on tablet
        AdaptiveChipStrip(
            horizontalSpacing = 6.dp,
            verticalSpacing = 2.dp,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .testTag("all_palettes_sort_bar")
        ) {
            PaletteSortPillChip(
                label = stringResource(
                    R.string.favorite_palettes_filter_chip,
                    AppLocaleManager.formatInteger(favoriteCount, selectedLanguage)
                ),
                icon = if (showFavoritesOnly) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                selected = showFavoritesOnly,
                onClick = onToggleFavoritesOnly,
                modifier = Modifier.testTag("all_palettes_favorites_filter_chip")
            )
            PaletteSortPillChip(
                label = stringResource(PaletteSortMode.NUMERIC.labelRes),
                icon = Icons.Filled.Tag,
                selected = sortMode == PaletteSortMode.NUMERIC,
                onClick = { onSortModeChange(PaletteSortMode.NUMERIC) },
                modifier = Modifier.testTag("all_palettes_sort_numeric_chip")
            )
            PaletteSortPillChip(
                label = stringResource(PaletteSortMode.MOST_FREQUENT_COLORS.labelRes),
                icon = Icons.Filled.AutoAwesome,
                selected = sortMode == PaletteSortMode.MOST_FREQUENT_COLORS,
                onClick = { onSortModeChange(PaletteSortMode.MOST_FREQUENT_COLORS) },
                modifier = Modifier.testTag("all_palettes_sort_frequent_chip")
            )
            PaletteSortPillChip(
                label = stringResource(PaletteSortMode.COLOR_HUE.labelRes),
                icon = Icons.Filled.Palette,
                selected = sortMode == PaletteSortMode.COLOR_HUE,
                onClick = { onSortModeChange(PaletteSortMode.COLOR_HUE) },
                modifier = Modifier.testTag("all_palettes_sort_hue_chip")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        when {
            totalPaletteCount == 0 -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            isLimitExceeded -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val limitSpeech = stringResource(R.string.a11y_announce_limit_349)
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                            ColorUtils.ensureHighContrastBorderColor(
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                MaterialTheme.colorScheme.outlineVariant,
                                accessibility.isHighContrastActive,
                                defaultAlpha = 0.5f
                            )
                        ),
                        tonalElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .semantics {
                                liveRegion = LiveRegionMode.Assertive
                                contentDescription = limitSpeech
                            }
                            .testTag("all_palettes_limit_349_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.limit_349_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.semantics { heading() }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.limit_349_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = onJumpTo348,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("all_palettes_jump_348_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = AppLocaleManager.ltrIsolate(stringResource(R.string.limit_349_btn)),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            filteredRows.isEmpty() && showFavoritesOnly && searchQuery.isBlank() -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .testTag("all_palettes_empty_favorites")
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.BookmarkBorder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.favorite_palettes_empty_filter_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.favorite_palettes_empty_filter_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            FilledTonalButton(
                                onClick = onShowAllPalettes,
                                shape = CircleShape,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("all_palettes_show_all_from_favorites_btn")
                            ) {
                                Text(
                                    stringResource(R.string.favorite_palettes_show_all_btn),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            filteredRows.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .testTag("all_palettes_empty_search")
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.all_palettes_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.all_palettes_empty_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            FilledTonalButton(
                                onClick = onClearSearch,
                                shape = CircleShape,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("all_palettes_clear_search_empty_btn")
                            ) {
                                Text(
                                    stringResource(R.string.all_palettes_clear_search_btn),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("all_palettes_list")
                ) {
                    items(
                        items = filteredRows,
                        key = { it.combination.id },
                        contentType = { "palette_row" }
                    ) { rowModel ->
                        val combo = rowModel.combination
                        PaletteListCardItem(
                            rowModel = rowModel,
                            selectedLanguage = selectedLanguage,
                            isSelected = selectedPaletteId == combo.id,
                            isFavorite = combo.id in favoritePaletteIds,
                            enableSharedTransition = activeTransitionId == combo.id,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            onClick = { onOpenDetail(combo) },
                            onToggleFavorite = { onToggleFavoritePalette(combo) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaletteSortPillChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = if (selected) Icons.Filled.Check else icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun PaletteListCardItem(
    rowModel: PaletteRowUiModel,
    selectedLanguage: SupportedLanguage,
    isSelected: Boolean,
    isFavorite: Boolean,
    enableSharedTransition: Boolean,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val combination = rowModel.combination
    val formattedId = AppLocaleManager.formatInteger(combination.id, selectedLanguage)

    val useShared = enableSharedTransition && sharedTransitionScope != null && animatedVisibilityScope != null
    val cardSharedModifier = if (useShared) {
        with(sharedTransitionScope!!) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "palette_card_${combination.id}"),
                animatedVisibilityScope = animatedVisibilityScope!!,
                boundsTransform = { _, _ ->
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                },
                clipInOverlayDuringTransition = OverlayClip(LIST_CARD_SHAPE)
            )
        }
    } else {
        Modifier
    }

    val titleSharedModifier = if (useShared) {
        with(sharedTransitionScope!!) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "palette_title_${combination.id}"),
                animatedVisibilityScope = animatedVisibilityScope!!
            )
        }
    } else {
        Modifier
    }

    val barSharedModifier = if (useShared) {
        with(sharedTransitionScope!!) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "palette_bar_${combination.id}"),
                animatedVisibilityScope = animatedVisibilityScope!!,
                boundsTransform = { _, _ ->
                    spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                },
                clipInOverlayDuringTransition = OverlayClip(CircleShape)
            )
        }
    } else {
        Modifier
    }

        // Flat tonal Surface (zero hardware shadow elevation) for crisp 60–144Hz scrolling
        val accessibility = LocalAccessibilityCapabilities.current
        val cardSurfaceColor = if (isSelected) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
        val activePrefix = stringResource(R.string.a11y_palette_active_prefix)
        val fullCardSummary = if (isSelected) "$activePrefix. ${rowModel.a11ySummary}" else rowModel.a11ySummary
        val bookmarkActionLabel = stringResource(
            if (isFavorite) R.string.a11y_action_unbookmark_palette else R.string.a11y_action_bookmark_palette
        )

        Surface(
            onClick = onClick,
            shape = LIST_CARD_SHAPE,
            color = cardSurfaceColor,
            border = BorderStroke(
                width = if (isSelected) 2.dp else if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    ColorUtils.ensureHighContrastBorderColor(
                        cardSurfaceColor,
                        MaterialTheme.colorScheme.outlineVariant,
                        accessibility.isHighContrastActive,
                        defaultAlpha = 0.45f
                    )
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(cardSharedModifier)
                .semantics {
                    selected = isSelected
                    contentDescription = fullCardSummary
                    customActions = listOf(
                        CustomAccessibilityAction(bookmarkActionLabel) {
                            onToggleFavorite()
                            true
                        }
                    )
                }
                .testTag("hidden_palette_card_${combination.id}")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 13.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(R.string.palette_number_title, formattedId),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = titleSharedModifier
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = rowModel.partBadgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (isSelected) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.cd_active_palette),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier
                                        .padding(3.dp)
                                        .size(12.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("palette_favorite_btn_${combination.id}")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = stringResource(
                                    if (isFavorite) R.string.cd_bookmarked_palette else R.string.cd_bookmark_palette
                                ),
                                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_open_palette, formattedId),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (rowModel.subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = rowModel.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (rowModel.parsedColors.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))

                    PaletteColorPreviewBar(
                        colors = rowModel.parsedColors,
                        modifier = Modifier
                            .then(barSharedModifier)
                            .testTag("palette_preview_bar_${combination.id}")
                    )
                }
            }
        }
}

@Composable
private fun PaletteColorPreviewBar(
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    val accessibility = LocalAccessibilityCapabilities.current
    val outlineColor = ColorUtils.ensureHighContrastBorderColor(
        MaterialTheme.colorScheme.surfaceContainerLow,
        MaterialTheme.colorScheme.outlineVariant,
        accessibility.isHighContrastActive,
        defaultAlpha = 0.45f
    )
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(CircleShape)
            .border(if (accessibility.isHighContrastActive) 1.25.dp else 0.75.dp, outlineColor, CircleShape)
    ) {
        val segments = computePaletteBarSegments(colors.size, size.width, isRtl)
        for (segment in segments) {
            drawRect(
                color = colors[segment.colorIndex],
                topLeft = Offset(segment.left, 0f),
                size = Size(segment.width, size.height)
            )
            // Under OS Daltonizer color correction, draw crisp contrasting divider ticks between swatches
            if (accessibility.isColorCorrectionEnabled && segment.left > 0.5f) {
                drawLine(
                    color = ColorUtils.getContrastingTextColor(colors[segment.colorIndex]).copy(alpha = 0.55f),
                    start = Offset(segment.left, 0f),
                    end = Offset(segment.left, size.height),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun PaletteDetailView(
    combination: WadaCombination,
    parsedColors: List<Color>,
    currentIndex: Int,
    totalCount: Int,
    usePaletteIdInCounter: Boolean,
    wadaColors: List<WadaColor>,
    selectedLanguage: SupportedLanguage,
    isSelected: Boolean,
    isFavorite: Boolean,
    showBackToList: Boolean,
    enableSharedTransition: Boolean,
    allowInternalTwoPane: Boolean = false,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    onBackToList: () -> Unit,
    onExit: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onApply: () -> Unit,
    onToggleFavorite: () -> Unit,
    onExportPng: () -> Unit
) {
    val context = LocalContext.current
    val accessibility = LocalAccessibilityCapabilities.current
    val adaptive = LocalAdaptiveLayoutSpec.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val localizedComboTitle = remember(combination, wadaColors, selectedLanguage, context) {
        WadaColorLocalizer.localizedCombinationName(combination, wadaColors, selectedLanguage, context)
    }
    val useShared = enableSharedTransition && sharedTransitionScope != null && animatedVisibilityScope != null
    val cardSharedModifier = if (useShared) {
        with(sharedTransitionScope!!) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "palette_card_${combination.id}"),
                animatedVisibilityScope = animatedVisibilityScope!!,
                boundsTransform = { _, _ ->
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                },
                clipInOverlayDuringTransition = OverlayClip(DETAIL_CARD_SHAPE)
            )
        }
    } else {
        Modifier
    }

    val titleSharedModifier = if (useShared) {
        with(sharedTransitionScope!!) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "palette_title_${combination.id}"),
                animatedVisibilityScope = animatedVisibilityScope!!
            )
        }
    } else {
        Modifier
    }

    val barSharedModifier = if (useShared) {
        with(sharedTransitionScope!!) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "palette_bar_${combination.id}"),
                animatedVisibilityScope = animatedVisibilityScope!!,
                boundsTransform = { _, _ ->
                    spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                },
                clipInOverlayDuringTransition = OverlayClip(CircleShape)
            )
        }
    } else {
        Modifier
    }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (keyEvent.key) {
                        Key.DirectionLeft -> {
                            if (isRtl) {
                                if (currentIndex < totalCount - 1) {
                                    onNext()
                                    true
                                } else false
                            } else {
                                if (currentIndex > 0) {
                                    onPrev()
                                    true
                                } else false
                            }
                        }
                        Key.DirectionRight -> {
                            if (isRtl) {
                                if (currentIndex > 0) {
                                    onPrev()
                                    true
                                } else false
                            } else {
                                if (currentIndex < totalCount - 1) {
                                    onNext()
                                    true
                                } else false
                            }
                        }
                        else -> false
                    }
                }
                .padding(top = 12.dp, bottom = 24.dp)
        ) {
            // Top Bar: Back to List (or Exit in Easter Egg) + Counter + Part Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackToList) {
                    IconButton(
                        onClick = onBackToList,
                        modifier = Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                            .testTag("palette_detail_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_to_all_palettes),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = onExit,
                        modifier = Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                            .testTag("exit_hidden_mode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_exit_simple_mode),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    shape = WadaShapes.FilterPill,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    border = BorderStroke(
                        if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                        ColorUtils.ensureHighContrastBorderColor(
                            MaterialTheme.colorScheme.surfaceContainerHighest,
                            MaterialTheme.colorScheme.outlineVariant,
                            accessibility.isHighContrastActive,
                            defaultAlpha = 0.5f
                        )
                    ),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(horizontal = 8.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("hidden_palette_counter")
                ) {
                    val displayedNumber = if (usePaletteIdInCounter) combination.id else currentIndex + 1
                    Text(
                        text = stringResource(
                            R.string.palette_x_of_y,
                            AppLocaleManager.formatInteger(displayedNumber, selectedLanguage),
                            AppLocaleManager.formatInteger(totalCount, selectedLanguage)
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(
                                R.string.recreatable_part_badge,
                                AppLocaleManager.formatInteger(combination.part, selectedLanguage)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val applyActionLabel = stringResource(R.string.a11y_action_apply_palette)
            val exportActionLabel = stringResource(R.string.a11y_action_export_png)
            val detailBookmarkLabel = stringResource(
                if (isFavorite) R.string.a11y_action_unbookmark_palette else R.string.a11y_action_bookmark_palette
            )
            val lore = remember(combination.id, wadaColors, selectedLanguage, context) {
                PaletteExportHelper.getHarmonyLoreForPalette(
                    combination = combination,
                    wadaColors = wadaColors,
                    context = context,
                    language = selectedLanguage
                )
            }

            @Composable
            fun DetailHeroCard(cardModifier: Modifier) {
                Surface(
                    shape = DETAIL_CARD_SHAPE,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected || accessibility.isHighContrastActive) 2.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            ColorUtils.ensureHighContrastBorderColor(
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.outlineVariant,
                                accessibility.isHighContrastActive,
                                defaultAlpha = 0.5f
                            )
                        }
                    ),
                    tonalElevation = 2.dp,
                    modifier = cardModifier
                        .then(cardSharedModifier)
                        .semantics {
                            customActions = listOf(
                                CustomAccessibilityAction(applyActionLabel) {
                                    onApply()
                                    true
                                },
                                CustomAccessibilityAction(detailBookmarkLabel) {
                                    onToggleFavorite()
                                    true
                                },
                                CustomAccessibilityAction(exportActionLabel) {
                                    onExportPng()
                                    true
                                }
                            )
                        }
                        .testTag("palette_detail_view_${combination.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(
                                        R.string.palette_number_title,
                                        AppLocaleManager.formatInteger(combination.id, selectedLanguage)
                                    ),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = titleSharedModifier.semantics { heading() }
                                )
                                if (localizedComboTitle.isNotBlank()) {
                                    Text(
                                        text = localizedComboTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = onToggleFavorite,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(
                                            if (isFavorite) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            CircleShape
                                        )
                                        .testTag("hidden_palette_favorite_btn_${combination.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = stringResource(
                                            if (isFavorite) R.string.cd_bookmarked_palette else R.string.cd_bookmark_palette
                                        ),
                                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }

                                IconButton(
                                    onClick = onExportPng,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
                                        .testTag("hidden_palette_export_btn_${combination.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.IosShare,
                                        contentDescription = stringResource(R.string.cd_export_palette_png),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (parsedColors.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))

                            PaletteColorPreviewBar(
                                colors = parsedColors,
                                modifier = Modifier
                                    .height(16.dp)
                                    .then(barSharedModifier)
                                    .testTag("palette_preview_bar_${combination.id}")
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Full-height color swatch breakdown
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            combination.colors.forEachIndexed { idx, hex ->
                                val parsedColor = parsedColors.getOrElse(idx) { ColorUtils.parseSafeColor(hex) }
                                val textColor = ColorUtils.getContrastingTextColor(parsedColor)
                                val traditional = remember(hex, wadaColors, selectedLanguage, context) {
                                    WadaColorRegistry.findClosestTraditionalColor(hex, wadaColors, selectedLanguage, context)
                                }
                                val swatchSpokenDesc = remember(hex, traditional, selectedLanguage, accessibility.isColorCorrectionEnabled, context) {
                                    AccessibilityDescriptionBuilder.describeSwatch(
                                        context = context,
                                        hex = hex,
                                        traditional = traditional,
                                        language = selectedLanguage,
                                        includeFamily = accessibility.isColorCorrectionEnabled
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = parsedColor,
                                    border = BorderStroke(
                                        if (accessibility.isHighContrastActive) 1.5.dp else 0.5.dp,
                                        Color.Black.copy(alpha = if (accessibility.isHighContrastActive) 0.45f else 0.12f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .semantics(mergeDescendants = true) {
                                            contentDescription = swatchSpokenDesc
                                        }
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        DaltonizerSwatchPatternOverlay(hexColor = hex)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 16.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = traditional.wadaName,
                                                    color = textColor,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (traditional.japaneseRomaji.isNotBlank() || traditional.japaneseKanji.isNotBlank()) {
                                                    Text(
                                                        text = AppLocaleManager.formatBidiSeparated(
                                                            parts = listOf(traditional.japaneseRomaji, traditional.japaneseKanji),
                                                            language = selectedLanguage
                                                        ),
                                                        color = textColor.copy(alpha = 0.85f),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }

                                            Surface(
                                                shape = WadaShapes.FilterPill,
                                                color = textColor.copy(alpha = 0.18f),
                                                modifier = Modifier.padding(start = 8.dp)
                                            ) {
                                                Text(
                                                    text = AppLocaleManager.ltrIsolate(hex.uppercase()),
                                                    color = textColor,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = FontFamily.Monospace,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = lore.harmonyType,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            @Composable
            fun DetailNavigationFooter(footerModifier: Modifier) {
                Row(
                    modifier = footerModifier,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = onPrev,
                        enabled = currentIndex > 0,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hidden_palette_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_previous_palette)
                        )
                    }

                    Button(
                        onClick = onApply,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            contentColor = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                            .heightIn(min = 48.dp)
                            .testTag("hidden_palette_apply_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSelected) {
                                stringResource(R.string.hidden_selected_palette)
                            } else {
                                stringResource(R.string.hidden_apply_palette)
                            },
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalIconButton(
                        onClick = onNext,
                        enabled = currentIndex < totalCount - 1,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hidden_palette_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = stringResource(R.string.cd_next_palette)
                        )
                    }
                }
            }

            if (allowInternalTwoPane && (adaptive.isTwoPaneEnabled || adaptive.isTabletopPosture)) {
                AdaptiveTwoPaneLayout(
                    allowTabletopSplit = true,
                    startPaneWeight = 0.56f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = adaptive.horizontalPaddingDp),
                    singlePaneContent = {},
                    startPane = {
                        DetailHeroCard(cardModifier = Modifier.fillMaxSize())
                    },
                    endPane = {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = DETAIL_CARD_SHAPE,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                                    ColorUtils.ensureHighContrastBorderColor(
                                        MaterialTheme.colorScheme.surfaceContainerLow,
                                        MaterialTheme.colorScheme.outlineVariant,
                                        accessibility.isHighContrastActive,
                                        defaultAlpha = 0.45f
                                    )
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(20.dp),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = lore.harmonyType,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = lore.principle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = lore.description,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (lore.applicationAdvice.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = lore.applicationAdvice,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            DetailNavigationFooter(footerModifier = Modifier.fillMaxWidth())
                        }
                    }
                )
            } else {
                DetailHeroCard(
                    cardModifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 20.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                DetailNavigationFooter(
                    footerModifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                )
            }
        }
}
