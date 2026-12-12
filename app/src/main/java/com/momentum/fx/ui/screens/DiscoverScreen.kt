package com.momentum.fx.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.fx.domain.CameraHudMode
import com.momentum.fx.domain.CountryFestivalPalette
import com.momentum.fx.domain.FestivalRadarEngine
import com.momentum.fx.domain.FestivalRegion
import com.momentum.fx.domain.StoryboardTemplate
import com.momentum.fx.domain.VfxCatalog
import com.momentum.fx.domain.VfxCategory
import com.momentum.fx.domain.VfxTemplate
import com.momentum.fx.domain.WorldCountryPalettes
import com.momentum.fx.ui.MomentumUiState
import com.momentum.fx.ui.components.AnimatedEffectThumb
import com.momentum.fx.ui.components.CinematicAmbientBackdrop
import com.momentum.fx.ui.components.GlassCard
import com.momentum.fx.ui.components.GlowPillBadge
import com.momentum.fx.ui.components.MomentumBrandMark
import com.momentum.fx.ui.components.NeonGradientButton
import com.momentum.fx.ui.components.ResponsiveCenterContainer
import com.momentum.fx.ui.components.SectionHeaderRow
import com.momentum.fx.ui.components.rememberAdaptiveLayoutSpec
import com.momentum.fx.ui.theme.MomentumColors
import com.momentum.fx.ui.theme.MomentumTheme

@Composable
fun DiscoverScreen(
    uiState: MomentumUiState,
    onSelectCategory: (VfxCategory) -> Unit,
    onSelectFestivalRegion: (FestivalRegion) -> Unit = {},
    onSelectCountry: (String) -> Unit = {},
    onLaunchTemplate: (VfxTemplate) -> Unit,
    onTryProFree: (VfxTemplate) -> Unit,
    onLaunchStoryboard: (StoryboardTemplate) -> Unit,
    onImportGalleryVideo: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenPricing: () -> Unit,
    onOpenGuide: () -> Unit = {},
    onQuickLaunchHud: (CameraHudMode) -> Unit = {},
    onQuickLaunchCloneDuel: () -> Unit = {},
    onVoteIdea: (String) -> Unit = {},
    onSubmitIdea: (String, String) -> Unit = { _, _ -> }
) {
    var searchQuery by remember { mutableStateOf("") }
    var freeOnlyFilter by remember { mutableStateOf(false) }
    var showCountryPicker by remember { mutableStateOf(false) }
    val activeCountry = remember(uiState.selectedCountryIso) {
        WorldCountryPalettes.findByIso(uiState.selectedCountryIso)
    }
    val spotlightFestivals = remember(uiState.selectedCountryIso) {
        FestivalRadarEngine.getSpotlightFestivals(
            allTemplates = VfxCatalog.templates,
            countryIso = uiState.selectedCountryIso,
            limit = 6
        )
    }
    val featuredSuperheroes = remember {
        VfxCatalog.getByCategory(VfxCategory.SUPERHEROES)
            .sortedByDescending { if (it.isFeatured) 2 else if (!it.isPro) 1 else 0 }
            .take(8)
    }
    val templates = remember(
        uiState.selectedCategory,
        uiState.selectedFestivalRegion,
        uiState.selectedCountryIso,
        searchQuery,
        freeOnlyFilter
    ) {
        val base = VfxCatalog.searchTemplates(
            query = searchQuery,
            category = uiState.selectedCategory,
            freeOnly = false
        ).filter { tpl ->
            !freeOnlyFilter || !tpl.isPro || uiState.isFestivalFreeNow(tpl)
        }
        if (uiState.selectedCategory == VfxCategory.FESTIVALS) {
            when (uiState.selectedFestivalRegion) {
                FestivalRegion.ALL -> base
                FestivalRegion.NEAR_YOU -> base.filter {
                    FestivalRadarEngine.matchesCountryOrRegion(it, uiState.selectedCountryIso)
                }
                else -> base.filter { it.festivalMeta?.region == uiState.selectedFestivalRegion }
            }
        } else {
            base
        }
    }
    var pendingProTemplate by remember { mutableStateOf<VfxTemplate?>(null) }
    var showIdeaDialog by remember { mutableStateOf(false) }
    var customIdeaText by remember { mutableStateOf("") }
    val activeAccent = Color(uiState.activeAccentHex)
    val adaptive = rememberAdaptiveLayoutSpec()
    val hPad = adaptive.horizontalPadding

    CinematicAmbientBackdrop(accentColor = activeAccent) {
        ResponsiveCenterContainer(maxWidth = adaptive.contentMaxWidth) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(bottom = adaptive.bottomDockSpacer),
                verticalArrangement = Arrangement.spacedBy(if (adaptive.isSmallPhone) 14.dp else 18.dp)
            ) {
                // 1. Sleek Brand Header (Matches Flagship App Icon!)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = hPad, end = hPad, top = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            MomentumBrandMark(size = if (adaptive.isSmallPhone) 36.dp else 40.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "MOMENTUM FX",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontSize = if (adaptive.isSmallPhone) 15.sp else 18.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.3.sp,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${VfxCatalog.templates.size} Live GPU Effects • 10 Studios",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MomentumColors.SurfaceElevated.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, Color(activeCountry.primaryHex).copy(alpha = 0.55f)),
                                modifier = Modifier.clickable { showCountryPicker = true }
                            ) {
                                Text(
                                    text = activeCountry.flagEmoji.ifBlank { activeCountry.isoCode },
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = MomentumColors.SurfaceElevated.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable { onOpenGuide() }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                        contentDescription = "Welcome Tour",
                                        tint = MomentumColors.TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MomentumColors.NeonCyan.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, MomentumColors.NeonCyan.copy(alpha = 0.65f)),
                                modifier = Modifier.clickable { onImportGalleryVideo() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VideoLibrary,
                                        contentDescription = "Import Video",
                                        tint = MomentumColors.NeonCyan,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    if (!adaptive.isSmallPhone) {
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Import",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Responsive Hero Studio Command Deck (Side-by-Side on Tablets/Foldables, Stacked on Phones)
                item {
                    val heroTemplate = uiState.selectedTemplate
                    if (adaptive.isTabletOrWide) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HeroStudioBanner(
                                heroTemplate = heroTemplate,
                                totalFxCount = VfxCatalog.templates.size,
                                compact = false,
                                modifier = Modifier
                                    .weight(1.38f)
                                    .height(236.dp),
                                onLaunchCam = { onLaunchTemplate(heroTemplate) },
                                onOpenStudio = onOpenStudio
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(236.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    QuickFeatureTile(
                                        title = "Clone Duel",
                                        subtitle = "Fight yourself",
                                        icon = Icons.Rounded.Compare,
                                        accent = MomentumColors.PlasmaViolet,
                                        modifier = Modifier.weight(1f).fillMaxSize(),
                                        onClick = onQuickLaunchCloneDuel
                                    )
                                    QuickFeatureTile(
                                        title = "News Prop",
                                        subtitle = "Custom TV HUD",
                                        icon = Icons.Rounded.Newspaper,
                                        accent = MomentumColors.CrimsonLaser,
                                        modifier = Modifier.weight(1f).fillMaxSize(),
                                        onClick = { onQuickLaunchHud(CameraHudMode.BREAKING_NEWS) }
                                    )
                                }
                                Row(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    QuickFeatureTile(
                                        title = "CCTV Cam",
                                        subtitle = "Night vision",
                                        icon = Icons.Rounded.Visibility,
                                        accent = MomentumColors.EmeraldGlow,
                                        modifier = Modifier.weight(1f).fillMaxSize(),
                                        onClick = { onQuickLaunchHud(CameraHudMode.CCTV_SECURITY) }
                                    )
                                    QuickFeatureTile(
                                        title = "Long Edit",
                                        subtitle = "Up to 5 min",
                                        icon = Icons.Rounded.VideoLibrary,
                                        accent = MomentumColors.NeonCyan,
                                        modifier = Modifier.weight(1f).fillMaxSize(),
                                        onClick = onImportGalleryVideo
                                    )
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            HeroStudioBanner(
                                heroTemplate = heroTemplate,
                                totalFxCount = VfxCatalog.templates.size,
                                compact = adaptive.isSmallPhone,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = hPad)
                                    .height(if (adaptive.isSmallPhone) 208.dp else 230.dp),
                                onLaunchCam = { onLaunchTemplate(heroTemplate) },
                                onOpenStudio = onOpenStudio
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = hPad),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuickFeatureTile(
                                    title = "Clone Duel",
                                    subtitle = "Fight self",
                                    icon = Icons.Rounded.Compare,
                                    accent = MomentumColors.PlasmaViolet,
                                    modifier = Modifier.weight(1f),
                                    onClick = onQuickLaunchCloneDuel
                                )
                                QuickFeatureTile(
                                    title = "News Prop",
                                    subtitle = "Custom TV",
                                    icon = Icons.Rounded.Newspaper,
                                    accent = MomentumColors.CrimsonLaser,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onQuickLaunchHud(CameraHudMode.BREAKING_NEWS) }
                                )
                                QuickFeatureTile(
                                    title = "CCTV Cam",
                                    subtitle = "Night cam",
                                    icon = Icons.Rounded.Visibility,
                                    accent = MomentumColors.EmeraldGlow,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onQuickLaunchHud(CameraHudMode.CCTV_SECURITY) }
                                )
                                QuickFeatureTile(
                                    title = "Long Edit",
                                    subtitle = "Up to 5m",
                                    icon = Icons.Rounded.VideoLibrary,
                                    accent = MomentumColors.NeonCyan,
                                    modifier = Modifier.weight(1f),
                                    onClick = onImportGalleryVideo
                                )
                            }
                        }
                    }
                }

            // 4. FREE EFFECT OF THE DAY Golden Spotlight Card
            item {
                val daily = uiState.dailyFreeTemplate
                val dailyAccent = Color(daily.defaultColorHex)
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad),
                    cornerRadius = 22.dp,
                    accentGlow = MomentumColors.ArcaneGold,
                    contentPadding = PaddingValues(13.dp),
                    onClick = { onLaunchTemplate(daily) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.5.dp, MomentumColors.ArcaneGold.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                        ) {
                            AnimatedEffectThumb(template = daily)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CardGiftcard,
                                    contentDescription = null,
                                    tint = MomentumColors.ArcaneGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "FREE EFFECT OF THE DAY • ${uiState.dailyResetLabel}",
                                    color = MomentumColors.ArcaneGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(daily.name, style = MaterialTheme.typography.titleMedium, fontSize = 15.sp)
                            Text(
                                daily.tagline,
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = dailyAccent
                        ) {
                            Text(
                                text = "TRY FREE",
                                color = Color.Black,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // 4.2. Blockbuster Superhero Powers Spotlight Carousel (36 Iconic Hero VFX)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderRow(
                        title = "Superhero Powers Pack",
                        subtitle = "Repulsors, Cosmic Snap, Web-Slinger, Symbiote, Claws & Speedforce",
                        icon = Icons.Rounded.Bolt,
                        iconTint = MomentumColors.NeonCyan,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        trailing = {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MomentumColors.NeonCyan.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, MomentumColors.NeonCyan.copy(alpha = 0.7f)),
                                modifier = Modifier.clickable {
                                    onSelectCategory(VfxCategory.SUPERHEROES)
                                }
                            ) {
                                Text(
                                    text = "All ${VfxCatalog.getByCategory(VfxCategory.SUPERHEROES).size}",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(featuredSuperheroes, key = { it.id }) { tpl ->
                            val unlocked = uiState.isTemplateAccessible(tpl)
                            FestivalSpotlightCard(
                                template = tpl,
                                isFestivalFree = false,
                                isUnlocked = unlocked,
                                onClick = {
                                    if (unlocked) onLaunchTemplate(tpl) else pendingProTemplate = tpl
                                }
                            )
                        }
                    }
                }
            }

            // 4.5. Global Festivals Radar — Celebrating Near You + 195-Country Selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderRow(
                        title = "World Festivals • ${activeCountry.flagEmoji} ${activeCountry.name}",
                        subtitle = "Active local festivals unlock FREE automatically • 195 countries",
                        icon = Icons.Rounded.Celebration,
                        iconTint = Color(activeCountry.primaryHex),
                        modifier = Modifier.padding(horizontal = 16.dp),
                        trailing = {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(activeCountry.primaryHex).copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, Color(activeCountry.primaryHex).copy(alpha = 0.7f)),
                                    modifier = Modifier.clickable { showCountryPicker = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Public,
                                            contentDescription = "Choose Country",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "195",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MomentumColors.SurfaceElevated,
                                    border = BorderStroke(1.dp, MomentumColors.StrokeSubtle),
                                    modifier = Modifier.clickable {
                                        onSelectCategory(VfxCategory.FESTIVALS)
                                        onSelectFestivalRegion(FestivalRegion.ALL)
                                    }
                                ) {
                                    Text(
                                        text = "All 63",
                                        color = MomentumColors.ArcaneGold,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(spotlightFestivals, key = { it.id }) { rawTpl ->
                            val resolved = remember(rawTpl, uiState.selectedCountryIso) {
                                FestivalRadarEngine.resolveTemplateForCountry(rawTpl, uiState.selectedCountryIso)
                            }
                            val unlocked = uiState.isTemplateAccessible(rawTpl)
                            val festFree = uiState.isFestivalFreeNow(rawTpl)
                            FestivalSpotlightCard(
                                template = resolved,
                                isFestivalFree = festFree,
                                isUnlocked = unlocked,
                                onClick = {
                                    if (unlocked) onLaunchTemplate(rawTpl) else pendingProTemplate = resolved
                                }
                            )
                        }
                    }
                }
            }

            // 5. Sleek Search Bar + Free-Only Pill + 9-Category Filter Carousel
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    "Search ${VfxCatalog.templates.size} FX (fire, wings, meteor, ghost...)",
                                    fontSize = 12.sp,
                                    color = MomentumColors.TextMuted
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = MomentumColors.NeonCyan, modifier = Modifier.size(18.dp))
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = MomentumColors.TextSecondary,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable { searchQuery = "" }
                                    )
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (freeOnlyFilter) MomentumColors.EmeraldGlow else MomentumColors.SurfaceGlass,
                            border = BorderStroke(
                                1.dp,
                                if (freeOnlyFilter) MomentumColors.EmeraldGlow else MomentumColors.StrokeSubtle
                            ),
                            modifier = Modifier
                                .height(52.dp)
                                .clickable { freeOnlyFilter = !freeOnlyFilter }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "FREE\n(${VfxCatalog.templates.count { !it.isPro }})",
                                    color = if (freeOnlyFilter) Color.Black else MomentumColors.EmeraldGlow,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 12.sp
                                )
                            }
                        }
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(VfxCategory.entries) { category ->
                            val selected = category == uiState.selectedCategory
                            val catCount = remember(category) { VfxCatalog.getByCategory(category).size }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) activeAccent else MomentumColors.SurfaceGlass,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) Color.White.copy(alpha = 0.5f) else MomentumColors.StrokeSubtle
                                ),
                                modifier = Modifier.clickable { onSelectCategory(category) }
                            ) {
                                Text(
                                    text = "${category.label} ($catCount)",
                                    color = if (selected) Color.Black else MomentumColors.TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    // World Region Sub-Filter Strip when browsing the Festivals category
                    if (uiState.selectedCategory == VfxCategory.FESTIVALS) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(activeCountry.primaryHex).copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, Color(activeCountry.primaryHex)),
                                    modifier = Modifier.clickable { showCountryPicker = true }
                                ) {
                                    Text(
                                        text = "${activeCountry.flagEmoji} ${activeCountry.name} ▾",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            items(FestivalRegion.entries) { region ->
                                val isSel = region == uiState.selectedFestivalRegion
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isSel) MomentumColors.ArcaneGold else MomentumColors.SurfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSel) Color.White.copy(alpha = 0.5f) else MomentumColors.StrokeSubtle
                                    ),
                                    modifier = Modifier.clickable { onSelectFestivalRegion(region) }
                                ) {
                                    Text(
                                        text = region.shortLabel,
                                        color = if (isSel) Color.Black else MomentumColors.TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Responsive Multi-Column VFX Poster Grid (2 cols phone, 3 cols foldable/medium, 4 cols tablet!)
            item {
                SectionHeaderRow(
                    title = "${uiState.selectedCategory.label} (${templates.size})",
                    subtitle = "Tap any live preview to shoot or customize",
                    icon = Icons.Rounded.AutoAwesome,
                    iconTint = activeAccent,
                    modifier = Modifier.padding(horizontal = hPad)
                )
            }

            val cols = adaptive.posterGridColumns
            val chunked = templates.chunked(cols)
            items(chunked) { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { rawTemplate ->
                        val template = remember(rawTemplate, uiState.selectedCountryIso) {
                            FestivalRadarEngine.resolveTemplateForCountry(rawTemplate, uiState.selectedCountryIso)
                        }
                        val unlocked = uiState.isTemplateAccessible(rawTemplate)
                        val isDaily = uiState.isDailyFree(rawTemplate)
                        val isFestivalFree = uiState.isFestivalFreeNow(rawTemplate)
                        VfxPosterCard(
                            template = template,
                            isUnlocked = unlocked,
                            isDailyFree = isDaily,
                            isFestivalFree = isFestivalFree,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (unlocked) {
                                    onLaunchTemplate(rawTemplate)
                                } else {
                                    pendingProTemplate = template
                                }
                            }
                        )
                    }
                    repeat(cols - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            // 7. Mini-Movie Storyboards Film-Strip Carousel
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeaderRow(
                        title = "Mini-Movie Storyboards",
                        subtitle = "Guided multi-scene reels ready to shoot & auto-stitch",
                        icon = Icons.Rounded.Movie,
                        iconTint = MomentumColors.ArcaneGold,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(VfxCatalog.storyboards) { storyboard ->
                            StoryboardPosterCard(
                                storyboard = storyboard,
                                onClick = { onLaunchStoryboard(storyboard) }
                            )
                        }
                    }
                }
            }

            // 8. Community FX Idea Leaderboard
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeaderRow(
                        title = "Vote Next Movie FX Drop",
                        subtitle = "Top-voted fan ideas get built next!",
                        icon = Icons.Rounded.ThumbUp,
                        iconTint = MomentumColors.NeonCyan,
                        trailing = {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MomentumColors.NeonCyan.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, MomentumColors.NeonCyan),
                                modifier = Modifier.clickable { showIdeaDialog = true }
                            ) {
                                Text(
                                    text = "+ Pitch Idea",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    )

                    val maxVotes = (uiState.communityIdeas.maxOfOrNull { it.votes } ?: 1).coerceAtLeast(1)
                    GlassCard(
                        cornerRadius = 20.dp,
                        accentGlow = MomentumColors.NeonCyan,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            uiState.communityIdeas.take(4).forEach { idea ->
                                val barFraction = (idea.votes.toFloat() / maxVotes.toFloat()).coerceIn(0.12f, 1f)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MomentumColors.ObsidianBg.copy(alpha = 0.55f))
                                        .clickable { onVoteIdea(idea.id) }
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(idea.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text(idea.genre, color = MomentumColors.TextMuted, fontSize = 10.sp)
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (idea.userVoted) MomentumColors.NeonCyan else MomentumColors.SurfaceElevated
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.ThumbUp,
                                                    contentDescription = "Upvote",
                                                    tint = if (idea.userVoted) Color.Black else MomentumColors.NeonCyan,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    "${idea.votes}",
                                                    color = if (idea.userVoted) Color.Black else Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(MomentumColors.SurfaceElevated)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(barFraction)
                                                .height(4.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(MomentumColors.NeonCyan, MomentumColors.PlasmaViolet)
                                                    )
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    // 195-Country Celebration & National Palette Picker Dialog
    if (showCountryPicker) {
        CountryPickerDialog(
            selectedIso = uiState.selectedCountryIso,
            onSelectCountry = { country ->
                onSelectCountry(country.isoCode)
                showCountryPicker = false
            },
            onDismiss = { showCountryPicker = false }
        )
    }

    // Pitch a Custom FX Idea Dialog
    if (showIdeaDialog) {
        AlertDialog(
            onDismissRequest = { showIdeaDialog = false },
            containerColor = MomentumColors.SurfaceElevated,
            title = { Text("Pitch Your Movie FX Idea", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = customIdeaText,
                    onValueChange = { customIdeaText = it },
                    label = { Text("e.g. Giant Dragon Flyover, T-Rex Stomp...") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitIdea(customIdeaText, "Community Idea")
                        customIdeaText = ""
                        showIdeaDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MomentumColors.NeonCyan)
                ) {
                    Text("Submit", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showIdeaDialog = false }) {
                    Text("Cancel", color = MomentumColors.TextSecondary)
                }
            }
        )
    }

    // Transparent, Ethical Pro Effect Prompt
    pendingProTemplate?.let { tpl ->
        AlertDialog(
            onDismissRequest = { pendingProTemplate = null },
            containerColor = MomentumColors.SurfaceElevated,
            title = { Text("${tpl.name} (Pro FX)", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Try ${tpl.name} completely free on this project (1 quick reward unlock), or check our fair One-Time & Pro options. Zero hidden charges!",
                    color = MomentumColors.TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onTryProFree(tpl)
                        pendingProTemplate = null
                        onLaunchTemplate(tpl)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MomentumColors.SolarOrange)
                ) {
                    Text("Try Free Now", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingProTemplate = null
                        onOpenPricing()
                    }
                ) {
                    Text("View Fair Plans", color = MomentumColors.NeonCyan)
                }
            }
        )
    }
}

@Composable
private fun HeroStudioBanner(
    heroTemplate: VfxTemplate,
    totalFxCount: Int,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onLaunchCam: () -> Unit,
    onOpenStudio: () -> Unit
) {
    val heroAccent = Color(heroTemplate.defaultColorHex)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.25f),
                        heroAccent.copy(alpha = 0.6f),
                        MomentumColors.NeonCyan.copy(alpha = 0.35f)
                    )
                ),
                shape = RoundedCornerShape(26.dp)
            )
    ) {
        AnimatedEffectThumb(
            template = heroTemplate,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x5505070D),
                            Color(0xAA070B14),
                            Color(0xF2070B14)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (compact) 14.dp else 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlowPillBadge(
                    text = "LIVE 60FPS GPU • AI TRACKING",
                    color = MomentumColors.ArcaneGold
                )
                Text(
                    text = "$totalFxCount FX",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)) {
                Text(
                    text = "Turn Any Video Into\nMovie Magic",
                    style = MaterialTheme.typography.headlineLarge,
                    fontSize = if (compact) 21.sp else 25.sp,
                    lineHeight = if (compact) 25.sp else 30.sp
                )
                Text(
                    text = "Shoot live superpowers, festivals & movie pranks — or edit 5-minute stories & save straight to Gallery.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = if (compact) 11.sp else 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeonGradientButton(
                        text = "Magic Cam",
                        icon = Icons.Rounded.Videocam,
                        startColor = MomentumColors.SolarOrange,
                        endColor = MomentumColors.CrimsonLaser,
                        height = if (compact) 40.dp else 44.dp,
                        modifier = Modifier.weight(1f),
                        onClick = onLaunchCam
                    )
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = Color(0xCC162038),
                        border = BorderStroke(1.dp, MomentumColors.NeonCyan.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(if (compact) 40.dp else 44.dp)
                            .clickable { onOpenStudio() }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Rounded.Movie,
                                contentDescription = null,
                                tint = MomentumColors.NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Studio",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickFeatureTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        accentGlow = accent,
        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 6.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(17.dp))
            }
            Text(title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(subtitle, color = MomentumColors.TextMuted, fontSize = 9.sp, maxLines = 1)
        }
    }
}

@Composable
private fun VfxPosterCard(
    template: VfxTemplate,
    isUnlocked: Boolean,
    isDailyFree: Boolean = false,
    isFestivalFree: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = Color(template.defaultColorHex)
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .aspectRatio(0.80f)
            .clip(shape)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.55f), MomentumColors.StrokeSubtle)
                ),
                shape = shape
            )
            .clickable { onClick() }
    ) {
        // Full-bleed animated VFX artwork
        AnimatedEffectThumb(template = template, modifier = Modifier.fillMaxSize())

        // Bottom dark cinema vignette for legible typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x22000000),
                            Color.Transparent,
                            Color(0x99060911),
                            Color(0xF5060911)
                        )
                    )
                )
        )

        // Top-left category or regional festival micro pill
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xAA080C18),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(9.dp)
        ) {
            Text(
                text = template.festivalMeta?.badgeLabel ?: template.category.label.uppercase(),
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }

        // Top-right Free / Festival Free / Daily Free / Pro pill
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = when {
                isFestivalFree -> MomentumColors.EmeraldGlow.copy(alpha = 0.30f)
                isDailyFree -> MomentumColors.ArcaneGold.copy(alpha = 0.28f)
                !template.isPro -> MomentumColors.EmeraldGlow.copy(alpha = 0.24f)
                isUnlocked -> MomentumColors.NeonCyan.copy(alpha = 0.28f)
                else -> Color(0xAA171D30)
            },
            border = BorderStroke(
                1.dp,
                when {
                    isFestivalFree -> MomentumColors.EmeraldGlow
                    isDailyFree -> MomentumColors.ArcaneGold
                    !template.isPro -> MomentumColors.EmeraldGlow.copy(alpha = 0.65f)
                    isUnlocked -> MomentumColors.NeonCyan
                    else -> MomentumColors.ArcaneGold.copy(alpha = 0.55f)
                }
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(9.dp)
        ) {
            Text(
                text = when {
                    isFestivalFree -> "FEST FREE"
                    isDailyFree -> "FREE TODAY"
                    !template.isPro -> "FREE"
                    isUnlocked -> "UNLOCKED"
                    else -> "PRO"
                },
                color = when {
                    isFestivalFree -> MomentumColors.EmeraldGlow
                    isDailyFree -> MomentumColors.ArcaneGold
                    !template.isPro -> MomentumColors.EmeraldGlow
                    isUnlocked -> MomentumColors.NeonCyan
                    else -> MomentumColors.ArcaneGold
                },
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }

        // Bottom Poster Title + Floating Play Orb
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = template.name,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = template.tagline,
                    color = MomentumColors.TextSecondary,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Launch ${template.name}",
                    tint = Color.Black,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun StoryboardPosterCard(
    storyboard: StoryboardTemplate,
    onClick: () -> Unit
) {
    val accent = Color(storyboard.accentColorHex)
    GlassCard(
        modifier = Modifier.width(264.dp),
        cornerRadius = 20.dp,
        accentGlow = accent,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlowPillBadge(text = storyboard.totalDurationLabel, color = accent)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
            }
            Text(text = storyboard.title, style = MaterialTheme.typography.titleLarge, fontSize = 16.sp)
            Text(
                text = storyboard.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 11.5.sp,
                maxLines = 2
            )
            // Numbered film-strip shot pills
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                storyboard.shots.forEach { shot ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MomentumColors.ObsidianBg.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "${shot.stepNumber}. ${shot.title}",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FestivalSpotlightCard(
    template: VfxTemplate,
    isFestivalFree: Boolean,
    isUnlocked: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(template.defaultColorHex)
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .width(152.dp)
            .height(176.dp)
            .clip(shape)
            .border(1.1.dp, accent.copy(alpha = 0.65f), shape)
            .clickable { onClick() }
    ) {
        AnimatedEffectThumb(template = template, modifier = Modifier.fillMaxSize())
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x33000000), Color.Transparent, Color(0xEE060911))
                    )
                )
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isFestivalFree) MomentumColors.EmeraldGlow else Color(0xBB090D19),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Text(
                text = when {
                    isFestivalFree -> "FREE NOW"
                    template.festivalMeta != null -> template.festivalMeta.badgeLabel
                    !template.isPro -> "HERO FREE"
                    else -> "HERO PRO"
                },
                color = if (isFestivalFree) Color.Black else if (template.festivalMeta == null && !template.isPro) MomentumColors.EmeraldGlow else Color.White,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = template.name,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = template.festivalMeta?.festivalName ?: if (isUnlocked) "Tap to film" else "Try free",
                color = accent,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CountryPickerDialog(
    selectedIso: String,
    onSelectCountry: (CountryFestivalPalette) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val matches = remember(query) { WorldCountryPalettes.searchCountries(query) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MomentumColors.SurfaceElevated,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Choose Celebration Country (195)",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
                Text(
                    "Syncs local festivals & tints My Country Fireworks + Confetti",
                    color = MomentumColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search India, Brazil, Japan, Nigeria...", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MomentumColors.NeonCyan) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(matches, key = { it.isoCode }) { country ->
                        val isSelected = country.isoCode == selectedIso
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) Color(country.primaryHex).copy(alpha = 0.22f) else MomentumColors.ObsidianBg.copy(alpha = 0.65f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) Color(country.primaryHex) else MomentumColors.StrokeSubtle
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectCountry(country) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(country.flagEmoji, fontSize = 20.sp)
                                    Column {
                                        Text(
                                            country.name,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            country.region.label,
                                            color = MomentumColors.TextMuted,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(country.primaryHex))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(country.secondaryHex))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = MomentumColors.NeonCyan, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF05070D, widthDp = 412, heightDp = 915)
@Composable
fun DiscoverScreenPreview() {
    MomentumTheme {
        DiscoverScreen(
            uiState = MomentumUiState(),
            onSelectCategory = {},
            onLaunchTemplate = {},
            onTryProFree = {},
            onLaunchStoryboard = {},
            onImportGalleryVideo = {},
            onOpenStudio = {},
            onOpenPricing = {}
        )
    }
}
