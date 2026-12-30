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
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.example.BuildConfig
import com.example.player.ExtremeUiState
import com.example.ui.components.CompactSpecChip
import com.example.ui.components.PresetSelectionCard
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
import com.example.video.AspectMode
import com.example.video.VideoEnhancementPreset
import com.example.video.VideoEnhancementPresets

@Composable
fun EngineScreen(
    uiState: ExtremeUiState,
    onToggleGpuNext: (Boolean) -> Unit,
    onToggleVulkan: (Boolean) -> Unit,
    onSelectVideoPreset: (VideoEnhancementPreset) -> Unit,
    onSelectAspectMode: (AspectMode) -> Unit,
    onSubScaleChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val video = uiState.videoConfig
    val hasTmdb = BuildConfig.TMDB_API_KEY.isNotBlank()
    val hasFanart = BuildConfig.FANART_API_KEY.isNotBlank()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("HDR & Decoder Engine", style = MaterialTheme.typography.displayMedium, color = CinemaPlatinum)
                Text(uiState.pipelineSummary, style = MaterialTheme.typography.labelMedium, color = DolbyGold)
            }
        }

        // Hardware & Shader Pipeline Status Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("ENGINE DIAGNOSTICS", style = MaterialTheme.typography.labelMedium, color = CinemaMuted)
                DiagnosticRow("Native Core", "libmpv + FFmpeg lavfi", AtmosCyan)
                DiagnosticRow(
                    "HRTF Impulse",
                    if (uiState.audioConfig.sofaReady) "hrtf.sofa Staged" else "Auto-Matrix Fallback",
                    if (uiState.audioConfig.sofaReady) CinemaSuccess else DolbyGold,
                )
                DiagnosticRow("GLSL Shaders", "${uiState.stagedShaderCount}/5 Staged", CinemaSuccess)
                DiagnosticRow("HW Decode", video.hwdecMode, AtmosCyan)
                DiagnosticRow(
                    "Artwork Lookup",
                    when {
                        hasTmdb && hasFanart -> "TMDB + Fanart.tv"
                        hasTmdb -> "TMDB Clearlogo"
                        else -> "Offline Cinema Titles"
                    },
                    if (hasTmdb) CinemaSuccess else CinemaSilver,
                )
            }
        }

        // Vulkan & libplacebo Toggles
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ToggleSettingRow(
                    title = "vo=gpu-next (libplacebo)",
                    subtitle = "High-precision HDR10/Dolby Vision tone mapping & shaders",
                    checked = video.useGpuNext,
                    accent = DolbyGold,
                    onCheckedChange = onToggleGpuNext,
                    testTag = "toggle_gpu_next",
                )
                ToggleSettingRow(
                    title = "Vulkan Graphics Backend",
                    subtitle = "Preferred for 4K DV inverse tone mapping on modern GPUs",
                    checked = video.useVulkan,
                    accent = AtmosCyan,
                    onCheckedChange = onToggleVulkan,
                    testTag = "toggle_vulkan",
                )
            }
        }

        // Smart Fill Aspect Default & Compact Subtitles
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
            ) {
                Text("DEFAULT SMART FRAMING", style = MaterialTheme.typography.labelMedium, color = CinemaMuted)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AspectMode.entries) { mode ->
                        val selected = mode == video.aspectMode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) DolbyGold else ObsidianElevated)
                                .border(1.dp, if (selected) DolbyGold else ObsidianBorder, RoundedCornerShape(10.dp))
                                .clickable { onSelectAspectMode(mode) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Text(
                                mode.code,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (selected) ObsidianVoid else CinemaPlatinum,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(video.aspectMode.description, style = MaterialTheme.typography.bodyMedium, color = CinemaSilver)
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Compact Subtitle Scale", style = MaterialTheme.typography.titleMedium, color = CinemaPlatinum)
                    Text(String.format("%.2f×", video.subScale), style = MaterialTheme.typography.labelMedium, color = AtmosCyan)
                }
                Slider(
                    value = video.subScale,
                    onValueChange = onSubScaleChange,
                    valueRange = 0.45f..1.25f,
                    colors = SliderDefaults.colors(thumbColor = AtmosCyan, activeTrackColor = AtmosCyan),
                )
            }
        }

        // All 12 Video Enhancement Modes
        item {
            Text(
                "DEFAULT HDR / SDR→DOLBY VISION MODE (${VideoEnhancementPresets.ALL.size})",
                style = MaterialTheme.typography.labelMedium,
                color = CinemaMuted,
            )
        }
        items(VideoEnhancementPresets.ALL, key = { it.id }) { preset ->
            val tag = if (preset.inverseToneMapping) "ITM · ${preset.targetPeakNits}n" else preset.toneMapping.uppercase()
            PresetSelectionCard(
                title = preset.name,
                subtitle = preset.description,
                badgeText = tag,
                selected = preset.id == video.preset.id,
                accent = DolbyGold,
                onClick = { onSelectVideoPreset(preset) },
                testTag = "engine_video_preset_${preset.id}",
            )
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = CinemaSilver)
        CompactSpecChip(value, tint = accent)
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = CinemaPlatinum)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = CinemaSilver)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = accent,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
