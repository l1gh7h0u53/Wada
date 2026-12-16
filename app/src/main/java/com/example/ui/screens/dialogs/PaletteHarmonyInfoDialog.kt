package com.example.ui.screens.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.WadaColor
import com.example.data.WadaCombination
import com.example.ui.components.DaltonizerSwatchPatternOverlay
import com.example.ui.theme.WadaShapes
import com.example.util.AccessibilityDescriptionBuilder
import com.example.util.AppLocaleManager
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.PaletteHarmonyLore
import com.example.util.SupportedLanguage
import com.example.util.WadaColorRegistry

/**
 * PaletteHarmonyInfoDialog: Displays educational snippets about the color harmony principles
 * utilized in the specific Sanzo Wada palette, along with an action to export as a high-resolution PNG.
 */
@Composable
fun PaletteHarmonyInfoDialog(
    combination: WadaCombination,
    wadaColors: List<WadaColor>,
    lore: PaletteHarmonyLore,
    onExportPng: () -> Unit,
    onDismiss: () -> Unit,
    selectedLanguage: SupportedLanguage = SupportedLanguage.EN,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onBeforeExternalLaunch: () -> Unit = {}
) {
    val context = LocalContext.current
    val accessibility = LocalAccessibilityCapabilities.current
    val dialogSurface = MaterialTheme.colorScheme.surface
    val dialogBorder = ColorUtils.ensureHighContrastBorderColor(
        dialogSurface,
        MaterialTheme.colorScheme.outlineVariant,
        accessibility.isHighContrastActive,
        defaultAlpha = 0.5f
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = dialogSurface
            ),
            border = BorderStroke(if (accessibility.isHighContrastActive) 1.5.dp else 1.dp, dialogBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(vertical = 16.dp)
                .testTag("palette_harmony_info_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        Text(
                            text = stringResource(R.string.harmony_dialog_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() }
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onToggleFavorite != null) {
                            IconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dialog_favorite_palette_btn")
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
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_palette_harmony_dialog_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cd_dismiss),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Palette Swatches Row Preview
                val swatchRowDesc = AccessibilityDescriptionBuilder.describePaletteCard(
                    context = context,
                    combination = combination,
                    wadaColors = wadaColors,
                    language = selectedLanguage,
                    isSelected = false,
                    includeColorFamilies = accessibility.isColorCorrectionEnabled
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            BorderStroke(
                                if (accessibility.isHighContrastActive) 1.5.dp else 0.5.dp,
                                ColorUtils.ensureHighContrastBorderColor(
                                    dialogSurface,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    accessibility.isHighContrastActive,
                                    defaultAlpha = 0.5f
                                )
                            ),
                            RoundedCornerShape(12.dp)
                        )
                        .semantics(mergeDescendants = true) {
                            contentDescription = swatchRowDesc
                        },
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    combination.colors.forEach { hex ->
                        val color = ColorUtils.parseSafeColor(hex)
                        val textCol = ColorUtils.getContrastingTextColor(color)
                        val traditional = WadaColorRegistry.findClosestTraditionalColor(
                            hex,
                            wadaColors,
                            selectedLanguage,
                            context
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(color),
                            contentAlignment = Alignment.Center
                        ) {
                            DaltonizerSwatchPatternOverlay(hexColor = hex)
                            Text(
                                text = traditional.wadaName.take(7),
                                style = MaterialTheme.typography.labelSmall,
                                color = textCol.copy(alpha = 0.9f),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Principle Banner
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                        ColorUtils.ensureHighContrastBorderColor(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.outlineVariant,
                            accessibility.isHighContrastActive,
                            defaultAlpha = 0.35f
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = lore.harmonyType,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = lore.principle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = lore.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Application & Design Advice
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .size(18.dp)
                                .padding(top = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.harmony_dialog_advice_title),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = lore.applicationAdvice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Pro Designer Offline Export Formats
                Text(
                    text = stringResource(R.string.export_formats_title),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(8.dp))

                val exportOptions = listOf(
                    com.example.util.PaletteExportHelper.PaletteExportFormat.PNG to R.string.export_format_png,
                    com.example.util.PaletteExportHelper.PaletteExportFormat.ACO to R.string.export_format_aco,
                    com.example.util.PaletteExportHelper.PaletteExportFormat.ASE to R.string.export_format_ase,
                    com.example.util.PaletteExportHelper.PaletteExportFormat.SVG to R.string.export_format_svg,
                    com.example.util.PaletteExportHelper.PaletteExportFormat.CSS to R.string.export_format_css,
                    com.example.util.PaletteExportHelper.PaletteExportFormat.COMPOSE to R.string.export_format_compose
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    exportOptions.chunked(2).forEach { rowPair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPair.forEach { (format, labelRes) ->
                                val isPrimaryPng = format == com.example.util.PaletteExportHelper.PaletteExportFormat.PNG
                                if (isPrimaryPng) {
                                    Button(
                                        onClick = {
                                            onExportPng()
                                            onDismiss()
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("dialog_export_png_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.IosShare,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            onBeforeExternalLaunch()
                                            com.example.util.PaletteExportHelper.exportAndSharePaletteFormat(
                                                context = context,
                                                combination = combination,
                                                wadaColors = wadaColors,
                                                format = format,
                                                language = selectedLanguage
                                            )
                                            onDismiss()
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("dialog_export_${format.extension}_btn")
                                    ) {
                                        Text(
                                            text = stringResource(labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val css = com.example.util.PaletteExportHelper.buildCssTokens(
                                    combination, wadaColors, selectedLanguage
                                )
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                    as? android.content.ClipboardManager
                                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Wada CSS", css))
                                android.widget.Toast.makeText(
                                    context,
                                    context.getString(R.string.toast_tokens_copied, "CSS"),
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dialog_copy_css_btn")
                        ) {
                            Text(stringResource(R.string.export_copy_tokens) + " (CSS)", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val kt = com.example.util.PaletteExportHelper.buildComposeTokens(
                                    combination, wadaColors, selectedLanguage
                                )
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                    as? android.content.ClipboardManager
                                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Wada Compose", kt))
                                android.widget.Toast.makeText(
                                    context,
                                    context.getString(R.string.toast_tokens_copied, "Compose"),
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dialog_copy_compose_btn")
                        ) {
                            Text(stringResource(R.string.export_copy_tokens) + " (KT)", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
