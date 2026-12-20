package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.i18n.NoctyLanguage
import com.example.ui.theme.NoctyThemeMode
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

enum class NoctyTab {
    HOME,
    EXPLORE,
    TWIN,
    LIBRARY,
    PROFILE
}

enum class LibraryFilter {
    ALL,
    PLAYLISTS,
    LIKED,
    OFFLINE,
    LOCAL_AUDIO
}

enum class ProfileTab {
    RECENT,
    SPACE
}

enum class NoctyRepeatMode {
    OFF,
    ALL,
    ONE
}

enum class NowPlayingViewMode {
    ARTWORK,
    VINYL,
    OFFICIAL_MV,
    LYRICS,
    CHORDS_LYRICS
}

data class MvStreamCandidate(
    val url: String,
    val label: String,
    val qualityLabel: String = "360p",
    val sourceName: String = "Piped"
)

enum class AudioQuality(val code: String, val labelId: String, val labelEn: String, val targetKbps: Int) {
    STANDARD("standard", "Standar (128 kbps)", "Standard (128 kbps)", 96),
    HIGH("high", "Tinggi (160 kbps)", "High (160 kbps)", 160),
    LOSSLESS("lossless", "Hi-Fi / Lossless (320+ kbps)", "Hi-Fi / Lossless (320+ kbps)", 320);

    companion object {
        fun fromCode(code: String?): AudioQuality =
            entries.firstOrNull { it.code == code } ?: HIGH
    }
}

enum class OfflineDownloadQuality(
    val code: String,
    val labelId: String,
    val labelEn: String,
    val estimateId: String,
    val estimateEn: String,
    val targetKbps: Int
) {
    SUPER_SAVER(
        code = "super_saver",
        labelId = "Super Hemat (Opus ~48–64 kbps)",
        labelEn = "Super Saver (Opus ~48–64 kbps)",
        estimateId = "~1,5 MB/lagu",
        estimateEn = "~1.5 MB/track",
        targetKbps = 56
    ),
    STANDARD(
        code = "standard",
        labelId = "Standar (~96–128 kbps)",
        labelEn = "Standard (~96–128 kbps)",
        estimateId = "~3 MB/lagu",
        estimateEn = "~3 MB/track",
        targetKbps = 112
    ),
    HIGH(
        code = "high",
        labelId = "Tinggi (Kualitas Terbaik)",
        labelEn = "High (Best Quality)",
        estimateId = "~6–9 MB/lagu",
        estimateEn = "~6–9 MB/track",
        targetKbps = 256
    );

    companion object {
        fun fromCode(code: String?): OfflineDownloadQuality =
            entries.firstOrNull { it.code == code } ?: SUPER_SAVER
    }
}

enum class OfflineStorageQuota(
    val code: String,
    val limitBytes: Long,
    val labelId: String,
    val labelEn: String
) {
    MB_250("250_mb", 250L * 1024L * 1024L, "250 MB", "250 MB"),
    MB_500("500_mb", 500L * 1024L * 1024L, "500 MB", "500 MB"),
    GB_1("1_gb", 1024L * 1024L * 1024L, "1 GB", "1 GB"),
    GB_2("2_gb", 2048L * 1024L * 1024L, "2 GB", "2 GB"),
    UNLIMITED("unlimited", -1L, "Tanpa Batas", "Unlimited");

    companion object {
        fun fromCode(code: String?): OfflineStorageQuota =
            entries.firstOrNull { it.code == code } ?: MB_500
    }
}

enum class EqPreset(val code: String, val labelId: String, val labelEn: String, val bandsDb: List<Float>) {
    FLAT("flat", "Flat", "Flat", listOf(0f, 0f, 0f, 0f, 0f)),
    BASS_BOOST("bass", "Bass Boost", "Bass Boost", listOf(6.5f, 3.5f, 0f, 1.0f, 2.0f)),
    VOCAL_CLARITY("vocal", "Vokal Jernih", "Vocal Clarity", listOf(-2.0f, 1.0f, 5.5f, 4.0f, 1.5f)),
    LATE_NIGHT("night", "Larut Malam", "Late Night", listOf(3.0f, 1.5f, 2.0f, 0.5f, -1.5f)),
    ELECTRONIC("electronic", "Elektronik", "Electronic", listOf(5.0f, 2.0f, -1.0f, 3.5f, 5.0f)),
    ACOUSTIC("acoustic", "Akustik", "Acoustic", listOf(2.5f, 2.0f, 3.0f, 2.5f, 3.5f))
}

data class AudioDspState(
    val preset: EqPreset = EqPreset.FLAT,
    val bandsDb: List<Float> = EqPreset.FLAT.bandsDb,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val pitchLock: Boolean = true,
    val bassBoostStrength: Int = 0,
    val reverbPreset: Int = 0,
    val loudnessGainMb: Int = 0,
    val isHardwareEqAttached: Boolean = false
)

enum class AudioStreamTier(val labelId: String, val labelEn: String) {
    TIER1_LOCAL("Lokal Perangkat", "Local Audio"),
    TIER2_OFFLINE_CACHE("Cache Offline", "Offline Cache"),
    TIER3_FULL_STREAM("Aliran Penuh", "Full Stream"),
    TIER4_SAFE_FALLBACK("Cadangan Aman", "Safe Fallback")
}

enum class TrackDownloadStatus {
    NONE,
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED
}

@Serializable
data class LyricLine(
    val timestampMs: Long,
    val text: String
)

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val coverUrl: String? = null,
    val previewUrl: String? = null,
    val streamUrl: String? = null,
    val localUri: String? = null,
    val videoId: String? = null,
    val durationMs: Long = 210_000L,
    val moodTag: String = "Top Hits",
    val genre: String? = null,
    val accentHex: Long = 0xFF7C9BFF,
    val secondaryHex: Long = 0xFFD988FF,
    val isFavorite: Boolean = false,
    val isLocalAudio: Boolean = false
) {
    val accentColor: Color get() = Color(accentHex)
    val secondaryColor: Color get() = Color(secondaryHex)
    val playableCandidateUrl: String?
        get() = localUri?.takeIf { it.isNotBlank() }
            ?: streamUrl?.takeIf { it.isNotBlank() }
}

@Serializable
data class RecentTrackEntry(
    val track: Track,
    val playedAtMs: Long
)

@Serializable
data class UserPlaylist(
    val id: String,
    val name: String,
    val tracks: List<Track> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val coverUrl: String? = null,
    val sourcePlaylistId: String? = null,
    val sourcePlatform: String? = null,
    val sourceUrl: String? = null,
    val keepSynced: Boolean = false,
    val lastSyncedAtMs: Long? = null,
    val description: String = "",
    val isPublic: Boolean = false,
    val updatedAtMs: Long = createdAtMs,
    val pendingSync: Boolean = false,
    val ownerUserId: String? = null
)

enum class SpaceCardType {
    MUSIC,
    LYRICS,
    PICTURE
}

@Serializable
data class SpaceCardItem(
    val id: String,
    val type: SpaceCardType,
    val title: String,
    val subtitle: String,
    val quote: String? = null,
    val imageUri: String? = null,
    val track: Track? = null,
    val stickers: List<String> = emptyList(),
    val reactionEmoji: String = "🙂",
    val accentHex: Long = 0xFF7C9BFF
)

data class CuratedMoodChannel(
    val id: String,
    val titleId: String,
    val titleEn: String,
    val subtitleId: String,
    val subtitleEn: String,
    val query: String,
    val accentColor: Color
)

data class ArtistProfileData(
    val artistName: String,
    val topTracks: List<Track>,
    val albums: List<String>,
    val artworkUrl: String?
)

data class UserProfile(
    val id: String,
    val username: String,
    val displayName: String,
    val bio: String = "Koleksi musik tengah malam & suara kaca cair di NOCTY",
    val moodStatus: String = "",
    val externalLink: String = "",
    val avatarUrl: String? = null,
    val localAvatarUri: String? = null,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val listeningMinutes: Int = 0,
    val twinFriendsCount: Int = 0,
    val dailyStreak: Int = 0,
    val moodTags: List<String> = listOf("Tengah Malam", "Mellow", "Hi-Fi", "Fokus"),
    val avatarStickers: List<String> = listOf("🙂", "😢", "😅"),
    val isGuest: Boolean = true
)

data class CritterGamificationState(
    val unlockedCritterIds: Set<String> = setOf("kapibara"),
    val activeCritterId: String = "kapibara",
    val vinylCoins: Int = 120,
    val openedCapsulesCount: Int = 0,
    val dailyPlaysCount: Int = 0,
    val dailyMissionPlaysClaimed: Boolean = false,
    val dailyMissionSlipShared: Boolean = false,
    val lastListeningCoinBucket: Int = 0
)

enum class SettingsCategory {
    ACCOUNT,
    PRIVACY,
    LANGUAGE,
    TRANSITION_MODE,
    QUALITY,
    APP_ICONS,
    APPEARANCE,
    PERFORMANCE,
    AUDIO_DSP,
    DYNAMIC_ISLAND_LOCK,
    CHANGELOG,
    STORAGE_UPDATES,
    OPEN_SOURCE_LICENSES
}

enum class TransitionMode(
    val code: String,
    val labelId: String,
    val labelEn: String,
    val shortValueId: String,
    val shortValueEn: String,
    val descId: String,
    val descEn: String
) {
    OFF(
        code = "off",
        labelId = "Mati (Off)",
        labelEn = "Off",
        shortValueId = "Mati",
        shortValueEn = "Off",
        descId = "Pindah lagu secara standar tanpa overlap.",
        descEn = "Switch tracks directly without overlap."
    ),
    GAPLESS(
        code = "gapless",
        labelId = "Gapless Playback",
        labelEn = "Gapless Playback",
        shortValueId = "Gapless",
        shortValueEn = "Gapless",
        descId = "Transisi 0ms tanpa jeda hening antar lagu.",
        descEn = "Zero-silence seamless transition between tracks."
    ),
    CROSSFADE(
        code = "crossfade",
        labelId = "Crossfade Kustom (1–12s)",
        labelEn = "Custom Crossfade (1–12s)",
        shortValueId = "Crossfade",
        shortValueEn = "Crossfade",
        descId = "Lagu lama memudar halus saat lagu baru masuk.",
        descEn = "Smooth fade-out and fade-in overlap across decks."
    ),
    AUTOMIX(
        code = "automix",
        labelId = "NOCTY Automix",
        labelEn = "NOCTY Automix",
        shortValueId = "Automix",
        shortValueEn = "Automix",
        descId = "Pre-buffering Deck B instan & bass-swap DJ 8 detik sebelum habis.",
        descEn = "Instant Deck B pre-buffering with 8s DJ bass-swap crossfade."
    ),
    CLUB_ECHO(
        code = "club_echo",
        labelId = "Club / Echo Out",
        labelEn = "Club / Echo Out",
        shortValueId = "Echo Out",
        shortValueEn = "Echo Out",
        descId = "Ekor reverb klub halus sebelum drop lagu berikutnya.",
        descEn = "Club reverb tail fade before the incoming drop."
    );

    companion object {
        fun fromCode(code: String?): TransitionMode =
            entries.firstOrNull { it.code == code } ?: AUTOMIX
    }
}

enum class ConnectedMusicService(
    val code: String,
    val title: String,
    val loginUrl: String,
    val libraryUrl: String
) {
    SPOTIFY(
        code = "spotify",
        title = "Spotify",
        loginUrl = "https://accounts.spotify.com/login",
        libraryUrl = "https://open.spotify.com/collection/tracks"
    ),
    YOUTUBE_MUSIC(
        code = "youtube_music",
        title = "YouTube Music",
        loginUrl = "https://music.youtube.com",
        libraryUrl = "https://music.youtube.com/library/playlists"
    );

    companion object {
        fun fromCode(code: String?): ConnectedMusicService =
            entries.firstOrNull { it.code == code } ?: SPOTIFY
    }
}

@Serializable
data class ImportedTrackStub(
    val title: String,
    val artist: String,
    val album: String = "",
    val coverUrl: String? = null,
    val durationMs: Long = 200_000L,
    val spotifyId: String? = null,
    val videoId: String? = null
)

@Serializable
data class ServicePlaylist(
    val id: String,
    val serviceCode: String,
    val name: String,
    val subtitle: String,
    val coverUrl: String? = null,
    val trackStubs: List<ImportedTrackStub> = emptyList(),
    val matchedTracks: List<Track> = emptyList(),
    val isLikedCollection: Boolean = false,
    val totalTrackCount: Int = 0,
    val sourceUrl: String? = null,
    val privacyLabel: String? = null
)

@Serializable
data class UnmatchedSyncTrack(
    val id: String,
    val sourceTitle: String,
    val sourceArtist: String,
    val sourceAlbum: String = "",
    val coverUrl: String? = null,
    val durationMs: Long = 200_000L,
    val targetPlaylistId: String = "",
    val targetPlaylistName: String = "",
    val reason: String = "Tidak ditemukan kecocokan audio yang bersih"
)

data class ServiceConnectionState(
    val service: ConnectedMusicService,
    val isConnected: Boolean = false,
    val accountLabel: String = "",
    val lastSyncedAtMs: Long = 0L,
    val playlists: List<ServicePlaylist> = emptyList(),
    val avatarUrl: String? = null,
    val targetUrl: String? = null
)

data class PlaylistImportProgress(
    val isImporting: Boolean = false,
    val title: String = "",
    val matchedCount: Int = 0,
    val totalCount: Int = 0,
    val previewTracks: List<Track> = emptyList(),
    val unmatchedTracks: List<UnmatchedSyncTrack> = emptyList(),
    val errorMessage: String? = null,
    val sourceService: ConnectedMusicService? = null,
    val statusMessage: String = "",
    val syncedPlaylistsCount: Int = 0,
    val totalPlaylistsCount: Int = 0,
    val lastSyncedUserPlaylistId: String? = null
)

@Serializable
data class DmMessage(
    val id: String,
    val senderIsMe: Boolean,
    val text: String,
    val timestampMs: Long,
    val reactionEmoji: String? = null,
    val replyToMessageId: String? = null,
    val replyToPreview: String? = null,
    val attachedTrack: Track? = null,
    val attachedLyricQuote: String? = null,
    val isSnitchBot: Boolean = false,
    val snitchTargetHandle: String? = null
)

@Serializable
data class DmFriendThread(
    val friendId: String,
    val friendName: String,
    val friendHandle: String,
    val friendAvatarUrl: String? = null,
    val friendTierNumber: Int = 4,
    val nowPlayingText: String,
    val nowPlayingTrack: Track? = null,
    val critterId: String = "kapibara",
    val messages: List<DmMessage> = emptyList(),
    val unreadCount: Int = 0
)

enum class DynamicIslandModel(val code: String) {
    CAPSULE("capsule"),
    SPECTRUM_CAPSULE("spectrum_capsule"),
    COMPACT_MINIMAL("compact_minimal"),
    MINI_LYRICS("mini_lyrics"),
    SPLIT_SATELLITE("split_satellite"),
    CONCAVE_NOTCH("concave_notch");

    companion object {
        fun fromCode(code: String?): DynamicIslandModel =
            entries.firstOrNull { it.code == code } ?: SPLIT_SATELLITE
    }
}

enum class PerformancePresetMode(
    val code: String,
    val labelId: String,
    val labelEn: String
) {
    AUTO("auto", "Otomatis", "Auto"),
    POWER_SAVER("power_saver", "Hemat Daya", "Power Saver"),
    BALANCED("balanced", "Seimbang", "Balanced"),
    ULTRA_LIQUID("ultra_liquid", "Ultra Liquid", "Ultra Liquid"),
    CUSTOM("custom", "Kustom", "Custom");

    companion object {
        fun fromCode(code: String?): PerformancePresetMode =
            entries.firstOrNull { it.code == code } ?: BALANCED
    }
}

enum class ProfileActivityStatus(
    val code: String,
    val labelId: String,
    val labelEn: String,
    val dotColorHex: Long
) {
    ONLINE("online", "Online", "Online", 0xFF34C759),
    LISTENING("listening", "Mendengarkan", "Listening", 0xFF0A84FF),
    FOCUS("focus", "Fokus", "Focus", 0xFFBF5AF2),
    DND("dnd", "Jangan Ganggu", "Do Not Disturb", 0xFFFF453A);

    val dotColor: Color get() = Color(dotColorHex)

    companion object {
        fun fromCode(code: String?): ProfileActivityStatus =
            entries.firstOrNull { it.code == code } ?: LISTENING
    }
}

@Serializable
data class ShazamHistoryItem(
    val id: String,
    val track: Track,
    val recognizedAtMs: Long
)

enum class DynamicIslandNotifDuration(
    val code: String,
    val durationMs: Long?,
    val labelId: String,
    val labelEn: String
) {
    THREE_SEC("3s", 3_000L, "3 Detik", "3 Seconds"),
    FIVE_SEC("5s", 5_000L, "5 Detik", "5 Seconds"),
    PERSISTENT("persistent", null, "Tetap Terlihat", "Stay Visible");

    companion object {
        fun fromCode(code: String?): DynamicIslandNotifDuration =
            entries.firstOrNull { it.code == code } ?: THREE_SEC
    }
}

enum class DynamicIslandMaterial(val code: String) {
    OLED_BLACK("oled_black"),
    LIQUID_GLASS_BLUR("liquid_glass_blur");

    companion object {
        fun fromCode(code: String?): DynamicIslandMaterial =
            entries.firstOrNull { it.code == code } ?: OLED_BLACK
    }
}

enum class LockScreenStyle(val code: String) {
    GLASS_FROSTED("glass_frosted"),
    FULL_ART_LIVE("full_art_live");

    companion object {
        fun fromCode(code: String?): LockScreenStyle =
            entries.firstOrNull { it.code == code } ?: GLASS_FROSTED
    }
}

enum class ProfileBackgroundMode(val code: String) {
    TRACK_COVER("track_cover"),
    ARTIST_MV("artist_mv"),
    UPLOAD_PHOTO("upload_photo"),
    UPLOAD_VIDEO("upload_video"),
    ANIMATED_GRADIENT("animated_gradient");

    companion object {
        fun fromCode(code: String?): ProfileBackgroundMode =
            entries.firstOrNull { it.code == code } ?: TRACK_COVER
    }
}

data class NoctySettingsState(
    val showNowPlayingToFriends: Boolean = true,
    val defaultTwinRoomPublic: Boolean = true,
    val themeMode: NoctyThemeMode = NoctyThemeMode.DARK,
    val glassIntensity: Float = 1.0f,
    val language: NoctyLanguage = NoctyLanguage.INDONESIAN,
    val hapticFeedbackEnabled: Boolean = true,
    val dataSaverEnabled: Boolean = false,
    val profileBackgroundMode: ProfileBackgroundMode = ProfileBackgroundMode.TRACK_COVER,
    val profileCustomMediaUri: String? = null,
    val profileBackgroundBlur: Float = 0.22f,
    val profileBackgroundDim: Float = 0.45f,
    val profileBackgroundMonochrome: Boolean = true,
    val audioQuality: AudioQuality = AudioQuality.LOSSLESS,
    val transitionMode: TransitionMode = TransitionMode.AUTOMIX,
    val gaplessPlayback: Boolean = true,
    val crossfadeSeconds: Int = 3,
    val volumeNormalization: Boolean = true,
    val defaultPitchLock: Boolean = true,
    val backgroundKeepAlive: Boolean = true,
    val crittersAnimationEnabled: Boolean = true,
    val floatingDynamicIslandEnabled: Boolean = false,
    val hasUserSetDynamicIsland: Boolean = false,
    val dynamicIslandModel: DynamicIslandModel = DynamicIslandModel.CAPSULE,
    val dynamicIslandMaterial: DynamicIslandMaterial = DynamicIslandMaterial.OLED_BLACK,
    val dynamicIslandOffsetX: Int = 0,
    val dynamicIslandOffsetY: Int = Int.MIN_VALUE,
    val dynamicIslandScale: Float = 1.0f,
    val dynamicIslandNotifDuration: DynamicIslandNotifDuration = DynamicIslandNotifDuration.THREE_SEC,
    val lockScreenWidgetEnabled: Boolean = true,
    val lockScreenLyricsEnabled: Boolean = true,
    val lockScreenStyle: LockScreenStyle = LockScreenStyle.GLASS_FROSTED,
    val hasDismissedPermissionPrompt: Boolean = false,
    val activeAppIconKey: String = "default",
    // Performance & 9 Liquid Effects
    val performanceMode: PerformancePresetMode = PerformancePresetMode.BALANCED,
    val perfHazeGlass: Boolean = true,
    val perfGlassRefraction: Boolean = true,
    val perfLyricsBlur: Boolean = true,
    val perfAnimatedAlbumArt: Boolean = false,
    val perfDynamicIslandMorph: Boolean = true,
    val perfHighRefreshRate: Boolean = true,
    val perfRealtimeSpectrum: Boolean = false,
    val perfStudioParticles: Boolean = false,
    val perfAutomixVisuals: Boolean = true,
    val lastBenchmarkFps: Int = 0,
    val lastBenchmarkRecommendedMode: PerformancePresetMode? = null,
    val profileActivityStatus: ProfileActivityStatus = ProfileActivityStatus.LISTENING,
    val snitchModeEnabled: Boolean = true,
    val stopMusicOnSwipeClose: Boolean = false,
    val isSocialProfilePublic: Boolean = true,
    val updateNotificationsEnabled: Boolean = true,
    val streakReminderEnabled: Boolean = true,
    val hasPromptedPostNotifications: Boolean = false,
    val aiRadioDjEnabled: Boolean = true,
    val aiRadioDjVoiceStyle: RadioDjVoiceStyle = RadioDjVoiceStyle.COWOK,
    val offlineDownloadQuality: OfflineDownloadQuality = OfflineDownloadQuality.SUPER_SAVER,
    val offlineStorageQuota: OfflineStorageQuota = OfflineStorageQuota.MB_500,
    val smartAutoEvictEnabled: Boolean = true
) {
    val activePerformanceEffectsCount: Int
        get() = listOf(
            perfHazeGlass,
            perfGlassRefraction,
            perfLyricsBlur,
            perfAnimatedAlbumArt,
            perfDynamicIslandMorph,
            perfHighRefreshRate,
            perfRealtimeSpectrum,
            perfStudioParticles,
            perfAutomixVisuals
        ).count { it }

    fun applyPerformancePreset(
        mode: PerformancePresetMode,
        recommendedHighTier: Boolean = true
    ): NoctySettingsState = when (mode) {
        PerformancePresetMode.POWER_SAVER -> copy(
            performanceMode = mode,
            glassIntensity = 0.55f,
            perfHazeGlass = false,
            perfGlassRefraction = false,
            perfLyricsBlur = false,
            perfAnimatedAlbumArt = false,
            perfDynamicIslandMorph = false,
            perfHighRefreshRate = false,
            perfRealtimeSpectrum = false,
            perfStudioParticles = false,
            perfAutomixVisuals = false
        )
        PerformancePresetMode.BALANCED -> copy(
            performanceMode = mode,
            glassIntensity = 1.0f,
            perfHazeGlass = true,
            perfGlassRefraction = true,
            perfLyricsBlur = true,
            perfAnimatedAlbumArt = false,
            perfDynamicIslandMorph = true,
            perfHighRefreshRate = true,
            perfRealtimeSpectrum = false,
            perfStudioParticles = false,
            perfAutomixVisuals = true
        )
        PerformancePresetMode.ULTRA_LIQUID -> copy(
            performanceMode = mode,
            glassIntensity = 1.35f,
            perfHazeGlass = true,
            perfGlassRefraction = true,
            perfLyricsBlur = true,
            perfAnimatedAlbumArt = true,
            perfDynamicIslandMorph = true,
            perfHighRefreshRate = true,
            perfRealtimeSpectrum = true,
            perfStudioParticles = true,
            perfAutomixVisuals = true
        )
        PerformancePresetMode.AUTO -> if (recommendedHighTier) {
            copy(
                performanceMode = mode,
                glassIntensity = 1.15f,
                perfHazeGlass = true,
                perfGlassRefraction = true,
                perfLyricsBlur = true,
                perfAnimatedAlbumArt = true,
                perfDynamicIslandMorph = true,
                perfHighRefreshRate = true,
                perfRealtimeSpectrum = true,
                perfStudioParticles = false,
                perfAutomixVisuals = true
            )
        } else {
            applyPerformancePreset(PerformancePresetMode.BALANCED, false).copy(performanceMode = mode)
        }
        PerformancePresetMode.CUSTOM -> copy(performanceMode = PerformancePresetMode.CUSTOM)
    }

    fun togglePerformanceEffect(index: Int, enabled: Boolean): NoctySettingsState {
        val next = when (index) {
            0 -> copy(perfHazeGlass = enabled)
            1 -> copy(perfGlassRefraction = enabled)
            2 -> copy(perfLyricsBlur = enabled)
            3 -> copy(perfAnimatedAlbumArt = enabled)
            4 -> copy(perfDynamicIslandMorph = enabled)
            5 -> copy(perfHighRefreshRate = enabled)
            6 -> copy(perfRealtimeSpectrum = enabled)
            7 -> copy(perfStudioParticles = enabled)
            8 -> copy(perfAutomixVisuals = enabled)
            else -> this
        }
        return next.copy(performanceMode = PerformancePresetMode.CUSTOM)
    }
}

sealed interface AuthState {
    data object Splash : AuthState
    data object Unauthenticated : AuthState
    data class Authenticated(val profile: UserProfile) : AuthState
}

data class RecapSummary(
    val totalMinutes: Int,
    val dailyStreak: Int,
    val twinFriends: Int,
    val topMood: String,
    val topTrack: Track?,
    val topArtists: List<String> = emptyList(),
    val auraHeadline: String = "Midnight Velvet"
)

enum class TwinPresenceStatus(val code: String, val labelId: String, val labelEn: String) {
    LISTENING("listening", "Mendengarkan", "Listening"),
    CHILL("chill", "Santai", "Chilling"),
    DND("dnd", "Jangan Ganggu", "Do Not Disturb"),
    HIDDEN("hidden", "Tersembunyi", "Offline");

    companion object {
        fun fromCode(code: String?): TwinPresenceStatus =
            entries.firstOrNull { it.code == code } ?: LISTENING
    }
}

enum class TwinConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    LOCAL_FALLBACK
}

data class TwinParticipant(
    val id: String,
    val name: String,
    val isHost: Boolean,
    val avatarUrl: String? = null,
    val presence: TwinPresenceStatus = TwinPresenceStatus.LISTENING,
    val critterId: String = "kapibara",
    val inVoice: Boolean = false,
    val isMuted: Boolean = true,
    val isSpeaking: Boolean = false
)

data class TwinChatMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val timestampMs: Long,
    val isSystem: Boolean = false,
    val isSnitchBot: Boolean = false,
    val attachedTrack: Track? = null
)

enum class RoastTriggerType {
    REPEAT_TRACK,
    ARTIST_MONOPOLY,
    RAPID_SKIP,
    MIDNIGHT_SAD_REPEAT,
    MAX_VOLUME
}

data class RadioDjRoastCard(
    val id: String,
    val triggerType: RoastTriggerType,
    val headlineId: String,
    val headlineEn: String,
    val commentaryId: String,
    val commentaryEn: String,
    val spicyCommentaryId: String,
    val spicyCommentaryEn: String,
    val emoji: String,
    val track: Track,
    val isSpicy: Boolean = false,
    val repeatCount: Int = 3,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class DynamicIslandRoastReaction(
    val id: String,
    val triggerType: RoastTriggerType,
    val emoji: String,
    val shortLineId: String,
    val shortLineEn: String,
    val fullRoastId: String,
    val fullRoastEn: String,
    val badgeId: String,
    val badgeEn: String,
    val track: Track?,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class TwinQueueItem(
    val queueId: String,
    val track: Track,
    val addedByName: String,
    val status: String = "approved"
)

data class TwinPulseReaction(
    val id: String,
    val senderName: String,
    val emoji: String,
    val createdAtMs: Long
)

data class TwinTrackStreamStat(
    val track: Track,
    val playCount: Int = 1,
    val lastPlayedAtMs: Long = System.currentTimeMillis()
)

data class TwinListenerSample(
    val timestampMs: Long = System.currentTimeMillis(),
    val count: Int = 1
)

data class TwinPublicRoomSummary(
    val code: String,
    val name: String,
    val hostName: String,
    val participantCount: Int,
    val maxParticipants: Int,
    val currentTrackTitle: String?,
    val currentTrackArtist: String?,
    val currentTrackCover: String?,
    val hostId: String = "",
    val hostAvatarUrl: String? = null,
    val hostCritterId: String = "kapibara",
    val vibeTag: String = "Vibe Malam",
    val genreTag: String = "Indie & R&B",
    val bio: String = "Dengar lagu bareng secara langsung",
    val voiceCount: Int = 0,
    val memberPreviews: List<TwinParticipant> = emptyList()
)

data class TwinRoomUiState(
    val connectionStatus: TwinConnectionStatus = TwinConnectionStatus.DISCONNECTED,
    val roomCode: String? = null,
    val roomName: String = "Nocty Twin Lounge",
    val isHost: Boolean = false,
    val isPublic: Boolean = false,
    val allowAllPlayback: Boolean = true,
    val vibeTag: String = "Vibe Malam",
    val genreTag: String = "Indie & R&B",
    val bio: String = "Dengar lagu bareng secara langsung",
    val participants: List<TwinParticipant> = emptyList(),
    val queue: List<TwinQueueItem> = emptyList(),
    val pendingRequests: List<TwinQueueItem> = emptyList(),
    val messages: List<TwinChatMessage> = emptyList(),
    val floatingPulses: List<TwinPulseReaction> = emptyList(),
    val publicRooms: List<TwinPublicRoomSummary> = emptyList(),
    val syncedTrack: Track? = null,
    val syncedIsPlaying: Boolean = false,
    val syncedPositionSec: Double = 0.0,
    val peakListenerCount: Int = 0,
    val totalStreamCount: Int = 0,
    val topStreamedTracks: List<TwinTrackStreamStat> = emptyList(),
    val listenerSamples: List<TwinListenerSample> = emptyList(),
    val errorMessage: String? = null
)

@Serializable
data class SupabaseProfileDto(
    val id: String,
    val username: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("friend_code") val friendCode: String? = null,
    val bio: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("listening_minutes") val listeningMinutes: Int? = null,
    @SerialName("twin_friends") val twinFriends: Int? = null,
    @SerialName("daily_streak") val dailyStreak: Int? = null,
    @SerialName("mood_tags") val moodTags: List<String>? = null
)

@Serializable
data class SupabaseFavoriteDto(
    @SerialName("user_id") val userId: String,
    @SerialName("track_id") val trackId: String
)

@Serializable
data class SupabasePlaybackHistoryDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("track_id") val trackId: String,
    val title: String,
    val artist: String,
    val album: String = "",
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("duration_listened_ms") val durationListenedMs: Long = 0L,
    @SerialName("played_at_ms") val playedAtMs: Long
)

@Serializable
data class SupabasePlaylistDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    val name: String,
    val description: String? = "",
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("is_public") val isPublic: Boolean = false,
    @SerialName("created_at") val createdAt: JsonElement? = null,
    @SerialName("updated_at") val updatedAt: JsonElement? = null
)

@Serializable
data class SupabasePlaylistTrackDto(
    val id: String,
    @SerialName("playlist_id") val playlistId: String,
    @SerialName("track_id") val trackId: String,
    val title: String,
    val artist: String,
    val album: String? = "",
    @SerialName("artwork_url") val artworkUrl: String? = null,
    @SerialName("duration_ms") val durationMs: Long = 0L,
    val source: String? = "nocty",
    val position: Int = 0,
    @SerialName("added_at") val addedAt: JsonElement? = null
)

enum class ManualMoodOverride(
    val code: String,
    val labelId: String,
    val labelEn: String,
    val emoji: String
) {
    AUTO("auto", "Otomatis", "Auto", "✨"),
    FOCUS("focus", "Fokus", "Focus", "💼"),
    MELANCHOLIC("galau", "Galau", "Melancholic", "🌧️"),
    ENERGETIC("semangat", "Semangat", "Energetic", "⚡"),
    CHILL("santai", "Santai", "Chill", "🎧");

    companion object {
        fun fromCode(code: String?): ManualMoodOverride =
            entries.firstOrNull { it.code == code } ?: AUTO
    }
}

enum class DetectedActivityType {
    OFFICE_FOCUS,
    COMMUTE_WORKOUT,
    LATE_NIGHT_REST,
    DAILY_CHILL
}

enum class DetectedEmotionType {
    FOCUSED,
    MELANCHOLIC,
    RESTLESS_NEED_REFRESH,
    ENERGETIC_HAPPY,
    CALM
}

data class SmartMoodContextState(
    val overrideMode: ManualMoodOverride = ManualMoodOverride.AUTO,
    val activityType: DetectedActivityType = DetectedActivityType.DAILY_CHILL,
    val emotionType: DetectedEmotionType = DetectedEmotionType.CALM,
    val emoji: String = "🎧",
    val displayBadgeId: String = "🎧 Santai Harian",
    val displayBadgeEn: String = "🎧 Daily Chill",
    val shortLabelId: String = "🎧 Santai",
    val shortLabelEn: String = "🎧 Chill",
    val reasonId: String = "Menyesuaikan vibe musik secara otomatis",
    val reasonEn: String = "Automatically adapting to your listening vibe",
    val subgenreHints: List<String> = listOf("indie pop", "chill groove", "acoustic pop"),
    val isLockedManually: Boolean = false,
    val isRefreshingQueue: Boolean = false
)

enum class RadioDjVoiceStyle(
    val code: String,
    val supabaseFolder: String,
    val labelId: String,
    val labelEn: String,
    val descId: String,
    val descEn: String,
    val edgeVoiceName: String,
    val elevenLabsVoiceId: String
) {
    COWOK(
        code = "cowok",
        supabaseFolder = "cowok",
        labelId = "Cowok",
        labelEn = "Cowok",
        descId = "Suara penyiar pria",
        descEn = "Male radio host voice",
        edgeVoiceName = "id-ID-ArdiNeural",
        elevenLabsVoiceId = "pNInz6obpgDQGcFmaJgB"
    ),
    CEWEK(
        code = "cewek",
        supabaseFolder = "cewek",
        labelId = "Cewek",
        labelEn = "Cewek",
        descId = "Suara penyiar wanita",
        descEn = "Female radio host voice",
        edgeVoiceName = "id-ID-GadisNeural",
        elevenLabsVoiceId = "pNInz6obpgDQGcFmaJgB"
    );

    companion object {
        fun fromCode(code: String?): RadioDjVoiceStyle = when (code?.lowercase()) {
            "cewek", "late_night_calm" -> CEWEK
            else -> COWOK
        }
    }
}

data class RadioDjBroadcastState(
    val isSpeaking: Boolean = false,
    val isLoading: Boolean = false,
    val isMiniPodcast: Boolean = false,
    val subtitleText: String = "",
    val category: String = "",
    val sourceLabel: String = "",
    val voiceStyle: RadioDjVoiceStyle = RadioDjVoiceStyle.COWOK,
    val workerCallsUsedToday: Int = 0,
    val workerCallsLimitPerDay: Int = 3,
    val errorMessage: String? = null
)


