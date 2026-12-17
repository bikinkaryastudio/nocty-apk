package com.example.data.remote

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.BuildConfig
import com.example.data.local.NoctyEncryptedSessionStore
import com.example.data.model.ConnectedMusicService
import com.example.data.model.ServicePlaylist
import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.security.SecureRandom

data class SpotifyTokenResult(
    val accessToken: String,
    val refreshToken: String? = null,
    val expiresAtMs: Long = 0L,
    val authMode: String = "oauth_pkce"
)

data class SpotifyConnectedLibraryResult(
    val accountLabel: String,
    val playlists: List<ServicePlaylist>,
    val tokenResult: SpotifyTokenResult,
    val avatarUrl: String? = null
)

data class SpotifyImportedPlaylistResult(
    val title: String,
    val coverUrl: String?,
    val tracks: List<Track>,
    val totalReported: Int
)

data class SpotifyProfileImportResult(
    val userId: String,
    val displayName: String,
    val publicPlaylists: List<ServicePlaylist>,
    val featuredPlaylistTitle: String,
    val featuredTracks: List<Track>,
    val totalReported: Int,
    val avatarUrl: String? = null
)

data class SpotifyWorkerSyncResult(
    val userId: String,
    val displayName: String,
    val avatarUrl: String?,
    val targetUrl: String,
    val playlists: List<ServicePlaylist>,
    val featuredPlaylistTitle: String,
    val featuredTracks: List<Track>,
    val totalReported: Int
)

class SpotifyImportManager(
    private val encryptedSessionStore: NoctyEncryptedSessionStore? = null
) {

    companion object {
        const val REDIRECT_URI = "nocty://spotify-callback"
        const val SPOTIFY_PACKAGE_NAME = "com.spotify.music"
        private const val OAUTH_SCOPES =
            "user-read-private playlist-read-private playlist-read-collaborative user-library-read"
        private const val PKCE_PREFS = "nocty_spotify_pkce_state"
        private const val KEY_VERIFIER = "code_verifier"
        private const val KEY_STATE = "oauth_state"
        private const val MAX_IMPORT_TRACKS = 2500
        private const val SPOTIFY_SYNC_WORKER_URL = "https://noctypodcast.bikinkaryastudio.workers.dev/spotify-sync"
        private const val WEB_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

        fun isSpotifyAppInstalled(context: Context): Boolean = runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(SPOTIFY_PACKAGE_NAME, 0)
            true
        }.getOrDefault(false)
    }

    fun isOAuthPkceConfigured(): Boolean {
        val id = BuildConfig.SPOTIFY_CLIENT_ID.trim()
        return id.isNotBlank() &&
            !id.startsWith("YOUR_", ignoreCase = true) &&
            !id.startsWith("MY_", ignoreCase = true)
    }

    fun buildAuthorizationUri(context: Context): Uri {
        val verifierBytes = ByteArray(64)
        SecureRandom().nextBytes(verifierBytes)
        val codeVerifier = Base64.encodeToString(
            verifierBytes,
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(codeVerifier.toByteArray(Charsets.US_ASCII))
        val codeChallenge = Base64.encodeToString(
            digest,
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )
        val stateBytes = ByteArray(16)
        SecureRandom().nextBytes(stateBytes)
        val state = Base64.encodeToString(
            stateBytes,
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )

        context.getSharedPreferences(PKCE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_VERIFIER, codeVerifier)
            .putString(KEY_STATE, state)
            .apply()

        return Uri.parse("https://accounts.spotify.com/authorize").buildUpon()
            .appendQueryParameter("client_id", BuildConfig.SPOTIFY_CLIENT_ID.trim())
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", codeChallenge)
            .appendQueryParameter("scope", OAUTH_SCOPES)
            .appendQueryParameter("state", state)
            .appendQueryParameter("show_dialog", "true")
            .build()
    }

    suspend fun exchangePkceCodeForToken(
        context: Context,
        code: String,
        returnedState: String?
    ): Result<SpotifyTokenResult> = withContext(Dispatchers.IO) {
        runCatching {
            val prefs = context.getSharedPreferences(PKCE_PREFS, Context.MODE_PRIVATE)
            val savedVerifier = prefs.getString(KEY_VERIFIER, null)
                ?: throw IllegalStateException("Sesi PKCE Spotify tidak ditemukan. Silakan ulangi login.")
            val savedState = prefs.getString(KEY_STATE, null)
            if (!savedState.isNullOrBlank() && !returnedState.isNullOrBlank() && savedState != returnedState) {
                throw IllegalStateException("Validasi state OAuth Spotify tidak cocok.")
            }
            prefs.edit().remove(KEY_VERIFIER).remove(KEY_STATE).apply()

            val form = FormBody.Builder()
                .add("grant_type", "authorization_code")
                .add("code", code)
                .add("redirect_uri", REDIRECT_URI)
                .add("client_id", BuildConfig.SPOTIFY_CLIENT_ID.trim())
                .add("code_verifier", savedVerifier)
                .build()

            val req = Request.Builder()
                .url("https://accounts.spotify.com/api/token")
                .post(form)
                .header("User-Agent", WEB_UA)
                .build()

            NoctyHttp.client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Token exchange Spotify gagal (${resp.code})")
                }
                val root = NoctyHttp.json.parseToJsonElement(body).jsonObject
                val access = root["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (access.isBlank()) {
                    throw IllegalStateException("Access token Spotify kosong")
                }
                val refresh = root["refresh_token"]?.jsonPrimitive?.contentOrNull
                val expiresIn = root["expires_in"]?.jsonPrimitive?.longOrNull ?: 3600L
                SpotifyTokenResult(
                    accessToken = access,
                    refreshToken = refresh,
                    expiresAtMs = System.currentTimeMillis() + (expiresIn * 1000L),
                    authMode = "oauth_pkce"
                )
            }
        }
    }

    suspend fun refreshOAuthTokenIfNeeded(): String? = withContext(Dispatchers.IO) {
        val store = encryptedSessionStore ?: return@withContext null
        val storedCred = store.loadSessionToken(ConnectedMusicService.SPOTIFY) ?: return@withContext null
        val authMode = store.loadAuthMode(ConnectedMusicService.SPOTIFY)
        if (authMode == "oauth_pkce") {
            val expiresAt = store.loadTokenExpiresAtMs(ConnectedMusicService.SPOTIFY)
            val refresh = store.loadRefreshToken(ConnectedMusicService.SPOTIFY)
            if (expiresAt > 0L && System.currentTimeMillis() >= (expiresAt - 60_000L) && !refresh.isNullOrBlank() && isOAuthPkceConfigured()) {
                val refreshed = refreshPkceToken(refresh)
                if (refreshed != null) {
                    store.updateToken(
                        service = ConnectedMusicService.SPOTIFY,
                        newToken = refreshed.accessToken,
                        refreshToken = refreshed.refreshToken,
                        expiresAtMs = refreshed.expiresAtMs
                    )
                    return@withContext refreshed.accessToken
                }
            }
            if (!storedCred.contains("sp_dc=")) return@withContext storedCred
        }
        if (storedCred.startsWith("bearer:", ignoreCase = true)) {
            return@withContext storedCred.removePrefix("bearer:").trim()
        }
        // Web session cookie -> obtain fresh web player access token
        resolveWebAccessTokenFromCookie(storedCred)
    }

    private fun refreshPkceToken(refreshToken: String): SpotifyTokenResult? = runCatching {
        val form = FormBody.Builder()
            .add("grant_type", "refresh_token")
            .add("refresh_token", refreshToken)
            .add("client_id", BuildConfig.SPOTIFY_CLIENT_ID.trim())
            .build()
        val req = Request.Builder()
            .url("https://accounts.spotify.com/api/token")
            .post(form)
            .header("User-Agent", WEB_UA)
            .build()
        NoctyHttp.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val root = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
            val access = root["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (access.isBlank()) return@use null
            val nextRefresh = root["refresh_token"]?.jsonPrimitive?.contentOrNull ?: refreshToken
            val expiresIn = root["expires_in"]?.jsonPrimitive?.longOrNull ?: 3600L
            SpotifyTokenResult(
                accessToken = access,
                refreshToken = nextRefresh,
                expiresAtMs = System.currentTimeMillis() + (expiresIn * 1000L),
                authMode = "oauth_pkce"
            )
        }
    }.getOrNull()

    suspend fun fetchConnectedAccountLibrary(
        tokenOrCookie: String,
        preferredAccountLabel: String = "",
        refreshToken: String? = null,
        expiresAtMs: Long = 0L,
        authMode: String = "web_session"
    ): Result<SpotifyConnectedLibraryResult> = withContext(Dispatchers.IO) {
        runCatching {
            val accessToken = when {
                authMode == "oauth_pkce" && !tokenOrCookie.contains("sp_dc=") ->
                    tokenOrCookie.removePrefix("bearer:").trim()
                tokenOrCookie.startsWith("bearer:", ignoreCase = true) ->
                    tokenOrCookie.removePrefix("bearer:").trim()
                tokenOrCookie.contains("=") ->
                    resolveWebAccessTokenFromCookie(tokenOrCookie)
                        ?: throw IllegalStateException("Sesi web Spotify kedaluwarsa. Silakan login ulang.")
                else -> tokenOrCookie
            }

            val (fetchedName, fetchedAvatar) = fetchSpotifyProfileInfo(accessToken)
            val profileName = fetchedName.ifBlank {
                preferredAccountLabel.ifBlank { "Spotify User" }
            }

            val playlists = mutableListOf<ServicePlaylist>()

            // 1. Lagu yang Disukai (/v1/me/tracks) dengan paginasi penuh
            val likedTracks = fetchPaginatedLikedTracks(accessToken)
            playlists.add(
                ServicePlaylist(
                    id = "spotify_liked_songs",
                    serviceCode = ConnectedMusicService.SPOTIFY.code,
                    name = "Lagu yang Disukai",
                    subtitle = "${likedTracks.size} lagu tersimpan • Spotify",
                    coverUrl = likedTracks.firstOrNull()?.coverUrl,
                    matchedTracks = likedTracks,
                    isLikedCollection = true,
                    totalTrackCount = likedTracks.size,
                    sourceUrl = "https://open.spotify.com/collection/tracks",
                    privacyLabel = "Privat"
                )
            )

            // 2. Seluruh Playlist Pengguna (/v1/me/playlists) dengan paginasi penuh
            var nextUrl: String? = "https://api.spotify.com/v1/me/playlists?limit=50&offset=0"
            var pageGuard = 0
            while (!nextUrl.isNullOrBlank() && pageGuard < 20) {
                pageGuard++
                val req = Request.Builder()
                    .url(nextUrl)
                    .header("Authorization", "Bearer $accessToken")
                    .header("User-Agent", WEB_UA)
                    .build()
                var fetchedNext: String? = null
                NoctyHttp.client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val root = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                    fetchedNext = root["next"]?.jsonPrimitive?.contentOrNull
                    val items = root["items"]?.jsonArray.orEmpty()
                    items.forEach { el ->
                        val plObj = el as? JsonObject ?: return@forEach
                        val id = plObj["id"]?.jsonPrimitive?.contentOrNull ?: return@forEach
                        val name = plObj["name"]?.jsonPrimitive?.contentOrNull?.ifBlank { "Playlist Spotify" }
                            ?: "Playlist Spotify"
                        val total = plObj["tracks"]?.jsonObject?.get("total")?.jsonPrimitive?.intOrNull ?: 0
                        val cover = plObj["images"]?.jsonArray?.firstOrNull()?.jsonObject
                            ?.get("url")?.jsonPrimitive?.contentOrNull
                        val isCollab = plObj["collaborative"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull() == true
                        val isPublic = plObj["public"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull()
                        val privacy = when {
                            isCollab -> "Kolaboratif"
                            isPublic == false -> "Privat"
                            else -> "Publik"
                        }
                        playlists.add(
                            ServicePlaylist(
                                id = "spotify_$id",
                                serviceCode = ConnectedMusicService.SPOTIFY.code,
                                name = name,
                                subtitle = "$total lagu • Spotify",
                                coverUrl = cover,
                                isLikedCollection = false,
                                totalTrackCount = total,
                                sourceUrl = "https://open.spotify.com/playlist/$id",
                                privacyLabel = privacy
                            )
                        )
                    }
                }
                nextUrl = fetchedNext
            }

            // 3. Pathfinder libraryV3 fallback if Web API /v1/me/playlists yielded 0 playlists
            if (playlists.size <= 1) {
                val pathfinderPlaylists = fetchLibraryPlaylistsPathfinder(accessToken)
                pathfinderPlaylists.forEach { pl ->
                    if (playlists.none { it.id == pl.id }) {
                        playlists.add(pl)
                    }
                }
            }

            SpotifyConnectedLibraryResult(
                accountLabel = profileName,
                playlists = playlists.distinctBy { it.id },
                tokenResult = SpotifyTokenResult(
                    accessToken = if (authMode == "oauth_pkce") accessToken else tokenOrCookie,
                    refreshToken = refreshToken,
                    expiresAtMs = expiresAtMs,
                    authMode = authMode
                ),
                avatarUrl = fetchedAvatar
            )
        }
    }

    suspend fun fetchConnectedPlaylistAllTracks(
        playlist: ServicePlaylist,
        onProgress: (fetched: Int, total: Int, title: String, status: String) -> Unit
    ): Result<List<Track>> = withContext(Dispatchers.IO) {
        if (playlist.isLikedCollection) {
            val token = refreshOAuthTokenIfNeeded()
            if (!token.isNullOrBlank()) {
                val refreshedLiked = fetchPaginatedLikedTracks(token) { count, total ->
                    onProgress(count, total, playlist.name, "Menarik Lagu yang Disukai: $count / $total lagu...")
                }
                if (refreshedLiked.isNotEmpty()) return@withContext Result.success(refreshedLiked)
            }
            if (playlist.matchedTracks.isNotEmpty()) {
                return@withContext Result.success(playlist.matchedTracks)
            }
        }
        val cleanId = playlist.id.removePrefix("spotify_")
        val activeToken = refreshOAuthTokenIfNeeded()
        if (!activeToken.isNullOrBlank() && !cleanId.startsWith("liked")) {
            val webApiRes = fetchPlaylistPaginatedWebApi(cleanId, activeToken, onProgress)
            if (webApiRes != null && webApiRes.tracks.isNotEmpty()) {
                return@withContext Result.success(webApiRes.tracks)
            }
            val pfRes = fetchPlaylistPaginatedPathfinder(cleanId, activeToken, onProgress)
            if (pfRes != null && pfRes.tracks.isNotEmpty()) {
                return@withContext Result.success(pfRes.tracks)
            }
        }
        val url = playlist.sourceUrl ?: "https://open.spotify.com/playlist/$cleanId"
        importSpotifyPlaylistByUrl(url, onProgress).map { it.tracks }
    }

    suspend fun importSpotifyPlaylistByUrl(
        rawUrl: String,
        onProgress: (fetched: Int, total: Int, title: String, status: String) -> Unit
    ): Result<SpotifyImportedPlaylistResult> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = rawUrl.trim()
            val normalizedUri = when {
                trimmed.startsWith("spotify:playlist:", ignoreCase = true) ->
                    "https://open.spotify.com/playlist/${trimmed.substringAfterLast(":")}"
                trimmed.startsWith("spotify:album:", ignoreCase = true) ->
                    "https://open.spotify.com/album/${trimmed.substringAfterLast(":")}"
                trimmed.startsWith("spotify:track:", ignoreCase = true) ->
                    "https://open.spotify.com/track/${trimmed.substringAfterLast(":")}"
                trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
                else -> "https://$trimmed"
            }

            val resolvedUrl = if (Regex("(playlist|album|track)/([A-Za-z0-9]+)").containsMatchIn(normalizedUri)) {
                normalizedUri
            } else {
                resolveRedirectUrl(normalizedUri)
            }

            val match = Regex("(playlist|album|track)/([A-Za-z0-9]+)").find(resolvedUrl)
                ?: throw IllegalArgumentException("Tautan Spotify tidak valid. Gunakan link playlist/album/lagu open.spotify.com.")
            val kind = match.groupValues[1].lowercase()
            val id = match.groupValues[2]

            val userToken = refreshOAuthTokenIfNeeded()
            val publicToken = if (userToken.isNullOrBlank()) acquirePublicSpotifyToken(kind, id) else null
            val activeToken = userToken ?: publicToken

            when (kind) {
                "track" -> {
                    if (!activeToken.isNullOrBlank()) {
                        fetchSingleTrackWebApi(id, activeToken)?.let { track ->
                            onProgress(1, 1, track.title, "Menarik lagu Spotify: 1 / 1 lagu...")
                            return@runCatching SpotifyImportedPlaylistResult(
                                title = track.title,
                                coverUrl = track.coverUrl,
                                tracks = listOf(track),
                                totalReported = 1
                            )
                        }
                    }
                    fetchFromEmbedFallback(kind, id, onProgress)
                }
                "album" -> {
                    if (!activeToken.isNullOrBlank()) {
                        val apiRes = fetchAlbumPaginatedWebApi(id, activeToken, onProgress)
                        if (apiRes != null && apiRes.tracks.isNotEmpty()) {
                            return@runCatching apiRes
                        }
                    }
                    fetchFromEmbedFallback(kind, id, onProgress)
                }
                else -> {
                    // 1. Primary: Spotify Web API v1 with full offset=0, 100, 200... pagination
                    if (!activeToken.isNullOrBlank()) {
                        val apiRes = fetchPlaylistPaginatedWebApi(id, activeToken, onProgress)
                        if (apiRes != null && apiRes.tracks.isNotEmpty()) {
                            return@runCatching apiRes
                        }
                    }
                    // 2. Secondary: Spotify Pathfinder GraphQL with anonymous/web token & offset pagination
                    val pfToken = activeToken ?: acquirePublicSpotifyToken(kind, id)
                    if (!pfToken.isNullOrBlank()) {
                        val pfRes = fetchPlaylistPaginatedPathfinder(id, pfToken, onProgress)
                        if (pfRes != null && pfRes.tracks.isNotEmpty()) {
                            return@runCatching pfRes
                        }
                    }
                    // 3. Fallback: Spotify Embed / Canonical HTML parser
                    fetchFromEmbedFallback(kind, id, onProgress)
                }
            }
        }
    }

    suspend fun importSpotifyUserProfileByUrl(
        rawUrl: String,
        onProgress: (fetched: Int, total: Int, title: String, status: String) -> Unit
    ): Result<SpotifyProfileImportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = rawUrl.trim()
            val normalizedUri = when {
                trimmed.startsWith("spotify:user:", ignoreCase = true) ->
                    "https://open.spotify.com/user/${trimmed.substringAfterLast(":")}"
                trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
                else -> "https://$trimmed"
            }
            val resolved = if (Regex("user/([A-Za-z0-9._-]+)").containsMatchIn(normalizedUri)) {
                normalizedUri
            } else {
                resolveRedirectUrl(normalizedUri)
            }
            val userId = Regex("user/([A-Za-z0-9._-]+)").find(resolved)?.groupValues?.getOrNull(1)
                ?: throw IllegalArgumentException("Tautan profil Spotify tidak valid. Gunakan format open.spotify.com/user/...")

            onProgress(0, 0, "Profil $userId", "Membaca profil publik Spotify ($userId)...")

            val activeToken = refreshOAuthTokenIfNeeded()
                ?: resolveWebAccessTokenFromCookie("")
                ?: acquirePublicSpotifyToken("user", userId)

            var displayName = userId
            var avatarUrl: String? = null
            val publicPlaylists = mutableListOf<ServicePlaylist>()

            // 1. Try Spotify Web API /v1/users/{userId} and /playlists with full offset pagination
            if (!activeToken.isNullOrBlank()) {
                runCatching {
                    val userReq = Request.Builder()
                        .url("https://api.spotify.com/v1/users/$userId")
                        .header("Authorization", "Bearer $activeToken")
                        .header("User-Agent", WEB_UA)
                        .build()
                    NoctyHttp.client.newCall(userReq).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val obj = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                            obj["display_name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let {
                                displayName = it
                            }
                            avatarUrl = obj["images"]?.jsonArray?.firstOrNull()?.jsonObject
                                ?.get("url")?.jsonPrimitive?.contentOrNull
                                ?.takeIf { it.isNotBlank() }
                        }
                    }
                }

                var offset = 0
                var hasMore = true
                var pageGuard = 0
                while (hasMore && pageGuard < 10) {
                    pageGuard++
                    var nextUrl: String? = null
                    val pageOk = runCatching {
                        val req = Request.Builder()
                            .url("https://api.spotify.com/v1/users/$userId/playlists?limit=50&offset=$offset")
                            .header("Authorization", "Bearer $activeToken")
                            .header("User-Agent", WEB_UA)
                            .build()
                        NoctyHttp.client.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) return@use false
                            val root = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                            nextUrl = root["next"]?.jsonPrimitive?.contentOrNull
                            val items = root["items"]?.jsonArray.orEmpty()
                            items.forEach { el ->
                                val plObj = el as? JsonObject ?: return@forEach
                                val plId = plObj["id"]?.jsonPrimitive?.contentOrNull ?: return@forEach
                                val plName = plObj["name"]?.jsonPrimitive?.contentOrNull?.ifBlank { "Playlist Spotify" } ?: "Playlist Spotify"
                                val plTotal = plObj["tracks"]?.jsonObject?.get("total")?.jsonPrimitive?.intOrNull ?: 0
                                val plCover = plObj["images"]?.jsonArray?.firstOrNull()?.jsonObject
                                    ?.get("url")?.jsonPrimitive?.contentOrNull
                                publicPlaylists.add(
                                    ServicePlaylist(
                                        id = "spotify_$plId",
                                        serviceCode = ConnectedMusicService.SPOTIFY.code,
                                        name = plName,
                                        subtitle = "$plTotal lagu • Spotify",
                                        coverUrl = plCover,
                                        isLikedCollection = false,
                                        totalTrackCount = plTotal,
                                        sourceUrl = "https://open.spotify.com/playlist/$plId"
                                    )
                                )
                            }
                            true
                        }
                    }.getOrDefault(false)
                    if (!pageOk) break
                    offset += 50
                    hasMore = !nextUrl.isNullOrBlank()
                }
            }

            // 2. Fallback: parse public profile HTML for playlist links & title
            if (publicPlaylists.isEmpty()) {
                val html = fetchUrlBody("https://open.spotify.com/user/$userId")
                val ogTitle = Regex("<meta\\s+property=\"og:title\"\\s+content=\"([^\"]+)\"")
                    .find(html)?.groupValues?.getOrNull(1)
                    ?.removeSuffix(" | Spotify")
                    ?.trim()
                if (!ogTitle.isNullOrBlank()) displayName = ogTitle

                val foundPlaylistIds = Regex("(?:open\\.spotify\\.com/playlist/|spotify:playlist:)([A-Za-z0-9]{10,32})")
                    .findAll(html)
                    .map { it.groupValues[1] }
                    .distinct()
                    .take(25)
                    .toList()
                foundPlaylistIds.forEachIndexed { idx, plId ->
                    publicPlaylists.add(
                        ServicePlaylist(
                            id = "spotify_$plId",
                            serviceCode = ConnectedMusicService.SPOTIFY.code,
                            name = "Playlist #${idx + 1} ($displayName)",
                            subtitle = "Playlist Publik • Spotify",
                            isLikedCollection = false,
                            sourceUrl = "https://open.spotify.com/playlist/$plId"
                        )
                    )
                }
            }

            val dedupedPlaylists = publicPlaylists.distinctBy { it.id }
            if (dedupedPlaylists.isEmpty()) {
                throw IllegalStateException("Tidak ditemukan playlist publik pada profil Spotify '$displayName'. Pastikan playlist disetel ke Publik atau tempel link playlist langsung.")
            }

            // Import first public playlist with full 100+ pagination so user gets playable tracks right away
            val firstPl = dedupedPlaylists.first()
            val firstImported = firstPl.sourceUrl?.let { url ->
                importSpotifyPlaylistByUrl(url, onProgress).getOrNull()
            }

            val updatedPlaylists = dedupedPlaylists.mapIndexed { idx, pl ->
                if (idx == 0 && firstImported != null) {
                    pl.copy(
                        name = firstImported.title.ifBlank { pl.name },
                        coverUrl = firstImported.coverUrl ?: pl.coverUrl,
                        matchedTracks = firstImported.tracks,
                        totalTrackCount = firstImported.totalReported.coerceAtLeast(firstImported.tracks.size),
                        subtitle = "${firstImported.tracks.size} lagu • Spotify"
                    )
                } else pl
            }

            if (avatarUrl.isNullOrBlank()) {
                val profHtml = fetchUrlBody("https://open.spotify.com/user/$userId")
                avatarUrl = Regex("<meta\\s+property=\"og:image\"\\s+content=\"([^\"]+)\"")
                    .find(profHtml)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
            }

            SpotifyProfileImportResult(
                userId = userId,
                displayName = displayName,
                publicPlaylists = updatedPlaylists,
                featuredPlaylistTitle = firstImported?.title ?: firstPl.name,
                featuredTracks = firstImported?.tracks.orEmpty(),
                totalReported = firstImported?.totalReported ?: firstPl.totalTrackCount,
                avatarUrl = avatarUrl
            )
        }
    }

    suspend fun syncViaCloudflareWorker(
        rawTargetUrl: String,
        onProgress: (fetched: Int, total: Int, title: String, status: String) -> Unit = { _, _, _, _ -> }
    ): Result<SpotifyWorkerSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = rawTargetUrl.trim()
            if (trimmed.isBlank()) {
                throw IllegalArgumentException("Tempel link profil atau playlist Spotify terlebih dahulu.")
            }
            val normalizedUrl = when {
                trimmed.startsWith("spotify:user:", ignoreCase = true) ->
                    "https://open.spotify.com/user/${trimmed.substringAfterLast(":")}"
                trimmed.startsWith("spotify:playlist:", ignoreCase = true) ->
                    "https://open.spotify.com/playlist/${trimmed.substringAfterLast(":")}"
                trimmed.startsWith("spotify:album:", ignoreCase = true) ->
                    "https://open.spotify.com/album/${trimmed.substringAfterLast(":")}"
                trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
                else -> "https://$trimmed"
            }
            val resolvedUrl = if (
                Regex("(user|playlist|album|track)/([A-Za-z0-9._-]+)").containsMatchIn(normalizedUrl)
            ) {
                normalizedUrl
            } else {
                resolveRedirectUrl(normalizedUrl)
            }
            val isSpotifyUrl = resolvedUrl.contains("spotify.com", ignoreCase = true) ||
                resolvedUrl.contains("spotify.link", ignoreCase = true)
            if (!isSpotifyUrl) {
                throw IllegalArgumentException("Link tidak dikenali sebagai tautan Spotify (open.spotify.com/user/... atau /playlist/...).")
            }

            val isUserLink = resolvedUrl.contains("/user/", ignoreCase = true)
            onProgress(0, 0, "Spotify Sync", "Menghubungkan ke server sinkronisasi Spotify...")

            val secret = BuildConfig.NOCTY_APP_SECRET.trim()
            val hasSecret = secret.isNotBlank() &&
                !secret.startsWith("YOUR_", ignoreCase = true) &&
                !secret.startsWith("MY_", ignoreCase = true) &&
                !secret.startsWith("<")

            if (hasSecret) {
                val workerParsed = callSpotifySyncWorker(resolvedUrl, secret, onProgress)
                if (workerParsed != null && (workerParsed.playlists.isNotEmpty() || workerParsed.featuredTracks.isNotEmpty())) {
                    return@runCatching workerParsed
                }
            }

            // Direct public Spotify profile / playlist extraction fallback when worker secret is missing or worker returns empty
            if (isUserLink) {
                val prof = importSpotifyUserProfileByUrl(resolvedUrl, onProgress).getOrThrow()
                SpotifyWorkerSyncResult(
                    userId = prof.userId,
                    displayName = prof.displayName,
                    avatarUrl = prof.avatarUrl,
                    targetUrl = resolvedUrl,
                    playlists = prof.publicPlaylists,
                    featuredPlaylistTitle = prof.featuredPlaylistTitle,
                    featuredTracks = prof.featuredTracks,
                    totalReported = prof.totalReported
                )
            } else {
                val imported = importSpotifyPlaylistByUrl(resolvedUrl, onProgress).getOrThrow()
                val plId = Regex("(playlist|album|track)/([A-Za-z0-9]+)").find(resolvedUrl)
                    ?.groupValues?.getOrNull(2) ?: imported.title.hashCode().toUInt().toString()
                val singlePlaylist = ServicePlaylist(
                    id = "spotify_$plId",
                    serviceCode = ConnectedMusicService.SPOTIFY.code,
                    name = imported.title,
                    subtitle = "${imported.tracks.size} lagu • Spotify",
                    coverUrl = imported.coverUrl,
                    matchedTracks = imported.tracks,
                    totalTrackCount = imported.totalReported.coerceAtLeast(imported.tracks.size),
                    sourceUrl = resolvedUrl
                )
                SpotifyWorkerSyncResult(
                    userId = plId,
                    displayName = imported.title,
                    avatarUrl = imported.coverUrl,
                    targetUrl = resolvedUrl,
                    playlists = listOf(singlePlaylist),
                    featuredPlaylistTitle = imported.title,
                    featuredTracks = imported.tracks,
                    totalReported = imported.totalReported
                )
            }
        }
    }

    private fun callSpotifySyncWorker(
        targetUrl: String,
        secret: String,
        onProgress: (fetched: Int, total: Int, title: String, status: String) -> Unit
    ): SpotifyWorkerSyncResult? = runCatching {
        val bodyJson = org.json.JSONObject().apply {
            put("targetUrl", targetUrl)
        }.toString()
        val req = Request.Builder()
            .url(SPOTIFY_SYNC_WORKER_URL)
            .header("X-App-Secret", secret)
            .header("Accept", "application/json")
            .header("User-Agent", WEB_UA)
            .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        NoctyHttp.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val rawBody = resp.body?.string().orEmpty()
            if (rawBody.isBlank()) return@use null
            val root = NoctyHttp.json.parseToJsonElement(rawBody).jsonObject
            val dataObj = (root["data"] as? JsonObject) ?: root

            val profileObj = (dataObj["profile"] as? JsonObject)
                ?: (dataObj["user"] as? JsonObject)
                ?: (dataObj["owner"] as? JsonObject)
                ?: dataObj

            val userId = profileObj["userId"]?.jsonPrimitive?.contentOrNull
                ?: profileObj["user_id"]?.jsonPrimitive?.contentOrNull
                ?: profileObj["id"]?.jsonPrimitive?.contentOrNull
                ?: Regex("(user|playlist)/([A-Za-z0-9._-]+)").find(targetUrl)?.groupValues?.getOrNull(2)
                ?: "spotify_user"

            val displayName = profileObj["displayName"]?.jsonPrimitive?.contentOrNull
                ?: profileObj["display_name"]?.jsonPrimitive?.contentOrNull
                ?: profileObj["name"]?.jsonPrimitive?.contentOrNull
                ?: dataObj["title"]?.jsonPrimitive?.contentOrNull
                ?: userId

            val avatarUrl = profileObj["avatarUrl"]?.jsonPrimitive?.contentOrNull
                ?: profileObj["avatar_url"]?.jsonPrimitive?.contentOrNull
                ?: profileObj["image"]?.jsonPrimitive?.contentOrNull
                ?: (profileObj["images"] as? JsonArray)?.firstOrNull()?.let { it as? JsonObject }
                    ?.get("url")?.jsonPrimitive?.contentOrNull
                ?: dataObj["coverUrl"]?.jsonPrimitive?.contentOrNull
                ?: dataObj["cover_url"]?.jsonPrimitive?.contentOrNull

            val playlists = mutableListOf<ServicePlaylist>()
            val playlistsArray = (dataObj["playlists"] as? JsonArray)
                ?: (dataObj["items"] as? JsonArray)?.takeIf { dataObj["tracks"] == null }
            playlistsArray?.forEachIndexed { idx, el ->
                val plObj = el as? JsonObject ?: return@forEachIndexed
                val rawPlId = plObj["id"]?.jsonPrimitive?.contentOrNull
                    ?: "pl_${idx}_${targetUrl.hashCode().toUInt()}"
                val plName = plObj["name"]?.jsonPrimitive?.contentOrNull
                    ?: plObj["title"]?.jsonPrimitive?.contentOrNull
                    ?: "Playlist Spotify #${idx + 1}"
                val plCover = plObj["coverUrl"]?.jsonPrimitive?.contentOrNull
                    ?: plObj["cover_url"]?.jsonPrimitive?.contentOrNull
                    ?: plObj["image"]?.jsonPrimitive?.contentOrNull
                    ?: (plObj["images"] as? JsonArray)?.firstOrNull()?.let { it as? JsonObject }
                        ?.get("url")?.jsonPrimitive?.contentOrNull
                val plSourceUrl = plObj["sourceUrl"]?.jsonPrimitive?.contentOrNull
                    ?: plObj["url"]?.jsonPrimitive?.contentOrNull
                    ?: (plObj["external_urls"] as? JsonObject)?.get("spotify")?.jsonPrimitive?.contentOrNull
                    ?: if (!rawPlId.startsWith("pl_")) "https://open.spotify.com/playlist/${rawPlId.removePrefix("spotify_")}" else targetUrl
                val embeddedTracks = parseWorkerTrackArray(
                    array = (plObj["tracks"] as? JsonArray)
                        ?: ((plObj["tracks"] as? JsonObject)?.get("items") as? JsonArray),
                    fallbackAlbum = plName,
                    fallbackCover = plCover
                )
                val totalTracks = plObj["totalTrackCount"]?.jsonPrimitive?.intOrNull
                    ?: plObj["total"]?.jsonPrimitive?.intOrNull
                    ?: plObj["tracksTotal"]?.jsonPrimitive?.intOrNull
                    ?: (plObj["tracks"] as? JsonObject)?.get("total")?.jsonPrimitive?.intOrNull
                    ?: embeddedTracks.size

                playlists.add(
                    ServicePlaylist(
                        id = if (rawPlId.startsWith("spotify_")) rawPlId else "spotify_$rawPlId",
                        serviceCode = ConnectedMusicService.SPOTIFY.code,
                        name = plName,
                        subtitle = if (totalTracks > 0) "$totalTracks lagu • Spotify" else "Playlist Publik • Spotify",
                        coverUrl = plCover ?: embeddedTracks.firstOrNull()?.coverUrl,
                        matchedTracks = embeddedTracks,
                        totalTrackCount = totalTracks,
                        sourceUrl = plSourceUrl
                    )
                )
            }

            val topTracks = parseWorkerTrackArray(
                array = (dataObj["tracks"] as? JsonArray)
                    ?: ((dataObj["tracks"] as? JsonObject)?.get("items") as? JsonArray),
                fallbackAlbum = displayName,
                fallbackCover = avatarUrl
            )
            if (playlists.isEmpty() && topTracks.isNotEmpty()) {
                val plTitle = dataObj["playlistName"]?.jsonPrimitive?.contentOrNull
                    ?: dataObj["title"]?.jsonPrimitive?.contentOrNull
                    ?: displayName
                val plCover = avatarUrl ?: topTracks.firstOrNull()?.coverUrl
                playlists.add(
                    ServicePlaylist(
                        id = "spotify_$userId",
                        serviceCode = ConnectedMusicService.SPOTIFY.code,
                        name = plTitle,
                        subtitle = "${topTracks.size} lagu • Spotify",
                        coverUrl = plCover,
                        matchedTracks = topTracks,
                        totalTrackCount = topTracks.size,
                        sourceUrl = targetUrl
                    )
                )
            }

            if (playlists.isEmpty() && topTracks.isEmpty()) return@use null

            val featuredPl = playlists.firstOrNull { it.matchedTracks.isNotEmpty() } ?: playlists.first()
            val featuredTracks = if (featuredPl.matchedTracks.isNotEmpty()) featuredPl.matchedTracks else topTracks
            val totalReported = featuredTracks.size.coerceAtLeast(featuredPl.totalTrackCount)
            onProgress(
                featuredTracks.size,
                totalReported,
                featuredPl.name,
                "Sinkronisasi Spotify selesai • ${playlists.size} playlist"
            )

            SpotifyWorkerSyncResult(
                userId = userId,
                displayName = displayName,
                avatarUrl = avatarUrl,
                targetUrl = targetUrl,
                playlists = playlists.distinctBy { it.id },
                featuredPlaylistTitle = featuredPl.name,
                featuredTracks = featuredTracks,
                totalReported = totalReported
            )
        }
    }.getOrNull()

    private fun parseWorkerTrackArray(
        array: JsonArray?,
        fallbackAlbum: String,
        fallbackCover: String?
    ): List<Track> {
        if (array == null) return emptyList()
        return array.mapNotNull { el ->
            val rawObj = el as? JsonObject ?: return@mapNotNull null
            val obj = (rawObj["track"] as? JsonObject) ?: rawObj
            if (obj["artists"] is JsonArray) {
                parseSpotifyTrackObject(obj, fallbackAlbum = fallbackAlbum, fallbackCover = fallbackCover)
            } else {
                val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: obj["name"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: return@mapNotNull null
                val artist = obj["artist"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: obj["subtitle"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: "Unknown Artist"
                val album = obj["album"]?.jsonPrimitive?.contentOrNull?.trim()?.ifBlank { fallbackAlbum }
                    ?: fallbackAlbum
                val cover = obj["coverUrl"]?.jsonPrimitive?.contentOrNull
                    ?: obj["cover_url"]?.jsonPrimitive?.contentOrNull
                    ?: obj["image"]?.jsonPrimitive?.contentOrNull
                    ?: fallbackCover
                val dur = obj["durationMs"]?.jsonPrimitive?.longOrNull
                    ?: obj["duration_ms"]?.jsonPrimitive?.longOrNull
                    ?: obj["duration"]?.jsonPrimitive?.longOrNull
                    ?: 200_000L
                val id = obj["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: "${title}_${artist}".hashCode().toUInt().toString()
                Track(
                    id = if (id.startsWith("sp_")) id else "sp_$id",
                    title = title,
                    artist = artist,
                    album = album,
                    coverUrl = cover,
                    durationMs = dur,
                    moodTag = "Spotify"
                )
            }
        }.distinctBy { it.id }
    }

    private fun fetchSpotifyProfileInfo(accessToken: String): Pair<String, String?> = runCatching {
        val req = Request.Builder()
            .url("https://api.spotify.com/v1/me")
            .header("Authorization", "Bearer $accessToken")
            .header("User-Agent", WEB_UA)
            .build()
        NoctyHttp.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use "" to null
            val obj = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
            val name = obj["display_name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: obj["id"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val avatar = obj["images"]?.jsonArray?.firstOrNull()?.jsonObject
                ?.get("url")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            name to avatar
        }
    }.getOrDefault("" to null)

    private fun fetchLibraryPlaylistsPathfinder(accessToken: String): List<ServicePlaylist> = runCatching {
        val clientToken = fetchSpotifyClientToken()
        val hashes = listOf(
            "17d801ba80f3a3d7405966641818c334fe32158f97e9e8b38f1a92f764345e9a",
            "0b09076b066c55b0660a7bf7a0f8e18e6b46f29cf2f7b1f05a95e4c2d09c41f7"
        )
        val collected = mutableListOf<ServicePlaylist>()
        for (hash in hashes) {
            val variables = """{"filters":["Playlists"],"order":null,"textFilter":"","features":["LIKED_SONGS","YOUR_EPISODES_V2","PRERELEASES","EVENTS"],"limit":50,"offset":0,"flatten":false,"expandedFolders":[],"folderUri":null,"includeFoldersWhenFlattening":true}"""
            val extensions = """{"persistedQuery":{"version":1,"sha256Hash":"$hash"}}"""
            val url = Uri.parse("https://api-partner.spotify.com/pathfinder/v1/query").buildUpon()
                .appendQueryParameter("operationName", "libraryV3")
                .appendQueryParameter("variables", variables)
                .appendQueryParameter("extensions", extensions)
                .build()
                .toString()
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $accessToken")
                .header("Accept", "application/json")
                .header("App-Platform", "WebPlayer")
                .header("User-Agent", WEB_UA)
            if (!clientToken.isNullOrBlank()) {
                reqBuilder.header("client-token", clientToken)
            }
            NoctyHttp.client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val root = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val items = root["data"]?.jsonObject
                    ?.get("me")?.jsonObject
                    ?.get("libraryV3")?.jsonObject
                    ?.get("items")?.jsonArray.orEmpty()
                items.forEach { entry ->
                    val item = entry.jsonObject["item"]?.jsonObject ?: return@forEach
                    val data = item["data"]?.jsonObject ?: return@forEach
                    val uri = data["uri"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (!uri.startsWith("spotify:playlist:")) return@forEach
                    val id = uri.substringAfterLast(":")
                    val name = data["name"]?.jsonPrimitive?.contentOrNull?.ifBlank { "Playlist Spotify" } ?: "Playlist Spotify"
                    val cover = data["images"]?.jsonObject?.get("items")?.jsonArray?.firstOrNull()
                        ?.jsonObject?.get("sources")?.jsonArray?.firstOrNull()
                        ?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
                    collected.add(
                        ServicePlaylist(
                            id = "spotify_$id",
                            serviceCode = ConnectedMusicService.SPOTIFY.code,
                            name = name,
                            subtitle = "Playlist • Spotify",
                            coverUrl = cover,
                            isLikedCollection = false,
                            totalTrackCount = 0,
                            sourceUrl = "https://open.spotify.com/playlist/$id",
                            privacyLabel = "Privat"
                        )
                    )
                }
            }
            if (collected.isNotEmpty()) break
        }
        collected.distinctBy { it.id }
    }.getOrDefault(emptyList())

    private fun fetchPaginatedLikedTracks(
        accessToken: String,
        onProgress: ((Int, Int) -> Unit)? = null
    ): List<Track> {
        val tracks = mutableListOf<Track>()
        var nextUrl: String? = "https://api.spotify.com/v1/me/tracks?limit=50&offset=0"
        var total = 0
        var pages = 0
        while (!nextUrl.isNullOrBlank() && tracks.size < MAX_IMPORT_TRACKS && pages < 50) {
            pages++
            var nextPage: String? = null
            runCatching {
                val req = Request.Builder()
                    .url(nextUrl)
                    .header("Authorization", "Bearer $accessToken")
                    .header("User-Agent", WEB_UA)
                    .build()
                NoctyHttp.client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val root = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                    total = root["total"]?.jsonPrimitive?.intOrNull ?: total
                    nextPage = root["next"]?.jsonPrimitive?.contentOrNull
                    val items = root["items"]?.jsonArray.orEmpty()
                    items.forEach { item ->
                        parseSpotifyTrackObject(item.jsonObject["track"] as? JsonObject)?.let(tracks::add)
                    }
                    onProgress?.invoke(tracks.size, total.coerceAtLeast(tracks.size))
                }
            }
            nextUrl = nextPage
        }
        return tracks.distinctBy { it.id }
    }

    private fun fetchPlaylistPaginatedWebApi(
        playlistId: String,
        accessToken: String,
        onProgress: (fetched: Int, total: Int, title: String, status: String) -> Unit
    ): SpotifyImportedPlaylistResult? {
        var playlistTitle = "Playlist Spotify"
        var playlistCover: String? = null
        var totalExpected = 0

        val metaOk = runCatching {
            val metaReq = Request.Builder()
                .url("https://api.spotify.com/v1/playlists/$playlistId?fields=name,images,tracks.total")
                .header("Authorization", "Bearer $accessToken")
                .header("User-Agent", WEB_UA)
                .build()
            NoctyHttp.client.newCall(metaReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val obj = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                playlistTitle = obj["name"]?.jsonPrimitive?.contentOrNull?.ifBlank { playlistTitle } ?: playlistTitle
                playlistCover = obj["images"]?.jsonArray?.firstOrNull()?.jsonObject
                    ?.get("url")?.jsonPrimitive?.contentOrNull
                totalExpected = obj["tracks"]?.jsonObject?.get("total")?.jsonPrimitive?.intOrNull ?: 0
                true
            }
        }.getOrDefault(false)

        if (!metaOk) return null

        val collected = mutableListOf<Track>()
        var offset = 0
        var hasMore = true
        var pageCount = 0

        onProgress(
            0,
            totalExpected,
            playlistTitle,
            if (totalExpected > 0) "Menarik daftar lagu Spotify: 0 / $totalExpected lagu..." else "Menarik daftar lagu Spotify..."
        )

        while (hasMore && collected.size < MAX_IMPORT_TRACKS && pageCount < 30) {
            pageCount++
            var pageItemsCount = 0
            var nextUrl: String? = null
            val pageOk = runCatching {
                val url = "https://api.spotify.com/v1/playlists/$playlistId/tracks?limit=100&offset=$offset&market=ID"
                val req = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .header("User-Agent", WEB_UA)
                    .build()
                NoctyHttp.client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use false
                    val root = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                    val pageTotal = root["total"]?.jsonPrimitive?.intOrNull ?: totalExpected
                    if (pageTotal > totalExpected) totalExpected = pageTotal
                    nextUrl = root["next"]?.jsonPrimitive?.contentOrNull
                    val items = root["items"]?.jsonArray.orEmpty()
                    pageItemsCount = items.size
                    items.forEach { el ->
                        val trackObj = (el as? JsonObject)?.get("track") as? JsonObject
                        parseSpotifyTrackObject(trackObj)?.let(collected::add)
                    }
                    true
                }
            }.getOrDefault(false)

            if (!pageOk) break

            val targetTotal = totalExpected.coerceAtLeast(collected.size)
            onProgress(
                collected.size,
                targetTotal,
                playlistTitle,
                "Menarik daftar lagu Spotify: ${collected.size} / $targetTotal lagu..."
            )

            offset += pageItemsCount.coerceAtLeast(100)
            hasMore = !nextUrl.isNullOrBlank() && pageItemsCount > 0 && (totalExpected == 0 || offset < totalExpected)
        }

        if (collected.isEmpty()) return null
        val deduped = collected.distinctBy { it.id }
        return SpotifyImportedPlaylistResult(
            title = playlistTitle,
            coverUrl = playlistCover ?: deduped.firstOrNull()?.coverUrl,
            tracks = deduped,
            totalReported = totalExpected.coerceAtLeast(deduped.size)
        )
    }

    private fun fetchAlbumPaginatedWebApi(
        albumId: String,
        accessToken: String,
        onProgress: (fetched: Int, total: Int, title: String, status: String) -> Unit
    ): SpotifyImportedPlaylistResult? {
        var albumTitle = "Album Spotify"
        var albumCover: String? = null
        var totalExpected = 0
        val metaOk = runCatching {
            val req = Request.Builder()
                .url("https://api.spotify.com/v1/albums/$albumId?market=ID")
                .header("Authorization", "Bearer $accessToken")
                .header("User-Agent", WEB_UA)
                .build()
            NoctyHttp.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val obj = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                albumTitle = obj["name"]?.jsonPrimitive?.contentOrNull?.ifBlank { albumTitle } ?: albumTitle
                albumCover = obj["images"]?.jsonArray?.firstOrNull()?.jsonObject
                    ?.get("url")?.jsonPrimitive?.contentOrNull
                totalExpected = obj["total_tracks"]?.jsonPrimitive?.intOrNull ?: 0
                true
            }
        }.getOrDefault(false)
        if (!metaOk) return null

        val collected = mutableListOf<Track>()
        var offset = 0
        var hasMore = true
        while (hasMore && collected.size < MAX_IMPORT_TRACKS) {
            var nextUrl: String? = null
            var itemsCount = 0
            val ok = runCatching {
                val req = Request.Builder()
                    .url("https://api.spotify.com/v1/albums/$albumId/tracks?limit=50&offset=$offset&market=ID")
                    .header("Authorization", "Bearer $accessToken")
                    .header("User-Agent", WEB_UA)
                    .build()
                NoctyHttp.client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use false
                    val root = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                    nextUrl = root["next"]?.jsonPrimitive?.contentOrNull
                    val items = root["items"]?.jsonArray.orEmpty()
                    itemsCount = items.size
                    items.forEach { el ->
                        val trObj = el as? JsonObject ?: return@forEach
                        parseSpotifyTrackObject(trObj, fallbackAlbum = albumTitle, fallbackCover = albumCover)?.let(collected::add)
                    }
                    true
                }
            }.getOrDefault(false)
            if (!ok) break
            onProgress(
                collected.size,
                totalExpected.coerceAtLeast(collected.size),
                albumTitle,
                "Menarik daftar lagu Spotify: ${collected.size} / ${totalExpected.coerceAtLeast(collected.size)} lagu..."
            )
            offset += itemsCount.coerceAtLeast(50)
            hasMore = !nextUrl.isNullOrBlank() && itemsCount > 0
        }
        if (collected.isEmpty()) return null
        return SpotifyImportedPlaylistResult(
            title = albumTitle,
            coverUrl = albumCover,
            tracks = collected.distinctBy { it.id },
            totalReported = totalExpected.coerceAtLeast(collected.size)
        )
    }

    private fun fetchSingleTrackWebApi(trackId: String, accessToken: String): Track? = runCatching {
        val req = Request.Builder()
            .url("https://api.spotify.com/v1/tracks/$trackId?market=ID")
            .header("Authorization", "Bearer $accessToken")
            .header("User-Agent", WEB_UA)
            .build()
        NoctyHttp.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val obj = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
            parseSpotifyTrackObject(obj)
        }
    }.getOrNull()

    private fun fetchPlaylistPaginatedPathfinder(
        playlistId: String,
        accessToken: String,
        onProgress: (fetched: Int, total: Int, title: String, status: String) -> Unit
    ): SpotifyImportedPlaylistResult? {
        val clientToken = fetchSpotifyClientToken()
        val hashes = listOf(
            "7982b11e21535cd2594badc40030b745671b61a1fa66766e569d45e6364f3422",
            "b3e9d6f49e8a9c5a2c6b0e0f6f81d15e5f6493d997324b8f19303f3e6092e57c"
        )
        var workingHash: String? = null
        var title = "Playlist Spotify"
        var coverUrl: String? = null
        var totalCount = 0
        val collected = mutableListOf<Track>()

        for (candidateHash in hashes) {
            val firstPage = executePathfinderPlaylistQuery(playlistId, 0, 100, candidateHash, accessToken, clientToken)
            if (firstPage != null && firstPage.tracks.isNotEmpty()) {
                workingHash = candidateHash
                title = firstPage.title
                coverUrl = firstPage.coverUrl
                totalCount = firstPage.totalCount
                collected.addAll(firstPage.tracks)
                onProgress(
                    collected.size,
                    totalCount.coerceAtLeast(collected.size),
                    title,
                    "Menarik daftar lagu Spotify: ${collected.size} / ${totalCount.coerceAtLeast(collected.size)} lagu..."
                )
                break
            }
        }

        val hash = workingHash ?: return null
        var offset = collected.size
        var guard = 0
        while (offset < totalCount && collected.size < MAX_IMPORT_TRACKS && guard < 25) {
            guard++
            val page = executePathfinderPlaylistQuery(playlistId, offset, 100, hash, accessToken, clientToken)
                ?: break
            if (page.tracks.isEmpty()) break
            collected.addAll(page.tracks)
            offset += page.tracks.size
            onProgress(
                collected.size,
                totalCount.coerceAtLeast(collected.size),
                title,
                "Menarik daftar lagu Spotify: ${collected.size} / ${totalCount.coerceAtLeast(collected.size)} lagu..."
            )
        }

        if (collected.isEmpty()) return null
        val deduped = collected.distinctBy { it.id }
        return SpotifyImportedPlaylistResult(
            title = title,
            coverUrl = coverUrl ?: deduped.firstOrNull()?.coverUrl,
            tracks = deduped,
            totalReported = totalCount.coerceAtLeast(deduped.size)
        )
    }

    private data class PathfinderPlaylistPage(
        val title: String,
        val coverUrl: String?,
        val totalCount: Int,
        val tracks: List<Track>
    )

    private fun executePathfinderPlaylistQuery(
        playlistId: String,
        offset: Int,
        limit: Int,
        sha256Hash: String,
        accessToken: String,
        clientToken: String?
    ): PathfinderPlaylistPage? = runCatching {
        val variables = """{"uri":"spotify:playlist:$playlistId","offset":$offset,"limit":$limit,"enableWatchFeedEntrypoint":false}"""
        val extensions = """{"persistedQuery":{"version":1,"sha256Hash":"$sha256Hash"}}"""
        val url = Uri.parse("https://api-partner.spotify.com/pathfinder/v1/query").buildUpon()
            .appendQueryParameter("operationName", "fetchPlaylist")
            .appendQueryParameter("variables", variables)
            .appendQueryParameter("extensions", extensions)
            .build()
            .toString()

        val reqBuilder = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/json")
            .header("App-Platform", "WebPlayer")
            .header("User-Agent", WEB_UA)
        if (!clientToken.isNullOrBlank()) {
            reqBuilder.header("client-token", clientToken)
        }

        NoctyHttp.client.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val root = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
            val playlistV2 = root["data"]?.jsonObject?.get("playlistV2")?.jsonObject ?: return@use null
            val name = playlistV2["name"]?.jsonPrimitive?.contentOrNull?.ifBlank { "Playlist Spotify" } ?: "Playlist Spotify"
            val cover = playlistV2["images"]?.jsonObject?.get("items")?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("sources")?.jsonArray?.firstOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
            val content = playlistV2["content"]?.jsonObject ?: return@use null
            val totalCount = content["totalCount"]?.jsonPrimitive?.intOrNull ?: 0
            val items = content["items"]?.jsonArray.orEmpty()
            val tracks = items.mapNotNull { entry ->
                val itemV2 = entry.jsonObject["itemV2"]?.jsonObject?.get("data")?.jsonObject ?: return@mapNotNull null
                val trName = itemV2["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (trName.isBlank()) return@mapNotNull null
                val uri = itemV2["uri"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val spId = uri.substringAfterLast(":").ifBlank { "${trName}_${offset}".hashCode().toUInt().toString() }
                val artists = itemV2["artists"]?.jsonObject?.get("items")?.jsonArray.orEmpty()
                    .mapNotNull { it.jsonObject["profile"]?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull }
                    .joinToString(", ")
                    .ifBlank { "Unknown Artist" }
                val albumObj = itemV2["albumOfTrack"]?.jsonObject
                val albumName = albumObj?.get("name")?.jsonPrimitive?.contentOrNull.orEmpty()
                val trCover = albumObj?.get("coverArt")?.jsonObject?.get("sources")?.jsonArray
                    ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
                val durMs = itemV2["trackDuration"]?.jsonObject?.get("totalMilliseconds")?.jsonPrimitive?.longOrNull
                    ?: 200_000L
                Track(
                    id = "sp_$spId",
                    title = trName,
                    artist = artists,
                    album = albumName.ifBlank { artists },
                    coverUrl = trCover ?: cover,
                    durationMs = durMs,
                    moodTag = "Spotify"
                )
            }
            PathfinderPlaylistPage(
                title = name,
                coverUrl = cover,
                totalCount = totalCount,
                tracks = tracks
            )
        }
    }.getOrNull()

    private fun fetchSpotifyClientToken(): String? = runCatching {
        val bodyJson = """{"client_data":{"client_version":"1.2.42.290","client_id":"d8a5ed958d274c2e8ee717e6a4b0971d","js_sdk_data":{"device_brand":"Google","device_model":"Pixel 8","os":"Android","os_version":"14","device_id":"nocty-android-player","device_type":"computer"}}}"""
        val req = Request.Builder()
            .url("https://clienttoken.spotify.com/v1/clienttoken")
            .post(bodyJson.toRequestBody("application/json".toMediaType()))
            .header("Accept", "application/json")
            .header("User-Agent", WEB_UA)
            .build()
        NoctyHttp.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val obj = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
            obj["granted_token"]?.jsonObject?.get("token")?.jsonPrimitive?.contentOrNull
        }
    }.getOrNull()

    private fun fetchFromEmbedFallback(
        kind: String,
        id: String,
        onProgress: (fetched: Int, total: Int, title: String, status: String) -> Unit
    ): SpotifyImportedPlaylistResult {
        val embedHtml = fetchUrlBody("https://open.spotify.com/embed/$kind/$id")
        val canonicalHtml = if (embedHtml.isBlank()) fetchUrlBody("https://open.spotify.com/$kind/$id") else ""
        val html = embedHtml.ifBlank { canonicalHtml }
        if (html.isBlank()) {
            throw IllegalStateException("Tidak dapat memuat halaman Spotify. Pastikan playlist bersifat publik.")
        }

        var title = Regex("<meta\\s+property=\"og:title\"\\s+content=\"([^\"]+)\"")
            .find(html)?.groupValues?.getOrNull(1)
            ?.replace("&amp;", "&")?.replace("&#39;", "'")?.replace("&quot;", "\"")
            ?: "Playlist Spotify"

        val cover = Regex("<meta\\s+property=\"og:image\"\\s+content=\"([^\"]+)\"")
            .find(html)?.groupValues?.getOrNull(1)

        val tracks = mutableListOf<Track>()

        val nextDataJson = Regex("<script[^>]*id=\"__NEXT_DATA__\"[^>]*>(.*?)</script>", RegexOption.DOT_MATCHES_ALL)
            .find(html)?.groupValues?.getOrNull(1)
        if (!nextDataJson.isNullOrBlank()) {
            runCatching {
                val root = NoctyHttp.json.parseToJsonElement(nextDataJson)
                val entity = findJsonObjectByKey(root, "entity")
                val entityTitle = entity?.get("title")?.jsonPrimitive?.contentOrNull
                    ?: entity?.get("name")?.jsonPrimitive?.contentOrNull
                if (!entityTitle.isNullOrBlank()) title = entityTitle
                val trackList = entity?.get("trackList")?.jsonArray.orEmpty()
                trackList.forEachIndexed { idx, el ->
                    val obj = el.jsonObject
                    val t = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    val a = obj["subtitle"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "Unknown Artist" }
                    val dur = obj["duration"]?.jsonPrimitive?.longOrNull ?: 200_000L
                    val uri = obj["uri"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val spId = uri.substringAfterLast(":").ifBlank { "emb_${idx}_${t.hashCode().toUInt()}" }
                    if (t.isNotBlank()) {
                        tracks.add(
                            Track(
                                id = "sp_$spId",
                                title = t,
                                artist = a,
                                album = title,
                                coverUrl = cover,
                                durationMs = dur,
                                moodTag = "Spotify"
                            )
                        )
                    }
                }
            }
        }

        if (tracks.isEmpty()) {
            val b64State = Regex("<script[^>]*id=\"initial-state\"[^>]*>(.*?)</script>", RegexOption.DOT_MATCHES_ALL)
                .find(html)?.groupValues?.getOrNull(1)?.trim()
            if (!b64State.isNullOrBlank()) {
                runCatching {
                    val decoded = String(Base64.decode(b64State, Base64.DEFAULT), Charsets.UTF_8)
                    val root = NoctyHttp.json.parseToJsonElement(decoded)
                    val entity = findJsonObjectByKey(root, "entity")
                    val entityTitle = entity?.get("title")?.jsonPrimitive?.contentOrNull
                        ?: entity?.get("name")?.jsonPrimitive?.contentOrNull
                    if (!entityTitle.isNullOrBlank()) title = entityTitle
                    val trackList = entity?.get("trackList")?.jsonArray.orEmpty()
                    trackList.forEachIndexed { idx, el ->
                        val obj = el.jsonObject
                        val t = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                        val a = obj["subtitle"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "Unknown Artist" }
                        val dur = obj["duration"]?.jsonPrimitive?.longOrNull ?: 200_000L
                        val uri = obj["uri"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        val spId = uri.substringAfterLast(":").ifBlank { "ini_${idx}_${t.hashCode().toUInt()}" }
                        if (t.isNotBlank()) {
                            tracks.add(
                                Track(
                                    id = "sp_$spId",
                                    title = t,
                                    artist = a,
                                    album = title,
                                    coverUrl = cover,
                                    durationMs = dur,
                                    moodTag = "Spotify"
                                )
                            )
                        }
                    }
                }
            }
        }

        if (tracks.isEmpty()) {
            throw IllegalStateException("Daftar lagu tidak ditemukan. Pastikan playlist Spotify bersifat publik atau hubungkan akun Spotify-mu.")
        }

        val cleanTitle = title.removeSuffix(" | Spotify").removeSuffix(" - playlist by Spotify").trim().ifBlank { "Playlist Spotify" }
        onProgress(tracks.size, tracks.size, cleanTitle, "Berhasil menarik ${tracks.size} lagu dari Spotify")
        return SpotifyImportedPlaylistResult(
            title = cleanTitle,
            coverUrl = cover,
            tracks = tracks.distinctBy { it.id },
            totalReported = tracks.size
        )
    }

    fun resolveWebAccessTokenFromCookie(cookieHeader: String): String? {
        runCatching {
            val req = Request.Builder()
                .url("https://open.spotify.com/get_access_token?reason=transport&productType=web_player")
                .header("Cookie", cookieHeader)
                .header("User-Agent", WEB_UA)
                .build()
            NoctyHttp.client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val obj = NoctyHttp.json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                    val tok = obj["accessToken"]?.jsonPrimitive?.contentOrNull
                    if (!tok.isNullOrBlank()) return tok
                }
            }
        }
        val html = fetchUrlBody("https://open.spotify.com/", cookieHeader)
        return Regex("\"accessToken\"\\s*:\\s*\"([^\"]{20,})\"")
            .find(html)?.groupValues?.getOrNull(1)
    }

    private fun acquirePublicSpotifyToken(kind: String, id: String): String? {
        resolveWebAccessTokenFromCookie("")?.let { return it }
        val embedHtml = fetchUrlBody("https://open.spotify.com/embed/$kind/$id")
        Regex("\"accessToken\"\\s*:\\s*\"([^\"]{20,})\"").find(embedHtml)?.groupValues?.getOrNull(1)?.let { return it }
        val mainHtml = fetchUrlBody("https://open.spotify.com/$kind/$id")
        return Regex("\"accessToken\"\\s*:\\s*\"([^\"]{20,})\"").find(mainHtml)?.groupValues?.getOrNull(1)
    }

    private fun parseSpotifyTrackObject(
        trObj: JsonObject?,
        fallbackAlbum: String = "",
        fallbackCover: String? = null
    ): Track? {
        val tr = trObj ?: return null
        val title = tr["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (title.isBlank()) return null
        val spId = tr["id"]?.jsonPrimitive?.contentOrNull
            ?.takeIf { it.isNotBlank() }
            ?: "${title}_${tr["duration_ms"]?.jsonPrimitive?.longOrNull ?: 0L}".hashCode().toUInt().toString()
        val artists = tr["artists"]?.jsonArray.orEmpty()
            .mapNotNull { it.jsonObject["name"]?.jsonPrimitive?.contentOrNull }
            .joinToString(", ")
            .ifBlank { "Unknown Artist" }
        val albumObj = tr["album"] as? JsonObject
        val albumName = albumObj?.get("name")?.jsonPrimitive?.contentOrNull?.ifBlank { fallbackAlbum }
            ?: fallbackAlbum.ifBlank { artists }
        val cover = albumObj?.get("images")?.jsonArray?.firstOrNull()?.jsonObject
            ?.get("url")?.jsonPrimitive?.contentOrNull
            ?: fallbackCover
        val dur = tr["duration_ms"]?.jsonPrimitive?.longOrNull ?: 200_000L
        return Track(
            id = "sp_$spId",
            title = title,
            artist = artists,
            album = albumName,
            coverUrl = cover,
            durationMs = dur,
            moodTag = "Spotify"
        )
    }

    private fun resolveRedirectUrl(shortUrl: String): String = runCatching {
        val req = Request.Builder().url(shortUrl).header("User-Agent", WEB_UA).build()
        NoctyHttp.client.newCall(req).execute().use { resp -> resp.request.url.toString() }
    }.getOrDefault(shortUrl)

    private fun fetchUrlBody(url: String, cookie: String? = null): String = runCatching {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", WEB_UA)
            .header("Accept-Language", "id-ID,id;q=0.9,en-US;q=0.8")
        if (!cookie.isNullOrBlank()) {
            builder.header("Cookie", cookie)
        }
        NoctyHttp.client.newCall(builder.build()).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
        }
    }.getOrDefault("")

    private fun findJsonObjectByKey(element: JsonElement, key: String): JsonObject? {
        return when (element) {
            is JsonObject -> {
                val direct = element[key] as? JsonObject
                if (direct != null) return direct
                element.values.firstNotNullOfOrNull { findJsonObjectByKey(it, key) }
            }
            is JsonArray -> element.firstNotNullOfOrNull { findJsonObjectByKey(it, key) }
            else -> null
        }
    }
}
