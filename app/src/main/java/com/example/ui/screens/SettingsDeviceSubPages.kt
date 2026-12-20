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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.local.DownloadEntity
import com.example.data.local.LocalAudioScanner
import com.example.data.model.DynamicIslandMaterial
import com.example.data.model.DynamicIslandModel
import com.example.data.model.LockScreenStyle
import com.example.data.model.NoctySettingsState
import com.example.data.model.OfflineDownloadQuality
import com.example.data.model.OfflineStorageQuota
import com.example.data.model.Track
import com.example.data.model.TrackDownloadStatus
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.player.NoctyMediaCache
import com.example.system.ApkInstallStatus
import com.example.system.AppUpdateInfo
import com.example.system.DeviceCapabilityDetector
import com.example.system.DeviceIslandInfo
import com.example.system.InAppApkInstaller
import com.example.system.NoctyPermissionStatus
import com.example.system.PermissionCheckerHelper
import com.example.ui.components.FullArtLiveNotificationCard
import com.example.ui.components.GlassFrostedLockScreenCard
import com.example.ui.components.IosInsetGroupedContainer
import com.example.ui.components.IosInsetGroupedNavRow
import com.example.ui.components.IosInsetGroupedToggleRow
import com.example.ui.components.IosSectionHeader
import com.example.ui.components.NoctyCoverArt
import com.example.ui.components.NoctyWaveLogo
import com.example.ui.components.formatApkDownloadSizeText
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun DynamicIslandLockSubPage(
    settings: NoctySettingsState,
    currentTrack: Track?,
    deviceIslandInfo: DeviceIslandInfo,
    permSnapshot: NoctyPermissionStatus,
    onRefreshPermissions: () -> Unit,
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
            IosSectionHeader(if (isIndo) "Notifikasi Media Sistem" else "System Media Notification")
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
                    val badgeTint = if (deviceIslandInfo.hasNativeDynamicIsland) NoctyPalette.SuccessMint else colors.textPrimary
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
                    IosInsetGroupedNavRow(
                        icon = Icons.Outlined.NotificationsActive,
                        title = if (isIndo) "Uji Pil Header Dalam Aplikasi" else "Test In-App Header Alert",
                        valueText = if (isIndo) "Pratinjau" else "Preview",
                        onClick = onTestNotificationMorph,
                        showDivider = false,
                        testTag = "settings_test_island_morph_btn"
                    )
                }
            }
        }

        item {
            val overlayGranted = PermissionCheckerHelper.isOverlayPermissionGranted(context)
            IosSectionHeader(if (isIndo) "System Dynamic Island (Overlay)" else "System Dynamic Island (Overlay)")
            IosInsetGroupedContainer {
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = if (isIndo) "Dynamic Island Sistem" else "System Dynamic Island",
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
                    showDivider = true,
                    testTag = "settings_toggle_floating_island"
                )
                IosInsetGroupedNavRow(
                    icon = Icons.Outlined.PhonelinkLock,
                    title = if (isIndo) "Izin Tampil di Atas Aplikasi" else "Display Over Other Apps",
                    valueText = if (overlayGranted) {
                        if (isIndo) "Aktif" else "Granted"
                    } else {
                        if (isIndo) "Izinkan" else "Grant"
                    },
                    onClick = { PermissionCheckerHelper.openOverlayPermissionSettings(context) },
                    showDivider = true,
                    testTag = "settings_overlay_permission_btn"
                )

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isIndo) "Gaya & Material Kapsul" else "Capsule Style & Material",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            DynamicIslandMaterial.LIQUID_GLASS_BLUR to if (isIndo) "Liquid Glass" else "Liquid Glass",
                            DynamicIslandMaterial.OLED_BLACK to "OLED Black"
                        ).forEach { (mat, label) ->
                            val selected = settings.dynamicIslandMaterial == mat
                            Surface(
                                shape = CircleShape,
                                color = if (selected) NoctyPalette.CyanPrism.copy(alpha = 0.22f) else colors.pillBackground,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) NoctyPalette.CyanPrism else colors.glassBorderMid
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .clickable {
                                        onUpdateSettings { it.copy(dynamicIslandMaterial = mat) }
                                    }
                                    .testTag("settings_island_material_${mat.code}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) NoctyPalette.CyanPrism else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            DynamicIslandModel.CAPSULE to "Capsule",
                            DynamicIslandModel.MINI_LYRICS to if (isIndo) "Mini Lirik" else "Lyrics",
                            DynamicIslandModel.COMPACT_MINIMAL to if (isIndo) "Minimal" else "Minimal"
                        ).forEach { (model, label) ->
                            val selected = settings.dynamicIslandModel == model
                            Surface(
                                shape = CircleShape,
                                color = if (selected) Color.White.copy(alpha = 0.16f) else colors.pillBackground,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) Color.White.copy(alpha = 0.55f) else colors.glassBorderMid
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .clickable {
                                        onUpdateSettings { it.copy(dynamicIslandModel = model) }
                                    }
                                    .testTag("settings_island_model_${model.code}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) colors.textPrimary else colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = if (isIndo) "Ukuran Dynamic Island" else "Dynamic Island Size",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            0.86f to (if (isIndo) "Kecil" else "Small"),
                            1.00f to (if (isIndo) "Standar" else "Standard"),
                            1.16f to (if (isIndo) "Besar" else "Large")
                        ).forEach { (scaleVal, label) ->
                            val selected = abs(settings.dynamicIslandScale - scaleVal) < 0.05f
                            Surface(
                                shape = CircleShape,
                                color = if (selected) NoctyPalette.CyanPrism.copy(alpha = 0.22f) else colors.pillBackground,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) NoctyPalette.CyanPrism else colors.glassBorderMid
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .clickable {
                                        onUpdateSettings { it.copy(dynamicIslandScale = scaleVal) }
                                    }
                                    .testTag("settings_island_scale_${(scaleVal * 100).toInt()}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) NoctyPalette.CyanPrism else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isIndo) {
                                "Posisi Horizontal (${settings.dynamicIslandOffsetX}dp)"
                            } else {
                                "Horizontal Offset (${settings.dynamicIslandOffsetX}dp)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onUpdateSettings {
                                        it.copy(dynamicIslandOffsetX = (it.dynamicIslandOffsetX - 8).coerceIn(-180, 180))
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.testTag("settings_island_offset_left")
                            ) {
                                Text("-8")
                            }
                            OutlinedButton(
                                onClick = {
                                    onUpdateSettings {
                                        it.copy(
                                            dynamicIslandOffsetX = 0,
                                            dynamicIslandOffsetY = Int.MIN_VALUE
                                        )
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.testTag("settings_island_offset_reset")
                            ) {
                                Text("0")
                            }
                            OutlinedButton(
                                onClick = {
                                    onUpdateSettings {
                                        it.copy(dynamicIslandOffsetX = (it.dynamicIslandOffsetX + 8).coerceIn(-180, 180))
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.testTag("settings_island_offset_right")
                            ) {
                                Text("+8")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val yText = if (settings.dynamicIslandOffsetY == Int.MIN_VALUE) {
                            "Auto"
                        } else {
                            "${settings.dynamicIslandOffsetY}dp"
                        }
                        Text(
                            text = if (isIndo) "Posisi Vertikal ($yText)" else "Vertical Offset ($yText)",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onUpdateSettings {
                                        val base = if (it.dynamicIslandOffsetY == Int.MIN_VALUE) 36 else it.dynamicIslandOffsetY
                                        it.copy(dynamicIslandOffsetY = (base - 6).coerceIn(0, 420))
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.testTag("settings_island_offset_up")
                            ) {
                                Text("-6")
                            }
                            OutlinedButton(
                                onClick = {
                                    onUpdateSettings { it.copy(dynamicIslandOffsetY = Int.MIN_VALUE) }
                                },
                                shape = CircleShape,
                                modifier = Modifier.testTag("settings_island_offset_y_auto")
                            ) {
                                Text("Auto")
                            }
                            OutlinedButton(
                                onClick = {
                                    onUpdateSettings {
                                        val base = if (it.dynamicIslandOffsetY == Int.MIN_VALUE) 36 else it.dynamicIslandOffsetY
                                        it.copy(dynamicIslandOffsetY = (base + 6).coerceIn(0, 420))
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.testTag("settings_island_offset_down")
                            ) {
                                Text("+6")
                            }
                        }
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
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = if (isIndo) "Notifikasi Pembaruan & Blend" else "App Updates & Blend Alerts",
                    checked = settings.updateNotificationsEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(updateNotificationsEnabled = checked) }
                        if (checked && !permSnapshot.notificationGranted &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    showDivider = true,
                    testTag = "settings_toggle_update_notifs"
                )
                IosInsetGroupedToggleRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = if (isIndo) "Pengingat Streak Harian (Malam)" else "Daily Streak Reminder (Evening)",
                    checked = settings.streakReminderEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(streakReminderEnabled = checked) }
                        if (checked && !permSnapshot.notificationGranted &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    showDivider = true,
                    testTag = "settings_toggle_streak_notifs"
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
    settings: NoctySettingsState,
    downloadsState: Map<String, DownloadEntity>,
    cacheSizeMb: Double,
    deviceIslandInfo: DeviceIslandInfo,
    appUpdateChecking: Boolean,
    appUpdateInfo: AppUpdateInfo?,
    onUpdateSettings: ((NoctySettingsState) -> NoctySettingsState) -> Unit,
    onPlayOfflineTrack: (Track) -> Unit,
    onToggleDownloadPinned: (String) -> Unit,
    onDeleteDownload: (String) -> Unit,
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
    val apkInstallState by InAppApkInstaller.state.collectAsStateWithLifecycle()

    val completedOfflineTracks = remember(downloadsState) {
        downloadsState.values
            .filter { it.status == TrackDownloadStatus.COMPLETED.name }
            .sortedWith(
                compareByDescending<DownloadEntity> { it.isPinned }
                    .thenByDescending { it.lastPlayedAtMs }
                    .thenByDescending { it.updatedAtMs }
            )
    }
    val offlineBytesUsed = remember(completedOfflineTracks) {
        NoctyMediaCache.completedOfflineStorageBytes(completedOfflineTracks)
    }
    val usedMb = (offlineBytesUsed / (1024.0 * 1024.0))
    val usedFormatted = if (usedMb < 1.0 && offlineBytesUsed > 0L) {
        "${(offlineBytesUsed / 1024L).coerceAtLeast(1L)} KB"
    } else {
        "${usedMb.roundToInt()} MB"
    }
    val quota = settings.offlineStorageQuota
    val quotaLabel = if (isIndo) quota.labelId else quota.labelEn
    val trackCountText = if (isIndo) "${completedOfflineTracks.size} lagu" else "${completedOfflineTracks.size} songs"
    val quotaProgress = if (quota.limitBytes > 0L) {
        (offlineBytesUsed.toFloat() / quota.limitBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val isQuotaExceeded = quota.limitBytes > 0L && offlineBytesUsed > quota.limitBytes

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

        // Feature 1: Smart Codec Saver (Khusus Download Offline)
        item {
            IosSectionHeader(if (isIndo) "Kualitas Download Offline (Smart Codec Saver)" else "Offline Download Quality (Smart Codec Saver)")
            IosInsetGroupedContainer {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isIndo) {
                            "Terpisah dari kualitas streaming online. Hemat ruang hingga 60–70% dengan Opus ~48–64 kbps atau pilih otomatis ke stream terdekat."
                        } else {
                            "Independent from online streaming quality. Save up to 60–70% storage using Opus ~48–64 kbps with automatic nearest-stream fallback."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    OfflineDownloadQuality.entries.forEach { option ->
                        val selected = settings.offlineDownloadQuality == option
                        val titleText = if (isIndo) option.labelId else option.labelEn
                        val estimateText = if (isIndo) option.estimateId else option.estimateEn
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) NoctyPalette.LimeVolt.copy(alpha = 0.14f) else colors.glassSurface,
                            border = BorderStroke(
                                width = if (selected) 1.2.dp else 0.7.dp,
                                color = if (selected) NoctyPalette.LimeVolt else colors.glassBorderMid
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onUpdateSettings { it.copy(offlineDownloadQuality = option) }
                                }
                                .testTag("settings_offline_quality_${option.code}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = titleText,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isIndo) "Estimasi ukuran: $estimateText" else "Estimated size: $estimateText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = if (isIndo) "Dipilih" else "Selected",
                                        tint = NoctyPalette.LimeVolt,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Feature 2: Smart Storage Cap & Auto-Evict
        item {
            IosSectionHeader(if (isIndo) "Smart Storage Cap & Auto-Evict" else "Smart Storage Cap & Auto-Evict")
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
                        Text(
                            text = if (isIndo) "Kapasitas Offline Terpakai" else "Offline Storage Used",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                        Text(
                            text = "$usedFormatted / $quotaLabel • $trackCountText",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isQuotaExceeded) NoctyPalette.ErrorRose else colors.textPrimary,
                            modifier = Modifier.testTag("settings_offline_usage_label")
                        )
                    }

                    if (quota.limitBytes > 0L) {
                        LinearProgressIndicator(
                            progress = { quotaProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = if (isQuotaExceeded || quotaProgress > 0.9f) NoctyPalette.ErrorRose else NoctyPalette.LimeVolt,
                            trackColor = colors.glassBorderMid,
                            strokeCap = StrokeCap.Round
                        )
                    }

                    Text(
                        text = if (isIndo) "Batas Kuota Lagu Offline" else "Offline Quota Limit",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(OfflineStorageQuota.entries, key = { it.code }) { quotaOption ->
                            val selected = quota == quotaOption
                            Surface(
                                shape = CircleShape,
                                color = if (selected) NoctyPalette.LimeVolt.copy(alpha = 0.18f) else colors.glassSurface,
                                border = BorderStroke(
                                    width = if (selected) 1.2.dp else 0.7.dp,
                                    color = if (selected) NoctyPalette.LimeVolt else colors.glassBorderMid
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        onUpdateSettings { it.copy(offlineStorageQuota = quotaOption) }
                                    }
                                    .testTag("settings_offline_quota_${quotaOption.code}")
                            ) {
                                Text(
                                    text = if (isIndo) quotaOption.labelId else quotaOption.labelEn,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) NoctyPalette.LimeVolt else colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    IosInsetGroupedToggleRow(
                        icon = Icons.Outlined.DeleteOutline,
                        title = if (isIndo) "Auto-Hapus Pintar (> 30 hari)" else "Smart Auto-Evict (> 30 days)",
                        checked = settings.smartAutoEvictEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(smartAutoEvictEnabled = enabled) }
                        },
                        showDivider = false,
                        testTag = "settings_smart_auto_evict_toggle"
                    )
                    Text(
                        text = if (isIndo) {
                            "Otomatis menghapus file offline lama yang tidak dikunci saat tidak diputar > 30 hari atau melebihi kuota (LRU)."
                        } else {
                            "Automatically removes unpinned offline files unplayed for > 30 days or when exceeding quota (LRU)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )

                    // Daftar Lagu Offline + Pin / Kunci Offline
                    Text(
                        text = if (isIndo) "Daftar Lagu Offline (${completedOfflineTracks.size})" else "Offline Tracks (${completedOfflineTracks.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    if (completedOfflineTracks.isEmpty()) {
                        Text(
                            text = if (isIndo) {
                                "Belum ada lagu offline. Unduh lagu dari pemutar atau halaman Home agar tampil di sini dan bisa dikunci (Pin)."
                            } else {
                                "No offline tracks yet. Download a song to manage and pin it here."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            completedOfflineTracks.forEach { entity ->
                                val itemTrack = entity.toOfflineTrack()
                                val itemBytes = entity.localFilePath
                                    ?.let { java.io.File(it).takeIf { f -> f.exists() }?.length() }
                                    ?: entity.fileSizeBytes
                                val sizeText = "%.1f MB".format(itemBytes / (1024.0 * 1024.0))
                                val codecBadge = buildString {
                                    if (entity.codecLabel.isNotBlank()) append(entity.codecLabel)
                                    if (entity.bitrateKbps > 0) {
                                        if (isNotEmpty()) append(" ")
                                        append("${entity.bitrateKbps} kbps")
                                    }
                                    if (isNotEmpty()) append(" • ")
                                    append(sizeText)
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.glassSurface,
                                    border = BorderStroke(
                                        0.7.dp,
                                        if (entity.isPinned) NoctyPalette.LimeVolt.copy(alpha = 0.5f) else colors.glassBorderMid
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onPlayOfflineTrack(itemTrack) }
                                        .testTag("settings_offline_track_${entity.trackId}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        NoctyCoverArt(
                                            coverUrl = itemTrack.coverUrl,
                                            contentDescription = itemTrack.title,
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = itemTrack.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${itemTrack.artist} • $codecBadge",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = { onToggleDownloadPinned(entity.trackId) },
                                            modifier = Modifier.testTag("settings_offline_pin_${entity.trackId}")
                                        ) {
                                            Icon(
                                                imageVector = if (entity.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                                contentDescription = if (entity.isPinned) {
                                                    if (isIndo) "Lepas Kunci Offline" else "Unpin Offline Track"
                                                } else {
                                                    if (isIndo) "Pin / Kunci Offline" else "Pin / Lock Offline"
                                                },
                                                tint = if (entity.isPinned) NoctyPalette.LimeVolt else colors.textSecondary
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteDownload(entity.trackId) },
                                            modifier = Modifier.testTag("settings_offline_delete_${entity.trackId}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = if (isIndo) "Hapus Unduhan Offline" else "Delete Offline Download",
                                                tint = NoctyPalette.ErrorRose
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
                                    appUpdateInfo == null -> "GitHub: bikinkaryastudio/nocty-apk"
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
                            enabled = !appUpdateChecking && apkInstallState.status != ApkInstallStatus.DOWNLOADING,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_check_updates_button")
                        ) {
                            Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isIndo) "Cek Update" else "Check Update",
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        when {
                            apkInstallState.status == ApkInstallStatus.READY_TO_INSTALL -> {
                                Button(
                                    onClick = { InAppApkInstaller.installDownloadedApkIfAvailable(context) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NoctyPalette.SuccessMint,
                                        contentColor = Color.Black
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_install_update_button")
                                ) {
                                    Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isIndo) "Pasang" else "Install",
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                            apkInstallState.status == ApkInstallStatus.DOWNLOADING -> {
                                OutlinedButton(
                                    onClick = { InAppApkInstaller.cancelDownload(context) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_cancel_update_download_button")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isIndo) "Batal" else "Cancel",
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                            appUpdateInfo?.isUpdateAvailable == true -> {
                                OutlinedButton(
                                    onClick = { InAppApkInstaller.startUpdateFlow(context, appUpdateInfo) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_update_now_button")
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Update",
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }

                    if (apkInstallState.status == ApkInstallStatus.DOWNLOADING) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isIndo) "Mengunduh pembaruan..." else "Downloading update...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                                Text(
                                    text = formatApkDownloadSizeText(
                                        downloadedBytes = apkInstallState.downloadedBytes,
                                        totalBytes = apkInstallState.totalBytes,
                                        isIndonesian = isIndo
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NoctyPalette.CyanPrism
                                )
                            }
                            LinearProgressIndicator(
                                progress = { apkInstallState.progressPercent.coerceIn(0, 100) / 100f },
                                color = NoctyPalette.CyanPrism,
                                trackColor = Color.White.copy(alpha = 0.14f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                            )
                        }
                    } else if (apkInstallState.status == ApkInstallStatus.FAILED && !apkInstallState.errorMessage.isNullOrBlank()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = apkInstallState.errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = NoctyPalette.ErrorRose
                            )
                            if (apkInstallState.pendingApkUrl.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { InAppApkInstaller.retryDownload(context) },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_retry_update_download_button")
                                ) {
                                    Text(if (isIndo) "Lanjutkan Unduhan" else "Resume Download")
                                }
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
                if (appUpdateInfo.isUpdateAvailable) {
                    Button(
                        onClick = {
                            showChangelogDialog = false
                            InAppApkInstaller.startUpdateFlow(context, appUpdateInfo)
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("changelog_update_now_button")
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isIndo) "Update Sekarang" else "Update Now")
                    }
                }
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
