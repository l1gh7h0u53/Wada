package com.example.util

import android.content.Context
import androidx.annotation.StringRes
import com.example.R
import com.example.data.WadaColor
import com.example.data.WadaCombination

/**
 * Traditional Sanzo Wada Color representation.
 * Bridges Sanzo Wada's 1930s dictionary names with Japan's historic traditional colors (Dento-iro),
 * providing kanji, romaji, English meaning, and color families.
 */
data class TraditionalWadaColor(
    val index: Int,
    val wadaName: String,
    val hex: String,
    val japaneseRomaji: String,
    val japaneseKanji: String,
    val englishMeaning: String,
    val colorFamily: String
) {
    val displayName: String
        get() = "$wadaName • $japaneseKanji ($japaneseRomaji)"

    val shortBadge: String
        get() = "$japaneseKanji $japaneseRomaji"
}

/**
 * Filter pill item for quick one-tap color filter selection in the Closet search bar.
 */
data class WadaColorFilterPill(
    val label: String,
    val query: String?,
    val swatchHex: String?
)

/**
 * Sorting options for browsing all Sanzo Wada palettes in Show All Palettes.
 */
enum class PaletteSortMode(val label: String, @StringRes val labelRes: Int) {
    NUMERIC("Default", R.string.sort_default),
    MOST_FREQUENT_COLORS("Most Frequent Colors", R.string.sort_most_frequent_colors),
    COLOR_HUE("Color Hue", R.string.sort_color_hue)
}

/**
 * Precomputed sorting metrics for a [WadaCombination] so 60–144Hz list scrolling
 * and instant sort toggling require zero runtime hex parsing or HSV conversions.
 */
data class PaletteSortMetrics(
    val avgColorFrequency: Double,
    val maxColorFrequency: Int,
    val isNeutralOnly: Boolean,
    val primaryHueBucket: Int,
    val primaryHue: Float,
    val secondaryHue: Float,
    val dominantValue: Float
)

/**
 * Sanzo Wada Color Registry and Search Matcher.
 * Maps 1930s Wada catalog colors to traditional Japanese aesthetic names and provides
 * Delta-E perceptual color filtering for digital wardrobe curation.
 */
object WadaColorRegistry {

    // Classic curated quick-filter pills for the Closet search bar
    val POPULAR_FILTER_PILLS = listOf(
        WadaColorFilterPill("All Colors", null, null),
        WadaColorFilterPill("Kon • 紺", "Kon", "#0d2b52"),
        WadaColorFilterPill("Moegi • 萌黄", "Moegi", "#5c8a73"),
        WadaColorFilterPill("Yamabuki • 山吹", "Yamabuki", "#ffb852"),
        WadaColorFilterPill("Beni • 紅", "Beni", "#d60036"),
        WadaColorFilterPill("Sumi • 墨", "Sumi", "#241829"),
        WadaColorFilterPill("Sakura • 桜", "Sakura", "#ffb3f0"),
        WadaColorFilterPill("Asagi • 浅葱", "Asagi", "#417777"),
        WadaColorFilterPill("Sienna • 焦茶", "Sienna", "#b85e00"),
        WadaColorFilterPill("Fuji • 藤", "Fuji", "#805999"),
        WadaColorFilterPill("Akane • 茜", "Akane", "#c9303e"),
        WadaColorFilterPill("Rikyū • 利休", "Rikyu", "#4a5d4e")
    )

    /**
     * Resolves traditional Japanese details (Kanji, Romaji, translation, family)
     * for any Sanzo Wada color based on its dictionary name and hue, translating
     * the color name, meaning, and family into [language] while keeping Japanese kanji badges.
     */
    fun resolveTraditionalDetails(
        color: WadaColor,
        language: SupportedLanguage = SupportedLanguage.EN,
        context: Context? = null
    ): TraditionalWadaColor {
        val name = color.name
        val hex = color.hex

        val (romaji, kanji, meaning, family) = when {
            // Indigo / Blue tones
            name.contains("Indigo", ignoreCase = true) || name.contains("Tyrian Blue", ignoreCase = true) ->
                Quadruple("Kon", "紺", "Deep Indigo Navy", "Blue")
            name.contains("Lyons Blue", ignoreCase = true) || name.contains("Antwarp Blue", ignoreCase = true) ->
                Quadruple("Ai", "藍", "Pure Indigo Blue", "Blue")
            name.contains("Cerulian", ignoreCase = true) || name.contains("Peacock Blue", ignoreCase = true) || name.contains("Olympic Blue", ignoreCase = true) ->
                Quadruple("Shinbashi", "新橋", "Geisha Bridge Cyan", "Blue")
            name.contains("Nile Blue", ignoreCase = true) || name.contains("King's Blue", ignoreCase = true) || name.contains("Glaucous Blue", ignoreCase = true) ->
                Quadruple("Mizu", "水色", "Clear Spring Water Blue", "Blue")
            name.contains("Blue", ignoreCase = true) ->
                Quadruple("Ruri", "瑠璃", "Lapis Lazuli Blue", "Blue")

            // Green / Olive / Sprout tones
            name.contains("Yellow Green", ignoreCase = true) || name.contains("Pistachio", ignoreCase = true) || name.contains("Rainette", ignoreCase = true) ->
                Quadruple("Moegi", "萌黄", "Sprouting Young Green", "Green")
            name.contains("Olive", ignoreCase = true) || name.contains("Artemesia", ignoreCase = true) || name.contains("Citrine", ignoreCase = true) ->
                Quadruple("Rikyū", "利休", "Tea Master Olive Green", "Green")
            name.contains("Andover Green", ignoreCase = true) || name.contains("Dull Viridian", ignoreCase = true) || name.contains("Oil Green", ignoreCase = true) ->
                Quadruple("Matsuba", "松葉", "Pine Needle Forest Green", "Green")
            name.contains("Turquoise Green", ignoreCase = true) || name.contains("Venice Green", ignoreCase = true) || name.contains("Calamine", ignoreCase = true) || name.contains("Medici", ignoreCase = true) ->
                Quadruple("Asagi", "浅葱", "Spring Scallion Aqua", "Green")
            name.contains("Green", ignoreCase = true) ->
                Quadruple("Midori", "緑", "Traditional Vibrant Green", "Green")

            // Yellow / Gold tones
            name.contains("Golden", ignoreCase = true) || name.contains("Cream Yellow", ignoreCase = true) || name.contains("Pyrite Yellow", ignoreCase = true) ->
                Quadruple("Yamabuki", "山吹", "Golden Japanese Kerria", "Yellow")
            name.contains("Lemon", ignoreCase = true) || name.contains("Sulpher", ignoreCase = true) ->
                Quadruple("Kihada", "黄蘗", "Amur Cork Bright Yellow", "Yellow")
            name.contains("Khaki", ignoreCase = true) || name.contains("Ocher", ignoreCase = true) || name.contains("Citron", ignoreCase = true) ->
                Quadruple("Karashi", "芥子", "Spicy Mustard Ochre", "Yellow")
            name.contains("Yellow", ignoreCase = true) ->
                Quadruple("Ki-iro", "黄色", "Traditional Imperial Yellow", "Yellow")

            // Red / Crimson / Scarlet tones
            name.contains("Carmine", ignoreCase = true) || name.contains("Scarlet", ignoreCase = true) || name.contains("Spectrum Red", ignoreCase = true) ->
                Quadruple("Beni", "紅", "Safflower Crimson", "Red")
            name.contains("Etruscan Red", ignoreCase = true) || name.contains("Jasper Red", ignoreCase = true) || name.contains("Ochre Red", ignoreCase = true) ->
                Quadruple("Akane", "茜", "Madder Root Vermilion", "Red")
            name.contains("Brick Red", ignoreCase = true) || name.contains("Pompeian Red", ignoreCase = true) || name.contains("English Red", ignoreCase = true) ->
                Quadruple("Benga", "弁柄", "Oxide Red Ocher", "Red")
            name.contains("Coral Red", ignoreCase = true) || name.contains("Peach Red", ignoreCase = true) || name.contains("Fresh Color", ignoreCase = true) ->
                Quadruple("Sango", "珊瑚", "Precious Living Coral", "Red")
            name.contains("Red", ignoreCase = true) ->
                Quadruple("Aka", "赤", "Classic Wada Red", "Red")

            // Pink / Rose tones
            name.contains("Hermosa Pink", ignoreCase = true) || name.contains("Corinthian Pink", ignoreCase = true) || name.contains("Cameo Pink", ignoreCase = true) ->
                Quadruple("Sakura", "桜", "Spring Cherry Blossom Pink", "Pink")
            name.contains("Grenadine Pink", ignoreCase = true) || name.contains("Eosine Pink", ignoreCase = true) || name.contains("Spinel Red", ignoreCase = true) ->
                Quadruple("Toki", "鴇", "Japanese Crested Ibis Pink", "Pink")
            name.contains("Old Rose", ignoreCase = true) || name.contains("Seashell", ignoreCase = true) ->
                Quadruple("Nadeshiko", "撫子", "Wild Diad Pink", "Pink")
            name.contains("Pink", ignoreCase = true) ->
                Quadruple("Momo", "桃色", "Ripe Peach Pink", "Pink")

            // Brown / Earth / Sienna tones
            name.contains("Sienna", ignoreCase = true) || name.contains("Burnt Sienna", ignoreCase = true) || name.contains("Rufous", ignoreCase = true) ->
                Quadruple("Koganecha", "焦茶", "Deep Earthy Roasted Tea", "Brown")
            name.contains("Cinnamon", ignoreCase = true) || name.contains("Fawn", ignoreCase = true) || name.contains("Drab", ignoreCase = true) ->
                Quadruple("Kuchiba", "朽葉", "Autumn Fallen Russet Leaf", "Brown")
            name.contains("Sepia", ignoreCase = true) || name.contains("Umber", ignoreCase = true) || name.contains("Tobacco", ignoreCase = true) || name.contains("Brown", ignoreCase = true) ->
                Quadruple("Kurumi", "胡桃", "Historic Walnut Brown", "Brown")

            // Purple / Violet / Lavender tones
            name.contains("Pansy", ignoreCase = true) || name.contains("Violet", ignoreCase = true) || name.contains("Plumbeous", ignoreCase = true) ->
                Quadruple("Murasaki", "紫", "Imperial Royal Purple", "Purple")
            name.contains("Lavender", ignoreCase = true) || name.contains("Lilac", ignoreCase = true) || name.contains("Mauve", ignoreCase = true) ->
                Quadruple("Fuji", "藤", "Wisteria Blossom Lavender", "Purple")
            name.contains("Eupatorium", ignoreCase = true) || name.contains("Rosolanc", ignoreCase = true) || name.contains("Pomegranite", ignoreCase = true) ->
                Quadruple("Botan", "牡丹", "Vibrant Peony Violet", "Purple")
            name.contains("Purple", ignoreCase = true) ->
                Quadruple("Shion", "紫苑", "Tatarian Aster Purple", "Purple")

            // Black / Dark / Neutral
            name.contains("Black", ignoreCase = true) || name.contains("Slate", ignoreCase = true) || name.contains("Umber", ignoreCase = true) ->
                Quadruple("Sumi", "墨", "Traditional Pine Soot Ink", "Black")
            name.contains("Ivory", ignoreCase = true) || name.contains("Ecru", ignoreCase = true) || name.contains("Buff", ignoreCase = true) ->
                Quadruple("Shironeri", "白練", "Pure Bleached White Silk", "White")

            else ->
                Quadruple("Wada", "和", "Sanzo Wada Harmonic Tone", "Neutral")
        }

        return TraditionalWadaColor(
            index = color.index,
            wadaName = WadaColorLocalizer.translateColorName(name, language, context),
            hex = hex,
            japaneseRomaji = romaji,
            japaneseKanji = kanji,
            englishMeaning = WadaColorLocalizer.translateMeaning(meaning, language, context),
            colorFamily = WadaColorLocalizer.translateFamily(family, language, context)
        )
    }

    /**
     * Precomputes an O(1) lookup map from normalized uppercase hex string to [TraditionalWadaColor]
     * so scrolling lists avoid repeated Delta-E scans on the UI thread.
     */
    fun buildTraditionalColorLookup(
        wadaColors: List<WadaColor>,
        language: SupportedLanguage = SupportedLanguage.EN,
        context: Context? = null
    ): Map<String, TraditionalWadaColor> {
        if (wadaColors.isEmpty()) return emptyMap()
        val map = HashMap<String, TraditionalWadaColor>(wadaColors.size * 2)
        for (color in wadaColors) {
            map.putIfAbsent(
                color.hex.trim().uppercase(),
                resolveTraditionalDetails(color, language, context)
            )
        }
        return map
    }

    /**
     * Finds the closest Traditional Wada Color for any garment hex color string.
     */
    fun findClosestTraditionalColor(
        garmentHex: String,
        wadaColors: List<WadaColor>,
        language: SupportedLanguage = SupportedLanguage.EN,
        context: Context? = null
    ): TraditionalWadaColor {
        if (wadaColors.isEmpty()) {
            return TraditionalWadaColor(
                index = 1,
                wadaName = WadaColorLocalizer.translateColorName("Wada Neutral", language, context),
                hex = garmentHex,
                japaneseRomaji = "Sumi",
                japaneseKanji = "墨",
                englishMeaning = WadaColorLocalizer.translateMeaning("Charcoal Tone", language, context),
                colorFamily = WadaColorLocalizer.translateFamily("Neutral", language, context)
            )
        }

        val normalizedHex = garmentHex.trim()
        for (wadaColor in wadaColors) {
            if (wadaColor.hex.trim().equals(normalizedHex, ignoreCase = true)) {
                return resolveTraditionalDetails(wadaColor, language, context)
            }
        }

        var closest = wadaColors.first()
        var minDistance = Double.MAX_VALUE

        for (wadaColor in wadaColors) {
            val dist = ColorMatcher.calculateDeltaEFromHex(normalizedHex, wadaColor.hex)
            if (dist < minDistance) {
                minDistance = dist
                closest = wadaColor
            }
        }

        return resolveTraditionalDetails(closest, language, context)
    }

    /**
     * Builds a compact searchable label cached directly inside SQLite for offline color queries.
     */
    fun buildSearchableWadaLabel(garmentHex: String, wadaColors: List<WadaColor>): String {
        val closest = findClosestTraditionalColor(garmentHex, wadaColors)
        return listOf(
            closest.wadaName,
            closest.japaneseRomaji,
            closest.japaneseKanji,
            closest.englishMeaning,
            closest.colorFamily
        ).filter { it.isNotBlank() }.distinct().joinToString(" • ")
    }

    /**
     * Determines whether a garment's color matches a user's Wada color search query.
     * Matches across:
     * - Direct hex code (e.g. "#1E2C3D" or "1E2C3D")
     * - Wada dictionary name (e.g. "Sienna", "Tyrian", "Hermosa", "Carmine", "Andover")
     * - Traditional Japanese romaji name (e.g. "Kon", "Ai", "Moegi", "Yamabuki", "Sumi", "Sakura", "Beni", "Asagi", "Fuji")
     * - Traditional Japanese kanji (e.g. "紺", "藍", "萌黄", "山吹", "墨", "桜", "紅", "浅葱", "藤")
     * - English translated meaning (e.g. "Indigo", "Kerria", "Sprout", "Cherry", "Wisteria")
     * - Color family (e.g. "Blue", "Green", "Yellow", "Red", "Brown", "Purple", "Pink", "Black")
     * - Perceptual proximity (Delta-E < 26) to any specific Wada color matching the query
     */
    fun matchesWadaColorSearch(
        garmentHex: String,
        searchQuery: String,
        wadaColors: List<WadaColor>,
        language: SupportedLanguage = SupportedLanguage.EN,
        context: Context? = null
    ): Boolean {
        val query = searchQuery.trim().lowercase()
        if (query.isEmpty()) return true

        if (garmentHex.lowercase().contains(query)) {
            return true
        }

        val closestEn = findClosestTraditionalColor(garmentHex, wadaColors)
        val closestLoc = if (language == SupportedLanguage.EN) closestEn else {
            findClosestTraditionalColor(garmentHex, wadaColors, language, context)
        }

        // 1. Direct textual match on either localized or English Wada color metadata
        if (closestEn.wadaName.lowercase().contains(query) ||
            closestEn.japaneseRomaji.lowercase().contains(query) ||
            closestEn.japaneseKanji.contains(query) ||
            closestEn.englishMeaning.lowercase().contains(query) ||
            closestEn.colorFamily.lowercase().contains(query) ||
            closestLoc.wadaName.lowercase().contains(query) ||
            closestLoc.englishMeaning.lowercase().contains(query) ||
            closestLoc.colorFamily.lowercase().contains(query)
        ) {
            return true
        }

        // 2. Perceptual match: if the query targets a specific Wada color in either active language or English,
        // match garments that are perceptually close (Delta-E < 26) to that target Wada color
        val matchingTargetColors = wadaColors.filter { wada ->
            val tradEn = resolveTraditionalDetails(wada)
            val tradLoc = if (language == SupportedLanguage.EN) tradEn else resolveTraditionalDetails(wada, language, context)
            tradEn.wadaName.lowercase().contains(query) ||
                tradEn.japaneseRomaji.lowercase().contains(query) ||
                tradEn.japaneseKanji.contains(query) ||
                tradEn.englishMeaning.lowercase().contains(query) ||
                tradEn.colorFamily.lowercase().contains(query) ||
                tradLoc.wadaName.lowercase().contains(query) ||
                tradLoc.englishMeaning.lowercase().contains(query) ||
                tradLoc.colorFamily.lowercase().contains(query)
        }

        for (target in matchingTargetColors) {
            val deltaE = ColorMatcher.calculateDeltaEFromHex(garmentHex, target.hex)
            if (deltaE < 26.0) {
                return true
            }
        }

        return false
    }

    /**
     * Limits numeric palette ID search queries at 349 so users cannot type beyond the
     * 348-palette collection (349 itself triggers the playful limit screen).
     */
    fun sanitizePaletteSearchInput(input: String): String {
        val trimmed = input.trimStart()
        val hasHash = trimmed.startsWith("#")
        val body = if (hasHash) trimmed.drop(1) else trimmed
        if (body.isNotEmpty() && body.all { it.isDigit() }) {
            val numeric = body.toLongOrNull() ?: 349L
            if (numeric > 349L) {
                return if (hasHash) "#349" else "349"
            }
        }
        return input
    }

    /**
     * Returns true when the user searched for palette ID 349 (the upper input cap).
     */
    fun isPaletteIdLimitExceeded(searchQuery: String): Boolean {
        val cleaned = searchQuery.trim().removePrefix("#").trim()
        val numeric = cleaned.toIntOrNull() ?: return false
        return numeric >= 349
    }

    /**
     * Filters Sanzo Wada [combinations] by palette ID number(s) (e.g. "42", "#42", or "1, 42")
     * or by color names / families / hex values present in the combination.
     */
    fun filterCombinations(
        combinations: List<WadaCombination>,
        wadaColors: List<WadaColor>,
        searchQuery: String,
        language: SupportedLanguage = SupportedLanguage.EN,
        context: Context? = null
    ): List<WadaCombination> {
        val raw = searchQuery.trim()
        if (raw.isEmpty()) return combinations

        val normalizedQuery = raw.lowercase()
        val idCandidate = raw.removePrefix("#")
            .replace("palette", "", ignoreCase = true)
            .replace("no.", "", ignoreCase = true)
            .trim()
        val isSingleNumberQuery = idCandidate.isNotEmpty() && idCandidate.all { it.isDigit() }
        val exactNumericId = if (isSingleNumberQuery) idCandidate.toIntOrNull() else null

        val numberTokens = raw.split(Regex("[\\s,]+"))
            .map { it.removePrefix("#").trim() }
            .filter { it.isNotEmpty() }
        val isMultiNumberQuery = numberTokens.size > 1 && numberTokens.all { tok -> tok.all { it.isDigit() } }

        // When searching an ID by number(s), ONLY show palettes whose ID matches the number(s)
        if (isSingleNumberQuery) {
            return combinations.mapNotNull { combo ->
                val idStr = combo.id.toString()
                if (!idStr.contains(idCandidate)) {
                    null
                } else {
                    val priority = when {
                        exactNumericId != null && combo.id == exactNumericId -> 0
                        idStr.startsWith(idCandidate) -> 1
                        else -> 2
                    }
                    priority to combo
                }
            }
                .sortedWith(compareBy<Pair<Int, WadaCombination>> { it.first }.thenBy { it.second.id })
                .map { it.second }
        }

        if (isMultiNumberQuery) {
            val wantedIds = numberTokens.mapNotNull { it.toIntOrNull() }.toSet()
            return combinations
                .filter { it.id in wantedIds }
                .sortedBy { it.id }
        }

        val colorByHexEn = buildTraditionalColorLookup(wadaColors)
        val colorByHexLoc = if (language == SupportedLanguage.EN) {
            colorByHexEn
        } else {
            buildTraditionalColorLookup(wadaColors, language, context)
        }

        val tokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotBlank() }

        fun colorSearchText(hex: String): String {
            val upperHex = hex.trim().uppercase()
            val tradEn = colorByHexEn[upperHex] ?: findClosestTraditionalColor(hex, wadaColors)
            val tradLoc = colorByHexLoc[upperHex] ?: findClosestTraditionalColor(hex, wadaColors, language, context)
            return buildString {
                append(hex.lowercase()).append(' ')
                append(tradEn.wadaName.lowercase()).append(' ')
                append(tradEn.japaneseRomaji.lowercase()).append(' ')
                append(tradEn.japaneseKanji).append(' ')
                append(tradEn.englishMeaning.lowercase()).append(' ')
                append(tradEn.colorFamily.lowercase()).append(' ')
                append(tradLoc.wadaName.lowercase()).append(' ')
                append(tradLoc.englishMeaning.lowercase()).append(' ')
                append(tradLoc.colorFamily.lowercase())
            }
        }

        val matching = combinations.filter { combo ->
            val searchableTexts = buildList {
                if (combo.name.isNotBlank()) add(combo.name.lowercase())
                if (combo.description.isNotBlank()) add(combo.description.lowercase())
                combo.colors.forEach { hex -> add(colorSearchText(hex)) }
            }
            val combinedText = searchableTexts.joinToString(" | ")

            combinedText.contains(normalizedQuery) ||
                (tokens.size > 1 && tokens.all { token ->
                    searchableTexts.any { it.contains(token) } ||
                        (token.all { it.isDigit() } && combo.id.toString() == token)
                })
        }

        return matching.sortedBy { it.id }
    }

    /**
     * Precomputes frequency and HSV hue metrics for every palette in [combinations]
     * using [wadaColors] dictionary combination counts plus observed occurrences.
     */
    fun computePaletteSortMetrics(
        combinations: List<WadaCombination>,
        wadaColors: List<WadaColor>
    ): Map<Int, PaletteSortMetrics> {
        if (combinations.isEmpty()) return emptyMap()

        val observedCounts = HashMap<String, Int>(wadaColors.size.coerceAtLeast(64))
        for (combo in combinations) {
            val distinctHexes = combo.colors.map { it.trim().uppercase() }.distinct()
            for (hex in distinctHexes) {
                observedCounts[hex] = (observedCounts[hex] ?: 0) + 1
            }
        }

        val freqLookup = HashMap<String, Int>(wadaColors.size * 2 + observedCounts.size)
        for ((hex, count) in observedCounts) {
            freqLookup[hex] = count
        }
        for (color in wadaColors) {
            val key = color.hex.trim().uppercase()
            freqLookup[key] = maxOf(freqLookup[key] ?: 0, color.combinations.size)
        }

        val hsvCache = HashMap<String, Triple<Float, Float, Float>>(wadaColors.size.coerceAtLeast(64))
        fun cachedHsv(hex: String): Triple<Float, Float, Float> {
            val key = hex.trim().uppercase()
            return hsvCache.getOrPut(key) {
                val (r, g, b) = ColorMatcher.hexToRgb(hex)
                ColorGroupClassifier.rgbToHsv(r, g, b)
            }
        }

        val result = HashMap<Int, PaletteSortMetrics>(combinations.size * 2)
        for (combo in combinations) {
            if (combo.colors.isEmpty()) {
                result[combo.id] = PaletteSortMetrics(
                    avgColorFrequency = 0.0,
                    maxColorFrequency = 0,
                    isNeutralOnly = true,
                    primaryHueBucket = 0,
                    primaryHue = 0f,
                    secondaryHue = 0f,
                    dominantValue = 0f
                )
                continue
            }

            var freqSum = 0.0
            var maxFreq = 0
            var bestChromaScore = -1f
            var bestHue = 0f
            var bestSat = 0f
            var bestVal = 0f
            var bestIndex = 0
            val hsvList = ArrayList<Triple<Float, Float, Float>>(combo.colors.size)

            combo.colors.forEachIndexed { idx, hex ->
                val norm = hex.trim().uppercase()
                val freq = freqLookup[norm] ?: 0
                freqSum += freq
                if (freq > maxFreq) maxFreq = freq

                val hsv = cachedHsv(norm)
                hsvList.add(hsv)
                val (h, s, v) = hsv
                // Prefer vivid, mid-to-bright chromatic colors when picking representative palette hue
                val chromaScore = s * (0.35f + 0.65f * v)
                if (chromaScore > bestChromaScore || (chromaScore == bestChromaScore && v > bestVal)) {
                    bestChromaScore = chromaScore
                    bestHue = h
                    bestSat = s
                    bestVal = v
                    bestIndex = idx
                }
            }

            val isNeutralOnly = bestSat < 0.14f
            // Secondary hue clusters visually similar multi-color palettes within the same primary hue band
            var secondaryChroma = -1f
            var secondaryHue = bestHue
            hsvList.forEachIndexed { idx, (h, s, v) ->
                if (idx != bestIndex) {
                    val score = s * (0.35f + 0.65f * v)
                    if (score > secondaryChroma) {
                        secondaryChroma = score
                        secondaryHue = if (s >= 0.14f) h else (360f + (1f - v) * 100f)
                    }
                }
            }

            result[combo.id] = PaletteSortMetrics(
                avgColorFrequency = freqSum / combo.colors.size.toDouble(),
                maxColorFrequency = maxFreq,
                isNeutralOnly = isNeutralOnly,
                primaryHueBucket = bestHue.toInt().coerceIn(0, 359),
                primaryHue = bestHue,
                secondaryHue = secondaryHue,
                dominantValue = bestVal
            )
        }
        return result
    }

    /**
     * Sorts [combinations] by [sortMode] using precomputed [metricsById].
     */
    fun sortCombinations(
        combinations: List<WadaCombination>,
        sortMode: PaletteSortMode,
        metricsById: Map<Int, PaletteSortMetrics>
    ): List<WadaCombination> {
        if (combinations.size <= 1 || sortMode == PaletteSortMode.NUMERIC) {
            return combinations
        }

        return when (sortMode) {
            PaletteSortMode.NUMERIC -> combinations
            PaletteSortMode.MOST_FREQUENT_COLORS -> combinations.sortedWith(
                compareByDescending<WadaCombination> { metricsById[it.id]?.avgColorFrequency ?: 0.0 }
                    .thenByDescending { metricsById[it.id]?.maxColorFrequency ?: 0 }
                    .thenBy { it.id }
            )
            PaletteSortMode.COLOR_HUE -> combinations.sortedWith(
                compareBy<WadaCombination> { metricsById[it.id]?.isNeutralOnly ?: true }
                    .thenBy { combo ->
                        val metrics = metricsById[combo.id]
                        if (metrics == null || metrics.isNeutralOnly) {
                            -(metrics?.dominantValue ?: 0f)
                        } else {
                            metrics.primaryHueBucket.toFloat()
                        }
                    }
                    .thenBy { metricsById[it.id]?.secondaryHue ?: 0f }
                    .thenBy { -(metricsById[it.id]?.dominantValue ?: 0f) }
                    .thenBy { it.id }
            )
        }
    }

    /**
     * Convenience overload computing metrics inline for callers or unit tests.
     */
    fun sortCombinations(
        combinations: List<WadaCombination>,
        wadaColors: List<WadaColor>,
        sortMode: PaletteSortMode
    ): List<WadaCombination> {
        if (sortMode == PaletteSortMode.NUMERIC) return combinations
        val metrics = computePaletteSortMetrics(combinations, wadaColors)
        return sortCombinations(combinations, sortMode, metrics)
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
