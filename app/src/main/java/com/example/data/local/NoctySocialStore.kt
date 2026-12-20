package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.InAppNotificationItem
import com.example.data.model.SocialFeedComment
import com.example.data.model.SocialFeedItem
import com.example.data.model.SocialUserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

private val Context.noctySocialDataStore: DataStore<Preferences> by preferencesDataStore(name = "nocty_social_store")

class NoctySocialStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val SOCIAL_USERS_JSON = stringPreferencesKey("social_users_json")
        val SOCIAL_FEED_JSON = stringPreferencesKey("social_feed_json")
        val MY_LISTENING_NOTE = stringPreferencesKey("my_listening_note")
        val NOTIFICATIONS_JSON = stringPreferencesKey("in_app_notifications_json")
        val LAST_PLAY_TIMESTAMP_MS = longPreferencesKey("last_play_timestamp_ms")
        val LAST_STREAK_REMINDER_DAY = stringPreferencesKey("last_streak_reminder_day")
    }

    val socialUsersFlow: Flow<List<SocialUserProfile>> = context.noctySocialDataStore.data.map { prefs ->
        decodeUsers(prefs)
    }.flowOn(Dispatchers.Default)

    val socialFeedFlow: Flow<List<SocialFeedItem>> = context.noctySocialDataStore.data.map { prefs ->
        decodeFeed(prefs)
    }.flowOn(Dispatchers.Default)

    val myListeningNoteFlow: Flow<String> = context.noctySocialDataStore.data.map { prefs ->
        prefs[Keys.MY_LISTENING_NOTE] ?: ""
    }.flowOn(Dispatchers.Default)

    val notificationsFlow: Flow<List<InAppNotificationItem>> = context.noctySocialDataStore.data.map { prefs ->
        decodeNotifications(prefs)
    }.flowOn(Dispatchers.Default)

    suspend fun setMyListeningNote(note: String) {
        context.noctySocialDataStore.edit { prefs ->
            prefs[Keys.MY_LISTENING_NOTE] = note.trim().take(80)
        }
    }

    suspend fun toggleFollowUser(userId: String): Pair<SocialUserProfile?, Boolean> {
        var target: SocialUserProfile? = null
        var nowFollowing = false
        context.noctySocialDataStore.edit { prefs ->
            val current = decodeUsers(prefs)
            val updated = current.map { u ->
                if (u.id == userId) {
                    nowFollowing = !u.isFollowing
                    u.copy(isFollowing = nowFollowing).also { target = it }
                } else u
            }
            prefs[Keys.SOCIAL_USERS_JSON] = json.encodeToString(updated)
        }
        return target to nowFollowing
    }

    suspend fun followUserById(userId: String): SocialUserProfile? {
        var target: SocialUserProfile? = null
        context.noctySocialDataStore.edit { prefs ->
            val current = decodeUsers(prefs)
            val updated = current.map { u ->
                if (u.id == userId) {
                    u.copy(isFollowing = true).also { target = it }
                } else u
            }
            prefs[Keys.SOCIAL_USERS_JSON] = json.encodeToString(updated)
        }
        return target
    }

    suspend fun upsertDiscoveredUsers(users: List<SocialUserProfile>) {
        if (users.isEmpty()) return
        context.noctySocialDataStore.edit { prefs ->
            val current = decodeUsers(prefs)
            val byId = current.associateByTo(LinkedHashMap()) { it.id }
            for (incoming in users) {
                val existing = byId[incoming.id]
                byId[incoming.id] = if (existing != null) {
                    existing.copy(
                        username = incoming.username.ifBlank { existing.username },
                        displayName = incoming.displayName.ifBlank { existing.displayName },
                        friendCode = incoming.friendCode.ifBlank { existing.friendCode },
                        bio = incoming.bio.ifBlank { existing.bio },
                        avatarUrl = incoming.avatarUrl ?: existing.avatarUrl,
                        streakDays = maxOf(existing.streakDays, incoming.streakDays),
                        tierNumber = maxOf(existing.tierNumber, incoming.tierNumber),
                        favoriteArtists = incoming.favoriteArtists.ifEmpty { existing.favoriteArtists }
                    )
                } else {
                    incoming
                }
            }
            prefs[Keys.SOCIAL_USERS_JSON] = json.encodeToString(byId.values.toList())
        }
    }

    suspend fun reactToNote(userId: String, emoji: String) {
        context.noctySocialDataStore.edit { prefs ->
            val current = decodeUsers(prefs)
            val updated = current.map { u ->
                if (u.id == userId) {
                    val nextEmoji = if (u.noteReactionEmoji == emoji) null else emoji
                    u.copy(noteReactionEmoji = nextEmoji)
                } else u
            }
            prefs[Keys.SOCIAL_USERS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun addCommentToFeed(
        feedId: String,
        authorHandle: String,
        authorName: String,
        text: String
    ) {
        val clean = text.trim()
        if (clean.isBlank()) return
        context.noctySocialDataStore.edit { prefs ->
            val current = decodeFeed(prefs)
            val newComment = SocialFeedComment(
                id = "cmt_${UUID.randomUUID().toString().take(8)}",
                authorHandle = authorHandle,
                authorName = authorName,
                text = clean,
                timestampMs = System.currentTimeMillis()
            )
            val updated = current.map { item ->
                if (item.id == feedId) {
                    item.copy(comments = (item.comments + newComment).takeLast(30))
                } else item
            }
            prefs[Keys.SOCIAL_FEED_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun toggleLikeFeedItem(feedId: String) {
        context.noctySocialDataStore.edit { prefs ->
            val current = decodeFeed(prefs)
            val updated = current.map { item ->
                if (item.id == feedId) {
                    val liked = !item.isLikedByMe
                    val count = (item.likeCount + if (liked) 1 else -1).coerceAtLeast(0)
                    item.copy(isLikedByMe = liked, likeCount = count)
                } else item
            }
            prefs[Keys.SOCIAL_FEED_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun addNotification(item: InAppNotificationItem) {
        context.noctySocialDataStore.edit { prefs ->
            val current = decodeNotifications(prefs)
            val deduped = current.filterNot { it.id == item.id }
            prefs[Keys.NOTIFICATIONS_JSON] = json.encodeToString((listOf(item) + deduped).take(50))
        }
    }

    suspend fun markNotificationRead(id: String, markActionTaken: Boolean = false) {
        context.noctySocialDataStore.edit { prefs ->
            val current = decodeNotifications(prefs)
            val updated = current.map { n ->
                if (n.id == id) {
                    n.copy(
                        isRead = true,
                        actionTaken = if (markActionTaken) true else n.actionTaken
                    )
                } else n
            }
            prefs[Keys.NOTIFICATIONS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun markAllNotificationsRead() {
        context.noctySocialDataStore.edit { prefs ->
            val current = decodeNotifications(prefs)
            prefs[Keys.NOTIFICATIONS_JSON] = json.encodeToString(current.map { it.copy(isRead = true) })
        }
    }

    suspend fun recordPlaybackToday() {
        context.noctySocialDataStore.edit { prefs ->
            prefs[Keys.LAST_PLAY_TIMESTAMP_MS] = System.currentTimeMillis()
        }
    }

    private fun decodeUsers(prefs: Preferences): List<SocialUserProfile> {
        val raw = prefs[Keys.SOCIAL_USERS_JSON]
        return if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<SocialUserProfile>>(raw) }
            .getOrDefault(emptyList())
            .filterNot { it.id in LEGACY_DEMO_USER_IDS }
    }

    private fun decodeFeed(prefs: Preferences): List<SocialFeedItem> {
        val raw = prefs[Keys.SOCIAL_FEED_JSON]
        return if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<SocialFeedItem>>(raw) }
            .getOrDefault(emptyList())
            .filterNot { it.id in LEGACY_DEMO_FEED_IDS }
    }

    private fun decodeNotifications(prefs: Preferences): List<InAppNotificationItem> {
        val raw = prefs[Keys.NOTIFICATIONS_JSON]
        return if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<InAppNotificationItem>>(raw) }
            .getOrDefault(emptyList())
            .filterNot { it.id in LEGACY_DEMO_NOTIFICATION_IDS }
    }

    private companion object {
        val LEGACY_DEMO_USER_IDS = setOf(
            "friend_nara",
            "friend_kael",
            "friend_raka",
            "peer_mika",
            "peer_diandra"
        )
        val LEGACY_DEMO_FEED_IDS = setOf("feed_1", "feed_2", "feed_3", "feed_4")
        val LEGACY_DEMO_NOTIFICATION_IDS = setOf(
            "notif_follow_mika",
            "notif_send_nara",
            "notif_blend_kael"
        )
    }
}
