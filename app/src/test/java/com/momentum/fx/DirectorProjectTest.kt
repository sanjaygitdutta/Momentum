package com.momentum.fx

import com.momentum.fx.domain.ClipTransition
import com.momentum.fx.domain.DepthLayerMode
import com.momentum.fx.domain.DirectorProject
import com.momentum.fx.domain.VfxCatalog
import com.momentum.fx.domain.VfxEffectType
import com.momentum.fx.domain.VfxKeyframe
import com.momentum.fx.domain.VfxLayer
import com.momentum.fx.domain.VideoClipItem
import com.momentum.fx.domain.lerpAngleDeg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectorProjectTest {

    @Test
    fun `multi-clip trim split speed and reorder work accurately`() {
        val clip1 = VideoClipItem(
            id = "c1",
            uriString = "content://video/1",
            displayName = "Intro",
            sourceDurationMs = 10_000L
        )
        val clip2 = VideoClipItem(
            id = "c2",
            uriString = "content://video/2",
            displayName = "Action",
            sourceDurationMs = 6_000L
        )

        var proj = DirectorProject(title = "Battle Scene")
            .addClip(clip1)
            .addClip(clip2)

        assertEquals(16_000L, proj.totalDurationMs)

        // Trim first clip to 2s..8s (6s duration)
        proj = proj.trimClip("c1", 2_000L, 8_000L)
        assertEquals(12_000L, proj.totalDurationMs)

        // Apply 0.5x slow-motion to second clip (6s -> 12s effective duration)
        proj = proj.updateClipSpeed("c2", 0.5f)
        assertEquals(18_000L, proj.totalDurationMs)

        // Split first clip at 3s offset inside trimmed clip (source 2s + 3s = 5s)
        proj = proj.splitClipAt("c1", 3_000L)
        assertEquals(3, proj.clips.size)
        assertEquals(5_000L, proj.clips[0].trimEndMs)
        assertEquals(5_000L, proj.clips[1].trimStartMs)
        assertEquals(8_000L, proj.clips[1].trimEndMs)

        // Transition & Reorder
        proj = proj.updateClipTransition("c1", ClipTransition.FIRE_BURST)
        assertEquals(ClipTransition.FIRE_BURST, proj.clips[0].transitionToNext)
        proj = proj.moveClip(0, 2)
        assertEquals("c1", proj.clips[2].id)
    }

    @Test
    fun `vfx layer stacking respects max limit and depth sort order`() {
        var proj = DirectorProject()
        val front = VfxCatalog.templates[0].toInitialLayer("l_front").copy(depthMode = DepthLayerMode.IN_FRONT)
        val behind = VfxCatalog.templates[7].toInitialLayer("l_behind").copy(depthMode = DepthLayerMode.BEHIND_PERSON)
        val wrap = VfxCatalog.templates[8].toInitialLayer("l_wrap").copy(depthMode = DepthLayerMode.WRAP_AROUND)

        proj = proj.addVfxLayer(front).addVfxLayer(behind).addVfxLayer(wrap)
        val active = proj.activeLayersAt(2_000L)
        assertEquals(3, active.size)
        assertEquals(DepthLayerMode.BEHIND_PERSON, active[0].depthMode)
        assertEquals(DepthLayerMode.WRAP_AROUND, active[1].depthMode)
        assertEquals(DepthLayerMode.IN_FRONT, active[2].depthMode)

        // Enforces max 12 storyline layers while capping active GPU slots at 5
        repeat(15) { idx ->
            proj = proj.addVfxLayer(VfxCatalog.templates[0].toInitialLayer("extra_$idx"))
        }
        assertEquals(DirectorProject.MAX_VFX_LAYERS, proj.vfxLayers.size)
        assertEquals(DirectorProject.MAX_SIMULTANEOUS_GPU_LAYERS, proj.activeLayersAt(2_000L).size)
    }

    @Test
    fun `long-form storylines extend cleanly up to 5 minutes with looping`() {
        val baseLayer = VfxCatalog.findById("meteor_strike")!!.toInitialLayer("long_fx", 0L, 10_000L)
        var proj = DirectorProject(title = "3-Minute Short Film", vfxLayers = listOf(baseLayer))

        // Extend by 2 minutes (120s -> 130s total)
        proj = proj.extendLayerDuration("long_fx", 120_000L)
        assertEquals(130_000L, proj.totalDurationMs)
        val sampledAtTwoMin = proj.activeLayersAt(120_000L)
        assertEquals(1, sampledAtTwoMin.size)
        assertEquals(120f, sampledAtTwoMin.first().localTimeSec, 0.1f)

        // Clamp safely at 5-minute ceiling
        proj = proj.extendLayerDuration("long_fx", 500_000L)
        assertEquals(DirectorProject.LONG_FORM_MAX_DURATION_MS, proj.totalDurationMs)
    }

    @Test
    fun `clipAtTimelineMs resolves sequential merged clips with trim and speed accurately`() {
        val clip1 = VideoClipItem(
            id = "c1",
            uriString = "content://v/1",
            displayName = "Scene 1",
            sourceDurationMs = 10_000L,
            trimStartMs = 2_000L,
            trimEndMs = 6_000L, // 4s trimmed -> at 1.0x = 4s
            speed = 1.0f
        )
        val clip2 = VideoClipItem(
            id = "c2",
            uriString = "content://v/2",
            displayName = "Scene 2",
            sourceDurationMs = 10_000L,
            trimStartMs = 1_000L,
            trimEndMs = 5_000L, // 4s trimmed -> at 0.5x slow-mo = 8s effective
            speed = 0.5f
        )
        val proj = DirectorProject(clips = listOf(clip1, clip2))

        val at1s = proj.clipAtTimelineMs(1_000L)!!
        assertEquals("c1", at1s.first.id)
        assertEquals(3_000L, at1s.second)

        val at6s = proj.clipAtTimelineMs(6_000L)!! // 2s into clip2 -> 2s * 0.5x = 1s after trimStart (1s + 1s = 2s)
        assertEquals("c2", at6s.first.id)
        assertEquals(2_000L, at6s.second)
    }

    @Test
    fun `keyframe interpolation smoothly tracks anchor scale and shortest-path angle`() {
        val layer = VfxLayer(
            id = "kf_layer",
            templateId = "laser_sword",
            name = "Plasma Saber",
            effectType = VfxEffectType.LASER_SWORD,
            startTimeMs = 0L,
            endTimeMs = 4_000L,
            keyframes = listOf(
                VfxKeyframe(timeMs = 1_000L, anchorX = 0.2f, anchorY = 0.3f, scale = 1.0f, rotationDeg = 350f),
                VfxKeyframe(timeMs = 3_000L, anchorX = 0.8f, anchorY = 0.7f, scale = 2.0f, rotationDeg = 10f)
            )
        )

        val mid = layer.sampleAt(2_000L)
        assertNotNull(mid)
        assertEquals(0.5f, mid!!.anchorX, 0.01f)
        assertEquals(0.5f, mid.anchorY, 0.01f)
        assertEquals(1.5f, mid.scale, 0.01f)
        // Shortest path between 350 deg and 10 deg passes through 360/0 deg
        assertEquals(360f, mid.rotationDeg, 0.5f)
        assertEquals(0f, lerpAngleDeg(350f, 10f, 0.5f) % 360f, 0.01f)

        // Out of time range returns null
        assertNull(layer.sampleAt(4_500L))
        assertTrue(mid.envelopeAlpha > 0.95f)
    }
}
