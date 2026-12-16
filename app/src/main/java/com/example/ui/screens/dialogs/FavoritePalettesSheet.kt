package com.example.ui.screens.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.WadaColor
import com.example.data.WadaCombination
import com.example.ui.components.DaltonizerSwatchPatternOverlay
import com.example.ui.theme.WadaShapes
import com.example.util.AccessibilityDescriptionBuilder
import com.example.util.AppLocaleManager
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.SupportedLanguage
import com.example.util.WadaColorLocalizer

/**
 * ModalBottomSheet surfacing all locally bookmarked Sanzo Wada palettes for instant switching
 * and management during outfit planning.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritePalettesSheet(
    favoritePalettes: List<WadaCombination>,
    currentCombination: WadaCombination?,
    wadaColors: List<WadaColor>,
    selectedLanguage: SupportedLanguage,
    onSelectCombination: (WadaCombination) -> Unit,
    onRemoveFavorite: (WadaCombination) -> Unit,
    onBrowsePalettes: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        },
        modifier = modifier.testTag("favorite_palettes_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Bookmarks,
                                contentDescription = stringResource(R.string.cd_open_favorite_palettes),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = stringResource(R.string.favorite_palettes_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = if (favoritePalettes.isEmpty()) {
                                stringResource(R.string.favorite_palettes_subtitle)
                            } else {
                                stringResource(
                                    R.string.favorite_palettes_count,
                                    AppLocaleManager.formatInteger(favoritePalettes.size, selectedLanguage)
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("close_favorite_palettes_sheet_btn")
                ) {
                    Text(stringResource(R.string.action_done), style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (favoritePalettes.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .testTag("favorite_palettes_sheet_empty"),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Bookmark,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.favorite_palettes_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.favorite_palettes_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                onDismiss()
                                onBrowsePalettes()
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("favorite_sheet_browse_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.favorite_palettes_browse_btn),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .testTag("favorite_palettes_sheet_list")
                ) {
                    items(favoritePalettes, key = { it.id }) { combo ->
                        val isSelected = currentCombination?.id == combo.id
                        FavoritePaletteSheetItem(
                            combination = combo,
                            wadaColors = wadaColors,
                            selectedLanguage = selectedLanguage,
                            isSelected = isSelected,
                            onApply = {
                                onSelectCombination(combo)
                                onDismiss()
                            },
                            onRemove = { onRemoveFavorite(combo) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                FilledTonalButton(
                    onClick = {
                        onDismiss()
                        onBrowsePalettes()
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("favorite_sheet_browse_more_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.favorite_palettes_browse_btn),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoritePaletteSheetItem(
    combination: WadaCombination,
    wadaColors: List<WadaColor>,
    selectedLanguage: SupportedLanguage,
    isSelected: Boolean,
    onApply: () -> Unit,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val accessibility = LocalAccessibilityCapabilities.current
    val localizedName = remember(combination, wadaColors, selectedLanguage, context) {
        WadaColorLocalizer.localizedCombinationName(
            combination = combination,
            wadaColors = wadaColors,
            language = selectedLanguage,
            context = context
        )
    }
    val cardSurface = if (isSelected) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val itemSpokenDesc = remember(combination, wadaColors, selectedLanguage, isSelected, accessibility.isColorCorrectionEnabled, context) {
        AccessibilityDescriptionBuilder.describePaletteCard(
            context = context,
            combination = combination,
            wadaColors = wadaColors,
            language = selectedLanguage,
            isSelected = isSelected,
            includeColorFamilies = accessibility.isColorCorrectionEnabled
        )
    }
    val applyActionLabel = stringResource(R.string.a11y_action_apply_palette)
    val unbookmarkActionLabel = stringResource(R.string.a11y_action_unbookmark_palette)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onApply)
            .semantics {
                selected = isSelected
                contentDescription = itemSpokenDesc
                customActions = listOf(
                    CustomAccessibilityAction(applyActionLabel) {
                        onApply()
                        true
                    },
                    CustomAccessibilityAction(unbookmarkActionLabel) {
                        onRemove()
                        true
                    }
                )
            }
            .testTag("favorite_sheet_item_${combination.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurface),
        border = BorderStroke(
            width = if (isSelected || accessibility.isHighContrastActive) 2.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                ColorUtils.ensureHighContrastBorderColor(
                    cardSurface,
                    MaterialTheme.colorScheme.outlineVariant,
                    accessibility.isHighContrastActive,
                    defaultAlpha = 0.45f
                )
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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
                            stringResource(
                                R.string.palette_no_badge,
                                AppLocaleManager.ltrIsolate(
                                    AppLocaleManager.formatInteger(combination.id, selectedLanguage)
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
                        text = localizedName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isSelected) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.history_active_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        TextButton(
                            onClick = onApply,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.history_apply_btn),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("favorite_sheet_remove_btn_${combination.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkRemove,
                            contentDescription = stringResource(R.string.cd_bookmarked_palette),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp)),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                combination.colors.forEach { hex ->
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
                                    Color.Black.copy(alpha = if (accessibility.isHighContrastActive) 0.4f else 0.1f)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        DaltonizerSwatchPatternOverlay(hexColor = hex)
                        Text(
                            text = AppLocaleManager.ltrIsolate(hex.removePrefix("#").uppercase()),
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.9f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
