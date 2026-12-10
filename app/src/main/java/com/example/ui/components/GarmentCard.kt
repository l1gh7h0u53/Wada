package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.ClothingItem
import com.example.ui.theme.WadaShapes
import com.example.util.AccessibilityDescriptionBuilder
import com.example.util.AppLocaleManager
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.SupportedLanguage
import com.example.util.WadaColorLocalizer
import com.example.util.accessibleSpring
import com.example.util.accessibleTween
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

import androidx.compose.ui.text.style.TextOverflow
import com.example.util.ColorGroupClassifier
import com.example.util.PrimaryColorGroup
import com.example.util.TraditionalWadaColor

/**
 * GarmentCard renders a clothing item with spring-based physics animations.
 *
 * Spring Physics Features:
 * - Tactile press-scale: squishes dynamically on tap/press with M3 bouncy spring damping.
 * - Interactive horizontal swipe feedback with elastic spring resistance.
 *   - Swiping right triggers favorite toggle.
 *   - Swiping left prompts item deletion.
 *   - Rebounds smoothly to center using [Spring.DampingRatioMediumBouncy].
 * - Selected state elevation and highlight border transitions.
 * - Traditional Sanzo Wada color taxonomy pill.
 *
 * @param item The clothing item data entity
 * @param isSelected Whether this garment is currently selected as the styling base anchor
 * @param onClick Callback when the card is clicked
 * @param onToggleFavorite Callback to favorite/unfavorite the item
 * @param onDeleteClick Optional callback to delete the item
 * @param traditionalColor Resolved traditional Sanzo Wada color identity
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GarmentCard(
    item: ClothingItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: (ClothingItem) -> Unit,
    onDeleteClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    traditionalColor: TraditionalWadaColor? = null,
    selectedLanguage: SupportedLanguage = SupportedLanguage.EN,
    modifier: Modifier = Modifier,
    onToggleLaundry: ((ClothingItem) -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val accessibility = LocalAccessibilityCapabilities.current
    val garmentColor = ColorUtils.parseSafeColor(item.hexColor)
    val textColor = ColorUtils.getContrastingTextColor(garmentColor)
    val localizedCategory = remember(item.category, selectedLanguage, context) {
        WadaColorLocalizer.localizedCategory(context, item.category)
    }
    val spokenCardDescription = remember(item, traditionalColor, isSelected, selectedLanguage, context) {
        AccessibilityDescriptionBuilder.describeGarmentCard(
            context = context,
            item = item,
            traditional = traditionalColor,
            isSelected = isSelected,
            language = selectedLanguage
        )
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Spring physics for press-scale (snaps under OS reduced motion)
    val targetScale = when {
        isPressed && !accessibility.isReducedMotionEnabled -> 0.94f
        isSelected && !accessibility.isReducedMotionEnabled -> 1.02f
        else -> 1.0f
    }

    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = accessibleSpring(
            reducedMotion = accessibility.isReducedMotionEnabled,
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "garment_spring_scale"
    )

    val cardBgColor = if (isSelected) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            ColorUtils.ensureHighContrastBorderColor(
                surfaceColor = cardBgColor,
                preferredColor = MaterialTheme.colorScheme.outlineVariant,
                highContrastEnabled = accessibility.isHighContrastActive,
                defaultAlpha = 0.5f
            )
        },
        animationSpec = accessibleTween(accessibility.isReducedMotionEnabled, 200),
        label = "garment_border_color"
    )

    // Swipe physics with elastic drag and spring rebound
    val coroutineScope = rememberCoroutineScope()
    val dragOffsetX = remember { Animatable(0f) }

    val actionSelectLabel = stringResource(R.string.a11y_action_select_garment)
    val actionFavLabel = stringResource(
        if (item.isFavorite) R.string.a11y_action_remove_favorite else R.string.a11y_action_toggle_favorite
    )
    val actionDeleteLabel = stringResource(R.string.a11y_action_delete_garment)
    val actionEditLabel = stringResource(R.string.a11y_action_edit_garment)
    val cardCustomActions = remember(
        item.id,
        item.isFavorite,
        onDeleteClick != null,
        onLongClick != null,
        actionSelectLabel,
        actionFavLabel,
        actionDeleteLabel,
        actionEditLabel
    ) {
        buildList {
            add(CustomAccessibilityAction(actionSelectLabel) { onClick(); true })
            add(CustomAccessibilityAction(actionFavLabel) { onToggleFavorite(item); true })
            if (onDeleteClick != null) {
                add(CustomAccessibilityAction(actionDeleteLabel) { onDeleteClick(); true })
            }
            if (onLongClick != null) {
                add(CustomAccessibilityAction(actionEditLabel) { onLongClick(); true })
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        // Background swipe affordance indicator
        val currentOffset = dragOffsetX.value
        if (currentOffset != 0f) {
            val isSwipingRight = currentOffset > 0f
            val swipeProgress = (kotlin.math.abs(currentOffset) / 160f).coerceIn(0f, 1f)

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(WadaShapes.OutfitPieceShape)
                    .background(
                        if (isSwipingRight) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f * swipeProgress)
                        } else {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f * swipeProgress)
                        }
                    )
                    .padding(horizontal = 16.dp),
                contentAlignment = if (isSwipingRight) androidx.compose.ui.AbsoluteAlignment.CenterLeft else androidx.compose.ui.AbsoluteAlignment.CenterRight
            ) {
                if (isSwipingRight) {
                    Icon(
                        imageVector = if (item.isFavorite) Icons.Outlined.FavoriteBorder else Icons.Filled.Favorite,
                        contentDescription = stringResource(R.string.cd_swipe_favorite),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .size(24.dp)
                            .scale(0.8f + 0.4f * swipeProgress)
                    )
                } else if (onDeleteClick != null) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.cd_swipe_delete),
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .size(24.dp)
                            .scale(0.8f + 0.4f * swipeProgress)
                    )
                }
            }
        }

        // Foreground Card with spring gesture and press state
        Card(
            modifier = Modifier
                .absoluteOffset { IntOffset(dragOffsetX.value.roundToInt(), 0) }
                .scale(scale)
                .fillMaxWidth()
                .pointerInput(item.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            coroutineScope.launch {
                                val offset = dragOffsetX.value
                                if (offset > 140f) {
                                    onToggleFavorite(item)
                                } else if (offset < -140f && onDeleteClick != null) {
                                    onDeleteClick()
                                }
                                dragOffsetX.animateTo(
                                    0f,
                                    animationSpec = accessibleSpring(
                                        reducedMotion = accessibility.isReducedMotionEnabled,
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        },
                        onDragCancel = {
                            coroutineScope.launch {
                                dragOffsetX.animateTo(
                                    0f,
                                    animationSpec = accessibleSpring(
                                        reducedMotion = accessibility.isReducedMotionEnabled,
                                        dampingRatio = Spring.DampingRatioMediumBouncy
                                    )
                                )
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            coroutineScope.launch {
                                // Add elastic drag resistance
                                val newOffset = dragOffsetX.value + dragAmount * 0.65f
                                dragOffsetX.snapTo(newOffset.coerceIn(-200f, 200f))
                            }
                        }
                    )
                }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = onClick,
                    onLongClick = if (onLongClick != null) {
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongClick()
                        }
                    } else null,
                    onLongClickLabel = if (onLongClick != null) stringResource(R.string.cd_edit_color_rotation) else null
                )
                .semantics {
                    contentDescription = spokenCardDescription
                    selected = isSelected
                    customActions = cardCustomActions
                }
                .testTag("garment_card_${item.id}"),
            shape = WadaShapes.OutfitPieceShape,
            colors = CardDefaults.cardColors(containerColor = cardBgColor),
            border = BorderStroke(if (isSelected) 2.5.dp else if (accessibility.isHighContrastActive) 1.5.dp else 1.dp, borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 6.dp else 1.5.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                // Garment Image / Color Swatch Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(WadaShapes.SwatchSquircle)
                        .background(garmentColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    val imageAlpha = if (item.inLaundry) 0.55f else 1f
                    // Physical photo or stylized vector silhouette
                    val imageFile = File(item.filePath)
                    if (imageFile.exists() && imageFile.length() > 0) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(imageFile)
                                .crossfade(true)
                                .build(),
                            contentDescription = stringResource(R.string.cd_garment_category, localizedCategory),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = imageAlpha }
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(garmentColor)
                                    .border(BorderStroke(1.5.dp, Color.White.copy(alpha = 0.5f)), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                DaltonizerSwatchPatternOverlay(hexColor = item.hexColor)
                                Icon(
                                    imageVector = Icons.Outlined.Checkroom,
                                    contentDescription = null,
                                    tint = textColor,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }

                    // Favorite button in top-right corner (48dp touch target, 36dp visual circle)
                    IconButton(
                        onClick = { onToggleFavorite(item) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .minimumInteractiveComponentSize()
                            .testTag("favorite_button_${item.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (item.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = stringResource(
                                    if (item.isFavorite) R.string.cd_favorited else R.string.cd_favorite
                                ),
                                tint = if (item.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Delete button in top-left corner if deletion provided (48dp touch target, 36dp visual circle)
                    if (onDeleteClick != null) {
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .minimumInteractiveComponentSize()
                                .testTag("delete_button_${item.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = stringResource(R.string.cd_delete_garment),
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Weather Fit Badge (Warm / Light) in bottom-start corner if tagged
                    if (item.thermalType.equals("WARM", ignoreCase = true) ||
                        item.thermalType.equals("LIGHT", ignoreCase = true)
                    ) {
                        val isWarm = item.thermalType.equals("WARM", ignoreCase = true)
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            border = BorderStroke(
                                0.5.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                                .testTag("garment_thermal_badge_${item.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = if (isWarm) Icons.Filled.Whatshot else Icons.Outlined.WbSunny,
                                    contentDescription = null,
                                    tint = if (isWarm) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = stringResource(if (isWarm) R.string.thermal_warm else R.string.thermal_light),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Laundry Status Toggle / Badge in bottom-end corner
                    if (onToggleLaundry != null || item.inLaundry) {
                        val laundryActionDesc = stringResource(
                            if (item.inLaundry) R.string.laundry_in_laundry else R.string.laundry_toggle_tooltip
                        )
                        Box(
                            contentAlignment = Alignment.BottomEnd,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .then(
                                    if (onToggleLaundry != null) {
                                        Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable(
                                                role = Role.Button,
                                                onClickLabel = laundryActionDesc
                                            ) { onToggleLaundry(item) }
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(6.dp)
                                .testTag("garment_laundry_btn_${item.id}")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (item.inLaundry) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                                },
                                border = BorderStroke(
                                    0.5.dp,
                                    if (item.inLaundry) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    }
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalLaundryService,
                                        contentDescription = laundryActionDesc,
                                        tint = if (item.inLaundry) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(12.dp)
                                    )
                                    if (item.inLaundry) {
                                        Text(
                                            text = stringResource(R.string.laundry_in_laundry),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Info Row: Category pill and Hex Swatch pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Category Chip
                    Surface(
                        shape = WadaShapes.FilterPill,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Text(
                            text = localizedCategory.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    // Color Swatch Indicator
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(garmentColor)
                                .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), CircleShape)
                        ) {
                            DaltonizerSwatchPatternOverlay(hexColor = item.hexColor)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = AppLocaleManager.ltrIsolate(item.hexColor.uppercase()),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Traditional Wada Color Name + Auto-Tagged Primary Color Group Row
                val resolvedGroupName = item.colorGroup.ifBlank {
                    ColorGroupClassifier.classifyHex(item.hexColor).label
                }
                val localizedGroupName = remember(resolvedGroupName, selectedLanguage, context) {
                    WadaColorLocalizer.translateFamily(resolvedGroupName, selectedLanguage, context)
                }
                val resolvedGroupSwatch = PrimaryColorGroup.fromLabel(resolvedGroupName)?.swatchHex ?: item.hexColor

                Spacer(modifier = Modifier.height(7.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    traditionalColor?.let { trad ->
                        Surface(
                            shape = WadaShapes.FilterPill,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.75f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(ColorUtils.parseSafeColor(trad.hex))
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = AppLocaleManager.formatBidiSeparated(
                                        parts = listOf(trad.wadaName, trad.japaneseKanji),
                                        language = selectedLanguage
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Primary Color Group Auto-Tag Pill
                    Surface(
                        shape = WadaShapes.FilterPill,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("garment_color_group_tag_${item.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(ColorUtils.parseSafeColor(resolvedGroupSwatch))
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = localizedGroupName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Wear count + Season pills when present
                val parsedSeasons = remember(item.seasonsCsv) {
                    com.example.data.WardrobeSeason.parseCsv(item.seasonsCsv)
                }
                if (item.wearCount > 0 || parsedSeasons.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.wearCount > 0) {
                            Surface(
                                shape = WadaShapes.FilterPill,
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.testTag("garment_wear_badge_${item.id}")
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.garment_wear_count_badge,
                                        AppLocaleManager.formatInteger(item.wearCount, selectedLanguage)
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    maxLines = 1
                                )
                            }
                        }
                        if (parsedSeasons.isNotEmpty()) {
                            val springLabel = stringResource(R.string.season_spring)
                            val summerLabel = stringResource(R.string.season_summer)
                            val autumnLabel = stringResource(R.string.season_autumn)
                            val winterLabel = stringResource(R.string.season_winter)
                            val seasonsText = parsedSeasons.mapNotNull { s ->
                                when (s) {
                                    com.example.data.WardrobeSeason.SPRING -> springLabel
                                    com.example.data.WardrobeSeason.SUMMER -> summerLabel
                                    com.example.data.WardrobeSeason.AUTUMN -> autumnLabel
                                    com.example.data.WardrobeSeason.WINTER -> winterLabel
                                    com.example.data.WardrobeSeason.ALL -> null
                                }
                            }.joinToString("/")
                            Surface(
                                shape = WadaShapes.FilterPill,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                                modifier = Modifier.testTag("garment_season_badge_${item.id}")
                            ) {
                                Text(
                                    text = seasonsText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
