package com.example.player

import android.content.Context
import com.example.R
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight local persistence for recent playback history, resume timestamps,
 * and saved audiophile/HDR preset choices.
 */
class LibraryRepository(context: Context) {

    private val prefs = context.getSharedPreferences("extreme_player_store", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_RECENTS = "recent_media_json"
        private const val KEY_AUDIO_PRESET = "audio_preset_id"
        private const val KEY_SPEAKER_LAYOUT = "speaker_layout_code"
        private const val KEY_VIDEO_PRESET = "video_preset_id"
        private const val KEY_ASPECT_MODE = "aspect_mode_code"
        private const val KEY_SUB_SCALE = "sub_scale"
        private const val KEY_USE_VULKAN = "use_vulkan"
        private const val KEY_USE_GPU_NEXT = "use_gpu_next"
        private const val KEY_SPATIAL_ENABLED = "spatial_enabled"
        private const val MAX_RECENTS = 20

        /**
         * Curated open-source Blender Foundation / public test cinema streams so
         * users can instantly benchmark spatial audio and HDR tone mapping.
         */
        val SHOWCASE_STREAMS: List<MediaEntry> = listOf(
            MediaEntry(
                id = "showcase_tears_of_steel",
                title = "Tears of Steel",
                uri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                subtitleHint = "Blender Open Movie · Sci-Fi Action Reference",
                durationSec = 734.0,
                isDemo = true,
                localArtRes = R.drawable.img_hero_backdrop,
                specHints = listOf("4K UHD", "SDR→DV", "5.1 Upmix"),
            ),
            MediaEntry(
                id = "showcase_sintel",
                title = "Sintel",
                uri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                subtitleHint = "Blender Open Movie · Dark Shadow & Surround Test",
                durationSec = 888.0,
                isDemo = true,
                localArtRes = R.drawable.img_demo_atmos,
                specHints = listOf("HDR10+", "Atmos 3D", "OLED Black"),
            ),
            MediaEntry(
                id = "showcase_big_buck_bunny",
                title = "Big Buck Bunny",
                uri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                subtitleHint = "Blender Open Movie · CGI Color & Detail Test",
                durationSec = 596.0,
                isDemo = true,
                localArtRes = R.drawable.img_demo_hdr,
                specHints = listOf("Anime HDR", "4K Crisp", "OAR V1"),
            ),
        )
    }

    fun getRecents(): List<MediaEntry> {
        val raw = prefs.getString(KEY_RECENTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        MediaEntry(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            uri = obj.getString("uri"),
                            subtitleHint = obj.optString("subtitleHint", ""),
                            lastPositionSec = obj.optDouble("lastPositionSec", 0.0),
                            durationSec = obj.optDouble("durationSec", 0.0),
                            lastPlayedMs = obj.optLong("lastPlayedMs", 0L),
                            isDemo = obj.optBoolean("isDemo", false),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun recordPlayback(entry: MediaEntry) {
        val current = getRecents().filterNot { it.uri == entry.uri }.toMutableList()
        current.add(0, entry.copy(lastPlayedMs = System.currentTimeMillis()))
        val trimmed = current.take(MAX_RECENTS)
        val arr = JSONArray()
        trimmed.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("uri", item.uri)
                    put("subtitleHint", item.subtitleHint)
                    put("lastPositionSec", item.lastPositionSec)
                    put("durationSec", item.durationSec)
                    put("lastPlayedMs", item.lastPlayedMs)
                    put("isDemo", item.isDemo)
                },
            )
        }
        prefs.edit().putString(KEY_RECENTS, arr.toString()).apply()
    }

    fun updateProgress(uri: String, positionSec: Double, durationSec: Double) {
        val current = getRecents().toMutableList()
        val idx = current.indexOfFirst { it.uri == uri }
        if (idx >= 0) {
            val old = current[idx]
            current[idx] = old.copy(
                lastPositionSec = positionSec.coerceAtLeast(0.0),
                durationSec = durationSec.coerceAtLeast(old.durationSec),
                lastPlayedMs = System.currentTimeMillis(),
            )
            val arr = JSONArray()
            current.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("uri", item.uri)
                        put("subtitleHint", item.subtitleHint)
                        put("lastPositionSec", item.lastPositionSec)
                        put("durationSec", item.durationSec)
                        put("lastPlayedMs", item.lastPlayedMs)
                        put("isDemo", item.isDemo)
                    },
                )
            }
            prefs.edit().putString(KEY_RECENTS, arr.toString()).apply()
        }
    }

    fun removeRecent(uri: String) {
        val filtered = getRecents().filterNot { it.uri == uri }
        val arr = JSONArray()
        filtered.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("uri", item.uri)
                    put("subtitleHint", item.subtitleHint)
                    put("lastPositionSec", item.lastPositionSec)
                    put("durationSec", item.durationSec)
                    put("lastPlayedMs", item.lastPlayedMs)
                    put("isDemo", item.isDemo)
                },
            )
        }
        prefs.edit().putString(KEY_RECENTS, arr.toString()).apply()
    }

    fun getSavedAudioPresetId(): String? = prefs.getString(KEY_AUDIO_PRESET, null)
    fun saveAudioPresetId(id: String) = prefs.edit().putString(KEY_AUDIO_PRESET, id).apply()

    fun getSavedSpeakerLayoutCode(): String? = prefs.getString(KEY_SPEAKER_LAYOUT, null)
    fun saveSpeakerLayoutCode(code: String) = prefs.edit().putString(KEY_SPEAKER_LAYOUT, code).apply()

    fun getSavedVideoPresetId(): String? = prefs.getString(KEY_VIDEO_PRESET, null)
    fun saveVideoPresetId(id: String) = prefs.edit().putString(KEY_VIDEO_PRESET, id).apply()

    fun getSavedAspectCode(): String? = prefs.getString(KEY_ASPECT_MODE, null)
    fun saveAspectCode(code: String) = prefs.edit().putString(KEY_ASPECT_MODE, code).apply()

    fun getSavedSubScale(): Float = prefs.getFloat(KEY_SUB_SCALE, 0.65f)
    fun saveSubScale(scale: Float) = prefs.edit().putFloat(KEY_SUB_SCALE, scale).apply()

    fun getUseVulkan(): Boolean = prefs.getBoolean(KEY_USE_VULKAN, true)
    fun saveUseVulkan(enabled: Boolean) = prefs.edit().putBoolean(KEY_USE_VULKAN, enabled).apply()

    fun getUseGpuNext(): Boolean = prefs.getBoolean(KEY_USE_GPU_NEXT, true)
    fun saveUseGpuNext(enabled: Boolean) = prefs.edit().putBoolean(KEY_USE_GPU_NEXT, enabled).apply()

    fun getSpatialEnabled(): Boolean = prefs.getBoolean(KEY_SPATIAL_ENABLED, true)
    fun saveSpatialEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SPATIAL_ENABLED, enabled).apply()
}
