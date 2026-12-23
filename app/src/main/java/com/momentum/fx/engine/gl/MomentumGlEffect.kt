package com.momentum.fx.engine.gl

import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLES30
import androidx.annotation.OptIn
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.momentum.fx.domain.DepthLayerMode
import com.momentum.fx.domain.DirectorProject
import com.momentum.fx.domain.hexToRgbFloats
import com.momentum.fx.engine.ai.SmartVisionTracker
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Jetpack Media3 GlEffect that renders the exact same OpenGL ES 3.0 superpower shaders,
 * keyframes, AI person silhouettes (Full Body / Background Only / Wrap Around),
 * light spill, camera shake, and color LUTs frame-by-frame during MP4 export.
 */
@OptIn(UnstableApi::class)
class MomentumGlEffect(
    private val project: DirectorProject
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return MomentumGlShaderProgram(context.applicationContext, project, useHdr)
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
    appContext: Context,
    private val project: DirectorProject,
    useHdr: Boolean
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity = */ 1) {

    private var programId: Int = 0
    private var copyProgramId: Int = 0
    private var outputWidth: Int = 1080
    private var outputHeight: Int = 1920

    private val needsExportPersonMask: Boolean = project.vfxLayers.any {
        it.isEnabled && (it.placementScope.needsPersonMask || it.depthMode != DepthLayerMode.IN_FRONT)
    }
    private var exportSegmenter: SmartVisionTracker? = if (needsExportPersonMask) {
        SmartVisionTracker(appContext)
    } else null

    private var maskTexId: Int = 0
    private var grabFboId: Int = 0
    private var grabTexId: Int = 0
    private var locCopyTexSampler = -1
    private var grabReadBuffer: ByteBuffer? = null
    private var maskUploadBuffer: ByteBuffer? = null
    private var grabBitmap: Bitmap? = null
    private var hasExportMask: Boolean = false
    private var exportFrameIndex: Int = 0
    private val prevFboBinding = IntArray(1)

    private var locTexSampler = -1
    private var locPersonMask = -1
    private var locResolution = -1
    private var locTime = -1
    private var locHasVideo = -1
    private var locLutId = -1
    private var locHudMode = -1
    private var locGroundScorch = -1
    private var locCloneDuel = -1
    private var locHasMask = -1
    private var locCameraBrightness = -1
    private var locSplitPos = -1
    private var locLayerCount = -1
    private var locGravity = -1
    private var locWorldShift = -1
    private var locHandVel = -1
    private var locIgnition = -1
    private var locHandA = -1
    private var locHandB = -1
    private var locHasTwoHands = -1
    private var locHandAngle = -1
    private var locHandAngVel = -1
    private var locHasHandLock = -1
    private val locEffectType = IntArray(VfxShaderSource.MAX_LAYERS)
    private val locPlacementScope = IntArray(VfxShaderSource.MAX_LAYERS)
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
        locPersonMask = GLES30.glGetUniformLocation(programId, "uPersonMask")
        locResolution = GLES30.glGetUniformLocation(programId, "uResolution")
        locTime = GLES30.glGetUniformLocation(programId, "uTime")
        locHasVideo = GLES30.glGetUniformLocation(programId, "uHasVideo")
        locLutId = GLES30.glGetUniformLocation(programId, "uLutId")
        locHudMode = GLES30.glGetUniformLocation(programId, "uHudMode")
        locGroundScorch = GLES30.glGetUniformLocation(programId, "uGroundScorch")
        locCloneDuel = GLES30.glGetUniformLocation(programId, "uCloneDuel")
        locHasMask = GLES30.glGetUniformLocation(programId, "uHasMask")
        locCameraBrightness = GLES30.glGetUniformLocation(programId, "uCameraBrightness")
        locSplitPos = GLES30.glGetUniformLocation(programId, "uSplitPos")
        locLayerCount = GLES30.glGetUniformLocation(programId, "uLayerCount")
        locGravity = GLES30.glGetUniformLocation(programId, "uGravity")
        locWorldShift = GLES30.glGetUniformLocation(programId, "uWorldShift")
        locHandVel = GLES30.glGetUniformLocation(programId, "uHandVel")
        locIgnition = GLES30.glGetUniformLocation(programId, "uIgnition")
        locHandA = GLES30.glGetUniformLocation(programId, "uHandA")
        locHandB = GLES30.glGetUniformLocation(programId, "uHandB")
        locHasTwoHands = GLES30.glGetUniformLocation(programId, "uHasTwoHands")
        locHandAngle = GLES30.glGetUniformLocation(programId, "uHandAngle")
        locHandAngVel = GLES30.glGetUniformLocation(programId, "uHandAngVel")
        locHasHandLock = GLES30.glGetUniformLocation(programId, "uHasHandLock")

        for (i in 0 until VfxShaderSource.MAX_LAYERS) {
            locEffectType[i] = GLES30.glGetUniformLocation(programId, "uEffectType[$i]")
            locPlacementScope[i] = GLES30.glGetUniformLocation(programId, "uPlacementScope[$i]")
            locAnchor[i] = GLES30.glGetUniformLocation(programId, "uAnchor[$i]")
            locTransform[i] = GLES30.glGetUniformLocation(programId, "uTransform[$i]")
            locColor[i] = GLES30.glGetUniformLocation(programId, "uColor[$i]")
            locColor2[i] = GLES30.glGetUniformLocation(programId, "uColor2[$i]")
            locRealism[i] = GLES30.glGetUniformLocation(programId, "uRealism[$i]")
        }

        // Always allocate a valid GL_R8 mask texture so uPersonMask sampler is cleanly bound
        val texIds = IntArray(1)
        GLES30.glGenTextures(1, texIds, 0)
        maskTexId = texIds[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, maskTexId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        val zeroByte = ByteBuffer.allocateDirect(1).apply { put(0); position(0) }
        GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT, 1)
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_R8, 1, 1, 0, GLES30.GL_RED, GLES30.GL_UNSIGNED_BYTE, zeroByte)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)

        if (needsExportPersonMask) {
            initGrabPipeline()
        }
    }

    private fun initGrabPipeline() {
        runCatching {
            copyProgramId = GlUtils.createProgram(VfxShaderSource.VERTEX_SHADER_EXPORT, FRAGMENT_COPY_UPRIGHT_2D)
            locCopyTexSampler = GLES30.glGetUniformLocation(copyProgramId, "uTexSampler")

            val w = SmartVisionTracker.NEURAL_MASK_W
            val h = SmartVisionTracker.NEURAL_MASK_H
            val tIds = IntArray(1)
            val fIds = IntArray(1)
            GLES30.glGenTextures(1, tIds, 0)
            GLES30.glGenFramebuffers(1, fIds, 0)
            grabTexId = tIds[0]
            grabFboId = fIds[0]

            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, grabTexId)
            GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, w, h, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)

            GLES30.glGetIntegerv(GLES30.GL_FRAMEBUFFER_BINDING, prevFboBinding, 0)
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, grabFboId)
            GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, grabTexId, 0)
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, prevFboBinding[0])
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)

            grabReadBuffer = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder())
            maskUploadBuffer = ByteBuffer.allocateDirect(w * h)
            grabBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        }
    }

    private fun updateExportPersonMask(inputTexId: Int) {
        val seg = exportSegmenter ?: return
        val buf = grabReadBuffer ?: return
        val bmp = grabBitmap ?: return
        val upBuf = maskUploadBuffer ?: return
        if (copyProgramId == 0 || grabFboId == 0) return

        val w = SmartVisionTracker.NEURAL_MASK_W
        val h = SmartVisionTracker.NEURAL_MASK_H

        GLES30.glGetIntegerv(GLES30.GL_FRAMEBUFFER_BINDING, prevFboBinding, 0)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, grabFboId)
        GLES30.glViewport(0, 0, w, h)
        GLES30.glUseProgram(copyProgramId)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, inputTexId)
        GLES30.glUniform1i(locCopyTexSampler, 0)

        vertexBuffer.position(0)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 4, GLES30.GL_FLOAT, false, 16, vertexBuffer)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glDisableVertexAttribArray(0)

        buf.clear()
        GLES30.glReadPixels(0, 0, w, h, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, prevFboBinding[0])
        GLES30.glViewport(0, 0, outputWidth, outputHeight)

        buf.position(0)
        bmp.copyPixelsFromBuffer(buf)
        val maskBytes = seg.segmentBitmapForMask(bmp) ?: return
        if (maskBytes.size >= w * h) {
            upBuf.clear()
            upBuf.put(maskBytes, 0, w * h)
            upBuf.position(0)
            GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT, 1)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, maskTexId)
            GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_R8, w, h, 0, GLES30.GL_RED, GLES30.GL_UNSIGNED_BYTE, upBuf)
            hasExportMask = true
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

        if (needsExportPersonMask && activeLayers.any { it.placementScope.needsPersonMask || it.depthMode != DepthLayerMode.IN_FRONT }) {
            if (exportFrameIndex % 2 == 0 || !hasExportMask) {
                runCatching { updateExportPersonMask(inputTexId) }
            }
        }
        exportFrameIndex++

        val splitPos = MomentumGlEffect.computeBreakdownSplitPosition(
            timeMs = timeMs,
            totalDurationMs = project.totalDurationMs,
            enabled = project.exportConfig.breakdownReelMode
        )

        var exportVelX = 0f
        var exportVelY = 0f
        var exportAngVel = 0f
        val primary = activeLayers.firstOrNull()
        if (primary != null) {
            val prevLayer = project.activeLayersAt((timeMs - 40L).coerceAtLeast(0L))
                .firstOrNull { it.layerId == primary.layerId }
            if (prevLayer != null) {
                exportVelX = ((primary.anchorX - prevLayer.anchorX) / 0.04f).coerceIn(-1.8f, 1.8f)
                exportVelY = ((primary.anchorY - prevLayer.anchorY) / 0.04f).coerceIn(-1.8f, 1.8f)
                var dDeg = primary.rotationDeg - prevLayer.rotationDeg
                while (dDeg > 180f) dDeg -= 360f
                while (dDeg < -180f) dDeg += 360f
                exportAngVel = (Math.toRadians(dDeg.toDouble()).toFloat() / 0.04f).coerceIn(-8f, 8f)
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
        GLES30.glUniform1i(locHasMask, if (hasExportMask) 1 else 0)
        GLES30.glUniform1f(locCameraBrightness, project.cameraBrightness.coerceIn(0f, 1f))
        GLES30.glUniform1f(locSplitPos, splitPos)
        GLES30.glUniform2f(locGravity, 0f, 1f)
        GLES30.glUniform2f(locWorldShift, 0f, 0f)
        GLES30.glUniform2f(locHandVel, exportVelX, exportVelY)
        GLES30.glUniform1f(locIgnition, 1.0f)
        GLES30.glUniform2f(locHandA, 0.35f, 0.50f)
        GLES30.glUniform2f(locHandB, 0.65f, 0.50f)
        GLES30.glUniform1i(locHasTwoHands, 0)
        GLES30.glUniform1f(locHandAngle, 0f)
        GLES30.glUniform1f(locHandAngVel, exportAngVel)
        GLES30.glUniform1i(locHasHandLock, 0)
        GLES30.glUniform1i(locLayerCount, activeLayers.size)

        for (i in activeLayers.indices) {
            val layer = activeLayers[i]
            val rgb = hexToRgbFloats(layer.colorHex)
            val rgb2 = hexToRgbFloats(layer.secondaryColorHex)
            val rotRad = Math.toRadians(layer.rotationDeg.toDouble()).toFloat()

            GLES30.glUniform1i(locEffectType[i], layer.effectType.shaderId)
            GLES30.glUniform1i(locPlacementScope[i], layer.placementScope.shaderId)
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

        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, maskTexId)
        GLES30.glUniform1i(locPersonMask, 1)

        vertexBuffer.position(0)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 4, GLES30.GL_FLOAT, false, 16, vertexBuffer)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glDisableVertexAttribArray(0)

        GlUtil.checkGlError()
    }

    override fun release() {
        super.release()
        runCatching { exportSegmenter?.close() }
        exportSegmenter = null
        runCatching { grabBitmap?.recycle() }
        grabBitmap = null
        grabReadBuffer = null
        maskUploadBuffer = null
        if (grabFboId != 0) {
            GLES30.glDeleteFramebuffers(1, intArrayOf(grabFboId), 0)
            grabFboId = 0
        }
        val texs = intArrayOf(maskTexId, grabTexId).filter { it != 0 }.toIntArray()
        if (texs.isNotEmpty()) {
            GLES30.glDeleteTextures(texs.size, texs, 0)
            maskTexId = 0
            grabTexId = 0
        }
        if (copyProgramId != 0) {
            GLES30.glDeleteProgram(copyProgramId)
            copyProgramId = 0
        }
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

        // Samples flipped-Y so glReadPixels row 0 equals the upright TOP row of the video frame for ML Kit!
        private val FRAGMENT_COPY_UPRIGHT_2D = """
            #version 300 es
            precision mediump float;
            uniform sampler2D uTexSampler;
            in vec2 vUv;
            in vec2 vTexUv;
            out vec4 fragColor;
            void main() {
                fragColor = texture(uTexSampler, vec2(vTexUv.x, 1.0 - vTexUv.y));
            }
        """.trimIndent()
    }
}
