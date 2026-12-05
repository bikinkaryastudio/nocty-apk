package com.example.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import com.example.data.local.DownloadEntity
import com.example.data.model.Track
import com.example.data.remote.NoctyHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

import java.util.concurrent.ConcurrentHashMap

object NoctyStreamHeaderBridge {
    @Volatile
    var activeUserAgent: String? = null

    private val urlUserAgents = ConcurrentHashMap<String, String>()

    fun rememberForUrl(url: String?, userAgent: String?) {
        val cleanUa = userAgent?.trim()?.takeIf { it.isNotBlank() }
        if (cleanUa != null) {
            activeUserAgent = cleanUa
            if (!url.isNullOrBlank()) {
                urlUserAgents[url] = cleanUa
            }
        }
    }

    fun resolveUserAgent(url: String?): String {
        if (!url.isNullOrBlank()) {
            urlUserAgents[url]?.let { return it }
        }
        return activeUserAgent ?: "NOCTY-Android/5.0"
    }
}

/**
 * Manages ExoPlayer [SimpleCache] (256 MB LRU) + verified offline track downloads
 * for Tier 2 playback without re-consuming mobile data.
 */
@OptIn(UnstableApi::class)
object NoctyMediaCache {

    private const val MAX_CACHE_BYTES = 256L * 1024L * 1024L
    private const val MIN_VALID_AUDIO_BYTES = 24L * 1024L

    @Volatile
    private var simpleCache: SimpleCache? = null

    fun getSimpleCache(context: Context): SimpleCache {
        return simpleCache ?: synchronized(this) {
            simpleCache ?: run {
                val appContext = context.applicationContext
                val cacheDir = File(appContext.cacheDir, "nocty_media_cache").apply { mkdirs() }
                val dbProvider = StandaloneDatabaseProvider(appContext)
                SimpleCache(cacheDir, LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES), dbProvider)
                    .also { simpleCache = it }
            }
        }
    }

    fun buildCacheDataSourceFactory(context: Context): DataSource.Factory {
        val appContext = context.applicationContext
        val dynamicHttpFactory = DataSource.Factory {
            var delegate: androidx.media3.datasource.HttpDataSource? = null
            val pendingListeners = mutableListOf<androidx.media3.datasource.TransferListener>()
            object : DataSource {
                override fun addTransferListener(transferListener: androidx.media3.datasource.TransferListener) {
                    if (!pendingListeners.contains(transferListener)) {
                        pendingListeners.add(transferListener)
                    }
                    delegate?.addTransferListener(transferListener)
                }

                override fun open(dataSpec: androidx.media3.datasource.DataSpec): Long {
                    val uriStr = dataSpec.uri.toString()
                    val ua = NoctyStreamHeaderBridge.resolveUserAgent(uriStr)
                    val factory = DefaultHttpDataSource.Factory()
                        .setUserAgent(ua)
                        .setConnectTimeoutMs(12_000)
                        .setReadTimeoutMs(18_000)
                        .setAllowCrossProtocolRedirects(true)
                    if (uriStr.contains("googlevideo.com", ignoreCase = true) ||
                        uriStr.contains("youtube.com", ignoreCase = true)
                    ) {
                        factory.setDefaultRequestProperties(
                            mapOf(
                                "Referer" to "https://www.youtube.com/",
                                "Origin" to "https://www.youtube.com"
                            )
                        )
                    }
                    val ds = factory.createDataSource()
                    pendingListeners.forEach { ds.addTransferListener(it) }
                    delegate = ds
                    return ds.open(dataSpec)
                }

                override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                    return delegate?.read(buffer, offset, length) ?: androidx.media3.common.C.RESULT_END_OF_INPUT
                }

                override fun getUri(): Uri? = delegate?.uri

                override fun getResponseHeaders(): Map<String, List<String>> {
                    return delegate?.responseHeaders ?: emptyMap()
                }

                override fun close() {
                    try {
                        delegate?.close()
                    } finally {
                        delegate = null
                    }
                }
            }
        }

        val upstreamFactory = DefaultDataSource.Factory(appContext, dynamicHttpFactory)
        return CacheDataSource.Factory()
            .setCache(getSimpleCache(appContext))
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    fun offlineDir(context: Context): File =
        File(context.applicationContext.filesDir, "nocty_offline_audio").apply { mkdirs() }

    /**
     * Tier 2 integrity verification: ensures downloaded file exists and passes minimum audio byte threshold,
     * or verifies ExoPlayer SimpleCache has substantial cached bytes for the candidate URL.
     */
    fun verifyOfflineUri(context: Context, track: Track, downloadEntity: DownloadEntity?): String? {
        val path = downloadEntity?.localFilePath
        if (!path.isNullOrBlank()) {
            val file = File(path)
            if (file.exists() && file.isFile && file.length() >= MIN_VALID_AUDIO_BYTES) {
                return Uri.fromFile(file).toString()
            }
        }

        // Also check deterministic offline file path by track id
        val candidateFile = File(offlineDir(context), "${sanitizeId(track.id)}.m4a")
        if (candidateFile.exists() && candidateFile.length() >= MIN_VALID_AUDIO_BYTES) {
            return Uri.fromFile(candidateFile).toString()
        }
        val webmFile = File(offlineDir(context), "${sanitizeId(track.id)}.webm")
        if (webmFile.exists() && webmFile.length() >= MIN_VALID_AUDIO_BYTES) {
            return Uri.fromFile(webmFile).toString()
        }

        // Check SimpleCache span coverage if stream URL was previously buffered completely
        val cachedStream = track.streamUrl?.takeIf { it.startsWith("https://") }
        if (!cachedStream.isNullOrBlank()) {
            val cachedBytes = runCatching {
                getSimpleCache(context).getCachedBytes(cachedStream, 0L, 1_000_000L)
            }.getOrDefault(0L)
            if (cachedBytes >= 256L * 1024L) {
                return cachedStream
            }
        }

        return null
    }

    suspend fun downloadTrackToOffline(
        context: Context,
        track: Track,
        sourceUrl: String
    ): Result<Pair<String, Long>> = withContext(Dispatchers.IO) {
        runCatching {
            val ext = if (sourceUrl.contains("webm", ignoreCase = true) || sourceUrl.contains("opus", ignoreCase = true)) {
                "webm"
            } else "m4a"
            val outFile = File(offlineDir(context), "${sanitizeId(track.id)}.$ext")
            val tempFile = File(offlineDir(context), "${sanitizeId(track.id)}.$ext.part")

            val reqBuilder = Request.Builder()
                .url(sourceUrl)
                .header("User-Agent", NoctyStreamHeaderBridge.resolveUserAgent(sourceUrl))
            if (sourceUrl.contains("googlevideo.com", ignoreCase = true) ||
                sourceUrl.contains("youtube.com", ignoreCase = true)
            ) {
                reqBuilder
                    .header("Referer", "https://www.youtube.com/")
                    .header("Origin", "https://www.youtube.com")
            }
            val req = reqBuilder.build()

            NoctyHttp.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body ?: error("Empty audio response")
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output, bufferSize = 16 * 1024)
                    }
                }
            }

            if (!tempFile.exists() || tempFile.length() < MIN_VALID_AUDIO_BYTES) {
                runCatching { tempFile.delete() }
                error("Downloaded file failed integrity check")
            }

            if (outFile.exists()) outFile.delete()
            if (!tempFile.renameTo(outFile)) {
                tempFile.copyTo(outFile, overwrite = true)
                tempFile.delete()
            }
            outFile.absolutePath to outFile.length()
        }
    }

    fun offlineStorageBytes(context: Context): Long {
        val offlineBytes = offlineDir(context).listFiles()?.sumOf { it.length() } ?: 0L
        val simpleBytes = runCatching { getSimpleCache(context).cacheSpace }.getOrDefault(0L)
        return offlineBytes + simpleBytes
    }

    fun clearOfflineAndSimpleCache(context: Context) {
        runCatching {
            offlineDir(context).listFiles()?.forEach { it.deleteRecursively() }
        }
        runCatching {
            val cache = getSimpleCache(context)
            cache.keys.toList().forEach { key -> cache.removeResource(key) }
        }
    }

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(64)
}
