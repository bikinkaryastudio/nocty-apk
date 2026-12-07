package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.PlayEventEntity
import com.example.data.model.CritterCatalog
import com.example.data.model.CritterEvolutionStage
import com.example.data.model.NoctyCritterArtwork
import com.example.data.model.RecapSummary
import com.example.data.model.RecentTrackEntry
import com.example.data.model.Track
import com.example.data.model.UserProfile
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyGlassChip
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyFontFamily
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import kotlin.math.max
import kotlin.math.roundToInt

enum class SlipTemplateId(
    val labelId: String,
    val labelEn: String,
    @DrawableRes val drawableRes: Int? = null,
    val leftFrac: Float,
    val topFrac: Float,
    val widthFrac: Float,
    val heightFrac: Float,
    val rotationDeg: Float
) {
    CLASSIC(
        labelId = "Struk Klasik",
        labelEn = "Classic Receipt",
        drawableRes = null,
        leftFrac = 0.200f,
        topFrac = 0.165f,
        widthFrac = 0.600f,
        heightFrac = 0.670f,
        rotationDeg = 0f
    ),
    DENIM(
        labelId = "Denim Patch",
        labelEn = "Denim Patch",
        drawableRes = R.drawable.slip_template_denim,
        leftFrac = 0.230f,
        topFrac = 0.292f,
        widthFrac = 0.480f,
        heightFrac = 0.346f,
        rotationDeg = 0f
    ),
    DESK(
        labelId = "Meja Kerja",
        labelEn = "Work Desk",
        drawableRes = R.drawable.slip_template_desk,
        leftFrac = 0.238f,
        topFrac = 0.338f,
        widthFrac = 0.505f,
        heightFrac = 0.365f,
        rotationDeg = 4.6f
    ),
    PICNIC(
        labelId = "Piknik Gingham",
        labelEn = "Gingham Picnic",
        drawableRes = R.drawable.slip_template_picnic,
        leftFrac = 0.215f,
        topFrac = 0.312f,
        widthFrac = 0.575f,
        heightFrac = 0.452f,
        rotationDeg = -1.2f
    ),
    MEADOW(
        labelId = "Padang Rumput",
        labelEn = "Meadow",
        drawableRes = R.drawable.slip_template_meadow,
        leftFrac = 0.242f,
        topFrac = 0.206f,
        widthFrac = 0.475f,
        heightFrac = 0.542f,
        rotationDeg = -0.3f
    )
}

enum class SlipPeriod(val labelId: String, val labelEn: String, val windowMs: Long?) {
    TODAY("Hari Ini", "Today", 24L * 60L * 60L * 1000L),
    SEVEN_DAYS("7 Hari", "7 Days", 7L * 24L * 60L * 60L * 1000L),
    THIRTY_DAYS("30 Hari", "30 Days", 30L * 24L * 60L * 60L * 1000L),
    ALL("Semua", "All Time", null)
}

enum class SlipTrackCount(val count: Int, val label: String) {
    TOP_5(5, "Top 5"),
    TOP_10(10, "Top 10")
}

private data class SlipReceiptItem(
    val qtyIndex: String,
    val itemLabel: String,
    val durationFormatted: String,
    val durationMs: Long
)

private data class SlipReceiptModel(
    val orderNumber: String,
    val dateFormatted: String,
    val listenerHandle: String,
    val streakText: String,
    val items: List<SlipReceiptItem>,
    val itemCount: Int,
    val totalMinutes: Int,
    val barcodeSeed: String
)

private val RECEIPT_INK = Color(0xFF1E1F22)
private val RECEIPT_INK_MUTED = Color(0xFF47494F)
private const val RECEIPT_INK_INT = 0xFF1E1F22.toInt()
private const val RECEIPT_INK_MUTED_INT = 0xFF47494F.toInt()

@Composable
fun SlipNoctyReceiptTab(
    profile: UserProfile,
    recapSummary: RecapSummary,
    playEvents: List<PlayEventEntity>,
    recentEntries: List<RecentTrackEntry>,
    recentTracks: List<Track>,
    fallbackTracks: List<Track>,
    activeCritterId: String = "kapibara",
    onSlipShared: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isIndonesian = strings.language == NoctyLanguage.INDONESIAN

    var selectedTemplate by remember { mutableStateOf(SlipTemplateId.DENIM) }
    var selectedPeriod by remember { mutableStateOf(SlipPeriod.SEVEN_DAYS) }
    var selectedLimit by remember { mutableStateOf(SlipTrackCount.TOP_5) }
    var exporting by remember { mutableStateOf(false) }
    var saveBannerMessage by remember { mutableStateOf<String?>(null) }

    val receiptModel = remember(
        profile,
        recapSummary,
        playEvents,
        recentEntries,
        recentTracks,
        fallbackTracks,
        selectedPeriod,
        selectedLimit,
        isIndonesian
    ) {
        buildSlipReceiptModel(
            profile = profile,
            recapSummary = recapSummary,
            playEvents = playEvents,
            recentEntries = recentEntries,
            recentTracks = recentTracks,
            fallbackTracks = fallbackTracks,
            period = selectedPeriod,
            limit = selectedLimit.count,
            isIndonesian = isIndonesian
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live 9:16 Interactive Story Card Preview
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = selectedTemplate,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "slipTemplateCrossfade"
                ) { template ->
                    SlipNoctyStoryPreviewCard(
                        template = template,
                        receipt = receiptModel,
                        activeCritterId = activeCritterId,
                        streakDays = profile.dailyStreak,
                        isIndonesian = isIndonesian,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 336.dp)
                    )
                }
            }
        }

        // Feedback banner on save/error
        item {
            AnimatedVisibility(visible = saveBannerMessage != null) {
                saveBannerMessage?.let { msg ->
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        accentBorderColor = NoctyPalette.SuccessMint,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = NoctyPalette.SuccessMint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // 2. Compact iOS 26 Glass Customization Controls
        item {
            LiquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                elevated = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Section A: 4 Template Thumbnail Switcher
                    Text(
                        text = if (isIndonesian) "Tema Struk (9:16 Story)" else "Receipt Theme (9:16 Story)",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = NoctyFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(SlipTemplateId.entries, key = { it.name }) { template ->
                            val isSelected = selectedTemplate == template
                            val shape = RoundedCornerShape(16.dp)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .width(78.dp)
                                    .clip(shape)
                                    .clickable {
                                        selectedTemplate = template
                                        saveBannerMessage = null
                                    }
                                    .testTag("slip_template_${template.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 74.dp, height = 112.dp)
                                        .clip(shape)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) Color(0xFF34C759) else colors.glassBorderMid,
                                            shape = shape
                                        )
                                ) {
                                    val drawableRes = template.drawableRes
                                    if (drawableRes != null) {
                                        Image(
                                            painter = painterResource(id = drawableRes),
                                            contentDescription = if (isIndonesian) template.labelId else template.labelEn,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color(0xFF14161D), Color(0xFF21242E))
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 13.dp, vertical = 16.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFFF7F5EE))
                                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                repeat(6) { idx ->
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(if (idx % 2 == 0) 0.9f else 0.65f)
                                                            .height(2.5.dp)
                                                            .background(Color(0xFF2B2D33))
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = if (isIndonesian) template.labelId else template.labelEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) colors.textPrimary else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Section B: Period Filter Pills
                    Text(
                        text = if (isIndonesian) "Periode Putar" else "Listening Period",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = NoctyFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SlipPeriod.entries, key = { it.name }) { period ->
                            NoctyGlassChip(
                                selected = selectedPeriod == period,
                                label = if (isIndonesian) period.labelId else period.labelEn,
                                onClick = { selectedPeriod = period }
                            )
                        }
                    }

                    // Section C: Top 5 / Top 10 Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isIndonesian) "Jumlah Lagu" else "Track Limit",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = NoctyFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SlipTrackCount.entries.forEach { limitOption ->
                                NoctyGlassChip(
                                    selected = selectedLimit == limitOption,
                                    label = limitOption.label,
                                    onClick = { selectedLimit = limitOption }
                                )
                            }
                        }
                    }

                    // Section D: HD 1080x1920 Save to Gallery + Share to Story / WhatsApp
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                if (!exporting) {
                                    exporting = true
                                    saveBannerMessage = null
                                    scope.launch {
                                        val ok = shareSlipStoryImage(
                                            context = context,
                                            template = selectedTemplate,
                                            receipt = receiptModel,
                                            activeCritterId = activeCritterId,
                                            isIndonesian = isIndonesian
                                        )
                                        exporting = false
                                        if (ok) {
                                            onSlipShared()
                                        } else {
                                            saveBannerMessage = if (isIndonesian) {
                                                "Gagal menyiapkan gambar Slip Nocty."
                                            } else {
                                                "Unable to prepare Slip Nocty image."
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = !exporting,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("slip_share_story_button")
                        ) {
                            if (exporting) {
                                CircularProgressIndicator(
                                    color = colors.onAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isIndonesian) "Bagikan ke Story / WhatsApp" else "Share to Story / WhatsApp",
                                fontFamily = NoctyFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                if (!exporting) {
                                    exporting = true
                                    saveBannerMessage = null
                                    scope.launch {
                                        val saved = saveSlipToGallery(
                                            context = context,
                                            template = selectedTemplate,
                                            receipt = receiptModel,
                                            activeCritterId = activeCritterId
                                        )
                                        exporting = false
                                        if (saved) onSlipShared()
                                        saveBannerMessage = if (saved) {
                                            if (isIndonesian) {
                                                "Tersimpan HD 1080x1920 ke Galeri (Pictures/NOCTY)"
                                            } else {
                                                "Saved HD 1080x1920 to Gallery (Pictures/NOCTY)"
                                            }
                                        } else {
                                            if (isIndonesian) {
                                                "Gagal menyimpan ke Galeri."
                                            } else {
                                                "Failed to save to Gallery."
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = !exporting,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, colors.glassBorderTop),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("slip_save_gallery_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isIndonesian) "Simpan ke Galeri" else "Save to Gallery",
                                fontFamily = NoctyFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SlipNoctyStoryPreviewCard(
    template: SlipTemplateId,
    receipt: SlipReceiptModel,
    activeCritterId: String,
    streakDays: Int,
    isIndonesian: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(26.dp)
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(9f / 16f)
            .shadow(
                elevation = 22.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.55f)
            )
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.24f), shape)
    ) {
        val cardW = maxWidth
        val cardH = maxHeight

        val boxW = cardW * template.widthFrac
        val boxH = cardH * template.heightFrac
        val boxX = cardW * template.leftFrac
        val boxY = cardH * template.topFrac

        val drawableRes = template.drawableRes
        if (drawableRes != null) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = if (isIndonesian) template.labelId else template.labelEn,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF111319),
                                Color(0xFF1B1E27),
                                Color(0xFF0E1015)
                            )
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .padding(
                            start = (boxX - 10.dp).coerceAtLeast(10.dp),
                            top = (boxY - 12.dp).coerceAtLeast(12.dp)
                        )
                        .size(width = boxW + 20.dp, height = boxH + 24.dp)
                        .shadow(16.dp, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFF8F6EF))
                        .border(0.8.dp, Color(0xFFDBD6C7), RoundedCornerShape(8.dp))
                )
            }
        }

        val denseMode = receipt.items.size > 6
        val baseSp = with(density) {
            (boxW.toPx() / 225f).coerceIn(0.68f, 1.35f)
        }
        val headerSp = (if (denseMode) 6.3f else 7.2f) * baseSp
        val rowSp = (if (denseMode) 6.1f else 7.3f) * baseSp
        val dividerSp = (if (denseMode) 5.8f else 6.6f) * baseSp
        val rowGap = if (denseMode) 1.5.dp else 3.dp
        val barcodeHeight = if (denseMode) 14.dp else 20.dp

        Box(
            modifier = Modifier
                .padding(start = boxX, top = boxY)
                .size(width = boxW, height = boxH)
                .padding(horizontal = 3.dp)
                .graphicsLayer {
                    rotationZ = template.rotationDeg
                }
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = receipt.orderNumber,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = headerSp.sp,
                            lineHeight = (headerSp * 1.15f).sp,
                            color = RECEIPT_INK,
                            maxLines = 1
                        )
                        Text(
                            text = receipt.dateFormatted,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = headerSp.sp,
                            lineHeight = (headerSp * 1.15f).sp,
                            color = RECEIPT_INK_MUTED,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(1.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = receipt.listenerHandle,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = headerSp.sp,
                            lineHeight = (headerSp * 1.15f).sp,
                            color = RECEIPT_INK,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = receipt.streakText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = headerSp.sp,
                            lineHeight = (headerSp * 1.15f).sp,
                            color = RECEIPT_INK,
                            maxLines = 1
                        )
                    }

                    Text(
                        text = "- - - - - - - - - - - - - - - - - -",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = dividerSp.sp,
                        lineHeight = (dividerSp * 1.1f).sp,
                        color = RECEIPT_INK_MUTED,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "QTY",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (headerSp * 0.92f).sp,
                            color = RECEIPT_INK_MUTED,
                            modifier = Modifier.width(18.dp)
                        )
                        Text(
                            text = "ITEM",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (headerSp * 0.92f).sp,
                            color = RECEIPT_INK_MUTED,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "AMT",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (headerSp * 0.92f).sp,
                            color = RECEIPT_INK_MUTED,
                            textAlign = TextAlign.End
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(rowGap),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        receipt.items.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.qtyIndex,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = rowSp.sp,
                                    lineHeight = (rowSp * 1.15f).sp,
                                    color = RECEIPT_INK_MUTED,
                                    modifier = Modifier.width(18.dp)
                                )
                                Text(
                                    text = item.itemLabel,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = rowSp.sp,
                                    lineHeight = (rowSp * 1.15f).sp,
                                    color = RECEIPT_INK,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 6.dp)
                                )
                                Text(
                                    text = item.durationFormatted,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = rowSp.sp,
                                    lineHeight = (rowSp * 1.15f).sp,
                                    color = RECEIPT_INK,
                                    textAlign = TextAlign.End,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "- - - - - - - - - - - - - - - - - -",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = dividerSp.sp,
                        lineHeight = (dividerSp * 1.1f).sp,
                        color = RECEIPT_INK_MUTED,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "ITEM COUNT:",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = headerSp.sp,
                            color = RECEIPT_INK
                        )
                        Text(
                            text = "${receipt.itemCount}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = headerSp.sp,
                            color = RECEIPT_INK
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "TOTAL LISTENING:",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = headerSp.sp,
                            color = RECEIPT_INK
                        )
                        Text(
                            text = "${receipt.totalMinutes} MINS",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = headerSp.sp,
                            color = RECEIPT_INK
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    SlipBarcodeView(
                        seed = receipt.barcodeSeed,
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .height(barcodeHeight)
                    )
                }
            }
        }

        // Equipped Critter Mascot Stamp at bottom corner of Slip Story Card
        val critterDef = remember(activeCritterId) { CritterCatalog.findById(activeCritterId) }
        val stage = remember(streakDays) { CritterEvolutionStage.forStreak(streakDays) }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.56f))
                .border(0.8.dp, Color.White.copy(alpha = 0.36f), CircleShape)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            NoctyCritterArtwork(
                resId = critterDef.previewRes,
                isAnimatedWebp = false,
                contentDescription = critterDef.name,
                size = 24.dp
            )
            Text(
                text = "${critterDef.name} • ${if (isIndonesian) stage.labelId else stage.labelEn}",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                color = Color.White
            )
        }
    }
}

@Composable
private fun SlipBarcodeView(
    seed: String,
    modifier: Modifier = Modifier
) {
    val bars = remember(seed) { generateBarcodePattern(seed) }
    Canvas(modifier = modifier) {
        val totalUnits = bars.sum().toFloat().coerceAtLeast(1f)
        val unitW = size.width / totalUnits
        var x = 0f
        bars.forEachIndexed { index, widthUnits ->
            val w = widthUnits * unitW
            if (index % 2 == 0) {
                drawRect(
                    color = RECEIPT_INK,
                    topLeft = Offset(x, 0f),
                    size = Size(w, size.height)
                )
            }
            x += w
        }
    }
}

private fun generateBarcodePattern(seed: String): List<Int> {
    var h = 2166136261L
    seed.forEach { ch ->
        h = (h xor ch.code.toLong()) * 16777619L
    }
    val pattern = mutableListOf(2, 1, 1, 2, 3, 1) // Guard start
    for (i in 0 until 42) {
        h = (h * 1103515245L + 12345L) and 0x7FFFFFFFL
        val unit = ((h ushr 8) % 3L).toInt() + 1
        pattern.add(unit)
    }
    pattern.addAll(listOf(1, 3, 2, 1, 1, 2)) // Guard end
    return pattern
}

private fun buildSlipReceiptModel(
    profile: UserProfile,
    recapSummary: RecapSummary,
    playEvents: List<PlayEventEntity>,
    recentEntries: List<RecentTrackEntry>,
    recentTracks: List<Track>,
    fallbackTracks: List<Track>,
    period: SlipPeriod,
    limit: Int,
    isIndonesian: Boolean
): SlipReceiptModel {
    val nowMs = System.currentTimeMillis()
    val cutoffMs = period.windowMs?.let { nowMs - it } ?: 0L

    val filteredEvents = playEvents.filter { it.playedAtMs >= cutoffMs }
    val filteredRecent = recentEntries.filter { it.playedAtMs >= cutoffMs }

    data class AggregatedTrack(
        val key: String,
        val title: String,
        val artist: String,
        val durationMs: Long,
        val playCount: Int,
        val latestPlayedAt: Long
    )

    val aggregated = linkedMapOf<String, AggregatedTrack>()
    filteredEvents.forEach { ev ->
        val key = "${ev.title.trim().lowercase()}::${ev.artist.trim().lowercase()}"
        val prev = aggregated[key]
        val dur = ev.durationListenedMs.coerceAtLeast(180_000L)
        if (prev == null) {
            aggregated[key] = AggregatedTrack(
                key = key,
                title = ev.title,
                artist = ev.artist,
                durationMs = dur,
                playCount = 1,
                latestPlayedAt = ev.playedAtMs
            )
        } else {
            aggregated[key] = prev.copy(
                playCount = prev.playCount + 1,
                latestPlayedAt = max(prev.latestPlayedAt, ev.playedAtMs)
            )
        }
    }

    if (aggregated.size < limit) {
        val secondarySource = (filteredRecent.map { it.track } +
            recentEntries.map { it.track } +
            recentTracks +
            fallbackTracks)
        secondarySource.forEachIndexed { idx, track ->
            val key = "${track.title.trim().lowercase()}::${track.artist.trim().lowercase()}"
            if (!aggregated.containsKey(key) && aggregated.size < limit) {
                aggregated[key] = AggregatedTrack(
                    key = key,
                    title = track.title,
                    artist = track.artist,
                    durationMs = track.durationMs.takeIf { it > 0L } ?: 218_000L,
                    playCount = 1,
                    latestPlayedAt = nowMs - idx * 60_000L
                )
            }
        }
    }

    val ranked = aggregated.values
        .sortedWith(compareByDescending<AggregatedTrack> { it.playCount }.thenByDescending { it.latestPlayedAt })
        .take(limit)

    val items = ranked.mapIndexed { idx, item ->
        val combinedTitle = "${item.title} - ${item.artist}".uppercase()
        SlipReceiptItem(
            qtyIndex = (idx + 1).toString().padStart(2, '0'),
            itemLabel = combinedTitle,
            durationFormatted = formatReceiptDuration(item.durationMs),
            durationMs = item.durationMs
        )
    }

    val totalPlaysForOrder = max(filteredEvents.size, max(recentEntries.size, items.size))
    val orderNumber = "ORDER #${totalPlaysForOrder.toString().padStart(4, '0')}"

    val periodMinutesFromEvents = (filteredEvents.sumOf { it.durationListenedMs } / 60_000L).toInt()
    val fallbackMins = (items.sumOf { it.durationMs } / 60_000L).toInt()
    val totalMinutes = when {
        period == SlipPeriod.ALL -> max(recapSummary.totalMinutes, max(periodMinutesFromEvents, fallbackMins))
        periodMinutesFromEvents > 0 -> periodMinutesFromEvents
        else -> fallbackMins
    }.coerceAtLeast(1)

    val cal = Calendar.getInstance()
    val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
    val monthsId = arrayOf("JAN", "FEB", "MAR", "APR", "MEI", "JUN", "JUL", "AGT", "SEP", "OKT", "NOV", "DES")
    val monthsEn = arrayOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
    val monthStr = (if (isIndonesian) monthsId else monthsEn)[cal.get(Calendar.MONTH).coerceIn(0, 11)]
    val year = cal.get(Calendar.YEAR)

    return SlipReceiptModel(
        orderNumber = orderNumber,
        dateFormatted = "$day $monthStr $year",
        listenerHandle = "LISTENER: @${profile.username.uppercase()}",
        streakText = "STREAK: ${recapSummary.dailyStreak} ${if (isIndonesian) "HARI" else "DAYS"}",
        items = items,
        itemCount = items.size,
        totalMinutes = totalMinutes,
        barcodeSeed = "${profile.username}_${orderNumber}_${period.name}_${items.size}"
    )
}

private fun formatReceiptDuration(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
}

private suspend fun renderSlipNoctyBitmap1080x1920(
    context: Context,
    template: SlipTemplateId,
    receipt: SlipReceiptModel,
    activeCritterId: String = "kapibara"
): Bitmap = withContext(Dispatchers.Default) {
    val targetW = 1080
    val targetH = 1920
    val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(output)

    val boxLeft = targetW * template.leftFrac
    val boxTop = targetH * template.topFrac
    val boxW = targetW * template.widthFrac
    val boxH = targetH * template.heightFrac
    val boxRect = RectF(boxLeft, boxTop, boxLeft + boxW, boxTop + boxH)

    val drawableRes = template.drawableRes
    val rawTemplate = if (drawableRes != null) {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        BitmapFactory.decodeResource(context.resources, drawableRes, opts)
    } else {
        null
    }
    if (rawTemplate != null) {
        val scale = max(targetW.toFloat() / rawTemplate.width, targetH.toFloat() / rawTemplate.height)
        val dx = (targetW - rawTemplate.width * scale) * 0.5f
        val dy = (targetH - rawTemplate.height * scale) * 0.5f
        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(rawTemplate, matrix, bitmapPaint)
        rawTemplate.recycle()
    } else {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                targetW.toFloat(),
                targetH.toFloat(),
                intArrayOf(0xFF101218.toInt(), 0xFF1D202A.toInt(), 0xFF0C0E13.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, targetW.toFloat(), targetH.toFloat(), bgPaint)

        val paperPadX = 36f
        val paperPadY = 44f
        val paperRect = RectF(
            boxRect.left - paperPadX,
            boxRect.top - paperPadY,
            boxRect.right + paperPadX,
            boxRect.bottom + paperPadY
        )
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x77000000
            setShadowLayer(42f, 0f, 20f, 0x99000000.toInt())
        }
        canvas.drawRoundRect(paperRect, 20f, 20f, shadowPaint)

        val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF8F6EF.toInt()
        }
        canvas.drawRoundRect(paperRect, 20f, 20f, paperPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = 0xFFDBD6C7.toInt()
        }
        canvas.drawRoundRect(paperRect, 20f, 20f, borderPaint)
    }

    val monoRegular = runCatching {
        ResourcesCompat.getFont(context, R.font.jetbrains_mono)
    }.getOrNull() ?: Typeface.MONOSPACE
    val monoBold = Typeface.create(monoRegular, Typeface.BOLD)

    val denseMode = receipt.items.size > 6
    val scaleFactor = boxW / 520f
    val headerTextPx = (if (denseMode) 18.5f else 21.5f) * scaleFactor
    val rowTextPx = (if (denseMode) 18f else 21.5f) * scaleFactor
    val dividerTextPx = (if (denseMode) 17f else 19.5f) * scaleFactor

    val inkBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = RECEIPT_INK_INT
        typeface = monoBold
        textSize = headerTextPx
    }
    val inkMutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = RECEIPT_INK_MUTED_INT
        typeface = monoRegular
        textSize = headerTextPx
    }
    val rowBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = RECEIPT_INK_INT
        typeface = monoBold
        textSize = rowTextPx
    }
    val rowMutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = RECEIPT_INK_MUTED_INT
        typeface = monoBold
        textSize = rowTextPx
    }
    val dividerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = RECEIPT_INK_MUTED_INT
        typeface = monoRegular
        textSize = dividerTextPx
    }

    canvas.save()
    canvas.rotate(template.rotationDeg, boxRect.centerX(), boxRect.centerY())

    var y = boxRect.top + headerTextPx
    // Line 1: ORDER + DATE
    canvas.drawText(receipt.orderNumber, boxRect.left, y, inkBoldPaint)
    val dateW = inkMutedPaint.measureText(receipt.dateFormatted)
    canvas.drawText(receipt.dateFormatted, boxRect.right - dateW, y, inkMutedPaint)

    // Line 2: LISTENER + STREAK
    y += headerTextPx * 1.38f
    val streakW = inkBoldPaint.measureText(receipt.streakText)
    val maxListenerW = (boxW - streakW - 14f * scaleFactor).coerceAtLeast(80f)
    val listenerEllipsized = TextUtils.ellipsize(
        receipt.listenerHandle,
        inkBoldPaint,
        maxListenerW,
        TextUtils.TruncateAt.END
    ).toString()
    canvas.drawText(listenerEllipsized, boxRect.left, y, inkBoldPaint)
    canvas.drawText(receipt.streakText, boxRect.right - streakW, y, inkBoldPaint)

    // Dashed Divider 1
    y += headerTextPx * 1.32f
    val dashLine = buildDashedLine(dividerPaint, boxW)
    canvas.drawText(dashLine, boxRect.left, y, dividerPaint)

    // Column Headers: QTY | ITEM | AMT
    y += headerTextPx * 1.25f
    val colLabelPaint = TextPaint(inkMutedPaint).apply {
        typeface = monoBold
        textSize = headerTextPx * 0.92f
    }
    val qtyColW = 46f * scaleFactor
    canvas.drawText("QTY", boxRect.left, y, colLabelPaint)
    canvas.drawText("ITEM", boxRect.left + qtyColW, y, colLabelPaint)
    val amtHeaderW = colLabelPaint.measureText("AMT")
    canvas.drawText("AMT", boxRect.right - amtHeaderW, y, colLabelPaint)

    // Track Rows
    val footerReserve = (headerTextPx * 4.4f) + (if (denseMode) 48f else 66f) * scaleFactor
    val availableRowsHeight = (boxRect.bottom - footerReserve - y).coerceAtLeast(120f)
    val rowStep = (availableRowsHeight / receipt.items.size.coerceAtLeast(1))
        .coerceIn(rowTextPx * 1.28f, rowTextPx * 2.0f)

    y += rowStep * 0.95f
    receipt.items.forEach { item ->
        val durW = rowBoldPaint.measureText(item.durationFormatted)
        val availTitleW = (boxW - qtyColW - durW - 16f * scaleFactor).coerceAtLeast(60f)
        val itemTitle = TextUtils.ellipsize(
            item.itemLabel,
            rowBoldPaint,
            availTitleW,
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(item.qtyIndex, boxRect.left, y, rowMutedPaint)
        canvas.drawText(itemTitle, boxRect.left + qtyColW, y, rowBoldPaint)
        canvas.drawText(item.durationFormatted, boxRect.right - durW, y, rowBoldPaint)
        y += rowStep
    }

    // Footer anchored cleanly at bottom of receipt paper area
    val barcodeH = (if (denseMode) 42f else 58f) * scaleFactor
    val barcodeTop = boxRect.bottom - barcodeH
    val totalListeningY = barcodeTop - 16f * scaleFactor
    val itemCountY = totalListeningY - headerTextPx * 1.32f
    val dash2Y = itemCountY - headerTextPx * 1.22f

    canvas.drawText(dashLine, boxRect.left, dash2Y, dividerPaint)

    canvas.drawText("ITEM COUNT:", boxRect.left, itemCountY, inkBoldPaint)
    val countStr = "${receipt.itemCount}"
    canvas.drawText(countStr, boxRect.right - inkBoldPaint.measureText(countStr), itemCountY, inkBoldPaint)

    canvas.drawText("TOTAL LISTENING:", boxRect.left, totalListeningY, inkBoldPaint)
    val minsStr = "${receipt.totalMinutes} MINS"
    canvas.drawText(minsStr, boxRect.right - inkBoldPaint.measureText(minsStr), totalListeningY, inkBoldPaint)

    // Vector Barcode
    val bars = generateBarcodePattern(receipt.barcodeSeed)
    val barcodeW = boxW * 0.76f
    val barcodeLeft = boxRect.centerX() - barcodeW / 2f
    val totalUnits = bars.sum().toFloat().coerceAtLeast(1f)
    val unitW = barcodeW / totalUnits
    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = RECEIPT_INK_INT }
    var bx = barcodeLeft
    bars.forEachIndexed { idx, wUnits ->
        val w = wUnits * unitW
        if (idx % 2 == 0) {
            canvas.drawRect(bx, barcodeTop, bx + w, barcodeTop + barcodeH, barPaint)
        }
        bx += w
    }

    canvas.restore()

    // Stamp equipped Nocty Critter mascot in bottom-right corner
    val critterDef = CritterCatalog.findById(activeCritterId)
    val critterBmp = BitmapFactory.decodeResource(context.resources, critterDef.previewRes)
    if (critterBmp != null) {
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(170, 14, 16, 22)
        }
        val badgeRect = RectF(targetW - 220f, targetH - 220f, targetW - 44f, targetH - 44f)
        canvas.drawRoundRect(badgeRect, 88f, 88f, badgePaint)
        canvas.drawBitmap(critterBmp, null, RectF(targetW - 202f, targetH - 202f, targetW - 62f, targetH - 62f), null)
        critterBmp.recycle()
    }
    output
}

private fun buildDashedLine(paint: TextPaint, maxWidth: Float): String {
    val sb = StringBuilder()
    while (paint.measureText("$sb- ") <= maxWidth) {
        sb.append("- ")
    }
    return sb.toString().trimEnd()
}

private suspend fun saveSlipToGallery(
    context: Context,
    template: SlipTemplateId,
    receipt: SlipReceiptModel,
    activeCritterId: String = "kapibara"
): Boolean = runCatching {
    val bmp = renderSlipNoctyBitmap1080x1920(context, template, receipt, activeCritterId)
    val fileName = "NOCTY_Slip_${System.currentTimeMillis()}.png"
    val saved = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/NOCTY")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false
            resolver.openOutputStream(uri)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } else {
            @Suppress("DEPRECATION")
            val picturesDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "NOCTY"
            ).apply { mkdirs() }
            val outFile = File(picturesDir, fileName)
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DATA, outFile.absolutePath)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            }
            context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            true
        }
    }
    bmp.recycle()
    saved
}.getOrDefault(false)

private suspend fun shareSlipStoryImage(
    context: Context,
    template: SlipTemplateId,
    receipt: SlipReceiptModel,
    activeCritterId: String = "kapibara",
    isIndonesian: Boolean
): Boolean = runCatching {
    val bmp = renderSlipNoctyBitmap1080x1920(context, template, receipt, activeCritterId)
    val uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val outFile = File(dir, "nocty_slip_story.png")
        FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }
    bmp.recycle()

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(
            Intent.EXTRA_TEXT,
            "Slip Nocty • ${receipt.listenerHandle.removePrefix("LISTENER: ")} (${receipt.totalMinutes} MINS) #NOCTY"
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooserTitle = if (isIndonesian) "Bagikan Slip Nocty" else "Share Slip Nocty"
    context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    true
}.getOrDefault(false)
