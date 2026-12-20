package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import com.example.data.model.RadioDjRoastCard
import com.example.ui.components.IosEmojiText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.NoctyShazamEngine
import kotlinx.coroutines.launch
import coil3.compose.AsyncImage
import com.example.data.model.CuratedMoodChannel
import com.example.data.model.NoctyStreakState
import com.example.data.model.ShazamHistoryItem
import com.example.data.model.StreakVisualMood
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import com.example.data.model.UserProfile
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.Ios26GlassPanel
import com.example.ui.components.IosTrackContextMenuOverlay
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyCoverArt
import com.example.ui.components.NoctyFlameMascot
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import com.example.ui.theme.NoctyThemeMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    profile: UserProfile,
    indonesiaHits: List<Track>,
    globalTop50: List<Track>,
    picksForYou: List<Track>,
    recentTracks: List<Track>,
    curatedChannels: List<CuratedMoodChannel>,
    selectedChannelId: String?,
    channelTracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    isLoading: Boolean,
    topOverlayPadding: Dp,
    bottomContentPadding: Dp,
    onOpenSettings: () -> Unit,
    onOpenStudio: () -> Unit = {},
    onOpenRecap: () -> Unit = {},
    onRefreshFeed: () -> Unit,
    onSelectChannel: (CuratedMoodChannel?) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenProfile: () -> Unit,
    viralIndonesia: List<Track> = emptyList(),
    newReleases: List<Track> = emptyList(),
    isRefreshing: Boolean = false,
    onPullToRefresh: () -> Unit = onRefreshFeed,
    radioDjRoast: RadioDjRoastCard? = null,
    onDismissRadioDj: () -> Unit = {},
    onMakeRadioDjSpicy: () -> Unit = {},
    onShareRadioDjCard: (RadioDjRoastCard) -> Unit = {},
    hasIntegratedTopHeader: Boolean = false,
    streakState: NoctyStreakState = NoctyStreakState(),
    onOpenStreak: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val isIndonesian = strings.language == NoctyLanguage.INDONESIAN

    val greetingText = remember(strings) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 4..10 -> strings.greetingMorning
            in 11..14 -> strings.greetingAfternoon
            in 15..18 -> strings.greetingEvening
            else -> strings.greetingMidnight
        }
    }

    val quickPlayPool = remember(picksForYou, indonesiaHits, recentTracks) {
        (recentTracks + picksForYou + indonesiaHits).distinctBy { it.id }.take(6)
    }

    val activeChannel = remember(selectedChannelId, curatedChannels) {
        curatedChannels.firstOrNull { it.id == selectedChannelId }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactScreen = maxWidth < 360.dp
        val isLargeScreen = maxWidth >= 600.dp
        val horizPad = if (isCompactScreen) 14.dp else 20.dp
        val carouselCardWidth = when {
            isCompactScreen -> 142.dp
            isLargeScreen -> 174.dp
            else -> 158.dp
        }
        val carouselArtHeight = when {
            isCompactScreen -> 122.dp
            isLargeScreen -> 152.dp
            else -> 138.dp
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onPullToRefresh,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
        ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(top = topOverlayPadding, bottom = maxOf(bottomContentPadding, 120.dp))
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (hasIntegratedTopHeader) Modifier else Modifier.statusBarsPadding())
                        .padding(horizontal = horizPad, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = greetingText,
                            style = if (isCompactScreen) {
                                MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                            } else {
                                MaterialTheme.typography.displayMedium
                            },
                            color = colors.textPrimary,
                            maxLines = 2
                        )
                    Spacer(modifier = Modifier.height(2.dp))
                    val displayStreakDays = maxOf(profile.dailyStreak, streakState.count)
                    Text(
                        text = "@${profile.username} • ${displayStreakDays}d ${strings.streakLabel.lowercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Strictly 2 clean glass action buttons: Settings + Profile Avatar
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassSurface(
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(onClick = onOpenSettings)
                            .testTag("home_settings_button")
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = strings.settingsTitle,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, colors.glassBorderTop, CircleShape)
                            .background(colors.glassSurface)
                            .clickable(onClick = onOpenProfile)
                            .testTag("home_avatar_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        val avatarModel = profile.localAvatarUri ?: profile.avatarUrl
                        if (!avatarModel.isNullOrBlank()) {
                            AsyncImage(
                                model = avatarModel,
                                contentDescription = strings.navProfile,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = profile.displayName.firstOrNull()?.uppercase() ?: "N",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // Streak Harian Glass Card + Nocty Studio Banner
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizPad)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (streakState.showStreakOnHome) {
                    val displayStreakDays = maxOf(profile.dailyStreak, streakState.count)
                    val tierTint = when (streakState.visualMood) {
                        StreakVisualMood.FROZEN -> Color(0xFF7DD3FC)
                        StreakVisualMood.EXTINGUISHED -> colors.textSecondary
                        StreakVisualMood.AT_RISK -> Color(0xFFFDBA74)
                        StreakVisualMood.NORMAL -> streakState.tier.mainColor
                    }
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        accentBorderColor = tierTint.copy(alpha = 0.28f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenStreak)
                            .testTag("home_streak_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                NoctyFlameMascot(
                                    tier = streakState.tier,
                                    mood = streakState.visualMood,
                                    size = 44.dp,
                                    interactive = false,
                                    showBackgroundGlow = false
                                )
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = strings.dailyStreak,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary
                                        )
                                        Text(
                                            text = "• ${streakState.tier.title}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tierTint,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "$displayStreakDays ${strings.streakDaysSuffix}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = colors.pillBackground,
                                border = BorderStroke(0.8.dp, colors.glassBorderMid)
                            ) {
                                Text(
                                    text = "${profile.listeningMinutes}m",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                LiquidGlassSurface(
                    shape = RoundedCornerShape(24.dp),
                    elevated = true,
                    accentBorderColor = NoctyPalette.AuroraViolet.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenStudio)
                        .testTag("home_studio_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        NoctyPalette.AuroraViolet.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
                                        Color.White.copy(alpha = if (colors.isDark) 0.08f else 0.06f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = NoctyPalette.AuroraViolet.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = strings.studioTitle,
                                    tint = NoctyPalette.AuroraViolet,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.studioTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Ambient • ${strings.studioTabLyricCard} • ${strings.studioTabSlip} • ${strings.studioTabAura}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // Nocty Recap (Auvalys Bento Recap) Entry Card
                LiquidGlassSurface(
                    shape = RoundedCornerShape(24.dp),
                    elevated = true,
                    accentBorderColor = Color(0xFF0026FF).copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenRecap)
                        .testTag("home_recap_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF0026FF).copy(alpha = if (colors.isDark) 0.28f else 0.16f),
                                        Color(0xFFC8FF00).copy(alpha = if (colors.isDark) 0.08f else 0.06f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF0026FF),
                            border = BorderStroke(1.2.dp, Color(0xFFC8FF00)),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "R",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFC8FF00)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NOCTY Music Passport",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isIndonesian) {
                                    "Paspor musik 4 halaman, stempel & Story HD"
                                } else {
                                    "4-page music passport, stamps & HD Story"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFC8FF00)
                        ) {
                            Text(
                                text = if (isIndonesian) "Buka" else "Open",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                if (radioDjRoast != null) {
                    val djComment = if (isIndonesian) {
                        if (radioDjRoast.isSpicy) radioDjRoast.spicyCommentaryId else radioDjRoast.commentaryId
                    } else {
                        if (radioDjRoast.isSpicy) radioDjRoast.spicyCommentaryEn else radioDjRoast.commentaryEn
                    }
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        elevated = true,
                        accentBorderColor = NoctyPalette.CyanPrism.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_radio_dj_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IosEmojiText(
                                    text = "${radioDjRoast.emoji} ${if (isIndonesian) radioDjRoast.headlineId else radioDjRoast.headlineEn}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NoctyPalette.CyanPrism,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(shape = CircleShape, color = colors.pillBackground) {
                                    Text(
                                        text = "${radioDjRoast.track.title}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            IosEmojiText(
                                text = djComment,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.pillBackground,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(onClick = onDismissRadioDj)
                                ) {
                                    Text(
                                        text = if (isIndonesian) "Lanjut Dengar" else "Keep Listening",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = NoctyPalette.AuroraViolet.copy(alpha = 0.25f),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(onClick = onMakeRadioDjSpicy)
                                ) {
                                    IosEmojiText(
                                        text = if (isIndonesian) "Roast Pedas 🔥" else "Spicy Roast 🔥",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = NoctyPalette.CyanPrism.copy(alpha = 0.24f),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onShareRadioDjCard(radioDjRoast) }
                                ) {
                                    Text(
                                        text = if (isIndonesian) "Bagikan Kartu 9:16" else "Share Card 9:16",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (recentTracks.isNotEmpty()) {
            item {
                SectionHeader(title = strings.continueListening, horizPad = horizPad)
                HorizontalTrackCarousel(
                    tracks = recentTracks.take(10),
                    currentTrackId = currentTrackId,
                    isPlaying = isPlaying,
                    showRank = false,
                    cardWidth = carouselCardWidth,
                    artHeight = carouselArtHeight,
                    horizPad = horizPad,
                    onPlayTrack = { track -> onPlayTrack(track, recentTracks) },
                    onOpenArtist = onOpenArtist
                )
                Spacer(modifier = Modifier.height(18.dp))
            }
        }

        if (isLoading && indonesiaHits.isEmpty() && picksForYou.isEmpty()) {
            item {
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizPad, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = colors.accent
                        )
                        Text(
                            text = strings.loadingCatalog,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        } else if (!isLoading && indonesiaHits.isEmpty() && picksForYou.isEmpty() && globalTop50.isEmpty()) {
            item {
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizPad, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.noSearchResults,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        Button(onClick = onRefreshFeed) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.retryLoad)
                        }
                    }
                }
            }
        }

        // Putar Cepat (Quick Play 2x3 translucent liquid glass grid)
        if (quickPlayPool.isNotEmpty()) {
            item {
                SectionHeader(title = strings.quickPlayTitle, horizPad = horizPad)
                Column(
                    modifier = Modifier.padding(horizontal = horizPad),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPlayPool.chunked(2).forEach { rowPair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPair.forEach { track ->
                                QuickPlayTile(
                                    track = track,
                                    isCurrent = track.id == currentTrackId,
                                    isPlaying = track.id == currentTrackId && isPlaying,
                                    onClick = { onPlayTrack(track, quickPlayPool) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowPair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        // Mood Channel Pills
        item {
            SectionHeader(title = strings.moodFilterTitle, horizPad = horizPad)
            LazyRow(
                contentPadding = PaddingValues(horizontal = horizPad),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    MoodChip(
                        label = strings.allMoods,
                        selected = selectedChannelId == null,
                        accent = colors.textPrimary,
                        onClick = { onSelectChannel(null) }
                    )
                }
                items(curatedChannels, key = { it.id }) { channel ->
                    MoodChip(
                        label = if (isIndonesian) channel.titleId else channel.titleEn,
                        selected = selectedChannelId == channel.id,
                        accent = channel.accentColor,
                        onClick = { onSelectChannel(channel) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        if (activeChannel != null && channelTracks.isNotEmpty()) {
            item {
                val title = if (isIndonesian) activeChannel.titleId else activeChannel.titleEn
                SectionHeader(title = title, horizPad = horizPad)
                HorizontalTrackCarousel(
                    tracks = channelTracks,
                    currentTrackId = currentTrackId,
                    isPlaying = isPlaying,
                    showRank = false,
                    cardWidth = carouselCardWidth,
                    artHeight = carouselArtHeight,
                    horizPad = horizPad,
                    onPlayTrack = { track -> onPlayTrack(track, channelTracks) },
                    onOpenArtist = onOpenArtist
                )
                Spacer(modifier = Modifier.height(22.dp))
            }
        }

        if (picksForYou.isNotEmpty()) {
            item {
                SectionHeader(title = strings.picksForYou, horizPad = horizPad)
                HorizontalTrackCarousel(
                    tracks = picksForYou,
                    currentTrackId = currentTrackId,
                    isPlaying = isPlaying,
                    showRank = false,
                    cardWidth = carouselCardWidth,
                    artHeight = carouselArtHeight,
                    horizPad = horizPad,
                    onPlayTrack = { track -> onPlayTrack(track, picksForYou) },
                    onOpenArtist = onOpenArtist
                )
                Spacer(modifier = Modifier.height(22.dp))
            }
        }

        if (indonesiaHits.isNotEmpty()) {
            item {
                SectionHeader(title = strings.topHitsIndonesia, horizPad = horizPad)
                HorizontalTrackCarousel(
                    tracks = indonesiaHits,
                    currentTrackId = currentTrackId,
                    isPlaying = isPlaying,
                    showRank = true,
                    cardWidth = carouselCardWidth,
                    artHeight = carouselArtHeight,
                    horizPad = horizPad,
                    onPlayTrack = { track -> onPlayTrack(track, indonesiaHits) },
                    onOpenArtist = onOpenArtist
                )
                Spacer(modifier = Modifier.height(22.dp))
            }
        }

        if (viralIndonesia.isNotEmpty()) {
            item {
                SectionHeader(title = if (isIndonesian) "Viral & Trending" else "Viral & Trending", horizPad = horizPad)
                HorizontalTrackCarousel(
                    tracks = viralIndonesia,
                    currentTrackId = currentTrackId,
                    isPlaying = isPlaying,
                    showRank = false,
                    cardWidth = carouselCardWidth,
                    artHeight = carouselArtHeight,
                    horizPad = horizPad,
                    onPlayTrack = { track -> onPlayTrack(track, viralIndonesia) },
                    onOpenArtist = onOpenArtist
                )
                Spacer(modifier = Modifier.height(22.dp))
            }
        }

        if (newReleases.isNotEmpty()) {
            item {
                SectionHeader(title = if (isIndonesian) "Rilis Baru" else "New Releases", horizPad = horizPad)
                HorizontalTrackCarousel(
                    tracks = newReleases,
                    currentTrackId = currentTrackId,
                    isPlaying = isPlaying,
                    showRank = false,
                    cardWidth = carouselCardWidth,
                    artHeight = carouselArtHeight,
                    horizPad = horizPad,
                    onPlayTrack = { track -> onPlayTrack(track, newReleases) },
                    onOpenArtist = onOpenArtist
                )
                Spacer(modifier = Modifier.height(22.dp))
            }
        }

        if (globalTop50.isNotEmpty()) {
            item {
                SectionHeader(title = strings.globalTop50, horizPad = horizPad)
                Column(
                    modifier = Modifier.padding(horizontal = horizPad),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    globalTop50.take(12).forEachIndexed { idx, track ->
                        TrackListRow(
                            track = track,
                            rank = idx + 1,
                            isCurrent = track.id == currentTrackId,
                            isPlaying = track.id == currentTrackId && isPlaying,
                            onPlay = { onPlayTrack(track, globalTop50) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onOpenArtist = { onOpenArtist(track.artist) }
                        )
                    }
                }
            }
        }
    }
    }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchOverlayScreen(
    query: String,
    results: List<Track>,
    isLoading: Boolean,
    recentSearches: List<String>,
    curatedChannels: List<CuratedMoodChannel>,
    currentTrackId: String?,
    isPlaying: Boolean,
    bottomContentPadding: Dp,
    shazamCatalogPool: List<Track> = emptyList(),
    shazamHistory: List<ShazamHistoryItem> = emptyList(),
    playlists: List<UserPlaylist> = emptyList(),
    favoriteTrackIds: Set<String> = emptySet(),
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onClearHistory: () -> Unit,
    onSelectChannel: (CuratedMoodChannel) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit = {},
    onAddToQueue: (Track) -> Unit = {},
    onDownloadOffline: (Track) -> Unit = {},
    onAddToPlaylist: (String, Track) -> Unit = { _, _ -> },
    onCreatePlaylistWithTrack: (String, Track) -> Unit = { _, _ -> },
    onRecordShazamMatch: (Track) -> Unit = {},
    onToggleFavorite: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isIndonesian = strings.language == NoctyLanguage.INDONESIAN
    val keyboard = LocalSoftwareKeyboardController.current
    val searchScrollHaze = remember { HazeState() }

    var contextMenuTrack by remember { mutableStateOf<Track?>(null) }
    var shazamListening by remember { mutableStateOf(false) }
    var shazamBands by remember { mutableStateOf(List(8) { 0.25f }) }
    var shazamStatus by remember { mutableStateOf<String?>(null) }

    fun launchShazamCapture() {
        if (shazamListening) return
        shazamListening = true
        shazamStatus = if (isIndonesian) "Mendengarkan audio sekitar..." else "Listening to ambient audio..."
        scope.launch {
            val capture = NoctyShazamEngine.captureAmbientSignature(durationMs = 3200L) { liveBands ->
                shazamBands = liveBands
            }
            shazamListening = false
            val pool = (shazamCatalogPool + results).distinctBy { it.id }
            if (capture != null && pool.isNotEmpty()) {
                val matched = NoctyShazamEngine.matchTrackByAcousticProfile(capture, pool)
                if (matched != null) {
                    shazamStatus = if (isIndonesian) {
                        "Cocok: ${matched.title} — ${matched.artist}"
                    } else {
                        "Matched: ${matched.title} — ${matched.artist}"
                    }
                    onRecordShazamMatch(matched)
                    onPlayTrack(matched, listOf(matched))
                } else {
                    shazamStatus = if (isIndonesian) "Belum menemukan kecocokan." else "No acoustic match found."
                }
            } else {
                shazamStatus = if (isIndonesian) {
                    "Mikrofon sedang dipakai atau katalog kosong."
                } else {
                    "Microphone unavailable or catalog empty."
                }
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchShazamCapture()
        } else {
            shazamStatus = if (isIndonesian) {
                "Izin mikrofon diperlukan untuk Nocty Shazam."
            } else {
                "Microphone permission needed for Nocty Shazam."
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(searchScrollHaze),
            contentPadding = PaddingValues(top = 156.dp, bottom = bottomContentPadding)
        ) {

        if (query.isBlank()) {
            if (recentSearches.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.recentSearches, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        TextButton(onClick = onClearHistory) { Text(strings.clearHistory) }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(recentSearches) { historyItem ->
                            LiquidGlassSurface(
                                shape = CircleShape,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onSubmitQuery(historyItem) }
                            ) {
                                Text(
                                    text = historyItem,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                }
            }

            if (shazamHistory.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = if (isIndonesian) "Riwayat Identifikasi Shazam" else "Shazam Recognition History"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(shazamHistory, key = { it.id }) { item ->
                            val track = item.track
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(18.dp),
                                accentBorderColor = if (track.id == currentTrackId) track.accentColor else null,
                                modifier = Modifier
                                    .width(232.dp)
                                    .combinedClickable(
                                        onClick = {
                                            onPlayTrack(track, shazamHistory.map { it.track })
                                        },
                                        onLongClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            contextMenuTrack = track
                                        }
                                    )
                                    .testTag("shazam_history_${item.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    NoctyCoverArt(
                                        coverUrl = track.coverUrl,
                                        contentDescription = track.title,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleFavorite(track) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("shazam_fav_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = if (isIndonesian) "Favoritkan" else "Favorite",
                                            tint = if (track.isFavorite) NoctyPalette.PinkRefractive else colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onPlayTrack(track, shazamHistory.map { it.track })
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("shazam_play_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = if (isIndonesian) "Putar" else "Play",
                                            tint = Color(0xFF7CE8FF),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            item {
                SectionHeader(title = strings.browseChannels)
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    curatedChannels.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { channel ->
                                ChannelCard(
                                    channel = channel,
                                    isIndonesian = isIndonesian,
                                    onClick = {
                                        val q = if (isIndonesian) channel.titleId else channel.titleEn
                                        onSelectChannel(channel)
                                        onSubmitQuery(channel.query.split(" ").firstOrNull() ?: q)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else if (isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colors.accent)
                }
            }
        } else if (results.isEmpty()) {
            item {
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(strings.noSearchResults, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(strings.tryAnotherKeyword, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                }
            }
        } else {
            item {
                SectionHeader(title = "${strings.searchResults} (${results.size})")
            }
            items(results, key = { it.id }) { track ->
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp)) {
                    TrackListRow(
                        track = track,
                        rank = null,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = track.id == currentTrackId && isPlaying,
                        onPlay = { onPlayTrack(track, listOf(track)) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onOpenArtist = { onOpenArtist(track.artist) },
                        onLongClick = {
                            keyboard?.hide()
                            contextMenuTrack = track
                        }
                    )
                }
            }
        }
        }

        // Sticky Floating Glass Search Header + Input Bar blurring scrolling results underneath
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Ios26GlassPanel(
                hazeState = searchScrollHaze,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.navSearchOrb.replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.displayMedium,
                            color = colors.textPrimary
                        )
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_search_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = colors.textPrimary)
                        }
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = { Text(strings.searchPlaceholder, color = colors.textSecondary) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary) },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { onQueryChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = colors.textSecondary)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        keyboard?.hide()
                                        if (NoctyShazamEngine.hasRecordPermission(context)) {
                                            launchShazamCapture()
                                        } else {
                                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    modifier = Modifier.testTag("nocty_shazam_mic_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Nocty Shazam",
                                        tint = if (shazamListening) Color(0xFF7CE8FF) else colors.textPrimary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboard?.hide()
                                onSubmitQuery(query)
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = colors.textPrimary.copy(alpha = 0.55f),
                            unfocusedBorderColor = colors.glassBorderMid,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input_field")
                    )

                    if (shazamListening || !shazamStatus.isNullOrBlank()) {
                        val avgEnergy = shazamBands.average().toFloat().coerceIn(0.15f, 1f)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.pillBackground)
                                .border(0.8.dp, Color(0xFF7CE8FF).copy(alpha = 0.46f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(30.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val c = center
                                    val maxR = size.minDimension * 0.48f
                                    drawCircle(
                                        color = Color(0xFF7CE8FF).copy(alpha = if (shazamListening) 0.28f else 0.16f),
                                        radius = maxR * (0.65f + 0.35f * avgEnergy),
                                        center = c,
                                        style = Stroke(width = 1.4.dp.toPx())
                                    )
                                    drawCircle(
                                        color = Color(0xFF7CE8FF).copy(alpha = if (shazamListening) 0.55f else 0.3f),
                                        radius = maxR * (0.38f + 0.25f * avgEnergy),
                                        center = c,
                                        style = Stroke(width = 1.6.dp.toPx())
                                    )
                                    drawCircle(
                                        color = Color(0xFF7CE8FF),
                                        radius = maxR * 0.18f,
                                        center = c
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.height(22.dp)
                            ) {
                                shazamBands.forEach { level ->
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height((6f + level * 16f).dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF7CE8FF))
                                    )
                                }
                            }
                            Text(
                                text = shazamStatus.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        IosTrackContextMenuOverlay(
            track = contextMenuTrack,
            isFavorite = contextMenuTrack?.let { it.isFavorite || it.id in favoriteTrackIds } == true,
            playlists = playlists,
            hazeState = searchScrollHaze,
            onDismiss = { contextMenuTrack = null },
            onPlayNow = { target -> onPlayTrack(target, listOf(target)) },
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onToggleFavorite = onToggleFavorite,
            onDownloadOffline = onDownloadOffline,
            onAddToPlaylist = onAddToPlaylist,
            onCreatePlaylistWithTrack = onCreatePlaylistWithTrack,
            onOpenArtist = onOpenArtist
        )
    }
}

@Composable
private fun SectionHeader(title: String, horizPad: Dp = 20.dp) {
    val colors = NoctyTheme.colors
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = colors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = horizPad, vertical = 8.dp)
    )
}

@Composable
private fun QuickPlayTile(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(120),
        label = "quickPlayPress"
    )
    LiquidGlassSurface(
        shape = RoundedCornerShape(18.dp),
        elevated = isCurrent,
        accentBorderColor = if (isCurrent) track.accentColor else null,
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .height(60.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .testTag("quick_play_${track.id}")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isNarrowTile = maxWidth < 170.dp
            val artSize = if (isNarrowTile) 48.dp else 56.dp
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NoctyCoverArt(
                    coverUrl = track.coverUrl,
                    contentDescription = track.title,
                    modifier = Modifier
                        .size(artSize)
                        .clip(RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp))
                )
                Spacer(modifier = Modifier.width(if (isNarrowTile) 8.dp else 10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isNarrowTile) 12.5.sp else MaterialTheme.typography.labelLarge.fontSize
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (isNarrowTile) androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp) else MaterialTheme.typography.labelSmall.fontSize
                        ),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isPlaying) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MoodChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val colors = NoctyTheme.colors
    LiquidGlassSurface(
        shape = CircleShape,
        elevated = selected,
        accentBorderColor = if (selected) accent else null,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.textPrimary else colors.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun HorizontalTrackCarousel(
    tracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    showRank: Boolean,
    cardWidth: Dp = 158.dp,
    artHeight: Dp = 138.dp,
    horizPad: Dp = 20.dp,
    onPlayTrack: (Track) -> Unit,
    onOpenArtist: (String) -> Unit
) {
    val colors = NoctyTheme.colors
    LazyRow(
        contentPadding = PaddingValues(horizontal = horizPad),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
            val isCurrent = track.id == currentTrackId
            LiquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                elevated = isCurrent,
                accentBorderColor = if (isCurrent) track.accentColor else null,
                modifier = Modifier
                    .width(cardWidth)
                    .clickable { onPlayTrack(track) }
                    .testTag("carousel_track_${track.id}")
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(artHeight)
                    ) {
                        NoctyCoverArt(
                            coverUrl = track.coverUrl,
                            contentDescription = track.title,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(16.dp))
                        )
                        if (showRank) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (isCurrent && isPlaying) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                                    .size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { onOpenArtist(track.artist) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelCard(
    channel: CuratedMoodChannel,
    isIndonesian: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    LiquidGlassSurface(
        shape = RoundedCornerShape(22.dp),
        accentBorderColor = channel.accentColor,
        modifier = modifier
            .height(94.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            channel.accentColor.copy(alpha = if (colors.isDark) 0.24f else 0.16f),
                            Color.Transparent
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = if (isIndonesian) channel.titleId else channel.titleEn,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isIndonesian) channel.subtitleId else channel.subtitleEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackListRow(
    track: Track,
    rank: Int?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenArtist: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    val haptics = LocalHapticFeedback.current
    val triggerLongClick: (() -> Unit)? = if (onLongClick != null) {
        {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onLongClick()
        }
    } else null

    LiquidGlassSurface(
        shape = RoundedCornerShape(20.dp),
        elevated = isCurrent,
        accentBorderColor = if (isCurrent) track.accentColor else null,
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onPlay,
                onLongClick = triggerLongClick
            )
            .testTag("track_row_${track.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (rank != null) {
                Text(
                    text = rank.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (rank <= 3) colors.textPrimary else colors.textMuted,
                    modifier = Modifier.width(26.dp)
                )
            }
            NoctyCoverArt(
                coverUrl = track.coverUrl,
                contentDescription = track.title,
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.combinedClickable(
                        onClick = onOpenArtist,
                        onLongClick = triggerLongClick
                    )
                )
            }
            if (isPlaying) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(18.dp)
                )
            } else if (track.durationMs > 0L && track.durationMs != 205_000L) {
                Text(
                    text = formatDurationMs(track.durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (track.isFavorite) NoctyPalette.PinkRefractive else colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
