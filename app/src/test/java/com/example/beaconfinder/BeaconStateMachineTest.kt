package com.example.beaconfinder

import com.example.beaconfinder.utils.BeaconStateMachine
import com.example.beaconfinder.utils.Proximity
import com.example.beaconfinder.utils.ProximityThresholds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BeaconStateMachineTest {

    private val thresholds = ProximityThresholds(veryNearRssi = -55, nearRssi = -70, farRssi = -85)

    @Test
    fun `first advertisement from a strong signal notifies once`() {
        val machine = BeaconStateMachine(alpha = 1.0)
        val transition = machine.onAdvertisement(-50, nowMillis = 1000, thresholds = thresholds)

        assertEquals(Proximity.VERY_NEAR, transition.proximity)
        assertTrue(transition.shouldNotify)
    }

    @Test
    fun `staying in range does not re-notify`() {
        val machine = BeaconStateMachine(alpha = 1.0)
        machine.onAdvertisement(-50, nowMillis = 1000, thresholds = thresholds)
        val second = machine.onAdvertisement(-52, nowMillis = 1100, thresholds = thresholds)

        assertFalse(second.shouldNotify)
    }

    @Test
    fun `a timeout forces the beacon back to out-of-range`() {
        val machine = BeaconStateMachine(alpha = 1.0)
        machine.onAdvertisement(-50, nowMillis = 1000, thresholds = thresholds)

        val timeout = machine.checkTimeout(nowMillis = 40_000, timeoutMillis = 30_000)
        assertEquals(Proximity.OUT_OF_RANGE, timeout?.proximity)
    }

    @Test
    fun `returning after a timeout notifies again`() {
        val machine = BeaconStateMachine(alpha = 1.0)
        machine.onAdvertisement(-50, nowMillis = 1000, thresholds = thresholds)
        machine.checkTimeout(nowMillis = 40_000, timeoutMillis = 30_000)

        val returned = machine.onAdvertisement(-50, nowMillis = 41_000, thresholds = thresholds)
        assertTrue(returned.shouldNotify)
    }

    @Test
    fun `a lone reading near a boundary does not immediately flip proximity`() {
        val machine = BeaconStateMachine(alpha = 1.0)
        machine.onAdvertisement(-50, nowMillis = 1000, thresholds = thresholds) // VERY_NEAR, notifies
        // A single -68 reading alone would classify as NEAR, but debounce requires
        // two consecutive agreeing readings before committing to a new tier.
        val wobble = machine.onAdvertisement(-68, nowMillis = 1100, thresholds = thresholds)

        assertEquals(Proximity.VERY_NEAR, wobble.proximity)
    }
}
