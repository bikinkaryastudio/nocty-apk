package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.CuratedMoodChannel
import com.example.data.model.Track
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyCoverArt
import com.example.ui.theme.NoctyTheme

@Composable
fun ExploreScreen(
    curatedChannels: List<CuratedMoodChannel>,
    selectedChannelId: String?,
    channelTracks: List<Track>,
    indonesiaHits: List<Track>,
    globalTop50: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    topOverlayPadding: Dp,
    bottomContentPadding: Dp,
    onOpenSearch: () -> Unit,
    onSelectChannel: (CuratedMoodChannel) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val isIndonesian = strings.language == NoctyLanguage.INDONESIAN
    val activeChannel = curatedChannels.firstOrNull { it.id == selectedChannelId }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = topOverlayPadding, bottom = bottomContentPadding + 68.dp)
        ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                Spacer(modifier = Modifier.height(8.dp))
                LiquidGlassSurface(
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSearch)
                        .testTag("explore_search_pill")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = strings.navSearchOrb,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Mood & Genre Channels Grid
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
                        onOpenArtist = { onOpenArtist(track.artist) }
                    )
                }
            }
        }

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
                                .clickable { onPlayTrack(track, indonesiaHits) }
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
                        onOpenArtist = { onOpenArtist(track.artist) }
                    )
                }
            }
        }
        }

        // Bottom-reachable glass Search capsule right above the navigation dock
        LiquidGlassSurface(
            shape = CircleShape,
            elevated = true,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp)
                .padding(bottom = (bottomContentPadding - 16.dp).coerceAtLeast(88.dp))
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .clickable(onClick = onOpenSearch)
                .testTag("explore_bottom_search_capsule")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = strings.navSearchOrb,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isIndonesian) "Cari Lagu / Artis" else "Search Songs / Artists",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
