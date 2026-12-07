package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhonelinkLock
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import com.example.BuildConfig
import com.example.data.local.LocalAudioScanner
import com.example.data.model.DynamicIslandMaterial
import com.example.data.model.DynamicIslandModel
import com.example.data.model.DynamicIslandNotifDuration
import com.example.data.model.LockScreenStyle
import com.example.data.model.NoctySettingsState
import com.example.data.model.Track
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.system.AppUpdateInfo
import com.example.system.DeviceCapabilityDetector
import com.example.system.DeviceIslandInfo
import com.example.system.NoctyPermissionStatus
import com.example.system.PermissionCheckerHelper
import com.example.ui.components.ConcaveNotchShape
import com.example.ui.components.FullArtLiveNotificationCard
import com.example.ui.components.GlassFrostedLockScreenCard
import com.example.ui.components.IosInsetGroupedContainer
import com.example.ui.components.IosInsetGroupedNavRow
import com.example.ui.components.IosInsetGroupedToggleRow
import com.example.ui.components.IosSectionHeader
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyGlassChip
import com.example.ui.components.NoctyWaveLogo
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import kotlin.math.roundToInt

@Composable
internal fun DynamicIslandLockSubPage(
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
    val isIndo = strings.language == NoctyLanguage.INDONESIAN

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val previewTitle = currentTrack?.title ?: "About You"
    val previewArtist = currentTrack?.artist ?: "The 1975"
    val previewCover = currentTrack?.coverUrl

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            IosSectionHeader(strings.settingsDeviceDetectedLabel)
            IosInsetGroupedContainer {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${deviceIslandInfo.manufacturer} ${deviceIslandInfo.model} • ${deviceIslandInfo.osSkinName}".trim(),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    val badgeTint = if (deviceIslandInfo.hasNativeDynamicIsland) NoctyPalette.WarmAmberGlow else NoctyPalette.SuccessMint
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(badgeTint.copy(alpha = 0.14f))
                            .border(1.dp, badgeTint.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (isIndo) deviceIslandInfo.badgeId else deviceIslandInfo.badgeEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }

        item {
            val hasOverlayPermission = permSnapshot.overlayGranted
            IosSectionHeader("Dynamic Island")
            IosInsetGroupedContainer {
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.Smartphone,
                    title = if (isIndo) "Aktifkan Dynamic Island" else "Enable Dynamic Island",
                    checked = settings.floatingDynamicIslandEnabled && hasOverlayPermission,
                    badgeText = if (hasOverlayPermission) strings.permStatusAllowedBadge else strings.permStatusNeededBadge,
                    badgeGranted = hasOverlayPermission,
                    onCheckedChange = { enabled ->
                        if (enabled && !hasOverlayPermission) {
                            onSetFloatingDynamicIsland(true)
                            PermissionCheckerHelper.openOverlayPermissionSettings(context)
                        } else {
                            onSetFloatingDynamicIsland(enabled)
                        }
                    },
                    showDivider = false,
                    testTag = "settings_island_master_toggle"
                )
            }
        }

        item {
            IosSectionHeader(if (isIndo) "Pilih Model Tampilan" else "Choose Display Model")
            IosInsetGroupedContainer {
                val modelItems = listOf(
                    Triple(
                        DynamicIslandModel.SPLIT_SATELLITE,
                        if (isIndo) "Split-Satellite Elastis" else "Elastic Split-Satellite",
                        if (isIndo) "2 satelit melayang menyatu saat ada notifikasi" else "Detached floating satellites that stretch & merge"
                    ),
                    Triple(
                        DynamicIslandModel.CAPSULE,
                        strings.settingsIslandModelCapsule,
                        if (isIndo) "Timer & judul lagu seimbang" else "Balanced timer & track title"
                    ),
                    Triple(
                        DynamicIslandModel.SPECTRUM_CAPSULE,
                        strings.settingsIslandModelSpectrum,
                        if (isIndo) "Spektrum audio & cover menyala" else "Glowing cover & audio spectrum"
                    ),
                    Triple(
                        DynamicIslandModel.COMPACT_MINIMAL,
                        strings.settingsIslandModelMinimal,
                        if (isIndo) "Kapsul ramping bebas gangguan" else "Slim distraction-free pill"
                    ),
                    Triple(
                        DynamicIslandModel.MINI_LYRICS,
                        strings.settingsIslandModelLyrics,
                        if (isIndo) "Menampilkan lirik aktif di Island" else "Shows active synced lyrics"
                    )
                )
                modelItems.forEachIndexed { idx, (islandModel, label, subtitle) ->
                    val selected = settings.dynamicIslandModel == islandModel
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onUpdateSettings { it.copy(dynamicIslandModel = islandModel) }
                            }
                            .testTag("settings_island_model_${islandModel.code}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = when (islandModel) {
                                    DynamicIslandModel.SPLIT_SATELLITE -> Icons.Outlined.AutoAwesome
                                    DynamicIslandModel.CAPSULE -> Icons.Outlined.Smartphone
                                    DynamicIslandModel.SPECTRUM_CAPSULE -> Icons.Outlined.GraphicEq
                                    DynamicIslandModel.COMPACT_MINIMAL -> Icons.Outlined.AutoAwesome
                                    DynamicIslandModel.MINI_LYRICS -> Icons.Outlined.Lyrics
                                    DynamicIslandModel.CONCAVE_NOTCH -> Icons.Outlined.Smartphone
                                },
                                contentDescription = null,
                                tint = if (selected) Color(0xFF34C759) else colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = if (selected) Icons.Outlined.Check else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) Color(0xFF34C759) else colors.textSecondary.copy(alpha = 0.45f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (idx != modelItems.lastIndex) {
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
            IosSectionHeader(strings.settingsIslandNotifTitle)
            IosInsetGroupedContainer {
                DynamicIslandNotifDuration.entries.forEachIndexed { idx, durationOpt ->
                    val selected = settings.dynamicIslandNotifDuration == durationOpt
                    IosInsetGroupedNavRow(
                        icon = if (selected) Icons.Outlined.Check else Icons.Outlined.Schedule,
                        title = if (isIndo) durationOpt.labelId else durationOpt.labelEn,
                        valueText = if (selected) (if (isIndo) "Aktif" else "Active") else null,
                        accentTint = if (selected) Color(0xFF34C759) else null,
                        showChevron = false,
                        showDivider = true,
                        onClick = {
                            onUpdateSettings { it.copy(dynamicIslandNotifDuration = durationOpt) }
                        },
                        testTag = "settings_island_notif_${durationOpt.code}"
                    )
                }
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = strings.settingsIslandTestNotifBtn,
                    valueText = if (isIndo) "Pratinjau" else "Preview",
                    onClick = onTestNotificationMorph,
                    showDivider = false,
                    testTag = "settings_test_island_morph_btn"
                )
            }
        }

        item {
            IosSectionHeader(strings.settingsIslandMaterialTitle)
            IosInsetGroupedContainer {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NoctyGlassChip(
                            selected = settings.dynamicIslandMaterial == DynamicIslandMaterial.OLED_BLACK,
                            label = strings.settingsIslandMaterialOled,
                            onClick = { onUpdateSettings { it.copy(dynamicIslandMaterial = DynamicIslandMaterial.OLED_BLACK) } }
                        )
                        NoctyGlassChip(
                            selected = settings.dynamicIslandMaterial == DynamicIslandMaterial.LIQUID_GLASS_BLUR,
                            label = strings.settingsIslandMaterialGlass,
                            onClick = { onUpdateSettings { it.copy(dynamicIslandMaterial = DynamicIslandMaterial.LIQUID_GLASS_BLUR) } }
                        )
                    }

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
                            .background(colors.pillBackground)
                            .border(1.dp, colors.glassBorderMid, CircleShape)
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
                                .border(1.dp, colors.glassBorderTop, CircleShape)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onUpdateSettings { it.copy(dynamicIslandOffsetX = (it.dynamicIslandOffsetX - 4).coerceIn(-120, 120)) }
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) { Text("-4px") }
                        OutlinedButton(
                            onClick = { onUpdateSettings { it.copy(dynamicIslandOffsetX = 0) } },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) { Text(strings.settingsIslandCalibrationReset) }
                        OutlinedButton(
                            onClick = {
                                onUpdateSettings { it.copy(dynamicIslandOffsetX = (it.dynamicIslandOffsetX + 4).coerceIn(-120, 120)) }
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) { Text("+4px") }
                    }
                }
            }
        }

        item {
            IosSectionHeader(strings.settingsLockStyleTitle)
            IosInsetGroupedContainer {
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.PhonelinkLock,
                    title = strings.settingsLockScreenWidget,
                    checked = settings.lockScreenWidgetEnabled && permSnapshot.notificationGranted,
                    badgeText = if (permSnapshot.notificationGranted) strings.permStatusAllowedBadge else strings.permStatusNeededBadge,
                    badgeGranted = permSnapshot.notificationGranted,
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
                    showDivider = true
                )
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.Subtitles,
                    title = if (isIndo) "Lirik di Layar Kunci" else "Lock Screen Synced Lyrics",
                    checked = settings.lockScreenLyricsEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(lockScreenLyricsEnabled = checked) }
                    },
                    showDivider = true,
                    testTag = "lock_screen_lyrics_toggle"
                )
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.BatteryChargingFull,
                    title = strings.settingsBackgroundKeepAlive,
                    checked = settings.backgroundKeepAlive && permSnapshot.batteryUnrestricted,
                    badgeText = if (permSnapshot.batteryUnrestricted) strings.permStatusAllowedBadge else strings.permStatusNeededBadge,
                    badgeGranted = permSnapshot.batteryUnrestricted,
                    onCheckedChange = { checked ->
                        if (checked && !permSnapshot.batteryUnrestricted) {
                            onUpdateSettings { it.copy(backgroundKeepAlive = true) }
                            PermissionCheckerHelper.openBatteryOptimizationPrompt(context)
                        } else {
                            onUpdateSettings { it.copy(backgroundKeepAlive = checked) }
                        }
                    },
                    showDivider = true
                )

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val isGlassLock = settings.lockScreenStyle == LockScreenStyle.GLASS_FROSTED
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .border(
                                width = if (isGlassLock) 2.dp else 1.dp,
                                color = if (isGlassLock) Color(0xFF34C759) else colors.glassBorderMid,
                                shape = RoundedCornerShape(24.dp)
                            )
                            .clickable { onUpdateSettings { it.copy(lockScreenStyle = LockScreenStyle.GLASS_FROSTED) } }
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
                            .clip(RoundedCornerShape(24.dp))
                            .border(
                                width = if (isFullArtLock) 2.dp else 1.dp,
                                color = if (isFullArtLock) Color(0xFF34C759) else colors.glassBorderMid,
                                shape = RoundedCornerShape(24.dp)
                            )
                            .clickable { onUpdateSettings { it.copy(lockScreenStyle = LockScreenStyle.FULL_ART_LIVE) } }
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
                            runCatching { context.startActivity(Intent(context, GlassLockScreenActivity::class.java)) }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.pillBackground,
                            contentColor = colors.textPrimary
                        ),
                        border = BorderStroke(1.dp, colors.glassBorderMid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_preview_lockscreen_button")
                    ) {
                        Icon(Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.settingsLockScreenPreview, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StorageAndUpdatesSubPage(
    cacheSizeMb: Double,
    deviceIslandInfo: DeviceIslandInfo,
    appUpdateChecking: Boolean,
    appUpdateInfo: AppUpdateInfo?,
    onScanLocalAudio: () -> Unit,
    onImportLocalAudio: (List<Uri>) -> Unit,
    onClearCache: () -> Unit,
    onCheckForAppUpdates: () -> Unit,
    onOpenLicenses: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    var cacheClearedBanner by remember { mutableStateOf(false) }
    var showChangelogDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onImportLocalAudio(uris)
    }

    val readAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onScanLocalAudio() else audioPicker.launch(arrayOf("audio/*"))
    }

    val hasAudioPermission = LocalAudioScanner.hasAudioScanPermission(context)
    val formattedCache = if (cacheSizeMb < 1.0) {
        "${(cacheSizeMb * 1024.0).roundToInt()} KB"
    } else {
        "%.1f MB".format(cacheSizeMb)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            IosSectionHeader(strings.settingsShieldTitle)
            IosInsetGroupedContainer {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                        Icon(Icons.Outlined.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.settingsShieldOpenBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        item {
            IosSectionHeader(strings.settingsSectionStorage)
            IosInsetGroupedContainer {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.settingsCacheUsed, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Text(formattedCache, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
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
                        Icon(Icons.Outlined.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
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
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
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
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.settingsClearCache, maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            IosSectionHeader(strings.settingsCheckUpdates)
            IosInsetGroupedContainer {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("NOCTY v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                text = when {
                                    appUpdateChecking -> strings.settingsCheckingUpdates
                                    appUpdateInfo == null -> "GitHub: imajeflix-png/Nocty-App"
                                    appUpdateInfo.isUpdateAvailable -> "${strings.settingsUpdateAvailable}: v${appUpdateInfo.latestVersion}"
                                    else -> strings.settingsUpToDate
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (appUpdateInfo?.isUpdateAvailable == true) NoctyPalette.SuccessMint else colors.textSecondary
                            )
                        }
                        if (appUpdateChecking) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = colors.textPrimary)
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
                            Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.settingsCheckUpdates, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (appUpdateInfo?.isUpdateAvailable == true) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(appUpdateInfo.downloadUrl)))
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.settingsDownloadUpdate, maxLines = 1)
                            }
                        }
                    }

                }
            }
        }

        item {
            IosSectionHeader(if (isIndo) "Tentang & Lisensi" else "About & Legal")
            IosInsetGroupedContainer {
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.Info,
                    title = strings.settingsAboutTitle,
                    valueText = "v${BuildConfig.VERSION_NAME}",
                    onClick = { showAboutDialog = true },
                    showDivider = true,
                    testTag = "settings_about_nocty_button"
                )
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.Description,
                    title = if (isIndo) "Lisensi Sumber Terbuka" else "Open-Source Licenses",
                    valueText = "Apache 2.0 / MIT",
                    onClick = onOpenLicenses,
                    showDivider = false,
                    testTag = "settings_row_open_source_licenses"
                )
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
                Text("${strings.settingsChangelogTitle} v${appUpdateInfo.latestVersion}", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                Text(appUpdateInfo.changelog.ifBlank { "Perbaikan stabilitas & performa Liquid Glass." }, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                OutlinedButton(
                    onClick = { showChangelogDialog = false },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(strings.close) }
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NoctyWaveLogo(size = 42.dp)
                    Column {
                        Text(strings.settingsAboutTitle, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                        Text("v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    }
                }
                Text(strings.settingsAboutDesc, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                Button(
                    onClick = { showAboutDialog = false },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(strings.close) }
            }
        }
    }
}
