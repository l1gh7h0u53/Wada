package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.util.ColorGroupClassifier
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.PrimaryColorGroup

/**
 * Renders subtle non-color geometric texture cues over color swatches ONLY when Android's
 * system color-correction (Daltonizer) is enabled, giving protanopia/deuteranopia/tritanopia
 * and monochromacy users tactile pattern differentiation without affecting standard users.
 */
@Composable
fun DaltonizerSwatchPatternOverlay(
    hexColor: String,
    modifier: Modifier = Modifier
) {
    val capabilities = LocalAccessibilityCapabilities.current
    if (!capabilities.isColorCorrectionEnabled) return

    val group = ColorGroupClassifier.classifyHex(hexColor)
    val swatchColor = ColorUtils.parseSafeColor(hexColor)
    val patternColor = ColorUtils.getContrastingTextColor(swatchColor).copy(alpha = 0.28f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val step = 10.dp.toPx().coerceAtLeast(14f)
        val stroke = 1.1.dp.toPx()

        when (group) {
            PrimaryColorGroup.RED -> {
                // Forward diagonals
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        color = patternColor,
                        start = Offset(x, size.height),
                        end = Offset(x + size.height, 0f),
                        strokeWidth = stroke
                    )
                    x += step
                }
            }
            PrimaryColorGroup.BLUE -> {
                // Reverse diagonals
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        color = patternColor,
                        start = Offset(x, 0f),
                        end = Offset(x + size.height, size.height),
                        strokeWidth = stroke
                    )
                    x += step
                }
            }
            PrimaryColorGroup.GREEN -> {
                // Vertical fine lines
                var x = step * 0.5f
                while (x < size.width) {
                    drawLine(
                        color = patternColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = stroke
                    )
                    x += step
                }
            }
            PrimaryColorGroup.YELLOW -> {
                // Horizontal stripes
                var y = step * 0.5f
                while (y < size.height) {
                    drawLine(
                        color = patternColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = stroke
                    )
                    y += step
                }
            }
            PrimaryColorGroup.ORANGE -> {
                // Staggered dot matrix
                val radius = 1.4.dp.toPx()
                var y = step * 0.45f
                var row = 0
                while (y < size.height) {
                    var x = if (row % 2 == 0) step * 0.4f else step * 0.9f
                    while (x < size.width) {
                        drawCircle(color = patternColor, radius = radius, center = Offset(x, y))
                        x += step
                    }
                    y += step * 0.85f
                    row++
                }
            }
            PrimaryColorGroup.PURPLE -> {
                // Cross-grid lattice
                var x = step * 0.5f
                while (x < size.width) {
                    drawLine(
                        color = patternColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = stroke * 0.85f
                    )
                    x += step * 1.15f
                }
                var y = step * 0.5f
                while (y < size.height) {
                    drawLine(
                        color = patternColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = stroke * 0.85f
                    )
                    y += step * 1.15f
                }
            }
            PrimaryColorGroup.PINK -> {
                // Fine open diamond rings
                val radius = 2.0.dp.toPx()
                var y = step * 0.5f
                var row = 0
                while (y < size.height) {
                    var x = if (row % 2 == 0) step * 0.5f else step
                    while (x < size.width) {
                        drawCircle(
                            color = patternColor,
                            radius = radius,
                            center = Offset(x, y),
                            style = Stroke(width = stroke * 0.9f)
                        )
                        x += step
                    }
                    y += step * 0.95f
                    row++
                }
            }
            PrimaryColorGroup.BROWN -> {
                // Dashed weave
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                var y = step * 0.5f
                while (y < size.height) {
                    drawLine(
                        color = patternColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = stroke,
                        pathEffect = dash
                    )
                    y += step * 0.9f
                }
            }
            PrimaryColorGroup.BLACK -> {
                // Solid double corner tick + frame
                drawRect(
                    color = patternColor,
                    style = Stroke(width = stroke)
                )
            }
            PrimaryColorGroup.WHITE -> {
                // Sparse hairline border inset
                drawRect(
                    color = patternColor.copy(alpha = 0.22f),
                    topLeft = Offset(stroke * 2f, stroke * 2f),
                    size = androidx.compose.ui.geometry.Size(
                        (size.width - stroke * 4f).coerceAtLeast(0f),
                        (size.height - stroke * 4f).coerceAtLeast(0f)
                    ),
                    style = Stroke(width = stroke)
                )
            }
            PrimaryColorGroup.GRAY -> {
                // Subtle dotted border
                drawRect(
                    color = patternColor,
                    style = Stroke(
                        width = stroke,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
                    )
                )
            }
        }
    }
}
