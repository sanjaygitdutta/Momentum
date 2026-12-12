package com.momentum.fx.engine.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.momentum.fx.domain.VideoClipItem

object VideoMetadataHelper {

    fun extractLastFrameBitmap(context: Context, uri: Uri, maxEdgePx: Int = 540): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(100L) ?: 1_000L
            val targetUs = ((durMs - 120L).coerceAtLeast(0L)) * 1_000L

            // Play Memory Compliance: request scaled frame directly (API 27+) to keep bitmap RAM tiny (~0.5 MB)
            val rawFrame = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(
                    targetUs,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    maxEdgePx,
                    maxEdgePx
                ) ?: retriever.getScaledFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, maxEdgePx, maxEdgePx)
            } else {
                retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(0L)
            } ?: return null

            val compact = downscaleToRgb565(rawFrame, maxEdgePx)
            if (compact !== rawFrame) {
                rawFrame.recycle()
            }
            compact
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun downscaleToRgb565(src: Bitmap, maxEdgePx: Int): Bitmap {
        val longest = maxOf(src.width, src.height).coerceAtLeast(1)
        val scale = if (longest > maxEdgePx) maxEdgePx.toFloat() / longest.toFloat() else 1f
        val dstW = (src.width * scale).toInt().coerceAtLeast(1)
        val dstH = (src.height * scale).toInt().coerceAtLeast(1)
        val scaled = if (scale < 0.99f) Bitmap.createScaledBitmap(src, dstW, dstH, true) else src
        val compact = scaled.copy(Bitmap.Config.RGB_565, false)
        if (scaled !== src) scaled.recycle()
        return compact ?: scaled
    }

    fun inspectVideoClip(context: Context, uri: Uri): VideoClipItem {
        val displayName = queryDisplayName(context, uri) ?: "Gallery Video"
        var durationMs = 8_000L

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val rawDur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            durationMs = rawDur?.toLongOrNull()?.coerceAtLeast(500L) ?: 8_000L
        } catch (_: Exception) {
            durationMs = 8_000L
        } finally {
            runCatching { retriever.release() }
        }

        return VideoClipItem(
            uriString = uri.toString(),
            displayName = displayName.substringBeforeLast("."),
            sourceDurationMs = durationMs,
            trimStartMs = 0L,
            trimEndMs = durationMs
        )
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        if (uri.scheme == "file") return uri.lastPathSegment
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }
}
