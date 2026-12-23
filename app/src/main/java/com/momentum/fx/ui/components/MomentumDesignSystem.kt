package com.momentum.fx.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.fx.ui.theme.MomentumColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ambient Dark Cinema backdrop with subtle slowly drifting aurora glow blobs
 * adapting to the currently active superpower accent color.
 */
@Composable
fun CinematicAmbientBackdrop(
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val transition = rememberInfiniteTransition(label = "aurora")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MomentumColors.ObsidianBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w < 2f || h < 2f) return@Canvas
            val blob1 = Offset(w * (0.22f + 0.08f * cos(drift)), h * (0.12f + 0.05f * sin(drift)))
            val blob2 = Offset(w * (0.82f + 0.07f * sin(drift)), h * (0.38f + 0.06f * cos(drift)))

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.16f), Color.Transparent),
                    center = blob1,
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = blob1
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(MomentumColors.PlasmaViolet.copy(alpha = 0.12f), Color.Transparent),
                    center = blob2,
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = blob2
            )
        }
        content()
    }
}

/**
 * Signature frosted dark-glass container with luminous diagonal specular edge border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    accentGlow: Color = MomentumColors.NeonCyan,
    fillAlpha: Float = 0.86f,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.18f),
            accentGlow.copy(alpha = 0.34f),
            Color.White.copy(alpha = 0.05f)
        )
    )
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            MomentumColors.SurfaceElevated.copy(alpha = fillAlpha),
            MomentumColors.SurfaceGlass.copy(alpha = fillAlpha)
        )
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderBrush, shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Signature luminous gradient CTA button for primary creative actions.
 */
@Composable
fun NeonGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    startColor: Color = MomentumColors.SolarOrange,
    endColor: Color = MomentumColors.CrimsonLaser,
    contentColor: Color = Color.White,
    height: Dp = 48.dp,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(15.dp)
    val brush = if (enabled) {
        Brush.horizontalGradient(listOf(startColor, endColor))
    } else {
        Brush.horizontalGradient(listOf(MomentumColors.SurfaceElevated, MomentumColors.SurfaceGlass))
    }

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(brush)
            .border(
                1.dp,
                Color.White.copy(alpha = if (enabled) 0.25f else 0.08f),
                shape
            )
            .then(if (enabled) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else MomentumColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                color = if (enabled) contentColor else MomentumColors.TextMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.2.sp
            )
        }
    }
}

@Composable
fun GlowPillBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp)
        )
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MomentumColors.NeonCyan,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(iconTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(9.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        trailing?.invoke()
    }
}

data class DockItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val isCenterOrb: Boolean = false
)

/**
 * Signature Momentum FX brand emblem matching the adaptive Android launcher icon:
 * Stylized "M" Solar-Orange / Electric-Cyan prism fused with a white-gold lightning core
 * inside a luminous cinema aperture ring.
 */
@Composable
fun MomentumBrandMark(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF172144), Color(0xFF070B18))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        MomentumColors.SolarOrange.copy(alpha = 0.7f),
                        MomentumColors.ArcaneGold.copy(alpha = 0.55f),
                        MomentumColors.NeonCyan.copy(alpha = 0.75f)
                    )
                ),
                shape = RoundedCornerShape(size * 0.28f)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            if (w < 2f || h < 2f) return@Canvas
            val cx = w * 0.5f
            val cy = h * 0.5f

            // Ambient dual glow behind emblem
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(MomentumColors.SolarOrange.copy(alpha = 0.32f), Color.Transparent),
                    center = Offset(w * 0.28f, h * 0.30f),
                    radius = w * 0.58f
                ),
                radius = w * 0.58f,
                center = Offset(w * 0.28f, h * 0.30f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(MomentumColors.NeonCyan.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(w * 0.76f, h * 0.72f),
                    radius = w * 0.58f
                ),
                radius = w * 0.58f,
                center = Offset(w * 0.76f, h * 0.72f)
            )

            // Cinema orbital ring
            val pad = w * 0.13f
            drawArc(
                brush = Brush.linearGradient(
                    listOf(MomentumColors.SolarOrange, MomentumColors.ArcaneGold, MomentumColors.NeonCyan)
                ),
                startAngle = -70f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = Size(w - pad * 2f, h - pad * 2f),
                style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
            )

            // Stylized "M" left solar pillar
            val leftM = Path().apply {
                moveTo(w * 0.27f, h * 0.72f)
                lineTo(w * 0.27f, h * 0.30f)
                lineTo(w * 0.37f, h * 0.30f)
                lineTo(cx, h * 0.50f)
                lineTo(cx, h * 0.62f)
                lineTo(w * 0.36f, h * 0.44f)
                lineTo(w * 0.36f, h * 0.72f)
                close()
            }
            drawPath(
                leftM,
                brush = Brush.verticalGradient(listOf(MomentumColors.ArcaneGold, MomentumColors.SolarOrange, MomentumColors.CrimsonLaser))
            )

            // Stylized "M" right electric cyan pillar
            val rightM = Path().apply {
                moveTo(w * 0.73f, h * 0.72f)
                lineTo(w * 0.73f, h * 0.30f)
                lineTo(w * 0.63f, h * 0.30f)
                lineTo(cx, h * 0.50f)
                lineTo(cx, h * 0.62f)
                lineTo(w * 0.64f, h * 0.44f)
                lineTo(w * 0.64f, h * 0.72f)
                close()
            }
            drawPath(
                rightM,
                brush = Brush.verticalGradient(listOf(Color(0xFF9DF8FF), MomentumColors.NeonCyan, MomentumColors.PlasmaViolet))
            )

            // Central white-gold lightning prism core
            val bolt = Path().apply {
                moveTo(w * 0.54f, h * 0.25f)
                lineTo(w * 0.42f, h * 0.49f)
                lineTo(w * 0.51f, h * 0.49f)
                lineTo(w * 0.46f, h * 0.75f)
                lineTo(w * 0.61f, h * 0.45f)
                lineTo(w * 0.52f, h * 0.45f)
                close()
            }
            drawPath(
                bolt,
                brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFFFF3B0), MomentumColors.ArcaneGold))
            )
        }
    }
}

/**
 * Floating Dark-Glass Pill Navigation Dock with elevated glowing Center Magic Cam orb.
 * Constrained smoothly on medium screens so it never stretches awkwardly.
 */
@Composable
fun FloatingCinemaDock(
    items: List<DockItem>,
    currentRoute: String?,
    accentColor: Color,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        val dockShape = RoundedCornerShape(26.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .clip(dockShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xEE141B2D),
                            Color(0xF50A0E19)
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.horizontalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.12f),
                            accentColor.copy(alpha = 0.42f),
                            Color.White.copy(alpha = 0.12f)
                        )
                    ),
                    dockShape
                )
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = currentRoute == item.route
                if (item.isCenterOrb) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(MomentumColors.SolarOrange, accentColor)
                                )
                            )
                            .border(
                                width = if (selected) 2.5.dp else 1.2.dp,
                                color = Color.White.copy(alpha = if (selected) 0.95f else 0.45f),
                                shape = CircleShape
                            )
                            .clickable { onNavigate(item.route) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) accentColor.copy(alpha = 0.15f) else Color.Transparent)
                            .clickable { onNavigate(item.route) }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (selected) accentColor else MomentumColors.TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = item.label,
                            color = if (selected) Color.White else MomentumColors.TextMuted,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sleek Left-Side Cinema Navigation Rail for Tablets, Unfolded Foldables, and Wide Landscape Screens.
 * Frees 100% of vertical cinema viewport height on larger screens.
 */
@Composable
fun CinemaNavigationRail(
    items: List<DockItem>,
    currentRoute: String?,
    accentColor: Color,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(86.dp)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xF5101628), Color(0xFA070A14))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.08f),
                        accentColor.copy(alpha = 0.30f),
                        Color.White.copy(alpha = 0.06f)
                    )
                ),
                shape = RoundedCornerShape(topEnd = 0.dp, bottomEnd = 0.dp)
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MomentumBrandMark(size = 42.dp)
        Spacer(Modifier.height(6.dp))

        val centerOrb = items.firstOrNull { it.isCenterOrb }
        if (centerOrb != null) {
            val selected = currentRoute == centerOrb.route
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(MomentumColors.SolarOrange, accentColor))
                    )
                    .border(
                        width = if (selected) 2.5.dp else 1.2.dp,
                        color = Color.White.copy(alpha = if (selected) 0.95f else 0.45f),
                        shape = CircleShape
                    )
                    .clickable { onNavigate(centerOrb.route) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = centerOrb.icon,
                    contentDescription = centerOrb.label,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = "Shoot",
                color = if (selected) Color.White else MomentumColors.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(4.dp))
        }

        items.filter { !it.isCenterOrb }.forEach { item ->
            val selected = currentRoute == item.route
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) accentColor.copy(alpha = 0.18f) else Color.Transparent)
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = if (selected) accentColor.copy(alpha = 0.55f) else Color.Transparent,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { onNavigate(item.route) }
                    .padding(vertical = 10.dp, horizontal = 4.dp)
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = if (selected) accentColor else MomentumColors.TextMuted,
                    modifier = Modifier.size(21.dp)
                )
                Text(
                    text = item.label,
                    color = if (selected) Color.White else MomentumColors.TextMuted,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}
