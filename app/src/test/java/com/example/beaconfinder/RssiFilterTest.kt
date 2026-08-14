package com.example.beaconfinder

import com.example.beaconfinder.utils.RssiFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RssiFilterTest {

    @Test
    fun `first reading is used as-is`() {
        val filter = RssiFilter(alpha = 0.25)
        assertEquals(-60, filter.addReading(-60))
    }

    @Test
    fun `a single fluctuation does not fully move the filtered value`() {
        val filter = RssiFilter(alpha = 0.25)
        filter.addReading(-60)
        val next = filter.addReading(-90)
        // With alpha=0.25 the filtered value should move only partway toward -90.
        assertTrue(next in -90..-60)
        assertTrue(next != -90)
    }

    @Test
    fun `tracks the strongest reading seen`() {
        val filter = RssiFilter(alpha = 0.5)
        filter.addReading(-70)
        filter.addReading(-40)
        filter.addReading(-80)
        assertEquals(-40, filter.strongest)
    }

    @Test
    fun `tracks a simple running average`() {
        val filter = RssiFilter(alpha = 0.5)
        filter.addReading(-60)
        filter.addReading(-70)
        assertEquals(-65, filter.average())
    }
}
