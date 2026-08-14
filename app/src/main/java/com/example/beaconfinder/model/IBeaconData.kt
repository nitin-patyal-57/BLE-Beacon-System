package com.example.beaconfinder.model

/** Fields extracted from a standard Apple iBeacon manufacturer-data payload. */
data class IBeaconData(
    val uuid: String,
    val major: Int,
    val minor: Int,
    val measuredPower: Int
)
