package com.example.player

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import coil3.compose.AsyncImage
import com.example.MainActivity
import com.example.data.model.DynamicIslandMaterial
import com.example.data.model.DynamicIslandModel
import com.example.ui.components.LiveMiniWaveformBars
import com.example.ui.components.NoctyCoverArt
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Ultra-premium Liquid Glass System Dynamic Island overlay ([WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY]).
 * - Dynamically measures [WindowInsets.Type.statusBars] & [WindowInsets.Type.displayCutout] safe top offset.
 * - Supports short-tap spring expansion, outside-touch auto-collapse via [WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH],
 *   and long-press free X/Y finger dragging persisted in [SharedPreferences] + [NoctyOverlayStateBridge].
 */
class NoctyDynamicIslandOverlayService :
    Service(),
    LifecycleOwner,
    SavedStateRegistryOwner,
    ViewModelStoreOwner {

    companion object {
        private const val PREFS_NAME = "nocty_dynamic_island_prefs"
        private const val KEY_OFFSET_X_DP = "island_offset_x_dp"
        private const val KEY_OFFSET_Y_DP = "island_offset_y_dp"
    }

    private class OverlayHostContainer(
        context: Context,
        private val onOutsideTouch: () -> Unit
    ) : FrameLayout(context) {
        override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
            if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                onOutsideTouch()
            }
            return super.dispatchTouchEvent(ev)
        }
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var windowManager: WindowManager? = null
    private var hostContainer: OverlayHostContainer? = null
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var prefs: SharedPreferences? = null

    private var dragActive: Boolean = false
    private var outsideCollapseHandler: (() -> Unit)? = null

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = store

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        if (!Settings.canDrawOverlays(this) || NoctyOverlayStateBridge.appInForeground.value) {
            stopSelf()
            return
        }

        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        val wm = windowManager ?: run {
            stopSelf()
            return
        }
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)

        val bridgeCfg = NoctyOverlayStateBridge.islandConfig.value
        val hasSavedCustomPos = prefs?.contains(KEY_OFFSET_X_DP) == true || prefs?.contains(KEY_OFFSET_Y_DP) == true
        val savedX = prefs?.getInt(KEY_OFFSET_X_DP, bridgeCfg.offsetX) ?: bridgeCfg.offsetX
        val savedY = prefs?.getInt(KEY_OFFSET_Y_DP, bridgeCfg.offsetY) ?: bridgeCfg.offsetY
        if (hasSavedCustomPos && bridgeCfg.offsetX == 0 && bridgeCfg.offsetY == Int.MIN_VALUE) {
            NoctyOverlayStateBridge.notifyOverlayOffsetDragged(savedX, savedY)
        }
        var lastConfigX = NoctyOverlayStateBridge.islandConfig.value.offsetX
        var lastConfigY = NoctyOverlayStateBridge.islandConfig.value.offsetY
        var lastConfigScale = bridgeCfg.scale.coerceIn(0.82f, 1.22f)

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        // Tight capsule-sized window bounds via WRAP_CONTENT so compact mode never blocks touches over underlying apps
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            baseOverlayFlags(watchOutside = false),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = clampXOffsetPx(dpToPx(savedX))
            y = resolveEffectiveWindowYPx(savedY)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        layoutParams = params

        val host = OverlayHostContainer(this) {
            outsideCollapseHandler?.invoke()
        }.apply {
            clipChildren = false
            clipToPadding = false
            setViewTreeLifecycleOwner(this@NoctyDynamicIslandOverlayService)
            setViewTreeSavedStateRegistryOwner(this@NoctyDynamicIslandOverlayService)
            setViewTreeViewModelStoreOwner(this@NoctyDynamicIslandOverlayService)
        }

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(this@NoctyDynamicIslandOverlayService)
            setViewTreeSavedStateRegistryOwner(this@NoctyDynamicIslandOverlayService)
            setViewTreeViewModelStoreOwner(this@NoctyDynamicIslandOverlayService)
            setContent {
                NoctyTheme {
                    SystemDynamicIslandOverlayContent(
                        onRegisterOutsideCollapse = { collapseFn ->
                            outsideCollapseHandler = collapseFn
                        },
                        onWatchOutsideChanged = { watchOutside ->
                            updateOverlayWatchOutsideFlag(watchOutside)
                        },
                        onDragStart = {
                            dragActive = true
                        },
                        onDragDeltaPx = { dx, dy ->
                            applyLiveDragDelta(dx, dy)
                        },
                        onDragFinish = {
                            dragActive = false
                            persistCurrentWindowOffsets()
                        },
                        onOpenApp = { openMainApp() },
                        onPrevious = { NoctyPlayerManager.instanceOrNull()?.skipPrevious() },
                        onTogglePlayPause = { NoctyPlayerManager.instanceOrNull()?.togglePlayPause() },
                        onNext = { NoctyPlayerManager.instanceOrNull()?.skipNext() },
                        onToggleFavorite = { NoctyOverlayStateBridge.requestToggleFavorite() }
                    )
                }
            }
        }

        host.addView(
            composeView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )

        hostContainer = host
        overlayView = composeView

        runCatching {
            wm.addView(host, params)
        }.onFailure {
            hostContainer = null
            overlayView = null
            stopSelf()
            return
        }

        serviceScope.launch {
            combine(
                NoctyOverlayStateBridge.islandConfig,
                NoctyOverlayStateBridge.appInForeground,
                NoctyOverlayStateBridge.snapshot.map { it.isPlaying }.distinctUntilChanged(),
                NoctyOverlayStateBridge.incomingNotification.map { it != null }.distinctUntilChanged()
            ) { cfg, inForeground, isPlaying, hasNotif ->
                Triple(cfg, inForeground, isPlaying || hasNotif)
            }.collectLatest { (cfg, inForeground, shouldRenderMedia) ->
                if (!cfg.enabled ||
                    !Settings.canDrawOverlays(this@NoctyDynamicIslandOverlayService) ||
                    inForeground ||
                    !shouldRenderMedia
                ) {
                    hostContainer?.visibility = View.GONE
                    outsideCollapseHandler?.invoke()
                    stopSelf()
                    return@collectLatest
                }
                hostContainer?.visibility = View.VISIBLE
                val clampedScale = cfg.scale.coerceIn(0.82f, 1.22f)
                if (!dragActive && (cfg.offsetX != lastConfigX || cfg.offsetY != lastConfigY || clampedScale != lastConfigScale)) {
                    lastConfigX = cfg.offsetX
                    lastConfigY = cfg.offsetY
                    lastConfigScale = clampedScale
                    syncPrefsFromConfig(cfg)
                    updateOverlayPosition(cfg.offsetX, cfg.offsetY, clampedScale)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val snap = NoctyOverlayStateBridge.snapshot.value
        val hasNotif = NoctyOverlayStateBridge.incomingNotification.value != null
        if (!Settings.canDrawOverlays(this) ||
            !NoctyOverlayStateBridge.islandConfig.value.enabled ||
            NoctyOverlayStateBridge.appInForeground.value ||
            (!snap.isPlaying && !hasNotif)
        ) {
            hostContainer?.visibility = View.GONE
            stopSelf()
            return START_NOT_STICKY
        }
        hostContainer?.visibility = View.VISIBLE
        val cfg = NoctyOverlayStateBridge.islandConfig.value
        val xDp = prefs?.getInt(KEY_OFFSET_X_DP, cfg.offsetX) ?: cfg.offsetX
        val yDp = prefs?.getInt(KEY_OFFSET_Y_DP, cfg.offsetY) ?: cfg.offsetY
        updateOverlayPosition(xDp, yDp, cfg.scale)
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val cfg = NoctyOverlayStateBridge.islandConfig.value
        updateOverlayPosition(cfg.offsetX, cfg.offsetY, cfg.scale)
    }

    override fun onDestroy() {
        outsideCollapseHandler = null
        serviceScope.cancel()
        val host = hostContainer
        hostContainer = null
        overlayView = null
        if (host != null) {
            runCatching {
                if (host.isAttachedToWindow) {
                    windowManager?.removeViewImmediate(host)
                }
            }
        }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    private fun baseOverlayFlags(watchOutside: Boolean): Int {
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (watchOutside) {
            flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        }
        return flags
    }

    private fun updateOverlayWatchOutsideFlag(watchOutside: Boolean) {
        val wm = windowManager ?: return
        val host = hostContainer ?: return
        val params = layoutParams ?: return
        if (!host.isAttachedToWindow) return

        val desiredFlags = baseOverlayFlags(watchOutside)
        if (params.flags != desiredFlags) {
            params.flags = desiredFlags
            runCatching { wm.updateViewLayout(host, params) }
        }
    }

    private fun applyLiveDragDelta(dx: Float, dy: Float) {
        val wm = windowManager ?: return
        val host = hostContainer ?: return
        val params = layoutParams ?: return
        if (!host.isAttachedToWindow) return

        val nextX = clampXOffsetPx(params.x + dx.roundToInt())
        val nextY = clampYWindowPx(params.y + dy.roundToInt())
        if (params.x != nextX || params.y != nextY) {
            params.x = nextX
            params.y = nextY
            runCatching { wm.updateViewLayout(host, params) }
        }
    }

    private fun persistCurrentWindowOffsets() {
        val params = layoutParams ?: return
        val xDp = pxToDp(params.x)
        val yDp = pxToDp(params.y.coerceAtLeast(0))
        prefs?.edit()
            ?.putInt(KEY_OFFSET_X_DP, xDp)
            ?.putInt(KEY_OFFSET_Y_DP, yDp)
            ?.apply()
        NoctyOverlayStateBridge.notifyOverlayOffsetDragged(xDp, yDp)
    }

    private fun syncPrefsFromConfig(cfg: NoctyIslandConfig) {
        val editor = prefs?.edit() ?: return
        editor.putInt(KEY_OFFSET_X_DP, cfg.offsetX)
        if (cfg.offsetY == Int.MIN_VALUE) {
            editor.remove(KEY_OFFSET_Y_DP)
        } else {
            editor.putInt(KEY_OFFSET_Y_DP, cfg.offsetY)
        }
        editor.apply()
    }

    private fun updateOverlayPosition(
        offsetXDp: Int,
        offsetYDp: Int,
        @Suppress("UNUSED_PARAMETER") scale: Float = NoctyOverlayStateBridge.islandConfig.value.scale
    ) {
        val wm = windowManager ?: return
        val host = hostContainer ?: return
        val params = layoutParams ?: return
        if (!host.isAttachedToWindow) return

        val nextX = clampXOffsetPx(dpToPx(offsetXDp))
        val nextY = resolveEffectiveWindowYPx(offsetYDp)
        if (params.x != nextX || params.y != nextY ||
            params.width != WindowManager.LayoutParams.WRAP_CONTENT ||
            params.height != WindowManager.LayoutParams.WRAP_CONTENT
        ) {
            params.x = nextX
            params.y = nextY
            params.width = WindowManager.LayoutParams.WRAP_CONTENT
            params.height = WindowManager.LayoutParams.WRAP_CONTENT
            runCatching { wm.updateViewLayout(host, params) }
        }
    }

    private fun resolveEffectiveWindowYPx(offsetYDp: Int): Int {
        return if (offsetYDp != Int.MIN_VALUE) {
            clampYWindowPx(dpToPx(offsetYDp))
        } else {
            clampYWindowPx(computeSafeTopInsetPx())
        }
    }

    /**
     * Dynamically reads WindowInsets.statusBars and DisplayCutout safe top bounds so the pill
     * aligns crisply in the status bar zone without colliding awkwardly with system icons.
     */
    private fun computeSafeTopInsetPx(): Int {
        val fallbackStatusPx = getStatusBarHeightFallbackPx()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return runCatching {
                val wm = windowManager ?: return@runCatching fallbackStatusPx + dpToPx(4)
                val metrics = wm.currentWindowMetrics
                val statusInsets = metrics.windowInsets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.statusBars()
                )
                val cutoutTop = metrics.windowInsets.displayCutout?.safeInsetTop ?: 0
                val safeTop = maxOf(statusInsets.top, cutoutTop, fallbackStatusPx)
                safeTop + dpToPx(4)
            }.getOrDefault(fallbackStatusPx + dpToPx(4))
        }
        return fallbackStatusPx + dpToPx(4)
    }

    private fun clampXOffsetPx(candidateX: Int): Int {
        val screenWidthPx = getScreenDimensionsPx().first
        val maxAbsX = (screenWidthPx * 0.42f).roundToInt().coerceAtLeast(dpToPx(96))
        return candidateX.coerceIn(-maxAbsX, maxAbsX)
    }

    private fun clampYWindowPx(candidateWindowY: Int): Int {
        val screenHeightPx = getScreenDimensionsPx().second
        val maxY = (screenHeightPx - dpToPx(80)).coerceAtLeast(dpToPx(120))
        return candidateWindowY.coerceIn(0, maxY)
    }

    private fun getScreenDimensionsPx(): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager?.currentWindowMetrics?.bounds
            if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                return bounds.width() to bounds.height()
            }
        }
        return resources.displayMetrics.widthPixels to resources.displayMetrics.heightPixels
    }

    private fun getStatusBarHeightFallbackPx(): Int {
        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) resources.getDimensionPixelSize(resId) else dpToPx(24)
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).roundToInt()
    }

    private fun pxToDp(px: Int): Int {
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        return (px / density).roundToInt()
    }

    private fun openMainApp() {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { startActivity(launchIntent) }
    }
}

private data class IslandStableMediaState(
    val trackId: String? = null,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val coverUrl: String? = null,
    val isPlaying: Boolean = false,
    val isFavorite: Boolean = false,
    val lyricLine: String? = null
)

@Composable
private fun SystemDynamicIslandOverlayContent(
    onRegisterOutsideCollapse: ((() -> Unit) -> Unit),
    onWatchOutsideChanged: (Boolean) -> Unit,
    onDragStart: () -> Unit,
    onDragDeltaPx: (Float, Float) -> Unit,
    onDragFinish: () -> Unit,
    onOpenApp: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    // Isolate duration/position ticks away from the root overlay so compact pill & morphing never recompose per tick
    val mediaState by remember {
        NoctyOverlayStateBridge.snapshot
            .map { snap ->
                IslandStableMediaState(
                    trackId = snap.track?.id,
                    title = snap.track?.title.orEmpty(),
                    artist = snap.track?.artist.orEmpty(),
                    album = snap.track?.album.orEmpty(),
                    coverUrl = snap.track?.coverUrl,
                    isPlaying = snap.isPlaying,
                    isFavorite = snap.isFavorite,
                    lyricLine = snap.currentLyricLine
                )
            }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = IslandStableMediaState())
    val config by NoctyOverlayStateBridge.islandConfig.collectAsStateWithLifecycle()
    val incoming by NoctyOverlayStateBridge.incomingNotification.collectAsStateWithLifecycle()
    val appInForeground by NoctyOverlayStateBridge.appInForeground.collectAsStateWithLifecycle()
    val islandBackdrop = rememberLayerBackdrop()
    val haptics = LocalHapticFeedback.current

    var expanded by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var showElapsedRatio by remember { mutableStateOf(false) }

    val activeNotif = incoming
    LaunchedEffect(activeNotif?.id, config.notifDurationMs) {
        val notif = activeNotif ?: return@LaunchedEffect
        val autoHideMs = config.notifDurationMs ?: return@LaunchedEffect
        delay(autoHideMs)
        NoctyOverlayStateBridge.clearIncomingNotification(notif.id)
    }

    LaunchedEffect(appInForeground) {
        if (appInForeground && expanded) {
            expanded = false
        }
    }

    LaunchedEffect(Unit) {
        onRegisterOutsideCollapse {
            if (expanded) {
                expanded = false
            }
        }
    }

    val hasTrack = !mediaState.trackId.isNullOrBlank()
    if (appInForeground || ((!hasTrack || !mediaState.isPlaying) && activeNotif == null)) {
        return
    }

    val isGlass = config.material == DynamicIslandMaterial.LIQUID_GLASS_BLUR
    val baseGlassColor = if (isGlass) {
        Color(0xFF0C0D12).copy(alpha = 0.88f)
    } else {
        Color(0xFF0C0D12).copy(alpha = 0.92f)
    }

    val stage = when {
        activeNotif != null -> "notif"
        expanded -> "expanded"
        else -> "compact"
    }

    LaunchedEffect(stage) {
        onWatchOutsideChanged(stage != "compact")
    }

    val topBorderAlpha by animateColorAsState(
        targetValue = when {
            isDragging -> NoctyPalette.CyanPrism.copy(alpha = 0.72f)
            activeNotif != null -> NoctyPalette.CyanPrism.copy(alpha = 0.45f)
            else -> Color.White.copy(alpha = 0.15f)
        },
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "islandTopRim"
    )
    val bottomBorderAlpha by animateColorAsState(
        targetValue = if (isDragging) NoctyPalette.CyanPrism.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.06f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "islandBottomRim"
    )
    val rimBorderBrush = remember(topBorderAlpha, bottomBorderAlpha) {
        Brush.verticalGradient(listOf(topBorderAlpha, bottomBorderAlpha))
    }

    val blurModifier = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.graphicsLayer {
                renderEffect = AndroidRenderEffect
                    .createBlurEffect(28f, 28f, Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
            }
        } else {
            Modifier
        }
    }

    val uiScale = config.scale.coerceIn(0.82f, 1.22f)
    val compactShape = RoundedCornerShape(50)
    val expandedShape = RoundedCornerShape(28.dp)

    val dragGestureModifier = Modifier.pointerInput(Unit) {
        detectDragGesturesAfterLongPress(
            onDragStart = {
                isDragging = true
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onDragStart()
            },
            onDrag = { change, dragAmount ->
                change.consume()
                onDragDeltaPx(dragAmount.x, dragAmount.y)
            },
            onDragEnd = {
                isDragging = false
                onDragFinish()
            },
            onDragCancel = {
                isDragging = false
                onDragFinish()
            }
        )
    }

    // Wrap tightly around the currently visible state so compact pill has zero transparent outer touch hitbox
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .wrapContentSize(Alignment.TopCenter)
            .layerBackdrop(islandBackdrop)
            .testTag("system_dynamic_island_overlay")
    ) {
        AnimatedContent(
            targetState = stage,
            transitionSpec = {
                (fadeIn(tween(170)) + scaleIn(
                    initialScale = 0.88f,
                    transformOrigin = TransformOrigin(0.5f, 0f),
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                )) togetherWith (fadeOut(tween(110)) + scaleOut(
                    targetScale = 0.90f,
                    transformOrigin = TransformOrigin(0.5f, 0f),
                    animationSpec = tween(110)
                )) using SizeTransform(clip = false)
            },
            label = "systemIslandStageMorph"
        ) { activeStage ->
            when (activeStage) {
                "notif" -> {
                    val notif = activeNotif ?: return@AnimatedContent
                    IslandGlassCardSurface(
                        shape = expandedShape,
                        backdrop = islandBackdrop,
                        rimBorderBrush = rimBorderBrush,
                        coverUrl = mediaState.coverUrl,
                        isGlass = isGlass,
                        baseGlassColor = baseGlassColor,
                        blurModifier = blurModifier,
                        modifier = Modifier
                            .width((336f * uiScale).dp)
                            .then(dragGestureModifier)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    NoctyOverlayStateBridge.clearIncomingNotification(notif.id)
                                    onOpenApp()
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(NoctyPalette.CyanPrism.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = notif.sender,
                                    tint = NoctyPalette.CyanPrism,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = notif.sender,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = notif.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD2D4DC),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { NoctyOverlayStateBridge.clearIncomingNotification(notif.id) },
                                modifier = Modifier.testTag("system_island_dismiss_notif")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Tutup",
                                    tint = Color.White.copy(alpha = 0.78f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                "expanded" -> {
                    val subStatusText = mediaState.lyricLine?.takeIf { it.isNotBlank() }
                        ?: mediaState.album.takeIf { it.isNotBlank() }
                        ?: "NOCTY"

                    IslandGlassCardSurface(
                        shape = expandedShape,
                        backdrop = islandBackdrop,
                        rimBorderBrush = rimBorderBrush,
                        coverUrl = mediaState.coverUrl,
                        isGlass = isGlass,
                        baseGlassColor = baseGlassColor,
                        blurModifier = blurModifier,
                        modifier = Modifier
                            .width((336f * uiScale).dp)
                            .then(dragGestureModifier)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = (16f * uiScale).dp, vertical = (14f * uiScale).dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(onClick = onOpenApp)
                                ) {
                                    NoctyCoverArt(
                                        coverUrl = mediaState.coverUrl,
                                        contentDescription = mediaState.title,
                                        modifier = Modifier
                                            .size((46f * uiScale).dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(
                                                width = 0.6.dp,
                                                color = Color.White.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = mediaState.title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                                        )
                                        Text(
                                            text = mediaState.artist,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFFD2D4DC),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = subStatusText,
                                            fontSize = 10.sp,
                                            color = Color(0xFFA0A4B0),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                ExpandedTimeLabel(
                                    isExpanded = true,
                                    showElapsedRatio = showElapsedRatio,
                                    onToggle = { showElapsedRatio = !showElapsedRatio }
                                )
                            }

                            ExpandedProgressBar(isExpanded = true)

                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                LiveMiniWaveformBars(
                                    isPlaying = mediaState.isPlaying,
                                    barColor = Color.White.copy(alpha = 0.85f),
                                    idleColor = Color.White.copy(alpha = 0.35f),
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(start = 4.dp)
                                        .size(width = 18.dp, height = 14.dp)
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = onPrevious,
                                        modifier = Modifier.testTag("system_island_prev_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipPrevious,
                                            contentDescription = "Sebelumnya",
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = onTogglePlayPause,
                                        modifier = Modifier.testTag("system_island_play_pause_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (mediaState.isPlaying) "Jeda" else "Putar",
                                            tint = Color.White,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = onNext,
                                        modifier = Modifier.testTag("system_island_next_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipNext,
                                            contentDescription = "Berikutnya",
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = onToggleFavorite,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .testTag("system_island_fav_btn")
                                ) {
                                    Icon(
                                        imageVector = if (mediaState.isFavorite) {
                                            Icons.Rounded.Favorite
                                        } else {
                                            Icons.Rounded.FavoriteBorder
                                        },
                                        contentDescription = "Sukai lagu",
                                        tint = if (mediaState.isFavorite) Color(0xFFFF375F) else Color.White.copy(alpha = 0.80f),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    val isMinimalModel = config.model == DynamicIslandModel.COMPACT_MINIMAL
                    val fixedPillWidth = when (config.model) {
                        DynamicIslandModel.COMPACT_MINIMAL -> (78f * uiScale).dp
                        DynamicIslandModel.MINI_LYRICS -> (220f * uiScale).dp
                        else -> (214f * uiScale).dp
                    }
                    val compactText = when (config.model) {
                        DynamicIslandModel.MINI_LYRICS -> {
                            mediaState.lyricLine?.takeIf { it.isNotBlank() } ?: mediaState.title
                        }
                        else -> mediaState.title
                    }

                    IslandGlassCardSurface(
                        shape = compactShape,
                        backdrop = islandBackdrop,
                        rimBorderBrush = rimBorderBrush,
                        coverUrl = mediaState.coverUrl,
                        isGlass = isGlass,
                        baseGlassColor = baseGlassColor,
                        blurModifier = blurModifier,
                        modifier = Modifier
                            .width(fixedPillWidth)
                            .height((34f * uiScale).dp)
                            .then(dragGestureModifier)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((8f * uiScale).dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(compactShape)
                                .clickable { expanded = true }
                                .padding(horizontal = (11f * uiScale).dp, vertical = (5f * uiScale).dp)
                                .testTag("system_island_compact_pill")
                        ) {
                            NoctyCoverArt(
                                coverUrl = mediaState.coverUrl,
                                contentDescription = mediaState.title,
                                modifier = Modifier
                                    .size((22f * uiScale).dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 0.6.dp,
                                        color = Color.White.copy(alpha = 0.24f),
                                        shape = CircleShape
                                    )
                            )
                            if (!isMinimalModel) {
                                Text(
                                    text = compactText,
                                    fontSize = (12f * uiScale).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .basicMarquee(iterations = Int.MAX_VALUE)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                            LiveMiniWaveformBars(
                                isPlaying = mediaState.isPlaying,
                                barColor = Color.White.copy(alpha = 0.90f),
                                idleColor = Color.White.copy(alpha = 0.40f),
                                modifier = Modifier.size(
                                    width = (18f * uiScale).dp,
                                    height = (12f * uiScale).dp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IslandGlassCardSurface(
    shape: RoundedCornerShape,
    backdrop: LayerBackdrop,
    rimBorderBrush: Brush,
    coverUrl: String?,
    isGlass: Boolean,
    baseGlassColor: Color,
    blurModifier: Modifier,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(0.8.dp, rimBorderBrush),
        modifier = modifier
            .shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.45f)
            )
            .clip(shape)
            .then(
                if (isGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { shape },
                        effects = {
                            vibrancy()
                            blur(18f.dp.toPx())
                            lens(12f.dp.toPx(), 20f.dp.toPx(), chromaticAberration = true)
                        },
                        onDrawSurface = {
                            drawRect(baseGlassColor)
                        }
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Box {
            if (!coverUrl.isNullOrBlank() && isGlass) {
                AsyncImage(
                    model = coverUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.24f)
                        .then(blurModifier)
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(baseGlassColor)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (isGlass) 0.08f else 0.04f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.16f)
                            )
                        )
                    )
            )
            content()
        }
    }
}

@Composable
private fun ExpandedTimeLabel(
    isExpanded: Boolean,
    showElapsedRatio: Boolean,
    onToggle: () -> Unit
) {
    // Only emits once per second while expanded; zero ticks when compact
    val timeSecPair by remember(isExpanded) {
        if (!isExpanded) {
            flowOf(0L to 1L)
        } else {
            NoctyOverlayStateBridge.snapshot
                .map { snap ->
                    val durSec = (snap.durationMs.coerceAtLeast(1_000L)) / 1_000L
                    val posSec = (snap.positionMs.coerceIn(0L, durSec * 1_000L)) / 1_000L
                    posSec to durSec
                }
                .distinctUntilChanged()
        }
    }.collectAsStateWithLifecycle(initialValue = 0L to 1L)

    val durMs = timeSecPair.second * 1_000L
    val remMs = ((timeSecPair.second - timeSecPair.first).coerceAtLeast(0L)) * 1_000L
    val timeLabel = if (showElapsedRatio) {
        formatDurationMs(durMs)
    } else {
        "-${formatDurationMs(remMs)}"
    }

    Text(
        text = timeLabel,
        fontSize = 11.sp,
        fontFamily = JetBrainsMonoFontFamily,
        color = Color(0xFFD2D4DC),
        maxLines = 1,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .then(if (isExpanded) Modifier.clickable(onClick = onToggle) else Modifier)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag("system_island_time_indicator")
    )
}

@Composable
private fun ExpandedProgressBar(
    isExpanded: Boolean
) {
    val progress by remember(isExpanded) {
        if (!isExpanded) {
            flowOf(0f)
        } else {
            NoctyOverlayStateBridge.snapshot
                .map { snap ->
                    val safeDuration = snap.durationMs.coerceAtLeast(1_000L)
                    val clampedPos = snap.positionMs.coerceIn(0L, safeDuration)
                    (clampedPos.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                }
                .distinctUntilChanged()
        }
    }.collectAsStateWithLifecycle(initialValue = 0f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(Color.White.copy(alpha = 0.20f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    scaleX = progress
                }
                .clip(RoundedCornerShape(100.dp))
                .background(Color.White)
        )
    }
}
