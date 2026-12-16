package com.example.ui.screens.wardrobe

import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.R
import com.example.data.ClothingItem
import com.example.data.WardrobeSeason
import com.example.ui.components.AdaptiveChipStrip
import com.example.ui.components.AdaptiveTwoPaneLayout
import com.example.ui.components.DaltonizerSwatchPatternOverlay
import com.example.ui.components.GarmentCard
import com.example.ui.components.MinimalistGalleryEmptyState
import com.example.ui.screens.dialogs.AddGarmentDialog
import com.example.ui.screens.dialogs.ColorGapAndShoppingDialog
import com.example.ui.screens.dialogs.CustomPaletteBuilderDialog
import com.example.ui.screens.dialogs.EditGarmentDialog
import com.example.ui.screens.dialogs.TripCapsulePackingDialog
import com.example.ui.theme.WadaShapes
import com.example.util.AppLocaleManager
import com.example.util.ColorGroupClassifier
import com.example.util.ColorLoreInfo
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.LocalAdaptiveLayoutSpec
import com.example.util.PrimaryColorGroup
import com.example.util.StyleTagHelper
import com.example.util.SupportedLanguage
import com.example.util.SystemAccessibilityBridge
import com.example.util.WadaColorLocalizer
import com.example.util.WadaColorLore
import com.example.util.WadaColorRegistry
import com.example.util.accessibleEnterTransition
import com.example.util.accessibleExitTransition
import com.example.viewmodel.WardrobeViewModel
import kotlinx.coroutines.delay

/**
 * WardrobeClosetScreen manages the user's digital wardrobe inventory with Material 3 Expressive motion.
 *
 * Features:
 * - Horizontal scrollable 'Style Tags' (e.g. Formal, Casual, Monochromatic, Minimalist, Traditional Japanese)
 *   positioned above the search bar for one-tap aesthetic filtering.
 * - Traditional Sanzo Wada Color Search Bar with an educational 'Color Lore' tooltip/info panel explaining
 *   the historical and cultural significance of the filtered color.
 * - Quick-tap Wada color suggestion filter chips with live color swatches.
 * - Staggered bouncy entrance animations for clothing cards during filtering and loading.
 * - Minimalist Gallery empty state aesthetic with contextual recommendations.
 * - Transparent container-less layout: no redundant nested scaffolds, allowing the bottom navigation
 *   bar to float naturally above the app content.
 *
 * @param viewModel The shared wardrobe state coordinator
 * @param onNavigateToDigitizer Callback to launch the camera color digitizer studio
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WardrobeClosetScreen(
    viewModel: WardrobeViewModel,
    onNavigateToDigitizer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val accessibility = LocalAccessibilityCapabilities.current
    val focusManager = LocalFocusManager.current

    val allClothing by viewModel.allClothing.collectAsState()
    val filteredList by viewModel.filteredClosetClothing.collectAsState()
    val closetFilter by viewModel.closetFilter.collectAsState()
    val sqlColorGroupCounts by viewModel.colorGroupCounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val wadaColors by viewModel.wadaColors.collectAsState()
    val selectedGarment by viewModel.selectedGarment.collectAsState()
    val isOffline by viewModel.isOffline.collectAsState()
    val selectedLanguage by viewModel.selectedLanguage.collectAsState()
    val activeSeasonFilter by viewModel.activeSeasonFilter.collectAsState()
    val colorGapAnalysis by viewModel.colorGapAnalysis.collectAsState()
    val customPalettes by viewModel.customPalettes.collectAsState()
    val packingTrips by viewModel.packingTrips.collectAsState()
    val packingListItems by viewModel.packingListItems.collectAsState()
    val allAvailablePalettes by viewModel.allAvailablePalettes.collectAsState()

    val selectedFilter = closetFilter.category
    val selectedStyleTag = closetFilter.styleTag
    val selectedColorGroup = closetFilter.colorGroup
    val colorSearchQuery = closetFilter.colorQuery

    var showColorLore by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var gapShoppingInitialTab by remember { mutableStateOf<Int?>(null) }
    var showPackingDialog by remember { mutableStateOf(false) }
    var showCustomPaletteDialog by remember { mutableStateOf(false) }
    var itemPendingDelete by remember { mutableStateOf<ClothingItem?>(null) }
    var itemPendingEdit by remember { mutableStateOf<ClothingItem?>(null) }

    LaunchedEffect(context) {
        viewModel.startNetworkMonitoring(context)
    }

    // Politely announce updated garment counts when any closet filter changes
    var hasInitializedFilterAnnouncement by remember { mutableStateOf(false) }
    LaunchedEffect(selectedFilter, selectedStyleTag, selectedColorGroup, colorSearchQuery, filteredList.size) {
        if (!hasInitializedFilterAnnouncement) {
            hasInitializedFilterAnnouncement = true
            return@LaunchedEffect
        }
        val formattedCount = AppLocaleManager.formatInteger(filteredList.size, selectedLanguage)
        SystemAccessibilityBridge.announce(
            view,
            context.getString(R.string.a11y_announce_closet_count, formattedCount)
        )
    }

    // LazyGrid scroll state
    val gridState = rememberLazyGridState()

    // Precompute closest traditional Wada color for all garments
    val itemWadaColors = remember(allClothing, wadaColors, selectedLanguage, context) {
        allClothing.associate {
            it.id to WadaColorRegistry.findClosestTraditionalColor(
                it.hexColor,
                wadaColors,
                selectedLanguage,
                context
            )
        }
    }

    // Resolve color lore for the current color query
    val activeColorLore = remember(colorSearchQuery, selectedLanguage, context) {
        if (colorSearchQuery.isNotBlank()) {
            WadaColorLore.getLoreForQuery(colorSearchQuery, selectedLanguage, context)
        } else {
            WadaColorLore.getLoreForQuery("wada", selectedLanguage, context)
        }
    }

    // Prefer Room SQLite pre-aggregated counts, falling back to live classification before backfill completes
    val colorGroupCounts = remember(sqlColorGroupCounts, allClothing) {
        if (sqlColorGroupCounts.isNotEmpty() || allClothing.isEmpty()) {
            sqlColorGroupCounts
        } else {
            allClothing.groupingBy { item ->
                item.colorGroup.ifBlank { ColorGroupClassifier.classifyHex(item.hexColor).label }
            }.eachCount()
        }
    }

    val adaptive = LocalAdaptiveLayoutSpec.current

    val closetHubAndTagsBlock: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.height(10.dp))

            if (isOffline) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .testTag("closet_offline_cache_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.closet_offline_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // 0. Closet Planning Hub (single-line scroll on mobile, wrapping FlowRow on tablet)
            AdaptiveChipStrip(
                horizontalSpacing = 8.dp,
                verticalSpacing = 2.dp,
                modifier = Modifier
                    .padding(bottom = 2.dp)
                    .testTag("closet_planning_hub_row")
            ) {
                AssistChip(
                    onClick = { gapShoppingInitialTab = 0 },
                    label = { Text(stringResource(R.string.closet_hub_gaps_pill)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    shape = WadaShapes.FilterPill,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("closet_hub_gaps_btn")
                )
                AssistChip(
                    onClick = { gapShoppingInitialTab = 1 },
                    label = { Text(stringResource(R.string.closet_hub_shop_pill)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.AddShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    shape = WadaShapes.FilterPill,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("closet_hub_shop_btn")
                )
                AssistChip(
                    onClick = { showPackingDialog = true },
                    label = { Text(stringResource(R.string.closet_hub_packing_pill)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Luggage,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    shape = WadaShapes.FilterPill,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("closet_hub_packing_btn")
                )
                AssistChip(
                    onClick = { showCustomPaletteDialog = true },
                    label = { Text(stringResource(R.string.closet_hub_custom_palette_pill)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.ColorLens,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    shape = WadaShapes.FilterPill,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("closet_hub_custom_palette_btn")
                )
            }

            // 1. 'Style Tags' (Positioned ABOVE the closet search bar)
            AdaptiveChipStrip(
                horizontalSpacing = 8.dp,
                verticalSpacing = 2.dp,
                modifier = Modifier.testTag("style_tags_row")
            ) {
                StyleTagHelper.POPULAR_STYLE_TAGS.forEach { tag ->
                    val isSelected = selectedStyleTag.equals(tag.name, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            viewModel.updateClosetStyleTagFilter(
                                if (isSelected && tag.name != "All Styles") "All Styles" else tag.name
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(tag.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = WadaShapes.FilterPill,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            selectedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("style_tag_${tag.name}")
                    )
                }
            }
        }
    }

    val searchAndLoreBlock: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {

        // 2. Material 3 Expressive Wada Color Search Bar with Color Lore Trigger
        WadaColorSearchBar(
            query = colorSearchQuery,
            onQueryChange = {
                viewModel.updateClosetColorQuery(it)
                if (it.isNotBlank()) showColorLore = true
            },
            onClearQuery = {
                viewModel.updateClosetColorQuery("")
                showColorLore = false
            },
            onToggleLore = { showColorLore = !showColorLore },
            isLoreActive = showColorLore,
            modifier = Modifier.fillMaxWidth()
        )

        // 3. 'Color Lore' Info Panel / Educational Tooltip (Collapsible)
        AnimatedVisibility(
            visible = showColorLore,
            enter = accessibleEnterTransition(accessibility.isReducedMotionEnabled, expandVertically() + fadeIn()),
            exit = accessibleExitTransition(accessibility.isReducedMotionEnabled, shrinkVertically() + fadeOut())
        ) {
            ColorLoreInfoPanel(
                lore = activeColorLore,
                onDismiss = { showColorLore = false },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .testTag("wada_color_lore_card")
            )
        }
        }
    }

    val paletteAndTaxonomyFiltersBlock: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 4. Traditional Wada Color Suggestion Pills (Quick One-Tap Swatch Filters)
            AdaptiveChipStrip(
                horizontalSpacing = 8.dp,
                verticalSpacing = 2.dp,
                modifier = Modifier.testTag("wada_color_quick_filters_row")
            ) {
                WadaColorRegistry.POPULAR_FILTER_PILLS.forEach { pill ->
                    val isSelected = if (pill.query == null) {
                        colorSearchQuery.isBlank()
                    } else {
                        colorSearchQuery.equals(pill.query, ignoreCase = true)
                    }

                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (isSelected && pill.query != null) {
                                viewModel.updateClosetColorQuery("") // toggle off if tapped again
                                showColorLore = false
                            } else {
                                viewModel.updateClosetColorQuery(pill.query ?: "")
                                if (pill.query != null) showColorLore = true
                            }
                        },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (pill.swatchHex != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(ColorUtils.parseSafeColor(pill.swatchHex))
                                            .border(BorderStroke(0.5.dp, Color.White.copy(alpha = 0.6f)), CircleShape)
                                    ) {
                                        DaltonizerSwatchPatternOverlay(hexColor = pill.swatchHex)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Palette,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = if (pill.query == null) {
                                        stringResource(R.string.closet_all_colors_pill)
                                    } else {
                                        pill.label
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        },
                        shape = WadaShapes.FilterPill,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            selectedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("wada_filter_chip_${pill.label}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // 5. Primary Color Group Auto-Tag Filter Chips Row
            ColorGroupFilterRow(
                selectedGroup = selectedColorGroup,
                groupCounts = colorGroupCounts,
                selectedLanguage = selectedLanguage,
                onGroupSelected = { viewModel.updateClosetColorGroupFilter(it) }
            )

            Spacer(modifier = Modifier.height(2.dp))

            // 6. Category Filter Chips Row (Hero navigation: All, Favorites, Tops, Bottoms...)
            val filterOptions = listOf("All", "Favorites") + categories
            LazyGridFilterChips(
                options = filterOptions,
                selected = selectedFilter,
                onSelectedChange = { viewModel.updateClosetCategoryFilter(it) }
            )

            Spacer(modifier = Modifier.height(2.dp))

            // 6b. Clean-only toggle & Season Filter Chips
            AdaptiveChipStrip(
                horizontalSpacing = 8.dp,
                verticalSpacing = 2.dp,
                modifier = Modifier.testTag("closet_season_laundry_row")
            ) {
                FilterChip(
                    selected = closetFilter.hideLaundry,
                    onClick = { viewModel.setHideLaundryFilter(!closetFilter.hideLaundry) },
                    label = {
                        Text(
                            text = stringResource(R.string.laundry_hide_toggle),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (closetFilter.hideLaundry) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.LocalLaundryService,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    shape = WadaShapes.FilterPill,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("closet_clean_only_chip")
                )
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
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = WadaShapes.FilterPill,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("closet_season_chip_${season.code.lowercase()}")
                    )
                }
            }

            // 7. Active Filter Indicators feedback bar (wraps gracefully on narrow widths)
            if (
                colorSearchQuery.isNotBlank() ||
                selectedStyleTag != "All Styles" ||
                selectedColorGroup != "All" ||
                activeSeasonFilter != WardrobeSeason.ALL ||
                closetFilter.hideLaundry
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = WadaShapes.FilterPill,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val localizedGroupLabel = if (selectedColorGroup != "All") {
                        WadaColorLocalizer.translateFamily(selectedColorGroup, selectedLanguage, context)
                    } else {
                        selectedColorGroup
                    }
                    val localizedStyleLabel = StyleTagHelper.POPULAR_STYLE_TAGS
                        .firstOrNull { it.name.equals(selectedStyleTag, ignoreCase = true) }
                        ?.let { stringResource(it.labelRes) }
                        ?: selectedStyleTag

                    val activeFilterLabel = AppLocaleManager.formatBidiSeparated(
                        parts = buildList {
                            if (selectedColorGroup != "All") {
                                add(stringResource(R.string.closet_filter_group, localizedGroupLabel))
                            }
                            if (colorSearchQuery.isNotBlank()) {
                                add(stringResource(R.string.closet_filter_tone, colorSearchQuery))
                            }
                            if (selectedStyleTag != "All Styles") {
                                add(stringResource(R.string.closet_filter_style, localizedStyleLabel))
                            }
                            if (activeSeasonFilter != WardrobeSeason.ALL) {
                                val sRes = when (activeSeasonFilter) {
                                    WardrobeSeason.SPRING -> R.string.season_spring
                                    WardrobeSeason.SUMMER -> R.string.season_summer
                                    WardrobeSeason.AUTUMN -> R.string.season_autumn
                                    WardrobeSeason.WINTER -> R.string.season_winter
                                    WardrobeSeason.ALL -> R.string.season_all
                                }
                                add(stringResource(sRes))
                            }
                            if (closetFilter.hideLaundry) {
                                add(stringResource(R.string.laundry_hide_toggle))
                            }
                        },
                        language = selectedLanguage
                    )

                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = activeFilterLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(
                                    R.string.closet_found_count,
                                    AppLocaleManager.formatInteger(filteredList.size, selectedLanguage)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.semantics {
                                    liveRegion = LiveRegionMode.Polite
                                }
                            )
                        }

                        Text(
                            text = stringResource(R.string.closet_reset_all),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(WadaShapes.FilterPill)
                                .clickable(role = Role.Button) {
                                    viewModel.resetClosetFilters()
                                    showColorLore = false
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("clear_filter_badge_btn")
                        )
                    }
                }
            }
        }
    }

    val emptyStateBlock: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            if (allClothing.isEmpty()) {
                MinimalistGalleryEmptyState(
                    title = stringResource(R.string.closet_empty_title),
                    subtitle = stringResource(R.string.closet_empty_subtitle),
                    primaryButtonText = stringResource(R.string.outfit_empty_cta),
                    onPrimaryClick = onNavigateToDigitizer,
                    secondaryButtonText = null,
                    onSecondaryClick = null
                )
            } else if (selectedColorGroup != "All") {
                val localizedGroup = WadaColorLocalizer.translateFamily(
                    selectedColorGroup,
                    selectedLanguage,
                    context
                )
                MinimalistGalleryEmptyState(
                    title = stringResource(R.string.closet_no_group_title, localizedGroup),
                    subtitle = stringResource(R.string.closet_no_group_subtitle, localizedGroup),
                    primaryButtonText = stringResource(R.string.closet_show_all_groups),
                    onPrimaryClick = { viewModel.updateClosetColorGroupFilter("All") },
                    secondaryButtonText = stringResource(R.string.closet_digitize_new_piece),
                    onSecondaryClick = onNavigateToDigitizer
                )
            } else if (colorSearchQuery.isNotBlank()) {
                MinimalistGalleryEmptyState(
                    title = stringResource(R.string.closet_no_query_title, colorSearchQuery),
                    subtitle = stringResource(R.string.closet_no_query_subtitle, colorSearchQuery),
                    primaryButtonText = stringResource(R.string.closet_clear_color_filter),
                    onPrimaryClick = {
                        viewModel.updateClosetColorQuery("")
                        showColorLore = false
                    },
                    secondaryButtonText = stringResource(R.string.closet_digitize_new_piece),
                    onSecondaryClick = onNavigateToDigitizer
                )
            } else if (selectedStyleTag != "All Styles") {
                val localizedStyle = StyleTagHelper.POPULAR_STYLE_TAGS
                    .firstOrNull { it.name.equals(selectedStyleTag, ignoreCase = true) }
                    ?.let { stringResource(it.labelRes) }
                    ?: selectedStyleTag
                MinimalistGalleryEmptyState(
                    title = stringResource(R.string.closet_no_style_title, localizedStyle),
                    subtitle = stringResource(R.string.closet_no_style_subtitle, localizedStyle),
                    primaryButtonText = stringResource(R.string.closet_show_all_styles),
                    onPrimaryClick = { viewModel.updateClosetStyleTagFilter("All Styles") },
                    secondaryButtonText = stringResource(R.string.closet_digitize_new_piece),
                    onSecondaryClick = onNavigateToDigitizer
                )
            } else {
                val localizedCat = WadaColorLocalizer.localizedCategory(context, selectedFilter)
                MinimalistGalleryEmptyState(
                    title = if (selectedFilter == "Favorites") {
                        stringResource(R.string.closet_no_favorites_title)
                    } else {
                        stringResource(R.string.closet_no_cat_title, localizedCat)
                    },
                    subtitle = if (selectedFilter == "Favorites") {
                        stringResource(R.string.closet_no_favorites_subtitle)
                    } else {
                        stringResource(R.string.closet_no_cat_subtitle, localizedCat)
                    },
                    primaryButtonText = stringResource(R.string.closet_digitize_new_piece),
                    onPrimaryClick = onNavigateToDigitizer,
                    secondaryButtonText = stringResource(R.string.closet_show_all_garments),
                    onSecondaryClick = { viewModel.updateClosetCategoryFilter("All") }
                )
            }
        }
    }

    // Container-less adaptive layout: unified scrollable flow on phone/vertical tablet,
    // filter sidebar + multi-col grid on landscape tablet/Book hinge
    AdaptiveTwoPaneLayout(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptive.horizontalPaddingDp)
            .testTag("wardrobe_closet_screen"),
        startPaneWeight = 0.39f,
        singlePaneContent = {
            // Single unified LazyVerticalGrid keeps all filter rows + garments scrolling together smoothly
            // so tall/wrapped filter menus never clip the grid in portrait tablet or multi-window modes.
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(adaptive.closetGridColumns),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = adaptive.bottomChromeClearanceDp + 16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "closet_header_hub", span = { GridItemSpan(maxLineSpan) }) {
                    closetHubAndTagsBlock()
                }
                item(key = "closet_header_search", span = { GridItemSpan(maxLineSpan) }) {
                    searchAndLoreBlock()
                }
                item(key = "closet_header_taxonomy", span = { GridItemSpan(maxLineSpan) }) {
                    paletteAndTaxonomyFiltersBlock()
                }

                if (filteredList.isEmpty()) {
                    item(key = "closet_empty_state", span = { GridItemSpan(maxLineSpan) }) {
                        emptyStateBlock()
                    }
                } else {
                    item(key = "closet_long_press_hint", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.closet_long_press_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier
                                .padding(top = 2.dp, bottom = 2.dp)
                                .testTag("closet_long_press_hint")
                        )
                    }

                    itemsIndexed(
                        items = filteredList,
                        key = { _, it -> it.id }
                    ) { index, item ->
                        val enterAnim = remember(
                            item.id,
                            selectedFilter,
                            selectedStyleTag,
                            colorSearchQuery,
                            accessibility.isReducedMotionEnabled
                        ) {
                            Animatable(if (accessibility.isReducedMotionEnabled) 1f else 0f)
                        }
                        LaunchedEffect(
                            item.id,
                            selectedFilter,
                            selectedStyleTag,
                            colorSearchQuery,
                            accessibility.isReducedMotionEnabled
                        ) {
                            if (accessibility.isReducedMotionEnabled) {
                                enterAnim.snapTo(1f)
                            } else {
                                delay((index * 30L).coerceAtMost(240L))
                                enterAnim.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessLow
                                    )
                                )
                            }
                        }

                        GarmentCard(
                            item = item,
                            isSelected = selectedGarment?.id == item.id,
                            onClick = { viewModel.selectGarment(item) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onToggleLaundry = { viewModel.toggleGarmentLaundry(it) },
                            onDeleteClick = { itemPendingDelete = item },
                            onLongClick = { itemPendingEdit = item },
                            traditionalColor = itemWadaColors[item.id],
                            selectedLanguage = selectedLanguage,
                            modifier = Modifier
                                .animateItem()
                                .graphicsLayer {
                                    alpha = enterAnim.value
                                    scaleX = 0.88f + 0.12f * enterAnim.value
                                    scaleY = 0.88f + 0.12f * enterAnim.value
                                    translationY = (1f - enterAnim.value) * 44f
                                }
                        )
                    }
                }
            }
        },
        startPane = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = adaptive.bottomChromeClearanceDp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                closetHubAndTagsBlock()
                searchAndLoreBlock()
                paletteAndTaxonomyFiltersBlock()
            }
        },
        endPane = {
            Column(modifier = Modifier.fillMaxSize()) {
                if (filteredList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = adaptive.bottomChromeClearanceDp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        emptyStateBlock()
                    }
                } else {
                    Text(
                        text = stringResource(R.string.closet_long_press_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier
                            .padding(top = 6.dp, bottom = 6.dp)
                            .testTag("closet_long_press_hint")
                    )

                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(adaptive.closetGridColumns),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = adaptive.bottomChromeClearanceDp + 16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(
                            items = filteredList,
                            key = { _, it -> it.id }
                        ) { index, item ->
                            val enterAnim = remember(
                                item.id,
                                selectedFilter,
                                selectedStyleTag,
                                colorSearchQuery,
                                accessibility.isReducedMotionEnabled
                            ) {
                                Animatable(if (accessibility.isReducedMotionEnabled) 1f else 0f)
                            }
                            LaunchedEffect(
                                item.id,
                                selectedFilter,
                                selectedStyleTag,
                                colorSearchQuery,
                                accessibility.isReducedMotionEnabled
                            ) {
                                if (accessibility.isReducedMotionEnabled) {
                                    enterAnim.snapTo(1f)
                                } else {
                                    delay((index * 30L).coerceAtMost(240L))
                                    enterAnim.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessLow
                                        )
                                    )
                                }
                            }

                            GarmentCard(
                                item = item,
                                isSelected = selectedGarment?.id == item.id,
                                onClick = { viewModel.selectGarment(item) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onToggleLaundry = { viewModel.toggleGarmentLaundry(it) },
                                onDeleteClick = { itemPendingDelete = item },
                                onLongClick = { itemPendingEdit = item },
                                traditionalColor = itemWadaColors[item.id],
                                selectedLanguage = selectedLanguage,
                                modifier = Modifier
                                    .animateItem()
                                    .graphicsLayer {
                                        alpha = enterAnim.value
                                        scaleX = 0.88f + 0.12f * enterAnim.value
                                        scaleY = 0.88f + 0.12f * enterAnim.value
                                        translationY = (1f - enterAnim.value) * 44f
                                    }
                            )
                        }
                    }
                }
            }
        }
    )

    // Modal Add Garment Dialog
    if (showAddDialog) {
        AddGarmentDialog(
            categories = categories,
            onDismiss = { showAddDialog = false },
            onConfirm = { cat, hex ->
                viewModel.createVirtualGarment(context, cat, hex)
            }
        )
    }

    // Deletion Confirmation Dialog
    itemPendingDelete?.let { item ->
        val localizedCat = WadaColorLocalizer.localizedCategory(context, item.category)
        AlertDialog(
            onDismissRequest = { itemPendingDelete = null },
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = stringResource(R.string.closet_delete_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.closet_delete_dialog_body,
                        localizedCat,
                        AppLocaleManager.ltrIsolate(item.hexColor)
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        viewModel.deleteGarment(item.id)
                        itemPendingDelete = null
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { itemPendingDelete = null },
                    shape = CircleShape
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Long-press Edit Garment Dialog (exact color, rotation, thermal, laundry & seasons)
    itemPendingEdit?.let { item ->
        EditGarmentDialog(
            item = item,
            wadaColors = wadaColors,
            onDismiss = { itemPendingEdit = null },
            onSaveWithMetadata = { newHex, rotationDegrees, thermalType, inLaundry, seasonsCsv ->
                viewModel.updateGarmentColorAndRotation(
                    context = context,
                    item = item,
                    newHexColor = newHex,
                    rotationDegrees = rotationDegrees,
                    thermalType = thermalType,
                    inLaundry = inLaundry,
                    seasonsCsv = seasonsCsv
                ) {
                    itemPendingEdit = null
                    Toast.makeText(
                        context,
                        context.getString(R.string.toast_updated_garment),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            selectedLanguage = selectedLanguage
        )
    }

    // Color Gap Analyzer + Shopping Companion Dialog
    gapShoppingInitialTab?.let { initialTab ->
        ColorGapAndShoppingDialog(
            initialTab = initialTab,
            gapAnalysis = colorGapAnalysis,
            wadaColors = wadaColors,
            selectedLanguage = selectedLanguage,
            onAnalyzeCandidateHex = { hex -> viewModel.analyzeShoppingCandidate(hex) },
            onDismiss = { gapShoppingInitialTab = null },
            onBeforeExternalLaunch = { viewModel.suppressNextBackgroundPrompt() }
        )
    }

    // Trip Capsule Packing Builder & Checklist Dialog
    if (showPackingDialog) {
        TripCapsulePackingDialog(
            trips = packingTrips,
            packingItems = packingListItems,
            availablePalettes = allAvailablePalettes,
            initialSeason = activeSeasonFilter,
            selectedLanguage = selectedLanguage,
            onPreviewPlan = { days, season, palette ->
                viewModel.previewTripCapsule(days, season, palette)
            },
            onBuildAndSaveTrip = { name, days, season, palette ->
                viewModel.buildAndSaveTripCapsule(name, days, season, palette)
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_packing_saved),
                    Toast.LENGTH_SHORT
                ).show()
            },
            onToggleItemPacked = { viewModel.togglePackingItemPacked(it) },
            onDeleteTrip = { viewModel.deletePackingTrip(it) },
            onDismiss = { showPackingDialog = false }
        )
    }

    // Custom User Palette Studio Dialog
    if (showCustomPaletteDialog) {
        CustomPaletteBuilderDialog(
            wadaColors = wadaColors,
            closetItems = allClothing,
            savedCustomPalettes = customPalettes,
            selectedLanguage = selectedLanguage,
            onCreatePalette = { name, colors, notes ->
                viewModel.createCustomPalette(name, colors, notes)
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_custom_palette_saved),
                    Toast.LENGTH_SHORT
                ).show()
            },
            onApplyCustomPalette = { custom ->
                viewModel.applyCustomPalette(custom)
                showCustomPaletteDialog = false
            },
            onDeleteCustomPalette = { viewModel.deleteCustomPalette(it) },
            onDismiss = { showCustomPaletteDialog = false }
        )
    }
}

/**
 * Material 3 Expressive Search Bar for Traditional Wada Color Lookup with Color Lore toggle.
 */
@Composable
private fun WadaColorSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onToggleLore: () -> Unit,
    isLoreActive: Boolean,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = stringResource(R.string.closet_search_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = stringResource(R.string.cd_search_wada_colors),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Color Lore Educational Tooltip / Toggle Button
                IconButton(
                    onClick = onToggleLore,
                    modifier = Modifier.testTag("color_lore_toggle_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = stringResource(R.string.cd_color_lore_info),
                        tint = if (isLoreActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = onClearQuery,
                        modifier = Modifier.testTag("clear_color_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        },
        textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        shape = RoundedCornerShape(24.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("closet_color_search_input")
    )
}

/**
 * Educational Color Lore Info Panel.
 * Explains the historical significance, era, and Wada 1930s styling tips for the filtered color.
 */
@Composable
private fun ColorLoreInfoPanel(
    lore: ColorLoreInfo,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accessibility = LocalAccessibilityCapabilities.current
    val panelSurface = MaterialTheme.colorScheme.surfaceContainerHigh
    val panelBorder = ColorUtils.ensureHighContrastBorderColor(
        surfaceColor = panelSurface,
        preferredColor = MaterialTheme.colorScheme.outlineVariant,
        highContrastEnabled = accessibility.isHighContrastActive,
        defaultAlpha = 0.5f
    )
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = panelSurface
        ),
        border = BorderStroke(if (accessibility.isHighContrastActive) 1.5.dp else 1.dp, panelBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Header: Swatch + Title + Era Pill + Close Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(ColorUtils.parseSafeColor(lore.swatchHex))
                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)), CircleShape)
                    ) {
                        DaltonizerSwatchPatternOverlay(hexColor = lore.swatchHex)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    val isRtlLayout = LocalLayoutDirection.current == LayoutDirection.Rtl
                    Text(
                        text = if (isRtlLayout) {
                            "${AppLocaleManager.firstStrongIsolate(lore.title)} • ${AppLocaleManager.ltrIsolate(lore.kanji)}"
                        } else {
                            "${lore.title} • ${lore.kanji}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (lore.englishMeaning.isNotBlank() &&
                        !lore.englishMeaning.startsWith("A Dictionary of Color Combinations", ignoreCase = true)
                    ) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = WadaShapes.FilterPill,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = lore.englishMeaning,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("color_lore_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close_lore),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Historical Era
            Text(
                text = stringResource(R.string.lore_era_prefix, lore.era),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.secondary
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Historical lore body text
            Text(
                text = lore.history,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = MaterialTheme.typography.bodySmall.lineHeight
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Sanzo Wada 1930s Styling Guidance Note
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.8f),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(14.dp)
                            .padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.lore_wada_styling_prefix, lore.wadaStylingNote),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

/**
 * Flowing category filter chips supporting M3 Expressive Chips layout without clipping.
 */
@Composable
private fun LazyGridFilterChips(
    options: List<String>,
    selected: String,
    onSelectedChange: (String) -> Unit
) {
    val context = LocalContext.current
    AdaptiveChipStrip(
        horizontalSpacing = 8.dp,
        verticalSpacing = 2.dp
    ) {
        options.forEach { option ->
            val isSelected = selected == option
            FilterChip(
                selected = isSelected,
                onClick = { onSelectedChange(option) },
                label = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (option == "Favorites") {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = WadaColorLocalizer.localizedCategory(context, option),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                },
                shape = WadaShapes.FilterPill,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    selectedBorderColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("filter_chip_$option")
            )
        }
    }
}

/**
 * Flowing primary color group filter row powered by imagery-based auto-tagging.
 */
@Composable
private fun ColorGroupFilterRow(
    selectedGroup: String,
    groupCounts: Map<String, Int>,
    selectedLanguage: SupportedLanguage,
    onGroupSelected: (String) -> Unit
) {
    val context = LocalContext.current
    AdaptiveChipStrip(
        horizontalSpacing = 8.dp,
        verticalSpacing = 2.dp,
        modifier = Modifier.testTag("color_group_filter_row")
    ) {
        val isAllSelected = selectedGroup == "All"
        FilterChip(
            selected = isAllSelected,
            onClick = { onGroupSelected("All") },
            label = {
                Text(
                    text = stringResource(R.string.filter_all_groups),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium
                )
            },
            shape = WadaShapes.FilterPill,
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = isAllSelected,
                borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                selectedBorderColor = MaterialTheme.colorScheme.tertiary
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("color_group_chip_All")
        )

        PrimaryColorGroup.entries.forEach { group ->
            val count = groupCounts[group.label] ?: 0
            val isSelected = selectedGroup.equals(group.label, ignoreCase = true)
            val translatedGroup = WadaColorLocalizer.translateFamily(group.label, selectedLanguage, context)
            val labelText = if (count > 0) {
                val safeGroup = AppLocaleManager.isolateForLocale(translatedGroup, selectedLanguage)
                val safeCount = AppLocaleManager.formatBidiMixedLtrSegment(
                    "(${AppLocaleManager.formatInteger(count, selectedLanguage)})",
                    selectedLanguage
                )
                "$safeGroup $safeCount"
            } else {
                translatedGroup
            }

            FilterChip(
                selected = isSelected,
                onClick = {
                    onGroupSelected(if (isSelected) "All" else group.label)
                },
                label = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(ColorUtils.parseSafeColor(group.swatchHex))
                                .border(
                                    BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                    CircleShape
                                )
                        ) {
                            DaltonizerSwatchPatternOverlay(hexColor = group.swatchHex)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                },
                shape = WadaShapes.FilterPill,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (count > 0) 0.55f else 0.3f),
                    selectedBorderColor = MaterialTheme.colorScheme.tertiary
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("color_group_chip_${group.label}")
            )
        }
    }
}
