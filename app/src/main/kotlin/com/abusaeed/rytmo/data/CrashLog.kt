package com.abusaeed.rytmo.data

import android.content.Context
import android.os.Build
import java.io.File
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * Where the app stopped, if it did. Only the kinds of the errors and the places in the code are
 * written, never an error's message, which could carry something from the person's data. It stays
 * on the phone until the person sends it.
 */
object CrashLog {
    private const val NAME = "crash.txt"
    private const val LIMIT = 20_000

    fun install(context: Context) {
        val app = context.applicationContext
        val before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { write(app, thread.name, error) }
            before?.uncaughtException(thread, error)
        }
    }

    fun describe(error: Throwable): String = buildString {
        var cause: Throwable? = error
        var depth = 0
        while (cause != null && depth < 5) {
            appendLine((if (depth == 0) "" else "caused by ") + cause.javaClass.name)
            cause.stackTrace.take(25).forEach { appendLine("  at $it") }
            cause = cause.cause
            depth++
        }
    }

    /** The newest comes first; old ones fall off the end. */
    fun write(context: Context, thread: String, error: Throwable) {
        val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
        val time = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)
        val entry = "$time, version $version, Android ${Build.VERSION.RELEASE} (${Build.MODEL}), thread $thread\n" +
            describe(error) + "\n"
        File(context.filesDir, NAME).writeText((entry + read(context).orEmpty()).take(LIMIT))
    }

    fun read(context: Context): String? =
        File(context.filesDir, NAME).takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() }

    fun delete(context: Context) {
        File(context.filesDir, NAME).delete()
    }
}
