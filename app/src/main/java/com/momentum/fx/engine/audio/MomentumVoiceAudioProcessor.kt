package com.momentum.fx.engine.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.momentum.fx.domain.VoiceFxPreset
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.sin

/**
 * Real-time & Export Media3 AudioProcessor implementing 4 cinematic Voice Changer FX:
 *  - HERO_BASS: deep superhero bass resonance + subtle warm saturation
 *  - CYBER_ROBOT: metallic 65 Hz ring modulation + robotic comb sheen
 *  - HAUNTED_ECHO: 220ms decaying cavern ghost echo
 *  - RADIO_COMMS: tactical band-pass pilot walkie-talkie filter
 */
@OptIn(UnstableApi::class)
class MomentumVoiceAudioProcessor(
    private val preset: VoiceFxPreset
) : BaseAudioProcessor() {

    private var sampleRate = 44_100
    private var channelCount = 1
    private var sampleCounter = 0L
    private var lpState = 0f
    private var hpPrevIn = 0f
    private var hpPrevOut = 0f
    private var delayBuffer = FloatArray(1)
    private var delayPos = 0

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (preset == VoiceFxPreset.ORIGINAL || inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8_000)
        channelCount = inputAudioFormat.channelCount.coerceAtLeast(1)
        val echoSamples = ((sampleRate * 0.22f).toInt() * channelCount).coerceAtLeast(64)
        delayBuffer = FloatArray(echoSamples)
        delayPos = 0
        sampleCounter = 0L
        lpState = 0f
        hpPrevIn = 0f
        hpPrevOut = 0f
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        val out = replaceOutputBuffer(remaining)
        while (inputBuffer.remaining() >= 2) {
            val rawShort = inputBuffer.short
            val sample = rawShort / 32768f
            val processed = processSingleSample(sample)
            out.putShort((processed.coerceIn(-1f, 1f) * 32767f).toInt().toShort())
        }
        out.flip()
    }

    private fun processSingleSample(x: Float): Float {
        val t = (sampleCounter / channelCount).toDouble() / sampleRate.toDouble()
        sampleCounter++

        return when (preset) {
            VoiceFxPreset.ORIGINAL -> x

            VoiceFxPreset.HERO_BASS -> {
                // Warm low-pass bass shelf + subtle sub-harmonic chest resonance
                lpState = lpState * 0.86f + x * 0.14f
                val sub = sin(2.0 * PI * 72.0 * t).toFloat() * kotlin.math.abs(lpState) * 0.28f
                val boosted = x * 0.65f + lpState * 0.95f + sub
                boosted / (1f + kotlin.math.abs(boosted) * 0.35f)
            }

            VoiceFxPreset.CYBER_ROBOT -> {
                val carrier = sin(2.0 * PI * 68.0 * t).toFloat()
                val ring = x * carrier
                val metallicIdx = (delayPos - (channelCount * 28)).let { if (it < 0) it + delayBuffer.size else it } % delayBuffer.size
                val comb = delayBuffer[metallicIdx]
                delayBuffer[delayPos] = x
                delayPos = (delayPos + 1) % delayBuffer.size
                (ring * 0.72f + x * 0.32f + comb * 0.35f).coerceIn(-1f, 1f)
            }

            VoiceFxPreset.HAUNTED_ECHO -> {
                val delayed = delayBuffer[delayPos]
                val wet = x + delayed * 0.56f
                delayBuffer[delayPos] = wet.coerceIn(-1f, 1f)
                delayPos = (delayPos + 1) % delayBuffer.size
                // Slight eerie shimmer modulation
                val shimmer = 0.88f + 0.12f * sin(2.0 * PI * 5.2 * t).toFloat()
                (wet * shimmer * 0.85f).coerceIn(-1f, 1f)
            }

            VoiceFxPreset.RADIO_COMMS -> {
                // High-pass (removes muddy lows) + low-pass (cuts crisp highs) + radio grit
                val hp = 0.92f * (hpPrevOut + x - hpPrevIn)
                hpPrevIn = x
                hpPrevOut = hp
                lpState = lpState * 0.62f + hp * 0.38f
                val driven = lpState * 2.1f
                (driven / (1f + kotlin.math.abs(driven))).coerceIn(-1f, 1f)
            }
        }
    }

    companion object {
        /**
         * Pure JVM helper for unit testing and offline preview of all VoiceFxPreset modes.
         */
        fun processPcm16(samples: ShortArray, sampleRate: Int, preset: VoiceFxPreset): ShortArray {
            if (preset == VoiceFxPreset.ORIGINAL) return samples.copyOf()
            val out = ShortArray(samples.size)
            val delaySize = (sampleRate * 0.22f).toInt().coerceAtLeast(64)
            val delay = FloatArray(delaySize)
            var dPos = 0
            var lp = 0f
            var hpIn = 0f
            var hpOut = 0f

            for (i in samples.indices) {
                val x = samples[i] / 32768f
                val t = i.toDouble() / sampleRate.toDouble()
                val y = when (preset) {
                    VoiceFxPreset.ORIGINAL -> x
                    VoiceFxPreset.HERO_BASS -> {
                        lp = lp * 0.86f + x * 0.14f
                        val sub = sin(2.0 * PI * 72.0 * t).toFloat() * kotlin.math.abs(lp) * 0.28f
                        val b = x * 0.65f + lp * 0.95f + sub
                        b / (1f + kotlin.math.abs(b) * 0.35f)
                    }
                    VoiceFxPreset.CYBER_ROBOT -> {
                        val ring = x * sin(2.0 * PI * 68.0 * t).toFloat()
                        val mIdx = (dPos - 28).let { if (it < 0) it + delaySize else it } % delaySize
                        val comb = delay[mIdx]
                        delay[dPos] = x
                        dPos = (dPos + 1) % delaySize
                        (ring * 0.72f + x * 0.32f + comb * 0.35f).coerceIn(-1f, 1f)
                    }
                    VoiceFxPreset.HAUNTED_ECHO -> {
                        val del = delay[dPos]
                        val wet = x + del * 0.56f
                        delay[dPos] = wet.coerceIn(-1f, 1f)
                        dPos = (dPos + 1) % delaySize
                        (wet * 0.85f).coerceIn(-1f, 1f)
                    }
                    VoiceFxPreset.RADIO_COMMS -> {
                        val hp = 0.92f * (hpOut + x - hpIn)
                        hpIn = x
                        hpOut = hp
                        lp = lp * 0.62f + hp * 0.38f
                        val drv = lp * 2.1f
                        (drv / (1f + kotlin.math.abs(drv))).coerceIn(-1f, 1f)
                    }
                }
                out[i] = (y.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
            }
            return out
        }
    }
}
