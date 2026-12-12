package com.momentum.fx.domain

/**
 * 63 separate, culturally authentic Festival & Global Celebration VFX strictly ADDED on top
 * of Momentum FX's 104 core superpower/movie effects (zero existing effects removed!).
 *
 * Covers all 8 inhabited world regions + Universal Milestones + 195-Country Dynamic National
 * & Sports palettes (zero government seals — 100% Google Play compliant).
 */
object FestivalVfxPacks {

    private fun festFx(
        id: String,
        name: String,
        tagline: String,
        type: VfxEffectType,
        c1: Long,
        c2: Long,
        pro: Boolean,
        festivalName: String,
        region: FestivalRegion,
        badge: String,
        countries: Set<String> = emptySet(),
        months: Set<Int> = emptySet(),
        startMd: Pair<Int, Int>? = null,
        endMd: Pair<Int, Int>? = null,
        dynamicCountry: Boolean = false,
        scale: Float = 1.14f,
        anchorX: Float = 0.5f,
        anchorY: Float = 0.48f,
        glow: Float = 0.72f,
        shake: Float = 0.14f,
        depth: DepthLayerMode = DepthLayerMode.IN_FRONT,
        track: TrackingMode = TrackingMode.MANUAL_PIN,
        guide: GuideShape = GuideShape.OPEN_FRAME,
        instruction: String = VfxCatalog.defaultGuideInstructionFor(type),
        motionMatch: MotionMatchScript = VfxCatalog.defaultMotionMatchFor(type),
        featured: Boolean = false
    ): VfxTemplate = VfxTemplate(
        id = id,
        name = name,
        tagline = tagline,
        category = VfxCategory.FESTIVALS,
        effectType = type,
        defaultColorHex = c1,
        secondaryColorHex = c2,
        defaultAnchorX = anchorX,
        defaultAnchorY = anchorY,
        defaultScale = scale,
        defaultGlowSpill = glow,
        defaultCameraShake = shake,
        defaultDepthMode = depth,
        defaultTrackingMode = track,
        guideShape = guide,
        guideInstruction = instruction,
        motionMatch = motionMatch,
        defaultDurationMs = 12_000L,
        isPro = pro,
        canTryFreeWithReward = true,
        isFeatured = featured,
        festivalMeta = FestivalMetadata(
            festivalName = festivalName,
            region = region,
            badgeLabel = badge,
            countryCodes = countries,
            activeMonths = months,
            startMonthDay = startMd,
            endMonthDay = endMd,
            isCountryColorDynamic = dynamicCountry
        )
    )

    // =========================================================================
    // REGION 1: SOUTH ASIA (12 Separate Effects)
    // =========================================================================
    private val southAsiaEffects = listOf(
        festFx(
            id = "fest_diwali_fireworks",
            name = "Royal Diwali Fireworks",
            tagline = "Blazing saffron-gold & magenta Diwali aerial bursts lighting the night sky",
            type = VfxEffectType.FESTIVAL_FIREWORKS,
            c1 = 0xFFFFB703, c2 = 0xFFFF2E93, pro = false, featured = true,
            festivalName = "Diwali / Deepavali", region = FestivalRegion.SOUTH_ASIA,
            badge = "🇮🇳 Diwali", countries = setOf("IN", "NP", "LK", "SG", "MY", "FJ"),
            months = setOf(10, 11), shake = 0.22f
        ),
        festFx(
            id = "fest_diwali_diya",
            name = "Golden Diya Palm Flame",
            tagline = "Warm sacred clay-lamp glow & shimmering golden sparkles rising from your palm",
            type = VfxEffectType.PALM_FIREBALL,
            c1 = 0xFFFF9F1C, c2 = 0xFFFFEE93, pro = false,
            festivalName = "Diwali / Tihar", region = FestivalRegion.SOUTH_ASIA,
            badge = "🪔 Diya", countries = setOf("IN", "NP", "LK", "MV"),
            months = setOf(10, 11), track = TrackingMode.AI_HAND_PALM, guide = GuideShape.PALM_RING, shake = 0.04f,
            instruction = "Hold both palms cupped together to glow like a warm festive diya"
        ),
        festFx(
            id = "fest_diwali_sparkler",
            name = "Phuljhari Sparkler Wand",
            tagline = "Blazing Diwali sparkler painting golden ribbons across the night air",
            type = VfxEffectType.SPARKLER_WAND,
            c1 = 0xFFFFC83D, c2 = 0xFFFF6B35, pro = false,
            festivalName = "Diwali / Deepavali", region = FestivalRegion.SOUTH_ASIA,
            badge = "✨ Phuljhari", countries = setOf("IN", "NP", "LK", "SG", "MY"),
            months = setOf(10, 11), track = TrackingMode.AI_HAND_PALM, guide = GuideShape.PALM_RING, shake = 0.06f
        ),
        festFx(
            id = "fest_diwali_rangoli",
            name = "Luminous Rangoli Mandala",
            tagline = "Spinning festive marigold & lotus geometric mandala radiating golden light",
            type = VfxEffectType.MAGIC_CIRCLE,
            c1 = 0xFFFF4D8D, c2 = 0xFFFFC83D, pro = true,
            festivalName = "Diwali / Onam", region = FestivalRegion.SOUTH_ASIA,
            badge = "🇮🇳 Rangoli", countries = setOf("IN", "NP", "LK"),
            months = setOf(8, 9, 10, 11), track = TrackingMode.AI_HAND_PALM, guide = GuideShape.PALM_RING
        ),
        festFx(
            id = "fest_holi_rainbow",
            name = "Holi Gulal Rainbow Burst",
            tagline = "Explosive magenta, cyan, yellow & emerald Holi color powder clouds",
            type = VfxEffectType.COLOR_POWDER_BURST,
            c1 = 0xFFFF1E8E, c2 = 0xFF00E5FF, pro = false, featured = true,
            festivalName = "Holi / Phagwah", region = FestivalRegion.SOUTH_ASIA,
            badge = "🎨 Holi", countries = setOf("IN", "NP", "SR", "GY", "TT"),
            months = setOf(2, 3), scale = 1.25f, shake = 0.20f,
            track = TrackingMode.AI_TWO_HANDS, guide = GuideShape.TWO_HAND_ARC
        ),
        festFx(
            id = "fest_holi_palm_throw",
            name = "Gulal Palm Throw",
            tagline = "Vibrant saffron & electric-lime pigment burst erupting right from your hand",
            type = VfxEffectType.COLOR_POWDER_BURST,
            c1 = 0xFFFFBE0B, c2 = 0xFF06D6A0, pro = true,
            festivalName = "Holi", region = FestivalRegion.SOUTH_ASIA,
            badge = "🇮🇳 Gulal", countries = setOf("IN", "NP"),
            months = setOf(2, 3), scale = 1.18f, track = TrackingMode.AI_HAND_PALM, guide = GuideShape.PALM_RING
        ),
        festFx(
            id = "fest_navratri_dandiya",
            name = "Garba Neon Dandiya Sparks",
            tagline = "Spinning magenta & gold light-painting trails following every dance twirl",
            type = VfxEffectType.SPARKLER_WAND,
            c1 = 0xFFFF2E93, c2 = 0xFFFFD60A, pro = true,
            festivalName = "Navratri / Durga Puja", region = FestivalRegion.SOUTH_ASIA,
            badge = "💃 Navratri", countries = setOf("IN", "BD", "NP"),
            months = setOf(9, 10), track = TrackingMode.AI_HAND_PALM, guide = GuideShape.SABER_SWING
        ),
        festFx(
            id = "fest_marigold_shower",
            name = "Festive Marigold Shower",
            tagline = "Cascading orange & golden marigold petals drifting gracefully around you",
            type = VfxEffectType.CONFETTI_PETALS,
            c1 = 0xFFFF7A18, c2 = 0xFFFFD60A, pro = false,
            festivalName = "Durga Puja / Dussehra / Ganesh", region = FestivalRegion.SOUTH_ASIA,
            badge = "🌼 Marigold", countries = setOf("IN", "NP", "BD", "LK"),
            months = setOf(8, 9, 10, 11), shake = 0.0f
        ),
        festFx(
            id = "fest_lohri_bonfire",
            name = "Lohri Bonfire Embers",
            tagline = "Crackling harvest bonfire sparks & golden warmth rising into the winter night",
            type = VfxEffectType.PALM_FIREBALL,
            c1 = 0xFFFF5E1A, c2 = 0xFFFFCA3A, pro = true,
            festivalName = "Lohri / Makar Sankranti", region = FestivalRegion.SOUTH_ASIA,
            badge = "🔥 Lohri", countries = setOf("IN", "PK", "NP"),
            months = setOf(1), startMd = 1 to 10, endMd = 1 to 16, anchorY = 0.72f, scale = 1.32f
        ),
        festFx(
            id = "fest_harvest_sunburst",
            name = "Golden Harvest Sunburst",
            tagline = "Radiant sunlit petals & warm Pongal / Baisakhi golden celebration glow",
            type = VfxEffectType.CONFETTI_PETALS,
            c1 = 0xFFFFC300, c2 = 0xFF18D86A, pro = true,
            festivalName = "Pongal / Baisakhi / Onam", region = FestivalRegion.SOUTH_ASIA,
            badge = "🌾 Harvest", countries = setOf("IN", "LK", "PK"),
            months = setOf(1, 4, 8, 9), shake = 0.0f
        ),
        festFx(
            id = "fest_vesak_lanterns",
            name = "Vesak Glowing Lanterns",
            tagline = "Serene lotus-gold & pastel paper lanterns drifting up into peaceful twilight",
            type = VfxEffectType.FLOATING_LANTERNS,
            c1 = 0xFFFFD166, c2 = 0xFFFF99C8, pro = true,
            festivalName = "Vesak / Sinhala New Year", region = FestivalRegion.SOUTH_ASIA,
            badge = "🇱🇰 Vesak", countries = setOf("LK", "NP", "BT", "MM", "TH"),
            months = setOf(4, 5), shake = 0.0f
        ),
        festFx(
            id = "fest_pohela_boishakh",
            name = "Boishakh Crimson & White Confetti",
            tagline = "Joyful Bengali New Year red-and-white petals & celebratory sparkles",
            type = VfxEffectType.CONFETTI_PETALS,
            c1 = 0xFFFF1E38, c2 = 0xFFFFFFFF, pro = true,
            festivalName = "Pohela Boishakh", region = FestivalRegion.SOUTH_ASIA,
            badge = "🇧🇩 Boishakh", countries = setOf("BD", "IN"),
            months = setOf(4), startMd = 4 to 13, endMd = 4 to 16, shake = 0.0f
        )
    )

    // =========================================================================
    // REGION 2: EAST ASIA (9 Separate Effects)
    // =========================================================================
    private val eastAsiaEffects = listOf(
        festFx(
            id = "fest_lny_firecrackers",
            name = "Crimson Firecracker Burst",
            tagline = "Imperial crimson & gold Lunar New Year fireworks bursting across the sky",
            type = VfxEffectType.FESTIVAL_FIREWORKS,
            c1 = 0xFFFF1E2E, c2 = 0xFFFFD60A, pro = false, featured = true,
            festivalName = "Lunar New Year / Seollal", region = FestivalRegion.EAST_ASIA,
            badge = "🧧 Lunar NY", countries = setOf("CN", "KR", "TW", "HK", "MO", "SG", "MY", "VN"),
            months = setOf(1, 2), shake = 0.24f
        ),
        festFx(
            id = "fest_lny_dragon_aura",
            name = "Golden Dragon Aura",
            tagline = "Blazing crimson & royal-gold dragon energy wrapping dynamically around you",
            type = VfxEffectType.NEON_AURA,
            c1 = 0xFFFF2438, c2 = 0xFFFFD60A, pro = true,
            festivalName = "Spring Festival", region = FestivalRegion.EAST_ASIA,
            badge = "🐉 Dragon", countries = setOf("CN", "TW", "HK", "SG", "MY"),
            months = setOf(1, 2), depth = DepthLayerMode.WRAP_AROUND, shake = 0.12f
        ),
        festFx(
            id = "fest_lny_gold_coins",
            name = "Lucky Gold Coin & Spark Shower",
            tagline = "Cascading prosperity gold coins & festive red sparks raining down",
            type = VfxEffectType.CONFETTI_PETALS,
            c1 = 0xFFFFD60A, c2 = 0xFFFF2438, pro = false,
            festivalName = "Lunar New Year", region = FestivalRegion.EAST_ASIA,
            badge = "🪙 Lucky Gold", countries = setOf("CN", "KR", "TW", "HK", "SG", "VN"),
            months = setOf(1, 2), shake = 0.0f
        ),
        festFx(
            id = "fest_red_sky_lanterns",
            name = "Red Silk Sky Lanterns",
            tagline = "Hundreds of luminous crimson & amber silk lanterns ascending into night sky",
            type = VfxEffectType.FLOATING_LANTERNS,
            c1 = 0xFFFF2E2E, c2 = 0xFFFFC83D, pro = false,
            festivalName = "Lantern Festival", region = FestivalRegion.EAST_ASIA,
            badge = "🏮 Lanterns", countries = setOf("CN", "TW", "HK", "SG"),
            months = setOf(2, 3), shake = 0.0f
        ),
        festFx(
            id = "fest_hanami_sakura",
            name = "Hanami Sakura Drift",
            tagline = "Dreamy Japanese pink cherry blossom petals tumbling gracefully on spring breeze",
            type = VfxEffectType.CONFETTI_PETALS,
            c1 = 0xFFFF9EBB, c2 = 0xFFFFE5EC, pro = false, featured = true,
            festivalName = "Sakura / Hanami", region = FestivalRegion.EAST_ASIA,
            badge = "🇯🇵 Sakura", countries = setOf("JP", "KR", "TW"),
            months = setOf(3, 4), shake = 0.0f
        ),
        festFx(
            id = "fest_mid_autumn_moon",
            name = "Harvest Full Moon Glow",
            tagline = "Radiant golden Mid-Autumn & Chuseok celestial moon halo with twinkling stars",
            type = VfxEffectType.CRESCENT_STARLIGHT,
            c1 = 0xFFFFC857, c2 = 0xFFFFE8A3, pro = true,
            festivalName = "Mid-Autumn / Chuseok / Tsukimi", region = FestivalRegion.EAST_ASIA,
            badge = "🌕 Chuseok", countries = setOf("CN", "KR", "JP", "TW", "HK", "VN"),
            months = setOf(9, 10), anchorY = 0.30f, shake = 0.0f
        ),
        festFx(
            id = "fest_tokyo_hanabi",
            name = "Tokyo Hanabi Willow Burst",
            tagline = "Giant pastel-cyan & sakura-pink Japanese summer matsuri willow fireworks",
            type = VfxEffectType.FESTIVAL_FIREWORKS,
            c1 = 0xFF38E8FF, c2 = 0xFFFF75B5, pro = true,
            festivalName = "Hanabi Matsuri", region = FestivalRegion.EAST_ASIA,
            badge = "🇯🇵 Hanabi", countries = setOf("JP"),
            months = setOf(7, 8), shake = 0.18f
        ),
        festFx(
            id = "fest_tanabata_starlight",
            name = "Tanabata Milky Way Starlight",
            tagline = "Shimmering cyan & violet star festival aurora ribbon across the night sky",
            type = VfxEffectType.CRESCENT_STARLIGHT,
            c1 = 0xFF00E5FF, c2 = 0xFFB845FF, pro = true,
            festivalName = "Tanabata / Obon", region = FestivalRegion.EAST_ASIA,
            badge = "🌌 Tanabata", countries = setOf("JP"),
            months = setOf(7, 8), startMd = 7 to 1, endMd = 7 to 10, anchorY = 0.30f, shake = 0.0f
        ),
        festFx(
            id = "fest_naadam_sparks",
            name = "Steppe Wind & Gold Sparks",
            tagline = "Sweeping Mongolian azure-sky & golden celebration sparks",
            type = VfxEffectType.CONFETTI_PETALS,
            c1 = 0xFF00A8FF, c2 = 0xFFFFD60A, pro = true,
            festivalName = "Naadam Festival", region = FestivalRegion.EAST_ASIA,
            badge = "🇲🇳 Naadam", countries = setOf("MN"),
            months = setOf(7), startMd = 7 to 10, endMd = 7 to 16, shake = 0.0f
        )
    )

    // =========================================================================
    // REGION 3: SOUTHEAST ASIA (7 Separate Effects)
    // =========================================================================
    private val southeastAsiaEffects = listOf(
        festFx(
            id = "fest_songkran_splash",
            name = "Songkran Water Splash Blast",
            tagline = "High-speed crystal water splash bursting with sunlit rainbow mist droplets",
            type = VfxEffectType.WATER_SPLASH_SURGE,
            c1 = 0xFF00D4FF, c2 = 0xFF72EFDD, pro = false, featured = true,
            festivalName = "Songkran / Thingyan", region = FestivalRegion.SOUTHEAST_ASIA,
            badge = "🇹🇭 Songkran", countries = setOf("TH", "MM", "KH", "LA"),
            months = setOf(4), startMd = 4 to 12, endMd = 4 to 17, scale = 1.24f, shake = 0.16f,
            track = TrackingMode.AI_TWO_HANDS, guide = GuideShape.TWO_HAND_ARC
        ),
        festFx(
            id = "fest_yipeng_lanterns",
            name = "Yi Peng Thousand Lanterns",
            tagline = "Magical golden Thai sky lanterns gently floating up into a starry night",
            type = VfxEffectType.FLOATING_LANTERNS,
            c1 = 0xFFFF9F1C, c2 = 0xFFFFE5A3, pro = false, featured = true,
            festivalName = "Loy Krathong / Yi Peng", region = FestivalRegion.SOUTHEAST_ASIA,
            badge = "🇹🇭 Yi Peng", countries = setOf("TH", "LA"),
            months = setOf(11), shake = 0.0f
        ),
        festFx(
            id = "fest_tet_blossoms",
            name = "Tết Apricot & Peach Blossoms",
            tagline = "Festive Vietnamese golden mai & pink đào spring blossoms swirling down",
            type = VfxEffectType.CONFETTI_PETALS,
            c1 = 0xFFFFD60A, c2 = 0xFFFF70A6, pro = false,
            festivalName = "Tết Nguyên Đán", region = FestivalRegion.SOUTHEAST_ASIA,
            badge = "🇻🇳 Tết", countries = setOf("VN"),
            months = setOf(1, 2), shake = 0.0f
        ),
        festFx(
            id = "fest_lebaran_starlight",
            name = "Emerald Ketupat Starlight",
            tagline = "Luminous emerald & gold crescent moon glow celebrating Lebaran & Hari Raya",
            type = VfxEffectType.CRESCENT_STARLIGHT,
            c1 = 0xFF00D67D, c2 = 0xFFFFD666, pro = false,
            festivalName = "Lebaran / Hari Raya", region = FestivalRegion.SOUTHEAST_ASIA,
            badge = "🇮🇩 Lebaran", countries = setOf("ID", "MY", "BN", "SG"),
            months = setOf(3, 4, 5, 6), anchorY = 0.30f, shake = 0.0f
        ),
        festFx(
            id = "fest_parol_starburst",
            name = "Giant Parol Starburst",
            tagline = "Radiant rainbow-lit Filipino Christmas parol lantern aura & golden sparks",
            type = VfxEffectType.MAGIC_CIRCLE,
            c1 = 0xFFFFC300, c2 = 0xFF00E5FF, pro = true,
            festivalName = "Philippine Parol Season", region = FestivalRegion.SOUTHEAST_ASIA,
            badge = "🇵🇭 Parol", countries = setOf("PH"),
            months = setOf(9, 10, 11, 12, 1), scale = 1.24f, anchorY = 0.36f, shake = 0.04f
        ),
        festFx(
            id = "fest_sinulog_confetti",
            name = "Sinulog Fiesta Confetti",
            tagline = "Electric tropical magenta, yellow & turquoise street fiesta confetti storm",
            type = VfxEffectType.CONFETTI_PETALS,
            c1 = 0xFFFF2E93, c2 = 0xFF00F5D4, pro = true,
            festivalName = "Sinulog / Ati-Atihan", region = FestivalRegion.SOUTHEAST_ASIA,
            badge = "🇵🇭 Sinulog", countries = setOf("PH"),
            months = setOf(1), startMd = 1 to 10, endMd = 1 to 24, shake = 0.0f
        ),
        festFx(
            id = "fest_bali_torch_glow",
            name = "Tropical Torch & Frangipani Glow",
            tagline = "Warm flickering island torch embers & golden evening ambience",
            type = VfxEffectType.PALM_FIREBALL,
            c1 = 0xFFFF7A18, c2 = 0xFFFFF3B0, pro = true,
            festivalName = "Bali Galungan / Nyepi Eve", region = FestivalRegion.SOUTHEAST_ASIA,
            badge = "🇮🇩 Bali", countries = setOf("ID", "TL"),
            months = setOf(3, 4), track = TrackingMode.AI_HAND_PALM, guide = GuideShape.PALM_RING
        )
    )

    // =========================================================================
    // REGION 4: MIDDLE EAST, NORTH AFRICA & CENTRAL ASIA (6 Separate Effects)
    // =========================================================================
    private val menaCentralAsiaEffects = listOf(
        festFx(
            id = "fest_ramadan_crescent",
            name = "Ramadan Crescent & Fanous Glow",
            tagline = "Sculpted golden crescent moon, twinkling night stars & serene celestial aurora",
            type = VfxEffectType.CRESCENT_STARLIGHT,
            c1 = 0xFFFFC83D, c2 = 0xFF38E8FF, pro = false, featured = true,
            festivalName = "Ramadan Nights", region = FestivalRegion.MENA_CENTRAL_ASIA,
            badge = "🌙 Ramadan", countries = setOf("SA", "AE", "EG", "TR", "MA", "DZ", "TN", "IQ", "JO", "QA", "KW", "OM", "BH", "LB", "PK", "ID", "BD", "MY"),
            months = setOf(2, 3, 4), anchorY = 0.30f, shake = 0.0f
        ),
        festFx(
            id = "fest_eid_fireworks",
            name = "Eid Mubarak Gold Fireworks",
            tagline = "Royal gold, emerald & sapphire celebratory sky fireworks for Eid nights",
            type = VfxEffectType.FESTIVAL_FIREWORKS,
            c1 = 0xFFFFC83D, c2 = 0xFF00D67D, pro = false, featured = true,
            festivalName = "Eid al-Fitr / Eid al-Adha", region = FestivalRegion.MENA_CENTRAL_ASIA,
            badge = "✨ Eid", countries = setOf("SA", "AE", "EG", "TR", "MA", "DZ", "PK", "ID", "BD", "MY", "QA", "KW", "JO", "OM", "NG", "SN"),
            months = setOf(3, 4, 5, 6), shake = 0.20f
        ),
        festFx(
            id = "fest_eid_sparkler",
            name = "Eid Starlight Sparkler",
            tagline = "Elegant golden light-painting sparkler ribbons dancing around your gesture",
            type = VfxEffectType.SPARKLER_WAND,
            c1 = 0xFFFFD666, c2 = 0xFF00E5B8, pro = true,
            festivalName = "Eid Celebrations", region = FestivalRegion.MENA_CENTRAL_ASIA,
            badge = "🌙 Eid Glow", countries = setOf("SA", "AE", "EG", "TR", "MA", "QA", "KW", "PK", "ID"),
            months = setOf(3, 4, 5, 6), track = TrackingMode.AI_HAND_PALM, guide = GuideShape.PALM_RING, shake = 0.05f
        ),
        festFx(
            id = "fest_nowruz_spring",
            name = "Nowruz Spring Fire & Blossoms",
            tagline = "Radiant Chaharshanbe Suri emerald & golden spring rebirth glow",
            type = VfxEffectType.CONFETTI_PETALS,
            c1 = 0xFF18D86A, c2 = 0xFFFFB703, pro = false,
            festivalName = "Nowruz (Spring Equinox)", region = FestivalRegion.MENA_CENTRAL_ASIA,
            badge = "🌿 Nowruz", countries = setOf("IR", "AZ", "KZ", "UZ", "AF", "TJ", "KG", "TM", "TR"),
            months = setOf(3), startMd = 3 to 15, endMd = 3 to 26, shake = 0.0f
        ),
        festFx(
            id = "fest_hanukkah_sparkler",
            name = "Hanukkah Blue & Gold Sparkler",
            tagline = "Luminous royal-blue & warm golden Festival of Lights sparkler trails",
            type = VfxEffectType.SPARKLER_WAND,
            c1 = 0xFF2E86FF, c2 = 0xFFFFD666, pro = false,
            festivalName = "Hanukkah", region = FestivalRegion.MENA_CENTRAL_ASIA,
            badge = "🕎 Hanukkah", countries = setOf("IL", "US", "CA", "GB", "FR"),
            months = setOf(11, 12), track = TrackingMode.AI_HAND_PALM, guide = GuideShape.PALM_RING, shake = 0.04f
        ),
        festFx(
            id = "fest_dubai_skyline_fireworks",
            name = "Burj Skyline Gold Fireworks",
            tagline = "Luxury champagne-gold & diamond-white towering skyline firework cascades",
            type = VfxEffectType.FESTIVAL_FIREWORKS,
            c1 = 0xFFFFD666, c2 = 0xFFFFFFFF, pro = true,
            festivalName = "Gulf & National Celebrations", region = FestivalRegion.MENA_CENTRAL_ASIA,
            badge = "🇦🇪 Skyline", countries = setOf("AE", "SA", "QA", "KW", "OM", "BH", "EG", "TR"),
            months = setOf(9, 11, 12), shake = 0.22f
        )
    )

    // =========================================================================
    // REGION 5: SUB-SAHARAN AFRICA (4 Separate Effects)
    // =========================================================================
    private val africaEffects = listOf(
        festFx(
            id = "fest_afrobeats_carnival",
            name = "Afrobeats Neon Gold Carnival",
            tagline = "Explosive emerald, gold & electric magenta Detty December party bursts",
            type = VfxEffectType.COLOR_POWDER_BURST,
            c1 = 0xFF00D67D, c2 = 0xFFFFC83D, pro = false, featured = true,
            festivalName = "Detty December / Calabar Carnival", region = FestivalRegion.AFRICA,
            badge = "🇳🇬 Carnival", countries = setOf("NG", "GH", "KE", "ZA", "SN", "CI", "CM"),
            months = setOf(12, 1), scale = 1.24f, shake = 0.18f
        ),
        festFx(
            id = "fest_meskel_bonfire",
            name = "Meskel Golden Bonfire & Daisies",
            tagline = "Warm ceremonial golden Demera bonfire sparks rising into the highlands night",
            type = VfxEffectType.PALM_FIREBALL,
            c1 = 0xFFFFB703, c2 = 0xFFFF6A1A, pro = false,
            festivalName = "Meskel / Timkat", region = FestivalRegion.AFRICA,
            badge = "🇪🇹 Meskel", countries = setOf("ET", "ER"),
            months = setOf(1, 9), anchorY = 0.68f, scale = 1.28f
        ),
        festFx(
            id = "fest_savanna_fireworks",
            name = "Savanna Sunset Firework Crown",
            tagline = "Vibrant Pan-African crimson, gold & emerald aerial fireworks celebration",
            type = VfxEffectType.FESTIVAL_FIREWORKS,
            c1 = 0xFFFFC300, c2 = 0xFF00D67D, pro = true,
            festivalName = "Cape Town Carnival & Heritage", region = FestivalRegion.AFRICA,
            badge = "🇿🇦 Heritage", countries = setOf("ZA", "KE", "TZ", "UG", "GH", "NG", "ZW", "RW"),
            months = setOf(1, 9, 12), shake = 0.22f
        ),
        festFx(
            id = "fest_kwanzaa_candle",
            name = "Kwanzaa Unity Candle Glow",
            tagline = "Warm glowing crimson, emerald & gold unity sparkler aura",
            type = VfxEffectType.SPARKLER_WAND,
            c1 = 0xFFFF2442, c2 = 0xFF18D86A, pro = true,
            festivalName = "Kwanzaa", region = FestivalRegion.AFRICA,
            badge = "🕯️ Kwanzaa", countries = setOf("US", "CA", "GB", "GH", "NG", "KE", "ZA"),
            months = setOf(12, 1), startMd = 12 to 26, endMd = 1 to 1,
            track = TrackingMode.AI_HAND_PALM, guide = GuideShape.PALM_RING, shake = 0.04f
        )
    )

    // =========================================================================
    // REGION 6: EUROPE (9 Separate Effects)
    // =========================================================================
    private val europeEffects = listOf(
        festFx(
            id = "fest_christmas_snow_bokeh",
            name = "Christmas Snowfall & Gold Bokeh",
            tagline = "Cozy winter snow crystals twinkling with warm Christmas tree gold & crimson",
            type = VfxEffectType.MAGICAL_SNOW,
            c1 = 0xFFFFD666, c2 = 0xFFFF2E4C, pro = false, featured = true,
            festivalName = "Christmas & Winter Markets", region = FestivalRegion.EUROPE,
            badge = "🎄 Christmas", countries = emptySet(),
            months = setOf(12), startMd = 12 to 1, endMd = 12 to 26, shake = 0.0f
        ),
        festFx(
            id = "fest_santa_sleigh_trail",
            name = "Santa Magic Sleigh Trail",
            tagline = "Sparkling crimson & golden North Pole stardust arcing across the winter air",
            type = VfxEffectType.SPARKLER_WAND,
            c1 = 0xFFFF2442, c2 = 0xFFFFD666, pro = true,
            festivalName = "Christmas Eve", region = FestivalRegion.EUROPE,
            badge = "🎅 Santa FX", countries = emptySet(),
            months = setOf(12), startMd = 12 to 10, endMd = 12 to 26,
            track = TrackingMode.AI_HAND_PALM, guide = GuideShape.OPEN_FRAME, shake = 0.04f
        ),
        festFx(
            id = "fest_st_patrick_shamrock",
            name = "Emerald Shamrock Burst",
            tagline = "Lucky Irish emerald clover confetti & sparkling pot-of-gold light shimmer",
            type = VfxEffectType.CONFETTI_PETALS,
            c1 = 0xFF00E676, c2 = 0xFFFFD60A, pro = false,
            festivalName = "St. Patrick's Day", region = FestivalRegion.EUROPE,
            badge = "☘️ St. Paddy", countries = setOf("IE", "GB", "US", "CA", "AU"),
            months = setOf(3), startMd = 3 to 14, endMd = 3 to 18, shake = 0.0f
        ),
        festFx(
            id = "fest_venice_masquerade",
            name = "Masquerade Gold Confetti",
            tagline = "Royal Venetian amethyst & metallic gold carnival confetti tumbling in 3D",
            type = VfxEffectType.CONFETTI_PETALS,
            c1 = 0xFF9B5DE5, c2 = 0xFFFFD666, pro = true,
            festivalName = "Venice Carnival / Karneval", region = FestivalRegion.EUROPE,
            badge = "🇮🇹 Carnival", countries = setOf("IT", "DE", "AT", "CH", "BE", "FR"),
            months = setOf(2, 3), shake = 0.0f
        ),
        festFx(
            id = "fest_las_fallas_fire",
            name = "Las Fallas Flame & Spark Shower",
            tagline = "Dramatic Valencian crimson & gold festival firecracker bursts",
            type = VfxEffectType.FESTIVAL_FIREWORKS,
            c1 = 0xFFFF3B24, c2 = 0xFFFFD60A, pro = true,
            festivalName = "Las Fallas / La Tomatina", region = FestivalRegion.EUROPE,
            badge = "🇪🇸 Fallas", countries = setOf("ES", "PT"),
            months = setOf(3, 8), shake = 0.24f
        ),
        festFx(
            id = "fest_kings_day_orange",
            name = "Royal Orange Confetti Storm",
            tagline = "Explosive Dutch Koningsdag vibrant orange powder clouds & street party sparks",
            type = VfxEffectType.COLOR_POWDER_BURST,
            c1 = 0xFFFF7A18, c2 = 0xFFFFD166, pro = true,
            festivalName = "King's Day (Koningsdag)", region = FestivalRegion.EUROPE,
            badge = "🇳🇱 Koningsdag", countries = setOf("NL"),
            months = setOf(4), startMd = 4 to 24, endMd = 4 to 28, scale = 1.22f
        ),
        festFx(
            id = "fest_midsummer_fireflies",
            name = "Midnight Sun & Firefly Glow",
            tagline = "Golden Nordic Midsummer & Kupala twilight lanterns floating over summer nights",
            type = VfxEffectType.FLOATING_LANTERNS,
            c1 = 0xFFFFD166, c2 = 0xFF72EFDD, pro = false,
            festivalName = "Midsummer / Kupala Night", region = FestivalRegion.EUROPE,
            badge = "🇸🇪 Midsummer", countries = setOf("SE", "NO", "FI", "DK", "UA", "PL", "LV", "LT", "EE", "PT"),
            months = setOf(6), startMd = 6 to 18, endMd = 6 to 26, shake = 0.0f
        ),
        festFx(
            id = "fest_bonfire_night",
            name = "Royal Bonfire Crackling Fireworks",
            tagline = "Dense crackling scarlet, sapphire & gold November sky fireworks",
            type = VfxEffectType.FESTIVAL_FIREWORKS,
            c1 = 0xFF3B82F6, c2 = 0xFFFF2E4C, pro = true,
            festivalName = "Bonfire Night / Bastille Day", region = FestivalRegion.EUROPE,
            badge = "🇬🇧 Bonfire", countries = setOf("GB", "FR"),
            months = setOf(7, 11), shake = 0.22f
        ),
        festFx(
            id = "fest_orthodox_sunrise",
            name = "Spring Sunrise Candlelight",
            tagline = "Radiant golden Orthodox Easter & spring sunrise sparkler ribbon glow",
            type = VfxEffectType.SPARKLER_WAND,
            c1 = 0xFFFFC857, c2 = 0xFFFF595E, pro = true,
            festivalName = "Orthodox Easter / Maslenitsa", region = FestivalRegion.EUROPE,
            badge = "🇬🇷 Spring Light", countries = setOf("GR", "UA", "RO", "RS", "BG", "RU", "GE", "CY"),
            months = setOf(3, 4, 5), track = TrackingMode.AI_HAND_PALM, guide = GuideShape.PALM_RING, shake = 0.04f
        )
    )

    // =========================================================================
    // REGION 7: NORTH AMERICA, CENTRAL AMERICA & CARIBBEAN (6 Separate Effects)
    // =========================================================================
    private val americasEffects = listOf(
        festFx(
            id = "fest_halloween_pumpkin",
            name = "Spooky Pumpkin Ember Aura",
            tagline = "Eerie jack-o'-lantern blaze & haunted ultraviolet flames glowing in your palm",
            type = VfxEffectType.PALM_FIREBALL,
            c1 = 0xFFFF6A00, c2 = 0xFF9D4EDD, pro = false, featured = true,
            festivalName = "Halloween", region = FestivalRegion.NORTH_CENTRAL_AMERICA,
            badge = "🎃 Halloween", countries = setOf("US", "CA", "GB", "IE", "AU", "NZ", "MX"),
            months = setOf(10), startMd = 10 to 15, endMd = 10 to 31,
            track = TrackingMode.AI_HAND_PALM, guide = GuideShape.PALM_RING, shake = 0.14f
        ),
        festFx(
            id = "fest_halloween_mist",
            name = "Haunted Bat & Mist Swirl",
            tagline = "Spooky violet-crimson phantom mist with hollow glowing eyes for trick-or-treat reels",
            type = VfxEffectType.GHOST_APPARITION,
            c1 = 0xFF9D4EDD, c2 = 0xFFFF5E1A, pro = true,
            festivalName = "Halloween Night", region = FestivalRegion.NORTH_CENTRAL_AMERICA,
            badge = "👻 Spooky", countries = setOf("US", "CA", "GB", "IE", "MX"),
            months = setOf(10), startMd = 10 to 15, endMd = 10 to 31,
            depth = DepthLayerMode.BEHIND_PERSON, guide = GuideShape.HORROR_CORRIDOR, shake = 0.22f
        ),
        festFx(
            id = "fest_dia_de_muertos",
            name = "Cempasúchil Marigold & Candle Aura",
            tagline = "Vibrant Mexican Aztec marigold petals floating in warm glowing remembrance light",
            type = VfxEffectType.CONFETTI_PETALS,
            c1 = 0xFFFF8800, c2 = 0xFFFF2E93, pro = false, featured = true,
            festivalName = "Día de los Muertos", region = FestivalRegion.NORTH_CENTRAL_AMERICA,
            badge = "🇲🇽 Muertos", countries = setOf("MX", "GT", "SV", "HN", "US"),
            months = setOf(10, 11), startMd = 10 to 28, endMd = 11 to 3, shake = 0.0f
        ),
        festFx(
            id = "fest_july4_fireworks",
            name = "Grand Finale Sky Fireworks",
            tagline = "Colossal red, white & sapphire multi-shell sky finale with booming bass",
            type = VfxEffectType.FESTIVAL_FIREWORKS,
            c1 = 0xFFFF2442, c2 = 0xFF2E86FF, pro = true,
            festivalName = "July 4th / Canada Day / Cinco de Mayo", region = FestivalRegion.NORTH_CENTRAL_AMERICA,
            badge = "🎆 Finale", countries = setOf("US", "CA", "MX"),
            months = setOf(5, 7), startMd = 6 to 28, endMd = 7 to 6, shake = 0.26f
        ),
        festFx(
            id = "fest_mardi_gras_plume",
            name = "Carnival Plume & Color Explosion",
            tagline = "Royal Mardi Gras purple, emerald & gold Caribbean carnival powder burst",
            type = VfxEffectType.COLOR_POWDER_BURST,
            c1 = 0xFF9B5DE5, c2 = 0xFFFFD60A, pro = true,
            festivalName = "Mardi Gras & Caribbean Carnival", region = FestivalRegion.NORTH_CENTRAL_AMERICA,
            badge = "🎭 Carnival", countries = setOf("US", "TT", "JM", "BB", "BS", "DO", "CU", "PR"),
            months = setOf(2, 3, 8), scale = 1.24f, shake = 0.16f
        ),
        festFx(
            id = "fest_autumn_maple",
            name = "Golden Autumn Maple Drift",
            tagline = "Crisp crimson & amber maple leaves drifting gently across Thanksgiving footage",
            type = VfxEffectType.CONFETTI_PETALS,
            c1 = 0xFFE63946, c2 = 0xFFFF9F1C, pro = true,
            festivalName = "Thanksgiving & Autumn", region = FestivalRegion.NORTH_CENTRAL_AMERICA,
            badge = "🍁 Autumn", countries = setOf("CA", "US"),
            months = setOf(10, 11), shake = 0.0f
        )
    )

    // =========================================================================
    // REGION 8: SOUTH AMERICA & OCEANIA (5 Separate Effects)
    // =========================================================================
    private val southAmericaOceaniaEffects = listOf(
        festFx(
            id = "fest_rio_carnaval",
            name = "Rio Samba Gold & Neon Explosion",
            tagline = "Electrifying Brazilian emerald, gold & cyan Carnaval samba energy cloud",
            type = VfxEffectType.COLOR_POWDER_BURST,
            c1 = 0xFF00E676, c2 = 0xFFFFD600, pro = false, featured = true,
            festivalName = "Brazilian Carnaval", region = FestivalRegion.SOUTH_AMERICA_OCEANIA,
            badge = "🇧🇷 Carnaval", countries = setOf("BR", "CO", "AR", "UY", "BO"),
            months = setOf(2, 3), scale = 1.26f, shake = 0.18f
        ),
        festFx(
            id = "fest_festa_junina",
            name = "Festa Junina Sparks & Lanterns",
            tagline = "Warm Brazilian glowing paper lanterns & cozy June festival sparks",
            type = VfxEffectType.FLOATING_LANTERNS,
            c1 = 0xFFFF7A18, c2 = 0xFFFFD60A, pro = true,
            festivalName = "Festa Junina", region = FestivalRegion.SOUTH_AMERICA_OCEANIA,
            badge = "🇧🇷 Junina", countries = setOf("BR"),
            months = setOf(6), shake = 0.0f
        ),
        festFx(
            id = "fest_inti_raymi_sun",
            name = "Incan Solar God Rays",
            tagline = "Majestic golden Andean sun mandala spinning radiantly behind you",
            type = VfxEffectType.MAGIC_CIRCLE,
            c1 = 0xFFFFBE0B, c2 = 0xFFFF5400, pro = true,
            festivalName = "Inti Raymi (Sun Festival)", region = FestivalRegion.SOUTH_AMERICA_OCEANIA,
            badge = "🇵🇪 Inti Raymi", countries = setOf("PE", "EC", "BO", "CL"),
            months = setOf(6), startMd = 6 to 20, endMd = 6 to 26,
            scale = 1.36f, depth = DepthLayerMode.BEHIND_PERSON, guide = GuideShape.FULL_BODY_PORTAL
        ),
        festFx(
            id = "fest_matariki_stars",
            name = "Matariki Nine Stars Aurora",
            tagline = "Shimmering Pacific emerald-violet Māori New Year aurora & 9 luminous stars",
            type = VfxEffectType.CRESCENT_STARLIGHT,
            c1 = 0xFF00F5D4, c2 = 0xFF9B5DE5, pro = false,
            festivalName = "Matariki (Māori New Year)", region = FestivalRegion.SOUTH_AMERICA_OCEANIA,
            badge = "🇳🇿 Matariki", countries = setOf("NZ"),
            months = setOf(6, 7), anchorY = 0.30f, shake = 0.0f
        ),
        festFx(
            id = "fest_sydney_harbour",
            name = "Harbour Bridge Waterfall Fireworks",
            tagline = "Cascading silver-gold & ocean-cyan Southern Hemisphere waterfront fireworks",
            type = VfxEffectType.FESTIVAL_FIREWORKS,
            c1 = 0xFF00E5FF, c2 = 0xFFFFD666, pro = true,
            festivalName = "Harbour NYE & Summer Fest", region = FestivalRegion.SOUTH_AMERICA_OCEANIA,
            badge = "🇦🇺 Harbour", countries = setOf("AU", "NZ", "FJ", "WS"),
            months = setOf(12, 1), shake = 0.22f
        )
    )

    // =========================================================================
    // REGION 9: UNIVERSAL MILESTONES & 195-COUNTRY DYNAMIC PALETTES (5 Effects)
    // =========================================================================
    private val universalEffects = listOf(
        festFx(
            id = "fest_nye_champagne",
            name = "Midnight Champagne Fireworks",
            tagline = "Dazzling gold & silver New Year's Eve countdown fireworks for all 195 nations",
            type = VfxEffectType.FESTIVAL_FIREWORKS,
            c1 = 0xFFFFD666, c2 = 0xFFE8F1FF, pro = false, featured = true,
            festivalName = "New Year's Eve", region = FestivalRegion.UNIVERSAL,
            badge = "🥂 New Year", countries = emptySet(),
            months = setOf(12, 1), startMd = 12 to 27, endMd = 1 to 3, shake = 0.22f,
            motionMatch = MotionMatchScript(
                buildupCue = "Count down out loud: 3... 2... 1...!",
                peakActionCue = "HAPPY NEW YEAR!! Throw hands up as midnight fireworks explode!",
                aftermathCue = "Cheer & pan across your friends under the golden sparks"
            )
        ),
        festFx(
            id = "fest_valentine_roses",
            name = "Rose Petal & Heart Glow",
            tagline = "Romantic crimson rose petals & dreamy golden wedding / Valentine bokeh",
            type = VfxEffectType.CONFETTI_PETALS,
            c1 = 0xFFFF2454, c2 = 0xFFFF99C8, pro = false,
            festivalName = "Valentine's & Weddings", region = FestivalRegion.UNIVERSAL,
            badge = "🌹 Romance", countries = emptySet(),
            months = setOf(2), startMd = 2 to 7, endMd = 2 to 15, shake = 0.0f
        ),
        festFx(
            id = "fest_birthday_popper",
            name = "Birthday Sparkler & Confetti Pop",
            tagline = "Joyful rainbow celebration confetti shower for birthdays & graduations",
            type = VfxEffectType.CONFETTI_PETALS,
            c1 = 0xFFFF2E93, c2 = 0xFF00E5FF, pro = false,
            festivalName = "Birthday & Graduation", region = FestivalRegion.UNIVERSAL,
            badge = "🎂 Birthday", countries = emptySet(),
            months = emptySet(), shake = 0.0f
        ),
        festFx(
            id = "country_custom_fireworks",
            name = "My Country Fireworks",
            tagline = "Aerial sky fireworks auto-tinted in ANY of the 195 countries' celebration colors",
            type = VfxEffectType.FESTIVAL_FIREWORKS,
            c1 = 0xFFFF7A18, c2 = 0xFF18D86A, pro = false, featured = true,
            festivalName = "National Day & Sports", region = FestivalRegion.UNIVERSAL,
            badge = "🌍 195 Nations", countries = emptySet(),
            months = emptySet(), dynamicCountry = true, shake = 0.22f
        ),
        festFx(
            id = "country_custom_confetti",
            name = "Stadium Victory Confetti",
            tagline = "3D tumbling victory confetti in ANY of the 195 countries' colors for sports & pride",
            type = VfxEffectType.CONFETTI_PETALS,
            c1 = 0xFF00E676, c2 = 0xFFFFD600, pro = false,
            festivalName = "World Sports & National Pride", region = FestivalRegion.UNIVERSAL,
            badge = "🏆 Victory", countries = emptySet(),
            months = emptySet(), dynamicCountry = true, shake = 0.0f
        )
    )

    val allFestivalEffects: List<VfxTemplate> =
        southAsiaEffects +
            eastAsiaEffects +
            southeastAsiaEffects +
            menaCentralAsiaEffects +
            africaEffects +
            europeEffects +
            americasEffects +
            southAmericaOceaniaEffects +
            universalEffects

    val festivalStoryboards: List<StoryboardTemplate> = listOf(
        StoryboardTemplate(
            id = "story_festival_of_lights",
            title = "Festival of Lights Reel",
            subtitle = "Cup a golden diya flame, wave a Phuljhari sparkler & finish with Royal Diwali Fireworks",
            accentColorHex = 0xFFFFB703,
            totalDurationLabel = "21s • 3 Diwali Shots",
            shots = listOf(
                StoryboardShot(1, "Light the Diya", "Cup both hands gently around the warm golden palm flame", "fest_diwali_diya", 7),
                StoryboardShot(2, "Sparkler Magic", "Trace glowing golden ribbons through the evening air", "fest_diwali_sparkler", 7),
                StoryboardShot(3, "Sky Finale", "Step back and cheer as Royal Diwali Fireworks light the sky", "fest_diwali_fireworks", 7)
            )
        ),
        StoryboardTemplate(
            id = "story_global_color_splash",
            title = "World Color & Water Fiesta",
            subtitle = "Holi gulal powder explosion, Songkran crystal splash & Rio Samba gold finale",
            accentColorHex = 0xFFFF1E8E,
            totalDurationLabel = "21s • 3 Global Shots",
            shots = listOf(
                StoryboardShot(1, "Holi Burst", "Throw both hands forward to trigger a rainbow gulal explosion", "fest_holi_rainbow", 7),
                StoryboardShot(2, "Songkran Splash", "Jump into a crystal sunlit water burst", "fest_songkran_splash", 7),
                StoryboardShot(3, "Rio Finale", "Dance through electrifying Rio Samba gold & neon clouds", "fest_rio_carnaval", 7)
            )
        ),
        StoryboardTemplate(
            id = "story_nye_world_countdown",
            title = "Midnight World Countdown",
            subtitle = "Floating wish lanterns, Midnight Champagne Fireworks & My Country Victory Confetti",
            accentColorHex = 0xFFFFD666,
            totalDurationLabel = "21s • 3 Celebration Shots",
            shots = listOf(
                StoryboardShot(1, "Release Wishes", "Look skyward as warm wish lanterns rise into the night", "fest_yipeng_lanterns", 7),
                StoryboardShot(2, "Midnight Blast", "Count 3-2-1 as Midnight Champagne Fireworks explode", "fest_nye_champagne", 7),
                StoryboardShot(3, "Victory Cheer", "Celebrate in your country's confetti shower!", "country_custom_confetti", 7)
            )
        )
    )
}
