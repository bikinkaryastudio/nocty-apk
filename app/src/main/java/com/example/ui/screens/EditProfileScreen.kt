package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.model.NoctySettingsState
import com.example.data.model.ProfileBackgroundMode
import com.example.data.model.SonicTier
import com.example.data.model.Track
import com.example.data.model.UserProfile
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.IosEmojiInputField
import com.example.ui.components.IosEmojiText
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyGlassChip
import com.example.ui.components.NoctyGlassSlider
import com.example.ui.components.NoctyGlassSwitch
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileScreen(
    profile: UserProfile,
    settings: NoctySettingsState,
    currentTrack: Track?,
    fallbackTracks: List<Track>,
    unlockedCritterCount: Int = 1,
    onSearchCoverTracks: suspend (String) -> List<Track>,
    onSaveFullProfile: (
        displayName: String,
        username: String,
        bio: String,
        moodStatus: String,
        externalLink: String,
        localAvatarUri: String?,
        moodTags: List<String>,
        profileBackgroundMode: ProfileBackgroundMode,
        profileCustomMediaUri: String?,
        profileBackgroundBlur: Float,
        profileBackgroundDim: Float,
        profileBackgroundMonochrome: Boolean
    ) -> Unit,
    onSignOut: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onCancel)

    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val isIndonesian = strings.language == NoctyLanguage.INDONESIAN

    var displayName by remember(profile) { mutableStateOf(profile.displayName) }
    var username by remember(profile) { mutableStateOf(profile.username) }
    var bio by remember(profile) { mutableStateOf(profile.bio) }
    var moodStatus by remember(profile) { mutableStateOf(profile.moodStatus) }
    var externalLink by remember(profile) { mutableStateOf(profile.externalLink) }
    var avatarUri by remember(profile) { mutableStateOf(profile.localAvatarUri ?: profile.avatarUrl) }
    var selectedTags by remember(profile) { mutableStateOf(profile.moodTags) }
    val sonicTier = remember(profile.listeningMinutes, unlockedCritterCount) {
        SonicTier.computeFor(profile.listeningMinutes, unlockedCritterCount)
    }

    var bgMode by remember(settings.profileBackgroundMode) { mutableStateOf(settings.profileBackgroundMode) }
    var customMediaUri by remember(settings.profileCustomMediaUri) { mutableStateOf(settings.profileCustomMediaUri) }
    var bgBlur by remember(settings.profileBackgroundBlur) { mutableFloatStateOf(settings.profileBackgroundBlur) }
    var bgDim by remember(settings.profileBackgroundDim) { mutableFloatStateOf(settings.profileBackgroundDim) }
    var bgMonochrome by remember(settings.profileBackgroundMonochrome) { mutableStateOf(settings.profileBackgroundMonochrome) }

    var bgPickerTab by remember {
        mutableIntStateOf(
            when (settings.profileBackgroundMode) {
                ProfileBackgroundMode.UPLOAD_PHOTO,
                ProfileBackgroundMode.UPLOAD_VIDEO -> 2
                ProfileBackgroundMode.ARTIST_MV,
                ProfileBackgroundMode.ANIMATED_GRADIENT -> 1
                ProfileBackgroundMode.TRACK_COVER -> 0
            }
        )
    }
    var coverSearchQuery by remember { mutableStateOf("") }
    var coverSearchResults by remember(fallbackTracks) { mutableStateOf(fallbackTracks.take(12)) }
    var coverSearchLoading by remember { mutableStateOf(false) }

    LaunchedEffect(coverSearchQuery) {
        delay(280)
        coverSearchLoading = true
        coverSearchResults = runCatching { onSearchCoverTracks(coverSearchQuery) }
            .getOrDefault(fallbackTracks.take(12))
        coverSearchLoading = false
    }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            avatarUri = uri.toString()
        }
    }

    val bgPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            bgMode = ProfileBackgroundMode.UPLOAD_PHOTO
            customMediaUri = uri.toString()
        }
    }

    val bgVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            bgMode = ProfileBackgroundMode.UPLOAD_VIDEO
            customMediaUri = uri.toString()
        }
    }

    val monochromeMatrix = remember { ColorMatrix().apply { setToSaturation(0f) } }
    val monochromeFilter = remember(monochromeMatrix) { ColorFilter.colorMatrix(monochromeMatrix) }
    val activeColorFilter = if (bgMonochrome) monochromeFilter else null

    var previewVideoFrame by remember(customMediaUri, bgMode) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(customMediaUri, bgMode) {
        if (bgMode == ProfileBackgroundMode.UPLOAD_VIDEO && !customMediaUri.isNullOrBlank()) {
            previewVideoFrame = withContext(Dispatchers.IO) {
                runCatching {
                    val mmr = MediaMetadataRetriever()
                    try {
                        mmr.setDataSource(context, Uri.parse(customMediaUri))
                        mmr.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?: mmr.frameAtTime
                    } finally {
                        runCatching { mmr.release() }
                    }
                }.getOrNull()
            }
        } else {
            previewVideoFrame = null
        }
    }

    val availableTags = listOf("Tengah Malam", "Mellow", "Hi-Fi", "Fokus", "Indie", "R&B", "Chill", "Lo-Fi")
    val previewCoverUrl = when (bgMode) {
        ProfileBackgroundMode.TRACK_COVER -> customMediaUri ?: currentTrack?.coverUrl ?: fallbackTracks.firstOrNull()?.coverUrl
        ProfileBackgroundMode.ARTIST_MV -> currentTrack?.coverUrl ?: customMediaUri ?: fallbackTracks.firstOrNull()?.coverUrl
        ProfileBackgroundMode.UPLOAD_PHOTO -> customMediaUri ?: currentTrack?.coverUrl
        ProfileBackgroundMode.UPLOAD_VIDEO -> currentTrack?.coverUrl
        ProfileBackgroundMode.ANIMATED_GRADIENT -> null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top Full-Screen Bar: (<- Batal) | Edit Profil | (Simpan white pill)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0x991C1C1E),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onCancel)
                        .testTag("edit_profile_cancel_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.cancel,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.cancel,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }

                Text(
                    text = strings.editProfileTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Button(
                    onClick = {
                        onSaveFullProfile(
                            displayName.ifBlank { profile.displayName },
                            username.trim().ifBlank { profile.username },
                            bio,
                            moodStatus,
                            externalLink.trim(),
                            avatarUri,
                            selectedTags,
                            bgMode,
                            customMediaUri,
                            bgBlur,
                            bgDim,
                            bgMonochrome
                        )
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_profile_save_button")
                ) {
                    Text(
                        text = strings.save,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Generous scrollable body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Live Preview Header
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.livePreviewLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    EditProfileLivePreviewCard(
                        displayName = displayName.ifBlank { profile.displayName },
                        username = username.ifBlank { profile.username },
                        bio = bio,
                        moodStatus = moodStatus,
                        externalLink = externalLink.trim(),
                        sonicTier = sonicTier,
                        isIndonesian = isIndonesian,
                        avatarUri = avatarUri,
                        moodTags = selectedTags,
                        followersCount = profile.followersCount,
                        followingCount = profile.followingCount,
                        dailyStreak = profile.dailyStreak,
                        bgMode = bgMode,
                        previewCoverUrl = previewCoverUrl,
                        previewVideoFrame = previewVideoFrame,
                        currentTrack = currentTrack,
                        bgBlur = bgBlur,
                        bgDim = bgDim,
                        colorFilter = activeColorFilter
                    )
                }

                // 2. Identity & Mood Customization Form
                LiquidGlassSurface(
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = strings.editProfileSectionIdentity,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )

                        // Circular Avatar Picker Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                                .clickable {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .padding(12.dp)
                                .testTag("edit_profile_avatar_picker"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1F1F23))
                                    .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!avatarUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = avatarUri,
                                        contentDescription = displayName,
                                        contentScale = ContentScale.Crop,
                                        colorFilter = activeColorFilter,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_nocty_brand_icon),
                                        contentDescription = displayName,
                                        contentScale = ContentScale.Crop,
                                        colorFilter = activeColorFilter,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoCamera,
                                        contentDescription = null,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.changePhoto,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                }
                                Text(
                                    text = strings.editProfileCropCircleHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        IosEmojiInputField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = strings.displayNameLabel,
                            maxLines = 1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_profile_name_input")
                        )

                        IosEmojiInputField(
                            value = username,
                            onValueChange = { username = it.replace(" ", "").removePrefix("@").lowercase() },
                            label = strings.usernameLabel,
                            prefix = "@",
                            maxLines = 1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_profile_username_input")
                        )

                        IosEmojiInputField(
                            value = bio,
                            onValueChange = { bio = it },
                            label = strings.bioLabel,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_profile_bio_input")
                        )

                        IosEmojiInputField(
                            value = moodStatus,
                            onValueChange = { moodStatus = it },
                            label = strings.moodStatusLabel,
                            placeholder = strings.moodStatusHint,
                            maxLines = 1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_profile_mood_status_input")
                        )

                        IosEmojiInputField(
                            value = externalLink,
                            onValueChange = { externalLink = it.take(120) },
                            label = if (isIndonesian) "Tautan Eksternal (Instagram / Spotify / Web)" else "External Link (Instagram / Spotify / Web)",
                            placeholder = "https://open.spotify.com/...",
                            maxLines = 1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_profile_external_link_input")
                        )

                        Text(
                            text = strings.moodTagsHint,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableTags.forEach { tag ->
                                val active = tag in selectedTags
                                NoctyGlassChip(
                                    selected = active,
                                    label = "@${tag.trim().removePrefix("@").lowercase().replace(" ", "")}",
                                    onClick = {
                                        selectedTags = when {
                                            active -> selectedTags - tag
                                            selectedTags.size < 4 -> selectedTags + tag
                                            else -> selectedTags
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // 3. 3-Source Profile Background Picker
                LiquidGlassSurface(
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = strings.bgSectionTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NoctyGlassChip(
                                selected = bgPickerTab == 0,
                                label = strings.bgTabSongCover,
                                onClick = { bgPickerTab = 0 },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = if (bgPickerTab == 0) Color.Black else Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            )
                            NoctyGlassChip(
                                selected = bgPickerTab == 1,
                                label = strings.bgTabSystemPresets,
                                onClick = { bgPickerTab = 1 },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (bgPickerTab == 1) Color.Black else Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            )
                            NoctyGlassChip(
                                selected = bgPickerTab == 2,
                                label = strings.bgTabDeviceGallery,
                                onClick = { bgPickerTab = 2 },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.PhotoLibrary,
                                        contentDescription = null,
                                        tint = if (bgPickerTab == 2) Color.Black else Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            )
                        }

                        AnimatedContent(targetState = bgPickerTab, label = "editProfileBgTab") { tab ->
                            when (tab) {
                                0 -> {
                                    // Tab 1: Search Song Cover Art (1000x1000)
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        currentTrack?.coverUrl?.let { activeCover ->
                                            OutlinedButton(
                                                onClick = {
                                                    bgMode = ProfileBackgroundMode.TRACK_COVER
                                                    customMediaUri = activeCover
                                                },
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("edit_profile_sync_current_cover_btn")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.MusicNote,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "${strings.bgSyncCurrentTrackBtn} (${currentTrack.title})",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        OutlinedTextField(
                                            value = coverSearchQuery,
                                            onValueChange = { coverSearchQuery = it },
                                            placeholder = { Text(strings.bgSearchCoverHint) },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.Search, contentDescription = null)
                                            },
                                            trailingIcon = {
                                                if (coverSearchLoading) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(18.dp),
                                                        strokeWidth = 2.dp
                                                    )
                                                }
                                            },
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                            keyboardActions = KeyboardActions(
                                                onSearch = {
                                                    keyboardController?.hide()
                                                    scope.launch {
                                                        coverSearchLoading = true
                                                        coverSearchResults = runCatching {
                                                            onSearchCoverTracks(coverSearchQuery)
                                                        }.getOrDefault(coverSearchResults)
                                                        coverSearchLoading = false
                                                    }
                                                }
                                            ),
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("edit_profile_cover_search_input")
                                        )

                                        val rows = coverSearchResults.filter { !it.coverUrl.isNullOrBlank() }
                                            .distinctBy { it.coverUrl }
                                            .take(9)
                                            .chunked(3)
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            rows.forEach { rowItems ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    rowItems.forEach { track ->
                                                        val isSelected = bgMode == ProfileBackgroundMode.TRACK_COVER &&
                                                            customMediaUri == track.coverUrl
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .aspectRatio(1f)
                                                                .clip(RoundedCornerShape(16.dp))
                                                                .border(
                                                                    width = if (isSelected) 2.5.dp else 1.dp,
                                                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.16f),
                                                                    shape = RoundedCornerShape(16.dp)
                                                                )
                                                                .clickable {
                                                                    bgMode = ProfileBackgroundMode.TRACK_COVER
                                                                    customMediaUri = track.coverUrl
                                                                }
                                                        ) {
                                                            AsyncImage(
                                                                model = track.coverUrl,
                                                                contentDescription = track.title,
                                                                contentScale = ContentScale.Crop,
                                                                colorFilter = activeColorFilter,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                            Box(
                                                                modifier = Modifier
                                                                    .align(Alignment.BottomCenter)
                                                                    .fillMaxWidth()
                                                                    .background(
                                                                        Brush.verticalGradient(
                                                                            listOf(Color.Transparent, Color(0xCC000000))
                                                                        )
                                                                    )
                                                                    .padding(6.dp)
                                                            ) {
                                                                Text(
                                                                    text = track.title,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = Color.White,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                            if (isSelected) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.CheckCircle,
                                                                    contentDescription = null,
                                                                    tint = Color.White,
                                                                    modifier = Modifier
                                                                        .align(Alignment.TopEnd)
                                                                        .padding(6.dp)
                                                                        .size(18.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    repeat(3 - rowItems.size) {
                                                        Spacer(modifier = Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                1 -> {
                                    // Tab 2: Curated System Presets
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        val presets = listOf(
                                            Triple(
                                                ProfileBackgroundMode.TRACK_COVER,
                                                strings.profileBgTrackCover,
                                                Icons.Rounded.MusicNote
                                            ),
                                            Triple(
                                                ProfileBackgroundMode.ARTIST_MV,
                                                strings.profileBgArtistMv,
                                                Icons.Rounded.AutoAwesome
                                            ),
                                            Triple(
                                                ProfileBackgroundMode.ANIMATED_GRADIENT,
                                                strings.profileBgAnimatedGradient,
                                                Icons.Rounded.Gradient
                                            )
                                        )
                                        presets.forEach { (presetMode, title, icon) ->
                                            val selected = bgMode == presetMode
                                            Surface(
                                                shape = RoundedCornerShape(18.dp),
                                                color = if (selected) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f)
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .clickable {
                                                        bgMode = presetMode
                                                        if (presetMode == ProfileBackgroundMode.TRACK_COVER && customMediaUri == null) {
                                                            customMediaUri = currentTrack?.coverUrl
                                                        }
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = null,
                                                        tint = if (selected) Color.White else Color.White.copy(alpha = 0.78f),
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                    Text(
                                                        text = title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = Color.White,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (selected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    // Tab 3: Device Gallery (Photo / Video)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                bgPhotoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("edit_profile_bg_photo_btn")
                                        ) {
                                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.profileBgUploadPhoto, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                bgVideoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                                )
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("edit_profile_bg_video_btn")
                                        ) {
                                            Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.profileBgUploadVideo, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Visual Tuning: Blur Kaca, Kecerahan/Gelap Latar, Monokrom/Berwarna
                LiquidGlassSurface(
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.bgBlurLabel, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text("${(bgBlur * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                        }
                        NoctyGlassSlider(
                            value = bgBlur,
                            onValueChange = { bgBlur = it },
                            valueRange = 0f..1f,
                            activeColor = Color.White
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.bgBrightnessLabel, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text("${((1f - bgDim) * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                        }
                        NoctyGlassSlider(
                            value = bgDim,
                            onValueChange = { bgDim = it },
                            valueRange = 0f..0.85f,
                            activeColor = Color.White
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { bgMonochrome = !bgMonochrome },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (bgMonochrome) strings.bgMonochromeLabel else strings.bgColoredLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
                            }
                            NoctyGlassSwitch(
                                checked = bgMonochrome,
                                onCheckedChange = { bgMonochrome = it }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onSignOut,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, NoctyPalette.ErrorRose.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("edit_profile_sign_out_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = NoctyPalette.ErrorRose,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.signOut, color = NoctyPalette.ErrorRose)
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileLivePreviewCard(
    displayName: String,
    username: String,
    bio: String,
    moodStatus: String,
    externalLink: String,
    sonicTier: SonicTier,
    isIndonesian: Boolean,
    avatarUri: String?,
    moodTags: List<String>,
    followersCount: Int,
    followingCount: Int,
    dailyStreak: Int,
    bgMode: ProfileBackgroundMode,
    previewCoverUrl: String?,
    previewVideoFrame: Bitmap?,
    currentTrack: Track?,
    bgBlur: Float,
    bgDim: Float,
    colorFilter: ColorFilter?
) {
    val strings = LocalNoctyStrings.current
    val shape = RoundedCornerShape(28.dp)
    val blurDp = (bgBlur * 32f).dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF0A0A0D))
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
    ) {
        // Backdrop preview layer
        Box(modifier = Modifier.matchParentSize()) {
            when (bgMode) {
                ProfileBackgroundMode.ANIMATED_GRADIENT -> {
                    val primary = currentTrack?.accentColor ?: NoctyPalette.AuroraViolet
                    val secondary = currentTrack?.secondaryColor ?: Color(0xFF3A3A3C)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        primary.copy(alpha = 0.58f),
                                        secondary.copy(alpha = 0.42f),
                                        Color(0xFF0A0A0D)
                                    )
                                )
                            )
                    )
                }
                ProfileBackgroundMode.UPLOAD_VIDEO -> {
                    val bmp = previewVideoFrame
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = colorFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(blurDp)
                        )
                    } else if (!previewCoverUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = previewCoverUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = colorFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(blurDp)
                        )
                    }
                }
                else -> {
                    if (!previewCoverUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = previewCoverUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = colorFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(blurDp)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_nocty_brand_icon),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = colorFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(blurDp)
                        )
                    }
                }
            }

            // Dim / Scrim overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = bgDim.coerceIn(0f, 0.85f)))
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.75f to Color(0xCC000000),
                            1.0f to Color.Black
                        )
                    )
            )
        }

        // Foreground preview content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .shadow(10.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color(0xFF1C1C1E))
                        .border(2.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (!avatarUri.isNullOrBlank()) {
                        AsyncImage(
                            model = avatarUri,
                            contentDescription = displayName,
                            contentScale = ContentScale.Crop,
                            colorFilter = colorFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_nocty_brand_icon),
                            contentDescription = displayName,
                            contentScale = ContentScale.Crop,
                            colorFilter = colorFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    IosEmojiText(
                        text = displayName.replace("\n", " "),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "@${username.trim().removePrefix("@")}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = CircleShape,
                            color = sonicTier.accentColor.copy(alpha = 0.22f),
                            border = BorderStroke(0.8.dp, sonicTier.accentColor.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = sonicTier.accentColor,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = if (isIndonesian) sonicTier.titleId else sonicTier.titleEn,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = TextUnit(10f, TextUnitType.Sp),
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                    }
                    if (moodStatus.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            IosEmojiText(
                                text = moodStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (bio.isNotBlank()) {
                IosEmojiText(
                    text = bio,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (externalLink.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = Color(0xFF8BE2FF),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = externalLink.removePrefix("https://").removePrefix("http://"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF8BE2FF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$followersCount ${strings.followersLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.80f)
                )
                Text(
                    text = "$followingCount ${strings.followingLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.80f)
                )
                Text(
                    text = "${dailyStreak}d ${strings.streakLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.80f)
                )
            }

            if (moodTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    moodTags.take(4).forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "@${tag.trim().removePrefix("@").lowercase().replace(" ", "")}",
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
