package com.example.data.remote

import android.util.LruCache
import com.example.data.local.NoctyLocalLibraryRepository
import com.example.data.model.LyricLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

private interface LrcLibRetrofitService {
    @GET("api/get")
    suspend fun getSyncedLyrics(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String,
        @Query("duration") durationSec: Int? = null,
        @Header("User-Agent") userAgent: String = "NOCTY-Android/1.0"
    ): Response<ResponseBody>

    @GET("api/search")
    suspend fun searchLyrics(
        @Query("q") query: String,
        @Header("User-Agent") userAgent: String = "NOCTY-Android/1.0"
    ): Response<ResponseBody>
}

class LrcLibApi(
    private val localLibraryRepository: NoctyLocalLibraryRepository? = null
) {

    private val cache = LruCache<String, List<LyricLine>>(48)

    private val service: LrcLibRetrofitService by lazy {
        Retrofit.Builder()
            .baseUrl("https://lrclib.net/")
            .client(NoctyHttp.client)
            .build()
            .create(LrcLibRetrofitService::class.java)
    }

    suspend fun fetchLyrics(trackTitle: String, artistName: String, durationMs: Long): List<LyricLine> =
        fetchLyricsWithOffset(
            trackId = "${trackTitle.lowercase()}|${artistName.lowercase()}",
            trackTitle = trackTitle,
            artistName = artistName,
            durationMs = durationMs
        ).first

    suspend fun fetchLyricsWithOffset(
        trackId: String,
        trackTitle: String,
        artistName: String,
        durationMs: Long
    ): Pair<List<LyricLine>, Long> =
        withContext(Dispatchers.IO) {
            val key = "${trackTitle.lowercase().trim()}|${artistName.lowercase().trim()}"
            val roomCached = runCatching {
                localLibraryRepository?.getCachedLyrics(trackId, trackTitle, artistName)
            }.getOrNull()
            if (roomCached != null && roomCached.first.isNotEmpty()) {
                cache.put(key, roomCached.first)
                return@withContext roomCached
            }

            cache.get(key)?.let { cachedLines ->
                return@withContext cachedLines to 0L
            }

            val cleanTitle = trackTitle
                .replace(Regex("\\s*\\((feat|ft|with|from).*?\\)", RegexOption.IGNORE_CASE), "")
                .trim()
            val cleanArtist = artistName.split(",", "&", "feat.", "ft.").firstOrNull()?.trim().orEmpty()
            val durationSec = if (durationMs > 30_000L) (durationMs / 1000L).toInt() else null

            val directBody = runCatching {
                val resp = service.getSyncedLyrics(
                    trackName = cleanTitle,
                    artistName = cleanArtist,
                    durationSec = durationSec
                )
                if (resp.isSuccessful) resp.body()?.string() else null
            }.getOrNull()

            val directJson = directBody
                ?.let { runCatching { NoctyHttp.json.parseToJsonElement(it).jsonObject }.getOrNull() }

            val parsedDirect = directJson?.let { extractLinesFromJsonObject(it, durationMs) }.orEmpty()
            if (parsedDirect.isNotEmpty()) {
                cache.put(key, parsedDirect)
                runCatching {
                    localLibraryRepository?.cacheLyrics(trackId, trackTitle, artistName, parsedDirect)
                }
                return@withContext parsedDirect to 0L
            }

            val searchBody = runCatching {
                val resp = service.searchLyrics("$cleanArtist $cleanTitle".trim())
                if (resp.isSuccessful) resp.body()?.string() else null
            }.getOrNull()

            val searchArray = searchBody
                ?.let { runCatching { NoctyHttp.json.parseToJsonElement(it).jsonArray }.getOrNull() }

            val parsedSearch = searchArray
                ?.firstOrNull()
                ?.jsonObject
                ?.let { extractLinesFromJsonObject(it, durationMs) }
                .orEmpty()

            if (parsedSearch.isNotEmpty()) {
                cache.put(key, parsedSearch)
                runCatching {
                    localLibraryRepository?.cacheLyrics(trackId, trackTitle, artistName, parsedSearch)
                }
            }
            parsedSearch to 0L
        }

    private fun extractLinesFromJsonObject(obj: JsonObject, durationMs: Long): List<LyricLine> {
        val synced = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull
        if (!synced.isNullOrBlank()) {
            val lrc = parseLrc(synced)
            if (lrc.isNotEmpty()) return lrc
        }
        val plain = obj["plainLyrics"]?.jsonPrimitive?.contentOrNull
        if (!plain.isNullOrBlank()) {
            val rawLines = plain.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (rawLines.isNotEmpty()) {
                val safeDuration = durationMs.coerceAtLeast(60_000L)
                val step = safeDuration / rawLines.size
                return rawLines.mapIndexed { idx, line ->
                    LyricLine(timestampMs = idx * step, text = line)
                }
            }
        }
        return emptyList()
    }

    private fun parseLrc(lrcContent: String): List<LyricLine> {
        val regex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]""")
        val lines = mutableListOf<LyricLine>()
        for (rawLine in lrcContent.lines()) {
            val matches = regex.findAll(rawLine).toList()
            if (matches.isEmpty()) continue
            val lyricText = rawLine.replace(regex, "").trim()
            if (lyricText.isBlank()) continue
            for (match in matches) {
                val min = match.groupValues[1].toLongOrNull() ?: 0L
                val sec = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues[3]
                val msPart = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                val totalMs = min * 60_000L + sec * 1_000L + msPart
                lines.add(LyricLine(timestampMs = totalMs, text = lyricText))
            }
        }
        return lines.sortedBy { it.timestampMs }
    }
}
