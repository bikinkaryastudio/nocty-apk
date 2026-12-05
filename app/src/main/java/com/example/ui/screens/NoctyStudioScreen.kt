package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.components.NoctyGlassChip
import com.example.ui.components.NoctyGlassSlider
import com.example.ui.components.NoctyGlassSwitch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.model.AudioDspState
import com.example.data.model.EqPreset
import com.example.data.model.RecapSummary
import com.example.data.model.Track
import com.example.data.model.UserProfile
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.player.AmbientLayerState
import com.example.player.AmbientLayerType
import com.example.ui.components.AtmosphericMeshGlow
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalBackgroundHazeState
import com.example.ui.components.NoctyCoverArt
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.io.File
import java.io.FileOutputStream

private enum class StudioSection {
    AUDIO_DSP,
    AMBIENT_MIXER,
    LYRIC_CARD,
    SLIP_NOCTY,
    WEEKLY_AURA,
    LYRIC_WHISPER
}

@Composable
fun NoctyStudioScreen(
    dspState: AudioDspState,
    ambientLayers: List<AmbientLayerState>,
    currentTrack: Track?,
    fallbackTrack: Track?,
    profile: UserProfile = UserProfile(id = "guest", username = "sena_nocty", displayName = "Sena Ardhana"),
    recapSummary: RecapSummary = RecapSummary(342, 7, 6, "Tengah Malam", currentTrack ?: fallbackTrack),
    recentTracks: List<Track> = emptyList(),
    lyricWhispers: Map<String, String> = emptyMap(),
    dominantColor: Color,
    secondaryColor: Color,
    onApplyStudioPreset: (String) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onUpdateEqBand: (Int, Float) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onSetReverbPreset: (Int) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onSetPitchLock: (Boolean) -> Unit,
    onSetLoudnessGain: (Int) -> Unit = {},
    onToggleAmbientLayer: (AmbientLayerType) -> Unit,
    onSetAmbientVolume: (AmbientLayerType, Float) -> Unit,
    onMuteAllAmbient: () -> Unit,
    onSaveLyricWhisper: (String, String) -> Unit = { _, _ -> },
    onPlayTrack: (Track, List<Track>) -> Unit = { _, _ -> },
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    var activeSection by remember { mutableStateOf(StudioSection.AUDIO_DSP) }
    val bgHaze = remember { HazeState() }
    val studioTabs = remember(strings) {
        listOf(
            StudioSection.AUDIO_DSP to strings.studioTabDsp,
            StudioSection.AMBIENT_MIXER to strings.studioTabAmbient,
            StudioSection.LYRIC_CARD to strings.studioTabLyricCard,
            StudioSection.SLIP_NOCTY to strings.studioTabSlip,
            StudioSection.WEEKLY_AURA to strings.studioTabAura,
            StudioSection.LYRIC_WHISPER to strings.studioTabWhisper
        )
    }
    val activeTrack = currentTrack ?: fallbackTrack ?: Track(
        id = "studio_default",
        title = "Midnight Liquid Glass",
        artist = "NOCTY Audio",
        album = "Late Night Rotation"
    )

    Box(modifier = modifier.fillMaxSize()) {
        AtmosphericMeshGlow(modifier = Modifier.hazeSource(bgHaze))

        CompositionLocalProvider(LocalBackgroundHazeState provides bgHaze) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .widthIn(max = 600.dp)
                    .align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("studio_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            tint = colors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.studioTitle,
                            style = MaterialTheme.typography.displayMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.studioSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Horizontally Scrollable Segmented Glass Pill Tabs (All 6 Studio Tools)
                LiquidGlassSurface(
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        itemsIndexed(studioTabs, key = { _, item -> item.first.name }) { _, (section, label) ->
                            val selected = activeSection == section
                            Surface(
                                shape = CircleShape,
                                color = if (selected) colors.lensFill else Color.Transparent,
                                border = if (selected) BorderStroke(1.dp, colors.lensBorder) else null,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { activeSection = section }
                                    .testTag("studio_tab_${section.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) colors.textPrimary else colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                AnimatedContent(targetState = activeSection, label = "studioSection") { section ->
                    when (section) {
                        StudioSection.AUDIO_DSP -> StudioAudioDspTab(
                            dspState = dspState,
                            onApplyStudioPreset = onApplyStudioPreset,
                            onApplyEqPreset = onApplyEqPreset,
                            onUpdateEqBand = onUpdateEqBand,
                            onSetBassBoost = onSetBassBoost,
                            onSetReverbPreset = onSetReverbPreset,
                            onSetPlaybackSpeed = onSetPlaybackSpeed,
                            onSetPitchLock = onSetPitchLock,
                            onSetLoudnessGain = onSetLoudnessGain
                        )

                        StudioSection.AMBIENT_MIXER -> StudioAmbientMixerTab(
                            layers = ambientLayers,
                            onToggleLayer = onToggleAmbientLayer,
                            onSetVolume = onSetAmbientVolume,
                            onMuteAll = onMuteAllAmbient
                        )

                        StudioSection.LYRIC_CARD -> StudioLyricCardTab(
                            track = activeTrack,
                            dominantColor = dominantColor,
                            secondaryColor = secondaryColor
                        )

                        StudioSection.SLIP_NOCTY -> StudioSlipNoctyTab(
                            profile = profile,
                            recapSummary = recapSummary,
                            recentTracks = recentTracks.ifEmpty { listOf(activeTrack) }
                        )

                        StudioSection.WEEKLY_AURA -> StudioWeeklyAuraTab(
                            recapSummary = recapSummary,
                            dominantColor = dominantColor,
                            secondaryColor = secondaryColor,
                            onPlayTrack = { t -> onPlayTrack(t, recentTracks.ifEmpty { listOf(t) }) }
                        )

                        StudioSection.LYRIC_WHISPER -> StudioLyricWhisperTab(
                            activeTrack = activeTrack,
                            recentTracks = recentTracks,
                            lyricWhispers = lyricWhispers,
                            onSaveLyricWhisper = onSaveLyricWhisper
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioAudioDspTab(
    dspState: AudioDspState,
    onApplyStudioPreset: (String) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onUpdateEqBand: (Int, Float) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onSetReverbPreset: (Int) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onSetPitchLock: (Boolean) -> Unit,
    onSetLoudnessGain: (Int) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val bandLabels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
    val reverbOptions = listOf(
        0 to if (isIndo) "Mati" else "Off",
        1 to "Small Room",
        2 to "Medium Hall",
        3 to "Large Hall",
        6 to "Plate"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // One-Tap Signature Audio Modes
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.studioQuickEffects,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    val isSlowed = dspState.playbackSpeed < 0.90f && dspState.reverbPreset > 0
                    val isNightcore = dspState.playbackSpeed >= 1.24f && !dspState.pitchLock
                    val isSpedUp = dspState.playbackSpeed in 1.15f..1.23f && !dspState.pitchLock
                    val isNormal = !isSlowed && !isSpedUp && !isNightcore
                    val modeOptions = listOf(
                        Triple("normal", "Normal 1.0x", isNormal),
                        Triple("slowed_reverb", "Slowed + Reverb", isSlowed),
                        Triple("sped_up", "Sped Up 1.2x", isSpedUp),
                        Triple("nightcore", "Nightcore 1.25x", isNightcore)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        modeOptions.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { (key, label, active) ->
                                    Surface(
                                        shape = CircleShape,
                                        color = if (active) colors.textPrimary.copy(alpha = 0.16f) else colors.pillBackground,
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) colors.textPrimary.copy(alpha = 0.65f) else colors.glassBorderMid
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .clickable { onApplyStudioPreset(key) }
                                            .testTag("studio_mode_$key")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (active) colors.textPrimary else colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5-Band EQ & Presets
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = colors.textPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.dspControlTitle, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        }
                        Text(
                            text = if (dspState.isHardwareEqAttached) "DSP Active" else "Software",
                            style = MaterialTheme.typography.labelSmall,
                            color = NoctyPalette.SuccessMint
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EqPreset.entries.forEach { preset ->
                            NoctyGlassChip(
                                selected = dspState.preset == preset,
                                label = if (isIndo) preset.labelId else preset.labelEn,
                                onClick = { onApplyEqPreset(preset) }
                            )
                        }
                    }

                    bandLabels.forEachIndexed { idx, freq ->
                        val db = dspState.bandsDb.getOrElse(idx) { 0f }
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(freq, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                Text(
                                    text = "${if (db >= 0f) "+" else ""}${"%.1f".format(db)} dB",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary
                                )
                            }
                            NoctyGlassSlider(
                                value = db,
                                onValueChange = { onUpdateEqBand(idx, it) },
                                valueRange = -12f..12f,
                                activeColor = Color.White
                            )
                        }
                    }
                }
            }
        }

        // BassBoost, Reverb, Speed & Pitch Lock
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.studioBassBoostLabel, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text("${dspState.bassBoostStrength / 10}%", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    }
                    NoctyGlassSlider(
                        value = dspState.bassBoostStrength.toFloat(),
                        onValueChange = { onSetBassBoost(it.toInt()) },
                        valueRange = 0f..1000f,
                        activeColor = Color.White
                    )

                    Text(strings.studioReverbLabel, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        reverbOptions.forEach { (presetCode, label) ->
                            NoctyGlassChip(
                                selected = dspState.reverbPreset == presetCode,
                                label = label,
                                onClick = { onSetReverbPreset(presetCode) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.playbackSpeedLabel, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text("${"%.2f".format(dspState.playbackSpeed)}x", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    }
                    NoctyGlassSlider(
                        value = dspState.playbackSpeed,
                        onValueChange = onSetPlaybackSpeed,
                        valueRange = 0.6f..1.5f,
                        activeColor = Color.White
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.loudnessBoostLabel, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(
                            text = "+${"%.1f".format(dspState.loudnessGainMb / 100f)} dB",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary
                        )
                    }
                    NoctyGlassSlider(
                        value = dspState.loudnessGainMb.toFloat(),
                        onValueChange = { onSetLoudnessGain(it.toInt()) },
                        valueRange = 0f..1500f,
                        activeColor = Color.White
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.pitchLockLabel, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        NoctyGlassSwitch(checked = dspState.pitchLock, onCheckedChange = onSetPitchLock)
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun StudioAmbientMixerTab(
    layers: List<AmbientLayerState>,
    onToggleLayer: (AmbientLayerType) -> Unit,
    onSetVolume: (AmbientLayerType, Float) -> Unit,
    onMuteAll: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val anyActive = layers.any { it.enabled }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.studioAmbientDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f)
                )
                if (anyActive) {
                    OutlinedButton(onClick = onMuteAll, shape = CircleShape) {
                        Icon(Icons.Rounded.VolumeOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.studioMuteAll)
                    }
                }
            }
        }

        itemsIndexed(layers, key = { _, l -> l.type.id }) { _, layer ->
            val icon = when (layer.type) {
                AmbientLayerType.RAIN -> Icons.Rounded.WaterDrop
                AmbientLayerType.CAFE -> Icons.Rounded.LocalCafe
                AmbientLayerType.VINYL -> Icons.Rounded.Album
                AmbientLayerType.OCEAN -> Icons.Rounded.Waves
            }
            val accent = when (layer.type) {
                AmbientLayerType.RAIN -> Color(0xFFE5E5EA)
                AmbientLayerType.CAFE -> NoctyPalette.WarmAmberGlow
                AmbientLayerType.VINYL -> NoctyPalette.PinkRefractive
                AmbientLayerType.OCEAN -> Color(0xFFD1D1D6)
            }

            LiquidGlassSurface(
                shape = RoundedCornerShape(22.dp),
                elevated = layer.enabled,
                accentBorderColor = if (layer.enabled) accent else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = if (layer.enabled) 0.24f else 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text(
                                    text = if (isIndo) layer.type.titleId else layer.type.titleEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = if (isIndo) layer.type.subtitleId else layer.type.subtitleEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        NoctyGlassSwitch(
                            checked = layer.enabled,
                            onCheckedChange = { onToggleLayer(layer.type) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = if (layer.enabled) accent else colors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        NoctySlimGlassSlider(
                            value = layer.volume,
                            onValueChange = { onSetVolume(layer.type, it) },
                            accentColor = if (layer.enabled) accent else colors.textMuted,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(layer.volume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoctySlimGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(fraction)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val fraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(fraction)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val clamped = value.coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
                .border(0.6.dp, Color.White.copy(alpha = 0.16f), CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }
        Box(
            modifier = Modifier
                .padding(start = (maxWidth - 16.dp).coerceAtLeast(0.dp) * clamped)
                .size(16.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.dp, accentColor.copy(alpha = 0.7f), CircleShape)
        )
    }
}

@Composable
private fun StudioLyricCardTab(
    track: Track,
    dominantColor: Color,
    secondaryColor: Color
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current
    var quote by remember(track.id) {
        mutableStateOf("Di bawah langit kaca cair, musik terasa lebih dekat.")
    }
    var styleIdx by remember { mutableIntStateOf(0) }

    val cardThemes = listOf(
        "Midnight" to listOf(dominantColor, secondaryColor, Color(0xFF0A0B10)),
        "Obsidian" to listOf(Color(0xFF27272A), Color(0xFF09090B), Color(0xFF000000)),
        "Silver Glass" to listOf(Color(0xFF3A3A3C), Color(0xFF1C1C1E), Color(0xFF0A0A0C)),
        "Rose Velvet" to listOf(NoctyPalette.PinkRefractive, NoctyPalette.AuroraViolet, Color(0xFF140A18))
    )
    val activeColors = cardThemes[styleIdx].second

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(activeColors))
                    .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(28.dp))
                    .padding(22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NoctyCoverArt(
                            coverUrl = track.coverUrl,
                            contentDescription = track.title,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.NightsStay,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = "“$quote”",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )

                    Text(
                        text = "NOCTY STUDIO · LIQUID GLASS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }
        }

        item {
            LiquidGlassSurface(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = quote,
                        onValueChange = { quote = it },
                        label = { Text(strings.spaceAddQuote) },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(cardThemes) { idx, (label, _) ->
                            NoctyGlassChip(
                                selected = styleIdx == idx,
                                label = label,
                                onClick = { styleIdx = idx }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            exportAndShareStudioCard(
                                context = context,
                                title = track.title,
                                artist = track.artist,
                                quote = quote,
                                startColor = activeColors.first().toArgb(),
                                endColor = activeColors.last().toArgb()
                            )
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_share_lyric_card_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.shareLyricCard)
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

private fun exportAndShareStudioCard(
    context: Context,
    title: String,
    artist: String,
    quote: String,
    startColor: Int,
    endColor: Int
) {
    runCatching {
        val bmp = Bitmap.createBitmap(900, 900, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, 900f, 900f,
                startColor, endColor,
                android.graphics.Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(0f, 0f, 900f, 900f, 72f, 72f, bgPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 42f
            isFakeBoldText = true
        }
        val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(200, 255, 255, 255)
            textSize = 32f
        }
        val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 54f
            isFakeBoldText = true
        }

        canvas.drawText(title.take(28), 72f, 128f, titlePaint)
        canvas.drawText(artist.take(34), 72f, 176f, artistPaint)

        val words = "“$quote”".split(" ")
        var line = ""
        var y = 340f
        for (word in words) {
            val test = if (line.isEmpty()) word else "$line $word"
            if (quotePaint.measureText(test) > 750f) {
                canvas.drawText(line, 72f, y, quotePaint)
                line = word
                y += 72f
                if (y > 760f) break
            } else {
                line = test
            }
        }
        if (line.isNotEmpty() && y <= 760f) {
            canvas.drawText(line, 72f, y, quotePaint)
        }

        canvas.drawText("NOCTY STUDIO", 72f, 835f, artistPaint)

        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val outFile = File(dir, "nocty_studio_card.png")
        FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        bmp.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "“$quote” — $title ($artist) #NOCTY")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Lyric Card"))
    }
}

@Composable
private fun StudioSlipNoctyTab(
    profile: UserProfile,
    recapSummary: RecapSummary,
    recentTracks: List<Track>
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val context = LocalContext.current
    val receiptItems = recentTracks.take(6)

    val shareBody = buildString {
        appendLine("NOCTY AUDIO RECEIPT")
        appendLine("@${profile.username} • ${recapSummary.auraHeadline}")
        appendLine("-------------------------")
        receiptItems.forEachIndexed { idx, t ->
            appendLine("${idx + 1}. ${t.title} — ${t.artist}")
        }
        appendLine("-------------------------")
        appendLine("${recapSummary.totalMinutes} MIN • ${recapSummary.dailyStreak}D STREAK")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LiquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                elevated = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = colors.textPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.slipNoctyTitle, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        }
                        Text(
                            text = "@${profile.username}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                    HorizontalDivider(color = colors.glassBorderMid)
                    receiptItems.forEachIndexed { idx, track ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${(idx + 1).toString().padStart(2, '0')}. ${track.title}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    HorizontalDivider(color = colors.glassBorderMid)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${recapSummary.totalMinutes} ${strings.minutesListened}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${recapSummary.dailyStreak}d ${strings.streakLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    runCatching {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareBody)
                        }
                        context.startActivity(Intent.createChooser(intent, strings.slipNocty))
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.share)
            }
        }
    }
}

@Composable
private fun StudioWeeklyAuraTab(
    recapSummary: RecapSummary,
    dominantColor: Color,
    secondaryColor: Color,
    onPlayTrack: (Track) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                dominantColor.copy(alpha = 0.55f),
                                secondaryColor.copy(alpha = 0.42f),
                                Color(0xFF101116)
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(28.dp))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Spa, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.recapTitle, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
                    }
                    Text(
                        text = recapSummary.auraHeadline,
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White
                    )
                    Text(
                        text = strings.recapAuraInsight,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.80f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("${recapSummary.totalMinutes}", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            Text(strings.minutesListened, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                        }
                        Column {
                            Text("${recapSummary.dailyStreak}d", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            Text(strings.dailyStreak, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                        }
                        Column {
                            Text(recapSummary.topMood, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(strings.recapTopMood, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                        }
                    }
                }
            }
        }

        recapSummary.topTrack?.let { topTrack ->
            item {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayTrack(topTrack) }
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
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.recapTopTrack, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Text(topTrack.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(topTrack.artist, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = colors.textPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioLyricWhisperTab(
    activeTrack: Track,
    recentTracks: List<Track>,
    lyricWhispers: Map<String, String>,
    onSaveLyricWhisper: (String, String) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    var draft by remember(activeTrack.id) { mutableStateOf(lyricWhispers[activeTrack.id].orEmpty()) }
    val allKnown = remember(activeTrack, recentTracks) {
        (listOf(activeTrack) + recentTracks).distinctBy { it.id }.associateBy { it.id }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(strings.lyricWhisperTitle, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text(
                        text = "${activeTrack.title} — ${activeTrack.artist}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text(strings.lyricWhisperPlaceholder) },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (draft.isNotBlank()) onSaveLyricWhisper(activeTrack.id, draft.trim())
                        },
                        enabled = draft.isNotBlank(),
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.save)
                    }
                }
            }
        }

        lyricWhispers.entries.forEach { (trackId, note) ->
            val trackLabel = allKnown[trackId]?.let { "${it.title} — ${it.artist}" } ?: trackId
            item(key = trackId) {
                LiquidGlassSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(trackLabel, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("“$note”", style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                    }
                }
            }
        }
    }
}
