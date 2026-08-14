package com.example.beaconfinder.model

/**
 * A recognized beacon advertisement. Only advertisements that pass
 * `IBeaconParser` or `EddystoneParser` ever become a [Beacon] - everything
 * else stays an unrecognized [BleDevice] and is only ever visible in Debug.
 */
sealed class Beacon {
    abstract val address: String
    abstract val deviceName: String?
    abstract val rssi: Int
    abstract val lastSeenMillis: Long
    abstract val advertisement: AdvertisementData

    /** Stable key used to match this live sighting against a [SavedBeacon]. */
    abstract val identityKey: String

    data class IBeacon(
        override val address: String,
        override val deviceName: String?,
        override val rssi: Int,
        override val lastSeenMillis: Long,
        override val advertisement: AdvertisementData,
        val data: IBeaconData
    ) : Beacon() {
        override val identityKey: String
            get() = "ibeacon:${data.uuid}:${data.major}:${data.minor}"
    }

    data class Eddystone(
        override val address: String,
        override val deviceName: String?,
        override val rssi: Int,
        override val lastSeenMillis: Long,
        override val advertisement: AdvertisementData,
        val data: EddystoneData
    ) : Beacon() {
        override val identityKey: String
            get() = when (data) {
                is EddystoneData.Uid -> "eddystone-uid:${data.namespace}:${data.instance}"
                is EddystoneData.Url -> "eddystone-url:${data.url}"
                is EddystoneData.Tlm -> "eddystone-tlm:$address"
            }
    }
}

enum class BeaconType {
    IBEACON,
    EDDYSTONE_UID,
    EDDYSTONE_URL,
    EDDYSTONE_TLM
}

val Beacon.type: BeaconType
    get() = when (this) {
        is Beacon.IBeacon -> BeaconType.IBEACON
        is Beacon.Eddystone -> when (data) {
            is EddystoneData.Uid -> BeaconType.EDDYSTONE_UID
            is EddystoneData.Url -> BeaconType.EDDYSTONE_URL
            is EddystoneData.Tlm -> BeaconType.EDDYSTONE_TLM
        }
    }
