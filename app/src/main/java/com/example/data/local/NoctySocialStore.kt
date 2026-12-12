package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.InAppNotificationItem
import com.example.data.model.NoctyNotificationType
import com.example.data.model.SocialFeedActivityType
import com.example.data.model.SocialFeedComment
import com.example.data.model.SocialFeedItem
import com.example.data.model.SocialPublicPlaylistSummary
import com.example.data.model.SocialUserProfile
import com.example.data.model.Track
import kotlinx.coroutines.flow.Flow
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
        val raw = prefs[Keys.SOCIAL_USERS_JSON]
        if (raw.isNullOrBlank()) defaultSocialUsers()
        else runCatching { json.decodeFromString<List<SocialUserProfile>>(raw) }
            .getOrDefault(defaultSocialUsers())
            .ifEmpty { defaultSocialUsers() }
    }

    val socialFeedFlow: Flow<List<SocialFeedItem>> = context.noctySocialDataStore.data.map { prefs ->
        val raw = prefs[Keys.SOCIAL_FEED_JSON]
        if (raw.isNullOrBlank()) defaultSocialFeed()
        else runCatching { json.decodeFromString<List<SocialFeedItem>>(raw) }
            .getOrDefault(defaultSocialFeed())
            .ifEmpty { defaultSocialFeed() }
    }

    val myListeningNoteFlow: Flow<String> = context.noctySocialDataStore.data.map { prefs ->
        prefs[Keys.MY_LISTENING_NOTE] ?: "Lagi nyari vibe tengah malam 🎧"
    }

    val notificationsFlow: Flow<List<InAppNotificationItem>> = context.noctySocialDataStore.data.map { prefs ->
        val raw = prefs[Keys.NOTIFICATIONS_JSON]
        if (raw.isNullOrBlank()) defaultNotifications()
        else runCatching { json.decodeFromString<List<InAppNotificationItem>>(raw) }
            .getOrDefault(defaultNotifications())
            .ifEmpty { defaultNotifications() }
    }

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
        return if (raw.isNullOrBlank()) defaultSocialUsers()
        else runCatching { json.decodeFromString<List<SocialUserProfile>>(raw) }
            .getOrDefault(defaultSocialUsers())
            .ifEmpty { defaultSocialUsers() }
    }

    private fun decodeFeed(prefs: Preferences): List<SocialFeedItem> {
        val raw = prefs[Keys.SOCIAL_FEED_JSON]
        return if (raw.isNullOrBlank()) defaultSocialFeed()
        else runCatching { json.decodeFromString<List<SocialFeedItem>>(raw) }
            .getOrDefault(defaultSocialFeed())
            .ifEmpty { defaultSocialFeed() }
    }

    private fun decodeNotifications(prefs: Preferences): List<InAppNotificationItem> {
        val raw = prefs[Keys.NOTIFICATIONS_JSON]
        return if (raw.isNullOrBlank()) defaultNotifications()
        else runCatching { json.decodeFromString<List<InAppNotificationItem>>(raw) }
            .getOrDefault(defaultNotifications())
            .ifEmpty { defaultNotifications() }
    }

    private fun defaultSocialUsers(): List<SocialUserProfile> {
        val now = System.currentTimeMillis()
        val multo = Track(
            id = "soc_multo",
            title = "Multo",
            artist = "Cup of Joe",
            album = "Silakbo",
            durationMs = 238_000L,
            coverUrl = "https://is1-ssl.mzstatic.com/image/thumb/Music211/v4/67/6d/c2/676dc23b-18a8-e25f-1ec0-6ffbe2f8236d/cover.jpg/600x600bb.jpg"
        )
        val satuBulan = Track(
            id = "soc_satubulan",
            title = "Satu Bulan",
            artist = "Bernadya",
            album = "Sialnya, Hidup Harus Tetap Berjalan",
            durationMs = 200_000L,
            coverUrl = "https://is1-ssl.mzstatic.com/image/thumb/Music221/v4/9b/c5/b6/9bc5b6f3-0d1c-85a8-6348-347ef793cd7a/cover.jpg/600x600bb.jpg"
        )
        val aboutYou = Track(
            id = "soc_aboutyou",
            title = "About You",
            artist = "The 1975",
            album = "Being Funny in a Foreign Language",
            durationMs = 326_000L,
            coverUrl = "https://is1-ssl.mzstatic.com/image/thumb/Music112/v4/7c/01/5e/7c015e93-8e4c-fc4d-b65b-15c10c659d5e/cover.jpg/600x600bb.jpg"
        )
        val evaluations = Track(
            id = "soc_eval",
            title = "Evaluasi",
            artist = "Hindia",
            album = "Menari dengan Bayangan",
            durationMs = 194_000L
        )
        val xxl = Track(
            id = "soc_xxl",
            title = "XXL",
            artist = "LANY",
            album = "a beautiful blur",
            durationMs = 207_000L
        )
        val blue = Track(
            id = "soc_blue",
            title = "blue",
            artist = "yung kai",
            album = "blue",
            durationMs = 214_000L
        )
        val secukupnya = Track(
            id = "soc_secukupnya",
            title = "Secukupnya",
            artist = "Hindia",
            album = "Menari dengan Bayangan",
            durationMs = 205_000L
        )

        return listOf(
            SocialUserProfile(
                id = "friend_nara",
                username = "narakirana",
                displayName = "Nara Kirana",
                friendCode = "NCTY-NARA9",
                bio = "Midnight indie & late night Automix enthusiast.",
                critterId = "deluxe_aether",
                tierNumber = 6,
                streakDays = 21,
                isPublicAccount = true,
                isFollowing = true,
                followsMe = true,
                currentTrack = multo,
                listeningNote = "Bridge-nya masih bikin merinding jam 1 pagi",
                noteUpdatedAtMs = now - 300_000L,
                favoriteArtists = listOf("Cup of Joe", "Hindia", "LANY", "NIKI"),
                topTracks = listOf(multo, xxl, evaluations),
                publicPlaylists = listOf(
                    SocialPublicPlaylistSummary(
                        id = "pub_nara_1",
                        name = "2AM Liquid Glass",
                        subtitle = "Indies & Dream Pop • 3 lagu",
                        tracks = listOf(multo, aboutYou, blue)
                    )
                )
            ),
            SocialUserProfile(
                id = "friend_kael",
                username = "kael_sound",
                displayName = "Kael Pratama",
                friendCode = "NCTY-KAEL5",
                bio = "Bernadya + Hindia on loop until morning.",
                critterId = "critter_bunga",
                tierNumber = 5,
                streakDays = 14,
                isPublicAccount = true,
                isFollowing = true,
                followsMe = true,
                currentTrack = satuBulan,
                listeningNote = "Lagi galau produktif sambil ngoding ✨",
                noteUpdatedAtMs = now - 900_000L,
                favoriteArtists = listOf("Bernadya", "Hindia", "Tulus", "Mahalini"),
                topTracks = listOf(satuBulan, secukupnya, evaluations),
                publicPlaylists = listOf(
                    SocialPublicPlaylistSummary(
                        id = "pub_kael_1",
                        name = "Senja & Kembali Pulang",
                        subtitle = "Pop Lokal Akustik • 3 lagu",
                        tracks = listOf(satuBulan, evaluations, secukupnya)
                    )
                )
            ),
            SocialUserProfile(
                id = "friend_raka",
                username = "rakavinyl",
                displayName = "Raka Mahendra",
                friendCode = "NCTY-RAKA3",
                bio = "Collector of nocturnal synth & The 1975 bootlegs.",
                critterId = "kapibara",
                tierNumber = 3,
                streakDays = 9,
                isPublicAccount = true,
                isFollowing = true,
                followsMe = false,
                currentTrack = aboutYou,
                listeningNote = "Saksofon About You paling enak pakai Bass +4dB",
                noteUpdatedAtMs = now - 1_800_000L,
                favoriteArtists = listOf("The 1975", "LANY", "Cigarettes After Sex"),
                topTracks = listOf(aboutYou, xxl, blue),
                publicPlaylists = listOf(
                    SocialPublicPlaylistSummary(
                        id = "pub_raka_1",
                        name = "Nocturnal Synth Drive",
                        subtitle = "Midnight Road • 3 lagu",
                        tracks = listOf(aboutYou, xxl, multo)
                    )
                )
            ),
            SocialUserProfile(
                id = "peer_mika",
                username = "mika.lofi",
                displayName = "Mikael Senja",
                friendCode = "NCTY-MIKA7",
                bio = "Fokus mode: Hindia, LANY & NIKI.",
                critterId = "kapibara",
                tierNumber = 4,
                streakDays = 12,
                isPublicAccount = true,
                isFollowing = false,
                followsMe = true,
                currentTrack = evaluations,
                listeningNote = "Basuh jiwa sebelum deadline besok 🎧",
                noteUpdatedAtMs = now - 2_400_000L,
                favoriteArtists = listOf("Hindia", "LANY", "NIKI", "Feast"),
                topTracks = listOf(evaluations, xxl, secukupnya),
                publicPlaylists = listOf(
                    SocialPublicPlaylistSummary(
                        id = "pub_mika_1",
                        name = "Lofi Fokus Malam",
                        subtitle = "Chill & Indie • 3 lagu",
                        tracks = listOf(evaluations, blue, xxl)
                    )
                )
            ),
            SocialUserProfile(
                id = "peer_diandra",
                username = "diandra.wav",
                displayName = "Diandra Laras",
                friendCode = "NCTY-DIAN2",
                bio = "Dream pop, soft ballads & vinyl mornings.",
                critterId = "critter_bunga",
                tierNumber = 5,
                streakDays = 17,
                isPublicAccount = true,
                isFollowing = false,
                followsMe = false,
                currentTrack = blue,
                listeningNote = "Suka banget transisi Automix di lagu ini 🌊",
                noteUpdatedAtMs = now - 3_600_000L,
                favoriteArtists = listOf("yung kai", "LANY", "Bernadya", "The 1975"),
                topTracks = listOf(blue, satuBulan, aboutYou),
                publicPlaylists = listOf(
                    SocialPublicPlaylistSummary(
                        id = "pub_dian_1",
                        name = "Soft Morning Velvet",
                        subtitle = "Dreamy Acoustics • 3 lagu",
                        tracks = listOf(blue, satuBulan, multo)
                    )
                )
            )
        )
    }

    private fun defaultSocialFeed(): List<SocialFeedItem> {
        val now = System.currentTimeMillis()
        val users = defaultSocialUsers()
        val nara = users[0]
        val kael = users[1]
        val raka = users[2]
        return listOf(
            SocialFeedItem(
                id = "feed_1",
                authorUserId = nara.id,
                authorName = nara.displayName,
                authorHandle = nara.username,
                authorCritterId = nara.critterId,
                activityType = SocialFeedActivityType.LYRIC_CARD,
                headline = "Lyric Card • Tengah Malam",
                caption = "Baris lirik paling kena malam ini.",
                quoteText = "Hindi na makalaya, dinadalaw mo 'ko bawat gabi...",
                badgeLabel = "LYRIC CARD",
                track = nara.currentTrack!!,
                createdAtMs = now - 1_200_000L,
                likeCount = 14,
                comments = listOf(
                    SocialFeedComment(
                        id = "fc_1",
                        authorHandle = kael.username,
                        authorName = kael.displayName,
                        text = "Bridge ini emang juara sih 😭",
                        timestampMs = now - 900_000L
                    )
                )
            ),
            SocialFeedItem(
                id = "feed_2",
                authorUserId = kael.id,
                authorName = kael.displayName,
                authorHandle = kael.username,
                authorCritterId = kael.critterId,
                activityType = SocialFeedActivityType.AI_ROAST,
                headline = "NOCTY Roast • Mode Pedas",
                caption = "Kepergok replay lagu galau 9 kali berturut-turut!",
                quoteText = "Jam 01.40 masih muter Bernadya? Headset-nya aja capek dengerin curhatanmu.",
                badgeLabel = "AI ROAST",
                track = kael.currentTrack!!,
                createdAtMs = now - 4_500_000L,
                likeCount = 23
            ),
            SocialFeedItem(
                id = "feed_3",
                authorUserId = raka.id,
                authorName = raka.displayName,
                authorHandle = raka.username,
                authorCritterId = raka.critterId,
                activityType = SocialFeedActivityType.DEPTH_COLLAGE,
                headline = "3D Depth Collage Poster",
                caption = "Nyobain Depth Studio buat cover The 1975!",
                badgeLabel = "3D COLLAGE",
                track = raka.currentTrack!!,
                createdAtMs = now - 10_800_000L,
                likeCount = 19
            ),
            SocialFeedItem(
                id = "feed_4",
                authorUserId = nara.id,
                authorName = nara.displayName,
                authorHandle = nara.username,
                authorCritterId = nara.critterId,
                activityType = SocialFeedActivityType.STREAK_MILESTONE,
                headline = "21 Hari Streak Musik 🔥",
                caption = "Konsisten dengerin musik tiap malam bareng NOCTY!",
                badgeLabel = "STREAK 21H",
                track = nara.topTracks[1],
                createdAtMs = now - 28_800_000L,
                likeCount = 31
            )
        )
    }

    private fun defaultNotifications(): List<InAppNotificationItem> {
        val now = System.currentTimeMillis()
        val mikaTrack = Track(
            id = "notif_eval",
            title = "Evaluasi",
            artist = "Hindia",
            album = "Menari dengan Bayangan",
            durationMs = 194_000L
        )
        val multo = Track(
            id = "notif_multo",
            title = "Multo",
            artist = "Cup of Joe",
            album = "Silakbo",
            durationMs = 238_000L
        )
        return listOf(
            InAppNotificationItem(
                id = "notif_follow_mika",
                typeCode = NoctyNotificationType.NEW_FOLLOWER.code,
                title = "Pengikut Baru",
                body = "@mika.lofi mulai mengikutimu • 88% Sefrekuensi",
                createdAtMs = now - 1_500_000L,
                isRead = false,
                actorUserId = "peer_mika",
                actorHandle = "mika.lofi",
                actorName = "Mikael Senja",
                deepLinkUri = "nocty://profile/mika.lofi"
            ),
            InAppNotificationItem(
                id = "notif_send_nara",
                typeCode = NoctyNotificationType.SEND_SONG.code,
                title = "Nara menitipkan lagu 🎧",
                body = "\"Dengerin intro-nya di Automix, pas buat malam ini\" — Multo",
                createdAtMs = now - 4_200_000L,
                isRead = false,
                actorUserId = "friend_nara",
                actorHandle = "narakirana",
                actorName = "Nara Kirana",
                attachedTrack = multo,
                deepLinkUri = "nocty://play/notif_multo"
            ),
            InAppNotificationItem(
                id = "notif_blend_kael",
                typeCode = NoctyNotificationType.BLEND_UPDATE.code,
                title = "Playlist Blend Diperbarui",
                body = "Blend kamu & @kael_sound punya 4 lagu baru minggu ini.",
                createdAtMs = now - 96_000_000L,
                isRead = true,
                actorUserId = "friend_kael",
                actorHandle = "kael_sound",
                actorName = "Kael Pratama",
                attachedTrack = mikaTrack,
                deepLinkUri = "nocty://social"
            )
        )
    }
}
