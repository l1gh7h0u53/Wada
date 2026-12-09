package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.unit.sp

/**
 * Material 3 Expressive Typography Pairing for Wada.
 *
 * Combines classic editorial serif headings (evoking Sanzo Wada's 1930s color literature)
 * with crisp condensed titles and modern, highly legible body fonts.
 */
val EditorialSerifFontFamily = FontFamily.Serif
val CondensedDisplayFontFamily = FontFamily(android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD))
val GeometricBodyFontFamily = FontFamily.Default

fun buildWadaText(text: String): AnnotatedString {
    return buildAnnotatedString {
        var start = 0
        while (start < text.length) {
            val index = text.indexOf("Wada", start, ignoreCase = true)
            if (index == -1) {
                append(text.substring(start))
                break
            }
            append(text.substring(start, index))
            withStyle(style = SpanStyle(fontFamily = EditorialSerifFontFamily, fontWeight = FontWeight.Bold)) {
                append(text.substring(index, index + 4))
            }
            start = index + 4
        }
    }
}

val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = EditorialSerifFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = EditorialSerifFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = 0.sp
    ),
    displaySmall = TextStyle(
        fontFamily = EditorialSerifFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = EditorialSerifFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = EditorialSerifFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = EditorialSerifFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = CondensedDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.2.sp
    ),
    titleMedium = TextStyle(
        fontFamily = CondensedDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.15.sp
    ),
    titleSmall = TextStyle(
        fontFamily = CondensedDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = GeometricBodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.25.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = GeometricBodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    bodySmall = TextStyle(
        fontFamily = GeometricBodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    labelLarge = TextStyle(
        fontFamily = GeometricBodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = GeometricBodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = GeometricBodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.5.sp
    )
)

/**
 * Scales the Material 3 Expressive typography hierarchy proportionally for Tablet & Foldable
 * smallest widths while keeping dense small labels slightly damped to prevent awkward wrapping.
 */
fun scaledTypography(base: Typography, scale: Float): Typography {
    if (scale == 1f) return base
    val clamped = scale.coerceIn(0.95f, 1.24f)
    val labelScale = 1f + (clamped - 1f) * 0.55f

    fun TextStyle.scaledBy(factor: Float): TextStyle = copy(
        fontSize = (fontSize.value * factor).sp,
        lineHeight = (lineHeight.value * factor).sp
    )

    return base.copy(
        displayLarge = base.displayLarge.scaledBy(clamped),
        displayMedium = base.displayMedium.scaledBy(clamped),
        displaySmall = base.displaySmall.scaledBy(clamped),
        headlineLarge = base.headlineLarge.scaledBy(clamped),
        headlineMedium = base.headlineMedium.scaledBy(clamped),
        headlineSmall = base.headlineSmall.scaledBy(clamped),
        titleLarge = base.titleLarge.scaledBy(clamped),
        titleMedium = base.titleMedium.scaledBy(clamped),
        titleSmall = base.titleSmall.scaledBy(labelScale),
        bodyLarge = base.bodyLarge.scaledBy(clamped),
        bodyMedium = base.bodyMedium.scaledBy(clamped),
        bodySmall = base.bodySmall.scaledBy(labelScale),
        labelLarge = base.labelLarge.scaledBy(labelScale),
        labelMedium = base.labelMedium.scaledBy(labelScale),
        labelSmall = base.labelSmall.scaledBy(labelScale)
    )
}
