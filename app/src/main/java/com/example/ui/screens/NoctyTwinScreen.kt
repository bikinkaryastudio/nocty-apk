package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    val isIndonesian = strings.language == NoctyLanguage.INDONESIAN

    Box(modifier = modifier.fillMaxSize()) {
        if (twinState.roomCode == null) {
            TwinLobbyContent(
                defaultNickname = profile.displayName.replace("\n", " ").trim(),
                defaultIsPublic = defaultIsPublic,
                twinState = twinState,
                twinServerUrl = twinServerUrl,
                topOverlayPadding = topOverlayPadding,
                bottomContentPadding = bottomContentPadding,
                onCreateRoom = onCreateRoom,
                onJoinRoom = onJoinRoom,
                onRefreshPublicRooms = onRefreshPublicRooms,
                onUpdateServerUrl = onUpdateServerUrl,
                hasIntegratedTopHeader = hasIntegratedTopHeader
            )
        } else {
            TwinActiveRoomContent(
                twinState = twinState,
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
                onPlayTrack = onPlayTrack,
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
    onRefreshPublicRooms: () -> Unit,
    onUpdateServerUrl: (String) -> Unit,
    hasIntegratedTopHeader: Boolean = false
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    var nickname by remember(defaultNickname) { mutableStateOf(defaultNickname) }
    var roomName by remember { mutableStateOf("Nocty Lounge") }
    var joinCode by remember { mutableStateOf("") }
    var isPublic by remember(defaultIsPublic) { mutableStateOf(defaultIsPublic) }
    var showServerField by remember { mutableStateOf(false) }
    var editedServerUrl by remember(twinServerUrl) { mutableStateOf(twinServerUrl) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .then(if (hasIntegratedTopHeader) Modifier else Modifier.statusBarsPadding()),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = topOverlayPadding + 12.dp,
            bottom = bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.twinTitle, style = MaterialTheme.typography.displayMedium, color = colors.textPrimary)
                    Text(strings.twinSubtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
                IconButton(
                    onClick = { showServerField = !showServerField },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = strings.twinServerUrlLabel, tint = colors.textSecondary)
                }
            }
        }

        if (showServerField) {
            item {
                LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editedServerUrl,
                            onValueChange = { editedServerUrl = it },
                            label = { Text(strings.twinServerUrlLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onUpdateServerUrl(editedServerUrl)
                                showServerField = false
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) { Text(strings.save) }
                    }
                }
            }
        }

        item {
            LiquidGlassSurface(
                accentBorderColor = colors.textPrimary.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it },
                        label = { Text(strings.twinNicknameLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("twin_nickname_input")
                    )
                    OutlinedTextField(
                        value = roomName,
                        onValueChange = { roomName = it },
                        label = { Text(strings.twinTitle) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("twin_room_name_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.twinPublicToggle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        NoctyGlassSwitch(checked = isPublic, onCheckedChange = { isPublic = it })
                    }
                    Button(
                        onClick = { onCreateRoom(nickname, roomName, isPublic) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("twin_create_room_button")
                    ) {
                        Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.twinCreateRoom, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }

        item {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = joinCode,
                        onValueChange = { joinCode = it.uppercase().take(10) },
                        placeholder = { Text(strings.twinRoomCodePlaceholder) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("twin_join_code_input")
                    )
                    OutlinedButton(
                        onClick = { onJoinRoom(joinCode, nickname) },
                        enabled = joinCode.trim().length >= 4,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("twin_join_room_button")
                    ) { Text(strings.twinJoinRoom) }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.twinPublicRoomsTitle, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                IconButton(onClick = onRefreshPublicRooms, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Refresh, contentDescription = strings.retryLoad, tint = colors.textSecondary)
                }
            }
        }

        if (twinState.publicRooms.isEmpty()) {
            item {
                LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.twinNoPublicRooms,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(twinState.publicRooms, key = { it.code }) { room ->
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onJoinRoom(room.code, nickname) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(room.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                "${room.hostName} • ${room.participantCount}/${room.maxParticipants}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            if (!room.currentTrackTitle.isNullOrBlank()) {
                                Text(
                                    "${room.currentTrackTitle} - ${room.currentTrackArtist.orEmpty()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(shape = CircleShape, color = colors.pillBackground) {
                            Text(
                                text = room.code,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TwinActiveRoomContent(
    twinState: TwinRoomUiState,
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
    onPlayTrack: (Track, List<Track>) -> Unit,
    hasIntegratedTopHeader: Boolean = false
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var chatDraft by remember { mutableStateOf("") }
    var showQrInviteSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .then(if (hasIntegratedTopHeader) Modifier else Modifier.statusBarsPadding()),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = topOverlayPadding + 12.dp,
            bottom = bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidGlassSurface(accentBorderColor = NoctyPalette.AuroraViolet, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            IosEmojiText(
                                text = twinState.roomName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (twinState.connectionStatus == TwinConnectionStatus.CONNECTED) {
                                    strings.twinConnected
                                } else strings.twinLocalSync,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (twinState.connectionStatus == TwinConnectionStatus.CONNECTED) {
                                    NoctyPalette.SuccessMint
                                } else colors.textSecondary
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.pillBackground,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { showQrInviteSheet = true }
                                    .minimumInteractiveComponentSize()
                                    .testTag("twin_qr_invite_button")
                            ) {
                                Box(
                                    modifier = Modifier.padding(9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCode2,
                                        contentDescription = if (isIndonesian) "QR Undangan" else "QR Invite",
                                        tint = NoctyPalette.AuroraViolet,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = colors.pillBackground,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { twinState.roomCode?.let { clipboard.setText(AnnotatedString(it)) } }
                                    .testTag("twin_copy_code_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        twinState.roomCode.orEmpty(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy room code", tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                            items(TwinPresenceStatus.entries) { st ->
                                Surface(
                                    shape = CircleShape,
                                    color = colors.pillBackground,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onUpdatePresence(st) }
                                ) {
                                    Text(
                                        text = if (isIndonesian) st.labelId else st.labelEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onLeaveOrEndRoom,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, NoctyPalette.ErrorRose.copy(alpha = 0.6f))
                        ) {
                            Text(if (twinState.isHost) strings.twinEndRoom else strings.twinLeaveRoom, color = NoctyPalette.ErrorRose)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isIndonesian) "Mode Nocty Snitch (AI Cepu)" else "Nocty Snitch Mode (AI Callouts)",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        NoctyGlassSwitch(
                            checked = snitchModeEnabled,
                            onCheckedChange = onToggleSnitchMode,
                            modifier = Modifier.testTag("twin_snitch_mode_switch")
                        )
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

    val roomCodeForQr = twinState.roomCode
    if (showQrInviteSheet && !roomCodeForQr.isNullOrBlank()) {
        val deepLinkUrl = "nocty://twin/$roomCodeForQr"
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
                                val inviteMsg = if (isIndonesian) {
                                    "Gabung ruang Nocty Twin '${twinState.roomName}' ($roomCodeForQr): $deepLinkUrl"
                                } else {
                                    "Join my Nocty Twin room '${twinState.roomName}' ($roomCodeForQr): $deepLinkUrl"
                                }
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
                                OutlinedButton(onClick = onSyncNow, shape = CircleShape, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.twinSyncNow, maxLines = 1)
                                }
                                Button(onClick = onQueueCurrent, shape = CircleShape, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.twinAddCurrentTrack, maxLines = 1)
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

