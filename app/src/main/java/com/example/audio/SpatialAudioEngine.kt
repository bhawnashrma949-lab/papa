package com.example.audio

import android.content.Context
import android.util.Log
import java.io.File
import java.util.Locale

/**
 * Builds and manages real-time FFmpeg lavfi spatial audio DSP chains for libmpv.
 * Supports true HRTF convolution via `sofalizer` when `hrtf.sofa` is bundled in assets
 * and copied to internal storage, with a zero-crash binaural matrix (`pan` + `earwax`/
 * `stereowiden` + precision EQ + upward micro-detail compression) fallback.
 */
class SpatialAudioEngine(private val context: Context) {

    private var cachedSofaPath: String? = null
    private var sofaAvailable: Boolean = false

    companion object {
        private const val TAG = "SpatialAudioEngine"
        private const val SOFA_ASSET = "hrtf.sofa"
        private const val SOFA_MIN_BYTES = 10_000L
    }

    /**
     * Extracts bundled `assets/hrtf.sofa` into `filesDir/hrtf.sofa` so native libmysofa
     * can read it via filesystem path.
     */
    fun prepareSofaAsset(): Boolean {
        val target = File(context.filesDir, SOFA_ASSET)
        if (target.exists() && target.length() >= SOFA_MIN_BYTES) {
            cachedSofaPath = target.absolutePath
            sofaAvailable = true
            return true
        }
        return try {
            context.assets.open(SOFA_ASSET).use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            val valid = target.exists() && target.length() >= SOFA_MIN_BYTES
            if (valid) {
                cachedSofaPath = target.absolutePath
                sofaAvailable = true
                Log.i(TAG, "Staged hrtf.sofa (${target.length()} bytes) at ${target.absolutePath}")
            } else {
                target.delete()
                sofaAvailable = false
            }
            valid
        } catch (_: Exception) {
            sofaAvailable = false
            cachedSofaPath = null
            Log.i(TAG, "hrtf.sofa not bundled in assets; using FFmpeg binaural matrix fallback.")
            false
        }
    }

    fun isSofaReady(): Boolean = sofaAvailable && cachedSofaPath != null

    fun sofaFilePath(): String? = cachedSofaPath

    /**
     * Generates the complete mpv `af` filter string using `lavfi=[...]`.
     * Designed for:
     * - Zero artificial hall/bathroom reverb
     * - Unmistakable spatial separation between Stereo / 5.1 / 7.1 / 9.1 / 11.1 / 13.4.6 / 16.7.6
     * - Punchy <85Hz sub-bass that never muddies center-channel dialogue
     * - Micro-detail upward lift for whispers, rain, and directional foley
     */
    fun buildFilterGraph(
        config: SpatialAudioConfig,
        useSofalizer: Boolean = isSofaReady(),
    ): BuiltAudioGraph {
        if (!config.enabled) {
            return BuiltAudioGraph(
                mpvAfValue = "",
                backendLabel = "Bypass (Bit-Perfect)",
                usesSofalizer = false,
            )
        }

        val p = config.preset
        val layout = config.layout
        val totalSubDb = (p.subBassDb + config.subBassBoostDb).coerceIn(-4f, 12f)
        val totalMicro = (p.microDetailStrength + config.microDetailTrim).coerceIn(0f, 1f)
        val totalWiden = (layout.stereoWidening + p.widenExtra).coerceIn(0f, 0.72f)

        val stages = mutableListOf<String>()

        // 1. Virtual speaker layout remapping / real-time DDP 5.1 upmixing
        if (layout != VirtualSpeakerLayout.STEREO) {
            stages.add("aformat=sample_fmts=flt:sample_rates=48000")
            stages.add("pan=${layout.panMatrix}")
        }

        // 2. Spatial binaural localization engine (zero reverb!)
        val sofaPath = cachedSofaPath
        val actuallyUsesSofa = useSofalizer && sofaPath != null
        if (actuallyUsesSofa && layout != VirtualSpeakerLayout.STEREO) {
            val escaped = escapeFilterPath(sofaPath!!)
            stages.add(
                String.format(
                    Locale.US,
                    "sofalizer=sofa='%s':type=freq:gain=%.1f:radius=%.2f:elevation=%.1f:rotation=0:speakers=%s",
                    escaped,
                    p.sofaGainDb,
                    layout.radiusMeters,
                    p.elevationDeg,
                    layout.sofalizerSpeakers,
                ),
            )
        } else if (layout != VirtualSpeakerLayout.STEREO) {
            // Safe zero-crash binaural crossfeed + phase-coherent widening matrix
            // Notice zero echo/aecho/reverb so sound stays crystal crisp!
            stages.add("earwax")
            if (totalWiden > 0.04f) {
                val dry = (1.0f - totalWiden * 0.22f).coerceIn(0.65f, 1.0f)
                val cross = (0.32f + totalWiden * 0.45f).coerceIn(0.3f, 0.78f)
                stages.add(
                    String.format(
                        Locale.US,
                        "stereotools=mlev=%.2f:slev=%.2f:sbal=0:balance_out=0:softclip=1",
                        dry,
                        1.0f + totalWiden * 0.95f,
                    ),
                )
                stages.add(
                    String.format(
                        Locale.US,
                        "extrastereo=m=%.2f:c=1",
                        1.0f + cross * 0.85f,
                    ),
                )
            }
        }

        // 3. Punchy Atmos Sub-Bass (<85Hz) with surgical high-pass rumble guard & anti-mud dip
        stages.add("highpass=f=24:p=2")
        if (totalSubDb > 0.2f || totalSubDb < -0.2f) {
            stages.add(String.format(Locale.US, "equalizer=f=42:t=q:w=1.15:g=%.1f", totalSubDb * 0.92f))
            stages.add(String.format(Locale.US, "equalizer=f=68:t=q:w=1.35:g=%.1f", totalSubDb * 0.72f))
        }
        // Keep 180–280Hz boxiness trimmed so dialogue never gets muddy
        stages.add(String.format(Locale.US, "equalizer=f=220:t=q:w=1.6:g=%.1f", -1.4f + p.midBassDb * 0.25f))
        if (p.midBassDb != 0f) {
            stages.add(String.format(Locale.US, "equalizer=f=115:t=q:w=1.4:g=%.1f", p.midBassDb))
        }

        // 4. Center vocal clarity + high-frequency foley micro-detail air
        stages.add(String.format(Locale.US, "equalizer=f=2500:t=q:w=1.2:g=%.1f", p.vocalPresenceDb))
        stages.add(String.format(Locale.US, "treble=g=%.1f:f=7800:w=0.65", p.foleyAirDb))

        // 5. Micro-detail upward dynamic enhancement (whispers, rain, footsteps)
        if (totalMicro > 0.15f) {
            val peakDb = if (p.isNightMode) 0.25f else 0.15f + (1f - totalMicro) * 0.12f
            val frameMs = if (p.isNightMode) 180 else 280
            stages.add(
                String.format(
                    Locale.US,
                    "dynaudnorm=f=%d:g=%d:p=%.2f:m=%.1f:s=12",
                    frameMs,
                    if (p.isNightMode) 9 else 15,
                    (0.86f + peakDb * 0.2f).coerceAtMost(0.95f),
                    (2.0f + totalMicro * 6.0f).coerceAtMost(8.0f),
                ),
            )
        }

        // 6. Brickwall transparent limiter prevents clipping during intense LFE/action spikes
        stages.add("alimiter=limit=0.95:attack=4:release=45:level=disabled")

        val graph = "lavfi=[${stages.joinToString(",")}]"
        val label = if (actuallyUsesSofa) {
            "SOFA HRTF · ${layout.code}"
        } else {
            "Binaural Matrix · ${layout.code}"
        }
        return BuiltAudioGraph(
            mpvAfValue = graph,
            backendLabel = label,
            usesSofalizer = actuallyUsesSofa,
        )
    }

    /**
     * Generates a safe minimal fallback filter string guaranteed to work on every FFmpeg build.
     */
    fun buildUltraSafeFallback(config: SpatialAudioConfig): String {
        if (!config.enabled) return ""
        val p = config.preset
        val sub = (p.subBassDb + config.subBassBoostDb).coerceIn(-3f, 10f)
        val stages = listOf(
            String.format(Locale.US, "equalizer=f=50:t=q:w=1.2:g=%.1f", sub),
            String.format(Locale.US, "equalizer=f=240:t=q:w=1.5:g=-1.2"),
            String.format(Locale.US, "equalizer=f=2500:t=q:w=1.2:g=%.1f", p.vocalPresenceDb),
            String.format(Locale.US, "treble=g=%.1f:f=8000", p.foleyAirDb),
            "alimiter=limit=0.95",
        )
        return "lavfi=[${stages.joinToString(",")}]"
    }

    private fun escapeFilterPath(path: String): String {
        return path
            .replace("\\", "\\\\")
            .replace(":", "\\:")
            .replace("'", "\\'")
    }
}

data class BuiltAudioGraph(
    val mpvAfValue: String,
    val backendLabel: String,
    val usesSofalizer: Boolean,
)
