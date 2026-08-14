package com.example.beaconfinder.utils

/**
 * Exponential moving average smoothing for a noisy RSSI stream. A single raw
 * reading never moves the filtered value by more than [alpha] of the gap
 * between the old estimate and the new sample, which is what keeps proximity
 * from flapping on every stray reading.
 */
class RssiFilter(private var alpha: Double = 0.25) {

    private var filtered: Double? = null
    var strongest: Int = Int.MIN_VALUE
        private set
    private var sum: Double = 0.0
    private var count: Int = 0

    fun setAlpha(newAlpha: Double) {
        alpha = newAlpha.coerceIn(0.05, 1.0)
    }

    fun addReading(rssi: Int): Int {
        val current = filtered
        val next = if (current == null) rssi.toDouble() else current + alpha * (rssi - current)
        filtered = next
        if (rssi > strongest) strongest = rssi
        sum += rssi
        count += 1
        return next.toInt()
    }

    fun currentFiltered(): Int = (filtered ?: 0.0).toInt()

    fun average(): Int = if (count == 0) 0 else (sum / count).toInt()

    fun reset() {
        filtered = null
        strongest = Int.MIN_VALUE
        sum = 0.0
        count = 0
    }
}
