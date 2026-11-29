package com.whitestore.data.api

import android.content.Context
import android.text.Html
import android.util.Log
import com.whitestore.data.model.AppDetail
import com.whitestore.data.model.AppScreenshot
import com.whitestore.data.model.AppSource
import com.whitestore.data.model.AppSummaryItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

@Serializable
private data class IzzyIndexDto(
    val apps: List<IzzyAppDto> = emptyList(),
    val packages: Map<String, List<IzzyPackageDto>> = emptyMap()
)

@Serializable
private data class IzzyAppDto(
    val packageName: String = "",
    val authorName: String? = null,
    val categories: List<String> = emptyList(),
    val suggestedVersionCode: String? = null,
    val lastUpdated: Long? = null,
    val name: String? = null,
    val summary: String? = null,
    val description: String? = null,
    val icon: String? = null,
    val license: String? = null,
    val sourceCode: String? = null,
    val localized: Map<String, IzzyLocalizedDto> = emptyMap()
)

@Serializable
private data class IzzyLocalizedDto(
    val name: String? = null,
    val summary: String? = null,
    val description: String? = null,
    val icon: String? = null,
    val whatsNew: String? = null,
    val phoneScreenshots: List<String> = emptyList()
)

@Serializable
private data class IzzyPackageDto(
    val versionName: String? = null,
    val versionCode: Long = 0L,
    val apkName: String? = null,
    val size: Long? = null
)

data class IzzyCachedApp(
    val packageName: String,
    val appName: String,
    val authorName: String?,
    val summary: String?,
    val description: String?,
    val whatsNew: String?,
    val categories: List<String>,
    val iconUrl: String?,
    val screenshots: List<String>,
    val versionName: String?,
    val versionCode: Long?,
    val fileSize: Long?,
    val apkUrl: String?,
    val lastUpdated: Long
)

class IzzyOnDroidApiService(
    private val context: Context,
    private val client: OkHttpClient
) {
    private val TAG = "IzzyOnDroidApiService"
    private val REPO_BASE = "https://apt.izzysoft.de/fdroid/repo"
    private val INDEX_URL = "$REPO_BASE/index-v1.json"
    private val CACHE_TTL_MS = 12L * 60L * 60L * 1000L

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val mutex = Mutex()

    @Volatile
    private var cachedApps: List<IzzyCachedApp> = emptyList()

    @Volatile
    private var cachedMap: Map<String, IzzyCachedApp> = emptyMap()

    @Volatile
    private var lastLoadedMs: Long = 0L

    private val cacheFile: File
        get() = File(context.filesDir, "izzyondroid_index_v1.json")

    suspend fun getCatalogApps(limit: Int = 25): List<AppSummaryItem> {
        val apps = ensureIndexLoaded()
        return apps
            .sortedByDescending { it.lastUpdated }
            .take(limit)
            .map { it.toSummaryItem() }
    }

    suspend fun searchApps(query: String, limit: Int = 25): List<AppSummaryItem> {
        val apps = ensureIndexLoaded()
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return getCatalogApps(limit)

        return apps
            .asSequence()
            .filter {
                it.appName.lowercase().contains(trimmed) ||
                    it.packageName.lowercase().contains(trimmed) ||
                    (it.summary?.lowercase()?.contains(trimmed) == true) ||
                    (it.authorName?.lowercase()?.contains(trimmed) == true) ||
                    it.categories.any { c -> c.lowercase().contains(trimmed) }
            }
            .sortedWith(
                compareByDescending<IzzyCachedApp> { it.appName.lowercase().startsWith(trimmed) }
                    .thenByDescending { it.lastUpdated }
            )
            .take(limit)
            .map { it.toSummaryItem() }
            .toList()
    }

    suspend fun getAppDetail(packageName: String): AppDetail? {
        ensureIndexLoaded()
        val item = cachedMap[packageName] ?: return null
        return AppDetail(
            packageName = item.packageName,
            appName = item.appName,
            companyName = item.authorName ?: "IzzyOnDroid",
            categories = item.categories,
            shortDescription = item.summary,
            fullDescription = item.description ?: item.summary,
            fileSize = item.fileSize,
            versionName = item.versionName,
            versionCode = item.versionCode,
            iconUrl = item.iconUrl,
            whatsNew = item.whatsNew,
            fileUrls = item.screenshots.mapIndexed { idx, url ->
                AppScreenshot(fileUrl = url, ordinal = idx)
            },
            source = AppSource.IZZYONDROID,
            directDownloadUrl = item.apkUrl,
            sourceUrl = "https://apt.izzysoft.de/fdroid/index/apk/${item.packageName}"
        )
    }

    suspend fun refreshIndex(force: Boolean = true): Int {
        ensureIndexLoaded(forceRefresh = force)
        return cachedApps.size
    }

    fun getCachedCount(): Int = cachedApps.size

    private suspend fun ensureIndexLoaded(forceRefresh: Boolean = false): List<IzzyCachedApp> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!forceRefresh && cachedApps.isNotEmpty() && (now - lastLoadedMs) < CACHE_TTL_MS) {
            return@withContext cachedApps
        }

        mutex.withLock {
            val currentNow = System.currentTimeMillis()
            if (!forceRefresh && cachedApps.isNotEmpty() && (currentNow - lastLoadedMs) < CACHE_TTL_MS) {
                return@withLock cachedApps
            }

            try {
                val diskFresh = cacheFile.exists() && (currentNow - cacheFile.lastModified()) < CACHE_TTL_MS
                val rawJson = if (!forceRefresh && diskFresh) {
                    cacheFile.readText()
                } else {
                    val downloaded = downloadIndexJson()
                    if (downloaded != null) {
                        try {
                            cacheFile.writeText(downloaded)
                        } catch (e: Exception) {
                            Log.w(TAG, "Failed to save IzzyOnDroid index cache", e)
                        }
                        downloaded
                    } else if (cacheFile.exists()) {
                        cacheFile.readText()
                    } else {
                        null
                    }
                }

                if (!rawJson.isNullOrBlank()) {
                    val parsed = parseIndex(rawJson)
                    cachedApps = parsed
                    cachedMap = parsed.associateBy { it.packageName }
                    lastLoadedMs = System.currentTimeMillis()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load IzzyOnDroid index", e)
            }
            cachedApps
        }
    }

    private fun downloadIndexJson(): String? {
        return try {
            val request = Request.Builder()
                .url(INDEX_URL)
                .header("User-Agent", "IzzyWhite/1.0.0")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "downloadIndexJson failed: HTTP ${response.code}")
                    null
                } else {
                    response.body?.string()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "downloadIndexJson error", e)
            null
        }
    }

    private fun parseIndex(rawJson: String): List<IzzyCachedApp> {
        val dto = json.decodeFromString<IzzyIndexDto>(rawJson)
        val result = ArrayList<IzzyCachedApp>(dto.apps.size)

        for (app in dto.apps) {
            if (app.packageName.isBlank()) continue
            val pkgList = dto.packages[app.packageName].orEmpty()
            val suggestedCode = app.suggestedVersionCode?.toLongOrNull()
            val targetPkg = pkgList.firstOrNull { suggestedCode != null && it.versionCode == suggestedCode }
                ?: pkgList.maxByOrNull { it.versionCode }

            val preferredEntry = listOf("ru-RU", "ru", "en-US", "en")
                .firstNotNullOfOrNull { key -> app.localized[key]?.let { key to it } }
                ?: app.localized.entries.firstOrNull()?.let { it.key to it.value }

            val localeKey = preferredEntry?.first
            val loc = preferredEntry?.second

            val resolvedName = loc?.name?.takeIf { it.isNotBlank() }
                ?: app.name?.takeIf { it.isNotBlank() }
                ?: app.packageName

            val resolvedSummary = loc?.summary?.takeIf { it.isNotBlank() }
                ?: app.summary?.takeIf { it.isNotBlank() }

            val rawDesc = loc?.description?.takeIf { it.isNotBlank() }
                ?: app.description?.takeIf { it.isNotBlank() }
            val cleanDesc = rawDesc?.let { stripHtml(it) }

            val iconUrl = when {
                !loc?.icon.isNullOrBlank() && !localeKey.isNullOrBlank() ->
                    "$REPO_BASE/${app.packageName}/$localeKey/${loc?.icon}"
                !app.icon.isNullOrBlank() ->
                    "$REPO_BASE/icons-640/${app.icon}"
                else -> null
            }

            val screenshots = if (!localeKey.isNullOrBlank() && loc != null) {
                loc.phoneScreenshots.map { shot ->
                    "$REPO_BASE/${app.packageName}/$localeKey/phoneScreenshots/$shot"
                }
            } else emptyList()

            val apkUrl = targetPkg?.apkName?.takeIf { it.isNotBlank() }?.let { "$REPO_BASE/$it" }

            result.add(
                IzzyCachedApp(
                    packageName = app.packageName,
                    appName = resolvedName,
                    authorName = app.authorName,
                    summary = resolvedSummary,
                    description = cleanDesc,
                    whatsNew = loc?.whatsNew?.let { stripHtml(it) },
                    categories = app.categories,
                    iconUrl = iconUrl,
                    screenshots = screenshots,
                    versionName = targetPkg?.versionName,
                    versionCode = targetPkg?.versionCode ?: suggestedCode,
                    fileSize = targetPkg?.size,
                    apkUrl = apkUrl,
                    lastUpdated = app.lastUpdated ?: 0L
                )
            )
        }
        return result
    }

    private fun IzzyCachedApp.toSummaryItem(): AppSummaryItem {
        return AppSummaryItem(
            packageName = packageName,
            appName = appName,
            shortDescription = summary,
            iconUrl = iconUrl,
            versionCode = versionCode,
            companyName = authorName ?: "IzzyOnDroid",
            roundedDownloadsText = categories.firstOrNull() ?: "IzzyOnDroid",
            source = AppSource.IZZYONDROID,
            directDownloadUrl = apkUrl,
            sourceUrl = "https://apt.izzysoft.de/fdroid/index/apk/$packageName"
        )
    }

    private fun stripHtml(html: String): String {
        return Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT)
            .toString()
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }
}
