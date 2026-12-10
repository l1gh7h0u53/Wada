package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Saved outfit lookbook entry pairing up to 4 closet garments with a Sanzo Wada
 * (or custom) palette ID and offline CIELAB harmony score.
 */
@Entity(tableName = "saved_outfits")
data class SavedOutfit(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val occasion: String,
    val topId: Int? = null,
    val bottomId: Int? = null,
    val shoesId: Int? = null,
    val accessoryId: Int? = null,
    val paletteId: Int,
    val paletteName: String,
    val paletteColorsCsv: String,
    val harmonyScore: Int,
    val wearCount: Int = 0,
    val lastWornAtMillis: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
)

/**
 * Local wear-calendar log entry recorded whenever the user taps "Wore Today"
 * on an active outfit match or a saved lookbook look.
 */
@Entity(tableName = "wear_log_entries")
data class WearLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val wornAtMillis: Long = System.currentTimeMillis(),
    val dateKey: String,
    val savedOutfitId: Int? = null,
    val outfitTitle: String,
    val paletteId: Int? = null,
    val garmentIdsCsv: String,
    val occasion: String = ""
)
