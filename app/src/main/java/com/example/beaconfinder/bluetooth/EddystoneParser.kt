package com.example.beaconfinder.bluetooth

import com.example.beaconfinder.model.AdvertisementData
import com.example.beaconfinder.model.EddystoneData
import com.example.beaconfinder.utils.ByteUtils

private const val EDDYSTONE_SERVICE_UUID = "0000feaa-0000-1000-8000-00805f9b34fb"

private const val FRAME_UID: Byte = 0x00
private const val FRAME_URL: Byte = 0x10
private const val FRAME_TLM: Byte = 0x20

private val URL_SCHEMES = arrayOf("http://www.", "https://www.", "http://", "https://")

// Per the Eddystone-URL spec: bytes 0x00-0x0D expand to a common suffix instead
// of being treated as a literal character.
private val URL_SUFFIXES = arrayOf(
    ".com/", ".org/", ".edu/", ".net/", ".info/", ".biz/", ".gov/",
    ".com", ".org", ".edu", ".net", ".info", ".biz", ".gov"
)

/**
 * Recognizes Eddystone-UID, Eddystone-URL and Eddystone-TLM frames from the
 * Eddystone service UUID's (0xFEAA) service data. Never guesses at a frame
 * type it doesn't recognize - unknown frames simply return `null` and stay
 * debug-only.
 */
object EddystoneParser {

    fun parse(advertisement: AdvertisementData): EddystoneData? {
        val payload = advertisement.serviceData[EDDYSTONE_SERVICE_UUID] ?: return null
        if (payload.isEmpty()) return null

        return try {
            when (payload[0]) {
                FRAME_UID -> parseUid(payload)
                FRAME_URL -> parseUrl(payload)
                FRAME_TLM -> parseTlm(payload)
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseUid(payload: ByteArray): EddystoneData.Uid? {
        if (payload.size < 18) return null
        val txPower = ByteUtils.readInt8(payload, 1)
        val namespace = ByteUtils.toHexCompact(payload.copyOfRange(2, 12))
        val instance = ByteUtils.toHexCompact(payload.copyOfRange(12, 18))
        return EddystoneData.Uid(namespace = namespace, instance = instance, txPower = txPower)
    }

    private fun parseUrl(payload: ByteArray): EddystoneData.Url? {
        if (payload.size < 3) return null
        val txPower = ByteUtils.readInt8(payload, 1)
        val schemeIndex = payload[2].toInt() and 0xFF
        if (schemeIndex >= URL_SCHEMES.size) return null

        val sb = StringBuilder(URL_SCHEMES[schemeIndex])
        for (i in 3 until payload.size) {
            val b = payload[i].toInt() and 0xFF
            when {
                b < URL_SUFFIXES.size -> sb.append(URL_SUFFIXES[b])
                b in 0x20..0x7E -> sb.append(b.toChar())
                // Anything else is outside the printable-ASCII range the spec
                // allows here; skip it rather than corrupt the URL.
            }
        }
        return EddystoneData.Url(url = sb.toString(), txPower = txPower)
    }

    private fun parseTlm(payload: ByteArray): EddystoneData.Tlm? {
        if (payload.size < 14) return null
        val batteryMv = ByteUtils.readUInt16BE(payload, 2)
        val tempInt = payload[4].toInt() // signed integer part
        val tempFrac = payload[5].toInt() and 0xFF
        val temperature = tempInt + (tempFrac / 256f)
        val pduCount = readUInt32BE(payload, 6)
        val timeSinceBoot = readUInt32BE(payload, 10) / 10L // 0.1s resolution -> seconds
        return EddystoneData.Tlm(
            batteryMillivolts = batteryMv,
            temperatureCelsius = temperature,
            advertisingPduCount = pduCount,
            timeSinceBootSeconds = timeSinceBoot
        )
    }

    private fun readUInt32BE(bytes: ByteArray, offset: Int): Long {
        var result = 0L
        for (i in 0 until 4) {
            result = (result shl 8) or (bytes[offset + i].toLong() and 0xFF)
        }
        return result
    }
}
