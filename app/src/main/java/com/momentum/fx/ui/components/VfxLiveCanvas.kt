package com.momentum.fx.ui.components

import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.net.Uri
import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import android.view.Surface
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.momentum.fx.domain.CameraHudMode
import com.momentum.fx.domain.GuideShape
import com.momentum.fx.domain.TrackingMode
import com.momentum.fx.engine.ai.GyroWorldTracker
import com.momentum.fx.engine.ai.SmartVisionTracker
import com.momentum.fx.engine.ai.VisionTrackingResult
import com.momentum.fx.engine.gl.LiveVfxRenderer
import com.momentum.fx.engine.gl.VfxRenderParams
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Controller exposed to QuickMagicScreen so the Record button can start/stop CameraX VideoCapture.
 */
class CameraCaptureHandle {
    internal var videoCapture: VideoCapture<Recorder>? = null
    internal var activeRecording: Recording? = null
    internal var unavailableReason: String? = null
    private var contextRef: android.content.Context? = null

    internal fun attach(context: android.content.Context, capture: VideoCapture<Recorder>) {
        contextRef = context.applicationContext
        videoCapture = capture
        unavailableReason = null
    }

    internal fun markUnavailable(reason: String) {
        videoCapture = null
        unavailableReason = reason
    }

    fun startRecording(
        withAudio: Boolean,
        onStarted: () -> Unit,
        onFinished: (Uri) -> Unit,
        onError: (String) -> Unit
    ) {
        val ctx = contextRef
        val vc = videoCapture
        if (ctx == null || vc == null) {
            onError(unavailableReason ?: "Camera still initializing — wait 1 second or tap Retry Camera")
            return
        }
        val outDir = File(ctx.filesDir, "recordings").apply { mkdirs() }
        val file = File(outDir, "capture_${System.currentTimeMillis()}.mp4")
        val outputOptions = FileOutputOptions.Builder(file).build()
        val pending = vc.output.prepareRecording(ctx, outputOptions).apply {
            if (withAudio) {
                runCatching { withAudioEnabled() }
            }
        }
        activeRecording = pending.start(ContextCompat.getMainExecutor(ctx)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> onStarted()
                is VideoRecordEvent.Finalize -> {
                    activeRecording = null
                    if (event.hasError()) {
                        onError("Recording error (${event.error})")
                    } else {
                        onFinished(Uri.fromFile(file))
                    }
                }
            }
        }
    }

    fun stopRecording() {
        activeRecording?.stop()
        activeRecording = null
    }
}

/**
 * Real-time OpenGL ES 3.0 superpower canvas supporting:
 * 1) Live CameraX feed + VideoCapture recording (Quick Magic mode)
 * 2) Live ExoPlayer video playback piped through the GPU shader (Director Studio mode)
 * 3) Interactive Dark-Cinema Studio simulation when no camera/video is active
 * 4) Direct pinch-to-scale, drag-to-move, twist-to-rotate touch gestures
 */
@Composable
fun LiveVfxViewport(
    renderParams: VfxRenderParams,
    modifier: Modifier = Modifier,
    enableCamera: Boolean = false,
    useFrontCamera: Boolean = true,
    aiTrackingEnabled: Boolean = false,
    trackingMode: TrackingMode = TrackingMode.AI_HAND_PALM,
    needPersonMask: Boolean = false,
    cameraRetryToken: Int = 0,
    cameraCaptureHandle: CameraCaptureHandle? = null,
    playbackVideoUri: String? = null,
    clipTrimStartMs: Long = 0L,
    clipTrimEndMs: Long = 0L,
    playbackSpeed: Float = 1.0f,
    playbackVolume: Float = 0.85f,
    manualSeekTargetMs: Long = -1L,
    manualSeekToken: Int = 0,
    isPlaying: Boolean = true,
    onCameraStatusMessage: (String?) -> Unit = {},
    onVisionTracked: (VisionTrackingResult) -> Unit = {},
    onDragAnchor: (Float, Float) -> Unit = { _, _ -> },
    onScaleRotate: (Float, Float) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var surfaceTexture by remember { mutableStateOf<SurfaceTexture?>(null) }
    var hasActiveVideoFrame by remember { mutableStateOf(false) }
    var isLifecycleActive by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    var viewportSize by remember { mutableStateOf(IntSize(1080, 1920)) }
    var exoPlayerRef by remember { mutableStateOf<ExoPlayer?>(null) }
    var glSurfaceViewRef by remember { mutableStateOf<GLSurfaceView?>(null) }
    var boundCameraRef by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }
    val visionExecutor = remember { Executors.newSingleThreadExecutor() }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val visionTracker = remember(context) { SmartVisionTracker(context.applicationContext) }

    val enableCameraState = androidx.compose.runtime.rememberUpdatedState(enableCamera)
    val aiEnabledState = androidx.compose.runtime.rememberUpdatedState(aiTrackingEnabled)
    val trackingModeState = androidx.compose.runtime.rememberUpdatedState(trackingMode)
    val needPersonMaskState = androidx.compose.runtime.rememberUpdatedState(needPersonMask)
    val onVisionTrackedState = androidx.compose.runtime.rememberUpdatedState(onVisionTracked)
    val onCameraStatusState = androidx.compose.runtime.rememberUpdatedState(onCameraStatusMessage)
    val viewportSizeState = androidx.compose.runtime.rememberUpdatedState(viewportSize)
    val playbackMaskBusy = remember { java.util.concurrent.atomic.AtomicBoolean(false) }

    val renderer = remember {
        var selfRef: LiveVfxRenderer? = null
        LiveVfxRenderer(
            onSurfaceTextureReady = { st ->
                mainHandler.post { surfaceTexture = st }
            },
            onGlDiagnostic = { diag ->
                mainHandler.post { onCameraStatusState.value(diag) }
            },
            onRequestPlaybackMaskFrame = { bmp ->
                if (!enableCameraState.value && needPersonMaskState.value && playbackMaskBusy.compareAndSet(false, true)) {
                    runCatching {
                        visionExecutor.execute {
                            try {
                                val maskBytes = visionTracker.segmentBitmapForMask(bmp)
                                if (maskBytes != null) {
                                    selfRef?.updatePersonMask(
                                        width = SmartVisionTracker.NEURAL_MASK_W,
                                        height = SmartVisionTracker.NEURAL_MASK_H,
                                        bytes = maskBytes
                                    )
                                }
                            } catch (_: Throwable) {
                                // Keep Studio playback silky smooth on unsupported chipsets
                            } finally {
                                runCatching { bmp.recycle() }
                                playbackMaskBusy.set(false)
                            }
                        }
                    }.onFailure {
                        runCatching { bmp.recycle() }
                        playbackMaskBusy.set(false)
                    }
                } else {
                    runCatching { bmp.recycle() }
                }
            }
        ).also { selfRef = it }
    }

    LaunchedEffect(aiTrackingEnabled, needPersonMask) {
        if (!aiTrackingEnabled && !needPersonMask) {
            renderer.clearPersonMask()
            renderer.updateHandPhysics(velocityX = 0f, velocityY = 0f, ignitionLevel = 1f)
        } else if (!needPersonMask) {
            renderer.clearPersonMask()
        }
    }

    // Hardware 3D Gyroscope + Earth Gravity IMU tracker (lock-free 100Hz pipe straight to GL thread)
    DisposableEffect(enableCamera) {
        val gyroTracker = if (enableCamera) {
            GyroWorldTracker(context) { gyroState ->
                renderer.updateGyroPhysics(gyroState)
            }.also { it.start() }
        } else {
            renderer.resetPhysicsState()
            null
        }
        onDispose {
            gyroTracker?.stop()
        }
    }

    // Smooth bidirectional CameraX Auto-Exposure control: 0.0 (-1.0 EV) -> 0.35 (0 EV) -> 0.50 (+0.45 EV) -> 1.0 (+1.8 EV)
    LaunchedEffect(boundCameraRef, renderParams.cameraBrightness) {
        val cam = boundCameraRef ?: return@LaunchedEffect
        runCatching {
            val expState = cam.cameraInfo.exposureState
            if (expState.isExposureCompensationSupported) {
                val b = renderParams.cameraBrightness.coerceIn(0f, 1f)
                val targetEv = if (b < 0.35f) {
                    -((0.35f - b) / 0.35f) * 1.0f
                } else {
                    ((b - 0.35f) / 0.65f) * 1.8f
                }
                val step = expState.exposureCompensationStep.toFloat().coerceAtLeast(0.1f)
                val range = expState.exposureCompensationRange
                val idx = kotlin.math.round(targetEv / step).toInt().coerceIn(range.lower, range.upper)
                cam.cameraControl.setExposureCompensationIndex(idx)
            }
        }
    }

    // Push updated render params lock-free to the OpenGL thread
    LaunchedEffect(renderParams, hasActiveVideoFrame, enableCamera, useFrontCamera) {
        renderer.updateParams(
            renderParams.copy(
                hasExternalVideo = hasActiveVideoFrame,
                mirrorHorizontal = enableCamera && useFrontCamera
            )
        )
    }

    // Bind CameraX ONLY when permission granted, SurfaceTexture ready, AND Activity lifecycle is active (fixes permission-dialog race!)
    DisposableEffect(enableCamera, useFrontCamera, surfaceTexture, isLifecycleActive, cameraRetryToken) {
        var providerRef: ProcessCameraProvider? = null
        var cancelled = false

        if (enableCamera && surfaceTexture != null && isLifecycleActive) {
            visionTracker.reset()
            renderer.clearTrails()
            renderer.clearPersonMask()
            onCameraStatusState.value(null)
            val st = surfaceTexture!!
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener({
                if (cancelled) return@addListener
                runCatching {
                    val provider = future.get()
                    if (cancelled) return@runCatching
                    providerRef = provider
                    provider.unbindAll()

                    // 100% universally supported Preview + ImageAnalysis builders (zero Camera2Interop/ResolutionSelector HAL rejections!)
                    val preview = Preview.Builder().build()
                    preview.setSurfaceProvider(mainExecutor) { request ->
                        if (cancelled) {
                            request.willNotProvideSurface()
                            return@setSurfaceProvider
                        }
                        val res = request.resolution
                        runCatching {
                            st.setDefaultBufferSize(res.width, res.height)
                            val isPortraitView = viewportSizeState.value.height >= viewportSizeState.value.width
                            val camRotW = if (isPortraitView) minOf(res.width, res.height) else maxOf(res.width, res.height)
                            val camRotH = if (isPortraitView) maxOf(res.width, res.height) else minOf(res.width, res.height)
                            renderer.updateCameraBufferSize(camRotW, camRotH)

                            val s = Surface(st)
                            request.provideSurface(s, mainExecutor) {
                                runCatching { s.release() }
                            }
                            if (!cancelled) {
                                hasActiveVideoFrame = true
                                onCameraStatusState.value(null)
                            }
                        }.onFailure {
                            request.willNotProvideSurface()
                        }
                    }

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    imageAnalysis.setAnalyzer(visionExecutor) { imageProxy ->
                        try {
                            val wantMask = needPersonMaskState.value
                            if (!cancelled && (aiEnabledState.value || wantMask)) {
                                val vp = viewportSizeState.value
                                val activeMode = if (aiEnabledState.value) trackingModeState.value else TrackingMode.MANUAL_PIN
                                val result = visionTracker.analyzeImageProxy(
                                    image = imageProxy,
                                    mode = activeMode,
                                    mirrorHorizontal = useFrontCamera,
                                    viewportWidth = vp.width,
                                    viewportHeight = vp.height,
                                    needPersonMask = wantMask
                                )
                                if (wantMask && result.isNeuralMask) {
                                    renderer.updatePersonMask(
                                        width = result.maskWidth,
                                        height = result.maskHeight,
                                        bytes = result.personMaskBytes
                                    )
                                }
                                if (aiEnabledState.value) {
                                    renderer.updateHandPhysics(
                                        velocityX = result.velocityX,
                                        velocityY = result.velocityY,
                                        ignitionLevel = result.ignitionLevel,
                                        handAX = result.handAX,
                                        handAY = result.handAY,
                                        handBX = result.handBX,
                                        handBY = result.handBY,
                                        hasTwoHands = result.hasTwoHands,
                                        handAngleRad = result.handAngleRad,
                                        handAngularVel = result.handAngularVel,
                                        hasHandLock = result.hasHandLock
                                    )
                                    onVisionTrackedState.value(result)
                                }
                            }
                        } catch (_: Throwable) {
                            // Keep camera stream silky smooth even on unusual device formats
                        } finally {
                            imageProxy.close()
                        }
                    }

                    val recorder = Recorder.Builder()
                        .setQualitySelector(
                            QualitySelector.from(
                                Quality.HD,
                                FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                            )
                        )
                        .build()
                    val videoCapture = VideoCapture.withOutput(recorder)

                    val preferredSelector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    val selector = when {
                        provider.hasCamera(preferredSelector) -> preferredSelector
                        provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                        else -> CameraSelector.DEFAULT_FRONT_CAMERA
                    }

                    // 3-tier guaranteed binding cascade across all Camera2 hardware levels (FULL / LIMITED / LEGACY)
                    val tier1 = runCatching {
                        provider.bindToLifecycle(lifecycleOwner, selector, preview, imageAnalysis, videoCapture)
                    }
                    val boundCam = if (tier1.isSuccess) {
                        cameraCaptureHandle?.attach(context, videoCapture)
                        tier1.getOrNull()
                    } else {
                        provider.unbindAll()
                        val tier2 = runCatching {
                            provider.bindToLifecycle(lifecycleOwner, selector, preview, videoCapture)
                        }
                        if (tier2.isSuccess) {
                            cameraCaptureHandle?.attach(context, videoCapture)
                            tier2.getOrNull()
                        } else {
                            provider.unbindAll()
                            val cam3 = provider.bindToLifecycle(lifecycleOwner, selector, preview)
                            val why = tier2.exceptionOrNull()?.localizedMessage?.take(70) ?: "stream limit"
                            cameraCaptureHandle?.markUnavailable("Video recorder busy on this lens ($why) — try Flip Camera")
                            cam3
                        }
                    }
                    mainHandler.post {
                        if (!cancelled) {
                            boundCameraRef = boundCam
                        }
                    }
                }.onFailure { err ->
                    mainHandler.post {
                        if (!cancelled) {
                            hasActiveVideoFrame = false
                            val detail = err.localizedMessage?.take(90) ?: err.javaClass.simpleName
                            onCameraStatusState.value("Camera init error: $detail")
                        }
                    }
                }
            }, ContextCompat.getMainExecutor(context))
        }

        onDispose {
            cancelled = true
            boundCameraRef = null
            runCatching { providerRef?.unbindAll() }
        }
    }

    // Bind ExoPlayer in Director Studio when user imported/recorded a video clip
    DisposableEffect(playbackVideoUri, clipTrimStartMs, clipTrimEndMs, surfaceTexture, enableCamera) {
        var player: ExoPlayer? = null
        var videoSurface: Surface? = null

        if (!enableCamera && !playbackVideoUri.isNullOrBlank() && surfaceTexture != null) {
            runCatching {
                val st = surfaceTexture!!
                val mediaBuilder = MediaItem.Builder().setUri(Uri.parse(playbackVideoUri))
                if (clipTrimEndMs > clipTrimStartMs + 200L) {
                    mediaBuilder.setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(clipTrimStartMs.coerceAtLeast(0L))
                            .setEndPositionMs(clipTrimEndMs)
                            .build()
                    )
                }
                val exo = ExoPlayer.Builder(context).build().apply {
                    setMediaItem(mediaBuilder.build())
                    repeatMode = Player.REPEAT_MODE_ALL
                    val s = Surface(st)
                    videoSurface = s
                    setVideoSurface(s)
                    volume = playbackVolume.coerceIn(0f, 1f)
                    setPlaybackSpeed(playbackSpeed.coerceIn(0.35f, 2.0f))
                    prepare()
                    playWhenReady = isPlaying
                }
                player = exo
                exoPlayerRef = exo
                hasActiveVideoFrame = true
            }.onFailure {
                exoPlayerRef = null
                hasActiveVideoFrame = false
            }
        } else if (!enableCamera && playbackVideoUri.isNullOrBlank()) {
            exoPlayerRef = null
            hasActiveVideoFrame = false
            renderer.updateCameraBufferSize(0, 0)
        }

        onDispose {
            exoPlayerRef = null
            runCatching {
                player?.clearVideoSurface()
                player?.release()
                videoSurface?.release()
            }
        }
    }

    // Keep ExoPlayer live-synced with Director Studio transport controls (Play/Pause, Speed, Audio, Scrub)
    LaunchedEffect(exoPlayerRef, isPlaying) {
        exoPlayerRef?.playWhenReady = isPlaying
    }

    LaunchedEffect(exoPlayerRef, playbackSpeed) {
        runCatching { exoPlayerRef?.setPlaybackSpeed(playbackSpeed.coerceIn(0.35f, 2.0f)) }
    }

    LaunchedEffect(exoPlayerRef, playbackVolume) {
        exoPlayerRef?.volume = playbackVolume.coerceIn(0f, 1f)
    }

    LaunchedEffect(exoPlayerRef, manualSeekToken) {
        if (manualSeekToken > 0 && manualSeekTargetMs >= 0L) {
            val localSeek = (manualSeekTargetMs - clipTrimStartMs).coerceAtLeast(0L)
            runCatching { exoPlayerRef?.seekTo(localSeek) }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            // Release GL handles & SurfaceTexture strictly on the GL thread (prevents concurrent SIGSEGV!)
            val glView = glSurfaceViewRef
            if (glView != null) {
                runCatching { glView.queueEvent { renderer.releaseGlResources() } }
            } else {
                renderer.releaseSurfaceTexture()
            }
            // Close MediaPipe/ML Kit native pointers strictly ON visionExecutor before shutdown (prevents JNI Use-After-Free SIGSEGV!)
            runCatching { visionExecutor.execute { visionTracker.close() } }
            runCatching { visionExecutor.shutdown() }
        }
    }

    // Play Memory & Thermal Compliance: pause GL render thread cleanly AND track resumed state for CameraX
    DisposableEffect(lifecycleOwner, glSurfaceViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    exoPlayerRef?.playWhenReady = false
                    glSurfaceViewRef?.onPause()
                }
                Lifecycle.Event.ON_STOP -> {
                    isLifecycleActive = false
                }
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> {
                    glSurfaceViewRef?.onResume()
                    isLifecycleActive = true
                    exoPlayerRef?.playWhenReady = isPlaying
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { viewportSize = it }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, rotation ->
                    val w = viewportSize.width.coerceAtLeast(1).toFloat()
                    val h = viewportSize.height.coerceAtLeast(1).toFloat()
                    if (pan != Offset.Zero) {
                        onDragAnchor(pan.x / w, pan.y / h)
                    }
                    if (zoom != 1f || rotation != 0f) {
                        onScaleRotate(zoom, rotation)
                    }
                }
            }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(3)
                    preserveEGLContextOnPause = true
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glSurfaceViewRef = this
                }
            }
        )
    }
}

/**
 * Animated beginner-friendly on-screen posture/motion shooting guide (parity with competitor + upgraded visuals).
 */
@Composable
fun ShootingGuideOverlay(
    guideShape: GuideShape,
    instruction: String,
    accentColor: Color,
    anchorX: Float,
    anchorY: Float,
    showTargetRing: Boolean = true,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "guide")
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (showTargetRing) {
            Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * anchorX
            val cy = size.height * anchorY
            val dash = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
            val stroke = Stroke(width = 3.5f, pathEffect = dash, cap = StrokeCap.Round)
            val guideCol = accentColor.copy(alpha = 0.72f)

            when (guideShape) {
                GuideShape.PALM_RING -> {
                    val r = size.minDimension * 0.16f * pulse
                    drawCircle(guideCol, radius = r, center = Offset(cx, cy), style = stroke)
                    drawCircle(Color.White.copy(alpha = 0.5f), radius = 6f, center = Offset(cx, cy))
                }
                GuideShape.TWO_HAND_ARC -> {
                    val offset = size.minDimension * 0.18f * pulse
                    val r = size.minDimension * 0.09f
                    drawCircle(guideCol, radius = r, center = Offset(cx - offset, cy), style = stroke)
                    drawCircle(guideCol, radius = r, center = Offset(cx + offset, cy), style = stroke)
                    drawLine(
                        color = accentColor.copy(alpha = 0.5f),
                        start = Offset(cx - offset + r, cy),
                        end = Offset(cx + offset - r, cy),
                        strokeWidth = 3f,
                        pathEffect = dash
                    )
                }
                GuideShape.SABER_SWING -> {
                    val hilt = Offset(cx, cy + size.minDimension * 0.08f)
                    val tip = Offset(cx - size.minDimension * 0.16f, cy - size.minDimension * 0.34f)
                    drawLine(guideCol, hilt, tip, strokeWidth = 4f, pathEffect = dash)
                    drawCircle(guideCol, radius = 26f * pulse, center = hilt, style = stroke)
                }
                GuideShape.EYE_RETICLE -> {
                    val sep = size.minDimension * 0.09f
                    drawCircle(guideCol, radius = 24f * pulse, center = Offset(cx - sep, cy), style = stroke)
                    drawCircle(guideCol, radius = 24f * pulse, center = Offset(cx + sep, cy), style = stroke)
                }
                GuideShape.FULL_BODY_PORTAL -> {
                    val w = size.minDimension * 0.56f * pulse
                    val h = size.minDimension * 0.76f * pulse
                    drawOval(
                        color = guideCol,
                        topLeft = Offset(cx - w / 2f, cy - h / 2f),
                        size = androidx.compose.ui.geometry.Size(w, h),
                        style = stroke
                    )
                }
                GuideShape.GROUND_DECAL -> {
                    // Perspective ground target decal (FxGuru-style virtual ground marker!)
                    val rw = size.minDimension * 0.42f * pulse
                    val rh = size.minDimension * 0.16f * pulse
                    drawOval(
                        color = guideCol,
                        topLeft = Offset(cx - rw / 2f, cy - rh / 2f),
                        size = androidx.compose.ui.geometry.Size(rw, rh),
                        style = stroke
                    )
                    drawLine(guideCol, Offset(cx - rw * 0.35f, cy), Offset(cx + rw * 0.35f, cy), strokeWidth = 3f)
                    drawLine(guideCol, Offset(cx, cy - rh * 0.45f), Offset(cx, cy + rh * 0.45f), strokeWidth = 3f)
                }
                GuideShape.SKY_IMPACT -> {
                    // Diagonal incoming trajectory arrow + ground impact target
                    val startSky = Offset(cx - size.minDimension * 0.32f, cy - size.minDimension * 0.42f)
                    val target = Offset(cx, cy)
                    drawLine(guideCol, startSky, target, strokeWidth = 4f, pathEffect = dash)
                    drawCircle(guideCol, radius = size.minDimension * 0.14f * pulse, center = target, style = stroke)
                    drawCircle(Color.White.copy(alpha = 0.7f), radius = 6f, center = target)
                }
                GuideShape.HORROR_CORRIDOR -> {
                    // Spooky doorway / corridor framing brackets
                    val wBox = size.minDimension * 0.50f
                    val hBox = size.minDimension * 0.72f
                    drawRoundRect(
                        color = guideCol.copy(alpha = 0.65f),
                        topLeft = Offset(cx - wBox / 2f, cy - hBox / 2f),
                        size = androidx.compose.ui.geometry.Size(wBox, hBox),
                        style = stroke
                    )
                }
                GuideShape.OPEN_FRAME -> {
                    val pad = 36f
                    drawRoundRect(
                        color = guideCol.copy(alpha = 0.45f),
                        topLeft = Offset(pad, pad * 2.2f),
                        size = androidx.compose.ui.geometry.Size(size.width - pad * 2, size.height - pad * 5.2f),
                        style = stroke
                    )
                }
            }
        }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp, start = 20.dp, end = 20.dp)
                .background(Color(0xAA0B101D), RoundedCornerShape(999.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = instruction,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Onion-Skin "Ghost Frame" Overlay for seamless Teleport / Vanish / Duel-Yourself Clone multi-take cuts!
 */
@Composable
fun GhostFrameOnionSkinOverlay(
    ghostBitmap: Bitmap?,
    cloneDuelSplit: Boolean,
    modifier: Modifier = Modifier
) {
    if (ghostBitmap == null || ghostBitmap.isRecycled) return
    val img = remember(ghostBitmap) { ghostBitmap.asImageBitmap() }

    Box(modifier = modifier.fillMaxSize()) {
        Image(
            bitmap = img,
            contentDescription = "Onion-Skin Ghost Reference Frame",
            contentScale = ContentScale.Crop,
            modifier = if (cloneDuelSplit) {
                Modifier
                    .fillMaxWidth(0.5f)
                    .fillMaxHeight()
                    .align(Alignment.CenterStart)
                    .clipToBounds()
                    .alpha(0.45f)
            } else {
                Modifier
                    .fillMaxSize()
                    .alpha(0.36f)
            }
        )
    }
}

/**
 * Live Broadcast / Prank HUD Overlay matching baked Media3 export overlays:
 *  - BREAKING_NEWS: Live TV bug + custom editable headline & location ticker
 *  - CCTV_SECURITY: Blinking REC + CAM-04 Night Vision timestamp & corner brackets
 *  - DRONE_THERMAL: FLIR military telemetry bar
 */
@Composable
fun CameraHudLiveOverlay(
    hudMode: CameraHudMode,
    headline: String,
    location: String,
    cloneDuelMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (hudMode == CameraHudMode.NONE && !cloneDuelMode) return
    val timestamp = remember { SimpleDateFormat("yyyy-MM-dd  HH:mm:ss", Locale.US).format(Date()) }

    Box(modifier = modifier.fillMaxSize()) {
        if (cloneDuelMode) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawLine(
                    color = Color(0xCC38E8FF),
                    start = Offset(size.width * 0.5f, 0f),
                    end = Offset(size.width * 0.5f, size.height),
                    strokeWidth = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xBB0A1428),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 48.dp)
            ) {
                Text(
                    text = "CLONE DUEL • Take 1 Left  |  Take 2 Right",
                    color = Color(0xFF38E8FF),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        when (hudMode) {
            CameraHudMode.BREAKING_NEWS -> {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 56.dp, start = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(color = Color(0xFFDC1824), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            "● FX LIVE",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Surface(color = Color(0xCC0A0E18), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            location.take(24),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                        .background(Color(0xDD0A0E18), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(color = Color(0xFFDC1824), shape = RoundedCornerShape(4.dp)) {
                        Text(
                            "FX NEWS • MOVIE PROP",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = headline,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2
                    )
                }
            }

            CameraHudMode.CCTV_SECURITY -> {
                Text(
                    text = "● REC  CAM-04  NIGHT VISION",
                    color = Color(0xFF78FFA8),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 56.dp, start = 14.dp)
                )
                Text(
                    text = timestamp,
                    color = Color(0xFF78FFA8),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 14.dp, start = 14.dp)
                )
            }

            CameraHudMode.DRONE_THERMAL -> {
                Text(
                    text = "FLIR-FX  •  SCI-FI SCANNER  •  THERMAL",
                    color = Color(0xFFFFF0B4),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 56.dp, start = 14.dp)
                )
                Text(
                    text = "ALT 420M   HDG 214°   FX PROP MODE",
                    color = Color(0xFFFFF0B4),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 14.dp, start = 14.dp)
                )
            }

            CameraHudMode.ANIME_IMPACT -> {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xAA000000),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 56.dp, end = 12.dp)
                ) {
                    Text(
                        text = "⚡ IMPACT FRAME",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            CameraHudMode.NONE -> Unit
        }
    }
}
