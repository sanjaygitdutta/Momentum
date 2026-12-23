package com.momentum.fx.domain

import java.util.UUID

data class VfxKeyframe(
    val timeMs: Long,
    val anchorX: Float,
    val anchorY: Float,
    val scale: Float = 1.0f,
    val rotationDeg: Float = 0f
)

data class SampledVfxState(
    val layerId: String,
    val effectType: VfxEffectType,
    val anchorX: Float,
    val anchorY: Float,
    val scale: Float,
    val rotationDeg: Float,
    val intensity: Float,
    val colorHex: Long,
    val secondaryColorHex: Long,
    val glowSpill: Float,
    val cameraShake: Float,
    val depthMode: DepthLayerMode,
    val placementScope: VfxPlacementScope = VfxPlacementScope.HAND_PALM,
    val localTimeSec: Float,
    val envelopeAlpha: Float
)

data class VfxLayer(
    val id: String = "vfx_${UUID.randomUUID().toString().take(8)}",
    val templateId: String,
    val name: String,
    val effectType: VfxEffectType,
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 10_000L,
    val anchorX: Float = 0.5f,
    val anchorY: Float = 0.5f,
    val scale: Float = 1.0f,
    val rotationDeg: Float = 0f,
    val intensity: Float = 0.92f,
    val colorHex: Long = 0xFFFF6A1A,
    val secondaryColorHex: Long = 0xFFFFD056,
    val glowSpill: Float = 0.6f,
    val cameraShake: Float = 0.15f,
    val depthMode: DepthLayerMode = DepthLayerMode.IN_FRONT,
    val trackingMode: TrackingMode = TrackingMode.MANUAL_PIN,
    val placementScope: VfxPlacementScope = VfxPlacementScope.HAND_PALM,
    val isEnabled: Boolean = true,
    /**
     * Enables multi-minute storylines (2–5+ min): when true, procedural cycles sustain/loop seamlessly
     * across any layer duration instead of cutting off after a short clip.
     */
    val loopEffect: Boolean = true,
    val keyframes: List<VfxKeyframe> = emptyList()
) {
    val durationMs: Long
        get() = (endTimeMs - startTimeMs).coerceAtLeast(250L)

    fun withPlacementScope(scope: VfxPlacementScope): VfxLayer = copy(
        placementScope = scope,
        depthMode = scope.defaultDepthMode,
        trackingMode = scope.defaultTrackingMode
    )

    fun sampleAt(timeMs: Long): SampledVfxState? {
        if (!isEnabled || timeMs < startTimeMs || timeMs > endTimeMs) return null

        val localMs = (timeMs - startTimeMs).coerceAtLeast(0L)
        val fadeWindowMs = minOf(300L, durationMs / 4L).coerceAtLeast(1L)
        val fadeIn = (localMs.toFloat() / fadeWindowMs.toFloat()).coerceIn(0f, 1f)
        val fadeOut = ((endTimeMs - timeMs).toFloat() / fadeWindowMs.toFloat()).coerceIn(0f, 1f)
        val envelope = smoothStepFraction(minOf(fadeIn, fadeOut))
        val effectiveLocalSec = if (loopEffect) {
            localMs / 1000f
        } else {
            (localMs / 1000f).coerceAtMost(12.0f)
        }

        if (keyframes.isEmpty()) {
            return SampledVfxState(
                layerId = id,
                effectType = effectType,
                anchorX = anchorX,
                anchorY = anchorY,
                scale = scale,
                rotationDeg = rotationDeg,
                intensity = intensity,
                colorHex = colorHex,
                secondaryColorHex = secondaryColorHex,
                glowSpill = glowSpill,
                cameraShake = cameraShake,
                depthMode = depthMode,
                placementScope = placementScope,
                localTimeSec = effectiveLocalSec,
                envelopeAlpha = envelope
            )
        }

        val sorted = keyframes.sortedBy { it.timeMs }
        val (x, y, s, rot) = when {
            timeMs <= sorted.first().timeMs -> {
                val first = sorted.first()
                Quad(first.anchorX, first.anchorY, first.scale, first.rotationDeg)
            }
            timeMs >= sorted.last().timeMs -> {
                val last = sorted.last()
                Quad(last.anchorX, last.anchorY, last.scale, last.rotationDeg)
            }
            else -> {
                val nextIdx = sorted.indexOfFirst { it.timeMs >= timeMs }.coerceAtLeast(1)
                val prev = sorted[nextIdx - 1]
                val next = sorted[nextIdx]
                val span = (next.timeMs - prev.timeMs).coerceAtLeast(1L).toFloat()
                val rawT = (timeMs - prev.timeMs).toFloat() / span
                val eased = smoothStepFraction(rawT)
                Quad(
                    lerpFloat(prev.anchorX, next.anchorX, eased),
                    lerpFloat(prev.anchorY, next.anchorY, eased),
                    lerpFloat(prev.scale, next.scale, eased),
                    lerpAngleDeg(prev.rotationDeg, next.rotationDeg, eased)
                )
            }
        }

        return SampledVfxState(
            layerId = id,
            effectType = effectType,
            anchorX = x,
            anchorY = y,
            scale = s,
            rotationDeg = rot,
            intensity = intensity,
            colorHex = colorHex,
            secondaryColorHex = secondaryColorHex,
            glowSpill = glowSpill,
            cameraShake = cameraShake,
            depthMode = depthMode,
            placementScope = placementScope,
            localTimeSec = effectiveLocalSec,
            envelopeAlpha = envelope
        )
    }

    private data class Quad(val a: Float, val b: Float, val c: Float, val d: Float)
}

data class VideoClipItem(
    val id: String = "clip_${UUID.randomUUID().toString().take(8)}",
    val uriString: String,
    val displayName: String,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val speed: Float = 1.0f,
    val transitionToNext: ClipTransition = ClipTransition.NONE
) {
    val trimmedSourceDurationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(250L)

    val effectiveDurationMs: Long
        get() = (trimmedSourceDurationMs / speed.coerceIn(0.25f, 4.0f)).toLong().coerceAtLeast(250L)
}

data class AudioMixConfig(
    val originalVolume: Float = 0.85f,
    val vfxSfxVolume: Float = 0.90f,
    val bgmVolume: Float = 0.45f,
    val bgmTrackName: String = "None",
    val bgmUriString: String? = null,
    val bgmStartOffsetMs: Long = 0L,
    val voiceoverUriString: String? = null,
    val voiceoverDisplayName: String = "None",
    val voiceoverVolume: Float = 1.0f,
    val voiceFx: VoiceFxPreset = VoiceFxPreset.ORIGINAL
)

data class ExportConfig(
    val aspectRatio: ExportAspectRatio = ExportAspectRatio.VERTICAL_9_16,
    val resolution: ExportResolution = ExportResolution.FULL_HD_1080P,
    val fps: Int = 30,
    val includeWatermark: Boolean = false,
    /**
     * Safe Compatibility Mode (solves 257-upvote broken-save complaints on budget/legacy chipsets):
     * uses 720p H.264 Baseline-friendly pipeline; also triggered automatically on hardware fallback.
     */
    val safeCompatibilityMode: Boolean = false,
    /**
     * 1-Tap Viral Breakdown Reel: exports raw footage -> animated glowing wipe -> full VFX reveal!
     */
    val breakdownReelMode: Boolean = false
)

data class DirectorProject(
    val id: String = "proj_${UUID.randomUUID().toString().take(8)}",
    val title: String = "Untitled Movie FX",
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val clips: List<VideoClipItem> = emptyList(),
    val vfxLayers: List<VfxLayer> = emptyList(),
    val colorLut: ColorLutPreset = ColorLutPreset.NONE,
    val hudMode: CameraHudMode = CameraHudMode.NONE,
    val breakingNewsHeadline: String = "BREAKING: UNIDENTIFIED PHENOMENON SPOTTED LIVE!",
    val breakingNewsLocation: String = "DOWNTOWN LIVE CAM",
    val groundScorchEnabled: Boolean = true,
    val cloneDuelMode: Boolean = false,
    /**
     * Studio Camera Clarity & Exposure Control (0.0 = lower/moody, 0.35 = raw neutral, 0.50 = clear balanced default, 1.0 = max low-light boost).
     * Lets users smoothly lower OR increase camera brightness while keeping VFX crisp!
     */
    val cameraBrightness: Float = 0.50f,
    val audioMix: AudioMixConfig = AudioMixConfig(),
    val exportConfig: ExportConfig = ExportConfig()
) {
    companion object {
        // Supports long-form 2–5+ minute storylines with up to 12 sequenced/stacked VFX layers
        const val MAX_VFX_LAYERS = 12
        const val MAX_SIMULTANEOUS_GPU_LAYERS = 5
        const val DEFAULT_STUDIO_DURATION_MS = 12_000L
        const val LONG_FORM_MAX_DURATION_MS = 300_000L // 5 minutes
    }

    val totalDurationMs: Long
        get() {
            val clipsDuration = clips.sumOf { it.effectiveDurationMs }
            val layersMaxEnd = vfxLayers.maxOfOrNull { it.endTimeMs } ?: 0L
            return when {
                clipsDuration > 0L -> maxOf(clipsDuration, layersMaxEnd)
                layersMaxEnd > 0L -> layersMaxEnd
                else -> DEFAULT_STUDIO_DURATION_MS
            }
        }

    fun activeLayersAt(timeMs: Long): List<SampledVfxState> =
        vfxLayers
            .mapNotNull { it.sampleAt(timeMs) }
            .sortedBy { it.depthMode.sortOrder }
            .take(MAX_SIMULTANEOUS_GPU_LAYERS)

    /**
     * Resolves which merged clip is active at [timelineMs] along with its exact source playback
     * position (in ms) accounting for trimStartMs and clip playback speed.
     */
    fun clipAtTimelineMs(timelineMs: Long): Pair<VideoClipItem, Long>? {
        if (clips.isEmpty()) return null
        val clamped = timelineMs.coerceAtLeast(0L)
        var cursor = 0L
        for (clip in clips) {
            val dur = clip.effectiveDurationMs
            if (clamped < cursor + dur) {
                val offsetInClip = (clamped - cursor).coerceAtLeast(0L)
                val sourcePos = (clip.trimStartMs + (offsetInClip * clip.speed).toLong())
                    .coerceIn(clip.trimStartMs, clip.trimEndMs)
                return clip to sourcePos
            }
            cursor += dur
        }
        val last = clips.last()
        return last to last.trimStartMs
    }

    fun addClip(clip: VideoClipItem): DirectorProject =
        copy(
            clips = clips + clip,
            updatedAtEpochMs = System.currentTimeMillis()
        )

    fun removeClip(clipId: String): DirectorProject =
        copy(
            clips = clips.filterNot { it.id == clipId },
            updatedAtEpochMs = System.currentTimeMillis()
        )

    fun trimClip(clipId: String, newStartMs: Long, newEndMs: Long): DirectorProject =
        copy(
            clips = clips.map { clip ->
                if (clip.id != clipId) clip
                else {
                    val safeStart = newStartMs.coerceIn(0L, (clip.sourceDurationMs - 250L).coerceAtLeast(0L))
                    val safeEnd = newEndMs.coerceIn(safeStart + 250L, clip.sourceDurationMs.coerceAtLeast(250L))
                    clip.copy(trimStartMs = safeStart, trimEndMs = safeEnd)
                }
            },
            updatedAtEpochMs = System.currentTimeMillis()
        )

    fun splitClipAt(clipId: String, timelineOffsetMs: Long): DirectorProject {
        val index = clips.indexOfFirst { it.id == clipId }
        if (index < 0) return this
        val target = clips[index]
        val sourceSplitDelta = (timelineOffsetMs * target.speed).toLong()
        val splitPointSourceMs = target.trimStartMs + sourceSplitDelta
        if (splitPointSourceMs <= target.trimStartMs + 250L || splitPointSourceMs >= target.trimEndMs - 250L) {
            return this
        }
        val left = target.copy(
            trimEndMs = splitPointSourceMs,
            transitionToNext = ClipTransition.NONE
        )
        val right = target.copy(
            id = "clip_${UUID.randomUUID().toString().take(8)}",
            displayName = "${target.displayName} (Part 2)",
            trimStartMs = splitPointSourceMs
        )
        val updated = clips.toMutableList().apply {
            removeAt(index)
            add(index, left)
            add(index + 1, right)
        }
        return copy(clips = updated, updatedAtEpochMs = System.currentTimeMillis())
    }

    fun updateClipSpeed(clipId: String, newSpeed: Float): DirectorProject =
        copy(
            clips = clips.map { clip ->
                if (clip.id == clipId) clip.copy(speed = newSpeed.coerceIn(0.35f, 2.0f)) else clip
            },
            updatedAtEpochMs = System.currentTimeMillis()
        )

    fun updateClipTransition(clipId: String, transition: ClipTransition): DirectorProject =
        copy(
            clips = clips.map { clip ->
                if (clip.id == clipId) clip.copy(transitionToNext = transition) else clip
            },
            updatedAtEpochMs = System.currentTimeMillis()
        )

    fun moveClip(fromIndex: Int, toIndex: Int): DirectorProject {
        if (fromIndex !in clips.indices || toIndex !in clips.indices || fromIndex == toIndex) return this
        val mutable = clips.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return copy(clips = mutable, updatedAtEpochMs = System.currentTimeMillis())
    }

    fun addVfxLayer(layer: VfxLayer): DirectorProject {
        if (vfxLayers.size >= MAX_VFX_LAYERS) return this
        return copy(
            vfxLayers = vfxLayers + layer,
            updatedAtEpochMs = System.currentTimeMillis()
        )
    }

    fun updateVfxLayer(layerId: String, transform: (VfxLayer) -> VfxLayer): DirectorProject =
        copy(
            vfxLayers = vfxLayers.map { if (it.id == layerId) transform(it) else it },
            updatedAtEpochMs = System.currentTimeMillis()
        )

    fun extendLayerDuration(layerId: String, addMs: Long): DirectorProject =
        updateVfxLayer(layerId) { layer ->
            val newEnd = (layer.endTimeMs + addMs).coerceIn(layer.startTimeMs + 1_000L, LONG_FORM_MAX_DURATION_MS)
            layer.copy(endTimeMs = newEnd, loopEffect = true)
        }

    fun removeVfxLayer(layerId: String): DirectorProject =
        copy(
            vfxLayers = vfxLayers.filterNot { it.id == layerId },
            updatedAtEpochMs = System.currentTimeMillis()
        )

    fun upsertKeyframe(layerId: String, keyframe: VfxKeyframe): DirectorProject =
        updateVfxLayer(layerId) { layer ->
            val filtered = layer.keyframes.filterNot { kotlin.math.abs(it.timeMs - keyframe.timeMs) < 120L }
            layer.copy(
                trackingMode = TrackingMode.KEYFRAMED,
                keyframes = (filtered + keyframe).sortedBy { it.timeMs }
            )
        }
}
