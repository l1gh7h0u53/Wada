package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.util.LocalAdaptiveLayoutSpec

/**
 * Adaptive horizontal strip for filter chips, tags, and compact pill actions.
 *
 * - On mobile phones (`!adaptive.isTabletOrFoldableMode`), keeps controls on a single
 *   compact horizontally scrollable row so stacked filter strips never overtake the screen.
 * - On tablets and unfolded foldables (`adaptive.isTabletOrFoldableMode`), wraps items
 *   naturally with [FlowRow] so vertical tablet menus and multi-pane sidebars never clip.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdaptiveChipStrip(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = 2.dp,
    content: @Composable () -> Unit
) {
    val adaptive = LocalAdaptiveLayoutSpec.current
    if (adaptive.isTabletOrFoldableMode) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = modifier.fillMaxWidth()
        ) {
            content()
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            content()
        }
    }
}
