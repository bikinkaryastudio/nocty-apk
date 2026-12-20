package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.view.TextureView
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicVideo
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil3.compose.AsyncImage
import com.example.data.model.AudioDspState
import com.example.data.model.AudioQuality
import com.example.data.model.AudioStreamTier
import com.example.data.model.CritterCatalog
import com.example.data.model.CritterEvolutionStage
import com.example.data.model.CritterPack
import com.example.data.model.EqPreset
import com.example.data.model.LyricLine
import com.example.data.model.ManualMoodOverride
import com.example.data.model.MvStreamCandidate
import com.example.data.model.NoctyCritterArtwork
import com.example.data.model.NoctyRepeatMode
import com.example.data.model.NowPlayingViewMode
import com.example.data.model.RadioDjBroadcastState
import com.example.data.model.SmartMoodContextState
import com.example.data.model.Track
import com.example.data.model.TrackDownloadStatus
import com.example.data.model.TransitionMode
import com.example.data.model.UserPlaylist
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.player.PlaybackUiState
import com.example.ui.components.AnimatedAudioWaveform
import com.example.ui.components.AudioReactiveAmbientGlowWaves
import com.example.ui.components.IosEmojiText
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalBackgroundHazeState
import com.example.ui.components.NoctyCoverArt
import com.example.ui.components.NoctyGlassChip
import com.example.ui.components.NoctyGlassSlider
import com.example.ui.components.NoctyGlassSwitch
import com.example.ui.components.RadioDjControlsCapsuleRow
import com.example.ui.components.RadioDjLiveSubtitleCapsule
import com.example.ui.components.UpNextSmartMoodSection
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import com.example.ui.theme.PlusJakartaSansFontFamily
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingSheet(
    playbackState: PlaybackUiState,
    lyrics: List<LyricLine>,
    lyricsLoading: Boolean,
    lyricOffsetMs: Long,
    lyricWhisper: String?,
    playlists: List<UserPlaylist>,
    downloadStatus: TrackDownloadStatus = TrackDownloadStatus.NONE,
    activeCritterId: String = "kapibara",
    dailyStreak: Int = 7,
    crittersAnimationEnabled: Boolean = true,
    showDspModalInitial: Boolean = false,
    showQualityModalInitial: Boolean = false,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onDownloadOffline: (Track) -> Unit = {},
    onSelectTrackFromQueue: (Track) -> Unit,
    onSetSleepTimer: (Int?, Boolean) -> Unit,
    onAdjustLyricOffset: (Long) -> Unit,
    onResetLyricOffset: () -> Unit = {},
    onApplyEqPreset: (EqPreset) -> Unit,
    onUpdateEqBand: (Int, Float) -> Unit,
    onSetBassBoost: (Int) -> Unit = {},
    onSetReverbPreset: (Int) -> Unit = {},
    onSetPlaybackSpeed: (Float) -> Unit,
    onSetPitchLock: (Boolean) -> Unit,
    onApplyStudioPreset: (String) -> Unit = {},
    onSetLoudnessGain: (Int) -> Unit = {},
    onSetAudioQuality: (AudioQuality) -> Unit,
    onSelectTransitionMode: (TransitionMode) -> Unit = {},
    onCrossfadeSecondsChange: (Int) -> Unit = {},
    onSaveLyricWhisper: (String, String) -> Unit,
    onAddToPlaylist: (String, Track) -> Unit,
    onCreatePlaylistWithTrack: (String, Track) -> Unit,
    onOpenArtistProfile: (String) -> Unit,
    onLoadMvStreams: () -> Unit = {},
    onCycleMvSource: () -> Unit = {},
    onVibeShuffle: () -> Unit = {},
    onOpenStudio: () -> Unit = {},
    onOpenTwin: () -> Unit = {},
    onOpenIslandSettings: () -> Unit = {},
    onOpenSlipNocty: () -> Unit = {},
    onRetryPlayback: () -> Unit = onTogglePlayPause,
    moodContextState: SmartMoodContextState = SmartMoodContextState(),
    onSelectMoodOverride: (ManualMoodOverride) -> Unit = {},
    radioDjRoast: com.example.data.model.RadioDjRoastCard? = null,
    onDismissRadioDj: () -> Unit = {},
    onMakeRadioDjSpicy: () -> Unit = {},
    onShareRadioDjCard: (com.example.data.model.RadioDjRoastCard) -> Unit = {},
    onOpenAmbientClock: () -> Unit = {},
    aiRadioDjEnabled: Boolean = true,
    radioDjBroadcastState: RadioDjBroadcastState = RadioDjBroadcastState(),
    onToggleAiRadioDj: () -> Unit = {},
    onTriggerMiniPodcast: () -> Unit = {},
    onStopRadioDjBroadcast: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val track = playbackState.currentTrack ?: return
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current
    val isIndonesian = strings.language == NoctyLanguage.INDONESIAN

    var viewMode by remember { mutableStateOf(NowPlayingViewMode.ARTWORK) }
    var isFullBleedArtwork by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showMoreMenuSheet by remember { mutableStateOf(false) }
    var showControlPanelSheet by remember(showDspModalInitial, showQualityModalInitial) {
        mutableStateOf(showDspModalInitial || showQualityModalInitial)
    }
    var controlPanelInitialSection by remember(showDspModalInitial, showQualityModalInitial) {
        mutableIntStateOf(if (showQualityModalInitial) 1 else 0)
    }
    var showZenFocus by remember { mutableStateOf(false) }
    var lyricCardQuote by remember { mutableStateOf<String?>(null) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var copiedBanner by remember { mutableStateOf(false) }
    var critterTapTick by remember { mutableIntStateOf(0) }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }
    val safeDuration = playbackState.durationMs.coerceAtLeast(1_000L)
    val sliderPosition = if (isScrubbing) scrubValue else (playbackState.positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val sheetBgHaze = remember { HazeState() }

    val activeLyricLine = remember(lyrics, playbackState.positionMs, lyricOffsetMs) {
        val eff = playbackState.positionMs + lyricOffsetMs
        lyrics.lastOrNull { it.timestampMs <= eff }?.text
    }

    LaunchedEffect(copiedBanner) {
        if (copiedBanner) {
            delay(2_200L)
            copiedBanner = false
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        NowPlayingAmbientBackdrop(
            coverUrl = track.coverUrl,
            primaryGlow = playbackState.dominantColor,
            secondaryGlow = playbackState.secondaryGlowColor,
            tertiaryGlow = playbackState.tertiaryGlowColor,
            isPlaying = playbackState.isPlaying,
            modifier = Modifier.hazeSource(sheetBgHaze)
        )

        // Full-Bleed Immersive Top Artwork Hero (Apple Music style fading smoothly into pure black)
        if (viewMode == NowPlayingViewMode.ARTWORK && isFullBleedArtwork) {
            val fadeBottom = if (colors.isDark) Color(0xFF000000) else colors.canvas
            val mixCoverAlpha by animateFloatAsState(
                targetValue = if (playbackState.isMixing && playbackState.mixingNextTrack != null) 0.58f else 0f,
                animationSpec = tween(durationMillis = 1_400, easing = FastOutSlowInEasing),
                label = "fullBleedMixDissolve"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.68f)
                    .align(Alignment.TopCenter)
                    .hazeSource(sheetBgHaze)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { viewMode = NowPlayingViewMode.LYRICS },
                        onDoubleClick = { isFullBleedArtwork = false }
                    )
            ) {
                NoctyCoverArt(
                    coverUrl = track.coverUrl,
                    contentDescription = track.title,
                    modifier = Modifier.fillMaxSize()
                )
                val nextCoverUrl = playbackState.mixingNextTrack?.coverUrl
                if (mixCoverAlpha > 0.01f && !nextCoverUrl.isNullOrBlank()) {
                    NoctyCoverArt(
                        coverUrl = nextCoverUrl,
                        contentDescription = playbackState.mixingNextTrack?.title ?: track.title,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(mixCoverAlpha)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.28f),
                                0.35f to Color.Transparent,
                                0.68f to fadeBottom.copy(alpha = 0.72f),
                                1.0f to fadeBottom
                            )
                        )
                )
            }
        }

        androidx.compose.runtime.CompositionLocalProvider(
            LocalBackgroundHazeState provides sheetBgHaze
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .widthIn(max = 560.dp)
                    .align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Bar: Collapse (v) | 3-Mode Segmented Glass Pill (Sampul | Vinyl | Official MV) | Queue & More (...)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassSurface(
                        shape = CircleShape,
                        hazeState = sheetBgHaze,
                        modifier = Modifier
                            .size(40.dp)
                            .clickable(onClick = onDismiss)
                            .testTag("now_playing_collapse")
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = strings.close,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    LiquidGlassSurface(
                        shape = CircleShape,
                        hazeState = sheetBgHaze
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                NowPlayingViewMode.ARTWORK to strings.artworkTab,
                                NowPlayingViewMode.VINYL to strings.vinylTab,
                                NowPlayingViewMode.OFFICIAL_MV to strings.officialMvTab
                            ).forEach { (mode, label) ->
                                val selected = viewMode == mode
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) colors.lensFill else Color.Transparent,
                                    border = if (selected) BorderStroke(0.8.dp, colors.lensBorder) else null,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            viewMode = mode
                                            if (mode == NowPlayingViewMode.OFFICIAL_MV) {
                                                onLoadMvStreams()
                                            }
                                        }
                                        .testTag("now_playing_mode_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = TextUnit(11.5f, TextUnitType.Sp)
                                        ),
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) colors.textPrimary else colors.textSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LiquidGlassSurface(
                            shape = CircleShape,
                            hazeState = sheetBgHaze,
                            modifier = Modifier
                                .size(38.dp)
                                .clickable { showQueueSheet = true }
                                .testTag("now_playing_queue_button")
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                    contentDescription = strings.upNextQueue,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        LiquidGlassSurface(
                            shape = CircleShape,
                            hazeState = sheetBgHaze,
                            modifier = Modifier
                                .size(38.dp)
                                .clickable { showMoreMenuSheet = true }
                                .testTag("now_playing_more_button")
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "Menu",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Main Interactive Stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(targetState = viewMode, label = "nowPlayingStage") { activeMode ->
                        when (activeMode) {
                            NowPlayingViewMode.ARTWORK -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!isFullBleedArtwork) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            val mixCardAlpha by animateFloatAsState(
                                                targetValue = if (playbackState.isMixing && playbackState.mixingNextTrack != null) 0.65f else 0f,
                                                animationSpec = tween(durationMillis = 1_400, easing = FastOutSlowInEasing),
                                                label = "cardMixDissolve"
                                            )
                                            Box(
                                                modifier = Modifier.fillMaxWidth(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                AudioReactiveAmbientGlowWaves(
                                                    primaryGlow = playbackState.dominantColor,
                                                    secondaryGlow = playbackState.secondaryGlowColor,
                                                    tertiaryGlow = playbackState.tertiaryGlowColor,
                                                    isPlaying = playbackState.isPlaying,
                                                    intensity = if (colors.isDark) 1.05f else 0.72f,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(0.92f)
                                                        .testTag("player_card_ambient_glow_waves")
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(0.86f)
                                                        .aspectRatio(1f)
                                                        .shadow(
                                                            elevation = 30.dp,
                                                            shape = RoundedCornerShape(28.dp),
                                                            ambientColor = playbackState.dominantColor,
                                                            spotColor = playbackState.dominantColor
                                                        )
                                                        .clip(RoundedCornerShape(28.dp))
                                                        .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(28.dp))
                                                        .combinedClickable(
                                                            onClick = { viewMode = NowPlayingViewMode.LYRICS },
                                                            onDoubleClick = { isFullBleedArtwork = true }
                                                        )
                                                        .testTag("now_playing_artwork_stage")
                                                ) {
                                                    NoctyCoverArt(
                                                        coverUrl = track.coverUrl,
                                                        contentDescription = track.title,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    val nextCover = playbackState.mixingNextTrack?.coverUrl
                                                    if (mixCardAlpha > 0.01f && !nextCover.isNullOrBlank()) {
                                                        NoctyCoverArt(
                                                            coverUrl = nextCover,
                                                            contentDescription = playbackState.mixingNextTrack?.title ?: track.title,
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .alpha(mixCardAlpha)
                                                        )
                                                    }
                                                }
                                            }
                                            if (!lyricWhisper.isNullOrBlank()) {
                                                Spacer(modifier = Modifier.height(10.dp))
                                                LiquidGlassSurface(shape = CircleShape) {
                                                    IosEmojiText(
                                                        text = "“$lyricWhisper”",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    } else if (!lyricWhisper.isNullOrBlank()) {
                                        LiquidGlassSurface(
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(bottom = 12.dp)
                                        ) {
                                            IosEmojiText(
                                                text = "“$lyricWhisper”",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    // Interactive Reactive Nocty Critter Companion Buddy
                                    val critterDef = remember(activeCritterId) { CritterCatalog.findById(activeCritterId) }
                                    val hour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
                                    val isNight = hour >= 22 || hour < 5
                                    val (poseRes, isAnimatedWebp) = remember(
                                        activeCritterId,
                                        playbackState.isPlaying,
                                        playbackState.isBuffering,
                                        isNight,
                                        critterTapTick
                                    ) {
                                        CritterCatalog.resolvePoseDrawable(
                                            critterId = activeCritterId,
                                            isPlaying = playbackState.isPlaying,
                                            isBuffering = playbackState.isBuffering,
                                            isNight = isNight,
                                            tapEmotionTick = critterTapTick
                                        )
                                    }
                                    val stage = remember(dailyStreak) { CritterEvolutionStage.forStreak(dailyStreak) }
                                    LiquidGlassSurface(
                                        shape = CircleShape,
                                        hazeState = sheetBgHaze,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(bottom = 8.dp)
                                            .clickable { critterTapTick++ }
                                            .testTag("now_playing_critter_companion")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            NoctyCritterArtwork(
                                                resId = if (crittersAnimationEnabled) poseRes else critterDef.previewRes,
                                                isAnimatedWebp = crittersAnimationEnabled && isAnimatedWebp,
                                                contentDescription = critterDef.name,
                                                isDeluxeMythic = critterDef.pack == CritterPack.SECRET_DELUXE_3D,
                                                size = 34.dp
                                            )
                                            Column {
                                                Text(
                                                    text = critterDef.name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = if (isIndonesian) stage.labelId else stage.labelEn,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = TextUnit(9f, TextUnitType.Sp)
                                                    ),
                                                    color = Color.White.copy(alpha = 0.72f)
                                                )
                                            }
                                        }
                                    }

                                    // Frosted toggle pill for Kotak Kaca (28dp) <-> Full Bleed Immersive
                                    LiquidGlassSurface(
                                        shape = CircleShape,
                                        hazeState = sheetBgHaze,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(bottom = 8.dp)
                                            .clickable { isFullBleedArtwork = !isFullBleedArtwork }
                                            .testTag("artwork_style_toggle")
                                    ) {
                                        Text(
                                            text = if (isFullBleedArtwork) {
                                                strings.artworkFullBleedLabel
                                            } else {
                                                strings.artworkGlassCardLabel
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.90f),
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            NowPlayingViewMode.VINYL -> {
                                VinylTurntableStage(
                                    coverUrl = track.coverUrl,
                                    isPlaying = playbackState.isPlaying,
                                    playbackSpeed = playbackState.dspState.playbackSpeed,
                                    glowColor = playbackState.dominantColor,
                                    onTogglePlayPause = onTogglePlayPause
                                )
                            }

                            NowPlayingViewMode.OFFICIAL_MV -> {
                                val candidate = playbackState.mvCandidates.getOrNull(playbackState.activeMvIndex)
                                OfficialMvVideoStage(
                                    track = track,
                                    candidate = candidate,
                                    candidateIndex = playbackState.activeMvIndex,
                                    totalCandidates = playbackState.mvCandidates.size,
                                    isLoadingMv = playbackState.isLoadingMv,
                                    isAudioPlaying = playbackState.isPlaying,
                                    audioPositionMs = playbackState.positionMs,
                                    glowColor = playbackState.dominantColor,
                                    onCycleSource = onCycleMvSource,
                                    onAutoFallback = onCycleMvSource,
                                    onRetryLoad = onLoadMvStreams
                                )
                            }

                            NowPlayingViewMode.LYRICS -> {
                                SyncedLyricsStage(
                                    track = track,
                                    lyrics = lyrics,
                                    isLoading = lyricsLoading,
                                    isPlaying = playbackState.isPlaying,
                                    playbackSpeed = playbackState.dspState.playbackSpeed,
                                    positionMs = playbackState.positionMs,
                                    durationMs = safeDuration,
                                    offsetMs = lyricOffsetMs,
                                    accentColor = playbackState.dominantColor,
                                    onSeekTo = onSeekTo,
                                    onAdjustOffset = onAdjustLyricOffset,
                                    onResetOffset = onResetLyricOffset,
                                    onCloseLyrics = { viewMode = NowPlayingViewMode.ARTWORK },
                                    onOpenLyricCard = { quote -> lyricCardQuote = quote }
                                )
                            }

                            NowPlayingViewMode.CHORDS_LYRICS -> {
                                ChordLyricsStage(
                                    track = track,
                                    lyrics = lyrics,
                                    positionMs = playbackState.positionMs,
                                    offsetMs = lyricOffsetMs,
                                    onSeekTo = onSeekTo
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Track Info Row: Title + Animated Waveform | Artist | 1-line Lyric Preview | Quality Pill | Lyrics & Heart
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IosEmojiText(
                                text = track.title,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (colors.isDark) Color.White else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            AnimatedAudioWaveform(
                                isPlaying = playbackState.isPlaying,
                                barColor = if (colors.isDark) Color.White.copy(alpha = 0.92f) else colors.textPrimary,
                                modifier = Modifier.size(width = 22.dp, height = 14.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IosEmojiText(
                                text = track.artist,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (colors.isDark) Color.White.copy(alpha = 0.65f) else colors.textSecondary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenArtistProfile(track.artist) }
                                    .testTag("now_playing_artist_link")
                            )
                        }

                        if (copiedBanner) {
                            Text(
                                text = strings.linkCopiedLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = NoctyPalette.SuccessMint,
                                maxLines = 1
                            )
                        } else if (!playbackState.playbackError.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onRetryPlayback)
                                    .padding(vertical = 2.dp)
                                    .testTag("now_playing_error_retry")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Retry",
                                    tint = Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = playbackState.playbackError,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else if (playbackState.isConnecting || playbackState.isResolvingStream || !playbackState.relayStatusMessage.isNullOrBlank()) {
                            Text(
                                text = playbackState.relayStatusMessage ?: strings.resolvingStreamLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1
                            )
                        } else if (!activeLyricLine.isNullOrBlank()) {
                            IosEmojiText(
                                text = activeLyricLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        viewMode = if (viewMode == NowPlayingViewMode.LYRICS) {
                                            NowPlayingViewMode.ARTWORK
                                        } else {
                                            NowPlayingViewMode.LYRICS
                                        }
                                    }
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassSurface(
                            shape = CircleShape,
                            elevated = viewMode == NowPlayingViewMode.CHORDS_LYRICS,
                            accentBorderColor = if (viewMode == NowPlayingViewMode.CHORDS_LYRICS) colors.textPrimary.copy(alpha = 0.55f) else null,
                            modifier = Modifier
                                .size(38.dp)
                                .clickable {
                                    viewMode = if (viewMode == NowPlayingViewMode.CHORDS_LYRICS) {
                                        NowPlayingViewMode.ARTWORK
                                    } else {
                                        NowPlayingViewMode.CHORDS_LYRICS
                                    }
                                }
                                .testTag("now_playing_chords_toggle")
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = if (isIndonesian) "Chord & Lirik" else "Chords & Lyrics",
                                    tint = if (viewMode == NowPlayingViewMode.CHORDS_LYRICS) colors.textPrimary else colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        LiquidGlassSurface(
                            shape = CircleShape,
                            elevated = viewMode == NowPlayingViewMode.LYRICS,
                            accentBorderColor = if (viewMode == NowPlayingViewMode.LYRICS) colors.textPrimary.copy(alpha = 0.55f) else null,
                            modifier = Modifier
                                .size(38.dp)
                                .clickable {
                                    viewMode = if (viewMode == NowPlayingViewMode.LYRICS) {
                                        NowPlayingViewMode.ARTWORK
                                    } else {
                                        NowPlayingViewMode.LYRICS
                                    }
                                }
                                .testTag("now_playing_lyrics_toggle")
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.FormatQuote,
                                    contentDescription = strings.lyricsTab,
                                    tint = if (viewMode == NowPlayingViewMode.LYRICS) colors.textPrimary else colors.textSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { onToggleFavorite(track) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("now_playing_favorite")
                        ) {
                            Icon(
                                imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (track.isFavorite) NoctyPalette.PinkRefractive else colors.textPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val rateKhz = if (playbackState.streamSampleRateHz >= 1000) {
                        val khz = playbackState.streamSampleRateHz / 1000.0
                        if (khz % 1.0 == 0.0) "${khz.toInt()} kHz" else "${"%.1f".format(khz)} kHz"
                    } else "44.1 kHz"
                    val streamPrefix = when {
                        playbackState.activeStreamTier == AudioStreamTier.TIER1_LOCAL -> "Local • "
                        playbackState.isCurrentTrackCachedOffline ||
                            playbackState.activeStreamTier == AudioStreamTier.TIER2_OFFLINE_CACHE -> "Offline • "
                        else -> ""
                    }
                    val tierBadge = "$streamPrefix${playbackState.streamCodecLabel} • ${playbackState.resolvedBitrateKbps} kbps • $rateKhz"
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.10f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = tierBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Clean minimalist flat seek bar: thin translucent track, solid white progress, smooth round thumb
                NoctyGlassSlider(
                    value = sliderPosition,
                    onValueChange = {
                        isScrubbing = true
                        scrubValue = it
                    },
                    onValueChangeFinished = {
                        val targetMs = (scrubValue * safeDuration).toLong()
                        isScrubbing = false
                        onSeekTo(targetMs)
                    },
                    activeColor = Color.White,
                    trackHeight = 4.dp,
                    showThumb = true,
                    isCapsuleScrubber = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("now_playing_slider")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val displayedMs = if (isScrubbing) (scrubValue * safeDuration).toLong() else playbackState.positionMs
                    Text(
                        text = formatDurationMs(displayedMs),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary
                    )

                    val mixShimmerTransition = rememberInfiniteTransition(label = "mixBadgeShimmer")
                    val mixGlowAlpha by mixShimmerTransition.animateFloat(
                        initialValue = 0.45f,
                        targetValue = 0.95f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(900, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "mixGlowAlpha"
                    )
                    val qualityShortLabel = when (playbackState.audioQuality) {
                        AudioQuality.STANDARD -> "AAC"
                        AudioQuality.HIGH -> "320 kbps"
                        AudioQuality.LOSSLESS -> "Lossless"
                    }
                    AnimatedContent(
                        targetState = playbackState.isMixing,
                        label = "qualityToMixingMorph"
                    ) { mixingNow ->
                        Surface(
                            shape = CircleShape,
                            color = if (mixingNow) {
                                Color(0x440A84FF)
                            } else {
                                Color.White.copy(alpha = 0.11f)
                            },
                            border = BorderStroke(
                                width = if (mixingNow) 1.dp else 0.8.dp,
                                color = if (mixingNow) {
                                    Color(0xFF40C8FF).copy(alpha = mixGlowAlpha)
                                } else {
                                    Color.White.copy(alpha = 0.22f)
                                }
                            ),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    controlPanelInitialSection = 1
                                    showControlPanelSheet = true
                                }
                                .testTag("now_playing_quality_mixing_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (mixingNow) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = Color(0xFF8BE2FF),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = if (mixingNow) "Mixing" else qualityShortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = if (mixingNow) FontWeight.Bold else FontWeight.SemiBold
                                    ),
                                    color = if (mixingNow) Color.White else colors.textPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Text(
                        text = formatDurationMs(safeDuration),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary
                    )
                }

                if (radioDjRoast != null) {
                    val djComment = if (isIndonesian) {
                        if (radioDjRoast.isSpicy) radioDjRoast.spicyCommentaryId else radioDjRoast.commentaryId
                    } else {
                        if (radioDjRoast.isSpicy) radioDjRoast.spicyCommentaryEn else radioDjRoast.commentaryEn
                    }
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(14.dp),
                        accentBorderColor = NoctyPalette.AuroraViolet.copy(alpha = 0.42f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .testTag("now_playing_radio_dj_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IosEmojiText(
                                    text = "${radioDjRoast.emoji} ${if (isIndonesian) radioDjRoast.headlineId else radioDjRoast.headlineEn}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = NoctyPalette.CyanPrism,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${radioDjRoast.repeatCount}x",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = colors.textSecondary
                                )
                            }
                            IosEmojiText(
                                text = djComment,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp
                                ),
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable(onClick = onDismissRadioDj)
                                        .testTag("radio_dj_continue_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.pillBackground
                                    ) {
                                        Text(
                                            text = if (isIndonesian) "Lanjut Dengar" else "Keep Listening",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable(onClick = onMakeRadioDjSpicy)
                                        .testTag("radio_dj_spicy_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (radioDjRoast.isSpicy) {
                                            Color(0xFFFF453A).copy(alpha = 0.25f)
                                        } else {
                                            NoctyPalette.AuroraViolet.copy(alpha = 0.22f)
                                        }
                                    ) {
                                        IosEmojiText(
                                            text = if (isIndonesian) "Roast Pedas 🔥" else "Spicy Roast 🔥",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable { onShareRadioDjCard(radioDjRoast) }
                                        .testTag("radio_dj_share_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = NoctyPalette.CyanPrism.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = if (isIndonesian) "Kartu 9:16" else "9:16 Card",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                RadioDjLiveSubtitleCapsule(
                    state = radioDjBroadcastState,
                    isIndonesian = isIndonesian,
                    hazeState = sheetBgHaze,
                    onStopBroadcast = onStopRadioDjBroadcast
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Transport Controls: AI/Vibe | Shuffle | Prev | Big White Play/Pause | Next | Repeat
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onVibeShuffle,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_vibe_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = strings.vibeShuffle,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playbackState.shuffleEnabled) colors.textPrimary else colors.textSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    IconButton(
                        onClick = onSkipPrevious,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_prev")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    val showLoadingSpinner = (playbackState.isBuffering ||
                        playbackState.isResolvingStream ||
                        playbackState.isConnecting) && playbackState.playbackError == null
                    Surface(
                        shape = CircleShape,
                        color = if (colors.isDark) Color.White else Color(0xFF1C1C1E),
                        shadowElevation = 16.dp,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (!playbackState.playbackError.isNullOrBlank()) {
                                    onRetryPlayback()
                                } else {
                                    onTogglePlayPause()
                                }
                            }
                            .testTag("now_playing_play_pause")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (showLoadingSpinner) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(26.dp),
                                    strokeWidth = 2.8.dp,
                                    color = if (colors.isDark) Color.Black else Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = when {
                                        !playbackState.playbackError.isNullOrBlank() -> Icons.Rounded.Refresh
                                        playbackState.isPlaying -> Icons.Rounded.Pause
                                        else -> Icons.Rounded.PlayArrow
                                    },
                                    contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                    tint = if (colors.isDark) Color.Black else Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_next")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (playbackState.repeatMode == NoctyRepeatMode.ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            },
                            contentDescription = "Repeat",
                            tint = if (playbackState.repeatMode != NoctyRepeatMode.OFF) {
                                colors.textPrimary
                            } else colors.textSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Bottom Frosted Pills: `+ Nocty Studio` + Sleep Timer Capsule
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassSurface(
                        shape = CircleShape,
                        elevated = true,
                        hazeState = sheetBgHaze,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                controlPanelInitialSection = 0
                                showControlPanelSheet = true
                            }
                            .testTag("now_playing_studio_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.studioTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                        }
                    }

                    val timerActive = playbackState.sleepTimerRemainingSec != null || playbackState.sleepTimerEndOfTrack
                    val timerLabel = when {
                        playbackState.sleepTimerEndOfTrack -> if (strings.language == NoctyLanguage.INDONESIAN) "Akhir Lagu" else "End Track"
                        playbackState.sleepTimerRemainingSec != null -> {
                            val sec = playbackState.sleepTimerRemainingSec
                            "${sec / 60}:${(sec % 60).toString().padStart(2, '0')}"
                        }
                        else -> if (strings.language == NoctyLanguage.INDONESIAN) "Timer" else "Timer"
                    }
                    LiquidGlassSurface(
                        shape = CircleShape,
                        elevated = timerActive,
                        hazeState = sheetBgHaze,
                        accentBorderColor = if (timerActive) playbackState.dominantColor.copy(alpha = 0.72f) else null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                controlPanelInitialSection = 2
                                showControlPanelSheet = true
                            }
                            .testTag("now_playing_sleep_timer_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = strings.sleepTimerTitle,
                                tint = if (timerActive) playbackState.dominantColor else colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = timerLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = if (timerActive) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (timerActive) colors.textPrimary else colors.textSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                RadioDjControlsCapsuleRow(
                    aiRadioDjEnabled = aiRadioDjEnabled,
                    broadcastState = radioDjBroadcastState,
                    isIndonesian = isIndonesian,
                    hazeState = sheetBgHaze,
                    onToggleAiRadioDj = onToggleAiRadioDj,
                    onTriggerMiniPodcast = onTriggerMiniPodcast
                )
            }
        }

        // Zen Focus Distraction-Free Overlay
        if (showZenFocus) {
            ZenFocusOverlay(
                track = track,
                isPlaying = playbackState.isPlaying,
                activeLyric = activeLyricLine ?: lyricWhisper,
                dominantColor = playbackState.dominantColor,
                secondaryColor = playbackState.secondaryGlowColor,
                onTogglePlayPause = onTogglePlayPause,
                onDismiss = { showZenFocus = false }
            )
        }
    }

    if (showControlPanelSheet) {
        ControlPanelGlassSheet(
            initialTab = controlPanelInitialSection,
            track = track,
            dspState = playbackState.dspState,
            currentQuality = playbackState.audioQuality,
            currentTransitionMode = playbackState.transitionMode,
            crossfadeSeconds = playbackState.crossfadeSeconds,
            sleepTimerRemainingSec = playbackState.sleepTimerRemainingSec,
            sleepTimerEndOfTrack = playbackState.sleepTimerEndOfTrack,
            activeStreamTier = playbackState.activeStreamTier,
            mvCount = playbackState.mvCandidates.size,
            onDismiss = { showControlPanelSheet = false },
            onApplyPreset = onApplyEqPreset,
            onUpdateBand = onUpdateEqBand,
            onSetBassBoost = onSetBassBoost,
            onSetReverbPreset = onSetReverbPreset,
            onSetSpeed = onSetPlaybackSpeed,
            onSetPitchLock = onSetPitchLock,
            onApplyStudioPreset = onApplyStudioPreset,
            onSetLoudnessGain = onSetLoudnessGain,
            onSelectQuality = onSetAudioQuality,
            onSelectTransitionMode = onSelectTransitionMode,
            onCrossfadeSecondsChange = onCrossfadeSecondsChange,
            onSetSleepTimer = onSetSleepTimer,
            onOpenAmbientZen = {
                showControlPanelSheet = false
                showZenFocus = true
            },
            onSwitchMvSource = {
                viewMode = NowPlayingViewMode.OFFICIAL_MV
                onCycleMvSource()
                showControlPanelSheet = false
            },
            onOpenSlipNocty = {
                showControlPanelSheet = false
                onOpenSlipNocty()
            },
            onCopyTrackLink = {
                copyTrackLinkToClipboard(context, track)
                copiedBanner = true
                showControlPanelSheet = false
            },
            onVibeShuffle = {
                onVibeShuffle()
                showControlPanelSheet = false
            },
            onCycleSpeedMood = {
                val curSpeed = playbackState.dspState.playbackSpeed
                when {
                    kotlin.math.abs(curSpeed - 1.0f) < 0.05f -> onApplyStudioPreset("slowed_reverb")
                    curSpeed < 0.95f -> onApplyStudioPreset("sped_up")
                    curSpeed in 1.15f..1.23f -> onApplyStudioPreset("nightcore")
                    else -> onApplyStudioPreset("normal")
                }
            },
            onOpenIslandSettings = {
                showControlPanelSheet = false
                onOpenIslandSettings()
            },
            onOpenTwin = {
                showControlPanelSheet = false
                onOpenTwin()
            },
            onOpenAmbientClock = {
                showControlPanelSheet = false
                onOpenAmbientClock()
            }
        )
    }

    if (showMoreMenuSheet) {
        val moreSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isCached = playbackState.isCurrentTrackCachedOffline || downloadStatus == TrackDownloadStatus.COMPLETED
        val isDownloading = downloadStatus == TrackDownloadStatus.DOWNLOADING || downloadStatus == TrackDownloadStatus.QUEUED

        ModalBottomSheet(
            onDismissRequest = { showMoreMenuSheet = false },
            sheetState = moreSheetState,
            containerColor = if (colors.isDark) Color(0xF2101116) else Color(0xF8F7F9FC),
            scrimColor = Color.Black.copy(alpha = 0.62f),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(track.title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    IconButton(onClick = { showMoreMenuSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = colors.textPrimary)
                    }
                }

                if (!track.isLocalAudio) {
                    MoreMenuGlassRow(
                        icon = if (isCached) Icons.Rounded.CloudDone else Icons.Rounded.DownloadForOffline,
                        label = when {
                            isDownloading -> strings.downloadingLabel
                            isCached -> strings.downloadedLabel
                            else -> strings.downloadOfflineLabel
                        },
                        accent = NoctyPalette.SuccessMint,
                        onClick = {
                            if (!isCached && !isDownloading) onDownloadOffline(track)
                            showMoreMenuSheet = false
                        }
                    )
                }
                MoreMenuGlassRow(
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    label = strings.addToPlaylist,
                    onClick = {
                        showMoreMenuSheet = false
                        showPlaylistPicker = true
                    }
                )
                MoreMenuGlassRow(
                    icon = Icons.Rounded.AutoAwesome,
                    label = strings.lyricCardTitle,
                    onClick = {
                        showMoreMenuSheet = false
                        lyricCardQuote = lyrics.firstOrNull()?.text ?: lyricWhisper ?: "${track.title} — ${track.artist}"
                    }
                )
                MoreMenuGlassRow(
                    icon = Icons.Rounded.Tune,
                    label = strings.controlPanelTitle,
                    onClick = {
                        showMoreMenuSheet = false
                        controlPanelInitialSection = 0
                        showControlPanelSheet = true
                    }
                )
                MoreMenuGlassRow(
                    icon = Icons.Rounded.ContentCopy,
                    label = strings.copyLink,
                    onClick = {
                        copyTrackLinkToClipboard(context, track)
                        copiedBanner = true
                        showMoreMenuSheet = false
                    }
                )
                MoreMenuGlassRow(
                    icon = Icons.Rounded.SelfImprovement,
                    label = strings.studioTitle,
                    onClick = {
                        showMoreMenuSheet = false
                        onOpenStudio()
                    }
                )
            }
        }
    }

    lyricCardQuote?.let { quote ->
        LyricCardGeneratorGlassSheet(
            track = track,
            initialQuote = quote,
            dominantColor = playbackState.dominantColor,
            secondaryColor = playbackState.secondaryGlowColor,
            onDismiss = { lyricCardQuote = null }
        )
    }

    if (showPlaylistPicker) {
        PlaylistPickerGlassSheet(
            playlists = playlists,
            onSelectPlaylist = { plId ->
                onAddToPlaylist(plId, track)
                showPlaylistPicker = false
            },
            onCreatePlaylist = { name ->
                onCreatePlaylistWithTrack(name, track)
                showPlaylistPicker = false
            },
            onDismiss = { showPlaylistPicker = false }
        )
    }

    if (showQueueSheet) {
        val queueSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var moodSelectorExpanded by remember { mutableStateOf(false) }
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            sheetState = queueSheetState,
            containerColor = if (colors.isDark) Color(0xF0111217) else Color(0xF8F7F9FC),
            scrimColor = Color.Black.copy(alpha = 0.62f),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = strings.upNextQueue,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                UpNextSmartMoodSection(
                    moodState = moodContextState,
                    isMoodRadioActive = playbackState.isMoodRadioActive,
                    isRefreshingQueue = playbackState.isRadioRefreshing,
                    expanded = moodSelectorExpanded,
                    onToggleExpanded = { moodSelectorExpanded = !moodSelectorExpanded },
                    onSelectMood = { selectedMood ->
                        onSelectMoodOverride(selectedMood)
                        moodSelectorExpanded = false
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(playbackState.queue, key = { idx, t -> "${t.id}_$idx" }) { _, item ->
                        val isCur = item.id == track.id
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            elevated = isCur,
                            accentBorderColor = if (isCur) colors.textPrimary.copy(alpha = 0.45f) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectTrackFromQueue(item)
                                    showQueueSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NoctyCoverArt(
                                    coverUrl = item.coverUrl,
                                    contentDescription = item.title,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.artist,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isCur) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun copyTrackLinkToClipboard(context: Context, track: Track) {
    runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val link = "https://nocty.app/track/${track.id}?title=${java.net.URLEncoder.encode(track.title, "UTF-8")}"
        clipboard?.setPrimaryClip(ClipData.newPlainText("NOCTY Track", "${track.title} — ${track.artist}\n$link"))
    }
}

@Composable
private fun MoreMenuGlassRow(
    icon: ImageVector,
    label: String,
    accent: Color? = null,
    onClick: () -> Unit
) {
    val colors = NoctyTheme.colors
    var pressed by remember { mutableStateOf(false) }
    val rowScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "moreMenuRowSpring"
    )
    LiquidGlassSurface(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .scale(rowScale)
            .clickable {
                pressed = true
                onClick()
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent ?: colors.textPrimary, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        }
    }
}

@Composable
private fun OfficialMvVideoStage(
    track: Track,
    candidate: MvStreamCandidate?,
    candidateIndex: Int,
    totalCandidates: Int,
    isLoadingMv: Boolean,
    isAudioPlaying: Boolean,
    audioPositionMs: Long,
    glowColor: Color,
    onCycleSource: () -> Unit,
    onAutoFallback: () -> Unit,
    onRetryLoad: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val context = LocalContext.current
    var autoFallbackCount by remember(track.id) { mutableIntStateOf(0) }
    val latestTotal by rememberUpdatedState(totalCandidates)
    val latestOnAutoFallback by rememberUpdatedState(onAutoFallback)

    val videoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    DisposableEffect(videoPlayer, track.id) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                android.util.Log.e("NOCTY_PLAYER", "code=${error.errorCodeName} cause=${error.cause?.javaClass?.simpleName}: ${error.cause?.message}", error)
                if (latestTotal > 1 && autoFallbackCount < latestTotal - 1) {
                    autoFallbackCount += 1
                    latestOnAutoFallback()
                }
            }
        }
        videoPlayer.addListener(listener)
        onDispose {
            runCatching {
                videoPlayer.removeListener(listener)
                videoPlayer.stop()
                videoPlayer.release()
            }
        }
    }

    LaunchedEffect(candidate?.url) {
        val url = candidate?.url
        if (!url.isNullOrBlank()) {
            runCatching {
                videoPlayer.setMediaItem(MediaItem.fromUri(url))
                videoPlayer.prepare()
                if (audioPositionMs > 0L) {
                    videoPlayer.seekTo(audioPositionMs)
                }
                videoPlayer.playWhenReady = isAudioPlaying
            }
        } else {
            runCatching { videoPlayer.stop() }
        }
    }

    LaunchedEffect(audioPositionMs, isAudioPlaying, candidate?.url) {
        if (candidate != null) {
            runCatching {
                videoPlayer.playWhenReady = isAudioPlaying
                val vidDur = videoPlayer.duration
                if (videoPlayer.playbackState == Player.STATE_READY && vidDur > 0L) {
                    val targetPos = audioPositionMs.coerceIn(0L, (vidDur - 400L).coerceAtLeast(0L))
                    if (kotlin.math.abs(videoPlayer.currentPosition - targetPos) > 1_200L) {
                        videoPlayer.seekTo(targetPos)
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .aspectRatio(1.28f)
            .shadow(
                elevation = 28.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = glowColor,
                spotColor = glowColor
            )
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFF0A0A0E))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(28.dp))
            .testTag("now_playing_mv_stage"),
        contentAlignment = Alignment.Center
    ) {
        if (candidate != null) {
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        videoPlayer.setVideoTextureView(this)
                    }
                },
                update = { textureView ->
                    videoPlayer.setVideoTextureView(textureView)
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            NoctyCoverArt(
                coverUrl = track.coverUrl,
                contentDescription = track.title,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.32f)
                    .blur(18.dp)
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                if (isLoadingMv) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                    Text(
                        text = strings.mvLoadingLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                } else {
                    Icon(Icons.Rounded.MusicVideo, contentDescription = null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(34.dp))
                    Text(
                        text = strings.mvUnavailableLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onRetryLoad)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Text(strings.retryLoad, style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }
                }
            }
        }

        // Top overlay pills inside MV glass card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f))
            ) {
                Text(
                    text = if (candidate != null) {
                        "MV ${candidateIndex + 1}/${totalCandidates.coerceAtLeast(1)} • ${candidate.qualityLabel}"
                    } else {
                        strings.officialMvTab
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            if (totalCandidates > 1 || candidate != null) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.62f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onCycleSource)
                        .testTag("mv_switch_source_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                        Text(strings.switchMvSource, style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingAmbientBackdrop(
    coverUrl: String?,
    primaryGlow: Color,
    secondaryGlow: Color,
    tertiaryGlow: Color,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    val baseColor = if (colors.isDark) Color(0xFF050507) else colors.canvas

    val animPrimary by animateColorAsState(
        targetValue = primaryGlow,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "npPrimaryGlow"
    )
    val animSecondary by animateColorAsState(
        targetValue = secondaryGlow,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "npSecondaryGlow"
    )
    val animTertiary by animateColorAsState(
        targetValue = tertiaryGlow,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "npTertiaryGlow"
    )

    val driftTransition = rememberInfiniteTransition(label = "npAmbientDrift")
    val phase by driftTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * kotlin.math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "npAmbientPhase"
    )
    val breathe by driftTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "npAmbientBreathe"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        if (!coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (colors.isDark) 0.24f else 0.14f)
                    .blur(64.dp)
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            val maxDim = kotlin.math.max(size.width, size.height)
            val amp = if (isPlaying) 0.09f else 0.03f
            val scale = if (isPlaying) breathe else 0.98f

            val topOrbCenter = Offset(
                x = size.width * (0.30f + kotlin.math.cos(phase) * amp),
                y = size.height * (0.24f + kotlin.math.sin(phase) * amp)
            )
            val midOrbCenter = Offset(
                x = size.width * (0.76f - kotlin.math.sin(phase * 0.85f) * amp),
                y = size.height * (0.42f + kotlin.math.cos(phase * 0.75f) * amp)
            )
            val lowOrbCenter = Offset(
                x = size.width * (0.64f + kotlin.math.sin(phase * 1.1f) * amp),
                y = size.height * (0.80f - kotlin.math.cos(phase) * amp)
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animPrimary.copy(alpha = if (colors.isDark) 0.42f else 0.28f),
                        animPrimary.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
                        Color.Transparent
                    ),
                    center = topOrbCenter,
                    radius = maxDim * 0.66f * scale
                ),
                center = topOrbCenter,
                radius = maxDim * 0.66f * scale
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animSecondary.copy(alpha = if (colors.isDark) 0.28f else 0.18f),
                        Color.Transparent
                    ),
                    center = midOrbCenter,
                    radius = maxDim * 0.56f * scale
                ),
                center = midOrbCenter,
                radius = maxDim * 0.56f * scale
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animTertiary.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                        Color.Transparent
                    ),
                    center = lowOrbCenter,
                    radius = maxDim * 0.52f
                ),
                center = lowOrbCenter,
                radius = maxDim * 0.52f
            )

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        baseColor.copy(alpha = if (colors.isDark) 0.62f else 0.42f),
                        baseColor
                    )
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ControlPanelGlassSheet(
    initialTab: Int,
    track: Track,
    dspState: AudioDspState,
    currentQuality: AudioQuality,
    currentTransitionMode: TransitionMode = TransitionMode.AUTOMIX,
    crossfadeSeconds: Int = 3,
    sleepTimerRemainingSec: Int?,
    sleepTimerEndOfTrack: Boolean,
    activeStreamTier: AudioStreamTier?,
    mvCount: Int,
    onDismiss: () -> Unit,
    onApplyPreset: (EqPreset) -> Unit,
    onUpdateBand: (Int, Float) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onSetReverbPreset: (Int) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetPitchLock: (Boolean) -> Unit,
    onApplyStudioPreset: (String) -> Unit,
    onSetLoudnessGain: (Int) -> Unit,
    onSelectQuality: (AudioQuality) -> Unit,
    onSelectTransitionMode: (TransitionMode) -> Unit = {},
    onCrossfadeSecondsChange: (Int) -> Unit = {},
    onSetSleepTimer: (Int?, Boolean) -> Unit,
    onOpenAmbientZen: () -> Unit,
    onSwitchMvSource: () -> Unit,
    onOpenSlipNocty: () -> Unit,
    onCopyTrackLink: () -> Unit,
    onVibeShuffle: () -> Unit,
    onCycleSpeedMood: () -> Unit,
    onOpenIslandSettings: () -> Unit,
    onOpenTwin: () -> Unit,
    onOpenAmbientClock: () -> Unit = {}
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeSection by remember(initialTab) { mutableIntStateOf(initialTab) }
    val freqLabels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
    val reverbLabels = listOf("Off", "Small Room", "Medium Hall", "Large Hall", "Plate", "Studio", "Cathedral")
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    val maxMusicVolume = remember(audioManager) {
        (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
    }
    var touchVolume by remember {
        mutableFloatStateOf(
            (audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 8).toFloat() / maxMusicVolume.toFloat()
        )
    }
    val activeOutputName = remember(audioManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && audioManager != null) {
            val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val bt = outputs.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
            }
            val wired = outputs.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET
            }
            when {
                bt != null -> bt.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
                wired != null -> wired.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Wired / USB Audio"
                else -> if (isIndo) "Speaker Perangkat" else "Device Speaker"
            }
        } else {
            if (isIndo) "Speaker Perangkat" else "Device Speaker"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xF2101116) else Color(0xF8F7F9FC),
        scrimColor = Color.Black.copy(alpha = 0.62f),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.controlPanelTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = activeStreamTier?.let { if (isIndo) it.labelId else it.labelEn }
                            ?: "${track.title} • ${track.artist}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = colors.textPrimary)
                }
            }

            // Segmented iOS Glass Tabs
            LiquidGlassSurface(shape = CircleShape, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        0 to "EQ & DSP",
                        1 to strings.audioQualityTitle,
                        2 to "Timer"
                    ).forEach { (idx, title) ->
                        val selected = activeSection == idx
                        Surface(
                            shape = CircleShape,
                            color = if (selected) colors.lensFill else Color.Transparent,
                            border = if (selected) BorderStroke(1.dp, colors.lensBorder) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable { activeSection = idx }
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) colors.textPrimary else colors.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp)
                            )
                        }
                    }
                }
            }

            // Touch Volume + Audio Output + Listen Together Quick Glass Bar
            LiquidGlassSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = "Volume",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        NoctyGlassSlider(
                            value = touchVolume,
                            onValueChange = { frac ->
                                touchVolume = frac.coerceIn(0f, 1f)
                                val targetVol = (touchVolume * maxMusicVolume).toInt().coerceIn(0, maxMusicVolume)
                                runCatching {
                                    audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                }
                            },
                            valueRange = 0f..1f,
                            activeColor = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(touchVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = colors.textSecondary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(0.8.dp, colors.glassBorderMid),
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable {
                                    val outputIntent = Intent("com.android.settings.panel.action.MEDIA_OUTPUT").apply {
                                        putExtra("com.android.settings.panel.extra.PACKAGE_NAME", context.packageName)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    val launched = runCatching { context.startActivity(outputIntent) }.isSuccess
                                    if (!launched) {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                }
                                .testTag("control_sheet_output_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SpeakerGroup,
                                    contentDescription = null,
                                    tint = NoctyPalette.CyanPrism,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = activeOutputName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = NoctyPalette.PinkRefractive.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, NoctyPalette.PinkRefractive.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onOpenTwin)
                                .testTag("control_sheet_listen_together_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Group,
                                    contentDescription = null,
                                    tint = NoctyPalette.PinkRefractive,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isIndo) "Dengar Bersama" else "Listen Together",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = activeSection,
                transitionSpec = {
                    val spec = spring<Float>(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                    (fadeIn(spec) + scaleIn(initialScale = 0.96f, animationSpec = spec)) togetherWith
                        (fadeOut(spec) + scaleOut(targetScale = 0.96f, animationSpec = spec))
                },
                label = "controlPanelTabSpring"
            ) { sectionIdx ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (sectionIdx) {
                    0 -> {
                        // Quick EQ Presets (`Datar`, `Bass Kuat`, `Treble`, `Vokal`)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                EqPreset.FLAT to strings.eqFlatLabel,
                                EqPreset.BASS_BOOST to strings.eqBassHeavyLabel,
                                EqPreset.ELECTRONIC to strings.eqTrebleLabel,
                                EqPreset.VOCAL_CLARITY to strings.eqVocalLabel
                            ).forEach { (preset, label) ->
                                val selected = dspState.preset == preset
                                NoctyGlassChip(
                                    selected = selected,
                                    label = label,
                                    onClick = { onApplyPreset(preset) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Interactive 5-Band Vertical Capsule Equalizer
                        LiquidGlassSurface(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                freqLabels.forEachIndexed { idx, freq ->
                                    val db = dspState.bandsDb.getOrElse(idx) { 0f }
                                    VerticalEqCapsule(
                                        frequencyLabel = freq,
                                        dbValue = db,
                                        onDbChange = { next -> onUpdateBand(idx, next) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Bass / Vocal / Treble Glass Sliders
                        LiquidGlassSurface(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(strings.eqSliderBass, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                                    Text("${dspState.bassBoostStrength / 10}%", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                                }
                                NoctyGlassSlider(
                                    value = dspState.bassBoostStrength.toFloat(),
                                    onValueChange = { onSetBassBoost(it.toInt()) },
                                    valueRange = 0f..1000f,
                                    activeColor = Color.White
                                )

                                val vocalDb = dspState.bandsDb.getOrElse(2) { 0f }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(strings.eqSliderVocal, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                                    Text("${if (vocalDb >= 0) "+" else ""}${"%.1f".format(vocalDb)} dB", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                }
                                NoctyGlassSlider(
                                    value = vocalDb,
                                    onValueChange = { onUpdateBand(2, it) },
                                    valueRange = -12f..12f,
                                    activeColor = Color.White
                                )

                                val trebleDb = dspState.bandsDb.getOrElse(4) { 0f }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(strings.eqSliderTreble, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                                    Text("${if (trebleDb >= 0) "+" else ""}${"%.1f".format(trebleDb)} dB", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                }
                                NoctyGlassSlider(
                                    value = trebleDb,
                                    onValueChange = { onUpdateBand(4, it) },
                                    valueRange = -12f..12f,
                                    activeColor = Color.White
                                )
                            }
                        }

                        // 2-Column Glass Action Cards Grid (Auvalys 8-Card Panel)
                        val isSlowedMode = dspState.playbackSpeed < 0.90f && dspState.reverbPreset > 0
                        val isNightcoreMode = dspState.playbackSpeed >= 1.24f && !dspState.pitchLock
                        val isSpedUpMode = dspState.playbackSpeed in 1.15f..1.23f && !dspState.pitchLock
                        val isNormalMode = !isSlowedMode && !isSpedUpMode && !isNightcoreMode
                        val speedStatus = when {
                            isSlowedMode -> "Slowed + Reverb"
                            isSpedUpMode -> "Sped Up 1.2x"
                            isNightcoreMode -> "Nightcore 1.25x"
                            else -> "Normal 1.0x"
                        }
                        val gridCards = listOf(
                            Triple(Icons.Rounded.SelfImprovement, "Ambient / Zen", strings.zenFocusSubtitle) to onOpenAmbientZen,
                            Triple(Icons.Rounded.MusicVideo, strings.switchMvSource, if (mvCount > 0) "$mvCount sumber tersedia" else strings.officialMvTab) to onSwitchMvSource,
                            Triple(Icons.Rounded.ReceiptLong, strings.slipNocty, strings.profileOpenSlipButton) to onOpenSlipNocty,
                            Triple(Icons.Rounded.ContentCopy, strings.copyLink, "nocty.app/track") to onCopyTrackLink,
                            Triple(Icons.Rounded.AutoAwesome, strings.vibeShuffle, "Smart queue mix") to onVibeShuffle,
                            Triple(Icons.Rounded.Speed, strings.speedAndPitchLabel, speedStatus) to onCycleSpeedMood,
                            Triple(Icons.Rounded.NotificationsActive, strings.openIslandSettingsLabel, if (isIndo) "Notifikasi & Layar Kunci" else "Media & Lock Screen") to onOpenIslandSettings,
                            Triple(Icons.Rounded.Group, strings.twinTitle, strings.twinSubtitle) to onOpenTwin
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            gridCards.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { (meta, action) ->
                                        val (icon, title, sub) = meta
                                        LiquidGlassSurface(
                                            shape = RoundedCornerShape(18.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable(onClick = action)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(20.dp))
                                                Text(
                                                    text = title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = colors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = sub,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Real Speed & Pitch Presets (`Normal 1.0x`, `Slowed + Reverb`, `Sped Up 1.2x`, `Nightcore 1.25x`)
                        Text(strings.speedAndPitchLabel, style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple("normal", "Normal 1.0x", isNormalMode),
                                Triple("slowed_reverb", "Slowed + Reverb", isSlowedMode),
                                Triple("sped_up", "Sped Up 1.2x", isSpedUpMode),
                                Triple("nightcore", "Nightcore 1.25x", isNightcoreMode)
                            ).forEach { (key, label, active) ->
                                NoctyGlassChip(
                                    selected = active,
                                    label = label,
                                    onClick = { onApplyStudioPreset(key) },
                                    modifier = Modifier.testTag("sheet_speed_mode_$key")
                                )
                            }
                        }

                        Text(strings.studioReverbLabel, style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            reverbLabels.forEachIndexed { idx, name ->
                                NoctyGlassChip(
                                    selected = dspState.reverbPreset == idx,
                                    label = name,
                                    onClick = { onSetReverbPreset(idx) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.loudnessBoostLabel, style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                            Text(
                                text = "+${"%.1f".format(dspState.loudnessGainMb / 100f)} dB",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary
                            )
                        }
                        NoctyGlassSlider(
                            value = dspState.loudnessGainMb.toFloat(),
                            onValueChange = { onSetLoudnessGain(it.toInt()) },
                            valueRange = 0f..1500f
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.playbackSpeedLabel, style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                            Text(
                                text = "${"%.2f".format(dspState.playbackSpeed)}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary
                            )
                        }
                        NoctyGlassSlider(
                            value = dspState.playbackSpeed,
                            onValueChange = onSetSpeed,
                            valueRange = 0.5f..2.0f
                        )

                        LiquidGlassSurface(shape = RoundedCornerShape(18.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.pitchLockLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                NoctyGlassSwitch(checked = dspState.pitchLock, onCheckedChange = onSetPitchLock)
                            }
                        }
                    }

                    1 -> {
                        AudioQuality.entries.forEach { q ->
                            val selected = q == currentQuality
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                elevated = selected,
                                accentBorderColor = if (selected) colors.textPrimary.copy(alpha = 0.55f) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectQuality(q) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isIndo) q.labelId else q.labelEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isIndo) "Mode Transisi DJ (Dual-Deck)" else "DJ Transition Mode (Dual-Deck)",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                        TransitionMode.entries.forEach { mode ->
                            val selected = mode == currentTransitionMode
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(18.dp),
                                elevated = selected,
                                accentBorderColor = if (selected) Color(0xFF34C759).copy(alpha = 0.6f) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectTransitionMode(mode) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isIndo) mode.labelId else mode.labelEn,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = if (isIndo) mode.descId else mode.descEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF34C759),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (currentTransitionMode == TransitionMode.CROSSFADE) {
                            LiquidGlassSurface(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (isIndo) "Durasi Crossfade" else "Crossfade Duration",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "${crossfadeSeconds}s",
                                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                            color = Color(0xFF34C759)
                                        )
                                    }
                                    NoctyGlassSlider(
                                        value = crossfadeSeconds.toFloat(),
                                        onValueChange = { onCrossfadeSecondsChange(it.toInt().coerceIn(1, 12)) },
                                        valueRange = 1f..12f,
                                        activeColor = Color(0xFF34C759)
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        var customMinutes by remember { mutableIntStateOf(25) }
                        Text(
                            text = strings.sleepTimerTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        if (sleepTimerEndOfTrack) {
                            Text(
                                text = if (isIndo) "Berhenti saat lagu ini selesai" else "Stops at the end of this track",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.accent
                            )
                        } else if (sleepTimerRemainingSec != null) {
                            Text(
                                text = "${sleepTimerRemainingSec / 60}m ${sleepTimerRemainingSec % 60}s",
                                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                color = colors.textPrimary
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(10, 15, 30, 45, 60).forEach { mins ->
                                NoctyGlassChip(
                                    selected = false,
                                    label = "$mins ${if (isIndo) "menit" else "min"}",
                                    onClick = {
                                        onSetSleepTimer(mins, false)
                                        onDismiss()
                                    }
                                )
                            }
                            NoctyGlassChip(
                                selected = sleepTimerEndOfTrack,
                                label = if (isIndo) "Akhir Lagu" else "End of Track",
                                onClick = {
                                    onSetSleepTimer(null, true)
                                    onDismiss()
                                }
                            )
                        }
                        LiquidGlassSurface(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isIndo) "Durasi Kustom" else "Custom Duration",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.textSecondary
                                    )
                                    Text(
                                        text = "$customMinutes ${if (isIndo) "menit" else "min"}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        color = colors.textPrimary
                                    )
                                }
                                NoctyGlassSlider(
                                    value = customMinutes.toFloat(),
                                    onValueChange = { customMinutes = it.toInt().coerceIn(5, 180) },
                                    valueRange = 5f..180f,
                                    activeColor = colors.accent
                                )
                                Button(
                                    onClick = {
                                        onSetSleepTimer(customMinutes, false)
                                        onDismiss()
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sleep_timer_custom_start")
                                ) {
                                    Text(
                                        text = if (isIndo) "Atur Timer ($customMinutes Menit)" else "Start Timer ($customMinutes Min)",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        if (sleepTimerRemainingSec != null || sleepTimerEndOfTrack) {
                            TextButton(
                                onClick = {
                                    onSetSleepTimer(null, false)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sleep_timer_cancel_button")
                            ) {
                                Text(strings.sleepTimerOff, color = NoctyPalette.ErrorRose)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            accentBorderColor = colors.accent.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenAmbientClock)
                                .testTag("sleep_timer_open_ambient_clock")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WbTwilight,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isIndo) "Mode Ambient & Layar Malam" else "Ambient & Night Stand Clock",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = if (isIndo) "Jam StandBy layar penuh (Portrait / Landscape)" else "Full-screen StandBy clock (Portrait / Landscape)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun VerticalEqCapsule(
    frequencyLabel: String,
    dbValue: Float,
    onDbChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val fraction = ((dbValue + 12f) / 24f).coerceIn(0.05f, 1f)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "${if (dbValue >= 0) "+" else ""}${dbValue.toInt()}",
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = Color.White
        )
        BoxWithConstraints(
            modifier = Modifier
                .width(34.dp)
                .height(128.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val nextFrac = (1f - (offset.y / h)).coerceIn(0f, 1f)
                        onDbChange((-12f + nextFrac * 24f).coerceIn(-12f, 12f))
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val nextFrac = (1f - (change.position.y / h)).coerceIn(0f, 1f)
                        onDbChange((-12f + nextFrac * 24f).coerceIn(-12f, 12f))
                    }
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(fraction)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.94f), Color.White.copy(alpha = 0.56f))
                        )
                    )
            )
        }
        Text(
            text = frequencyLabel,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
            maxLines = 1
        )
    }
}

@Composable
private fun ZenFocusOverlay(
    track: Track,
    isPlaying: Boolean,
    activeLyric: String?,
    dominantColor: Color,
    secondaryColor: Color,
    onTogglePlayPause: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val strings = LocalNoctyStrings.current
    val transition = rememberInfiniteTransition(label = "zenBreathe")
    val breathe by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(3_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breatheScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040407))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(28.dp)
    ) {
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .minimumInteractiveComponentSize()
                .testTag("zen_close_button")
        ) {
            Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = Color.White)
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                text = strings.zenFocusTitle.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f)
            )
            Box(
                modifier = Modifier
                    .size(210.dp)
                    .scale(breathe)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                dominantColor.copy(alpha = 0.72f),
                                secondaryColor.copy(alpha = 0.35f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                NoctyCoverArt(
                    coverUrl = track.coverUrl,
                    contentDescription = track.title,
                    modifier = Modifier
                        .size(128.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
            }

            if (!activeLyric.isNullOrBlank()) {
                Text(
                    text = "“$activeLyric”",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White.copy(alpha = 0.90f),
                    textAlign = TextAlign.Center
                )
            }

            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.36f)),
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onTogglePlayPause)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricCardGeneratorGlassSheet(
    track: Track,
    initialQuote: String,
    dominantColor: Color,
    secondaryColor: Color,
    onDismiss: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var quote by remember(initialQuote) { mutableStateOf(initialQuote) }
    var styleIdx by remember { mutableIntStateOf(0) }

    val cardThemes = listOf(
        "Midnight" to listOf(dominantColor, secondaryColor, Color(0xFF0A0B10)),
        "Obsidian" to listOf(Color(0xFF1E293B), Color(0xFF09090B), Color(0xFF000000)),
        "Silver Glass" to listOf(Color(0xFF3A3A3C), Color(0xFF1C1C1E), Color(0xFF0A0A0C)),
        "Rose Velvet" to listOf(NoctyPalette.PinkRefractive, NoctyPalette.AuroraViolet, Color(0xFF140A18))
    )
    val activeColors = cardThemes[styleIdx].second

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xF2101116) else Color(0xF8F7F9FC),
        scrimColor = Color.Black.copy(alpha = 0.62f),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.lyricCardTitle, style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = colors.textPrimary)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(activeColors))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NoctyCoverArt(
                            coverUrl = track.coverUrl,
                            contentDescription = track.title,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                            Text(track.artist, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.78f), maxLines = 1)
                        }
                    }
                    Text(
                        text = "“$quote”",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "NOCTY · iOS 26 Liquid Glass",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }

            OutlinedTextField(
                value = quote,
                onValueChange = { quote = it },
                label = { Text(strings.spaceAddQuote) },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(cardThemes) { idx, (label, _) ->
                    NoctyGlassChip(
                        selected = styleIdx == idx,
                        label = label,
                        onClick = { styleIdx = idx }
                    )
                }
            }

            Button(
                onClick = {
                    shareRenderedLyricCard(
                        context = context,
                        title = track.title,
                        artist = track.artist,
                        quote = quote,
                        startColor = activeColors.first().toArgb(),
                        endColor = activeColors.last().toArgb()
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("share_lyric_card_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.shareLyricCard)
            }
        }
    }
}

private fun shareRenderedLyricCard(
    context: Context,
    title: String,
    artist: String,
    quote: String,
    startColor: Int,
    endColor: Int
) {
    val bmp = Bitmap.createBitmap(900, 900, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = android.graphics.LinearGradient(
            0f, 0f, 900f, 900f,
            startColor, endColor,
            android.graphics.Shader.TileMode.CLAMP
        )
    }
    canvas.drawRoundRect(0f, 0f, 900f, 900f, 72f, 72f, bgPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 42f
        isFakeBoldText = true
    }
    val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(200, 255, 255, 255)
        textSize = 32f
    }
    val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 54f
        isFakeBoldText = true
    }

    canvas.drawText(title.take(28), 72f, 128f, titlePaint)
    canvas.drawText(artist.take(34), 72f, 176f, artistPaint)

    val words = "“$quote”".split(" ")
    var line = ""
    var y = 340f
    for (word in words) {
        val test = if (line.isEmpty()) word else "$line $word"
        if (quotePaint.measureText(test) > 750f) {
            canvas.drawText(line, 72f, y, quotePaint)
            line = word
            y += 72f
            if (y > 760f) break
        } else {
            line = test
        }
    }
    if (line.isNotEmpty() && y <= 760f) {
        canvas.drawText(line, 72f, y, quotePaint)
    }

    canvas.drawText("NOCTY", 72f, 835f, artistPaint)

    val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
    val outFile = File(dir, "nocty_lyric_card.png")
    FileOutputStream(outFile).use { fos ->
        bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
    }
    bmp.recycle()

    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "“$quote” — $title ($artist) #NOCTY")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Lyric Card"))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistPickerGlassSheet(
    playlists: List<UserPlaylist>,
    onSelectPlaylist: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xF2101116) else Color(0xF8F7F9FC),
        scrimColor = Color.Black.copy(alpha = 0.62f),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.addToPlaylist, style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = colors.textPrimary)
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text(strings.playlistNameHint) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { if (newName.isNotBlank()) onCreatePlaylist(newName) },
                    enabled = newName.isNotBlank()
                ) {
                    Text("+")
                }
            }
            playlists.forEach { pl ->
                LiquidGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectPlaylist(pl.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(pl.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text("${pl.tracks.size}", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun VinylTurntableStage(
    coverUrl: String?,
    isPlaying: Boolean,
    playbackSpeed: Float,
    glowColor: Color,
    onTogglePlayPause: () -> Unit
) {
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(isPlaying) {
        while (isPlaying && isActive) {
            rotation.animateTo(
                targetValue = rotation.value + 360f,
                animationSpec = tween(durationMillis = 8_000, easing = LinearEasing)
            )
        }
    }

    val tonearmSweep by animateFloatAsState(
        targetValue = if (isPlaying) 19f else -6f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "silverTonearmSweep"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth(0.88f)
            .aspectRatio(1f)
            .testTag("vinyl_turntable_stage"),
        contentAlignment = Alignment.Center
    ) {
        // Brushed Silver Metallic Deck Chassis
        Box(
            modifier = Modifier
                .fillMaxSize(0.95f)
                .shadow(
                    elevation = 28.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = glowColor.copy(alpha = 0.45f),
                    spotColor = Color.Black.copy(alpha = 0.6f)
                )
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFE3E6EB),
                            Color(0xFFC5CAD2),
                            Color(0xFFB3B8C2),
                            Color(0xFFD5D9E0)
                        )
                    )
                )
                .border(
                    width = 1.4.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.90f),
                            Color(0xFF9EA4AE),
                            Color(0xFF7D838D)
                        )
                    ),
                    shape = RoundedCornerShape(28.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            // Subtle brushed aluminum sheen + top-left subtle emblem + platter well
            Canvas(modifier = Modifier.fillMaxSize()) {
                val deckCenter = Offset(size.width * 0.5f, size.height * 0.5f)
                val platterOuter = size.minDimension * 0.44f
                val platterInner = size.minDimension * 0.41f

                // Outer silver bezel bevel ring
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF8C919B), Color(0xFFECEFF4)),
                        start = Offset(deckCenter.x - platterOuter, deckCenter.y - platterOuter),
                        end = Offset(deckCenter.x + platterOuter, deckCenter.y + platterOuter)
                    ),
                    radius = platterOuter,
                    center = deckCenter
                )
                // Dark metallic recessed turntable well
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF0A0B0E), Color(0xFF1D1F25), Color(0xFF2D3038)),
                        center = deckCenter,
                        radius = platterInner
                    ),
                    radius = platterInner,
                    center = deckCenter
                )
            }

            // Grooved Spinning Black Vinyl + High-Res Circular Album Label + Chrome Spindle
            Box(
                modifier = Modifier
                    .fillMaxSize(0.76f)
                    .rotate(rotation.value)
                    .clip(CircleShape)
                    .background(Color(0xFF0B0B0E)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color(0xFF15161A),
                                Color(0xFF070709),
                                Color(0xFF2E3138),
                                Color(0xFF0A0A0C),
                                Color(0xFF15161A),
                                Color(0xFF2B2E36),
                                Color(0xFF070709),
                                Color(0xFF15161A)
                            )
                        ),
                        radius = radius,
                        center = center
                    )
                    for (i in 1..18) {
                        val r = radius * (0.43f + i * 0.030f)
                        drawCircle(
                            color = Color.White.copy(alpha = if (i % 4 == 0) 0.11f else 0.045f),
                            radius = r,
                            center = center,
                            style = Stroke(width = 1.1f)
                        )
                    }
                }

                NoctyCoverArt(
                    coverUrl = coverUrl,
                    contentDescription = "Vinyl center",
                    modifier = Modifier
                        .fillMaxSize(0.46f)
                        .clip(CircleShape)
                        .border(2.dp, Color(0xFF2C2E34), CircleShape)
                )

                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFFF3F4F6), Color(0xFF6B7280), Color(0xFF1F2937))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                )
            }

            // Bottom-Left Interactive Power Capsule (`On` / `Off`)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 18.dp, bottom = 18.dp)
                    .clickable(onClick = onTogglePlayPause)
                    .testTag("vinyl_power_toggle"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF5A5E66))
                        .border(0.8.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = if (isPlaying) Color.White else Color(0xFFD1D5DB),
                        modifier = Modifier.size(10.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .height(50.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF9CA1AB))
                        .border(1.dp, Color(0xFF686D77), CircleShape)
                        .padding(3.dp),
                    contentAlignment = if (isPlaying) Alignment.TopCenter else Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(28.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF2F3238), Color(0xFF0E0F12))
                                )
                            )
                    )
                }
                Text(
                    text = if (isPlaying) "On" else "Off",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = Color(0xFF42464E)
                )
            }

            // Bottom-Right Pitch/Speed Vertical Slider Fader
            val speedRatio = ((playbackSpeed - 0.6f) / 0.9f).coerceIn(0f, 1f)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .height(58.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF9EA3AC))
                        .border(1.dp, Color(0xFF6A6F79), RoundedCornerShape(6.dp))
                        .padding(horizontal = 3.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .align(Alignment.Center)
                            .background(Color(0xFF2B2E34), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (30.dp * (1f - speedRatio)))
                            .width(14.dp)
                            .height(20.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF3A3D45), Color(0xFF101115))
                                )
                            )
                            .border(0.6.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(3.dp))
                    )
                }
                Column(
                    modifier = Modifier.height(48.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("0", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = Color(0xFF565B64))
                    Text("±", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = Color(0xFF565B64))
                }
            }
        }

        // Top-Right Brushed Silver Gimbal Counterweight + Curved S-Tonearm + Headshell
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pivot = Offset(size.width * 0.82f, size.height * 0.14f)
            val baseRadius = size.minDimension * 0.088f

            // Pivot Outer Well & Silver Gimbal Hub
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF16181D), Color(0xFF2C2F36)),
                    center = pivot,
                    radius = baseRadius
                ),
                radius = baseRadius,
                center = pivot
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFEBEEF3), Color(0xFF6E737D)),
                    start = Offset(pivot.x - baseRadius, pivot.y - baseRadius),
                    end = Offset(pivot.x + baseRadius, pivot.y + baseRadius)
                ),
                radius = baseRadius * 0.62f,
                center = pivot
            )

            rotate(degrees = tonearmSweep, pivot = pivot) {
                // Counterweight barrel above gimbal pivot
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFF6B707A), Color(0xFFE7EAEE), Color(0xFF50545C))
                    ),
                    topLeft = Offset(pivot.x - baseRadius * 0.56f, pivot.y - baseRadius * 1.48f),
                    size = Size(baseRadius * 1.12f, baseRadius * 0.62f),
                    cornerRadius = CornerRadius(8f, 8f)
                )

                // Curved Silver S-Tonearm shaft
                val armEnd = Offset(pivot.x - size.width * 0.18f, pivot.y + size.height * 0.57f)
                val armPath = Path().apply {
                    moveTo(pivot.x, pivot.y)
                    cubicTo(
                        pivot.x + size.width * 0.01f,
                        pivot.y + size.height * 0.25f,
                        pivot.x - size.width * 0.02f,
                        pivot.y + size.height * 0.42f,
                        armEnd.x,
                        armEnd.y
                    )
                }
                // Soft drop shadow behind tonearm
                drawPath(
                    path = armPath,
                    color = Color.Black.copy(alpha = 0.28f),
                    style = Stroke(width = 16f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = armPath,
                    brush = Brush.linearGradient(
                        listOf(Color(0xFFECEFF4), Color(0xFF8E949E), Color(0xFFD9DDE4))
                    ),
                    style = Stroke(width = 11f, cap = StrokeCap.Round)
                )

                // Silver Headshell & Stylus Cartridge
                rotate(degrees = 34f, pivot = armEnd) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFF9EA4AE), Color(0xFF2B2E35))
                        ),
                        topLeft = Offset(armEnd.x - 14f, armEnd.y - 6f),
                        size = Size(28f, 44f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawCircle(
                        color = Color(0xFFE5E7EB),
                        radius = 4f,
                        center = Offset(armEnd.x, armEnd.y + 38f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SyncedLyricsStage(
    track: Track,
    lyrics: List<LyricLine>,
    isLoading: Boolean,
    isPlaying: Boolean,
    playbackSpeed: Float,
    positionMs: Long,
    durationMs: Long,
    offsetMs: Long,
    accentColor: Color,
    onSeekTo: (Long) -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onCloseLyrics: () -> Unit,
    onOpenLyricCard: (String) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val isIndonesian = strings.language == NoctyLanguage.INDONESIAN
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    // High-FPS playhead interpolation between 200ms player ticks for silky line highlighting
    var livePositionMs by remember(track.id) { mutableLongStateOf(positionMs) }
    LaunchedEffect(track.id, positionMs, isPlaying, playbackSpeed) {
        livePositionMs = positionMs
        if (!isPlaying) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val dtMs = ((frameNanos - lastFrameNanos) / 1_000_000L).coerceIn(0L, 64L)
                    val delta = (dtMs * playbackSpeed.coerceIn(0.5f, 2.0f)).toLong()
                    livePositionMs = (livePositionMs + delta).coerceAtMost(positionMs + 320L)
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    val effectiveMs = livePositionMs + offsetMs
    val activeIndex = remember(lyrics, effectiveMs) {
        if (lyrics.isEmpty()) -1 else lyrics.indexOfLast { it.timestampMs <= effectiveMs }.coerceAtLeast(0)
    }

    val currentLineStartMs = lyrics.getOrNull(activeIndex)?.timestampMs ?: 0L
    var isManualBrowsing by remember(track.id) { mutableStateOf(false) }
    var isProgrammaticScroll by remember(track.id) { mutableStateOf(false) }
    var resyncNonce by remember(track.id) { mutableIntStateOf(0) }
    var longPressedLyricIndex by remember(track.id) { mutableStateOf<Int?>(null) }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && !isProgrammaticScroll) {
            isManualBrowsing = true
        }
    }
    LaunchedEffect(isManualBrowsing, listState.isScrollInProgress) {
        if (isManualBrowsing && !listState.isScrollInProgress) {
            delay(3_500L)
            isManualBrowsing = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Utility Bar: Sync Status | Fine Timing Offset | Close Lyrics
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassSurface(
                shape = CircleShape,
                modifier = Modifier.testTag("lyrics_synced_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = strings.syncedLyricsLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (lyrics.isNotEmpty()) {
                    LiquidGlassSurface(shape = CircleShape) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "-0.5s",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { onAdjustOffset(-500L) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("lyrics_offset_minus")
                            )
                            val offsetSecText = if (offsetMs == 0L) {
                                "0.0s"
                            } else {
                                val sign = if (offsetMs > 0L) "+" else ""
                                "$sign${"%.1f".format(offsetMs / 1000.0)}s"
                            }
                            Text(
                                text = offsetSecText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (offsetMs == 0L) Color.White.copy(alpha = 0.65f) else accentColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { onResetOffset() }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("lyrics_offset_reset")
                            )
                            Text(
                                text = "+0.5s",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { onAdjustOffset(500L) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("lyrics_offset_plus")
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onCloseLyrics,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("lyrics_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.close,
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        if (longPressedLyricIndex != null) {
                            longPressedLyricIndex = null
                        } else {
                            onCloseLyrics()
                        }
                    }
                )
        ) {
            val viewportHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

            LaunchedEffect(track.id, activeIndex, lyrics.size, isManualBrowsing, resyncNonce) {
                if (!isManualBrowsing && lyrics.isNotEmpty() && activeIndex in lyrics.indices) {
                    isProgrammaticScroll = true
                    try {
                        val visibleItem = listState.layoutInfo.visibleItemsInfo
                            .firstOrNull { it.index == activeIndex }
                        if (visibleItem != null) {
                            val desiredTop = (viewportHeightPx * 0.27f) - (visibleItem.size * 0.14f)
                            val delta = visibleItem.offset - desiredTop
                            if (kotlin.math.abs(delta) > 6f) {
                                listState.animateScrollBy(
                                    value = delta,
                                    animationSpec = spring(
                                        dampingRatio = 0.90f,
                                        stiffness = Spring.StiffnessLow
                                    )
                                )
                            }
                        } else {
                            listState.animateScrollToItem(
                                index = activeIndex,
                                scrollOffset = -(viewportHeightPx * 0.24f).toInt()
                            )
                        }
                    } finally {
                        isProgrammaticScroll = false
                    }
                }
            }

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Color.White)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = strings.searchingLyrics,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.68f)
                            )
                        }
                    }
                }

                lyrics.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.noLyricsAvailable,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.68f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = 2.dp,
                            end = 2.dp,
                            top = 36.dp,
                            bottom = 84.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("lyrics_stage_list")
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.10f to Color.Black,
                                        0.86f to Color.Black,
                                        1f to Color.Transparent
                                    ),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                    ) {
                        itemsIndexed(lyrics, key = { idx, line -> "${line.timestampMs}_$idx" }) { idx, line ->
                            val dist = kotlin.math.abs(idx - activeIndex)
                            val isActive = idx == activeIndex
                            val isPast = idx < activeIndex
                            val isLongPressed = longPressedLyricIndex == idx

                            val targetAlpha = when {
                                isLongPressed -> 1f
                                isActive -> 1f
                                isPast -> 0.36f
                                dist == 1 -> 0.56f
                                dist == 2 -> 0.32f
                                else -> 0.20f
                            }
                            val animatedAlpha by animateFloatAsState(
                                targetValue = targetAlpha,
                                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                                label = "lyricAlpha"
                            )
                            val activeScale by animateFloatAsState(
                                targetValue = if (isActive || isLongPressed) 1.03f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "lyricScale"
                            )
                            val highlightBg by animateColorAsState(
                                targetValue = if (isLongPressed) {
                                    accentColor.copy(alpha = 0.16f)
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                label = "lyricHighlightBg"
                            )
                            val highlightBorder by animateColorAsState(
                                targetValue = if (isLongPressed) {
                                    accentColor.copy(alpha = 0.42f)
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                label = "lyricHighlightBorder"
                            )
                            val blurRadius = when {
                                isActive || isLongPressed || isManualBrowsing -> 0.dp
                                dist == 1 -> 0.45.dp
                                dist == 2 -> 1.3.dp
                                else -> 2.4.dp
                            }
                            val fontSize = when {
                                isActive -> 24.sp
                                dist == 1 -> 20.sp
                                dist == 2 -> 18.5.sp
                                else -> 17.sp
                            }
                            val lineHeight = when {
                                isActive -> 31.sp
                                dist == 1 -> 27.sp
                                dist == 2 -> 24.sp
                                else -> 23.sp
                            }
                            val letterSpacing = when {
                                isActive -> (-0.5).sp
                                dist == 1 -> (-0.3).sp
                                else -> (-0.15).sp
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(highlightBg)
                                    .then(
                                        if (isLongPressed) {
                                            Modifier.border(
                                                0.9.dp,
                                                highlightBorder,
                                                RoundedCornerShape(16.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            longPressedLyricIndex = null
                                            isManualBrowsing = false
                                            onSeekTo(line.timestampMs)
                                            resyncNonce++
                                        },
                                        onLongClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (longPressedLyricIndex == idx) {
                                                longPressedLyricIndex = null
                                            } else {
                                                longPressedLyricIndex = idx
                                                isManualBrowsing = true
                                            }
                                        }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                                    .testTag("lyrics_line_$idx"),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IosEmojiText(
                                    text = line.text,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = fontSize,
                                        lineHeight = lineHeight,
                                        letterSpacing = letterSpacing,
                                        shadow = if (isActive) {
                                            Shadow(
                                                color = accentColor.copy(alpha = 0.50f),
                                                offset = Offset.Zero,
                                                blurRadius = 16f
                                            )
                                        } else null
                                    ),
                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = animatedAlpha),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            scaleX = activeScale
                                            scaleY = activeScale
                                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                                        }
                                        .then(if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier)
                                )

                                AnimatedVisibility(
                                    visible = isLongPressed,
                                    enter = fadeIn(tween(180)),
                                    exit = fadeOut(tween(150))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = formatDurationMs(line.timestampMs),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = Color.White.copy(alpha = 0.88f)
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        longPressedLyricIndex = null
                                                        isManualBrowsing = false
                                                        onSeekTo(line.timestampMs)
                                                        resyncNonce++
                                                    }
                                                    .testTag("lyrics_longpress_play_$idx"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color.White.copy(alpha = 0.14f)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.PlayArrow,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = if (isIndonesian) "Putar" else "Play",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.White
                                                        )
                                                    }
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        longPressedLyricIndex = null
                                                        onOpenLyricCard(line.text)
                                                    }
                                                    .testTag("lyrics_longpress_card_$idx"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = accentColor.copy(alpha = 0.34f)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Share,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = if (isIndonesian) "Kartu Lirik" else "Lyric Card",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.White
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Floating Resync Pill when user manually scrolls to browse/tap-to-seek
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isManualBrowsing,
                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f),
                        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.9f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 4.dp, bottom = 8.dp)
                    ) {
                        LiquidGlassSurface(
                            shape = CircleShape,
                            elevated = true,
                            accentBorderColor = accentColor.copy(alpha = 0.55f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isManualBrowsing = false
                                    resyncNonce++
                                }
                                .testTag("lyrics_resync_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isIndonesian) "Ikuti Lirik" else "Sync Now",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


