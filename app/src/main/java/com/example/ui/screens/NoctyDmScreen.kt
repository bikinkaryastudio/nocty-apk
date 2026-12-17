package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DmFriendThread
import com.example.data.model.DmMessage
import com.example.data.model.SonicTier
import com.example.data.model.Track
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.IosEmojiText
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyCoverArt
import com.example.ui.components.SonicTierAvatarRing
import com.example.ui.components.SonicTierCompactPill
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.rememberCoroutineScope
import com.example.ui.components.NoctyGlassSwitch
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.animation.core.tween
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.graphicsLayer

private val TAPBACK_EMOJIS = listOf("❤️", "👍", "👎", "😂", "‼️", "❓")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoctyDmScreen(
    threads: List<DmFriendThread>,
    currentTrack: Track?,
    knownTracks: List<Track>,
    lyricWhispers: Map<String, String>,
    onBack: () -> Unit,
    onMarkThreadRead: (String) -> Unit,
    onSendMessage: (
        friendId: String,
        text: String,
        replyToId: String?,
        replyPreview: String?,
        attachedTrack: Track?,
        attachedLyricQuote: String?
    ) -> Unit,
    onReactMessage: (friendId: String, messageId: String, emoji: String) -> Unit,
    onDeleteMessage: (friendId: String, messageId: String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenTwinLounge: (Track?) -> Unit,
    snitchModeEnabled: Boolean = true,
    onToggleSnitchMode: (Boolean) -> Unit = {},
    initialFriendId: String? = null,
    onConsumedInitialFriendId: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    val isIndonesian = strings.language == NoctyLanguage.INDONESIAN
    var activeFriendId by remember { mutableStateOf<String?>(initialFriendId) }
    val activeThread = remember(threads, activeFriendId) {
        threads.firstOrNull { it.friendId == activeFriendId }
    }

    LaunchedEffect(initialFriendId) {
        if (!initialFriendId.isNullOrBlank()) {
            activeFriendId = initialFriendId
            onConsumedInitialFriendId()
        }
    }

    BackHandler {
        if (activeFriendId != null) {
            activeFriendId = null
        } else {
            onBack()
        }
    }

    LaunchedEffect(activeFriendId) {
        activeFriendId?.let { onMarkThreadRead(it) }
    }

    if (activeThread == null) {
        NoctyDmInboxView(
            threads = threads,
            isIndonesian = isIndonesian,
            snitchModeEnabled = snitchModeEnabled,
            onToggleSnitchMode = onToggleSnitchMode,
            onBack = onBack,
            onSelectThread = { friendId -> activeFriendId = friendId },
            modifier = modifier
        )
    } else {
        NoctyDmChatRoomView(
            thread = activeThread,
            currentTrack = currentTrack,
            knownTracks = knownTracks,
            lyricWhispers = lyricWhispers,
            isIndonesian = isIndonesian,
            snitchModeEnabled = snitchModeEnabled,
            onToggleSnitchMode = onToggleSnitchMode,
            onBackToInbox = { activeFriendId = null },
            onSendMessage = { text, replyId, replyPrev, attachedTrack, lyricQuote ->
                onSendMessage(activeThread.friendId, text, replyId, replyPrev, attachedTrack, lyricQuote)
            },
            onReactMessage = { msgId, emoji ->
                onReactMessage(activeThread.friendId, msgId, emoji)
            },
            onDeleteMessage = { msgId ->
                onDeleteMessage(activeThread.friendId, msgId)
            },
            onPlayTrack = onPlayTrack,
            onOpenTwinLounge = onOpenTwinLounge,
            modifier = modifier
        )
    }
}

@Composable
private fun NoctyDmInboxView(
    threads: List<DmFriendThread>,
    isIndonesian: Boolean,
    snitchModeEnabled: Boolean,
    onToggleSnitchMode: (Boolean) -> Unit,
    onBack: () -> Unit,
    onSelectThread: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B10))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .testTag("dm_inbox_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Text(
                    text = "Nocty DM",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            LiquidGlassSurface(
                shape = RoundedCornerShape(18.dp),
                accentBorderColor = Color(0xFFBF5AF2).copy(alpha = 0.42f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .testTag("dm_snitch_mode_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFBF5AF2),
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = if (isIndonesian) "Mode Nocty Snitch" else "Nocty Snitch Mode",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = if (isIndonesian) "Cepuin kebiasaan dengar unik ke DM" else "Post playful taste callouts in DM",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    NoctyGlassSwitch(
                        checked = snitchModeEnabled,
                        onCheckedChange = onToggleSnitchMode,
                        modifier = Modifier.testTag("dm_snitch_mode_switch")
                    )
                }
            }

            Text(
                text = if (isIndonesian) "TEMAN MUTUAL & AKTIVITAS MUSIK" else "MUTUAL FRIENDS & LISTENING ACTIVITY",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
                color = colors.textMuted,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )

            // iOS Inset Grouped Inbox Container or Empty State
            if (threads.isEmpty()) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dm_inbox_empty_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Group,
                            contentDescription = null,
                            tint = Color(0xFF40C8FF),
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = if (isIndonesian) "Belum ada DM Mutual" else "No Mutual DMs yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (isIndonesian) {
                                "Saling follow teman di tab Social untuk mulai titip lagu dan ngobrol privat."
                            } else {
                                "Mutually follow friends in the Social tab to share songs and chat privately."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xC0181A22),
                    border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        threads.forEachIndexed { idx, thread ->
                            val friendTier = SonicTier.entries.firstOrNull { it.tierNumber == thread.friendTierNumber }
                                ?: SonicTier.SONIC_CURATOR
                            val lastMsg = thread.messages.lastOrNull()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectThread(thread.friendId) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("dm_thread_row_${thread.friendId}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SonicTierAvatarRing(
                                    tier = friendTier,
                                    size = 50.dp,
                                    ringWidth = 3.dp,
                                    innerGap = 2.dp
                                ) {
                                    Text(
                                        text = thread.friendName.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = thread.friendName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        SonicTierCompactPill(tier = friendTier, isIndonesian = isIndonesian)
                                    }
                                    Text(
                                        text = if (isIndonesian) {
                                            "Sedang memutar: ${thread.nowPlayingText}"
                                        } else {
                                            "Listening to: ${thread.nowPlayingText}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF40C8FF),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    IosEmojiText(
                                        text = lastMsg?.text ?: if (isIndonesian) "Ketuk untuk menyapa" else "Tap to say hi",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.68f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (thread.unreadCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF0A84FF)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = thread.unreadCount.toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.42f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            if (idx < threads.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = Color.White.copy(alpha = 0.12f),
                                    modifier = Modifier.padding(start = 76.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun NoctyDmChatRoomView(
    thread: DmFriendThread,
    currentTrack: Track?,
    knownTracks: List<Track>,
    lyricWhispers: Map<String, String>,
    isIndonesian: Boolean,
    snitchModeEnabled: Boolean,
    onToggleSnitchMode: (Boolean) -> Unit,
    onBackToInbox: () -> Unit,
    onSendMessage: (
        text: String,
        replyToId: String?,
        replyPreview: String?,
        attachedTrack: Track?,
        attachedLyricQuote: String?
    ) -> Unit,
    onReactMessage: (String, String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenTwinLounge: (Track?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val friendTier = SonicTier.entries.firstOrNull { it.tierNumber == thread.friendTierNumber }
        ?: SonicTier.SONIC_CURATOR

    var draft by remember(thread.friendId) { mutableStateOf("") }
    var replyTarget by remember(thread.friendId) { mutableStateOf<DmMessage?>(null) }
    var focusedMessage by remember(thread.friendId) { mutableStateOf<DmMessage?>(null) }
    var showAttachSheet by remember(thread.friendId) { mutableStateOf(false) }

    LaunchedEffect(thread.messages.size) {
        if (thread.messages.isNotEmpty()) {
            listState.animateScrollToItem(thread.messages.lastIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B10))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (focusedMessage != null) Modifier.blur(20.dp) else Modifier)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Frosted iOS Top Header
            Surface(
                color = Color(0xD014161D),
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onBackToInbox)
                            .testTag("dm_chat_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Back",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    SonicTierAvatarRing(
                        tier = friendTier,
                        size = 42.dp,
                        ringWidth = 2.6.dp,
                        innerGap = 2.dp
                    ) {
                        Text(
                            text = thread.friendName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = thread.friendName,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.5.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isIndonesian) {
                                "Sedang memutar: ${thread.nowPlayingText}"
                            } else {
                                "Listening: ${thread.nowPlayingText}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF40C8FF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.24f)),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onOpenTwinLounge(thread.nowPlayingTrack ?: currentTrack) }
                            .testTag("dm_twin_lounge_shortcut")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = "Twin Lounge",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Twin Lounge",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Messages List with smooth spring entrance & sequential bubble grouping
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                itemsIndexed(thread.messages, key = { _, m -> m.id }) { index, msg ->
                    val prev = thread.messages.getOrNull(index - 1)
                    val next = thread.messages.getOrNull(index + 1)
                    val isGroupedWithPrev = prev != null &&
                        prev.senderIsMe == msg.senderIsMe &&
                        prev.isSnitchBot == msg.isSnitchBot &&
                        (msg.timestampMs - prev.timestampMs) <= 180_000L
                    val isGroupedWithNext = next != null &&
                        next.senderIsMe == msg.senderIsMe &&
                        next.isSnitchBot == msg.isSnitchBot &&
                        (next.timestampMs - msg.timestampMs) <= 180_000L

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .padding(top = if (isGroupedWithPrev) 0.dp else 9.dp)
                    ) {
                        SwipeableDmBubbleItem(
                            message = msg,
                            isIndonesian = isIndonesian,
                            isGroupedWithPrev = isGroupedWithPrev,
                            isGroupedWithNext = isGroupedWithNext,
                            onSwipeReply = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                replyTarget = msg
                            },
                            onLongPress = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                focusedMessage = msg
                            },
                            onPlayAttachedTrack = { tr -> onPlayTrack(tr, listOf(tr) + knownTracks) },
                            onShareSnitchCard = { snitchMsg ->
                                scope.launch {
                                    val bmp = renderSnitchChatBitmap9x16(
                                        context = context,
                                        friendName = thread.friendName,
                                        snitchText = snitchMsg.text,
                                        track = snitchMsg.attachedTrack
                                    )
                                    shareSocialCardBitmap(
                                        context = context,
                                        fileName = "nocty_snitch_${snitchMsg.id}.png",
                                        shareText = snitchMsg.text,
                                        chooserTitle = if (isIndonesian) "Bagikan Chat Snitch 9:16" else "Share Snitch Chat 9:16",
                                        bitmap = bmp
                                    )
                                }
                            }
                        )
                    }
                }
            }

            // Floating Frosted Dark-Glass Composer Bar above Keyboard
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color(0xEB151720),
                border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.16f)),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    replyTarget?.let { rep ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (rep.senderIsMe) {
                                        if (isIndonesian) "Membalas diri sendiri" else "Replying to yourself"
                                    } else {
                                        if (isIndonesian) "Membalas ${thread.friendName}" else "Replying to ${thread.friendName}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF40C8FF)
                                )
                                Text(
                                    text = rep.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { replyTarget = null },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel Reply", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { showAttachSheet = true }
                                .testTag("dm_attach_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, contentDescription = "Attach Track", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(0.7.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (draft.isEmpty()) {
                                Text(
                                    text = if (isIndonesian) "Tulis pesan..." else "Message...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.45f)
                                )
                            }
                            BasicTextField(
                                value = draft,
                                onValueChange = { draft = it },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                                cursorBrush = SolidColor(Color(0xFF0A84FF)),
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dm_message_input")
                            )
                        }

                        val canSend = draft.isNotBlank()
                        Surface(
                            shape = CircleShape,
                            color = if (canSend) Color(0xFF0A84FF) else Color.White.copy(alpha = 0.12f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(enabled = canSend) {
                                    val rep = replyTarget
                                    onSendMessage(draft.trim(), rep?.id, rep?.text, null, null)
                                    draft = ""
                                    replyTarget = null
                                }
                                .testTag("dm_send_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // iOS Long-Press Blur Context Menu Overlay
        focusedMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { focusedMessage = null }
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                var popped by remember(msg.id) { mutableStateOf(false) }
                LaunchedEffect(msg.id) { popped = true }
                val popScale by animateFloatAsState(
                    targetValue = if (popped) 1.04f else 0.94f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                    label = "dmBubblePopScale"
                )

                Column(
                    horizontalAlignment = if (msg.senderIsMe) Alignment.End else Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // 1. iOS Tapback Emoji Pill above bubble
                    Surface(
                        shape = CircleShape,
                        color = Color(0xEE1E2028),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                        shadowElevation = 18.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TAPBACK_EMOJIS.forEach { emoji ->
                                val selected = msg.reactionEmoji == emoji
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) Color(0xFF0A84FF).copy(alpha = 0.35f) else Color.Transparent)
                                        .clickable {
                                            onReactMessage(msg.id, emoji)
                                            focusedMessage = null
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    IosEmojiText(
                                        text = emoji,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }
                    }

                    // 2. Popped Selected Bubble Preview
                    Box(modifier = Modifier.scale(popScale)) {
                        DmBubbleCard(
                            message = msg,
                            isIndonesian = isIndonesian,
                            onPlayAttachedTrack = {},
                            onShareSnitchCard = {}
                        )
                    }

                    // 3. Liquid Glass Context Menu below bubble
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xEC1E2028),
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.22f)),
                        shadowElevation = 20.dp,
                        modifier = Modifier.width(240.dp)
                    ) {
                        Column {
                            ContextMenuActionRow(
                                icon = Icons.AutoMirrored.Rounded.Reply,
                                label = if (isIndonesian) "Balas" else "Reply",
                                onClick = {
                                    replyTarget = msg
                                    focusedMessage = null
                                }
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.14f))
                            ContextMenuActionRow(
                                icon = Icons.Rounded.ContentCopy,
                                label = if (isIndonesian) "Salin Teks" else "Copy Text",
                                onClick = {
                                    runCatching {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("NOCTY DM", msg.text))
                                    }
                                    focusedMessage = null
                                }
                            )
                            val trackToPlay = msg.attachedTrack ?: thread.nowPlayingTrack
                            if (trackToPlay != null) {
                                HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.14f))
                                ContextMenuActionRow(
                                    icon = Icons.Rounded.PlayArrow,
                                    label = if (isIndonesian) "Putar Lagu" else "Play Track",
                                    onClick = {
                                        onPlayTrack(trackToPlay, listOf(trackToPlay) + knownTracks)
                                        focusedMessage = null
                                    }
                                )
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.14f))
                            ContextMenuActionRow(
                                icon = Icons.Rounded.DeleteOutline,
                                label = if (isIndonesian) "Hapus Pesan" else "Delete Message",
                                tint = NoctyPalette.ErrorRose,
                                onClick = {
                                    onDeleteMessage(msg.id)
                                    focusedMessage = null
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAttachSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAttachSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xF214161E),
            scrimColor = Color.Black.copy(alpha = 0.6f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isIndonesian) "Kirim Lagu atau Kutipan Lirik" else "Attach Track or Lyric Quote",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                val candidateTracks = (listOfNotNull(currentTrack) + knownTracks).distinctBy { it.id }.take(6)
                candidateTracks.forEach { tr ->
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val rep = replyTarget
                                onSendMessage(
                                    if (isIndonesian) "Dengerin ini bareng yuk: ${tr.title}" else "Check out this track: ${tr.title}",
                                    rep?.id,
                                    rep?.text,
                                    tr,
                                    null
                                )
                                replyTarget = null
                                showAttachSheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NoctyCoverArt(
                                coverUrl = tr.coverUrl,
                                contentDescription = tr.title,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(tr.artist, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.68f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color(0xFF40C8FF), modifier = Modifier.size(18.dp))
                        }
                    }
                }

                val sampleQuotes = lyricWhispers.values.take(3).ifEmpty {
                    listOf("Di antara jeda kaca cair, lagu ini selalu pulang tepat waktu.")
                }
                sampleQuotes.forEach { quote ->
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val rep = replyTarget
                                onSendMessage(
                                    if (isIndonesian) "Kutipan lirik buat malam ini:" else "Lyric quote for tonight:",
                                    rep?.id,
                                    rep?.text,
                                    currentTrack,
                                    quote
                                )
                                replyTarget = null
                                showAttachSheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.FormatQuote, contentDescription = null, tint = Color(0xFFC8A6FF), modifier = Modifier.size(20.dp))
                            Text(
                                text = "“$quote”",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SwipeableDmBubbleItem(
    message: DmMessage,
    isIndonesian: Boolean,
    isGroupedWithPrev: Boolean = false,
    isGroupedWithNext: Boolean = false,
    onSwipeReply: () -> Unit,
    onLongPress: () -> Unit,
    onPlayAttachedTrack: (Track) -> Unit,
    onShareSnitchCard: (DmMessage) -> Unit = {}
) {
    var dragOffsetX by remember(message.id) { mutableFloatStateOf(0f) }
    var entered by remember(message.id) { mutableStateOf(false) }
    LaunchedEffect(message.id) { entered = true }

    val entranceProgress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
        label = "dmBubbleEntrance"
    )
    val animOffset by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "dmSwipeReplyOffset"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = entranceProgress
                translationY = (1f - entranceProgress) * 18f
                val s = 0.94f + 0.06f * entranceProgress
                scaleX = s
                scaleY = s
            }
            .offset { IntOffset(animOffset.roundToInt(), 0) }
            .pointerInput(message.id) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, delta ->
                        val next = if (message.senderIsMe) {
                            (dragOffsetX + delta).coerceIn(-110f, 0f)
                        } else {
                            (dragOffsetX + delta).coerceIn(0f, 110f)
                        }
                        dragOffsetX = next
                    },
                    onDragEnd = {
                        if (kotlin.math.abs(dragOffsetX) > 64f) {
                            onSwipeReply()
                        }
                        dragOffsetX = 0f
                    },
                    onDragCancel = { dragOffsetX = 0f }
                )
            }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onLongClick = onLongPress
            ),
        horizontalArrangement = if (message.senderIsMe) Arrangement.End else Arrangement.Start
    ) {
        DmBubbleCard(
            message = message,
            isIndonesian = isIndonesian,
            isGroupedWithPrev = isGroupedWithPrev,
            isGroupedWithNext = isGroupedWithNext,
            onPlayAttachedTrack = onPlayAttachedTrack,
            onShareSnitchCard = onShareSnitchCard
        )
    }
}

@Composable
private fun DmBubbleCard(
    message: DmMessage,
    isIndonesian: Boolean,
    isGroupedWithPrev: Boolean = false,
    isGroupedWithNext: Boolean = false,
    onPlayAttachedTrack: (Track) -> Unit,
    onShareSnitchCard: (DmMessage) -> Unit = {}
) {
    val timeLabel = remember(message.timestampMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestampMs))
    }
    val bubbleShape = if (message.senderIsMe) {
        RoundedCornerShape(
            topStart = 20.dp,
            topEnd = if (isGroupedWithPrev) 6.dp else 20.dp,
            bottomStart = 20.dp,
            bottomEnd = 6.dp
        )
    } else {
        RoundedCornerShape(
            topStart = if (isGroupedWithPrev) 6.dp else 20.dp,
            topEnd = 20.dp,
            bottomStart = 6.dp,
            bottomEnd = 20.dp
        )
    }
    val showTimestampRow = message.isSnitchBot || !isGroupedWithNext || message.attachedTrack != null

    Box(modifier = Modifier.widthIn(max = 296.dp)) {
        Box(
            modifier = Modifier
                .clip(bubbleShape)
                .then(
                    when {
                        message.isSnitchBot -> Modifier
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xD8271A46), Color(0xD812283E))
                                )
                            )
                            .border(1.dp, Color(0xFFBF5AF2).copy(alpha = 0.65f), bubbleShape)
                        message.senderIsMe -> Modifier.background(
                            Brush.verticalGradient(listOf(Color(0xFF0A84FF), Color(0xFF0066CC)))
                        )
                        else -> Modifier
                            .background(Color(0xD020222B))
                            .border(0.8.dp, Color.White.copy(alpha = 0.16f), bubbleShape)
                    }
                )
                .padding(horizontal = 13.dp, vertical = 9.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (message.isSnitchBot) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF7CE8FF),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Nocty AI • Snitch Mode",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF7CE8FF)
                        )
                    }
                }
                if (!message.replyToPreview.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.22f))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = message.replyToPreview,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IosEmojiText(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                    color = Color.White
                )

                if (!message.attachedLyricQuote.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "“${message.attachedLyricQuote}”",
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = Color.White
                        )
                    }
                }

                message.attachedTrack?.let { tr ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.26f))
                            .clickable { onPlayAttachedTrack(tr) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NoctyCoverArt(
                            coverUrl = tr.coverUrl,
                            contentDescription = tr.title,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tr.artist,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = if (isIndonesian) "Putar" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (showTimestampRow) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (message.isSnitchBot) Arrangement.SpaceBetween else Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (message.isSnitchBot) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onShareSnitchCard(message) }
                                    .testTag("dm_snitch_share_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Share Snitch Chat",
                                        tint = Color(0xFF7CE8FF),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = if (isIndonesian) "Bagikan Chat (9:16)" else "Share Chat (9:16)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White.copy(alpha = 0.52f)
                        )
                    }
                }
            }
        }

        if (!message.reactionEmoji.isNullOrBlank()) {
            Surface(
                shape = CircleShape,
                color = Color(0xEE1E2028),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(if (message.senderIsMe) Alignment.BottomStart else Alignment.BottomEnd)
                    .offset(x = if (message.senderIsMe) (-6).dp else 6.dp, y = 8.dp)
            ) {
                Box(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
                    IosEmojiText(text = message.reactionEmoji, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun ContextMenuActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
            fontWeight = FontWeight.Medium,
            color = tint
        )
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
    }
}
