package com.example.data.remote

import com.example.data.model.Track
import com.example.data.model.TwinChatMessage
import com.example.data.model.TwinConnectionStatus
import com.example.data.model.TwinParticipant
import com.example.data.model.TwinPresenceStatus
import com.example.data.model.TwinPublicRoomSummary
import com.example.data.model.TwinPulseReaction
import com.example.data.model.TwinQueueItem
import com.example.data.model.TwinRoomUiState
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
 * Native OkHttp WebSocket client compatible with Nocty Twin `/ws/twin` protocol (`serverTwin.ts`),
 * with automatic Standby/Local room mode if the remote Twin backend is offline.
 */
class TwinWebSocketClient {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(TwinRoomUiState())
    val state: StateFlow<TwinRoomUiState> = _state.asStateFlow()

    private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null
    private var pulsePruneJob: Job? = null
    private var myParticipantId: String = "usr_${UUID.randomUUID().toString().take(8)}"
    private var myNickname: String = "Listener"
    private var myCritterId: String = "kapibara"

    private var onRemoteSyncPlayback: ((Track?, Boolean, Double) -> Unit)? = null

    fun setPlaybackSyncCallback(callback: (Track?, Boolean, Double) -> Unit) {
        onRemoteSyncPlayback = callback
    }

    suspend fun fetchPublicRooms(wsUrl: String) = withContext(Dispatchers.IO) {
        val httpUrl = wsUrlToHttpPublicRooms(wsUrl) ?: return@withContext
        val body = runCatching {
            val req = Request.Builder().url(httpUrl).get().build()
            NoctyHttp.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        }.getOrNull() ?: return@withContext

        val rooms = runCatching {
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

        _state.update { it.copy(publicRooms = rooms) }
    }

    fun createRoom(
        wsUrl: String,
        nickname: String,
        roomName: String,
        isPublic: Boolean,
        currentTrack: Track?,
        isPlaying: Boolean,
        positionSec: Double,
        critterId: String = "kapibara"
    ) {
        myNickname = nickname.trim().ifBlank { "Nocty Host" }
        myCritterId = critterId
        val cleanRoomName = roomName.trim().ifBlank { "Midnight Glass Room" }
        val payload = buildJsonObject {
            put("type", "room:create")
            put("name", myNickname)
            put("roomName", cleanRoomName)
            put("isPublic", isPublic)
            put("allowAllPlayback", true)
            put("critterId", critterId)
            if (currentTrack != null) {
                put("track", trackToJson(currentTrack))
                put("isPlaying", isPlaying)
                put("positionSec", positionSec)
            }
        }
        connectAndSend(wsUrl, payload) {
            activateLocalStandbyRoom(
                code = generateRoomCode(),
                roomName = cleanRoomName,
                nickname = myNickname,
                critterId = critterId,
                isHost = true,
                isPublic = isPublic,
                track = currentTrack,
                isPlaying = isPlaying,
                positionSec = positionSec
            )
        }
    }

    fun joinRoom(
        wsUrl: String,
        code: String,
        nickname: String,
        critterId: String = "kapibara"
    ) {
        val cleanCode = code.trim().uppercase()
        if (cleanCode.isBlank()) return
        myNickname = nickname.trim().ifBlank { "Nocty Guest" }
        myCritterId = critterId
        val payload = buildJsonObject {
            put("type", "room:join")
            put("code", cleanCode)
            put("name", myNickname)
            put("critterId", critterId)
        }
        connectAndSend(wsUrl, payload) {
            activateLocalStandbyRoom(
                code = cleanCode,
                roomName = "Nocty Twin ($cleanCode)",
                nickname = myNickname,
                critterId = critterId,
                isHost = false,
                isPublic = false,
                track = null,
                isPlaying = false,
                positionSec = 0.0
            )
        }
    }

    fun leaveOrEndRoom() {
        val current = _state.value
        val type = if (current.isHost) "room:end" else "room:leave"
        if (current.connectionStatus == TwinConnectionStatus.CONNECTED) {
            sendJson(buildJsonObject { put("type", type) })
        }
        closeSocket()
        _state.update {
            TwinRoomUiState(publicRooms = it.publicRooms)
        }
    }

    fun sendPlaybackSync(track: Track?, isPlaying: Boolean, positionSec: Double) {
        val current = _state.value
        if (current.roomCode == null) return
        if (!current.isHost && !current.allowAllPlayback) return

        _state.update {
            it.copy(
                syncedTrack = track ?: it.syncedTrack,
                syncedIsPlaying = isPlaying,
                syncedPositionSec = positionSec
            )
        }

        if (current.connectionStatus == TwinConnectionStatus.CONNECTED) {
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

        if (current.connectionStatus == TwinConnectionStatus.CONNECTED) {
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
        if (current.connectionStatus == TwinConnectionStatus.CONNECTED) {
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
        val current = _state.value
        if (current.connectionStatus == TwinConnectionStatus.CONNECTED) {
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

        if (current.connectionStatus == TwinConnectionStatus.CONNECTED) {
            sendJson(buildJsonObject {
                put("type", "chat:send")
                put("text", clean)
            })
        } else {
            val msg = TwinChatMessage(
                id = UUID.randomUUID().toString(),
                senderId = myParticipantId,
                senderName = myNickname,
                text = clean,
                timestampMs = System.currentTimeMillis()
            )
            _state.update { it.copy(messages = (it.messages + msg).takeLast(60)) }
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
        if (current.connectionStatus == TwinConnectionStatus.CONNECTED) {
            sendJson(buildJsonObject {
                put("type", "chat:send")
                put("text", "[Nocty Snitch] $clean")
            })
        }
    }

    fun sendHeartPulse(emoji: String = "❤️") {
        val current = _state.value
        if (current.roomCode == null) return

        if (current.connectionStatus == TwinConnectionStatus.CONNECTED) {
            sendJson(buildJsonObject {
                put("type", "pulse:send")
                put("emoji", emoji)
            })
        } else {
            pushFloatingPulse(senderName = myNickname, emoji = emoji)
        }
    }

    fun updatePresence(status: TwinPresenceStatus) {
        val current = _state.value
        if (current.roomCode == null) return
        _state.update { room ->
            room.copy(
                participants = room.participants.map { p ->
                    if (p.id == myParticipantId || p.name == myNickname) p.copy(presence = status) else p
                }
            )
        }
        if (current.connectionStatus == TwinConnectionStatus.CONNECTED) {
            sendJson(buildJsonObject {
                put("type", "presence:update")
                put("presenceStatus", status.code)
            })
        }
    }

    private fun connectAndSend(
        wsUrl: String,
        initialPayload: JsonObject,
        onFallbackLocal: () -> Unit
    ) {
        closeSocket()
        val cleanUrl = normalizeWsUrl(wsUrl)
        if (cleanUrl == null) {
            onFallbackLocal()
            return
        }

        _state.update {
            it.copy(
                connectionStatus = TwinConnectionStatus.CONNECTING,
                errorMessage = null
            )
        }

        var settled = false
        val started = runCatching {
            val request = Request.Builder().url(cleanUrl).build()
            webSocket = NoctyHttp.client.newWebSocket(request, object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    settled = true
                    _state.update { it.copy(connectionStatus = TwinConnectionStatus.CONNECTED) }
                    runCatching { webSocket.send(initialPayload.toString()) }
                    startHeartbeat()
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    runCatching { handleServerMessage(text) }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    heartbeatJob?.cancel()
                    if (!settled) {
                        settled = true
                        onFallbackLocal()
                    } else {
                        _state.update {
                            it.copy(
                                connectionStatus = TwinConnectionStatus.LOCAL_FALLBACK,
                                errorMessage = t.localizedMessage
                            )
                        }
                    }
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    heartbeatJob?.cancel()
                }
            })
        }
        if (started.isFailure && !settled) {
            settled = true
            onFallbackLocal()
        }
    }

    private fun handleServerMessage(raw: String) {
        val obj = runCatching { NoctyHttp.json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return
        when (obj["type"]?.jsonPrimitive?.content) {
            "room:state" -> {
                val room = obj["room"]?.jsonObject ?: return
                val youId = obj["youId"]?.jsonPrimitive?.content ?: myParticipantId
                myParticipantId = youId
                val hostId = room["hostId"]?.jsonPrimitive?.content
                val participants = room["participants"]?.jsonArray?.mapNotNull { parseParticipant(it) }.orEmpty()
                val queue = room["queue"]?.jsonArray?.mapNotNull { parseQueueItem(it) }.orEmpty()
                val pending = room["pendingRequests"]?.jsonArray?.mapNotNull { parseQueueItem(it) }.orEmpty()
                val messages = room["messages"]?.jsonArray?.mapNotNull { parseChatMessage(it) }.orEmpty()
                val playback = room["playback"]?.jsonObject
                val syncedTrack = (playback?.get("track") as? JsonObject)?.let { jsonToTrack(it) }
                val syncedPlaying = playback?.get("isPlaying")?.jsonPrimitive?.booleanOrNull ?: false
                val syncedPos = playback?.get("positionSec")?.jsonPrimitive?.doubleOrNull ?: 0.0

                _state.update {
                    it.copy(
                        connectionStatus = TwinConnectionStatus.CONNECTED,
                        roomCode = room["code"]?.jsonPrimitive?.content,
                        roomName = room["name"]?.jsonPrimitive?.content ?: "Nocty Twin",
                        isHost = youId == hostId,
                        isPublic = room["isPublic"]?.jsonPrimitive?.booleanOrNull ?: false,
                        allowAllPlayback = room["allowAllPlayback"]?.jsonPrimitive?.booleanOrNull ?: true,
                        participants = participants,
                        queue = queue,
                        pendingRequests = pending,
                        messages = messages,
                        syncedTrack = syncedTrack,
                        syncedIsPlaying = syncedPlaying,
                        syncedPositionSec = syncedPos,
                        errorMessage = null
                    )
                }
                if (youId != hostId && syncedTrack != null) {
                    onRemoteSyncPlayback?.invoke(syncedTrack, syncedPlaying, syncedPos)
                }
            }

            "playback:sync" -> {
                val trackObj = obj["track"] as? JsonObject
                val track = trackObj?.let { jsonToTrack(it) }
                val isPlaying = obj["isPlaying"]?.jsonPrimitive?.booleanOrNull ?: false
                val positionSec = obj["positionSec"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                _state.update {
                    it.copy(
                        syncedTrack = track ?: it.syncedTrack,
                        syncedIsPlaying = isPlaying,
                        syncedPositionSec = positionSec
                    )
                }
                onRemoteSyncPlayback?.invoke(track, isPlaying, positionSec)
            }

            "queue:updated" -> {
                val queue = obj["queue"]?.jsonArray?.mapNotNull { parseQueueItem(it) }.orEmpty()
                val pending = obj["pendingRequests"]?.jsonArray?.mapNotNull { parseQueueItem(it) }.orEmpty()
                _state.update { it.copy(queue = queue, pendingRequests = pending) }
            }

            "chat:message" -> {
                val msg = (obj["message"] as? JsonObject)?.let { parseChatMessage(it) } ?: return
                _state.update { it.copy(messages = (it.messages + msg).takeLast(60)) }
            }

            "pulse:broadcast" -> {
                val sender = obj["senderName"]?.jsonPrimitive?.content ?: "Twin"
                val emoji = obj["emoji"]?.jsonPrimitive?.content ?: "❤️"
                pushFloatingPulse(sender, emoji)
            }

            "presence:updated" -> {
                val pid = obj["participantId"]?.jsonPrimitive?.content ?: return
                val status = TwinPresenceStatus.fromCode(obj["presenceStatus"]?.jsonPrimitive?.content)
                _state.update { room ->
                    room.copy(
                        participants = room.participants.map { p ->
                            if (p.id == pid) p.copy(presence = status) else p
                        }
                    )
                }
            }

            "room:closed" -> {
                closeSocket()
                _state.update {
                    TwinRoomUiState(
                        publicRooms = it.publicRooms,
                        errorMessage = obj["reason"]?.jsonPrimitive?.content
                    )
                }
            }

            "room:error" -> {
                _state.update { it.copy(errorMessage = obj["message"]?.jsonPrimitive?.content) }
            }
        }
    }

    private fun activateLocalStandbyRoom(
        code: String,
        roomName: String,
        nickname: String,
        critterId: String = "kapibara",
        isHost: Boolean,
        isPublic: Boolean,
        track: Track?,
        isPlaying: Boolean,
        positionSec: Double
    ) {
        val hostParticipant = TwinParticipant(
            id = myParticipantId,
            name = nickname,
            isHost = isHost,
            presence = TwinPresenceStatus.LISTENING,
            critterId = critterId
        )
        val systemWelcome = TwinChatMessage(
            id = UUID.randomUUID().toString(),
            senderId = "system",
            senderName = "NOCTY",
            text = "Room $code siap. Bagikan kode atau kirim Heart Pulse.",
            timestampMs = System.currentTimeMillis(),
            isSystem = true
        )
        _state.update {
            it.copy(
                connectionStatus = TwinConnectionStatus.LOCAL_FALLBACK,
                roomCode = code,
                roomName = roomName,
                isHost = isHost,
                isPublic = isPublic,
                allowAllPlayback = true,
                participants = listOf(hostParticipant),
                queue = emptyList(),
                pendingRequests = emptyList(),
                messages = listOf(systemWelcome),
                syncedTrack = track,
                syncedIsPlaying = isPlaying,
                syncedPositionSec = positionSec,
                errorMessage = null
            )
        }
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

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (isActive) {
                delay(25_000L)
                sendJson(buildJsonObject { put("type", "ping") })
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
        pulsePruneJob?.cancel()
        scope.cancel()
    }

    private fun parseParticipant(elem: JsonElement): TwinParticipant? {
        val obj = elem as? JsonObject ?: return null
        val id = obj.str("id") ?: return null
        val name = obj.str("name") ?: "Twin"
        return TwinParticipant(
            id = id,
            name = name,
            isHost = (obj["isHost"] as? JsonPrimitive)?.booleanOrNull ?: false,
            avatarUrl = obj.str("avatarUrl"),
            presence = TwinPresenceStatus.fromCode(obj.str("presenceStatus")),
            critterId = obj.str("critterId") ?: if (id == myParticipantId) myCritterId else "kapibara"
        )
    }

    private fun parseQueueItem(elem: JsonElement): TwinQueueItem? {
        val obj = elem as? JsonObject ?: return null
        val qid = obj.str("id") ?: UUID.randomUUID().toString()
        val trackObj = obj["track"] as? JsonObject ?: return null
        val track = jsonToTrack(trackObj) ?: return null
        return TwinQueueItem(
            queueId = qid,
            track = track,
            addedByName = obj.str("addedByName") ?: "Twin",
            status = obj.str("status") ?: "approved"
        )
    }

    private fun parseChatMessage(elem: JsonElement): TwinChatMessage? {
        val obj = elem as? JsonObject ?: return null
        return TwinChatMessage(
            id = obj.str("id") ?: UUID.randomUUID().toString(),
            senderId = obj.str("senderId") ?: "",
            senderName = obj.str("senderName") ?: "Twin",
            text = obj.str("text") ?: return null,
            timestampMs = (obj["timestamp"] as? JsonPrimitive)?.longOrNull ?: System.currentTimeMillis(),
            isSystem = (obj["isSystem"] as? JsonPrimitive)?.booleanOrNull ?: false
        )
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

    private fun jsonToTrack(obj: JsonObject): Track? {
        val id = obj.str("id") ?: return null
        val title = obj.str("title") ?: return null
        val artist = obj.str("artist") ?: "Unknown Artist"
        val durationSec = (obj["duration"] as? JsonPrimitive)?.longOrNull ?: 200L
        return Track(
            id = id,
            title = title,
            artist = artist,
            album = obj.str("album").orEmpty(),
            coverUrl = obj.str("coverUrl") ?: obj.str("artworkUrl"),
            previewUrl = obj.str("previewUrl"),
            streamUrl = obj.str("streamUrl"),
            durationMs = (durationSec * 1000L).coerceAtLeast(30_000L)
        )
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
            trimmed.startsWith("ws://") || trimmed.startsWith("http://") -> null // cleartext disabled in manifest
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
