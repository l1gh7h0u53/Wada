package com.example.util

import com.example.data.ClothingItem
import com.example.data.WadaColor
import com.example.data.WadaCombination
import com.example.data.WardrobeSeason

data class ColorGapUnlockSuggestion(
    val wadaColor: WadaColor,
    val unlockedPaletteIds: List<Int>,
    val suggestedCategories: List<String>
) {
    val unlockedCount: Int get() = unlockedPaletteIds.size
}

data class ColorGapPairUnlockSuggestion(
    val primaryColor: WadaColor,
    val secondaryColor: WadaColor,
    val unlockedCount: Int,
    val samplePaletteIds: List<Int>
)

data class ColorGapAnalysisResult(
    val currentRecreatableCount: Int,
    val singleColorUnlocks: List<ColorGapUnlockSuggestion>,
    val pairColorUnlocks: List<ColorGapPairUnlockSuggestion>
)

enum class ShoppingMatchVerdict {
    GREAT_MATCH,
    GOOD_MATCH,
    LOW_MATCH
}

data class ShoppingPairingGarment(
    val item: ClothingItem,
    val bestPaletteId: Int,
    val deltaE: Double
)

data class ShoppingCompanionResult(
    val candidateHex: String,
    val closestWadaName: String,
    val closestWadaHex: String,
    val matchingGarments: List<ShoppingPairingGarment>,
    val matchingPalettes: List<WadaCombination>,
    val newlyUnlockedPaletteCount: Int,
    val bestCategoryToAdd: String?,
    val verdict: ShoppingMatchVerdict
)

/**
 * 100% offline CIELAB wardrobe gap analyzer and shopping companion.
 * Finds missing Sanzo Wada pigments that unlock the largest number of new recreatable
 * palettes and checks whether a prospective store item pairs with the user's clean closet.
 */
object ColorGapAnalyzer {

    private val DEFAULT_CATEGORIES = listOf("Tops", "Bottoms", "Shoes", "Accessories")

    fun analyzeColorGaps(
        clothes: List<ClothingItem>,
        combinations: List<WadaCombination>,
        wadaColors: List<WadaColor>,
        availableCategories: List<String> = DEFAULT_CATEGORIES,
        activeSeason: WardrobeSeason = WardrobeSeason.ALL,
        maxDeltaE: Double = RecreatablePaletteMatcher.DEFAULT_MAX_DELTA_E
    ): ColorGapAnalysisResult {
        val eligible = WardrobeSeason.filterEligibleForStyling(
            clothes = clothes,
            activeSeason = activeSeason,
            skipLaundry = true
        )
        if (combinations.isEmpty() || wadaColors.isEmpty()) {
            return ColorGapAnalysisResult(
                currentRecreatableCount = 0,
                singleColorUnlocks = emptyList(),
                pairColorUnlocks = emptyList()
            )
        }

        val currentMatches = RecreatablePaletteMatcher.findRecreatablePalettes(
            clothes = eligible,
            combinations = combinations,
            maxDeltaE = maxDeltaE,
            skipLaundry = false,
            activeSeason = WardrobeSeason.ALL
        )
        val currentIds = currentMatches.map { it.combination.id }.toSet()
        val categories = availableCategories.ifEmpty { DEFAULT_CATEGORIES }

        data class NearMiss(
            val comboId: Int,
            val missingSlotHexes: List<String>,
            val freeCategories: Set<String>
        )

        val singleSlotMisses = mutableListOf<NearMiss>()
        val twoSlotMisses = mutableListOf<NearMiss>()

        for (combo in combinations) {
            if (combo.id in currentIds) continue
            val slots = combo.colors
            if (slots.isEmpty()) continue

            val slotCandidates = slots.map { hex ->
                eligible.mapNotNull { item ->
                    val dE = ColorMatcher.calculateDeltaEFromHex(item.hexColor, hex)
                    if (dE <= maxDeltaE) item to dE else null
                }.sortedBy { it.second }
            }

            // Try matching as many slots as possible with distinct items and distinct categories
            val bestMatched = findMaxPartialAssignment(slotCandidates)
            val missingSlots = slots.indices.filter { it !in bestMatched.matchedSlotIndices }

            if (missingSlots.size == 1) {
                val freeCats = categories.filter { cat ->
                    cat.lowercase() !in bestMatched.usedCategoriesLower
                }.toSet()
                if (freeCats.isNotEmpty() || categories.size >= slots.size) {
                    singleSlotMisses.add(
                        NearMiss(
                            comboId = combo.id,
                            missingSlotHexes = listOf(slots[missingSlots.first()]),
                            freeCategories = if (freeCats.isNotEmpty()) freeCats else categories.toSet()
                        )
                    )
                }
            } else if (missingSlots.size == 2) {
                val freeCats = categories.filter { cat ->
                    cat.lowercase() !in bestMatched.usedCategoriesLower
                }.toSet()
                if (freeCats.size >= 2) {
                    twoSlotMisses.add(
                        NearMiss(
                            comboId = combo.id,
                            missingSlotHexes = missingSlots.map { slots[it] },
                            freeCategories = freeCats
                        )
                    )
                }
            }
        }

        val unlockByPigment = mutableMapOf<Int, MutableSet<Int>>()
        val categoryHitsByPigment = mutableMapOf<Int, MutableMap<String, Int>>()

        for (miss in singleSlotMisses) {
            val missingHex = miss.missingSlotHexes.first()
            for (wadaColor in wadaColors) {
                // Match traditional pigment to the missing palette swatch
                val dE = ColorMatcher.calculateDeltaEFromHex(wadaColor.hex, missingHex)
                if (dE <= 26.0) {
                    unlockByPigment.getOrPut(wadaColor.index) { mutableSetOf() }.add(miss.comboId)
                    val catMap = categoryHitsByPigment.getOrPut(wadaColor.index) { mutableMapOf() }
                    miss.freeCategories.forEach { cat ->
                        catMap[cat] = (catMap[cat] ?: 0) + 1
                    }
                }
            }
        }

        val wadaByIndex = wadaColors.associateBy { it.index }
        val singleUnlocks = unlockByPigment.entries
            .mapNotNull { (idx, unlockedSet) ->
                val pigment = wadaByIndex[idx] ?: return@mapNotNull null
                val alreadyInCloset = eligible.any {
                    ColorMatcher.calculateDeltaEFromHex(it.hexColor, pigment.hex) <= 10.0
                }
                if (alreadyInCloset && unlockedSet.size <= 1) {
                    // Prioritize truly missing tones unless it unlocks multiple category gaps
                    null
                } else {
                    val cats = categoryHitsByPigment[idx]
                        ?.entries
                        ?.sortedByDescending { it.value }
                        ?.map { it.key }
                        ?.take(2)
                        ?: listOf(categories.first())
                    ColorGapUnlockSuggestion(
                        wadaColor = pigment,
                        unlockedPaletteIds = unlockedSet.sorted(),
                        suggestedCategories = cats
                    )
                }
            }
            .sortedWith(
                compareByDescending<ColorGapUnlockSuggestion> { it.unlockedCount }
                    .thenBy { it.wadaColor.index }
            )
            .take(6)

        // Compute top 2-color pairs combining top single-unlock pigments or direct 2-slot misses
        val pairMap = mutableMapOf<Pair<Int, Int>, MutableSet<Int>>()
        for (miss in twoSlotMisses) {
            val hexA = miss.missingSlotHexes[0]
            val hexB = miss.missingSlotHexes[1]
            val nearestA = wadaColors.minByOrNull { ColorMatcher.calculateDeltaEFromHex(it.hex, hexA) }
            val nearestB = wadaColors.minByOrNull { ColorMatcher.calculateDeltaEFromHex(it.hex, hexB) }
            if (nearestA != null && nearestB != null && nearestA.index != nearestB.index) {
                val ordered = if (nearestA.index < nearestB.index) {
                    nearestA.index to nearestB.index
                } else {
                    nearestB.index to nearestA.index
                }
                pairMap.getOrPut(ordered) { mutableSetOf() }.add(miss.comboId)
            }
        }
        // Also score union unlocks of the top 4 single pigments
        val topSingles = singleUnlocks.take(4)
        for (i in topSingles.indices) {
            for (j in (i + 1) until topSingles.size) {
                val a = topSingles[i]
                val b = topSingles[j]
                val ordered = if (a.wadaColor.index < b.wadaColor.index) {
                    a.wadaColor.index to b.wadaColor.index
                } else {
                    b.wadaColor.index to a.wadaColor.index
                }
                val combined = pairMap.getOrPut(ordered) { mutableSetOf() }
                combined.addAll(a.unlockedPaletteIds)
                combined.addAll(b.unlockedPaletteIds)
            }
        }

        val pairUnlocks = pairMap.entries
            .mapNotNull { (key, comboSet) ->
                val colorA = wadaByIndex[key.first] ?: return@mapNotNull null
                val colorB = wadaByIndex[key.second] ?: return@mapNotNull null
                ColorGapPairUnlockSuggestion(
                    primaryColor = colorA,
                    secondaryColor = colorB,
                    unlockedCount = comboSet.size,
                    samplePaletteIds = comboSet.sorted().take(6)
                )
            }
            .sortedByDescending { it.unlockedCount }
            .take(3)

        return ColorGapAnalysisResult(
            currentRecreatableCount = currentMatches.size,
            singleColorUnlocks = singleUnlocks,
            pairColorUnlocks = pairUnlocks
        )
    }

    /**
     * Offline "Will this match my closet?" shopping companion check for a candidate hex color.
     */
    fun analyzeShoppingCandidate(
        candidateHex: String,
        clothes: List<ClothingItem>,
        combinations: List<WadaCombination>,
        wadaColors: List<WadaColor>,
        availableCategories: List<String> = DEFAULT_CATEGORIES,
        activeSeason: WardrobeSeason = WardrobeSeason.ALL,
        maxDeltaE: Double = RecreatablePaletteMatcher.DEFAULT_MAX_DELTA_E
    ): ShoppingCompanionResult {
        val normalizedHex = ColorUtils.toHexString(ColorUtils.parseSafeColor(candidateHex))
        val eligible = WardrobeSeason.filterEligibleForStyling(
            clothes = clothes,
            activeSeason = activeSeason,
            skipLaundry = true
        )
        val closestTraditional = WadaColorRegistry.findClosestTraditionalColor(normalizedHex, wadaColors)

        // Palettes that feature a swatch matching the candidate color
        val matchingPalettes = combinations.filter { combo ->
            combo.colors.any { ColorMatcher.calculateDeltaEFromHex(normalizedHex, it) <= maxDeltaE }
        }

        // Existing clean garments that share at least one Wada palette with the candidate color
        val bestGarmentPairing = mutableMapOf<Int, ShoppingPairingGarment>()
        for (combo in matchingPalettes) {
            val candidateSlotIndex = combo.colors.indices.minByOrNull { idx ->
                ColorMatcher.calculateDeltaEFromHex(normalizedHex, combo.colors[idx])
            } ?: continue
            val otherSlots = combo.colors.filterIndexed { index, _ -> index != candidateSlotIndex }
            for (garment in eligible) {
                val minOtherDist = otherSlots.minOfOrNull { slotHex ->
                    ColorMatcher.calculateDeltaEFromHex(garment.hexColor, slotHex)
                } ?: continue
                if (minOtherDist <= maxDeltaE) {
                    val existing = bestGarmentPairing[garment.id]
                    if (existing == null || minOtherDist < existing.deltaE) {
                        bestGarmentPairing[garment.id] = ShoppingPairingGarment(
                            item = garment,
                            bestPaletteId = combo.id,
                            deltaE = minOtherDist
                        )
                    }
                }
            }
        }

        val pairedGarments = bestGarmentPairing.values.sortedBy { it.deltaE }

        // Test how many additional palettes would unlock if added in each category
        val baseCount = RecreatablePaletteMatcher.findRecreatablePalettes(
            clothes = eligible,
            combinations = combinations,
            maxDeltaE = maxDeltaE,
            skipLaundry = false,
            activeSeason = WardrobeSeason.ALL
        ).size

        var bestCategory: String? = null
        var bestNewUnlocks = 0
        val categories = availableCategories.ifEmpty { DEFAULT_CATEGORIES }
        for (cat in categories) {
            val hypothetical = ClothingItem(
                id = -9999,
                filePath = "",
                category = cat,
                hexColor = normalizedHex
            )
            val withCandidateCount = RecreatablePaletteMatcher.findRecreatablePalettes(
                clothes = eligible + hypothetical,
                combinations = combinations,
                maxDeltaE = maxDeltaE,
                skipLaundry = false,
                activeSeason = WardrobeSeason.ALL
            ).size
            val gain = (withCandidateCount - baseCount).coerceAtLeast(0)
            if (gain > bestNewUnlocks) {
                bestNewUnlocks = gain
                bestCategory = cat
            }
        }

        val verdict = when {
            pairedGarments.size >= 3 || bestNewUnlocks >= 3 || (matchingPalettes.size >= 4 && pairedGarments.isNotEmpty()) ->
                ShoppingMatchVerdict.GREAT_MATCH
            pairedGarments.isNotEmpty() || matchingPalettes.size >= 2 ->
                ShoppingMatchVerdict.GOOD_MATCH
            else ->
                ShoppingMatchVerdict.LOW_MATCH
        }

        return ShoppingCompanionResult(
            candidateHex = normalizedHex,
            closestWadaName = closestTraditional.wadaName,
            closestWadaHex = closestTraditional.hex,
            matchingGarments = pairedGarments,
            matchingPalettes = matchingPalettes.take(12),
            newlyUnlockedPaletteCount = bestNewUnlocks,
            bestCategoryToAdd = bestCategory,
            verdict = verdict
        )
    }

    private data class PartialAssignment(
        val matchedSlotIndices: Set<Int>,
        val usedCategoriesLower: Set<String>
    )

    private fun findMaxPartialAssignment(
        slotCandidates: List<List<Pair<ClothingItem, Double>>>
    ): PartialAssignment {
        var bestSlots = emptySet<Int>()
        var bestCats = emptySet<String>()
        var bestDeltaSum = Double.MAX_VALUE

        val usedItems = mutableSetOf<Int>()
        val usedCats = mutableSetOf<String>()
        val matchedSlots = mutableSetOf<Int>()

        fun dfs(slotIdx: Int, deltaSum: Double) {
            if (matchedSlots.size > bestSlots.size ||
                (matchedSlots.size == bestSlots.size && deltaSum < bestDeltaSum)
            ) {
                bestSlots = matchedSlots.toSet()
                bestCats = usedCats.toSet()
                bestDeltaSum = deltaSum
            }
            if (slotIdx == slotCandidates.size) return
            // Branch: assign a candidate to slotIdx
            for ((item, dE) in slotCandidates[slotIdx].take(6)) {
                val catKey = item.category.trim().lowercase()
                if (item.id !in usedItems && catKey !in usedCats) {
                    usedItems.add(item.id)
                    usedCats.add(catKey)
                    matchedSlots.add(slotIdx)
                    dfs(slotIdx + 1, deltaSum + dE)
                    matchedSlots.remove(slotIdx)
                    usedCats.remove(catKey)
                    usedItems.remove(item.id)
                }
            }
            // Branch: leave slotIdx unmatched (only needed if we might still beat bestSlots)
            val remainingSlots = slotCandidates.size - slotIdx - 1
            if (matchedSlots.size + remainingSlots >= bestSlots.size) {
                dfs(slotIdx + 1, deltaSum)
            }
        }

        dfs(0, 0.0)
        return PartialAssignment(bestSlots, bestCats)
    }
}
