package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.data.local.LocalAudioScanner
import com.example.data.model.AudioQuality
import com.example.data.model.DynamicIslandMaterial
import com.example.data.model.DynamicIslandModel
import com.example.data.model.LockScreenStyle
import com.example.data.model.NoctySettingsState
import com.example.data.model.ProfileBackgroundMode
import com.example.data.model.SettingsCategory
import com.example.data.model.Track
import com.example.data.model.UserProfile
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.system.AppUpdateInfo
import com.example.system.DeviceCapabilityDetector
import com.example.system.DeviceIslandInfo
import com.example.system.NoctyPermissionStatus
import com.example.system.PermissionCheckerHelper
import com.example.ui.components.AtmosphericMeshGlow
import com.example.ui.components.ConcaveNotchShape
import com.example.ui.components.FullArtLiveNotificationCard
import com.example.ui.components.GlassFrostedLockScreenCard
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalBackgroundHazeState
import com.example.ui.components.NoctyGlassChip
import com.example.ui.components.NoctyGlassSlider
import com.example.ui.components.NoctyGlassSwitch
import com.example.ui.components.NoctyWaveLogo
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import com.example.ui.theme.NoctyThemeMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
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
    onUpdateSettings: ((NoctySettingsState) -> NoctySettingsState) -> Unit,
    onSetFloatingDynamicIsland: (Boolean) -> Unit,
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
    onClearCache: () -> Unit,
    onSignOut: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var showPermissionGuide by remember { mutableStateOf(false) }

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
            activeCategory != null -> activeCategory = null
            else -> onClose()
        }
    }

    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val bgHaze = remember { HazeState() }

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
                // Top Header with Back Button + iOS Large Title
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            when {
                                showPermissionGuide -> showPermissionGuide = false
                                activeCategory != null -> activeCategory = null
                                else -> onClose()
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            tint = colors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            showPermissionGuide -> strings.settingsPermissionCenterTitle
                            activeCategory == null -> strings.settingsTitle
                            activeCategory == SettingsCategory.ACCOUNT -> strings.settingsSectionAccount
                            activeCategory == SettingsCategory.APPEARANCE -> strings.settingsSectionAppearance
                            activeCategory == SettingsCategory.AUDIO_DSP -> strings.settingsSectionAudio
                            activeCategory == SettingsCategory.DYNAMIC_ISLAND_LOCK -> strings.settingsSectionIslandLock
                            else -> strings.settingsSectionStorageUpdates
                        },
                        style = if (activeCategory == null && !showPermissionGuide) {
                            MaterialTheme.typography.displayMedium
                        } else {
                            MaterialTheme.typography.headlineLarge
                        },
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                AnimatedContent(
                    targetState = if (showPermissionGuide) "PERM_GUIDE" else (activeCategory?.name ?: "HOME"),
                    transitionSpec = {
                        if (targetState != "HOME") {
                            (slideInHorizontally(tween(240)) { it / 3 } + fadeIn(tween(200))) togetherWith
                                (slideOutHorizontally(tween(200)) { -it / 4 } + fadeOut(tween(180)))
                        } else {
                            (slideInHorizontally(tween(240)) { -it / 3 } + fadeIn(tween(200))) togetherWith
                                (slideOutHorizontally(tween(200)) { it / 4 } + fadeOut(tween(180)))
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
                        "HOME" -> SettingsCategoriesHomeList(
                            permSnapshot = permSnapshot,
                            appUpdateInfo = appUpdateInfo,
                            onOpenPermissionCenter = { showPermissionGuide = true },
                            onSelectCategory = { activeCategory = it }
                        )
                        SettingsCategory.ACCOUNT.name -> AccountPrivacySubPage(
                            profile = profile,
                            settings = settings,
                            onOpenEditProfile = onOpenEditProfile,
                            onUpdateSettings = onUpdateSettings,
                            onSignOut = onSignOut
                        )
                        SettingsCategory.APPEARANCE.name -> AppearanceLanguageSubPage(
                            settings = settings,
                            onSetThemeMode = onSetThemeMode,
                            onSetLanguage = onSetLanguage,
                            onSelectAppIcon = onSelectAppIcon,
                            onUpdateSettings = onUpdateSettings
                        )
                        SettingsCategory.AUDIO_DSP.name -> AudioDspSubPage(
                            settings = settings,
                            onOpenDsp = onOpenDsp,
                            onOpenStudio = onOpenStudio,
                            onSetAudioQuality = onSetAudioQuality,
                            onUpdateSettings = onUpdateSettings
                        )
                        SettingsCategory.DYNAMIC_ISLAND_LOCK.name -> DynamicIslandLockSubPage(
                            settings = settings,
                            currentTrack = currentTrack,
                            deviceIslandInfo = deviceIslandInfo,
                            permSnapshot = permSnapshot,
                            onRefreshPermissions = { permRefreshTick++ },
                            onSetFloatingDynamicIsland = onSetFloatingDynamicIsland,
                            onTestNotificationMorph = onTestNotificationMorph,
                            onUpdateSettings = onUpdateSettings
                        )
                        else -> StorageAndUpdatesSubPage(
                            cacheSizeMb = cacheSizeMb,
                            deviceIslandInfo = deviceIslandInfo,
                            appUpdateChecking = appUpdateChecking,
                            appUpdateInfo = appUpdateInfo,
                            onScanLocalAudio = onScanLocalAudio,
                            onImportLocalAudio = onImportLocalAudio,
                            onClearCache = onClearCache,
                            onCheckForAppUpdates = onCheckForAppUpdates
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoriesHomeList(
    permSnapshot: NoctyPermissionStatus,
    appUpdateInfo: AppUpdateInfo?,
    onOpenPermissionCenter: () -> Unit,
    onSelectCategory: (SettingsCategory) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val items = listOf(
        SettingsCategoryEntry(
            category = SettingsCategory.ACCOUNT,
            icon = Icons.Rounded.AccountCircle,
            title = strings.settingsSectionAccount,
            subtitle = strings.settingsCatAccountSub,
            accent = Color.White
        ),
        SettingsCategoryEntry(
            category = SettingsCategory.APPEARANCE,
            icon = Icons.Rounded.Palette,
            title = strings.settingsSectionAppearance,
            subtitle = strings.settingsCatAppearanceSub,
            accent = NoctyPalette.AuroraViolet
        ),
        SettingsCategoryEntry(
            category = SettingsCategory.AUDIO_DSP,
            icon = Icons.Rounded.GraphicEq,
            title = strings.settingsSectionAudio,
            subtitle = strings.settingsCatAudioSub,
            accent = Color(0xFFE5E5EA)
        ),
        SettingsCategoryEntry(
            category = SettingsCategory.DYNAMIC_ISLAND_LOCK,
            icon = Icons.Rounded.PhoneAndroid,
            title = strings.settingsSectionIslandLock,
            subtitle = strings.settingsCatIslandSub,
            accent = Color(0xFFD1D1D6)
        ),
        SettingsCategoryEntry(
            category = SettingsCategory.STORAGE_UPDATES,
            icon = Icons.Rounded.Storage,
            title = strings.settingsSectionStorageUpdates,
            subtitle = strings.settingsCatStorageSub,
            accent = NoctyPalette.WarmAmberGlow,
            badgeText = if (appUpdateInfo?.isUpdateAvailable == true) "Update" else null
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Interactive Header Status & Permission Center Card
        item {
            LiquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                elevated = true,
                accentBorderColor = if (permSnapshot.coreGrantedCount == 4) NoctyPalette.SuccessMint else colors.textPrimary.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_header_status_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        NoctyWaveLogo(size = 54.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NOCTY Audio",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} • Liquid Glass",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (permSnapshot.coreGrantedCount == 4) {
                                NoctyPalette.SuccessMint.copy(alpha = 0.20f)
                            } else {
                                NoctyPalette.WarmAmberGlow.copy(alpha = 0.20f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (permSnapshot.coreGrantedCount == 4) {
                                    NoctyPalette.SuccessMint.copy(alpha = 0.50f)
                                } else {
                                    NoctyPalette.WarmAmberGlow.copy(alpha = 0.50f)
                                }
                            )
                        ) {
                            Text(
                                text = "${permSnapshot.coreGrantedCount}/4 ${strings.settingsPermissionsActiveSuffix}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (permSnapshot.coreGrantedCount == 4) {
                                    NoctyPalette.SuccessMint
                                } else {
                                    NoctyPalette.WarmAmberGlow
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Button(
                        onClick = onOpenPermissionCenter,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_activate_all_permissions_btn")
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.settingsActivateAllPermissions,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        items.forEach { entry ->
            item(key = entry.category.name) {
                SettingsCategoryCard(
                    entry = entry,
                    onClick = { onSelectCategory(entry.category) }
                )
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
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

    val pulseTransition = rememberInfiniteTransition(label = "permPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "permPulseScale"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(colors.textPrimary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(24.dp)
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
                icon = Icons.Rounded.NotificationsActive,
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
                icon = Icons.Rounded.PhoneAndroid,
                title = strings.settingsPermOverlayTitle,
                description = strings.settingsPermOverlayDesc,
                granted = permSnapshot.overlayGranted,
                pulseScale = pulseScale,
                onAction = { PermissionCheckerHelper.openOverlayPermissionSettings(context) }
            )
        }

        item {
            PermissionStepCard(
                stepNumber = "3",
                icon = Icons.Rounded.LibraryMusic,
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
                stepNumber = "4",
                icon = Icons.Rounded.BatteryChargingFull,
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
    val accent = if (granted) NoctyPalette.SuccessMint else colors.textPrimary

    LiquidGlassSurface(
        shape = RoundedCornerShape(22.dp),
        accentBorderColor = if (granted) NoctyPalette.SuccessMint else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .then(if (!granted) Modifier.scale(pulseScale) else Modifier)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$stepNumber. $title",
                    style = MaterialTheme.typography.titleMedium,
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
                    color = NoctyPalette.SuccessMint.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = strings.settingsPermGrantedBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = NoctyPalette.SuccessMint,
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

private data class SettingsCategoryEntry(
    val category: SettingsCategory,
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val badgeText: String? = null
)

@Composable
private fun SettingsCategoryCard(
    entry: SettingsCategoryEntry,
    onClick: () -> Unit
) {
    val colors = NoctyTheme.colors
    LiquidGlassSurface(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("settings_cat_${entry.category.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(entry.accent.copy(alpha = 0.16f))
                    .border(1.dp, entry.accent.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = null,
                    tint = entry.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = entry.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            entry.badgeText?.let { badge ->
                Surface(
                    shape = CircleShape,
                    color = NoctyPalette.SuccessMint.copy(alpha = 0.20f),
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = NoctyPalette.SuccessMint,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun AccountPrivacySubPage(
    profile: UserProfile,
    settings: NoctySettingsState,
    onOpenEditProfile: () -> Unit,
    onUpdateSettings: ((NoctySettingsState) -> NoctySettingsState) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SettingsSectionCard(title = profile.displayName.replace("\n", " ")) {
                Text(
                    "@${profile.username} • ${if (profile.isGuest) strings.guestModeBadge else strings.syncedAccountBadge}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                OutlinedButton(
                    onClick = onOpenEditProfile,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_edit_profile_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.editProfile)
                }
            }
        }
        item {
            SettingsSectionCard(title = strings.settingsSectionAccount) {
                SettingsSwitchRow(
                    label = strings.settingsShowNowPlaying,
                    checked = settings.showNowPlayingToFriends,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(showNowPlayingToFriends = checked) }
                    }
                )
                SettingsSwitchRow(
                    label = strings.settingsPublicTwinDefault,
                    checked = settings.defaultTwinRoomPublic,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(defaultTwinRoomPublic = checked) }
                    }
                )
            }
        }
        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = NoctyPalette.ErrorRose, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.signOut, color = NoctyPalette.ErrorRose)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceLanguageSubPage(
    settings: NoctySettingsState,
    onSetThemeMode: (NoctyThemeMode) -> Unit,
    onSetLanguage: (NoctyLanguage) -> Unit,
    onSelectAppIcon: (String) -> Unit,
    onUpdateSettings: ((NoctySettingsState) -> NoctySettingsState) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current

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
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SettingsSectionCard(title = strings.themeModeLabel) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    Text("${(settings.glassIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                }
                NoctyGlassSlider(
                    value = settings.glassIntensity,
                    onValueChange = { value ->
                        onUpdateSettings { it.copy(glassIntensity = value) }
                    },
                    valueRange = 0.4f..1.5f,
                    activeColor = colors.textPrimary
                )
                // FPS & Glass Calibrator 3 One-Tap Presets
                val isIndo = strings.language == NoctyLanguage.INDONESIAN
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
                        Triple(1.0f, "Balanced 60FPS", "Balanced 60FPS"),
                        Triple(0.45f, "Hemat Baterai", "Battery Saver")
                    ).forEach { (presetIntensity, labelId, labelEn) ->
                        val active = kotlin.math.abs(settings.glassIntensity - presetIntensity) < 0.08f
                        NoctyGlassChip(
                            selected = active,
                            label = if (isIndo) labelId else labelEn,
                            onClick = { onUpdateSettings { it.copy(glassIntensity = presetIntensity) } },
                            modifier = Modifier.testTag("glass_calibrator_${presetIntensity}")
                        )
                    }
                }
                SettingsSwitchRow(
                    label = strings.settingsHapticFeedback,
                    checked = settings.hapticFeedbackEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(hapticFeedbackEnabled = checked) }
                    }
                )
                SettingsSwitchRow(
                    label = strings.settingsDataSaver,
                    checked = settings.dataSaverEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(dataSaverEnabled = checked) }
                    }
                )
            }
        }

        // 20 Custom App Icons (iOS 26 Style)
        item {
            val isIndo = strings.language == NoctyLanguage.INDONESIAN
            SettingsSectionCard(
                title = if (isIndo) "20 Ikon Aplikasi Gaya iOS 26" else "20 iOS 26 App Icons"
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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    com.example.system.NoctyAppIconCatalog.options.chunked(4).forEach { rowItems ->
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
                                    androidx.compose.foundation.Image(
                                        painter = androidx.compose.ui.res.painterResource(id = option.previewDrawable),
                                        contentDescription = option.labelEn,
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(
                                                width = if (selected) 2.2.dp else 0.8.dp,
                                                color = if (selected) Color.White else colors.glassBorderMid,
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
        }

        // Profile Background 5-option Visual Grid
        item {
            SettingsSectionCard(title = strings.settingsProfileBackgroundTitle) {
                val bgOptions = listOf(
                    Triple(ProfileBackgroundMode.TRACK_COVER, strings.profileBgTrackCover, Icons.Rounded.MusicNote),
                    Triple(ProfileBackgroundMode.ARTIST_MV, strings.profileBgArtistMv, Icons.Rounded.AutoAwesome),
                    Triple(ProfileBackgroundMode.UPLOAD_PHOTO, strings.profileBgUploadPhoto, Icons.Rounded.PhotoLibrary),
                    Triple(ProfileBackgroundMode.UPLOAD_VIDEO, strings.profileBgUploadVideo, Icons.Rounded.Videocam),
                    Triple(ProfileBackgroundMode.ANIMATED_GRADIENT, strings.profileBgAnimatedGradient, Icons.Rounded.Gradient)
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
                            border = BorderStroke(1.dp, if (selected) colors.textPrimary.copy(alpha = 0.65f) else colors.glassBorderMid),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    when (mode) {
                                        ProfileBackgroundMode.UPLOAD_PHOTO -> {
                                            photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                        ProfileBackgroundMode.UPLOAD_VIDEO -> {
                                            videoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                            )
                                        }
                                        else -> {
                                            onUpdateSettings { it.copy(profileBackgroundMode = mode) }
                                        }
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

        item {
            SettingsSectionCard(title = strings.appLanguageLabel) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoctyLanguage.entries.forEach { lang ->
                        NoctyGlassChip(
                            selected = settings.language == lang,
                            label = lang.label,
                            onClick = { onSetLanguage(lang) }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AudioDspSubPage(
    settings: NoctySettingsState,
    onOpenDsp: () -> Unit,
    onOpenStudio: () -> Unit,
    onSetAudioQuality: (AudioQuality) -> Unit,
    onUpdateSettings: ((NoctySettingsState) -> NoctySettingsState) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val isIndonesian = strings.language == NoctyLanguage.INDONESIAN

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SettingsSectionCard(title = strings.studioTitle) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    accentBorderColor = NoctyPalette.AuroraViolet,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenStudio)
                        .testTag("settings_open_studio_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NoctyPalette.AuroraViolet)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(strings.studioTitle, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(strings.studioSubtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = NoctyPalette.AuroraViolet)
                    }
                }

                LiquidGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    accentBorderColor = colors.textPrimary.copy(alpha = 0.38f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenDsp)
                        .testTag("settings_open_dsp_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = colors.textPrimary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.dspControlTitle, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        Text("EQ", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    }
                }

                Text(strings.audioQualityTitle, style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AudioQuality.entries.forEach { q ->
                        NoctyGlassChip(
                            selected = settings.audioQuality == q,
                            label = if (isIndonesian) q.labelId else q.labelEn,
                            onClick = { onSetAudioQuality(q) }
                        )
                    }
                }
            }
        }

        item {
            SettingsSectionCard(title = strings.settingsSectionAudio) {
                SettingsSwitchRow(
                    label = strings.settingsGapless,
                    checked = settings.gaplessPlayback,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(gaplessPlayback = checked) }
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.settingsCrossfade, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Text("${settings.crossfadeSeconds}s", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                }
                NoctyGlassSlider(
                    value = settings.crossfadeSeconds.toFloat(),
                    onValueChange = { value ->
                        onUpdateSettings { it.copy(crossfadeSeconds = value.roundToInt().coerceIn(0, 12)) }
                    },
                    valueRange = 0f..12f,
                    activeColor = colors.textPrimary
                )
                SettingsSwitchRow(
                    label = strings.settingsNormalization,
                    checked = settings.volumeNormalization,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(volumeNormalization = checked) }
                    }
                )
                SettingsSwitchRow(
                    label = strings.pitchLockLabel,
                    checked = settings.defaultPitchLock,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(defaultPitchLock = checked) }
                    }
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun DynamicIslandLockSubPage(
    settings: NoctySettingsState,
    currentTrack: Track?,
    deviceIslandInfo: DeviceIslandInfo,
    permSnapshot: NoctyPermissionStatus,
    onRefreshPermissions: () -> Unit,
    onSetFloatingDynamicIsland: (Boolean) -> Unit,
    onTestNotificationMorph: () -> Unit,
    onUpdateSettings: ((NoctySettingsState) -> NoctySettingsState) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current
    val isIndonesian = strings.language == NoctyLanguage.INDONESIAN

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val previewTitle = currentTrack?.title ?: "About You"
    val previewArtist = currentTrack?.artist ?: "The 1975"
    val previewCover = currentTrack?.coverUrl

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Automatic Device / OS Skin Detection Card
        item {
            SettingsSectionCard(title = strings.settingsDeviceDetectedLabel) {
                Text(
                    text = "${deviceIslandInfo.manufacturer} ${deviceIslandInfo.model} • ${deviceIslandInfo.osSkinName}".trim(),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (deviceIslandInfo.hasNativeDynamicIsland) {
                                NoctyPalette.WarmAmberGlow.copy(alpha = 0.14f)
                            } else {
                                NoctyPalette.SuccessMint.copy(alpha = 0.14f)
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (deviceIslandInfo.hasNativeDynamicIsland) {
                                NoctyPalette.WarmAmberGlow.copy(alpha = 0.35f)
                            } else {
                                NoctyPalette.SuccessMint.copy(alpha = 0.35f)
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = if (isIndonesian) deviceIslandInfo.badgeId else deviceIslandInfo.badgeEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary
                    )
                }
            }
        }

        // Dynamic Island (SYSTEM_ALERT_WINDOW Overlay) + Model A/B + Material + Camera Calibration + Morph Test
        item {
            val hasOverlayPermission = permSnapshot.overlayGranted
            SettingsSectionCard(title = "Dynamic Island") {
                SettingsPermissionSyncedSwitchRow(
                    label = strings.settingsDynamicIslandOverlay,
                    checked = settings.floatingDynamicIslandEnabled && hasOverlayPermission,
                    isPermissionGranted = hasOverlayPermission,
                    onCheckedChange = { enabled ->
                        if (enabled && !hasOverlayPermission) {
                            onSetFloatingDynamicIsland(true)
                            PermissionCheckerHelper.openOverlayPermissionSettings(context)
                        } else {
                            onSetFloatingDynamicIsland(enabled)
                        }
                    }
                )

                Text(strings.settingsIslandModelTitle, style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Model A: Floating Capsule Live Preview
                    val isCapsule = settings.dynamicIslandModel == DynamicIslandModel.CAPSULE
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        elevated = isCapsule,
                        accentBorderColor = if (isCapsule) colors.textPrimary.copy(alpha = 0.55f) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                onUpdateSettings { it.copy(dynamicIslandModel = DynamicIslandModel.CAPSULE) }
                            }
                            .testTag("settings_island_model_capsule")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(82.dp)
                                        .height(22.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black)
                                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(NoctyPalette.SuccessMint)
                                    )
                                }
                            }
                            Text(
                                text = strings.settingsIslandModelCapsule,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Model B: Concave Notch Live Preview
                    val isNotch = settings.dynamicIslandModel == DynamicIslandModel.CONCAVE_NOTCH
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        elevated = isNotch,
                        accentBorderColor = if (isNotch) colors.textPrimary.copy(alpha = 0.55f) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                onUpdateSettings { it.copy(dynamicIslandModel = DynamicIslandModel.CONCAVE_NOTCH) }
                            }
                            .testTag("settings_island_model_notch")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(24.dp)
                                        .clip(ConcaveNotchShape(earRadiusDp = 10.dp, bottomRadiusDp = 12.dp))
                                        .background(Color.Black),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                }
                            }
                            Text(
                                text = strings.settingsIslandModelNotch,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Material Selector: OLED Black vs Liquid Glass Blur
                Text(strings.settingsIslandMaterialTitle, style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoctyGlassChip(
                        selected = settings.dynamicIslandMaterial == DynamicIslandMaterial.OLED_BLACK,
                        label = strings.settingsIslandMaterialOled,
                        onClick = {
                            onUpdateSettings { it.copy(dynamicIslandMaterial = DynamicIslandMaterial.OLED_BLACK) }
                        }
                    )
                    NoctyGlassChip(
                        selected = settings.dynamicIslandMaterial == DynamicIslandMaterial.LIQUID_GLASS_BLUR,
                        label = strings.settingsIslandMaterialGlass,
                        onClick = {
                            onUpdateSettings { it.copy(dynamicIslandMaterial = DynamicIslandMaterial.LIQUID_GLASS_BLUR) }
                        }
                    )
                }

                // Real-Time Camera Hole X-Calibration (`-4px`, `Reset`, `+4px`, Drag Bar)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.settingsIslandCalibrationTitle, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Text("${settings.dynamicIslandOffsetX} px", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .pointerInput(settings.dynamicIslandOffsetX) {
                            detectHorizontalDragGestures { _, dragAmount ->
                                val next = (settings.dynamicIslandOffsetX + dragAmount.roundToInt())
                                    .coerceIn(-120, 120)
                                onUpdateSettings { it.copy(dynamicIslandOffsetX = next) }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((settings.dynamicIslandOffsetX / 2), 0) }
                            .width(68.dp)
                            .height(20.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onUpdateSettings {
                                it.copy(dynamicIslandOffsetX = (it.dynamicIslandOffsetX - 4).coerceIn(-120, 120))
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) { Text("-4px") }
                    OutlinedButton(
                        onClick = {
                            onUpdateSettings { it.copy(dynamicIslandOffsetX = 0) }
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) { Text(strings.settingsIslandCalibrationReset) }
                    OutlinedButton(
                        onClick = {
                            onUpdateSettings {
                                it.copy(dynamicIslandOffsetX = (it.dynamicIslandOffsetX + 4).coerceIn(-120, 120))
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) { Text("+4px") }
                }

                OutlinedButton(
                    onClick = onTestNotificationMorph,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_test_island_morph_btn")
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.settingsIslandTestNotifBtn)
                }
            }
        }

        // Lock Screen 2 Live Visual Preview Cards + Background Keep-Alive
        item {
            SettingsSectionCard(title = strings.settingsLockStyleTitle) {
                SettingsPermissionSyncedSwitchRow(
                    label = strings.settingsLockScreenWidget,
                    checked = settings.lockScreenWidgetEnabled && permSnapshot.notificationGranted,
                    isPermissionGranted = permSnapshot.notificationGranted,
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
                    }
                )
                SettingsPermissionSyncedSwitchRow(
                    label = strings.settingsBackgroundKeepAlive,
                    checked = settings.backgroundKeepAlive && permSnapshot.batteryUnrestricted,
                    isPermissionGranted = permSnapshot.batteryUnrestricted,
                    onCheckedChange = { checked ->
                        if (checked && !permSnapshot.batteryUnrestricted) {
                            onUpdateSettings { it.copy(backgroundKeepAlive = true) }
                            PermissionCheckerHelper.openBatteryOptimizationPrompt(context)
                        } else {
                            onUpdateSettings { it.copy(backgroundKeepAlive = checked) }
                        }
                    }
                )

                val isGlassLock = settings.lockScreenStyle == LockScreenStyle.GLASS_FROSTED
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .border(
                            width = if (isGlassLock) 2.dp else 1.dp,
                            color = if (isGlassLock) colors.textPrimary.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(26.dp)
                        )
                        .clickable {
                            onUpdateSettings { it.copy(lockScreenStyle = LockScreenStyle.GLASS_FROSTED) }
                        }
                        .padding(6.dp)
                        .testTag("settings_lock_style_glass")
                ) {
                    Text(
                        text = strings.settingsLockStyleGlass,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isGlassLock) colors.textPrimary else colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    GlassFrostedLockScreenCard(
                        title = previewTitle,
                        artist = previewArtist,
                        coverUrl = previewCover,
                        isPlaying = true,
                        positionMs = 54_000L,
                        durationMs = 249_000L,
                        isCompactPreview = true
                    )
                }

                val isFullArtLock = settings.lockScreenStyle == LockScreenStyle.FULL_ART_LIVE
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .border(
                            width = if (isFullArtLock) 2.dp else 1.dp,
                            color = if (isFullArtLock) colors.textPrimary.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(26.dp)
                        )
                        .clickable {
                            onUpdateSettings { it.copy(lockScreenStyle = LockScreenStyle.FULL_ART_LIVE) }
                        }
                        .padding(6.dp)
                        .testTag("settings_lock_style_full_art")
                ) {
                    Text(
                        text = strings.settingsLockStyleFullArt,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isFullArtLock) colors.textPrimary else colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    FullArtLiveNotificationCard(
                        title = previewTitle,
                        artist = previewArtist,
                        coverUrl = previewCover,
                        isPlaying = true,
                        positionMs = 74_000L,
                        durationMs = 249_000L,
                        isCompactPreview = true
                    )
                }

                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(context, GlassLockScreenActivity::class.java))
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.14f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_preview_lockscreen_button")
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.settingsLockScreenPreview, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StorageAndUpdatesSubPage(
    cacheSizeMb: Double,
    deviceIslandInfo: DeviceIslandInfo,
    appUpdateChecking: Boolean,
    appUpdateInfo: AppUpdateInfo?,
    onScanLocalAudio: () -> Unit,
    onImportLocalAudio: (List<Uri>) -> Unit,
    onClearCache: () -> Unit,
    onCheckForAppUpdates: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current
    var cacheClearedBanner by remember { mutableStateOf(false) }
    var showChangelogDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportLocalAudio(uris)
        }
    }

    val readAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onScanLocalAudio()
        } else {
            audioPicker.launch(arrayOf("audio/*"))
        }
    }

    val hasAudioPermission = LocalAudioScanner.hasAudioScanPermission(context)
    val formattedCache = if (cacheSizeMb < 1.0) {
        "${(cacheSizeMb * 1024.0).roundToInt()} KB"
    } else {
        "%.1f MB".format(cacheSizeMb)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Multi-brand OEM Battery Shield
        item {
            SettingsSectionCard(title = strings.settingsShieldTitle) {
                Text(
                    text = "${deviceIslandInfo.manufacturer} • ${deviceIslandInfo.osSkinName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                Text(
                    text = strings.settingsShieldDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                OutlinedButton(
                    onClick = { DeviceCapabilityDetector.openOemBatterySettings(context) },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_oem_shield_button")
                ) {
                    Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.settingsShieldOpenBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Local MediaStore Scanner & Cache (MB/KB)
        item {
            SettingsSectionCard(title = strings.settingsSectionStorage) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.settingsCacheUsed, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Text(
                        text = formattedCache,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                }

                if (cacheClearedBanner) {
                    Text(
                        text = strings.settingsCacheCleared,
                        style = MaterialTheme.typography.labelMedium,
                        color = NoctyPalette.SuccessMint
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasAudioPermission) {
                            readAudioPermissionLauncher.launch(Manifest.permission.READ_MEDIA_AUDIO)
                        } else {
                            onScanLocalAudio()
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${strings.importLocalAudio} (MediaStore)", maxLines = 1)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { audioPicker.launch(arrayOf("audio/*")) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.filterLocalAudio, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            onClearCache()
                            cacheClearedBanner = true
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NoctyPalette.ErrorRose.copy(alpha = 0.2f),
                            contentColor = NoctyPalette.ErrorRose
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_clear_cache_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.settingsClearCache, maxLines = 1)
                    }
                }
            }
        }

        // App Update Checker + Changelog + About Nocty
        item {
            SettingsSectionCard(title = strings.settingsCheckUpdates) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NOCTY v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = when {
                                appUpdateChecking -> strings.settingsCheckingUpdates
                                appUpdateInfo == null -> "GitHub: imajeflix-png/Nocty-App"
                                appUpdateInfo.isUpdateAvailable -> "${strings.settingsUpdateAvailable}: v${appUpdateInfo.latestVersion}"
                                else -> strings.settingsUpToDate
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (appUpdateInfo?.isUpdateAvailable == true) {
                                NoctyPalette.SuccessMint
                            } else {
                                colors.textSecondary
                            }
                        )
                    }
                    if (appUpdateChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = colors.textPrimary
                        )
                    } else if (appUpdateInfo?.isUpdateAvailable == true) {
                        Surface(
                            shape = CircleShape,
                            color = NoctyPalette.SuccessMint.copy(alpha = 0.20f),
                            border = BorderStroke(1.dp, NoctyPalette.SuccessMint.copy(alpha = 0.55f)),
                            modifier = Modifier.clickable { showChangelogDialog = true }
                        ) {
                            Text(
                                text = strings.settingsUpdateAvailable,
                                style = MaterialTheme.typography.labelSmall,
                                color = NoctyPalette.SuccessMint,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                if (appUpdateInfo != null && appUpdateInfo.changelog.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                            .clickable { showChangelogDialog = true }
                            .padding(12.dp)
                    ) {
                        Text(
                            text = appUpdateInfo.changelog,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onCheckForAppUpdates,
                        enabled = !appUpdateChecking,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_check_updates_button")
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.settingsCheckUpdates, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    if (appUpdateInfo?.isUpdateAvailable == true) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(appUpdateInfo.downloadUrl))
                                    )
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.settingsDownloadUpdate, maxLines = 1)
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showAboutDialog = true },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_about_nocty_button")
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.settingsAboutTitle)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showChangelogDialog && appUpdateInfo != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showChangelogDialog = false },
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "${strings.settingsChangelogTitle} v${appUpdateInfo.latestVersion}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = appUpdateInfo.changelog.ifBlank { "Perbaikan stabilitas & performa Liquid Glass." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showChangelogDialog = false },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) { Text(strings.close) }
                    if (appUpdateInfo.isUpdateAvailable) {
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(appUpdateInfo.downloadUrl))
                                    )
                                }
                                showChangelogDialog = false
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) { Text(strings.settingsDownloadUpdate) }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showAboutDialog) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAboutDialog = false },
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NoctyWaveLogo(size = 42.dp)
                    Column {
                        Text(
                            text = strings.settingsAboutTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                }
                Text(
                    text = strings.settingsAboutDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Button(
                    onClick = { showAboutDialog = false },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(strings.close) }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = NoctyTheme.colors
    LiquidGlassSurface(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = NoctyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        NoctyGlassSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsPermissionSyncedSwitchRow(
    label: String,
    checked: Boolean,
    isPermissionGranted: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val badgeColor = if (isPermissionGranted) NoctyPalette.SuccessMint else NoctyPalette.WarmAmberGlow

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary
            )
            Surface(
                shape = CircleShape,
                color = badgeColor.copy(alpha = 0.16f),
                border = BorderStroke(0.8.dp, badgeColor.copy(alpha = 0.45f))
            ) {
                Text(
                    text = if (isPermissionGranted) strings.permStatusAllowedBadge else strings.permStatusNeededBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        NoctyGlassSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
