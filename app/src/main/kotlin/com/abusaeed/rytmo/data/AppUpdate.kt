package com.abusaeed.rytmo.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** A newer version that can be fetched. [sha256] is what GitHub says the file's checksum is. */
data class NewVersion(val name: String, val english: String, val bangla: String, val url: String, val size: Long, val sha256: String?)

/** GitHub was reached, but answered with [code] instead of what was asked for. */
class RefusedException(val code: Int) : IOException("answer $code")

/** The file that arrived is not the app, not newer, or not signed with the same key. */
class WrongFileException : Exception()

/**
 * Finds and fetches new versions from the app's own GitHub releases. The request says nothing about
 * the person or their data; like any request it shows GitHub the phone's internet address. Android
 * asks before anything is installed, and only takes a file signed with the same key.
 */
class AppUpdate(private val context: Context) {
    private val folder = File(context.cacheDir, "update")
    private val file = File(folder, "abeat-insight.apk")

    private val installed: PackageInfo
        get() = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)

    val current: String get() = installed.versionName.orEmpty()

    /**
     * The latest version if it is newer than this one, otherwise null. A small file kept with the
     * release is asked first. GitHub's API answers only 60 times an hour for one internet address,
     * and with a VPN or a shared connection that address belongs to many people.
     */
    suspend fun check(): NewVersion? = withContext(Dispatchers.IO) {
        val answer = try {
            fetch(NOTE)
        } catch (e: IOException) {
            try {
                fetch(API)
            } catch (second: RefusedException) {
                throw second
            } catch (second: IOException) {
                // Being refused says more than not getting through.
                throw if (e is RefusedException) e else second
            }
        }
        parse(answer)?.takeIf { isNewer(it.name, current) }
    }

    private fun fetch(address: String): String {
        val connection = open(address)
        try {
            if (connection.responseCode != 200) throw RefusedException(connection.responseCode)
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    /** Fetches the file and makes sure of it before it can be offered to Android. */
    suspend fun download(version: NewVersion, progress: (Int) -> Unit): Unit = withContext(Dispatchers.IO) {
        folder.deleteRecursively()
        folder.mkdirs()
        val digest = MessageDigest.getInstance("SHA-256")
        val connection = open(version.url)
        try {
            if (connection.responseCode != 200) throw RefusedException(connection.responseCode)
            var done = 0L
            connection.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                        done += count
                        if (done > MOST_BYTES) throw WrongFileException()
                        if (version.size > 0) progress((done * 100 / version.size).toInt().coerceIn(0, 100))
                    }
                }
            }
            if (version.size > 0 && done != version.size) throw IOException("cut short")
            val sum = digest.digest().joinToString("") { "%02x".format(it) }
            if (version.sha256 != null && version.sha256 != sum) throw WrongFileException()
            if (!isThisApp()) throw WrongFileException()
        } catch (e: Exception) {
            folder.deleteRecursively()
            throw e
        } finally {
            connection.disconnect()
        }
    }

    /** Opens Android's own installer, which asks the person. */
    fun install() {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.photos", file)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /** The fetched file is of no use once it is installed. */
    fun clear() {
        folder.deleteRecursively()
    }

    private fun isThisApp(): Boolean {
        val found = context.packageManager.getPackageArchiveInfo(file.path, PackageManager.GET_SIGNING_CERTIFICATES) ?: return false
        val mine = installed
        if (found.packageName != context.packageName || found.longVersionCode <= mine.longVersionCode) return false
        // Some Android versions do not read the key of a file; Android checks it again when installing.
        val key = found.signingInfo?.apkContentsSigners ?: return true
        return key.toSet() == mine.signingInfo?.apkContentsSigners?.toSet()
    }

    private fun open(address: String) = (URL(address).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
        setRequestProperty("User-Agent", "Abeat-Insight")
    }

    companion object {
        private const val REPOSITORY = "Abusaeed-bd/Abeat-Insight"
        private const val NOTE = "https://github.com/$REPOSITORY/releases/latest/download/version.json"
        private const val API = "https://api.github.com/repos/$REPOSITORY/releases/latest"
        private const val FILES = "https://github.com/$REPOSITORY/releases/download/"
        private const val APK = "abeat-insight.apk"
        private const val MOST_BYTES = 400L * 1024 * 1024

        /** Reads a release as the API gives it; version.json is written in the same form. Null if it has no app file at the address where this app's files are. */
        fun parse(json: String): NewVersion? {
            val release = JSONObject(json)
            val assets = release.optJSONArray("assets") ?: return null
            val asset = (0 until assets.length()).map { assets.getJSONObject(it) }.firstOrNull { it.optString("name") == APK } ?: return null
            val url = asset.optString("browser_download_url")
            if (!url.startsWith(FILES, ignoreCase = true)) return null
            val notes = release.optString("body").replace("\r", "").split("\n---\n")
            return NewVersion(
                release.optString("tag_name").removePrefix("v"),
                notes[0].trim(), notes.getOrElse(1) { notes[0] }.trim(),
                url, asset.optLong("size"),
                asset.optString("digest").takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:")?.lowercase(),
            )
        }

        /** Compares 0.9.1 with 0.10.0 number by number; anything that is not such a version is not newer. */
        fun isNewer(offered: String, current: String): Boolean {
            fun parts(version: String): List<Int>? = version.split(".").map { it.toIntOrNull() ?: return null }
            val a = parts(offered) ?: return false
            val b = parts(current) ?: return false
            for (i in 0 until maxOf(a.size, b.size)) {
                val difference = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
                if (difference != 0) return difference > 0
            }
            return false
        }
    }
}
