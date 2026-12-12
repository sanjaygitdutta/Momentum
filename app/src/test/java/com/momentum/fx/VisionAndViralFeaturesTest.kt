package com.momentum.fx

import com.momentum.fx.domain.TrackingMode
import com.momentum.fx.domain.VoiceFxPreset
import com.momentum.fx.engine.ai.DetectedGesture
import com.momentum.fx.engine.ai.SmartVisionTracker
import com.momentum.fx.engine.audio.MomentumVoiceAudioProcessor
import com.momentum.fx.engine.gl.MomentumGlEffect
import com.momentum.fx.engine.gl.VfxShaderSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class VisionAndViralFeaturesTest {

    @Test
    fun `smart vision tracker locks onto moving skin palm and builds foreground mask`() {
        val tracker = SmartVisionTracker()
        val w = SmartVisionTracker.GRID_W
        val h = SmartVisionTracker.GRID_H

        // Neutral dark background frame first
        val bgY = FloatArray(w * h) { 30f }
        val bgU = FloatArray(w * h) { 128f }
        val bgV = FloatArray(w * h) { 128f }
        tracker.analyzeDownsampledYuv(bgY, bgU, bgV, w, h, TrackingMode.AI_HAND_PALM)

        // Frame 2..6: Moving skin-tone palm cluster at right-upper quadrant (x ~ 0.78, y ~ 0.35)
        val y2 = bgY.copyOf()
        val u2 = bgU.copyOf()
        val v2 = bgV.copyOf()
        for (gy in 12..24) {
            for (gx in 44..56) {
                val idx = gy * w + gx
                y2[idx] = 175f
                u2[idx] = 105f // YCbCr skin range (77..127)
                v2[idx] = 154f // YCbCr skin range (133..176)
            }
        }

        var result = tracker.analyzeDownsampledYuv(y2, u2, v2, w, h, TrackingMode.AI_HAND_PALM)
        repeat(4) {
            result = tracker.analyzeDownsampledYuv(y2, u2, v2, w, h, TrackingMode.AI_HAND_PALM)
        }

        assertTrue("Expected anchorX to move right toward palm (> 0.62), got ${result.anchorX}", result.anchorX > 0.62f)
        assertTrue("Expected anchorY to move up toward palm (< 0.45), got ${result.anchorY}", result.anchorY < 0.45f)
        assertTrue("Expected positive tracking confidence", result.confidence > 0.3f)
        assertEquals(DetectedGesture.PALM_IGNITE, result.gesture)

        // Foreground person mask should be bright at palm center and dark at background corner
        val palmMaskByte = result.personMaskBytes[18 * w + 50].toInt() and 0xFF
        val cornerMaskByte = result.personMaskBytes[2 * w + 2].toInt() and 0xFF
        assertTrue("Expected foreground mask brighter at palm ($palmMaskByte) than corner ($cornerMaskByte)", palmMaskByte > cornerMaskByte + 60)
    }

    @Test
    fun `smart vision tracker detects two-hand energy spread gesture`() {
        val tracker = SmartVisionTracker()
        val w = SmartVisionTracker.GRID_W
        val h = SmartVisionTracker.GRID_H

        val y = FloatArray(w * h) { 25f }
        val u = FloatArray(w * h) { 128f }
        val v = FloatArray(w * h) { 128f }
        tracker.analyzeDownsampledYuv(y, u, v, w, h, TrackingMode.AI_TWO_HANDS)

        // Left hand + Right hand clusters
        for (gy in 18..30) {
            for (gx in 8..18) {
                val idx = gy * w + gx
                y[idx] = 170f; u[idx] = 104f; v[idx] = 152f
            }
            for (gx in 46..56) {
                val idx = gy * w + gx
                y[idx] = 170f; u[idx] = 104f; v[idx] = 152f
            }
        }

        val res = tracker.analyzeDownsampledYuv(y, u, v, w, h, TrackingMode.AI_TWO_HANDS)
        assertEquals(DetectedGesture.TWO_HAND_SURGE, res.gesture)
        assertTrue("Expected noticeable two-hand spread impulse", res.gestureImpulse > 0.4f)
    }

    @Test
    fun `voice changer dsp presets transform audio cleanly without clipping or silence`() {
        val sampleRate = 22_050
        val input = ShortArray(sampleRate / 2) { i ->
            (sin(2.0 * PI * 220.0 * i / sampleRate) * 14_000.0).toInt().toShort()
        }

        VoiceFxPreset.entries.forEach { preset ->
            val out = MomentumVoiceAudioProcessor.processPcm16(input, sampleRate, preset)
            assertEquals(input.size, out.size)
            val peak = out.maxOf { abs(it.toInt()) }
            assertTrue("Voice preset $preset produced silent output", peak > 1_000)

            if (preset != VoiceFxPreset.ORIGINAL) {
                var diffSum = 0L
                for (i in input.indices) {
                    diffSum += abs(input[i] - out[i])
                }
                assertNotEquals("Voice preset $preset did not modify waveform", 0L, diffSum)
            }
        }
    }

    @Test
    fun `viral breakdown reel split wipe curve sweeps raw to full vfx cleanly`() {
        val total = 10_000L
        assertEquals(1.0f, MomentumGlEffect.computeBreakdownSplitPosition(1_000L, total, enabled = false), 0.001f)
        assertEquals(0.0f, MomentumGlEffect.computeBreakdownSplitPosition(1_000L, total, enabled = true), 0.001f)
        assertEquals(0.5f, MomentumGlEffect.computeBreakdownSplitPosition(3_300L, total, enabled = true), 0.02f)
        assertEquals(1.0f, MomentumGlEffect.computeBreakdownSplitPosition(7_500L, total, enabled = true), 0.001f)
    }

    @Test
    fun `gpu shaders contain thermal cctv anime ground scorch clone seam and clean mask binding`() {
        val liveShader = VfxShaderSource.buildFragmentShader(useExternalOes = true)
        assertTrue(liveShader.contains("uniform sampler2D uPersonMask"))
        assertTrue(liveShader.contains("uniform int uHudMode"))
        assertTrue(liveShader.contains("uniform int uGroundScorch"))
        assertTrue(liveShader.contains("uniform int uCloneDuel"))
        assertTrue(liveShader.contains("Security CCTV Night-Vision"))
        assertTrue(liveShader.contains("Military Drone FLIR Thermal"))
        assertTrue(liveShader.contains("Anime Impact Frame"))

        // Export shader uses single sampler2D uTexSampler without unbound uPersonMask sampler
        val exportShader = VfxShaderSource.buildFragmentShader(useExternalOes = false)
        assertTrue(exportShader.contains("uniform sampler2D uTexSampler"))
        assertTrue(!exportShader.contains("uniform sampler2D uPersonMask"))
    }
}
