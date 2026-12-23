package com.momentum.fx.domain

import kotlin.math.abs

enum class VfxCategory(val label: String) {
    ALL("All FX"),
    FIRE("Fire"),
    LIGHTNING("Lightning & Energy"),
    WEAPONS("Sabers & Weapons"),
    MAGIC("Magic & Portals"),
    COSMIC("Cosmic & Sci-Fi"),
    DISASTERS("Disasters"),
    HORROR("Horror & Pranks"),
    ATMOSPHERE("Weather & Glitch"),
    FESTIVALS("Festivals"),
    SUPERHEROES("Superheroes");

    companion object {
        val coreCategories: List<VfxCategory> = entries.filter { it != ALL }
    }
}

enum class VfxEffectType(val shaderId: Int) {
    PALM_FIREBALL(0),
    LIGHTNING_BALL(1),
    LASER_SWORD(2),
    MAGIC_CIRCLE(3),
    HOLD_PLANET(4),
    LASER_EYES(5),
    ENERGY_BLAST(6),
    ARCANE_PORTAL(7),
    NEON_AURA(8),
    CYBER_GLITCH(9),
    CINEMATIC_RAIN(10),
    MAGICAL_SNOW(11),
    // Hollywood Movie FX (Disaster, Sci-Fi, Weapons, Horror & Pranks)
    METEOR_STRIKE(12),
    TORNADO_VORTEX(13),
    EARTHQUAKE_FISSURE(14),
    UFO_ABDUCTION(15),
    ORBITAL_MISSILE(16),
    FLAMETHROWER_JET(17),
    GHOST_APPARITION(18),
    POLTERGEIST_STATIC(19),
    // Next-Gen Superpower & Sci-Fi Engines
    ENERGY_WINGS(20),
    HOLOGRAM_SCAN(21),
    // Worldwide Festival & Celebration Premium Procedural Engines
    FESTIVAL_FIREWORKS(22),
    FLOATING_LANTERNS(23),
    COLOR_POWDER_BURST(24),
    SPARKLER_WAND(25),
    CONFETTI_PETALS(26),
    CRESCENT_STARLIGHT(27),
    WATER_SPLASH_SURGE(28),
    // Iconic Superhero Powers Procedural Engines (Trademark-Safe Archetypes)
    REPULSOR_BEAM(29),
    WEB_SLINGER(30),
    SYMBIOTE_TENDRILS(31),
    VIBRANIUM_SHIELD(32),
    INFINITY_DUST_SNAP(33),
    SPEEDFORCE_TRAIL(34),
    ENERGY_CLAWS(35),
    COSMIC_GAUNTLET(36);

    companion object {
        fun fromShaderId(id: Int): VfxEffectType =
            entries.firstOrNull { it.shaderId == id } ?: PALM_FIREBALL
    }
}

enum class DepthLayerMode(val label: String, val sortOrder: Int) {
    BEHIND_PERSON("Behind You", 0),
    WRAP_AROUND("Wrap Around", 1),
    IN_FRONT("In Front", 2)
}

/**
 * Intuitive Cinema Target / Placement Scopes — lets creators choose EXACTLY where an effect lives:
 *  - HAND_PALM: Focused on open palm/fingers with AI hand tracking + finger-rim bounce light
 *  - FULL_BODY: AI person segmentation ignites the full body silhouette (shoulders, arms, aura)
 *  - BACKGROUND_ONLY: Full-scene inferno/VFX strictly behind you with razor foreground cutout + rim backlight
 *  - WRAP_AROUND: Volumetric depth wrapping flames & embers both behind and in front of your body
 *  - FREE_OBJECT: Drag & pin freely onto any object, floor, table, or sky with surface contact shadow
 */
enum class VfxPlacementScope(
    val shaderId: Int,
    val label: String,
    val shortLabel: String,
    val defaultDepthMode: DepthLayerMode,
    val defaultTrackingMode: TrackingMode
) {
    HAND_PALM(0, "Hand / Palm Only", "✋ Hand", DepthLayerMode.IN_FRONT, TrackingMode.AI_HAND_PALM),
    FULL_BODY(1, "Full Body Aura", "🔥 Full Body", DepthLayerMode.IN_FRONT, TrackingMode.MANUAL_PIN),
    BACKGROUND_ONLY(2, "Background Only", "🌆 Background", DepthLayerMode.BEHIND_PERSON, TrackingMode.MANUAL_PIN),
    WRAP_AROUND(3, "Wrap Around You", "🌪️ Wrap", DepthLayerMode.WRAP_AROUND, TrackingMode.MANUAL_PIN),
    FREE_OBJECT(4, "Free Place / Object", "🎯 Object", DepthLayerMode.IN_FRONT, TrackingMode.MANUAL_PIN);

    val needsPersonMask: Boolean
        get() = this == FULL_BODY || this == BACKGROUND_ONLY || this == WRAP_AROUND
}

enum class TrackingMode(val label: String, val shortLabel: String) {
    MANUAL_PIN("Manual Pin", "Pin"),
    AI_HAND_PALM("AI Palm Track", "Palm"),
    AI_FACE_EYES("AI Eye Track", "Eyes"),
    AI_TWO_HANDS("Two-Hand Bridge", "2-Hand"),
    KEYFRAMED("Keyframe Path", "Keyframes")
}

enum class ColorLutPreset(val shaderId: Int, val label: String) {
    NONE(0, "Original"),
    BLOCKBUSTER(1, "Blockbuster"),
    CYBERPUNK(2, "Cyberpunk"),
    DARK_ARCANE(3, "Dark Arcane"),
    ANIME_HYPER(4, "Anime Hyper"),
    SCI_FI_COLD(5, "Sci-Fi Cold")
}

/**
 * Viral Prank & Cinematic HUD Camera Modes (GPU shader + baked Media3 export overlay!)
 */
enum class CameraHudMode(val shaderId: Int, val label: String, val badge: String) {
    NONE(0, "Clean Cinema", "OFF"),
    BREAKING_NEWS(1, "Movie News Prop", "NEWS"),
    CCTV_SECURITY(2, "CCTV Night Cam", "CCTV"),
    DRONE_THERMAL(3, "Sci-Fi Thermal HUD", "FLIR"),
    ANIME_IMPACT(4, "Anime Impact", "ANIME")
}

/**
 * 1-Tap Voice Changer FX applied cleanly during Media3 export via custom AudioProcessor.
 */
enum class VoiceFxPreset(val label: String, val description: String) {
    ORIGINAL("Original Voice", "Natural unmodified microphone audio"),
    HERO_BASS("Hero Bass", "Deep cinematic superhero voice resonance"),
    CYBER_ROBOT("Cyber Mech", "Metallic robotic ring-modulation"),
    HAUNTED_ECHO("Haunted Ghost", "Eerie spectral cavern echo"),
    RADIO_COMMS("Pilot Radio", "Tactical walkie-talkie band-pass comms")
}

enum class ClipTransition(val label: String) {
    NONE("Cut"),
    FLASH_CUT("Energy Flash"),
    GLITCH_WIPE("Glitch Warp"),
    FIRE_BURST("Inferno Wipe"),
    PORTAL_ZOOM("Portal Zoom")
}

enum class GuideShape {
    PALM_RING,
    SABER_SWING,
    EYE_RETICLE,
    TWO_HAND_ARC,
    FULL_BODY_PORTAL,
    GROUND_DECAL,
    SKY_IMPACT,
    HORROR_CORRIDOR,
    OPEN_FRAME
}

enum class ExportAspectRatio(val label: String, val widthRatio: Int, val heightRatio: Int) {
    VERTICAL_9_16("9:16 Reels / TikTok", 9, 16),
    LANDSCAPE_16_9("16:9 YouTube", 16, 9),
    SQUARE_1_1("1:1 Square", 1, 1)
}

enum class ExportResolution(val label: String, val shortEdgePx: Int) {
    HD_720P("720p HD", 720),
    FULL_HD_1080P("1080p Full HD", 1080),
    ULTRA_HD_4K("4K Ultra HD", 2160)
}

enum class FestivalRegion(val label: String, val shortLabel: String) {
    ALL("All World Festivals", "All"),
    NEAR_YOU("Celebrating Near You", "Near You"),
    SOUTH_ASIA("South Asia", "South Asia"),
    EAST_ASIA("East Asia", "East Asia"),
    SOUTHEAST_ASIA("Southeast Asia", "SE Asia"),
    MENA_CENTRAL_ASIA("Middle East & Central Asia", "MENA"),
    AFRICA("Sub-Saharan Africa", "Africa"),
    EUROPE("Europe", "Europe"),
    NORTH_CENTRAL_AMERICA("North America & Caribbean", "Americas"),
    SOUTH_AMERICA_OCEANIA("South America & Oceania", "LatAm & Pacific"),
    UNIVERSAL("Global & Milestones", "Global")
}

data class FestivalMetadata(
    val festivalName: String,
    val region: FestivalRegion,
    val badgeLabel: String,
    val countryCodes: Set<String> = emptySet(),
    val activeMonths: Set<Int> = emptySet(),
    val startMonthDay: Pair<Int, Int>? = null,
    val endMonthDay: Pair<Int, Int>? = null,
    val isCountryColorDynamic: Boolean = false
)

/**
 * FxGuru-inspired MotionMatch live filming director cue script
 * guiding camera framing, exact stunt reaction timing, and aftermath pan.
 */
data class MotionMatchScript(
    val buildupCue: String,
    val peakActionCue: String,
    val aftermathCue: String,
    val peakAtFraction: Float = 0.45f
)

data class VfxTemplate(
    val id: String,
    val name: String,
    val tagline: String,
    val category: VfxCategory,
    val effectType: VfxEffectType,
    val defaultColorHex: Long,
    val secondaryColorHex: Long,
    val defaultAnchorX: Float = 0.5f,
    val defaultAnchorY: Float = 0.52f,
    val defaultScale: Float = 1.0f,
    val defaultRotationDeg: Float = 0f,
    val defaultIntensity: Float = 0.92f,
    val defaultGlowSpill: Float = 0.55f,
    val defaultCameraShake: Float = 0.18f,
    val defaultDepthMode: DepthLayerMode = DepthLayerMode.IN_FRONT,
    val defaultTrackingMode: TrackingMode = TrackingMode.AI_HAND_PALM,
    val guideShape: GuideShape = GuideShape.PALM_RING,
    val guideInstruction: String,
    val motionMatch: MotionMatchScript = MotionMatchScript(
        buildupCue = "Frame your subject cleanly inside the guide",
        peakActionCue = "ACTION! Trigger your pose or gesture now!",
        aftermathCue = "Hold steady or pan smoothly with the glow"
    ),
    val defaultDurationMs: Long = 10_000L,
    val defaultLoopEffect: Boolean = true,
    val isPro: Boolean = false,
    val canTryFreeWithReward: Boolean = true,
    val isFeatured: Boolean = false,
    val festivalMeta: FestivalMetadata? = null
) {
    fun toInitialLayer(
        layerId: String = "layer_${id}_${System.nanoTime()}",
        startTimeMs: Long = 0L,
        endTimeMs: Long = defaultDurationMs
    ): VfxLayer = VfxLayer(
        id = layerId,
        templateId = id,
        name = name,
        effectType = effectType,
        startTimeMs = startTimeMs,
        endTimeMs = maxOf(startTimeMs + 500L, endTimeMs),
        anchorX = defaultAnchorX,
        anchorY = defaultAnchorY,
        scale = defaultScale,
        rotationDeg = defaultRotationDeg,
        intensity = defaultIntensity,
        colorHex = defaultColorHex,
        secondaryColorHex = secondaryColorHex,
        glowSpill = defaultGlowSpill,
        cameraShake = defaultCameraShake,
        depthMode = defaultDepthMode,
        trackingMode = defaultTrackingMode,
        placementScope = when {
            defaultDepthMode == DepthLayerMode.BEHIND_PERSON -> VfxPlacementScope.BACKGROUND_ONLY
            defaultDepthMode == DepthLayerMode.WRAP_AROUND -> VfxPlacementScope.WRAP_AROUND
            defaultTrackingMode == TrackingMode.AI_HAND_PALM || defaultTrackingMode == TrackingMode.AI_TWO_HANDS ->
                VfxPlacementScope.HAND_PALM
            else -> VfxPlacementScope.FREE_OBJECT
        },
        loopEffect = defaultLoopEffect
    )
}

data class StoryboardShot(
    val stepNumber: Int,
    val title: String,
    val instruction: String,
    val templateId: String,
    val suggestedDurationSec: Int
)

data class StoryboardTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentColorHex: Long,
    val totalDurationLabel: String,
    val shots: List<StoryboardShot>
)

data class ColorSwatch(
    val name: String,
    val hex: Long
)

data class CommunityFxIdea(
    val id: String,
    val title: String,
    val genre: String,
    val votes: Int,
    val userVoted: Boolean = false
)

fun hexToRgbFloats(argbHex: Long): FloatArray {
    val r = ((argbHex shr 16) and 0xFF) / 255f
    val g = ((argbHex shr 8) and 0xFF) / 255f
    val b = (argbHex and 0xFF) / 255f
    return floatArrayOf(r, g, b)
}

fun smoothStepFraction(t: Float): Float {
    val clamped = t.coerceIn(0f, 1f)
    return clamped * clamped * (3f - 2f * clamped)
}

fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

fun lerpAngleDeg(fromDeg: Float, toDeg: Float, t: Float): Float {
    var delta = (toDeg - fromDeg) % 360f
    if (abs(delta) > 180f) {
        delta += if (delta > 0f) -360f else 360f
    }
    return fromDeg + delta * t
}
