package com.example.beaconfinder.utils

enum class Proximity {
    OUT_OF_RANGE,
    FAR,
    NEAR,
    VERY_NEAR
}

data class ProximityThresholds(
    val veryNearRssi: Int = -55,
    val nearRssi: Int = -70,
    val farRssi: Int = -85
)

object ProximityUtils {

    /**
     * Classifies a *filtered* RSSI reading. This never calculates a physical
     * distance - RSSI is only ever treated as a coarse proximity indicator.
     * Does not consider timeouts - see [BeaconStateMachine] for that.
     */
    fun classify(filteredRssi: Int, thresholds: ProximityThresholds): Proximity = when {
        filteredRssi >= thresholds.veryNearRssi -> Proximity.VERY_NEAR
        filteredRssi >= thresholds.nearRssi -> Proximity.NEAR
        filteredRssi >= thresholds.farRssi -> Proximity.FAR
        else -> Proximity.OUT_OF_RANGE
    }

    fun label(proximity: Proximity): String = when (proximity) {
        Proximity.VERY_NEAR -> "VERY NEAR"
        Proximity.NEAR -> "NEAR"
        Proximity.FAR -> "FAR"
        Proximity.OUT_OF_RANGE -> "OUT OF RANGE"
    }
}
