package com.whitestore.data.api

import android.util.Log
import com.whitestore.data.model.AppDetail
import com.whitestore.data.model.AppSource
import com.whitestore.data.model.AppSummaryItem
import com.whitestore.data.model.GithubAsset
import com.whitestore.data.model.GithubRelease
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap

@Serializable
private data class GithubRepoDto(
    val name: String = "",
    val full_name: String = "",
    val description: String? = null,
    val html_url: String = "",
    val stargazers_count: Long = 0L,
    val archived: Boolean = false,
    val owner: GithubOwnerDto = GithubOwnerDto()
)

@Serializable
private data class GithubOwnerDto(
    val login: String = "",
    val avatar_url: String? = null
)

class GithubReleasesApiService(
    private val client: OkHttpClient
) {
    private val TAG = "GithubReleasesApi"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val repoSummaryCache = ConcurrentHashMap<String, AppSummaryItem>()

    suspend fun getSavedApps(repos: Set<String>): List<AppSummaryItem> = withContext(Dispatchers.IO) {
        if (repos.isEmpty()) return@withContext emptyList()
        val semaphore = Semaphore(4)
        coroutineScope {
            repos.map { fullName ->
                async {
                    semaphore.withPermit {
                        repoSummaryCache[fullName] ?: fetchRepoSummary(fullName)
                    }
                }
            }.awaitAll().filterNotNull()
        }
    }

    suspend fun searchSavedApps(query: String, repos: Set<String>): List<AppSummaryItem> {
        if (repos.isEmpty()) return emptyList()
        val all = getSavedApps(repos)
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all
        return all.filter {
            it.appName.lowercase().contains(q) ||
                (it.githubRepo?.lowercase()?.contains(q) == true) ||
                (it.companyName?.lowercase()?.contains(q) == true) ||
                (it.shortDescription?.lowercase()?.contains(q) == true)
        }
    }

    suspend fun verifyAndFetchRepo(fullName: String): AppSummaryItem? = withContext(Dispatchers.IO) {
        fetchRepoSummary(fullName)
    }

    suspend fun getAppDetail(packageNameOrRepo: String): AppDetail? = withContext(Dispatchers.IO) {
        try {
            val fullName = packageNameOrRepo.removePrefix("gh:").trim()
            if (!fullName.contains("/")) return@withContext null

            val repo = fetchRepo(fullName)
            val release = fetchLatestRelease(fullName)
            val apkAsset = pickBestApkAsset(release?.assets.orEmpty())

            AppDetail(
                packageName = "gh:$fullName",
                appName = repo?.name ?: fullName.substringAfter('/'),
                companyName = repo?.owner?.login ?: fullName.substringBefore('/'),
                categories = listOf("GitHub Releases", "Open Source"),
                shortDescription = repo?.description,
                fullDescription = repo?.description ?: "Репозиторий GitHub: $fullName",
                fileSize = apkAsset?.size,
                versionName = release?.tag_name?.takeIf { it.isNotBlank() },
                downloads = repo?.stargazers_count,
                iconUrl = repo?.owner?.avatar_url,
                whatsNew = release?.body?.takeIf { it.isNotBlank() },
                source = AppSource.GITHUB_RELEASES,
                directDownloadUrl = apkAsset?.browser_download_url,
                sourceUrl = release?.html_url?.takeIf { it.isNotBlank() }
                    ?: repo?.html_url
                    ?: "https://github.com/$fullName/releases",
                githubRepo = fullName
            )
        } catch (e: Exception) {
            Log.e(TAG, "getAppDetail error for $packageNameOrRepo", e)
            null
        }
    }

    private fun fetchRepoSummary(fullName: String): AppSummaryItem? {
        val repo = fetchRepo(fullName) ?: return null
        val item = repo.toSummaryItem()
        repoSummaryCache[fullName] = item
        return item
    }

    private fun fetchRepo(fullName: String): GithubRepoDto? {
        return try {
            val request = Request.Builder()
                .url("https://api.github.com/repos/$fullName")
                .header("Accept", "application/vnd.github.v3+json")
                .header("User-Agent", "IzzyWhiteApp")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string() ?: return null
                json.decodeFromString<GithubRepoDto>(body)
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun fetchLatestRelease(fullName: String): GithubRelease? {
        try {
            val latestReq = Request.Builder()
                .url("https://api.github.com/repos/$fullName/releases/latest")
                .header("Accept", "application/vnd.github.v3+json")
                .header("User-Agent", "IzzyWhiteApp")
                .get()
                .build()
            client.newCall(latestReq).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string()
                    if (!body.isNullOrBlank()) {
                        return json.decodeFromString<GithubRelease>(body)
                    }
                }
            }

            // Fallback to recent releases list (e.g., if only pre-releases exist)
            val listReq = Request.Builder()
                .url("https://api.github.com/repos/$fullName/releases?per_page=3")
                .header("Accept", "application/vnd.github.v3+json")
                .header("User-Agent", "IzzyWhiteApp")
                .get()
                .build()
            client.newCall(listReq).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string()
                    if (!body.isNullOrBlank()) {
                        val releases = json.decodeFromString<List<GithubRelease>>(body)
                        return releases.firstOrNull { r ->
                            r.assets.any { it.name.endsWith(".apk", ignoreCase = true) }
                        } ?: releases.firstOrNull()
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "fetchLatestRelease failed for $fullName", e)
        }
        return null
    }

    private fun pickBestApkAsset(assets: List<GithubAsset>): GithubAsset? {
        val apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        if (apks.isEmpty()) return null
        return apks.firstOrNull { it.name.contains("arm64", ignoreCase = true) }
            ?: apks.firstOrNull { it.name.contains("universal", ignoreCase = true) }
            ?: apks.firstOrNull { !it.name.contains("debug", ignoreCase = true) }
            ?: apks.first()
    }

    private fun GithubRepoDto.toSummaryItem(): AppSummaryItem {
        val starsText = if (stargazers_count >= 1000) {
            String.format(java.util.Locale.US, "★ %.1fk", stargazers_count / 1000.0)
        } else {
            "★ $stargazers_count"
        }
        return AppSummaryItem(
            packageName = "gh:$full_name",
            appName = name,
            shortDescription = description,
            iconUrl = owner.avatar_url,
            companyName = owner.login,
            roundedDownloadsText = starsText,
            source = AppSource.GITHUB_RELEASES,
            sourceUrl = html_url,
            githubRepo = full_name
        )
    }
}
