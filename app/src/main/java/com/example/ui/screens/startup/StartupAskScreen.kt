package com.example.ui.screens.startup

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.buildWadaText
import com.example.util.AppLocaleManager
import com.example.util.SupportedLanguage

/**
 * Full-screen Material 3 Expressive Startup Ask Window shown on app launch
 * (unless disabled in Settings), offering a playful choice between:
 * 1) Exploring Sanzo Wada palettes recreatable from the user's Closet
 * 2) Browsing all 348 Sanzo Wada palettes
 * 3) Opening the normal Wardrobe / Closet experience with the hidden Easter Egg intact
 */
@Composable
fun StartupAskScreen(
    recreatablePaletteCount: Int,
    totalPaletteCount: Int,
    closetItemCount: Int,
    previewPaletteHexes: List<String>,
    selectedLanguage: SupportedLanguage = SupportedLanguage.EN,
    onOpenLanguageSelector: () -> Unit = {},
    onChoosePalettes: () -> Unit,
    onChooseAllPalettes: () -> Unit,
    onChooseCloset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entranceScale = remember { Animatable(0.95f) }
    LaunchedEffect(Unit) {
        entranceScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    val colorScheme = MaterialTheme.colorScheme
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            colorScheme.background,
            colorScheme.surfaceContainerLow,
            colorScheme.primaryContainer.copy(alpha = 0.25f)
        )
    )

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("startup_ask_screen"),
        color = colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .align(Alignment.Center)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 14.dp)
                    .scale(entranceScale.value),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Bar: Brand Pill + Pill-Shaped Language Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.startup_brand_pill),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    val languageButtonCd = stringResource(
                        R.string.startup_language_button_cd,
                        selectedLanguage.nativeName
                    )
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onOpenLanguageSelector)
                            .semantics { contentDescription = languageButtonCd }
                            .testTag("startup_language_pill_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = selectedLanguage.flagEmoji,
                                fontSize = 14.sp
                            )
                            Text(
                                text = selectedLanguage.nativeName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Center Hero Prompt + Fully Rounded Pill Options
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Playful Palette Swatch Preview Pill (always at least 2 distinct Wada colors)
                    val displayPreviewHexes = remember(previewPaletteHexes) {
                        val unique = previewPaletteHexes
                            .map { it.trim().uppercase() }
                            .filter { it.isNotBlank() }
                            .distinct()
                        when {
                            unique.size >= 2 -> unique.take(4)
                            unique.size == 1 -> {
                                val complement = listOf("#1D2A44", "#E5BFB1", "#4E6D53")
                                    .first { !it.equals(unique.first(), ignoreCase = true) }
                                listOf(unique.first(), complement)
                            }
                            else -> listOf("#1D2A44", "#E5BFB1", "#4E6D53")
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .padding(bottom = 12.dp)
                            .testTag("startup_ask_palette_preview")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            displayPreviewHexes.forEachIndexed { index, hex ->
                                val parsed = com.example.util.ColorUtils.parseSafeColor(hex)
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(parsed)
                                        .border(BorderStroke(1.5.dp, colorScheme.background), CircleShape)
                                        .testTag("startup_ask_preview_dot_$index")
                                )
                            }
                        }
                    }

                    Text(
                        text = buildWadaText(stringResource(R.string.startup_title)),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.startup_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Option 1: Look at Palettes (Closet-recreatable feature)
                    val paletteBadge = if (recreatablePaletteCount > 0) {
                        stringResource(
                            R.string.startup_badge_ready,
                            AppLocaleManager.formatInteger(recreatablePaletteCount, selectedLanguage)
                        )
                    } else {
                        stringResource(R.string.startup_badge_needs_closet)
                    }
                    ExpressiveStartupPillChoice(
                        title = stringResource(R.string.startup_palettes_title),
                        subtitle = stringResource(R.string.startup_palettes_subtitle),
                        badgeText = paletteBadge,
                        icon = Icons.Filled.Palette,
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        iconContainerColor = colorScheme.primary,
                        iconTint = colorScheme.onPrimary,
                        onClick = onChoosePalettes,
                        modifier = Modifier.testTag("startup_ask_palettes_button")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Option 2: Show All Palettes (Full Sanzo Wada Collection)
                    val allCount = if (totalPaletteCount > 0) totalPaletteCount else 348
                    ExpressiveStartupPillChoice(
                        title = stringResource(R.string.startup_all_palettes_title),
                        subtitle = stringResource(R.string.startup_all_palettes_subtitle),
                        badgeText = stringResource(
                            R.string.startup_badge_palettes_count,
                            AppLocaleManager.formatInteger(allCount, selectedLanguage)
                        ),
                        icon = Icons.Filled.Style,
                        containerColor = colorScheme.tertiaryContainer,
                        contentColor = colorScheme.onTertiaryContainer,
                        iconContainerColor = colorScheme.tertiary,
                        iconTint = colorScheme.onTertiary,
                        onClick = onChooseAllPalettes,
                        modifier = Modifier.testTag("startup_ask_all_palettes_button")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Option 3: Add / Open Closet (Normal App View with hidden Easter Egg)
                    val closetBadge = if (closetItemCount == 0) {
                        stringResource(R.string.startup_badge_start_fresh)
                    } else {
                        stringResource(
                            R.string.startup_badge_items_count,
                            AppLocaleManager.formatInteger(closetItemCount, selectedLanguage)
                        )
                    }
                    ExpressiveStartupPillChoice(
                        title = stringResource(R.string.startup_closet_title),
                        subtitle = stringResource(R.string.startup_closet_subtitle),
                        badgeText = closetBadge,
                        icon = Icons.Filled.Checkroom,
                        containerColor = colorScheme.secondaryContainer,
                        contentColor = colorScheme.onSecondaryContainer,
                        iconContainerColor = colorScheme.secondary,
                        iconTint = colorScheme.onSecondary,
                        onClick = onChooseCloset,
                        modifier = Modifier.testTag("startup_ask_closet_button")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Subtle Bottom Pill Hint
                Surface(
                    shape = CircleShape,
                    color = colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
                    border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = stringResource(R.string.startup_bottom_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpressiveStartupPillChoice(
    title: String,
    subtitle: String,
    badgeText: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    iconContainerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "startup_choice_spring"
    )

    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.16f)),
        tonalElevation = 4.dp,
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = CircleShape,
                    color = contentColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(contentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
