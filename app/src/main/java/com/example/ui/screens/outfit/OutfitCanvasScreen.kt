package com.example.ui.screens.outfit

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.IosShare
import com.example.data.ClothingItem
import com.example.data.CustomPalette
import com.example.data.WadaColor
import com.example.data.WadaCombination
import com.example.data.WardrobeSeason
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.ui.components.AdaptiveChipStrip
import com.example.ui.components.AdaptiveTwoPaneLayout
import com.example.ui.components.DailyStyleInspirationCard
import com.example.ui.components.DaltonizerSwatchPatternOverlay
import com.example.ui.components.DirectionalCircularGauge
import com.example.ui.components.MinimalistGalleryEmptyState
import com.example.ui.screens.dialogs.FavoritePalettesSheet
import com.example.ui.screens.dialogs.LookbookAndWearSheetDialog
import com.example.ui.screens.dialogs.PaletteHarmonyInfoDialog
import com.example.ui.screens.dialogs.SaveOutfitDialog
import com.example.ui.theme.WadaShapes
import com.example.util.AccessibilityDescriptionBuilder
import com.example.util.AppLocaleManager
import com.example.util.ColorMatcher
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.LocalAdaptiveLayoutSpec
import com.example.util.PaletteExportHelper
import com.example.util.SupportedLanguage
import com.example.util.SystemAccessibilityBridge
import com.example.util.WadaColorLocalizer
import com.example.util.WeatherService
import com.example.util.accessibleEnterTransition
import com.example.util.accessibleExitTransition
import com.example.util.accessibleTween
import com.example.viewmodel.OutfitRecommendation
import com.example.viewmodel.WardrobeViewModel

/**
 * OutfitCanvasScreen provides the streamlined, minimalist styling workspace for Wada.
 *
 * Material 3 Expressive Refinement:
 * - Minimalist Hero Card: Unifies active palette swatches and harmony score in a clean, compact footprint.
 * - Compact Layer Chips: Shows Tops, Bottoms, Shoes, and Accessories as interactive M3 Chips.
 * - Expandable Details: Offers deeper CIELAB perceptual science insights without visual clutter.
 * - Wada Palette History: Instant access via dedicated history icon buttons in the header & palette bar.
 * - M3 Buttons & FilterChips for combination browsing adhering to official Material 3 specs.
 *
 * @param viewModel The shared wardrobe state coordinator
 * @param onNavigateToCloset Callback to view the full wardrobe closet
 * @param onNavigateToDigitizer Callback to launch the camera color digitizer
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OutfitCanvasScreen(
    viewModel: WardrobeViewModel,
    onNavigateToCloset: () -> Unit,
    onNavigateToDigitizer: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenHiddenPaletteMode: () -> Unit = {},
    onBrowseAllPalettes: () -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val allClothing by viewModel.allClothing.collectAsState()
    val selectedCombination by viewModel.selectedCombination.collectAsState()
    val dailyInspiration by viewModel.dailyInspiration.collectAsState()
    val selectedGarment by viewModel.selectedGarment.collectAsState()
    val recommendation by viewModel.outfitRecommendations.collectAsState()
    val themeSetting by viewModel.themeSetting.collectAsState()
    val weatherEnabled by viewModel.weatherEnabled.collectAsState()
    val weatherState by viewModel.weatherState.collectAsState()
    val selectedLanguage by viewModel.selectedLanguage.collectAsState()
    val favoritePaletteIds by viewModel.favoritePaletteIds.collectAsState()
    val favoritePalettes by viewModel.favoritePalettes.collectAsState()
    val activeSeasonFilter by viewModel.activeSeasonFilter.collectAsState()
    val savedOutfits by viewModel.savedOutfits.collectAsState()
    val wearLogEntries by viewModel.wearLogEntries.collectAsState()

    val toggleFavoriteWithFeedback: (WadaCombination) -> Unit = { combo ->
        val willFavorite = combo.id !in favoritePaletteIds
        viewModel.toggleFavoritePalette(combo)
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

    val coarseLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.enableWeatherSuggestions(context)
        } else {
            viewModel.disableWeatherSuggestions()
            Toast.makeText(
                context,
                context.getString(R.string.toast_location_declined),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Only fetch weather if the user has already opted in
    LaunchedEffect(weatherEnabled, dailyInspiration != null) {
        if (weatherEnabled && dailyInspiration != null) {
            viewModel.fetchWeatherIfEnabled(context)
        }
    }

    var showHarmonyInfoDialog by remember { mutableStateOf(false) }
    var showFavoritePalettesSheet by remember { mutableStateOf(false) }
    var showSaveOutfitDialog by remember { mutableStateOf(false) }
    var showLookbookSheet by remember { mutableStateOf(false) }
    val wadaColors by viewModel.wadaColors.collectAsState()
    var isDetailsExpanded by remember { mutableStateOf(false) }

    // Calculate CIELAB Delta-E distances between outfit garments and palette colors
    val harmonyAssessment = remember(recommendation, selectedCombination, selectedLanguage, context) {
        val distances = mutableListOf<Double>()
        val combo = selectedCombination
        if (combo != null && recommendation != null) {
            val pieces = listOfNotNull(
                recommendation?.top,
                recommendation?.bottom,
                recommendation?.shoes,
                recommendation?.accessory
            )
            pieces.forEachIndexed { index, garment ->
                val targetHex = combo.colors.getOrNull(index % combo.colors.size)
                if (targetHex != null) {
                    val deltaE = ColorMatcher.calculateDeltaEFromHex(garment.hexColor, targetHex)
                    distances.add(deltaE)
                }
            }
        }
        ColorUtils.assessOutfitHarmony(distances, context)
    }

    val adaptive = LocalAdaptiveLayoutSpec.current

    val heroOrEmptyBlock: @Composable () -> Unit = {
        if (allClothing.isEmpty()) {
            MinimalistGalleryEmptyState(
                title = stringResource(R.string.outfit_empty_title),
                subtitle = stringResource(R.string.outfit_empty_subtitle),
                primaryButtonText = stringResource(R.string.outfit_empty_cta),
                onPrimaryClick = onNavigateToDigitizer,
                secondaryButtonText = null,
                onSecondaryClick = null
            )
        } else {
            selectedCombination?.let { combo ->
                MinimalistMatchHeroCard(
                    combo = combo,
                    wadaColors = wadaColors,
                    selectedLanguage = selectedLanguage,
                    assessment = harmonyAssessment,
                    recommendation = recommendation,
                    selectedGarment = selectedGarment,
                    isExpanded = isDetailsExpanded,
                    isFavorite = combo.id in favoritePaletteIds,
                    onToggleExpand = { isDetailsExpanded = !isDetailsExpanded },
                    onNavigateToCloset = onNavigateToCloset,
                    onSelectGarment = { viewModel.selectGarment(it) },
                    onToggleFavorite = { toggleFavoriteWithFeedback(combo) },
                    onShowInfo = { showHarmonyInfoDialog = true },
                    onExportPng = {
                        viewModel.suppressNextBackgroundPrompt()
                        PaletteExportHelper.exportAndSharePalette(context, combo, wadaColors, selectedLanguage)
                        val formattedId = AppLocaleManager.ltrIsolate(
                            AppLocaleManager.formatInteger(combo.id, selectedLanguage)
                        )
                        Toast.makeText(
                            context,
                            context.getString(R.string.toast_exporting_palette, formattedId),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onSaveLook = { showSaveOutfitDialog = true },
                    onWoreToday = {
                        viewModel.logWornToday(
                            recommendation = recommendation,
                            combo = combo
                        )
                        Toast.makeText(
                            context,
                            context.getString(R.string.toast_wore_today_logged),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        }
    }

    val showQuickBar = favoritePalettes.isNotEmpty() || (allClothing.isNotEmpty() && selectedCombination != null)

    val quickBarBlock: @Composable () -> Unit = {
        FavoritePalettesQuickBar(
            favoritePalettes = favoritePalettes,
            selectedCombination = selectedCombination,
            wadaColors = wadaColors,
            selectedLanguage = selectedLanguage,
            onSelectCombination = { combo ->
                viewModel.selectCombination(combo)
                SystemAccessibilityBridge.announce(
                    view,
                    context.getString(
                        R.string.a11y_announce_palette_applied,
                        AppLocaleManager.formatInteger(combo.id, selectedLanguage)
                    )
                )
            },
            onToggleFavorite = toggleFavoriteWithFeedback,
            onBookmarkCurrent = {
                selectedCombination?.let { toggleFavoriteWithFeedback(it) }
            },
            onOpenSheet = { showFavoritePalettesSheet = true },
            onBrowsePalettes = onBrowseAllPalettes
        )
    }

    val dailyInspirationBlock: @Composable (DailyInspirationState: com.example.viewmodel.DailyInspirationState) -> Unit = { dailyState ->
        DailyStyleInspirationCard(
            combination = dailyState.combination,
            displayedColors = dailyState.displayedColors,
            wadaColors = wadaColors,
            isApplied = selectedCombination?.id == dailyState.combination.id,
            onApplyPalette = {
                viewModel.selectCombination(dailyState.combination)
                val formattedId = AppLocaleManager.ltrIsolate(
                    AppLocaleManager.formatInteger(dailyState.combination.id, selectedLanguage)
                )
                val plainId = AppLocaleManager.formatInteger(dailyState.combination.id, selectedLanguage)
                SystemAccessibilityBridge.announce(
                    view,
                    context.getString(R.string.a11y_announce_palette_applied, plainId)
                )
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_applied_daily_palette, formattedId),
                    Toast.LENGTH_SHORT
                ).show()
            },
            selectedLanguage = selectedLanguage,
            weatherEnabled = weatherEnabled,
            weatherState = weatherState,
            weatherMatches = dailyState.weatherMatches,
            weatherAdvice = dailyState.weatherAdvice,
            onEnableWeather = {
                if (WeatherService.hasCoarseLocationPermission(context)) {
                    viewModel.enableWeatherSuggestions(context)
                } else {
                    viewModel.suppressNextBackgroundPrompt()
                    coarseLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
            },
            onRefreshWeather = { viewModel.fetchWeatherIfEnabled(context, forceRefresh = true) },
            onDisableWeather = { viewModel.disableWeatherSuggestions() },
            onSelectMatchedGarment = { item ->
                viewModel.selectGarment(item)
                val localizedCat = WadaColorLocalizer.localizedCategory(context, item.category)
                Toast.makeText(
                    context,
                    context.getString(
                        R.string.toast_anchored_garment,
                        localizedCat,
                        AppLocaleManager.ltrIsolate(item.hexColor)
                    ),
                    Toast.LENGTH_SHORT
                ).show()
            },
            isFavorite = dailyState.combination.id in favoritePaletteIds,
            onToggleFavorite = { toggleFavoriteWithFeedback(dailyState.combination) }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptive.horizontalPaddingDp)
            .testTag("outfit_canvas_screen")
    ) {
        // 1. Top Action Bar with adaptive Looks Brand Icon (7-tap Easter egg)
        val isLightMode = when (themeSetting) {
            "LIGHT" -> true
            "DARK" -> false
            else -> ColorUtils.isLightColor(MaterialTheme.colorScheme.background)
        }
        val looksIconColor = if (isLightMode) Color(0xFF000000) else Color(0xFFFFFFFF)

        var secretTapCount by remember { mutableIntStateOf(0) }
        var lastTapTimestamp by remember { mutableLongStateOf(0L) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Top-Left: Looks Brand Icon with secret 7-tap Easter Egg unlock (48dp touch target)
            val looksContentDesc = stringResource(R.string.cd_looks_brand_icon)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClickLabel = looksContentDesc
                    ) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapTimestamp < 2000L) {
                            secretTapCount++
                        } else {
                            secretTapCount = 1
                        }
                        lastTapTimestamp = now

                        if (secretTapCount >= 7) {
                            secretTapCount = 0
                            onOpenHiddenPaletteMode()
                        }
                    }
                    .semantics {
                        contentDescription = looksContentDesc
                    }
                    .testTag("match_screen_looks_icon")
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_looks),
                    contentDescription = null,
                    tint = looksIconColor,
                    modifier = Modifier.size(32.dp)
                )
            }

            // Top-Right: Lookbook + Bookmarked Favorite Palettes (stays single-row on phones, wraps only if ultra-narrow)
            val accessibility = LocalAccessibilityCapabilities.current
            val bookmarksCd = stringResource(R.string.cd_open_favorite_palettes)
            val lookbookActionBtn: @Composable (Modifier) -> Unit = { btnMod ->
                Surface(
                    onClick = { showLookbookSheet = true },
                    shape = CircleShape,
                    color = if (savedOutfits.isNotEmpty()) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                        if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                        ColorUtils.ensureHighContrastBorderColor(
                            surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            preferredColor = MaterialTheme.colorScheme.outlineVariant,
                            highContrastEnabled = accessibility.isHighContrastActive,
                            defaultAlpha = 0.45f
                        )
                    ),
                    modifier = btnMod
                        .heightIn(min = 48.dp)
                        .testTag("outfit_open_lookbook_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = stringResource(R.string.lookbook_open_btn),
                            tint = if (savedOutfits.isNotEmpty()) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (savedOutfits.isNotEmpty()) {
                                "${stringResource(R.string.lookbook_open_btn)} (${AppLocaleManager.formatInteger(savedOutfits.size, selectedLanguage)})"
                            } else {
                                stringResource(R.string.lookbook_open_btn)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            val favoritesActionBtn: @Composable (Modifier) -> Unit = { btnMod ->
                Surface(
                    onClick = { showFavoritePalettesSheet = true },
                    shape = CircleShape,
                    color = if (favoritePalettes.isNotEmpty()) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                        if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                        ColorUtils.ensureHighContrastBorderColor(
                            surfaceColor = if (favoritePalettes.isNotEmpty()) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            preferredColor = MaterialTheme.colorScheme.outlineVariant,
                            highContrastEnabled = accessibility.isHighContrastActive,
                            defaultAlpha = 0.45f
                        )
                    ),
                    modifier = btnMod
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = bookmarksCd }
                        .testTag("outfit_favorite_palettes_sheet_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (favoritePalettes.isNotEmpty()) Icons.Filled.Bookmarks else Icons.Outlined.Bookmarks,
                            contentDescription = null,
                            tint = if (favoritePalettes.isNotEmpty()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (favoritePalettes.isNotEmpty()) {
                                AppLocaleManager.formatInteger(favoritePalettes.size, selectedLanguage)
                            } else {
                                stringResource(R.string.favorite_palettes_title)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (favoritePalettes.isNotEmpty()) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
            ) {
                if (maxWidth < 210.dp) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        lookbookActionBtn(Modifier)
                        favoritesActionBtn(Modifier)
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        lookbookActionBtn(Modifier.weight(1f, fill = false))
                        favoritesActionBtn(Modifier.weight(1f, fill = false))
                    }
                }
            }
        }

        // Optional Season filter strip (single-line scroll on mobile, wrapping FlowRow on tablet)
        val seasonFilterBarBlock: @Composable () -> Unit = {
            AdaptiveChipStrip(
                horizontalSpacing = 8.dp,
                verticalSpacing = 2.dp,
                modifier = Modifier.testTag("outfit_season_filter_row")
            ) {
                WardrobeSeason.entries.forEach { season ->
                    val isSelected = activeSeasonFilter == season
                    val labelRes = when (season) {
                        WardrobeSeason.ALL -> R.string.season_all
                        WardrobeSeason.SPRING -> R.string.season_spring
                        WardrobeSeason.SUMMER -> R.string.season_summer
                        WardrobeSeason.AUTUMN -> R.string.season_autumn
                        WardrobeSeason.WINTER -> R.string.season_winter
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setSeasonFilter(season) },
                        label = {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        shape = WadaShapes.FilterPill,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("outfit_season_chip_${season.code.lowercase()}")
                    )
                }
            }
        }

        AdaptiveTwoPaneLayout(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            startPaneWeight = 0.48f,
            allowTabletopSplit = true,
            singlePaneContent = {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 4.dp, bottom = adaptive.bottomChromeClearanceDp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    seasonFilterBarBlock()
                    heroOrEmptyBlock()
                    if (showQuickBar) {
                        quickBarBlock()
                    }
                    dailyInspiration?.let { dailyState ->
                        dailyInspirationBlock(dailyState)
                    }
                }
            },
            startPane = {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 4.dp, bottom = adaptive.bottomChromeClearanceDp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    seasonFilterBarBlock()
                    heroOrEmptyBlock()
                }
            },
            endPane = {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = adaptive.bottomChromeClearanceDp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (showQuickBar) {
                        item { quickBarBlock() }
                    }
                    dailyInspiration?.let { dailyState ->
                        item { dailyInspirationBlock(dailyState) }
                    }
                }
            }
        )
    }

    // Modal Sheet for Bookmarked Favorite Palettes
    if (showFavoritePalettesSheet) {
        FavoritePalettesSheet(
            favoritePalettes = favoritePalettes,
            currentCombination = selectedCombination,
            wadaColors = wadaColors,
            selectedLanguage = selectedLanguage,
            onSelectCombination = { combo ->
                viewModel.selectCombination(combo)
                SystemAccessibilityBridge.announce(
                    view,
                    context.getString(
                        R.string.a11y_announce_palette_applied,
                        AppLocaleManager.formatInteger(combo.id, selectedLanguage)
                    )
                )
            },
            onRemoveFavorite = toggleFavoriteWithFeedback,
            onBrowsePalettes = onBrowseAllPalettes,
            onDismiss = { showFavoritePalettesSheet = false }
        )
    }

    // Modal Sheet for Educational Palette Harmony Lore and High-Res PNG Export
    if (showHarmonyInfoDialog && selectedCombination != null) {
        val combo = selectedCombination!!
        val lore = remember(combo.id, wadaColors, selectedLanguage, context) {
            PaletteExportHelper.getHarmonyLoreForPalette(combo, wadaColors, context, selectedLanguage)
        }

        PaletteHarmonyInfoDialog(
            combination = combo,
            wadaColors = wadaColors,
            lore = lore,
            selectedLanguage = selectedLanguage,
            isFavorite = combo.id in favoritePaletteIds,
            onToggleFavorite = { toggleFavoriteWithFeedback(combo) },
            onExportPng = {
                viewModel.suppressNextBackgroundPrompt()
                PaletteExportHelper.exportAndSharePalette(context, combo, wadaColors, selectedLanguage)
                val formattedId = AppLocaleManager.ltrIsolate(
                    AppLocaleManager.formatInteger(combo.id, selectedLanguage)
                )
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_exporting_palette, formattedId),
                    Toast.LENGTH_SHORT
                ).show()
            },
            onBeforeExternalLaunch = { viewModel.suppressNextBackgroundPrompt() },
            onDismiss = { showHarmonyInfoDialog = false }
        )
    }

    if (showSaveOutfitDialog && selectedCombination != null) {
        val activeCombo = selectedCombination!!
        val defaultTitle = remember(activeCombo, wadaColors, selectedLanguage, context) {
            WadaColorLocalizer.localizedCombinationName(activeCombo, wadaColors, selectedLanguage, context)
        }
        SaveOutfitDialog(
            defaultTitle = defaultTitle,
            paletteId = activeCombo.id,
            harmonyScore = harmonyAssessment.scorePercent,
            onDismiss = { showSaveOutfitDialog = false },
            onSave = { name, occasion ->
                viewModel.saveCurrentOutfitToLookbook(
                    name = name,
                    occasion = occasion,
                    harmonyScore = harmonyAssessment.scorePercent,
                    recommendation = recommendation,
                    combo = activeCombo
                )
                showSaveOutfitDialog = false
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_outfit_saved),
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    if (showLookbookSheet) {
        LookbookAndWearSheetDialog(
            savedOutfits = savedOutfits,
            wearLogEntries = wearLogEntries,
            allClothing = allClothing,
            selectedLanguage = selectedLanguage,
            onApplySavedOutfit = { outfit ->
                viewModel.applySavedOutfit(outfit)
                showLookbookSheet = false
            },
            onWoreSavedOutfitToday = { outfit ->
                viewModel.logWornToday(
                    recommendation = null,
                    combo = null,
                    savedOutfit = outfit
                )
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_wore_today_logged),
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDeleteSavedOutfit = { viewModel.deleteSavedOutfit(it) },
            onDismiss = { showLookbookSheet = false }
        )
    }
}

/**
 * Minimalist Hero Card unifying active palette swatches, harmony gauge,
 * compact layer chips, and expandable color science details.
 */
@Composable
private fun MinimalistMatchHeroCard(
    combo: WadaCombination,
    wadaColors: List<WadaColor>,
    selectedLanguage: SupportedLanguage,
    assessment: ColorUtils.HarmonyAssessment,
    recommendation: OutfitRecommendation?,
    selectedGarment: ClothingItem?,
    isExpanded: Boolean,
    isFavorite: Boolean,
    onToggleExpand: () -> Unit,
    onNavigateToCloset: () -> Unit,
    onSelectGarment: (ClothingItem?) -> Unit,
    onToggleFavorite: () -> Unit,
    onShowInfo: () -> Unit,
    onExportPng: () -> Unit,
    onSaveLook: () -> Unit = {},
    onWoreToday: () -> Unit = {}
) {
    val context = LocalContext.current
    val accessibility = LocalAccessibilityCapabilities.current
    val localizedComboName = remember(combo, wadaColors, selectedLanguage, context) {
        WadaColorLocalizer.localizedCombinationName(combo, wadaColors, selectedLanguage, context)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = assessment.scorePercent / 100f,
        animationSpec = accessibleTween(accessibility.isReducedMotionEnabled, durationMillis = 600),
        label = "hero_progress"
    )
    val cardColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val cardBorderColor = ColorUtils.ensureHighContrastBorderColor(
        surfaceColor = cardColor,
        preferredColor = MaterialTheme.colorScheme.outlineVariant,
        highContrastEnabled = accessibility.isHighContrastActive,
        defaultAlpha = 0.45f
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("minimalist_hero_match_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardColor
        ),
        border = BorderStroke(if (accessibility.isHighContrastActive) 1.5.dp else 1.dp, cardBorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Top Row: Active Palette Name + Circular Score Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = WadaShapes.FilterPill,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            val badgeText = if (CustomPalette.isCustomCombination(combo)) {
                                stringResource(
                                    R.string.widget_custom_palette_badge,
                                    combo.id - CustomPalette.CUSTOM_PALETTE_ID_OFFSET
                                )
                            } else {
                                stringResource(
                                    R.string.palette_no_badge,
                                    AppLocaleManager.ltrIsolate(
                                        AppLocaleManager.formatInteger(combo.id, selectedLanguage)
                                    )
                                )
                            }
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        Text(
                            text = localizedComboName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = assessment.badgeColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.harmony_grade_suffix, assessment.grade),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = assessment.badgeColor
                        )
                    }
                }

                // Compact Circular Score Gauge + Action Buttons (Bookmark, Info & Export)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Bookmark active palette to Favorites (48dp touch target)
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hero_favorite_palette_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isFavorite) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = stringResource(
                                    if (isFavorite) R.string.cd_bookmarked_palette else R.string.cd_bookmark_palette
                                ),
                                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Small 'Info' button for educational color harmony principles (48dp touch target)
                    IconButton(
                        onClick = onShowInfo,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("palette_harmony_info_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = stringResource(R.string.cd_palette_harmony_info),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // High-Res PNG Export button for external design apps (48dp touch target)
                    IconButton(
                        onClick = onExportPng,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("palette_export_png_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.IosShare,
                                contentDescription = stringResource(R.string.cd_export_palette_png),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    // Circular Score Gauge
                    val gaugeSpokenDesc = AccessibilityDescriptionBuilder.describeHarmonyScore(
                        context = context,
                        assessment = assessment,
                        language = selectedLanguage
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .semantics(mergeDescendants = true) {
                                contentDescription = gaugeSpokenDesc
                                progressBarRangeInfo = ProgressBarRangeInfo(
                                    current = (assessment.scorePercent / 100f).coerceIn(0f, 1f),
                                    range = 0f..1f
                                )
                            }
                    ) {
                        DirectionalCircularGauge(
                            progress = animatedProgress,
                            modifier = Modifier
                                .fillMaxSize()
                                .semantics {
                                    progressBarRangeInfo = ProgressBarRangeInfo(
                                        current = (assessment.scorePercent / 100f).coerceIn(0f, 1f),
                                        range = 0f..1f
                                    )
                                }
                                .testTag("hero_score_gauge_arc"),
                            color = assessment.badgeColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeWidth = 4.5.dp
                        )
                        Text(
                            text = AppLocaleManager.formatPercent(assessment.scorePercent, selectedLanguage),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Swatch Bar: Crisp, modern palette representation with unified spoken Wada pigment names
            val swatchBarDesc = remember(combo, wadaColors, selectedLanguage, accessibility.isColorCorrectionEnabled, context) {
                AccessibilityDescriptionBuilder.describePaletteCard(
                    context = context,
                    combination = combo,
                    wadaColors = wadaColors,
                    language = selectedLanguage,
                    isSelected = true,
                    includeColorFamilies = accessibility.isColorCorrectionEnabled
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .semantics(mergeDescendants = true) {
                        contentDescription = swatchBarDesc
                    },
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                combo.colors.forEach { hex ->
                    val color = ColorUtils.parseSafeColor(hex)
                    val textCol = ColorUtils.getContrastingTextColor(color)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(color)
                            .border(
                                BorderStroke(
                                    if (accessibility.isHighContrastActive) 1.dp else 0.5.dp,
                                    Color.Black.copy(alpha = if (accessibility.isHighContrastActive) 0.4f else 0.08f)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        DaltonizerSwatchPatternOverlay(hexColor = hex)
                        Text(
                            text = AppLocaleManager.ltrIsolate(hex.removePrefix("#").uppercase()),
                            style = MaterialTheme.typography.labelSmall,
                            color = textCol.copy(alpha = 0.85f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Compact Layer Chips Row
            Text(
                text = stringResource(R.string.outfit_ensemble_layers),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            val layers = listOf(
                "Top" to recommendation?.top,
                "Bottom" to recommendation?.bottom,
                "Shoes" to recommendation?.shoes,
                "Accessory" to recommendation?.accessory
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val useTwoByTwoLayers = maxWidth < 330.dp
                if (useTwoByTwoLayers) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        layers.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { (category, garment) ->
                                    val isBase = selectedGarment?.id == garment?.id && garment != null
                                    CompactLayerChip(
                                        category = category,
                                        garment = garment,
                                        isBase = isBase,
                                        onClick = {
                                            if (garment != null) {
                                                onSelectGarment(garment)
                                            } else {
                                                onNavigateToCloset()
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        layers.forEach { (category, garment) ->
                            val isBase = selectedGarment?.id == garment?.id && garment != null
                            CompactLayerChip(
                                category = category,
                                garment = garment,
                                isBase = isBase,
                                onClick = {
                                    if (garment != null) {
                                        onSelectGarment(garment)
                                    } else {
                                        onNavigateToCloset()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackActions = maxWidth < 300.dp
                if (stackActions) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onSaveLook,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("outfit_save_look_btn")
                        ) {
                            Icon(Icons.Filled.BookmarkAdded, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.lookbook_save_look_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = onWoreToday,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("outfit_wore_today_btn")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.lookbook_wore_today_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onSaveLook,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("outfit_save_look_btn")
                        ) {
                            Icon(Icons.Filled.BookmarkAdded, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.lookbook_save_look_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = onWoreToday,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("outfit_wore_today_btn")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.lookbook_wore_today_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Expandable Details Section Toggle Button
            val colorScienceStateDesc = stringResource(
                if (isExpanded) R.string.a11y_color_science_expanded else R.string.a11y_color_science_collapsed
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onToggleExpand)
                    .semantics { stateDescription = colorScienceStateDesc }
                    .padding(vertical = 4.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isExpanded) {
                            stringResource(R.string.outfit_hide_color_science)
                        } else {
                            stringResource(R.string.outfit_view_color_science)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Expandable Content
            AnimatedVisibility(
                visible = isExpanded,
                enter = accessibleEnterTransition(accessibility.isReducedMotionEnabled, expandVertically() + fadeIn()),
                exit = accessibleExitTransition(accessibility.isReducedMotionEnabled, shrinkVertically() + fadeOut())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.outfit_cielab_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = assessment.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.outfit_historical_context_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.outfit_historical_context_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Compact interactive layer chip representing Top, Bottom, Shoes, or Accessory.
 */
@Composable
private fun CompactLayerChip(
    category: String,
    garment: ClothingItem?,
    isBase: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val garmentColor = garment?.let { ColorUtils.parseSafeColor(it.hexColor) }
    val localizedCategory = WadaColorLocalizer.localizedCategory(context, category)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isBase) {
            MaterialTheme.colorScheme.primaryContainer
        } else if (garment != null) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (isBase) 1.5.dp else 1.dp,
            color = if (isBase) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            }
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics { selected = isBase }
            .testTag("layer_chip_${category.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Swatch dot or empty indicator
            if (garmentColor != null && garment != null) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(garmentColor)
                        .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    DaltonizerSwatchPatternOverlay(hexColor = garment.hexColor)
                    if (isBase) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = stringResource(R.string.cd_anchor),
                            tint = ColorUtils.getContrastingTextColor(garmentColor),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.cd_add),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = localizedCategory,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isBase) FontWeight.Bold else FontWeight.Medium,
                color = if (isBase) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = garment?.hexColor?.takeLast(3)?.uppercase()?.let { AppLocaleManager.ltrIsolate(it) }
                    ?: stringResource(R.string.layer_none),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

/**
 * Inline quick-access strip on OutfitCanvasScreen for 1-tap switching between bookmarked
 * Sanzo Wada combinations while planning outfits.
 */
@Composable
private fun FavoritePalettesQuickBar(
    favoritePalettes: List<WadaCombination>,
    selectedCombination: WadaCombination?,
    wadaColors: List<WadaColor>,
    selectedLanguage: SupportedLanguage,
    onSelectCombination: (WadaCombination) -> Unit,
    onToggleFavorite: (WadaCombination) -> Unit,
    onBookmarkCurrent: () -> Unit,
    onOpenSheet: () -> Unit,
    onBrowsePalettes: () -> Unit
) {
    val context = LocalContext.current
    val accessibility = LocalAccessibilityCapabilities.current
    val sectionColor = MaterialTheme.colorScheme.surfaceContainer
    val sectionBorder = ColorUtils.ensureHighContrastBorderColor(
        surfaceColor = sectionColor,
        preferredColor = MaterialTheme.colorScheme.outlineVariant,
        highContrastEnabled = accessibility.isHighContrastActive,
        defaultAlpha = 0.4f
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = sectionColor,
        border = BorderStroke(if (accessibility.isHighContrastActive) 1.5.dp else 1.dp, sectionBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("favorite_palettes_quick_bar")
    ) {
        if (favoritePalettes.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("favorite_palettes_empty_prompt"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkBorder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.favorite_palettes_section_title),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = stringResource(R.string.favorite_palettes_empty_prompt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackQuickBtns = maxWidth < 310.dp
                    if (stackQuickBtns) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onBookmarkCurrent,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("favorite_palettes_bookmark_current_btn")
                            ) {
                                Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.favorite_palettes_bookmark_current),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onBrowsePalettes,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("favorite_palettes_browse_btn")
                            ) {
                                Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.favorite_palettes_browse_btn),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = onBookmarkCurrent,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("favorite_palettes_bookmark_current_btn")
                            ) {
                                Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.favorite_palettes_bookmark_current),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = onBrowsePalettes,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("favorite_palettes_browse_btn")
                            ) {
                                Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.favorite_palettes_browse_btn),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.favorite_palettes_section_title),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.semantics { heading() }
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = AppLocaleManager.formatInteger(favoritePalettes.size, selectedLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    TextButton(
                        onClick = onOpenSheet,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("favorite_palettes_manage_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.favorite_palettes_manage_btn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("favorite_palettes_quick_list")
                ) {
                    items(favoritePalettes, key = { it.id }) { combo ->
                        val isActive = selectedCombination?.id == combo.id
                        val localizedName = remember(combo, wadaColors, selectedLanguage, context) {
                            WadaColorLocalizer.localizedCombinationName(
                                combo,
                                wadaColors,
                                selectedLanguage,
                                context
                            )
                        }
                        val spokenDesc = remember(combo, wadaColors, selectedLanguage, isActive, accessibility.isColorCorrectionEnabled, context) {
                            AccessibilityDescriptionBuilder.describePaletteCard(
                                context = context,
                                combination = combo,
                                wadaColors = wadaColors,
                                language = selectedLanguage,
                                isSelected = isActive,
                                includeColorFamilies = accessibility.isColorCorrectionEnabled
                            )
                        }
                        val applyAction = stringResource(R.string.a11y_action_apply_palette)
                        val unbookmarkAction = stringResource(R.string.a11y_action_unbookmark_palette)
                        val pillContainer = if (isActive) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }

                        Surface(
                            onClick = { onSelectCombination(combo) },
                            shape = RoundedCornerShape(18.dp),
                            color = pillContainer,
                            border = BorderStroke(
                                width = if (isActive || accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    ColorUtils.ensureHighContrastBorderColor(
                                        pillContainer,
                                        MaterialTheme.colorScheme.outlineVariant,
                                        accessibility.isHighContrastActive,
                                        defaultAlpha = 0.45f
                                    )
                                }
                            ),
                            modifier = Modifier
                                .width(152.dp)
                                .heightIn(min = 72.dp)
                                .semantics {
                                    selected = isActive
                                    contentDescription = spokenDesc
                                    customActions = listOf(
                                        CustomAccessibilityAction(applyAction) {
                                            onSelectCombination(combo)
                                            true
                                        },
                                        CustomAccessibilityAction(unbookmarkAction) {
                                            onToggleFavorite(combo)
                                            true
                                        }
                                    )
                                }
                                .testTag("favorite_palette_quick_item_${combo.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val badgeText = if (CustomPalette.isCustomCombination(combo)) {
                                        stringResource(
                                            R.string.widget_custom_palette_badge,
                                            combo.id - CustomPalette.CUSTOM_PALETTE_ID_OFFSET
                                        )
                                    } else {
                                        stringResource(
                                            R.string.palette_no_badge,
                                            AppLocaleManager.ltrIsolate(
                                                AppLocaleManager.formatInteger(combo.id, selectedLanguage)
                                            )
                                        )
                                    }
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )

                                    if (isActive) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = stringResource(R.string.cd_active_palette),
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                        .clip(CircleShape)
                                ) {
                                    combo.colors.forEach { hex ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .background(ColorUtils.parseSafeColor(hex))
                                        ) {
                                            DaltonizerSwatchPatternOverlay(hexColor = hex)
                                        }
                                    }
                                }

                                Text(
                                    text = localizedName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isActive) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
