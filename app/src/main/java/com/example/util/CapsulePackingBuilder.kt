package com.example.util

import com.example.data.ClothingItem
import com.example.data.PackingListItem
import com.example.data.WadaCombination
import com.example.data.WardrobeSeason

data class CapsuleDayOutfit(
    val dayNumber: Int,
    val combination: WadaCombination,
    val items: List<ClothingItem>,
    val harmonyScore: Int
)

data class CapsulePackingPlan(
    val days: Int,
    val selectedItems: List<ClothingItem>,
    val dailyOutfits: List<CapsuleDayOutfit>,
    val distinctOutfitCount: Int
) {
    fun toPackingListItems(tripId: Int, wadaColors: List<com.example.data.WadaColor> = emptyList()): List<PackingListItem> {
        return selectedItems.map { item ->
            val label = item.wadaColorName.ifBlank {
                WadaColorRegistry.findClosestTraditionalColor(item.hexColor, wadaColors).wadaName
            }
            PackingListItem(
                tripId = tripId,
                clothingItemId = item.id,
                category = item.category,
                label = "${item.category} • $label",
                hexColor = item.hexColor,
                isPacked = false
            )
        }
    }
}

/**
 * Deterministic combinatorial capsule packing builder.
 * Selects a compact set of clean garments (e.g., 2-3 bottoms, 3-4 tops, 1-2 shoes, 1 accessory)
 * maximizing the number of distinct high-harmony outfits for a 3-7 day trip.
 */
object CapsulePackingBuilder {

    fun buildTripCapsule(
        clothes: List<ClothingItem>,
        combinations: List<WadaCombination>,
        days: Int,
        activeSeason: WardrobeSeason = WardrobeSeason.ALL,
        targetPalette: WadaCombination? = null
    ): CapsulePackingPlan {
        val clampedDays = days.coerceIn(3, 7)
        val eligible = WardrobeSeason.filterEligibleForStyling(
            clothes = clothes,
            activeSeason = activeSeason,
            skipLaundry = true
        )
        if (eligible.isEmpty() || combinations.isEmpty()) {
            return CapsulePackingPlan(
                days = clampedDays,
                selectedItems = emptyList(),
                dailyOutfits = emptyList(),
                distinctOutfitCount = 0
            )
        }

        // Target capsule quota per category scaled to trip length
        val topsQuota = if (clampedDays <= 4) 3 else 4
        val bottomsQuota = if (clampedDays <= 4) 2 else 3
        val shoesQuota = if (clampedDays <= 5) 1 else 2
        val accessoriesQuota = 1

        val tops = eligible.filter { it.category.equals("Tops", ignoreCase = true) }
        val bottoms = eligible.filter { it.category.equals("Bottoms", ignoreCase = true) }
        val shoes = eligible.filter { it.category.equals("Shoes", ignoreCase = true) }
        val accessories = eligible.filter { it.category.equals("Accessories", ignoreCase = true) }
        val otherCategories = eligible.filter { item ->
            listOf("Tops", "Bottoms", "Shoes", "Accessories").none {
                it.equals(item.category, ignoreCase = true)
            }
        }

        // Score every garment by how strongly it pairs with the target palette (if chosen)
        // and how many Wada combinations + other closet categories harmonize with it.
        val anchorPalettes = if (targetPalette != null) {
            listOf(targetPalette)
        } else {
            combinations
        }

        fun garmentVersatilityScore(item: ClothingItem): Double {
            val paletteAffinity = anchorPalettes.minOfOrNull { combo ->
                combo.colors.minOfOrNull { ColorMatcher.calculateDeltaEFromHex(item.hexColor, it) } ?: 999.0
            } ?: 999.0

            val harmonizedPartners = eligible.count { other ->
                other.id != item.id &&
                    !other.category.equals(item.category, ignoreCase = true) &&
                    anchorPalettes.any { combo ->
                        combo.colors.any { ColorMatcher.calculateDeltaEFromHex(item.hexColor, it) <= 28.0 } &&
                            combo.colors.any { ColorMatcher.calculateDeltaEFromHex(other.hexColor, it) <= 28.0 }
                    }
            }

            // Mild nudge toward less-recently-worn clean pieces when versatility ties
            val stalenessBonus = (10 - item.wearCount.coerceAtMost(10)) * 0.25
            return (harmonizedPartners * 4.0) - (paletteAffinity * 0.35) + stalenessBonus
        }

        val chosenTops = pickDiverseTop(tops, topsQuota, ::garmentVersatilityScore)
        val chosenBottoms = pickDiverseTop(bottoms, bottomsQuota, ::garmentVersatilityScore)
        val chosenShoes = pickDiverseTop(shoes, shoesQuota, ::garmentVersatilityScore)
        val chosenAccessories = pickDiverseTop(accessories, accessoriesQuota, ::garmentVersatilityScore)
        val chosenOthers = pickDiverseTop(otherCategories, 1, ::garmentVersatilityScore)

        val capsule = (chosenTops + chosenBottoms + chosenShoes + chosenAccessories + chosenOthers)
            .distinctBy { it.id }

        // Build all distinct high-harmony outfits realizable from the selected capsule
        val generatedOutfits = mutableListOf<CapsuleDayOutfit>()
        val seenSignatures = mutableSetOf<String>()

        val topPool = chosenTops.ifEmpty { listOf<ClothingItem?>(null) }
        val bottomPool = chosenBottoms.ifEmpty { listOf<ClothingItem?>(null) }
        val shoePool = chosenShoes.ifEmpty { listOf<ClothingItem?>(null) }
        val accPool = chosenAccessories.ifEmpty { listOf<ClothingItem?>(null) }

        val candidateBundles = mutableListOf<Triple<List<ClothingItem>, WadaCombination, Int>>()
        for (t in topPool) {
            for (b in bottomPool) {
                for (s in shoePool) {
                    for (a in accPool) {
                        val pieces = listOfNotNull(t, b, s, a)
                        if (pieces.isEmpty()) continue
                        val sig = pieces.map { it.id }.sorted().joinToString("-")
                        if (!seenSignatures.add(sig)) continue

                        val bestCombo = if (targetPalette != null) {
                            targetPalette
                        } else {
                            scoreBestComboForPieces(pieces, combinations)
                        }
                        val avgDelta = averageDeltaToPalette(pieces, bestCombo)
                        val score = (100.0 - (avgDelta * 1.45)).toInt().coerceIn(45, 99)
                        candidateBundles.add(Triple(pieces, bestCombo, score))
                    }
                }
            }
        }

        candidateBundles.sortWith(
            compareByDescending<Triple<List<ClothingItem>, WadaCombination, Int>> { it.third }
                .thenByDescending { it.first.size }
        )

        val dayOutfits = candidateBundles.take(clampedDays).mapIndexed { idx, (pieces, combo, score) ->
            CapsuleDayOutfit(
                dayNumber = idx + 1,
                combination = combo,
                items = pieces,
                harmonyScore = score
            )
        }
        generatedOutfits.addAll(dayOutfits)

        return CapsulePackingPlan(
            days = clampedDays,
            selectedItems = capsule,
            dailyOutfits = generatedOutfits,
            distinctOutfitCount = candidateBundles.count { it.third >= 65 }.coerceAtLeast(generatedOutfits.size)
        )
    }

    private fun pickDiverseTop(
        pool: List<ClothingItem>,
        quota: Int,
        scorer: (ClothingItem) -> Double
    ): List<ClothingItem> {
        if (pool.size <= quota) return pool.sortedByDescending(scorer)
        val remaining = pool.toMutableList()
        val chosen = mutableListOf<ClothingItem>()

        while (chosen.size < quota && remaining.isNotEmpty()) {
            val next = remaining.maxByOrNull { candidate ->
                val baseScore = scorer(candidate)
                // Reward chromatic diversity across already picked items in same category
                val diversityBonus = if (chosen.isEmpty()) {
                    0.0
                } else {
                    val minSep = chosen.minOf {
                        ColorMatcher.calculateDeltaEFromHex(candidate.hexColor, it.hexColor)
                    }
                    minSep.coerceAtMost(40.0) * 0.15
                }
                baseScore + diversityBonus
            } ?: break
            chosen.add(next)
            remaining.remove(next)
        }
        return chosen
    }

    private fun scoreBestComboForPieces(
        pieces: List<ClothingItem>,
        combinations: List<WadaCombination>
    ): WadaCombination {
        return combinations.minByOrNull { combo ->
            averageDeltaToPalette(pieces, combo)
        } ?: combinations.first()
    }

    private fun averageDeltaToPalette(
        pieces: List<ClothingItem>,
        combo: WadaCombination
    ): Double {
        if (pieces.isEmpty() || combo.colors.isEmpty()) return 50.0
        return pieces.sumOf { piece ->
            combo.colors.minOf { ColorMatcher.calculateDeltaEFromHex(piece.hexColor, it) }
        } / pieces.size
    }
}
