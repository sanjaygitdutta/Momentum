package com.momentum.fx.engine.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs

/**
 * Clean Media3 PCM-16 volume gain processor so Original Audio, Manual Imported Music,
 * and Recorded Live Voiceover each mix at the exact slider volume in exported MP4 videos.
 */
@OptIn(UnstableApi::class)
class VolumeGainAudioProcessor(
    gain: Float
) : BaseAudioProcessor() {

    private val clampedGain: Float = gain.coerceIn(0f, 2.0f)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (abs(clampedGain - 1.0f) < 0.015f || inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        val out = replaceOutputBuffer(remaining)
        while (inputBuffer.remaining() >= 2) {
            val s = inputBuffer.short.toInt()
            val scaled = (s * clampedGain).toInt().coerceIn(-32768, 32767).toShort()
            out.putShort(scaled)
        }
        out.flip()
    }

    companion object {
        fun applyGainPcm16(samples: ShortArray, gain: Float): ShortArray {
            val g = gain.coerceIn(0f, 2.0f)
            return ShortArray(samples.size) { i ->
                (samples[i].toInt() * g).toInt().coerceIn(-32768, 32767).toShort()
            }
        }
    }
}
