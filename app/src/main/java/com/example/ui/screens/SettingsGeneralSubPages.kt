package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AllInclusive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Gradient
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AudioQuality
import com.example.data.model.ConnectedMusicService
import com.example.data.model.NoctySettingsState
import com.example.data.model.ProfileBackgroundMode
import com.example.data.model.RadioDjVoiceStyle
import com.example.data.model.ServiceConnectionState
import com.example.data.model.TransitionMode
import com.example.data.model.UserProfile
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.system.NoctyAppIconCatalog
import com.example.ui.components.IosInsetGroupedContainer
import com.example.ui.components.IosInsetGroupedNavRow
import com.example.ui.components.IosInsetGroupedToggleRow
import com.example.ui.components.IosSectionHeader
import com.example.ui.components.NoctyGlassChip
import com.example.ui.components.NoctyGlassSlider
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import com.example.ui.theme.NoctyThemeMode
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun AccountAndServicesSubPage(
    profile: UserProfile,
    spotifyConnection: ServiceConnectionState,
    ytMusicConnection: ServiceConnectionState,
    onOpenEditProfile: () -> Unit,
    onConnectServiceClick: (ConnectedMusicService) -> Unit,
    onManageServiceClick: (ConnectedMusicService) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            IosSectionHeader(if (isIndo) "Profil NOCTY" else "NOCTY Profile")
            IosInsetGroupedContainer {
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.AccountCircle,
                    title = profile.displayName.replace("\n", " "),
                    valueText = "@${profile.username}",
                    onClick = onOpenEditProfile,
                    showDivider = true,
                    testTag = "settings_account_profile_row"
                )
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.Edit,
                    title = strings.editProfile,
                    valueText = if (profile.isGuest) strings.guestModeBadge else strings.syncedAccountBadge,
                    onClick = onOpenEditProfile,
                    showDivider = false,
                    testTag = "settings_edit_profile_button"
                )
            }
        }

        item {
            IosSectionHeader(if (isIndo) "Koneksi Layanan Musik (AES-256)" else "Music Services (AES-256)")
            ServiceConnectionPairCards(
                spotifyConnection = spotifyConnection,
                ytMusicConnection = ytMusicConnection,
                onRequestLogin = onConnectServiceClick,
                onManageService = onManageServiceClick
            )
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            IosInsetGroupedContainer {
                IosInsetGroupedNavRow(
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    title = strings.signOut,
                    accentTint = NoctyPalette.ErrorRose,
                    titleTint = NoctyPalette.ErrorRose,
                    showChevron = false,
                    showDivider = false,
                    onClick = onSignOut,
                    testTag = "settings_sign_out_button"
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
internal fun PrivacySubPage(
    settings: NoctySettingsState,
    onUpdateSettings: ((NoctySettingsState) -> NoctySettingsState) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            IosSectionHeader(if (isIndo) "Privasi & Status Dengar" else "Privacy & Listening Status")
            IosInsetGroupedContainer {
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.Visibility,
                    title = strings.settingsShowNowPlaying,
                    checked = settings.showNowPlayingToFriends,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(showNowPlayingToFriends = checked) }
                    },
                    showDivider = true,
                    testTag = "privacy_now_playing_toggle"
                )
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.Public,
                    title = strings.settingsPublicTwinDefault,
                    checked = settings.defaultTwinRoomPublic,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(defaultTwinRoomPublic = checked) }
                    },
                    showDivider = true,
                    testTag = "privacy_twin_public_toggle"
                )
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = if (isIndo) "Mode Nocty Snitch (Cepuin Selera di DM/Twin)" else "Nocty Snitch Mode (DM/Twin Callouts)",
                    checked = settings.snitchModeEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(snitchModeEnabled = checked) }
                    },
                    showDivider = true,
                    testTag = "privacy_snitch_mode_toggle"
                )
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.AccountCircle,
                    title = if (isIndo) "Profil Sosial Publik (Bisa Dicari via @Username)" else "Public Social Profile (Searchable)",
                    checked = settings.isSocialProfilePublic,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(isSocialProfilePublic = checked) }
                    },
                    showDivider = false,
                    testTag = "privacy_social_public_toggle"
                )
            }
        }
    }
}

@Composable
internal fun LanguageSubPage(
    settings: NoctySettingsState,
    onSetLanguage: (NoctyLanguage) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            IosSectionHeader(if (isIndo) "Pilih Bahasa Aplikasi" else "Select App Language")
            IosInsetGroupedContainer {
                NoctyLanguage.entries.forEachIndexed { index, lang ->
                    val selected = settings.language == lang
                    IosInsetGroupedNavRow(
                        icon = if (selected) Icons.Outlined.Check else Icons.Outlined.Language,
                        title = lang.label,
                        valueText = if (selected) (if (isIndo) "Aktif" else "Active") else null,
                        accentTint = if (selected) Color(0xFF34C759) else null,
                        showChevron = false,
                        showDivider = index != NoctyLanguage.entries.lastIndex,
                        onClick = { onSetLanguage(lang) },
                        testTag = "settings_language_${lang.code}"
                    )
                }
            }
        }
    }
}

@Composable
internal fun TransitionModeSubPage(
    settings: NoctySettingsState,
    onOpenDsp: () -> Unit,
    onOpenStudio: () -> Unit,
    onUpdateSettings: ((NoctySettingsState) -> NoctySettingsState) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val isIndo = strings.language == NoctyLanguage.INDONESIAN

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            IosSectionHeader(if (isIndo) "Mesin DJ Dual-Deck" else "Dual-Deck DJ Transition Engine")
            IosInsetGroupedContainer {
                TransitionMode.entries.forEachIndexed { idx, mode ->
                    val selected = settings.transitionMode == mode
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onUpdateSettings {
                                    it.copy(
                                        transitionMode = mode,
                                        gaplessPlayback = mode != TransitionMode.OFF
                                    )
                                }
                            }
                            .testTag("settings_transition_mode_${mode.code}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Outlined.Check else Icons.Outlined.GraphicEq,
                                contentDescription = null,
                                tint = if (selected) Color(0xFF34C759) else colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isIndo) mode.labelId else mode.labelEn,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 15.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isIndo) mode.descId else mode.descEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        if (idx != TransitionMode.entries.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = colors.glassBorderMid.copy(alpha = 0.50f),
                                modifier = Modifier.padding(start = 52.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            IosSectionHeader(if (isIndo) "Durasi Crossfade & Dinamika" else "Crossfade Duration & Dynamics")
            IosInsetGroupedContainer {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.settingsCrossfade,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${settings.crossfadeSeconds.coerceIn(1, 12)}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF34C759)
                        )
                    }
                    NoctyGlassSlider(
                        value = settings.crossfadeSeconds.coerceIn(1, 12).toFloat(),
                        onValueChange = { value ->
                            onUpdateSettings { it.copy(crossfadeSeconds = value.roundToInt().coerceIn(1, 12)) }
                        },
                        valueRange = 1f..12f,
                        activeColor = Color(0xFF34C759)
                    )
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = colors.glassBorderMid.copy(alpha = 0.50f),
                    modifier = Modifier.padding(start = 52.dp)
                )
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.VolumeUp,
                    title = strings.settingsNormalization,
                    checked = settings.volumeNormalization,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(volumeNormalization = checked) }
                    },
                    showDivider = true
                )
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.Speed,
                    title = strings.pitchLockLabel,
                    checked = settings.defaultPitchLock,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(defaultPitchLock = checked) }
                    },
                    showDivider = false
                )
            }
        }

        item {
            IosSectionHeader(if (isIndo) "Saat Aplikasi Ditutup dari Recent Apps" else "When Swiped from Recent Apps")
            IosInsetGroupedContainer {
                val keepPlaying = !settings.stopMusicOnSwipeClose
                IosInsetGroupedNavRow(
                    icon = if (keepPlaying) Icons.Outlined.Check else Icons.Outlined.MusicNote,
                    title = if (isIndo) "Lanjut Putar di Latar Belakang" else "Keep Playing in Background",
                    valueText = if (keepPlaying) (if (isIndo) "Aktif" else "Active") else null,
                    accentTint = if (keepPlaying) Color(0xFF34C759) else null,
                    showChevron = false,
                    showDivider = true,
                    onClick = { onUpdateSettings { it.copy(stopMusicOnSwipeClose = false) } },
                    testTag = "settings_swipe_keep_playing"
                )
                IosInsetGroupedNavRow(
                    icon = if (!keepPlaying) Icons.Outlined.Check else Icons.Outlined.MusicNote,
                    title = if (isIndo) "Hentikan Musik Saat Ditutup" else "Stop Music on Swipe Close",
                    valueText = if (!keepPlaying) (if (isIndo) "Aktif" else "Active") else null,
                    accentTint = if (!keepPlaying) Color(0xFF34C759) else null,
                    showChevron = false,
                    showDivider = false,
                    onClick = { onUpdateSettings { it.copy(stopMusicOnSwipeClose = true) } },
                    testTag = "settings_swipe_stop_music"
                )
            }
        }

        item {
            IosSectionHeader(if (isIndo) "NOCTY AI Radio DJ (Penyiar Pribadi)" else "NOCTY AI Radio DJ (Personal Host)")
            IosInsetGroupedContainer {
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.Radio,
                    title = if (isIndo) "Aktifkan AI Radio DJ Otomatis" else "Enable Automatic AI Radio DJ",
                    checked = settings.aiRadioDjEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(aiRadioDjEnabled = checked) }
                    },
                    showDivider = true,
                    testTag = "settings_ai_radio_dj_toggle"
                )
                RadioDjVoiceStyle.entries.forEachIndexed { idx, style ->
                    val selected = settings.aiRadioDjVoiceStyle == style
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onUpdateSettings { it.copy(aiRadioDjVoiceStyle = style) }
                            }
                            .testTag("settings_radio_dj_voice_${style.code}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Outlined.Check else Icons.Outlined.RecordVoiceOver,
                                contentDescription = null,
                                tint = if (selected) Color(0xFF34C759) else colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isIndo) style.labelId else style.labelEn,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 15.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isIndo) style.descId else style.descEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        if (idx != RadioDjVoiceStyle.entries.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = colors.glassBorderMid.copy(alpha = 0.50f),
                                modifier = Modifier.padding(start = 52.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            IosSectionHeader(if (isIndo) "Pintasan Pemrosesan Suara" else "Sound Processing")
            IosInsetGroupedContainer {
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.Equalizer,
                    title = strings.dspControlTitle,
                    valueText = "EQ",
                    onClick = onOpenDsp,
                    showDivider = true,
                    testTag = "settings_open_dsp_button"
                )
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = strings.studioTitle,
                    onClick = onOpenStudio,
                    showDivider = false,
                    testTag = "settings_open_studio_button"
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
internal fun QualitySubPage(
    settings: NoctySettingsState,
    onSetAudioQuality: (AudioQuality) -> Unit,
    onUpdateSettings: ((NoctySettingsState) -> NoctySettingsState) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            IosSectionHeader(strings.audioQualityTitle)
            IosInsetGroupedContainer {
                AudioQuality.entries.forEachIndexed { idx, q ->
                    val selected = settings.audioQuality == q
                    IosInsetGroupedNavRow(
                        icon = if (selected) Icons.Outlined.Check else Icons.Outlined.HighQuality,
                        title = if (isIndo) q.labelId else q.labelEn,
                        valueText = if (selected) (if (isIndo) "Aktif" else "Active") else null,
                        accentTint = if (selected) Color(0xFF34C759) else null,
                        showChevron = false,
                        showDivider = idx != AudioQuality.entries.lastIndex,
                        onClick = { onSetAudioQuality(q) },
                        testTag = "settings_quality_${q.code}"
                    )
                }
            }
        }
        item {
            IosSectionHeader(if (isIndo) "Pemakaian Data & Transisi" else "Data & Transition")
            IosInsetGroupedContainer {
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.DataUsage,
                    title = strings.settingsDataSaver,
                    checked = settings.dataSaverEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(dataSaverEnabled = checked) }
                    },
                    showDivider = true
                )
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.AllInclusive,
                    title = strings.settingsGapless,
                    checked = settings.gaplessPlayback,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(gaplessPlayback = checked) }
                    },
                    showDivider = false
                )
            }
        }
    }
}

@Composable
internal fun AppIconsSubPage(
    settings: NoctySettingsState,
    onSelectAppIcon: (String) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val isIndo = strings.language == NoctyLanguage.INDONESIAN

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            IosSectionHeader(if (isIndo) "20 Ikon Aplikasi Gaya iOS 26" else "20 iOS 26 App Icons")
            IosInsetGroupedContainer {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isIndo) {
                            "Pilih gaya ikon NOCTY untuk layar utama HP. Sistem launcher akan menyesuaikan otomatis."
                        } else {
                            "Choose your NOCTY home screen icon style. Your launcher updates automatically."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    NoctyAppIconCatalog.options.chunked(4).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { option ->
                                val selected = settings.activeAppIconKey == option.key
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectAppIcon(option.key) }
                                        .padding(vertical = 4.dp)
                                        .testTag("app_icon_${option.key}")
                                ) {
                                    Image(
                                        painter = painterResource(id = option.previewDrawable),
                                        contentDescription = option.labelEn,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(
                                                width = if (selected) 2.2.dp else 0.8.dp,
                                                color = if (selected) Color(0xFF34C759) else colors.glassBorderMid,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                    )
                                    Text(
                                        text = if (isIndo) option.labelId else option.labelEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) colors.textPrimary else colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppearanceBlurSubPage(
    settings: NoctySettingsState,
    onSetThemeMode: (NoctyThemeMode) -> Unit,
    onUpdateSettings: ((NoctySettingsState) -> NoctySettingsState) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onUpdateSettings {
                it.copy(
                    profileBackgroundMode = ProfileBackgroundMode.UPLOAD_PHOTO,
                    profileCustomMediaUri = uri.toString()
                )
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onUpdateSettings {
                it.copy(
                    profileBackgroundMode = ProfileBackgroundMode.UPLOAD_VIDEO,
                    profileCustomMediaUri = uri.toString()
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            IosSectionHeader(strings.themeModeLabel)
            IosInsetGroupedContainer {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            NoctyThemeMode.SYSTEM to strings.themeSystem,
                            NoctyThemeMode.DARK to strings.themeDark,
                            NoctyThemeMode.LIGHT to strings.themeLight
                        ).forEach { (mode, label) ->
                            NoctyGlassChip(
                                selected = settings.themeMode == mode,
                                label = label,
                                onClick = { onSetThemeMode(mode) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.settingsGlassIntensity, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Text("${(settings.glassIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = Color(0xFF34C759))
                    }
                    NoctyGlassSlider(
                        value = settings.glassIntensity,
                        onValueChange = { value ->
                            onUpdateSettings { it.copy(glassIntensity = value) }
                        },
                        valueRange = 0.4f..1.5f,
                        activeColor = Color(0xFF34C759)
                    )

                    Text(
                        text = if (isIndo) "Kalibrator FPS & Kaca Cair" else "FPS & Liquid Glass Calibrator",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple(1.35f, "Ultra Liquid", "Ultra Liquid"),
                            Triple(1.0f, "Balanced 60 FPS", "Balanced 60 FPS"),
                            Triple(0.45f, "Hemat Baterai", "Battery Saver")
                        ).forEach { (presetIntensity, labelId, labelEn) ->
                            val active = abs(settings.glassIntensity - presetIntensity) < 0.08f
                            NoctyGlassChip(
                                selected = active,
                                label = if (isIndo) labelId else labelEn,
                                onClick = { onUpdateSettings { it.copy(glassIntensity = presetIntensity) } },
                                modifier = Modifier.testTag("glass_calibrator_$presetIntensity")
                            )
                        }
                    }
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = colors.glassBorderMid.copy(alpha = 0.50f),
                    modifier = Modifier.padding(start = 52.dp)
                )
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.Vibration,
                    title = strings.settingsHapticFeedback,
                    checked = settings.hapticFeedbackEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(hapticFeedbackEnabled = checked) }
                    },
                    showDivider = false
                )
            }
        }

        item {
            IosSectionHeader(strings.settingsProfileBackgroundTitle)
            IosInsetGroupedContainer {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val bgOptions = listOf(
                        Triple(ProfileBackgroundMode.TRACK_COVER, strings.profileBgTrackCover, Icons.Outlined.MusicNote),
                        Triple(ProfileBackgroundMode.ARTIST_MV, strings.profileBgArtistMv, Icons.Outlined.AutoAwesome),
                        Triple(ProfileBackgroundMode.UPLOAD_PHOTO, strings.profileBgUploadPhoto, Icons.Outlined.PhotoLibrary),
                        Triple(ProfileBackgroundMode.UPLOAD_VIDEO, strings.profileBgUploadVideo, Icons.Outlined.Videocam),
                        Triple(ProfileBackgroundMode.ANIMATED_GRADIENT, strings.profileBgAnimatedGradient, Icons.Outlined.Gradient)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        bgOptions.forEach { (mode, label, icon) ->
                            val selected = settings.profileBackgroundMode == mode
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) colors.textPrimary.copy(alpha = 0.16f) else colors.pillBackground,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) Color(0xFF34C759).copy(alpha = 0.70f) else colors.glassBorderMid
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        when (mode) {
                                            ProfileBackgroundMode.UPLOAD_PHOTO -> photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                            ProfileBackgroundMode.UPLOAD_VIDEO -> videoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                            )
                                            else -> onUpdateSettings { it.copy(profileBackgroundMode = mode) }
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) colors.textPrimary else colors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) colors.textPrimary else colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
