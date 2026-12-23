package com.momentum.fx

import android.app.Application
import android.content.Context
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MomentumApp : Application() {

    override fun onCreate() {
        super.onCreate()
        installCrashRecorder()
    }

    private fun installCrashRecorder() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val report = buildString {
                    appendLine("Momentum FX Crash Report ($ts)")
                    appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT})")
                    appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString()}")
                    appendLine("Thread: ${thread.name}")
                    appendLine("---")
                    append(sw.toString().take(6000))
                }
                crashLogFile(this).writeText(report)
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        fun crashLogFile(context: Context): File = File(context.filesDir, "last_crash.txt")

        fun readLastCrashLog(context: Context): String? = runCatching {
            val f = crashLogFile(context)
            if (f.exists() && f.length() > 0L) f.readText() else null
        }.getOrNull()

        fun clearLastCrashLog(context: Context) {
            runCatching { crashLogFile(context).delete() }
        }
    }
}
