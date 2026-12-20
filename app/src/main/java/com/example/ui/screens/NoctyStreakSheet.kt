package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CoupleStreakState
import com.example.data.model.NoctyStreakState
import com.example.data.model.SocialUserProfile
import com.example.data.model.StreakMilestoneStatus
import com.example.data.model.StreakPreviewOverride
import com.example.data.model.StreakSheetTab
import com.example.data.model.StreakTier
import com.example.data.model.StreakVisualMood
import com.example.data.model.UserProfile
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.NoctyFlameMascot
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoctyStreakSheet(
    profile: UserProfile,
    streakState: NoctyStreakState,
    coupleState: CoupleStreakState,
    socialUsers: List<SocialUserProfile>,
    myCoupleInviteCode: String,
    onToggleShowOnHome: (Boolean) -> Unit,
    onPlayOneTrack: () -> Unit,
    onPairCoupleFriend: (SocialUserProfile) -> Unit,
    onPairCoupleByCode: (String) -> Boolean,
    onUnpairCouple: () -> Unit,
    onPokeCouplePartner: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalNoctyStrings.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableStateOf(StreakSheetTab.SOLO) }
    var previewOverride by remember { mutableStateOf(StreakPreviewOverride.LIVE) }
    var showPreviewSelector by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var isSharingCard by remember { mutableStateOf(false) }

    val displaySolo = remember(streakState, previewOverride) {
        streakState.withPreviewOverride(previewOverride)
    }

    val activeTier = if (selectedTab == StreakSheetTab.COUPLE && coupleState.isPaired) {
        coupleState.effectiveTier
    } else {
        displaySolo.tier
    }
    val activeMood = if (selectedTab == StreakSheetTab.COUPLE) {
        if (coupleState.isPaired && (coupleState.count > 0 || coupleState.bothLitToday)) {
            StreakVisualMood.NORMAL
        } else {
            StreakVisualMood.EXTINGUISHED
        }
    } else {
        displaySolo.visualMood
    }

    val ambientGlowColor = when (activeMood) {
        StreakVisualMood.FROZEN -> Color(0xFF7DD3FC)
        StreakVisualMood.EXTINGUISHED -> Color(0xFF334155)
        StreakVisualMood.AT_RISK -> activeTier.glowColor.copy(alpha = 0.55f)
        StreakVisualMood.NORMAL -> activeTier.glowColor
    }

    val statusPillText = when (selectedTab) {
        StreakSheetTab.SOLO -> when (displaySolo.visualMood) {
            StreakVisualMood.AT_RISK ->
                if (isIndo) "Hampir padam! Putar 1 lagu sekarang" else "Almost out! Play 1 track now"
            StreakVisualMood.FROZEN ->
                if (isIndo) "Membeku • Diselamatkan Token Freeze" else "Frozen • Saved by Freeze Token"
            StreakVisualMood.EXTINGUISHED ->
                if (isIndo) "Api Padam" else "Flame Out"
            StreakVisualMood.NORMAL -> when {
                displaySolo.count == 1 -> if (isIndo) "Api Dimulai" else "Spark Lit"
                displaySolo.litToday -> if (isIndo) "Streak Aktif" else "Streak Active"
                else -> if (isIndo) "Putar 1 Lagu Hari Ini" else "Play 1 Track Today"
            }
        }
        StreakSheetTab.COUPLE -> when {
            !coupleState.isPaired -> if (isIndo) "Streak Couple" else "Couple Streak"
            coupleState.bothLitToday -> if (isIndo) "Menyala Bersama" else "Lit Together"
            coupleState.waitingForPartner ->
                if (isIndo) "Menunggu ${coupleState.partnerName.substringBefore(" ")}" else "Waiting for ${coupleState.partnerName.substringBefore(" ")}"
            else -> if (isIndo) "Streak Couple" else "Couple Streak"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF07070A),
        contentColor = Color.White,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF07070A))
                .drawBehind {
                    val alpha = if (activeMood == StreakVisualMood.EXTINGUISHED) 0.10f else 0.24f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ambientGlowColor.copy(alpha = alpha),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.20f),
                            radius = size.width * 0.78f
                        ),
                        radius = size.width * 0.78f,
                        center = Offset(size.width * 0.5f, size.height * 0.20f)
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                // Sheet Handle
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.24f))
                    )
                }

                // Header: Status Pill + Solo | Couple Capsule Switcher + Info Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = when (activeMood) {
                            StreakVisualMood.FROZEN -> Color(0xFF7DD3FC).copy(alpha = 0.16f)
                            StreakVisualMood.AT_RISK -> Color(0xFFF97316).copy(alpha = 0.18f)
                            else -> Color.White.copy(alpha = 0.08f)
                        },
                        border = BorderStroke(
                            width = 0.8.dp,
                            color = when (activeMood) {
                                StreakVisualMood.FROZEN -> Color(0xFFBAE6FD).copy(alpha = 0.45f)
                                StreakVisualMood.AT_RISK -> Color(0xFFF97316).copy(alpha = 0.45f)
                                else -> Color.White.copy(alpha = 0.14f)
                            }
                        ),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = statusPillText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = when (activeMood) {
                                StreakVisualMood.FROZEN -> Color(0xFFBAE6FD)
                                StreakVisualMood.AT_RISK -> Color(0xFFFDBA74)
                                else -> Color.White.copy(alpha = 0.90f)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Solo | Couple Capsule Switcher
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StreakTabChip(
                                label = "Solo",
                                selected = selectedTab == StreakSheetTab.SOLO,
                                onClick = { selectedTab = StreakSheetTab.SOLO },
                                modifier = Modifier.testTag("streak_tab_solo")
                            )
                            StreakTabChip(
                                label = "Couple",
                                selected = selectedTab == StreakSheetTab.COUPLE,
                                onClick = { selectedTab = StreakSheetTab.COUPLE },
                                modifier = Modifier.testTag("streak_tab_couple")
                            )
                        }
                    }

                    IconButton(
                        onClick = { showInfoDialog = true },
                        modifier = Modifier.testTag("streak_info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = if (isIndo) "Apa itu Streak?" else "What is Streak?",
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (selectedTab == StreakSheetTab.SOLO) {
                        SoloStreakContent(
                            state = displaySolo,
                            isIndo = isIndo,
                            previewOverride = previewOverride,
                            showPreviewSelector = showPreviewSelector,
                            onTogglePreviewSelector = { showPreviewSelector = !showPreviewSelector },
                            onSelectPreviewOverride = { previewOverride = it },
                            onToggleShowOnHome = onToggleShowOnHome
                        )
                    } else {
                        NoctyCoupleStreakContent(
                            profile = profile,
                            coupleState = coupleState,
                            socialUsers = socialUsers,
                            myInviteCode = myCoupleInviteCode,
                            isIndonesian = isIndo,
                            onPairFriend = onPairCoupleFriend,
                            onPairByCode = onPairCoupleByCode,
                            onUnpairCouple = onUnpairCouple,
                            onPokePartner = onPokeCouplePartner
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // Bottom Action Buttons
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val needsTrackToday = if (selectedTab == StreakSheetTab.SOLO) {
                        !displaySolo.litToday
                    } else {
                        coupleState.isPaired && !coupleState.myLitToday
                    }

                    Button(
                        onClick = {
                            if (needsTrackToday) {
                                onPlayOneTrack()
                            } else {
                                onDismiss()
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF07070A)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("streak_primary_cta")
                    ) {
                        if (needsTrackToday) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = when {
                                needsTrackToday && isIndo -> "Putar 1 Lagu"
                                needsTrackToday -> "Play 1 Track"
                                isIndo -> "Lanjutkan"
                                else -> "Continue"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (isSharingCard) return@OutlinedButton
                            isSharingCard = true
                            scope.launch {
                                val bmp = renderStreakCardBitmap9x16(
                                    context = context,
                                    streakState = displaySolo,
                                    coupleState = if (selectedTab == StreakSheetTab.COUPLE && coupleState.isPaired) coupleState else null,
                                    username = profile.username,
                                    isIndonesian = isIndo
                                )
                                val shareMsg = if (selectedTab == StreakSheetTab.COUPLE && coupleState.isPaired) {
                                    if (isIndo) {
                                        "🔥 Couple Streak ${coupleState.count} hari bareng ${coupleState.partnerName} di NOCTY!"
                                    } else {
                                        "🔥 ${coupleState.count}-day Couple Streak with ${coupleState.partnerName} on NOCTY!"
                                    }
                                } else {
                                    if (isIndo) {
                                        "🔥 Streak NOCTY-ku sudah ${displaySolo.count} hari (${displaySolo.tier.title})!"
                                    } else {
                                        "🔥 My NOCTY Streak is ${displaySolo.count} days (${displaySolo.tier.title})!"
                                    }
                                }
                                val ok = shareSocialCardBitmap(
                                    context = context,
                                    fileName = "nocty_streak_card_${System.currentTimeMillis()}.png",
                                    shareText = shareMsg,
                                    chooserTitle = if (isIndo) "Bagikan Kartu Streak 9:16" else "Share Streak Card 9:16",
                                    bitmap = bmp
                                )
                                if (!ok) {
                                    Toast.makeText(
                                        context,
                                        if (isIndo) "Gagal membuat kartu streak." else "Failed to share streak card.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                isSharingCard = false
                            }
                        },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("streak_share_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isIndo) "Bagikan 9:16" else "Share 9:16",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = Color(0xFF13141B),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.80f),
            title = {
                Text(if (isIndo) "Apa itu Streak NOCTY?" else "What is NOCTY Streak?")
            },
            text = {
                Text(
                    if (isIndo) {
                        "• Putar minimal 1 lagu setiap hari untuk menyalakan api dan naik ke 10 Tier evolusi (Ember hingga Nocty Aurora 365 hari).\n\n" +
                            "• Token Freeze (3x per bulan): Jika kamu absen 1 hari, 1 Token Freeze otomatis dipakai agar streak membeku aman dan tidak padam. Kuota reset setiap tanggal 1.\n\n" +
                            "• Streak Couple: Pasangkan dengan 1 teman agar api menyala saat kalian berdua memutar lagu di hari yang sama."
                    } else {
                        "• Play at least 1 track every day to keep your flame lit and unlock 10 evolution tiers (Ember up to 365-day Nocty Aurora).\n\n" +
                            "• Freeze Tokens (3x per month): Missing 1 day automatically consumes a Freeze Token to protect your streak in ice. Quota resets on the 1st of each month.\n\n" +
                            "• Couple Streak: Pair with 1 friend to grow a shared flame when both of you listen each day."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text(if (isIndo) "Mengerti" else "Got it", color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun SoloStreakContent(
    state: NoctyStreakState,
    isIndo: Boolean,
    previewOverride: StreakPreviewOverride,
    showPreviewSelector: Boolean,
    onTogglePreviewSelector: () -> Unit,
    onSelectPreviewOverride: (StreakPreviewOverride) -> Unit,
    onToggleShowOnHome: (Boolean) -> Unit
) {
    val animatedCount = remember { Animatable(0f) }
    LaunchedEffect(state.count, state.visualMood) {
        animatedCount.snapTo(0f)
        animatedCount.animateTo(
            targetValue = state.count.toFloat(),
            animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
        )
    }

    val numberColor = when (state.visualMood) {
        StreakVisualMood.FROZEN -> Color(0xFF7DD3FC)
        StreakVisualMood.EXTINGUISHED -> Color(0xFF64748B)
        StreakVisualMood.AT_RISK -> Color(0xFFFDBA74)
        StreakVisualMood.NORMAL -> state.tier.mainColor
    }

    // Hero Mascot
    NoctyFlameMascot(
        tier = state.tier,
        mood = state.visualMood,
        size = 166.dp,
        interactive = true,
        showBackgroundGlow = true,
        modifier = Modifier.testTag("streak_hero_mascot")
    )

    // Tier Pill
    Surface(
        shape = CircleShape,
        color = numberColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, numberColor.copy(alpha = 0.36f))
    ) {
        val accessoryText = if (isIndo) state.tier.accessoryLabelId else state.tier.accessoryLabelEn
        Text(
            text = "Tier ${state.level} • ${state.tier.title} • $accessoryText",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }

    // Glowing Count-Up Number
    Text(
        text = animatedCount.value.roundToInt().toString(),
        style = MaterialTheme.typography.displayLarge.copy(
            fontSize = 68.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFeatureSettings = "tnum"
        ),
        color = numberColor,
        modifier = Modifier.testTag("streak_hero_count")
    )

    // Flanked horizontal dividers + Subtitle
    Row(
        modifier = Modifier.fillMaxWidth(0.84f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.14f))
        Text(
            text = if (isIndo) "Hari Beruntun" else "Day Streak",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.14f))
    }

    val descText = when (state.visualMood) {
        StreakVisualMood.AT_RISK ->
            if (isIndo) "Sisa ${state.hoursLeftToday} jam hari ini sebelum api padam."
            else "${state.hoursLeftToday}h left today before the flame goes out."
        StreakVisualMood.FROZEN ->
            if (isIndo) "1 Token Freeze melindungi streakmu hari ini. Putar 1 lagu untuk mencairkan!"
            else "1 Freeze Token saved your streak today. Play 1 track to thaw!"
        StreakVisualMood.EXTINGUISHED ->
            if (isIndo) "Putar 1 lagu sekarang untuk menyalakan kembali api streakmu."
            else "Play 1 track now to reignite your music streak."
        StreakVisualMood.NORMAL ->
            if (isIndo) "Putar minimal 1 lagu tiap hari untuk menjaga nyala & membuka tier baru."
            else "Play at least 1 track daily to keep the flame alive and unlock tiers."
    }
    Text(
        text = descText,
        style = MaterialTheme.typography.bodySmall,
        color = Color.White.copy(alpha = 0.68f),
        textAlign = TextAlign.Center,
        maxLines = 2
    )

    // 7-Day (Sen - Min) Glass Progress Card
    val dayNames = if (isIndo) listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    else listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.045f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("streak_week_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            dayNames.forEachIndexed { idx, label ->
                val isActive = state.weekDaysActive.getOrElse(idx) { false }
                val isFrozen = state.weekDaysFrozen.getOrElse(idx) { false }
                val isSeventhGift = idx == 6

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isActive -> state.tier.mainColor
                                    isFrozen -> Color(0xFF7DD3FC).copy(alpha = 0.24f)
                                    isSeventhGift -> Color.White.copy(alpha = 0.09f)
                                    else -> Color.White.copy(alpha = 0.05f)
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = when {
                                    isActive -> state.tier.coreColor.copy(alpha = 0.7f)
                                    isFrozen -> Color(0xFFBAE6FD).copy(alpha = 0.65f)
                                    isSeventhGift -> Color.White.copy(alpha = 0.20f)
                                    else -> Color.White.copy(alpha = 0.08f)
                                },
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isActive -> Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = label,
                                tint = Color(0xFF07070A),
                                modifier = Modifier.size(16.dp)
                            )
                            isFrozen -> Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = label,
                                tint = Color(0xFFBAE6FD),
                                modifier = Modifier.size(16.dp)
                            )
                            isSeventhGift -> Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = label,
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActive) Color.White else Color.White.copy(alpha = 0.56f),
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }

    // 3 Compact Metric Cards
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StreakMetricTile(
            value = "${state.longest}h",
            label = if (isIndo) "Terpanjang" else "Longest",
            modifier = Modifier.weight(1f)
        )
        StreakMetricTile(
            value = "${state.totalDays}h",
            label = if (isIndo) "Total Hari" else "Total Days",
            modifier = Modifier.weight(1f)
        )
        StreakMetricTile(
            value = "${state.recoveriesLeft}/3",
            label = if (isIndo) "Sisa Freeze\nbulan ini" else "Freezes\nthis month",
            accentColor = Color(0xFF7DD3FC),
            modifier = Modifier.weight(1f)
        )
    }

    // Next-level progress bar + Horizontal 10-tier gallery
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.045f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (state.status) {
                            StreakMilestoneStatus.TOP ->
                                if (isIndo) "Puncak Tertinggi Tercapai" else "Max Tier Reached"
                            StreakMilestoneStatus.NO_STREAK ->
                                if (isIndo) "Mulai Tier 1 • Ember" else "Start Tier 1 • Ember"
                            else -> {
                                val nextTier = state.tier.nextTier()
                                if (isIndo) {
                                    "Menuju ${nextTier?.title ?: "Tier Berikutnya"}"
                                } else {
                                    "Next: ${nextTier?.title ?: "Next Tier"}"
                                }
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = when (state.status) {
                            StreakMilestoneStatus.TOP -> "365d+"
                            StreakMilestoneStatus.NO_STREAK -> if (isIndo) "1 lagu lagi" else "1 track"
                            else -> if (isIndo) "${state.daysToNext} hari lagi" else "${state.daysToNext}d left"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = state.tier.coreColor
                    )
                }

                LinearProgressIndicator(
                    progress = { state.progress.coerceIn(0.03f, 1f) },
                    color = state.tier.mainColor,
                    trackColor = Color.White.copy(alpha = 0.08f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape)
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(StreakTier.entries, key = { it.tierNumber }) { itemTier ->
                    val unlocked = state.count >= itemTier.minDays || (state.count > 0 && itemTier.tierNumber <= state.level)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (unlocked) {
                            itemTier.mainColor.copy(alpha = 0.12f)
                        } else {
                            Color.White.copy(alpha = 0.03f)
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (itemTier == state.tier && state.count > 0) {
                                itemTier.mainColor.copy(alpha = 0.72f)
                            } else if (unlocked) {
                                itemTier.mainColor.copy(alpha = 0.25f)
                            } else {
                                Color.White.copy(alpha = 0.07f)
                            }
                        ),
                        modifier = Modifier.width(86.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                NoctyFlameMascot(
                                    tier = itemTier,
                                    mood = if (unlocked) StreakVisualMood.NORMAL else StreakVisualMood.EXTINGUISHED,
                                    size = 46.dp,
                                    interactive = false,
                                    showBackgroundGlow = false,
                                    modifier = Modifier.alpha(if (unlocked) 1f else 0.45f)
                                )
                                if (!unlocked) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF14151C)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.70f),
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = itemTier.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (unlocked) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (unlocked) Color.White else Color.White.copy(alpha = 0.52f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${itemTier.minDays}h",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unlocked) itemTier.coreColor else Color.White.copy(alpha = 0.42f)
                            )
                        }
                    }
                }
            }
        }
    }

    // Toggle "Tampilkan Streak di Beranda"
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.045f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isIndo) "Tampilkan Streak di Beranda" else "Show Streak on Home",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Text(
                    text = if (isIndo) "Kartu mini & maskot api di halaman Beranda" else "Mini streak card & mascot on Home screen",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.56f)
                )
            }
            Switch(
                checked = state.showStreakOnHome,
                onCheckedChange = onToggleShowOnHome,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF07070A),
                    checkedTrackColor = Color.White,
                    uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
                    uncheckedTrackColor = Color.White.copy(alpha = 0.14f)
                ),
                modifier = Modifier.testTag("streak_show_home_switch")
            )
        }
    }

    // Discreet Preview State (Debug)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.04f),
            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.10f)),
            modifier = Modifier
                .clickable(onClick = onTogglePreviewSelector)
                .testTag("streak_preview_debug_toggle")
        ) {
            Text(
                text = if (previewOverride == StreakPreviewOverride.LIVE) {
                    "Preview State (Debug)"
                } else {
                    "Preview: ${if (isIndo) previewOverride.labelId else previewOverride.labelEn}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        if (showPreviewSelector) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(StreakPreviewOverride.entries) { mode ->
                    val active = previewOverride == mode
                    Surface(
                        shape = CircleShape,
                        color = if (active) Color.White else Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .clickable { onSelectPreviewOverride(mode) }
                            .testTag("streak_preview_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = if (isIndo) mode.labelId else mode.labelEn,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color(0xFF07070A) else Color.White.copy(alpha = 0.82f),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = if (selected) Color.White else Color.Transparent,
        modifier = modifier
            .height(32.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color(0xFF07070A) else Color.White.copy(alpha = 0.70f)
            )
        }
    }
}

@Composable
private fun StreakMetricTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    accentColor: Color = Color.White
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.045f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.62f),
                textAlign = TextAlign.Center,
                lineHeight = 14.sp,
                maxLines = 2
            )
        }
    }
}
