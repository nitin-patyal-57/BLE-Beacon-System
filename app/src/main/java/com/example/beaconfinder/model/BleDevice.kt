package com.example.beaconfinder.model

/**
 * Every BLE advertisement seen while scanning, recognized or not. Used only
 * by the Debug screen - the main Beacon Finder screen only ever shows [Beacon]s.
 */
data class BleDevice(
    val address: String,
    val deviceName: String?,
    val rssi: Int,
    val lastSeenMillis: Long,
    val advertisement: AdvertisementData,
    val detectedType: DetectedType
)

enum class DetectedType {
    IBEACON,
    EDDYSTONE,
    UNKNOWN
}
