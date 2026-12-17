package com.example.system

import android.content.Context
import com.example.BuildConfig
import com.example.data.remote.NoctyHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import okhttp3.Request
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Header
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val currentVersion: String,
    val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    val latestVersion: String,
    val remoteVersionCode: Int = BuildConfig.VERSION_CODE,
    val isUpdateAvailable: Boolean,
    val changelog: String,
    val downloadUrl: String,
    val apkUrl: String = "",
    val apkSizeBytes: Long = 0L,
    val apkSha256: String = "",
    val packUrl: String = "",
    val packSizeBytes: Long = 0L,
    val packSha256: String = "",
    val packFromVersionCode: Int = 0,
    val releasePageUrl: String = "https://github.com/bikinkaryastudio/nocty-apk/releases",
    val checkedAtMs: Long = System.currentTimeMillis()
) {
    val hasDirectApk: Boolean
        get() = apkUrl.isNotBlank() &&
            (apkUrl.endsWith(".apk", ignoreCase = true) || apkUrl.contains(".apk?", ignoreCase = true))

    val hasDirectPackForCurrentVersion: Boolean
        get() = packUrl.isNotBlank() &&
            (packFromVersionCode <= 0 || packFromVersionCode == currentVersionCode)
}

private interface GitHubReleaseRetrofitService {
    @GET("repos/bikinkaryastudio/nocty-apk/releases/latest")
    suspend fun getLatestRelease(
        @Header("Accept") accept: String = "application/vnd.github+json",
        @Header("User-Agent") userAgent: String = "NOCTY-Android/${BuildConfig.VERSION_NAME}"
    ): Response<ResponseBody>
}

object NoctyUpdateChecker {

    private const val PREFS_NAME = "nocty_update_checker_prefs"
    private const val KEY_LAST_CHECK_MS = "last_update_check_ms"
    private const val KEY_CACHED_VERSION = "cached_latest_version"
    private const val KEY_CACHED_VERSION_CODE = "cached_latest_version_code"
    private const val KEY_CACHED_CHANGELOG = "cached_changelog"
    private const val KEY_CACHED_APK_URL = "cached_apk_url"
    private const val KEY_CACHED_APK_SIZE_BYTES = "cached_apk_size_bytes"
    private const val KEY_CACHED_APK_SHA256 = "cached_apk_sha256"
    private const val KEY_CACHED_PACK_URL = "cached_pack_url"
    private const val KEY_CACHED_PACK_SIZE_BYTES = "cached_pack_size_bytes"
    private const val KEY_CACHED_PACK_SHA256 = "cached_pack_sha256"
    private const val KEY_CACHED_PACK_FROM_CODE = "cached_pack_from_code"
    private const val KEY_CACHED_PAGE_URL = "cached_page_url"
    private const val KEY_LAST_NOTIFIED_VERSION_CODE = "last_notified_version_code"
    private const val FALLBACK_MANIFEST_URL =
        "https://raw.githubusercontent.com/bikinkaryastudio/nocty-apk/main/version.json"
    private const val DEFAULT_RELEASES_URL = "https://github.com/bikinkaryastudio/nocty-apk/releases"

    private val CHECK_INTERVAL_MS = TimeUnit.MINUTES.toMillis(5)
    private val VERSION_CODE_BODY_REGEX = Regex(
        pattern = "(?:versionCode|version_code)\\s*[:=]\\s*(\\d+)",
        option = RegexOption.IGNORE_CASE
    )
    private val SHA256_REGEX = Regex("([a-fA-F0-9]{64})")

    private val service: GitHubReleaseRetrofitService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(NoctyHttp.client)
            .build()
            .create(GitHubReleaseRetrofitService::class.java)
    }

    /**
     * Checks GitHub Releases API (and optional version.json manifest) at most once every 6 hours
     * unless [force] is true.
     */
    suspend fun checkForUpdatesIfDue(
        context: Context,
        force: Boolean = false
    ): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lastCheckMs = prefs.getLong(KEY_LAST_CHECK_MS, 0L)

        if (!force && (now - lastCheckMs) < CHECK_INTERVAL_MS) {
            val cached = readCachedInfo(prefs, lastCheckMs)
            if (cached != null) {
                return@withContext Result.success(cached)
            }
        }

        val fresh = checkForUpdates()
        fresh.onSuccess { info ->
            prefs.edit()
                .putLong(KEY_LAST_CHECK_MS, now)
                .putString(KEY_CACHED_VERSION, info.latestVersion)
                .putInt(KEY_CACHED_VERSION_CODE, info.remoteVersionCode)
                .putString(KEY_CACHED_CHANGELOG, info.changelog)
                .putString(KEY_CACHED_APK_URL, info.apkUrl)
                .putLong(KEY_CACHED_APK_SIZE_BYTES, info.apkSizeBytes)
                .putString(KEY_CACHED_APK_SHA256, info.apkSha256)
                .putString(KEY_CACHED_PACK_URL, info.packUrl)
                .putLong(KEY_CACHED_PACK_SIZE_BYTES, info.packSizeBytes)
                .putString(KEY_CACHED_PACK_SHA256, info.packSha256)
                .putInt(KEY_CACHED_PACK_FROM_CODE, info.packFromVersionCode)
                .putString(KEY_CACHED_PAGE_URL, info.releasePageUrl)
                .apply()
        }
        fresh
    }

    fun getLastNotifiedVersionCode(context: Context): Int =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_LAST_NOTIFIED_VERSION_CODE, 0)

    fun markVersionNotified(context: Context, versionCode: Int) {
        if (versionCode <= 0) return
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_LAST_NOTIFIED_VERSION_CODE, versionCode)
            .apply()
    }

    fun shouldNotifyNewRelease(context: Context, info: AppUpdateInfo): Boolean {
        if (!info.isUpdateAvailable) return false
        val localCode = BuildConfig.VERSION_CODE
        if (info.remoteVersionCode <= localCode) return false
        return info.remoteVersionCode > getLastNotifiedVersionCode(context)
    }

    suspend fun checkForUpdates(): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        val currentVersion = BuildConfig.VERSION_NAME.ifBlank { "1.0.0" }
        val localCode = BuildConfig.VERSION_CODE

        runCatching {
            // 1. Primary source: GitHub Releases API
            val response = runCatching { service.getLatestRelease() }.getOrNull()
            if (response != null && response.isSuccessful) {
                val raw = response.body()?.string().orEmpty()
                val obj = runCatching { NoctyHttp.json.parseToJsonElement(raw).jsonObject }.getOrNull()
                if (obj != null) {
                    val tag = obj.str("tag_name").orEmpty().removePrefix("v").ifBlank { currentVersion }
                    val body = obj.str("body").orEmpty().ifBlank {
                        "• Peningkatan UI iOS Liquid Glass & animasi spring\n" +
                            "• Performa mesin audio Media3 & NOCTY AI Radio DJ\n" +
                            "• Perbaikan bug serta stabilitas latar belakang"
                    }
                    val htmlUrl = obj.str("html_url").orEmpty().ifBlank { DEFAULT_RELEASES_URL }
                    val assets = obj.arr("assets")

                    // Check if release attaches a version.json manifest for exact versionCode & checksums
                    val versionManifestUrl = findAssetInfo(assets) { name ->
                        name.equals("version.json", ignoreCase = true)
                    }?.first
                    val manifestInfo = versionManifestUrl?.let { fetchVersionManifest(it) }

                    val apkAsset = findAssetInfo(assets) { name ->
                        name.endsWith(".apk", ignoreCase = true) &&
                            !name.contains("delta", ignoreCase = true) &&
                            !name.contains("pack", ignoreCase = true)
                    } ?: findAssetInfo(assets) { name ->
                        name.endsWith(".apk", ignoreCase = true)
                    }
                    val packAsset = findAssetInfo(assets) { name ->
                        (name.endsWith(".nocty-pack", ignoreCase = true) ||
                            name.endsWith(".patch", ignoreCase = true) ||
                            name.contains("from_$localCode", ignoreCase = true) ||
                            name.contains("from-$localCode", ignoreCase = true)) &&
                            (name.endsWith(".apk", ignoreCase = true) ||
                                name.endsWith(".nocty-pack", ignoreCase = true) ||
                                name.endsWith(".patch", ignoreCase = true))
                    }
                    val shaAssetUrl = findAssetInfo(assets) { name ->
                        name.endsWith(".sha256", ignoreCase = true)
                    }?.first

                    val directApkUrl = manifestInfo?.apkUrl?.takeIf { it.isNotBlank() }
                        ?: apkAsset?.first.orEmpty()
                    val directApkSizeBytes = (manifestInfo?.apkSizeBytes?.takeIf { it > 0L }
                        ?: apkAsset?.second ?: 0L).coerceAtLeast(0L)
                    val directApkSha256 = manifestInfo?.apkSha256?.takeIf { it.isNotBlank() }
                        ?: shaAssetUrl?.let { fetchSha256Text(it) }.orEmpty()

                    val directPackUrl = manifestInfo?.packUrl?.takeIf { it.isNotBlank() }
                        ?: packAsset?.first.orEmpty()
                    val directPackSizeBytes = (manifestInfo?.packSizeBytes?.takeIf { it > 0L }
                        ?: packAsset?.second ?: 0L).coerceAtLeast(0L)
                    val directPackSha256 = manifestInfo?.packSha256.orEmpty()
                    val directPackFromCode = manifestInfo?.packFromVersionCode?.takeIf { it > 0 }
                        ?: if (packAsset != null) localCode else 0

                    val finalVersion = manifestInfo?.versionName?.takeIf { it.isNotBlank() } ?: tag
                    val finalChangelog = manifestInfo?.changelog?.takeIf { it.isNotBlank() } ?: body

                    val explicitCode = manifestInfo?.versionCode
                        ?: parseVersionCodeFromBody(body)
                    val semverNewer = compareSemver(finalVersion, currentVersion) > 0
                    val remoteCode = when {
                        explicitCode != null && explicitCode > 0 -> explicitCode
                        semverNewer -> localCode + 1
                        else -> localCode
                    }
                    val hasUpdate = remoteCode > localCode || semverNewer

                    return@runCatching AppUpdateInfo(
                        currentVersion = currentVersion,
                        currentVersionCode = localCode,
                        latestVersion = finalVersion,
                        remoteVersionCode = remoteCode,
                        isUpdateAvailable = hasUpdate,
                        changelog = finalChangelog,
                        downloadUrl = directApkUrl.ifBlank { htmlUrl },
                        apkUrl = directApkUrl,
                        apkSizeBytes = directApkSizeBytes,
                        apkSha256 = directApkSha256,
                        packUrl = directPackUrl,
                        packSizeBytes = directPackSizeBytes,
                        packSha256 = directPackSha256,
                        packFromVersionCode = directPackFromCode,
                        releasePageUrl = htmlUrl
                    )
                }
            }

            // 2. Secondary source: direct version.json manifest in repository
            val fallbackManifest = fetchVersionManifest(FALLBACK_MANIFEST_URL)
            if (fallbackManifest != null) {
                val remoteVer = fallbackManifest.versionName.ifBlank { currentVersion }
                val semverNewer = compareSemver(remoteVer, currentVersion) > 0
                val remoteCode = fallbackManifest.versionCode.takeIf { it > 0 }
                    ?: if (semverNewer) localCode + 1 else localCode
                val hasUpdate = remoteCode > localCode || semverNewer
                return@runCatching AppUpdateInfo(
                    currentVersion = currentVersion,
                    currentVersionCode = localCode,
                    latestVersion = remoteVer,
                    remoteVersionCode = remoteCode,
                    isUpdateAvailable = hasUpdate,
                    changelog = fallbackManifest.changelog.ifBlank {
                        "• Pembaruan performa Liquid Glass & stabilitas pemutaran."
                    },
                    downloadUrl = fallbackManifest.apkUrl.ifBlank { DEFAULT_RELEASES_URL },
                    apkUrl = fallbackManifest.apkUrl,
                    apkSizeBytes = fallbackManifest.apkSizeBytes,
                    apkSha256 = fallbackManifest.apkSha256,
                    packUrl = fallbackManifest.packUrl,
                    packSizeBytes = fallbackManifest.packSizeBytes,
                    packSha256 = fallbackManifest.packSha256,
                    packFromVersionCode = fallbackManifest.packFromVersionCode,
                    releasePageUrl = DEFAULT_RELEASES_URL
                )
            }

            // 3. Fallback when repository has no published GitHub Release tag or version.json yet
            AppUpdateInfo(
                currentVersion = currentVersion,
                currentVersionCode = localCode,
                latestVersion = currentVersion,
                remoteVersionCode = localCode,
                isUpdateAvailable = false,
                changelog = "• Mesin audio Media3 + Equalizer 5-Band\n" +
                    "• UI iOS 26 Liquid Glass Pitch Black\n" +
                    "• NOCTY AI Radio DJ & Mini Podcast\n" +
                    "• Sinkronisasi real-time Nocty Twin",
                downloadUrl = DEFAULT_RELEASES_URL,
                apkUrl = "",
                releasePageUrl = DEFAULT_RELEASES_URL
            )
        }
    }

    private fun readCachedInfo(
        prefs: android.content.SharedPreferences,
        checkedAtMs: Long
    ): AppUpdateInfo? {
        val latest = prefs.getString(KEY_CACHED_VERSION, null) ?: return null
        val remoteCode = prefs.getInt(KEY_CACHED_VERSION_CODE, BuildConfig.VERSION_CODE)
        val localCode = BuildConfig.VERSION_CODE
        val currentVersion = BuildConfig.VERSION_NAME.ifBlank { "1.0.0" }
        val apkUrl = prefs.getString(KEY_CACHED_APK_URL, "").orEmpty()
        val apkSizeBytes = prefs.getLong(KEY_CACHED_APK_SIZE_BYTES, 0L).coerceAtLeast(0L)
        val apkSha256 = prefs.getString(KEY_CACHED_APK_SHA256, "").orEmpty()
        val packUrl = prefs.getString(KEY_CACHED_PACK_URL, "").orEmpty()
        val packSizeBytes = prefs.getLong(KEY_CACHED_PACK_SIZE_BYTES, 0L).coerceAtLeast(0L)
        val packSha256 = prefs.getString(KEY_CACHED_PACK_SHA256, "").orEmpty()
        val packFromCode = prefs.getInt(KEY_CACHED_PACK_FROM_CODE, 0)
        val pageUrl = prefs.getString(KEY_CACHED_PAGE_URL, DEFAULT_RELEASES_URL)
            .orEmpty()
            .ifBlank { DEFAULT_RELEASES_URL }
        val isAvailable = remoteCode > localCode || compareSemver(latest, currentVersion) > 0
        return AppUpdateInfo(
            currentVersion = currentVersion,
            currentVersionCode = localCode,
            latestVersion = latest,
            remoteVersionCode = remoteCode,
            isUpdateAvailable = isAvailable,
            changelog = prefs.getString(KEY_CACHED_CHANGELOG, "").orEmpty(),
            downloadUrl = apkUrl.ifBlank { pageUrl },
            apkUrl = apkUrl,
            apkSizeBytes = apkSizeBytes,
            apkSha256 = apkSha256,
            packUrl = packUrl,
            packSizeBytes = packSizeBytes,
            packSha256 = packSha256,
            packFromVersionCode = packFromCode,
            releasePageUrl = pageUrl,
            checkedAtMs = checkedAtMs
        )
    }

    private fun findAssetInfo(
        assets: JsonArray?,
        namePredicate: (String) -> Boolean
    ): Pair<String, Long>? {
        if (assets == null) return null
        for (el in assets) {
            val obj = runCatching { el.jsonObject }.getOrNull() ?: continue
            val name = obj.str("name").orEmpty()
            if (namePredicate(name)) {
                val dl = obj.str("browser_download_url").orEmpty()
                val size = (obj["size"] as? JsonPrimitive)?.longOrNull?.coerceAtLeast(0L) ?: 0L
                if (dl.isNotBlank()) return dl to size
            }
        }
        return null
    }

    private data class VersionManifestDto(
        val versionCode: Int,
        val versionName: String,
        val changelog: String,
        val apkUrl: String,
        val apkSizeBytes: Long = 0L,
        val apkSha256: String = "",
        val packUrl: String = "",
        val packSizeBytes: Long = 0L,
        val packSha256: String = "",
        val packFromVersionCode: Int = 0
    )

    private fun fetchVersionManifest(url: String): VersionManifestDto? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "NOCTY-Android/${BuildConfig.VERSION_NAME}")
                .build()
            NoctyHttp.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty()
                val obj = NoctyHttp.json.parseToJsonElement(raw).jsonObject
                VersionManifestDto(
                    versionCode = obj.int("versionCode") ?: 0,
                    versionName = obj.str("versionName").orEmpty().removePrefix("v"),
                    changelog = obj.str("changelog").orEmpty(),
                    apkUrl = obj.str("apkUrl").orEmpty(),
                    apkSizeBytes = (obj["apkSizeBytes"] as? JsonPrimitive)?.longOrNull?.coerceAtLeast(0L) ?: 0L,
                    apkSha256 = obj.str("apkSha256").orEmpty(),
                    packUrl = obj.str("packUrl").orEmpty(),
                    packSizeBytes = (obj["packSizeBytes"] as? JsonPrimitive)?.longOrNull?.coerceAtLeast(0L) ?: 0L,
                    packSha256 = obj.str("packSha256").orEmpty(),
                    packFromVersionCode = obj.int("packFromVersionCode") ?: 0
                )
            }
        }.getOrNull()
    }

    private fun fetchSha256Text(url: String): String {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "text/plain, */*")
                .header("User-Agent", "NOCTY-Android/${BuildConfig.VERSION_NAME}")
                .build()
            NoctyHttp.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use ""
                val raw = resp.body?.string().orEmpty()
                SHA256_REGEX.find(raw)?.groupValues?.getOrNull(1)?.lowercase().orEmpty()
            }
        }.getOrDefault("")
    }

    private fun parseVersionCodeFromBody(body: String): Int? {
        val match = VERSION_CODE_BODY_REGEX.find(body) ?: return null
        return match.groupValues.getOrNull(1)?.toIntOrNull()
    }

    private fun compareSemver(remote: String, local: String): Int {
        val rParts = remote.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val lParts = local.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }
}

typealias AppUpdateChecker = NoctyUpdateChecker

private fun JsonObject.str(key: String): String? =
    (this[key] as? JsonPrimitive)?.let { if (it.isString) it.content else null }

private fun JsonObject.int(key: String): Int? =
    (this[key] as? JsonPrimitive)?.content?.toIntOrNull()

private fun JsonObject.arr(key: String): JsonArray? =
    runCatching { this[key]?.jsonArray }.getOrNull()
