package com.example.util

import com.example.data.ClothingItem
import com.example.data.WadaCombination

data class MatchedCategoryPiece(
    val category: String,
    val item: ClothingItem,
    val paletteHex: String,
    val deltaE: Double
)

data class RecreatablePaletteMatch(
    val combination: WadaCombination,
    val matchedPieces: List<MatchedCategoryPiece>,
    val averageDeltaE: Double
)

/**
 * Matches Sanzo Wada palettes against the user's Closet so only palettes that can
 * be recreated with distinct garments across unique categories are surfaced.
 */
object RecreatablePaletteMatcher {

    const val DEFAULT_MAX_DELTA_E = 30.0

    private val CATEGORY_DISPLAY_ORDER = listOf("Tops", "Bottoms", "Shoes", "Accessories")

    /**
     * Returns all palettes in [combinations] that can be strictly recreated by [clothes],
     * requiring every palette color to map to a distinct garment AND a distinct category
     * within [maxDeltaE].
     */
    fun findRecreatablePalettes(
        clothes: List<ClothingItem>,
        combinations: List<WadaCombination>,
        maxDeltaE: Double = DEFAULT_MAX_DELTA_E,
        skipLaundry: Boolean = true,
        activeSeason: com.example.data.WardrobeSeason = com.example.data.WardrobeSeason.ALL
    ): List<RecreatablePaletteMatch> {
        val eligibleClothes = com.example.data.WardrobeSeason.filterEligibleForStyling(
            clothes = clothes,
            activeSeason = activeSeason,
            skipLaundry = skipLaundry
        )
        if (eligibleClothes.isEmpty() || combinations.isEmpty()) return emptyList()

        val distinctCategories = eligibleClothes.map { it.category.trim().lowercase() }.toSet().size
        val results = mutableListOf<RecreatablePaletteMatch>()

        for (combo in combinations) {
            val paletteColors = combo.colors
            if (paletteColors.isEmpty() || distinctCategories < paletteColors.size) continue

            // For each palette color slot, collect qualifying closet candidates sorted by perceptual closeness
            val slotCandidates = paletteColors.map { pHex ->
                eligibleClothes.mapNotNull { item ->
                    val deltaE = ColorMatcher.calculateDeltaEFromHex(item.hexColor, pHex)
                    if (deltaE <= maxDeltaE) {
                        MatchedCategoryPiece(
                            category = item.category,
                            item = item,
                            paletteHex = pHex,
                            deltaE = deltaE
                        )
                    } else {
                        null
                    }
                }.sortedBy { it.deltaE }
            }

            // Fast pruning: every color in the palette must have at least one eligible garment
            if (slotCandidates.any { it.isEmpty() }) continue

            // Search slot order starting from the most constrained slot first to converge immediately
            val slotOrder = slotCandidates.indices.sortedBy { slotCandidates[it].size }
            val currentAssignment = arrayOfNulls<MatchedCategoryPiece>(paletteColors.size)
            var bestAssignment: List<MatchedCategoryPiece>? = null
            var bestTotalDeltaE = Double.MAX_VALUE

            fun search(depth: Int, usedItemIds: MutableSet<Int>, usedCategories: MutableSet<String>, runningSum: Double) {
                if (runningSum >= bestTotalDeltaE) return
                if (depth == slotOrder.size) {
                    bestTotalDeltaE = runningSum
                    bestAssignment = currentAssignment.filterNotNull()
                    return
                }

                val slotIdx = slotOrder[depth]
                // Cap per-slot branching to top 12 candidates for O(1) snappy performance across all 348 palettes
                val candidates = slotCandidates[slotIdx].take(12)
                for (candidate in candidates) {
                    val catKey = candidate.category.trim().lowercase()
                    if (candidate.item.id in usedItemIds || catKey in usedCategories) continue

                    usedItemIds.add(candidate.item.id)
                    usedCategories.add(catKey)
                    currentAssignment[slotIdx] = candidate

                    search(depth + 1, usedItemIds, usedCategories, runningSum + candidate.deltaE)

                    currentAssignment[slotIdx] = null
                    usedCategories.remove(catKey)
                    usedItemIds.remove(candidate.item.id)
                }
            }

            search(0, mutableSetOf(), mutableSetOf(), 0.0)

            val resolved = bestAssignment
            if (resolved != null && resolved.size == paletteColors.size) {
                val orderedPieces = resolved.sortedWith(
                    compareBy<MatchedCategoryPiece> { piece ->
                        val idx = CATEGORY_DISPLAY_ORDER.indexOfFirst {
                            it.equals(piece.category, ignoreCase = true)
                        }
                        if (idx >= 0) idx else Int.MAX_VALUE
                    }.thenBy { it.category.lowercase() }
                )
                results.add(
                    RecreatablePaletteMatch(
                        combination = combo,
                        matchedPieces = orderedPieces,
                        averageDeltaE = bestTotalDeltaE / paletteColors.size
                    )
                )
            }
        }

        // Present recreatable palettes in structured numeric order (#1, #2, #3, ...)
        return results.sortedBy { it.combination.id }
    }
}
