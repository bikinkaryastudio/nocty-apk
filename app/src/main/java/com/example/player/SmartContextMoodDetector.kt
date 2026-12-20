package com.example.player

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.ContextCompat
import com.example.data.model.DetectedActivityType
import com.example.data.model.DetectedEmotionType
import com.example.data.model.ManualMoodOverride
import com.example.data.model.SmartMoodContextState
import com.example.data.model.Track
import com.example.ui.viewmodel.NoctyRoastEngine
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
import java.util.Calendar
import kotlin.math.sqrt

/**
 * Privacy-friendly, non-intrusive context & mood detection engine combining:
 * 1) Time of day & day of week
 * 2) Wi-Fi vs mobile/offline state (ACCESS_NETWORK_STATE)
 * 3) Bluetooth / Car / Headset output routing & media volume (AudioManager — no runtime permissions)
 * 4) Lightweight periodic accelerometer variance bursts (+ passive step delta if ACTIVITY_RECOGNITION is already granted)
 * 5) Real-time listening behavior (repeats, late-night mellow tracks, rapid skips, full unskipped listens)
 */
class SmartContextMoodDetector(context: Context) {

    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val connectivityManager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(SmartMoodContextState())
    val state: StateFlow<SmartMoodContextState> = _state.asStateFlow()

    @Volatile
    private var isDeviceMoving: Boolean = false

    @Volatile
    private var lastAccelVariance: Float = 0f

    @Volatile
    private var lastStepCounterValue: Float = -1f

    @Volatile
    private var recentStepBurstDetected: Boolean = false

    @Volatile
    private var manualOverride: ManualMoodOverride = ManualMoodOverride.AUTO

    private var repeatedTrackStreak: Int = 0
    private var lastStartedTrackId: String? = null
    private var lastTrackMellow: Boolean = false
    private var fullListenStreak: Int = 0
    private val recentEarlySkipTimestamps = ArrayDeque<Long>()
    private var lastSkipTimestampMs: Long = 0L

    private var monitorJob: Job? = null
    private var burstJob: Job? = null

    init {
        scope.launch {
            evaluateAndPublish()
            delay(1_500L)
            startLightweightMonitor()
        }
    }

    fun setManualOverride(mode: ManualMoodOverride) {
        manualOverride = mode
        evaluateAndPublish()
    }

    fun setQueueRefreshing(refreshing: Boolean) {
        _state.update { it.copy(isRefreshingQueue = refreshing) }
    }

    fun recordTrackStart(track: Track) {
        if (lastStartedTrackId == track.id) {
            repeatedTrackStreak += 1
        } else {
            lastStartedTrackId = track.id
            repeatedTrackStreak = 1
        }
        lastTrackMellow = NoctyRoastEngine.isSadOrMellowTrack(track)
        sampleMotionBurstOnce()
        evaluateAndPublish()
    }

    fun recordEarlySkip(positionMs: Long) {
        val now = System.currentTimeMillis()
        lastSkipTimestampMs = now
        if (positionMs < 35_000L) {
            recentEarlySkipTimestamps.addLast(now)
        }
        while (recentEarlySkipTimestamps.isNotEmpty() && now - recentEarlySkipTimestamps.first() > 95_000L) {
            recentEarlySkipTimestamps.removeFirst()
        }
        fullListenStreak = 0
        evaluateAndPublish()
    }

    fun recordFullListen(track: Track) {
        fullListenStreak = (fullListenStreak + 1).coerceAtMost(10)
        lastTrackMellow = NoctyRoastEngine.isSadOrMellowTrack(track)
        // Clear skip restlessness once user settles on a full song
        recentEarlySkipTimestamps.clear()
        evaluateAndPublish()
    }

    fun refreshSignalsNow() {
        sampleMotionBurstOnce()
        evaluateAndPublish()
    }

    private fun startLightweightMonitor() {
        monitorJob?.cancel()
        monitorJob = scope.launch {
            while (isActive) {
                sampleMotionBurstOnce()
                delay(45_000L)
            }
        }
    }

    private fun sampleMotionBurstOnce() {
        val sm = sensorManager ?: return
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val hasActivityPerm = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED
        val stepSensor = if (hasActivityPerm) sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) else null

        if (accel == null && stepSensor == null) {
            evaluateAndPublish()
            return
        }

        burstJob?.cancel()
        burstJob = scope.launch {
            val magnitudes = mutableListOf<Float>()
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ACCELEROMETER -> {
                            val x = event.values.getOrNull(0) ?: 0f
                            val y = event.values.getOrNull(1) ?: 0f
                            val z = event.values.getOrNull(2) ?: 0f
                            magnitudes += sqrt(x * x + y * y + z * z)
                        }
                        Sensor.TYPE_STEP_COUNTER -> {
                            val totalSteps = event.values.getOrNull(0) ?: return
                            if (lastStepCounterValue >= 0f && totalSteps - lastStepCounterValue >= 2f) {
                                recentStepBurstDetected = true
                            }
                            lastStepCounterValue = totalSteps
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            runCatching {
                accel?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL) }
                stepSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL) }
                delay(1_150L)
            }
            runCatching { sm.unregisterListener(listener) }

            if (magnitudes.size >= 3) {
                val mean = magnitudes.average().toFloat()
                val variance = magnitudes.map { (it - mean) * (it - mean) }.average().toFloat()
                lastAccelVariance = variance
                isDeviceMoving = recentStepBurstDetected || variance > 0.38f
                recentStepBurstDetected = false
            }
            evaluateAndPublish()
        }
    }

    private fun isWifiConnected(): Boolean {
        val cm = connectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    private fun detectBluetoothOrCarAudio(): Pair<Boolean, Boolean> {
        val am = audioManager ?: return false to false
        val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        var btAudio = false
        var carAudio = false
        for (dev in devices) {
            val type = dev.type
            val isBt = type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                type == AudioDeviceInfo.TYPE_BLE_SPEAKER
            if (isBt) {
                btAudio = true
                val name = dev.productName?.toString()?.lowercase().orEmpty()
                if (name.contains("car") ||
                    name.contains("auto") ||
                    name.contains("toyota") ||
                    name.contains("honda") ||
                    name.contains("mazda") ||
                    name.contains("hyundai") ||
                    name.contains("uconnect") ||
                    name.contains("sync") ||
                    name.contains("drive")
                ) {
                    carAudio = true
                }
            }
        }
        return btAudio to carAudio
    }

    private fun currentVolumeRatio(): Float {
        val am = audioManager ?: return 0.5f
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return cur.toFloat() / max.toFloat()
    }

    private fun evaluateAndPublish() {
        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val isWeekday = dayOfWeek in Calendar.MONDAY..Calendar.FRIDAY
        val isOfficeHours = isWeekday && hour in 8..16
        val isLateNight = (hour == 22 && minute >= 30) || hour >= 23 || hour < 4 || (hour == 4 && minute <= 30)

        val onWifi = isWifiConnected()
        val (onBluetoothAudio, isCarAudio) = detectBluetoothOrCarAudio()
        val volRatio = currentVolumeRatio()
        val now = System.currentTimeMillis()
        while (recentEarlySkipTimestamps.isNotEmpty() && now - recentEarlySkipTimestamps.first() > 95_000L) {
            recentEarlySkipTimestamps.removeFirst()
        }
        val highSkipFrequency = recentEarlySkipTimestamps.size >= 3 ||
            (recentEarlySkipTimestamps.size >= 2 && now - lastSkipTimestampMs < 25_000L)

        // Manual mood lock takes top priority while still preserving context metadata
        if (manualOverride != ManualMoodOverride.AUTO) {
            val lockedState = when (manualOverride) {
                ManualMoodOverride.FOCUS -> SmartMoodContextState(
                    overrideMode = ManualMoodOverride.FOCUS,
                    activityType = DetectedActivityType.OFFICE_FOCUS,
                    emotionType = DetectedEmotionType.FOCUSED,
                    emoji = "💼",
                    displayBadgeId = "💼 Mode Fokus • Terkunci",
                    displayBadgeEn = "💼 Focus Mode • Locked",
                    shortLabelId = "💼 Fokus",
                    shortLabelEn = "💼 Focus",
                    reasonId = "Dikunci manual: akustik hangat, indie santai & groove fokus",
                    reasonEn = "Manually locked: warm acoustic, chill indie & focus grooves",
                    subgenreHints = listOf("acoustic", "indie chill", "lo-fi groove", "mellow pop"),
                    isLockedManually = true,
                    isRefreshingQueue = _state.value.isRefreshingQueue
                )
                ManualMoodOverride.MELANCHOLIC -> SmartMoodContextState(
                    overrideMode = ManualMoodOverride.MELANCHOLIC,
                    activityType = DetectedActivityType.LATE_NIGHT_REST,
                    emotionType = DetectedEmotionType.MELANCHOLIC,
                    emoji = "🌧️",
                    displayBadgeId = "🌧️ Vibe Galau • Melankolis",
                    displayBadgeEn = "🌧️ Melancholic Mood",
                    shortLabelId = "🌧️ Galau",
                    shortLabelEn = "🌧️ Blue",
                    reasonId = "Dikunci manual: balada intim, R&B lembut & lagu penuh rasa",
                    reasonEn = "Manually locked: intimate ballads & soft late-night R&B",
                    subgenreHints = listOf("sad ballad", "indie galau", "soft r&b", "acoustic heartbreak"),
                    isLockedManually = true,
                    isRefreshingQueue = _state.value.isRefreshingQueue
                )
                ManualMoodOverride.ENERGETIC -> SmartMoodContextState(
                    overrideMode = ManualMoodOverride.ENERGETIC,
                    activityType = DetectedActivityType.COMMUTE_WORKOUT,
                    emotionType = DetectedEmotionType.ENERGETIC_HAPPY,
                    emoji = "⚡",
                    displayBadgeId = "⚡ Mode Semangat • Terkunci",
                    displayBadgeEn = "⚡ Energetic Mode • Locked",
                    shortLabelId = "⚡ Semangat",
                    shortLabelEn = "⚡ Upbeat",
                    reasonId = "Dikunci manual: lagu upbeat, sing-along & groove energik",
                    reasonEn = "Manually locked: upbeat pop, sing-along & energetic grooves",
                    subgenreHints = listOf("upbeat pop", "feel good hits", "dance pop", "sing along"),
                    isLockedManually = true,
                    isRefreshingQueue = _state.value.isRefreshingQueue
                )
                ManualMoodOverride.CHILL -> SmartMoodContextState(
                    overrideMode = ManualMoodOverride.CHILL,
                    activityType = DetectedActivityType.DAILY_CHILL,
                    emotionType = DetectedEmotionType.CALM,
                    emoji = "🎧",
                    displayBadgeId = "🎧 Mode Santai • Terkunci",
                    displayBadgeEn = "🎧 Chill Mode • Locked",
                    shortLabelId = "🎧 Santai",
                    shortLabelEn = "🎧 Chill",
                    reasonId = "Dikunci manual: santai sore, bedroom pop & R&B halus",
                    reasonEn = "Manually locked: laid-back bedroom pop & smooth R&B",
                    subgenreHints = listOf("chill pop", "bedroom pop", "neo soul", "warm acoustic"),
                    isLockedManually = true,
                    isRefreshingQueue = _state.value.isRefreshingQueue
                )
                ManualMoodOverride.AUTO -> SmartMoodContextState()
            }
            _state.value = lockedState
            return
        }

        // 1. Detect Activity & Daily Context
        val activity = when {
            isLateNight -> DetectedActivityType.LATE_NIGHT_REST
            onBluetoothAudio || isCarAudio || isDeviceMoving -> DetectedActivityType.COMMUTE_WORKOUT
            isOfficeHours && (!isDeviceMoving || onWifi) -> DetectedActivityType.OFFICE_FOCUS
            else -> DetectedActivityType.DAILY_CHILL
        }

        // 2. Detect Emotion from Listening Habits
        val emotion = when {
            highSkipFrequency -> DetectedEmotionType.RESTLESS_NEED_REFRESH
            (repeatedTrackStreak >= 2 && (isLateNight || lastTrackMellow)) || (isLateNight && lastTrackMellow) ->
                DetectedEmotionType.MELANCHOLIC
            volRatio >= 0.70f && fullListenStreak >= 1 && !lastTrackMellow ->
                DetectedEmotionType.ENERGETIC_HAPPY
            activity == DetectedActivityType.OFFICE_FOCUS ->
                DetectedEmotionType.FOCUSED
            else -> DetectedEmotionType.CALM
        }

        // 3. Compose Rich User-Friendly Badge, Reason & Subgenre Hints
        val nextState = when {
            emotion == DetectedEmotionType.RESTLESS_NEED_REFRESH -> SmartMoodContextState(
                overrideMode = ManualMoodOverride.AUTO,
                activityType = activity,
                emotionType = emotion,
                emoji = "🔄",
                displayBadgeId = "🔄 Butuh Penyegaran",
                displayBadgeEn = "🔄 Fresh Vibe Shift",
                shortLabelId = "🔄 Penyegaran",
                shortLabelEn = "🔄 Refresh",
                reasonId = "Terdeteksi beberapa skip cepat — mengarahkan ke vibe lebih segar",
                reasonEn = "Quick skips detected — shifting queue toward a fresher tempo",
                subgenreHints = listOf("fresh indie pop", "upbeat groove", "feel good hits"),
                isLockedManually = false,
                isRefreshingQueue = _state.value.isRefreshingQueue
            )
            activity == DetectedActivityType.LATE_NIGHT_REST && emotion == DetectedEmotionType.MELANCHOLIC -> SmartMoodContextState(
                overrideMode = ManualMoodOverride.AUTO,
                activityType = activity,
                emotionType = emotion,
                emoji = "🌙",
                displayBadgeId = "🌙 Vibe Malam • Melankolis",
                displayBadgeEn = "🌙 Late Night • Melancholic",
                shortLabelId = "🌙 Melankolis",
                shortLabelEn = "🌙 Late Night",
                reasonId = "Larut malam (22.30–04.30) & lagu mellow/berulang terdeteksi",
                reasonEn = "Late night hours with mellow or repeated listening detected",
                subgenreHints = listOf("late night r&b", "slow acoustic", "mellow indie"),
                isLockedManually = false,
                isRefreshingQueue = _state.value.isRefreshingQueue
            )
            activity == DetectedActivityType.LATE_NIGHT_REST -> SmartMoodContextState(
                overrideMode = ManualMoodOverride.AUTO,
                activityType = activity,
                emotionType = emotion,
                emoji = "🌙",
                displayBadgeId = "🌙 Vibe Malam • Tenang",
                displayBadgeEn = "🌙 Late Night • Calm",
                shortLabelId = "🌙 Vibe Malam",
                shortLabelEn = "🌙 Night Vibe",
                reasonId = "Larut malam — memprioritaskan tempo lambat & R&B lembut",
                reasonEn = "Late night hours — prioritizing soft R&B & slow night grooves",
                subgenreHints = listOf("late night r&b", "soft soul", "slow pop"),
                isLockedManually = false,
                isRefreshingQueue = _state.value.isRefreshingQueue
            )
            activity == DetectedActivityType.COMMUTE_WORKOUT -> SmartMoodContextState(
                overrideMode = ManualMoodOverride.AUTO,
                activityType = activity,
                emotionType = emotion,
                emoji = if (emotion == DetectedEmotionType.ENERGETIC_HAPPY) "⚡" else "🎧",
                displayBadgeId = when {
                    isCarAudio -> "🚗 Perjalanan Berkendara"
                    emotion == DetectedEmotionType.ENERGETIC_HAPPY -> "⚡ Perjalanan • Semangat"
                    else -> "🎧 Perjalanan Santai"
                },
                displayBadgeEn = when {
                    isCarAudio -> "🚗 Car Commute Mix"
                    emotion == DetectedEmotionType.ENERGETIC_HAPPY -> "⚡ Active • Upbeat"
                    else -> "🎧 Commute Chill"
                },
                shortLabelId = if (emotion == DetectedEmotionType.ENERGETIC_HAPPY) "⚡ Semangat" else "🎧 Perjalanan",
                shortLabelEn = if (emotion == DetectedEmotionType.ENERGETIC_HAPPY) "⚡ Upbeat" else "🎧 Commute",
                reasonId = buildList {
                    if (isCarAudio) add("Audio mobil terhubung")
                    else if (onBluetoothAudio) add("Bluetooth audio terhubung")
                    if (isDeviceMoving) add("Pergerakan aktif")
                    if (volRatio >= 0.70f) add("Volume >70%")
                }.joinToString(" • ").ifBlank { "Mode perjalanan & gerak aktif" },
                reasonEn = buildList {
                    if (isCarAudio) add("Car audio connected")
                    else if (onBluetoothAudio) add("Bluetooth audio connected")
                    if (isDeviceMoving) add("Active motion")
                    if (volRatio >= 0.70f) add("Volume >70%")
                }.joinToString(" • ").ifBlank { "Active commute & motion mix" },
                subgenreHints = listOf("upbeat pop", "sing along", "energetic groove"),
                isLockedManually = false,
                isRefreshingQueue = _state.value.isRefreshingQueue
            )
            activity == DetectedActivityType.OFFICE_FOCUS -> SmartMoodContextState(
                overrideMode = ManualMoodOverride.AUTO,
                activityType = activity,
                emotionType = emotion,
                emoji = "💼",
                displayBadgeId = "💼 Mode Fokus Kantor",
                displayBadgeEn = "💼 Office Focus Mode",
                shortLabelId = "💼 Fokus Kantor",
                shortLabelEn = "💼 Focus",
                reasonId = buildList {
                    add("Hari kerja (08.00–17.00)")
                    if (onWifi) add("Wi-Fi aktif")
                    if (!isDeviceMoving) add("Perangkat diam")
                }.joinToString(" • "),
                reasonEn = buildList {
                    add("Weekday focus hours")
                    if (onWifi) add("Wi-Fi active")
                    if (!isDeviceMoving) add("Device steady")
                }.joinToString(" • "),
                subgenreHints = listOf("warm acoustic", "indie chill", "calm groove"),
                isLockedManually = false,
                isRefreshingQueue = _state.value.isRefreshingQueue
            )
            emotion == DetectedEmotionType.ENERGETIC_HAPPY -> SmartMoodContextState(
                overrideMode = ManualMoodOverride.AUTO,
                activityType = activity,
                emotionType = emotion,
                emoji = "✨",
                displayBadgeId = "✨ Bersemangat • Happy",
                displayBadgeEn = "✨ Happy & Upbeat",
                shortLabelId = "✨ Happy",
                shortLabelEn = "✨ Upbeat",
                reasonId = "Volume >70% & mendengarkan penuh tanpa skip",
                reasonEn = "Volume >70% with full unskipped listens",
                subgenreHints = listOf("feel good pop", "upbeat hits", "bright groove"),
                isLockedManually = false,
                isRefreshingQueue = _state.value.isRefreshingQueue
            )
            emotion == DetectedEmotionType.MELANCHOLIC -> SmartMoodContextState(
                overrideMode = ManualMoodOverride.AUTO,
                activityType = activity,
                emotionType = emotion,
                emoji = "🌧️",
                displayBadgeId = "🌧️ Vibe Melankolis",
                displayBadgeEn = "🌧️ Melancholic Vibe",
                shortLabelId = "🌧️ Melankolis",
                shortLabelEn = "🌧️ Mellow",
                reasonId = "Pengulangan lagu syahdu terdeteksi dari pola dengarmu",
                reasonEn = "Repeated mellow listening pattern detected",
                subgenreHints = listOf("mellow ballad", "indie acoustic", "soft r&b"),
                isLockedManually = false,
                isRefreshingQueue = _state.value.isRefreshingQueue
            )
            else -> SmartMoodContextState(
                overrideMode = ManualMoodOverride.AUTO,
                activityType = activity,
                emotionType = emotion,
                emoji = "🎧",
                displayBadgeId = "🎧 Santai & Selaras",
                displayBadgeEn = "🎧 Chill & Balanced",
                shortLabelId = "🎧 Santai",
                shortLabelEn = "🎧 Chill",
                reasonId = "Menyesuaikan lagu satu vibe dengan pilihanmu",
                reasonEn = "Matching songs with the same sonic vibe",
                subgenreHints = listOf("indie pop", "chill pop", "acoustic groove"),
                isLockedManually = false,
                isRefreshingQueue = _state.value.isRefreshingQueue
            )
        }
        _state.value = nextState
    }

    fun release() {
        monitorJob?.cancel()
        burstJob?.cancel()
        scope.cancel()
    }
}
