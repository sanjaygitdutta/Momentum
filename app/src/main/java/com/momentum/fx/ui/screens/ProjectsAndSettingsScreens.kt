package com.momentum.fx.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.fx.BuildConfig
import com.momentum.fx.MomentumApp
import com.momentum.fx.domain.DirectorProject
import com.momentum.fx.domain.VfxCatalog
import com.momentum.fx.engine.ai.SmartVisionTracker
import com.momentum.fx.ui.MomentumUiState
import com.momentum.fx.ui.components.CinematicAmbientBackdrop
import com.momentum.fx.ui.components.GlassCard
import com.momentum.fx.ui.components.GlowPillBadge
import com.momentum.fx.ui.components.MomentumBrandMark
import com.momentum.fx.ui.components.NeonGradientButton
import com.momentum.fx.ui.components.ResponsiveCenterContainer
import com.momentum.fx.ui.components.rememberAdaptiveLayoutSpec
import com.momentum.fx.ui.theme.MomentumColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectsScreen(
    uiState: MomentumUiState,
    onOpenDraft: (DirectorProject) -> Unit,
    onDuplicateDraft: (DirectorProject) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onCreateNew: () -> Unit,
    onImportVideo: () -> Unit = {}
) {
    val dateFormat = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    val accent = Color(uiState.activeAccentHex)
    val adaptive = rememberAdaptiveLayoutSpec()

    CinematicAmbientBackdrop(accentColor = accent) {
        ResponsiveCenterContainer(maxWidth = adaptive.contentMaxWidth) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = adaptive.horizontalPadding, vertical = 14.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("My Studio Drafts", style = MaterialTheme.typography.headlineMedium)
                    Text("Non-destructive projects saved locally on your phone", style = MaterialTheme.typography.bodyMedium, fontSize = 11.sp)
                }
                NeonGradientButton(
                    text = "+ New",
                    startColor = MomentumColors.NeonCyan,
                    endColor = MomentumColors.PlasmaViolet,
                    contentColor = Color.Black,
                    height = 38.dp,
                    onClick = onCreateNew
                )
            }

            Spacer(Modifier.height(16.dp))

            if (uiState.savedProjects.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(bottom = 86.dp), contentAlignment = Alignment.Center) {
                    GlassCard(
                        cornerRadius = 24.dp,
                        accentGlow = accent,
                        contentPadding = PaddingValues(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = accent, modifier = Modifier.size(32.dp))
                            }
                            Text("Your Movie Studio Awaits", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Shoot a quick superpower clip or import videos from your Gallery. Every edit saves cleanly so you can re-edit anytime.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                NeonGradientButton(
                                    text = "Pick FX",
                                    icon = Icons.Rounded.AutoAwesome,
                                    startColor = MomentumColors.SolarOrange,
                                    endColor = MomentumColors.CrimsonLaser,
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f),
                                    onClick = onCreateNew
                                )
                                OutlinedButton(
                                    onClick = onImportVideo,
                                    border = BorderStroke(1.dp, MomentumColors.NeonCyan),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(42.dp)
                                ) {
                                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = MomentumColors.NeonCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Import", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            } else {
                val draftCols = adaptive.draftGridColumns
                val draftRows = uiState.savedProjects.chunked(draftCols)
                LazyColumn(
                    contentPadding = PaddingValues(bottom = adaptive.bottomDockSpacer),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(draftRows) { rowProjects ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowProjects.forEach { proj ->
                                val swatchColor = Color(proj.vfxLayers.firstOrNull()?.colorHex ?: 0xFF38E8FF)
                                GlassCard(
                                    modifier = Modifier.weight(1f),
                                    cornerRadius = 20.dp,
                                    accentGlow = swatchColor,
                                    contentPadding = PaddingValues(14.dp),
                                    onClick = { onOpenDraft(proj) }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(swatchColor.copy(alpha = 0.22f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Movie, contentDescription = null, tint = swatchColor, modifier = Modifier.size(24.dp))
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(proj.title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1)
                                            Text(
                                                "${proj.clips.size} clips • ${proj.vfxLayers.size} VFX • ${"%.1f".format(proj.totalDurationMs / 1000f)}s",
                                                color = swatchColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                "Updated ${dateFormat.format(Date(proj.updatedAtEpochMs))}",
                                                color = MomentumColors.TextMuted,
                                                fontSize = 10.sp
                                            )
                                        }
                                        IconButton(onClick = { onDuplicateDraft(proj) }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = MomentumColors.TextSecondary)
                                        }
                                        IconButton(onClick = { onDeleteDraft(proj.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MomentumColors.CrimsonLaser)
                                        }
                                    }
                                }
                            }
                            repeat(draftCols - rowProjects.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    uiState: MomentumUiState,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleDemoPro: (Boolean) -> Unit,
    onReplayWelcomeTour: () -> Unit = {}
) {
    val context = LocalContext.current
    val adaptive = rememberAdaptiveLayoutSpec()
    val totalFx = VfxCatalog.templates.size
    val freeFx = VfxCatalog.templates.count { !it.isPro }
    val proFx = totalFx - freeFx

    CinematicAmbientBackdrop(accentColor = MomentumColors.ArcaneGold) {
        ResponsiveCenterContainer(maxWidth = 860.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = adaptive.horizontalPadding,
                        end = adaptive.horizontalPadding,
                        top = 14.dp,
                        bottom = adaptive.bottomDockSpacer
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MomentumBrandMark(size = 38.dp)
                        Column {
                            Text("Settings & Fair Plans", style = MaterialTheme.typography.headlineMedium)
                            Text("Transparent pricing, zero hidden subscriptions", style = MaterialTheme.typography.bodyMedium, fontSize = 11.sp)
                        }
                    }
                    GlowPillBadge(
                        text = if (uiState.isProUnlocked) "PRO ACTIVE" else "FREE TIER",
                        color = if (uiState.isProUnlocked) MomentumColors.ArcaneGold else MomentumColors.EmeraldGlow
                    )
                }

            // Trust-First Pricing Glass Card
            GlassCard(
                cornerRadius = 22.dp,
                accentGlow = MomentumColors.ArcaneGold,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MomentumColors.ArcaneGold.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = MomentumColors.ArcaneGold, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text("Trust-First Pricing Promise", style = MaterialTheme.typography.titleLarge)
                    }

                    Text(
                        "• $freeFx+ Flagship Superheroes, World Festivals, Superpowers, Disasters & Horror FX + active local festivals + Free Effect of the Day are FREE forever.\n" +
                            "• Multi-Clip Merge/Cut/Trim, 2–5 min long storylines, and 1080p direct Phone Gallery Save are FREE.\n" +
                            "• Need any of the $proFx Pro FX? Try it free with 1 opt-in preview OR unlock all $totalFx+ FX forever with a One-Time Lifetime Pass.",
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 19.sp
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PlanMiniCard("Creator Pro", "\$4.99/mo", "Cancel anytime", MomentumColors.NeonCyan, Modifier.weight(1f))
                        PlanMiniCard("Lifetime", "\$49.99 once", "Own forever", MomentumColors.SolarOrange, Modifier.weight(1f))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Preview Creator Pro Unlock", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("Test all Pro VFX layers locally in this build", color = MomentumColors.TextMuted, fontSize = 11.sp)
                        }
                        Switch(checked = uiState.isProUnlocked, onCheckedChange = onToggleDemoPro)
                    }
                }
            }

            // Prominent 1-Tap Cancel / Manage Subscription Card
            GlassCard(
                cornerRadius = 20.dp,
                accentGlow = MomentumColors.EmeraldGlow,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = MomentumColors.EmeraldGlow)
                        Spacer(Modifier.width(8.dp))
                        Text("Transparent Subscription Control", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Manage, pause, or cancel any Google Play subscription in one tap — zero hidden menus.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://play.google.com/store/account/subscriptions")
                            )
                            runCatching { context.startActivity(intent) }
                        },
                        border = BorderStroke(1.dp, MomentumColors.EmeraldGlow),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Manage or Cancel on Google Play", color = MomentumColors.EmeraldGlow, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = MomentumColors.EmeraldGlow, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Studio Preferences & Welcome Tour Replay
            GlassCard(
                cornerRadius = 20.dp,
                accentGlow = MomentumColors.NeonCyan,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Studio Preferences", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Superpower Tactile Haptics", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("Feel energy ignition & impact pulses while shooting", color = MomentumColors.TextSecondary, fontSize = 11.sp)
                        }
                        Switch(checked = uiState.hapticsEnabled, onCheckedChange = onToggleHaptics)
                    }

                    OutlinedButton(
                        onClick = onReplayWelcomeTour,
                        border = BorderStroke(1.dp, MomentumColors.NeonCyan.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, tint = MomentumColors.NeonCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Replay Interactive Welcome Tour", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    Text("Gallery Folder: Movies/MomentumFX", color = MomentumColors.TextSecondary, fontSize = 11.sp)
                    Text("Engine: 37 OpenGL ES 3.0 Shaders • 195 Countries • Media3 • R8 Optimized", color = MomentumColors.TextMuted, fontSize = 10.sp)
                }
            }

            // Device Diagnostics & Last Crash Log Card (for instant troubleshooting on any Android phone)
            var crashLogText by remember { mutableStateOf(MomentumApp.readLastCrashLog(context)) }
            var copiedCrash by remember { mutableStateOf(false) }
            var neuralSafeMode by remember { mutableStateOf(SmartVisionTracker.isNeuralHandDisabledOnDevice(context)) }

            GlassCard(
                cornerRadius = 20.dp,
                accentGlow = if (crashLogText != null) MomentumColors.CrimsonLaser else MomentumColors.SolarOrange,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Device Stability & Diagnostics", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} • ${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE} (${Build.SUPPORTED_ABIS.firstOrNull() ?: "ARM"})",
                        color = MomentumColors.TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = if (neuralSafeMode) "Hand AI: Safe Compatibility Mode (Auto-protected)" else "Hand AI: 21-Keypoint Neural Engine Ready",
                        color = if (neuralSafeMode) MomentumColors.ArcaneGold else MomentumColors.EmeraldGlow,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (neuralSafeMode) {
                        OutlinedButton(
                            onClick = {
                                SmartVisionTracker.resetNativeCrashBreakers(context)
                                neuralSafeMode = false
                            },
                            border = BorderStroke(1.dp, MomentumColors.ArcaneGold.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Re-test Neural Hand Engine", color = MomentumColors.ArcaneGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (crashLogText != null) {
                        Text(
                            text = crashLogText!!.take(600),
                            color = Color(0xFFFFB4BE),
                            fontSize = 10.sp,
                            maxLines = 10
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("MomentumFX Crash Log", crashLogText))
                                    copiedCrash = true
                                },
                                border = BorderStroke(1.dp, MomentumColors.NeonCyan),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (copiedCrash) "Copied!" else "Copy Crash Log", color = MomentumColors.NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    MomentumApp.clearLastCrashLog(context)
                                    crashLogText = null
                                    copiedCrash = false
                                },
                                border = BorderStroke(1.dp, MomentumColors.StrokeSubtle),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Clear", color = MomentumColors.TextSecondary, fontSize = 11.sp)
                            }
                        }
                    } else {
                        Text("No unhandled crashes recorded on this device.", color = MomentumColors.TextMuted, fontSize = 11.sp)
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun PlanMiniCard(
    title: String,
    price: String,
    note: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MomentumColors.ObsidianBg.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            Text(price, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black)
            Text(note, color = MomentumColors.TextSecondary, fontSize = 10.sp)
        }
    }
}
