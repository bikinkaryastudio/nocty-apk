package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AudioQuality
import com.example.data.model.DynamicIslandMaterial
import com.example.data.model.DynamicIslandModel
import com.example.data.model.LockScreenStyle
import com.example.data.model.NoctySettingsState
import com.example.data.model.ProfileBackgroundMode
import com.example.data.model.RecentTrackEntry
import com.example.data.model.SpaceCardItem
import com.example.data.model.SpaceCardType
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import com.example.i18n.NoctyLanguage
import com.example.system.DeviceCapabilityDetector
import com.example.ui.theme.NoctyThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

private val Context.noctyDataStore: DataStore<Preferences> by preferencesDataStore(name = "nocty_prefs")

class PreferencesRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val GUEST_ACTIVE = booleanPreferencesKey("guest_active")
        val DISPLAY_NAME = stringPreferencesKey("profile_display_name")
        val USERNAME = stringPreferencesKey("profile_username")
        val BIO = stringPreferencesKey("profile_bio")
        val MOOD_STATUS = stringPreferencesKey("profile_mood_status")
        val LOCAL_AVATAR_URI = stringPreferencesKey("profile_local_avatar_uri")
        val MOOD_TAGS = stringSetPreferencesKey("profile_mood_tags")
        val AVATAR_STICKERS = stringPreferencesKey("profile_avatar_stickers")
        val FAVORITE_TRACKS_JSON = stringPreferencesKey("favorite_tracks_json")
        val RECENT_ENTRIES_JSON = stringPreferencesKey("recent_entries_json")
        val PLAYLISTS_JSON = stringPreferencesKey("user_playlists_json")
        val LOCAL_TRACKS_JSON = stringPreferencesKey("local_audio_tracks_json")
        val SPACE_CARDS_JSON = stringPreferencesKey("space_cards_json")
        val LYRIC_WHISPERS_JSON = stringPreferencesKey("lyric_whispers_json")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val LISTENING_MINUTES = intPreferencesKey("listening_minutes")
        val TWIN_SERVER_URL = stringPreferencesKey("twin_server_url")

        // Full Settings
        val SHOW_NOW_PLAYING_FRIENDS = booleanPreferencesKey("show_now_playing_friends")
        val DEFAULT_TWIN_PUBLIC = booleanPreferencesKey("default_twin_public")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val GAPLESS_PLAYBACK = booleanPreferencesKey("gapless_playback")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_seconds")
        val VOLUME_NORMALIZATION = booleanPreferencesKey("volume_normalization")
        val DEFAULT_PITCH_LOCK = booleanPreferencesKey("default_pitch_lock")
        val BACKGROUND_KEEP_ALIVE = booleanPreferencesKey("background_keep_alive")
        val DYNAMIC_ISLAND_OVERLAY = booleanPreferencesKey("dynamic_island_overlay")
        val HAS_USER_SET_DYNAMIC_ISLAND = booleanPreferencesKey("has_user_set_dynamic_island")
        val DYNAMIC_ISLAND_MODEL = stringPreferencesKey("dynamic_island_model")
        val DYNAMIC_ISLAND_MATERIAL = stringPreferencesKey("dynamic_island_material")
        val DYNAMIC_ISLAND_OFFSET_X = intPreferencesKey("dynamic_island_offset_x")
        val LOCK_SCREEN_WIDGET = booleanPreferencesKey("lock_screen_widget")
        val LOCK_SCREEN_STYLE = stringPreferencesKey("lock_screen_style")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback_enabled")
        val DATA_SAVER = booleanPreferencesKey("data_saver_enabled")
        val PROFILE_BG_MODE = stringPreferencesKey("profile_bg_mode")
        val PROFILE_CUSTOM_MEDIA_URI = stringPreferencesKey("profile_custom_media_uri")
        val PROFILE_BG_BLUR = floatPreferencesKey("profile_bg_blur")
        val PROFILE_BG_DIM = floatPreferencesKey("profile_bg_dim")
        val PROFILE_BG_MONOCHROME = booleanPreferencesKey("profile_bg_monochrome")
        val HAS_DISMISSED_PERMISSION_PROMPT = booleanPreferencesKey("has_dismissed_permission_prompt")
    }

    private val defaultDynamicIslandEnabled: Boolean by lazy {
        !DeviceCapabilityDetector.detect().hasNativeDynamicIsland
    }

    val settingsFlow: Flow<NoctySettingsState> = context.noctyDataStore.data.map { prefs ->
        val userSetIsland = prefs[Keys.HAS_USER_SET_DYNAMIC_ISLAND] ?: false
        NoctySettingsState(
            showNowPlayingToFriends = prefs[Keys.SHOW_NOW_PLAYING_FRIENDS] ?: true,
            defaultTwinRoomPublic = prefs[Keys.DEFAULT_TWIN_PUBLIC] ?: true,
            themeMode = NoctyThemeMode.fromCode(prefs[Keys.THEME_MODE]),
            glassIntensity = prefs[Keys.GLASS_INTENSITY] ?: 1.0f,
            language = NoctyLanguage.fromCode(prefs[Keys.LANGUAGE]),
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            dataSaverEnabled = prefs[Keys.DATA_SAVER] ?: false,
            profileBackgroundMode = ProfileBackgroundMode.fromCode(prefs[Keys.PROFILE_BG_MODE]),
            profileCustomMediaUri = prefs[Keys.PROFILE_CUSTOM_MEDIA_URI],
            profileBackgroundBlur = prefs[Keys.PROFILE_BG_BLUR] ?: 0.22f,
            profileBackgroundDim = prefs[Keys.PROFILE_BG_DIM] ?: 0.45f,
            profileBackgroundMonochrome = prefs[Keys.PROFILE_BG_MONOCHROME] ?: true,
            audioQuality = AudioQuality.fromCode(prefs[Keys.AUDIO_QUALITY]),
            gaplessPlayback = prefs[Keys.GAPLESS_PLAYBACK] ?: true,
            crossfadeSeconds = prefs[Keys.CROSSFADE_SEC] ?: 3,
            volumeNormalization = prefs[Keys.VOLUME_NORMALIZATION] ?: true,
            defaultPitchLock = prefs[Keys.DEFAULT_PITCH_LOCK] ?: true,
            backgroundKeepAlive = prefs[Keys.BACKGROUND_KEEP_ALIVE] ?: true,
            floatingDynamicIslandEnabled = if (userSetIsland) {
                prefs[Keys.DYNAMIC_ISLAND_OVERLAY] ?: defaultDynamicIslandEnabled
            } else {
                defaultDynamicIslandEnabled
            },
            hasUserSetDynamicIsland = userSetIsland,
            dynamicIslandModel = DynamicIslandModel.fromCode(prefs[Keys.DYNAMIC_ISLAND_MODEL]),
            dynamicIslandMaterial = DynamicIslandMaterial.fromCode(prefs[Keys.DYNAMIC_ISLAND_MATERIAL]),
            dynamicIslandOffsetX = prefs[Keys.DYNAMIC_ISLAND_OFFSET_X] ?: 0,
            lockScreenWidgetEnabled = prefs[Keys.LOCK_SCREEN_WIDGET] ?: true,
            lockScreenStyle = LockScreenStyle.fromCode(prefs[Keys.LOCK_SCREEN_STYLE]),
            hasDismissedPermissionPrompt = prefs[Keys.HAS_DISMISSED_PERMISSION_PROMPT] ?: false
        )
    }

    val languageFlow: Flow<NoctyLanguage> = context.noctyDataStore.data.map { prefs ->
        NoctyLanguage.fromCode(prefs[Keys.LANGUAGE])
    }

    val themeModeFlow: Flow<NoctyThemeMode> = context.noctyDataStore.data.map { prefs ->
        NoctyThemeMode.fromCode(prefs[Keys.THEME_MODE])
    }

    val isGuestActiveFlow: Flow<Boolean> = context.noctyDataStore.data.map { prefs ->
        prefs[Keys.GUEST_ACTIVE] ?: false
    }

    val favoriteTracksFlow: Flow<List<Track>> = context.noctyDataStore.data.map { prefs ->
        val raw = prefs[Keys.FAVORITE_TRACKS_JSON] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<Track>>(raw) }.getOrDefault(emptyList())
    }

    val recentEntriesFlow: Flow<List<RecentTrackEntry>> = context.noctyDataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENT_ENTRIES_JSON] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<RecentTrackEntry>>(raw) }.getOrDefault(emptyList())
    }

    val playlistsFlow: Flow<List<UserPlaylist>> = context.noctyDataStore.data.map { prefs ->
        val raw = prefs[Keys.PLAYLISTS_JSON] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<UserPlaylist>>(raw) }.getOrDefault(emptyList())
    }

    val localTracksFlow: Flow<List<Track>> = context.noctyDataStore.data.map { prefs ->
        val raw = prefs[Keys.LOCAL_TRACKS_JSON] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<Track>>(raw) }.getOrDefault(emptyList())
    }

    val spaceCardsFlow: Flow<List<SpaceCardItem>> = context.noctyDataStore.data.map { prefs ->
        val raw = prefs[Keys.SPACE_CARDS_JSON]
        if (raw.isNullOrBlank()) {
            defaultSpaceCards()
        } else {
            runCatching { json.decodeFromString<List<SpaceCardItem>>(raw) }
                .getOrDefault(defaultSpaceCards())
                .ifEmpty { defaultSpaceCards() }
        }
    }

    val lyricWhispersFlow: Flow<Map<String, String>> = context.noctyDataStore.data.map { prefs ->
        val raw = prefs[Keys.LYRIC_WHISPERS_JSON] ?: return@map emptyMap()
        runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrDefault(emptyMap())
    }

    val recentSearchesFlow: Flow<List<String>> = context.noctyDataStore.data.map { prefs ->
        prefs[Keys.RECENT_SEARCHES]
            ?.split("|")
            ?.filter { it.isNotBlank() }
            .orEmpty()
    }

    val twinServerUrlFlow: Flow<String> = context.noctyDataStore.data.map { prefs ->
        prefs[Keys.TWIN_SERVER_URL]
            ?: "wss://ais-dev-bthyuabtnj4esbhqiyoib5-519239937671.asia-southeast1.run.app/ws/twin"
    }

    val localProfileOverridesFlow: Flow<LocalProfileOverrides> = context.noctyDataStore.data.map { prefs ->
        LocalProfileOverrides(
            displayName = prefs[Keys.DISPLAY_NAME],
            username = prefs[Keys.USERNAME],
            bio = prefs[Keys.BIO],
            moodStatus = prefs[Keys.MOOD_STATUS],
            localAvatarUri = prefs[Keys.LOCAL_AVATAR_URI],
            moodTags = prefs[Keys.MOOD_TAGS]?.toList(),
            avatarStickers = prefs[Keys.AVATAR_STICKERS]?.split("|")?.filter { it.isNotBlank() },
            listeningMinutes = prefs[Keys.LISTENING_MINUTES]
        )
    }

    suspend fun setLanguage(language: NoctyLanguage) {
        context.noctyDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: NoctyThemeMode) {
        context.noctyDataStore.edit { it[Keys.THEME_MODE] = mode.code }
    }

    suspend fun setGlassIntensity(intensity: Float) {
        context.noctyDataStore.edit { it[Keys.GLASS_INTENSITY] = intensity.coerceIn(0.4f, 1.5f) }
    }

    suspend fun setAudioQuality(quality: AudioQuality) {
        context.noctyDataStore.edit { it[Keys.AUDIO_QUALITY] = quality.code }
    }

    suspend fun updateSettings(transform: (NoctySettingsState) -> NoctySettingsState) {
        context.noctyDataStore.edit { prefs ->
            val userSetIsland = prefs[Keys.HAS_USER_SET_DYNAMIC_ISLAND] ?: false
            val current = NoctySettingsState(
                showNowPlayingToFriends = prefs[Keys.SHOW_NOW_PLAYING_FRIENDS] ?: true,
                defaultTwinRoomPublic = prefs[Keys.DEFAULT_TWIN_PUBLIC] ?: true,
                themeMode = NoctyThemeMode.fromCode(prefs[Keys.THEME_MODE]),
                glassIntensity = prefs[Keys.GLASS_INTENSITY] ?: 1.0f,
                language = NoctyLanguage.fromCode(prefs[Keys.LANGUAGE]),
                hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
                dataSaverEnabled = prefs[Keys.DATA_SAVER] ?: false,
                profileBackgroundMode = ProfileBackgroundMode.fromCode(prefs[Keys.PROFILE_BG_MODE]),
                profileCustomMediaUri = prefs[Keys.PROFILE_CUSTOM_MEDIA_URI],
                profileBackgroundBlur = prefs[Keys.PROFILE_BG_BLUR] ?: 0.22f,
                profileBackgroundDim = prefs[Keys.PROFILE_BG_DIM] ?: 0.45f,
                profileBackgroundMonochrome = prefs[Keys.PROFILE_BG_MONOCHROME] ?: true,
                audioQuality = AudioQuality.fromCode(prefs[Keys.AUDIO_QUALITY]),
                gaplessPlayback = prefs[Keys.GAPLESS_PLAYBACK] ?: true,
                crossfadeSeconds = prefs[Keys.CROSSFADE_SEC] ?: 3,
                volumeNormalization = prefs[Keys.VOLUME_NORMALIZATION] ?: true,
                defaultPitchLock = prefs[Keys.DEFAULT_PITCH_LOCK] ?: true,
                backgroundKeepAlive = prefs[Keys.BACKGROUND_KEEP_ALIVE] ?: true,
                floatingDynamicIslandEnabled = if (userSetIsland) {
                    prefs[Keys.DYNAMIC_ISLAND_OVERLAY] ?: defaultDynamicIslandEnabled
                } else {
                    defaultDynamicIslandEnabled
                },
                hasUserSetDynamicIsland = userSetIsland,
                dynamicIslandModel = DynamicIslandModel.fromCode(prefs[Keys.DYNAMIC_ISLAND_MODEL]),
                dynamicIslandMaterial = DynamicIslandMaterial.fromCode(prefs[Keys.DYNAMIC_ISLAND_MATERIAL]),
                dynamicIslandOffsetX = prefs[Keys.DYNAMIC_ISLAND_OFFSET_X] ?: 0,
                lockScreenWidgetEnabled = prefs[Keys.LOCK_SCREEN_WIDGET] ?: true,
                lockScreenStyle = LockScreenStyle.fromCode(prefs[Keys.LOCK_SCREEN_STYLE]),
                hasDismissedPermissionPrompt = prefs[Keys.HAS_DISMISSED_PERMISSION_PROMPT] ?: false
            )
            val updated = transform(current)
            prefs[Keys.SHOW_NOW_PLAYING_FRIENDS] = updated.showNowPlayingToFriends
            prefs[Keys.DEFAULT_TWIN_PUBLIC] = updated.defaultTwinRoomPublic
            prefs[Keys.THEME_MODE] = updated.themeMode.code
            prefs[Keys.GLASS_INTENSITY] = updated.glassIntensity
            prefs[Keys.LANGUAGE] = updated.language.code
            prefs[Keys.HAPTIC_FEEDBACK] = updated.hapticFeedbackEnabled
            prefs[Keys.DATA_SAVER] = updated.dataSaverEnabled
            prefs[Keys.PROFILE_BG_MODE] = updated.profileBackgroundMode.code
            if (updated.profileCustomMediaUri != null) {
                prefs[Keys.PROFILE_CUSTOM_MEDIA_URI] = updated.profileCustomMediaUri
            } else {
                prefs.remove(Keys.PROFILE_CUSTOM_MEDIA_URI)
            }
            prefs[Keys.PROFILE_BG_BLUR] = updated.profileBackgroundBlur.coerceIn(0f, 1f)
            prefs[Keys.PROFILE_BG_DIM] = updated.profileBackgroundDim.coerceIn(0f, 0.85f)
            prefs[Keys.PROFILE_BG_MONOCHROME] = updated.profileBackgroundMonochrome
            prefs[Keys.AUDIO_QUALITY] = updated.audioQuality.code
            prefs[Keys.GAPLESS_PLAYBACK] = updated.gaplessPlayback
            prefs[Keys.CROSSFADE_SEC] = updated.crossfadeSeconds
            prefs[Keys.VOLUME_NORMALIZATION] = updated.volumeNormalization
            prefs[Keys.DEFAULT_PITCH_LOCK] = updated.defaultPitchLock
            prefs[Keys.BACKGROUND_KEEP_ALIVE] = updated.backgroundKeepAlive
            prefs[Keys.DYNAMIC_ISLAND_OVERLAY] = updated.floatingDynamicIslandEnabled
            prefs[Keys.HAS_USER_SET_DYNAMIC_ISLAND] = updated.hasUserSetDynamicIsland
            prefs[Keys.DYNAMIC_ISLAND_MODEL] = updated.dynamicIslandModel.code
            prefs[Keys.DYNAMIC_ISLAND_MATERIAL] = updated.dynamicIslandMaterial.code
            prefs[Keys.DYNAMIC_ISLAND_OFFSET_X] = updated.dynamicIslandOffsetX.coerceIn(-64, 64)
            prefs[Keys.LOCK_SCREEN_WIDGET] = updated.lockScreenWidgetEnabled
            prefs[Keys.LOCK_SCREEN_STYLE] = updated.lockScreenStyle.code
            prefs[Keys.HAS_DISMISSED_PERMISSION_PROMPT] = updated.hasDismissedPermissionPrompt
        }
    }

    suspend fun setGuestActive(active: Boolean) {
        context.noctyDataStore.edit { it[Keys.GUEST_ACTIVE] = active }
    }

    suspend fun setTwinServerUrl(url: String) {
        val clean = url.trim()
        if (clean.isNotBlank()) {
            context.noctyDataStore.edit { it[Keys.TWIN_SERVER_URL] = clean }
        }
    }

    suspend fun saveProfileOverrides(
        displayName: String,
        username: String,
        bio: String,
        localAvatarUri: String?,
        moodTags: List<String>,
        avatarStickers: List<String>? = null,
        moodStatus: String? = null
    ) {
        context.noctyDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = displayName
            prefs[Keys.USERNAME] = username
            prefs[Keys.BIO] = bio
            if (moodStatus != null) {
                prefs[Keys.MOOD_STATUS] = moodStatus
            }
            if (localAvatarUri != null) {
                prefs[Keys.LOCAL_AVATAR_URI] = localAvatarUri
            }
            prefs[Keys.MOOD_TAGS] = moodTags.toSet()
            if (avatarStickers != null) {
                prefs[Keys.AVATAR_STICKERS] = avatarStickers.joinToString("|")
            }
        }
    }

    suspend fun saveAvatarStickers(stickers: List<String>) {
        context.noctyDataStore.edit { prefs ->
            prefs[Keys.AVATAR_STICKERS] = stickers.take(6).joinToString("|")
        }
    }

    suspend fun toggleFavoriteTrack(track: Track): List<Track> {
        var updated: List<Track> = emptyList()
        context.noctyDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_TRACKS_JSON]
                ?.let { runCatching { json.decodeFromString<List<Track>>(it) }.getOrNull() }
                .orEmpty()
            updated = if (current.any { it.id == track.id }) {
                current.filterNot { it.id == track.id }
            } else {
                listOf(track.copy(isFavorite = true)) + current.take(49)
            }
            prefs[Keys.FAVORITE_TRACKS_JSON] = json.encodeToString(updated)
        }
        return updated
    }

    suspend fun recordRecentTrack(track: Track) {
        context.noctyDataStore.edit { prefs ->
            val existing = prefs[Keys.RECENT_ENTRIES_JSON]
                ?.let { runCatching { json.decodeFromString<List<RecentTrackEntry>>(it) }.getOrNull() }
                .orEmpty()
            val entry = RecentTrackEntry(track = track, playedAtMs = System.currentTimeMillis())
            val updated = (listOf(entry) + existing.filterNot { it.track.id == track.id }).take(24)
            prefs[Keys.RECENT_ENTRIES_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun createPlaylist(name: String, initialTrack: Track? = null): UserPlaylist {
        val playlist = UserPlaylist(
            id = "pl_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { "Midnight Mix" },
            tracks = listOfNotNull(initialTrack)
        )
        context.noctyDataStore.edit { prefs ->
            val existing = prefs[Keys.PLAYLISTS_JSON]
                ?.let { runCatching { json.decodeFromString<List<UserPlaylist>>(it) }.getOrNull() }
                .orEmpty()
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(listOf(playlist) + existing)
        }
        return playlist
    }

    suspend fun addTrackToPlaylist(playlistId: String, track: Track) {
        context.noctyDataStore.edit { prefs ->
            val existing = prefs[Keys.PLAYLISTS_JSON]
                ?.let { runCatching { json.decodeFromString<List<UserPlaylist>>(it) }.getOrNull() }
                .orEmpty()
            val updated = existing.map { pl ->
                if (pl.id == playlistId && pl.tracks.none { it.id == track.id }) {
                    pl.copy(tracks = pl.tracks + track)
                } else pl
            }
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun addLocalTracks(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        context.noctyDataStore.edit { prefs ->
            val existing = prefs[Keys.LOCAL_TRACKS_JSON]
                ?.let { runCatching { json.decodeFromString<List<Track>>(it) }.getOrNull() }
                .orEmpty()
            val merged = (tracks + existing).distinctBy { it.localUri ?: it.id }
            prefs[Keys.LOCAL_TRACKS_JSON] = json.encodeToString(merged)
        }
    }

    suspend fun saveSpaceCards(cards: List<SpaceCardItem>) {
        context.noctyDataStore.edit { prefs ->
            prefs[Keys.SPACE_CARDS_JSON] = json.encodeToString(cards)
        }
    }

    suspend fun saveLyricWhisper(trackId: String, whisper: String) {
        context.noctyDataStore.edit { prefs ->
            val existing = prefs[Keys.LYRIC_WHISPERS_JSON]
                ?.let { runCatching { json.decodeFromString<Map<String, String>>(it) }.getOrNull() }
                .orEmpty()
                .toMutableMap()
            if (whisper.isBlank()) existing.remove(trackId) else existing[trackId] = whisper.trim()
            prefs[Keys.LYRIC_WHISPERS_JSON] = json.encodeToString(existing)
        }
    }

    suspend fun addSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        context.noctyDataStore.edit { prefs ->
            val existing = prefs[Keys.RECENT_SEARCHES]
                ?.split("|")
                ?.filter { it.isNotBlank() }
                .orEmpty()
            val updated = (listOf(clean) + existing.filterNot { it.equals(clean, ignoreCase = true) }).take(8)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString("|")
        }
    }

    suspend fun clearSearchHistory() {
        context.noctyDataStore.edit { it.remove(Keys.RECENT_SEARCHES) }
    }

    suspend fun incrementListeningMinutes(minutes: Int = 1) {
        context.noctyDataStore.edit { prefs ->
            val current = prefs[Keys.LISTENING_MINUTES] ?: 0
            prefs[Keys.LISTENING_MINUTES] = current + minutes
        }
    }

    private fun defaultSpaceCards(): List<SpaceCardItem> = listOf(
        SpaceCardItem(
            id = "space_music",
            type = SpaceCardType.MUSIC,
            title = "Lagu",
            subtitle = "tengahmalam",
            stickers = listOf("💖", "🎧"),
            reactionEmoji = "🙂",
            accentHex = 0xFFFFFFFF
        ),
        SpaceCardItem(
            id = "space_lyrics",
            type = SpaceCardType.LYRICS,
            title = "Lirik",
            subtitle = "NOCTY Space",
            quote = "Carrying nocturnal resonance in pure liquid glass.",
            stickers = listOf("✨"),
            reactionEmoji = "😢",
            accentHex = 0xFFFFFFFF
        ),
        SpaceCardItem(
            id = "space_picture",
            type = SpaceCardType.PICTURE,
            title = "Momen",
            subtitle = "tengahmalam",
            stickers = listOf("🔥", "💯"),
            reactionEmoji = "😅",
            accentHex = 0xFFFFFFFF
        )
    )
}

data class LocalProfileOverrides(
    val displayName: String? = null,
    val username: String? = null,
    val bio: String? = null,
    val moodStatus: String? = null,
    val localAvatarUri: String? = null,
    val moodTags: List<String>? = null,
    val avatarStickers: List<String>? = null,
    val listeningMinutes: Int? = null
)
