package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.data.model.NoctyTab
import com.example.data.model.ProfileActivityStatus
import com.example.data.model.Track
import com.example.data.model.UserProfile
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import dev.chrisbanes.haze.HazeState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

enum class BottomDockMode {
    MODE_A_FULL,
    MODE_B_COMPACT,
    MODE_C_PROFILE
}

/**
 * Unified Apple iOS 26 Liquid Glass Morphing Bottom Navigation Bar & Mini Player:
 * - No extra detached right corner orb.
 * - Mode A (Full): Symmetrical 66.dp 5-tab navbar (22.dp icons, 11.sp labels) + floating Mini Player stacked cleanly above.
 * - Mode B (Scrolled Compact): Plain 56.dp frosted glass Left Bubble with single 24.dp centered icon (no inner white pill)
 *   + 56.dp Docked Mini Player filling the full remaining width on the right (including last history resume track).
 * - Mode C (Auto Profile): Plain 56.dp Left Bubble + 56.dp Profile Status Capsule with integrated mini audio indicator.
 */
@Composable
fun Ios26UnifiedMorphingDock(
    selectedTab: NoctyTab,
    isSearchOpen: Boolean,
    isScrolledCompact: Boolean,
    profileTabsExpanded: Boolean,
    hazeState: HazeState,
    profile: UserProfile?,
    currentTrack: Track?,
    resumeFallbackTrack: Track? = null,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    durationMs: Long,
    dominantGlow: Color,
    playbackError: String? = null,
    profileStatus: ProfileActivityStatus = ProfileActivityStatus.LISTENING,
    onSelectTab: (NoctyTab) -> Unit,
    onExpandFromCompact: () -> Unit,
    onToggleProfileTabsExpanded: (Boolean) -> Unit,
    onSelectProfileStatus: (ProfileActivityStatus) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onPlayResumeTrack: (Track) -> Unit = {},
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val colors = NoctyTheme.colors
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = NoctyTheme.hapticsEnabled
    val density = LocalDensity.current

    var showStatusPopover by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTab, isSearchOpen, profileTabsExpanded) {
        if (selectedTab != NoctyTab.PROFILE || isSearchOpen || profileTabsExpanded) {
            showStatusPopover = false
        }
    }

    val dockMode = when {
        selectedTab == NoctyTab.PROFILE && !profileTabsExpanded && !isSearchOpen ->
            BottomDockMode.MODE_C_PROFILE
        isScrolledCompact && !isSearchOpen ->
            BottomDockMode.MODE_B_COMPACT
        else ->
            BottomDockMode.MODE_A_FULL
    }

    // Active track or last history track so right side in Mode B is always populated & never empty
    val displayMiniTrack = currentTrack ?: resumeFallbackTrack
    val isResumePrompt = currentTrack == null && resumeFallbackTrack != null

    val fluffySpringFloat = spring<Float>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val transition = updateTransition(targetState = dockMode, label = "liquidGlassDockTransition")

    val navCompactProgress by transition.animateFloat(
        transitionSpec = { fluffySpringFloat },
        label = "navCompactProgress"
    ) { mode ->
        if (mode == BottomDockMode.MODE_A_FULL) 0f else 1f
    }

    val miniDockedProgress by transition.animateFloat(
        transitionSpec = { fluffySpringFloat },
        label = "miniDockedProgress"
    ) { mode ->
        if (mode == BottomDockMode.MODE_B_COMPACT) 1f else 0f
    }

    val profileCapsuleProgress by transition.animateFloat(
        transitionSpec = { fluffySpringFloat },
        label = "profileCapsuleProgress"
    ) { mode ->
        if (mode == BottomDockMode.MODE_C_PROFILE) 1f else 0f
    }

    val tabs = remember(strings) {
        listOf(
            Triple(NoctyTab.HOME, strings.navHome, Icons.Rounded.Home),
            Triple(NoctyTab.EXPLORE, strings.navExplore, Icons.Rounded.Search),
            Triple(NoctyTab.TWIN, strings.navTwin, Icons.Rounded.Group),
            Triple(NoctyTab.LIBRARY, strings.navLibrary, Icons.Rounded.LibraryMusic),
            Triple(NoctyTab.PROFILE, strings.navProfile, Icons.Rounded.Person)
        )
    }

    val targetIndex = tabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = targetIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "dockBubbleIndex"
    )
    val bubbleAlpha by animateFloatAsState(
        targetValue = if (isSearchOpen) 0f else 1f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f),
        label = "dockBubbleAlpha"
    )
    val tabAccentTint by animateColorAsState(
        targetValue = when (selectedTab) {
            NoctyTab.HOME -> if (colors.isDark) Color.White else Color(0xFF1C1C1E)
            NoctyTab.EXPLORE -> NoctyPalette.CyanPrism
            NoctyTab.TWIN -> NoctyPalette.PinkRefractive
            NoctyTab.LIBRARY -> NoctyPalette.SuccessMint
            NoctyTab.PROFILE -> Color(0xFF0A84FF)
        },
        animationSpec = tween(260),
        label = "dockTabAccent"
    )

    val activeTabIcon = tabs.getOrNull(targetIndex)?.third ?: Icons.Rounded.Home

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Floating Status Popover Menu above Mode C Profile Capsule
        Box(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.BottomEnd
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = dockMode == BottomDockMode.MODE_C_PROFILE && showStatusPopover,
                enter = fadeIn(tween(180)) + scaleIn(
                    initialScale = 0.88f,
                    transformOrigin = TransformOrigin(0.88f, 1f),
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 280f)
                ),
                exit = fadeOut(tween(140)) + scaleOut(
                    targetScale = 0.88f,
                    transformOrigin = TransformOrigin(0.88f, 1f)
                ),
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                Ios26GlassPanel(
                    hazeState = hazeState,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .widthIn(min = 216.dp, max = 276.dp)
                        .testTag("profile_status_popover_menu")
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        ProfileActivityStatus.entries.forEachIndexed { idx, statusOption ->
                            val selected = statusOption == profileStatus
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (hapticsEnabled) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        onSelectProfileStatus(statusOption)
                                        showStatusPopover = false
                                    }
                                    .padding(horizontal = 16.dp, vertical = 11.dp)
                                    .testTag("profile_status_opt_${statusOption.code}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(statusOption.dotColor)
                                )
                                Text(
                                    text = if (isIndo) statusOption.labelId else statusOption.labelEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = statusOption.dotColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (idx != ProfileActivityStatus.entries.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = colors.glassBorderMid.copy(alpha = 0.45f),
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Unified Geometry Container supporting responsive morphing across all 3 modes
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
        ) {
            val totalWidth = maxWidth
            val bubbleSize = 56.dp
            val rowGap = 10.dp
            val rightSlotWidth = (totalWidth - bubbleSize - rowGap).coerceAtLeast(160.dp)
            val fullNavHeight = 66.dp
            val miniHeightFull = 60.dp
            val miniGapFull = 8.dp
            val hasFloatingMiniSpace = displayMiniTrack != null && !isSearchOpen && dockMode != BottomDockMode.MODE_C_PROFILE
            val containerHeight by transition.animateDp(
                transitionSpec = {
                    spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                },
                label = "containerHeight"
            ) { mode ->
                if (mode == BottomDockMode.MODE_A_FULL && displayMiniTrack != null && !isSearchOpen) {
                    fullNavHeight + miniGapFull + miniHeightFull
                } else if (mode == BottomDockMode.MODE_A_FULL) {
                    fullNavHeight
                } else {
                    bubbleSize
                }
            }
            val effectiveHeight = maxOf(
                containerHeight,
                if (hasFloatingMiniSpace) fullNavHeight + miniGapFull + miniHeightFull else bubbleSize
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(effectiveHeight)
            ) {
                // 1. Floating / Docked Mini Player (smooth curved glide between Mode A top and Mode B right-of-bubble)
                if (displayMiniTrack != null && !isSearchOpen && profileCapsuleProgress < 0.96f) {
                    val riseFraction = (1f - miniDockedProgress).coerceIn(0f, 1f)
                    val miniWidth = lerp(rightSlotWidth, totalWidth, riseFraction)
                    val miniHeight = lerp(bubbleSize, miniHeightFull, riseFraction)
                    val miniCorner = lerp(28.dp, 22.dp, riseFraction)
                    val baseOffsetY = -(fullNavHeight + miniGapFull) * riseFraction
                    val curveArcX = (sin(riseFraction * PI).toFloat() * 14f).dp
                    val miniOffsetX = (bubbleSize + rowGap) * miniDockedProgress + curveArcX
                    val miniAlpha = (1f - profileCapsuleProgress * 1.45f).coerceIn(0f, 1f)
                    val isCompactLayout = miniDockedProgress >= 0.45f
                    val progress = if (!isResumePrompt && durationMs > 0L) {
                        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val miniTitleText = if (isResumePrompt) {
                        if (isIndo) {
                            "Lanjutkan: ${displayMiniTrack.title} — ${displayMiniTrack.artist}"
                        } else {
                            "Resume: ${displayMiniTrack.title} — ${displayMiniTrack.artist}"
                        }
                    } else {
                        displayMiniTrack.title
                    }

                    Ios26GlassPanel(
                        hazeState = hazeState,
                        shape = RoundedCornerShape(miniCorner),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .width(miniWidth)
                            .height(miniHeight)
                            .graphicsLayer {
                                translationX = with(density) { miniOffsetX.toPx() }
                                translationY = with(density) { baseOffsetY.toPx() }
                                alpha = miniAlpha
                            }
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.28f),
                                        Color.White.copy(alpha = 0.08f),
                                        Color.Transparent
                                    )
                                ),
                                shape = RoundedCornerShape(miniCorner)
                            )
                            .clickable {
                                if (isResumePrompt) {
                                    onPlayResumeTrack(displayMiniTrack)
                                } else {
                                    onOpenNowPlaying()
                                }
                            }
                            .testTag("mini_player_card")
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(horizontal = if (isCompactLayout) 10.dp else 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NoctyCoverArt(
                                    coverUrl = displayMiniTrack.coverUrl,
                                    contentDescription = displayMiniTrack.title,
                                    modifier = Modifier
                                        .size(if (isCompactLayout) 36.dp else 44.dp)
                                        .clip(RoundedCornerShape(if (isCompactLayout) 10.dp else 12.dp))
                                )
                                Spacer(modifier = Modifier.width(if (isCompactLayout) 8.dp else 12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = miniTitleText,
                                        style = if (isCompactLayout) {
                                            MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        } else {
                                            MaterialTheme.typography.titleMedium
                                        },
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip,
                                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                                    )
                                    if (!isCompactLayout) {
                                        IosEmojiText(
                                            text = when {
                                                isResumePrompt -> if (isIndo) "Ketuk untuk memutar kembali" else "Tap to resume playback"
                                                !playbackError.isNullOrBlank() -> playbackError
                                                isBuffering -> strings.resolvingStreamLabel
                                                else -> displayMiniTrack.artist
                                            },
                                            style = if (!playbackError.isNullOrBlank() || isBuffering || isResumePrompt) {
                                                MaterialTheme.typography.labelSmall
                                            } else {
                                                MaterialTheme.typography.bodyMedium
                                            },
                                            color = if (!playbackError.isNullOrBlank()) {
                                                if (colors.isDark) Color.White.copy(alpha = 0.78f) else colors.textSecondary
                                            } else {
                                                colors.textSecondary
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Text(
                                            text = when {
                                                isResumePrompt -> if (isIndo) "Riwayat terakhir" else "Recent history"
                                                !playbackError.isNullOrBlank() -> playbackError
                                                isBuffering -> strings.resolvingStreamLabel
                                                else -> displayMiniTrack.artist
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (isBuffering && playbackError.isNullOrBlank() && !isResumePrompt) {
                                    CircularProgressIndicator(
                                        modifier = Modifier
                                            .padding(horizontal = if (isCompactLayout) 8.dp else 12.dp)
                                            .size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = dominantGlow
                                    )
                                } else {
                                    IconButton(
                                        onClick = {
                                            if (isResumePrompt) {
                                                onPlayResumeTrack(displayMiniTrack)
                                            } else {
                                                onTogglePlayPause()
                                            }
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(if (isCompactLayout) 40.dp else 44.dp)
                                            .testTag("mini_player_play_pause")
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                !playbackError.isNullOrBlank() && !isResumePrompt -> Icons.Rounded.Refresh
                                                isPlaying && !isResumePrompt -> Icons.Rounded.Pause
                                                else -> Icons.Rounded.PlayArrow
                                            },
                                            contentDescription = if (isPlaying && !isResumePrompt) "Pause" else "Play",
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(if (isCompactLayout) 22.dp else 26.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        if (isResumePrompt) {
                                            onPlayResumeTrack(displayMiniTrack)
                                        } else {
                                            onSkipNext()
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(if (isCompactLayout) 38.dp else 42.dp)
                                        .testTag("mini_player_next")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Next track",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(if (isCompactLayout) 20.dp else 22.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(colors.pillBackground)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress)
                                        .fillMaxHeight()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color.White.copy(alpha = 0.92f), dominantGlow.copy(alpha = 0.85f))
                                            )
                                        )
                                )
                            }
                        }
                    }
                }

                // 2. Mode C Profile Status Capsule (auto-morphed beside Left Bubble, with integrated mini audio indicator)
                if (profileCapsuleProgress > 0.02f) {
                    val discSpin = rememberInfiniteTransition(label = "profileCapsuleDiscSpin")
                    val discAngle by discSpin.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 6_500, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "profileDiscAngle"
                    )
                    val eqPulse = rememberInfiniteTransition(label = "profileCapsuleEq")
                    val eqBar1 by eqPulse.animateFloat(
                        initialValue = 0.35f,
                        targetValue = 1.0f,
                        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
                        label = "eqBar1"
                    )
                    val eqBar2 by eqPulse.animateFloat(
                        initialValue = 0.9f,
                        targetValue = 0.3f,
                        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
                        label = "eqBar2"
                    )
                    val perfFlags = NoctyTheme.performanceFlags

                    Ios26GlassPanel(
                        hazeState = hazeState,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .width(rightSlotWidth)
                            .height(bubbleSize)
                            .graphicsLayer {
                                translationX = with(density) { (bubbleSize + rowGap).toPx() }
                                alpha = profileCapsuleProgress
                                val s = 0.90f + 0.10f * profileCapsuleProgress
                                scaleX = s
                                scaleY = s
                            }
                            .clickable {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showStatusPopover = !showStatusPopover
                            }
                            .testTag("profile_status_expanded_capsule")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val avatarModel = profile?.localAvatarUri?.takeIf { it.isNotBlank() } ?: profile?.avatarUrl
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(colors.pillBackground)
                                    .border(1.2.dp, profileStatus.dotColor.copy(alpha = 0.72f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!avatarModel.isNullOrBlank()) {
                                    AsyncImage(
                                        model = avatarModel,
                                        contentDescription = profile?.displayName ?: "Profile",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = (profile?.displayName?.firstOrNull() ?: 'N').uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile?.displayName ?: "NOCTY Listener",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(profileStatus.dotColor)
                                    )
                                    Text(
                                        text = if (isIndo) profileStatus.labelId else profileStatus.labelEn,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Integrated compact audio disc & wave inside the single Profile capsule
                            if (currentTrack != null) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.pillBackground)
                                        .border(0.8.dp, colors.glassBorderMid, CircleShape)
                                        .clickable { onOpenNowPlaying() }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("profile_capsule_audio_pill"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    NoctyCoverArt(
                                        coverUrl = currentTrack.coverUrl,
                                        contentDescription = currentTrack.title,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .graphicsLayer {
                                                rotationZ = if (isPlaying && perfFlags.animatedAlbumArt) discAngle else 0f
                                            }
                                            .clip(CircleShape)
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.Bottom,
                                        modifier = Modifier.height(12.dp)
                                    ) {
                                        val h1 = if (isPlaying) (4f + 8f * eqBar1) else 5f
                                        val h2 = if (isPlaying) (4f + 8f * eqBar2) else 8f
                                        val h3 = if (isPlaying) (4f + 8f * ((eqBar1 + eqBar2) * 0.5f)) else 4f
                                        listOf(h1, h2, h3).forEach { barH ->
                                            Box(
                                                modifier = Modifier
                                                    .width(2.dp)
                                                    .height(barH.dp)
                                                    .clip(CircleShape)
                                                    .background(dominantGlow)
                                            )
                                        }
                                    }
                                }
                            }

                            Icon(
                                imageVector = if (showStatusPopover) Icons.Rounded.Close else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (isIndo) "Ubah status profil" else "Change profile status",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // 3. Left / Full Symmetrical Morphing Navbar (66.dp 5 Tabs -> Clean Plain 56.dp Frosted Circle Bubble)
                val navWidth = lerp(totalWidth, bubbleSize, navCompactProgress)
                val navHeight = lerp(fullNavHeight, bubbleSize, navCompactProgress)
                val fullContentAlpha = (1f - navCompactProgress / 0.45f).coerceIn(0f, 1f)
                val bubbleContentAlpha = ((navCompactProgress - 0.35f) / 0.65f).coerceIn(0f, 1f)

                Ios26GlassPanel(
                    hazeState = hazeState,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .width(navWidth)
                        .height(navHeight)
                        .then(
                            if (navCompactProgress >= 0.45f) {
                                Modifier.clickable {
                                    if (hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    if (dockMode == BottomDockMode.MODE_C_PROFILE) {
                                        onToggleProfileTabsExpanded(true)
                                    } else {
                                        onExpandFromCompact()
                                    }
                                }
                            } else Modifier
                        )
                        .testTag(if (navCompactProgress >= 0.45f) "bottom_dock_compact_bubble" else "bottom_dock_capsule")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Full 5-tab bar contents (active glass pill strictly hidden when navCompactProgress > 0.35f)
                        if (fullContentAlpha > 0.02f) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(fullContentAlpha)
                                    .padding(horizontal = 6.dp, vertical = 5.dp)
                            ) {
                                val slotWidth = maxWidth / tabs.size.toFloat()
                                val slotWidthPx = with(density) { slotWidth.toPx() }
                                val motionStretch = abs(animatedIndex - targetIndex.toFloat()).coerceIn(0f, 1.5f)
                                val stretchX = 1f + motionStretch * 0.14f
                                val stretchY = 1f - motionStretch * 0.045f

                                // Soft frosted glass highlight pill strictly for Mode A (fades out cleanly before compact bubble)
                                val activePillAlpha = bubbleAlpha * fullContentAlpha
                                if (activePillAlpha > 0.02f) {
                                    Box(
                                        modifier = Modifier
                                            .offset {
                                                IntOffset(x = (animatedIndex * slotWidthPx).roundToInt(), y = 0)
                                            }
                                            .width(slotWidth)
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                alpha = activePillAlpha
                                                scaleX = stretchX
                                                scaleY = stretchY
                                            }
                                            .clip(CircleShape)
                                            .background(
                                                brush = Brush.verticalGradient(
                                                    colors = if (colors.isDark) {
                                                        listOf(
                                                            tabAccentTint.copy(alpha = (0.20f + motionStretch * 0.08f).coerceAtMost(0.36f)),
                                                            Color.White.copy(alpha = 0.09f)
                                                        )
                                                    } else {
                                                        listOf(
                                                            Color.White.copy(alpha = 0.94f),
                                                            tabAccentTint.copy(alpha = 0.14f)
                                                        )
                                                    }
                                                )
                                            )
                                            .border(
                                                width = 1.dp,
                                                brush = Brush.verticalGradient(
                                                    listOf(
                                                        tabAccentTint.copy(alpha = (0.52f + motionStretch * 0.2f).coerceAtMost(0.85f)),
                                                        Color.White.copy(alpha = 0.16f)
                                                    )
                                                ),
                                                shape = CircleShape
                                            )
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    tabs.forEachIndexed { idx, (tab, label, icon) ->
                                        val isSelected = !isSearchOpen && selectedTab == tab
                                        val proximity = (1f - abs(animatedIndex - idx.toFloat())).coerceIn(0f, 1f) * bubbleAlpha
                                        val interactionSource = remember { MutableInteractionSource() }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                                .clickable(
                                                    interactionSource = interactionSource,
                                                    indication = null,
                                                    onClick = {
                                                        if (hapticsEnabled) {
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                        if (tab == NoctyTab.PROFILE && selectedTab == NoctyTab.PROFILE && !isSearchOpen) {
                                                            onToggleProfileTabsExpanded(false)
                                                        } else {
                                                            onSelectTab(tab)
                                                        }
                                                    }
                                                )
                                                .testTag("nav_tab_${tab.name.lowercase()}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val activeTint = if (colors.isDark) Color.White else Color(0xFF1C1C1E)
                                            val inactiveTint = colors.textSecondary
                                            val iconTint = Color(
                                                red = inactiveTint.red + (activeTint.red - inactiveTint.red) * proximity,
                                                green = inactiveTint.green + (activeTint.green - inactiveTint.green) * proximity,
                                                blue = inactiveTint.blue + (activeTint.blue - inactiveTint.blue) * proximity,
                                                alpha = inactiveTint.alpha + (activeTint.alpha - inactiveTint.alpha) * proximity
                                            )

                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier
                                                    .padding(horizontal = 2.dp)
                                                    .graphicsLayer {
                                                        val s = 1f + proximity * 0.06f
                                                        scaleX = s
                                                        scaleY = s
                                                    }
                                            ) {
                                                Box {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = label,
                                                        tint = iconTint,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                    if (tab == NoctyTab.PROFILE) {
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .offset(x = 3.dp, y = (-1).dp)
                                                                .size(6.dp)
                                                                .clip(CircleShape)
                                                                .background(profileStatus.dotColor)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = TextUnit(11f, TextUnitType.Sp)
                                                    ),
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = iconTint,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Clip
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Plain, clean frosted glass Bubble with ONLY one centered 24.dp icon (zero inner circle/pill)
                        if (bubbleContentAlpha > 0.02f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        alpha = bubbleContentAlpha
                                        val s = 0.72f + 0.28f * bubbleContentAlpha
                                        scaleX = s
                                        scaleY = s
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (dockMode == BottomDockMode.MODE_C_PROFILE) {
                                        Icons.Rounded.GridView
                                    } else {
                                        activeTabIcon
                                    },
                                    contentDescription = if (isIndo) "Buka 5 tab navigasi" else "Expand navigation tabs",
                                    tint = if (colors.isDark) Color.White else Color(0xFF1C1C1E),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
