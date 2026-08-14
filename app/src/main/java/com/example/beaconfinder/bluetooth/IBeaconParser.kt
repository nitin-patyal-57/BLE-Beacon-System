package com.example.beaconfinder.bluetooth

import com.example.beaconfinder.model.AdvertisementData
import com.example.beaconfinder.model.IBeaconData
import com.example.beaconfinder.utils.ByteUtils

private const val APPLE_COMPANY_ID = 0x004C
private const val IBEACON_TYPE: Byte = 0x02
private const val IBEACON_LENGTH: Byte = 0x15 // 21 decimal: 16 (uuid) + 2 (major) + 2 (minor) + 1 (tx power)

/**
 * Recognizes the standard iBeacon layout inside Apple (company ID 0x004C)
 * manufacturer-specific data: `02 15 <16-byte UUID> <major> <minor> <tx power>`.
 *
 * Deliberately never identifies a device as an iBeacon based on its name or
 * simply the presence of *any* manufacturer data - only this exact structure
 * qualifies.
 */
object IBeaconParser {

    fun parse(advertisement: AdvertisementData): IBeaconData? {
        val payload = advertisement.manufacturerData[APPLE_COMPANY_ID] ?: return null
        if (payload.size < 23) return null
        if (payload[0] != IBEACON_TYPE || payload[1] != IBEACON_LENGTH) return null

        return try {
            val uuid = ByteUtils.uuidFromBytes(payload, offset = 2)
            val major = ByteUtils.readUInt16BE(payload, offset = 18)
            val minor = ByteUtils.readUInt16BE(payload, offset = 20)
            val measuredPower = ByteUtils.readInt8(payload, offset = 22)
            IBeaconData(uuid = uuid, major = major, minor = minor, measuredPower = measuredPower)
        } catch (_: Exception) {
            null
        }
    }
}
