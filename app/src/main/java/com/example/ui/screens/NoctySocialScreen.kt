package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.data.model.BlendPlaylistPreview
import com.example.data.model.CritterCatalog
import com.example.data.model.DmFriendThread
import com.example.data.model.RadarFrequencyMatch
import com.example.data.model.SocialFeedItem
import com.example.data.model.SocialUserProfile
import com.example.data.model.SonicTier
import com.example.data.model.Track
import com.example.data.model.TwinParticipant
import com.example.data.model.TwinPresenceStatus
import com.example.data.model.TwinPublicRoomSummary
import com.example.data.model.TwinRoomUiState
import com.example.data.model.UserProfile
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.IosEmojiText
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyCoverArt
import com.example.ui.components.NoctyGlassSwitch
import com.example.ui.components.TwinRoomCoverPreviewModal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme

@OptIn(ExperimentalMaterial3Api::class)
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
    dmThreads: List<DmFriendThread> = emptyList(),
    dmUnreadCount: Int,
    unreadNotificationsCount: Int = 0,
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
    onOpenDmWithHost: (TwinPublicRoomSummary) -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onPlayTrack: (Track, List<Track>) -> Unit,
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
    onToggleTwinVoiceJoin: () -> Unit = {},
    onToggleTwinVoiceMute: () -> Unit = {},
    onSetTwinVoiceSpeaking: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    val colors = NoctyTheme.colors
    val myNickname = remember(profile.displayName) {
        profile.displayName.replace("\n", " ").trim().ifBlank { "NOCTY Listener" }
    }

    var searchQuery by remember { mutableStateOf("") }
    var showAddFriendSheet by remember { mutableStateOf(false) }
    var selectedFriendProfile by remember { mutableStateOf<SocialUserProfile?>(null) }
    var sendSongTargetFriend by remember { mutableStateOf<SocialUserProfile?>(null) }
    var showSendSongSheet by remember { mutableStateOf(false) }
    var showNoteEditor by remember { mutableStateOf(false) }
    var activeBlendPreview by remember { mutableStateOf<BlendPlaylistPreview?>(null) }
    var previewRoom by remember { mutableStateOf<TwinPublicRoomSummary?>(null) }
    var showCreateRoomSheet by remember { mutableStateOf(false) }
    var showJoinCodeSheet by remember { mutableStateOf(false) }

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
            selectedFriendProfile = found
        }
        onConsumePendingProfileHandle()
    }

    val candidateSendTracks = remember(currentTrack, recentTracks, favoriteTracks, fallbackTracks) {
        (listOfNotNull(currentTrack) + recentTracks + favoriteTracks + fallbackTracks).distinctBy { it.id }
    }

    val filteredUsers = remember(searchQuery, socialUsers) {
        val q = searchQuery.trim().removePrefix("@")
        if (q.isBlank()) {
            socialUsers.filter { it.isPublicAccount }
        } else {
            socialUsers.filter { u ->
                u.isPublicAccount && (
                    u.username.contains(q, ignoreCase = true) ||
                        u.displayName.contains(q, ignoreCase = true) ||
                        u.friendCode.contains(q, ignoreCase = true)
                    )
            }
        }
    }

    // Active Twin Room Mode takes full stage with floating Voice Chat Pill
    if (twinState.roomCode != null) {
        NoctyTwinScreen(
            profile = profile,
            twinState = twinState,
            twinServerUrl = twinServerUrl,
            defaultIsPublic = defaultIsPublic,
            currentTrack = currentTrack,
            isPlaying = isPlaying,
            topOverlayPadding = topOverlayPadding,
            bottomContentPadding = bottomContentPadding,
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
            hasIntegratedTopHeader = hasIntegratedTopHeader,
            onOpenDmWithHost = onOpenDmWithHost,
            onToggleVoiceJoin = onToggleTwinVoiceJoin,
            onToggleVoiceMute = onToggleTwinVoiceMute,
            onSetVoiceSpeaking = onSetTwinVoiceSpeaking,
            modifier = modifier.fillMaxSize()
        )
        return
    }

    // Clean Dark Activity Dashboard
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalPad = if (maxWidth < 360.dp) 14.dp else 18.dp
        val publicFriends = remember(socialUsers) { socialUsers.filter { it.isPublicAccount } }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(if (hasIntegratedTopHeader) Modifier else Modifier.statusBarsPadding())
                .padding(top = topOverlayPadding)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = 8.dp,
                bottom = maxOf(bottomContentPadding + 32.dp, 128.dp)
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // 1. Compact Clean Header: NOCTY left + 2 icons right (Add Friend & Notifications)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "NOCTY",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = colors.textPrimary,
                        modifier = Modifier.testTag("social_compact_header_title")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showAddFriendSheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .testTag("social_add_friend_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = if (isIndo) "Tambah Teman" else "Add Friend",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Box {
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .testTag("social_notifications_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsNone,
                                    contentDescription = if (isIndo) "Notifikasi" else "Notifications",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            if (unreadNotificationsCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 9.dp, end = 9.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(NoctyPalette.ErrorRose)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Horizontal Row: "Teman & Aktivitas Live"
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isIndo) "Teman & Aktivitas Live" else "Friends & Live Activity",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        if (twinState.publicRooms.isNotEmpty() || publicFriends.isNotEmpty()) {
                            Text(
                                text = if (isIndo) "Live" else "Live",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = NoctyPalette.SuccessMint
                            )
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Own note / listening avatar bubble
                        item(key = "own_live_bubble") {
                            OwnLiveCircleItem(
                                profile = profile,
                                activeCritterId = activeCritterId,
                                currentTrack = currentTrack,
                                note = myListeningNote,
                                isIndo = isIndo,
                                onClick = { showNoteEditor = true }
                            )
                        }

                        // Merged Twin Capsules for active rooms (2+ listeners or active Twin room)
                        items(twinState.publicRooms, key = { "live_twin_${it.code}" }) { room ->
                            MergedTwinCapsuleItem(
                                room = room,
                                isIndo = isIndo,
                                onClick = { previewRoom = room }
                            )
                        }

                        // Solo active users with thin green online dot & max 2 short lines below
                        items(publicFriends, key = { "live_friend_${it.id}" }) { friend ->
                            SoloLiveFriendItem(
                                friend = friend,
                                onClick = { selectedFriendProfile = friend }
                            )
                        }
                    }
                }
            }

            // 3. Section: "Room Publik / Untuk Kamu"
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isIndo) "Room Publik / Untuk Kamu" else "Public Rooms / For You",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.09f),
                                border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { showJoinCodeSheet = true }
                                    .testTag("social_join_code_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tag,
                                        contentDescription = null,
                                        tint = NoctyPalette.CyanPrism,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isIndo) "Kode" else "Code",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { showCreateRoomSheet = true }
                                    .testTag("social_create_room_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = Color(0xFF0A0C12),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (isIndo) "Buat" else "Create",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0A0C12)
                                    )
                                }
                            }
                        }
                    }

                    if (twinState.publicRooms.isEmpty()) {
                        // Single clean compact block to start the first room or invite a friend
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color(0xFF13151D),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.12f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("social_rooms_single_empty_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.08f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Headphones,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = if (isIndo) "Mulai Room Twin Pertamamu" else "Start Your First Twin Room",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = if (isIndo) {
                                                "Dengar lagu sinkron atau ajak teman masuk room publik."
                                            } else {
                                                "Listen in sync or invite friends into a public room."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { showCreateRoomSheet = true },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = Color(0xFF0A0C12)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("social_empty_start_room_button")
                                    ) {
                                        Text(
                                            text = if (isIndo) "Mulai Room" else "Start Room",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { showAddFriendSheet = true },
                                        shape = CircleShape,
                                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("social_empty_invite_friend_button")
                                    ) {
                                        Text(
                                            text = if (isIndo) "Undang Teman" else "Invite Friend",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(twinState.publicRooms, key = { it.code }) { room ->
                                PublicRoomHorizontalCard(
                                    room = room,
                                    isIndo = isIndo,
                                    onClick = { previewRoom = room }
                                )
                            }
                        }
                    }
                }
            }

            // 4. Clean DM Mutual Portal (single streamlined card)
            item {
                NoctyDmMutualPortalCard(
                    dmThreads = dmThreads,
                    dmUnreadCount = dmUnreadCount,
                    isIndo = isIndo,
                    onClick = onOpenDm
                )
            }

            // 5. Mutual Blends (only rendered when mutual blends exist, no empty clutter)
            if (mutualBlends.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isIndo) "Mutual Blend" else "Mutual Blends",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(mutualBlends, key = { it.friendUserId }) { blend ->
                                val friendUser = socialUsers.firstOrNull { it.id == blend.friendUserId }
                                MutualBlendGlassCard(
                                    blend = blend,
                                    myProfile = profile,
                                    myCritterId = activeCritterId,
                                    friendUser = friendUser,
                                    isIndo = isIndo,
                                    fillSingleWidth = mutualBlends.size == 1,
                                    onOpenPreview = { activeBlendPreview = blend },
                                    onInstantPlay = {
                                        val tracks = blend.playlist.tracks
                                        if (tracks.isNotEmpty()) {
                                            onPlayTrack(tracks.first(), tracks)
                                        } else {
                                            activeBlendPreview = blend
                                        }
                                    },
                                    modifier = if (mutualBlends.size == 1) {
                                        Modifier.fillParentMaxWidth()
                                    } else {
                                        Modifier.width(288.dp)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 6. Friends Activity Feed (rendered cleanly only when feed items exist)
            if (socialFeed.isNotEmpty()) {
                item {
                    Text(
                        text = if (isIndo) "Aktivitas Musik" else "Music Activity",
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
        }
    }

    // Orb-Style Room Cover Preview Modal before joining any Public Room
    previewRoom?.let { selectedRoom ->
        TwinRoomCoverPreviewModal(
            room = selectedRoom,
            onDismiss = { previewRoom = null },
            onEnterRoom = { target ->
                previewRoom = null
                onJoinTwinRoom(target.code, myNickname)
            },
            onDmHost = { target ->
                previewRoom = null
                onOpenDmWithHost(target)
            }
        )
    }

    // Add Friend & Frequency Radar Bottom Sheet (triggered from compact header icon)
    if (showAddFriendSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAddFriendSheet = false },
            sheetState = sheetState,
            containerColor = if (colors.isDark) Color(0xF512141D) else Color(0xF8F7F9FC),
            contentColor = colors.textPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .testTag("social_add_friend_sheet"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (isIndo) "Tambah Teman & Radar" else "Add Friends & Radar",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.07f),
                    border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(19.dp)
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
                                        text = if (isIndo) "Cari @username atau kode NCTY-..." else "Search @username or NCTY-... code",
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
                                modifier = Modifier.minimumInteractiveComponentSize()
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

                if (radarMatches.isNotEmpty() && searchQuery.isBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Radar,
                            contentDescription = null,
                            tint = NoctyPalette.CyanPrism,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isIndo) "Sefrekuensi" else "Frequency Matches",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(radarMatches, key = { it.user.id }) { match ->
                            RadarMatchCard(
                                match = match,
                                isIndo = isIndo,
                                onOpenProfile = {
                                    showAddFriendSheet = false
                                    selectedFriendProfile = match.user
                                },
                                onToggleFollow = { onToggleFollowUser(match.user.id) }
                            )
                        }
                    }
                }

                if (filteredUsers.isEmpty()) {
                    Text(
                        text = if (isIndo) {
                            "Belum ada akun publik yang cocok. Bagikan kode temanmu untuk mulai terhubung."
                        } else {
                            "No matching public accounts yet. Share your friend code to connect."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredUsers.take(6).forEach { user ->
                            FriendSearchResultRow(
                                user = user,
                                isIndo = isIndo,
                                onOpenProfile = {
                                    showAddFriendSheet = false
                                    selectedFriendProfile = user
                                },
                                onToggleFollow = { onToggleFollowUser(user.id) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // Create Twin Room Bottom Sheet
    if (showCreateRoomSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var roomName by remember { mutableStateOf("Nocty Lounge") }
        var nickname by remember(myNickname) { mutableStateOf(myNickname) }
        var isPublic by remember(defaultIsPublic) { mutableStateOf(defaultIsPublic) }

        ModalBottomSheet(
            onDismissRequest = { showCreateRoomSheet = false },
            sheetState = sheetState,
            containerColor = if (colors.isDark) Color(0xF512141E) else Color(0xF8F7F9FC),
            contentColor = colors.textPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 22.dp, vertical = 10.dp)
                    .testTag("social_create_room_sheet"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GroupAdd,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isIndo) "Buat Room Twin" else "Create Twin Room",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (isIndo) "Dengar musik bareng & Voice Chat live" else "Listen together with live Voice Chat",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }

                SocialGlassField(
                    label = if (isIndo) "Nama Panggilan" else "Nickname",
                    value = nickname,
                    onValueChange = { nickname = it },
                    placeholder = "NOCTY Listener",
                    fieldModifier = Modifier.testTag("social_create_room_nickname")
                )

                SocialGlassField(
                    label = if (isIndo) "Nama Room" else "Room Name",
                    value = roomName,
                    onValueChange = { roomName = it },
                    placeholder = "Nocty Lounge",
                    fieldModifier = Modifier.testTag("social_create_room_name")
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isIndo) "Room Publik (tampil di daftar)" else "Public Room (visible to all)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        )
                        NoctyGlassSwitch(
                            checked = isPublic,
                            onCheckedChange = { isPublic = it },
                            modifier = Modifier.testTag("social_create_room_public_switch")
                        )
                    }
                }

                Button(
                    onClick = {
                        showCreateRoomSheet = false
                        onCreateTwinRoom(nickname.ifBlank { myNickname }, roomName.ifBlank { "Nocty Lounge" }, isPublic)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0A0C12)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("social_confirm_create_room_button")
                ) {
                    Text(
                        text = if (isIndo) "Buat & Masuk Room" else "Create & Enter Room",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    // Join Room by Code Bottom Sheet
    if (showJoinCodeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var joinCode by remember { mutableStateOf("") }
        var nickname by remember(myNickname) { mutableStateOf(myNickname) }

        ModalBottomSheet(
            onDismissRequest = { showJoinCodeSheet = false },
            sheetState = sheetState,
            containerColor = if (colors.isDark) Color(0xF512141E) else Color(0xF8F7F9FC),
            contentColor = colors.textPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 22.dp, vertical = 10.dp)
                    .testTag("social_join_code_sheet"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (isIndo) "Gabung Pakai Kode" else "Join with Room Code",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )

                SocialGlassField(
                    label = if (isIndo) "Kode Room" else "Room Code",
                    value = joinCode,
                    onValueChange = { joinCode = it.uppercase().take(10) },
                    placeholder = "AB12CD",
                    isMonospace = true,
                    fieldModifier = Modifier.testTag("social_join_code_input")
                )

                SocialGlassField(
                    label = if (isIndo) "Nama Panggilan" else "Nickname",
                    value = nickname,
                    onValueChange = { nickname = it },
                    placeholder = "NOCTY Listener"
                )

                Button(
                    onClick = {
                        val code = joinCode.trim()
                        if (code.length >= 4) {
                            showJoinCodeSheet = false
                            onJoinTwinRoom(code, nickname.ifBlank { myNickname })
                        }
                    },
                    enabled = joinCode.trim().length >= 4,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0A0C12)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("social_confirm_join_code_button")
                ) {
                    Text(
                        text = if (isIndo) "Gabung Room" else "Join Room",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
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
private fun OwnLiveCircleItem(
    profile: UserProfile,
    activeCritterId: String,
    currentTrack: Track?,
    note: String,
    isIndo: Boolean,
    onClick: () -> Unit
) {
    val colors = NoctyTheme.colors
    val avatarModel = profile.localAvatarUri?.takeIf { it.isNotBlank() } ?: profile.avatarUrl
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
            .width(74.dp)
            .clickable(onClick = onClick)
            .testTag("social_own_note_card")
    ) {
        Box(modifier = Modifier.size(60.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color(0xFF171923))
                    .border(1.2.dp, Color.White.copy(alpha = 0.26f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (!avatarModel.isNullOrBlank()) {
                    AsyncImage(
                        model = avatarModel,
                        contentDescription = profile.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = critterRes),
                        contentDescription = profile.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(1.5.dp, Color(0xFF0A0B10)),
                modifier = Modifier
                    .size(20.dp)
                    .align(Alignment.BottomEnd)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = if (isIndo) "Edit catatan" else "Edit note",
                        tint = Color(0xFF0A0B10),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isIndo) "Kamu" else "You",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = note.ifBlank { currentTrack?.title ?: if (isIndo) "Tulis note" else "Add note" },
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MergedTwinCapsuleItem(
    room: TwinPublicRoomSummary,
    isIndo: Boolean,
    onClick: () -> Unit
) {
    val colors = NoctyTheme.colors
    val avatars = remember(room.memberPreviews, room.hostName, room.hostAvatarUrl, room.hostCritterId) {
        if (room.memberPreviews.isNotEmpty()) {
            room.memberPreviews.take(3)
        } else {
            listOf(
                TwinParticipant(
                    id = room.hostId.ifBlank { "host" },
                    name = room.hostName,
                    isHost = true,
                    critterId = room.hostCritterId,
                    avatarUrl = room.hostAvatarUrl
                )
            )
        }
    }
    val extra = (room.participantCount - avatars.size).coerceAtLeast(0)
    val capsuleWidth = (66 + (avatars.size - 1).coerceAtLeast(0) * 22 + if (extra > 0) 24 else 0).dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(min = 112.dp, max = 148.dp)
            .clickable(onClick = onClick)
            .testTag("social_merged_twin_capsule_${room.code}")
    ) {
        // Single soft-edged gradient capsule combining overlapping avatars + +N
        Box(
            modifier = Modifier
                .width(capsuleWidth)
                .height(60.dp)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF1F2334),
                            Color(0xFF282038),
                            Color(0xFF182A38)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val stackWidth = (38 + (avatars.size - 1).coerceAtLeast(0) * 20).dp
                Box(
                    modifier = Modifier
                        .width(stackWidth)
                        .height(38.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    avatars.forEachIndexed { idx, p ->
                        val (critterRes, _) = remember(p.critterId) {
                            CritterCatalog.resolvePoseDrawable(
                                critterId = p.critterId,
                                isPlaying = true,
                                isBuffering = false,
                                isNight = true
                            )
                        }
                        Box(
                            modifier = Modifier
                                .offset(x = (idx * 20).dp)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF13151E))
                                .border(1.5.dp, Color(0xFF0A0B10), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!p.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = p.avatarUrl,
                                    contentDescription = p.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = critterRes),
                                    contentDescription = p.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
                if (extra > 0) {
                    Text(
                        text = "+$extra",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = room.name,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = room.currentTrackTitle?.takeIf { it.isNotBlank() }
                ?: if (isIndo) "${room.participantCount} di Twin" else "${room.participantCount} in Twin",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = NoctyPalette.SuccessMint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SoloLiveFriendItem(
    friend: SocialUserProfile,
    onClick: () -> Unit
) {
    val colors = NoctyTheme.colors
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
        modifier = Modifier
            .width(74.dp)
            .clickable(onClick = onClick)
            .testTag("social_live_friend_${friend.id}")
    ) {
        Box(modifier = Modifier.size(60.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color(0xFF171923))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (!friend.avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = friend.avatarUrl,
                        contentDescription = friend.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = critterRes),
                        contentDescription = friend.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            // Thin green online dot
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(NoctyPalette.SuccessMint)
                    .border(1.8.dp, Color(0xFF0A0B10), CircleShape)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = friend.displayName.substringBefore(" "),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = friend.currentTrack?.title ?: friend.listeningNote.ifBlank { "online" },
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PublicRoomHorizontalCard(
    room: TwinPublicRoomSummary,
    isIndo: Boolean,
    onClick: () -> Unit
) {
    val colors = NoctyTheme.colors
    val avatars = remember(room.memberPreviews, room.hostName, room.hostAvatarUrl, room.hostCritterId) {
        if (room.memberPreviews.isNotEmpty()) {
            room.memberPreviews.take(3)
        } else {
            listOf(
                TwinParticipant(
                    id = room.hostId.ifBlank { "host" },
                    name = room.hostName,
                    isHost = true,
                    critterId = room.hostCritterId,
                    avatarUrl = room.hostAvatarUrl
                )
            )
        }
    }
    val extra = (room.participantCount - avatars.size).coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF13151E),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier
            .width(268.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("social_public_room_card_${room.code}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = NoctyPalette.SuccessMint.copy(alpha = 0.14f),
                    border = BorderStroke(0.7.dp, NoctyPalette.SuccessMint.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(NoctyPalette.SuccessMint)
                        )
                        Text(
                            text = room.vibeTag.ifBlank { "LIVE" },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = NoctyPalette.SuccessMint,
                            maxLines = 1
                        )
                    }
                }

                Text(
                    text = room.code,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = colors.textMuted
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!room.currentTrackCover.isNullOrBlank()) {
                    NoctyCoverArt(
                        coverUrl = room.currentTrackCover,
                        contentDescription = room.currentTrackTitle ?: room.name,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = room.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = room.currentTrackTitle?.takeIf { it.isNotBlank() }
                            ?.let { "$it • ${room.currentTrackArtist.orEmpty()}".trimEnd(' ', '•') }
                            ?: "Host: ${room.hostName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val stackWidth = (26 + (avatars.size - 1).coerceAtLeast(0) * 16).dp
                    Box(
                        modifier = Modifier
                            .width(stackWidth)
                            .height(26.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        avatars.forEachIndexed { idx, p ->
                            val (critterRes, _) = remember(p.critterId) {
                                CritterCatalog.resolvePoseDrawable(
                                    critterId = p.critterId,
                                    isPlaying = true,
                                    isBuffering = false,
                                    isNight = true
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .offset(x = (idx * 16).dp)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1A1C26))
                                    .border(1.4.dp, Color(0xFF13151E), CircleShape)
                            ) {
                                if (!p.avatarUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = p.avatarUrl,
                                        contentDescription = p.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = critterRes),
                                        contentDescription = p.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = if (extra > 0) "+$extra" else if (isIndo) "${room.participantCount} aktif" else "${room.participantCount} active",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SocialGlassField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isMonospace: Boolean = false,
    fieldModifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = NoctyPalette.CyanPrism
            )
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = if (isMonospace) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyLarge.fontFamily
                ),
                cursorBrush = SolidColor(NoctyPalette.CyanPrism),
                decorationBox = { inner ->
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                    }
                    inner()
                },
                modifier = fieldModifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MutualBlendGlassCard(
    blend: BlendPlaylistPreview,
    myProfile: UserProfile,
    myCritterId: String,
    friendUser: SocialUserProfile?,
    isIndo: Boolean,
    fillSingleWidth: Boolean,
    onOpenPreview: () -> Unit,
    onInstantPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    val myAvatarModel = myProfile.localAvatarUri?.takeIf { it.isNotBlank() } ?: myProfile.avatarUrl
    val (myCritterRes, _) = remember(myCritterId) {
        CritterCatalog.resolvePoseDrawable(myCritterId, isPlaying = false, isBuffering = false, isNight = false)
    }
    val friendAvatarModel = friendUser?.avatarUrl?.takeIf { it.isNotBlank() }
    val (friendCritterRes, _) = remember(friendUser?.critterId) {
        CritterCatalog.resolvePoseDrawable(
            friendUser?.critterId ?: "kapibara",
            isPlaying = true,
            isBuffering = false,
            isNight = false
        )
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF13151E),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenPreview)
            .testTag("mutual_blend_card_${blend.friendUserId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(62.dp)
                    .height(40.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A1C26))
                        .border(1.8.dp, Color(0xFF0E1018), CircleShape)
                ) {
                    if (!myAvatarModel.isNullOrBlank()) {
                        AsyncImage(
                            model = myAvatarModel,
                            contentDescription = myProfile.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = myCritterRes),
                            contentDescription = myProfile.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .offset(x = 22.dp)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A1C26))
                        .border(1.8.dp, NoctyPalette.CyanPrism.copy(alpha = 0.72f), CircleShape)
                ) {
                    if (!friendAvatarModel.isNullOrBlank()) {
                        AsyncImage(
                            model = friendAvatarModel,
                            contentDescription = blend.friendDisplayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = friendCritterRes),
                            contentDescription = blend.friendDisplayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val displayTitle = if (fillSingleWidth) {
                    blend.playlist.name
                } else {
                    "${if (isIndo) "Kamu" else "You"} & ${blend.friendDisplayName.substringBefore(" ")}"
                }
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${blend.matchScore}% Match • ${blend.playlist.tracks.size} ${if (isIndo) "lagu" else "tracks"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NoctyPalette.SuccessMint,
                    maxLines = 1
                )
            }

            Surface(
                shape = CircleShape,
                color = Color.White,
                modifier = Modifier
                    .size(40.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onInstantPlay)
                    .testTag("mutual_blend_play_${blend.friendUserId}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = if (isIndo) "Putar Blend" else "Play Blend",
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NoctyDmMutualPortalCard(
    dmThreads: List<DmFriendThread>,
    dmUnreadCount: Int,
    isIndo: Boolean,
    onClick: () -> Unit
) {
    val colors = NoctyTheme.colors
    val previewThread = remember(dmThreads) {
        dmThreads.maxByOrNull { thread ->
            val lastTs = thread.messages.lastOrNull()?.timestampMs ?: 0L
            (if (thread.unreadCount > 0) 1_000_000_000_000L else 0L) + lastTs
        }
    }
    val latestMessage = previewThread?.messages?.lastOrNull()
    val (critterRes, _) = remember(previewThread?.critterId) {
        CritterCatalog.resolvePoseDrawable(
            critterId = previewThread?.critterId ?: "kapibara",
            isPlaying = previewThread?.nowPlayingTrack != null,
            isBuffering = false,
            isNight = false
        )
    }

    val snippetText = remember(previewThread, latestMessage, dmUnreadCount, isIndo) {
        when {
            latestMessage?.attachedTrack != null -> {
                val track = latestMessage.attachedTrack
                val sender = if (latestMessage.senderIsMe) {
                    if (isIndo) "Kamu" else "You"
                } else {
                    previewThread.friendName.substringBefore(" ")
                }
                "$sender: 🎵 ${track.title}"
            }
            latestMessage != null -> {
                val sender = if (latestMessage.senderIsMe) {
                    if (isIndo) "Kamu" else "You"
                } else {
                    previewThread.friendName.substringBefore(" ")
                }
                "$sender: ${latestMessage.text}"
            }
            previewThread?.nowPlayingTrack != null -> {
                val tr = previewThread.nowPlayingTrack
                "${previewThread.friendName.substringBefore(" ")} • 🎧 ${tr.title}"
            }
            dmUnreadCount > 0 -> {
                if (isIndo) "$dmUnreadCount pesan baru" else "$dmUnreadCount new messages"
            }
            else -> {
                if (isIndo) "Chat lirik & titip lagu privat" else "Private lyric chat & song sharing"
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF13151E),
        border = BorderStroke(
            0.8.dp,
            if (dmUnreadCount > 0) NoctyPalette.CyanPrism.copy(alpha = 0.44f) else Color.White.copy(alpha = 0.14f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("social_open_dm_lounge_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(modifier = Modifier.size(44.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(0xFF1A1C26))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                ) {
                    val avatarUrl = previewThread?.friendAvatarUrl?.takeIf { it.isNotBlank() }
                    if (avatarUrl != null) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = previewThread.friendName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (previewThread != null) {
                        Image(
                            painter = painterResource(id = critterRes),
                            contentDescription = previewThread.friendName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.MarkChatUnread,
                                contentDescription = null,
                                tint = NoctyPalette.CyanPrism,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isIndo) "Nocty DM Mutual" else "Mutual Friends DM",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1
                )
                IosEmojiText(
                    text = snippetText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (dmUnreadCount > 0) colors.textPrimary else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = if (isIndo) "Buka DM" else "Open DM",
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp)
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
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF171A24),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier
            .width(214.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenProfile)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "${match.matchPercent}% Sefrekuensi",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = NoctyPalette.CyanPrism
            )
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
                    containerColor = if (user.isFollowing) Color.White.copy(alpha = 0.14f) else Color.White,
                    contentColor = if (user.isFollowing) colors.textPrimary else Color.Black
                ),
                shape = CircleShape,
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
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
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
                shape = CircleShape,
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
                        .background(Color.White.copy(alpha = 0.07f))
                        .padding(12.dp)
                ) {
                    IosEmojiText(
                        text = "“$quote”",
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = colors.textPrimary
                    )
                }
            }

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
                    Surface(shape = CircleShape, color = Color.White) {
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
                            modifier = Modifier.minimumInteractiveComponentSize()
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
