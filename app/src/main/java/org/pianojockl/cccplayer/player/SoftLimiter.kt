package org.pianojockl.cccplayer.player

import kotlin.math.abs
import kotlin.math.tanh

/**
 * Transparent at unity gain; above 100 % volume a soft knee limiter maps everything
 * smoothly into [-1, 1] instead of letting PCM samples wrap around (hard clipping).
 */
object SoftLimiter {

    const val THRESHOLD = 0.90f

    fun process(sample: Float, gain: Float): Float {
        val gained = sample * gain
        if (gain <= 1f) return gained.coerceIn(-1f, 1f)
        val magnitude = abs(gained)
        if (magnitude <= THRESHOLD) return gained
        val headroom = 1f - THRESHOLD
        val limited = THRESHOLD + headroom * tanh((magnitude - THRESHOLD) / headroom)
        return if (gained < 0f) -limited else limited
    }
}
