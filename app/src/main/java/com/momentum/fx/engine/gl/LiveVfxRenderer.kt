package com.momentum.fx.engine.gl

import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.SystemClock
import com.momentum.fx.domain.hexToRgbFloats
import com.momentum.fx.engine.ai.GyroPhysicsState
import com.momentum.fx.engine.ai.SmartVisionTracker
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

private data class HandPhysicsState(
    val velocityX: Float = 0f,
    val velocityY: Float = 0f,
    val ignitionLevel: Float = 1f
)

private class GlFboTarget(
    val width: Int,
    val height: Int,
    val fboId: Int,
    val texId: Int
) {
    fun release() {
        val fbos = intArrayOf(fboId)
        val texs = intArrayOf(texId)
        GLES30.glDeleteFramebuffers(1, fbos, 0)
        GLES30.glDeleteTextures(1, texs, 0)
    }
}

/**
 * 4-Pass Offline Hollywood Cinema OpenGL ES 3.00 Renderer:
 *  - Pass 1 (Quarter-Res Ping-Pong FBO): Temporal Smoke & Glowing Ember Trail Advection driven by real Earth gravity & hand velocity
 *  - Pass 2 (Full-Res Scene FBO): Volumetric Curl-Noise Fire/VFX + Convective Heat-Haze Refraction + 3D Sobel Directional Relighting + Neural Person Occlusion
 *  - Pass 3 (Quarter-Res Dual Separable FBO): Optical Cinema Bloom strictly keyed to blazing VFX emission
 *  - Pass 4 (Screen FBO 0): Final Optical Composite + Subtle Anamorphic Flare + ACES Filmic Highlight Roll-Off + Matched CMOS Grain
 *
 * Uses guaranteed core GL_RGBA8 FBOs (100% compatible with Adreno, Mali, PowerVR, Immortalis)
 * with automatic zero-crash direct fallback if any FBO allocation fails on an unusual GPU.
 */
class LiveVfxRenderer(
    private val onSurfaceTextureReady: ((SurfaceTexture) -> Unit)? = null,
    private val onGlDiagnostic: ((String) -> Unit)? = null
) : GLSurfaceView.Renderer {

    private val paramsRef = AtomicReference(VfxRenderParams())
    private val gyroRef = AtomicReference(GyroPhysicsState())
    private val handPhysicsRef = AtomicReference(HandPhysicsState())
    private val cameraSizeRef = AtomicReference(0 to 0)
    private val clearTrailsPending = AtomicBoolean(false)
    private val frameAvailable = AtomicBoolean(false)
    private val pendingMaskRef = AtomicReference<PersonMaskFrame?>(null)
    private var hasUploadedMask = false
    private var maskUploadBuffer: ByteBuffer? = null

    // GL Programs
    private var sceneProgramId = 0
    private var passthroughProgramId = 0
    private var trailProgramId = 0
    private var bloomProgramId = 0
    private var compositeProgramId = 0

    // Passthrough fallback uniforms
    private var locPassTexMatrix = -1
    private var locPassMirrorX = -1
    private var locPassCropScale = -1
    private var locPassTexSampler = -1

    // External Camera/Video + Neural Person Mask textures
    private var externalTexId = 0
    private var maskTexId = 0
    private var surfaceTexture: SurfaceTexture? = null
    private val texMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }

    // 4-Pass FBO Render Targets
    private var sceneFbo: GlFboTarget? = null
    private var trailFboA: GlFboTarget? = null
    private var trailFboB: GlFboTarget? = null
    private var bloomFboA: GlFboTarget? = null
    private var bloomFboB: GlFboTarget? = null
    private var trailPingIndex = 0
    private var multiPassReady = false

    private var viewportWidth = 1080
    private var viewportHeight = 1920
    private var startTimeMs = SystemClock.elapsedRealtime()
    private var lastFrameMs = SystemClock.elapsedRealtime()

    private val quadBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(QUAD_VERTICES.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(QUAD_VERTICES)
            position(0)
        }

    // Scene Program uniform locations
    private var locTexMatrix = -1
    private var locMirrorX = -1
    private var locCamCropScale = -1
    private var locTexSampler = -1
    private var locPersonMask = -1
    private var locTrailTex = -1
    private var locHasTrail = -1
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

    // Trail Program uniform locations
    private var locTrailPrevTex = -1
    private var locTrailRes = -1
    private var locTrailTime = -1
    private var locTrailDelta = -1
    private var locTrailGravity = -1
    private var locTrailHandVel = -1
    private var locTrailIgnition = -1
    private var locTrailLayerCount = -1
    private val locTrailEffectType = IntArray(VfxShaderSource.MAX_LAYERS)
    private val locTrailAnchor = IntArray(VfxShaderSource.MAX_LAYERS)
    private val locTrailTransform = IntArray(VfxShaderSource.MAX_LAYERS)
    private val locTrailColor = IntArray(VfxShaderSource.MAX_LAYERS)

    // Bloom Program uniform locations
    private var locBloomInputTex = -1
    private var locBloomTexelSize = -1
    private var locBloomPassMode = -1

    // Composite Program uniform locations
    private var locCompSceneTex = -1
    private var locCompBloomTex = -1
    private var locCompRes = -1
    private var locCompTime = -1
    private var locCompSplitPos = -1

    fun updateParams(params: VfxRenderParams) {
        paramsRef.set(params)
    }

    fun updateGyroPhysics(state: GyroPhysicsState) {
        gyroRef.set(state)
    }

    fun updateHandPhysics(velocityX: Float, velocityY: Float, ignitionLevel: Float) {
        handPhysicsRef.set(HandPhysicsState(velocityX, velocityY, ignitionLevel))
    }

    fun resetPhysicsState() {
        gyroRef.set(GyroPhysicsState())
        handPhysicsRef.set(HandPhysicsState())
    }

    fun updateCameraBufferSize(rotatedWidth: Int, rotatedHeight: Int) {
        cameraSizeRef.set(rotatedWidth to rotatedHeight)
    }

    fun clearTrails() {
        clearTrailsPending.set(true)
    }

    fun updatePersonMask(width: Int, height: Int, bytes: ByteArray) {
        pendingMaskRef.set(PersonMaskFrame(width, height, bytes))
    }

    fun clearPersonMask() {
        pendingMaskRef.set(null)
        hasUploadedMask = false
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        try {
            onSurfaceCreatedInternal()
        } catch (t: Throwable) {
            onGlDiagnostic?.invoke("GL init recovered (${t.javaClass.simpleName})")
        }
    }

    private fun onSurfaceCreatedInternal() {
        GLES30.glClearColor(0.02f, 0.03f, 0.06f, 1.0f)
        startTimeMs = SystemClock.elapsedRealtime()
        lastFrameMs = startTimeMs

        // Clear references from any prior destroyed EGL context before re-allocating in onSurfaceChanged
        sceneFbo = null
        trailFboA = null
        trailFboB = null
        bloomFboA = null
        bloomFboB = null
        multiPassReady = false

        sceneProgramId = runCatching {
            GlUtils.createProgram(
                VfxShaderSource.VERTEX_SHADER_PREVIEW,
                VfxShaderSource.buildFragmentShader(useExternalOes = true)
            )
        }.onFailure { err ->
            onGlDiagnostic?.invoke("FX shader fallback (${err.message?.take(60) ?: "GLSL"})")
        }.getOrDefault(0)
        passthroughProgramId = runCatching {
            GlUtils.createProgram(
                VfxShaderSource.VERTEX_SHADER_PREVIEW,
                VfxShaderSource.FRAGMENT_SHADER_PASSTHROUGH_OES
            )
        }.getOrDefault(0)
        trailProgramId = runCatching {
            GlUtils.createProgram(
                VfxShaderSource.VERTEX_SHADER_POST,
                VfxShaderSource.FRAGMENT_SHADER_TRAIL
            )
        }.getOrDefault(0)
        bloomProgramId = runCatching {
            GlUtils.createProgram(
                VfxShaderSource.VERTEX_SHADER_POST,
                VfxShaderSource.FRAGMENT_SHADER_BLOOM
            )
        }.getOrDefault(0)
        compositeProgramId = runCatching {
            GlUtils.createProgram(
                VfxShaderSource.VERTEX_SHADER_POST,
                VfxShaderSource.FRAGMENT_SHADER_COMPOSITE
            )
        }.getOrDefault(0)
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
        runCatching {
            viewportWidth = width.coerceAtLeast(1)
            viewportHeight = height.coerceAtLeast(1)
            GLES30.glViewport(0, 0, viewportWidth, viewportHeight)
            allocateFboPipeline(viewportWidth, viewportHeight)
        }
    }

    override fun onDrawFrame(gl: GL10?) {
        runCatching { onDrawFrameInternal() }
    }

    private fun onDrawFrameInternal() {
        val st = surfaceTexture
        if (st != null && frameAvailable.compareAndSet(true, false)) {
            runCatching {
                st.updateTexImage()
                st.getTransformMatrix(texMatrix)
            }
        }

        pendingMaskRef.getAndSet(null)?.let { mask ->
            val expectedBytes = mask.width * mask.height
            if (mask.width > 0 && mask.height > 0 && mask.bytes.size >= expectedBytes) {
                val existing = maskUploadBuffer
                val buf = if (existing != null && existing.capacity() >= expectedBytes) {
                    existing.clear()
                    existing
                } else {
                    ByteBuffer.allocateDirect(expectedBytes).also { maskUploadBuffer = it }
                }
                buf.put(mask.bytes, 0, expectedBytes)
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
        }

        val nowMs = SystemClock.elapsedRealtime()
        val deltaSec = ((nowMs - lastFrameMs) / 1000f).coerceIn(0.008f, 0.045f)
        lastFrameMs = nowMs

        val params = paramsRef.get()
        val gyro = gyroRef.get()
        val hand = handPhysicsRef.get()
        val elapsedSec = if (params.timeSec > 0f) {
            params.timeSec
        } else {
            (nowMs - startTimeMs) / 1000f
        }
        val layers = params.layers.take(VfxShaderSource.MAX_LAYERS)

        // Merge live IMU gyro + live hand velocity with any explicit params overrides
        val gravX = if (gyro.hasHardwareSensor) gyro.gravityX else params.gravityX
        val gravY = if (gyro.hasHardwareSensor) gyro.gravityY else params.gravityY
        val shiftX = if (gyro.hasHardwareSensor) gyro.worldShiftX else params.worldShiftX
        val shiftY = if (gyro.hasHardwareSensor) gyro.worldShiftY else params.worldShiftY
        val velX = hand.velocityX + params.handVelocityX
        val velY = hand.velocityY + params.handVelocityY
        val ignition = (hand.ignitionLevel * params.ignitionLevel).coerceIn(0.35f, 1.35f)

        val sceneTarget = sceneFbo
        val tA = trailFboA
        val tB = trailFboB
        val bA = bloomFboA
        val bB = bloomFboB

        val programsReady = multiPassReady &&
            sceneProgramId != 0 && trailProgramId != 0 && bloomProgramId != 0 && compositeProgramId != 0

        if (programsReady && sceneTarget != null && tA != null && tB != null && bA != null && bB != null) {
            if (clearTrailsPending.compareAndSet(true, false)) {
                clearFbo(tA)
                clearFbo(tB)
            }
            // === PASS 1: Quarter-Res Ping-Pong Temporal Smoke & Ember Trail Advection ===
            val readTrail = if (trailPingIndex == 0) tA else tB
            val writeTrail = if (trailPingIndex == 0) tB else tA

            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, writeTrail.fboId)
            GLES30.glViewport(0, 0, writeTrail.width, writeTrail.height)
            GLES30.glUseProgram(trailProgramId)

            GLES30.glUniform2f(locTrailRes, writeTrail.width.toFloat(), writeTrail.height.toFloat())
            GLES30.glUniform1f(locTrailTime, elapsedSec)
            GLES30.glUniform1f(locTrailDelta, deltaSec)
            GLES30.glUniform2f(locTrailGravity, gravX, gravY)
            GLES30.glUniform2f(locTrailHandVel, velX, velY)
            GLES30.glUniform1f(locTrailIgnition, ignition)
            GLES30.glUniform1i(locTrailLayerCount, layers.size)

            for (i in layers.indices) {
                val layer = layers[i]
                val rgb = hexToRgbFloats(layer.colorHex)
                val rotRad = Math.toRadians(layer.rotationDeg.toDouble()).toFloat()
                GLES30.glUniform1i(locTrailEffectType[i], layer.effectType.shaderId)
                GLES30.glUniform2f(locTrailAnchor[i], layer.anchorX, layer.anchorY)
                GLES30.glUniform4f(locTrailTransform[i], layer.scale, rotRad, layer.intensity, layer.envelopeAlpha)
                GLES30.glUniform3f(locTrailColor[i], rgb[0], rgb[1], rgb[2])
            }

            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, readTrail.texId)
            GLES30.glUniform1i(locTrailPrevTex, 0)
            drawFullscreenQuad()
            trailPingIndex = 1 - trailPingIndex

            // === PASS 2: Full-Res Volumetric Scene FBO (Refraction, Soot Smoke, Sobel Relighting, Neural Occlusion) ===
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, sceneTarget.fboId)
            GLES30.glViewport(0, 0, sceneTarget.width, sceneTarget.height)
            drawScenePass(
                params = params,
                layers = layers,
                elapsedSec = elapsedSec,
                renderW = sceneTarget.width,
                renderH = sceneTarget.height,
                gravX = gravX,
                gravY = gravY,
                shiftX = shiftX,
                shiftY = shiftY,
                velX = velX,
                velY = velY,
                ignition = ignition,
                trailTexId = writeTrail.texId
            )

            // === PASS 3A: Quarter-Res Optical Bloom Extract + Horizontal Gaussian Blur ===
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, bA.fboId)
            GLES30.glViewport(0, 0, bA.width, bA.height)
            GLES30.glUseProgram(bloomProgramId)
            GLES30.glUniform2f(locBloomTexelSize, 1f / bA.width.toFloat(), 1f / bA.height.toFloat())
            GLES30.glUniform1i(locBloomPassMode, 0)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sceneTarget.texId)
            GLES30.glUniform1i(locBloomInputTex, 0)
            drawFullscreenQuad()

            // === PASS 3B: Quarter-Res Optical Bloom Vertical Gaussian Blur ===
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, bB.fboId)
            GLES30.glViewport(0, 0, bB.width, bB.height)
            GLES30.glUniform1i(locBloomPassMode, 1)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, bA.texId)
            GLES30.glUniform1i(locBloomInputTex, 0)
            drawFullscreenQuad()

            // === PASS 4: Final Hollywood Optical Composite to Screen FBO 0 (Bloom + Anamorphic + ACES + Grain) ===
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            GLES30.glViewport(0, 0, viewportWidth, viewportHeight)
            GLES30.glUseProgram(compositeProgramId)
            GLES30.glUniform2f(locCompRes, viewportWidth.toFloat(), viewportHeight.toFloat())
            GLES30.glUniform1f(locCompTime, elapsedSec)
            GLES30.glUniform1f(locCompSplitPos, params.splitPosition)

            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sceneTarget.texId)
            GLES30.glUniform1i(locCompSceneTex, 0)

            GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, bB.texId)
            GLES30.glUniform1i(locCompBloomTex, 1)

            drawFullscreenQuad()
        } else {
            // Automatic zero-crash single-pass fallback on any GPU that fails offscreen FBO allocation
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            GLES30.glViewport(0, 0, viewportWidth, viewportHeight)
            drawScenePass(
                params = params,
                layers = layers,
                elapsedSec = elapsedSec,
                renderW = viewportWidth,
                renderH = viewportHeight,
                gravX = gravX,
                gravY = gravY,
                shiftX = shiftX,
                shiftY = shiftY,
                velX = velX,
                velY = velY,
                ignition = ignition,
                trailTexId = 0
            )
        }
    }

    private fun drawScenePass(
        params: VfxRenderParams,
        layers: List<com.momentum.fx.domain.SampledVfxState>,
        elapsedSec: Float,
        renderW: Int,
        renderH: Int,
        gravX: Float,
        gravY: Float,
        shiftX: Float,
        shiftY: Float,
        velX: Float,
        velY: Float,
        ignition: Float,
        trailTexId: Int
    ) {
        val (camW, camH) = cameraSizeRef.get()
        val (cropX, cropY) = if (params.hasExternalVideo && camW > 0 && camH > 0) {
            SmartVisionTracker.computeCenterCropScale(camW, camH, viewportWidth, viewportHeight)
        } else {
            1f to 1f
        }

        if (sceneProgramId == 0) {
            if (passthroughProgramId != 0 && params.hasExternalVideo) {
                GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
                GLES30.glUseProgram(passthroughProgramId)
                GLES30.glUniformMatrix4fv(locPassTexMatrix, 1, false, texMatrix, 0)
                GLES30.glUniform1i(locPassMirrorX, if (params.mirrorHorizontal) 1 else 0)
                GLES30.glUniform2f(locPassCropScale, cropX, cropY)
                GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
                GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, externalTexId)
                GLES30.glUniform1i(locPassTexSampler, 0)
                drawFullscreenQuad()
            }
            return
        }
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        GLES30.glUseProgram(sceneProgramId)

        GLES30.glUniformMatrix4fv(locTexMatrix, 1, false, texMatrix, 0)
        GLES30.glUniform1i(locMirrorX, if (params.mirrorHorizontal) 1 else 0)
        GLES30.glUniform2f(locCamCropScale, cropX, cropY)
        GLES30.glUniform2f(locResolution, renderW.toFloat(), renderH.toFloat())
        GLES30.glUniform1f(locTime, elapsedSec)
        GLES30.glUniform1i(locHasVideo, if (params.hasExternalVideo) 1 else 0)
        GLES30.glUniform1i(locLutId, params.colorLut.shaderId)
        GLES30.glUniform1i(locHudMode, params.hudMode.shaderId)
        GLES30.glUniform1i(locGroundScorch, if (params.groundScorchEnabled) 1 else 0)
        GLES30.glUniform1i(locCloneDuel, if (params.cloneDuelMode) 1 else 0)
        GLES30.glUniform1i(locHasMask, if (hasUploadedMask) 1 else 0)
        GLES30.glUniform1i(locHasTrail, if (trailTexId != 0) 1 else 0)
        GLES30.glUniform1f(locSplitPos, params.splitPosition)
        GLES30.glUniform2f(locGravity, gravX, gravY)
        GLES30.glUniform2f(locWorldShift, shiftX, shiftY)
        GLES30.glUniform2f(locHandVel, velX, velY)
        GLES30.glUniform1f(locIgnition, ignition)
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

        if (trailTexId != 0) {
            GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, trailTexId)
            GLES30.glUniform1i(locTrailTex, 2)
        }

        drawFullscreenQuad()
    }

    private fun drawFullscreenQuad() {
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

    private fun allocateFboPipeline(viewW: Int, viewH: Int) {
        releaseFbos()
        // Cap live preview FBO short edge at 720px: butter-smooth 60 FPS on mid-range GPUs (2.25x faster fillrate than 1080p!)
        val minEdge = minOf(viewW, viewH).coerceAtLeast(1)
        val scale = if (minEdge > 720) 720f / minEdge.toFloat() else 1f
        val sceneW = (viewW * scale).toInt().coerceAtLeast(64)
        val sceneH = (viewH * scale).toInt().coerceAtLeast(64)
        val quarterW = (sceneW / 4).coerceAtLeast(64)
        val quarterH = (sceneH / 4).coerceAtLeast(64)

        val s = createRgba8Fbo(sceneW, sceneH)
        val tA = createRgba8Fbo(quarterW, quarterH)
        val tB = createRgba8Fbo(quarterW, quarterH)
        val bA = createRgba8Fbo(quarterW, quarterH)
        val bB = createRgba8Fbo(quarterW, quarterH)

        if (s != null && tA != null && tB != null && bA != null && bB != null) {
            sceneFbo = s
            trailFboA = tA
            trailFboB = tB
            bloomFboA = bA
            bloomFboB = bB
            trailPingIndex = 0
            // Clear ping-pong trail textures cleanly to transparent black (zero uninitialized VRAM artifacts!)
            clearFbo(tA)
            clearFbo(tB)
            clearFbo(bA)
            clearFbo(bB)
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            multiPassReady = true
        } else {
            s?.release()
            tA?.release()
            tB?.release()
            bA?.release()
            bB?.release()
            multiPassReady = false
        }
    }

    private fun createRgba8Fbo(w: Int, h: Int): GlFboTarget? {
        val texIds = IntArray(1)
        val fboIds = IntArray(1)
        GLES30.glGenTextures(1, texIds, 0)
        GLES30.glGenFramebuffers(1, fboIds, 0)

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texIds[0])
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D,
            0,
            GLES30.GL_RGBA8,
            w,
            h,
            0,
            GLES30.GL_RGBA,
            GLES30.GL_UNSIGNED_BYTE,
            null
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fboIds[0])
        GLES30.glFramebufferTexture2D(
            GLES30.GL_FRAMEBUFFER,
            GLES30.GL_COLOR_ATTACHMENT0,
            GLES30.GL_TEXTURE_2D,
            texIds[0],
            0
        )

        val status = GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)

        return if (status == GLES30.GL_FRAMEBUFFER_COMPLETE) {
            GlFboTarget(w, h, fboIds[0], texIds[0])
        } else {
            GLES30.glDeleteFramebuffers(1, fboIds, 0)
            GLES30.glDeleteTextures(1, texIds, 0)
            null
        }
    }

    private fun clearFbo(target: GlFboTarget) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, target.fboId)
        GLES30.glViewport(0, 0, target.width, target.height)
        GLES30.glClearColor(0f, 0f, 0f, 0f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        GLES30.glClearColor(0.02f, 0.03f, 0.06f, 1.0f)
    }

    private fun releaseFbos() {
        sceneFbo?.release()
        trailFboA?.release()
        trailFboB?.release()
        bloomFboA?.release()
        bloomFboB?.release()
        sceneFbo = null
        trailFboA = null
        trailFboB = null
        bloomFboA = null
        bloomFboB = null
        multiPassReady = false
    }

    /**
     * Must be invoked on the OpenGL render thread (via GLSurfaceView.queueEvent) to safely delete GPU handles
     * and release SurfaceTexture without racing onDrawFrame().
     */
    fun releaseGlResources() {
        runCatching {
            releaseFbos()
            releaseSurfaceTexture()
            val textures = intArrayOf(externalTexId, maskTexId).filter { it != 0 }.toIntArray()
            if (textures.isNotEmpty()) {
                GLES30.glDeleteTextures(textures.size, textures, 0)
                externalTexId = 0
                maskTexId = 0
            }
            listOf(sceneProgramId, passthroughProgramId, trailProgramId, bloomProgramId, compositeProgramId)
                .filter { it != 0 }
                .forEach { GLES30.glDeleteProgram(it) }
            sceneProgramId = 0
            passthroughProgramId = 0
            trailProgramId = 0
            bloomProgramId = 0
            compositeProgramId = 0
            maskUploadBuffer = null
            hasUploadedMask = false
        }
    }

    fun releaseSurfaceTexture() {
        runCatching { surfaceTexture?.release() }
        surfaceTexture = null
    }

    private fun cacheUniformLocations() {
        // Pass 2 Scene uniforms
        if (sceneProgramId != 0) {
            locTexMatrix = GLES30.glGetUniformLocation(sceneProgramId, "uTexMatrix")
            locMirrorX = GLES30.glGetUniformLocation(sceneProgramId, "uMirrorX")
            locCamCropScale = GLES30.glGetUniformLocation(sceneProgramId, "uCamCropScale")
            locTexSampler = GLES30.glGetUniformLocation(sceneProgramId, "uTexSampler")
            locPersonMask = GLES30.glGetUniformLocation(sceneProgramId, "uPersonMask")
            locTrailTex = GLES30.glGetUniformLocation(sceneProgramId, "uTrailTex")
            locHasTrail = GLES30.glGetUniformLocation(sceneProgramId, "uHasTrail")
            locHasMask = GLES30.glGetUniformLocation(sceneProgramId, "uHasMask")
            locResolution = GLES30.glGetUniformLocation(sceneProgramId, "uResolution")
            locTime = GLES30.glGetUniformLocation(sceneProgramId, "uTime")
            locHasVideo = GLES30.glGetUniformLocation(sceneProgramId, "uHasVideo")
            locLutId = GLES30.glGetUniformLocation(sceneProgramId, "uLutId")
            locHudMode = GLES30.glGetUniformLocation(sceneProgramId, "uHudMode")
            locGroundScorch = GLES30.glGetUniformLocation(sceneProgramId, "uGroundScorch")
            locCloneDuel = GLES30.glGetUniformLocation(sceneProgramId, "uCloneDuel")
            locSplitPos = GLES30.glGetUniformLocation(sceneProgramId, "uSplitPos")
            locLayerCount = GLES30.glGetUniformLocation(sceneProgramId, "uLayerCount")
            locGravity = GLES30.glGetUniformLocation(sceneProgramId, "uGravity")
            locWorldShift = GLES30.glGetUniformLocation(sceneProgramId, "uWorldShift")
            locHandVel = GLES30.glGetUniformLocation(sceneProgramId, "uHandVel")
            locIgnition = GLES30.glGetUniformLocation(sceneProgramId, "uIgnition")

            for (i in 0 until VfxShaderSource.MAX_LAYERS) {
                locEffectType[i] = GLES30.glGetUniformLocation(sceneProgramId, "uEffectType[$i]")
                locAnchor[i] = GLES30.glGetUniformLocation(sceneProgramId, "uAnchor[$i]")
                locTransform[i] = GLES30.glGetUniformLocation(sceneProgramId, "uTransform[$i]")
                locColor[i] = GLES30.glGetUniformLocation(sceneProgramId, "uColor[$i]")
                locColor2[i] = GLES30.glGetUniformLocation(sceneProgramId, "uColor2[$i]")
                locRealism[i] = GLES30.glGetUniformLocation(sceneProgramId, "uRealism[$i]")
            }
        }

        // Passthrough fallback uniforms
        if (passthroughProgramId != 0) {
            locPassTexMatrix = GLES30.glGetUniformLocation(passthroughProgramId, "uTexMatrix")
            locPassMirrorX = GLES30.glGetUniformLocation(passthroughProgramId, "uMirrorX")
            locPassCropScale = GLES30.glGetUniformLocation(passthroughProgramId, "uCamCropScale")
            locPassTexSampler = GLES30.glGetUniformLocation(passthroughProgramId, "uTexSampler")
        }

        // Pass 1 Trail uniforms
        if (trailProgramId != 0) {
            locTrailPrevTex = GLES30.glGetUniformLocation(trailProgramId, "uPrevTrailTex")
            locTrailRes = GLES30.glGetUniformLocation(trailProgramId, "uResolution")
            locTrailTime = GLES30.glGetUniformLocation(trailProgramId, "uTime")
            locTrailDelta = GLES30.glGetUniformLocation(trailProgramId, "uDeltaTime")
            locTrailGravity = GLES30.glGetUniformLocation(trailProgramId, "uGravity")
            locTrailHandVel = GLES30.glGetUniformLocation(trailProgramId, "uHandVel")
            locTrailIgnition = GLES30.glGetUniformLocation(trailProgramId, "uIgnition")
            locTrailLayerCount = GLES30.glGetUniformLocation(trailProgramId, "uLayerCount")
            for (i in 0 until VfxShaderSource.MAX_LAYERS) {
                locTrailEffectType[i] = GLES30.glGetUniformLocation(trailProgramId, "uEffectType[$i]")
                locTrailAnchor[i] = GLES30.glGetUniformLocation(trailProgramId, "uAnchor[$i]")
                locTrailTransform[i] = GLES30.glGetUniformLocation(trailProgramId, "uTransform[$i]")
                locTrailColor[i] = GLES30.glGetUniformLocation(trailProgramId, "uColor[$i]")
            }
        }

        // Pass 3 Bloom uniforms
        if (bloomProgramId != 0) {
            locBloomInputTex = GLES30.glGetUniformLocation(bloomProgramId, "uInputTex")
            locBloomTexelSize = GLES30.glGetUniformLocation(bloomProgramId, "uTexelSize")
            locBloomPassMode = GLES30.glGetUniformLocation(bloomProgramId, "uPassMode")
        }

        // Pass 4 Composite uniforms
        if (compositeProgramId != 0) {
            locCompSceneTex = GLES30.glGetUniformLocation(compositeProgramId, "uSceneTex")
            locCompBloomTex = GLES30.glGetUniformLocation(compositeProgramId, "uBloomTex")
            locCompRes = GLES30.glGetUniformLocation(compositeProgramId, "uResolution")
            locCompTime = GLES30.glGetUniformLocation(compositeProgramId, "uTime")
            locCompSplitPos = GLES30.glGetUniformLocation(compositeProgramId, "uSplitPos")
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
