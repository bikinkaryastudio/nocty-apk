package com.example.player

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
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
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

import java.util.concurrent.ConcurrentHashMap

data class StreamHeaderPolicy(
    val userAgent: String,
    val useBrowserReferer: Boolean
)

object NoctyStreamHeaderBridge {
    private const val DEFAULT_BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

    @Volatile
    var activePolicy: StreamHeaderPolicy = StreamHeaderPolicy(
        userAgent = DEFAULT_BROWSER_UA,
        useBrowserReferer = false
    )

    @Volatile
    @OptIn(UnstableApi::class)
    var httpDataSourceFactoryProvider: ((uriStr: String, policy: StreamHeaderPolicy) -> DefaultHttpDataSource.Factory)? = null

    private val urlPolicies = ConcurrentHashMap<String, StreamHeaderPolicy>()

    fun rememberForUrl(
        url: String?,
        userAgent: String?,
        useBrowserReferer: Boolean = false
    ) {
        val cleanUa = userAgent?.trim()?.takeIf { it.isNotBlank() } ?: DEFAULT_BROWSER_UA
        val policy = StreamHeaderPolicy(
            userAgent = cleanUa,
            useBrowserReferer = useBrowserReferer
        )
        activePolicy = policy
        if (!url.isNullOrBlank()) {
            urlPolicies[url] = policy
        }
    }

    fun resolvePolicy(url: String?): StreamHeaderPolicy {
        if (!url.isNullOrBlank()) {
            urlPolicies[url]?.let { return it }
        }
        return activePolicy
    }
}

/**
 * Manages ExoPlayer [SimpleCache] (150 MB LRU) + verified offline track downloads
 * for Tier 2 playback without re-consuming mobile data.
 */
@OptIn(UnstableApi::class)
object NoctyMediaCache {

    private const val MAX_CACHE_BYTES = 150L * 1024L * 1024L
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

    fun evictCachedUrl(context: Context, url: String?) {
        if (url.isNullOrBlank()) return
        runCatching {
            val cache = getSimpleCache(context)
            cache.removeResource(url)
        }
    }

    private const val CHUNK_SIZE_BYTES = 262_144L // 256 KB chunking to avoid googlevideo throttling

    fun buildCacheDataSourceFactory(context: Context): DataSource.Factory {
        val appContext = context.applicationContext
        val dynamicHttpFactory = DataSource.Factory {
            val pendingListeners = mutableListOf<androidx.media3.datasource.TransferListener>()
            object : DataSource {
                private var delegate: androidx.media3.datasource.HttpDataSource? = null
                private var currentFactory: DefaultHttpDataSource.Factory? = null
                private var baseDataSpec: androidx.media3.datasource.DataSpec? = null
                private var isChunkedMode = false
                private var cursorPos = 0L
                private var totalResourceLength = androidx.media3.common.C.LENGTH_UNSET.toLong()
                private var requestedLength = androidx.media3.common.C.LENGTH_UNSET.toLong()
                private var totalBytesRead = 0L
                private var currentChunkBytesRemaining = androidx.media3.common.C.LENGTH_UNSET.toLong()

                override fun addTransferListener(transferListener: androidx.media3.datasource.TransferListener) {
                    if (!pendingListeners.contains(transferListener)) {
                        pendingListeners.add(transferListener)
                    }
                    delegate?.addTransferListener(transferListener)
                }

                private fun buildHttpFactory(uriStr: String): DefaultHttpDataSource.Factory {
                    val policy = NoctyStreamHeaderBridge.resolvePolicy(uriStr)
                    NoctyStreamHeaderBridge.httpDataSourceFactoryProvider?.invoke(uriStr, policy)?.let {
                        return it
                    }
                    val headers = buildMap {
                        put("User-Agent", policy.userAgent)
                        if (policy.useBrowserReferer && (
                                uriStr.contains("googlevideo.com", ignoreCase = true) ||
                                    uriStr.contains("youtube.com", ignoreCase = true)
                                )
                        ) {
                            put("Referer", "https://www.youtube.com/")
                        }
                    }
                    return DefaultHttpDataSource.Factory()
                        .setUserAgent(policy.userAgent)
                        .setDefaultRequestProperties(headers)
                        .setConnectTimeoutMs(4_000)
                        .setReadTimeoutMs(8_000)
                        .setAllowCrossProtocolRedirects(true)
                }

                private fun parseTotalLengthFromHeaders(headers: Map<String, List<String>>): Long {
                    val cr = headers.entries.firstOrNull {
                        it.key.equals("Content-Range", ignoreCase = true)
                    }?.value?.firstOrNull() ?: return androidx.media3.common.C.LENGTH_UNSET.toLong()
                    // Example: "bytes 0-262143/3456789"
                    val totalPart = cr.substringAfter('/', "").trim()
                    return totalPart.toLongOrNull()?.takeIf { it > 0L }
                        ?: androidx.media3.common.C.LENGTH_UNSET.toLong()
                }

                private fun openNextChunk(): Boolean {
                    val spec = baseDataSpec ?: return false
                    val factory = currentFactory ?: return false
                    if (totalResourceLength > 0L && cursorPos >= totalResourceLength) {
                        return false
                    }
                    if (requestedLength != androidx.media3.common.C.LENGTH_UNSET.toLong() &&
                        totalBytesRead >= requestedLength
                    ) {
                        return false
                    }

                    val maxByRequest = if (requestedLength != androidx.media3.common.C.LENGTH_UNSET.toLong()) {
                        minOf(CHUNK_SIZE_BYTES, requestedLength - totalBytesRead)
                    } else {
                        CHUNK_SIZE_BYTES
                    }
                    val maxByTotal = if (totalResourceLength > 0L) {
                        minOf(maxByRequest, totalResourceLength - cursorPos)
                    } else {
                        maxByRequest
                    }
                    if (maxByTotal <= 0L) return false

                    runCatching { delegate?.close() }
                    val chunkSpec = spec.buildUpon()
                        .setPosition(cursorPos)
                        .setLength(maxByTotal)
                        .build()
                    val ds = factory.createDataSource()
                    pendingListeners.forEach { ds.addTransferListener(it) }
                    delegate = ds
                    val openedLen = ds.open(chunkSpec)
                    currentChunkBytesRemaining = if (openedLen != androidx.media3.common.C.LENGTH_UNSET.toLong()) {
                        openedLen
                    } else {
                        maxByTotal
                    }
                    return true
                }

                override fun open(dataSpec: androidx.media3.datasource.DataSpec): Long {
                    val uriStr = dataSpec.uri.toString()
                    val factory = buildHttpFactory(uriStr)
                    currentFactory = factory
                    baseDataSpec = dataSpec
                    cursorPos = dataSpec.position.coerceAtLeast(0L)
                    requestedLength = dataSpec.length
                    totalBytesRead = 0L
                    totalResourceLength = androidx.media3.common.C.LENGTH_UNSET.toLong()

                    val shouldChunk = uriStr.contains("googlevideo.com", ignoreCase = true) &&
                        (requestedLength == androidx.media3.common.C.LENGTH_UNSET.toLong() || requestedLength > CHUNK_SIZE_BYTES)
                    isChunkedMode = shouldChunk

                    if (!shouldChunk) {
                        val ds = factory.createDataSource()
                        pendingListeners.forEach { ds.addTransferListener(it) }
                        delegate = ds
                        return ds.open(dataSpec)
                    }

                    val initialChunkLen = if (requestedLength != androidx.media3.common.C.LENGTH_UNSET.toLong()) {
                        minOf(CHUNK_SIZE_BYTES, requestedLength)
                    } else {
                        CHUNK_SIZE_BYTES
                    }
                    val firstChunkSpec = dataSpec.buildUpon()
                        .setPosition(cursorPos)
                        .setLength(initialChunkLen)
                        .build()

                    val ds = factory.createDataSource()
                    pendingListeners.forEach { ds.addTransferListener(it) }
                    delegate = ds
                    val openedLen = ds.open(firstChunkSpec)
                    val parsedTotal = parseTotalLengthFromHeaders(ds.responseHeaders)

                    if (parsedTotal <= 0L) {
                        // Server did not return a ranged Content-Range total; stream normally without re-opening chunks
                        isChunkedMode = false
                        return openedLen
                    }

                    totalResourceLength = parsedTotal
                    currentChunkBytesRemaining = if (openedLen != androidx.media3.common.C.LENGTH_UNSET.toLong()) {
                        openedLen
                    } else {
                        minOf(initialChunkLen, (parsedTotal - cursorPos).coerceAtLeast(0L))
                    }

                    val remainingResource = (parsedTotal - cursorPos).coerceAtLeast(0L)
                    return if (requestedLength != androidx.media3.common.C.LENGTH_UNSET.toLong()) {
                        minOf(requestedLength, remainingResource)
                    } else {
                        remainingResource
                    }
                }

                override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                    if (length == 0) return 0
                    val ds = delegate ?: return androidx.media3.common.C.RESULT_END_OF_INPUT
                    if (!isChunkedMode) {
                        return ds.read(buffer, offset, length)
                    }

                    while (true) {
                        val active = delegate ?: return androidx.media3.common.C.RESULT_END_OF_INPUT
                        val toRead = if (currentChunkBytesRemaining > 0L) {
                            minOf(length.toLong(), currentChunkBytesRemaining).toInt()
                        } else {
                            0
                        }

                        if (toRead > 0) {
                            val read = active.read(buffer, offset, toRead)
                            if (read != androidx.media3.common.C.RESULT_END_OF_INPUT) {
                                cursorPos += read
                                totalBytesRead += read
                                currentChunkBytesRemaining = (currentChunkBytesRemaining - read).coerceAtLeast(0L)
                                return read
                            }
                        }

                        // Current 256 KB chunk reached EOF — transparently chain next 256 KB chunk with single retry
                        var openedNext = runCatching { openNextChunk() }
                            .onFailure { err -> Log.w("NoctyAudio", "Chunk open failed at $cursorPos: ${err.message}") }
                            .getOrDefault(false)
                        if (!openedNext &&
                            (totalResourceLength <= 0L || cursorPos < totalResourceLength) &&
                            (requestedLength == androidx.media3.common.C.LENGTH_UNSET.toLong() || totalBytesRead < requestedLength)
                        ) {
                            runCatching { Thread.sleep(140L) }
                            openedNext = runCatching { openNextChunk() }
                                .onFailure { err -> Log.w("NoctyAudio", "Chunk retry failed at $cursorPos: ${err.message}") }
                                .getOrDefault(false)
                        }
                        if (!openedNext) {
                            return androidx.media3.common.C.RESULT_END_OF_INPUT
                        }
                    }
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
                        currentFactory = null
                        baseDataSpec = null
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

        // Check SimpleCache span coverage if stream URL was previously buffered substantially
        val cachedStream = track.streamUrl?.takeIf { it.startsWith("https://") }
        if (!cachedStream.isNullOrBlank()) {
            val cachedBytes = runCatching {
                getSimpleCache(context).getCachedBytes(cachedStream, 0L, 1_000_000L)
            }.getOrDefault(0L)
            if (cachedBytes >= 192L * 1024L) {
                return cachedStream
            }
        }

        return null
    }

    /**
     * Background rolling buffer pre-fetch: warms ExoPlayer's [SimpleCache] with the opening
     * chunk of an upcoming stream URL so track switches and low-connectivity fallbacks start
     * instantaneously with zero audio gap.
     */
    suspend fun prefetchRollingBuffer(
        context: Context,
        streamUrl: String,
        maxBytes: Long = 512L * 1024L
    ): Boolean = withContext(Dispatchers.IO) {
        if (!streamUrl.startsWith("https://")) return@withContext false
        val cache = getSimpleCache(context)
        val alreadyCached = runCatching {
            cache.getCachedBytes(streamUrl, 0L, maxBytes)
        }.getOrDefault(0L)
        if (alreadyCached >= minOf(192L * 1024L, maxBytes)) {
            return@withContext true
        }
        withTimeoutOrNull(6_000L) {
            runCatching {
                val ds = buildCacheDataSourceFactory(context).createDataSource()
                try {
                    val spec = DataSpec.Builder()
                        .setUri(Uri.parse(streamUrl))
                        .setPosition(0L)
                        .setLength(maxBytes)
                        .build()
                    ds.open(spec)
                    val buf = ByteArray(16 * 1024)
                    var total = 0L
                    while (total < maxBytes) {
                        val read = ds.read(buf, 0, minOf(buf.size.toLong(), maxBytes - total).toInt())
                        if (read == androidx.media3.common.C.RESULT_END_OF_INPUT || read <= 0) break
                        total += read
                    }
                    total >= 64L * 1024L
                } finally {
                    runCatching { ds.close() }
                }
            }.getOrDefault(false)
        } ?: false
    }

    suspend fun downloadTrackToOffline(
        context: Context,
        track: Track,
        sourceUrl: String,
        preferredCodec: String? = null
    ): Result<Pair<String, Long>> = withContext(Dispatchers.IO) {
        runCatching {
            val isOpusWebm = preferredCodec.equals("OPUS", ignoreCase = true) ||
                sourceUrl.contains("webm", ignoreCase = true) ||
                sourceUrl.contains("opus", ignoreCase = true) ||
                sourceUrl.contains("itag=249", ignoreCase = true) ||
                sourceUrl.contains("itag=250", ignoreCase = true) ||
                sourceUrl.contains("itag=251", ignoreCase = true)
            val ext = if (isOpusWebm) "webm" else "m4a"
            val otherExt = if (ext == "webm") "m4a" else "webm"
            val dir = offlineDir(context)
            val cleanId = sanitizeId(track.id)
            val outFile = File(dir, "$cleanId.$ext")
            val staleOtherFile = File(dir, "$cleanId.$otherExt")
            val tempFile = File(dir, "$cleanId.$ext.part")

            val policy = NoctyStreamHeaderBridge.resolvePolicy(sourceUrl)
            val reqBuilder = Request.Builder()
                .url(sourceUrl)
                .header("User-Agent", policy.userAgent)
            if (policy.useBrowserReferer && (
                    sourceUrl.contains("googlevideo.com", ignoreCase = true) ||
                        sourceUrl.contains("youtube.com", ignoreCase = true)
                    )
            ) {
                reqBuilder.header("Referer", "https://www.youtube.com/")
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
            if (staleOtherFile.exists()) runCatching { staleOtherFile.delete() }
            if (!tempFile.renameTo(outFile)) {
                tempFile.copyTo(outFile, overwrite = true)
                tempFile.delete()
            }
            outFile.absolutePath to outFile.length()
        }
    }

    fun completedOfflineStorageBytes(downloads: Collection<DownloadEntity>): Long {
        return downloads
            .asSequence()
            .filter { it.status == com.example.data.model.TrackDownloadStatus.COMPLETED.name }
            .sumOf { entity ->
                val f = entity.localFilePath?.let { File(it) }
                if (f != null && f.exists()) f.length() else entity.fileSizeBytes.coerceAtLeast(0L)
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
