package com.example.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

enum class ApkInstallStatus {
    IDLE,
    NEEDS_UNKNOWN_SOURCES_PERMISSION,
    DOWNLOADING,
    READY_TO_INSTALL,
    FAILED
}

data class ApkInstallUiState(
    val status: ApkInstallStatus = ApkInstallStatus.IDLE,
    val progressPercent: Int = 0,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val targetVersion: String = "",
    val pendingApkUrl: String = "",
    val pendingReleaseUrl: String = "",
    val errorMessage: String? = null
)

/**
 * Handles background APK downloading into `cacheDir/updates/nocty_update.apk`,
 * real-time notification & in-app progress updates (0..100%),
 * `REQUEST_INSTALL_PACKAGES` runtime checks on Android 8.0+, and seamless in-place
 * package installation via [FileProvider].
 */
object InAppApkInstaller {

    private const val PREFS_NAME = "nocty_update_checker_prefs"
    private const val KEY_PENDING_APK_URL = "pending_install_apk_url"
    private const val KEY_PENDING_VERSION = "pending_install_version"
    private const val KEY_PENDING_RELEASE_URL = "pending_install_release_url"
    private const val UPDATES_SUBDIR = "updates"
    private const val APK_FILE_NAME = "nocty_update.apk"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.MINUTES)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val _state = MutableStateFlow(ApkInstallUiState())
    val state: StateFlow<ApkInstallUiState> = _state.asStateFlow()

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.applicationContext.packageManager.canRequestPackageInstalls() }
                .getOrDefault(false)
        } else {
            true
        }
    }

    fun createManageUnknownSourcesIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun startUpdateFlow(
        context: Context,
        updateInfo: AppUpdateInfo,
        launchedFromBackgroundNotification: Boolean = false
    ) {
        startUpdateFlow(
            context = context,
            apkUrl = updateInfo.apkUrl,
            latestVersion = updateInfo.latestVersion,
            releasePageUrl = updateInfo.releasePageUrl.ifBlank { updateInfo.downloadUrl },
            launchedFromBackgroundNotification = launchedFromBackgroundNotification
        )
    }

    fun startUpdateFlow(
        context: Context,
        apkUrl: String,
        latestVersion: String,
        releasePageUrl: String,
        launchedFromBackgroundNotification: Boolean = false
    ) {
        val appContext = context.applicationContext
        val cleanApkUrl = apkUrl.trim()
        val hasDirectApk = cleanApkUrl.isNotBlank() &&
            (cleanApkUrl.endsWith(".apk", ignoreCase = true) || cleanApkUrl.contains(".apk?", ignoreCase = true))

        if (!hasDirectApk) {
            // No direct APK asset attached to this release; open release page cleanly as last-resort fallback
            val fallbackUrl = releasePageUrl.ifBlank { "https://github.com/bikinkaryastudio/nocty-apk/releases" }
            runCatching {
                appContext.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
            return
        }

        if (!canInstallPackages(appContext)) {
            savePendingInstall(appContext, cleanApkUrl, latestVersion, releasePageUrl)
            _state.value = ApkInstallUiState(
                status = ApkInstallStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION,
                progressPercent = 0,
                targetVersion = latestVersion,
                pendingApkUrl = cleanApkUrl,
                pendingReleaseUrl = releasePageUrl,
                errorMessage = null
            )
            if (launchedFromBackgroundNotification) {
                runCatching {
                    val intent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("nocty://update-install"),
                        appContext,
                        MainActivity::class.java
                    ).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    appContext.startActivity(intent)
                }
            }
            return
        }

        clearPendingInstall(appContext)
        if (_state.value.status == ApkInstallStatus.DOWNLOADING && _state.value.pendingApkUrl == cleanApkUrl) {
            return
        }

        downloadJob?.cancel()
        downloadJob = scope.launch {
            downloadAndInstallApk(
                appContext = appContext,
                apkUrl = cleanApkUrl,
                latestVersion = latestVersion,
                releasePageUrl = releasePageUrl
            )
        }
    }

    fun resumePendingUpdateIfPermitted(context: Context) {
        val appContext = context.applicationContext
        if (!canInstallPackages(appContext)) return

        val cur = _state.value
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val apkUrl = cur.pendingApkUrl.ifBlank {
            prefs.getString(KEY_PENDING_APK_URL, "").orEmpty()
        }
        val version = cur.targetVersion.ifBlank {
            prefs.getString(KEY_PENDING_VERSION, "").orEmpty()
        }
        val releaseUrl = cur.pendingReleaseUrl.ifBlank {
            prefs.getString(KEY_PENDING_RELEASE_URL, "").orEmpty()
        }

        if ((cur.status == ApkInstallStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION || apkUrl.isNotBlank()) &&
            apkUrl.isNotBlank()
        ) {
            clearPendingInstall(appContext)
            startUpdateFlow(
                context = appContext,
                apkUrl = apkUrl,
                latestVersion = version,
                releasePageUrl = releaseUrl,
                launchedFromBackgroundNotification = false
            )
        }
    }

    fun dismissPermissionGuide(context: Context) {
        clearPendingInstall(context.applicationContext)
        _state.update {
            if (it.status == ApkInstallStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION) {
                ApkInstallUiState()
            } else it
        }
    }

    fun cancelDownload(context: Context) {
        downloadJob?.cancel()
        downloadJob = null
        clearPendingInstall(context.applicationContext)
        NoctySystemNotificationManager.cancelUpdateProgressNotification(context.applicationContext)
        _state.value = ApkInstallUiState()
    }

    fun clearErrorOrReset() {
        _state.value = ApkInstallUiState()
    }

    fun installDownloadedApkIfAvailable(context: Context): Boolean {
        val appContext = context.applicationContext
        val apkFile = getUpdateApkFile(appContext)
        if (!apkFile.exists() || apkFile.length() < 10_000L) return false
        return launchApkInstaller(appContext, apkFile)
    }

    fun getUpdateApkFile(context: Context): File {
        val updatesDir = File(context.applicationContext.cacheDir, UPDATES_SUBDIR).apply { mkdirs() }
        return File(updatesDir, APK_FILE_NAME)
    }

    private suspend fun downloadAndInstallApk(
        appContext: Context,
        apkUrl: String,
        latestVersion: String,
        releasePageUrl: String
    ) {
        val updatesDir = File(appContext.cacheDir, UPDATES_SUBDIR).apply { mkdirs() }
        val finalApk = File(updatesDir, APK_FILE_NAME)
        val partFile = File(updatesDir, "$APK_FILE_NAME.part")

        runCatching { if (partFile.exists()) partFile.delete() }
        runCatching { if (finalApk.exists()) finalApk.delete() }

        _state.value = ApkInstallUiState(
            status = ApkInstallStatus.DOWNLOADING,
            progressPercent = 0,
            targetVersion = latestVersion,
            pendingApkUrl = apkUrl,
            pendingReleaseUrl = releasePageUrl
        )
        NoctySystemNotificationManager.showAppUpdateProgressNotification(
            context = appContext,
            latestVersion = latestVersion,
            progressPercent = 0
        )

        try {
            val request = Request.Builder()
                .url(apkUrl)
                .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                .header("User-Agent", "NOCTY-Android-Updater")
                .build()

            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("HTTP ${response.code}")
                }
                val body = response.body ?: throw IllegalStateException("Empty APK body")
                val totalBytes = body.contentLength().coerceAtLeast(-1L)
                var downloadedBytes = 0L
                var lastPublishedPct = -1
                var lastNotifTimeMs = 0L

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (coroutineContextSafeIsActive(downloadJob)) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read

                            val pct = if (totalBytes > 0L) {
                                ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 99)
                            } else {
                                -1
                            }

                            val now = System.currentTimeMillis()
                            if (pct != lastPublishedPct || now - lastNotifTimeMs >= 350L) {
                                lastPublishedPct = pct
                                lastNotifTimeMs = now
                                val displayPct = pct.coerceAtLeast(0)
                                _state.update {
                                    it.copy(
                                        status = ApkInstallStatus.DOWNLOADING,
                                        progressPercent = displayPct,
                                        downloadedBytes = downloadedBytes,
                                        totalBytes = totalBytes.coerceAtLeast(0L)
                                    )
                                }
                                NoctySystemNotificationManager.showAppUpdateProgressNotification(
                                    context = appContext,
                                    latestVersion = latestVersion,
                                    progressPercent = pct
                                )
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (partFile.length() < 10_000L) {
                throw IllegalStateException("File APK tidak lengkap")
            }

            if (!partFile.renameTo(finalApk)) {
                partFile.copyTo(finalApk, overwrite = true)
                partFile.delete()
            }

            _state.update {
                it.copy(
                    status = ApkInstallStatus.READY_TO_INSTALL,
                    progressPercent = 100,
                    downloadedBytes = finalApk.length(),
                    totalBytes = finalApk.length()
                )
            }

            NoctySystemNotificationManager.showAppUpdateReadyNotification(
                context = appContext,
                latestVersion = latestVersion,
                apkFile = finalApk
            )

            launchApkInstaller(appContext, finalApk)
        } catch (e: Throwable) {
            runCatching { if (partFile.exists()) partFile.delete() }
            if (e is kotlinx.coroutines.CancellationException) {
                NoctySystemNotificationManager.cancelUpdateProgressNotification(appContext)
                _state.value = ApkInstallUiState()
                return
            }
            val msg = "Gagal mengunduh pembaruan (${e.message ?: "kesalahan jaringan"})"
            NoctySystemNotificationManager.showAppUpdateFailedNotification(appContext, msg)
            _state.update {
                it.copy(
                    status = ApkInstallStatus.FAILED,
                    errorMessage = msg
                )
            }
        }
    }

    private fun coroutineContextSafeIsActive(job: Job?): Boolean =
        job == null || job.isActive

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        val appContext = context.applicationContext
        if (!apkFile.exists()) return false
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            appContext.startActivity(installIntent)
            true
        }.getOrDefault(false)
    }

    private fun savePendingInstall(
        context: Context,
        apkUrl: String,
        version: String,
        releaseUrl: String
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PENDING_APK_URL, apkUrl)
            .putString(KEY_PENDING_VERSION, version)
            .putString(KEY_PENDING_RELEASE_URL, releaseUrl)
            .apply()
    }

    private fun clearPendingInstall(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PENDING_APK_URL)
            .remove(KEY_PENDING_VERSION)
            .remove(KEY_PENDING_RELEASE_URL)
            .apply()
    }
}
