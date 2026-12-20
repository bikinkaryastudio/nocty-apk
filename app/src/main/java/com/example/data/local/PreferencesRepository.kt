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
import com.example.data.model.CoupleStreakState
import com.example.data.model.CritterCatalog
import com.example.data.model.CritterGamificationState
import com.example.data.model.DmFriendThread
import com.example.data.model.DmMessage
import com.example.data.model.PersistedStreakMetadata
import com.example.data.model.DynamicIslandMaterial
import com.example.data.model.DynamicIslandModel
import com.example.data.model.DynamicIslandNotifDuration
import com.example.data.model.LockScreenStyle
import com.example.data.model.NoctySettingsState
import com.example.data.model.OfflineDownloadQuality
import com.example.data.model.OfflineStorageQuota
import com.example.data.model.PerformancePresetMode
import com.example.data.model.ProfileActivityStatus
import com.example.data.model.ProfileBackgroundMode
import com.example.data.model.RadioDjVoiceStyle
import com.example.data.model.RecentTrackEntry
import com.example.data.model.ShazamHistoryItem
import com.example.data.model.SpaceCardItem
import com.example.data.model.SpaceCardType
import com.example.data.model.Track
import com.example.data.model.TransitionMode
import com.example.data.model.UserPlaylist
import com.example.i18n.NoctyLanguage
import com.example.ui.theme.NoctyThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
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
        val PENDING_PLAYLIST_DELETES = stringSetPreferencesKey("pending_playlist_deletes")
        val MIGRATED_PLAYLISTS_USER_IDS = stringSetPreferencesKey("migrated_playlists_user_ids")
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
        val DYNAMIC_ISLAND_OFFSET_Y = intPreferencesKey("dynamic_island_offset_y")
        val DYNAMIC_ISLAND_SCALE = floatPreferencesKey("dynamic_island_scale")
        val DYNAMIC_ISLAND_NOTIF_DURATION = stringPreferencesKey("dynamic_island_notif_duration")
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
        val EXTERNAL_LINK = stringPreferencesKey("profile_external_link")
        val ACTIVE_APP_ICON_KEY = stringPreferencesKey("active_app_icon_key")

        // Critters & Gamification
        val UNLOCKED_CRITTERS = stringSetPreferencesKey("unlocked_critter_ids")
        val ACTIVE_CRITTER_ID = stringPreferencesKey("active_critter_id")
        val VINYL_COINS = intPreferencesKey("vinyl_coins")
        val OPENED_CAPSULES_COUNT = intPreferencesKey("opened_capsules_count")
        val DAILY_PLAYS_COUNT = intPreferencesKey("daily_plays_count")
        val DAILY_PLAYS_DATE = stringPreferencesKey("daily_plays_date")
        val DAILY_PLAYS_CLAIMED = booleanPreferencesKey("daily_plays_claimed")
        val DAILY_SLIP_SHARED = booleanPreferencesKey("daily_slip_shared")
        val LAST_COIN_HOUR_BUCKET = intPreferencesKey("last_coin_hour_bucket")
        val TRANSITION_MODE = stringPreferencesKey("transition_mode")
        val CRITTERS_ANIMATION_ENABLED = booleanPreferencesKey("critters_animation_enabled")
        val LOCK_SCREEN_LYRICS_ENABLED = booleanPreferencesKey("lock_screen_lyrics_enabled")
        val DM_THREADS_JSON = stringPreferencesKey("dm_threads_json")

        // Performance & Profile Status & Shazam History
        val PERF_MODE = stringPreferencesKey("perf_mode")
        val PERF_HAZE_GLASS = booleanPreferencesKey("perf_haze_glass")
        val PERF_GLASS_REFRACTION = booleanPreferencesKey("perf_glass_refraction")
        val PERF_LYRICS_BLUR = booleanPreferencesKey("perf_lyrics_blur")
        val PERF_ANIMATED_ART = booleanPreferencesKey("perf_animated_art")
        val PERF_ISLAND_MORPH = booleanPreferencesKey("perf_island_morph")
        val PERF_HIGH_REFRESH = booleanPreferencesKey("perf_high_refresh")
        val PERF_REALTIME_SPECTRUM = booleanPreferencesKey("perf_realtime_spectrum")
        val PERF_STUDIO_PARTICLES = booleanPreferencesKey("perf_studio_particles")
        val PERF_AUTOMIX_VISUALS = booleanPreferencesKey("perf_automix_visuals")
        val LAST_BENCHMARK_FPS = intPreferencesKey("last_benchmark_fps")
        val LAST_BENCHMARK_MODE = stringPreferencesKey("last_benchmark_mode")
        val PROFILE_ACTIVITY_STATUS = stringPreferencesKey("profile_activity_status")
        val SHAZAM_HISTORY_JSON = stringPreferencesKey("shazam_history_json")
        val SNITCH_MODE_ENABLED = booleanPreferencesKey("snitch_mode_enabled")
        val STOP_MUSIC_ON_SWIPE_CLOSE = booleanPreferencesKey("stop_music_on_swipe_close")
        val SOCIAL_PROFILE_PUBLIC = booleanPreferencesKey("social_profile_public")
        val UPDATE_NOTIFICATIONS_ENABLED = booleanPreferencesKey("update_notifications_enabled")
        val STREAK_REMINDER_ENABLED = booleanPreferencesKey("streak_reminder_enabled")
        val HAS_PROMPTED_POST_NOTIFICATIONS = booleanPreferencesKey("has_prompted_post_notifications")
        val AI_RADIO_DJ_ENABLED = booleanPreferencesKey("ai_radio_dj_enabled")
        val AI_RADIO_DJ_VOICE_STYLE = stringPreferencesKey("ai_radio_dj_voice_style")
        val OFFLINE_DOWNLOAD_QUALITY = stringPreferencesKey("offline_download_quality")
        val OFFLINE_STORAGE_QUOTA = stringPreferencesKey("offline_storage_quota")
        val SMART_AUTO_EVICT_ENABLED = booleanPreferencesKey("smart_auto_evict_enabled")
        val STREAK_METADATA_JSON = stringPreferencesKey("streak_metadata_json")
        val COUPLE_STREAK_JSON = stringPreferencesKey("couple_streak_json")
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
            audioQuality = AudioQuality.fromCode(prefs[Keys.AUDIO_QUALITY] ?: AudioQuality.LOSSLESS.code),
            transitionMode = TransitionMode.fromCode(prefs[Keys.TRANSITION_MODE]),
            gaplessPlayback = prefs[Keys.GAPLESS_PLAYBACK] ?: true,
            crossfadeSeconds = prefs[Keys.CROSSFADE_SEC] ?: 3,
            volumeNormalization = prefs[Keys.VOLUME_NORMALIZATION] ?: true,
            defaultPitchLock = prefs[Keys.DEFAULT_PITCH_LOCK] ?: true,
            backgroundKeepAlive = prefs[Keys.BACKGROUND_KEEP_ALIVE] ?: true,
            crittersAnimationEnabled = prefs[Keys.CRITTERS_ANIMATION_ENABLED] ?: true,
            floatingDynamicIslandEnabled = prefs[Keys.DYNAMIC_ISLAND_OVERLAY] ?: false,
            hasUserSetDynamicIsland = userSetIsland,
            dynamicIslandModel = DynamicIslandModel.fromCode(prefs[Keys.DYNAMIC_ISLAND_MODEL]),
            dynamicIslandMaterial = DynamicIslandMaterial.fromCode(prefs[Keys.DYNAMIC_ISLAND_MATERIAL]),
            dynamicIslandOffsetX = prefs[Keys.DYNAMIC_ISLAND_OFFSET_X] ?: 0,
            dynamicIslandOffsetY = prefs[Keys.DYNAMIC_ISLAND_OFFSET_Y] ?: Int.MIN_VALUE,
            dynamicIslandScale = (prefs[Keys.DYNAMIC_ISLAND_SCALE] ?: 1.0f).coerceIn(0.8f, 1.25f),
            dynamicIslandNotifDuration = DynamicIslandNotifDuration.fromCode(prefs[Keys.DYNAMIC_ISLAND_NOTIF_DURATION]),
            lockScreenWidgetEnabled = prefs[Keys.LOCK_SCREEN_WIDGET] ?: true,
            lockScreenLyricsEnabled = prefs[Keys.LOCK_SCREEN_LYRICS_ENABLED] ?: true,
            lockScreenStyle = LockScreenStyle.fromCode(prefs[Keys.LOCK_SCREEN_STYLE]),
            hasDismissedPermissionPrompt = prefs[Keys.HAS_DISMISSED_PERMISSION_PROMPT] ?: false,
            activeAppIconKey = prefs[Keys.ACTIVE_APP_ICON_KEY] ?: "default",
            performanceMode = PerformancePresetMode.fromCode(prefs[Keys.PERF_MODE]),
            perfHazeGlass = prefs[Keys.PERF_HAZE_GLASS] ?: true,
            perfGlassRefraction = prefs[Keys.PERF_GLASS_REFRACTION] ?: true,
            perfLyricsBlur = prefs[Keys.PERF_LYRICS_BLUR] ?: true,
            perfAnimatedAlbumArt = prefs[Keys.PERF_ANIMATED_ART] ?: false,
            perfDynamicIslandMorph = prefs[Keys.PERF_ISLAND_MORPH] ?: true,
            perfHighRefreshRate = prefs[Keys.PERF_HIGH_REFRESH] ?: true,
            perfRealtimeSpectrum = prefs[Keys.PERF_REALTIME_SPECTRUM] ?: false,
            perfStudioParticles = prefs[Keys.PERF_STUDIO_PARTICLES] ?: false,
            perfAutomixVisuals = prefs[Keys.PERF_AUTOMIX_VISUALS] ?: true,
            lastBenchmarkFps = prefs[Keys.LAST_BENCHMARK_FPS] ?: 0,
            lastBenchmarkRecommendedMode = prefs[Keys.LAST_BENCHMARK_MODE]?.let { PerformancePresetMode.fromCode(it) },
            profileActivityStatus = ProfileActivityStatus.fromCode(prefs[Keys.PROFILE_ACTIVITY_STATUS]),
            snitchModeEnabled = prefs[Keys.SNITCH_MODE_ENABLED] ?: true,
            stopMusicOnSwipeClose = prefs[Keys.STOP_MUSIC_ON_SWIPE_CLOSE] ?: false,
            isSocialProfilePublic = prefs[Keys.SOCIAL_PROFILE_PUBLIC] ?: true,
            updateNotificationsEnabled = prefs[Keys.UPDATE_NOTIFICATIONS_ENABLED] ?: true,
            streakReminderEnabled = prefs[Keys.STREAK_REMINDER_ENABLED] ?: true,
            hasPromptedPostNotifications = prefs[Keys.HAS_PROMPTED_POST_NOTIFICATIONS] ?: false,
            aiRadioDjEnabled = prefs[Keys.AI_RADIO_DJ_ENABLED] ?: true,
            aiRadioDjVoiceStyle = RadioDjVoiceStyle.fromCode(prefs[Keys.AI_RADIO_DJ_VOICE_STYLE]),
            offlineDownloadQuality = OfflineDownloadQuality.fromCode(prefs[Keys.OFFLINE_DOWNLOAD_QUALITY]),
            offlineStorageQuota = OfflineStorageQuota.fromCode(prefs[Keys.OFFLINE_STORAGE_QUOTA]),
            smartAutoEvictEnabled = prefs[Keys.SMART_AUTO_EVICT_ENABLED] ?: true
        )
    }.flowOn(Dispatchers.Default)

    val shazamHistoryFlow: Flow<List<ShazamHistoryItem>> = context.noctyDataStore.data.map { prefs ->
        val raw = prefs[Keys.SHAZAM_HISTORY_JSON] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<ShazamHistoryItem>>(raw) }.getOrDefault(emptyList())
    }.flowOn(Dispatchers.Default)

    val critterGamificationFlow: Flow<CritterGamificationState> = context.noctyDataStore.data.map { prefs ->
        val today = java.time.LocalDate.now().toString()
        val sameDay = prefs[Keys.DAILY_PLAYS_DATE] == today
        val rawUnlocked = prefs[Keys.UNLOCKED_CRITTERS] ?: setOf("kapibara")
        val opened = prefs[Keys.OPENED_CAPSULES_COUNT] ?: 0
        CritterGamificationState(
            unlockedCritterIds = rawUnlocked + "kapibara",
            activeCritterId = prefs[Keys.ACTIVE_CRITTER_ID] ?: "kapibara",
            vinylCoins = prefs[Keys.VINYL_COINS] ?: 120,
            openedCapsulesCount = opened,
            dailyPlaysCount = if (sameDay) (prefs[Keys.DAILY_PLAYS_COUNT] ?: 0) else 0,
            dailyMissionPlaysClaimed = if (sameDay) (prefs[Keys.DAILY_PLAYS_CLAIMED] ?: false) else false,
            dailyMissionSlipShared = if (sameDay) (prefs[Keys.DAILY_SLIP_SHARED] ?: false) else false,
            lastListeningCoinBucket = prefs[Keys.LAST_COIN_HOUR_BUCKET] ?: 0
        )
    }.flowOn(Dispatchers.Default)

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
    }.flowOn(Dispatchers.Default)

    val recentEntriesFlow: Flow<List<RecentTrackEntry>> = context.noctyDataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENT_ENTRIES_JSON] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<RecentTrackEntry>>(raw) }.getOrDefault(emptyList())
    }.flowOn(Dispatchers.Default)

    val playlistsFlow: Flow<List<UserPlaylist>> = context.noctyDataStore.data.map { prefs ->
        val raw = prefs[Keys.PLAYLISTS_JSON] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<UserPlaylist>>(raw) }.getOrDefault(emptyList())
    }.flowOn(Dispatchers.Default)

    val pendingPlaylistDeletesFlow: Flow<Set<String>> = context.noctyDataStore.data.map { prefs ->
        prefs[Keys.PENDING_PLAYLIST_DELETES] ?: emptySet()
    }

    val localTracksFlow: Flow<List<Track>> = context.noctyDataStore.data.map { prefs ->
        val raw = prefs[Keys.LOCAL_TRACKS_JSON] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<Track>>(raw) }.getOrDefault(emptyList())
    }.flowOn(Dispatchers.Default)

    val spaceCardsFlow: Flow<List<SpaceCardItem>> = context.noctyDataStore.data.map { prefs ->
        val raw = prefs[Keys.SPACE_CARDS_JSON]
        if (raw.isNullOrBlank()) {
            defaultSpaceCards()
        } else {
            runCatching { json.decodeFromString<List<SpaceCardItem>>(raw) }
                .getOrDefault(defaultSpaceCards())
                .ifEmpty { defaultSpaceCards() }
        }
    }.flowOn(Dispatchers.Default)

    val lyricWhispersFlow: Flow<Map<String, String>> = context.noctyDataStore.data.map { prefs ->
        val raw = prefs[Keys.LYRIC_WHISPERS_JSON] ?: return@map emptyMap()
        runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrDefault(emptyMap())
    }.flowOn(Dispatchers.Default)

    val dmThreadsFlow: Flow<List<DmFriendThread>> = context.noctyDataStore.data.map { prefs ->
        val raw = prefs[Keys.DM_THREADS_JSON]
        if (raw.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching { json.decodeFromString<List<DmFriendThread>>(raw) }
                .getOrDefault(emptyList())
                .filterNot { it.friendId in LEGACY_DEMO_DM_IDS }
        }
    }.flowOn(Dispatchers.Default)

    val recentSearchesFlow: Flow<List<String>> = context.noctyDataStore.data.map { prefs ->
        prefs[Keys.RECENT_SEARCHES]
            ?.split("|")
            ?.filter { it.isNotBlank() }
            .orEmpty()
    }.flowOn(Dispatchers.Default)

    val twinServerUrlFlow: Flow<String> = context.noctyDataStore.data.map { prefs ->
        prefs[Keys.TWIN_SERVER_URL]
            ?: "wss://ais-dev-bthyuabtnj4esbhqiyoib5-519239937671.asia-southeast1.run.app/ws/twin"
    }

    val streakMetadataFlow: Flow<PersistedStreakMetadata> = context.noctyDataStore.data.map { prefs ->
        val raw = prefs[Keys.STREAK_METADATA_JSON] ?: return@map PersistedStreakMetadata()
        runCatching { json.decodeFromString<PersistedStreakMetadata>(raw) }
            .getOrDefault(PersistedStreakMetadata())
    }.flowOn(Dispatchers.Default)

    val coupleStreakFlow: Flow<CoupleStreakState> = context.noctyDataStore.data.map { prefs ->
        val raw = prefs[Keys.COUPLE_STREAK_JSON] ?: return@map CoupleStreakState()
        runCatching { json.decodeFromString<CoupleStreakState>(raw) }
            .getOrDefault(CoupleStreakState())
    }.flowOn(Dispatchers.Default)

    val localProfileOverridesFlow: Flow<LocalProfileOverrides> = context.noctyDataStore.data.map { prefs ->
        LocalProfileOverrides(
            displayName = prefs[Keys.DISPLAY_NAME],
            username = prefs[Keys.USERNAME],
            bio = prefs[Keys.BIO],
            moodStatus = prefs[Keys.MOOD_STATUS],
            externalLink = prefs[Keys.EXTERNAL_LINK],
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
                audioQuality = AudioQuality.fromCode(prefs[Keys.AUDIO_QUALITY] ?: AudioQuality.LOSSLESS.code),
                transitionMode = TransitionMode.fromCode(prefs[Keys.TRANSITION_MODE]),
                gaplessPlayback = prefs[Keys.GAPLESS_PLAYBACK] ?: true,
                crossfadeSeconds = prefs[Keys.CROSSFADE_SEC] ?: 3,
                volumeNormalization = prefs[Keys.VOLUME_NORMALIZATION] ?: true,
                defaultPitchLock = prefs[Keys.DEFAULT_PITCH_LOCK] ?: true,
                backgroundKeepAlive = prefs[Keys.BACKGROUND_KEEP_ALIVE] ?: true,
                crittersAnimationEnabled = prefs[Keys.CRITTERS_ANIMATION_ENABLED] ?: true,
                floatingDynamicIslandEnabled = prefs[Keys.DYNAMIC_ISLAND_OVERLAY] ?: false,
                hasUserSetDynamicIsland = userSetIsland,
                dynamicIslandModel = DynamicIslandModel.fromCode(prefs[Keys.DYNAMIC_ISLAND_MODEL]),
                dynamicIslandMaterial = DynamicIslandMaterial.fromCode(prefs[Keys.DYNAMIC_ISLAND_MATERIAL]),
                dynamicIslandOffsetX = prefs[Keys.DYNAMIC_ISLAND_OFFSET_X] ?: 0,
                dynamicIslandOffsetY = prefs[Keys.DYNAMIC_ISLAND_OFFSET_Y] ?: Int.MIN_VALUE,
                dynamicIslandScale = (prefs[Keys.DYNAMIC_ISLAND_SCALE] ?: 1.0f).coerceIn(0.8f, 1.25f),
                dynamicIslandNotifDuration = DynamicIslandNotifDuration.fromCode(prefs[Keys.DYNAMIC_ISLAND_NOTIF_DURATION]),
                lockScreenWidgetEnabled = prefs[Keys.LOCK_SCREEN_WIDGET] ?: true,
                lockScreenLyricsEnabled = prefs[Keys.LOCK_SCREEN_LYRICS_ENABLED] ?: true,
                lockScreenStyle = LockScreenStyle.fromCode(prefs[Keys.LOCK_SCREEN_STYLE]),
                hasDismissedPermissionPrompt = prefs[Keys.HAS_DISMISSED_PERMISSION_PROMPT] ?: false,
                activeAppIconKey = prefs[Keys.ACTIVE_APP_ICON_KEY] ?: "default",
                performanceMode = PerformancePresetMode.fromCode(prefs[Keys.PERF_MODE]),
                perfHazeGlass = prefs[Keys.PERF_HAZE_GLASS] ?: true,
                perfGlassRefraction = prefs[Keys.PERF_GLASS_REFRACTION] ?: true,
                perfLyricsBlur = prefs[Keys.PERF_LYRICS_BLUR] ?: true,
                perfAnimatedAlbumArt = prefs[Keys.PERF_ANIMATED_ART] ?: false,
                perfDynamicIslandMorph = prefs[Keys.PERF_ISLAND_MORPH] ?: true,
                perfHighRefreshRate = prefs[Keys.PERF_HIGH_REFRESH] ?: true,
                perfRealtimeSpectrum = prefs[Keys.PERF_REALTIME_SPECTRUM] ?: false,
                perfStudioParticles = prefs[Keys.PERF_STUDIO_PARTICLES] ?: false,
                perfAutomixVisuals = prefs[Keys.PERF_AUTOMIX_VISUALS] ?: true,
                lastBenchmarkFps = prefs[Keys.LAST_BENCHMARK_FPS] ?: 0,
                lastBenchmarkRecommendedMode = prefs[Keys.LAST_BENCHMARK_MODE]?.let { PerformancePresetMode.fromCode(it) },
                profileActivityStatus = ProfileActivityStatus.fromCode(prefs[Keys.PROFILE_ACTIVITY_STATUS]),
                snitchModeEnabled = prefs[Keys.SNITCH_MODE_ENABLED] ?: true,
                stopMusicOnSwipeClose = prefs[Keys.STOP_MUSIC_ON_SWIPE_CLOSE] ?: false,
                isSocialProfilePublic = prefs[Keys.SOCIAL_PROFILE_PUBLIC] ?: true,
                updateNotificationsEnabled = prefs[Keys.UPDATE_NOTIFICATIONS_ENABLED] ?: true,
                streakReminderEnabled = prefs[Keys.STREAK_REMINDER_ENABLED] ?: true,
                hasPromptedPostNotifications = prefs[Keys.HAS_PROMPTED_POST_NOTIFICATIONS] ?: false,
                aiRadioDjEnabled = prefs[Keys.AI_RADIO_DJ_ENABLED] ?: true,
                aiRadioDjVoiceStyle = RadioDjVoiceStyle.fromCode(prefs[Keys.AI_RADIO_DJ_VOICE_STYLE]),
                offlineDownloadQuality = OfflineDownloadQuality.fromCode(prefs[Keys.OFFLINE_DOWNLOAD_QUALITY]),
                offlineStorageQuota = OfflineStorageQuota.fromCode(prefs[Keys.OFFLINE_STORAGE_QUOTA]),
                smartAutoEvictEnabled = prefs[Keys.SMART_AUTO_EVICT_ENABLED] ?: true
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
            prefs[Keys.TRANSITION_MODE] = updated.transitionMode.code
            prefs[Keys.GAPLESS_PLAYBACK] = updated.gaplessPlayback
            prefs[Keys.CROSSFADE_SEC] = updated.crossfadeSeconds
            prefs[Keys.VOLUME_NORMALIZATION] = updated.volumeNormalization
            prefs[Keys.DEFAULT_PITCH_LOCK] = updated.defaultPitchLock
            prefs[Keys.BACKGROUND_KEEP_ALIVE] = updated.backgroundKeepAlive
            prefs[Keys.CRITTERS_ANIMATION_ENABLED] = updated.crittersAnimationEnabled
            prefs[Keys.DYNAMIC_ISLAND_OVERLAY] = updated.floatingDynamicIslandEnabled
            prefs[Keys.HAS_USER_SET_DYNAMIC_ISLAND] = updated.hasUserSetDynamicIsland
            prefs[Keys.DYNAMIC_ISLAND_MODEL] = updated.dynamicIslandModel.code
            prefs[Keys.DYNAMIC_ISLAND_MATERIAL] = updated.dynamicIslandMaterial.code
            prefs[Keys.DYNAMIC_ISLAND_OFFSET_X] = updated.dynamicIslandOffsetX.coerceIn(-180, 180)
            prefs[Keys.DYNAMIC_ISLAND_OFFSET_Y] = updated.dynamicIslandOffsetY
            prefs[Keys.DYNAMIC_ISLAND_SCALE] = updated.dynamicIslandScale.coerceIn(0.8f, 1.25f)
            prefs[Keys.DYNAMIC_ISLAND_NOTIF_DURATION] = updated.dynamicIslandNotifDuration.code
            prefs[Keys.LOCK_SCREEN_WIDGET] = updated.lockScreenWidgetEnabled
            prefs[Keys.LOCK_SCREEN_LYRICS_ENABLED] = updated.lockScreenLyricsEnabled
            prefs[Keys.LOCK_SCREEN_STYLE] = updated.lockScreenStyle.code
            prefs[Keys.HAS_DISMISSED_PERMISSION_PROMPT] = updated.hasDismissedPermissionPrompt
            prefs[Keys.ACTIVE_APP_ICON_KEY] = updated.activeAppIconKey
            prefs[Keys.PERF_MODE] = updated.performanceMode.code
            prefs[Keys.PERF_HAZE_GLASS] = updated.perfHazeGlass
            prefs[Keys.PERF_GLASS_REFRACTION] = updated.perfGlassRefraction
            prefs[Keys.PERF_LYRICS_BLUR] = updated.perfLyricsBlur
            prefs[Keys.PERF_ANIMATED_ART] = updated.perfAnimatedAlbumArt
            prefs[Keys.PERF_ISLAND_MORPH] = updated.perfDynamicIslandMorph
            prefs[Keys.PERF_HIGH_REFRESH] = updated.perfHighRefreshRate
            prefs[Keys.PERF_REALTIME_SPECTRUM] = updated.perfRealtimeSpectrum
            prefs[Keys.PERF_STUDIO_PARTICLES] = updated.perfStudioParticles
            prefs[Keys.PERF_AUTOMIX_VISUALS] = updated.perfAutomixVisuals
            prefs[Keys.LAST_BENCHMARK_FPS] = updated.lastBenchmarkFps
            if (updated.lastBenchmarkRecommendedMode != null) {
                prefs[Keys.LAST_BENCHMARK_MODE] = updated.lastBenchmarkRecommendedMode.code
            }
            prefs[Keys.PROFILE_ACTIVITY_STATUS] = updated.profileActivityStatus.code
            prefs[Keys.SNITCH_MODE_ENABLED] = updated.snitchModeEnabled
            prefs[Keys.STOP_MUSIC_ON_SWIPE_CLOSE] = updated.stopMusicOnSwipeClose
            prefs[Keys.SOCIAL_PROFILE_PUBLIC] = updated.isSocialProfilePublic
            prefs[Keys.UPDATE_NOTIFICATIONS_ENABLED] = updated.updateNotificationsEnabled
            prefs[Keys.STREAK_REMINDER_ENABLED] = updated.streakReminderEnabled
            prefs[Keys.HAS_PROMPTED_POST_NOTIFICATIONS] = updated.hasPromptedPostNotifications
            prefs[Keys.AI_RADIO_DJ_ENABLED] = updated.aiRadioDjEnabled
            prefs[Keys.AI_RADIO_DJ_VOICE_STYLE] = updated.aiRadioDjVoiceStyle.code
            prefs[Keys.OFFLINE_DOWNLOAD_QUALITY] = updated.offlineDownloadQuality.code
            prefs[Keys.OFFLINE_STORAGE_QUOTA] = updated.offlineStorageQuota.code
            prefs[Keys.SMART_AUTO_EVICT_ENABLED] = updated.smartAutoEvictEnabled
            context.getSharedPreferences(SERVICE_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_STOP_MUSIC_ON_SWIPE_CLOSE, updated.stopMusicOnSwipeClose)
                .putBoolean(KEY_UPDATE_NOTIFICATIONS, updated.updateNotificationsEnabled)
                .putBoolean(KEY_STREAK_REMINDER, updated.streakReminderEnabled)
                .apply()
        }
    }

    suspend fun recordShazamMatch(track: Track) {
        context.noctyDataStore.edit { prefs ->
            val current = prefs[Keys.SHAZAM_HISTORY_JSON]
                ?.let { runCatching { json.decodeFromString<List<ShazamHistoryItem>>(it) }.getOrNull() }
                .orEmpty()
            val entry = ShazamHistoryItem(
                id = "shz_${UUID.randomUUID().toString().take(8)}",
                track = track,
                recognizedAtMs = System.currentTimeMillis()
            )
            val updated = (listOf(entry) + current.filterNot {
                it.track.title.equals(track.title, ignoreCase = true) &&
                    it.track.artist.equals(track.artist, ignoreCase = true)
            }).take(25)
            prefs[Keys.SHAZAM_HISTORY_JSON] = json.encodeToString(updated)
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
        moodStatus: String? = null,
        externalLink: String? = null
    ) {
        context.noctyDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = displayName
            prefs[Keys.USERNAME] = username
            prefs[Keys.BIO] = bio
            if (moodStatus != null) {
                prefs[Keys.MOOD_STATUS] = moodStatus
            }
            if (externalLink != null) {
                prefs[Keys.EXTERNAL_LINK] = externalLink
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

    suspend fun setActiveCritter(critterId: String) {
        context.noctyDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_CRITTER_ID] = critterId
        }
    }

    suspend fun syncCritterAutoUnlocks(dailyStreak: Int) {
        context.noctyDataStore.edit { prefs ->
            val current = prefs[Keys.UNLOCKED_CRITTERS] ?: setOf("kapibara")
            val opened = prefs[Keys.OPENED_CAPSULES_COUNT] ?: 0
            prefs[Keys.UNLOCKED_CRITTERS] = CritterCatalog.checkAutoUnlocks(current, dailyStreak, opened)
        }
    }

    suspend fun recordDailyPlayMission(dailyStreak: Int): Int {
        var bonusAwarded = 0
        context.noctyDataStore.edit { prefs ->
            val today = java.time.LocalDate.now().toString()
            val sameDay = prefs[Keys.DAILY_PLAYS_DATE] == today
            val plays = (if (sameDay) (prefs[Keys.DAILY_PLAYS_COUNT] ?: 0) else 0) + 1
            var claimed = if (sameDay) (prefs[Keys.DAILY_PLAYS_CLAIMED] ?: false) else false
            prefs[Keys.DAILY_PLAYS_DATE] = today
            prefs[Keys.DAILY_PLAYS_COUNT] = plays
            if (!sameDay) {
                prefs[Keys.DAILY_SLIP_SHARED] = false
            }
            if (plays >= 5 && !claimed) {
                claimed = true
                bonusAwarded = 40
                prefs[Keys.VINYL_COINS] = (prefs[Keys.VINYL_COINS] ?: 120) + bonusAwarded
            }
            prefs[Keys.DAILY_PLAYS_CLAIMED] = claimed
            val currentUnlocked = prefs[Keys.UNLOCKED_CRITTERS] ?: setOf("kapibara")
            val opened = prefs[Keys.OPENED_CAPSULES_COUNT] ?: 0
            prefs[Keys.UNLOCKED_CRITTERS] = CritterCatalog.checkAutoUnlocks(currentUnlocked, dailyStreak, opened)
        }
        return bonusAwarded
    }

    suspend fun markDailySlipShared(): Int {
        var bonusAwarded = 0
        context.noctyDataStore.edit { prefs ->
            val today = java.time.LocalDate.now().toString()
            val sameDay = prefs[Keys.DAILY_PLAYS_DATE] == today
            val alreadyShared = sameDay && (prefs[Keys.DAILY_SLIP_SHARED] ?: false)
            prefs[Keys.DAILY_PLAYS_DATE] = today
            if (!alreadyShared) {
                bonusAwarded = 35
                prefs[Keys.DAILY_SLIP_SHARED] = true
                prefs[Keys.VINYL_COINS] = (prefs[Keys.VINYL_COINS] ?: 120) + bonusAwarded
            }
        }
        return bonusAwarded
    }

    suspend fun openVinylCapsule(dailyStreak: Int): Triple<com.example.data.model.CritterDefinition, Boolean, List<String>>? {
        var outcome: Triple<com.example.data.model.CritterDefinition, Boolean, List<String>>? = null
        context.noctyDataStore.edit { prefs ->
            val coins = prefs[Keys.VINYL_COINS] ?: 120
            if (coins < CritterCatalog.CAPSULE_COST_COINS) return@edit
            val currentUnlocked = (prefs[Keys.UNLOCKED_CRITTERS] ?: setOf("kapibara")).toMutableSet()
            val rolled = CritterCatalog.rollBotanicalCapsule(currentUnlocked)
            val isDuplicate = rolled.id in currentUnlocked
            val nextOpened = (prefs[Keys.OPENED_CAPSULES_COUNT] ?: 0) + 1
            var nextCoins = coins - CritterCatalog.CAPSULE_COST_COINS
            if (isDuplicate) {
                nextCoins += 35
            } else {
                currentUnlocked.add(rolled.id)
            }
            val withSecrets = CritterCatalog.checkAutoUnlocks(currentUnlocked, dailyStreak, nextOpened)
            val newlyUnlockedSecrets = (withSecrets - currentUnlocked).toList()
            prefs[Keys.VINYL_COINS] = nextCoins
            prefs[Keys.OPENED_CAPSULES_COUNT] = nextOpened
            prefs[Keys.UNLOCKED_CRITTERS] = withSecrets
            outcome = Triple(rolled, isDuplicate, newlyUnlockedSecrets)
        }
        return outcome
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

    suspend fun createPlaylist(
        name: String,
        initialTrack: Track? = null,
        pendingSync: Boolean = false,
        ownerUserId: String? = null
    ): UserPlaylist = createPlaylistWithTracks(
        name = name,
        tracks = listOfNotNull(initialTrack),
        pendingSync = pendingSync,
        ownerUserId = ownerUserId
    )

    suspend fun createPlaylistWithTracks(
        name: String,
        tracks: List<Track>,
        pendingSync: Boolean = false,
        ownerUserId: String? = null
    ): UserPlaylist {
        val now = System.currentTimeMillis()
        val deduped = tracks.distinctBy { it.id }
        val playlist = UserPlaylist(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "Midnight Mix" },
            tracks = deduped,
            createdAtMs = now,
            coverUrl = deduped.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl,
            updatedAtMs = now,
            pendingSync = pendingSync,
            ownerUserId = ownerUserId
        )
        context.noctyDataStore.edit { prefs ->
            val existing = prefs[Keys.PLAYLISTS_JSON]
                ?.let { runCatching { json.decodeFromString<List<UserPlaylist>>(it) }.getOrNull() }
                .orEmpty()
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(listOf(playlist) + existing)
        }
        return playlist
    }

    suspend fun renamePlaylist(
        playlistId: String,
        newName: String,
        pendingSync: Boolean = false,
        ownerUserId: String? = null
    ): UserPlaylist? {
        val cleanName = newName.trim()
        if (cleanName.isBlank()) return null
        val now = System.currentTimeMillis()
        var updatedTarget: UserPlaylist? = null
        context.noctyDataStore.edit { prefs ->
            val existing = prefs[Keys.PLAYLISTS_JSON]
                ?.let { runCatching { json.decodeFromString<List<UserPlaylist>>(it) }.getOrNull() }
                .orEmpty()
            val updated = existing.map { pl ->
                if (pl.id == playlistId) {
                    pl.copy(
                        name = cleanName,
                        updatedAtMs = now,
                        pendingSync = pendingSync || pl.pendingSync,
                        ownerUserId = ownerUserId ?: pl.ownerUserId
                    ).also { updatedTarget = it }
                } else pl
            }
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(updated)
        }
        return updatedTarget
    }

    suspend fun deletePlaylist(
        playlistId: String,
        queueCloudDelete: Boolean = false
    ): Boolean {
        var removed = false
        context.noctyDataStore.edit { prefs ->
            val existing = prefs[Keys.PLAYLISTS_JSON]
                ?.let { runCatching { json.decodeFromString<List<UserPlaylist>>(it) }.getOrNull() }
                .orEmpty()
            val filtered = existing.filterNot { it.id == playlistId }
            removed = filtered.size != existing.size
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(filtered)
            if (queueCloudDelete) {
                val pending = (prefs[Keys.PENDING_PLAYLIST_DELETES] ?: emptySet()).toMutableSet()
                pending.add(playlistId)
                prefs[Keys.PENDING_PLAYLIST_DELETES] = pending
            }
        }
        return removed
    }

    data class SyncedPlaylistUpsertResult(
        val playlist: UserPlaylist,
        val addedTracksCount: Int
    )

    suspend fun upsertSyncedPlaylist(
        sourcePlaylistId: String,
        sourcePlatform: String,
        name: String,
        incomingTracks: List<Track>,
        coverUrl: String? = null,
        sourceUrl: String? = null,
        keepSynced: Boolean = true,
        existingPlaylistId: String? = null,
        pendingSync: Boolean = false,
        ownerUserId: String? = null
    ): SyncedPlaylistUpsertResult {
        var resultPlaylist: UserPlaylist? = null
        var addedCount = 0
        val now = System.currentTimeMillis()
        context.noctyDataStore.edit { prefs ->
            val existing = prefs[Keys.PLAYLISTS_JSON]
                ?.let { runCatching { json.decodeFromString<List<UserPlaylist>>(it) }.getOrNull() }
                .orEmpty()

            val matchIdx = existing.indexOfFirst { pl ->
                (existingPlaylistId != null && pl.id == existingPlaylistId) ||
                    (pl.sourcePlaylistId == sourcePlaylistId && pl.sourcePlatform == sourcePlatform)
            }

            if (matchIdx >= 0) {
                val current = existing[matchIdx]
                val seenIds = current.tracks.map { it.id }.toMutableSet()
                val seenVids = current.tracks.mapNotNull { it.videoId?.takeIf(String::isNotBlank) }.toMutableSet()
                val seenKeys = current.tracks.map { com.example.data.remote.RadioTextNormalizer.normalizedTrackKey(it) }.toMutableSet()

                val newOnly = mutableListOf<Track>()
                for (tr in incomingTracks) {
                    val key = com.example.data.remote.RadioTextNormalizer.normalizedTrackKey(tr)
                    val vid = tr.videoId?.takeIf { it.isNotBlank() }
                    if (tr.id in seenIds) continue
                    if (vid != null && vid in seenVids) continue
                    if (key in seenKeys) continue
                    seenIds += tr.id
                    if (vid != null) seenVids += vid
                    seenKeys += key
                    newOnly += tr
                }
                addedCount = newOnly.size
                val mergedTracks = current.tracks + newOnly
                val updated = current.copy(
                    name = name.trim().ifBlank { current.name },
                    tracks = mergedTracks,
                    coverUrl = coverUrl ?: current.coverUrl ?: mergedTracks.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl,
                    sourcePlaylistId = sourcePlaylistId,
                    sourcePlatform = sourcePlatform,
                    sourceUrl = sourceUrl ?: current.sourceUrl,
                    keepSynced = keepSynced,
                    lastSyncedAtMs = now,
                    updatedAtMs = now,
                    pendingSync = pendingSync || current.pendingSync,
                    ownerUserId = ownerUserId ?: current.ownerUserId
                )
                resultPlaylist = updated
                val mutableList = existing.toMutableList()
                mutableList[matchIdx] = updated
                prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(mutableList)
            } else {
                val seenKeys = mutableSetOf<String>()
                val seenVids = mutableSetOf<String>()
                val dedupedIncoming = incomingTracks.filter { tr ->
                    val key = com.example.data.remote.RadioTextNormalizer.normalizedTrackKey(tr)
                    val vid = tr.videoId?.takeIf { it.isNotBlank() }
                    val ok = key !in seenKeys && (vid == null || vid !in seenVids)
                    if (ok) {
                        seenKeys += key
                        if (vid != null) seenVids += vid
                    }
                    ok
                }.distinctBy { it.id }

                addedCount = dedupedIncoming.size
                val created = UserPlaylist(
                    id = UUID.randomUUID().toString(),
                    name = name.trim().ifBlank { "Synced Playlist" },
                    tracks = dedupedIncoming,
                    createdAtMs = now,
                    coverUrl = coverUrl ?: dedupedIncoming.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl,
                    sourcePlaylistId = sourcePlaylistId,
                    sourcePlatform = sourcePlatform,
                    sourceUrl = sourceUrl,
                    keepSynced = keepSynced,
                    lastSyncedAtMs = now,
                    updatedAtMs = now,
                    pendingSync = pendingSync,
                    ownerUserId = ownerUserId
                )
                resultPlaylist = created
                prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(listOf(created) + existing)
            }
        }
        return SyncedPlaylistUpsertResult(
            playlist = resultPlaylist ?: UserPlaylist(
                id = UUID.randomUUID().toString(),
                name = name,
                tracks = incomingTracks,
                sourcePlaylistId = sourcePlaylistId,
                sourcePlatform = sourcePlatform,
                sourceUrl = sourceUrl,
                keepSynced = keepSynced,
                lastSyncedAtMs = now,
                updatedAtMs = now,
                pendingSync = pendingSync,
                ownerUserId = ownerUserId
            ),
            addedTracksCount = addedCount
        )
    }

    suspend fun setPlaylistKeepSynced(playlistId: String, keepSynced: Boolean): UserPlaylist? {
        var updatedTarget: UserPlaylist? = null
        context.noctyDataStore.edit { prefs ->
            val existing = prefs[Keys.PLAYLISTS_JSON]
                ?.let { runCatching { json.decodeFromString<List<UserPlaylist>>(it) }.getOrNull() }
                .orEmpty()
            val updated = existing.map { pl ->
                if (pl.id == playlistId) {
                    pl.copy(keepSynced = keepSynced).also { updatedTarget = it }
                } else pl
            }
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(updated)
        }
        return updatedTarget
    }

    suspend fun addTrackToPlaylist(
        playlistId: String,
        track: Track,
        pendingSync: Boolean = false,
        ownerUserId: String? = null
    ): UserPlaylist? {
        val now = System.currentTimeMillis()
        var updatedTarget: UserPlaylist? = null
        context.noctyDataStore.edit { prefs ->
            val existing = prefs[Keys.PLAYLISTS_JSON]
                ?.let { runCatching { json.decodeFromString<List<UserPlaylist>>(it) }.getOrNull() }
                .orEmpty()
            val incomingKey = com.example.data.remote.RadioTextNormalizer.normalizedTrackKey(track)
            val updated = existing.map { pl ->
                val alreadyExists = pl.tracks.any {
                    it.id == track.id ||
                        (!track.videoId.isNullOrBlank() && it.videoId == track.videoId) ||
                        com.example.data.remote.RadioTextNormalizer.normalizedTrackKey(it) == incomingKey
                }
                if (pl.id == playlistId && !alreadyExists) {
                    val nextTracks = pl.tracks + track
                    pl.copy(
                        tracks = nextTracks,
                        coverUrl = pl.coverUrl ?: track.coverUrl,
                        updatedAtMs = now,
                        pendingSync = pendingSync || pl.pendingSync,
                        ownerUserId = ownerUserId ?: pl.ownerUserId
                    ).also { updatedTarget = it }
                } else pl
            }
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(updated)
        }
        return updatedTarget
    }

    suspend fun removeTrackFromPlaylist(
        playlistId: String,
        trackId: String,
        pendingSync: Boolean = false,
        ownerUserId: String? = null
    ): UserPlaylist? {
        val now = System.currentTimeMillis()
        var updatedTarget: UserPlaylist? = null
        context.noctyDataStore.edit { prefs ->
            val existing = prefs[Keys.PLAYLISTS_JSON]
                ?.let { runCatching { json.decodeFromString<List<UserPlaylist>>(it) }.getOrNull() }
                .orEmpty()
            val updated = existing.map { pl ->
                if (pl.id == playlistId) {
                    val nextTracks = pl.tracks.filterNot { it.id == trackId }
                    if (nextTracks.size != pl.tracks.size) {
                        val nextCover = if (pl.coverUrl != null && pl.tracks.firstOrNull()?.id == trackId && pl.coverUrl == pl.tracks.firstOrNull()?.coverUrl) {
                            nextTracks.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl
                        } else {
                            pl.coverUrl ?: nextTracks.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl
                        }
                        pl.copy(
                            tracks = nextTracks,
                            coverUrl = nextCover,
                            updatedAtMs = now,
                            pendingSync = pendingSync || pl.pendingSync,
                            ownerUserId = ownerUserId ?: pl.ownerUserId
                        ).also { updatedTarget = it }
                    } else pl
                } else pl
            }
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(updated)
        }
        return updatedTarget
    }

    suspend fun markPlaylistSynced(
        localPlaylistId: String,
        cloudPlaylistId: String = localPlaylistId,
        ownerUserId: String? = null
    ): UserPlaylist? {
        var updatedTarget: UserPlaylist? = null
        context.noctyDataStore.edit { prefs ->
            val existing = prefs[Keys.PLAYLISTS_JSON]
                ?.let { runCatching { json.decodeFromString<List<UserPlaylist>>(it) }.getOrNull() }
                .orEmpty()
            val updated = existing.map { pl ->
                if (pl.id == localPlaylistId || pl.id == cloudPlaylistId) {
                    pl.copy(
                        id = cloudPlaylistId,
                        pendingSync = false,
                        ownerUserId = ownerUserId ?: pl.ownerUserId
                    ).also { updatedTarget = it }
                } else pl
            }.distinctBy { it.id }
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(updated)
        }
        return updatedTarget
    }

    suspend fun getPlaylistsSnapshot(): List<UserPlaylist> {
        val raw = context.noctyDataStore.data.first()[Keys.PLAYLISTS_JSON] ?: return emptyList()
        return runCatching { json.decodeFromString<List<UserPlaylist>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun replacePlaylists(playlists: List<UserPlaylist>) {
        context.noctyDataStore.edit { prefs ->
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(playlists.distinctBy { it.id })
        }
    }

    suspend fun getPendingPlaylistDeletes(): Set<String> {
        return context.noctyDataStore.data.first()[Keys.PENDING_PLAYLIST_DELETES] ?: emptySet()
    }

    suspend fun removePendingPlaylistDelete(playlistId: String) {
        context.noctyDataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_PLAYLIST_DELETES] ?: emptySet()
            if (playlistId in current) {
                prefs[Keys.PENDING_PLAYLIST_DELETES] = current - playlistId
            }
        }
    }

    suspend fun hasMigratedPlaylistsForUser(userId: String): Boolean {
        val migrated = context.noctyDataStore.data.first()[Keys.MIGRATED_PLAYLISTS_USER_IDS] ?: emptySet()
        return userId in migrated
    }

    suspend fun markPlaylistsMigratedForUser(userId: String) {
        context.noctyDataStore.edit { prefs ->
            val current = prefs[Keys.MIGRATED_PLAYLISTS_USER_IDS] ?: emptySet()
            prefs[Keys.MIGRATED_PLAYLISTS_USER_IDS] = current + userId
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
            val next = current + minutes
            prefs[Keys.LISTENING_MINUTES] = next
            val nextBucket = next / 60
            val prevBucket = prefs[Keys.LAST_COIN_HOUR_BUCKET] ?: (current / 60)
            if (nextBucket > prevBucket) {
                val earned = (nextBucket - prevBucket) * 50
                prefs[Keys.VINYL_COINS] = (prefs[Keys.VINYL_COINS] ?: 120) + earned
                prefs[Keys.LAST_COIN_HOUR_BUCKET] = nextBucket
            }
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

    suspend fun saveDmThreads(threads: List<DmFriendThread>) {
        context.noctyDataStore.edit { prefs ->
            prefs[Keys.DM_THREADS_JSON] = json.encodeToString(threads)
        }
    }

    suspend fun postSnitchDmMessage(
        text: String,
        targetHandle: String,
        attachedTrack: Track? = null
    ) {
        context.noctyDataStore.edit { prefs ->
            val raw = prefs[Keys.DM_THREADS_JSON]
            val current = if (raw.isNullOrBlank()) {
                emptyList()
            } else {
                runCatching { json.decodeFromString<List<DmFriendThread>>(raw) }
                    .getOrDefault(emptyList())
                    .filterNot { it.friendId in LEGACY_DEMO_DM_IDS }
            }
            val targetThread = current.firstOrNull() ?: return@edit
            val snitchMsg = DmMessage(
                id = "snitch_${UUID.randomUUID().toString().take(8)}",
                senderIsMe = false,
                text = text,
                timestampMs = System.currentTimeMillis(),
                attachedTrack = attachedTrack,
                isSnitchBot = true,
                snitchTargetHandle = targetHandle
            )
            val updated = current.map { t ->
                if (t.friendId == targetThread.friendId) {
                    t.copy(
                        messages = (t.messages + snitchMsg).takeLast(50),
                        unreadCount = t.unreadCount + 1
                    )
                } else t
            }
            prefs[Keys.DM_THREADS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun updateStreakMetadata(
        transform: (PersistedStreakMetadata) -> PersistedStreakMetadata
    ): PersistedStreakMetadata {
        var result = PersistedStreakMetadata()
        context.noctyDataStore.edit { prefs ->
            val current = prefs[Keys.STREAK_METADATA_JSON]
                ?.let { runCatching { json.decodeFromString<PersistedStreakMetadata>(it) }.getOrNull() }
                ?: PersistedStreakMetadata()
            result = transform(current)
            prefs[Keys.STREAK_METADATA_JSON] = json.encodeToString(result)
        }
        return result
    }

    suspend fun updateCoupleStreak(
        transform: (CoupleStreakState) -> CoupleStreakState
    ): CoupleStreakState {
        var result = CoupleStreakState()
        context.noctyDataStore.edit { prefs ->
            val current = prefs[Keys.COUPLE_STREAK_JSON]
                ?.let { runCatching { json.decodeFromString<CoupleStreakState>(it) }.getOrNull() }
                ?: CoupleStreakState()
            result = transform(current)
            prefs[Keys.COUPLE_STREAK_JSON] = json.encodeToString(result)
        }
        return result
    }

    private val LEGACY_DEMO_DM_IDS = setOf("friend_nara", "friend_kael", "friend_raka")


    companion object {
        const val SERVICE_PREFS_NAME = "nocty_service_prefs"
        const val KEY_STOP_MUSIC_ON_SWIPE_CLOSE = "stop_music_on_swipe_close"
        const val KEY_UPDATE_NOTIFICATIONS = "update_notifications_enabled"
        const val KEY_STREAK_REMINDER = "streak_reminder_enabled"
        const val KEY_LAST_PLAY_DATE = "last_play_date"
        const val KEY_LAST_STREAK_REMINDER_DATE = "last_streak_reminder_date"
    }
}

data class LocalProfileOverrides(
    val displayName: String? = null,
    val username: String? = null,
    val bio: String? = null,
    val moodStatus: String? = null,
    val externalLink: String? = null,
    val localAvatarUri: String? = null,
    val moodTags: List<String>? = null,
    val avatarStickers: List<String>? = null,
    val listeningMinutes: Int? = null
)
