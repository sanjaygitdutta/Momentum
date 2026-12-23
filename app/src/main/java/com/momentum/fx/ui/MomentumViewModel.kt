package com.momentum.fx.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.fx.domain.AudioMixConfig
import com.momentum.fx.domain.CameraHudMode
import com.momentum.fx.domain.ClipTransition
import com.momentum.fx.domain.ColorLutPreset
import com.momentum.fx.domain.CommunityFxIdea
import com.momentum.fx.domain.DepthLayerMode
import com.momentum.fx.domain.DirectorProject
import com.momentum.fx.domain.ExportAspectRatio
import com.momentum.fx.domain.ExportResolution
import com.momentum.fx.domain.FestivalRadarEngine
import com.momentum.fx.domain.FestivalRegion
import com.momentum.fx.domain.ProjectStorageRepository
import com.momentum.fx.domain.StoryboardTemplate
import com.momentum.fx.domain.TrackingMode
import com.momentum.fx.domain.VfxCatalog
import com.momentum.fx.domain.VfxCategory
import com.momentum.fx.domain.VfxKeyframe
import com.momentum.fx.domain.VfxLayer
import com.momentum.fx.domain.VfxPlacementScope
import com.momentum.fx.domain.VfxTemplate
import com.momentum.fx.domain.VoiceFxPreset
import com.momentum.fx.domain.WorldCountryPalettes
import com.momentum.fx.engine.ai.DetectedGesture
import com.momentum.fx.engine.ai.VisionTrackingResult
import com.momentum.fx.engine.audio.HapticFeedbackEngine
import com.momentum.fx.engine.audio.VfxAudioSynthesizer
import com.momentum.fx.engine.export.ExportUiState
import com.momentum.fx.engine.export.SocialShareTarget
import com.momentum.fx.engine.export.VideoExportManager
import com.momentum.fx.engine.media.VideoMetadataHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class MomentumUiState(
    val selectedCategory: VfxCategory = VfxCategory.ALL,
    val selectedFestivalRegion: FestivalRegion = FestivalRegion.ALL,
    val selectedCountryIso: String = WorldCountryPalettes.detectDeviceCountryIso(),
    val selectedTemplate: VfxTemplate = VfxCatalog.templates.first(),
    val activeProject: DirectorProject = DirectorProject(
        title = "Inferno Palm",
        vfxLayers = listOf(VfxCatalog.templates.first().toInitialLayer())
    ),
    val selectedLayerId: String? = null,
    val selectedClipId: String? = null,
    val playheadMs: Long = 0L,
    val manualSeekToken: Int = 0,
    val isPlaying: Boolean = true,
    val splitComparePosition: Float = 1.0f,
    val showShootingGuide: Boolean = false,
    val countdownEnabled: Boolean = false,
    val aiTrackingEnabled: Boolean = true,
    val detectedGesture: DetectedGesture = DetectedGesture.NONE,
    val visionConfidence: Float = 0f,
    val ghostFrameBitmap: Bitmap? = null,
    val showGhostFrame: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val isProUnlocked: Boolean = false,
    val dailyFreeTemplate: VfxTemplate = VfxCatalog.getDailyFreeEffect(),
    val dailyResetLabel: String = VfxCatalog.hoursUntilNextDailyReset(),
    val rewardedTrialTemplateIds: Set<String> = emptySet(),
    val showOnboardingGuide: Boolean = false,
    val communityIdeas: List<CommunityFxIdea> = VfxCatalog.communityIdeas,
    val savedProjects: List<DirectorProject> = emptyList(),
    val exportState: ExportUiState = ExportUiState.Idle,
    val statusBanner: String? = null
) {
    val activeAccentHex: Long
        get() {
            val selectedLayer = activeProject.vfxLayers.firstOrNull { it.id == selectedLayerId }
                ?: activeProject.vfxLayers.firstOrNull()
            return selectedLayer?.colorHex ?: selectedTemplate.defaultColorHex
        }

    fun isDailyFree(template: VfxTemplate): Boolean = template.id == dailyFreeTemplate.id

    fun isFestivalFreeNow(template: VfxTemplate): Boolean =
        template.isPro && FestivalRadarEngine.isFestivalFreeToday(template, selectedCountryIso)

    fun isTemplateAccessible(template: VfxTemplate): Boolean =
        !template.isPro ||
            isProUnlocked ||
            isDailyFree(template) ||
            isFestivalFreeNow(template) ||
            rewardedTrialTemplateIds.contains(template.id)
}

class MomentumViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = ProjectStorageRepository(application)
    private val prefs = application.getSharedPreferences("momentum_fx_prefs", Context.MODE_PRIVATE)
    val audioSynthesizer = VfxAudioSynthesizer()
    val haptics = HapticFeedbackEngine(application)
    val exportManager = VideoExportManager(application, audioSynthesizer)

    private val _uiState = MutableStateFlow(MomentumUiState())
    val uiState: StateFlow<MomentumUiState> = _uiState.asStateFlow()

    private var playbackJob: Job? = null
    private var exportJob: Job? = null

    init {
        val initialLayerId = _uiState.value.activeProject.vfxLayers.firstOrNull()?.id
        val firstRun = !prefs.getBoolean("seen_onboarding_v1", false)
        val savedCountry = prefs.getString("celebration_country_iso", null)
            ?.takeIf { it.length == 2 }
            ?: WorldCountryPalettes.detectDeviceCountryIso()
        _uiState.update {
            it.copy(
                selectedLayerId = initialLayerId,
                selectedCountryIso = savedCountry,
                showOnboardingGuide = firstRun
            )
        }
        refreshSavedProjects()
        startTimelineClock()
    }

    private fun startTimelineClock() {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            while (isActive) {
                delay(33L)
                val current = _uiState.value
                if (current.isPlaying) {
                    val total = current.activeProject.totalDurationMs.coerceAtLeast(1_000L)
                    val next = (current.playheadMs + 33L) % total
                    _uiState.update { it.copy(playheadMs = next) }
                }
            }
        }
    }

    fun selectCategory(category: VfxCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun selectFestivalRegion(region: FestivalRegion) {
        _uiState.update { it.copy(selectedFestivalRegion = region) }
    }

    fun selectCelebrationCountry(isoCode: String) {
        val palette = WorldCountryPalettes.findByIso(isoCode)
        prefs.edit().putString("celebration_country_iso", palette.isoCode).apply()
        haptics.pulseTick()
        _uiState.update {
            it.copy(
                selectedCountryIso = palette.isoCode,
                statusBanner = "${palette.flagEmoji} Celebrating ${palette.name} — local festivals & colors synced!"
            )
        }
    }

    fun selectQuickMagicTemplate(template: VfxTemplate, playAudio: Boolean = false) {
        val resolved = FestivalRadarEngine.resolveTemplateForCountry(template, _uiState.value.selectedCountryIso)
        haptics.pulseTick()
        if (playAudio) {
            audioSynthesizer.playPreviewBurst(resolved.effectType, durationMs = 1_100)
        }
        val currentProject = _uiState.value.activeProject
        val endMs = maxOf(currentProject.totalDurationMs, resolved.defaultDurationMs)
        val newLayer = resolved.toInitialLayer(startTimeMs = 0L, endTimeMs = endMs)
        val updatedProject = currentProject.copy(
            title = resolved.name,
            vfxLayers = listOf(newLayer),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        _uiState.update {
            it.copy(
                selectedTemplate = resolved,
                activeProject = updatedProject,
                selectedLayerId = newLayer.id,
                playheadMs = 0L,
                isPlaying = true,
                exportState = ExportUiState.Idle
            )
        }
    }

    fun unlockTemplateViaRewardedTrial(templateId: String) {
        haptics.pulseSuccess()
        _uiState.update {
            it.copy(
                rewardedTrialTemplateIds = it.rewardedTrialTemplateIds + templateId,
                statusBanner = "Pro FX unlocked for this project!"
            )
        }
    }

    fun startStoryboardProject(storyboard: StoryboardTemplate) {
        haptics.pulseIgnite()
        var cursorMs = 0L
        val countryIso = _uiState.value.selectedCountryIso
        val layers = storyboard.shots.mapNotNull { shot ->
            val rawTpl = VfxCatalog.findById(shot.templateId) ?: return@mapNotNull null
            val tpl = FestivalRadarEngine.resolveTemplateForCountry(rawTpl, countryIso)
            val durMs = shot.suggestedDurationSec * 1_000L
            val layer = tpl.toInitialLayer(startTimeMs = cursorMs, endTimeMs = cursorMs + durMs)
            cursorMs += durMs
            layer
        }
        val project = DirectorProject(
            title = storyboard.title,
            vfxLayers = layers,
            colorLut = ColorLutPreset.BLOCKBUSTER
        )
        _uiState.update {
            it.copy(
                activeProject = project,
                selectedLayerId = layers.firstOrNull()?.id,
                selectedClipId = null,
                playheadMs = 0L,
                isPlaying = true,
                statusBanner = "Loaded storyboard: ${storyboard.title} (${storyboard.shots.size} VFX stages)"
            )
        }
        saveCurrentDraft(silent = true)
    }

    fun importGalleryVideos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val app = getApplication<Application>()
            val importedClips = withContext(Dispatchers.IO) {
                uris.map { uri ->
                    // Persist read permission so saved drafts reopen cleanly even after device restart
                    runCatching {
                        app.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    VideoMetadataHelper.inspectVideoClip(app, uri)
                }
            }
            _uiState.update { state ->
                var project = state.activeProject
                importedClips.forEach { clip ->
                    project = project.addClip(clip)
                }
                val newTotal = project.totalDurationMs
                // Stretch single starter VFX layer cleanly if user imported a longer video
                val stretchedLayers = if (project.vfxLayers.size == 1 && state.activeProject.clips.isEmpty()) {
                    project.vfxLayers.map { it.copy(endTimeMs = newTotal) }
                } else if (project.vfxLayers.isEmpty()) {
                    listOf(state.selectedTemplate.toInitialLayer(startTimeMs = 0L, endTimeMs = newTotal))
                } else {
                    project.vfxLayers
                }
                project = project.copy(vfxLayers = stretchedLayers)
                state.copy(
                    activeProject = project,
                    selectedClipId = importedClips.last().id,
                    selectedLayerId = project.vfxLayers.firstOrNull()?.id,
                    playheadMs = 0L,
                    exportState = ExportUiState.Idle,
                    statusBanner = "Imported ${importedClips.size} video(s) into Director Studio"
                )
            }
            saveCurrentDraft(silent = true)
            haptics.pulseSuccess()
        }
    }

    fun attachRecordedClip(uri: Uri) {
        importGalleryVideos(listOf(uri))
        // Automatically grab compact RGB_565 last frame for Onion-Skin Ghost Frame cuts
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = VideoMetadataHelper.extractLastFrameBitmap(getApplication(), uri)
            if (bmp != null) {
                _uiState.update { it.copy(ghostFrameBitmap = bmp) }
            }
        }
    }

    /**
     * Play Memory Usage Optimization Compliance:
     * Releases references to unused in-memory bitmaps safely and pauses playback/audio on UI hidden.
     */
    fun onUiHidden() {
        audioSynthesizer.stopPreview()
        _uiState.update { state ->
            state.copy(
                isPlaying = false,
                ghostFrameBitmap = if (state.showGhostFrame) state.ghostFrameBitmap else null
            )
        }
    }

    private var lastGesturePulseMs = 0L
    private var lastDetectedGesture = DetectedGesture.NONE
    @Volatile
    private var lastManualDragMs = 0L

    fun onVisionTrackingUpdate(result: VisionTrackingResult) {
        val state = _uiState.value
        if (!state.aiTrackingEnabled) return

        val now = System.currentTimeMillis()
        // Yield gracefully to user touch drag for 3 seconds so AI never fights manual positioning
        val manualOverrideActive = (now - lastManualDragMs) < 3_000L

        // Fire ONE crisp haptic pulse ONLY on a fresh ignition transition (NONE/FIST -> PALM/2-HAND),
        // never repeatedly vibrating every second while holding your hand steady!
        val wasInactive = lastDetectedGesture == DetectedGesture.NONE || lastDetectedGesture == DetectedGesture.FIST_SMOLDER
        val nowActive = result.gesture == DetectedGesture.PALM_IGNITE || result.gesture == DetectedGesture.TWO_HAND_SURGE
        if (wasInactive && nowActive && result.confidence > 0.50f && now - lastGesturePulseMs > 4_000L) {
            lastGesturePulseMs = now
            haptics.pulseIgnite()
        }
        lastDetectedGesture = result.gesture

        val targetLayerId = state.selectedLayerId ?: state.activeProject.vfxLayers.firstOrNull()?.id
        _uiState.update { cur ->
            val updatedProject = if (!manualOverrideActive && targetLayerId != null && result.confidence > 0.22f) {
                cur.activeProject.updateVfxLayer(targetLayerId) { layer ->
                    if (layer.trackingMode == TrackingMode.MANUAL_PIN || layer.trackingMode == TrackingMode.KEYFRAMED) {
                        layer
                    } else {
                        layer.copy(
                            anchorX = result.anchorX,
                            anchorY = result.anchorY,
                            scale = result.suggestedScale.coerceIn(0.6f, 1.9f)
                        )
                    }
                }
            } else {
                cur.activeProject
            }
            cur.copy(
                activeProject = updatedProject,
                detectedGesture = result.gesture,
                visionConfidence = result.confidence
            )
        }
    }

    fun toggleAiTracking() {
        haptics.pulseTick()
        _uiState.update { state ->
            val next = !state.aiTrackingEnabled
            state.copy(
                aiTrackingEnabled = next,
                detectedGesture = if (next) state.detectedGesture else DetectedGesture.NONE,
                statusBanner = if (next) "AI Palm/Eye Vision Tracking ON" else "Manual Drag Mode (AI Tracking OFF)"
            )
        }
    }

    fun toggleGhostFrame() {
        val state = _uiState.value
        haptics.pulseTick()
        if (state.ghostFrameBitmap == null && state.activeProject.clips.isNotEmpty()) {
            val lastClipUri = Uri.parse(state.activeProject.clips.last().uriString)
            viewModelScope.launch(Dispatchers.IO) {
                val bmp = VideoMetadataHelper.extractLastFrameBitmap(getApplication(), lastClipUri)
                _uiState.update {
                    it.copy(
                        ghostFrameBitmap = bmp,
                        showGhostFrame = bmp != null,
                        statusBanner = if (bmp != null) "Onion-Skin Ghost Frame ON — align Take 2!" else "Record or import Take 1 first to capture a Ghost Frame"
                    )
                }
            }
        } else if (state.ghostFrameBitmap == null) {
            _uiState.update {
                it.copy(statusBanner = "Record Take 1 (or import a clip) to capture an Onion-Skin Ghost Frame")
            }
        } else {
            _uiState.update { it.copy(showGhostFrame = !it.showGhostFrame) }
        }
    }

    fun updateHudMode(mode: CameraHudMode) {
        haptics.pulseTick()
        _uiState.update {
            it.copy(
                activeProject = it.activeProject.copy(hudMode = mode),
                statusBanner = "Camera HUD: ${mode.label}"
            )
        }
    }

    fun updateBreakingNews(headline: String, location: String) {
        _uiState.update {
            it.copy(
                activeProject = it.activeProject.copy(
                    breakingNewsHeadline = headline,
                    breakingNewsLocation = location
                )
            )
        }
    }

    fun toggleGroundScorch() {
        haptics.pulseTick()
        _uiState.update {
            val next = !it.activeProject.groundScorchEnabled
            it.copy(activeProject = it.activeProject.copy(groundScorchEnabled = next))
        }
    }

    fun toggleCloneDuelMode() {
        haptics.pulseIgnite()
        _uiState.update { state ->
            val next = !state.activeProject.cloneDuelMode
            state.copy(
                activeProject = state.activeProject.copy(cloneDuelMode = next),
                showGhostFrame = if (next && state.ghostFrameBitmap != null) true else state.showGhostFrame,
                statusBanner = if (next) "Duel Yourself Clone Mode ON — film Left, then Right!" else "Clone Duel Mode OFF"
            )
        }
    }

    fun updateVoiceFx(preset: VoiceFxPreset) {
        haptics.pulseTick()
        _uiState.update {
            it.copy(
                activeProject = it.activeProject.copy(
                    audioMix = it.activeProject.audioMix.copy(voiceFx = preset)
                ),
                statusBanner = "Voice Changer: ${preset.label}"
            )
        }
    }

    fun selectLayer(layerId: String) {
        haptics.pulseTick()
        _uiState.update { it.copy(selectedLayerId = layerId) }
    }

    fun selectClip(clipId: String) {
        haptics.pulseTick()
        _uiState.update { it.copy(selectedClipId = clipId) }
    }

    fun addVfxLayer(template: VfxTemplate) {
        val state = _uiState.value
        if (state.activeProject.vfxLayers.size >= DirectorProject.MAX_VFX_LAYERS) {
            _uiState.update {
                it.copy(statusBanner = "Maximum ${DirectorProject.MAX_VFX_LAYERS} simultaneous VFX layers reached")
            }
            return
        }
        val resolved = FestivalRadarEngine.resolveTemplateForCountry(template, state.selectedCountryIso)
        haptics.pulseIgnite()
        audioSynthesizer.playPreviewBurst(resolved.effectType, durationMs = 950)
        val total = state.activeProject.totalDurationMs
        val start = state.playheadMs.coerceIn(0L, (total - 1_000L).coerceAtLeast(0L))
        val end = minOf(total, start + maxOf(3_000L, total / 2L))
        val layer = resolved.toInitialLayer(startTimeMs = start, endTimeMs = maxOf(start + 1_000L, end))
        val updated = state.activeProject.addVfxLayer(layer)
        _uiState.update {
            it.copy(
                selectedTemplate = resolved,
                activeProject = updated,
                selectedLayerId = layer.id,
                statusBanner = "Added ${resolved.name} layer"
            )
        }
        saveCurrentDraft(silent = true)
    }

    fun removeSelectedLayer(layerId: String) {
        haptics.pulseTick()
        _uiState.update { state ->
            val updated = state.activeProject.removeVfxLayer(layerId)
            state.copy(
                activeProject = updated,
                selectedLayerId = updated.vfxLayers.firstOrNull()?.id
            )
        }
        saveCurrentDraft(silent = true)
    }

    fun updateSelectedLayer(transform: (VfxLayer) -> VfxLayer) {
        val targetId = _uiState.value.selectedLayerId
            ?: _uiState.value.activeProject.vfxLayers.firstOrNull()?.id
            ?: return
        _uiState.update { state ->
            state.copy(activeProject = state.activeProject.updateVfxLayer(targetId, transform))
        }
    }

    fun setSelectedLayerPlacementScope(scope: VfxPlacementScope) {
        haptics.pulseTick()
        updateSelectedLayer { it.withPlacementScope(scope) }
        _uiState.update {
            it.copy(statusBanner = "VFX Target: ${scope.label}")
        }
    }

    fun dragAnchor(deltaX: Float, deltaY: Float) {
        lastManualDragMs = System.currentTimeMillis()
        updateSelectedLayer { layer ->
            layer.copy(
                anchorX = (layer.anchorX + deltaX).coerceIn(0.05f, 0.95f),
                anchorY = (layer.anchorY + deltaY).coerceIn(0.05f, 0.95f)
            )
        }
    }

    fun scaleAndRotateSelectedLayer(scaleFactor: Float, rotationDeltaDeg: Float) {
        lastManualDragMs = System.currentTimeMillis()
        updateSelectedLayer { layer ->
            layer.copy(
                scale = (layer.scale * scaleFactor).coerceIn(0.35f, 2.4f),
                rotationDeg = (layer.rotationDeg + rotationDeltaDeg) % 360f
            )
        }
    }

    fun pinKeyframeAtPlayhead() {
        val state = _uiState.value
        val layer = state.activeProject.vfxLayers.firstOrNull { it.id == state.selectedLayerId }
            ?: state.activeProject.vfxLayers.firstOrNull()
            ?: return
        haptics.pulseTick()
        val kf = VfxKeyframe(
            timeMs = state.playheadMs,
            anchorX = layer.anchorX,
            anchorY = layer.anchorY,
            scale = layer.scale,
            rotationDeg = layer.rotationDeg
        )
        _uiState.update {
            it.copy(
                activeProject = it.activeProject.upsertKeyframe(layer.id, kf),
                statusBanner = "Pinned keyframe at ${"%.1f".format(state.playheadMs / 1000f)}s"
            )
        }
        saveCurrentDraft(silent = true)
    }

    fun trimSelectedClip(startFraction: Float, endFraction: Float) {
        val state = _uiState.value
        val clip = state.activeProject.clips.firstOrNull { it.id == state.selectedClipId } ?: return
        val newStart = (clip.sourceDurationMs * startFraction.coerceIn(0f, 0.9f)).toLong()
        val newEnd = (clip.sourceDurationMs * endFraction.coerceIn(0.1f, 1f)).toLong()
        _uiState.update {
            it.copy(activeProject = it.activeProject.trimClip(clip.id, newStart, newEnd))
        }
    }

    fun splitSelectedClipAtPlayhead() {
        val state = _uiState.value
        val clipId = state.selectedClipId ?: state.activeProject.clips.firstOrNull()?.id ?: return
        var clipStartInTimeline = 0L
        for (c in state.activeProject.clips) {
            if (c.id == clipId) break
            clipStartInTimeline += c.effectiveDurationMs
        }
        val offset = (state.playheadMs - clipStartInTimeline).coerceAtLeast(300L)
        val updated = state.activeProject.splitClipAt(clipId, offset)
        if (updated.clips.size > state.activeProject.clips.size) {
            haptics.pulseIgnite()
            _uiState.update {
                it.copy(
                    activeProject = updated,
                    statusBanner = "Clip split into ${updated.clips.size} segments"
                )
            }
            saveCurrentDraft(silent = true)
        } else {
            _uiState.update {
                it.copy(statusBanner = "Move playhead inside the selected clip to split")
            }
        }
    }

    fun updateSelectedClipSpeed(speed: Float) {
        val clipId = _uiState.value.selectedClipId ?: return
        haptics.pulseTick()
        _uiState.update {
            it.copy(activeProject = it.activeProject.updateClipSpeed(clipId, speed))
        }
    }

    fun updateSelectedClipTransition(transition: ClipTransition) {
        val clipId = _uiState.value.selectedClipId ?: return
        haptics.pulseTick()
        _uiState.update {
            it.copy(activeProject = it.activeProject.updateClipTransition(clipId, transition))
        }
    }

    fun removeClip(clipId: String) {
        haptics.pulseTick()
        _uiState.update { state ->
            val updated = state.activeProject.removeClip(clipId)
            state.copy(
                activeProject = updated,
                selectedClipId = updated.clips.firstOrNull()?.id
            )
        }
        saveCurrentDraft(silent = true)
    }

    fun moveClipLeft(index: Int) {
        if (index <= 0) return
        haptics.pulseTick()
        _uiState.update { it.copy(activeProject = it.activeProject.moveClip(index, index - 1)) }
    }

    fun moveClipRight(index: Int) {
        val last = _uiState.value.activeProject.clips.lastIndex
        if (index < 0 || index >= last) return
        haptics.pulseTick()
        _uiState.update { it.copy(activeProject = it.activeProject.moveClip(index, index + 1)) }
    }

    fun updateProjectTitle(title: String) {
        _uiState.update { it.copy(activeProject = it.activeProject.copy(title = title)) }
    }

    fun updateColorLut(lut: ColorLutPreset) {
        haptics.pulseTick()
        _uiState.update { it.copy(activeProject = it.activeProject.copy(colorLut = lut)) }
    }

    fun updateCameraBrightness(level: Float) {
        val clamped = level.coerceIn(0f, 1f)
        _uiState.update {
            it.copy(activeProject = it.activeProject.copy(cameraBrightness = clamped))
        }
    }

    fun cycleCameraBrightness() {
        haptics.pulseTick()
        _uiState.update { state ->
            val cur = state.activeProject.cameraBrightness
            val (next, label) = when {
                cur < 0.20f -> 0.42f to "☀️ Clear Auto Light"
                cur < 0.65f -> 0.82f to "☀️ Extra Bright (Low-Light Boost)"
                else -> 0.0f to "Natural Camera Exposure"
            }
            state.copy(
                activeProject = state.activeProject.copy(cameraBrightness = next),
                statusBanner = label
            )
        }
    }

    fun updateAudioMix(transform: (AudioMixConfig) -> AudioMixConfig) {
        _uiState.update {
            it.copy(activeProject = it.activeProject.copy(audioMix = transform(it.activeProject.audioMix)))
        }
    }

    fun importCustomMusic(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val displayName = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                var resolvedName: String? = null
                runCatching {
                    app.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            resolvedName = cursor.getString(0)
                        }
                    }
                }
                resolvedName
                    ?.substringBeforeLast('.')
                    ?.take(34)
                    ?.ifBlank { null }
                    ?: "Custom Music"
            }
            haptics.pulseSuccess()
            _uiState.update { state ->
                val cur = state.activeProject.audioMix
                state.copy(
                    activeProject = state.activeProject.copy(
                        audioMix = cur.copy(
                            bgmUriString = uri.toString(),
                            bgmTrackName = displayName,
                            bgmStartOffsetMs = 0L,
                            bgmVolume = cur.bgmVolume.coerceAtLeast(0.55f)
                        ),
                        updatedAtEpochMs = System.currentTimeMillis()
                    ),
                    statusBanner = "🎵 Added music: $displayName"
                )
            }
            saveCurrentDraft(silent = true)
        }
    }

    fun clearCustomMusic() {
        haptics.pulseTick()
        _uiState.update { state ->
            state.copy(
                activeProject = state.activeProject.copy(
                    audioMix = state.activeProject.audioMix.copy(
                        bgmUriString = null,
                        bgmTrackName = "None",
                        bgmStartOffsetMs = 0L
                    )
                ),
                statusBanner = "Removed custom music track"
            )
        }
    }

    fun attachRecordedVoiceover(file: java.io.File, durationSec: Int) {
        haptics.pulseSuccess()
        val label = "Voiceover (${durationSec.coerceAtLeast(1)}s)"
        _uiState.update { state ->
            state.copy(
                activeProject = state.activeProject.copy(
                    audioMix = state.activeProject.audioMix.copy(
                        voiceoverUriString = Uri.fromFile(file).toString(),
                        voiceoverDisplayName = label,
                        voiceoverVolume = 1.0f
                    ),
                    updatedAtEpochMs = System.currentTimeMillis()
                ),
                statusBanner = "🎙️ Saved $label — synced & ready to export!"
            )
        }
        saveCurrentDraft(silent = true)
    }

    fun clearVoiceover() {
        haptics.pulseTick()
        _uiState.update { state ->
            state.copy(
                activeProject = state.activeProject.copy(
                    audioMix = state.activeProject.audioMix.copy(
                        voiceoverUriString = null,
                        voiceoverDisplayName = "None"
                    )
                ),
                statusBanner = "Removed voiceover track"
            )
        }
    }

    fun updateExportConfig(
        aspectRatio: ExportAspectRatio? = null,
        resolution: ExportResolution? = null,
        fps: Int? = null,
        includeWatermark: Boolean? = null,
        safeCompatibilityMode: Boolean? = null,
        breakdownReelMode: Boolean? = null
    ) {
        _uiState.update { state ->
            val cur = state.activeProject.exportConfig
            val next = cur.copy(
                aspectRatio = aspectRatio ?: cur.aspectRatio,
                resolution = resolution ?: cur.resolution,
                fps = fps ?: cur.fps,
                includeWatermark = includeWatermark ?: cur.includeWatermark,
                safeCompatibilityMode = safeCompatibilityMode ?: cur.safeCompatibilityMode,
                breakdownReelMode = breakdownReelMode ?: cur.breakdownReelMode
            )
            state.copy(activeProject = state.activeProject.copy(exportConfig = next))
        }
    }

    fun extendSelectedLayerDuration(addMs: Long) {
        val targetId = _uiState.value.selectedLayerId
            ?: _uiState.value.activeProject.vfxLayers.firstOrNull()?.id
            ?: return
        haptics.pulseTick()
        _uiState.update { state ->
            val updated = state.activeProject.extendLayerDuration(targetId, addMs)
            state.copy(
                activeProject = updated,
                statusBanner = "Extended VFX duration (${"%.0f".format(updated.totalDurationMs / 1000f)}s timeline)"
            )
        }
    }

    fun matchSelectedLayerToFullVideo() {
        val state = _uiState.value
        val targetId = state.selectedLayerId ?: state.activeProject.vfxLayers.firstOrNull()?.id ?: return
        val fullDur = state.activeProject.totalDurationMs.coerceAtLeast(10_000L)
        haptics.pulseTick()
        _uiState.update { cur ->
            cur.copy(
                activeProject = cur.activeProject.updateVfxLayer(targetId) {
                    it.copy(startTimeMs = 0L, endTimeMs = fullDur, loopEffect = true)
                },
                statusBanner = "Effect synced across full ${"%.1f".format(fullDur / 1000f)}s storyline"
            )
        }
    }

    fun dismissOnboardingGuide() {
        prefs.edit().putBoolean("seen_onboarding_v1", true).apply()
        _uiState.update { it.copy(showOnboardingGuide = false) }
    }

    fun openOnboardingGuide() {
        _uiState.update { it.copy(showOnboardingGuide = true) }
    }

    fun toggleVoteIdea(ideaId: String) {
        haptics.pulseTick()
        _uiState.update { state ->
            val updated = state.communityIdeas.map { idea ->
                if (idea.id != ideaId) idea
                else if (idea.userVoted) idea.copy(votes = idea.votes - 1, userVoted = false)
                else idea.copy(votes = idea.votes + 1, userVoted = true)
            }.sortedByDescending { it.votes }
            state.copy(communityIdeas = updated)
        }
    }

    fun submitCustomFxIdea(title: String, genre: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        haptics.pulseSuccess()
        val newIdea = CommunityFxIdea(
            id = "idea_${UUID.randomUUID().toString().take(6)}",
            title = clean,
            genre = genre.ifBlank { "Community Pick" },
            votes = 1,
            userVoted = true
        )
        _uiState.update { state ->
            state.copy(
                communityIdeas = listOf(newIdea) + state.communityIdeas,
                statusBanner = "Idea submitted! Thanks for shaping Momentum FX!"
            )
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        exportJob = null
        _uiState.update {
            it.copy(
                exportState = ExportUiState.Idle,
                statusBanner = "Export cancelled cleanly"
            )
        }
    }

    fun setPlayheadMs(ms: Long) {
        val max = _uiState.value.activeProject.totalDurationMs.coerceAtLeast(1_000L)
        _uiState.update {
            it.copy(
                playheadMs = ms.coerceIn(0L, max),
                manualSeekToken = it.manualSeekToken + 1
            )
        }
    }

    fun togglePlayback() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun setSplitComparePosition(pos: Float) {
        _uiState.update { it.copy(splitComparePosition = pos.coerceIn(0.05f, 1.0f)) }
    }

    fun toggleBeforeAfterSplit() {
        haptics.pulseTick()
        _uiState.update { state ->
            val next = if (state.splitComparePosition > 0.95f) 0.5f else 1.0f
            state.copy(splitComparePosition = next)
        }
    }

    fun toggleShootingGuide() {
        haptics.pulseTick()
        _uiState.update { it.copy(showShootingGuide = !it.showShootingGuide) }
    }

    fun toggleCountdown() {
        haptics.pulseTick()
        _uiState.update { it.copy(countdownEnabled = !it.countdownEnabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        haptics.enabled = enabled
        _uiState.update { it.copy(hapticsEnabled = enabled) }
    }

    fun toggleDemoProMode(enabled: Boolean) {
        haptics.pulseSuccess()
        _uiState.update {
            it.copy(
                isProUnlocked = enabled,
                statusBanner = if (enabled) "Creator Pro unlocked!" else "Switched to Free Tier preview"
            )
        }
    }

    fun previewSelectedLayerSfx() {
        val state = _uiState.value
        val layer = state.activeProject.vfxLayers.firstOrNull { it.id == state.selectedLayerId }
            ?: state.activeProject.vfxLayers.firstOrNull()
        val effectType = layer?.effectType ?: state.selectedTemplate.effectType
        haptics.pulseIgnite()
        audioSynthesizer.playPreviewBurst(effectType, durationMs = 1_400, volume = state.activeProject.audioMix.vfxSfxVolume)
    }

    fun saveCurrentDraft(silent: Boolean = false) {
        val proj = _uiState.value.activeProject.copy(updatedAtEpochMs = System.currentTimeMillis())
        viewModelScope.launch(Dispatchers.IO) {
            storage.saveProject(proj)
            val all = storage.loadAllProjects()
            _uiState.update {
                it.copy(
                    savedProjects = all,
                    statusBanner = if (silent) it.statusBanner else "Draft saved: ${proj.title}"
                )
            }
        }
    }

    fun refreshSavedProjects() {
        viewModelScope.launch(Dispatchers.IO) {
            val all = storage.loadAllProjects()
            _uiState.update { it.copy(savedProjects = all) }
        }
    }

    fun openDraft(project: DirectorProject) {
        haptics.pulseTick()
        _uiState.update {
            it.copy(
                activeProject = project,
                selectedLayerId = project.vfxLayers.firstOrNull()?.id,
                selectedClipId = project.clips.firstOrNull()?.id,
                playheadMs = 0L,
                exportState = ExportUiState.Idle
            )
        }
    }

    fun duplicateDraft(project: DirectorProject) {
        val copy = project.copy(
            id = "proj_${UUID.randomUUID().toString().take(8)}",
            title = "${project.title} Copy",
            updatedAtEpochMs = System.currentTimeMillis()
        )
        viewModelScope.launch(Dispatchers.IO) {
            storage.saveProject(copy)
            val all = storage.loadAllProjects()
            _uiState.update { it.copy(savedProjects = all, statusBanner = "Duplicated project") }
        }
    }

    fun deleteDraft(projectId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            storage.deleteProject(projectId)
            val all = storage.loadAllProjects()
            _uiState.update { it.copy(savedProjects = all, statusBanner = "Deleted draft") }
        }
    }

    fun startExportToGallery() {
        if (exportJob?.isActive == true) return
        val project = _uiState.value.activeProject
        saveCurrentDraft(silent = true)

        exportJob = viewModelScope.launch {
            _uiState.update {
                it.copy(exportState = ExportUiState.Running(5, "Preparing GPU superpower export..."))
            }
            val result = exportManager.exportProjectToGallery(project) { pct, stage ->
                _uiState.update { it.copy(exportState = ExportUiState.Running(pct, stage)) }
            }
            if (result is ExportUiState.Success) {
                haptics.pulseSuccess()
            }
            _uiState.update { it.copy(exportState = result) }
        }
    }

    fun resetExportState() {
        exportJob?.cancel()
        _uiState.update { it.copy(exportState = ExportUiState.Idle) }
    }

    fun buildShareIntent(uri: Uri, target: SocialShareTarget) =
        exportManager.buildShareIntent(uri, target)

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    override fun onCleared() {
        super.onCleared()
        audioSynthesizer.stopPreview()
    }
}
