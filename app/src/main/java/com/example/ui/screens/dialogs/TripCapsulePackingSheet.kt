package com.example.ui.screens.dialogs

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Luggage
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.PackingListItem
import com.example.data.PackingTrip
import com.example.data.WadaCombination
import com.example.data.WardrobeSeason
import com.example.ui.components.AdaptiveChipStrip
import com.example.ui.components.AdaptiveTwoPaneLayout
import com.example.ui.components.DaltonizerSwatchPatternOverlay
import com.example.ui.theme.WadaShapes
import com.example.util.AppLocaleManager
import com.example.util.CapsulePackingPlan
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.LocalAdaptiveLayoutSpec
import com.example.util.SupportedLanguage
import com.example.util.WadaColorLocalizer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TripCapsulePackingDialog(
    trips: List<PackingTrip>,
    packingItems: List<PackingListItem>,
    availablePalettes: List<WadaCombination>,
    initialSeason: WardrobeSeason,
    selectedLanguage: SupportedLanguage,
    onPreviewPlan: (days: Int, season: WardrobeSeason, targetPalette: WadaCombination?) -> CapsulePackingPlan,
    onBuildAndSaveTrip: (name: String, days: Int, season: WardrobeSeason, targetPalette: WadaCombination?) -> Unit,
    onToggleItemPacked: (PackingListItem) -> Unit,
    onDeleteTrip: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val adaptive = LocalAdaptiveLayoutSpec.current
    val accessibility = LocalAccessibilityCapabilities.current

    var tripName by remember { mutableStateOf("") }
    var days by remember { mutableIntStateOf(4) }
    var selectedSeason by remember { mutableStateOf(initialSeason) }
    var selectedPalette by remember { mutableStateOf<WadaCombination?>(null) }
    var selectedTripId by remember(trips) { mutableStateOf(trips.firstOrNull()?.id) }

    val previewPlan = remember(days, selectedSeason, selectedPalette) {
        onPreviewPlan(days, selectedSeason, selectedPalette)
    }

    val activeTrip = remember(trips, selectedTripId) {
        trips.firstOrNull { it.id == selectedTripId } ?: trips.firstOrNull()
    }
    val activeTripItems = remember(packingItems, activeTrip) {
        if (activeTrip == null) emptyList()
        else packingItems.filter { it.tripId == activeTrip.id }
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
                .widthIn(max = if (adaptive.isTabletOrFoldableMode) 920.dp else 420.dp)
                .heightIn(max = 720.dp)
                .testTag("trip_packing_dialog")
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
                            text = stringResource(R.string.packing_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = stringResource(R.string.packing_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_trip_packing_dialog_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_dismiss)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val builderPane: @Composable () -> Unit = {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            OutlinedTextField(
                                value = tripName,
                                onValueChange = { tripName = it },
                                label = { Text(stringResource(R.string.packing_trip_name_label)) },
                                placeholder = { Text(stringResource(R.string.packing_trip_name_placeholder)) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("packing_trip_name_input")
                            )
                        }

                        item {
                            Text(
                                text = stringResource(
                                    R.string.packing_days_label,
                                    AppLocaleManager.formatInteger(days, selectedLanguage)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            AdaptiveChipStrip(
                                horizontalSpacing = 6.dp,
                                verticalSpacing = 2.dp
                            ) {
                                (3..7).forEach { d ->
                                    FilterChip(
                                        selected = days == d,
                                        onClick = { days = d },
                                        label = { Text("${d}d", maxLines = 1) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("packing_days_chip_$d")
                                    )
                                }
                            }
                        }

                        item {
                            AdaptiveChipStrip(
                                horizontalSpacing = 6.dp,
                                verticalSpacing = 2.dp
                            ) {
                                WardrobeSeason.entries.forEach { season ->
                                    FilterChip(
                                        selected = selectedSeason == season,
                                        onClick = { selectedSeason = season },
                                        label = { Text(localizedSeasonName(season), maxLines = 1) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }

                        item {
                            Text(
                                text = stringResource(R.string.packing_target_palette_label),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedPalette == null,
                                        onClick = { selectedPalette = null },
                                        label = { Text(stringResource(R.string.packing_any_palette)) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                                items(availablePalettes.take(15), key = { it.id }) { combo ->
                                    FilterChip(
                                        selected = selectedPalette?.id == combo.id,
                                        onClick = { selectedPalette = combo },
                                        label = { Text("#${combo.id}") },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = WadaShapes.OutfitPieceShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (previewPlan.selectedItems.isEmpty()) {
                                            stringResource(R.string.packing_empty_closet)
                                        } else {
                                            stringResource(
                                                R.string.packing_preview_summary,
                                                previewPlan.selectedItems.size.toString(),
                                                previewPlan.distinctOutfitCount.toString()
                                            )
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    if (previewPlan.selectedItems.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            previewPlan.selectedItems.take(8).forEach { garment ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(ColorUtils.parseSafeColor(garment.hexColor))
                                                ) {
                                                    DaltonizerSwatchPatternOverlay(hexColor = garment.hexColor)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Button(
                                onClick = {
                                    onBuildAndSaveTrip(tripName, days, selectedSeason, selectedPalette)
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.toast_packing_saved),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                enabled = previewPlan.selectedItems.isNotEmpty(),
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("build_save_packing_btn")
                            ) {
                                Icon(Icons.Filled.Luggage, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.packing_generate_save_btn),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (previewPlan.dailyOutfits.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.packing_daily_outfits_title),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(previewPlan.dailyOutfits) { dayOutfit ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "D${dayOutfit.dayNumber}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            dayOutfit.items.forEach { piece ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clip(CircleShape)
                                                        .background(ColorUtils.parseSafeColor(piece.hexColor))
                                                )
                                            }
                                        }
                                        Text(
                                            text = "#${dayOutfit.combination.id} • ${dayOutfit.harmonyScore}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val checklistPane: @Composable () -> Unit = {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = stringResource(R.string.packing_saved_trips_title),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        if (trips.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(trips, key = { it.id }) { trip ->
                                    InputChip(
                                        selected = activeTrip?.id == trip.id,
                                        onClick = { selectedTripId = trip.id },
                                        label = { Text("${trip.name} (${trip.days}d)") },
                                        trailingIcon = {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .clickable { onDeleteTrip(trip.id) }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = stringResource(R.string.cd_delete_garment),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("packing_trip_chip_${trip.id}")
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        if (activeTrip != null && activeTripItems.isNotEmpty()) {
                            val packedCount = activeTripItems.count { it.isPacked }
                            Text(
                                text = stringResource(
                                    R.string.packing_progress_format,
                                    packedCount.toString(),
                                    activeTripItems.size.toString()
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(activeTripItems, key = { it.id }) { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                            .clickable { onToggleItemPacked(item) }
                                            .padding(horizontal = 10.dp, vertical = 10.dp)
                                            .testTag("packing_item_row_${item.id}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (item.isPacked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                            contentDescription = null,
                                            tint = if (item.isPacked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(ColorUtils.parseSafeColor(item.hexColor))
                                        )
                                        Text(
                                            text = WadaColorLocalizer.localizedCategory(context, item.category) +
                                                " • " + item.label.substringAfter("• ", item.label),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                textDecoration = if (item.isPacked) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    AdaptiveTwoPaneLayout(
                        startPaneWeight = 0.52f,
                        singlePaneContent = {
                            var mobileTab by remember { mutableIntStateOf(if (trips.isEmpty()) 0 else 1) }
                            Column(modifier = Modifier.fillMaxSize()) {
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    SegmentedButton(
                                        selected = mobileTab == 0,
                                        onClick = { mobileTab = 0 },
                                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.packing_generate_save_btn),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    SegmentedButton(
                                        selected = mobileTab == 1,
                                        onClick = { mobileTab = 1 },
                                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                                    ) {
                                        Text(
                                            text = "${trips.size} Lists",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (mobileTab == 0) builderPane() else checklistPane()
                                }
                            }
                        },
                        startPane = { builderPane() },
                        endPane = { checklistPane() }
                    )
                }
            }
        }
    }
}

@Composable
fun localizedSeasonName(season: WardrobeSeason): String {
    return when (season) {
        WardrobeSeason.ALL -> stringResource(R.string.season_all)
        WardrobeSeason.SPRING -> stringResource(R.string.season_spring)
        WardrobeSeason.SUMMER -> stringResource(R.string.season_summer)
        WardrobeSeason.AUTUMN -> stringResource(R.string.season_autumn)
        WardrobeSeason.WINTER -> stringResource(R.string.season_winter)
    }
}
