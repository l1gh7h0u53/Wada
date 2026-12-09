package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.accessibleSpring
import com.example.util.accessibleTween

/**
 * Material 3 Expressive Side Navigation Rail shown automatically in Tablet & Foldable Mode.
 *
 * Uses the exact same destinations, icons, testTags, spring physics, high-contrast border
 * handling, and minimum 48dp touch targets as [ExpressiveBottomBar], anchored cleanly on the
 * start edge (automatically mirroring in RTL) with safeDrawing vertical/start insets.
 */
@Composable
fun ExpressiveNavigationRail(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val accessibility = LocalAccessibilityCapabilities.current
    val items = listOf(
        ExpressiveNavItem(
            title = stringResource(R.string.nav_match),
            selectedIcon = Icons.Filled.AutoAwesome,
            unselectedIcon = Icons.Filled.AutoAwesome,
            testTag = "nav_match"
        ),
        ExpressiveNavItem(
            title = stringResource(R.string.nav_closet),
            selectedIcon = Icons.Filled.Checkroom,
            unselectedIcon = Icons.Outlined.Checkroom,
            testTag = "nav_closet"
        ),
        ExpressiveNavItem(
            title = stringResource(R.string.nav_digitize),
            selectedIcon = Icons.Filled.PhotoCamera,
            unselectedIcon = Icons.Outlined.PhotoCamera,
            testTag = "digitize_fab"
        ),
        ExpressiveNavItem(
            title = stringResource(R.string.nav_settings),
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            testTag = "nav_settings"
        )
    )

    val railContainer = MaterialTheme.colorScheme.surfaceContainer
    val railBorderColor = ColorUtils.ensureHighContrastBorderColor(
        surfaceColor = railContainer,
        preferredColor = MaterialTheme.colorScheme.outlineVariant,
        highContrastEnabled = accessibility.isHighContrastActive,
        defaultAlpha = 0.45f
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
            .padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
            .testTag("expressive_navigation_rail"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxHeight()
                .width(84.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = RoundedCornerShape(32.dp),
                    ambientColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.12f),
                    spotColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.16f)
                ),
            shape = RoundedCornerShape(32.dp),
            color = railContainer,
            border = BorderStroke(if (accessibility.isHighContrastActive) 1.5.dp else 1.dp, railBorderColor),
            tonalElevation = 3.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 6.dp, vertical = 18.dp)
                    .semantics { isTraversalGroup = true },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = selectedTab == index

                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.04f else 1.0f,
                        animationSpec = accessibleSpring(
                            reducedMotion = accessibility.isReducedMotionEnabled,
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "rail_scale_${item.testTag}"
                    )

                    val indicatorWidth by animateDpAsState(
                        targetValue = if (isSelected) 58.dp else 40.dp,
                        animationSpec = accessibleSpring(
                            reducedMotion = accessibility.isReducedMotionEnabled,
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "rail_indicator_${item.testTag}"
                    )

                    val indicatorBackground by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        },
                        animationSpec = accessibleSpring(
                            reducedMotion = accessibility.isReducedMotionEnabled,
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "rail_bg_${item.testTag}"
                    )

                    val iconColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = accessibleTween(accessibility.isReducedMotionEnabled, 180),
                        label = "rail_icon_${item.testTag}"
                    )

                    val labelColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = accessibleTween(accessibility.isReducedMotionEnabled, 180),
                        label = "rail_label_${item.testTag}"
                    )

                    Column(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 64.dp, minHeight = 58.dp)
                            .minimumInteractiveComponentSize()
                            .scale(scale)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, radius = 36.dp),
                                role = Role.Tab,
                                onClick = { onTabSelected(index) }
                            )
                            .semantics {
                                selected = isSelected
                                traversalIndex = index.toFloat()
                            }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                            .testTag(item.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(indicatorWidth)
                                .height(32.dp)
                                .clip(CircleShape)
                                .background(indicatorBackground),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.title,
                                tint = iconColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
