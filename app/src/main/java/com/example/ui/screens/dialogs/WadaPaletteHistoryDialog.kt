package com.example.ui.screens.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
 * WadaPaletteHistoryDialog renders a Material 3 modal bottom sheet
 * presenting the last 5 explored Sanzo Wada color combinations.
 *
 * Enables users to quickly recall and apply past inspirations from the dictionary.
 *
 * @param history List of up to 5 recently explored Wada combinations
 * @param currentCombination The currently active Wada combination
 * @param onSelectCombination Callback when a palette is chosen to drive outfit matching
 * @param onDismiss Callback to close the modal
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WadaPaletteHistoryDialog(
    history: List<WadaCombination>,
    currentCombination: WadaCombination?,
    onSelectCombination: (WadaCombination) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    wadaColors: List<WadaColor> = emptyList(),
    selectedLanguage: SupportedLanguage = SupportedLanguage.EN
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
        modifier = modifier.testTag("wada_palette_history_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp)
        ) {
            // Header Row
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
                                imageVector = Icons.Default.History,
                                contentDescription = stringResource(R.string.cd_palette_history),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = stringResource(R.string.history_dialog_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = stringResource(R.string.history_dialog_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("close_history_sheet_button")
                ) {
                    Text(stringResource(R.string.action_done), style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (history.isEmpty()) {
                // Empty state
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.history_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.history_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(history, key = { _, item -> item.id }) { _, combo ->
                        val isSelected = currentCombination?.id == combo.id

                        HistoryPaletteItem(
                            combination = combo,
                            wadaColors = wadaColors,
                            selectedLanguage = selectedLanguage,
                            isSelected = isSelected,
                            onApply = {
                                onSelectCombination(combo)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Renders an individual historical Wada combination card with swatches and action.
 */
@Composable
private fun HistoryPaletteItem(
    combination: WadaCombination,
    wadaColors: List<WadaColor>,
    selectedLanguage: SupportedLanguage,
    isSelected: Boolean,
    onApply: () -> Unit
) {
    val context = LocalContext.current
    val accessibility = LocalAccessibilityCapabilities.current
    val localizedName = WadaColorLocalizer.localizedCombinationName(
        combination = combination,
        wadaColors = wadaColors,
        language = selectedLanguage,
        context = context
    )
    val cardSurface = if (isSelected) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val itemSpokenDesc = AccessibilityDescriptionBuilder.describePaletteCard(
        context = context,
        combination = combination,
        wadaColors = wadaColors,
        language = selectedLanguage,
        isSelected = isSelected,
        includeColorFamilies = accessibility.isColorCorrectionEnabled
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onApply)
            .semantics(mergeDescendants = true) {
                selected = isSelected
                contentDescription = itemSpokenDesc
            }
            .testTag("history_palette_item_${combination.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardSurface
        ),
        border = BorderStroke(
            width = if (isSelected || accessibility.isHighContrastActive) 2.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                ColorUtils.ensureHighContrastBorderColor(
                    cardSurface,
                    MaterialTheme.colorScheme.outlineVariant,
                    accessibility.isHighContrastActive,
                    defaultAlpha = 0.4f
                )
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Title and selection indicator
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

                if (isSelected) {
                    SuggestionChip(
                        onClick = onApply,
                        shape = CircleShape,
                        label = {
                            Text(
                                stringResource(R.string.history_active_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            labelColor = MaterialTheme.colorScheme.onPrimary,
                            iconContentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = null
                    )
                } else {
                    TextButton(
                        onClick = onApply,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(stringResource(R.string.history_apply_btn), style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Swatch blocks row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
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
