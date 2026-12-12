package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
data class SocialPublicPlaylistSummary(
    val id: String,
    val name: String,
    val subtitle: String,
    val tracks: List<Track> = emptyList()
)

@Serializable
data class SocialUserProfile(
    val id: String,
    val username: String,
    val displayName: String,
    val friendCode: String,
    val bio: String = "",
    val avatarUrl: String? = null,
    val critterId: String = "kapibara",
    val tierNumber: Int = 4,
    val streakDays: Int = 5,
    val isPublicAccount: Boolean = true,
    val isFollowing: Boolean = false,
    val followsMe: Boolean = false,
    val currentTrack: Track? = null,
    val listeningNote: String = "",
    val noteUpdatedAtMs: Long = 0L,
    val noteReactionEmoji: String? = null,
    val favoriteArtists: List<String> = emptyList(),
    val topTracks: List<Track> = emptyList(),
    val publicPlaylists: List<SocialPublicPlaylistSummary> = emptyList()
) {
    val isMutual: Boolean get() = isFollowing && followsMe
}

@Serializable
enum class SocialFeedActivityType {
    LYRIC_CARD,
    DEPTH_COLLAGE,
    STREAK_MILESTONE,
    AI_ROAST
}

@Serializable
data class SocialFeedComment(
    val id: String,
    val authorHandle: String,
    val authorName: String,
    val text: String,
    val timestampMs: Long
)

@Serializable
data class SocialFeedItem(
    val id: String,
    val authorUserId: String,
    val authorName: String,
    val authorHandle: String,
    val authorCritterId: String = "kapibara",
    val activityType: SocialFeedActivityType,
    val headline: String,
    val caption: String,
    val quoteText: String? = null,
    val badgeLabel: String = "",
    val track: Track,
    val createdAtMs: Long,
    val comments: List<SocialFeedComment> = emptyList(),
    val isLikedByMe: Boolean = false,
    val likeCount: Int = 0
)

data class RadarFrequencyMatch(
    val user: SocialUserProfile,
    val matchPercent: Int,
    val sharedArtists: List<String>,
    val reasonId: String,
    val reasonEn: String
)

enum class NoctyNotificationType(val code: String) {
    NEW_FOLLOWER("new_follower"),
    SEND_SONG("send_song"),
    TWIN_INVITE("twin_invite"),
    APP_UPDATE("app_update"),
    BLEND_UPDATE("blend_update"),
    STREAK_REMINDER("streak_reminder");

    companion object {
        fun fromCode(code: String?): NoctyNotificationType =
            entries.firstOrNull { it.code == code } ?: APP_UPDATE
    }
}

@Serializable
data class InAppNotificationItem(
    val id: String,
    val typeCode: String,
    val title: String,
    val body: String,
    val createdAtMs: Long,
    val isRead: Boolean = false,
    val actorUserId: String? = null,
    val actorHandle: String? = null,
    val actorName: String? = null,
    val attachedTrack: Track? = null,
    val twinRoomCode: String? = null,
    val deepLinkUri: String? = null,
    val actionTaken: Boolean = false
) {
    val type: NoctyNotificationType get() = NoctyNotificationType.fromCode(typeCode)
}

@Serializable
data class BlendPlaylistPreview(
    val friendUserId: String,
    val friendDisplayName: String,
    val matchScore: Int,
    val playlist: UserPlaylist,
    val sharedArtists: List<String>
)
