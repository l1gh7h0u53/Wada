package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PackingTripDao {
    @Query("SELECT * FROM packing_trips ORDER BY createdAtMillis DESC, id DESC")
    fun observeTrips(): Flow<List<PackingTrip>>

    @Query("SELECT * FROM packing_trips ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getTripsOnce(): List<PackingTrip>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrip(trip: PackingTrip): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllTrips(trips: List<PackingTrip>): List<Long>

    @Query("DELETE FROM packing_trips WHERE id = :tripId")
    suspend fun deleteTripById(tripId: Int)

    @Query("DELETE FROM packing_trips")
    suspend fun deleteAllTrips()

    @Query("SELECT * FROM packing_list_items ORDER BY id ASC")
    fun observeAllPackingItems(): Flow<List<PackingListItem>>

    @Query("SELECT * FROM packing_list_items WHERE tripId = :tripId ORDER BY id ASC")
    fun observeItemsForTrip(tripId: Int): Flow<List<PackingListItem>>

    @Query("SELECT * FROM packing_list_items ORDER BY id ASC")
    suspend fun getAllPackingItemsOnce(): List<PackingListItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPackingItems(items: List<PackingListItem>): List<Long>

    @Query("UPDATE packing_list_items SET isPacked = :isPacked WHERE id = :itemId")
    suspend fun updateItemPacked(itemId: Int, isPacked: Boolean)

    @Query("DELETE FROM packing_list_items WHERE tripId = :tripId")
    suspend fun deleteItemsForTrip(tripId: Int)

    @Query("DELETE FROM packing_list_items")
    suspend fun deleteAllPackingItems()
}
