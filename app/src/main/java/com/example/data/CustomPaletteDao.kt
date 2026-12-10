package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomPaletteDao {
    @Query("SELECT * FROM custom_palettes ORDER BY createdAtMillis DESC, id DESC")
    fun observeCustomPalettes(): Flow<List<CustomPalette>>

    @Query("SELECT * FROM custom_palettes ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getCustomPalettesOnce(): List<CustomPalette>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomPalette(palette: CustomPalette): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllCustomPalettes(palettes: List<CustomPalette>): List<Long>

    @Query("DELETE FROM custom_palettes WHERE id = :id")
    suspend fun deleteCustomPaletteById(id: Int)

    @Query("DELETE FROM custom_palettes")
    suspend fun deleteAllCustomPalettes()
}
