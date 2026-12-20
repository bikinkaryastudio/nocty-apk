package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.data.model.CritterCatalog
import com.example.data.model.TwinParticipant
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.theme.NoctyPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Floating Expandable Voice Chat Pill pinned inside active Twin Rooms.
 * - Compact Mode (Pill): monochrome black/white Canvas waveform icon on left, overlapping
 *   circular voice participant avatars in center, and +N chevron badge on right.
 * - Expanded Mode (Card): spring-animated Voice Chat card with top-right X close button,
 *   participant grid with high-fps Jetpack Compose Canvas animated active speaker waveform rings
 *   & muted mic badge, high-contrast black/white Join Now / Mute / Leave controls, and
 *   "Mic otomatis mute di awal" caption.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TwinVoiceChatPill(
    participants: List<TwinParticipant>,
    myName: String,
    onToggleJoinVoice: () -> Unit,
    onToggleMute: () -> Unit,
    onSetSpeaking: (Boolean) -> Unit,
    compactTrailingContent: (@Composable () -> Unit)? = null,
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

    // High-FPS display-synchronized phase clock via withFrameNanos (0..2*PI continuous)
    var highFpsPhase by remember { mutableFloatStateOf(0f) }
    val animateClock = anySpeaking || isJoined
    LaunchedEffect(animateClock) {
        if (!animateClock) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dtSec = (now - lastNanos) / 1_000_000_000f
                    highFpsPhase = (highFpsPhase + dtSec * 4.4f) % (2f * PI.toFloat() * 16f)
                }
                lastNanos = now
            }
        }
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = if (compactTrailingContent != null) Alignment.CenterStart else Alignment.TopCenter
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
                val previewAvatars = remember(voiceParticipants, participants) {
                    if (voiceParticipants.isNotEmpty()) voiceParticipants.take(3)
                    else participants.take(2)
                }
                val overflowCount = if (voiceParticipants.isNotEmpty()) {
                    (voiceParticipants.size - previewAvatars.size).coerceAtLeast(0)
                } else {
                    0
                }

                val compactPill: @Composable () -> Unit = {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xEB13151D),
                        border = BorderStroke(
                            width = 0.9.dp,
                            color = if (isJoined) Color.White.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.22f)
                        ),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { expanded = true }
                            .testTag("twin_voice_pill_compact")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    MonochromeCanvasWaveform(
                                        active = anySpeaking || isJoined,
                                        phaseRad = highFpsPhase,
                                        barColor = Color(0xFF0A0B10),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            if (previewAvatars.isNotEmpty()) {
                                val stackW = (30 + (previewAvatars.size - 1) * 16).dp
                                Box(
                                    modifier = Modifier
                                        .width(stackW)
                                        .height(30.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    previewAvatars.forEachIndexed { idx, p ->
                                        VoiceAvatarCircle(
                                            participant = p,
                                            avatarSize = 24.dp,
                                            outerCanvasSize = 30.dp,
                                            showSpeakingRing = p.inVoice && p.isSpeaking && !p.isMuted,
                                            phaseRad = highFpsPhase,
                                            seedOffset = idx * 1.1f,
                                            modifier = Modifier.offset(x = (idx * 16).dp)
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
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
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
                }

                if (compactTrailingContent != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            compactPill()
                        }
                        compactTrailingContent()
                    }
                } else {
                    compactPill()
                }
            } else {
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
                                        MonochromeCanvasWaveform(
                                            active = anySpeaking || isJoined,
                                            phaseRad = highFpsPhase,
                                            barColor = Color(0xFF0A0B10),
                                            modifier = Modifier.size(18.dp)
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

                        val gridList = voiceParticipants.ifEmpty { participants.take(4) }
                        if (gridList.isNotEmpty()) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                gridList.forEachIndexed { idx, p ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.width(68.dp)
                                    ) {
                                        Box(modifier = Modifier.size(64.dp)) {
                                            VoiceAvatarCircle(
                                                participant = p,
                                                avatarSize = 48.dp,
                                                outerCanvasSize = 64.dp,
                                                showSpeakingRing = p.inVoice && p.isSpeaking && !p.isMuted,
                                                phaseRad = highFpsPhase,
                                                seedOffset = idx * 0.9f,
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
                                                        .offset(x = (-4).dp, y = (-4).dp)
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
                                    text = "Join Now",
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
    avatarSize: Dp,
    outerCanvasSize: Dp,
    showSpeakingRing: Boolean,
    phaseRad: Float,
    seedOffset: Float,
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
        modifier = modifier.size(outerCanvasSize),
        contentAlignment = Alignment.Center
    ) {
        if (showSpeakingRing) {
            // High-FPS Jetpack Compose Canvas multi-harmonic active speaker waveform rings
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = min(size.width, size.height) * 0.48f
                val innerBaseR = maxR * 0.80f
                val p = phaseRad + seedOffset

                // Outer expanding pulse ripple ring
                val pulseProgress = ((p / (2f * PI.toFloat())) % 1f)
                val rippleR = innerBaseR + (maxR - innerBaseR) * pulseProgress
                val rippleAlpha = (1f - pulseProgress) * 0.48f
                drawCircle(
                    color = NoctyPalette.SuccessMint.copy(alpha = rippleAlpha),
                    radius = rippleR,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx())
                )

                // Harmonic active-speaker organic waveform ring
                val steps = 48
                val ringPath = Path()
                val ringAmp = (maxR - innerBaseR) * 0.46f
                for (i in 0..steps) {
                    val theta = (i.toFloat() / steps.toFloat()) * 2f * PI.toFloat()
                    val harmonic1 = sin(theta * 6f + p * 2.2f)
                    val harmonic2 = cos(theta * 4f - p * 1.5f)
                    val r = innerBaseR + ringAmp * (0.55f + 0.30f * harmonic1 + 0.15f * harmonic2)
                    val x = center.x + cos(theta) * r
                    val y = center.y + sin(theta) * r
                    if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
                }
                ringPath.close()

                drawPath(
                    path = ringPath,
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            NoctyPalette.SuccessMint,
                            Color.White,
                            NoctyPalette.CyanPrism,
                            NoctyPalette.SuccessMint
                        ),
                        center = center
                    ),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(avatarSize)
                .clip(CircleShape)
                .background(Color(0xFF1D202B))
                .border(
                    width = if (showSpeakingRing) 1.6.dp else 1.2.dp,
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
private fun MonochromeCanvasWaveform(
    active: Boolean,
    phaseRad: Float,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val barCount = 4
        val gap = size.width * 0.14f
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val factor = if (active) {
                0.35f + 0.65f * ((sin(phaseRad * 1.9f + i * 1.35f) + 1f) * 0.5f)
            } else {
                when (i) {
                    1, 2 -> 0.78f
                    else -> 0.42f
                }
            }
            val barH = size.height * factor
            val x = i * (barWidth + gap)
            val y = (size.height - barH) / 2f
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
