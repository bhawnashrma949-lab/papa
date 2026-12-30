package com.example.player

import androidx.compose.runtime.Immutable

enum class HdrFormat(val label: String) {
    DOLBY_VISION("Dolby Vision"),
    HDR10_PLUS("HDR10+"),
    HDR10("HDR10"),
    HLG("HLG"),
    SDR("SDR"),
}

@Immutable
data class StreamSpecs(
    val width: Int = 0,
    val height: Int = 0,
    val videoCodec: String = "",
    val primaries: String = "",
    val transfer: String = "",
    val hdrFormat: HdrFormat = HdrFormat.SDR,
    val fps: Double = 0.0,
    val videoBitrateKbps: Int = 0,
    val audioCodec: String = "",
    val audioChannels: Int = 0,
    val audioHrChannels: String = "",
    val audioSampleRateHz: Int = 0,
    val isAtmos: Boolean = false,
    val isTrueHd: Boolean = false,
    val isDdp: Boolean = false,
    val isDtsX: Boolean = false,
    val hwDecoder: String = "",
    val filenameHint: String = "",
) {
    val is4k: Boolean get() = width >= 3800 || height >= 1900 || filenameHint.contains("2160p", true) || filenameHint.contains("4K", true)
    val is1080p: Boolean get() = !is4k && (width >= 1800 || height >= 950 || filenameHint.contains("1080p", true))
    val resolutionLabel: String
        get() = when {
            is4k -> "4K UHD"
            is1080p -> "1080p HD"
            width > 0 && height > 0 -> "${width}×${height}"
            else -> "AUTO"
        }

    val audioBadgeLabel: String
        get() = when {
            isAtmos -> "Dolby Atmos"
            isTrueHd -> "TrueHD"
            isDtsX -> "DTS:X"
            isDdp -> "DDP 5.1"
            audioChannels >= 8 -> "7.1 Surround"
            audioChannels >= 6 -> "5.1 Surround"
            audioCodec.isNotBlank() -> audioCodec.uppercase()
            else -> "Spatial PCM"
        }
}

@Immutable
data class TrackItem(
    val id: Int,
    val type: String, // "audio", "sub", "video"
    val title: String,
    val lang: String,
    val codec: String,
    val selected: Boolean,
)

@Immutable
data class MovieArtwork(
    val displayTitle: String,
    val year: Int? = null,
    val overview: String = "",
    val clearLogoUrl: String? = null,
    val backdropUrl: String? = null,
    val source: String = "Offline Cinema Title",
)

@Immutable
data class MediaEntry(
    val id: String,
    val title: String,
    val uri: String,
    val subtitleHint: String = "",
    val lastPositionSec: Double = 0.0,
    val durationSec: Double = 0.0,
    val lastPlayedMs: Long = 0L,
    val isDemo: Boolean = false,
    val localArtRes: Int? = null,
    val specHints: List<String> = emptyList(),
)
