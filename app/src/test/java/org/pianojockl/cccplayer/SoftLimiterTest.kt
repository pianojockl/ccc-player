package org.pianojockl.cccplayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.pianojockl.cccplayer.player.SoftLimiter
import kotlin.math.abs

class SoftLimiterTest {

    @Test
    fun unityGainIsTransparent() {
        assertEquals(0.42f, SoftLimiter.process(0.42f, 1f), 0.000001f)
        assertEquals(-0.63f, SoftLimiter.process(-0.63f, 1f), 0.000001f)
    }

    @Test
    fun quietSamplesBelowKneeAreOnlyAmplified() {
        val output = SoftLimiter.process(0.2f, 2f)
        assertEquals(0.4f, output, 0.000001f)
    }

    @Test
    fun boostedPeaksStayInsideSampleRange() {
        for (sample in listOf(-1f, -0.75f, 0.9f, 0.99f, 1f)) {
            val output = SoftLimiter.process(sample, 2f)
            assertTrue("output $output for $sample", abs(output) <= 1f)
        }
        val positive = SoftLimiter.process(1f, 2f)
        assertTrue(positive > SoftLimiter.THRESHOLD)
        assertTrue(positive <= 1f)
        val negative = SoftLimiter.process(-1f, 2f)
        assertEquals(-positive, negative, 0.000001f)
    }

    @Test
    fun zeroAndMutedGainStaySilent() {
        assertEquals(0f, SoftLimiter.process(0f, 2f), 0f)
        assertEquals(0f, SoftLimiter.process(0.8f, 0f), 0f)
    }
}
