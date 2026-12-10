package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Offline trip capsule packing plan generated from the clean wardrobe.
 */
@Entity(tableName = "packing_trips")
data class PackingTrip(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val days: Int,
    val seasonTag: String = "",
    val targetPaletteId: Int? = null,
    val estimatedOutfitsCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

/**
 * Individual checkable packing list item linked to a [PackingTrip].
 */
@Entity(tableName = "packing_list_items")
data class PackingListItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val tripId: Int,
    val clothingItemId: Int? = null,
    val category: String,
    val label: String,
    val hexColor: String,
    val isPacked: Boolean = false
)
