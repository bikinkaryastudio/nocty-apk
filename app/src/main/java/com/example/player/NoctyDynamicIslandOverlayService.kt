package com.example.player

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.example.MainActivity
import com.example.data.model.DynamicIslandMaterial
import com.example.data.model.DynamicIslandModel
import com.example.ui.components.NoctyCoverArt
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
 * Inset-safe System Dynamic Island overlay ([WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY]).
 * Uses WRAP_CONTENT + FLAG_NOT_FOCUSABLE + FLAG_NOT_TOUCH_MODAL so background touches are never
 * intercepted, and computes safe top offset dynamically from statusBars + displayCutout insets.
 */
class NoctyDynamicIslandOverlayService :
    Service(),
    LifecycleOwner,
    SavedStateRegistryOwner,
    ViewModelStoreOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var windowManager: WindowManager? = null
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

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

        val initialConfig = NoctyOverlayStateBridge.islandConfig.value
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
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = dpToPx(initialConfig.offsetX)
            y = computeSafeTopInsetPx()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(this@NoctyDynamicIslandOverlayService)
            setViewTreeSavedStateRegistryOwner(this@NoctyDynamicIslandOverlayService)
            setViewTreeViewModelStoreOwner(this@NoctyDynamicIslandOverlayService)
            setContent {
                NoctyTheme {
                    SystemDynamicIslandOverlayContent(
                        onOpenApp = { openMainApp() },
                        onPrevious = { NoctyPlayerManager.instanceOrNull()?.skipPrevious() },
                        onTogglePlayPause = { NoctyPlayerManager.instanceOrNull()?.togglePlayPause() },
                        onNext = { NoctyPlayerManager.instanceOrNull()?.skipNext() },
                        onToggleFavorite = { NoctyOverlayStateBridge.requestToggleFavorite() }
                    )
                }
            }
        }

        overlayView = composeView
        runCatching {
            wm.addView(composeView, params)
        }.onFailure {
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
                updateOverlayPosition(cfg.offsetX)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this) || !NoctyOverlayStateBridge.islandConfig.value.enabled) {
            stopSelf()
            return START_NOT_STICKY
        }
        updateOverlayPosition(NoctyOverlayStateBridge.islandConfig.value.offsetX)
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateOverlayPosition(NoctyOverlayStateBridge.islandConfig.value.offsetX)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        val view = overlayView
        overlayView = null
        if (view != null) {
            runCatching {
                if (view.isAttachedToWindow) {
                    windowManager?.removeViewImmediate(view)
                }
            }
        }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    private fun updateOverlayPosition(offsetXDp: Int) {
        val wm = windowManager ?: return
        val view = overlayView ?: return
        val params = layoutParams ?: return
        if (!view.isAttachedToWindow) return

        val nextX = dpToPx(offsetXDp)
        val nextY = computeSafeTopInsetPx()
        if (params.x != nextX || params.y != nextY) {
            params.x = nextX
            params.y = nextY
            runCatching { wm.updateViewLayout(view, params) }
        }
    }

    private fun computeSafeTopInsetPx(): Int {
        val fallbackStatusPx = getStatusBarHeightFallbackPx()
        val cutoutOrStatusTop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val wm = windowManager ?: return@runCatching fallbackStatusPx
                val insets = wm.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout()
                )
                insets.top.coerceAtLeast(fallbackStatusPx)
            }.getOrDefault(fallbackStatusPx)
        } else {
            fallbackStatusPx
        }
        return cutoutOrStatusTop + dpToPx(6)
    }

    private fun getStatusBarHeightFallbackPx(): Int {
        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) resources.getDimensionPixelSize(resId) else dpToPx(24)
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).roundToInt()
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
    onOpenApp: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val snapshot by NoctyOverlayStateBridge.snapshot.collectAsStateWithLifecycle()
    val config by NoctyOverlayStateBridge.islandConfig.collectAsStateWithLifecycle()
    val incoming by NoctyOverlayStateBridge.incomingNotification.collectAsStateWithLifecycle()

    var expanded by remember { mutableStateOf(false) }

    val activeNotif = incoming
    LaunchedEffect(activeNotif?.id, config.notifDurationMs) {
        val notif = activeNotif ?: return@LaunchedEffect
        val autoHideMs = config.notifDurationMs ?: return@LaunchedEffect
        delay(autoHideMs)
        NoctyOverlayStateBridge.clearIncomingNotification(notif.id)
    }

    val track = snapshot.track
    if (track == null && activeNotif == null) {
        return
    }

    val isGlass = config.material == DynamicIslandMaterial.LIQUID_GLASS_BLUR
    val surfaceBg = if (isGlass) Color(0xD9151720) else Color(0xF5050608)
    val borderColor by animateColorAsState(
        targetValue = when {
            activeNotif != null -> NoctyPalette.CyanPrism.copy(alpha = 0.65f)
            expanded -> Color.White.copy(alpha = 0.28f)
            snapshot.isPlaying -> NoctyPalette.CyanPrism.copy(alpha = 0.40f)
            else -> Color.White.copy(alpha = 0.22f)
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "systemIslandBorder"
    )

    val stage = when {
        activeNotif != null -> "notif"
        expanded -> "expanded"
        else -> "compact"
    }

    val cornerRadius = when {
        stage != "compact" -> 26.dp
        config.model == DynamicIslandModel.CONCAVE_NOTCH -> 22.dp
        else -> 99.dp
    }

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = surfaceBg,
        border = BorderStroke(0.8.dp, borderColor),
        shadowElevation = 14.dp,
        modifier = Modifier
            .widthIn(min = 168.dp, max = 340.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .testTag("system_dynamic_island_overlay")
    ) {
        Box(
            modifier = Modifier.background(
                if (isGlass) {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.12f),
                            Color.White.copy(alpha = 0.03f),
                            Color.Black.copy(alpha = 0.24f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.04f),
                            Color.Transparent
                        )
                    )
                }
            )
        ) {
            AnimatedContent(
                targetState = stage,
                transitionSpec = {
                    val spec = spring<Float>(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                    fadeIn(spec) togetherWith fadeOut(spec)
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
                                    color = Color.White.copy(alpha = 0.80f),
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
                                    tint = Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    "expanded" -> {
                        val activeTrack = track ?: return@AnimatedContent
                        val safeDuration = snapshot.durationMs.coerceAtLeast(1_000L)
                        val progress = (snapshot.positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

                        Column(
                            modifier = Modifier
                                .width(326.dp)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onOpenApp)
                                ) {
                                    NoctyCoverArt(
                                        coverUrl = activeTrack.coverUrl,
                                        contentDescription = activeTrack.title,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeTrack.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = snapshot.currentLyricLine?.takeIf { it.isNotBlank() }
                                                ?: activeTrack.artist,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (!snapshot.currentLyricLine.isNullOrBlank()) {
                                                NoctyPalette.CyanPrism
                                            } else {
                                                Color.White.copy(alpha = 0.72f)
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { expanded = false },
                                    modifier = Modifier.testTag("system_island_collapse_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Perkecil Dynamic Island",
                                        tint = Color.White.copy(alpha = 0.75f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { progress },
                                color = NoctyPalette.CyanPrism,
                                trackColor = Color.White.copy(alpha = 0.16f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(CircleShape)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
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
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = Color.White,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onTogglePlayPause)
                                        .testTag("system_island_play_pause_btn")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (snapshot.isPlaying) "Jeda" else "Putar",
                                            tint = Color.Black,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = onNext,
                                    modifier = Modifier.testTag("system_island_next_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Berikutnya",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                IconButton(
                                    onClick = onToggleFavorite,
                                    modifier = Modifier.testTag("system_island_fav_btn")
                                ) {
                                    Icon(
                                        imageVector = if (snapshot.isFavorite) {
                                            Icons.Rounded.Favorite
                                        } else {
                                            Icons.Rounded.FavoriteBorder
                                        },
                                        contentDescription = "Sukai lagu",
                                        tint = if (snapshot.isFavorite) Color(0xFFFF375F) else Color.White.copy(alpha = 0.78f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        val activeTrack = track ?: return@AnimatedContent
                        val compactText = when (config.model) {
                            DynamicIslandModel.MINI_LYRICS -> {
                                snapshot.currentLyricLine?.takeIf { it.isNotBlank() } ?: activeTrack.title
                            }
                            DynamicIslandModel.COMPACT_MINIMAL -> activeTrack.title
                            else -> activeTrack.title
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { expanded = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("system_island_compact_pill")
                        ) {
                            NoctyCoverArt(
                                coverUrl = activeTrack.coverUrl,
                                contentDescription = activeTrack.title,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                            )
                            Text(
                                text = compactText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 148.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = if (snapshot.isPlaying) {
                                    Icons.Rounded.GraphicEq
                                } else {
                                    Icons.Rounded.PlayArrow
                                },
                                contentDescription = if (snapshot.isPlaying) "Sedang memutar" else "Dijeda",
                                tint = if (snapshot.isPlaying) NoctyPalette.CyanPrism else Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
