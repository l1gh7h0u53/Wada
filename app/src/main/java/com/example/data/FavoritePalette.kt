package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Persisted local bookmark for a user's favorite Sanzo Wada palette combination.
 * Stored in SQLite Room so bookmarked palettes survive app restarts offline and
 * are ordered with most recently bookmarked combinations first.
 */
@Entity(tableName = "favorite_palettes")
data class FavoritePalette(
    @PrimaryKey val combinationId: Int,
    val createdAtMillis: Long = System.currentTimeMillis()
)
