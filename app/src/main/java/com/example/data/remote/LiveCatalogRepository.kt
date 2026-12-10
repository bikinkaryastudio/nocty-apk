package com.example.data.remote

import android.content.Context
import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.Request
import java.io.File
import java.util.Calendar

@Serializable
data class CachedLiveCatalogSnapshot(
    val fetchedAtMs: Long,
    val indonesiaHits: List<Track> = emptyList(),
    val globalTop50: List<Track> = emptyList(),
    val viralIndonesia: List<Track> = emptyList(),
    val newReleases: List<Track> = emptyList(),
    val picksForYou: List<Track> = emptyList()
)

class LiveCatalogRepository(
    private val context: Context,
    private val musicCatalogApi: MusicCatalogApi
) {
    private val cacheFile: File by lazy {
        File(context.filesDir, "nocty_live_catalog_cache.json")
    }

    suspend fun loadLiveHomeCatalog(
        favoriteArtistSeeds: List<String>,
        forceRefresh: Boolean = false
    ): CachedLiveCatalogSnapshot = withContext(Dispatchers.IO) {
        val existingCache = readCache()
        val now = System.currentTimeMillis()
        val isFresh = existingCache != null &&
            (now - existingCache.fetchedAtMs) < CACHE_TTL_MS &&
            existingCache.indonesiaHits.isNotEmpty() &&
            existingCache.globalTop50.isNotEmpty()

        if (!forceRefresh && isFresh && existingCache != null) {
            return@withContext existingCache
        }

        val currentYear = Calendar.getInstance().get(Calendar.YEAR)

        coroutineScope {
            val idTopDeferred = async {
                fetchAppleMarketingMostPlayed(country = "id", limit = 25)
                    .ifEmpty { musicCatalogApi.fetchTopCharts("id", 25) }
            }
            val usTopDeferred = async {
                fetchAppleMarketingMostPlayed(country = "us", limit = 25)
                    .ifEmpty { musicCatalogApi.fetchTopCharts("us", 25) }
            }
            val newReleasesRssDeferred = async {
                fetchAppleMarketingNewReleases(country = "id", limit = 25)
            }
            val viralDeferred = async {
                val viralQuery = "lagu viral indonesia terbaru $currentYear"
                val primary = musicCatalogApi.searchLiveCatalogTracks(viralQuery)
                val secondary = if (primary.size < 12) {
                    musicCatalogApi.searchLiveCatalogTracks("trending indonesia hits $currentYear")
                } else emptyList()
                (primary + secondary)
                    .distinctBy { "${it.title.lowercase()}|${it.artist.lowercase()}" }
                    .map { it.copy(moodTag = "Viral & Trending") }
                    .take(25)
            }
            val favArtistPicksDeferred = async {
                buildFavoriteArtistTracks(favoriteArtistSeeds, moodLabel = "Pilihan Buatmu", limit = 20)
            }
            val favArtistNewReleasesDeferred = async {
                buildFavoriteArtistTracks(
                    favoriteArtistSeeds.take(3).map { "$it terbaru $currentYear" },
                    moodLabel = "Rilis Baru",
                    limit = 12
                )
            }

            val idHits = idTopDeferred.await().ifEmpty { existingCache?.indonesiaHits.orEmpty() }
            val usHits = usTopDeferred.await().ifEmpty { existingCache?.globalTop50.orEmpty() }
            val rssReleases = newReleasesRssDeferred.await()
            val favNewReleases = favArtistNewReleasesDeferred.await()
            val mergedNewReleases = (favNewReleases + rssReleases)
                .distinctBy { "${it.title.lowercase()}|${it.artist.lowercase()}" }
                .take(25)
                .ifEmpty { existingCache?.newReleases.orEmpty() }

            val viralList = viralDeferred.await()
                .ifEmpty { idHits.take(15).map { it.copy(moodTag = "Viral & Trending") } }
                .ifEmpty { existingCache?.viralIndonesia.orEmpty() }

            val picks = favArtistPicksDeferred.await()
                .ifEmpty { idHits.take(12) }
                .ifEmpty { existingCache?.picksForYou.orEmpty() }

            val snapshot = CachedLiveCatalogSnapshot(
                fetchedAtMs = now,
                indonesiaHits = idHits,
                globalTop50 = usHits,
                viralIndonesia = viralList,
                newReleases = mergedNewReleases,
                picksForYou = picks
            )

            if (snapshot.indonesiaHits.isNotEmpty() || snapshot.globalTop50.isNotEmpty()) {
                writeCache(snapshot)
            }
            snapshot
        }
    }

    private suspend fun buildFavoriteArtistTracks(
        artistSeeds: List<String>,
        moodLabel: String,
        limit: Int
    ): List<Track> = coroutineScope {
        val defaultArtists = listOf("Bernadya", "Hindia", "Tulus", "NIKI", "The Weeknd")
        val cleanSeeds = artistSeeds
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals("Unknown Artist", ignoreCase = true) && !it.equals("Device Audio", ignoreCase = true) }
            .distinct()
            .ifEmpty { defaultArtists }
            .take(4)

        val jobs = cleanSeeds.map { seed ->
            async { musicCatalogApi.searchLiveCatalogTracks(seed) }
        }
        jobs.flatMap { it.await().take(6) }
            .distinctBy { "${it.title.lowercase()}|${it.artist.lowercase()}" }
            .map { it.copy(moodTag = moodLabel) }
            .take(limit)
    }

    private suspend fun fetchAppleMarketingMostPlayed(country: String, limit: Int): List<Track> =
        withContext(Dispatchers.IO) {
            val url = "https://rss.applemarketingtools.com/api/v2/${country.lowercase()}/music/most-played/$limit/songs.json"
            val body = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", BROWSER_UA)
                    .build()
                NoctyHttp.client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                }
            }.getOrNull() ?: return@withContext emptyList()

            parseAppleMarketingFeedResults(
                rawJson = body,
                moodLabel = if (country.equals("id", ignoreCase = true)) "Top Hits ID" else "Global Top 50",
                isAlbumReleaseFeed = false
            )
        }

    private suspend fun fetchAppleMarketingNewReleases(country: String, limit: Int): List<Track> =
        withContext(Dispatchers.IO) {
            val url = "https://rss.applemarketingtools.com/api/v2/${country.lowercase()}/music/new-releases/$limit/albums.json"
            val body = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", BROWSER_UA)
                    .build()
                NoctyHttp.client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                }
            }.getOrNull() ?: return@withContext emptyList()

            val albumItems = parseAppleMarketingFeedResults(
                rawJson = body,
                moodLabel = "Rilis Baru",
                isAlbumReleaseFeed = true
            )
            // Keep clean playable Track stubs backed by real album/artist titles so playback resolves full stream
            albumItems.take(20)
        }

    private fun parseAppleMarketingFeedResults(
        rawJson: String,
        moodLabel: String,
        isAlbumReleaseFeed: Boolean
    ): List<Track> {
        val root = runCatching { NoctyHttp.json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull()
            ?: return emptyList()
        val feed = root["feed"] as? JsonObject ?: return emptyList()
        val results = feed["results"] as? JsonArray ?: return emptyList()

        return results.mapIndexedNotNull { idx, elem ->
            runCatching {
                val obj = elem as? JsonObject ?: return@mapIndexedNotNull null
                val id = obj["id"].str() ?: "apple_rss_${idx}"
                val name = obj["name"].str()?.trim() ?: return@mapIndexedNotNull null
                val artist = obj["artistName"].str()?.trim() ?: "Unknown Artist"
                val rawArt = obj["artworkUrl100"].str()
                val highResArt = rawArt
                    ?.replace("http://", "https://")
                    ?.replace(Regex("/\\d+x\\d+bb\\.(jpg|png|webp)"), "/1000x1000bb.jpg")
                val genres = (obj["genres"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonObject)?.get("name")?.str() }
                    ?.firstOrNull()
                val palette = when (idx % 5) {
                    0 -> 0xFF7C9BFF to 0xFFD988FF
                    1 -> 0xFF5CE1E6 to 0xFF0A84FF
                    2 -> 0xFFF472B6 to 0xFF7C9BFF
                    3 -> 0xFFFFB86C to 0xFFF472B6
                    else -> 0xFFD988FF to 0xFF5CE1E6
                }
                Track(
                    id = id,
                    title = name,
                    artist = artist,
                    album = if (isAlbumReleaseFeed) name else "",
                    coverUrl = highResArt,
                    previewUrl = null,
                    durationMs = 205_000L,
                    moodTag = moodLabel,
                    genre = genres,
                    accentHex = palette.first,
                    secondaryHex = palette.second
                )
            }.getOrNull()
        }
    }

    private fun readCache(): CachedLiveCatalogSnapshot? {
        return runCatching {
            if (!cacheFile.exists()) return null
            val raw = cacheFile.readText()
            NoctyHttp.json.decodeFromString<CachedLiveCatalogSnapshot>(raw)
        }.getOrNull()
    }

    private fun writeCache(snapshot: CachedLiveCatalogSnapshot) {
        runCatching {
            cacheFile.writeText(NoctyHttp.json.encodeToString(snapshot))
        }
    }

    private fun JsonElement?.str(): String? = (this as? JsonPrimitive)?.contentOrNull

    companion object {
        private const val CACHE_TTL_MS = 3L * 60L * 60L * 1000L // 3 hours
        private const val BROWSER_UA =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"
    }
}
