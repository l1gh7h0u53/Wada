package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoritePaletteDao {
    @Query("SELECT * FROM favorite_palettes ORDER BY createdAtMillis DESC, combinationId ASC")
    fun observeFavoritePalettes(): Flow<List<FavoritePalette>>

    @Query("SELECT combinationId FROM favorite_palettes ORDER BY createdAtMillis DESC, combinationId ASC")
    suspend fun getFavoriteIdsOnce(): List<Int>

    @Query("SELECT * FROM favorite_palettes ORDER BY createdAtMillis DESC, combinationId ASC")
    suspend fun getFavoriteRecordsOnce(): List<FavoritePalette>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_palettes WHERE combinationId = :combinationId)")
    suspend fun isFavorite(combinationId: Int): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoritePalette)

    @Query("DELETE FROM favorite_palettes WHERE combinationId = :combinationId")
    suspend fun deleteFavoriteById(combinationId: Int)

    @Query("DELETE FROM favorite_palettes")
    suspend fun clearFavorites()
}
