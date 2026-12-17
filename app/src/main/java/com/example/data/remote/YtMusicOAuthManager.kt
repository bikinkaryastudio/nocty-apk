package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.example.BuildConfig
import com.example.data.model.ConnectedMusicService
import com.example.data.model.ServicePlaylist
import com.example.data.model.Track
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request

data class YtMusicConnectedAccountResult(
    val accountLabel: String,
    val avatarUrl: String?,
    val accessToken: String,
    val playlists: List<ServicePlaylist>
)

sealed class YtMusicAuthStep {
    data class Authorized(val accessToken: String) : YtMusicAuthStep()
    data class NeedsResolution(val intentSender: android.content.IntentSender) : YtMusicAuthStep()
    data class Failed(val message: String) : YtMusicAuthStep()
}

/**
 * Public Google OAuth (`youtube.readonly`) + YouTube Data API v3 client for NOCTY.
 * Uses Google Identity Services AuthorizationClient for seamless 1-tap system consent,
 * and fetches real YouTube/YouTube Music playlists and tracks without fake/stub data.
 */
class YtMusicOAuthManager {

    companion object {
        const val SCOPE_YOUTUBE_READONLY = "https://www.googleapis.com/auth/youtube.readonly"
        const val SCOPE_USERINFO_PROFILE = "https://www.googleapis.com/auth/userinfo.profile"
        const val SCOPE_USERINFO_EMAIL = "https://www.googleapis.com/auth/userinfo.email"
        private const val YOUTUBE_API_BASE = "https://www.googleapis.com/youtube/v3"
        private const val USERINFO_URL = "https://www.googleapis.com/oauth2/v3/userinfo"
    }

    fun isWebClientIdConfigured(): Boolean {
        val id = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        return id.isNotBlank() &&
            !id.startsWith("YOUR_", ignoreCase = true) &&
            !id.startsWith("MY_", ignoreCase = true) &&
            !id.startsWith("<")
    }

    fun buildAuthorizationRequest(): AuthorizationRequest {
        val scopes = listOf(
            Scope(SCOPE_YOUTUBE_READONLY),
            Scope(SCOPE_USERINFO_PROFILE),
            Scope(SCOPE_USERINFO_EMAIL)
        )
        return AuthorizationRequest.builder()
            .setRequestedScopes(scopes)
            .build()
    }

    fun startAuthorization(
        activity: Activity,
        onResult: (YtMusicAuthStep) -> Unit
    ) {
        Identity.getAuthorizationClient(activity)
            .authorize(buildAuthorizationRequest())
            .addOnSuccessListener { authResult ->
                if (authResult.hasResolution()) {
                    val sender = authResult.pendingIntent?.intentSender
                    if (sender != null) {
                        onResult(YtMusicAuthStep.NeedsResolution(sender))
                    } else {
                        onResult(YtMusicAuthStep.Failed("Consent OAuth Google tidak tersedia."))
                    }
                } else {
                    val token = authResult.accessToken.orEmpty()
                    if (token.isNotBlank()) {
                        onResult(YtMusicAuthStep.Authorized(token))
                    } else {
                        onResult(YtMusicAuthStep.Failed("Token akses YouTube tidak diterima."))
                    }
                }
            }
            .addOnFailureListener { err ->
                val hint = if (!isWebClientIdConfigured()) {
                    "OAuth YouTube belum terhubung: konfigurasi GOOGLE_WEB_CLIENT_ID & Android OAuth Client untuk youtube.readonly, atau gunakan tombol Tempel Link."
                } else {
                    err.localizedMessage ?: "Gagal mengotorisasi akun Google untuk YouTube Music."
                }
                onResult(YtMusicAuthStep.Failed(hint))
            }
    }

    /**
     * Checks if Google Play Services already holds a silent OAuth grant for the user's signed-in Google account.
     * Never prompts UI; invokes [onSilentAuthorized] only when an access token is immediately available.
     */
    fun trySilentRefreshAccessToken(
        activity: Activity,
        onSilentAuthorized: (String) -> Unit,
        onUnavailable: () -> Unit = {}
    ) {
        Identity.getAuthorizationClient(activity)
            .authorize(buildAuthorizationRequest())
            .addOnSuccessListener { authResult ->
                val token = if (!authResult.hasResolution()) authResult.accessToken.orEmpty() else ""
                if (token.isNotBlank()) {
                    onSilentAuthorized(token)
                } else {
                    onUnavailable()
                }
            }
            .addOnFailureListener {
                onUnavailable()
            }
    }

    fun parseAuthorizationResultFromIntent(
        context: Context,
        data: Intent?
    ): Result<String> = runCatching {
        val result: AuthorizationResult = Identity.getAuthorizationClient(context)
            .getAuthorizationResultFromIntent(data)
        val token = result.accessToken.orEmpty()
        if (token.isBlank()) {
            throw IllegalStateException("Akses YouTube Music dibatalkan atau token kosong.")
        }
        token
    }

    suspend fun fetchConnectedAccountLibrary(
        accessToken: String
    ): Result<YtMusicConnectedAccountResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanToken = accessToken.removePrefix("Bearer ").trim()
            if (cleanToken.isBlank()) {
                throw IllegalStateException("Token akses Google kosong.")
            }

            var accountLabel = ""
            var avatarUrl: String? = null

            // 1. Userinfo (Google Name, Email, Avatar)
            runCatching {
                val req = Request.Builder()
                    .url(USERINFO_URL)
                    .header("Authorization", "Bearer $cleanToken")
                    .build()
                NoctyHttp.client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val obj = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                        accountLabel = obj["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                            ?: obj["email"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        avatarUrl = obj["picture"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    }
                }
            }

            // 2. YouTube Channel Snippet fallback / enrichment
            if (accountLabel.isBlank() || avatarUrl.isNullOrBlank()) {
                runCatching {
                    val req = Request.Builder()
                        .url("$YOUTUBE_API_BASE/channels?part=snippet&mine=true")
                        .header("Authorization", "Bearer $cleanToken")
                        .build()
                    NoctyHttp.client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val root = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                            val firstItem = (root["items"] as? JsonArray)?.firstOrNull() as? JsonObject
                            val snippet = firstItem?.get("snippet") as? JsonObject
                            if (accountLabel.isBlank()) {
                                accountLabel = snippet?.get("title")?.jsonPrimitive?.contentOrNull.orEmpty()
                            }
                            if (avatarUrl.isNullOrBlank()) {
                                avatarUrl = extractBestThumbnail(snippet?.get("thumbnails") as? JsonObject)
                            }
                        }
                    }
                }
            }

            val playlists = mutableListOf<ServicePlaylist>()

            // 3. Liked Music (LM) preview check + myRating=like fallback
            runCatching {
                var likedTracks: List<Track> = emptyList()
                var totalLiked = 0
                val likedReq = Request.Builder()
                    .url("$YOUTUBE_API_BASE/playlistItems?part=snippet,contentDetails&playlistId=LM&maxResults=25")
                    .header("Authorization", "Bearer $cleanToken")
                    .build()
                NoctyHttp.client.newCall(likedReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val root = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                        val items = (root["items"] as? JsonArray) ?: JsonArray(emptyList())
                        totalLiked = (root["pageInfo"] as? JsonObject)?.get("totalResults")?.jsonPrimitive?.intOrNull
                            ?: items.size
                        likedTracks = parsePlaylistItemTracks(items, "Lagu yang Disukai")
                    }
                }
                if (likedTracks.isEmpty()) {
                    val likedVideosReq = Request.Builder()
                        .url("$YOUTUBE_API_BASE/videos?part=snippet,contentDetails&myRating=like&maxResults=25")
                        .header("Authorization", "Bearer $cleanToken")
                        .build()
                    NoctyHttp.client.newCall(likedVideosReq).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val root = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                            val items = (root["items"] as? JsonArray) ?: JsonArray(emptyList())
                            totalLiked = (root["pageInfo"] as? JsonObject)?.get("totalResults")?.jsonPrimitive?.intOrNull
                                ?: items.size
                            likedTracks = parseLikedVideoTracks(items, "Lagu yang Disukai")
                        }
                    }
                }
                if (likedTracks.isNotEmpty() || totalLiked > 0) {
                    playlists.add(
                        ServicePlaylist(
                            id = "ytm_LM",
                            serviceCode = ConnectedMusicService.YOUTUBE_MUSIC.code,
                            name = "Lagu yang Disukai",
                            subtitle = "$totalLiked lagu • YouTube Music",
                            coverUrl = likedTracks.firstOrNull()?.coverUrl,
                            matchedTracks = likedTracks,
                            isLikedCollection = true,
                            totalTrackCount = totalLiked.coerceAtLeast(likedTracks.size),
                            sourceUrl = "https://music.youtube.com/playlist?list=LM",
                            privacyLabel = "Privat"
                        )
                    )
                }
            }

            // 4. Real user playlists (paginated, including private/unlisted/public)
            var nextPageToken: String? = null
            var pageGuard = 0
            do {
                pageGuard++
                val pageParam = if (!nextPageToken.isNullOrBlank()) "&pageToken=$nextPageToken" else ""
                val url = "$YOUTUBE_API_BASE/playlists?part=snippet,contentDetails,status&mine=true&maxResults=50$pageParam"
                val req = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $cleanToken")
                    .build()
                var nextTok: String? = null
                NoctyHttp.client.newCall(req).execute().use { resp ->
                    if (resp.code == 401 || resp.code == 403) {
                        throw IllegalStateException("Sesi YouTube Music berakhir atau izin youtube.readonly ditolak (${resp.code}).")
                    }
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Gagal mengambil playlist YouTube (${resp.code}).")
                    }
                    val root = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                    nextTok = root["nextPageToken"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    val items = (root["items"] as? JsonArray).orEmpty()
                    items.forEach { el ->
                        val plObj = el as? JsonObject ?: return@forEach
                        val id = plObj["id"]?.jsonPrimitive?.contentOrNull ?: return@forEach
                        val snippet = plObj["snippet"] as? JsonObject
                        val details = plObj["contentDetails"] as? JsonObject
                        val statusObj = plObj["status"] as? JsonObject
                        val privacyStatus = statusObj?.get("privacyStatus")?.jsonPrimitive?.contentOrNull?.lowercase()
                        val privacyLabel = when (privacyStatus) {
                            "private" -> "Privat"
                            "unlisted" -> "Tidak Publik"
                            else -> "Publik"
                        }
                        val title = snippet?.get("title")?.jsonPrimitive?.contentOrNull?.trim()
                            ?.ifBlank { "Playlist YouTube" } ?: "Playlist YouTube"
                        val thumb = extractBestThumbnail(snippet?.get("thumbnails") as? JsonObject)
                        val count = details?.get("itemCount")?.jsonPrimitive?.intOrNull ?: 0
                        playlists.add(
                            ServicePlaylist(
                                id = "ytm_$id",
                                serviceCode = ConnectedMusicService.YOUTUBE_MUSIC.code,
                                name = title,
                                subtitle = "$count lagu • YouTube Music",
                                coverUrl = thumb,
                                isLikedCollection = false,
                                totalTrackCount = count,
                                sourceUrl = "https://music.youtube.com/playlist?list=$id",
                                privacyLabel = privacyLabel
                            )
                        )
                    }
                }
                nextPageToken = nextTok
            } while (!nextPageToken.isNullOrBlank() && pageGuard < 8)

            YtMusicConnectedAccountResult(
                accountLabel = accountLabel.ifBlank { "YouTube Music Account" },
                avatarUrl = avatarUrl,
                accessToken = cleanToken,
                playlists = playlists.distinctBy { it.id }
            )
        }
    }

    suspend fun fetchPlaylistTracks(
        playlist: ServicePlaylist,
        accessToken: String?,
        onProgress: (fetched: Int, total: Int, title: String, status: String) -> Unit
    ): Result<List<Track>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanToken = accessToken?.removePrefix("Bearer ")?.trim().orEmpty()
            if (cleanToken.isBlank()) {
                throw IllegalStateException("Sesi YouTube Music belum terotorisasi. Hubungkan ulang akun Google kamu.")
            }
            val listId = playlist.id.removePrefix("ytm_").ifBlank {
                Regex("list=([A-Za-z0-9_-]+)").find(playlist.sourceUrl.orEmpty())?.groupValues?.getOrNull(1).orEmpty()
            }
            if (listId.isBlank()) {
                throw IllegalStateException("ID playlist YouTube tidak valid.")
            }

            val collected = mutableListOf<Track>()
            var nextPageToken: String? = null
            var totalExpected = playlist.totalTrackCount
            var pageGuard = 0

            onProgress(
                0,
                totalExpected,
                playlist.name,
                if (totalExpected > 0) "Mengambil 0 / $totalExpected lagu dari YouTube..." else "Mengambil daftar lagu YouTube..."
            )

            do {
                pageGuard++
                val pageParam = if (!nextPageToken.isNullOrBlank()) "&pageToken=$nextPageToken" else ""
                val url = "$YOUTUBE_API_BASE/playlistItems?part=snippet,contentDetails&playlistId=$listId&maxResults=50$pageParam"
                val req = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $cleanToken")
                    .build()
                var nextTok: String? = null
                var okPage = false
                NoctyHttp.client.newCall(req).execute().use { resp ->
                    if (resp.code == 401 || resp.code == 403) {
                        throw IllegalStateException("Token YouTube kedaluwarsa. Ketuk Hubungkan Ulang untuk menyegarkan sesi.")
                    }
                    if (resp.isSuccessful) {
                        okPage = true
                        val root = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                        nextTok = root["nextPageToken"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                        val pageTotal = (root["pageInfo"] as? JsonObject)?.get("totalResults")?.jsonPrimitive?.intOrNull ?: 0
                        if (pageTotal > totalExpected) totalExpected = pageTotal
                        val items = (root["items"] as? JsonArray) ?: JsonArray(emptyList())
                        collected.addAll(parsePlaylistItemTracks(items, playlist.name))
                    } else if (!playlist.isLikedCollection && listId != "LM") {
                        throw IllegalStateException("Gagal memuat isi playlist YouTube (${resp.code}).")
                    }
                }
                if (!okPage) break
                val target = totalExpected.coerceAtLeast(collected.size)
                onProgress(
                    collected.size,
                    target,
                    playlist.name,
                    "Menarik daftar lagu YouTube: ${collected.size} / $target lagu..."
                )
                nextPageToken = nextTok
            } while (!nextPageToken.isNullOrBlank() && collected.size < 500 && pageGuard < 12)

            if (collected.isEmpty() && (playlist.isLikedCollection || listId == "LM")) {
                var likedPageTok: String? = null
                var likedGuard = 0
                do {
                    likedGuard++
                    val pageParam = if (!likedPageTok.isNullOrBlank()) "&pageToken=$likedPageTok" else ""
                    val likedReq = Request.Builder()
                        .url("$YOUTUBE_API_BASE/videos?part=snippet,contentDetails&myRating=like&maxResults=50$pageParam")
                        .header("Authorization", "Bearer $cleanToken")
                        .build()
                    var nextTok: String? = null
                    NoctyHttp.client.newCall(likedReq).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val root = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                            nextTok = root["nextPageToken"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                            val pageTotal = (root["pageInfo"] as? JsonObject)?.get("totalResults")?.jsonPrimitive?.intOrNull ?: 0
                            if (pageTotal > totalExpected) totalExpected = pageTotal
                            val items = (root["items"] as? JsonArray) ?: JsonArray(emptyList())
                            collected.addAll(parseLikedVideoTracks(items, playlist.name))
                        }
                    }
                    val target = totalExpected.coerceAtLeast(collected.size)
                    onProgress(
                        collected.size,
                        target,
                        playlist.name,
                        "Menarik Lagu yang Disukai: ${collected.size} / $target lagu..."
                    )
                    likedPageTok = nextTok
                } while (!likedPageTok.isNullOrBlank() && collected.size < 500 && likedGuard < 10)
            }

            val deduped = collected.distinctBy { it.videoId ?: it.id }
            if (deduped.isEmpty()) {
                throw IllegalStateException("Playlist '${playlist.name}' kosong atau tidak memiliki video yang dapat diputar.")
            }
            deduped
        }
    }

    private fun parseLikedVideoTracks(items: JsonArray, albumName: String): List<Track> {
        return items.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val videoId = obj["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val snippet = obj["snippet"] as? JsonObject ?: return@mapNotNull null
            val rawTitle = snippet["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (rawTitle.isBlank()) return@mapNotNull null
            val rawChannel = snippet["channelTitle"]?.jsonPrimitive?.contentOrNull ?: "YouTube Music"
            val cleanArtist = rawChannel
                .removeSuffix(" - Topic")
                .removeSuffix("VEVO")
                .trim()
                .ifBlank { "YouTube Music" }
            val thumb = extractBestThumbnail(snippet["thumbnails"] as? JsonObject)
                ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
            Track(
                id = "yt_$videoId",
                title = rawTitle,
                artist = cleanArtist,
                album = albumName,
                coverUrl = thumb,
                videoId = videoId,
                durationMs = 210_000L,
                moodTag = "YouTube Music"
            )
        }
    }

    private fun parsePlaylistItemTracks(items: JsonArray, albumName: String): List<Track> {
        return items.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val snippet = obj["snippet"] as? JsonObject ?: return@mapNotNull null
            val details = obj["contentDetails"] as? JsonObject
            val rawTitle = snippet["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (rawTitle.isBlank() ||
                rawTitle.equals("Private video", ignoreCase = true) ||
                rawTitle.equals("Deleted video", ignoreCase = true)
            ) {
                return@mapNotNull null
            }
            val videoId = details?.get("videoId")?.jsonPrimitive?.contentOrNull
                ?: (snippet["resourceId"] as? JsonObject)?.get("videoId")?.jsonPrimitive?.contentOrNull
                ?: return@mapNotNull null

            val rawChannel = snippet["videoOwnerChannelTitle"]?.jsonPrimitive?.contentOrNull
                ?: snippet["channelTitle"]?.jsonPrimitive?.contentOrNull
                ?: "YouTube Music"
            val cleanArtist = rawChannel
                .removeSuffix(" - Topic")
                .removeSuffix("VEVO")
                .trim()
                .ifBlank { "YouTube Music" }

            val thumb = extractBestThumbnail(snippet["thumbnails"] as? JsonObject)
                ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

            Track(
                id = "yt_$videoId",
                title = rawTitle,
                artist = cleanArtist,
                album = albumName,
                coverUrl = thumb,
                videoId = videoId,
                durationMs = 210_000L,
                moodTag = "YouTube Music"
            )
        }
    }

    private fun extractBestThumbnail(thumbnails: JsonObject?): String? {
        if (thumbnails == null) return null
        val keys = listOf("maxres", "standard", "high", "medium", "default")
        for (k in keys) {
            val url = (thumbnails[k] as? JsonObject)?.get("url")?.jsonPrimitive?.contentOrNull
            if (!url.isNullOrBlank()) return url
        }
        return null
    }
}
