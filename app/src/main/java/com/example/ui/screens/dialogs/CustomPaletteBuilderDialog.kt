package com.example.ui.screens.dialogs

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ClothingItem
import com.example.data.CustomPalette
import com.example.data.WadaColor
import com.example.ui.components.DaltonizerSwatchPatternOverlay
import com.example.ui.theme.WadaShapes
import com.example.util.AppLocaleManager
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.LocalAdaptiveLayoutSpec
import com.example.util.SupportedLanguage
import com.example.util.WadaColorLocalizer

@Composable
fun CustomPaletteBuilderDialog(
    wadaColors: List<WadaColor>,
    closetItems: List<ClothingItem>,
    savedCustomPalettes: List<CustomPalette>,
    selectedLanguage: SupportedLanguage,
    onCreatePalette: (name: String, colors: List<String>, notes: String) -> Unit,
    onApplyCustomPalette: (CustomPalette) -> Unit,
    onDeleteCustomPalette: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accessibility = LocalAccessibilityCapabilities.current
    val adaptive = LocalAdaptiveLayoutSpec.current

    var paletteName by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var hexDraft by remember { mutableStateOf("#BA7A5E") }
    var pigmentSearch by remember { mutableStateOf("") }
    var selectedSwatches by remember { mutableStateOf(listOf("#1D2A44", "#E5BFB1")) }

    val filteredWadaColors = remember(wadaColors, pigmentSearch, selectedLanguage) {
        val q = pigmentSearch.trim()
        if (q.isBlank()) {
            wadaColors.take(40)
        } else {
            wadaColors.filter { color ->
                val localized = WadaColorLocalizer.translateColorName(color.name, selectedLanguage, context)
                color.name.contains(q, ignoreCase = true) ||
                    localized.contains(q, ignoreCase = true) ||
                    color.hex.contains(q, ignoreCase = true)
            }.take(40)
        }
    }

    fun addSwatchHex(rawHex: String) {
        val normalized = ColorUtils.toHexString(ColorUtils.parseSafeColor(rawHex))
        if (normalized !in selectedSwatches && selectedSwatches.size < 4) {
            selectedSwatches = selectedSwatches + normalized
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(
                if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = if (adaptive.isTabletOrFoldableMode) 760.dp else 420.dp)
                .heightIn(max = 700.dp)
                .testTag("custom_palette_builder_dialog")
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.custom_palette_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = stringResource(R.string.custom_palette_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_custom_palette_dialog_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_dismiss))
                        }
                    }
                }

                // Selected 2-4 swatches preview
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        selectedSwatches.forEachIndexed { idx, hex ->
                            Surface(
                                shape = WadaShapes.OutfitPieceShape,
                                color = ColorUtils.parseSafeColor(hex),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .clickable {
                                        if (selectedSwatches.size > 2) {
                                            selectedSwatches = selectedSwatches.filterIndexed { i, _ -> i != idx }
                                        }
                                    }
                                    .testTag("custom_palette_swatch_$idx")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    DaltonizerSwatchPatternOverlay(hexColor = hex)
                                    Text(
                                        text = AppLocaleManager.ltrIsolate(hex),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ColorUtils.getContrastingTextColor(ColorUtils.parseSafeColor(hex))
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = paletteName,
                        onValueChange = { paletteName = it },
                        label = { Text(stringResource(R.string.custom_palette_name_label)) },
                        placeholder = { Text(stringResource(R.string.custom_palette_name_placeholder)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_palette_name_input")
                    )
                }

                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(stringResource(R.string.custom_palette_notes_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Add custom hex
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = hexDraft,
                            onValueChange = { hexDraft = it },
                            label = { Text(stringResource(R.string.custom_palette_add_hex)) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = { addSwatchHex(hexDraft) },
                            enabled = selectedSwatches.size < 4,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("custom_palette_add_hex_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Pick from Closet colors if present
                if (closetItems.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(closetItems.distinctBy { it.hexColor.uppercase() }.take(14), key = { it.id }) { item ->
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(ColorUtils.parseSafeColor(item.hexColor))
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                        .clickable { addSwatchHex(item.hexColor) }
                                )
                            }
                        }
                    }
                }

                // Searchable 143 Wada colors picker
                item {
                    OutlinedTextField(
                        value = pigmentSearch,
                        onValueChange = { pigmentSearch = it },
                        label = { Text(stringResource(R.string.custom_palette_add_wada)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredWadaColors, key = { it.index }) { wColor ->
                            val localized = WadaColorLocalizer.translateColorName(wColor.name, selectedLanguage, context)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(60.dp)
                                    .clickable { addSwatchHex(wColor.hex) }
                                    .testTag("custom_palette_wada_color_${wColor.index}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(ColorUtils.parseSafeColor(wColor.hex))
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                ) {
                                    DaltonizerSwatchPatternOverlay(hexColor = wColor.hex)
                                }
                                Text(
                                    text = localized,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            onCreatePalette(paletteName, selectedSwatches, notes)
                            Toast.makeText(
                                context,
                                context.getString(R.string.toast_custom_palette_saved),
                                Toast.LENGTH_SHORT
                            ).show()
                            onDismiss()
                        },
                        enabled = selectedSwatches.size in 2..4,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_custom_palette_btn")
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.custom_palette_save_btn),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (savedCustomPalettes.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(
                                R.string.custom_palette_saved_section,
                                savedCustomPalettes.size.toString()
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(savedCustomPalettes, key = { it.id }) { custom ->
                        Surface(
                            shape = WadaShapes.OutfitPieceShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onApplyCustomPalette(custom)
                                    onDismiss()
                                }
                                .testTag("saved_custom_palette_card_${custom.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    custom.colorList().forEach { hex ->
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(ColorUtils.parseSafeColor(hex))
                                        )
                                    }
                                }
                                Text(
                                    text = custom.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onDeleteCustomPalette(custom.id) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("delete_custom_palette_${custom.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = stringResource(R.string.cd_delete_garment),
                                        tint = MaterialTheme.colorScheme.error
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
