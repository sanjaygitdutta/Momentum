package com.momentum.fx.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.fx.domain.CameraHudMode
import com.momentum.fx.domain.ExportAspectRatio
import com.momentum.fx.domain.ExportResolution
import com.momentum.fx.domain.VoiceFxPreset
import com.momentum.fx.engine.export.ExportUiState
import com.momentum.fx.engine.export.SocialShareTarget
import com.momentum.fx.ui.MomentumUiState
import com.momentum.fx.ui.components.CinematicAmbientBackdrop
import com.momentum.fx.ui.components.GlassCard
import com.momentum.fx.ui.components.GlowPillBadge
import com.momentum.fx.ui.components.NeonGradientButton
import com.momentum.fx.ui.components.ResponsiveCenterContainer
import com.momentum.fx.ui.components.rememberAdaptiveLayoutSpec
import com.momentum.fx.ui.theme.MomentumColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportScreen(
    uiState: MomentumUiState,
    onBack: () -> Unit,
    onUpdateAspect: (ExportAspectRatio) -> Unit,
    onUpdateResolution: (ExportResolution) -> Unit,
    onUpdateFps: (Int) -> Unit,
    onToggleWatermark: (Boolean) -> Unit,
    onToggleSafeMode: (Boolean) -> Unit = {},
    onToggleBreakdownReel: (Boolean) -> Unit = {},
    onImportGalleryVideo: () -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit = {},
    onResetExport: () -> Unit,
    onShare: (android.net.Uri, SocialShareTarget) -> Unit
) {
    val project = uiState.activeProject
    val config = project.exportConfig
    val accent = Color(uiState.activeAccentHex)
    val adaptive = rememberAdaptiveLayoutSpec()

    CinematicAmbientBackdrop(accentColor = accent) {
        ResponsiveCenterContainer(maxWidth = 860.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = adaptive.horizontalPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            // Top Bar
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = CircleShape,
                    color = MomentumColors.SurfaceElevated,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { onBack() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                }
                Column {
                    Text("Export & Share Studio", style = MaterialTheme.typography.headlineMedium)
                    Text("Direct Phone Gallery Save • Movies/MomentumFX", style = MaterialTheme.typography.bodyMedium, fontSize = 11.sp)
                }
            }

            // Cinema Spec Summary Card
            GlassCard(
                cornerRadius = 22.dp,
                accentGlow = accent,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(project.title, style = MaterialTheme.typography.titleLarge)
                        GlowPillBadge(text = "${"%.1f".format(project.totalDurationMs / 1000f)}s", color = accent)
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SpecChip("${project.clips.size} Clip(s)", MomentumColors.NeonCyan)
                        SpecChip("${project.vfxLayers.size} VFX Layer(s)", MomentumColors.SolarOrange)
                        SpecChip("LUT: ${project.colorLut.label}", MomentumColors.ArcaneGold)
                        if (project.hudMode != CameraHudMode.NONE) {
                            SpecChip("HUD: ${project.hudMode.badge}", MomentumColors.CrimsonLaser)
                        }
                        if (project.audioMix.voiceFx != VoiceFxPreset.ORIGINAL) {
                            SpecChip(project.audioMix.voiceFx.label, MomentumColors.PlasmaViolet)
                        }
                    }

                    if (project.clips.isEmpty()) {
                        OutlinedButton(
                            onClick = onImportGalleryVideo,
                            border = BorderStroke(1.dp, MomentumColors.NeonCyan),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = MomentumColors.NeonCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick a Gallery Video First", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Visual Aspect Ratio Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Canvas Format", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExportAspectRatio.entries.forEach { ratio ->
                        val sel = config.aspectRatio == ratio
                        val (boxW, boxH) = when (ratio) {
                            ExportAspectRatio.VERTICAL_9_16 -> 16.dp to 26.dp
                            ExportAspectRatio.LANDSCAPE_16_9 -> 26.dp to 16.dp
                            ExportAspectRatio.SQUARE_1_1 -> 20.dp to 20.dp
                        }
                        GlassCard(
                            modifier = Modifier.weight(1f),
                            cornerRadius = 16.dp,
                            accentGlow = if (sel) accent else MomentumColors.StrokeSubtle,
                            contentPadding = PaddingValues(12.dp),
                            onClick = { onUpdateAspect(ratio) }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = boxW, height = boxH)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (sel) accent.copy(alpha = 0.35f) else MomentumColors.ObsidianBg)
                                        .border(1.5.dp, if (sel) accent else MomentumColors.TextMuted, RoundedCornerShape(4.dp))
                                )
                                Text(
                                    text = ratio.label,
                                    color = if (sel) Color.White else MomentumColors.TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Resolution & FPS
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Video Quality", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportResolution.entries.forEach { res ->
                        val sel = config.resolution == res
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onUpdateResolution(res) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (sel) accent.copy(alpha = 0.24f) else MomentumColors.SurfaceGlass,
                            border = BorderStroke(1.5.dp, if (sel) accent else MomentumColors.StrokeSubtle)
                        ) {
                            Text(
                                text = res.label,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.Medium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // Viral Breakdown, Safe Mode & Frame Rate Glass Card
            GlassCard(
                cornerRadius = 20.dp,
                accentGlow = MomentumColors.ArcaneGold,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Frame Rate", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(30, 60).forEach { fps ->
                                val sel = config.fps == fps
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (sel) accent else MomentumColors.SurfaceElevated,
                                    modifier = Modifier.clickable { onUpdateFps(fps) }
                                ) {
                                    Text(
                                        "$fps FPS",
                                        color = if (sel) Color.Black else Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MomentumColors.ArcaneGold, modifier = Modifier.size(15.dp))
                                Text("1-Tap Before → After Breakdown Reel", color = MomentumColors.ArcaneGold, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                            Text("Starts raw, sweeps a glowing wipe bar, then reveals full Hollywood VFX!", color = MomentumColors.TextSecondary, fontSize = 11.sp)
                        }
                        Switch(checked = config.breakdownReelMode, onCheckedChange = onToggleBreakdownReel)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Safe Compatibility Mode (720p H.264)", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Auto-activates if hardware encoder fails — never freezes on save", color = MomentumColors.TextSecondary, fontSize = 11.sp)
                        }
                        Switch(checked = config.safeCompatibilityMode, onCheckedChange = onToggleSafeMode)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Optional Momentum FX Badge", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Off by default — never forced onto your videos", color = MomentumColors.TextSecondary, fontSize = 11.sp)
                        }
                        Switch(checked = config.includeWatermark, onCheckedChange = onToggleWatermark)
                    }
                }
            }

            // Dynamic Export Execution / Progress / Celebration Area
            when (val st = uiState.exportState) {
                is ExportUiState.Idle -> {
                    NeonGradientButton(
                        text = "Export & Save to Phone Gallery",
                        icon = Icons.Rounded.Download,
                        startColor = MomentumColors.SolarOrange,
                        endColor = MomentumColors.CrimsonLaser,
                        height = 56.dp,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onStartExport
                    )
                }

                is ExportUiState.Running -> {
                    GlassCard(
                        cornerRadius = 20.dp,
                        accentGlow = accent,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(st.stageLabel, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${st.progressPercent}%", color = accent, fontWeight = FontWeight.Black, fontSize = 15.sp)
                            }
                            LinearProgressIndicator(
                                progress = { st.progressPercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = accent,
                                trackColor = MomentumColors.ObsidianBg
                            )
                            OutlinedButton(
                                onClick = onCancelExport,
                                border = BorderStroke(1.dp, MomentumColors.CrimsonLaser.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Cancel Export", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                is ExportUiState.Success -> {
                    GlassCard(
                        cornerRadius = 22.dp,
                        accentGlow = MomentumColors.EmeraldGlow,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MomentumColors.EmeraldGlow.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MomentumColors.EmeraldGlow, modifier = Modifier.size(28.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Saved Directly to Phone Gallery!", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                    Text(st.savedLocationLabel, color = MomentumColors.EmeraldGlow, fontSize = 11.sp)
                                }
                            }

                            Text("1-Tap Share to Social", color = MomentumColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SocialShareTarget.entries.chunked(3).forEach { rowTargets ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        rowTargets.forEach { target ->
                                            val pillAccent = when (target) {
                                                SocialShareTarget.TIKTOK -> MomentumColors.NeonCyan
                                                SocialShareTarget.INSTAGRAM -> MomentumColors.PlasmaViolet
                                                SocialShareTarget.YOUTUBE -> MomentumColors.CrimsonLaser
                                                SocialShareTarget.WHATSAPP -> MomentumColors.EmeraldGlow
                                                SocialShareTarget.FACEBOOK -> Color(0xFF3D8BFF)
                                                SocialShareTarget.MORE -> MomentumColors.ArcaneGold
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { onShare(st.galleryUri, target) },
                                                shape = RoundedCornerShape(13.dp),
                                                color = pillAccent.copy(alpha = 0.16f),
                                                border = BorderStroke(1.dp, pillAccent.copy(alpha = 0.55f))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(vertical = 11.dp, horizontal = 6.dp),
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = pillAccent, modifier = Modifier.size(13.dp))
                                                    Spacer(Modifier.width(5.dp))
                                                    Text(target.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = onResetExport,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Export Another Version", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                is ExportUiState.Error -> {
                    GlassCard(
                        cornerRadius = 18.dp,
                        accentGlow = MomentumColors.CrimsonLaser,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MomentumColors.CrimsonLaser)
                                Spacer(Modifier.width(8.dp))
                                Text("Export Needs Attention", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Text(st.message, color = MomentumColors.TextSecondary, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onStartExport, colors = ButtonDefaults.buttonColors(containerColor = MomentumColors.SolarOrange)) {
                                    Text("Retry", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = onResetExport) {
                                    Text("Dismiss", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SpecChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
