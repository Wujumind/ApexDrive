package com.apexdrive.app.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val publishedAt: String
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
    data class UpToDate(val latestTag: String?) : UpdateCheckResult
}

enum class InstallLaunchResult {
    LAUNCHED_INSTALLER,
    OPENED_PERMISSION_SETTINGS,
    FAILED
}

/**
 * Tesla-style Over-the-Air (OTA) self-updater backed by GitHub Releases.
 * Checks /releases/latest, downloads the signed APK with live progress,
 * and hands it off to Android's package installer via FileProvider.
 */
class AppUpdater(
    private val context: Context,
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {

    suspend fun checkForUpdate(
        repoSlug: String,
        currentVersion: String
    ): Result<UpdateCheckResult> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://api.github.com/repos/$repoSlug/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "ApexDrive-Android/$currentVersion")
                .get()
                .build()

            http.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@withContext Result.success(UpdateCheckResult.UpToDate(latestTag = null))
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("GitHub API returned HTTP ${response.code}")
                    )
                }

                val body = response.body?.string() ?: "{}"
                val json = JsonParser.parseString(body).asJsonObject
                val tagName = json.get("tag_name")?.asString ?: return@withContext Result.success(
                    UpdateCheckResult.UpToDate(null)
                )
                val remoteVersion = VersionComparator.normalize(tagName)

                if (!VersionComparator.isNewer(remoteVersion, currentVersion)) {
                    return@withContext Result.success(UpdateCheckResult.UpToDate(tagName))
                }

                val assets = json.getAsJsonArray("assets")
                val apkAsset = assets
                    ?.map { it.asJsonObject }
                    ?.firstOrNull { asset ->
                        asset.get("name")?.asString?.endsWith(".apk", ignoreCase = true) == true
                    }

                val downloadUrl = apkAsset?.get("browser_download_url")?.asString
                    ?: return@withContext Result.failure(
                        IllegalStateException("Release $tagName does not contain an APK asset yet")
                    )

                val release = ReleaseInfo(
                    tagName = tagName,
                    versionName = remoteVersion,
                    title = json.get("name")?.asString?.ifBlank { "ApexDrive $tagName" } ?: "ApexDrive $tagName",
                    releaseNotes = json.get("body")?.asString?.ifBlank { "Performance improvements and new features." }
                        ?: "Performance improvements and new features.",
                    apkDownloadUrl = downloadUrl,
                    apkSizeBytes = apkAsset.get("size")?.asLong ?: 0L,
                    publishedAt = json.get("published_at")?.asString?.take(10) ?: ""
                )
                Result.success(UpdateCheckResult.UpdateAvailable(release))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadApk(
        release: ReleaseInfo,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            // Clean previous cached APK files
            updatesDir.listFiles()?.forEach { it.delete() }

            val targetFile = File(updatesDir, "ApexDrive-${release.versionName}.apk")
            val request = Request.Builder()
                .url(release.apkDownloadUrl)
                .header("User-Agent", "ApexDrive-Android")
                .get()
                .build()

            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Download failed (HTTP ${response.code})")
                    )
                }
                val body = response.body ?: return@withContext Result.failure(
                    IllegalStateException("Empty APK response body")
                )
                val totalBytes = body.contentLength().takeIf { it > 0 } ?: release.apkSizeBytes
                var downloaded = 0L

                body.byteStream().use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                        output.flush()
                    }
                }
            }
            onProgress(1f)
            Result.success(targetFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun installApk(apkFile: File): InstallLaunchResult {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(settingsIntent)
                return InstallLaunchResult.OPENED_PERMISSION_SETTINGS
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
            InstallLaunchResult.LAUNCHED_INSTALLER
        } catch (_: Exception) {
            InstallLaunchResult.FAILED
        }
    }
}
