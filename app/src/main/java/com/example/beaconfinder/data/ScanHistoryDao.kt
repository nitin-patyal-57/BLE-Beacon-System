package com.example.beaconfinder.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.beaconfinder.model.ScanHistoryEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanHistoryDao {

    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC LIMIT 500")
    fun observeRecent(): Flow<List<ScanHistoryEntry>>

    @Insert
    suspend fun insert(entry: ScanHistoryEntry)

    @Query("DELETE FROM scan_history")
    suspend fun clear()
}
