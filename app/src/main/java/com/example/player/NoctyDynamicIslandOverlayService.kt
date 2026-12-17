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
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.widthIn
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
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
        private const val SHADOW_HOST_PADDING_DP = 10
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

        if (!Settings.canDrawOverlays(this)) {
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

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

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
                        onExpandedStateChanged = { isExpandedOrNotif ->
                            updateOutsideTouchFlag(isExpandedOrNotif)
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
            NoctyOverlayStateBridge.islandConfig.collectLatest { cfg ->
                if (!cfg.enabled || !Settings.canDrawOverlays(this@NoctyDynamicIslandOverlayService)) {
                    stopSelf()
                    return@collectLatest
                }
                if (!dragActive && (cfg.offsetX != lastConfigX || cfg.offsetY != lastConfigY)) {
                    lastConfigX = cfg.offsetX
                    lastConfigY = cfg.offsetY
                    syncPrefsFromConfig(cfg)
                    updateOverlayPosition(cfg.offsetX, cfg.offsetY)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this) || !NoctyOverlayStateBridge.islandConfig.value.enabled) {
            stopSelf()
            return START_NOT_STICKY
        }
        val cfg = NoctyOverlayStateBridge.islandConfig.value
        val xDp = prefs?.getInt(KEY_OFFSET_X_DP, cfg.offsetX) ?: cfg.offsetX
        val yDp = prefs?.getInt(KEY_OFFSET_Y_DP, cfg.offsetY) ?: cfg.offsetY
        updateOverlayPosition(xDp, yDp)
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val cfg = NoctyOverlayStateBridge.islandConfig.value
        updateOverlayPosition(cfg.offsetX, cfg.offsetY)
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
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        if (watchOutside) {
            flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        }
        return flags
    }

    private fun updateOutsideTouchFlag(watchOutside: Boolean) {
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
        val visualTopPx = params.y + dpToPx(SHADOW_HOST_PADDING_DP)
        val yDp = pxToDp(visualTopPx.coerceAtLeast(0))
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

    private fun updateOverlayPosition(offsetXDp: Int, offsetYDp: Int) {
        val wm = windowManager ?: return
        val host = hostContainer ?: return
        val params = layoutParams ?: return
        if (!host.isAttachedToWindow) return

        val nextX = clampXOffsetPx(dpToPx(offsetXDp))
        val nextY = resolveEffectiveWindowYPx(offsetYDp)
        if (params.x != nextX || params.y != nextY) {
            params.x = nextX
            params.y = nextY
            runCatching { wm.updateViewLayout(host, params) }
        }
    }

    private fun resolveEffectiveWindowYPx(offsetYDp: Int): Int {
        val shadowPadPx = dpToPx(SHADOW_HOST_PADDING_DP)
        return if (offsetYDp != Int.MIN_VALUE) {
            clampYWindowPx(dpToPx(offsetYDp) - shadowPadPx)
        } else {
            clampYWindowPx(computeSafeTopInsetPx() - shadowPadPx)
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
        val minY = -dpToPx(SHADOW_HOST_PADDING_DP)
        val maxY = (screenHeightPx - dpToPx(160)).coerceAtLeast(dpToPx(120))
        return candidateWindowY.coerceIn(minY, maxY)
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

@Composable
private fun SystemDynamicIslandOverlayContent(
    onRegisterOutsideCollapse: ((() -> Unit) -> Unit),
    onExpandedStateChanged: (Boolean) -> Unit,
    onDragStart: () -> Unit,
    onDragDeltaPx: (Float, Float) -> Unit,
    onDragFinish: () -> Unit,
    onOpenApp: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val snapshot by NoctyOverlayStateBridge.snapshot.collectAsStateWithLifecycle()
    val config by NoctyOverlayStateBridge.islandConfig.collectAsStateWithLifecycle()
    val incoming by NoctyOverlayStateBridge.incomingNotification.collectAsStateWithLifecycle()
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

    LaunchedEffect(Unit) {
        onRegisterOutsideCollapse {
            if (expanded) {
                expanded = false
            }
        }
    }

    LaunchedEffect(expanded, activeNotif != null) {
        onExpandedStateChanged(expanded || activeNotif != null)
    }

    val track = snapshot.track
    if (track == null && activeNotif == null) {
        return
    }

    val isGlass = config.material == DynamicIslandMaterial.LIQUID_GLASS_BLUR
    // Frosted Dark Glass base (#0C0D12 with 0.89 alpha)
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

    val cornerRadius by animateDpAsState(
        targetValue = when {
            stage != "compact" -> 28.dp
            config.model == DynamicIslandModel.CONCAVE_NOTCH -> 24.dp
            else -> 100.dp
        },
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "systemIslandCorner"
    )
    val islandShape = RoundedCornerShape(cornerRadius)

    val topBorderAlpha by animateColorAsState(
        targetValue = when {
            isDragging -> NoctyPalette.CyanPrism.copy(alpha = 0.72f)
            activeNotif != null -> NoctyPalette.CyanPrism.copy(alpha = 0.45f)
            else -> Color.White.copy(alpha = 0.15f)
        },
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "islandTopRim"
    )
    val bottomBorderAlpha by animateColorAsState(
        targetValue = if (isDragging) NoctyPalette.CyanPrism.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.06f),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "islandBottomRim"
    )
    val rimBorderBrush = Brush.verticalGradient(listOf(topBorderAlpha, bottomBorderAlpha))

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
    val minCapsuleWidth = if (config.model == DynamicIslandModel.COMPACT_MINIMAL) {
        (112f * uiScale).dp
    } else {
        (164f * uiScale).dp
    }
    val maxIslandWidth = (352f * uiScale).dp

    // Outer 10.dp host margin prevents the 6.dp elevation drop shadow from clipping at WindowManager bounds
    Box(
        modifier = Modifier
            .padding(10.dp)
            .pointerInput(Unit) {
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
    ) {
        Surface(
            shape = islandShape,
            color = Color.Transparent,
            border = BorderStroke(0.8.dp, rimBorderBrush),
            modifier = Modifier
                .widthIn(min = minCapsuleWidth, max = maxIslandWidth)
                .shadow(
                    elevation = 6.dp,
                    shape = islandShape,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = Color.Black.copy(alpha = 0.45f)
                )
                .clip(islandShape)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = 420f
                    )
                )
                .testTag("system_dynamic_island_overlay")
        ) {
            Box {
                val backdropCoverUrl = track?.coverUrl
                if (!backdropCoverUrl.isNullOrBlank() && isGlass) {
                    AsyncImage(
                        model = backdropCoverUrl,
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

                AnimatedContent(
                    targetState = stage,
                    transitionSpec = {
                        val springSpec = spring<Float>(
                            dampingRatio = 0.82f,
                            stiffness = 420f
                        )
                        (fadeIn(springSpec) + scaleIn(springSpec, initialScale = 0.94f)) togetherWith
                            (fadeOut(springSpec) + scaleOut(springSpec, targetScale = 0.94f))
                    },
                    label = "systemIslandContent"
                ) { currentStage ->
                    when (currentStage) {
                        "notif" -> {
                            val notif = activeNotif ?: return@AnimatedContent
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

                        "expanded" -> {
                            val activeTrack = track ?: return@AnimatedContent
                            val safeDuration = snapshot.durationMs.coerceAtLeast(1_000L)
                            val clampedPos = snapshot.positionMs.coerceIn(0L, safeDuration)
                            val progress = (clampedPos.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                            val remainingMs = (safeDuration - clampedPos).coerceAtLeast(0L)
                            val timeLabel = if (showElapsedRatio) {
                                formatDurationMs(safeDuration)
                            } else {
                                "-${formatDurationMs(remainingMs)}"
                            }
                            val subStatusText = snapshot.currentLyricLine?.takeIf { it.isNotBlank() }
                                ?: activeTrack.album.takeIf { it.isNotBlank() }
                                ?: "NOCTY"

                            Column(
                                modifier = Modifier
                                    .width((336f * uiScale).dp)
                                    .padding(horizontal = (16f * uiScale).dp, vertical = (14f * uiScale).dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Top Row: Cover Art | Bold Title + #D2D4DC Artist + #A0A4B0 Sub | Time Remaining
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
                                            coverUrl = activeTrack.coverUrl,
                                            contentDescription = activeTrack.title,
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
                                                text = activeTrack.title,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                                            )
                                            Text(
                                                text = activeTrack.artist,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFFD2D4DC),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = subStatusText,
                                                fontSize = 10.sp,
                                                color = Color(0xFFA0A4B0),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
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
                                            .clickable { showElapsedRatio = !showElapsedRatio }
                                            .padding(horizontal = 4.dp, vertical = 4.dp)
                                            .testTag("system_island_time_indicator")
                                    )
                                }

                                // Middle Row: Ultra-thin 2.5dp horizontal progress bar
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.5.dp)
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(Color.White.copy(alpha = 0.20f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(progress)
                                            .height(2.5.dp)
                                            .clip(RoundedCornerShape(100.dp))
                                            .background(Color.White)
                                    )
                                }

                                // Bottom Row: Live Waveform | Centered Playback Controls (48dp touch targets) | Mini Favorite Shortcut
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    LiveMiniWaveformBars(
                                        isPlaying = snapshot.isPlaying,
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
                                                imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = if (snapshot.isPlaying) "Jeda" else "Putar",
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
                                            imageVector = if (snapshot.isFavorite) {
                                                Icons.Rounded.Favorite
                                            } else {
                                                Icons.Rounded.FavoriteBorder
                                            },
                                            contentDescription = "Sukai lagu",
                                            tint = if (snapshot.isFavorite) Color(0xFFFF375F) else Color.White.copy(alpha = 0.80f),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            val activeTrack = track ?: return@AnimatedContent
                            val isMinimalModel = config.model == DynamicIslandModel.COMPACT_MINIMAL
                            val compactText = when (config.model) {
                                DynamicIslandModel.MINI_LYRICS -> {
                                    snapshot.currentLyricLine?.takeIf { it.isNotBlank() } ?: activeTrack.title
                                }
                                else -> activeTrack.title
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy((8f * uiScale).dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(100.dp))
                                    .clickable { expanded = true }
                                    .padding(horizontal = (10f * uiScale).dp, vertical = (6f * uiScale).dp)
                                    .testTag("system_island_compact_pill")
                            ) {
                                NoctyCoverArt(
                                    coverUrl = activeTrack.coverUrl,
                                    contentDescription = activeTrack.title,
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
                                        overflow = TextOverflow.Clip,
                                        modifier = Modifier
                                            .widthIn(max = (124f * uiScale).dp)
                                            .basicMarquee(iterations = Int.MAX_VALUE)
                                    )
                                }
                                Spacer(modifier = Modifier.width(2.dp))
                                LiveMiniWaveformBars(
                                    isPlaying = snapshot.isPlaying,
                                    barColor = Color.White.copy(alpha = 0.90f),
                                    idleColor = Color.White.copy(alpha = 0.40f),
                                    modifier = Modifier.size(
                                        width = (18f * uiScale).dp,
                                        height = (13f * uiScale).dp
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
