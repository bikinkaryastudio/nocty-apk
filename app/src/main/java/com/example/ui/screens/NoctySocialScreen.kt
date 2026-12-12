package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BlendPlaylistPreview
import com.example.data.model.CritterCatalog
import com.example.data.model.CritterEvolutionStage
import com.example.data.model.RadarFrequencyMatch
import com.example.data.model.SocialFeedItem
import com.example.data.model.SocialUserProfile
import com.example.data.model.SonicTier
import com.example.data.model.Track
import com.example.data.model.TwinPresenceStatus
import com.example.data.model.TwinRoomUiState
import com.example.data.model.UserProfile
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.IosEmojiText
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyCoverArt
import com.example.ui.components.SonicTierAvatarRing
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme

@Composable
fun NoctySocialScreen(
    profile: UserProfile,
    activeCritterId: String,
    currentTrack: Track?,
    isPlaying: Boolean,
    recentTracks: List<Track>,
    favoriteTracks: List<Track>,
    fallbackTracks: List<Track>,
    myListeningNote: String,
    socialUsers: List<SocialUserProfile>,
    radarMatches: List<RadarFrequencyMatch>,
    socialFeed: List<SocialFeedItem>,
    mutualBlends: List<BlendPlaylistPreview>,
    dmUnreadCount: Int,
    pendingProfileHandle: String?,
    onConsumePendingProfileHandle: () -> Unit,
    onUpdateListeningNote: (String) -> Unit,
    onToggleFollowUser: (String) -> Unit,
    onReactToNote: (String, String) -> Unit,
    onToggleLikeFeed: (String) -> Unit,
    onCommentOnFeed: (String, String) -> Unit,
    onSendSongToFriend: (SocialUserProfile, Track, String) -> Unit,
    onInviteFriendToTwin: (SocialUserProfile) -> Unit,
    onSaveBlendToLibrary: (BlendPlaylistPreview) -> Unit,
    onOpenDm: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    // Twin Lounge passthrough for Layer 3
    twinState: TwinRoomUiState,
    twinServerUrl: String,
    defaultIsPublic: Boolean,
    snitchModeEnabled: Boolean,
    topOverlayPadding: Dp,
    bottomContentPadding: Dp,
    hasIntegratedTopHeader: Boolean,
    onCreateTwinRoom: (String, String, Boolean) -> Unit,
    onJoinTwinRoom: (String, String) -> Unit,
    onLeaveOrEndTwinRoom: () -> Unit,
    onRefreshPublicRooms: () -> Unit,
    onUpdateServerUrl: (String) -> Unit,
    onSendTwinChat: (String) -> Unit,
    onSendTwinPulse: (String) -> Unit,
    onQueueCurrentToTwin: () -> Unit,
    onSyncPlaybackToTwin: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onApproveTwinQueue: (String) -> Unit,
    onRejectTwinQueue: (String) -> Unit,
    onUpdateTwinPresence: (TwinPresenceStatus) -> Unit,
    onToggleSnitchMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    val colors = NoctyTheme.colors
    var selectedLayerTab by remember { mutableIntStateOf(0) } // 0 = Feed & Radar, 1 = Twin & DM Lounge
    var searchQuery by remember { mutableStateOf("") }
    var selectedFriendProfile by remember { mutableStateOf<SocialUserProfile?>(null) }
    var sendSongTargetFriend by remember { mutableStateOf<SocialUserProfile?>(null) }
    var showSendSongSheet by remember { mutableStateOf(false) }
    var showNoteEditor by remember { mutableStateOf(false) }
    var activeBlendPreview by remember { mutableStateOf<BlendPlaylistPreview?>(null) }
    var activeNoteReactTarget by remember { mutableStateOf<SocialUserProfile?>(null) }

    // Sync selected profile sheet if follow state changes
    val liveSelectedProfile = remember(selectedFriendProfile?.id, socialUsers) {
        selectedFriendProfile?.let { sel -> socialUsers.firstOrNull { it.id == sel.id } ?: sel }
    }

    LaunchedEffect(pendingProfileHandle, socialUsers) {
        val handle = pendingProfileHandle ?: return@LaunchedEffect
        val found = socialUsers.firstOrNull {
            it.username.equals(handle, ignoreCase = true) ||
                it.id.equals(handle, ignoreCase = true) ||
                it.friendCode.equals(handle, ignoreCase = true)
        }
        if (found != null) {
            selectedLayerTab = 0
            selectedFriendProfile = found
        }
        onConsumePendingProfileHandle()
    }

    LaunchedEffect(twinState.roomCode) {
        if (twinState.roomCode != null) {
            selectedLayerTab = 1
        }
    }

    val candidateSendTracks = remember(currentTrack, recentTracks, favoriteTracks, fallbackTracks) {
        (listOfNotNull(currentTrack) + recentTracks + favoriteTracks + fallbackTracks).distinctBy { it.id }
    }

    val filteredUsers = remember(searchQuery, socialUsers) {
        val q = searchQuery.trim().removePrefix("@")
        if (q.isBlank()) emptyList()
        else socialUsers.filter { u ->
            u.isPublicAccount && (
                u.username.contains(q, ignoreCase = true) ||
                    u.displayName.contains(q, ignoreCase = true) ||
                    u.friendCode.contains(q, ignoreCase = true)
                )
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalPad = if (maxWidth < 360.dp) 12.dp else 16.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (hasIntegratedTopHeader) Modifier else Modifier.statusBarsPadding())
                .padding(top = topOverlayPadding)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            // Segmented Liquid Glass Control: Feed & Radar <-> Twin & DM Lounge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SocialSegmentedPill(
                            title = if (isIndo) "Feed & Radar" else "Feed & Radar",
                            selected = selectedLayerTab == 0,
                            onClick = { selectedLayerTab = 0 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("social_tab_feed_radar")
                        )
                        SocialSegmentedPill(
                            title = if (isIndo) "Twin & DM" else "Twin & DM",
                            badgeCount = dmUnreadCount,
                            selected = selectedLayerTab == 1,
                            onClick = { selectedLayerTab = 1 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("social_tab_twin_dm")
                        )
                    }
                }

                LiquidGlassSurface(
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .clickable {
                            sendSongTargetFriend = socialUsers.firstOrNull { it.isMutual } ?: socialUsers.firstOrNull()
                            showSendSongSheet = true
                        }
                        .testTag("social_quick_send_song_button")
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = if (isIndo) "Titip lagu ke teman" else "Send song to friend",
                            tint = NoctyPalette.CyanPrism,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = selectedLayerTab,
                transitionSpec = {
                    val spec = spring<Float>(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                    fadeIn(spec) togetherWith fadeOut(spec)
                },
                label = "socialLayerSwitch",
                modifier = Modifier.weight(1f)
            ) { layerIndex ->
                if (layerIndex == 0) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = horizontalPad,
                            end = horizontalPad,
                            top = 4.dp,
                            bottom = bottomContentPadding + 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // LAYER 1A: Live Listening Notes (IG Notes style)
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isIndo) "Catatan Musik Live" else "Live Listening Notes",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = if (isIndo) "Ketuk catatanmu" else "Tap yours",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NoctyPalette.CyanPrism
                                    )
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    item {
                                        OwnNoteBubbleCard(
                                            profile = profile,
                                            activeCritterId = activeCritterId,
                                            currentTrack = currentTrack,
                                            note = myListeningNote,
                                            onClick = { showNoteEditor = true }
                                        )
                                    }
                                    items(socialUsers.filter { it.isPublicAccount }, key = { it.id }) { friend ->
                                        FriendNoteBubbleCard(
                                            friend = friend,
                                            onOpenProfile = { selectedFriendProfile = friend },
                                            onToggleReactStrip = {
                                                activeNoteReactTarget =
                                                    if (activeNoteReactTarget?.id == friend.id) null else friend
                                            }
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = activeNoteReactTarget != null) {
                                    activeNoteReactTarget?.let { target ->
                                        LiquidGlassSurface(
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = if (isIndo) {
                                                        "Reaksi ke @${target.username}:"
                                                    } else {
                                                        "React to @${target.username}:"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.textSecondary
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    listOf("❤️", "🔥", "🎧", "✨", "😭").forEach { emoji ->
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = if (target.noteReactionEmoji == emoji) {
                                                                NoctyPalette.CyanPrism.copy(alpha = 0.28f)
                                                            } else {
                                                                Color.White.copy(alpha = 0.08f)
                                                            },
                                                            modifier = Modifier
                                                                .clickable {
                                                                    onReactToNote(target.id, emoji)
                                                                    activeNoteReactTarget = null
                                                                }
                                                        ) {
                                                            IosEmojiText(
                                                                text = emoji,
                                                                style = MaterialTheme.typography.titleMedium,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

                        // LAYER 1B: Radar Sefrekuensi
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Radar,
                                        contentDescription = null,
                                        tint = NoctyPalette.CyanPrism,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isIndo) "Radar Sefrekuensi" else "Frequency Radar",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(radarMatches, key = { it.user.id }) { match ->
                                        RadarMatchCard(
                                            match = match,
                                            isIndo = isIndo,
                                            onOpenProfile = { selectedFriendProfile = match.user },
                                            onToggleFollow = { onToggleFollowUser(match.user.id) }
                                        )
                                    }
                                }
                            }
                        }

                        // LAYER 2A: Friend Search (@username / NCTY-...)
                        item {
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                        cursorBrush = SolidColor(NoctyPalette.CyanPrism),
                                        decorationBox = { inner ->
                                            if (searchQuery.isEmpty()) {
                                                Text(
                                                    text = if (isIndo) {
                                                        "Cari teman (@username atau kode NCTY-...)"
                                                    } else {
                                                        "Find friends (@username or NCTY-... code)"
                                                    },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.textMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            inner()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("social_friend_search_input")
                                    )
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { searchQuery = "" },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = if (isIndo) "Bersihkan" else "Clear",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (searchQuery.isNotBlank()) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (filteredUsers.isEmpty()) {
                                        Text(
                                            text = if (isIndo) "Akun publik tidak ditemukan." else "No public users matched.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    } else {
                                        filteredUsers.forEach { user ->
                                            FriendSearchResultRow(
                                                user = user,
                                                isIndo = isIndo,
                                                onOpenProfile = { selectedFriendProfile = user },
                                                onToggleFollow = { onToggleFollowUser(user.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // LAYER 2B: Feed Aktivitas Musik
                        item {
                            Text(
                                text = if (isIndo) "Feed Aktivitas Teman" else "Friends Activity Feed",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                        }

                        items(socialFeed, key = { it.id }) { feedItem ->
                            val author = socialUsers.firstOrNull { it.id == feedItem.authorUserId }
                            SocialFeedCard(
                                item = feedItem,
                                isIndo = isIndo,
                                onOpenAuthor = { if (author != null) selectedFriendProfile = author },
                                onPlayTrack = { onPlayTrack(feedItem.track, listOf(feedItem.track)) },
                                onToggleLike = { onToggleLikeFeed(feedItem.id) },
                                onSubmitComment = { text -> onCommentOnFeed(feedItem.id, text) }
                            )
                        }
                    }
                } else {
                    // LAYER 3: Mutual Blends + DM Mutual Shortcut + Embedded NoctyTwinScreen
                    Column(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (mutualBlends.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = NoctyPalette.CyanPrism,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (isIndo) "Mutual Blend" else "Mutual Blends",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        )
                                    }
                                    Text(
                                        text = if (isIndo) "${mutualBlends.size} playlist" else "${mutualBlends.size} playlists",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(mutualBlends, key = { it.friendUserId }) { blend ->
                                        LiquidGlassSurface(
                                            shape = RoundedCornerShape(18.dp),
                                            modifier = Modifier
                                                .width(236.dp)
                                                .clickable { activeBlendPreview = blend }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                NoctyCoverArt(
                                                    coverUrl = blend.playlist.tracks.firstOrNull()?.coverUrl,
                                                    contentDescription = blend.playlist.name,
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = blend.playlist.name,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${blend.matchScore}% Match • ${blend.playlist.tracks.size} lagu",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = NoctyPalette.SuccessMint,
                                                        maxLines = 1
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onSaveBlendToLibrary(blend) },
                                                    modifier = Modifier.size(34.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.BookmarkAdd,
                                                        contentDescription = if (isIndo) "Simpan Blend" else "Save Blend",
                                                        tint = NoctyPalette.CyanPrism,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            LiquidGlassSurface(
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenDm() }
                                    .testTag("social_open_dm_lounge_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MarkChatUnread,
                                        contentDescription = null,
                                        tint = NoctyPalette.CyanPrism,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isIndo) "Nocty DM Mutual" else "Mutual Friends DM",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = if (dmUnreadCount > 0) {
                                                if (isIndo) "$dmUnreadCount pesan baru & lagu titipan" else "$dmUnreadCount new messages & songs"
                                            } else {
                                                if (isIndo) "Chat lirik & kirim lagu privat" else "Private lyric chat & song sharing"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    if (dmUnreadCount > 0) {
                                        Surface(shape = CircleShape, color = Color(0xFFFF3B30)) {
                                            Text(
                                                text = dmUnreadCount.toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        NoctyTwinScreen(
                            profile = profile,
                            twinState = twinState,
                            twinServerUrl = twinServerUrl,
                            defaultIsPublic = defaultIsPublic,
                            currentTrack = currentTrack,
                            isPlaying = isPlaying,
                            topOverlayPadding = 0.dp,
                            bottomContentPadding = bottomContentPadding,
                            hasIntegratedTopHeader = true,
                            onCreateRoom = onCreateTwinRoom,
                            onJoinRoom = onJoinTwinRoom,
                            onLeaveOrEndRoom = onLeaveOrEndTwinRoom,
                            onRefreshPublicRooms = onRefreshPublicRooms,
                            onUpdateServerUrl = onUpdateServerUrl,
                            onSendChat = onSendTwinChat,
                            onSendPulse = onSendTwinPulse,
                            onQueueCurrent = onQueueCurrentToTwin,
                            onSyncNow = onSyncPlaybackToTwin,
                            onTogglePlayPause = onTogglePlayPause,
                            onApproveQueue = onApproveTwinQueue,
                            onRejectQueue = onRejectTwinQueue,
                            onUpdatePresence = onUpdateTwinPresence,
                            snitchModeEnabled = snitchModeEnabled,
                            onToggleSnitchMode = onToggleSnitchMode,
                            onPlayTrack = onPlayTrack,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    liveSelectedProfile?.let { user ->
        SocialFriendProfileSheet(
            user = user,
            onToggleFollow = onToggleFollowUser,
            onOpenSendSong = { friend ->
                selectedFriendProfile = null
                sendSongTargetFriend = friend
                showSendSongSheet = true
            },
            onInviteTwin = { friend ->
                selectedFriendProfile = null
                onInviteFriendToTwin(friend)
                selectedLayerTab = 1
            },
            onPlayTrack = { t, q ->
                selectedFriendProfile = null
                onPlayTrack(t, q)
            },
            onDismiss = { selectedFriendProfile = null }
        )
    }

    if (showSendSongSheet) {
        SendSongBottomSheet(
            friends = socialUsers.filter { it.isPublicAccount },
            initialFriend = sendSongTargetFriend,
            candidateTracks = candidateSendTracks,
            onSendSong = onSendSongToFriend,
            onDismiss = { showSendSongSheet = false }
        )
    }

    if (showNoteEditor) {
        ListeningNoteEditorSheet(
            currentNote = myListeningNote,
            onSaveNote = onUpdateListeningNote,
            onDismiss = { showNoteEditor = false }
        )
    }

    activeBlendPreview?.let { blend ->
        BlendPreviewBottomSheet(
            blend = blend,
            onPlayTrack = onPlayTrack,
            onSaveToLibrary = onSaveBlendToLibrary,
            onDismiss = { activeBlendPreview = null }
        )
    }
}

@Composable
private fun SocialSegmentedPill(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0
) {
    val colors = NoctyTheme.colors
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent,
        border = if (selected) BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)) else null,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) colors.textPrimary else colors.textSecondary,
                maxLines = 1
            )
            if (badgeCount > 0) {
                Spacer(Modifier.width(6.dp))
                Surface(shape = CircleShape, color = Color(0xFFFF3B30)) {
                    Text(
                        text = badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OwnNoteBubbleCard(
    profile: UserProfile,
    activeCritterId: String,
    currentTrack: Track?,
    note: String,
    onClick: () -> Unit
) {
    val colors = NoctyTheme.colors
    val (critterRes, _) = remember(activeCritterId, currentTrack?.id) {
        CritterCatalog.resolvePoseDrawable(
            critterId = activeCritterId,
            isPlaying = currentTrack != null,
            isBuffering = false,
            isNight = false
        )
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(106.dp)
            .clickable(onClick = onClick)
            .testTag("social_own_note_card")
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IosEmojiText(
                    text = note.ifBlank { "Tambah note..." },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit note",
                    tint = NoctyPalette.CyanPrism,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        SonicTierAvatarRing(tier = SonicTier.SONIC_CURATOR, size = 56.dp) {
            Image(
                painter = painterResource(id = critterRes),
                contentDescription = profile.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = currentTrack?.title ?: profile.displayName.substringBefore(" "),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FriendNoteBubbleCard(
    friend: SocialUserProfile,
    onOpenProfile: () -> Unit,
    onToggleReactStrip: () -> Unit
) {
    val colors = NoctyTheme.colors
    val tier = remember(friend.tierNumber) {
        SonicTier.entries.firstOrNull { it.tierNumber == friend.tierNumber } ?: SonicTier.CRATE_DIGGER
    }
    val (critterRes, _) = remember(friend.critterId, friend.currentTrack?.id) {
        CritterCatalog.resolvePoseDrawable(
            critterId = friend.critterId,
            isPlaying = friend.currentTrack != null,
            isBuffering = false,
            isNight = false
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(106.dp)
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleReactStrip)
        ) {
            Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                IosEmojiText(
                    text = friend.listeningNote.ifBlank { "🎵 ${friend.currentTrack?.title.orEmpty()}" },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                friend.noteReactionEmoji?.let { reacted ->
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC14161F),
                        modifier = Modifier.align(Alignment.BottomEnd)
                    ) {
                        IosEmojiText(
                            text = reacted,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        SonicTierAvatarRing(tier = tier, size = 56.dp, onClick = onOpenProfile) {
            Image(
                painter = painterResource(id = critterRes),
                contentDescription = friend.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (friend.currentTrack != null) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = NoctyPalette.SuccessMint,
                    modifier = Modifier.size(11.dp)
                )
            }
            Text(
                text = friend.currentTrack?.title ?: friend.displayName.substringBefore(" "),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RadarMatchCard(
    match: RadarFrequencyMatch,
    isIndo: Boolean,
    onOpenProfile: () -> Unit,
    onToggleFollow: () -> Unit
) {
    val colors = NoctyTheme.colors
    val user = match.user
    LiquidGlassSurface(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .width(226.dp)
            .clickable(onClick = onOpenProfile)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = NoctyPalette.CyanPrism.copy(alpha = 0.18f),
                    border = BorderStroke(0.8.dp, NoctyPalette.CyanPrism.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "${match.matchPercent}% Sefrekuensi",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = NoctyPalette.CyanPrism,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (user.isMutual) {
                    Text(
                        text = "Mutual",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = NoctyPalette.SuccessMint
                    )
                }
            }
            Text(
                text = user.displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isIndo) match.reasonId else match.reasonEn,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Button(
                onClick = onToggleFollow,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (user.isFollowing) Color.White.copy(alpha = 0.14f) else NoctyPalette.CyanPrism,
                    contentColor = if (user.isFollowing) colors.textPrimary else Color.Black
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (user.isFollowing) Icons.Rounded.Check else Icons.Rounded.PersonAdd,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = when {
                        user.isMutual -> "Mutual"
                        user.isFollowing -> if (isIndo) "Mengikuti" else "Following"
                        else -> if (isIndo) "Ikuti" else "Follow"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun FriendSearchResultRow(
    user: SocialUserProfile,
    isIndo: Boolean,
    onOpenProfile: () -> Unit,
    onToggleFollow: () -> Unit
) {
    val colors = NoctyTheme.colors
    LiquidGlassSurface(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenProfile)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "@${user.username} • ${user.friendCode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
            OutlinedButton(
                onClick = onToggleFollow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = when {
                        user.isMutual -> "Mutual"
                        user.isFollowing -> if (isIndo) "Mengikuti" else "Following"
                        else -> if (isIndo) "Ikuti" else "Follow"
                    },
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun SocialFeedCard(
    item: SocialFeedItem,
    isIndo: Boolean,
    onOpenAuthor: () -> Unit,
    onPlayTrack: () -> Unit,
    onToggleLike: () -> Unit,
    onSubmitComment: (String) -> Unit
) {
    val colors = NoctyTheme.colors
    var showComments by remember { mutableStateOf(false) }
    var commentDraft by remember { mutableStateOf("") }
    val (critterRes, _) = remember(item.authorCritterId) {
        CritterCatalog.resolvePoseDrawable(
            critterId = item.authorCritterId,
            isPlaying = false,
            isBuffering = false,
            isNight = false
        )
    }

    LiquidGlassSurface(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAuthor)
            ) {
                Image(
                    painter = painterResource(id = critterRes),
                    contentDescription = item.authorName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(0.8.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.authorName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "@${item.authorHandle} • ${formatSocialRelativeTime(item.createdAtMs, isIndo)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
                if (item.badgeLabel.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = NoctyPalette.AuroraViolet.copy(alpha = 0.22f),
                        border = BorderStroke(0.8.dp, NoctyPalette.AuroraViolet.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = item.badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = NoctyPalette.CyanPrism,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.headline,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = item.caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }

            item.quoteText?.let { quote ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.08f),
                                    NoctyPalette.AuroraViolet.copy(alpha = 0.14f)
                                )
                            )
                        )
                        .padding(12.dp)
                ) {
                    IosEmojiText(
                        text = "“$quote”",
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = colors.textPrimary
                    )
                }
            }

            // Track Play Bar
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.07f),
                border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onPlayTrack)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NoctyCoverArt(
                        coverUrl = item.track.coverUrl,
                        contentDescription = item.track.title,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.track.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = NoctyPalette.CyanPrism
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = if (isIndo) "Putar lagu" else "Play track",
                            tint = Color.Black,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(18.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleLike)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = if (item.isLikedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isIndo) "Suka" else "Like",
                        tint = if (item.isLikedByMe) Color(0xFFFF4D6D) else colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = item.likeCount.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showComments = !showComments }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = if (isIndo) "Komentar" else "Comments",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = item.comments.size.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                }
            }

            AnimatedVisibility(visible = showComments) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item.comments.forEach { c ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "@${c.authorHandle}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = NoctyPalette.CyanPrism
                            )
                            IosEmojiText(
                                text = c.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier.weight(1f)
                        ) {
                            BasicTextField(
                                value = commentDraft,
                                onValueChange = { commentDraft = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(color = colors.textPrimary),
                                cursorBrush = SolidColor(NoctyPalette.CyanPrism),
                                decorationBox = { inner ->
                                    if (commentDraft.isEmpty()) {
                                        Text(
                                            text = if (isIndo) "Tulis komentar..." else "Write a comment...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textMuted
                                        )
                                    }
                                    inner()
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (commentDraft.isNotBlank()) {
                                    onSubmitComment(commentDraft)
                                    commentDraft = ""
                                }
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = if (isIndo) "Kirim komentar" else "Send comment",
                                tint = NoctyPalette.CyanPrism,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
