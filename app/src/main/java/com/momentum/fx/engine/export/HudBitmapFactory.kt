package com.momentum.fx.engine.export

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.momentum.fx.domain.CameraHudMode
import com.momentum.fx.domain.DirectorProject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates crisp transparent broadcast-grade HUD overlay Bitmaps baked directly
 * into exported MP4 videos via Media3 BitmapOverlay (Breaking News ticker, CCTV cam,
 * Military Drone telemetry, or optional Momentum FX badge).
 */
object HudBitmapFactory {

    fun createExportOverlayBitmap(project: DirectorProject, width: Int, height: Int): Bitmap? {
        val needsHud = project.hudMode == CameraHudMode.BREAKING_NEWS ||
            project.hudMode == CameraHudMode.CCTV_SECURITY ||
            project.hudMode == CameraHudMode.DRONE_THERMAL
        val needsWatermark = project.exportConfig.includeWatermark
        if (!needsHud && !needsWatermark) return null

        // Play Bitmap Memory Compliance: cap overlay bitmap at 720p max short edge (upscaled cleanly on GPU)
        val scaleDown = minOf(1f, 720f / minOf(width, height).coerceAtLeast(1).toFloat())
        val safeW = (width * scaleDown).toInt().coerceIn(360, 1280)
        val safeH = (height * scaleDown).toInt().coerceIn(360, 1280)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scale = minOf(safeW, safeH) / 720f

        when (project.hudMode) {
            CameraHudMode.BREAKING_NEWS -> drawBreakingNewsOverlay(canvas, safeW, safeH, scale, project)
            CameraHudMode.CCTV_SECURITY -> drawCctvOverlay(canvas, safeW, safeH, scale)
            CameraHudMode.DRONE_THERMAL -> drawDroneThermalOverlay(canvas, safeW, safeH, scale)
            else -> Unit
        }

        if (needsWatermark) {
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(170, 255, 255, 255)
                textSize = 24f * scale
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("MOMENTUM FX", safeW - 210f * scale, 44f * scale, badgePaint)
        }

        return bitmap
    }

    private fun drawBreakingNewsOverlay(
        canvas: Canvas,
        w: Int,
        h: Int,
        scale: Float,
        project: DirectorProject
    ) {
        val pad = 28f * scale
        // Top-left LIVE red broadcast bug
        val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 24, 36) }
        val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(220, 10, 14, 24) }
        val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val liveRect = RectF(pad, pad, pad + 150f * scale, pad + 44f * scale)
        canvas.drawRoundRect(liveRect, 8f * scale, 8f * scale, redPaint)
        canvas.drawText("● FX LIVE", pad + 16f * scale, pad + 31f * scale, whiteBold)

        val locRect = RectF(pad + 158f * scale, pad, pad + 440f * scale, pad + 44f * scale)
        canvas.drawRoundRect(locRect, 8f * scale, 8f * scale, darkPaint)
        whiteBold.textSize = 20f * scale
        canvas.drawText(project.breakingNewsLocation.take(24), pad + 172f * scale, pad + 30f * scale, whiteBold)

        // Bottom Cinema News Parody lower-third banner (fictional movie prop — no real broadcaster/government seals)
        val barHeight = 112f * scale
        val barTop = h - barHeight - pad
        canvas.drawRoundRect(RectF(pad, barTop, w - pad, barTop + barHeight), 12f * scale, 12f * scale, darkPaint)
        canvas.drawRoundRect(
            RectF(pad, barTop, pad + 265f * scale, barTop + 38f * scale),
            8f * scale,
            8f * scale,
            redPaint
        )
        whiteBold.textSize = 19f * scale
        canvas.drawText("FX NEWS • MOVIE PROP", pad + 16f * scale, barTop + 26f * scale, whiteBold)

        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(
            project.breakingNewsHeadline.take(44),
            pad + 18f * scale,
            barTop + 82f * scale,
            headlinePaint
        )
    }

    private fun drawCctvOverlay(canvas: Canvas, w: Int, h: Int, scale: Float) {
        val pad = 32f * scale
        val greenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(120, 255, 168)
            textSize = 24f * scale
            typeface = Typeface.MONOSPACE
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 120, 255, 168)
            strokeWidth = 4f * scale
            style = Paint.Style.STROKE
        }
        val timestamp = SimpleDateFormat("yyyy-MM-dd  HH:mm:ss", Locale.US).format(Date())
        canvas.drawText("● REC   CAM-04  NIGHT VISION", pad, pad + 24f * scale, greenPaint)
        canvas.drawText(timestamp, pad, h - pad, greenPaint)

        // Corner surveillance brackets
        val b = 46f * scale
        canvas.drawLine(pad, pad, pad + b, pad, strokePaint)
        canvas.drawLine(pad, pad, pad, pad + b, strokePaint)
        canvas.drawLine(w - pad, pad, w - pad - b, pad, strokePaint)
        canvas.drawLine(w - pad, pad, w - pad, pad + b, strokePaint)
        canvas.drawLine(pad, h - pad - 30f * scale, pad + b, h - pad - 30f * scale, strokePaint)
        canvas.drawLine(w - pad, h - pad - 30f * scale, w - pad - b, h - pad - 30f * scale, strokePaint)
    }

    private fun drawDroneThermalOverlay(canvas: Canvas, w: Int, h: Int, scale: Float) {
        val pad = 30f * scale
        val hudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 255, 240, 180)
            textSize = 21f * scale
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText("FLIR-FX  •  SCI-FI SCANNER  •  THERMAL", pad, pad + 24f * scale, hudPaint)
        canvas.drawText("ALT 420M   HDG 214°   FX PROP MODE", pad, h - pad, hudPaint)
    }
}
