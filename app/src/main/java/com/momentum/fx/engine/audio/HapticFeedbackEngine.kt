package com.momentum.fx.engine.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticFeedbackEngine(context: Context) {

    @Volatile
    var enabled: Boolean = true

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun pulseTick() {
        if (!enabled) return
        vibrateOneShot(18L, 80)
    }

    fun pulseIgnite() {
        if (!enabled) return
        val v = vibrator ?: return
        runCatching {
            val timings = longArrayOf(0L, 28L, 24L, 55L)
            val amplitudes = intArrayOf(0, 140, 0, 235)
            v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        }
    }

    fun pulseSuccess() {
        if (!enabled) return
        val v = vibrator ?: return
        runCatching {
            val timings = longArrayOf(0L, 35L, 45L, 70L)
            val amplitudes = intArrayOf(0, 160, 0, 220)
            v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        }
    }

    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        val v = vibrator ?: return
        runCatching {
            v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
        }
    }
}
