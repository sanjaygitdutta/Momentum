package com.momentum.fx.engine.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/**
 * Clean, lifecycle-safe AAC (.m4a) live voiceover recorder for Director Studio.
 * Lets creators narrate, act, or add vocal reactions in real-time sync while watching their VFX video.
 */
class VoiceoverRecorder(private val appContext: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    @Volatile
    var isRecording: Boolean = false
        private set

    fun startRecording(): Result<File> {
        stopSilently()
        return runCatching {
            val dir = File(appContext.filesDir, "voiceovers").apply { mkdirs() }
            val file = File(dir, "voiceover_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(44_100)
            mr.setAudioEncodingBitRate(128_000)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            outputFile = file
            isRecording = true
            file
        }.onFailure {
            stopSilently()
        }
    }

    fun stopRecording(): File? {
        val file = outputFile
        val mr = recorder
        recorder = null
        outputFile = null
        isRecording = false
        if (mr == null) return null

        val stoppedCleanly = runCatching {
            mr.stop()
            true
        }.getOrDefault(false)
        runCatching { mr.reset() }
        runCatching { mr.release() }

        return if (stoppedCleanly && file != null && file.exists() && file.length() > 512L) {
            file
        } else {
            runCatching { file?.delete() }
            null
        }
    }

    fun cancelRecording() {
        val file = outputFile
        stopSilently()
        runCatching { file?.delete() }
    }

    private fun stopSilently() {
        val mr = recorder
        recorder = null
        outputFile = null
        isRecording = false
        if (mr != null) {
            runCatching { mr.stop() }
            runCatching { mr.reset() }
            runCatching { mr.release() }
        }
    }
}
