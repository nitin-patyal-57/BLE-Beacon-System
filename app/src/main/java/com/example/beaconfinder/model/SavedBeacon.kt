package com.example.beaconfinder.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_beacons")
data class SavedBeacon(
    @PrimaryKey val id: String,
    val name: String,
    val type: BeaconType,
    val uuid: String? = null,
    val major: Int? = null,
    val minor: Int? = null,
    val namespace: String? = null,
    val instance: String? = null,
    val url: String? = null,
    /** Only set for Eddystone-TLM saves, which carry no other stable identity. */
    val deviceAddress: String? = null,
    val manufacturerDataHex: String? = null,
    val createdAt: Long
) {
    /** Matches this saved beacon's configured identity against a live [Beacon] sighting. */
    val identityKey: String
        get() = when (type) {
            BeaconType.IBEACON -> "ibeacon:$uuid:$major:$minor"
            BeaconType.EDDYSTONE_UID -> "eddystone-uid:$namespace:$instance"
            BeaconType.EDDYSTONE_URL -> "eddystone-url:$url"
            BeaconType.EDDYSTONE_TLM -> "eddystone-tlm:$deviceAddress"
        }
}
