package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker

/**
 * Width classification aligned with Material 3 Adaptive / Android WindowSizeClass breakpoints
 * while gating multi-pane & rail activation on live window smallest width.
 */
enum class AdaptiveWidthTier {
    COMPACT,
    MEDIUM,
    EXPANDED
}

/**
 * Top-level navigation chrome automatically selected from live window smallest width & width.
 */
enum class AdaptiveNavigationType {
    BOTTOM_BAR,
    NAVIGATION_RAIL
}

/**
 * Physical foldable hinge posture intersecting the live application window.
 */
enum class FoldPosture {
    NONE,
    BOOK,
    TABLETOP
}

/**
 * Physical hinge bounds normalized into Compose Dp within the app window coordinate space.
 * Coordinates are physical left/top/right/bottom so Book mode can align LTR and RTL panes
 * accurately against physical screen dividers without overlapping an occluded fold.
 */
@Immutable
data class HingeGeometry(
    val posture: FoldPosture,
    val isHalfOpened: Boolean,
    val isSeparating: Boolean,
    val isOccluding: Boolean,
    val boundsLeftDp: Dp,
    val boundsTopDp: Dp,
    val boundsRightDp: Dp,
    val boundsBottomDp: Dp
) {
    val hingeWidthDp: Dp get() = (boundsRightDp - boundsLeftDp).coerceAtLeast(0.dp)
    val hingeHeightDp: Dp get() = (boundsBottomDp - boundsTopDp).coerceAtLeast(0.dp)
}

/**
 * Immutable snapshot driving hidden automatic Tablet & Foldable scaling and two-pane layouts.
 * Zero user-facing toggles exist; every value updates continuously when a user folds, unfolds,
 * rotates, or drags a multi-window split-screen divider.
 */
@Immutable
data class AdaptiveLayoutSpec(
    val windowWidthDp: Dp = 390.dp,
    val windowHeightDp: Dp = 844.dp,
    val windowSmallestWidthDp: Dp = 390.dp,
    val tier: AdaptiveWidthTier = AdaptiveWidthTier.COMPACT,
    val isTabletOrFoldableMode: Boolean = false,
    val isTwoPaneEnabled: Boolean = false,
    val isTabletopPosture: Boolean = false,
    val navigationType: AdaptiveNavigationType = AdaptiveNavigationType.BOTTOM_BAR,
    val typographyScale: Float = 1f,
    val horizontalPaddingDp: Dp = 16.dp,
    val paneGapDp: Dp = 16.dp,
    val contentMaxWidthDp: Dp = 640.dp,
    val closetGridColumns: Int = 2,
    val languageGridColumns: Int = 1,
    val foldPosture: FoldPosture = FoldPosture.NONE,
    val hingeGeometry: HingeGeometry? = null
) {
    /**
     * Bottom clearance required only when the floating bottom bar overlays screen content.
     * In NavigationRail mode the extra bottom clearance collapses cleanly.
     */
    val bottomChromeClearanceDp: Dp
        get() = if (navigationType == AdaptiveNavigationType.NAVIGATION_RAIL) 24.dp else 104.dp

    /**
     * Computes exact start/end pane widths (Dp) when splitting horizontally, snapping cleanly
     * around any physical vertical hinge inside [availableWidthDp] while respecting RTL vs LTR.
     */
    fun resolveHorizontalSplitWidths(
        availableWidthDp: Dp,
        isRtl: Boolean,
        defaultStartWeight: Float = 0.45f,
        defaultGapDp: Dp = paneGapDp
    ): Triple<Dp, Dp, Dp> {
        val hinge = hingeGeometry?.takeIf {
            it.posture == FoldPosture.BOOK &&
                it.boundsLeftDp > 120.dp &&
                it.boundsRightDp < (availableWidthDp - 120.dp)
        }
        if (hinge != null) {
            val safeGap = maxOf(hinge.hingeWidthDp + 24.dp, defaultGapDp)
            val physicalLeftWidth = (hinge.boundsLeftDp - 12.dp).coerceAtLeast(180.dp)
            val physicalRightWidth = (availableWidthDp - hinge.boundsRightDp - 12.dp).coerceAtLeast(180.dp)
            return if (isRtl) {
                Triple(physicalRightWidth, safeGap, physicalLeftWidth)
            } else {
                Triple(physicalLeftWidth, safeGap, physicalRightWidth)
            }
        }

        val usable = (availableWidthDp - defaultGapDp).coerceAtLeast(320.dp)
        val startWidth = usable * defaultStartWeight.coerceIn(0.32f, 0.65f)
        val endWidth = (usable - startWidth).coerceAtLeast(220.dp)
        return Triple(startWidth, defaultGapDp, endWidth)
    }

    /**
     * Computes exact top/bottom pane heights (Dp) when splitting vertically in Tabletop posture.
     */
    fun resolveTabletopSplitHeights(
        availableHeightDp: Dp,
        defaultGapDp: Dp = 16.dp
    ): Triple<Dp, Dp, Dp>? {
        val hinge = hingeGeometry?.takeIf {
            it.posture == FoldPosture.TABLETOP &&
                it.isHalfOpened &&
                it.boundsTopDp > 120.dp &&
                it.boundsBottomDp < (availableHeightDp - 120.dp)
        } ?: return null

        val safeGap = maxOf(hinge.hingeHeightDp + 24.dp, defaultGapDp)
        val topHeight = (hinge.boundsTopDp - 12.dp).coerceAtLeast(140.dp)
        val bottomHeight = (availableHeightDp - hinge.boundsBottomDp - 12.dp).coerceAtLeast(140.dp)
        return Triple(topHeight, safeGap, bottomHeight)
    }
}

val LocalAdaptiveLayoutSpec = staticCompositionLocalOf { AdaptiveLayoutSpec() }

/**
 * Pure adaptive calculation engine driven by live window bounds and optional hinge geometry.
 *
 * Activation Rules:
 * - Uses live window smallest width (`min(windowWidthDp, windowHeightDp)`) rather than static
 *   hardware display size so narrow split-screen multi-window panes automatically revert to phone UI.
 * - Requires both `windowSmallestWidthDp >= 600.dp` and `windowWidthDp >= 600.dp` for full
 *   Tablet & Foldable Mode (`NavigationRail`, scaled typography, expanded multi-column grids).
 * - Additionally supports dual-screen / book postures when a separating vertical hinge intersects
 *   the window (`width >= 540.dp`) and half-opened horizontal tabletop postures even on flip foldables.
 */
object AdaptiveLayoutCalculator {
    const val TABLET_SMALLEST_WIDTH_DP = 600f
    const val EXPANDED_SMALLEST_WIDTH_DP = 720f
    const val EXPANDED_WIDTH_DP = 840f

    fun compute(
        windowWidthDp: Dp,
        windowHeightDp: Dp,
        hingeGeometry: HingeGeometry? = null
    ): AdaptiveLayoutSpec {
        val safeWidth = windowWidthDp.value.coerceAtLeast(1f).dp
        val safeHeight = windowHeightDp.value.coerceAtLeast(1f).dp
        val smallestWidth = minOf(safeWidth, safeHeight)

        // Check whether a reported physical hinge actually lies inside the current app window
        val activeHinge = hingeGeometry?.takeIf { hinge ->
            when (hinge.posture) {
                FoldPosture.BOOK ->
                    hinge.boundsLeftDp >= 80.dp && hinge.boundsRightDp <= (safeWidth - 80.dp)
                FoldPosture.TABLETOP ->
                    hinge.boundsTopDp >= 80.dp && hinge.boundsBottomDp <= (safeHeight - 80.dp)
                FoldPosture.NONE -> false
            }
        }

        val meetsSmallestWidthTablet =
            smallestWidth.value >= TABLET_SMALLEST_WIDTH_DP &&
                safeWidth.value >= TABLET_SMALLEST_WIDTH_DP

        val isBookDualPane = activeHinge?.posture == FoldPosture.BOOK &&
            (activeHinge.isSeparating || activeHinge.isHalfOpened) &&
            safeWidth.value >= 540f

        val isTabletopPosture = activeHinge?.posture == FoldPosture.TABLETOP &&
            activeHinge.isHalfOpened

        val isTabletOrFoldableMode = meetsSmallestWidthTablet || isBookDualPane
        // Keep vertical (portrait) tablets on a full-width single column beside the Navigation Rail;
        // only split horizontally in landscape or when a physical vertical BOOK hinge separates panes.
        val isLandscapeWindow = safeWidth >= safeHeight
        val isTwoPaneEnabled = isBookDualPane || (isTabletOrFoldableMode && isLandscapeWindow)

        val tier = when {
            !isTabletOrFoldableMode -> AdaptiveWidthTier.COMPACT
            safeWidth.value >= EXPANDED_WIDTH_DP ||
                (smallestWidth.value >= EXPANDED_SMALLEST_WIDTH_DP && safeWidth.value >= EXPANDED_SMALLEST_WIDTH_DP) ->
                AdaptiveWidthTier.EXPANDED
            else -> AdaptiveWidthTier.MEDIUM
        }

        val navigationType = if (isTabletOrFoldableMode) {
            AdaptiveNavigationType.NAVIGATION_RAIL
        } else {
            AdaptiveNavigationType.BOTTOM_BAR
        }

        // Smooth typographic scale driven by live window smallest width
        val typographyScale = when {
            !isTabletOrFoldableMode -> 1.0f
            smallestWidth.value >= EXPANDED_SMALLEST_WIDTH_DP || safeWidth.value >= 1000f -> 1.15f
            else -> {
                val fraction = ((smallestWidth.value - TABLET_SMALLEST_WIDTH_DP) /
                    (EXPANDED_SMALLEST_WIDTH_DP - TABLET_SMALLEST_WIDTH_DP)).coerceIn(0f, 1f)
                1.06f + (0.09f * fraction)
            }
        }

        val horizontalPaddingDp = when (tier) {
            AdaptiveWidthTier.COMPACT -> 16.dp
            AdaptiveWidthTier.MEDIUM -> 22.dp
            AdaptiveWidthTier.EXPANDED -> 28.dp
        }

        val paneGapDp = when (tier) {
            AdaptiveWidthTier.COMPACT -> 16.dp
            AdaptiveWidthTier.MEDIUM -> 20.dp
            AdaptiveWidthTier.EXPANDED -> 24.dp
        }

        val contentMaxWidthDp = when (tier) {
            AdaptiveWidthTier.COMPACT -> 580.dp
            AdaptiveWidthTier.MEDIUM -> 880.dp
            AdaptiveWidthTier.EXPANDED -> 1240.dp
        }

        val closetGridColumns = when {
            !isTabletOrFoldableMode -> 2
            safeWidth.value >= 1080f -> 3
            !isTwoPaneEnabled && safeWidth.value >= 700f -> 3
            else -> 2
        }

        val languageGridColumns = when {
            !isTabletOrFoldableMode -> 1
            safeWidth.value >= 980f -> 3
            else -> 2
        }

        val foldPosture = when {
            isTabletopPosture -> FoldPosture.TABLETOP
            activeHinge?.posture == FoldPosture.BOOK -> FoldPosture.BOOK
            else -> FoldPosture.NONE
        }

        return AdaptiveLayoutSpec(
            windowWidthDp = safeWidth,
            windowHeightDp = safeHeight,
            windowSmallestWidthDp = smallestWidth,
            tier = tier,
            isTabletOrFoldableMode = isTabletOrFoldableMode,
            isTwoPaneEnabled = isTwoPaneEnabled,
            isTabletopPosture = isTabletopPosture,
            navigationType = navigationType,
            typographyScale = typographyScale,
            horizontalPaddingDp = horizontalPaddingDp,
            paneGapDp = paneGapDp,
            contentMaxWidthDp = contentMaxWidthDp,
            closetGridColumns = closetGridColumns,
            languageGridColumns = languageGridColumns,
            foldPosture = foldPosture,
            hingeGeometry = activeHinge
        )
    }

    fun fromFoldingFeature(
        feature: FoldingFeature,
        densityScale: Float
    ): HingeGeometry {
        val safeDensity = densityScale.coerceAtLeast(0.5f)
        val posture = when (feature.orientation) {
            FoldingFeature.Orientation.VERTICAL -> FoldPosture.BOOK
            FoldingFeature.Orientation.HORIZONTAL -> FoldPosture.TABLETOP
            else -> FoldPosture.NONE
        }
        val bounds = feature.bounds
        return HingeGeometry(
            posture = posture,
            isHalfOpened = feature.state == FoldingFeature.State.HALF_OPENED,
            isSeparating = feature.isSeparating,
            isOccluding = feature.occlusionType != FoldingFeature.OcclusionType.NONE,
            boundsLeftDp = (bounds.left / safeDensity).dp,
            boundsTopDp = (bounds.top / safeDensity).dp,
            boundsRightDp = (bounds.right / safeDensity).dp,
            boundsBottomDp = (bounds.bottom / safeDensity).dp
        )
    }
}

private tailrec fun Context.findComponentActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

/**
 * Observes live window constraints (`BoxWithConstraints`) and Jetpack WindowManager
 * [FoldingFeature] layout info to provide [LocalAdaptiveLayoutSpec] seamlessly across
 * phone, tablet, foldable, and multi-window split-screen modes.
 */
@Composable
fun ProvideAdaptiveLayout(
    overrideHingeGeometry: HingeGeometry? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val activity = remember(context) { context.findComponentActivity() }

    var platformHinge by remember(activity) { mutableStateOf<HingeGeometry?>(null) }

    LaunchedEffect(activity, density.density) {
        if (activity == null || overrideHingeGeometry != null) return@LaunchedEffect
        try {
            WindowInfoTracker.getOrCreate(activity)
                .windowLayoutInfo(activity)
                .collect { layoutInfo ->
                    val foldingFeature = layoutInfo.displayFeatures
                        .filterIsInstance<FoldingFeature>()
                        .firstOrNull()
                    platformHinge = foldingFeature?.let {
                        AdaptiveLayoutCalculator.fromFoldingFeature(it, density.density)
                    }
                }
        } catch (_: Throwable) {
            // Safe fallback in headless tests or environments without WindowManager extensions
            platformHinge = null
        }
    }

    val effectiveHinge = overrideHingeGeometry ?: platformHinge

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val spec = remember(maxWidth, maxHeight, effectiveHinge) {
            AdaptiveLayoutCalculator.compute(
                windowWidthDp = maxWidth,
                windowHeightDp = maxHeight,
                hingeGeometry = effectiveHinge
            )
        }

        CompositionLocalProvider(
            LocalAdaptiveLayoutSpec provides spec,
            content = content
        )
    }
}
