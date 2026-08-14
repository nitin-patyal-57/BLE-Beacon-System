package com.example.beaconfinder.model

/** Fields extracted from a Google Eddystone service-data payload. */
sealed class EddystoneData {

    abstract val txPower: Int?

    data class Uid(
        val namespace: String,
        val instance: String,
        override val txPower: Int?
    ) : EddystoneData()

    data class Url(
        val url: String,
        override val txPower: Int?
    ) : EddystoneData()

    data class Tlm(
        val batteryMillivolts: Int,
        val temperatureCelsius: Float,
        val advertisingPduCount: Long,
        val timeSinceBootSeconds: Long,
        override val txPower: Int? = null
    ) : EddystoneData()
}
