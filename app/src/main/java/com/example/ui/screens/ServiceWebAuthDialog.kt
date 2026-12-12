package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.ConnectedMusicService
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage

/**
 * Non-WebView guidance dialog displayed if a user attempts OAuth before SPOTIFY_CLIENT_ID is configured,
 * routing immediately into Instant Link Sync mode without any blank WebView screens.
 */
@Composable
fun ServiceInstantSyncGuideDialog(
    service: ConnectedMusicService,
    onActivateInstantLinkSync: () -> Unit,
    onDismiss: () -> Unit
) {
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    val accent = if (service == ConnectedMusicService.SPOTIFY) Color(0xFF1DB954) else Color(0xFFFF3B5C)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xF5131620),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
            modifier = Modifier.testTag("service_instant_sync_guide_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isIndo) "Mode Sinkronisasi Link Instan" else "Instant Link Sync Mode",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Text(
                    text = if (isIndo) {
                        "Login OAuth 1-ketukan ${service.title} membutuhkan SPOTIFY_CLIENT_ID di Secrets panel. Tanpa menunggu, kamu tetap bisa menyinkronkan seluruh playlist publik & 100+ lagu lewat Mode Link Instan:"
                    } else {
                        "1-tap OAuth for ${service.title} requires SPOTIFY_CLIENT_ID in the Secrets panel. You can still sync full public playlists & 100+ tracks right now with Instant Link Sync:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = if (isIndo) {
                            "• Tempel link Profil (open.spotify.com/user/...) untuk menarik semua playlist publik\n• Atau tempel link Playlist (open.spotify.com/playlist/...) untuk menarik 100+ lagu otomatis"
                        } else {
                            "• Paste a Profile link (open.spotify.com/user/...) to fetch all public playlists\n• Or paste a Playlist link (open.spotify.com/playlist/...) to import 100+ tracks"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Button(
                    onClick = onActivateInstantLinkSync,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF0A0D14)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("activate_instant_link_sync_btn")
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isIndo) "Aktifkan Sinkronisasi Link Instan" else "Open Instant Link Sync",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
