package com.example.beaconfinder.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.beaconfinder.model.SavedBeacon
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedBeaconDao {

    @Query("SELECT * FROM saved_beacons ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SavedBeacon>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(beacon: SavedBeacon)

    @Delete
    suspend fun delete(beacon: SavedBeacon)

    @Query("DELETE FROM saved_beacons WHERE id = :id")
    suspend fun deleteById(id: String)
}
