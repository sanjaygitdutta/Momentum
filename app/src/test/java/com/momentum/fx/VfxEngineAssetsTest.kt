package com.momentum.fx

import com.momentum.fx.domain.DirectorProject
import com.momentum.fx.domain.FestivalRadarEngine
import com.momentum.fx.domain.FestivalRegion
import com.momentum.fx.domain.VfxCatalog
import com.momentum.fx.domain.VfxCategory
import com.momentum.fx.domain.VfxEffectType
import com.momentum.fx.domain.WorldCountryPalettes
import com.momentum.fx.engine.audio.VfxAudioSynthesizer
import com.momentum.fx.engine.gl.VfxShaderSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate
import kotlin.math.abs

class VfxEngineAssetsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `catalog preserves all 104 core and 63 festival effects while adding 36 superhero effects across 10 categories`() {
        val all = VfxCatalog.templates
        assertTrue("Expected 203+ total effects, found ${all.size}", all.size >= 203)
        assertEquals("Every VFX template must have a unique ID", all.size, all.map { it.id }.toSet().size)

        // Verify ALL 104 pre-existing core effects are preserved (zero removed!)
        val coreOnlyCount = all.count {
            it.category != VfxCategory.FESTIVALS && it.category != VfxCategory.SUPERHEROES
        }
        assertEquals("All 104 existing core effects must remain untouched", 104, coreOnlyCount)

        // Verify ALL 63 Festival effects remain untouched (zero removed!)
        val festivalEffects = VfxCatalog.getByCategory(VfxCategory.FESTIVALS)
        assertEquals("All 63 global festival VFX must remain untouched", 63, festivalEffects.size)

        // Verify 36 dedicated Superhero Powers effects were added (10 free, 26 pro)
        val superheroEffects = VfxCatalog.getByCategory(VfxCategory.SUPERHEROES)
        assertEquals("Expected 36 separate superhero VFX", 36, superheroEffects.size)
        assertEquals("Superheroes should have exactly 10 free effects", 10, superheroEffects.count { !it.isPro })
        assertEquals("Festivals should have exactly 10 free effects", 10, festivalEffects.count { !it.isPro })

        // Verify ALL 20 original flagship VFX IDs are 100% preserved (zero removed!)
        val original20Ids = listOf(
            "palm_fireball", "lightning_ball", "laser_sword", "magic_circle", "hold_planet",
            "laser_eyes", "meteor_strike", "tornado_vortex", "ufo_abduction", "flamethrower_jet",
            "ghost_apparition", "orbital_missile", "earthquake_fissure", "poltergeist_static",
            "energy_blast", "arcane_portal", "neon_aura", "cyber_glitch", "cinematic_rain", "magical_snow"
        )
        original20Ids.forEach { origId ->
            assertTrue("Original effect '$origId' must be preserved!", VfxCatalog.findById(origId) != null)
        }

        // Every template must have non-empty MotionMatch director cues & shooting guide instruction
        all.forEach { tpl ->
            assertTrue("Missing guideInstruction for ${tpl.id}", tpl.guideInstruction.isNotBlank())
            assertTrue("Missing buildupCue for ${tpl.id}", tpl.motionMatch.buildupCue.isNotBlank())
            assertTrue("Missing peakActionCue for ${tpl.id}", tpl.motionMatch.peakActionCue.isNotBlank())
            assertTrue("Missing aftermathCue for ${tpl.id}", tpl.motionMatch.aftermathCue.isNotBlank())
        }

        // Exactly 10 core categories: 3 free in each of categories 1-8, 10 free in Festivals, 10 free in Superheroes
        val coreCats = VfxCategory.coreCategories
        assertEquals(10, coreCats.size)
        coreCats.forEach { cat ->
            val inCat = VfxCatalog.getByCategory(cat)
            assertTrue("Category ${cat.label} should have >= 12 effects, found ${inCat.size}", inCat.size >= 12)
            val freeInCat = inCat.count { !it.isPro }
            val expectedFree = when (cat) {
                VfxCategory.FESTIVALS, VfxCategory.SUPERHEROES -> 10
                else -> 3
            }
            assertEquals("Category ${cat.label} free count mismatch", expectedFree, freeInCat)
        }

        // All 37 GPU shader engines (22 core + 7 festival + 8 superhero engines) are exercised
        val coveredTypes = all.map { it.effectType }.toSet()
        assertEquals(37, VfxEffectType.entries.size)
        assertEquals(VfxEffectType.entries.toSet(), coveredTypes)

        // Search and Free-Only filtering work accurately including festival & superhero queries
        val wingMatches = VfxCatalog.searchTemplates("wings")
        assertTrue("Expected multiple wing effects, found ${wingMatches.size}", wingMatches.size >= 5)
        val diwaliMatches = VfxCatalog.searchTemplates("diwali")
        assertTrue("Expected Diwali festival matches, found ${diwaliMatches.size}", diwaliMatches.size >= 3)
        val heroMatches = VfxCatalog.searchTemplates("repulsor")
        assertTrue("Expected Repulsor superhero matches, found ${heroMatches.size}", heroMatches.size >= 2)
        val freeMatches = VfxCatalog.searchTemplates("", VfxCategory.ALL, freeOnly = true)
        assertEquals("Expected exactly 44 free effects total (8x3 + 10 + 10)", 44, freeMatches.size)
        assertTrue(freeMatches.all { !it.isPro })

        // Daily Free Effect rotates deterministically across days and unlocks a Pro effect
        val day1 = VfxCatalog.getDailyFreeEffect(dayOfYear = 100, year = 2026)
        val day2 = VfxCatalog.getDailyFreeEffect(dayOfYear = 101, year = 2026)
        assertTrue(day1.isPro)
        assertTrue(day2.isPro)
        assertTrue("Daily free effect should rotate across consecutive days", day1.id != day2.id)

        // Storyboards reference valid template IDs
        VfxCatalog.storyboards.forEach { sb ->
            assertTrue(sb.shots.isNotEmpty())
            sb.shots.forEach { shot ->
                assertTrue(
                    "Storyboard ${sb.id} references unknown template ${shot.templateId}",
                    VfxCatalog.findById(shot.templateId) != null
                )
            }
        }
    }

    @Test
    fun `glsl shaders build cleanly for all 22 engines with dual colors across camera and export`() {
        val liveShader = VfxShaderSource.buildFragmentShader(useExternalOes = true)
        val exportShader = VfxShaderSource.buildFragmentShader(useExternalOes = false)

        assertTrue(liveShader.contains("#version 300 es"))
        assertTrue(liveShader.contains("samplerExternalOES uTexSampler"))
        assertTrue(liveShader.contains("uniform vec3 uColor2"))
        assertTrue(liveShader.contains("fxPalmFireball"))
        assertTrue(liveShader.contains("fxHoldPlanet"))
        assertTrue(liveShader.contains("fxMeteorStrike"))
        assertTrue(liveShader.contains("fxTornadoVortex"))
        assertTrue(liveShader.contains("fxEarthquakeFissure"))
        assertTrue(liveShader.contains("fxUfoAbduction"))
        assertTrue(liveShader.contains("fxOrbitalMissile"))
        assertTrue(liveShader.contains("fxFlamethrowerJet"))
        assertTrue(liveShader.contains("fxGhostApparition"))
        assertTrue(liveShader.contains("fxPoltergeistStatic"))
        assertTrue(liveShader.contains("fxEnergyWings"))
        assertTrue(liveShader.contains("fxHologramScan"))
        assertTrue(liveShader.contains("fxFestivalFireworks"))
        assertTrue(liveShader.contains("fxFloatingLanterns"))
        assertTrue(liveShader.contains("fxColorPowderBurst"))
        assertTrue(liveShader.contains("fxSparklerWand"))
        assertTrue(liveShader.contains("fxConfettiPetals"))
        assertTrue(liveShader.contains("fxCrescentStarlight"))
        assertTrue(liveShader.contains("fxWaterSplashSurge"))
        assertTrue(liveShader.contains("fxRepulsorBeam"))
        assertTrue(liveShader.contains("fxWebSlinger"))
        assertTrue(liveShader.contains("fxSymbioteTendrils"))
        assertTrue(liveShader.contains("fxVibraniumShield"))
        assertTrue(liveShader.contains("fxInfinityDustSnap"))
        assertTrue(liveShader.contains("fxSpeedforceTrail"))
        assertTrue(liveShader.contains("fxEnergyClaws"))
        assertTrue(liveShader.contains("fxCosmicGauntlet"))
        assertTrue(liveShader.contains("uSplitPos"))

        assertTrue(exportShader.contains("#version 300 es"))
        assertTrue(exportShader.contains("sampler2D uTexSampler"))
        assertTrue(exportShader.contains("uniform vec3 uColor2"))
        assertTrue(exportShader.contains("fxFestivalFireworks"))
        assertTrue(exportShader.contains("fxWaterSplashSurge"))
        assertTrue(exportShader.contains("fxRepulsorBeam"))
        assertTrue(exportShader.contains("fxCosmicGauntlet"))
        assertTrue(exportShader.contains("applyColorLut"))
    }

    @Test
    fun `global 195 country palette and festival radar work accurately across all world regions`() {
        val countries = WorldCountryPalettes.all195Countries
        assertEquals("Must cover all 195 sovereign countries", 195, countries.size)
        assertEquals("Every country ISO code must be unique", 195, countries.map { it.isoCode }.toSet().size)
        countries.forEach { country ->
            assertEquals(2, country.isoCode.length)
            assertTrue(country.flagEmoji.isNotBlank())
        }

        // All 9 cultural/universal festival regions have dedicated effects
        val regionalGroups = FestivalRegion.entries.filter { it != FestivalRegion.ALL && it != FestivalRegion.NEAR_YOU }
        regionalGroups.forEach { reg ->
            val count = VfxCatalog.templates.count { it.festivalMeta?.region == reg }
            assertTrue("Region ${reg.label} should have dedicated festival effects, found $count", count >= 4)
        }

        // Diwali Pro effect unlocks FREE in India during October
        val rangoli = VfxCatalog.findById("fest_diwali_rangoli")!!
        assertTrue(FestivalRadarEngine.isFestivalFreeToday(rangoli, "IN", LocalDate.of(2026, 10, 20)))
        assertFalse(FestivalRadarEngine.isFestivalFreeToday(rangoli, "US", LocalDate.of(2026, 5, 10)))

        // Songkran active in Thailand in April, Carnaval in Brazil in Feb, Matariki in NZ in June
        assertTrue(FestivalRadarEngine.isInActiveWindow(VfxCatalog.findById("fest_songkran_splash")!!, LocalDate.of(2026, 4, 14)))
        assertTrue(FestivalRadarEngine.isInActiveWindow(VfxCatalog.findById("fest_rio_carnaval")!!, LocalDate.of(2026, 2, 18)))
        assertTrue(FestivalRadarEngine.isInActiveWindow(VfxCatalog.findById("fest_matariki_stars")!!, LocalDate.of(2026, 6, 22)))

        // Dynamic 195-country palette resolution tints My Country Fireworks accurately
        val baseFw = VfxCatalog.findById("country_custom_fireworks")!!
        val indiaFw = FestivalRadarEngine.resolveTemplateForCountry(baseFw, "IN")
        val brazilFw = FestivalRadarEngine.resolveTemplateForCountry(baseFw, "BR")
        assertEquals("India Fireworks", indiaFw.name)
        assertEquals("Brazil Fireworks", brazilFw.name)
        assertTrue(indiaFw.defaultColorHex != brazilFw.defaultColorHex)
    }

    @Test
    fun `audio synthesizer generates audible pcm for all 22 effects and valid wav file`() {
        VfxEffectType.entries.forEach { effect ->
            val samples = VfxAudioSynthesizer.generateEffectSamples(effect, durationMs = 500L, volume = 0.8f)
            assertTrue("Samples empty for $effect", samples.size >= 10_000)
            val peak = samples.maxOf { abs(it.toInt()) }
            assertTrue("Synthesized audio too quiet for $effect (peak=$peak)", peak > 1_000)
        }

        val synth = VfxAudioSynthesizer()
        val project = DirectorProject(
            title = "SFX Test",
            vfxLayers = listOf(VfxCatalog.templates.first().toInitialLayer(startTimeMs = 0L, endTimeMs = 1_500L))
        )
        val wavFile = tempFolder.newFile("test_sfx.wav")
        synth.renderProjectSfxToWav(project, wavFile)

        val bytes = wavFile.readBytes()
        assertTrue(bytes.size > 44)
        assertEquals("RIFF", String(bytes.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("WAVE", String(bytes.copyOfRange(8, 12), Charsets.US_ASCII))
    }
}
