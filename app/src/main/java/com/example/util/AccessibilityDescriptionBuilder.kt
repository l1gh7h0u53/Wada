package com.example.util

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.data.ClothingItem
import com.example.data.WadaColor
import com.example.data.WadaCombination

/**
 * Generates localized, screen-reader-ready descriptions for Sanzo Wada pigments,
 * WCAG luminance & contrast pairs, garment cards, palettes, and HSV slider positions.
 */
object AccessibilityDescriptionBuilder {

    fun describeTone(context: Context, color: Color): String {
        return when (ColorUtils.classifyTone(color)) {
            ColorUtils.LuminanceTone.LIGHT -> context.getString(R.string.a11y_tone_light)
            ColorUtils.LuminanceTone.MEDIUM -> context.getString(R.string.a11y_tone_medium)
            ColorUtils.LuminanceTone.DARK -> context.getString(R.string.a11y_tone_dark)
        }
    }

    /**
     * Builds a spoken description of a single color swatch including Wada pigment name,
     * optional family (especially helpful under Daltonizer / color-vision deficiency), and tone.
     */
    fun describeSwatch(
        context: Context,
        hex: String,
        traditional: TraditionalWadaColor,
        language: SupportedLanguage,
        includeFamily: Boolean = false
    ): String {
        val parsed = ColorUtils.parseSafeColor(hex)
        val toneLabel = describeTone(context, parsed)
        val wadaLabel = if (traditional.japaneseKanji.isNotBlank()) {
            AppLocaleManager.formatBidiSeparated(
                parts = listOf(traditional.wadaName, traditional.japaneseKanji),
                language = language,
                separator = ", "
            )
        } else {
            traditional.wadaName
        }

        return if (includeFamily) {
            val canonicalGroup = ColorGroupClassifier.classifyHex(hex).label
            val family = WadaColorLocalizer.translateFamily(canonicalGroup, language, context)
            context.getString(R.string.a11y_swatch_spoken_family, wadaLabel, family, toneLabel)
        } else {
            context.getString(R.string.a11y_swatch_spoken, wadaLabel, toneLabel)
        }
    }

    /**
     * Evaluates max WCAG contrast ratio across swatches in a multi-color palette and returns
     * a localized contrast description suitable for TalkBack speech.
     */
    fun describeContrastPair(context: Context, hexes: List<String>): String {
        if (hexes.size < 2) {
            return context.getString(R.string.a11y_contrast_subtle)
        }
        val parsed = hexes.map { ColorUtils.parseSafeColor(it) }
        var maxRatio = 1.0
        for (i in parsed.indices) {
            for (j in i + 1 until parsed.size) {
                val ratio = ColorUtils.contrastRatio(parsed[i], parsed[j])
                if (ratio > maxRatio) maxRatio = ratio
            }
        }
        return when {
            maxRatio >= 7.0 -> context.getString(R.string.a11y_contrast_high)
            maxRatio >= 4.5 -> context.getString(R.string.a11y_contrast_clear)
            else -> context.getString(R.string.a11y_contrast_subtle)
        }
    }

    /**
     * Builds a unified semantic description for any Wada Palette card / preview bar.
     */
    fun describePaletteCard(
        context: Context,
        combination: WadaCombination,
        wadaColors: List<WadaColor>,
        language: SupportedLanguage,
        isSelected: Boolean,
        includeColorFamilies: Boolean = false
    ): String {
        val formattedId = AppLocaleManager.formatInteger(combination.id, language)
        val formattedPart = AppLocaleManager.formatInteger(combination.part, language)
        val swatches = combination.colors.joinToString(", ") { hex ->
            val trad = WadaColorRegistry.findClosestTraditionalColor(hex, wadaColors, language, context)
            describeSwatch(context, hex, trad, language, includeFamily = includeColorFamilies)
        }
        val contrastDesc = describeContrastPair(context, combination.colors)
        val core = context.getString(
            R.string.a11y_palette_card_desc,
            formattedId,
            formattedPart,
            swatches,
            contrastDesc
        )
        return if (isSelected) {
            "${context.getString(R.string.a11y_palette_active_prefix)}. $core"
        } else {
            core
        }
    }

    /**
     * Builds a unified TalkBack summary for a Wardrobe GarmentCard.
     */
    fun describeGarmentCard(
        context: Context,
        item: ClothingItem,
        traditional: TraditionalWadaColor?,
        isSelected: Boolean,
        language: SupportedLanguage
    ): String {
        val category = WadaColorLocalizer.localizedCategory(context, item.category)
        val parsed = ColorUtils.parseSafeColor(item.hexColor)
        val tone = describeTone(context, parsed)
        val colorDesc = if (traditional != null) {
            "${traditional.wadaName}, $tone"
        } else {
            "${AppLocaleManager.ltrIsolate(item.hexColor.uppercase())}, $tone"
        }
        val groupName = item.colorGroup.ifBlank { ColorGroupClassifier.classifyHex(item.hexColor).label }
        val localizedFamily = WadaColorLocalizer.translateFamily(groupName, language, context)

        val parts = mutableListOf(
            context.getString(R.string.a11y_garment_card_desc, category, colorDesc, localizedFamily)
        )
        if (item.thermalType.equals("WARM", ignoreCase = true)) {
            parts.add(context.getString(R.string.thermal_warm))
        } else if (item.thermalType.equals("LIGHT", ignoreCase = true)) {
            parts.add(context.getString(R.string.thermal_light))
        }
        if (item.isFavorite) {
            parts.add(context.getString(R.string.cd_favorited))
        }
        if (isSelected) {
            parts.add(context.getString(R.string.a11y_garment_selected_anchor))
        }
        return parts.joinToString(", ")
    }

    fun describeHsvSlider(
        context: Context,
        sliderLabel: String,
        valueText: String,
        closestWada: TraditionalWadaColor?
    ): String {
        val wadaName = closestWada?.wadaName ?: ""
        return context.getString(R.string.a11y_slider_hsv_desc, sliderLabel, valueText, wadaName)
    }

    fun describeHarmonyScore(
        context: Context,
        assessment: ColorUtils.HarmonyAssessment,
        language: SupportedLanguage
    ): String {
        val pct = AppLocaleManager.formatPercent(assessment.scorePercent, language)
        return context.getString(R.string.a11y_announce_harmony_score, assessment.grade, pct) +
            ". ${assessment.description}"
    }
}
