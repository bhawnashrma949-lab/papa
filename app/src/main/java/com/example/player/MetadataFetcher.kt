package com.example.player

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Fetches dynamic transparent movie logos (`clearlogo`) and backdrop banners from
 * TMDB and Fanart.tv when optional API keys are provided via BuildConfig/Secrets.
 * Falls back gracefully to an ultra-clean stylized cinema title when offline or unconfigured.
 */
class MetadataFetcher {

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val cache = ConcurrentHashMap<String, MovieArtwork>()

    companion object {
        private const val TAG = "MetadataFetcher"
        private const val TMDB_BASE = "https://api.themoviedb.org/3"
        private const val TMDB_IMG_ORIGINAL = "https://image.tmdb.org/t/p/original"
        private const val TMDB_IMG_W1280 = "https://image.tmdb.org/t/p/w1280"
        private const val FANART_BASE = "https://webservice.fanart.tv/v3/movies"
    }

    suspend fun fetchArtwork(rawSource: String, explicitTitle: String? = null): MovieArtwork =
        withContext(Dispatchers.IO) {
            val parsed = TitleParser.parse(rawSource, explicitTitle)
            val cacheKey = "${parsed.cleanTitle.lowercase()}_${parsed.year ?: 0}"
            cache[cacheKey]?.let { return@withContext it }

            val fallback = MovieArtwork(
                displayTitle = parsed.cleanTitle,
                year = parsed.year,
                overview = "",
                clearLogoUrl = null,
                backdropUrl = null,
                source = "Cinema Title",
            )

            val tmdbKey = BuildConfig.TMDB_API_KEY.trim()
            val fanartKey = BuildConfig.FANART_API_KEY.trim()
            if (tmdbKey.isEmpty()) {
                cache[cacheKey] = fallback
                return@withContext fallback
            }

            try {
                val encodedQuery = URLEncoder.encode(parsed.cleanTitle, "UTF-8")
                val yearParam = if (parsed.year != null) "&year=${parsed.year}" else ""
                val searchUrl = "$TMDB_BASE/search/movie?api_key=$tmdbKey&query=$encodedQuery$yearParam&include_adult=false"
                val searchJson = getJson(searchUrl)
                val results = searchJson?.optJSONArray("results")
                if (results == null || results.length() == 0) {
                    cache[cacheKey] = fallback
                    return@withContext fallback
                }

                val first = results.getJSONObject(0)
                val movieId = first.optInt("id", -1)
                val title = first.optString("title", parsed.cleanTitle)
                val overview = first.optString("overview", "")
                val releaseDate = first.optString("release_date", "")
                val year = releaseDate.take(4).toIntOrNull() ?: parsed.year
                val backdropPath = first.optString("backdrop_path", "").takeIf { it.isNotBlank() && it != "null" }
                val backdropUrl = backdropPath?.let { "$TMDB_IMG_W1280$it" }

                var clearLogoUrl: String? = null
                var sourceLabel = "TMDB"

                // Prefer Fanart.tv hdmovielogo if key supplied
                if (movieId > 0 && fanartKey.isNotEmpty()) {
                    val fanartJson = getJson("$FANART_BASE/$movieId?api_key=$fanartKey")
                    val logos = fanartJson?.optJSONArray("hdmovielogo")
                        ?: fanartJson?.optJSONArray("movielogo")
                    if (logos != null && logos.length() > 0) {
                        clearLogoUrl = logos.getJSONObject(0).optString("url", "").takeIf { it.isNotBlank() }
                        if (clearLogoUrl != null) sourceLabel = "Fanart.tv + TMDB"
                    }
                }

                // Otherwise use TMDB images logos endpoint
                if (movieId > 0 && clearLogoUrl == null) {
                    val imgJson = getJson("$TMDB_BASE/movie/$movieId/images?api_key=$tmdbKey&include_image_language=en,null")
                    val logos = imgJson?.optJSONArray("logos")
                    if (logos != null && logos.length() > 0) {
                        val filePath = logos.getJSONObject(0).optString("file_path", "").takeIf { it.isNotBlank() }
                        if (filePath != null) clearLogoUrl = "$TMDB_IMG_ORIGINAL$filePath"
                    }
                }

                val artwork = MovieArtwork(
                    displayTitle = title,
                    year = year,
                    overview = overview,
                    clearLogoUrl = clearLogoUrl,
                    backdropUrl = backdropUrl,
                    source = sourceLabel,
                )
                cache[cacheKey] = artwork
                artwork
            } catch (e: Exception) {
                Log.w(TAG, "Artwork lookup skipped: ${e.message}")
                cache[cacheKey] = fallback
                fallback
            }
        }

    private fun getJson(url: String): JSONObject? {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            return JSONObject(body)
        }
    }
}
