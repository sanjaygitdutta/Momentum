package com.momentum.fx.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.momentum.fx.domain.VfxEffectType
import com.momentum.fx.domain.VfxTemplate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight 60fps animated vector/glow preview rendered inside Discover feed cards
 * so every superpower card moves alive without creating dozens of heavy GL contexts.
 */
@Composable
fun AnimatedEffectThumb(
    template: VfxTemplate,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "thumb_${template.id}")
    val phaseOffset = remember(template.id) {
        ((template.id.hashCode() and 0x7FFF) % 100) / 100f
    }
    val rawPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val phase = (rawPhase + phaseOffset) % 1f

    val primary = Color(template.defaultColorHex)
    val secondary = Color(template.secondaryColorHex)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.52f
        val minDim = minOf(w, h)
        val angle = phase * 360f
        val pulse = 0.88f + 0.12f * sin(phase * 2f * PI.toFloat())

        // Ambient dark studio backdrop with matching radial glow spill
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0E1528), Color(0xFF06080E))
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.36f * pulse), Color.Transparent),
                center = Offset(cx, cy),
                radius = minDim * 0.62f
            ),
            radius = minDim * 0.62f,
            center = Offset(cx, cy)
        )

        when (template.effectType) {
            VfxEffectType.PALM_FIREBALL -> {
                for (i in 0..4) {
                    val f = (phase + i * 0.2f) % 1f
                    val sway = sin((phase * 2f + i) * PI.toFloat()) * minDim * 0.08f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                secondary.copy(alpha = 0.85f * (1f - f)),
                                primary.copy(alpha = 0.5f * (1f - f)),
                                Color.Transparent
                            ),
                            center = Offset(cx + sway, cy + minDim * 0.08f - f * minDim * 0.38f),
                            radius = minDim * (0.24f * (1f - f * 0.45f))
                        ),
                        radius = minDim * (0.24f * (1f - f * 0.45f)),
                        center = Offset(cx + sway, cy + minDim * 0.08f - f * minDim * 0.38f)
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, secondary, primary, Color.Transparent),
                        center = Offset(cx, cy + minDim * 0.06f),
                        radius = minDim * 0.24f * pulse
                    ),
                    radius = minDim * 0.24f * pulse,
                    center = Offset(cx, cy + minDim * 0.06f)
                )
            }

            VfxEffectType.LIGHTNING_BALL -> {
                for (i in 0 until 6) {
                    val a = (i * 60f + phase * 180f) * (PI / 180.0)
                    val path = Path().apply {
                        moveTo(cx, cy)
                        var px = cx
                        var py = cy
                        for (s in 1..4) {
                            val r = minDim * 0.09f * s
                            val jitter = sin(phase * 30f + i * 4f + s * 3f) * minDim * 0.045f
                            px = cx + (cos(a) * r - sin(a) * jitter).toFloat()
                            py = cy + (sin(a) * r + cos(a) * jitter).toFloat()
                            lineTo(px, py)
                        }
                    }
                    drawPath(path, color = primary.copy(alpha = 0.85f), style = Stroke(width = 4.5f, cap = StrokeCap.Round))
                    drawPath(path, color = Color.White.copy(alpha = 0.9f), style = Stroke(width = 1.6f, cap = StrokeCap.Round))
                }
                drawCircle(Color.White, radius = minDim * 0.09f * pulse, center = Offset(cx, cy))
            }

            VfxEffectType.LASER_SWORD -> {
                rotate(degrees = -26f + sin(phase * 2f * PI.toFloat()) * 14f, pivot = Offset(cx, cy + minDim * 0.22f)) {
                    val hilt = Offset(cx, cy + minDim * 0.22f)
                    val tip = Offset(cx, cy - minDim * 0.34f)
                    drawLine(primary.copy(alpha = 0.35f), hilt, tip, strokeWidth = minDim * 0.14f, cap = StrokeCap.Round)
                    drawLine(primary.copy(alpha = 0.85f), hilt, tip, strokeWidth = minDim * 0.06f, cap = StrokeCap.Round)
                    drawLine(Color.White, hilt, tip, strokeWidth = minDim * 0.024f, cap = StrokeCap.Round)
                    drawLine(Color(0xFF4B5568), hilt, Offset(cx, cy + minDim * 0.34f), strokeWidth = minDim * 0.045f, cap = StrokeCap.Round)
                }
            }

            VfxEffectType.MAGIC_CIRCLE, VfxEffectType.ARCANE_PORTAL -> {
                val r = minDim * 0.30f
                drawCircle(primary.copy(alpha = 0.9f), radius = r, center = Offset(cx, cy), style = Stroke(width = 4f))
                drawCircle(secondary.copy(alpha = 0.7f), radius = r * 0.76f, center = Offset(cx, cy), style = Stroke(width = 2f))
                rotate(degrees = angle, pivot = Offset(cx, cy)) {
                    val half = r * 0.62f
                    drawRect(
                        color = primary.copy(alpha = 0.85f),
                        topLeft = Offset(cx - half, cy - half),
                        size = androidx.compose.ui.geometry.Size(half * 2f, half * 2f),
                        style = Stroke(width = 2.4f)
                    )
                }
                rotate(degrees = -angle + 45f, pivot = Offset(cx, cy)) {
                    val half = r * 0.62f
                    drawRect(
                        color = secondary.copy(alpha = 0.8f),
                        topLeft = Offset(cx - half, cy - half),
                        size = androidx.compose.ui.geometry.Size(half * 2f, half * 2f),
                        style = Stroke(width = 2.4f)
                    )
                }
                for (i in 0 until 8) {
                    val sa = (i * 45f + angle * 1.5f) * (PI / 180.0)
                    drawCircle(
                        color = Color.White,
                        radius = 3.2f,
                        center = Offset(cx + (cos(sa) * r).toFloat(), cy + (sin(sa) * r).toFloat())
                    )
                }
            }

            VfxEffectType.HOLD_PLANET -> {
                val r = minDim * 0.24f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondary, primary, Color(0xFF0A1736)),
                        center = Offset(cx - r * 0.3f, cy - r * 0.3f),
                        radius = r * 1.4f
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
                rotate(degrees = -18f, pivot = Offset(cx, cy)) {
                    drawOval(
                        color = Color(0xFFFFE5A3).copy(alpha = 0.75f),
                        topLeft = Offset(cx - r * 1.55f, cy - r * 0.34f),
                        size = androidx.compose.ui.geometry.Size(r * 3.1f, r * 0.68f),
                        style = Stroke(width = 3.5f)
                    )
                }
            }

            VfxEffectType.LASER_EYES -> {
                val eyeL = Offset(cx - minDim * 0.13f, cy - minDim * 0.14f)
                val eyeR = Offset(cx + minDim * 0.13f, cy - minDim * 0.14f)
                val endL = Offset(cx - minDim * 0.34f, cy + minDim * 0.38f)
                val endR = Offset(cx + minDim * 0.34f, cy + minDim * 0.38f)
                drawLine(primary.copy(alpha = 0.55f), eyeL, endL, strokeWidth = 14f * pulse, cap = StrokeCap.Round)
                drawLine(primary.copy(alpha = 0.55f), eyeR, endR, strokeWidth = 14f * pulse, cap = StrokeCap.Round)
                drawLine(Color.White, eyeL, endL, strokeWidth = 4f, cap = StrokeCap.Round)
                drawLine(Color.White, eyeR, endR, strokeWidth = 4f, cap = StrokeCap.Round)
                drawCircle(Color.White, radius = 8f * pulse, center = eyeL)
                drawCircle(Color.White, radius = 8f * pulse, center = eyeR)
            }

            VfxEffectType.ENERGY_BLAST -> {
                val waveR = minDim * (0.12f + phase * 0.38f)
                drawCircle(
                    color = primary.copy(alpha = (1f - phase) * 0.9f),
                    radius = waveR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 6f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, secondary, primary, Color.Transparent),
                        center = Offset(cx, cy),
                        radius = minDim * 0.24f * pulse
                    ),
                    radius = minDim * 0.24f * pulse,
                    center = Offset(cx, cy)
                )
            }

            VfxEffectType.NEON_AURA -> {
                val r = minDim * 0.25f
                drawCircle(primary.copy(alpha = 0.85f), radius = r * pulse, center = Offset(cx, cy), style = Stroke(width = 5f))
                drawCircle(secondary.copy(alpha = 0.85f), radius = r * 0.72f, center = Offset(cx, cy), style = Stroke(width = 3f))
            }

            VfxEffectType.CYBER_GLITCH -> {
                val shift = sin(phase * 18f) * 10f
                for (i in 0..4) {
                    val y = h * (0.24f + i * 0.13f)
                    drawLine(primary.copy(alpha = 0.8f), Offset(w * 0.18f + shift, y), Offset(w * 0.82f + shift, y), strokeWidth = 5f)
                    drawLine(secondary.copy(alpha = 0.75f), Offset(w * 0.18f - shift, y + 4f), Offset(w * 0.82f - shift, y + 4f), strokeWidth = 3f)
                }
            }

            VfxEffectType.CINEMATIC_RAIN -> {
                for (i in 0 until 16) {
                    val rx = ((i * 37) % 100) / 100f * w
                    val ry = (((i * 23) / 100f + phase * 1.4f) % 1f) * h
                    drawLine(
                        color = primary.copy(alpha = 0.7f),
                        start = Offset(rx, ry),
                        end = Offset(rx - 8f, ry + 26f),
                        strokeWidth = 2.4f,
                        cap = StrokeCap.Round
                    )
                }
            }

            VfxEffectType.MAGICAL_SNOW -> {
                for (i in 0 until 18) {
                    val sx = (((i * 41) % 100) / 100f + sin(phase * 2f * PI.toFloat() + i) * 0.04f) * w
                    val sy = (((i * 19) / 100f + phase) % 1f) * h
                    val r = 2.2f + (i % 3) * 1.6f
                    drawCircle(
                        color = if (i % 3 == 0) primary.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.85f),
                        radius = r,
                        center = Offset(sx, sy)
                    )
                }
            }

            VfxEffectType.METEOR_STRIKE -> {
                val p0 = Offset(w * 0.16f, h * 0.16f)
                val p1 = Offset(w * (0.16f + phase * 0.56f), h * (0.16f + phase * 0.58f))
                drawLine(primary.copy(alpha = 0.75f), p0, p1, strokeWidth = 14f, cap = StrokeCap.Round)
                drawLine(secondary, Offset((p0.x + p1.x) * 0.5f, (p0.y + p1.y) * 0.5f), p1, strokeWidth = 6f, cap = StrokeCap.Round)
                drawCircle(Color.White, radius = 10f * pulse, center = p1)
                drawCircle(primary.copy(alpha = 0.4f * (1f - phase)), radius = minDim * (0.12f + phase * 0.28f), center = Offset(w * 0.72f, h * 0.74f), style = Stroke(4f))
            }

            VfxEffectType.TORNADO_VORTEX -> {
                for (i in 0..6) {
                    val f = i / 6f
                    val y = h * (0.20f + f * 0.62f)
                    val rw = minDim * (0.34f * (1f - f * 0.74f))
                    val sway = sin(phase * 2f * PI.toFloat() + i) * 7f
                    drawOval(
                        color = primary.copy(alpha = 0.65f - f * 0.2f),
                        topLeft = Offset(cx - rw + sway, y - 6f),
                        size = androidx.compose.ui.geometry.Size(rw * 2f, 12f),
                        style = Stroke(width = 3.2f)
                    )
                }
            }

            VfxEffectType.EARTHQUAKE_FISSURE -> {
                val crack = Path().apply {
                    moveTo(w * 0.14f, cy + 10f)
                    lineTo(w * 0.34f, cy - 6f)
                    lineTo(w * 0.52f, cy + 12f)
                    lineTo(w * 0.70f, cy - 8f)
                    lineTo(w * 0.88f, cy + 6f)
                }
                drawPath(crack, primary.copy(alpha = 0.55f), style = Stroke(width = 16f * pulse, cap = StrokeCap.Round))
                drawPath(crack, secondary, style = Stroke(width = 5f, cap = StrokeCap.Round))
            }

            VfxEffectType.UFO_ABDUCTION -> {
                val beamPath = Path().apply {
                    moveTo(cx - minDim * 0.08f, h * 0.32f)
                    lineTo(cx + minDim * 0.08f, h * 0.32f)
                    lineTo(cx + minDim * 0.32f, h * 0.88f)
                    lineTo(cx - minDim * 0.32f, h * 0.88f)
                    close()
                }
                drawPath(
                    beamPath,
                    brush = Brush.verticalGradient(listOf(primary.copy(alpha = 0.68f * pulse), primary.copy(alpha = 0.06f)))
                )
                drawOval(
                    color = Color(0xFF8AA2B8),
                    topLeft = Offset(cx - minDim * 0.25f, h * 0.22f),
                    size = androidx.compose.ui.geometry.Size(minDim * 0.50f, minDim * 0.14f)
                )
                drawCircle(secondary, radius = 5f, center = Offset(cx, h * 0.29f))
            }

            VfxEffectType.ORBITAL_MISSILE -> {
                val r = minDim * (0.28f * (1f - phase * 0.25f))
                drawCircle(primary.copy(alpha = 0.9f), radius = r, center = Offset(cx, cy), style = Stroke(width = 3.5f))
                drawLine(primary, Offset(cx - r * 1.3f, cy), Offset(cx + r * 1.3f, cy), strokeWidth = 2.5f)
                drawLine(primary, Offset(cx, cy - r * 1.3f), Offset(cx, cy + r * 1.3f), strokeWidth = 2.5f)
                drawCircle(secondary.copy(alpha = 0.7f * pulse), radius = minDim * 0.10f, center = Offset(cx, cy))
            }

            VfxEffectType.FLAMETHROWER_JET -> {
                val start = Offset(w * 0.14f, cy)
                val end = Offset(w * 0.88f, cy + sin(phase * 14f) * 10f)
                drawLine(primary.copy(alpha = 0.45f), start, end, strokeWidth = 34f * pulse, cap = StrokeCap.Round)
                drawLine(secondary.copy(alpha = 0.85f), start, Offset(w * 0.68f, cy), strokeWidth = 14f, cap = StrokeCap.Round)
                drawLine(Color.White, start, Offset(w * 0.42f, cy), strokeWidth = 6f, cap = StrokeCap.Round)
            }

            VfxEffectType.GHOST_APPARITION -> {
                val floatY = sin(phase * 2f * PI.toFloat()) * 6f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = 0.65f), primary.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(cx, cy + floatY),
                        radius = minDim * 0.34f
                    ),
                    radius = minDim * 0.34f,
                    center = Offset(cx, cy + floatY)
                )
                drawCircle(Color.White, radius = 4.5f, center = Offset(cx - 10f, cy - 10f + floatY))
                drawCircle(Color.White, radius = 4.5f, center = Offset(cx + 10f, cy - 10f + floatY))
            }

            VfxEffectType.POLTERGEIST_STATIC -> {
                for (i in 0..5) {
                    val y = ((i * 0.17f + phase) % 1f) * h
                    drawLine(primary.copy(alpha = 0.55f), Offset(0f, y), Offset(w, y), strokeWidth = if (i % 2 == 0) 6f else 2f)
                }
                drawCircle(secondary.copy(alpha = 0.45f * pulse), radius = minDim * 0.24f, center = Offset(cx, cy), style = Stroke(3f))
            }

            VfxEffectType.ENERGY_WINGS -> {
                val flap = sin(phase * 2f * PI.toFloat()) * minDim * 0.06f
                for (side in listOf(-1f, 1f)) {
                    for (f in 0..4) {
                        val len = minDim * (0.40f - f * 0.045f)
                        val tipY = cy - minDim * (0.20f - f * 0.085f) + flap
                        val root = Offset(cx + side * 6f, cy + f * 5f)
                        val tip = Offset(cx + side * len, tipY)
                        drawLine(
                            brush = Brush.linearGradient(listOf(secondary, primary)),
                            start = root,
                            end = tip,
                            strokeWidth = (11f - f * 1.4f),
                            cap = StrokeCap.Round
                        )
                    }
                }
                drawCircle(Color.White.copy(alpha = 0.85f), radius = minDim * 0.07f * pulse, center = Offset(cx, cy))
            }

            VfxEffectType.HOLOGRAM_SCAN -> {
                val r = minDim * 0.30f
                drawCircle(primary.copy(alpha = 0.85f), radius = r, center = Offset(cx, cy), style = Stroke(3.2f))
                drawCircle(secondary.copy(alpha = 0.65f), radius = r * 0.58f, center = Offset(cx, cy), style = Stroke(2f))
                val sweepA = angle * (PI / 180.0)
                drawLine(
                    color = secondary,
                    start = Offset(cx, cy),
                    end = Offset(cx + (cos(sweepA) * r).toFloat(), cy + (sin(sweepA) * r).toFloat()),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
                for (i in -2..2) {
                    val y = cy + i * (r * 0.32f)
                    drawLine(primary.copy(alpha = 0.32f), Offset(cx - r * 0.7f, y), Offset(cx + r * 0.7f, y), strokeWidth = 1.6f)
                }
            }

            VfxEffectType.FESTIVAL_FIREWORKS -> {
                val centers = listOf(
                    Offset(w * 0.50f, h * 0.36f) to 0.0f,
                    Offset(w * 0.27f, h * 0.50f) to 0.35f,
                    Offset(w * 0.74f, h * 0.48f) to 0.68f
                )
                centers.forEachIndexed { sIdx, (center, offset) ->
                    val bp = (phase + offset) % 1f
                    val col = if (sIdx % 2 == 0) primary else secondary
                    val fade = (1f - bp).coerceIn(0f, 1f)
                    val maxR = minDim * (0.28f - sIdx * 0.03f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = fade * 0.9f), col.copy(alpha = fade * 0.45f), Color.Transparent),
                            center = center,
                            radius = maxR * (0.35f + bp * 0.9f)
                        ),
                        radius = maxR * (0.35f + bp * 0.9f),
                        center = center
                    )
                    for (ray in 0 until 12) {
                        val ra = (ray * 30f + sIdx * 15f) * (PI / 180.0)
                        val rInner = maxR * (bp * 0.35f)
                        val rOuter = maxR * (0.15f + bp * 0.95f)
                        val droop = bp * bp * minDim * 0.10f
                        val p0 = Offset(center.x + (cos(ra) * rInner).toFloat(), center.y + (sin(ra) * rInner).toFloat() + droop * 0.4f)
                        val p1 = Offset(center.x + (cos(ra) * rOuter).toFloat(), center.y + (sin(ra) * rOuter).toFloat() + droop)
                        drawLine(
                            color = (if (ray % 2 == 0) col else Color.White).copy(alpha = fade * 0.95f),
                            start = p0,
                            end = p1,
                            strokeWidth = 3.2f - bp * 1.4f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(Color.White.copy(alpha = fade), radius = 2.6f, center = p1)
                    }
                }
            }

            VfxEffectType.FLOATING_LANTERNS -> {
                for (i in 0 until 8) {
                    val depth = 0.55f + (i % 3) * 0.25f
                    val lx = (((i * 29 + 14) % 86) / 100f + 0.07f + sin(phase * 2f * PI.toFloat() + i * 1.3f) * 0.035f) * w
                    val ly = ((1.15f - ((phase * (0.55f + 0.35f * depth) + i * 0.17f) % 1.25f)) * h)
                    val lw = minDim * 0.11f * depth
                    val lh = minDim * 0.15f * depth
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(secondary.copy(alpha = 0.55f), primary.copy(alpha = 0.18f), Color.Transparent),
                            center = Offset(lx, ly),
                            radius = lh * 1.35f
                        ),
                        radius = lh * 1.35f,
                        center = Offset(lx, ly)
                    )
                    drawOval(
                        brush = Brush.verticalGradient(listOf(primary, secondary)),
                        topLeft = Offset(lx - lw * 0.5f, ly - lh * 0.5f),
                        size = androidx.compose.ui.geometry.Size(lw, lh)
                    )
                    drawCircle(Color(0xFFFFF8D6), radius = lw * 0.26f * pulse, center = Offset(lx, ly + lh * 0.18f))
                }
            }

            VfxEffectType.COLOR_POWDER_BURST -> {
                val expand = 0.35f + phase * 0.65f
                val fade = (1.1f - phase * 0.7f).coerceIn(0.25f, 1f)
                val triad = Color(
                    red = (secondary.green * 0.8f + 0.2f).coerceIn(0f, 1f),
                    green = (primary.blue * 0.8f + 0.2f).coerceIn(0f, 1f),
                    blue = (primary.red * 0.8f + 0.2f).coerceIn(0f, 1f)
                )
                val cloudCols = listOf(primary, secondary, triad, primary, secondary)
                for (i in 0 until 5) {
                    val ca = (i * 72f + phase * 48f) * (PI / 180.0)
                    val dist = minDim * 0.18f * expand
                    val pc = Offset(cx + (cos(ca) * dist).toFloat(), cy + (sin(ca) * dist).toFloat())
                    val cr = minDim * (0.28f * expand)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(cloudCols[i].copy(alpha = 0.78f * fade), cloudCols[i].copy(alpha = 0.24f * fade), Color.Transparent),
                            center = pc,
                            radius = cr
                        ),
                        radius = cr,
                        center = pc
                    )
                }
                for (d in 0 until 14) {
                    val da = (d * 26f + 12f) * (PI / 180.0)
                    val dd = minDim * (0.14f + phase * 0.34f) * (0.7f + (d % 3) * 0.2f)
                    drawCircle(
                        color = cloudCols[d % cloudCols.size].copy(alpha = fade),
                        radius = 3.2f,
                        center = Offset(cx + (cos(da) * dd).toFloat(), cy + (sin(da) * dd).toFloat())
                    )
                }
            }

            VfxEffectType.SPARKLER_WAND -> {
                val tipX = cx + sin(phase * 2f * PI.toFloat()) * minDim * 0.20f
                val tipY = cy + sin(phase * 4f * PI.toFloat()) * minDim * 0.09f
                val ribbon = Path().apply {
                    for (s in 0..16) {
                        val sp = (phase - s * 0.03f + 1f) % 1f
                        val rx = cx + sin(sp * 2f * PI.toFloat()) * minDim * 0.20f
                        val ry = cy + sin(sp * 4f * PI.toFloat()) * minDim * 0.09f
                        if (s == 0) moveTo(rx, ry) else lineTo(rx, ry)
                    }
                }
                drawPath(ribbon, color = primary.copy(alpha = 0.55f), style = Stroke(width = 10f, cap = StrokeCap.Round))
                drawPath(ribbon, color = Color(0xFFFFFAE0), style = Stroke(width = 3.5f, cap = StrokeCap.Round))
                for (j in 0 until 12) {
                    val ja = (j * 30f + phase * 220f) * (PI / 180.0)
                    val len = minDim * (0.10f + ((j * 17) % 10) * 0.014f) * pulse
                    drawLine(
                        color = if (j % 2 == 0) secondary else Color.White,
                        start = Offset(tipX, tipY),
                        end = Offset(tipX + (cos(ja) * len).toFloat(), tipY + (sin(ja) * len).toFloat()),
                        strokeWidth = 2.4f,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(Color.White, radius = minDim * 0.06f * pulse, center = Offset(tipX, tipY))
            }

            VfxEffectType.CONFETTI_PETALS -> {
                val gold = Color(0xFFFFE066)
                for (i in 0 until 20) {
                    val px = (((i * 37 + 9) % 94) / 100f + 0.03f + sin(phase * 2f * PI.toFloat() + i * 1.1f) * 0.05f) * w
                    val py = (((i * 19) / 100f + phase * (0.75f + (i % 3) * 0.25f)) % 1f) * h
                    val c = when (i % 3) {
                        0 -> primary
                        1 -> secondary
                        else -> gold
                    }
                    val flip = (0.35f + 0.65f * kotlin.math.abs(cos(phase * 4f * PI.toFloat() + i))).coerceIn(0.3f, 1f)
                    rotate(degrees = angle + i * 33f, pivot = Offset(px, py)) {
                        drawOval(
                            color = c.copy(alpha = 0.92f),
                            topLeft = Offset(px - 6f, py - 4f * flip),
                            size = androidx.compose.ui.geometry.Size(12f, 8f * flip)
                        )
                    }
                }
            }

            VfxEffectType.CRESCENT_STARLIGHT -> {
                val mc = Offset(cx - minDim * 0.03f, cy - minDim * 0.04f)
                val mr = minDim * 0.24f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = 0.45f * pulse), secondary.copy(alpha = 0.14f), Color.Transparent),
                        center = mc,
                        radius = mr * 1.85f
                    ),
                    radius = mr * 1.85f,
                    center = mc
                )
                drawCircle(color = primary, radius = mr, center = mc)
                drawCircle(color = Color(0xFF0A0F1D), radius = mr * 0.85f, center = Offset(mc.x + mr * 0.38f, mc.y - mr * 0.16f))
                val starPos = Offset(mc.x + mr * 0.62f, mc.y - mr * 0.25f)
                val starR = minDim * 0.09f * pulse
                drawLine(Color.White, Offset(starPos.x - starR, starPos.y), Offset(starPos.x + starR, starPos.y), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(starPos.x, starPos.y - starR), Offset(starPos.x, starPos.y + starR), strokeWidth = 3f, cap = StrokeCap.Round)
                drawCircle(secondary, radius = 4.5f, center = starPos)
                for (i in 0 until 7) {
                    val sa = (i * 52f + 20f) * (PI / 180.0)
                    val sd = minDim * (0.31f + (i % 2) * 0.08f)
                    val tw = 0.5f + 0.5f * sin(phase * 2f * PI.toFloat() + i * 1.6f)
                    drawCircle(
                        color = Color.White.copy(alpha = tw),
                        radius = 2.6f,
                        center = Offset(cx + (cos(sa) * sd).toFloat(), cy + (sin(sa) * sd * 0.78f).toFloat())
                    )
                }
            }

            VfxEffectType.WATER_SPLASH_SURGE -> {
                val burstR = minDim * (0.14f + phase * 0.28f)
                val fade = (1.05f - phase * 0.55f).coerceIn(0.3f, 1f)
                drawCircle(
                    color = primary.copy(alpha = 0.65f * fade),
                    radius = burstR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 7f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.78f * fade),
                    radius = burstR * 0.72f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.8f)
                )
                for (i in 0 until 12) {
                    val a = (i * 30f + phase * 35f) * (PI / 180.0)
                    val r0 = burstR * 0.55f
                    val r1 = burstR * (1.15f + (i % 3) * 0.16f)
                    drawLine(
                        brush = Brush.linearGradient(listOf(secondary, Color.White)),
                        start = Offset(cx + (cos(a) * r0).toFloat(), cy + (sin(a) * r0).toFloat()),
                        end = Offset(cx + (cos(a) * r1).toFloat(), cy + (sin(a) * r1).toFloat()),
                        strokeWidth = 4.5f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.92f * fade),
                        radius = 3.8f,
                        center = Offset(cx + (cos(a) * (r1 + 8f)).toFloat(), cy + (sin(a) * (r1 + 8f)).toFloat())
                    )
                }
            }

            VfxEffectType.REPULSOR_BEAM -> {
                val r = minDim * 0.28f
                val blastR = minDim * (0.14f + phase * 0.36f)
                drawCircle(
                    color = primary.copy(alpha = (1f - phase) * 0.85f),
                    radius = blastR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 5f)
                )
                drawCircle(primary.copy(alpha = 0.92f), radius = r, center = Offset(cx, cy), style = Stroke(width = 4.5f))
                drawCircle(secondary.copy(alpha = 0.85f), radius = r * 0.60f, center = Offset(cx, cy), style = Stroke(width = 2.8f))
                for (i in 0 until 10) {
                    val a = (i * 36f + angle * 0.5f) * (PI / 180.0)
                    drawLine(
                        color = primary,
                        start = Offset(cx + (cos(a) * r * 0.66f).toFloat(), cy + (sin(a) * r * 0.66f).toFloat()),
                        end = Offset(cx + (cos(a) * r * 0.96f).toFloat(), cy + (sin(a) * r * 0.96f).toFloat()),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }
                drawLine(
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.White, Color.Transparent)),
                    start = Offset(cx - minDim * 0.44f, cy),
                    end = Offset(cx + minDim * 0.44f, cy),
                    strokeWidth = 4f * pulse
                )
                drawCircle(Color.White, radius = r * 0.32f * pulse, center = Offset(cx, cy))
            }

            VfxEffectType.WEB_SLINGER -> {
                val webR = minDim * (0.28f + 0.08f * pulse)
                for (s in 0 until 8) {
                    val a = (s * 45f) * (PI / 180.0)
                    drawLine(
                        color = Color.White.copy(alpha = 0.86f),
                        start = Offset(cx, cy),
                        end = Offset(cx + (cos(a) * webR).toFloat(), cy + (sin(a) * webR).toFloat()),
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round
                    )
                }
                for (ring in 1..3) {
                    val rr = webR * (ring / 3.2f)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.68f),
                        radius = rr,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.8f)
                    )
                }
                drawLine(
                    color = primary.copy(alpha = 0.9f),
                    start = Offset(w * 0.86f, h * 0.90f),
                    end = Offset(cx, cy),
                    strokeWidth = 4.2f,
                    cap = StrokeCap.Round
                )
                drawCircle(secondary.copy(alpha = 0.65f * pulse), radius = minDim * 0.08f, center = Offset(cx, cy))
                drawCircle(Color.White, radius = minDim * 0.045f, center = Offset(cx, cy))
            }

            VfxEffectType.SYMBIOTE_TENDRILS -> {
                for (i in 0 until 8) {
                    val a = (i * 45f + 22f) * (PI / 180.0)
                    val sx = cx + (cos(a) * minDim * 0.62f).toFloat()
                    val sy = cy + (sin(a) * minDim * 0.62f).toFloat()
                    val path = Path().apply {
                        moveTo(sx, sy)
                        for (step in 1..4) {
                            val f = step / 4f
                            val wave = sin(phase * 2f * PI.toFloat() * 2f + i * 1.4f + step * 1.8f) * 14f * (1f - f * 0.5f)
                            val px = sx + (cx - sx) * f * 0.82f + (-sin(a) * wave).toFloat()
                            val py = sy + (cy - sy) * f * 0.82f + (cos(a) * wave).toFloat()
                            lineTo(px, py)
                        }
                    }
                    drawPath(path, color = Color(0xFF040508), style = Stroke(width = 13f, cap = StrokeCap.Round))
                    drawPath(path, color = primary.copy(alpha = 0.82f), style = Stroke(width = 3.2f, cap = StrokeCap.Round))
                    drawPath(path, color = Color.White.copy(alpha = 0.55f), style = Stroke(width = 1.2f, cap = StrokeCap.Round))
                }
            }

            VfxEffectType.VIBRANIUM_SHIELD -> {
                val r = minDim * 0.30f
                drawCircle(primary, radius = r, center = Offset(cx, cy))
                drawCircle(Color(0xFFE2E8F0), radius = r * 0.78f, center = Offset(cx, cy))
                drawCircle(primary, radius = r * 0.58f, center = Offset(cx, cy))
                drawCircle(secondary, radius = r * 0.38f, center = Offset(cx, cy))
                rotate(degrees = angle, pivot = Offset(cx, cy)) {
                    val star = Path().apply {
                        for (pIdx in 0 until 10) {
                            val rad = if (pIdx % 2 == 0) r * 0.31f else r * 0.13f
                            val pa = (pIdx * 36f - 90f) * (PI / 180.0)
                            val px = cx + (cos(pa) * rad).toFloat()
                            val py = cy + (sin(pa) * rad).toFloat()
                            if (pIdx == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(star, color = Color.White)
                }
                drawCircle(
                    color = secondary.copy(alpha = (1f - phase) * 0.8f),
                    radius = r * (1.0f + phase * 0.45f),
                    center = Offset(cx, cy),
                    style = Stroke(width = 3.5f)
                )
            }

            VfxEffectType.INFINITY_DUST_SNAP -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF4C2), primary.copy(alpha = 0.7f), Color.Transparent),
                        center = Offset(cx * 0.78f, cy * 1.12f),
                        radius = minDim * 0.30f * pulse
                    ),
                    radius = minDim * 0.30f * pulse,
                    center = Offset(cx * 0.78f, cy * 1.12f)
                )
                for (i in 0 until 24) {
                    val f = (phase + (i * 0.08f)) % 1f
                    val bx = w * (0.24f + ((i * 19) % 45) / 100f) + f * w * 0.42f
                    val by = h * (0.76f - ((i * 23) % 48) / 100f) - f * h * 0.36f
                    val fade = (1f - f).coerceIn(0f, 1f)
                    val col = when (i % 3) {
                        0 -> primary
                        1 -> secondary
                        else -> Color(0xFFD6B98C)
                    }
                    drawCircle(
                        color = col.copy(alpha = fade * 0.92f),
                        radius = (2.2f + (i % 3) * 1.5f) * fade,
                        center = Offset(bx, by)
                    )
                }
            }

            VfxEffectType.SPEEDFORCE_TRAIL -> {
                for (i in 0 until 7) {
                    val y = h * (0.22f + i * 0.095f)
                    val offset = ((phase * 1.8f + i * 0.19f) % 1f)
                    val x0 = w * (0.05f + offset * 0.25f)
                    val x1 = w * (0.55f + offset * 0.40f)
                    val path = Path().apply {
                        moveTo(x0, y)
                        lineTo((x0 + x1) * 0.45f, y + sin(phase * 25f + i) * 7f)
                        lineTo((x0 + x1) * 0.72f, y - cos(phase * 22f + i) * 6f)
                        lineTo(x1, y)
                    }
                    val c = if (i % 2 == 0) primary else secondary
                    drawPath(path, color = c.copy(alpha = 0.85f), style = Stroke(width = 5f, cap = StrokeCap.Round))
                    drawPath(path, color = Color.White.copy(alpha = 0.92f), style = Stroke(width = 1.8f, cap = StrokeCap.Round))
                }
            }

            VfxEffectType.ENERGY_CLAWS -> {
                rotate(degrees = -16f, pivot = Offset(cx, cy + minDim * 0.18f)) {
                    for (c in -1..1) {
                        val xRoot = cx + c * minDim * 0.10f
                        val xTip = cx + c * minDim * 0.15f + minDim * 0.04f
                        val yRoot = cy + minDim * 0.26f
                        val yTip = cy - minDim * (0.28f - kotlin.math.abs(c) * 0.03f)
                        drawLine(primary.copy(alpha = 0.42f), Offset(xRoot, yRoot), Offset(xTip, yTip), strokeWidth = 11f * pulse, cap = StrokeCap.Round)
                        drawLine(secondary, Offset(xRoot, yRoot), Offset(xTip, yTip), strokeWidth = 5f, cap = StrokeCap.Round)
                        drawLine(Color.White, Offset(xRoot, yRoot), Offset(xTip, yTip), strokeWidth = 2.2f, cap = StrokeCap.Round)
                    }
                }
            }

            VfxEffectType.COSMIC_GAUNTLET -> {
                val r = minDim * 0.28f
                val gemColors = listOf(
                    Color(0xFFB838FF), // Power
                    Color(0xFF2494FF), // Space
                    Color(0xFFFF2947), // Reality
                    Color(0xFFFF8F1A), // Soul
                    Color(0xFF1AF57A), // Time
                    Color(0xFFFFE033)  // Mind
                )
                drawCircle(primary.copy(alpha = 0.75f), radius = r, center = Offset(cx, cy), style = Stroke(width = 3.5f))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, primary.copy(alpha = 0.6f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = r * 0.65f * pulse
                    ),
                    radius = r * 0.65f * pulse,
                    center = Offset(cx, cy)
                )
                gemColors.forEachIndexed { idx, gc ->
                    val a = (idx * 60f + angle) * (PI / 180.0)
                    val gx = cx + (cos(a) * r).toFloat()
                    val gy = cy + (sin(a) * r).toFloat()
                    drawCircle(gc.copy(alpha = 0.45f), radius = 12f * pulse, center = Offset(gx, gy))
                    drawCircle(gc, radius = 6.5f, center = Offset(gx, gy))
                    drawCircle(Color.White, radius = 2.5f, center = Offset(gx, gy))
                }
            }
        }
    }
}
