package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt

/**
 * Pure geometry output for a single horizontal swatch segment inside a palette preview bar.
 */
data class PaletteBarSegment(
    val colorIndex: Int,
    val left: Float,
    val width: Float
)

/**
 * Computes segment bounds across [totalWidth] for [colorCount] palette swatches.
 * In LTR mode, swatch 0 renders on the left edge progressing right.
 * In RTL mode, swatch 0 renders on the right edge progressing left so visual order matches RTL reading flow.
 */
fun computePaletteBarSegments(
    colorCount: Int,
    totalWidth: Float,
    isRtl: Boolean,
    overlapPx: Float = 0.75f
): List<PaletteBarSegment> {
    if (colorCount <= 0 || totalWidth <= 0f) return emptyList()
    val segmentWidth = totalWidth / colorCount
    return (0 until colorCount).map { index ->
        if (!isRtl) {
            val left = index * segmentWidth
            val width = if (index == colorCount - 1) totalWidth - left else segmentWidth + overlapPx
            PaletteBarSegment(colorIndex = index, left = left, width = width.coerceAtLeast(0f))
        } else {
            val physicalSlot = (colorCount - 1) - index
            val left = physicalSlot * segmentWidth
            val width = if (index == 0) totalWidth - left else segmentWidth + overlapPx
            PaletteBarSegment(colorIndex = index, left = left, width = width.coerceAtLeast(0f))
        }
    }
}

/**
 * Maps a physical pointer X position inside [trackWidthPx] to normalized slider progress [0f..1f],
 * running left-to-right in LTR and right-to-left in RTL.
 */
fun computeSliderFractionFromPointerX(
    pointerX: Float,
    trackWidthPx: Float,
    isRtl: Boolean
): Float {
    val safeWidth = trackWidthPx.coerceAtLeast(1f)
    val raw = (pointerX / safeWidth).coerceIn(0f, 1f)
    return if (isRtl) (1f - raw).coerceIn(0f, 1f) else raw
}

/**
 * Computes physical left-origin X offset (in px) for a slider thumb traveling along [usableWidthPx].
 */
fun computeSliderThumbOffsetPx(
    fraction: Float,
    usableWidthPx: Float,
    isRtl: Boolean
): Int {
    val clamped = fraction.coerceIn(0f, 1f)
    val safeUsable = usableWidthPx.coerceAtLeast(0f)
    val directedFraction = if (isRtl) (1f - clamped) else clamped
    return (directedFraction * safeUsable).roundToInt()
}

/**
 * Computes circular progress arc sweep angle starting from 12 o'clock (-90°):
 * clockwise (+360° * progress) in LTR and counter-clockwise (-360° * progress) in RTL.
 */
fun computeGaugeSweepAngle(progress: Float, isRtl: Boolean): Float {
    val clamped = progress.coerceIn(0f, 1f)
    val magnitude = 360f * clamped
    return if (isRtl) -magnitude else magnitude
}

/**
 * Direction-aware circular arc gauge replacing Material's always-clockwise CircularProgressIndicator
 * so RTL languages sweep counter-clockwise from 12 o'clock while LTR sweeps clockwise.
 */
@Composable
fun DirectionalCircularGauge(
    progress: Float,
    color: Color,
    trackColor: Color,
    strokeWidth: Dp,
    modifier: Modifier = Modifier
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier = modifier) {
        val strokePx = strokeWidth.toPx()
        val inset = strokePx / 2f
        val diameter = (minOf(size.width, size.height) - strokePx).coerceAtLeast(0f)
        val topLeft = Offset(
            x = (size.width - diameter) / 2f,
            y = (size.height - diameter) / 2f
        )
        val arcSize = Size(diameter, diameter)

        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft.coercePositive(inset),
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )

        val sweep = computeGaugeSweepAngle(progress, isRtl)
        if (sweep != 0f) {
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft.coercePositive(inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
    }
}

private fun Offset.coercePositive(minValue: Float): Offset {
    return Offset(x.coerceAtLeast(minValue), y.coerceAtLeast(minValue))
}

/**
 * Universal media Play glyph that strictly stays right-pointing (`LayoutDirection.Ltr` +
 * non-mirrored `Icons.Filled.PlayArrow`) even when surrounding UI mirrors for Arabic or Persian.
 */
@Composable
fun UniversalMediaPlayIcon(
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier
        )
    }
}

/**
 * Wrapper for physical-direction icons (such as CCW/CW image rotation) that must maintain
 * physical orientation in both LTR and RTL so visual arrows always agree with coordinate math.
 */
@Composable
fun NonMirroredPhysicalIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier
        )
    }
}
