package com.example.data.model

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R

enum class CritterRarity(
    val labelId: String,
    val labelEn: String,
    val accentHex: Long,
    val weight: Int
) {
    STARTER("Starter Maskot", "Starter Mascot", 0xFFF5B971, 0),
    COMMON("Common", "Common", 0xFF8BE29B, 55),
    RARE("Rare", "Rare", 0xFF70C5FF, 32),
    EPIC("Epic", "Epic", 0xFFF08AE8, 13),
    MYTHIC_SECRET_DELUXE("SECRET DELUXE", "SECRET DELUXE", 0xFFE5B8FF, 0)
}

enum class CritterPack(val labelId: String, val labelEn: String) {
    STARTER("Starter Resmi", "Official Starter"),
    BOTANICAL_PACK("Seri 1: Botanical Pack", "Series 1: Botanical Pack"),
    SECRET_DELUXE_3D("Secret Deluxe 3D", "Secret Deluxe 3D")
}

enum class CritterEvolutionStage(
    val minStreakDays: Int,
    val labelId: String,
    val labelEn: String,
    val scaleFactor: Float
) {
    KUNCUP(0, "Kuncup", "Sprout", 0.86f),
    BAYI(3, "Bayi", "Baby", 0.93f),
    REMAJA(7, "Remaja", "Teen", 1.0f),
    MASTER(14, "Master", "Master", 1.08f);

    companion object {
        fun forStreak(streakDays: Int): CritterEvolutionStage =
            entries.lastOrNull { streakDays >= it.minStreakDays } ?: KUNCUP
    }
}

enum class SonicTier(
    val tierNumber: Int,
    val minEffectiveHours: Int,
    val titleId: String,
    val titleEn: String,
    val subtitleId: String,
    val subtitleEn: String,
    val accentColor: Color
) {
    LISTENER(
        tierNumber = 1,
        minEffectiveHours = 0,
        titleId = "Listener",
        titleEn = "Listener",
        subtitleId = "Penikmat awal frekuensi kaca cair NOCTY.",
        subtitleEn = "Early frequency explorer in NOCTY liquid glass.",
        accentColor = Color(0xFF9FB4D6)
    ),
    CRATE_DIGGER(
        tierNumber = 2,
        minEffectiveHours = 5,
        titleId = "Crate Digger",
        titleEn = "Crate Digger",
        subtitleId = "Pengumpul rilisan terkurasi & lagu favorit malam.",
        subtitleEn = "Curated record hunter & late-night crate explorer.",
        accentColor = Color(0xFF6DD5FA)
    ),
    AUDIOPHILE(
        tierNumber = 3,
        minEffectiveHours = 15,
        titleId = "Audiophile",
        titleEn = "Audiophile",
        subtitleId = "Penjaga detail 5-Band EQ & kualitas lossless.",
        subtitleEn = "5-Band EQ precision & Hi-Fi audio connoisseur.",
        accentColor = Color(0xFF7CF2B9)
    ),
    SONIC_CURATOR(
        tierNumber = 4,
        minEffectiveHours = 35,
        titleId = "Sonic Curator",
        titleEn = "Sonic Curator",
        subtitleId = "Arsitek mood playlist & pendengar aktif Twin.",
        subtitleEn = "Mood playlist architect & active Twin curator.",
        accentColor = Color(0xFFFFCF70)
    ),
    AURA_ARCHITECT(
        tierNumber = 5,
        minEffectiveHours = 70,
        titleId = "Aura Architect",
        titleEn = "Aura Architect",
        subtitleId = "Perangkai suasana tengah malam & kolektor elit.",
        subtitleEn = "Midnight aura shaper & elite Nocty collector.",
        accentColor = Color(0xFFFF8BC2)
    ),
    NOCTY_SOVEREIGN(
        tierNumber = 6,
        minEffectiveHours = 150,
        titleId = "Nocty Sovereign",
        titleEn = "Nocty Sovereign",
        subtitleId = "Kasta tertinggi penikmat audio NOCTY permanen.",
        subtitleEn = "Highest permanent sonic mastery tier in NOCTY.",
        accentColor = Color(0xFFC8A6FF)
    );

    companion object {
        fun computeFor(listeningMinutes: Int, unlockedCritterCount: Int): SonicTier {
            val effectiveHours = (listeningMinutes / 60) + (unlockedCritterCount * 2)
            return entries.lastOrNull { effectiveHours >= it.minEffectiveHours } ?: LISTENER
        }

        fun nextTier(current: SonicTier): SonicTier? =
            entries.firstOrNull { it.tierNumber == current.tierNumber + 1 }
    }
}

data class CritterDefinition(
    val id: String,
    val name: String,
    val subtitleId: String,
    val subtitleEn: String,
    val pack: CritterPack,
    val rarity: CritterRarity,
    @DrawableRes val previewRes: Int,
    val poses: List<Int> = listOf(previewRes),
    val animatedListeningRes: Int? = null,
    val animatedWavingRes: Int? = null,
    val animatedSleepyRes: Int? = null,
    val unlockHintId: String,
    val unlockHintEn: String
)

object CritterCatalog {
    const val CAPSULE_COST_COINS = 100
    const val MOCHI_STREAK_TARGET = 30
    const val MOCHI_CAPSULE_TARGET = 50

    val allCritters: List<CritterDefinition> = listOf(
        CritterDefinition(
            id = "kapibara",
            name = "Kapibara",
            subtitleId = "Maskot utama penikmat musik tengah malam",
            subtitleEn = "Official midnight music companion mascot",
            pack = CritterPack.STARTER,
            rarity = CritterRarity.STARTER,
            previewRes = R.drawable.kapibara_music,
            poses = listOf(
                R.drawable.kapibara_helo,
                R.drawable.kapibara_music,
                R.drawable.kapibara_senang,
                R.drawable.kapibara_exayted,
                R.drawable.kapibara_marah
            ),
            animatedListeningRes = R.drawable.kapibara_listening,
            animatedWavingRes = R.drawable.kapibara_waving,
            animatedSleepyRes = R.drawable.kapibara_sleepy,
            unlockHintId = "Maskot Starter Resmi NOCTY",
            unlockHintEn = "Official NOCTY Starter Mascot"
        ),
        CritterDefinition(
            id = "critter_buah",
            name = "Berry Pop",
            subtitleId = "Manis segar untuk rotasi pop & lo-fi",
            subtitleEn = "Sweet groove buddy for pop & lo-fi",
            pack = CritterPack.BOTANICAL_PACK,
            rarity = CritterRarity.COMMON,
            previewRes = R.drawable.critter_buah,
            unlockHintId = "Buka dari Kapsul Vinyl (100 Koin)",
            unlockHintEn = "Open in Vinyl Capsule (100 Coins)"
        ),
        CritterDefinition(
            id = "critter_daun",
            name = "Daun Kuncup",
            subtitleId = "Pendengar tenang bernuansa akustik pagi",
            subtitleEn = "Calm acoustic & morning focus spirit",
            pack = CritterPack.BOTANICAL_PACK,
            rarity = CritterRarity.COMMON,
            previewRes = R.drawable.critter_daun,
            unlockHintId = "Buka dari Kapsul Vinyl (100 Koin)",
            unlockHintEn = "Open in Vinyl Capsule (100 Coins)"
        ),
        CritterDefinition(
            id = "critter_kacang",
            name = "Kacang Mungil",
            subtitleId = "Penjaga ritme santai & beat indie ringan",
            subtitleEn = "Chill rhythm & soft indie beat keeper",
            pack = CritterPack.BOTANICAL_PACK,
            rarity = CritterRarity.COMMON,
            previewRes = R.drawable.critter_kacang,
            unlockHintId = "Buka dari Kapsul Vinyl (100 Koin)",
            unlockHintEn = "Open in Vinyl Capsule (100 Coins)"
        ),
        CritterDefinition(
            id = "critter_semaksemak",
            name = "Semak Rimba",
            subtitleId = "Bersembunyi di balik harmoni ambient hutan",
            subtitleEn = "Hiding inside lush ambient harmonies",
            pack = CritterPack.BOTANICAL_PACK,
            rarity = CritterRarity.RARE,
            previewRes = R.drawable.critter_semaksemak,
            unlockHintId = "Buka dari Kapsul Vinyl (Rare)",
            unlockHintEn = "Open in Vinyl Capsule (Rare)"
        ),
        CritterDefinition(
            id = "critter_kaktus",
            name = "Kaktus Gurun",
            subtitleId = "Tegar menemani sesi maraton deep focus",
            subtitleEn = "Steadfast companion for deep focus marathons",
            pack = CritterPack.BOTANICAL_PACK,
            rarity = CritterRarity.RARE,
            previewRes = R.drawable.critter_kaktus,
            unlockHintId = "Buka dari Kapsul Vinyl (Rare)",
            unlockHintEn = "Open in Vinyl Capsule (Rare)"
        ),
        CritterDefinition(
            id = "critter_bunga",
            name = "Sakura Bloom",
            subtitleId = "Mekar penuh tiap melodi emosional berputar",
            subtitleEn = "Blooms vibrantly on emotional melodies",
            pack = CritterPack.BOTANICAL_PACK,
            rarity = CritterRarity.EPIC,
            previewRes = R.drawable.critter_bunga,
            unlockHintId = "Buka dari Kapsul Vinyl (Epic)",
            unlockHintEn = "Open in Vinyl Capsule (Epic)"
        ),
        CritterDefinition(
            id = "deluxe_aether",
            name = "Aether",
            subtitleId = "Rubah 3D monokrom berekor nebula kosmik",
            subtitleEn = "Sleek monochrome 3D fox with cosmic aura tail",
            pack = CritterPack.SECRET_DELUXE_3D,
            rarity = CritterRarity.MYTHIC_SECRET_DELUXE,
            previewRes = R.drawable.deluxe_aether_2,
            poses = listOf(
                R.drawable.deluxe_aether_1,
                R.drawable.deluxe_aether_2,
                R.drawable.deluxe_aether_3,
                R.drawable.deluxe_aether_4,
                R.drawable.deluxe_aether_5
            ),
            unlockHintId = "Kumpulkan seluruh 6 karakter Seri 1: Botanical Pack",
            unlockHintEn = "Collect all 6 Series 1: Botanical Pack critters"
        ),
        CritterDefinition(
            id = "deluxe_mochi",
            name = "Mochi",
            subtitleId = "Kelinci vinyl 3D berkilau telinga neon iridisens",
            subtitleEn = "Glossy white 3D vinyl bunny with iridescent ears",
            pack = CritterPack.SECRET_DELUXE_3D,
            rarity = CritterRarity.MYTHIC_SECRET_DELUXE,
            previewRes = R.drawable.deluxe_mochi_1,
            poses = listOf(
                R.drawable.deluxe_mochi_1,
                R.drawable.deluxe_mochi_2,
                R.drawable.deluxe_mochi_3,
                R.drawable.deluxe_mochi_4,
                R.drawable.deluxe_mochi_5
            ),
            unlockHintId = "Capai 30 Hari Listening Streak atau buka 50 Kapsul Vinyl",
            unlockHintEn = "Reach 30-Day Listening Streak or open 50 Vinyl Capsules"
        )
    )

    val botanicalPackIds: Set<String> = allCritters
        .filter { it.pack == CritterPack.BOTANICAL_PACK }
        .map { it.id }
        .toSet()

    fun findById(id: String?): CritterDefinition =
        allCritters.firstOrNull { it.id == id } ?: allCritters.first()

    fun checkAutoUnlocks(
        currentUnlocked: Set<String>,
        dailyStreak: Int,
        openedCapsulesCount: Int
    ): Set<String> {
        val next = currentUnlocked.toMutableSet()
        next.add("kapibara")
        if (botanicalPackIds.all { it in next }) {
            next.add("deluxe_aether")
        }
        if (dailyStreak >= MOCHI_STREAK_TARGET || openedCapsulesCount >= MOCHI_CAPSULE_TARGET) {
            next.add("deluxe_mochi")
        }
        return next
    }

    fun rollBotanicalCapsule(
        alreadyUnlocked: Set<String>,
        randomSeed: Long = System.nanoTime()
    ): CritterDefinition {
        val pool = allCritters.filter { it.pack == CritterPack.BOTANICAL_PACK }
        val rng = java.util.Random(randomSeed)
        // Weighted roll favoring unowned items gently while preserving rarity odds
        val weighted = pool.flatMap { def ->
            val boost = if (def.id !in alreadyUnlocked) 2 else 1
            List(def.rarity.weight * boost) { def }
        }
        return weighted[rng.nextInt(weighted.size)]
    }

    @DrawableRes
    fun resolvePoseDrawable(
        critterId: String?,
        isPlaying: Boolean,
        isBuffering: Boolean,
        isNight: Boolean,
        tapEmotionTick: Int = 0
    ): Pair<Int, Boolean> {
        val def = findById(critterId)
        if (def.id == "kapibara") {
            return when {
                tapEmotionTick > 0 && tapEmotionTick % 4 == 1 -> R.drawable.kapibara_exayted to false
                tapEmotionTick > 0 && tapEmotionTick % 4 == 2 -> R.drawable.kapibara_senang to false
                tapEmotionTick > 0 && tapEmotionTick % 4 == 3 -> R.drawable.kapibara_waving to true
                isBuffering -> R.drawable.kapibara_waving to true
                isPlaying -> R.drawable.kapibara_listening to true
                isNight -> R.drawable.kapibara_sleepy to true
                else -> R.drawable.kapibara_waving to true
            }
        }
        if (def.pack == CritterPack.SECRET_DELUXE_3D && def.poses.size >= 5) {
            val poseIdx = when {
                tapEmotionTick > 0 && tapEmotionTick % 3 == 1 -> 2
                tapEmotionTick > 0 && tapEmotionTick % 3 == 2 -> 3
                isBuffering -> 3
                isPlaying -> 1
                isNight -> 4
                else -> 0
            }
            return def.poses[poseIdx] to false
        }
        return def.previewRes to false
    }
}

@Composable
fun NoctyCritterArtwork(
    @DrawableRes resId: Int,
    isAnimatedWebp: Boolean,
    contentDescription: String?,
    isLocked: Boolean = false,
    isDeluxeMythic: Boolean = false,
    size: Dp = 76.dp,
    modifier: Modifier = Modifier
) {
    val floatTransition = rememberInfiniteTransition(label = "critterFloat")
    val floatOffsetDp by floatTransition.animateFloat(
        initialValue = if (isDeluxeMythic) -3.5f else -1.5f,
        targetValue = if (isDeluxeMythic) 3.5f else 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isDeluxeMythic) 2100 else 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatY"
    )
    val filter = if (isLocked) {
        ColorFilter.tint(Color(0xFF0A0C12), BlendMode.SrcIn)
    } else null

    Box(
        modifier = modifier
            .size(size)
            .offset(y = floatOffsetDp.dp),
        contentAlignment = Alignment.Center
    ) {
        if (!isLocked && isAnimatedWebp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            AndroidView(
                factory = { ctx ->
                    ImageView(ctx).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    }
                },
                update = { img ->
                    img.tag = resId
                    runCatching {
                        val source = ImageDecoder.createSource(img.resources, resId)
                        val drawable = ImageDecoder.decodeDrawable(source)
                        img.setImageDrawable(drawable)
                        (drawable as? AnimatedImageDrawable)?.start()
                    }.onFailure {
                        img.setImageResource(resId)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = resId),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                colorFilter = filter,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (isLocked) 0.92f else 1f)
            )
        }

        if (isLocked) {
            Surface(
                shape = CircleShape,
                color = Color(0xDD11131B),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
            ) {
                Text(
                    text = "???",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = TextUnit(11f, TextUnitType.Sp),
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun SecretDeluxeIridescentFrame(
    isUnlocked: Boolean,
    cornerRadius: Dp = 22.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shimmer = rememberInfiniteTransition(label = "iridescentBorder")
    val shift by shimmer.animateFloat(
        initialValue = 0f,
        targetValue = 600f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )
    val iridescentBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF7DF9FF),
            Color(0xFFC084FC),
            Color(0xFFFF7AD9),
            Color(0xFFFFE082),
            Color(0xFF7DF9FF)
        ),
        start = Offset(shift - 250f, 0f),
        end = Offset(shift + 220f, 260f)
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF1A152C).copy(alpha = if (isUnlocked) 0.88f else 0.72f),
                        Color(0xFF0D0F18).copy(alpha = 0.92f)
                    )
                )
            )
            .border(
                width = if (isUnlocked) 1.6.dp else 1.1.dp,
                brush = iridescentBrush,
                shape = RoundedCornerShape(cornerRadius)
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                content()
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                border = BorderStroke(0.8.dp, iridescentBrush)
            ) {
                Text(
                    text = "SECRET DELUXE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = TextUnit(8.5f, TextUnitType.Sp),
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = Color(0xFFF6EAFF),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}
