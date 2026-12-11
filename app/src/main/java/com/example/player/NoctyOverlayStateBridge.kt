package com.example.player

import com.example.data.model.DynamicIslandMaterial
import com.example.data.model.DynamicIslandModel
import com.example.data.model.LockScreenStyle
import com.example.data.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NoctyOverlaySnapshot(
    val track: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val currentLyricLine: String? = null,
    val isFavorite: Boolean = false
)

data class NoctyIslandConfig(
    val enabled: Boolean = false,
    val model: DynamicIslandModel = DynamicIslandModel.CAPSULE,
    val material: DynamicIslandMaterial = DynamicIslandMaterial.OLED_BLACK,
    val offsetX: Int = 0,
    val notifDurationMs: Long? = 3_000L,
    val lockScreenStyle: LockScreenStyle = LockScreenStyle.GLASS_FROSTED,
    val lockScreenWidgetEnabled: Boolean = true,
    val lockScreenLyricsEnabled: Boolean = true
)

data class NoctyIncomingNotification(
    val id: String,
    val sender: String,
    val message: String,
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Shared reactive state bridge for playback metadata, synced lyric lines,
 * in-app top header live notifications, and Lock Screen Player controls.
 */
object NoctyOverlayStateBridge {
    private val _snapshot = MutableStateFlow(NoctyOverlaySnapshot())
    val snapshot: StateFlow<NoctyOverlaySnapshot> = _snapshot.asStateFlow()

    private val _islandConfig = MutableStateFlow(NoctyIslandConfig())
    val islandConfig: StateFlow<NoctyIslandConfig> = _islandConfig.asStateFlow()

    private val _incomingNotification = MutableStateFlow<NoctyIncomingNotification?>(null)
    val incomingNotification: StateFlow<NoctyIncomingNotification?> = _incomingNotification.asStateFlow()

    @Volatile
    private var onToggleFavoriteCallback: (() -> Unit)? = null

    fun setOnToggleFavoriteHandler(handler: (() -> Unit)?) {
        onToggleFavoriteCallback = handler
    }

    fun requestToggleFavorite() {
        onToggleFavoriteCallback?.invoke()
    }

    fun update(track: Track?, isPlaying: Boolean, positionMs: Long, durationMs: Long) {
        val prev = _snapshot.value
        val preservedLyric = if (track?.id != null && track.id == prev.track?.id) {
            prev.currentLyricLine
        } else {
            null
        }
        _snapshot.value = NoctyOverlaySnapshot(
            track = track,
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs,
            currentLyricLine = preservedLyric,
            isFavorite = track?.isFavorite ?: false
        )
    }

    fun updateCurrentLyricLine(trackId: String?, line: String?) {
        val cur = _snapshot.value
        if (trackId != null && cur.track?.id == trackId && cur.currentLyricLine != line) {
            _snapshot.value = cur.copy(currentLyricLine = line)
        }
    }

    fun updateConfig(config: NoctyIslandConfig) {
        _islandConfig.value = config
    }

    fun pushIncomingNotification(sender: String, message: String) {
        _incomingNotification.value = NoctyIncomingNotification(
            id = "notif_${System.currentTimeMillis()}",
            sender = sender.ifBlank { "NOCTY" },
            message = message.ifBlank { "Pesan masuk" }
        )
    }

    fun clearIncomingNotification(id: String? = null) {
        val cur = _incomingNotification.value ?: return
        if (id == null || cur.id == id) {
            _incomingNotification.value = null
        }
    }
}
