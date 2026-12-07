package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Floating iOS 26 Liquid Glass Bottom Navigation with:
 * 1. Smooth spring-animated sliding active glass pill (`dampingRatio = 0.78f, stiffness = 380f`) + tab tint shift.
 * 2. Contextual Profile Status Capsule Morph: morphs into left circular orbs (Back/Search + Rotating Mini-Disc)
 *    and right expanded Profile Status Capsule with floating above-dock status popover (`Online`, `Mendengarkan`, `Fokus`, `Jangan Ganggu`).
 */
@Composable
fun Ios26BottomDockAndSearchOrb(
    selectedTab: NoctyTab,
    isSearchOpen: Boolean,
    hazeState: HazeState,
    onSelectTab: (NoctyTab) -> Unit,
    onToggleSearch: () -> Unit,
    modifier: Modifier = Modifier,
    profile: UserProfile? = null,
    currentTrack: Track? = null,
    isPlaying: Boolean = false,
    profileStatus: ProfileActivityStatus = ProfileActivityStatus.LISTENING,
    onSelectProfileStatus: (ProfileActivityStatus) -> Unit = {},
    onOpenNowPlaying: () -> Unit = {}
) {
    val strings = LocalNoctyStrings.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val colors = NoctyTheme.colors
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = NoctyTheme.hapticsEnabled
    val density = LocalDensity.current

    var profileCapsuleMorphed by remember { mutableStateOf(false) }
    var showStatusPopover by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTab, isSearchOpen) {
        if (selectedTab != NoctyTab.PROFILE || isSearchOpen) {
            profileCapsuleMorphed = false
            showStatusPopover = false
        }
    }

    val tabs = remember(strings) {
        listOf(
            Triple(NoctyTab.HOME, strings.navHome, Icons.Rounded.Home),
            Triple(NoctyTab.EXPLORE, strings.navExplore, Icons.Rounded.Explore),
            Triple(NoctyTab.TWIN, strings.navTwin, Icons.Rounded.Group),
            Triple(NoctyTab.LIBRARY, strings.navLibrary, Icons.Rounded.LibraryMusic),
            Triple(NoctyTab.PROFILE, strings.navProfile, Icons.Rounded.Person)
        )
    }

    val targetIndex = tabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = targetIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f),
        label = "dockBubbleIndex"
    )
    val bubbleAlpha by animateFloatAsState(
        targetValue = if (isSearchOpen) 0f else 1f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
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
    val searchOrbScale by animateFloatAsState(
        targetValue = if (isSearchOpen) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
        label = "searchOrbScale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.End
    ) {
        // Floating Above-Dock Status Popover Menu
        AnimatedVisibility(
            visible = profileCapsuleMorphed && showStatusPopover,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.88f,
                transformOrigin = TransformOrigin(0.88f, 1f),
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f)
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
                    .widthIn(min = 216.dp, max = 270.dp)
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

        AnimatedContent(
            targetState = profileCapsuleMorphed,
            transitionSpec = {
                val spec = spring<Float>(dampingRatio = 0.78f, stiffness = 380f)
                (fadeIn(tween(200)) + scaleIn(initialScale = 0.94f, animationSpec = spec)) togetherWith
                    (fadeOut(tween(150)) + scaleOut(targetScale = 0.94f))
            },
            label = "bottomDockMorphMode"
        ) { isProfileCapsule ->
            if (!isProfileCapsule) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Ios26GlassPanel(
                        hazeState = hazeState,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp)
                            .testTag("bottom_dock_capsule")
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            val slotWidth = maxWidth / tabs.size.toFloat()
                            val slotWidthPx = with(density) { slotWidth.toPx() }
                            val motionStretch = abs(animatedIndex - targetIndex.toFloat()).coerceIn(0f, 1.5f)
                            val stretchX = 1f + motionStretch * 0.14f
                            val stretchY = 1f - motionStretch * 0.045f

                            // Sliding active Liquid Glass pill with accent tint shift
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(x = (animatedIndex * slotWidthPx).roundToInt(), y = 0)
                                    }
                                    .width(slotWidth)
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        alpha = bubbleAlpha
                                        scaleX = stretchX
                                        scaleY = stretchY
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        brush = Brush.verticalGradient(
                                            colors = if (colors.isDark) {
                                                listOf(
                                                    tabAccentTint.copy(alpha = (0.20f + motionStretch * 0.08f).coerceAtMost(0.36f)),
                                                    Color.White.copy(alpha = 0.10f)
                                                )
                                            } else {
                                                listOf(
                                                    Color.White.copy(alpha = 0.96f),
                                                    tabAccentTint.copy(alpha = 0.14f)
                                                )
                                            }
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                tabAccentTint.copy(alpha = (0.55f + motionStretch * 0.2f).coerceAtMost(0.9f)),
                                                Color.White.copy(alpha = 0.16f)
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                            )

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
                                                        profileCapsuleMorphed = true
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
                                                    modifier = Modifier.size(18.dp)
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
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = TextUnit(9.5f, TextUnitType.Sp)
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

                    // Action Orb: Morph into Profile Status Capsule when on Profile, or toggle Search everywhere else
                    if (selectedTab == NoctyTab.PROFILE && !isSearchOpen) {
                        Ios26GlassPanel(
                            hazeState = hazeState,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(60.dp)
                                .clickable {
                                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    profileCapsuleMorphed = true
                                }
                                .testTag("profile_status_morph_trigger")
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(profileStatus.dotColor.copy(alpha = 0.22f))
                                        .border(1.5.dp, profileStatus.dotColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(profileStatus.dotColor)
                                    )
                                }
                            }
                        }
                    } else {
                        Ios26GlassPanel(
                            hazeState = hazeState,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(60.dp)
                                .graphicsLayer {
                                    scaleX = searchOrbScale
                                    scaleY = searchOrbScale
                                }
                                .then(
                                    if (isSearchOpen) {
                                        Modifier.border(
                                            width = 1.5.dp,
                                            color = Color.White.copy(alpha = 0.72f),
                                            shape = CircleShape
                                        )
                                    } else Modifier
                                )
                                .clickable {
                                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleSearch()
                                }
                                .testTag("search_orb_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        if (isSearchOpen) Color.White.copy(alpha = 0.16f) else Color.Transparent
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = strings.navSearchOrb,
                                    tint = if (isSearchOpen) {
                                        if (colors.isDark) Color.White else Color(0xFF1C1C1E)
                                    } else {
                                        colors.textPrimary
                                    },
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // Morphed State: Left 2 Circular Glass Orbs (Back/Tabs + Rotating Mini-Disc) + Right Profile Status Capsule
                val discSpin = rememberInfiniteTransition(label = "miniDiscSpin")
                val discAngle by discSpin.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 6_500, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "miniDiscAngle"
                )
                val perfFlags = NoctyTheme.performanceFlags

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Orb 1: Restore 5-Tab Bar
                    Ios26GlassPanel(
                        hazeState = hazeState,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(56.dp)
                            .clickable {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showStatusPopover = false
                                profileCapsuleMorphed = false
                            }
                            .testTag("profile_capsule_restore_tabs_orb")
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.GridView,
                                contentDescription = if (isIndo) "Kembali ke Menu Tab" else "Restore Tab Dock",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Left Orb 2: Search or Mini-Disc Now Playing
                    Ios26GlassPanel(
                        hazeState = hazeState,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(56.dp)
                            .clickable {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (currentTrack != null) onOpenNowPlaying() else onToggleSearch()
                            }
                            .testTag("profile_capsule_minidisc_orb")
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (currentTrack != null) {
                                NoctyCoverArt(
                                    coverUrl = currentTrack.coverUrl,
                                    contentDescription = currentTrack.title,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .graphicsLayer {
                                            rotationZ = if (isPlaying && perfFlags.animatedAlbumArt) discAngle else 0f
                                        }
                                        .clip(CircleShape)
                                        .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = strings.navSearchOrb,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Right Expanded Profile Status Capsule
                    Ios26GlassPanel(
                        hazeState = hazeState,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val avatarModel = profile?.localAvatarUri?.takeIf { it.isNotBlank() } ?: profile?.avatarUrl
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(colors.pillBackground)
                                    .border(1.dp, profileStatus.dotColor.copy(alpha = 0.65f), CircleShape),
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
                                            .size(7.dp)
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

                            Icon(
                                imageVector = if (showStatusPopover) Icons.Rounded.Close else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (isIndo) "Ubah status profil" else "Change profile status",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
