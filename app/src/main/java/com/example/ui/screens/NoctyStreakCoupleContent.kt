package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.data.model.CoupleStreakState
import com.example.data.model.SocialUserProfile
import com.example.data.model.StreakTier
import com.example.data.model.StreakVisualMood
import com.example.data.model.UserProfile
import com.example.ui.components.NoctyFlameMascot
import kotlin.math.roundToInt

@Composable
internal fun NoctyCoupleStreakContent(
    profile: UserProfile,
    coupleState: CoupleStreakState,
    socialUsers: List<SocialUserProfile>,
    myInviteCode: String,
    isIndonesian: Boolean,
    onPairFriend: (SocialUserProfile) -> Unit,
    onPairByCode: (String) -> Boolean,
    onUnpairCouple: () -> Unit,
    onPokePartner: (String) -> Unit
) {
    val context = LocalContext.current
    var codeInput by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf<String?>(null) }
    var showUnpairConfirm by remember { mutableStateOf(false) }
    var showInviteExpanded by remember { mutableStateOf(false) }

    val shareInviteLink = remember(myInviteCode) {
        "https://nocty-official.galleryarkan.my.id/twin?code=$myInviteCode"
    }

    if (!coupleState.isPaired) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Two placeholder avatars + shared extinguished flame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((-14).dp)
                ) {
                    CoupleAvatarBadge(
                        name = profile.displayName,
                        avatarUrl = profile.localAvatarUri ?: profile.avatarUrl,
                        isLit = false,
                        accent = Color(0xFFFF7A18)
                    )
                    NoctyFlameMascot(
                        tier = StreakTier.EMBER,
                        mood = StreakVisualMood.EXTINGUISHED,
                        size = 112.dp,
                        interactive = true,
                        showBackgroundGlow = false
                    )
                    CoupleAvatarBadge(
                        name = "?",
                        avatarUrl = null,
                        isLit = false,
                        accent = Color(0xFF94A3B8)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White.copy(alpha = 0.045f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isIndonesian) "Nyalakan Streak Couple" else "Start a Couple Streak",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = if (isIndonesian) {
                            "Pilih 1 teman atau pasangan. Api Couple menyala jika kalian berdua memutar minimal 1 lagu hari ini."
                        } else {
                            "Pair with 1 friend or partner. The Couple flame lights up when both of you play at least 1 track today."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )

                    Button(
                        onClick = { showInviteExpanded = !showInviteExpanded },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("couple_invite_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isIndonesian) "Undang Pasangan / Teman" else "Invite Partner / Friend",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val shareText = if (isIndonesian) {
                                "Yuk nyalakan Streak Couple di NOCTY! Pakai kode $myInviteCode atau buka: $shareInviteLink"
                            } else {
                                "Start a NOCTY Couple Streak with me! Use code $myInviteCode or open: $shareInviteLink"
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(
                                Intent.createChooser(
                                    intent,
                                    if (isIndonesian) "Bagikan Undangan Couple" else "Share Couple Invite"
                                )
                            )
                        },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("couple_share_link_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isIndonesian) "Bagikan Kode ($myInviteCode)" else "Share Code ($myInviteCode)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            if (showInviteExpanded || socialUsers.isNotEmpty()) {
                val suggestedFriends = remember(socialUsers) {
                    val mutuals = socialUsers.filter { it.isMutual }
                    val following = socialUsers.filter { it.isFollowing && !it.isMutual }
                    (mutuals + following + socialUsers).distinctBy { it.id }.take(10)
                }

                if (suggestedFriends.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isIndonesian) "Pilih dari Teman NOCTY" else "Pick from NOCTY Friends",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(suggestedFriends, key = { it.id }) { friend ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.White.copy(alpha = 0.05f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                                    modifier = Modifier
                                        .width(126.dp)
                                        .clickable { onPairFriend(friend) }
                                        .testTag("couple_friend_pick_${friend.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CoupleAvatarBadge(
                                            name = friend.displayName,
                                            avatarUrl = friend.avatarUrl,
                                            isLit = friend.currentTrack != null,
                                            accent = Color(0xFF10B981)
                                        )
                                        Text(
                                            text = friend.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "@${friend.username}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.56f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Pair via Friend / Couple Code
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.04f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isIndonesian) "Atau Masukkan Kode / Username" else "Or Enter Friend / Couple Code",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.80f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = codeInput,
                                onValueChange = {
                                    codeInput = it
                                    codeError = null
                                },
                                placeholder = {
                                    Text(
                                        text = "NCTY-... / CP-... / @username",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.42f)
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        val ok = onPairByCode(codeInput)
                                        if (!ok) {
                                            codeError = if (isIndonesian) {
                                                "Kode atau teman tidak ditemukan."
                                            } else {
                                                "Code or friend not found."
                                            }
                                        }
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color.White.copy(alpha = 0.45f),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("couple_code_input")
                            )
                            Button(
                                onClick = {
                                    val ok = onPairByCode(codeInput)
                                    if (!ok) {
                                        codeError = if (isIndonesian) {
                                            "Masukkan kode NCTY-/CP- atau @username teman."
                                        } else {
                                            "Enter a valid NCTY-/CP- code or friend @username."
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color.Black
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("couple_pair_submit")
                            ) {
                                Text(
                                    text = if (isIndonesian) "Hubungkan" else "Pair",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (codeError != null) {
                            Text(
                                text = codeError!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFB7185)
                            )
                        }
                    }
                }
            }
        }
        return
    }

    // Paired Couple Streak View
    val tier = coupleState.effectiveTier
    val mood = if (coupleState.count <= 0 && !coupleState.bothLitToday) {
        StreakVisualMood.EXTINGUISHED
    } else {
        StreakVisualMood.NORMAL
    }
    val animatedCount = remember { Animatable(0f) }
    LaunchedEffect(coupleState.count) {
        animatedCount.snapTo(0f)
        animatedCount.animateTo(
            targetValue = coupleState.count.toFloat(),
            animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 2 Avatars + 1 Shared NoctyFlameMascot between them
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CoupleAvatarBadge(
                    name = profile.displayName,
                    avatarUrl = profile.localAvatarUri ?: profile.avatarUrl,
                    isLit = coupleState.myLitToday,
                    accent = tier.mainColor
                )
                NoctyFlameMascot(
                    tier = tier,
                    mood = mood,
                    size = 138.dp,
                    interactive = true,
                    showBackgroundGlow = true
                )
                CoupleAvatarBadge(
                    name = coupleState.partnerName,
                    avatarUrl = coupleState.partnerAvatarUrl,
                    isLit = coupleState.partnerLitToday,
                    accent = tier.mainColor
                )
            }
        }

        // Names badge
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.06f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = profile.displayName.substringBefore(" "),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = tier.mainColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = coupleState.partnerName.substringBefore(" "),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }

        // Count-Up Number + Dividers
        Text(
            text = animatedCount.value.roundToInt().toString(),
            style = MaterialTheme.typography.displayLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum"
            ),
            color = if (mood == StreakVisualMood.EXTINGUISHED) Color(0xFF94A3B8) else tier.mainColor
        )

        Row(
            modifier = Modifier.fillMaxWidth(0.84f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.14f))
            Text(
                text = if (isIndonesian) "Hari Beruntun Bersama" else "Couple Day Streak",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.14f))
        }

        // Partner status & Poke button
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White.copy(alpha = 0.05f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val statusMessage = when {
                    coupleState.bothLitToday && isIndonesian ->
                        "Api Couple menyala penuh hari ini! Kalian berdua sudah memutar lagu."
                    coupleState.bothLitToday ->
                        "Couple flame is fully lit today! Both of you listened today."
                    coupleState.waitingForPartner && isIndonesian ->
                        "Menunggu ${coupleState.partnerName} memutar lagu hari ini"
                    coupleState.waitingForPartner ->
                        "Waiting for ${coupleState.partnerName} to play a track today"
                    coupleState.waitingForMe && isIndonesian ->
                        "${coupleState.partnerName} sudah memutar lagu hari ini! Putar 1 lagu yuk."
                    coupleState.waitingForMe ->
                        "${coupleState.partnerName} already played today! Your turn."
                    isIndonesian ->
                        "Putar minimal 1 lagu masing-masing hari ini untuk menyalakan Api Couple."
                    else ->
                        "Both of you play at least 1 track today to light up your Couple Flame."
                }
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center
                )

                if (coupleState.waitingForPartner || (!coupleState.partnerLitToday)) {
                    Button(
                        onClick = {
                            onPokePartner(coupleState.partnerName)
                            val pokeMsg = if (isIndonesian) {
                                "🔥 Colek Streak Couple dari @${profile.username}! Putar 1 lagu hari ini di NOCTY yuk: $shareInviteLink"
                            } else {
                                "🔥 Couple Streak nudge from @${profile.username}! Play 1 track today on NOCTY: $shareInviteLink"
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, pokeMsg)
                            }
                            context.startActivity(
                                Intent.createChooser(
                                    intent,
                                    if (isIndonesian) "Colek / Kirim Pengingat" else "Poke / Send Reminder"
                                )
                            )
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tier.mainColor.copy(alpha = 0.22f),
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.dp, tier.mainColor.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("couple_poke_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = tier.coreColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isIndonesian) "Colek / Kirim Pengingat" else "Poke / Send Reminder",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Couple compact stats
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CoupleMetricTile(
                value = if (coupleState.myLitToday) (if (isIndonesian) "Menyala" else "Lit") else (if (isIndonesian) "Belum" else "Idle"),
                label = if (isIndonesian) "Status Kamu" else "Your Status",
                active = coupleState.myLitToday,
                accent = tier.mainColor,
                modifier = Modifier.weight(1f)
            )
            CoupleMetricTile(
                value = "${coupleState.longest}h",
                label = if (isIndonesian) "Terpanjang" else "Longest",
                active = coupleState.longest > 0,
                accent = tier.mainColor,
                modifier = Modifier.weight(1f)
            )
            CoupleMetricTile(
                value = if (coupleState.partnerLitToday) (if (isIndonesian) "Menyala" else "Lit") else (if (isIndonesian) "Menunggu" else "Waiting"),
                label = coupleState.partnerName.substringBefore(" "),
                active = coupleState.partnerLitToday,
                accent = tier.mainColor,
                modifier = Modifier.weight(1f)
            )
        }

        TextButton(
            onClick = { showUnpairConfirm = true },
            modifier = Modifier
                .height(48.dp)
                .testTag("couple_unpair_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isIndonesian) "Putuskan Pasangan Couple" else "Unpair Couple",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.62f)
            )
        }
    }

    if (showUnpairConfirm) {
        AlertDialog(
            onDismissRequest = { showUnpairConfirm = false },
            containerColor = Color(0xFF13141B),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.78f),
            title = {
                Text(if (isIndonesian) "Putuskan Couple Streak?" else "Unpair Couple Streak?")
            },
            text = {
                Text(
                    if (isIndonesian) {
                        "Pasangan saat ini akan dilepas dari Streak Couple. Kamu bisa memasangkan ulang kapan saja."
                    } else {
                        "Your current partner will be disconnected from Couple Streak. You can pair again anytime."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUnpairConfirm = false
                        onUnpairCouple()
                    }
                ) {
                    Text(if (isIndonesian) "Putuskan" else "Unpair", color = Color(0xFFFB7185))
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnpairConfirm = false }) {
                    Text(if (isIndonesian) "Batal" else "Cancel", color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun CoupleAvatarBadge(
    name: String,
    avatarUrl: String?,
    isLit: Boolean,
    accent: Color
) {
    val ringColor = if (isLit) accent else Color.White.copy(alpha = 0.18f)
    Box(
        modifier = Modifier.size(64.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .border(2.dp, ringColor, CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.04f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = name.firstOrNull()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
        if (isLit) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .border(1.5.dp, Color(0xFF07070A), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun CoupleMetricTile(
    value: String,
    label: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.045f),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) accent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.08f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (active) Color.White else Color.White.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.56f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
