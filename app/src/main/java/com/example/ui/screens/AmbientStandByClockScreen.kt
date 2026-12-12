package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.data.model.Track
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalBackgroundHazeState
import com.example.ui.components.NoctyCoverArt
import com.example.ui.components.NoctyGlassSlider
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class StandByVisualMode {
    AMBIENT,
    NIGHT_STAND
}

@Composable
fun AmbientStandByClockScreen(
    track: Track,
    isPlaying: Boolean,
    dominantColor: Color,
    secondaryColor: Color,
    sleepTimerRemainingSec: Int? = null,
    sleepTimerEndOfTrack: Boolean = false,
    onTogglePlayPause: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN

    var visualMode by remember { mutableStateOf(StandByVisualMode.AMBIENT) }
    var forceLandscape by remember { mutableStateOf(isLandscape) }
    var nightDimAlpha by remember { mutableFloatStateOf(0.86f) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    LaunchedEffect(forceLandscape) {
        activity?.requestedOrientation = if (forceLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormatter = remember(isIndo) {
        SimpleDateFormat("EEE, d MMM", if (isIndo) Locale("id", "ID") else Locale.ENGLISH)
    }
    val formattedTime = remember(nowMs) { timeFormatter.format(Date(nowMs)) }
    val formattedDate = remember(nowMs, isIndo) { dateFormatter.format(Date(nowMs)) }

    val hazeState = remember { HazeState() }
    val playScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.94f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "standbyPlayScale"
    )

    val isNightStand = visualMode == StandByVisualMode.NIGHT_STAND
    val nightCrimson = Color(0xFFE03A3A).copy(alpha = nightDimAlpha)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isNightStand) Color.Black else Color(0xFF07080D))
    ) {
        // Ambient full-bleed adaptive colored album art canvas
        if (!isNightStand) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState)
            ) {
                if (!track.coverUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = track.coverUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(46.dp)
                            .alpha(0.60f)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    dominantColor.copy(alpha = 0.56f),
                                    secondaryColor.copy(alpha = 0.34f),
                                    Color(0xE005060A)
                                )
                            )
                        )
                )
            }
        }

        androidx.compose.runtime.CompositionLocalProvider(LocalBackgroundHazeState provides hazeState) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                val compactWidth = maxWidth < 360.dp

                // Top Bar: Close + Mode Switcher + Rotate Screen
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isNightStand) Color(0xFF140505) else Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(
                            0.8.dp,
                            if (isNightStand) nightCrimson.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .testTag("standby_close_button")
                    ) {
                        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (isIndo) "Tutup" else "Close",
                                tint = if (isNightStand) nightCrimson else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Mode Ambient <-> Layar Malam segmented pill
                    Surface(
                        shape = CircleShape,
                        color = if (isNightStand) Color(0xFF140505) else Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(
                            0.8.dp,
                            if (isNightStand) nightCrimson.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.22f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StandByModePill(
                                label = "Ambient",
                                icon = Icons.Rounded.WbTwilight,
                                selected = !isNightStand,
                                nightStandPalette = isNightStand,
                                nightColor = nightCrimson,
                                onClick = { visualMode = StandByVisualMode.AMBIENT },
                                testTag = "standby_mode_ambient"
                            )
                            StandByModePill(
                                label = if (isIndo) "Layar Malam" else "Night Stand",
                                icon = Icons.Rounded.NightsStay,
                                selected = isNightStand,
                                nightStandPalette = isNightStand,
                                nightColor = nightCrimson,
                                onClick = { visualMode = StandByVisualMode.NIGHT_STAND },
                                testTag = "standby_mode_night"
                            )
                        }
                    }

                    // Top-right explicit orientation toggle
                    Surface(
                        shape = CircleShape,
                        color = if (isNightStand) Color(0xFF140505) else Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(
                            0.8.dp,
                            if (isNightStand) nightCrimson.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { forceLandscape = !forceLandscape }
                            .testTag("standby_rotate_button")
                    ) {
                        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ScreenRotation,
                                contentDescription = if (isIndo) "Putar Layar" else "Rotate Screen",
                                tint = if (isNightStand) nightCrimson else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Main Content: Adaptive Portrait vs Landscape layout
                AnimatedContent(
                    targetState = Triple(visualMode, isLandscape, compactWidth),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier.align(Alignment.Center),
                    label = "standbyBody"
                ) { (mode, landscape, compact) ->
                    if (mode == StandByVisualMode.NIGHT_STAND) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (sleepTimerEndOfTrack || sleepTimerRemainingSec != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bedtime,
                                        contentDescription = null,
                                        tint = nightCrimson.copy(alpha = 0.8f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (sleepTimerEndOfTrack) {
                                            if (isIndo) "Timer: Akhir Lagu" else "Sleep: End of Track"
                                        } else {
                                            val sec = sleepTimerRemainingSec ?: 0
                                            "Timer ${sec / 60}m ${sec % 60}s"
                                        },
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        color = nightCrimson.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = if (landscape) 118.sp else if (compact) 76.sp else 94.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum",
                                    letterSpacing = (-2).sp
                                ),
                                color = nightCrimson,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = formattedDate.uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = nightCrimson.copy(alpha = 0.72f),
                                letterSpacing = 1.6.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth(if (landscape) 0.52f else 0.78f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (isIndo) "Redup" else "Dim",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = nightCrimson.copy(alpha = 0.7f)
                                )
                                NoctyGlassSlider(
                                    value = nightDimAlpha,
                                    onValueChange = { nightDimAlpha = it.coerceIn(0.32f, 1.0f) },
                                    valueRange = 0.32f..1.0f,
                                    activeColor = nightCrimson,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else if (landscape) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(28.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Text(
                                    text = formattedDate.uppercase(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.72f),
                                    letterSpacing = 1.4.sp
                                )
                                Text(
                                    text = formattedTime,
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 86.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum",
                                        letterSpacing = (-2).sp
                                    ),
                                    color = Color.White
                                )
                                if (sleepTimerEndOfTrack || sleepTimerRemainingSec != null) {
                                    Text(
                                        text = if (sleepTimerEndOfTrack) {
                                            if (isIndo) "Timer Tidur: Akhir Lagu" else "Sleep Timer: End of Track"
                                        } else {
                                            val sec = sleepTimerRemainingSec ?: 0
                                            "Sleep Timer ${sec / 60}m ${sec % 60}s"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        color = dominantColor
                                    )
                                }
                            }
                            AmbientMediaCard(
                                track = track,
                                isPlaying = isPlaying,
                                playScale = playScale,
                                compact = true,
                                onTogglePlayPause = onTogglePlayPause,
                                onToggleFavorite = { onToggleFavorite(track) },
                                modifier = Modifier.weight(1.1f)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = formattedDate.uppercase(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.72f),
                                    letterSpacing = 1.4.sp
                                )
                                Text(
                                    text = formattedTime,
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = if (compact) 68.sp else 84.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum",
                                        letterSpacing = (-2).sp
                                    ),
                                    color = Color.White
                                )
                            }
                            AmbientMediaCard(
                                track = track,
                                isPlaying = isPlaying,
                                playScale = playScale,
                                compact = compact,
                                onTogglePlayPause = onTogglePlayPause,
                                onToggleFavorite = { onToggleFavorite(track) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Compact Bottom Track Bar in Layar Malam (Night Stand) mode
                if (isNightStand) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF120303),
                        border = BorderStroke(0.8.dp, nightCrimson.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(if (isLandscape) 0.65f else 0.96f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NoctyCoverArt(
                                coverUrl = track.coverUrl,
                                contentDescription = track.title,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .alpha(0.55f)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = nightCrimson,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = nightCrimson.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onToggleFavorite(track) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Like",
                                    tint = nightCrimson,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = onTogglePlayPause,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = nightCrimson,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StandByModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    nightStandPalette: Boolean,
    nightColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = CircleShape,
        color = when {
            selected && nightStandPalette -> nightColor.copy(alpha = 0.24f)
            selected -> Color.White.copy(alpha = 0.22f)
            else -> Color.Transparent
        },
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (nightStandPalette) nightColor else Color.White,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (nightStandPalette) nightColor else Color.White,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun AmbientMediaCard(
    track: Track,
    isPlaying: Boolean,
    playScale: Float,
    compact: Boolean,
    onTogglePlayPause: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        shape = RoundedCornerShape(28.dp),
        elevated = true,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 16.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            NoctyCoverArt(
                coverUrl = track.coverUrl,
                contentDescription = track.title,
                modifier = Modifier
                    .size(if (compact) 96.dp else 132.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(0.8.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.76f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleFavorite)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (track.isFavorite) Color(0xFFFF375F) else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier
                        .size(56.dp)
                        .scale(playScale)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePlayPause)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.Black,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
