package com.momentum.fx.engine.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.SpeedChangingAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.momentum.fx.domain.DirectorProject
import com.momentum.fx.domain.ExportAspectRatio
import com.momentum.fx.domain.VoiceFxPreset
import com.momentum.fx.engine.audio.MomentumVoiceAudioProcessor
import com.momentum.fx.engine.audio.VfxAudioSynthesizer
import com.momentum.fx.engine.audio.VolumeGainAudioProcessor
import com.momentum.fx.engine.gl.MomentumGlEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Running(val progressPercent: Int, val stageLabel: String) : ExportUiState
    data class Success(
        val galleryUri: Uri,
        val localFilePath: String,
        val displayFilename: String,
        val savedLocationLabel: String
    ) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

enum class SocialShareTarget(val label: String, val packageName: String?) {
    TIKTOK("TikTok", "com.zhiliaoapp.musically"),
    INSTAGRAM("Instagram", "com.instagram.android"),
    YOUTUBE("Shorts", "com.google.android.youtube"),
    WHATSAPP("WhatsApp", "com.whatsapp"),
    FACEBOOK("Facebook", "com.facebook.katana"),
    MORE("More...", null)
}

class VideoExportManager(
    private val context: Context,
    private val audioSynthesizer: VfxAudioSynthesizer
) {

    @OptIn(UnstableApi::class)
    suspend fun exportProjectToGallery(
        project: DirectorProject,
        onProgress: (Int, String) -> Unit
    ): ExportUiState {
        if (project.clips.isEmpty()) {
            return ExportUiState.Error(
                "Record a clip in Quick Magic or import a video from your Gallery before exporting."
            )
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeTitle = project.title
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .take(24)
            .ifBlank { "MomentumFX" }
        val fileName = "${safeTitle}_${timestamp}.mp4"

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val tempOutputMp4 = File(exportDir, fileName)
        val tempSfxWav = File(exportDir, "sfx_${timestamp}.wav")

        var activeOverlayBitmap: android.graphics.Bitmap? = null
        return try {
            onProgress(8, "Synthesizing spatial superpower SFX...")
            withContext(Dispatchers.IO) {
                audioSynthesizer.renderProjectSfxToWav(project, tempSfxWav)
            }

            onProgress(15, "Initializing GPU VFX shader pipeline...")
            val useSafeMode = project.exportConfig.safeCompatibilityMode
            val (initialComposition, bmp1) = buildMedia3Composition(project, tempSfxWav, forceSafeMode = useSafeMode)
            activeOverlayBitmap = bmp1

            var exportError = runTransformerOnMain(initialComposition, tempOutputMp4) { pct ->
                val mapped = 15 + ((pct * 75) / 100)
                val stage = when {
                    pct < 40 -> "Rendering OpenGL superpower shaders..."
                    pct < 80 -> "Compositing glow spill, LUTs & transitions..."
                    else -> "Encoding HD video & mixing audio..."
                }
                onProgress(mapped.coerceIn(15, 92), stage)
            }

            // Automatic Safe-Mode Fallback (prevents broken/frozen saves on legacy Android chipsets!)
            if (exportError != null && !useSafeMode) {
                activeOverlayBitmap?.recycle()
                activeOverlayBitmap = null
                onProgress(22, "Hardware encoder busy — switching to Safe Compatibility Mode (720p)...")
                tempOutputMp4.delete()
                val (safeComposition, bmp2) = buildMedia3Composition(project, tempSfxWav, forceSafeMode = true)
                activeOverlayBitmap = bmp2
                exportError = runTransformerOnMain(safeComposition, tempOutputMp4) { pct ->
                    val mapped = 22 + ((pct * 70) / 100)
                    onProgress(mapped.coerceIn(22, 92), "Safe Mode encoding (720p H.264)...")
                }
            }

            if (exportError != null) {
                return ExportUiState.Error(exportError)
            }

            onProgress(95, "Saving directly to Phone Gallery...")
            val galleryUri = withContext(Dispatchers.IO) {
                saveMp4ToPhoneGallery(tempOutputMp4, fileName)
            }

            onProgress(100, "Saved to Gallery!")
            ExportUiState.Success(
                galleryUri = galleryUri,
                localFilePath = tempOutputMp4.absolutePath,
                displayFilename = fileName,
                savedLocationLabel = "Movies/MomentumFX/$fileName"
            )
        } catch (t: Throwable) {
            ExportUiState.Error(t.localizedMessage ?: "Export failed unexpectedly")
        } finally {
            // Play Memory Compliance: always recycle temporary export HUD bitmaps & clean temp audio
            activeOverlayBitmap?.let { bmp -> if (!bmp.isRecycled) bmp.recycle() }
            tempSfxWav.delete()
        }
    }

    @OptIn(UnstableApi::class)
    private fun buildMedia3Composition(
        project: DirectorProject,
        sfxWavFile: File,
        forceSafeMode: Boolean = false
    ): Pair<Composition, android.graphics.Bitmap?> {
        val targetShortEdge = if (forceSafeMode) 720 else project.exportConfig.resolution.shortEdgePx
        val (outW, outH) = when (project.exportConfig.aspectRatio) {
            ExportAspectRatio.VERTICAL_9_16 -> targetShortEdge to (targetShortEdge * 16 / 9)
            ExportAspectRatio.LANDSCAPE_16_9 -> (targetShortEdge * 16 / 9) to targetShortEdge
            ExportAspectRatio.SQUARE_1_1 -> targetShortEdge to targetShortEdge
        }

        val presentation = Presentation.createForWidthAndHeight(
            outW,
            outH,
            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
        )
        val momentumGlEffect = MomentumGlEffect(project)

        val hasSeparateVoiceover = !project.audioMix.voiceoverUriString.isNullOrBlank() &&
            project.audioMix.voiceoverVolume > 0.02f &&
            isAudioUriReadable(project.audioMix.voiceoverUriString)

        val videoItems = project.clips.map { clip ->
            val mediaItem = MediaItem.Builder()
                .setUri(Uri.parse(clip.uriString))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs)
                        .setEndPositionMs(clip.trimEndMs)
                        .build()
                )
                .build()

            val videoEffects = mutableListOf<Effect>(presentation)
            val audioProcessors = mutableListOf<androidx.media3.common.audio.AudioProcessor>()

            // Apply Voice Changer FX to original audio if user didn't record a dedicated voiceover track
            if (!hasSeparateVoiceover && project.audioMix.voiceFx != VoiceFxPreset.ORIGINAL) {
                audioProcessors.add(MomentumVoiceAudioProcessor(project.audioMix.voiceFx))
            }
            if (kotlin.math.abs(project.audioMix.originalVolume - 1.0f) > 0.02f) {
                audioProcessors.add(VolumeGainAudioProcessor(project.audioMix.originalVolume))
            }

            if (kotlin.math.abs(clip.speed - 1.0f) > 0.03f) {
                val speed = clip.speed.coerceIn(0.35f, 2.0f)
                videoEffects.add(SpeedChangeEffect(speed))
                audioProcessors.add(
                    SpeedChangingAudioProcessor(
                        object : androidx.media3.common.audio.SpeedProvider {
                            override fun getSpeed(timeUs: Long): Float = speed
                            override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = androidx.media3.common.C.TIME_UNSET
                        }
                    )
                )
            }

            EditedMediaItem.Builder(mediaItem)
                .setRemoveAudio(project.audioMix.originalVolume <= 0.02f)
                .setEffects(Effects(audioProcessors, videoEffects))
                .build()
        }

        val videoSequence = EditedMediaItemSequence.Builder(videoItems).build()
        val sequences = mutableListOf(videoSequence)

        // Track 2: Synthesized Superpower Spatial SFX
        if (project.audioMix.vfxSfxVolume > 0.02f && project.vfxLayers.any { it.isEnabled } && sfxWavFile.exists()) {
            val sfxItem = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(sfxWavFile)))
                .setRemoveVideo(true)
                .build()
            sequences.add(EditedMediaItemSequence.Builder(listOf(sfxItem)).build())
        }

        // Track 3: Manual Imported Music from Phone Storage (with beat-drop start offset & exact volume gain!)
        val bgmUriStr = project.audioMix.bgmUriString
        if (!bgmUriStr.isNullOrBlank() && project.audioMix.bgmVolume > 0.02f && isAudioUriReadable(bgmUriStr)) {
            val bgmUri = Uri.parse(bgmUriStr)
            val startMs = project.audioMix.bgmStartOffsetMs.coerceAtLeast(0L)
            val totalClipDurationMs = project.clips.sumOf { it.effectiveDurationMs }.coerceAtLeast(1_000L)
            val bgmDurationMs = readAudioDurationMs(bgmUri)
            val safeStart = if (bgmDurationMs > 1_000L) startMs.coerceAtMost(bgmDurationMs - 500L) else startMs
            val safeEnd = if (bgmDurationMs > 1_000L) {
                minOf(bgmDurationMs, safeStart + totalClipDurationMs)
            } else {
                safeStart + totalClipDurationMs
            }

            val bgmMediaBuilder = MediaItem.Builder().setUri(bgmUri)
            if (safeEnd > safeStart + 250L) {
                bgmMediaBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(safeStart)
                        .setEndPositionMs(safeEnd)
                        .build()
                )
            }
            val bgmProcessors = listOf(VolumeGainAudioProcessor(project.audioMix.bgmVolume))
            val bgmItem = EditedMediaItem.Builder(bgmMediaBuilder.build())
                .setRemoveVideo(true)
                .setEffects(Effects(bgmProcessors, emptyList()))
                .build()
            sequences.add(EditedMediaItemSequence.Builder(listOf(bgmItem)).build())
        }

        // Track 4: Recorded Live Voiceover (with Voice Changer FX + exact volume gain!)
        val voUriStr = project.audioMix.voiceoverUriString
        if (hasSeparateVoiceover && !voUriStr.isNullOrBlank()) {
            val voUri = Uri.parse(voUriStr)
            val totalClipDurationMs = project.clips.sumOf { it.effectiveDurationMs }.coerceAtLeast(1_000L)
            val voDur = readAudioDurationMs(voUri)
            val voMediaBuilder = MediaItem.Builder().setUri(voUri)
            if (voDur > totalClipDurationMs + 300L) {
                voMediaBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(0L)
                        .setEndPositionMs(totalClipDurationMs)
                        .build()
                )
            }
            val voProcessors = mutableListOf<androidx.media3.common.audio.AudioProcessor>()
            if (project.audioMix.voiceFx != VoiceFxPreset.ORIGINAL) {
                voProcessors.add(MomentumVoiceAudioProcessor(project.audioMix.voiceFx))
            }
            if (kotlin.math.abs(project.audioMix.voiceoverVolume - 1.0f) > 0.02f) {
                voProcessors.add(VolumeGainAudioProcessor(project.audioMix.voiceoverVolume))
            }
            val voItem = EditedMediaItem.Builder(voMediaBuilder.build())
                .setRemoveVideo(true)
                .setEffects(Effects(voProcessors, emptyList()))
                .build()
            sequences.add(EditedMediaItemSequence.Builder(listOf(voItem)).build())
        }

        val compositionVideoEffects = mutableListOf<Effect>(momentumGlEffect)
        if (!forceSafeMode && project.exportConfig.fps == 30) {
            compositionVideoEffects.add(FrameDropEffect.createDefaultFrameDropEffect(30f))
        }
        val hudBitmap = HudBitmapFactory.createExportOverlayBitmap(project, outW, outH)
        if (hudBitmap != null) {
            compositionVideoEffects.add(
                OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(hudBitmap)))
            )
        }

        val composition = Composition.Builder(sequences)
            .setEffects(Effects(emptyList(), compositionVideoEffects))
            .build()
        return composition to hudBitmap
    }

    private fun isAudioUriReadable(uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        return runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") {
                val f = File(uri.path ?: return@runCatching false)
                f.exists() && f.length() > 256L
            } else {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
            }
        }.getOrDefault(false)
    }

    private fun readAudioDurationMs(uri: Uri): Long {
        val retriever = android.media.MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Throwable) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun runTransformerOnMain(
        composition: Composition,
        outputFile: File,
        onProgress: (Int) -> Unit
    ): String? = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            val mainHandler = Handler(Looper.getMainLooper())
            val progressHolder = ProgressHolder()
            var isDone = false

            lateinit var transformer: Transformer
            val pollRunnable = object : Runnable {
                override fun run() {
                    if (isDone) return
                    val state = transformer.getProgress(progressHolder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress(progressHolder.progress.coerceIn(0, 100))
                    }
                    mainHandler.postDelayed(this, 180L)
                }
            }

            transformer = Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        isDone = true
                        mainHandler.removeCallbacks(pollRunnable)
                        if (continuation.isActive) continuation.resume(null)
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        isDone = true
                        mainHandler.removeCallbacks(pollRunnable)
                        if (continuation.isActive) {
                            continuation.resume(
                                exportException.localizedMessage ?: "Media3 video export failed (code ${exportException.errorCode})"
                            )
                        }
                    }
                })
                .build()

            continuation.invokeOnCancellation {
                isDone = true
                mainHandler.removeCallbacks(pollRunnable)
                transformer.cancel()
            }

            transformer.start(composition, outputFile.absolutePath)
            mainHandler.post(pollRunnable)
        }
    }

    private fun saveMp4ToPhoneGallery(sourceMp4: File, displayName: String): Uri {
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/MomentumFX")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val insertedUri = resolver.insert(collection, contentValues)
        if (insertedUri != null) {
            resolver.openOutputStream(insertedUri)?.use { out ->
                FileInputStream(sourceMp4).use { input ->
                    input.copyTo(out)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                resolver.update(insertedUri, doneValues, null, null)
            }
            return insertedUri
        }

        // Safe fallback using FileProvider if MediaStore insert is unavailable
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            sourceMp4
        )
    }

    fun buildShareIntent(videoUri: Uri, target: SocialShareTarget): Intent {
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, videoUri)
            putExtra(Intent.EXTRA_TEXT, "Made with Momentum FX ⚡")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (target.packageName != null) {
                setPackage(target.packageName)
            }
        }

        val resolved = if (target.packageName != null) {
            context.packageManager.resolveActivity(baseIntent, 0) != null
        } else false

        return if (resolved) {
            baseIntent
        } else {
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "video/mp4"
                    putExtra(Intent.EXTRA_STREAM, videoUri)
                    putExtra(Intent.EXTRA_TEXT, "Made with Momentum FX ⚡")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                },
                "Share your Momentum FX video"
            )
        }
    }
}
