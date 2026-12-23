package com.momentum.fx.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.momentum.fx.domain.CameraHudMode
import com.momentum.fx.domain.ColorLutPreset
import com.momentum.fx.domain.DepthLayerMode
import com.momentum.fx.domain.TrackingMode
import com.momentum.fx.domain.VfxCatalog
import com.momentum.fx.domain.VfxLayer
import com.momentum.fx.domain.VfxPlacementScope
import com.momentum.fx.domain.VfxTemplate
import com.momentum.fx.engine.ai.DetectedGesture
import com.momentum.fx.engine.ai.VisionTrackingResult
import com.momentum.fx.engine.gl.VfxRenderParams
import com.momentum.fx.ui.MomentumUiState
import com.momentum.fx.ui.components.CameraCaptureHandle
import com.momentum.fx.ui.components.CameraHudLiveOverlay
import com.momentum.fx.ui.components.GhostFrameOnionSkinOverlay
import com.momentum.fx.ui.components.LiveVfxViewport
import com.momentum.fx.ui.components.ShootingGuideOverlay
import com.momentum.fx.ui.theme.MomentumColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full-Screen Immersive Pro Magic Cam (TikTok / Instagram Reels inspired):
 *  - Edge-to-edge 60fps OpenGL live camera + 21-keypoint MediaPipe hand tracking (no bottom nav clutter!)
 *  - Clean single top bar (Close | Active Effect + AI Hand Status | Studio)
 *  - Clearly labeled right-side vertical pro camera rail (Flip, AI, Timer, FX)
 *  - Spacious unclipped bottom shutter dock (Gallery | Record | Flip Camera)
 */
@Composable
fun QuickMagicScreen(
    uiState: MomentumUiState,
    onSelectTemplate: (VfxTemplate) -> Unit,
    onDragAnchor: (Float, Float) -> Unit,
    onScaleRotate: (Float, Float) -> Unit,
    onUpdateLayer: ((VfxLayer) -> VfxLayer) -> Unit,
    onSetPlacementScope: (VfxPlacementScope) -> Unit = {},
    onUpdateCameraBrightness: (Float) -> Unit = {},
    onUpdateLut: (ColorLutPreset) -> Unit,
    onUpdateHudMode: (CameraHudMode) -> Unit = {},
    onToggleAiTracking: () -> Unit = {},
    onVisionTracked: (VisionTrackingResult) -> Unit = {},
    onToggleGhostFrame: () -> Unit = {},
    onToggleCloneDuel: () -> Unit = {},
    onToggleGuide: () -> Unit,
    onToggleCountdown: () -> Unit,
    onPreviewSfx: () -> Unit,
    onImportGalleryVideo: () -> Unit,
    onRecordedVideo: (Uri) -> Unit,
    onBackHome: () -> Unit = {},
    onOpenStudio: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val captureHandle = remember { CameraCaptureHandle() }

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var useFrontCamera by remember { mutableStateOf(true) }
    var showTunePanel by remember { mutableStateOf(false) }
    var showBrightnessPanel by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }
    var countdownNumber by remember { mutableIntStateOf(0) }
    var cameraMessage by remember { mutableStateOf<String?>(null) }
    var cameraRetryToken by remember { mutableIntStateOf(0) }

    // Automatically bump retry token when camera permission flips false -> true so CameraX binds freshly after dialog dismissal
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val camGranted = grants[Manifest.permission.CAMERA] == true || hasCameraPerm
        hasCameraPerm = camGranted
        hasAudioPerm = grants[Manifest.permission.RECORD_AUDIO] == true || hasAudioPerm
        if (camGranted) {
            cameraMessage = null
            cameraRetryToken += 1
        }
    }

    // Automatically request camera permission once on entering Magic Cam if not granted yet
    LaunchedEffect(Unit) {
        if (!hasCameraPerm) {
            permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
        }
    }

    // Auto-dismiss transient camera notice after enough time to read or tap Retry
    LaunchedEffect(cameraMessage) {
        if (cameraMessage != null) {
            delay(12_000L)
            cameraMessage = null
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordSeconds = 0
            while (isRecording) {
                delay(1_000L)
                recordSeconds += 1
            }
        }
    }

    val activeLayer = uiState.activeProject.vfxLayers.firstOrNull { it.id == uiState.selectedLayerId }
        ?: uiState.activeProject.vfxLayers.firstOrNull()
    val accent = Color(uiState.activeAccentHex)
    val activeScope = activeLayer?.placementScope ?: VfxPlacementScope.HAND_PALM
    val needPersonMask = activeScope.needsPersonMask || activeLayer?.depthMode == DepthLayerMode.BEHIND_PERSON

    val sampledLayers = remember(uiState.activeProject, uiState.playheadMs) {
        uiState.activeProject.activeLayersAt(uiState.playheadMs)
    }

    val renderParams = remember(
        sampledLayers,
        uiState.activeProject.colorLut,
        uiState.activeProject.hudMode,
        uiState.activeProject.groundScorchEnabled,
        uiState.activeProject.cloneDuelMode,
        uiState.activeProject.cameraBrightness,
        uiState.playheadMs
    ) {
        VfxRenderParams(
            layers = sampledLayers,
            colorLut = uiState.activeProject.colorLut,
            hudMode = uiState.activeProject.hudMode,
            groundScorchEnabled = uiState.activeProject.groundScorchEnabled,
            cloneDuelMode = uiState.activeProject.cloneDuelMode,
            cameraBrightness = uiState.activeProject.cameraBrightness,
            splitPosition = 1.0f,
            timeSec = uiState.playheadMs / 1000f
        )
    }

    fun triggerRecordToggle() {
        if (isRecording) {
            captureHandle.stopRecording()
            isRecording = false
            return
        }
        if (!hasCameraPerm) {
            permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
            return
        }
        scope.launch {
            if (uiState.countdownEnabled) {
                for (n in 3 downTo 1) {
                    countdownNumber = n
                    delay(1_000L)
                }
                countdownNumber = 0
            }
            captureHandle.startRecording(
                withAudio = hasAudioPerm,
                onStarted = {
                    isRecording = true
                    cameraMessage = null
                },
                onFinished = { uri ->
                    isRecording = false
                    onRecordedVideo(uri)
                    onOpenStudio()
                },
                onError = { err ->
                    isRecording = false
                    cameraMessage = err
                }
            )
        }
    }

    val aiHandLocked = hasCameraPerm && uiState.aiTrackingEnabled && uiState.detectedGesture != DetectedGesture.NONE

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // 1. Edge-to-Edge 60fps OpenGL Live Camera + 21-Keypoint Neural Hand Tracking Viewport
        LiveVfxViewport(
            renderParams = renderParams,
            modifier = Modifier.fillMaxSize(),
            enableCamera = hasCameraPerm,
            useFrontCamera = useFrontCamera,
            aiTrackingEnabled = uiState.aiTrackingEnabled,
            trackingMode = activeLayer?.trackingMode ?: TrackingMode.AI_HAND_PALM,
            needPersonMask = needPersonMask,
            cameraRetryToken = cameraRetryToken,
            cameraCaptureHandle = captureHandle,
            onCameraStatusMessage = { msg -> cameraMessage = msg },
            onVisionTracked = onVisionTracked,
            onDragAnchor = onDragAnchor,
            onScaleRotate = onScaleRotate
        )

        // 2. Optional Onion-Skin Ghost Frame Overlay (for Teleport / Clone Duel cuts)
        if (uiState.showGhostFrame) {
            GhostFrameOnionSkinOverlay(
                ghostBitmap = uiState.ghostFrameBitmap,
                cloneDuelSplit = uiState.activeProject.cloneDuelMode
            )
        }

        // 3. Optional Cinematic HUD Overlay (Breaking News / CCTV / Drone FLIR / Clone Duel)
        CameraHudLiveOverlay(
            hudMode = uiState.activeProject.hudMode,
            headline = uiState.activeProject.breakingNewsHeadline,
            location = uiState.activeProject.breakingNewsLocation,
            cloneDuelMode = uiState.activeProject.cloneDuelMode
        )

        // 4. Optional Subtle Shooting Guide (only shown when Guide enabled & hand not yet locked!)
        if (uiState.showShootingGuide && !aiHandLocked && !isRecording) {
            ShootingGuideOverlay(
                guideShape = uiState.selectedTemplate.guideShape,
                instruction = uiState.selectedTemplate.guideInstruction,
                accentColor = accent,
                anchorX = activeLayer?.anchorX ?: 0.5f,
                anchorY = activeLayer?.anchorY ?: 0.52f,
                showTargetRing = true
            )
        }

        // 5. Countdown Overlay (3... 2... 1...)
        if (countdownNumber > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x66000000)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = countdownNumber.toString(),
                    fontSize = 96.sp,
                    fontWeight = FontWeight.Black,
                    color = accent
                )
            }
        }

        // 6. Clean Single-Row Top Camera Bar: [✕ Home]   [Active FX • AI Status]   [Studio →]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(Color(0x6605070D), Color.Transparent)))
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Clean Close / Home circle button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xAA0D1322))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                    .clickable {
                        if (isRecording) {
                            captureHandle.stopRecording()
                            isRecording = false
                        }
                        onBackHome()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Back to Home",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Single Minimal Center Status Pill (Active Effect + Live Hand Tracking state)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (aiHandLocked) Color(0xCC0C291E) else Color(0xB80B101E),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (aiHandLocked) MomentumColors.EmeraldGlow else Color.White.copy(alpha = 0.2f)
                ),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (aiHandLocked) MomentumColors.EmeraldGlow else accent)
                    )
                    Text(
                        text = if (isRecording) {
                            "● REC 00:${recordSeconds.toString().padStart(2, '0')}"
                        } else if (!hasCameraPerm) {
                            uiState.selectedTemplate.name
                        } else if (activeScope != VfxPlacementScope.HAND_PALM) {
                            "${uiState.selectedTemplate.name} • ${activeScope.shortLabel}"
                        } else if (uiState.aiTrackingEnabled) {
                            if (aiHandLocked) uiState.detectedGesture.label else "${uiState.selectedTemplate.name} • Show Palm"
                        } else {
                            "${uiState.selectedTemplate.name} • Drag Mode"
                        },
                        color = if (aiHandLocked) MomentumColors.EmeraldGlow else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Studio Editor Button
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(listOf(MomentumColors.SolarOrange, accent)))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                    .clickable { onOpenStudio() }
            ) {
                Text(
                    text = "Studio",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        // 7. Right-Side Vertical Pro Camera Rail (TikTok / Instagram Reels style — clear icon + label!)
        if (!isRecording) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp, bottom = 76.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CameraSideTool(
                    icon = Icons.Rounded.Cameraswitch,
                    label = if (useFrontCamera) "Rear" else "Front",
                    active = false,
                    accent = MomentumColors.NeonCyan,
                    onClick = { useFrontCamera = !useFrontCamera }
                )
                val camBright = uiState.activeProject.cameraBrightness
                val brightDeltaPct = kotlin.math.round((camBright - 0.35f) * 100f).toInt()
                CameraSideTool(
                    icon = Icons.Rounded.WbSunny,
                    label = when {
                        brightDeltaPct > 0 -> "+${brightDeltaPct}%"
                        brightDeltaPct < 0 -> "${brightDeltaPct}%"
                        else -> "Light"
                    },
                    active = showBrightnessPanel || brightDeltaPct != 0,
                    accent = Color(0xFFFFD54F),
                    onClick = {
                        showBrightnessPanel = !showBrightnessPanel
                        if (showBrightnessPanel) showTunePanel = false
                    }
                )
                CameraSideTool(
                    icon = Icons.Rounded.AutoFixHigh,
                    label = if (uiState.aiTrackingEnabled) "AI On" else "Manual",
                    active = uiState.aiTrackingEnabled,
                    accent = MomentumColors.EmeraldGlow,
                    onClick = onToggleAiTracking
                )
                CameraSideTool(
                    icon = Icons.Rounded.Timer,
                    label = if (uiState.countdownEnabled) "3s On" else "Timer",
                    active = uiState.countdownEnabled,
                    accent = accent,
                    onClick = onToggleCountdown
                )
                CameraSideTool(
                    icon = Icons.Rounded.Tune,
                    label = "FX",
                    active = showTunePanel,
                    accent = accent,
                    onClick = {
                        showTunePanel = !showTunePanel
                        if (showTunePanel) showBrightnessPanel = false
                    }
                )
            }
        }

        // 8. Live Recording Director Cue Banner
        if (isRecording) {
            val script = uiState.selectedTemplate.motionMatch
            val cuePhase = when {
                recordSeconds < 3 -> "1. BUILD-UP • ${script.buildupCue}"
                recordSeconds < 7 -> "⚡ PEAK ACTION! • ${script.peakActionCue}"
                else -> "3. AFTERMATH • ${script.aftermathCue}"
            }
            val cueBg = if (recordSeconds in 3..6) Color(0xEEFF5E1A) else Color(0xCC0D1322)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cueBg,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 64.dp, start = 20.dp, end = 20.dp)
            ) {
                Text(
                    text = cuePhase,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        // 9. Clean Enable Camera Prompt (only if permission denied)
        if (!hasCameraPerm) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xDD10182B),
                border = BorderStroke(1.2.dp, MomentumColors.NeonCyan.copy(alpha = 0.65f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .clickable {
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                        )
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, tint = MomentumColors.NeonCyan, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Tap to Enable Live Camera",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Diagnostic / error notice with 1-tap Camera Retry
        cameraMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xEE241019),
                border = BorderStroke(1.dp, Color(0xAAFF5566)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(msg, color = Color.White, fontSize = 12.sp)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MomentumColors.NeonCyan,
                        modifier = Modifier.clickable {
                            cameraMessage = null
                            cameraRetryToken += 1
                        }
                    ) {
                        Text(
                            text = "Retry Camera",
                            color = Color.Black,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 10. Full-Screen Bottom Camera Dock (Clean, Spacious, Zero Bottom Tab Bar Clutter!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color(0x5504060B), Color(0xAA04060B)))
                )
                .navigationBarsPadding()
                .padding(bottom = 18.dp, top = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Smooth Interactive Camera Brightness / Exposure Control (- / Slider / + / Reset)
            AnimatedVisibility(
                visible = showBrightnessPanel && !isRecording,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                val camBright = uiState.activeProject.cameraBrightness
                val deltaPct = kotlin.math.round((camBright - 0.35f) * 100f).toInt()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .padding(horizontal = 14.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xE60D1220),
                    border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.50f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "☀️ Camera Brightness (${if (deltaPct > 0) "+$deltaPct%" else "$deltaPct%"})",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Reset",
                                    color = MomentumColors.TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable { onUpdateCameraBrightness(0.50f) }
                                )
                                Text(
                                    text = "Done",
                                    color = Color(0xFFFFD54F),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.clickable { showBrightnessPanel = false }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Lower Brightness (-) button
                            Surface(
                                shape = CircleShape,
                                color = MomentumColors.SurfaceElevated,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                modifier = Modifier
                                    .size(32.dp)
                                    .clickable { onUpdateCameraBrightness((camBright - 0.08f).coerceIn(0f, 1f)) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("−", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Slider(
                                value = camBright,
                                onValueChange = { onUpdateCameraBrightness(it) },
                                valueRange = 0f..1f,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFFFFD54F),
                                    activeTrackColor = Color(0xFFFFD54F),
                                    inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                                )
                            )
                            // Increase Brightness (+) button
                            Surface(
                                shape = CircleShape,
                                color = MomentumColors.SurfaceElevated,
                                border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .size(32.dp)
                                    .clickable { onUpdateCameraBrightness((camBright + 0.08f).coerceIn(0f, 1f)) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("+", color = Color(0xFFFFD54F), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Collapsible Pro FX Customizer Sheet (Color, Behind-You Mask, Glow, Shake, Guide, Ghost, Clone, HUD, LUT)
            AnimatedVisibility(
                visible = showTunePanel && activeLayer != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                activeLayer?.let { layer ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 620.dp)
                            .padding(horizontal = 14.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xEE0D1220),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${layer.name} • Pinch & Drag on Screen",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Done",
                                    color = accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.clickable { showTunePanel = false }
                                )
                            }

                            // Color Swatches
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(VfxCatalog.colorSwatches) { swatch ->
                                    val selected = swatch.hex == layer.colorHex
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(swatch.hex))
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) Color.White else Color.White.copy(alpha = 0.3f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                onUpdateLayer { it.copy(colorHex = swatch.hex) }
                                            }
                                    )
                                }
                            }

                            // Target Placement Scope + Quick Toggles
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(VfxPlacementScope.entries) { scopeMode ->
                                    FilterChip(
                                        selected = layer.placementScope == scopeMode,
                                        onClick = { onSetPlacementScope(scopeMode) },
                                        label = { Text(scopeMode.shortLabel, fontSize = 10.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accent,
                                            selectedLabelColor = Color.Black
                                        )
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = uiState.showShootingGuide,
                                        onClick = onToggleGuide,
                                        label = { Text("Guide", fontSize = 10.sp) }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = uiState.showGhostFrame,
                                        onClick = onToggleGhostFrame,
                                        label = { Text("Ghost Cut", fontSize = 10.sp) }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = uiState.activeProject.cloneDuelMode,
                                        onClick = onToggleCloneDuel,
                                        label = { Text("Clone Duel", fontSize = 10.sp) }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = onPreviewSfx,
                                        label = { Text("Test SFX", fontSize = 10.sp) }
                                    )
                                }
                            }

                            CompactSliderRow(
                                label = "Glow Spill",
                                value = layer.glowSpill,
                                accent = accent,
                                onValueChange = { v -> onUpdateLayer { it.copy(glowSpill = v) } }
                            )
                            CompactSliderRow(
                                label = "Shake",
                                value = layer.cameraShake,
                                accent = accent,
                                onValueChange = { v -> onUpdateLayer { it.copy(cameraShake = v) } }
                            )

                            // Camera HUD & Filmic Color LUT Strips
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(CameraHudMode.entries) { hud ->
                                    val sel = uiState.activeProject.hudMode == hud
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (sel) MomentumColors.SolarOrange else MomentumColors.SurfaceElevated,
                                        modifier = Modifier.clickable { onUpdateHudMode(hud) }
                                    ) {
                                        Text(
                                            text = "HUD: ${hud.badge}",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(ColorLutPreset.entries) { lut ->
                                    val sel = uiState.activeProject.colorLut == lut
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (sel) accent else MomentumColors.SurfaceElevated,
                                        modifier = Modifier.clickable { onUpdateLut(lut) }
                                    ) {
                                        Text(
                                            text = lut.label,
                                            color = if (sel) Color.Black else Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1-Tap Cinema Target Placement Strip: Hand Only | Full Body | Background | Wrap | Object
            if (!isRecording && activeLayer != null) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(VfxPlacementScope.entries) { scopeMode ->
                        val isPicked = activeScope == scopeMode
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isPicked) accent else Color(0x990C1220),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isPicked) Color.White.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier.clickable { onSetPlacementScope(scopeMode) }
                        ) {
                            Text(
                                text = scopeMode.shortLabel,
                                color = if (isPicked) Color.Black else Color.White.copy(alpha = 0.9f),
                                fontSize = 10.sp,
                                fontWeight = if (isPicked) FontWeight.ExtraBold else FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Sleek Horizontal VFX Effect Switcher (silent clean tactile switch — zero auto hush-hush noise!)
            if (!isRecording) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(VfxCatalog.templates.filter { uiState.isTemplateAccessible(it) }) { template ->
                        val selected = template.id == uiState.selectedTemplate.id
                        val chipColor = Color(template.defaultColorHex)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) chipColor.copy(alpha = 0.28f) else Color(0xAA0E1526),
                            border = BorderStroke(
                                width = if (selected) 1.6.dp else 1.dp,
                                color = if (selected) chipColor else Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier.clickable { onSelectTemplate(template) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(chipColor)
                                )
                                Text(
                                    text = template.name,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Spacious Pro Camera Action Bar:  [Gallery]   [● BIG RECORD SHUTTER]   [Flip Camera]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .padding(horizontal = 32.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onImportGalleryVideo() }
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color(0xBB141B2D))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideoLibrary,
                            contentDescription = "Import Gallery Video",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Text("Gallery", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }

                // Cinema Record Shutter
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .border(4.dp, Color.White.copy(alpha = 0.92f), CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(if (isRecording) MomentumColors.CrimsonLaser else accent)
                        .clickable { triggerRecordToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    if (isRecording) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop Recording",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.92f))
                        )
                    }
                }

                // Prominent Thumb-Reach Front / Rear Camera Switch
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { useFrontCamera = !useFrontCamera }
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color(0xBB102235))
                            .border(1.2.dp, MomentumColors.NeonCyan.copy(alpha = 0.7f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cameraswitch,
                            contentDescription = "Switch Front and Rear Camera",
                            tint = MomentumColors.NeonCyan,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = if (useFrontCamera) "Rear Cam" else "Selfie",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraSideTool(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (active) accent.copy(alpha = 0.28f) else Color(0x990C111E))
                .border(
                    width = 1.2.dp,
                    color = if (active) accent else Color.White.copy(alpha = 0.22f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) accent else Color.White,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = if (active) accent else Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun CompactSliderRow(
    label: String,
    value: Float,
    accent: Color,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = MomentumColors.TextSecondary,
            fontSize = 11.sp,
            modifier = Modifier.width(76.dp)
        )
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = MomentumColors.StrokeSubtle
            )
        )
    }
}
