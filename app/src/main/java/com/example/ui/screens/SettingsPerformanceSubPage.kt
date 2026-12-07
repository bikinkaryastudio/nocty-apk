package com.example.ui.screens

import android.app.ActivityManager
import android.content.Context
import android.os.Debug
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BlurCircular
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NoctySettingsState
import com.example.data.model.PerformancePresetMode
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.IosInsetGroupedContainer
import com.example.ui.components.IosInsetGroupedNavRow
import com.example.ui.components.IosInsetGroupedToggleRow
import com.example.ui.components.IosSectionHeader
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyFontFamily
import com.example.ui.theme.NoctyTheme
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class BenchmarkPhase {
    IDLE,
    RUNNING,
    RESULT
}

private data class BenchmarkResultStats(
    val avgFps: Int,
    val jankPercent: Int,
    val totalRamGb: String,
    val appHeapMb: Int,
    val recommendedMode: PerformancePresetMode
)

private data class PerfEffectDescriptor(
    val index: Int,
    val titleId: String,
    val titleEn: String,
    val icon: ImageVector,
    val isEnabled: (NoctySettingsState) -> Boolean
)

private val NoctyPerformanceEffects = listOf(
    PerfEffectDescriptor(0, "Haze Liquid Glass", "Haze Liquid Glass", Icons.Outlined.BlurOn) { it.perfHazeGlass },
    PerfEffectDescriptor(1, "Refraksi Lensa Kaca", "Glass Lens Refraction", Icons.Outlined.BlurCircular) { it.perfGlassRefraction },
    PerfEffectDescriptor(2, "Blur Lirik Sinkron", "Synced Lyrics Blur", Icons.Outlined.Subtitles) { it.perfLyricsBlur },
    PerfEffectDescriptor(3, "Sampul Album Bergerak", "Animated Album Art", Icons.Outlined.Album) { it.perfAnimatedAlbumArt },
    PerfEffectDescriptor(4, "Morph Dynamic Island", "Dynamic Island Morph", Icons.Outlined.Smartphone) { it.perfDynamicIslandMorph },
    PerfEffectDescriptor(5, "Layar 120Hz ProMotion", "120Hz ProMotion Frame", Icons.Outlined.Speed) { it.perfHighRefreshRate },
    PerfEffectDescriptor(6, "Spektrum Audio Real-Time", "Real-Time Audio Spectrum", Icons.Outlined.GraphicEq) { it.perfRealtimeSpectrum },
    PerfEffectDescriptor(7, "Partikel Cahaya Studio", "Studio Light Particles", Icons.Outlined.AutoAwesome) { it.perfStudioParticles },
    PerfEffectDescriptor(8, "Transisi Visual Automix", "Automix Visual Transitions", Icons.Outlined.Tune) { it.perfAutomixVisuals }
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SettingsPerformanceSubPage(
    settings: NoctySettingsState,
    onApplyPreset: (PerformancePresetMode) -> Unit,
    onSaveBenchmarkResult: (Int, PerformancePresetMode) -> Unit,
    onUpdateSettings: ((NoctySettingsState) -> NoctySettingsState) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val colors = NoctyTheme.colors
    val context = LocalContext.current

    var benchmarkPhase by remember { mutableStateOf(BenchmarkPhase.IDLE) }
    var benchmarkRunId by remember { mutableIntStateOf(0) }
    var liveFps by remember { mutableIntStateOf(60) }
    var liveProgress by remember { mutableIntStateOf(0) }
    var benchmarkResult by remember { mutableStateOf<BenchmarkResultStats?>(null) }
    var showModeSheet by remember { mutableStateOf(false) }

    val iosBlue = Color(0xFF007AFF)
    val amberOrange = Color(0xFFFF8A00)
    val mintGreen = Color(0xFF34C759)

    val activeCount = settings.activePerformanceEffectsCount
    val presetAccent = when (settings.performanceMode) {
        PerformancePresetMode.POWER_SAVER -> if (colors.isDark) Color(0xFF8E8E93) else Color(0xFF636366)
        PerformancePresetMode.BALANCED -> iosBlue
        PerformancePresetMode.ULTRA_LIQUID -> amberOrange
        PerformancePresetMode.AUTO -> mintGreen
        PerformancePresetMode.CUSTOM -> if (activeCount >= 8) amberOrange else iosBlue
    }

    // Real 3-second Choreographer frame benchmark
    LaunchedEffect(benchmarkPhase, benchmarkRunId) {
        if (benchmarkPhase != BenchmarkPhase.RUNNING) return@LaunchedEffect
        val startNs = System.nanoTime()
        val durationNs = 3_000_000_000L
        var prevFrameNs = 0L
        var frameCount = 0
        var jankCount = 0
        var recentWindowFrames = 0
        var windowStartNs = startNs

        while (true) {
            val frameNs = withFrameNanos { it }
            if (prevFrameNs > 0L) {
                val deltaMs = (frameNs - prevFrameNs) / 1_000_000.0
                if (deltaMs > 20.5) jankCount++
            }
            prevFrameNs = frameNs
            frameCount++
            recentWindowFrames++

            val sinceWindowNs = frameNs - windowStartNs
            if (sinceWindowNs >= 250_000_000L) {
                liveFps = ((recentWindowFrames * 1_000_000_000.0) / sinceWindowNs).roundToInt().coerceIn(15, 144)
                recentWindowFrames = 0
                windowStartNs = frameNs
            }

            val elapsed = (frameNs - startNs).coerceAtLeast(0L)
            liveProgress = ((elapsed.toFloat() / durationNs.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
            if (elapsed >= durationNs) break
        }

        val totalElapsedSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(1.0)
        val avgFps = (frameCount / totalElapsedSec).roundToInt().coerceIn(15, 144)
        val jankPct = if (frameCount > 0) ((jankCount * 100f) / frameCount).roundToInt() else 0

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
        val ramLabel = "%.1f GB".format(totalGb)
        val heapMb = ((Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024L * 1024L))
            .toInt()
            .coerceAtLeast((Debug.getNativeHeapAllocatedSize() / (1024L * 1024L)).toInt())

        val recommended = when {
            avgFps >= 55 && jankPct <= 10 && totalGb >= 5.5 -> PerformancePresetMode.ULTRA_LIQUID
            avgFps >= 44 && jankPct <= 22 -> PerformancePresetMode.BALANCED
            else -> PerformancePresetMode.POWER_SAVER
        }

        val stats = BenchmarkResultStats(
            avgFps = avgFps,
            jankPercent = jankPct,
            totalRamGb = ramLabel,
            appHeapMb = heapMb.coerceAtLeast(24),
            recommendedMode = recommended
        )
        benchmarkResult = stats
        onSaveBenchmarkResult(avgFps, recommended)
        benchmarkPhase = BenchmarkPhase.RESULT
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_performance_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Main 9-Capsule Meter / Live Benchmark / Benchmark Result Card
        item {
            LiquidGlassSurface(
                shape = RoundedCornerShape(22.dp),
                elevated = true,
                accentBorderColor = if (benchmarkPhase == BenchmarkPhase.RUNNING) iosBlue else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("perf_meter_main_card")
            ) {
                AnimatedContent(
                    targetState = benchmarkPhase,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    label = "perfCardPhaseTransition"
                ) { phase ->
                    when (phase) {
                        BenchmarkPhase.IDLE -> {
                            val modeTitle = if (isIndo) settings.performanceMode.labelId else settings.performanceMode.labelEn
                            val modeDesc = when (settings.performanceMode) {
                                PerformancePresetMode.POWER_SAVER -> if (isIndo) "Semua efek berat dimatikan untuk baterai maksimal." else "All heavy effects paused for max battery life."
                                PerformancePresetMode.BALANCED -> if (isIndo) "Kaca cair 60 FPS halus tanpa boros daya." else "Smooth 60 FPS Liquid Glass without extra drain."
                                PerformancePresetMode.ULTRA_LIQUID -> if (isIndo) "Seluruh 9 efek refraksi & spektrum aktif penuh." else "All 9 refraction & live spectrum effects active."
                                PerformancePresetMode.AUTO -> if (isIndo) "Menyesuaikan RAM & refresh rate HP otomatis." else "Adapts automatically to device RAM & refresh rate."
                                PerformancePresetMode.CUSTOM -> if (isIndo) "Konfigurasi efek kaca & animasi pilihanmu." else "Your customized glass & motion combination."
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = if (isIndo) "MODE PERFORMA" else "PERFORMANCE MODE",
                                            fontSize = 10.sp,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.1.sp,
                                            color = colors.textSecondary
                                        )
                                        Text(
                                            text = modeTitle,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontFamily = NoctyFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = modeDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(horizontalAlignment = Alignment.End) {
                                        Row(verticalAlignment = Alignment.Bottom) {
                                            AnimatedContent(
                                                targetState = activeCount,
                                                transitionSpec = {
                                                    (slideInVertically { -it / 2 } + fadeIn()) togetherWith
                                                        (slideOutVertically { it / 2 } + fadeOut())
                                                },
                                                label = "activeEffectsCounter"
                                            ) { count ->
                                                Text(
                                                    text = "$count",
                                                    fontSize = 28.sp,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = presetAccent
                                                )
                                            }
                                            Text(
                                                text = "/9",
                                                fontSize = 16.sp,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.textSecondary,
                                                modifier = Modifier.padding(bottom = 3.dp)
                                            )
                                        }
                                        Text(
                                            text = if (isIndo) "efek" else "effects",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }

                                // 9 Vertical Animated Capsule Wave + Icons
                                val waveHeights = remember {
                                    listOf(20.dp, 26.dp, 32.dp, 24.dp, 34.dp, 28.dp, 30.dp, 22.dp, 26.dp)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(62.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    NoctyPerformanceEffects.forEachIndexed { idx, effect ->
                                        val enabled = effect.isEnabled(settings)
                                        val barHeight by animateDpAsState(
                                            targetValue = if (enabled) waveHeights[idx] else 11.dp,
                                            animationSpec = spring(
                                                dampingRatio = 0.68f,
                                                stiffness = Spring.StiffnessMediumLow
                                            ),
                                            label = "perfCapsuleH_$idx"
                                        )
                                        val barColor by animateColorAsState(
                                            targetValue = if (enabled) {
                                                presetAccent
                                            } else {
                                                if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color(0xFFD1D1D6)
                                            },
                                            animationSpec = tween(220),
                                            label = "perfCapsuleTint_$idx"
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    onUpdateSettings { it.togglePerformanceEffect(effect.index, !enabled) }
                                                },
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Bottom
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(8.dp)
                                                    .height(barHeight)
                                                    .clip(CircleShape)
                                                    .background(barColor)
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Icon(
                                                imageVector = effect.icon,
                                                contentDescription = if (isIndo) effect.titleId else effect.titleEn,
                                                tint = if (enabled) presetAccent else colors.textSecondary.copy(alpha = 0.55f),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        BenchmarkPhase.RUNNING -> {
                            val infinite = rememberInfiniteTransition(label = "liveBenchWave")
                            val wavePhase by infinite.animateFloat(
                                initialValue = 0f,
                                targetValue = (2.0 * PI).toFloat(),
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 850, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "liveBenchPhase"
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isIndo) "TES HP" else "DEVICE TEST",
                                            fontSize = 10.sp,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.1.sp,
                                            color = iosBlue
                                        )
                                        Text(
                                            text = if (isIndo) "Mengukur..." else "Measuring...",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontFamily = NoctyFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = if (isIndo) {
                                                "Biarkan layar tetap seperti ini • Mengukur waktu setiap frame ($liveProgress%)"
                                            } else {
                                                "Keep screen steady • Measuring per-frame timing ($liveProgress%)"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Text(
                                        text = "$liveFps fps",
                                        fontSize = 22.sp,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = iosBlue
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    repeat(9) { idx ->
                                        val norm = (sin(wavePhase + idx * 0.72f) + 1f) * 0.5f
                                        val barH = (14f + norm * 28f).dp
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(8.dp)
                                                    .height(barH)
                                                    .clip(CircleShape)
                                                    .background(iosBlue.copy(alpha = 0.45f + norm * 0.55f))
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        BenchmarkPhase.RESULT -> {
                            val res = benchmarkResult
                            val recMode = res?.recommendedMode ?: PerformancePresetMode.BALANCED
                            val recLabel = if (isIndo) recMode.labelId else recMode.labelEn

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = if (isIndo) "HASIL TES HP" else "BENCHMARK RESULT",
                                    fontSize = 10.sp,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp,
                                    color = mintGreen
                                )
                                Text(
                                    text = if (isIndo) {
                                        "HP kamu cocok pakai: $recLabel"
                                    } else {
                                        "Recommended for your device: $recLabel"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = NoctyFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BenchmarkMetricPill("${res?.avgFps ?: 60} fps", iosBlue)
                                    BenchmarkMetricPill("${res?.jankPercent ?: 0}% jank", amberOrange)
                                    BenchmarkMetricPill("RAM ${res?.totalRamGb ?: "-"}", mintGreen)
                                    BenchmarkMetricPill("App ${res?.appHeapMb ?: 0} MB", colors.textSecondary)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            onApplyPreset(recMode)
                                            benchmarkPhase = BenchmarkPhase.IDLE
                                        },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = iosBlue,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1.35f)
                                            .testTag("perf_use_recommendation_btn")
                                    ) {
                                        Text(
                                            text = if (isIndo) "Pakai Rekomendasi" else "Apply Preset",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            benchmarkRunId++
                                            benchmarkPhase = BenchmarkPhase.RUNNING
                                        },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, colors.glassBorderMid),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = if (isIndo) "Tes lagi" else "Retest",
                                            fontSize = 12.sp,
                                            color = colors.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { benchmarkPhase = BenchmarkPhase.IDLE },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, colors.glassBorderMid),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = if (isIndo) "Tutup" else "Close",
                                            fontSize = 12.sp,
                                            color = colors.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Group: Mode
        item {
            IosSectionHeader("Mode")
            IosInsetGroupedContainer {
                val currentModeText = if (isIndo) settings.performanceMode.labelId else settings.performanceMode.labelEn
                IosInsetGroupedNavRow(
                    icon = Icons.Rounded.Bolt,
                    title = if (isIndo) "Mode performa" else "Performance mode",
                    valueText = currentModeText,
                    accentTint = presetAccent,
                    onClick = { showModeSheet = true },
                    showDivider = false,
                    testTag = "perf_mode_picker_row"
                )
            }
        }

        // 3. Group: Tes HP
        item {
            IosSectionHeader(if (isIndo) "Tes HP" else "Device Benchmark")
            IosInsetGroupedContainer {
                val lastLabel = if (settings.lastBenchmarkFps > 0 && settings.lastBenchmarkRecommendedMode != null) {
                    val recName = if (isIndo) {
                        settings.lastBenchmarkRecommendedMode.labelId
                    } else {
                        settings.lastBenchmarkRecommendedMode.labelEn
                    }
                    if (isIndo) {
                        "Terakhir: cocok $recName, ${settings.lastBenchmarkFps} fps"
                    } else {
                        "Last: $recName, ${settings.lastBenchmarkFps} fps"
                    }
                } else {
                    if (isIndo) "Ukur FPS & jank 3 detik" else "Run 3s FPS & jank test"
                }

                IosInsetGroupedNavRow(
                    icon = Icons.Rounded.Speed,
                    title = if (isIndo) "Tes HP" else "Benchmark",
                    valueText = lastLabel,
                    accentTint = iosBlue,
                    onClick = {
                        benchmarkRunId++
                        benchmarkPhase = BenchmarkPhase.RUNNING
                    },
                    showDivider = false,
                    testTag = "perf_run_benchmark_row"
                )
            }
        }

        // 4. Group: Rincian (9 Individual Effect Switches)
        item {
            IosSectionHeader(if (isIndo) "Rincian" else "Breakdown")
            IosInsetGroupedContainer {
                NoctyPerformanceEffects.forEachIndexed { idx, effect ->
                    IosInsetGroupedToggleRow(
                        icon = effect.icon,
                        title = if (isIndo) effect.titleId else effect.titleEn,
                        checked = effect.isEnabled(settings),
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.togglePerformanceEffect(effect.index, checked) }
                        },
                        showDivider = idx != NoctyPerformanceEffects.lastIndex,
                        testTag = "perf_effect_toggle_${effect.index}"
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showModeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showModeSheet = false },
            sheetState = sheetState,
            containerColor = if (colors.isDark) Color(0xF518191F) else Color(0xFAFFFFFF),
            contentColor = colors.textPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isIndo) "Pilih Mode Performa" else "Choose Performance Mode",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = NoctyFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )

                IosInsetGroupedContainer {
                    val modes = listOf(
                        Triple(
                            PerformancePresetMode.AUTO,
                            if (isIndo) "Deteksi RAM & GPU HP otomatis" else "Auto-detect device RAM & GPU",
                            mintGreen
                        ),
                        Triple(
                            PerformancePresetMode.POWER_SAVER,
                            if (isIndo) "0/9 efek berat • hemat baterai & RAM" else "0/9 heavy effects • max battery & RAM",
                            Color(0xFF8E8E93)
                        ),
                        Triple(
                            PerformancePresetMode.BALANCED,
                            if (isIndo) "6/9 efek kaca cair • halus 60 FPS" else "6/9 liquid glass • smooth 60 FPS",
                            iosBlue
                        ),
                        Triple(
                            PerformancePresetMode.ULTRA_LIQUID,
                            if (isIndo) "9/9 semua efek partikel & refraksi penuh" else "9/9 all particle & refraction effects",
                            amberOrange
                        ),
                        Triple(
                            PerformancePresetMode.CUSTOM,
                            if (isIndo) "Sesuaikan 9 sakelar efek secara manual" else "Customize all 9 effect toggles manually",
                            colors.textPrimary
                        )
                    )
                    modes.forEachIndexed { idx, (mode, desc, tint) ->
                        val selected = settings.performanceMode == mode
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onApplyPreset(mode)
                                    showModeSheet = false
                                }
                                .testTag("perf_sheet_mode_${mode.code}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (selected) Icons.Outlined.Check else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (selected) tint else colors.textSecondary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isIndo) mode.labelId else mode.labelEn,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                            if (idx != modes.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = colors.glassBorderMid.copy(alpha = 0.50f),
                                    modifier = Modifier.padding(start = 48.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showModeSheet = false },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, colors.glassBorderMid),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = if (isIndo) "Batal" else "Cancel",
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun BenchmarkMetricPill(
    label: String,
    accent: Color
) {
    Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.42f))
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
