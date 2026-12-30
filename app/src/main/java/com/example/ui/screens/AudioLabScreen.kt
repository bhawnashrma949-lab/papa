package com.example.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SpatialAudioPreset
import com.example.audio.SpatialAudioPresets
import com.example.audio.VirtualSpeakerLayout
import com.example.player.ExtremeUiState
import com.example.ui.components.CompactSpecChip
import com.example.ui.components.PresetSelectionCard
import com.example.ui.components.SpatialSoundstageRadar
import com.example.ui.theme.AtmosCyan
import com.example.ui.theme.CinemaMuted
import com.example.ui.theme.CinemaPlatinum
import com.example.ui.theme.CinemaSilver
import com.example.ui.theme.CinemaSuccess
import com.example.ui.theme.DolbyGold
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid

@Composable
fun AudioLabScreen(
    uiState: ExtremeUiState,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectLayout: (VirtualSpeakerLayout) -> Unit,
    onSelectPreset: (SpatialAudioPreset) -> Unit,
    onSubBassChange: (Float) -> Unit,
    onMicroDetailChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val config = uiState.audioConfig

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Spatial Audio Lab", style = MaterialTheme.typography.displayMedium, color = CinemaPlatinum)
                    Text(
                        "OAR V1 · Zero-Reverb Binaural HRTF Engine",
                        style = MaterialTheme.typography.labelMedium,
                        color = AtmosCyan,
                    )
                }
                Switch(
                    checked = config.enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianVoid,
                        checkedTrackColor = AtmosCyan,
                    ),
                    modifier = Modifier.testTag("lab_spatial_toggle"),
                )
            }
        }

        // Live 3D Soundstage Radar Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(22.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompactSpecChip(
                        label = if (config.sofaReady) "SOFA HRTF LOADED" else "MATRIX FALLBACK",
                        tint = if (config.sofaReady) CinemaSuccess else DolbyGold,
                    )
                    Text(
                        text = "R=${String.format("%.1fm", config.layout.radiusMeters)} · EL=${String.format("%.0f°", config.preset.elevationDeg)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CinemaSilver,
                    )
                }

                Spacer(Modifier.height(8.dp))

                SpatialSoundstageRadar(
                    layout = config.layout,
                    enabled = config.enabled,
                    subBassGainDb = config.preset.subBassDb + config.subBassBoostDb,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp),
                )

                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendDot("Bed", CinemaPlatinum)
                    LegendDot("Overhead", AtmosCyan)
                    LegendDot("LFE Sub", DolbyGold)
                }
            }
        }

        // 7-Mode Virtual Speaker Switcher
        item {
            Text("VIRTUAL SPEAKER LAYOUT", style = MaterialTheme.typography.labelMedium, color = CinemaMuted)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VirtualSpeakerLayout.entries) { layout ->
                    val selected = layout == config.layout
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) AtmosCyan.copy(alpha = 0.16f) else ObsidianSurface)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) AtmosCyan else ObsidianBorder,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable { onSelectLayout(layout) }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("lab_layout_${layout.code}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            layout.displayName,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (selected) AtmosCyan else CinemaPlatinum,
                        )
                        Text(
                            "${layout.nodes.size} nodes",
                            style = MaterialTheme.typography.labelSmall,
                            color = CinemaSilver,
                        )
                    }
                }
            }
        }

        // Sub-Bass + Micro-Detail Tuning Sliders
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Atmos Sub-Bass (<85Hz)", style = MaterialTheme.typography.titleMedium, color = CinemaPlatinum)
                        Text("Deep punch without muddying dialogue", style = MaterialTheme.typography.labelSmall, color = CinemaMuted)
                    }
                    Text(
                        String.format("%+.1f dB", config.preset.subBassDb + config.subBassBoostDb),
                        style = MaterialTheme.typography.labelMedium,
                        color = DolbyGold,
                    )
                }
                Slider(
                    value = config.subBassBoostDb,
                    onValueChange = onSubBassChange,
                    valueRange = -4f..6f,
                    colors = SliderDefaults.colors(thumbColor = DolbyGold, activeTrackColor = DolbyGold),
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Micro-Detail Foley Enhancer", style = MaterialTheme.typography.titleMedium, color = CinemaPlatinum)
                        Text("Footsteps, rain, whispers upward clarity", style = MaterialTheme.typography.labelSmall, color = CinemaMuted)
                    }
                    Text(
                        String.format("%.0f%%", ((config.preset.microDetailStrength + config.microDetailTrim).coerceIn(0f, 1f)) * 100f),
                        style = MaterialTheme.typography.labelMedium,
                        color = AtmosCyan,
                    )
                }
                Slider(
                    value = config.microDetailTrim,
                    onValueChange = onMicroDetailChange,
                    valueRange = -0.3f..0.4f,
                    colors = SliderDefaults.colors(thumbColor = AtmosCyan, activeTrackColor = AtmosCyan),
                )
            }
        }

        // All 12 Audiophile Presets
        item {
            Text(
                "AUDIOPHILE SOUND MODES (${SpatialAudioPresets.ALL.size})",
                style = MaterialTheme.typography.labelMedium,
                color = CinemaMuted,
            )
        }
        items(SpatialAudioPresets.ALL, key = { it.id }) { preset ->
            PresetSelectionCard(
                title = preset.name,
                subtitle = preset.description,
                badgeText = preset.recommendedLayout.code,
                selected = preset.id == config.preset.id && config.enabled,
                accent = AtmosCyan,
                onClick = { onSelectPreset(preset) },
                testTag = "lab_preset_${preset.id}",
            )
        }

        // Live FFmpeg Filter Graph Inspector
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianElevated)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                Text("ACTIVE FFMPEG LAVFI DSP CHAIN", style = MaterialTheme.typography.labelSmall, color = AtmosCyan)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = config.activeFilterChain.ifBlank { "Bypassed (bit-perfect stereo passthrough)" },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    color = CinemaSilver,
                )
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color),
        )
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = CinemaSilver)
    }
}
