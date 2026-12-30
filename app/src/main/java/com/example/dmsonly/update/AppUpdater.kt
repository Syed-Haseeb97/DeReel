package com.example.dmsonly.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.posthog.PostHog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val versionTag: String,
    val apkUrl: String,
    val apkName: String,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data class Ready(val versionTag: String, val apkFile: File) : UpdateState
}

object AppVersionComparator {
    fun normalize(raw: String): List<Int> = raw
        .trim()
        .removePrefix("v")
        .removePrefix("V")
        .substringBefore("-")
        .substringBefore("+")
        .split(".")
        .mapNotNull { it.toIntOrNull() }

    fun isNewer(remoteVersion: String, currentVersion: String): Boolean {
        val remote = normalize(remoteVersion)
        val current = normalize(currentVersion)
        if (remote.isEmpty() || current.isEmpty()) return false
        val maxLen = maxOf(remote.size, current.size)
        for (i in 0 until maxLen) {
            val r = remote.getOrElse(i) { 0 }
            val c = current.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }
}

object UpdateReleaseParser {
    fun parseLatestApk(rawJson: String?): ReleaseInfo? {
        if (rawJson.isNullOrBlank()) return null
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
        val tag = root.optString("tag_name").trim()
        if (tag.isBlank()) return null
        val assets = root.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name").trim()
            val url = asset.optString("browser_download_url").trim()
            if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                return ReleaseInfo(versionTag = tag, apkUrl = url, apkName = name)
            }
        }
        return null
    }
}

/**
 * Checks GitHub Releases and downloads newer APK updates silently in the
 * background with zero progress bar or notification. Once verified on disk,
 * emits [UpdateState.Ready] so the UI can show the Restart prompt.
 *
 * Note: Android requires explicit user confirmation via the system package
 * installer when updating a non-Play-Store app; tapping Restart launches the
 * installer directly while preserving app data and login tokens (same signing key).
 */
object AppUpdater {
    private const val PREFS_NAME = "dereel_updater"
    private const val KEY_DOWNLOADED_VERSION = "downloaded_version"
    private const val UPDATES_DIR = "updates"
    private const val UPDATE_FILENAME = "dereel-update.apk"
    private const val MIN_APK_BYTES = 1_000_000L

    suspend fun checkAndDownloadSilently(
        context: Context,
        currentVersion: String,
        repo: String,
    ): UpdateState = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, UPDATES_DIR)
        val apkFile = File(updatesDir, UPDATE_FILENAME)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Clean up any stale APK once the app has updated to or past it.
        val cachedVersion = prefs.getString(KEY_DOWNLOADED_VERSION, null)
        if (cachedVersion != null && !AppVersionComparator.isNewer(cachedVersion, currentVersion)) {
            apkFile.delete()
            prefs.edit().remove(KEY_DOWNLOADED_VERSION).apply()
        }

        // Reuse an already-downloaded verified APK without re-downloading.
        if (cachedVersion != null &&
            AppVersionComparator.isNewer(cachedVersion, currentVersion) &&
            isValidApkFile(apkFile)
        ) {
            return@withContext UpdateState.Ready(cachedVersion, apkFile)
        }

        if (repo.isBlank()) return@withContext UpdateState.Idle

        val release = runCatching {
            val apiUrl = "https://api.github.com/repos/$repo/releases/latest"
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
            conn.inputStream.bufferedReader().use { UpdateReleaseParser.parseLatestApk(it.readText()) }
        }.getOrNull() ?: return@withContext UpdateState.Idle

        if (!AppVersionComparator.isNewer(release.versionTag, currentVersion)) {
            return@withContext UpdateState.Idle
        }

        val downloaded = runCatching {
            updatesDir.mkdirs()
            val tempFile = File(updatesDir, "$UPDATE_FILENAME.part")
            val conn = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return@runCatching false
            conn.inputStream.use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            }
            if (!isValidApkFile(tempFile)) {
                tempFile.delete()
                return@runCatching false
            }
            if (apkFile.exists()) apkFile.delete()
            tempFile.renameTo(apkFile)
        }.getOrDefault(false)

        if (!downloaded || !isValidApkFile(apkFile)) {
            PostHog.logger.warn("app update download failed", mapOf("version" to release.versionTag))
            return@withContext UpdateState.Idle
        }

        prefs.edit().putString(KEY_DOWNLOADED_VERSION, release.versionTag).apply()
        PostHog.capture(
            event = "app_update_downloaded",
            properties = mapOf("version" to release.versionTag),
        )
        UpdateState.Ready(release.versionTag, apkFile)
    }

    fun launchInstallAndRestart(activity: Activity, apkFile: File) {
        if (!apkFile.exists()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !activity.packageManager.canRequestPackageInstalls()
        ) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${activity.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            activity.startActivity(settingsIntent)
            return
        }

        val uri = FileProvider.getUriForFile(
            activity,
            "${activity.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        activity.startActivity(installIntent)
    }

    private fun isValidApkFile(file: File): Boolean {
        if (!file.exists() || file.length() < MIN_APK_BYTES) return false
        return runCatching {
            file.inputStream().use { input ->
                val header = ByteArray(4)
                input.read(header) == 4 &&
                    header[0] == 'P'.code.toByte() &&
                    header[1] == 'K'.code.toByte() &&
                    header[2] == 3.toByte() &&
                    header[3] == 4.toByte()
            }
        }.getOrDefault(false)
    }
}
