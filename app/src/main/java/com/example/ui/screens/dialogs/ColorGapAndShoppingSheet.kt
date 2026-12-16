package com.example.ui.screens.dialogs

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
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
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.WadaColor
import com.example.ui.components.AdaptiveTwoPaneLayout
import com.example.ui.components.DaltonizerSwatchPatternOverlay
import com.example.ui.theme.WadaShapes
import com.example.util.AppLocaleManager
import com.example.util.ColorGapAnalysisResult
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.LocalAdaptiveLayoutSpec
import com.example.util.ShoppingCompanionResult
import com.example.util.ShoppingMatchVerdict
import com.example.util.SupportedLanguage
import com.example.util.WadaColorLocalizer

@Composable
fun ColorGapAndShoppingDialog(
    initialTab: Int = 0,
    gapAnalysis: ColorGapAnalysisResult,
    wadaColors: List<WadaColor>,
    selectedLanguage: SupportedLanguage,
    onAnalyzeCandidateHex: (String) -> ShoppingCompanionResult,
    onDismiss: () -> Unit,
    onBeforeExternalLaunch: () -> Unit = {}
) {
    val context = LocalContext.current
    val adaptive = LocalAdaptiveLayoutSpec.current
    val accessibility = LocalAccessibilityCapabilities.current

    var activeTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var candidateHex by remember { mutableStateOf("#1D2A44") }
    var showWadaColorList by remember { mutableStateOf(false) }

    val shoppingResult = remember(candidateHex, gapAnalysis) {
        onAnalyzeCandidateHex(candidateHex)
    }

    // Zero-permission Android Photo Picker for sampling a store item photo
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    val bmp = BitmapFactory.decodeStream(stream, null, opts)
                    if (bmp != null) {
                        candidateHex = sampleCenterDominantHex(bmp)
                        bmp.recycle()
                    }
                }
            }
        }
    }

    // Optional Camera preview snap (quick thumbnail) for in-store shopping check
    val cameraThumbLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            candidateHex = sampleCenterDominantHex(bmp)
            bmp.recycle()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onBeforeExternalLaunch()
            cameraThumbLauncher.launch(null)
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
                .widthIn(max = if (adaptive.isTabletOrFoldableMode) 900.dp else 420.dp)
                .heightIn(max = 700.dp)
                .testTag("color_gap_shopping_dialog")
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
                            text = stringResource(R.string.gap_shopping_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = stringResource(R.string.gap_shopping_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_gap_shopping_dialog_btn")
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
                            modifier = Modifier.testTag("gap_tab_button")
                        ) {
                            Text(
                                text = stringResource(R.string.gap_tab_gaps),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SegmentedButton(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("shopping_tab_button")
                        ) {
                            Text(
                                text = stringResource(R.string.gap_tab_shopping),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                val gapsPane: @Composable () -> Unit = {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Surface(
                                shape = WadaShapes.OutfitPieceShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.gap_current_recreatable,
                                            AppLocaleManager.formatInteger(
                                                gapAnalysis.currentRecreatableCount,
                                                selectedLanguage
                                            )
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        if (gapAnalysis.singleColorUnlocks.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.gap_empty_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        } else {
                            item {
                                Text(
                                    text = stringResource(R.string.gap_single_section_title),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(gapAnalysis.singleColorUnlocks, key = { it.wadaColor.index }) { suggestion ->
                                val pigmentName = WadaColorLocalizer.translateColorName(
                                    englishName = suggestion.wadaColor.name,
                                    language = selectedLanguage,
                                    context = context
                                )
                                val localizedCats = suggestion.suggestedCategories.joinToString(", ") {
                                    WadaColorLocalizer.localizedCategory(context, it)
                                }
                                Card(
                                    shape = WadaShapes.OutfitPieceShape,
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            candidateHex = suggestion.wadaColor.hex
                                            activeTab = 1
                                        }
                                        .testTag("gap_unlock_card_${suggestion.wadaColor.index}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(ColorUtils.parseSafeColor(suggestion.wadaColor.hex))
                                                .border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outlineVariant,
                                                    CircleShape
                                                )
                                        ) {
                                            DaltonizerSwatchPatternOverlay(hexColor = suggestion.wadaColor.hex)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(
                                                    R.string.gap_unlock_line,
                                                    pigmentName,
                                                    AppLocaleManager.formatInteger(
                                                        suggestion.unlockedCount,
                                                        selectedLanguage
                                                    )
                                                ),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = stringResource(R.string.gap_suggested_categories, localizedCats) +
                                                    " • " + AppLocaleManager.ltrIsolate(suggestion.wadaColor.hex.uppercase()),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (gapAnalysis.pairColorUnlocks.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.gap_pair_section_title),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(gapAnalysis.pairColorUnlocks) { pair ->
                                val nameA = WadaColorLocalizer.translateColorName(pair.primaryColor.name, selectedLanguage, context)
                                val nameB = WadaColorLocalizer.translateColorName(pair.secondaryColor.name, selectedLanguage, context)
                                Surface(
                                    shape = WadaShapes.OutfitPieceShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(ColorUtils.parseSafeColor(pair.primaryColor.hex))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(ColorUtils.parseSafeColor(pair.secondaryColor.hex))
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.gap_pair_unlock_line,
                                                nameA,
                                                nameB,
                                                AppLocaleManager.formatInteger(pair.unlockedCount, selectedLanguage)
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val shoppingPane: @Composable () -> Unit = {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Text(
                                text = stringResource(R.string.shopping_question_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        item {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val stackMediaButtons = maxWidth < 280.dp
                                if (stackMediaButtons) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                onBeforeExternalLaunch()
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("shopping_pick_photo_btn")
                                        ) {
                                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.shopping_pick_photo), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val granted = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.CAMERA
                                                ) == PackageManager.PERMISSION_GRANTED
                                                onBeforeExternalLaunch()
                                                if (granted) {
                                                    cameraThumbLauncher.launch(null)
                                                } else {
                                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                                }
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("shopping_camera_btn")
                                        ) {
                                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.shopping_camera_check), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                onBeforeExternalLaunch()
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("shopping_pick_photo_btn")
                                        ) {
                                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.shopping_pick_photo), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val granted = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.CAMERA
                                                ) == PackageManager.PERMISSION_GRANTED
                                                onBeforeExternalLaunch()
                                                if (granted) {
                                                    cameraThumbLauncher.launch(null)
                                                } else {
                                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                                }
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("shopping_camera_btn")
                                        ) {
                                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.shopping_camera_check), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(ColorUtils.parseSafeColor(candidateHex))
                                        .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                ) {
                                    DaltonizerSwatchPatternOverlay(hexColor = candidateHex)
                                }
                                OutlinedTextField(
                                    value = candidateHex,
                                    onValueChange = { candidateHex = it },
                                    label = { Text(stringResource(R.string.shopping_hex_label)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("shopping_hex_input")
                                )
                                FilledTonalButton(
                                    onClick = { showWadaColorList = !showWadaColorList },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("shopping_toggle_wada_pigments_btn")
                                ) {
                                    Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        if (showWadaColorList && wadaColors.isNotEmpty()) {
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(wadaColors.take(40), key = { it.index }) { wColor ->
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(ColorUtils.parseSafeColor(wColor.hex))
                                                .border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outlineVariant,
                                                    CircleShape
                                                )
                                                .clickable { candidateHex = wColor.hex }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            val verdictColor = when (shoppingResult.verdict) {
                                ShoppingMatchVerdict.GREAT_MATCH -> MaterialTheme.colorScheme.primaryContainer
                                ShoppingMatchVerdict.GOOD_MATCH -> MaterialTheme.colorScheme.secondaryContainer
                                ShoppingMatchVerdict.LOW_MATCH -> MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                            val verdictTextRes = when (shoppingResult.verdict) {
                                ShoppingMatchVerdict.GREAT_MATCH -> R.string.shopping_verdict_great
                                ShoppingMatchVerdict.GOOD_MATCH -> R.string.shopping_verdict_good
                                ShoppingMatchVerdict.LOW_MATCH -> R.string.shopping_verdict_low
                            }
                            Surface(
                                shape = WadaShapes.OutfitPieceShape,
                                color = verdictColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("shopping_verdict_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = stringResource(verdictTextRes),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "${shoppingResult.closestWadaName} • " + stringResource(
                                            R.string.shopping_stats_line,
                                            shoppingResult.matchingGarments.size.toString(),
                                            shoppingResult.matchingPalettes.size.toString(),
                                            shoppingResult.newlyUnlockedPaletteCount.toString()
                                        ),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    shoppingResult.bestCategoryToAdd?.let { bestCat ->
                                        Text(
                                            text = stringResource(
                                                R.string.shopping_best_cat_hint,
                                                WadaColorLocalizer.localizedCategory(context, bestCat)
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        if (shoppingResult.matchingGarments.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.shopping_pairing_pieces),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(shoppingResult.matchingGarments.take(8), key = { it.item.id }) { pairing ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(ColorUtils.parseSafeColor(pairing.item.hexColor))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = WadaColorLocalizer.localizedCategory(context, pairing.item.category) +
                                                " • " + pairing.item.wadaColorName.ifBlank { pairing.item.hexColor },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Wada #${pairing.bestPaletteId} • ΔE ${pairing.deltaE.toInt()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    AdaptiveTwoPaneLayout(
                        startPaneWeight = 0.5f,
                        singlePaneContent = {
                            if (activeTab == 0) gapsPane() else shoppingPane()
                        },
                        startPane = { gapsPane() },
                        endPane = { shoppingPane() }
                    )
                }
            }
        }
    }
}

private fun sampleCenterDominantHex(bitmap: android.graphics.Bitmap): String {
    val startX = (bitmap.width * 0.3f).toInt().coerceIn(0, bitmap.width - 1)
    val startY = (bitmap.height * 0.3f).toInt().coerceIn(0, bitmap.height - 1)
    val endX = (bitmap.width * 0.7f).toInt().coerceIn(startX + 1, bitmap.width)
    val endY = (bitmap.height * 0.7f).toInt().coerceIn(startY + 1, bitmap.height)
    var rSum = 0L
    var gSum = 0L
    var bSum = 0L
    var count = 0
    val step = maxOf(1, ((endX - startX) * (endY - startY)) / 400)
    var y = startY
    while (y < endY) {
        var x = startX
        while (x < endX) {
            val px = bitmap.getPixel(x, y)
            rSum += (px shr 16) and 0xFF
            gSum += (px shr 8) and 0xFF
            bSum += px and 0xFF
            count++
            x += step
        }
        y += step
    }
    if (count == 0) return "#1D2A44"
    return String.format(
        java.util.Locale.US,
        "#%02X%02X%02X",
        (rSum / count).toInt(),
        (gSum / count).toInt(),
        (bSum / count).toInt()
    )
}
