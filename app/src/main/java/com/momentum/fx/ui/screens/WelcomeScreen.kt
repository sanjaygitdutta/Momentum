package com.momentum.fx.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.fx.R
import com.momentum.fx.domain.VfxCatalog
import com.momentum.fx.ui.components.MomentumBrandMark
import com.momentum.fx.ui.components.NeonGradientButton
import com.momentum.fx.ui.components.rememberAdaptiveLayoutSpec
import com.momentum.fx.ui.theme.MomentumColors
import com.momentum.fx.ui.theme.MomentumTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private data class WelcomeCinemaSlide(
    @DrawableRes val posterRes: Int,
    val eyebrow: String,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val secondary: Color,
    val chips: List<String>
)

private fun buildCinemaSlides(): List<WelcomeCinemaSlide> {
    val totalFx = VfxCatalog.templates.size
    val freeFx = VfxCatalog.templates.count { !it.isPro }
    return listOf(
        WelcomeCinemaSlide(
            posterRes = R.drawable.welcome_poster_superpowers,
            eyebrow = "$totalFx+ HOLLYWOOD VFX • 60FPS GPU",
            title = "Control Fire.\nCommand Lightning.",
            subtitle = "Real-time movie superpowers, AI hand tracking & cinema sound effects right on your camera.",
            accent = MomentumColors.SolarOrange,
            secondary = MomentumColors.NeonCyan,
            chips = listOf("$freeFx+ Free Forever", "AI Palm & Eye Lock", "Direct Gallery Save")
        ),
        WelcomeCinemaSlide(
            posterRes = R.drawable.welcome_poster_superheroes,
            eyebrow = "36 SUPERHERO POWERS • AI DEPTH",
            title = "Open Portals.\nBecome The Hero.",
            subtitle = "Fire palm repulsors, shoot bio-webs, snap into cosmic dust & place portals right behind your body.",
            accent = MomentumColors.NeonCyan,
            secondary = MomentumColors.ArcaneGold,
            chips = listOf("Repulsors & Portals", "Cosmic Dust Snap", "Clone Duel Mode")
        ),
        WelcomeCinemaSlide(
            posterRes = R.drawable.welcome_poster_festivals,
            eyebrow = "63 WORLD FESTIVALS • 195 NATIONS",
            title = "Celebrate Every\nMoment in Cinema HD.",
            subtitle = "Diwali fireworks, Holi color bursts, Eid starlight, Christmas & a 5-min multi-clip Director Studio.",
            accent = MomentumColors.ArcaneGold,
            secondary = Color(0xFFFF2E93),
            chips = listOf("195 Country Colors", "5-Min Movie Editor", "Before → After Reel")
        )
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    onImportDirectly: () -> Unit
) {
    val slides = buildCinemaSlides()
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val currentSlide = slides[pagerState.currentPage]
    val adaptive = rememberAdaptiveLayoutSpec()

    // Gentle cinematic auto-showcase across slides every 5.5s when user isn't dragging
    LaunchedEffect(pagerState.currentPage, pagerState.isScrollInProgress) {
        if (!pagerState.isScrollInProgress) {
            delay(5_500L)
            val next = (pagerState.currentPage + 1) % slides.size
            pagerState.animateScrollToPage(next)
        }
    }

    // Subtle slow Ken Burns cinema zoom + live floating embers
    val infinite = rememberInfiniteTransition(label = "welcome_cinema")
    val kenBurnsScale by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.075f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7_500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ken_burns"
    )
    val emberPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "embers"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF04060C))
    ) {
        if (adaptive.useSideBySideStudio) {
            // =================================================================
            // TABLETS, FOLDABLES & LANDSCAPE: Full-bleed dark cinema stage with
            // tall 9:16 movie poster on the left + editorial hero panel on right
            // =================================================================
            Image(
                painter = painterResource(id = currentSlide.posterRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.22f,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xBB04060D), Color(0xEA050812), Color(0xF604060C))
                        )
                    )
            )
            FloatingCinemaEmbers(
                phase = emberPhase,
                primary = currentSlide.accent,
                secondary = currentSlide.secondary,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = adaptive.horizontalPadding, vertical = 14.dp)
            ) {
                WelcomeTopChrome(
                    slideCount = slides.size,
                    currentPage = pagerState.currentPage,
                    accent = currentSlide.accent,
                    onSelectPage = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } },
                    onSkip = onGetStarted
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Swipeable 9:16 Hollywood Movie Poster Stage
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) { page ->
                        val slide = slides[page]
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight(0.95f)
                                    .aspectRatio(9f / 16f)
                                    .clip(RoundedCornerShape(28.dp))
                                    .border(
                                        1.5.dp,
                                        Brush.linearGradient(
                                            listOf(slide.accent.copy(alpha = 0.85f), slide.secondary.copy(alpha = 0.65f))
                                        ),
                                        RoundedCornerShape(28.dp)
                                    )
                            ) {
                                Image(
                                    painter = painterResource(id = slide.posterRes),
                                    contentDescription = slide.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = kenBurnsScale
                                            scaleY = kenBurnsScale
                                        }
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color.Transparent, Color(0xAA04060C))
                                            )
                                        )
                                )
                            }
                        }
                    }

                    // Right Luxury Editorial Stage + Action Buttons
                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        WelcomeSlideCopyAndActions(
                            slide = currentSlide,
                            slideCount = slides.size,
                            currentPage = pagerState.currentPage,
                            isSmallPhone = false,
                            onSelectPage = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } },
                            onGetStarted = onGetStarted,
                            onImportDirectly = onImportDirectly
                        )
                    }
                }
            }
        } else {
            // =================================================================
            // PHONES (PORTRAIT): 100% Full-Bleed Edge-to-Edge Cinema Poster Pager
            // =================================================================
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val slide = slides[page]
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = slide.posterRes),
                        contentDescription = slide.title,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = kenBurnsScale
                                scaleY = kenBurnsScale
                            }
                    )

                    // Subtle live glowing sparks drifting across the poster
                    FloatingCinemaEmbers(
                        phase = emberPhase,
                        primary = slide.accent,
                        secondary = slide.secondary,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Theatrical top & bottom contrast scrims (leaves subject face & VFX 100% crisp!)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.00f to Color(0xAA04060C),
                                        0.18f to Color(0x1404060C),
                                        0.48f to Color.Transparent,
                                        0.64f to Color(0x8805070E),
                                        0.80f to Color(0xEA05070E),
                                        1.00f to Color(0xFF04060C)
                                    )
                                )
                            )
                    )
                }
            }

            // Floating Top Story Progress Bars + Brand Mark + Skip
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = adaptive.horizontalPadding, vertical = 10.dp)
            ) {
                WelcomeTopChrome(
                    slideCount = slides.size,
                    currentPage = pagerState.currentPage,
                    accent = currentSlide.accent,
                    onSelectPage = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } },
                    onSkip = onGetStarted
                )
            }

            // Floating Bottom Luxury Editorial Typography & Glowing CTA
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        horizontal = adaptive.horizontalPadding,
                        vertical = if (adaptive.isSmallPhone) 12.dp else 18.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (adaptive.isSmallPhone) 9.dp else 12.dp)
            ) {
                WelcomeSlideCopyAndActions(
                    slide = currentSlide,
                    slideCount = slides.size,
                    currentPage = pagerState.currentPage,
                    isSmallPhone = adaptive.isSmallPhone,
                    onSelectPage = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } },
                    onGetStarted = onGetStarted,
                    onImportDirectly = onImportDirectly
                )
            }
        }
    }
}

@Composable
private fun WelcomeTopChrome(
    slideCount: Int,
    currentPage: Int,
    accent: Color,
    onSelectPage: (Int) -> Unit,
    onSkip: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Modern Instagram/Cinema Story Progress Bars
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(slideCount) { idx ->
                val active = idx == currentPage
                val passed = idx < currentPage
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.5.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                active -> accent
                                passed -> Color.White.copy(alpha = 0.80f)
                                else -> Color.White.copy(alpha = 0.24f)
                            }
                        )
                        .clickable { onSelectPage(idx) }
                )
            }
        }

        // Brand Mark + Frosted Skip Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0x99080C18),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier.padding(start = 5.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MomentumBrandMark(size = 28.dp)
                    Text(
                        text = "MOMENTUM FX",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.4.sp
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0x88080C18),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier.clickable { onSkip() }
            ) {
                Text(
                    text = "Skip",
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeSlideCopyAndActions(
    slide: WelcomeCinemaSlide,
    slideCount: Int,
    currentPage: Int,
    isSmallPhone: Boolean,
    onSelectPage: (Int) -> Unit,
    onGetStarted: () -> Unit,
    onImportDirectly: () -> Unit
) {
    // Glowing Category Eyebrow Pill
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = slide.accent.copy(alpha = 0.20f),
        border = BorderStroke(1.dp, slide.accent.copy(alpha = 0.72f))
    ) {
        Text(
            text = slide.eyebrow,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }

    // Bold Movie-Poster Headline
    Text(
        text = slide.title,
        color = Color.White,
        fontSize = if (isSmallPhone) 28.sp else 34.sp,
        lineHeight = if (isSmallPhone) 32.sp else 39.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-0.5).sp
    )

    // Clean Concise Value Proposition
    Text(
        text = slide.subtitle,
        color = Color.White.copy(alpha = 0.82f),
        fontSize = if (isSmallPhone) 12.5.sp else 14.sp,
        lineHeight = if (isSmallPhone) 18.sp else 20.sp,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis
    )

    // Minimal Frosted Highlight Chips
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        slide.chips.forEach { label ->
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xAA0C1324),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Text(
                    text = "✦ $label",
                    color = Color.White.copy(alpha = 0.94f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }

    Spacer(Modifier.height(2.dp))

    // Primary Instant-Start Action Row (Zero friction: Start Creating Free right away + Next swipe arrow)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NeonGradientButton(
            text = "Start Creating Free",
            icon = Icons.Rounded.AutoAwesome,
            startColor = slide.accent,
            endColor = slide.secondary,
            contentColor = if (slide.accent == MomentumColors.NeonCyan || slide.accent == MomentumColors.ArcaneGold) Color.Black else Color.White,
            height = if (isSmallPhone) 50.dp else 56.dp,
            modifier = Modifier.weight(1f),
            onClick = onGetStarted
        )

        if (currentPage < slideCount - 1) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xCC121A30),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier
                    .size(if (isSmallPhone) 50.dp else 56.dp)
                    .clickable { onSelectPage(currentPage + 1) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Next Preview",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }

    // Bottom Row: Slide Dots + Direct Gallery Import Shortcut
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(slideCount) { idx ->
                val selected = idx == currentPage
                val dotW by animateDpAsState(targetValue = if (selected) 24.dp else 7.dp, label = "w_dot")
                Box(
                    modifier = Modifier
                        .height(7.dp)
                        .width(dotW)
                        .clip(CircleShape)
                        .background(if (selected) slide.accent else Color.White.copy(alpha = 0.30f))
                        .clickable { onSelectPage(idx) }
                )
            }
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { onImportDirectly() }
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.VideoLibrary,
                contentDescription = null,
                tint = MomentumColors.NeonCyan,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "Import Video →",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Lightweight 60fps atmospheric floating embers & golden starlight sparks drifting over the
 * photorealistic movie posters so the Welcome Screen feels genuinely alive like a live trailer.
 */
@Composable
private fun FloatingCinemaEmbers(
    phase: Float,
    primary: Color,
    secondary: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w < 2f || h < 2f) return@Canvas
        for (i in 0 until 22) {
            val seedX = ((i * 47 + 13) % 94) / 100f + 0.03f
            val speed = 0.65f + (i % 4) * 0.22f
            val yNorm = 1.05f - ((phase * speed + i * 0.13f) % 1.15f)
            val xSway = sin((phase * 2f * PI + i * 1.1).toDouble()).toFloat() * 0.032f
            val px = (seedX + xSway).coerceIn(0.02f, 0.98f) * w
            val py = yNorm * h
            val alpha = (sin(yNorm.coerceIn(0f, 1f) * PI).toFloat() * 0.78f).coerceIn(0f, 0.85f)
            val col = if (i % 3 == 0) Color.White else if (i % 2 == 0) primary else secondary
            val radius = (1.8f + (i % 4) * 1.25f) * density

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(col.copy(alpha = alpha), Color.Transparent),
                    center = Offset(px, py),
                    radius = radius * 3.4f
                ),
                radius = radius * 3.4f,
                center = Offset(px, py)
            )
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.9f),
                radius = radius * 0.45f,
                center = Offset(px, py)
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF04060C, widthDp = 412, heightDp = 915)
@Composable
fun WelcomeScreenPreview() {
    MomentumTheme {
        WelcomeScreen(onGetStarted = {}, onImportDirectly = {})
    }
}
