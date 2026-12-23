package com.momentum.fx.engine.gl

import com.momentum.fx.domain.CameraHudMode
import com.momentum.fx.domain.ColorLutPreset
import com.momentum.fx.domain.SampledVfxState

data class VfxRenderParams(
    val layers: List<SampledVfxState> = emptyList(),
    val colorLut: ColorLutPreset = ColorLutPreset.NONE,
    val hudMode: CameraHudMode = CameraHudMode.NONE,
    val groundScorchEnabled: Boolean = true,
    val cloneDuelMode: Boolean = false,
    val cameraBrightness: Float = 0.50f,
    val splitPosition: Float = 1.0f, // 1.0 = full VFX, 0.5 = 50/50 Before/After split
    val hasExternalVideo: Boolean = false,
    val mirrorHorizontal: Boolean = false,
    val timeSec: Float = 0f,
    val gravityX: Float = 0f,
    val gravityY: Float = 1f,
    val worldShiftX: Float = 0f,
    val worldShiftY: Float = 0f,
    val handVelocityX: Float = 0f,
    val handVelocityY: Float = 0f,
    val ignitionLevel: Float = 1f
)
