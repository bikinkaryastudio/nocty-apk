package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PlayEventEntity
import com.example.data.model.DmFriendThread
import com.example.data.model.RecapSummary
import com.example.data.model.RecentTrackEntry
import com.example.data.model.Track
import com.example.data.model.UserProfile
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyCoverArt
import com.example.ui.components.NoctyGlassChip
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import kotlinx.coroutines.launch

@Composable
fun StudioWeeklyAuraTab(
    profile: UserProfile,
    recapSummary: RecapSummary,
    playEvents: List<PlayEventEntity>,
    recentEntries: List<RecentTrackEntry>,
    favoriteTracks: List<Track>,
    fallbackPool: List<Track>,
    onPlayTrack: (Track) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isExporting by remember { mutableStateOf(false) }

    val report = remember(profile, recapSummary, playEvents, recentEntries, favoriteTracks, isIndo) {
        buildWeeklyAuraReport(
            profile = profile,
            recapSummary = recapSummary,
            playEvents = playEvents,
            recentEntries = recentEntries,
            favoriteTracks = favoriteTracks,
            fallbackPool = fallbackPool,
            isIndonesian = isIndo
        )
    }

    val auraColors = remember(report.colorStops) { report.colorStops.map { Color(it) } }
    val pulseTransition = rememberInfiniteTransition(label = "auraOrb")
    val orbShift by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing), RepeatMode.Reverse),
        label = "orbShift"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 9:16 Story Card Preview
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .aspectRatio(9f / 16f)
                    .clip(RoundedCornerShape(30.dp))
                    .background(Brush.linearGradient(auraColors))
                    .border(1.2.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(30.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(size.width * (0.28f + 0.45f * orbShift), size.height * 0.22f),
                            radius = size.width * 0.6f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(auraColors.last().copy(alpha = 0.45f), Color.Transparent),
                            center = Offset(size.width * (0.75f - 0.3f * orbShift), size.height * 0.72f),
                            radius = size.width * 0.55f
                        )
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Spa, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(
                                text = "WEEKLY AURA · @${profile.username}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = report.auraName,
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp, lineHeight = 34.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = report.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }

                    // 7-day listening breakdown
                    val maxBar = (report.dailyMinutes.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.24f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isIndo) "7 Hari Terakhir" else "Past 7 Days",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "${report.weeklyMinutes} ${if (isIndo) "mnt" else "min"}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                report.dailyMinutes.forEach { (day, mins) ->
                                    val fraction = (mins.toFloat() / maxBar).coerceIn(0.16f, 1f)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom,
                                        modifier = Modifier.fillMaxHeight()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(16.dp)
                                                .weight(1f, fill = true),
                                            contentAlignment = Alignment.BottomCenter
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .fillMaxHeight(fraction)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.92f))
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Text(
                                            text = day,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = Color.White.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Key highlights footer
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.Black.copy(alpha = 0.34f),
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                AuraStatMini(
                                    label = if (isIndo) "Jam Puncak" else "Peak Hour",
                                    value = report.peakHourLabel
                                )
                                AuraStatMini(
                                    label = "Mood",
                                    value = report.topMood
                                )
                                AuraStatMini(
                                    label = "Night Owl",
                                    value = "${report.nightOwlPct}%"
                                )
                            }
                            Text(
                                text = "${if (isIndo) "Artis Teratas" else "Top Artist"}: ${report.topArtist}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Action row: Save HD + Share 9:16 Story
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    enabled = !isExporting,
                    onClick = {
                        scope.launch {
                            isExporting = true
                            val bmp = renderWeeklyAuraBitmap9x16(context, report, profile.username)
                            val ok = saveSocialCardBitmapToGallery(context, "NOCTY_Aura", bmp)
                            bmp.recycle()
                            isExporting = false
                            Toast.makeText(
                                context,
                                if (ok) {
                                    if (isIndo) "Kartu Aura 9:16 tersimpan ke Galeri" else "Aura card saved to Gallery"
                                } else {
                                    if (isIndo) "Gagal menyimpan gambar" else "Failed to save image"
                                },
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("weekly_aura_save_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isIndo) "Simpan 9:16" else "Save 9:16", maxLines = 1)
                }

                Button(
                    enabled = !isExporting,
                    onClick = {
                        scope.launch {
                            isExporting = true
                            val bmp = renderWeeklyAuraBitmap9x16(context, report, profile.username)
                            shareSocialCardBitmap(
                                context = context,
                                fileName = "nocty_weekly_aura.png",
                                shareText = "${report.auraName} • ${report.weeklyMinutes} min di #NOCTY",
                                chooserTitle = if (isIndo) "Bagikan Weekly Aura" else "Share Weekly Aura",
                                bitmap = bmp
                            )
                            bmp.recycle()
                            isExporting = false
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("weekly_aura_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isIndo) "Bagikan Story" else "Share Story", maxLines = 1)
                }
            }
        }

        report.topTrack?.let { topTrack ->
            item {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayTrack(topTrack) }
                        .testTag("weekly_aura_play_top_track")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NoctyCoverArt(
                            coverUrl = topTrack.coverUrl,
                            contentDescription = topTrack.title,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.recapTopTrack, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Text(topTrack.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(topTrack.artist, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Rounded.PlayArrow, contentDescription = topTrack.title, tint = colors.textPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun AuraStatMini(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StudioRoastMyTasteTab(
    profile: UserProfile,
    playEvents: List<PlayEventEntity>,
    recentEntries: List<RecentTrackEntry>,
    favoriteTracks: List<Track>,
    fallbackPool: List<Track>
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tone by remember { mutableStateOf(RoastTone.PEDAS) }
    var isExporting by remember { mutableStateOf(false) }

    val report = remember(tone, profile, playEvents, recentEntries, favoriteTracks, isIndo) {
        buildRoastMyTasteReport(
            tone = tone,
            profile = profile,
            playEvents = playEvents,
            recentEntries = recentEntries,
            favoriteTracks = favoriteTracks,
            fallbackPool = fallbackPool,
            isIndonesian = isIndo
        )
    }

    val cardBrush = remember(tone) {
        if (tone == RoastTone.PEDAS) {
            Brush.linearGradient(listOf(Color(0xFF280812), Color(0xFF7D1128), Color(0xFF121216)))
        } else {
            Brush.linearGradient(listOf(Color(0xFF101528), Color(0xFF2C3566), Color(0xFF0E1015)))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NoctyGlassChip(
                    selected = tone == RoastTone.SANTAI,
                    label = if (isIndo) "Mode Santai" else "Chill Roast",
                    onClick = { tone = RoastTone.SANTAI },
                    modifier = Modifier.testTag("roast_tone_santai")
                )
                NoctyGlassChip(
                    selected = tone == RoastTone.PEDAS,
                    label = if (isIndo) "Mode Pedas 🔥" else "Spicy Roast 🔥",
                    onClick = { tone = RoastTone.PEDAS },
                    modifier = Modifier.testTag("roast_tone_pedas")
                )
            }
        }

        item {
            AnimatedContent(targetState = report, label = "roastCard") { r ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(30.dp))
                        .background(cardBrush)
                        .border(1.2.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(30.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = if (r.tone == RoastTone.PEDAS) Color(0xFFFF7A59) else Color(0xFF7AD7FF),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = r.verdictBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = Color.White
                                    )
                                }
                            }
                            Text(
                                text = r.headline,
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 29.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            r.punchlines.forEachIndexed { idx, line ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.Black.copy(alpha = 0.34f),
                                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.20f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "0${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = Color.White.copy(alpha = 0.65f)
                                        )
                                        Text(
                                            text = line,
                                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "${r.subVerdict}  ·  @${profile.username}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    enabled = !isExporting,
                    onClick = {
                        scope.launch {
                            isExporting = true
                            val bmp = renderRoastBitmap9x16(context, report, profile.username)
                            val ok = saveSocialCardBitmapToGallery(context, "NOCTY_Roast", bmp)
                            bmp.recycle()
                            isExporting = false
                            Toast.makeText(
                                context,
                                if (ok) {
                                    if (isIndo) "Kartu Roast 9:16 tersimpan" else "Roast card saved"
                                } else {
                                    if (isIndo) "Gagal menyimpan gambar" else "Failed to save image"
                                },
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("roast_save_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isIndo) "Simpan 9:16" else "Save 9:16", maxLines = 1)
                }

                Button(
                    enabled = !isExporting,
                    onClick = {
                        scope.launch {
                            isExporting = true
                            val bmp = renderRoastBitmap9x16(context, report, profile.username)
                            shareSocialCardBitmap(
                                context = context,
                                fileName = "nocty_roast_taste.png",
                                shareText = "${report.headline} #NOCTYRoast",
                                chooserTitle = if (isIndo) "Bagikan Roast Selera" else "Share Roast Card",
                                bitmap = bmp
                            )
                            bmp.recycle()
                            isExporting = false
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (colors.isDark) Color.White else Color(0xFF1C1C1E),
                        contentColor = if (colors.isDark) Color.Black else Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("roast_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isIndo) "Bagikan Roast" else "Share Roast", maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioCompatibilityTestTab(
    profile: UserProfile,
    recentEntries: List<RecentTrackEntry>,
    favoriteTracks: List<Track>,
    fallbackPool: List<Track>,
    dmThreads: List<DmFriendThread>
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedFriendId by remember(dmThreads) { mutableStateOf(dmThreads.firstOrNull()?.friendId) }
    var customPartnerName by remember { mutableStateOf("") }
    var customArtistSeed by remember { mutableStateOf("") }
    var isExporting by remember { mutableStateOf(false) }

    val selectedFriend = remember(selectedFriendId, dmThreads) {
        dmThreads.firstOrNull { it.friendId == selectedFriendId }
    }

    val report = remember(
        profile, recentEntries, favoriteTracks, selectedFriend, customPartnerName, customArtistSeed, isIndo
    ) {
        buildCompatibilityReport(
            profile = profile,
            recentEntries = recentEntries,
            favoriteTracks = favoriteTracks,
            fallbackPool = fallbackPool,
            selectedFriend = selectedFriend,
            customPartnerName = customPartnerName,
            customPartnerArtistSeed = customArtistSeed,
            isIndonesian = isIndo
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Partner picker (DM friends + custom input)
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isIndo) "Pilih Teman DM atau Masukkan Nama Pasangan/Teman" else "Pick a Friend or Enter Custom Partner",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                    if (dmThreads.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(dmThreads, key = { it.friendId }) { friend ->
                                NoctyGlassChip(
                                    selected = selectedFriendId == friend.friendId && customPartnerName.isBlank(),
                                    label = friend.friendName,
                                    onClick = {
                                        selectedFriendId = friend.friendId
                                        customPartnerName = ""
                                    },
                                    modifier = Modifier.testTag("compat_friend_${friend.friendId}")
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = customPartnerName,
                        onValueChange = { customPartnerName = it },
                        singleLine = true,
                        label = { Text(if (isIndo) "Nama Teman / Pasangan (opsional)" else "Partner Name (optional)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compat_custom_name_input")
                    )
                    OutlinedTextField(
                        value = customArtistSeed,
                        onValueChange = { customArtistSeed = it },
                        singleLine = true,
                        label = { Text(if (isIndo) "Artis Favorit Mereka (mis. The Weeknd, NIKI)" else "Their Favorite Artist (e.g. SZA, NIKI)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compat_custom_artist_input")
                    )
                }
            }
        }

        // 9:16 Duel Card Preview
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .aspectRatio(9f / 16f)
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0A0D18), Color(report.accentStartHex), Color(report.accentEndHex))
                        )
                    )
                    .border(1.2.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(30.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.CompareArrows, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isIndo) "DUEL KECOCOKAN MUSIK" else "MUSIC COMPATIBILITY DUEL",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        Text(
                            text = "${report.userHandle} × ${report.partnerHandle}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${report.matchPercent}%",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 68.sp),
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Text(
                            text = report.chemistryTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = report.chemistrySubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.Black.copy(alpha = 0.36f),
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.24f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isIndo) "ARTIS & FREKUENSI BERSAMA" else "SHARED ARTISTS & VIBES",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                (report.sharedArtists + report.sharedVibes).distinct().forEach { tag ->
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    enabled = !isExporting,
                    onClick = {
                        scope.launch {
                            isExporting = true
                            val bmp = renderCompatibilityBitmap9x16(context, report)
                            val ok = saveSocialCardBitmapToGallery(context, "NOCTY_Duel", bmp)
                            bmp.recycle()
                            isExporting = false
                            Toast.makeText(
                                context,
                                if (ok) {
                                    if (isIndo) "Kartu Duel 9:16 tersimpan" else "Duel card saved"
                                } else {
                                    if (isIndo) "Gagal menyimpan gambar" else "Failed to save image"
                                },
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("compat_save_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isIndo) "Simpan 9:16" else "Save 9:16", maxLines = 1)
                }

                Button(
                    enabled = !isExporting,
                    onClick = {
                        scope.launch {
                            isExporting = true
                            val bmp = renderCompatibilityBitmap9x16(context, report)
                            shareSocialCardBitmap(
                                context = context,
                                fileName = "nocty_duel_match.png",
                                shareText = "${report.matchPercent}% kecocokan musik ${report.userHandle} × ${report.partnerName} di #NOCTY!",
                                chooserTitle = if (isIndo) "Bagikan Duel Kecocokan" else "Share Compatibility Duel",
                                bitmap = bmp
                            )
                            bmp.recycle()
                            isExporting = false
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("compat_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isIndo) "Bagikan Duel" else "Share Duel", maxLines = 1)
                }
            }
        }
    }
}
