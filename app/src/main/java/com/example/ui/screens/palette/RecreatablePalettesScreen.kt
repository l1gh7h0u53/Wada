package com.example.ui.screens.palette

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.WadaColor
import com.example.data.WadaCombination
import com.example.util.AppLocaleManager
import com.example.util.ColorUtils
import com.example.util.MatchedCategoryPiece
import com.example.util.PaletteExportHelper
import com.example.util.RecreatablePaletteMatch
import com.example.util.SupportedLanguage
import com.example.util.WadaColorLocalizer
import com.example.util.WadaColorRegistry
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

/**
 * RecreatablePalettesScreen: Turns the minimalist palette gallery into an active feature
 * showing ONLY Sanzo Wada palettes that can be recreated with the user's Closet items.
 * Selecting a palette opens a rounded sheet listing strictly one ideal item per category.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecreatablePalettesScreen(
    recreatablePalettes: List<RecreatablePaletteMatch>,
    wadaColors: List<WadaColor>,
    selectedCombination: WadaCombination?,
    onApplyAndOpenMatch: (WadaCombination) -> Unit,
    onAddItemsToCloset: () -> Unit,
    onExitToNormalApp: () -> Unit,
    onBackToAsk: (() -> Unit)? = null,
    selectedLanguage: SupportedLanguage = SupportedLanguage.EN,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToAsk ?: onExitToNormalApp)

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var inspectedMatch by remember { mutableStateOf<RecreatablePaletteMatch?>(null) }

    val totalCount = recreatablePalettes.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { totalCount }
    )

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("recreatable_palettes_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 12.dp, bottom = 18.dp)
        ) {
            // Top Bar: Exit to Normal App + Recreatable Counter Pill + Category Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onExitToNormalApp,
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                        .testTag("recreatable_palettes_exit_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_return_normal_app),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("recreatable_palette_counter")
                ) {
                    val counterText = if (recreatablePalettes.isEmpty()) {
                        stringResource(R.string.recreatable_title_empty)
                    } else {
                        stringResource(
                            R.string.palette_x_of_y,
                            AppLocaleManager.formatInteger((pagerState.currentPage + 1).coerceAtMost(totalCount), selectedLanguage),
                            AppLocaleManager.formatInteger(totalCount, selectedLanguage)
                        )
                    }
                    Text(
                        text = counterText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                val activeMatch = recreatablePalettes.getOrNull(pagerState.currentPage)
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (activeMatch != null) {
                                stringResource(
                                    R.string.recreatable_part_badge,
                                    AppLocaleManager.formatInteger(activeMatch.combination.part, selectedLanguage)
                                )
                            } else {
                                AppLocaleManager.formatInteger(0, selectedLanguage)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (recreatablePalettes.isEmpty()) {
                // Friendly Empty State when no Wada palette can be recreated yet
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        tonalElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                            .testTag("recreatable_palettes_empty_state")
                    ) {
                        Column(
                            modifier = Modifier.padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = stringResource(R.string.recreatable_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = stringResource(R.string.recreatable_empty_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(22.dp))

                            Button(
                                onClick = onAddItemsToCloset,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("recreatable_empty_add_items_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddAPhoto,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.recreatable_add_items_btn),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            FilledTonalButton(
                                onClick = onExitToNormalApp,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("recreatable_empty_open_app_btn")
                            ) {
                                Text(
                                    text = stringResource(R.string.recreatable_open_app_btn),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            } else {
                // Pager swiping through only recreatable palettes
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("recreatable_palette_pager"),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    pageSpacing = 16.dp
                ) { page ->
                    val match = recreatablePalettes[page]
                    RecreatablePaletteCard(
                        match = match,
                        wadaColors = wadaColors,
                        selectedLanguage = selectedLanguage,
                        isSelected = selectedCombination?.id == match.combination.id,
                        onSelectPalette = { inspectedMatch = match },
                        onExportPng = {
                            PaletteExportHelper.exportAndSharePalette(
                                context,
                                match.combination,
                                wadaColors,
                                selectedLanguage
                            )
                            Toast.makeText(
                                context,
                                context.getString(
                                    R.string.toast_exporting_palette,
                                    AppLocaleManager.formatInteger(match.combination.id, selectedLanguage)
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Footer: Previous + View Perfect Closet Items + Next (all fully rounded pills)
                val currentMatch = recreatablePalettes.getOrNull(pagerState.currentPage)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            if (pagerState.currentPage > 0) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            }
                        },
                        enabled = pagerState.currentPage > 0,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("recreatable_palette_prev_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_prev_recreatable_palette)
                        )
                    }

                    Button(
                        onClick = { currentMatch?.let { inspectedMatch = it } },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                            .height(48.dp)
                            .testTag("recreatable_select_palette_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Checkroom,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.recreatable_view_pieces_btn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    FilledTonalIconButton(
                        onClick = {
                            if (pagerState.currentPage < recreatablePalettes.size - 1) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                        enabled = pagerState.currentPage < recreatablePalettes.size - 1,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("recreatable_palette_next_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = stringResource(R.string.cd_next_recreatable_palette)
                        )
                    }
                }
            }
        }
    }

    // Breakdown Sheet: strictly 1 ideal garment per category for the chosen palette
    inspectedMatch?.let { match ->
        ModalBottomSheet(
            onDismissRequest = { inspectedMatch = null },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.testTag("recreatable_palette_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val localizedSheetComboName = remember(match.combination, wadaColors, selectedLanguage, context) {
                        WadaColorLocalizer.localizedCombinationName(
                            match.combination,
                            wadaColors,
                            selectedLanguage,
                            context
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.recreatable_sheet_header_badge,
                                    AppLocaleManager.formatInteger(match.combination.id, selectedLanguage),
                                    AppLocaleManager.formatInteger(match.matchedPieces.size, selectedLanguage)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = localizedSheetComboName.ifBlank {
                                stringResource(
                                    R.string.palette_number_title,
                                    AppLocaleManager.formatInteger(match.combination.id, selectedLanguage)
                                )
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.recreatable_sheet_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .testTag("recreatable_sheet_items_list")
                ) {
                    items(match.matchedPieces, key = { "${it.category}_${it.item.id}" }) { piece ->
                        MatchedCategoryPieceRow(
                            piece = piece,
                            wadaColors = wadaColors,
                            selectedLanguage = selectedLanguage
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Sheet Action Buttons (all fully rounded pills; Close returns to normal app)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            inspectedMatch = null
                            onExitToNormalApp()
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("recreatable_sheet_close_btn")
                    ) {
                        Text(stringResource(R.string.action_close), fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = {
                            inspectedMatch = null
                            onApplyAndOpenMatch(match.combination)
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1.35f)
                            .heightIn(min = 48.dp)
                            .testTag("recreatable_sheet_apply_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.recreatable_apply_to_match_btn), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun RecreatablePaletteCard(
    match: RecreatablePaletteMatch,
    wadaColors: List<WadaColor>,
    selectedLanguage: SupportedLanguage,
    isSelected: Boolean,
    onSelectPalette: () -> Unit,
    onExportPng: () -> Unit
) {
    val context = LocalContext.current
    val combination = match.combination
    val slotCategoryByHex = remember(match) {
        match.matchedPieces.associate { it.paletteHex to it.category }
    }
    val localizedTitle = remember(combination, wadaColors, selectedLanguage, context) {
        WadaColorLocalizer.localizedCombinationName(combination, wadaColors, selectedLanguage, context)
    }

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onSelectPalette)
            .testTag("recreatable_palette_card_${combination.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.palette_number_title,
                                AppLocaleManager.formatInteger(combination.id, selectedLanguage)
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.recreatable_items_count,
                                    AppLocaleManager.formatInteger(match.matchedPieces.size, selectedLanguage)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (localizedTitle.isNotBlank()) {
                        Text(
                            text = localizedTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onExportPng,
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
                        .testTag("recreatable_palette_export_btn_${combination.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.IosShare,
                        contentDescription = stringResource(R.string.cd_export_palette_png),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                combination.colors.forEach { hex ->
                    val parsedColor = ColorUtils.parseSafeColor(hex)
                    val textColor = ColorUtils.getContrastingTextColor(parsedColor)
                    val traditional = remember(hex, wadaColors, selectedLanguage, context) {
                        WadaColorRegistry.findClosestTraditionalColor(hex, wadaColors, selectedLanguage, context)
                    }
                    val matchedCategory = slotCategoryByHex[hex]

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = parsedColor,
                        border = BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.12f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = traditional.wadaName,
                                    color = textColor,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (traditional.japaneseRomaji.isNotBlank() || traditional.japaneseKanji.isNotBlank()) {
                                    Text(
                                        text = "${traditional.japaneseRomaji} • ${traditional.japaneseKanji}",
                                        color = textColor.copy(alpha = 0.85f),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (matchedCategory != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = textColor.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = WadaColorLocalizer.localizedCategory(context, matchedCategory).uppercase(),
                                            color = textColor,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = textColor.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = AppLocaleManager.ltrIsolate(hex.uppercase()),
                                        color = textColor,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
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

@Composable
private fun MatchedCategoryPieceRow(
    piece: MatchedCategoryPiece,
    wadaColors: List<WadaColor>,
    selectedLanguage: SupportedLanguage
) {
    val context = LocalContext.current
    val item = piece.item
    val garmentColor = ColorUtils.parseSafeColor(item.hexColor)
    val traditional = remember(item.hexColor, wadaColors, selectedLanguage, context) {
        WadaColorRegistry.findClosestTraditionalColor(item.hexColor, wadaColors, selectedLanguage, context)
    }
    val localizedCategory = WadaColorLocalizer.localizedCategory(context, piece.category)
    val accuracyPercent = (100.0 - piece.deltaE * 1.5).roundToInt().coerceIn(55, 99)

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recreatable_piece_${piece.category}_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val imageFile = remember(item.filePath) {
                if (item.filePath.isNotBlank()) File(item.filePath) else null
            }
            if (imageFile != null && imageFile.exists() && imageFile.length() > 0L) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageFile)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(R.string.cd_garment_photo, localizedCategory),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(BorderStroke(1.5.dp, garmentColor), CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(garmentColor)
                        .border(BorderStroke(1.5.dp, Color.White.copy(alpha = 0.6f)), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Checkroom,
                        contentDescription = null,
                        tint = ColorUtils.getContrastingTextColor(garmentColor),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = localizedCategory.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = AppLocaleManager.ltrIsolate(item.hexColor.uppercase()),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${traditional.wadaName} • ${traditional.japaneseKanji}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = AppLocaleManager.formatPercent(accuracyPercent, selectedLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
