package com.example.updater

import com.example.BuildConfig
import com.example.core.model.GitHubReleaseInfo
import com.example.core.model.ReleaseCheckState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object VersionComparator {
    fun normalize(version: String): List<Int> {
        val cleaned = version.trim().removePrefix("v").removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        if (cleaned.isBlank()) return listOf(0)
        return cleaned.split(".").map { part ->
            part.filter { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    fun isRemoteNewer(remoteTagOrVersion: String, currentVersion: String): Boolean {
        val remote = normalize(remoteTagOrVersion)
        val local = normalize(currentVersion)
        val maxLen = maxOf(remote.size, local.size)
        for (i in 0 until maxLen) {
            val r = remote.getOrElse(i) { 0 }
            val l = local.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }
}

@Serializable
private data class GitHubAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L
)

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "v1.0.0",
    val name: String? = null,
    val body: String? = null,
    @SerialName("published_at") val publishedAt: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<GitHubAssetDto> = emptyList()
)

class GitHubReleaseService {

    private val jsonParser = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun buildLatestReleaseWebUrl(owner: String, repo: String): String {
        val cleanOwner = owner.trim().ifBlank { "OWNER" }
        val cleanRepo = repo.trim().ifBlank { "REPOSITORY" }
        return "https://github.com/$cleanOwner/$cleanRepo/releases/latest"
    }

    suspend fun fetchLatestRelease(
        owner: String,
        repo: String,
        installedVersion: String = BuildConfig.VERSION_NAME
    ): ReleaseCheckState = withContext(Dispatchers.IO) {
        val cleanOwner = owner.trim()
        val cleanRepo = repo.trim()
        if (cleanOwner.isBlank() || cleanRepo.isBlank() ||
            cleanOwner == "OWNER" || cleanRepo == "REPOSITORY"
        ) {
            return@withContext ReleaseCheckState.NotConfigured(
                "أدخل اسم مستخدم GitHub واسم المستودع في الإعدادات لتفعيل فحص التحديثات التلقائي."
            )
        }

        val apiUrl = "https://api.github.com/repos/$cleanOwner/$cleanRepo/releases/latest"
        val request = Request.Builder()
            .url(apiUrl)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "NEGM-Android-Updater/${BuildConfig.VERSION_NAME}")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    404 -> ReleaseCheckState.NoPublishedRelease("$cleanOwner/$cleanRepo")
                    in 200..299 -> {
                        val bodyStr = response.body?.string().orEmpty()
                        val info = parseReleaseJson(bodyStr, installedVersion)
                        if (info.isNewerThanInstalled) {
                            ReleaseCheckState.UpdateAvailable(info)
                        } else {
                            ReleaseCheckState.UpToDate(info)
                        }
                    }
                    else -> ReleaseCheckState.Error("GitHub API HTTP ${response.code}")
                }
            }
        } catch (t: Throwable) {
            ReleaseCheckState.Error(t.localizedMessage ?: "تعذر الاتصال بـ GitHub")
        }
    }

    fun parseReleaseJson(rawJson: String, installedVersion: String): GitHubReleaseInfo {
        val dto = jsonParser.decodeFromString<GitHubReleaseDto>(rawJson)
        val tagName = dto.tagName.ifBlank { "v1.0.0" }
        val title = dto.name?.takeIf { it.isNotBlank() } ?: tagName
        val changelog = dto.body?.takeIf { it.isNotBlank() }
            ?: "إصدار جديد من التطبيق عبر GitHub Releases."

        val apkAsset = dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
        val newer = VersionComparator.isRemoteNewer(tagName, installedVersion)

        return GitHubReleaseInfo(
            tagName = tagName,
            versionName = tagName.removePrefix("v").removePrefix("V"),
            title = title,
            changelog = changelog,
            publishedAt = dto.publishedAt,
            htmlUrl = dto.htmlUrl,
            apkDownloadUrl = apkAsset?.browserDownloadUrl,
            apkAssetName = apkAsset?.name,
            apkSizeBytes = apkAsset?.size,
            isNewerThanInstalled = newer
        )
    }
}
