package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * User-composed 2-to-4 swatch palette stored locally in Room alongside the
 * 348 historical Sanzo Wada combinations.
 */
@Entity(tableName = "custom_palettes")
data class CustomPalette(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val colorsCsv: String,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun colorList(): List<String> = colorsCsv
        .split(",")
        .map { it.trim().uppercase() }
        .filter { it.isNotBlank() }

    fun toWadaCombination(): WadaCombination = WadaCombination(
        id = CUSTOM_PALETTE_ID_OFFSET + id,
        name = name,
        colors = colorList(),
        part = CUSTOM_PALETTE_PART,
        description = notes.ifBlank { "Custom user-composed palette" }
    )

    companion object {
        const val CUSTOM_PALETTE_ID_OFFSET = 10_000
        const val CUSTOM_PALETTE_PART = 4

        fun isCustomCombination(combo: WadaCombination): Boolean =
            combo.id > CUSTOM_PALETTE_ID_OFFSET || combo.part == CUSTOM_PALETTE_PART

        fun rawEntityIdFromComboId(combinationId: Int): Int? =
            if (combinationId > CUSTOM_PALETTE_ID_OFFSET) combinationId - CUSTOM_PALETTE_ID_OFFSET else null
    }
}
