package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InAppNotificationItem
import com.example.data.model.NoctyNotificationType
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoctyNotificationCenterSheet(
    notifications: List<InAppNotificationItem>,
    dmUnreadCount: Int,
    onMarkAllRead: () -> Unit,
    onOpenDm: () -> Unit,
    onFollowBack: (InAppNotificationItem) -> Unit,
    onPlayTrack: (InAppNotificationItem) -> Unit,
    onOpenNotificationTarget: (InAppNotificationItem) -> Unit,
    onDismiss: () -> Unit
) {
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    val colors = NoctyTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xF513141B) else Color(0xFAF4F6FC),
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = null,
                        tint = NoctyPalette.CyanPrism
                    )
                    Text(
                        text = if (isIndo) "Pusat Notifikasi" else "Notification Center",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
                TextButton(
                    onClick = onMarkAllRead,
                    modifier = Modifier.testTag("notif_mark_all_read_button")
                ) {
                    Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isIndo) "Tandai dibaca" else "Mark read")
                }
            }

            // Direct DM Mutual shortcut bar
            LiquidGlassSurface(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onDismiss()
                        onOpenDm()
                    }
                    .testTag("notif_open_dm_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(NoctyPalette.AuroraViolet.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MarkChatUnread,
                            contentDescription = null,
                            tint = NoctyPalette.CyanPrism,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isIndo) "Nocty DM Mutual" else "Mutual Friends DM",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (dmUnreadCount > 0) {
                                if (isIndo) "$dmUnreadCount pesan baru & titipan lagu" else "$dmUnreadCount unread messages & songs"
                            } else {
                                if (isIndo) "Ketuk untuk buka obrolan & titip lagu" else "Tap to open chat & share songs"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    if (dmUnreadCount > 0) {
                        Surface(shape = CircleShape, color = Color(0xFFFF3B30)) {
                            Text(
                                text = dmUnreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (notifications.isEmpty()) {
                LiquidGlassSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isIndo) {
                            "Belum ada notifikasi baru. Mulai ikuti teman di tab Sosial!"
                        } else {
                            "No notifications yet. Follow friends in the Social tab!"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 18.dp)
                ) {
                    items(notifications, key = { it.id }) { item ->
                        val (icon, tint) = when (item.type) {
                            NoctyNotificationType.NEW_FOLLOWER -> Icons.Rounded.PersonAdd to NoctyPalette.CyanPrism
                            NoctyNotificationType.SEND_SONG -> Icons.AutoMirrored.Rounded.Send to NoctyPalette.SuccessMint
                            NoctyNotificationType.TWIN_INVITE -> Icons.Rounded.GroupAdd to NoctyPalette.AuroraViolet
                            NoctyNotificationType.APP_UPDATE -> Icons.Rounded.SystemUpdate to NoctyPalette.WarmAmberGlow
                            NoctyNotificationType.BLEND_UPDATE -> Icons.Rounded.AutoAwesome to NoctyPalette.CyanPrism
                            NoctyNotificationType.STREAK_REMINDER -> Icons.Rounded.LocalFireDepartment to NoctyPalette.WarmAmberGlow
                        }

                        LiquidGlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenNotificationTarget(item) }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(tint.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (!item.isRead) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(NoctyPalette.CyanPrism)
                                                )
                                            }
                                            Text(
                                                text = formatSocialRelativeTime(item.createdAtMs, isIndo),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textMuted
                                            )
                                        }
                                        Text(
                                            text = item.body,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }

                                when (item.type) {
                                    NoctyNotificationType.NEW_FOLLOWER -> {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onFollowBack(item) },
                                                enabled = !item.actionTaken,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (item.actionTaken) Color.White.copy(alpha = 0.12f) else NoctyPalette.CyanPrism,
                                                    contentColor = if (item.actionTaken) colors.textSecondary else Color.Black
                                                ),
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = if (item.actionTaken) Icons.Rounded.Check else Icons.Rounded.PersonAdd,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    if (item.actionTaken) {
                                                        if (isIndo) "Sudah Mengikuti" else "Following"
                                                    } else {
                                                        "Follow Back"
                                                    }
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { onOpenNotificationTarget(item) },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Text(if (isIndo) "Lihat Profil" else "View Profile")
                                            }
                                        }
                                    }

                                    NoctyNotificationType.SEND_SONG -> {
                                        if (item.attachedTrack != null) {
                                            Button(
                                                onClick = { onPlayTrack(item) },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (isIndo) "Putar Sekarang" else "Play Now")
                                            }
                                        }
                                    }

                                    NoctyNotificationType.TWIN_INVITE -> {
                                        Button(
                                            onClick = { onOpenNotificationTarget(item) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isIndo) "Gabung Twin" else "Join Twin")
                                        }
                                    }

                                    else -> Unit
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun formatSocialRelativeTime(timestampMs: Long, isIndonesian: Boolean): String {
    val diffMin = ((System.currentTimeMillis() - timestampMs) / 60_000L).coerceAtLeast(1L)
    return when {
        diffMin < 60L -> if (isIndonesian) "${diffMin}m" else "${diffMin}m"
        diffMin < 1440L -> if (isIndonesian) "${diffMin / 60L}j" else "${diffMin / 60L}h"
        else -> if (isIndonesian) "${diffMin / 1440L}h" else "${diffMin / 1440L}d"
    }
}
