package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.echotuberPrefs by preferencesDataStore(name = "echotuber_settings")

/**
 * Local DataStore preferences so dark mode, PiP, download quality, and YouTube settings
 * persist immediately on-device even before signing in with Google.
 */
class PreferencesStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val VIDEO_QUALITY_WIFI = stringPreferencesKey("video_quality_wifi")
        val VIDEO_QUALITY_MOBILE = stringPreferencesKey("video_quality_mobile")
        val DOWNLOAD_QUALITY = stringPreferencesKey("download_quality")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")
        val RECOMMENDED_DOWNLOADS = booleanPreferencesKey("recommended_downloads")
        val PIP_ENABLED = booleanPreferencesKey("pip_enabled")
        val AUTOPLAY_ENABLED = booleanPreferencesKey("autoplay_enabled")
        val BACKGROUND_AUDIO = booleanPreferencesKey("background_audio")
        val CAPTIONS_ENABLED = booleanPreferencesKey("captions_enabled")
        val CAPTION_SIZE = stringPreferencesKey("caption_size")
        val CAPTION_LANGUAGE = stringPreferencesKey("caption_language")
        val DOUBLE_TAP_SECONDS = intPreferencesKey("double_tap_seconds")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val PLAYBACK_IN_FEEDS = stringPreferencesKey("playback_in_feeds")
        val RESTRICTED_MODE = booleanPreferencesKey("restricted_mode")
        val PAUSE_WATCH_HISTORY = booleanPreferencesKey("pause_watch_history")
        val PAUSE_SEARCH_HISTORY = booleanPreferencesKey("pause_search_history")
        val BREAK_REMINDER = booleanPreferencesKey("break_reminder")
        val BEDTIME_REMINDER = booleanPreferencesKey("bedtime_reminder")
        val NOTIFY_SUBSCRIPTIONS = booleanPreferencesKey("notify_subscriptions")
        val NOTIFY_RECOMMENDED = booleanPreferencesKey("notify_recommended")
        val NOTIFY_COMMENTS = booleanPreferencesKey("notify_comments")
        val SEARCH_HISTORY = stringPreferencesKey("search_history_list")
        val WATCH_HISTORY_IDS = stringPreferencesKey("watch_history_ids_list")
        val WATCH_INTEREST_TOPICS = stringPreferencesKey("watch_interest_topics_list")
        val SUBSCRIBED_CHANNELS = stringPreferencesKey("subscribed_channels_json")
    }

    private fun decodeList(raw: String?): List<String> =
        raw.orEmpty().split("\n").map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    private fun encodeList(items: List<String>, max: Int): String =
        items.map { it.replace("\n", " ").trim() }.filter { it.isNotEmpty() }.distinct().take(max).joinToString("\n")

    val searchHistory: Flow<List<String>> = context.echotuberPrefs.data.map { p ->
        decodeList(p[Keys.SEARCH_HISTORY])
    }

    val watchHistoryIds: Flow<List<String>> = context.echotuberPrefs.data.map { p ->
        decodeList(p[Keys.WATCH_HISTORY_IDS])
    }

    val watchInterestTopics: Flow<List<String>> = context.echotuberPrefs.data.map { p ->
        decodeList(p[Keys.WATCH_INTEREST_TOPICS])
    }

    suspend fun saveSearchHistory(items: List<String>) {
        context.echotuberPrefs.edit { p ->
            p[Keys.SEARCH_HISTORY] = encodeList(items, max = 20)
        }
    }

    suspend fun saveWatchHistoryIds(items: List<String>) {
        context.echotuberPrefs.edit { p ->
            p[Keys.WATCH_HISTORY_IDS] = encodeList(items, max = 30)
        }
    }

    suspend fun saveWatchInterestTopics(items: List<String>) {
        context.echotuberPrefs.edit { p ->
            p[Keys.WATCH_INTEREST_TOPICS] = encodeList(items, max = 12)
        }
    }

    val subscribedChannels: Flow<List<Channel>> = context.echotuberPrefs.data.map { p ->
        val raw = p[Keys.SUBSCRIBED_CHANNELS].orEmpty()
        if (raw.isBlank()) return@map emptyList()
        try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    if (id.isBlank()) continue
                    add(
                        Channel(
                            id = id,
                            name = o.optString("name", "Creator"),
                            handle = o.optString("handle", "@creator"),
                            subscriberCountLabel = o.optString("subscriberCountLabel", "Creator"),
                            accentHex = o.optLong("accentHex", 0xFF38BDF8),
                            bannerRes = R.drawable.img_thumb_aurora_1798090877627,
                            verified = o.optBoolean("verified", true),
                            hasUnread = false,
                            avatarUrl = o.optString("avatarUrl").takeIf { it.isNotBlank() },
                            uploadsPlaylistId = o.optString("uploadsPlaylistId").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun saveSubscribedChannels(channels: List<Channel>) {
        val arr = JSONArray()
        channels.distinctBy { it.id }.forEach { ch ->
            arr.put(
                JSONObject().apply {
                    put("id", ch.id)
                    put("name", ch.name)
                    put("handle", ch.handle)
                    put("subscriberCountLabel", ch.subscriberCountLabel)
                    put("accentHex", ch.accentHex)
                    put("verified", ch.verified)
                    put("avatarUrl", ch.avatarUrl ?: "")
                    put("uploadsPlaylistId", ch.uploadsPlaylistId ?: "")
                }
            )
        }
        context.echotuberPrefs.edit { p ->
            p[Keys.SUBSCRIBED_CHANNELS] = arr.toString()
        }
    }

    val settings: Flow<AppSettings> = context.echotuberPrefs.data.map { p ->
        AppSettings(
            themeMode = enumValues<ThemeMode>().firstOrNull { it.name == p[Keys.THEME_MODE] } ?: ThemeMode.DARK,
            videoQualityWifi = enumValues<VideoQualityPref>().firstOrNull { it.name == p[Keys.VIDEO_QUALITY_WIFI] } ?: VideoQualityPref.HIGHER,
            videoQualityMobile = enumValues<VideoQualityPref>().firstOrNull { it.name == p[Keys.VIDEO_QUALITY_MOBILE] } ?: VideoQualityPref.AUTO,
            downloadQuality = enumValues<DownloadQuality>().firstOrNull { it.name == p[Keys.DOWNLOAD_QUALITY] } ?: DownloadQuality.Q720P,
            wifiOnlyDownloads = p[Keys.WIFI_ONLY_DOWNLOADS] ?: false,
            recommendedDownloads = p[Keys.RECOMMENDED_DOWNLOADS] ?: true,
            pipEnabled = p[Keys.PIP_ENABLED] ?: true,
            autoplayEnabled = p[Keys.AUTOPLAY_ENABLED] ?: true,
            backgroundAudio = p[Keys.BACKGROUND_AUDIO] ?: true,
            captionsEnabled = p[Keys.CAPTIONS_ENABLED] ?: false,
            captionSize = enumValues<CaptionSize>().firstOrNull { it.name == p[Keys.CAPTION_SIZE] } ?: CaptionSize.NORMAL,
            captionLanguage = p[Keys.CAPTION_LANGUAGE] ?: "English",
            doubleTapSeconds = (p[Keys.DOUBLE_TAP_SECONDS] ?: 10).coerceIn(5, 60),
            defaultSpeed = (p[Keys.DEFAULT_SPEED] ?: 1.0f).coerceIn(0.25f, 2.0f),
            playbackInFeeds = enumValues<PlaybackInFeeds>().firstOrNull { it.name == p[Keys.PLAYBACK_IN_FEEDS] } ?: PlaybackInFeeds.WIFI_ONLY,
            restrictedMode = p[Keys.RESTRICTED_MODE] ?: false,
            pauseWatchHistory = p[Keys.PAUSE_WATCH_HISTORY] ?: false,
            pauseSearchHistory = p[Keys.PAUSE_SEARCH_HISTORY] ?: false,
            breakReminder = p[Keys.BREAK_REMINDER] ?: false,
            bedtimeReminder = p[Keys.BEDTIME_REMINDER] ?: false,
            notifySubscriptions = p[Keys.NOTIFY_SUBSCRIPTIONS] ?: true,
            notifyRecommended = p[Keys.NOTIFY_RECOMMENDED] ?: true,
            notifyComments = p[Keys.NOTIFY_COMMENTS] ?: true
        )
    }

    suspend fun save(settings: AppSettings) {
        context.echotuberPrefs.edit { p ->
            p[Keys.THEME_MODE] = settings.themeMode.name
            p[Keys.VIDEO_QUALITY_WIFI] = settings.videoQualityWifi.name
            p[Keys.VIDEO_QUALITY_MOBILE] = settings.videoQualityMobile.name
            p[Keys.DOWNLOAD_QUALITY] = settings.downloadQuality.name
            p[Keys.WIFI_ONLY_DOWNLOADS] = settings.wifiOnlyDownloads
            p[Keys.RECOMMENDED_DOWNLOADS] = settings.recommendedDownloads
            p[Keys.PIP_ENABLED] = settings.pipEnabled
            p[Keys.AUTOPLAY_ENABLED] = settings.autoplayEnabled
            p[Keys.BACKGROUND_AUDIO] = settings.backgroundAudio
            p[Keys.CAPTIONS_ENABLED] = settings.captionsEnabled
            p[Keys.CAPTION_SIZE] = settings.captionSize.name
            p[Keys.CAPTION_LANGUAGE] = settings.captionLanguage
            p[Keys.DOUBLE_TAP_SECONDS] = settings.doubleTapSeconds
            p[Keys.DEFAULT_SPEED] = settings.defaultSpeed
            p[Keys.PLAYBACK_IN_FEEDS] = settings.playbackInFeeds.name
            p[Keys.RESTRICTED_MODE] = settings.restrictedMode
            p[Keys.PAUSE_WATCH_HISTORY] = settings.pauseWatchHistory
            p[Keys.PAUSE_SEARCH_HISTORY] = settings.pauseSearchHistory
            p[Keys.BREAK_REMINDER] = settings.breakReminder
            p[Keys.BEDTIME_REMINDER] = settings.bedtimeReminder
            p[Keys.NOTIFY_SUBSCRIPTIONS] = settings.notifySubscriptions
            p[Keys.NOTIFY_RECOMMENDED] = settings.notifyRecommended
            p[Keys.NOTIFY_COMMENTS] = settings.notifyComments
        }
    }
}
