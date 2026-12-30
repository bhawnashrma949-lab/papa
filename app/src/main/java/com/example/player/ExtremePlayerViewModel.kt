package com.example.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SpatialAudioConfig
import com.example.audio.SpatialAudioEngine
import com.example.audio.SpatialAudioPreset
import com.example.audio.SpatialAudioPresets
import com.example.audio.VirtualSpeakerLayout
import com.example.video.AspectMode
import com.example.video.VideoDecoderConfig
import com.example.video.VideoEnhancementEngine
import com.example.video.VideoEnhancementPreset
import com.example.video.VideoEnhancementPresets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppTab {
    CINEMA,
    AUDIO_LAB,
    ENGINE,
}

data class ExtremeUiState(
    val activeTab: AppTab = AppTab.CINEMA,
    val activeMedia: MediaEntry? = null,
    val isPlayerOpen: Boolean = false,
    val recentMedia: List<MediaEntry> = emptyList(),
    val showcaseMedia: List<MediaEntry> = LibraryRepository.SHOWCASE_STREAMS,
    val audioConfig: SpatialAudioConfig = SpatialAudioConfig(),
    val videoConfig: VideoDecoderConfig = VideoDecoderConfig(),
    val artwork: MovieArtwork? = null,
    val stagedShaderCount: Int = 0,
    val pipelineSummary: String = "",
    val toastMessage: String? = null,
)

class ExtremePlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LibraryRepository(application)
    val audioEngine = SpatialAudioEngine(application)
    val videoEngine = VideoEnhancementEngine(application)
    private val metadataFetcher = MetadataFetcher()
    val playerController = MpvPlayerController(application, audioEngine, videoEngine)

    private val _uiState = MutableStateFlow(ExtremeUiState())
    val uiState: StateFlow<ExtremeUiState> = _uiState.asStateFlow()

    val playbackState: StateFlow<PlaybackUiState> = playerController.state

    private var progressSaverJob: Job? = null
    private var toastJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val sofaReady = audioEngine.prepareSofaAsset()
            val shaderCount = videoEngine.stageShaders()

            val savedAudioPreset = repository.getSavedAudioPresetId()
                ?.let { id -> SpatialAudioPresets.ALL.firstOrNull { it.id == id } }
                ?: SpatialAudioPresets.DEFAULT

            val savedLayout = repository.getSavedSpeakerLayoutCode()
                ?.let { code -> VirtualSpeakerLayout.entries.firstOrNull { it.code == code } }
                ?: savedAudioPreset.recommendedLayout

            val savedVideoPreset = repository.getSavedVideoPresetId()
                ?.let { id -> VideoEnhancementPresets.ALL.firstOrNull { it.id == id } }
                ?: VideoEnhancementPresets.DEFAULT

            val savedAspect = repository.getSavedAspectCode()
                ?.let { code -> AspectMode.entries.firstOrNull { it.code == code } }
                ?: AspectMode.FIT

            val audioConfig = SpatialAudioConfig(
                enabled = repository.getSpatialEnabled(),
                preset = savedAudioPreset,
                layout = savedLayout,
                sofaReady = sofaReady,
            )
            val builtGraph = audioEngine.buildFilterGraph(audioConfig)
            val fullAudioConfig = audioConfig.copy(
                activeBackendLabel = builtGraph.backendLabel,
                activeFilterChain = builtGraph.mpvAfValue,
            )

            val videoConfig = VideoDecoderConfig(
                preset = savedVideoPreset,
                aspectMode = savedAspect,
                useGpuNext = repository.getUseGpuNext(),
                useVulkan = repository.getUseVulkan(),
                subScale = repository.getSavedSubScale(),
            )

            _uiState.update {
                it.copy(
                    recentMedia = repository.getRecents(),
                    audioConfig = fullAudioConfig,
                    videoConfig = videoConfig,
                    stagedShaderCount = shaderCount,
                    pipelineSummary = videoEngine.buildPipelineSummary(videoConfig),
                )
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun openMedia(entry: MediaEntry) {
        val current = _uiState.value
        val parsed = TitleParser.parse(entry.uri, entry.title)
        val cleanEntry = entry.copy(
            title = if (entry.title.isNotBlank()) entry.title else parsed.cleanTitle,
        )

        repository.recordPlayback(cleanEntry)
        _uiState.update {
            it.copy(
                activeMedia = cleanEntry,
                isPlayerOpen = true,
                recentMedia = repository.getRecents(),
                artwork = MovieArtwork(
                    displayTitle = parsed.cleanTitle,
                    year = parsed.year,
                    overview = cleanEntry.subtitleHint,
                ),
            )
        }

        // Start playback & fetch artwork in parallel
        playerController.play(
            rawUri = cleanEntry.uri,
            titleHint = cleanEntry.title,
            resumePositionSec = if (cleanEntry.lastPositionSec > 5.0 &&
                (cleanEntry.durationSec <= 0.0 || cleanEntry.lastPositionSec < cleanEntry.durationSec - 15.0)
            ) {
                cleanEntry.lastPositionSec
            } else {
                0.0
            },
            audioConfig = current.audioConfig,
            videoConfig = current.videoConfig,
        )

        viewModelScope.launch {
            val fetched = metadataFetcher.fetchArtwork(cleanEntry.uri, cleanEntry.title)
            _uiState.update { state ->
                if (state.activeMedia?.uri == cleanEntry.uri) {
                    state.copy(artwork = fetched)
                } else {
                    state
                }
            }
        }

        startProgressSaver(cleanEntry.uri)
    }

    fun openStreamUrl(url: String, customTitle: String) {
        val cleanUrl = url.trim()
        val parsed = TitleParser.parse(cleanUrl, customTitle.ifBlank { null })
        val entry = MediaEntry(
            id = "stream_${cleanUrl.hashCode()}",
            title = parsed.cleanTitle,
            uri = cleanUrl,
            subtitleHint = cleanUrl.substringBefore('?').take(64),
        )
        openMedia(entry)
    }

    fun openLocalUri(uriString: String, displayName: String?) {
        val parsed = TitleParser.parse(displayName ?: uriString)
        val entry = MediaEntry(
            id = "local_${uriString.hashCode()}",
            title = parsed.cleanTitle,
            uri = uriString,
            subtitleHint = displayName ?: "Local Media File",
        )
        openMedia(entry)
    }

    fun closePlayer() {
        persistActiveProgress()
        progressSaverJob?.cancel()
        playerController.setPaused(true)
        playerController.stopPlayback()
        _uiState.update {
            it.copy(
                isPlayerOpen = false,
                recentMedia = repository.getRecents(),
            )
        }
    }

    fun removeRecent(uri: String) {
        repository.removeRecent(uri)
        _uiState.update { it.copy(recentMedia = repository.getRecents()) }
    }

    // --- Spatial Audio Controls ---

    fun setSpatialEnabled(enabled: Boolean) {
        repository.saveSpatialEnabled(enabled)
        updateAudioConfig { it.copy(enabled = enabled) }
        showToast(if (enabled) "Spatial Audio Active" else "Audio Bypass (Bit-Perfect)")
    }

    fun selectAudioPreset(preset: SpatialAudioPreset, adoptRecommendedLayout: Boolean = true) {
        repository.saveAudioPresetId(preset.id)
        if (adoptRecommendedLayout) {
            repository.saveSpeakerLayoutCode(preset.recommendedLayout.code)
        }
        updateAudioConfig { old ->
            old.copy(
                enabled = true,
                preset = preset,
                layout = if (adoptRecommendedLayout) preset.recommendedLayout else old.layout,
            )
        }
        showToast("${preset.name} · ${if (adoptRecommendedLayout) preset.recommendedLayout.code else _uiState.value.audioConfig.layout.code}")
    }

    fun selectSpeakerLayout(layout: VirtualSpeakerLayout) {
        repository.saveSpeakerLayoutCode(layout.code)
        updateAudioConfig { it.copy(enabled = true, layout = layout) }
        showToast("Virtual Stage: ${layout.displayName} (${layout.subtitle})")
    }

    fun setSubBassBoost(db: Float) {
        updateAudioConfig { it.copy(subBassBoostDb = db.coerceIn(-4f, 6f)) }
    }

    fun setMicroDetailTrim(trim: Float) {
        updateAudioConfig { it.copy(microDetailTrim = trim.coerceIn(-0.3f, 0.4f)) }
    }

    private fun updateAudioConfig(transform: (SpatialAudioConfig) -> SpatialAudioConfig) {
        val updated = transform(_uiState.value.audioConfig)
        val built = audioEngine.buildFilterGraph(updated)
        val appliedLabel = playerController.applySpatialAudio(updated)
        val finalConfig = updated.copy(
            activeBackendLabel = appliedLabel,
            activeFilterChain = built.mpvAfValue,
        )
        _uiState.update { it.copy(audioConfig = finalConfig) }
    }

    // --- Video / HDR / Subtitle Controls ---

    fun selectVideoPreset(preset: VideoEnhancementPreset) {
        repository.saveVideoPresetId(preset.id)
        val updated = _uiState.value.videoConfig.copy(preset = preset)
        playerController.applyVideoPreset(preset)
        _uiState.update {
            it.copy(
                videoConfig = updated,
                pipelineSummary = videoEngine.buildPipelineSummary(updated),
            )
        }
        showToast("${preset.name} (${preset.toneMapping.uppercase()})")
    }

    fun selectAspectMode(mode: AspectMode) {
        repository.saveAspectCode(mode.code)
        val updated = _uiState.value.videoConfig.copy(aspectMode = mode)
        playerController.applyAspectMode(mode)
        _uiState.update { it.copy(videoConfig = updated) }
        showToast("Framing: ${mode.displayName}")
    }

    fun cycleAspectMode() {
        val all = AspectMode.entries
        val next = all[(all.indexOf(_uiState.value.videoConfig.aspectMode) + 1) % all.size]
        selectAspectMode(next)
    }

    fun setSubtitleScale(scale: Float) {
        val clamped = scale.coerceIn(0.45f, 1.25f)
        repository.saveSubScale(clamped)
        val updated = _uiState.value.videoConfig.copy(subScale = clamped)
        playerController.applySubtitles(clamped, updated.subMarginY, updated.subDelaySec)
        _uiState.update { it.copy(videoConfig = updated) }
    }

    fun setSubtitleDelay(delaySec: Float) {
        val clamped = delaySec.coerceIn(-10f, 10f)
        val updated = _uiState.value.videoConfig.copy(subDelaySec = clamped)
        playerController.applySubtitles(updated.subScale, updated.subMarginY, clamped)
        _uiState.update { it.copy(videoConfig = updated) }
    }

    fun setAudioDelay(delaySec: Float) {
        val clamped = delaySec.coerceIn(-5f, 5f)
        val updated = _uiState.value.videoConfig.copy(audioDelaySec = clamped)
        playerController.applyAudioDelay(clamped)
        _uiState.update { it.copy(videoConfig = updated) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.5f)
        val updated = _uiState.value.videoConfig.copy(playbackSpeed = clamped)
        playerController.applySpeed(clamped)
        _uiState.update { it.copy(videoConfig = updated) }
        showToast(String.format("%.2fx Speed", clamped))
    }

    fun setUseGpuNext(enabled: Boolean) {
        repository.saveUseGpuNext(enabled)
        val updated = _uiState.value.videoConfig.copy(useGpuNext = enabled)
        _uiState.update {
            it.copy(
                videoConfig = updated,
                pipelineSummary = videoEngine.buildPipelineSummary(updated),
            )
        }
        showToast("Restart video to apply ${if (enabled) "gpu-next (libplacebo)" else "gpu"}")
    }

    fun setUseVulkan(enabled: Boolean) {
        repository.saveUseVulkan(enabled)
        val updated = _uiState.value.videoConfig.copy(useVulkan = enabled)
        _uiState.update {
            it.copy(
                videoConfig = updated,
                pipelineSummary = videoEngine.buildPipelineSummary(updated),
            )
        }
        showToast("Restart video to apply ${if (enabled) "Vulkan" else "OpenGL ES"}")
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2100)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    private fun startProgressSaver(uri: String) {
        progressSaverJob?.cancel()
        progressSaverJob = viewModelScope.launch {
            while (isActive) {
                delay(4000)
                val ps = playbackState.value
                if (ps.durationSec > 0 && ps.positionSec > 1.0) {
                    repository.updateProgress(uri, ps.positionSec, ps.durationSec)
                }
            }
        }
    }

    private fun persistActiveProgress() {
        val active = _uiState.value.activeMedia ?: return
        val ps = playbackState.value
        if (ps.durationSec > 0 && ps.positionSec > 1.0) {
            repository.updateProgress(active.uri, ps.positionSec, ps.durationSec)
        }
    }

    override fun onCleared() {
        persistActiveProgress()
        progressSaverJob?.cancel()
        playerController.destroy()
        super.onCleared()
    }
}
