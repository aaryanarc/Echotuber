package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppTab(val label: String) {
    HOME("Home"),
    SHORTS("Shorts"),
    SUBSCRIPTIONS("Subscriptions"),
    PROFILE("Profile"),
    AI_AGENT("AI")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light glass"),
    DARK("Dark glass")
}

enum class VideoQualityPref(val label: String) {
    AUTO("Auto (recommended)"),
    HIGHER("Higher picture quality"),
    DATA_SAVER("Data saver")
}

enum class DownloadQuality(val label: String, val estimatedMbPerMin: Int) {
    ASK("Ask each time", 12),
    Q1080P("Full HD (1080p)", 22),
    Q720P("High (720p)", 12),
    Q360P("Medium (360p)", 6),
    Q144P("Low (144p)", 3)
}

enum class CaptionSize(val label: String, val scaleSp: Float) {
    SMALL("Small", 12f),
    NORMAL("Normal", 14f),
    LARGE("Large", 17f)
}

enum class PlaybackInFeeds(val label: String) {
    ALWAYS("Always on"),
    WIFI_ONLY("Wi-Fi only"),
    OFF("Off")
}

data class Channel(
    val id: String,
    val name: String,
    val handle: String,
    val subscriberCountLabel: String,
    val accentHex: Long,
    @DrawableRes val bannerRes: Int,
    val verified: Boolean = true,
    val hasUnread: Boolean = false,
    val avatarUrl: String? = null,
    val uploadsPlaylistId: String? = null
)

fun VideoItem.toChannel(): Channel = Channel(
    id = channelId,
    name = channelName,
    handle = channelHandle,
    subscriberCountLabel = "Creator",
    accentHex = 0xFF38BDF8,
    bannerRes = thumbnailRes,
    verified = true,
    hasUnread = false,
    avatarUrl = channelAvatarUrl
)

data class VideoItem(
    val id: String,
    val title: String,
    val description: String,
    val channelId: String,
    val channelName: String,
    val channelHandle: String,
    val category: String,
    val durationLabel: String,
    val viewsLabel: String,
    val likesCount: Int,
    val uploadedAgo: String,
    @DrawableRes val thumbnailRes: Int,
    val streamUrl: String,
    val fileSizeMbLabel: String,
    val liveStream: Boolean = false,
    val isShort: Boolean = false,
    val sampleCaptions: List<String> = emptyList(),
    val thumbnailUrl: String? = null,
    val youtubeVideoId: String? = null,
    val channelAvatarUrl: String? = null
)

data class VideoComment(
    val id: String,
    val videoId: String,
    val author: String,
    val handle: String,
    val text: String,
    val timeAgo: String,
    val likes: Int,
    val authorAvatarUrl: String? = null
)

enum class DownloadStatus {
    NOT_DOWNLOADED,
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    WAITING_WIFI,
    FAILED
}

data class DownloadRecord(
    val videoId: String,
    val status: DownloadStatus = DownloadStatus.NOT_DOWNLOADED,
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val localPath: String? = null,
    val quality: DownloadQuality = DownloadQuality.Q720P,
    val errorMessage: String? = null
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val videoQualityWifi: VideoQualityPref = VideoQualityPref.HIGHER,
    val videoQualityMobile: VideoQualityPref = VideoQualityPref.AUTO,
    val downloadQuality: DownloadQuality = DownloadQuality.Q720P,
    val wifiOnlyDownloads: Boolean = false,
    val recommendedDownloads: Boolean = true,
    val pipEnabled: Boolean = true,
    val autoplayEnabled: Boolean = true,
    val backgroundAudio: Boolean = true,
    val captionsEnabled: Boolean = false,
    val captionSize: CaptionSize = CaptionSize.NORMAL,
    val captionLanguage: String = "English",
    val doubleTapSeconds: Int = 10,
    val defaultSpeed: Float = 1.0f,
    val playbackInFeeds: PlaybackInFeeds = PlaybackInFeeds.WIFI_ONLY,
    val restrictedMode: Boolean = false,
    val pauseWatchHistory: Boolean = false,
    val pauseSearchHistory: Boolean = false,
    val breakReminder: Boolean = false,
    val bedtimeReminder: Boolean = false,
    val notifySubscriptions: Boolean = true,
    val notifyRecommended: Boolean = true,
    val notifyComments: Boolean = true
)

// --- Firestore Models (@Keep + @IgnoreExtraProperties + @DocumentId + defaults + no `is`-prefixed bools) ---

@Keep
@IgnoreExtraProperties
data class FirestoreProfileSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val themeMode: String = ThemeMode.DARK.name,
    val videoQualityWifi: String = VideoQualityPref.HIGHER.name,
    val videoQualityMobile: String = VideoQualityPref.AUTO.name,
    val downloadQuality: String = DownloadQuality.Q720P.name,
    val wifiOnlyDownloads: Boolean = false,
    val recommendedDownloads: Boolean = true,
    val pipEnabled: Boolean = true,
    val autoplayEnabled: Boolean = true,
    val backgroundAudio: Boolean = true,
    val captionsEnabled: Boolean = false,
    val captionSize: String = CaptionSize.NORMAL.name,
    val captionLanguage: String = "English",
    val doubleTapSeconds: Long = 10L,
    val defaultSpeed: Double = 1.0,
    val playbackInFeeds: String = PlaybackInFeeds.WIFI_ONLY.name,
    val restrictedMode: Boolean = false,
    val pauseWatchHistory: Boolean = false,
    val pauseSearchHistory: Boolean = false,
    val breakReminder: Boolean = false,
    val bedtimeReminder: Boolean = false,
    val notifySubscriptions: Boolean = true,
    val notifyRecommended: Boolean = true,
    val notifyComments: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreSubscription(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channelId: String = "",
    val channelName: String = "",
    val channelHandle: String = "",
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreLibraryState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    val liked: Boolean = false,
    val disliked: Boolean = false,
    val savedWatchLater: Boolean = false,
    val watched: Boolean = false,
    val lastPositionMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreSearchEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val query: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun FirestoreProfileSettings.toAppSettings(): AppSettings = AppSettings(
    themeMode = enumValues<ThemeMode>().firstOrNull { it.name == themeMode } ?: ThemeMode.DARK,
    videoQualityWifi = enumValues<VideoQualityPref>().firstOrNull { it.name == videoQualityWifi } ?: VideoQualityPref.HIGHER,
    videoQualityMobile = enumValues<VideoQualityPref>().firstOrNull { it.name == videoQualityMobile } ?: VideoQualityPref.AUTO,
    downloadQuality = enumValues<DownloadQuality>().firstOrNull { it.name == downloadQuality } ?: DownloadQuality.Q720P,
    wifiOnlyDownloads = wifiOnlyDownloads,
    recommendedDownloads = recommendedDownloads,
    pipEnabled = pipEnabled,
    autoplayEnabled = autoplayEnabled,
    backgroundAudio = backgroundAudio,
    captionsEnabled = captionsEnabled,
    captionSize = enumValues<CaptionSize>().firstOrNull { it.name == captionSize } ?: CaptionSize.NORMAL,
    captionLanguage = captionLanguage.ifBlank { "English" },
    doubleTapSeconds = doubleTapSeconds.toInt().coerceIn(5, 60),
    defaultSpeed = defaultSpeed.toFloat().coerceIn(0.25f, 2.0f),
    playbackInFeeds = enumValues<PlaybackInFeeds>().firstOrNull { it.name == playbackInFeeds } ?: PlaybackInFeeds.WIFI_ONLY,
    restrictedMode = restrictedMode,
    pauseWatchHistory = pauseWatchHistory,
    pauseSearchHistory = pauseSearchHistory,
    breakReminder = breakReminder,
    bedtimeReminder = bedtimeReminder,
    notifySubscriptions = notifySubscriptions,
    notifyRecommended = notifyRecommended,
    notifyComments = notifyComments
)
