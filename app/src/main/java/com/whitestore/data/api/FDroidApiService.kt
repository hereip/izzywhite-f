package com.whitestore.data.api

import android.util.Log
import com.whitestore.data.model.AppDetail
import com.whitestore.data.model.AppSource
import com.whitestore.data.model.AppSummaryItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

@Serializable
private data class FDroidSearchResponse(
    val apps: List<FDroidSearchApp> = emptyList()
)

@Serializable
private data class FDroidSearchApp(
    val name: String = "",
    val summary: String? = null,
    val icon: String? = null,
    val url: String = ""
)

@Serializable
private data class FDroidPackageResponse(
    val packageName: String = "",
    val suggestedVersionCode: Long? = null,
    val packages: List<FDroidPackageVersion> = emptyList()
)

@Serializable
private data class FDroidPackageVersion(
    val versionName: String = "",
    val versionCode: Long = 0L
)

class FDroidApiService(
    private val client: OkHttpClient
) {
    private val TAG = "FDroidApiService"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    suspend fun searchApps(query: String, limit: Int = 25): List<AppSummaryItem> = withContext(Dispatchers.IO) {
        try {
            val trimmed = query.trim().ifEmpty { "android" }
            val url = "https://search.f-droid.org/api/search_apps".toHttpUrl().newBuilder()
                .addQueryParameter("q", trimmed)
                .build()

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "IzzyWhite/1.0.0")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "searchApps failed: HTTP ${response.code}")
                    return@withContext emptyList()
                }
                val body = response.body?.string() ?: return@withContext emptyList()
                val parsed = json.decodeFromString<FDroidSearchResponse>(body)
                parsed.apps.take(limit).mapNotNull { item ->
                    val pkg = item.url.trimEnd('/').substringAfterLast('/').trim()
                    if (pkg.isBlank()) return@mapNotNull null
                    AppSummaryItem(
                        packageName = pkg,
                        appName = item.name.ifBlank { pkg },
                        shortDescription = item.summary,
                        iconUrl = item.icon,
                        companyName = "F-Droid",
                        roundedDownloadsText = "FOSS",
                        source = AppSource.FDROID,
                        sourceUrl = "https://f-droid.org/packages/$pkg/"
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "searchApps error", e)
            emptyList()
        }
    }

    suspend fun getAppDetail(packageName: String, cachedSummary: AppSummaryItem? = null): AppDetail? = withContext(Dispatchers.IO) {
        try {
            val pkg = packageName.trim()
            if (pkg.isEmpty()) return@withContext null

            val url = "https://f-droid.org/api/v1/packages/$pkg"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "IzzyWhite/1.0.0")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "getAppDetail failed for $pkg: HTTP ${response.code}")
                    return@withContext null
                }
                val body = response.body?.string() ?: return@withContext null
                val parsed = json.decodeFromString<FDroidPackageResponse>(body)
                val targetVersion = parsed.packages.firstOrNull {
                    parsed.suggestedVersionCode != null && it.versionCode == parsed.suggestedVersionCode
                } ?: parsed.packages.maxByOrNull { it.versionCode }

                val versionCode = targetVersion?.versionCode ?: parsed.suggestedVersionCode
                val apkUrl = versionCode?.let { "https://f-droid.org/repo/${pkg}_$it.apk" }

                AppDetail(
                    packageName = pkg,
                    appName = cachedSummary?.appName?.ifBlank { pkg } ?: pkg,
                    companyName = cachedSummary?.companyName ?: "F-Droid",
                    categories = listOf("F-Droid", "Open Source"),
                    shortDescription = cachedSummary?.shortDescription,
                    fullDescription = cachedSummary?.shortDescription ?: "Приложение из официального каталога F-Droid.",
                    versionName = targetVersion?.versionName,
                    versionCode = versionCode,
                    iconUrl = cachedSummary?.iconUrl ?: "https://f-droid.org/repo/$pkg/en-US/icon.png",
                    source = AppSource.FDROID,
                    directDownloadUrl = apkUrl,
                    sourceUrl = "https://f-droid.org/packages/$pkg/"
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "getAppDetail error for $packageName", e)
            null
        }
    }
}
