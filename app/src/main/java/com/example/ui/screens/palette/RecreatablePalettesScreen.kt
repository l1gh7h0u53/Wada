package com.example.ui.screens.palette

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.WadaColor
import com.example.data.WadaCombination
import com.example.ui.components.AdaptiveTwoPaneLayout
import com.example.ui.components.DaltonizerSwatchPatternOverlay
import com.example.util.AccessibilityDescriptionBuilder
import com.example.util.AppLocaleManager
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.LocalAdaptiveLayoutSpec
import com.example.util.MatchedCategoryPiece
import com.example.util.PaletteExportHelper
import com.example.util.RecreatablePaletteMatch
import com.example.util.SupportedLanguage
import com.example.util.SystemAccessibilityBridge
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
    favoritePaletteIds: Set<Int> = emptySet(),
    onToggleFavoritePalette: (WadaCombination) -> Unit = {},
    onBeforeExternalLaunch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToAsk ?: onExitToNormalApp)

    val context = LocalContext.current
    val view = LocalView.current
    val accessibility = LocalAccessibilityCapabilities.current
    val adaptive = LocalAdaptiveLayoutSpec.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val coroutineScope = rememberCoroutineScope()
    var inspectedMatch by remember { mutableStateOf<RecreatablePaletteMatch?>(null) }

    val handleBookmarkToggle: (WadaCombination) -> Unit = { combo ->
        val willFavorite = combo.id !in favoritePaletteIds
        onToggleFavoritePalette(combo)
        val formattedId = AppLocaleManager.ltrIsolate(
            AppLocaleManager.formatInteger(combo.id, selectedLanguage)
        )
        val plainId = AppLocaleManager.formatInteger(combo.id, selectedLanguage)
        Toast.makeText(
            context,
            context.getString(
                if (willFavorite) R.string.toast_palette_bookmarked else R.string.toast_palette_unbookmarked,
                formattedId
            ),
            Toast.LENGTH_SHORT
        ).show()
        SystemAccessibilityBridge.announce(
            view,
            context.getString(
                if (willFavorite) R.string.a11y_announce_palette_bookmarked else R.string.a11y_announce_palette_unbookmarked,
                plainId
            )
        )
    }

    val totalCount = recreatablePalettes.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { totalCount }
    )

    var hasAnnouncedInitialPage by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState.currentPage, recreatablePalettes.size) {
        if (recreatablePalettes.isEmpty()) return@LaunchedEffect
        if (!hasAnnouncedInitialPage) {
            hasAnnouncedInitialPage = true
            return@LaunchedEffect
        }
        val match = recreatablePalettes.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
        val comboName = WadaColorLocalizer.localizedCombinationName(
            match.combination,
            wadaColors,
            selectedLanguage,
            context
        )
        SystemAccessibilityBridge.announce(
            view,
            context.getString(
                R.string.a11y_announce_recreatable_page,
                AppLocaleManager.formatInteger(pagerState.currentPage + 1, selectedLanguage),
                AppLocaleManager.formatInteger(totalCount, selectedLanguage),
                comboName
            )
        )
    }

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
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown || recreatablePalettes.isEmpty()) {
                        return@onPreviewKeyEvent false
                    }
                    when (keyEvent.key) {
                        Key.DirectionLeft -> {
                            val targetPage = if (isRtl) pagerState.currentPage + 1 else pagerState.currentPage - 1
                            if (targetPage in recreatablePalettes.indices) {
                                coroutineScope.launch {
                                    if (accessibility.isReducedMotionEnabled) pagerState.scrollToPage(targetPage)
                                    else pagerState.animateScrollToPage(targetPage)
                                }
                                true
                            } else false
                        }
                        Key.DirectionRight -> {
                            val targetPage = if (isRtl) pagerState.currentPage - 1 else pagerState.currentPage + 1
                            if (targetPage in recreatablePalettes.indices) {
                                coroutineScope.launch {
                                    if (accessibility.isReducedMotionEnabled) pagerState.scrollToPage(targetPage)
                                    else pagerState.animateScrollToPage(targetPage)
                                }
                                true
                            } else false
                        }
                        else -> false
                    }
                }
                .padding(top = 12.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: Exit to Normal App + Recreatable Counter Pill + Category Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = adaptive.contentMaxWidthDp)
                    .padding(horizontal = adaptive.horizontalPaddingDp, vertical = 6.dp),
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
                    border = BorderStroke(
                        if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                        ColorUtils.ensureHighContrastBorderColor(
                            MaterialTheme.colorScheme.surfaceContainerHighest,
                            MaterialTheme.colorScheme.outlineVariant,
                            accessibility.isHighContrastActive,
                            defaultAlpha = 0.5f
                        )
                    ),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(horizontal = 8.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("recreatable_palette_counter")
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
                val activePagedMatch = recreatablePalettes.getOrNull(pagerState.currentPage)
                val showSplitInspector = adaptive.isTwoPaneEnabled || adaptive.isTabletopPosture

                @Composable
                fun RecreatablePagerPane(showInspectSheetButton: Boolean) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("recreatable_palette_pager"),
                            contentPadding = PaddingValues(
                                horizontal = if (showInspectSheetButton) 20.dp else 8.dp
                            ),
                            pageSpacing = 16.dp
                        ) { page ->
                            val match = recreatablePalettes[page]
                            RecreatablePaletteCard(
                                match = match,
                                wadaColors = wadaColors,
                                selectedLanguage = selectedLanguage,
                                isSelected = selectedCombination?.id == match.combination.id,
                                isFavorite = match.combination.id in favoritePaletteIds,
                                onSelectPalette = {
                                    if (!showSplitInspector) {
                                        inspectedMatch = match
                                    }
                                },
                                onToggleFavorite = { handleBookmarkToggle(match.combination) },
                                onExportPng = {
                                    onBeforeExternalLaunch()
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

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (showInspectSheetButton) 20.dp else 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    if (pagerState.currentPage > 0) {
                                        coroutineScope.launch {
                                            if (accessibility.isReducedMotionEnabled) {
                                                pagerState.scrollToPage(pagerState.currentPage - 1)
                                            } else {
                                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                            }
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

                            if (showInspectSheetButton) {
                                Button(
                                    onClick = { activePagedMatch?.let { inspectedMatch = it } },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 12.dp)
                                        .heightIn(min = 48.dp)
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
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.palette_x_of_y,
                                            AppLocaleManager.formatInteger((pagerState.currentPage + 1).coerceAtMost(totalCount), selectedLanguage),
                                            AppLocaleManager.formatInteger(totalCount, selectedLanguage)
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    if (pagerState.currentPage < recreatablePalettes.size - 1) {
                                        coroutineScope.launch {
                                            if (accessibility.isReducedMotionEnabled) {
                                                pagerState.scrollToPage(pagerState.currentPage + 1)
                                            } else {
                                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                            }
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

                AdaptiveTwoPaneLayout(
                    allowTabletopSplit = true,
                    startPaneWeight = 0.48f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = adaptive.contentMaxWidthDp)
                        .weight(1f)
                        .padding(
                            horizontal = if (showSplitInspector) adaptive.horizontalPaddingDp else 0.dp
                        ),
                    singlePaneContent = {
                        RecreatablePagerPane(showInspectSheetButton = true)
                    },
                    startPane = {
                        RecreatablePagerPane(showInspectSheetButton = false)
                    },
                    endPane = {
                        val match = activePagedMatch
                        if (match != null) {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                                    ColorUtils.ensureHighContrastBorderColor(
                                        MaterialTheme.colorScheme.surfaceContainerHigh,
                                        MaterialTheme.colorScheme.outlineVariant,
                                        accessibility.isHighContrastActive,
                                        defaultAlpha = 0.45f
                                    )
                                ),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("recreatable_palette_sheet")
                            ) {
                                RecreatableMatchBreakdownContent(
                                    match = match,
                                    wadaColors = wadaColors,
                                    selectedLanguage = selectedLanguage,
                                    isFavorite = match.combination.id in favoritePaletteIds,
                                    onToggleFavorite = { handleBookmarkToggle(match.combination) },
                                    onCloseToNormalApp = onExitToNormalApp,
                                    onApplyToMatch = { onApplyAndOpenMatch(match.combination) },
                                    listMaxHeight = androidx.compose.ui.unit.Dp.Unspecified,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(20.dp)
                                )
                            }
                        }
                    }
                )
            }
        }
    }

    // Compact-mode breakdown bottom sheet (when single-pane phone layout is active)
    if (!adaptive.isTwoPaneEnabled && !adaptive.isTabletopPosture) {
        inspectedMatch?.let { match ->
            ModalBottomSheet(
                onDismissRequest = { inspectedMatch = null },
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.testTag("recreatable_palette_sheet")
            ) {
                RecreatableMatchBreakdownContent(
                    match = match,
                    wadaColors = wadaColors,
                    selectedLanguage = selectedLanguage,
                    isFavorite = match.combination.id in favoritePaletteIds,
                    onToggleFavorite = { handleBookmarkToggle(match.combination) },
                    onCloseToNormalApp = {
                        inspectedMatch = null
                        onExitToNormalApp()
                    },
                    onApplyToMatch = {
                        inspectedMatch = null
                        onApplyAndOpenMatch(match.combination)
                    },
                    listMaxHeight = 360.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp)
                )
            }
        }
    }
}

@Composable
private fun RecreatableMatchBreakdownContent(
    match: RecreatablePaletteMatch,
    wadaColors: List<WadaColor>,
    selectedLanguage: SupportedLanguage,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onCloseToNormalApp: () -> Unit,
    onApplyToMatch: () -> Unit,
    listMaxHeight: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(modifier = modifier) {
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
                    val sheetBadgeText = if (com.example.data.CustomPalette.isCustomCombination(match.combination)) {
                        stringResource(
                            R.string.recreatable_sheet_header_badge,
                            AppLocaleManager.formatInteger(
                                match.combination.id - com.example.data.CustomPalette.CUSTOM_PALETTE_ID_OFFSET,
                                selectedLanguage
                            ),
                            AppLocaleManager.formatInteger(match.matchedPieces.size, selectedLanguage)
                        )
                    } else {
                        stringResource(
                            R.string.recreatable_sheet_header_badge,
                            AppLocaleManager.formatInteger(match.combination.id, selectedLanguage),
                            AppLocaleManager.formatInteger(match.matchedPieces.size, selectedLanguage)
                        )
                    }
                    Text(
                        text = sheetBadgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = localizedSheetComboName.ifBlank {
                        if (com.example.data.CustomPalette.isCustomCombination(match.combination)) {
                            stringResource(
                                R.string.widget_custom_palette_badge,
                                match.combination.id - com.example.data.CustomPalette.CUSTOM_PALETTE_ID_OFFSET
                            )
                        } else {
                            stringResource(
                                R.string.palette_number_title,
                                AppLocaleManager.formatInteger(match.combination.id, selectedLanguage)
                            )
                        }
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = stringResource(R.string.recreatable_sheet_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        if (isFavorite) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                        CircleShape
                    )
                    .testTag("recreatable_sheet_favorite_btn_${match.combination.id}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(
                        if (isFavorite) R.string.cd_bookmarked_palette else R.string.cd_bookmark_palette
                    ),
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val listModifier = if (listMaxHeight == androidx.compose.ui.unit.Dp.Unspecified) {
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("recreatable_sheet_items_list")
        } else {
            Modifier
                .fillMaxWidth()
                .heightIn(max = listMaxHeight)
                .testTag("recreatable_sheet_items_list")
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = listModifier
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

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val stackFooter = maxWidth < 300.dp
            if (stackFooter) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onApplyToMatch,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("recreatable_sheet_apply_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.recreatable_apply_to_match_btn),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = onCloseToNormalApp,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("recreatable_sheet_close_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.action_close),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onCloseToNormalApp,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("recreatable_sheet_close_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.action_close),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onApplyToMatch,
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
                        Text(
                            text = stringResource(R.string.recreatable_apply_to_match_btn),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
    isFavorite: Boolean,
    onSelectPalette: () -> Unit,
    onToggleFavorite: () -> Unit,
    onExportPng: () -> Unit
) {
    val context = LocalContext.current
    val accessibility = LocalAccessibilityCapabilities.current
    val combination = match.combination
    val slotCategoryByHex = remember(match) {
        match.matchedPieces.associate { it.paletteHex to it.category }
    }
    val localizedTitle = remember(combination, wadaColors, selectedLanguage, context) {
        WadaColorLocalizer.localizedCombinationName(combination, wadaColors, selectedLanguage, context)
    }
    val exportLabel = stringResource(R.string.a11y_action_export_png)
    val bookmarkLabel = stringResource(
        if (isFavorite) R.string.a11y_action_unbookmark_palette else R.string.a11y_action_bookmark_palette
    )

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isSelected || accessibility.isHighContrastActive) 2.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                ColorUtils.ensureHighContrastBorderColor(
                    MaterialTheme.colorScheme.surface,
                    MaterialTheme.colorScheme.outlineVariant,
                    accessibility.isHighContrastActive,
                    defaultAlpha = 0.5f
                )
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .clickable(role = Role.Button, onClick = onSelectPalette)
            .semantics {
                selected = isSelected
                customActions = listOf(
                    CustomAccessibilityAction(bookmarkLabel) {
                        onToggleFavorite()
                        true
                    },
                    CustomAccessibilityAction(exportLabel) {
                        onExportPng()
                        true
                    }
                )
            }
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
                            text = if (com.example.data.CustomPalette.isCustomCombination(combination)) {
                                stringResource(
                                    R.string.widget_custom_palette_badge,
                                    combination.id - com.example.data.CustomPalette.CUSTOM_PALETTE_ID_OFFSET
                                )
                            } else {
                                stringResource(
                                    R.string.palette_number_title,
                                    AppLocaleManager.formatInteger(combination.id, selectedLanguage)
                                )
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() }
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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                if (isFavorite) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                                CircleShape
                            )
                            .testTag("recreatable_palette_favorite_btn_${combination.id}")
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
                    val swatchSpokenDesc = remember(hex, traditional, matchedCategory, selectedLanguage, accessibility.isColorCorrectionEnabled, context) {
                        val base = AccessibilityDescriptionBuilder.describeSwatch(
                            context = context,
                            hex = hex,
                            traditional = traditional,
                            language = selectedLanguage,
                            includeFamily = accessibility.isColorCorrectionEnabled
                        )
                        if (matchedCategory != null) {
                            "$base, ${WadaColorLocalizer.localizedCategory(context, matchedCategory)}"
                        } else {
                            base
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = parsedColor,
                        border = BorderStroke(
                            if (accessibility.isHighContrastActive) 1.5.dp else 0.5.dp,
                            Color.Black.copy(alpha = if (accessibility.isHighContrastActive) 0.45f else 0.12f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .semantics(mergeDescendants = true) {
                                contentDescription = swatchSpokenDesc
                            }
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            DaltonizerSwatchPatternOverlay(hexColor = hex)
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
                                        text = AppLocaleManager.formatBidiSeparated(
                                            parts = listOf(traditional.japaneseRomaji, traditional.japaneseKanji),
                                            language = selectedLanguage
                                        ),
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
}

@Composable
private fun MatchedCategoryPieceRow(
    piece: MatchedCategoryPiece,
    wadaColors: List<WadaColor>,
    selectedLanguage: SupportedLanguage
) {
    val context = LocalContext.current
    val accessibility = LocalAccessibilityCapabilities.current
    val item = piece.item
    val garmentColor = ColorUtils.parseSafeColor(item.hexColor)
    val traditional = remember(item.hexColor, wadaColors, selectedLanguage, context) {
        WadaColorRegistry.findClosestTraditionalColor(item.hexColor, wadaColors, selectedLanguage, context)
    }
    val localizedCategory = WadaColorLocalizer.localizedCategory(context, piece.category)
    val accuracyPercent = (100.0 - piece.deltaE * 1.5).roundToInt().coerceIn(55, 99)

    val rowSpokenDesc = remember(item, traditional, localizedCategory, accuracyPercent, selectedLanguage, accessibility.isColorCorrectionEnabled, context) {
        val swatchDesc = AccessibilityDescriptionBuilder.describeSwatch(
            context = context,
            hex = item.hexColor,
            traditional = traditional,
            language = selectedLanguage,
            includeFamily = accessibility.isColorCorrectionEnabled
        )
        "$localizedCategory, $swatchDesc, ${AppLocaleManager.formatPercent(accuracyPercent, selectedLanguage)}"
    }

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
            ColorUtils.ensureHighContrastBorderColor(
                MaterialTheme.colorScheme.surfaceContainerLowest,
                MaterialTheme.colorScheme.outlineVariant,
                accessibility.isHighContrastActive,
                defaultAlpha = 0.45f
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = rowSpokenDesc
            }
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
                    DaltonizerSwatchPatternOverlay(hexColor = item.hexColor)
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
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = localizedCategory.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = AppLocaleManager.ltrIsolate(item.hexColor.uppercase()),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = AppLocaleManager.formatBidiSeparated(
                        parts = listOf(traditional.wadaName, traditional.japaneseKanji),
                        language = selectedLanguage
                    ),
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
