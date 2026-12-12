package com.eyeverya.eyecontrol

import com.eyeverya.eyecontrol.vision.OneEuroFilter
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class OneEuroFilterTest {

    @Test
    fun oneEuroFilter_attenuatesStationaryJitterWhileTrackingSaccade() {
        val filter = OneEuroFilter(minCutoff = 1.0, beta = 0.02)
        var maxDeviation = 0.0
        var t = 0.0

        // Stationary target at 500.0 with +/- 18px noise
        for (i in 0 until 40) {
            val noisy = 500.0 + if (i % 2 == 0) 18.0 else -18.0
            val out = filter.filter(noisy, t)
            if (i >= 10) {
                maxDeviation = maxOf(maxDeviation, abs(out - 500.0))
            }
            t += 0.045
        }
        assertTrue("Stationary jitter should be attenuated below 8px, was $maxDeviation", maxDeviation < 8.0)

        // Rapid saccade to 950.0 should settle quickly
        var saccadeOut = 0.0
        for (i in 0 until 12) {
            saccadeOut = filter.filter(950.0, t)
            t += 0.045
        }
        assertTrue("Saccade should converge above 910px within 12 frames, was $saccadeOut", saccadeOut > 910.0)
    }
}
