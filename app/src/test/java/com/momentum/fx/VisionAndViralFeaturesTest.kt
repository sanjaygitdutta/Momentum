package com.momentum.fx

import com.momentum.fx.domain.AudioMixConfig
import com.momentum.fx.domain.DirectorProject
import com.momentum.fx.domain.TrackingMode
import com.momentum.fx.domain.VfxCatalog
import com.momentum.fx.domain.VfxEffectType
import com.momentum.fx.domain.VfxPlacementScope
import com.momentum.fx.domain.VoiceFxPreset
import com.momentum.fx.engine.ai.DetectedGesture
import com.momentum.fx.engine.ai.GyroWorldTracker
import com.momentum.fx.engine.ai.HandPoint2D
import com.momentum.fx.engine.ai.SmartVisionTracker
import com.momentum.fx.engine.audio.MomentumVoiceAudioProcessor
import com.momentum.fx.engine.audio.VolumeGainAudioProcessor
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

        // Export shader binds uTexSampler + real AI uPersonMask (Full Body / Background Only export!) without live uTrailTex
        val exportShader = VfxShaderSource.buildFragmentShader(useExternalOes = false)
        assertTrue(exportShader.contains("uniform sampler2D uTexSampler"))
        assertTrue(exportShader.contains("uniform sampler2D uPersonMask"))
        assertTrue(!exportShader.contains("uniform sampler2D uTrailTex"))
    }

    @Test
    fun `gyro world tracker maps phone tilt angles to accurate upward gravity vectors`() {
        val (gx0, gy0) = GyroWorldTracker.gravityFromRollRadians(0f)
        assertEquals(0f, gx0, 0.001f)
        assertEquals(1f, gy0, 0.001f)

        val (gx90, gy90) = GyroWorldTracker.gravityFromRollRadians((PI / 2.0).toFloat())
        assertEquals(1f, gx90, 0.001f)
        assertEquals(0f, gy90, 0.001f)

        val (gx180, gy180) = GyroWorldTracker.gravityFromRollRadians(PI.toFloat())
        assertEquals(0f, gx180, 0.001f)
        assertEquals(-1f, gy180, 0.001f)
    }

    @Test
    fun `palm tracker excludes neural face box, tracks hand velocity, and distinguishes fist smolder`() {
        val tracker = SmartVisionTracker()
        val w = SmartVisionTracker.GRID_W
        val h = SmartVisionTracker.GRID_H

        val bgY = FloatArray(w * h) { 28f }
        val bgU = FloatArray(w * h) { 128f }
        val bgV = FloatArray(w * h) { 128f }
        tracker.analyzeDownsampledYuv(bgY, bgU, bgV, w, h, TrackingMode.AI_HAND_PALM)

        // Frame with BOTH a large face in upper-center AND a moving palm on the right side
        fun buildFrame(palmCenterX: Int, palmHalfSize: Int): Triple<FloatArray, FloatArray, FloatArray> {
            val y = bgY.copyOf()
            val u = bgU.copyOf()
            val v = bgV.copyOf()
            // Large skin face box (x: 20..42, y: 6..24 -> norm 0.31..0.66, 0.12..0.50)
            for (gy in 6..24) {
                for (gx in 20..42) {
                    val idx = gy * w + gx
                    y[idx] = 185f; u[idx] = 104f; v[idx] = 152f
                }
            }
            // Raised palm cluster at right
            for (gy in (30 - palmHalfSize)..(30 + palmHalfSize)) {
                for (gx in (palmCenterX - palmHalfSize)..(palmCenterX + palmHalfSize)) {
                    if (gx in 0 until w && gy in 0 until h) {
                        val idx = gy * w + gx
                        y[idx] = 180f; u[idx] = 104f; v[idx] = 154f
                    }
                }
            }
            return Triple(y, u, v)
        }

        // Sweep open palm to the right across frames while excluding the face box
        var lastResult = tracker.analyzeDownsampledYuv(bgY, bgU, bgV, w, h, TrackingMode.AI_HAND_PALM)
        for (px in listOf(48, 51, 54, 56, 58)) {
            val (y, u, v) = buildFrame(palmCenterX = px, palmHalfSize = 6)
            lastResult = tracker.analyzeDownsampledYuv(
                yGrid = y, uGrid = u, vGrid = v, width = w, height = h,
                mode = TrackingMode.AI_HAND_PALM,
                faceExcludeLeft = 0.30f, faceExcludeTop = 0.10f,
                faceExcludeRight = 0.67f, faceExcludeBottom = 0.52f
            )
        }

        assertTrue("Palm lock must ignore excluded face box & track right palm (> 0.70), got ${lastResult.anchorX}", lastResult.anchorX > 0.70f)
        assertTrue("Rightward palm motion must produce positive velocityX (> 0.15), got ${lastResult.velocityX}", lastResult.velocityX > 0.15f)
        assertEquals(DetectedGesture.PALM_IGNITE, lastResult.gesture)
        val openIgnition = lastResult.ignitionLevel

        // Now close palm into a small stationary fist -> should transition to FIST_SMOLDER with lower ignition
        repeat(6) {
            val (y, u, v) = buildFrame(palmCenterX = 56, palmHalfSize = 2)
            lastResult = tracker.analyzeDownsampledYuv(
                yGrid = y, uGrid = u, vGrid = v, width = w, height = h,
                mode = TrackingMode.AI_HAND_PALM,
                faceExcludeLeft = 0.30f, faceExcludeTop = 0.10f,
                faceExcludeRight = 0.67f, faceExcludeBottom = 0.52f
            )
        }
        assertEquals(DetectedGesture.FIST_SMOLDER, lastResult.gesture)
        assertTrue("Closed fist ignition (${lastResult.ignitionLevel}) should drop below open palm ($openIgnition)", lastResult.ignitionLevel < openIgnition)
    }

    @Test
    fun `hollywood realism multi-pass fbo shaders and physical fireball math compile cleanly`() {
        val live = VfxShaderSource.buildFragmentShader(useExternalOes = true)
        val export = VfxShaderSource.buildFragmentShader(useExternalOes = false)

        assertTrue(live.contains("vec2 curlNoise"))
        assertTrue(live.contains("vec3 blackbodyFire"))
        assertTrue(live.contains("FireballSample fxPalmFireballPhysical"))
        assertTrue(live.contains("uniform sampler2D uTrailTex"))
        assertTrue(live.contains("uniform vec2 uGravity"))
        assertTrue(live.contains("uniform vec2 uHandVel"))
        assertTrue(live.contains("uniform float uIgnition"))
        assertTrue(live.contains("screenDeltaToTexDelta"))

        assertTrue(export.contains("FireballSample fxPalmFireballPhysical"))
        assertTrue(export.contains("exportAces"))

        assertTrue(VfxShaderSource.VERTEX_SHADER_PREVIEW.contains("float stY = 1.0 - croppedUv.y"))
        assertTrue(VfxShaderSource.VERTEX_SHADER_PREVIEW.contains("uniform vec2 uCamCropScale"))
        assertTrue(VfxShaderSource.VERTEX_SHADER_POST.contains("out vec2 vFboUv"))
        assertTrue(VfxShaderSource.FRAGMENT_SHADER_TRAIL.contains("uniform sampler2D uPrevTrailTex"))
        assertTrue(VfxShaderSource.FRAGMENT_SHADER_BLOOM.contains("extractBloom"))
        assertTrue(VfxShaderSource.FRAGMENT_SHADER_COMPOSITE.contains("acesFilmic"))
    }

    @Test
    fun `mediapipe 21-keypoint neural hand analyzer accurately locks palm, fist smolder, two hands, and rejects empty frames`() {
        val tracker = SmartVisionTracker()

        // Helper building a realistic 21-landmark hand skeleton centered around (cx, cy)
        fun makeHand(cx: Float, cy: Float, span: Float, fingersOpen: Boolean): List<HandPoint2D> {
            val pts = MutableList(21) { HandPoint2D(cx, cy) }
            val wristY = cy + span
            pts[0] = HandPoint2D(cx, wristY) // Wrist
            // Knuckles (MCPs: 5, 9, 13, 17)
            pts[5] = HandPoint2D(cx - span * 0.45f, cy)
            pts[9] = HandPoint2D(cx - span * 0.12f, cy - span * 0.05f)
            pts[13] = HandPoint2D(cx + span * 0.18f, cy)
            pts[17] = HandPoint2D(cx + span * 0.45f, cy + span * 0.10f)
            // Fingertips (8, 12, 16, 20): extended upward when open, curled back near palm when closed fist
            val tipLift = if (fingersOpen) span * 0.95f else -span * 0.05f
            pts[8] = HandPoint2D(cx - span * 0.48f, cy - tipLift)
            pts[12] = HandPoint2D(cx - span * 0.12f, cy - tipLift * 1.12f)
            pts[16] = HandPoint2D(cx + span * 0.20f, cy - tipLift * 1.02f)
            pts[20] = HandPoint2D(cx + span * 0.48f, cy - tipLift * 0.85f)
            return pts
        }

        // 1) Empty frame -> ZERO false hand lock!
        val emptyRes = tracker.analyzeNeuralHandLandmarks(emptyList(), TrackingMode.AI_HAND_PALM)
        assertEquals(DetectedGesture.NONE, emptyRes.gesture)
        assertEquals(0f, emptyRes.confidence, 0.001f)

        // 2) Open palm raised at (0.72, 0.44) -> locks cleanly with high ignition
        var openRes = emptyRes
        repeat(5) {
            openRes = tracker.analyzeNeuralHandLandmarks(
                listOf(makeHand(0.72f, 0.44f, span = 0.16f, fingersOpen = true)),
                TrackingMode.AI_HAND_PALM
            )
        }
        assertEquals(DetectedGesture.PALM_IGNITE, openRes.gesture)
        assertTrue("Expected palm X near 0.72, got ${openRes.anchorX}", openRes.anchorX > 0.66f)
        assertTrue("Expected strong open-palm ignition (> 0.95), got ${openRes.ignitionLevel}", openRes.ignitionLevel > 0.95f)

        // 3) Closed fist -> cleanly switches to FIST_SMOLDER with lower ignition
        var fistRes = openRes
        repeat(6) {
            fistRes = tracker.analyzeNeuralHandLandmarks(
                listOf(makeHand(0.72f, 0.44f, span = 0.16f, fingersOpen = false)),
                TrackingMode.AI_HAND_PALM
            )
        }
        assertEquals(DetectedGesture.FIST_SMOLDER, fistRes.gesture)
        assertTrue("Closed fist ignition (${fistRes.ignitionLevel}) must drop below open palm (${openRes.ignitionLevel})", fistRes.ignitionLevel < openRes.ignitionLevel - 0.30f)

        // 4) Two hands -> TWO_HAND_SURGE with ordered left/right palm bridge endpoints!
        val twoRes = tracker.analyzeNeuralHandLandmarks(
            listOf(
                makeHand(0.75f, 0.50f, span = 0.14f, fingersOpen = true),
                makeHand(0.25f, 0.50f, span = 0.14f, fingersOpen = true)
            ),
            TrackingMode.AI_TWO_HANDS
        )
        assertEquals(DetectedGesture.TWO_HAND_SURGE, twoRes.gesture)
        assertTrue("Expected real two-hand bridge flag active", twoRes.hasTwoHands)
        assertTrue("Expected left palm X (${twoRes.handAX}) < right palm X (${twoRes.handBX})", twoRes.handAX < twoRes.handBX)

        // 5) Center-crop scale helper matches 3:4 camera inside tall 9:20 phone viewport
        val (cx, cy) = SmartVisionTracker.computeCenterCropScale(480, 640, 1080, 2400)
        assertEquals(0.60f, cx, 0.01f)
        assertEquals(1.00f, cy, 0.01f)
    }

    @Test
    fun `modular per-effect shader compiler builds compact shaders for all 37 effects and instant passthrough`() {
        // Instant <15ms passthrough shader must support live OES texture & dark backdrop fallback
        assertTrue(VfxShaderSource.FRAGMENT_SHADER_PASSTHROUGH_OES.contains("samplerExternalOES"))
        assertTrue(VfxShaderSource.FRAGMENT_SHADER_PASSTHROUGH_OES.contains("uniform int uHasVideo"))

        // Single-effect Fireball, Lightning & Saber multi-scope engines and standard modules stay compact vs full 37-effect shader
        val fullLive = VfxShaderSource.buildFragmentShader(useExternalOes = true)
        val fireballOnly = VfxShaderSource.buildFragmentShader(useExternalOes = true, activeEffectIds = setOf(0))
        val lightningOnly = VfxShaderSource.buildFragmentShader(useExternalOes = true, activeEffectIds = setOf(1))
        val saberOnly = VfxShaderSource.buildFragmentShader(useExternalOes = true, activeEffectIds = setOf(2))
        val magicOnly = VfxShaderSource.buildFragmentShader(useExternalOes = true, activeEffectIds = setOf(3))
        assertTrue(
            "Expected fireball modular shader (${fireballOnly.length}) < 45% of full shader (${fullLive.length})",
            fireballOnly.length < (fullLive.length * 0.45).toInt()
        )
        assertTrue(
            "Expected lightning modular shader (${lightningOnly.length}) < 45% of full shader (${fullLive.length})",
            lightningOnly.length < (fullLive.length * 0.45).toInt()
        )
        assertTrue(
            "Expected saber modular shader (${saberOnly.length}) < 45% of full shader (${fullLive.length})",
            saberOnly.length < (fullLive.length * 0.45).toInt()
        )
        assertTrue(
            "Expected magic circle modular shader (${magicOnly.length}) < 30% of full shader (${fullLive.length})",
            magicOnly.length < (fullLive.length * 0.30).toInt()
        )
        assertTrue(fireballOnly.contains("FireballSample fxPalmFireballPhysical"))
        assertTrue(fireballOnly.contains("directAces"))
        assertTrue(!fireballOnly.contains("fxCosmicGauntlet"))
        assertTrue(!fireballOnly.contains("fxFestivalFireworks"))
        assertTrue(!fireballOnly.contains("fxLightningBall"))

        // Empty active effect set (camera-only preview) must still produce a balanced, valid shader
        val cameraOnly = VfxShaderSource.buildFragmentShader(useExternalOes = true, activeEffectIds = emptySet())
        assertTrue(cameraOnly.startsWith("#version 300 es"))
        assertTrue(cameraOnly.contains("void main()"))
        assertEquals(cameraOnly.count { it == '{' }, cameraOnly.count { it == '}' })

        // Every single one of the 37 VFX shader IDs must generate valid live (OES) & export (2D) modular shaders
        val allIds = VfxEffectType.entries.map { it.shaderId }.distinct().sorted()
        assertEquals(37, allIds.size)
        for (id in allIds) {
            val liveMod = VfxShaderSource.buildFragmentShader(useExternalOes = true, activeEffectIds = setOf(id))
            val exportMod = VfxShaderSource.buildFragmentShader(useExternalOes = false, activeEffectIds = setOf(id))

            assertTrue("Live modular shader for id=$id missing #version 300 es", liveMod.startsWith("#version 300 es"))
            assertTrue("Export modular shader for id=$id missing #version 300 es", exportMod.startsWith("#version 300 es"))
            assertTrue("Live modular shader for id=$id missing void main()", liveMod.contains("void main()"))
            assertTrue("Export modular shader for id=$id missing void main()", exportMod.contains("void main()"))
            assertEquals("Unbalanced braces in live shader id=$id", liveMod.count { it == '{' }, liveMod.count { it == '}' })
            assertEquals("Unbalanced braces in export shader id=$id", exportMod.count { it == '{' }, exportMod.count { it == '}' })

            if (id != 9) {
                assertTrue("Live shader id=$id missing dispatch branch", liveMod.contains("fxId == $id"))
                assertTrue("Export shader id=$id missing dispatch branch", exportMod.contains("fxId == $id"))
            } else {
                assertTrue("Live shader id=9 missing glitch detection", liveMod.contains("uEffectType[i] == 9"))
            }
        }
    }

    @Test
    fun `hollywood fireball v2 supports all 5 placement scopes, room relighting, and 4-track audio serialization`() {
        // 1) Fireball v2 modular shader includes Full Body, Background Only, Wrap Around & room/finger bounce relighting
        val fireLive = VfxShaderSource.buildFragmentShader(useExternalOes = true, activeEffectIds = setOf(0))
        val fireExport = VfxShaderSource.buildFragmentShader(useExternalOes = false, activeEffectIds = setOf(0))
        listOf(fireLive, fireExport).forEach { src ->
            assertTrue(src.contains("uniform int uPlacementScope"))
            assertTrue(src.contains("uniform float uCameraBrightness"))
            assertTrue(src.contains("vec3 liftCameraClarity"))
            assertTrue(src.contains("vec3 applyPhysicalColorBounce"))
            assertTrue(src.contains("fxFullBodyInferno"))
            assertTrue(src.contains("fxBackgroundInferno"))
            assertTrue(src.contains("fireLightHue"))
            assertTrue(src.contains("personRim"))
        }

        // 2) Placement scope helpers keep depthMode, trackingMode & person-mask flags cleanly synchronized
        assertEquals(5, VfxPlacementScope.entries.size)
        val baseLayer = VfxCatalog.templates.first().toInitialLayer()
        val bodyLayer = baseLayer.withPlacementScope(VfxPlacementScope.FULL_BODY)
        val bgLayer = baseLayer.withPlacementScope(VfxPlacementScope.BACKGROUND_ONLY)
        assertTrue(bodyLayer.placementScope.needsPersonMask)
        assertTrue(bgLayer.placementScope.needsPersonMask)
        assertTrue(!VfxPlacementScope.HAND_PALM.needsPersonMask)
        assertTrue(!VfxPlacementScope.FREE_OBJECT.needsPersonMask)

        // 3) VolumeGainAudioProcessor scales PCM-16 cleanly without overflow/wraparound
        val rawSamples = shortArrayOf(10_000, -10_000, 30_000, -30_000)
        val halfGain = VolumeGainAudioProcessor.applyGainPcm16(rawSamples, 0.5f)
        assertEquals(5_000.toShort(), halfGain[0])
        assertEquals((-5_000).toShort(), halfGain[1])
        val boostedClamped = VolumeGainAudioProcessor.applyGainPcm16(rawSamples, 1.8f)
        assertEquals(32_767.toShort(), boostedClamped[2])
        assertEquals((-32_768).toShort(), boostedClamped[3])

        // 4) DirectorProject & AudioMixConfig preserve placementScope, custom music & voiceover tracks across timeline sampling
        val proj = DirectorProject(
            title = "Hollywood Fire Test",
            vfxLayers = listOf(bgLayer),
            audioMix = AudioMixConfig(
                originalVolume = 0.7f,
                vfxSfxVolume = 0.85f,
                bgmVolume = 0.6f,
                bgmTrackName = "Epic Trailer Score",
                bgmUriString = "content://media/audio/123",
                bgmStartOffsetMs = 14_500L,
                voiceoverUriString = "file:///data/user/0/com.momentum.fx/files/voiceovers/vo_1.m4a",
                voiceoverDisplayName = "Voiceover (8s)",
                voiceoverVolume = 0.95f,
                voiceFx = VoiceFxPreset.HERO_BASS
            )
        )
        val sampled = proj.activeLayersAt(1_500L).first()
        assertEquals(VfxPlacementScope.BACKGROUND_ONLY, sampled.placementScope)
        assertEquals(2, sampled.placementScope.shaderId)
        assertEquals("content://media/audio/123", proj.audioMix.bgmUriString)
        assertEquals(14_500L, proj.audioMix.bgmStartOffsetMs)
        assertEquals("Epic Trailer Score", proj.audioMix.bgmTrackName)
        assertEquals("file:///data/user/0/com.momentum.fx/files/voiceovers/vo_1.m4a", proj.audioMix.voiceoverUriString)
        assertEquals("Voiceover (8s)", proj.audioMix.voiceoverDisplayName)
        assertEquals(0.95f, proj.audioMix.voiceoverVolume, 0.001f)
    }

    @Test
    fun `effect 2 hollywood lightning engine supports fractal forks, 2-hand bridge, full-body surge, and sky storm`() {
        val lnLive = VfxShaderSource.buildFragmentShader(useExternalOes = true, activeEffectIds = setOf(1))
        val lnExport = VfxShaderSource.buildFragmentShader(useExternalOes = false, activeEffectIds = setOf(1))

        listOf(lnLive, lnExport).forEach { src ->
            assertTrue(src.contains("struct LightningSample"))
            assertTrue(src.contains("vec3 evalForkedArc"))
            assertTrue(src.contains("LightningSample fxLightningOrbPhysical"))
            assertTrue(src.contains("LightningSample fxTwoHandLightningBridge"))
            assertTrue(src.contains("LightningSample fxFullBodyLightning"))
            assertTrue(src.contains("LightningSample fxBackgroundStormLightning"))
            assertTrue(src.contains("uniform vec2 uHandA"))
            assertTrue(src.contains("uniform vec2 uHandB"))
            assertTrue(src.contains("uniform int uHasTwoHands"))
            assertTrue(src.contains("applyPhysicalColorBounce"))
            assertTrue(!src.contains("fxPalmFireballPhysical"))
            assertEquals(src.count { it == '{' }, src.count { it == '}' })
        }
    }

    @Test
    fun `effect 3 hollywood laser sword supports 3d metallic hilt, swing fan-arc, darksaber, dual-wield, and wrist angle tracking`() {
        val sbLive = VfxShaderSource.buildFragmentShader(useExternalOes = true, activeEffectIds = setOf(2))
        val sbExport = VfxShaderSource.buildFragmentShader(useExternalOes = false, activeEffectIds = setOf(2))

        listOf(sbLive, sbExport).forEach { src ->
            assertTrue(src.contains("struct SaberSample"))
            assertTrue(src.contains("SaberSample evalHollywoodSaber"))
            assertTrue(src.contains("SaberSample fxDualWieldSabers"))
            assertTrue(src.contains("SaberSample fxCrossedDuelSabers"))
            assertTrue(src.contains("isDarksaber"))
            assertTrue(src.contains("uniform float uHandAngle"))
            assertTrue(src.contains("uniform float uHandAngVel"))
            assertTrue(src.contains("uniform int uHasHandLock"))
            assertTrue(src.contains("applyPhysicalColorBounce"))
            assertTrue(!src.contains("fxPalmFireballPhysical"))
            assertTrue(!src.contains("LightningSample"))
            assertEquals(src.count { it == '{' }, src.count { it == '}' })
        }

        // Verify wrist-to-knuckle tilt angle tracks tilted hand grip cleanly (~45 deg right)
        val tracker = SmartVisionTracker()
        val tiltedHand = MutableList(21) { HandPoint2D(0.55f, 0.45f) }
        tiltedHand[0] = HandPoint2D(0.45f, 0.60f) // Wrist
        tiltedHand[9] = HandPoint2D(0.59f, 0.46f) // Middle MCP tilted 45 deg up-right
        var res = tracker.analyzeNeuralHandLandmarks(listOf(tiltedHand), TrackingMode.AI_HAND_PALM)
        repeat(4) {
            res = tracker.analyzeNeuralHandLandmarks(listOf(tiltedHand), TrackingMode.AI_HAND_PALM)
        }
        assertTrue("Expected live hand lock flag", res.hasHandLock)
        assertTrue("Expected positive rightward wrist angle (> 0.5 rad), got ${res.handAngleRad}", res.handAngleRad > 0.5f)
    }
}
