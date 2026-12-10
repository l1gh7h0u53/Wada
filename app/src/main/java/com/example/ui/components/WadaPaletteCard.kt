package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.WadaColor
import com.example.data.WadaCombination
import com.example.ui.theme.WadaShapes
import com.example.util.AccessibilityDescriptionBuilder
import com.example.util.AppLocaleManager
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.SupportedLanguage
import com.example.util.WadaColorLocalizer
import com.example.util.accessibleTween

/**
 * WadaPaletteCard renders a historical color combination from Sanzo Wada's dictionary.
 *
 * @param combination The Sanzo Wada combination
 * @param isSelected Whether this combination is currently driving the outfit match & theme
 * @param onSelect Callback when user selects this combination
 */
@Composable
fun WadaPaletteCard(
    combination: WadaCombination,
    isSelected: Boolean,
    onSelect: () -> Unit,
    wadaColors: List<WadaColor> = emptyList(),
    selectedLanguage: SupportedLanguage = SupportedLanguage.EN,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val accessibility = LocalAccessibilityCapabilities.current
    val formattedNumber = remember(combination.id, selectedLanguage) {
        AppLocaleManager.ltrIsolate(AppLocaleManager.formatInteger(combination.id, selectedLanguage))
    }
    val localizedName = remember(combination, wadaColors, selectedLanguage, context) {
        WadaColorLocalizer.localizedCombinationName(combination, wadaColors, selectedLanguage, context)
    }
    val spokenPaletteDesc = remember(
        combination,
        wadaColors,
        selectedLanguage,
        isSelected,
        accessibility.isColorCorrectionEnabled,
        context
    ) {
        AccessibilityDescriptionBuilder.describePaletteCard(
            context = context,
            combination = combination,
            wadaColors = wadaColors,
            language = selectedLanguage,
            isSelected = isSelected,
            includeColorFamilies = accessibility.isColorCorrectionEnabled
        )
    }

    val cardContainer = if (isSelected) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            ColorUtils.ensureHighContrastBorderColor(
                surfaceColor = cardContainer,
                preferredColor = MaterialTheme.colorScheme.outlineVariant,
                highContrastEnabled = accessibility.isHighContrastActive,
                defaultAlpha = 0.4f
            )
        },
        animationSpec = accessibleTween(accessibility.isReducedMotionEnabled, 200),
        label = "palette_border"
    )

    val bookmarkActionLabel = stringResource(
        if (isFavorite) R.string.a11y_action_unbookmark_palette else R.string.a11y_action_bookmark_palette
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onSelect)
            .semantics(mergeDescendants = onToggleFavorite == null) {
                selected = isSelected
                contentDescription = spokenPaletteDesc
                if (onToggleFavorite != null) {
                    customActions = listOf(
                        CustomAccessibilityAction(bookmarkActionLabel) {
                            onToggleFavorite()
                            true
                        }
                    )
                }
            }
            .testTag("wada_combo_card_${combination.id}"),
        shape = WadaShapes.OutfitPieceShape,
        colors = CardDefaults.cardColors(containerColor = cardContainer),
        border = BorderStroke(if (isSelected) 2.dp else if (accessibility.isHighContrastActive) 1.5.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Combo Number and Selection Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = WadaShapes.FilterPill,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        val badgeText = if (com.example.data.CustomPalette.isCustomCombination(combination)) {
                            stringResource(
                                R.string.widget_custom_palette_badge,
                                combination.id - com.example.data.CustomPalette.CUSTOM_PALETTE_ID_OFFSET
                            )
                        } else {
                            stringResource(R.string.palette_no_badge, formattedNumber)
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
                        text = localizedName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onToggleFavorite != null) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("wada_combo_favorite_btn_${combination.id}")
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

                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = stringResource(R.string.cd_active_combination),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Swatches Row: Visual color blocks representing the combination
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp)),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                combination.colors.forEachIndexed { _, hex ->
                    val color = ColorUtils.parseSafeColor(hex)
                    val textColor = ColorUtils.getContrastingTextColor(color)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(color)
                            .border(
                                BorderStroke(
                                    if (accessibility.isHighContrastActive) 1.dp else 0.5.dp,
                                    ColorUtils.ensureHighContrastBorderColor(
                                        surfaceColor = color,
                                        preferredColor = Color.Black,
                                        highContrastEnabled = accessibility.isHighContrastActive,
                                        defaultAlpha = 0.1f
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        DaltonizerSwatchPatternOverlay(hexColor = hex)
                        Text(
                            text = AppLocaleManager.ltrIsolate(hex.removePrefix("#").uppercase()),
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = if (accessibility.isHighContrastActive) 1f else 0.85f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
