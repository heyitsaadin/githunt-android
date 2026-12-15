package com.githunt.android.crash

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import com.githunt.android.BuildConfig
import java.io.File
import java.util.Date

/**
 * Keeps the last crash so it can be read on the phone, with no computer. Kotlin/Java crashes are
 * written to a file as they happen. Native (graphics) crashes can't run any code of ours, so they
 * are read back from Android's exit history (Android 11+). Nothing is sent anywhere.
 */
object CrashLog {

    private const val FILE = "last_crash.txt"
    private const val PREFS = "crash_log"
    private const val KEY_SEEN = "seen_at"
    private const val LIMIT = 60_000

    private fun file(context: Context) = File(context.filesDir, FILE)

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Call first thing in Application.onCreate. */
    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                file(app).writeText(
                    header(Date()) + "Thread: ${thread.name}\n\n" + error.stackTraceToString().take(LIMIT),
                )
            }
            // Let Android close the app as it normally would.
            previous?.uncaughtException(thread, error)
        }
    }

    /** The crash that has not been dismissed yet, or null. */
    fun pending(context: Context): String? {
        val saved = runCatching { file(context).takeIf { it.exists() }?.readText() }.getOrNull()
        val native = runCatching { nativeCrash(context) }.getOrNull()
        return listOfNotNull(saved, native).joinToString("\n\n").ifBlank { null }
    }

    fun clear(context: Context) {
        runCatching { file(context).delete() }
        prefs(context).edit().putLong(KEY_SEEN, System.currentTimeMillis()).apply()
    }

    private fun header(time: Date) =
        "GitHunt ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
            "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), " +
            "${Build.MANUFACTURER} ${Build.MODEL}\n" +
            "$time\n"

    private fun nativeCrash(context: Context): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val manager = context.getSystemService(ActivityManager::class.java) ?: return null
        val seen = prefs(context).getLong(KEY_SEEN, 0L)
        val exit = manager.getHistoricalProcessExitReasons(context.packageName, 0, 10)
            .firstOrNull { it.reason == ApplicationExitInfo.REASON_CRASH_NATIVE && it.timestamp > seen }
            ?: return null
        // Android 12+ also gives the tombstone. It is binary, so keep only its readable text.
        val trace = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                exit.traceInputStream?.use { stream ->
                    Regex("[\\x20-\\x7E]{4,}")
                        .findAll(String(stream.readBytes(), Charsets.ISO_8859_1))
                        .joinToString("\n") { it.value }
                        .take(LIMIT)
                }
            }.getOrNull()
        } else {
            null
        }
        return header(Date(exit.timestamp)) +
            "Native crash: ${exit.description.orEmpty()} (status ${exit.status})\n\n" +
            trace.orEmpty()
    }
}
