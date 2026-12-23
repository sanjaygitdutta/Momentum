package com.momentum.fx.engine.gl

import android.content.Context
import android.opengl.GLES30
import androidx.annotation.OptIn
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.momentum.fx.domain.DirectorProject
import com.momentum.fx.domain.hexToRgbFloats
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Jetpack Media3 GlEffect that renders the exact same OpenGL ES 3.0 superpower shaders,
 * keyframes, light spill, camera shake, and color LUTs frame-by-frame during MP4 export.
 */
@OptIn(UnstableApi::class)
class MomentumGlEffect(
    private val project: DirectorProject
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return MomentumGlShaderProgram(project, useHdr)
    }

    companion object {
        /**
         * Computes the animated Before -> After split wipe position for 1-Tap Viral Breakdown Reels:
         *  - 0%..22%: shows RAW footage (0.0)
         *  - 22%..44%: glowing wipe smoothly sweeps left-to-right (0.0 -> 1.0)
         *  - 44%..100%: reveals full Hollywood VFX (1.0)
         */
        fun computeBreakdownSplitPosition(timeMs: Long, totalDurationMs: Long, enabled: Boolean): Float {
            if (!enabled) return 1.0f
            val total = totalDurationMs.coerceAtLeast(1_000L).toFloat()
            val progress = (timeMs.toFloat() / total).coerceIn(0f, 1f)
            return when {
                progress < 0.22f -> 0.0f
                progress > 0.44f -> 1.0f
                else -> {
                    val t = (progress - 0.22f) / 0.22f
                    t * t * (3f - 2f * t)
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
private class MomentumGlShaderProgram(
    private val project: DirectorProject,
    useHdr: Boolean
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity = */ 1) {

    private var programId: Int = 0
    private var outputWidth: Int = 1080
    private var outputHeight: Int = 1920

    private var locTexSampler = -1
    private var locResolution = -1
    private var locTime = -1
    private var locHasVideo = -1
    private var locLutId = -1
    private var locHudMode = -1
    private var locGroundScorch = -1
    private var locCloneDuel = -1
    private var locHasMask = -1
    private var locSplitPos = -1
    private var locLayerCount = -1
    private var locGravity = -1
    private var locWorldShift = -1
    private var locHandVel = -1
    private var locIgnition = -1
    private val locEffectType = IntArray(VfxShaderSource.MAX_LAYERS)
    private val locAnchor = IntArray(VfxShaderSource.MAX_LAYERS)
    private val locTransform = IntArray(VfxShaderSource.MAX_LAYERS)
    private val locColor = IntArray(VfxShaderSource.MAX_LAYERS)
    private val locColor2 = IntArray(VfxShaderSource.MAX_LAYERS)
    private val locRealism = IntArray(VfxShaderSource.MAX_LAYERS)

    private val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(FULLSCREEN_QUAD.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(FULLSCREEN_QUAD)
            position(0)
        }

    init {
        val usedEffectIds = project.vfxLayers
            .filter { it.isEnabled }
            .map { it.effectType.shaderId }
            .toSet()
        programId = GlUtils.createProgram(
            VfxShaderSource.VERTEX_SHADER_EXPORT,
            VfxShaderSource.buildFragmentShader(useExternalOes = false, activeEffectIds = usedEffectIds)
        )
        locTexSampler = GLES30.glGetUniformLocation(programId, "uTexSampler")
        locResolution = GLES30.glGetUniformLocation(programId, "uResolution")
        locTime = GLES30.glGetUniformLocation(programId, "uTime")
        locHasVideo = GLES30.glGetUniformLocation(programId, "uHasVideo")
        locLutId = GLES30.glGetUniformLocation(programId, "uLutId")
        locHudMode = GLES30.glGetUniformLocation(programId, "uHudMode")
        locGroundScorch = GLES30.glGetUniformLocation(programId, "uGroundScorch")
        locCloneDuel = GLES30.glGetUniformLocation(programId, "uCloneDuel")
        locHasMask = GLES30.glGetUniformLocation(programId, "uHasMask")
        locSplitPos = GLES30.glGetUniformLocation(programId, "uSplitPos")
        locLayerCount = GLES30.glGetUniformLocation(programId, "uLayerCount")
        locGravity = GLES30.glGetUniformLocation(programId, "uGravity")
        locWorldShift = GLES30.glGetUniformLocation(programId, "uWorldShift")
        locHandVel = GLES30.glGetUniformLocation(programId, "uHandVel")
        locIgnition = GLES30.glGetUniformLocation(programId, "uIgnition")

        for (i in 0 until VfxShaderSource.MAX_LAYERS) {
            locEffectType[i] = GLES30.glGetUniformLocation(programId, "uEffectType[$i]")
            locAnchor[i] = GLES30.glGetUniformLocation(programId, "uAnchor[$i]")
            locTransform[i] = GLES30.glGetUniformLocation(programId, "uTransform[$i]")
            locColor[i] = GLES30.glGetUniformLocation(programId, "uColor[$i]")
            locColor2[i] = GLES30.glGetUniformLocation(programId, "uColor2[$i]")
            locRealism[i] = GLES30.glGetUniformLocation(programId, "uRealism[$i]")
        }
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        outputWidth = inputWidth.coerceAtLeast(1)
        outputHeight = inputHeight.coerceAtLeast(1)
        return Size(outputWidth, outputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val timeMs = presentationTimeUs / 1_000L
        val timeSec = presentationTimeUs / 1_000_000f
        val activeLayers = project.activeLayersAt(timeMs).take(VfxShaderSource.MAX_LAYERS)

        val splitPos = MomentumGlEffect.computeBreakdownSplitPosition(
            timeMs = timeMs,
            totalDurationMs = project.totalDurationMs,
            enabled = project.exportConfig.breakdownReelMode
        )

        // Derive smooth keyframe velocity for primary layer so exported Fireball bends realistically along animated paths!
        var exportVelX = 0f
        var exportVelY = 0f
        val primary = activeLayers.firstOrNull()
        if (primary != null) {
            val prevLayer = project.activeLayersAt((timeMs - 40L).coerceAtLeast(0L))
                .firstOrNull { it.layerId == primary.layerId }
            if (prevLayer != null) {
                exportVelX = ((primary.anchorX - prevLayer.anchorX) / 0.04f).coerceIn(-1.8f, 1.8f)
                exportVelY = ((primary.anchorY - prevLayer.anchorY) / 0.04f).coerceIn(-1.8f, 1.8f)
            }
        }

        GLES30.glUseProgram(programId)
        GLES30.glUniform2f(locResolution, outputWidth.toFloat(), outputHeight.toFloat())
        GLES30.glUniform1f(locTime, timeSec)
        GLES30.glUniform1i(locHasVideo, 1)
        GLES30.glUniform1i(locLutId, project.colorLut.shaderId)
        GLES30.glUniform1i(locHudMode, project.hudMode.shaderId)
        GLES30.glUniform1i(locGroundScorch, if (project.groundScorchEnabled) 1 else 0)
        GLES30.glUniform1i(locCloneDuel, if (project.cloneDuelMode) 1 else 0)
        GLES30.glUniform1i(locHasMask, 0)
        GLES30.glUniform1f(locSplitPos, splitPos)
        GLES30.glUniform2f(locGravity, 0f, 1f)
        GLES30.glUniform2f(locWorldShift, 0f, 0f)
        GLES30.glUniform2f(locHandVel, exportVelX, exportVelY)
        GLES30.glUniform1f(locIgnition, 1.0f)
        GLES30.glUniform1i(locLayerCount, activeLayers.size)

        for (i in activeLayers.indices) {
            val layer = activeLayers[i]
            val rgb = hexToRgbFloats(layer.colorHex)
            val rgb2 = hexToRgbFloats(layer.secondaryColorHex)
            val rotRad = Math.toRadians(layer.rotationDeg.toDouble()).toFloat()

            GLES30.glUniform1i(locEffectType[i], layer.effectType.shaderId)
            GLES30.glUniform2f(locAnchor[i], layer.anchorX, layer.anchorY)
            GLES30.glUniform4f(locTransform[i], layer.scale, rotRad, layer.intensity, layer.envelopeAlpha)
            GLES30.glUniform3f(locColor[i], rgb[0], rgb[1], rgb[2])
            GLES30.glUniform3f(locColor2[i], rgb2[0], rgb2[1], rgb2[2])
            GLES30.glUniform4f(
                locRealism[i],
                layer.glowSpill,
                layer.cameraShake,
                layer.depthMode.sortOrder.toFloat(),
                layer.localTimeSec
            )
        }

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, inputTexId)
        GLES30.glUniform1i(locTexSampler, 0)

        vertexBuffer.position(0)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 4, GLES30.GL_FLOAT, false, 16, vertexBuffer)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glDisableVertexAttribArray(0)

        GlUtil.checkGlError()
    }

    override fun release() {
        super.release()
        if (programId != 0) {
            GLES30.glDeleteProgram(programId)
            programId = 0
        }
    }

    companion object {
        private val FULLSCREEN_QUAD = floatArrayOf(
            -1f, -1f, 0f, 1f,
             1f, -1f, 0f, 1f,
            -1f,  1f, 0f, 1f,
             1f,  1f, 0f, 1f
        )
    }
}
