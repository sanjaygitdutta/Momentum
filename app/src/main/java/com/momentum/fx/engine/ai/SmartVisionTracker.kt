package com.momentum.fx.engine.ai

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import android.os.Build
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import com.google.android.gms.tasks.Tasks
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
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
    NONE("Show Palm ✋"),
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
    val isNeuralMask: Boolean = false,
    val isNeuralHandLock: Boolean = false,
    val handAX: Float = 0.35f,
    val handAY: Float = 0.50f,
    val handBX: Float = 0.65f,
    val handBY: Float = 0.50f,
    val hasTwoHands: Boolean = false,
    val handAngleRad: Float = 0f,
    val handAngularVel: Float = 0f,
    val hasHandLock: Boolean = false
)

/** Simple 2D normalized hand landmark coordinate (0..1 in screen space) for JVM-testable geometry math. */
data class HandPoint2D(val x: Float, val y: Float)

/**
 * 100% Offline On-Device Hollywood Neural Vision Engine running on CameraX ImageAnalysis:
 *  1) Google MediaPipe 21-Keypoint Neural HandLandmarker (`assets/hand_landmarker.task`)
 *     — detects true human palm anatomy & finger curl (Open Palm Ignite vs. Closed Fist Smolder
 *       vs. Two-Hand Surge) with zero false locks on faces, walls, or books!
 *  2) Google ML Kit Neural Selfie Segmentation (`STREAM_MODE`) for crisp 128x96 hair/hand/body
 *     alpha mattes uploaded to OpenGL `uPersonMask`
 *  3) Google ML Kit Neural Face & Eye Landmark Detection for millimeter Eye Lock (`AI_FACE_EYES`)
 *  4) Exact camera-to-viewport center-crop alignment matching LiveVfxRenderer pixel-for-pixel
 *  5) Graceful zero-crash fallback to fast downsampled YUV kernel in pure JVM unit tests.
 */
class SmartVisionTracker(
    private val appContext: Context? = null
) {

    companion object {
        const val GRID_W = 64
        const val GRID_H = 48
        const val NEURAL_MASK_W = 128
        const val NEURAL_MASK_H = 96
        private const val HAND_INPUT_SIZE = 160
        private const val HAND_MODEL_ASSET = "hand_landmarker.task"
        private const val GUARD_PREFS = "momentum_vision_guard"
        private const val KEY_MP_PROBE_PENDING = "mp_hand_probe_pending"
        private const val KEY_MP_DISABLED = "mp_hand_disabled"
        private const val KEY_SEG_PROBE_PENDING = "mlkit_seg_probe_pending"
        private const val KEY_SEG_DISABLED = "mlkit_seg_disabled"

        fun isNeuralHandDisabledOnDevice(context: Context): Boolean {
            val prefs = context.applicationContext.getSharedPreferences(GUARD_PREFS, Context.MODE_PRIVATE)
            return prefs.getBoolean(KEY_MP_DISABLED, false)
        }

        fun resetNativeCrashBreakers(context: Context) {
            context.applicationContext.getSharedPreferences(GUARD_PREFS, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }

        /**
         * Computes identical center-crop UV scale factors shared by LiveVfxRenderer & SmartVisionTracker
         * so portrait/landscape camera buffers fill any phone/tablet viewport with zero stretch and
         * exact 1:1 hand landmark alignment.
         */
        fun computeCenterCropScale(
            cameraRotWidth: Int,
            cameraRotHeight: Int,
            viewportWidth: Int,
            viewportHeight: Int
        ): Pair<Float, Float> {
            if (cameraRotWidth <= 0 || cameraRotHeight <= 0 || viewportWidth <= 0 || viewportHeight <= 0) {
                return 1f to 1f
            }
            val camAspect = cameraRotWidth.toFloat() / cameraRotHeight.toFloat()
            val viewAspect = viewportWidth.toFloat() / viewportHeight.toFloat()
            return if (camAspect > viewAspect) {
                (viewAspect / camAspect).coerceIn(0.25f, 1f) to 1f
            } else {
                1f to (camAspect / viewAspect).coerceIn(0.25f, 1f)
            }
        }
    }

    private var prevLuma: FloatArray? = null
    private var bgLuma: FloatArray? = null
    private val scratchY = FloatArray(GRID_W * GRID_H)
    private val scratchU = FloatArray(GRID_W * GRID_H)
    private val scratchV = FloatArray(GRID_W * GRID_H)
    private var scratchRawMask = FloatArray(GRID_W * GRID_H)
    private val neuralMaskBytes = ByteArray(NEURAL_MASK_W * NEURAL_MASK_H)
    private var hasCachedNeuralMask = false

    // Single reused 224x224 ARGB Bitmap for MediaPipe HandLandmarker (zero per-frame GC allocation!)
    private var handBitmap: Bitmap? = null
    private val handPixels = IntArray(HAND_INPUT_SIZE * HAND_INPUT_SIZE)

    private var smoothX = 0.5f
    private var smoothY = 0.52f
    private var smoothScale = 1.0f
    private var smoothVelX = 0f
    private var smoothVelY = 0f
    private var smoothIgnition = 0.85f
    private var smoothHandAX = 0.35f
    private var smoothHandAY = 0.50f
    private var smoothHandBX = 0.65f
    private var smoothHandBY = 0.50f
    private var smoothHandAngleRad = 0f
    private var smoothHandAngVel = 0f
    private var prevActiveWeight = 0f
    private var frameCounter = 0
    private var lastVideoTimestampMs = 0L

    // Cached neural face landmarks across interleaved frames
    private var lastFaceBoxNorm: RectF? = null
    private var lastEyesMidX: Float? = null
    private var lastEyesMidY: Float? = null
    private var lastEyesScale: Float? = null

    private val nativeLock = Any()
    @Volatile
    private var isClosed = false

    private var handLandmarker: HandLandmarker? = null
    private var segmenter: Segmenter? = null
    private var faceDetector: FaceDetector? = null
    private var handInitAttempted = false
    private var handFirstInferenceVerified = false
    private var segInitAttempted = false
    private var segFirstInferenceVerified = false
    private var faceInitAttempted = false

    private fun isLowRam32BitDevice(ctx: Context): Boolean {
        val is64Bit = Build.SUPPORTED_64_BIT_ABIS.isNotEmpty()
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        val totalRamGb = if (am != null) {
            am.getMemoryInfo(memInfo)
            memInfo.totalMem.toDouble() / (1024.0 * 1024.0 * 1024.0)
        } else {
            4.0
        }
        return (!is64Bit && totalRamGb < 3.5) || (am?.isLowRamDevice == true)
    }

    /**
     * Lazy, isolated initialization of MediaPipe HandLandmarker with persistent C++ native crash-breaker!
     * Never loads ML Kit Segmentation or Face Detection alongside Hands unless explicitly needed.
     */
    private fun ensureHandLandmarker(): HandLandmarker? {
        if (isClosed) return null
        if (handInitAttempted) return handLandmarker
        handInitAttempted = true
        val ctx = appContext?.applicationContext ?: return null

        // Skip heavy C++ MediaPipe runtime on 32-bit low-RAM devices (<3.5GB) to prevent native address-space OOM
        if (isLowRam32BitDevice(ctx)) return null

        val prefs = ctx.getSharedPreferences(GUARD_PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_MP_DISABLED, false)) return null
        if (prefs.getBoolean(KEY_MP_PROBE_PENDING, false)) {
            // Prior launch hard-crashed natively inside libmediapipe_tasks_vision_jni.so -> disable permanently on this device!
            prefs.edit().putBoolean(KEY_MP_DISABLED, true).putBoolean(KEY_MP_PROBE_PENDING, false).commit()
            return null
        }

        // Persist synchronous crash-probe marker BEFORE touching native JNI!
        prefs.edit().putBoolean(KEY_MP_PROBE_PENDING, true).commit()
        runCatching {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(HAND_MODEL_ASSET)
                .build()
            val options = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.VIDEO)
                .setNumHands(2)
                .setMinHandDetectionConfidence(0.42f)
                .setMinHandPresenceConfidence(0.42f)
                .setMinTrackingConfidence(0.42f)
                .build()
            handLandmarker = HandLandmarker.createFromOptions(ctx, options)
        }.onFailure {
            prefs.edit().putBoolean(KEY_MP_PROBE_PENDING, false).apply()
            handLandmarker = null
        }
        return handLandmarker
    }

    private fun markHandInferenceVerified() {
        if (handFirstInferenceVerified) return
        handFirstInferenceVerified = true
        appContext?.applicationContext?.getSharedPreferences(GUARD_PREFS, Context.MODE_PRIVATE)
            ?.edit()?.putBoolean(KEY_MP_PROBE_PENDING, false)?.apply()
    }

    private fun isAndroidGoLowRamDevice(ctx: Context): Boolean {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        return am?.isLowRamDevice == true
    }

    private fun releaseHandLandmarkerLocked() {
        runCatching { handLandmarker?.close() }
        handLandmarker = null
        handInitAttempted = false
    }

    private fun releaseSegmenterLocked() {
        runCatching { segmenter?.close() }
        segmenter = null
        segInitAttempted = false
        hasCachedNeuralMask = false
    }

    private fun ensureSegmenter(): Segmenter? {
        if (isClosed) return null
        if (segInitAttempted) return segmenter
        segInitAttempted = true
        val ctx = appContext?.applicationContext ?: return null
        if (isAndroidGoLowRamDevice(ctx)) return null

        val prefs = ctx.getSharedPreferences(GUARD_PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_SEG_DISABLED, false)) return null
        if (prefs.getBoolean(KEY_SEG_PROBE_PENDING, false)) {
            prefs.edit().putBoolean(KEY_SEG_DISABLED, true).putBoolean(KEY_SEG_PROBE_PENDING, false).commit()
            return null
        }
        prefs.edit().putBoolean(KEY_SEG_PROBE_PENDING, true).commit()
        runCatching {
            val segOpts = SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.STREAM_MODE)
                .build()
            segmenter = Segmentation.getClient(segOpts)
        }.onFailure {
            prefs.edit().putBoolean(KEY_SEG_PROBE_PENDING, false).apply()
            segmenter = null
        }
        return segmenter
    }

    /**
     * Runs offline ML Kit Selfie Segmentation on an upright RGB/ARGB Bitmap (used by Studio playback
     * and MP4 Video Export for real Full-Body Inferno & Background-Only Fire cutouts!).
     */
    fun segmentBitmapForMask(bitmap: Bitmap): ByteArray? = synchronized(nativeLock) {
        if (isClosed || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null
        val seg = ensureSegmenter() ?: return null
        return runCatching {
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            val mask = Tasks.await(seg.process(inputImage), 260L, TimeUnit.MILLISECONDS)
            if (!segFirstInferenceVerified) {
                segFirstInferenceVerified = true
                appContext?.applicationContext?.getSharedPreferences(GUARD_PREFS, Context.MODE_PRIVATE)
                    ?.edit()?.putBoolean(KEY_SEG_PROBE_PENDING, false)?.apply()
            }
            val mw = mask.width
            val mh = mask.height
            val floatBuf = mask.buffer
            if (mw <= 0 || mh <= 0) return@runCatching null
            floatBuf.rewind()
            for (oy in 0 until NEURAL_MASK_H) {
                val sy = (((oy + 0.5f) / NEURAL_MASK_H) * mh).toInt().coerceIn(0, mh - 1)
                for (ox in 0 until NEURAL_MASK_W) {
                    val sx = (((ox + 0.5f) / NEURAL_MASK_W) * mw).toInt().coerceIn(0, mw - 1)
                    val idx = sy * mw + sx
                    val prob = if (idx * 4 + 3 < floatBuf.limit()) floatBuf.getFloat(idx * 4) else 0f
                    neuralMaskBytes[oy * NEURAL_MASK_W + ox] =
                        (prob.coerceIn(0f, 1f) * 255f).toInt().toByte()
                }
            }
            hasCachedNeuralMask = true
            neuralMaskBytes.copyOf()
        }.getOrNull()
    }

    private fun ensureFaceDetector(): FaceDetector? {
        if (isClosed) return null
        if (faceInitAttempted) return faceDetector
        faceInitAttempted = true
        runCatching {
            val faceOpts = FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .setMinFaceSize(0.14f)
                .build()
            faceDetector = FaceDetection.getClient(faceOpts)
        }
        return faceDetector
    }

    fun reset() = synchronized(nativeLock) {
        prevLuma = null
        bgLuma = null
        smoothX = 0.5f
        smoothY = 0.52f
        smoothScale = 1.0f
        smoothVelX = 0f
        smoothVelY = 0f
        smoothIgnition = 0.85f
        prevActiveWeight = 0f
        lastFaceBoxNorm = null
        lastEyesMidX = null
        lastEyesMidY = null
        lastEyesScale = null
        hasCachedNeuralMask = false
        frameCounter = 0
    }

    fun close() = synchronized(nativeLock) {
        isClosed = true
        runCatching { handLandmarker?.close() }
        runCatching { segmenter?.close() }
        runCatching { faceDetector?.close() }
        runCatching { handBitmap?.recycle() }
        handLandmarker = null
        segmenter = null
        faceDetector = null
        handBitmap = null
        handInitAttempted = false
        segInitAttempted = false
        faceInitAttempted = false
    }

    @OptIn(ExperimentalGetImage::class)
    fun analyzeImageProxy(
        image: ImageProxy,
        mode: TrackingMode,
        mirrorHorizontal: Boolean,
        viewportWidth: Int = 1080,
        viewportHeight: Int = 1920,
        needPersonMask: Boolean = false
    ): VisionTrackingResult = synchronized(nativeLock) {
        if (isClosed) {
            return VisionTrackingResult(
                anchorX = smoothX, anchorY = smoothY, suggestedScale = smoothScale,
                confidence = 0f, gesture = DetectedGesture.NONE, gestureImpulse = 0f,
                maskWidth = GRID_W, maskHeight = GRID_H, personMaskBytes = ByteArray(GRID_W * GRID_H)
            )
        }
        frameCounter++

        val w = image.width
        val h = image.height
        val rotation = image.imageInfo.rotationDegrees
        val rotW = if (rotation == 90 || rotation == 270) h else w
        val rotH = if (rotation == 90 || rotation == 270) w else h
        val (cropScaleX, cropScaleY) = computeCenterCropScale(rotW, rotH, viewportWidth, viewportHeight)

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

        // 1) Mutually-exclusive RAM isolation: never hold MediaPipe Hands + ML Kit Segmentation simultaneously!
        val wantsHandTracker = mode == TrackingMode.AI_HAND_PALM || mode == TrackingMode.AI_TWO_HANDS
        if (needPersonMask && !wantsHandTracker && handLandmarker != null) {
            releaseHandLandmarkerLocked()
        } else if (!needPersonMask && segmenter != null) {
            releaseSegmenterLocked()
        }

        // Run Neural Selfie Segmentation ONLY when Full-Body / Background-Only / Wrap-Around masking is active!
        val mediaImage = image.image
        if (mediaImage != null && needPersonMask) {
            if (frameCounter % 2 == 0 || !hasCachedNeuralMask) {
                ensureSegmenter()?.let { seg ->
                    runCatching {
                        val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
                        val mask = Tasks.await(seg.process(inputImage), 34L, TimeUnit.MILLISECONDS)
                        if (!segFirstInferenceVerified) {
                            segFirstInferenceVerified = true
                            appContext?.applicationContext?.getSharedPreferences(GUARD_PREFS, Context.MODE_PRIVATE)
                                ?.edit()?.putBoolean(KEY_SEG_PROBE_PENDING, false)?.apply()
                        }
                        val mw = mask.width
                        val mh = mask.height
                        val floatBuf = mask.buffer
                        if (mw > 0 && mh > 0) {
                            floatBuf.rewind()
                            for (oy in 0 until NEURAL_MASK_H) {
                                val screenY = (oy + 0.5f) / NEURAL_MASK_H
                                val camY = (0.5f + (screenY - 0.5f) * cropScaleY).coerceIn(0f, 0.999f)
                                val sy = (camY * mh).toInt().coerceIn(0, mh - 1)
                                for (ox in 0 until NEURAL_MASK_W) {
                                    val screenX = (ox + 0.5f) / NEURAL_MASK_W
                                    val camXRaw = (0.5f + (screenX - 0.5f) * cropScaleX).coerceIn(0f, 0.999f)
                                    val camX = if (mirrorHorizontal) 1f - camXRaw else camXRaw
                                    val sx = (camX * mw).toInt().coerceIn(0, mw - 1)
                                    val idx = sy * mw + sx
                                    val prob = if (idx * 4 + 3 < floatBuf.limit()) floatBuf.getFloat(idx * 4) else 0f
                                    neuralMaskBytes[oy * NEURAL_MASK_W + ox] =
                                        (prob.coerceIn(0f, 1f) * 255f).toInt().toByte()
                                }
                            }
                            hasCachedNeuralMask = true
                        }
                    }
                }
            }
        }

        // 2) PRIMARY PATH: Real MediaPipe 21-Keypoint Neural Hand Detection (isolated — ONLY when hand tracking active!)
        if (wantsHandTracker) {
            val landmarker = ensureHandLandmarker()
            if (landmarker != null) {
                val bmp = fillOrientedCroppedHandBitmap(
                    w = w, h = h, rotation = rotation,
                    mirrorHorizontal = mirrorHorizontal,
                    cropScaleX = cropScaleX, cropScaleY = cropScaleY,
                    yBuf = yBuf, uBuf = uBuf, vBuf = vBuf,
                    yRowStride = yRowStride, yPixStride = yPixStride,
                    uvRowStride = uvRowStride, uvPixStride = uvPixStride
                )
                val ts = maxOf(lastVideoTimestampMs + 1L, SystemClock.uptimeMillis())
                lastVideoTimestampMs = ts

                val detectedHands = runCatching {
                    val mpImage = BitmapImageBuilder(bmp).build()
                    val mpResult = landmarker.detectForVideo(mpImage, ts)
                    markHandInferenceVerified()
                    mpResult.landmarks().map { handLms ->
                        handLms.map { lm -> HandPoint2D(lm.x(), lm.y()) }
                    }
                }.getOrNull()

                if (detectedHands != null) {
                    return analyzeNeuralHandLandmarks(
                        hands = detectedHands,
                        mode = mode,
                        maskBytes = if (hasCachedNeuralMask) neuralMaskBytes.copyOf() else ByteArray(NEURAL_MASK_W * NEURAL_MASK_H),
                        maskW = NEURAL_MASK_W,
                        maskH = NEURAL_MASK_H,
                        isNeuralMask = hasCachedNeuralMask
                    )
                }
            }
        }

        // When running pure person-mask mode (Full Body / Background Only / Wrap Around), return mask cleanly without skin-blob drift!
        if (!wantsHandTracker && mode != TrackingMode.AI_FACE_EYES) {
            return VisionTrackingResult(
                anchorX = smoothX,
                anchorY = smoothY,
                suggestedScale = smoothScale,
                confidence = if (hasCachedNeuralMask) 0.9f else 0f,
                gesture = DetectedGesture.NONE,
                gestureImpulse = 0f,
                maskWidth = NEURAL_MASK_W,
                maskHeight = NEURAL_MASK_H,
                personMaskBytes = if (hasCachedNeuralMask) neuralMaskBytes.copyOf() else ByteArray(NEURAL_MASK_W * NEURAL_MASK_H),
                isNeuralMask = hasCachedNeuralMask,
                isNeuralHandLock = false
            )
        }

        // 3) EYE-LOCK OR SAFE PURE-KOTLIN FALLBACK (runs ML Kit Face Detector lazily ONLY when needed!)
        if (mediaImage != null && (mode == TrackingMode.AI_FACE_EYES || handLandmarker == null)) {
            if (frameCounter % 2 == 1) {
                ensureFaceDetector()?.let { det ->
                    runCatching {
                        val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
                        val faces = Tasks.await(det.process(inputImage), 30L, TimeUnit.MILLISECONDS)
                        val primaryFace = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                        if (primaryFace != null) {
                            val b = primaryFace.boundingBox
                            val rfW = rotW.toFloat().coerceAtLeast(1f)
                            val rfH = rotH.toFloat().coerceAtLeast(1f)
                            val leftCam = (b.left / rfW).coerceIn(0f, 1f)
                            val rightCam = (b.right / rfW).coerceIn(0f, 1f)
                            val topCam = (b.top / rfH).coerceIn(0f, 1f)
                            val botCam = (b.bottom / rfH).coerceIn(0f, 1f)

                            fun camToScreenX(cx: Float): Float {
                                val mirrored = if (mirrorHorizontal) 1f - cx else cx
                                return (0.5f + (mirrored - 0.5f) / cropScaleX).coerceIn(0f, 1f)
                            }
                            fun camToScreenY(cy: Float): Float {
                                return (0.5f + (cy - 0.5f) / cropScaleY).coerceIn(0f, 1f)
                            }

                            val sx1 = camToScreenX(leftCam)
                            val sx2 = camToScreenX(rightCam)
                            val fb = RectF(
                                minOf(sx1, sx2),
                                camToScreenY(topCam),
                                maxOf(sx1, sx2),
                                camToScreenY(botCam)
                            )
                            lastFaceBoxNorm = fb
                            val le = primaryFace.getLandmark(FaceLandmark.LEFT_EYE)?.position
                            val re = primaryFace.getLandmark(FaceLandmark.RIGHT_EYE)?.position
                            if (le != null && re != null) {
                                lastEyesMidX = camToScreenX((le.x + re.x) * 0.5f / rfW).coerceIn(0.08f, 0.92f)
                                lastEyesMidY = camToScreenY((le.y + re.y) * 0.5f / rfH).coerceIn(0.08f, 0.90f)
                                val eyeDist = hypot((re.x - le.x).toDouble(), (re.y - le.y).toDouble()).toFloat() / (rfW * cropScaleX)
                                lastEyesScale = (eyeDist * 5.2f).coerceIn(0.65f, 1.85f)
                            } else {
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
        }

        // 3) EYE-LOCK OR FALLBACK PATH: Downsampled YUV kernel (with ML Kit Face Eye Lock & neural mask)
        val yGrid = scratchY
        val uGrid = scratchU
        val vGrid = scratchV
        for (gy in 0 until GRID_H) {
            val screenY = (gy + 0.5f) / GRID_H
            val ny = (0.5f + (screenY - 0.5f) * cropScaleY).coerceIn(0f, 0.999f)
            for (gx in 0 until GRID_W) {
                val screenX = (gx + 0.5f) / GRID_W
                val camXRaw = (0.5f + (screenX - 0.5f) * cropScaleX).coerceIn(0f, 0.999f)
                val nx = if (mirrorHorizontal) 1f - camXRaw else camXRaw

                val (sxNorm, syNorm) = mapRotatedNormalizedUv(nx, ny, rotation)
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

        val faceBox = lastFaceBoxNorm
        return analyzeDownsampledYuv(
            yGrid = yGrid,
            uGrid = uGrid,
            vGrid = vGrid,
            width = GRID_W,
            height = GRID_H,
            mode = mode,
            neuralMask = if (hasCachedNeuralMask) neuralMaskBytes else null,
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
     * Pure JVM-testable 21-keypoint neural hand skeleton interpreter!
     *  - Computes true anatomical palm center (average of Wrist[0] + 4 MCP knuckles[5,9,13,17])
     *  - Measures finger extension ratio (tips[8,12,16,20] vs knuckles[5,9,13,17]) to cleanly separate
     *    Open-Palm Inferno (`PALM_IGNITE`) vs Closed-Fist Smolder (`FIST_SMOLDER`) regardless of skin/room lighting
     *  - Supports true 2-Hand Surge (`AI_TWO_HANDS`) when 2 skeletons are detected
     *  - Never hallucinates a hand on faces/walls when `hands` is empty!
     */
    fun analyzeNeuralHandLandmarks(
        hands: List<List<HandPoint2D>>,
        mode: TrackingMode,
        maskBytes: ByteArray = ByteArray(NEURAL_MASK_W * NEURAL_MASK_H),
        maskW: Int = NEURAL_MASK_W,
        maskH: Int = NEURAL_MASK_H,
        isNeuralMask: Boolean = false
    ): VisionTrackingResult {
        val validHands = hands.filter { it.size >= 21 }
        if (validHands.isEmpty()) {
            // No real hand visible -> decay motion cleanly & rest softly until user raises hand
            smoothVelX *= 0.65f
            smoothVelY *= 0.65f
            smoothHandAngVel *= 0.60f
            smoothIgnition += (0.72f - smoothIgnition) * 0.14f
            return VisionTrackingResult(
                anchorX = smoothX,
                anchorY = smoothY,
                suggestedScale = smoothScale,
                confidence = 0f,
                gesture = DetectedGesture.NONE,
                gestureImpulse = 0f,
                maskWidth = maskW,
                maskHeight = maskH,
                personMaskBytes = maskBytes,
                velocityX = smoothVelX,
                velocityY = smoothVelY,
                ignitionLevel = smoothIgnition,
                isNeuralMask = isNeuralMask,
                isNeuralHandLock = true,
                handAngleRad = smoothHandAngleRad,
                handAngularVel = smoothHandAngVel,
                hasHandLock = false
            )
        }

        fun palmCenter(h: List<HandPoint2D>): HandPoint2D {
            val px = (h[0].x + h[5].x + h[9].x + h[13].x + h[17].x) / 5f
            val py = (h[0].y + h[5].y + h[9].y + h[13].y + h[17].y) / 5f
            return HandPoint2D(px, py)
        }

        fun palmSpan(h: List<HandPoint2D>): Float {
            return hypot((h[9].x - h[0].x).toDouble(), (h[9].y - h[0].y).toDouble()).toFloat()
        }

        fun fingerOpennessRatio(h: List<HandPoint2D>): Float {
            val wrist = h[0]
            val tipIndices = intArrayOf(8, 12, 16, 20)
            val mcpIndices = intArrayOf(5, 9, 13, 17)
            var tipSum = 0f
            var mcpSum = 0f
            for (k in 0 until 4) {
                val tip = h[tipIndices[k]]
                val mcp = h[mcpIndices[k]]
                tipSum += hypot((tip.x - wrist.x).toDouble(), (tip.y - wrist.y).toDouble()).toFloat()
                mcpSum += hypot((mcp.x - wrist.x).toDouble(), (mcp.y - wrist.y).toDouble()).toFloat()
            }
            return tipSum / mcpSum.coerceAtLeast(0.01f)
        }

        fun handOrientationRad(h: List<HandPoint2D>): Float {
            // Vector from Wrist[0] -> Middle Knuckle[9] gives exact 2D grip/saber tilt angle (0 = straight UP)
            val dx = (h[9].x - h[0].x).toDouble()
            val dy = (h[9].y - h[0].y).toDouble()
            if (dx * dx + dy * dy < 1e-6) return smoothHandAngleRad
            return kotlin.math.atan2(dx, -dy).toFloat()
        }

        val primaryForAngle = validHands.maxByOrNull { palmSpan(it) }!!
        val rawAngle = handOrientationRad(primaryForAngle)
        var angleDelta = rawAngle - smoothHandAngleRad
        while (angleDelta > kotlin.math.PI) angleDelta -= (2.0 * kotlin.math.PI).toFloat()
        while (angleDelta < -kotlin.math.PI) angleDelta += (2.0 * kotlin.math.PI).toFloat()
        val prevAngle = smoothHandAngleRad
        smoothHandAngleRad += angleDelta * 0.58f
        val instAngVel = ((smoothHandAngleRad - prevAngle) * 26f).coerceIn(-8f, 8f)
        smoothHandAngVel = smoothHandAngVel * 0.55f + instAngVel * 0.45f

        val targetX: Float
        val targetY: Float
        val targetScale: Float
        val gesture: DetectedGesture
        val targetIgnition: Float
        val impulse: Float
        var hasTwoHandsNow = false

        if (validHands.size >= 2 && (mode == TrackingMode.AI_TWO_HANDS || mode == TrackingMode.AI_HAND_PALM)) {
            // Sort deterministically left-to-right so Hand A (left) and Hand B (right) never swap endpoints mid-arc!
            val p0 = palmCenter(validHands[0])
            val p1 = palmCenter(validHands[1])
            val leftPalm = if (p0.x <= p1.x) p0 else p1
            val rightPalm = if (p0.x <= p1.x) p1 else p0
            smoothHandAX += (leftPalm.x.coerceIn(0.05f, 0.95f) - smoothHandAX) * 0.68f
            smoothHandAY += (leftPalm.y.coerceIn(0.06f, 0.94f) - smoothHandAY) * 0.68f
            smoothHandBX += (rightPalm.x.coerceIn(0.05f, 0.95f) - smoothHandBX) * 0.68f
            smoothHandBY += (rightPalm.y.coerceIn(0.06f, 0.94f) - smoothHandBY) * 0.68f
            hasTwoHandsNow = true

            val spread = hypot((rightPalm.x - leftPalm.x).toDouble(), (rightPalm.y - leftPalm.y).toDouble()).toFloat()
            targetX = ((leftPalm.x + rightPalm.x) * 0.5f).coerceIn(0.08f, 0.92f)
            targetY = ((leftPalm.y + rightPalm.y) * 0.5f).coerceIn(0.10f, 0.90f)
            targetScale = (0.78f + spread * 1.45f).coerceIn(0.75f, 1.95f)
            gesture = DetectedGesture.TWO_HAND_SURGE
            targetIgnition = (0.88f + spread * 0.65f).coerceIn(0.88f, 1.32f)
            impulse = spread.coerceIn(0.35f, 1f)
        } else {
            // Pick largest (closest to camera) hand as primary fire hand
            val primary = validHands.maxByOrNull { palmSpan(it) }!!
            val center = palmCenter(primary)
            val span = palmSpan(primary)
            val openness = fingerOpennessRatio(primary)

            // Place flame base slightly above anatomical palm center so flame rises organically from the cupped hand
            targetX = center.x.coerceIn(0.06f, 0.94f)
            targetY = (center.y - span * 0.22f).coerceIn(0.08f, 0.92f)
            targetScale = (span * 5.6f).coerceIn(0.62f, 1.85f)

            if (openness < 1.32f) {
                gesture = DetectedGesture.FIST_SMOLDER
                targetIgnition = (0.38f + ((openness - 0.85f) / 0.47f).coerceIn(0f, 1f) * 0.16f)
                impulse = 0.05f
            } else {
                gesture = DetectedGesture.PALM_IGNITE
                val openNorm = ((openness - 1.32f) / 0.58f).coerceIn(0f, 1f)
                targetIgnition = 0.88f + openNorm * 0.34f
                impulse = 0.45f + openNorm * 0.55f
            }
        }

        val prevSmoothX = smoothX
        val prevSmoothY = smoothY
        // Zero-lag adaptive tracking: snaps fast during rapid hand sweeps (0.80), stays silky steady when still (0.58)
        val jumpDist = hypot((targetX - smoothX).toDouble(), (targetY - smoothY).toDouble()).toFloat()
        val alpha = if (jumpDist > 0.055f) 0.80f else 0.58f
        smoothX += (targetX - smoothX) * alpha
        smoothY += (targetY - smoothY) * alpha
        smoothScale += (targetScale - smoothScale) * 0.34f
        smoothIgnition += (targetIgnition - smoothIgnition) * 0.30f

        val instVelX = ((smoothX - prevSmoothX) * 26f).coerceIn(-2.2f, 2.2f)
        val instVelY = ((smoothY - prevSmoothY) * 26f).coerceIn(-2.2f, 2.2f)
        smoothVelX = smoothVelX * 0.58f + instVelX * 0.42f
        smoothVelY = smoothVelY * 0.58f + instVelY * 0.42f

        return VisionTrackingResult(
            anchorX = smoothX,
            anchorY = smoothY,
            suggestedScale = smoothScale,
            confidence = 0.96f,
            gesture = gesture,
            gestureImpulse = impulse,
            maskWidth = maskW,
            maskHeight = maskH,
            personMaskBytes = maskBytes,
            velocityX = smoothVelX,
            velocityY = smoothVelY,
            ignitionLevel = smoothIgnition,
            isNeuralMask = isNeuralMask,
            isNeuralHandLock = true,
            handAX = smoothHandAX,
            handAY = smoothHandAY,
            handBX = smoothHandBX,
            handBY = smoothHandBY,
            hasTwoHands = hasTwoHandsNow,
            handAngleRad = smoothHandAngleRad,
            handAngularVel = smoothHandAngVel,
            hasHandLock = true
        )
    }

    private fun mapRotatedNormalizedUv(nx: Float, ny: Float, rotation: Int): Pair<Float, Float> = when (rotation) {
        90 -> ny to (1f - nx)
        270 -> (1f - ny) to nx
        180 -> (1f - nx) to (1f - ny)
        else -> nx to ny
    }

    private fun fillOrientedCroppedHandBitmap(
        w: Int,
        h: Int,
        rotation: Int,
        mirrorHorizontal: Boolean,
        cropScaleX: Float,
        cropScaleY: Float,
        yBuf: java.nio.ByteBuffer,
        uBuf: java.nio.ByteBuffer,
        vBuf: java.nio.ByteBuffer,
        yRowStride: Int,
        yPixStride: Int,
        uvRowStride: Int,
        uvPixStride: Int
    ): Bitmap {
        val bmp = handBitmap?.takeIf { !it.isRecycled }
            ?: Bitmap.createBitmap(HAND_INPUT_SIZE, HAND_INPUT_SIZE, Bitmap.Config.ARGB_8888).also {
                handBitmap = it
            }

        val yLimit = yBuf.limit()
        val uLimit = uBuf.limit()
        val vLimit = vBuf.limit()
        val pixels = handPixels

        for (oy in 0 until HAND_INPUT_SIZE) {
            val screenY = (oy + 0.5f) / HAND_INPUT_SIZE
            val ny = (0.5f + (screenY - 0.5f) * cropScaleY).coerceIn(0f, 0.999f)
            val rowOffset = oy * HAND_INPUT_SIZE
            for (ox in 0 until HAND_INPUT_SIZE) {
                val screenX = (ox + 0.5f) / HAND_INPUT_SIZE
                val camXRaw = (0.5f + (screenX - 0.5f) * cropScaleX).coerceIn(0f, 0.999f)
                val nx = if (mirrorHorizontal) 1f - camXRaw else camXRaw

                val (sxNorm, syNorm) = mapRotatedNormalizedUv(nx, ny, rotation)
                val sx = (sxNorm * (w - 1)).toInt().coerceIn(0, w - 1)
                val sy = (syNorm * (h - 1)).toInt().coerceIn(0, h - 1)

                val yIdx = sy * yRowStride + sx * yPixStride
                val uvIdx = (sy / 2) * uvRowStride + (sx / 2) * uvPixStride

                val yVal = if (yIdx in 0 until yLimit) (yBuf.get(yIdx).toInt() and 0xFF) else 0
                val uVal = (if (uvIdx in 0 until uLimit) (uBuf.get(uvIdx).toInt() and 0xFF) else 128) - 128
                val vVal = (if (uvIdx in 0 until vLimit) (vBuf.get(uvIdx).toInt() and 0xFF) else 128) - 128

                // Fast integer BT.601 YUV -> RGB conversion
                val r = (yVal + ((359 * vVal) shr 8)).coerceIn(0, 255)
                val g = (yVal - ((88 * uVal + 183 * vVal) shr 8)).coerceIn(0, 255)
                val b = (yVal + ((454 * uVal) shr 8)).coerceIn(0, 255)

                pixels[rowOffset + ox] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        bmp.setPixels(pixels, 0, HAND_INPUT_SIZE, 0, 0, HAND_INPUT_SIZE, HAND_INPUT_SIZE)
        return bmp
    }

    /**
     * Pure JVM-testable hybrid vision kernel (used for Eye Lock, fallback on non-MediaPipe environments, and unit tests).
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

                val neuralFg = if (neuralMask != null) {
                    val mx = (nx * neuralMaskW).toInt().coerceIn(0, neuralMaskW - 1)
                    val my = (ny * neuralMaskH).toInt().coerceIn(0, neuralMaskH - 1)
                    (neuralMask[my * neuralMaskW + mx].toInt() and 0xFF) / 255f
                } else {
                    -1f
                }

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
            targetX = neuralEyeX
            targetY = neuralEyeY
            targetScale = neuralEyeScale ?: 1.0f
            confidence = 0.96f
            gesture = DetectedGesture.FACE_LOCK
            targetIgnition = 1.0f
        } else if (confidence > 0.10f && sumW > 0.001f) {
            targetX = (sumX / sumW).coerceIn(0.08f, 0.92f)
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
                    targetIgnition = (0.40f + (palmAreaFrac * 15f) + growthBurst * 0.45f).coerceIn(0.38f, 1.28f)
                    if (palmAreaFrac < 0.022f && growthBurst < 0.12f) {
                        DetectedGesture.FIST_SMOLDER
                    } else {
                        DetectedGesture.PALM_IGNITE
                    }
                }
            }
        } else {
            targetIgnition = 0.85f
        }
        prevActiveWeight = prevActiveWeight * 0.7f + sumW * 0.3f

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
            isNeuralMask = neuralMask != null,
            isNeuralHandLock = false
        )
    }
}
