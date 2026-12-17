package com.example.data.remote

import android.util.Log
import com.example.data.model.DmMessage
import com.example.data.model.Track
import com.example.data.model.TwinChatMessage
import com.example.data.model.TwinParticipant
import com.example.data.model.TwinPresenceStatus
import com.example.data.model.TwinPublicRoomSummary
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.broadcast
import io.github.jan.supabase.realtime.broadcastFlow
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.util.UUID

@Serializable
data class SupabaseTwinRoomDto(
    val code: String,
    @SerialName("room_name") val roomName: String,
    @SerialName("host_id") val hostId: String,
    @SerialName("host_name") val hostName: String,
    @SerialName("host_avatar_url") val hostAvatarUrl: String? = null,
    @SerialName("host_critter_id") val hostCritterId: String = "kapibara",
    @SerialName("is_public") val isPublic: Boolean = true,
    @SerialName("vibe_tag") val vibeTag: String = "Vibe Malam",
    @SerialName("genre_tag") val genreTag: String = "Indie & R&B",
    val bio: String = "Dengar lagu bareng secara langsung",
    @SerialName("track_id") val trackId: String? = null,
    @SerialName("track_title") val trackTitle: String? = null,
    @SerialName("track_artist") val trackArtist: String? = null,
    @SerialName("track_album") val trackAlbum: String? = null,
    @SerialName("track_cover_url") val trackCoverUrl: String? = null,
    @SerialName("track_stream_url") val trackStreamUrl: String? = null,
    @SerialName("track_preview_url") val trackPreviewUrl: String? = null,
    @SerialName("track_duration_ms") val trackDurationMs: Long = 200_000L,
    @SerialName("is_playing") val isPlaying: Boolean = false,
    @SerialName("position_sec") val positionSec: Double = 0.0,
    @SerialName("max_participants") val maxParticipants: Int = 12,
    @SerialName("updated_at_ms") val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun toTrackOrNull(): Track? {
        val id = trackId?.takeIf { it.isNotBlank() } ?: return null
        val title = trackTitle?.takeIf { it.isNotBlank() } ?: return null
        return Track(
            id = id,
            title = title,
            artist = trackArtist.orEmpty().ifBlank { "Unknown Artist" },
            album = trackAlbum.orEmpty(),
            coverUrl = trackCoverUrl,
            streamUrl = trackStreamUrl,
            previewUrl = trackPreviewUrl,
            durationMs = trackDurationMs.coerceAtLeast(30_000L)
        )
    }
}

@Serializable
data class SupabaseTwinMemberDto(
    val id: String,
    @SerialName("room_code") val roomCode: String,
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("critter_id") val critterId: String = "kapibara",
    @SerialName("is_host") val isHost: Boolean = false,
    @SerialName("in_voice") val inVoice: Boolean = false,
    @SerialName("is_muted") val isMuted: Boolean = true,
    @SerialName("is_speaking") val isSpeaking: Boolean = false,
    @SerialName("presence_status") val presenceStatus: String = "listening",
    @SerialName("joined_at_ms") val joinedAtMs: Long = System.currentTimeMillis()
) {
    fun toParticipant(): TwinParticipant = TwinParticipant(
        id = userId,
        name = displayName,
        isHost = isHost,
        avatarUrl = avatarUrl,
        presence = TwinPresenceStatus.fromCode(presenceStatus),
        critterId = critterId,
        inVoice = inVoice,
        isMuted = isMuted,
        isSpeaking = isSpeaking
    )
}

@Serializable
data class SupabaseDmMessageDto(
    val id: String,
    @SerialName("thread_id") val threadId: String,
    @SerialName("sender_id") val senderId: String,
    @SerialName("recipient_id") val recipientId: String,
    @SerialName("sender_name") val senderName: String,
    val text: String,
    @SerialName("reply_to_id") val replyToId: String? = null,
    @SerialName("reply_preview") val replyPreview: String? = null,
    @SerialName("attached_track_json") val attachedTrackJson: String? = null,
    @SerialName("attached_lyric_quote") val attachedLyricQuote: String? = null,
    @SerialName("reaction_emoji") val reactionEmoji: String? = null,
    @SerialName("created_at_ms") val createdAtMs: Long = System.currentTimeMillis()
)

sealed interface TwinRealtimeSignal {
    data class RoomsCatalogChanged(val rooms: List<TwinPublicRoomSummary>) : TwinRealtimeSignal
    data class RoomUpdated(val room: SupabaseTwinRoomDto) : TwinRealtimeSignal
    data class MembersUpdated(val roomCode: String, val members: List<TwinParticipant>) : TwinRealtimeSignal
    data class ChatReceived(val message: TwinChatMessage) : TwinRealtimeSignal
    data class PulseReceived(val senderName: String, val emoji: String) : TwinRealtimeSignal
    data class PlaybackSynced(val track: Track?, val isPlaying: Boolean, val positionSec: Double) : TwinRealtimeSignal
    data class RoomEnded(val roomCode: String) : TwinRealtimeSignal
}

data class DmRealtimeEvent(
    val dto: SupabaseDmMessageDto,
    val isDelete: Boolean = false
)

class SupabaseTwinAndDmRepository(
    private val supabase: SupabaseClient = SupabaseClientProvider.voiceClient,
    private val authSupabase: SupabaseClient = SupabaseClientProvider.authClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }

    private val _twinSignals = MutableSharedFlow<TwinRealtimeSignal>(extraBufferCapacity = 32)
    val twinSignals: SharedFlow<TwinRealtimeSignal> = _twinSignals.asSharedFlow()

    private val _dmEvents = MutableSharedFlow<DmRealtimeEvent>(extraBufferCapacity = 32)
    val dmEvents: SharedFlow<DmRealtimeEvent> = _dmEvents.asSharedFlow()

    private var lobbyChannel: RealtimeChannel? = null
    private var lobbyJob: Job? = null
    private var activeRoomChannel: RealtimeChannel? = null
    private var activeRoomJob: Job? = null
    private var dmChannel: RealtimeChannel? = null
    private var dmJob: Job? = null

    fun resolveCurrentUserId(fallbackId: String): String =
        runCatching { authSupabase.auth.currentUserOrNull()?.id }.getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: fallbackId

    suspend fun fetchPublicRoomsWithMembers(): List<TwinPublicRoomSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val roomRows = supabase.from(TABLE_TWIN_ROOMS)
                .select {
                    filter { eq("is_public", true) }
                    order(column = "updated_at_ms", order = Order.DESCENDING)
                    limit(30)
                }
                .decodeList<SupabaseTwinRoomDto>()

            if (roomRows.isEmpty()) return@runCatching emptyList()

            val memberRows = runCatching {
                supabase.from(TABLE_TWIN_MEMBERS)
                    .select {
                        limit(200)
                    }
                    .decodeList<SupabaseTwinMemberDto>()
            }.getOrDefault(emptyList())

            val membersByRoom = memberRows.groupBy { it.roomCode }
            roomRows.map { room ->
                val members = membersByRoom[room.code].orEmpty().map { it.toParticipant() }
                TwinPublicRoomSummary(
                    code = room.code,
                    name = room.roomName,
                    hostName = room.hostName,
                    participantCount = members.size.coerceAtLeast(1),
                    maxParticipants = room.maxParticipants.coerceAtLeast(2),
                    currentTrackTitle = room.trackTitle,
                    currentTrackArtist = room.trackArtist,
                    currentTrackCover = room.trackCoverUrl,
                    hostId = room.hostId,
                    hostAvatarUrl = room.hostAvatarUrl,
                    hostCritterId = room.hostCritterId,
                    vibeTag = room.vibeTag,
                    genreTag = room.genreTag,
                    bio = room.bio,
                    voiceCount = members.count { it.inVoice },
                    memberPreviews = members
                )
            }
        }.onFailure { err ->
            Log.w(TAG, "fetchPublicRoomsWithMembers failed: ${err.message}")
        }.getOrDefault(emptyList())
    }

    suspend fun fetchRoomSnapshot(roomCode: String): Pair<SupabaseTwinRoomDto?, List<TwinParticipant>> =
        withContext(Dispatchers.IO) {
            val cleanCode = roomCode.trim().uppercase()
            val room = runCatching {
                supabase.from(TABLE_TWIN_ROOMS)
                    .select { filter { eq("code", cleanCode) } }
                    .decodeSingleOrNull<SupabaseTwinRoomDto>()
            }.getOrNull()
            val members = fetchRoomMembers(cleanCode)
            room to members
        }

    suspend fun fetchRoomMembers(roomCode: String): List<TwinParticipant> = withContext(Dispatchers.IO) {
        val cleanCode = roomCode.trim().uppercase()
        runCatching {
            supabase.from(TABLE_TWIN_MEMBERS)
                .select {
                    filter { eq("room_code", cleanCode) }
                    order(column = "joined_at_ms", order = Order.ASCENDING)
                }
                .decodeList<SupabaseTwinMemberDto>()
                .map { it.toParticipant() }
        }.getOrDefault(emptyList())
    }

    suspend fun upsertRoom(room: SupabaseTwinRoomDto): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            supabase.from(TABLE_TWIN_ROOMS).upsert(room)
            true
        }.onFailure { err ->
            Log.w(TAG, "upsertRoom failed: ${err.message}")
        }.getOrDefault(false)
    }

    suspend fun upsertMember(member: SupabaseTwinMemberDto): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            supabase.from(TABLE_TWIN_MEMBERS).upsert(member)
            true
        }.onFailure { err ->
            Log.w(TAG, "upsertMember failed: ${err.message}")
        }.getOrDefault(false)
    }

    suspend fun updateMemberVoiceState(
        roomCode: String,
        userId: String,
        inVoice: Boolean,
        isMuted: Boolean,
        isSpeaking: Boolean
    ) = withContext(Dispatchers.IO) {
        val cleanCode = roomCode.trim().uppercase()
        val rowId = memberRowId(cleanCode, userId)
        runCatching {
            supabase.from(TABLE_TWIN_MEMBERS).update({
                set("in_voice", inVoice)
                set("is_muted", isMuted)
                set("is_speaking", isSpeaking)
            }) {
                filter { eq("id", rowId) }
            }
        }.onFailure { err ->
            Log.w(TAG, "updateMemberVoiceState failed: ${err.message}")
        }
    }

    suspend fun updateMemberPresence(
        roomCode: String,
        userId: String,
        status: TwinPresenceStatus
    ) = withContext(Dispatchers.IO) {
        val rowId = memberRowId(roomCode.trim().uppercase(), userId)
        runCatching {
            supabase.from(TABLE_TWIN_MEMBERS).update({
                set("presence_status", status.code)
            }) {
                filter { eq("id", rowId) }
            }
        }
    }

    suspend fun updateRoomPlayback(
        roomCode: String,
        track: Track?,
        isPlaying: Boolean,
        positionSec: Double
    ) = withContext(Dispatchers.IO) {
        val cleanCode = roomCode.trim().uppercase()
        runCatching {
            supabase.from(TABLE_TWIN_ROOMS).update({
                set("is_playing", isPlaying)
                set("position_sec", positionSec)
                set("updated_at_ms", System.currentTimeMillis())
                if (track != null) {
                    set("track_id", track.id)
                    set("track_title", track.title)
                    set("track_artist", track.artist)
                    set("track_album", track.album)
                    set("track_cover_url", track.coverUrl)
                    set("track_stream_url", track.streamUrl)
                    set("track_preview_url", track.previewUrl)
                    set("track_duration_ms", track.durationMs)
                }
            }) {
                filter { eq("code", cleanCode) }
            }
        }
        broadcastRoomEvent(
            buildJsonObject {
                put("kind", "playback")
                put("isPlaying", isPlaying)
                put("positionSec", positionSec)
                if (track != null) {
                    put("trackJson", json.encodeToString(track))
                }
            }
        )
    }

    suspend fun removeMember(roomCode: String, userId: String) = withContext(Dispatchers.IO) {
        val rowId = memberRowId(roomCode.trim().uppercase(), userId)
        runCatching {
            supabase.from(TABLE_TWIN_MEMBERS).delete {
                filter { eq("id", rowId) }
            }
        }
    }

    suspend fun deleteRoom(roomCode: String) = withContext(Dispatchers.IO) {
        val cleanCode = roomCode.trim().uppercase()
        runCatching {
            supabase.from(TABLE_TWIN_MEMBERS).delete {
                filter { eq("room_code", cleanCode) }
            }
        }
        runCatching {
            supabase.from(TABLE_TWIN_ROOMS).delete {
                filter { eq("code", cleanCode) }
            }
        }
        broadcastRoomEvent(buildJsonObject { put("kind", "room_ended"); put("code", cleanCode) })
    }

    fun startLobbyRealtimeObserver() {
        if (lobbyJob?.isActive == true) return
        lobbyJob = scope.launch {
            runCatching {
                val ch = supabase.realtime.channel("nocty_twin_lobby_realtime")
                lobbyChannel = ch
                ch.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = TABLE_TWIN_ROOMS
                }.onEach {
                    val refreshed = fetchPublicRoomsWithMembers()
                    _twinSignals.emit(TwinRealtimeSignal.RoomsCatalogChanged(refreshed))
                }.launchIn(this)

                ch.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = TABLE_TWIN_MEMBERS
                }.onEach {
                    val refreshed = fetchPublicRoomsWithMembers()
                    _twinSignals.emit(TwinRealtimeSignal.RoomsCatalogChanged(refreshed))
                }.launchIn(this)

                ch.subscribe()
            }.onFailure { err ->
                Log.w(TAG, "Lobby realtime failed: ${err.message}")
            }
        }
    }

    fun subscribeToRoom(roomCode: String) {
        val cleanCode = roomCode.trim().uppercase()
        unsubscribeFromRoom()
        activeRoomJob = scope.launch {
            runCatching {
                val ch = supabase.realtime.channel("nocty_twin_room_$cleanCode")
                activeRoomChannel = ch

                ch.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = TABLE_TWIN_ROOMS
                    filter("code", FilterOperator.EQ, cleanCode)
                }.onEach { action ->
                    if (action is PostgresAction.Delete) {
                        _twinSignals.emit(TwinRealtimeSignal.RoomEnded(cleanCode))
                    } else {
                        val (roomDto, _) = fetchRoomSnapshot(cleanCode)
                        if (roomDto != null) {
                            _twinSignals.emit(TwinRealtimeSignal.RoomUpdated(roomDto))
                        }
                    }
                }.launchIn(this)

                ch.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = TABLE_TWIN_MEMBERS
                    filter("room_code", FilterOperator.EQ, cleanCode)
                }.onEach {
                    val members = fetchRoomMembers(cleanCode)
                    _twinSignals.emit(TwinRealtimeSignal.MembersUpdated(cleanCode, members))
                }.launchIn(this)

                ch.broadcastFlow<JsonObject>(event = "twin_event").onEach { payload ->
                    handleRoomBroadcast(cleanCode, payload)
                }.launchIn(this)

                ch.subscribe()
            }.onFailure { err ->
                Log.w(TAG, "Room realtime failed ($cleanCode): ${err.message}")
            }
        }
    }

    fun unsubscribeFromRoom() {
        activeRoomJob?.cancel()
        activeRoomJob = null
        val old = activeRoomChannel
        activeRoomChannel = null
        if (old != null) {
            scope.launch {
                runCatching {
                    old.unsubscribe()
                    supabase.realtime.removeChannel(old)
                }
            }
        }
    }

    suspend fun broadcastChat(senderId: String, senderName: String, message: TwinChatMessage) {
        broadcastRoomEvent(
            buildJsonObject {
                put("kind", "chat")
                put("id", message.id)
                put("senderId", senderId)
                put("senderName", senderName)
                put("text", message.text)
                put("timestampMs", message.timestampMs)
                put("isSystem", message.isSystem)
                put("isSnitchBot", message.isSnitchBot)
                message.attachedTrack?.let { put("trackJson", json.encodeToString(it)) }
            }
        )
    }

    suspend fun broadcastPulse(senderName: String, emoji: String) {
        broadcastRoomEvent(
            buildJsonObject {
                put("kind", "pulse")
                put("senderName", senderName)
                put("emoji", emoji)
            }
        )
    }

    private suspend fun broadcastRoomEvent(payload: JsonObject) {
        val ch = activeRoomChannel ?: return
        runCatching {
            ch.broadcast(event = "twin_event", message = payload)
        }
    }

    private suspend fun handleRoomBroadcast(roomCode: String, payload: JsonObject) {
        when (payload["kind"]?.jsonPrimitive?.content) {
            "chat" -> {
                val trackJson = payload["trackJson"]?.jsonPrimitive?.content
                val track = trackJson?.let { runCatching { json.decodeFromString<Track>(it) }.getOrNull() }
                val msg = TwinChatMessage(
                    id = payload["id"]?.jsonPrimitive?.content ?: UUID.randomUUID().toString(),
                    senderId = payload["senderId"]?.jsonPrimitive?.content ?: "",
                    senderName = payload["senderName"]?.jsonPrimitive?.content ?: "Twin",
                    text = payload["text"]?.jsonPrimitive?.content ?: return,
                    timestampMs = payload["timestampMs"]?.jsonPrimitive?.longOrNull ?: System.currentTimeMillis(),
                    isSystem = payload["isSystem"]?.jsonPrimitive?.booleanOrNull ?: false,
                    isSnitchBot = payload["isSnitchBot"]?.jsonPrimitive?.booleanOrNull ?: false,
                    attachedTrack = track
                )
                _twinSignals.emit(TwinRealtimeSignal.ChatReceived(msg))
            }
            "pulse" -> {
                val sender = payload["senderName"]?.jsonPrimitive?.content ?: "Twin"
                val emoji = payload["emoji"]?.jsonPrimitive?.content ?: "❤️"
                _twinSignals.emit(TwinRealtimeSignal.PulseReceived(sender, emoji))
            }
            "playback" -> {
                val trackJson = payload["trackJson"]?.jsonPrimitive?.content
                val track = trackJson?.let { runCatching { json.decodeFromString<Track>(it) }.getOrNull() }
                val isPlaying = payload["isPlaying"]?.jsonPrimitive?.booleanOrNull ?: false
                val pos = payload["positionSec"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                _twinSignals.emit(TwinRealtimeSignal.PlaybackSynced(track, isPlaying, pos))
            }
            "room_ended" -> {
                _twinSignals.emit(TwinRealtimeSignal.RoomEnded(roomCode))
            }
        }
    }

    // --- Supabase Realtime DM Sync ---

    fun startDmRealtimeObserver(myUserId: String) {
        if (dmJob?.isActive == true) return
        dmJob = scope.launch {
            runCatching {
                val ch = supabase.realtime.channel("nocty_dm_realtime")
                dmChannel = ch
                ch.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = TABLE_DM_MESSAGES
                }.onEach { action ->
                    when (action) {
                        is PostgresAction.Insert, is PostgresAction.Update -> {
                            val latest = fetchLatestDmMessages(myUserId, limit = 12)
                            latest.forEach { _dmEvents.emit(DmRealtimeEvent(it, isDelete = false)) }
                        }
                        is PostgresAction.Delete -> Unit
                        else -> Unit
                    }
                }.launchIn(this)

                ch.broadcastFlow<JsonObject>(event = "dm_event").onEach { payload ->
                    val dto = runCatching {
                        json.decodeFromString<SupabaseDmMessageDto>(payload.toString())
                    }.getOrNull() ?: return@onEach
                    if (dto.recipientId == myUserId || dto.senderId == myUserId) {
                        val isDelete = payload["isDelete"]?.jsonPrimitive?.booleanOrNull ?: false
                        _dmEvents.emit(DmRealtimeEvent(dto, isDelete = isDelete))
                    }
                }.launchIn(this)

                ch.subscribe()
            }.onFailure { err ->
                Log.w(TAG, "DM realtime failed: ${err.message}")
            }
        }
    }

    suspend fun fetchLatestDmMessages(myUserId: String, limit: Int = 40): List<SupabaseDmMessageDto> =
        withContext(Dispatchers.IO) {
            runCatching {
                supabase.from(TABLE_DM_MESSAGES)
                    .select {
                        order(column = "created_at_ms", order = Order.DESCENDING)
                        limit(limit.toLong())
                    }
                    .decodeList<SupabaseDmMessageDto>()
                    .filter { it.senderId == myUserId || it.recipientId == myUserId }
            }.getOrDefault(emptyList())
        }

    suspend fun sendDmMessageRemote(
        myUserId: String,
        myDisplayName: String,
        recipientId: String,
        message: DmMessage
    ) = withContext(Dispatchers.IO) {
        val threadKey = canonicalThreadId(myUserId, recipientId)
        val trackJson = message.attachedTrack?.let { json.encodeToString(it) }
        val dto = SupabaseDmMessageDto(
            id = message.id,
            threadId = threadKey,
            senderId = myUserId,
            recipientId = recipientId,
            senderName = myDisplayName,
            text = message.text,
            replyToId = message.replyToMessageId,
            replyPreview = message.replyToPreview,
            attachedTrackJson = trackJson,
            attachedLyricQuote = message.attachedLyricQuote,
            reactionEmoji = message.reactionEmoji,
            createdAtMs = message.timestampMs
        )
        runCatching {
            supabase.from(TABLE_DM_MESSAGES).upsert(dto)
        }.onFailure { err ->
            Log.w(TAG, "sendDmMessageRemote upsert failed: ${err.message}")
        }
        runCatching {
            val encoded = json.parseToJsonElement(json.encodeToString(dto)) as JsonObject
            dmChannel?.broadcast(event = "dm_event", message = encoded)
        }
    }

    suspend fun updateDmReactionRemote(messageId: String, emoji: String?) = withContext(Dispatchers.IO) {
        runCatching {
            supabase.from(TABLE_DM_MESSAGES).update({
                set("reaction_emoji", emoji)
            }) {
                filter { eq("id", messageId) }
            }
        }
    }

    suspend fun deleteDmMessageRemote(messageId: String) = withContext(Dispatchers.IO) {
        runCatching {
            supabase.from(TABLE_DM_MESSAGES).delete {
                filter { eq("id", messageId) }
            }
        }
    }

    fun release() {
        unsubscribeFromRoom()
        lobbyJob?.cancel()
        dmJob?.cancel()
    }

    companion object {
        private const val TAG = "NoctySupabaseRealtime"
        const val TABLE_TWIN_ROOMS = "twin_rooms"
        const val TABLE_TWIN_MEMBERS = "twin_members"
        const val TABLE_DM_MESSAGES = "dm_messages"

        fun memberRowId(roomCode: String, userId: String): String =
            "${roomCode.trim().uppercase()}_${userId.trim()}"

        fun canonicalThreadId(userA: String, userB: String): String =
            listOf(userA.trim(), userB.trim()).sorted().joinToString("__")
    }
}
