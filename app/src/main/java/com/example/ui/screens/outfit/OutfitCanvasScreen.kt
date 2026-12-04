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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.compose.material.icons.filled.IosShare
import com.example.data.ClothingItem
import com.example.data.WadaColor
import com.example.data.WadaCombination
import com.example.ui.components.DailyStyleInspirationCard
import com.example.ui.components.MinimalistGalleryEmptyState
import com.example.ui.screens.dialogs.PaletteHarmonyInfoDialog
import com.example.ui.theme.WadaShapes
import com.example.util.AppLocaleManager
import com.example.util.ColorMatcher
import com.example.util.ColorUtils
import com.example.util.PaletteExportHelper
import com.example.util.SupportedLanguage
import com.example.util.WadaColorLocalizer
import com.example.util.WeatherService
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
@Composable
fun OutfitCanvasScreen(
    viewModel: WardrobeViewModel,
    onNavigateToCloset: () -> Unit,
    onNavigateToDigitizer: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenHiddenPaletteMode: () -> Unit = {}
) {
    val context = LocalContext.current
    val allClothing by viewModel.allClothing.collectAsState()
    val selectedCombination by viewModel.selectedCombination.collectAsState()
    val dailyInspiration by viewModel.dailyInspiration.collectAsState()
    val selectedGarment by viewModel.selectedGarment.collectAsState()
    val recommendation by viewModel.outfitRecommendations.collectAsState()
    val themeSetting by viewModel.themeSetting.collectAsState()
    val weatherEnabled by viewModel.weatherEnabled.collectAsState()
    val weatherState by viewModel.weatherState.collectAsState()
    val selectedLanguage by viewModel.selectedLanguage.collectAsState()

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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("outfit_canvas_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top Action Bar with adaptive Looks Brand Icon (7-tap Easter egg)
        item {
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
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Top-Left: Looks Brand Icon with secret 7-tap Easter Egg unlock
                Icon(
                    painter = painterResource(id = R.drawable.ic_looks),
                    contentDescription = stringResource(R.string.cd_looks_brand_icon),
                    tint = looksIconColor,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("match_screen_looks_icon")
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null // Silent, secret interaction without revealing hints or toasts
                        ) {
                            val now = System.currentTimeMillis()
                            // If user pauses more than 2 seconds, reset tap counter
                            if (now - lastTapTimestamp < 2000L) {
                                secretTapCount++
                            } else {
                                secretTapCount = 1
                            }
                            lastTapTimestamp = now

                            // Exactly 7 taps unlocks the hidden simple palette mode silently
                            if (secretTapCount >= 7) {
                                secretTapCount = 0
                                onOpenHiddenPaletteMode()
                            }
                        }
                )
            }
        }

        // 2. Minimalist Hero Card or Minimalist Gallery Empty State
        item {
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
                    onToggleExpand = { isDetailsExpanded = !isDetailsExpanded },
                    onNavigateToCloset = onNavigateToCloset,
                    onSelectGarment = { viewModel.selectGarment(it) },
                    onShowInfo = { showHarmonyInfoDialog = true },
                    onExportPng = {
                        PaletteExportHelper.exportAndSharePalette(context, combo, wadaColors, selectedLanguage)
                        val formattedId = AppLocaleManager.ltrIsolate(
                            AppLocaleManager.formatInteger(combo.id, selectedLanguage)
                        )
                        Toast.makeText(
                            context,
                            context.getString(R.string.toast_exporting_palette, formattedId),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        }
    }

        // 3. Daily Style Inspiration Card (shown once >= 2 closet colors are logged)
        dailyInspiration?.let { dailyState ->
            item {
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
                    }
                )
            }
        }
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
            onExportPng = {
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
            onDismiss = { showHarmonyInfoDialog = false }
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
    onToggleExpand: () -> Unit,
    onNavigateToCloset: () -> Unit,
    onSelectGarment: (ClothingItem?) -> Unit,
    onShowInfo: () -> Unit,
    onExportPng: () -> Unit
) {
    val context = LocalContext.current
    val localizedComboName = remember(combo, wadaColors, selectedLanguage, context) {
        WadaColorLocalizer.localizedCombinationName(combo, wadaColors, selectedLanguage, context)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = assessment.scorePercent / 100f,
        animationSpec = tween(durationMillis = 600),
        label = "hero_progress"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("minimalist_hero_match_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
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
                            Text(
                                text = stringResource(
                                    R.string.palette_no_badge,
                                    AppLocaleManager.ltrIsolate(
                                        AppLocaleManager.formatInteger(combo.id, selectedLanguage)
                                    )
                                ),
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
                            overflow = TextOverflow.Ellipsis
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

                // Compact Circular Score Gauge + Action Buttons (Info & Export)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Small 'Info' button for educational color harmony principles
                    IconButton(
                        onClick = onShowInfo,
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerHighest,
                                CircleShape
                            )
                            .testTag("palette_harmony_info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(R.string.cd_palette_harmony_info),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // High-Res PNG Export button for external design apps
                    IconButton(
                        onClick = onExportPng,
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerHighest,
                                CircleShape
                            )
                            .testTag("palette_export_png_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.IosShare,
                            contentDescription = stringResource(R.string.cd_export_palette_png),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Circular Score Gauge
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(50.dp)
                    ) {
                        CircularProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier.fillMaxSize(),
                            color = assessment.badgeColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeWidth = 4.5.dp,
                            strokeCap = StrokeCap.Round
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

            // Swatch Bar: Crisp, modern palette representation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp)),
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
                            .border(BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.08f))),
                        contentAlignment = Alignment.Center
                    ) {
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

            Spacer(modifier = Modifier.height(12.dp))

            // Expandable Details Section Toggle Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleExpand)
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
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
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
        modifier = modifier.testTag("layer_chip_${category.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Swatch dot or empty indicator
            if (garmentColor != null) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(garmentColor)
                        .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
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
