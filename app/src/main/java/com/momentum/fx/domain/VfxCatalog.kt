package com.momentum.fx.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

interface VfxCatalogRepository {
    val templates: List<VfxTemplate>
    val storyboards: List<StoryboardTemplate>
    val colorSwatches: List<ColorSwatch>
    val communityIdeas: List<CommunityFxIdea>

    fun getByCategory(category: VfxCategory): List<VfxTemplate>
    fun searchTemplates(query: String, category: VfxCategory = VfxCategory.ALL, freeOnly: Boolean = false): List<VfxTemplate>
    fun findById(id: String): VfxTemplate?
    fun getDailyFreeEffect(dayOfYear: Int = LocalDate.now().dayOfYear, year: Int = LocalDate.now().year): VfxTemplate
}

object VfxCatalog : VfxCatalogRepository {

    internal fun defaultMotionMatchFor(type: VfxEffectType): MotionMatchScript = when (type) {
        VfxEffectType.PALM_FIREBALL -> MotionMatchScript(
            buildupCue = "Raise your open palm into the glowing ring",
            peakActionCue = "FLARE UP! Thrust palm forward toward the lens!",
            aftermathCue = "Close your fist slowly to extinguish the embers"
        )
        VfxEffectType.LIGHTNING_BALL -> MotionMatchScript(
            buildupCue = "Hold both palms facing each other to charge voltage",
            peakActionCue = "STRIKE! Whip both hands forward to unleash thunder!",
            aftermathCue = "Hold heroic stance as electric sparks fade"
        )
        VfxEffectType.LASER_SWORD -> MotionMatchScript(
            buildupCue = "Hold hilt pose low by your hip",
            peakActionCue = "IGNITE & SLASH! Sweep diagonally across frame!",
            aftermathCue = "Lock battle stance as the plasma blade hums"
        )
        VfxEffectType.MAGIC_CIRCLE -> MotionMatchScript(
            buildupCue = "Trace a circle in mid-air with your hand",
            peakActionCue = "SHIELD UP! Push palm forward to expand the mandala!",
            aftermathCue = "Twist wrist slowly as mystic sparks orbit"
        )
        VfxEffectType.HOLD_PLANET -> MotionMatchScript(
            buildupCue = "Hold your flat palm beneath the center guide",
            peakActionCue = "LEVITATE! Lift your hand slowly as the world spins!",
            aftermathCue = "Tilt your wrist gently to admire the atmosphere halo"
        )
        VfxEffectType.LASER_EYES -> MotionMatchScript(
            buildupCue = "Align eyes with the twin reticles & narrow gaze",
            peakActionCue = "FIRE BEAMS! Stare intensely straight into the lens!",
            aftermathCue = "Slowly turn your head to sweep the glowing beams"
        )
        VfxEffectType.ENERGY_BLAST -> MotionMatchScript(
            buildupCue = "Pull both hands back to your side to charge up",
            peakActionCue = "UNLEASH!! Thrust both palms toward the camera!",
            aftermathCue = "Hold power stance as the shockwave ripples out"
        )
        VfxEffectType.ARCANE_PORTAL -> MotionMatchScript(
            buildupCue = "Stand centered or spin your wrist to conjure the rift",
            peakActionCue = "STEP THROUGH! Walk boldly forward out of the portal!",
            aftermathCue = "Look back over your shoulder as sparks close behind you"
        )
        VfxEffectType.NEON_AURA -> MotionMatchScript(
            buildupCue = "Clench both fists and lower into a power stance",
            peakActionCue = "POWER UP!! Throw arms wide as your aura ignites!",
            aftermathCue = "Move fast so glowing neon contours trail your body"
        )
        VfxEffectType.CYBER_GLITCH -> MotionMatchScript(
            buildupCue = "Stand still and prepare your teleport cue",
            peakActionCue = "SNAP & WARP! Snap fingers right on the glitch pulse!",
            aftermathCue = "Freeze dramatically as scanlines stabilize"
        )
        VfxEffectType.CINEMATIC_RAIN -> MotionMatchScript(
            buildupCue = "Look up slowly into the darkening storm sky",
            peakActionCue = "THUNDER FLASH! Turn dramatically toward the lens!",
            aftermathCue = "Hold moody movie pose in the downpour"
        )
        VfxEffectType.MAGICAL_SNOW -> MotionMatchScript(
            buildupCue = "Reach one hand upward toward the falling particles",
            peakActionCue = "CATCH THE MAGIC! Move slowly for cinematic bokeh!",
            aftermathCue = "Pan smoothly as glowing crystals drift down"
        )
        VfxEffectType.METEOR_STRIKE -> MotionMatchScript(
            buildupCue = "Point up toward the sky & look alarmed as it streaks in",
            peakActionCue = "IMPACT!! Drop down & cover your head as ground shakes!",
            aftermathCue = "Slowly look back at the glowing crater embers",
            peakAtFraction = 0.42f
        )
        VfxEffectType.TORNADO_VORTEX -> MotionMatchScript(
            buildupCue = "Film an outdoor street or yard with steady framing",
            peakActionCue = "TWISTER TOUCHDOWN! Back away quickly & look over shoulder!",
            aftermathCue = "Keep moving as storm debris swirls behind you"
        )
        VfxEffectType.EARTHQUAKE_FISSURE -> MotionMatchScript(
            buildupCue = "Film a floor or street at a 45° downward angle",
            peakActionCue = "QUAKE!! Stumble backward as the lava fissure tears open!",
            aftermathCue = "Look down nervously at the glowing magma crack"
        )
        VfxEffectType.UFO_ABDUCTION -> MotionMatchScript(
            buildupCue = "Frame your friend calmly standing in the target cone",
            peakActionCue = "BEAM ACTIVE! Have them look up & reach for the sky!",
            aftermathCue = "Pan upward as the saucer hovers overhead"
        )
        VfxEffectType.ORBITAL_MISSILE -> MotionMatchScript(
            buildupCue = "Hold steady while orbital target reticle locks on",
            peakActionCue = "DETONATION!! Shield your eyes & duck from the blast wave!",
            aftermathCue = "Slowly peek back at the glowing shockwave aftermath",
            peakAtFraction = 0.48f
        )
        VfxEffectType.FLAMETHROWER_JET -> MotionMatchScript(
            buildupCue = "Hold two-handed blaster stance on the left side",
            peakActionCue = "FIRE! Brace against recoil and sweep across target!",
            aftermathCue = "Release trigger as lingering heat glows"
        )
        VfxEffectType.GHOST_APPARITION -> MotionMatchScript(
            buildupCue = "Slowly creep down a dark hallway or doorway",
            peakActionCue = "GHOST APPEARS! Gasp & jerk camera back in fear!",
            aftermathCue = "Hold shaky breath as the phantom flickers away"
        )
        VfxEffectType.POLTERGEIST_STATIC -> MotionMatchScript(
            buildupCue = "Whisper nervously while panning slowly across a room",
            peakActionCue = "POWER OUTAGE! Whip camera around on the static surge!",
            aftermathCue = "Freeze in dread as paranormal interference flickers"
        )
        VfxEffectType.ENERGY_WINGS -> MotionMatchScript(
            buildupCue = "Stand centered with arms tucked close to your chest",
            peakActionCue = "SPREAD WINGS!! Throw arms wide as wings burst open behind you!",
            aftermathCue = "Step forward heroically as glowing feathers pulse"
        )
        VfxEffectType.HOLOGRAM_SCAN -> MotionMatchScript(
            buildupCue = "Raise your wrist or open palm toward the center frame",
            peakActionCue = "SCAN ACTIVE! Pinch & swipe mid-air to rotate the hologram!",
            aftermathCue = "Inspect the floating sci-fi grid before closing palm"
        )
        VfxEffectType.FESTIVAL_FIREWORKS -> MotionMatchScript(
            buildupCue = "Frame yourself with open night sky or ceiling above",
            peakActionCue = "CELEBRATE!! Raise both arms as aerial fireworks burst!",
            aftermathCue = "Smile and pan smoothly as glowing willow sparks drift down"
        )
        VfxEffectType.FLOATING_LANTERNS -> MotionMatchScript(
            buildupCue = "Hold hands softly together as if releasing a glowing lantern",
            peakActionCue = "MAKE A WISH! Lift palms upward as lanterns ascend!",
            aftermathCue = "Gaze upward in wonder as warm lights fill the sky"
        )
        VfxEffectType.COLOR_POWDER_BURST -> MotionMatchScript(
            buildupCue = "Pull both hands back ready to toss festive color powder",
            peakActionCue = "SPLASH!! Throw palms toward the lens as colors explode!",
            aftermathCue = "Spin and laugh inside the swirling vibrant pigment cloud"
        )
        VfxEffectType.SPARKLER_WAND -> MotionMatchScript(
            buildupCue = "Hold your hand up like gripping a bright festive sparkler",
            peakActionCue = "DRAW LIGHT! Wave slowly in arcs to paint golden trails!",
            aftermathCue = "Hold a beaming pose as sparkling embers shimmer"
        )
        VfxEffectType.CONFETTI_PETALS -> MotionMatchScript(
            buildupCue = "Step centered into the frame and get ready to celebrate",
            peakActionCue = "THROW UP HANDS!! Catch the fluttering confetti & petals!",
            aftermathCue = "Move in slow-motion as shimmering petals drift past the lens"
        )
        VfxEffectType.CRESCENT_STARLIGHT -> MotionMatchScript(
            buildupCue = "Frame your portrait slightly lower so the moon & stars shine above",
            peakActionCue = "MUBARAK & PEACE! Offer a warm festive greeting to camera!",
            aftermathCue = "Hold a serene smile beneath the shimmering celestial glow"
        )
        VfxEffectType.WATER_SPLASH_SURGE -> MotionMatchScript(
            buildupCue = "Lean back playfully ready for a cooling Songkran splash",
            peakActionCue = "SPLASH!! Toss hands outward as crystal rainbow water bursts!",
            aftermathCue = "Shake hair and laugh as glistening droplets catch the sun"
        )
        VfxEffectType.REPULSOR_BEAM -> MotionMatchScript(
            buildupCue = "Extend your open palm straight at the lens to charge the reactor",
            peakActionCue = "FIRE REPULSOR!! Recoil your arm back on the plasma blast!",
            aftermathCue = "Lower arm slowly with a cool armored-hero gaze"
        )
        VfxEffectType.WEB_SLINGER -> MotionMatchScript(
            buildupCue = "Raise your wrist in iconic two-finger web-shooter pose",
            peakActionCue = "THWIP!! Snap wrist forward & yank back like pulling a target!",
            aftermathCue = "Drop into a low agile crouch looking at the lens"
        )
        VfxEffectType.SYMBIOTE_TENDRILS -> MotionMatchScript(
            buildupCue = "Tilt head down ominously as dark tendrils creep from the edges",
            peakActionCue = "UNLEASH SYMBIOTE!! Snap head up & bare a fierce hero/villain glare!",
            aftermathCue = "Flex shoulders slowly as glossy alien tentacles writhe around you"
        )
        VfxEffectType.VIBRANIUM_SHIELD -> MotionMatchScript(
            buildupCue = "Raise your forearm defensively in front of your chest",
            peakActionCue = "BRACE FOR IMPACT!! Lean into the spinning shield shockwave!",
            aftermathCue = "Swing your arm wide as if hurling the shield across frame"
        )
        VfxEffectType.INFINITY_DUST_SNAP -> MotionMatchScript(
            buildupCue = "Raise thumb and middle finger into frame — pause for dramatic tension",
            peakActionCue = "SNAP!! Snap your fingers sharply right on the golden cosmic flash!",
            aftermathCue = "Watch in awe as the scene dissolves into wind-blown cosmic dust"
        )
        VfxEffectType.SPEEDFORCE_TRAIL -> MotionMatchScript(
            buildupCue = "Drop into a sprinter's starting stance as electric sparks build",
            peakActionCue = "MACH RUN!! Pump arms fast or dash sideways out of frame!",
            aftermathCue = "Freeze abruptly in a triumphant speedster pose as bolts fade"
        )
        VfxEffectType.ENERGY_CLAWS -> MotionMatchScript(
            buildupCue = "Clench your fist low by your waist with fierce intensity",
            peakActionCue = "SNIKT!! Thrust knuckles up & slash diagonally across the lens!",
            aftermathCue = "Hold combat stance admiring the gleaming triple claws"
        )
        VfxEffectType.COSMIC_GAUNTLET -> MotionMatchScript(
            buildupCue = "Hold your closed fist centered as all 6 cosmic gems orbit in",
            peakActionCue = "COSMIC SURGE!! Clench tight as golden power veins ignite!",
            aftermathCue = "Raise your fist victoriously beneath the prismatic glow"
        )
    }

    internal fun defaultGuideInstructionFor(type: VfxEffectType): String = when (type) {
        VfxEffectType.PALM_FIREBALL -> "Hold your open palm inside the glowing ring to ignite"
        VfxEffectType.LIGHTNING_BALL -> "Cup both hands near the arc — pull apart to throw thunder"
        VfxEffectType.LASER_SWORD -> "Grip the hilt guide and swing smoothly across the frame"
        VfxEffectType.MAGIC_CIRCLE -> "Raise your palm forward and rotate your wrist to spin runes"
        VfxEffectType.HOLD_PLANET -> "Hold your hand flat just beneath the floating sphere"
        VfxEffectType.LASER_EYES -> "Align your eyes with the twin reticles and lock gaze on lens"
        VfxEffectType.ENERGY_BLAST -> "Charge at your side, then thrust both palms toward camera"
        VfxEffectType.ARCANE_PORTAL -> "Stand centered or step forward through the spinning ring"
        VfxEffectType.NEON_AURA -> "Move freely — glowing neon edges trace your silhouette"
        VfxEffectType.CYBER_GLITCH -> "Snap your fingers to sell the teleport warp moment"
        VfxEffectType.CINEMATIC_RAIN -> "Works great outdoors or indoors — pair with Tornado or Thunder!"
        VfxEffectType.MAGICAL_SNOW -> "Slow-motion camera movements look magical with drifting particles"
        VfxEffectType.METEOR_STRIKE -> "Place ground target decal where the meteor should crash"
        VfxEffectType.TORNADO_VORTEX -> "Aim at an open street or yard — the funnel touches down on the X"
        VfxEffectType.EARTHQUAKE_FISSURE -> "Point camera downward at a floor or road so the rift splits it open"
        VfxEffectType.UFO_ABDUCTION -> "Position the saucer above a friend or car to beam them up!"
        VfxEffectType.ORBITAL_MISSILE -> "Lock the orbital target onto a building, car, or open lot"
        VfxEffectType.FLAMETHROWER_JET -> "Aim from the left nozzle point and sweep the stream across frame"
        VfxEffectType.GHOST_APPARITION -> "Film a dim doorway or hallway — perfect for spooky pranks!"
        VfxEffectType.POLTERGEIST_STATIC -> "Turn lights low for realistic found-footage paranormal horror"
        VfxEffectType.ENERGY_WINGS -> "Stand centered and spread your arms to unleash glowing wings behind you"
        VfxEffectType.HOLOGRAM_SCAN -> "Hold your palm or wrist up to project the rotating 3D hologram"
        VfxEffectType.FESTIVAL_FIREWORKS -> "Drag the burst point into the sky above you — works day or night!"
        VfxEffectType.FLOATING_LANTERNS -> "Hold your hands up like releasing a sky lantern for a magical wish moment"
        VfxEffectType.COLOR_POWDER_BURST -> "Toss both hands forward right on the beat for an explosive color splash!"
        VfxEffectType.SPARKLER_WAND -> "Wave your hand gently — golden magnesium trails follow your motion"
        VfxEffectType.CONFETTI_PETALS -> "Great for reels, greetings & slow-mo dances — zero cleanup required!"
        VfxEffectType.CRESCENT_STARLIGHT -> "Position the glowing crescent & starlight above your head for festive portraits"
        VfxEffectType.WATER_SPLASH_SURGE -> "Thrust palms outward for an instant refreshing crystal water explosion!"
        VfxEffectType.REPULSOR_BEAM -> "Hold open palm flat toward camera to charge the glowing reactor core"
        VfxEffectType.WEB_SLINGER -> "Point your wrist at the lens and flick two fingers for an instant THWIP!"
        VfxEffectType.SYMBIOTE_TENDRILS -> "Center yourself — glossy alien tendrils automatically creep inward around you!"
        VfxEffectType.VIBRANIUM_SHIELD -> "Position the spinning shield over your forearm for epic hero blocks!"
        VfxEffectType.INFINITY_DUST_SNAP -> "Snap your fingers right at the start of the clip to sell the dust vanish!"
        VfxEffectType.SPEEDFORCE_TRAIL -> "Hit a sprinter pose and dash across frame for authentic Mach-speed trails!"
        VfxEffectType.ENERGY_CLAWS -> "Align the claw base with your knuckles and slash boldly across frame!"
        VfxEffectType.COSMIC_GAUNTLET -> "Raise your clenched fist into the ring as all 6 prism gems lock in!"
    }

    private fun fx(
        id: String,
        name: String,
        tagline: String,
        category: VfxCategory,
        type: VfxEffectType,
        c1: Long,
        c2: Long,
        pro: Boolean,
        scale: Float = 1.08f,
        rot: Float = 0f,
        anchorX: Float = 0.5f,
        anchorY: Float = 0.52f,
        glow: Float = 0.68f,
        shake: Float = 0.18f,
        depth: DepthLayerMode = DepthLayerMode.IN_FRONT,
        track: TrackingMode = TrackingMode.AI_HAND_PALM,
        guide: GuideShape = GuideShape.PALM_RING,
        instruction: String = defaultGuideInstructionFor(type),
        motionMatch: MotionMatchScript = defaultMotionMatchFor(type),
        durationMs: Long = 10_000L,
        featured: Boolean = false
    ): VfxTemplate = VfxTemplate(
        id = id,
        name = name,
        tagline = tagline,
        category = category,
        effectType = type,
        defaultColorHex = c1,
        secondaryColorHex = c2,
        defaultAnchorX = anchorX,
        defaultAnchorY = anchorY,
        defaultScale = scale,
        defaultRotationDeg = rot,
        defaultGlowSpill = glow,
        defaultCameraShake = shake,
        defaultDepthMode = depth,
        defaultTrackingMode = track,
        guideShape = guide,
        guideInstruction = instruction,
        motionMatch = motionMatch,
        defaultDurationMs = durationMs,
        isPro = pro,
        canTryFreeWithReward = true,
        isFeatured = featured
    )

    // =========================================================================
    // 1. FIRE & PLASMA (14 Effects — 5 Free, 9 Pro)
    // =========================================================================
    private val fireEffects = listOf(
        fx("palm_fireball", "Inferno Palm", "Summon blazing orange fire & rising embers right in your palm", VfxCategory.FIRE, VfxEffectType.PALM_FIREBALL, 0xFFFF6A1A, 0xFFFFD056, pro = false, featured = true, instruction = "Hold your open palm inside the glowing ring to ignite"),
        fx("blue_dragon_flame", "Blue Dragon Flame", "Ultra-hot cobalt azure fire roaring from your hand", VfxCategory.FIRE, VfxEffectType.PALM_FIREBALL, 0xFF1E90FF, 0xFF80F8FF, pro = false, glow = 0.80f),
        fx("emerald_wildfire", "Emerald Wildfire", "Mystic toxic-green dragonfire with bright lime sparks", VfxCategory.FIRE, VfxEffectType.PALM_FIREBALL, 0xFF1EFF7A, 0xFFB8FF5C, pro = false),
        fx("phoenix_fire_wings", "Phoenix Flame Wings", "Blazing molten wings erupting majestically behind your back", VfxCategory.FIRE, VfxEffectType.ENERGY_WINGS, 0xFFFF5E1A, 0xFFFFD84D, pro = false, scale = 1.35f, anchorY = 0.48f, depth = DepthLayerMode.BEHIND_PERSON, guide = GuideShape.FULL_BODY_PORTAL, instruction = "Stand centered and spread your arms to unleash phoenix wings"),
        fx("crimson_hellfire", "Crimson Hellfire", "Deep ruby demonic flames crackling with intense heat", VfxCategory.FIRE, VfxEffectType.PALM_FIREBALL, 0xFFFF1744, 0xFFFF7043, pro = false, shake = 0.24f),
        fx("amethyst_soul_fire", "Amethyst Soul Fire", "Arcane purple spirit flame dancing above your fingers", VfxCategory.FIRE, VfxEffectType.PALM_FIREBALL, 0xFFB845FF, 0xFFFF7AF5, pro = true),
        fx("solar_flare_orb", "White-Hot Solar Flare", "Blinding golden starfire radiating massive solar spill light", VfxCategory.FIRE, VfxEffectType.PALM_FIREBALL, 0xFFFFBE2E, 0xFFFFFFFF, pro = true, scale = 1.2f, glow = 0.90f),
        fx("frostfire_nova", "Frostfire Nova", "Dual-element icy cyan & volcanic orange plasma blaze", VfxCategory.FIRE, VfxEffectType.PALM_FIREBALL, 0xFF00E5FF, 0xFFFF6E24, pro = true, scale = 1.15f),
        fx("volcanic_magma_palm", "Volcanic Magma Palm", "Dense molten ember core pulsing with seismic camera shake", VfxCategory.FIRE, VfxEffectType.PALM_FIREBALL, 0xFFE63900, 0xFFFFB703, pro = true, shake = 0.34f),
        fx("blazing_fire_crown", "Blazing Fire Crown", "Flaming halo hovering dramatically above your head", VfxCategory.FIRE, VfxEffectType.PALM_FIREBALL, 0xFFFF7B00, 0xFFFFEA61, pro = true, anchorY = 0.24f, scale = 0.9f, track = TrackingMode.AI_FACE_EYES),
        fx("shadow_cursed_flame", "Cursed Shadow Flame", "Dark indigo spectral fire with haunting violet sparks", VfxCategory.FIRE, VfxEffectType.PALM_FIREBALL, 0xFF5A189A, 0xFF9D4EDD, pro = true),
        fx("inferno_shock_blast", "Inferno Fire Nova", "Expanding fiery shockwave erupting outward from your hands", VfxCategory.FIRE, VfxEffectType.ENERGY_BLAST, 0xFFFF5400, 0xFFFFE169, pro = true, scale = 1.25f, shake = 0.42f, track = TrackingMode.AI_TWO_HANDS, guide = GuideShape.TWO_HAND_ARC),
        fx("rose_plasma_flame", "Rose Gold Plasma", "Luminous magenta-gold stylized anime flame orb", VfxCategory.FIRE, VfxEffectType.PALM_FIREBALL, 0xFFFF2E93, 0xFFFFD166, pro = true),
        fx("ember_ring_halo", "Ring of Fire", "Spinning flaming halo encircling your silhouette", VfxCategory.FIRE, VfxEffectType.ARCANE_PORTAL, 0xFFFF5500, 0xFFFFCC33, pro = true, scale = 1.32f, depth = DepthLayerMode.BEHIND_PERSON, guide = GuideShape.FULL_BODY_PORTAL)
    )

    // =========================================================================
    // 2. LIGHTNING & ENERGY (14 Effects — 5 Free, 9 Pro)
    // =========================================================================
    private val lightningEffects = listOf(
        fx("lightning_ball", "Thunder Surge", "Crackling high-voltage plasma orb with live branching bolts", VfxCategory.LIGHTNING, VfxEffectType.LIGHTNING_BALL, 0xFF38E8FF, 0xFF8B5CFF, pro = false, featured = true, scale = 1.12f, shake = 0.28f, track = TrackingMode.AI_TWO_HANDS, guide = GuideShape.TWO_HAND_ARC, instruction = "Cup both hands near the arc — pull apart to throw thunder"),
        fx("laser_eyes", "Hyper Laser Eyes", "Twin superhero plasma beams firing directly from your eyes", VfxCategory.LIGHTNING, VfxEffectType.LASER_EYES, 0xFFFF1E4B, 0xFFFF9E44, pro = false, featured = true, anchorY = 0.36f, glow = 0.82f, shake = 0.32f, track = TrackingMode.AI_FACE_EYES, guide = GuideShape.EYE_RETICLE, instruction = "Align your eyes with the twin reticles and lock gaze on lens"),
        fx("zeus_golden_bolt", "Zeus Golden Thunder", "Divine gold lightning sphere surging with royal sparks", VfxCategory.LIGHTNING, VfxEffectType.LIGHTNING_BALL, 0xFFFFCA28, 0xFFFFFFFF, pro = false, shake = 0.32f),
        fx("sith_crimson_lightning", "Sith Force Lightning", "Aggressive scarlet high-voltage bolts snapping wildly", VfxCategory.LIGHTNING, VfxEffectType.LIGHTNING_BALL, 0xFFFF1744, 0xFFFF8A80, pro = false, shake = 0.34f),
        fx("storm_god_eyes", "Storm God Eyes", "Electric cyan thunder beams blazing from both eyes", VfxCategory.LIGHTNING, VfxEffectType.LASER_EYES, 0xFF00E5FF, 0xFFE0F7FA, pro = false, anchorY = 0.36f, track = TrackingMode.AI_FACE_EYES, guide = GuideShape.EYE_RETICLE),
        fx("energy_blast", "Supernova Blast", "Shockwave energy beam with UV refraction & impact shake", VfxCategory.LIGHTNING, VfxEffectType.ENERGY_BLAST, 0xFF4F8BFF, 0xFF80F8FF, pro = true, scale = 1.22f, glow = 0.85f, shake = 0.45f, track = TrackingMode.AI_TWO_HANDS, guide = GuideShape.TWO_HAND_ARC),
        fx("kamehameha_wave", "Hyper Chi Wave", "Legendary anime blue energy surge charging between palms", VfxCategory.LIGHTNING, VfxEffectType.ENERGY_BLAST, 0xFF00B4FF, 0xFFFFFFFF, pro = true, scale = 1.28f, shake = 0.48f, track = TrackingMode.AI_TWO_HANDS, guide = GuideShape.TWO_HAND_ARC),
        fx("emerald_eye_beams", "Emerald Krypton Eyes", "Piercing radioactive green ocular laser beams", VfxCategory.LIGHTNING, VfxEffectType.LASER_EYES, 0xFF00FF85, 0xFFB9FBC0, pro = true, anchorY = 0.36f, track = TrackingMode.AI_FACE_EYES, guide = GuideShape.EYE_RETICLE),
        fx("omega_violet_blast", "Omega Violet Pulse", "Dark-matter purple shockwave warping the space around you", VfxCategory.LIGHTNING, VfxEffectType.ENERGY_BLAST, 0xFFA239FF, 0xFFFF5CE1, pro = true, scale = 1.25f, shake = 0.44f),
        fx("tesla_coil_arc", "Tesla Arc Surge", "Rapid white-violet laboratory lightning sphere", VfxCategory.LIGHTNING, VfxEffectType.LIGHTNING_BALL, 0xFF9C6BFF, 0xFF38E8FF, pro = true, shake = 0.30f),
        fx("golden_eye_beams", "Solar God Vision", "Radiant golden beams streaming from glowing eyes", VfxCategory.LIGHTNING, VfxEffectType.LASER_EYES, 0xFFFFD600, 0xFFFFFFFF, pro = true, anchorY = 0.36f, track = TrackingMode.AI_FACE_EYES, guide = GuideShape.EYE_RETICLE),
        fx("acid_volt_orb", "Bio-Electric Surge", "Neon venom-green lightning plasma sparking rapidly", VfxCategory.LIGHTNING, VfxEffectType.LIGHTNING_BALL, 0xFF39FF14, 0xFFCCFF00, pro = true),
        fx("crimson_nova_wave", "Crimson Nova Shock", "Explosive red anime blast wave with heavy screen rattle", VfxCategory.LIGHTNING, VfxEffectType.ENERGY_BLAST, 0xFFFF1E4B, 0xFFFFAA33, pro = true, shake = 0.52f),
        fx("electric_valkyrie_wings", "Lightning Wings", "Crackling electric-cyan energy wings flaring behind you", VfxCategory.LIGHTNING, VfxEffectType.ENERGY_WINGS, 0xFF00E5FF, 0xFF9B5DE5, pro = true, scale = 1.38f, depth = DepthLayerMode.BEHIND_PERSON, guide = GuideShape.FULL_BODY_PORTAL)
    )

    // =========================================================================
    // 3. LASER SWORDS & WEAPONS (14 Effects — 5 Free, 9 Pro)
    // =========================================================================
    private val weaponEffects = listOf(
        fx("laser_sword", "Plasma Saber", "Swing a glowing Jedi-style cyan laser sword with motion trail", VfxCategory.WEAPONS, VfxEffectType.LASER_SWORD, 0xFF00E5FF, 0xFFFFFFFF, pro = false, featured = true, anchorY = 0.65f, scale = 1.15f, rot = -22f, guide = GuideShape.SABER_SWING, instruction = "Grip the hilt guide and swing smoothly across the frame"),
        fx("sith_crimson_saber", "Crimson Fury Saber", "Menacing red plasma blade humming with dark energy", VfxCategory.WEAPONS, VfxEffectType.LASER_SWORD, 0xFFFF1744, 0xFFFF8A80, pro = false, anchorY = 0.65f, scale = 1.18f, rot = 22f, guide = GuideShape.SABER_SWING),
        fx("emerald_jedi_saber", "Emerald Guardian Saber", "Vibrant green laser blade with crisp motion-blur arc", VfxCategory.WEAPONS, VfxEffectType.LASER_SWORD, 0xFF00FF7F, 0xFFD0FFE8, pro = false, anchorY = 0.65f, scale = 1.15f, rot = -18f, guide = GuideShape.SABER_SWING),
        fx("flamethrower_jet", "Flamethrower Blast", "Roaring pressurized jet of liquid inferno & sparks", VfxCategory.WEAPONS, VfxEffectType.FLAMETHROWER_JET, 0xFFFF6E14, 0xFFFFEE88, pro = false, anchorX = 0.24f, anchorY = 0.56f, scale = 1.2f, glow = 0.85f, shake = 0.30f, guide = GuideShape.SABER_SWING, instruction = "Aim from the left nozzle point and sweep the fire across frame"),
        fx("amethyst_master_saber", "Amethyst Master Saber", "Royal ultraviolet plasma sword with vibrant purple aura", VfxCategory.WEAPONS, VfxEffectType.LASER_SWORD, 0xFFB845FF, 0xFFF3D1FF, pro = false, anchorY = 0.65f, scale = 1.16f, rot = -24f, guide = GuideShape.SABER_SWING),
        fx("orbital_missile", "Orbital Nuke Strike", "Target lock-on reticle followed by blinding shockwave detonation", VfxCategory.WEAPONS, VfxEffectType.ORBITAL_MISSILE, 0xFFFF3824, 0xFFFFE680, pro = true, anchorY = 0.58f, scale = 1.35f, glow = 0.92f, shake = 0.72f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.SKY_IMPACT, durationMs = 12_000L, instruction = "Lock the red target onto a building, car, or empty lot"),
        fx("golden_temple_saber", "Golden Temple Saber", "Radiant gold sentinel blade with blazing highlight core", VfxCategory.WEAPONS, VfxEffectType.LASER_SWORD, 0xFFFFC300, 0xFFFFF8D6, pro = true, anchorY = 0.65f, scale = 1.15f, rot = -20f, guide = GuideShape.SABER_SWING),
        fx("darksaber_obsidian", "Darksaber Pulse Blade", "Iconic stark white-rimmed obsidian energy blade", VfxCategory.WEAPONS, VfxEffectType.LASER_SWORD, 0xFF90A4AE, 0xFFFFFFFF, pro = true, anchorY = 0.65f, scale = 1.22f, rot = -15f, guide = GuideShape.SABER_SWING),
        fx("blue_plasma_thrower", "Blue Plasma Cannon", "Superheated ionized cyan stream blasting horizontally", VfxCategory.WEAPONS, VfxEffectType.FLAMETHROWER_JET, 0xFF00D4FF, 0xFFFFFFFF, pro = true, anchorX = 0.24f, anchorY = 0.56f, scale = 1.22f, shake = 0.32f, guide = GuideShape.SABER_SWING),
        fx("toxic_acid_jet", "Toxic Acid Stream", "Corrosive neon green bio-spray jetting across screen", VfxCategory.WEAPONS, VfxEffectType.FLAMETHROWER_JET, 0xFF39FF14, 0xFFD4FF4D, pro = true, anchorX = 0.24f, anchorY = 0.56f, scale = 1.18f, guide = GuideShape.SABER_SWING),
        fx("ion_cannon_strike", "Orbital Ion Cannon", "Sci-fi cyan orbital beam detonation with shockwave", VfxCategory.WEAPONS, VfxEffectType.ORBITAL_MISSILE, 0xFF00E5FF, 0xFF80F8FF, pro = true, anchorY = 0.58f, scale = 1.35f, shake = 0.68f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.SKY_IMPACT),
        fx("cryo_freeze_blaster", "Cryo Freeze Jet", "Sub-zero frost beam blasting glistening ice mist", VfxCategory.WEAPONS, VfxEffectType.FLAMETHROWER_JET, 0xFF6CE5FF, 0xFFE8FAFF, pro = true, anchorX = 0.24f, anchorY = 0.56f, scale = 1.2f, guide = GuideShape.SABER_SWING),
        fx("solar_orange_saber", "Solar Orange Saber", "Blazing sunset-orange plasma sword with fiery aura", VfxCategory.WEAPONS, VfxEffectType.LASER_SWORD, 0xFFFF6A1A, 0xFFFFE082, pro = true, anchorY = 0.65f, scale = 1.16f, rot = 18f, guide = GuideShape.SABER_SWING),
        fx("plasma_nuke_violet", "Antimatter Bomb Drop", "Violet antimatter warhead lock-on & massive shockwave", VfxCategory.WEAPONS, VfxEffectType.ORBITAL_MISSILE, 0xFFD938FF, 0xFF00E5FF, pro = true, anchorY = 0.58f, scale = 1.38f, shake = 0.74f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.SKY_IMPACT)
    )

    // =========================================================================
    // 4. MAGIC & PORTALS (13 Effects — 5 Free, 8 Pro)
    // =========================================================================
    private val magicEffects = listOf(
        fx("magic_circle", "Arcane Mandala", "Spinning mystic golden rune shield with orbiting sparks", VfxCategory.MAGIC, VfxEffectType.MAGIC_CIRCLE, 0xFFFFAE2B, 0xFFFF5500, pro = false, featured = true, scale = 1.12f, instruction = "Raise your palm forward and rotate your wrist to spin runes"),
        fx("emerald_time_rune", "Emerald Time Mandala", "Glowing green time-bending mystic dial hovering on palm", VfxCategory.MAGIC, VfxEffectType.MAGIC_CIRCLE, 0xFF00FF88, 0xFF80FFDB, pro = false, scale = 1.12f),
        fx("golden_angel_wings", "Celestial Angel Wings", "Radiant golden light wings spreading gracefully behind you", VfxCategory.MAGIC, VfxEffectType.ENERGY_WINGS, 0xFFFFD866, 0xFFFFFFFF, pro = false, scale = 1.38f, anchorY = 0.46f, depth = DepthLayerMode.BEHIND_PERSON, guide = GuideShape.FULL_BODY_PORTAL),
        fx("crimson_chaos_mandala", "Crimson Chaos Rune", "Scarlet hex-magic shield pulsing with dark arcane rings", VfxCategory.MAGIC, VfxEffectType.MAGIC_CIRCLE, 0xFFFF1E56, 0xFFFF6F91, pro = false, scale = 1.14f),
        fx("ice_crystal_mandala", "Frost Crystal Shield", "Geometric glacier-blue arcane mandala radiating frost light", VfxCategory.MAGIC, VfxEffectType.MAGIC_CIRCLE, 0xFF4CC9F0, 0xFFFFFFFF, pro = false, scale = 1.12f),
        fx("arcane_portal", "Spark Ring Portal", "Step out of a fiery interdimensional portal behind your body", VfxCategory.MAGIC, VfxEffectType.ARCANE_PORTAL, 0xFFFF7A18, 0xFFFFD86B, pro = true, scale = 1.35f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.FULL_BODY_PORTAL, instruction = "Stand centered or step forward through the spinning ring"),
        fx("cosmic_blue_portal", "Quantum Rift Portal", "Electric sapphire warp ring opening into deep space", VfxCategory.MAGIC, VfxEffectType.ARCANE_PORTAL, 0xFF00BBF9, 0xFF90E0EF, pro = true, scale = 1.36f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.FULL_BODY_PORTAL),
        fx("violet_shadow_portal", "Void Shadow Portal", "Mysterious amethyst underworld rift swirling behind you", VfxCategory.MAGIC, VfxEffectType.ARCANE_PORTAL, 0xFF9B5DE5, 0xFFF15BB5, pro = true, scale = 1.36f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.FULL_BODY_PORTAL),
        fx("emerald_forest_portal", "Fae Realm Portal", "Glowing emerald woodland portal shimmering with magic sparks", VfxCategory.MAGIC, VfxEffectType.ARCANE_PORTAL, 0xFF2EC4B6, 0xFFCBFF8C, pro = true, scale = 1.34f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.FULL_BODY_PORTAL),
        fx("cursed_blood_portal", "Blood Moon Portal", "Ominous crimson portal crackling with hellish embers", VfxCategory.MAGIC, VfxEffectType.ARCANE_PORTAL, 0xFFE63946, 0xFFFF9F1C, pro = true, scale = 1.35f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.FULL_BODY_PORTAL),
        fx("amethyst_fairy_wings", "Mystic Fairy Wings", "Iridescent violet-cyan luminous wings fluttering behind you", VfxCategory.MAGIC, VfxEffectType.ENERGY_WINGS, 0xFFD938FF, 0xFF38E8FF, pro = true, scale = 1.35f, depth = DepthLayerMode.BEHIND_PERSON, guide = GuideShape.FULL_BODY_PORTAL),
        fx("ancient_sun_mandala", "Sun King Crest", "Massive blinding solar rune circle spinning behind you", VfxCategory.MAGIC, VfxEffectType.MAGIC_CIRCLE, 0xFFFFB703, 0xFFFB8500, pro = true, scale = 1.42f, depth = DepthLayerMode.BEHIND_PERSON, guide = GuideShape.FULL_BODY_PORTAL),
        fx("dark_fallen_wings", "Shadow Fallen Wings", "Smoldering crimson-indigo dark energy wings behind shoulders", VfxCategory.MAGIC, VfxEffectType.ENERGY_WINGS, 0xFF7209B7, 0xFFFF1744, pro = true, scale = 1.40f, depth = DepthLayerMode.BEHIND_PERSON, guide = GuideShape.FULL_BODY_PORTAL)
    )

    // =========================================================================
    // 5. COSMIC & SCI-FI (13 Effects — 5 Free, 8 Pro)
    // =========================================================================
    private val cosmicEffects = listOf(
        fx("hold_planet", "Cosmic Planet", "Hold a rotating 3D Earth with atmosphere halo in your palm", VfxCategory.COSMIC, VfxEffectType.HOLD_PLANET, 0xFF3DA6FF, 0xFF2CE6A6, pro = false, featured = true, anchorY = 0.48f, scale = 1.04f, shake = 0.04f, instruction = "Hold your hand flat just beneath the floating sphere"),
        fx("ufo_abduction", "UFO Tractor Beam", "Hovering alien saucer casts a glowing abduction beam", VfxCategory.COSMIC, VfxEffectType.UFO_ABDUCTION, 0xFF28FFB8, 0xFF7AF2FF, pro = false, featured = true, anchorY = 0.30f, scale = 1.22f, glow = 0.80f, depth = DepthLayerMode.WRAP_AROUND, track = TrackingMode.MANUAL_PIN, guide = GuideShape.GROUND_DECAL, durationMs = 12_000L, instruction = "Position the saucer above a friend or car to beam them up!"),
        fx("molten_mars_orb", "Molten Mars Planet", "Rotating fiery red exoplanet with golden ring hovering on hand", VfxCategory.COSMIC, VfxEffectType.HOLD_PLANET, 0xFFFF5722, 0xFFFFB300, pro = false, anchorY = 0.48f, scale = 1.05f, shake = 0.04f),
        fx("cyber_holo_scanner", "Cyber Holo Scanner", "Spinning cyan 3D sci-fi radar projection floating above palm", VfxCategory.COSMIC, VfxEffectType.HOLOGRAM_SCAN, 0xFF00E5FF, 0xFF72EFDD, pro = false, scale = 1.15f, shake = 0.05f),
        fx("ice_europa_sphere", "Frozen Ice Planet", "Glistening glacier-blue alien moon rotating in your hand", VfxCategory.COSMIC, VfxEffectType.HOLD_PLANET, 0xFF56CFE1, 0xFFE0FBFC, pro = false, anchorY = 0.48f, scale = 1.04f, shake = 0.04f),
        fx("nebula_violet_world", "Nebula Gas Giant", "Dreamy purple cosmic world with glowing magenta atmosphere", VfxCategory.COSMIC, VfxEffectType.HOLD_PLANET, 0xFF9D4EDD, 0xFFFF66D9, pro = true, anchorY = 0.48f, scale = 1.08f, shake = 0.04f),
        fx("ringed_golden_saturn", "Golden Saturn Orb", "Majestic amber ringed planet floating smoothly in your grip", VfxCategory.COSMIC, VfxEffectType.HOLD_PLANET, 0xFFFFB703, 0xFFFFE5A3, pro = true, anchorY = 0.48f, scale = 1.10f, shake = 0.04f),
        fx("crimson_alien_ufo", "Red Alert Mothership", "Hostile crimson UFO scanning the street with red tractor cone", VfxCategory.COSMIC, VfxEffectType.UFO_ABDUCTION, 0xFFFF2454, 0xFFFF8FA3, pro = true, anchorY = 0.30f, scale = 1.26f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.GROUND_DECAL),
        fx("matrix_green_holo", "Matrix Radar Holo", "Digital green holographic tactical grid rotating in mid-air", VfxCategory.COSMIC, VfxEffectType.HOLOGRAM_SCAN, 0xFF00FF66, 0xFFAAFFCC, pro = true, scale = 1.16f),
        fx("violet_ufo_beam", "Plasma Alien Beam", "Electric violet saucer beam levitating glowing cosmic dust", VfxCategory.COSMIC, VfxEffectType.UFO_ABDUCTION, 0xFFB845FF, 0xFF38E8FF, pro = true, anchorY = 0.30f, scale = 1.24f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.GROUND_DECAL),
        fx("gold_tactical_holo", "Iron Suit HUD Orb", "Golden-amber holographic interface projecting from wrist", VfxCategory.COSMIC, VfxEffectType.HOLOGRAM_SCAN, 0xFFFFBE3B, 0xFFFF6A1A, pro = true, scale = 1.15f),
        fx("toxic_xenomorph_orb", "Bio-Alien Exoplanet", "Radioactive emerald world pulsing with alien clouds", VfxCategory.COSMIC, VfxEffectType.HOLD_PLANET, 0xFF1EFF8E, 0xFF00BBF9, pro = true, anchorY = 0.48f, scale = 1.06f),
        fx("cyber_wings_holo", "Cyber Angel Wings", "Holographic neon-cyan & magenta mecha wings behind you", VfxCategory.COSMIC, VfxEffectType.ENERGY_WINGS, 0xFF00F5D4, 0xFFFF2A85, pro = true, scale = 1.38f, depth = DepthLayerMode.BEHIND_PERSON, guide = GuideShape.FULL_BODY_PORTAL)
    )

    // =========================================================================
    // 6. DISASTERS & DESTRUCTION (12 Effects — 5 Free, 7 Pro)
    // =========================================================================
    private val disasterEffects = listOf(
        fx("meteor_strike", "Meteor Impact", "Blazing asteroid crashes from sky into fiery shockwave", VfxCategory.DISASTERS, VfxEffectType.METEOR_STRIKE, 0xFFFF5E1A, 0xFFFFE066, pro = false, featured = true, anchorY = 0.64f, scale = 1.25f, glow = 0.88f, shake = 0.62f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.SKY_IMPACT, durationMs = 12_000L, instruction = "Place ground target decal where the meteor should crash", motionMatch = MotionMatchScript("Point up toward sky & look alarmed", "IMPACT!! Drop down & cover head as ground shakes!", "Slowly look back at glowing crater embers", 0.42f)),
        fx("tornado_vortex", "Tornado Vortex", "Towering funnel cloud with swirling storm debris & wind", VfxCategory.DISASTERS, VfxEffectType.TORNADO_VORTEX, 0xFF7CA4C4, 0xFFD2E8FA, pro = false, featured = true, anchorX = 0.52f, anchorY = 0.62f, scale = 1.30f, glow = 0.40f, shake = 0.36f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.GROUND_DECAL, durationMs = 15_000L, instruction = "Aim at an open street or yard — the funnel touches down on the X", motionMatch = MotionMatchScript("Film an outdoor street with steady framing", "TWISTER TOUCHDOWN! Back away quickly & look over shoulder!", "Keep running as debris swirls behind you")),
        fx("blue_comet_crash", "Blue Comet Crash", "Super-heated cerulean comet slamming down with cyan blast", VfxCategory.DISASTERS, VfxEffectType.METEOR_STRIKE, 0xFF00B4FF, 0xFFE0FBFC, pro = false, anchorY = 0.64f, scale = 1.26f, shake = 0.60f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.SKY_IMPACT),
        fx("firenado_twister", "Firenado Twister", "Terrifying spinning column of roaring flame & embers", VfxCategory.DISASTERS, VfxEffectType.TORNADO_VORTEX, 0xFFFF5E1A, 0xFFFFD166, pro = false, anchorY = 0.62f, scale = 1.32f, glow = 0.78f, shake = 0.42f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.GROUND_DECAL),
        fx("sandstorm_funnel", "Desert Dust Devil", "Golden swirling desert sand funnel sweeping across ground", VfxCategory.DISASTERS, VfxEffectType.TORNADO_VORTEX, 0xFFE0A458, 0xFFFFE5B4, pro = false, anchorY = 0.62f, scale = 1.28f, shake = 0.32f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.GROUND_DECAL),
        fx("earthquake_fissure", "Earthquake Lava Rift", "Violent seismic quake cracks the floor open with molten magma", VfxCategory.DISASTERS, VfxEffectType.EARTHQUAKE_FISSURE, 0xFFFF4B14, 0xFFFFC933, pro = true, anchorY = 0.72f, scale = 1.30f, glow = 0.85f, shake = 0.78f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.GROUND_DECAL, durationMs = 14_000L, instruction = "Point camera downward at a floor or road so the rift splits it open"),
        fx("alien_meteor_green", "Alien Meteor Crash", "Glowing radioactive green meteorite detonating on impact", VfxCategory.DISASTERS, VfxEffectType.METEOR_STRIKE, 0xFF28FF7A, 0xFFD9FF66, pro = true, anchorY = 0.64f, scale = 1.28f, shake = 0.64f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.SKY_IMPACT),
        fx("ice_glacier_crack", "Glacier Floor Split", "Freezing arctic chasm ripping open with glowing ice light", VfxCategory.DISASTERS, VfxEffectType.EARTHQUAKE_FISSURE, 0xFF38E8FF, 0xFFFFFFFF, pro = true, anchorY = 0.72f, scale = 1.30f, shake = 0.70f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.GROUND_DECAL),
        fx("toxic_acid_fissure", "Toxic Acid Fissure", "Bubbling biohazard green ground crack glowing beneath feet", VfxCategory.DISASTERS, VfxEffectType.EARTHQUAKE_FISSURE, 0xFF39FF14, 0xFFC7FF4D, pro = true, anchorY = 0.72f, scale = 1.30f, shake = 0.68f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.GROUND_DECAL),
        fx("electric_supercell", "Lightning Supercell", "Electrified violet-blue twister crackling with storm energy", VfxCategory.DISASTERS, VfxEffectType.TORNADO_VORTEX, 0xFF7B2CBF, 0xFF38E8FF, pro = true, anchorY = 0.62f, scale = 1.34f, shake = 0.44f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.GROUND_DECAL),
        fx("purple_void_meteor", "Dark Matter Meteor", "Cosmic purple asteroid crashing with intense gravitational flash", VfxCategory.DISASTERS, VfxEffectType.METEOR_STRIKE, 0xFFB845FF, 0xFFFF66D9, pro = true, anchorY = 0.64f, scale = 1.28f, shake = 0.66f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.SKY_IMPACT),
        fx("apocalypse_shockwave", "Apocalypse Shockwave", "Massive ground-level fiery blast wave rippling across screen", VfxCategory.DISASTERS, VfxEffectType.ENERGY_BLAST, 0xFFFF4500, 0xFFFFBA08, pro = true, scale = 1.45f, shake = 0.75f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.GROUND_DECAL)
    )

    // =========================================================================
    // 7. HORROR & PRANKS (12 Effects — 5 Free, 7 Pro)
    // =========================================================================
    private val horrorEffects = listOf(
        fx("ghost_apparition", "Haunted Apparition", "Chilling translucent ghost with hollow glowing eyes", VfxCategory.HORROR, VfxEffectType.GHOST_APPARITION, 0xFF9CE8FF, 0xFFE8FAFF, pro = false, featured = true, anchorY = 0.48f, scale = 1.20f, glow = 0.45f, shake = 0.20f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.HORROR_CORRIDOR, durationMs = 12_000L, instruction = "Film a dim doorway or hallway — perfect for spooky pranks!"),
        fx("phantom_green_ghost", "Ectoplasm Phantom", "Classic eerie green ghostly figure drifting down hallways", VfxCategory.HORROR, VfxEffectType.GHOST_APPARITION, 0xFF4DFF91, 0xFFD0FFE4, pro = false, anchorY = 0.48f, scale = 1.22f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.HORROR_CORRIDOR),
        fx("possessed_red_eyes", "Possessed Demon Eyes", "Terrifying glowing crimson glare piercing out of darkness", VfxCategory.HORROR, VfxEffectType.LASER_EYES, 0xFFD90429, 0xFFFF595E, pro = false, anchorY = 0.36f, scale = 0.92f, track = TrackingMode.AI_FACE_EYES, guide = GuideShape.EYE_RETICLE),
        fx("blood_moon_spirit", "Crimson Specter", "Furious blood-red apparition flickering in dark rooms", VfxCategory.HORROR, VfxEffectType.GHOST_APPARITION, 0xFFFF1E4B, 0xFFFFB3C1, pro = false, anchorY = 0.48f, scale = 1.24f, shake = 0.28f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.HORROR_CORRIDOR),
        fx("haunted_vhs_glitch", "Cursed Tape Glitch", "Found-footage horror tape static & sinister RGB jump cuts", VfxCategory.HORROR, VfxEffectType.CYBER_GLITCH, 0xFFFF1E4B, 0xFF39FF88, pro = false, shake = 0.34f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.HORROR_CORRIDOR),
        fx("poltergeist_static", "Poltergeist Blackout", "Paranormal lights-out static bursts & shadow distortion", VfxCategory.HORROR, VfxEffectType.POLTERGEIST_STATIC, 0xFF39FF88, 0xFFFF1E38, pro = true, glow = 0.40f, shake = 0.48f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.HORROR_CORRIDOR, durationMs = 15_000L, instruction = "Turn lights low for realistic found-footage paranormal horror"),
        fx("banshee_violet_spirit", "Banshee Wraith", "Hovering ghostly violet banshee with piercing white eyes", VfxCategory.HORROR, VfxEffectType.GHOST_APPARITION, 0xFF9D4EDD, 0xFFFFFFFF, pro = true, anchorY = 0.48f, scale = 1.25f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.HORROR_CORRIDOR),
        fx("crimson_blackout_static", "Red Room Haunting", "Terrifying crimson electrical surge & heavy horror vignette", VfxCategory.HORROR, VfxEffectType.POLTERGEIST_STATIC, 0xFFFF1744, 0xFF4A0010, pro = true, shake = 0.52f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.HORROR_CORRIDOR),
        fx("shadow_mist_phantom", "Shadow Corridor Figure", "Cold grey mist phantom lurking right behind your shoulder", VfxCategory.HORROR, VfxEffectType.GHOST_APPARITION, 0xFFA5B4FC, 0xFF312E81, pro = true, anchorY = 0.48f, scale = 1.28f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.HORROR_CORRIDOR),
        fx("hellgate_floor_rift", "Underworld Floor Crack", "Spooky crimson fissure glowing right under the bedroom floor", VfxCategory.HORROR, VfxEffectType.EARTHQUAKE_FISSURE, 0xFFD90429, 0xFFFF4D6D, pro = true, anchorY = 0.72f, scale = 1.25f, shake = 0.55f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.GROUND_DECAL),
        fx("paranormal_blue_static", "Cold Spot Interference", "Icy ghostly camera interference during midnight ghost hunts", VfxCategory.HORROR, VfxEffectType.POLTERGEIST_STATIC, 0xFF48CAE4, 0xFF023E8A, pro = true, shake = 0.44f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.HORROR_CORRIDOR),
        fx("ghost_portal_nightmare", "Nightmare Doorway", "Haunted glowing cold-cyan portal opening in a dark room", VfxCategory.HORROR, VfxEffectType.ARCANE_PORTAL, 0xFF4CC9F0, 0xFF7209B7, pro = true, scale = 1.32f, depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.HORROR_CORRIDOR)
    )

    // =========================================================================
    // 8. WEATHER, GLITCH & AURA (12 Effects — 5 Free, 7 Pro)
    // =========================================================================
    private val atmosphereEffects = listOf(
        fx("cyber_glitch", "Quantum Glitch", "Chromatic RGB phase-shift and teleportation scanlines", VfxCategory.ATMOSPHERE, VfxEffectType.CYBER_GLITCH, 0xFF00F5D4, 0xFFFF2A85, pro = false, glow = 0.35f, shake = 0.24f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME, instruction = "Snap your fingers to sell the teleport warp moment"),
        fx("cinematic_rain", "Storm Downpour", "Moody cinematic rain streaks with distant thunder flashes", VfxCategory.ATMOSPHERE, VfxEffectType.CINEMATIC_RAIN, 0xFF7EC8FF, 0xFFD8F3FF, pro = false, glow = 0.30f, shake = 0.08f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME, instruction = "Works great outdoors or indoors — pair with Tornado or Thunder!"),
        fx("magical_snow", "Aurora Snowfall", "Floating snow crystals and luminous magic bokeh dust", VfxCategory.ATMOSPHERE, VfxEffectType.MAGICAL_SNOW, 0xFF9CEBFF, 0xFFFFFFFF, pro = false, glow = 0.35f, shake = 0.0f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME, instruction = "Slow-motion camera movements look magical with snowfall"),
        fx("golden_magic_dust", "Golden Fairy Dust", "Warm shimmering golden fireflies & floating sparks", VfxCategory.ATMOSPHERE, VfxEffectType.MAGICAL_SNOW, 0xFFFFD166, 0xFFFF9F1C, pro = false, shake = 0.0f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME),
        fx("cherry_blossom_sparks", "Sakura Petal Glow", "Dreamy pink anime petals & soft luminous bokeh drifting down", VfxCategory.ATMOSPHERE, VfxEffectType.MAGICAL_SNOW, 0xFFFF8FAB, 0xFFFFCCD5, pro = false, shake = 0.0f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME),
        fx("neon_aura", "Cyber Neon Aura", "Electric neon outlines hugging every contour of your motion", VfxCategory.ATMOSPHERE, VfxEffectType.NEON_AURA, 0xFFD938FF, 0xFF00F0FF, pro = true, glow = 0.50f, shake = 0.08f, depth = DepthLayerMode.WRAP_AROUND, track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME, instruction = "Move freely — glowing neon edges trace your silhouette"),
        fx("electric_gold_aura", "Super Saiyan Gold Aura", "Blazing golden outline pulsing intensely around your silhouette", VfxCategory.ATMOSPHERE, VfxEffectType.NEON_AURA, 0xFFFFD600, 0xFFFF8800, pro = true, glow = 0.65f, shake = 0.14f, depth = DepthLayerMode.WRAP_AROUND, track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME),
        fx("crimson_rage_aura", "Crimson Rage Outline", "Fierce glowing red power-up aura tracing every move", VfxCategory.ATMOSPHERE, VfxEffectType.NEON_AURA, 0xFFFF1E4B, 0xFFFF9E00, pro = true, glow = 0.62f, shake = 0.16f, depth = DepthLayerMode.WRAP_AROUND, track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME),
        fx("neon_acid_rain", "Cyberpunk Acid Rain", "Futuristic neon magenta-cyan rainfall with synth flashes", VfxCategory.ATMOSPHERE, VfxEffectType.CINEMATIC_RAIN, 0xFF00F5D4, 0xFFFF2A85, pro = true, track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME),
        fx("blood_moon_rain", "Blood Moon Storm", "Dramatic dark crimson rainstorm for epic boss scenes", VfxCategory.ATMOSPHERE, VfxEffectType.CINEMATIC_RAIN, 0xFFFF2454, 0xFFFF8FA3, pro = true, shake = 0.12f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME),
        fx("matrix_code_glitch", "Matrix Cyber Glitch", "Emerald digital rain distortion & hacker scanlines", VfxCategory.ATMOSPHERE, VfxEffectType.CYBER_GLITCH, 0xFF00FF66, 0xFF00E5FF, pro = true, shake = 0.22f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME),
        fx("emerald_hero_aura", "Emerald Speed Aura", "Vibrant neon-green speedster edge glow around motion", VfxCategory.ATMOSPHERE, VfxEffectType.NEON_AURA, 0xFF1EFF8E, 0xFF00E5FF, pro = true, depth = DepthLayerMode.WRAP_AROUND, track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME)
    )

    override val templates: List<VfxTemplate> =
        fireEffects +
            lightningEffects +
            weaponEffects +
            magicEffects +
            cosmicEffects +
            disasterEffects +
            horrorEffects +
            atmosphereEffects +
            FestivalVfxPacks.allFestivalEffects +
            SuperheroVfxPacks.allSuperheroEffects

    override val storyboards: List<StoryboardTemplate> = listOf(
        StoryboardTemplate(
            id = "story_apocalypse_survival",
            title = "Apocalypse Survival",
            subtitle = "Meteor strike, tornado touchdown, and earthquake lava escape",
            accentColorHex = 0xFFFF5E1A,
            totalDurationLabel = "24s • 3 Disaster Shots",
            shots = listOf(
                StoryboardShot(1, "Sky Warning", "Meteor streaks down & shakes the neighborhood", "meteor_strike", 8),
                StoryboardShot(2, "Twister Chase", "Tornado funnel touches down right behind you", "tornado_vortex", 8),
                StoryboardShot(3, "Ground Splits", "Earthquake lava rift opens beneath your feet", "earthquake_fissure", 8)
            )
        ),
        StoryboardTemplate(
            id = "story_midnight_haunting",
            title = "Midnight Haunting",
            subtitle = "Creepy storm rain, paranormal blackout, and ghost reveal prank",
            accentColorHex = 0xFF9CE8FF,
            totalDurationLabel = "21s • 3 Horror Shots",
            shots = listOf(
                StoryboardShot(1, "Stormy Night", "Look outside into the ominous rainstorm", "cinematic_rain", 6),
                StoryboardShot(2, "Lights Flicker", "Poltergeist static scrambles the camera feed", "poltergeist_static", 7),
                StoryboardShot(3, "The Apparition", "Turn around to reveal the glowing ghost behind you", "ghost_apparition", 8)
            )
        ),
        StoryboardTemplate(
            id = "story_portal_ambush",
            title = "Portal Ambush",
            subtitle = "Open a fiery portal, ignite your saber, and unleash thunder",
            accentColorHex = 0xFFFFAE2B,
            totalDurationLabel = "18s • 3 Superpower Shots",
            shots = listOf(
                StoryboardShot(1, "Open the Rift", "Spin your wrist to conjure a portal behind you", "arcane_portal", 6),
                StoryboardShot(2, "Draw Saber", "Ignite your plasma blade with a dramatic sweep", "laser_sword", 6),
                StoryboardShot(3, "Final Strike", "Blast the camera with a Thunder Surge", "lightning_ball", 6)
            )
        ),
        StoryboardTemplate(
            id = "story_alien_invasion",
            title = "Alien Invasion",
            subtitle = "UFO tractor beam, flamethrower defense, and orbital strike finale",
            accentColorHex = 0xFF28FFB8,
            totalDurationLabel = "24s • 3 Sci-Fi Shots",
            shots = listOf(
                StoryboardShot(1, "First Contact", "UFO tractor beam locks onto your street", "ufo_abduction", 8),
                StoryboardShot(2, "Fight Back", "Unleash a roaring flamethrower jet", "flamethrower_jet", 8),
                StoryboardShot(3, "Orbital Finale", "Massive orbital strike lights up the horizon", "orbital_missile", 8)
            )
        ),
        StoryboardTemplate(
            id = "story_anime_awakening",
            title = "Anime Awakening",
            subtitle = "Golden aura power-up, phoenix wings & hyper chi wave finisher",
            accentColorHex = 0xFFFFD600,
            totalDurationLabel = "20s • 3 Anime Shots",
            shots = listOf(
                StoryboardShot(1, "Power Up", "Clench fists as golden aura surges around you", "electric_gold_aura", 6),
                StoryboardShot(2, "Spread Wings", "Phoenix flame wings burst open behind your back", "phoenix_fire_wings", 7),
                StoryboardShot(3, "Final Wave", "Unleash a full-screen Hyper Chi Wave blast", "kamehameha_wave", 7)
            )
        )
    ) + FestivalVfxPacks.festivalStoryboards + SuperheroVfxPacks.superheroStoryboards

    override val colorSwatches: List<ColorSwatch> = listOf(
        ColorSwatch("Solar Fire", 0xFFFF6A1A),
        ColorSwatch("Arcane Gold", 0xFFFFBE3B),
        ColorSwatch("Sith Crimson", 0xFFFF1E4B),
        ColorSwatch("Alien Emerald", 0xFF28FFB8),
        ColorSwatch("Cyber Cyan", 0xFF00E5FF),
        ColorSwatch("Storm Blue", 0xFF3D7BFF),
        ColorSwatch("Plasma Violet", 0xFFB845FF),
        ColorSwatch("Ghost White", 0xFFE8FAFF)
    )

    override val communityIdeas: List<CommunityFxIdea> = listOf(
        CommunityFxIdea("idea_dragon", "Fire-Breathing Dragon Flyover", "Sci-Fi & Fantasy", 1420),
        CommunityFxIdea("idea_trex", "T-Rex Footstep & Roar", "Creatures & Pranks", 1185),
        CommunityFxIdea("idea_mech", "Giant Battle Mech Landing", "Sci-Fi & Fantasy", 964),
        CommunityFxIdea("idea_heli", "Helicopter Crash Explosion", "Action Vehicles", 830),
        CommunityFxIdea("idea_zombie", "Zombie Hand Breaking Ground", "Horror & Terror", 792),
        CommunityFxIdea("idea_santa", "Santa Sleigh Magic Flyby", "Holidays", 518)
    )

    override fun getByCategory(category: VfxCategory): List<VfxTemplate> =
        if (category == VfxCategory.ALL) templates else templates.filter { it.category == category }

    override fun searchTemplates(
        query: String,
        category: VfxCategory,
        freeOnly: Boolean
    ): List<VfxTemplate> {
        val base = getByCategory(category)
        val q = query.trim().lowercase()
        return base.filter { tpl ->
            val matchesFree = !freeOnly || !tpl.isPro
            val meta = tpl.festivalMeta
            val matchesQuery = q.isEmpty() ||
                tpl.name.lowercase().contains(q) ||
                tpl.tagline.lowercase().contains(q) ||
                tpl.category.label.lowercase().contains(q) ||
                (meta != null && (
                    meta.festivalName.lowercase().contains(q) ||
                        meta.badgeLabel.lowercase().contains(q) ||
                        meta.region.label.lowercase().contains(q) ||
                        meta.countryCodes.any { it.lowercase() == q }
                    ))
            matchesFree && matchesQuery
        }
    }

    override fun findById(id: String): VfxTemplate? = templates.firstOrNull { it.id == id }

    /**
     * FxGuru-inspired FREE EFFECT OF THE DAY:
     * Deterministically rotates one Pro effect to 100% FREE every calendar day.
     */
    override fun getDailyFreeEffect(dayOfYear: Int, year: Int): VfxTemplate {
        val proList = templates.filter { it.isPro }
        if (proList.isEmpty()) return templates.first()
        val seed = ((year * 367) + dayOfYear).coerceAtLeast(0)
        return proList[seed % proList.size]
    }

    fun hoursUntilNextDailyReset(now: LocalDateTime = LocalDateTime.now()): String {
        val midnight = now.toLocalDate().plusDays(1).atStartOfDay()
        val totalMinutes = ChronoUnit.MINUTES.between(now, midnight).coerceAtLeast(1L)
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return "${hours}h ${mins}m"
    }
}
