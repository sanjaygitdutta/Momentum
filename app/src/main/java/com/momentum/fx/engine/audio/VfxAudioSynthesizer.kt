package com.momentum.fx.engine.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.momentum.fx.domain.DirectorProject
import com.momentum.fx.domain.VfxEffectType
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural 16-bit 44.1 kHz SFX synthesizer for all 12 superpower VFX categories.
 * Works 100% offline with zero missing audio files:
 *  - Plays instant low-latency SFX bursts during Quick Magic / Studio preview
 *  - Renders timeline-synced WAV audio tracks for Media3 Transformer MP4 export
 */
class VfxAudioSynthesizer {

    @Volatile
    private var activeTrack: AudioTrack? = null

    fun playPreviewBurst(effectType: VfxEffectType, durationMs: Int = 1_400, volume: Float = 0.75f) {
        stopPreview()
        val samples = generateEffectSamples(
            effectType = effectType,
            durationMs = durationMs.toLong(),
            volume = volume.coerceIn(0f, 1f)
        )
        runCatching {
            val byteSize = samples.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            activeTrack = track
        }
    }

    fun stopPreview() {
        runCatching {
            activeTrack?.stop()
            activeTrack?.release()
        }
        activeTrack = null
    }

    /**
     * Streams all active VFX layers across up to 5-minute timelines into a WAV file in
     * fixed 1-second chunks (<200 KB RAM peak instead of >50 MB for 5-min storylines — Play RSS compliance!).
     */
    fun renderProjectSfxToWav(project: DirectorProject, outputFile: File): File {
        val totalDurationMs = project.totalDurationMs.coerceIn(1_000L, 300_000L)
        val totalSamples = ((totalDurationMs * SAMPLE_RATE) / 1000L).toInt().coerceAtLeast(SAMPLE_RATE)
        val masterGain = project.audioMix.vfxSfxVolume.coerceIn(0f, 1f)
        val activeLayers = project.vfxLayers.filter { it.isEnabled }

        outputFile.parentFile?.mkdirs()
        val dataSize = totalSamples * 2
        val header = buildWavHeader(dataSize, SAMPLE_RATE)

        val chunkSamples = SAMPLE_RATE // 1 second per streaming chunk (~88 KB)
        val mixChunk = FloatArray(chunkSamples)
        val byteChunk = ByteArray(chunkSamples * 2)

        BufferedOutputStream(FileOutputStream(outputFile), 32 * 1024).use { out ->
            out.write(header)
            var cursorSample = 0
            while (cursorSample < totalSamples) {
                val thisChunk = minOf(chunkSamples, totalSamples - cursorSample)
                mixChunk.fill(0f, 0, thisChunk)

                if (masterGain > 0.01f) {
                    val chunkEndSample = cursorSample + thisChunk
                    for (layer in activeLayers) {
                        val layerStart = ((layer.startTimeMs * SAMPLE_RATE) / 1000L).toInt().coerceIn(0, totalSamples - 1)
                        val layerEnd = ((layer.endTimeMs * SAMPLE_RATE) / 1000L).toInt().coerceIn(layerStart + 1, totalSamples)
                        val overlapStart = maxOf(cursorSample, layerStart)
                        val overlapEnd = minOf(chunkEndSample, layerEnd)
                        if (overlapEnd <= overlapStart) continue

                        val overlapCount = overlapEnd - overlapStart
                        val layerOffsetSamples = overlapStart - layerStart
                        val layerTotalSamples = (layerEnd - layerStart).coerceAtLeast(1)
                        val gain = layer.intensity * masterGain

                        synthesizeSliceInto(
                            effectType = layer.effectType,
                            startSampleInLayer = layerOffsetSamples,
                            totalLayerSamples = layerTotalSamples,
                            count = overlapCount,
                            volume = gain,
                            dest = mixChunk,
                            destOffset = overlapStart - cursorSample
                        )
                    }
                }

                var bIdx = 0
                for (i in 0 until thisChunk) {
                    val x = mixChunk[i]
                    val limited = x / (1f + kotlin.math.abs(x) * 0.45f)
                    val s = (limited.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    byteChunk[bIdx++] = (s.toInt() and 0xFF).toByte()
                    byteChunk[bIdx++] = ((s.toInt() shr 8) and 0xFF).toByte()
                }
                out.write(byteChunk, 0, thisChunk * 2)
                cursorSample += thisChunk
            }
        }
        return outputFile
    }

    companion object {
        const val SAMPLE_RATE = 22_050

        fun generateEffectSamples(
            effectType: VfxEffectType,
            durationMs: Long,
            volume: Float = 0.85f
        ): ShortArray {
            val count = ((durationMs.coerceAtLeast(200L) * SAMPLE_RATE) / 1000L).toInt()
            val floatBuf = FloatArray(count)
            synthesizeSliceInto(
                effectType = effectType,
                startSampleInLayer = 0,
                totalLayerSamples = count,
                count = count,
                volume = volume,
                dest = floatBuf,
                destOffset = 0
            )
            return ShortArray(count) { i ->
                (floatBuf[i].coerceIn(-1f, 1f) * 32767f).toInt().toShort()
            }
        }

        internal fun synthesizeSliceInto(
            effectType: VfxEffectType,
            startSampleInLayer: Int,
            totalLayerSamples: Int,
            count: Int,
            volume: Float,
            dest: FloatArray,
            destOffset: Int
        ) {
            val rng = Random(effectType.shaderId * 7919 + startSampleInLayer / 1024 + 42)
            var lp = 0f
            var lp2 = 0f
            var lpSub = 0f
            var crackleDecay = 0f
            var crackleSign = 1f
            val totalF = totalLayerSamples.coerceAtLeast(1).toFloat()

            for (k in 0 until count) {
                val i = startSampleInLayer + k
                val t = i.toFloat() / SAMPLE_RATE
                val progress = i.toFloat() / totalF
                val fadeIn = (progress / 0.08f).coerceIn(0f, 1f)
                val fadeOut = ((1f - progress) / 0.14f).coerceIn(0f, 1f)
                val env = fadeIn * fadeOut

                val white = rng.nextFloat() * 2f - 1f
                lp = lp * 0.88f + white * 0.12f
                lp2 = lp2 * 0.96f + lp * 0.04f
                lpSub = lpSub * 0.985f + lp2 * 0.015f

                val raw = when (effectType) {
                    VfxEffectType.PALM_FIREBALL -> {
                        // Clean Warm Cinema Fire Foley (zero harsh white-noise "hush hush" static!)
                        // 1) Deep warm torch ignition sub-thump (0..0.35s)
                        val foomEnv = exp(-t * 5.2f)
                        val foomBass = sin(2.0 * PI * (48.0 + 62.0 * exp(-t * 6.5)) * t).toFloat() * foomEnv * 0.72f
                        val foomWarm = lpSub * foomEnv * 2.2f

                        // 2) Smooth deep low-frequency flame body warmth (heavily low-passed, zero hiss)
                        val flutter = 0.65f +
                            0.18f * sin(2.0 * PI * 3.4 * t).toFloat() +
                            0.12f * sin(2.0 * PI * 6.7 * t + 1.1).toFloat()
                        val flameBody = (lpSub * 2.4f + lp2 * 0.65f) * flutter

                        // 3) Subtle crisp campfire ember crackle pops (soft decaying snap)
                        if (rng.nextFloat() > 0.9978f) {
                            crackleDecay = 0.42f + rng.nextFloat() * 0.35f
                            crackleSign = if (rng.nextBoolean()) 1f else -1f
                        }
                        val snap = crackleDecay * crackleSign * (0.5f + 0.5f * lp)
                        crackleDecay *= 0.935f

                        (foomBass + foomWarm + flameBody + snap * 0.48f) * 0.70f
                    }
                    VfxEffectType.ARCANE_PORTAL -> {
                        val roar = lp2 * 2.2f
                        val crackle = if (rng.nextFloat() > 0.992f) white * 0.9f else 0f
                        val ignition = sin(2.0 * PI * (75.0 + 45.0 * exp(-t * 3.0)) * t).toFloat() * exp(-t * 2.5f) * 0.55f
                        (roar + crackle + ignition) * 0.72f
                    }
                    VfxEffectType.LIGHTNING_BALL -> {
                        // Cinema High-Voltage Tesla & Thunder God Foley (zero harsh static buzz!)
                        // 1) Deep sub-bass thunderclap boom + rolling distant rumble
                        val thunderBoom = sin(2.0 * PI * (34.0 + 42.0 * exp(-t * 3.1)) * t).toFloat() * exp(-t * 1.8f) * 0.82f
                        val distantRumble = lpSub * (1.4f + 0.6f * sin(2.0 * PI * 2.1 * t).toFloat())
                        // 2) Authentic 120Hz + 240Hz + 360Hz warm high-voltage transformer arc hum
                        val humMod = 0.70f + 0.30f * sin(2.0 * PI * 9.5 * t).toFloat()
                        val arcHum = (
                            sin(2.0 * PI * 120.0 * t).toFloat() * 0.34f +
                            sin(2.0 * PI * 240.0 * t).toFloat() * 0.22f +
                            sin(2.0 * PI * 360.0 * t).toFloat() * 0.10f
                        ) * humMod
                        // 3) Crisp erratic dielectric arc snaps & ozone crackles
                        if (rng.nextFloat() > 0.9962f) {
                            crackleDecay = 0.65f + rng.nextFloat() * 0.35f
                            crackleSign = if (rng.nextBoolean()) 1f else -1f
                        }
                        val arcSnap = crackleDecay * crackleSign * (0.45f + 0.55f * lp)
                        crackleDecay *= 0.91f
                        (thunderBoom + distantRumble * 0.65f + arcHum + arcSnap * 0.72f) * 0.78f
                    }
                    VfxEffectType.ENERGY_BLAST -> {
                        val boom = sin(2.0 * PI * (58.0 * exp(-t * 2.2) + 32.0) * t).toFloat() * exp(-t * 1.4f) * 0.85f
                        val zapGate = if (sin(2.0 * PI * 14.0 * t) > 0.25) 1f else 0.25f
                        val electric = (white * 0.45f + sin(2.0 * PI * 420.0 * t).toFloat() * 0.25f) * zapGate
                        (boom + electric * 0.60f) * 0.78f
                    }
                    VfxEffectType.LASER_SWORD -> {
                        // Cinema Plasma Saber Foley: Iconic Snap-Hiss Ignition + Warm Dual Magnetic Hum + Doppler Swing!
                        val snapEnv = exp(-t * 14.0f)
                        val hissEnv = exp(-t * 4.8f)
                        val snapHiss = (
                            sin(2.0 * PI * (380.0 + 720.0 * exp(-t * 9.0)) * t).toFloat() * snapEnv * 0.55f +
                            lp * hissEnv * 1.45f
                        )
                        val doppler = 1.0 + 0.15 * sin(2.0 * PI * 1.85 * t) + 0.04 * sin(2.0 * PI * 4.3 * t)
                        val hum1 = sin(2.0 * PI * 86.0 * doppler * t).toFloat() * 0.62f
                        val hum2 = sin(2.0 * PI * 129.4 * doppler * t).toFloat() * 0.42f
                        val hum3 = sin(2.0 * PI * 172.0 * doppler * t).toFloat() * 0.18f
                        val pulseBeat = 0.84f + 0.16f * sin(2.0 * PI * 5.2 * t).toFloat()
                        ((hum1 + hum2 + hum3) * pulseBeat + snapHiss + lp2 * 0.25f) * 0.55f
                    }
                    VfxEffectType.MAGIC_CIRCLE, VfxEffectType.HOLD_PLANET, VfxEffectType.MAGICAL_SNOW -> {
                        val shimmer = sin(2.0 * PI * 528.0 * t).toFloat() * 0.30f +
                            sin(2.0 * PI * 792.0 * t).toFloat() * 0.18f +
                            sin(2.0 * PI * 1056.0 * t).toFloat() * (0.12f * (0.5f + 0.5f * sin(2.0 * PI * 4.0 * t).toFloat()))
                        val pad = sin(2.0 * PI * 132.0 * t).toFloat() * 0.32f
                        (shimmer + pad) * 0.65f
                    }
                    VfxEffectType.LASER_EYES, VfxEffectType.NEON_AURA -> {
                        val sweepFreq = 260.0 + 540.0 * (1.0 - exp(-t * 3.5))
                        val beam = sin(2.0 * PI * sweepFreq * t).toFloat() * 0.45f +
                            sin(2.0 * PI * (sweepFreq * 1.5) * t).toFloat() * 0.25f
                        (beam + lp * 0.35f) * 0.72f
                    }
                    VfxEffectType.CYBER_GLITCH -> {
                        val stepFreq = 120.0 + ((i / 900) % 7) * 145.0
                        val digital = if (sin(2.0 * PI * stepFreq * t) > 0.0) 0.4f else -0.4f
                        (digital * 0.55f + white * 0.25f) * 0.7f
                    }
                    VfxEffectType.CINEMATIC_RAIN -> {
                        val drizzle = (white - lp) * 0.35f + lp * 0.55f
                        val distantThunder = sin(2.0 * PI * 48.0 * t).toFloat() * exp(-((t - 0.8f) * (t - 0.8f)) * 4.5f) * 0.45f
                        (drizzle + distantThunder) * 0.75f
                    }
                    VfxEffectType.METEOR_STRIKE, VfxEffectType.ORBITAL_MISSILE -> {
                        val whistle = sin(2.0 * PI * (620.0 * exp(-t * 1.4) + 120.0) * t).toFloat() * exp(-t * 1.6f) * 0.35f
                        val detonation = sin(2.0 * PI * (46.0 * exp(-t * 0.9) + 24.0) * t).toFloat() * 0.75f + lp2 * 1.9f
                        (whistle + detonation) * 0.75f
                    }
                    VfxEffectType.TORNADO_VORTEX, VfxEffectType.EARTHQUAKE_FISSURE -> {
                        val rumble = sin(2.0 * PI * (34.0 + 12.0 * sin(2.0 * PI * 0.7 * t)) * t).toFloat() * 0.65f
                        val wind = lp2 * 2.4f * (0.7f + 0.3f * sin(2.0 * PI * 1.2 * t).toFloat())
                        (rumble + wind) * 0.78f
                    }
                    VfxEffectType.UFO_ABDUCTION -> {
                        val wobble = 210.0 + 48.0 * sin(2.0 * PI * 6.5 * t)
                        val saucer = sin(2.0 * PI * wobble * t).toFloat() * 0.45f +
                            sin(2.0 * PI * (wobble * 1.5) * t).toFloat() * 0.25f
                        (saucer + lp * 0.15f) * 0.75f
                    }
                    VfxEffectType.FLAMETHROWER_JET -> {
                        val jet = lp * 1.8f + lp2 * 1.2f
                        val hiss = (white - lp) * 0.32f
                        (jet + hiss) * 0.72f
                    }
                    VfxEffectType.GHOST_APPARITION, VfxEffectType.POLTERGEIST_STATIC -> {
                        val eerieDrone = sin(2.0 * PI * 116.0 * t).toFloat() * 0.35f +
                            sin(2.0 * PI * 123.5 * t).toFloat() * 0.35f
                        val staticPop = if (rng.nextFloat() > 0.985f) white * 0.85f else 0f
                        (eerieDrone + lp * 0.28f + staticPop) * 0.72f
                    }
                    VfxEffectType.ENERGY_WINGS -> {
                        val rush = lp * 1.4f * (0.65f + 0.35f * sin(2.0 * PI * 2.1 * t).toFloat())
                        val angelicChord = sin(2.0 * PI * 396.0 * t).toFloat() * 0.26f +
                            sin(2.0 * PI * 594.0 * t).toFloat() * 0.18f
                        (rush + angelicChord) * 0.68f
                    }
                    VfxEffectType.HOLOGRAM_SCAN -> {
                        val ping = sin(2.0 * PI * (640.0 + 240.0 * sin(2.0 * PI * 3.0 * t)) * t).toFloat() * 0.42f
                        val hum = sin(2.0 * PI * 180.0 * t).toFloat() * 0.24f
                        (ping + hum) * 0.70f
                    }
                    VfxEffectType.FESTIVAL_FIREWORKS -> {
                        // Launch whistle + booming aerial shell detonation + crackling glitter shower
                        val cycleT = t % 1.25f
                        val launchWhistle = if (cycleT < 0.28f) {
                            sin(2.0 * PI * (480.0 + cycleT * 1850.0) * t).toFloat() * (1f - cycleT / 0.28f) * 0.28f
                        } else 0f
                        val burstT = (cycleT - 0.28f).coerceAtLeast(0f)
                        val boom = if (cycleT >= 0.28f) {
                            sin(2.0 * PI * (56.0 * exp(-burstT * 3.2) + 28.0) * burstT).toFloat() * exp(-burstT * 3.8f) * 0.85f
                        } else 0f
                        val crackle = if (cycleT >= 0.34f && rng.nextFloat() > 0.975f) white * exp(-burstT * 2.0f) * 0.85f else 0f
                        (launchWhistle + boom + lp2 * 0.9f * exp(-burstT * 2.5f) + crackle) * 0.82f
                    }
                    VfxEffectType.FLOATING_LANTERNS -> {
                        // Warm serene pentatonic harmonic chimes + gentle night breeze
                        val pad = sin(2.0 * PI * 261.63 * t).toFloat() * 0.24f +
                            sin(2.0 * PI * 392.0 * t).toFloat() * 0.20f +
                            sin(2.0 * PI * 523.25 * t).toFloat() * (0.16f * (0.6f + 0.4f * sin(2.0 * PI * 1.4 * t).toFloat()))
                        val breeze = lp2 * 0.65f
                        (pad + breeze) * 0.68f
                    }
                    VfxEffectType.COLOR_POWDER_BURST -> {
                        // Festive bass poof + swirling air whoosh + vibrant celebratory chime
                        val cycleT = t % 1.4f
                        val poof = sin(2.0 * PI * (92.0 * exp(-cycleT * 5.0) + 38.0) * cycleT).toFloat() * exp(-cycleT * 4.5f) * 0.72f
                        val whoosh = lp * 1.45f * exp(-cycleT * 1.8f)
                        val chime = sin(2.0 * PI * 659.25 * t).toFloat() * exp(-cycleT * 3.0f) * 0.25f
                        (poof + whoosh + chime) * 0.78f
                    }
                    VfxEffectType.SPARKLER_WAND -> {
                        // Crisp continuous magnesium sizzle + magical twinkling bell overtones
                        val sizzle = (white - lp) * 0.42f + (if (rng.nextFloat() > 0.982f) white * 0.85f else 0f)
                        val sparkleBell = sin(2.0 * PI * 1174.66 * t).toFloat() * 0.14f +
                            sin(2.0 * PI * 1760.0 * t).toFloat() * 0.10f * (0.5f + 0.5f * sin(2.0 * PI * 6.0 * t).toFloat())
                        (sizzle + sparkleBell) * 0.76f
                    }
                    VfxEffectType.CONFETTI_PETALS -> {
                        // Party popper pop + joyful shimmering confetti flutter
                        val pop = sin(2.0 * PI * 140.0 * exp(-t * 14.0) * t).toFloat() * exp(-t * 12.0f) * 0.85f
                        val flutter = (white - lp) * 0.22f * (0.6f + 0.4f * sin(2.0 * PI * 7.5 * t).toFloat())
                        val joyChord = sin(2.0 * PI * 587.33 * t).toFloat() * 0.22f +
                            sin(2.0 * PI * 880.0 * t).toFloat() * 0.16f
                        (pop + flutter + joyChord) * 0.72f
                    }
                    VfxEffectType.CRESCENT_STARLIGHT -> {
                        // Ethereal celestial harp resonance & shimmering star chimes
                        val harp = sin(2.0 * PI * 293.66 * t).toFloat() * 0.28f +
                            sin(2.0 * PI * 440.0 * t).toFloat() * 0.24f +
                            sin(2.0 * PI * 659.25 * t).toFloat() * 0.18f * (0.5f + 0.5f * sin(2.0 * PI * 2.2 * t).toFloat())
                        val twinkle = sin(2.0 * PI * 1318.5 * t).toFloat() * 0.10f * (0.5f + 0.5f * sin(2.0 * PI * 5.0 * t).toFloat())
                        (harp + twinkle) * 0.70f
                    }
                    VfxEffectType.WATER_SPLASH_SURGE -> {
                        // Frothy Songkran liquid surge + bright cascading water droplets
                        val cycleT = t % 1.2f
                        val surge = (lp * 1.4f + (white - lp) * 0.55f) * (0.45f + 0.55f * exp(-cycleT * 2.0f))
                        val bubble = sin(2.0 * PI * (380.0 + 520.0 * (cycleT % 0.18f) / 0.18f) * t).toFloat() * 0.22f
                        (surge + bubble) * 0.78f
                    }
                    VfxEffectType.REPULSOR_BEAM -> {
                        // Iconic rising tech-armor capacitor whine + booming plasma blast
                        val cycleT = t % 1.3f
                        val whine = if (cycleT < 0.72f) {
                            val freq = 340.0 + 1850.0 * (cycleT / 0.72f) * (cycleT / 0.72f)
                            sin(2.0 * PI * freq * t).toFloat() * 0.45f
                        } else 0f
                        val blastT = (cycleT - 0.72f).coerceAtLeast(0f)
                        val blast = if (cycleT >= 0.72f) {
                            sin(2.0 * PI * (68.0 * exp(-blastT * 4.5) + 34.0) * blastT).toFloat() * exp(-blastT * 5.0f) * 0.85f +
                                lp * 1.2f * exp(-blastT * 4.0f)
                        } else 0f
                        (whine + blast) * 0.80f
                    }
                    VfxEffectType.WEB_SLINGER -> {
                        // Pressurized THWIP! elastic silk shoot + crisp taut web snap
                        val cycleT = t % 1.0f
                        val thwip = (white - lp) * exp(-cycleT * 14.0f) * 0.95f +
                            sin(2.0 * PI * (950.0 * exp(-cycleT * 7.0) + 180.0) * cycleT).toFloat() * exp(-cycleT * 10.0f) * 0.55f
                        val snap = sin(2.0 * PI * 320.0 * t).toFloat() * exp(-((cycleT - 0.18f) * (cycleT - 0.18f)) * 180.0f) * 0.45f
                        (thwip + snap) * 0.82f
                    }
                    VfxEffectType.SYMBIOTE_TENDRILS -> {
                        // Deep alien liquid slither + eerie sub-bass organic resonance
                        val wobble = 68.0 + 28.0 * sin(2.0 * PI * 4.2 * t)
                        val slither = sin(2.0 * PI * wobble * t).toFloat() * 0.55f +
                            sin(2.0 * PI * (wobble * 2.15) * t).toFloat() * 0.25f
                        val wet = (lp - lp2) * 1.6f * (0.6f + 0.4f * sin(2.0 * PI * 7.0 * t).toFloat())
                        (slither + wet) * 0.78f
                    }
                    VfxEffectType.VIBRANIUM_SHIELD -> {
                        // Iconic ringing alloy metallic CLANG! + kinetic energy shockwave
                        val cycleT = t % 1.2f
                        val ringEnv = exp(-cycleT * 3.2f)
                        val clang = (sin(2.0 * PI * 486.0 * t).toFloat() * 0.40f +
                            sin(2.0 * PI * 768.0 * t).toFloat() * 0.30f +
                            sin(2.0 * PI * 1192.0 * t).toFloat() * 0.22f +
                            sin(2.0 * PI * 1845.0 * t).toFloat() * 0.14f) * ringEnv
                        val impact = sin(2.0 * PI * 54.0 * cycleT).toFloat() * exp(-cycleT * 8.0f) * 0.65f
                        (clang + impact) * 0.80f
                    }
                    VfxEffectType.INFINITY_DUST_SNAP -> {
                        // Crisp finger SNAP crack + ethereal cosmic dust wind dissolve
                        val snapCrack = (white * 0.9f + sin(2.0 * PI * 1450.0 * t).toFloat() * 0.5f) * exp(-t * 36.0f)
                        val cosmicDrop = sin(2.0 * PI * (58.0 * exp(-t * 1.6) + 26.0) * t).toFloat() * exp(-t * 1.4f) * 0.65f
                        val dustWind = (white - lp) * 0.32f * (1f - exp(-t * 2.5f)) +
                            sin(2.0 * PI * 740.0 * t).toFloat() * 0.14f * (0.5f + 0.5f * sin(2.0 * PI * 3.0 * t).toFloat())
                        (snapCrack + cosmicDrop + dustWind) * 0.80f
                    }
                    VfxEffectType.SPEEDFORCE_TRAIL -> {
                        // Supersonic Doppler sonic boom + crackling speedster lightning
                        val boom = sin(2.0 * PI * (120.0 * exp(-t * 5.0) + 38.0) * t).toFloat() * exp(-t * 3.2f) * 0.78f
                        val whoosh = lp * 1.5f * (0.6f + 0.4f * sin(2.0 * PI * 9.0 * t).toFloat())
                        val staticCrack = if (rng.nextFloat() > 0.978f) white * 0.8f else 0f
                        (boom + whoosh + staticCrack) * 0.80f
                    }
                    VfxEffectType.ENERGY_CLAWS -> {
                        // Razor-sharp metallic SNIKT! triple-blade unsheathe scrape
                        val cycleT = t % 1.1f
                        val snikt = (sin(2.0 * PI * (1620.0 + 420.0 * cycleT) * t).toFloat() * 0.38f +
                            sin(2.0 * PI * 2480.0 * t).toFloat() * 0.25f +
                            (white - lp) * 0.55f) * exp(-cycleT * 9.0f)
                        val hum = sin(2.0 * PI * 220.0 * t).toFloat() * 0.22f
                        (snikt + hum) * 0.80f
                    }
                    VfxEffectType.COSMIC_GAUNTLET -> {
                        // Majestic 6-gem cosmic chord + pulsing golden energy surge
                        val chord = sin(2.0 * PI * 196.0 * t).toFloat() * 0.26f +
                            sin(2.0 * PI * 293.66 * t).toFloat() * 0.22f +
                            sin(2.0 * PI * 392.0 * t).toFloat() * 0.18f +
                            sin(2.0 * PI * 587.33 * t).toFloat() * (0.14f * (0.6f + 0.4f * sin(2.0 * PI * 3.5 * t).toFloat()))
                        val surge = lp2 * 1.1f
                        (chord + surge) * 0.76f
                    }
                }

                dest[destOffset + k] += (raw * env * volume).coerceIn(-1f, 1f)
            }
        }

        private fun buildWavHeader(dataSize: Int, sampleRate: Int): ByteArray =
            ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray(Charsets.US_ASCII))
                putInt(36 + dataSize)
                put("WAVE".toByteArray(Charsets.US_ASCII))
                put("fmt ".toByteArray(Charsets.US_ASCII))
                putInt(16)
                putShort(1)
                putShort(1)
                putInt(sampleRate)
                putInt(sampleRate * 2)
                putShort(2)
                putShort(16)
                put("data".toByteArray(Charsets.US_ASCII))
                putInt(dataSize)
            }.array()

        fun writeWavFile(file: File, pcmSamples: ShortArray, sampleRate: Int) {
            file.parentFile?.mkdirs()
            val header = buildWavHeader(pcmSamples.size * 2, sampleRate)
            BufferedOutputStream(FileOutputStream(file)).use { out ->
                out.write(header)
                val byteBuf = ByteBuffer.allocate(pcmSamples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
                for (sample in pcmSamples) {
                    byteBuf.putShort(sample)
                }
                out.write(byteBuf.array())
            }
        }
    }
}
