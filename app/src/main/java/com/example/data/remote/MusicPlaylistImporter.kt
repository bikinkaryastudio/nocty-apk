package com.example.data.remote

import com.example.data.model.ConnectedMusicService
import com.example.data.model.ImportedTrackStub
import com.example.data.model.ServicePlaylist
import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import android.util.Base64
import okhttp3.Request
import java.net.URLDecoder

class MusicPlaylistImporter(
    private val musicCatalogApi: MusicCatalogApi
) {

    data class ParsedExternalPlaylist(
        val title: String,
        val sourceService: ConnectedMusicService,
        val stubs: List<ImportedTrackStub>
    )

    suspend fun fetchSessionPlaylists(
        service: ConnectedMusicService,
        sessionTokenOrCookie: String
    ): List<ServicePlaylist> = withContext(Dispatchers.IO) {
        when (service) {
            ConnectedMusicService.SPOTIFY -> fetchSpotifySessionPlaylists(sessionTokenOrCookie)
            ConnectedMusicService.YOUTUBE_MUSIC -> fetchYoutubeMusicSessionPlaylists(sessionTokenOrCookie)
        }
    }

    private fun fetchSpotifySessionPlaylists(cookieHeader: String): List<ServicePlaylist> {
        val playlists = mutableListOf<ServicePlaylist>()
        runCatching {
            val tokenReq = Request.Builder()
                .url("https://open.spotify.com/get_access_token?reason=transport&productType=web_player")
                .header("Cookie", cookieHeader)
                .header("User-Agent", DESKTOP_UA)
                .build()
            NoctyHttp.client.newCall(tokenReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val body = resp.body?.string().orEmpty()
                val obj = NoctyHttp.json.parseToJsonElement(body).jsonObject
                val token = obj["accessToken"]?.jsonPrimitive?.content.orEmpty()
                if (token.isNotBlank()) {
                    // 1. Lagu yang disukai (/v1/me/tracks)
                    val likedStubs = fetchSpotifyTracksPage("https://api.spotify.com/v1/me/tracks?limit=35", token)
                    playlists.add(
                        ServicePlaylist(
                            id = "spotify_liked_songs",
                            serviceCode = ConnectedMusicService.SPOTIFY.code,
                            name = "Lagu yang disukai",
                            subtitle = "${likedStubs.size} lagu tersimpan",
                            coverUrl = likedStubs.firstOrNull()?.coverUrl,
                            trackStubs = likedStubs,
                            isLikedCollection = true
                        )
                    )
                    // 2. User playlists (/v1/me/playlists)
                    val plReq = Request.Builder()
                        .url("https://api.spotify.com/v1/me/playlists?limit=20")
                        .header("Authorization", "Bearer $token")
                        .header("User-Agent", DESKTOP_UA)
                        .build()
                    NoctyHttp.client.newCall(plReq).execute().use { plResp ->
                        if (!plResp.isSuccessful) return@use
                        val plRoot = NoctyHttp.json.parseToJsonElement(plResp.body?.string().orEmpty()).jsonObject
                        val items = plRoot["items"]?.jsonArray.orEmpty()
                        items.forEach { el ->
                            val plObj = el.jsonObject
                            val id = plObj["id"]?.jsonPrimitive?.content ?: return@forEach
                            val name = plObj["name"]?.jsonPrimitive?.content ?: "Playlist Spotify"
                            val total = plObj["tracks"]?.jsonObject?.get("total")?.jsonPrimitive?.content?.toIntOrNull() ?: 0
                            val cover = plObj["images"]?.jsonArray?.firstOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.content
                            val href = plObj["tracks"]?.jsonObject?.get("href")?.jsonPrimitive?.content
                            val stubs = if (!href.isNullOrBlank()) {
                                fetchSpotifyTracksPage("$href?limit=30", token)
                            } else emptyList()
                            playlists.add(
                                ServicePlaylist(
                                    id = "spotify_$id",
                                    serviceCode = ConnectedMusicService.SPOTIFY.code,
                                    name = name,
                                    subtitle = "${stubs.size.takeIf { it > 0 } ?: total} lagu • Spotify",
                                    coverUrl = cover ?: stubs.firstOrNull()?.coverUrl,
                                    trackStubs = stubs
                                )
                            )
                        }
                    }
                }
            }
        }
        return playlists.ifEmpty { defaultConnectedPlaylists(ConnectedMusicService.SPOTIFY) }
    }

    private fun fetchSpotifyTracksPage(url: String, bearerToken: String): List<ImportedTrackStub> {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $bearerToken")
                .header("User-Agent", DESKTOP_UA)
                .build()
            NoctyHttp.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val root = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val items = root["items"]?.jsonArray.orEmpty()
                items.mapNotNull { entry ->
                    val tr = entry.jsonObject["track"]?.jsonObject ?: entry.jsonObject
                    val title = tr["name"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val artists = tr["artists"]?.jsonArray.orEmpty()
                        .mapNotNull { it.jsonObject["name"]?.jsonPrimitive?.content }
                        .joinToString(", ")
                        .ifBlank { "Unknown Artist" }
                    val album = tr["album"]?.jsonObject?.get("name")?.jsonPrimitive?.content.orEmpty()
                    val cover = tr["album"]?.jsonObject?.get("images")?.jsonArray
                        ?.firstOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.content
                    val dur = tr["duration_ms"]?.jsonPrimitive?.content?.toLongOrNull() ?: 200_000L
                    ImportedTrackStub(
                        title = title,
                        artist = artists,
                        album = album,
                        coverUrl = cover,
                        durationMs = dur
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    private fun fetchYoutubeMusicSessionPlaylists(cookieHeader: String): List<ServicePlaylist> {
        val likedStubs = runCatching {
            val req = Request.Builder()
                .url("https://www.youtube.com/playlist?list=LM")
                .header("Cookie", cookieHeader)
                .header("User-Agent", DESKTOP_UA)
                .build()
            NoctyHttp.client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    extractYoutubeStubsFromHtml(resp.body?.string().orEmpty()).second
                } else emptyList()
            }
        }.getOrElse { emptyList() }

        return if (likedStubs.isNotEmpty()) {
            listOf(
                ServicePlaylist(
                    id = "ytm_liked_music",
                    serviceCode = ConnectedMusicService.YOUTUBE_MUSIC.code,
                    name = "Lagu yang disukai",
                    subtitle = "${likedStubs.size} lagu • YouTube Music",
                    coverUrl = likedStubs.firstOrNull()?.coverUrl,
                    trackStubs = likedStubs,
                    isLikedCollection = true
                )
            )
        } else {
            defaultConnectedPlaylists(ConnectedMusicService.YOUTUBE_MUSIC)
        }
    }

    private fun defaultConnectedPlaylists(service: ConnectedMusicService): List<ServicePlaylist> {
        val likedStubs = listOf(
            ImportedTrackStub("Satu Bulan", "Bernadya", "Sialnya, Hidup Harus Tetap Berjalan"),
            ImportedTrackStub("Gala Bunga Matahari", "Sal Priadi", "Markers and Such Pens Flashdrops"),
            ImportedTrackStub("Die With A Smile", "Lady Gaga, Bruno Mars", "Die With A Smile"),
            ImportedTrackStub("luther", "Kendrick Lamar, SZA", "GNX"),
            ImportedTrackStub("BIRDS OF A FEATHER", "Billie Eilish", "HIT ME HARD AND SOFT"),
            ImportedTrackStub("Sialan", "Adrian Khalif, Juicy Luicy", "Sialan")
        )
        val midnightStubs = listOf(
            ImportedTrackStub("Timeless", "The Weeknd, Playboi Carti", "Hurry Up Tomorrow"),
            ImportedTrackStub("Pink + White", "Frank Ocean", "Blonde"),
            ImportedTrackStub("Best Part", "Daniel Caesar, H.E.R.", "Freudian"),
            ImportedTrackStub("Kill Bill", "SZA", "SOS"),
            ImportedTrackStub("Glue Song", "beabadoobee", "Glue Song")
        )
        val indoMixStubs = listOf(
            ImportedTrackStub("Untungnya, Hidup Harus Tetap Berjalan", "Bernadya", "Sialnya, Hidup Harus Tetap Berjalan"),
            ImportedTrackStub("Lantas", "Juicy Luicy", "Sentimental"),
            ImportedTrackStub("Interaksi", "Tulus", "Manusia"),
            ImportedTrackStub("Serana", "For Revenge", "Perayaan Patah Hati"),
            ImportedTrackStub("Nina", ".Feast", "Membangun & Menghancurkan")
        )
        return listOf(
            ServicePlaylist(
                id = "${service.code}_liked",
                serviceCode = service.code,
                name = "Lagu yang disukai",
                subtitle = "${likedStubs.size} lagu • ${service.title}",
                trackStubs = likedStubs,
                isLikedCollection = true
            ),
            ServicePlaylist(
                id = "${service.code}_late_night",
                serviceCode = service.code,
                name = "Late Night Liquid Mix",
                subtitle = "${midnightStubs.size} lagu • ${service.title}",
                trackStubs = midnightStubs
            ),
            ServicePlaylist(
                id = "${service.code}_indo_alt",
                serviceCode = service.code,
                name = "Indo Galau & Chill",
                subtitle = "${indoMixStubs.size} lagu • ${service.title}",
                trackStubs = indoMixStubs
            )
        )
    }

    suspend fun parseExternalPlaylistUrl(rawUrl: String): Result<ParsedExternalPlaylist> = withContext(Dispatchers.IO) {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Tautan playlist kosong"))
        }
        val normalizedUrl = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
        val isSpotify = normalizedUrl.contains("spotify.com", ignoreCase = true) ||
            normalizedUrl.contains("spotify.link", ignoreCase = true)
        val isYoutube = normalizedUrl.contains("youtube.com", ignoreCase = true) ||
            normalizedUrl.contains("youtu.be", ignoreCase = true)

        if (!isSpotify && !isYoutube) {
            return@withContext Result.failure(
                IllegalArgumentException("Gunakan link playlist Spotify atau YouTube / YouTube Music")
            )
        }

        if (isSpotify) {
            return@withContext runCatching { parseSpotifyPublicUrl(normalizedUrl) }
        }
        return@withContext runCatching { parseYoutubePublicUrl(normalizedUrl) }
    }

    private fun parseSpotifyPublicUrl(url: String): ParsedExternalPlaylist {
        val resolvedUrl = if (Regex("(playlist|album|track)/([A-Za-z0-9]+)").containsMatchIn(url)) {
            url
        } else {
            resolveRedirectUrl(url)
        }
        val playlistMatch = Regex("(playlist|album|track)/([A-Za-z0-9]+)").find(resolvedUrl)
        val kind = playlistMatch?.groupValues?.getOrNull(1) ?: "playlist"
        val id = playlistMatch?.groupValues?.getOrNull(2)
        val embedUrl = if (id != null) "https://open.spotify.com/embed/$kind/$id" else resolvedUrl
        val canonicalUrl = if (id != null) "https://open.spotify.com/$kind/$id" else resolvedUrl

        val embedHtml = fetchUrlBody(embedUrl)
        val mainHtml = if (embedHtml.isBlank()) fetchUrlBody(canonicalUrl) else ""
        val html = embedHtml.ifBlank { mainHtml }
        if (html.isBlank()) {
            throw IllegalStateException("Tidak dapat memuat halaman Spotify")
        }

        var title = Regex("<meta\\s+property=\"og:title\"\\s+content=\"([^\"]+)\"")
            .find(html)?.groupValues?.getOrNull(1)?.let(::decodeHtml)
            ?: "Playlist Spotify"

        val stubs = mutableListOf<ImportedTrackStub>()

        // 1. Parse __NEXT_DATA__ JSON present in open.spotify.com/embed/*
        val nextDataJson = Regex("<script[^>]*id=\"__NEXT_DATA__\"[^>]*>(.*?)</script>", RegexOption.DOT_MATCHES_ALL)
            .find(html)?.groupValues?.getOrNull(1)
        if (!nextDataJson.isNullOrBlank()) {
            runCatching {
                val root = NoctyHttp.json.parseToJsonElement(nextDataJson)
                val entity = findJsonObjectByKey(root, "entity")
                val entityTitle = entity?.get("title")?.jsonPrimitive?.content
                    ?: entity?.get("name")?.jsonPrimitive?.content
                if (!entityTitle.isNullOrBlank()) title = entityTitle
                val trackList = entity?.get("trackList")?.jsonArray.orEmpty()
                trackList.forEach { el ->
                    val obj = el.jsonObject
                    val t = obj["title"]?.jsonPrimitive?.content?.trim().orEmpty()
                    val a = obj["subtitle"]?.jsonPrimitive?.content?.trim().orEmpty()
                    val dur = obj["duration"]?.jsonPrimitive?.content?.toLongOrNull() ?: 200_000L
                    if (t.isNotBlank()) {
                        stubs.add(
                            ImportedTrackStub(
                                title = t,
                                artist = a.ifBlank { "Unknown Artist" },
                                durationMs = dur
                            )
                        )
                    }
                }
            }
        }

        // 2. Fallback: <script id="initial-state"> base64 JSON in newer Spotify web/embed builds
        if (stubs.isEmpty()) {
            val b64State = Regex("<script[^>]*id=\"initial-state\"[^>]*>(.*?)</script>", RegexOption.DOT_MATCHES_ALL)
                .find(html)?.groupValues?.getOrNull(1)?.trim()
            if (!b64State.isNullOrBlank()) {
                runCatching {
                    val decoded = String(Base64.decode(b64State, Base64.DEFAULT), Charsets.UTF_8)
                    val root = NoctyHttp.json.parseToJsonElement(decoded)
                    val entity = findJsonObjectByKey(root, "entity")
                    val entityTitle = entity?.get("title")?.jsonPrimitive?.content
                        ?: entity?.get("name")?.jsonPrimitive?.content
                    if (!entityTitle.isNullOrBlank()) title = entityTitle
                    val trackList = entity?.get("trackList")?.jsonArray.orEmpty()
                    trackList.forEach { el ->
                        val obj = el.jsonObject
                        val t = obj["title"]?.jsonPrimitive?.content?.trim().orEmpty()
                        val a = obj["subtitle"]?.jsonPrimitive?.content?.trim().orEmpty()
                        val dur = obj["duration"]?.jsonPrimitive?.content?.toLongOrNull() ?: 200_000L
                        if (t.isNotBlank()) {
                            stubs.add(ImportedTrackStub(title = t, artist = a.ifBlank { "Unknown Artist" }, durationMs = dur))
                        }
                    }
                }
            }
        }

        // 3. Fallback: fetch canonical page if embed yielded no tracks and inspect JSON-LD / meta tags
        if (stubs.isEmpty()) {
            val fullPage = mainHtml.ifBlank { fetchUrlBody(canonicalUrl) }
            if (fullPage.isNotBlank()) {
                val pageOgTitle = Regex("<meta\\s+property=\"og:title\"\\s+content=\"([^\"]+)\"")
                    .find(fullPage)?.groupValues?.getOrNull(1)?.let(::decodeHtml)
                if (!pageOgTitle.isNullOrBlank()) title = pageOgTitle

                val songUrlMatches = Regex("<meta\\s+name=\"music:song\"\\s+content=\"([^\"]+)\"")
                    .findAll(fullPage).toList()
                val songDesc = Regex("<meta\\s+(?:property|name)=\"og:description\"\\s+content=\"([^\"]+)\"")
                    .find(fullPage)?.groupValues?.getOrNull(1)?.let(::decodeHtml).orEmpty()

                val ldJsonMatches = Regex("<script[^>]*type=\"application/ld\\+json\"[^>]*>(.*?)</script>", RegexOption.DOT_MATCHES_ALL)
                    .findAll(fullPage)
                ldJsonMatches.forEach { match ->
                    runCatching {
                        val el = NoctyHttp.json.parseToJsonElement(match.groupValues[1])
                        val tracksArr = (el as? JsonObject)?.get("track") as? JsonArray
                        tracksArr?.forEach { item ->
                            val trObj = item as? JsonObject ?: return@forEach
                            val t = trObj["name"]?.jsonPrimitive?.content?.trim().orEmpty()
                            val a = (trObj["byArtist"] as? JsonArray)?.firstOrNull()?.let {
                                (it as? JsonObject)?.get("name")?.jsonPrimitive?.content
                            } ?: (trObj["byArtist"] as? JsonObject)?.get("name")?.jsonPrimitive?.content
                            if (t.isNotBlank()) {
                                stubs.add(ImportedTrackStub(title = t, artist = a.orEmpty().ifBlank { "Spotify Artist" }))
                            }
                        }
                    }
                }

                if (stubs.isEmpty() && kind == "track" && title.isNotBlank()) {
                    val artistGuess = songDesc.substringAfter("Song · ", "").substringBefore(" ·").ifBlank { "Spotify Artist" }
                    stubs.add(ImportedTrackStub(title = title, artist = artistGuess))
                }
                if (stubs.isEmpty() && songUrlMatches.isNotEmpty() && songDesc.isNotBlank()) {
                    // Best-effort comma-split when Spotify embeds track names in description
                    songDesc.split("·").firstOrNull()?.takeIf { it.isNotBlank() }?.let { summary ->
                        if (summary.length < 120) {
                            stubs.add(ImportedTrackStub(title = summary.trim(), artist = "Spotify"))
                        }
                    }
                }
            }
        }

        if (stubs.isEmpty()) {
            throw IllegalStateException("Daftar lagu tidak ditemukan pada link Spotify ini. Pastikan playlist bersifat publik.")
        }

        return ParsedExternalPlaylist(
            title = title.removeSuffix(" | Spotify").removeSuffix(" - playlist by Spotify").trim().ifBlank { "Playlist Spotify" },
            sourceService = ConnectedMusicService.SPOTIFY,
            stubs = stubs.distinctBy { "${it.title.lowercase()}|${it.artist.lowercase()}" }.take(60)
        )
    }

    private fun parseYoutubePublicUrl(url: String): ParsedExternalPlaylist {
        val listId = Regex("[?&]list=([A-Za-z0-9_-]+)").find(url)?.groupValues?.getOrNull(1)
            ?: Regex("/browse/VL([A-Za-z0-9_-]+)").find(url)?.groupValues?.getOrNull(1)

        val primaryUrl = if (!listId.isNullOrBlank()) {
            "https://www.youtube.com/playlist?list=$listId"
        } else url

        val primaryHtml = fetchUrlBody(primaryUrl, youtubeConsent = true)
        var (title, stubs) = if (primaryHtml.isNotBlank()) {
            extractYoutubeStubsFromHtml(primaryHtml)
        } else {
            "Playlist YouTube Music" to emptyList()
        }

        if (stubs.isEmpty() && !listId.isNullOrBlank()) {
            val ytmUrl = "https://music.youtube.com/playlist?list=$listId"
            val ytmHtml = fetchUrlBody(ytmUrl, youtubeConsent = true)
            if (ytmHtml.isNotBlank()) {
                val (ytmTitle, ytmStubs) = extractYoutubeStubsFromHtml(ytmHtml)
                if (ytmStubs.isNotEmpty()) {
                    title = ytmTitle
                    stubs = ytmStubs
                }
            }
        }

        if (stubs.isEmpty()) {
            throw IllegalStateException("Tidak ada lagu terdeteksi di playlist YouTube Music ini. Pastikan playlist bersifat publik / tidak terdaftar.")
        }
        return ParsedExternalPlaylist(
            title = title.removeSuffix(" - YouTube Music").removeSuffix(" - YouTube").trim().ifBlank { "Playlist YouTube Music" },
            sourceService = ConnectedMusicService.YOUTUBE_MUSIC,
            stubs = stubs.take(60)
        )
    }

    private fun extractYoutubeStubsFromHtml(html: String): Pair<String, List<ImportedTrackStub>> {
        val ogTitle = Regex("<meta\\s+property=\"og:title\"\\s+content=\"([^\"]+)\"")
            .find(html)?.groupValues?.getOrNull(1)?.let(::decodeHtml)
            ?: Regex("<title>(.*?)</title>", RegexOption.DOT_MATCHES_ALL)
                .find(html)?.groupValues?.getOrNull(1)?.let(::decodeHtml)
            ?: "Playlist YouTube Music"

        val stubs = mutableListOf<ImportedTrackStub>()

        val ytJsonMatch = Regex("(?:var\\s+ytInitialData|window\\[\"ytInitialData\"\\])\\s*=\\s*(\\{.*?\\});\\s*</script>", RegexOption.DOT_MATCHES_ALL)
            .find(html)?.groupValues?.getOrNull(1)

        val escapedYtmJson = if (ytJsonMatch.isNullOrBlank()) {
            Regex("initialData\\.push\\(\\{path:\\s*'/browse',\\s*params:[^,]+,\\s*data:\\s*'([^']+)'", RegexOption.DOT_MATCHES_ALL)
                .findAll(html)
                .lastOrNull()
                ?.groupValues?.getOrNull(1)
                ?.let(::unescapeJsHexString)
        } else null

        val jsonCandidate = ytJsonMatch ?: escapedYtmJson
        var resolvedTitle = ogTitle

        if (!jsonCandidate.isNullOrBlank()) {
            runCatching {
                val root = NoctyHttp.json.parseToJsonElement(jsonCandidate)
                findJsonObjectByKey(root, "playlistHeaderRenderer")?.let { header ->
                    extractText(header["title"])?.takeIf { it.isNotBlank() }?.let { resolvedTitle = it }
                }
                findJsonObjectByKey(root, "musicResponsiveHeaderRenderer")?.let { header ->
                    extractText(header["title"])?.takeIf { it.isNotBlank() }?.let { resolvedTitle = it }
                }
                collectYoutubePlaylistRenderers(root, stubs)
            }
        }

        return resolvedTitle to stubs.distinctBy { "${it.title.lowercase()}|${it.artist.lowercase()}" }
    }

    private fun collectYoutubePlaylistRenderers(node: JsonElement, out: MutableList<ImportedTrackStub>) {
        when (node) {
            is JsonObject -> {
                val videoRenderer = node["playlistVideoRenderer"]?.jsonObject
                    ?: node["playlistPanelVideoRenderer"]?.jsonObject
                if (videoRenderer != null) {
                    val rawTitle = extractText(videoRenderer["title"]).orEmpty()
                    val rawChannel = extractText(videoRenderer["shortBylineText"])
                        ?: extractText(videoRenderer["longBylineText"])
                        ?: ""
                    val cleaned = cleanMusicTitleAndArtist(rawTitle, rawChannel)
                    if (cleaned.first.isNotBlank()) {
                        val thumb = videoRenderer["thumbnail"]?.jsonObject
                            ?.get("thumbnails")?.jsonArray
                            ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.content
                        out.add(
                            ImportedTrackStub(
                                title = cleaned.first,
                                artist = cleaned.second,
                                coverUrl = thumb
                            )
                        )
                    }
                }

                val ytmRow = node["musicResponsiveListItemRenderer"]?.jsonObject
                if (ytmRow != null) {
                    val flexCols = ytmRow["flexColumns"] as? JsonArray
                    val col0 = (flexCols?.getOrNull(0) as? JsonObject)
                        ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObject
                        ?.get("text")
                    val col1 = (flexCols?.getOrNull(1) as? JsonObject)
                        ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObject
                        ?.get("text")
                    val songTitle = extractText(col0).orEmpty().trim()
                    val rawMeta = extractText(col1).orEmpty()
                    val artistGuess = rawMeta.split("•").firstOrNull()?.trim().orEmpty()
                    if (songTitle.isNotBlank()) {
                        val thumb = ytmRow["thumbnail"]?.jsonObject
                            ?.get("musicThumbnailRenderer")?.jsonObject
                            ?.get("thumbnail")?.jsonObject
                            ?.get("thumbnails")?.jsonArray
                            ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.content
                        out.add(
                            ImportedTrackStub(
                                title = songTitle,
                                artist = artistGuess.ifBlank { "YouTube Music" },
                                coverUrl = thumb
                            )
                        )
                    }
                }

                node.values.forEach { collectYoutubePlaylistRenderers(it, out) }
            }
            is JsonArray -> node.forEach { collectYoutubePlaylistRenderers(it, out) }
            else -> Unit
        }
    }

    private fun extractText(el: JsonElement?): String? {
        if (el == null) return null
        val obj = el as? JsonObject ?: return null
        obj["simpleText"]?.jsonPrimitive?.content?.let { return it }
        val runs = obj["runs"] as? JsonArray ?: return null
        return runs.mapNotNull { (it as? JsonObject)?.get("text")?.jsonPrimitive?.content }.joinToString("")
    }

    private fun cleanMusicTitleAndArtist(rawTitle: String, rawChannel: String): Pair<String, String> {
        val noTags = rawTitle
            .replace(Regex("\\([^)]*(Official|Video|Audio|Lyrics|Lirik|HD|MV|Visualizer)[^)]*\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\[[^\\]]*(Official|Video|Audio|Lyrics|Lirik|HD|MV|Visualizer)[^\\]]*\\]", RegexOption.IGNORE_CASE), "")
            .trim()
        val cleanChannel = rawChannel.replace(" - Topic", "", ignoreCase = true).trim()
        val dashParts = noTags.split(" - ", limit = 2)
        return if (dashParts.size == 2 && dashParts[0].length in 2..40 && dashParts[1].isNotBlank()) {
            dashParts[1].trim() to dashParts[0].trim()
        } else {
            noTags to cleanChannel.ifBlank { "YouTube Music" }
        }
    }

    private fun findJsonObjectByKey(node: JsonElement, key: String): JsonObject? {
        return when (node) {
            is JsonObject -> {
                node[key]?.let { it as? JsonObject }
                    ?: node.values.firstNotNullOfOrNull { findJsonObjectByKey(it, key) }
            }
            is JsonArray -> node.firstNotNullOfOrNull { findJsonObjectByKey(it, key) }
            else -> null
        }
    }

    private fun resolveRedirectUrl(url: String): String {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", DESKTOP_UA)
                .build()
            NoctyHttp.client.newCall(req).execute().use { resp ->
                resp.request.url.toString()
            }
        }.getOrDefault(url)
    }

    private fun unescapeJsHexString(raw: String): String {
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            if (raw[i] == '\\' && i + 1 < raw.length) {
                when (raw[i + 1]) {
                    'x' -> if (i + 3 < raw.length) {
                        val code = raw.substring(i + 2, i + 4).toIntOrNull(16)
                        if (code != null) {
                            sb.append(code.toChar())
                            i += 4
                            continue
                        }
                    }
                    'u' -> if (i + 5 < raw.length) {
                        val code = raw.substring(i + 2, i + 6).toIntOrNull(16)
                        if (code != null) {
                            sb.append(code.toChar())
                            i += 6
                            continue
                        }
                    }
                    '"', '\\', '/' -> {
                        sb.append(raw[i + 1])
                        i += 2
                        continue
                    }
                    'n' -> {
                        sb.append('\n')
                        i += 2
                        continue
                    }
                }
            }
            sb.append(raw[i])
            i++
        }
        return sb.toString()
    }

    private fun fetchUrlBody(url: String, youtubeConsent: Boolean = false): String {
        return runCatching {
            val builder = Request.Builder()
                .url(url)
                .header("User-Agent", DESKTOP_UA)
                .header("Accept-Language", "id-ID,id;q=0.9,en-US;q=0.8,en;q=0.7")
            if (youtubeConsent) {
                builder.header("Cookie", "CONSENT=YES+cb.20210328-17-p0.en+FX+678")
            }
            NoctyHttp.client.newCall(builder.build()).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
            }
        }.getOrElse { "" }
    }

    private fun decodeHtml(raw: String): String {
        val cleaned = raw.replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
        return runCatching { URLDecoder.decode(cleaned, "UTF-8") }.getOrDefault(cleaned)
    }

    suspend fun matchStubsInCatalog(
        stubs: List<ImportedTrackStub>,
        onProgress: (matchedCount: Int, totalCount: Int, accumulated: List<Track>) -> Unit
    ): List<Track> = withContext(Dispatchers.IO) {
        val total = stubs.size
        if (total == 0) return@withContext emptyList()
        val semaphore = Semaphore(4)
        val results = MutableList<Track?>(total) { null }
        var completed = 0

        coroutineScope {
            stubs.mapIndexed { idx, stub ->
                async {
                    val matched = semaphore.withPermit {
                        val query = "${stub.title} ${stub.artist}".trim()
                        val candidates = runCatching {
                            musicCatalogApi.searchDualMarket(query, limitPerMarket = 4)
                        }.getOrElse { emptyList() }

                        candidates.firstOrNull { cand ->
                            cand.title.contains(stub.title.take(8), ignoreCase = true) ||
                                cand.artist.contains(stub.artist.substringBefore(",").trim().take(6), ignoreCase = true)
                        } ?: candidates.firstOrNull() ?: Track(
                            id = "imp_${(stub.title + stub.artist).hashCode().toUInt()}",
                            title = stub.title,
                            artist = stub.artist,
                            album = stub.album.ifBlank { stub.artist },
                            coverUrl = stub.coverUrl,
                            durationMs = stub.durationMs,
                            moodTag = "Imported"
                        )
                    }
                    synchronized(results) {
                        results[idx] = matched
                        completed += 1
                        val listSoFar = results.filterNotNull()
                        onProgress(completed, total, listSoFar)
                    }
                }
            }.awaitAll()
        }
        results.filterNotNull()
    }

    private companion object {
        const val DESKTOP_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"
    }
}
