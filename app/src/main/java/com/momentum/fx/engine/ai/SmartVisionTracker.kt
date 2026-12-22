package com.momentum.fx.engine.ai

import android.graphics.RectF
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.Segmenter
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import com.momentum.fx.domain.TrackingMode
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

enum class DetectedGesture(val label: String) {
    NONE("Scanning..."),
    PALM_IGNITE("PALM LOCK 🔥"),
    FIST_SMOLDER("FIST SMOLDER 💨"),
    TWO_HAND_SURGE("2-HAND SURGE ⚡"),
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
    val personMaskBytes: ByteArray,
    val velocityX: Float = 0f,
    val velocityY: Float = 0f,
    val ignitionLevel: Float = 1f,
    val isNeuralMask: Boolean = false
)

/**
 * Offline On-Device Hollywood Neural Vision Engine running on CameraX ImageAnalysis:
 *  1) Google ML Kit Neural Selfie Segmentation (STREAM_MODE) for crisp pixel-accurate hair,
 *     hand, and body silhouette mattes uploaded to OpenGL `uPersonMask`
 *  2) Google ML Kit Neural Face & Eye Landmark Detection for millimeter Eye Lock AND
 *     automatic Face-Box Exclusion during Palm Tracking (so fire locks strictly onto your
 *     raised palm & never jumps onto your face!)
 *  3) Real-time 2D Hand Velocity `(velocityX, velocityY)` + Open-Palm vs Closed-Fist
 *     `ignitionLevel` driving aerodynamic flame bending, smoke trails, and spark flinging!
 *  4) Graceful zero-crash fallback to fast downsampled YUV kernel on JVM tests or low-end devices.
 */
class SmartVisionTracker {

    companion object {
        const val GRID_W = 64
        const val GRID_H = 48
        const val NEURAL_MASK_W = 128
        const val NEURAL_MASK_H = 96
    }

    private var prevLuma: FloatArray? = null
    private var bgLuma: FloatArray? = null
    private val scratchY = FloatArray(GRID_W * GRID_H)
    private val scratchU = FloatArray(GRID_W * GRID_H)
    private val scratchV = FloatArray(GRID_W * GRID_H)
    private var scratchRawMask = FloatArray(GRID_W * GRID_H)
    private val neuralMaskBytes = ByteArray(NEURAL_MASK_W * NEURAL_MASK_H)

    private var smoothX = 0.5f
    private var smoothY = 0.5f
    private var smoothScale = 1.0f
    private var smoothVelX = 0f
    private var smoothVelY = 0f
    private var smoothIgnition = 0.92f
    private var prevActiveWeight = 0f
    private var frameCounter = 0

    // Cached neural face landmarks & exclusion rect across interleaved frames
    private var lastFaceBoxNorm: RectF? = null
    private var lastEyesMidX: Float? = null
    private var lastEyesMidY: Float? = null
    private var lastEyesScale: Float? = null

    private var segmenter: Segmenter? = null
    private var faceDetector: FaceDetector? = null
    private var mlKitInitAttempted = false

    private fun ensureMlKitClients() {
        if (mlKitInitAttempted) return
        mlKitInitAttempted = true
        runCatching {
            val segOpts = SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.STREAM_MODE)
                .build()
            segmenter = Segmentation.getClient(segOpts)
        }
        runCatching {
            val faceOpts = FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .setMinFaceSize(0.14f)
                .build()
            faceDetector = FaceDetection.getClient(faceOpts)
        }
    }

    fun reset() {
        prevLuma = null
        bgLuma = null
        smoothX = 0.5f
        smoothY = 0.5f
        smoothScale = 1.0f
        smoothVelX = 0f
        smoothVelY = 0f
        smoothIgnition = 0.92f
        prevActiveWeight = 0f
        lastFaceBoxNorm = null
        lastEyesMidX = null
        lastEyesMidY = null
        lastEyesScale = null
        frameCounter = 0
    }

    fun close() {
        runCatching { segmenter?.close() }
        runCatching { faceDetector?.close() }
        segmenter = null
        faceDetector = null
        mlKitInitAttempted = false
    }

    @OptIn(ExperimentalGetImage::class)
    fun analyzeImageProxy(
        image: ImageProxy,
        mode: TrackingMode,
        mirrorHorizontal: Boolean
    ): VisionTrackingResult {
        ensureMlKitClients()
        frameCounter++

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

        // 1) Run Neural ML Kit Selfie Segmentation & Face Detection directly on MediaImage
        var gotNeuralMask = false
        val mediaImage = image.image
        if (mediaImage != null) {
            val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
            val rotW = if (rotation == 90 || rotation == 270) h.toFloat() else w.toFloat()
            val rotH = if (rotation == 90 || rotation == 270) w.toFloat() else h.toFloat()

            // Neural Face & Eye Detection (every 2nd frame for ultra-smooth 30fps performance)
            if (frameCounter % 2 == 1) {
                faceDetector?.let { det ->
                    runCatching {
                        val faces = Tasks.await(det.process(inputImage), 30L, TimeUnit.MILLISECONDS)
                        val primaryFace = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                        if (primaryFace != null) {
                            val b = primaryFace.boundingBox
                            val leftN = (b.left / rotW).coerceIn(0f, 1f)
                            val rightN = (b.right / rotW).coerceIn(0f, 1f)
                            val topN = (b.top / rotH).coerceIn(0f, 1f)
                            val botN = (b.bottom / rotH).coerceIn(0f, 1f)
                            lastFaceBoxNorm = if (mirrorHorizontal) {
                                RectF(1f - rightN, topN, 1f - leftN, botN)
                            } else {
                                RectF(leftN, topN, rightN, botN)
                            }
                            val le = primaryFace.getLandmark(FaceLandmark.LEFT_EYE)?.position
                            val re = primaryFace.getLandmark(FaceLandmark.RIGHT_EYE)?.position
                            if (le != null && re != null) {
                                val midXRaw = ((le.x + re.x) * 0.5f / rotW).coerceIn(0.08f, 0.92f)
                                lastEyesMidX = if (mirrorHorizontal) 1f - midXRaw else midXRaw
                                lastEyesMidY = ((le.y + re.y) * 0.5f / rotH).coerceIn(0.08f, 0.90f)
                                val eyeDist = hypot((re.x - le.x).toDouble(), (re.y - le.y).toDouble()).toFloat() / rotW
                                lastEyesScale = (eyeDist * 5.2f).coerceIn(0.65f, 1.85f)
                            } else {
                                val fb = lastFaceBoxNorm!!
                                lastEyesMidX = fb.centerX()
                                lastEyesMidY = fb.top + fb.height() * 0.38f
                                lastEyesScale = (fb.width() * 3.0f).coerceIn(0.70f, 1.75f)
                            }
                        } else {
                            lastFaceBoxNorm = null
                            lastEyesMidX = null
                            lastEyesMidY = null
                        }
                    }
                }
            }

            // Neural Selfie/Person Silhouette Mask (128x96 crisp alpha matte for fingers, hair & body!)
            segmenter?.let { seg ->
                runCatching {
                    val mask = Tasks.await(seg.process(inputImage), 38L, TimeUnit.MILLISECONDS)
                    val mw = mask.width
                    val mh = mask.height
                    val floatBuf = mask.buffer
                    if (mw > 0 && mh > 0) {
                        floatBuf.rewind()
                        for (oy in 0 until NEURAL_MASK_H) {
                            val sy = ((oy + 0.5f) / NEURAL_MASK_H * mh).toInt().coerceIn(0, mh - 1)
                            for (ox in 0 until NEURAL_MASK_W) {
                                val nx = (ox + 0.5f) / NEURAL_MASK_W
                                val mx = if (mirrorHorizontal) 1f - nx else nx
                                val sx = (mx * mw).toInt().coerceIn(0, mw - 1)
                                val idx = sy * mw + sx
                                val prob = if (idx * 4 + 3 < floatBuf.limit()) floatBuf.getFloat(idx * 4) else 0f
                                neuralMaskBytes[oy * NEURAL_MASK_W + ox] =
                                    (prob.coerceIn(0f, 1f) * 255f).toInt().toByte()
                            }
                        }
                        gotNeuralMask = true
                    }
                }
            }
        }

        // 2) Run hybrid hand/velocity/ignition fusion using the neural person matte & face exclusion box!
        val faceBox = lastFaceBoxNorm
        return analyzeDownsampledYuv(
            yGrid = yGrid,
            uGrid = uGrid,
            vGrid = vGrid,
            width = GRID_W,
            height = GRID_H,
            mode = mode,
            neuralMask = if (gotNeuralMask) neuralMaskBytes else null,
            neuralMaskW = NEURAL_MASK_W,
            neuralMaskH = NEURAL_MASK_H,
            faceExcludeLeft = faceBox?.left ?: -1f,
            faceExcludeTop = faceBox?.top ?: -1f,
            faceExcludeRight = faceBox?.right ?: -1f,
            faceExcludeBottom = faceBox?.bottom ?: -1f,
            neuralEyeX = lastEyesMidX,
            neuralEyeY = lastEyesMidY,
            neuralEyeScale = lastEyesScale
        )
    }

    /**
     * Pure JVM-testable hybrid vision kernel combining neural segmentation + face exclusion +
     * YCbCr skin/motion hand velocity & open-palm vs closed-fist ignition detection.
     */
    fun analyzeDownsampledYuv(
        yGrid: FloatArray,
        uGrid: FloatArray,
        vGrid: FloatArray,
        width: Int = GRID_W,
        height: Int = GRID_H,
        mode: TrackingMode,
        neuralMask: ByteArray? = null,
        neuralMaskW: Int = width,
        neuralMaskH: Int = height,
        faceExcludeLeft: Float = -1f,
        faceExcludeTop: Float = -1f,
        faceExcludeRight: Float = -1f,
        faceExcludeBottom: Float = -1f,
        neuralEyeX: Float? = null,
        neuralEyeY: Float? = null,
        neuralEyeScale: Float? = null
    ): VisionTrackingResult {
        val count = width * height
        val previous = prevLuma ?: yGrid.copyOf()
        val background = bgLuma ?: yGrid.copyOf()

        var sumX = 0f
        var sumY = 0f
        var sumW = 0f
        var skinPixelCount = 0

        var leftW = 0f
        var rightW = 0f
        var leftX = 0f
        var rightX = 0f

        if (scratchRawMask.size != count) {
            scratchRawMask = FloatArray(count)
        }
        val rawMask = scratchRawMask
        val hasFaceBox = faceExcludeRight > faceExcludeLeft && faceExcludeBottom > faceExcludeTop

        for (gy in 0 until height) {
            val ny = (gy + 0.5f) / height
            for (gx in 0 until width) {
                val nx = (gx + 0.5f) / width
                val idx = gy * width + gx

                val y = yGrid[idx]
                val cb = uGrid[idx]
                val cr = vGrid[idx]

                // Sample crisp neural person silhouette if available (strips 100% of background walls/lamps!)
                val neuralFg = if (neuralMask != null) {
                    val mx = (nx * neuralMaskW).toInt().coerceIn(0, neuralMaskW - 1)
                    val my = (ny * neuralMaskH).toInt().coerceIn(0, neuralMaskH - 1)
                    (neuralMask[my * neuralMaskW + mx].toInt() and 0xFF) / 255f
                } else {
                    -1f
                }

                // Broad YCbCr skin-tone probability covering all skin tones & warm/cool lighting
                val isSkin = (cb in 75f..129f) && (cr in 131f..178f) && (y > 38f)
                val skinScore = if (isSkin) 1.0f else 0.0f

                val frameDelta = abs(y - previous[idx]) / 255f
                val bgDelta = abs(y - background[idx]) / 255f
                background[idx] = background[idx] * 0.965f + y * 0.035f

                val centerBias = 1.0f - (abs(nx - 0.5f) * 1.15f).coerceIn(0f, 0.8f)
                val fgProb = if (neuralFg >= 0f) {
                    neuralFg
                } else {
                    (skinScore * 0.72f +
                        (bgDelta * 3.8f).coerceIn(0f, 0.9f) +
                        (frameDelta * 4.5f).coerceIn(0f, 0.8f) * centerBias).coerceIn(0f, 1f)
                }
                rawMask[idx] = fgProb

                // Exclude neural face box (slightly padded) during Palm / Hand tracking so fire locks to HAND, not FACE!
                val insideFace = hasFaceBox &&
                    nx in (faceExcludeLeft - 0.03f)..(faceExcludeRight + 0.03f) &&
                    ny in (faceExcludeTop - 0.04f)..(faceExcludeBottom + 0.05f)

                val fgGate = if (neuralFg >= 0f) {
                    if (neuralFg > 0.35f) 1.0f else 0.04f
                } else {
                    1.0f
                }

                val targetWeight = when (mode) {
                    TrackingMode.AI_FACE_EYES -> {
                        val upperBand = if (ny in 0.10f..0.62f) 1.0f else 0.12f
                        skinScore * upperBand * (0.4f + centerBias) * fgGate
                    }
                    TrackingMode.AI_TWO_HANDS -> {
                        val notFace = if (insideFace) 0.05f else 1.0f
                        (skinScore * 0.9f + (frameDelta * 5.0f).coerceIn(0f, 1.2f)) *
                            (if (ny in 0.20f..0.88f) 1.0f else 0.2f) * fgGate * notFace
                    }
                    else -> {
                        // AI_HAND_PALM: strictly favor raised non-face foreground skin/hand pixels + motion
                        val notFace = if (insideFace) 0.03f else 1.0f
                        val palmBoost = skinScore * (0.65f + (frameDelta * 6.5f).coerceIn(0f, 2.0f)) +
                            (frameDelta * 2.2f).coerceIn(0f, 0.65f)
                        palmBoost * fgGate * notFace
                    }
                }

                if (targetWeight > 0.24f) {
                    sumX += nx * targetWeight
                    sumY += ny * targetWeight
                    sumW += targetWeight
                    if (isSkin && !insideFace) skinPixelCount++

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

        // Use crisp 128x96 ML Kit neural matte when available; fallback to 3x3 smoothed heuristic mask
        val outMaskW: Int
        val outMaskH: Int
        val outMaskBytes: ByteArray
        if (neuralMask != null) {
            outMaskW = neuralMaskW
            outMaskH = neuralMaskH
            outMaskBytes = neuralMask.copyOf()
        } else {
            outMaskW = width
            outMaskH = height
            outMaskBytes = ByteArray(count)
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
                    outMaskBytes[gy * width + gx] = ((acc / taps).coerceIn(0f, 1f) * 255f).toInt().toByte()
                }
            }
        }

        var confidence = (sumW / (count * 0.025f)).coerceIn(0f, 1f)
        var targetX = smoothX
        var targetY = smoothY
        var targetScale = smoothScale
        var gesture = DetectedGesture.NONE
        var impulse = 0f
        var targetIgnition = 0.88f

        if (mode == TrackingMode.AI_FACE_EYES && neuralEyeX != null && neuralEyeY != null) {
            // Millimeter-accurate ML Kit neural eye lock!
            targetX = neuralEyeX
            targetY = neuralEyeY
            targetScale = neuralEyeScale ?: 1.0f
            confidence = 0.96f
            gesture = DetectedGesture.FACE_LOCK
            targetIgnition = 1.0f
        } else if (confidence > 0.10f && sumW > 0.001f) {
            targetX = (sumX / sumW).coerceIn(0.08f, 0.92f)
            // Float fireball slightly above palm center so flame rises organically from the open hand
            val handOffsetY = if (mode == TrackingMode.AI_HAND_PALM) -0.035f else 0f
            targetY = ((sumY / sumW) + handOffsetY).coerceIn(0.12f, 0.88f)

            val areaRatio = sqrt((sumW / count).coerceIn(0.01f, 0.5f))
            targetScale = (0.72f + areaRatio * 1.45f).coerceIn(0.65f, 1.85f)

            val growthBurst = ((sumW - prevActiveWeight) / (count * 0.035f)).coerceIn(0f, 1f)
            val palmAreaFrac = skinPixelCount.toFloat() / count.toFloat()

            gesture = when {
                mode == TrackingMode.AI_FACE_EYES -> DetectedGesture.FACE_LOCK
                mode == TrackingMode.AI_TWO_HANDS && leftW > 4f && rightW > 4f -> {
                    val spread = abs((rightX / rightW) - (leftX / leftW))
                    targetScale = (0.85f + spread * 1.5f).coerceIn(0.8f, 1.95f)
                    impulse = spread.coerceIn(0.2f, 1f)
                    targetIgnition = (0.7f + spread * 0.5f).coerceIn(0.7f, 1.25f)
                    DetectedGesture.TWO_HAND_SURGE
                }
                else -> {
                    impulse = growthBurst
                    // Open palm (larger visible skin patch) ignites bright; closed fist / tiny area smolders!
                    targetIgnition = (0.40f + (palmAreaFrac * 15f) + growthBurst * 0.45f).coerceIn(0.38f, 1.28f)
                    if (palmAreaFrac < 0.022f && growthBurst < 0.12f) {
                        DetectedGesture.FIST_SMOLDER
                    } else {
                        DetectedGesture.PALM_IGNITE
                    }
                }
            }
        } else {
            // Smooth ambient idle burn when hand not yet raised
            targetIgnition = 0.85f
        }
        prevActiveWeight = prevActiveWeight * 0.7f + sumW * 0.3f

        // Compute damped 2D hand velocity (normalized UV units per second) for aerodynamic flame bending & trails
        val prevSmoothX = smoothX
        val prevSmoothY = smoothY
        val alpha = if (confidence > 0.45f) 0.36f else 0.18f
        smoothX += (targetX - smoothX) * alpha
        smoothY += (targetY - smoothY) * alpha
        smoothScale += (targetScale - smoothScale) * 0.22f
        smoothIgnition += (targetIgnition - smoothIgnition) * 0.20f

        val instVelX = ((smoothX - prevSmoothX) * 24f).coerceIn(-2.2f, 2.2f)
        val instVelY = ((smoothY - prevSmoothY) * 24f).coerceIn(-2.2f, 2.2f)
        smoothVelX = smoothVelX * 0.62f + instVelX * 0.38f
        smoothVelY = smoothVelY * 0.62f + instVelY * 0.38f

        return VisionTrackingResult(
            anchorX = smoothX,
            anchorY = smoothY,
            suggestedScale = smoothScale,
            confidence = confidence,
            gesture = gesture,
            gestureImpulse = impulse,
            maskWidth = outMaskW,
            maskHeight = outMaskH,
            personMaskBytes = outMaskBytes,
            velocityX = smoothVelX,
            velocityY = smoothVelY,
            ignitionLevel = smoothIgnition,
            isNeuralMask = neuralMask != null
        )
    }
}
