package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.example.ui.components.NoctyGlassSwitch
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin
import com.example.data.model.CritterCatalog
import com.example.data.model.CritterPack
import com.example.data.model.NoctyCritterArtwork
import com.example.data.model.SonicTier
import com.example.data.model.Track
import com.example.data.model.TwinConnectionStatus
import com.example.data.model.TwinPresenceStatus
import com.example.data.model.TwinPulseReaction
import com.example.data.model.TwinRoomUiState
import com.example.data.model.UserProfile
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.system.NoctyQrCodeCard
import com.example.ui.components.AppleGlossyStickerBadge
import com.example.ui.components.IosEmojiInputField
import com.example.ui.components.IosEmojiText
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyCoverArt
import com.example.ui.components.SonicTierAvatarRing
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

import com.example.data.model.TwinPublicRoomSummary
import com.example.ui.components.TwinRoomCoverPreviewModal
import com.example.ui.components.TwinRoomStatsDashboard
import com.example.ui.components.TwinVoiceChatPill

@Composable
fun NoctyTwinScreen(
    profile: UserProfile,
    twinState: TwinRoomUiState,
    twinServerUrl: String,
    defaultIsPublic: Boolean,
    currentTrack: Track?,
    isPlaying: Boolean,
    topOverlayPadding: Dp,
    bottomContentPadding: Dp,
    onCreateRoom: (nickname: String, roomName: String, isPublic: Boolean) -> Unit,
    onJoinRoom: (code: String, nickname: String) -> Unit,
    onLeaveOrEndRoom: () -> Unit,
    onRefreshPublicRooms: () -> Unit,
    onUpdateServerUrl: (String) -> Unit,
    onSendChat: (String) -> Unit,
    onSendPulse: (String) -> Unit,
    onQueueCurrent: () -> Unit,
    onSyncNow: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onApproveQueue: (String) -> Unit,
    onRejectQueue: (String) -> Unit,
    onUpdatePresence: (TwinPresenceStatus) -> Unit,
    snitchModeEnabled: Boolean = true,
    onToggleSnitchMode: (Boolean) -> Unit = {},
    onPlayTrack: (Track, List<Track>) -> Unit = { _, _ -> },
    hasIntegratedTopHeader: Boolean = false,
    lobbyHeaderContent: (@Composable () -> Unit)? = null,
    onOpenDmWithHost: (TwinPublicRoomSummary) -> Unit = {},
    onToggleVoiceJoin: () -> Unit = {},
    onToggleVoiceMute: () -> Unit = {},
    onSetVoiceSpeaking: (Boolean) -> Unit = {},
    onMinimizeRoom: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    val isIndonesian = strings.language == NoctyLanguage.INDONESIAN
    val myNickname = profile.displayName.replace("\n", " ").trim()

    Box(modifier = modifier.fillMaxSize()) {
        if (twinState.roomCode == null) {
            TwinLobbyContent(
                defaultNickname = myNickname,
                defaultIsPublic = defaultIsPublic,
                twinState = twinState,
                twinServerUrl = twinServerUrl,
                topOverlayPadding = topOverlayPadding,
                bottomContentPadding = bottomContentPadding,
                onCreateRoom = onCreateRoom,
                onJoinRoom = onJoinRoom,
                onOpenDmWithHost = onOpenDmWithHost,
                onRefreshPublicRooms = onRefreshPublicRooms,
                onUpdateServerUrl = onUpdateServerUrl,
                hasIntegratedTopHeader = hasIntegratedTopHeader,
                lobbyHeaderContent = lobbyHeaderContent
            )
        } else {
            TwinActiveRoomContent(
                twinState = twinState,
                myDisplayName = myNickname,
                currentTrack = twinState.syncedTrack ?: currentTrack,
                isPlaying = isPlaying,
                isIndonesian = isIndonesian,
                snitchModeEnabled = snitchModeEnabled,
                onToggleSnitchMode = onToggleSnitchMode,
                topOverlayPadding = topOverlayPadding,
                bottomContentPadding = bottomContentPadding,
                onLeaveOrEndRoom = onLeaveOrEndRoom,
                onSendChat = onSendChat,
                onSendPulse = onSendPulse,
                onQueueCurrent = onQueueCurrent,
                onSyncNow = onSyncNow,
                onTogglePlayPause = onTogglePlayPause,
                onApproveQueue = onApproveQueue,
                onRejectQueue = onRejectQueue,
                onUpdatePresence = onUpdatePresence,
                onToggleVoiceJoin = onToggleVoiceJoin,
                onToggleVoiceMute = onToggleVoiceMute,
                onSetVoiceSpeaking = onSetVoiceSpeaking,
                onPlayTrack = onPlayTrack,
                onMinimizeRoom = onMinimizeRoom,
                hasIntegratedTopHeader = hasIntegratedTopHeader
            )
        }

        twinState.floatingPulses.forEachIndexed { idx, pulse ->
            FloatingPulseBubble(
                pulse = pulse,
                horizontalOffsetDp = ((idx % 4) * 34 - 45).dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 36.dp, bottom = bottomContentPadding + 24.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TwinLobbyContent(
    defaultNickname: String,
    defaultIsPublic: Boolean,
    twinState: TwinRoomUiState,
    twinServerUrl: String,
    topOverlayPadding: Dp,
    bottomContentPadding: Dp,
    onCreateRoom: (String, String, Boolean) -> Unit,
    onJoinRoom: (String, String) -> Unit,
    onOpenDmWithHost: (TwinPublicRoomSummary) -> Unit,
    onRefreshPublicRooms: () -> Unit,
    onUpdateServerUrl: (String) -> Unit,
    hasIntegratedTopHeader: Boolean = false,
    lobbyHeaderContent: (@Composable () -> Unit)? = null
) {
    val strings = LocalNoctyStrings.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val colors = NoctyTheme.colors
    var nickname by remember(defaultNickname) { mutableStateOf(defaultNickname) }
    var roomName by remember { mutableStateOf("Nocty Lounge") }
    var joinCode by remember { mutableStateOf("") }
    var isPublic by remember(defaultIsPublic) { mutableStateOf(defaultIsPublic) }
    var showServerField by remember { mutableStateOf(false) }
    var editedServerUrl by remember(twinServerUrl) { mutableStateOf(twinServerUrl) }
    var showCreateRoomSheet by remember { mutableStateOf(false) }
    var showJoinCodeSheet by remember { mutableStateOf(false) }
    var previewRoom by remember { mutableStateOf<TwinPublicRoomSummary?>(null) }

    val safeBottomPadding = maxOf(bottomContentPadding + 28.dp, 116.dp)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .then(if (hasIntegratedTopHeader) Modifier else Modifier.statusBarsPadding()),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topOverlayPadding + 4.dp,
            bottom = safeBottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (lobbyHeaderContent != null) {
            item {
                lobbyHeaderContent()
            }
        }

        // Compact 2-Action Liquid Glass Pill Row: "+ Buat Ruang Twin" & "# Gabung Kode"
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = strings.twinTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "• ${if (isIndo) "Dengar bareng" else "Listen live"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { showServerField = !showServerField },
                        modifier = Modifier
                            .size(36.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("twin_server_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = strings.twinServerUrlLabel,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = showServerField) {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TwinGlassBorderlessField(
                                label = strings.twinServerUrlLabel,
                                value = editedServerUrl,
                                onValueChange = { editedServerUrl = it },
                                placeholder = "https://..."
                            )
                            Button(
                                onClick = {
                                    onUpdateServerUrl(editedServerUrl)
                                    showServerField = false
                                },
                                shape = CircleShape,
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text(strings.save)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Primary luminous glass pill: + Buat Ruang Twin
                    val primaryPillBrush = if (colors.isDark) {
                        Brush.horizontalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.94f),
                                Color(0xFFDCEBFF).copy(alpha = 0.92f)
                            )
                        )
                    } else {
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF141724),
                                Color(0xFF232842)
                            )
                        )
                    }
                    val primaryContentColor = if (colors.isDark) Color(0xFF0E1018) else Color.White

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(primaryPillBrush)
                            .border(
                                width = 0.8.dp,
                                color = Color.White.copy(alpha = if (colors.isDark) 0.72f else 0.25f),
                                shape = CircleShape
                            )
                            .clickable { showCreateRoomSheet = true }
                            .padding(horizontal = 14.dp)
                            .testTag("twin_open_create_sheet_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = primaryContentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.twinCreateRoom,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = primaryContentColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Secondary translucent glass pill: # Gabung Kode
                    LiquidGlassSurface(
                        shape = CircleShape,
                        elevated = true,
                        accentBorderColor = Color.White.copy(alpha = 0.26f),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .clickable { showJoinCodeSheet = true }
                            .testTag("twin_open_join_sheet_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tag,
                                contentDescription = null,
                                tint = NoctyPalette.CyanPrism,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.twinJoinRoom,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Elevated Active Public Rooms Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(NoctyPalette.SuccessMint)
                    )
                    Text(
                        text = strings.twinPublicRoomsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
                IconButton(
                    onClick = onRefreshPublicRooms,
                    modifier = Modifier
                        .size(38.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("twin_refresh_public_rooms_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = strings.retryLoad,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        if (twinState.publicRooms.isEmpty()) {
            item {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(24.dp),
                    elevated = true,
                    accentBorderColor = NoctyPalette.AuroraViolet.copy(alpha = 0.32f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("twin_public_rooms_empty_state")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            NoctyPalette.CyanPrism.copy(alpha = 0.28f),
                                            NoctyPalette.AuroraViolet.copy(alpha = 0.14f)
                                        )
                                    )
                                )
                                .border(0.8.dp, Color.White.copy(alpha = 0.24f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = NoctyPalette.CyanPrism,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = if (isIndo) "Belum ada ruang publik aktif" else "No active public rooms yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.twinNoPublicRooms,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            shape = CircleShape,
                            color = NoctyPalette.CyanPrism.copy(alpha = 0.18f),
                            border = BorderStroke(0.8.dp, NoctyPalette.CyanPrism.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showCreateRoomSheet = true }
                                .minimumInteractiveComponentSize()
                                .testTag("twin_start_first_room_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = NoctyPalette.CyanPrism,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isIndo) "Mulai Ruang Pertama" else "Start First Room",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        } else {
            items(twinState.publicRooms, key = { it.code }) { room ->
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    elevated = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { previewRoom = room }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = room.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${room.hostName} • ${room.participantCount}/${room.maxParticipants}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            if (!room.currentTrackTitle.isNullOrBlank()) {
                                Text(
                                    text = "${room.currentTrackTitle} - ${room.currentTrackArtist.orEmpty()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NoctyPalette.CyanPrism,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            shape = CircleShape,
                            color = colors.pillBackground,
                            border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.22f))
                        ) {
                            Text(
                                text = room.code,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    previewRoom?.let { selectedRoom ->
        TwinRoomCoverPreviewModal(
            room = selectedRoom,
            onDismiss = { previewRoom = null },
            onEnterRoom = { target ->
                previewRoom = null
                onJoinRoom(target.code, nickname)
            },
            onDmHost = { target ->
                previewRoom = null
                onOpenDmWithHost(target)
            }
        )
    }

    // Liquid Glass Modal Bottom Sheet: + Buat Ruang Twin
    if (showCreateRoomSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var sheetContentVisible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { sheetContentVisible = true }

        ModalBottomSheet(
            onDismissRequest = { showCreateRoomSheet = false },
            sheetState = sheetState,
            containerColor = if (colors.isDark) Color(0xF512141E) else Color(0xF8F7F9FC),
            contentColor = colors.textPrimary,
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
        ) {
            AnimatedVisibility(
                visible = sheetContentVisible,
                enter = fadeIn() + slideInVertically(
                    initialOffsetY = { it / 5 },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
                exit = fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 22.dp, vertical = 10.dp)
                        .testTag("twin_create_room_sheet"),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(NoctyPalette.AuroraViolet.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GroupAdd,
                                    contentDescription = null,
                                    tint = NoctyPalette.CyanPrism,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = strings.twinCreateRoom,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = if (isIndo) "Atur sesi dengar bersama privat atau publik" else "Configure a private or public listening session",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }

                    TwinGlassBorderlessField(
                        label = strings.twinNicknameLabel,
                        value = nickname,
                        onValueChange = { nickname = it },
                        placeholder = if (isIndo) "Nama panggilanmu..." else "Your nickname...",
                        fieldModifier = Modifier.testTag("twin_nickname_input")
                    )

                    TwinGlassBorderlessField(
                        label = if (isIndo) "Nama Ruang" else "Room Name",
                        value = roomName,
                        onValueChange = { roomName = it },
                        placeholder = "Nocty Lounge",
                        fieldModifier = Modifier.testTag("twin_room_name_input")
                    )

                    LiquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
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
                                text = strings.twinPublicToggle,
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
                                checkedBrush = Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF3B82F6),
                                        NoctyPalette.AuroraViolet
                                    )
                                ),
                                checkedBorderColor = Color(0xFF60A5FA).copy(alpha = 0.72f),
                                modifier = Modifier.testTag("twin_public_toggle_switch")
                            )
                        }
                    }

                    Button(
                        onClick = {
                            showCreateRoomSheet = false
                            onCreateRoom(nickname, roomName, isPublic)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF3B82F6),
                                        NoctyPalette.AuroraViolet
                                    )
                                )
                            )
                            .border(0.8.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                            .testTag("twin_create_room_button")
                    ) {
                        Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.twinCreateRoom,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }

    // Liquid Glass Modal Bottom Sheet: # Gabung Kode
    if (showJoinCodeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var sheetContentVisible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { sheetContentVisible = true }

        ModalBottomSheet(
            onDismissRequest = { showJoinCodeSheet = false },
            sheetState = sheetState,
            containerColor = if (colors.isDark) Color(0xF512141E) else Color(0xF8F7F9FC),
            contentColor = colors.textPrimary,
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
        ) {
            AnimatedVisibility(
                visible = sheetContentVisible,
                enter = fadeIn() + slideInVertically(
                    initialOffsetY = { it / 5 },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
                exit = fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 22.dp, vertical = 10.dp)
                        .testTag("twin_join_code_sheet"),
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
                                .background(NoctyPalette.CyanPrism.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tag,
                                contentDescription = null,
                                tint = NoctyPalette.CyanPrism,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column {
                            Text(
                                text = strings.twinJoinRoom,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (isIndo) "Masukkan kode 6 digit ruang temanmu" else "Enter your friend's 6-character room code",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }

                    TwinGlassBorderlessField(
                        label = if (isIndo) "Kode Ruang" else "Room Code",
                        value = joinCode,
                        onValueChange = { joinCode = it.uppercase().take(10) },
                        placeholder = strings.twinRoomCodePlaceholder,
                        isMonospace = true,
                        fieldModifier = Modifier.testTag("twin_join_code_input")
                    )

                    TwinGlassBorderlessField(
                        label = strings.twinNicknameLabel,
                        value = nickname,
                        onValueChange = { nickname = it },
                        placeholder = if (isIndo) "Nama panggilanmu..." else "Your nickname..."
                    )

                    Button(
                        onClick = {
                            val code = joinCode.trim()
                            if (code.length >= 4) {
                                showJoinCodeSheet = false
                                onJoinRoom(code, nickname)
                            }
                        },
                        enabled = joinCode.trim().length >= 4,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (colors.isDark) Color.White else Color(0xFF141724),
                            contentColor = if (colors.isDark) Color.Black else Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("twin_join_room_button")
                    ) {
                        Text(
                            text = if (isIndo) "Gabung" else "Join",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun TwinGlassBorderlessField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isMonospace: Boolean = false,
    fieldModifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    LiquidGlassSurface(
        shape = RoundedCornerShape(18.dp),
        accentBorderColor = Color.White.copy(alpha = 0.22f),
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
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = if (isMonospace) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyMedium.fontFamily
                            ),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TwinActiveRoomContent(
    twinState: TwinRoomUiState,
    myDisplayName: String,
    currentTrack: Track?,
    isPlaying: Boolean,
    isIndonesian: Boolean,
    snitchModeEnabled: Boolean,
    onToggleSnitchMode: (Boolean) -> Unit,
    topOverlayPadding: Dp,
    bottomContentPadding: Dp,
    onLeaveOrEndRoom: () -> Unit,
    onSendChat: (String) -> Unit,
    onSendPulse: (String) -> Unit,
    onQueueCurrent: () -> Unit,
    onSyncNow: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onApproveQueue: (String) -> Unit,
    onRejectQueue: (String) -> Unit,
    onUpdatePresence: (TwinPresenceStatus) -> Unit,
    onToggleVoiceJoin: () -> Unit,
    onToggleVoiceMute: () -> Unit,
    onSetVoiceSpeaking: (Boolean) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onMinimizeRoom: (() -> Unit)? = null,
    hasIntegratedTopHeader: Boolean = false
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var chatDraft by remember { mutableStateOf("") }
    var showQrInviteSheet by remember { mutableStateOf(false) }
    var showHeaderMenu by remember { mutableStateOf(false) }
    var showVoicePanel by remember { mutableStateOf(false) }
    var codeCopiedFeedback by remember { mutableStateOf(false) }

    val hostParticipant = remember(twinState.participants, myDisplayName) {
        twinState.participants.firstOrNull { it.isHost }
            ?: twinState.participants.firstOrNull()
    }
    val hostDisplayName = hostParticipant?.name?.ifBlank { myDisplayName } ?: myDisplayName
    val heroCoverUrl = currentTrack?.coverUrl ?: hostParticipant?.avatarUrl
    val roomCode = twinState.roomCode.orEmpty().trim().uppercase()
    val deepLinkShareUrl = "https://nocty-official.galleryarkan.my.id/twin?code=${Uri.encode(roomCode)}"

    var sampledTop by remember(heroCoverUrl) { mutableStateOf(Color(0xFF2B214A)) }
    var sampledMid by remember(heroCoverUrl) { mutableStateOf(Color(0xFF141728)) }

    LaunchedEffect(heroCoverUrl) {
        if (heroCoverUrl.isNullOrBlank()) {
            sampledTop = Color(0xFF2B214A)
            sampledMid = Color(0xFF141728)
            return@LaunchedEffect
        }
        val pair = withContext(Dispatchers.IO) {
            runCatching {
                val loader = ImageLoader(context)
                val req = ImageRequest.Builder(context)
                    .data(heroCoverUrl)
                    .size(96)
                    .allowHardware(false)
                    .build()
                val res = loader.execute(req)
                val bitmap = res.image?.toBitmap() ?: return@runCatching null
                val palette = Palette.from(bitmap).maximumColorCount(12).generate()
                val c1 = palette.getDarkVibrantColor(palette.getVibrantColor(0xFF2B214A.toInt()))
                val c2 = palette.getDarkMutedColor(palette.getMutedColor(0xFF141728.toInt()))
                Color(c1) to Color(c2)
            }.getOrNull()
        }
        if (pair != null) {
            sampledTop = pair.first
            sampledMid = pair.second
        }
    }

    LaunchedEffect(codeCopiedFeedback) {
        if (codeCopiedFeedback) {
            delay(1800)
            codeCopiedFeedback = false
        }
    }

    val animTop by animateColorAsState(sampledTop, tween(520), label = "twinHeroTop")
    val animMid by animateColorAsState(sampledMid, tween(520), label = "twinHeroMid")

    fun shareTwinLink() {
        runCatching {
            val shareText = "Gabung dengerin bareng di NOCTY Twin! \uD83C\uDFA7\n" +
                "Room: ${twinState.roomName}\n" +
                "Kode Room: $roomCode\n" +
                deepLinkShareUrl
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            context.startActivity(Intent.createChooser(intent, twinState.roomName))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 0.dp,
                bottom = maxOf(bottomContentPadding + 28.dp, 116.dp)
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Full Atmospheric Cover Hero Header (ambient cover gradient fading smoothly to #000000)
            item(key = "twin_atmospheric_hero_cover") {
                val (hostCritterRes, _) = remember(hostParticipant?.critterId) {
                    CritterCatalog.resolvePoseDrawable(
                        critterId = hostParticipant?.critterId ?: "kapibara",
                        isPlaying = isPlaying,
                        isBuffering = false,
                        isNight = true
                    )
                }
                val listenerPreviews = remember(twinState.participants) {
                    twinState.participants.take(4)
                }
                val extraListeners = (twinState.participants.size - listenerPreviews.size).coerceAtLeast(0)
                val voiceJoinedCount = twinState.participants.count { it.inVoice }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp)
                        .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                ) {
                    if (!heroCoverUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = heroCoverUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .alpha(0.30f)
                                .blur(38.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to animTop.copy(alpha = 0.84f),
                                        0.48f to animMid.copy(alpha = 0.86f),
                                        0.84f to Color(0xF0050609),
                                        1.0f to Color.Black
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (hasIntegratedTopHeader) Modifier else Modifier.statusBarsPadding())
                            .padding(
                                top = topOverlayPadding + 8.dp,
                                start = 6.dp,
                                end = 6.dp,
                                bottom = 16.dp
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Compact Top Bar: Minimize (left) | Copyable Code Pill (center) | QR/Share/Menu (right)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onMinimizeRoom != null) {
                                IconButton(
                                    onClick = onMinimizeRoom,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("twin_minimize_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.36f))
                                            .border(0.6.dp, Color.White.copy(alpha = 0.18f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = if (isIndonesian) "Perkecil Room Twin" else "Minimize Twin Room",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.size(48.dp))
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.36f),
                                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.18f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        if (roomCode.isNotBlank()) {
                                            clipboard.setText(AnnotatedString(roomCode))
                                            codeCopiedFeedback = true
                                        }
                                    }
                                    .testTag("twin_copy_code_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (twinState.connectionStatus == TwinConnectionStatus.CONNECTED) {
                                                    NoctyPalette.SuccessMint
                                                } else {
                                                    NoctyPalette.CyanPrism
                                                }
                                            )
                                    )
                                    Text(
                                        text = if (codeCopiedFeedback) {
                                            if (isIndonesian) "Disalin!" else "Copied!"
                                        } else {
                                            roomCode
                                        },
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White
                                    )
                                    Icon(
                                        imageVector = if (codeCopiedFeedback) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy room code",
                                        tint = if (codeCopiedFeedback) NoctyPalette.SuccessMint else Color.White.copy(alpha = 0.72f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }

                            Box {
                                IconButton(
                                    onClick = { showHeaderMenu = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("twin_qr_invite_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.36f))
                                            .border(0.6.dp, Color.White.copy(alpha = 0.18f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreHoriz,
                                            contentDescription = if (isIndonesian) "Opsi Room" else "Room Options",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showHeaderMenu,
                                    onDismissRequest = { showHeaderMenu = false },
                                    containerColor = Color(0xF5151824)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (isIndonesian) "QR Undangan" else "QR Invite", color = Color.White) },
                                        leadingIcon = { Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = NoctyPalette.AuroraViolet) },
                                        onClick = {
                                            showHeaderMenu = false
                                            showQrInviteSheet = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isIndonesian) "Bagikan Link Room" else "Share Room Link", color = Color.White) },
                                        leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null, tint = NoctyPalette.CyanPrism) },
                                        onClick = {
                                            showHeaderMenu = false
                                            shareTwinLink()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (twinState.isHost) strings.twinEndRoom else strings.twinLeaveRoom,
                                                color = NoctyPalette.ErrorRose,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, tint = NoctyPalette.ErrorRose) },
                                        onClick = {
                                            showHeaderMenu = false
                                            onLeaveOrEndRoom()
                                        },
                                        modifier = Modifier.testTag("twin_leave_or_end_button")
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Centered Circular Artwork / Avatar with Floating Badges around it
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(166.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            // Ambient Halo Glow
                            Box(
                                modifier = Modifier
                                    .size(152.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.22f),
                                                animTop.copy(alpha = 0.16f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )

                            // Main Centered Circle (Track cover or Host avatar)
                            Box(
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF151824))
                                    .border(2.2.dp, Color.White.copy(alpha = 0.78f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!currentTrack?.coverUrl.isNullOrBlank()) {
                                    NoctyCoverArt(
                                        coverUrl = currentTrack?.coverUrl,
                                        contentDescription = currentTrack?.title ?: twinState.roomName,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (!hostParticipant?.avatarUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = hostParticipant?.avatarUrl,
                                        contentDescription = hostDisplayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = hostCritterRes),
                                        contentDescription = hostDisplayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            // Floating Badge 1 (Top-Left): LIVE
                            TwinCoverFloatingBadge(
                                text = "LIVE",
                                dotColor = NoctyPalette.SuccessMint,
                                rotationDeg = -4f,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(x = (-78).dp, y = 10.dp)
                            )

                            // Floating Badge 2 (Top-Right): Mood / Vibe
                            TwinCoverFloatingBadge(
                                text = twinState.vibeTag.ifBlank { "Vibe Malam" },
                                dotColor = NoctyPalette.CyanPrism,
                                rotationDeg = 3.5f,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(x = 80.dp, y = 18.dp)
                            )

                            // Floating Badge 3 (Bottom-Right): Interactive AI Snitch Toggle
                            Surface(
                                shape = CircleShape,
                                color = if (snitchModeEnabled) {
                                    NoctyPalette.AuroraViolet.copy(alpha = 0.34f)
                                } else {
                                    Color.Black.copy(alpha = 0.56f)
                                },
                                border = BorderStroke(
                                    0.8.dp,
                                    if (snitchModeEnabled) NoctyPalette.CyanPrism.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .offset(x = 68.dp, y = (-8).dp)
                                    .rotate(-2.5f)
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { onToggleSnitchMode(!snitchModeEnabled) }
                                    .testTag("twin_snitch_mode_switch")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (snitchModeEnabled) NoctyPalette.CyanPrism else Color.White.copy(alpha = 0.65f),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = if (snitchModeEnabled) "AI Snitch ON" else "AI Snitch",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Bold Centered Room Title & Stats Line
                        IosEmojiText(
                            text = twinState.roomName,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 320.dp)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        val modeLabel = if (twinState.isPublic) {
                            if (isIndonesian) "Publik" else "Public"
                        } else {
                            if (isIndonesian) "Privat" else "Private"
                        }
                        Text(
                            text = if (isIndonesian) {
                                "${twinState.participants.size} Pendengar • $modeLabel • $hostDisplayName"
                            } else {
                                "${twinState.participants.size} Listeners • $modeLabel • $hostDisplayName"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.74f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // 2 Thin Pills: "Kode Room" & "Bagikan"
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.18f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { showQrInviteSheet = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCode2,
                                        contentDescription = null,
                                        tint = NoctyPalette.AuroraViolet,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isIndonesian) "Kode Room" else "Room Code",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.18f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { shareTwinLink() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = null,
                                        tint = NoctyPalette.CyanPrism,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isIndonesian) "Bagikan" else "Share",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Glass Capsule containing Listener Avatar Stack (+N)
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.42f),
                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val stackWidth = (28 + (listenerPreviews.size - 1).coerceAtLeast(0) * 16).dp
                                Box(
                                    modifier = Modifier
                                        .width(stackWidth)
                                        .height(28.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    listenerPreviews.forEachIndexed { idx, p ->
                                        val (pCritterRes, _) = remember(p.critterId) {
                                            CritterCatalog.resolvePoseDrawable(
                                                critterId = p.critterId,
                                                isPlaying = isPlaying,
                                                isBuffering = false,
                                                isNight = true
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .offset(x = (idx * 16).dp)
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF1A1D2B))
                                                .border(1.4.dp, Color.Black, CircleShape),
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
                                                    painter = painterResource(id = pCritterRes),
                                                    contentDescription = p.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = if (extraListeners > 0) {
                                        "+$extraListeners ${if (isIndonesian) "lainnya" else "more"}"
                                    } else if (isIndonesian) {
                                        "${twinState.participants.size} di room"
                                    } else {
                                        "${twinState.participants.size} in room"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // 2 Wide Parallel Glass Buttons: "Suara / Audio" & "Sinkronkan"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 460.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (showVoicePanel || voiceJoinedCount > 0) {
                                    NoctyPalette.SuccessMint.copy(alpha = 0.18f)
                                } else {
                                    Color.White.copy(alpha = 0.12f)
                                },
                                border = BorderStroke(
                                    0.7.dp,
                                    if (showVoicePanel || voiceJoinedCount > 0) {
                                        NoctyPalette.SuccessMint.copy(alpha = 0.55f)
                                    } else {
                                        Color.White.copy(alpha = 0.22f)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { showVoicePanel = !showVoicePanel }
                                    .testTag("twin_hero_voice_button")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (voiceJoinedCount > 0) Icons.Rounded.Mic else Icons.Rounded.Headphones,
                                        contentDescription = null,
                                        tint = if (voiceJoinedCount > 0) NoctyPalette.SuccessMint else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(7.dp))
                                    Text(
                                        text = if (voiceJoinedCount > 0) {
                                            if (isIndonesian) "Suara ($voiceJoinedCount)" else "Audio ($voiceJoinedCount)"
                                        } else {
                                            if (isIndonesian) "Suara / Audio" else "Voice / Audio"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(onClick = onSyncNow)
                                    .testTag("twin_hero_sync_button")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = null,
                                        tint = Color(0xFF0A0C12),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(7.dp))
                                    Text(
                                        text = if (isIndonesian) "Sinkronkan" else "Sync Now",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0A0C12),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Expandable Voice & Room Controls Panel (triggered cleanly from Hero "Suara / Audio" button or when active)
            if (showVoicePanel) {
                item(key = "twin_voice_and_controls_panel") {
                    LiquidGlassSurface(accentBorderColor = NoctyPalette.AuroraViolet, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TwinVoiceChatPill(
                                participants = twinState.participants,
                                myName = myDisplayName,
                                onToggleJoinVoice = onToggleVoiceJoin,
                                onToggleMute = onToggleVoiceMute,
                                onSetSpeaking = onSetVoiceSpeaking,
                                compactTrailingContent = {
                                    OutlinedButton(
                                        onClick = onLeaveOrEndRoom,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, NoctyPalette.ErrorRose.copy(alpha = 0.6f)),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(
                                            text = if (twinState.isHost) strings.twinEndRoom else strings.twinLeaveRoom,
                                            color = NoctyPalette.ErrorRose,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(TwinPresenceStatus.entries) { st ->
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.pillBackground,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable { onUpdatePresence(st) }
                                    ) {
                                        Text(
                                            text = if (isIndonesian) st.labelId else st.labelEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

        // Participant Lounge Header with Circular Glass Avatars & Floating Glossy Reactions
        item {
            val latestPulses = remember(twinState.floatingPulses) {
                twinState.floatingPulses.takeLast(3)
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(twinState.participants, key = { it.id }) { p ->
                    val statusColor = when (p.presence) {
                        TwinPresenceStatus.LISTENING -> NoctyPalette.SuccessMint
                        TwinPresenceStatus.CHILL -> Color(0xFFE5E5EA)
                        TwinPresenceStatus.DND -> NoctyPalette.ErrorRose
                        TwinPresenceStatus.HIDDEN -> colors.textMuted
                    }
                    val matchingPulse = latestPulses.lastOrNull { it.senderName == p.name } ?: latestPulses.lastOrNull()
                    val critterDef = CritterCatalog.findById(p.critterId)
                    val (critterRes, critterAnimated) = CritterCatalog.resolvePoseDrawable(
                        critterId = critterDef.id,
                        isPlaying = isPlaying,
                        isBuffering = false,
                        isNight = false
                    )
                    val participantTier = if (p.isHost) {
                        SonicTier.AURA_ARCHITECT
                    } else {
                        val idx = (kotlin.math.abs(p.name.hashCode()) % SonicTier.entries.size)
                        SonicTier.entries[idx]
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(modifier = Modifier.size(68.dp)) {
                            SonicTierAvatarRing(
                                tier = participantTier,
                                size = 56.dp,
                                ringWidth = 2.8.dp,
                                innerGap = 2.dp,
                                modifier = Modifier.align(Alignment.Center)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    Color(0xFF282A34),
                                                    Color(0xFF14151A)
                                                )
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = p.name.trim().take(1).uppercase().ifEmpty { "N" },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .align(Alignment.BottomStart)
                                    .padding(1.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                                    .border(1.5.dp, Color.Black, CircleShape)
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color(0xCC12141E),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .size(28.dp)
                                    .align(Alignment.BottomEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(2.dp)) {
                                    NoctyCritterArtwork(
                                        resId = critterRes,
                                        isAnimatedWebp = critterAnimated,
                                        contentDescription = critterDef.name,
                                        isDeluxeMythic = critterDef.pack == CritterPack.SECRET_DELUXE_3D,
                                        size = 24.dp
                                    )
                                }
                            }
                            if (matchingPulse != null) {
                                AppleGlossyStickerBadge(
                                    emoji = matchingPulse.emoji,
                                    size = 24.dp,
                                    modifier = Modifier.align(Alignment.TopEnd)
                                )
                            }
                        }
                        Text(
                            text = p.name + if (p.isHost) " ★" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Swipeable Stacked Card Deck (Music, Lyrics, Picture)
        item {
            TwinSwipeableCardDeck(
                currentTrack = currentTrack,
                isPlaying = isPlaying,
                onTogglePlayPause = onTogglePlayPause,
                onSyncNow = onSyncNow,
                onQueueCurrent = onQueueCurrent,
                onCopyLyric = { snippet -> clipboard.setText(AnnotatedString(snippet)) },
                onSendPulse = onSendPulse
            )
        }

        if (twinState.isPublic || twinState.topStreamedTracks.isNotEmpty() || twinState.participants.size > 1) {
            item {
                TwinRoomStatsDashboard(
                    twinState = twinState,
                    isIndonesian = isIndonesian,
                    onPlayTrack = onPlayTrack
                )
            }
        }

        if (twinState.pendingRequests.isNotEmpty() && twinState.isHost) {
            item { Text(strings.twinPendingRequests, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary) }
            items(twinState.pendingRequests, key = { it.queueId }) { req ->
                LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.track.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("${req.track.artist} • ${req.addedByName}", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                        IconButton(onClick = { onApproveQueue(req.queueId) }) {
                            Icon(Icons.Rounded.Check, contentDescription = strings.twinApprove, tint = NoctyPalette.SuccessMint)
                        }
                        IconButton(onClick = { onRejectQueue(req.queueId) }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.twinReject, tint = NoctyPalette.ErrorRose)
                        }
                    }
                }
            }
        }

        if (twinState.queue.isNotEmpty()) {
            item { Text("${strings.twinQueueTitle} (${twinState.queue.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary) }
            items(twinState.queue, key = { it.queueId }) { item ->
                LiquidGlassSurface(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NoctyCoverArt(
                            coverUrl = item.track.coverUrl,
                            contentDescription = item.track.title,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.track.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("${item.track.artist} • ${item.addedByName}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                    }
                }
            }
        }

        item {
            Text(strings.twinChatTitle, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(listOf("❤️", "🔥", "✨", "🎧", "💯")) { emoji ->
                    AppleGlossyStickerBadge(
                        emoji = emoji,
                        size = 42.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("twin_pulse_$emoji"),
                        onClick = { onSendPulse(emoji) }
                    )
                }
                item {
                    Surface(
                        shape = CircleShape,
                        color = NoctyPalette.PinkRefractive.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, NoctyPalette.PinkRefractive.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { onSendPulse("❤️") }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = NoctyPalette.PinkRefractive, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.twinSendPulse, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                        }
                    }
                }
            }
        }

        items(twinState.messages, key = { it.id }) { msg ->
            LiquidGlassSurface(
                shape = RoundedCornerShape(16.dp),
                accentBorderColor = if (msg.isSnitchBot) NoctyPalette.AuroraViolet.copy(alpha = 0.65f) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IosEmojiText(
                        text = msg.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (msg.isSnitchBot) NoctyPalette.CyanPrism else if (msg.isSystem) colors.textPrimary else colors.textSecondary
                    )
                    IosEmojiText(text = msg.text, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    msg.attachedTrack?.let { tr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.pillBackground)
                                .clickable { onPlayTrack(tr, listOf(tr)) }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NoctyCoverArt(
                                coverUrl = tr.coverUrl,
                                contentDescription = tr.title,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr.title, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(tr.artist, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = NoctyPalette.CyanPrism, modifier = Modifier.size(16.dp))
                        }
                    }
                    if (msg.isSnitchBot) {
                        Surface(
                            shape = CircleShape,
                            color = NoctyPalette.CyanPrism.copy(alpha = 0.22f),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    scope.launch {
                                        val bmp = renderSnitchChatBitmap9x16(
                                            context = context,
                                            friendName = twinState.roomName,
                                            snitchText = msg.text,
                                            track = msg.attachedTrack
                                        )
                                        shareSocialCardBitmap(
                                            context = context,
                                            fileName = "nocty_twin_snitch_${msg.id}.png",
                                            shareText = msg.text,
                                            chooserTitle = if (isIndonesian) "Bagikan Chat Snitch 9:16" else "Share Snitch Chat 9:16",
                                            bitmap = bmp
                                        )
                                    }
                                }
                                .testTag("twin_snitch_share_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = NoctyPalette.CyanPrism, modifier = Modifier.size(13.dp))
                                Text(
                                    text = if (isIndonesian) "Bagikan Chat (9:16)" else "Share Chat (9:16)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IosEmojiInputField(
                    value = chatDraft,
                    onValueChange = { chatDraft = it },
                    placeholder = strings.twinChatPlaceholder,
                    maxLines = 1,
                    shape = CircleShape,
                    imeAction = androidx.compose.ui.text.input.ImeAction.Send,
                    onImeAction = {
                        if (chatDraft.isNotBlank()) {
                            onSendChat(chatDraft)
                            chatDraft = ""
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("twin_chat_input")
                )
                Surface(
                    shape = CircleShape,
                    color = colors.accent,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (chatDraft.isNotBlank()) {
                                onSendChat(chatDraft)
                                chatDraft = ""
                            }
                        }
                        .testTag("twin_chat_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = colors.onAccent, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
    }

    val roomCodeForQr = twinState.roomCode?.trim()?.uppercase()
    if (showQrInviteSheet && !roomCodeForQr.isNullOrBlank()) {
        val deepLinkUrl = "https://nocty-official.galleryarkan.my.id/twin?code=${Uri.encode(roomCodeForQr)}"
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showQrInviteSheet = false },
            sheetState = sheetState,
            containerColor = if (colors.isDark) Color(0xF513151C) else Color(0xF8F7F9FC),
            contentColor = colors.textPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (isIndonesian) "Undangan QR Nocty Twin" else "Nocty Twin QR Invite",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = if (isIndonesian) {
                        "Pindai kode QR atau bagikan tautan instan untuk mendengarkan bersama."
                    } else {
                        "Scan this QR code or share the instant link to join this listening room."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                NoctyQrCodeCard(
                    payload = deepLinkUrl,
                    modifier = Modifier.size(216.dp)
                )
                Surface(
                    shape = CircleShape,
                    color = colors.pillBackground,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Text(
                        text = "$roomCodeForQr  •  $deepLinkUrl",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { clipboard.setText(AnnotatedString(deepLinkUrl)) },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("twin_qr_copy_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isIndonesian) "Salin Link" else "Copy Link")
                    }
                    Button(
                        onClick = {
                            runCatching {
                                val inviteMsg = "Gabung dengerin bareng di NOCTY Twin! \uD83C\uDFA7\n" +
                                    "Room: ${twinState.roomName}\n" +
                                    "Kode Room: $roomCodeForQr\n" +
                                    deepLinkUrl
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, inviteMsg)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, strings.share))
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("twin_qr_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.share, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun TwinSwipeableCardDeck(
    currentTrack: Track?,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onSyncNow: () -> Unit,
    onQueueCurrent: () -> Unit,
    onCopyLyric: (String) -> Unit,
    onSendPulse: (String) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val scope = rememberCoroutineScope()
    var activeCardIdx by remember { mutableIntStateOf(0) }
    val dragOffsetX = remember { Animatable(0f) }

    val cardSpecs = listOf(
        Triple(strings.twinCardMusic, Icons.Rounded.MusicNote, Color.White),
        Triple(strings.twinCardLyrics, Icons.Rounded.Lyrics, NoctyPalette.AuroraViolet),
        Triple(strings.twinCardPicture, Icons.Rounded.PhotoLibrary, NoctyPalette.PinkRefractive)
    )

    fun cycleCard(delta: Int) {
        activeCardIdx = (activeCardIdx + delta + 3) % 3
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Vertical pagination dots (iOS card stack indicator)
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            cardSpecs.forEachIndexed { idx, spec ->
                val selected = idx == activeCardIdx
                Box(
                    modifier = Modifier
                        .size(width = 6.dp, height = if (selected) 20.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (selected) spec.third else Color.White.copy(alpha = 0.25f))
                        .clickable { activeCardIdx = idx }
                )
            }
        }

        // Stacked 3-layer deck container
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 14.dp)
        ) {
            // Back card 2
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .height(210.dp)
                    .align(Alignment.BottomCenter)
                    .offset(y = 14.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0x551B1C22))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(26.dp))
            )
            // Back card 1
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .height(210.dp)
                    .align(Alignment.BottomCenter)
                    .offset(y = 7.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0x8822242C))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
            )

            val (cardTitle, cardIcon, cardAccent) = cardSpecs[activeCardIdx]
            LiquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                accentBorderColor = cardAccent,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(dragOffsetX.value.roundToInt(), 0) }
                    .graphicsLayer {
                        rotationZ = (dragOffsetX.value / 42f).coerceIn(-8f, 8f)
                    }
                    .pointerInput(activeCardIdx) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                val settled = dragOffsetX.value
                                scope.launch {
                                    if (settled < -90f) {
                                        cycleCard(1)
                                    } else if (settled > 90f) {
                                        cycleCard(-1)
                                    }
                                    dragOffsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = 0.78f,
                                            stiffness = Spring.StiffnessLow
                                        )
                                    )
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    dragOffsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = 0.78f,
                                            stiffness = Spring.StiffnessLow
                                        )
                                    )
                                }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                scope.launch {
                                    dragOffsetX.snapTo((dragOffsetX.value + dragAmount).coerceIn(-220f, 220f))
                                }
                            }
                        )
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Card Deck Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(cardIcon, contentDescription = cardTitle, tint = cardAccent, modifier = Modifier.size(16.dp))
                            Text(
                                text = cardTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = { cycleCard(-1) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous card", tint = colors.textSecondary)
                            }
                            IconButton(
                                onClick = { cycleCard(1) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next card", tint = colors.textSecondary)
                            }
                        }
                    }

                    when (activeCardIdx) {
                        0 -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                NoctyCoverArt(
                                    coverUrl = currentTrack?.coverUrl,
                                    contentDescription = currentTrack?.title ?: "Twin Player",
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentTrack?.title ?: "No track selected",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = currentTrack?.artist ?: "Play a track from Home or Search",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = onTogglePlayPause,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Play/Pause",
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onSyncNow,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(0.92f)
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = strings.twinSyncNow,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = onQueueCurrent,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1.08f)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = strings.twinAddCurrentTrack,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        1 -> {
                            val lyricSnippet = if (currentTrack != null) {
                                "“${currentTrack.title} — ${currentTrack.artist}”\nListening together in NOCTY Liquid Glass."
                            } else {
                                "“Midnight bass echoes across the room.”"
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                                    .clickable { onCopyLyric(lyricSnippet) }
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = lyricSnippet,
                                    style = MaterialTheme.typography.titleMedium.copy(fontStyle = FontStyle.Italic),
                                    color = Color.White,
                                    textAlign = TextAlign.Start
                                )
                                Text(
                                    text = strings.share,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cardAccent
                                )
                            }
                        }

                        else -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(142.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onSendPulse("✨") }
                            ) {
                                NoctyCoverArt(
                                    coverUrl = currentTrack?.coverUrl,
                                    contentDescription = currentTrack?.title ?: strings.twinCardPicture,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color(0xBB000000))
                                            )
                                        )
                                )
                                Text(
                                    text = currentTrack?.album?.ifBlank { currentTrack.title } ?: strings.twinTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(12.dp)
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
private fun FloatingPulseBubble(
    pulse: TwinPulseReaction,
    horizontalOffsetDp: Dp,
    modifier: Modifier = Modifier
) {
    val rise = remember(pulse.id) { Animatable(0f) }
    val popScale = remember(pulse.id) { Animatable(0.42f) }
    LaunchedEffect(pulse.id) {
        rise.animateTo(1f, tween(durationMillis = 2_250, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(pulse.id) {
        popScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    val yShift = (-196f * rise.value).dp
    val driftPhase = remember(pulse.id) { if ((pulse.id.hashCode() and 1) == 0) 1f else -1f }
    val xWaveShift = (sin(rise.value * PI * 2.0).toFloat() * 14f * driftPhase).dp
    val alpha = when {
        rise.value < 0.12f -> (rise.value / 0.12f).coerceIn(0f, 1f)
        else -> (1f - ((rise.value - 0.12f) / 0.88f)).coerceIn(0f, 1f)
    }

    Surface(
        shape = CircleShape,
        color = Color(0xD811131B),
        border = BorderStroke(1.dp, NoctyPalette.PinkRefractive.copy(alpha = 0.7f)),
        modifier = modifier
            .offset(x = horizontalOffsetDp + xWaveShift, y = yShift)
            .graphicsLayer {
                val s = popScale.value * (1f + 0.08f * (1f - rise.value))
                scaleX = s
                scaleY = s
                this.alpha = alpha
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppleGlossyStickerBadge(emoji = pulse.emoji, size = 24.dp)
            Spacer(modifier = Modifier.width(6.dp))
            Text(pulse.senderName, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}

@Composable
private fun TwinCoverFloatingBadge(
    text: String,
    dotColor: Color,
    rotationDeg: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.50f),
        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.22f)),
        modifier = modifier.rotate(rotationDeg)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}


