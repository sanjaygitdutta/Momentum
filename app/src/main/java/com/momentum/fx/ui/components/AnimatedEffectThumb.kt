package com.momentum.fx.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.momentum.fx.R
import com.momentum.fx.domain.VfxCategory
import com.momentum.fx.domain.VfxEffectType
import com.momentum.fx.domain.VfxTemplate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Resolves the best matching photorealistic Hollywood VFX card poster drawable for any of the 203 templates.
 */
@DrawableRes
fun posterDrawableForTemplate(template: VfxTemplate): Int = when (template.effectType) {
    VfxEffectType.PALM_FIREBALL,
    VfxEffectType.FLAMETHROWER_JET -> R.drawable.card_vfx_fire

    VfxEffectType.LIGHTNING_BALL,
    VfxEffectType.LASER_EYES,
    VfxEffectType.ENERGY_BLAST,
    VfxEffectType.SPEEDFORCE_TRAIL -> R.drawable.card_vfx_lightning

    VfxEffectType.LASER_SWORD,
    VfxEffectType.ENERGY_CLAWS -> R.drawable.card_vfx_weapons

    VfxEffectType.MAGIC_CIRCLE,
    VfxEffectType.ARCANE_PORTAL,
    VfxEffectType.ENERGY_WINGS -> R.drawable.card_vfx_magic

    VfxEffectType.HOLD_PLANET,
    VfxEffectType.UFO_ABDUCTION,
    VfxEffectType.HOLOGRAM_SCAN,
    VfxEffectType.CRESCENT_STARLIGHT -> R.drawable.card_vfx_cosmic

    VfxEffectType.METEOR_STRIKE,
    VfxEffectType.TORNADO_VORTEX,
    VfxEffectType.EARTHQUAKE_FISSURE,
    VfxEffectType.ORBITAL_MISSILE -> R.drawable.card_vfx_disasters

    VfxEffectType.GHOST_APPARITION,
    VfxEffectType.POLTERGEIST_STATIC,
    VfxEffectType.SYMBIOTE_TENDRILS -> R.drawable.card_vfx_horror

    VfxEffectType.REPULSOR_BEAM,
    VfxEffectType.WEB_SLINGER,
    VfxEffectType.VIBRANIUM_SHIELD,
    VfxEffectType.INFINITY_DUST_SNAP,
    VfxEffectType.COSMIC_GAUNTLET -> R.drawable.card_vfx_superheroes

    VfxEffectType.FESTIVAL_FIREWORKS,
    VfxEffectType.FLOATING_LANTERNS,
    VfxEffectType.COLOR_POWDER_BURST,
    VfxEffectType.SPARKLER_WAND,
    VfxEffectType.CONFETTI_PETALS,
    VfxEffectType.WATER_SPLASH_SURGE -> R.drawable.card_vfx_festivals

    VfxEffectType.NEON_AURA,
    VfxEffectType.CYBER_GLITCH,
    VfxEffectType.CINEMATIC_RAIN,
    VfxEffectType.MAGICAL_SNOW -> when (template.category) {
        VfxCategory.FESTIVALS -> R.drawable.card_vfx_festivals
        VfxCategory.SUPERHEROES -> R.drawable.card_vfx_superheroes
        else -> R.drawable.card_vfx_atmosphere
    }
}

/**
 * Photorealistic Hollywood VFX Poster Card Renderer:
 * Combines real studio VFX photography + bespoke per-effect color grading wash +
 * subtle 60fps floating sparks & anamorphic lens shimmer (zero crude 2D geometric shapes!).
 */
@Composable
fun AnimatedEffectThumb(
    template: VfxTemplate,
    modifier: Modifier = Modifier
) {
    val posterRes = remember(template.id, template.effectType, template.category) {
        posterDrawableForTemplate(template)
    }
    val phaseOffset = remember(template.id) {
        ((template.id.hashCode() and 0x7FFF) % 100) / 100f
    }
    val transition = rememberInfiniteTransition(label = "cinema_thumb_${template.id}")
    val rawPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spark_phase"
    )
    val phase = (rawPhase + phaseOffset) % 1f

    val primary = Color(template.defaultColorHex)
    val secondary = Color(template.secondaryColorHex)

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Real Photorealistic Hollywood VFX Poster Base (subtly color-harmonized per variant!)
        Image(
            painter = painterResource(id = posterRes),
            contentDescription = template.name,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            colorFilter = ColorFilter.tint(primary.copy(alpha = 0.14f), BlendMode.SrcAtop),
            modifier = Modifier.fillMaxSize()
        )

        // 2. Per-Effect Atmospheric Cinema Color Grade Wash (distinguishes color variants cleanly!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.24f),
                            secondary.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
        )

        // 3. Whisper-Subtle 60fps Live Floating Embers & Specular Cinema Shimmer
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w < 2f || h < 2f) return@Canvas
            val pulse = 0.78f + 0.22f * sin(phase * 2f * PI.toFloat())

            // Soft corner optical bloom pulsing gently in effect's signature accent
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.28f * pulse), Color.Transparent),
                    center = Offset(w * 0.78f, h * 0.22f),
                    radius = minOf(w, h) * 0.56f
                ),
                radius = minOf(w, h) * 0.56f,
                center = Offset(w * 0.78f, h * 0.22f)
            )

            // 9 delicate drifting glowing sparks / bokeh motes
            for (i in 0 until 9) {
                val seedX = (((i * 37 + (template.id.hashCode() and 0x3F)) % 88) / 100f + 0.06f)
                val driftY = 0.92f - ((phase * (0.65f + (i % 3) * 0.22f) + i * 0.17f) % 0.96f)
                val swayX = sin((phase * 2f * PI + i * 1.4).toDouble()).toFloat() * 0.03f
                val px = (seedX + swayX).coerceIn(0.04f, 0.96f) * w
                val py = driftY * h
                val alpha = (sin(driftY.coerceIn(0f, 1f) * PI).toFloat() * 0.75f).coerceIn(0f, 0.8f)
                val col = if (i % 3 == 0) Color.White else if (i % 2 == 0) primary else secondary
                val r = (1.6f + (i % 3) * 1.1f) * density

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(col.copy(alpha = alpha), Color.Transparent),
                        center = Offset(px, py),
                        radius = r * 3.0f
                    ),
                    radius = r * 3.0f,
                    center = Offset(px, py)
                )
                drawCircle(
                    color = Color.White.copy(alpha = alpha * 0.85f),
                    radius = r * 0.42f,
                    center = Offset(px, py)
                )
            }

            // Subtle sweeping diagonal specular sheen (gives a "live video card" polish)
            val sheenX = (cos(phase * 2f * PI.toFloat()) * 0.5f + 0.5f) * w
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.09f), Color.Transparent),
                    center = Offset(sheenX, h * 0.18f),
                    radius = w * 0.45f
                ),
                radius = w * 0.45f,
                center = Offset(sheenX, h * 0.18f)
            )
        }
    }
}
