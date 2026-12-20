package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.example.data.model.BlendPlaylistPreview
import com.example.data.model.CritterCatalog
import com.example.data.model.DmFriendThread
import com.example.data.model.RadarFrequencyMatch
import com.example.data.model.SocialFeedItem
import com.example.data.model.SocialUserProfile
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private enum class SocialFeedFilter(val labelId: String, val labelEn: String) {
    ALL("Semua", "All"),
    ACTIVE_ROOMS("Room Aktif", "Active Rooms"),
    FRIENDS("Teman", "Friends"),
    PUBLIC("Publik", "Public")
}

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
    remoteSearchResults: List<SocialUserProfile> = emptyList(),
    isSearchingUsers: Boolean = false,
    radarMatches: List<RadarFrequencyMatch>,
    socialFeed: List<SocialFeedItem>,
    mutualBlends: List<BlendPlaylistPreview>,
    dmThreads: List<DmFriendThread> = emptyList(),
    dmUnreadCount: Int,
    unreadNotificationsCount: Int = 0,
    pendingProfileHandle: String?,
    onConsumePendingProfileHandle: () -> Unit,
    onSearchSocialUsers: (String) -> Unit = {},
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
    isTwinRoomMinimized: Boolean = false,
    onMinimizeTwinRoom: () -> Unit = {},
    onExpandTwinRoom: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    val colors = NoctyTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val myNickname = remember(profile.displayName) {
        profile.displayName.replace("\n", " ").trim().ifBlank { "NOCTY Listener" }
    }

    var isSearchMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(SocialFeedFilter.ALL) }
    var showPlusMenu by remember { mutableStateOf(false) }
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

    val publicFriends = remember(socialUsers) {
        socialUsers.filter { it.isPublicAccount }
    }

    LaunchedEffect(isSearchMode, searchQuery) {
        if (isSearchMode) {
            onSearchSocialUsers(searchQuery)
        }
    }

    val filteredUsers = remember(searchQuery, publicFriends, remoteSearchResults, socialUsers) {
        val followStateById = socialUsers.associateBy { it.id }
        val q = searchQuery.trim().removePrefix("@").trim()
        val localMatches = if (q.isBlank()) {
            publicFriends
        } else {
            publicFriends.filter { u ->
                u.username.contains(q, ignoreCase = true) ||
                    u.displayName.contains(q, ignoreCase = true) ||
                    u.friendCode.contains(q, ignoreCase = true)
            }
        }
        val merged = LinkedHashMap<String, SocialUserProfile>()
        for (remote in remoteSearchResults) {
            val local = followStateById[remote.id]
            merged[remote.id] = if (local != null) {
                remote.copy(
                    isFollowing = local.isFollowing,
                    followsMe = local.followsMe,
                    noteReactionEmoji = local.noteReactionEmoji,
                    listeningNote = local.listeningNote.ifBlank { remote.listeningNote },
                    currentTrack = local.currentTrack ?: remote.currentTrack
                )
            } else {
                remote
            }
        }
        for (local in localMatches) {
            merged.putIfAbsent(local.id, local)
        }
        merged.values.toList()
    }

    val visibleFeedItems = remember(activeFilter, socialFeed, socialUsers) {
        when (activeFilter) {
            SocialFeedFilter.ALL -> socialFeed
            SocialFeedFilter.ACTIVE_ROOMS -> emptyList()
            SocialFeedFilter.FRIENDS -> {
                val friendIds = socialUsers.filter { it.isFollowing || it.isMutual }.mapTo(hashSetOf()) { it.id }
                if (friendIds.isEmpty()) socialFeed else socialFeed.filter { it.authorUserId in friendIds }
            }
            SocialFeedFilter.PUBLIC -> socialFeed
        }
    }

    // Active Twin Room Mode takes full stage unless minimized by user
    if (twinState.roomCode != null && !isTwinRoomMinimized) {
        BackHandler(onBack = onMinimizeTwinRoom)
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
            onMinimizeRoom = onMinimizeTwinRoom,
            modifier = modifier.fillMaxSize()
        )
        return
    }

    if (isSearchMode) {
        BackHandler {
            keyboardController?.hide()
            focusManager.clearFocus()
            searchQuery = ""
            isSearchMode = false
        }
    }

    // Clean Dark Liquid Glass Sosial Feed + Smooth iOS Search Transition
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalPad = if (maxWidth < 360.dp) 14.dp else 18.dp
        val minimizedBarAllowance = if (twinState.roomCode != null && isTwinRoomMinimized) 84.dp else 0.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (hasIntegratedTopHeader) Modifier else Modifier.statusBarsPadding())
                .padding(top = topOverlayPadding)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            AnimatedContent(
                targetState = isSearchMode,
                transitionSpec = {
                    val springSpec = spring<Float>(
                        dampingRatio = 0.85f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                    (fadeIn(animationSpec = springSpec) + slideInVertically(
                        initialOffsetY = { if (targetState) -it / 10 else it / 10 },
                        animationSpec = spring(
                            dampingRatio = 0.85f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )) togetherWith (fadeOut(tween(150)) + slideOutVertically(
                        targetOffsetY = { if (targetState) it / 14 else -it / 14 },
                        animationSpec = tween(160)
                    )) using SizeTransform(clip = false)
                },
                label = "socialSearchModeTransition",
                modifier = Modifier.fillMaxSize()
            ) { searching ->
                if (searching) {
                    IosFriendSearchScreenContent(
                        horizontalPad = horizontalPad,
                        bottomContentPadding = bottomContentPadding + minimizedBarAllowance,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        filteredUsers = filteredUsers,
                        isSearching = isSearchingUsers,
                        radarMatches = radarMatches,
                        isIndo = isIndo,
                        onCancelSearch = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            searchQuery = ""
                            isSearchMode = false
                        },
                        onOpenProfile = { user ->
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            selectedFriendProfile = user
                        },
                        onToggleFollow = onToggleFollowUser
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding(),
                        contentPadding = PaddingValues(
                            start = horizontalPad,
                            end = horizontalPad,
                            top = 6.dp,
                            bottom = maxOf(bottomContentPadding + 36.dp, 128.dp) + minimizedBarAllowance
                        ),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        // 1. Minimalist Top Header: Search (left) | "Sosial" (center) | Notification & "+" (right)
                        item(key = "social_top_header") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                            ) {
                                IconButton(
                                    onClick = { isSearchMode = true },
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .minimumInteractiveComponentSize()
                                        .testTag("social_add_friend_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .border(0.6.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = if (isIndo) "Cari Teman" else "Search Friends",
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = if (isIndo) "Sosial" else "Social",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.3).sp
                                    ),
                                    color = colors.textPrimary,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .testTag("social_compact_header_title")
                                )

                                Row(
                                    modifier = Modifier.align(Alignment.CenterEnd),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box {
                                        IconButton(
                                            onClick = onOpenNotifications,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("social_notifications_button")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.08f))
                                                    .border(0.6.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.NotificationsNone,
                                                    contentDescription = if (isIndo) "Notifikasi" else "Notifications",
                                                    tint = colors.textPrimary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        if (unreadNotificationsCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(top = 10.dp, end = 10.dp)
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(NoctyPalette.ErrorRose)
                                            )
                                        }
                                    }

                                    Box {
                                        IconButton(
                                            onClick = { showPlusMenu = true },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("social_header_plus_button")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.12f))
                                                    .border(0.6.dp, Color.White.copy(alpha = 0.18f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = if (isIndo) "Menu Sosial" else "Social Actions",
                                                    tint = colors.textPrimary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = showPlusMenu,
                                            onDismissRequest = { showPlusMenu = false },
                                            containerColor = Color(0xF5151824)
                                        ) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = if (isIndo) "Buat Room Twin" else "Create Twin Room",
                                                        color = Color.White
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.GroupAdd, contentDescription = null, tint = NoctyPalette.AuroraViolet)
                                                },
                                                onClick = {
                                                    showPlusMenu = false
                                                    showCreateRoomSheet = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = if (isIndo) "Gabung Pakai Kode" else "Join by Code",
                                                        color = Color.White
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.Tag, contentDescription = null, tint = NoctyPalette.CyanPrism)
                                                },
                                                onClick = {
                                                    showPlusMenu = false
                                                    showJoinCodeSheet = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = if (isIndo) "Cari & Tambah Teman" else "Search & Add Friends",
                                                        color = Color.White
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = NoctyPalette.SuccessMint)
                                                },
                                                onClick = {
                                                    showPlusMenu = false
                                                    isSearchMode = true
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 2. Horizontal Category Filter Pills + "+ Buat" at the end
                        item(key = "social_filter_row") {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                items(SocialFeedFilter.entries, key = { it.name }) { filter ->
                                    val selected = activeFilter == filter
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) {
                                            Color.White.copy(alpha = 0.16f)
                                        } else {
                                            Color.White.copy(alpha = 0.05f)
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .pressScaleClickable { activeFilter = filter }
                                            .testTag("social_filter_${filter.name.lowercase()}")
                                    ) {
                                        Text(
                                            text = if (isIndo) filter.labelId else filter.labelEn,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) Color.White else colors.textSecondary,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp)
                                        )
                                    }
                                }

                                item(key = "social_filter_create_room") {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .pressScaleClickable { showCreateRoomSheet = true }
                                            .testTag("social_create_room_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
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
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0A0C12),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Live Circle Cluster Row (stacked 2-3 avatars in soft green/purple ring capsule + solo active friends)
                        if (activeFilter != SocialFeedFilter.PUBLIC) {
                            item(key = "social_live_cluster_row") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isIndo) "Aktivitas Live" else "Live Activity",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        )
                                        if (twinState.publicRooms.isNotEmpty() || publicFriends.isNotEmpty()) {
                                            Row(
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
                                                    text = "Live",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = NoctyPalette.SuccessMint
                                                )
                                            }
                                        }
                                    }

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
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

                                        items(twinState.publicRooms, key = { "live_twin_${it.code}" }) { room ->
                                            MergedTwinCapsuleItem(
                                                room = room,
                                                isIndo = isIndo,
                                                onClick = { previewRoom = room }
                                            )
                                        }

                                        if (activeFilter != SocialFeedFilter.ACTIVE_ROOMS) {
                                            items(publicFriends, key = { "live_friend_${it.id}" }) { friend ->
                                                SoloLiveFriendItem(
                                                    friend = friend,
                                                    onClick = { selectedFriendProfile = friend }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Visual Public Rooms Feed (RoundedCornerShape(24.dp) ambient cover dark glass cards)
                        if (activeFilter != SocialFeedFilter.FRIENDS) {
                            item(key = "social_rooms_section_header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isIndo) "Room Twin Publik" else "Public Twin Rooms",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White.copy(alpha = 0.08f),
                                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .pressScaleClickable { showJoinCodeSheet = true }
                                            .testTag("social_join_code_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tag,
                                                contentDescription = null,
                                                tint = NoctyPalette.CyanPrism,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (isIndo) "Gabung Kode" else "Join Code",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textPrimary
                                            )
                                        }
                                    }
                                }
                            }

                            if (twinState.publicRooms.isEmpty()) {
                                item(key = "social_rooms_empty") {
                                    Surface(
                                        shape = RoundedCornerShape(24.dp),
                                        color = Color(0xFF12141C),
                                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.10f)),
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
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(
                                                                    NoctyPalette.AuroraViolet.copy(alpha = 0.25f),
                                                                    NoctyPalette.CyanPrism.copy(alpha = 0.18f)
                                                                )
                                                            )
                                                        ),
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
                                                    onClick = { isSearchMode = true },
                                                    shape = CircleShape,
                                                    border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.20f)),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("social_empty_invite_friend_button")
                                                ) {
                                                    Text(
                                                        text = if (isIndo) "Cari Teman" else "Find Friends",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.textPrimary,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(twinState.publicRooms, key = { "public_room_visual_${it.code}" }) { room ->
                                    PublicRoomVisualCard(
                                        room = room,
                                        isIndo = isIndo,
                                        onJoinOrPreview = { previewRoom = room },
                                        onDmHost = { onOpenDmWithHost(room) },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }

                        // 5. Mutual DM Portal
                        if (activeFilter == SocialFeedFilter.ALL || activeFilter == SocialFeedFilter.FRIENDS) {
                            item(key = "social_dm_portal") {
                                NoctyDmMutualPortalCard(
                                    dmThreads = dmThreads,
                                    dmUnreadCount = dmUnreadCount,
                                    isIndo = isIndo,
                                    onClick = onOpenDm
                                )
                            }
                        }

                        // 6. Mutual Blends
                        if (mutualBlends.isNotEmpty() && (activeFilter == SocialFeedFilter.ALL || activeFilter == SocialFeedFilter.FRIENDS)) {
                            item(key = "social_mutual_blends") {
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

                        // 7. Ambient Visual Feed Cards
                        if (visibleFeedItems.isNotEmpty()) {
                            item(key = "social_feed_header") {
                                Text(
                                    text = if (isIndo) "Aktivitas Musik" else "Music Activity",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                            }

                            items(visibleFeedItems, key = { it.id }) { feedItem ->
                                val author = socialUsers.firstOrNull { it.id == feedItem.authorUserId }
                                SocialFeedCard(
                                    item = feedItem,
                                    isIndo = isIndo,
                                    onOpenAuthor = { if (author != null) selectedFriendProfile = author },
                                    onPlayTrack = { onPlayTrack(feedItem.track, listOf(feedItem.track)) },
                                    onToggleLike = { onToggleLikeFeed(feedItem.id) },
                                    onSubmitComment = { text -> onCommentOnFeed(feedItem.id, text) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }
            }
        }

        // Minimized Room Twin Floating Bar above Mini-Player
        val activeCode = twinState.roomCode
        if (activeCode != null && isTwinRoomMinimized) {
            val voiceCount = twinState.participants.count { it.inVoice }
            val subtitleText = buildString {
                append(activeCode)
                if (voiceCount > 0) {
                    append(" • ")
                    append(if (isIndo) "$voiceCount di suara" else "$voiceCount in voice")
                } else {
                    append(" • ")
                    append(if (isIndo) "${twinState.participants.size} di room" else "${twinState.participants.size} in room")
                }
            }
            LiquidGlassSurface(
                shape = CircleShape,
                accentBorderColor = NoctyPalette.AuroraViolet,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(
                        start = horizontalPad,
                        end = horizontalPad,
                        bottom = maxOf(bottomContentPadding, 16.dp) + 8.dp
                    )
                    .clickable(onClick = onExpandTwinRoom)
                    .testTag("twin_minimized_floating_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = NoctyPalette.AuroraViolet.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, NoctyPalette.AuroraViolet.copy(alpha = 0.55f)),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = null,
                                tint = NoctyPalette.AuroraViolet,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(NoctyPalette.SuccessMint)
                            )
                            IosEmojiText(
                                text = twinState.roomName.ifBlank { "Room Twin" },
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onExpandTwinRoom,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .testTag("twin_mini_expand_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = if (isIndo) "Buka Room Twin" else "Expand Twin Room",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = onLeaveOrEndTwinRoom,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(NoctyPalette.ErrorRose.copy(alpha = 0.16f))
                            .testTag("twin_mini_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (twinState.isHost) {
                                if (isIndo) "Tutup Ruang" else "End Room"
                            } else {
                                if (isIndo) "Keluar Room" else "Leave Room"
                            },
                            tint = NoctyPalette.ErrorRose,
                            modifier = Modifier.size(18.dp)
                        )
                    }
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
            friends = publicFriends,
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

/**
 * Apple iOS Clean Liquid Glassmorphism Friend Search & Add View
 * - 41.dp capsule search bar (0.5.dp border, clear "×" button, animated "Batal" slide-in button)
 * - Inset Grouped 20.dp translucent result container with 0.5.dp hairline dividers
 * - Smooth 60fps spring transitions, imePadding, animateItem(), and 0.96f press scale micro-interactions
 */
@Composable
private fun IosFriendSearchScreenContent(
    horizontalPad: Dp,
    bottomContentPadding: Dp,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    filteredUsers: List<SocialUserProfile>,
    isSearching: Boolean,
    radarMatches: List<RadarFrequencyMatch>,
    isIndo: Boolean,
    onCancelSearch: () -> Unit,
    onOpenProfile: (SocialUserProfile) -> Unit,
    onToggleFollow: (String) -> Unit
) {
    val colors = NoctyTheme.colors
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var showCancelButton by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        showCancelButton = true
        delay(60)
        runCatching { focusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = horizontalPad)
            .testTag("social_add_friend_sheet"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Apple iOS Capsule Search Bar + Animated Slide-In "Batal"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 13.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.textSecondary.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Normal
                        ),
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
                            .focusRequester(focusRequester)
                            .testTag("social_friend_search_input")
                    )

                    AnimatedVisibility(
                        visible = searchQuery.isNotEmpty(),
                        enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.7f, animationSpec = spring(0.85f, Spring.StiffnessMedium)),
                        exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.7f)
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .pressScaleClickable { onSearchQueryChange("") },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.24f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = if (isIndo) "Bersihkan" else "Clear",
                                    tint = Color(0xFF0A0C12),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showCancelButton,
                enter = slideInHorizontally(
                    initialOffsetX = { it / 2 },
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(180)),
                exit = slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut(tween(140))
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .pressScaleClickable(onClick = onCancelSearch)
                        .padding(horizontal = 4.dp, vertical = 8.dp)
                        .testTag("social_friend_search_cancel"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isIndo) "Batal" else "Cancel",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = NoctyPalette.CyanPrism
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.85f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
            contentPadding = PaddingValues(bottom = maxOf(bottomContentPadding + 24.dp, 80.dp)),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (radarMatches.isNotEmpty() && searchQuery.isBlank()) {
                item(key = "ios_search_radar_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                    onOpenProfile = { onOpenProfile(match.user) },
                                    onToggleFollow = { onToggleFollow(match.user.id) }
                                )
                            }
                        }
                    }
                }
            }

            if (isSearching && filteredUsers.isEmpty()) {
                item(key = "ios_search_loading_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 44.dp)
                            .animateItem(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = NoctyPalette.CyanPrism,
                            strokeWidth = 2.2.dp,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = if (isIndo) "Mencari pengguna NOCTY..." else "Searching NOCTY users...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            } else if (filteredUsers.isEmpty()) {
                item(key = "ios_search_empty_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 48.dp)
                            .animateItem(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.12f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (searchQuery.isBlank()) Icons.Rounded.Radar else Icons.Rounded.PersonSearch,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = if (searchQuery.isBlank()) {
                                if (isIndo) "Temukan Teman di NOCTY" else "Find Friends on NOCTY"
                            } else {
                                if (isIndo) "Tidak ada hasil untuk \"$searchQuery\"" else "No results for \"$searchQuery\""
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isIndo) {
                                "Masukkan @username atau kode NCTY- untuk mulai terhubung."
                            } else {
                                "Type @username or an NCTY- code to connect."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                item(key = "ios_search_section_label") {
                    Text(
                        text = if (searchQuery.isBlank()) {
                            if (isIndo) "Disarankan" else "Suggested"
                        } else {
                            if (isIndo) "Hasil Pencarian" else "Search Results"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textMuted,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                // iOS Inset Grouped Result Rows wrapped seamlessly in RoundedCornerShape(20.dp) with 0.5.dp hairline dividers
                itemsIndexed(
                    items = filteredUsers,
                    key = { _, u -> "ios_friend_row_${u.id}" }
                ) { index, user ->
                    val isFirst = index == 0
                    val isLast = index == filteredUsers.lastIndex
                    val itemShape = when {
                        isFirst && isLast -> RoundedCornerShape(20.dp)
                        isFirst -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        isLast -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                        else -> RoundedCornerShape(0.dp)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(
                                fadeInSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                                fadeOutSpec = tween(140),
                                placementSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                            )
                            .clip(itemShape)
                            .background(Color(0xFF141620).copy(alpha = 0.86f))
                    ) {
                        IosGroupedFriendRow(
                            user = user,
                            isIndo = isIndo,
                            onOpenProfile = { onOpenProfile(user) },
                            onToggleFollow = { onToggleFollow(user.id) }
                        )
                        if (!isLast) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = Color.White.copy(alpha = 0.09f),
                                modifier = Modifier.padding(start = 68.dp, end = 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IosGroupedFriendRow(
    user: SocialUserProfile,
    isIndo: Boolean,
    onOpenProfile: () -> Unit,
    onToggleFollow: () -> Unit
) {
    val colors = NoctyTheme.colors
    val (critterRes, _) = remember(user.critterId, user.currentTrack?.id) {
        CritterCatalog.resolvePoseDrawable(
            critterId = user.critterId,
            isPlaying = user.currentTrack != null,
            isBuffering = false,
            isNight = false
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScaleClickable(scaleDown = 0.96f, onClick = onOpenProfile)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(42.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color(0xFF1B1E2B))
                    .border(0.6.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (!user.avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = user.avatarUrl,
                        contentDescription = user.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = critterRes),
                        contentDescription = user.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            if (user.currentTrack != null) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(NoctyPalette.SuccessMint)
                        .border(1.5.dp, Color(0xFF141620), CircleShape)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = user.displayName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "@${user.username} • ${user.friendCode}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = when {
                user.isMutual -> NoctyPalette.SuccessMint.copy(alpha = 0.16f)
                user.isFollowing -> Color.White.copy(alpha = 0.10f)
                else -> Color.White
            },
            border = if (user.isFollowing || user.isMutual) {
                BorderStroke(
                    0.5.dp,
                    if (user.isMutual) NoctyPalette.SuccessMint.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.16f)
                )
            } else null,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .pressScaleClickable(scaleDown = 0.96f, onClick = onToggleFollow)
        ) {
            Text(
                text = when {
                    user.isMutual -> "Mutual"
                    user.isFollowing -> if (isIndo) "Mengikuti" else "Following"
                    else -> if (isIndo) "Tambah" else "Add"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = when {
                    user.isMutual -> NoctyPalette.SuccessMint
                    user.isFollowing -> colors.textPrimary
                    else -> Color(0xFF0A0C12)
                },
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
            )
        }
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
            .width(72.dp)
            .pressScaleClickable(onClick = onClick)
            .testTag("social_own_note_card")
    ) {
        Box(modifier = Modifier.size(60.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color(0xFF171923))
                    .border(1.2.dp, Color.White.copy(alpha = 0.24f), CircleShape),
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
    val capsuleWidth = (64 + (avatars.size - 1).coerceAtLeast(0) * 19 + if (extra > 0) 26 else 0).dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(min = 108.dp, max = 148.dp)
            .pressScaleClickable(onClick = onClick)
            .testTag("social_merged_twin_capsule_${room.code}")
    ) {
        Box(modifier = Modifier.height(60.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .width(capsuleWidth)
                    .height(54.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF1A222E),
                                Color(0xFF231C34),
                                Color(0xFF16272B)
                            )
                        )
                    )
                    .border(
                        width = 1.1.dp,
                        brush = Brush.horizontalGradient(
                            listOf(
                                NoctyPalette.SuccessMint.copy(alpha = 0.60f),
                                NoctyPalette.AuroraViolet.copy(alpha = 0.60f)
                            )
                        ),
                        shape = CircleShape
                    )
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val stackWidth = (36 + (avatars.size - 1).coerceAtLeast(0) * 18).dp
                    Box(
                        modifier = Modifier
                            .width(stackWidth)
                            .height(36.dp),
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
                                    .offset(x = (idx * 18).dp)
                                    .size(36.dp)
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

            // Activity count badge on top-right of capsule
            Surface(
                shape = CircleShape,
                color = NoctyPalette.SuccessMint,
                border = BorderStroke(1.2.dp, Color(0xFF0A0B10)),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Text(
                    text = "${room.participantCount}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF06120D),
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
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
            .width(72.dp)
            .pressScaleClickable(onClick = onClick)
            .testTag("social_live_friend_${friend.id}")
    ) {
        Box(modifier = Modifier.size(60.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color(0xFF171923))
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                NoctyPalette.SuccessMint.copy(alpha = 0.65f),
                                NoctyPalette.AuroraViolet.copy(alpha = 0.50f)
                            )
                        ),
                        shape = CircleShape
                    ),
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

/**
 * Large Visual Ambient Cover Card (24.dp) for Public Twin Rooms:
 * - Top: Host avatar + host name + LIVE status pill
 * - Center: Bold room title & playing track typography
 * - Bottom (translucent glass pill): Stacked listener avatars (+N) on left, DM & Gabung buttons on right
 */
@Composable
private fun PublicRoomVisualCard(
    room: TwinPublicRoomSummary,
    isIndo: Boolean,
    onJoinOrPreview: () -> Unit,
    onDmHost: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (ambientTop, ambientBottom) = rememberAmbientCoverColors(
        coverUrl = room.currentTrackCover,
        fallbackTop = Color(0xFF231F3E),
        fallbackBottom = Color(0xFF10131D)
    )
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
    val (hostCritterRes, _) = remember(room.hostCritterId) {
        CritterCatalog.resolvePoseDrawable(
            critterId = room.hostCritterId.ifBlank { "kapibara" },
            isPlaying = true,
            isBuffering = false,
            isNight = true
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF0E1018))
            .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
            .pressScaleClickable(scaleDown = 0.985f, onClick = onJoinOrPreview)
            .testTag("social_public_room_card_${room.code}")
    ) {
        if (!room.currentTrackCover.isNullOrBlank()) {
            AsyncImage(
                model = room.currentTrackCover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.24f)
                    .blur(26.dp)
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ambientTop.copy(alpha = 0.78f),
                            ambientBottom.copy(alpha = 0.90f),
                            Color(0xF2090B10)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top: Host avatar + Host name + LIVE badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1A1C26))
                            .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                    ) {
                        if (!room.hostAvatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = room.hostAvatarUrl,
                                contentDescription = room.hostName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = hostCritterRes),
                                contentDescription = room.hostName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Column {
                        Text(
                            text = room.hostName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${room.vibeTag.ifBlank { "Live Room" }} • ${room.code}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = Color.White.copy(alpha = 0.68f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = NoctyPalette.SuccessMint.copy(alpha = 0.18f),
                    border = BorderStroke(0.6.dp, NoctyPalette.SuccessMint.copy(alpha = 0.48f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = NoctyPalette.SuccessMint
                        )
                    }
                }
            }

            // Center: Room title & currently playing track
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IosEmojiText(
                        text = room.name,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = room.currentTrackTitle?.takeIf { it.isNotBlank() }
                            ?.let { "🎧 $it — ${room.currentTrackArtist.orEmpty()}".trimEnd(' ', '—') }
                            ?: room.bio.ifBlank { if (isIndo) "Dengar lagu bareng secara langsung" else "Listening live together" },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!room.currentTrackCover.isNullOrBlank()) {
                    NoctyCoverArt(
                        coverUrl = room.currentTrackCover,
                        contentDescription = room.currentTrackTitle ?: room.name,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Bottom Glass Bar: Listener Stack (+N) on left + DM & Gabung quick buttons on right
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.36f),
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val stackWidth = (28 + (avatars.size - 1).coerceAtLeast(0) * 16).dp
                        Box(
                            modifier = Modifier
                                .width(stackWidth)
                                .height(28.dp),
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
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1A1C26))
                                        .border(1.4.dp, Color(0xFF0A0C12), CircleShape)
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
                            text = if (extra > 0) "+$extra" else if (isIndo) "${room.participantCount} dengar" else "${room.participantCount} listening",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onDmHost,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChatBubbleOutline,
                                    contentDescription = "DM Host",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .pressScaleClickable(scaleDown = 0.96f, onClick = onJoinOrPreview)
                        ) {
                            Text(
                                text = if (isIndo) "Gabung" else "Join",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0A0C12),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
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
        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .pressScaleClickable(scaleDown = 0.98f, onClick = onOpenPreview)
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

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .pressScaleClickable(scaleDown = 0.94f, onClick = onInstantPlay)
                    .testTag("mutual_blend_play_${blend.friendUserId}"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier.size(40.dp)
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
            0.7.dp,
            if (dmUnreadCount > 0) NoctyPalette.CyanPrism.copy(alpha = 0.44f) else Color.White.copy(alpha = 0.12f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .pressScaleClickable(scaleDown = 0.985f, onClick = onClick)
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
        color = Color(0xFF151822),
        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier
            .width(206.dp)
            .clip(RoundedCornerShape(20.dp))
            .pressScaleClickable(scaleDown = 0.97f, onClick = onOpenProfile)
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
                    containerColor = if (user.isFollowing) Color.White.copy(alpha = 0.12f) else Color.White,
                    contentColor = if (user.isFollowing) colors.textPrimary else Color(0xFF0A0C12)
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
                        else -> if (isIndo) "Tambah" else "Add"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Large Visual Ambient Cover Feed Card (RoundedCornerShape(24.dp)):
 * - Dark blurred ambient gradient sampled from the track artwork
 * - Top: Author avatar, handle, relative time, optional status badge
 * - Middle: Headline, caption, optional quote, and track preview
 * - Bottom (inside translucent glass pill bar): Listener/reactor indicator on left + Like/Comment/Play on right
 */
@Composable
private fun SocialFeedCard(
    item: SocialFeedItem,
    isIndo: Boolean,
    onOpenAuthor: () -> Unit,
    onPlayTrack: () -> Unit,
    onToggleLike: () -> Unit,
    onSubmitComment: (String) -> Unit,
    modifier: Modifier = Modifier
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
    val (ambientTop, ambientBottom) = rememberAmbientCoverColors(
        coverUrl = item.track.coverUrl,
        fallbackTop = Color(0xFF1D2235),
        fallbackBottom = Color(0xFF0E1018)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF0D0F16))
            .border(0.7.dp, Color.White.copy(alpha = 0.13f), RoundedCornerShape(24.dp))
    ) {
        if (!item.track.coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = item.track.coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.18f)
                    .blur(28.dp)
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ambientTop.copy(alpha = 0.72f),
                            ambientBottom.copy(alpha = 0.88f),
                            Color(0xF5090A10)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top: Author + Time + Badge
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
                        .size(36.dp)
                        .clip(CircleShape)
                        .border(0.8.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.authorName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "@${item.authorHandle} • ${formatSocialRelativeTime(item.createdAtMs, isIndo)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                }
                if (item.badgeLabel.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = NoctyPalette.AuroraViolet.copy(alpha = 0.24f),
                        border = BorderStroke(0.6.dp, NoctyPalette.AuroraViolet.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = item.badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = NoctyPalette.CyanPrism,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Middle: Bold typography + Quote + Track card
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.headline,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = item.caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }

            item.quoteText?.let { quote ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(12.dp)
                ) {
                    IosEmojiText(
                        text = "“$quote”",
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = Color.White
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScaleClickable(scaleDown = 0.985f, onClick = onPlayTrack)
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
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.track.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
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

            // Bottom Glass Pill Bar: Listener/Reactor stack on left + Reactions on right
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.34f),
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = critterRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        )
                        Text(
                            text = if (item.comments.isNotEmpty()) {
                                "+${item.comments.size}"
                            } else {
                                item.authorHandle
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.76f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .pressScaleClickable(scaleDown = 0.94f, onClick = onToggleLike)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (item.isLikedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isIndo) "Suka" else "Like",
                                tint = if (item.isLikedByMe) Color(0xFFFF4D6D) else Color.White.copy(alpha = 0.80f),
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = item.likeCount.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .pressScaleClickable(scaleDown = 0.94f) { showComments = !showComments }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = if (isIndo) "Komentar" else "Comments",
                                tint = Color.White.copy(alpha = 0.80f),
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = item.comments.size.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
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
                                color = Color.White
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

@Composable
private fun rememberAmbientCoverColors(
    coverUrl: String?,
    fallbackTop: Color,
    fallbackBottom: Color
): Pair<Color, Color> {
    val context = LocalContext.current
    var primary by remember(coverUrl) { mutableStateOf(fallbackTop) }
    var secondary by remember(coverUrl) { mutableStateOf(fallbackBottom) }

    LaunchedEffect(coverUrl) {
        if (coverUrl.isNullOrBlank()) {
            primary = fallbackTop
            secondary = fallbackBottom
            return@LaunchedEffect
        }
        val sampled = withContext(Dispatchers.IO) {
            runCatching {
                val loader = ImageLoader(context)
                val req = ImageRequest.Builder(context)
                    .data(coverUrl)
                    .size(72)
                    .allowHardware(false)
                    .build()
                val res = loader.execute(req)
                val bitmap = res.image?.toBitmap() ?: return@runCatching null
                val palette = Palette.from(bitmap).maximumColorCount(8).generate()
                val c1 = palette.getDarkVibrantColor(palette.getVibrantColor(0xFF231F3E.toInt()))
                val c2 = palette.getDarkMutedColor(palette.getMutedColor(0xFF10131D.toInt()))
                Color(c1) to Color(c2)
            }.getOrNull()
        }
        if (sampled != null) {
            primary = sampled.first
            secondary = sampled.second
        }
    }

    val animatedTop by animateColorAsState(
        targetValue = primary,
        animationSpec = tween(420),
        label = "ambientCoverTop"
    )
    val animatedBottom by animateColorAsState(
        targetValue = secondary,
        animationSpec = tween(420),
        label = "ambientCoverBottom"
    )
    return animatedTop to animatedBottom
}

private fun Modifier.pressScaleClickable(
    scaleDown: Float = 0.96f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = onClick
        )
}
