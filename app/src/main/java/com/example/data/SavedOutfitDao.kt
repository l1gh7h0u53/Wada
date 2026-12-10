package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedOutfitDao {
    @Query("SELECT * FROM saved_outfits ORDER BY createdAtMillis DESC, id DESC")
    fun observeSavedOutfits(): Flow<List<SavedOutfit>>

    @Query("SELECT * FROM saved_outfits ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getSavedOutfitsOnce(): List<SavedOutfit>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedOutfit(outfit: SavedOutfit): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSavedOutfits(outfits: List<SavedOutfit>): List<Long>

    @Query("DELETE FROM saved_outfits WHERE id = :id")
    suspend fun deleteSavedOutfitById(id: Int)

    @Query("DELETE FROM saved_outfits")
    suspend fun deleteAllSavedOutfits()

    @Query("UPDATE saved_outfits SET wearCount = wearCount + 1, lastWornAtMillis = :wornAtMillis WHERE id = :id")
    suspend fun incrementOutfitWear(id: Int, wornAtMillis: Long)

    @Query("SELECT * FROM wear_log_entries ORDER BY wornAtMillis DESC, id DESC")
    fun observeWearLog(): Flow<List<WearLogEntry>>

    @Query("SELECT * FROM wear_log_entries ORDER BY wornAtMillis DESC, id DESC")
    suspend fun getWearLogOnce(): List<WearLogEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWearLogEntry(entry: WearLogEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllWearLogEntries(entries: List<WearLogEntry>): List<Long>

    @Query("DELETE FROM wear_log_entries")
    suspend fun deleteAllWearLogEntries()
}
