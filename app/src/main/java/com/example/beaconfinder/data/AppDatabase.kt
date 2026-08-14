package com.example.beaconfinder.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.beaconfinder.model.SavedBeacon
import com.example.beaconfinder.model.ScanHistoryEntry

@Database(
    entities = [SavedBeacon::class, ScanHistoryEntry::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun savedBeaconDao(): SavedBeaconDao
    abstract fun scanHistoryDao(): ScanHistoryDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "beacon_finder.db"
                ).build().also { instance = it }
            }
    }
}
