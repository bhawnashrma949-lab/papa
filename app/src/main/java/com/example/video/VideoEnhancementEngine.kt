package com.example.video

import android.content.Context
import android.util.Log
import java.io.File

/**
 * Stages bundled libplacebo GLSL shaders into internal storage and produces
 * live libmpv property maps for HDR10/HDR10+/Dolby Vision & SDR-to-DV pipelines.
 */
class VideoEnhancementEngine(private val context: Context) {

    private val shaderDir: File = File(context.filesDir, "shaders")
    private val stagedPaths = mutableMapOf<String, String>()

    companion object {
        private const val TAG = "VideoEnhancementEngine"
        private val SHADER_ASSETS = listOf(
            "dv_specular_boost.glsl",
            "oled_black_floor.glsl",
            "super_crisp_detail.glsl",
            "hdr_vivid_gamut.glsl",
            "night_eye_comfort.glsl",
        )
    }

    fun stageShaders(): Int {
        if (!shaderDir.exists()) shaderDir.mkdirs()
        var count = 0
        SHADER_ASSETS.forEach { fileName ->
            val target = File(shaderDir, fileName)
            try {
                context.assets.open("shaders/$fileName").use { input ->
                    target.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (target.exists() && target.length() > 0) {
                    stagedPaths[fileName] = target.absolutePath
                    count++
                }
            } catch (e: Exception) {
                Log.w(TAG, "Unable to stage shader $fileName: ${e.message}")
            }
        }
        Log.i(TAG, "Staged $count/${SHADER_ASSETS.size} GLSL shaders into ${shaderDir.absolutePath}")
        return count
    }

    fun stagedShaderCount(): Int = stagedPaths.size

    fun buildGlslShaderList(preset: VideoEnhancementPreset): String {
        return preset.shaders
            .mapNotNull { stagedPaths[it] }
            .joinToString(":")
    }

    fun buildInitOptions(config: VideoDecoderConfig): Map<String, String> = linkedMapOf(
        "vo" to if (config.useGpuNext) "gpu-next" else "gpu",
        "gpu-api" to if (config.useVulkan) "vulkan" else "opengl",
        "hwdec" to config.hwdecMode,
        "hwdec-codecs" to "all",
        "profile" to "high-quality",
        "target-colorspace-hint" to "yes",
        "hdr-compute-peak" to "yes",
        "tone-mapping-mode" to "auto",
        "deband" to if (config.preset.deband) "yes" else "no",
        "deband-iterations" to "2",
        "deband-threshold" to "40",
        "deband-range" to "16",
        "demuxer-max-bytes" to "268435456",
        "demuxer-max-back-bytes" to "134217728",
        "audio-channels" to "auto-safe",
        "volume-max" to "200",
        "sub-scale" to config.subScale.toString(),
        "sub-margin-y" to config.subMarginY.toString(),
        "sub-margin-x" to "32",
        "sub-shadow-offset" to "2",
        "sub-border-size" to "2.0",
        "sub-font-size" to "42",
        "sub-color" to "#F5F7FA",
        "sub-border-color" to "#CC050609",
        "sub-shadow-color" to "#B0000000",
        "sub-auto" to "fuzzy",
        "sub-fix-timing" to "yes",
        "keep-open" to "yes",
    )

    fun buildRuntimePresetProperties(preset: VideoEnhancementPreset): Map<String, String> {
        val shaderList = buildGlslShaderList(preset)
        return linkedMapOf(
            "tone-mapping" to preset.toneMapping,
            "inverse-tone-mapping" to if (preset.inverseToneMapping) "yes" else "no",
            "target-peak" to preset.targetPeakNits.toString(),
            "target-prim" to preset.targetPrim,
            "target-trc" to preset.targetTrc,
            "gamut-mapping-mode" to preset.gamutMapping,
            "glsl-shaders" to shaderList,
            "brightness" to preset.brightness.toString(),
            "contrast" to preset.contrast.toString(),
            "saturation" to preset.saturation.toString(),
            "gamma" to preset.gamma.toString(),
            "sharpen" to preset.sharpen.toString(),
            "deband" to if (preset.deband) "yes" else "no",
        )
    }

    fun buildPipelineSummary(config: VideoDecoderConfig): String {
        val vo = if (config.useGpuNext) "gpu-next (libplacebo)" else "gpu"
        val api = if (config.useVulkan) "Vulkan" else "OpenGL ES"
        val tm = config.preset.toneMapping.uppercase()
        val itm = if (config.preset.inverseToneMapping) " + Inverse-TM" else ""
        return "$vo · $api · $tm$itm · ${config.preset.shaders.size} GLSL"
    }
}
