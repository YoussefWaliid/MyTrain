package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.utils.ArabicTextUtils
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GitHubAssetDto(
    val name: String,
    @Json(name = "browser_download_url") val browserDownloadUrl: String,
    val size: Long = 0L
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseDto(
    @Json(name = "tag_name") val tagName: String,
    val name: String? = null,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    @Json(name = "html_url") val htmlUrl: String = "",
    val assets: List<GitHubAssetDto> = emptyList()
)

data class AppUpdateInfo(
    val tagName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val htmlUrl: String
)

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data object UpToDate : AppUpdateUiState
    data class Available(val info: AppUpdateInfo) : AppUpdateUiState
    data class Downloading(
        val info: AppUpdateInfo,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateUiState
    data class ReadyToInstall(val info: AppUpdateInfo, val apkFile: File) : AppUpdateUiState
    data class Error(val messageAr: String, val messageEn: String) : AppUpdateUiState
}

class AppUpdateRepository(private val context: Context) {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val releaseAdapter = moshi.adapter(GitHubReleaseDto::class.java)

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _updateState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val updateState: StateFlow<AppUpdateUiState> = _updateState.asStateFlow()

    fun isRepoConfigured(repoSlug: String): Boolean {
        val clean = repoSlug.trim()
        return clean.contains("/") &&
            !clean.equals("OWNER/REPO", ignoreCase = true) &&
            clean.split("/").let { it.size == 2 && it[0].isNotBlank() && it[1].isNotBlank() }
    }

    suspend fun checkForUpdates(repoSlug: String, silentIfUnconfigured: Boolean = false) {
        val cleanSlug = repoSlug.trim()
        if (!isRepoConfigured(cleanSlug)) {
            if (!silentIfUnconfigured) {
                _updateState.value = AppUpdateUiState.Error(
                    messageAr = "يرجى إدخال اسم مستودع GitHub بصيغة OWNER/REPO في الإعدادات.",
                    messageEn = "Please set your GitHub repository as OWNER/REPO in Settings."
                )
            }
            return
        }

        _updateState.value = AppUpdateUiState.Checking
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "https://api.github.com/repos/$cleanSlug/releases/latest"
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "Qitari-Android-App")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("HTTP ${response.code}")
                    }
                    val body = response.body?.string() ?: error("Empty response")
                    val dto = releaseAdapter.fromJson(body) ?: error("Invalid release JSON")
                    if (dto.draft) error("Draft release")

                    val apkAsset = dto.assets.firstOrNull {
                        it.name.endsWith(".apk", ignoreCase = true)
                    } ?: error("No APK asset attached to ${dto.tagName}")

                    val isNewer = compareVersions(dto.tagName, BuildConfig.VERSION_NAME) > 0
                    if (isNewer) {
                        val info = AppUpdateInfo(
                            tagName = ArabicTextUtils.sanitizeExternalText(dto.tagName),
                            releaseTitle = ArabicTextUtils.sanitizeExternalText(dto.name ?: dto.tagName),
                            releaseNotes = ArabicTextUtils.sanitizeExternalText(dto.body).ifBlank {
                                "تحديث جديد للتطبيق جاهز للتنزيل والتثبيت."
                            },
                            apkDownloadUrl = apkAsset.browserDownloadUrl,
                            apkFileName = ArabicTextUtils.sanitizeExternalText(apkAsset.name)
                                .replace(Regex("[^a-zA-Z0-9._-]"), "_"),
                            apkSizeBytes = apkAsset.size,
                            htmlUrl = dto.htmlUrl
                        )
                        _updateState.value = AppUpdateUiState.Available(info)
                    } else {
                        _updateState.value = AppUpdateUiState.UpToDate
                    }
                }
            }.onFailure { err ->
                if (!silentIfUnconfigured) {
                    _updateState.value = AppUpdateUiState.Error(
                        messageAr = "تعذر التحقق من التحديثات: ${err.message}",
                        messageEn = "Failed to check updates: ${err.message}"
                    )
                } else {
                    _updateState.value = AppUpdateUiState.Idle
                }
            }
        }
    }

    suspend fun downloadUpdate(info: AppUpdateInfo) {
        withContext(Dispatchers.IO) {
            runCatching {
                require(info.apkDownloadUrl.startsWith("https://")) { "HTTPS required" }
                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
                // Remove stale APKs before downloading the new one
                updatesDir.listFiles()?.forEach { it.delete() }

                val targetFile = File(updatesDir, info.apkFileName.ifBlank { "qitari-update.apk" })
                val request = Request.Builder()
                    .url(info.apkDownloadUrl)
                    .header("User-Agent", "Qitari-Android-App")
                    .build()

                _updateState.value = AppUpdateUiState.Downloading(
                    info = info,
                    progress = 0f,
                    downloadedBytes = 0L,
                    totalBytes = info.apkSizeBytes
                )

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("HTTP ${response.code}")
                    val body = response.body ?: error("Empty APK body")
                    val total = body.contentLength().takeIf { it > 0L } ?: info.apkSizeBytes

                    body.byteStream().use { input ->
                        targetFile.outputStream().use { output ->
                            val buffer = ByteArray(8192)
                            var bytesRead: Int
                            var downloaded = 0L
                            var lastEmitTime = 0L

                            while (input.read(buffer).also { bytesRead = it } != -1) {
                                output.write(buffer, 0, bytesRead)
                                downloaded += bytesRead
                                val now = System.currentTimeMillis()
                                if (now - lastEmitTime >= 120L || downloaded == total) {
                                    lastEmitTime = now
                                    val progress = if (total > 0L) {
                                        (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    }
                                    _updateState.value = AppUpdateUiState.Downloading(
                                        info = info,
                                        progress = progress,
                                        downloadedBytes = downloaded,
                                        totalBytes = total
                                    )
                                }
                            }
                        }
                    }
                }

                require(targetFile.exists() && targetFile.length() > 0L) { "Downloaded APK is empty" }
                _updateState.value = AppUpdateUiState.ReadyToInstall(info, targetFile)
            }.onFailure { err ->
                _updateState.value = AppUpdateUiState.Error(
                    messageAr = "فشل تنزيل التحديث: ${err.message}",
                    messageEn = "Download failed: ${err.message}"
                )
            }
        }
    }

    fun dismissBanner() {
        if (_updateState.value is AppUpdateUiState.Available) {
            _updateState.value = AppUpdateUiState.Idle
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun buildUnknownSourcesSettingsIntent(): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        } else {
            null
        }
    }

    fun buildInstallApkIntent(apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    companion object {
        /**
         * Compares version tags like "v1", "v1.1", "v1.10" against "1.0".
         * Returns > 0 when remote is newer, 0 when equal, < 0 when older.
         */
        fun compareVersions(remoteTag: String, currentVersion: String): Int {
            fun parseParts(v: String): List<Int> {
                val cleaned = v.trim().removePrefix("v").removePrefix("V")
                    .substringBefore("-")
                val nums = cleaned.split(".").map { it.toIntOrNull() ?: 0 }.toMutableList()
                while (nums.size > 1 && nums.last() == 0) {
                    nums.removeAt(nums.lastIndex)
                }
                return if (nums.isEmpty()) listOf(0) else nums
            }

            val r = parseParts(remoteTag)
            val c = parseParts(currentVersion)
            val maxLen = maxOf(r.size, c.size)
            for (i in 0 until maxLen) {
                val rv = r.getOrElse(i) { 0 }
                val cv = c.getOrElse(i) { 0 }
                if (rv != cv) return rv.compareTo(cv)
            }
            return 0
        }
    }
}
