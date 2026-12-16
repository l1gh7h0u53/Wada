package com.example.ui.screens.dialogs

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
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
import com.example.data.SavedOutfit
import com.example.data.WearLogEntry
import com.example.ui.components.AdaptiveChipStrip
import com.example.ui.components.AdaptiveTwoPaneLayout
import com.example.ui.components.DaltonizerSwatchPatternOverlay
import com.example.ui.theme.WadaShapes
import com.example.util.AppLocaleManager
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.LocalAdaptiveLayoutSpec
import com.example.util.SupportedLanguage

private val LOOKBOOK_OCCASIONS = listOf("Casual", "Work", "Weekend", "Rainy Day", "Formal")

@Composable
private fun localizedOccasionLabel(occasion: String): String {
    return when (occasion) {
        "All" -> stringResource(R.string.occasion_all)
        "Work" -> stringResource(R.string.occasion_work)
        "Weekend" -> stringResource(R.string.occasion_weekend)
        "Rainy Day" -> stringResource(R.string.occasion_rainy_day)
        "Formal" -> stringResource(R.string.occasion_formal)
        else -> stringResource(R.string.occasion_casual)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SaveOutfitDialog(
    defaultTitle: String,
    paletteId: Int,
    harmonyScore: Int,
    onDismiss: () -> Unit,
    onSave: (name: String, occasion: String) -> Unit
) {
    var nameInput by remember { mutableStateOf(defaultTitle) }
    var selectedOccasion by remember { mutableStateOf("Casual") }
    val accessibility = LocalAccessibilityCapabilities.current
    val adaptive = LocalAdaptiveLayoutSpec.current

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
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .widthIn(max = if (adaptive.isTabletOrFoldableMode) 520.dp else 380.dp)
                .heightIn(max = 680.dp)
                .testTag("save_outfit_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.lookbook_save_dialog_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_save_outfit_dialog_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_dismiss)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = WadaShapes.FilterPill,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = if (paletteId > 10_000) {
                                stringResource(R.string.widget_custom_palette_badge, paletteId - 10_000)
                            } else {
                                stringResource(R.string.palette_no_badge, paletteId.toString())
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = WadaShapes.FilterPill,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "${harmonyScore}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(stringResource(R.string.lookbook_name_label)) },
                    placeholder = { Text(stringResource(R.string.lookbook_name_placeholder)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_outfit_name_input")
                )

                Text(
                    text = stringResource(R.string.lookbook_occasion_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                AdaptiveChipStrip(
                    horizontalSpacing = 8.dp,
                    verticalSpacing = 2.dp
                ) {
                    LOOKBOOK_OCCASIONS.forEach { occasion ->
                        FilterChip(
                            selected = selectedOccasion == occasion,
                            onClick = { selectedOccasion = occasion },
                            label = { Text(localizedOccasionLabel(occasion), maxLines = 1) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("save_outfit_occasion_${occasion.lowercase().replace(" ", "_")}")
                        )
                    }
                }

                Button(
                    onClick = { onSave(nameInput, selectedOccasion) },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("confirm_save_outfit_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdded,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.lookbook_save_look_btn),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LookbookAndWearSheetDialog(
    savedOutfits: List<SavedOutfit>,
    wearLogEntries: List<WearLogEntry>,
    allClothing: List<ClothingItem>,
    selectedLanguage: SupportedLanguage,
    onApplySavedOutfit: (SavedOutfit) -> Unit,
    onWoreSavedOutfitToday: (SavedOutfit) -> Unit,
    onDeleteSavedOutfit: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val adaptive = LocalAdaptiveLayoutSpec.current
    val accessibility = LocalAccessibilityCapabilities.current
    var activeTab by remember { mutableIntStateOf(0) }
    var occasionFilter by remember { mutableStateOf("All") }

    val clothesById = remember(allClothing) { allClothing.associateBy { it.id } }
    val filteredOutfits = remember(savedOutfits, occasionFilter) {
        if (occasionFilter == "All") savedOutfits
        else savedOutfits.filter { it.occasion.equals(occasionFilter, ignoreCase = true) }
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
                .widthIn(max = if (adaptive.isTabletOrFoldableMode) 880.dp else 420.dp)
                .heightIn(max = 680.dp)
                .testTag("lookbook_sheet_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.lookbook_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = stringResource(R.string.lookbook_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_lookbook_dialog_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_dismiss)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (!adaptive.isTwoPaneEnabled) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("lookbook_tab_saved")
                        ) {
                            Text(
                                text = stringResource(R.string.lookbook_tab_saved, savedOutfits.size.toString()),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SegmentedButton(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("lookbook_tab_wear_log")
                        ) {
                            Text(
                                text = stringResource(R.string.lookbook_tab_calendar, wearLogEntries.size.toString()),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                val savedPane: @Composable () -> Unit = {
                    Column(modifier = Modifier.fillMaxSize()) {
                        AdaptiveChipStrip(
                            horizontalSpacing = 6.dp,
                            verticalSpacing = 2.dp
                        ) {
                            (listOf("All") + LOOKBOOK_OCCASIONS).forEach { occ ->
                                FilterChip(
                                    selected = occasionFilter == occ,
                                    onClick = { occasionFilter = occ },
                                    label = { Text(localizedOccasionLabel(occ), maxLines = 1) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (filteredOutfits.isEmpty()) {
                            Surface(
                                shape = WadaShapes.OutfitPieceShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.lookbook_empty_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = stringResource(R.string.lookbook_empty_body),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(filteredOutfits, key = { it.id }) { outfit ->
                                    SavedOutfitRowCard(
                                        outfit = outfit,
                                        clothesById = clothesById,
                                        selectedLanguage = selectedLanguage,
                                        onApply = {
                                            onApplySavedOutfit(outfit)
                                            onDismiss()
                                        },
                                        onWoreToday = {
                                            onWoreSavedOutfitToday(outfit)
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.toast_wore_today_logged),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        onDelete = { onDeleteSavedOutfit(outfit.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                val wearPane: @Composable () -> Unit = {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (wearLogEntries.isEmpty()) {
                            Surface(
                                shape = WadaShapes.OutfitPieceShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.wear_log_empty_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = stringResource(R.string.wear_log_empty_body),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(wearLogEntries, key = { it.id }) { entry ->
                                    Surface(
                                        shape = WadaShapes.OutfitPieceShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wear_log_entry_${entry.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CalendarMonth,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = entry.outfitTitle,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = AppLocaleManager.ltrIsolate(entry.dateKey) +
                                                        if (entry.occasion.isNotBlank()) " • ${localizedOccasionLabel(entry.occasion)}" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            val pieceCount = entry.garmentIdsCsv
                                                .split(",")
                                                .count { it.trim().isNotEmpty() }
                                            if (pieceCount > 0) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.secondaryContainer
                                                ) {
                                                    Text(
                                                        text = "${pieceCount}x",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

                Box(modifier = Modifier.weight(1f)) {
                    AdaptiveTwoPaneLayout(
                        startPaneWeight = 0.55f,
                        singlePaneContent = {
                            if (activeTab == 0) savedPane() else wearPane()
                        },
                        startPane = { savedPane() },
                        endPane = { wearPane() }
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedOutfitRowCard(
    outfit: SavedOutfit,
    clothesById: Map<Int, ClothingItem>,
    selectedLanguage: SupportedLanguage,
    onApply: () -> Unit,
    onWoreToday: () -> Unit,
    onDelete: () -> Unit
) {
    val swatches = remember(outfit.paletteColorsCsv) {
        outfit.paletteColorsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }
    val pieceCount = listOfNotNull(outfit.topId, outfit.bottomId, outfit.shoesId, outfit.accessoryId)
        .count { it in clothesById }

    Card(
        shape = WadaShapes.OutfitPieceShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_outfit_card_${outfit.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = outfit.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${localizedOccasionLabel(outfit.occasion)} • ${outfit.harmonyScore}% • " +
                            stringResource(
                                R.string.garment_wear_count_badge,
                                AppLocaleManager.formatInteger(outfit.wearCount, selectedLanguage)
                            ) +
                            if (pieceCount > 0) " • $pieceCount pcs" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_saved_outfit_${outfit.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.cd_delete_garment),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (swatches.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    swatches.forEach { hex ->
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
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackActions = maxWidth < 280.dp
                if (stackActions) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onApply,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("apply_saved_outfit_${outfit.id}")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.lookbook_apply_btn),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onWoreToday,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("wore_saved_outfit_${outfit.id}")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.lookbook_wore_today_btn),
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
                            onClick = onApply,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("apply_saved_outfit_${outfit.id}")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.lookbook_apply_btn),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onWoreToday,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("wore_saved_outfit_${outfit.id}")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.lookbook_wore_today_btn),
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
