package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.util.AdaptiveLayoutSpec
import com.example.util.FoldPosture
import com.example.util.LocalAdaptiveLayoutSpec

/**
 * Reusable hinge-aware canonical two-pane container that switches fluidly between:
 * 1. Compact single-pane layout (`singlePaneContent`) on phones and narrow split-screen windows.
 * 2. Horizontal Book / Tablet two-pane layout (`startPane` beside `endPane`), respecting RTL/LTR
 *    and aligning the pane boundary cleanly with any physical vertical folding hinge.
 * 3. Vertical Tabletop posture layout when a half-opened horizontal hinge splits the window
 *    (`allowTabletopSplit = true`), placing visual content above the fold and controls below.
 */
@Composable
fun AdaptiveTwoPaneLayout(
    singlePaneContent: @Composable () -> Unit,
    startPane: @Composable BoxScope.(adaptive: AdaptiveLayoutSpec) -> Unit,
    endPane: @Composable BoxScope.(adaptive: AdaptiveLayoutSpec) -> Unit,
    modifier: Modifier = Modifier,
    startPaneWeight: Float = 0.46f,
    allowTabletopSplit: Boolean = false,
    showFlatDivider: Boolean = true
) {
    val adaptive = LocalAdaptiveLayoutSpec.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val tabletopHeights = if (allowTabletopSplit && adaptive.isTabletopPosture) {
            adaptive.resolveTabletopSplitHeights(
                availableHeightDp = maxHeight,
                defaultGapDp = adaptive.paneGapDp
            )
        } else {
            null
        }

        when {
            tabletopHeights != null -> {
                val (topHeight, hingeGap, bottomHeight) = tabletopHeights
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(topHeight)
                    ) {
                        startPane(adaptive)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(hingeGap),
                        contentAlignment = Alignment.Center
                    ) {
                        if (adaptive.hingeGeometry?.isOccluding != true) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(bottomHeight)
                    ) {
                        endPane(adaptive)
                    }
                }
            }

            adaptive.isTwoPaneEnabled && (
                (adaptive.foldPosture == FoldPosture.BOOK && maxWidth >= 500.dp) ||
                    maxWidth >= 600.dp
                ) -> {
                val (startWidth, gapWidth, endWidth) = adaptive.resolveHorizontalSplitWidths(
                    availableWidthDp = maxWidth,
                    isRtl = isRtl,
                    defaultStartWeight = startPaneWeight,
                    defaultGapDp = adaptive.paneGapDp
                )
                val hasPhysicalVerticalHinge = adaptive.foldPosture == FoldPosture.BOOK
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .width(startWidth)
                            .fillMaxHeight()
                    ) {
                        startPane(adaptive)
                    }
                    Box(
                        modifier = Modifier
                            .width(gapWidth)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (showFlatDivider && !hasPhysicalVerticalHinge) {
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(0.88f),
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                        } else {
                            Spacer(modifier = Modifier.width(gapWidth))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(endWidth)
                            .fillMaxHeight()
                    ) {
                        endPane(adaptive)
                    }
                }
            }

            else -> {
                singlePaneContent()
            }
        }
    }
}
