package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tonality
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import com.example.audio.SpatialAudioPreset
import com.example.audio.VirtualSpeakerLayout
import com.example.player.ExtremeUiState
import com.example.player.MpvPlayerController
import com.example.player.PlaybackUiState
import com.example.ui.components.LiveStreamSpecBadgeRow
import com.example.ui.components.PlayerDrawerType
import com.example.ui.components.SpatialAudioDrawer
import com.example.ui.components.TracksSubtitlesDrawer
import com.example.ui.components.VideoHdrDrawer
import com.example.ui.theme.AtmosCyan
import com.example.ui.theme.CinemaPlatinum
import com.example.ui.theme.CinemaSilver
import com.example.ui.theme.DolbyGold
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OutfitFontFamily
import com.example.video.AspectMode
import com.example.video.VideoEnhancementPreset
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun PlayerScreen(
    uiState: ExtremeUiState,
    playbackState: PlaybackUiState,
    playerController: MpvPlayerController,
    onClose: () -> Unit,
    onToggleSpatial: (Boolean) -> Unit,
    onSelectSpeakerLayout: (VirtualSpeakerLayout) -> Unit,
    onSelectAudioPreset: (SpatialAudioPreset) -> Unit,
    onSubBassChange: (Float) -> Unit,
    onMicroDetailChange: (Float) -> Unit,
    onSelectVideoPreset: (VideoEnhancementPreset) -> Unit,
    onSelectAspectMode: (AspectMode) -> Unit,
    onCycleAspectMode: () -> Unit,
    onSubScaleChange: (Float) -> Unit,
    onSubDelayChange: (Float) -> Unit,
    onAudioDelayChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var activeDrawer by remember { mutableStateOf(PlayerDrawerType.NONE) }
    var isLandscape by remember { mutableStateOf(true) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }

    // Gesture feedback pills
    var gestureHudLabel by remember { mutableStateOf<String?>(null) }
    var gestureHudProgress by remember { mutableFloatStateOf(0f) }
    var isBrightnessHud by remember { mutableStateOf(true) }
    var brightnessLevel by remember {
        val current = activity?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (current in 0f..1f) current else 0.65f)
    }
    var seekFlashText by remember { mutableStateOf<String?>(null) }

    // Handle Android Back button cleanly
    BackHandler {
        when {
            activeDrawer != PlayerDrawerType.NONE -> activeDrawer = PlayerDrawerType.NONE
            isLocked -> isLocked = false
            else -> onClose()
        }
    }

    // Enter immersive fullscreen landscape cinema mode & keep screen awake
    DisposableEffect(activity) {
        val window = activity?.window
        val originalOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = originalOrientation
            playerController.detachSurface()
        }
    }

    // Auto-hide controls while playing
    LaunchedEffect(controlsVisible, playbackState.isPaused, activeDrawer, isScrubbing) {
        if (controlsVisible && !playbackState.isPaused && activeDrawer == PlayerDrawerType.NONE && !isScrubbing) {
            delay(4200)
            controlsVisible = false
        }
    }

    // Clear double-tap seek indicator
    LaunchedEffect(seekFlashText) {
        if (seekFlashText != null) {
            delay(700)
            seekFlashText = null
        }
    }

    // Clear brightness/volume HUD after swipe ends
    LaunchedEffect(gestureHudLabel) {
        if (gestureHudLabel != null) {
            delay(1100)
            gestureHudLabel = null
        }
    }

    val duration = playbackState.durationSec.coerceAtLeast(0.0)
    val displayPos = if (isScrubbing) scrubValue.toDouble() else playbackState.positionSec

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        // Real libmpv Hardware Video Surface
        AndroidView(
            factory = { ctx ->
                SurfaceView(ctx).apply {
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) {
                            playerController.attachSurface(holder.surface)
                        }

                        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                            playerController.attachSurface(holder.surface)
                        }

                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            playerController.detachSurface()
                        }
                    })
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Touch Gesture Layer (Single Tap Controls, Double Tap ±10s, Vertical Brightness/Volume)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLocked, activeDrawer) {
                    detectTapGestures(
                        onTap = {
                            if (activeDrawer != PlayerDrawerType.NONE) {
                                activeDrawer = PlayerDrawerType.NONE
                            } else {
                                controlsVisible = !controlsVisible
                            }
                        },
                        onDoubleTap = { offset ->
                            if (isLocked || activeDrawer != PlayerDrawerType.NONE) return@detectTapGestures
                            if (offset.x < size.width * 0.42f) {
                                playerController.seekRelative(-10.0)
                                seekFlashText = "−10s"
                            } else if (offset.x > size.width * 0.58f) {
                                playerController.seekRelative(10.0)
                                seekFlashText = "+10s"
                            } else {
                                playerController.togglePause()
                            }
                        },
                    )
                }
                .pointerInput(isLocked, activeDrawer) {
                    detectVerticalDragGestures { change, dragAmount ->
                        if (isLocked || activeDrawer != PlayerDrawerType.NONE) return@detectVerticalDragGestures
                        val delta = -dragAmount / size.height.coerceAtLeast(1) * 1.45f
                        if (change.position.x < size.width * 0.5f) {
                            isBrightnessHud = true
                            brightnessLevel = (brightnessLevel + delta).coerceIn(0.05f, 1.0f)
                            activity?.window?.let { w ->
                                val lp = w.attributes
                                lp.screenBrightness = brightnessLevel
                                w.attributes = lp
                            }
                            gestureHudProgress = brightnessLevel
                            gestureHudLabel = "${(brightnessLevel * 100).toInt()}%"
                        } else {
                            isBrightnessHud = false
                            val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume
                            val nextNorm = (currentVol + delta).coerceIn(0f, 1f)
                            audioManager.setStreamVolume(
                                AudioManager.STREAM_MUSIC,
                                (nextNorm * maxVolume).toInt(),
                                0,
                            )
                            gestureHudProgress = nextNorm
                            gestureHudLabel = "${(nextNorm * 100).toInt()}%"
                        }
                    }
                },
        )

        // Buffering spinner
        if (playbackState.isBuffering) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(color = AtmosCyan, strokeWidth = 3.dp)
                if (playbackState.bufferPercent in 1..99) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Buffering ${playbackState.bufferPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = CinemaPlatinum,
                    )
                }
            }
        }

        // OTT PAUSE MENU OVERLAY (Dynamic Logo, Backdrop, Specs Badges & Overview)
        AnimatedVisibility(
            visible = playbackState.isPaused && activeDrawer == PlayerDrawerType.NONE && !isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            OttPauseBackdrop(
                title = uiState.artwork?.displayTitle ?: uiState.activeMedia?.title ?: "Untitled Feature",
                year = uiState.artwork?.year,
                overview = uiState.artwork?.overview ?: "",
                clearLogoUrl = uiState.artwork?.clearLogoUrl,
                backdropUrl = uiState.artwork?.backdropUrl,
                uiState = uiState,
                playbackState = playbackState,
            )
        }

        // Native Unavailable / Stream Error Banner (if running without libmpv .so on host)
        if (!playbackState.isNativeAvailable || playbackState.errorMessage != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 66.dp, start = 20.dp, end = 20.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianGlass)
                    .border(1.dp, DolbyGold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    text = playbackState.errorMessage ?: "Stream status unavailable",
                    style = MaterialTheme.typography.labelMedium,
                    color = DolbyGold,
                )
            }
        }

        // Seek Double-Tap Ripple Pill
        AnimatedVisibility(
            visible = seekFlashText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ObsidianGlass)
                    .border(1.dp, AtmosCyan.copy(alpha = 0.65f), CircleShape)
                    .padding(horizontal = 24.dp, vertical = 14.dp),
            ) {
                Text(
                    text = seekFlashText ?: "",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = AtmosCyan,
                )
            }
        }

        // Brightness / Volume Vertical Swipe HUD
        AnimatedVisibility(
            visible = gestureHudLabel != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(if (isBrightnessHud) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianGlass)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = if (isBrightnessHud) Icons.Rounded.BrightnessMedium else Icons.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = if (isBrightnessHud) DolbyGold else AtmosCyan,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { gestureHudProgress },
                    color = if (isBrightnessHud) DolbyGold else AtmosCyan,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier
                        .width(64.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = gestureHudLabel ?: "",
                    style = MaterialTheme.typography.labelMedium,
                    color = CinemaPlatinum,
                )
            }
        }

        // Preset Change Toast Pill
        AnimatedVisibility(
            visible = uiState.toastMessage != null && activeDrawer == PlayerDrawerType.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 18.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ObsidianGlass)
                    .border(1.dp, AtmosCyan.copy(alpha = 0.6f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    uiState.toastMessage ?: "",
                    style = MaterialTheme.typography.labelMedium,
                    color = CinemaPlatinum,
                )
            }
        }

        // Locked Controls Minimal Unlock Button
        AnimatedVisibility(
            visible = isLocked && controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(16.dp),
        ) {
            IconButton(
                onClick = { isLocked = false },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ObsidianGlass)
                    .border(1.dp, DolbyGold, CircleShape)
                    .testTag("unlock_controls_button"),
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = "Unlock controls", tint = DolbyGold)
            }
        }

        // Primary Player Transport Chrome
        AnimatedVisibility(
            visible = controlsVisible && !isLocked && activeDrawer == PlayerDrawerType.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(ObsidianVoid.copy(alpha = 0.86f), Color.Transparent)),
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("player_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = CinemaPlatinum)
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.artwork?.displayTitle ?: uiState.activeMedia?.title ?: "ExtremePlayer",
                            style = MaterialTheme.typography.titleLarge,
                            color = CinemaPlatinum,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${uiState.audioConfig.layout.code} · ${uiState.audioConfig.preset.shortLabel}  •  ${uiState.videoConfig.preset.shortLabel}  •  ${uiState.videoConfig.aspectMode.code}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AtmosCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = { isLocked = true },
                        modifier = Modifier.testTag("lock_controls_button"),
                    ) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = "Lock controls", tint = CinemaPlatinum)
                    }
                    IconButton(
                        onClick = {
                            isLandscape = !isLandscape
                            activity?.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            }
                        },
                        modifier = Modifier.testTag("rotate_screen_button"),
                    ) {
                        Icon(Icons.Rounded.ScreenRotation, contentDescription = "Rotate screen", tint = CinemaPlatinum)
                    }
                }

                // Center Play / Seek Transport
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            playerController.seekRelative(-10.0)
                            seekFlashText = "−10s"
                        },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(ObsidianGlass.copy(alpha = 0.72f))
                            .testTag("seek_back_button"),
                    ) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10s", tint = CinemaPlatinum, modifier = Modifier.size(30.dp))
                    }
                    IconButton(
                        onClick = { playerController.togglePause() },
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(CinemaPlatinum)
                            .testTag("play_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (playbackState.isPaused) "Play" else "Pause",
                            tint = ObsidianVoid,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            playerController.seekRelative(10.0)
                            seekFlashText = "+10s"
                        },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(ObsidianGlass.copy(alpha = 0.72f))
                            .testTag("seek_forward_button"),
                    ) {
                        Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = CinemaPlatinum, modifier = Modifier.size(30.dp))
                    }
                }

                // Bottom Timeline & Instant Engine Drawers Bar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.92f))),
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            formatTimestamp(displayPos),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = CinemaPlatinum,
                            modifier = Modifier.width(52.dp),
                        )
                        Slider(
                            value = displayPos.toFloat().coerceIn(0f, duration.toFloat().coerceAtLeast(1f)),
                            onValueChange = {
                                isScrubbing = true
                                scrubValue = it
                            },
                            onValueChangeFinished = {
                                isScrubbing = false
                                playerController.seekTo(scrubValue.toDouble())
                            },
                            valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = AtmosCyan,
                                activeTrackColor = AtmosCyan,
                                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            formatTimestamp(duration),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = CinemaSilver,
                            modifier = Modifier.width(52.dp),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayerChipAction(
                            icon = Icons.Rounded.SpatialAudio,
                            label = "Audio · ${uiState.audioConfig.layout.code}",
                            accent = AtmosCyan,
                            onClick = { activeDrawer = PlayerDrawerType.SPATIAL_AUDIO },
                            testTag = "drawer_audio_button",
                        )
                        PlayerChipAction(
                            icon = Icons.Rounded.Tonality,
                            label = uiState.videoConfig.preset.shortLabel,
                            accent = DolbyGold,
                            onClick = { activeDrawer = PlayerDrawerType.VIDEO_HDR },
                            testTag = "drawer_video_button",
                        )
                        PlayerChipAction(
                            icon = Icons.Rounded.AspectRatio,
                            label = uiState.videoConfig.aspectMode.code,
                            accent = CinemaPlatinum,
                            onClick = onCycleAspectMode,
                            testTag = "cycle_aspect_button",
                        )
                        PlayerChipAction(
                            icon = Icons.Rounded.Subtitles,
                            label = "Tracks",
                            accent = CinemaPlatinum,
                            onClick = {
                                playerController.refreshTracks()
                                activeDrawer = PlayerDrawerType.TRACKS_SUBS
                            },
                            testTag = "drawer_tracks_button",
                        )
                    }
                }
            }
        }

        // Slide-In Preset Drawers
        AnimatedVisibility(
            visible = activeDrawer != PlayerDrawerType.NONE,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            when (activeDrawer) {
                PlayerDrawerType.SPATIAL_AUDIO -> SpatialAudioDrawer(
                    config = uiState.audioConfig,
                    onToggleEnabled = onToggleSpatial,
                    onSelectLayout = onSelectSpeakerLayout,
                    onSelectPreset = onSelectAudioPreset,
                    onSubBassChange = onSubBassChange,
                    onMicroDetailChange = onMicroDetailChange,
                    onClose = { activeDrawer = PlayerDrawerType.NONE },
                )
                PlayerDrawerType.VIDEO_HDR -> VideoHdrDrawer(
                    config = uiState.videoConfig,
                    pipelineSummary = uiState.pipelineSummary,
                    onSelectPreset = onSelectVideoPreset,
                    onSelectAspect = onSelectAspectMode,
                    onClose = { activeDrawer = PlayerDrawerType.NONE },
                )
                PlayerDrawerType.TRACKS_SUBS -> TracksSubtitlesDrawer(
                    videoConfig = uiState.videoConfig,
                    audioTracks = playbackState.audioTracks,
                    subtitleTracks = playbackState.subtitleTracks,
                    onSelectAudioTrack = playerController::selectAudioTrack,
                    onSelectSubTrack = playerController::selectSubtitleTrack,
                    onSubScaleChange = onSubScaleChange,
                    onSubDelayChange = onSubDelayChange,
                    onAudioDelayChange = onAudioDelayChange,
                    onSpeedChange = onSpeedChange,
                    onClose = { activeDrawer = PlayerDrawerType.NONE },
                )
                PlayerDrawerType.NONE -> Unit
            }
        }
    }
}

@Composable
private fun OttPauseBackdrop(
    title: String,
    year: Int?,
    overview: String,
    clearLogoUrl: String?,
    backdropUrl: String?,
    uiState: ExtremeUiState,
    playbackState: PlaybackUiState,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (!backdropUrl.isNullOrBlank()) {
            AsyncImage(
                model = backdropUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.28f,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ObsidianVoid.copy(alpha = 0.88f),
                        0.58f to ObsidianVoid.copy(alpha = 0.56f),
                        1.0f to ObsidianVoid.copy(alpha = 0.28f),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .widthIn(max = 520.dp)
                .padding(horizontal = 32.dp, vertical = 24.dp),
        ) {
            Text(
                text = "PAUSED",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                letterSpacing = 2.4.sp,
                color = AtmosCyan,
            )
            Spacer(Modifier.height(10.dp))

            if (!clearLogoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = clearLogoUrl,
                    contentDescription = "$title official logo",
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    modifier = Modifier
                        .height(74.dp)
                        .fillMaxWidth(0.85f),
                )
            } else {
                Text(
                    text = title.uppercase(),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    lineHeight = 38.sp,
                    letterSpacing = 1.2.sp,
                    color = CinemaPlatinum,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (year != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = year.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = CinemaSilver,
                )
            }

            Spacer(Modifier.height(14.dp))
            LiveStreamSpecBadgeRow(
                specs = playbackState.streamSpecs,
                spatialActive = uiState.audioConfig.enabled,
                speakerLayoutCode = uiState.audioConfig.layout.code,
                isSdrToDvActive = uiState.videoConfig.preset.isSdrToHdr,
            )

            if (overview.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = overview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CinemaSilver.copy(alpha = 0.92f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PlayerChipAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianGlass)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = CinemaPlatinum,
            maxLines = 1,
        )
    }
}

private fun formatTimestamp(seconds: Double): String {
    val total = seconds.toLong().coerceAtLeast(0L)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}
