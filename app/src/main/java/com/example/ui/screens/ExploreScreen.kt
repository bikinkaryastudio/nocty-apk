package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.system.NoctyShazamEngine
import com.example.data.model.CuratedMoodChannel
import com.example.data.model.ShazamHistoryItem
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.IosTrackContextMenuOverlay
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyCoverArt
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ExploreScreen(
    query: String,
    searchResults: List<Track>,
    isSearchLoading: Boolean,
    recentSearches: List<String>,
    shazamHistory: List<ShazamHistoryItem>,
    curatedChannels: List<CuratedMoodChannel>,
    selectedChannelId: String?,
    channelTracks: List<Track>,
    indonesiaHits: List<Track>,
    globalTop50: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    topOverlayPadding: Dp,
    bottomContentPadding: Dp,
    playlists: List<UserPlaylist> = emptyList(),
    favoriteTrackIds: Set<String> = emptySet(),
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onClearHistory: () -> Unit,
    onRecordShazamMatch: (Track) -> Unit,
    onSelectChannel: (CuratedMoodChannel) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit = {},
    onAddToQueue: (Track) -> Unit = {},
    onDownloadOffline: (Track) -> Unit = {},
    onAddToPlaylist: (String, Track) -> Unit = { _, _ -> },
    onCreatePlaylistWithTrack: (String, Track) -> Unit = { _, _ -> },
    onToggleFavorite: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    autoFocusTick: Int = 0,
    isRefreshing: Boolean = false,
    onPullToRefresh: () -> Unit = {},
    hasIntegratedTopHeader: Boolean = false,
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val isIndonesian = strings.language == NoctyLanguage.INDONESIAN
    val activeChannel = curatedChannels.firstOrNull { it.id == selectedChannelId }
    val searchFocusRequester = remember { FocusRequester() }
    val exploreHaze = remember { HazeState() }
    var contextMenuTrack by remember { mutableStateOf<Track?>(null) }

    LaunchedEffect(autoFocusTick) {
        if (autoFocusTick > 0) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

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
            val pool = (indonesiaHits + globalTop50 + searchResults).distinctBy { it.id }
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
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onPullToRefresh,
        modifier = Modifier
            .fillMaxSize()
            .hazeSource(exploreHaze)
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = topOverlayPadding, bottom = bottomContentPadding)
    ) {
        // Active Search Header & Input Box at top
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (hasIntegratedTopHeader) Modifier else Modifier.statusBarsPadding())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.exploreTitle,
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = strings.exploreSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))

                LiquidGlassSurface(
                    shape = CircleShape,
                    elevated = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = {
                            Text(
                                text = strings.searchPlaceholder,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = strings.navExplore,
                                tint = colors.textSecondary
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { onQueryChange("") }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.close,
                                            tint = colors.textSecondary
                                        )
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
                                    modifier = Modifier.testTag("explore_shazam_mic_button")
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
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(searchFocusRequester)
                            .testTag("explore_search_input")
                    )
                }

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
                            modifier = Modifier.size(28.dp),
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
                            modifier = Modifier.height(20.dp)
                        ) {
                            shazamBands.forEach { level ->
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height((6f + level * 14f).dp)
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

        // Live Search Results (when user types a query)
        if (query.isNotBlank()) {
            if (isSearchLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colors.accent)
                    }
                }
            } else if (searchResults.isEmpty()) {
                item {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(strings.noSearchResults, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(strings.tryAnotherKeyword, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text = "${strings.searchResults} (${searchResults.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }
                items(searchResults, key = { "sr_${it.id}" }) { track ->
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
        } else {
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
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            if (shazamHistory.isNotEmpty()) {
                item {
                    Text(
                        text = if (isIndonesian) "Riwayat Identifikasi Shazam" else "Shazam Recognition History",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(shazamHistory, key = { "sh_${it.id}" }) { item ->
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
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = if (isIndonesian) "Favoritkan" else "Favorite",
                                            tint = if (track.isFavorite) NoctyPalette.PinkRefractive else colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onPlayTrack(track, shazamHistory.map { it.track }) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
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
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }

        // Kanal & Tangga Lagu
        item {
            Text(
                text = strings.browseChannels,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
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
                            val selected = channel.id == selectedChannelId
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(22.dp),
                                elevated = selected,
                                accentBorderColor = if (selected) colors.accent else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(90.dp)
                                    .clickable { onSelectChannel(channel) }
                                    .testTag("explore_channel_${channel.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    colors.accent.copy(alpha = if (selected) 0.14f else 0.04f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                        .padding(14.dp)
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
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
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (activeChannel != null && channelTracks.isNotEmpty()) {
            item {
                val title = if (isIndonesian) activeChannel.titleId else activeChannel.titleEn
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
            items(channelTracks.take(10), key = { "ch_${it.id}" }) { track ->
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp)) {
                    TrackListRow(
                        track = track,
                        rank = null,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = track.id == currentTrackId && isPlaying,
                        onPlay = { onPlayTrack(track, channelTracks) },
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

        // Top Hits Indonesia
        if (indonesiaHits.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.topHitsIndonesia,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(indonesiaHits.take(12), key = { _, t -> "exp_id_${t.id}" }) { idx, track ->
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            elevated = track.id == currentTrackId,
                            modifier = Modifier
                                .width(150.dp)
                                .combinedClickable(
                                    onClick = { onPlayTrack(track, indonesiaHits) },
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        contextMenuTrack = track
                                    }
                                )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                NoctyCoverArt(
                                    coverUrl = track.coverUrl,
                                    contentDescription = track.title,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(130.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "#${idx + 1} ${track.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable { onOpenArtist(track.artist) }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Global Top 50
        if (globalTop50.isNotEmpty()) {
            item {
                Text(
                    text = strings.globalTop50,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
            itemsIndexed(globalTop50.take(15), key = { _, t -> "exp_us_${t.id}" }) { index, track ->
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp)) {
                    TrackListRow(
                        track = track,
                        rank = index + 1,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = track.id == currentTrackId && isPlaying,
                        onPlay = { onPlayTrack(track, globalTop50) },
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
    }

    IosTrackContextMenuOverlay(
        track = contextMenuTrack,
        isFavorite = contextMenuTrack?.let { it.isFavorite || it.id in favoriteTrackIds } == true,
        playlists = playlists,
        hazeState = exploreHaze,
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
