package com.example.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.example.MainActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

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
    val expectedSha256: String = "",
    val isResuming: Boolean = false,
    val isPartialPack: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Handles direct in-app APK downloading into `cacheDir/updates/nocty_update.apk` via OkHttp
 * streaming with redirect following, `Accept: application/octet-stream`, `Accept-Encoding: identity`,
 * HTTP `Range` resumable `.part` persistence with clean auto-reset on non-206/416/corrupt cache,
 * ZIP/APK magic-byte (`PK\x03\x04`), exact `asset.size` comparison, optional SHA-256 &
 * `PackageManager.getPackageArchiveInfo` validation, and automatic [FileProvider] installation.
 */
object InAppApkInstaller {

    private const val TAG = "NoctyUpdater"
    private const val PREFS_NAME = "nocty_update_checker_prefs"
    private const val KEY_PENDING_APK_URL = "pending_install_apk_url"
    private const val KEY_PENDING_VERSION = "pending_install_version"
    private const val KEY_PENDING_RELEASE_URL = "pending_install_release_url"
    private const val KEY_PENDING_SIZE_BYTES = "pending_install_size_bytes"
    private const val KEY_PENDING_SHA256 = "pending_install_sha256"

    private const val KEY_PARTIAL_URL = "partial_dl_url"
    private const val KEY_PARTIAL_VERSION = "partial_dl_version"
    private const val KEY_PARTIAL_ETAG = "partial_dl_etag"
    private const val KEY_PARTIAL_TOTAL_BYTES = "partial_dl_total_bytes"

    private const val UPDATES_SUBDIR = "updates"
    private const val APK_FILE_NAME = "nocty_update.apk"
    private const val MIN_VALID_APK_BYTES = 100_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null
    @Volatile
    private var activeCall: Call? = null
    private val cancelRequested = AtomicBoolean(false)

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(2, TimeUnit.MINUTES)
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
        val useDeltaApk = updateInfo.hasDirectPackForCurrentVersion &&
            updateInfo.packUrl.endsWith(".apk", ignoreCase = true)
        val chosenUrl = if (useDeltaApk) updateInfo.packUrl else updateInfo.apkUrl
        val chosenSize = if (useDeltaApk && updateInfo.packSizeBytes > 0L) {
            updateInfo.packSizeBytes
        } else {
            updateInfo.apkSizeBytes
        }
        val chosenSha = if (useDeltaApk && updateInfo.packSha256.isNotBlank()) {
            updateInfo.packSha256
        } else {
            updateInfo.apkSha256
        }
        startUpdateFlow(
            context = context,
            apkUrl = chosenUrl,
            latestVersion = updateInfo.latestVersion,
            releasePageUrl = updateInfo.releasePageUrl.ifBlank { updateInfo.downloadUrl },
            expectedSizeBytes = chosenSize,
            expectedSha256 = chosenSha,
            isPartialPack = useDeltaApk,
            launchedFromBackgroundNotification = launchedFromBackgroundNotification
        )
    }

    fun startUpdateFlow(
        context: Context,
        apkUrl: String,
        latestVersion: String,
        releasePageUrl: String,
        expectedSizeBytes: Long = 0L,
        expectedSha256: String = "",
        isPartialPack: Boolean = false,
        launchedFromBackgroundNotification: Boolean = false
    ) {
        val appContext = context.applicationContext
        val cleanApkUrl = apkUrl.trim()
        val hasDirectApk = cleanApkUrl.isNotBlank() &&
            (cleanApkUrl.endsWith(".apk", ignoreCase = true) ||
                cleanApkUrl.contains(".apk?", ignoreCase = true) ||
                cleanApkUrl.contains("/releases/assets/", ignoreCase = true))

        if (!hasDirectApk) {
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
            savePendingInstall(appContext, cleanApkUrl, latestVersion, releasePageUrl, expectedSizeBytes, expectedSha256)
            _state.value = ApkInstallUiState(
                status = ApkInstallStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION,
                progressPercent = 0,
                totalBytes = expectedSizeBytes.coerceAtLeast(0L),
                targetVersion = latestVersion,
                pendingApkUrl = cleanApkUrl,
                pendingReleaseUrl = releasePageUrl,
                expectedSha256 = expectedSha256,
                isPartialPack = isPartialPack,
                errorMessage = null
            )
            if (launchedFromBackgroundNotification) {
                openUpdateScreenInApp(appContext)
            }
            return
        }

        clearPendingInstall(appContext)
        if (_state.value.status == ApkInstallStatus.DOWNLOADING && _state.value.pendingApkUrl == cleanApkUrl) {
            if (launchedFromBackgroundNotification) {
                openUpdateScreenInApp(appContext)
            }
            return
        }

        cancelRequested.set(false)
        activeCall?.cancel()
        downloadJob?.cancel()
        downloadJob = scope.launch {
            downloadAndInstallApk(
                appContext = appContext,
                apkUrl = cleanApkUrl,
                latestVersion = latestVersion,
                releasePageUrl = releasePageUrl,
                expectedSizeBytes = expectedSizeBytes,
                expectedSha256 = expectedSha256,
                isPartialPack = isPartialPack
            )
        }
        if (launchedFromBackgroundNotification) {
            openUpdateScreenInApp(appContext)
        }
    }

    fun retryDownload(context: Context) {
        val cur = _state.value
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val url = cur.pendingApkUrl.ifBlank { prefs.getString(KEY_PARTIAL_URL, "").orEmpty() }
        if (url.isBlank()) {
            _state.value = ApkInstallUiState()
            return
        }
        val version = cur.targetVersion.ifBlank { prefs.getString(KEY_PARTIAL_VERSION, "").orEmpty() }
        val total = cur.totalBytes.takeIf { it > 0L } ?: prefs.getLong(KEY_PARTIAL_TOTAL_BYTES, 0L)
        startUpdateFlow(
            context = appContext,
            apkUrl = url,
            latestVersion = version,
            releasePageUrl = cur.pendingReleaseUrl,
            expectedSizeBytes = total,
            expectedSha256 = cur.expectedSha256,
            isPartialPack = cur.isPartialPack,
            launchedFromBackgroundNotification = false
        )
    }

    private fun openUpdateScreenInApp(appContext: Context) {
        runCatching {
            val intent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("nocty://update-prompt"),
                appContext,
                MainActivity::class.java
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            appContext.startActivity(intent)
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
        val expectedSize = cur.totalBytes.takeIf { it > 0L }
            ?: prefs.getLong(KEY_PENDING_SIZE_BYTES, 0L)
        val expectedSha = cur.expectedSha256.ifBlank {
            prefs.getString(KEY_PENDING_SHA256, "").orEmpty()
        }

        if ((cur.status == ApkInstallStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION || apkUrl.isNotBlank()) &&
            apkUrl.isNotBlank()
        ) {
            clearPendingInstall(appContext)
            val existingApk = getUpdateApkFile(appContext)
            if (existingApk.exists() && existingApk.length() >= MIN_VALID_APK_BYTES &&
                (expectedSize <= 0L || existingApk.length() == expectedSize) &&
                verifyApkArchiveAndChecksum(appContext, existingApk, expectedSha) == null
            ) {
                _state.value = ApkInstallUiState(
                    status = ApkInstallStatus.READY_TO_INSTALL,
                    progressPercent = 100,
                    downloadedBytes = existingApk.length(),
                    totalBytes = existingApk.length(),
                    targetVersion = version,
                    pendingApkUrl = apkUrl,
                    pendingReleaseUrl = releaseUrl,
                    expectedSha256 = expectedSha
                )
                launchApkInstaller(appContext, existingApk)
                return
            }
            // Purge stale/incomplete APK before restarting
            runCatching { if (existingApk.exists()) existingApk.delete() }
            startUpdateFlow(
                context = appContext,
                apkUrl = apkUrl,
                latestVersion = version,
                releasePageUrl = releaseUrl,
                expectedSizeBytes = expectedSize,
                expectedSha256 = expectedSha,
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
        val appContext = context.applicationContext
        cancelRequested.set(true)
        runCatching { activeCall?.cancel() }
        activeCall = null
        downloadJob?.cancel()
        downloadJob = null
        clearPendingInstall(appContext)
        clearPartialMetadata(appContext)
        deletePartialUpdateFiles(appContext)
        NoctySystemNotificationManager.cancelUpdateProgressNotification(appContext)
        _state.value = ApkInstallUiState()
    }

    fun clearErrorOrReset() {
        _state.value = ApkInstallUiState()
    }

    fun installDownloadedApkIfAvailable(context: Context): Boolean {
        val appContext = context.applicationContext
        val apkFile = getUpdateApkFile(appContext)
        if (!apkFile.exists() || apkFile.length() < MIN_VALID_APK_BYTES) {
            deletePartialUpdateFiles(appContext)
            _state.update {
                it.copy(
                    status = ApkInstallStatus.FAILED,
                    errorMessage = "File APK tidak ditemukan atau terpotong (${formatMbShort(apkFile.length())} MB)."
                )
            }
            return false
        }
        val integrityError = verifyApkArchiveAndChecksum(appContext, apkFile, _state.value.expectedSha256)
        if (integrityError != null) {
            deletePartialUpdateFiles(appContext)
            _state.update {
                it.copy(
                    status = ApkInstallStatus.FAILED,
                    errorMessage = integrityError
                )
            }
            return false
        }
        if (!canInstallPackages(appContext)) {
            val cur = _state.value
            savePendingInstall(
                appContext,
                cur.pendingApkUrl,
                cur.targetVersion,
                cur.pendingReleaseUrl,
                apkFile.length(),
                cur.expectedSha256
            )
            _state.update { it.copy(status = ApkInstallStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION) }
            return false
        }
        return launchApkInstaller(appContext, apkFile)
    }

    fun getUpdateApkFile(context: Context): File {
        val updatesDir = File(context.applicationContext.cacheDir, UPDATES_SUBDIR).apply { mkdirs() }
        return File(updatesDir, APK_FILE_NAME)
    }

    private fun deletePartialUpdateFiles(context: Context) {
        val updatesDir = File(context.applicationContext.cacheDir, UPDATES_SUBDIR)
        runCatching { File(updatesDir, "$APK_FILE_NAME.part").delete() }
        runCatching { File(updatesDir, APK_FILE_NAME).delete() }
    }

    private suspend fun downloadAndInstallApk(
        appContext: Context,
        apkUrl: String,
        latestVersion: String,
        releasePageUrl: String,
        expectedSizeBytes: Long,
        expectedSha256: String,
        isPartialPack: Boolean
    ) {
        val updatesDir = File(appContext.cacheDir, UPDATES_SUBDIR).apply { mkdirs() }
        val finalApk = File(updatesDir, APK_FILE_NAME)
        val partFile = File(updatesDir, "$APK_FILE_NAME.part")
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Always delete any previous final APK before downloading a fresh build
        runCatching { if (finalApk.exists()) finalApk.delete() }

        val savedPartialUrl = prefs.getString(KEY_PARTIAL_URL, "").orEmpty()
        val savedPartialVer = prefs.getString(KEY_PARTIAL_VERSION, "").orEmpty()
        val savedPartialEtag = prefs.getString(KEY_PARTIAL_ETAG, "").orEmpty()
        val savedPartialTotal = prefs.getLong(KEY_PARTIAL_TOTAL_BYTES, 0L).coerceAtLeast(0L)
        val knownExpectedSize = expectedSizeBytes.takeIf { it > 0L } ?: savedPartialTotal

        val isPartValidForResume = partFile.exists() &&
            partFile.length() >= 4L &&
            savedPartialUrl == apkUrl &&
            savedPartialVer == latestVersion &&
            hasZipMagicHeader(partFile) &&
            (knownExpectedSize <= 0L || partFile.length() <= knownExpectedSize)

        var resumeOffset = if (isPartValidForResume) partFile.length() else 0L
        if (!isPartValidForResume && partFile.exists()) {
            Log.w(TAG, "Deleting stale or corrupt partial update file (${partFile.length()} bytes)")
            runCatching { partFile.delete() }
            clearPartialMetadata(appContext)
        }

        val initialTotal = knownExpectedSize.coerceAtLeast(0L)
        val initialPct = if (initialTotal > 0L && resumeOffset > 0L) {
            ((resumeOffset * 100L) / initialTotal).toInt().coerceIn(0, 99)
        } else 0

        _state.value = ApkInstallUiState(
            status = ApkInstallStatus.DOWNLOADING,
            progressPercent = initialPct,
            downloadedBytes = resumeOffset,
            totalBytes = initialTotal,
            targetVersion = latestVersion,
            pendingApkUrl = apkUrl,
            pendingReleaseUrl = releasePageUrl,
            expectedSha256 = expectedSha256,
            isResuming = resumeOffset > 0L,
            isPartialPack = isPartialPack
        )
        NoctySystemNotificationManager.showAppUpdateProgressNotification(
            context = appContext,
            latestVersion = latestVersion,
            progressPercent = if (initialTotal > 0L) initialPct else -1,
            downloadedBytes = resumeOffset,
            totalBytes = initialTotal
        )

        var isCorruptFailure = false
        try {
            // Up to 2 attempts: if Range returns 416 or non-206, wipe `.part` and immediately fetch cleanly from byte 0
            var attempt = 0
            var downloadCompleted = false
            var responseExpectedTotal = initialTotal
            while (attempt < 2 && !downloadCompleted) {
                attempt++
                val useRange = attempt == 1 && resumeOffset > 0L
                val requestBuilder = Request.Builder()
                    .url(apkUrl)
                    .header("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
                    .header("Accept-Encoding", "identity")
                    .header("User-Agent", "NOCTY-Android-Updater")

                if (useRange) {
                    requestBuilder.header("Range", "bytes=$resumeOffset-")
                    if (savedPartialEtag.isNotBlank()) {
                        requestBuilder.header("If-Range", savedPartialEtag)
                    }
                }

                val call = downloadClient.newCall(requestBuilder.build())
                activeCall = call

                var needFreshCleanRetry = false
                call.execute().use { response ->
                    val code = response.code
                    val contentType = response.header("Content-Type").orEmpty()

                    if (useRange && code == 416) {
                        if (expectedSizeBytes > 0L && partFile.exists() && partFile.length() == expectedSizeBytes && hasZipMagicHeader(partFile)) {
                            responseExpectedTotal = expectedSizeBytes
                            downloadCompleted = true
                            return@use
                        }
                        Log.w(TAG, "HTTP 416 on Range=$resumeOffset; wiping partial file and retrying from byte 0")
                        runCatching { partFile.delete() }
                        clearPartialMetadata(appContext)
                        resumeOffset = 0L
                        needFreshCleanRetry = true
                        return@use
                    }

                    if (!response.isSuccessful) {
                        val detail = response.message.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
                        throw IllegalStateException("HTTP $code$detail")
                    }

                    if (contentType.contains("text/html", ignoreCase = true)) {
                        isCorruptFailure = true
                        throw IllegalStateException("Server mengembalikan halaman HTML, bukan APK (HTTP $code)")
                    }

                    // If we asked for Range, only append on 206 Partial Content; any 200 OK resets cleanly from byte 0
                    val appendMode = useRange && code == 206
                    if (useRange && !appendMode) {
                        Log.w(TAG, "Expected HTTP 206 for Range resume, got HTTP $code; restarting from byte 0")
                        runCatching { partFile.delete() }
                        clearPartialMetadata(appContext)
                        resumeOffset = 0L
                    }

                    val body = response.body ?: throw IllegalStateException("Body respons kosong (HTTP $code)")
                    val startOffset = if (appendMode) resumeOffset else 0L
                    val contentRangeTotal = parseContentRangeTotal(response.header("Content-Range"))
                    val headerContentLength = body.contentLength()
                    val resolvedTotalBytes = when {
                        contentRangeTotal > 0L -> contentRangeTotal
                        headerContentLength > 0L -> startOffset + headerContentLength
                        expectedSizeBytes > 0L -> expectedSizeBytes
                        initialTotal > 0L -> initialTotal
                        else -> -1L
                    }
                    responseExpectedTotal = resolvedTotalBytes

                    val etag = response.header("ETag").orEmpty().ifBlank { savedPartialEtag }
                    prefs.edit()
                        .putString(KEY_PARTIAL_URL, apkUrl)
                        .putString(KEY_PARTIAL_VERSION, latestVersion)
                        .putString(KEY_PARTIAL_ETAG, etag)
                        .putLong(KEY_PARTIAL_TOTAL_BYTES, resolvedTotalBytes.coerceAtLeast(0L))
                        .apply()

                    _state.update {
                        it.copy(
                            status = ApkInstallStatus.DOWNLOADING,
                            downloadedBytes = startOffset,
                            totalBytes = resolvedTotalBytes.coerceAtLeast(0L),
                            progressPercent = if (resolvedTotalBytes > 0L) {
                                ((startOffset * 100L) / resolvedTotalBytes).toInt().coerceIn(0, 99)
                            } else 0,
                            isResuming = appendMode
                        )
                    }

                    var downloadedBytes = startOffset
                    var lastUiUpdateMs = 0L
                    var lastNotifTimeMs = 0L
                    var lastNotifPct = -1

                    body.byteStream().use { input ->
                        FileOutputStream(partFile, appendMode).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (coroutineContextSafeIsActive(downloadJob) && !cancelRequested.get()) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloadedBytes += read

                                val pct = if (resolvedTotalBytes > 0L) {
                                    ((downloadedBytes * 100L) / resolvedTotalBytes).toInt().coerceIn(0, 99)
                                } else {
                                    -1
                                }

                                val now = System.currentTimeMillis()
                                if (now - lastUiUpdateMs >= 80L || lastUiUpdateMs == 0L) {
                                    lastUiUpdateMs = now
                                    val displayPct = pct.coerceAtLeast(0)
                                    _state.update {
                                        it.copy(
                                            status = ApkInstallStatus.DOWNLOADING,
                                            progressPercent = displayPct,
                                            downloadedBytes = downloadedBytes,
                                            totalBytes = resolvedTotalBytes.coerceAtLeast(0L),
                                            isResuming = appendMode
                                        )
                                    }
                                }

                                if ((pct != lastNotifPct && now - lastNotifTimeMs >= 350L) ||
                                    now - lastNotifTimeMs >= 500L
                                ) {
                                    lastNotifPct = pct
                                    lastNotifTimeMs = now
                                    NoctySystemNotificationManager.showAppUpdateProgressNotification(
                                        context = appContext,
                                        latestVersion = latestVersion,
                                        progressPercent = pct,
                                        downloadedBytes = downloadedBytes,
                                        totalBytes = resolvedTotalBytes.coerceAtLeast(0L)
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    if (!cancelRequested.get() && coroutineContextSafeIsActive(downloadJob)) {
                        // Validate against explicit stream expectation if server gave exact Content-Length
                        if (!appendMode && headerContentLength > 0L && partFile.length() < headerContentLength) {
                            throw IllegalStateException(
                                "ukuran ${formatMbShort(partFile.length())} MB dari ${formatMbShort(headerContentLength)} MB"
                            )
                        }
                        downloadCompleted = true
                    }
                }
                if (!needFreshCleanRetry && !downloadCompleted) break
            }

            activeCall = null
            if (cancelRequested.get() || !coroutineContextSafeIsActive(downloadJob)) {
                throw CancellationException("Download cancelled by user")
            }

            val actualFileSize = partFile.length()
            val expectedExactSize = expectedSizeBytes.takeIf { it > 0L }
                ?: responseExpectedTotal.takeIf { it > 0L }
                ?: -1L

            if (expectedExactSize > 0L && actualFileSize != expectedExactSize) {
                isCorruptFailure = actualFileSize > expectedExactSize
                throw IllegalStateException(
                    "ukuran ${formatMbShort(actualFileSize)} MB dari ${formatMbShort(expectedExactSize)} MB"
                )
            }
            if (actualFileSize < MIN_VALID_APK_BYTES) {
                isCorruptFailure = true
                throw IllegalStateException(
                    "file bukan APK valid (ukuran hanya ${formatMbShort(actualFileSize)} MB)"
                )
            }
            if (!hasZipMagicHeader(partFile)) {
                isCorruptFailure = true
                throw IllegalStateException("file bukan APK valid (header PK\\x03\\x04 tidak ditemukan)")
            }

            if (!partFile.renameTo(finalApk)) {
                partFile.copyTo(finalApk, overwrite = true)
                partFile.delete()
            }
            clearPartialMetadata(appContext)

            val integrityError = verifyApkArchiveAndChecksum(appContext, finalApk, expectedSha256)
            if (integrityError != null) {
                isCorruptFailure = true
                runCatching { finalApk.delete() }
                throw IllegalStateException(integrityError)
            }

            val finalSize = finalApk.length()
            if (!canInstallPackages(appContext)) {
                savePendingInstall(appContext, apkUrl, latestVersion, releasePageUrl, finalSize, expectedSha256)
                NoctySystemNotificationManager.showAppUpdateReadyNotification(
                    context = appContext,
                    latestVersion = latestVersion,
                    apkFile = finalApk
                )
                _state.update {
                    it.copy(
                        status = ApkInstallStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION,
                        progressPercent = 100,
                        downloadedBytes = finalSize,
                        totalBytes = finalSize,
                        isResuming = false
                    )
                }
                return
            }

            _state.update {
                it.copy(
                    status = ApkInstallStatus.READY_TO_INSTALL,
                    progressPercent = 100,
                    downloadedBytes = finalSize,
                    totalBytes = finalSize,
                    isResuming = false
                )
            }

            NoctySystemNotificationManager.showAppUpdateReadyNotification(
                context = appContext,
                latestVersion = latestVersion,
                apkFile = finalApk
            )

            launchApkInstaller(appContext, finalApk)
        } catch (e: Throwable) {
            activeCall = null
            val wasCancelled = cancelRequested.get() ||
                e is CancellationException ||
                !coroutineContextSafeIsActive(downloadJob)
            if (wasCancelled) {
                clearPartialMetadata(appContext)
                deletePartialUpdateFiles(appContext)
                NoctySystemNotificationManager.cancelUpdateProgressNotification(appContext)
                _state.value = ApkInstallUiState()
                return
            }
            if (isCorruptFailure || (partFile.exists() && !hasZipMagicHeader(partFile))) {
                clearPartialMetadata(appContext)
                deletePartialUpdateFiles(appContext)
            }
            val detailReason = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
            Log.e(TAG, "In-app APK download failed ($apkUrl): $detailReason", e)
            val msg = "Gagal mengunduh pembaruan ($detailReason)"
            NoctySystemNotificationManager.showAppUpdateFailedNotification(appContext, msg)
            _state.update {
                it.copy(
                    status = ApkInstallStatus.FAILED,
                    downloadedBytes = if (partFile.exists()) partFile.length() else 0L,
                    isResuming = false,
                    errorMessage = msg
                )
            }
        }
    }

    private fun hasZipMagicHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 4L) return false
        return runCatching {
            FileInputStream(file).use { input ->
                val header = ByteArray(4)
                val read = input.read(header)
                read == 4 &&
                    header[0] == 0x50.toByte() &&
                    header[1] == 0x4B.toByte() &&
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }

    private fun formatMbShort(bytes: Long): String {
        val mb = bytes.coerceAtLeast(0L).toDouble() / (1024.0 * 1024.0)
        return String.format(Locale.forLanguageTag("id-ID"), "%.1f", mb)
    }

    private fun parseContentRangeTotal(header: String?): Long {
        if (header.isNullOrBlank()) return -1L
        val slashIdx = header.lastIndexOf('/')
        if (slashIdx == -1 || slashIdx == header.length - 1) return -1L
        return header.substring(slashIdx + 1).trim().toLongOrNull() ?: -1L
    }

    private fun verifyApkArchiveAndChecksum(
        context: Context,
        apkFile: File,
        expectedSha256: String
    ): String? {
        if (!hasZipMagicHeader(apkFile)) {
            return "file bukan APK valid (magic bytes ZIP/APK tidak valid)"
        }
        if (expectedSha256.isNotBlank()) {
            val actualSha = runCatching { computeFileSha256(apkFile) }.getOrNull()
            if (actualSha.isNullOrBlank() || !actualSha.equals(expectedSha256.trim(), ignoreCase = true)) {
                return "checksum SHA-256 tidak cocok"
            }
        }
        val pkgInfo = runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_META_DATA)
        }.getOrNull()
        if (pkgInfo == null) {
            return "file bukan APK valid (PackageArchiveInfo null)"
        }
        if (pkgInfo.packageName != context.packageName) {
            return "paket APK tidak cocok (${pkgInfo.packageName})"
        }
        return null
    }

    private fun computeFileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(32 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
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
        }.getOrElse { err ->
            Log.e(TAG, "Failed to launch package installer: ${err.message}", err)
            _state.update {
                it.copy(
                    status = ApkInstallStatus.FAILED,
                    errorMessage = "Tidak dapat membuka pemasang APK (${err.message ?: "izin ditolak"})"
                )
            }
            false
        }
    }

    private fun savePendingInstall(
        context: Context,
        apkUrl: String,
        version: String,
        releaseUrl: String,
        sizeBytes: Long,
        sha256: String
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PENDING_APK_URL, apkUrl)
            .putString(KEY_PENDING_VERSION, version)
            .putString(KEY_PENDING_RELEASE_URL, releaseUrl)
            .putLong(KEY_PENDING_SIZE_BYTES, sizeBytes)
            .putString(KEY_PENDING_SHA256, sha256)
            .apply()
    }

    private fun clearPendingInstall(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PENDING_APK_URL)
            .remove(KEY_PENDING_VERSION)
            .remove(KEY_PENDING_RELEASE_URL)
            .remove(KEY_PENDING_SIZE_BYTES)
            .remove(KEY_PENDING_SHA256)
            .apply()
    }

    private fun clearPartialMetadata(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PARTIAL_URL)
            .remove(KEY_PARTIAL_VERSION)
            .remove(KEY_PARTIAL_ETAG)
            .remove(KEY_PARTIAL_TOTAL_BYTES)
            .apply()
    }
}
