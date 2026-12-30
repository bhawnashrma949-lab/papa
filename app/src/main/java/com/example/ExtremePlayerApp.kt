package com.example

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.SpatialAudio
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.player.AppTab
import com.example.player.ExtremePlayerViewModel
import com.example.ui.screens.AudioLabScreen
import com.example.ui.screens.EngineScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.theme.AtmosCyan
import com.example.ui.theme.CinemaMuted
import com.example.ui.theme.CinemaPlatinum
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid

@Composable
fun ExtremePlayerApp(
    viewModel: ExtremePlayerViewModel,
    incomingUri: Uri?,
    onConsumeIncomingUri: () -> Unit,
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    // Zero-permission Android Storage Access Framework document picker for local movies/MKVs
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
            }
            val displayName = resolveDisplayName(context, uri)
            viewModel.openLocalUri(uri.toString(), displayName)
        }
    }

    LaunchedEffect(incomingUri) {
        if (incomingUri != null) {
            val displayName = resolveDisplayName(context, incomingUri)
            viewModel.openLocalUri(incomingUri.toString(), displayName)
            onConsumeIncomingUri()
        }
    }

    val openPicker: () -> Unit = {
        filePicker.launch(
            arrayOf(
                "video/*",
                "application/x-matroska",
                "application/octet-stream",
            ),
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 700.dp

            if (isExpanded) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        contentColor = CinemaPlatinum,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = uiState.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { TabIcon(tab, selected) },
                                label = { Text(tabLabel(tab)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianVoid,
                                    selectedTextColor = AtmosCyan,
                                    indicatorColor = AtmosCyan,
                                    unselectedIconColor = CinemaMuted,
                                    unselectedTextColor = CinemaMuted,
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                    TabContent(
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenPicker = openPicker,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Scaffold(
                    containerColor = ObsidianVoid,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        NavigationBar(
                            containerColor = ObsidianSurface.copy(alpha = 0.96f),
                            contentColor = CinemaPlatinum,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = uiState.activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { TabIcon(tab, selected) },
                                    label = { Text(tabLabel(tab)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ObsidianVoid,
                                        selectedTextColor = AtmosCyan,
                                        indicatorColor = AtmosCyan,
                                        unselectedIconColor = CinemaMuted,
                                        unselectedTextColor = CinemaMuted,
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    TabContent(
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenPicker = openPicker,
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }

        // Global Toast Pill when browsing tabs
        AnimatedVisibility(
            visible = uiState.toastMessage != null && !uiState.isPlayerOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 86.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ObsidianGlass)
                    .border(1.dp, AtmosCyan.copy(alpha = 0.55f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(uiState.toastMessage ?: "", color = CinemaPlatinum)
            }
        }

        // Fullscreen Immersive Player Overlay
        AnimatedVisibility(
            visible = uiState.isPlayerOpen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            PlayerScreen(
                uiState = uiState,
                playbackState = playbackState,
                playerController = viewModel.playerController,
                onClose = viewModel::closePlayer,
                onToggleSpatial = viewModel::setSpatialEnabled,
                onSelectSpeakerLayout = viewModel::selectSpeakerLayout,
                onSelectAudioPreset = { viewModel.selectAudioPreset(it, adoptRecommendedLayout = true) },
                onSubBassChange = viewModel::setSubBassBoost,
                onMicroDetailChange = viewModel::setMicroDetailTrim,
                onSelectVideoPreset = viewModel::selectVideoPreset,
                onSelectAspectMode = viewModel::selectAspectMode,
                onCycleAspectMode = viewModel::cycleAspectMode,
                onSubScaleChange = viewModel::setSubtitleScale,
                onSubDelayChange = viewModel::setSubtitleDelay,
                onAudioDelayChange = viewModel::setAudioDelay,
                onSpeedChange = viewModel::setPlaybackSpeed,
            )
        }
    }
}

@Composable
private fun TabContent(
    uiState: com.example.player.ExtremeUiState,
    viewModel: ExtremePlayerViewModel,
    onOpenPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState.activeTab) {
        AppTab.CINEMA -> HomeScreen(
            uiState = uiState,
            onOpenFilePicker = onOpenPicker,
            onPlayStreamUrl = viewModel::openStreamUrl,
            onOpenMedia = viewModel::openMedia,
            onRemoveRecent = viewModel::removeRecent,
            onOpenAudioLab = { viewModel.selectTab(AppTab.AUDIO_LAB) },
            modifier = modifier,
        )
        AppTab.AUDIO_LAB -> AudioLabScreen(
            uiState = uiState,
            onToggleEnabled = viewModel::setSpatialEnabled,
            onSelectLayout = viewModel::selectSpeakerLayout,
            onSelectPreset = { viewModel.selectAudioPreset(it, adoptRecommendedLayout = true) },
            onSubBassChange = viewModel::setSubBassBoost,
            onMicroDetailChange = viewModel::setMicroDetailTrim,
            modifier = modifier,
        )
        AppTab.ENGINE -> EngineScreen(
            uiState = uiState,
            onToggleGpuNext = viewModel::setUseGpuNext,
            onToggleVulkan = viewModel::setUseVulkan,
            onSelectVideoPreset = viewModel::selectVideoPreset,
            onSelectAspectMode = viewModel::selectAspectMode,
            onSubScaleChange = viewModel::setSubtitleScale,
            modifier = modifier,
        )
    }
}

@Composable
private fun TabIcon(tab: AppTab, selected: Boolean) {
    val icon = when (tab) {
        AppTab.CINEMA -> if (selected) Icons.Rounded.Movie else Icons.Outlined.Movie
        AppTab.AUDIO_LAB -> if (selected) Icons.Rounded.SpatialAudio else Icons.Outlined.SpatialAudio
        AppTab.ENGINE -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
    }
    Icon(imageVector = icon, contentDescription = tabLabel(tab))
}

@Composable
private fun tabLabel(tab: AppTab): String = when (tab) {
    AppTab.CINEMA -> stringResource(R.string.nav_cinema)
    AppTab.AUDIO_LAB -> stringResource(R.string.nav_studio)
    AppTab.ENGINE -> stringResource(R.string.nav_settings)
}

private fun resolveDisplayName(context: android.content.Context, uri: Uri): String? {
    if (uri.scheme != "content") return uri.lastPathSegment
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    } catch (_: Exception) {
        uri.lastPathSegment
    }
}
