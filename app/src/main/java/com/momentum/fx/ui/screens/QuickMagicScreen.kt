package com.momentum.fx.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.momentum.fx.domain.CameraHudMode
import com.momentum.fx.domain.ColorLutPreset
import com.momentum.fx.domain.DepthLayerMode
import com.momentum.fx.domain.TrackingMode
import com.momentum.fx.domain.VfxCatalog
import com.momentum.fx.domain.VfxLayer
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
import com.momentum.fx.ui.components.rememberAdaptiveLayoutSpec
import com.momentum.fx.ui.theme.MomentumColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun QuickMagicScreen(
    uiState: MomentumUiState,
    onSelectTemplate: (VfxTemplate) -> Unit,
    onDragAnchor: (Float, Float) -> Unit,
    onScaleRotate: (Float, Float) -> Unit,
    onUpdateLayer: ((VfxLayer) -> VfxLayer) -> Unit,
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
    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }
    var countdownNumber by remember { mutableIntStateOf(0) }
    var cameraMessage by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasCameraPerm = grants[Manifest.permission.CAMERA] == true || hasCameraPerm
        hasAudioPerm = grants[Manifest.permission.RECORD_AUDIO] == true || hasAudioPerm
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
    val adaptive = rememberAdaptiveLayoutSpec()

    val sampledLayers = remember(uiState.activeProject, uiState.playheadMs) {
        uiState.activeProject.activeLayersAt(uiState.playheadMs)
    }

    val renderParams = remember(
        sampledLayers,
        uiState.activeProject.colorLut,
        uiState.activeProject.hudMode,
        uiState.activeProject.groundScorchEnabled,
        uiState.activeProject.cloneDuelMode,
        uiState.playheadMs
    ) {
        VfxRenderParams(
            layers = sampledLayers,
            colorLut = uiState.activeProject.colorLut,
            hudMode = uiState.activeProject.hudMode,
            groundScorchEnabled = uiState.activeProject.groundScorchEnabled,
            cloneDuelMode = uiState.activeProject.cloneDuelMode,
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
            onPreviewSfx()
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Real-Time OpenGL ES 3.0 Camera + AI Vision Tracker + Superpower Viewport
        LiveVfxViewport(
            renderParams = renderParams,
            modifier = Modifier.fillMaxSize(),
            enableCamera = hasCameraPerm,
            useFrontCamera = useFrontCamera,
            aiTrackingEnabled = uiState.aiTrackingEnabled,
            trackingMode = activeLayer?.trackingMode ?: TrackingMode.AI_HAND_PALM,
            cameraCaptureHandle = captureHandle,
            onVisionTracked = onVisionTracked,
            onDragAnchor = onDragAnchor,
            onScaleRotate = onScaleRotate
        )

        // Onion-Skin "Ghost Frame" Reference Overlay (for Teleport / Vanish / Clone Duel cuts!)
        if (uiState.showGhostFrame) {
            GhostFrameOnionSkinOverlay(
                ghostBitmap = uiState.ghostFrameBitmap,
                cloneDuelSplit = uiState.activeProject.cloneDuelMode
            )
        }

        // Viral Prank & Cinematic HUD Overlay (Breaking News / CCTV / Drone FLIR / Clone Duel line)
        CameraHudLiveOverlay(
            hudMode = uiState.activeProject.hudMode,
            headline = uiState.activeProject.breakingNewsHeadline,
            location = uiState.activeProject.breakingNewsLocation,
            cloneDuelMode = uiState.activeProject.cloneDuelMode
        )

        // Real-Time On-Screen Beginner Shooting Guide (auto-hides dashed ring once AI locks onto your real hand!)
        if (uiState.showShootingGuide) {
            val aiHandLocked = hasCameraPerm && uiState.aiTrackingEnabled && uiState.detectedGesture != DetectedGesture.NONE
            ShootingGuideOverlay(
                guideShape = uiState.selectedTemplate.guideShape,
                instruction = uiState.selectedTemplate.guideInstruction,
                accentColor = accent,
                anchorX = activeLayer?.anchorX ?: 0.5f,
                anchorY = activeLayer?.anchorY ?: 0.52f,
                showTargetRing = !aiHandLocked
            )
        }

        // Countdown Overlay (3... 2... 1...)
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

        // Floating Glass Top HUD Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(listOf(Color(0xDD05070D), Color.Transparent))
                )
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .horizontalScroll(rememberScrollState())
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xAA0C1222))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 5.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HudIconChip(
                    icon = Icons.Rounded.AutoFixHigh,
                    active = uiState.aiTrackingEnabled,
                    accent = MomentumColors.EmeraldGlow,
                    contentDesc = "Toggle AI Vision Tracking",
                    onClick = onToggleAiTracking
                )
                HudIconChip(
                    icon = Icons.Rounded.Layers,
                    active = uiState.showGhostFrame,
                    accent = MomentumColors.NeonCyan,
                    contentDesc = "Toggle Onion-Skin Ghost Frame",
                    onClick = onToggleGhostFrame
                )
                HudIconChip(
                    icon = Icons.Rounded.Compare,
                    active = uiState.activeProject.cloneDuelMode,
                    accent = MomentumColors.PlasmaViolet,
                    contentDesc = "Toggle Duel Yourself Clone Mode",
                    onClick = onToggleCloneDuel
                )
                HudIconChip(
                    icon = Icons.Rounded.CenterFocusStrong,
                    active = uiState.showShootingGuide,
                    accent = accent,
                    contentDesc = "Toggle Shooting Guide",
                    onClick = onToggleGuide
                )
                HudIconChip(
                    icon = Icons.Rounded.Timer,
                    active = uiState.countdownEnabled,
                    accent = accent,
                    contentDesc = "Toggle 3s Timer",
                    onClick = onToggleCountdown
                )
                HudIconChip(
                    icon = Icons.Rounded.Cameraswitch,
                    active = false,
                    accent = accent,
                    contentDesc = "Flip Camera",
                    onClick = { useFrontCamera = !useFrontCamera }
                )
            }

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
                    text = "Studio →",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                )
            }
        }

        // Live AI Tracking Gesture Status Pill + Active Camera Lens Indicator (cleanly below top guide pill!)
        if (hasCameraPerm && !isRecording) {
            val locked = uiState.aiTrackingEnabled && uiState.detectedGesture != DetectedGesture.NONE
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 104.dp, end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xBB0C1324),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier.clickable { useFrontCamera = !useFrontCamera }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Cameraswitch,
                            contentDescription = "Switch Front/Back Camera",
                            tint = MomentumColors.NeonCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (useFrontCamera) "Front" else "Rear",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (uiState.aiTrackingEnabled) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (locked) Color(0xCC0D2A1F) else Color(0xBB0C1324),
                        border = BorderStroke(1.dp, if (locked) MomentumColors.EmeraldGlow else MomentumColors.StrokeSubtle),
                        modifier = Modifier.clickable { onPreviewSfx() }
                    ) {
                        Text(
                            text = if (locked) "AI: ${uiState.detectedGesture.label}" else "AI: Show Palm ✋",
                            color = if (locked) MomentumColors.EmeraldGlow else MomentumColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Camera Permission / Recording Status Banner
        if (!hasCameraPerm) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xCC111829),
                border = BorderStroke(1.dp, MomentumColors.NeonCyan.copy(alpha = 0.5f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 122.dp)
                    .clickable {
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                        )
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, tint = MomentumColors.NeonCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Studio Live Preview • Tap to Enable Camera",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else if (isRecording) {
            val script = uiState.selectedTemplate.motionMatch
            val cuePhase = when {
                recordSeconds < 3 -> "1. BUILD-UP • ${script.buildupCue}"
                recordSeconds < 7 -> "⚡ PEAK ACTION! • ${script.peakActionCue}"
                else -> "3. AFTERMATH • ${script.aftermathCue}"
            }
            val cueBg = if (recordSeconds in 3..6) Color(0xEEFF5E1A) else Color(0xDD111A2E)

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 120.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xDDCC1936)
                ) {
                    Text(
                        text = "● REC  00:${recordSeconds.toString().padStart(2, '0')}  •  MotionMatch™ Active",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cueBg,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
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
        }

        cameraMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xDD2B1218),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
            ) {
                Text(msg, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
            }
        }

        // Bottom Controls Stack (properly cleared above Android 3-button / gesture nav + Floating Dock!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color(0xDF05070D), Color(0xFC05070D)))
                )
                .navigationBarsPadding()
                .padding(bottom = if (adaptive.useNavigationRail) 16.dp else 94.dp, top = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Collapsible Live Superpower Customizer Drawer (clean max width on tablets)
            AnimatedVisibility(visible = showTunePanel && activeLayer != null) {
                activeLayer?.let { layer ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 620.dp)
                            .padding(horizontal = 14.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xE0111626),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Customize ${layer.name} (Drag & Pinch Directly on Screen!)",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )

                            // Live Color Swatch Strip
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

                            // Depth Layer Mode (Behind You vs In Front)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DepthLayerMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = layer.depthMode == mode,
                                        onClick = { onUpdateLayer { it.copy(depthMode = mode) } },
                                        label = { Text(mode.label, fontSize = 10.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accent,
                                            selectedLabelColor = Color.Black
                                        )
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
                                label = "Impact Shake",
                                value = layer.cameraShake,
                                accent = accent,
                                onValueChange = { v -> onUpdateLayer { it.copy(cameraShake = v) } }
                            )

                            // Viral Prank & Cinematic HUD Strip (Breaking News, CCTV, Thermal FLIR, Anime Impact)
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

                            // Filmic LUT Strip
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

            // Effect Quick-Switcher Strip with color glow dots
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(VfxCatalog.templates.filter { uiState.isTemplateAccessible(it) }) { template ->
                    val selected = template.id == uiState.selectedTemplate.id
                    val chipColor = Color(template.defaultColorHex)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) chipColor.copy(alpha = 0.28f) else Color(0xBB101729),
                        border = BorderStroke(
                            width = if (selected) 1.6.dp else 1.dp,
                            color = if (selected) chipColor else Color.White.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.clickable { onSelectTemplate(template) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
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

            // Main Action Bar: Gallery | Flip Camera (Front/Rear) | Record Superpower | Tune FX
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onImportGalleryVideo() }
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MomentumColors.SurfaceElevated)
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = "Import Video", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Gallery", color = MomentumColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { useFrontCamera = !useFrontCamera }
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xCC132238))
                            .border(1.2.dp, MomentumColors.NeonCyan.copy(alpha = 0.7f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Cameraswitch,
                            contentDescription = "Switch Front and Back Camera",
                            tint = MomentumColors.NeonCyan,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (useFrontCamera) "Rear Cam" else "Selfie Cam",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Glowing Superpower Record Button
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .border(3.5.dp, accent, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(if (isRecording) MomentumColors.CrimsonLaser else accent)
                        .clickable { triggerRecordToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    if (isRecording) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Stop Recording", tint = Color.White, modifier = Modifier.size(30.dp))
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.9f))
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { showTunePanel = !showTunePanel }
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (showTunePanel) accent else MomentumColors.SurfaceElevated)
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "Customize FX",
                            tint = if (showTunePanel) Color.Black else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Tune FX", color = MomentumColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun HudIconChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    accent: Color,
    contentDesc: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (active) accent.copy(alpha = 0.3f) else Color(0x88131929))
            .border(1.dp, if (active) accent else Color.White.copy(alpha = 0.2f), CircleShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = if (active) accent else Color.White,
            modifier = Modifier.size(20.dp)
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
            modifier = Modifier.width(86.dp)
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
