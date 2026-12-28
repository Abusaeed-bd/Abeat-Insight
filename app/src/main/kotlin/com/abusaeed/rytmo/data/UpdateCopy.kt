package com.abusaeed.rytmo.data

import android.content.Context
import java.io.File

/**
 * A copy of the database, taken when the app has been updated and before the new version opens it.
 * If an update damages the saved history, the copy can be put back. The copies stay on the phone
 * and are left out of every backup.
 */
object UpdateCopy {
    private const val FOLDER = "before-update"
    private const val KEPT = 2
    private const val DATABASE = "rytmo.db"
    private val SUFFIXES = listOf("", "-wal", "-shm")

    private fun prefs(context: Context) = context.getSharedPreferences("guard", Context.MODE_PRIVATE)

    private fun folder(context: Context) = File(context.filesDir, FOLDER)

    /** The database that a restore replaced, in case restoring turns out to be the mistake. */
    private fun replaced(context: Context) = File(context.filesDir, "$FOLDER-replaced")

    fun atStart(context: Context, version: Long = versionOf(context), now: Long = System.currentTimeMillis()) {
        val prefs = prefs(context)
        prefs.getString("restore", null)?.let { name ->
            // Forgotten first, so that a restore that fails is not tried at every start.
            prefs.edit().remove("restore").commit()
            restore(context, name)
        }
        if (prefs.getLong("version", 0L) == version) return
        val database = context.getDatabasePath(DATABASE)
        if (database.exists()) {
            if (!copy(database, File(folder(context), now.toString()))) return
            copies(context).drop(KEPT).forEach { File(folder(context), it.toString()).deleteRecursively() }
        }
        prefs.edit().putLong("version", version).commit()
    }

    /** When each copy was taken, newest first. */
    fun copies(context: Context): List<Long> =
        folder(context).list()?.mapNotNull { it.toLongOrNull() }?.sortedDescending().orEmpty()

    /** Puts the copy taken at [time] back at the next start, before anything opens the database. */
    fun restoreAtNextStart(context: Context, time: Long) {
        prefs(context).edit().putString("restore", time.toString()).commit()
    }

    fun deleteAll(context: Context) {
        folder(context).deleteRecursively()
        replaced(context).deleteRecursively()
    }

    private fun restore(context: Context, name: String) {
        val source = File(folder(context), name)
        if (!File(source, DATABASE).exists()) return
        val database = context.getDatabasePath(DATABASE)
        if (database.exists() && !copy(database, replaced(context))) return
        SUFFIXES.forEach { File(database.path + it).delete() }
        database.parentFile?.mkdirs()
        SUFFIXES.forEach { suffix ->
            val from = File(source, DATABASE + suffix)
            if (from.exists()) from.copyTo(File(database.path + suffix), overwrite = true)
        }
    }

    /** Whole or not at all: the files are gathered aside and then moved into place. */
    private fun copy(database: File, to: File): Boolean = runCatching {
        val aside = File(to.path + ".part")
        aside.deleteRecursively()
        check(aside.mkdirs())
        SUFFIXES.forEach { suffix ->
            val from = File(database.path + suffix)
            if (from.exists()) from.copyTo(File(aside, database.name + suffix))
        }
        to.deleteRecursively()
        check(aside.renameTo(to))
    }.isSuccess

    private fun versionOf(context: Context): Long =
        context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
}
