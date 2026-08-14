package com.example.beaconfinder.utils

import java.util.UUID

object ByteUtils {

    fun toHex(bytes: ByteArray): String =
        bytes.joinToString(" ") { "%02X".format(it) }

    fun toHexCompact(bytes: ByteArray): String =
        bytes.joinToString("") { "%02X".format(it) }

    /** Reads a big-endian unsigned 16-bit value at [offset]. */
    fun readUInt16BE(bytes: ByteArray, offset: Int): Int {
        require(offset + 1 < bytes.size) { "Not enough bytes to read UInt16 at offset $offset" }
        return ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
    }

    /** Reads a signed 8-bit value at [offset] (e.g. calibrated TX power). */
    fun readInt8(bytes: ByteArray, offset: Int): Int {
        require(offset < bytes.size) { "Not enough bytes to read Int8 at offset $offset" }
        return bytes[offset].toInt()
    }

    /** Parses 16 big-endian bytes at [offset] into a standard dashed UUID string. */
    fun uuidFromBytes(bytes: ByteArray, offset: Int): String {
        require(offset + 16 <= bytes.size) { "Not enough bytes to read a 128-bit UUID at offset $offset" }
        var msb = 0L
        for (i in 0 until 8) msb = (msb shl 8) or (bytes[offset + i].toLong() and 0xFF)
        var lsb = 0L
        for (i in 8 until 16) lsb = (lsb shl 8) or (bytes[offset + i].toLong() and 0xFF)
        return UUID(msb, lsb).toString().uppercase()
    }
}
