package com.example.player

import android.annotation.SuppressLint
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.example.MainActivity
import com.example.R
import com.example.data.model.DynamicIslandMaterial
import com.example.data.model.DynamicIslandModel
import com.example.data.model.LockScreenStyle
import com.example.data.model.Track
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

data class NoctyOverlaySnapshot(
    val track: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

data class NoctyIslandConfig(
    val enabled: Boolean = true,
    val model: DynamicIslandModel = DynamicIslandModel.CAPSULE,
    val material: DynamicIslandMaterial = DynamicIslandMaterial.OLED_BLACK,
    val offsetX: Int = 0,
    val lockScreenStyle: LockScreenStyle = LockScreenStyle.GLASS_FROSTED
)

data class NoctyIncomingNotification(
    val id: String,
    val sender: String,
    val message: String,
    val timestampMs: Long = System.currentTimeMillis()
)

object NoctyOverlayStateBridge {
    private val _snapshot = MutableStateFlow(NoctyOverlaySnapshot())
    val snapshot: StateFlow<NoctyOverlaySnapshot> = _snapshot.asStateFlow()

    private val _islandConfig = MutableStateFlow(NoctyIslandConfig())
    val islandConfig: StateFlow<NoctyIslandConfig> = _islandConfig.asStateFlow()

    private val _incomingNotification = MutableStateFlow<NoctyIncomingNotification?>(null)
    val incomingNotification: StateFlow<NoctyIncomingNotification?> = _incomingNotification.asStateFlow()

    fun update(track: Track?, isPlaying: Boolean, positionMs: Long, durationMs: Long) {
        _snapshot.value = NoctyOverlaySnapshot(
            track = track,
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs
        )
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

/**
 * Legacy fallback `SYSTEM_ALERT_WINDOW` Floating Dynamic Island pill service (used only if
 * AccessibilityService overlay is not active). Primary overlay uses [NoctyAccessibilityIslandService]
 * with `TYPE_ACCESSIBILITY_OVERLAY`.
 */
class NoctyFloatingIslandService : Service() {

    companion object {
        fun syncServiceState(context: Context, enabled: Boolean, hasTrack: Boolean) {
            runCatching {
                val accessibilityRunning = NoctyAccessibilityHelper.isServiceEnabled(context)
                val canDraw = Settings.canDrawOverlays(context)
                val intent = Intent(context, NoctyFloatingIslandService::class.java)
                if (!accessibilityRunning && enabled && hasTrack && canDraw) {
                    context.startService(intent)
                } else {
                    context.stopService(intent)
                }
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var rootView: LinearLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var coverView: ImageView? = null
    private var titleView: TextView? = null
    private var artistView: TextView? = null
    private var playPauseBtn: ImageButton? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var collectJob: Job? = null
    private var lastLoadedCoverUrl: String? = null
    private val imageLoader by lazy { ImageLoader.Builder(this).build() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        connectMediaController()
        createOverlayView()
        observeSnapshot()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (rootView == null) {
            createOverlayView()
            observeSnapshot()
        }
        return START_STICKY
    }

    private fun connectMediaController() {
        runCatching {
            val token = SessionToken(this, ComponentName(this, NoctyPlaybackService::class.java))
            val future = MediaController.Builder(this, token).buildAsync()
            controllerFuture = future
            future.addListener({
                mediaController = runCatching { future.get() }.getOrNull()
            }, ContextCompat.getMainExecutor(this))
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    @SuppressLint("ClickableViewAccessibility")
    private fun createOverlayView() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: run {
            stopSelf()
            return
        }
        windowManager = wm

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(42)
        }
        layoutParams = params

        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(28).toFloat()
            setColor(Color.argb(232, 18, 18, 22))
            setStroke(dp(1), Color.argb(65, 255, 255, 255))
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = bg
            setPadding(dp(10), dp(7), dp(10), dp(7))
            elevation = dp(12).toFloat()
        }

        val art = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(30), dp(30))
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(R.drawable.img_nocty_brand_icon)
            clipToOutline = true
            background = GradientDrawable().apply {
                cornerRadius = dp(9).toFloat()
                setColor(Color.BLACK)
            }
        }
        coverView = art
        container.addView(art)

        val textBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(dp(134), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(9)
                marginEnd = dp(6)
            }
        }
        val titleTv = TextView(this).apply {
            text = "NOCTY"
            setTextColor(Color.WHITE)
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val artistTv = TextView(this).apply {
            text = "Liquid Glass"
            setTextColor(Color.argb(180, 255, 255, 255))
            textSize = 10.5f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        titleView = titleTv
        artistView = artistTv
        textBox.addView(titleTv)
        textBox.addView(artistTv)
        container.addView(textBox)

        val playBtn = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(32), dp(32))
            setBackgroundColor(Color.TRANSPARENT)
            setColorFilter(Color.WHITE)
            setImageResource(android.R.drawable.ic_media_play)
            contentDescription = "Play/Pause"
            setOnClickListener {
                runCatching {
                    val ctrl = mediaController ?: return@runCatching
                    if (ctrl.isPlaying) ctrl.pause() else ctrl.play()
                }
            }
        }
        playPauseBtn = playBtn
        container.addView(playBtn)

        val nextBtn = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(30), dp(30))
            setBackgroundColor(Color.TRANSPARENT)
            setColorFilter(Color.argb(210, 255, 255, 255))
            setImageResource(android.R.drawable.ic_media_next)
            contentDescription = "Next"
            setOnClickListener {
                runCatching { mediaController?.seekToNextMediaItem() }
            }
        }
        container.addView(nextBtn)

        // Drag to reposition or tap to open app
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        container.setOnTouchListener { _, event ->
            val p = layoutParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = p.x
                    initialY = p.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) {
                        moved = true
                        p.x = initialX + dx
                        p.y = (initialY + dy).coerceAtLeast(dp(16))
                        runCatching { windowManager?.updateViewLayout(container, p) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        runCatching {
                            val launch = Intent(this, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            }
                            startActivity(launch)
                        }
                    }
                    true
                }
                else -> false
            }
        }

        rootView = container
        runCatching {
            wm.addView(container, params)
        }.onFailure {
            rootView = null
            stopSelf()
        }
    }

    private fun observeSnapshot() {
        collectJob?.cancel()
        collectJob = scope.launch {
            NoctyOverlayStateBridge.snapshot.collect { snap ->
                val track = snap.track
                if (track == null) {
                    rootView?.visibility = View.GONE
                    return@collect
                }
                rootView?.visibility = View.VISIBLE
                titleView?.text = track.title
                artistView?.text = track.artist
                playPauseBtn?.setImageResource(
                    if (snap.isPlaying) android.R.drawable.ic_media_pause
                    else android.R.drawable.ic_media_play
                )

                val cover = track.coverUrl
                if (!cover.isNullOrBlank() && cover != lastLoadedCoverUrl) {
                    lastLoadedCoverUrl = cover
                    launch(Dispatchers.IO) {
                        val req = ImageRequest.Builder(this@NoctyFloatingIslandService)
                            .data(cover)
                            .allowHardware(false)
                            .size(96)
                            .build()
                        val bmp = runCatching { imageLoader.execute(req).image?.toBitmap() }.getOrNull()
                        if (bmp != null) {
                            launch(Dispatchers.Main) {
                                coverView?.setImageBitmap(bmp)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        collectJob?.cancel()
        runCatching {
            rootView?.let { windowManager?.removeViewImmediate(it) }
        }
        rootView = null
        controllerFuture?.let { runCatching { MediaController.releaseFuture(it) } }
        scope.cancel()
        super.onDestroy()
    }
}
