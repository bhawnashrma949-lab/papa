package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SpatialAudioConfig
import com.example.audio.SpatialAudioPreset
import com.example.audio.SpatialAudioPresets
import com.example.audio.VirtualSpeakerLayout
import com.example.player.TrackItem
import com.example.ui.theme.AtmosCyan
import com.example.ui.theme.CinemaMuted
import com.example.ui.theme.CinemaPlatinum
import com.example.ui.theme.CinemaSilver
import com.example.ui.theme.DolbyGold
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.video.AspectMode
import com.example.video.VideoDecoderConfig
import com.example.video.VideoEnhancementPreset
import com.example.video.VideoEnhancementPresets

enum class PlayerDrawerType {
    NONE,
    SPATIAL_AUDIO,
    VIDEO_HDR,
    TRACKS_SUBS,
}

@Composable
fun GlassDrawerShell(
    title: String,
    subtitle: String,
    accent: Color,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(360.dp)
            .clip(RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp))
            .border(1.dp, ObsidianBorder, RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)),
        color = ObsidianGlass.copy(alpha = 0.94f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = CinemaPlatinum,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("drawer_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close drawer",
                        tint = CinemaPlatinum,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = ObsidianBorder)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun SpatialAudioDrawer(
    config: SpatialAudioConfig,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectLayout: (VirtualSpeakerLayout) -> Unit,
    onSelectPreset: (SpatialAudioPreset) -> Unit,
    onSubBassChange: (Float) -> Unit,
    onMicroDetailChange: (Float) -> Unit,
    onClose: () -> Unit,
) {
    GlassDrawerShell(
        title = "Spatial Audio Engine",
        subtitle = config.activeBackendLabel,
        accent = AtmosCyan,
        onClose = onClose,
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianElevated)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.SpatialAudio,
                            contentDescription = null,
                            tint = if (config.enabled) AtmosCyan else CinemaMuted,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("3D HRTF Spatializer", style = MaterialTheme.typography.titleMedium, color = CinemaPlatinum)
                            Text(
                                if (config.sofaReady) "hrtf.sofa Active · Zero Reverb" else "Binaural Matrix Fallback",
                                style = MaterialTheme.typography.labelSmall,
                                color = CinemaSilver,
                            )
                        }
                    }
                    Switch(
                        checked = config.enabled,
                        onCheckedChange = onToggleEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF050609),
                            checkedTrackColor = AtmosCyan,
                        ),
                        modifier = Modifier.testTag("spatial_audio_toggle"),
                    )
                }
            }

            item {
                Text(
                    "VIRTUAL SPEAKER STAGE",
                    style = MaterialTheme.typography.labelMedium,
                    color = CinemaMuted,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VirtualSpeakerLayout.entries) { layout ->
                        val selected = layout == config.layout
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) AtmosCyan else ObsidianElevated)
                                .border(1.dp, if (selected) AtmosCyan else ObsidianBorder, RoundedCornerShape(10.dp))
                                .clickable { onSelectLayout(layout) }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("layout_chip_${layout.code}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = layout.displayName,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (selected) Color(0xFF050609) else CinemaPlatinum,
                            )
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianElevated.copy(alpha = 0.72f))
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Sub-Bass (<85Hz) Trim", style = MaterialTheme.typography.bodyMedium, color = CinemaPlatinum)
                        Text(
                            String.format("%+.1f dB", config.subBassBoostDb),
                            style = MaterialTheme.typography.labelMedium,
                            color = DolbyGold,
                        )
                    }
                    Slider(
                        value = config.subBassBoostDb,
                        onValueChange = onSubBassChange,
                        valueRange = -4f..6f,
                        colors = SliderDefaults.colors(
                            thumbColor = DolbyGold,
                            activeTrackColor = DolbyGold,
                        ),
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Micro-Detail Foley Lift", style = MaterialTheme.typography.bodyMedium, color = CinemaPlatinum)
                        Text(
                            String.format("%+.0f%%", config.microDetailTrim * 100f),
                            style = MaterialTheme.typography.labelMedium,
                            color = AtmosCyan,
                        )
                    }
                    Slider(
                        value = config.microDetailTrim,
                        onValueChange = onMicroDetailChange,
                        valueRange = -0.3f..0.4f,
                        colors = SliderDefaults.colors(
                            thumbColor = AtmosCyan,
                            activeTrackColor = AtmosCyan,
                        ),
                    )
                }
            }

            item {
                Text(
                    "AUDIOPHILE SOUND MODES (${SpatialAudioPresets.ALL.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = CinemaMuted,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            items(SpatialAudioPresets.ALL, key = { it.id }) { preset ->
                val selected = preset.id == config.preset.id && config.enabled
                PresetSelectionCard(
                    title = preset.name,
                    subtitle = preset.description,
                    badgeText = preset.recommendedLayout.code,
                    selected = selected,
                    accent = AtmosCyan,
                    onClick = { onSelectPreset(preset) },
                    testTag = "audio_preset_${preset.id}",
                )
            }
        }
    }
}

@Composable
fun VideoHdrDrawer(
    config: VideoDecoderConfig,
    pipelineSummary: String,
    onSelectPreset: (VideoEnhancementPreset) -> Unit,
    onSelectAspect: (AspectMode) -> Unit,
    onClose: () -> Unit,
) {
    GlassDrawerShell(
        title = "HDR & Dolby Vision",
        subtitle = pipelineSummary,
        accent = DolbyGold,
        onClose = onClose,
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                Text("SMART FRAMING & ASPECT", style = MaterialTheme.typography.labelMedium, color = CinemaMuted)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AspectMode.entries) { mode ->
                        val selected = mode == config.aspectMode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) DolbyGold else ObsidianElevated)
                                .border(1.dp, if (selected) DolbyGold else ObsidianBorder, RoundedCornerShape(10.dp))
                                .clickable { onSelectAspect(mode) }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("aspect_chip_${mode.name}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = mode.code,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (selected) Color(0xFF050609) else CinemaPlatinum,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = config.aspectMode.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CinemaSilver,
                )
            }

            item {
                Text(
                    "REAL-TIME SHADER & TONE-MAP MODES (${VideoEnhancementPresets.ALL.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = CinemaMuted,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            items(VideoEnhancementPresets.ALL, key = { it.id }) { preset ->
                val selected = preset.id == config.preset.id
                val tag = if (preset.inverseToneMapping) "ITM · ${preset.targetPeakNits}n" else preset.toneMapping.uppercase()
                PresetSelectionCard(
                    title = preset.name,
                    subtitle = preset.description,
                    badgeText = tag,
                    selected = selected,
                    accent = DolbyGold,
                    onClick = { onSelectPreset(preset) },
                    testTag = "video_preset_${preset.id}",
                )
            }
        }
    }
}

@Composable
fun TracksSubtitlesDrawer(
    videoConfig: VideoDecoderConfig,
    audioTracks: List<TrackItem>,
    subtitleTracks: List<TrackItem>,
    onSelectAudioTrack: (Int) -> Unit,
    onSelectSubTrack: (Int?) -> Unit,
    onSubScaleChange: (Float) -> Unit,
    onSubDelayChange: (Float) -> Unit,
    onAudioDelayChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onClose: () -> Unit,
) {
    GlassDrawerShell(
        title = "Tracks & Subtitles",
        subtitle = "Compact Scale ${String.format("%.2f", videoConfig.subScale)} · Speed ${String.format("%.2fx", videoConfig.playbackSpeed)}",
        accent = CinemaPlatinum,
        onClose = onClose,
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianElevated)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Subtitles, null, tint = AtmosCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Subtitle Scale", style = MaterialTheme.typography.titleMedium, color = CinemaPlatinum)
                        }
                        Text(
                            String.format("%.2f×", videoConfig.subScale),
                            style = MaterialTheme.typography.labelMedium,
                            color = AtmosCyan,
                        )
                    }
                    Slider(
                        value = videoConfig.subScale,
                        onValueChange = onSubScaleChange,
                        valueRange = 0.45f..1.25f,
                        colors = SliderDefaults.colors(thumbColor = AtmosCyan, activeTrackColor = AtmosCyan),
                    )
                    DelayStepperRow(
                        label = "Subtitle Sync",
                        valueSec = videoConfig.subDelaySec,
                        onChange = onSubDelayChange,
                    )
                    DelayStepperRow(
                        label = "Audio Sync",
                        valueSec = videoConfig.audioDelaySec,
                        onChange = onAudioDelayChange,
                    )
                }
            }

            item {
                Text("PLAYBACK SPEED", style = MaterialTheme.typography.labelMedium, color = CinemaMuted)
                Spacer(Modifier.height(6.dp))
                val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(speeds) { speed ->
                        val selected = kotlin.math.abs(videoConfig.playbackSpeed - speed) < 0.01f
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) AtmosCyan else ObsidianElevated)
                                .border(1.dp, if (selected) AtmosCyan else ObsidianBorder, RoundedCornerShape(10.dp))
                                .clickable { onSpeedChange(speed) }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                        ) {
                            Text(
                                String.format("%.2gx", speed),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (selected) Color(0xFF050609) else CinemaPlatinum,
                            )
                        }
                    }
                }
            }

            item {
                Text("AUDIO TRACKS", style = MaterialTheme.typography.labelMedium, color = CinemaMuted)
            }
            if (audioTracks.isEmpty()) {
                item {
                    Text(
                        "Default stream audio active",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CinemaSilver,
                    )
                }
            } else {
                items(audioTracks, key = { "a_${it.id}" }) { track ->
                    TrackRow(
                        label = track.title.ifBlank { "Track ${track.id} (${track.lang.uppercase()})" },
                        meta = "${track.lang.uppercase()} · ${track.codec.uppercase()}",
                        selected = track.selected,
                        accent = AtmosCyan,
                        onClick = { onSelectAudioTrack(track.id) },
                    )
                }
            }

            item {
                Text("SUBTITLE TRACKS", style = MaterialTheme.typography.labelMedium, color = CinemaMuted)
            }
            item {
                TrackRow(
                    label = "Off (Disable Subtitles)",
                    meta = "No overlay",
                    selected = subtitleTracks.none { it.selected },
                    accent = DolbyGold,
                    onClick = { onSelectSubTrack(null) },
                )
            }
            items(subtitleTracks, key = { "s_${it.id}" }) { track ->
                TrackRow(
                    label = track.title.ifBlank { "Subtitle ${track.id} (${track.lang.uppercase()})" },
                    meta = "${track.lang.uppercase()} · ${track.codec.uppercase()}",
                    selected = track.selected,
                    accent = DolbyGold,
                    onClick = { onSelectSubTrack(track.id) },
                )
            }
        }
    }
}

@Composable
private fun DelayStepperRow(
    label: String,
    valueSec: Float,
    onChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = CinemaSilver)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange(valueSec - 0.1f) }) {
                Icon(Icons.Rounded.Remove, "Decrease $label", tint = CinemaPlatinum, modifier = Modifier.size(18.dp))
            }
            Text(
                String.format("%+.1fs", valueSec),
                style = MaterialTheme.typography.labelMedium,
                color = CinemaPlatinum,
                modifier = Modifier.width(48.dp),
            )
            IconButton(onClick = { onChange(valueSec + 0.1f) }) {
                Icon(Icons.Rounded.Add, "Increase $label", tint = CinemaPlatinum, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun TrackRow(
    label: String,
    meta: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.14f) else ObsidianElevated)
            .border(1.dp, if (selected) accent.copy(alpha = 0.7f) else ObsidianBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = CinemaPlatinum, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(meta, style = MaterialTheme.typography.labelSmall, color = CinemaSilver)
        }
        if (selected) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = accent, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun PresetSelectionCard(
    title: String,
    subtitle: String,
    badgeText: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.14f) else ObsidianElevated.copy(alpha = 0.85f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent.copy(alpha = 0.85f) else ObsidianBorder,
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) CinemaPlatinum else CinemaPlatinum.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                CompactSpecChip(
                    label = badgeText,
                    tint = if (selected) accent else CinemaSilver,
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = CinemaSilver,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.Tune,
            contentDescription = if (selected) "Active preset" else "Select preset",
            tint = if (selected) accent else CinemaMuted,
            modifier = Modifier.size(20.dp),
        )
    }
}
