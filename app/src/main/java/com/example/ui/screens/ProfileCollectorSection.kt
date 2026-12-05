package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import com.example.data.model.CritterCatalog
import com.example.data.model.CritterDefinition
import com.example.data.model.CritterEvolutionStage
import com.example.data.model.CritterGamificationState
import com.example.data.model.CritterPack
import com.example.data.model.CritterRarity
import com.example.data.model.NoctyCritterArtwork
import com.example.data.model.SecretDeluxeIridescentFrame
import com.example.data.model.SonicTier
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme

@Composable
internal fun NoctyCrittersCollectorSection(
    critterState: CritterGamificationState,
    dailyStreak: Int,
    evolutionStage: CritterEvolutionStage,
    currentTier: SonicTier,
    listeningMinutes: Int,
    isPlaying: Boolean,
    isIndonesian: Boolean,
    onInspectCritter: (CritterDefinition) -> Unit,
    onSelectCritter: (String) -> Unit,
    onOpenCapsule: () -> Unit,
    onOpenTierSheet: () -> Unit
) {
    val activeCritter = remember(critterState.activeCritterId) {
        CritterCatalog.findById(critterState.activeCritterId)
    }
    val (activeRes, activeAnim) = CritterCatalog.resolvePoseDrawable(
        critterId = activeCritter.id,
        isPlaying = isPlaying,
        isBuffering = false,
        isNight = false
    )
    val starterCritter = remember { CritterCatalog.findById("kapibara") }
    val botanicalCritters = remember {
        CritterCatalog.allCritters.filter { it.pack == CritterPack.BOTANICAL_PACK }
    }
    val deluxeCritters = remember {
        CritterCatalog.allCritters.filter { it.pack == CritterPack.SECRET_DELUXE_3D }
    }
    val botanicalOwnedCount = botanicalCritters.count { it.id in critterState.unlockedCritterIds }
    val canOpenCapsule = critterState.vinylCoins >= CritterCatalog.CAPSULE_COST_COINS

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xCC141417),
        border = BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.08f))
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header: Nocty Critters + Vinyl Coins + Sonic Tier trigger
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isIndonesian) "Nocty Critters & Kapsul" else "Nocty Critters & Capsules",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = if (isIndonesian) {
                            "${critterState.unlockedCritterIds.size}/${CritterCatalog.allCritters.size} Koleksi • Evolusi: ${evolutionStage.labelId}"
                        } else {
                            "${critterState.unlockedCritterIds.size}/${CritterCatalog.allCritters.size} Collected • Stage: ${evolutionStage.labelEn}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.66f)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFFCF70).copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color(0xFFFFCF70).copy(alpha = 0.62f))
                ) {
                    Text(
                        text = "${critterState.vinylCoins} 💿",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFFFFDF8E),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Active Companion Spotlight + Tier Shortcut
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                    .clickable { onInspectCritter(activeCritter) }
                    .padding(12.dp)
                    .testTag("critter_active_spotlight"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NoctyCritterArtwork(
                    resId = activeRes,
                    isAnimatedWebp = activeAnim,
                    contentDescription = activeCritter.name,
                    isDeluxeMythic = activeCritter.pack == CritterPack.SECRET_DELUXE_3D,
                    size = (64f * evolutionStage.scaleFactor).dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (isIndonesian) "TEMAN DENGAR AKTIF" else "ACTIVE COMPANION",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = TextUnit(9.5f, TextUnitType.Sp),
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = NoctyPalette.AuroraViolet
                    )
                    Text(
                        text = activeCritter.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = if (isIndonesian) activeCritter.subtitleId else activeCritter.subtitleEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = currentTier.accentColor.copy(alpha = 0.2f),
                    border = BorderStroke(0.9.dp, currentTier.accentColor.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenTierSheet)
                        .testTag("critter_tier_shortcut")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = currentTier.accentColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "T${currentTier.tierNumber}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                    }
                }
            }

            // Daily Vinyl Coin Missions + Open Vinyl Capsule Gacha CTA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isIndonesian) {
                            "Misi Harian: ${critterState.dailyPlaysCount.coerceAtMost(5)}/5 Lagu (+25 💿)"
                        } else {
                            "Daily Mission: ${critterState.dailyPlaysCount.coerceAtMost(5)}/5 Plays (+25 💿)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (critterState.dailyMissionPlaysClaimed) NoctyPalette.SuccessMint else Color.White.copy(alpha = 0.85f)
                    )
                    if (critterState.dailyMissionPlaysClaimed) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = NoctyPalette.SuccessMint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isIndonesian) {
                            "Bagikan 1 Slip Nocty / Kartu Lirik (+35 💿)"
                        } else {
                            "Share 1 Slip Nocty / Lyric Card (+35 💿)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (critterState.dailyMissionSlipShared) NoctyPalette.SuccessMint else Color.White.copy(alpha = 0.85f)
                    )
                    if (critterState.dailyMissionSlipShared) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = NoctyPalette.SuccessMint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Button(
                    onClick = onOpenCapsule,
                    enabled = canOpenCapsule,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                        disabledContainerColor = Color.White.copy(alpha = 0.16f),
                        disabledContentColor = Color.White.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("profile_open_capsule_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isIndonesian) {
                            "Buka Kapsul Vinyl (${CritterCatalog.CAPSULE_COST_COINS} Koin)"
                        } else {
                            "Open Vinyl Capsule (${CritterCatalog.CAPSULE_COST_COINS} Coins)"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Starter + Series 1: Botanical Pack horizontal/grid row
            Text(
                text = if (isIndonesian) {
                    "Starter & Seri 1: Botanical Pack ($botanicalOwnedCount/6)"
                } else {
                    "Starter & Series 1: Botanical Pack ($botanicalOwnedCount/6)"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                itemsIndexed(listOf(starterCritter) + botanicalCritters) { _, def ->
                    val unlocked = def.id in critterState.unlockedCritterIds
                    val equipped = def.id == critterState.activeCritterId
                    val rarityColor = Color(def.rarity.accentHex)
                    Column(
                        modifier = Modifier
                            .width(106.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (equipped) rarityColor.copy(alpha = 0.16f)
                                else Color.White.copy(alpha = 0.06f)
                            )
                            .border(
                                width = if (equipped) 1.4.dp else 0.9.dp,
                                color = if (equipped) rarityColor else Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                if (unlocked && def.id != critterState.activeCritterId && def.id != "kapibara") {
                                    onInspectCritter(def)
                                } else {
                                    onInspectCritter(def)
                                }
                            }
                            .padding(10.dp)
                            .testTag("critter_card_${def.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NoctyCritterArtwork(
                            resId = def.previewRes,
                            isAnimatedWebp = false,
                            contentDescription = def.name,
                            isLocked = !unlocked,
                            size = 64.dp
                        )
                        Text(
                            text = if (unlocked) def.name else "???",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (equipped) rarityColor else Color.White.copy(alpha = 0.10f)
                        ) {
                            Text(
                                text = when {
                                    equipped -> if (isIndonesian) "Dipasang" else "Equipped"
                                    unlocked -> if (isIndonesian) def.rarity.labelId else def.rarity.labelEn
                                    else -> if (isIndonesian) "Terkunci" else "Locked"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = TextUnit(9.5f, TextUnitType.Sp),
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (equipped) Color.Black else Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Dual Secret Deluxe 3D (Mythic) Slots: Aether & Mochi
            Text(
                text = if (isIndonesian) "Secret Deluxe 3D (Mythic)" else "Secret Deluxe 3D (Mythic)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFEBD2FF)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                deluxeCritters.forEach { def ->
                    val unlocked = def.id in critterState.unlockedCritterIds
                    val equipped = def.id == critterState.activeCritterId
                    val progressLabel = if (def.id == "deluxe_aether") {
                        if (isIndonesian) "Botanical: $botanicalOwnedCount/6" else "Botanical: $botanicalOwnedCount/6"
                    } else {
                        if (isIndonesian) {
                            "Streak $dailyStreak/30d • Kapsul ${critterState.openedCapsulesCount}/50"
                        } else {
                            "Streak $dailyStreak/30d • Capsules ${critterState.openedCapsulesCount}/50"
                        }
                    }
                    SecretDeluxeIridescentFrame(
                        isUnlocked = unlocked,
                        cornerRadius = 20.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(186.dp)
                            .clickable { onInspectCritter(def) }
                            .testTag("critter_deluxe_${def.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Spacer(modifier = Modifier.height(10.dp))
                            NoctyCritterArtwork(
                                resId = def.previewRes,
                                isAnimatedWebp = false,
                                contentDescription = def.name,
                                isLocked = !unlocked,
                                isDeluxeMythic = true,
                                size = 82.dp
                            )
                            Text(
                                text = if (unlocked) def.name else "???",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = when {
                                    equipped -> if (isIndonesian) "Aktif Dipasang ★" else "Active Equipped ★"
                                    unlocked -> if (isIndonesian) "Ketuk untuk Pasang (5 Pose)" else "Tap to Equip (5 Poses)"
                                    else -> progressLabel
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = TextUnit(10f, TextUnitType.Sp)
                                ),
                                color = if (equipped) Color(0xFF7CF2B9) else Color.White.copy(alpha = 0.72f),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SonicTierProgressSheet(
    currentTier: SonicTier,
    listeningMinutes: Int,
    unlockedCritterCount: Int,
    isIndonesian: Boolean,
    onDismiss: () -> Unit
) {
    val colors = NoctyTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val effectiveHours = (listeningMinutes / 60) + (unlockedCritterCount * 2)
    val nextTier = SonicTier.nextTier(currentTier)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xF513151C) else Color(0xF8F7F9FC),
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isIndonesian) "6 Kasta Sonic Permanen" else "6 Permanent Sonic Tiers",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            Text(
                text = if (isIndonesian) {
                    "Kekuatan Sonic: $effectiveHours jam efektif ($listeningMinutes mnt putar + $unlockedCritterCount koleksi Critter)."
                } else {
                    "Sonic Power: $effectiveHours effective hrs ($listeningMinutes min played + $unlockedCritterCount Critters)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            if (nextTier != null) {
                val progress = ((effectiveHours - currentTier.minEffectiveHours).toFloat() /
                    (nextTier.minEffectiveHours - currentTier.minEffectiveHours).coerceAtLeast(1)).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    color = nextTier.accentColor,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape)
                )
            }

            SonicTier.entries.forEach { tier ->
                val unlocked = tier.tierNumber <= currentTier.tierNumber
                val isCurrent = tier == currentTier
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isCurrent) tier.accentColor.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(
                        width = if (isCurrent) 1.3.dp else 0.8.dp,
                        color = if (isCurrent) tier.accentColor else Color.White.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = tier.accentColor.copy(alpha = if (unlocked) 0.25f else 0.08f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (unlocked) Icons.Rounded.WorkspacePremium else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (unlocked) tier.accentColor else Color.White.copy(alpha = 0.4f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tier ${tier.tierNumber} • ${if (isIndonesian) tier.titleId else tier.titleEn}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (isIndonesian) tier.subtitleId else tier.subtitleEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                        Text(
                            text = "${tier.minEffectiveHours}h",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = tier.accentColor
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun CritterInspectorSheet(
    critter: CritterDefinition,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    evolutionStage: CritterEvolutionStage,
    botanicalCollected: Int,
    dailyStreak: Int,
    openedCapsules: Int,
    isIndonesian: Boolean,
    onEquip: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NoctyTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPoseIndex by remember(critter.id) { mutableIntStateOf(0) }
    val shownRes = critter.poses.getOrElse(selectedPoseIndex) { critter.previewRes }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xF513151C) else Color(0xF8F7F9FC),
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isUnlocked) critter.name else "???",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            Text(
                text = if (isIndonesian) {
                    "${critter.pack.labelId} • ${critter.rarity.labelId}"
                } else {
                    "${critter.pack.labelEn} • ${critter.rarity.labelEn}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = Color(critter.rarity.accentHex)
            )
            NoctyCritterArtwork(
                resId = shownRes,
                isAnimatedWebp = false,
                contentDescription = critter.name,
                isLocked = !isUnlocked,
                isDeluxeMythic = critter.pack == CritterPack.SECRET_DELUXE_3D,
                size = 152.dp
            )
            Text(
                text = if (isUnlocked) {
                    if (isIndonesian) critter.subtitleId else critter.subtitleEn
                } else {
                    val baseHint = if (isIndonesian) critter.unlockHintId else critter.unlockHintEn
                    when (critter.id) {
                        "deluxe_aether" -> "$baseHint ($botanicalCollected/6)"
                        "deluxe_mochi" -> "$baseHint (Streak $dailyStreak/30 • Kapsul $openedCapsules/50)"
                        else -> baseHint
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )

            if (isUnlocked && critter.poses.size > 1) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    critter.poses.forEachIndexed { idx, _ ->
                        val active = idx == selectedPoseIndex
                        Surface(
                            shape = CircleShape,
                            color = if (active) Color.White else Color.White.copy(alpha = 0.10f),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { selectedPoseIndex = idx }
                        ) {
                            Text(
                                text = "Pose ${idx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.Black else Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (isUnlocked) {
                Button(
                    onClick = onEquip,
                    enabled = !isEquipped,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("critter_equip_button")
                ) {
                    Text(
                        text = when {
                            isEquipped -> if (isIndonesian) "Sedang Dipasang (${evolutionStage.labelId})" else "Currently Equipped (${evolutionStage.labelEn})"
                            isIndonesian -> "Pasang sebagai Teman Dengar"
                            else -> "Equip as Active Companion"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isIndonesian) "Tutup" else "Close")
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MysteryCapsuleRevealSheet(
    critter: CritterDefinition,
    isNewUnlock: Boolean,
    deluxeUnlocks: List<String>,
    isIndonesian: Boolean,
    onEquip: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NoctyTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xF513151C) else Color(0xF8F7F9FC),
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isNewUnlock) {
                    if (isIndonesian) "Kapsul Vinyl Terbuka!" else "Vinyl Capsule Unlocked!"
                } else {
                    if (isIndonesian) "Duplikat (+35 Koin Vinyl)" else "Duplicate (+35 Vinyl Coins)"
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color(critter.rarity.accentHex)
            )
            NoctyCritterArtwork(
                resId = critter.previewRes,
                isAnimatedWebp = false,
                contentDescription = critter.name,
                size = 146.dp
            )
            Text(
                text = critter.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )
            Text(
                text = if (isIndonesian) critter.subtitleId else critter.subtitleEn,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            if (deluxeUnlocks.isNotEmpty()) {
                val names = deluxeUnlocks.joinToString(", ") { CritterCatalog.findById(it).name }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF28193D),
                    border = BorderStroke(1.2.dp, Color(0xFFC084FC))
                ) {
                    Text(
                        text = if (isIndonesian) {
                            "SECRET DELUXE 3D TERBUKA: $names!"
                        } else {
                            "SECRET DELUXE 3D UNLOCKED: $names!"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF6EAFF),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isIndonesian) "Simpan" else "Collect")
                }
                Button(
                    onClick = onEquip,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isIndonesian) "Pasang" else "Equip", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
