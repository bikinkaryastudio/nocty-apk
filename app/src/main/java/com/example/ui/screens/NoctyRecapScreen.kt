package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.local.PlayEventEntity
import com.example.data.model.CritterCatalog
import com.example.data.model.CritterPack
import com.example.data.model.NoctyCritterArtwork
import com.example.data.model.RecentTrackEntry
import com.example.data.model.Track
import com.example.data.model.UserProfile
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.NoctyCoverArt
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

private val ElectricBlue = Color(0xFF0026FF)
private val NeonLime = Color(0xFFC8FF00)
private val ObsidianCard = Color(0xFF111215)

@Composable
fun NoctyRecapScreen(
    profile: UserProfile,
    playEvents: List<PlayEventEntity>,
    recentEntries: List<RecentTrackEntry>,
    favoriteTracks: List<Track>,
    fallbackPool: List<Track>,
    activeCritterId: String,
    isPlaying: Boolean,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val strings = LocalNoctyStrings.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val scope = rememberCoroutineScope()

    var selectedPeriod by remember { mutableStateOf(RecapPeriod.THIS_YEAR) }
    var showStorySlideshow by remember { mutableStateOf(false) }
    var isSharingCard by remember { mutableStateOf(false) }

    val metrics = remember(selectedPeriod, profile, playEvents, recentEntries, favoriteTracks, fallbackPool, isIndo) {
        computeRecapMetrics(
            period = selectedPeriod,
            profile = profile,
            playEvents = playEvents,
            recentEntries = recentEntries,
            favoriteTracks = favoriteTracks,
            fallbackPool = fallbackPool,
            isIndonesian = isIndo
        )
    }

    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val periodLabel = when (selectedPeriod) {
        RecapPeriod.THIS_YEAR -> if (isIndo) "Tahun Ini" else "This Year"
        RecapPeriod.LAST_30_DAYS -> if (isIndo) "30 Hari Terakhir" else "Last 30 Days"
        RecapPeriod.ALL_TIME -> if (isIndo) "Sepanjang Waktu" else "All Time"
    }

    val activeCritter = remember(activeCritterId) { CritterCatalog.findById(activeCritterId) }
    val (critterRes, critterIsWebp) = remember(activeCritterId, isPlaying) {
        CritterCatalog.resolvePoseDrawable(
            critterId = activeCritterId,
            isPlaying = isPlaying,
            isBuffering = false,
            isNight = false
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF07080B))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("recap_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Nocty Recap",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            if (!isSharingCard) {
                                scope.launch {
                                    isSharingCard = true
                                    val res = NoctyRecapCardExporter.saveAndShareRecapCard(
                                        context = context,
                                        profile = profile,
                                        metrics = metrics,
                                        critterId = activeCritterId,
                                        periodTitle = "$currentYear",
                                        isIndonesian = isIndo
                                    )
                                    isSharingCard = false
                                    res.onSuccess { exported ->
                                        Toast.makeText(
                                            context,
                                            if (isIndo) "Kartu Recap disimpan ke ${exported.displayPath}" else "Recap card saved to ${exported.displayPath}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        }
                        .testTag("recap_top_share_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = strings.shareProfileText,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isIndo) "Bagikan" else "Share",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }

            // 3 Interactive Period Tabs
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                items(RecapPeriod.entries) { period ->
                    val label = when (period) {
                        RecapPeriod.THIS_YEAR -> if (isIndo) "Tahun Ini" else "This Year"
                        RecapPeriod.LAST_30_DAYS -> if (isIndo) "30 Hari Terakhir" else "Last 30 Days"
                        RecapPeriod.ALL_TIME -> if (isIndo) "Sepanjang Waktu" else "All Time"
                    }
                    val active = selectedPeriod == period
                    Surface(
                        shape = CircleShape,
                        color = if (active) Color.White else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, if (active) Color.White else Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { selectedPeriod = period }
                            .testTag("recap_tab_${period.name.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color.Black else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Electric Blue Hero Bento Card (#0026FF)
                item {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = ElectricBlue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recap_hero_blue_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isIndo) "RECAP KAMU • $currentYear" else "YOUR RECAP • $currentYear",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            letterSpacing = TextUnit(1.2f, TextUnitType.Sp)
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .border(2.5.dp, NeonLime, CircleShape)
                                        .background(Color(0xFF0E1228)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val avatar = profile.localAvatarUri ?: profile.avatarUrl
                                    if (!avatar.isNullOrBlank()) {
                                        AsyncImage(
                                            model = avatar,
                                            contentDescription = profile.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_nocty_brand_icon),
                                            contentDescription = profile.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }

                            Column {
                                Text(
                                    text = "${metrics.totalMinutes}",
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = TextUnit(56f, TextUnitType.Sp),
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = if (isIndo) "menit didengarkan ($periodLabel)" else "minutes listened ($periodLabel)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }

                            Text(
                                text = if (isIndo) {
                                    "Kamu memutar ${metrics.songCount} lagu dari ${metrics.artistCount} artis"
                                } else {
                                    "You played ${metrics.songCount} songs from ${metrics.artistCount} artists"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )

                            Surface(
                                shape = CircleShape,
                                color = Color.Black,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        onPlayTrack(metrics.topTrack, metrics.recapPlaylist)
                                        showStorySlideshow = true
                                    }
                                    .testTag("recap_watch_stories_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = NeonLime,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isIndo) "Tonton Recap" else "Watch Recap",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Two-Column Row: GENRE TERATAS (Neon Green #C8FF00) & KARAKTER KAMU (Obsidian Black #111215)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = NeonLime,
                            modifier = Modifier
                                .weight(1f)
                                .height(196.dp)
                                .testTag("recap_top_genre_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isIndo) "GENRE TERATAS" else "TOP GENRE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        letterSpacing = TextUnit(0.8f, TextUnitType.Sp)
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF101216)
                                )
                                Column {
                                    Text(
                                        text = metrics.topGenre,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0A0C10),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (isIndo) {
                                            "${metrics.topGenrePct}% waktu dengar kamu"
                                        } else {
                                            "${metrics.topGenrePct}% of your listening"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xCC101216)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(196.dp)
                                .testTag("recap_character_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isIndo) "KARAKTER KAMU" else "YOUR CHARACTER",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        letterSpacing = TextUnit(0.8f, TextUnitType.Sp)
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    NoctyCritterArtwork(
                                        resId = critterRes,
                                        isAnimatedWebp = critterIsWebp,
                                        contentDescription = activeCritter.name,
                                        isDeluxeMythic = activeCritter.pack == CritterPack.SECRET_DELUXE_3D,
                                        size = 84.dp
                                    )
                                }
                                Column {
                                    Text(
                                        text = activeCritter.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Nocty Critters",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonLime
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Full-width Pill Action: Putar Recap
                item {
                    Button(
                        onClick = {
                            onPlayTrack(metrics.topTrack, metrics.recapPlaylist)
                            Toast.makeText(
                                context,
                                if (isIndo) "Memutar Recap: ${metrics.topTrack.title}" else "Playing Recap: ${metrics.topTrack.title}",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("recap_play_mix_btn")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isIndo) "Putar Recap" else "Play Recap",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // 4. Sorotan 2-Column Bento Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isIndo) "Sorotan" else "Highlights",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HighlightBentoCard(
                                label = if (isIndo) "Bulan paling ramai" else "Busiest month",
                                value = metrics.peakMonth,
                                accent = NeonLime,
                                modifier = Modifier.weight(1f)
                            )
                            HighlightBentoCard(
                                label = if (isIndo) "Jam favorit" else "Favorite hour",
                                value = metrics.favoriteHour,
                                accent = Color(0xFF7DF9FF),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HighlightBentoCard(
                                label = if (isIndo) "Runtutan terpanjang" else "Longest streak",
                                value = "${metrics.longestStreak} ${if (isIndo) "hari" else "days"}",
                                accent = Color(0xFFFFB86C),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = ObsidianCard,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(132.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable { onPlayTrack(metrics.topTrack, metrics.recapPlaylist) }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isIndo) "Lagu teratas" else "Top track",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.65f)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        NoctyCoverArt(
                                            coverUrl = metrics.topTrack.coverUrl,
                                            contentDescription = metrics.topTrack.title,
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = metrics.topTrack.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = metrics.topTrack.artist,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.68f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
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

        // 5-Slide Interactive Story Viewer Overlay
        AnimatedVisibility(
            visible = showStorySlideshow,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            RecapStorySlideshowOverlay(
                profile = profile,
                metrics = metrics,
                critterRes = critterRes,
                critterIsWebp = critterIsWebp,
                critterName = activeCritter.name,
                critterIsMythic = activeCritter.pack == CritterPack.SECRET_DELUXE_3D,
                periodLabel = periodLabel,
                isIndo = isIndo,
                onShareCard = {
                    if (!isSharingCard) {
                        scope.launch {
                            isSharingCard = true
                            val res = NoctyRecapCardExporter.saveAndShareRecapCard(
                                context = context,
                                profile = profile,
                                metrics = metrics,
                                critterId = activeCritterId,
                                periodTitle = "$currentYear",
                                isIndonesian = isIndo
                            )
                            isSharingCard = false
                            res.onSuccess { exported ->
                                Toast.makeText(
                                    context,
                                    if (isIndo) "Tersimpan ke ${exported.displayPath}" else "Saved to ${exported.displayPath}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                },
                onClose = { showStorySlideshow = false }
            )
        }
    }
}

@Composable
private fun HighlightBentoCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = modifier.height(132.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecapStorySlideshowOverlay(
    profile: UserProfile,
    metrics: ComputedRecapMetrics,
    critterRes: Int,
    critterIsWebp: Boolean,
    critterName: String,
    critterIsMythic: Boolean,
    periodLabel: String,
    isIndo: Boolean,
    onShareCard: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    var slideIndex by remember { mutableIntStateOf(0) }
    val totalSlides = 5

    LaunchedEffect(slideIndex) {
        delay(4500L)
        if (slideIndex < totalSlides - 1) slideIndex++ else onClose()
    }

    val slideBrush = when (slideIndex) {
        0 -> Brush.verticalGradient(listOf(ElectricBlue, Color(0xFF060B2A)))
        1 -> Brush.verticalGradient(listOf(Color(0xFF1A1038), Color(0xFF0A0B10)))
        2 -> Brush.verticalGradient(listOf(Color(0xFF121808), Color(0xFF090B0E)))
        3 -> Brush.verticalGradient(listOf(Color(0xFF1D1028), Color(0xFF08090D)))
        else -> Brush.verticalGradient(listOf(ElectricBlue, Color(0xFF0E1420), Color(0xFF090A0D)))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(slideBrush)
            .pointerInput(slideIndex) {
                detectTapGestures { offset ->
                    if (offset.x < size.width * 0.35f) {
                        if (slideIndex > 0) slideIndex--
                    } else {
                        if (slideIndex < totalSlides - 1) slideIndex++ else onClose()
                    }
                }
            }
            .testTag("recap_story_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(totalSlides) { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.25f))
                        ) {
                            if (idx <= slideIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth()
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "NOCTY RECAP • $periodLabel",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    IconButton(onClick = onClose, modifier = Modifier.testTag("recap_story_close_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White)
                    }
                }
            }

            // Slide Main Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.CenterStart
            ) {
                when (slideIndex) {
                    0 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "@${profile.username}",
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonLime
                        )
                        Text(
                            text = "${metrics.totalMinutes} ${if (isIndo) "Menit" else "Minutes"}",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = TextUnit(52f, TextUnitType.Sp)),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = if (isIndo) {
                                "Kamu menyelami ${metrics.songCount} lagu lintas ${metrics.artistCount} artis tanpa henti."
                            } else {
                                "You dove deep into ${metrics.songCount} tracks across ${metrics.artistCount} artists."
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }

                    1 -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            text = if (isIndo) "LAGU TERATAS KAMU" else "YOUR TOP TRACK",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = NeonLime
                        )
                        NoctyCoverArt(
                            coverUrl = metrics.topTrack.coverUrl,
                            contentDescription = metrics.topTrack.title,
                            modifier = Modifier
                                .size(180.dp)
                                .clip(RoundedCornerShape(28.dp))
                        )
                        Text(
                            text = metrics.topTrack.title,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = metrics.topTrack.artist,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }

                    2 -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = if (isIndo) "RITUAL TENGAH MALAM" else "MIDNIGHT RITUAL",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = NeonLime
                        )
                        Text(
                            text = metrics.favoriteHour,
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = TextUnit(60f, TextUnitType.Sp)),
                            fontWeight = FontWeight.ExtraBold,
                            color = NeonLime
                        )
                        Text(
                            text = if (isIndo) {
                                "Jam favoritmu memutar musik, memuncak di bulan ${metrics.peakMonth} dengan ${metrics.longestStreak} hari streak!"
                            } else {
                                "Your favorite listening hour, peaking in ${metrics.peakMonth} with a ${metrics.longestStreak}-day streak!"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                    }

                    3 -> Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = if (isIndo) "KARAKTER DENGAR KAMU" else "YOUR LISTENING COMPANION",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = NeonLime
                        )
                        NoctyCritterArtwork(
                            resId = critterRes,
                            isAnimatedWebp = critterIsWebp,
                            contentDescription = critterName,
                            isDeluxeMythic = critterIsMythic,
                            size = 180.dp
                        )
                        Text(
                            text = critterName,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "${metrics.topGenre} • ${metrics.topGenrePct}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }

                    else -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            text = if (isIndo) "SIAP DIBAGIKAN!" else "READY TO SHARE!",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = NeonLime
                        )
                        Text(
                            text = "${metrics.totalMinutes} min • ${metrics.topGenre}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "#1 ${metrics.topTrack.title} — ${metrics.topTrack.artist}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Button(
                            onClick = onShareCard,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonLime,
                                contentColor = Color.Black
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("recap_share_card_btn")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isIndo) "Simpan / Bagikan Kartu Recap" else "Save / Share Recap Card",
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            Text(
                text = if (isIndo) "Ketuk kanan untuk lanjut • ${slideIndex + 1}/$totalSlides" else "Tap right for next • ${slideIndex + 1}/$totalSlides",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}
