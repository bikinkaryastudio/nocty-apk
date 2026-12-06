package com.example.ui.screens

import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.model.LockScreenStyle
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.i18n.stringsFor
import com.example.player.NoctyOverlayStateBridge
import com.example.player.NoctyPlaybackService
import com.example.ui.components.FullArtLiveNotificationCard
import com.example.ui.components.GlassFrostedLockScreenCard
import com.example.ui.theme.NoctyTheme
import com.example.ui.theme.NoctyThemeMode
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.google.common.util.concurrent.ListenableFuture
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Translucent iOS 26 Liquid Glass Lock Screen Player Card (`showWhenLocked = true`).
 * Automatically launched on `ACTION_SCREEN_OFF` when playback is active, supporting
 * interactive seekbar scrubbing, transport controls, and vertical swipe-up to unlock.
 */
class GlassLockScreenActivity : ComponentActivity() {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        runCatching {
            val token = SessionToken(this, ComponentName(this, NoctyPlaybackService::class.java))
            val future = MediaController.Builder(this, token).buildAsync()
            controllerFuture = future
            future.addListener({
                mediaController = runCatching { future.get() }.getOrNull()
            }, ContextCompat.getMainExecutor(this))
        }

        setContent {
            val strings = remember {
                val lang = if (Locale.getDefault().language == "en") NoctyLanguage.ENGLISH else NoctyLanguage.INDONESIAN
                stringsFor(lang)
            }
            CompositionLocalProvider(LocalNoctyStrings provides strings) {
                NoctyTheme(themeMode = NoctyThemeMode.DARK) {
                    val snapshot by NoctyOverlayStateBridge.snapshot.collectAsStateWithLifecycle()
                    val islandConfig by NoctyOverlayStateBridge.islandConfig.collectAsStateWithLifecycle()
                    GlassLockScreenContent(
                        style = islandConfig.lockScreenStyle,
                        title = snapshot.track?.title ?: "NOCTY Ready",
                        artist = snapshot.track?.artist ?: "Putar musik di NOCTY",
                        coverUrl = snapshot.track?.coverUrl,
                        currentLyricLine = snapshot.currentLyricLine,
                        showLyrics = islandConfig.lockScreenLyricsEnabled,
                        isPlaying = snapshot.isPlaying,
                        positionMs = snapshot.positionMs,
                        durationMs = snapshot.durationMs.coerceAtLeast(1_000L),
                        isLiked = snapshot.track?.isFavorite ?: snapshot.isFavorite,
                        onTogglePlayPause = {
                            runCatching {
                                val c = mediaController ?: return@runCatching
                                if (c.isPlaying) c.pause() else c.play()
                            }
                        },
                        onSkipPrevious = { runCatching { mediaController?.seekToPreviousMediaItem() } },
                        onSkipNext = { runCatching { mediaController?.seekToNextMediaItem() } },
                        onSeekTo = { targetMs -> runCatching { mediaController?.seekTo(targetMs) } },
                        onToggleLike = { NoctyOverlayStateBridge.requestToggleFavorite() },
                        onUnlock = { finish() }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        controllerFuture?.let { runCatching { MediaController.releaseFuture(it) } }
        super.onDestroy()
    }
}

@Composable
private fun GlassLockScreenContent(
    style: LockScreenStyle,
    title: String,
    artist: String,
    coverUrl: String?,
    currentLyricLine: String?,
    showLyrics: Boolean,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    isLiked: Boolean,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleLike: () -> Unit,
    onUnlock: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    var clockStr by remember { mutableStateOf("23:00") }
    var dateStr by remember { mutableStateOf("NOCTY") }
    val bgHaze = remember { HazeState() }
    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.25f) })
    }

    var rawDragY by remember { mutableFloatStateOf(0f) }
    val animatedDragY by animateFloatAsState(
        targetValue = rawDragY,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
        label = "lockScreenSwipeOffset"
    )
    val contentAlpha = (1f + animatedDragY / 420f).coerceIn(0.25f, 1f)

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEEE, d MMMM", Locale("id", "ID"))
        while (true) {
            val now = Date()
            clockStr = timeFmt.format(now)
            dateStr = dateFmt.format(now)
            delay(15_000L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, dragAmount ->
                        rawDragY = (rawDragY + dragAmount).coerceIn(-460f, 0f)
                    },
                    onDragEnd = {
                        if (rawDragY < -140f) {
                            onUnlock()
                        } else {
                            rawDragY = 0f
                        }
                    },
                    onDragCancel = { rawDragY = 0f }
                )
            }
            .testTag("glass_lock_screen_root")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(bgHaze)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_nocty_brand_icon),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = monochromeFilter,
                modifier = Modifier.fillMaxSize()
            )
            if (!coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = coverUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    colorFilter = monochromeFilter,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0x99000000),
                                Color(0x88000000),
                                Color(0xE6000000)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .widthIn(max = 460.dp)
                .align(Alignment.Center)
                .offset { IntOffset(0, animatedDragY.roundToInt()) }
                .alpha(contentAlpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.82f)
                )
                Text(
                    text = clockStr,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 70.sp,
                        lineHeight = 76.sp,
                        letterSpacing = (-1.4).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showLyrics && !currentLyricLine.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .hazeEffect(
                                state = bgHaze,
                                style = HazeStyle(
                                    backgroundColor = Color(0x66121318),
                                    tint = HazeTint(Color(0x55121318)),
                                    blurRadius = 22.dp,
                                    noiseFactor = 0.02f
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = currentLyricLine,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "lockScreenSyncedLyric"
                        ) { lyric ->
                            Text(
                                text = lyric,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 17.sp,
                                    lineHeight = 22.sp,
                                    shadow = Shadow(
                                        color = Color.Black.copy(alpha = 0.65f),
                                        offset = Offset(0f, 2f),
                                        blurRadius = 10f
                                    )
                                ),
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (style == LockScreenStyle.FULL_ART_LIVE) {
                    FullArtLiveNotificationCard(
                        title = title,
                        artist = artist,
                        coverUrl = coverUrl,
                        isPlaying = isPlaying,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        isLiked = isLiked,
                        onTogglePlayPause = onTogglePlayPause,
                        onSkipPrevious = onSkipPrevious,
                        onSkipNext = onSkipNext,
                        onToggleLike = onToggleLike,
                        onSeekTo = onSeekTo
                    )
                } else {
                    GlassFrostedLockScreenCard(
                        title = title,
                        artist = artist,
                        coverUrl = coverUrl,
                        isPlaying = isPlaying,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        hazeState = bgHaze,
                        onTogglePlayPause = onTogglePlayPause,
                        onSkipPrevious = onSkipPrevious,
                        onSkipNext = onSkipNext,
                        onSeekTo = onSeekTo
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = Color(0x881C1C1E),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onUnlock)
                    .testTag("lock_screen_unlock_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text(
                        text = strings.lockScreenSwipeUnlock,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    }
}
