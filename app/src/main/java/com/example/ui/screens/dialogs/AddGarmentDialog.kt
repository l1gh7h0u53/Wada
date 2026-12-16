package com.example.ui.screens.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.components.AdaptiveChipStrip
import com.example.ui.components.DaltonizerSwatchPatternOverlay
import com.example.ui.theme.WadaShapes
import com.example.util.AccessibilityDescriptionBuilder
import com.example.util.AppLocaleManager
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.LocalAdaptiveLayoutSpec
import com.example.util.WadaColorLocalizer

/**
 * Curated preset swatches from Sanzo Wada's foundational palette.
 */
private val WadaPresetColors = listOf(
    "#1E2C3D" to "Kon-iro (Indigo)",
    "#D94E34" to "Shu-iro (Vermilion)",
    "#568F8B" to "Asagi (Celadon)",
    "#627254" to "Moegi (Bamboo)",
    "#D49B35" to "Yamabuki (Amber)",
    "#7A3E48" to "Azuki (Russet)",
    "#2C4A6F" to "Ruri (Lapis)",
    "#1C1917" to "Kuro (Charcoal)",
    "#F3ECE0" to "Kinari (Ecru)",
    "#8B5A2B" to "Kitsune (Fawn)"
)

/**
 * AddGarmentDialog provides an expressive modal interface for adding
 * a garment to the wardrobe, with category and Wada pigment selection.
 *
 * @param categories Available clothing categories (e.g. Tops, Bottoms, Shoes, Accessories)
 * @param onDismiss Callback when dismissed
 * @param onConfirm Callback with selected category and hex color
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddGarmentDialog(
    categories: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (category: String, hexColor: String) -> Unit
) {
    val context = LocalContext.current
    val accessibility = LocalAccessibilityCapabilities.current
    val adaptive = LocalAdaptiveLayoutSpec.current
    var selectedCategory by remember { mutableStateOf(categories.firstOrNull() ?: "Tops") }
    var selectedHex by remember { mutableStateOf(WadaPresetColors.first().first) }
    var customHexInput by remember { mutableStateOf("") }
    var isCustomInputError by remember { mutableStateOf(false) }

    val dialogSurface = MaterialTheme.colorScheme.surfaceContainerHigh
    val dialogBorder = ColorUtils.ensureHighContrastBorderColor(
        dialogSurface,
        MaterialTheme.colorScheme.outlineVariant,
        accessibility.isHighContrastActive,
        defaultAlpha = 0.45f
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = WadaShapes.AsymmetricHeroCard,
            color = dialogSurface,
            tonalElevation = 6.dp,
            border = if (accessibility.isHighContrastActive) BorderStroke(1.5.dp, dialogBorder) else null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .widthIn(max = if (adaptive.isTabletOrFoldableMode) 540.dp else 380.dp)
                .heightIn(max = 680.dp)
                .testTag("add_garment_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Header with title and close icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.add_garment_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_dismiss),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Section 1: Apparel Category Selection
                Text(
                    text = stringResource(R.string.add_garment_category_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                AdaptiveChipStrip(
                    horizontalSpacing = 8.dp,
                    verticalSpacing = 2.dp
                ) {
                    categories.forEach { category ->
                        val isSelected = selectedCategory == category
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = category },
                            label = { Text(WadaColorLocalizer.localizedCategory(context, category), maxLines = 1) },
                            shape = WadaShapes.FilterPill,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chip_category_$category")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Section 2: Color Preview & Wada Pigments
                Text(
                    text = stringResource(R.string.add_garment_pigment_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))

                // Active Color Banner Preview
                val activeColor = ColorUtils.parseSafeColor(selectedHex)
                val activeToneDesc = AccessibilityDescriptionBuilder.describeTone(context, activeColor)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(WadaShapes.SwatchSquircle)
                        .background(activeColor)
                        .border(
                            BorderStroke(
                                if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                                ColorUtils.ensureHighContrastBorderColor(
                                    activeColor,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    accessibility.isHighContrastActive,
                                    defaultAlpha = 1f
                                )
                            ),
                            WadaShapes.SwatchSquircle
                        )
                        .semantics(mergeDescendants = true) {
                            contentDescription = "${selectedHex.uppercase()}, $activeToneDesc"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    DaltonizerSwatchPatternOverlay(hexColor = selectedHex)
                    Text(
                        text = AppLocaleManager.ltrIsolate(selectedHex.uppercase()),
                        style = MaterialTheme.typography.labelLarge,
                        color = ColorUtils.getContrastingTextColor(activeColor)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Palette Swatch Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(WadaPresetColors) { (hex, name) ->
                        val swatchColor = ColorUtils.parseSafeColor(hex)
                        val isSelected = selectedHex.equals(hex, ignoreCase = true)
                        val swatchTone = AccessibilityDescriptionBuilder.describeTone(context, swatchColor)

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    BorderStroke(
                                        if (isSelected) 2.5.dp else if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else ColorUtils.ensureHighContrastBorderColor(
                                            swatchColor,
                                            MaterialTheme.colorScheme.outlineVariant,
                                            accessibility.isHighContrastActive,
                                            defaultAlpha = 1f
                                        )
                                    ),
                                    CircleShape
                                )
                                .clickable(role = Role.RadioButton) { selectedHex = hex }
                                .semantics {
                                    selected = isSelected
                                    contentDescription = "$name, $swatchTone"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            DaltonizerSwatchPatternOverlay(hexColor = hex)
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = ColorUtils.getContrastingTextColor(swatchColor),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Custom Hex Input Option
                OutlinedTextField(
                    value = customHexInput,
                    onValueChange = { input ->
                        customHexInput = input
                        if (input.isNotBlank()) {
                            val parsed = ColorUtils.parseSafeColor(input, Color.Unspecified)
                            if (parsed != Color.Unspecified) {
                                selectedHex = if (input.startsWith("#")) input else "#$input"
                                isCustomInputError = false
                            } else {
                                isCustomInputError = true
                            }
                        } else {
                            isCustomInputError = false
                        }
                    },
                    label = { Text(stringResource(R.string.add_garment_custom_hex_label)) },
                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                    singleLine = true,
                    isError = isCustomInputError,
                    shape = WadaShapes.SwatchSquircle,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Action Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onConfirm(selectedCategory, selectedHex)
                            onDismiss()
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("confirm_add_garment_button")
                    ) {
                        Text(
                            text = stringResource(R.string.add_garment_save_btn),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
