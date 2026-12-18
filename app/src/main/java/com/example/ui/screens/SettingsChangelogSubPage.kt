package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.IosInsetGroupedContainer
import com.example.ui.components.IosSectionHeader
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyFontFamily
import com.example.ui.theme.NoctyTheme

private enum class ChangelogTagType(
    val labelId: String,
    val labelEn: String,
    val accentColor: Color
) {
    FEATURE("Fitur Baru", "New Feature", Color(0xFF007AFF)),
    UI_MOTION("Animasi & UI", "UI & Motion", Color(0xFFBF5AF2)),
    PERFORMANCE("Performa", "Performance", Color(0xFFFF9F0A)),
    FIX("Perbaikan Bug", "Bug Fixes", Color(0xFF34C759))
}

private data class ChangelogReleaseNote(
    val version: String,
    val dateLabel: String,
    val headlineId: String,
    val headlineEn: String,
    val isLatest: Boolean = false,
    val entries: List<Pair<ChangelogTagType, Pair<String, String>>>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsChangelogSubPage(
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val colors = NoctyTheme.colors

    val releases = remember {
        listOf(
            ChangelogReleaseNote(
                version = "v1.5.6",
                dateLabel = "Desember 2026",
                headlineId = "Diagnostik Error Audio, Keamanan Thread Main Looper & Stabilitas OPUS 48 kHz",
                headlineEn = "Audio Error Diagnostics, Main Looper Thread Safety & OPUS 48 kHz Stability",
                isLatest = true,
                entries = listOf(
                    ChangelogTagType.FEATURE to (
                        "Penampilan detail log error pemutar audio secara langsung (errorCodeName | Exception: message) di layar Now Playing untuk memudahkan diagnosis cepat" to
                            "Displayed direct audio playback error diagnostics (errorCodeName | Exception: message) on Now Playing screen"
                        ),
                    ChangelogTagType.FIX to (
                        "Penanganan keamanan thread (Main Thread) pada kontrol pemutar audio ExoPlayer / MediaController untuk mencegah error ERROR_CODE_FAILED_RUNTIME_CHECK" to
                            "Enforced Main Thread safety across all ExoPlayer and MediaController operations to prevent ERROR_CODE_FAILED_RUNTIME_CHECK"
                        ),
                    ChangelogTagType.PERFORMANCE to (
                        "Bypass sementara TeeAudioProcessor dan efek hardware DSP (Equalizer, BassBoost, PresetReverb, LoudnessEnhancer) saat memutar stream OPUS 48 kHz guna memastikan stabilitas audio" to
                            "Safely bypassed TeeAudioProcessor and hardware DSP effects during OPUS 48 kHz playback for complete audio stability"
                        ),
                    ChangelogTagType.FIX to (
                        "Penghapusan pembungkus teks statis \"Gagal memutar (\" agar pesan exception asli tidak terpotong di layar" to
                            "Removed static error prefix wrapper so raw exception messages fit completely on screen"
                        )
                )
            ),
            ChangelogReleaseNote(
                version = "v1.5.5",
                dateLabel = "Desember 2026",
                headlineId = "Perbaikan Unduhan Updater, Notifikasi Rilis Real-Time 15m & Tombol Pengaturan Rapi",
                headlineEn = "Updater Download Fix, 15m Real-Time Update Alerts & Clean Settings Buttons",
                isLatest = false,
                entries = listOf(
                    ChangelogTagType.FIX to (
                        "Perbaikan unduhan In-App Updater (dukungan redirect GitHub Releases, pembersihan cache .apk/.part korup otomatis, validasi ukuran terhadap asset.size & magic header ZIP PK\\x03\\x04, serta pesan error detail)" to
                            "Fixed In-App Updater downloads (GitHub Releases redirect support, automatic corrupt .apk/.part cleanup, asset.size & ZIP PK\\x03\\x04 validation, and detailed errors)"
                        ),
                    ChangelogTagType.FEATURE to (
                        "Notifikasi pembaruan otomatis real-time saat aplikasi dibuka (ON_RESUME) dan berkala tiap 15 menit via WorkManager, lengkap dengan deduplikasi lastNotifiedVersionCode dan deep link nocty://update-prompt ke Penyimpanan & Pembaruan" to
                            "Added real-time ON_RESUME and 15-minute WorkManager update alerts with lastNotifiedVersionCode deduplication and nocty://update-prompt deep linking"
                        ),
                    ChangelogTagType.UI_MOTION to (
                        "Perbaikan label tombol aksi pada kartu pembaruan di Pengaturan (Cek Update, Update, Pasang, Batal) agar tampil utuh tanpa terpotong" to
                            "Fixed Settings update card action button labels (Check Update, Update, Install, Cancel) so they fit cleanly without truncation"
                        )
                )
            ),
            ChangelogReleaseNote(
                version = "v1.5.4",
                dateLabel = "Desember 2026",
                headlineId = "Stabilitas Audio 8s, Seek Bar Bersih, Menu Konteks iOS & Updater Resumable",
                headlineEn = "8s Audio Fallback, Clean Seek Bars, iOS Context Menu & Resumable Updater",
                isLatest = false,
                entries = listOf(
                    ChangelogTagType.FIX to (
                        "Perbaikan pemutar audio yang tertahan di \"Menghubungkan jalur audio...\" (timeout 8 detik, rotasi fallback berurutan, rolling buffer, dan pesan error jelas)" to
                            "Fixed audio player stuck on connecting (8s strict timeouts, sequential fallback rotation, rolling buffer, and clear error reporting)"
                        ),
                    ChangelogTagType.UI_MOTION to (
                        "Penghapusan total efek gelombang (wave) di seluruh seek bar pemutar dan layar kunci" to
                            "Removed wave animations across all player and lock screen seek bars"
                        ),
                    ChangelogTagType.FEATURE to (
                        "Pengembalian menu pengaturan Dynamic Island (toggle, ukuran, posisi, dan mode) di halaman Pengaturan" to
                            "Restored Dynamic Island settings controls (toggle, scale, position, and mode) in main Settings"
                        ),
                    ChangelogTagType.FEATURE to (
                        "Menu konteks tekan lama ala iOS pada hasil pencarian serta perbaikan tampilan durasi lagu asli" to
                            "Added iOS-style long-press context menu on Search results and accurate track durations"
                        ),
                    ChangelogTagType.PERFORMANCE to (
                        "Peningkatan In-App Updater dengan unduhan APK parsial/resumable (HTTP Range) dan verifikasi SHA-256" to
                            "Upgraded In-App Updater with resumable HTTP Range partial downloads and SHA-256 verification"
                        )
                )
            ),
            ChangelogReleaseNote(
                version = "v1.5.0",
                dateLabel = "Desember 2026",
                headlineId = "Katalog Live Otomatis, Tab Cari, Kanvas Depth Collage 9:16 & Roast Spontan",
                headlineEn = "Live Auto-Updating Catalog, Search Tab, 9:16 Depth Collage & Spontaneous Taste Roast",
                isLatest = false,
                entries = listOf(
                    ChangelogTagType.FEATURE to (
                        "Live Full-Catalog & Auto-Updating Charts Engine (Apple RSS real-time + cache 3 jam + Pull-to-Refresh + multi-sumber iTunes/Piped/Invidious 350ms)" to
                            "Live Full-Catalog & Auto-Updating Charts Engine (Real-time Apple RSS + 3h cache + Pull-to-Refresh + multi-source 350ms search)"
                        ),
                    ChangelogTagType.UI_MOTION to (
                        "Tab Cari dikembalikan di Navbar 66dp bebas-tumpuk bersama kapsul Bubble Kaca Polos & Docked Mini Player" to
                            "Restored Search tab in clean 66dp Morphing Navbar with Frosted Bubble & Docked Mini Player"
                        ),
                    ChangelogTagType.FEATURE to (
                        "Kanvas Depth Collage Studio 9:16 autentik dengan 4 kartu pemutar musik miring 3D + potongan subjek AI di lapisan depan" to
                            "Authentic 9:16 3D Depth Collage Studio with 4 tilted glass player cards & ML Kit foreground cutout layer"
                        ),
                    ChangelogTagType.FEATURE to (
                        "Roast Selera Musik Spontan: Siaran Malam Radio DJ, Dynamic Island Live Reaction 4 detik & Mode Nocty Snitch di DM/Twin (ekspor 9:16)" to
                            "Spontaneous Taste Roast: Radio DJ Broadcast, 4s Dynamic Island Live Reaction & Nocty Snitch Mode in DM/Twin (9:16 export)"
                        ),
                    ChangelogTagType.PERFORMANCE to (
                        "APK Universal Ramping (~28–34 MB) mendukung HP 64-bit, 32-bit, & emulator via R8 Shrinking & Performa 9-Efek" to
                            "Slim Universal APK (~28–34 MB) supporting 64-bit, 32-bit & emulators via R8 Shrinking & 9-Effect Performance panel"
                        ),
                    ChangelogTagType.FIX to (
                        "Perbaikan 'Menghubungkan jalur audio' via browser User-Agent standar & timeout 4 detik antar-mirror server media" to
                            "Fixed stalled audio connecting bug via standard browser User-Agent & 4-second rapid mirror fallback"
                        )
                )
            ),
            ChangelogReleaseNote(
                version = "v1.4.0",
                dateLabel = "November 2026",
                headlineId = "Pembenahan UI Light Mode, Ikon Squircle 3D & Mesin Automix DJ",
                headlineEn = "Light Mode Contrast Polish, 3D Squircle Icons & DJ Automix Engine",
                entries = listOf(
                    ChangelogTagType.UI_MOTION to (
                        "Kontras pil tema terang & antarmuka Pengaturan iOS Inset Grouped" to
                            "High-contrast Light Mode pill chips & Apple iOS Inset Grouped Settings"
                        ),
                    ChangelogTagType.FEATURE to (
                        "Impor Playlist Spotify & YouTube Music via link publik + Chrome Custom Tabs" to
                            "Spotify & YouTube Music Playlist URL Auto-Matcher + Chrome Custom Tabs login"
                        ),
                    ChangelogTagType.FIX to (
                        "Stabilitas MediaController startup & pemutaran audio latar belakang tanpa putus" to
                            "Hardened MediaController startup & uninterrupted background playback"
                        )
                )
            ),
            ChangelogReleaseNote(
                version = "v1.3.0",
                dateLabel = "Oktober 2026",
                headlineId = "Nocty Studio Grouped Menu, Sosial DM & Audio DJ Automix",
                headlineEn = "Nocty Studio Grouped Menu, Mutual DM & DJ Automix",
                entries = listOf(
                    ChangelogTagType.FEATURE to (
                        "Nocty DM ruang obrolan teman, bagikan kartu lagu & kutipan lirik langsung" to
                            "Nocty DM mutual chat room with inline track & lyric quote sharing"
                        ),
                    ChangelogTagType.FEATURE to (
                        "Depth Collage Studio 3D (ML Kit) & Video Lyric Karaoke Studio 9:16 MP4" to
                            "Depth Collage Studio 3D (ML Kit) & 9:16 MP4 Video Lyric Karaoke Studio"
                        ),
                    ChangelogTagType.UI_MOTION to (
                        "Navigasi Nocty Studio model iOS grouped cards yang lebih lapang" to
                            "Spacious iOS grouped hub layout inside Nocty Studio"
                        )
                )
            ),
            ChangelogReleaseNote(
                version = "v1.2.0",
                dateLabel = "September 2026",
                headlineId = "Slip Nocty Struk Musik 9:16, Maskot Critters & Twin Lounge",
                headlineEn = "Slip Nocty 9:16 Music Receipt, Critters Mascots & Twin Lounge",
                entries = listOf(
                    ChangelogTagType.FEATURE to (
                        "Ekspor struk musik HD 1080x1920 ke Galeri & Instagram Story" to
                            "Export HD 1080x1920 music receipts to Gallery & Story"
                        ),
                    ChangelogTagType.FEATURE to (
                        "Ruang dengar bareng Nocty Twin Lounge real-time + Kapsul Vinyl Critters" to
                            "Real-time Nocty Twin Lounge co-listening + Vinyl Capsule Critters"
                        )
                )
            ),
            ChangelogReleaseNote(
                version = "v1.0.0",
                dateLabel = "Agustus 2026",
                headlineId = "Peluncuran Perdana NOCTY Liquid Glass Audio",
                headlineEn = "NOCTY Liquid Glass Audio Initial Release",
                entries = listOf(
                    ChangelogTagType.UI_MOTION to (
                        "Estetika kaca cair Apple iOS 26 dengan Palette dinamis dari sampul album" to
                            "Apple iOS 26 Liquid Glass aesthetic with dynamic album cover Palette glow"
                        ),
                    ChangelogTagType.PERFORMANCE to (
                        "Equalizer 5-Band perangkat keras, Pitch-Lock, dan Lirik Sinkron LRCLIB" to
                            "Hardware 5-Band Equalizer, Pitch-Lock & LRCLIB synced lyrics"
                        )
                )
            )
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_changelog_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LiquidGlassSurface(
                shape = RoundedCornerShape(22.dp),
                elevated = true,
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
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF007AFF).copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NewReleases,
                            contentDescription = null,
                            tint = Color(0xFF007AFF),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isIndo) "Catatan Pembaruan NOCTY" else "NOCTY Release Notes",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = NoctyFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (isIndo) {
                                "Riwayat fitur baru, optimasi performa, dan perbaikan tiap versi."
                            } else {
                                "History of new features, performance tuning, and fixes per release."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }

        itemsIndexed(releases, key = { _, rel -> rel.version }) { _, release ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = release.version,
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        if (release.isLatest) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF34C759).copy(alpha = 0.18f),
                                border = BorderStroke(0.8.dp, Color(0xFF34C759).copy(alpha = 0.50f))
                            ) {
                                Text(
                                    text = if (isIndo) "Terbaru" else "Latest",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF34C759),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = release.dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }

                IosInsetGroupedContainer {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isIndo) release.headlineId else release.headlineEn,
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = NoctyFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )

                        val tags = release.entries.map { it.first }.distinct()
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            tags.forEach { tag ->
                                Surface(
                                    shape = CircleShape,
                                    color = tag.accentColor.copy(alpha = 0.14f),
                                    border = BorderStroke(0.7.dp, tag.accentColor.copy(alpha = 0.40f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            imageVector = when (tag) {
                                                ChangelogTagType.FEATURE -> Icons.Outlined.AutoAwesome
                                                ChangelogTagType.UI_MOTION -> Icons.Outlined.NewReleases
                                                ChangelogTagType.PERFORMANCE -> Icons.Outlined.Bolt
                                                ChangelogTagType.FIX -> Icons.Outlined.Build
                                            },
                                            contentDescription = null,
                                            tint = tag.accentColor,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = if (isIndo) tag.labelId else tag.labelEn,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tag.accentColor
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = colors.glassBorderMid.copy(alpha = 0.45f)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            release.entries.forEach { (tag, textPair) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(tag.accentColor)
                                    )
                                    Text(
                                        text = if (isIndo) textPair.first else textPair.second,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            IosSectionHeader("NOCTY Engine")
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
