package com.pulseroutines.app.engine

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.pulseroutines.app.receivers.UpdateInstallReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseUpdateInfo(
    val latestTag: String,
    val title: String,
    val changelog: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val isUpdateAvailable: Boolean,
    val publishedAt: String = "",
    val isCurrent: Boolean = false,
    val isOlder: Boolean = false
)

data class UpdateDownloadState(
    val tag: String,
    val progress: Float,
    val downloadedBytes: Long,
    val totalBytes: Long
)

/**
 * GitHub Releases updater supporting:
 * - latest update checks & morning background checks
 * - listing previous releases for rollback
 * - streaming APK download with real byte progress & cancellation
 * - silent self-update via PackageInstaller (USER_ACTION_NOT_REQUIRED on Android 12+)
 */
object GitHubUpdater {

    private const val RELEASES_LATEST_URL =
        "https://api.github.com/repos/purushotthamnayak1-ui/route-in/releases/latest"
    private const val RELEASES_LIST_URL =
        "https://api.github.com/repos/purushotthamnayak1-ui/route-in/releases?per_page=20"

    suspend fun checkForUpdate(currentVersion: String): Result<ReleaseUpdateInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = httpGetJson(RELEASES_LATEST_URL, currentVersion)
                parseRelease(JSONObject(body), currentVersion)
            }
        }

    suspend fun fetchAllReleases(currentVersion: String): Result<List<ReleaseUpdateInfo>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = httpGetJson(RELEASES_LIST_URL, currentVersion)
                val arr = JSONArray(body)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        if (obj.optBoolean("draft", false)) continue
                        val parsed = parseRelease(obj, currentVersion)
                        if (parsed.apkUrl.isNotBlank()) add(parsed)
                    }
                }
            }
        }

    private fun httpGetJson(urlString: String, currentVersion: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Route-in/$currentVersion")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) error("GitHub returned HTTP $code")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun parseRelease(json: JSONObject, currentVersion: String): ReleaseUpdateInfo {
        val tag = json.optString("tag_name", currentVersion)
        val title = json.optString("name", tag)
        val changelog = json.optString("body", "No release notes provided.")
        val publishedAt = json.optString("published_at", "").take(10)
        val assets = json.optJSONArray("assets")
        var apkUrl = ""
        var apkSize = 0L
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url", "")
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
        }
        val cleanCur = currentVersion.removePrefix("v").removePrefix("V").trim()
        val cleanTag = tag.removePrefix("v").removePrefix("V").trim()
        val isNewer = VersionComparator.isNewer(currentVersion, tag) && apkUrl.isNotBlank()
        val isCurrent = cleanCur.equals(cleanTag, ignoreCase = true)
        val isOlder = !isCurrent && !isNewer
        return ReleaseUpdateInfo(
            latestTag = tag,
            title = title,
            changelog = changelog,
            apkUrl = apkUrl,
            apkSizeBytes = apkSize,
            isUpdateAvailable = isNewer,
            publishedAt = publishedAt,
            isCurrent = isCurrent,
            isOlder = isOlder
        )
    }

    /**
     * Used by the automatic morning updater: downloads APK quietly and commits a silent
     * PackageInstaller self-update session (falls back to 1-tap notification only if OS requires it).
     */
    suspend fun downloadAndInstallSilently(
        context: Context,
        info: ReleaseUpdateInfo
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!context.packageManager.canRequestPackageInstalls()) {
                return@runCatching
            }
            val apkFile = downloadApkToCache(context, info) {}
            commitPackageInstallerSession(context, apkFile, info.latestTag)
        }
    }

    suspend fun downloadAndLaunchInstaller(
        context: Context,
        info: ReleaseUpdateInfo,
        onState: (UpdateDownloadState) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val apkFile = downloadApkToCache(context, info, onState)
            if (!context.packageManager.canRequestPackageInstalls()) {
                withContext(Dispatchers.Main) {
                    val settingsIntent = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(settingsIntent)
                }
                return@runCatching
            }
            // Prefer silent PackageInstaller self-update session on Android 12+; fall back to FileProvider viewer
            val committed = runCatching {
                commitPackageInstallerSession(context, apkFile, info.latestTag)
            }.isSuccess
            if (!committed) {
                withContext(Dispatchers.Main) {
                    val contentUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        apkFile
                    )
                    val installIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(contentUri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(installIntent)
                }
            }
        }
    }

    private fun isTrustedDownloadUrl(rawUrl: String): Boolean {
        val parsed = runCatching { URL(rawUrl) }.getOrNull() ?: return false
        if (!parsed.protocol.equals("https", ignoreCase = true)) return false
        val host = parsed.host.lowercase()
        return host == "github.com" ||
            host == "objects.githubusercontent.com" ||
            host.endsWith(".githubusercontent.com")
    }

    private suspend fun downloadApkToCache(
        context: Context,
        info: ReleaseUpdateInfo,
        onState: (UpdateDownloadState) -> Unit
    ): File {
        if (!isTrustedDownloadUrl(info.apkUrl)) {
            error("Blocked untrusted update source URL.")
        }
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val safeName = info.latestTag.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val apkFile = File(updatesDir, "RouteIn-$safeName.apk")
        if (apkFile.exists()) apkFile.delete()

        val maxBytes = 150L * 1024L * 1024L
        val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "Route-in-Updater")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("Download returned HTTP $code")
            if (!isTrustedDownloadUrl(conn.url.toString())) {
                error("Redirected to untrusted update host.")
            }
            val total = (conn.contentLengthLong.takeIf { it > 0L } ?: info.apkSizeBytes).coerceAtLeast(1L)
            if (total > maxBytes) error("Update package exceeds safety size limit.")
            var downloaded = 0L
            var lastEmit = 0L
            onState(UpdateDownloadState(info.latestTag, 0f, 0L, total))
            conn.inputStream.use { input ->
                FileOutputStream(apkFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        downloaded += read
                        if (downloaded > maxBytes) error("Download exceeded safety size limit.")
                        output.write(buffer, 0, read)
                        val now = System.currentTimeMillis()
                        if (now - lastEmit >= 75L || downloaded >= total) {
                            lastEmit = now
                            onState(
                                UpdateDownloadState(
                                    tag = info.latestTag,
                                    progress = (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f),
                                    downloadedBytes = downloaded,
                                    totalBytes = total
                                )
                            )
                        }
                    }
                }
            }
            // Basic APK (ZIP) integrity magic-byte check: PK\x03\x04
            val header = ByteArray(4)
            val headerRead = FileInputStream(apkFile).use { it.read(header) }
            if (headerRead < 4 || header[0] != 0x50.toByte() || header[1] != 0x4B.toByte()) {
                apkFile.delete()
                error("Downloaded file is not a valid APK archive.")
            }
        } finally {
            conn.disconnect()
        }
        return apkFile
    }

    private fun commitPackageInstallerSession(context: Context, apkFile: File, tag: String) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                setPackageSource(PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                setRequestUpdateOwnership(true)
            }
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            FileInputStream(apkFile).use { input ->
                session.openWrite("routein_update.apk", 0, apkFile.length()).use { out ->
                    input.copyTo(out)
                    session.fsync(out)
                }
            }
            val callbackIntent = Intent(context, UpdateInstallReceiver::class.java).apply {
                putExtra(UpdateInstallReceiver.EXTRA_TAG, tag)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                sessionId,
                callbackIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_MUTABLE
                } else 0
            )
            session.commit(pendingIntent.intentSender)
        }
    }
}
