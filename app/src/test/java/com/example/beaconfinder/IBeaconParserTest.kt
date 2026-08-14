package com.example.beaconfinder

import com.example.beaconfinder.bluetooth.IBeaconParser
import com.example.beaconfinder.model.AdvertisementData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.nio.ByteBuffer
import java.util.UUID

class IBeaconParserTest {

    private fun advertisementWithManufacturerPayload(payload: ByteArray): AdvertisementData =
        AdvertisementData(
            deviceName = null,
            flags = null,
            txPowerLevel = null,
            manufacturerData = mapOf(0x004C to payload),
            serviceData = emptyMap(),
            serviceUuids = emptyList(),
            rawBytes = ByteArray(0)
        )

    private fun validIBeaconPayload(
        uuid: UUID = UUID.fromString("E2C56DB5-DFFB-48D2-B060-D0F5A71096E0"),
        major: Int = 1,
        minor: Int = 1,
        measuredPower: Int = -59
    ): ByteArray {
        val buffer = ByteArray(23)
        buffer[0] = 0x02
        buffer[1] = 0x15
        val bb = ByteBuffer.wrap(buffer, 2, 16)
        bb.putLong(uuid.mostSignificantBits)
        bb.putLong(uuid.leastSignificantBits)
        buffer[18] = (major shr 8).toByte()
        buffer[19] = major.toByte()
        buffer[20] = (minor shr 8).toByte()
        buffer[21] = minor.toByte()
        buffer[22] = measuredPower.toByte()
        return buffer
    }

    @Test
    fun `parses a valid iBeacon payload`() {
        val advertisement = advertisementWithManufacturerPayload(validIBeaconPayload())
        val result = IBeaconParser.parse(advertisement)

        assertEquals("E2C56DB5-DFFB-48D2-B060-D0F5A71096E0", result?.uuid)
        assertEquals(1, result?.major)
        assertEquals(1, result?.minor)
        assertEquals(-59, result?.measuredPower)
    }

    @Test
    fun `rejects manufacturer data from a non-Apple company id`() {
        val advertisement = AdvertisementData(
            deviceName = null, flags = null, txPowerLevel = null,
            manufacturerData = mapOf(0x0059 to validIBeaconPayload()),
            serviceData = emptyMap(), serviceUuids = emptyList(), rawBytes = ByteArray(0)
        )
        assertNull(IBeaconParser.parse(advertisement))
    }

    @Test
    fun `rejects a payload with the wrong iBeacon type byte`() {
        val payload = validIBeaconPayload()
        payload[0] = 0x01
        assertNull(IBeaconParser.parse(advertisementWithManufacturerPayload(payload)))
    }

    @Test
    fun `rejects a payload that is too short`() {
        val payload = validIBeaconPayload().copyOfRange(0, 10)
        assertNull(IBeaconParser.parse(advertisementWithManufacturerPayload(payload)))
    }

    @Test
    fun `returns null when there is no manufacturer data at all`() {
        val advertisement = AdvertisementData(
            deviceName = null, flags = null, txPowerLevel = null,
            manufacturerData = emptyMap(), serviceData = emptyMap(),
            serviceUuids = emptyList(), rawBytes = ByteArray(0)
        )
        assertNull(IBeaconParser.parse(advertisement))
    }
}
