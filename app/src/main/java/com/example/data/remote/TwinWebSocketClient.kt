package com.example.data.remote

import com.example.data.model.Track
import com.example.data.model.TwinChatMessage
import com.example.data.model.TwinConnectionStatus
import com.example.data.model.TwinListenerSample
import com.example.data.model.TwinParticipant
import com.example.data.model.TwinPresenceStatus
import com.example.data.model.TwinPublicRoomSummary
import com.example.data.model.TwinPulseReaction
import com.example.data.model.TwinQueueItem
import com.example.data.model.TwinRoomUiState
import com.example.data.model.TwinTrackStreamStat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.UUID

/**
 * Coordinates Nocty Twin rooms across Supabase Realtime (`twin_rooms` + `twin_members` + Broadcast)
 * with optional WebSocket relay & automatic local standby fallback.
 */
class TwinWebSocketClient(
    private val supabaseRepo: SupabaseTwinAndDmRepository = SupabaseTwinAndDmRepository()
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(TwinRoomUiState())
    val state: StateFlow<TwinRoomUiState> = _state.asStateFlow()

    private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null
    private var pulsePruneJob: Job? = null
    private var myParticipantId: String = "usr_${UUID.randomUUID().toString().take(8)}"
    private var myNickname: String = "Listener"
    private var myAvatarUrl: String? = null
    private var myCritterId: String = "kapibara"

    private var onRemoteSyncPlayback: ((Track?, Boolean, Double) -> Unit)? = null

    init {
        observeSupabaseRealtime()
        supabaseRepo.startLobbyRealtimeObserver()
    }

    private fun observeSupabaseRealtime() {
        scope.launch {
            supabaseRepo.twinSignals.collect { signal ->
                when (signal) {
                    is TwinRealtimeSignal.RoomsCatalogChanged -> {
                        _state.update { it.copy(publicRooms = mergeWithCurrentPublicRoom(signal.rooms, it)) }
                    }
                    is TwinRealtimeSignal.RoomUpdated -> {
                        val dto = signal.room
                        val cur = _state.value
                        if (cur.roomCode == dto.code) {
                            val track = dto.toTrackOrNull()
                            _state.update { state ->
                                val withTrack = if (track != null && track.id != state.syncedTrack?.id) {
                                    withStreamedTrack(state, track)
                                } else {
                                    state
                                }
                                withTrack.copy(
                                    connectionStatus = TwinConnectionStatus.CONNECTED,
                                    roomName = dto.roomName,
                                    vibeTag = dto.vibeTag,
                                    genreTag = dto.genreTag,
                                    bio = dto.bio,
                                    syncedTrack = track ?: withTrack.syncedTrack,
                                    syncedIsPlaying = dto.isPlaying,
                                    syncedPositionSec = dto.positionSec
                                )
                            }
                            if (!cur.isHost && track != null) {
                                onRemoteSyncPlayback?.invoke(track, dto.isPlaying, dto.positionSec)
                            }
                        }
                    }
                    is TwinRealtimeSignal.MembersUpdated -> {
                        val cur = _state.value
                        if (cur.roomCode == signal.roomCode) {
                            val resolvedMembers = if (signal.members.any { it.id == myParticipantId }) {
                                signal.members
                            } else {
                                val me = cur.participants.firstOrNull { it.id == myParticipantId }
                                if (me != null) listOf(me) + signal.members else signal.members
                            }
                            _state.update { state ->
                                withListenerSample(
                                    state.copy(participants = resolvedMembers),
                                    resolvedMembers.size
                                )
                            }
                        }
                    }
                    is TwinRealtimeSignal.ChatReceived -> {
                        _state.update { cur ->
                            if (cur.messages.any { it.id == signal.message.id }) cur
                            else cur.copy(messages = (cur.messages + signal.message).takeLast(60))
                        }
                    }
                    is TwinRealtimeSignal.PulseReceived -> {
                        pushFloatingPulse(signal.senderName, signal.emoji)
                    }
                    is TwinRealtimeSignal.PlaybackSynced -> {
                        val cur = _state.value
                        if (!cur.isHost) {
                            _state.update { state ->
                                val nextTrack = signal.track
                                val withTrack = if (nextTrack != null && nextTrack.id != state.syncedTrack?.id) {
                                    withStreamedTrack(state, nextTrack)
                                } else {
                                    state
                                }
                                withTrack.copy(
                                    syncedTrack = nextTrack ?: withTrack.syncedTrack,
                                    syncedIsPlaying = signal.isPlaying,
                                    syncedPositionSec = signal.positionSec
                                )
                            }
                            onRemoteSyncPlayback?.invoke(signal.track, signal.isPlaying, signal.positionSec)
                        }
                    }
                    is TwinRealtimeSignal.RoomEnded -> {
                        if (_state.value.roomCode == signal.roomCode && !_state.value.isHost) {
                            closeSocket()
                            supabaseRepo.unsubscribeFromRoom()
                            _state.update {
                                TwinRoomUiState(
                                    publicRooms = it.publicRooms.filterNot { r -> r.code == signal.roomCode },
                                    errorMessage = "Room telah ditutup oleh Host."
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun setPlaybackSyncCallback(callback: (Track?, Boolean, Double) -> Unit) {
        onRemoteSyncPlayback = callback
    }

    suspend fun fetchPublicRooms(wsUrl: String) = withContext(Dispatchers.IO) {
        val supabaseRooms = supabaseRepo.fetchPublicRoomsWithMembers()

        val wsRooms = runCatching {
            val httpUrl = wsUrlToHttpPublicRooms(wsUrl) ?: return@runCatching emptyList()
            val req = Request.Builder().url(httpUrl).get().build()
            val body = NoctyHttp.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            } ?: return@runCatching emptyList()

            val root = NoctyHttp.json.parseToJsonElement(body).jsonObject
            val array = root["rooms"]?.jsonArray ?: return@runCatching emptyList()
            array.mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val code = obj.str("code") ?: return@mapNotNull null
                val trackObj = obj["currentTrack"] as? JsonObject
                TwinPublicRoomSummary(
                    code = code,
                    name = obj.str("name") ?: "Nocty Twin",
                    hostName = obj.str("hostName") ?: "Host",
                    participantCount = obj.int("participantCount") ?: 1,
                    maxParticipants = obj.int("maxParticipants") ?: 12,
                    currentTrackTitle = trackObj?.str("title"),
                    currentTrackArtist = trackObj?.str("artist"),
                    currentTrackCover = trackObj?.str("coverUrl")
                )
            }
        }.getOrDefault(emptyList())

        val combined = (supabaseRooms + wsRooms).distinctBy { it.code }
        _state.update { cur -> cur.copy(publicRooms = mergeWithCurrentPublicRoom(combined, cur)) }
    }

    fun createRoom(
        wsUrl: String,
        nickname: String,
        roomName: String,
        isPublic: Boolean,
        currentTrack: Track?,
        isPlaying: Boolean,
        positionSec: Double,
        critterId: String = "kapibara",
        userId: String? = null,
        avatarUrl: String? = null,
        vibeTag: String = "Vibe Malam",
        genreTag: String = "Indie & R&B",
        bio: String = "Dengar lagu bareng secara langsung"
    ) {
        val cleanUserId = supabaseRepo.resolveCurrentUserId(userId?.takeIf { it.isNotBlank() } ?: myParticipantId)
        myParticipantId = cleanUserId
        myNickname = nickname.trim().ifBlank { "Nocty Host" }
        myAvatarUrl = avatarUrl
        myCritterId = critterId
        val cleanRoomName = roomName.trim().ifBlank { "Midnight Glass Room" }
        val roomCode = generateRoomCode()

        // Activate optimistically right away
        activateLocalStandbyRoom(
            code = roomCode,
            roomName = cleanRoomName,
            nickname = myNickname,
            avatarUrl = avatarUrl,
            critterId = critterId,
            isHost = true,
            isPublic = isPublic,
            vibeTag = vibeTag,
            genreTag = genreTag,
            bio = bio,
            track = currentTrack,
            isPlaying = isPlaying,
            positionSec = positionSec
        )

        // Sync to Supabase twin_rooms & twin_members + Realtime
        scope.launch {
            val roomDto = SupabaseTwinRoomDto(
                code = roomCode,
                roomName = cleanRoomName,
                hostId = myParticipantId,
                hostName = myNickname,
                hostAvatarUrl = avatarUrl,
                hostCritterId = critterId,
                isPublic = isPublic,
                vibeTag = vibeTag,
                genreTag = genreTag,
                bio = bio,
                trackId = currentTrack?.id,
                trackTitle = currentTrack?.title,
                trackArtist = currentTrack?.artist,
                trackAlbum = currentTrack?.album,
                trackCoverUrl = currentTrack?.coverUrl,
                trackStreamUrl = currentTrack?.streamUrl,
                trackPreviewUrl = currentTrack?.previewUrl,
                trackDurationMs = currentTrack?.durationMs ?: 200_000L,
                isPlaying = isPlaying,
                positionSec = positionSec
            )
            val roomOk = supabaseRepo.upsertRoom(roomDto)
            val memberOk = supabaseRepo.upsertMember(
                SupabaseTwinMemberDto(
                    id = SupabaseTwinAndDmRepository.memberRowId(roomCode, myParticipantId),
                    roomCode = roomCode,
                    userId = myParticipantId,
                    displayName = myNickname,
                    avatarUrl = avatarUrl,
                    critterId = critterId,
                    isHost = true,
                    inVoice = false,
                    isMuted = true,
                    isSpeaking = false,
                    presenceStatus = TwinPresenceStatus.LISTENING.code
                )
            )
            if (roomOk && memberOk) {
                _state.update { it.copy(connectionStatus = TwinConnectionStatus.CONNECTED) }
                supabaseRepo.subscribeToRoom(roomCode)
                if (isPublic) {
                    val refreshed = supabaseRepo.fetchPublicRoomsWithMembers()
                    _state.update { cur -> cur.copy(publicRooms = mergeWithCurrentPublicRoom(refreshed, cur)) }
                }
            }
        }
    }

    fun joinRoom(
        wsUrl: String,
        code: String,
        nickname: String,
        critterId: String = "kapibara",
        userId: String? = null,
        avatarUrl: String? = null
    ) {
        val cleanCode = code.trim().uppercase()
        if (cleanCode.isBlank()) return
        val cleanUserId = supabaseRepo.resolveCurrentUserId(userId?.takeIf { it.isNotBlank() } ?: myParticipantId)
        myParticipantId = cleanUserId
        myNickname = nickname.trim().ifBlank { "Nocty Guest" }
        myAvatarUrl = avatarUrl
        myCritterId = critterId

        val cachedSummary = _state.value.publicRooms.firstOrNull { it.code == cleanCode }
        activateLocalStandbyRoom(
            code = cleanCode,
            roomName = cachedSummary?.name ?: "Nocty Twin ($cleanCode)",
            nickname = myNickname,
            avatarUrl = avatarUrl,
            critterId = critterId,
            isHost = false,
            isPublic = cachedSummary != null,
            vibeTag = cachedSummary?.vibeTag ?: "Vibe Malam",
            genreTag = cachedSummary?.genreTag ?: "Indie & R&B",
            bio = cachedSummary?.bio ?: "Dengar lagu bareng secara langsung",
            track = null,
            isPlaying = false,
            positionSec = 0.0
        )

        scope.launch {
            val (roomDto, existingMembers) = supabaseRepo.fetchRoomSnapshot(cleanCode)
            val meDto = SupabaseTwinMemberDto(
                id = SupabaseTwinAndDmRepository.memberRowId(cleanCode, myParticipantId),
                roomCode = cleanCode,
                userId = myParticipantId,
                displayName = myNickname,
                avatarUrl = avatarUrl,
                critterId = critterId,
                isHost = roomDto?.hostId == myParticipantId,
                inVoice = false,
                isMuted = true,
                isSpeaking = false,
                presenceStatus = TwinPresenceStatus.LISTENING.code
            )
            val joinedOk = supabaseRepo.upsertMember(meDto)
            val mergedMembers = (existingMembers.filterNot { it.id == myParticipantId } + meDto.toParticipant())
            val remoteTrack = roomDto?.toTrackOrNull()

            _state.update { cur ->
                val trackApplied = if (remoteTrack != null && remoteTrack.id != cur.syncedTrack?.id) {
                    withStreamedTrack(cur, remoteTrack)
                } else {
                    cur
                }
                withListenerSample(
                    trackApplied.copy(
                        connectionStatus = if (roomDto != null || joinedOk) TwinConnectionStatus.CONNECTED else trackApplied.connectionStatus,
                        roomName = roomDto?.roomName ?: trackApplied.roomName,
                        isHost = roomDto?.hostId == myParticipantId,
                        isPublic = roomDto?.isPublic ?: trackApplied.isPublic,
                        vibeTag = roomDto?.vibeTag ?: trackApplied.vibeTag,
                        genreTag = roomDto?.genreTag ?: trackApplied.genreTag,
                        bio = roomDto?.bio ?: trackApplied.bio,
                        participants = mergedMembers,
                        syncedTrack = remoteTrack ?: trackApplied.syncedTrack,
                        syncedIsPlaying = roomDto?.isPlaying ?: trackApplied.syncedIsPlaying,
                        syncedPositionSec = roomDto?.positionSec ?: trackApplied.syncedPositionSec
                    ),
                    mergedMembers.size
                )
            }
            if (remoteTrack != null && roomDto?.hostId != myParticipantId) {
                onRemoteSyncPlayback?.invoke(remoteTrack, roomDto?.isPlaying == true, roomDto?.positionSec ?: 0.0)
            }
            supabaseRepo.subscribeToRoom(cleanCode)
        }
    }

    fun leaveOrEndRoom() {
        val current = _state.value
        val code = current.roomCode
        val wasHost = current.isHost
        val type = if (wasHost) "room:end" else "room:leave"
        if (current.connectionStatus == TwinConnectionStatus.CONNECTED) {
            sendJson(buildJsonObject { put("type", type) })
        }
        closeSocket()
        supabaseRepo.unsubscribeFromRoom()
        if (!code.isNullOrBlank()) {
            scope.launch {
                if (wasHost) {
                    supabaseRepo.deleteRoom(code)
                } else {
                    supabaseRepo.removeMember(code, myParticipantId)
                }
                val refreshed = supabaseRepo.fetchPublicRoomsWithMembers()
                _state.update { it.copy(publicRooms = refreshed) }
            }
        }
        _state.update {
            TwinRoomUiState(publicRooms = it.publicRooms.filterNot { r -> wasHost && r.code == code })
        }
    }

    fun toggleJoinVoiceChat() {
        val cur = _state.value
        val code = cur.roomCode ?: return
        val me = cur.participants.firstOrNull { it.id == myParticipantId } ?: return
        val nextInVoice = !me.inVoice
        // Automatically muted when joining voice ("Mic otomatis mute di awal")
        val nextMuted = true
        val nextSpeaking = false

        _state.update { room ->
            room.copy(
                participants = room.participants.map { p ->
                    if (p.id == myParticipantId) {
                        p.copy(inVoice = nextInVoice, isMuted = nextMuted, isSpeaking = nextSpeaking)
                    } else p
                }
            )
        }
        scope.launch {
            supabaseRepo.updateMemberVoiceState(
                roomCode = code,
                userId = myParticipantId,
                inVoice = nextInVoice,
                isMuted = nextMuted,
                isSpeaking = nextSpeaking
            )
        }
    }

    fun toggleVoiceMute() {
        val cur = _state.value
        val code = cur.roomCode ?: return
        val me = cur.participants.firstOrNull { it.id == myParticipantId } ?: return
        if (!me.inVoice) return
        val nextMuted = !me.isMuted
        val nextSpeaking = !nextMuted

        _state.update { room ->
            room.copy(
                participants = room.participants.map { p ->
                    if (p.id == myParticipantId) {
                        p.copy(isMuted = nextMuted, isSpeaking = nextSpeaking)
                    } else p
                }
            )
        }
        scope.launch {
            supabaseRepo.updateMemberVoiceState(
                roomCode = code,
                userId = myParticipantId,
                inVoice = true,
                isMuted = nextMuted,
                isSpeaking = nextSpeaking
            )
        }
    }

    fun setVoiceSpeaking(speaking: Boolean) {
        val cur = _state.value
        val code = cur.roomCode ?: return
        val me = cur.participants.firstOrNull { it.id == myParticipantId } ?: return
        if (!me.inVoice || me.isMuted) return
        _state.update { room ->
            room.copy(
                participants = room.participants.map { p ->
                    if (p.id == myParticipantId) p.copy(isSpeaking = speaking) else p
                }
            )
        }
        scope.launch {
            supabaseRepo.updateMemberVoiceState(
                roomCode = code,
                userId = myParticipantId,
                inVoice = true,
                isMuted = me.isMuted,
                isSpeaking = speaking
            )
        }
    }

    fun sendPlaybackSync(track: Track?, isPlaying: Boolean, positionSec: Double) {
        val current = _state.value
        val code = current.roomCode ?: return
        if (!current.isHost && !current.allowAllPlayback) return

        _state.update { state ->
            val trackChanged = track != null && track.id != state.syncedTrack?.id
            val withStats = if (trackChanged && track != null) {
                withStreamedTrack(state, track)
            } else {
                state
            }
            withStats.copy(
                syncedTrack = track ?: withStats.syncedTrack,
                syncedIsPlaying = isPlaying,
                syncedPositionSec = positionSec
            )
        }

        scope.launch {
            supabaseRepo.updateRoomPlayback(code, track ?: current.syncedTrack, isPlaying, positionSec)
        }
        if (webSocket != null) {
            sendJson(buildJsonObject {
                put("type", "playback:sync")
                if (track != null) put("track", trackToJson(track))
                put("isPlaying", isPlaying)
                put("positionSec", positionSec)
            })
        }
    }

    fun addTrackToQueue(track: Track) {
        val current = _state.value
        if (current.roomCode == null) return

        if (webSocket != null) {
            sendJson(buildJsonObject {
                put("type", "queue:add")
                put("track", trackToJson(track))
            })
        } else {
            val item = TwinQueueItem(
                queueId = UUID.randomUUID().toString(),
                track = track,
                addedByName = myNickname,
                status = if (current.isHost || current.allowAllPlayback) "approved" else "pending"
            )
            _state.update {
                if (item.status == "approved") {
                    it.copy(queue = it.queue + item)
                } else {
                    it.copy(pendingRequests = it.pendingRequests + item)
                }
            }
        }
    }

    fun approveQueueItem(queueId: String) {
        val current = _state.value
        if (webSocket != null) {
            sendJson(buildJsonObject {
                put("type", "queue:approve")
                put("queueId", queueId)
            })
        } else {
            val item = current.pendingRequests.firstOrNull { it.queueId == queueId } ?: return
            _state.update {
                it.copy(
                    pendingRequests = it.pendingRequests.filterNot { req -> req.queueId == queueId },
                    queue = it.queue + item.copy(status = "approved")
                )
            }
        }
    }

    fun rejectQueueItem(queueId: String) {
        if (webSocket != null) {
            sendJson(buildJsonObject {
                put("type", "queue:reject")
                put("queueId", queueId)
            })
        } else {
            _state.update {
                it.copy(pendingRequests = it.pendingRequests.filterNot { req -> req.queueId == queueId })
            }
        }
    }

    fun sendChat(text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val current = _state.value
        if (current.roomCode == null) return

        val msg = TwinChatMessage(
            id = UUID.randomUUID().toString(),
            senderId = myParticipantId,
            senderName = myNickname,
            text = clean,
            timestampMs = System.currentTimeMillis()
        )
        _state.update { it.copy(messages = (it.messages + msg).takeLast(60)) }
        scope.launch {
            supabaseRepo.broadcastChat(myParticipantId, myNickname, msg)
        }
        if (webSocket != null) {
            sendJson(buildJsonObject {
                put("type", "chat:send")
                put("text", clean)
            })
        }
    }

    fun postSnitchMessage(text: String, track: Track? = null) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val current = _state.value
        if (current.roomCode == null) return
        val msg = TwinChatMessage(
            id = "snitch_${UUID.randomUUID().toString().take(8)}",
            senderId = "nocty_snitch_ai",
            senderName = "Nocty AI • Snitch",
            text = clean,
            timestampMs = System.currentTimeMillis(),
            isSystem = true,
            isSnitchBot = true,
            attachedTrack = track
        )
        _state.update { it.copy(messages = (it.messages + msg).takeLast(60)) }
        scope.launch {
            supabaseRepo.broadcastChat("nocty_snitch_ai", "Nocty AI • Snitch", msg)
        }
    }

    fun sendHeartPulse(emoji: String = "❤️") {
        val current = _state.value
        if (current.roomCode == null) return
        pushFloatingPulse(senderName = myNickname, emoji = emoji)
        scope.launch {
            supabaseRepo.broadcastPulse(myNickname, emoji)
        }
        if (webSocket != null) {
            sendJson(buildJsonObject {
                put("type", "pulse:send")
                put("emoji", emoji)
            })
        }
    }

    fun updatePresence(status: TwinPresenceStatus) {
        val current = _state.value
        val code = current.roomCode ?: return
        _state.update { room ->
            room.copy(
                participants = room.participants.map { p ->
                    if (p.id == myParticipantId || p.name == myNickname) p.copy(presence = status) else p
                }
            )
        }
        scope.launch {
            supabaseRepo.updateMemberPresence(code, myParticipantId, status)
        }
    }

    private fun mergeWithCurrentPublicRoom(
        remoteRooms: List<TwinPublicRoomSummary>,
        cur: TwinRoomUiState
    ): List<TwinPublicRoomSummary> {
        val code = cur.roomCode
        if (!cur.isPublic || code.isNullOrBlank()) return remoteRooms
        if (remoteRooms.any { it.code == code }) return remoteRooms
        val host = cur.participants.firstOrNull { it.isHost } ?: cur.participants.firstOrNull()
        val localSummary = TwinPublicRoomSummary(
            code = code,
            name = cur.roomName,
            hostName = host?.name ?: myNickname,
            participantCount = cur.participants.size.coerceAtLeast(1),
            maxParticipants = 12,
            currentTrackTitle = cur.syncedTrack?.title,
            currentTrackArtist = cur.syncedTrack?.artist,
            currentTrackCover = cur.syncedTrack?.coverUrl,
            hostId = host?.id ?: myParticipantId,
            hostAvatarUrl = host?.avatarUrl ?: myAvatarUrl,
            hostCritterId = host?.critterId ?: myCritterId,
            vibeTag = cur.vibeTag,
            genreTag = cur.genreTag,
            bio = cur.bio,
            voiceCount = cur.participants.count { it.inVoice },
            memberPreviews = cur.participants
        )
        return listOf(localSummary) + remoteRooms
    }

    private fun activateLocalStandbyRoom(
        code: String,
        roomName: String,
        nickname: String,
        avatarUrl: String? = null,
        critterId: String = "kapibara",
        isHost: Boolean,
        isPublic: Boolean,
        vibeTag: String = "Vibe Malam",
        genreTag: String = "Indie & R&B",
        bio: String = "Dengar lagu bareng secara langsung",
        track: Track?,
        isPlaying: Boolean,
        positionSec: Double
    ) {
        val hostParticipant = TwinParticipant(
            id = myParticipantId,
            name = nickname,
            isHost = isHost,
            avatarUrl = avatarUrl,
            presence = TwinPresenceStatus.LISTENING,
            critterId = critterId,
            inVoice = false,
            isMuted = true,
            isSpeaking = false
        )
        val systemWelcome = TwinChatMessage(
            id = UUID.randomUUID().toString(),
            senderId = "system",
            senderName = "NOCTY",
            text = "Room $code siap. Bagikan kode atau kirim Heart Pulse.",
            timestampMs = System.currentTimeMillis(),
            isSystem = true
        )
        _state.update { cur ->
            val initialStats = if (track != null) {
                listOf(TwinTrackStreamStat(track = track, playCount = 1, lastPlayedAtMs = System.currentTimeMillis()))
            } else {
                emptyList()
            }
            val next = cur.copy(
                connectionStatus = TwinConnectionStatus.LOCAL_FALLBACK,
                roomCode = code,
                roomName = roomName,
                isHost = isHost,
                isPublic = isPublic,
                allowAllPlayback = true,
                vibeTag = vibeTag,
                genreTag = genreTag,
                bio = bio,
                participants = listOf(hostParticipant),
                queue = emptyList(),
                pendingRequests = emptyList(),
                messages = listOf(systemWelcome),
                syncedTrack = track,
                syncedIsPlaying = isPlaying,
                syncedPositionSec = positionSec,
                peakListenerCount = 1,
                totalStreamCount = if (track != null) 1 else 0,
                topStreamedTracks = initialStats,
                listenerSamples = listOf(TwinListenerSample(count = 1)),
                errorMessage = null
            )
            next.copy(publicRooms = mergeWithCurrentPublicRoom(cur.publicRooms, next))
        }
    }

    private fun withStreamedTrack(state: TwinRoomUiState, track: Track): TwinRoomUiState {
        val now = System.currentTimeMillis()
        val existing = state.topStreamedTracks.firstOrNull { it.track.id == track.id }
        val updatedList = if (existing != null) {
            state.topStreamedTracks.map {
                if (it.track.id == track.id) it.copy(track = track, playCount = it.playCount + 1, lastPlayedAtMs = now)
                else it
            }
        } else {
            state.topStreamedTracks + TwinTrackStreamStat(track = track, playCount = 1, lastPlayedAtMs = now)
        }.sortedWith(
            compareByDescending<TwinTrackStreamStat> { it.playCount }
                .thenByDescending { it.lastPlayedAtMs }
        ).take(5)
        return state.copy(
            totalStreamCount = state.totalStreamCount + 1,
            topStreamedTracks = updatedList
        )
    }

    private fun withListenerSample(state: TwinRoomUiState, listenerCount: Int): TwinRoomUiState {
        val safeCount = listenerCount.coerceAtLeast(1)
        val peak = maxOf(state.peakListenerCount, safeCount)
        val last = state.listenerSamples.lastOrNull()
        val samples = if (last != null && last.count == safeCount && state.listenerSamples.size >= 2) {
            state.listenerSamples
        } else {
            (state.listenerSamples + TwinListenerSample(timestampMs = System.currentTimeMillis(), count = safeCount)).takeLast(14)
        }
        return state.copy(
            peakListenerCount = peak,
            listenerSamples = samples
        )
    }

    private fun pushFloatingPulse(senderName: String, emoji: String) {
        val reaction = TwinPulseReaction(
            id = UUID.randomUUID().toString(),
            senderName = senderName,
            emoji = emoji,
            createdAtMs = System.currentTimeMillis()
        )
        _state.update { it.copy(floatingPulses = (it.floatingPulses + reaction).takeLast(12)) }
        pulsePruneJob?.cancel()
        pulsePruneJob = scope.launch {
            delay(2_600L)
            val cutoff = System.currentTimeMillis() - 2_400L
            _state.update { room ->
                room.copy(floatingPulses = room.floatingPulses.filter { it.createdAtMs > cutoff })
            }
        }
    }

    private fun sendJson(payload: JsonObject) {
        runCatching { webSocket?.send(payload.toString()) }
    }

    private fun closeSocket() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        runCatching { webSocket?.close(1000, "Leaving room") }
        webSocket = null
    }

    fun release() {
        closeSocket()
        supabaseRepo.release()
        pulsePruneJob?.cancel()
        scope.cancel()
    }

    private fun trackToJson(track: Track): JsonObject = buildJsonObject {
        put("id", track.id)
        put("title", track.title)
        put("artist", track.artist)
        put("album", track.album)
        track.coverUrl?.let { put("coverUrl", it) }
        track.previewUrl?.let { put("previewUrl", it) }
        track.streamUrl?.let { put("streamUrl", it) }
        put("duration", (track.durationMs / 1000L).toInt())
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return "NCTY" + (1..4).map { chars.random() }.joinToString("")
    }

    private fun normalizeWsUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        val withScheme = when {
            trimmed.startsWith("wss://") -> trimmed
            trimmed.startsWith("https://") -> "wss://" + trimmed.removePrefix("https://")
            trimmed.startsWith("ws://") || trimmed.startsWith("http://") -> null
            else -> "wss://$trimmed"
        } ?: return null
        return if (withScheme.endsWith("/ws/twin")) withScheme else withScheme.trimEnd('/') + "/ws/twin"
    }

    private fun wsUrlToHttpPublicRooms(raw: String): String? {
        val ws = normalizeWsUrl(raw) ?: return null
        val base = ws.removePrefix("wss://").removeSuffix("/ws/twin").trimEnd('/')
        return "https://$base/api/twin/rooms"
    }
}

private fun JsonObject.str(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull

private fun JsonObject.int(key: String): Int? =
    (this[key] as? JsonPrimitive)?.intOrNull

private val JsonPrimitive.contentOrNull: String?
    get() = if (isString) content else null
