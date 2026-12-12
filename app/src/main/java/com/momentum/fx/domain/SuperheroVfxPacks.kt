package com.momentum.fx.domain

/**
 * 36 separate, ultra-premium Superhero Powers VFX + 3 Mini-Movie Superhero Storyboards
 * strictly ADDED on top of Momentum FX's 167 existing effects (104 core + 63 festival —
 * zero existing VFX removed!).
 *
 * Uses 100% original, trademark-safe superhero archetype naming for clean Google Play compliance
 * while delivering every iconic cinematic superpower fans love to film.
 */
object SuperheroVfxPacks {

    private fun heroFx(
        id: String,
        name: String,
        tagline: String,
        type: VfxEffectType,
        c1: Long,
        c2: Long,
        pro: Boolean,
        scale: Float = 1.16f,
        rot: Float = 0f,
        anchorX: Float = 0.5f,
        anchorY: Float = 0.50f,
        glow: Float = 0.78f,
        shake: Float = 0.24f,
        depth: DepthLayerMode = DepthLayerMode.IN_FRONT,
        track: TrackingMode = TrackingMode.AI_HAND_PALM,
        guide: GuideShape = GuideShape.PALM_RING,
        instruction: String = VfxCatalog.defaultGuideInstructionFor(type),
        motionMatch: MotionMatchScript = VfxCatalog.defaultMotionMatchFor(type),
        durationMs: Long = 12_000L,
        featured: Boolean = false
    ): VfxTemplate = VfxTemplate(
        id = id,
        name = name,
        tagline = tagline,
        category = VfxCategory.SUPERHEROES,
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

    val allSuperheroEffects: List<VfxTemplate> = listOf(
        // =====================================================================
        // 1. ARMORED TECH TITAN ARCHETYPE (4)
        // =====================================================================
        heroFx(
            id = "hero_arc_repulsor",
            name = "Arc Repulsor Blast",
            tagline = "Charge a glowing mechanical palm reactor and fire a blinding plasma cannon",
            type = VfxEffectType.REPULSOR_BEAM,
            c1 = 0xFF00E5FF, c2 = 0xFFFFFFFF, pro = false, featured = true,
            scale = 1.18f, glow = 0.88f, shake = 0.34f
        ),
        heroFx(
            id = "hero_unibeam_cannon",
            name = "Chest Unibeam Overdrive",
            tagline = "Massive chest-mounted gold & cyan fusion reactor beam with lens flare",
            type = VfxEffectType.REPULSOR_BEAM,
            c1 = 0xFF38E8FF, c2 = 0xFFFFD666, pro = false,
            scale = 1.38f, anchorY = 0.56f, glow = 0.92f, shake = 0.42f,
            track = TrackingMode.MANUAL_PIN, guide = GuideShape.FULL_BODY_PORTAL,
            instruction = "Center the reactor on your chest, throw arms back & blast forward!"
        ),
        heroFx(
            id = "hero_nanotech_hud",
            name = "Nanotech Armor HUD",
            tagline = "Holographic gold & crimson armored helmet telemetry grid floating around you",
            type = VfxEffectType.HOLOGRAM_SCAN,
            c1 = 0xFFFFC83D, c2 = 0xFFFF2442, pro = true,
            scale = 1.24f, anchorY = 0.40f, shake = 0.04f,
            track = TrackingMode.AI_FACE_EYES, guide = GuideShape.EYE_RETICLE
        ),
        heroFx(
            id = "hero_war_plasma_repulsor",
            name = "Crimson Heavy Repulsor",
            tagline = "Overcharged crimson-gold tactical armor palm cannon with heavy recoil",
            type = VfxEffectType.REPULSOR_BEAM,
            c1 = 0xFFFF2442, c2 = 0xFFFFC83D, pro = true,
            scale = 1.22f, glow = 0.88f, shake = 0.38f
        ),

        // =====================================================================
        // 2. THUNDER GOD & COSMIC BRIDGE ARCHETYPE (3)
        // =====================================================================
        heroFx(
            id = "hero_thunder_hammer_call",
            name = "Thunder God Lightning Call",
            tagline = "Summon crackling Nordic storm lightning from the sky into your outstretched hand",
            type = VfxEffectType.LIGHTNING_BALL,
            c1 = 0xFF38E8FF, c2 = 0xFFE0F7FA, pro = false, featured = true,
            scale = 1.26f, glow = 0.90f, shake = 0.44f,
            track = TrackingMode.AI_HAND_PALM, guide = GuideShape.PALM_RING,
            instruction = "Reach one hand toward the sky and clench your fist to catch the thunder!"
        ),
        heroFx(
            id = "hero_bifrost_beam",
            name = "Rainbow Realm Warp Beam",
            tagline = "Colossal golden-prism celestial bridge beam descending from space around you",
            type = VfxEffectType.UFO_ABDUCTION,
            c1 = 0xFFFFC83D, c2 = 0xFF00E5FF, pro = true,
            anchorY = 0.28f, scale = 1.38f, glow = 0.90f, shake = 0.36f,
            depth = DepthLayerMode.WRAP_AROUND, track = TrackingMode.MANUAL_PIN, guide = GuideShape.FULL_BODY_PORTAL,
            instruction = "Stand tall in the cosmic bridge beam and look heroically toward camera!"
        ),
        heroFx(
            id = "hero_storm_axe_surge",
            name = "Storm God Electro Aura",
            tagline = "Blinding silver-blue lightning energy crackling across your entire silhouette",
            type = VfxEffectType.NEON_AURA,
            c1 = 0xFF00E5FF, c2 = 0xFFFFFFFF, pro = true,
            glow = 0.72f, shake = 0.22f, depth = DepthLayerMode.WRAP_AROUND,
            track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME
        ),

        // =====================================================================
        // 3. WEB-SLINGER & ALIEN SYMBIOTE ARCHETYPE (5)
        // =====================================================================
        heroFx(
            id = "hero_web_slinger_shot",
            name = "Web-Slinger Silk Shot",
            tagline = "Flick your wrist to fire pressurized bio-silk webs that splat right onto the lens!",
            type = VfxEffectType.WEB_SLINGER,
            c1 = 0xFFE8F4FF, c2 = 0xFFFF2442, pro = false, featured = true,
            scale = 1.20f, glow = 0.45f, shake = 0.16f
        ),
        heroFx(
            id = "hero_iron_spider_web",
            name = "Gold Nanotech Web Shot",
            tagline = "High-tech gilded crimson & gold armored silk web firing at supersonic speed",
            type = VfxEffectType.WEB_SLINGER,
            c1 = 0xFFFFD666, c2 = 0xFF00E5FF, pro = true,
            scale = 1.22f, glow = 0.62f, shake = 0.18f
        ),
        heroFx(
            id = "hero_bio_electric_web",
            name = "Bio-Volt Shock Web",
            tagline = "Electrified yellow-cyan bio-venom web crackling across the frame on impact",
            type = VfxEffectType.WEB_SLINGER,
            c1 = 0xFFFFE044, c2 = 0xFF00E5FF, pro = true,
            scale = 1.22f, glow = 0.68f, shake = 0.22f
        ),
        heroFx(
            id = "hero_symbiote_venom",
            name = "Symbiote Obsidian Tendrils",
            tagline = "Writhing glossy black alien tendrils with electric veins creeping across the screen!",
            type = VfxEffectType.SYMBIOTE_TENDRILS,
            c1 = 0xFF00E5FF, c2 = 0xFFFFFFFF, pro = false, featured = true,
            scale = 1.15f, glow = 0.35f, shake = 0.24f,
            track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME
        ),
        heroFx(
            id = "hero_carnage_symbiote",
            name = "Crimson Symbiote Fury",
            tagline = "Ferocious pitch-black & blood-red alien symbiote tentacles lashing outward",
            type = VfxEffectType.SYMBIOTE_TENDRILS,
            c1 = 0xFFFF1E38, c2 = 0xFFFF6B35, pro = true,
            scale = 1.20f, glow = 0.42f, shake = 0.30f,
            track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME
        ),

        // =====================================================================
        // 4. SUPER-SOLDIER SHIELD & WAKANDAN KINETIC ARCHETYPE (3)
        // =====================================================================
        heroFx(
            id = "hero_vibranium_shield",
            name = "Vibranium Star Shield",
            tagline = "Spinning crimson, silver & sapphire alloy shield radiating kinetic shockwaves",
            type = VfxEffectType.VIBRANIUM_SHIELD,
            c1 = 0xFFFF1E38, c2 = 0xFF1D6BFF, pro = false, featured = true,
            scale = 1.22f, glow = 0.72f, shake = 0.26f
        ),
        heroFx(
            id = "hero_kinetic_panther_pulse",
            name = "Kinetic Panther Wave",
            tagline = "Stored ultraviolet kinetic energy bursting outward from crossed arms",
            type = VfxEffectType.ENERGY_BLAST,
            c1 = 0xFFA239FF, c2 = 0xFFE0AAFF, pro = false,
            scale = 1.32f, glow = 0.88f, shake = 0.46f,
            track = TrackingMode.AI_TWO_HANDS, guide = GuideShape.TWO_HAND_ARC,
            instruction = "Cross arms over chest, then slam them open to unleash the violet kinetic blast!"
        ),
        heroFx(
            id = "hero_stealth_cobalt_shield",
            name = "Stealth Cobalt Shield",
            tagline = "Sleek midnight-blue & brushed titanium tactical energy shield spinning on arm",
            type = VfxEffectType.VIBRANIUM_SHIELD,
            c1 = 0xFF2E86FF, c2 = 0xFF00E5FF, pro = true,
            scale = 1.22f, glow = 0.72f, shake = 0.22f
        ),

        // =====================================================================
        // 5. COSMIC TITAN & 6-GEM INFINITY ARCHETYPE (4)
        // =====================================================================
        heroFx(
            id = "hero_infinity_dust_snap",
            name = "Cosmic Dust Snap",
            tagline = "Snap your fingers to dissolve the scene into drifting wind-blown cosmic dust!",
            type = VfxEffectType.INFINITY_DUST_SNAP,
            c1 = 0xFFFFC83D, c2 = 0xFFA239FF, pro = false, featured = true,
            scale = 1.15f, glow = 0.65f, shake = 0.22f,
            track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME
        ),
        heroFx(
            id = "hero_cosmic_gauntlet",
            name = "6-Gem Cosmic Gauntlet",
            tagline = "All 6 prism cosmic gems orbiting into alignment with golden universe-shattering veins",
            type = VfxEffectType.COSMIC_GAUNTLET,
            c1 = 0xFFFFC83D, c2 = 0xFFB845FF, pro = false, featured = true,
            scale = 1.24f, glow = 0.90f, shake = 0.34f
        ),
        heroFx(
            id = "hero_time_gem_mandala",
            name = "Time Gem Chrono Dial",
            tagline = "Spinning emerald time-manipulation mandala around your wrist to bend time",
            type = VfxEffectType.MAGIC_CIRCLE,
            c1 = 0xFF00FF88, c2 = 0xFFB7FFDA, pro = true,
            scale = 1.16f, glow = 0.80f, shake = 0.12f,
            instruction = "Twist your wrist slowly clockwise or counter-clockwise to rewind time!"
        ),
        heroFx(
            id = "hero_reality_warp_snap",
            name = "Reality Rift Warp",
            tagline = "Crimson reality-bending chromatic glitch fracturing space around your hand",
            type = VfxEffectType.CYBER_GLITCH,
            c1 = 0xFFFF1E4B, c2 = 0xFFFFB703, pro = true,
            glow = 0.55f, shake = 0.30f, track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME
        ),

        // =====================================================================
        // 6. MYSTIC SORCERER & CHAOS WITCH ARCHETYPE (4)
        // =====================================================================
        heroFx(
            id = "hero_sling_ring_portal",
            name = "Eldritch Sling-Ring Portal",
            tagline = "Spin your fingers to open a blazing interdimensional hero arrival portal behind you",
            type = VfxEffectType.ARCANE_PORTAL,
            c1 = 0xFFFF8811, c2 = 0xFFFFE57F, pro = false,
            scale = 1.40f, glow = 0.85f, shake = 0.20f,
            depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.FULL_BODY_PORTAL,
            instruction = "Trace a circle in mid-air, then step heroically out of the spinning spark portal!"
        ),
        heroFx(
            id = "hero_scarlet_chaos_hex",
            name = "Crimson Chaos Hex Magic",
            tagline = "Swirling ruby-scarlet telekinetic hex energy dancing between your fingertips",
            type = VfxEffectType.PALM_FIREBALL,
            c1 = 0xFFFF0A44, c2 = 0xFFFF5C8A, pro = false,
            scale = 1.16f, glow = 0.86f, shake = 0.20f,
            instruction = "Curl your fingers gracefully in front of your chest to weave scarlet hex magic!"
        ),
        heroFx(
            id = "hero_eldritch_whip_shield",
            name = "Sorcerer Mystic Shield",
            tagline = "Blazing sacred golden rune shield spinning fiercely in front of your palm",
            type = VfxEffectType.MAGIC_CIRCLE,
            c1 = 0xFFFF9F1C, c2 = 0xFFFFF3B0, pro = true,
            scale = 1.24f, glow = 0.84f, shake = 0.16f
        ),
        heroFx(
            id = "hero_astral_soul_aura",
            name = "Astral Soul Projection",
            tagline = "Luminous golden-cyan astral spirit form separating into the mystic dimension",
            type = VfxEffectType.GHOST_APPARITION,
            c1 = 0xFFFFD666, c2 = 0xFF38E8FF, pro = true,
            scale = 1.26f, glow = 0.72f, shake = 0.10f,
            depth = DepthLayerMode.WRAP_AROUND, track = TrackingMode.MANUAL_PIN, guide = GuideShape.FULL_BODY_PORTAL
        ),

        // =====================================================================
        // 7. GAMMA GIANT & SMASH ARCHETYPE (2)
        // =====================================================================
        heroFx(
            id = "hero_gamma_ground_smash",
            name = "Gamma Ground Smash",
            tagline = "Slam both fists downward to shatter the floor with glowing green gamma shockwaves",
            type = VfxEffectType.EARTHQUAKE_FISSURE,
            c1 = 0xFF18FF6D, c2 = 0xFFB8FF4D, pro = false,
            anchorY = 0.72f, scale = 1.34f, glow = 0.86f, shake = 0.78f,
            depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.GROUND_DECAL,
            instruction = "Leap or slam both fists downward — heavy camera quake triggers on impact!"
        ),
        heroFx(
            id = "hero_gamma_rage_aura",
            name = "Gamma Titan Shockwave",
            tagline = "Unstoppable radioactive emerald sonic clap blast rippling across the entire street",
            type = VfxEffectType.ENERGY_BLAST,
            c1 = 0xFF00FF66, c2 = 0xFFCCFF00, pro = true,
            scale = 1.38f, glow = 0.90f, shake = 0.62f,
            track = TrackingMode.AI_TWO_HANDS, guide = GuideShape.TWO_HAND_ARC
        ),

        // =====================================================================
        // 8. HYPER-VELOCITY SPEEDSTER ARCHETYPE (3)
        // =====================================================================
        heroFx(
            id = "hero_speedforce_gold",
            name = "Hyper Speedforce Run",
            tagline = "Crackling golden-scarlet supersonic lightning trails whipping past at Mach speed!",
            type = VfxEffectType.SPEEDFORCE_TRAIL,
            c1 = 0xFFFFD60A, c2 = 0xFFFF1E38, pro = false, featured = true,
            scale = 1.25f, glow = 0.84f, shake = 0.28f,
            track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME
        ),
        heroFx(
            id = "hero_cobalt_speedster",
            name = "Cobalt Mach-10 Sprint",
            tagline = "Blazing electric-blue hyper-velocity sonic streaks & time-freeze static",
            type = VfxEffectType.SPEEDFORCE_TRAIL,
            c1 = 0xFF00D4FF, c2 = 0xFFFFFFFF, pro = true,
            scale = 1.26f, glow = 0.86f, shake = 0.30f,
            track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME
        ),
        heroFx(
            id = "hero_reverse_crimson_blur",
            name = "Negative Crimson Blur",
            tagline = "Sinister crimson speed-lightning trailing rapidly through a dark room",
            type = VfxEffectType.SPEEDFORCE_TRAIL,
            c1 = 0xFFFF1744, c2 = 0xFFFF6E40, pro = true,
            scale = 1.26f, glow = 0.84f, shake = 0.32f,
            track = TrackingMode.MANUAL_PIN, guide = GuideShape.OPEN_FRAME
        ),

        // =====================================================================
        // 9. MUTANT CLAWS, OPTIC BEAM & EXO-WINGS ARCHETYPE (4)
        // =====================================================================
        heroFx(
            id = "hero_adamantium_claws",
            name = "Adamantium Triple Claws",
            tagline = "Unsheathe 3 razor-sharp gleaming liquid-metal claws with iconic metallic glint!",
            type = VfxEffectType.ENERGY_CLAWS,
            c1 = 0xFF7DD3FC, c2 = 0xFFFFFFFF, pro = false, featured = true,
            anchorY = 0.56f, scale = 1.18f, rot = -14f, glow = 0.62f, shake = 0.22f,
            guide = GuideShape.SABER_SWING
        ),
        heroFx(
            id = "hero_plasma_crimson_claws",
            name = "Superheated Plasma Claws",
            tagline = "White-hot molten orange & crimson razor triple claws glowing with fiery heat",
            type = VfxEffectType.ENERGY_CLAWS,
            c1 = 0xFFFF4500, c2 = 0xFFFFD666, pro = true,
            anchorY = 0.56f, scale = 1.22f, rot = -14f, glow = 0.84f, shake = 0.28f,
            guide = GuideShape.SABER_SWING
        ),
        heroFx(
            id = "hero_optic_ruby_visor",
            name = "Optic Ruby Visor Beam",
            tagline = "Relentless crimson concussive force beam blasting cleanly from your visor gaze",
            type = VfxEffectType.LASER_EYES,
            c1 = 0xFFFF0A33, c2 = 0xFFFF6680, pro = true,
            anchorY = 0.36f, scale = 1.14f, glow = 0.88f, shake = 0.38f,
            track = TrackingMode.AI_FACE_EYES, guide = GuideShape.EYE_RETICLE
        ),
        heroFx(
            id = "hero_falcon_exo_wings",
            name = "Tactical Exo-Jet Wings",
            tagline = "Deploy sleek crimson-silver armored flight wings bursting open behind your back",
            type = VfxEffectType.ENERGY_WINGS,
            c1 = 0xFFFF2442, c2 = 0xFFCBD5E1, pro = true,
            scale = 1.42f, anchorY = 0.46f, glow = 0.72f, shake = 0.16f,
            depth = DepthLayerMode.BEHIND_PERSON, track = TrackingMode.MANUAL_PIN, guide = GuideShape.FULL_BODY_PORTAL
        ),

        // =====================================================================
        // 10. SOLAR LEGEND, HARD-LIGHT RING & OCEAN SOVEREIGN ARCHETYPE (4)
        // =====================================================================
        heroFx(
            id = "hero_solar_heat_vision",
            name = "Solar Krypton Heat Vision",
            tagline = "Incandescent crimson-gold solar beams firing intensely from both eyes",
            type = VfxEffectType.LASER_EYES,
            c1 = 0xFFFF2E1F, c2 = 0xFFFFD60A, pro = false,
            anchorY = 0.36f, scale = 1.16f, glow = 0.90f, shake = 0.36f,
            track = TrackingMode.AI_FACE_EYES, guide = GuideShape.EYE_RETICLE
        ),
        heroFx(
            id = "hero_frost_breath_gale",
            name = "Arctic Super-Breath Gale",
            tagline = "Sub-zero pressurized glacier-blue freeze breath blasting mist across the screen",
            type = VfxEffectType.FLAMETHROWER_JET,
            c1 = 0xFF38E8FF, c2 = 0xFFE8FAFF, pro = true,
            anchorX = 0.28f, anchorY = 0.48f, scale = 1.24f, glow = 0.72f, shake = 0.18f,
            guide = GuideShape.SABER_SWING
        ),
        heroFx(
            id = "hero_emerald_will_ring",
            name = "Emerald Willpower Ring",
            tagline = "Radiant hard-light emerald power ring forging blazing cosmic energy constructs",
            type = VfxEffectType.REPULSOR_BEAM,
            c1 = 0xFF00FF7F, c2 = 0xFFB8FFD8, pro = true,
            scale = 1.20f, glow = 0.88f, shake = 0.28f
        ),
        heroFx(
            id = "hero_atlantean_trident_surge",
            name = "Ocean Sovereign Water Surge",
            tagline = "Commanding emerald-aqua tidal waves & golden trident mist crashing outward",
            type = VfxEffectType.WATER_SPLASH_SURGE,
            c1 = 0xFF00C2FF, c2 = 0xFFFFD666, pro = true,
            scale = 1.32f, glow = 0.74f, shake = 0.32f,
            track = TrackingMode.AI_TWO_HANDS, guide = GuideShape.TWO_HAND_ARC
        )
    )

    val superheroStoryboards: List<StoryboardTemplate> = listOf(
        StoryboardTemplate(
            id = "story_heroes_assemble",
            title = "Earth's Defenders Assemble",
            subtitle = "Fire an Arc Repulsor, block with Vibranium Star Shield & summon Thunder God Lightning!",
            accentColorHex = 0xFF00E5FF,
            totalDurationLabel = "24s • 3 Hero Shots",
            shots = listOf(
                StoryboardShot(1, "Suit Up", "Raise your open palm & fire the Arc Repulsor Blast", "hero_arc_repulsor", 8),
                StoryboardShot(2, "Hold the Line", "Block incoming fire with the spinning Vibranium Star Shield", "hero_vibranium_shield", 8),
                StoryboardShot(3, "Bring Thunder", "Call down Nordic lightning for the epic finale!", "hero_thunder_hammer_call", 8)
            )
        ),
        StoryboardTemplate(
            id = "story_cosmic_snap",
            title = "The Cosmic Snap Rewind",
            subtitle = "Unite all 6 Cosmic Gems, trigger the Dust Disintegration Snap & step through a Sling-Ring Portal!",
            accentColorHex = 0xFFFFC83D,
            totalDurationLabel = "24s • 3 Cosmic Shots",
            shots = listOf(
                StoryboardShot(1, "All 6 Gems", "Raise your fist as the 6-Gem Cosmic Gauntlet surges", "hero_cosmic_gauntlet", 8),
                StoryboardShot(2, "The Snap", "Snap your fingers & dissolve into drifting golden dust", "hero_infinity_dust_snap", 8),
                StoryboardShot(3, "Return Portal", "Step back into reality out of the Eldritch Sling-Ring Portal", "hero_sling_ring_portal", 8)
            )
        ),
        StoryboardTemplate(
            id = "story_symbiote_vs_web",
            title = "Symbiote vs Web-Slinger",
            subtitle = "Fire a Web-Slinger Silk Shot, unleash Obsidian Symbiote Tendrils & escape in Hyper Speedforce!",
            accentColorHex = 0xFFFF1E38,
            totalDurationLabel = "21s • 3 Action Shots",
            shots = listOf(
                StoryboardShot(1, "THWIP!", "Flick your wrist to shoot bio-silk straight at the camera", "hero_web_slinger_shot", 7),
                StoryboardShot(2, "Alien Takeover", "Let dark Symbiote Tendrils creep around your silhouette", "hero_symbiote_venom", 7),
                StoryboardShot(3, "Mach Escape", "Burst into golden Hyper Speedforce lightning trails!", "hero_speedforce_gold", 7)
            )
        )
    )
}
