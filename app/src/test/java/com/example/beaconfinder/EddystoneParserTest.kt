package com.example.beaconfinder

import com.example.beaconfinder.bluetooth.EddystoneParser
import com.example.beaconfinder.model.AdvertisementData
import com.example.beaconfinder.model.EddystoneData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EddystoneParserTest {

    private val eddystoneUuid = "0000feaa-0000-1000-8000-00805f9b34fb"

    private fun advertisementWithServiceData(payload: ByteArray): AdvertisementData =
        AdvertisementData(
            deviceName = null, flags = null, txPowerLevel = null,
            manufacturerData = emptyMap(),
            serviceData = mapOf(eddystoneUuid to payload),
            serviceUuids = listOf(eddystoneUuid),
            rawBytes = ByteArray(0)
        )

    @Test
    fun `parses a UID frame`() {
        val namespace = ByteArray(10) { it.toByte() }
        val instance = ByteArray(6) { (it + 1).toByte() }
        val payload = byteArrayOf(0x00, -20) + namespace + instance

        val result = EddystoneParser.parse(advertisementWithServiceData(payload))

        assertTrue(result is EddystoneData.Uid)
        val uid = result as EddystoneData.Uid
        assertEquals(-20, uid.txPower)
        assertEquals(20, uid.namespace.length)
        assertEquals(12, uid.instance.length)
    }

    @Test
    fun `parses a URL frame with the https colon slash slash www dot scheme`() {
        // scheme 1 = "https://www.", then literal "example", suffix 0x07 = ".com"
        val payload = byteArrayOf(0x10, -20, 0x01) + "example".toByteArray() + byteArrayOf(0x07)
        val result = EddystoneParser.parse(advertisementWithServiceData(payload))

        assertTrue(result is EddystoneData.Url)
        assertEquals("https://www.example.com", (result as EddystoneData.Url).url)
    }

    @Test
    fun `parses a TLM frame`() {
        // frameType, version, battery(2), temp(2), pduCount(4), timeSinceBoot(4)
        val payload = byteArrayOf(
            0x20, 0x00,
            0x0C, 0x1C, // battery = 3100 mV
            0x16, 0x80.toByte(), // temperature = 22.5 C
            0x00, 0x00, 0x00, 0x05, // 5 PDUs
            0x00, 0x00, 0x00, 0x64 // 100 -> 10.0s
        )
        val result = EddystoneParser.parse(advertisementWithServiceData(payload))

        assertTrue(result is EddystoneData.Tlm)
        val tlm = result as EddystoneData.Tlm
        assertEquals(3100, tlm.batteryMillivolts)
        assertEquals(5L, tlm.advertisingPduCount)
        assertEquals(10L, tlm.timeSinceBootSeconds)
    }

    @Test
    fun `returns null for an unrecognized frame type`() {
        val payload = byteArrayOf(0x30, 0x00, 0x01, 0x02)
        assertNull(EddystoneParser.parse(advertisementWithServiceData(payload)))
    }

    @Test
    fun `returns null when the Eddystone service data is absent`() {
        val advertisement = AdvertisementData(
            deviceName = null, flags = null, txPowerLevel = null,
            manufacturerData = emptyMap(), serviceData = emptyMap(),
            serviceUuids = emptyList(), rawBytes = ByteArray(0)
        )
        assertNull(EddystoneParser.parse(advertisement))
    }
}
