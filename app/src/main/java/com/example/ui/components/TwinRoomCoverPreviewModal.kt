package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.palette.graphics.Palette
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.example.data.model.CritterCatalog
import com.example.data.model.TwinParticipant
import com.example.data.model.TwinPublicRoomSummary
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.theme.NoctyPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Full-screen Orb-Style Room Cover Preview Modal shown before joining any public Twin Room.
 * Features Palette ambient background color sampling, close & options top bar, 2-3 floating
 * genre/vibe/LIVE sticker badges, centered circular Host avatar, listener & track metadata,
 * overlapping participant avatar stack +N, and side-by-side DM Host / Masuk Room actions.
 */
@Composable
fun TwinRoomCoverPreviewModal(
    room: TwinPublicRoomSummary,
    onDismiss: () -> Unit,
    onEnterRoom: (TwinPublicRoomSummary) -> Unit,
    onDmHost: (TwinPublicRoomSummary) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN

    var sampledPrimary by remember(room.code) { mutableStateOf(Color(0xFF1E2942)) }
    var sampledSecondary by remember(room.code) { mutableStateOf(Color(0xFF131624)) }
    var showMenu by remember { mutableStateOf(false) }

    LaunchedEffect(room.currentTrackCover) {
        val cover = room.currentTrackCover
        if (cover.isNullOrBlank()) return@LaunchedEffect
        val colorsPair = withContext(Dispatchers.IO) {
            runCatching {
                val loader = ImageLoader(context)
                val req = ImageRequest.Builder(context)
                    .data(cover)
                    .size(96)
                    .allowHardware(false)
                    .build()
                val res = loader.execute(req)
                val bitmap = res.image?.toBitmap() ?: return@runCatching null
                val palette = Palette.from(bitmap).maximumColorCount(12).generate()
                val p1 = palette.getDarkVibrantColor(palette.getVibrantColor(0xFF1F2B48.toInt()))
                val p2 = palette.getMutedColor(palette.getDarkMutedColor(0xFF121521.toInt()))
                Color(p1) to Color(p2)
            }.getOrNull()
        }
        if (colorsPair != null) {
            sampledPrimary = colorsPair.first
            sampledSecondary = colorsPair.second
        }
    }

    val animatedPrimary by animateColorAsState(
        targetValue = sampledPrimary,
        animationSpec = tween(550),
        label = "roomCoverPrimary"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = sampledSecondary,
        animationSpec = tween(550),
        label = "roomCoverSecondary"
    )

    val (hostCritterRes, _) = remember(room.hostCritterId) {
        CritterCatalog.resolvePoseDrawable(
            critterId = room.hostCritterId.ifBlank { "kapibara" },
            isPlaying = true,
            isBuffering = false,
            isNight = true
        )
    }

    val displayMembers = remember(room.memberPreviews, room.hostName, room.hostAvatarUrl, room.hostCritterId) {
        if (room.memberPreviews.isNotEmpty()) {
            room.memberPreviews.take(4)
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
    val extraMembers = (room.participantCount - displayMembers.size).coerceAtLeast(0)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .testTag("twin_room_cover_preview_modal")
        ) {
            // Subtle blurred album cover layer + Palette dark ambient gradient fading to #000000
            if (!room.currentTrackCover.isNullOrBlank()) {
                AsyncImage(
                    model = room.currentTrackCover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.24f)
                        .blur(38.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to animatedPrimary.copy(alpha = 0.78f),
                                0.42f to animatedSecondary.copy(alpha = 0.80f),
                                0.78f to Color(0xEE040507),
                                1.0f to Color.Black
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Bar: Close (X) + More (Menu)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.34f))
                            .border(0.7.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                            .testTag("room_preview_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isIndo) "Tutup preview room" else "Close room preview",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.36f),
                        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { clipboard.setText(AnnotatedString(room.code)) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(NoctyPalette.SuccessMint)
                            )
                            Text(
                                text = room.code,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = if (isIndo) "Salin kode" else "Copy code",
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                .testTag("room_preview_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = if (isIndo) "Opsi room" else "Room options",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (isIndo) "Salin Kode (${room.code})" else "Copy Code (${room.code})") },
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                onClick = {
                                    clipboard.setText(AnnotatedString(room.code))
                                    showMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isIndo) "Bagikan Room" else "Share Room") },
                                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    runCatching {
                                        val cleanRoomCode = room.code.trim().uppercase()
                                        val shareText = "Gabung dengerin bareng di NOCTY Twin! \uD83C\uDFA7\n" +
                                            "Room: ${room.name}\n" +
                                            "Kode Room: $cleanRoomCode\n" +
                                            "https://nocty-official.galleryarkan.my.id/twin?code=${Uri.encode(cleanRoomCode)}"
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, room.name))
                                    }
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Floating Sticker Badges (LIVE, Vibe, Genre)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoomCoverStickerBadge(
                        text = "LIVE",
                        dotColor = NoctyPalette.SuccessMint,
                        rotationDeg = -3.5f
                    )
                    RoomCoverStickerBadge(
                        text = room.vibeTag.ifBlank { "Vibe Malam" },
                        dotColor = NoctyPalette.CyanPrism,
                        rotationDeg = 2.5f
                    )
                    RoomCoverStickerBadge(
                        text = room.genreTag.ifBlank { "Indie & R&B" },
                        dotColor = NoctyPalette.AuroraViolet,
                        rotationDeg = -2.0f
                    )
                }

                Spacer(modifier = Modifier.weight(0.9f))

                // Centered Large Circular Host Avatar + Orb Glow
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(134.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(134.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.22f),
                                        animatedPrimary.copy(alpha = 0.14f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(106.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF151722))
                            .border(2.2.dp, Color.White.copy(alpha = 0.72f), CircleShape),
                        contentAlignment = Alignment.Center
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
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bold Room Name & Host
                Text(
                    text = room.name,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 340.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (isIndo) {
                        "Host: ${room.hostName} • ${room.participantCount} mendengarkan"
                    } else {
                        "Host: ${room.hostName} • ${room.participantCount} listening"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.76f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (!room.currentTrackTitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.11f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.20f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = NoctyPalette.SuccessMint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${room.currentTrackTitle} • ${room.currentTrackArtist.orEmpty()}".trimEnd(' ', '•'),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Pill Bio / Vibe Description
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.34f),
                    border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = room.bio.ifBlank {
                            if (isIndo) "Dengar lagu bareng secara langsung" else "Listening live together"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Participant Overlapping Avatar Stack +N
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val stackWidth = (34 + (displayMembers.size - 1).coerceAtLeast(0) * 22).dp
                    Box(
                        modifier = Modifier
                            .width(stackWidth)
                            .height(36.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        displayMembers.forEachIndexed { idx, member ->
                            val (memberCritter, _) = remember(member.critterId) {
                                CritterCatalog.resolvePoseDrawable(
                                    critterId = member.critterId,
                                    isPlaying = true,
                                    isBuffering = false,
                                    isNight = true
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .offset(x = (idx * 22).dp)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1A1C26))
                                    .border(1.6.dp, Color(0xFF0A0B10), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!member.avatarUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = member.avatarUrl,
                                        contentDescription = member.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = memberCritter),
                                        contentDescription = member.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }

                    if (extraMembers > 0 || room.participantCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.24f))
                        ) {
                            Text(
                                text = if (extraMembers > 0) "+$extraMembers" else "+${room.participantCount}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1.1f))

                // Bottom Side-by-Side Buttons: DM Host & Masuk Room
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.24f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { onDmHost(room) }
                            .testTag("room_preview_dm_host_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "DM Host",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    Button(
                        onClick = { onEnterRoom(room) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF0A0C12)
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(54.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("room_preview_enter_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isIndo) "Masuk Room" else "Enter Room",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomCoverStickerBadge(
    text: String,
    dotColor: Color,
    rotationDeg: Float
) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.42f),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.24f)),
        modifier = Modifier.rotate(rotationDeg)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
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
