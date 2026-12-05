package com.example.system

import com.example.BuildConfig
import com.example.data.remote.NoctyHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Header

data class AppUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val isUpdateAvailable: Boolean,
    val changelog: String,
    val downloadUrl: String,
    val checkedAtMs: Long = System.currentTimeMillis()
)

private interface GitHubReleaseRetrofitService {
    @GET("repos/imajeflix-png/Nocty-App/releases/latest")
    suspend fun getLatestRelease(
        @Header("Accept") accept: String = "application/vnd.github+json",
        @Header("User-Agent") userAgent: String = "NOCTY-Android/${BuildConfig.VERSION_NAME}"
    ): Response<ResponseBody>
}

object AppUpdateChecker {

    private val service: GitHubReleaseRetrofitService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(NoctyHttp.client)
            .build()
            .create(GitHubReleaseRetrofitService::class.java)
    }

    suspend fun checkForUpdates(): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        val currentVersion = BuildConfig.VERSION_NAME.ifBlank { "1.0" }
        runCatching {
            val response = service.getLatestRelease()
            if (response.isSuccessful) {
                val raw = response.body()?.string().orEmpty()
                val obj = runCatching { NoctyHttp.json.parseToJsonElement(raw).jsonObject }.getOrNull()
                if (obj != null) {
                    val tag = obj.str("tag_name").orEmpty().removePrefix("v").ifBlank { currentVersion }
                    val body = obj.str("body").orEmpty().ifBlank {
                        "Pembaruan performa Liquid Glass, Media3 DSP, dan stabilitas Nocty Twin."
                    }
                    val htmlUrl = obj.str("html_url").orEmpty()
                        .ifBlank { "https://github.com/imajeflix-png/Nocty-App/releases" }
                    val hasUpdate = compareSemver(tag, currentVersion) > 0
                    return@runCatching AppUpdateInfo(
                        currentVersion = currentVersion,
                        latestVersion = tag,
                        isUpdateAvailable = hasUpdate,
                        changelog = body,
                        downloadUrl = htmlUrl
                    )
                }
            }
            // Fallback when repository has no published GitHub Release tag yet
            AppUpdateInfo(
                currentVersion = currentVersion,
                latestVersion = currentVersion,
                isUpdateAvailable = false,
                changelog = "• Mesin audio Media3 + Equalizer 5-Band\n• UI iOS 26 Liquid Glass Pitch Black\n• Deteksi HyperOS/ColorOS Dynamic Island\n• Sinkronisasi real-time Nocty Twin",
                downloadUrl = "https://github.com/imajeflix-png/Nocty-App/releases"
            )
        }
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

private fun JsonObject.str(key: String): String? =
    (this[key] as? JsonPrimitive)?.let { if (it.isString) it.content else null }
