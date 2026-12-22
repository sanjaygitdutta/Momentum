package com.momentum.fx.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.fx.R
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
import com.momentum.fx.ui.components.MomentumBrandMark
import com.momentum.fx.ui.components.NeonGradientButton
import com.momentum.fx.ui.components.ResponsiveCenterContainer
import com.momentum.fx.ui.components.posterDrawableForTemplate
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
        val filtered = if (uiState.selectedCategory == VfxCategory.FESTIVALS) {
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
        // Surface featured blockbuster VFX cleanly near the top when browsing "All"
        if (uiState.selectedCategory == VfxCategory.ALL && searchQuery.isBlank()) {
            filtered.sortedByDescending { if (it.isFeatured) 2 else if (!it.isPro) 1 else 0 }
        } else {
            filtered
        }
    }

    var pendingProTemplate by remember { mutableStateOf<VfxTemplate?>(null) }
    var showIdeaDialog by remember { mutableStateOf(false) }
    var customIdeaText by remember { mutableStateOf("") }
    val adaptive = rememberAdaptiveLayoutSpec()
    val hPad = adaptive.horizontalPadding

    // Ultra-clean obsidian cinema canvas (luxury minimal darkness — no messy neon wash!)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05070D))
    ) {
        ResponsiveCenterContainer(maxWidth = adaptive.contentMaxWidth) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(bottom = adaptive.bottomDockSpacer),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Minimal Luxury Cinema Top Bar
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = hPad, end = hPad, top = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MomentumBrandMark(size = 34.dp)
                            Text(
                                text = "MOMENTUM",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.6.sp
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 195-Country Celebration Selector Pill
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFF121726),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier.clickable { showCountryPicker = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = activeCountry.flagEmoji.ifBlank { activeCountry.isoCode },
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = activeCountry.isoCode,
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Sleek Primary Import Button
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White,
                                modifier = Modifier.clickable { onImportGalleryVideo() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VideoLibrary,
                                        contentDescription = "Import Video",
                                        tint = Color.Black,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Import",
                                        color = Color.Black,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Theatrical Cinema Hero Banner (Compact & Uncluttered so Poster Grid starts fast!)
                item {
                    val daily = uiState.dailyFreeTemplate
                    if (adaptive.isTabletOrWide) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CinemaHeroCard(
                                compact = false,
                                modifier = Modifier
                                    .weight(1.45f)
                                    .height(216.dp),
                                onLaunchCam = { onLaunchTemplate(uiState.selectedTemplate) },
                                onOpenStudio = onOpenStudio
                            )
                            DailySpotlightCard(
                                daily = daily,
                                resetLabel = uiState.dailyResetLabel,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(216.dp),
                                onClick = { onLaunchTemplate(daily) }
                            )
                        }
                    } else {
                        CinemaHeroCard(
                            compact = adaptive.isSmallPhone,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad)
                                .height(if (adaptive.isSmallPhone) 176.dp else 198.dp),
                            onLaunchCam = { onLaunchTemplate(uiState.selectedTemplate) },
                            onOpenStudio = onOpenStudio
                        )
                    }
                }

                // 3. Single Sleek Horizontal Studio Tools & Highlights Pill Strip (Zero Vertical Bloat!)
                item {
                    val daily = uiState.dailyFreeTemplate
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = hPad),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!adaptive.isTabletOrWide) {
                            item {
                                QuickStudioPill(
                                    label = "Free Today: ${daily.name}",
                                    icon = Icons.Rounded.CardGiftcard,
                                    accent = MomentumColors.ArcaneGold,
                                    highlighted = true,
                                    onClick = { onLaunchTemplate(daily) }
                                )
                            }
                        }
                        item {
                            QuickStudioPill(
                                label = "Superheroes (36)",
                                icon = Icons.Rounded.Bolt,
                                accent = MomentumColors.NeonCyan,
                                highlighted = uiState.selectedCategory == VfxCategory.SUPERHEROES,
                                onClick = { onSelectCategory(VfxCategory.SUPERHEROES) }
                            )
                        }
                        item {
                            QuickStudioPill(
                                label = "${activeCountry.flagEmoji} Festivals (63)",
                                icon = Icons.Rounded.Celebration,
                                accent = MomentumColors.SolarOrange,
                                highlighted = uiState.selectedCategory == VfxCategory.FESTIVALS,
                                onClick = {
                                    onSelectCategory(VfxCategory.FESTIVALS)
                                    onSelectFestivalRegion(FestivalRegion.NEAR_YOU)
                                }
                            )
                        }
                        item {
                            QuickStudioPill(
                                label = "Clone Duel",
                                icon = Icons.Rounded.Compare,
                                accent = MomentumColors.PlasmaViolet,
                                onClick = onQuickLaunchCloneDuel
                            )
                        }
                        item {
                            QuickStudioPill(
                                label = "News Prop",
                                icon = Icons.Rounded.Newspaper,
                                accent = MomentumColors.CrimsonLaser,
                                onClick = { onQuickLaunchHud(CameraHudMode.BREAKING_NEWS) }
                            )
                        }
                        item {
                            QuickStudioPill(
                                label = "CCTV Night",
                                icon = Icons.Rounded.Visibility,
                                accent = MomentumColors.EmeraldGlow,
                                onClick = { onQuickLaunchHud(CameraHudMode.CCTV_SECURITY) }
                            )
                        }
                        item {
                            QuickStudioPill(
                                label = "195 Nations",
                                icon = Icons.Rounded.Public,
                                accent = MomentumColors.NeonCyan,
                                onClick = { showCountryPicker = true }
                            )
                        }
                    }
                }

                // 4. Clean Modern Search Bar + Single-Line Free Filter + Sleek Category Tabs
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text(
                                        "Search ${VfxCatalog.templates.size} VFX (fire, repulsor, diwali...)",
                                        fontSize = 12.5.sp,
                                        color = Color(0xFF7B859B),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = Color(0xFF9AA4BA),
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Clear search",
                                            tint = Color.White,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { searchQuery = "" }
                                        )
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color(0xFF101522),
                                    unfocusedContainerColor = Color(0xFF0D121E),
                                    focusedBorderColor = Color.White.copy(alpha = 0.35f),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.09f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            )

                            Surface(
                                shape = RoundedCornerShape(15.dp),
                                color = if (freeOnlyFilter) MomentumColors.EmeraldGlow else Color(0xFF101522),
                                border = BorderStroke(
                                    1.dp,
                                    if (freeOnlyFilter) MomentumColors.EmeraldGlow else Color.White.copy(alpha = 0.12f)
                                ),
                                modifier = Modifier
                                    .height(52.dp)
                                    .clickable { freeOnlyFilter = !freeOnlyFilter }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Free",
                                        color = if (freeOnlyFilter) Color.Black else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        // Sleek Category Tabs (High-Contrast White Pill Active State — Apple / CapCut Style!)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = hPad),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(VfxCategory.entries) { category ->
                                val selected = category == uiState.selectedCategory
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) Color.White else Color(0xFF111624),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) Color.White else Color.White.copy(alpha = 0.08f)
                                    ),
                                    modifier = Modifier.clickable { onSelectCategory(category) }
                                ) {
                                    Text(
                                        text = category.label,
                                        color = if (selected) Color.Black else Color(0xFFB5BFCF),
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        // World Region Sub-Filter Strip (shown cleanly only when browsing Festivals)
                        if (uiState.selectedCategory == VfxCategory.FESTIVALS) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = hPad),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color(activeCountry.primaryHex).copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, Color(activeCountry.primaryHex).copy(alpha = 0.8f)),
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
                                        color = if (isSel) MomentumColors.ArcaneGold else Color(0xFF121726),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSel) MomentumColors.ArcaneGold else Color.White.copy(alpha = 0.08f)
                                        ),
                                        modifier = Modifier.clickable { onSelectFestivalRegion(region) }
                                    ) {
                                        Text(
                                            text = region.shortLabel,
                                            color = if (isSel) Color.Black else Color(0xFFAAB4C8),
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

                // 5. Clean Section Header + Photorealistic Hollywood VFX Poster Grid (Right Above the Fold!)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = if (uiState.selectedCategory == VfxCategory.ALL) "Trending VFX" else uiState.selectedCategory.label,
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.3).sp
                        )
                        Text(
                            text = "${templates.size} effects",
                            color = Color(0xFF8C97AE),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                val cols = adaptive.posterGridColumns
                val chunked = templates.chunked(cols)
                items(chunked) { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad),
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        rowItems.forEach { rawTemplate ->
                            val template = remember(rawTemplate, uiState.selectedCountryIso) {
                                FestivalRadarEngine.resolveTemplateForCountry(rawTemplate, uiState.selectedCountryIso)
                            }
                            val unlocked = uiState.isTemplateAccessible(rawTemplate)
                            val isDaily = uiState.isDailyFree(rawTemplate)
                            val isFestivalFree = uiState.isFestivalFreeNow(rawTemplate)
                            CinemaVfxPosterCard(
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

                // 6. Mini-Movie Storyboards Film-Strip Carousel (Photorealistic Cinema Covers!)
                item {
                    Column(
                        modifier = Modifier.padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "Mini-Movie Storyboards",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "Multi-scene guided reels ready to film & stitch",
                                    color = Color(0xFF8C97AE),
                                    fontSize = 11.5.sp
                                )
                            }
                            Text(
                                text = "${VfxCatalog.storyboards.size} reels",
                                color = MomentumColors.ArcaneGold,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = hPad),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(VfxCatalog.storyboards, key = { it.id }) { storyboard ->
                                StoryboardCinemaCard(
                                    storyboard = storyboard,
                                    onClick = { onLaunchStoryboard(storyboard) }
                                )
                            }
                        }
                    }
                }

                // 7. Compact Community Request Leaderboard
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Request Next FX Drop",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFF141A2B),
                                border = BorderStroke(1.dp, MomentumColors.NeonCyan.copy(alpha = 0.6f)),
                                modifier = Modifier.clickable { showIdeaDialog = true }
                            ) {
                                Text(
                                    text = "+ Pitch Idea",
                                    color = MomentumColors.NeonCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF0D121E),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                uiState.communityIdeas.take(3).forEach { idea ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF141A29))
                                            .clickable { onVoteIdea(idea.id) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(idea.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text(idea.genre, color = Color(0xFF838EA6), fontSize = 10.sp)
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (idea.userVoted) Color.White else Color(0xFF1E263B)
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
                                                    modifier = Modifier.size(11.dp)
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
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 195-Country Celebration Picker Dialog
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
private fun CinemaHeroCard(
    compact: Boolean,
    modifier: Modifier = Modifier,
    onLaunchCam: () -> Unit,
    onOpenStudio: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "hero_zoom")
    val scale by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(8_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
    ) {
        Image(
            painter = painterResource(id = R.drawable.home_hero_banner),
            contentDescription = "Momentum FX Studio",
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0x4405070D),
                            0.42f to Color(0x2805070D),
                            0.74f to Color(0xD805070E),
                            1.00f to Color(0xFA05070D)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (compact) 14.dp else 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xAA070B16),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Text(
                        text = "● LIVE 60FPS GPU",
                        color = MomentumColors.ArcaneGold,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Movie Magic in One Tap",
                    color = Color.White,
                    fontSize = if (compact) 20.sp else 23.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.4).sp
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
                        modifier = Modifier.weight(1.15f),
                        onClick = onLaunchCam
                    )
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = Color(0xB80E1526),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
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
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Studio",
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
private fun DailySpotlightCard(
    daily: VfxTemplate,
    resetLabel: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .border(1.dp, MomentumColors.ArcaneGold.copy(alpha = 0.55f), shape)
            .clickable { onClick() }
    ) {
        AnimatedEffectThumb(template = daily, modifier = Modifier.fillMaxSize())
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x5505070D), Color(0x4405070D), Color(0xF005070D))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MomentumColors.ArcaneGold
            ) {
                Text(
                    text = "FREE TODAY • $resetLabel",
                    color = Color.Black,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(daily.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, maxLines = 1)
                Text(daily.tagline, color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun QuickStudioPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) accent.copy(alpha = 0.18f) else Color(0xFF101522),
        border = BorderStroke(
            1.dp,
            if (highlighted) accent.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.09f)
        ),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

/**
 * Clean, Uncluttered CapCut / Netflix-Grade 4:5 Cinema Poster Card.
 * Real photorealistic Hollywood VFX visual fills 100% of the card with minimal luxury typography.
 */
@Composable
private fun CinemaVfxPosterCard(
    template: VfxTemplate,
    isUnlocked: Boolean,
    isDailyFree: Boolean = false,
    isFestivalFree: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .aspectRatio(0.78f)
            .clip(shape)
            .border(0.9.dp, Color.White.copy(alpha = 0.13f), shape)
            .clickable { onClick() }
    ) {
        // Full-Bleed Photorealistic Hollywood VFX Artwork + Live Shimmer
        AnimatedEffectThumb(template = template, modifier = Modifier.fillMaxSize())

        // Clean bottom cinema vignette for razor-sharp white typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0x3304060B),
                            0.46f to Color.Transparent,
                            0.74f to Color(0xB805070E),
                            1.00f to Color(0xF504060B)
                        )
                    )
                )
        )

        // Optional clean regional flag micro-badge ONLY on Festival cards
        template.festivalMeta?.let { meta ->
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xAA070B16),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = meta.badgeLabel,
                    color = Color.White,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }

        // Single Clean Minimal Top-Right Status Badge
        val badgeText = when {
            isFestivalFree -> "FREE NOW"
            isDailyFree -> "FREE TODAY"
            !template.isPro -> "FREE"
            isUnlocked -> "OPEN"
            else -> "PRO"
        }
        val badgeBg = when {
            isFestivalFree || isDailyFree -> MomentumColors.ArcaneGold
            !template.isPro -> Color(0xBB091814)
            isUnlocked -> Color(0xBB081822)
            else -> Color(0xAA0A0D18)
        }
        val badgeFg = when {
            isFestivalFree || isDailyFree -> Color.Black
            !template.isPro -> MomentumColors.EmeraldGlow
            isUnlocked -> MomentumColors.NeonCyan
            else -> MomentumColors.ArcaneGold
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = badgeBg,
            border = if (isFestivalFree || isDailyFree) null else BorderStroke(0.8.dp, badgeFg.copy(alpha = 0.55f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        ) {
            Text(
                text = badgeText,
                color = badgeFg,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.4.sp,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }

        // Clean Bottom Poster Title + 1-Line Subtitle (Zero Clutter!)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = template.name,
                color = Color.White,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = template.tagline,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 10.sp,
                lineHeight = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StoryboardCinemaCard(
    storyboard: StoryboardTemplate,
    onClick: () -> Unit
) {
    val firstTpl = remember(storyboard.id) {
        storyboard.shots.firstOrNull()?.let { VfxCatalog.findById(it.templateId) }
    }
    val coverRes = remember(firstTpl) {
        firstTpl?.let { posterDrawableForTemplate(it) } ?: R.drawable.home_hero_banner
    }
    val accent = Color(storyboard.accentColorHex)
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = Modifier
            .width(268.dp)
            .height(158.dp)
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.13f), shape)
            .clickable { onClick() }
    ) {
        Image(
            painter = painterResource(id = coverRes),
            contentDescription = storyboard.title,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x6605070D), Color(0xAA060912), Color(0xF505070D))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(13.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xBB080C18),
                    border = BorderStroke(0.8.dp, accent.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = storyboard.totalDurationLabel,
                        color = accent,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(17.dp))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = storyboard.title,
                    color = Color.White,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    storyboard.shots.forEach { shot ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xBB101626),
                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "${shot.stepNumber}. ${shot.title}",
                                color = Color.White.copy(alpha = 0.9f),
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
