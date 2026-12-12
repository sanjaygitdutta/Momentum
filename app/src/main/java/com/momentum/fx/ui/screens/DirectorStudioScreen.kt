package com.momentum.fx.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.fx.domain.AudioMixConfig
import com.momentum.fx.domain.CameraHudMode
import com.momentum.fx.domain.ClipTransition
import com.momentum.fx.domain.ColorLutPreset
import com.momentum.fx.domain.DepthLayerMode
import com.momentum.fx.domain.DirectorProject
import com.momentum.fx.domain.TrackingMode
import com.momentum.fx.domain.VfxCatalog
import com.momentum.fx.domain.VfxLayer
import com.momentum.fx.domain.VfxTemplate
import com.momentum.fx.domain.VoiceFxPreset
import com.momentum.fx.engine.gl.VfxRenderParams
import com.momentum.fx.ui.MomentumUiState
import com.momentum.fx.ui.components.CameraHudLiveOverlay
import com.momentum.fx.ui.components.LiveVfxViewport
import com.momentum.fx.ui.components.NeonGradientButton
import com.momentum.fx.ui.components.rememberAdaptiveLayoutSpec
import com.momentum.fx.ui.theme.MomentumColors

@Composable
fun DirectorStudioScreen(
    uiState: MomentumUiState,
    onImportGalleryVideo: () -> Unit,
    onSelectClip: (String) -> Unit,
    onTrimClip: (Float, Float) -> Unit,
    onSplitClip: () -> Unit,
    onUpdateClipSpeed: (Float) -> Unit,
    onUpdateClipTransition: (ClipTransition) -> Unit,
    onRemoveClip: (String) -> Unit,
    onMoveClipLeft: (Int) -> Unit,
    onMoveClipRight: (Int) -> Unit,
    onSelectLayer: (String) -> Unit,
    onAddVfxLayer: (VfxTemplate) -> Unit,
    onRemoveLayer: (String) -> Unit,
    onUpdateLayer: ((VfxLayer) -> VfxLayer) -> Unit,
    onDragAnchor: (Float, Float) -> Unit,
    onScaleRotate: (Float, Float) -> Unit,
    onPinKeyframe: () -> Unit,
    onExtendLayerDuration: (Long) -> Unit = {},
    onMatchLayerToFullVideo: () -> Unit = {},
    onUpdateLut: (ColorLutPreset) -> Unit,
    onUpdateHudMode: (CameraHudMode) -> Unit = {},
    onUpdateBreakingNews: (String, String) -> Unit = { _, _ -> },
    onToggleGroundScorch: () -> Unit = {},
    onToggleCloneDuel: () -> Unit = {},
    onUpdateVoiceFx: (VoiceFxPreset) -> Unit = {},
    onUpdateAudioMix: ((AudioMixConfig) -> AudioMixConfig) -> Unit,
    onPreviewSfx: () -> Unit,
    onSetPlayhead: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    onToggleBeforeAfter: () -> Unit,
    onSetSplitPos: (Float) -> Unit,
    onRenameProject: (String) -> Unit = {},
    onSaveDraft: () -> Unit,
    onOpenExport: () -> Unit
) {
    val project = uiState.activeProject
    val accent = Color(uiState.activeAccentHex)
    val adaptive = rememberAdaptiveLayoutSpec()
    var activeTab by remember { mutableIntStateOf(0) } // 0=Clips, 1=VFX Layers, 2=HUD & LUT, 3=Audio & Voice
    var showAddVfxDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameInput by remember(project.title) { mutableStateOf(project.title) }

    val selectedClip = project.clips.firstOrNull { it.id == uiState.selectedClipId } ?: project.clips.firstOrNull()
    val timelineClipPair = remember(project.clips, uiState.playheadMs) {
        project.clipAtTimelineMs(uiState.playheadMs)
    }
    val playingClip = timelineClipPair?.first ?: selectedClip
    val playingSourcePosMs = timelineClipPair?.second ?: (playingClip?.trimStartMs ?: 0L)
    val selectedLayer = project.vfxLayers.firstOrNull { it.id == uiState.selectedLayerId } ?: project.vfxLayers.firstOrNull()

    val sampledLayers = remember(project, uiState.playheadMs) {
        project.activeLayersAt(uiState.playheadMs)
    }

    val renderParams = remember(
        sampledLayers,
        project.colorLut,
        project.hudMode,
        project.groundScorchEnabled,
        project.cloneDuelMode,
        uiState.splitComparePosition,
        uiState.playheadMs
    ) {
        VfxRenderParams(
            layers = sampledLayers,
            colorLut = project.colorLut,
            hudMode = project.hudMode,
            groundScorchEnabled = project.groundScorchEnabled,
            cloneDuelMode = project.cloneDuelMode,
            splitPosition = uiState.splitComparePosition,
            timeSec = uiState.playheadMs / 1000f
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MomentumColors.ObsidianBg)
            .statusBarsPadding()
    ) {
        // Pro Studio Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MomentumColors.DeepSlate)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        renameInput = project.title
                        showRenameDialog = true
                    }
            ) {
                Text(
                    text = "${project.title} ✎",
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${project.clips.size} clip(s) • ${project.vfxLayers.size}/${DirectorProject.MAX_VFX_LAYERS} VFX • ${"%.1f".format(project.totalDurationMs / 1000f)}s",
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = if (uiState.splitComparePosition < 0.95f) accent.copy(alpha = 0.25f) else MomentumColors.SurfaceElevated,
                    border = BorderStroke(1.dp, if (uiState.splitComparePosition < 0.95f) accent else Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.size(36.dp).clickable { onToggleBeforeAfter() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Compare,
                            contentDescription = "Before / After Split",
                            tint = if (uiState.splitComparePosition < 0.95f) accent else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MomentumColors.SurfaceElevated,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.size(36.dp).clickable { onSaveDraft() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Save, contentDescription = "Save Draft", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                NeonGradientButton(
                    text = "Export",
                    icon = Icons.Rounded.Download,
                    startColor = MomentumColors.SolarOrange,
                    endColor = MomentumColors.CrimsonLaser,
                    height = 36.dp,
                    onClick = onOpenExport
                )
            }
        }

        // Viewport + Transport + Visual Timeline Pane (Left pane on Tablets/Landscape, Top pane on Portrait Phones)
        val previewAndTransportContent: @Composable (Modifier) -> Unit = { paneModifier ->
            Column(modifier = paneModifier) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                        .background(Color.Black)
                ) {
                    LiveVfxViewport(
                        renderParams = renderParams,
                        modifier = Modifier.fillMaxSize(),
                        enableCamera = false,
                        playbackVideoUri = playingClip?.uriString,
                        clipTrimStartMs = playingClip?.trimStartMs ?: 0L,
                        clipTrimEndMs = playingClip?.trimEndMs ?: 0L,
                        playbackSpeed = playingClip?.speed ?: 1.0f,
                        playbackVolume = project.audioMix.originalVolume,
                        manualSeekTargetMs = playingSourcePosMs,
                        manualSeekToken = uiState.manualSeekToken,
                        isPlaying = uiState.isPlaying,
                        onDragAnchor = onDragAnchor,
                        onScaleRotate = onScaleRotate
                    )

                    CameraHudLiveOverlay(
                        hudMode = project.hudMode,
                        headline = project.breakingNewsHeadline,
                        location = project.breakingNewsLocation,
                        cloneDuelMode = project.cloneDuelMode
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xAA0A0F1D),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = if (selectedClip != null) "Drag / Pinch FX anywhere on your video" else "Import a video or preview live GPU shaders",
                            color = Color.White,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    if (uiState.splitComparePosition < 0.95f) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                                .background(Color(0xAA0A0F1D), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("VFX", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Slider(
                                value = uiState.splitComparePosition,
                                onValueChange = onSetSplitPos,
                                valueRange = 0.08f..0.92f,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                            )
                            Text("RAW", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Transport & Visual Multi-Track Mini Timeline Ribbon
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MomentumColors.DeepSlate)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val totalMsF = project.totalDurationMs.coerceAtLeast(1_000L).toFloat()
                    val playFrac = (uiState.playheadMs / totalMsF).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MomentumColors.ObsidianBg)
                            .border(1.dp, MomentumColors.StrokeSubtle, RoundedCornerShape(8.dp))
                    ) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            var clipCursor = 0f
                            project.clips.forEachIndexed { idx, clip ->
                                val cw = (clip.effectiveDurationMs / totalMsF) * w
                                drawRect(
                                    color = if (idx % 2 == 0) Color(0xFF283D69) else Color(0xFF355085),
                                    topLeft = androidx.compose.ui.geometry.Offset(clipCursor, 2f),
                                    size = androidx.compose.ui.geometry.Size((cw - 2f).coerceAtLeast(2f), h * 0.42f)
                                )
                                clipCursor += cw
                            }
                            project.vfxLayers.forEach { layer ->
                                val sx = (layer.startTimeMs / totalMsF).coerceIn(0f, 1f) * w
                                val ex = (layer.endTimeMs / totalMsF).coerceIn(0f, 1f) * w
                                drawRect(
                                    color = Color(layer.colorHex).copy(alpha = if (layer.id == selectedLayer?.id) 0.95f else 0.55f),
                                    topLeft = androidx.compose.ui.geometry.Offset(sx, h * 0.54f),
                                    size = androidx.compose.ui.geometry.Size((ex - sx).coerceAtLeast(4f), h * 0.38f)
                                )
                            }
                            val px = playFrac * w
                            drawLine(
                                color = Color.White,
                                start = androidx.compose.ui.geometry.Offset(px, 0f),
                                end = androidx.compose.ui.geometry.Offset(px, h),
                                strokeWidth = 3f
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onTogglePlay,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accent)
                        ) {
                            Icon(
                                imageVector = if (uiState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play or Pause",
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = "${"%.1f".format(uiState.playheadMs / 1000f)}s / ${"%.1f".format(project.totalDurationMs / 1000f)}s",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Slider(
                            value = uiState.playheadMs.toFloat(),
                            onValueChange = { onSetPlayhead(it.toLong()) },
                            valueRange = 0f..project.totalDurationMs.coerceAtLeast(1_000L).toFloat(),
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = MomentumColors.StrokeSubtle
                            )
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MomentumColors.SurfaceElevated,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                            modifier = Modifier.clickable { onPinKeyframe() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Pin", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        val inspectorContent: @Composable (Modifier) -> Unit = { inspectorModifier ->
            Column(modifier = inspectorModifier) {
                // 4 Studio Mode Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MomentumColors.DeepSlate)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabs = listOf("Clips (${project.clips.size})", "VFX (${project.vfxLayers.size})", "HUD & LUT", "Audio")
                    tabs.forEachIndexed { idx, label ->
                        val sel = activeTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { activeTab = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) accent else MomentumColors.SurfaceGlass
                        ) {
                            Text(
                                text = label,
                                color = if (sel) Color.Black else MomentumColors.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }

                // Scrollable Inspector Area
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = adaptive.bottomDockSpacer),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                // TAB 0: Multi-Clip Merge / Trim / Split / Speed Ramp
                0 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Timeline Clips (Merge, Cut & Trim)", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = onImportGalleryVideo,
                            border = BorderStroke(1.dp, MomentumColors.NeonCyan),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = MomentumColors.NeonCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Add Video", color = Color.White, fontSize = 11.sp)
                        }
                    }

                    if (project.clips.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MomentumColors.SurfaceGlass,
                            border = BorderStroke(1.dp, MomentumColors.StrokeSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onImportGalleryVideo() }
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = MomentumColors.NeonCyan, modifier = Modifier.size(30.dp))
                                Text("Import Any Video From Phone Gallery", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "No 10-second cap! Import multiple clips, merge them, split/trim, add slow-motion, and drop superpowers anywhere.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(project.clips) { index, clip ->
                                val sel = clip.id == selectedClip?.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (sel) accent.copy(alpha = 0.22f) else MomentumColors.SurfaceGlass,
                                    border = BorderStroke(1.5.dp, if (sel) accent else MomentumColors.StrokeSubtle),
                                    modifier = Modifier
                                        .width(154.dp)
                                        .clickable { onSelectClip(clip.id) }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "${index + 1}. ${clip.displayName}",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${"%.1f".format(clip.effectiveDurationMs / 1000f)}s • ${clip.speed}×",
                                            color = accent,
                                            fontSize = 11.sp
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            IconButton(onClick = { onMoveClipLeft(index) }, modifier = Modifier.size(26.dp)) {
                                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Move Left", tint = MomentumColors.TextSecondary, modifier = Modifier.size(15.dp))
                                            }
                                            IconButton(onClick = { onMoveClipRight(index) }, modifier = Modifier.size(26.dp)) {
                                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Move Right", tint = MomentumColors.TextSecondary, modifier = Modifier.size(15.dp))
                                            }
                                            Spacer(Modifier.weight(1f))
                                            IconButton(onClick = { onRemoveClip(clip.id) }, modifier = Modifier.size(26.dp)) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete Clip", tint = MomentumColors.CrimsonLaser, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        selectedClip?.let { clip ->
                            val startFrac = (clip.trimStartMs.toFloat() / clip.sourceDurationMs.coerceAtLeast(1L)).coerceIn(0f, 0.9f)
                            val endFrac = (clip.trimEndMs.toFloat() / clip.sourceDurationMs.coerceAtLeast(1L)).coerceIn(startFrac + 0.05f, 1f)

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MomentumColors.SurfaceGlass,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Trim: ${"%.1f".format(clip.trimStartMs / 1000f)}s – ${"%.1f".format(clip.trimEndMs / 1000f)}s",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        OutlinedButton(
                                            onClick = onSplitClip,
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(14.dp), tint = accent)
                                            Spacer(Modifier.width(4.dp))
                                            Text("Split at Playhead", color = Color.White, fontSize = 11.sp)
                                        }
                                    }

                                    RangeSlider(
                                        value = startFrac..endFrac,
                                        onValueChange = { range -> onTrimClip(range.start, range.endInclusive) },
                                        valueRange = 0f..1f,
                                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                                    )

                                    Text("Speed Ramp (Slow-Mo Impact)", color = MomentumColors.TextSecondary, fontSize = 11.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(0.35f to "0.35× Epic", 0.5f to "0.5×", 1.0f to "1×", 1.5f to "1.5×", 2.0f to "2×").forEach { (spd, lbl) ->
                                            val sel = kotlin.math.abs(clip.speed - spd) < 0.05f
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (sel) accent else MomentumColors.SurfaceElevated,
                                                modifier = Modifier.clickable { onUpdateClipSpeed(spd) }
                                            ) {
                                                Text(
                                                    text = lbl,
                                                    color = if (sel) Color.Black else Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }

                                    Text("Transition to Next Clip", color = MomentumColors.TextSecondary, fontSize = 11.sp)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(ClipTransition.entries) { tr ->
                                            FilterChip(
                                                selected = clip.transitionToNext == tr,
                                                onClick = { onUpdateClipTransition(tr) },
                                                label = { Text(tr.label, fontSize = 10.sp) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = accent,
                                                    selectedLabelColor = Color.Black
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 1: Multi-Layer VFX Stacker & Customizer
                1 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Stacked VFX Layers (${project.vfxLayers.size}/${DirectorProject.MAX_VFX_LAYERS})", style = MaterialTheme.typography.titleMedium)
                        Button(
                            onClick = { showAddVfxDialog = true },
                            enabled = project.vfxLayers.size < DirectorProject.MAX_VFX_LAYERS,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add VFX", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(project.vfxLayers) { layer ->
                            val sel = layer.id == selectedLayer?.id
                            val lCol = Color(layer.colorHex)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (sel) lCol.copy(alpha = 0.25f) else MomentumColors.SurfaceGlass,
                                border = BorderStroke(1.5.dp, if (sel) lCol else MomentumColors.StrokeSubtle),
                                modifier = Modifier.clickable { onSelectLayer(layer.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(lCol))
                                    Column {
                                        Text(layer.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${"%.1f".format(layer.startTimeMs / 1000f)}s–${"%.1f".format(layer.endTimeMs / 1000f)}s • ${layer.depthMode.label}",
                                            color = MomentumColors.TextSecondary,
                                            fontSize = 9.sp
                                        )
                                    }
                                    if (project.vfxLayers.size > 1) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Remove Layer",
                                            tint = MomentumColors.CrimsonLaser,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { onRemoveLayer(layer.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    selectedLayer?.let { layer ->
                        val totalDur = project.totalDurationMs.coerceAtLeast(1_000L).toFloat()
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MomentumColors.SurfaceGlass,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Timing Window: ${"%.1f".format(layer.startTimeMs / 1000f)}s → ${"%.1f".format(layer.endTimeMs / 1000f)}s (${layer.keyframes.size} keyframes)",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                RangeSlider(
                                    value = layer.startTimeMs.toFloat().coerceIn(0f, totalDur - 300f)..layer.endTimeMs.toFloat().coerceIn(300f, totalDur),
                                    onValueChange = { r ->
                                        onUpdateLayer {
                                            it.copy(
                                                startTimeMs = r.start.toLong(),
                                                endTimeMs = maxOf(r.start.toLong() + 300L, r.endInclusive.toLong())
                                            )
                                        }
                                    },
                                    valueRange = 0f..totalDur,
                                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                                )

                                Text(
                                    "Long-Form Storyline Duration (up to 5 min • Sustain/Loop)",
                                    color = MomentumColors.TextSecondary,
                                    fontSize = 10.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MomentumColors.SurfaceElevated,
                                        modifier = Modifier.clickable { onExtendLayerDuration(15_000L) }
                                    ) {
                                        Text("+15s", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MomentumColors.SurfaceElevated,
                                        modifier = Modifier.clickable { onExtendLayerDuration(60_000L) }
                                    ) {
                                        Text("+1 Min", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = accent.copy(alpha = 0.25f),
                                        border = BorderStroke(1.dp, accent),
                                        modifier = Modifier.clickable { onMatchLayerToFullVideo() }
                                    ) {
                                        Text("Full Video", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (layer.loopEffect) MomentumColors.EmeraldGlow.copy(alpha = 0.25f) else MomentumColors.SurfaceElevated,
                                        modifier = Modifier.clickable { onUpdateLayer { it.copy(loopEffect = !it.loopEffect) } }
                                    ) {
                                        Text(
                                            if (layer.loopEffect) "Loop: ON" else "Loop: OFF",
                                            color = if (layer.loopEffect) MomentumColors.EmeraldGlow else MomentumColors.TextSecondary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                // Color Customizer
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(VfxCatalog.colorSwatches) { sw ->
                                        val isPicked = sw.hex == layer.colorHex
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color(sw.hex))
                                                .border(
                                                    width = if (isPicked) 2.5.dp else 1.dp,
                                                    color = if (isPicked) Color.White else Color.White.copy(alpha = 0.25f),
                                                    shape = CircleShape
                                                )
                                                .clickable { onUpdateLayer { it.copy(colorHex = sw.hex) } }
                                        )
                                    }
                                }

                                // Depth Layering & AI Tracking Selector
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

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(TrackingMode.entries) { mode ->
                                        FilterChip(
                                            selected = layer.trackingMode == mode,
                                            onClick = { onUpdateLayer { it.copy(trackingMode = mode) } },
                                            label = { Text(mode.shortLabel, fontSize = 10.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MomentumColors.PlasmaViolet,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }

                                CompactSliderRow("Scale", layer.scale, accent, 0.35f..2.2f) { v -> onUpdateLayer { it.copy(scale = v) } }
                                CompactSliderRow("Rotation", layer.rotationDeg, accent, -180f..180f) { v -> onUpdateLayer { it.copy(rotationDeg = v) } }
                                CompactSliderRow("Intensity", layer.intensity, accent, 0.2f..1.0f) { v -> onUpdateLayer { it.copy(intensity = v) } }
                                CompactSliderRow("Glow Spill", layer.glowSpill, accent, 0f..1.0f) { v -> onUpdateLayer { it.copy(glowSpill = v) } }
                                CompactSliderRow("Cam Shake", layer.cameraShake, accent, 0f..1.0f) { v -> onUpdateLayer { it.copy(cameraShake = v) } }
                            }
                        }
                    }
                }

                // TAB 2: Viral Prank HUDs, Realism Toggles & Filmic Color Grading LUTs
                2 -> {
                    Text("Cinema & Movie Prop HUD Overlays (Baked on Export!)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "For creative movie & entertainment videos — never impersonate real news or government agencies.",
                        color = MomentumColors.TextMuted,
                        fontSize = 10.sp
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CameraHudMode.entries) { hud ->
                            val sel = project.hudMode == hud
                            FilterChip(
                                selected = sel,
                                onClick = { onUpdateHudMode(hud) },
                                label = { Text(hud.label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MomentumColors.SolarOrange,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    if (project.hudMode == CameraHudMode.BREAKING_NEWS) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MomentumColors.SurfaceGlass,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Customize Your Breaking News Prank Ticker", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = project.breakingNewsHeadline,
                                    onValueChange = { onUpdateBreakingNews(it, project.breakingNewsLocation) },
                                    label = { Text("Breaking Headline") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = project.breakingNewsLocation,
                                    onValueChange = { onUpdateBreakingNews(project.breakingNewsHeadline, it) },
                                    label = { Text("City / Street Tag") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MomentumColors.SurfaceGlass,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Ground Contact Shadow & Scorch Crater", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Grounds meteors, tornadoes & lava rifts realistically", color = MomentumColors.TextSecondary, fontSize = 10.sp)
                                }
                                Switch(checked = project.groundScorchEnabled, onCheckedChange = { onToggleGroundScorch() })
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Duel Yourself Clone Plasma Seam", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Adds center split clash spark for 2-take clone fights", color = MomentumColors.TextSecondary, fontSize = 10.sp)
                                }
                                Switch(checked = project.cloneDuelMode, onCheckedChange = { onToggleCloneDuel() })
                            }
                        }
                    }

                    Text("One-Tap Filmic Color Grading (GPU Shader)", style = MaterialTheme.typography.titleMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ColorLutPreset.entries.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { lut ->
                                    val sel = project.colorLut == lut
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onUpdateLut(lut) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (sel) accent.copy(alpha = 0.22f) else MomentumColors.SurfaceGlass,
                                        border = BorderStroke(1.5.dp, if (sel) accent else MomentumColors.StrokeSubtle)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = if (sel) accent else MomentumColors.TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                lut.label,
                                                color = Color.White,
                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 3: 3-Track Audio & Spatial SFX Mixer
                3 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("3-Track Audio & SFX Mixer", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = onPreviewSfx,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, accent)
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Test SFX", color = Color.White, fontSize = 11.sp)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MomentumColors.SurfaceGlass,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CompactSliderRow("Original Audio", project.audioMix.originalVolume, accent) { v ->
                                onUpdateAudioMix { it.copy(originalVolume = v) }
                            }
                            CompactSliderRow("Superpower SFX", project.audioMix.vfxSfxVolume, accent) { v ->
                                onUpdateAudioMix { it.copy(vfxSfxVolume = v) }
                            }
                            CompactSliderRow("Epic Music", project.audioMix.bgmVolume, accent) { v ->
                                onUpdateAudioMix { it.copy(bgmVolume = v) }
                            }
                            Text("1-Tap Voice Changer FX (Baked Into Exported Video!)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(VoiceFxPreset.entries) { vfx ->
                                    FilterChip(
                                        selected = project.audioMix.voiceFx == vfx,
                                        onClick = { onUpdateVoiceFx(vfx) },
                                        label = { Text(vfx.label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MomentumColors.PlasmaViolet,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Text("Background Vibe Track", color = MomentumColors.TextSecondary, fontSize = 11.sp)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("None", "Hero Rising", "Cyber Phonk", "Arcane Drums", "Anime Clash")) { track ->
                                    FilterChip(
                                        selected = project.audioMix.bgmTrackName == track,
                                        onClick = { onUpdateAudioMix { it.copy(bgmTrackName = track) } },
                                        label = { Text(track, fontSize = 10.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accent,
                                            selectedLabelColor = Color.Black
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
        }

        // Adaptive Studio Split: Side-by-Side NLE on Tablets/Foldables/Landscape, Vertical on Phones
        if (adaptive.useSideBySideStudio) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                previewAndTransportContent(
                    Modifier
                        .weight(1.12f)
                        .fillMaxHeight()
                )
                inspectorContent(
                    Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .background(MomentumColors.DeepSlate.copy(alpha = 0.5f))
                )
            }
        } else {
            previewAndTransportContent(
                Modifier
                    .fillMaxWidth()
                    .weight(0.46f)
            )
            inspectorContent(
                Modifier
                    .fillMaxWidth()
                    .weight(0.54f)
            )
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = MomentumColors.SurfaceElevated,
            title = { Text("Rename Movie Project", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    label = { Text("Project Title") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = renameInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onRenameProject(trimmed)
                        }
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) {
                    Text("Save", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = MomentumColors.TextSecondary)
                }
            }
        )
    }

    if (showAddVfxDialog) {
        var vfxPickerQuery by remember { mutableStateOf("") }
        val accessibleMatches = remember(vfxPickerQuery, uiState.isProUnlocked, uiState.rewardedTrialTemplateIds, uiState.dailyFreeTemplate) {
            VfxCatalog.searchTemplates(vfxPickerQuery).filter { uiState.isTemplateAccessible(it) }
        }
        AlertDialog(
            onDismissRequest = { showAddVfxDialog = false },
            containerColor = MomentumColors.SurfaceElevated,
            title = { Text("Stack Another FX (${accessibleMatches.size} available)", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = vfxPickerQuery,
                        onValueChange = { vfxPickerQuery = it },
                        placeholder = { Text("Search fire, wings, saber, ghost...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .height(310.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        accessibleMatches.forEach { tpl ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MomentumColors.SurfaceGlass,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddVfxLayer(tpl)
                                        showAddVfxDialog = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(Modifier.size(14.dp).clip(CircleShape).background(Color(tpl.defaultColorHex)))
                                    Column {
                                        Text(tpl.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text("${tpl.category.label} • ${tpl.tagline}", color = MomentumColors.TextSecondary, fontSize = 10.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddVfxDialog = false }) {
                    Text("Close", color = MomentumColors.NeonCyan)
                }
            }
        )
    }
}
