package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.local.LocalProfileOverrides
import com.example.data.local.NoctyLocalLibraryRepository
import com.example.data.local.PreferencesRepository
import com.example.data.model.ArtistProfileData
import com.example.data.model.AudioQuality
import com.example.data.model.CuratedMoodChannel
import com.example.data.model.LyricLine
import com.example.data.model.SocialUserProfile
import com.example.data.model.SupabaseFavoriteDto
import com.example.data.model.SupabaseProfileDto
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import com.example.data.model.UserProfile
import com.example.player.NoctyMediaCache
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File

data class HomeFeedData(
    val indonesiaHits: List<Track>,
    val globalTop50: List<Track>,
    val picksForYou: List<Track>,
    val channels: List<CuratedMoodChannel>,
    val viralIndonesia: List<Track> = emptyList(),
    val newReleases: List<Track> = emptyList()
)

class NoctyRepository(
    private val preferencesRepository: PreferencesRepository,
    val localLibraryRepository: NoctyLocalLibraryRepository? = null,
    val playbackHistorySyncRepository: PlaybackHistorySyncRepository? = null,
    val musicCatalogApi: MusicCatalogApi = MusicCatalogApi(),
    val lrcLibApi: LrcLibApi = LrcLibApi(localLibraryRepository),
    private val liveCatalogRepository: LiveCatalogRepository? = null,
    supabaseOverride: SupabaseClient? = null
) {
    private val supabase: SupabaseClient by lazy { supabaseOverride ?: SupabaseClientProvider.authClient }

    val sessionStatus: Flow<SessionStatus> = flow {
        emitAll(supabase.auth.sessionStatus)
    }

    fun handleDeeplink(intent: Intent?) {
        if (intent == null) return
        val data = intent.data
        val normalizedIntent = if (data != null && data.scheme == "nocty" && data.host == "auth-callback") {
            Intent(intent).apply {
                this.data = data.buildUpon().authority("auth").build()
            }
        } else {
            intent
        }
        runCatching { supabase.handleDeeplinks(normalizedIntent) }
    }

    suspend fun signInWithGoogle(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            withTimeout(15_000L) {
                supabase.auth.signInWith(
                    provider = Google,
                    redirectUrl = SupabaseClientProvider.OAUTH_APP_REDIRECT_URL
                )
            }
            preferencesRepository.setGuestActive(false)
        }
    }

    suspend fun signInWithGoogleIdToken(idToken: String, rawNonce: String? = null): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                withTimeout(15_000L) {
                    supabase.auth.signInWith(IDToken) {
                        this.idToken = idToken
                        this.provider = Google
                        if (!rawNonce.isNullOrBlank()) {
                            this.nonce = rawNonce
                        }
                    }
                }
                preferencesRepository.setGuestActive(false)
            }
        }

    suspend fun signInWithEmail(email: String, password: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanEmail = email.trim()
            withTimeout(15_000L) {
                supabase.auth.signInWith(Email) {
                    this.email = cleanEmail
                    this.password = password
                }
            }
            preferencesRepository.setGuestActive(false)
        }
    }

    suspend fun signUpWithEmail(
        email: String,
        password: String,
        displayName: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanEmail = email.trim()
            try {
                withTimeout(15_000L) {
                    supabase.auth.signUpWith(Email) {
                        this.email = cleanEmail
                        this.password = password
                    }
                }
            } catch (err: Throwable) {
                val msg = err.message.orEmpty().lowercase()
                val alreadyExists = msg.contains("user_already_exists") ||
                    msg.contains("already registered") ||
                    msg.contains("already exists") ||
                    msg.contains("already_exists")
                if (!alreadyExists) throw err
                // Auto-attempt sign-in if the user already has an account with these credentials
                withTimeout(15_000L) {
                    supabase.auth.signInWith(Email) {
                        this.email = cleanEmail
                        this.password = password
                    }
                }
                preferencesRepository.setGuestActive(false)
                return@runCatching
            }
            val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }
            val cleanHandle = cleanName.lowercase().replace(Regex("[^a-z0-9_]"), "")
                .ifBlank { "nocty_listener" }
            preferencesRepository.saveProfileOverrides(
                displayName = cleanName,
                username = cleanHandle,
                bio = "Listening in pure iOS 26 liquid glass.",
                localAvatarUri = null,
                moodTags = listOf("Tengah Malam", "Indie", "R&B")
            )
            preferencesRepository.setGuestActive(false)
        }
    }

    fun mapAuthErrorMessage(err: Throwable, isIndo: Boolean): String {
        val raw = (err.message ?: err.localizedMessage).orEmpty().lowercase()
        return when {
            err is kotlinx.coroutines.TimeoutCancellationException || raw.contains("timed out") || raw.contains("timeout") ->
                if (isIndo) "Koneksi ke server melebihi batas waktu. Periksa internet lalu coba lagi."
                else "Authentication timed out. Please check your connection and try again."
            raw.contains("user_already_exists") || raw.contains("already registered") || raw.contains("already_exists") ->
                if (isIndo) "Email sudah terdaftar. Silakan masuk dengan kata sandi akunmu."
                else "This email is already registered. Please sign in with your password."
            raw.contains("invalid_credentials") || raw.contains("invalid login credentials") || raw.contains("wrong password") ->
                if (isIndo) "Email atau kata sandi tidak sesuai."
                else "Incorrect email or password."
            raw.contains("email_not_confirmed") || raw.contains("not confirmed") ->
                if (isIndo) "Email belum dikonfirmasi. Cek kotak masuk email kamu terlebih dahulu."
                else "Please confirm your email address via your inbox before signing in."
            raw.contains("weak_password") || raw.contains("password should be") ->
                if (isIndo) "Kata sandi terlalu lemah. Gunakan minimal 6 karakter."
                else "Password is too weak. Use at least 6 characters."
            raw.contains("rate_limit") || raw.contains("too many requests") || raw.contains("429") ->
                if (isIndo) "Terlalu banyak percobaan. Tunggu sebentar sebelum mencoba lagi."
                else "Too many attempts. Please wait a moment and try again."
            raw.contains("network") || raw.contains("unable to resolve host") || raw.contains("connect") ->
                if (isIndo) "Tidak ada koneksi internet ke server autentikasi."
                else "Unable to reach authentication server. Check your internet connection."
            else ->
                if (isIndo) "Gagal terhubung ke akun. Silakan coba lagi atau gunakan Mode Tamu."
                else "Could not complete sign-in. Please try again or continue as Guest."
        }
    }

    suspend fun enterGuestMode() {
        preferencesRepository.setGuestActive(true)
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        runCatching { supabase.auth.signOut() }
        preferencesRepository.setGuestActive(false)
    }

    suspend fun loadHomeFeed(forceRefresh: Boolean = false): HomeFeedData = withContext(Dispatchers.IO) {
        val favoriteTracks = preferencesRepository.favoriteTracksFlow.first()
        val favoriteIds = favoriteTracks.map { it.id }.toSet()
        val recentEntries = preferencesRepository.recentEntriesFlow.first()
        val recentArtists = runCatching {
            localLibraryRepository?.recentPlayEventsFlow?.first()?.map { it.artist }.orEmpty()
        }.getOrDefault(emptyList())
        val artistSeeds = (recentArtists + recentEntries.map { it.track.artist } + favoriteTracks.map { it.artist })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(5)

        val liveSnapshot = liveCatalogRepository?.loadLiveHomeCatalog(
            favoriteArtistSeeds = artistSeeds,
            forceRefresh = forceRefresh
        )

        if (liveSnapshot != null && (liveSnapshot.indonesiaHits.isNotEmpty() || liveSnapshot.globalTop50.isNotEmpty())) {
            val idHits = liveSnapshot.indonesiaHits.map { it.copy(isFavorite = it.id in favoriteIds) }
            val usHits = liveSnapshot.globalTop50.map { it.copy(isFavorite = it.id in favoriteIds) }
            val viralId = liveSnapshot.viralIndonesia.map { it.copy(isFavorite = it.id in favoriteIds) }
            val newRel = liveSnapshot.newReleases.map { it.copy(isFavorite = it.id in favoriteIds) }
            val picks = liveSnapshot.picksForYou.ifEmpty { idHits.take(12) }.map { it.copy(isFavorite = it.id in favoriteIds) }
            return@withContext HomeFeedData(
                indonesiaHits = idHits,
                globalTop50 = usHits,
                picksForYou = picks,
                channels = musicCatalogApi.curatedChannels,
                viralIndonesia = viralId,
                newReleases = newRel
            )
        }

        coroutineScope {
            val idHitsDeferred = async { musicCatalogApi.fetchTopCharts("id", 25) }
            val usHitsDeferred = async { musicCatalogApi.fetchTopCharts("us", 25) }
            val picksQuery = artistSeeds.take(4).joinToString(" ").ifBlank {
                "Bernadya Tulus Reality Club The Weeknd"
            }
            val picksDeferred = async {
                musicCatalogApi.fetchPicksForMood(
                    query = picksQuery,
                    moodLabel = "Pilihan Buatmu"
                )
            }
            val viralDeferred = async {
                val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
                musicCatalogApi.searchLiveCatalogTracks("lagu viral indonesia terbaru $year")
            }

            val idHits = idHitsDeferred.await().map { it.copy(isFavorite = it.id in favoriteIds) }
            val usHits = usHitsDeferred.await().map { it.copy(isFavorite = it.id in favoriteIds) }
            val picksRaw = picksDeferred.await().ifEmpty { idHits.take(12) }
            val picks = picksRaw.map { it.copy(isFavorite = it.id in favoriteIds) }
            val viral = viralDeferred.await().map { it.copy(isFavorite = it.id in favoriteIds) }

            HomeFeedData(
                indonesiaHits = idHits,
                globalTop50 = usHits,
                picksForYou = picks,
                channels = musicCatalogApi.curatedChannels,
                viralIndonesia = viral,
                newReleases = picks.take(12)
            )
        }
    }

    suspend fun searchTracks(query: String): List<Track> = withContext(Dispatchers.IO) {
        val favoriteIds = preferencesRepository.favoriteTracksFlow.first().map { it.id }.toSet()
        musicCatalogApi.searchLiveCatalogTracks(query).map { it.copy(isFavorite = it.id in favoriteIds) }
    }

    suspend fun fetchChannelTracks(channel: CuratedMoodChannel, isIndonesian: Boolean): List<Track> =
        withContext(Dispatchers.IO) {
            val favoriteIds = preferencesRepository.favoriteTracksFlow.first().map { it.id }.toSet()
            val label = if (isIndonesian) channel.titleId else channel.titleEn
            val live = musicCatalogApi.searchLiveCatalogTracks(channel.query)
            val resolved = if (live.isNotEmpty()) {
                live
            } else {
                musicCatalogApi.fetchPicksForMood(channel.query, label)
            }
            resolved.map { it.copy(isFavorite = it.id in favoriteIds) }
        }

    suspend fun fetchArtistProfile(artistName: String): ArtistProfileData =
        musicCatalogApi.fetchArtistProfile(artistName)

    suspend fun resolveStream(track: Track, quality: AudioQuality, offlineUri: String? = null): ResolvedStream =
        musicCatalogApi.resolvePlayableAudioUrl(track, quality, offlineUri)

    suspend fun resolveMvStreams(track: Track): List<com.example.data.model.MvStreamCandidate> =
        musicCatalogApi.resolveMvStreams(track)

    suspend fun fetchLyrics(track: Track): List<LyricLine> =
        lrcLibApi.fetchLyricsWithOffset(track.id, track.title, track.artist, track.durationMs).first

    suspend fun fetchLyricsWithOffset(track: Track): Pair<List<LyricLine>, Long> =
        lrcLibApi.fetchLyricsWithOffset(track.id, track.title, track.artist, track.durationMs)

    suspend fun saveLyricOffset(trackId: String, offsetMs: Long) {
        runCatching { localLibraryRepository?.saveLyricOffset(trackId, offsetMs) }
    }

    suspend fun recordPlayEvent(track: Track) {
        val syncRepo = playbackHistorySyncRepository
        if (syncRepo != null) {
            runCatching { syncRepo.recordPlayback(track) }
        } else {
            runCatching { localLibraryRepository?.recordPlayEvent(track) }
        }
    }

    suspend fun syncPlaybackHistory() {
        playbackHistorySyncRepository?.syncPendingHistory()
    }

    suspend fun pullRemotePlaybackHistory() {
        playbackHistorySyncRepository?.pullRemoteHistory()
    }

    suspend fun syncLocalTracksToRoom(tracks: List<Track>) {
        runCatching { localLibraryRepository?.upsertTracks(tracks) }
    }

    suspend fun syncPlaylistToRoom(playlist: UserPlaylist) {
        runCatching { localLibraryRepository?.savePlaylist(playlist) }
    }

    suspend fun deletePlaylistFromRoom(playlistId: String) {
        runCatching { localLibraryRepository?.deletePlaylist(playlistId) }
    }

    suspend fun replacePlaylistsInRoom(playlists: List<UserPlaylist>) {
        runCatching { localLibraryRepository?.replaceAllPlaylists(playlists) }
    }

    suspend fun computeCacheSizeMb(context: Context): Double = withContext(Dispatchers.IO) {
        val cacheBytes = folderSizeBytes(context.cacheDir)
        val offlineBytes = NoctyMediaCache.offlineStorageBytes(context)
        (cacheBytes + offlineBytes) / (1024.0 * 1024.0)
    }

    suspend fun clearAllCaches(context: Context) = withContext(Dispatchers.IO) {
        musicCatalogApi.clearStreamCache()
        NoctyMediaCache.clearOfflineAndSimpleCache(context)
        runCatching { localLibraryRepository?.clearAllDownloads() }
        runCatching { localLibraryRepository?.clearLyricsCache() }
        runCatching { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } }
    }

    private fun folderSizeBytes(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { folderSizeBytes(it) } ?: 0L
    }

    suspend fun loadUserProfile(isGuest: Boolean): UserProfile = withContext(Dispatchers.IO) {
        val overrides: LocalProfileOverrides = preferencesRepository.localProfileOverridesFlow.first()
        val user = runCatching { supabase.auth.currentUserOrNull() }.getOrNull()

        if (isGuest || user == null) {
            return@withContext UserProfile(
                id = "guest",
                username = (overrides.username ?: "sena_nocty").trim().removePrefix("@"),
                displayName = overrides.displayName ?: "Sena Ardhana",
                bio = overrides.bio ?: "Koleksi musik tengah malam & suara kaca cair di NOCTY",
                moodStatus = overrides.moodStatus ?: "",
                externalLink = overrides.externalLink ?: "",
                avatarUrl = null,
                localAvatarUri = overrides.localAvatarUri,
                followersCount = 0,
                followingCount = 0,
                listeningMinutes = overrides.listeningMinutes ?: 0,
                twinFriendsCount = 0,
                dailyStreak = 0,
                moodTags = (overrides.moodTags ?: listOf("Tengah Malam", "Mellow", "Hi-Fi", "Fokus"))
                    .map { it.trim().removePrefix("@") }
                    .filter { it.isNotBlank() },
                avatarStickers = overrides.avatarStickers ?: listOf("🙂", "😢", "😅"),
                isGuest = true
            )
        }

        val remoteProfile = runCatching {
            supabase.from("profiles")
                .select { filter { eq("id", user.id) } }
                .decodeSingleOrNull<SupabaseProfileDto>()
        }.getOrNull()

        val emailPrefix = user.email?.substringBefore("@").orEmpty().ifBlank { "nocty_user" }
        val resolvedName = overrides.displayName
            ?: remoteProfile?.displayName
            ?: emailPrefix.replaceFirstChar { it.uppercase() }

        UserProfile(
            id = user.id,
            username = (overrides.username ?: remoteProfile?.username ?: emailPrefix.lowercase()).trim().removePrefix("@"),
            displayName = resolvedName,
            bio = overrides.bio ?: remoteProfile?.bio ?: "Koleksi musik tengah malam & suara kaca cair di NOCTY",
            moodStatus = overrides.moodStatus ?: "",
            externalLink = overrides.externalLink ?: "",
            avatarUrl = remoteProfile?.avatarUrl,
            localAvatarUri = overrides.localAvatarUri,
            followersCount = 0,
            followingCount = remoteProfile?.twinFriends ?: 0,
            listeningMinutes = overrides.listeningMinutes ?: remoteProfile?.listeningMinutes ?: 0,
            twinFriendsCount = remoteProfile?.twinFriends ?: 0,
            dailyStreak = remoteProfile?.dailyStreak ?: 0,
            moodTags = (overrides.moodTags ?: remoteProfile?.moodTags ?: listOf("Tengah Malam", "Mellow", "Hi-Fi", "Fokus"))
                .map { it.trim().removePrefix("@") }
                .filter { it.isNotBlank() },
            avatarStickers = overrides.avatarStickers ?: listOf("🙂", "😢", "😅"),
            isGuest = false
        )
    }

    suspend fun updateProfile(
        current: UserProfile,
        displayName: String,
        username: String,
        bio: String,
        localAvatarUri: String?,
        moodTags: List<String>,
        moodStatus: String = current.moodStatus,
        externalLink: String = current.externalLink
    ): UserProfile = withContext(Dispatchers.IO) {
        val cleanUsername = username.trim().removePrefix("@").ifBlank { current.username.removePrefix("@") }
        val cleanDisplayName = displayName.trim().ifBlank { current.displayName }
        val cleanBio = bio.trim().ifBlank { current.bio }
        val cleanMoodStatus = moodStatus.trim()
        val cleanLink = externalLink.trim()
        val cleanTags = moodTags
            .map { it.trim().removePrefix("@") }
            .filter { it.isNotBlank() }
            .take(4)
            .ifEmpty { listOf("Tengah Malam") }

        preferencesRepository.saveProfileOverrides(
            displayName = cleanDisplayName,
            username = cleanUsername,
            bio = cleanBio,
            localAvatarUri = localAvatarUri,
            moodTags = cleanTags,
            moodStatus = cleanMoodStatus,
            externalLink = cleanLink
        )

        if (!current.isGuest) {
            runCatching {
                supabase.from("profiles").upsert(
                    SupabaseProfileDto(
                        id = current.id,
                        username = cleanUsername,
                        displayName = cleanDisplayName,
                        bio = cleanBio,
                        avatarUrl = current.avatarUrl,
                        listeningMinutes = current.listeningMinutes,
                        twinFriends = current.twinFriendsCount,
                        dailyStreak = current.dailyStreak,
                        moodTags = cleanTags
                    )
                )
            }
        }

        current.copy(
            displayName = cleanDisplayName,
            username = cleanUsername,
            bio = cleanBio,
            moodStatus = cleanMoodStatus,
            externalLink = cleanLink,
            localAvatarUri = localAvatarUri ?: current.localAvatarUri,
            moodTags = cleanTags
        )
    }

    suspend fun syncDailyStreak(profile: UserProfile, streakCount: Int) = withContext(Dispatchers.IO) {
        if (profile.isGuest) return@withContext
        runCatching {
            supabase.from("profiles").update(
                mapOf("daily_streak" to streakCount)
            ) {
                filter { eq("id", profile.id) }
            }
        }
    }

    suspend fun toggleFavorite(track: Track, isGuest: Boolean): List<Track> = withContext(Dispatchers.IO) {
        val updated = preferencesRepository.toggleFavoriteTrack(track)
        val isNowFav = updated.any { it.id == track.id }
        runCatching { localLibraryRepository?.setFavorite(track, isNowFav) }
        val userId = runCatching { supabase.auth.currentUserOrNull()?.id }.getOrNull()
        if (!isGuest && userId != null) {
            runCatching {
                if (updated.any { it.id == track.id }) {
                    supabase.from("favorites").upsert(SupabaseFavoriteDto(userId = userId, trackId = track.id))
                } else {
                    supabase.from("favorites").delete {
                        filter {
                            eq("user_id", userId)
                            eq("track_id", track.id)
                        }
                    }
                }
            }
        }
        updated
    }

    /**
     * Cross-version social user search against Supabase `profiles`.
     * Never filters by app_version so older and newer app builds can discover each other.
     */
    suspend fun searchSocialProfiles(rawQuery: String): Result<List<SocialUserProfile>> =
        withContext(Dispatchers.IO) {
            val cleaned = rawQuery.trim().removePrefix("@").trim()
            val safeQuery = cleaned.replace(Regex("[,()\"'\\\\]"), "").trim()
            val myUserId = runCatching { supabase.auth.currentUserOrNull()?.id }.getOrNull()

            runCatching {
                val rows: List<SupabaseProfileDto> = if (safeQuery.isBlank()) {
                    supabase.from("profiles")
                        .select { limit(25) }
                        .decodeList<SupabaseProfileDto>()
                } else {
                    val primaryResult = runCatching {
                        supabase.from("profiles")
                            .select {
                                filter {
                                    or {
                                        ilike("username", "%$safeQuery%")
                                        ilike("display_name", "%$safeQuery%")
                                        ilike("friend_code", "%$safeQuery%")
                                    }
                                }
                                limit(30)
                            }
                            .decodeList<SupabaseProfileDto>()
                    }

                    val initialRows = primaryResult.getOrElse { err ->
                        Log.w(
                            "NoctySocialSearch",
                            "Primary profiles search fallback (likely missing friend_code column or PostgREST error): ${err.message}"
                        )
                        supabase.from("profiles")
                            .select {
                                filter {
                                    or {
                                        ilike("username", "%$safeQuery%")
                                        ilike("display_name", "%$safeQuery%")
                                    }
                                }
                                limit(30)
                            }
                            .decodeList<SupabaseProfileDto>()
                    }

                    // Fallback for older profiles that do not have friend_code persisted in DB yet
                    if (initialRows.isEmpty() && safeQuery.startsWith("NCTY", ignoreCase = true)) {
                        val pool = supabase.from("profiles")
                            .select { limit(100) }
                            .decodeList<SupabaseProfileDto>()
                        pool.filter { dto ->
                            val code = dto.friendCode?.takeIf { it.isNotBlank() }
                                ?: "NCTY-${dto.id.replace("-", "").take(6).uppercase()}"
                            code.contains(safeQuery, ignoreCase = true) ||
                                dto.username.orEmpty().contains(safeQuery, ignoreCase = true) ||
                                dto.displayName.orEmpty().contains(safeQuery, ignoreCase = true)
                        }
                    } else {
                        initialRows
                    }
                }

                if (rows.isEmpty()) {
                    Log.w(
                        "NoctySocialSearch",
                        "Supabase profiles query returned 0 rows for query='$safeQuery' (authUid=${myUserId ?: "anon"}). " +
                            "If users exist in Supabase, verify RLS SELECT policy on public.profiles."
                    )
                } else {
                    Log.d("NoctySocialSearch", "Loaded ${rows.size} profiles for query='$safeQuery'")
                }

                rows.asSequence()
                    .filter { dto -> myUserId == null || dto.id != myUserId }
                    .distinctBy { it.id }
                    .map { dto ->
                        val fallbackHandle = dto.username
                            ?.trim()
                            ?.removePrefix("@")
                            ?.takeIf { it.isNotBlank() }
                            ?: "nocty_${dto.id.replace("-", "").take(6).lowercase()}"
                        val resolvedName = dto.displayName
                            ?.trim()
                            ?.takeIf { it.isNotBlank() }
                            ?: fallbackHandle
                        val resolvedCode = dto.friendCode
                            ?.trim()
                            ?.takeIf { it.isNotBlank() }
                            ?: "NCTY-${dto.id.replace("-", "").take(6).uppercase()}"
                        val streak = dto.dailyStreak ?: 0
                        SocialUserProfile(
                            id = dto.id,
                            username = fallbackHandle,
                            displayName = resolvedName,
                            friendCode = resolvedCode,
                            bio = dto.bio.orEmpty(),
                            avatarUrl = dto.avatarUrl,
                            tierNumber = (streak / 7 + 1).coerceIn(1, 10),
                            streakDays = streak,
                            isPublicAccount = true,
                            favoriteArtists = dto.moodTags.orEmpty()
                        )
                    }
                    .toList()
            }.onFailure { err ->
                Log.e(
                    "NoctySocialSearch",
                    "Supabase profiles search error (check RLS SELECT policy / network): ${err.message}",
                    err
                )
            }
        }
}
