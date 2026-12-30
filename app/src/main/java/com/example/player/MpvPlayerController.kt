package com.example.player

import android.content.Context
import android.net.Uri
import android.util.Log
import android.view.Surface
import com.example.audio.SpatialAudioConfig
import com.example.audio.SpatialAudioEngine
import com.example.video.AspectMode
import com.example.video.VideoDecoderConfig
import com.example.video.VideoEnhancementEngine
import com.example.video.VideoEnhancementPreset
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.MPVNode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

data class PlaybackUiState(
    val isEngineReady: Boolean = false,
    val isNativeAvailable: Boolean = true,
    val isPaused: Boolean = true,
    val isBuffering: Boolean = false,
    val isEnded: Boolean = false,
    val positionSec: Double = 0.0,
    val durationSec: Double = 0.0,
    val bufferPercent: Int = 0,
    val errorMessage: String? = null,
    val streamSpecs: StreamSpecs = StreamSpecs(),
    val audioTracks: List<TrackItem> = emptyList(),
    val subtitleTracks: List<TrackItem> = emptyList(),
    val statusToast: String? = null,
)

/**
 * Safe lifecycle & DSP controller over `io.github.abdallahmehiz:mpv-android-lib` (`is.xyz.mpv.MPV`).
 */
class MpvPlayerController(
    private val context: Context,
    private val audioEngine: SpatialAudioEngine,
    private val videoEngine: VideoEnhancementEngine,
) : MPV.EventObserver {

    companion object {
        private const val TAG = "MpvPlayerController"
        // Standard libmpv/client.h enum constants
        private const val MPV_FORMAT_STRING = 1
        private const val MPV_FORMAT_FLAG = 3
        private const val MPV_FORMAT_INT64 = 4
        private const val MPV_FORMAT_DOUBLE = 5
        private const val MPV_EVENT_END_FILE = 7
        private const val MPV_EVENT_FILE_LOADED = 8
        private const val MPV_EVENT_PLAYBACK_RESTART = 21
    }

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var mpv: MPV? = null
    @Volatile
    private var initialized = false
    private var nativeBroken = false
    private var currentSurface: Surface? = null
    private var currentFilenameHint: String = ""
    private var pendingResumeSec: Double = 0.0
    private var lastAudioConfig: SpatialAudioConfig = SpatialAudioConfig()
    private var lastVideoConfig: VideoDecoderConfig = VideoDecoderConfig()

    fun ensureInitialized(
        audioConfig: SpatialAudioConfig,
        videoConfig: VideoDecoderConfig,
    ): Boolean {
        lastAudioConfig = audioConfig
        lastVideoConfig = videoConfig
        if (initialized && mpv != null) return true
        if (nativeBroken) return false

        return try {
            audioEngine.prepareSofaAsset()
            videoEngine.stageShaders()

            val instance = MPV()
            instance.create(context.applicationContext)

            val configDir = File(context.filesDir, "mpv").apply { mkdirs() }
            instance.setOptionString("config", "yes")
            instance.setOptionString("config-dir", configDir.absolutePath)
            instance.setOptionString("user-agent", "ExtremePlayer/1.0 libmpv-libplacebo")

            videoEngine.buildInitOptions(videoConfig).forEach { (key, value) ->
                instance.setOptionString(key, value)
            }

            // Apply initial video enhancement preset before init
            videoEngine.buildRuntimePresetProperties(videoConfig.preset).forEach { (key, value) ->
                instance.setOptionString(key, value)
            }

            instance.init()
            instance.addObserver(this)
            mpv = instance

            observeCoreProperties(instance)
            initialized = true
            _state.update {
                it.copy(isEngineReady = true, isNativeAvailable = true, errorMessage = null)
            }

            applySpatialAudio(audioConfig)
            applyAspectMode(videoConfig.aspectMode)
            applySubtitles(videoConfig.subScale, videoConfig.subMarginY, videoConfig.subDelaySec)
            Log.i(TAG, "libmpv (is.xyz.mpv.MPV) initialized successfully.")
            true
        } catch (t: Throwable) {
            nativeBroken = true
            Log.e(TAG, "libmpv init unavailable: ${t.message}", t)
            _state.update {
                it.copy(
                    isEngineReady = false,
                    isNativeAvailable = false,
                    errorMessage = "Native libmpv engine unavailable in this environment (${t.javaClass.simpleName}).",
                )
            }
            false
        }
    }

    private fun observeCoreProperties(instance: MPV) {
        safeObserve(instance, "time-pos", MPV_FORMAT_DOUBLE)
        safeObserve(instance, "duration", MPV_FORMAT_DOUBLE)
        safeObserve(instance, "pause", MPV_FORMAT_FLAG)
        safeObserve(instance, "paused-for-cache", MPV_FORMAT_FLAG)
        safeObserve(instance, "cache-buffering-state", MPV_FORMAT_INT64)
        safeObserve(instance, "eof-reached", MPV_FORMAT_FLAG)
        safeObserve(instance, "video-params/w", MPV_FORMAT_INT64)
        safeObserve(instance, "video-params/h", MPV_FORMAT_INT64)
        safeObserve(instance, "video-params/primaries", MPV_FORMAT_STRING)
        safeObserve(instance, "video-params/gamma", MPV_FORMAT_STRING)
        safeObserve(instance, "video-codec", MPV_FORMAT_STRING)
        safeObserve(instance, "hwdec-current", MPV_FORMAT_STRING)
        safeObserve(instance, "estimated-vf-fps", MPV_FORMAT_DOUBLE)
        safeObserve(instance, "video-bitrate", MPV_FORMAT_INT64)
        safeObserve(instance, "audio-codec-name", MPV_FORMAT_STRING)
        safeObserve(instance, "audio-params/channel-count", MPV_FORMAT_INT64)
        safeObserve(instance, "audio-params/hr-channels", MPV_FORMAT_STRING)
        safeObserve(instance, "audio-params/samplerate", MPV_FORMAT_INT64)
        safeObserve(instance, "media-title", MPV_FORMAT_STRING)
    }

    private fun safeObserve(instance: MPV, prop: String, format: Int) {
        try {
            instance.observeProperty(prop, format)
        } catch (_: Throwable) {
        }
    }

    fun attachSurface(surface: Surface) {
        currentSurface = surface
        val instance = mpv ?: return
        if (!initialized) return
        try {
            instance.attachSurface(surface)
            instance.setPropertyString("force-window", "yes")
            instance.setPropertyString("vo", if (lastVideoConfig.useGpuNext) "gpu-next" else "gpu")
        } catch (t: Throwable) {
            Log.w(TAG, "attachSurface failed: ${t.message}")
        }
    }

    fun detachSurface() {
        currentSurface = null
        val instance = mpv ?: return
        if (!initialized) return
        try {
            instance.setPropertyString("vo", "null")
            instance.detachSurface()
        } catch (_: Throwable) {
        }
    }

    fun play(
        rawUri: String,
        titleHint: String,
        resumePositionSec: Double = 0.0,
        audioConfig: SpatialAudioConfig,
        videoConfig: VideoDecoderConfig,
    ) {
        currentFilenameHint = "$titleHint $rawUri"
        pendingResumeSec = resumePositionSec.coerceAtLeast(0.0)

        if (!ensureInitialized(audioConfig, videoConfig)) {
            _state.update {
                it.copy(
                    streamSpecs = buildStreamSpecs(filenameHint = currentFilenameHint),
                    isPaused = true,
                )
            }
            return
        }

        val instance = mpv ?: return
        val resolvedPath = resolvePlayablePath(rawUri)
        if (resolvedPath == null) {
            _state.update { it.copy(errorMessage = "Could not open media URI.") }
            return
        }

        try {
            currentSurface?.let { surface ->
                instance.attachSurface(surface)
                instance.setPropertyString("vo", if (videoConfig.useGpuNext) "gpu-next" else "gpu")
            }
            _state.update {
                it.copy(
                    errorMessage = null,
                    isEnded = false,
                    isBuffering = true,
                    positionSec = pendingResumeSec,
                    streamSpecs = buildStreamSpecs(filenameHint = currentFilenameHint),
                )
            }
            instance.command("loadfile", resolvedPath, "replace")
            instance.setPropertyBoolean("pause", false)
            applySpatialAudio(audioConfig)
            applyVideoPreset(videoConfig.preset)
            applyAspectMode(videoConfig.aspectMode)
            applySubtitles(videoConfig.subScale, videoConfig.subMarginY, videoConfig.subDelaySec)
        } catch (t: Throwable) {
            Log.e(TAG, "Playback command failed: ${t.message}", t)
            _state.update { it.copy(errorMessage = "Playback failed: ${t.message}") }
        }
    }

    private fun resolvePlayablePath(rawUri: String): String? {
        if (!rawUri.startsWith("content://")) return rawUri
        return try {
            val uri = Uri.parse(rawUri)
            val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
            val fd = pfd.detachFd()
            "fd://$fd"
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open content URI: ${e.message}")
            null
        }
    }

    fun togglePause() {
        val instance = mpv ?: return
        if (!initialized) return
        try {
            val paused = instance.getPropertyBoolean("pause") ?: false
            instance.setPropertyBoolean("pause", !paused)
        } catch (_: Throwable) {
        }
    }

    fun setPaused(pause: Boolean) {
        val instance = mpv ?: return
        if (!initialized) return
        try {
            instance.setPropertyBoolean("pause", pause)
        } catch (_: Throwable) {
        }
    }

    fun seekTo(seconds: Double) {
        val instance = mpv ?: return
        if (!initialized) return
        try {
            val clamped = seconds.coerceAtLeast(0.0)
            instance.command("seek", clamped.toString(), "absolute")
            _state.update { it.copy(positionSec = clamped) }
        } catch (_: Throwable) {
        }
    }

    fun seekRelative(deltaSec: Double) {
        val instance = mpv ?: return
        if (!initialized) return
        try {
            instance.command("seek", deltaSec.toString(), "relative")
        } catch (_: Throwable) {
        }
    }

    fun applySpatialAudio(config: SpatialAudioConfig): String {
        lastAudioConfig = config
        val built = audioEngine.buildFilterGraph(config)
        val instance = mpv ?: return built.backendLabel
        if (!initialized) return built.backendLabel

        return try {
            instance.setPropertyString("af", built.mpvAfValue)
            // Verify libmpv accepted the filter chain; fall back cleanly if sofalizer isn't compiled in
            val active = instance.getPropertyString("af") ?: ""
            if (config.enabled && active.isBlank()) {
                val matrixBuilt = audioEngine.buildFilterGraph(config, useSofalizer = false)
                instance.setPropertyString("af", matrixBuilt.mpvAfValue)
                if ((instance.getPropertyString("af") ?: "").isBlank()) {
                    instance.setPropertyString("af", audioEngine.buildUltraSafeFallback(config))
                    "Safe EQ + Limiter Fallback"
                } else {
                    matrixBuilt.backendLabel
                }
            } else {
                built.backendLabel
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Spatial audio filter fallback triggered: ${t.message}")
            try {
                instance.setPropertyString("af", audioEngine.buildUltraSafeFallback(config))
            } catch (_: Throwable) {
            }
            "Safe EQ + Limiter Fallback"
        }
    }

    fun applyVideoPreset(preset: VideoEnhancementPreset) {
        lastVideoConfig = lastVideoConfig.copy(preset = preset)
        val instance = mpv ?: return
        if (!initialized) return
        try {
            videoEngine.buildRuntimePresetProperties(preset).forEach { (key, value) ->
                instance.setPropertyString(key, value)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Failed applying video preset: ${t.message}")
        }
    }

    fun applyAspectMode(mode: AspectMode) {
        lastVideoConfig = lastVideoConfig.copy(aspectMode = mode)
        val instance = mpv ?: return
        if (!initialized) return
        try {
            instance.setPropertyString("panscan", mode.panscan.toString())
            instance.setPropertyString("video-aspect-override", mode.aspectOverride)
        } catch (_: Throwable) {
        }
    }

    fun applySubtitles(scale: Float, marginY: Int, delaySec: Float) {
        lastVideoConfig = lastVideoConfig.copy(
            subScale = scale,
            subMarginY = marginY,
            subDelaySec = delaySec,
        )
        val instance = mpv ?: return
        if (!initialized) return
        try {
            instance.setPropertyString("sub-scale", scale.toString())
            instance.setPropertyString("sub-margin-y", marginY.toString())
            instance.setPropertyString("sub-delay", delaySec.toString())
        } catch (_: Throwable) {
        }
    }

    fun applyAudioDelay(delaySec: Float) {
        lastVideoConfig = lastVideoConfig.copy(audioDelaySec = delaySec)
        val instance = mpv ?: return
        if (!initialized) return
        try {
            instance.setPropertyString("audio-delay", delaySec.toString())
        } catch (_: Throwable) {
        }
    }

    fun applySpeed(speed: Float) {
        lastVideoConfig = lastVideoConfig.copy(playbackSpeed = speed)
        val instance = mpv ?: return
        if (!initialized) return
        try {
            instance.setPropertyDouble("speed", speed.toDouble())
        } catch (_: Throwable) {
        }
    }

    fun selectAudioTrack(id: Int) {
        val instance = mpv ?: return
        if (!initialized) return
        try {
            instance.setPropertyInt("aid", id)
            refreshTracks()
        } catch (_: Throwable) {
        }
    }

    fun selectSubtitleTrack(id: Int?) {
        val instance = mpv ?: return
        if (!initialized) return
        try {
            if (id == null) {
                instance.setPropertyString("sid", "no")
            } else {
                instance.setPropertyInt("sid", id)
            }
            refreshTracks()
        } catch (_: Throwable) {
        }
    }

    fun setPlayerVolumeBoost(percent: Int) {
        val instance = mpv ?: return
        if (!initialized) return
        try {
            instance.setPropertyInt("volume", percent.coerceIn(0, 200))
        } catch (_: Throwable) {
        }
    }

    fun refreshTracks() {
        val instance = mpv ?: return
        if (!initialized) return
        try {
            val count = instance.getPropertyInt("track-list/count") ?: 0
            val audio = mutableListOf<TrackItem>()
            val subs = mutableListOf<TrackItem>()
            for (i in 0 until count) {
                val type = instance.getPropertyString("track-list/$i/type") ?: continue
                val id = instance.getPropertyInt("track-list/$i/id") ?: continue
                val title = instance.getPropertyString("track-list/$i/title") ?: ""
                val lang = instance.getPropertyString("track-list/$i/lang") ?: "und"
                val codec = instance.getPropertyString("track-list/$i/codec") ?: ""
                val selected = instance.getPropertyBoolean("track-list/$i/selected") ?: false
                val item = TrackItem(id, type, title, lang, codec, selected)
                when (type) {
                    "audio" -> audio.add(item)
                    "sub" -> subs.add(item)
                }
            }
            _state.update { it.copy(audioTracks = audio, subtitleTracks = subs) }
        } catch (_: Throwable) {
        }
    }

    fun stopPlayback() {
        val instance = mpv ?: return
        if (!initialized) return
        try {
            instance.command("stop")
        } catch (_: Throwable) {
        }
    }

    fun destroy() {
        val instance = mpv ?: return
        if (!initialized) return
        try {
            instance.removeObserver(this)
            instance.destroy()
        } catch (_: Throwable) {
        } finally {
            initialized = false
            mpv = null
        }
    }

    // --- MPV.EventObserver ---

    override fun eventProperty(property: String) {
        // Ignored null update
    }

    override fun eventProperty(property: String, value: Long) {
        when (property) {
            "cache-buffering-state" -> _state.update { it.copy(bufferPercent = value.toInt()) }
            "video-params/w", "video-params/h", "video-bitrate", "audio-params/channel-count",
            "audio-params/samplerate",
            -> refreshSpecs()
        }
    }

    override fun eventProperty(property: String, value: Boolean) {
        when (property) {
            "pause" -> _state.update { it.copy(isPaused = value) }
            "paused-for-cache" -> _state.update { it.copy(isBuffering = value) }
            "eof-reached" -> if (value) _state.update { it.copy(isEnded = true, isPaused = true) }
        }
    }

    override fun eventProperty(property: String, value: String) {
        when (property) {
            "video-params/primaries", "video-params/gamma", "video-codec",
            "hwdec-current", "audio-codec-name", "audio-params/hr-channels", "media-title",
            -> refreshSpecs()
        }
    }

    override fun eventProperty(property: String, value: Double) {
        when (property) {
            "time-pos" -> _state.update { it.copy(positionSec = value.coerceAtLeast(0.0)) }
            "duration" -> _state.update { it.copy(durationSec = value.coerceAtLeast(0.0)) }
            "estimated-vf-fps" -> refreshSpecs()
        }
    }

    override fun eventProperty(property: String, value: MPVNode) {
        // Node updates not required for core playback telemetry
    }

    override fun event(eventId: Int, data: MPVNode) {
        when (eventId) {
            MPV_EVENT_FILE_LOADED -> {
                _state.update { it.copy(isBuffering = false, isEnded = false) }
                if (pendingResumeSec > 3.0) {
                    seekTo(pendingResumeSec)
                    pendingResumeSec = 0.0
                }
                refreshTracks()
                refreshSpecs()
            }
            MPV_EVENT_PLAYBACK_RESTART -> {
                _state.update { it.copy(isBuffering = false) }
                refreshSpecs()
            }
            MPV_EVENT_END_FILE -> {
                _state.update { it.copy(isBuffering = false) }
            }
        }
    }

    private fun refreshSpecs() {
        val instance = mpv ?: return
        if (!initialized) return
        try {
            val w = instance.getPropertyInt("video-params/w") ?: 0
            val h = instance.getPropertyInt("video-params/h") ?: 0
            val primaries = instance.getPropertyString("video-params/primaries") ?: ""
            val gamma = instance.getPropertyString("video-params/gamma") ?: ""
            val vCodec = instance.getPropertyString("video-codec") ?: ""
            val hwdec = instance.getPropertyString("hwdec-current") ?: ""
            val fps = instance.getPropertyDouble("estimated-vf-fps") ?: 0.0
            val bitrate = (instance.getPropertyInt("video-bitrate") ?: 0) / 1000
            val aCodec = instance.getPropertyString("audio-codec-name") ?: ""
            val channels = instance.getPropertyInt("audio-params/channel-count") ?: 0
            val hrChannels = instance.getPropertyString("audio-params/hr-channels") ?: ""
            val sampleRate = instance.getPropertyInt("audio-params/samplerate") ?: 0

            val specs = buildStreamSpecs(
                width = w,
                height = h,
                videoCodec = vCodec,
                primaries = primaries,
                transfer = gamma,
                fps = fps,
                videoBitrateKbps = bitrate,
                audioCodec = aCodec,
                audioChannels = channels,
                audioHrChannels = hrChannels,
                audioSampleRateHz = sampleRate,
                hwDecoder = hwdec,
                filenameHint = currentFilenameHint,
            )
            _state.update { it.copy(streamSpecs = specs) }
        } catch (_: Throwable) {
        }
    }

    private fun buildStreamSpecs(
        width: Int = 0,
        height: Int = 0,
        videoCodec: String = "",
        primaries: String = "",
        transfer: String = "",
        fps: Double = 0.0,
        videoBitrateKbps: Int = 0,
        audioCodec: String = "",
        audioChannels: Int = 0,
        audioHrChannels: String = "",
        audioSampleRateHz: Int = 0,
        hwDecoder: String = "",
        filenameHint: String = "",
    ): StreamSpecs {
        val parsed = TitleParser.parse(filenameHint)
        val hints = parsed.hints

        val hdrFormat = when {
            hints.isDolbyVision || primaries.contains("dovi", true) || transfer.contains("dovi", true) -> HdrFormat.DOLBY_VISION
            hints.isHdr10Plus -> HdrFormat.HDR10_PLUS
            transfer.contains("pq", true) || transfer.contains("st2084", true) || primaries.contains("bt.2020", true) -> HdrFormat.HDR10
            transfer.contains("hlg", true) -> HdrFormat.HLG
            hints.isHdr10 -> HdrFormat.HDR10
            else -> HdrFormat.SDR
        }

        val isAtmos = hints.isAtmos || audioCodec.contains("atmos", true) || audioHrChannels.contains("atmos", true)
        val isTrueHd = hints.isTrueHd || audioCodec.contains("truehd", true)
        val isDdp = hints.isDdp || audioCodec.contains("eac3", true) || audioCodec.contains("ec-3", true)
        val isDtsX = hints.isDtsX || (audioCodec.contains("dts", true) && hints.isDtsX)

        return StreamSpecs(
            width = width,
            height = height,
            videoCodec = videoCodec,
            primaries = primaries,
            transfer = transfer,
            hdrFormat = hdrFormat,
            fps = fps,
            videoBitrateKbps = videoBitrateKbps,
            audioCodec = audioCodec,
            audioChannels = audioChannels,
            audioHrChannels = audioHrChannels,
            audioSampleRateHz = audioSampleRateHz,
            isAtmos = isAtmos,
            isTrueHd = isTrueHd,
            isDdp = isDdp,
            isDtsX = isDtsX,
            hwDecoder = hwDecoder,
            filenameHint = filenameHint,
        )
    }
}
