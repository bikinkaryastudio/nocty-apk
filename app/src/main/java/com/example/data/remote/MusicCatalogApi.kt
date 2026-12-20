package com.example.data.remote

import android.util.Log
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import com.example.data.model.ArtistProfileData
import com.example.data.model.AudioQuality
import com.example.data.model.AudioStreamTier
import com.example.data.model.CuratedMoodChannel
import com.example.data.model.MvStreamCandidate
import com.example.data.model.OfflineDownloadQuality
import com.example.data.model.Track
import com.example.ui.theme.NoctyPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

object NoctyHttp {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(7, TimeUnit.SECONDS)
            .writeTimeout(7, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    val mirrorClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .writeTimeout(4, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }
}

private interface ItunesRetrofitService {
    @GET("{country}/rss/topsongs/limit={limit}/json")
    suspend fun getTopCharts(
        @Path("country") country: String,
        @Path("limit") limit: Int,
        @Header("User-Agent") userAgent: String = "NOCTY-Android/1.0"
    ): Response<ResponseBody>

    @GET("search?media=music&entity=song")
    suspend fun searchSongs(
        @Query("term") term: String,
        @Query("country") country: String,
        @Query("limit") limit: Int,
        @Header("User-Agent") userAgent: String = "NOCTY-Android/1.0"
    ): Response<ResponseBody>

    @GET("lookup?entity=song")
    suspend fun lookupSong(
        @Query("id") trackId: String,
        @Header("User-Agent") userAgent: String = "NOCTY-Android/1.0"
    ): Response<ResponseBody>
}

private interface AudioStreamRetrofitService {
    @GET
    suspend fun getByUrl(
        @Url url: String,
        @Header("Accept") accept: String = "application/json",
        @Header("User-Agent") userAgent: String = "NOCTY-Android/1.0"
    ): Response<ResponseBody>
}

class MusicCatalogApi {

    private data class CachedResolvedStream(
        val stream: ResolvedStream,
        val cachedAtMs: Long
    )

    private val streamCache = LruCache<String, CachedResolvedStream>(96)
    private val resolvedVideoIdCache = LruCache<String, String>(128)

    @Volatile
    private var cachedVisitorData: String? = null

    private val itunesService: ItunesRetrofitService by lazy {
        Retrofit.Builder()
            .baseUrl("https://itunes.apple.com/")
            .client(NoctyHttp.client)
            .build()
            .create(ItunesRetrofitService::class.java)
    }

    private val audioStreamService: AudioStreamRetrofitService by lazy {
        Retrofit.Builder()
            .baseUrl("https://saavn.sumit.co/")
            .client(NoctyHttp.client)
            .build()
            .create(AudioStreamRetrofitService::class.java)
    }

    private val mirrorAudioService: AudioStreamRetrofitService by lazy {
        Retrofit.Builder()
            .baseUrl("https://pipedapi.kavin.rocks/")
            .client(NoctyHttp.mirrorClient)
            .build()
            .create(AudioStreamRetrofitService::class.java)
    }

    val curatedChannels: List<CuratedMoodChannel> = listOf(
        CuratedMoodChannel(
            id = "indo_hits",
            titleId = "Pop Indonesia",
            titleEn = "Indonesian Pop",
            subtitleId = "Bernadya, Tulus, Mahalini & lainnya",
            subtitleEn = "Bernadya, Tulus, Mahalini & more",
            query = "Bernadya Tulus Mahalini NIKI",
            accentColor = Color(0xFFE5E5EA)
        ),
        CuratedMoodChannel(
            id = "midnight",
            titleId = "Tengah Malam",
            titleEn = "Midnight Glow",
            subtitleId = "R&B, synth lembut & nuansa larut malam",
            subtitleEn = "Late-night R&B and atmospheric synths",
            query = "The Weeknd Frank Ocean Daniel Caesar",
            accentColor = NoctyPalette.AuroraViolet
        ),
        CuratedMoodChannel(
            id = "santuy",
            titleId = "Santai Sore",
            titleEn = "Evening Chill",
            subtitleId = "Akustik hangat & indie pop pilihan",
            subtitleEn = "Warm acoustic and dreamy indie pop",
            query = "Reality Club Hindia Pamungkas",
            accentColor = Color(0xFFD1D1D6)
        ),
        CuratedMoodChannel(
            id = "heartbreak",
            titleId = "Patah Hati",
            titleEn = "After Rain",
            subtitleId = "Balada emosional & vokal intim",
            subtitleEn = "Intimate ballads and soulful vocals",
            query = "Billie Eilish Olivia Rodrigo Juicy Luicy",
            accentColor = NoctyPalette.PinkRefractive
        ),
        CuratedMoodChannel(
            id = "focus",
            titleId = "Fokus & Kerja",
            titleEn = "Deep Focus",
            subtitleId = "Groove tenang untuk produktivitas",
            subtitleEn = "Steady ambient & electronic grooves",
            query = "Fred again Tycho Lany",
            accentColor = Color(0xFFC7C7CC)
        ),
        CuratedMoodChannel(
            id = "kpop_jpop",
            titleId = "Asia Pop",
            titleEn = "K-Pop & J-Pop",
            subtitleId = "Rilisan Korea & Jepang paling populer",
            subtitleEn = "Trending Korean & Japanese hits",
            query = "NewJeans Fujii Kaze YOASOBI",
            accentColor = NoctyPalette.WarmAmberGlow
        )
    )

    suspend fun fetchTopCharts(country: String, limit: Int = 25): List<Track> = withContext(Dispatchers.IO) {
        val body = runCatching {
            val response = itunesService.getTopCharts(country.lowercase(), limit)
            if (response.isSuccessful) response.body()?.string() else null
        }.getOrNull() ?: return@withContext emptyList()

        val root = runCatching { NoctyHttp.json.parseToJsonElement(body).asObj() }.getOrNull()
            ?: return@withContext emptyList()
        val entries = root["feed"].asObj()?.get("entry").asArr() ?: return@withContext emptyList()

        entries.mapIndexedNotNull { idx, element ->
            runCatching {
                val obj = element.asObj() ?: return@mapIndexedNotNull null
                val id = obj["id"].asObj()?.get("attributes").asObj()?.get("im:id").asStr()
                    ?: "rss_${country}_$idx"
                val title = obj["im:name"].asObj()?.get("label").asStr()?.trim()
                    ?: return@mapIndexedNotNull null
                val artist = obj["im:artist"].asObj()?.get("label").asStr()?.trim()
                    ?: "Unknown Artist"
                val album = obj["im:collection"].asObj()?.get("im:name").asObj()?.get("label").asStr()?.trim()
                    ?: title
                val genre = obj["category"].asObj()?.get("attributes").asObj()?.get("label").asStr()
                if (isNonMusicCategory(genre, "", title, artist)) return@mapIndexedNotNull null

                val images = obj["im:image"].asArr()
                val rawCover = images?.lastOrNull().asObj()?.get("label").asStr()
                val coverUrl = upgradeArtworkUrl(rawCover)
                val palette = paletteForIndex(idx)

                Track(
                    id = id,
                    title = title,
                    artist = artist,
                    album = album,
                    coverUrl = coverUrl,
                    previewUrl = null,
                    durationMs = 0L,
                    moodTag = if (country.equals("id", ignoreCase = true)) "Top Hits ID" else "Global Top 50",
                    genre = genre,
                    accentHex = palette.first,
                    secondaryHex = palette.second
                )
            }.getOrNull()
        }
    }

    suspend fun searchDualMarket(query: String, limitPerMarket: Int = 25): List<Track> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val searchTerm = clean
            .replace(Regex("\\s+[-–—]\\s+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        coroutineScope {
            val idDeferred = async { searchItunes(searchTerm, country = "ID", limit = limitPerMarket) }
            val usDeferred = async { searchItunes(searchTerm, country = "US", limit = limitPerMarket) }
            (idDeferred.await() + usDeferred.await())
                .distinctBy { "${it.title.lowercase()}|${it.artist.lowercase()}" }
                .sortedByDescending { scoreTrackRelevance(it, searchTerm) }
                .take(40)
        }
    }

    /**
     * Primary Cari search engine: pulls tracks directly from YouTube Music InnerTube / Piped / Invidious
     * with locked [Track.videoId], strictly filtering out < 60s Shorts/teasers, then optionally enriches
     * cover artwork via iTunes Search (1000x1000bb.jpg) without changing [Track.videoId].
     */
    suspend fun searchLiveCatalogTracks(query: String): List<Track> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val searchTerm = clean
            .replace(Regex("\\s+[-–—]\\s+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        val (innerTubeTracks, itunesOfficialTracks) = coroutineScope {
            val ytJob = async {
                withTimeoutOrNull(4_500L) { searchInnerTubeCatalogTracks(searchTerm) } ?: emptyList()
            }
            val itunesJob = async {
                withTimeoutOrNull(2_800L) { searchDualMarket(searchTerm, limitPerMarket = 12) } ?: emptyList()
            }
            ytJob.await() to itunesJob.await()
        }

        val youtubeTracks = if (innerTubeTracks.size >= 8) {
            innerTubeTracks
        } else {
            val pipedBackup = withTimeoutOrNull(4_000L) {
                searchPipedCatalogTracks(searchTerm)
            } ?: emptyList()
            (innerTubeTracks + pipedBackup)
                .distinctBy { it.videoId ?: catalogTrackKey(it) }
        }

        val officialAnchorKeys = itunesOfficialTracks
            .map { catalogTrackKey(it) }
            .filter { it.isNotBlank() }
            .toSet()
        val itunesByKey = itunesOfficialTracks.associateBy { catalogTrackKey(it) }

        val mergedByKey = LinkedHashMap<String, Track>()
        for (ytTrack in youtubeTracks) {
            val key = catalogTrackKey(ytTrack)
            val official = itunesByKey[key]
            val candidate = if (official != null) {
                ytTrack.copy(
                    coverUrl = official.coverUrl ?: ytTrack.coverUrl,
                    album = ytTrack.album.ifBlank { official.album },
                    durationMs = official.durationMs.takeIf { it > 30_000L } ?: ytTrack.durationMs,
                    genre = ytTrack.genre ?: official.genre
                )
            } else {
                ytTrack
            }
            val existing = mergedByKey[key]
            if (existing == null ||
                scoreTrackRelevance(candidate, searchTerm, officialAnchorKeys) >
                scoreTrackRelevance(existing, searchTerm, officialAnchorKeys)
            ) {
                mergedByKey[key] = candidate
            }
        }
        for (officialTrack in itunesOfficialTracks) {
            val key = catalogTrackKey(officialTrack)
            if (key !in mergedByKey) {
                mergedByKey[key] = officialTrack
            }
        }

        val allMerged = mergedByKey.values.toList()
        if (allMerged.isNotEmpty()) {
            val cleanNonAnonymous = allMerged.filter {
                isCleanMusicTrack(it, searchTerm) && !isAnonymousOrGenericArtist(it.artist)
            }
            val cleanAny = if (cleanNonAnonymous.isNotEmpty()) {
                cleanNonAnonymous
            } else {
                allMerged.filter { isCleanMusicTrack(it, searchTerm) }
            }
            val rankingPool = if (cleanAny.isNotEmpty()) cleanAny else allMerged

            val topSorted = rankingPool
                .sortedByDescending { scoreTrackRelevance(it, searchTerm, officialAnchorKeys) }
                .take(30)

            // Lightweight HD artwork enrichment for top results without altering videoId
            val enrichedTop = coroutineScope {
                topSorted.take(8).map { tr ->
                    async {
                        withTimeoutOrNull(1_600L) { enrichTrackArtworkFromItunes(tr) } ?: tr
                    }
                }.map { it.await() }
            }
            return@withContext enrichedTop + topSorted.drop(8)
        }

        // Last-ditch metadata fallback if all YouTube Music / mirror endpoints are unreachable
        searchDualMarket(searchTerm, limitPerMarket = 20)
    }

    private suspend fun searchInnerTubeCatalogTracks(query: String): List<Track> = withContext(Dispatchers.IO) {
        val visitorData = withTimeoutOrNull(1_500L) { fetchYouTubeVisitorData() }
        val songFiltered = executeInnerTubeCatalogSearch(
            query = query,
            visitorData = visitorData,
            paramsFilter = "EgWKAQIIAWoKEAMQBBAJEAoQBQ=="
        )
        if (songFiltered.size >= 6) return@withContext songFiltered

        val unfiltered = executeInnerTubeCatalogSearch(
            query = query,
            visitorData = visitorData,
            paramsFilter = null
        )
        (songFiltered + unfiltered)
            .distinctBy { it.videoId ?: it.id }
            .take(25)
    }

    private fun executeInnerTubeCatalogSearch(
        query: String,
        visitorData: String?,
        paramsFilter: String?
    ): List<Track> {
        return runCatching {
            val payload = buildJsonObject {
                put("context", buildJsonObject {
                    put("client", buildJsonObject {
                        put("clientName", "WEB_REMIX")
                        put("clientVersion", "1.20260707.12.00")
                        put("gl", "ID")
                        put("hl", "id")
                    })
                })
                put("query", query)
                if (!paramsFilter.isNullOrBlank()) {
                    put("params", paramsFilter)
                }
            }.toString()

            val reqBuilder = Request.Builder()
                .url("https://music.youtube.com/youtubei/v1/search?prettyPrint=false")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("X-YouTube-Client-Name", "67")
                .header("X-YouTube-Client-Version", "1.20260707.12.00")
                .header("Origin", "https://music.youtube.com")
                .header("Referer", "https://music.youtube.com/")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
            if (!visitorData.isNullOrBlank()) {
                reqBuilder.header("X-Goog-Visitor-Id", visitorData)
            }

            val body = NoctyHttp.client.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            } ?: return@runCatching emptyList()

            val root = NoctyHttp.json.parseToJsonElement(body).asObj() ?: return@runCatching emptyList()
            val rawRenderers = mutableListOf<Pair<JsonObject, Int>>()
            collectRendererNodes(root, rawRenderers)

            val parsed = mutableListOf<Track>()
            for ((idx, pair) in rawRenderers.withIndex()) {
                val renderer = pair.first
                val vid = extractVideoIdFromRenderer(renderer)?.takeIf { it.isNotBlank() } ?: continue
                val parsedMeta = parseInnerTubeRendererMeta(renderer, vid) ?: continue
                val (title, artist, album, durMs) = parsedMeta
                // Reject Shorts / teasers <= 60 seconds and absurdly long mixes > 15 min
                if (durMs in 1L..60_000L || durMs > 900_000L) continue
                if (isNonMusicCategory(null, query, title, artist)) continue
                if (isDisallowedUnofficialVersion("$title $artist", query, "")) continue

                val thumb = extractInnerTubeThumbnail(renderer)
                    ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
                val palette = paletteForIndex(idx + title.length)
                parsed += Track(
                    id = "yt_$vid",
                    title = title,
                    artist = artist,
                    album = album,
                    coverUrl = thumb,
                    previewUrl = null,
                    videoId = vid,
                    durationMs = durMs,
                    moodTag = "YouTube Music",
                    accentHex = palette.first,
                    secondaryHex = palette.second
                )
            }
            parsed.distinctBy { it.videoId }.take(24)
        }.getOrElse { emptyList() }
    }

    /**
     * Fetches authentic YouTube Music Up Next / Related Radio tracks for [seedTrack]
     * via InnerTube `youtubei/v1/next` (`playlistId = RDAMVM<videoId>`), keeping every
     * returned item strictly locked to its verified [Track.videoId].
     */
    suspend fun fetchYouTubeMusicRelatedRadioTracks(
        seedTrack: Track,
        limit: Int = 22
    ): List<Track> = withContext(Dispatchers.IO) {
        val seedVideoId = resolveOrLockVideoId(seedTrack) ?: return@withContext emptyList()
        val visitorData = withTimeoutOrNull(1_500L) { fetchYouTubeVisitorData() }

        runCatching {
            val payload = buildJsonObject {
                put("context", buildJsonObject {
                    put("client", buildJsonObject {
                        put("clientName", "WEB_REMIX")
                        put("clientVersion", "1.20260707.12.00")
                        put("gl", "ID")
                        put("hl", "id")
                    })
                })
                put("videoId", seedVideoId)
                put("playlistId", "RDAMVM$seedVideoId")
                put("isAudioOnly", true)
            }.toString()

            val reqBuilder = Request.Builder()
                .url("https://music.youtube.com/youtubei/v1/next?prettyPrint=false")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("X-YouTube-Client-Name", "67")
                .header("X-YouTube-Client-Version", "1.20260707.12.00")
                .header("Origin", "https://music.youtube.com")
                .header("Referer", "https://music.youtube.com/")
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                )
            if (!visitorData.isNullOrBlank()) {
                reqBuilder.header("X-Goog-Visitor-Id", visitorData)
            }

            val body = NoctyHttp.client.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            } ?: return@runCatching emptyList()

            val root = NoctyHttp.json.parseToJsonElement(body).asObj() ?: return@runCatching emptyList()
            val panelRenderers = mutableListOf<JsonObject>()
            fun walkPanel(el: JsonElement) {
                when (el) {
                    is JsonObject -> {
                        el["playlistPanelVideoRenderer"].asObj()?.let { panelRenderers += it }
                        el["musicResponsiveListItemRenderer"].asObj()?.let { panelRenderers += it }
                        el.values.forEach(::walkPanel)
                    }
                    is JsonArray -> el.forEach(::walkPanel)
                    else -> Unit
                }
            }
            walkPanel(root)

            val parsed = mutableListOf<Track>()
            for ((idx, renderer) in panelRenderers.withIndex()) {
                if (renderer.containsKey("playlistPanelVideoRenderer") || renderer.containsKey("videoId")) {
                    val vid = renderer["videoId"].asStr()?.takeIf { it.isNotBlank() }
                        ?: extractVideoIdFromRenderer(renderer)
                        ?: continue
                    if (vid == seedVideoId) continue

                    val title = renderer["title"].asObj()?.get("runs").asArr()
                        ?.joinToString("") { it.asObj()?.get("text").asStr().orEmpty() }
                        ?.trim()
                        ?: renderer["title"].asObj()?.get("simpleText").asStr()?.trim()
                    if (title.isNullOrBlank()) continue

                    val bylineRuns = renderer["longBylineText"].asObj()?.get("runs").asArr()
                        ?: renderer["shortBylineText"].asObj()?.get("runs").asArr()
                        .orEmpty()
                    val bylineTokens = bylineRuns
                        .mapNotNull { it.asObj()?.get("text").asStr()?.trim() }
                        .filter { it.isNotBlank() && it != "•" && it != "·" && it != "-" }
                    val artist = bylineTokens.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
                    val album = bylineTokens.getOrNull(1)
                        ?.takeIf { !it.matches(Regex("^\\d{4}$")) && !it.contains("views", ignoreCase = true) }
                        .orEmpty()
                    val durText = renderer["lengthText"].asObj()?.get("runs").asArr()
                        ?.joinToString("") { it.asObj()?.get("text").asStr().orEmpty() }
                        ?: renderer["lengthText"].asObj()?.get("simpleText").asStr()
                        .orEmpty()
                    val durMs = parseDurationMsFromText(durText) ?: 0L
                    if (durMs in 1L..60_000L || durMs > 900_000L) continue
                    if (isNonMusicCategory(null, "${seedTrack.title} ${seedTrack.artist}", title, artist)) continue
                    if (isDisallowedUnofficialVersion("$title $artist", seedTrack.title, seedTrack.artist)) continue

                    val thumbs = renderer["thumbnail"].asObj()?.get("thumbnails").asArr()
                    val rawCover = thumbs?.lastOrNull()?.asObj()?.get("url").asStr().forceHttps()
                        ?.replace(Regex("=w\\d+-h\\d+[^&]*"), "=w600-h600-l90-rj")
                        ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
                    val palette = paletteForIndex(idx + title.length)
                    parsed += Track(
                        id = "yt_$vid",
                        title = title,
                        artist = artist,
                        album = album,
                        coverUrl = rawCover,
                        previewUrl = null,
                        videoId = vid,
                        durationMs = durMs,
                        moodTag = "Mood Radio",
                        genre = seedTrack.genre,
                        accentHex = palette.first,
                        secondaryHex = palette.second
                    )
                } else {
                    val vid = extractVideoIdFromRenderer(renderer)?.takeIf { it.isNotBlank() } ?: continue
                    if (vid == seedVideoId) continue
                    val meta = parseInnerTubeRendererMeta(renderer, vid) ?: continue
                    if (meta.durationMs in 1L..60_000L || meta.durationMs > 900_000L) continue
                    if (isNonMusicCategory(null, "${seedTrack.title} ${seedTrack.artist}", meta.title, meta.artist)) continue
                    if (isDisallowedUnofficialVersion("${meta.title} ${meta.artist}", seedTrack.title, seedTrack.artist)) continue
                    val thumb = extractInnerTubeThumbnail(renderer) ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
                    val palette = paletteForIndex(idx + meta.title.length)
                    parsed += Track(
                        id = "yt_$vid",
                        title = meta.title,
                        artist = meta.artist,
                        album = meta.album,
                        coverUrl = thumb,
                        previewUrl = null,
                        videoId = vid,
                        durationMs = meta.durationMs,
                        moodTag = "Mood Radio",
                        genre = seedTrack.genre,
                        accentHex = palette.first,
                        secondaryHex = palette.second
                    )
                }
            }
            parsed.distinctBy { it.videoId }.take(limit)
        }.getOrElse { emptyList() }
    }

    private data class InnerTubeParsedMeta(
        val title: String,
        val artist: String,
        val album: String,
        val durationMs: Long
    )

    private fun parseInnerTubeRendererMeta(renderer: JsonObject, videoId: String): InnerTubeParsedMeta? {
        val flexCols = renderer["flexColumns"].asArr()
        if (flexCols != null && flexCols.isNotEmpty()) {
            val titleRuns = flexCols.getOrNull(0).asObj()
                ?.get("musicResponsiveListItemFlexColumnRenderer").asObj()
                ?.get("text").asObj()
                ?.get("runs").asArr()
            val title = titleRuns?.joinToString("") { it.asObj()?.get("text").asStr().orEmpty() }
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: return null

            val subtitleRuns = flexCols.getOrNull(1).asObj()
                ?.get("musicResponsiveListItemFlexColumnRenderer").asObj()
                ?.get("text").asObj()
                ?.get("runs").asArr()
                .orEmpty()

            val tokens = subtitleRuns
                .mapNotNull { it.asObj()?.get("text").asStr()?.trim() }
                .filter { it.isNotBlank() && it != "•" && it != "·" && it != "-" }

            val fixedColsText = renderer["fixedColumns"].asArr()
                ?.joinToString(" ") { extractRunsText(it) }
                .orEmpty()
            val accessibilityText = renderer["accessibility"].asObj()
                ?.get("accessibilityData").asObj()
                ?.get("label").asStr()
                .orEmpty()

            val durMs = tokens.firstNotNullOfOrNull { parseDurationMsFromText(it) }
                ?: parseDurationMsFromText(fixedColsText)
                ?: parseDurationMsFromText(accessibilityText)
                ?: parseDurationMsFromText(extractRunsText(renderer))
                ?: 0L

            val cleanTokens = tokens.filter { tok ->
                !tok.matches(Regex("^\\d{1,2}:\\d{2}(:\\d{2})?$")) &&
                    !tok.equals("Song", ignoreCase = true) &&
                    !tok.equals("Lagu", ignoreCase = true) &&
                    !tok.equals("Video", ignoreCase = true) &&
                    !tok.equals("Single", ignoreCase = true) &&
                    !tok.equals("EP", ignoreCase = true) &&
                    !tok.contains("views", ignoreCase = true) &&
                    !tok.contains("ditonton", ignoreCase = true) &&
                    !tok.contains("plays", ignoreCase = true) &&
                    !tok.contains("diputar", ignoreCase = true)
            }

            val artist = cleanTokens.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
            val album = cleanTokens.getOrNull(1).orEmpty()
            return InnerTubeParsedMeta(title = title, artist = artist, album = album, durationMs = durMs)
        }

        // Fallback for musicCardShelfRenderer
        val cardTitle = renderer["title"].asObj()?.get("runs").asArr()
            ?.joinToString("") { it.asObj()?.get("text").asStr().orEmpty() }
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: return null
        val cardSubTokens = renderer["subtitle"].asObj()?.get("runs").asArr().orEmpty()
            .mapNotNull { it.asObj()?.get("text").asStr()?.trim() }
            .filter { it.isNotBlank() && it != "•" && it != "·" && it != "-" }
        if (cardSubTokens.any {
                it.equals("Artist", ignoreCase = true) ||
                    it.equals("Artis", ignoreCase = true) ||
                    it.equals("Album", ignoreCase = true) ||
                    it.equals("Playlist", ignoreCase = true) ||
                    it.equals("Podcast", ignoreCase = true)
            }
        ) {
            return null
        }
        val accessibilityText = renderer["accessibility"].asObj()
            ?.get("accessibilityData").asObj()
            ?.get("label").asStr()
            .orEmpty()
        val durMs = cardSubTokens.firstNotNullOfOrNull { parseDurationMsFromText(it) }
            ?: parseDurationMsFromText(accessibilityText)
            ?: parseDurationMsFromText(extractRunsText(renderer))
            ?: 0L
        val artist = cardSubTokens.firstOrNull {
            !it.equals("Song", ignoreCase = true) &&
                !it.equals("Lagu", ignoreCase = true) &&
                !it.equals("Video", ignoreCase = true) &&
                !it.equals("Single", ignoreCase = true) &&
                !it.equals("EP", ignoreCase = true) &&
                !it.matches(Regex("^\\d{1,2}:\\d{2}(:\\d{2})?$")) &&
                !it.contains("views", ignoreCase = true) &&
                !it.contains("ditonton", ignoreCase = true) &&
                !it.contains("plays", ignoreCase = true) &&
                !it.contains("diputar", ignoreCase = true)
        } ?: "Unknown Artist"
        return InnerTubeParsedMeta(title = cardTitle, artist = artist, album = "", durationMs = durMs)
    }

    private fun extractInnerTubeThumbnail(renderer: JsonObject): String? {
        val thumbs = renderer["thumbnail"].asObj()
            ?.get("musicThumbnailRenderer").asObj()
            ?.get("thumbnail").asObj()
            ?.get("thumbnails").asArr()
            ?: renderer["thumbnail"].asObj()?.get("thumbnails").asArr()
        val raw = thumbs?.lastOrNull()?.asObj()?.get("url").asStr().forceHttps() ?: return null
        return raw.replace(Regex("=w\\d+-h\\d+[^&]*"), "=w600-h600-l90-rj")
    }

    private suspend fun enrichTrackArtworkFromItunes(track: Track): Track = withContext(Dispatchers.IO) {
        val currentCover = track.coverUrl.orEmpty()
        val hasHdCover = currentCover.contains("mzstatic.com", ignoreCase = true) &&
            currentCover.contains("1000x1000", ignoreCase = true)
        val needsDuration = track.durationMs <= 30_000L || track.durationMs == 205_000L
        if (hasHdCover && !needsDuration) {
            return@withContext track
        }
        val cleanTitle = cleanTrackTitle(track.title)
        val primaryArtist = extractPrimaryArtist(track.artist)
        val term = "$primaryArtist $cleanTitle".trim()
        if (term.isBlank()) return@withContext track

        val body = runCatching {
            val resp = itunesService.searchSongs(term = term, country = "ID", limit = 1)
            if (resp.isSuccessful) resp.body()?.string() else null
        }.getOrNull() ?: return@withContext track

        val root = runCatching { NoctyHttp.json.parseToJsonElement(body).asObj() }.getOrNull()
            ?: return@withContext track
        val first = root["results"].asArr()?.firstOrNull()?.asObj() ?: return@withContext track
        val hdCover = upgradeArtworkUrl(first["artworkUrl100"].asStr()) ?: track.coverUrl
        val album = first["collectionName"].asStr()?.takeIf { it.isNotBlank() && track.album.isBlank() } ?: track.album
        val itunesDurationMs = first["trackTimeMillis"].asLongOrNull()?.takeIf { it > 30_000L }
        val resolvedDuration = if (needsDuration && itunesDurationMs != null) itunesDurationMs else track.durationMs
        // Strictly enrich artwork/album/missing duration only — NEVER touch track.videoId or track.id
        track.copy(coverUrl = hdCover, album = album, durationMs = resolvedDuration)
    }

    private suspend fun searchPipedCatalogTracks(query: String): List<Track> = withContext(Dispatchers.IO) {
        val encoded = java.net.URLEncoder.encode(query, "UTF-8")
        val mirrors = listOf(
            "https://pipedapi.kavin.rocks",
            "https://pipedapi.adminforge.de",
            "https://api.piped.private.coffee"
        )
        for (base in mirrors) {
            val body = withTimeoutOrNull(4_000L) {
                runCatching {
                    val resp = mirrorAudioService.getByUrl("$base/search?q=$encoded&filter=music_songs")
                    if (resp.isSuccessful) resp.body()?.string() else null
                }.getOrNull()
            } ?: continue
            val root = runCatching { NoctyHttp.json.parseToJsonElement(body).asObj() }.getOrNull() ?: continue
            val items = root["items"].asArr() ?: continue
            val parsed = items.mapIndexedNotNull { idx, el ->
                runCatching {
                    val obj = el.asObj() ?: return@mapIndexedNotNull null
                    val urlPath = obj["url"].asStr().orEmpty()
                    val videoId = urlPath.substringAfter("v=", "").substringBefore("&").ifBlank {
                        urlPath.substringAfterLast("/").ifBlank { return@mapIndexedNotNull null }
                    }
                    val rawTitle = obj["title"].asStr()?.trim() ?: return@mapIndexedNotNull null
                    val uploader = obj["uploaderName"].asStr()?.trim()?.removeSuffix(" - Topic").orEmpty()
                    val dur = obj["duration"].asIntOrNull() ?: 0
                    val isShort = obj["isShort"].asBoolOrNull() == true
                    if (isShort || dur in 1..60 || dur > 900) return@mapIndexedNotNull null
                    if (isNonMusicCategory(null, query, rawTitle, uploader)) return@mapIndexedNotNull null
                    val thumb = obj["thumbnail"].asStr().forceHttps()
                        ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                    val palette = paletteForIndex(idx + rawTitle.length)
                    Track(
                        id = "yt_$videoId",
                        title = rawTitle,
                        artist = uploader.ifBlank { "Independent Artist" },
                        album = "",
                        coverUrl = thumb,
                        previewUrl = null,
                        videoId = videoId,
                        durationMs = if (dur > 0) dur * 1000L else 0L,
                        moodTag = "Live Catalog",
                        accentHex = palette.first,
                        secondaryHex = palette.second
                    )
                }.getOrNull()
            }
            val cleanParsed = parsed.filter {
                !isDisallowedUnofficialVersion("${it.title} ${it.artist}", query, "")
            }
            val finalParsed = if (cleanParsed.isNotEmpty()) cleanParsed else parsed
            if (finalParsed.isNotEmpty()) return@withContext finalParsed.take(18)
        }
        val invidiousMirrors = listOf(
            "https://inv.nadeko.net",
            "https://invidious.nerdvpn.de",
            "https://yewtu.be"
        )
        for (base in invidiousMirrors) {
            val body = withTimeoutOrNull(4_000L) {
                runCatching {
                    val resp = mirrorAudioService.getByUrl("$base/api/v1/search?q=$encoded&type=video")
                    if (resp.isSuccessful) resp.body()?.string() else null
                }.getOrNull()
            } ?: continue
            val items = runCatching { NoctyHttp.json.parseToJsonElement(body).asArr() }.getOrNull() ?: continue
            val parsed = items.mapIndexedNotNull { idx, el ->
                runCatching {
                    val obj = el.asObj() ?: return@mapIndexedNotNull null
                    val videoId = obj["videoId"].asStr()?.trim()?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
                    val rawTitle = obj["title"].asStr()?.trim() ?: return@mapIndexedNotNull null
                    val author = obj["author"].asStr()?.trim()?.removeSuffix(" - Topic").orEmpty()
                    val dur = obj["lengthSeconds"].asIntOrNull() ?: 0
                    if (dur in 1..60 || dur > 900) return@mapIndexedNotNull null
                    if (isNonMusicCategory(null, query, rawTitle, author)) return@mapIndexedNotNull null
                    val thumb = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                    val palette = paletteForIndex(idx + rawTitle.length)
                    Track(
                        id = "yt_$videoId",
                        title = rawTitle,
                        artist = author.ifBlank { "Independent Artist" },
                        album = "",
                        coverUrl = thumb,
                        previewUrl = null,
                        videoId = videoId,
                        durationMs = if (dur > 0) dur * 1000L else 0L,
                        moodTag = "Live Catalog",
                        accentHex = palette.first,
                        secondaryHex = palette.second
                    )
                }.getOrNull()
            }
            val cleanParsed = parsed.filter {
                !isDisallowedUnofficialVersion("${it.title} ${it.artist}", query, "")
            }
            val finalParsed = if (cleanParsed.isNotEmpty()) cleanParsed else parsed
            if (finalParsed.isNotEmpty()) return@withContext finalParsed.take(18)
        }
        emptyList()
    }

    suspend fun fetchPicksForMood(query: String, moodLabel: String): List<Track> = withContext(Dispatchers.IO) {
        val tokens = query.split(" ").filter { it.length > 2 }.take(3)
        if (tokens.size <= 1) {
            searchDualMarket(query, limitPerMarket = 20).map { it.copy(moodTag = moodLabel) }
        } else {
            coroutineScope {
                val jobs = tokens.map { token ->
                    async { searchItunes(token, country = "ID", limit = 10) }
                }
                jobs.flatMap { it.await() }
                    .distinctBy { it.id }
                    .map { it.copy(moodTag = moodLabel) }
                    .take(24)
            }
        }
    }

    suspend fun fetchArtistProfile(artistName: String): ArtistProfileData = withContext(Dispatchers.IO) {
        val tracks = searchDualMarket(artistName, limitPerMarket = 20)
            .filter { it.artist.contains(artistName.split(",", "&").first().trim(), ignoreCase = true) }
            .ifEmpty { searchDualMarket(artistName, limitPerMarket = 12) }
        val albums = tracks.mapNotNull { it.album.takeIf(String::isNotBlank) }.distinct().take(8)
        ArtistProfileData(
            artistName = artistName,
            topTracks = tracks.take(15),
            albums = albums,
            artworkUrl = tracks.firstOrNull()?.coverUrl
        )
    }

    /**
     * Resolves a locked [Track.videoId] for any track:
     * - If [track.videoId] or `"yt_<id>"` is already present, returns it immediately (no text re-search).
     * - Otherwise (e.g. Apple RSS chart card), runs ONE strict search
     *   `"${track.artist} - ${track.title} Official Audio"` with duration > 60s + artist match
     *   and caches the locked ID for the session.
     */
    suspend fun resolveOrLockVideoId(track: Track): String? = withContext(Dispatchers.IO) {
        val existing = track.videoId?.trim()?.takeIf { it.isNotBlank() }
            ?: track.id.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")?.takeIf { it.isNotBlank() }
            ?: resolvedVideoIdCache.get(track.id)?.takeIf { it.isNotBlank() }
        if (!existing.isNullOrBlank()) {
            resolvedVideoIdCache.put(track.id, existing)
            return@withContext existing
        }

        val visitorData = withTimeoutOrNull(1_500L) { fetchYouTubeVisitorData() }
        val chosen = searchYouTubeMusicWebRemix(track, visitorData).firstOrNull()
            ?: findVideoIdViaPipedOrInvidious(track, suffix = "Official Audio")
        if (!chosen.isNullOrBlank()) {
            resolvedVideoIdCache.put(track.id, chosen)
        }
        chosen
    }

    /**
     * Single-Door On-Demand Audio Extraction bound 100% to 1 Track = 1 [videoId]:
     * 1. Tier 1 Local Device Audio
     * 2. Tier 2 Verified Offline Cache
     * 3. Lock/Retrieve exact [videoId]
     * 4. Tier 3a InnerTube (`ANDROID_MUSIC` / `IOS_MUSIC` + fallbacks) on that exact [videoId]
     * 5. Tier 3b Piped / Invidious mirrors (strict 4s timeout per mirror) on that exact [videoId]
     */
    suspend fun resolvePlayableAudioUrl(
        track: Track,
        quality: AudioQuality = AudioQuality.HIGH,
        offlineUri: String? = null,
        offlineDownloadQuality: OfflineDownloadQuality? = null
    ): ResolvedStream = withContext(Dispatchers.IO) {
        // Tier 1: Device Local Audio
        val rawLocal = track.localUri?.trim()
        if ((track.isLocalAudio || rawLocal?.startsWith("local:") == true) && !rawLocal.isNullOrBlank()) {
            val normalizedLocal = if (rawLocal.startsWith("local:")) rawLocal.removePrefix("local:") else rawLocal
            val localCodec = when {
                normalizedLocal.contains(".flac", ignoreCase = true) -> "FLAC"
                normalizedLocal.contains(".wav", ignoreCase = true) -> "WAV"
                normalizedLocal.contains(".ogg", ignoreCase = true) -> "OGG"
                normalizedLocal.contains(".m4a", ignoreCase = true) -> "AAC"
                else -> "MP3"
            }
            val localRate = if (localCodec == "FLAC" || localCodec == "WAV") 48000 else 44100
            return@withContext ResolvedStream(
                url = normalizedLocal,
                isFullStream = true,
                durationMs = track.durationMs,
                tier = AudioStreamTier.TIER1_LOCAL,
                bitrateKbps = if (localCodec == "FLAC" || localCodec == "WAV") 1411 else 320,
                codec = localCodec,
                sampleRateHz = localRate
            )
        }

        // Tier 2: Verified Offline File
        if (!offlineUri.isNullOrBlank()) {
            return@withContext ResolvedStream(
                url = offlineUri,
                isFullStream = true,
                durationMs = track.durationMs,
                tier = AudioStreamTier.TIER2_OFFLINE_CACHE,
                bitrateKbps = quality.targetKbps,
                codec = if (offlineUri.contains("webm", ignoreCase = true)) "OPUS" else "AAC",
                sampleRateHz = if (offlineUri.contains("webm", ignoreCase = true)) 48000 else 44100
            )
        }

        val wasPreLocked = !track.videoId.isNullOrBlank() || track.id.startsWith("yt_")
        val lockedVideoId = withTimeoutOrNull(6_000L) { resolveOrLockVideoId(track) }

        if (!lockedVideoId.isNullOrBlank()) {
            val vidCacheKey = if (offlineDownloadQuality != null) {
                "vid_${lockedVideoId}_dl_${offlineDownloadQuality.code}"
            } else {
                "vid_${lockedVideoId}_${quality.code}"
            }
            streamCache.get(vidCacheKey)?.let { cached ->
                val fresh = (System.currentTimeMillis() - cached.cachedAtMs) <= STREAM_CACHE_TTL_MS
                if (fresh && !cached.stream.url.isNullOrBlank()) {
                    return@withContext cached.stream
                } else if (!fresh) {
                    streamCache.remove(vidCacheKey)
                }
            }

            val candidates = extractStreamsByLockedVideoId(
                track = track,
                videoId = lockedVideoId,
                quality = quality,
                skipStrictMetadataReject = wasPreLocked,
                offlineDownloadQuality = offlineDownloadQuality
            )
            val primary = candidates.firstOrNull()
            if (primary != null) {
                val resolved = ResolvedStream(
                    url = primary.url,
                    isFullStream = true,
                    durationMs = primary.durationMs.takeIf { it > 60_000L } ?: track.durationMs,
                    tier = AudioStreamTier.TIER3_FULL_STREAM,
                    bitrateKbps = primary.bitrateKbps,
                    codec = primary.codec,
                    sampleRateHz = primary.sampleRateHz,
                    userAgent = primary.userAgent,
                    useBrowserReferer = primary.useBrowserReferer,
                    fallbackCandidates = candidates,
                    permanentMediaId = lockedVideoId,
                    permanentSourceType = "YOUTUBE"
                )
                streamCache.put(vidCacheKey, CachedResolvedStream(resolved, System.currentTimeMillis()))
                return@withContext resolved
            }

            // InnerTube & Mirrors failed for this lockedVideoId — return permanentMediaId so Tier 3 WebView Bridge / JioSaavn fallback can run
            return@withContext ResolvedStream(
                url = null,
                isFullStream = false,
                durationMs = track.durationMs,
                tier = AudioStreamTier.TIER3_FULL_STREAM,
                bitrateKbps = 0,
                permanentMediaId = lockedVideoId,
                permanentSourceType = "YOUTUBE"
            )
        }

        // Only if zero videoId could be resolved from track metadata, fall back to strict JioSaavn match
        val saavn = withTimeoutOrNull(5_000L) {
            runCatching { resolveViaJioSaavn(track, quality, offlineDownloadQuality) }.getOrNull()
        }
        if (saavn != null && !saavn.url.isNullOrBlank()) {
            return@withContext saavn
        }

        ResolvedStream(
            url = null,
            isFullStream = false,
            durationMs = track.durationMs,
            tier = AudioStreamTier.TIER3_FULL_STREAM,
            bitrateKbps = 0
        )
    }

    suspend fun resolveAudioViaJioSaavnFallback(
        track: Track,
        quality: AudioQuality = AudioQuality.HIGH,
        offlineDownloadQuality: OfflineDownloadQuality? = null
    ): ResolvedStream? = withTimeoutOrNull(5_000L) {
        runCatching { resolveViaJioSaavn(track, quality, offlineDownloadQuality) }.getOrNull()
    }

    /**
     * Pulls pure audio streams (audio/mp4 or opus) for a single locked [videoId]:
     * 1. YouTube Music InnerTube (`ANDROID_MUSIC`, `IOS_MUSIC`, plus resilient profiles)
     * 2. Piped & Invidious mirrors (`/streams/{videoId}` & `/api/v1/videos/{videoId}`) with strict timeout.
     */
    private suspend fun extractStreamsByLockedVideoId(
        track: Track,
        videoId: String,
        quality: AudioQuality,
        skipStrictMetadataReject: Boolean,
        offlineDownloadQuality: OfflineDownloadQuality? = null
    ): List<StreamCandidate> = withContext(Dispatchers.IO) {
        val visitorData = withTimeoutOrNull(1_200L) { fetchYouTubeVisitorData() }
        val collected = mutableListOf<StreamCandidate>()

        // Step 1: Primary InnerTube Music clients (ANDROID_MUSIC & IOS_MUSIC + ANDROID_VR) in parallel (5.5s cap)
        val primaryProfiles = auvalysPlayerProfiles.take(3)
        val primaryResults = withTimeoutOrNull(5_500L) {
            coroutineScope {
                primaryProfiles.map { profile ->
                    async {
                        withTimeoutOrNull(4_500L) {
                            fetchPlayerStreamWithProfile(
                                track = track,
                                videoId = videoId,
                                profile = profile,
                                quality = quality,
                                visitorData = visitorData,
                                allowDurationToleranceFallback = skipStrictMetadataReject,
                                skipStrictMetadataReject = skipStrictMetadataReject,
                                offlineDownloadQuality = offlineDownloadQuality
                            )
                        }
                    }
                }.mapNotNull { it.await() }
            }
        }.orEmpty()
        primaryResults.forEach { res ->
            val u = res.url
            if (!u.isNullOrBlank()) {
                collected += StreamCandidate(
                    url = u,
                    userAgent = res.userAgent,
                    useBrowserReferer = res.useBrowserReferer,
                    bitrateKbps = res.bitrateKbps,
                    codec = res.codec,
                    sampleRateHz = res.sampleRateHz,
                    durationMs = res.durationMs,
                    sourceLabel = "InnerTube",
                    permanentMediaId = videoId,
                    permanentSourceType = "YOUTUBE"
                )
            }
            collected += res.fallbackCandidates.map {
                it.copy(permanentMediaId = videoId, permanentSourceType = "YOUTUBE")
            }
        }

        // Step 1b: Remaining InnerTube profiles in parallel (capped at 5s total) if primary yielded none
        if (collected.isEmpty()) {
            val backupResults = withTimeoutOrNull(5_000L) {
                coroutineScope {
                    auvalysPlayerProfiles.drop(3).map { profile ->
                        async {
                            withTimeoutOrNull(4_000L) {
                                fetchPlayerStreamWithProfile(
                                    track = track,
                                    videoId = videoId,
                                    profile = profile,
                                    quality = quality,
                                    visitorData = visitorData,
                                    allowDurationToleranceFallback = skipStrictMetadataReject,
                                    skipStrictMetadataReject = skipStrictMetadataReject,
                                    offlineDownloadQuality = offlineDownloadQuality
                                )
                            }
                        }
                    }.mapNotNull { it.await() }
                }
            }.orEmpty()
            backupResults.forEach { res ->
                val u = res.url
                if (!u.isNullOrBlank()) {
                    collected += StreamCandidate(
                        url = u,
                        userAgent = res.userAgent,
                        useBrowserReferer = res.useBrowserReferer,
                        bitrateKbps = res.bitrateKbps,
                        codec = res.codec,
                        sampleRateHz = res.sampleRateHz,
                        durationMs = res.durationMs,
                        sourceLabel = "InnerTubeBackup",
                        permanentMediaId = videoId,
                        permanentSourceType = "YOUTUBE"
                    )
                }
                collected += res.fallbackCandidates.map {
                    it.copy(permanentMediaId = videoId, permanentSourceType = "YOUTUBE")
                }
            }
        }

        // Step 2: Same-videoId Piped & Invidious mirrors (strict 6s total cap)
        if (collected.size < 2) {
            val mirrorCands = withTimeoutOrNull(6_000L) {
                fetchPipedAndInvidiousStreamsByVideoId(
                    videoId = videoId,
                    track = track,
                    quality = quality,
                    offlineDownloadQuality = offlineDownloadQuality
                )
            }.orEmpty()
            collected += mirrorCands.map {
                it.copy(permanentMediaId = videoId, permanentSourceType = "YOUTUBE")
            }
        }

        val distinctValid = collected
            .filter { it.url.startsWith("https://") }
            .distinctBy { it.url }
        if (offlineDownloadQuality != null) {
            sortAudioCandidatesByQuality(distinctValid, quality, offlineDownloadQuality)
        } else {
            distinctValid
        }
    }

    suspend fun resolveMvStreams(track: Track): List<MvStreamCandidate> = withContext(Dispatchers.IO) {
        val cleanTitleQuery = cleanTrackTitle(track.title)
        val primaryArtist = extractPrimaryArtist(track.artist)
        val query = "$primaryArtist $cleanTitleQuery Official Music Video".trim()
        val encoded = java.net.URLEncoder.encode(query, "UTF-8")

        val pipedMirrors = listOf(
            "https://pipedapi.kavin.rocks",
            "https://pipedapi.adminforge.de",
            "https://api.piped.private.coffee"
        )

        val candidates = mutableListOf<MvStreamCandidate>()
        for (base in pipedMirrors) {
            if (candidates.size >= 5) break
            val searchBody = runCatching {
                val resp = audioStreamService.getByUrl("$base/search?q=$encoded&filter=videos")
                if (resp.isSuccessful) resp.body()?.string() else null
            }.getOrNull() ?: continue

            val root = runCatching { NoctyHttp.json.parseToJsonElement(searchBody).asObj() }.getOrNull() ?: continue
            val items = root["items"].asArr() ?: continue

            val matchedIds = items.mapNotNull { el ->
                runCatching {
                    val obj = el.asObj() ?: return@mapNotNull null
                    val urlPath = obj["url"].asStr().orEmpty()
                    val videoId = urlPath.substringAfter("v=", "").substringBefore("&").ifBlank {
                        urlPath.substringAfterLast("/").ifBlank { return@mapNotNull null }
                    }
                    val candTitle = obj["title"].asStr().orEmpty()
                    val uploader = obj["uploaderName"].asStr().orEmpty()
                    val dur = obj["duration"].asIntOrNull() ?: 0
                    if (dur in 1..45) return@mapNotNull null
                    var score = 0
                    if (candTitle.contains(cleanTitleQuery, ignoreCase = true)) score += 45
                    if (primaryArtist.isNotBlank() && (uploader.contains(primaryArtist, ignoreCase = true) || candTitle.contains(primaryArtist, ignoreCase = true))) {
                        score += 35
                    }
                    if (candTitle.contains("official", ignoreCase = true) || candTitle.contains("mv", ignoreCase = true) || candTitle.contains("music video", ignoreCase = true)) {
                        score += 20
                    }
                    Triple(score, videoId, candTitle.ifBlank { track.title })
                }.getOrNull()
            }.sortedByDescending { it.first }.take(5)

            for ((_, videoId, videoLabel) in matchedIds) {
                if (candidates.size >= 5) break
                val streamsBody = runCatching {
                    val resp = audioStreamService.getByUrl("$base/streams/$videoId")
                    if (resp.isSuccessful) resp.body()?.string() else null
                }.getOrNull() ?: continue

                val streamsJson = runCatching { NoctyHttp.json.parseToJsonElement(streamsBody).asObj() }.getOrNull() ?: continue
                val videoStreams = streamsJson["videoStreams"].asArr()
                val bestVideo = videoStreams?.mapNotNull { st ->
                    runCatching {
                        val stObj = st.asObj() ?: return@mapNotNull null
                        val mime = stObj["mimeType"].asStr().orEmpty().lowercase()
                        val codec = stObj["codec"].asStr().orEmpty().lowercase()
                        val url = stObj["url"].asStr().forceHttps() ?: return@mapNotNull null
                        if (!url.startsWith("https://")) return@mapNotNull null
                        val qualityLabel = stObj["quality"].asStr().orEmpty()
                        val videoOnly = stObj["videoOnly"].asBoolOrNull() ?: true
                        if (!mime.contains("mp4") && !mime.contains("webm")) return@mapNotNull null
                        val isH264 = mime.contains("avc1") || codec.contains("avc1") || mime.contains("mp4")
                        val isAv1 = codec.contains("av01") || mime.contains("av01")
                        val rank = when {
                            !videoOnly && qualityLabel.contains("720") && isH264 -> 110
                            !videoOnly && qualityLabel.contains("480") && isH264 -> 102
                            !videoOnly && qualityLabel.contains("360") && isH264 -> 95
                            !videoOnly -> 85
                            videoOnly && qualityLabel.contains("720") && isH264 && !isAv1 -> 78
                            videoOnly && qualityLabel.contains("480") && isH264 && !isAv1 -> 70
                            mime.contains("mp4") && !isAv1 -> 55
                            else -> 20
                        }
                        Triple(rank, url, qualityLabel.ifBlank { "480p" })
                    }.getOrNull()
                }?.maxByOrNull { it.first }

                val hlsUrl = streamsJson["hls"].asStr().forceHttps()?.takeIf { it.startsWith("https://") }
                if (bestVideo != null) {
                    candidates += MvStreamCandidate(
                        url = bestVideo.second,
                        label = videoLabel,
                        qualityLabel = bestVideo.third,
                        sourceName = base.removePrefix("https://")
                    )
                } else if (hlsUrl != null) {
                    candidates += MvStreamCandidate(
                        url = hlsUrl,
                        label = videoLabel,
                        qualityLabel = "HLS Auto",
                        sourceName = base.removePrefix("https://")
                    )
                }
            }
            if (candidates.size >= 3) break
        }

        // Top up via InnerTube Search + Player if Piped returned fewer than 3
        if (candidates.size < 3) {
            val mvIds = searchMvVideoIdsInnerTube(track).ifEmpty {
                listOfNotNull(findVideoIdViaPipedOrInvidious(track, suffix = "Official Music Video"))
            }
            for (vid in mvIds.take(5)) {
                if (candidates.size >= 5) break
                fetchInnerTubeMvCandidate(vid, track.title)?.let { cand ->
                    if (candidates.none { it.url == cand.url }) {
                        candidates += cand
                    }
                }
            }
        }

        // Last-mile Invidious MV fallback (formatStreams MP4 or hlsUrl)
        if (candidates.size < 2) {
            val invHosts = listOf("https://inv.nadeko.net", "https://invidious.nerdvpn.de")
            val mvVid = searchMvVideoIdsInnerTube(track).firstOrNull()
                ?: findVideoIdViaPipedOrInvidious(track, suffix = "Official Music Video")
            if (!mvVid.isNullOrBlank()) {
                for (host in invHosts) {
                    if (candidates.size >= 4) break
                    runCatching {
                        val resp = audioStreamService.getByUrl("$host/api/v1/videos/$mvVid")
                        if (!resp.isSuccessful) return@runCatching
                        val body = resp.body()?.string() ?: return@runCatching
                        val root = NoctyHttp.json.parseToJsonElement(body).asObj() ?: return@runCatching
                        val label = root["title"].asStr()?.takeIf { it.isNotBlank() } ?: track.title
                        val formatUrl = root["formatStreams"].asArr()?.mapNotNull { el ->
                            val obj = el.asObj() ?: return@mapNotNull null
                            val type = obj["type"].asStr().orEmpty().lowercase()
                            val url = obj["url"].asStr().forceHttps() ?: return@mapNotNull null
                            if (!type.contains("mp4") || !url.startsWith("https://")) return@mapNotNull null
                            val ql = obj["qualityLabel"].asStr().orEmpty()
                            val rank = if (ql.contains("720")) 2 else 1
                            Triple(rank, url, ql.ifBlank { "360p" })
                        }?.maxByOrNull { it.first }
                        val hlsUrl = root["hlsUrl"].asStr().forceHttps()?.takeIf { it.startsWith("https://") }
                        if (formatUrl != null) {
                            candidates += MvStreamCandidate(
                                url = formatUrl.second,
                                label = label,
                                qualityLabel = formatUrl.third,
                                sourceName = host.removePrefix("https://")
                            )
                        } else if (hlsUrl != null) {
                            candidates += MvStreamCandidate(
                                url = hlsUrl,
                                label = label,
                                qualityLabel = "HLS Auto",
                                sourceName = host.removePrefix("https://")
                            )
                        }
                    }
                }
            }
        }

        candidates.distinctBy { it.url }.take(5)
    }

    fun clearStreamCache() {
        streamCache.evictAll()
        resolvedVideoIdCache.evictAll()
        cachedVisitorData = null
    }

    fun evictStreamCacheForTrack(trackId: String, videoId: String? = null) {
        AudioQuality.entries.forEach { q ->
            streamCache.remove("${trackId}_${q.code}")
            val resolvedVid = videoId?.takeIf { it.isNotBlank() }
                ?: trackId.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")
                ?: resolvedVideoIdCache.get(trackId)
            if (!resolvedVid.isNullOrBlank()) {
                streamCache.remove("vid_${resolvedVid}_${q.code}")
            }
        }
    }

    private suspend fun searchItunes(query: String, country: String, limit: Int): List<Track> = withContext(Dispatchers.IO) {
        val body = runCatching {
            val response = itunesService.searchSongs(term = query, country = country, limit = limit)
            if (response.isSuccessful) response.body()?.string() else null
        }.getOrNull() ?: return@withContext emptyList()

        val root = runCatching { NoctyHttp.json.parseToJsonElement(body).asObj() }.getOrNull()
            ?: return@withContext emptyList()
        val results = root["results"].asArr() ?: return@withContext emptyList()

        results.mapIndexedNotNull { idx, elem ->
            runCatching {
                val obj = elem.asObj() ?: return@mapIndexedNotNull null
                val wrapperType = obj["wrapperType"].asStr().orEmpty()
                val kind = obj["kind"].asStr().orEmpty()
                if (wrapperType.isNotBlank() && wrapperType != "track") return@mapIndexedNotNull null
                if (kind.isNotBlank() && kind != "song") return@mapIndexedNotNull null

                val id = obj["trackId"].asLongOrNull()?.toString() ?: return@mapIndexedNotNull null
                val title = obj["trackName"].asStr()?.trim() ?: return@mapIndexedNotNull null
                val artist = obj["artistName"].asStr()?.trim() ?: "Unknown Artist"
                val album = obj["collectionName"].asStr()?.trim() ?: ""
                val genre = obj["primaryGenreName"].asStr()

                if (isNonMusicCategory(genre, query, title, artist)) return@mapIndexedNotNull null

                val cover = upgradeArtworkUrl(obj["artworkUrl100"].asStr())
                val durationMs = obj["trackTimeMillis"].asLongOrNull()?.coerceAtLeast(30_000L) ?: 200_000L
                val palette = paletteForIndex(idx + title.length)

                Track(
                    id = id,
                    title = title,
                    artist = artist,
                    album = album,
                    coverUrl = cover,
                    previewUrl = null,
                    durationMs = durationMs,
                    moodTag = genre ?: "Music",
                    genre = genre,
                    accentHex = palette.first,
                    secondaryHex = palette.second
                )
            }.getOrNull()
        }
    }

    private fun cleanTrackTitle(rawTitle: String): String =
        rawTitle
            .replace(Regex("\\((feat|ft|with|from).*?\\)|\\[.*?]", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s*-\\s*(remaster|live|acoustic|single|version).*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun extractPrimaryArtist(rawArtist: String): String =
        rawArtist.split(",", "&", "feat.", "ft.").firstOrNull()?.trim().orEmpty()

    private suspend fun resolveViaPiped(track: Track, quality: AudioQuality): ResolvedStream? = withContext(Dispatchers.IO) {
        val cleanTitleQuery = cleanTrackTitle(track.title)
        val primaryArtist = extractPrimaryArtist(track.artist)
        val query = "$primaryArtist $cleanTitleQuery audio".trim()
        val encoded = java.net.URLEncoder.encode(query, "UTF-8")
        val targetDurationSec = (track.durationMs / 1000L).toInt().coerceAtLeast(60)

        val pipedMirrors = listOf(
            "https://pipedapi.kavin.rocks",
            "https://pipedapi.adminforge.de",
            "https://api.piped.private.coffee"
        )

        for (base in pipedMirrors) {
            val searchBody = runCatching {
                val resp = audioStreamService.getByUrl("$base/search?q=$encoded&filter=music_songs")
                if (resp.isSuccessful) resp.body()?.string() else null
            }.getOrNull() ?: continue

            val root = runCatching { NoctyHttp.json.parseToJsonElement(searchBody).asObj() }.getOrNull() ?: continue
            val items = root["items"].asArr() ?: continue
            val bestCandidate = items.mapNotNull { el ->
                runCatching {
                    val obj = el.asObj() ?: return@mapNotNull null
                    val urlPath = obj["url"].asStr().orEmpty()
                    val videoId = urlPath.substringAfter("v=", "").substringBefore("&").ifBlank {
                        urlPath.substringAfterLast("/").ifBlank { return@mapNotNull null }
                    }
                    val candTitle = obj["title"].asStr().orEmpty()
                    val uploader = obj["uploaderName"].asStr().orEmpty()
                    val dur = obj["duration"].asIntOrNull() ?: 0
                    val isShort = obj["isShort"].asBoolOrNull() == true
                    if (isShort || dur in 1..49) return@mapNotNull null
                    if (!passesStrictTrackMatching(candTitle, uploader, dur, track)) return@mapNotNull null

                    var score = 0
                    if (candTitle.contains(cleanTitleQuery, ignoreCase = true)) score += 50
                    if (primaryArtist.isNotBlank() && (uploader.contains(primaryArtist, ignoreCase = true) || candTitle.contains(primaryArtist, ignoreCase = true))) {
                        score += 40
                    }
                    val diffSec = kotlin.math.abs(dur - targetDurationSec)
                    if (diffSec <= 6) score += 35 else if (diffSec <= 12) score += 20
                    Triple(score, videoId, dur * 1000L)
                }.getOrNull()
            }.maxByOrNull { it.first } ?: continue

            if (bestCandidate.first < 45) continue

            val streamsBody = runCatching {
                val resp = audioStreamService.getByUrl("$base/streams/${bestCandidate.second}")
                if (resp.isSuccessful) resp.body()?.string() else null
            }.getOrNull() ?: continue

            val streamsJson = runCatching { NoctyHttp.json.parseToJsonElement(streamsBody).asObj() }.getOrNull() ?: continue
            val audioStreams = streamsJson["audioStreams"].asArr() ?: continue
            val parsedStreams = audioStreams.mapNotNull { st ->
                runCatching {
                    val stObj = st.asObj() ?: return@mapNotNull null
                    val mime = stObj["mimeType"].asStr().orEmpty().lowercase()
                    val url = stObj["url"].asStr().forceHttps() ?: return@mapNotNull null
                    if (!url.startsWith("https://")) return@mapNotNull null
                    val bitrate = stObj["bitrate"].asIntOrNull() ?: 128_000
                    val isSupported = mime.contains("audio/mp4") || mime.contains("audio/webm")
                    if (!isSupported) return@mapNotNull null
                    val codec = if (mime.contains("webm") || mime.contains("opus")) "OPUS" else "AAC"
                    val sampleRate = if (codec == "OPUS") 48000 else 44100
                    StreamCandidate(
                        url = url,
                        userAgent = "NOCTY-Android/5.0",
                        useBrowserReferer = false,
                        bitrateKbps = (bitrate / 1000).coerceIn(48, 320),
                        codec = codec,
                        sampleRateHz = sampleRate,
                        durationMs = bestCandidate.third,
                        sourceLabel = "Piped",
                        permanentMediaId = bestCandidate.second,
                        permanentSourceType = "YOUTUBE"
                    )
                }.getOrNull()
            }
            val pickedStream = sortAudioCandidatesByQuality(parsedStreams, quality).firstOrNull()

            if (pickedStream != null) {
                resolvedVideoIdCache.put(track.id, bestCandidate.second)
                return@withContext ResolvedStream(
                    url = pickedStream.url,
                    isFullStream = true,
                    durationMs = bestCandidate.third.takeIf { it > 45_000L } ?: track.durationMs,
                    tier = AudioStreamTier.TIER3_FULL_STREAM,
                    bitrateKbps = pickedStream.bitrateKbps,
                    codec = pickedStream.codec,
                    sampleRateHz = pickedStream.sampleRateHz,
                    permanentMediaId = bestCandidate.second,
                    permanentSourceType = "YOUTUBE"
                )
            }
        }
        null
    }

    private suspend fun findVideoIdViaPipedOrInvidious(track: Track, suffix: String = "Official Audio"): String? = withContext(Dispatchers.IO) {
        val cleanTitleQuery = cleanTrackTitle(track.title)
        val primaryArtist = extractPrimaryArtist(track.artist)
        val query = "$primaryArtist - $cleanTitleQuery $suffix".trim()
        val encoded = java.net.URLEncoder.encode(query, "UTF-8")

        val invidiousInstances = listOf(
            "https://inv.nadeko.net",
            "https://invidious.nerdvpn.de"
        )
        for (inst in invidiousInstances) {
            val body = withTimeoutOrNull(4_000L) {
                runCatching {
                    val resp = mirrorAudioService.getByUrl("$inst/api/v1/search?q=$encoded&type=video")
                    if (resp.isSuccessful) resp.body()?.string() else null
                }.getOrNull()
            } ?: continue
            val items = runCatching { NoctyHttp.json.parseToJsonElement(body).asArr() }.getOrNull() ?: continue
            val id = runCatching {
                items.firstOrNull { el ->
                    val obj = el.asObj() ?: return@firstOrNull false
                    val dur = obj["lengthSeconds"].asIntOrNull() ?: 0
                    val candTitle = obj["title"].asStr().orEmpty()
                    val author = obj["author"].asStr().orEmpty()
                    dur > 60 && passesStrictTrackMatching(candTitle, author, dur, track)
                }.asObj()?.get("videoId").asStr()
            }.getOrNull()
            if (!id.isNullOrBlank()) return@withContext id
        }

        val pipedSearch = withTimeoutOrNull(4_000L) {
            runCatching {
                val resp = mirrorAudioService.getByUrl("https://pipedapi.kavin.rocks/search?q=$encoded&filter=music_songs")
                if (resp.isSuccessful) resp.body()?.string() else null
            }.getOrNull()
        } ?: return@withContext null
        val root = runCatching { NoctyHttp.json.parseToJsonElement(pipedSearch).asObj() }.getOrNull() ?: return@withContext null
        val matchedItem = root["items"].asArr()?.firstOrNull { el ->
            val obj = el.asObj() ?: return@firstOrNull false
            val candTitle = obj["title"].asStr().orEmpty()
            val uploader = obj["uploaderName"].asStr().orEmpty()
            val dur = obj["duration"].asIntOrNull() ?: 0
            val isShort = obj["isShort"].asBoolOrNull() == true
            !isShort && dur > 60 && passesStrictTrackMatching(candTitle, uploader, dur, track)
        }?.asObj()
        val urlPath = matchedItem?.get("url").asStr().orEmpty()
        urlPath.substringAfter("v=", "").substringBefore("&").ifBlank {
            urlPath.substringAfterLast("/").takeIf { it.isNotBlank() }
        }
    }

    private data class AuvalysPlayerClientProfile(
        val clientName: String,
        val clientVersion: String,
        val deviceMake: String,
        val deviceModel: String,
        val osName: String,
        val osVersion: String,
        val userAgent: String,
        val headerClientName: String,
        val headerClientVersion: String,
        val androidSdkVersion: Int? = null,
        val thirdPartyEmbedUrl: String? = null,
        val useBrowserReferer: Boolean = false
    )

    private val auvalysPlayerProfiles = listOf(
        AuvalysPlayerClientProfile(
            clientName = "ANDROID_MUSIC",
            clientVersion = "7.29.52",
            deviceMake = "Google",
            deviceModel = "Pixel 8 Pro",
            osName = "Android",
            osVersion = "14",
            userAgent = "com.google.android.apps.youtube.music/7.29.52 (Linux; U; Android 14; Pixel 8 Pro) gzip",
            headerClientName = "21",
            headerClientVersion = "7.29.52",
            androidSdkVersion = 34,
            useBrowserReferer = false
        ),
        AuvalysPlayerClientProfile(
            clientName = "IOS_MUSIC",
            clientVersion = "7.29.51",
            deviceMake = "Apple",
            deviceModel = "iPhone16,2",
            osName = "iPhone",
            osVersion = "18.3.2.22D82",
            userAgent = "com.google.ios.youtubemusic/7.29.51 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
            headerClientName = "26",
            headerClientVersion = "7.29.51",
            useBrowserReferer = false
        ),
        AuvalysPlayerClientProfile(
            clientName = "ANDROID_VR",
            clientVersion = "1.60.19",
            deviceMake = "Oculus",
            deviceModel = "Quest 3",
            osName = "Android",
            osVersion = "12L",
            userAgent = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
            headerClientName = "28",
            headerClientVersion = "1.60.19",
            androidSdkVersion = 32,
            useBrowserReferer = false
        ),
        AuvalysPlayerClientProfile(
            clientName = "IOS_PRODUCER",
            clientVersion = "0.147.945",
            deviceMake = "Apple",
            deviceModel = "iPhone16,2",
            osName = "iPhone",
            osVersion = "18.3.2.22D82",
            userAgent = "com.google.ios.youtubeproducer/0.147.945 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
            headerClientName = "92",
            headerClientVersion = "0.147.945",
            useBrowserReferer = false
        ),
        AuvalysPlayerClientProfile(
            clientName = "ANDROID_TESTSUITE",
            clientVersion = "1.9",
            deviceMake = "Google",
            deviceModel = "Pixel 8 Pro",
            osName = "Android",
            osVersion = "14",
            userAgent = "com.google.android.youtube/1.9 (Linux; U; Android 14; Pixel 8 Pro) gzip",
            headerClientName = "30",
            headerClientVersion = "1.9",
            androidSdkVersion = 34,
            useBrowserReferer = false
        ),
        AuvalysPlayerClientProfile(
            clientName = "VISIONOS",
            clientVersion = "1.02",
            deviceMake = "Apple",
            deviceModel = "RealityDevice17,1",
            osName = "visionOS",
            osVersion = "26.5.23O471",
            userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15",
            headerClientName = "101",
            headerClientVersion = "1.02",
            useBrowserReferer = true
        ),
        AuvalysPlayerClientProfile(
            clientName = "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
            clientVersion = "2.0",
            deviceMake = "Samsung",
            deviceModel = "SmartTV",
            osName = "Tizen",
            osVersion = "6.5",
            userAgent = "Mozilla/5.0 (SMART-TV; Linux; Tizen 6.5) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/94.0.4606.31 TV Safari/537.36",
            headerClientName = "85",
            headerClientVersion = "2.0",
            thirdPartyEmbedUrl = "https://www.youtube.com/",
            useBrowserReferer = true
        )
    )

    private suspend fun fetchYouTubeVisitorData(): String? = withContext(Dispatchers.IO) {
        cachedVisitorData?.takeIf { it.isNotBlank() }?.let { return@withContext it }

        runCatching {
            val payload = buildJsonObject {
                put("context", buildJsonObject {
                    put("client", buildJsonObject {
                        put("clientName", "WEB_REMIX")
                        put("clientVersion", "1.20260707.12.00")
                        put("gl", "ID")
                        put("hl", "id")
                    })
                })
            }.toString()

            val req = Request.Builder()
                .url("https://music.youtube.com/youtubei/v1/visitor_id?prettyPrint=false")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("X-YouTube-Client-Name", "67")
                .header("X-YouTube-Client-Version", "1.20260707.12.00")
                .header("Origin", "https://music.youtube.com")
                .header("Referer", "https://music.youtube.com/")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                .build()

            val body = NoctyHttp.client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            } ?: return@runCatching null

            val root = NoctyHttp.json.parseToJsonElement(body).asObj() ?: return@runCatching null
            val visitor = root["responseContext"].asObj()
                ?.get("visitorData").asStr()
                ?.trim()
                ?.takeIf { it.isNotBlank() }
            if (visitor != null) {
                cachedVisitorData = visitor
            }
            visitor
        }.getOrNull()
    }

    private suspend fun searchYouTubeMusicWebRemix(track: Track, visitorData: String?): List<String> = withContext(Dispatchers.IO) {
        val cleanTitleQuery = cleanTrackTitle(track.title)
        val primaryArtist = extractPrimaryArtist(track.artist)
        val baseQuery = "$cleanTitleQuery $primaryArtist".trim().ifBlank { "${track.title} ${track.artist}".trim() }
        val officialAudioQuery = "$baseQuery official audio".trim()

        val songFiltered = executeWebRemixSearch(
            track = track,
            searchQuery = officialAudioQuery,
            cleanTitleQuery = cleanTitleQuery,
            primaryArtist = primaryArtist,
            visitorData = visitorData,
            paramsFilter = "EgWKAQIIAWoKEAMQBBAJEAoQBQ=="
        )
        if (songFiltered.isNotEmpty()) return@withContext songFiltered

        val fallbackFiltered = executeWebRemixSearch(
            track = track,
            searchQuery = baseQuery,
            cleanTitleQuery = cleanTitleQuery,
            primaryArtist = primaryArtist,
            visitorData = visitorData,
            paramsFilter = "EgWKAQIIAWoKEAMQBBAJEAoQBQ=="
        )
        if (fallbackFiltered.isNotEmpty()) return@withContext fallbackFiltered

        executeWebRemixSearch(
            track = track,
            searchQuery = officialAudioQuery,
            cleanTitleQuery = cleanTitleQuery,
            primaryArtist = primaryArtist,
            visitorData = visitorData,
            paramsFilter = null
        )
    }

    private fun executeWebRemixSearch(
        track: Track,
        searchQuery: String,
        cleanTitleQuery: String,
        primaryArtist: String,
        visitorData: String?,
        paramsFilter: String?
    ): List<String> {
        return runCatching {
            val payload = buildJsonObject {
                put("context", buildJsonObject {
                    put("client", buildJsonObject {
                        put("clientName", "WEB_REMIX")
                        put("clientVersion", "1.20260707.12.00")
                        put("gl", "ID")
                        put("hl", "id")
                    })
                })
                put("query", searchQuery)
                if (!paramsFilter.isNullOrBlank()) {
                    put("params", paramsFilter)
                }
            }.toString()

            val reqBuilder = Request.Builder()
                .url("https://music.youtube.com/youtubei/v1/search?prettyPrint=false")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("X-YouTube-Client-Name", "67")
                .header("X-YouTube-Client-Version", "1.20260707.12.00")
                .header("Origin", "https://music.youtube.com")
                .header("Referer", "https://music.youtube.com/")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
            if (!visitorData.isNullOrBlank()) {
                reqBuilder.header("X-Goog-Visitor-Id", visitorData)
            }

            val body = NoctyHttp.client.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            } ?: return@runCatching emptyList()

            val root = NoctyHttp.json.parseToJsonElement(body).asObj() ?: return@runCatching emptyList()
            val rawRenderers = mutableListOf<Pair<JsonObject, Int>>()
            collectRendererNodes(root, rawRenderers)

            val hasExactDuration = track.durationMs > 30_000L && track.durationMs != 205_000L
            val candidates = mutableListOf<Pair<Int, String>>()

            // Iterate top parsed results and apply Strict Official Track Matching (>60s)
            for ((renderer, baseBonus) in rawRenderers.take(12)) {
                val vid = extractVideoIdFromRenderer(renderer) ?: continue
                val allText = extractRunsText(renderer)
                if (isDisallowedUnofficialVersion(allText, track.title, track.artist)) {
                    continue
                }
                if (!strictArtistMatches(allText, track.artist)) {
                    continue
                }

                val candDurMs = parseDurationMsFromText(allText)
                if (candDurMs != null && candDurMs <= 60_000L) {
                    continue
                }
                if (hasExactDuration && candDurMs != null) {
                    val deltaMs = kotlin.math.abs(candDurMs - track.durationMs)
                    if (deltaMs > STRICT_DURATION_TOLERANCE_MS) continue
                }

                val lower = allText.lowercase()
                val lowerArtist = primaryArtist.lowercase()
                var score = baseBonus
                if (cleanTitleQuery.isNotBlank() && lower.contains(cleanTitleQuery.lowercase())) score += 55
                if (lowerArtist.isNotBlank() && lower.contains(lowerArtist)) score += 45
                if (lowerArtist.isNotBlank() && lower.contains("$lowerArtist - topic")) score += 95
                if (lower.contains("official audio")) score += 70
                if (lower.contains("provided to youtube")) score += 65
                if (lower.contains("music_video_type_atv") || lower.contains("song")) score += 25
                if (hasExactDuration && candDurMs != null) {
                    val deltaMs = kotlin.math.abs(candDurMs - track.durationMs)
                    when {
                        deltaMs <= 4_000L -> score += 85
                        deltaMs <= STRICT_DURATION_TOLERANCE_MS -> score += 40
                    }
                }
                candidates += score to vid
                if (candidates.size >= 5) break
            }

            candidates
                .sortedByDescending { it.first }
                .map { it.second }
                .distinct()
                .take(5)
        }.getOrElse { emptyList() }
    }

    private fun collectRendererNodes(
        element: JsonElement,
        out: MutableList<Pair<JsonObject, Int>>
    ) {
        when (element) {
            is JsonObject -> {
                element["musicCardShelfRenderer"].asObj()?.let { out += it to 35 }
                element["musicResponsiveListItemRenderer"].asObj()?.let { out += it to 20 }
                element.values.forEach { child -> collectRendererNodes(child, out) }
            }
            is JsonArray -> {
                element.forEach { child -> collectRendererNodes(child, out) }
            }
            else -> Unit
        }
    }

    private fun parseDurationMsFromText(text: String): Long? {
        if (text.isBlank()) return null
        val hmsMatch = Regex("\\b(\\d{1,2}):(\\d{2}):(\\d{2})\\b").findAll(text).lastOrNull()
        if (hmsMatch != null) {
            val hrs = hmsMatch.groupValues[1].toLongOrNull() ?: 0L
            val mins = hmsMatch.groupValues[2].toLongOrNull() ?: 0L
            val secs = hmsMatch.groupValues[3].toLongOrNull() ?: 0L
            val totalMs = (hrs * 3600L + mins * 60L + secs) * 1000L
            if (totalMs > 30_000L) return totalMs
        }
        val msMatch = Regex("\\b(\\d{1,2}):(\\d{2})\\b").findAll(text).lastOrNull()
        if (msMatch != null) {
            val mins = msMatch.groupValues[1].toLongOrNull() ?: 0L
            val secs = msMatch.groupValues[2].toLongOrNull() ?: 0L
            val totalMs = (mins * 60L + secs) * 1000L
            if (totalMs > 30_000L) return totalMs
        }
        val wordMatch = Regex(
            "(\\d{1,2})\\s*(?:minutes?|mins?|menit)\\D{0,6}(\\d{1,2})\\s*(?:seconds?|secs?|detik)",
            RegexOption.IGNORE_CASE
        ).findAll(text).lastOrNull()
        if (wordMatch != null) {
            val mins = wordMatch.groupValues[1].toLongOrNull() ?: 0L
            val secs = wordMatch.groupValues[2].toLongOrNull() ?: 0L
            val totalMs = (mins * 60L + secs) * 1000L
            if (totalMs > 30_000L) return totalMs
        }
        return null
    }

    private fun strictArtistMatches(
        candidateText: String,
        targetArtist: String
    ): Boolean {
        val cleanArtist = extractPrimaryArtist(targetArtist)
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleanArtist.isBlank() ||
            cleanArtist == "unknown artist" ||
            cleanArtist == "independent artist" ||
            cleanArtist == "device audio"
        ) {
            return true
        }
        val candNorm = candidateText
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
        if (candNorm.contains(cleanArtist)) return true
        val tokens = cleanArtist.split(" ").filter { it.length >= 3 }
        if (tokens.isEmpty()) return candNorm.contains(cleanArtist)
        val matched = tokens.count { tok -> candNorm.contains(tok) }
        return matched >= ((tokens.size + 1) / 2).coerceAtLeast(1)
    }

    private fun passesStrictTrackMatching(
        candidateTitle: String,
        candidateArtist: String,
        candidateDurationSec: Int,
        targetTrack: Track,
        candidateTagsText: String = ""
    ): Boolean {
        val combinedText = "$candidateTitle $candidateArtist $candidateTagsText"
        if (isDisallowedUnofficialVersion(combinedText, targetTrack.title, targetTrack.artist)) {
            return false
        }
        if (candidateDurationSec in 1..49 && targetTrack.durationMs > 55_000L) {
            return false
        }
        if (!strictArtistMatches(combinedText, targetTrack.artist)) {
            return false
        }
        val hasExactDuration = targetTrack.durationMs > 30_000L && targetTrack.durationMs != 205_000L
        if (hasExactDuration && candidateDurationSec > 0) {
            val deltaMs = kotlin.math.abs(candidateDurationSec * 1000L - targetTrack.durationMs)
            if (deltaMs > STRICT_DURATION_TOLERANCE_MS) {
                return false
            }
        }
        val cleanTargetTitle = cleanTrackTitle(targetTrack.title)
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        val candTitleNorm = candidateTitle
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
        if (cleanTargetTitle.length >= 3 && !candTitleNorm.contains(cleanTargetTitle)) {
            val titleTokens = cleanTargetTitle.split(" ").filter { it.length >= 3 }
            if (titleTokens.isNotEmpty()) {
                val hits = titleTokens.count { tok -> candTitleNorm.contains(tok) }
                if (hits < ((titleTokens.size + 1) / 2)) return false
            }
        }
        return true
    }

    private fun isDisallowedUnofficialVersion(
        candidateText: String,
        userQueryTitle: String,
        userQueryArtist: String = ""
    ): Boolean {
        val q = "$userQueryTitle $userQueryArtist".lowercase()
        val t = candidateText.lowercase()
        if ((t.contains("#shorts") || t.contains("youtube shorts")) && !q.contains("shorts")) {
            return true
        }
        val badPhraseHits = listOf(
            "ai cover", "ai voice", "sped up", "sped-up", "slowed + reverb",
            "slowed reverb", "minus one", "no vocal", "without vocal",
            "lyric video", "lyrics video", "piano version", "guitar version",
            "violin version", "type beat", "re-upload", "fanmade",
            "lagu anak", "anak-anak", "nursery rhyme", "cocomelon", "baby shark", "8d audio"
        )
        if (badPhraseHits.any { phrase -> t.contains(phrase) && !q.contains(phrase) }) {
            return true
        }
        val badPattern = Regex(
            "\\b(shorts|karaoke|instrumental|cover|acoustic|remix|dj|koplo|slowed|reverb|8d|nightcore|live|kids|children|mashup|bootleg|tribute|reupload|lyrics|lirik|lofi|lo-fi|unplugged)\\b",
            RegexOption.IGNORE_CASE
        )
        return badPattern.findAll(t).any { m ->
            val word = m.value.lowercase()
            !q.contains(word)
        }
    }

    private fun sortAudioCandidatesByQuality(
        candidates: List<StreamCandidate>,
        quality: AudioQuality,
        offlineDownloadQuality: OfflineDownloadQuality? = null
    ): List<StreamCandidate> {
        if (offlineDownloadQuality != null) {
            return candidates.sortedByDescending { c ->
                when (offlineDownloadQuality) {
                    OfflineDownloadQuality.SUPER_SAVER -> {
                        val opusBonus = if (c.codec.equals("OPUS", ignoreCase = true)) 10_000 else 0
                        val lowBitrateBonus = if (c.bitrateKbps in 36..80) 4_000 else 0
                        opusBonus + lowBitrateBonus - kotlin.math.abs(c.bitrateKbps - 56)
                    }
                    OfflineDownloadQuality.STANDARD -> {
                        val bandBonus = if (c.bitrateKbps in 80..144) 4_000 else 0
                        bandBonus - kotlin.math.abs(c.bitrateKbps - 112)
                    }
                    OfflineDownloadQuality.HIGH -> {
                        val aacBonus = if (c.codec.equals("AAC", ignoreCase = true)) 50 else 0
                        c.bitrateKbps + aacBonus
                    }
                }
            }
        }
        return candidates.sortedByDescending { c ->
            val codecBonus = if (c.codec.equals("AAC", ignoreCase = true)) 10_000 else 0
            val qualityScore = when (quality) {
                AudioQuality.STANDARD -> -kotlin.math.abs(c.bitrateKbps - 128)
                AudioQuality.HIGH -> -kotlin.math.abs(c.bitrateKbps - 192)
                AudioQuality.LOSSLESS -> c.bitrateKbps
            }
            codecBonus + qualityScore
        }
    }

    private fun extractVideoIdFromRenderer(obj: JsonObject): String? {
        obj["playlistItemData"].asObj()?.get("videoId").asStr()
            ?.takeIf { it.isNotBlank() }?.let { return it }

        val overlayVid = obj["overlay"].asObj()
            ?.get("musicItemThumbnailOverlayRenderer").asObj()
            ?.get("content").asObj()
            ?.get("musicPlayButtonRenderer").asObj()
            ?.get("playNavigationEndpoint").asObj()
            ?.get("watchEndpoint").asObj()
            ?.get("videoId").asStr()
        if (!overlayVid.isNullOrBlank()) return overlayVid

        val onTapVid = obj["onTap"].asObj()
            ?.get("watchEndpoint").asObj()
            ?.get("videoId").asStr()
        if (!onTapVid.isNullOrBlank()) return onTapVid

        val firstFlexRuns = obj["flexColumns"].asArr()
            ?.getOrNull(0).asObj()
            ?.get("musicResponsiveListItemFlexColumnRenderer").asObj()
            ?.get("text").asObj()
            ?.get("runs").asArr()
            .orEmpty()
        for (runEl in firstFlexRuns) {
            val vid = runEl.asObj()
                ?.get("navigationEndpoint").asObj()
                ?.get("watchEndpoint").asObj()
                ?.get("videoId").asStr()
            if (!vid.isNullOrBlank()) return vid
        }

        val titleRuns = obj["title"].asObj()?.get("runs").asArr().orEmpty()
        for (runEl in titleRuns) {
            val vid = runEl.asObj()
                ?.get("navigationEndpoint").asObj()
                ?.get("watchEndpoint").asObj()
                ?.get("videoId").asStr()
            if (!vid.isNullOrBlank()) return vid
        }

        // Never recurse across menus/buttons/nested shelf items — doing so can bind an unrelated radio/shuffle videoId.
        return null
    }

    private fun extractRunsText(element: JsonElement): String {
        val sb = StringBuilder()
        fun walk(el: JsonElement) {
            when (el) {
                is JsonObject -> {
                    (el["text"] as? JsonPrimitive)?.contentOrNull?.let { sb.append(it).append(' ') }
                    (el["videoType"] as? JsonPrimitive)?.contentOrNull?.let { sb.append(it).append(' ') }
                    el.values.forEach(::walk)
                }
                is JsonArray -> el.forEach(::walk)
                else -> Unit
            }
        }
        runCatching { walk(element) }
        return sb.toString()
    }

    private suspend fun fetchPipedAndInvidiousStreamsByVideoId(
        videoId: String,
        track: Track,
        quality: AudioQuality,
        offlineDownloadQuality: OfflineDownloadQuality? = null
    ): List<StreamCandidate> = withContext(Dispatchers.IO) {
        val out = mutableListOf<StreamCandidate>()
        val pipedMirrors = listOf(
            "https://pipedapi.kavin.rocks",
            "https://pipedapi.adminforge.de",
            "https://api.piped.private.coffee"
        )
        for (base in pipedMirrors) {
            if (out.size >= 2) break
            withTimeoutOrNull(4_000L) {
                runCatching {
                    val resp = mirrorAudioService.getByUrl("$base/streams/$videoId")
                    if (!resp.isSuccessful) return@runCatching
                    val body = resp.body()?.string() ?: return@runCatching
                    val root = NoctyHttp.json.parseToJsonElement(body).asObj() ?: return@runCatching
                    val durSec = root["duration"].asLongOrNull() ?: 0L
                    val durMs = if (durSec > 60L) durSec * 1000L else track.durationMs
                    val audioStreams = root["audioStreams"].asArr() ?: return@runCatching
                    val parsed = sortAudioCandidatesByQuality(
                        audioStreams.mapNotNull { st ->
                            val obj = st.asObj() ?: return@mapNotNull null
                            val mime = obj["mimeType"].asStr().orEmpty().lowercase()
                            val url = obj["url"].asStr().forceHttps() ?: return@mapNotNull null
                            if (!url.startsWith("https://")) return@mapNotNull null
                            if (!mime.contains("audio/mp4") && !mime.contains("audio/webm")) return@mapNotNull null
                            val bitrate = obj["bitrate"].asIntOrNull() ?: 128_000
                            val codec = if (mime.contains("webm") || mime.contains("opus")) "OPUS" else "AAC"
                            val rate = if (codec == "OPUS") 48000 else 44100
                            StreamCandidate(
                                url = url,
                                userAgent = "NOCTY-Android/5.0",
                                useBrowserReferer = false,
                                bitrateKbps = (bitrate / 1000).coerceIn(48, 320),
                                codec = codec,
                                sampleRateHz = rate,
                                durationMs = durMs,
                                sourceLabel = "Piped"
                            )
                        },
                        quality,
                        offlineDownloadQuality
                    )
                    parsed.firstOrNull()?.let { out += it }
                }
            }
        }

        val invidiousMirrors = listOf(
            "https://inv.nadeko.net",
            "https://invidious.nerdvpn.de"
        )
        for (inst in invidiousMirrors) {
            if (out.size >= 3) break
            withTimeoutOrNull(4_000L) {
                runCatching {
                    val resp = mirrorAudioService.getByUrl("$inst/api/v1/videos/$videoId")
                    if (!resp.isSuccessful) return@runCatching
                    val body = resp.body()?.string() ?: return@runCatching
                    val root = NoctyHttp.json.parseToJsonElement(body).asObj() ?: return@runCatching
                    val durSec = root["lengthSeconds"].asLongOrNull() ?: 0L
                    val durMs = if (durSec > 60L) durSec * 1000L else track.durationMs
                    val adaptive = root["adaptiveFormats"].asArr()
                    val parsedAdaptive = sortAudioCandidatesByQuality(
                        adaptive?.mapNotNull { el ->
                            val obj = el.asObj() ?: return@mapNotNull null
                            val type = obj["type"].asStr().orEmpty().lowercase()
                            if (!type.startsWith("audio/")) return@mapNotNull null
                            val url = obj["url"].asStr().forceHttps() ?: return@mapNotNull null
                            if (!url.startsWith("https://")) return@mapNotNull null
                            val bitrate = obj["bitrate"].asStr()?.toIntOrNull()
                                ?: obj["bitrate"].asIntOrNull()
                                ?: 128_000
                            val codec = if (type.contains("opus") || type.contains("webm")) "OPUS" else "AAC"
                            val rate = if (codec == "OPUS") 48000 else 44100
                            StreamCandidate(
                                url = url,
                                userAgent = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36",
                                useBrowserReferer = false,
                                bitrateKbps = (bitrate / 1000).coerceIn(48, 320),
                                codec = codec,
                                sampleRateHz = rate,
                                durationMs = durMs,
                                sourceLabel = "Invidious"
                            )
                        }.orEmpty(),
                        quality,
                        offlineDownloadQuality
                    )
                    val firstAdaptive = parsedAdaptive.firstOrNull()
                    if (firstAdaptive != null) {
                        out += firstAdaptive
                    } else {
                        val formatStreams = root["formatStreams"].asArr().orEmpty()
                        val fallbackProgressive = formatStreams.mapNotNull { el ->
                            val obj = el.asObj() ?: return@mapNotNull null
                            val url = obj["url"].asStr().forceHttps() ?: return@mapNotNull null
                            if (!url.startsWith("https://")) return@mapNotNull null
                            StreamCandidate(
                                url = url,
                                userAgent = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36",
                                useBrowserReferer = false,
                                bitrateKbps = 128,
                                codec = "AAC",
                                sampleRateHz = 44100,
                                durationMs = durMs,
                                sourceLabel = "Invidious"
                            )
                        }.firstOrNull()
                        if (fallbackProgressive != null) out += fallbackProgressive
                    }
                }
            }
        }
        out
    }

    /**
     * Same-videoId backup audio relay: tries Piped & Invidious relays with strict 4-second timeout per host.
     * Never switches to a different song/artist when [videoId] is bound.
     */
    suspend fun resolveAudioViaFallbackRelays(
        track: Track,
        quality: AudioQuality = AudioQuality.HIGH,
        offlineDownloadQuality: OfflineDownloadQuality? = null
    ): List<StreamCandidate> = withContext(Dispatchers.IO) {
        val videoId = resolveOrLockVideoId(track) ?: return@withContext emptyList()
        val candidates = mutableListOf<StreamCandidate>()

        val pipedRelays = listOf(
            "https://pipedapi.kavin.rocks",
            "https://pipedapi.adminforge.de",
            "https://api.piped.private.coffee"
        )
        for (base in pipedRelays) {
            val found = withTimeoutOrNull(4_000L) {
                runCatching {
                    val resp = mirrorAudioService.getByUrl("$base/streams/$videoId")
                    if (!resp.isSuccessful) return@runCatching null
                    val body = resp.body()?.string() ?: return@runCatching null
                    val root = NoctyHttp.json.parseToJsonElement(body).asObj() ?: return@runCatching null
                    val durSec = root["duration"].asLongOrNull() ?: 0L
                    val durMs = if (durSec > 60L) durSec * 1000L else track.durationMs
                    val audioStreams = root["audioStreams"].asArr() ?: return@runCatching null
                    sortAudioCandidatesByQuality(
                        audioStreams.mapNotNull { st ->
                            val obj = st.asObj() ?: return@mapNotNull null
                            val mime = obj["mimeType"].asStr().orEmpty().lowercase()
                            val url = obj["url"].asStr().forceHttps() ?: return@mapNotNull null
                            if (!url.startsWith("https://")) return@mapNotNull null
                            if (!mime.contains("audio/")) return@mapNotNull null
                            val bitrate = obj["bitrate"].asIntOrNull() ?: 128_000
                            val codec = if (mime.contains("webm") || mime.contains("opus")) "OPUS" else "AAC"
                            StreamCandidate(
                                url = url,
                                userAgent = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36",
                                useBrowserReferer = false,
                                bitrateKbps = (bitrate / 1000).coerceIn(48, 320),
                                codec = codec,
                                sampleRateHz = if (codec == "OPUS") 48000 else 44100,
                                durationMs = durMs,
                                sourceLabel = base.removePrefix("https://"),
                                permanentMediaId = videoId,
                                permanentSourceType = "YOUTUBE"
                            )
                        },
                        quality,
                        offlineDownloadQuality
                    )
                }.getOrNull()
            }.orEmpty()
            candidates += found.take(2)
        }

        // Invidious mirrors (4s max timeout per host)
        val invMirrors = listOf("https://inv.nadeko.net", "https://invidious.nerdvpn.de")
        for (invHost in invMirrors) {
            if (candidates.size >= 3) break
            val invFound = withTimeoutOrNull(4_000L) {
                runCatching {
                    val resp = mirrorAudioService.getByUrl("$invHost/api/v1/videos/$videoId")
                    if (!resp.isSuccessful) return@runCatching emptyList()
                    val body = resp.body()?.string() ?: return@runCatching emptyList()
                    val root = NoctyHttp.json.parseToJsonElement(body).asObj() ?: return@runCatching emptyList()
                    val durSec = root["lengthSeconds"].asLongOrNull() ?: 0L
                    val durMs = if (durSec > 60L) durSec * 1000L else track.durationMs
                    val adaptive = sortAudioCandidatesByQuality(
                        root["adaptiveFormats"].asArr().orEmpty().mapNotNull { el ->
                            val obj = el.asObj() ?: return@mapNotNull null
                            val type = obj["type"].asStr().orEmpty().lowercase()
                            if (!type.startsWith("audio/")) return@mapNotNull null
                            val url = obj["url"].asStr().forceHttps() ?: return@mapNotNull null
                            if (!url.startsWith("https://")) return@mapNotNull null
                            val bitrate = obj["bitrate"].asStr()?.toIntOrNull()
                                ?: obj["bitrate"].asIntOrNull()
                                ?: 128_000
                            val codec = if (type.contains("opus") || type.contains("webm")) "OPUS" else "AAC"
                            StreamCandidate(
                                url = url,
                                userAgent = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36",
                                useBrowserReferer = false,
                                bitrateKbps = (bitrate / 1000).coerceIn(48, 320),
                                codec = codec,
                                sampleRateHz = if (codec == "OPUS") 48000 else 44100,
                                durationMs = durMs,
                                sourceLabel = invHost.removePrefix("https://"),
                                permanentMediaId = videoId,
                                permanentSourceType = "YOUTUBE"
                            )
                        },
                        quality,
                        offlineDownloadQuality
                    )
                    if (adaptive.isNotEmpty()) adaptive else {
                        root["formatStreams"].asArr().orEmpty().mapNotNull { el ->
                            val obj = el.asObj() ?: return@mapNotNull null
                            val url = obj["url"].asStr().forceHttps() ?: return@mapNotNull null
                            if (!url.startsWith("https://")) return@mapNotNull null
                            StreamCandidate(
                                url = url,
                                userAgent = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36",
                                useBrowserReferer = false,
                                bitrateKbps = 128,
                                codec = "AAC",
                                sampleRateHz = 44100,
                                durationMs = durMs,
                                sourceLabel = invHost.removePrefix("https://"),
                                permanentMediaId = videoId,
                                permanentSourceType = "YOUTUBE"
                            )
                        }
                    }
                }.getOrElse { emptyList() }
            }.orEmpty()
            candidates += invFound.take(2)
        }

        val validDistinct = candidates
            .filter { it.url.startsWith("https://") }
            .distinctBy { it.url }
        if (offlineDownloadQuality != null) {
            sortAudioCandidatesByQuality(validDistinct, quality, offlineDownloadQuality)
        } else {
            validDistinct
        }
    }

    private suspend fun fetchPlayerStreamWithProfile(
        track: Track,
        videoId: String,
        profile: AuvalysPlayerClientProfile,
        quality: AudioQuality,
        visitorData: String?,
        allowDurationToleranceFallback: Boolean,
        skipStrictMetadataReject: Boolean = false,
        offlineDownloadQuality: OfflineDownloadQuality? = null
    ): ResolvedStream? = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildJsonObject {
                put("videoId", videoId)
                put("contentCheckOk", true)
                put("racyCheckOk", true)
                put("context", buildJsonObject {
                    put("client", buildJsonObject {
                        put("clientName", profile.clientName)
                        put("clientVersion", profile.clientVersion)
                        put("deviceMake", profile.deviceMake)
                        put("deviceModel", profile.deviceModel)
                        put("osName", profile.osName)
                        put("osVersion", profile.osVersion)
                        profile.androidSdkVersion?.let { put("androidSdkVersion", it) }
                        put("hl", "id")
                        put("gl", "ID")
                    })
                    if (!profile.thirdPartyEmbedUrl.isNullOrBlank()) {
                        put("thirdParty", buildJsonObject {
                            put("embedUrl", profile.thirdPartyEmbedUrl)
                        })
                    }
                })
            }.toString()

            val playerEndpoint = if (profile.clientName.endsWith("_MUSIC")) {
                "https://music.youtube.com/youtubei/v1/player?prettyPrint=false"
            } else {
                "https://www.youtube.com/youtubei/v1/player?prettyPrint=false"
            }

            val reqBuilder = Request.Builder()
                .url(playerEndpoint)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("User-Agent", profile.userAgent)
                .header("X-YouTube-Client-Name", profile.headerClientName)
                .header("X-YouTube-Client-Version", profile.headerClientVersion)
            if (profile.useBrowserReferer) {
                reqBuilder
                    .header("Origin", "https://www.youtube.com")
                    .header("Referer", profile.thirdPartyEmbedUrl ?: "https://www.youtube.com/")
            }
            if (!visitorData.isNullOrBlank()) {
                reqBuilder.header("X-Goog-Visitor-Id", visitorData)
            }

            val respBody = NoctyHttp.client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG_AUDIO, "client=${profile.clientName} videoId=$videoId http=${resp.code}")
                    null
                } else {
                    resp.body?.string()
                }
            } ?: return@runCatching null

            val root = NoctyHttp.json.parseToJsonElement(respBody).asObj() ?: return@runCatching null
            val playability = root["playabilityStatus"].asObj()
            val playStatus = playability?.get("status").asStr() ?: "UNKNOWN"
            val playReason = playability?.get("reason").asStr().orEmpty()
            Log.d(
                TAG_AUDIO,
                "client=${profile.clientName} videoId=$videoId playabilityStatus.status=$playStatus reason=$playReason"
            )

            val videoDetails = root["videoDetails"].asObj()
            val ytTitle = videoDetails?.get("title").asStr().orEmpty()
            val ytAuthor = videoDetails?.get("author").asStr().orEmpty()
            val ytKeywords = videoDetails?.get("keywords").asArr()?.joinToString(" ") { it.asStr().orEmpty() }.orEmpty()
            val isLiveContent = videoDetails?.get("isLiveContent").asBoolOrNull() == true
            if (isLiveContent && !track.title.contains("live", ignoreCase = true)) {
                Log.w(TAG_AUDIO, "Rejected live broadcast videoId=$videoId title=$ytTitle")
                return@runCatching null
            }
            if (!skipStrictMetadataReject) {
                if (ytTitle.isNotBlank() && isDisallowedUnofficialVersion("$ytTitle $ytAuthor $ytKeywords", track.title, track.artist)) {
                    Log.w(TAG_AUDIO, "Rejected unofficial candidate videoId=$videoId title=$ytTitle")
                    return@runCatching null
                }
                if (ytTitle.isNotBlank() && !strictArtistMatches("$ytTitle $ytAuthor $ytKeywords", track.artist)) {
                    Log.w(TAG_AUDIO, "Rejected artist mismatch videoId=$videoId title=$ytTitle author=$ytAuthor expected=${track.artist}")
                    return@runCatching null
                }
            }

            val videoDetailsDurMs = videoDetails
                ?.get("lengthSeconds").asStr()?.toLongOrNull()
                ?.times(1000L)
                ?.takeIf { it > 0L }

            if (videoDetailsDurMs != null && videoDetailsDurMs < 50_000L && track.durationMs > 55_000L) {
                Log.w(TAG_AUDIO, "Rejected short/clip videoId=$videoId dur=${videoDetailsDurMs}ms")
                return@runCatching null
            }

            val hasExactDuration = track.durationMs != 205_000L && track.durationMs > 30_000L
            if (!allowDurationToleranceFallback && hasExactDuration && videoDetailsDurMs != null) {
                val diffMs = kotlin.math.abs(videoDetailsDurMs - track.durationMs)
                if (diffMs > STRICT_DURATION_TOLERANCE_MS) {
                    Log.w(
                        TAG_AUDIO,
                        "Strict duration mismatch (±12s) videoId=$videoId yt=${videoDetailsDurMs}ms catalog=${track.durationMs}ms"
                    )
                    return@runCatching null
                }
            }

            val streaming = root["streamingData"].asObj() ?: return@runCatching null

            data class AdaptiveCandidate(
                val url: String,
                val bitrateBps: Int,
                val itag: Int,
                val codec: String,
                val sampleRateHz: Int,
                val durationMs: Long,
                val contentLengthBytes: Long
            )

            val adaptive = streaming["adaptiveFormats"].asArr()
            val allValidAdaptive = adaptive?.mapNotNull { el ->
                runCatching {
                    val obj = el.asObj() ?: return@mapNotNull null
                    val mime = obj["mimeType"].asStr().orEmpty().lowercase()
                    if (!mime.startsWith("audio/")) return@mapNotNull null
                    // Ignore formats that only carry signatureCipher/cipher without a direct "url" field
                    val rawDirectUrl = obj["url"].asStr()?.trim()
                    if (rawDirectUrl.isNullOrBlank()) return@mapNotNull null
                    val url = rawDirectUrl.forceHttps() ?: return@mapNotNull null
                    if (!url.startsWith("https://")) return@mapNotNull null

                    val bitrate = obj["bitrate"].asIntOrNull()?.coerceAtLeast(32_000) ?: 128_000
                    val itag = obj["itag"].asIntOrNull() ?: 0
                    val codec = if (mime.contains("opus") || mime.contains("webm")) "OPUS" else "AAC"
                    val sampleRate = obj["audioSampleRate"].asStr()?.toIntOrNull()
                        ?: obj["audioSampleRate"].asIntOrNull()
                        ?: if (codec == "OPUS") 48000 else 44100
                    val durMs = obj["approxDurationMs"].asStr()?.toLongOrNull()
                        ?: videoDetailsDurMs
                        ?: track.durationMs
                    val contentLen = obj["contentLength"].asStr()?.toLongOrNull()
                        ?: obj["contentLength"].asLongOrNull()
                        ?: 0L
                    AdaptiveCandidate(
                        url = url,
                        bitrateBps = bitrate,
                        itag = itag,
                        codec = codec,
                        sampleRateHz = sampleRate,
                        durationMs = durMs,
                        contentLengthBytes = contentLen
                    )
                }.getOrNull()
            }.orEmpty()

            // Prefer formats that report a valid positive contentLength so 256 KB range chunking works reliably
            val validAdaptive = allValidAdaptive
                .filter { it.contentLengthBytes > 0L }
                .ifEmpty { allValidAdaptive }

            // When Smart Codec Saver offline download is active, match OPUS ~48-64 kbps / ~96-128 kbps / best quality first,
            // with automatic fallback to nearest stream if unavailable. Otherwise keep AAC priority for online streaming.
            val pickedAdaptive = if (offlineDownloadQuality != null) {
                when (offlineDownloadQuality) {
                    OfflineDownloadQuality.SUPER_SAVER ->
                        validAdaptive.firstOrNull { it.itag == 249 }
                            ?: validAdaptive.firstOrNull { it.itag == 250 }
                            ?: validAdaptive.filter { it.codec == "OPUS" && it.bitrateBps in 32_000..85_000 }
                                .minByOrNull { kotlin.math.abs(it.bitrateBps - 56_000) }
                            ?: validAdaptive.filter { it.codec == "OPUS" }
                                .minByOrNull { kotlin.math.abs(it.bitrateBps - 56_000) }
                            ?: validAdaptive.minByOrNull { kotlin.math.abs(it.bitrateBps - 56_000) }
                    OfflineDownloadQuality.STANDARD ->
                        validAdaptive.filter { it.bitrateBps in 85_000..145_000 }
                            .minByOrNull { kotlin.math.abs(it.bitrateBps - 112_000) }
                            ?: validAdaptive.firstOrNull { it.itag == 140 }
                            ?: validAdaptive.minByOrNull { kotlin.math.abs(it.bitrateBps - 112_000) }
                    OfflineDownloadQuality.HIGH ->
                        validAdaptive.firstOrNull { it.itag == 141 }
                            ?: validAdaptive.maxByOrNull { it.bitrateBps }
                }
            } else {
                // Prefer M4A / AAC (mp4a / itag 141, 140) over OPUS for hardware ExoPlayer stability & instant buffering
                when (quality) {
                    AudioQuality.STANDARD -> validAdaptive.firstOrNull { it.itag == 140 }
                        ?: validAdaptive.filter { it.codec == "AAC" }.minByOrNull { it.bitrateBps }
                        ?: validAdaptive.minByOrNull { it.bitrateBps }
                    AudioQuality.HIGH -> validAdaptive.firstOrNull { it.itag == 141 }
                        ?: validAdaptive.firstOrNull { it.itag == 140 }
                        ?: validAdaptive.filter { it.codec == "AAC" }
                            .minByOrNull { kotlin.math.abs(it.bitrateBps - 192_000) }
                        ?: validAdaptive.firstOrNull { it.itag == 251 }
                        ?: validAdaptive.minByOrNull { kotlin.math.abs(it.bitrateBps - 160_000) }
                    AudioQuality.LOSSLESS -> validAdaptive.firstOrNull { it.itag == 141 }
                        ?: validAdaptive.filter { it.codec == "AAC" }.maxByOrNull { it.bitrateBps }
                        ?: validAdaptive.firstOrNull { it.itag == 140 }
                        ?: validAdaptive.maxByOrNull {
                            val hifiTagBonus = when (it.itag) {
                                141 -> 48_000
                                140 -> 36_000
                                251 -> 12_000
                                else -> 0
                            }
                            it.bitrateBps + hifiTagBonus
                        }
                }
            }

            if (pickedAdaptive != null) {
                val kbps = (pickedAdaptive.bitrateBps / 1000).coerceIn(48, 320)
                val extras = validAdaptive
                    .filter { it.url != pickedAdaptive.url }
                    .sortedByDescending { alt ->
                        if (offlineDownloadQuality != null) {
                            when (offlineDownloadQuality) {
                                OfflineDownloadQuality.SUPER_SAVER -> {
                                    val opusBonus = if (alt.codec == "OPUS") 100_000 else 0
                                    opusBonus - kotlin.math.abs(alt.bitrateBps - 56_000) / 1000
                                }
                                OfflineDownloadQuality.STANDARD ->
                                    -kotlin.math.abs(alt.bitrateBps - 112_000) / 1000
                                OfflineDownloadQuality.HIGH ->
                                    alt.bitrateBps / 1000
                            }
                        } else {
                            when (alt.itag) {
                                141 -> 340
                                140 -> 320
                                251 -> 220
                                else -> if (alt.codec == "AAC") 260 else 120
                            } + (if (alt.contentLengthBytes > 0L) 100 else 0)
                        }
                    }
                    .take(2)
                    .map { alt ->
                        StreamCandidate(
                            url = alt.url,
                            userAgent = profile.userAgent,
                            useBrowserReferer = profile.useBrowserReferer,
                            bitrateKbps = (alt.bitrateBps / 1000).coerceIn(48, 320),
                            codec = alt.codec,
                            sampleRateHz = alt.sampleRateHz,
                            durationMs = alt.durationMs.takeIf { it > 45_000L } ?: videoDetailsDurMs ?: track.durationMs,
                            sourceLabel = profile.clientName
                        )
                    }
                Log.d(
                    TAG_AUDIO,
                    "client=${profile.clientName} videoId=$videoId quality=${quality.code} selected ${pickedAdaptive.codec} ${kbps}kbps ${pickedAdaptive.sampleRateHz}Hz"
                )
                return@runCatching ResolvedStream(
                    url = pickedAdaptive.url,
                    isFullStream = true,
                    durationMs = pickedAdaptive.durationMs.takeIf { it > 45_000L }
                        ?: videoDetailsDurMs
                        ?: track.durationMs,
                    tier = AudioStreamTier.TIER3_FULL_STREAM,
                    bitrateKbps = kbps,
                    codec = pickedAdaptive.codec,
                    sampleRateHz = pickedAdaptive.sampleRateHz,
                    userAgent = profile.userAgent,
                    useBrowserReferer = profile.useBrowserReferer,
                    fallbackCandidates = extras
                )
            }

            // Secondary safety check on progressive formats only when direct "url" is present (no signatureCipher)
            val formats = streaming["formats"].asArr()
            val pickedProgressive = formats?.mapNotNull { el ->
                runCatching {
                    val obj = el.asObj() ?: return@mapNotNull null
                    val mime = obj["mimeType"].asStr().orEmpty().lowercase()
                    val rawDirectUrl = obj["url"].asStr()?.trim()
                    if (rawDirectUrl.isNullOrBlank()) return@mapNotNull null
                    val url = rawDirectUrl.forceHttps() ?: return@mapNotNull null
                    if (!url.startsWith("https://")) return@mapNotNull null
                    if (!mime.contains("mp4") && !mime.contains("webm")) return@mapNotNull null
                    val bitrate = obj["bitrate"].asIntOrNull() ?: 128_000
                    val durMs = obj["approxDurationMs"].asStr()?.toLongOrNull()
                        ?: videoDetailsDurMs
                        ?: track.durationMs
                    Triple(bitrate, url, (bitrate / 1000).coerceIn(64, 320) to durMs)
                }.getOrNull()
            }?.let { list ->
                if (quality == AudioQuality.STANDARD) list.minByOrNull { it.first }
                else list.maxByOrNull { it.first }
            } ?: run {
                Log.w(TAG_AUDIO, "client=${profile.clientName} videoId=$videoId had no direct audio url")
                return@runCatching null
            }

            Log.d(
                TAG_AUDIO,
                "client=${profile.clientName} videoId=$videoId selected progressive direct stream"
            )
            ResolvedStream(
                url = pickedProgressive.second,
                isFullStream = true,
                durationMs = pickedProgressive.third.second.takeIf { it > 45_000L }
                    ?: videoDetailsDurMs
                    ?: track.durationMs,
                tier = AudioStreamTier.TIER3_FULL_STREAM,
                bitrateKbps = pickedProgressive.third.first,
                codec = "AAC",
                sampleRateHz = 44100,
                userAgent = profile.userAgent,
                useBrowserReferer = profile.useBrowserReferer
            )
        }.onFailure { err ->
            Log.w(TAG_AUDIO, "client=${profile.clientName} videoId=$videoId exception=${err.message}")
        }.getOrNull()
    }

    private suspend fun searchMvVideoIdsInnerTube(track: Track): List<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTitleQuery = cleanTrackTitle(track.title)
            val primaryArtist = extractPrimaryArtist(track.artist)
            val query = "$primaryArtist $cleanTitleQuery Official Music Video".trim()
            val payload = buildJsonObject {
                put("context", buildJsonObject {
                    put("client", buildJsonObject {
                        put("clientName", "WEB")
                        put("clientVersion", "2.20250201.00.00")
                        put("gl", "ID")
                        put("hl", "id")
                    })
                })
                put("query", query)
            }.toString()
            val req = Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/search?prettyPrint=false")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Origin", "https://www.youtube.com")
                .header("Referer", "https://www.youtube.com/")
                .build()
            val body = NoctyHttp.client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            } ?: return@runCatching emptyList()
            val root = NoctyHttp.json.parseToJsonElement(body).asObj() ?: return@runCatching emptyList()
            val out = mutableListOf<String>()
            fun walkVideoIds(el: JsonElement) {
                if (out.size >= 5) return
                when (el) {
                    is JsonObject -> {
                        val vr = el["videoRenderer"].asObj()
                        if (vr != null) {
                            val vid = vr["videoId"].asStr()
                            if (!vid.isNullOrBlank() && vid !in out) out += vid
                        }
                        el.values.forEach(::walkVideoIds)
                    }
                    is JsonArray -> el.forEach(::walkVideoIds)
                    else -> Unit
                }
            }
            walkVideoIds(root)
            out
        }.getOrElse { emptyList() }
    }

    private suspend fun fetchInnerTubeMvCandidate(videoId: String, title: String): MvStreamCandidate? = withContext(Dispatchers.IO) {
        val mvProfiles = listOf(
            Triple(
                "ANDROID_VR",
                "1.60.19",
                Triple("28", "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip", 32)
            ),
            Triple(
                "IOS",
                "20.10.4",
                Triple("5", "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)", null)
            )
        )
        for ((clientName, clientVersion, meta) in mvProfiles) {
            val found = runCatching {
                val payload = buildJsonObject {
                    put("videoId", videoId)
                    put("contentCheckOk", true)
                    put("racyCheckOk", true)
                    put("context", buildJsonObject {
                        put("client", buildJsonObject {
                            put("clientName", clientName)
                            put("clientVersion", clientVersion)
                            meta.third?.let { put("androidSdkVersion", it) }
                        })
                    })
                }.toString()
                val req = Request.Builder()
                    .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
                    .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .header("User-Agent", meta.second)
                    .header("X-YouTube-Client-Name", meta.first)
                    .header("X-YouTube-Client-Version", clientVersion)
                    .build()
                val respBody = NoctyHttp.client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                } ?: return@runCatching null
                val root = NoctyHttp.json.parseToJsonElement(respBody).asObj() ?: return@runCatching null
                val streaming = root["streamingData"].asObj() ?: return@runCatching null
                val ytTitle = root["videoDetails"].asObj()?.get("title").asStr()?.takeIf { it.isNotBlank() }
                    ?: "$title (Official MV)"

                val formats = streaming["formats"].asArr()
                val bestMp4 = formats?.mapNotNull { el ->
                    val obj = el.asObj() ?: return@mapNotNull null
                    val mime = obj["mimeType"].asStr().orEmpty().lowercase()
                    val url = obj["url"].asStr().forceHttps() ?: return@mapNotNull null
                    if (!mime.contains("video/mp4") || !url.startsWith("https://")) return@mapNotNull null
                    val ql = obj["qualityLabel"].asStr().orEmpty()
                    val rank = when {
                        ql.contains("720") -> 3
                        ql.contains("480") -> 2
                        else -> 1
                    }
                    Triple(rank, url, ql.ifBlank { "480p" })
                }?.maxByOrNull { it.first }

                if (bestMp4 != null) {
                    return@runCatching MvStreamCandidate(
                        url = bestMp4.second,
                        label = ytTitle,
                        qualityLabel = bestMp4.third,
                        sourceName = "YouTube"
                    )
                }

                val hlsManifest = streaming["hlsManifestUrl"].asStr().forceHttps()
                    ?.takeIf { it.startsWith("https://") }
                if (hlsManifest != null) {
                    return@runCatching MvStreamCandidate(
                        url = hlsManifest,
                        label = ytTitle,
                        qualityLabel = "HLS HD",
                        sourceName = "YouTube HLS"
                    )
                }
                null
            }.getOrNull()
            if (found != null) return@withContext found
        }
        null
    }

    private suspend fun resolveViaJioSaavn(
        track: Track,
        quality: AudioQuality,
        offlineDownloadQuality: OfflineDownloadQuality? = null
    ): ResolvedStream? = withContext(Dispatchers.IO) {
        val targetKbps = offlineDownloadQuality?.targetKbps ?: quality.targetKbps
        val cleanTitleQuery = track.title
            .replace(Regex("\\((feat|ft|with|from).*?\\)|\\[.*?]", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s*-\\s*(remaster|live|acoustic|single|version).*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        val primaryArtist = track.artist.split(",", "&", "feat.", "ft.").firstOrNull()?.trim().orEmpty()
        val query = "$primaryArtist $cleanTitleQuery".trim()
        val encoded = java.net.URLEncoder.encode(query, "UTF-8")

        val endpoints = listOf(
            "https://saavn.sumit.co/api/search/songs?query=$encoded&limit=6",
            "https://saavn.dev/api/search/songs?query=$encoded&limit=6"
        )

        val targetTitle = cleanTitleQuery.lowercase().replace(Regex("[^a-z0-9 ]"), "").trim()
        val targetArtist = primaryArtist.lowercase().replace(Regex("[^a-z0-9 ]"), "").trim()

        for (endpoint in endpoints) {
            val body = runCatching {
                val resp = audioStreamService.getByUrl(endpoint)
                if (resp.isSuccessful) resp.body()?.string() else null
            }.getOrNull() ?: continue

            val root = runCatching { NoctyHttp.json.parseToJsonElement(body).asObj() }.getOrNull() ?: continue
            val results = root["data"].asObj()?.get("results").asArr() ?: continue

            val hasExactDuration = track.durationMs != 205_000L && track.durationMs > 30_000L
            val scored = results.mapNotNull { elem ->
                runCatching {
                    val obj = elem.asObj() ?: return@mapNotNull null
                    val songId = obj["id"].asStr().orEmpty()
                    val name = obj["name"].asStr().orEmpty()
                    val primaryArtists = obj["artists"].asObj()?.get("primary").asArr()
                        ?.joinToString(" ") { it.asObj()?.get("name").asStr().orEmpty() }
                        ?: obj["primaryArtists"].asStr().orEmpty()
                    val downloads = obj["downloadUrl"].asArr() ?: return@mapNotNull null

                    val pickedObj = downloads.minByOrNull { item ->
                        val kbps = item.asObj()?.get("quality").asStr()
                            ?.replace("kbps", "")?.trim()?.toIntOrNull() ?: 160
                        kotlin.math.abs(kbps - targetKbps)
                    }.asObj() ?: return@mapNotNull null

                    val pickedKbps = pickedObj["quality"].asStr()
                        ?.replace("kbps", "")?.trim()?.toIntOrNull() ?: 160
                    val bestUrl = pickedObj["url"].asStr().forceHttps()
                        ?: return@mapNotNull null
                    if (!bestUrl.startsWith("https://")) return@mapNotNull null
                    val durationSec = obj["duration"].asIntOrNull() ?: 0
                    if (durationSec in 1..49) return@mapNotNull null
                    if (isDisallowedUnofficialVersion("$name $primaryArtists", track.title, track.artist)) return@mapNotNull null
                    if (targetArtist.isNotBlank() && !strictArtistMatches(primaryArtists, track.artist)) return@mapNotNull null
                    if (hasExactDuration && durationSec > 0) {
                        val deltaMs = kotlin.math.abs(durationSec * 1000L - track.durationMs)
                        if (deltaMs > STRICT_DURATION_TOLERANCE_MS) return@mapNotNull null
                    }

                    val cleanName = name
                        .replace(Regex("\\(.*?\\)|\\[.*?]"), " ")
                        .lowercase()
                        .replace(Regex("[^a-z0-9 ]"), "")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                    val cleanArtists = primaryArtists.lowercase().replace(Regex("[^a-z0-9 ]"), " ")
                    var matchScore = 0
                    if (cleanName == targetTitle) matchScore += 65
                    else if (cleanName.contains(targetTitle) || targetTitle.contains(cleanName)) matchScore += 35
                    else return@mapNotNull null
                    if (targetArtist.isNotBlank() && cleanArtists.contains(targetArtist)) matchScore += 45

                    Triple(matchScore, bestUrl, Triple(durationSec * 1000L, pickedKbps, songId))
                }.getOrNull()
            }.sortedByDescending { it.first }

            val best = scored.firstOrNull()
            if (best != null && best.first >= 45) {
                return@withContext ResolvedStream(
                    url = best.second,
                    isFullStream = true,
                    durationMs = best.third.first.takeIf { it > 30_000L } ?: track.durationMs,
                    tier = AudioStreamTier.TIER3_FULL_STREAM,
                    bitrateKbps = best.third.second,
                    permanentMediaId = best.third.third.takeIf { it.isNotBlank() } ?: best.second,
                    permanentSourceType = "JIOSAAVN"
                )
            }
        }
        null
    }

    private suspend fun resolveJioSaavnBySongId(
        track: Track,
        songId: String,
        quality: AudioQuality
    ): ResolvedStream? = withContext(Dispatchers.IO) {
        if (songId.startsWith("https://")) {
            return@withContext ResolvedStream(
                url = songId,
                isFullStream = true,
                durationMs = track.durationMs,
                tier = AudioStreamTier.TIER3_FULL_STREAM,
                bitrateKbps = quality.targetKbps,
                permanentMediaId = songId,
                permanentSourceType = "JIOSAAVN"
            )
        }
        val encodedId = java.net.URLEncoder.encode(songId, "UTF-8")
        val endpoints = listOf(
            "https://saavn.sumit.co/api/songs/$encodedId",
            "https://saavn.dev/api/songs?id=$encodedId"
        )
        for (ep in endpoints) {
            val body = runCatching {
                val resp = audioStreamService.getByUrl(ep)
                if (resp.isSuccessful) resp.body()?.string() else null
            }.getOrNull() ?: continue
            val root = runCatching { NoctyHttp.json.parseToJsonElement(body).asObj() }.getOrNull() ?: continue
            val dataArr = root["data"].asArr() ?: continue
            val obj = dataArr.firstOrNull()?.asObj() ?: continue
            val downloads = obj["downloadUrl"].asArr() ?: continue
            val pickedObj = downloads.minByOrNull { item ->
                val kbps = item.asObj()?.get("quality").asStr()
                    ?.replace("kbps", "")?.trim()?.toIntOrNull() ?: 160
                kotlin.math.abs(kbps - quality.targetKbps)
            }.asObj() ?: continue
            val pickedKbps = pickedObj["quality"].asStr()?.replace("kbps", "")?.trim()?.toIntOrNull() ?: 160
            val bestUrl = pickedObj["url"].asStr().forceHttps() ?: continue
            if (!bestUrl.startsWith("https://")) continue
            val durationSec = obj["duration"].asIntOrNull() ?: 0
            return@withContext ResolvedStream(
                url = bestUrl,
                isFullStream = true,
                durationMs = (durationSec * 1000L).takeIf { it > 30_000L } ?: track.durationMs,
                tier = AudioStreamTier.TIER3_FULL_STREAM,
                bitrateKbps = pickedKbps,
                permanentMediaId = songId,
                permanentSourceType = "JIOSAAVN"
            )
        }
        null
    }

    private fun upgradeArtworkUrl(raw: String?): String? {
        return raw.forceHttps()
            ?.replace(Regex("/\\d+x\\d+bb\\.(jpg|png|webp)"), "/1000x1000bb.jpg")
    }

    private fun String?.forceHttps(): String? {
        val trimmed = this?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return if (trimmed.startsWith("http://", ignoreCase = true)) {
            "https://" + trimmed.substring(7)
        } else trimmed
    }

    fun isCleanMusicTrack(track: Track, queryHint: String = ""): Boolean {
        if (track.durationMs in 1L..45_000L || track.durationMs > 900_000L) return false
        if (isNonMusicCategory(track.genre, queryHint, track.title, track.artist)) return false
        if (isDisallowedUnofficialVersion("${track.title} ${track.artist} ${track.album}", queryHint, "")) return false
        return true
    }

    /**
     * Filters out non-music audio categories (podcasts, audiobooks, spoken word, ringtones, ASMR,
     * kids songs, sleep noise, comedy sketches) and spam remixes/AI covers unless explicitly queried.
     */
    private fun isNonMusicCategory(
        genre: String?,
        userQuery: String,
        title: String,
        artist: String
    ): Boolean {
        val g = genre?.lowercase().orEmpty()
        val q = userQuery.lowercase()
        val nonMusicGenres = listOf(
            "podcast", "audiobook", "spoken word", "comedy", "news",
            "education", "religion", "sports", "audiobooks", "sound effects",
            "ringtone", "children's music", "children", "kids"
        )
        if (nonMusicGenres.any { g.contains(it) && !q.contains(it) }) return true

        val hay = "$title $artist".lowercase()
        val excludedTerms = listOf(
            "podcast", "audiobook", "episode", "ep.", "asmr", "white noise",
            "brown noise", "rain sounds", "guided meditation", "ringtone",
            "koplo", "dangdut", "campursari", "jaranan", "remix", "rimek",
            "jedag", "jedug", "full bass", "breakbeat", "karaoke", "minus one",
            "sped up", "sped-up", "slowed", "reverb", "8d audio", "nightcore", "organ tunggal",
            "ai cover", "ai voice", "lagu anak", "anak-anak", "nursery rhyme",
            "cocomelon", "baby shark", "pinkfong", "super simple songs", "little baby bum",
            "dongeng", "lullaby baby", "tribute to"
        )
        return excludedTerms.any { kw -> hay.contains(kw) && !q.contains(kw) }
    }

    private fun normalizeCatalogText(raw: String): String =
        raw.lowercase()
            .replace(Regex("\\((official|audio|music video|lyric|lyrics|feat|ft|with|from).*?\\)|\\[.*?]", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s*-\\s*(official.*|remaster.*|single|version)$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun catalogTrackKey(track: Track): String {
        val t = normalizeCatalogText(cleanTrackTitle(track.title))
        val a = normalizeCatalogText(extractPrimaryArtist(track.artist))
        return "$t|$a"
    }

    private fun isAnonymousOrGenericArtist(rawArtist: String): Boolean {
        val lower = rawArtist.trim().lowercase()
        return lower.isBlank() ||
            lower == "unknown artist" ||
            lower == "independent artist" ||
            lower == "various artists" ||
            lower == "device audio" ||
            lower == "artist" ||
            lower == "artis"
    }

    private fun scoreTrackRelevance(
        track: Track,
        query: String,
        officialAnchorKeys: Set<String> = emptySet()
    ): Int {
        val q = query.lowercase()
            .replace(Regex("\\s+[-–—]\\s+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        val qNorm = normalizeCatalogText(q)
        val rawTitle = track.title.lowercase()
        val cleanTitle = normalizeCatalogText(cleanTrackTitle(track.title))
        val artist = normalizeCatalogText(track.artist)
        val primaryArtist = normalizeCatalogText(extractPrimaryArtist(track.artist))

        var score = 0
        when {
            cleanTitle == qNorm && qNorm.isNotBlank() -> score += 170
            rawTitle == q -> score += 160
            cleanTitle.startsWith(qNorm) && qNorm.isNotBlank() -> score += 105
            rawTitle.startsWith(q) -> score += 95
            cleanTitle.contains(qNorm) && qNorm.isNotBlank() -> score += 60
            rawTitle.contains(q) -> score += 50
        }

        when {
            primaryArtist == qNorm && qNorm.isNotBlank() -> score += 110
            artist.contains(qNorm) && qNorm.isNotBlank() -> score += 65
        }

        if ("$cleanTitle $primaryArtist".trim() == qNorm || "$primaryArtist $cleanTitle".trim() == qNorm) {
            score += 140
        }

        val words = qNorm.split(" ").filter { it.length >= 2 }
        var matchedAll = words.isNotEmpty()
        for (word in words) {
            val inTitle = cleanTitle.contains(word) || rawTitle.contains(word)
            val inArtist = artist.contains(word)
            if (inTitle) score += 22
            if (inArtist) score += 20
            if (!inTitle && !inArtist) matchedAll = false
        }
        if (matchedAll) score += 55

        if (catalogTrackKey(track) in officialAnchorKeys) {
            score += 140
        }
        if (track.album.isNotBlank()) {
            score += 30
        }
        if (track.coverUrl?.contains("mzstatic.com", ignoreCase = true) == true) {
            score += 20
        }
        if (isAnonymousOrGenericArtist(track.artist)) {
            score -= 240
        }
        if (isDisallowedUnofficialVersion("${track.title} ${track.artist}", query, "")) {
            score -= 260
        }
        return score
    }

    private fun paletteForIndex(index: Int): Pair<Long, Long> {
        return when (index % 5) {
            0 -> 0xFF7C9BFF to 0xFFD988FF
            1 -> 0xFF5CE1E6 to 0xFF0A84FF
            2 -> 0xFFF472B6 to 0xFF7C9BFF
            3 -> 0xFFFFB86C to 0xFFF472B6
            else -> 0xFFD988FF to 0xFF5CE1E6
        }
    }
    private companion object {
        const val TAG_AUDIO = "NoctyAudio"
        const val STREAM_CACHE_TTL_MS = 45L * 60L * 1000L
        const val STRICT_DURATION_TOLERANCE_MS = 12_000L
    }
}

private fun JsonElement?.asObj(): JsonObject? = this as? JsonObject

private fun JsonElement?.asArr(): JsonArray? = this as? JsonArray

private fun JsonElement?.asStr(): String? = (this as? JsonPrimitive)?.contentOrNull

private fun JsonElement?.asIntOrNull(): Int? = (this as? JsonPrimitive)?.intOrNull

private fun JsonElement?.asLongOrNull(): Long? = (this as? JsonPrimitive)?.longOrNull

private fun JsonElement?.asBoolOrNull(): Boolean? = (this as? JsonPrimitive)?.booleanOrNull

data class StreamCandidate(
    val url: String,
    val userAgent: String? = null,
    val useBrowserReferer: Boolean = false,
    val bitrateKbps: Int = 160,
    val codec: String = "AAC",
    val sampleRateHz: Int = 44100,
    val durationMs: Long = 0L,
    val sourceLabel: String = "InnerTube",
    val permanentMediaId: String? = null,
    val permanentSourceType: String = "YOUTUBE"
)

data class ResolvedStream(
    val url: String?,
    val isFullStream: Boolean = true,
    val durationMs: Long,
    val tier: AudioStreamTier = AudioStreamTier.TIER3_FULL_STREAM,
    val bitrateKbps: Int = 160,
    val codec: String = "AAC",
    val sampleRateHz: Int = 44100,
    val userAgent: String? = null,
    val useBrowserReferer: Boolean = false,
    val fallbackCandidates: List<StreamCandidate> = emptyList(),
    val permanentMediaId: String? = null,
    val permanentSourceType: String = "YOUTUBE",
    val isInstantIndexHit: Boolean = false
) {
    val resolvedUserAgent: String? get() = userAgent
}
