package com.momentum.fx.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.fx.domain.VfxCatalog
import com.momentum.fx.ui.components.CinematicAmbientBackdrop
import com.momentum.fx.ui.components.GlassCard
import com.momentum.fx.ui.components.GlowPillBadge
import com.momentum.fx.ui.components.MomentumBrandMark
import com.momentum.fx.ui.components.NeonGradientButton
import com.momentum.fx.ui.components.ResponsiveCenterContainer
import com.momentum.fx.ui.components.rememberAdaptiveLayoutSpec
import com.momentum.fx.ui.theme.MomentumColors
import com.momentum.fx.ui.theme.MomentumTheme
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class WelcomeSlide(
    val eyebrow: String,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val secondary: Color,
    val highlights: List<String>
)

private fun buildWelcomeSlides(): List<WelcomeSlide> {
    val totalFx = VfxCatalog.templates.size
    val freeFx = VfxCatalog.templates.count { !it.isPro }
    return listOf(
        WelcomeSlide(
            eyebrow = "$totalFx LIVE GPU EFFECTS • 10 GENRES",
            title = "Superheroes, Festivals\n& Movie Magic",
            subtitle = "Fire repulsors, snap into cosmic dust, shoot webs, unleash fire & lightning, or celebrate 63 global festivals across 195 countries — live at 60fps.",
            accent = MomentumColors.SolarOrange,
            secondary = MomentumColors.ArcaneGold,
            highlights = listOf("$freeFx+ FX Free Forever", "36 Superhero Powers", "195 Country Festivals", "Daily Free FX")
        ),
        WelcomeSlide(
            eyebrow = "AI VISION + MOTIONMATCH™",
            title = "Effects That Move\nWith Your Hands",
            subtitle = "On-device AI locks superpowers onto your palm & eyes, puts portals behind your body, and directs every stunt with live reaction cues.",
            accent = MomentumColors.NeonCyan,
            secondary = MomentumColors.EmeraldGlow,
            highlights = listOf("AI Palm & Eye Lock", "Behind-You Depth", "Ghost Frame Cuts", "Clone Duel")
        ),
        WelcomeSlide(
            eyebrow = "DIRECTOR STUDIO • UP TO 5 MIN",
            title = "Edit Full Movies.\nSave Straight to Gallery.",
            subtitle = "Import long clips, merge, cut, slow-mo, stack 12 VFX layers, add Voice Changer & Movie Prop HUDs — then save cleanly straight to Phone Gallery.",
            accent = MomentumColors.PlasmaViolet,
            secondary = MomentumColors.NeonCyan,
            highlights = listOf("Merge, Cut & Slow-Mo", "Voice Changer FX", "Before → After Reel", "Safe 1080p Save")
        )
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    onImportDirectly: () -> Unit
) {
    val slides = buildWelcomeSlides()
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val currentSlide = slides[pagerState.currentPage]
    val adaptive = rememberAdaptiveLayoutSpec()
    val isLastPage = pagerState.currentPage == slides.lastIndex

    CinematicAmbientBackdrop(accentColor = currentSlide.accent) {
        ResponsiveCenterContainer(maxWidth = 1080.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = adaptive.horizontalPadding, vertical = if (adaptive.isSmallPhone) 10.dp else 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Brand & Skip Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MomentumBrandMark(size = if (adaptive.isSmallPhone) 34.dp else 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "MOMENTUM FX",
                                color = Color.White,
                                fontSize = if (adaptive.isSmallPhone) 14.sp else 16.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.4.sp
                            )
                            Text(
                                text = "Hollywood GPU Studio",
                                color = MomentumColors.TextMuted,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MomentumColors.SurfaceGlass.copy(alpha = 0.8f),
                        modifier = Modifier.clickable { onGetStarted() }
                    ) {
                        Text(
                            text = "Skip",
                            color = MomentumColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 7.dp)
                        )
                    }
                }

                Spacer(Modifier.height(if (adaptive.isSmallPhone) 8.dp else 14.dp))

                // Responsive 3-Slide Showcase Pager (Split Cinema on Tablets/Landscape, Adaptive Vertical on Phones)
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { page ->
                    val slide = slides[page]
                    if (adaptive.useSideBySideStudio) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(0.92f),
                                cornerRadius = 28.dp,
                                accentGlow = slide.accent,
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                WelcomeSlideIllustration(
                                    pageIndex = page,
                                    accent = slide.accent,
                                    secondary = slide.secondary
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                GlowPillBadge(text = slide.eyebrow, color = slide.accent)
                                Text(
                                    text = slide.title,
                                    style = MaterialTheme.typography.displaySmall,
                                    fontSize = 30.sp,
                                    lineHeight = 36.sp
                                )
                                Text(
                                    text = slide.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    slide.highlights.forEach { pill ->
                                        WelcomeHighlightPill(text = pill, accent = slide.accent)
                                    }
                                }
                            }
                        }
                    } else {
                        val artHeight = (adaptive.heightDp * 0.30f).dp.coerceIn(168.dp, 272.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(artHeight),
                                cornerRadius = 26.dp,
                                accentGlow = slide.accent,
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                WelcomeSlideIllustration(
                                    pageIndex = page,
                                    accent = slide.accent,
                                    secondary = slide.secondary
                                )
                            }

                            Spacer(Modifier.height(14.dp))

                            GlowPillBadge(text = slide.eyebrow, color = slide.accent)

                            Spacer(Modifier.height(8.dp))

                            Text(
                                text = slide.title,
                                style = MaterialTheme.typography.displaySmall,
                                fontSize = if (adaptive.isSmallPhone) 24.sp else 28.sp,
                                lineHeight = if (adaptive.isSmallPhone) 29.sp else 34.sp,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                text = slide.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = if (adaptive.isSmallPhone) 12.sp else 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )

                            Spacer(Modifier.height(12.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                slide.highlights.forEach { pill ->
                                    WelcomeHighlightPill(text = pill, accent = slide.accent)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(if (adaptive.isSmallPhone) 10.dp else 14.dp))

                // Expanding Pill Page Indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(slides.size) { idx ->
                        val selected = pagerState.currentPage == idx
                        val width by animateDpAsState(
                            targetValue = if (selected) 28.dp else 8.dp,
                            label = "dot_w"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(
                                    if (selected) currentSlide.accent else MomentumColors.StrokeSubtle
                                )
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                        )
                    }
                }

                Spacer(Modifier.height(if (adaptive.isSmallPhone) 12.dp else 16.dp))

                // Primary Action CTA (centered clean max width on tablets!)
                NeonGradientButton(
                    text = if (isLastPage) "Start Creating Free" else "Continue",
                    icon = if (isLastPage) Icons.Rounded.AutoAwesome else Icons.AutoMirrored.Rounded.ArrowForward,
                    startColor = currentSlide.accent,
                    endColor = if (isLastPage) MomentumColors.SolarOrange else currentSlide.secondary,
                    contentColor = if (currentSlide.accent == MomentumColors.NeonCyan) Color.Black else Color.White,
                    height = if (adaptive.isSmallPhone) 48.dp else 54.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp),
                    onClick = {
                        if (isLastPage) {
                            onGetStarted()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    }
                )

                Spacer(Modifier.height(8.dp))

                // Direct Import Shortcut
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onImportDirectly() }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Rounded.VideoLibrary,
                        contentDescription = null,
                        tint = MomentumColors.NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "Already have a clip? Import from Gallery →",
                        color = MomentumColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeHighlightPill(text: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MomentumColors.SurfaceElevated.copy(alpha = 0.85f),
        modifier = Modifier.border(
            1.dp,
            accent.copy(alpha = 0.35f),
            RoundedCornerShape(999.dp)
        )
    ) {
        Text(
            text = "✦ $text",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.5.dp)
        )
    }
}

@Composable
private fun WelcomeSlideIllustration(
    pageIndex: Int,
    accent: Color,
    secondary: Color
) {
    val transition = rememberInfiniteTransition(label = "welcome_art_$pageIndex")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "art_phase"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val minDim = minOf(w, h)
        val angle = phase * 360f
        val pulse = 0.90f + 0.10f * sin(phase * 2f * PI.toFloat())

        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF10182E), Color(0xFF070B14))
            )
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.34f * pulse), Color.Transparent),
                center = Offset(cx, cy),
                radius = minDim * 0.65f
            ),
            radius = minDim * 0.65f,
            center = Offset(cx, cy)
        )

        when (pageIndex) {
            0 -> {
                val r = minDim * 0.34f
                drawCircle(secondary.copy(alpha = 0.7f), r, Offset(cx, cy), style = Stroke(3.5f))
                rotate(angle, Offset(cx, cy)) {
                    val half = r * 0.64f
                    drawRect(
                        color = accent.copy(alpha = 0.75f),
                        topLeft = Offset(cx - half, cy - half),
                        size = Size(half * 2f, half * 2f),
                        style = Stroke(2.6f)
                    )
                }
                rotate(-angle + 45f, Offset(cx, cy)) {
                    val half = r * 0.64f
                    drawRect(
                        color = MomentumColors.NeonCyan.copy(alpha = 0.7f),
                        topLeft = Offset(cx - half, cy - half),
                        size = Size(half * 2f, half * 2f),
                        style = Stroke(2.4f)
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White, secondary, accent, Color.Transparent),
                        center = Offset(cx, cy),
                        radius = minDim * 0.24f * pulse
                    ),
                    radius = minDim * 0.24f * pulse,
                    center = Offset(cx, cy)
                )
                for (i in 0 until 10) {
                    val a = (i * 36f + angle * 1.4f) * (PI / 180.0)
                    val orbR = r + sin(phase * 4f * PI.toFloat() + i) * 8f
                    drawCircle(
                        color = if (i % 2 == 0) Color.White else MomentumColors.NeonCyan,
                        radius = if (i % 2 == 0) 4.5f else 3.2f,
                        center = Offset(cx + (cos(a) * orbR).toFloat(), cy + (sin(a) * orbR).toFloat())
                    )
                }
            }

            1 -> {
                val trackX = cx + sin(phase * 2f * PI.toFloat()) * w * 0.14f
                val trackY = cy - h * 0.04f + cos(phase * 2f * PI.toFloat()) * h * 0.06f
                val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)

                val pad = 30f
                val brk = 24f
                val cCol = Color.White.copy(alpha = 0.45f)
                drawLine(cCol, Offset(pad, pad), Offset(pad + brk, pad), 3f)
                drawLine(cCol, Offset(pad, pad), Offset(pad, pad + brk), 3f)
                drawLine(cCol, Offset(w - pad, pad), Offset(w - pad - brk, pad), 3f)
                drawLine(cCol, Offset(w - pad, pad), Offset(w - pad, pad + brk), 3f)

                drawCircle(accent.copy(alpha = 0.85f), minDim * 0.22f * pulse, Offset(trackX, trackY), style = Stroke(3.5f, pathEffect = dash))
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White, accent, Color.Transparent),
                        center = Offset(trackX, trackY),
                        radius = minDim * 0.16f
                    ),
                    radius = minDim * 0.16f,
                    center = Offset(trackX, trackY)
                )
                val rad = minDim * 0.27f
                drawLine(secondary, Offset(trackX - rad, trackY), Offset(trackX - rad + 16f, trackY), 3.5f, cap = StrokeCap.Round)
                drawLine(secondary, Offset(trackX + rad - 16f, trackY), Offset(trackX + rad, trackY), 3.5f, cap = StrokeCap.Round)

                val barW = w - pad * 2f
                val barY = h - 36f
                drawRoundRect(
                    color = Color(0xFF1A2540),
                    topLeft = Offset(pad, barY),
                    size = Size(barW, 10f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(accent, secondary, MomentumColors.SolarOrange)),
                    topLeft = Offset(pad, barY),
                    size = Size(barW * phase, 10f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }

            else -> {
                val pad = 26f
                val previewH = h * 0.46f
                drawRoundRect(
                    color = Color(0xFF151E34),
                    topLeft = Offset(pad, 22f),
                    size = Size(w - pad * 2f, previewH),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                val wipeX = pad + (w - pad * 2f) * (0.25f + 0.55f * (0.5f + 0.5f * sin(phase * 2f * PI.toFloat())))
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.55f), MomentumColors.SolarOrange.copy(alpha = 0.5f))),
                    topLeft = Offset(pad, 22f),
                    size = Size((wipeX - pad).coerceAtLeast(10f), previewH),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                drawLine(Color.White, Offset(wipeX, 22f), Offset(wipeX, 22f + previewH), 4f)

                val trackY1 = 22f + previewH + 18f
                val trackY2 = trackY1 + 24f
                val trackY3 = trackY2 + 24f
                val usableW = w - pad * 2f

                drawRoundRect(Color(0xFF283A60), Offset(pad, trackY1), Size(usableW * 0.45f, 16f), CornerRadius(6f, 6f))
                drawRoundRect(Color(0xFF344B7A), Offset(pad + usableW * 0.48f, trackY1), Size(usableW * 0.52f, 16f), CornerRadius(6f, 6f))
                drawRoundRect(MomentumColors.SolarOrange.copy(alpha = 0.85f), Offset(pad + usableW * 0.08f, trackY2), Size(usableW * 0.65f, 14f), CornerRadius(6f, 6f))
                drawRoundRect(MomentumColors.NeonCyan.copy(alpha = 0.85f), Offset(pad + usableW * 0.36f, trackY3), Size(usableW * 0.56f, 14f), CornerRadius(6f, 6f))

                val headX = pad + usableW * phase
                drawLine(Color.White, Offset(headX, trackY1 - 6f), Offset(headX, trackY3 + 20f), 3f)
                drawCircle(Color.White, 5.5f, Offset(headX, trackY1 - 6f))
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF05070D, widthDp = 412, heightDp = 915)
@Composable
fun WelcomeScreenPreview() {
    MomentumTheme {
        WelcomeScreen(onGetStarted = {}, onImportDirectly = {})
    }
}
