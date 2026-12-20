package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.model.ConnectedMusicService
import com.example.data.model.CritterCatalog
import com.example.data.model.CritterDefinition
import com.example.data.model.CritterEvolutionStage
import com.example.data.model.CritterGamificationState
import com.example.data.model.CritterPack
import com.example.data.model.CritterRarity
import com.example.data.model.NoctyCritterArtwork
import com.example.data.model.ProfileBackgroundMode
import com.example.data.model.ProfileTab
import com.example.data.model.SecretDeluxeIridescentFrame
import com.example.data.model.ServiceConnectionState
import com.example.data.model.SonicTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.data.model.RecapSummary
import com.example.data.model.RecentTrackEntry
import com.example.data.model.SpaceCardItem
import com.example.data.model.SpaceCardType
import com.example.data.model.Track
import com.example.data.model.UserProfile
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.AestheticStickerPickerSheet
import com.example.ui.components.AnimatedAudioWaveform
import com.example.ui.components.AppleGlossyStickerBadge
import com.example.ui.components.IosEmojiInputField
import com.example.ui.components.IosEmojiText
import com.example.ui.components.RenderAestheticSticker
import com.example.ui.components.SonicTierAvatarRing
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

private val REACTION_EMOJIS = listOf("🙂", "😢", "😅", "❤️", "🔥", "✨", "🎧")

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    favoriteTracks: List<Track>,
    recentEntries: List<RecentTrackEntry>,
    fallbackTracks: List<Track>,
    spaceCards: List<SpaceCardItem>,
    currentTrack: Track?,
    isPlaying: Boolean,
    recapSummary: RecapSummary,
    lyricWhispers: Map<String, String> = emptyMap(),
    critterState: CritterGamificationState = CritterGamificationState(),
    capsuleOutcome: Triple<CritterDefinition, Boolean, List<String>>? = null,
    profileBackgroundMode: ProfileBackgroundMode = ProfileBackgroundMode.TRACK_COVER,
    profileCustomMediaUri: String? = null,
    profileBackgroundBlur: Float = 0.22f,
    profileBackgroundDim: Float = 0.45f,
    profileBackgroundMonochrome: Boolean = true,
    topOverlayPadding: Dp,
    bottomContentPadding: Dp,
    onNavigateBack: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStudio: () -> Unit = {},
    onOpenStudioSection: (StudioSection) -> Unit = { _ -> },
    onOpenSlipStudio: (() -> Unit)? = null,
    onOpenRecap: (() -> Unit)? = null,
    onOpenTwin: () -> Unit,
    onOpenDm: () -> Unit = {},
    dmUnreadCount: Int = 0,
    spotifyConnection: ServiceConnectionState = ServiceConnectionState(ConnectedMusicService.SPOTIFY),
    ytMusicConnection: ServiceConnectionState = ServiceConnectionState(ConnectedMusicService.YOUTUBE_MUSIC),
    onConnectServiceClick: (ConnectedMusicService) -> Unit = {},
    onManageServiceClick: (ConnectedMusicService) -> Unit = {},
    onPlayTrack: (Track, List<Track>) -> Unit,
    onUpdateSpaceCard: (String, (SpaceCardItem) -> SpaceCardItem) -> Unit,
    onSaveLyricWhisper: (String, String) -> Unit = { _, _ -> },
    onSelectCritter: (String) -> Unit = {},
    onOpenCapsule: () -> Unit = {},
    onDismissCapsule: () -> Unit = {},
    onOpenStreak: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current
    val intensity = NoctyTheme.glassIntensity
    val isIndonesian = strings.language == NoctyLanguage.INDONESIAN

    var activeProfileTab by remember { mutableStateOf(ProfileTab.RECENT) }
    var showSlipDialog by remember { mutableStateOf(false) }
    var showRecapDialog by remember { mutableStateOf(false) }
    var showAddWhisperDialog by remember { mutableStateOf(false) }
    var showSonicTierSheet by remember { mutableStateOf(false) }
    var inspectingCritter by remember { mutableStateOf<CritterDefinition?>(null) }
    var editingQuoteCard by remember { mutableStateOf<SpaceCardItem?>(null) }
    var stickerTargetCard by remember { mutableStateOf<SpaceCardItem?>(null) }
    var activeCardIndex by remember { mutableIntStateOf(1) }

    val currentTier = remember(profile.listeningMinutes, critterState.unlockedCritterIds.size) {
        SonicTier.computeFor(profile.listeningMinutes, critterState.unlockedCritterIds.size)
    }
    val evolutionStage = remember(profile.dailyStreak) {
        CritterEvolutionStage.forStreak(profile.dailyStreak)
    }

    val spacePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val targetCard = spaceCards.firstOrNull { it.type == SpaceCardType.PICTURE }
                ?: spaceCards.firstOrNull()
            targetCard?.let { card ->
                onUpdateSpaceCard(card.id) { it.copy(imageUri = uri.toString()) }
            }
        }
    }

    val monochromeMatrix = remember {
        ColorMatrix().apply { setToSaturation(0f) }
    }
    val monochromeFilter = remember(monochromeMatrix) {
        ColorFilter.colorMatrix(monochromeMatrix)
    }
    val bgColorFilter = if (profileBackgroundMonochrome) monochromeFilter else null
    val bgBlurDp = (profileBackgroundBlur.coerceIn(0f, 1f) * 32f).dp

    val trackCoverFallback = currentTrack?.coverUrl
        ?: recentEntries.firstOrNull()?.track?.coverUrl
        ?: fallbackTracks.firstOrNull()?.coverUrl
        ?: profile.localAvatarUri
        ?: profile.avatarUrl

    val bgPhotoUrl = when (profileBackgroundMode) {
        ProfileBackgroundMode.TRACK_COVER -> profileCustomMediaUri ?: trackCoverFallback
        ProfileBackgroundMode.ARTIST_MV -> trackCoverFallback
        ProfileBackgroundMode.UPLOAD_PHOTO -> profileCustomMediaUri ?: profile.localAvatarUri ?: profile.avatarUrl ?: trackCoverFallback
        ProfileBackgroundMode.UPLOAD_VIDEO -> trackCoverFallback
        ProfileBackgroundMode.ANIMATED_GRADIENT -> null
    }

    var videoFrameBitmap by remember(profileCustomMediaUri, profileBackgroundMode) {
        mutableStateOf<Bitmap?>(null)
    }
    LaunchedEffect(profileCustomMediaUri, profileBackgroundMode) {
        if (profileBackgroundMode == ProfileBackgroundMode.UPLOAD_VIDEO && !profileCustomMediaUri.isNullOrBlank()) {
            videoFrameBitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val mmr = MediaMetadataRetriever()
                    try {
                        mmr.setDataSource(context, Uri.parse(profileCustomMediaUri))
                        mmr.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?: mmr.frameAtTime
                    } finally {
                        runCatching { mmr.release() }
                    }
                }.getOrNull()
            }
        } else {
            videoFrameBitmap = null
        }
    }

    val motionTransition = rememberInfiniteTransition(label = "profileBgMotion")
    val kineticScale by motionTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(7500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kineticScale"
    )
    val gradientShift by motionTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gradientShift"
    )

    val recentDisplayTracks = remember(recentEntries, favoriteTracks, fallbackTracks) {
        val fromHistory = recentEntries.map { it.track }
        (fromHistory + favoriteTracks + fallbackTracks).distinctBy { it.id }.take(6)
    }

    val profileBgHaze = remember { HazeState() }

    BoxWithConstraints(modifier = modifier.fillMaxSize().background(Color.Black)) {
        val isCompactScreen = maxWidth < 360.dp
        val isLargeScreen = maxWidth >= 600.dp
        val outerHorizPad = if (isCompactScreen) 10.dp else 14.dp
        val sheetHorizPad = if (isCompactScreen) 14.dp else 18.dp
        val avatarSize = if (isCompactScreen) 74.dp else if (isLargeScreen) 92.dp else 88.dp
        val sheetTopOffset = if (isCompactScreen) 34.dp else 42.dp
        val effectiveBottomClearance = maxOf(bottomContentPadding, 128.dp)

        // 1. Dynamic Editorial Background (Track Cover, Artist MV, Photo, Video Frame, or Animated Gradient)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(profileBgHaze)
        ) {
            when (profileBackgroundMode) {
                ProfileBackgroundMode.ANIMATED_GRADIENT -> {
                    val primary = currentTrack?.accentColor ?: NoctyPalette.AuroraViolet
                    val secondary = currentTrack?.secondaryColor ?: Color(0xFF3A3A3C)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to primary.copy(alpha = 0.45f + gradientShift * 0.25f),
                                    0.45f to secondary.copy(alpha = 0.35f + (1f - gradientShift) * 0.20f),
                                    0.85f to Color(0xFF0A0A0D),
                                    1.0f to Color.Black
                                )
                            )
                    )
                }

                ProfileBackgroundMode.UPLOAD_VIDEO -> {
                    val bmp = videoFrameBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = profile.displayName,
                            contentScale = ContentScale.Crop,
                            colorFilter = bgColorFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(bgBlurDp)
                                .graphicsLayer {
                                    scaleX = kineticScale
                                    scaleY = kineticScale
                                }
                        )
                    } else if (!bgPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = bgPhotoUrl,
                            contentDescription = profile.displayName,
                            contentScale = ContentScale.Crop,
                            colorFilter = bgColorFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(bgBlurDp)
                                .graphicsLayer {
                                    scaleX = kineticScale
                                    scaleY = kineticScale
                                }
                        )
                    }
                }

                else -> {
                    val isKinetic = profileBackgroundMode == ProfileBackgroundMode.ARTIST_MV
                    val motionMod = if (isKinetic) {
                        Modifier
                            .fillMaxSize()
                            .blur(bgBlurDp)
                            .graphicsLayer {
                                scaleX = kineticScale
                                scaleY = kineticScale
                            }
                    } else {
                        Modifier
                            .fillMaxSize()
                            .blur(bgBlurDp)
                    }
                    Image(
                        painter = painterResource(id = R.drawable.img_nocty_brand_icon),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        colorFilter = bgColorFilter,
                        modifier = motionMod
                    )
                    if (!bgPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = bgPhotoUrl,
                            contentDescription = profile.displayName,
                            contentScale = ContentScale.Crop,
                            colorFilter = bgColorFilter,
                            modifier = motionMod
                        )
                    }
                }
            }
            // Configurable Dim Scrim + Smooth Vignette fading into pitch black
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = profileBackgroundDim.coerceIn(0f, 0.85f)))
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.45f to Color(0x45111215),
                            0.76f to Color(0xEB000000),
                            1.0f to Color.Black
                        )
                    )
            )
        }

        // 2. Scrollable Foreground: Top Floating Bar + Overlapping Frosted Editorial Glass Sheet
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = topOverlayPadding)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = effectiveBottomClearance)
        ) {
            // Top Floating Bar: (<) Back | @username | [Edit Profil] + (Gear)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isCompactScreen) 12.dp else 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FrostedTopCircleButton(
                    hazeState = profileBgHaze,
                    onClick = onNavigateBack,
                    testTag = "profile_back_button"
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = strings.back,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = "@${profile.username.trim().removePrefix("@")}",
                    style = if (isCompactScreen) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF0E1118),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(horizontal = 6.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.55f))
                        .padding(horizontal = if (isCompactScreen) 10.dp else 12.dp, vertical = 5.dp)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactScreen) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xB82C2C2E),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { onOpenEditProfile() }
                            .testTag("profile_edit_button")
                    ) {
                        Text(
                            text = strings.editProfile,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = if (isCompactScreen) 10.dp else 14.dp, vertical = 10.dp)
                        )
                    }

                    FrostedTopCircleButton(
                        hazeState = profileBgHaze,
                        onClick = onOpenSettings,
                        testTag = "profile_settings_button"
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = strings.settingsTitle,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 3. Overlapping Frosted Glass Sheet + Top-Left Overlapping Circular Avatar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = outerHorizPad)
            ) {
                val sheetShape = RoundedCornerShape(
                    topStart = 32.dp,
                    topEnd = 32.dp,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                )

                // Main Frosted Dark Glass Sheet starting below avatar top
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = sheetTopOffset)
                        .clip(sheetShape)
                        .hazeEffect(
                            state = profileBgHaze,
                            style = HazeStyle(
                                backgroundColor = Color(0xA61C1C1E),
                                tint = HazeTint(Color(0x9E1C1C1E)),
                                blurRadius = (28f * intensity).dp,
                                noiseFactor = 0.03f
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                0.0f to Color.White.copy(alpha = 0.34f),
                                0.65f to Color.White.copy(alpha = 0.14f),
                                1.0f to Color.Transparent
                            ),
                            shape = sheetShape
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = sheetHorizPad, vertical = 12.dp)
                    ) {
                        // Centered Sheet Drag Handle
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(42.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.38f))
                        )

                        Spacer(modifier = Modifier.height(if (isCompactScreen) 38.dp else 44.dp))

                        // Display Name + @username + Listener/Aura pills on left | Star & Chat Circle Buttons on right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IosEmojiText(
                                    text = profile.displayName.replace("\n", " "),
                                    style = if (isCompactScreen) {
                                        MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                                    } else {
                                        MaterialTheme.typography.displayMedium
                                    },
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                FlowRow(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    itemVerticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "@${profile.username.trim().removePrefix("@")}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.62f),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = currentTier.accentColor.copy(alpha = 0.22f),
                                        border = BorderStroke(0.9.dp, currentTier.accentColor.copy(alpha = 0.72f)),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { showSonicTierSheet = true }
                                            .testTag("profile_sonic_tier_badge")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.WorkspacePremium,
                                                contentDescription = null,
                                                tint = currentTier.accentColor,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = if (isIndonesian) currentTier.titleId else currentTier.titleEn,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = TextUnit(10.5f, TextUnitType.Sp),
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = Color.White,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF00D4FF).copy(alpha = 0.20f),
                                        border = BorderStroke(0.9.dp, Color(0xFF00D4FF).copy(alpha = 0.60f)),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { onOpenStudioSection(StudioSection.WEEKLY_AURA) }
                                            .testTag("profile_weekly_aura_badge")
                                    ) {
                                        Text(
                                            text = recapSummary.auraHeadline,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = TextUnit(10f, TextUnitType.Sp),
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FrostedSmallCircleIcon(
                                    onClick = {
                                        if (onOpenRecap != null) onOpenRecap() else showRecapDialog = true
                                    },
                                    testTag = "profile_star_button"
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = strings.recap,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Box {
                                    FrostedSmallCircleIcon(
                                        onClick = onOpenDm,
                                        testTag = "profile_chat_button"
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChatBubble,
                                            contentDescription = if (isIndonesian) "Pesan Teman NOCTY" else "NOCTY Messages",
                                            tint = Color.White,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    if (dmUnreadCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF0A84FF))
                                                .border(1.2.dp, Color.Black, CircleShape)
                                        )
                                    }
                                }
                            }
                        }

                        if (profile.moodStatus.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                IosEmojiText(
                                    text = profile.moodStatus,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 2-Line Clean Bio
                        IosEmojiText(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.86f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (profile.externalLink.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val rawLink = profile.externalLink.trim()
                            val normalizedUrl = if (rawLink.startsWith("http://") || rawLink.startsWith("https://")) {
                                rawLink
                            } else {
                                "https://$rawLink"
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(0.9.dp, Color(0xFF8BE2FF).copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalizedUrl)))
                                        }
                                    }
                                    .testTag("profile_external_link_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Link,
                                        contentDescription = null,
                                        tint = Color(0xFF8BE2FF),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = rawLink.removePrefix("https://").removePrefix("http://"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF8BE2FF),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // 3-Column Minimalist Stats Without Divider Boxes
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            EditorialStatColumn(
                                value = profile.followersCount.toString(),
                                label = strings.followersLabel,
                                modifier = Modifier.weight(1f)
                            )
                            EditorialStatColumn(
                                value = profile.followingCount.toString(),
                                label = strings.followingLabel,
                                modifier = Modifier.weight(1f)
                            )
                            EditorialStatColumn(
                                value = "${profile.dailyStreak}d",
                                label = strings.streakLabel,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(onClick = onOpenStreak)
                                    .testTag("profile_streak_stat")
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Outlined Tag Pills (`@tengahmalam`, `@mellow`, `@hifi`, `@fokus`)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            profile.moodTags
                                .map { it.trim().removePrefix("@").lowercase().replace(" ", "") }
                                .filter { it.isNotBlank() }
                                .take(4)
                                .forEach { cleanTag ->
                                    val formattedTag = "@$cleanTag"
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.06f))
                                            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = formattedTag,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White.copy(alpha = 0.88f)
                                        )
                                    }
                                }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Folder-Tab Container (`RECENT` & `SPACE`) + Layered Stacked Glass Cards
                        FolderTabsAndStackedCards(
                            activeTab = activeProfileTab,
                            recentTracks = recentDisplayTracks,
                            spaceCards = spaceCards,
                            currentTrackId = currentTrack?.id,
                            isPlaying = isPlaying,
                            activeCardIndex = activeCardIndex,
                            monochromeFilter = monochromeFilter,
                            onSelectTab = { activeProfileTab = it },
                            onSelectRecentTrack = { idx, track ->
                                activeCardIndex = idx
                                onPlayTrack(track, recentDisplayTracks)
                            },
                            onTapSpaceCard = { idx, card ->
                                activeCardIndex = idx
                                when (card.type) {
                                    SpaceCardType.MUSIC -> card.track?.let { onPlayTrack(it, listOf(it)) }
                                    SpaceCardType.LYRICS -> editingQuoteCard = card
                                    SpaceCardType.PICTURE -> spacePhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                            onCycleSpaceReaction = { card ->
                                val curIdx = REACTION_EMOJIS.indexOf(card.reactionEmoji)
                                val nextEmoji = REACTION_EMOJIS[(curIdx + 1) % REACTION_EMOJIS.size]
                                onUpdateSpaceCard(card.id) { it.copy(reactionEmoji = nextEmoji) }
                            },
                            onOpenStickerPicker = { card -> stickerTargetCard = card }
                        )

                        Spacer(modifier = Modifier.height(34.dp))
                    }

                    // Smooth bottom black gradient fade-out so the frosted sheet dissolves seamlessly into #000000
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(76.dp)
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.55f to Color(0x9E000000),
                                    1.0f to Color.Black
                                )
                            )
                    )
                }

                // Overlapping Circular Avatar with Sonic Tier Progress Ring
                SonicTierAvatarRing(
                    tier = currentTier,
                    size = avatarSize,
                    ringWidth = 3.5.dp,
                    onClick = onOpenEditProfile,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = if (isCompactScreen) 12.dp else 16.dp)
                        .shadow(16.dp, CircleShape)
                        .testTag("profile_avatar_overlapping")
                ) {
                    val avatarModel = profile.localAvatarUri ?: profile.avatarUrl
                    if (!avatarModel.isNullOrBlank()) {
                        AsyncImage(
                            model = avatarModel,
                            contentDescription = profile.displayName,
                            contentScale = ContentScale.Crop,
                            colorFilter = bgColorFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_nocty_brand_icon),
                            contentDescription = profile.displayName,
                            contentScale = ContentScale.Crop,
                            colorFilter = bgColorFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Bottom Editorial Sections above Floating Dock (Nocty Studio Shortcut, Weekly Highlight & Lyric Whispers)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isCompactScreen) 10.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ServiceConnectionPairCards(
                    spotifyConnection = spotifyConnection,
                    ytMusicConnection = ytMusicConnection,
                    onRequestLogin = onConnectServiceClick,
                    onManageService = onManageServiceClick
                )

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xA61C1C1E),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenStudio)
                        .testTag("profile_open_studio_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(NoctyPalette.AuroraViolet.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = NoctyPalette.AuroraViolet,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = strings.studioTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = strings.studioSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.68f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = strings.studioTitle,
                            tint = Color.White
                        )
                    }
                }

                // Quick-Launch Row: Weekly Aura 9:16 | Roast My Taste | Duel Kecocokan
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(
                            StudioSection.WEEKLY_AURA,
                            if (isIndonesian) "Aura 9:16" else "Aura 9:16",
                            "profile_quick_weekly_aura"
                        ),
                        Triple(
                            StudioSection.ROAST_MY_TASTE,
                            "Roast Taste",
                            "profile_quick_roast"
                        ),
                        Triple(
                            StudioSection.COMPATIBILITY_TEST,
                            if (isIndonesian) "Duel Match" else "Match Test",
                            "profile_quick_compat"
                        )
                    ).forEach { (sec, label, tag) ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0x991C1C1E),
                            border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.20f)),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenStudioSection(sec) }
                                .testTag(tag)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (onOpenRecap != null) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF0026FF),
                        border = BorderStroke(1.dp, Color(0xFFC8FF00).copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenRecap)
                            .testTag("profile_open_recap_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = Color(0xFFC8FF00),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "NOCTY Music Passport",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = if (isIndonesian) {
                                            "Paspor musik interaktif, stempel & Story HD"
                                        } else {
                                            "Interactive music passport, stamps & HD Story"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFC8FF00)
                            ) {
                                Text(
                                    text = if (isIndonesian) "Tonton" else "Watch",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.Black,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                NoctyCrittersCollectorSection(
                    critterState = critterState,
                    dailyStreak = profile.dailyStreak,
                    evolutionStage = evolutionStage,
                    currentTier = currentTier,
                    listeningMinutes = profile.listeningMinutes,
                    isPlaying = isPlaying,
                    isIndonesian = isIndonesian,
                    onInspectCritter = { inspectingCritter = it },
                    onSelectCritter = onSelectCritter,
                    onOpenCapsule = onOpenCapsule,
                    onOpenTierSheet = { showSonicTierSheet = true }
                )

                WeeklyHighlightCard(
                    recapSummary = recapSummary,
                    monochromeFilter = monochromeFilter,
                    onPlayTopTrack = { topTrack ->
                        onPlayTrack(topTrack, recentDisplayTracks)
                    },
                    onOpenSlip = {
                        if (onOpenSlipStudio != null) {
                            onOpenSlipStudio()
                        } else {
                            showSlipDialog = true
                        }
                    }
                )

                LyricWhispersSection(
                    profile = profile,
                    lyricWhispers = lyricWhispers,
                    knownTracks = (listOfNotNull(currentTrack) + recentDisplayTracks + favoriteTracks + fallbackTracks)
                        .distinctBy { it.id },
                    monochromeFilter = monochromeFilter,
                    onOpenAddWhisper = { showAddWhisperDialog = true }
                )
            }
        }
    }

    if (showSlipDialog) {
        SlipNoctyDialog(
            profile = profile,
            recentTracks = recentDisplayTracks,
            recapSummary = recapSummary,
            onOpenTwin = {
                showSlipDialog = false
                onOpenTwin()
            },
            onShare = { slipText ->
                runCatching {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, slipText)
                    }
                    context.startActivity(Intent.createChooser(intent, strings.slipNocty))
                }
            },
            onDismiss = { showSlipDialog = false }
        )
    }

    if (showRecapDialog) {
        WeeklyAuraRecapDialog(
            profile = profile,
            recap = recapSummary,
            onShare = {
                runCatching {
                    val shareBody = "${strings.shareProfileText} — @${profile.username} • ${recapSummary.totalMinutes} min • ${recapSummary.auraHeadline}"
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareBody)
                    }
                    context.startActivity(Intent.createChooser(intent, strings.recapTitle))
                }
            },
            onDismiss = { showRecapDialog = false }
        )
    }

    if (showAddWhisperDialog) {
        val targetTrack = currentTrack ?: recentDisplayTracks.firstOrNull() ?: fallbackTracks.firstOrNull()
        val targetId = targetTrack?.id ?: "profile_whisper_note"
        var whisperDraft by remember(targetId) {
            mutableStateOf(lyricWhispers[targetId].orEmpty())
        }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAddWhisperDialog = false },
            sheetState = sheetState,
            containerColor = if (colors.isDark) Color(0xF2141418) else Color(0xF8F7F9FC),
            contentColor = colors.textPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.profileWhispersTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                if (targetTrack != null) {
                    Text(
                        text = "${targetTrack.title} — ${targetTrack.artist}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IosEmojiInputField(
                    value = whisperDraft,
                    onValueChange = { whisperDraft = it },
                    placeholder = strings.lyricWhisperPlaceholder,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showAddWhisperDialog = false },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) { Text(strings.cancel) }
                    Button(
                        onClick = {
                            val cleaned = whisperDraft.trim()
                            if (cleaned.isNotEmpty()) {
                                onSaveLyricWhisper(targetId, cleaned)
                            }
                            showAddWhisperDialog = false
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) { Text(strings.save) }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    editingQuoteCard?.let { card ->
        var draft by remember(card.id) { mutableStateOf(card.quote.orEmpty()) }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { editingQuoteCard = null },
            sheetState = sheetState,
            containerColor = if (colors.isDark) Color(0xF2141418) else Color(0xF8F7F9FC),
            contentColor = colors.textPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.spaceAddQuote,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                IosEmojiInputField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = strings.lyricWhisperPlaceholder,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        editingQuoteCard = null
                        spacePhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.spaceAddPhoto)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { editingQuoteCard = null },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) { Text(strings.cancel) }
                    Button(
                        onClick = {
                            onUpdateSpaceCard(card.id) { it.copy(quote = draft) }
                            editingQuoteCard = null
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) { Text(strings.save) }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    stickerTargetCard?.let { target ->
        AestheticStickerPickerSheet(
            onPickSticker = { picked ->
                onUpdateSpaceCard(target.id) {
                    it.copy(stickers = (it.stickers + picked).distinct().takeLast(6))
                }
            },
            onDismiss = { stickerTargetCard = null }
        )
    }

    if (showSonicTierSheet) {
        SonicTierProgressSheet(
            currentTier = currentTier,
            listeningMinutes = profile.listeningMinutes,
            unlockedCritterCount = critterState.unlockedCritterIds.size,
            isIndonesian = isIndonesian,
            onDismiss = { showSonicTierSheet = false }
        )
    }

    inspectingCritter?.let { critter ->
        CritterInspectorSheet(
            critter = critter,
            isUnlocked = critter.id in critterState.unlockedCritterIds,
            isEquipped = critter.id == critterState.activeCritterId,
            evolutionStage = evolutionStage,
            botanicalCollected = CritterCatalog.botanicalPackIds.count { it in critterState.unlockedCritterIds },
            dailyStreak = profile.dailyStreak,
            openedCapsules = critterState.openedCapsulesCount,
            isIndonesian = isIndonesian,
            onEquip = {
                onSelectCritter(critter.id)
                inspectingCritter = null
            },
            onDismiss = { inspectingCritter = null }
        )
    }

    capsuleOutcome?.let { (rolledCritter, isNewUnlock, deluxeUnlocks) ->
        MysteryCapsuleRevealSheet(
            critter = rolledCritter,
            isNewUnlock = isNewUnlock,
            deluxeUnlocks = deluxeUnlocks,
            isIndonesian = isIndonesian,
            onEquip = {
                onSelectCritter(rolledCritter.id)
                onDismissCapsule()
            },
            onDismiss = onDismissCapsule
        )
    }
}

@Composable
private fun FolderTabsAndStackedCards(
    activeTab: ProfileTab,
    recentTracks: List<Track>,
    spaceCards: List<SpaceCardItem>,
    currentTrackId: String?,
    isPlaying: Boolean,
    activeCardIndex: Int,
    monochromeFilter: ColorFilter,
    onSelectTab: (ProfileTab) -> Unit,
    onSelectRecentTrack: (Int, Track) -> Unit,
    onTapSpaceCard: (Int, SpaceCardItem) -> Unit,
    onCycleSpaceReaction: (SpaceCardItem) -> Unit,
    onOpenStickerPicker: (SpaceCardItem) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val activeBodyColor = Color(0x883A3A3D)
    val inactiveTabColor = Color(0x441C1C1E)
    val borderColor = Color.White.copy(alpha = 0.22f)

    Box(modifier = Modifier.fillMaxWidth()) {
        // Subtle 2-layer stacked card depth underneath the folder body
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.86f)
                .height(22.dp)
                .offset(y = 12.dp)
                .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                .background(Color(0x44242426))
                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.93f)
                .height(22.dp)
                .offset(y = 6.dp)
                .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
                .background(Color(0x662C2C2E))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            // Folder Tabs Row: RECENT | SPACE
            Row(modifier = Modifier.fillMaxWidth()) {
                val recentSelected = activeTab == ProfileTab.RECENT
                val spaceSelected = activeTab == ProfileTab.SPACE

                FolderTabHeader(
                    label = strings.profileTabRecent,
                    selected = recentSelected,
                    activeColor = activeBodyColor,
                    inactiveColor = inactiveTabColor,
                    borderColor = borderColor,
                    onClick = { onSelectTab(ProfileTab.RECENT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_tab_recent")
                )
                FolderTabHeader(
                    label = strings.profileTabSpace,
                    selected = spaceSelected,
                    activeColor = activeBodyColor,
                    inactiveColor = inactiveTabColor,
                    borderColor = borderColor,
                    onClick = { onSelectTab(ProfileTab.SPACE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_tab_space")
                )
            }

            // Merged Frosted Folder Body
            val bodyShape = RoundedCornerShape(
                topStart = if (activeTab == ProfileTab.RECENT) 0.dp else 18.dp,
                topEnd = if (activeTab == ProfileTab.SPACE) 0.dp else 18.dp,
                bottomStart = 24.dp,
                bottomEnd = 24.dp
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(bodyShape)
                    .background(activeBodyColor)
                    .border(1.dp, borderColor, bodyShape)
                    .padding(14.dp)
            ) {
                if (activeTab == ProfileTab.RECENT) {
                    val defaultEmojis = listOf("🙂", "😢", "😅")
                    val shownTracks = recentTracks.take(6)
                    val focusedTrack = shownTracks.getOrNull(activeCardIndex.coerceIn(0, (shownTracks.size - 1).coerceAtLeast(0)))
                        ?: shownTracks.firstOrNull()

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (shownTracks.isEmpty()) {
                            Text(
                                text = strings.noFavoritesYet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(end = 6.dp)
                            ) {
                                itemsIndexed(shownTracks, key = { idx, t -> "recent_${idx}_${t.id}" }) { idx, track ->
                                    val isCurrent = track.id == currentTrackId || idx == activeCardIndex
                                    SquareReactionCard(
                                        coverUrl = track.coverUrl,
                                        title = track.title,
                                        showWaveform = isCurrent && (isPlaying || idx == 1 || shownTracks.size == 1),
                                        reactionEmoji = defaultEmojis[idx % defaultEmojis.size],
                                        monochromeFilter = monochromeFilter,
                                        onClick = { onSelectRecentTrack(idx, track) },
                                        onReactionClick = {}
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = focusedTrack?.title ?: strings.cardSongLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = focusedTrack?.artist ?: "tengahmalam",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.65f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    val focusedCard = spaceCards.getOrNull(activeCardIndex.coerceIn(0, (spaceCards.size - 1).coerceAtLeast(0)))
                        ?: spaceCards.firstOrNull()
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(end = 6.dp)
                        ) {
                            itemsIndexed(spaceCards, key = { _, c -> c.id }) { idx, card ->
                                val showWave = card.type == SpaceCardType.MUSIC || idx == 1
                                SquareReactionCard(
                                    coverUrl = card.imageUri ?: card.track?.coverUrl,
                                    title = card.title,
                                    showWaveform = showWave,
                                    reactionEmoji = card.reactionEmoji,
                                    monochromeFilter = monochromeFilter,
                                    onClick = { onTapSpaceCard(idx, card) },
                                    onReactionClick = { onCycleSpaceReaction(card) }
                                )
                            }
                        }
                        Column {
                            IosEmojiText(
                                text = focusedCard?.title ?: strings.cardSongLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1
                            )
                            IosEmojiText(
                                text = focusedCard?.quote ?: focusedCard?.subtitle ?: "tengahmalam",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (focusedCard != null) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                items(focusedCard.stickers, key = { it }) { sticker ->
                                    RenderAestheticSticker(stickerValue = sticker)
                                }
                                item {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.10f))
                                            .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                                            .clickable { onOpenStickerPicker(focusedCard) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .testTag("profile_add_space_sticker_button")
                                    ) {
                                        Text(
                                            text = "+ ${strings.spaceAddSticker}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderTabHeader(
    label: String,
    selected: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .background(if (selected) activeColor else inactiveColor)
            .drawBehind {
                if (selected) {
                    drawLine(
                        color = borderColor,
                        start = androidx.compose.ui.geometry.Offset(0f, 0f),
                        end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.56f)
        )
    }
}

@Composable
private fun SquareReactionCard(
    coverUrl: String?,
    title: String,
    showWaveform: Boolean,
    reactionEmoji: String,
    monochromeFilter: ColorFilter,
    onClick: () -> Unit,
    onReactionClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(96.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 4.dp, bottom = 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1F1F23))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_nocty_brand_icon),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                colorFilter = monochromeFilter,
                modifier = Modifier.fillMaxSize()
            )
            if (!coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = coverUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    colorFilter = monochromeFilter,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (showWaveform) 0.34f else 0.16f))
            )
            if (showWaveform) {
                AnimatedAudioWaveform(
                    isPlaying = true,
                    barColor = Color.White,
                    modifier = Modifier.size(width = 28.dp, height = 22.dp)
                )
            }
        }

        // Glossy iOS 26 reaction sticker badge at bottom-right corner
        AppleGlossyStickerBadge(
            emoji = reactionEmoji,
            size = 28.dp,
            onClick = onReactionClick,
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }
}

@Composable
private fun EditorialStatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.62f)
        )
    }
}

@Composable
private fun FrostedTopCircleButton(
    hazeState: HazeState,
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = Color(0x99242428),
                    tint = HazeTint(Color(0x88242428)),
                    blurRadius = 20.dp
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun FrostedSmallCircleIcon(
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SlipNoctyDialog(
    profile: UserProfile,
    recentTracks: List<Track>,
    recapSummary: RecapSummary,
    onOpenTwin: () -> Unit,
    onShare: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val receiptItems = recentTracks.take(5)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val shareText = buildString {
        appendLine("NOCTY AUDIO RECEIPT")
        appendLine("@${profile.username.trim().removePrefix("@")} • ${recapSummary.auraHeadline}")
        appendLine("-------------------------")
        receiptItems.forEachIndexed { i, t ->
            appendLine("${i + 1}. ${t.title} - ${t.artist}")
        }
        appendLine("-------------------------")
        appendLine("TOTAL: ${recapSummary.totalMinutes} MIN • STREAK ${recapSummary.dailyStreak}D")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xF2141418) else Color(0xF8F7F9FC),
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.slipNoctyTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Text(
                text = "@${profile.username.trim().removePrefix("@")} • ${recapSummary.auraHeadline}",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            HorizontalDivider(color = colors.glassBorderMid)
            receiptItems.forEachIndexed { idx, track ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${idx + 1}. ${track.title} — ${track.artist}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            OutlinedButton(
                onClick = onOpenTwin,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(strings.twinTitle)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) { Text(strings.close) }
                Button(
                    onClick = { onShare(shareText) },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.share)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeeklyAuraRecapDialog(
    profile: UserProfile,
    recap: RecapSummary,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xF2141418) else Color(0xF8F7F9FC),
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.recapTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Text(
                text = strings.recapSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Text(
                text = recap.auraHeadline,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Text(
                text = "${strings.recapTopMood}: ${recap.topMood}",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary
            )
            Text(
                text = "${recap.totalMinutes} ${strings.minutesListened} • ${recap.dailyStreak}d ${strings.streakLabel}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
            recap.topTrack?.let { top ->
                Text(
                    text = "${strings.recapTopTrack}: ${top.title} — ${top.artist}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
            }
            if (recap.topArtists.isNotEmpty()) {
                Text(
                    text = "Top Artists: ${recap.topArtists.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) { Text(strings.close) }
                Button(
                    onClick = onShare,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) { Text(strings.share) }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun WeeklyHighlightCard(
    recapSummary: RecapSummary,
    monochromeFilter: ColorFilter,
    onPlayTopTrack: (Track) -> Unit,
    onOpenSlip: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val shape = RoundedCornerShape(24.dp)
    val hours = recapSummary.totalMinutes / 60
    val mins = recapSummary.totalMinutes % 60

    Surface(
        shape = shape,
        color = Color(0xCC141417),
        border = BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.08f)
                )
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.profileWeeklyHighlightTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = recapSummary.auraHeadline,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.86f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (hours > 0) "${hours}j ${mins}m" else "${recapSummary.totalMinutes} min",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White
                    )
                    Text(
                        text = strings.profileListeningTimeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.62f)
                    )
                }

                Text(
                    text = "${recapSummary.totalMinutes} ${strings.minutesListened}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = Color.White.copy(alpha = 0.72f)
                )
            }

            recapSummary.topTrack?.let { top ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                        .clickable { onPlayTopTrack(top) }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1F1F23))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_nocty_brand_icon),
                            contentDescription = top.title,
                            contentScale = ContentScale.Crop,
                            colorFilter = monochromeFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (!top.coverUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = top.coverUrl,
                                contentDescription = top.title,
                                contentScale = ContentScale.Crop,
                                colorFilter = monochromeFilter,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.recapTopTrack,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.56f)
                        )
                        Text(
                            text = top.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = top.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.68f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = top.title,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenSlip,
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("profile_open_slip_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.profileOpenSlipButton, color = Color.White)
            }
        }
    }
}

private data class ProfileWhisperItem(
    val senderName: String,
    val senderHandle: String,
    val message: String,
    val trackHint: String?,
    val avatarModel: String?
)

@Composable
private fun LyricWhispersSection(
    profile: UserProfile,
    lyricWhispers: Map<String, String>,
    knownTracks: List<Track>,
    monochromeFilter: ColorFilter,
    onOpenAddWhisper: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val shape = RoundedCornerShape(24.dp)
    val trackMap = remember(knownTracks) { knownTracks.associateBy { it.id } }

    val items = remember(lyricWhispers, profile, trackMap, strings.language) {
        val userSaved = lyricWhispers.entries.map { (trackId, note) ->
            val track = trackMap[trackId]
            ProfileWhisperItem(
                senderName = profile.displayName.replace("\n", " "),
                senderHandle = "@${profile.username.trim().removePrefix("@")}",
                message = note,
                trackHint = track?.let { "${it.title} • ${it.artist}" },
                avatarModel = profile.localAvatarUri ?: profile.avatarUrl
            )
        }
        val curated = listOf(
            ProfileWhisperItem(
                senderName = "Elena Juni",
                senderHandle = "@elena.juni",
                message = if (strings.language == com.example.i18n.NoctyLanguage.INDONESIAN) {
                    "“Cahaya kota memudar pelan, menyisakan gema bass dan lirik tengah malam yang hangat.”"
                } else {
                    "“City lights fade slow, leaving warm midnight bass and quiet lyric echoes.”"
                },
                trackHint = knownTracks.firstOrNull()?.let { "${it.title} • ${it.artist}" },
                avatarModel = knownTracks.firstOrNull()?.coverUrl
            ),
            ProfileWhisperItem(
                senderName = "Nadia Malam",
                senderHandle = "@nadia.malam",
                message = if (strings.language == com.example.i18n.NoctyLanguage.INDONESIAN) {
                    "“Terima kasih sudah memutar lagu ini di Twin—terasa pas saat hujan turun.”"
                } else {
                    "“Loved catching this track in Twin tonight—hits differently when the rain starts.”"
                },
                trackHint = knownTracks.getOrNull(1)?.let { "${it.title} • ${it.artist}" },
                avatarModel = knownTracks.getOrNull(1)?.coverUrl
            )
        )
        (userSaved + curated).take(4)
    }

    Surface(
        shape = shape,
        color = Color(0xCC141417),
        border = BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.08f)
                )
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.profileWhispersTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                        .clickable(onClick = onOpenAddWhisper)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("profile_add_whisper_button"),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = strings.profileAddWhisperAction,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = strings.profileAddWhisperAction,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }

            items.forEachIndexed { idx, whisper ->
                if (idx > 0) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF222226))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_nocty_brand_icon),
                            contentDescription = whisper.senderName,
                            contentScale = ContentScale.Crop,
                            colorFilter = monochromeFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (!whisper.avatarModel.isNullOrBlank()) {
                            AsyncImage(
                                model = whisper.avatarModel,
                                contentDescription = whisper.senderName,
                                contentScale = ContentScale.Crop,
                                colorFilter = monochromeFilter,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IosEmojiText(
                            text = whisper.message,
                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                            color = Color.White.copy(alpha = 0.90f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IosEmojiText(
                                text = whisper.senderName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = whisper.senderHandle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.56f)
                            )
                        }
                        if (!whisper.trackHint.isNullOrBlank()) {
                            Text(
                                text = whisper.trackHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.48f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
