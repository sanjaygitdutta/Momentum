package com.momentum.fx.engine.gl

import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.SystemClock
import com.momentum.fx.domain.hexToRgbFloats
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

private data class PersonMaskFrame(
    val width: Int,
    val height: Int,
    val bytes: ByteArray
)

/**
 * High-performance OpenGL ES 3.0 renderer for:
 * - Live CameraX preview with real-time 60fps superpower shaders + hardware person occlusion mask
 * - Director Studio preview (live ExoPlayer SurfaceTexture OR dark-cinema studio simulation)
 */
class LiveVfxRenderer(
    private val onSurfaceTextureReady: ((SurfaceTexture) -> Unit)? = null
) : GLSurfaceView.Renderer {

    private val paramsRef = AtomicReference(VfxRenderParams())
    private val frameAvailable = AtomicBoolean(false)
    private val pendingMaskRef = AtomicReference<PersonMaskFrame?>(null)
    private var hasUploadedMask = false
    private var maskUploadBuffer: ByteBuffer? = null

    private var programId = 0
    private var externalTexId = 0
    private var maskTexId = 0
    private var surfaceTexture: SurfaceTexture? = null
    private val texMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }

    private var viewportWidth = 1080
    private var viewportHeight = 1920
    private var startTimeMs = SystemClock.elapsedRealtime()

    private val quadBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(QUAD_VERTICES.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(QUAD_VERTICES)
            position(0)
        }

    // Cached uniform locations
    private var locTexMatrix = -1
    private var locMirrorX = -1
    private var locTexSampler = -1
    private var locPersonMask = -1
    private var locHasMask = -1
    private var locResolution = -1
    private var locTime = -1
    private var locHasVideo = -1
    private var locLutId = -1
    private var locHudMode = -1
    private var locGroundScorch = -1
    private var locCloneDuel = -1
    private var locSplitPos = -1
    private var locLayerCount = -1

    private val locEffectType = IntArray(VfxShaderSource.MAX_LAYERS)
    private val locAnchor = IntArray(VfxShaderSource.MAX_LAYERS)
    private val locTransform = IntArray(VfxShaderSource.MAX_LAYERS)
    private val locColor = IntArray(VfxShaderSource.MAX_LAYERS)
    private val locColor2 = IntArray(VfxShaderSource.MAX_LAYERS)
    private val locRealism = IntArray(VfxShaderSource.MAX_LAYERS)

    fun updateParams(params: VfxRenderParams) {
        paramsRef.set(params)
    }

    fun updatePersonMask(width: Int, height: Int, bytes: ByteArray) {
        pendingMaskRef.set(PersonMaskFrame(width, height, bytes))
    }

    fun clearPersonMask() {
        pendingMaskRef.set(null)
        hasUploadedMask = false
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.02f, 0.03f, 0.06f, 1.0f)
        startTimeMs = SystemClock.elapsedRealtime()

        programId = GlUtils.createProgram(
            VfxShaderSource.VERTEX_SHADER_PREVIEW,
            VfxShaderSource.buildFragmentShader(useExternalOes = true)
        )
        cacheUniformLocations()

        val textures = IntArray(2)
        GLES30.glGenTextures(2, textures, 0)
        externalTexId = textures[0]
        maskTexId = textures[1]

        GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, externalTexId)
        GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, maskTexId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        // Cleanly release any previous SurfaceTexture if EGL context was recreated after resume
        surfaceTexture?.release()
        surfaceTexture = null

        val st = SurfaceTexture(externalTexId).apply {
            setOnFrameAvailableListener {
                frameAvailable.set(true)
            }
        }
        surfaceTexture = st
        onSurfaceTextureReady?.invoke(st)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, viewportWidth, viewportHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val st = surfaceTexture
        if (st != null && frameAvailable.compareAndSet(true, false)) {
            runCatching {
                st.updateTexImage()
                st.getTransformMatrix(texMatrix)
            }
        }

        pendingMaskRef.getAndSet(null)?.let { mask ->
            // Zero per-frame native allocation: reuse one direct ByteBuffer across frames (Play RSS compliance)
            val existing = maskUploadBuffer
            val buf = if (existing != null && existing.capacity() >= mask.bytes.size) {
                existing.clear()
                existing
            } else {
                ByteBuffer.allocateDirect(mask.bytes.size).also { maskUploadBuffer = it }
            }
            buf.put(mask.bytes)
            buf.position(0)
            GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT, 1)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, maskTexId)
            GLES30.glTexImage2D(
                GLES30.GL_TEXTURE_2D,
                0,
                GLES30.GL_R8,
                mask.width,
                mask.height,
                0,
                GLES30.GL_RED,
                GLES30.GL_UNSIGNED_BYTE,
                buf
            )
            hasUploadedMask = true
        }

        val params = paramsRef.get()
        val elapsedSec = if (params.timeSec > 0f) {
            params.timeSec
        } else {
            (SystemClock.elapsedRealtime() - startTimeMs) / 1000f
        }

        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        GLES30.glUseProgram(programId)

        GLES30.glUniformMatrix4fv(locTexMatrix, 1, false, texMatrix, 0)
        GLES30.glUniform1i(locMirrorX, if (params.mirrorHorizontal) 1 else 0)
        GLES30.glUniform2f(locResolution, viewportWidth.toFloat(), viewportHeight.toFloat())
        GLES30.glUniform1f(locTime, elapsedSec)
        GLES30.glUniform1i(locHasVideo, if (params.hasExternalVideo) 1 else 0)
        GLES30.glUniform1i(locLutId, params.colorLut.shaderId)
        GLES30.glUniform1i(locHudMode, params.hudMode.shaderId)
        GLES30.glUniform1i(locGroundScorch, if (params.groundScorchEnabled) 1 else 0)
        GLES30.glUniform1i(locCloneDuel, if (params.cloneDuelMode) 1 else 0)
        GLES30.glUniform1i(locHasMask, if (hasUploadedMask) 1 else 0)
        GLES30.glUniform1f(locSplitPos, params.splitPosition)

        val layers = params.layers.take(VfxShaderSource.MAX_LAYERS)
        GLES30.glUniform1i(locLayerCount, layers.size)

        for (i in layers.indices) {
            val layer = layers[i]
            val rgb = hexToRgbFloats(layer.colorHex)
            val rgb2 = hexToRgbFloats(layer.secondaryColorHex)
            val rotRad = Math.toRadians(layer.rotationDeg.toDouble()).toFloat()
            val layerTime = if (layer.localTimeSec > 0f) layer.localTimeSec else elapsedSec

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
                layerTime
            )
        }

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, externalTexId)
        GLES30.glUniform1i(locTexSampler, 0)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, maskTexId)
        GLES30.glUniform1i(locPersonMask, 1)

        quadBuffer.position(0)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 16, quadBuffer)

        quadBuffer.position(2)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 16, quadBuffer)

        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

        GLES30.glDisableVertexAttribArray(0)
        GLES30.glDisableVertexAttribArray(1)
    }

    /**
     * Must be invoked on the OpenGL render thread (via GLSurfaceView.queueEvent) to safely delete GPU handles.
     */
    fun releaseGlResources() {
        val textures = intArrayOf(externalTexId, maskTexId).filter { it != 0 }.toIntArray()
        if (textures.isNotEmpty()) {
            GLES30.glDeleteTextures(textures.size, textures, 0)
            externalTexId = 0
            maskTexId = 0
        }
        if (programId != 0) {
            GLES30.glDeleteProgram(programId)
            programId = 0
        }
        maskUploadBuffer = null
        hasUploadedMask = false
    }

    fun releaseSurfaceTexture() {
        runCatching { surfaceTexture?.release() }
        surfaceTexture = null
    }

    private fun cacheUniformLocations() {
        locTexMatrix = GLES30.glGetUniformLocation(programId, "uTexMatrix")
        locMirrorX = GLES30.glGetUniformLocation(programId, "uMirrorX")
        locTexSampler = GLES30.glGetUniformLocation(programId, "uTexSampler")
        locPersonMask = GLES30.glGetUniformLocation(programId, "uPersonMask")
        locHasMask = GLES30.glGetUniformLocation(programId, "uHasMask")
        locResolution = GLES30.glGetUniformLocation(programId, "uResolution")
        locTime = GLES30.glGetUniformLocation(programId, "uTime")
        locHasVideo = GLES30.glGetUniformLocation(programId, "uHasVideo")
        locLutId = GLES30.glGetUniformLocation(programId, "uLutId")
        locHudMode = GLES30.glGetUniformLocation(programId, "uHudMode")
        locGroundScorch = GLES30.glGetUniformLocation(programId, "uGroundScorch")
        locCloneDuel = GLES30.glGetUniformLocation(programId, "uCloneDuel")
        locSplitPos = GLES30.glGetUniformLocation(programId, "uSplitPos")
        locLayerCount = GLES30.glGetUniformLocation(programId, "uLayerCount")

        for (i in 0 until VfxShaderSource.MAX_LAYERS) {
            locEffectType[i] = GLES30.glGetUniformLocation(programId, "uEffectType[$i]")
            locAnchor[i] = GLES30.glGetUniformLocation(programId, "uAnchor[$i]")
            locTransform[i] = GLES30.glGetUniformLocation(programId, "uTransform[$i]")
            locColor[i] = GLES30.glGetUniformLocation(programId, "uColor[$i]")
            locColor2[i] = GLES30.glGetUniformLocation(programId, "uColor2[$i]")
            locRealism[i] = GLES30.glGetUniformLocation(programId, "uRealism[$i]")
        }
    }

    companion object {
        private val QUAD_VERTICES = floatArrayOf(
            -1f, -1f, 0f, 1f,
             1f, -1f, 1f, 1f,
            -1f,  1f, 0f, 0f,
             1f,  1f, 1f, 0f
        )
    }
}
