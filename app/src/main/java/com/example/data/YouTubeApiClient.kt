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

data class YouTubeVideoPage(
    val videos: List<VideoItem>,
    val nextPageToken: String? = null
)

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
        fetchTrendingPage(pageToken = null, maxResults = maxResults).map { it.videos }

    suspend fun fetchTrendingPage(pageToken: String? = null, maxResults: Int = 14): Result<YouTubeVideoPage> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext Result.failure(IllegalStateException("YOUTUBE_API_KEY not configured"))
            }
            val region = java.util.Locale.getDefault().country
                .takeIf { it.length == 2 && it.all(Char::isLetter) }
                ?.uppercase()
                ?: "US"
            val tokenParam = if (!pageToken.isNullOrBlank()) "&pageToken=${encode(pageToken)}" else ""
            val url = "https://www.googleapis.com/youtube/v3/videos" +
                "?part=snippet,contentDetails,statistics,status&chart=mostPopular&regionCode=$region" +
                "&maxResults=$maxResults$tokenParam&key=${encode(apiKey)}"
            val primary = executeVideosPageRequest(url, isShort = false)
            if (primary.isSuccess && !primary.getOrNull()?.videos.isNullOrEmpty()) {
                return@withContext primary
            }
            if (region != "US" && pageToken.isNullOrBlank()) {
                val fallbackUrl = "https://www.googleapis.com/youtube/v3/videos" +
                    "?part=snippet,contentDetails,statistics,status&chart=mostPopular&regionCode=US" +
                    "&maxResults=$maxResults&key=${encode(apiKey)}"
                return@withContext executeVideosPageRequest(fallbackUrl, isShort = false)
            }
            primary
        }

    suspend fun searchVideos(query: String, shortsOnly: Boolean = false, maxResults: Int = 12): Result<List<VideoItem>> =
        searchVideosPage(query = query, shortsOnly = shortsOnly, pageToken = null, maxResults = maxResults).map { it.videos }

    suspend fun searchVideosPage(
        query: String,
        shortsOnly: Boolean = false,
        pageToken: String? = null,
        maxResults: Int = 12
    ): Result<YouTubeVideoPage> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext Result.failure(IllegalStateException("YOUTUBE_API_KEY not configured"))
            }
            val durationParam = if (shortsOnly) "&videoDuration=short" else ""
            val tokenParam = if (!pageToken.isNullOrBlank()) "&pageToken=${encode(pageToken)}" else ""
            val url = "https://www.googleapis.com/youtube/v3/search" +
                "?part=snippet&type=video&videoEmbeddable=true&safeSearch=moderate&maxResults=$maxResults" +
                "$durationParam$tokenParam&q=${encode(query)}&key=${encode(apiKey)}"
            try {
                val request = Request.Builder().url(url).build()
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException(parseApiError(response.code, body))
                    }
                    val root = JSONObject(body)
                    val nextToken = root.optString("nextPageToken").takeIf { it.isNotBlank() }
                    val items = root.optJSONArray("items")
                        ?: return@withContext Result.success(YouTubeVideoPage(emptyList(), null))
                    val ids = buildList {
                        for (i in 0 until items.length()) {
                            val id = items.optJSONObject(i)?.optJSONObject("id")?.optString("videoId").orEmpty()
                            if (id.isNotBlank()) add(id)
                        }
                    }
                    if (ids.isEmpty()) {
                        return@withContext Result.success(YouTubeVideoPage(emptyList(), nextToken))
                    }
                    val detailsUrl = "https://www.googleapis.com/youtube/v3/videos" +
                        "?part=snippet,contentDetails,statistics,status&id=${encode(ids.joinToString(","))}" +
                        "&key=${encode(apiKey)}"
                    executeVideosPageRequest(detailsUrl, isShort = shortsOnly).map { page ->
                        page.copy(nextPageToken = nextToken)
                    }
                }
            } catch (e: Exception) {
                Log.w("YouTubeApiClient", "Search failed: ${sanitize(e.message)}", e)
                Result.failure(e)
            }
        }

    private val mixedShortsTopics = listOf(
        "trending india #shorts",
        "comedy funny #shorts",
        "tech gadgets #shorts",
        "gaming moments #shorts",
        "music viral #shorts",
        "entertainment #shorts",
        "sports cricket #shorts",
        "amazing facts #shorts"
    )

    suspend fun fetchShorts(maxResults: Int = 10): Result<List<VideoItem>> =
        fetchMixedShortsPage(topicCursor = 0, pageToken = null, maxResults = maxResults).map { it.videos }

    suspend fun fetchShortsPage(pageToken: String? = null, maxResults: Int = 10): Result<YouTubeVideoPage> =
        fetchMixedShortsPage(topicCursor = 0, pageToken = pageToken, maxResults = maxResults)

    suspend fun fetchMixedShortsPage(
        topicCursor: Int,
        pageToken: String? = null,
        maxResults: Int = 10
    ): Result<YouTubeVideoPage> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.failure(IllegalStateException("API key not configured"))
        }
        val size = mixedShortsTopics.size
        if (!pageToken.isNullOrBlank()) {
            val query = mixedShortsTopics[((topicCursor % size) + size) % size]
            return@withContext searchVideosPage(
                query = query,
                shortsOnly = true,
                pageToken = pageToken,
                maxResults = maxResults
            ).map { page -> page.copy(videos = page.videos.shuffled()) }
        }
        val q1 = mixedShortsTopics[((topicCursor % size) + size) % size]
        val q2 = mixedShortsTopics[(((topicCursor + 3) % size) + size) % size]
        val perTopic = (maxResults / 2).coerceAtLeast(5)
        val r1 = searchVideosPage(query = q1, shortsOnly = true, pageToken = null, maxResults = perTopic)
        val r2 = searchVideosPage(query = q2, shortsOnly = true, pageToken = null, maxResults = perTopic)
        val p1 = r1.getOrNull()
        val p2 = r2.getOrNull()
        if (p1 == null && p2 == null) {
            return@withContext Result.failure(
                r1.exceptionOrNull() ?: r2.exceptionOrNull() ?: IllegalStateException("Couldn't load Shorts")
            )
        }
        val seen = HashSet<String>()
        val combined = (p1?.videos.orEmpty() + p2?.videos.orEmpty())
            .filter { seen.add(it.id) }
            .shuffled()
        Result.success(
            YouTubeVideoPage(
                videos = combined,
                nextPageToken = p1?.nextPageToken ?: p2?.nextPageToken
            )
        )
    }

    suspend fun fetchLatestVideosForChannels(
        channels: List<Channel>,
        maxPerChannel: Int = 4
    ): Result<List<VideoItem>> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.failure(IllegalStateException("API key not configured"))
        }
        val liveChannels = channels.filter { it.id.startsWith("UC") || it.id.length >= 16 }
        if (liveChannels.isEmpty()) return@withContext Result.success(emptyList())

        try {
            val missingPlaylistIds = liveChannels.filter { it.uploadsPlaylistId.isNullOrBlank() }.map { it.id }.toSet()
            val playlistMap = mutableMapOf<String, String>()
            liveChannels.forEach { ch ->
                ch.uploadsPlaylistId?.takeIf { it.isNotBlank() }?.let { playlistMap[ch.id] = it }
            }
            if (missingPlaylistIds.isNotEmpty()) {
                missingPlaylistIds.chunked(50).forEach { chunk ->
                    val url = "https://www.googleapis.com/youtube/v3/channels" +
                        "?part=contentDetails&id=${encode(chunk.joinToString(","))}&key=${encode(apiKey)}"
                    try {
                        client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                            if (!resp.isSuccessful) return@use
                            val items = JSONObject(resp.body?.string().orEmpty()).optJSONArray("items") ?: return@use
                            for (i in 0 until items.length()) {
                                val obj = items.optJSONObject(i) ?: continue
                                val id = obj.optString("id")
                                val uploads = obj.optJSONObject("contentDetails")
                                    ?.optJSONObject("relatedPlaylists")
                                    ?.optString("uploads")
                                if (id.isNotBlank() && !uploads.isNullOrBlank()) {
                                    playlistMap[id] = uploads
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.w("YouTubeApiClient", "Uploads playlist lookup failed: ${sanitize(e.message)}")
                    }
                }
            }

            val videoIds = mutableListOf<String>()
            val seenIds = HashSet<String>()
            for (ch in liveChannels.take(12)) {
                val playlistId = playlistMap[ch.id]
                var fetchedFromPlaylist = false
                if (!playlistId.isNullOrBlank()) {
                    val plUrl = "https://www.googleapis.com/youtube/v3/playlistItems" +
                        "?part=contentDetails&playlistId=${encode(playlistId)}&maxResults=$maxPerChannel&key=${encode(apiKey)}"
                    try {
                        client.newCall(Request.Builder().url(plUrl).build()).execute().use { resp ->
                            if (!resp.isSuccessful) return@use
                            val items = JSONObject(resp.body?.string().orEmpty()).optJSONArray("items") ?: return@use
                            for (i in 0 until items.length()) {
                                val vid = items.optJSONObject(i)
                                    ?.optJSONObject("contentDetails")
                                    ?.optString("videoId")
                                    .orEmpty()
                                if (vid.isNotBlank() && seenIds.add(vid)) {
                                    videoIds += vid
                                    fetchedFromPlaylist = true
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.w("YouTubeApiClient", "Playlist fetch failed for ${ch.id}: ${sanitize(e.message)}")
                    }
                }
                if (!fetchedFromPlaylist) {
                    val searchUrl = "https://www.googleapis.com/youtube/v3/search" +
                        "?part=snippet&type=video&channelId=${encode(ch.id)}&order=date" +
                        "&videoEmbeddable=true&maxResults=$maxPerChannel&key=${encode(apiKey)}"
                    try {
                        client.newCall(Request.Builder().url(searchUrl).build()).execute().use { resp ->
                            if (!resp.isSuccessful) return@use
                            val items = JSONObject(resp.body?.string().orEmpty()).optJSONArray("items") ?: return@use
                            for (i in 0 until items.length()) {
                                val vid = items.optJSONObject(i)
                                    ?.optJSONObject("id")
                                    ?.optString("videoId")
                                    .orEmpty()
                                if (vid.isNotBlank() && seenIds.add(vid)) {
                                    videoIds += vid
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.w("YouTubeApiClient", "Channel search fallback failed for ${ch.id}: ${sanitize(e.message)}")
                    }
                }
            }

            if (videoIds.isEmpty()) return@withContext Result.success(emptyList())

            val allVideos = mutableListOf<VideoItem>()
            videoIds.chunked(40).forEach { chunk ->
                val detailsUrl = "https://www.googleapis.com/youtube/v3/videos" +
                    "?part=snippet,contentDetails,statistics,status&id=${encode(chunk.joinToString(","))}" +
                    "&key=${encode(apiKey)}"
                executeVideosPageRequest(detailsUrl, isShort = false).getOrNull()?.videos?.let {
                    allVideos += it
                }
            }
            Result.success(allVideos.sortedByDescending { it.uploadedAgo })
        } catch (e: Exception) {
            Log.w("YouTubeApiClient", "Subscription feed failed: ${sanitize(e.message)}", e)
            Result.failure(e)
        }
    }

    suspend fun fetchVideoComments(
        appVideoId: String,
        youtubeVideoId: String,
        maxResults: Int = 20
    ): Result<List<VideoComment>> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.failure(IllegalStateException("YOUTUBE_API_KEY not configured"))
        }
        val url = "https://www.googleapis.com/youtube/v3/commentThreads" +
            "?part=snippet&videoId=${encode(youtubeVideoId)}&order=relevance" +
            "&maxResults=$maxResults&textFormat=plainText&key=${encode(apiKey)}"
        try {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.code == 403 && body.contains("commentsDisabled", ignoreCase = true)) {
                    return@withContext Result.success(emptyList())
                }
                if (!response.isSuccessful) {
                    throw IllegalStateException(parseApiError(response.code, body))
                }
                val root = JSONObject(body)
                val items = root.optJSONArray("items") ?: return@withContext Result.success(emptyList())
                val parsed = mutableListOf<VideoComment>()
                for (i in 0 until items.length()) {
                    val thread = items.optJSONObject(i) ?: continue
                    val top = thread.optJSONObject("snippet")?.optJSONObject("topLevelComment") ?: continue
                    val snippet = top.optJSONObject("snippet") ?: continue
                    val commentId = top.optString("id", "yt_c_$i")
                    val author = snippet.optString("authorDisplayName", "Viewer").trim()
                    val text = snippet.optString("textDisplay", "").trim()
                    if (text.isBlank()) continue
                    val published = snippet.optString("publishedAt", "").take(10).ifBlank { "Recent" }
                    val likes = snippet.optInt("likeCount", 0)
                    val avatarUrl = snippet.optString("authorProfileImageUrl").takeIf { it.isNotBlank() }
                    parsed += VideoComment(
                        id = "ytc_$commentId",
                        videoId = appVideoId,
                        author = author.removePrefix("@"),
                        handle = if (author.startsWith("@")) author else "@${author.lowercase().replace(Regex("[^a-z0-9]"), "").take(18)}",
                        text = text,
                        timeAgo = published,
                        likes = likes,
                        authorAvatarUrl = avatarUrl
                    )
                }
                Result.success(parsed)
            }
        } catch (e: Exception) {
            Log.w("YouTubeApiClient", "Comments failed: ${sanitize(e.message)}", e)
            Result.failure(e)
        }
    }

    private fun fetchChannelAvatars(channelIds: Set<String>): Map<String, String> {
        if (channelIds.isEmpty()) return emptyMap()
        val avatars = mutableMapOf<String, String>()
        channelIds.chunked(50).forEach { chunk ->
            val url = "https://www.googleapis.com/youtube/v3/channels" +
                "?part=snippet&id=${encode(chunk.joinToString(","))}&key=${encode(apiKey)}"
            try {
                val request = Request.Builder().url(url).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use
                    val body = response.body?.string().orEmpty()
                    val items = JSONObject(body).optJSONArray("items") ?: return@use
                    for (i in 0 until items.length()) {
                        val obj = items.optJSONObject(i) ?: continue
                        val id = obj.optString("id")
                        val thumbs = obj.optJSONObject("snippet")?.optJSONObject("thumbnails")
                        val urlStr = thumbs?.optJSONObject("medium")?.optString("url")
                            ?: thumbs?.optJSONObject("default")?.optString("url")
                        if (id.isNotBlank() && !urlStr.isNullOrBlank()) {
                            avatars[id] = urlStr
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w("YouTubeApiClient", "Channel avatars fetch failed: ${sanitize(e.message)}")
            }
        }
        return avatars
    }

    private fun executeVideosPageRequest(url: String, isShort: Boolean): Result<YouTubeVideoPage> {
        return try {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(parseApiError(response.code, body))
                }
                val root = JSONObject(body)
                val nextToken = root.optString("nextPageToken").takeIf { it.isNotBlank() }
                val items = root.optJSONArray("items") ?: return Result.success(YouTubeVideoPage(emptyList(), null))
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
                    val channelTitle = snippet.optString("channelTitle", "Creator")
                    val publishedAt = snippet.optString("publishedAt", "").take(10)
                    val categoryLabel = if (isShort) "Shorts" else mapCategoryId(snippet.optString("categoryId"))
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
                        category = categoryLabel,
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
                val channelAvatars = fetchChannelAvatars(parsed.map { it.channelId }.toSet())
                val withAvatars = parsed.map { v ->
                    v.copy(channelAvatarUrl = channelAvatars[v.channelId])
                }
                Result.success(YouTubeVideoPage(withAvatars, nextToken))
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
            "API HTTP $httpCode"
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

    private fun mapCategoryId(categoryId: String): String = when (categoryId) {
        "1" -> "Film"
        "2" -> "Autos"
        "10" -> "Music"
        "15" -> "Pets"
        "17" -> "Sports"
        "19" -> "Travel"
        "20" -> "Gaming"
        "22" -> "Lifestyle"
        "23" -> "Comedy"
        "24" -> "Entertainment"
        "25" -> "News"
        "26" -> "How-to"
        "27" -> "Education"
        "28" -> "Tech"
        else -> ""
    }
}
