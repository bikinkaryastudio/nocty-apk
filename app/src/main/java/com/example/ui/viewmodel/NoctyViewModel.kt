package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.player.NoctyDynamicIslandOverlayService
import com.example.data.local.DownloadEntity
import com.example.data.local.LocalAudioScanner
import com.example.data.local.NoctyDatabase
import com.example.data.local.NoctyEncryptedSessionStore
import com.example.data.local.NoctyLocalLibraryRepository
import com.example.data.local.NoctySocialStore
import com.example.data.local.PlayEventEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.StreakEngine
import com.example.data.model.ArtistProfileData
import com.example.data.model.AudioQuality
import com.example.data.model.AuthState
import com.example.data.model.BlendPlaylistPreview
import com.example.data.model.ConnectedMusicService
import com.example.data.model.CoupleStreakState
import com.example.data.model.CritterDefinition
import com.example.data.model.CritterGamificationState
import com.example.data.model.NoctyStreakState
import com.example.data.model.CuratedMoodChannel
import com.example.data.model.DmFriendThread
import com.example.data.model.DmMessage
import com.example.data.model.EqPreset
import com.example.data.model.InAppNotificationItem
import com.example.data.model.LibraryFilter
import com.example.data.model.LyricLine
import android.app.ActivityManager
import android.content.Context
import android.media.AudioManager
import com.example.data.model.DynamicIslandRoastReaction
import com.example.data.model.ManualMoodOverride
import com.example.data.model.NoctyNotificationType
import com.example.data.model.NoctyRepeatMode
import com.example.data.model.NoctySettingsState
import com.example.data.model.NoctyTab
import com.example.data.model.PerformancePresetMode
import com.example.data.model.PlaylistImportProgress
import com.example.data.model.ProfileActivityStatus
import com.example.data.model.RadarFrequencyMatch
import com.example.data.model.RadioDjBroadcastState
import com.example.data.model.RadioDjRoastCard
import com.example.data.model.RadioDjVoiceStyle
import com.example.data.model.RecapSummary
import com.example.data.model.RecentTrackEntry
import com.example.data.model.RoastTriggerType
import com.example.data.model.ServiceConnectionState
import com.example.data.model.ServicePlaylist
import com.example.data.model.SettingsCategory
import com.example.data.model.ShazamHistoryItem
import com.example.data.model.SmartMoodContextState
import com.example.data.model.SocialFeedItem
import com.example.data.model.SocialUserProfile
import com.example.data.model.SpaceCardItem
import com.example.data.model.SpaceCardType
import com.example.data.model.Track
import com.example.data.model.TrackDownloadStatus
import com.example.data.model.TransitionMode
import com.example.data.model.TwinPresenceStatus
import com.example.data.model.TwinRoomUiState
import com.example.data.model.UnmatchedSyncTrack
import com.example.data.model.UserPlaylist
import com.example.data.model.UserProfile
import com.example.data.remote.LiveCatalogRepository
import com.example.data.remote.MoodRadioEngine
import com.example.data.remote.MusicCatalogApi
import com.example.data.remote.MusicPlaylistImporter
import com.example.data.remote.NoctyRadioDjClient
import com.example.data.remote.NoctyRepository
import com.example.data.remote.PlaybackHistorySyncRepository
import com.example.data.remote.RadioSessionContextStore
import com.example.data.remote.SpotifyImportManager
import com.example.data.remote.SupabasePlaylistSyncRepository
import com.example.data.remote.SupabaseTwinAndDmRepository
import com.example.data.remote.TwinWebSocketClient
import com.example.data.remote.YtMusicOAuthManager
import com.example.i18n.NoctyLanguage
import com.example.ui.screens.PlaylistExportHelper
import com.example.player.AmbientLayerState
import com.example.player.AmbientLayerType
import com.example.player.AmbientSoundscapeEngine
import com.example.player.NoctyIncomingNotification
import com.example.player.NoctyIslandConfig
import com.example.player.NoctyOverlayStateBridge
import com.example.player.NoctyPlaybackService
import com.example.player.NoctyPlayerManager
import com.example.player.NoctyRadioDjMixer
import com.example.player.PlaybackUiState
import com.example.player.SmartContextMoodDetector
import com.example.system.AppUpdateChecker
import com.example.system.AppUpdateInfo
import com.example.system.ApkInstallUiState
import com.example.system.DeviceCapabilityDetector
import com.example.system.DeviceIslandInfo
import com.example.system.InAppApkInstaller
import com.example.system.NoctyAppIconCatalog
import com.example.system.NoctyNotificationActionReceiver
import com.example.system.NoctySystemNotificationManager
import com.example.system.NoctyUpdateChecker
import com.example.ui.theme.NoctyThemeMode
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.serialization.json.Json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class NoctyViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val RADIO_MIN_SONGS_INTERVAL = 2
        const val RADIO_MAX_SONGS_INTERVAL = 3
    }

    private val preferencesRepository = PreferencesRepository(application)
    private val localDatabase = NoctyDatabase.getInstance(application)
    private val localLibraryRepository = NoctyLocalLibraryRepository(localDatabase)
    private val playbackHistorySyncRepository = PlaybackHistorySyncRepository(application, localLibraryRepository)
    private val playlistSyncRepository = SupabasePlaylistSyncRepository(
        context = application,
        preferencesRepository = preferencesRepository,
        localLibraryRepository = localLibraryRepository
    )
    private val catalogApi = MusicCatalogApi()
    private val liveCatalogRepository = LiveCatalogRepository(application, catalogApi)
    private val repository = NoctyRepository(
        preferencesRepository = preferencesRepository,
        localLibraryRepository = localLibraryRepository,
        playbackHistorySyncRepository = playbackHistorySyncRepository,
        musicCatalogApi = catalogApi,
        liveCatalogRepository = liveCatalogRepository
    )
    private val playerManager = NoctyPlayerManager.getInstance(
        context = application,
        musicCatalogApi = repository.musicCatalogApi,
        localLibraryRepository = localLibraryRepository
    )
    private val encryptedSessionStore = NoctyEncryptedSessionStore(application)
    private val spotifyImportManager = SpotifyImportManager(encryptedSessionStore)
    private val ytMusicOAuthManager = YtMusicOAuthManager()
    private val playlistImporter = MusicPlaylistImporter(repository.musicCatalogApi)
    private val radioSessionStore = RadioSessionContextStore(application)
    private val moodRadioEngine = MoodRadioEngine(repository.musicCatalogApi, radioSessionStore)
    private val smartMoodDetector = SmartContextMoodDetector(application)
    private val ambientEngine = AmbientSoundscapeEngine()
    private val supabaseTwinAndDmRepo = SupabaseTwinAndDmRepository()
    private val twinClient = TwinWebSocketClient(supabaseTwinAndDmRepo)
    private val socialStore = NoctySocialStore(application)
    private val socialJson = Json { ignoreUnknownKeys = true }
    private val radioDjClient = NoctyRadioDjClient(application)
    private val radioDjMixer = NoctyRadioDjMixer(application)

    val settings: StateFlow<NoctySettingsState> = preferencesRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, NoctySettingsState())

    val critterState: StateFlow<CritterGamificationState> = preferencesRepository.critterGamificationFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CritterGamificationState())

    private val _streakState = MutableStateFlow(NoctyStreakState())
    val streakState: StateFlow<NoctyStreakState> = _streakState.asStateFlow()

    private val _coupleStreakState = MutableStateFlow(CoupleStreakState())
    val coupleStreakState: StateFlow<CoupleStreakState> = _coupleStreakState.asStateFlow()

    private var lastSyncedStreakToCloud: Int? = null

    private val _capsuleOutcome = MutableStateFlow<Triple<CritterDefinition, Boolean, List<String>>?>(null)
    val capsuleOutcome: StateFlow<Triple<CritterDefinition, Boolean, List<String>>?> = _capsuleOutcome.asStateFlow()

    val twinServerUrl: StateFlow<String> = preferencesRepository.twinServerUrlFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            "wss://ais-dev-bthyuabtnj4esbhqiyoib5-519239937671.asia-southeast1.run.app/ws/twin"
        )

    private val _authState = MutableStateFlow<AuthState>(AuthState.Splash)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _selectedTab = MutableStateFlow(NoctyTab.HOME)
    val selectedTab: StateFlow<NoctyTab> = _selectedTab.asStateFlow()

    private val _isSearchOpen = MutableStateFlow(false)
    val isSearchOpen: StateFlow<Boolean> = _isSearchOpen.asStateFlow()

    private val _isNowPlayingOpen = MutableStateFlow(false)
    val isNowPlayingOpen: StateFlow<Boolean> = _isNowPlayingOpen.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    // Home feed states
    private val _homeLoading = MutableStateFlow(false)
    val homeLoading: StateFlow<Boolean> = _homeLoading.asStateFlow()

    private val _homeRefreshing = MutableStateFlow(false)
    val homeRefreshing: StateFlow<Boolean> = _homeRefreshing.asStateFlow()

    private val _indonesiaHits = MutableStateFlow<List<Track>>(emptyList())
    val indonesiaHits: StateFlow<List<Track>> = _indonesiaHits.asStateFlow()

    private val _globalTop50 = MutableStateFlow<List<Track>>(emptyList())
    val globalTop50: StateFlow<List<Track>> = _globalTop50.asStateFlow()

    private val _picksForYou = MutableStateFlow<List<Track>>(emptyList())
    val picksForYou: StateFlow<List<Track>> = _picksForYou.asStateFlow()

    private val _viralIndonesia = MutableStateFlow<List<Track>>(emptyList())
    val viralIndonesia: StateFlow<List<Track>> = _viralIndonesia.asStateFlow()

    private val _newReleases = MutableStateFlow<List<Track>>(emptyList())
    val newReleases: StateFlow<List<Track>> = _newReleases.asStateFlow()

    // Spontaneous Taste Roast states (Radio DJ & Dynamic Island 4s reaction)
    private val _radioDjRoast = MutableStateFlow<RadioDjRoastCard?>(null)
    val radioDjRoast: StateFlow<RadioDjRoastCard?> = _radioDjRoast.asStateFlow()

    private val _radioDjBroadcastState = MutableStateFlow(
        RadioDjBroadcastState(
            workerCallsUsedToday = 0,
            workerCallsLimitPerDay = NoctyRadioDjClient.DAILY_WORKER_LIMIT
        )
    )
    val radioDjBroadcastState: StateFlow<RadioDjBroadcastState> = _radioDjBroadcastState.asStateFlow()

    private val _islandRoastReaction = MutableStateFlow<DynamicIslandRoastReaction?>(null)
    val islandRoastReaction: StateFlow<DynamicIslandRoastReaction?> = _islandRoastReaction.asStateFlow()

    val curatedChannels: List<CuratedMoodChannel> = repository.musicCatalogApi.curatedChannels

    private val _selectedChannelId = MutableStateFlow<String?>(null)
    val selectedChannelId: StateFlow<String?> = _selectedChannelId.asStateFlow()

    private val _channelTracks = MutableStateFlow<List<Track>>(emptyList())
    val channelTracks: StateFlow<List<Track>> = _channelTracks.asStateFlow()

    // Library states
    private val _libraryFilter = MutableStateFlow(LibraryFilter.ALL)
    val libraryFilter: StateFlow<LibraryFilter> = _libraryFilter.asStateFlow()

    val userPlaylists: StateFlow<List<UserPlaylist>> = preferencesRepository.playlistsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val isSyncingPlaylists: StateFlow<Boolean> = playlistSyncRepository.isSyncing
    val isPlaylistCloudOnline: StateFlow<Boolean> = playlistSyncRepository.isOnline
    val pendingPlaylistSyncCount: StateFlow<Int> = combine(
        userPlaylists,
        preferencesRepository.pendingPlaylistDeletesFlow
    ) { playlists, pendingDeletes ->
        playlists.count { it.pendingSync } + pendingDeletes.size
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private var lastPlaylistSyncAtMs: Long = 0L

    val localAudioTracks: StateFlow<List<Track>> = preferencesRepository.localTracksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _scanningLocalAudio = MutableStateFlow(false)
    val scanningLocalAudio: StateFlow<Boolean> = _scanningLocalAudio.asStateFlow()

    // Search states
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Track>>(emptyList())
    val searchResults: StateFlow<List<Track>> = _searchResults.asStateFlow()

    private val _searchLoading = MutableStateFlow(false)
    val searchLoading: StateFlow<Boolean> = _searchLoading.asStateFlow()

    val recentSearches: StateFlow<List<String>> = preferencesRepository.recentSearchesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteTracks: StateFlow<List<Track>> = preferencesRepository.favoriteTracksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentEntries: StateFlow<List<RecentTrackEntry>> = preferencesRepository.recentEntriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val spaceCards: StateFlow<List<SpaceCardItem>> = preferencesRepository.spaceCardsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val lyricWhispers: StateFlow<Map<String, String>> = preferencesRepository.lyricWhispersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val downloadsState: StateFlow<Map<String, DownloadEntity>> = localLibraryRepository.downloadedStatusFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val playHistoryEvents: StateFlow<List<PlayEventEntity>> = localLibraryRepository.recentPlayEventsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playbackState: StateFlow<PlaybackUiState> = playerManager.state
    val moodContextState: StateFlow<SmartMoodContextState> = smartMoodDetector.state
    val ambientLayers: StateFlow<List<AmbientLayerState>> = ambientEngine.layers
    val incomingIslandNotification: StateFlow<NoctyIncomingNotification?> =
        NoctyOverlayStateBridge.incomingNotification

    // Lyrics states (LRCLIB)
    private val _lyrics = MutableStateFlow<List<LyricLine>>(emptyList())
    val lyrics: StateFlow<List<LyricLine>> = _lyrics.asStateFlow()

    private val _lyricsLoading = MutableStateFlow(false)
    val lyricsLoading: StateFlow<Boolean> = _lyricsLoading.asStateFlow()

    private val _lyricOffsetMs = MutableStateFlow(0L)
    val lyricOffsetMs: StateFlow<Long> = _lyricOffsetMs.asStateFlow()

    // Artist profile modal state
    private val _artistProfile = MutableStateFlow<ArtistProfileData?>(null)
    val artistProfile: StateFlow<ArtistProfileData?> = _artistProfile.asStateFlow()

    // App Shortcut deep link route ("studio", "recap", "latest_playlist")
    private val _pendingShortcutRoute = MutableStateFlow<String?>(null)
    val pendingShortcutRoute: StateFlow<String?> = _pendingShortcutRoute.asStateFlow()

    fun consumeShortcutRoute() {
        _pendingShortcutRoute.value = null
    }

    private val _artistLoading = MutableStateFlow(false)
    val artistLoading: StateFlow<Boolean> = _artistLoading.asStateFlow()

    // Cache stats, device capability & update checker
    private val _cacheSizeMb = MutableStateFlow(0.0)
    val cacheSizeMb: StateFlow<Double> = _cacheSizeMb.asStateFlow()

    val deviceIslandInfo: DeviceIslandInfo by lazy { DeviceCapabilityDetector.detect() }

    private val _appUpdateChecking = MutableStateFlow(false)
    val appUpdateChecking: StateFlow<Boolean> = _appUpdateChecking.asStateFlow()

    private val _appUpdateInfo = MutableStateFlow<AppUpdateInfo?>(null)
    val appUpdateInfo: StateFlow<AppUpdateInfo?> = _appUpdateInfo.asStateFlow()

    private val _showUpdatePromptDialog = MutableStateFlow(false)
    val showUpdatePromptDialog: StateFlow<Boolean> = _showUpdatePromptDialog.asStateFlow()

    private val _pendingSettingsCategory = MutableStateFlow<SettingsCategory?>(null)
    val pendingSettingsCategory: StateFlow<SettingsCategory?> = _pendingSettingsCategory.asStateFlow()

    val apkInstallState: StateFlow<ApkInstallUiState> = InAppApkInstaller.state

    private var hasCheckedStartupUpdate = false
    private var dismissedUpdateVersionInSession: String? = null

    fun consumePendingSettingsCategory() {
        _pendingSettingsCategory.value = null
    }

    // Nocty Twin state
    val twinState: StateFlow<TwinRoomUiState> = twinClient.state

    private val _isTwinRoomMinimized = MutableStateFlow(false)
    val isTwinRoomMinimized: StateFlow<Boolean> = _isTwinRoomMinimized.asStateFlow()

    fun minimizeTwinRoom() {
        if (twinState.value.roomCode != null) {
            _isTwinRoomMinimized.value = true
        }
    }

    fun expandTwinRoom() {
        _isTwinRoomMinimized.value = false
    }

    // Encrypted Spotify & YouTube Music connectors + Live Playlist Importer
    private val _spotifyConnection = MutableStateFlow(
        ServiceConnectionState(service = ConnectedMusicService.SPOTIFY, isConnected = false)
    )
    val spotifyConnection: StateFlow<ServiceConnectionState> = _spotifyConnection.asStateFlow()

    private val _ytMusicConnection = MutableStateFlow(
        ServiceConnectionState(service = ConnectedMusicService.YOUTUBE_MUSIC, isConnected = false)
    )
    val ytMusicConnection: StateFlow<ServiceConnectionState> = _ytMusicConnection.asStateFlow()

    private val _playlistImportProgress = MutableStateFlow(PlaylistImportProgress())
    val playlistImportProgress: StateFlow<PlaylistImportProgress> = _playlistImportProgress.asStateFlow()

    private val _resyncingPlaylistId = MutableStateFlow<String?>(null)
    val resyncingPlaylistId: StateFlow<String?> = _resyncingPlaylistId.asStateFlow()

    private val _spotifyAuthToast = MutableStateFlow<String?>(null)
    val spotifyAuthToast: StateFlow<String?> = _spotifyAuthToast.asStateFlow()

    fun clearSpotifyAuthToast() {
        _spotifyAuthToast.value = null
    }

    // Nocty DM Mutual Friends Threads
    val dmThreads: StateFlow<List<DmFriendThread>> = preferencesRepository.dmThreadsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _requestedDmFriendId = MutableStateFlow<String?>(null)
    val requestedDmFriendId: StateFlow<String?> = _requestedDmFriendId.asStateFlow()

    fun consumeRequestedDmFriendId() {
        _requestedDmFriendId.value = null
    }

    // Nocty Shazam Recognition History
    val shazamHistory: StateFlow<List<ShazamHistoryItem>> = preferencesRepository.shazamHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Three-Layer Social Hub & In-App Notification Center
    val socialUsers: StateFlow<List<SocialUserProfile>> = socialStore.socialUsersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _remoteSocialSearchResults = MutableStateFlow<List<SocialUserProfile>>(emptyList())
    val remoteSocialSearchResults: StateFlow<List<SocialUserProfile>> = _remoteSocialSearchResults.asStateFlow()

    private val _socialSearchLoading = MutableStateFlow(false)
    val socialSearchLoading: StateFlow<Boolean> = _socialSearchLoading.asStateFlow()

    private var socialUserSearchJob: Job? = null

    val socialFeed: StateFlow<List<SocialFeedItem>> = socialStore.socialFeedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val myListeningNote: StateFlow<String> = socialStore.myListeningNoteFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "Lagi nyari vibe tengah malam 🎧")

    val inAppNotifications: StateFlow<List<InAppNotificationItem>> = socialStore.notificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val radarMatches: StateFlow<List<RadarFrequencyMatch>> = combine(
        socialUsers,
        favoriteTracks,
        recentEntries
    ) { users, favs, recents ->
        val myArtists = (favs.map { it.artist } + recents.map { it.track.artist })
            .flatMap { it.split(",", "&") }
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .toSet()

        users.filter { it.isPublicAccount }.map { user ->
            val shared = user.favoriteArtists.filter { artist ->
                val lower = artist.trim().lowercase()
                myArtists.any { it.contains(lower) || lower.contains(it) }
            }
            val baseScore = when {
                myArtists.isEmpty() -> 78 + (kotlin.math.abs(user.id.hashCode()) % 18)
                shared.isNotEmpty() -> (76 + shared.size * 6).coerceAtMost(98)
                else -> 68 + (kotlin.math.abs(user.id.hashCode()) % 17)
            }
            val displayShared = shared.ifEmpty { user.favoriteArtists.take(2) }
            val topShared = displayShared.firstOrNull() ?: "Indie & Malam"
            RadarFrequencyMatch(
                user = user,
                matchPercent = baseScore,
                sharedArtists = displayShared,
                reasonId = if (shared.isNotEmpty()) {
                    "Sering muter $topShared bareng kamu"
                } else {
                    "Vibe ${user.favoriteArtists.firstOrNull() ?: "Tengah Malam"} • Sefrekuensi"
                },
                reasonEn = if (shared.isNotEmpty()) {
                    "Shares $topShared in your rotation"
                } else {
                    "${user.favoriteArtists.firstOrNull() ?: "Late Night"} frequency match"
                }
            )
        }.sortedByDescending { it.matchPercent }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val mutualBlendPreviews: StateFlow<List<BlendPlaylistPreview>> = combine(
        socialUsers,
        favoriteTracks,
        recentEntries,
        _picksForYou
    ) { users, favs, recents, picks ->
        val myPool = (favs + recents.map { it.track } + picks).distinctBy { it.id }
        users.filter { it.isMutual }.map { friend ->
            val friendPool = (listOfNotNull(friend.currentTrack) + friend.topTracks +
                friend.publicPlaylists.flatMap { it.tracks }).distinctBy { it.id }
            val interleaved = buildList {
                val maxLen = maxOf(myPool.size, friendPool.size).coerceAtMost(8)
                for (i in 0 until maxLen) {
                    friendPool.getOrNull(i)?.let { add(it) }
                    myPool.getOrNull(i)?.let { add(it) }
                }
            }.distinctBy { it.id }.take(12)
            val myArtists = myPool.map { it.artist.lowercase() }.toSet()
            val shared = friend.favoriteArtists.filter { fa ->
                myArtists.any { it.contains(fa.lowercase()) }
            }.ifEmpty { friend.favoriteArtists.take(2) }
            val matchScore = (82 + shared.size * 4).coerceAtMost(98)
            BlendPlaylistPreview(
                friendUserId = friend.id,
                friendDisplayName = friend.displayName,
                matchScore = matchScore,
                playlist = UserPlaylist(
                    id = "blend_${friend.id}",
                    name = "Blend • Kamu & ${friend.displayName.substringBefore(" ")}",
                    tracks = interleaved
                ),
                sharedArtists = shared
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    data class PendingTwinDeepLink(
        val roomCode: String?,
        val token: Long = System.nanoTime()
    )

    private val _pendingTwinDeepLink = MutableStateFlow<PendingTwinDeepLink?>(null)
    val pendingTwinDeepLink: StateFlow<PendingTwinDeepLink?> = _pendingTwinDeepLink.asStateFlow()

    fun consumePendingTwinDeepLink() {
        _pendingTwinDeepLink.value = null
    }

    private val _pendingSocialProfileHandle = MutableStateFlow<String?>(null)
    val pendingSocialProfileHandle: StateFlow<String?> = _pendingSocialProfileHandle.asStateFlow()

    fun consumePendingSocialProfileHandle() {
        _pendingSocialProfileHandle.value = null
    }

    private var searchDebounceJob: Job? = null
    private var lyricsJob: Job? = null
    private var importJob: Job? = null
    private var islandRoastDismissJob: Job? = null
    private var radioBuildJob: Job? = null
    private var radioExtendJob: Job? = null
    private var lastLyricsTrackId: String? = null
    private var applyingRemoteTwinSync = false

    // Real-time Roast & Snitch detector state
    private var consecutiveTrackId: String? = null
    private var consecutiveTrackCount: Int = 0
    private var consecutiveArtistName: String? = null
    private var consecutiveArtistCount: Int = 0
    private val skipTimestampsMs = ArrayDeque<Long>()
    private var lastVolumeRoastAtMs: Long = 0L
    private var lastSkipRoastAtMs: Long = 0L
    private var lastSnitchPostedAtMs: Long = 0L

    // Infinite Mood Radio & Early-Skip Pivot tracking
    private var consecutiveEarlySkips: Int = 0
    private val recentSkippedTracks = ArrayDeque<Track>()
    private val completedFullListenTracks = ArrayDeque<Track>()
    private val sessionPlayedHistory = ArrayDeque<Track>()
    private var fullListenRecordedForTrackId: String? = null
    private var lastAutoExtendAnchorKey: String? = null

    // NOCTY AI Radio DJ smart scheduler state
    private var djBroadcastJob: Job? = null
    private var djTrackCounterSinceLastTransition: Int = 0
    private var djLastCountedTrackId: String? = null
    private var djSpokenForTrackId: String? = null
    private var djBroadcastCounter: Int = 0
    private var activeListeningSessionMs: Long = 0L
    private var hasPlayedAutoMiniPodcastThisSession: Boolean = false

    init {
        bootstrapApp()
        observeSupabaseSession()
        observeSettingsToPlayer()
        observeFavorites()
        observeCurrentTrackForLyrics()
        observePlaybackVolumeForRoast()
        observeMoodAndRadioQueueLifecycle()
        observeAiRadioDjListeningTimer()
        setupTwinCallbacks()
        observeRealtimeDm()
        observeRealProfileStatsSync()
        observeStreakEngine()
        observeTwinRoomMinimizedReset()
        NoctyOverlayStateBridge.setOnToggleFavoriteHandler {
            playbackState.value.currentTrack?.let { toggleFavorite(it) }
        }
        playerManager.setOnOfflineStorageChangedCallback { evicted ->
            refreshCacheSize()
            if (evicted > 0) {
                val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
                _spotifyAuthToast.value = if (isIndo) {
                    "Auto-Hapus Pintar membebaskan $evicted lagu lama agar sesuai kuota."
                } else {
                    "Smart Auto-Evict removed $evicted older track(s) to fit quota."
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val radioCallsUsed = radioDjClient.getWorkerCallsUsedToday()
            _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(
                workerCallsUsedToday = radioCallsUsed
            )
            _spotifyConnection.value = encryptedSessionStore.loadSessionState(ConnectedMusicService.SPOTIFY)
            _ytMusicConnection.value = encryptedSessionStore.loadSessionState(ConnectedMusicService.YOUTUBE_MUSIC)
            delay(400L)
            refreshCacheSize()
            enforceOfflineStorageCap(showToastIfEvicted = false)
            if (LocalAudioScanner.hasAudioScanPermission(application)) {
                scanDeviceMediaStoreAudio()
            }
        }
    }

    private fun observeSettingsToPlayer() {
        NoctyOverlayStateBridge.setOnOffsetChangedHandler { xDp, yDp ->
            val current = settings.value
            if (current.dynamicIslandOffsetX != xDp || current.dynamicIslandOffsetY != yDp) {
                updateSettings {
                    it.copy(
                        dynamicIslandOffsetX = xDp,
                        dynamicIslandOffsetY = yDp
                    )
                }
            }
        }
        var lastQuota: com.example.data.model.OfflineStorageQuota? = null
        var lastAutoEvict: Boolean? = null
        viewModelScope.launch {
            settings.collect { s ->
                playerManager.setAudioQuality(s.audioQuality)
                playerManager.setPitchLock(s.defaultPitchLock)
                playerManager.setTransitionConfig(
                    mode = s.transitionMode,
                    gapless = s.gaplessPlayback,
                    crossfadeSec = s.crossfadeSeconds
                )
                playerManager.setOfflineStorageConfig(
                    downloadQuality = s.offlineDownloadQuality,
                    quota = s.offlineStorageQuota,
                    smartAutoEvict = s.smartAutoEvictEnabled
                )
                if (lastQuota != null && (lastQuota != s.offlineStorageQuota || lastAutoEvict != s.smartAutoEvictEnabled)) {
                    enforceOfflineStorageCap(showToastIfEvicted = true)
                }
                lastQuota = s.offlineStorageQuota
                lastAutoEvict = s.smartAutoEvictEnabled
                _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(
                    voiceStyle = s.aiRadioDjVoiceStyle
                )
                if (!s.aiRadioDjEnabled && _radioDjBroadcastState.value.isSpeaking && !_radioDjBroadcastState.value.isMiniPodcast) {
                    stopActiveDjBroadcast()
                }
                NoctyOverlayStateBridge.updateConfig(
                    NoctyIslandConfig(
                        enabled = s.floatingDynamicIslandEnabled,
                        model = s.dynamicIslandModel,
                        material = s.dynamicIslandMaterial,
                        offsetX = s.dynamicIslandOffsetX,
                        offsetY = s.dynamicIslandOffsetY,
                        scale = s.dynamicIslandScale,
                        notifDurationMs = s.dynamicIslandNotifDuration.durationMs,
                        lockScreenStyle = s.lockScreenStyle,
                        lockScreenWidgetEnabled = s.lockScreenWidgetEnabled,
                        lockScreenLyricsEnabled = s.lockScreenLyricsEnabled
                    )
                )
                syncDynamicIslandOverlayService(s)
            }
        }
        viewModelScope.launch {
            combine(
                NoctyOverlayStateBridge.appInForeground,
                playbackState.map { it.isPlaying }.distinctUntilChanged(),
                NoctyOverlayStateBridge.incomingNotification.map { it != null }.distinctUntilChanged()
            ) { inForeground, isPlaying, hasNotif ->
                Triple(inForeground, isPlaying, hasNotif)
            }.distinctUntilChanged().collect {
                syncDynamicIslandOverlayService(settings.value)
            }
        }
    }

    private fun observeTwinRoomMinimizedReset() {
        viewModelScope.launch {
            twinState.map { it.roomCode == null }.distinctUntilChanged().collect { isEmpty ->
                if (isEmpty) {
                    _isTwinRoomMinimized.value = false
                }
            }
        }
    }

    private fun observeRealProfileStatsSync() {
        viewModelScope.launch {
            combine(
                playHistoryEvents,
                socialUsers,
                preferencesRepository.localProfileOverridesFlow
            ) { events, users, overrides ->
                Triple(events, users, overrides.listeningMinutes ?: 0)
            }.flowOn(Dispatchers.Default).collect { (events, users, localMinutes) ->
                val cur = _authState.value as? AuthState.Authenticated ?: return@collect
                val updated = applyRealProfileStats(cur.profile, events, users, localMinutes)
                if (updated != cur.profile) {
                    _authState.value = AuthState.Authenticated(updated)
                }
            }
        }
    }

    private fun observeStreakEngine() {
        viewModelScope.launch {
            combine(
                playHistoryEvents,
                preferencesRepository.streakMetadataFlow,
                preferencesRepository.coupleStreakFlow,
                socialUsers
            ) { events, meta, couple, users ->
                StreakEngine.evaluate(
                    events = events,
                    metadata = meta,
                    couple = couple,
                    socialUsers = users
                )
            }.flowOn(Dispatchers.Default).collect { evaluation ->
                _streakState.value = evaluation.state
                _coupleStreakState.value = evaluation.coupleState

                evaluation.updatedMetadata?.let { updatedMeta ->
                    preferencesRepository.updateStreakMetadata { updatedMeta }
                }
                evaluation.updatedCoupleState?.let { updatedCouple ->
                    preferencesRepository.updateCoupleStreak { updatedCouple }
                }

                val streakCount = evaluation.state.count
                preferencesRepository.syncCritterAutoUnlocks(streakCount)

                val curAuth = _authState.value as? AuthState.Authenticated
                if (curAuth != null) {
                    val effectiveStreak = if (curAuth.profile.isGuest) {
                        streakCount
                    } else {
                        maxOf(streakCount, curAuth.profile.dailyStreak)
                    }
                    if (curAuth.profile.dailyStreak != effectiveStreak) {
                        _authState.value = AuthState.Authenticated(
                            curAuth.profile.copy(dailyStreak = effectiveStreak)
                        )
                    }
                    if (!curAuth.profile.isGuest && lastSyncedStreakToCloud != effectiveStreak) {
                        lastSyncedStreakToCloud = effectiveStreak
                        repository.syncDailyStreak(curAuth.profile, effectiveStreak)
                    }
                }
            }
        }
    }

    private fun computeRealStreakDays(events: List<PlayEventEntity>): Int {
        val engineCount = _streakState.value.count
        if (engineCount > 0) return engineCount
        if (events.isEmpty()) return 0
        val zone = ZoneId.systemDefault()
        val activeDates = events
            .asSequence()
            .map { Instant.ofEpochMilli(it.playedAtMs).atZone(zone).toLocalDate() }
            .toSet()
        val today = LocalDate.now(zone)
        var cursor = when {
            today in activeDates -> today
            today.minusDays(1) in activeDates -> today.minusDays(1)
            else -> return 0
        }
        var streak = 0
        while (cursor in activeDates) {
            streak += 1
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    private fun applyRealProfileStats(
        profile: UserProfile,
        events: List<PlayEventEntity>,
        users: List<SocialUserProfile>,
        localMinutes: Int
    ): UserProfile {
        val realFollowers = users.count { it.followsMe }
        val realFollowing = users.count { it.isFollowing }
        val realTwinFriends = users.count { it.isMutual }
        val localStreak = computeRealStreakDays(events)
        val realStreak = if (profile.isGuest) localStreak else maxOf(localStreak, profile.dailyStreak)
        val realMinutes = if (profile.isGuest) localMinutes else maxOf(localMinutes, profile.listeningMinutes)
        return profile.copy(
            followersCount = realFollowers,
            followingCount = realFollowing,
            twinFriendsCount = realTwinFriends,
            dailyStreak = realStreak,
            listeningMinutes = realMinutes
        )
    }

    fun syncDynamicIslandOverlayService(currentSettings: NoctySettingsState = settings.value) {
        val app = getApplication<Application>()
        val inForeground = NoctyOverlayStateBridge.appInForeground.value
        val isAudioPlaying = playbackState.value.isPlaying
        val hasActiveNotif = NoctyOverlayStateBridge.incomingNotification.value != null
        val shouldRun = currentSettings.floatingDynamicIslandEnabled &&
            Settings.canDrawOverlays(app) &&
            !inForeground &&
            (isAudioPlaying || hasActiveNotif)
        val serviceIntent = Intent(app, NoctyDynamicIslandOverlayService::class.java)
        runCatching {
            if (shouldRun) {
                app.startService(serviceIntent)
            } else {
                app.stopService(serviceIntent)
            }
        }
    }

    private fun setupTwinCallbacks() {
        twinClient.setPlaybackSyncCallback { remoteTrack, isPlaying, posSec ->
            viewModelScope.launch {
                applyingRemoteTwinSync = true
                val cur = playbackState.value.currentTrack
                if (remoteTrack != null && remoteTrack.id != cur?.id) {
                    playerManager.playTrack(
                        remoteTrack,
                        listOf(remoteTrack) + playbackState.value.queue.filterNot { it.id == remoteTrack.id },
                        startPositionMs = (posSec * 1000.0).toLong()
                    )
                } else {
                    if (isPlaying && !playbackState.value.isPlaying) {
                        playerManager.togglePlayPause()
                    } else if (!isPlaying && playbackState.value.isPlaying) {
                        playerManager.pauseOnly()
                    }
                    val targetMs = (posSec * 1000.0).toLong()
                    if (kotlin.math.abs(playbackState.value.positionMs - targetMs) > 1_200L) {
                        playerManager.seekTo(targetMs)
                    }
                }
                delay(400L)
                applyingRemoteTwinSync = false
            }
        }

        playerManager.setPlaybackChangedCallback { track, isPlaying, posMs ->
            if (!applyingRemoteTwinSync && twinState.value.roomCode != null) {
                twinClient.sendPlaybackSync(track, isPlaying, posMs / 1000.0)
            }
        }
    }

    private fun bootstrapApp() {
        viewModelScope.launch {
            delay(850L)
            val (isGuest, status) = withContext(Dispatchers.IO) {
                preferencesRepository.isGuestActiveFlow.first() to repository.sessionStatus.first()
            }
            when {
                status is SessionStatus.Authenticated -> {
                    val profile = repository.loadUserProfile(isGuest = false)
                    _authState.value = AuthState.Authenticated(profile)
                    refreshHomeFeed()
                    autoResyncSavedSpotifyOnStartup()
                    syncPlaylistsWithCloud(silent = true, showMigratedToast = true)
                }
                isGuest -> {
                    val profile = repository.loadUserProfile(isGuest = true)
                    _authState.value = AuthState.Authenticated(profile)
                    refreshHomeFeed()
                    autoResyncSavedSpotifyOnStartup()
                }
                else -> {
                    _authState.value = AuthState.Unauthenticated
                }
            }
        }
    }

    private fun observeSupabaseSession() {
        viewModelScope.launch {
            repository.sessionStatus.collect { status ->
                if (_authState.value is AuthState.Splash) return@collect
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val profile = repository.loadUserProfile(isGuest = false)
                        _authState.value = AuthState.Authenticated(profile)
                        _authLoading.value = false
                        _authError.value = null
                        refreshHomeFeed()
                        refreshPublicTwinRooms()
                        supabaseTwinAndDmRepo.startDmRealtimeObserver(profile.id)
                        playbackHistorySyncRepository.triggerBackgroundSync()
                        launch { playbackHistorySyncRepository.pullRemoteHistory() }
                        syncPlaylistsWithCloud(silent = true, showMigratedToast = true)
                    }
                    is SessionStatus.NotAuthenticated -> {
                        val isGuest = preferencesRepository.isGuestActiveFlow.first()
                        if (!isGuest && _authState.value is AuthState.Authenticated) {
                            _authState.value = AuthState.Unauthenticated
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            favoriteTracks.collect { favs ->
                val favIds = favs.map { it.id }.toSet()
                _indonesiaHits.value = _indonesiaHits.value.map { it.copy(isFavorite = it.id in favIds) }
                _globalTop50.value = _globalTop50.value.map { it.copy(isFavorite = it.id in favIds) }
                _picksForYou.value = _picksForYou.value.map { it.copy(isFavorite = it.id in favIds) }
                _viralIndonesia.value = _viralIndonesia.value.map { it.copy(isFavorite = it.id in favIds) }
                _newReleases.value = _newReleases.value.map { it.copy(isFavorite = it.id in favIds) }
                _channelTracks.value = _channelTracks.value.map { it.copy(isFavorite = it.id in favIds) }
                _searchResults.value = _searchResults.value.map { it.copy(isFavorite = it.id in favIds) }
                playerManager.syncFavoriteStatus(favIds)
            }
        }
    }

    private fun observeCurrentTrackForLyrics() {
        viewModelScope.launch {
            playbackState.collect { state ->
                val track = state.currentTrack ?: return@collect
                if (track.id != lastLyricsTrackId) {
                    lastLyricsTrackId = track.id
                    _lyricOffsetMs.value = 0L
                    loadLyricsForTrack(track)
                }
            }
        }
        viewModelScope.launch {
            combine(playbackState, lyrics, lyricOffsetMs) { pb, lines, offset ->
                val track = pb.currentTrack
                if (track == null || lines.isEmpty()) {
                    track?.id to null
                } else {
                    val eff = pb.positionMs + offset
                    val active = lines.lastOrNull { it.timestampMs <= eff }?.text
                    track.id to active
                }
            }.collect { (trackId, activeLine) ->
                NoctyOverlayStateBridge.updateCurrentLyricLine(trackId, activeLine)
            }
        }
    }

    private fun loadLyricsForTrack(track: Track) {
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch {
            _lyricsLoading.value = true
            _lyrics.value = emptyList()
            val (lines, savedOffset) = repository.fetchLyricsWithOffset(track)
            _lyrics.value = lines
            _lyricOffsetMs.value = savedOffset
            _lyricsLoading.value = false
        }
    }

    fun refreshHomeFeed(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            if (forceRefresh) {
                _homeRefreshing.value = true
            } else {
                _homeLoading.value = true
            }
            val feed = repository.loadHomeFeed(forceRefresh = forceRefresh)
            _indonesiaHits.value = feed.indonesiaHits
            _globalTop50.value = feed.globalTop50
            _picksForYou.value = feed.picksForYou
            _viralIndonesia.value = feed.viralIndonesia
            _newReleases.value = feed.newReleases
            _homeLoading.value = false
            _homeRefreshing.value = false
        }
    }

    fun selectChannel(channel: CuratedMoodChannel?) {
        if (channel == null || _selectedChannelId.value == channel.id) {
            _selectedChannelId.value = null
            _channelTracks.value = emptyList()
            return
        }
        _selectedChannelId.value = channel.id
        viewModelScope.launch {
            _homeLoading.value = true
            val tracks = repository.fetchChannelTracks(
                channel = channel,
                isIndonesian = settings.value.language == NoctyLanguage.INDONESIAN
            )
            _channelTracks.value = tracks
            _homeLoading.value = false
        }
    }

    fun handleDeeplink(intent: Intent?) {
        handleLaunchIntent(intent)
    }

    fun handleLaunchIntent(intent: Intent?) {
        repository.handleDeeplink(intent)
        val uri = intent?.data
        if (uri != null &&
            (uri.scheme.equals("https", ignoreCase = true) || uri.scheme.equals("http", ignoreCase = true)) &&
            uri.host.equals("nocty-official.galleryarkan.my.id", ignoreCase = true)
        ) {
            val path = uri.path.orEmpty()
            if (path.startsWith("/twin", ignoreCase = true)) {
                val code = uri.getQueryParameter("code")?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
                    ?: uri.pathSegments.drop(1).firstOrNull()?.trim()?.uppercase()?.takeIf {
                        it.isNotBlank() && !it.equals("twin", ignoreCase = true)
                    }
                _isSearchOpen.value = false
                _isNowPlayingOpen.value = false
                _selectedTab.value = NoctyTab.TWIN
                _isTwinRoomMinimized.value = false
                _pendingTwinDeepLink.value = PendingTwinDeepLink(roomCode = code)
            }
        }
        if (uri != null && uri.scheme.equals("nocty", ignoreCase = true)) {
            when (uri.host?.lowercase()) {
                "twin" -> {
                    val code = uri.getQueryParameter("code")?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
                        ?: uri.lastPathSegment?.trim()?.uppercase()?.takeIf {
                            it.isNotBlank() && !it.equals("twin", ignoreCase = true)
                        }
                    _isSearchOpen.value = false
                    _isNowPlayingOpen.value = false
                    _selectedTab.value = NoctyTab.TWIN
                    _isTwinRoomMinimized.value = false
                    _pendingTwinDeepLink.value = PendingTwinDeepLink(roomCode = code)
                }
                "social" -> {
                    _isSearchOpen.value = false
                    _selectedTab.value = NoctyTab.TWIN
                }
                "profile" -> {
                    val handle = uri.lastPathSegment?.trim()?.removePrefix("@")
                    _isSearchOpen.value = false
                    _selectedTab.value = NoctyTab.TWIN
                    if (!handle.isNullOrBlank()) {
                        _pendingSocialProfileHandle.value = handle
                    }
                }
                "play" -> {
                    val trackJson = intent.getStringExtra(NoctyNotificationActionReceiver.EXTRA_TRACK_JSON)
                    val parsedTrack = trackJson?.let {
                        runCatching { socialJson.decodeFromString<Track>(it) }.getOrNull()
                    }
                    val targetId = uri.lastPathSegment?.trim()
                    val matchedTrack = parsedTrack ?: findTrackByIdAnywhere(targetId)
                    if (matchedTrack != null) {
                        playTrack(matchedTrack)
                    }
                }
                "shortcut" -> {
                    val route = uri.lastPathSegment?.trim()?.lowercase()
                    if (!route.isNullOrBlank()) {
                        _pendingShortcutRoute.value = route
                    }
                }
                "spotify-callback" -> {
                    completeSpotifyOAuthCallback(uri)
                }
                "ytmusic-callback" -> {
                    completeYtMusicCallback(uri)
                }
                "update-prompt", "settings-updates" -> {
                    _isSearchOpen.value = false
                    _pendingSettingsCategory.value = SettingsCategory.STORAGE_UPDATES
                    if (_appUpdateInfo.value?.isUpdateAvailable == true) {
                        _showUpdatePromptDialog.value = true
                    } else {
                        checkForAppUpdates(openDialogIfAvailable = true)
                    }
                }
                "update-install" -> {
                    // Opening app surfaces Unknown Sources permission guide or live download progress banner
                    _isSearchOpen.value = false
                }
            }
        }
        if (intent?.getBooleanExtra(NoctyPlaybackService.EXTRA_OPEN_NOW_PLAYING, false) == true &&
            playbackState.value.currentTrack != null
        ) {
            openNowPlaying()
        }
    }

    private fun findTrackByIdAnywhere(trackId: String?): Track? {
        if (trackId.isNullOrBlank()) return null
        val pool = _picksForYou.value +
            _indonesiaHits.value +
            _globalTop50.value +
            recentEntries.value.map { it.track } +
            favoriteTracks.value +
            socialUsers.value.flatMap { listOfNotNull(it.currentTrack) + it.topTracks } +
            inAppNotifications.value.mapNotNull { it.attachedTrack }
        return pool.firstOrNull { it.id == trackId }
    }

    fun selectTab(tab: NoctyTab) {
        _isSearchOpen.value = false
        _selectedTab.value = tab
        if (tab == NoctyTab.TWIN) {
            refreshPublicTwinRooms()
        } else if (tab == NoctyTab.LIBRARY) {
            syncPlaylistsWithCloud(silent = true, showMigratedToast = false)
        }
    }

    fun openSearch() {
        _isSearchOpen.value = true
    }

    fun closeSearch() {
        _isSearchOpen.value = false
    }

    fun openNowPlaying() {
        _isNowPlayingOpen.value = true
    }

    fun closeNowPlaying() {
        _isNowPlayingOpen.value = false
    }

    fun setLibraryFilter(filter: LibraryFilter) {
        _libraryFilter.value = filter
    }

    private fun activeCloudUserIdOrNull(): String? {
        val profile = (_authState.value as? AuthState.Authenticated)?.profile ?: return null
        if (profile.isGuest || profile.id == "guest" || profile.id.isBlank()) return null
        return profile.id
    }

    private fun showPendingCloudSyncToast() {
        val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
        _spotifyAuthToast.value = if (isIndo) {
            "Offline — perubahan tersimpan lokal, menunggu koneksi untuk sinkronisasi."
        } else {
            "Offline — saved locally, waiting for connection to sync."
        }
    }

    fun syncPlaylistsWithCloud(
        silent: Boolean = true,
        showMigratedToast: Boolean = false
    ) {
        val userId = activeCloudUserIdOrNull()
        if (userId == null) {
            if (!silent) {
                val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
                _spotifyAuthToast.value = if (isIndo) {
                    "Mode Tamu aktif — playlist tersimpan aman di perangkat."
                } else {
                    "Guest mode — playlists are saved locally on this device."
                }
            }
            return
        }
        val now = System.currentTimeMillis()
        if (silent && now - lastPlaylistSyncAtMs < 4_000L) return
        lastPlaylistSyncAtMs = now
        viewModelScope.launch {
            val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
            playlistSyncRepository.syncAllWithCloud(triggerMigrationIfEmpty = true)
                .onSuccess { outcome ->
                    if (outcome.skippedOfflineOrGuest) {
                        if (!silent) {
                            _spotifyAuthToast.value = if (isIndo) {
                                "Offline — menampilkan playlist dari cache perangkat."
                            } else {
                                "Offline — showing playlists from device cache."
                            }
                        }
                        return@onSuccess
                    }
                    if (showMigratedToast && outcome.migratedCount > 0) {
                        _spotifyAuthToast.value = if (isIndo) {
                            "${outcome.migratedCount} playlist lokal berhasil dimigrasikan ke cloud!"
                        } else {
                            "${outcome.migratedCount} local playlists migrated to cloud!"
                        }
                    } else if (!silent) {
                        _spotifyAuthToast.value = if (isIndo) {
                            "Playlist tersinkronisasi (${outcome.pulledCount} di cloud)."
                        } else {
                            "Playlists synced (${outcome.pulledCount} in cloud)."
                        }
                    }
                }
                .onFailure {
                    if (!silent) {
                        _spotifyAuthToast.value = if (isIndo) {
                            "Gagal menyinkronkan playlist — menggunakan cache lokal."
                        } else {
                            "Playlist sync failed — using local cache."
                        }
                    }
                }
        }
    }

    fun refreshLibraryPlaylists(manualPull: Boolean = true) {
        lastPlaylistSyncAtMs = 0L
        syncPlaylistsWithCloud(silent = !manualPull, showMigratedToast = true)
    }

    fun migrateLocalPlaylistsToCloud() {
        val userId = activeCloudUserIdOrNull()
        val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
        if (userId == null) {
            _spotifyAuthToast.value = if (isIndo) {
                "Masuk dengan akun untuk mengunggah playlist ke cloud."
            } else {
                "Sign in to upload playlists to the cloud."
            }
            return
        }
        viewModelScope.launch {
            playlistSyncRepository.migrateLocalPlaylistsToCloud()
                .onSuccess { count ->
                    _spotifyAuthToast.value = if (isIndo) {
                        if (count > 0) "$count playlist lokal berhasil diunggah ke cloud!"
                        else "Semua playlist lokal sudah berada di cloud."
                    } else {
                        if (count > 0) "$count local playlists uploaded to cloud!"
                        else "All local playlists are already synced to cloud."
                    }
                }
                .onFailure {
                    showPendingCloudSyncToast()
                }
        }
    }

    fun createPlaylist(name: String, initialTrack: Track? = null) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val cloudUserId = activeCloudUserIdOrNull()
        viewModelScope.launch {
            val created = preferencesRepository.createPlaylist(
                name = cleanName,
                initialTrack = initialTrack,
                pendingSync = cloudUserId != null,
                ownerUserId = cloudUserId
            )
            repository.syncPlaylistToRoom(created)
            if (cloudUserId != null) {
                playlistSyncRepository.pushPlaylistWithTracks(created)
                    .onFailure { showPendingCloudSyncToast() }
            }
        }
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isBlank()) return
        val cloudUserId = activeCloudUserIdOrNull()
        viewModelScope.launch {
            val updated = preferencesRepository.renamePlaylist(
                playlistId = playlistId,
                newName = cleanName,
                pendingSync = cloudUserId != null,
                ownerUserId = cloudUserId
            ) ?: return@launch
            repository.syncPlaylistToRoom(updated)
            if (cloudUserId != null) {
                playlistSyncRepository.pushRename(updated)
                    .onFailure { showPendingCloudSyncToast() }
            }
        }
    }

    fun deletePlaylist(playlistId: String) {
        val cloudUserId = activeCloudUserIdOrNull()
        viewModelScope.launch {
            preferencesRepository.deletePlaylist(
                playlistId = playlistId,
                queueCloudDelete = cloudUserId != null
            )
            repository.deletePlaylistFromRoom(playlistId)
            if (cloudUserId != null) {
                playlistSyncRepository.pushDelete(playlistId)
                    .onFailure { showPendingCloudSyncToast() }
            }
        }
    }

    fun addTrackToPlaylist(playlistId: String, track: Track) {
        val cloudUserId = activeCloudUserIdOrNull()
        viewModelScope.launch {
            val updated = preferencesRepository.addTrackToPlaylist(
                playlistId = playlistId,
                track = track,
                pendingSync = cloudUserId != null,
                ownerUserId = cloudUserId
            ) ?: return@launch
            repository.syncPlaylistToRoom(updated)
            if (cloudUserId != null) {
                val pos = updated.tracks.indexOfFirst { it.id == track.id }
                    .takeIf { it >= 0 } ?: (updated.tracks.size - 1).coerceAtLeast(0)
                playlistSyncRepository.pushAddTrack(
                    playlist = updated,
                    addedTrack = track,
                    position = pos
                ).onFailure { showPendingCloudSyncToast() }
            }
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        val cloudUserId = activeCloudUserIdOrNull()
        viewModelScope.launch {
            val updated = preferencesRepository.removeTrackFromPlaylist(
                playlistId = playlistId,
                trackId = trackId,
                pendingSync = cloudUserId != null,
                ownerUserId = cloudUserId
            ) ?: return@launch
            repository.syncPlaylistToRoom(updated)
            if (cloudUserId != null) {
                playlistSyncRepository.pushRemoveTrack(
                    playlist = updated,
                    removedTrackId = trackId
                ).onFailure { showPendingCloudSyncToast() }
            }
        }
    }

    fun scanDeviceMediaStoreAudio() {
        val app = getApplication<Application>()
        viewModelScope.launch {
            _scanningLocalAudio.value = true
            val scanned = withContext(Dispatchers.IO) {
                LocalAudioScanner.scanDeviceAudio(app)
            }
            if (scanned.isNotEmpty()) {
                preferencesRepository.addLocalTracks(scanned)
                repository.syncLocalTracksToRoom(scanned)
            }
            _scanningLocalAudio.value = false
        }
    }

    fun importLocalAudioUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val app = getApplication<Application>()
        viewModelScope.launch {
            val imported = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    runCatching {
                        app.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    extractLocalTrackMetadata(app, uri)
                }
            }
            preferencesRepository.addLocalTracks(imported)
            repository.syncLocalTracksToRoom(imported)
        }
    }

    private fun extractLocalTrackMetadata(app: Application, uri: Uri): Track? {
        val retriever = MediaMetadataRetriever()
        return runCatching {
            retriever.setDataSource(app, uri)
            val titleMeta = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            val artistMeta = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            val albumMeta = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            val durationMeta = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()

            val fileName = app.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
            }?.substringBeforeLast(".")

            Track(
                id = "local_${uri.toString().hashCode()}",
                title = titleMeta?.takeIf { it.isNotBlank() } ?: fileName ?: "Local Track",
                artist = artistMeta?.takeIf { it.isNotBlank() } ?: "Device Audio",
                album = albumMeta.orEmpty(),
                localUri = uri.toString(),
                durationMs = durationMeta?.coerceAtLeast(1_000L) ?: 180_000L,
                moodTag = "Offline Audio",
                isLocalAudio = true
            )
        }.also {
            runCatching { retriever.release() }
        }.getOrNull()
    }

    fun openArtistProfile(artistName: String) {
        _artistLoading.value = true
        _artistProfile.value = ArtistProfileData(artistName, emptyList(), emptyList(), null)
        viewModelScope.launch {
            val data = repository.fetchArtistProfile(artistName)
            _artistProfile.value = data
            _artistLoading.value = false
        }
    }

    fun closeArtistProfile() {
        _artistProfile.value = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        searchDebounceJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            _searchResults.value = emptyList()
            _searchLoading.value = false
            return
        }
        searchDebounceJob = viewModelScope.launch {
            delay(350L)
            executeSearch(trimmed, saveHistory = false)
        }
    }

    fun submitSearch(query: String = _searchQuery.value) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        _searchQuery.value = trimmed
        searchDebounceJob?.cancel()
        viewModelScope.launch {
            executeSearch(trimmed, saveHistory = true)
        }
    }

    private suspend fun executeSearch(query: String, saveHistory: Boolean) {
        _searchLoading.value = true
        val results = repository.searchTracks(query)
        _searchResults.value = results
        _searchLoading.value = false
        if (saveHistory) {
            preferencesRepository.addSearchQuery(query)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { preferencesRepository.clearSearchHistory() }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun signInWithGoogle() {
        val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            repository.signInWithGoogle()
                .onFailure { err -> _authError.value = repository.mapAuthErrorMessage(err, isIndo) }
            _authLoading.value = false
        }
    }

    fun signInWithEmail(email: String, password: String) {
        val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            repository.signInWithEmail(email, password)
                .onSuccess {
                    val profile = repository.loadUserProfile(isGuest = false)
                    _authState.value = AuthState.Authenticated(profile)
                    refreshHomeFeed()
                    syncPlaylistsWithCloud(silent = true, showMigratedToast = true)
                }
                .onFailure { err -> _authError.value = repository.mapAuthErrorMessage(err, isIndo) }
            _authLoading.value = false
        }
    }

    fun signUpWithEmail(email: String, password: String, displayName: String) {
        val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            repository.signUpWithEmail(email, password, displayName)
                .onSuccess {
                    val profile = repository.loadUserProfile(isGuest = false)
                    _authState.value = AuthState.Authenticated(profile)
                    refreshHomeFeed()
                    syncPlaylistsWithCloud(silent = true, showMigratedToast = true)
                }
                .onFailure { err -> _authError.value = repository.mapAuthErrorMessage(err, isIndo) }
            _authLoading.value = false
        }
    }

    fun enterGuestMode() {
        viewModelScope.launch {
            _authLoading.value = true
            repository.enterGuestMode()
            val profile = repository.loadUserProfile(isGuest = true)
            _authState.value = AuthState.Authenticated(profile)
            _authLoading.value = false
            refreshHomeFeed()
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _isTwinRoomMinimized.value = false
            twinClient.leaveOrEndRoom()
            repository.signOut()
            _isSearchOpen.value = false
            _isNowPlayingOpen.value = false
            _selectedTab.value = NoctyTab.HOME
            _authState.value = AuthState.Unauthenticated
        }
    }

    fun playTrack(track: Track, customQueue: List<Track> = emptyList()) {
        _isSearchOpen.value = false
        _isNowPlayingOpen.value = true

        smartMoodDetector.recordTrackStart(track)
        if (consecutiveTrackId == track.id) {
            radioSessionStore.recordReplay(track)
        }
        recordTrackIntoSessionHistory(track)
        consecutiveEarlySkips = 0
        fullListenRecordedForTrackId = null
        lastAutoExtendAnchorKey = null

        val isSeedRadioLaunch = customQueue.size <= 1
        val initialQueue = if (customQueue.isEmpty()) listOf(track) else customQueue
        if (_radioDjBroadcastState.value.isSpeaking && !_radioDjBroadcastState.value.isMiniPodcast) {
            stopActiveDjBroadcast()
        }
        playerManager.playTrack(track, initialQueue)
        playerManager.setMoodRadioStatus(active = isSeedRadioLaunch, refreshing = isSeedRadioLaunch)
        if (isSeedRadioLaunch) {
            buildAndAttachSeedRadio(track)
        }

        if (twinState.value.roomCode != null) {
            twinClient.sendPlaybackSync(track, true, 0.0)
        }
        evaluatePlayTrackRoast(track)
        viewModelScope.launch {
            getApplication<Application>().getSharedPreferences(
                PreferencesRepository.SERVICE_PREFS_NAME,
                Context.MODE_PRIVATE
            ).edit()
                .putString(PreferencesRepository.KEY_LAST_PLAY_DATE, java.time.LocalDate.now().toString())
                .apply()
            socialStore.recordPlaybackToday()
            preferencesRepository.recordRecentTrack(track)
            repository.recordPlayEvent(track)
            preferencesRepository.incrementListeningMinutes(1)
            val currentAuth = _authState.value
            val streak = (currentAuth as? AuthState.Authenticated)?.profile?.dailyStreak ?: 0
            preferencesRepository.recordDailyPlayMission(streak)
            if (currentAuth is AuthState.Authenticated) {
                _authState.value = AuthState.Authenticated(
                    currentAuth.profile.copy(
                        listeningMinutes = currentAuth.profile.listeningMinutes + 1
                    )
                )
            }
            // Keep Space Music card synced with latest played track
            val updatedSpace = spaceCards.value.map { card ->
                if (card.type == SpaceCardType.MUSIC) {
                    card.copy(
                        title = track.title,
                        subtitle = track.artist,
                        track = track,
                        imageUri = track.coverUrl ?: card.imageUri
                    )
                } else card
            }
            preferencesRepository.saveSpaceCards(updatedSpace)
        }
    }

    private fun defaultQueue(): List<Track> {
        return (_picksForYou.value + _indonesiaHits.value + _viralIndonesia.value + _globalTop50.value)
            .distinctBy { it.id }
            .ifEmpty { recentEntries.value.map { it.track } }
    }

    fun setManualMoodOverride(mode: ManualMoodOverride) {
        smartMoodDetector.setManualOverride(mode)
        if (playbackState.value.currentTrack != null) {
            refreshRemainingQueueForContextOrSkip(isSkipPivot = false)
        }
    }

    fun refreshMoodContextSignals() {
        smartMoodDetector.refreshSignalsNow()
    }

    private fun recordTrackIntoSessionHistory(track: Track) {
        if (sessionPlayedHistory.lastOrNull()?.id != track.id) {
            radioSessionStore.recordTrackStart(track)
            sessionPlayedHistory.addLast(track)
            while (sessionPlayedHistory.size > 50) {
                sessionPlayedHistory.removeFirst()
            }
        }
    }

    private fun recordCompletedFullTrack(track: Track) {
        if (fullListenRecordedForTrackId == track.id) return
        fullListenRecordedForTrackId = track.id
        smartMoodDetector.recordFullListen(track)
        radioSessionStore.recordPositiveListen70Percent(track)
        completedFullListenTracks.removeAll { it.id == track.id }
        completedFullListenTracks.addLast(track)
        while (completedFullListenTracks.size > 12) {
            completedFullListenTracks.removeFirst()
        }
    }

    private fun observeMoodAndRadioQueueLifecycle() {
        playerManager.setTrackCompletedNaturallyCallback { completedTrack ->
            recordCompletedFullTrack(completedTrack)
        }
        playerManager.setQueueExhaustedCallback { exhaustedTrack ->
            autoExtendInfiniteQueue(seedTrack = exhaustedTrack, playImmediatelyIfAtEnd = true)
        }

        viewModelScope.launch {
            playbackState.collect { pb ->
                val curTrack = pb.currentTrack ?: return@collect
                recordTrackIntoSessionHistory(curTrack)

                if (pb.positionMs >= 20_000L && consecutiveEarlySkips > 0) {
                    consecutiveEarlySkips = 0
                }

                val durMs = pb.durationMs.takeIf { it > 30_000L } ?: curTrack.durationMs
                val fullThresholdMs = (durMs * 0.70f).toLong().coerceAtLeast(35_000L)
                if (pb.positionMs >= fullThresholdMs) {
                    recordCompletedFullTrack(curTrack)
                }

                if (pb.repeatMode == NoctyRepeatMode.OFF && pb.queue.isNotEmpty() && !pb.isRadioRefreshing) {
                    val curIdx = pb.queue.indexOfFirst { it.id == curTrack.id }
                    val remainingAfterCurrent = if (curIdx >= 0) (pb.queue.size - 1 - curIdx).coerceAtLeast(0) else 0
                    if (remainingAfterCurrent <= 3) {
                        val anchorKey = "${curTrack.id}_${pb.queue.size}"
                        if (lastAutoExtendAnchorKey != anchorKey) {
                            lastAutoExtendAnchorKey = anchorKey
                            autoExtendInfiniteQueue(seedTrack = curTrack, playImmediatelyIfAtEnd = false)
                        }
                    }
                }

                // Smart AI Radio DJ outro scheduler (every 2-3 tracks, or repeat >= 3x)
                if (djLastCountedTrackId != curTrack.id) {
                    djLastCountedTrackId = curTrack.id
                    djTrackCounterSinceLastTransition += 1
                }
                if (settings.value.aiRadioDjEnabled &&
                    pb.isPlaying &&
                    durMs > 24_000L &&
                    djSpokenForTrackId != curTrack.id &&
                    !_radioDjBroadcastState.value.isSpeaking &&
                    !_radioDjBroadcastState.value.isLoading
                ) {
                    val remainingMs = (durMs - pb.positionMs).coerceAtLeast(0L)
                    val targetCadence = if (djBroadcastCounter % 2 == 0) {
                        RADIO_MIN_SONGS_INTERVAL
                    } else {
                        RADIO_MAX_SONGS_INTERVAL
                    }
                    val dueByTrackCadence = djTrackCounterSinceLastTransition >= targetCadence
                    val dueByRepeatRoast = consecutiveTrackCount >= 3
                    if ((dueByTrackCadence || dueByRepeatRoast) && remainingMs in 2_500L..12_000L) {
                        djSpokenForTrackId = curTrack.id
                        djTrackCounterSinceLastTransition = 0
                        launchTransitionDjBroadcast(curTrack)
                    }
                }
            }
        }
    }

    private fun buildAndAttachSeedRadio(seedSong: Track) {
        radioBuildJob?.cancel()
        radioExtendJob?.cancel()
        radioBuildJob = viewModelScope.launch {
            smartMoodDetector.setQueueRefreshing(true)
            playerManager.setMoodRadioStatus(active = true, refreshing = true)
            val mood = smartMoodDetector.state.value
            val likedIds = favoriteTracks.value.map { it.id }.toSet()
            val generated = runCatching {
                moodRadioEngine.buildQueueFromSeed(
                    seedSong = seedSong,
                    mood = mood,
                    excludeTracks = sessionPlayedHistory.toList(),
                    likedTrackIds = likedIds,
                    targetCount = 15
                )
            }.getOrElse { emptyList() }
            if (playbackState.value.currentTrack?.id == seedSong.id && generated.isNotEmpty()) {
                playerManager.replaceUpcomingQueueAfterCurrent(seedSong.id, generated)
            } else {
                playerManager.setMoodRadioStatus(active = true, refreshing = false)
            }
            smartMoodDetector.setQueueRefreshing(false)
        }
    }

    private fun autoExtendInfiniteQueue(seedTrack: Track, playImmediatelyIfAtEnd: Boolean) {
        if (radioExtendJob?.isActive == true && !playImmediatelyIfAtEnd) return
        if (playImmediatelyIfAtEnd) radioExtendJob?.cancel()
        radioExtendJob = viewModelScope.launch {
            smartMoodDetector.setQueueRefreshing(true)
            playerManager.setMoodRadioStatus(
                active = playbackState.value.isMoodRadioActive || playImmediatelyIfAtEnd,
                refreshing = true
            )
            val mood = smartMoodDetector.state.value
            val currentQueue = playbackState.value.queue
            val exclusions = (currentQueue + sessionPlayedHistory.toList()).distinctBy { it.id }
            val likedIds = favoriteTracks.value.map { it.id }.toSet()
            val additions = runCatching {
                moodRadioEngine.extendQueueFromCompletedSeeds(
                    completedSeeds = completedFullListenTracks.toList(),
                    fallbackSeed = seedTrack,
                    mood = mood,
                    excludeTracks = exclusions,
                    queueTailTracks = currentQueue.takeLast(4),
                    likedTrackIds = likedIds,
                    targetCount = 10
                )
            }.getOrElse { emptyList() }

            if (additions.isNotEmpty()) {
                playerManager.appendTracksToQueue(additions)
                if (playImmediatelyIfAtEnd) {
                    val updatedQueue = playbackState.value.queue
                    val nextPlay = additions.firstOrNull()
                    if (nextPlay != null) {
                        playerManager.playTrack(nextPlay, updatedQueue)
                        playerManager.setMoodRadioStatus(active = true, refreshing = false)
                    }
                }
            } else {
                playerManager.setMoodRadioStatus(active = playbackState.value.isMoodRadioActive, refreshing = false)
            }
            smartMoodDetector.setQueueRefreshing(false)
        }
    }

    private fun refreshRemainingQueueForContextOrSkip(isSkipPivot: Boolean) {
        val anchorTrack = playbackState.value.currentTrack ?: return
        radioBuildJob?.cancel()
        radioExtendJob?.cancel()
        radioBuildJob = viewModelScope.launch {
            smartMoodDetector.setQueueRefreshing(true)
            playerManager.setMoodRadioStatus(active = true, refreshing = true)
            val mood = smartMoodDetector.state.value
            val likedIds = favoriteTracks.value.map { it.id }.toSet()
            val refreshed = runCatching {
                moodRadioEngine.refreshQueueForContextOrSkipPivot(
                    currentTrack = anchorTrack,
                    skippedTracks = recentSkippedTracks.toList(),
                    mood = mood,
                    excludeTracks = (sessionPlayedHistory.toList() + recentSkippedTracks.toList()).distinctBy { it.id },
                    likedTrackIds = likedIds,
                    isSkipPivot = isSkipPivot,
                    targetCount = 15
                )
            }.getOrElse { emptyList() }

            if (playbackState.value.currentTrack?.id == anchorTrack.id && refreshed.isNotEmpty()) {
                playerManager.replaceUpcomingQueueAfterCurrent(anchorTrack.id, refreshed)
            } else {
                playerManager.setMoodRadioStatus(active = playbackState.value.isMoodRadioActive, refreshing = false)
            }
            smartMoodDetector.setQueueRefreshing(false)
        }
    }

    fun togglePlayPause() = playerManager.togglePlayPause()

    fun retryCurrentTrack() = playerManager.retryCurrentTrack()

    fun playNextTrack(track: Track) = playerManager.playNext(track)

    fun addToQueue(track: Track) = playerManager.addToQueue(track)

    fun seekTo(positionMs: Long) = playerManager.seekTo(positionMs)

    fun skipNext() {
        val snapshot = playbackState.value
        val skippedTrack = snapshot.currentTrack
        val playedPosMs = snapshot.positionMs

        if (_radioDjBroadcastState.value.isSpeaking && !_radioDjBroadcastState.value.isMiniPodcast) {
            stopActiveDjBroadcast()
        }
        playerManager.skipNext()
        recordSkipAndCheckRoast()

        if (skippedTrack != null && playedPosMs < 20_000L) {
            smartMoodDetector.recordEarlySkip(playedPosMs)
            radioSessionStore.recordHardSkip(skippedTrack)
            recentSkippedTracks.addLast(skippedTrack)
            while (recentSkippedTracks.size > 6) {
                recentSkippedTracks.removeFirst()
            }
            consecutiveEarlySkips += 1
            if (consecutiveEarlySkips >= 2) {
                consecutiveEarlySkips = 0
                refreshRemainingQueueForContextOrSkip(isSkipPivot = true)
            }
        } else {
            consecutiveEarlySkips = 0
        }
        fullListenRecordedForTrackId = null
    }

    fun skipPrevious() {
        consecutiveEarlySkips = 0
        fullListenRecordedForTrackId = null
        if (_radioDjBroadcastState.value.isSpeaking && !_radioDjBroadcastState.value.isMiniPodcast) {
            stopActiveDjBroadcast()
        }
        playerManager.skipPrevious()
        recordSkipAndCheckRoast()
    }

    private fun currentUserHandle(): String =
        (_authState.value as? AuthState.Authenticated)?.profile?.username
            ?.trim()
            ?.removePrefix("@")
            ?.ifBlank { "nocty_user" }
            ?: "nocty_user"

    private fun observePlaybackVolumeForRoast() {
        viewModelScope.launch {
            while (true) {
                delay(3_000L)
                val currentTrack = playbackState.value.currentTrack
                if (playbackState.value.isPlaying && currentTrack != null) {
                    val am = getApplication<Application>().getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    val curVol = am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                    val maxVol = am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 1
                    val ratio = curVol.toFloat() / maxVol.toFloat()
                    val now = System.currentTimeMillis()
                    if (ratio >= 0.92f && now - lastVolumeRoastAtMs > 120_000L) {
                        lastVolumeRoastAtMs = now
                        triggerDynamicIslandRoast(
                            RoastTriggerType.MAX_VOLUME,
                            currentTrack,
                            repeatCount = 1
                        )
                    }
                }
            }
        }
    }

    private fun evaluatePlayTrackRoast(track: Track) {
        if (consecutiveTrackId == track.id) {
            consecutiveTrackCount += 1
        } else {
            consecutiveTrackId = track.id
            consecutiveTrackCount = 1
        }

        val normalizedArtist = track.artist.substringBefore(",").trim().lowercase()
        if (normalizedArtist.isNotBlank() && consecutiveArtistName == normalizedArtist) {
            consecutiveArtistCount += 1
        } else {
            consecutiveArtistName = normalizedArtist
            consecutiveArtistCount = 1
        }

        val hour24 = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val handle = currentUserHandle()
        val isLateNight = NoctyRoastEngine.isLateNightHour(hour24)
        val isSad = NoctyRoastEngine.isSadOrMellowTrack(track)

        when {
            consecutiveTrackCount >= 3 -> {
                val trigger = if (isLateNight && isSad) {
                    RoastTriggerType.MIDNIGHT_SAD_REPEAT
                } else {
                    RoastTriggerType.REPEAT_TRACK
                }
                _radioDjRoast.value = NoctyRoastEngine.buildRadioDjCard(
                    track = track,
                    triggerType = trigger,
                    repeatCount = consecutiveTrackCount,
                    username = handle
                )
                triggerDynamicIslandRoast(trigger, track, consecutiveTrackCount)
                maybeDispatchSnitch(trigger, track, consecutiveTrackCount)
            }
            consecutiveArtistCount >= 4 -> {
                _radioDjRoast.value = NoctyRoastEngine.buildRadioDjCard(
                    track = track,
                    triggerType = RoastTriggerType.ARTIST_MONOPOLY,
                    repeatCount = consecutiveArtistCount,
                    username = handle
                )
                triggerDynamicIslandRoast(RoastTriggerType.REPEAT_TRACK, track, consecutiveArtistCount)
                maybeDispatchSnitch(RoastTriggerType.ARTIST_MONOPOLY, track, consecutiveArtistCount)
            }
            isLateNight && isSad && consecutiveTrackCount >= 2 -> {
                triggerDynamicIslandRoast(RoastTriggerType.MIDNIGHT_SAD_REPEAT, track, consecutiveTrackCount)
                maybeDispatchSnitch(RoastTriggerType.MIDNIGHT_SAD_REPEAT, track, consecutiveTrackCount)
            }
        }
    }

    private fun recordSkipAndCheckRoast() {
        val now = System.currentTimeMillis()
        skipTimestampsMs.addLast(now)
        while (skipTimestampsMs.isNotEmpty() && now - skipTimestampsMs.first() > 15_000L) {
            skipTimestampsMs.removeFirst()
        }
        if (skipTimestampsMs.size >= 4 && now - lastSkipRoastAtMs > 25_000L) {
            lastSkipRoastAtMs = now
            val track = playbackState.value.currentTrack
            triggerDynamicIslandRoast(RoastTriggerType.RAPID_SKIP, track, skipTimestampsMs.size)
            if (track != null) {
                maybeDispatchSnitch(RoastTriggerType.RAPID_SKIP, track, skipTimestampsMs.size)
            }
        }
    }

    private fun triggerDynamicIslandRoast(
        triggerType: RoastTriggerType,
        track: Track?,
        repeatCount: Int
    ) {
        val reaction = NoctyRoastEngine.buildDynamicIslandReaction(
            triggerType = triggerType,
            track = track,
            repeatCount = repeatCount
        )
        _islandRoastReaction.value = reaction
        islandRoastDismissJob?.cancel()
        islandRoastDismissJob = viewModelScope.launch {
            delay(4_000L)
            _islandRoastReaction.value = null
        }
    }

    private fun maybeDispatchSnitch(
        triggerType: RoastTriggerType,
        track: Track,
        repeatCount: Int
    ) {
        if (!settings.value.snitchModeEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastSnitchPostedAtMs < 60_000L) return
        lastSnitchPostedAtMs = now

        val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
        val handle = currentUserHandle()
        val msgText = NoctyRoastEngine.buildSnitchText(
            triggerType = triggerType,
            handle = handle,
            track = track,
            repeatCount = repeatCount,
            isIndonesian = isIndo
        )
        viewModelScope.launch {
            preferencesRepository.postSnitchDmMessage(
                text = msgText,
                targetHandle = handle,
                attachedTrack = track
            )
            if (twinState.value.roomCode != null) {
                twinClient.postSnitchMessage(msgText, track)
            }
        }
    }

    fun makeRadioDjRoastSpicier() {
        _radioDjRoast.value = _radioDjRoast.value?.let { card ->
            card.copy(isSpicy = !card.isSpicy)
        }
    }

    fun dismissRadioDjRoast() {
        _radioDjRoast.value = null
    }

    fun dismissIslandRoast() {
        islandRoastDismissJob?.cancel()
        _islandRoastReaction.value = null
    }

    fun toggleSnitchMode(enabled: Boolean) {
        updateSettings { it.copy(snitchModeEnabled = enabled) }
    }

    fun triggerManualRoastCheck() {
        val current = playbackState.value.currentTrack ?: defaultQueue().firstOrNull() ?: return
        val handle = currentUserHandle()
        val hour24 = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val trigger = if (NoctyRoastEngine.isLateNightHour(hour24) && NoctyRoastEngine.isSadOrMellowTrack(current)) {
            RoastTriggerType.MIDNIGHT_SAD_REPEAT
        } else {
            RoastTriggerType.REPEAT_TRACK
        }
        val count = consecutiveTrackCount.coerceAtLeast(3)
        _radioDjRoast.value = NoctyRoastEngine.buildRadioDjCard(
            track = current,
            triggerType = trigger,
            repeatCount = count,
            username = handle
        )
        triggerDynamicIslandRoast(trigger, current, count)
        maybeDispatchSnitch(trigger, current, count)
    }

    private fun observeAiRadioDjListeningTimer() {
        viewModelScope.launch {
            while (true) {
                delay(5_000L)
                val pb = playbackState.value
                if (pb.isPlaying && pb.currentTrack != null) {
                    activeListeningSessionMs += 5_000L
                    // Trigger automatic 20-40s Mini-Podcast once after 25 minutes of listening
                    if (settings.value.aiRadioDjEnabled &&
                        !hasPlayedAutoMiniPodcastThisSession &&
                        activeListeningSessionMs >= 25L * 60L * 1000L &&
                        !_radioDjBroadcastState.value.isSpeaking &&
                        !_radioDjBroadcastState.value.isLoading
                    ) {
                        hasPlayedAutoMiniPodcastThisSession = true
                        launchMiniPodcastBroadcast()
                    }
                }
            }
        }
    }

    fun toggleAiRadioDj() {
        val nextEnabled = !settings.value.aiRadioDjEnabled
        updateSettings { it.copy(aiRadioDjEnabled = nextEnabled) }
        if (!nextEnabled) {
            stopActiveDjBroadcast()
        }
    }

    fun setRadioDjVoiceStyle(style: RadioDjVoiceStyle) {
        updateSettings { it.copy(aiRadioDjVoiceStyle = style) }
    }

    fun triggerManualMiniPodcast() {
        if (_radioDjBroadcastState.value.isLoading || _radioDjBroadcastState.value.isSpeaking) {
            stopActiveDjBroadcast()
            return
        }
        launchMiniPodcastBroadcast()
    }

    fun testRadioDjVoice() {
        if (_radioDjBroadcastState.value.isSpeaking || _radioDjBroadcastState.value.isLoading) {
            stopActiveDjBroadcast()
            return
        }
        djBroadcastJob?.cancel()
        djBroadcastJob = viewModelScope.launch {
            val s = settings.value
            val isIndo = s.language == NoctyLanguage.INDONESIAN
            _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(
                isLoading = true,
                isMiniPodcast = false,
                voiceStyle = s.aiRadioDjVoiceStyle,
                errorMessage = null
            )

            val asset = radioDjClient.prepareTestVoicePreview(
                displayName = currentDisplayNameForDj(),
                currentTrack = playbackState.value.currentTrack,
                voiceStyle = s.aiRadioDjVoiceStyle,
                isIndonesian = isIndo
            )

            if (asset == null) {
                _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(
                    isLoading = false,
                    isSpeaking = false,
                    errorMessage = if (isIndo) "Gagal memuat tes suara penyiar" else "Unable to preview host voice"
                )
                return@launch
            }

            _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(
                isLoading = false,
                isSpeaking = true,
                isMiniPodcast = false,
                subtitleText = asset.subtitleText,
                category = asset.category,
                sourceLabel = asset.sourceLabel,
                voiceStyle = s.aiRadioDjVoiceStyle,
                workerCallsUsedToday = asset.workerCallsUsedToday,
                workerCallsLimitPerDay = NoctyRadioDjClient.DAILY_WORKER_LIMIT,
                errorMessage = null
            )

            radioDjMixer.startBroadcast(
                audioFile = asset.audioFile,
                isMiniPodcast = false,
                voiceStyle = s.aiRadioDjVoiceStyle,
                onSetMusicDuckVolume = { vol -> playerManager.setBroadcastDuckVolume(vol) },
                onSpeakingStarted = {
                    _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(isSpeaking = true)
                },
                onFinished = {
                    _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(
                        isSpeaking = false,
                        isLoading = false,
                        subtitleText = ""
                    )
                }
            )
        }
    }

    fun stopActiveDjBroadcast() {
        djBroadcastJob?.cancel()
        djBroadcastJob = null
        radioDjMixer.stopBroadcast { vol -> playerManager.setBroadcastDuckVolume(vol) }
        _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(
            isSpeaking = false,
            isLoading = false,
            subtitleText = "",
            errorMessage = null
        )
    }

    private fun currentDisplayNameForDj(): String {
        val auth = _authState.value as? AuthState.Authenticated
        return auth?.profile?.displayName?.takeIf { it.isNotBlank() } ?: "Sobat NOCTY"
    }

    private fun launchTransitionDjBroadcast(currentTrack: Track) {
        djBroadcastJob?.cancel()
        djBroadcastJob = viewModelScope.launch {
            val s = settings.value
            val isIndo = s.language == NoctyLanguage.INDONESIAN
            val streak = (_authState.value as? AuthState.Authenticated)?.profile?.dailyStreak ?: 0
            val nextTrack = playerManager.currentUpcomingTrack()
            djBroadcastCounter += 1

            _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(
                isLoading = true,
                isMiniPodcast = false,
                voiceStyle = s.aiRadioDjVoiceStyle,
                errorMessage = null
            )

            val asset = radioDjClient.prepareTransitionBroadcast(
                displayName = currentDisplayNameForDj(),
                currentTrack = currentTrack,
                nextTrack = nextTrack,
                repeatCount = consecutiveTrackCount,
                dailyStreak = streak,
                voiceStyle = s.aiRadioDjVoiceStyle,
                isIndonesian = isIndo,
                emotionType = smartMoodDetector.state.value.emotionType
            )

            if (asset == null) {
                _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(
                    isLoading = false,
                    isSpeaking = false,
                    workerCallsUsedToday = radioDjClient.getWorkerCallsUsedToday()
                )
                return@launch
            }

            _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(
                isLoading = false,
                isSpeaking = true,
                isMiniPodcast = false,
                subtitleText = asset.subtitleText,
                category = asset.category,
                sourceLabel = asset.sourceLabel,
                voiceStyle = s.aiRadioDjVoiceStyle,
                workerCallsUsedToday = asset.workerCallsUsedToday,
                workerCallsLimitPerDay = NoctyRadioDjClient.DAILY_WORKER_LIMIT,
                errorMessage = null
            )

            radioDjMixer.startBroadcast(
                audioFile = asset.audioFile,
                isMiniPodcast = false,
                voiceStyle = s.aiRadioDjVoiceStyle,
                onSetMusicDuckVolume = { vol -> playerManager.setBroadcastDuckVolume(vol) },
                onSpeakingStarted = {
                    _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(isSpeaking = true)
                },
                onFinished = {
                    _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(
                        isSpeaking = false,
                        isLoading = false,
                        subtitleText = ""
                    )
                }
            )
        }
    }

    private fun launchMiniPodcastBroadcast() {
        djBroadcastJob?.cancel()
        djBroadcastJob = viewModelScope.launch {
            val s = settings.value
            val isIndo = s.language == NoctyLanguage.INDONESIAN
            val profile = (_authState.value as? AuthState.Authenticated)?.profile
            val streak = profile?.dailyStreak ?: 0
            val totalMins = profile?.listeningMinutes ?: 0
            val curTrack = playbackState.value.currentTrack

            _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(
                isLoading = true,
                isMiniPodcast = true,
                subtitleText = if (isIndo) "Menyiapkan Mini Podcast pribadi..." else "Preparing your personal Mini Podcast...",
                voiceStyle = s.aiRadioDjVoiceStyle,
                errorMessage = null
            )

            val asset = radioDjClient.prepareMiniPodcastRecap(
                displayName = currentDisplayNameForDj(),
                currentTrack = curTrack,
                playEvents = playHistoryEvents.value,
                totalListeningMinutes = totalMins,
                dailyStreak = streak,
                voiceStyle = s.aiRadioDjVoiceStyle,
                isIndonesian = isIndo
            )

            if (asset == null) {
                _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(
                    isLoading = false,
                    isSpeaking = false,
                    subtitleText = "",
                    errorMessage = if (isIndo) "Gagal memuat suara penyiar" else "Unable to synthesize host voice"
                )
                return@launch
            }

            _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(
                isLoading = false,
                isSpeaking = true,
                isMiniPodcast = true,
                subtitleText = asset.subtitleText,
                category = asset.category,
                sourceLabel = asset.sourceLabel,
                voiceStyle = s.aiRadioDjVoiceStyle,
                workerCallsUsedToday = asset.workerCallsUsedToday,
                workerCallsLimitPerDay = NoctyRadioDjClient.DAILY_WORKER_LIMIT,
                errorMessage = null
            )

            radioDjMixer.startBroadcast(
                audioFile = asset.audioFile,
                isMiniPodcast = true,
                voiceStyle = s.aiRadioDjVoiceStyle,
                onSetMusicDuckVolume = { vol -> playerManager.setBroadcastDuckVolume(vol) },
                onSpeakingStarted = {
                    _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(isSpeaking = true)
                },
                onFinished = {
                    _radioDjBroadcastState.value = _radioDjBroadcastState.value.copy(
                        isSpeaking = false,
                        isLoading = false,
                        subtitleText = ""
                    )
                }
            )
        }
    }

    fun toggleShuffle() = playerManager.toggleShuffle()

    fun cycleRepeatMode() = playerManager.cycleRepeatMode()

    fun setSleepTimer(minutes: Int?, endOfTrack: Boolean = false) =
        playerManager.setSleepTimer(minutes, endOfTrack)

    fun applyEqPreset(preset: EqPreset) = playerManager.applyEqPreset(preset)

    fun updateEqBand(index: Int, db: Float) = playerManager.updateEqBand(index, db)

    fun setPlaybackSpeed(speed: Float) = playerManager.setPlaybackSpeed(speed)

    fun setPitchLock(enabled: Boolean) {
        playerManager.setPitchLock(enabled)
        updateSettings { it.copy(defaultPitchLock = enabled) }
    }

    fun setBassBoost(strength: Int) = playerManager.setBassBoost(strength)

    fun setReverbPreset(preset: Int) = playerManager.setReverbPreset(preset)

    fun setLoudnessGain(gainMb: Int) = playerManager.setLoudnessGain(gainMb)

    fun setPlaybackSpeedAndPitch(speed: Float, pitch: Float, reverbPreset: Int = 0) {
        playerManager.setPlaybackSpeedAndPitch(speed = speed, pitch = pitch, pitchLock = false)
        playerManager.setReverbPreset(reverbPreset)
    }

    fun applyStudioPreset(mode: String) {
        when (mode) {
            "slowed_reverb" -> {
                playerManager.setPlaybackSpeedAndPitch(speed = 0.85f, pitch = 0.92f, pitchLock = false)
                playerManager.setReverbPreset(3)
                playerManager.setBassBoost(320)
                playerManager.applyEqPreset(EqPreset.LATE_NIGHT)
            }
            "sped_up" -> {
                playerManager.setPlaybackSpeedAndPitch(speed = 1.20f, pitch = 1.08f, pitchLock = false)
                playerManager.setReverbPreset(0)
                playerManager.setBassBoost(180)
                playerManager.applyEqPreset(EqPreset.ELECTRONIC)
            }
            "nightcore" -> {
                playerManager.setPlaybackSpeedAndPitch(speed = 1.25f, pitch = 1.15f, pitchLock = false)
                playerManager.setReverbPreset(0)
                playerManager.setBassBoost(240)
                playerManager.applyEqPreset(EqPreset.ELECTRONIC)
            }
            else -> {
                playerManager.setPlaybackSpeedAndPitch(speed = 1.0f, pitch = 1.0f, pitchLock = true)
                playerManager.setReverbPreset(0)
                playerManager.setBassBoost(0)
                playerManager.setLoudnessGain(0)
                playerManager.applyEqPreset(EqPreset.FLAT)
            }
        }
    }

    fun toggleAmbientLayer(type: AmbientLayerType) = ambientEngine.toggleLayer(type)

    fun setAmbientLayerVolume(type: AmbientLayerType, volume: Float) =
        ambientEngine.setLayerVolume(type, volume)

    fun muteAllAmbient() = ambientEngine.muteAll()

    fun triggerNotificationMorphPreview() {
        val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
        val durationMs = settings.value.dynamicIslandNotifDuration.durationMs
        NoctyOverlayStateBridge.pushIncomingNotification(
            sender = "Nocty Twin • @sena_nocty",
            message = if (isIndo) {
                "Mengajak dengar bareng & mengirim pulse ❤️"
            } else {
                "Invited you to listen together & sent ❤️"
            }
        )
        if (durationMs != null) {
            viewModelScope.launch {
                delay(durationMs)
                NoctyOverlayStateBridge.clearIncomingNotification()
            }
        }
    }

    fun dismissNotificationMorph() {
        NoctyOverlayStateBridge.clearIncomingNotification()
    }

    fun loadMvStreamsForCurrentTrack() = playerManager.loadMvStreamsForCurrentTrack()

    fun cycleMvSource() = playerManager.cycleMvSource()

    fun pauseAudioForMv() = playerManager.pauseOnly()

    fun vibeShuffle() {
        val pool = defaultQueue().ifEmpty { _indonesiaHits.value + _globalTop50.value + _picksForYou.value }
            .distinctBy { it.id }
            .shuffled()
        if (pool.isNotEmpty()) {
            if (!playbackState.value.shuffleEnabled) {
                playerManager.toggleShuffle()
            }
            playerManager.playTrack(pool.first(), pool)
        }
    }

    fun adjustLyricOffset(deltaMs: Long) {
        val next = (_lyricOffsetMs.value + deltaMs).coerceIn(-10_000L, 10_000L)
        _lyricOffsetMs.value = next
        val trackId = playbackState.value.currentTrack?.id ?: return
        viewModelScope.launch {
            repository.saveLyricOffset(trackId, next)
        }
    }

    fun resetLyricOffset() {
        _lyricOffsetMs.value = 0L
        val trackId = playbackState.value.currentTrack?.id ?: return
        viewModelScope.launch {
            repository.saveLyricOffset(trackId, 0L)
        }
    }

    fun downloadTrackOffline(track: Track) {
        playerManager.downloadTrackForOffline(track)
    }

    fun saveLyricWhisper(trackId: String, whisper: String) {
        viewModelScope.launch {
            preferencesRepository.saveLyricWhisper(trackId, whisper)
        }
    }

    fun toggleFavorite(track: Track) {
        val isNowFavorite = favoriteTracks.value.none { it.id == track.id }
        radioSessionStore.recordLiked(track, isNowFavorite)
        viewModelScope.launch {
            val isGuest = (_authState.value as? AuthState.Authenticated)?.profile?.isGuest ?: true
            repository.toggleFavorite(track, isGuest)
        }
    }

    fun setLanguage(newLanguage: NoctyLanguage) {
        viewModelScope.launch { preferencesRepository.setLanguage(newLanguage) }
    }

    fun setThemeMode(mode: NoctyThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setAudioQuality(quality: AudioQuality) {
        playerManager.switchQualityAndReload(quality)
        viewModelScope.launch { preferencesRepository.setAudioQuality(quality) }
    }

    fun updateSettings(transform: (NoctySettingsState) -> NoctySettingsState) {
        val wasEnabled = settings.value.aiRadioDjEnabled
        val next = transform(settings.value)
        if (wasEnabled && !next.aiRadioDjEnabled) {
            stopActiveDjBroadcast()
        }
        viewModelScope.launch { preferencesRepository.updateSettings(transform) }
    }

    fun dismissPermissionPrompt() {
        updateSettings { it.copy(hasDismissedPermissionPrompt = true) }
    }

    fun applyPerformancePreset(mode: PerformancePresetMode) {
        val am = getApplication<Application>().getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val highTier = memInfo.totalMem >= 5_000_000_000L
        updateSettings { it.applyPerformancePreset(mode, recommendedHighTier = highTier) }
    }

    fun saveBenchmarkResult(fps: Int, recommendedMode: PerformancePresetMode) {
        updateSettings {
            it.copy(
                lastBenchmarkFps = fps,
                lastBenchmarkRecommendedMode = recommendedMode
            )
        }
    }

    fun setProfileActivityStatus(status: ProfileActivityStatus) {
        updateSettings { it.copy(profileActivityStatus = status) }
    }

    fun recordShazamRecognition(track: Track) {
        viewModelScope.launch {
            preferencesRepository.recordShazamMatch(track)
        }
    }

    fun selectActiveCritter(critterId: String) {
        if (critterId in critterState.value.unlockedCritterIds) {
            viewModelScope.launch { preferencesRepository.setActiveCritter(critterId) }
        }
    }

    fun openMysteryVinylCapsule() {
        val streak = (_authState.value as? AuthState.Authenticated)?.profile?.dailyStreak ?: 0
        viewModelScope.launch {
            val result = preferencesRepository.openVinylCapsule(streak)
            if (result != null) {
                _capsuleOutcome.value = result
            }
        }
    }

    fun dismissCapsuleOutcome() {
        _capsuleOutcome.value = null
    }

    fun markSlipShared() {
        viewModelScope.launch { preferencesRepository.markDailySlipShared() }
    }

    fun setActiveAppIcon(iconKey: String) {
        NoctyAppIconCatalog.switchLauncherIcon(getApplication(), iconKey)
        updateSettings { it.copy(activeAppIconKey = iconKey) }
    }

    fun checkForAppUpdatesIfDue() {
        if (hasCheckedStartupUpdate) return
        hasCheckedStartupUpdate = true
        viewModelScope.launch {
            NoctyUpdateChecker.checkForUpdatesIfDue(getApplication(), force = false)
                .onSuccess { info ->
                    _appUpdateInfo.value = info
                    if (info.isUpdateAvailable) {
                        if (dismissedUpdateVersionInSession != info.latestVersion) {
                            _showUpdatePromptDialog.value = true
                        }
                        if (settings.value.updateNotificationsEnabled) {
                            dispatchUpdateNotifications(info)
                        }
                    }
                }
        }
    }

    fun checkForAppUpdatesOnResume() {
        viewModelScope.launch {
            NoctyUpdateChecker.checkForUpdatesIfDue(getApplication(), force = false)
                .onSuccess { info ->
                    _appUpdateInfo.value = info
                    if (info.isUpdateAvailable && settings.value.updateNotificationsEnabled) {
                        dispatchUpdateNotifications(info)
                    }
                }
        }
    }

    fun checkForAppUpdates(openDialogIfAvailable: Boolean = true) {
        viewModelScope.launch {
            _appUpdateChecking.value = true
            NoctyUpdateChecker.checkForUpdatesIfDue(getApplication(), force = true)
                .onSuccess { info ->
                    _appUpdateInfo.value = info
                    if (info.isUpdateAvailable) {
                        if (openDialogIfAvailable) {
                            _showUpdatePromptDialog.value = true
                        }
                        if (settings.value.updateNotificationsEnabled) {
                            dispatchUpdateNotifications(info)
                        }
                    }
                }
            _appUpdateChecking.value = false
        }
    }

    private suspend fun dispatchUpdateNotifications(info: AppUpdateInfo) {
        if (!NoctyUpdateChecker.shouldNotifyNewRelease(getApplication(), info)) return
        val summary = NoctySystemNotificationManager.summarizeUpdateChangelog(info.changelog)
        socialStore.addNotification(
            InAppNotificationItem(
                id = "notif_update_${info.remoteVersionCode}_${info.latestVersion}",
                typeCode = NoctyNotificationType.APP_UPDATE.code,
                title = "NOCTY v${info.latestVersion} sudah tersedia!",
                body = summary,
                createdAtMs = System.currentTimeMillis(),
                isRead = false,
                deepLinkUri = "nocty://update-prompt"
            )
        )
        NoctySystemNotificationManager.showAppUpdateNotification(
            context = getApplication(),
            latestVersion = info.latestVersion,
            downloadUrl = info.downloadUrl,
            apkUrl = info.apkUrl,
            changelog = info.changelog
        )
        NoctyUpdateChecker.markVersionNotified(getApplication(), info.remoteVersionCode)
    }

    fun dismissUpdatePromptDialog() {
        dismissedUpdateVersionInSession = _appUpdateInfo.value?.latestVersion
        _showUpdatePromptDialog.value = false
    }

    fun startInAppUpdate() {
        val info = _appUpdateInfo.value ?: return
        _showUpdatePromptDialog.value = false
        InAppApkInstaller.startUpdateFlow(
            context = getApplication(),
            updateInfo = info,
            launchedFromBackgroundNotification = false
        )
    }

    fun refreshCacheSize() {
        viewModelScope.launch {
            _cacheSizeMb.value = repository.computeCacheSizeMb(getApplication())
        }
    }

    fun clearAllCaches() {
        viewModelScope.launch {
            repository.clearAllCaches(getApplication())
            playbackState.value.currentTrack?.id?.let { playerManager.markTrackOfflineCacheDeleted(it) }
            _cacheSizeMb.value = repository.computeCacheSizeMb(getApplication())
        }
    }

    fun toggleOfflineTrackPinned(trackId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val nowPinned = localLibraryRepository.toggleDownloadPinned(trackId)
            val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
            _spotifyAuthToast.value = if (nowPinned) {
                if (isIndo) "Lagu dikunci agar tidak terhapus otomatis." else "Track pinned & protected from auto-evict."
            } else {
                if (isIndo) "Kunci offline dilepas." else "Offline pin removed."
            }
        }
    }

    fun deleteOfflineTrack(trackId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val removed = localLibraryRepository.deleteDownloadRecordAndFile(trackId)
            if (removed) {
                playerManager.markTrackOfflineCacheDeleted(trackId)
                _cacheSizeMb.value = repository.computeCacheSizeMb(getApplication())
                val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
                _spotifyAuthToast.value = if (isIndo) "Unduhan offline dihapus." else "Offline download removed."
            }
        }
    }

    fun enforceOfflineStorageCap(showToastIfEvicted: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            val curSettings = settings.value
            val evicted = localLibraryRepository.enforceSmartStorageCapAndAutoEvict(
                quotaLimitBytes = curSettings.offlineStorageQuota.limitBytes,
                smartAutoEvictEnabled = curSettings.smartAutoEvictEnabled
            )
            if (evicted > 0) {
                playbackState.value.currentTrack?.id?.let { currentId ->
                    if (localLibraryRepository.getDownload(currentId) == null) {
                        playerManager.markTrackOfflineCacheDeleted(currentId)
                    }
                }
                _cacheSizeMb.value = repository.computeCacheSizeMb(getApplication())
                if (showToastIfEvicted) {
                    val isIndo = curSettings.language == NoctyLanguage.INDONESIAN
                    _spotifyAuthToast.value = if (isIndo) {
                        "Auto-Hapus Pintar membersihkan $evicted lagu lama sesuai kuota."
                    } else {
                        "Smart Auto-Evict cleaned $evicted older track(s) to fit quota."
                    }
                }
            }
        }
    }

    suspend fun searchCoverArtTracks(query: String): List<Track> {
        val clean = query.trim()
        if (clean.isBlank()) {
            return (_picksForYou.value + _indonesiaHits.value + _globalTop50.value)
                .distinctBy { it.id }
                .take(18)
        }
        return repository.searchTracks(clean)
    }

    fun syncCurrentTrackCoverAsProfileBg() {
        val cover = playbackState.value.currentTrack?.coverUrl ?: return
        updateSettings {
            it.copy(
                profileBackgroundMode = com.example.data.model.ProfileBackgroundMode.TRACK_COVER,
                profileCustomMediaUri = cover
            )
        }
    }

    fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        localAvatarUri: String?,
        moodTags: List<String>,
        moodStatus: String = "",
        externalLink: String = ""
    ) {
        viewModelScope.launch {
            val currentAuth = _authState.value as? AuthState.Authenticated ?: return@launch
            val updated = repository.updateProfile(
                current = currentAuth.profile,
                displayName = displayName,
                username = username,
                bio = bio,
                localAvatarUri = localAvatarUri,
                moodTags = moodTags,
                moodStatus = moodStatus,
                externalLink = externalLink
            )
            _authState.value = AuthState.Authenticated(updated)
        }
    }

    fun updateFullProfile(
        displayName: String,
        username: String,
        bio: String,
        moodStatus: String,
        externalLink: String = "",
        localAvatarUri: String?,
        moodTags: List<String>,
        profileBackgroundMode: com.example.data.model.ProfileBackgroundMode,
        profileCustomMediaUri: String?,
        profileBackgroundBlur: Float,
        profileBackgroundDim: Float,
        profileBackgroundMonochrome: Boolean
    ) {
        viewModelScope.launch {
            val currentAuth = _authState.value as? AuthState.Authenticated ?: return@launch
            val updated = repository.updateProfile(
                current = currentAuth.profile,
                displayName = displayName,
                username = username,
                bio = bio,
                localAvatarUri = localAvatarUri,
                moodTags = moodTags,
                moodStatus = moodStatus,
                externalLink = externalLink
            )
            _authState.value = AuthState.Authenticated(updated)
            preferencesRepository.updateSettings { s ->
                s.copy(
                    profileBackgroundMode = profileBackgroundMode,
                    profileCustomMediaUri = profileCustomMediaUri,
                    profileBackgroundBlur = profileBackgroundBlur,
                    profileBackgroundDim = profileBackgroundDim,
                    profileBackgroundMonochrome = profileBackgroundMonochrome
                )
            }
        }
    }

    fun addAvatarSticker(sticker: String) {
        val currentAuth = _authState.value as? AuthState.Authenticated ?: return
        val next = (listOf(sticker) + currentAuth.profile.avatarStickers).distinct().take(5)
        _authState.value = AuthState.Authenticated(currentAuth.profile.copy(avatarStickers = next))
        viewModelScope.launch { preferencesRepository.saveAvatarStickers(next) }
    }

    fun updateSpaceCard(cardId: String, transform: (SpaceCardItem) -> SpaceCardItem) {
        viewModelScope.launch {
            val updated = spaceCards.value.map { if (it.id == cardId) transform(it) else it }
            preferencesRepository.saveSpaceCards(updated)
        }
    }

    fun addStickerToSpaceCard(cardId: String, sticker: String) {
        updateSpaceCard(cardId) { card ->
            val next = (card.stickers + sticker).distinct().take(6)
            card.copy(stickers = next)
        }
    }

    fun buildRecapSummary(profile: UserProfile): RecapSummary {
        val topMood = profile.moodTags.firstOrNull() ?: "Tengah Malam"
        val topTrack = playbackState.value.currentTrack
            ?: favoriteTracks.value.firstOrNull()
            ?: recentEntries.value.firstOrNull()?.track
            ?: _indonesiaHits.value.firstOrNull()
        val topArtists = (recentEntries.value.map { it.track.artist } + favoriteTracks.value.map { it.artist })
            .distinct()
            .take(4)
        return RecapSummary(
            totalMinutes = profile.listeningMinutes,
            dailyStreak = profile.dailyStreak,
            twinFriends = profile.twinFriendsCount,
            topMood = topMood,
            topTrack = topTrack,
            topArtists = topArtists,
            auraHeadline = when (topMood.lowercase()) {
                "indie", "santai sore" -> "Sunlit Velvet"
                "fokus", "asia pop" -> "Prism Pulse"
                "patah hati" -> "Rainlight Echo"
                else -> "Midnight Liquid Aura"
            }
        )
    }

    // Nocty Twin actions
    fun refreshPublicTwinRooms() {
        viewModelScope.launch { twinClient.fetchPublicRooms(twinServerUrl.value) }
    }

    fun updateTwinServerUrl(url: String) {
        viewModelScope.launch { preferencesRepository.setTwinServerUrl(url) }
    }

    fun createTwinRoom(
        nickname: String,
        roomName: String,
        isPublic: Boolean = settings.value.defaultTwinRoomPublic
    ) {
        _isTwinRoomMinimized.value = false
        val cur = playbackState.value
        val profile = (_authState.value as? AuthState.Authenticated)?.profile
        val moodVibe = moodContextState.value.shortLabelId
            .replace(Regex("[^\\p{L}\\p{N} &+]"), "")
            .trim()
            .ifBlank { "Vibe Malam" }
        twinClient.createRoom(
            wsUrl = twinServerUrl.value,
            nickname = nickname,
            roomName = roomName,
            isPublic = isPublic,
            currentTrack = cur.currentTrack,
            isPlaying = cur.isPlaying,
            positionSec = cur.positionMs / 1000.0,
            critterId = critterState.value.activeCritterId,
            userId = profile?.id,
            avatarUrl = profile?.localAvatarUri?.takeIf { it.isNotBlank() } ?: profile?.avatarUrl,
            vibeTag = moodVibe,
            genreTag = cur.currentTrack?.album?.ifBlank { "Indie & R&B" } ?: "Indie & R&B",
            bio = "Dengar bareng secara langsung di NOCTY"
        )
    }

    fun joinTwinRoom(code: String, nickname: String) {
        _isTwinRoomMinimized.value = false
        val profile = (_authState.value as? AuthState.Authenticated)?.profile
        twinClient.joinRoom(
            wsUrl = twinServerUrl.value,
            code = code,
            nickname = nickname,
            critterId = critterState.value.activeCritterId,
            userId = profile?.id,
            avatarUrl = profile?.localAvatarUri?.takeIf { it.isNotBlank() } ?: profile?.avatarUrl
        )
    }

    fun leaveOrEndTwinRoom() {
        _isTwinRoomMinimized.value = false
        twinClient.leaveOrEndRoom()
    }

    fun toggleTwinVoiceJoin() = twinClient.toggleJoinVoiceChat()

    fun toggleTwinVoiceMute() = twinClient.toggleVoiceMute()

    fun setTwinVoiceSpeaking(speaking: Boolean) = twinClient.setVoiceSpeaking(speaking)

    fun sendTwinChat(text: String) = twinClient.sendChat(text)

    fun sendTwinPulse(emoji: String = "❤️") = twinClient.sendHeartPulse(emoji)

    fun queueCurrentToTwin() {
        val track = playbackState.value.currentTrack ?: _indonesiaHits.value.firstOrNull() ?: return
        twinClient.addTrackToQueue(track)
    }

    fun syncPlaybackToTwin() {
        val cur = playbackState.value
        twinClient.sendPlaybackSync(cur.currentTrack, cur.isPlaying, cur.positionMs / 1000.0)
    }

    fun approveTwinQueueItem(queueId: String) = twinClient.approveQueueItem(queueId)

    fun rejectTwinQueueItem(queueId: String) = twinClient.rejectQueueItem(queueId)

    fun updateTwinPresence(status: TwinPresenceStatus) = twinClient.updatePresence(status)

    fun openDmWithRoomHost(room: com.example.data.model.TwinPublicRoomSummary) {
        viewModelScope.launch {
            val hostId = room.hostId.ifBlank { "host_${room.hostName.lowercase().replace(Regex("[^a-z0-9]"), "_")}" }
            val current = dmThreads.value
            val existing = current.firstOrNull {
                it.friendId == hostId || it.friendName.equals(room.hostName, ignoreCase = true)
            }
            val targetId = if (existing != null) {
                existing.friendId
            } else {
                val trackObj = if (!room.currentTrackTitle.isNullOrBlank()) {
                    Track(
                        id = "room_${room.code}",
                        title = room.currentTrackTitle,
                        artist = room.currentTrackArtist.orEmpty().ifBlank { room.hostName },
                        album = room.name,
                        coverUrl = room.currentTrackCover
                    )
                } else null
                val newThread = DmFriendThread(
                    friendId = hostId,
                    friendName = room.hostName,
                    friendHandle = room.hostName.lowercase().replace(Regex("[^a-z0-9_]"), "").ifBlank { "host" },
                    friendAvatarUrl = room.hostAvatarUrl,
                    friendTierNumber = 4,
                    nowPlayingText = room.currentTrackTitle ?: room.name,
                    nowPlayingTrack = trackObj,
                    critterId = room.hostCritterId,
                    messages = emptyList(),
                    unreadCount = 0
                )
                preferencesRepository.saveDmThreads(listOf(newThread) + current)
                hostId
            }
            _requestedDmFriendId.value = targetId
        }
    }

    // Dual-Deck Audio Transition & Automix Configuration
    fun setTransitionMode(mode: TransitionMode) {
        updateSettings { it.copy(transitionMode = mode) }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        updateSettings { it.copy(crossfadeSeconds = seconds.coerceIn(1, 12)) }
    }

    // Encrypted Music Service Connector (Spotify & YouTube Music) + Playlist Importer
    fun isEncryptedVaultReady(): Boolean = encryptedSessionStore.isHardwareVaultReady()

    fun connectMusicService(
        service: ConnectedMusicService,
        cookieOrToken: String,
        accountLabel: String
    ) {
        viewModelScope.launch {
            val initialState = ServiceConnectionState(
                service = service,
                isConnected = true,
                accountLabel = accountLabel.ifBlank { "${service.title} User" },
                lastSyncedAtMs = System.currentTimeMillis(),
                playlists = emptyList()
            )
            setServiceState(service, initialState)
            if (service == ConnectedMusicService.SPOTIFY) {
                val res = spotifyImportManager.fetchConnectedAccountLibrary(
                    tokenOrCookie = cookieOrToken,
                    preferredAccountLabel = accountLabel,
                    authMode = "web_session"
                )
                res.onSuccess { lib ->
                    encryptedSessionStore.saveSession(
                        service = ConnectedMusicService.SPOTIFY,
                        accountLabel = lib.accountLabel,
                        cookieOrToken = lib.tokenResult.accessToken,
                        playlists = lib.playlists,
                        refreshToken = lib.tokenResult.refreshToken,
                        expiresAtMs = lib.tokenResult.expiresAtMs,
                        authMode = lib.tokenResult.authMode
                    )
                    setServiceState(
                        ConnectedMusicService.SPOTIFY,
                        encryptedSessionStore.loadSessionState(ConnectedMusicService.SPOTIFY)
                    )
                    _spotifyAuthToast.value = "Spotify tersambung! ${lib.playlists.size} playlist disinkronkan."
                }.onFailure { err ->
                    val fallback = playlistImporter.fetchSessionPlaylists(service, cookieOrToken)
                    encryptedSessionStore.saveSession(
                        service = service,
                        accountLabel = initialState.accountLabel,
                        cookieOrToken = cookieOrToken,
                        playlists = fallback
                    )
                    setServiceState(service, encryptedSessionStore.loadSessionState(service))
                    _spotifyAuthToast.value = err.message ?: "Sesi Spotify tersambung."
                }
            } else {
                val playlists = playlistImporter.fetchSessionPlaylists(service, cookieOrToken)
                encryptedSessionStore.saveSession(
                    service = service,
                    accountLabel = initialState.accountLabel,
                    cookieOrToken = cookieOrToken,
                    playlists = playlists
                )
                setServiceState(service, encryptedSessionStore.loadSessionState(service))
                _spotifyAuthToast.value = "${service.title} tersambung! ${playlists.size} playlist disinkronkan."
            }
        }
    }

    fun completeSpotifyOAuthCallback(uri: Uri) {
        val error = uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            _spotifyAuthToast.value = "Login Spotify dibatalkan: $error"
            return
        }
        val code = uri.getQueryParameter("code") ?: return
        val state = uri.getQueryParameter("state")
        viewModelScope.launch {
            val tokenRes = spotifyImportManager.exchangePkceCodeForToken(
                context = getApplication(),
                code = code,
                returnedState = state
            )
            tokenRes.onFailure { err ->
                _spotifyAuthToast.value = err.message ?: "Gagal menukar kode OAuth Spotify."
            }.onSuccess { tok ->
                val libRes = spotifyImportManager.fetchConnectedAccountLibrary(
                    tokenOrCookie = tok.accessToken,
                    preferredAccountLabel = "Spotify",
                    refreshToken = tok.refreshToken,
                    expiresAtMs = tok.expiresAtMs,
                    authMode = tok.authMode
                )
                libRes.onSuccess { lib ->
                    encryptedSessionStore.saveSession(
                        service = ConnectedMusicService.SPOTIFY,
                        accountLabel = lib.accountLabel,
                        cookieOrToken = tok.accessToken,
                        playlists = lib.playlists,
                        refreshToken = tok.refreshToken,
                        expiresAtMs = tok.expiresAtMs,
                        authMode = "oauth_pkce",
                        avatarUrl = lib.avatarUrl
                    )
                    setServiceState(
                        ConnectedMusicService.SPOTIFY,
                        encryptedSessionStore.loadSessionState(ConnectedMusicService.SPOTIFY)
                    )
                    _spotifyAuthToast.value = "Spotify tersambung (${lib.accountLabel}) • ${lib.playlists.size} playlist."
                }.onFailure { err ->
                    encryptedSessionStore.saveSession(
                        service = ConnectedMusicService.SPOTIFY,
                        accountLabel = "Spotify User",
                        cookieOrToken = tok.accessToken,
                        playlists = emptyList(),
                        refreshToken = tok.refreshToken,
                        expiresAtMs = tok.expiresAtMs,
                        authMode = "oauth_pkce"
                    )
                    setServiceState(
                        ConnectedMusicService.SPOTIFY,
                        encryptedSessionStore.loadSessionState(ConnectedMusicService.SPOTIFY)
                    )
                    _spotifyAuthToast.value = err.message ?: "Spotify tersambung."
                }
            }
        }
    }

    fun completeSpotifyWebViewSession(cookieHeader: String) {
        viewModelScope.launch {
            _playlistImportProgress.value = PlaylistImportProgress(
                isImporting = true,
                title = "Spotify",
                sourceService = ConnectedMusicService.SPOTIFY,
                statusMessage = "Memuat profil & daftar playlist Spotify kamu..."
            )
            val libRes = spotifyImportManager.fetchConnectedAccountLibrary(
                tokenOrCookie = cookieHeader,
                preferredAccountLabel = "Spotify",
                authMode = "web_session"
            )
            libRes.onSuccess { lib ->
                encryptedSessionStore.saveSession(
                    service = ConnectedMusicService.SPOTIFY,
                    accountLabel = lib.accountLabel,
                    cookieOrToken = cookieHeader,
                    playlists = lib.playlists,
                    authMode = "web_session",
                    avatarUrl = lib.avatarUrl
                )
                setServiceState(
                    ConnectedMusicService.SPOTIFY,
                    encryptedSessionStore.loadSessionState(ConnectedMusicService.SPOTIFY)
                )
                _playlistImportProgress.value = PlaylistImportProgress(
                    isImporting = false,
                    title = lib.accountLabel,
                    matchedCount = lib.playlists.size,
                    totalCount = lib.playlists.size,
                    sourceService = ConnectedMusicService.SPOTIFY,
                    statusMessage = "Terhubung sebagai ${lib.accountLabel} • ${lib.playlists.size} playlist siap disinkronkan"
                )
                _spotifyAuthToast.value = "Spotify tersambung (${lib.accountLabel}) • ${lib.playlists.size} playlist!"
            }.onFailure { err ->
                _playlistImportProgress.value = PlaylistImportProgress(
                    isImporting = false,
                    errorMessage = err.message ?: "Gagal membaca daftar playlist Spotify.",
                    sourceService = ConnectedMusicService.SPOTIFY
                )
                _spotifyAuthToast.value = err.message ?: "Gagal terhubung ke akun Spotify."
            }
        }
    }

    private fun autoResyncSavedSpotifyOnStartup() {
        viewModelScope.launch {
            val authMode = encryptedSessionStore.loadAuthMode(ConnectedMusicService.SPOTIFY)
            val storedCred = encryptedSessionStore.loadSessionToken(ConnectedMusicService.SPOTIFY)
            if ((authMode == "web_session" || authMode == "oauth_pkce") && !storedCred.isNullOrBlank()) {
                spotifyImportManager.fetchConnectedAccountLibrary(
                    tokenOrCookie = storedCred,
                    preferredAccountLabel = _spotifyConnection.value.accountLabel,
                    refreshToken = encryptedSessionStore.loadRefreshToken(ConnectedMusicService.SPOTIFY),
                    expiresAtMs = encryptedSessionStore.loadTokenExpiresAtMs(ConnectedMusicService.SPOTIFY),
                    authMode = authMode
                ).onSuccess { lib ->
                    encryptedSessionStore.saveSession(
                        service = ConnectedMusicService.SPOTIFY,
                        accountLabel = lib.accountLabel,
                        cookieOrToken = lib.tokenResult.accessToken,
                        playlists = lib.playlists,
                        refreshToken = lib.tokenResult.refreshToken,
                        expiresAtMs = lib.tokenResult.expiresAtMs,
                        authMode = lib.tokenResult.authMode,
                        avatarUrl = lib.avatarUrl
                    )
                    setServiceState(
                        ConnectedMusicService.SPOTIFY,
                        encryptedSessionStore.loadSessionState(ConnectedMusicService.SPOTIFY)
                    )
                }
            } else {
                val savedTargetUrl = encryptedSessionStore.loadTargetUrl(ConnectedMusicService.SPOTIFY)
                if (!savedTargetUrl.isNullOrBlank()) {
                    spotifyImportManager.syncViaCloudflareWorker(savedTargetUrl).onSuccess { res ->
                        encryptedSessionStore.saveSession(
                            service = ConnectedMusicService.SPOTIFY,
                            accountLabel = res.displayName,
                            cookieOrToken = "worker_sync:${res.userId}",
                            playlists = res.playlists,
                            authMode = "spotify_unlimited_sync",
                            avatarUrl = res.avatarUrl,
                            targetUrl = res.targetUrl
                        )
                        setServiceState(
                            ConnectedMusicService.SPOTIFY,
                            encryptedSessionStore.loadSessionState(ConnectedMusicService.SPOTIFY)
                        )
                    }
                }
            }
            autoSyncKeepSyncedPlaylistsIfDue()
        }
    }

    private suspend fun autoSyncKeepSyncedPlaylistsIfDue() {
        val now = System.currentTimeMillis()
        val oneDayMs = 24L * 60L * 60L * 1000L
        val duePlaylists = preferencesRepository.playlistsFlow.first().filter { pl ->
            pl.keepSynced &&
                !pl.sourcePlaylistId.isNullOrBlank() &&
                !pl.sourcePlatform.isNullOrBlank() &&
                (now - (pl.lastSyncedAtMs ?: 0L)) >= oneDayMs
        }
        for (pl in duePlaylists) {
            runCatching { performResyncUserPlaylist(pl, silent = true) }
        }
    }

    fun syncSpotifyWithLink(rawUrl: String, silent: Boolean = false) {
        importJob?.cancel()
        importJob = viewModelScope.launch {
            if (!silent) {
                _playlistImportProgress.value = PlaylistImportProgress(
                    isImporting = true,
                    title = "Menyinkronkan Spotify...",
                    matchedCount = 0,
                    totalCount = 0,
                    sourceService = ConnectedMusicService.SPOTIFY,
                    statusMessage = "Menghubungkan ke Spotify Sync..."
                )
            }
            val syncRes = spotifyImportManager.syncViaCloudflareWorker(rawUrl) { fetched, total, title, status ->
                if (!silent) {
                    _playlistImportProgress.value = PlaylistImportProgress(
                        isImporting = true,
                        title = title,
                        matchedCount = fetched,
                        totalCount = total.coerceAtLeast(fetched),
                        sourceService = ConnectedMusicService.SPOTIFY,
                        statusMessage = status
                    )
                }
            }
            syncRes.onFailure { err ->
                if (!silent) {
                    _playlistImportProgress.value = PlaylistImportProgress(
                        isImporting = false,
                        errorMessage = err.message ?: "Gagal menyinkronkan profil/playlist Spotify.",
                        sourceService = ConnectedMusicService.SPOTIFY
                    )
                }
            }.onSuccess { res ->
                val existingPlaylists = _spotifyConnection.value.playlists
                val mergedPlaylists = (res.playlists + existingPlaylists).distinctBy { it.id }
                encryptedSessionStore.saveSession(
                    service = ConnectedMusicService.SPOTIFY,
                    accountLabel = res.displayName,
                    cookieOrToken = "worker_sync:${res.userId}",
                    playlists = mergedPlaylists,
                    authMode = "spotify_unlimited_sync",
                    avatarUrl = res.avatarUrl,
                    targetUrl = res.targetUrl
                )
                setServiceState(
                    ConnectedMusicService.SPOTIFY,
                    encryptedSessionStore.loadSessionState(ConnectedMusicService.SPOTIFY)
                )
                if (!silent) {
                    _playlistImportProgress.value = PlaylistImportProgress(
                        isImporting = false,
                        title = res.featuredPlaylistTitle,
                        matchedCount = res.featuredTracks.size,
                        totalCount = res.totalReported.coerceAtLeast(res.featuredTracks.size),
                        previewTracks = res.featuredTracks,
                        sourceService = ConnectedMusicService.SPOTIFY,
                        statusMessage = "Profil ${res.displayName}: ${res.playlists.size} playlist & ${res.featuredTracks.size} lagu tersinkron!"
                    )
                    _spotifyAuthToast.value = "Spotify tersinkron (${res.displayName}) • ${res.playlists.size} playlist"
                }
            }
        }
    }

    fun resyncMusicService(service: ConnectedMusicService) {
        when (service) {
            ConnectedMusicService.SPOTIFY -> {
                val authMode = encryptedSessionStore.loadAuthMode(ConnectedMusicService.SPOTIFY)
                val tokenOrCookie = encryptedSessionStore.loadSessionToken(ConnectedMusicService.SPOTIFY)
                if ((authMode == "web_session" || authMode == "oauth_pkce") && !tokenOrCookie.isNullOrBlank()) {
                    viewModelScope.launch {
                        _playlistImportProgress.value = PlaylistImportProgress(
                            isImporting = true,
                            title = "Spotify",
                            sourceService = ConnectedMusicService.SPOTIFY,
                            statusMessage = "Menyegarkan daftar playlist Spotify..."
                        )
                        spotifyImportManager.fetchConnectedAccountLibrary(
                            tokenOrCookie = tokenOrCookie,
                            preferredAccountLabel = _spotifyConnection.value.accountLabel,
                            refreshToken = encryptedSessionStore.loadRefreshToken(ConnectedMusicService.SPOTIFY),
                            expiresAtMs = encryptedSessionStore.loadTokenExpiresAtMs(ConnectedMusicService.SPOTIFY),
                            authMode = authMode
                        ).onSuccess { lib ->
                            encryptedSessionStore.saveSession(
                                service = ConnectedMusicService.SPOTIFY,
                                accountLabel = lib.accountLabel,
                                cookieOrToken = lib.tokenResult.accessToken,
                                playlists = lib.playlists,
                                refreshToken = lib.tokenResult.refreshToken,
                                expiresAtMs = lib.tokenResult.expiresAtMs,
                                authMode = lib.tokenResult.authMode,
                                avatarUrl = lib.avatarUrl
                            )
                            setServiceState(
                                ConnectedMusicService.SPOTIFY,
                                encryptedSessionStore.loadSessionState(ConnectedMusicService.SPOTIFY)
                            )
                            _playlistImportProgress.value = PlaylistImportProgress(
                                isImporting = false,
                                title = lib.accountLabel,
                                matchedCount = lib.playlists.size,
                                totalCount = lib.playlists.size,
                                sourceService = ConnectedMusicService.SPOTIFY,
                                statusMessage = "${lib.playlists.size} playlist Spotify disegarkan"
                            )
                            _spotifyAuthToast.value = "Spotify disegarkan • ${lib.playlists.size} playlist."
                        }.onFailure { err ->
                            _playlistImportProgress.value = PlaylistImportProgress(
                                isImporting = false,
                                errorMessage = err.message ?: "Sesi Spotify berakhir. Hubungkan ulang akun Spotify.",
                                sourceService = ConnectedMusicService.SPOTIFY
                            )
                        }
                    }
                } else {
                    val targetUrl = encryptedSessionStore.loadTargetUrl(ConnectedMusicService.SPOTIFY)
                    if (!targetUrl.isNullOrBlank()) {
                        syncSpotifyWithLink(targetUrl, silent = false)
                    } else {
                        _spotifyAuthToast.value = "Hubungkan akun Spotify untuk menyinkronkan playlist."
                    }
                }
            }
            ConnectedMusicService.YOUTUBE_MUSIC -> {
                val token = encryptedSessionStore.loadSessionToken(ConnectedMusicService.YOUTUBE_MUSIC)
                if (!token.isNullOrBlank() && !token.startsWith("custom_tab:") && !token.startsWith("callback:")) {
                    completeYtMusicOAuthAuthorization(token)
                } else {
                    _spotifyAuthToast.value = "Hubungkan ulang Google OAuth untuk menyinkronkan YouTube Music."
                }
            }
        }
    }

    fun completeYtMusicOAuthAuthorization(accessToken: String) {
        viewModelScope.launch {
            _playlistImportProgress.value = PlaylistImportProgress(
                isImporting = true,
                title = "YouTube Music",
                sourceService = ConnectedMusicService.YOUTUBE_MUSIC,
                statusMessage = "Mengambil profil & playlist dari YouTube Data API v3..."
            )
            val res = ytMusicOAuthManager.fetchConnectedAccountLibrary(accessToken)
            res.onFailure { err ->
                _playlistImportProgress.value = PlaylistImportProgress(
                    isImporting = false,
                    errorMessage = err.message ?: "Gagal membaca playlist YouTube Music.",
                    sourceService = ConnectedMusicService.YOUTUBE_MUSIC
                )
                _spotifyAuthToast.value = err.message ?: "Gagal terhubung ke YouTube Music."
            }.onSuccess { lib ->
                encryptedSessionStore.saveSession(
                    service = ConnectedMusicService.YOUTUBE_MUSIC,
                    accountLabel = lib.accountLabel,
                    cookieOrToken = lib.accessToken,
                    playlists = lib.playlists,
                    expiresAtMs = System.currentTimeMillis() + 3_500_000L,
                    authMode = "youtube_oauth_v3",
                    avatarUrl = lib.avatarUrl
                )
                setServiceState(
                    ConnectedMusicService.YOUTUBE_MUSIC,
                    encryptedSessionStore.loadSessionState(ConnectedMusicService.YOUTUBE_MUSIC)
                )
                _playlistImportProgress.value = PlaylistImportProgress(
                    isImporting = false,
                    title = lib.accountLabel,
                    matchedCount = lib.playlists.size,
                    totalCount = lib.playlists.size,
                    sourceService = ConnectedMusicService.YOUTUBE_MUSIC,
                    statusMessage = "Terhubung sebagai ${lib.accountLabel} • ${lib.playlists.size} playlist ditemukan"
                )
                _spotifyAuthToast.value = "YouTube Music tersambung (${lib.accountLabel}) • ${lib.playlists.size} playlist!"
            }
        }
    }

    fun reportYtMusicAuthFailure(message: String) {
        _spotifyAuthToast.value = message
        _playlistImportProgress.value = PlaylistImportProgress(
            isImporting = false,
            errorMessage = message,
            sourceService = ConnectedMusicService.YOUTUBE_MUSIC
        )
    }

    fun completeYtMusicCallback(uri: Uri) {
        val listId = uri.getQueryParameter("list")?.takeIf { it.isNotBlank() }
        if (!listId.isNullOrBlank()) {
            importPlaylistFromUrl("https://music.youtube.com/playlist?list=$listId")
        }
    }

    fun disconnectMusicService(service: ConnectedMusicService) {
        encryptedSessionStore.clearSession(service)
        setServiceState(service, ServiceConnectionState(service = service, isConnected = false))
    }

    private fun setServiceState(service: ConnectedMusicService, state: ServiceConnectionState) {
        when (service) {
            ConnectedMusicService.SPOTIFY -> _spotifyConnection.value = state
            ConnectedMusicService.YOUTUBE_MUSIC -> _ytMusicConnection.value = state
        }
    }

    fun startImportServicePlaylist(playlist: ServicePlaylist) {
        importJob?.cancel()
        importJob = viewModelScope.launch {
            val service = ConnectedMusicService.fromCode(playlist.serviceCode)
            val expectedTotal = playlist.totalTrackCount.takeIf { it > 0 } ?: playlist.trackStubs.size
            _playlistImportProgress.value = PlaylistImportProgress(
                isImporting = true,
                title = playlist.name,
                matchedCount = 0,
                totalCount = expectedTotal,
                previewTracks = playlist.matchedTracks,
                sourceService = service,
                statusMessage = "Menarik daftar lagu ${service.title}..."
            )

            if (service == ConnectedMusicService.SPOTIFY) {
                val res = spotifyImportManager.fetchConnectedPlaylistAllTracks(playlist) { fetched, total, title, status ->
                    _playlistImportProgress.value = PlaylistImportProgress(
                        isImporting = true,
                        title = title,
                        matchedCount = fetched,
                        totalCount = total.coerceAtLeast(fetched),
                        sourceService = ConnectedMusicService.SPOTIFY,
                        statusMessage = status
                    )
                }
                res.onFailure { err ->
                    if (playlist.matchedTracks.isNotEmpty()) {
                        _playlistImportProgress.value = PlaylistImportProgress(
                            isImporting = false,
                            title = playlist.name,
                            matchedCount = playlist.matchedTracks.size,
                            totalCount = playlist.matchedTracks.size,
                            previewTracks = playlist.matchedTracks,
                            sourceService = ConnectedMusicService.SPOTIFY,
                            statusMessage = "Siap disimpan (${playlist.matchedTracks.size} lagu)"
                        )
                    } else {
                        _playlistImportProgress.value = PlaylistImportProgress(
                            isImporting = false,
                            title = playlist.name,
                            errorMessage = err.message ?: "Gagal memuat playlist Spotify.",
                            sourceService = ConnectedMusicService.SPOTIFY
                        )
                    }
                }.onSuccess { tracks ->
                    val currentPlaylists = _spotifyConnection.value.playlists.map {
                        if (it.id == playlist.id) {
                            it.copy(
                                matchedTracks = tracks,
                                totalTrackCount = tracks.size,
                                subtitle = "${tracks.size} lagu • Spotify"
                            )
                        } else it
                    }
                    encryptedSessionStore.updatePlaylists(ConnectedMusicService.SPOTIFY, currentPlaylists)
                    setServiceState(
                        ConnectedMusicService.SPOTIFY,
                        encryptedSessionStore.loadSessionState(ConnectedMusicService.SPOTIFY)
                    )
                    _playlistImportProgress.value = PlaylistImportProgress(
                        isImporting = false,
                        title = playlist.name,
                        matchedCount = tracks.size,
                        totalCount = tracks.size,
                        previewTracks = tracks,
                        sourceService = ConnectedMusicService.SPOTIFY,
                        statusMessage = "Berhasil menarik ${tracks.size} lagu dari Spotify"
                    )
                }
                return@launch
            }

            // YouTube Music: fetch real playlistItems via YouTube Data API v3 when OAuth token is active
            val ytToken = encryptedSessionStore.loadSessionToken(ConnectedMusicService.YOUTUBE_MUSIC)
            if (!ytToken.isNullOrBlank() && playlist.id.startsWith("ytm_")) {
                val apiRes = ytMusicOAuthManager.fetchPlaylistTracks(playlist, ytToken) { fetched, total, title, status ->
                    _playlistImportProgress.value = PlaylistImportProgress(
                        isImporting = true,
                        title = title,
                        matchedCount = fetched,
                        totalCount = total.coerceAtLeast(fetched),
                        sourceService = ConnectedMusicService.YOUTUBE_MUSIC,
                        statusMessage = status
                    )
                }
                if (apiRes.isSuccess) {
                    val tracks = apiRes.getOrThrow()
                    val currentPlaylists = _ytMusicConnection.value.playlists.map {
                        if (it.id == playlist.id) {
                            it.copy(
                                matchedTracks = tracks,
                                totalTrackCount = tracks.size,
                                subtitle = "${tracks.size} lagu • YouTube Music"
                            )
                        } else it
                    }
                    encryptedSessionStore.updatePlaylists(ConnectedMusicService.YOUTUBE_MUSIC, currentPlaylists)
                    setServiceState(
                        ConnectedMusicService.YOUTUBE_MUSIC,
                        encryptedSessionStore.loadSessionState(ConnectedMusicService.YOUTUBE_MUSIC)
                    )
                    _playlistImportProgress.value = PlaylistImportProgress(
                        isImporting = false,
                        title = playlist.name,
                        matchedCount = tracks.size,
                        totalCount = tracks.size,
                        previewTracks = tracks,
                        sourceService = ConnectedMusicService.YOUTUBE_MUSIC,
                        statusMessage = "Berhasil memuat ${tracks.size} lagu dari YouTube Music"
                    )
                    return@launch
                } else if (playlist.matchedTracks.isEmpty() && playlist.trackStubs.isEmpty()) {
                    val err = apiRes.exceptionOrNull()
                    _playlistImportProgress.value = PlaylistImportProgress(
                        isImporting = false,
                        title = playlist.name,
                        errorMessage = err?.message ?: "Gagal memuat isi playlist YouTube Music.",
                        sourceService = ConnectedMusicService.YOUTUBE_MUSIC
                    )
                    return@launch
                }
            }

            val stubs = playlist.trackStubs
            val matched = if (playlist.matchedTracks.isNotEmpty()) {
                playlist.matchedTracks
            } else {
                playlistImporter.matchStubsInCatalog(stubs) { count, total, acc ->
                    _playlistImportProgress.value = PlaylistImportProgress(
                        isImporting = count < total,
                        title = playlist.name,
                        matchedCount = count,
                        totalCount = total,
                        previewTracks = acc,
                        sourceService = service,
                        statusMessage = "Menarik daftar lagu: $count / $total lagu..."
                    )
                }
            }
            val currentPlaylists = _ytMusicConnection.value.playlists.map {
                if (it.id == playlist.id) it.copy(matchedTracks = matched) else it
            }
            encryptedSessionStore.updatePlaylists(service, currentPlaylists)
            setServiceState(service, encryptedSessionStore.loadSessionState(service))
            _playlistImportProgress.value = PlaylistImportProgress(
                isImporting = false,
                title = playlist.name,
                matchedCount = matched.size,
                totalCount = stubs.size.coerceAtLeast(matched.size),
                previewTracks = matched,
                sourceService = service,
                statusMessage = "Berhasil memuat ${matched.size} lagu"
            )
        }
    }

    fun importPlaylistFromUrl(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            importJob?.cancel()
            importJob = viewModelScope.launch {
                val backupRes = PlaylistExportHelper.parseNoctyBackupJson(trimmed)
                backupRes.onSuccess { pl ->
                    _playlistImportProgress.value = PlaylistImportProgress(
                        isImporting = false,
                        title = pl.name,
                        matchedCount = pl.tracks.size,
                        totalCount = pl.tracks.size,
                        previewTracks = pl.tracks,
                        statusMessage = "Backup NOCTY siap disimpan (${pl.tracks.size} lagu)"
                    )
                }.onFailure { err ->
                    _playlistImportProgress.value = PlaylistImportProgress(
                        isImporting = false,
                        errorMessage = err.message ?: "Format backup JSON NOCTY tidak valid."
                    )
                }
            }
            return
        }

        val isSpotify = trimmed.contains("spotify.com", ignoreCase = true) ||
            trimmed.contains("spotify.link", ignoreCase = true) ||
            trimmed.startsWith("spotify:", ignoreCase = true)

        if (isSpotify) {
            syncSpotifyWithLink(trimmed, silent = false)
            return
        }

        importJob?.cancel()
        importJob = viewModelScope.launch {

            _playlistImportProgress.value = PlaylistImportProgress(
                isImporting = true,
                title = "Memindai tautan playlist...",
                matchedCount = 0,
                totalCount = 0,
                statusMessage = "Memindai tautan playlist..."
            )
            val parsed = playlistImporter.parseExternalPlaylistUrl(rawUrl)
            parsed.onFailure { err ->
                _playlistImportProgress.value = PlaylistImportProgress(
                    isImporting = false,
                    errorMessage = err.message ?: "Gagal membaca tautan playlist."
                )
            }.onSuccess { ext ->
                _playlistImportProgress.value = PlaylistImportProgress(
                    isImporting = true,
                    title = ext.title,
                    matchedCount = 0,
                    totalCount = ext.stubs.size,
                    sourceService = ext.sourceService,
                    statusMessage = "Menarik daftar lagu: 0 / ${ext.stubs.size} lagu..."
                )
                val matched = playlistImporter.matchStubsInCatalog(ext.stubs) { count, total, acc ->
                    _playlistImportProgress.value = PlaylistImportProgress(
                        isImporting = count < total,
                        title = ext.title,
                        matchedCount = count,
                        totalCount = total,
                        previewTracks = acc,
                        sourceService = ext.sourceService,
                        statusMessage = "Menarik daftar lagu: $count / $total lagu..."
                    )
                }
                _playlistImportProgress.value = PlaylistImportProgress(
                    isImporting = false,
                    title = ext.title,
                    matchedCount = matched.size,
                    totalCount = ext.stubs.size,
                    previewTracks = matched,
                    sourceService = ext.sourceService,
                    statusMessage = "Berhasil menarik ${matched.size} lagu"
                )
            }
        }
    }

    fun syncSelectedServicePlaylists(
        service: ConnectedMusicService,
        playlists: List<ServicePlaylist>,
        keepSynced: Boolean
    ) {
        if (playlists.isEmpty()) return
        importJob?.cancel()
        importJob = viewModelScope.launch {
            val totalPlaylists = playlists.size
            val allMatched = mutableListOf<Track>()
            val allUnmatched = mutableListOf<UnmatchedSyncTrack>()
            var totalAddedNew = 0
            var lastPlaylistId: String? = null
            var lastPlaylistTitle = playlists.lastOrNull()?.name ?: service.title

            for ((index, pl) in playlists.withIndex()) {
                val plNum = index + 1
                lastPlaylistTitle = pl.name
                _playlistImportProgress.value = PlaylistImportProgress(
                    isImporting = true,
                    title = if (totalPlaylists > 1) "${pl.name} ($plNum/$totalPlaylists)" else pl.name,
                    matchedCount = 0,
                    totalCount = pl.totalTrackCount.coerceAtLeast(0),
                    previewTracks = allMatched.toList(),
                    unmatchedTracks = allUnmatched.toList(),
                    sourceService = service,
                    statusMessage = "Menarik daftar lagu ${pl.name}...",
                    syncedPlaylistsCount = index,
                    totalPlaylistsCount = totalPlaylists
                )

                if (service == ConnectedMusicService.SPOTIFY) {
                    val rawTracksRes = spotifyImportManager.fetchConnectedPlaylistAllTracks(pl) { fetched, total, _, status ->
                        _playlistImportProgress.value = _playlistImportProgress.value.copy(
                            isImporting = true,
                            matchedCount = fetched,
                            totalCount = total.coerceAtLeast(fetched),
                            statusMessage = status
                        )
                    }
                    val rawTracks = rawTracksRes.getOrElse { err ->
                        if (pl.matchedTracks.isNotEmpty()) pl.matchedTracks else {
                            if (totalPlaylists == 1) {
                                _playlistImportProgress.value = PlaylistImportProgress(
                                    isImporting = false,
                                    title = pl.name,
                                    errorMessage = err.message ?: "Gagal memuat playlist Spotify.",
                                    sourceService = service
                                )
                                return@launch
                            }
                            emptyList()
                        }
                    }
                    if (rawTracks.isEmpty()) continue

                    val matchResult = playlistImporter.matchTracksToNoctyPlayable(
                        sourceTracks = rawTracks,
                        targetPlaylistId = pl.id,
                        targetPlaylistName = pl.name
                    ) { processed, total, statusMsg ->
                        _playlistImportProgress.value = _playlistImportProgress.value.copy(
                            isImporting = true,
                            matchedCount = processed,
                            totalCount = total,
                            statusMessage = if (totalPlaylists > 1) "[$plNum/$totalPlaylists] $statusMsg" else statusMsg
                        )
                    }

                    val cloudUserId = activeCloudUserIdOrNull()
                    val upsertRes = preferencesRepository.upsertSyncedPlaylist(
                        name = pl.name,
                        incomingTracks = matchResult.matchedTracks,
                        sourcePlaylistId = pl.id,
                        sourcePlatform = service.code,
                        sourceUrl = pl.sourceUrl,
                        coverUrl = pl.coverUrl ?: matchResult.matchedTracks.firstOrNull()?.coverUrl,
                        keepSynced = keepSynced,
                        pendingSync = cloudUserId != null,
                        ownerUserId = cloudUserId
                    )
                    repository.syncPlaylistToRoom(upsertRes.playlist)
                    if (cloudUserId != null) {
                        launch { playlistSyncRepository.pushPlaylistWithTracks(upsertRes.playlist) }
                    }
                    lastPlaylistId = upsertRes.playlist.id
                    totalAddedNew += upsertRes.addedTracksCount
                    allMatched.addAll(matchResult.matchedTracks)
                    allUnmatched.addAll(
                        matchResult.unmatchedTracks.map {
                            it.copy(
                                targetPlaylistId = upsertRes.playlist.id,
                                targetPlaylistName = upsertRes.playlist.name
                            )
                        }
                    )
                } else {
                    val ytToken = encryptedSessionStore.loadSessionToken(ConnectedMusicService.YOUTUBE_MUSIC)
                    val fetchedTracks = if (!ytToken.isNullOrBlank() && pl.id.startsWith("ytm_")) {
                        ytMusicOAuthManager.fetchPlaylistTracks(pl, ytToken) { fetched, total, _, status ->
                            _playlistImportProgress.value = _playlistImportProgress.value.copy(
                                isImporting = true,
                                matchedCount = fetched,
                                totalCount = total.coerceAtLeast(fetched),
                                statusMessage = if (totalPlaylists > 1) "[$plNum/$totalPlaylists] $status" else status
                            )
                        }.getOrElse { pl.matchedTracks }
                    } else if (pl.matchedTracks.isNotEmpty()) {
                        pl.matchedTracks
                    } else {
                        playlistImporter.matchStubsInCatalog(pl.trackStubs) { count, total, _ ->
                            _playlistImportProgress.value = _playlistImportProgress.value.copy(
                                isImporting = true,
                                matchedCount = count,
                                totalCount = total,
                                statusMessage = "Menyinkronkan $count / $total lagu..."
                            )
                        }
                    }
                    if (fetchedTracks.isEmpty()) {
                        if (totalPlaylists == 1) {
                            _playlistImportProgress.value = PlaylistImportProgress(
                                isImporting = false,
                                title = pl.name,
                                errorMessage = "Playlist '${pl.name}' kosong atau sesi YouTube Music perlu dihubungkan ulang.",
                                sourceService = service
                            )
                            return@launch
                        }
                        continue
                    }
                    val cloudUserId = activeCloudUserIdOrNull()
                    val upsertRes = preferencesRepository.upsertSyncedPlaylist(
                        name = pl.name,
                        incomingTracks = fetchedTracks,
                        sourcePlaylistId = pl.id,
                        sourcePlatform = service.code,
                        sourceUrl = pl.sourceUrl,
                        coverUrl = pl.coverUrl ?: fetchedTracks.firstOrNull()?.coverUrl,
                        keepSynced = keepSynced,
                        pendingSync = cloudUserId != null,
                        ownerUserId = cloudUserId
                    )
                    repository.syncPlaylistToRoom(upsertRes.playlist)
                    if (cloudUserId != null) {
                        launch { playlistSyncRepository.pushPlaylistWithTracks(upsertRes.playlist) }
                    }
                    lastPlaylistId = upsertRes.playlist.id
                    totalAddedNew += upsertRes.addedTracksCount
                    allMatched.addAll(fetchedTracks)
                }
            }

            val finalMatched = allMatched.distinctBy { it.videoId ?: it.id }
            val summaryTitle = if (totalPlaylists == 1) {
                lastPlaylistTitle
            } else {
                "$totalPlaylists Playlist Tersinkron"
            }
            val summaryStatus = buildString {
                append("Selesai: ${finalMatched.size} lagu siap diputar")
                if (totalAddedNew > 0) append(" (+$totalAddedNew baru)")
                if (allUnmatched.isNotEmpty()) append(" • ${allUnmatched.size} perlu cek manual")
            }
            _playlistImportProgress.value = PlaylistImportProgress(
                isImporting = false,
                title = summaryTitle,
                matchedCount = finalMatched.size,
                totalCount = finalMatched.size + allUnmatched.size,
                previewTracks = finalMatched,
                unmatchedTracks = allUnmatched,
                sourceService = service,
                statusMessage = summaryStatus,
                syncedPlaylistsCount = totalPlaylists,
                totalPlaylistsCount = totalPlaylists,
                lastSyncedUserPlaylistId = lastPlaylistId
            )
            _spotifyAuthToast.value = "$summaryTitle • $summaryStatus"
        }
    }

    fun resyncUserPlaylist(playlist: UserPlaylist) {
        if (playlist.sourcePlaylistId.isNullOrBlank() || playlist.sourcePlatform.isNullOrBlank()) return
        if (_resyncingPlaylistId.value == playlist.id) return
        viewModelScope.launch {
            _resyncingPlaylistId.value = playlist.id
            runCatching {
                performResyncUserPlaylist(playlist, silent = false)
            }.onFailure { err ->
                _spotifyAuthToast.value = err.message ?: "Gagal menyinkronkan ulang '${playlist.name}'."
            }
            _resyncingPlaylistId.value = null
        }
    }

    private suspend fun performResyncUserPlaylist(playlist: UserPlaylist, silent: Boolean) {
        val srcId = playlist.sourcePlaylistId ?: return
        val srcPlat = playlist.sourcePlatform ?: return
        val service = ConnectedMusicService.fromCode(srcPlat)
        val servicePl = ServicePlaylist(
            id = srcId,
            serviceCode = srcPlat,
            name = playlist.name,
            subtitle = "",
            coverUrl = playlist.coverUrl,
            isLikedCollection = srcId == "spotify_liked_songs" || srcId == "ytm_LM",
            sourceUrl = playlist.sourceUrl
        )
        val syncedTracks: List<Track> = if (service == ConnectedMusicService.SPOTIFY) {
            val raw = spotifyImportManager.fetchConnectedPlaylistAllTracks(servicePl) { _, _, _, _ -> }.getOrThrow()
            playlistImporter.matchTracksToNoctyPlayable(
                sourceTracks = raw,
                targetPlaylistId = playlist.id,
                targetPlaylistName = playlist.name
            ) { _, _, _ -> }.matchedTracks
        } else {
            val ytToken = encryptedSessionStore.loadSessionToken(ConnectedMusicService.YOUTUBE_MUSIC)
                ?: throw IllegalStateException("Hubungkan ulang akun Google / YT Music untuk sync ulang.")
            ytMusicOAuthManager.fetchPlaylistTracks(servicePl, ytToken) { _, _, _, _ -> }.getOrThrow()
        }
        val cloudUserId = activeCloudUserIdOrNull()
        val res = preferencesRepository.upsertSyncedPlaylist(
            name = playlist.name,
            incomingTracks = syncedTracks,
            sourcePlaylistId = srcId,
            sourcePlatform = srcPlat,
            sourceUrl = playlist.sourceUrl,
            coverUrl = playlist.coverUrl ?: syncedTracks.firstOrNull()?.coverUrl,
            keepSynced = playlist.keepSynced,
            existingPlaylistId = playlist.id,
            pendingSync = cloudUserId != null,
            ownerUserId = cloudUserId
        )
        repository.syncPlaylistToRoom(res.playlist)
        if (cloudUserId != null) {
            playlistSyncRepository.pushPlaylistWithTracks(res.playlist)
        }
        if (!silent) {
            _spotifyAuthToast.value = if (res.addedTracksCount > 0) {
                "Sync ulang '${playlist.name}': +${res.addedTracksCount} lagu baru ditambahkan!"
            } else {
                "Playlist '${playlist.name}' sudah paling baru (0 lagu baru)."
            }
        }
    }

    fun togglePlaylistKeepSynced(playlistId: String, keepSynced: Boolean) {
        viewModelScope.launch {
            val updated = preferencesRepository.setPlaylistKeepSynced(playlistId, keepSynced)
            if (updated != null) {
                repository.syncPlaylistToRoom(updated)
            }
        }
    }

    suspend fun searchManualRematchTracks(query: String): List<Track> =
        playlistImporter.searchManualMatchCandidates(query)

    fun resolveUnmatchedSyncTrack(unmatched: UnmatchedSyncTrack, chosenTrack: Track) {
        val cloudUserId = activeCloudUserIdOrNull()
        viewModelScope.launch {
            if (unmatched.targetPlaylistId.isNotBlank()) {
                val updated = preferencesRepository.addTrackToPlaylist(
                    playlistId = unmatched.targetPlaylistId,
                    track = chosenTrack,
                    pendingSync = cloudUserId != null,
                    ownerUserId = cloudUserId
                )
                if (updated != null) {
                    repository.syncPlaylistToRoom(updated)
                    if (cloudUserId != null) {
                        val pos = updated.tracks.indexOfFirst { it.id == chosenTrack.id }
                            .takeIf { it >= 0 } ?: (updated.tracks.size - 1).coerceAtLeast(0)
                        playlistSyncRepository.pushAddTrack(updated, chosenTrack, pos)
                    }
                }
            }
            val current = _playlistImportProgress.value
            val remaining = current.unmatchedTracks.filterNot { it.id == unmatched.id }
            val nextPreview = (current.previewTracks + chosenTrack).distinctBy { it.videoId ?: it.id }
            _playlistImportProgress.value = current.copy(
                matchedCount = nextPreview.size,
                previewTracks = nextPreview,
                unmatchedTracks = remaining,
                statusMessage = if (remaining.isEmpty()) {
                    "Semua lagu berhasil dicocokkan (${nextPreview.size} lagu)"
                } else {
                    "${nextPreview.size} cocok • ${remaining.size} tersisa"
                }
            )
            _spotifyAuthToast.value = "'${chosenTrack.title}' ditambahkan ke ${unmatched.targetPlaylistName.ifBlank { "playlist" }}!"
        }
    }

    fun importNoctyBackupJson(
        rawJson: String,
        onComplete: (Result<UserPlaylist>) -> Unit = {}
    ) {
        val cloudUserId = activeCloudUserIdOrNull()
        viewModelScope.launch {
            val parsed = PlaylistExportHelper.parseNoctyBackupJson(rawJson)
            parsed.onSuccess { pl ->
                val saved = preferencesRepository.createPlaylistWithTracks(
                    name = pl.name,
                    tracks = pl.tracks,
                    pendingSync = cloudUserId != null,
                    ownerUserId = cloudUserId
                )
                repository.syncPlaylistToRoom(saved)
                if (cloudUserId != null) {
                    playlistSyncRepository.pushPlaylistWithTracks(saved)
                        .onFailure { showPendingCloudSyncToast() }
                }
                _spotifyAuthToast.value = "Backup '${saved.name}' (${saved.tracks.size} lagu) berhasil diimpor!"
                onComplete(Result.success(saved))
            }.onFailure { err ->
                _spotifyAuthToast.value = err.message ?: "Gagal mengimpor file backup JSON."
                onComplete(Result.failure(err))
            }
        }
    }

    fun saveImportedPlaylistToLibrary(name: String, tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val cloudUserId = activeCloudUserIdOrNull()
        viewModelScope.launch {
            val saved = preferencesRepository.createPlaylistWithTracks(
                name = name,
                tracks = tracks,
                pendingSync = cloudUserId != null,
                ownerUserId = cloudUserId
            )
            repository.syncPlaylistToRoom(saved)
            if (cloudUserId != null) {
                playlistSyncRepository.pushPlaylistWithTracks(saved)
                    .onFailure { showPendingCloudSyncToast() }
            }
            _spotifyAuthToast.value = "Playlist '${saved.name}' (${saved.tracks.size} lagu) disimpan ke Koleksi!"
        }
    }

    fun clearImportProgress() {
        importJob?.cancel()
        _playlistImportProgress.value = PlaylistImportProgress()
    }

    private fun observeRealtimeDm() {
        viewModelScope.launch {
            val myId = (_authState.value as? AuthState.Authenticated)?.profile?.id
            if (!myId.isNullOrBlank() && myId != "guest") {
                supabaseTwinAndDmRepo.startDmRealtimeObserver(myId)
            }
            supabaseTwinAndDmRepo.dmEvents.collect { event ->
                val profile = (_authState.value as? AuthState.Authenticated)?.profile ?: return@collect
                val myUserId = profile.id
                val dto = event.dto
                val peerId = if (dto.senderId == myUserId) dto.recipientId else dto.senderId
                val attachedTrack = dto.attachedTrackJson?.let {
                    runCatching { socialJson.decodeFromString<Track>(it) }.getOrNull()
                }
                val incomingMsg = DmMessage(
                    id = dto.id,
                    senderIsMe = dto.senderId == myUserId,
                    text = dto.text,
                    timestampMs = dto.createdAtMs,
                    replyToMessageId = dto.replyToId,
                    replyToPreview = dto.replyPreview,
                    attachedTrack = attachedTrack,
                    attachedLyricQuote = dto.attachedLyricQuote,
                    reactionEmoji = dto.reactionEmoji
                )
                val current = dmThreads.value
                val existing = current.firstOrNull { it.friendId == peerId }
                val updatedThreads = if (existing != null) {
                    current.map { thread ->
                        if (thread.friendId != peerId) thread
                        else {
                            val merged = if (thread.messages.any { it.id == incomingMsg.id }) {
                                thread.messages.map { if (it.id == incomingMsg.id) incomingMsg else it }
                            } else {
                                (thread.messages + incomingMsg).sortedBy { it.timestampMs }
                            }
                            val unreadDelta = if (!incomingMsg.senderIsMe && thread.messages.none { it.id == incomingMsg.id }) 1 else 0
                            thread.copy(
                                messages = merged,
                                unreadCount = thread.unreadCount + unreadDelta
                            )
                        }
                    }
                } else {
                    val peerProfile = socialUsers.value.firstOrNull { it.id == peerId }
                    val newThread = DmFriendThread(
                        friendId = peerId,
                        friendName = peerProfile?.displayName ?: dto.senderName,
                        friendHandle = peerProfile?.username ?: dto.senderName.lowercase().replace(" ", "_"),
                        friendAvatarUrl = peerProfile?.avatarUrl,
                        friendTierNumber = peerProfile?.tierNumber ?: 4,
                        nowPlayingText = attachedTrack?.let { "${it.title} — ${it.artist}" } ?: "Nocty DM",
                        nowPlayingTrack = attachedTrack,
                        critterId = peerProfile?.critterId ?: "kapibara",
                        messages = listOf(incomingMsg),
                        unreadCount = if (incomingMsg.senderIsMe) 0 else 1
                    )
                    listOf(newThread) + current
                }
                preferencesRepository.saveDmThreads(updatedThreads)
            }
        }
    }

    // Nocty DM Mutual Friends Inbox & Chat Room Actions
    fun markDmThreadRead(friendId: String) {
        viewModelScope.launch {
            val current = dmThreads.value
            if (current.none { it.friendId == friendId && it.unreadCount > 0 }) return@launch
            preferencesRepository.saveDmThreads(
                current.map { if (it.friendId == friendId) it.copy(unreadCount = 0) else it }
            )
        }
    }

    fun sendDmMessage(
        friendId: String,
        text: String,
        replyToId: String? = null,
        replyPreview: String? = null,
        attachedTrack: Track? = null,
        attachedLyricQuote: String? = null
    ) {
        if (text.isBlank() && attachedTrack == null && attachedLyricQuote.isNullOrBlank()) return
        viewModelScope.launch {
            val msg = DmMessage(
                id = "dm_${UUID.randomUUID().toString().take(8)}",
                senderIsMe = true,
                text = text.trim(),
                timestampMs = System.currentTimeMillis(),
                replyToMessageId = replyToId,
                replyToPreview = replyPreview,
                attachedTrack = attachedTrack,
                attachedLyricQuote = attachedLyricQuote
            )
            val updated = dmThreads.value.map { thread ->
                if (thread.friendId == friendId) {
                    thread.copy(messages = thread.messages + msg, unreadCount = 0)
                } else thread
            }
            preferencesRepository.saveDmThreads(updated)

            val profile = (_authState.value as? AuthState.Authenticated)?.profile
            val myUserId = supabaseTwinAndDmRepo.resolveCurrentUserId(profile?.id ?: "guest")
            val myName = profile?.displayName ?: "Nocty Listener"
            supabaseTwinAndDmRepo.sendDmMessageRemote(
                myUserId = myUserId,
                myDisplayName = myName,
                recipientId = friendId,
                message = msg
            )
        }
    }

    fun reactDmMessage(friendId: String, messageId: String, emoji: String) {
        viewModelScope.launch {
            var nextReaction: String? = null
            val updated = dmThreads.value.map { thread ->
                if (thread.friendId != friendId) thread
                else thread.copy(
                    messages = thread.messages.map { msg ->
                        if (msg.id == messageId) {
                            val nextEmoji = if (msg.reactionEmoji == emoji) null else emoji
                            nextReaction = nextEmoji
                            msg.copy(reactionEmoji = nextEmoji)
                        } else msg
                    }
                )
            }
            preferencesRepository.saveDmThreads(updated)
            supabaseTwinAndDmRepo.updateDmReactionRemote(messageId, nextReaction)
        }
    }

    fun deleteDmMessage(friendId: String, messageId: String) {
        viewModelScope.launch {
            val updated = dmThreads.value.map { thread ->
                if (thread.friendId != friendId) thread
                else thread.copy(messages = thread.messages.filterNot { it.id == messageId })
            }
            preferencesRepository.saveDmThreads(updated)
            supabaseTwinAndDmRepo.deleteDmMessageRemote(messageId)
        }
    }

    // Three-Layer Social Hub, Mutual Blend & Notification Center Actions
    fun searchSocialUsers(rawQuery: String) {
        socialUserSearchJob?.cancel()
        socialUserSearchJob = viewModelScope.launch {
            _socialSearchLoading.value = true
            if (rawQuery.isNotBlank()) {
                delay(240L)
            }
            val result = repository.searchSocialProfiles(rawQuery)
            result.onSuccess { remoteUsers ->
                val localById = socialUsers.value.associateBy { it.id }
                val merged = remoteUsers.map { remote ->
                    val local = localById[remote.id]
                    if (local != null) {
                        remote.copy(
                            isFollowing = local.isFollowing,
                            followsMe = local.followsMe,
                            noteReactionEmoji = local.noteReactionEmoji,
                            listeningNote = local.listeningNote.ifBlank { remote.listeningNote },
                            currentTrack = local.currentTrack ?: remote.currentTrack
                        )
                    } else {
                        remote
                    }
                }
                _remoteSocialSearchResults.value = merged
                if (merged.isNotEmpty()) {
                    socialStore.upsertDiscoveredUsers(merged)
                }
            }
            _socialSearchLoading.value = false
        }
    }

    fun updateMyListeningNote(note: String) {
        viewModelScope.launch {
            socialStore.setMyListeningNote(note)
        }
    }

    fun toggleFollowSocialUser(userId: String) {
        viewModelScope.launch {
            val (updatedUser, nowFollowing) = socialStore.toggleFollowUser(userId)
            if (updatedUser != null && nowFollowing && updatedUser.isMutual) {
                socialStore.addNotification(
                    InAppNotificationItem(
                        id = "notif_mutual_${updatedUser.id}",
                        typeCode = NoctyNotificationType.BLEND_UPDATE.code,
                        title = "Mutual Baru: ${updatedUser.displayName} ✨",
                        body = "Kalian saling follow! Playlist Blend & DM Mutual kini terbuka.",
                        createdAtMs = System.currentTimeMillis(),
                        isRead = false,
                        actorUserId = updatedUser.id,
                        actorHandle = updatedUser.username,
                        actorName = updatedUser.displayName,
                        deepLinkUri = "nocty://social"
                    )
                )
            }
        }
    }

    fun reactToSocialNote(userId: String, emoji: String) {
        viewModelScope.launch {
            socialStore.reactToNote(userId, emoji)
        }
    }

    fun toggleLikeSocialFeed(feedId: String) {
        viewModelScope.launch {
            socialStore.toggleLikeFeedItem(feedId)
        }
    }

    fun commentOnSocialFeed(feedId: String, text: String) {
        val profile = (_authState.value as? AuthState.Authenticated)?.profile
        val handle = profile?.username?.ifBlank { "nocty_user" } ?: "nocty_user"
        val name = profile?.displayName?.ifBlank { "Kamu" } ?: "Kamu"
        viewModelScope.launch {
            socialStore.addCommentToFeed(
                feedId = feedId,
                authorHandle = handle,
                authorName = name,
                text = text
            )
        }
    }

    fun sendSongToFriend(friend: SocialUserProfile, track: Track, note: String) {
        viewModelScope.launch {
            val cleanNote = note.trim().ifBlank {
                "Titip lagu buat kamu: ${track.title} — ${track.artist} 🎧"
            }
            val currentThreads = dmThreads.value
            val existing = currentThreads.firstOrNull {
                it.friendId == friend.id || it.friendHandle.equals(friend.username, ignoreCase = true)
            }
            val dmMsg = DmMessage(
                id = "dm_send_${UUID.randomUUID().toString().take(8)}",
                senderIsMe = true,
                text = cleanNote,
                timestampMs = System.currentTimeMillis(),
                attachedTrack = track
            )
            val nextThreads = if (existing != null) {
                currentThreads.map { t ->
                    if (t.friendId == existing.friendId) {
                        t.copy(messages = t.messages + dmMsg, unreadCount = 0)
                    } else t
                }
            } else {
                val newThread = DmFriendThread(
                    friendId = friend.id,
                    friendName = friend.displayName,
                    friendHandle = friend.username,
                    friendAvatarUrl = friend.avatarUrl,
                    friendTierNumber = friend.tierNumber,
                    nowPlayingText = friend.currentTrack?.let { "${it.title} — ${it.artist}" }
                        ?: "${track.title} — ${track.artist}",
                    nowPlayingTrack = friend.currentTrack ?: track,
                    critterId = friend.critterId,
                    messages = listOf(dmMsg),
                    unreadCount = 0
                )
                listOf(newThread) + currentThreads
            }
            preferencesRepository.saveDmThreads(nextThreads)

            val notifItem = InAppNotificationItem(
                id = "notif_sent_${UUID.randomUUID().toString().take(8)}",
                typeCode = NoctyNotificationType.SEND_SONG.code,
                title = "Lagu dikirim ke ${friend.displayName}",
                body = "\"$cleanNote\" — ${track.title}",
                createdAtMs = System.currentTimeMillis(),
                isRead = true,
                actorUserId = friend.id,
                actorHandle = friend.username,
                actorName = friend.displayName,
                attachedTrack = track,
                deepLinkUri = "nocty://play/${track.id}",
                actionTaken = true
            )
            socialStore.addNotification(notifItem)
            _spotifyAuthToast.value = "Lagu '${track.title}' dititipkan ke ${friend.displayName}!"
        }
    }

    fun inviteFriendToTwin(friend: SocialUserProfile) {
        val nick = (_authState.value as? AuthState.Authenticated)?.profile?.displayName ?: "Nocty Listener"
        if (twinState.value.roomCode == null) {
            createTwinRoom(
                nickname = nick,
                roomName = "Twin • ${friend.displayName.substringBefore(" ")}",
                isPublic = false
            )
        }
        val roomCode = twinState.value.roomCode ?: "NOCTY-${(1000..9999).random()}"
        val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
        _spotifyAuthToast.value = if (isIndo) {
            "Undangan Twin Lounge dikirim ke ${friend.displayName}!"
        } else {
            "Twin Lounge invite sent to ${friend.displayName}!"
        }
        viewModelScope.launch {
            val notifItem = InAppNotificationItem(
                id = "notif_twin_${UUID.randomUUID().toString().take(8)}",
                typeCode = NoctyNotificationType.TWIN_INVITE.code,
                title = "Undangan Nocty Twin • ${friend.displayName}",
                body = "Ruang dengar bersama ($roomCode) siap dipakai bareng @${friend.username}.",
                createdAtMs = System.currentTimeMillis(),
                isRead = false,
                actorUserId = friend.id,
                actorHandle = friend.username,
                actorName = friend.displayName,
                twinRoomCode = roomCode,
                deepLinkUri = "nocty://twin/$roomCode"
            )
            socialStore.addNotification(notifItem)
        }
    }

    fun saveSocialBlendToLibrary(blend: BlendPlaylistPreview) {
        if (blend.playlist.tracks.isEmpty()) return
        val cloudUserId = activeCloudUserIdOrNull()
        viewModelScope.launch {
            val saved = preferencesRepository.createPlaylistWithTracks(
                name = blend.playlist.name,
                tracks = blend.playlist.tracks,
                pendingSync = cloudUserId != null,
                ownerUserId = cloudUserId
            )
            repository.syncPlaylistToRoom(saved)
            if (cloudUserId != null) {
                playlistSyncRepository.pushPlaylistWithTracks(saved)
                    .onFailure { showPendingCloudSyncToast() }
            }
            _spotifyAuthToast.value = "Playlist '${saved.name}' disimpan ke Koleksi!"
        }
    }

    fun markNotificationRead(id: String, actionTaken: Boolean = false) {
        viewModelScope.launch {
            socialStore.markNotificationRead(id, markActionTaken = actionTaken)
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            socialStore.markAllNotificationsRead()
        }
    }

    fun acceptFollowBackFromNotification(item: InAppNotificationItem) {
        val targetId = item.actorUserId ?: return
        viewModelScope.launch {
            socialStore.followUserById(targetId)
            socialStore.markNotificationRead(item.id, markActionTaken = true)
            _spotifyAuthToast.value = "Kamu sekarang mengikuti @${item.actorHandle ?: item.actorName ?: "teman"}!"
        }
    }

    fun playNotificationTrack(item: InAppNotificationItem) {
        viewModelScope.launch {
            socialStore.markNotificationRead(item.id, markActionTaken = true)
        }
        val track = item.attachedTrack ?: return
        playTrack(track)
    }

    fun setShowStreakOnHome(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateStreakMetadata { it.copy(showStreakOnHome = show) }
        }
    }

    fun pairCoupleWithFriend(friend: SocialUserProfile) {
        val today = LocalDate.now(ZoneId.systemDefault())
        val todayStr = today.toString()
        val partnerLit = friend.currentTrack != null || (
            friend.noteUpdatedAtMs > 0L &&
                Instant.ofEpochMilli(friend.noteUpdatedAtMs).atZone(ZoneId.systemDefault()).toLocalDate() == today
            )
        val myLit = _streakState.value.litToday
        val startCount = if (myLit && partnerLit) 1 else 0
        viewModelScope.launch {
            preferencesRepository.updateCoupleStreak {
                CoupleStreakState(
                    partnerUserId = friend.id,
                    partnerName = friend.displayName,
                    partnerUsername = friend.username,
                    partnerAvatarUrl = friend.avatarUrl,
                    partnerCritterId = friend.critterId,
                    partnerFriendCode = friend.friendCode,
                    inviteCode = generateCoupleInviteCode(),
                    count = startCount,
                    longest = maxOf(it.longest, startCount),
                    myLitToday = myLit,
                    partnerLitToday = partnerLit,
                    lastActiveDate = if (startCount > 0) todayStr else null,
                    pairedAtDate = todayStr,
                    lastPokedAtMs = 0L
                )
            }
            val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
            _spotifyAuthToast.value = if (isIndo) {
                "Streak Couple aktif bersama ${friend.displayName}!"
            } else {
                "Couple Streak paired with ${friend.displayName}!"
            }
        }
    }

    fun pairCoupleByCode(rawInput: String): Boolean {
        val clean = rawInput.trim()
        if (clean.isBlank()) return false
        val normalized = clean.removePrefix("@").uppercase()
        val matched = socialUsers.value.firstOrNull { user ->
            user.friendCode.equals(clean, ignoreCase = true) ||
                user.username.equals(clean.removePrefix("@"), ignoreCase = true) ||
                user.id.equals(clean, ignoreCase = true)
        }
        if (matched != null) {
            pairCoupleWithFriend(matched)
            return true
        }
        // Only accept valid friend/couple invite format (NCTY-... or CP-...) if user is not in local social cache yet
        if (!normalized.startsWith("NCTY-") && !normalized.startsWith("CP-")) {
            return false
        }
        val todayStr = LocalDate.now(ZoneId.systemDefault()).toString()
        val displayLabel = "Teman ($normalized)"
        viewModelScope.launch {
            preferencesRepository.updateCoupleStreak {
                CoupleStreakState(
                    partnerUserId = "code_${normalized.lowercase()}",
                    partnerName = displayLabel,
                    partnerUsername = normalized.lowercase(),
                    partnerFriendCode = normalized,
                    inviteCode = generateCoupleInviteCode(),
                    count = 0,
                    longest = it.longest,
                    myLitToday = _streakState.value.litToday,
                    partnerLitToday = false,
                    lastActiveDate = null,
                    pairedAtDate = todayStr
                )
            }
            val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
            _spotifyAuthToast.value = if (isIndo) {
                "Terhubung ke kode Couple $normalized."
            } else {
                "Linked to Couple code $normalized."
            }
        }
        return true
    }

    fun unpairCouple() {
        viewModelScope.launch {
            preferencesRepository.updateCoupleStreak {
                CoupleStreakState(inviteCode = generateCoupleInviteCode())
            }
        }
    }

    fun markCouplePokeSent(partnerName: String) {
        val nowMs = System.currentTimeMillis()
        val partnerId = _coupleStreakState.value.partnerUserId
        viewModelScope.launch {
            preferencesRepository.updateCoupleStreak {
                it.copy(lastPokedAtMs = nowMs)
            }
            // Also post a friendly nudge in DM thread if mutual chat exists
            if (!partnerId.isNullOrBlank()) {
                val threads = dmThreads.value
                if (threads.any { it.friendId == partnerId }) {
                    val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
                    val nudgeText = if (isIndo) {
                        "🔥 Colek Streak Couple! Putar 1 lagu hari ini yuk biar api kita tetap nyala."
                    } else {
                        "🔥 Couple Streak nudge! Play 1 track today to keep our flame lit."
                    }
                    sendDmMessage(partnerId, nudgeText)
                }
            }
            val isIndo = settings.value.language == NoctyLanguage.INDONESIAN
            _spotifyAuthToast.value = if (isIndo) {
                "Pengingat terkirim ke $partnerName!"
            } else {
                "Reminder sent to $partnerName!"
            }
        }
    }

    fun generateCoupleInviteCode(): String {
        val auth = _authState.value as? AuthState.Authenticated
        val handle = auth?.profile?.username?.take(4)?.uppercase()?.ifBlank { "NOCT" } ?: "NOCT"
        val suffix = auth?.profile?.id?.replace("-", "")?.takeLast(4)?.uppercase()?.ifBlank { "2026" } ?: "2026"
        return "CP-$handle-$suffix"
    }

    override fun onCleared() {
        NoctyOverlayStateBridge.setOnOffsetChangedHandler(null)
        playerManager.setPlaybackChangedCallback(null)
        playerManager.setTrackCompletedNaturallyCallback(null)
        playerManager.setQueueExhaustedCallback(null)
        playerManager.installBackgroundFavoriteHandler()
        searchDebounceJob?.cancel()
        socialUserSearchJob?.cancel()
        lyricsJob?.cancel()
        importJob?.cancel()
        islandRoastDismissJob?.cancel()
        radioBuildJob?.cancel()
        radioExtendJob?.cancel()
        djBroadcastJob?.cancel()
        radioDjMixer.release()
        smartMoodDetector.release()
        playbackHistorySyncRepository.release()
        playlistSyncRepository.release()
        ambientEngine.release()
        twinClient.release()
        super.onCleared()
    }
}
