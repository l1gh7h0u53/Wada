package com.example.data

/**
 * Seasonal tags supported on garments and as an optional filter across Outfit Matching,
 * Daily Inspiration, Recreatable Palettes, and Trip Packing.
 */
enum class WardrobeSeason(val code: String) {
    ALL("ALL"),
    SPRING("SPRING"),
    SUMMER("SUMMER"),
    AUTUMN("AUTUMN"),
    WINTER("WINTER");

    companion object {
        val selectableSeasons: List<WardrobeSeason> = listOf(SPRING, SUMMER, AUTUMN, WINTER)

        fun fromCode(raw: String?): WardrobeSeason {
            val normalized = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.code == normalized } ?: ALL
        }

        fun parseCsv(csv: String): Set<WardrobeSeason> {
            if (csv.isBlank()) return emptySet()
            return csv.split(",")
                .mapNotNull { token ->
                    val cleaned = token.trim().uppercase()
                    selectableSeasons.firstOrNull { it.code == cleaned }
                }
                .toSet()
        }

        fun toCsv(seasons: Set<WardrobeSeason>): String =
            selectableSeasons
                .filter { it in seasons }
                .joinToString(",") { it.code }

        fun matchesFilter(item: ClothingItem, activeSeason: WardrobeSeason): Boolean {
            if (activeSeason == ALL) return true
            val itemSeasons = parseCsv(item.seasonsCsv)
            // Un-tagged items are treated as all-season versatile pieces unless tagged specifically
            return itemSeasons.isEmpty() || activeSeason in itemSeasons
        }

        /**
         * Filters garments for active styling engines: skips items in laundry by default
         * and applies optional season filter when [activeSeason] != [ALL].
         */
        fun filterEligibleForStyling(
            clothes: List<ClothingItem>,
            activeSeason: WardrobeSeason = ALL,
            skipLaundry: Boolean = true
        ): List<ClothingItem> = clothes.filter { item ->
            (!skipLaundry || !item.inLaundry) && matchesFilter(item, activeSeason)
        }
    }
}
