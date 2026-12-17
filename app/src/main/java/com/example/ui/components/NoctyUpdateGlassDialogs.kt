package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.system.ApkInstallStatus
import com.example.system.ApkInstallUiState
import com.example.system.AppUpdateInfo
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import java.util.Locale

/**
 * iOS Liquid Glass pop-up dialog announcing a new NOCTY release with spring entrance animation,
 * version badge, What's New changelog list, and "Update Sekarang" / "Nanti Saja" actions.
 */
@Composable
fun NoctyUpdateAvailableGlassDialog(
    updateInfo: AppUpdateInfo,
    isIndonesian: Boolean,
    hazeState: HazeState?,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit
) {
    val colors = NoctyTheme.colors
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateIn = true }

    Dialog(
        onDismissRequest = onLater,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedVisibility(
            visible = animateIn,
            enter = fadeIn() + scaleIn(
                initialScale = 0.88f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut() + scaleOut(targetScale = 0.92f)
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(30.dp),
                elevated = true,
                hazeState = hazeState,
                accentBorderColor = NoctyPalette.CyanPrism.copy(alpha = 0.55f),
                modifier = Modifier
                    .padding(horizontal = 22.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .testTag("nocty_update_glass_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(NoctyPalette.CyanPrism.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = "Update",
                                tint = NoctyPalette.CyanPrism,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = CircleShape,
                                color = NoctyPalette.SuccessMint.copy(alpha = 0.20f),
                                border = BorderStroke(0.8.dp, NoctyPalette.SuccessMint.copy(alpha = 0.50f))
                            ) {
                                Text(
                                    text = if (isIndonesian) {
                                        "NOCTY v${updateInfo.latestVersion} Tersedia"
                                    } else {
                                        "NOCTY v${updateInfo.latestVersion} Available"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = NoctyPalette.SuccessMint,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isIndonesian) "Pembaruan Aplikasi Siap" else "App Update Ready",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = if (colors.isDark) 0.06f else 0.35f))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = NoctyPalette.AuroraViolet,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isIndonesian) "Yang Baru (What's New)" else "What's New",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 170.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = updateInfo.changelog.ifBlank {
                                    "• Peningkatan performa & stabilitas pemutaran\n• Penyempurnaan tampilan Liquid Glass"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = colors.textSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onLater,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("update_dialog_later_button")
                        ) {
                            Text(
                                text = if (isIndonesian) "Nanti Saja" else "Later",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Button(
                            onClick = onUpdateNow,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (colors.isDark) Color.White else NoctyPalette.CyanPrism,
                                contentColor = if (colors.isDark) Color.Black else Color.White
                            ),
                            modifier = Modifier
                                .weight(1.3f)
                                .minimumInteractiveComponentSize()
                                .testTag("update_dialog_confirm_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isIndonesian) "Update Sekarang" else "Update Now",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Brief guide dialog prompting the user to allow "Install unknown apps" for NOCTY on Android 8.0+
 * so the in-app updater can install the downloaded APK cleanly in-place.
 */
@Composable
fun NoctyUnknownSourcesGuideDialog(
    targetVersion: String,
    isIndonesian: Boolean,
    hazeState: HazeState?,
    onOpenSettings: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = NoctyTheme.colors
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(28.dp),
            elevated = true,
            hazeState = hazeState,
            accentBorderColor = NoctyPalette.AuroraViolet.copy(alpha = 0.55f),
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .testTag("nocty_unknown_sources_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(NoctyPalette.AuroraViolet.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = NoctyPalette.AuroraViolet,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Text(
                        text = if (isIndonesian) "Izinkan Instalasi Pembaruan" else "Allow In-App Updates",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                }

                Text(
                    text = if (isIndonesian) {
                        "Untuk memasang NOCTY v$targetVersion langsung tanpa menghapus data atau membuka browser, aktifkan \"Izinkan dari sumber ini\" di Pengaturan Android, lalu kembali ke aplikasi. Unduhan akan otomatis berlanjut."
                    } else {
                        "To install NOCTY v$targetVersion directly without losing data or opening a browser, enable \"Allow from this source\" in Android Settings and return to the app. Download will resume automatically."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                    color = colors.textSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = onCancel,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("update_permission_cancel_button")
                    ) {
                        Text(
                            text = if (isIndonesian) "Batal" else "Cancel",
                            color = colors.textSecondary
                        )
                    }

                    Button(
                        onClick = onOpenSettings,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1.4f)
                            .minimumInteractiveComponentSize()
                            .testTag("update_permission_settings_button")
                    ) {
                        Text(
                            text = if (isIndonesian) "Buka Pengaturan Izin" else "Open Permission",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NoctyUpdateDownloadProgressModal(
    state: ApkInstallUiState,
    isIndonesian: Boolean,
    hazeState: HazeState?,
    onCancel: () -> Unit
) {
    if (state.status != ApkInstallStatus.DOWNLOADING) return

    val hasKnownTotal = state.totalBytes > 0L
    val rawProgress = if (hasKnownTotal) {
        (state.downloadedBytes.toFloat() / state.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "apkModalDownloadProgress"
    )
    val sizeText = remember(state.downloadedBytes, state.totalBytes, isIndonesian) {
        formatApkDownloadSizeText(
            downloadedBytes = state.downloadedBytes,
            totalBytes = state.totalBytes,
            isIndonesian = isIndonesian
        )
    }
    val perfFlags = NoctyTheme.performanceFlags
    val modalShape = RoundedCornerShape(24.dp)

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        val glassBackdropModifier = if (hazeState != null && perfFlags.hazeGlass) {
            Modifier.hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = Color(0xCC12141B),
                    tint = HazeTint(Color(0xD914161D)),
                    blurRadius = 28.dp,
                    noiseFactor = 0.04f
                )
            )
        } else {
            Modifier.background(Color(0xED14161D))
        }

        Surface(
            shape = modalShape,
            color = Color.Transparent,
            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.18f)),
            shadowElevation = 24.dp,
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .widthIn(min = 270.dp, max = 336.dp)
                .fillMaxWidth()
                .testTag("nocty_update_download_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(modalShape)
                    .then(glassBackdropModifier)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.10f),
                                Color.White.copy(alpha = 0.02f),
                                Color.Black.copy(alpha = 0.20f)
                            )
                        )
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = if (isIndonesian) "Mengunduh pembaruan" else "Downloading update",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_download_modal_title")
                    )

                    if (state.isResuming || state.isPartialPack) {
                        val subLabel = when {
                            state.isResuming && state.isPartialPack -> if (isIndonesian) {
                                "Melanjutkan paket pembaruan parsial..."
                            } else {
                                "Resuming partial update pack..."
                            }
                            state.isResuming -> if (isIndonesian) {
                                "Melanjutkan unduhan tersimpan..."
                            } else {
                                "Resuming saved download..."
                            }
                            else -> if (isIndonesian) {
                                "Paket pembaruan parsial"
                            } else {
                                "Partial update pack"
                            }
                        }
                        Text(
                            text = subLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = NoctyPalette.CyanPrism.copy(alpha = 0.90f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (hasKnownTotal) {
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.18f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .testTag("update_download_modal_progress")
                        )
                    } else {
                        LinearProgressIndicator(
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.18f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .testTag("update_download_modal_progress")
                        )
                    }

                    Text(
                        text = sizeText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_download_modal_size_text")
                    )
                }

                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = Color.White.copy(alpha = 0.14f)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable(onClick = onCancel)
                        .testTag("update_download_cancel_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isIndonesian) "Batal" else "Cancel",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

internal fun formatApkDownloadSizeText(
    downloadedBytes: Long,
    totalBytes: Long,
    isIndonesian: Boolean
): String {
    val idLocale = Locale.forLanguageTag("id-ID")
    val mbDivisor = 1024.0 * 1024.0
    val dlMb = (downloadedBytes.coerceAtLeast(0L).toDouble()) / mbDivisor
    return if (totalBytes > 0L) {
        val totalMb = totalBytes.toDouble() / mbDivisor
        if (isIndonesian) {
            String.format(idLocale, "%.1f dari %.1f MB", dlMb, totalMb)
        } else {
            String.format(Locale.US, "%.1f of %.1f MB", dlMb, totalMb)
        }
    } else if (downloadedBytes > 0L) {
        if (isIndonesian) {
            String.format(idLocale, "%.1f MB", dlMb)
        } else {
            String.format(Locale.US, "%.1f MB", dlMb)
        }
    } else {
        if (isIndonesian) "Menghitung ukuran..." else "Calculating size..."
    }
}

/**
 * Non-blocking thin Liquid Glass banner shown after download completes (Ready to Install)
 * or if a network failure occurred, while active downloads display [NoctyUpdateDownloadProgressModal].
 */
@Composable
fun NoctyUpdateDownloadProgressBanner(
    state: ApkInstallUiState,
    isIndonesian: Boolean,
    hazeState: HazeState?,
    onInstallNow: () -> Unit,
    onRetry: () -> Unit = {},
    onCancelOrDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = state.status == ApkInstallStatus.READY_TO_INSTALL ||
        state.status == ApkInstallStatus.FAILED
    val colors = NoctyTheme.colors
    val animatedProgress by animateFloatAsState(
        targetValue = (state.progressPercent.coerceIn(0, 100)) / 100f,
        label = "apkDownloadProgress"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        val borderColor = when (state.status) {
            ApkInstallStatus.READY_TO_INSTALL -> NoctyPalette.SuccessMint.copy(alpha = 0.65f)
            ApkInstallStatus.FAILED -> NoctyPalette.ErrorRose.copy(alpha = 0.65f)
            else -> NoctyPalette.CyanPrism.copy(alpha = 0.55f)
        }

        LiquidGlassSurface(
            shape = RoundedCornerShape(18.dp),
            elevated = true,
            hazeState = hazeState,
            accentBorderColor = borderColor,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("in_app_update_progress_banner")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = when (state.status) {
                                ApkInstallStatus.READY_TO_INSTALL -> Icons.Rounded.CheckCircle
                                ApkInstallStatus.FAILED -> Icons.Rounded.ErrorOutline
                                else -> Icons.Rounded.Download
                            },
                            contentDescription = null,
                            tint = when (state.status) {
                                ApkInstallStatus.READY_TO_INSTALL -> NoctyPalette.SuccessMint
                                ApkInstallStatus.FAILED -> NoctyPalette.ErrorRose
                                else -> NoctyPalette.CyanPrism
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when (state.status) {
                                ApkInstallStatus.DOWNLOADING -> if (isIndonesian) {
                                    "Mengunduh NOCTY v${state.targetVersion} • ${state.progressPercent}%"
                                } else {
                                    "Downloading NOCTY v${state.targetVersion} • ${state.progressPercent}%"
                                }
                                ApkInstallStatus.READY_TO_INSTALL -> if (isIndonesian) {
                                    "NOCTY v${state.targetVersion} siap dipasang"
                                } else {
                                    "NOCTY v${state.targetVersion} ready to install"
                                }
                                ApkInstallStatus.FAILED -> state.errorMessage
                                    ?: (if (isIndonesian) "Unduhan gagal" else "Download failed")
                                else -> ""
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (state.status == ApkInstallStatus.READY_TO_INSTALL) {
                            Surface(
                                shape = CircleShape,
                                color = NoctyPalette.SuccessMint.copy(alpha = 0.24f),
                                border = BorderStroke(0.8.dp, NoctyPalette.SuccessMint.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(onClick = onInstallNow)
                                    .testTag("in_app_update_install_now_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.InstallMobile,
                                        contentDescription = null,
                                        tint = NoctyPalette.SuccessMint,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (isIndonesian) "Pasang" else "Install",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        } else if (state.status == ApkInstallStatus.FAILED && state.pendingApkUrl.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = NoctyPalette.CyanPrism.copy(alpha = 0.22f),
                                border = BorderStroke(0.8.dp, NoctyPalette.CyanPrism.copy(alpha = 0.60f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(onClick = onRetry)
                                    .testTag("in_app_update_retry_pill")
                            ) {
                                Text(
                                    text = if (isIndonesian) "Lanjutkan" else "Retry",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .clickable(onClick = onCancelOrDismiss)
                                .testTag("in_app_update_banner_close"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (isIndonesian) "Tutup" else "Close",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                if (state.status == ApkInstallStatus.DOWNLOADING) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        color = NoctyPalette.CyanPrism,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }
    }
}
