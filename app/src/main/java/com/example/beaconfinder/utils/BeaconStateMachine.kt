package com.example.beaconfinder.utils

/**
 * Tracks proximity for a single monitored beacon over time, using an
 * [RssiFilter] for smoothing plus simple debounce so a single stray reading
 * near a threshold boundary doesn't flip the state back and forth.
 *
 * The one thing callers actually care about is [Transition.shouldNotify]:
 * it is true exactly once per OUT_OF_RANGE -> (FAR|NEAR|VERY_NEAR)
 * transition, which is the "beacon returned" notification rule.
 */
class BeaconStateMachine(alpha: Double = 0.25) {

    data class Transition(
        val proximity: Proximity,
        val filteredRssi: Int,
        val averageRssi: Int,
        val strongestRssi: Int,
        val shouldNotify: Boolean
    )

    private val filter = RssiFilter(alpha)
    private var proximity: Proximity = Proximity.OUT_OF_RANGE
    private var pendingProximity: Proximity? = null
    private var pendingCount: Int = 0
    private var detectionCount: Int = 0

    var lastSeenMillis: Long = 0L
        private set

    val currentProximity: Proximity get() = proximity

    fun setSmoothingAlpha(alpha: Double) = filter.setAlpha(alpha)

    fun detectionCountValue(): Int = detectionCount

    /** Feed a fresh advertisement sighting for this beacon. */
    fun onAdvertisement(rssi: Int, nowMillis: Long, thresholds: ProximityThresholds): Transition {
        lastSeenMillis = nowMillis
        detectionCount += 1
        val filteredRssi = filter.addReading(rssi)
        val candidate = ProximityUtils.classify(filteredRssi, thresholds)
        return applyCandidate(candidate, filteredRssi)
    }

    /** Call periodically (e.g. every few seconds) to age the beacon out if nothing has been heard. */
    fun checkTimeout(nowMillis: Long, timeoutMillis: Long): Transition? {
        if (proximity == Proximity.OUT_OF_RANGE) return null
        if (lastSeenMillis == 0L) return null
        if (nowMillis - lastSeenMillis < timeoutMillis) return null

        pendingProximity = null
        pendingCount = 0
        proximity = Proximity.OUT_OF_RANGE
        return Transition(
            proximity = Proximity.OUT_OF_RANGE,
            filteredRssi = filter.currentFiltered(),
            averageRssi = filter.average(),
            strongestRssi = filter.strongest,
            shouldNotify = false
        )
    }

    /** A read-only view of the current state, for beacons that simply aren't being heard right now. */
    fun snapshot(): Transition = Transition(
        proximity = proximity,
        filteredRssi = filter.currentFiltered(),
        averageRssi = filter.average(),
        strongestRssi = filter.strongest,
        shouldNotify = false
    )

    private fun applyCandidate(candidate: Proximity, filteredRssi: Int): Transition {
        val wasOutOfRange = proximity == Proximity.OUT_OF_RANGE

        when {
            candidate == proximity -> {
                pendingProximity = null
                pendingCount = 0
            }
            candidate == pendingProximity -> pendingCount += 1
            else -> {
                pendingProximity = candidate
                pendingCount = 1
            }
        }

        // Require two consecutive agreeing readings before committing to a new
        // tier, unless we're coming back from OUT_OF_RANGE - there we want the
        // app to react on the very first advertisement it hears.
        if (pendingProximity != null && (pendingCount >= 2 || wasOutOfRange)) {
            proximity = pendingProximity!!
            pendingProximity = null
            pendingCount = 0
        }

        val shouldNotify = wasOutOfRange && proximity != Proximity.OUT_OF_RANGE

        return Transition(
            proximity = proximity,
            filteredRssi = filteredRssi,
            averageRssi = filter.average(),
            strongestRssi = filter.strongest,
            shouldNotify = shouldNotify
        )
    }

    fun reset() {
        filter.reset()
        proximity = Proximity.OUT_OF_RANGE
        pendingProximity = null
        pendingCount = 0
        detectionCount = 0
        lastSeenMillis = 0L
    }
}
