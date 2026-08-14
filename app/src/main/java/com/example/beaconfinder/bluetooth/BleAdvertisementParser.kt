package com.example.beaconfinder.bluetooth

import android.bluetooth.le.ScanRecord
import android.os.ParcelUuid
import com.example.beaconfinder.model.AdvertisementData

/**
 * Converts Android's already-parsed [ScanRecord] into our own
 * [AdvertisementData] model. We lean on the platform parser for the
 * structural AD-type decoding (manufacturer data, service data, service
 * UUIDs) rather than re-implementing it by hand, which is both more robust
 * and far less likely to mis-parse a malformed packet. The full raw byte
 * dump is still preserved separately for the Debug screen.
 */
object BleAdvertisementParser {

    fun parse(scanRecord: ScanRecord?): AdvertisementData {
        if (scanRecord == null) {
            return AdvertisementData(
                deviceName = null,
                flags = null,
                txPowerLevel = null,
                manufacturerData = emptyMap(),
                serviceData = emptyMap(),
                serviceUuids = emptyList(),
                rawBytes = ByteArray(0)
            )
        }

        val manufacturerData = mutableMapOf<Int, ByteArray>()
        try {
            val msd = scanRecord.manufacturerSpecificData
            for (i in 0 until msd.size()) {
                val companyId = msd.keyAt(i)
                val bytes = msd.valueAt(i)
                if (bytes != null) manufacturerData[companyId] = bytes
            }
        } catch (_: Exception) {
            // Malformed manufacturer-data section - ignore, never crash.
        }

        val serviceData = mutableMapOf<String, ByteArray>()
        try {
            scanRecord.serviceData?.forEach { (parcelUuid: ParcelUuid, bytes: ByteArray?) ->
                if (bytes != null) {
                    serviceData[parcelUuid.uuid.toString().lowercase()] = bytes
                }
            }
        } catch (_: Exception) {
            // Ignore malformed service data.
        }

        val serviceUuids = try {
            scanRecord.serviceUuids?.map { it.uuid.toString().lowercase() } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }

        val flags = try {
            val f = scanRecord.advertiseFlags
            if (f == -1) null else f
        } catch (_: Exception) {
            null
        }

        val txPower = try {
            val t = scanRecord.txPowerLevel
            if (t == Int.MIN_VALUE) null else t
        } catch (_: Exception) {
            null
        }

        return AdvertisementData(
            deviceName = scanRecord.deviceName,
            flags = flags,
            txPowerLevel = txPower,
            manufacturerData = manufacturerData,
            serviceData = serviceData,
            serviceUuids = serviceUuids,
            rawBytes = try { scanRecord.bytes ?: ByteArray(0) } catch (_: Exception) { ByteArray(0) }
        )
    }
}
