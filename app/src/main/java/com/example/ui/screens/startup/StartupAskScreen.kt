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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AdaptiveTwoPaneLayout
import com.example.ui.components.DaltonizerSwatchPatternOverlay
import com.example.ui.theme.buildWadaText
import com.example.util.AccessibilityDescriptionBuilder
import com.example.util.AppLocaleManager
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.LocalAdaptiveLayoutSpec
import com.example.util.SupportedLanguage
import com.example.util.accessibleSpring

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
    val accessibility = LocalAccessibilityCapabilities.current
    val entranceScale = remember { Animatable(if (accessibility.isReducedMotionEnabled) 1f else 0.95f) }
    LaunchedEffect(accessibility.isReducedMotionEnabled) {
        if (accessibility.isReducedMotionEnabled) {
            entranceScale.snapTo(1f)
        } else {
            entranceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    val colorScheme = MaterialTheme.colorScheme
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            colorScheme.background,
            colorScheme.surfaceContainerLow,
            colorScheme.primaryContainer.copy(alpha = 0.25f)
        )
    )

    val adaptive = LocalAdaptiveLayoutSpec.current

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
                    .widthIn(max = adaptive.contentMaxWidthDp)
                    .align(Alignment.Center)
                    .padding(horizontal = adaptive.horizontalPaddingDp, vertical = 14.dp)
                    .scale(entranceScale.value)
                    .semantics { isTraversalGroup = true },
                horizontalAlignment = Alignment.CenterHorizontally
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
                        border = BorderStroke(
                            if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                            ColorUtils.ensureHighContrastBorderColor(
                                colorScheme.secondaryContainer,
                                colorScheme.outlineVariant,
                                accessibility.isHighContrastActive,
                                0.45f
                            )
                        )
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
                        border = BorderStroke(
                            if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                            ColorUtils.ensureHighContrastBorderColor(
                                colorScheme.surfaceContainerHigh,
                                colorScheme.outlineVariant,
                                accessibility.isHighContrastActive,
                                0.55f
                            )
                        ),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onOpenLanguageSelector)
                            .semantics {
                                contentDescription = languageButtonCd
                                traversalIndex = 0f
                            }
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

                Spacer(modifier = Modifier.height(8.dp))

                // Shared Preview Swatches + Hero Copy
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
                val previewContrastDesc = AccessibilityDescriptionBuilder.describeContrastPair(
                    androidx.compose.ui.platform.LocalContext.current,
                    displayPreviewHexes
                )

                val heroHeaderBlock: @Composable () -> Unit = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                            border = BorderStroke(
                                if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                                ColorUtils.ensureHighContrastBorderColor(
                                    colorScheme.surfaceContainerHigh,
                                    colorScheme.outlineVariant,
                                    accessibility.isHighContrastActive,
                                    0.45f
                                )
                            ),
                            modifier = Modifier
                                .padding(bottom = 12.dp)
                                .semantics {
                                    contentDescription = previewContrastDesc
                                }
                                .testTag("startup_ask_palette_preview")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                displayPreviewHexes.forEachIndexed { index, hex ->
                                    val parsed = ColorUtils.parseSafeColor(hex)
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(parsed)
                                            .border(BorderStroke(1.5.dp, colorScheme.background), CircleShape)
                                            .testTag("startup_ask_preview_dot_$index")
                                    ) {
                                        DaltonizerSwatchPatternOverlay(hexColor = hex)
                                    }
                                }
                            }
                        }

                        Text(
                            text = buildWadaText(stringResource(R.string.startup_title)),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = stringResource(R.string.startup_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }

                val paletteBadge = if (recreatablePaletteCount > 0) {
                    stringResource(
                        R.string.startup_badge_ready,
                        AppLocaleManager.formatInteger(recreatablePaletteCount, selectedLanguage)
                    )
                } else {
                    stringResource(R.string.startup_badge_needs_closet)
                }
                val allCount = if (totalPaletteCount > 0) totalPaletteCount else 348
                val closetBadge = if (closetItemCount == 0) {
                    stringResource(R.string.startup_badge_start_fresh)
                } else {
                    stringResource(
                        R.string.startup_badge_items_count,
                        AppLocaleManager.formatInteger(closetItemCount, selectedLanguage)
                    )
                }

                val choicesBlock: @Composable () -> Unit = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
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
                }

                val bottomHintPill: @Composable () -> Unit = {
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

                AdaptiveTwoPaneLayout(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    startPaneWeight = 0.44f,
                    allowTabletopSplit = true,
                    singlePaneContent = {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val viewportHeight = maxHeight
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Keep the prompt and three choice pills centered in the middle of the screen
                                // while still scrolling cleanly on compact or split-screen viewports.
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = viewportHeight),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Spacer(modifier = Modifier.height(0.dp))
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("startup_ask_center_group")
                                    ) {
                                        heroHeaderBlock()
                                        Spacer(modifier = Modifier.height(18.dp))
                                        choicesBlock()
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Spacer(modifier = Modifier.height(16.dp))
                                        bottomHintPill()
                                    }
                                }
                            }
                        }
                    },
                    startPane = {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            heroHeaderBlock()
                            Spacer(modifier = Modifier.height(18.dp))
                            bottomHintPill()
                        }
                    },
                    endPane = {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            choicesBlock()
                        }
                    }
                )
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
    val accessibility = LocalAccessibilityCapabilities.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = accessibleSpring(
            reducedMotion = accessibility.isReducedMotionEnabled,
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "startup_choice_spring"
    )

    val borderColor = ColorUtils.ensureHighContrastBorderColor(
        surfaceColor = containerColor,
        preferredColor = contentColor,
        highContrastEnabled = accessibility.isHighContrastActive,
        defaultAlpha = 0.16f
    )

    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(if (accessibility.isHighContrastActive) 1.5.dp else 1.dp, borderColor),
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
