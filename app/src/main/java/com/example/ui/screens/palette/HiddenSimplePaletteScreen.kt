package com.example.ui.screens.palette

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.WadaColor
import com.example.data.WadaCombination
import com.example.ui.theme.WadaShapes
import com.example.util.AppLocaleManager
import com.example.util.ColorUtils
import com.example.util.PaletteExportHelper
import com.example.util.PaletteSortMode
import com.example.util.SupportedLanguage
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
    val partBadgeText: String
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()

    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember(startInListView) { mutableStateOf(PaletteSortMode.NUMERIC) }
    var selectedDetailId by remember(startInListView) {
        mutableStateOf(if (startInListView) null else combinations.firstOrNull()?.id)
    }
    var activeTransitionId by remember(startInListView) {
        mutableStateOf<Int?>(null)
    }
    var pendingDetailId by remember { mutableStateOf<Int?>(null) }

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
    val rowModelsById = remember(combinations, wadaColors, selectedLanguage, context) {
        val directLookup = WadaColorRegistry.buildTraditionalColorLookup(wadaColors, selectedLanguage, context)
        val fallbackCache = HashMap<String, TraditionalWadaColor>(64)
        val parsedColorCache = HashMap<String, Color>(256)

        combinations.associate { combo ->
            val parsedColors = combo.colors.map { hex ->
                parsedColorCache.getOrPut(hex) { ColorUtils.parseSafeColor(hex) }
            }
            val subtitle = if (selectedLanguage == SupportedLanguage.EN && combo.name.isNotBlank()) {
                combo.name
            } else {
                combo.colors.joinToString(" • ") { hex ->
                    val upper = hex.trim().uppercase()
                    directLookup[upper]?.wadaName ?: fallbackCache.getOrPut(upper) {
                        WadaColorRegistry.findClosestTraditionalColor(hex, wadaColors, selectedLanguage, context)
                    }.wadaName
                }
            }
            combo.id to PaletteRowUiModel(
                combination = combo,
                parsedColors = parsedColors,
                subtitle = subtitle,
                partBadgeText = context.getString(
                    R.string.recreatable_part_badge,
                    AppLocaleManager.formatInteger(combo.part, selectedLanguage)
                )
            )
        }
    }

    val sortMetricsById = remember(combinations, wadaColors) {
        WadaColorRegistry.computePaletteSortMetrics(combinations, wadaColors)
    }

    val sortedCombinations = remember(filteredCombinations, sortMode, sortMetricsById) {
        WadaColorRegistry.sortCombinations(filteredCombinations, sortMode, sortMetricsById)
    }

    val filteredRowModels = remember(sortedCombinations, rowModelsById) {
        sortedCombinations.mapNotNull { rowModelsById[it.id] }
    }

    // Use highest catalog ID (348) when displaying the complete Sanzo Wada collection
    val displayCatalogTotal = remember(combinations) {
        val maxId = combinations.maxOfOrNull { it.id } ?: 0
        if (combinations.size >= 346) maxOf(combinations.size, maxId) else combinations.size
    }

    // Keep list scroll at top when search query or sort order changes
    LaunchedEffect(searchQuery, sortMode) {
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

    // Back gesture from detail view returns smoothly to the All Palettes list when started in list view;
    // back gesture from the list view (or Easter Egg) calls onBack / onExit.
    BackHandler {
        if (startInListView && activeDetailCombo != null) {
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

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("hidden_simple_palette_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        SharedTransitionLayout(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
        ) {
            transition.AnimatedContent(
                transitionSpec = {
                    (fadeIn(animationSpec = tween(240)) +
                        scaleIn(
                            initialScale = 0.96f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )) togetherWith fadeOut(animationSpec = tween(160))
                },
                contentKey = { it?.id ?: -1 }
            ) { detailCombo ->
                if (detailCombo == null) {
                    AllPalettesListView(
                        totalPaletteCount = displayCatalogTotal,
                        filteredRows = filteredRowModels,
                        selectedPaletteId = selectedCombination?.id,
                        activeTransitionId = activeTransitionId,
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
                        onClearSearch = { searchQuery = "" },
                        onJumpTo348 = {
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
                    val navigationList = if (sortedCombinations.any { it.id == detailCombo.id }) {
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
                        showBackToList = startInListView,
                        enableSharedTransition = activeTransitionId == detailCombo.id,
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
                        onApply = { onSelectPalette(detailCombo) },
                        onExportPng = {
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

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AllPalettesListView(
    totalPaletteCount: Int,
    filteredRows: List<PaletteRowUiModel>,
    selectedPaletteId: Int?,
    activeTransitionId: Int?,
    searchQuery: String,
    sortMode: PaletteSortMode,
    selectedLanguage: SupportedLanguage,
    isLimitExceeded: Boolean,
    listState: LazyListState,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onSearchQueryChange: (String) -> Unit,
    onSortModeChange: (PaletteSortMode) -> Unit,
    onClearSearch: () -> Unit,
    onJumpTo348: () -> Unit,
    onOpenDetail: (WadaCombination) -> Unit,
    onExit: () -> Unit
) {
    val focusManager = LocalFocusManager.current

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

            Surface(
                shape = WadaShapes.FilterPill,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.testTag("hidden_palette_counter")
            ) {
                val counterLabel = when {
                    isLimitExceeded || filteredRows.isEmpty() -> stringResource(R.string.all_palettes_zero_matches)
                    searchQuery.isNotBlank() -> stringResource(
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
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                val badgeCount = if (searchQuery.isBlank() && !isLimitExceeded) {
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

        // Expressive Sort Pills: Default (# ID), Most Frequent Colors, or Color Hue
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .testTag("all_palettes_sort_bar"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        tonalElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .testTag("all_palettes_limit_349_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = stringResource(R.string.limit_349_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.limit_349_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(22.dp))
                            Button(
                                onClick = onJumpTo348,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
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

            filteredRows.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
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
                            enableSharedTransition = activeTransitionId == combo.id,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            onClick = { onOpenDetail(combo) }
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
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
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
    enableSharedTransition: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onClick: () -> Unit
) {
    val combination = rowModel.combination
    val formattedId = AppLocaleManager.formatInteger(combination.id, selectedLanguage)

    with(sharedTransitionScope) {
        val cardSharedModifier = if (enableSharedTransition) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "palette_card_${combination.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ ->
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                },
                clipInOverlayDuringTransition = OverlayClip(LIST_CARD_SHAPE)
            )
        } else {
            Modifier
        }

        val titleSharedModifier = if (enableSharedTransition) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "palette_title_${combination.id}"),
                animatedVisibilityScope = animatedVisibilityScope
            )
        } else {
            Modifier
        }

        val barSharedModifier = if (enableSharedTransition) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "palette_bar_${combination.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ ->
                    spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                },
                clipInOverlayDuringTransition = OverlayClip(CircleShape)
            )
        } else {
            Modifier
        }

        // Flat tonal Surface (zero hardware shadow elevation) for crisp 60–144Hz scrolling
        Surface(
            onClick = onClick,
            shape = LIST_CARD_SHAPE,
            color = if (isSelected) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = BorderStroke(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(cardSharedModifier)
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

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.cd_open_palette, formattedId),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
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
}

@Composable
private fun PaletteColorPreviewBar(
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(CircleShape)
            .border(0.75.dp, outlineColor, CircleShape)
    ) {
        if (colors.isEmpty()) return@Canvas
        val segmentWidth = size.width / colors.size
        for (index in colors.indices) {
            val left = index * segmentWidth
            val width = if (index == colors.lastIndex) size.width - left else segmentWidth + 0.75f
            drawRect(
                color = colors[index],
                topLeft = Offset(left, 0f),
                size = Size(width, size.height)
            )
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
    showBackToList: Boolean,
    enableSharedTransition: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onBackToList: () -> Unit,
    onExit: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onApply: () -> Unit,
    onExportPng: () -> Unit
) {
    val context = LocalContext.current
    val localizedComboTitle = remember(combination, wadaColors, selectedLanguage, context) {
        WadaColorLocalizer.localizedCombinationName(combination, wadaColors, selectedLanguage, context)
    }
    with(sharedTransitionScope) {
        val cardSharedModifier = if (enableSharedTransition) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "palette_card_${combination.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ ->
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                },
                clipInOverlayDuringTransition = OverlayClip(DETAIL_CARD_SHAPE)
            )
        } else {
            Modifier
        }

        val titleSharedModifier = if (enableSharedTransition) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "palette_title_${combination.id}"),
                animatedVisibilityScope = animatedVisibilityScope
            )
        } else {
            Modifier
        }

        val barSharedModifier = if (enableSharedTransition) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "palette_bar_${combination.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ ->
                    spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                },
                clipInOverlayDuringTransition = OverlayClip(CircleShape)
            )
        } else {
            Modifier
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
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
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("hidden_palette_counter")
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

            // Expanded Palette Detail Card (connected via sharedBounds/sharedElement)
            Surface(
                shape = DETAIL_CARD_SHAPE,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 20.dp)
                    .then(cardSharedModifier)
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
                                modifier = titleSharedModifier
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

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = parsedColor,
                                border = BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.12f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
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
                                                text = "${traditional.japaneseRomaji} • ${traditional.japaneseKanji}",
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

                    Spacer(modifier = Modifier.height(10.dp))

                    val lore = remember(combination.id, wadaColors, selectedLanguage, context) {
                        PaletteExportHelper.getHarmonyLoreForPalette(
                            combination = combination,
                            wadaColors = wadaColors,
                            context = context,
                            language = selectedLanguage
                        )
                    }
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

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom Footer: Previous, Apply, Next
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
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
                        .height(48.dp)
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
                        fontWeight = FontWeight.SemiBold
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
    }
}
