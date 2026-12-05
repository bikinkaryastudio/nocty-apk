package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.i18n.NoctyLanguage
import com.example.ui.theme.NoctyThemeMode
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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
    LYRICS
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
    val createdAtMs: Long = System.currentTimeMillis()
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
    val followersCount: Int = 342,
    val followingCount: Int = 6,
    val listeningMinutes: Int = 342,
    val twinFriendsCount: Int = 6,
    val dailyStreak: Int = 7,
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
    APPEARANCE,
    AUDIO_DSP,
    DYNAMIC_ISLAND_LOCK,
    STORAGE_UPDATES
}

enum class DynamicIslandModel(val code: String) {
    CAPSULE("capsule"),
    CONCAVE_NOTCH("concave_notch");

    companion object {
        fun fromCode(code: String?): DynamicIslandModel =
            entries.firstOrNull { it.code == code } ?: CAPSULE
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
    val audioQuality: AudioQuality = AudioQuality.HIGH,
    val gaplessPlayback: Boolean = true,
    val crossfadeSeconds: Int = 3,
    val volumeNormalization: Boolean = true,
    val defaultPitchLock: Boolean = true,
    val backgroundKeepAlive: Boolean = true,
    val floatingDynamicIslandEnabled: Boolean = true,
    val hasUserSetDynamicIsland: Boolean = false,
    val dynamicIslandModel: DynamicIslandModel = DynamicIslandModel.CAPSULE,
    val dynamicIslandMaterial: DynamicIslandMaterial = DynamicIslandMaterial.OLED_BLACK,
    val dynamicIslandOffsetX: Int = 0,
    val lockScreenWidgetEnabled: Boolean = true,
    val lockScreenStyle: LockScreenStyle = LockScreenStyle.GLASS_FROSTED,
    val hasDismissedPermissionPrompt: Boolean = false,
    val activeAppIconKey: String = "default"
)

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
    val critterId: String = "kapibara"
)

data class TwinChatMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val timestampMs: Long,
    val isSystem: Boolean = false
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

data class TwinPublicRoomSummary(
    val code: String,
    val name: String,
    val hostName: String,
    val participantCount: Int,
    val maxParticipants: Int,
    val currentTrackTitle: String?,
    val currentTrackArtist: String?,
    val currentTrackCover: String?
)

data class TwinRoomUiState(
    val connectionStatus: TwinConnectionStatus = TwinConnectionStatus.DISCONNECTED,
    val roomCode: String? = null,
    val roomName: String = "Nocty Twin Lounge",
    val isHost: Boolean = false,
    val isPublic: Boolean = false,
    val allowAllPlayback: Boolean = true,
    val participants: List<TwinParticipant> = emptyList(),
    val queue: List<TwinQueueItem> = emptyList(),
    val pendingRequests: List<TwinQueueItem> = emptyList(),
    val messages: List<TwinChatMessage> = emptyList(),
    val floatingPulses: List<TwinPulseReaction> = emptyList(),
    val publicRooms: List<TwinPublicRoomSummary> = emptyList(),
    val syncedTrack: Track? = null,
    val syncedIsPlaying: Boolean = false,
    val syncedPositionSec: Double = 0.0,
    val errorMessage: String? = null
)

@Serializable
data class SupabaseProfileDto(
    val id: String,
    val username: String? = null,
    @SerialName("display_name") val displayName: String? = null,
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
