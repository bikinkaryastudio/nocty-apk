package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.data.model.CritterCatalog
import com.example.data.model.TwinParticipant
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.theme.NoctyPalette

/**
 * Floating Expandable Voice Chat Pill pinned inside active Twin Rooms.
 * - Compact Mode (Pill): monochrome black/white waveform icon on left, overlapping circular
 *   voice participant avatars in center, and +N chevron badge on right.
 * - Expanded Mode (Card): spring-animated Voice Chat card with top-right X close button,
 *   participant grid with animated speaking audio-wave ring & muted mic badge, high-contrast
 *   black/white Join Now (or Mute/Unmute + Leave when joined), and "Mic otomatis mute di awal".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TwinVoiceChatPill(
    participants: List<TwinParticipant>,
    myName: String,
    onToggleJoinVoice: () -> Unit,
    onToggleMute: () -> Unit,
    onSetSpeaking: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    var expanded by rememberSaveable { mutableStateOf(false) }

    val voiceParticipants = remember(participants) {
        participants.filter { it.inVoice }
    }
    val myParticipant = remember(participants, myName) {
        participants.firstOrNull {
            it.name.equals(myName, ignoreCase = true) || it.id.startsWith("me_")
        }
    }
    val isJoined = myParticipant?.inVoice == true
    val isMuted = myParticipant?.isMuted ?: true
    val isSpeaking = myParticipant?.isSpeaking == true
    val anySpeaking = remember(voiceParticipants) {
        voiceParticipants.any { it.isSpeaking && !it.isMuted }
    }

    val waveTransition = rememberInfiniteTransition(label = "voiceWaveTransition")
    val wavePhase by waveTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voiceWaveBar"
    )

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedContent(
            targetState = expanded,
            transitionSpec = {
                val spec = spring<Float>(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.90f, animationSpec = spec)) togetherWith
                    (fadeOut(tween(140)) + scaleOut(targetScale = 0.92f)) using
                    SizeTransform(clip = false)
            },
            label = "twinVoiceChatPillMorph"
        ) { isExpanded ->
            if (!isExpanded) {
                // COMPACT MODE: Sleek floating dark-glass Voice Chat pill
                val previewAvatars = remember(voiceParticipants, participants) {
                    if (voiceParticipants.isNotEmpty()) voiceParticipants.take(3)
                    else participants.take(2)
                }
                val overflowCount = if (voiceParticipants.isNotEmpty()) {
                    (voiceParticipants.size - previewAvatars.size).coerceAtLeast(0)
                } else {
                    0
                }

                Surface(
                    shape = CircleShape,
                    color = Color(0xEB13151D),
                    border = BorderStroke(
                        width = 0.9.dp,
                        color = if (isJoined) Color.White.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.22f)
                    ),
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { expanded = true }
                        .testTag("twin_voice_pill_compact")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Monochrome black/white active waveform badge on left
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                MonochromeWaveformBars(
                                    active = anySpeaking || isJoined,
                                    phase = wavePhase,
                                    barColor = Color(0xFF0A0B10)
                                )
                            }
                        }

                        // Overlapping circular voice avatars in center
                        if (previewAvatars.isNotEmpty()) {
                            val stackW = (28 + (previewAvatars.size - 1) * 18).dp
                            Box(
                                modifier = Modifier
                                    .width(stackW)
                                    .height(28.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                previewAvatars.forEachIndexed { idx, p ->
                                    VoiceAvatarCircle(
                                        participant = p,
                                        size = 28.dp,
                                        showSpeakingRing = p.inVoice && p.isSpeaking && !p.isMuted,
                                        wavePhase = wavePhase,
                                        modifier = Modifier.offset(x = (idx * 18).dp)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Voice",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }

                        // +N chevron badge on right
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = when {
                                        overflowCount > 0 -> "+$overflowCount"
                                        voiceParticipants.isNotEmpty() -> "+${voiceParticipants.size}"
                                        else -> if (isIndo) "Suara" else "Join"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = if (isIndo) "Buka Voice Chat" else "Expand Voice Chat",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // EXPANDED MODE: Voice Chat Card
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color(0xF5141620),
                    border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.22f)),
                    shadowElevation = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .testTag("twin_voice_pill_expanded")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        MonochromeWaveformBars(
                                            active = anySpeaking || isJoined,
                                            phase = wavePhase,
                                            barColor = Color(0xFF0A0B10)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Voice Chat",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = if (voiceParticipants.isEmpty()) {
                                            if (isIndo) "Belum ada yang masuk suara" else "No one in voice yet"
                                        } else {
                                            if (isIndo) "${voiceParticipants.size} aktif di obrolan suara" else "${voiceParticipants.size} active in voice"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.65f)
                                    )
                                }
                            }

                            IconButton(
                                onClick = { expanded = false },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .testTag("twin_voice_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = if (isIndo) "Tutup Voice Chat" else "Collapse Voice Chat",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Participant Avatar Grid
                        val gridList = voiceParticipants.ifEmpty { participants.take(4) }
                        if (gridList.isNotEmpty()) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                gridList.forEach { p ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.width(64.dp)
                                    ) {
                                        Box(modifier = Modifier.size(52.dp)) {
                                            VoiceAvatarCircle(
                                                participant = p,
                                                size = 48.dp,
                                                showSpeakingRing = p.inVoice && p.isSpeaking && !p.isMuted,
                                                wavePhase = wavePhase,
                                                modifier = Modifier.align(Alignment.Center)
                                            )
                                            if (p.inVoice && p.isMuted) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color(0xFF1F222E),
                                                    border = BorderStroke(1.dp, Color.Black),
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .align(Alignment.BottomEnd)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.MicOff,
                                                            contentDescription = "Muted",
                                                            tint = NoctyPalette.ErrorRose,
                                                            modifier = Modifier.size(11.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Text(
                                            text = p.name.substringBefore(" "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (p.inVoice) Color.White else Color.White.copy(alpha = 0.55f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Controls: Join Now (Black/White high contrast) OR Mute/Speaking/Leave
                        if (!isJoined) {
                            Button(
                                onClick = onToggleJoinVoice,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF0A0B10)
                                ),
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("twin_voice_join_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MicOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isIndo) "Join Now" else "Join Now",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        if (!isMuted && isSpeaking) {
                                            onSetSpeaking(false)
                                        }
                                        onToggleMute()
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isMuted) Color.White.copy(alpha = 0.14f) else Color.White,
                                        contentColor = if (isMuted) Color.White else Color(0xFF0A0B10)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("twin_voice_mute_button")
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isMuted) {
                                            if (isIndo) "Buka Mic" else "Unmute"
                                        } else {
                                            if (isIndo) "Mute Mic" else "Mute"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (!isMuted) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSpeaking) NoctyPalette.SuccessMint.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f),
                                        border = BorderStroke(
                                            0.8.dp,
                                            if (isSpeaking) NoctyPalette.SuccessMint else Color.White.copy(alpha = 0.22f)
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable { onSetSpeaking(!isSpeaking) }
                                            .testTag("twin_voice_speaking_toggle")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (isSpeaking) {
                                                    if (isIndo) "Bicara..." else "Speaking"
                                                } else {
                                                    if (isIndo) "Bicara" else "Talk"
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSpeaking) NoctyPalette.SuccessMint else Color.White
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = NoctyPalette.ErrorRose.copy(alpha = 0.16f),
                                    border = BorderStroke(0.8.dp, NoctyPalette.ErrorRose.copy(alpha = 0.50f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable(onClick = onToggleJoinVoice)
                                        .testTag("twin_voice_leave_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                                            contentDescription = if (isIndo) "Keluar Voice" else "Leave Voice",
                                            tint = NoctyPalette.ErrorRose,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (isIndo) "Keluar" else "Leave",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = NoctyPalette.ErrorRose
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = if (isIndo) "Mic otomatis mute di awal" else "Mic starts muted automatically",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.54f),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceAvatarCircle(
    participant: TwinParticipant,
    size: Dp,
    showSpeakingRing: Boolean,
    wavePhase: Float,
    modifier: Modifier = Modifier
) {
    val (critterRes, _) = remember(participant.critterId) {
        CritterCatalog.resolvePoseDrawable(
            critterId = participant.critterId,
            isPlaying = true,
            isBuffering = false,
            isNight = true
        )
    }
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (showSpeakingRing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = 1.06f + 0.14f * wavePhase
                        scaleX = s
                        scaleY = s
                        alpha = 1f - 0.35f * wavePhase
                    }
                    .border(
                        width = 2.dp,
                        brush = Brush.sweepGradient(
                            listOf(
                                NoctyPalette.SuccessMint,
                                Color.White,
                                NoctyPalette.SuccessMint
                            )
                        ),
                        shape = CircleShape
                    )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Color(0xFF1D202B))
                .border(
                    width = if (showSpeakingRing) 1.8.dp else 1.2.dp,
                    color = if (showSpeakingRing) NoctyPalette.SuccessMint else Color(0xFF0E1018),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!participant.avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = participant.avatarUrl,
                    contentDescription = participant.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = critterRes),
                    contentDescription = participant.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun MonochromeWaveformBars(
    active: Boolean,
    phase: Float,
    barColor: Color
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(14.dp)
    ) {
        val heights = if (active) {
            listOf(
                (5f + 7f * phase),
                (12f - 5f * phase),
                (6f + 6f * phase)
            )
        } else {
            listOf(6f, 11f, 6f)
        }
        heights.forEach { h ->
            Box(
                modifier = Modifier
                    .width(2.2.dp)
                    .height(h.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}
