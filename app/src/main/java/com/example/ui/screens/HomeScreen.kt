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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.player.ExtremeUiState
import com.example.player.MediaEntry
import com.example.ui.components.CompactSpecChip
import com.example.ui.components.DolbyAtmosBadge
import com.example.ui.components.DolbyVisionBadge
import com.example.ui.components.ResolutionUhdBadge
import com.example.ui.theme.AtmosCyan
import com.example.ui.theme.CinemaError
import com.example.ui.theme.CinemaMuted
import com.example.ui.theme.CinemaPlatinum
import com.example.ui.theme.CinemaSilver
import com.example.ui.theme.DolbyGold
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OutfitFontFamily

@Composable
fun HomeScreen(
    uiState: ExtremeUiState,
    onOpenFilePicker: () -> Unit,
    onPlayStreamUrl: (url: String, title: String) -> Unit,
    onOpenMedia: (MediaEntry) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onOpenAudioLab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showUrlDialog by remember { mutableStateOf(false) }
    val hero = uiState.showcaseMedia.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(bottom = 104.dp),
    ) {
        // Full-bleed OTT Hero Banner
        item {
            HeroBanner(
                audioPresetLabel = uiState.audioConfig.preset.shortLabel,
                speakerLayout = uiState.audioConfig.layout.code,
                videoPresetLabel = uiState.videoConfig.preset.shortLabel,
                onOpenFilePicker = onOpenFilePicker,
                onOpenUrlDialog = { showUrlDialog = true },
                onPlayHero = { hero?.let(onOpenMedia) },
                onOpenAudioLab = onOpenAudioLab,
            )
        }

        // Active Engine Telemetry Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ActivePresetPill(
                    label = "SPATIAL AUDIO",
                    value = "${uiState.audioConfig.layout.code} · ${uiState.audioConfig.preset.shortLabel}",
                    accent = AtmosCyan,
                    onClick = onOpenAudioLab,
                    modifier = Modifier.weight(1f),
                )
                ActivePresetPill(
                    label = "VIDEO HDR",
                    value = uiState.videoConfig.preset.shortLabel,
                    accent = DolbyGold,
                    onClick = { hero?.let(onOpenMedia) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Recent Playback Shelf
        item {
            SectionHeader(
                title = stringResource(R.string.continue_header),
                subtitle = if (uiState.recentMedia.isNotEmpty()) "${uiState.recentMedia.size} titles" else null,
            )
        }

        if (uiState.recentMedia.isEmpty()) {
            item {
                EmptyScreeningRoomCard(
                    onOpenFilePicker = onOpenFilePicker,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        } else {
            items(uiState.recentMedia, key = { it.id }) { entry ->
                RecentMediaRow(
                    entry = entry,
                    onClick = { onOpenMedia(entry) },
                    onDelete = { onRemoveRecent(entry.uri) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                )
            }
        }

        // Curated Reference 4K & Spatial Showcase
        item {
            Spacer(Modifier.height(18.dp))
            SectionHeader(
                title = stringResource(R.string.showcase_header),
                subtitle = "Open-Source Streams",
            )
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(uiState.showcaseMedia, key = { it.id }) { item ->
                    ShowcasePosterCard(
                        entry = item,
                        onClick = { onOpenMedia(item) },
                    )
                }
            }
        }
    }

    if (showUrlDialog) {
        StreamUrlDialog(
            onDismiss = { showUrlDialog = false },
            onConfirm = { url, title ->
                showUrlDialog = false
                onPlayStreamUrl(url, title)
            },
        )
    }
}

@Composable
private fun HeroBanner(
    audioPresetLabel: String,
    speakerLayout: String,
    videoPresetLabel: String,
    onOpenFilePicker: () -> Unit,
    onOpenUrlDialog: () -> Unit,
    onPlayHero: () -> Unit,
    onOpenAudioLab: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_backdrop)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(410.dp),
    ) {
        AsyncImage(
            model = R.drawable.img_hero_backdrop,
            contentDescription = "ExtremePlayer cinema hero backdrop",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Cinematic directional vignettes fading seamlessly into pure OLED void
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianVoid.copy(alpha = 0.72f),
                        0.32f to Color.Transparent,
                        0.68f to ObsidianVoid.copy(alpha = 0.78f),
                        1.0f to ObsidianVoid,
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ObsidianVoid.copy(alpha = 0.72f),
                        0.65f to Color.Transparent,
                    ),
                ),
        )

        // Top Brand Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "EXTREME",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = 2.6.sp,
                    color = CinemaPlatinum,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "PLAYER",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 18.sp,
                    letterSpacing = 2.6.sp,
                    color = AtmosCyan,
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ObsidianElevated.copy(alpha = 0.75f))
                    .border(1.dp, ObsidianBorder, CircleShape)
                    .clickable(onClick = onOpenAudioLab)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("hero_audio_lab_button"),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.SpatialAudio,
                        contentDescription = "Audio Lab",
                        tint = AtmosCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$speakerLayout · $audioPresetLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = CinemaPlatinum,
                    )
                }
            }
        }

        // Bottom Hero Overlay Content
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ResolutionUhdBadge("4K UHD")
                DolbyVisionBadge()
                DolbyAtmosBadge()
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Theatre-Grade HDR\n& 3D Spatial Sound",
                style = MaterialTheme.typography.displayMedium,
                color = CinemaPlatinum,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "libmpv + libplacebo Vulkan · $videoPresetLabel · Zero-reverb HRTF dome",
                style = MaterialTheme.typography.bodyMedium,
                color = CinemaSilver,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onOpenFilePicker,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CinemaPlatinum,
                        contentColor = ObsidianVoid,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_media_button"),
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.action_open_file),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                OutlinedButton(
                    onClick = onOpenUrlDialog,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("open_url_button"),
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, tint = CinemaPlatinum, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.action_open_url),
                        color = CinemaPlatinum,
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AtmosCyan)
                        .clickable(onClick = onPlayHero)
                        .testTag("play_demo_hero_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = "Play reference showcase",
                        tint = ObsidianVoid,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivePresetPill(
    label: String,
    value: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianSurface)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = CinemaMuted)
            Spacer(Modifier.height(2.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.Rounded.Tune, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = CinemaPlatinum,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = CinemaMuted,
            )
        }
    }
}

@Composable
private fun EmptyScreeningRoomCard(
    onOpenFilePicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_library)
    } else {
        null
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianSurface)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenFilePicker)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = R.drawable.img_empty_library,
            contentDescription = "Private screening room illustration",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(104.dp)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(14.dp)),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.empty_recent_title),
                style = MaterialTheme.typography.titleMedium,
                color = CinemaPlatinum,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.empty_recent_body),
                style = MaterialTheme.typography.bodyMedium,
                color = CinemaSilver,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RecentMediaRow(
    entry: MediaEntry,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = if (entry.durationSec > 0.0) {
        (entry.lastPositionSec / entry.durationSec).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianSurface)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("recent_item_${entry.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AtmosCyan.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume", tint = AtmosCyan, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                entry.title,
                style = MaterialTheme.typography.titleMedium,
                color = CinemaPlatinum,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                entry.subtitleHint.ifBlank { entry.uri.take(40) },
                style = MaterialTheme.typography.bodyMedium,
                color = CinemaMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (progress > 0.01f) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = AtmosCyan,
                    trackColor = Color.White.copy(alpha = 0.12f),
                )
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove from history", tint = CinemaMuted)
        }
    }
}

@Composable
private fun ShowcasePosterCard(
    entry: MediaEntry,
    onClick: () -> Unit,
) {
    val artRes = entry.localArtRes ?: R.drawable.img_hero_backdrop
    val previewPainter = if (LocalInspectionMode.current) painterResource(artRes) else null

    Box(
        modifier = Modifier
            .width(268.dp)
            .aspectRatio(16f / 10f)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("showcase_card_${entry.id}"),
    ) {
        AsyncImage(
            model = artRes,
            contentDescription = entry.title,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to ObsidianVoid.copy(alpha = 0.35f),
                        1.0f to ObsidianVoid.copy(alpha = 0.92f),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            entry.specHints.take(2).forEach { tag ->
                CompactSpecChip(tag, tint = if (tag.contains("DV") || tag.contains("HDR")) DolbyGold else AtmosCyan)
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
        ) {
            Text(
                entry.title,
                style = MaterialTheme.typography.titleLarge,
                color = CinemaPlatinum,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                entry.subtitleHint,
                style = MaterialTheme.typography.labelSmall,
                color = CinemaSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StreamUrlDialog(
    onDismiss: () -> Unit,
    onConfirm: (url: String, title: String) -> Unit,
) {
    var urlText by remember { mutableStateOf("") }
    var titleText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Text(stringResource(R.string.dialog_url_title), color = CinemaPlatinum)
        },
        text = {
            Column(modifier = Modifier.widthIn(min = 280.dp)) {
                OutlinedTextField(
                    value = urlText,
                    onValueChange = {
                        urlText = it
                        error = null
                    },
                    label = { Text("Stream URL") },
                    placeholder = { Text(stringResource(R.string.dialog_url_hint)) },
                    singleLine = true,
                    isError = error != null,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AtmosCyan,
                        focusedLabelColor = AtmosCyan,
                        focusedTextColor = CinemaPlatinum,
                        unfocusedTextColor = CinemaPlatinum,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stream_url_input"),
                )
                if (error != null) {
                    Text(
                        error ?: "",
                        color = CinemaError,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text(stringResource(R.string.dialog_url_title_hint)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DolbyGold,
                        focusedLabelColor = DolbyGold,
                        focusedTextColor = CinemaPlatinum,
                        unfocusedTextColor = CinemaPlatinum,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = urlText.trim()
                    val valid = trimmed.startsWith("http://") ||
                        trimmed.startsWith("https://") ||
                        trimmed.startsWith("rtsp://") ||
                        trimmed.startsWith("rtmp://")
                    if (valid) {
                        onConfirm(trimmed, titleText.trim())
                    } else {
                        error = "Enter a valid http, https, rtsp, or rtmp URL."
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AtmosCyan, contentColor = ObsidianVoid),
                modifier = Modifier.testTag("stream_url_confirm_button"),
            ) {
                Text("Play Stream", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = CinemaSilver)
            }
        },
    )
}
