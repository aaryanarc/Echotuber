package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Real YouTube Data API v3 client powered by BuildConfig.YOUTUBE_API_KEY
 * injected from AI Studio Secrets via the Secrets Gradle Plugin.
 */
class YouTubeApiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    val apiKey: String
        get() = try {
            BuildConfig.YOUTUBE_API_KEY.trim()
        } catch (_: Exception) {
            ""
        }

    val isConfigured: Boolean
        get() = apiKey.isNotEmpty() && apiKey != "MY_YOUTUBE_API_KEY"

    suspend fun fetchTrendingVideos(maxResults: Int = 14): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext Result.failure(IllegalStateException("YOUTUBE_API_KEY not configured"))
            }
            val region = java.util.Locale.getDefault().country
                .takeIf { it.length == 2 && it.all(Char::isLetter) }
                ?.uppercase()
                ?: "US"
            val url = "https://www.googleapis.com/youtube/v3/videos" +
                "?part=snippet,contentDetails,statistics,status&chart=mostPopular&regionCode=$region" +
                "&maxResults=$maxResults&key=${encode(apiKey)}"
            val primary = executeVideosRequest(url, isShort = false)
            if (primary.isSuccess && !primary.getOrNull().isNullOrEmpty()) {
                return@withContext primary
            }
            if (region != "US") {
                val fallbackUrl = "https://www.googleapis.com/youtube/v3/videos" +
                    "?part=snippet,contentDetails,statistics,status&chart=mostPopular&regionCode=US" +
                    "&maxResults=$maxResults&key=${encode(apiKey)}"
                return@withContext executeVideosRequest(fallbackUrl, isShort = false)
            }
            primary
        }

    suspend fun searchVideos(query: String, shortsOnly: Boolean = false, maxResults: Int = 12): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext Result.failure(IllegalStateException("YOUTUBE_API_KEY not configured"))
            }
            val durationParam = if (shortsOnly) "&videoDuration=short" else ""
            val url = "https://www.googleapis.com/youtube/v3/search" +
                "?part=snippet&type=video&videoEmbeddable=true&safeSearch=moderate&maxResults=$maxResults" +
                "$durationParam&q=${encode(query)}&key=${encode(apiKey)}"
            try {
                val request = Request.Builder().url(url).build()
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException(parseApiError(response.code, body))
                    }
                    val root = JSONObject(body)
                    val items = root.optJSONArray("items") ?: return@withContext Result.success(emptyList())
                    val ids = buildList {
                        for (i in 0 until items.length()) {
                            val id = items.optJSONObject(i)?.optJSONObject("id")?.optString("videoId").orEmpty()
                            if (id.isNotBlank()) add(id)
                        }
                    }
                    if (ids.isEmpty()) return@withContext Result.success(emptyList())
                    val detailsUrl = "https://www.googleapis.com/youtube/v3/videos" +
                        "?part=snippet,contentDetails,statistics,status&id=${encode(ids.joinToString(","))}" +
                        "&key=${encode(apiKey)}"
                    executeVideosRequest(detailsUrl, isShort = shortsOnly)
                }
            } catch (e: Exception) {
                Log.w("YouTubeApiClient", "Search failed: ${sanitize(e.message)}", e)
                Result.failure(e)
            }
        }

    suspend fun fetchShorts(maxResults: Int = 10): Result<List<VideoItem>> =
        searchVideos(query = "#shorts cinematic 4k", shortsOnly = true, maxResults = maxResults)

    private fun executeVideosRequest(url: String, isShort: Boolean): Result<List<VideoItem>> {
        return try {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(parseApiError(response.code, body))
                }
                val root = JSONObject(body)
                val items = root.optJSONArray("items") ?: return Result.success(emptyList())
                val parsed = mutableListOf<VideoItem>()
                for (i in 0 until items.length()) {
                    val obj = items.optJSONObject(i) ?: continue
                    val videoId = obj.optString("id")
                    val snippet = obj.optJSONObject("snippet") ?: continue
                    val content = obj.optJSONObject("contentDetails")
                    val stats = obj.optJSONObject("statistics")
                    val status = obj.optJSONObject("status")
                    if (status != null && !status.optBoolean("embeddable", true)) {
                        continue
                    }

                    val title = snippet.optString("title", "Untitled video")
                    val description = snippet.optString("description", "")
                    val channelId = snippet.optString("channelId", "yt_channel")
                    val channelTitle = snippet.optString("channelTitle", "YouTube Creator")
                    val publishedAt = snippet.optString("publishedAt", "").take(10)
                    val thumbs = snippet.optJSONObject("thumbnails")
                    val thumbUrl = thumbs?.optJSONObject("maxres")?.optString("url")
                        ?: thumbs?.optJSONObject("high")?.optString("url")
                        ?: thumbs?.optJSONObject("medium")?.optString("url")
                        ?: thumbs?.optJSONObject("default")?.optString("url")

                    val isoDuration = content?.optString("duration", "") ?: ""
                    val durationLabel = formatIsoDuration(isoDuration).ifBlank { if (isShort) "0:45" else "04:00" }
                    val viewCount = stats?.optLong("viewCount", 0L) ?: 0L
                    val likeCount = stats?.optInt("likeCount", 0) ?: 0
                    val fallbackRes = when (i % 4) {
                        0 -> R.drawable.img_thumb_aurora_1798090877627
                        1 -> R.drawable.img_thumb_tokyo_1798090876161
                        2 -> R.drawable.img_thumb_synth_1798090878104
                        else -> R.drawable.img_thumb_reef_1798090876710
                    }

                    parsed += VideoItem(
                        id = "yt_$videoId",
                        title = title,
                        description = description,
                        channelId = channelId,
                        channelName = channelTitle,
                        channelHandle = "@${channelTitle.lowercase().replace(Regex("[^a-z0-9]"), "").take(20)}",
                        category = if (isShort) "Shorts" else "YouTube",
                        durationLabel = durationLabel,
                        viewsLabel = formatViews(viewCount),
                        likesCount = likeCount,
                        uploadedAgo = publishedAt.ifBlank { "Recent" },
                        thumbnailRes = fallbackRes,
                        streamUrl = "https://www.youtube.com/watch?v=$videoId",
                        fileSizeMbLabel = "Stream",
                        liveStream = snippet.optString("liveBroadcastContent") == "live",
                        isShort = isShort,
                        thumbnailUrl = thumbUrl,
                        youtubeVideoId = videoId
                    )
                }
                Result.success(parsed)
            }
        } catch (e: Exception) {
            Log.w("YouTubeApiClient", "YouTube API request failed: ${sanitize(e.message)}", e)
            Result.failure(e)
        }
    }

    private fun parseApiError(httpCode: Int, body: String): String {
        val apiMsg = try {
            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
        } catch (_: Exception) {
            ""
        }
        return if (apiMsg.isNotBlank()) {
            "HTTP $httpCode: ${sanitize(apiMsg)}"
        } else {
            "YouTube API HTTP $httpCode"
        }
    }

    private fun sanitize(message: String?): String {
        val raw = message.orEmpty()
        return if (apiKey.isNotEmpty()) raw.replace(apiKey, "<key>") else raw
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun formatViews(views: Long): String = when {
        views >= 1_000_000L -> String.format("%.1fM views", views / 1_000_000.0)
        views >= 1_000L -> String.format("%.1fK views", views / 1_000.0)
        views > 0L -> "$views views"
        else -> "New"
    }

    private fun formatIsoDuration(iso: String): String {
        if (!iso.startsWith("PT")) return ""
        val hours = Regex("(\\d+)H").find(iso)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val mins = Regex("(\\d+)M").find(iso)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val secs = Regex("(\\d+)S").find(iso)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format("%02d:%02d", mins, secs)
        }
    }
}
