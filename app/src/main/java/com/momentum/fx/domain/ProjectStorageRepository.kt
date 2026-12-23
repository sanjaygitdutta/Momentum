package com.momentum.fx.domain

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class ProjectStorageRepository(private val projectsDir: File) {

    constructor(context: Context) : this(File(context.filesDir, "projects"))

    init {
        if (!projectsDir.exists()) {
            projectsDir.mkdirs()
        }
    }

    fun saveProject(project: DirectorProject) {
        if (!projectsDir.exists()) projectsDir.mkdirs()
        val target = File(projectsDir, "${project.id}.json")
        target.writeText(toJson(project).toString(2))
    }

    fun loadAllProjects(): List<DirectorProject> {
        if (!projectsDir.exists()) return emptyList()
        return projectsDir.listFiles { file -> file.extension == "json" }
            ?.mapNotNull { file ->
                runCatching { fromJson(JSONObject(file.readText())) }.getOrNull()
            }
            ?.sortedByDescending { it.updatedAtEpochMs }
            ?: emptyList()
    }

    fun loadProject(projectId: String): DirectorProject? {
        val file = File(projectsDir, "$projectId.json")
        if (!file.exists()) return null
        return runCatching { fromJson(JSONObject(file.readText())) }.getOrNull()
    }

    fun deleteProject(projectId: String) {
        File(projectsDir, "$projectId.json").delete()
    }

    companion object {
        fun toJson(project: DirectorProject): JSONObject = JSONObject().apply {
            put("id", project.id)
            put("title", project.title)
            put("updatedAtEpochMs", project.updatedAtEpochMs)
            put("colorLut", project.colorLut.name)
            put("hudMode", project.hudMode.name)
            put("breakingNewsHeadline", project.breakingNewsHeadline)
            put("breakingNewsLocation", project.breakingNewsLocation)
            put("groundScorchEnabled", project.groundScorchEnabled)
            put("cloneDuelMode", project.cloneDuelMode)
            put("cameraBrightness", project.cameraBrightness.toDouble())

            put("clips", JSONArray().apply {
                project.clips.forEach { clip ->
                    put(JSONObject().apply {
                        put("id", clip.id)
                        put("uriString", clip.uriString)
                        put("displayName", clip.displayName)
                        put("sourceDurationMs", clip.sourceDurationMs)
                        put("trimStartMs", clip.trimStartMs)
                        put("trimEndMs", clip.trimEndMs)
                        put("speed", clip.speed.toDouble())
                        put("transitionToNext", clip.transitionToNext.name)
                    })
                }
            })

            put("vfxLayers", JSONArray().apply {
                project.vfxLayers.forEach { layer ->
                    put(JSONObject().apply {
                        put("id", layer.id)
                        put("templateId", layer.templateId)
                        put("name", layer.name)
                        put("effectType", layer.effectType.name)
                        put("startTimeMs", layer.startTimeMs)
                        put("endTimeMs", layer.endTimeMs)
                        put("anchorX", layer.anchorX.toDouble())
                        put("anchorY", layer.anchorY.toDouble())
                        put("scale", layer.scale.toDouble())
                        put("rotationDeg", layer.rotationDeg.toDouble())
                        put("intensity", layer.intensity.toDouble())
                        put("colorHex", layer.colorHex)
                        put("secondaryColorHex", layer.secondaryColorHex)
                        put("glowSpill", layer.glowSpill.toDouble())
                        put("cameraShake", layer.cameraShake.toDouble())
                        put("depthMode", layer.depthMode.name)
                        put("trackingMode", layer.trackingMode.name)
                        put("placementScope", layer.placementScope.name)
                        put("isEnabled", layer.isEnabled)
                        put("loopEffect", layer.loopEffect)
                        put("keyframes", JSONArray().apply {
                            layer.keyframes.forEach { kf ->
                                put(JSONObject().apply {
                                    put("timeMs", kf.timeMs)
                                    put("anchorX", kf.anchorX.toDouble())
                                    put("anchorY", kf.anchorY.toDouble())
                                    put("scale", kf.scale.toDouble())
                                    put("rotationDeg", kf.rotationDeg.toDouble())
                                })
                            }
                        })
                    })
                }
            })

            put("audioMix", JSONObject().apply {
                put("originalVolume", project.audioMix.originalVolume.toDouble())
                put("vfxSfxVolume", project.audioMix.vfxSfxVolume.toDouble())
                put("bgmVolume", project.audioMix.bgmVolume.toDouble())
                put("bgmTrackName", project.audioMix.bgmTrackName)
                project.audioMix.bgmUriString?.let { put("bgmUriString", it) }
                put("bgmStartOffsetMs", project.audioMix.bgmStartOffsetMs)
                project.audioMix.voiceoverUriString?.let { put("voiceoverUriString", it) }
                put("voiceoverDisplayName", project.audioMix.voiceoverDisplayName)
                put("voiceoverVolume", project.audioMix.voiceoverVolume.toDouble())
                put("voiceFx", project.audioMix.voiceFx.name)
            })

            put("exportConfig", JSONObject().apply {
                put("aspectRatio", project.exportConfig.aspectRatio.name)
                put("resolution", project.exportConfig.resolution.name)
                put("fps", project.exportConfig.fps)
                put("includeWatermark", project.exportConfig.includeWatermark)
                put("safeCompatibilityMode", project.exportConfig.safeCompatibilityMode)
                put("breakdownReelMode", project.exportConfig.breakdownReelMode)
            })
        }

        fun fromJson(json: JSONObject): DirectorProject {
            val clipsArr = json.optJSONArray("clips") ?: JSONArray()
            val clips = buildList {
                for (i in 0 until clipsArr.length()) {
                    val obj = clipsArr.getJSONObject(i)
                    val srcDur = obj.optLong("sourceDurationMs", 5_000L)
                    add(
                        VideoClipItem(
                            id = obj.getString("id"),
                            uriString = obj.getString("uriString"),
                            displayName = obj.optString("displayName", "Clip ${i + 1}"),
                            sourceDurationMs = srcDur,
                            trimStartMs = obj.optLong("trimStartMs", 0L),
                            trimEndMs = obj.optLong("trimEndMs", srcDur),
                            speed = obj.optDouble("speed", 1.0).toFloat(),
                            transitionToNext = runCatching {
                                ClipTransition.valueOf(obj.optString("transitionToNext", "NONE"))
                            }.getOrDefault(ClipTransition.NONE)
                        )
                    )
                }
            }

            val layersArr = json.optJSONArray("vfxLayers") ?: JSONArray()
            val layers = buildList {
                for (i in 0 until layersArr.length()) {
                    val obj = layersArr.getJSONObject(i)
                    val kfsArr = obj.optJSONArray("keyframes") ?: JSONArray()
                    val keyframes = buildList {
                        for (k in 0 until kfsArr.length()) {
                            val kObj = kfsArr.getJSONObject(k)
                            add(
                                VfxKeyframe(
                                    timeMs = kObj.getLong("timeMs"),
                                    anchorX = kObj.getDouble("anchorX").toFloat(),
                                    anchorY = kObj.getDouble("anchorY").toFloat(),
                                    scale = kObj.optDouble("scale", 1.0).toFloat(),
                                    rotationDeg = kObj.optDouble("rotationDeg", 0.0).toFloat()
                                )
                            )
                        }
                    }
                    add(
                        VfxLayer(
                            id = obj.getString("id"),
                            templateId = obj.optString("templateId", "palm_fireball"),
                            name = obj.optString("name", "VFX Layer"),
                            effectType = runCatching {
                                VfxEffectType.valueOf(obj.getString("effectType"))
                            }.getOrDefault(VfxEffectType.PALM_FIREBALL),
                            startTimeMs = obj.optLong("startTimeMs", 0L),
                            endTimeMs = obj.optLong("endTimeMs", 8_000L),
                            anchorX = obj.optDouble("anchorX", 0.5).toFloat(),
                            anchorY = obj.optDouble("anchorY", 0.5).toFloat(),
                            scale = obj.optDouble("scale", 1.0).toFloat(),
                            rotationDeg = obj.optDouble("rotationDeg", 0.0).toFloat(),
                            intensity = obj.optDouble("intensity", 0.92).toFloat(),
                            colorHex = obj.optLong("colorHex", 0xFFFF6A1A),
                            secondaryColorHex = obj.optLong("secondaryColorHex", 0xFFFFD056),
                            glowSpill = obj.optDouble("glowSpill", 0.6).toFloat(),
                            cameraShake = obj.optDouble("cameraShake", 0.15).toFloat(),
                            depthMode = runCatching {
                                DepthLayerMode.valueOf(obj.optString("depthMode", "IN_FRONT"))
                            }.getOrDefault(DepthLayerMode.IN_FRONT),
                            trackingMode = runCatching {
                                TrackingMode.valueOf(obj.optString("trackingMode", "MANUAL_PIN"))
                            }.getOrDefault(TrackingMode.MANUAL_PIN),
                            placementScope = runCatching {
                                VfxPlacementScope.valueOf(obj.optString("placementScope", "HAND_PALM"))
                            }.getOrDefault(VfxPlacementScope.HAND_PALM),
                            isEnabled = obj.optBoolean("isEnabled", true),
                            loopEffect = obj.optBoolean("loopEffect", true),
                            keyframes = keyframes
                        )
                    )
                }
            }

            val audioObj = json.optJSONObject("audioMix")
            val audioMix = if (audioObj != null) {
                AudioMixConfig(
                    originalVolume = audioObj.optDouble("originalVolume", 0.85).toFloat(),
                    vfxSfxVolume = audioObj.optDouble("vfxSfxVolume", 0.90).toFloat(),
                    bgmVolume = audioObj.optDouble("bgmVolume", 0.45).toFloat(),
                    bgmTrackName = audioObj.optString("bgmTrackName", "None"),
                    bgmUriString = audioObj.optString("bgmUriString", "").takeIf { it.isNotBlank() },
                    bgmStartOffsetMs = audioObj.optLong("bgmStartOffsetMs", 0L),
                    voiceoverUriString = audioObj.optString("voiceoverUriString", "").takeIf { it.isNotBlank() },
                    voiceoverDisplayName = audioObj.optString("voiceoverDisplayName", "None"),
                    voiceoverVolume = audioObj.optDouble("voiceoverVolume", 1.0).toFloat(),
                    voiceFx = runCatching {
                        VoiceFxPreset.valueOf(audioObj.optString("voiceFx", "ORIGINAL"))
                    }.getOrDefault(VoiceFxPreset.ORIGINAL)
                )
            } else AudioMixConfig()

            val exportObj = json.optJSONObject("exportConfig")
            val exportConfig = if (exportObj != null) {
                ExportConfig(
                    aspectRatio = runCatching {
                        ExportAspectRatio.valueOf(exportObj.optString("aspectRatio", "VERTICAL_9_16"))
                    }.getOrDefault(ExportAspectRatio.VERTICAL_9_16),
                    resolution = runCatching {
                        ExportResolution.valueOf(exportObj.optString("resolution", "FULL_HD_1080P"))
                    }.getOrDefault(ExportResolution.FULL_HD_1080P),
                    fps = exportObj.optInt("fps", 30),
                    includeWatermark = exportObj.optBoolean("includeWatermark", false),
                    safeCompatibilityMode = exportObj.optBoolean("safeCompatibilityMode", false),
                    breakdownReelMode = exportObj.optBoolean("breakdownReelMode", false)
                )
            } else ExportConfig()

            return DirectorProject(
                id = json.getString("id"),
                title = json.optString("title", "Untitled Superpower"),
                updatedAtEpochMs = json.optLong("updatedAtEpochMs", System.currentTimeMillis()),
                clips = clips,
                vfxLayers = layers,
                colorLut = runCatching {
                    ColorLutPreset.valueOf(json.optString("colorLut", "NONE"))
                }.getOrDefault(ColorLutPreset.NONE),
                hudMode = runCatching {
                    CameraHudMode.valueOf(json.optString("hudMode", "NONE"))
                }.getOrDefault(CameraHudMode.NONE),
                breakingNewsHeadline = json.optString(
                    "breakingNewsHeadline",
                    "BREAKING: UNIDENTIFIED PHENOMENON SPOTTED LIVE!"
                ),
                breakingNewsLocation = json.optString("breakingNewsLocation", "DOWNTOWN LIVE CAM"),
                groundScorchEnabled = json.optBoolean("groundScorchEnabled", true),
                cloneDuelMode = json.optBoolean("cloneDuelMode", false),
                cameraBrightness = json.optDouble("cameraBrightness", 0.50).toFloat().coerceIn(0f, 1f),
                audioMix = audioMix,
                exportConfig = exportConfig
            )
        }
    }
}
