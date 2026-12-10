package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClothingItem
import com.example.data.WadaColor
import com.example.data.WadaCombination
import com.example.ui.theme.WadaShapes
import com.example.util.AccessibilityDescriptionBuilder
import com.example.util.AppLocaleManager
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.SupportedLanguage
import com.example.util.WadaColorLocalizer
import com.example.util.WadaColorLore
import com.example.util.WadaColorRegistry
import com.example.util.WeatherCondition
import com.example.util.WeatherGarmentMatch
import com.example.util.WeatherOutfitAdvisor
import com.example.util.WeatherState
import java.util.Date

/**
 * DailyStyleInspirationCard showcases a deterministic daily color combination
 * drawn from Sanzo Wada's 348-palette dictionary, displaying only the colors
 * logged in the user's closet alongside a concise styling tip, optional
 * weather-matched garment suggestions, and an Apply action.
 */
@Composable
fun DailyStyleInspirationCard(
    combination: WadaCombination,
    displayedColors: List<String>,
    wadaColors: List<WadaColor>,
    isApplied: Boolean,
    onApplyPalette: () -> Unit,
    modifier: Modifier = Modifier,
    selectedLanguage: SupportedLanguage = SupportedLanguage.EN,
    weatherEnabled: Boolean = false,
    weatherState: WeatherState = WeatherState.Disabled,
    weatherMatches: List<WeatherGarmentMatch> = emptyList(),
    weatherAdvice: String? = null,
    onEnableWeather: () -> Unit = {},
    onRefreshWeather: () -> Unit = {},
    onDisableWeather: () -> Unit = {},
    onSelectMatchedGarment: (ClothingItem) -> Unit = {},
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val accessibility = LocalAccessibilityCapabilities.current
    val todayLabel = remember(selectedLanguage) {
        AppLocaleManager.formatShortMonthDay(Date(), selectedLanguage)
    }

    val localizedComboName = remember(combination, wadaColors, selectedLanguage, context) {
        WadaColorLocalizer.localizedCombinationName(combination, wadaColors, selectedLanguage, context)
    }

    val formattedComboId = remember(combination.id, selectedLanguage) {
        AppLocaleManager.ltrIsolate(AppLocaleManager.formatInteger(combination.id, selectedLanguage))
    }

    val traditionalSwatches = remember(displayedColors, wadaColors, selectedLanguage, context) {
        displayedColors.map { hex ->
            hex to WadaColorRegistry.findClosestTraditionalColor(hex, wadaColors, selectedLanguage, context)
        }
    }

    val primaryColorLore = remember(traditionalSwatches, selectedLanguage, context) {
        val lead = traditionalSwatches.firstOrNull()?.second
        val query = lead?.japaneseRomaji?.takeIf { it.isNotBlank() && it != "Wada" }
            ?: lead?.wadaName
            ?: ""
        WadaColorLore.getLoreForQuery(query, selectedLanguage, context)
    }

    val cardSurface = MaterialTheme.colorScheme.surfaceContainerHigh
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_style_inspiration_card"),
        shape = WadaShapes.AsymmetricHeroCard,
        colors = CardDefaults.cardColors(
            containerColor = cardSurface
        ),
        border = BorderStroke(
            if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
            ColorUtils.ensureHighContrastBorderColor(
                surfaceColor = cardSurface,
                preferredColor = MaterialTheme.colorScheme.outlineVariant,
                highContrastEnabled = accessibility.isHighContrastActive,
                defaultAlpha = 0.45f
            )
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Top Metadata Row: Daily Badge + Date + Palette Number
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = WadaShapes.FilterPill,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WbSunny,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.daily_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Surface(
                        shape = WadaShapes.FilterPill,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = todayLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onToggleFavorite != null) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("daily_inspiration_favorite_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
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
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = WadaShapes.FilterPill,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        val badgeText = if (com.example.data.CustomPalette.isCustomCombination(combination)) {
                            stringResource(
                                R.string.widget_custom_palette_badge,
                                combination.id - com.example.data.CustomPalette.CUSTOM_PALETTE_ID_OFFSET
                            )
                        } else {
                            stringResource(R.string.palette_no_badge, formattedComboId)
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Palette Title
            Text(
                text = localizedComboName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )

            Spacer(modifier = Modifier.height(12.dp))

            val spokenSwatchesSummary = remember(
                traditionalSwatches,
                selectedLanguage,
                accessibility.isColorCorrectionEnabled,
                context
            ) {
                val names = traditionalSwatches.joinToString(", ") { (hex, trad) ->
                    AccessibilityDescriptionBuilder.describeSwatch(
                        context = context,
                        hex = hex,
                        traditional = trad,
                        language = selectedLanguage,
                        includeFamily = accessibility.isColorCorrectionEnabled
                    )
                }
                val contrast = AccessibilityDescriptionBuilder.describeContrastPair(context, displayedColors)
                "$names. $contrast"
            }

            // Closet-Matched Color Swatches Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        contentDescription = spokenSwatchesSummary
                    },
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                traditionalSwatches.forEach { (hex, traditional) ->
                    val swatchColor = ColorUtils.parseSafeColor(hex)
                    val contrastText = ColorUtils.getContrastingTextColor(swatchColor)

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(swatchColor)
                                .border(
                                    BorderStroke(
                                        if (accessibility.isHighContrastActive) 1.5.dp else 0.75.dp,
                                        ColorUtils.ensureHighContrastBorderColor(
                                            surfaceColor = swatchColor,
                                            preferredColor = Color.Black,
                                            highContrastEnabled = accessibility.isHighContrastActive,
                                            defaultAlpha = 0.1f
                                        )
                                    ),
                                    RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            DaltonizerSwatchPatternOverlay(hexColor = hex)
                            Text(
                                text = AppLocaleManager.ltrIsolate(hex.uppercase()),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = contrastText.copy(alpha = if (accessibility.isHighContrastActive) 1f else 0.9f),
                                maxLines = 1,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = if (traditional.japaneseKanji.isNotBlank()) {
                                AppLocaleManager.formatBidiSeparated(
                                    parts = listOf(traditional.wadaName, traditional.japaneseKanji),
                                    language = selectedLanguage
                                )
                            } else {
                                traditional.wadaName
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Concise Styling Tip Box (without harmony lore)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.daily_styling_tip),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = primaryColorLore.wadaStylingNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Opt-In Weather Clothing Matches Section
            WeatherOutfitSuggestionSection(
                selectedLanguage = selectedLanguage,
                weatherEnabled = weatherEnabled,
                weatherState = weatherState,
                weatherMatches = weatherMatches,
                weatherAdvice = weatherAdvice,
                onEnableWeather = onEnableWeather,
                onRefreshWeather = onRefreshWeather,
                onDisableWeather = onDisableWeather,
                onSelectMatchedGarment = onSelectMatchedGarment
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Apply Daily Palette Action Button
            if (isApplied) {
                FilledTonalButton(
                    onClick = onApplyPalette,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("daily_inspiration_apply_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.daily_applied_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Button(
                    onClick = onApplyPalette,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("daily_inspiration_apply_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.daily_apply_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherOutfitSuggestionSection(
    selectedLanguage: SupportedLanguage,
    weatherEnabled: Boolean,
    weatherState: WeatherState,
    weatherMatches: List<WeatherGarmentMatch>,
    weatherAdvice: String?,
    onEnableWeather: () -> Unit,
    onRefreshWeather: () -> Unit,
    onDisableWeather: () -> Unit,
    onSelectMatchedGarment: (ClothingItem) -> Unit
) {
    val context = LocalContext.current
    val accessibility = LocalAccessibilityCapabilities.current
    val offBtnText = stringResource(R.string.weather_off_btn)
    val offBtnCd = stringResource(R.string.cd_weather_off)
    val weatherSectionBg = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = weatherSectionBg,
        border = BorderStroke(
            if (accessibility.isHighContrastActive) 1.25.dp else 0.75.dp,
            ColorUtils.ensureHighContrastBorderColor(
                surfaceColor = weatherSectionBg,
                preferredColor = MaterialTheme.colorScheme.outlineVariant,
                highContrastEnabled = accessibility.isHighContrastActive,
                defaultAlpha = 0.4f
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_weather_section")
    ) {
        when {
            !weatherEnabled || weatherState is WeatherState.Disabled -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Thermostat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.weather_section_title),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = stringResource(R.string.weather_opt_in_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onEnableWeather,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("daily_weather_enable_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.weather_use_btn), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            weatherState is WeatherState.PermissionRequired -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.weather_perm_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    CompactWeatherPillButton(
                        onClick = onDisableWeather,
                        contentDescription = offBtnCd,
                        modifier = Modifier.testTag("daily_weather_disable_button")
                    ) {
                        Text(
                            text = offBtnText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onEnableWeather,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("daily_weather_enable_button")
                    ) {
                        Text(stringResource(R.string.weather_allow_btn), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            weatherState is WeatherState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.weather_loading),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    CompactWeatherPillButton(
                        onClick = onDisableWeather,
                        contentDescription = offBtnCd,
                        modifier = Modifier.testTag("daily_weather_disable_button")
                    ) {
                        Text(
                            text = offBtnText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            weatherState is WeatherState.Error -> {
                val localizedError = when {
                    weatherState.errorRes != null && weatherState.errorArg != null ->
                        stringResource(weatherState.errorRes, weatherState.errorArg)
                    weatherState.errorRes != null ->
                        stringResource(weatherState.errorRes)
                    else -> weatherState.message
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = localizedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    CompactWeatherPillButton(
                        onClick = onDisableWeather,
                        contentDescription = offBtnCd,
                        modifier = Modifier.testTag("daily_weather_disable_button")
                    ) {
                        Text(
                            text = offBtnText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    CompactWeatherPillButton(
                        onClick = onRefreshWeather,
                        contentDescription = stringResource(R.string.cd_weather_retry),
                        modifier = Modifier.testTag("daily_weather_retry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.weather_retry_btn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            weatherState is WeatherState.Ready -> {
                val info = weatherState.info
                val conditionLabel = stringResource(info.condition.labelRes)
                val cachedSuffix = if (info.isFromCache) stringResource(R.string.weather_cached_suffix) else ""
                val localizedAdvice = remember(info, selectedLanguage, context, weatherAdvice) {
                    WeatherOutfitAdvisor.buildAdvice(info, context, selectedLanguage)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Weather Status Pill + Compact Pill Refresh / Off Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = weatherConditionIcon(info.condition),
                                    contentDescription = conditionLabel,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = AppLocaleManager.formatBidiSeparated(
                                        parts = listOf(
                                            info.formattedTemperature(selectedLanguage),
                                            "$conditionLabel$cachedSuffix"
                                        ),
                                        language = selectedLanguage
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompactWeatherPillButton(
                                onClick = onRefreshWeather,
                                contentDescription = stringResource(R.string.cd_weather_refresh),
                                modifier = Modifier.testTag("daily_weather_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            CompactWeatherPillButton(
                                onClick = onDisableWeather,
                                contentDescription = offBtnCd,
                                modifier = Modifier.testTag("daily_weather_disable_button")
                            ) {
                                Text(
                                    text = offBtnText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Weather Styling Advice
                    Text(
                        text = localizedAdvice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )

                    // Suggested Closet Garments Matching Today's Weather & Palette
                    if (weatherMatches.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("daily_weather_matches_row")
                        ) {
                            items(weatherMatches, key = { it.item.id }) { match ->
                                val itemColor = ColorUtils.parseSafeColor(match.item.hexColor)
                                val localizedCat = remember(match.item.category, selectedLanguage, context) {
                                    WadaColorLocalizer.localizedCategory(context, match.item.category)
                                }
                                val localizedReason = remember(match.item, info, selectedLanguage, context) {
                                    WeatherOutfitAdvisor.buildMatchReason(match.item, info, context, selectedLanguage)
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        0.75.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable { onSelectMatchedGarment(match.item) }
                                        .testTag("daily_weather_match_${match.item.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(itemColor)
                                                .border(
                                                    BorderStroke(0.75.dp, Color.White.copy(alpha = 0.7f)),
                                                    CircleShape
                                                )
                                        ) {
                                            DaltonizerSwatchPatternOverlay(hexColor = match.item.hexColor)
                                        }
                                        Column {
                                            Text(
                                                text = localizedCat,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = localizedReason,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
    }
}

@Composable
private fun CompactWeatherPillButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            border = BorderStroke(
                0.75.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            ),
            modifier = Modifier
                .height(24.dp)
                .widthIn(min = 34.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 10.dp),
                content = content
            )
        }
    }
}

private fun weatherConditionIcon(condition: WeatherCondition): ImageVector {
    return when (condition) {
        WeatherCondition.CLEAR -> Icons.Outlined.WbSunny
        WeatherCondition.PARTLY_CLOUDY -> Icons.Filled.Cloud
        WeatherCondition.CLOUDY, WeatherCondition.FOG -> Icons.Filled.Cloud
        WeatherCondition.RAIN -> Icons.Filled.Umbrella
        WeatherCondition.SNOW -> Icons.Filled.AcUnit
        WeatherCondition.STORM -> Icons.Filled.Thunderstorm
    }
}
