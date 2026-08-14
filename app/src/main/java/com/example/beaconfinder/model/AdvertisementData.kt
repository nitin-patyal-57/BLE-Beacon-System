package com.example.beaconfinder.model

/**
 * Structured view of a single BLE advertisement, derived from Android's
 * [android.bluetooth.le.ScanRecord]. This is the common input consumed by
 * `IBeaconParser` and `EddystoneParser` - we lean on the platform's own AD
 * structure parsing rather than re-implementing it by hand.
 */
data class AdvertisementData(
    val deviceName: String?,
    val flags: Int?,
    val txPowerLevel: Int?,
    /** Company ID (16-bit) -> raw manufacturer-specific payload bytes (company ID already stripped). */
    val manufacturerData: Map<Int, ByteArray>,
    /** 128-bit service UUID string (lowercase, dashed) -> raw service data payload bytes. */
    val serviceData: Map<String, ByteArray>,
    val serviceUuids: List<String>,
    /** Full raw advertisement + scan response bytes, kept only for the Debug screen. */
    val rawBytes: ByteArray
) {
    val rawHex: String
        get() = rawBytes.joinToString(" ") { "%02X".format(it) }
}
