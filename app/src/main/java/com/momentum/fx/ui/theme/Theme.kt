package com.momentum.fx.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object MomentumColors {
    val ObsidianBg = Color(0xFF05070D)
    val DeepSlate = Color(0xFF0B101D)
    val SurfaceGlass = Color(0xFF121829)
    val SurfaceElevated = Color(0xFF1A2238)
    val SurfaceHighlight = Color(0xFF232E4B)
    val StrokeSubtle = Color(0xFF283554)
    val StrokeGlassTop = Color(0x33FFFFFF)

    val SolarOrange = Color(0xFFFF6A1A)
    val NeonCyan = Color(0xFF38E8FF)
    val ArcaneGold = Color(0xFFFFBE3B)
    val PlasmaViolet = Color(0xFFB845FF)
    val EmeraldGlow = Color(0xFF1EFF8E)
    val CrimsonLaser = Color(0xFFFF2454)

    val TextPrimary = Color(0xFFF6F8FF)
    val TextSecondary = Color(0xFFA0ACC8)
    val TextMuted = Color(0xFF6B7798)
}

private val MomentumDarkScheme = darkColorScheme(
    primary = MomentumColors.NeonCyan,
    onPrimary = MomentumColors.ObsidianBg,
    secondary = MomentumColors.SolarOrange,
    onSecondary = Color.White,
    tertiary = MomentumColors.PlasmaViolet,
    background = MomentumColors.ObsidianBg,
    onBackground = MomentumColors.TextPrimary,
    surface = MomentumColors.SurfaceGlass,
    onSurface = MomentumColors.TextPrimary,
    surfaceVariant = MomentumColors.SurfaceElevated,
    onSurfaceVariant = MomentumColors.TextSecondary,
    outline = MomentumColors.StrokeSubtle
)

private val MomentumTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 32.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-0.8).sp,
        lineHeight = 36.sp,
        color = MomentumColors.TextPrimary
    ),
    headlineLarge = TextStyle(
        fontSize = 26.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.5).sp,
        lineHeight = 31.sp,
        color = MomentumColors.TextPrimary
    ),
    headlineMedium = TextStyle(
        fontSize = 21.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.3).sp,
        color = MomentumColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.1).sp,
        color = MomentumColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = MomentumColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 18.sp,
        color = MomentumColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp
    )
)

private val MomentumShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp)
)

@Composable
fun MomentumTheme(
    accentColor: Color = MomentumColors.NeonCyan,
    content: @Composable () -> Unit
) {
    val dynamicScheme = MomentumDarkScheme.copy(primary = accentColor)
    MaterialTheme(
        colorScheme = dynamicScheme,
        typography = MomentumTypography,
        shapes = MomentumShapes,
        content = content
    )
}
