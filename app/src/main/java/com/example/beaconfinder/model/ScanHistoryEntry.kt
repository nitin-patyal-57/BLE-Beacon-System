package com.example.beaconfinder.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanHistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val beaconName: String,
    val beaconType: BeaconType,
    val rssi: Int,
    val uuid: String? = null,
    val major: Int? = null,
    val minor: Int? = null
)
