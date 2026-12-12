package com.momentum.fx.engine.ai

import androidx.camera.core.ImageProxy
import com.momentum.fx.domain.TrackingMode
import kotlin.math.abs
import kotlin.math.sqrt

enum class DetectedGesture(val label: String) {
    NONE("Scanning..."),
    PALM_IGNITE("PALM LOCK ⚡"),
    TWO_HAND_SURGE("2-HAND SURGE 🔥"),
    FACE_LOCK("EYE LOCK 👁️")
}

data class VisionTrackingResult(
    val anchorX: Float,
    val anchorY: Float,
    val suggestedScale: Float,
    val confidence: Float,
    val gesture: DetectedGesture,
    val gestureImpulse: Float,
    val maskWidth: Int,
    val maskHeight: Int,
    val personMaskBytes: ByteArray
)

/**
 * Lightweight, 100% offline, real-time on-device Vision Engine running on CameraX ImageAnalysis.
 * Combines YCbCr skin probability, temporal motion energy, and adaptive background modeling to:
 *  1) Lock superpowers onto moving palms, eyes/face, or two-hand bridges at 30fps
 *  2) Detect Gesture Cast bursts (sudden palm thrust / two-hand energy surge)
 *  3) Generate a 64x48 smooth foreground subject mask uploaded to OpenGL uPersonMask for Behind-Person occlusion
 */
class SmartVisionTracker {

    companion object {
        const val GRID_W = 64
        const val GRID_H = 48
    }

    private var prevLuma: FloatArray? = null
    private var bgLuma: FloatArray? = null
    private val scratchY = FloatArray(GRID_W * GRID_H)
    private val scratchU = FloatArray(GRID_W * GRID_H)
    private val scratchV = FloatArray(GRID_W * GRID_H)
    private var scratchRawMask = FloatArray(GRID_W * GRID_H)
    private var smoothX = 0.5f
    private var smoothY = 0.5f
    private var smoothScale = 1.0f
    private var prevActiveWeight = 0f

    fun reset() {
        prevLuma = null
        bgLuma = null
        smoothX = 0.5f
        smoothY = 0.5f
        smoothScale = 1.0f
        prevActiveWeight = 0f
    }

    fun analyzeImageProxy(
        image: ImageProxy,
        mode: TrackingMode,
        mirrorHorizontal: Boolean
    ): VisionTrackingResult {
        val w = image.width
        val h = image.height
        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]

        val yBuf = yPlane.buffer
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer

        val yRowStride = yPlane.rowStride
        val yPixStride = yPlane.pixelStride
        val uvRowStride = uPlane.rowStride
        val uvPixStride = uPlane.pixelStride

        val yGrid = scratchY
        val uGrid = scratchU
        val vGrid = scratchV

        val rotation = image.imageInfo.rotationDegrees

        for (gy in 0 until GRID_H) {
            val ny = (gy + 0.5f) / GRID_H
            for (gx in 0 until GRID_W) {
                val nxRaw = (gx + 0.5f) / GRID_W
                val nx = if (mirrorHorizontal) 1f - nxRaw else nxRaw

                // Map display normalized (nx, ny) back to sensor buffer coordinates according to rotation
                val (sxNorm, syNorm) = when (rotation) {
                    90 -> ny to (1f - nx)
                    270 -> (1f - ny) to nx
                    180 -> (1f - nx) to (1f - ny)
                    else -> nx to ny
                }
                val sx = (sxNorm * (w - 1)).toInt().coerceIn(0, w - 1)
                val sy = (syNorm * (h - 1)).toInt().coerceIn(0, h - 1)

                val yIdx = sy * yRowStride + sx * yPixStride
                val uvIdx = (sy / 2) * uvRowStride + (sx / 2) * uvPixStride

                val outIdx = gy * GRID_W + gx
                yGrid[outIdx] = if (yIdx in 0 until yBuf.limit()) (yBuf.get(yIdx).toInt() and 0xFF).toFloat() else 0f
                uGrid[outIdx] = if (uvIdx in 0 until uBuf.limit()) (uBuf.get(uvIdx).toInt() and 0xFF).toFloat() else 128f
                vGrid[outIdx] = if (uvIdx in 0 until vBuf.limit()) (vBuf.get(uvIdx).toInt() and 0xFF).toFloat() else 128f
            }
        }

        return analyzeDownsampledYuv(yGrid, uGrid, vGrid, GRID_W, GRID_H, mode)
    }

    /**
     * Pure JVM-testable vision kernel operating on a downsampled YUV grid.
     */
    fun analyzeDownsampledYuv(
        yGrid: FloatArray,
        uGrid: FloatArray,
        vGrid: FloatArray,
        width: Int = GRID_W,
        height: Int = GRID_H,
        mode: TrackingMode
    ): VisionTrackingResult {
        val count = width * height
        val previous = prevLuma ?: yGrid.copyOf()
        val background = bgLuma ?: yGrid.copyOf()

        var sumX = 0f
        var sumY = 0f
        var sumW = 0f

        var leftW = 0f
        var rightW = 0f
        var leftX = 0f
        var rightX = 0f

        if (scratchRawMask.size != count) {
            scratchRawMask = FloatArray(count)
        }
        val rawMask = scratchRawMask

        for (gy in 0 until height) {
            val ny = (gy + 0.5f) / height
            for (gx in 0 until width) {
                val nx = (gx + 0.5f) / width
                val idx = gy * width + gx

                val y = yGrid[idx]
                val cb = uGrid[idx]
                val cr = vGrid[idx]

                // YCbCr skin-tone likelihood (covers wide range of skin tones & indoor lighting)
                val isSkin = (cb in 77f..127f) && (cr in 133f..176f) && (y > 42f)
                val skinScore = if (isSkin) 1.0f else 0.0f

                val frameDelta = abs(y - previous[idx]) / 255f
                val bgDelta = abs(y - background[idx]) / 255f

                // Slowly adapt background model only where little motion occurs
                background[idx] = background[idx] * 0.965f + y * 0.035f

                // Foreground subject probability for Behind-Person occlusion mask
                val centerBias = 1.0f - (abs(nx - 0.5f) * 1.15f).coerceIn(0f, 0.8f)
                val fgProb = (
                    skinScore * 0.72f +
                        (bgDelta * 3.8f).coerceIn(0f, 0.9f) +
                        (frameDelta * 4.5f).coerceIn(0f, 0.8f) * centerBias
                    ).coerceIn(0f, 1f)
                rawMask[idx] = fgProb

                // Mode-specific target anchor weighting
                val targetWeight = when (mode) {
                    TrackingMode.AI_FACE_EYES -> {
                        val upperBand = if (ny in 0.12f..0.62f) 1.0f else 0.15f
                        skinScore * upperBand * (0.4f + centerBias)
                    }
                    TrackingMode.AI_TWO_HANDS -> {
                        (skinScore * 0.8f + (frameDelta * 5.0f).coerceIn(0f, 1.2f)) * (if (ny in 0.22f..0.85f) 1.0f else 0.2f)
                    }
                    else -> {
                        // AI_HAND_PALM / default: strongly favor active moving skin/hand region
                        skinScore * (0.45f + (frameDelta * 6.5f).coerceIn(0f, 2.0f)) +
                            (frameDelta * 2.8f).coerceIn(0f, 0.8f)
                    }
                }

                if (targetWeight > 0.22f) {
                    sumX += nx * targetWeight
                    sumY += ny * targetWeight
                    sumW += targetWeight

                    if (nx < 0.5f) {
                        leftW += targetWeight
                        leftX += nx * targetWeight
                    } else {
                        rightW += targetWeight
                        rightX += nx * targetWeight
                    }
                }
            }
        }

        prevLuma = yGrid.copyOf()
        bgLuma = background

        // Smooth 3x3 box blur on the foreground mask so edges look cinematic when upscaled on GPU
        val blurredMask = ByteArray(count)
        for (gy in 0 until height) {
            for (gx in 0 until width) {
                var acc = 0f
                var taps = 0
                for (dy in -1..1) {
                    val yy = (gy + dy).coerceIn(0, height - 1)
                    for (dx in -1..1) {
                        val xx = (gx + dx).coerceIn(0, width - 1)
                        acc += rawMask[yy * width + xx]
                        taps++
                    }
                }
                val avg = (acc / taps).coerceIn(0f, 1f)
                blurredMask[gy * width + gx] = (avg * 255f).toInt().coerceIn(0, 255).toByte()
            }
        }

        val confidence = (sumW / (count * 0.045f)).coerceIn(0f, 1f)
        var targetX = smoothX
        var targetY = smoothY
        var targetScale = smoothScale
        var gesture = DetectedGesture.NONE
        var impulse = 0f

        if (confidence > 0.16f && sumW > 0.001f) {
            targetX = (sumX / sumW).coerceIn(0.10f, 0.90f)
            targetY = (sumY / sumW).coerceIn(0.14f, 0.88f)

            val areaRatio = sqrt((sumW / count).coerceIn(0.01f, 0.5f))
            targetScale = (0.72f + areaRatio * 1.45f).coerceIn(0.65f, 1.85f)

            val growthBurst = ((sumW - prevActiveWeight) / (count * 0.04f)).coerceIn(0f, 1f)

            gesture = when {
                mode == TrackingMode.AI_FACE_EYES -> DetectedGesture.FACE_LOCK
                mode == TrackingMode.AI_TWO_HANDS && leftW > 4f && rightW > 4f -> {
                    val spread = abs((rightX / rightW) - (leftX / leftW))
                    targetScale = (0.85f + spread * 1.5f).coerceIn(0.8f, 1.95f)
                    impulse = spread.coerceIn(0.2f, 1f)
                    DetectedGesture.TWO_HAND_SURGE
                }
                else -> {
                    impulse = growthBurst
                    DetectedGesture.PALM_IGNITE
                }
            }
        }
        prevActiveWeight = prevActiveWeight * 0.7f + sumW * 0.3f

        // Smooth EMA tracking filter to eliminate jitter
        val alpha = if (confidence > 0.45f) 0.32f else 0.16f
        smoothX += (targetX - smoothX) * alpha
        smoothY += (targetY - smoothY) * alpha
        smoothScale += (targetScale - smoothScale) * 0.20f

        return VisionTrackingResult(
            anchorX = smoothX,
            anchorY = smoothY,
            suggestedScale = smoothScale,
            confidence = confidence,
            gesture = gesture,
            gestureImpulse = impulse,
            maskWidth = width,
            maskHeight = height,
            personMaskBytes = blurredMask
        )
    }
}
