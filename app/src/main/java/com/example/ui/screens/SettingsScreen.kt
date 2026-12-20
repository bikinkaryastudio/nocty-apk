package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AllInclusive
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PhonelinkLock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.data.local.DownloadEntity
import com.example.data.local.LocalAudioScanner
import com.example.data.model.AudioQuality
import com.example.data.model.ConnectedMusicService
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Speed
import com.example.data.model.NoctySettingsState
import com.example.data.model.PerformancePresetMode
import com.example.data.model.ServiceConnectionState
import com.example.data.model.SettingsCategory
import com.example.data.model.Track
import com.example.data.model.UserProfile
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.system.AppUpdateInfo
import com.example.system.DeviceIslandInfo
import com.example.system.NoctyPermissionStatus
import com.example.system.PermissionCheckerHelper
import com.example.ui.components.AtmosphericMeshGlow
import com.example.ui.components.IosCenteredTopBar
import com.example.ui.components.IosInsetGroupedContainer
import com.example.ui.components.IosInsetGroupedNavRow
import com.example.ui.components.IosInsetGroupedToggleRow
import com.example.ui.components.IosSectionHeader
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalBackgroundHazeState
import com.example.ui.components.NoctyRadioSettingsCard
import com.example.ui.components.NoctyWaveLogo
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import com.example.ui.theme.NoctyThemeMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlin.math.abs
import kotlin.math.roundToInt

private fun readPermissionSnapshot(context: Context): NoctyPermissionStatus =
    PermissionCheckerHelper.checkAll(context)

@Composable
fun SettingsScreen(
    profile: UserProfile,
    settings: NoctySettingsState,
    currentTrack: Track?,
    cacheSizeMb: Double,
    deviceIslandInfo: DeviceIslandInfo,
    appUpdateChecking: Boolean,
    appUpdateInfo: AppUpdateInfo?,
    dominantGlow: Color,
    secondaryGlow: Color,
    spotifyConnection: ServiceConnectionState = ServiceConnectionState(ConnectedMusicService.SPOTIFY),
    ytMusicConnection: ServiceConnectionState = ServiceConnectionState(ConnectedMusicService.YOUTUBE_MUSIC),
    onConnectServiceClick: (ConnectedMusicService) -> Unit = {},
    onManageServiceClick: (ConnectedMusicService) -> Unit = {},
    onUpdateSettings: ((NoctySettingsState) -> NoctySettingsState) -> Unit,
    onApplyPerformancePreset: (PerformancePresetMode) -> Unit = {},
    onSaveBenchmarkResult: (Int, PerformancePresetMode) -> Unit = { _, _ -> },
    onTestNotificationMorph: () -> Unit,
    onCheckForAppUpdates: () -> Unit,
    onSetLanguage: (NoctyLanguage) -> Unit,
    onSetThemeMode: (NoctyThemeMode) -> Unit,
    onSetAudioQuality: (AudioQuality) -> Unit,
    onOpenDsp: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onScanLocalAudio: () -> Unit = {},
    onImportLocalAudio: (List<Uri>) -> Unit,
    onSelectAppIcon: (String) -> Unit = {},
    downloadsState: Map<String, DownloadEntity> = emptyMap(),
    onPlayOfflineTrack: (Track) -> Unit = {},
    onToggleDownloadPinned: (String) -> Unit = {},
    onDeleteDownload: (String) -> Unit = {},
    onClearCache: () -> Unit,
    onSignOut: () -> Unit,
    onClose: () -> Unit,
    initialCategory: SettingsCategory? = null,
    categoryNavTick: Int = 0,
    isTestingRadioVoice: Boolean = false,
    onTestRadioDjVoice: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var activeCategory by remember { mutableStateOf(initialCategory) }
    var showPermissionGuide by remember { mutableStateOf(false) }

    LaunchedEffect(initialCategory, categoryNavTick) {
        if (initialCategory != null) {
            showPermissionGuide = false
            activeCategory = initialCategory
        }
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var permRefreshTick by remember { mutableIntStateOf(0) }
    val permSnapshot = remember(permRefreshTick, context) { readPermissionSnapshot(context) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler {
        when {
            showPermissionGuide -> showPermissionGuide = false
            activeCategory == SettingsCategory.OPEN_SOURCE_LICENSES ->
                activeCategory = SettingsCategory.STORAGE_UPDATES
            activeCategory != null -> activeCategory = null
            else -> onClose()
        }
    }

    val strings = LocalNoctyStrings.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val bgHaze = remember { HazeState() }

    val headerTitle = when {
        showPermissionGuide -> strings.settingsPermissionCenterTitle
        activeCategory == null -> strings.settingsTitle
        activeCategory == SettingsCategory.ACCOUNT -> if (isIndo) "Akun & Koneksi" else "Account & Services"
        activeCategory == SettingsCategory.PRIVACY -> if (isIndo) "Privasi & Status Dengar" else "Privacy & Listening"
        activeCategory == SettingsCategory.LANGUAGE -> if (isIndo) "Bahasa" else "Language"
        activeCategory == SettingsCategory.TRANSITION_MODE || activeCategory == SettingsCategory.AUDIO_DSP ->
            if (isIndo) "Mode Transisi" else "Transition Mode"
        activeCategory == SettingsCategory.QUALITY -> if (isIndo) "Kualitas Streaming" else "Streaming Quality"
        activeCategory == SettingsCategory.APP_ICONS -> if (isIndo) "Ikon Aplikasi" else "App Icons"
        activeCategory == SettingsCategory.APPEARANCE -> if (isIndo) "Kalibrasi Blur & FPS" else "Blur & FPS"
        activeCategory == SettingsCategory.PERFORMANCE -> if (isIndo) "Performa & Kaca Cair" else "Performance & Glass"
        activeCategory == SettingsCategory.DYNAMIC_ISLAND_LOCK -> strings.settingsSectionIslandLock
        activeCategory == SettingsCategory.CHANGELOG -> if (isIndo) "Catatan Pembaruan" else "Release Notes"
        activeCategory == SettingsCategory.OPEN_SOURCE_LICENSES ->
            if (isIndo) "Lisensi Sumber Terbuka" else "Open-Source Licenses"
        else -> strings.settingsSectionStorageUpdates
    }

    Box(modifier = modifier.fillMaxSize()) {
        AtmosphericMeshGlow(
            primaryGlow = dominantGlow,
            secondaryGlow = secondaryGlow,
            modifier = Modifier.hazeSource(bgHaze)
        )

        CompositionLocalProvider(LocalBackgroundHazeState provides bgHaze) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .widthIn(max = 600.dp)
                    .align(Alignment.TopCenter)
            ) {
                IosCenteredTopBar(
                    title = headerTitle,
                    backTag = "settings_back_button",
                    onBack = {
                        when {
                            showPermissionGuide -> showPermissionGuide = false
                            activeCategory == SettingsCategory.OPEN_SOURCE_LICENSES ->
                                activeCategory = SettingsCategory.STORAGE_UPDATES
                            activeCategory != null -> activeCategory = null
                            else -> onClose()
                        }
                    }
                )

                AnimatedContent(
                    targetState = if (showPermissionGuide) "PERM_GUIDE" else (activeCategory?.name ?: "HOME"),
                    transitionSpec = {
                        if (targetState != "HOME") {
                            (slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(180))) togetherWith
                                (slideOutHorizontally(tween(180)) { -it / 4 } + fadeOut(tween(160)))
                        } else {
                            (slideInHorizontally(tween(220)) { -it / 3 } + fadeIn(tween(180))) togetherWith
                                (slideOutHorizontally(tween(180)) { it / 4 } + fadeOut(tween(160)))
                        }
                    },
                    label = "settingsDrillDown"
                ) { destination ->
                    when (destination) {
                        "PERM_GUIDE" -> PermissionCenterSubPage(
                            permSnapshot = permSnapshot,
                            onRefreshPermissions = { permRefreshTick++ },
                            onScanLocalAudio = onScanLocalAudio
                        )

                        "HOME" -> SettingsIosInsetHomeList(
                            profile = profile,
                            settings = settings,
                            cacheSizeMb = cacheSizeMb,
                            permSnapshot = permSnapshot,
                            appUpdateInfo = appUpdateInfo,
                            spotifyConnection = spotifyConnection,
                            ytMusicConnection = ytMusicConnection,
                            onOpenPermissionCenter = { showPermissionGuide = true },
                            onSelectCategory = { activeCategory = it },
                            onOpenDsp = onOpenDsp,
                            onScanLocalAudio = onScanLocalAudio,
                            onUpdateSettings = onUpdateSettings,
                            isTestingRadioVoice = isTestingRadioVoice,
                            onTestRadioDjVoice = onTestRadioDjVoice,
                            onRefreshPermissions = { permRefreshTick++ }
                        )

                        SettingsCategory.ACCOUNT.name -> AccountAndServicesSubPage(
                            profile = profile,
                            spotifyConnection = spotifyConnection,
                            ytMusicConnection = ytMusicConnection,
                            onOpenEditProfile = onOpenEditProfile,
                            onConnectServiceClick = onConnectServiceClick,
                            onManageServiceClick = onManageServiceClick,
                            onSignOut = onSignOut
                        )

                        SettingsCategory.PRIVACY.name -> PrivacySubPage(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings
                        )

                        SettingsCategory.LANGUAGE.name -> LanguageSubPage(
                            settings = settings,
                            onSetLanguage = onSetLanguage
                        )

                        SettingsCategory.TRANSITION_MODE.name,
                        SettingsCategory.AUDIO_DSP.name -> TransitionModeSubPage(
                            settings = settings,
                            onOpenDsp = onOpenDsp,
                            onOpenStudio = onOpenStudio,
                            onUpdateSettings = onUpdateSettings,
                            isTestingRadioVoice = isTestingRadioVoice,
                            onTestRadioDjVoice = onTestRadioDjVoice
                        )

                        SettingsCategory.QUALITY.name -> QualitySubPage(
                            settings = settings,
                            onSetAudioQuality = onSetAudioQuality,
                            onUpdateSettings = onUpdateSettings
                        )

                        SettingsCategory.APP_ICONS.name -> AppIconsSubPage(
                            settings = settings,
                            onSelectAppIcon = onSelectAppIcon
                        )

                        SettingsCategory.APPEARANCE.name -> AppearanceBlurSubPage(
                            settings = settings,
                            onSetThemeMode = onSetThemeMode,
                            onUpdateSettings = onUpdateSettings
                        )

                        SettingsCategory.PERFORMANCE.name -> SettingsPerformanceSubPage(
                            settings = settings,
                            onApplyPreset = onApplyPerformancePreset,
                            onSaveBenchmarkResult = onSaveBenchmarkResult,
                            onUpdateSettings = onUpdateSettings
                        )

                        SettingsCategory.CHANGELOG.name -> SettingsChangelogSubPage()

                        SettingsCategory.DYNAMIC_ISLAND_LOCK.name -> DynamicIslandLockSubPage(
                            settings = settings,
                            currentTrack = currentTrack,
                            deviceIslandInfo = deviceIslandInfo,
                            permSnapshot = permSnapshot,
                            onRefreshPermissions = { permRefreshTick++ },
                            onTestNotificationMorph = onTestNotificationMorph,
                            onUpdateSettings = onUpdateSettings
                        )

                        SettingsCategory.OPEN_SOURCE_LICENSES.name -> OpenSourceLicensesSubPage()

                        else -> StorageAndUpdatesSubPage(
                            settings = settings,
                            downloadsState = downloadsState,
                            cacheSizeMb = cacheSizeMb,
                            deviceIslandInfo = deviceIslandInfo,
                            appUpdateChecking = appUpdateChecking,
                            appUpdateInfo = appUpdateInfo,
                            onUpdateSettings = onUpdateSettings,
                            onPlayOfflineTrack = onPlayOfflineTrack,
                            onToggleDownloadPinned = onToggleDownloadPinned,
                            onDeleteDownload = onDeleteDownload,
                            onScanLocalAudio = onScanLocalAudio,
                            onImportLocalAudio = onImportLocalAudio,
                            onClearCache = onClearCache,
                            onCheckForAppUpdates = onCheckForAppUpdates,
                            onOpenLicenses = { activeCategory = SettingsCategory.OPEN_SOURCE_LICENSES }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsIosInsetHomeList(
    profile: UserProfile,
    settings: NoctySettingsState,
    cacheSizeMb: Double,
    permSnapshot: NoctyPermissionStatus,
    appUpdateInfo: AppUpdateInfo?,
    spotifyConnection: ServiceConnectionState,
    ytMusicConnection: ServiceConnectionState,
    onOpenPermissionCenter: () -> Unit,
    onSelectCategory: (SettingsCategory) -> Unit,
    onOpenDsp: () -> Unit,
    onScanLocalAudio: () -> Unit,
    onUpdateSettings: ((NoctySettingsState) -> NoctySettingsState) -> Unit,
    isTestingRadioVoice: Boolean = false,
    onTestRadioDjVoice: (() -> Unit)? = null,
    onRefreshPermissions: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN

    val readAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onScanLocalAudio()
        onRefreshPermissions()
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val connectedServicesCount = listOf(spotifyConnection.isConnected, ytMusicConnection.isConnected).count { it }
    val blurLabel = when {
        settings.glassIntensity >= 1.2f -> "Ultra Liquid"
        settings.glassIntensity <= 0.6f -> if (isIndo) "Hemat Baterai" else "Battery Saver"
        else -> "Balanced 60 FPS"
    }
    val formattedCache = if (cacheSizeMb < 1.0) {
        "${(cacheSizeMb * 1024.0).roundToInt()} KB"
    } else {
        "%.1f MB".format(cacheSizeMb)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Compact Status Card
        item {
            LiquidGlassSurface(
                shape = RoundedCornerShape(20.dp),
                elevated = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenPermissionCenter)
                    .testTag("settings_header_status_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NoctyWaveLogo(size = 42.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NOCTY Audio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} • Liquid Glass",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (permSnapshot.coreGrantedCount == 3) {
                            Color(0xFF34C759).copy(alpha = 0.20f)
                        } else {
                            NoctyPalette.WarmAmberGlow.copy(alpha = 0.20f)
                        },
                        border = BorderStroke(
                            0.9.dp,
                            if (permSnapshot.coreGrantedCount == 3) {
                                Color(0xFF34C759).copy(alpha = 0.55f)
                            } else {
                                NoctyPalette.WarmAmberGlow.copy(alpha = 0.55f)
                            }
                        ),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenPermissionCenter)
                            .testTag("settings_open_perm_center_btn")
                    ) {
                        Text(
                            text = "${permSnapshot.coreGrantedCount}/3 ${strings.settingsPermissionsActiveSuffix}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (permSnapshot.coreGrantedCount == 3) Color(0xFF34C759) else NoctyPalette.WarmAmberGlow,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // 1. Umum & Akun
        item {
            IosSectionHeader(if (isIndo) "Umum & Akun" else "General & Account")
            IosInsetGroupedContainer {
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.AccountCircle,
                    title = if (isIndo) "Akun & Koneksi Layanan" else "Account & Services",
                    valueText = if (connectedServicesCount > 0) "$connectedServicesCount aktif" else "@${profile.username}",
                    onClick = { onSelectCategory(SettingsCategory.ACCOUNT) },
                    showDivider = true,
                    testTag = "settings_row_account"
                )
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.Lock,
                    title = if (isIndo) "Privasi & Status Dengar" else "Privacy & Listening Status",
                    onClick = { onSelectCategory(SettingsCategory.PRIVACY) },
                    showDivider = true,
                    testTag = "settings_row_privacy"
                )
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.Language,
                    title = if (isIndo) "Bahasa" else "Language",
                    valueText = settings.language.label,
                    onClick = { onSelectCategory(SettingsCategory.LANGUAGE) },
                    showDivider = false,
                    testTag = "settings_row_language"
                )
            }
        }

        // 2. Audio & Pemutaran
        item {
            IosSectionHeader(if (isIndo) "Audio & Pemutaran" else "Audio & Playback")
            IosInsetGroupedContainer {
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.GraphicEq,
                    title = if (isIndo) "Mode Transisi" else "Transition Mode",
                    valueText = if (isIndo) settings.transitionMode.shortValueId else settings.transitionMode.shortValueEn,
                    onClick = { onSelectCategory(SettingsCategory.TRANSITION_MODE) },
                    showDivider = true,
                    testTag = "settings_row_transition"
                )
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.Equalizer,
                    title = if (isIndo) "Equalizer 5-Band" else "5-Band Equalizer",
                    onClick = onOpenDsp,
                    showDivider = true,
                    testTag = "settings_row_equalizer"
                )
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.HighQuality,
                    title = if (isIndo) "Kualitas Streaming" else "Streaming Quality",
                    valueText = when (settings.audioQuality) {
                        AudioQuality.LOSSLESS -> "Lossless"
                        AudioQuality.HIGH -> if (isIndo) "Tinggi" else "High"
                        AudioQuality.STANDARD -> if (isIndo) "Standar" else "Standard"
                    },
                    onClick = { onSelectCategory(SettingsCategory.QUALITY) },
                    showDivider = true,
                    testTag = "settings_row_quality"
                )
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.AllInclusive,
                    title = "Gapless Playback",
                    checked = settings.gaplessPlayback,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(gaplessPlayback = checked) }
                    },
                    showDivider = true,
                    testTag = "settings_toggle_gapless"
                )
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.Smartphone,
                    title = if (isIndo) "Saat Ditutup dari Recent Apps" else "When Swiped Closed",
                    valueText = if (settings.stopMusicOnSwipeClose) {
                        if (isIndo) "Hentikan Musik" else "Stop Playback"
                    } else {
                        if (isIndo) "Lanjut Putar" else "Keep Playing"
                    },
                    onClick = { onSelectCategory(SettingsCategory.TRANSITION_MODE) },
                    showDivider = false,
                    testTag = "settings_row_swipe_close_behavior"
                )
            }
        }

        // 2b. NOCTY Radio (Clean iOS Inset Grouped)
        item {
            IosSectionHeader("NOCTY Radio")
            NoctyRadioSettingsCard(
                enabled = settings.aiRadioDjEnabled,
                voiceStyle = settings.aiRadioDjVoiceStyle,
                isIndonesian = isIndo,
                onToggleEnabled = { checked ->
                    onUpdateSettings { it.copy(aiRadioDjEnabled = checked) }
                },
                onSelectVoiceStyle = { style ->
                    onUpdateSettings { it.copy(aiRadioDjVoiceStyle = style) }
                },
                onTestVoice = onTestRadioDjVoice,
                isTestingVoice = isTestingRadioVoice
            )
        }

        // 3. Tampilan & Personalisasi
        item {
            IosSectionHeader(if (isIndo) "Tampilan & Personalisasi" else "Appearance & Personalization")
            IosInsetGroupedContainer {
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.Apps,
                    title = if (isIndo) "Ikon Aplikasi" else "App Icons",
                    valueText = if (isIndo) "20 Gaya iOS" else "20 iOS Styles",
                    onClick = { onSelectCategory(SettingsCategory.APP_ICONS) },
                    showDivider = true,
                    testTag = "settings_row_app_icons"
                )
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.BlurOn,
                    title = if (isIndo) "Kalibrasi Blur & FPS" else "Blur & FPS Calibrator",
                    valueText = blurLabel,
                    onClick = { onSelectCategory(SettingsCategory.APPEARANCE) },
                    showDivider = true,
                    testTag = "settings_row_appearance"
                )
                val perfLabel = "${if (isIndo) settings.performanceMode.labelId else settings.performanceMode.labelEn} (${settings.activePerformanceEffectsCount}/9)"
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.Speed,
                    title = if (isIndo) "Performa & Kaca Cair" else "Performance & Liquid Glass",
                    valueText = perfLabel,
                    onClick = { onSelectCategory(SettingsCategory.PERFORMANCE) },
                    showDivider = true,
                    testTag = "settings_row_performance"
                )
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.Pets,
                    title = if (isIndo) "Animasi Maskot Critters" else "Critters Mascot Motion",
                    checked = settings.crittersAnimationEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(crittersAnimationEnabled = checked) }
                    },
                    showDivider = false,
                    testTag = "settings_toggle_critters_anim"
                )
            }
        }

        // 4. Dynamic Island & Layar Kunci
        item {
            val islandMatLabel = if (settings.dynamicIslandMaterial == com.example.data.model.DynamicIslandMaterial.LIQUID_GLASS_BLUR) {
                "Liquid Glass"
            } else {
                "OLED"
            }
            val islandSizeLabel = when {
                settings.dynamicIslandScale <= 0.92f -> if (isIndo) "Kecil" else "Small"
                settings.dynamicIslandScale >= 1.08f -> if (isIndo) "Besar" else "Large"
                else -> if (isIndo) "Standar" else "Standard"
            }
            val islandModeLabel = when (settings.dynamicIslandModel) {
                com.example.data.model.DynamicIslandModel.MINI_LYRICS -> if (isIndo) "Mini Lirik" else "Lyrics"
                com.example.data.model.DynamicIslandModel.COMPACT_MINIMAL -> "Minimal"
                else -> "Capsule"
            }
            val overlayGranted = remember(permSnapshot, context) {
                PermissionCheckerHelper.isOverlayPermissionGranted(context)
            }
            IosSectionHeader(if (isIndo) "Dynamic Island & Layar Kunci" else "Dynamic Island & Lock Screen")
            IosInsetGroupedContainer {
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = "Dynamic Island Overlay",
                    checked = settings.floatingDynamicIslandEnabled && overlayGranted,
                    badgeText = if (overlayGranted) strings.permStatusAllowedBadge else strings.permStatusNeededBadge,
                    badgeGranted = overlayGranted,
                    onCheckedChange = { checked ->
                        if (checked && !overlayGranted) {
                            onUpdateSettings {
                                it.copy(
                                    floatingDynamicIslandEnabled = true,
                                    hasUserSetDynamicIsland = true
                                )
                            }
                            PermissionCheckerHelper.openOverlayPermissionSettings(context)
                        } else {
                            onUpdateSettings {
                                it.copy(
                                    floatingDynamicIslandEnabled = checked,
                                    hasUserSetDynamicIsland = true
                                )
                            }
                        }
                    },
                    onRowLabelClick = { onSelectCategory(SettingsCategory.DYNAMIC_ISLAND_LOCK) },
                    showDivider = true,
                    testTag = "settings_toggle_floating_island_main"
                )
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.Smartphone,
                    title = if (isIndo) "Posisi, Ukuran & Mode Dynamic Island" else "Dynamic Island Position, Size & Mode",
                    valueText = "$islandMatLabel • $islandSizeLabel • $islandModeLabel",
                    onClick = { onSelectCategory(SettingsCategory.DYNAMIC_ISLAND_LOCK) },
                    showDivider = true,
                    testTag = "settings_row_dynamic_island_setup"
                )
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = if (isIndo) "Gaya Layar Kunci & Notifikasi" else "Lock Screen & Media Style",
                    valueText = if (settings.lockScreenStyle == com.example.data.model.LockScreenStyle.GLASS_FROSTED) {
                        "Glass Card"
                    } else {
                        "Full-Art"
                    },
                    onClick = { onSelectCategory(SettingsCategory.DYNAMIC_ISLAND_LOCK) },
                    showDivider = true,
                    testTag = "settings_row_lock_media_style"
                )
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.PhonelinkLock,
                    title = if (isIndo) "Pemutar Layar Kunci" else "Lock Screen Player",
                    checked = settings.lockScreenWidgetEnabled && permSnapshot.notificationGranted,
                    onCheckedChange = { checked ->
                        if (checked && !permSnapshot.notificationGranted) {
                            onUpdateSettings { it.copy(lockScreenWidgetEnabled = true) }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                PermissionCheckerHelper.openAppNotificationSettings(context)
                            }
                        } else {
                            onUpdateSettings { it.copy(lockScreenWidgetEnabled = checked) }
                        }
                    },
                    onRowLabelClick = { onSelectCategory(SettingsCategory.DYNAMIC_ISLAND_LOCK) },
                    showDivider = true,
                    testTag = "settings_toggle_lock_player"
                )
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.Subtitles,
                    title = if (isIndo) "Lirik di Layar Kunci" else "Lock Screen Lyrics",
                    checked = settings.lockScreenLyricsEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(lockScreenLyricsEnabled = checked) }
                    },
                    onRowLabelClick = { onSelectCategory(SettingsCategory.DYNAMIC_ISLAND_LOCK) },
                    showDivider = false,
                    testTag = "settings_toggle_lock_lyrics"
                )
            }
        }

        // 5. Penyimpanan & Tentang
        item {
            IosSectionHeader(if (isIndo) "Penyimpanan & Tentang" else "Storage & About")
            IosInsetGroupedContainer {
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.LibraryMusic,
                    title = if (isIndo) "Pindai Musik Lokal (MediaStore)" else "Scan Local Music (MediaStore)",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !LocalAudioScanner.hasAudioScanPermission(context)) {
                            readAudioPermissionLauncher.launch(Manifest.permission.READ_MEDIA_AUDIO)
                        } else {
                            onScanLocalAudio()
                        }
                    },
                    showDivider = true,
                    testTag = "settings_row_scan_local"
                )
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.DeleteOutline,
                    title = if (isIndo) "Bersihkan Cache Audio" else "Clear Audio Cache",
                    valueText = formattedCache,
                    onClick = { onSelectCategory(SettingsCategory.STORAGE_UPDATES) },
                    showDivider = true,
                    testTag = "settings_row_clear_cache"
                )
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.NewReleases,
                    title = if (isIndo) "Catatan Pembaruan" else "Release Notes",
                    badgeText = "v${BuildConfig.VERSION_NAME}",
                    onClick = { onSelectCategory(SettingsCategory.CHANGELOG) },
                    showDivider = true,
                    testTag = "settings_row_changelog"
                )
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.Info,
                    title = if (isIndo) "Cek Pembaruan & Tentang NOCTY" else "Updates & About NOCTY",
                    valueText = "v${BuildConfig.VERSION_NAME}",
                    badgeText = if (appUpdateInfo?.isUpdateAvailable == true) "Update" else null,
                    onClick = { onSelectCategory(SettingsCategory.STORAGE_UPDATES) },
                    showDivider = false,
                    testTag = "settings_row_about_updates"
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PermissionCenterSubPage(
    permSnapshot: NoctyPermissionStatus,
    onRefreshPermissions: () -> Unit,
    onScanLocalAudio: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val audioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onScanLocalAudio()
        onRefreshPermissions()
    }

    val pulseScale = 1f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            IosInsetGroupedContainer {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(colors.textPrimary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = strings.settingsPermissionCenterSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            PermissionStepCard(
                stepNumber = "1",
                icon = Icons.Outlined.NotificationsActive,
                title = strings.settingsPermNotificationTitle,
                description = strings.settingsPermNotificationDesc,
                granted = permSnapshot.notificationGranted,
                pulseScale = pulseScale,
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        PermissionCheckerHelper.openAppNotificationSettings(context)
                    }
                }
            )
        }

        item {
            PermissionStepCard(
                stepNumber = "2",
                icon = Icons.Outlined.LibraryMusic,
                title = strings.settingsPermMediaAudioTitle,
                description = strings.settingsPermMediaAudioDesc,
                granted = permSnapshot.audioScanGranted,
                pulseScale = pulseScale,
                onAction = {
                    val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Manifest.permission.READ_MEDIA_AUDIO
                    } else {
                        Manifest.permission.READ_EXTERNAL_STORAGE
                    }
                    audioLauncher.launch(perm)
                }
            )
        }

        item {
            PermissionStepCard(
                stepNumber = "3",
                icon = Icons.Outlined.BatteryChargingFull,
                title = strings.settingsPermBatteryTitle,
                description = strings.settingsPermBatteryDesc,
                granted = permSnapshot.batteryUnrestricted,
                pulseScale = pulseScale,
                onAction = { PermissionCheckerHelper.openBatteryOptimizationPrompt(context) }
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun PermissionStepCard(
    stepNumber: String,
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    pulseScale: Float,
    onAction: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val accent = if (granted) Color(0xFF34C759) else colors.textPrimary

    LiquidGlassSurface(
        shape = RoundedCornerShape(20.dp),
        accentBorderColor = if (granted) Color(0xFF34C759) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier
                    .size(22.dp)
                    .then(if (!granted) Modifier.scale(pulseScale) else Modifier)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$stepNumber. $title",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            if (granted) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF34C759).copy(alpha = 0.18f)
                ) {
                    Text(
                        text = strings.settingsPermGrantedBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF34C759),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            } else {
                Button(
                    onClick = onAction,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(strings.settingsPermGrantButton, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
