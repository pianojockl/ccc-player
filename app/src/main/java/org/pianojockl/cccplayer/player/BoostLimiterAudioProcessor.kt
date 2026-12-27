package org.pianojockl.cccplayer.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/**
 * Applies the >100 % boost gain in the PCM path. Media3's player volume is limited
 * to 0..1, so the normal volume stays on the player and only the extra amplification
 * is processed here. The soft limiter keeps boosted peaks inside the sample range.
 */
@OptIn(UnstableApi::class)
class BoostLimiterAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var gain: Float = 1f

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val currentGain = gain.coerceIn(0f, MAX_GAIN)
        val output = replaceOutputBuffer(inputBuffer.remaining())
        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> {
                while (inputBuffer.remaining() >= 2) {
                    val sample = inputBuffer.short / 32768f
                    val processed = SoftLimiter.process(sample, currentGain)
                    output.putShort((processed * 32767f).roundToInt().coerceIn(-32768, 32767).toShort())
                }
            }
            C.ENCODING_PCM_FLOAT -> {
                while (inputBuffer.remaining() >= 4) {
                    val processed = SoftLimiter.process(inputBuffer.float, currentGain)
                    output.putFloat(processed)
                }
            }
        }
        // Drain any trailing bytes so a malformed frame cannot stall the pipeline.
        while (inputBuffer.hasRemaining()) inputBuffer.get()
        output.flip()
    }

    companion object {
        const val MAX_GAIN = 2f
    }
}
