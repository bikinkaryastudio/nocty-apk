package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import com.example.data.local.PlayEventEntity
import com.example.data.model.RecentTrackEntry
import com.example.data.model.Track
import com.example.data.model.UserProfile
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoctyRecapScreen(
    profile: UserProfile,
    playEvents: List<PlayEventEntity>,
    recentEntries: List<RecentTrackEntry>,
    favoriteTracks: List<Track>,
    fallbackPool: List<Track>,
    activeCritterId: String,
    isPlaying: Boolean,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalNoctyStrings.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density

    var selectedPeriod by remember { mutableStateOf(RecapPeriod.THIS_YEAR) }
    var currentPage by remember { mutableStateOf(PassportPage.COVER) }
    var showExportSheet by remember { mutableStateOf(false) }
    var exportPageTarget by remember { mutableStateOf(PassportPage.PAGE_01_IDENTITY) }
    var isSharingCard by remember { mutableStateOf(false) }
    var dragDeltaAccum by remember { mutableFloatStateOf(0f) }

    BackHandler {
        when {
            showExportSheet -> showExportSheet = false
            currentPage != PassportPage.COVER -> currentPage = PassportPage.COVER
            else -> onClose()
        }
    }

    val metrics = remember(selectedPeriod, profile, playEvents, recentEntries, favoriteTracks, fallbackPool, isIndo) {
        computeRecapMetrics(
            period = selectedPeriod,
            profile = profile,
            playEvents = playEvents,
            recentEntries = recentEntries,
            favoriteTracks = favoriteTracks,
            fallbackPool = fallbackPool,
            isIndonesian = isIndo
        )
    }

    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val allPages = PassportPage.entries

    // Subtle 3D tilt driven by drag offset for tactile book responsiveness
    val interactiveTiltY by animateFloatAsState(
        targetValue = (dragDeltaAccum / 14f).coerceIn(-18f, 18f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "passport_drag_tilt"
    )

    // 3D book rotation state when opening cover -> spreads
    val bookOpenFlip by animateFloatAsState(
        targetValue = if (currentPage == PassportPage.COVER) 0f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "passport_open_flip"
    )

    fun navigateNext() {
        val nextIdx = (currentPage.index + 1).coerceAtMost(allPages.lastIndex)
        currentPage = allPages[nextIdx]
    }

    fun navigatePrev() {
        val prevIdx = (currentPage.index - 1).coerceAtLeast(0)
        currentPage = allPages[prevIdx]
    }

    fun launchExport(targetPage: PassportPage) {
        if (isSharingCard) return
        scope.launch {
            isSharingCard = true
            val res = NoctyRecapCardExporter.saveAndSharePassportStory(
                context = context,
                profile = profile,
                metrics = metrics,
                page = targetPage,
                periodTitle = "$currentYear",
                isIndonesian = isIndo
            )
            isSharingCard = false
            showExportSheet = false
            res.onSuccess { exported ->
                Toast.makeText(
                    context,
                    if (isIndo) "Paspor disimpan ke ${exported.displayPath}" else "Passport saved to ${exported.displayPath}",
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure {
                Toast.makeText(
                    context,
                    if (isIndo) "Gagal menyimpan gambar Paspor" else "Failed to export Passport image",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PassportPalette.CuttingMatDark)
            .testTag("nocty_music_passport_screen")
    ) {
        // Dark green architectural cutting-mat desk + soft botanical leaf shadow
        CuttingMatBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top Editorial Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("recap_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = "NOCTY Music Passport",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (currentPage == PassportPage.COVER) {
                                if (isIndo) "Edisi Kolektor $currentYear" else "Collector Edition $currentYear"
                            } else {
                                "${currentPage.code} • ${if (isIndo) currentPage.titleId else currentPage.titleEn}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = PassportPalette.FoilGold.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.38f),
                    border = BorderStroke(1.dp, PassportPalette.FoilGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .clickable {
                            exportPageTarget = currentPage
                            showExportSheet = true
                        }
                        .testTag("recap_top_share_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = strings.shareProfileText,
                            tint = PassportPalette.FoilGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isIndo) "Bagikan" else "Share",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PassportPalette.FoilGold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Period Selector Pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                items(RecapPeriod.entries) { period ->
                    val label = when (period) {
                        RecapPeriod.THIS_YEAR -> if (isIndo) "Tahun Ini" else "This Year"
                        RecapPeriod.LAST_30_DAYS -> if (isIndo) "30 Hari Terakhir" else "Last 30 Days"
                        RecapPeriod.ALL_TIME -> if (isIndo) "Sepanjang Waktu" else "All Time"
                    }
                    val active = selectedPeriod == period
                    Surface(
                        shape = CircleShape,
                        color = if (active) PassportPalette.CreamPaper else Color.Black.copy(alpha = 0.34f),
                        border = BorderStroke(
                            1.dp,
                            if (active) PassportPalette.CreamPaper else Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { selectedPeriod = period }
                            .testTag("recap_tab_${period.name.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (active) PassportPalette.InkDark else Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            // Interactive 3D Passport Book Stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .pointerInput(currentPage) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { _, dragAmount ->
                                dragDeltaAccum += dragAmount
                            },
                            onDragEnd = {
                                if (dragDeltaAccum < -85f) {
                                    navigateNext()
                                } else if (dragDeltaAccum > 85f) {
                                    navigatePrev()
                                }
                                dragDeltaAccum = 0f
                            },
                            onDragCancel = { dragDeltaAccum = 0f }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = currentPage,
                    transitionSpec = {
                        val forward = targetState.index >= initialState.index
                        val slideIn = slideInHorizontally(tween(380)) { if (forward) it / 3 else -it / 3 }
                        val slideOut = slideOutHorizontally(tween(320)) { if (forward) -it / 3 else it / 3 }
                        (slideIn + fadeIn(tween(320)) + scaleIn(initialScale = 0.94f, animationSpec = tween(360)))
                            .togetherWith(slideOut + fadeOut(tween(240)) + scaleOut(targetScale = 0.94f, animationSpec = tween(260)))
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            cameraDistance = 14f * density
                            rotationY = interactiveTiltY + (if (currentPage == PassportPage.COVER) 0f else (1f - bookOpenFlip) * -28f)
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        },
                    label = "passport_page_transition"
                ) { page ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        when (page) {
                            PassportPage.COVER -> PassportCover3D(
                                profile = profile,
                                metrics = metrics,
                                isIndonesian = isIndo,
                                onOpenPassport = { currentPage = PassportPage.PAGE_01_IDENTITY }
                            )
                            PassportPage.PAGE_01_IDENTITY -> PassportPage01Identity(
                                profile = profile,
                                metrics = metrics,
                                isIndonesian = isIndo
                            )
                            PassportPage.PAGE_02_TOP_TRACK -> PassportPage02TopTrack(
                                metrics = metrics,
                                isIndonesian = isIndo,
                                onPlayTopTrack = {
                                    onPlayTrack(metrics.topTrack, metrics.recapPlaylist)
                                    Toast.makeText(
                                        context,
                                        if (isIndo) "Memutar ${metrics.topTrack.title}" else "Playing ${metrics.topTrack.title}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                            PassportPage.PAGE_03_RHYTHM -> PassportPage03Rhythm(
                                metrics = metrics,
                                isIndonesian = isIndo
                            )
                            PassportPage.PAGE_04_SUMMARY -> PassportPage04Summary(
                                metrics = metrics,
                                isIndonesian = isIndo,
                                isSharing = isSharingCard,
                                onSaveAndShare = {
                                    exportPageTarget = PassportPage.PAGE_04_SUMMARY
                                    showExportSheet = true
                                }
                            )
                        }
                    }
                }
            }

            // Bottom Tactile Page Controls (Prev | Cover, 01, 02, 03, 04 | Next)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { navigatePrev() },
                    enabled = currentPage.index > 0,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("passport_prev_page_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = if (isIndo) "Halaman Sebelumnya" else "Previous Page",
                        tint = if (currentPage.index > 0) Color.White else Color.White.copy(alpha = 0.28f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    allPages.forEach { page ->
                        val selected = currentPage == page
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = when {
                                selected && page == PassportPage.COVER -> PassportPalette.FoilGold
                                selected -> PassportPalette.CreamPaper
                                else -> Color.Black.copy(alpha = 0.36f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) Color.Transparent else Color.White.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(50.dp))
                                .clickable { currentPage = page }
                                .testTag("passport_tab_${page.code.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = page.shortTabLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = TextUnit(11f, TextUnitType.Sp)
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) PassportPalette.InkDark else Color.White.copy(alpha = 0.85f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = { navigateNext() },
                    enabled = currentPage.index < allPages.lastIndex,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("passport_next_page_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = if (isIndo) "Halaman Berikutnya" else "Next Page",
                        tint = if (currentPage.index < allPages.lastIndex) Color.White else Color.White.copy(alpha = 0.28f)
                    )
                }
            }
        }

        // Export & Instagram Story Page Picker Sheet
        if (showExportSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showExportSheet = false },
                sheetState = sheetState,
                containerColor = Color(0xFF0E1D17),
                contentColor = Color.White
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = PassportPalette.FoilGold
                        )
                        Column {
                            Text(
                                text = if (isIndo) "Ekspor Paspor ke Instagram Story" else "Export Passport for Instagram Story",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = if (isIndo) "Pilih halaman yang ingin dirender HD (1080×1920 PNG)" else "Pick a page to render in HD (1080×1920 PNG)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }

                    PassportPage.entries.forEach { page ->
                        val picked = exportPageTarget == page
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (picked) PassportPalette.FoilGold.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(
                                1.2.dp,
                                if (picked) PassportPalette.FoilGold else Color.White.copy(alpha = 0.14f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { exportPageTarget = page }
                                .testTag("passport_export_option_${page.code.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (picked) PassportPalette.FoilGold else Color.White.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = page.code,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (picked) PassportPalette.InkDark else Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = if (isIndo) page.titleId else page.titleEn,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (picked) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = PassportPalette.FoilGold
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { launchExport(exportPageTarget) },
                        enabled = !isSharingCard,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PassportPalette.FoilGold,
                            contentColor = PassportPalette.InkDark
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("passport_confirm_export_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSharingCard) {
                                if (isIndo) "Merender Gambar HD..." else "Rendering HD Image..."
                            } else {
                                if (isIndo) "Simpan & Bagikan Paspor" else "Save & Share Passport"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}
