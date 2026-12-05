package com.example.player

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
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
import com.example.ui.components.formatDurationMs
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

object NoctyAccessibilityHelper {
    fun isServiceEnabled(context: Context): Boolean {
        return runCatching {
            val expected = ComponentName(context, NoctyAccessibilityIslandService::class.java).flattenToString()
            val shortExpected = "${context.packageName}/${NoctyAccessibilityIslandService::class.java.name}"
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ).orEmpty()
            enabled.split(':').any {
                it.equals(expected, ignoreCase = true) || it.equals(shortExpected, ignoreCase = true)
            }
        }.getOrDefault(false)
    }
}

/**
 * AccessibilityService-powered Dynamic Island (`TYPE_ACCESSIBILITY_OVERLAY`).
 * - Supports Model A (Floating Capsule around punch-hole) & Model B (Concave Notch seamlessly
 *   merged with top bezel via inverted liquid ear curves).
 * - Supports OLED Black & Liquid Glass translucent styles.
 * - Morphs incoming system/chat notifications smoothly at the top of the screen before returning
 *   to the active music state.
 * - Supports Tap (expand/collapse), Horizontal Swipe (prev/next), and Swipe-Up (collapse).
 */
class NoctyAccessibilityIslandService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var rootContainer: IslandSurfaceView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var compactRow: LinearLayout? = null
    private var expandedCol: LinearLayout? = null
    private var notifRow: LinearLayout? = null

    // Compact views
    private var compactArt: ImageView? = null
    private var compactDot: View? = null
    private var compactTimer: TextView? = null
    private var compactWave: NativeEqualizerView? = null

    // Expanded views
    private var expArt: ImageView? = null
    private var expTitle: TextView? = null
    private var expArtist: TextView? = null
    private var expWave: NativeEqualizerView? = null
    private var expElapsed: TextView? = null
    private var expProgress: ProgressBar? = null
    private var expRemaining: TextView? = null
    private var expPlayBtn: ImageButton? = null

    // Notification morph views
    private var notifSender: TextView? = null
    private var notifMessage: TextView? = null

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var collectJob: Job? = null
    private var notifClearJob: Job? = null
    private var isExpanded = false
    private var lastCoverUrl: String? = null
    private val imageLoader by lazy { ImageLoader.Builder(this).build() }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun dpf(value: Float): Float = value * resources.displayMetrics.density

    override fun onServiceConnected() {
        super.onServiceConnected()
        connectMediaController()
        createOverlayView()
        observeState()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED) return
        val pkg = event.packageName?.toString().orEmpty()
        if (pkg == packageName || pkg == "android" || pkg == "com.android.systemui") return
        val cfg = NoctyOverlayStateBridge.islandConfig.value
        if (!cfg.enabled) return

        runCatching {
            val parcel = event.parcelableData as? Notification
            val extras = parcel?.extras
            val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                ?.takeIf { it.isNotBlank() }
                ?: event.text.firstOrNull()?.toString()
                ?: pkg.substringAfterLast('.')
            val body = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                ?.takeIf { it.isNotBlank() }
                ?: event.text.drop(1).joinToString(" ").takeIf { it.isNotBlank() }
                ?: "Notifikasi baru"

            NoctyOverlayStateBridge.pushIncomingNotification(title, body)
            scheduleNotifAutoDismiss()
        }
    }

    override fun onInterrupt() = Unit

    private fun scheduleNotifAutoDismiss() {
        notifClearJob?.cancel()
        val activeId = NoctyOverlayStateBridge.incomingNotification.value?.id
        notifClearJob = scope.launch {
            delay(4_500L)
            NoctyOverlayStateBridge.clearIncomingNotification(activeId)
        }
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

    @SuppressLint("ClickableViewAccessibility")
    private fun createOverlayView() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        windowManager = wm

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(10)
        }
        layoutParams = params

        val root = IslandSurfaceView(this).apply {
            elevation = dpf(14f)
            visibility = View.GONE
        }

        // 1. Compact Active Mini-Pill / Idle Notch Row
        val cRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(7), dp(12), dp(7))
        }
        val cArt = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(24), dp(24))
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(R.drawable.img_nocty_brand_icon)
            clipToOutline = true
            background = GradientDrawable().apply {
                cornerRadius = dpf(7f)
                setColor(Color.BLACK)
            }
        }
        val cDot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(6), dp(6)).apply {
                marginStart = dp(8)
                marginEnd = dp(6)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(52, 211, 153))
            }
        }
        val cTimer = TextView(this).apply {
            text = "0:00"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dp(10)
            }
        }
        val cWave = NativeEqualizerView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(26), dp(16))
        }
        cRow.addView(cArt)
        cRow.addView(cDot)
        cRow.addView(cTimer)
        cRow.addView(cWave)
        compactArt = cArt
        compactDot = cDot
        compactTimer = cTimer
        compactWave = cWave
        compactRow = cRow

        // 2. Expanded Card Layout
        val eCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(dp(336), ViewGroup.LayoutParams.WRAP_CONTENT)
            setPadding(dp(18), dp(16), dp(18), dp(14))
        }
        val topHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val eArt = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(R.drawable.img_nocty_brand_icon)
            clipToOutline = true
            background = GradientDrawable().apply {
                cornerRadius = dpf(12f)
                setColor(Color.BLACK)
            }
            setOnClickListener { openMainApp() }
        }
        val eTextCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
                marginEnd = dp(8)
            }
            setOnClickListener { openMainApp() }
        }
        val eTitle = TextView(this).apply {
            text = "NOCTY"
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val eArtist = TextView(this).apply {
            text = "Liquid Glass"
            setTextColor(Color.argb(175, 255, 255, 255))
            textSize = 12.5f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        eTextCol.addView(eTitle)
        eTextCol.addView(eArtist)

        val eWave = NativeEqualizerView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(20))
        }
        topHeader.addView(eArt)
        topHeader.addView(eTextCol)
        topHeader.addView(eWave)

        val progRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
                bottomMargin = dp(10)
            }
        }
        val eElapsed = TextView(this).apply {
            text = "0:00"
            setTextColor(Color.argb(170, 255, 255, 255))
            textSize = 11f
        }
        val eProg = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            progress = 0
            layoutParams = LinearLayout.LayoutParams(0, dp(4), 1f).apply {
                marginStart = dp(10)
                marginEnd = dp(10)
            }
            progressDrawable = GradientDrawable().apply {
                cornerRadius = dpf(4f)
                setColor(Color.argb(50, 255, 255, 255))
            }
        }
        val eRem = TextView(this).apply {
            text = "-0:00"
            setTextColor(Color.argb(170, 255, 255, 255))
            textSize = 11f
        }
        progRow.addView(eElapsed)
        progRow.addView(eProg)
        progRow.addView(eRem)

        val ctrlRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val prevBtn = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(40))
            setBackgroundColor(Color.TRANSPARENT)
            setColorFilter(Color.WHITE)
            setImageResource(android.R.drawable.ic_media_rew)
            setOnClickListener { runCatching { mediaController?.seekToPreviousMediaItem() } }
        }
        val playBtn = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(52), dp(42)).apply {
                marginStart = dp(14)
                marginEnd = dp(14)
            }
            setBackgroundColor(Color.TRANSPARENT)
            setColorFilter(Color.WHITE)
            setImageResource(android.R.drawable.ic_media_pause)
            setOnClickListener {
                runCatching {
                    val ctrl = mediaController ?: return@runCatching
                    if (ctrl.isPlaying) ctrl.pause() else ctrl.play()
                }
            }
        }
        val nextBtn = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(40))
            setBackgroundColor(Color.TRANSPARENT)
            setColorFilter(Color.WHITE)
            setImageResource(android.R.drawable.ic_media_ff)
            setOnClickListener { runCatching { mediaController?.seekToNextMediaItem() } }
        }
        ctrlRow.addView(prevBtn)
        ctrlRow.addView(playBtn)
        ctrlRow.addView(nextBtn)

        eCol.addView(topHeader)
        eCol.addView(progRow)
        eCol.addView(ctrlRow)

        expArt = eArt
        expTitle = eTitle
        expArtist = eArtist
        expWave = eWave
        expElapsed = eElapsed
        expProgress = eProg
        expRemaining = eRem
        expPlayBtn = playBtn
        expandedCol = eCol

        // 3. Incoming Notification Morph Banner Row
        val nRow = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(dp(310), ViewGroup.LayoutParams.WRAP_CONTENT)
            setPadding(dp(18), dp(10), dp(18), dp(10))
        }
        val nSender = TextView(this).apply {
            text = "NOCTY"
            setTextColor(Color.rgb(110, 231, 183))
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val nMsg = TextView(this).apply {
            text = ""
            setTextColor(Color.WHITE)
            textSize = 13f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        nRow.addView(nSender)
        nRow.addView(nMsg)
        notifSender = nSender
        notifMessage = nMsg
        notifRow = nRow

        root.addView(cRow)
        root.addView(eCol)
        root.addView(nRow)

        // Touch gesture handler: Tap (toggle expand), Horizontal swipe (prev/next), Swipe up (collapse)
        var downX = 0f
        var downY = 0f
        root.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    when {
                        abs(dx) > dp(48) && abs(dx) > abs(dy) -> {
                            runCatching {
                                if (dx > 0) mediaController?.seekToPreviousMediaItem()
                                else mediaController?.seekToNextMediaItem()
                            }
                        }
                        dy < -dp(36) && isExpanded -> {
                            isExpanded = false
                            renderCurrentState()
                        }
                        dy > dp(36) && !isExpanded -> {
                            isExpanded = true
                            renderCurrentState()
                        }
                        abs(dx) < dp(16) && abs(dy) < dp(16) -> {
                            if (NoctyOverlayStateBridge.incomingNotification.value != null) {
                                NoctyOverlayStateBridge.clearIncomingNotification()
                            } else {
                                isExpanded = !isExpanded
                            }
                            renderCurrentState()
                        }
                    }
                    true
                }
                else -> false
            }
        }

        rootContainer = root
        runCatching { wm.addView(root, params) }.onFailure {
            rootContainer = null
        }
    }

    private fun openMainApp() {
        runCatching {
            isExpanded = false
            renderCurrentState()
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
            )
        }
    }

    private fun observeState() {
        collectJob?.cancel()
        collectJob = scope.launch {
            combine(
                NoctyOverlayStateBridge.snapshot,
                NoctyOverlayStateBridge.islandConfig,
                NoctyOverlayStateBridge.incomingNotification
            ) { snap, cfg, notif ->
                Triple(snap, cfg, notif)
            }.collect { (snap, cfg, notif) ->
                if (notif != null) {
                    scheduleNotifAutoDismiss()
                }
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

    private fun renderState(
        snap: NoctyOverlaySnapshot,
        cfg: NoctyIslandConfig,
        notif: NoctyIncomingNotification?
    ) {
        val root = rootContainer ?: return
        val track = snap.track
        if (!cfg.enabled || (track == null && notif == null)) {
            root.visibility = View.GONE
            return
        }
        root.visibility = View.VISIBLE

        // Apply Model (Capsule vs Concave Notch), Material (OLED vs Glass), and X Calibration
        root.setAppearance(
            model = cfg.model,
            material = cfg.material,
            expanded = isExpanded || notif != null
        )

        layoutParams?.let { lp ->
            val targetY = if (cfg.model == DynamicIslandModel.CONCAVE_NOTCH) 0 else dp(10)
            val targetX = dp(cfg.offsetX)
            if (lp.y != targetY || lp.x != targetX) {
                lp.y = targetY
                lp.x = targetX
                runCatching { windowManager?.updateViewLayout(root, lp) }
            }
        }

        runCatching {
            TransitionManager.beginDelayedTransition(root, AutoTransition().setDuration(220L))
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

        val notchPad = if (cfg.model == DynamicIslandModel.CONCAVE_NOTCH) dp(22) else dp(12)
        compactRow?.setPadding(notchPad, dp(7), notchPad, dp(7))

        if (isExpanded) {
            compactRow?.visibility = View.GONE
            expandedCol?.visibility = View.VISIBLE
            expTitle?.text = track.title
            expArtist?.text = track.artist
            expWave?.setPlaying(snap.isPlaying)
            val safeDur = snap.durationMs.coerceAtLeast(1_000L)
            val rem = (safeDur - snap.positionMs).coerceAtLeast(0L)
            expElapsed?.text = formatDurationMs(snap.positionMs)
            expRemaining?.text = "-${formatDurationMs(rem)}"
            expProgress?.progress = ((snap.positionMs * 1000L) / safeDur).toInt().coerceIn(0, 1000)
            expPlayBtn?.setImageResource(
                if (snap.isPlaying) android.R.drawable.ic_media_pause
                else android.R.drawable.ic_media_play
            )
        } else {
            expandedCol?.visibility = View.GONE
            compactRow?.visibility = View.VISIBLE
            compactDot?.visibility = if (snap.isPlaying) View.VISIBLE else View.GONE
            compactTimer?.text = if (snap.isPlaying) formatDurationMs(snap.positionMs) else track.title.take(12)
            compactWave?.setPlaying(snap.isPlaying)
        }

        val cover = track.coverUrl
        if (!cover.isNullOrBlank() && cover != lastCoverUrl) {
            lastCoverUrl = cover
            scope.launch(Dispatchers.IO) {
                val req = ImageRequest.Builder(this@NoctyAccessibilityIslandService)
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
        collectJob?.cancel()
        notifClearJob?.cancel()
        runCatching {
            rootContainer?.let { windowManager?.removeViewImmediate(it) }
        }
        rootContainer = null
        controllerFuture?.let { runCatching { MediaController.releaseFuture(it) } }
        scope.cancel()
        super.onDestroy()
    }

    /**
     * Custom View rendering either Model A (Continuous Capsule) or Model B (Concave Notch with
     * liquid ear curves merging into the top bezel) in OLED Black or Liquid Glass translucent mode.
     */
    private class IslandSurfaceView(context: Context) : FrameLayout(context) {
        private var model = DynamicIslandModel.CAPSULE
        private var material = DynamicIslandMaterial.OLED_BLACK
        private var expanded = false
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = context.resources.displayMetrics.density * 1f
        }
        private val path = Path()

        init {
            setWillNotDraw(false)
        }

        fun setAppearance(
            model: DynamicIslandModel,
            material: DynamicIslandMaterial,
            expanded: Boolean
        ) {
            if (this.model != model || this.material != material || this.expanded != expanded) {
                this.model = model
                this.material = material
                this.expanded = expanded
                invalidate()
            }
        }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return
            val d = resources.displayMetrics.density

            fillPaint.shader = if (material == DynamicIslandMaterial.LIQUID_GLASS_BLUR) {
                LinearGradient(
                    0f, 0f, 0f, h,
                    Color.argb(232, 34, 35, 42),
                    Color.argb(226, 16, 16, 20),
                    Shader.TileMode.CLAMP
                )
            } else {
                null
            }
            if (material == DynamicIslandMaterial.OLED_BLACK) {
                fillPaint.color = Color.BLACK
            }
            strokePaint.color = if (material == DynamicIslandMaterial.LIQUID_GLASS_BLUR) {
                Color.argb(72, 255, 255, 255)
            } else {
                Color.argb(46, 255, 255, 255)
            }

            path.reset()
            if (model == DynamicIslandModel.CONCAVE_NOTCH) {
                val ear = (16f * d).coerceAtMost(w * 0.14f)
                val br = (if (expanded) 30f else 22f) * d
                path.moveTo(0f, 0f)
                path.quadTo(ear, 0f, ear, ear.coerceAtMost(h * 0.45f))
                path.lineTo(ear, (h - br).coerceAtLeast(ear))
                path.quadTo(ear, h, ear + br, h)
                path.lineTo((w - ear - br).coerceAtLeast(ear + br), h)
                path.quadTo(w - ear, h, w - ear, (h - br).coerceAtLeast(ear))
                path.lineTo(w - ear, ear.coerceAtMost(h * 0.45f))
                path.quadTo(w - ear, 0f, w, 0f)
                path.close()
                canvas.drawPath(path, fillPaint)
            } else {
                val radius = if (expanded) 34f * d else h / 2f
                path.addRoundRect(0f, 0f, w, h, radius, radius, Path.Direction.CW)
                canvas.drawPath(path, fillPaint)
                canvas.drawPath(path, strokePaint)
            }
            super.onDraw(canvas)
        }
    }

    private class NativeEqualizerView(context: Context) : View(context) {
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
