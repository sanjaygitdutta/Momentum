package com.momentum.fx.engine.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticFeedbackEngine(context: Context) {

    @Volatile
    var enabled: Boolean = true

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun pulseTick() {
        if (!enabled) return
        vibrateOneShot(18L, 80)
    }

    fun pulseIgnite() {
        if (!enabled) return
        val v = vibrator ?: return
        runCatching {
            if (!v.hasVibrator()) return
            if (v.hasAmplitudeControl()) {
                val timings = longArrayOf(0L, 28L, 24L, 55L)
                val amplitudes = intArrayOf(0, 140, 0, 235)
                v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                v.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    fun pulseSuccess() {
        if (!enabled) return
        val v = vibrator ?: return
        runCatching {
            if (!v.hasVibrator()) return
            if (v.hasAmplitudeControl()) {
                val timings = longArrayOf(0L, 35L, 45L, 70L)
                val amplitudes = intArrayOf(0, 160, 0, 220)
                v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                v.vibrate(VibrationEffect.createOneShot(55L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        val v = vibrator ?: return
        runCatching {
            if (!v.hasVibrator()) return
            val amp = if (v.hasAmplitudeControl()) amplitude.coerceIn(1, 255) else VibrationEffect.DEFAULT_AMPLITUDE
            v.vibrate(VibrationEffect.createOneShot(durationMs, amp))
        }
    }
}
