package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.WadaShapes
import com.example.util.AccessibilityDescriptionBuilder
import com.example.util.AppLocaleManager
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.SupportedLanguage
import com.example.util.accessibleTween

/**
 * HarmonyScoreGauge visually illustrates how well the selected ensemble coordinates
 * according to Sanzo Wada's perceptual CIELAB color theory.
 *
 * @param assessment The harmony evaluation computed by [ColorUtils.assessOutfitHarmony]
 */
@Composable
fun HarmonyScoreGauge(
    assessment: ColorUtils.HarmonyAssessment,
    selectedLanguage: SupportedLanguage = SupportedLanguage.EN,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accessibility = LocalAccessibilityCapabilities.current
    val animatedProgress by animateFloatAsState(
        targetValue = assessment.scorePercent / 100f,
        animationSpec = accessibleTween(accessibility.isReducedMotionEnabled, 800),
        label = "harmony_progress"
    )
    val gaugeSurface = MaterialTheme.colorScheme.surfaceContainerHigh
    val spokenGaugeSummary = AccessibilityDescriptionBuilder.describeHarmonyScore(
        context = context,
        assessment = assessment,
        language = selectedLanguage
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = spokenGaugeSummary
            }
            .testTag("harmony_score_gauge"),
        shape = WadaShapes.AsymmetricHeroCard,
        colors = CardDefaults.cardColors(
            containerColor = gaugeSurface
        ),
        border = BorderStroke(
            if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
            ColorUtils.ensureHighContrastBorderColor(
                surfaceColor = gaugeSurface,
                preferredColor = MaterialTheme.colorScheme.outlineVariant,
                highContrastEnabled = accessibility.isHighContrastActive,
                defaultAlpha = 0.5f
            )
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left Column: Grade, Title & Context Description
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = assessment.badgeColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = assessment.grade.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = assessment.badgeColor
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.harmony_gauge_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = assessment.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Right Box: Circular Progress Indicator with Percentage
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(68.dp)
                    .semantics {
                        progressBarRangeInfo = ProgressBarRangeInfo(
                            current = (assessment.scorePercent / 100f).coerceIn(0f, 1f),
                            range = 0f..1f
                        )
                    }
            ) {
                DirectionalCircularGauge(
                    progress = animatedProgress,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("harmony_score_gauge_arc"),
                    color = assessment.badgeColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeWidth = 6.dp
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = AppLocaleManager.formatPercent(assessment.scorePercent, selectedLanguage),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.harmony_gauge_match),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
