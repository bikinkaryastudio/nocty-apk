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
    val offsetY: Int = Int.MIN_VALUE,
    val scale: Float = 1.0f,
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
 * lock-free real-time PCM audio telemetry, in-app live notifications, and overlay controls.
 */
object NoctyOverlayStateBridge {
    private val _snapshot = MutableStateFlow(NoctyOverlaySnapshot())
    val snapshot: StateFlow<NoctyOverlaySnapshot> = _snapshot.asStateFlow()

    private val _islandConfig = MutableStateFlow(NoctyIslandConfig())
    val islandConfig: StateFlow<NoctyIslandConfig> = _islandConfig.asStateFlow()

    private val _incomingNotification = MutableStateFlow<NoctyIncomingNotification?>(null)
    val incomingNotification: StateFlow<NoctyIncomingNotification?> = _incomingNotification.asStateFlow()

    private val _appInForeground = MutableStateFlow(true)
    val appInForeground: StateFlow<Boolean> = _appInForeground.asStateFlow()

    fun setAppInForeground(inForeground: Boolean) {
        if (_appInForeground.value != inForeground) {
            _appInForeground.value = inForeground
        }
    }

    // Lock-free real-time audio telemetry read inside Compose Canvas DrawScope at 60-120fps
    @Volatile var liveAudioEnergy: Float = 0f
        private set
    @Volatile var liveAudioBass: Float = 0f
        private set
    @Volatile var liveAudioLowMid: Float = 0f
        private set
    @Volatile var liveAudioHighMid: Float = 0f
        private set
    @Volatile var liveAudioTreble: Float = 0f
        private set
    @Volatile var liveAudioBeatPulse: Float = 0f
        private set
    @Volatile var liveAudioUpdatedAtMs: Long = 0L
        private set

    @Volatile
    private var onToggleFavoriteCallback: (() -> Unit)? = null

    @Volatile
    private var onOffsetChangedCallback: ((Int, Int) -> Unit)? = null

    fun setOnToggleFavoriteHandler(handler: (() -> Unit)?) {
        onToggleFavoriteCallback = handler
    }

    fun setOnOffsetChangedHandler(handler: ((Int, Int) -> Unit)?) {
        onOffsetChangedCallback = handler
    }

    fun requestToggleFavorite() {
        onToggleFavoriteCallback?.invoke()
    }

    fun notifyOverlayOffsetDragged(offsetXDp: Int, offsetYDp: Int) {
        val cur = _islandConfig.value
        if (cur.offsetX != offsetXDp || cur.offsetY != offsetYDp) {
            _islandConfig.value = cur.copy(offsetX = offsetXDp, offsetY = offsetYDp)
        }
        onOffsetChangedCallback?.invoke(offsetXDp, offsetYDp)
    }

    fun updateAudioTelemetry(
        energy: Float,
        bass: Float,
        lowMid: Float,
        highMid: Float,
        treble: Float,
        beatPulse: Float,
        timestampMs: Long
    ) {
        liveAudioEnergy = energy.coerceIn(0f, 1f)
        liveAudioBass = bass.coerceIn(0f, 1f)
        liveAudioLowMid = lowMid.coerceIn(0f, 1f)
        liveAudioHighMid = highMid.coerceIn(0f, 1f)
        liveAudioTreble = treble.coerceIn(0f, 1f)
        liveAudioBeatPulse = beatPulse.coerceIn(0f, 1f)
        liveAudioUpdatedAtMs = timestampMs
    }

    fun resetAudioTelemetry() {
        liveAudioEnergy = 0f
        liveAudioBass = 0f
        liveAudioLowMid = 0f
        liveAudioHighMid = 0f
        liveAudioTreble = 0f
        liveAudioBeatPulse = 0f
        liveAudioUpdatedAtMs = 0L
    }

    fun update(track: Track?, isPlaying: Boolean, positionMs: Long, durationMs: Long) {
        val prev = _snapshot.value
        val preservedLyric = if (track?.id != null && track.id == prev.track?.id) {
            prev.currentLyricLine
        } else {
            null
        }
        if (!isPlaying) {
            resetAudioTelemetry()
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
