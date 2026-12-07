package com.example.player

import android.annotation.SuppressLint
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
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
import com.example.ui.components.formatDurationMs
import com.google.common.util.concurrent.ListenableFuture
import com.vanniktech.emoji.EmojiTextView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

data class NoctyOverlaySnapshot(
    val track: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val currentLyricLine: String? = null,
    val isFavorite: Boolean = false
)

data class NoctyIslandConfig(
    val enabled: Boolean = true,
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

/**
 * Real-time `TYPE_APPLICATION_OVERLAY` Floating Dynamic Island service powered by `SYSTEM_ALERT_WINDOW`.
 * Features:
 * - Automatic `DisplayCutout.boundingRects` detection to reserve a centered camera-hole safe gap
 * - Sleek 34dp capsule height that avoids colliding with status bar clock and system icons
 * - Bundled Plus Jakarta Sans, Inter, and JetBrains Mono (`tnum`) fonts + Apple iOS EmojiTextView
 * - Tap capsule -> Expand; Tap outside (`FLAG_WATCH_OUTSIDE_TOUCH`) or tap again -> Collapse
 * - Double-tap or cover tap -> Jump straight to NowPlayingSheet
 * - Auto-revert incoming notification morph back to music capsule after 3.5 seconds
 */
class NoctyFloatingIslandService : Service() {

    companion object {
        private const val NOTIF_AUTO_REVERT_MS = 3_500L

        fun syncServiceState(context: Context, enabled: Boolean, hasTrack: Boolean) {
            runCatching {
                val canDraw = Settings.canDrawOverlays(context)
                val intent = Intent(context, NoctyFloatingIslandService::class.java)
                if (enabled && hasTrack && canDraw) {
                    context.startService(intent)
                } else {
                    context.stopService(intent)
                }
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var rootFrame: FrameLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var compactRow: LinearLayout? = null
    private var compactArt: ImageView? = null
    private var compactTitle: EmojiTextView? = null
    private var compactCameraGap: View? = null
    private var compactWave: NativeOverlayWaveView? = null
    private var compactTimer: EmojiTextView? = null
    private var compactPlayBtn: ImageButton? = null

    private var expandedCol: LinearLayout? = null
    private var expArt: ImageView? = null
    private var expTitle: EmojiTextView? = null
    private var expArtist: EmojiTextView? = null
    private var expWave: NativeOverlayWaveView? = null
    private var expLyric: EmojiTextView? = null
    private var expElapsed: EmojiTextView? = null
    private var expProgress: ProgressBar? = null
    private var expRemaining: EmojiTextView? = null
    private var expLoveBtn: ImageButton? = null
    private var expPlayBtn: ImageButton? = null

    private var notifRow: LinearLayout? = null
    private var notifSender: EmojiTextView? = null
    private var notifMessage: EmojiTextView? = null

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var collectJob: Job? = null
    private var lastLoadedCoverUrl: String? = null
    private var isExpanded = false
    private var userDraggedPosition = false
    private var lastAppliedOffsetX: Int = Int.MIN_VALUE
    private var currentWatchOutsideFlag = false
    private var lastNotifId: String? = null
    private var autoRevertNotifRunnable: Runnable? = null
    private var pendingSingleTapRunnable: Runnable? = null
    private var lastTapUpTimeMs = 0L
    private val imageLoader by lazy { ImageLoader.Builder(this).build() }

    private var jakartaBold: Typeface = Typeface.DEFAULT_BOLD
    private var interRegular: Typeface = Typeface.DEFAULT
    private var monoMedium: Typeface = Typeface.MONOSPACE

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        loadBundledFonts()
        connectMediaController()
        createOverlayView()
        observeSnapshot()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (rootFrame == null) {
            loadBundledFonts()
            createOverlayView()
            observeSnapshot()
        }
        return START_STICKY
    }

    private fun loadBundledFonts() {
        jakartaBold = runCatching {
            ResourcesCompat.getFont(this, R.font.plus_jakarta_sans_bold)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD

        interRegular = runCatching {
            ResourcesCompat.getFont(this, R.font.inter)
        }.getOrNull() ?: Typeface.DEFAULT

        monoMedium = runCatching {
            ResourcesCompat.getFont(this, R.font.jetbrains_mono)
        }.getOrNull() ?: Typeface.MONOSPACE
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
    private fun dpf(value: Float): Float = value * resources.displayMetrics.density

    private data class CutoutGeometry(
        val cameraGapPx: Int,
        val topMarginPx: Int
    )

    private fun detectCutoutGeometry(wm: WindowManager): CutoutGeometry {
        val cutout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { wm.currentWindowMetrics.windowInsets.displayCutout }.getOrNull()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { rootFrame?.rootWindowInsets?.displayCutout }.getOrNull()
        } else {
            null
        }
        val rect = cutout?.boundingRects?.firstOrNull()
        if (rect == null || rect.width() <= 0 || rect.height() <= 0) {
            return CutoutGeometry(cameraGapPx = dp(8), topMarginPx = dp(10))
        }
        val screenW = resources.displayMetrics.widthPixels.coerceAtLeast(1)
        val centerDist = abs(rect.centerX() - screenW / 2)
        val isCenteredCutout = centerDist < screenW * 0.16f
        val safeGap = if (isCenteredCutout) {
            (rect.width() + dp(10)).coerceIn(dp(26), dp(68))
        } else {
            dp(8)
        }
        val topAligned = rect.top.coerceIn(dp(4), dp(14))
        return CutoutGeometry(cameraGapPx = safeGap, topMarginPx = topAligned)
    }

    private fun applySurfaceStyle(
        container: View,
        material: DynamicIslandMaterial,
        expanded: Boolean
    ) {
        val corner = if (expanded) dpf(28f) else dpf(17f)
        val strokeColor = if (material == DynamicIslandMaterial.LIQUID_GLASS_BLUR) {
            Color.argb(82, 255, 255, 255)
        } else {
            Color.argb(54, 255, 255, 255)
        }
        val bg = if (material == DynamicIslandMaterial.LIQUID_GLASS_BLUR) {
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.argb(232, 34, 36, 44),
                    Color.argb(226, 16, 17, 22)
                )
            )
        } else {
            GradientDrawable().apply {
                setColor(Color.argb(244, 6, 6, 8))
            }
        }
        bg.shape = GradientDrawable.RECTANGLE
        bg.cornerRadius = corner
        bg.setStroke(dp(1), strokeColor)
        container.background = bg
    }

    private fun updateWindowLayoutFlags(expandedOrNotif: Boolean, offsetX: Int) {
        val wm = windowManager ?: return
        val root = rootFrame ?: return
        val p = layoutParams ?: return
        var dirty = false

        if (currentWatchOutsideFlag != expandedOrNotif) {
            currentWatchOutsideFlag = expandedOrNotif
            p.flags = if (expandedOrNotif) {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
            } else {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            }
            dirty = true
        }

        if (!userDraggedPosition && lastAppliedOffsetX != offsetX) {
            lastAppliedOffsetX = offsetX
            p.x = offsetX
            dirty = true
        }

        if (dirty) {
            runCatching { wm.updateViewLayout(root, p) }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createOverlayView() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: run {
            stopSelf()
            return
        }
        windowManager = wm

        val cutoutGeo = detectCutoutGeometry(wm)
        val initialConfig = NoctyOverlayStateBridge.islandConfig.value
        lastAppliedOffsetX = initialConfig.offsetX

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
            x = initialConfig.offsetX
            y = cutoutGeo.topMarginPx
        }
        layoutParams = params

        val root = FrameLayout(this).apply {
            elevation = dpf(14f)
            visibility = View.GONE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            root.setOnApplyWindowInsetsListener { _, insets ->
                val updated = detectCutoutGeometry(wm)
                compactCameraGap?.layoutParams = LinearLayout.LayoutParams(updated.cameraGapPx, 1)
                if (!userDraggedPosition) {
                    layoutParams?.let { lp ->
                        if (lp.y != updated.topMarginPx) {
                            lp.y = updated.topMarginPx
                            runCatching { wm.updateViewLayout(root, lp) }
                        }
                    }
                }
                insets
            }
        }
        applySurfaceStyle(root, initialConfig.material, expanded = false)

        // 1. Compact Floating Capsule Row (34dp height, left art + title, centered camera cutout gap, right wave + timer + toggle)
        val cRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34))
            setPadding(dp(7), dp(4), dp(8), dp(4))
        }
        val cArt = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(22), dp(22))
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(R.drawable.img_nocty_brand_icon)
            clipToOutline = true
            background = GradientDrawable().apply {
                cornerRadius = dpf(7f)
                setColor(Color.BLACK)
            }
        }
        val cTitle = EmojiTextView(this).apply {
            text = "NOCTY"
            setTextColor(Color.WHITE)
            textSize = 11.5f
            setEmojiSize(dp(13), false)
            typeface = jakartaBold
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(dp(72), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(6)
            }
        }
        val cGap = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(cutoutGeo.cameraGapPx, 1)
        }
        val cWave = NativeOverlayWaveView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(18), dp(14)).apply {
                marginEnd = dp(5)
            }
        }
        val cTimer = EmojiTextView(this).apply {
            text = "0:00"
            setTextColor(Color.argb(215, 255, 255, 255))
            textSize = 10.5f
            typeface = monoMedium
            fontFeatureSettings = "tnum"
            maxLines = 1
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dp(4)
            }
        }
        val cPlay = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(24), dp(24))
            setBackgroundColor(Color.TRANSPARENT)
            setColorFilter(Color.WHITE)
            setImageResource(android.R.drawable.ic_media_play)
            contentDescription = "Play/Pause"
            setOnClickListener { togglePlayPause() }
        }
        cRow.addView(cArt)
        cRow.addView(cTitle)
        cRow.addView(cGap)
        cRow.addView(cWave)
        cRow.addView(cTimer)
        cRow.addView(cPlay)
        compactRow = cRow
        compactArt = cArt
        compactTitle = cTitle
        compactCameraGap = cGap
        compactWave = cWave
        compactTimer = cTimer
        compactPlayBtn = cPlay

        // 2. Expanded Dynamic Island Card (Artwork + Title/Artist + Wave + Live Lyric + Progress + Love/Prev/Play/Next)
        val eCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(dp(326), ViewGroup.LayoutParams.WRAP_CONTENT)
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        val topHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val eArt = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46))
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(R.drawable.img_nocty_brand_icon)
            clipToOutline = true
            background = GradientDrawable().apply {
                cornerRadius = dpf(12f)
                setColor(Color.BLACK)
            }
            setOnClickListener { openNowPlayingSheet() }
        }
        val eTextCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
                marginEnd = dp(8)
            }
            setOnClickListener { openNowPlayingSheet() }
        }
        val eTitle = EmojiTextView(this).apply {
            text = "NOCTY"
            setTextColor(Color.WHITE)
            textSize = 14.5f
            setEmojiSize(dp(16), false)
            typeface = jakartaBold
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val eArtist = EmojiTextView(this).apply {
            text = "Liquid Glass"
            setTextColor(Color.argb(180, 255, 255, 255))
            textSize = 12f
            setEmojiSize(dp(13), false)
            typeface = interRegular
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        eTextCol.addView(eTitle)
        eTextCol.addView(eArtist)

        val eWave = NativeOverlayWaveView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(26), dp(20))
        }
        topHeader.addView(eArt)
        topHeader.addView(eTextCol)
        topHeader.addView(eWave)

        val eLyric = EmojiTextView(this).apply {
            text = ""
            setTextColor(Color.argb(225, 224, 236, 255))
            textSize = 11.5f
            setEmojiSize(dp(13), false)
            typeface = interRegular
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8)
            }
        }

        val progRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(10)
                bottomMargin = dp(8)
            }
        }
        val eElapsed = EmojiTextView(this).apply {
            text = "0:00"
            setTextColor(Color.argb(175, 255, 255, 255))
            textSize = 10.5f
            typeface = monoMedium
            fontFeatureSettings = "tnum"
        }
        val eProg = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            progress = 0
            layoutParams = LinearLayout.LayoutParams(0, dp(4), 1f).apply {
                marginStart = dp(8)
                marginEnd = dp(8)
            }
            progressDrawable = GradientDrawable().apply {
                cornerRadius = dpf(4f)
                setColor(Color.argb(60, 255, 255, 255))
            }
        }
        val eRem = EmojiTextView(this).apply {
            text = "-0:00"
            setTextColor(Color.argb(175, 255, 255, 255))
            textSize = 10.5f
            typeface = monoMedium
            fontFeatureSettings = "tnum"
        }
        progRow.addView(eElapsed)
        progRow.addView(eProg)
        progRow.addView(eRem)

        val ctrlRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val loveBtn = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(38))
            setBackgroundColor(Color.TRANSPARENT)
            setImageResource(R.drawable.ic_notif_heart_outline)
            contentDescription = "Favorite"
            setOnClickListener { NoctyOverlayStateBridge.requestToggleFavorite() }
        }
        val transportSpacerLeft = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }
        val prevBtn = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(38))
            setBackgroundColor(Color.TRANSPARENT)
            setColorFilter(Color.WHITE)
            setImageResource(android.R.drawable.ic_media_rew)
            contentDescription = "Previous"
            setOnClickListener { runCatching { mediaController?.seekToPreviousMediaItem() } }
        }
        val playBtn = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(40)).apply {
                marginStart = dp(8)
                marginEnd = dp(8)
            }
            setBackgroundColor(Color.TRANSPARENT)
            setColorFilter(Color.WHITE)
            setImageResource(android.R.drawable.ic_media_pause)
            contentDescription = "Play/Pause"
            setOnClickListener { togglePlayPause() }
        }
        val nextBtn = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(38))
            setBackgroundColor(Color.TRANSPARENT)
            setColorFilter(Color.WHITE)
            setImageResource(android.R.drawable.ic_media_ff)
            contentDescription = "Next"
            setOnClickListener { runCatching { mediaController?.seekToNextMediaItem() } }
        }
        val transportSpacerRight = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }
        val openBtn = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(38))
            setBackgroundColor(Color.TRANSPARENT)
            setColorFilter(Color.argb(200, 255, 255, 255))
            setImageResource(R.drawable.ic_nocty_notif)
            contentDescription = "Open Now Playing"
            setOnClickListener { openNowPlayingSheet() }
        }
        ctrlRow.addView(loveBtn)
        ctrlRow.addView(transportSpacerLeft)
        ctrlRow.addView(prevBtn)
        ctrlRow.addView(playBtn)
        ctrlRow.addView(nextBtn)
        ctrlRow.addView(transportSpacerRight)
        ctrlRow.addView(openBtn)

        eCol.addView(topHeader)
        eCol.addView(eLyric)
        eCol.addView(progRow)
        eCol.addView(ctrlRow)

        expandedCol = eCol
        expArt = eArt
        expTitle = eTitle
        expArtist = eArtist
        expWave = eWave
        expLyric = eLyric
        expElapsed = eElapsed
        expProgress = eProg
        expRemaining = eRem
        expLoveBtn = loveBtn
        expPlayBtn = playBtn

        // 3. Incoming Notification Banner Row (auto-reverts after 3.5s)
        val nRow = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(dp(300), ViewGroup.LayoutParams.WRAP_CONTENT)
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }
        val nSender = EmojiTextView(this).apply {
            text = "NOCTY"
            setTextColor(Color.rgb(110, 231, 183))
            textSize = 12f
            setEmojiSize(dp(14), false)
            typeface = jakartaBold
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val nMsg = EmojiTextView(this).apply {
            text = ""
            setTextColor(Color.WHITE)
            textSize = 13f
            setEmojiSize(dp(15), false)
            typeface = interRegular
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        nRow.addView(nSender)
        nRow.addView(nMsg)
        notifRow = nRow
        notifSender = nSender
        notifMessage = nMsg

        root.addView(cRow)
        root.addView(eCol)
        root.addView(nRow)

        // Touch gestures: Outside tap (collapse), Single tap (expand/collapse), Double-tap (open NowPlayingSheet), Drag (reposition)
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        root.setOnTouchListener { _, event ->
            val p = layoutParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_OUTSIDE -> {
                    if (isExpanded) {
                        isExpanded = false
                        renderCurrentState()
                        return@setOnTouchListener true
                    }
                    false
                }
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
                        userDraggedPosition = true
                        p.x = initialX + dx
                        p.y = (initialY + dy).coerceAtLeast(dp(4))
                        runCatching { windowManager?.updateViewLayout(root, p) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapUpTimeMs <= 270L) {
                            pendingSingleTapRunnable?.let { mainHandler.removeCallbacks(it) }
                            pendingSingleTapRunnable = null
                            lastTapUpTimeMs = 0L
                            openNowPlayingSheet()
                        } else {
                            lastTapUpTimeMs = now
                            val singleTap = Runnable {
                                if (NoctyOverlayStateBridge.incomingNotification.value != null) {
                                    NoctyOverlayStateBridge.clearIncomingNotification()
                                } else {
                                    isExpanded = !isExpanded
                                }
                                renderCurrentState()
                            }
                            pendingSingleTapRunnable = singleTap
                            mainHandler.postDelayed(singleTap, 260L)
                        }
                    }
                    true
                }
                else -> false
            }
        }

        rootFrame = root
        runCatching {
            wm.addView(root, params)
        }.onFailure {
            rootFrame = null
            stopSelf()
        }
    }

    private fun togglePlayPause() {
        runCatching {
            val ctrl = mediaController ?: return@runCatching
            if (ctrl.isPlaying) ctrl.pause() else ctrl.play()
        }
    }

    private fun openNowPlayingSheet() {
        runCatching {
            isExpanded = false
            renderCurrentState()
            val launch = Intent(this, MainActivity::class.java).apply {
                putExtra(NoctyPlaybackService.EXTRA_OPEN_NOW_PLAYING, true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            startActivity(launch)
        }
    }

    private fun observeSnapshot() {
        collectJob?.cancel()
        collectJob = scope.launch {
            combine(
                NoctyOverlayStateBridge.snapshot,
                NoctyOverlayStateBridge.islandConfig,
                NoctyOverlayStateBridge.incomingNotification
            ) { snap, cfg, notif ->
                Triple(snap, cfg, notif)
            }.collect { (snap, cfg, notif) ->
                renderState(snap, cfg, notif)
            }
        }
    }

    private fun renderCurrentState() {
        renderState(
            NoctyOverlayStateBridge.snapshot.value,
            NoctyOverlayStateBridge.islandConfig.value,
            NoctyOverlayStateBridge.incomingNotification.value
        )
    }

    private fun scheduleNotificationAutoRevert(notif: NoctyIncomingNotification?) {
        if (notif == null) {
            autoRevertNotifRunnable?.let { mainHandler.removeCallbacks(it) }
            autoRevertNotifRunnable = null
            lastNotifId = null
            return
        }
        if (notif.id != lastNotifId) {
            lastNotifId = notif.id
            autoRevertNotifRunnable?.let { mainHandler.removeCallbacks(it) }
            val delayMs = NoctyOverlayStateBridge.islandConfig.value.notifDurationMs
            if (delayMs != null) {
                val revertRunnable = Runnable {
                    NoctyOverlayStateBridge.clearIncomingNotification(notif.id)
                }
                autoRevertNotifRunnable = revertRunnable
                mainHandler.postDelayed(revertRunnable, delayMs)
            } else {
                autoRevertNotifRunnable = null
            }
        }
    }

    private fun renderState(
        snap: NoctyOverlaySnapshot,
        cfg: NoctyIslandConfig,
        notif: NoctyIncomingNotification?
    ) {
        val root = rootFrame ?: return
        val track = snap.track
        scheduleNotificationAutoRevert(notif)

        if (!cfg.enabled || (track == null && notif == null)) {
            root.visibility = View.GONE
            updateWindowLayoutFlags(expandedOrNotif = false, offsetX = cfg.offsetX)
            return
        }
        root.visibility = View.VISIBLE
        if (lastAppliedOffsetX != cfg.offsetX && userDraggedPosition) {
            userDraggedPosition = false
        }
        updateWindowLayoutFlags(expandedOrNotif = isExpanded || notif != null, offsetX = cfg.offsetX)
        applySurfaceStyle(root, cfg.material, expanded = isExpanded || notif != null)

        runCatching {
            TransitionManager.beginDelayedTransition(root, AutoTransition().setDuration(200L))
        }

        if (notif != null) {
            compactRow?.visibility = View.GONE
            expandedCol?.visibility = View.GONE
            notifRow?.visibility = View.VISIBLE
            notifSender?.text = notif.sender
            notifMessage?.text = notif.message
            return
        }

        notifRow?.visibility = View.GONE
        if (track == null) return

        val playIcon = if (snap.isPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }

        if (isExpanded) {
            compactRow?.visibility = View.GONE
            expandedCol?.visibility = View.VISIBLE
            expTitle?.text = track.title
            expArtist?.text = track.artist
            expWave?.setPlaying(snap.isPlaying)
            val lyric = snap.currentLyricLine?.trim()
            if (!lyric.isNullOrBlank()) {
                expLyric?.text = lyric
                expLyric?.visibility = View.VISIBLE
            } else {
                expLyric?.visibility = View.GONE
            }
            val safeDur = snap.durationMs.coerceAtLeast(1_000L)
            val rem = (safeDur - snap.positionMs).coerceAtLeast(0L)
            expElapsed?.text = formatDurationMs(snap.positionMs)
            expRemaining?.text = "-${formatDurationMs(rem)}"
            expProgress?.progress = ((snap.positionMs * 1000L) / safeDur).toInt().coerceIn(0, 1000)
            expPlayBtn?.setImageResource(playIcon)
            expLoveBtn?.setImageResource(
                if (snap.isFavorite) R.drawable.ic_notif_heart_filled else R.drawable.ic_notif_heart_outline
            )
            expLoveBtn?.setColorFilter(
                if (snap.isFavorite) Color.rgb(255, 92, 141) else Color.WHITE
            )
        } else {
            expandedCol?.visibility = View.GONE
            compactRow?.visibility = View.VISIBLE
            compactTitle?.text = track.title
            compactWave?.setPlaying(snap.isPlaying)
            compactTimer?.text = formatDurationMs(snap.positionMs)
            compactPlayBtn?.setImageResource(playIcon)
        }

        val cover = track.coverUrl
        if (!cover.isNullOrBlank() && cover != lastLoadedCoverUrl) {
            lastLoadedCoverUrl = cover
            scope.launch(Dispatchers.IO) {
                val req = ImageRequest.Builder(this@NoctyFloatingIslandService)
                    .data(cover)
                    .allowHardware(false)
                    .size(120)
                    .build()
                val bmp = runCatching { imageLoader.execute(req).image?.toBitmap() }.getOrNull()
                if (bmp != null) {
                    launch(Dispatchers.Main) {
                        compactArt?.setImageBitmap(bmp)
                        expArt?.setImageBitmap(bmp)
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        pendingSingleTapRunnable?.let { mainHandler.removeCallbacks(it) }
        autoRevertNotifRunnable?.let { mainHandler.removeCallbacks(it) }
        collectJob?.cancel()
        runCatching {
            rootFrame?.let { windowManager?.removeViewImmediate(it) }
        }
        rootFrame = null
        controllerFuture?.let { runCatching { MediaController.releaseFuture(it) } }
        scope.cancel()
        super.onDestroy()
    }

    private class NativeOverlayWaveView(context: Context) : View(context) {
        private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(165, 216, 255)
        }
        private var playing = false
        private var phase = 0f
        private val animator = object : Runnable {
            override fun run() {
                if (!playing) return
                phase += 0.28f
                invalidate()
                postDelayed(this, 60L)
            }
        }

        fun setPlaying(active: Boolean) {
            if (playing == active) return
            playing = active
            removeCallbacks(animator)
            if (active) post(animator) else invalidate()
        }

        override fun onDetachedFromWindow() {
            removeCallbacks(animator)
            super.onDetachedFromWindow()
        }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return
            val count = 4
            val gap = w / (count * 2f)
            val bw = gap.coerceAtLeast(3f)
            for (i in 0 until count) {
                val factor = if (playing) {
                    (0.32f + 0.68f * abs(sin(phase + i * 0.95f))).coerceIn(0.24f, 1f)
                } else {
                    0.26f
                }
                val bh = h * factor
                val x = i * (bw + gap) + gap * 0.35f
                val top = (h - bh) / 2f
                canvas.drawRoundRect(x, top, x + bw, top + bh, bw / 2f, bw / 2f, barPaint)
            }
        }
    }
}
