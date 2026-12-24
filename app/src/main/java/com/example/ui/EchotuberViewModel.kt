package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AppSettings
import com.example.data.AppTab
import com.example.data.Channel
import com.example.data.DownloadQuality
import com.example.data.DownloadRecord
import com.example.data.EchotuberCloudRepository
import com.example.data.FirebaseGuard
import com.example.data.OfflineDownloadManager
import com.example.data.PreferencesStore
import com.example.data.VideoCatalog
import com.example.data.VideoComment
import com.example.data.VideoItem
import com.example.data.YouTubeApiClient
import com.example.data.toAppSettings
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class EchotuberUiState(
    val selectedTab: AppTab = AppTab.HOME,
    val selectedCategory: String = "All",
    val selectedChannelFilter: String? = null,
    val subscriptionSubFilter: String = "All",
    val searchQuery: String = "",
    val searchActive: Boolean = false,
    val searchHistory: List<String> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val currentUser: FirebaseUser? = null,
    val subscribedChannelIds: Set<String> = setOf("ch_nordic_lens", "ch_neon_cinema", "ch_deep_blue"),
    val likedVideoIds: Set<String> = emptySet(),
    val dislikedVideoIds: Set<String> = emptySet(),
    val watchLaterVideoIds: Set<String> = emptySet(),
    val watchHistoryIds: List<String> = emptyList(),
    val resumePositionsMs: Map<String, Long> = emptyMap(),
    val activeVideo: VideoItem? = null,
    val playerExpanded: Boolean = false,
    val downloads: Map<String, DownloadRecord> = emptyMap(),
    val comments: List<VideoComment> = VideoCatalog.initialComments,
    val statusBanner: String? = null,
    val showSettingsScreen: Boolean = false,
    val showDownloadsSheet: Boolean = false,
    val showNotificationsSheet: Boolean = false,
    val showLibraryFilter: LibraryFilter? = null,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val storageUsedBytes: Long = 0L,
    val storageAvailableBytes: Long = 0L,
    val feedVideos: List<VideoItem> = VideoCatalog.videos,
    val shortsFeed: List<VideoItem> = VideoCatalog.shorts,
    val youtubeApiConfigured: Boolean = false,
    val isLoadingFeed: Boolean = false,
    val hasMoreVideos: Boolean = false,
    val isLoadingMoreVideos: Boolean = false,
    val hasMoreShorts: Boolean = false,
    val isLoadingMoreShorts: Boolean = false,
    val loadingCommentsVideoId: String? = null,
    val loadedCommentsVideoIds: Set<String> = emptySet()
)

enum class LibraryFilter(val label: String) {
    HISTORY("Watch History"),
    WATCH_LATER("Watch Later"),
    LIKED("Liked Videos")
}

class EchotuberViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val prefsStore = PreferencesStore(application)
    val downloadManager = OfflineDownloadManager(application)
    private val youTubeApi = YouTubeApiClient()
    private val auth: FirebaseAuth? = FirebaseGuard.authOrNull(application)
    private val firestore: FirebaseFirestore? = FirebaseGuard.firestoreOrNull(application)
    private val cloudRepo: EchotuberCloudRepository? = if (firestore != null && auth != null) {
        EchotuberCloudRepository(firestore, auth)
    } else null

    private val _uiState = MutableStateFlow(
        EchotuberUiState(
            currentUser = auth?.currentUser,
            storageUsedBytes = downloadManager.totalUsedBytes(),
            storageAvailableBytes = downloadManager.availableStorageBytes(),
            youtubeApiConfigured = youTubeApi.isConfigured
        )
    )
    val uiState: StateFlow<EchotuberUiState> = _uiState.asStateFlow()

    private var cloudSyncJobs = mutableListOf<Job>()
    private var syncedUid: String? = null
    private var searchDebounceJob: Job? = null
    private var feedNextPageToken: String? = null
    private var feedQueryMode: String? = null // null = trending, non-null = search query
    private var shortsNextPageToken: String? = null

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        _uiState.update { it.copy(currentUser = user, authBusy = false) }
        if (user != null) {
            startCloudSync(user)
        } else {
            stopCloudSync()
        }
    }

    init {
        auth?.addAuthStateListener(authListener)

        viewModelScope.launch {
            prefsStore.settings.collect { saved ->
                _uiState.update { it.copy(settings = saved) }
            }
        }

        viewModelScope.launch {
            downloadManager.downloads.collect { map ->
                _uiState.update {
                    it.copy(
                        downloads = map,
                        storageUsedBytes = downloadManager.totalUsedBytes(),
                        storageAvailableBytes = downloadManager.availableStorageBytes()
                    )
                }
            }
        }

        auth?.currentUser?.let { startCloudSync(it) }

        if (youTubeApi.isConfigured) {
            refreshFromYouTubeApi()
        }
    }

    fun refreshFromYouTubeApi() {
        if (!youTubeApi.isConfigured) return
        searchDebounceJob?.cancel()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFeed = true) }
            val trending = youTubeApi.fetchTrendingPage(pageToken = null)
            val shorts = youTubeApi.fetchShortsPage(pageToken = null)
            val trendingPage = trending.getOrNull()
            val shortsPage = shorts.getOrNull()
            if (trendingPage != null) {
                feedQueryMode = null
                feedNextPageToken = trendingPage.nextPageToken
            }
            if (shortsPage != null) {
                shortsNextPageToken = shortsPage.nextPageToken
            }
            val errorMsg = trending.exceptionOrNull()?.message ?: shorts.exceptionOrNull()?.message
            _uiState.update { state ->
                state.copy(
                    isLoadingFeed = false,
                    feedVideos = trendingPage?.videos?.takeIf { it.isNotEmpty() } ?: state.feedVideos,
                    shortsFeed = shortsPage?.videos?.takeIf { it.isNotEmpty() } ?: state.shortsFeed,
                    hasMoreVideos = if (trendingPage != null) !trendingPage.nextPageToken.isNullOrBlank() else state.hasMoreVideos,
                    hasMoreShorts = if (shortsPage != null) !shortsPage.nextPageToken.isNullOrBlank() else state.hasMoreShorts,
                    statusBanner = when {
                        trendingPage != null && trendingPage.videos.isNotEmpty() -> "Live YouTube v3 feed updated"
                        errorMsg != null -> "YouTube API: ${errorMsg.take(64)}"
                        else -> state.statusBanner
                    }
                )
            }
        }
    }

    fun loadMoreVideos() {
        val state = _uiState.value
        val token = feedNextPageToken
        if (!youTubeApi.isConfigured || token.isNullOrBlank() || state.isLoadingMoreVideos || state.isLoadingFeed) return
        val queryMode = feedQueryMode
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreVideos = true) }
            val res = if (queryMode.isNullOrBlank()) {
                youTubeApi.fetchTrendingPage(pageToken = token)
            } else {
                youTubeApi.searchVideosPage(query = queryMode, pageToken = token)
            }
            val page = res.getOrNull()
            val err = res.exceptionOrNull()?.message
            if (page != null) {
                feedNextPageToken = page.nextPageToken
            }
            _uiState.update { cur ->
                val merged = if (page != null && page.videos.isNotEmpty()) {
                    val seen = cur.feedVideos.map { it.id }.toHashSet()
                    cur.feedVideos + page.videos.filter { seen.add(it.id) }
                } else cur.feedVideos
                cur.copy(
                    feedVideos = merged,
                    isLoadingMoreVideos = false,
                    hasMoreVideos = if (page != null) !page.nextPageToken.isNullOrBlank() else false,
                    statusBanner = if (err != null) "YouTube API: ${err.take(64)}" else cur.statusBanner
                )
            }
        }
    }

    fun loadMoreShorts() {
        val state = _uiState.value
        val token = shortsNextPageToken
        if (!youTubeApi.isConfigured || token.isNullOrBlank() || state.isLoadingMoreShorts || state.isLoadingFeed) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreShorts = true) }
            val res = youTubeApi.fetchShortsPage(pageToken = token)
            val page = res.getOrNull()
            if (page != null) {
                shortsNextPageToken = page.nextPageToken
            }
            _uiState.update { cur ->
                val merged = if (page != null && page.videos.isNotEmpty()) {
                    val seen = cur.shortsFeed.map { it.id }.toHashSet()
                    cur.shortsFeed + page.videos.filter { seen.add(it.id) }
                } else cur.shortsFeed
                cur.copy(
                    shortsFeed = merged,
                    isLoadingMoreShorts = false,
                    hasMoreShorts = if (page != null) !page.nextPageToken.isNullOrBlank() else false
                )
            }
        }
    }

    fun loadCommentsForVideo(video: VideoItem) {
        val ytId = video.youtubeVideoId ?: return
        if (!youTubeApi.isConfigured) return
        val state = _uiState.value
        if (state.loadedCommentsVideoIds.contains(video.id) || state.loadingCommentsVideoId == video.id) return
        viewModelScope.launch {
            _uiState.update { it.copy(loadingCommentsVideoId = video.id) }
            val res = youTubeApi.fetchVideoComments(appVideoId = video.id, youtubeVideoId = ytId)
            val fetched = res.getOrNull().orEmpty()
            _uiState.update { cur ->
                val existingIds = cur.comments.map { it.id }.toHashSet()
                val merged = cur.comments + fetched.filter { existingIds.add(it.id) }
                cur.copy(
                    comments = merged,
                    loadingCommentsVideoId = if (cur.loadingCommentsVideoId == video.id) null else cur.loadingCommentsVideoId,
                    loadedCommentsVideoIds = if (res.isSuccess) cur.loadedCommentsVideoIds + video.id else cur.loadedCommentsVideoIds
                )
            }
        }
    }

    private fun startCloudSync(user: FirebaseUser) {
        val repo = cloudRepo ?: return
        if (syncedUid == user.uid && cloudSyncJobs.isNotEmpty()) return
        stopCloudSync()
        syncedUid = user.uid

        // Ensure initial profile doc exists with local prefs merged gently
        cloudSyncJobs += viewModelScope.launch {
            repo.observeProfileSettings(user.uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Profile stream error", fsError ?: error)
                }
                .collect { remote ->
                    if (remote != null) {
                        val mapped = remote.toAppSettings()
                        _uiState.update { it.copy(settings = mapped) }
                        prefsStore.save(mapped)
                    } else {
                        repo.saveProfileSettings(
                            displayName = user.displayName ?: "Echotuber Member",
                            photoUrl = user.photoUrl?.toString(),
                            settings = _uiState.value.settings
                        )
                    }
                }
        }

        cloudSyncJobs += viewModelScope.launch {
            repo.observeSubscriptions(user.uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Subscriptions stream error", fsError ?: error)
                }
                .collect { subs ->
                    if (subs.isNotEmpty()) {
                        _uiState.update { state ->
                            state.copy(subscribedChannelIds = subs.map { it.channelId }.toSet())
                        }
                    }
                }
        }

        cloudSyncJobs += viewModelScope.launch {
            repo.observeLibrary(user.uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Library stream error", fsError ?: error)
                }
                .collect { items ->
                    _uiState.update { state ->
                        val liked = items.filter { it.liked }.map { it.videoId }.toSet()
                        val disliked = items.filter { it.disliked }.map { it.videoId }.toSet()
                        val saved = items.filter { it.savedWatchLater }.map { it.videoId }.toSet()
                        val history = items.filter { it.watched }.map { it.videoId }
                        val positions = items.associate { it.videoId to it.lastPositionMs }
                        state.copy(
                            likedVideoIds = liked,
                            dislikedVideoIds = disliked,
                            watchLaterVideoIds = saved,
                            watchHistoryIds = if (history.isNotEmpty()) history else state.watchHistoryIds,
                            resumePositionsMs = positions
                        )
                    }
                }
        }

        cloudSyncJobs += viewModelScope.launch {
            repo.observeSearchHistory(user.uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Search history stream error", fsError ?: error)
                }
                .collect { entries ->
                    _uiState.update { state ->
                        val queries = entries.sortedByDescending { it.createdAt?.seconds ?: 0L }
                            .map { it.query }
                            .distinct()
                        if (queries.isNotEmpty()) state.copy(searchHistory = queries) else state
                    }
                }
        }
    }

    private fun stopCloudSync() {
        cloudSyncJobs.forEach { it.cancel() }
        cloudSyncJobs.clear()
        syncedUid = null
    }

    fun selectTab(tab: AppTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                showSettingsScreen = false,
                showLibraryFilter = null
            )
        }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
        if (youTubeApi.isConfigured) {
            if (category == "All") {
                refreshFromYouTubeApi()
            } else {
                searchDebounceJob?.cancel()
                val q = "$category videos"
                viewModelScope.launch {
                    _uiState.update { it.copy(isLoadingFeed = true) }
                    val res = youTubeApi.searchVideosPage(query = q, pageToken = null)
                    val page = res.getOrNull()
                    if (page != null) {
                        feedQueryMode = q
                        feedNextPageToken = page.nextPageToken
                    }
                    val err = res.exceptionOrNull()?.message
                    _uiState.update { state ->
                        state.copy(
                            isLoadingFeed = false,
                            feedVideos = page?.videos?.takeIf { it.isNotEmpty() } ?: state.feedVideos,
                            hasMoreVideos = if (page != null) !page.nextPageToken.isNullOrBlank() else state.hasMoreVideos,
                            statusBanner = if (err != null) "YouTube API: ${err.take(64)}" else state.statusBanner
                        )
                    }
                }
            }
        }
    }

    fun selectChannelFilter(channelId: String?) {
        _uiState.update { it.copy(selectedChannelFilter = channelId) }
    }

    fun selectSubscriptionSubFilter(filter: String) {
        _uiState.update { it.copy(subscriptionSubFilter = filter) }
    }

    fun setSearchActive(active: Boolean) {
        _uiState.update { it.copy(searchActive = active) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchDebounceJob?.cancel()
        val trimmed = query.trim()
        if (youTubeApi.isConfigured) {
            searchDebounceJob = viewModelScope.launch {
                delay(480L)
                if (trimmed.length >= 2) {
                    _uiState.update { it.copy(isLoadingFeed = true) }
                    val res = youTubeApi.searchVideosPage(trimmed, pageToken = null)
                    val page = res.getOrNull()
                    if (page != null) {
                        feedQueryMode = trimmed
                        feedNextPageToken = page.nextPageToken
                    }
                    val err = res.exceptionOrNull()?.message
                    _uiState.update { state ->
                        state.copy(
                            isLoadingFeed = false,
                            feedVideos = page?.videos?.takeIf { it.isNotEmpty() } ?: state.feedVideos,
                            hasMoreVideos = if (page != null) !page.nextPageToken.isNullOrBlank() else state.hasMoreVideos,
                            statusBanner = if (err != null) "YouTube API: ${err.take(64)}" else state.statusBanner
                        )
                    }
                } else if (trimmed.isEmpty()) {
                    refreshFromYouTubeApi()
                }
            }
        }
    }

    fun submitSearch(query: String) {
        searchDebounceJob?.cancel()
        val trimmed = query.trim()
        _uiState.update { state ->
            val updatedHistory = if (trimmed.isNotEmpty() && !state.settings.pauseSearchHistory) {
                (listOf(trimmed) + state.searchHistory.filterNot { it.equals(trimmed, ignoreCase = true) }).take(10)
            } else state.searchHistory
            state.copy(searchQuery = trimmed, searchHistory = updatedHistory)
        }
        val user = auth?.currentUser
        if (user != null && trimmed.isNotEmpty() && !_uiState.value.settings.pauseSearchHistory) {
            viewModelScope.launch {
                cloudRepo?.addSearchHistory(trimmed)
            }
        }
        if (youTubeApi.isConfigured && trimmed.isNotEmpty()) {
            searchDebounceJob = viewModelScope.launch {
                _uiState.update { it.copy(isLoadingFeed = true) }
                val res = youTubeApi.searchVideosPage(trimmed, pageToken = null)
                val page = res.getOrNull()
                if (page != null) {
                    feedQueryMode = trimmed
                    feedNextPageToken = page.nextPageToken
                }
                val err = res.exceptionOrNull()?.message
                _uiState.update { state ->
                    state.copy(
                        isLoadingFeed = false,
                        feedVideos = page?.videos?.takeIf { it.isNotEmpty() } ?: state.feedVideos,
                        hasMoreVideos = if (page != null) !page.nextPageToken.isNullOrBlank() else state.hasMoreVideos,
                        statusBanner = if (err != null) "YouTube API: ${err.take(64)}" else state.statusBanner
                    )
                }
            }
        } else if (trimmed.isEmpty() && youTubeApi.isConfigured) {
            refreshFromYouTubeApi()
        }
    }

    fun clearSearchHistory() {
        _uiState.update { it.copy(searchHistory = emptyList(), statusBanner = "Search history cleared") }
        if (auth?.currentUser != null) {
            viewModelScope.launch { cloudRepo?.clearSearchHistory() }
        }
    }

    fun clearWatchHistory() {
        _uiState.update { it.copy(watchHistoryIds = emptyList(), statusBanner = "Watch history cleared") }
    }

    fun openVideo(video: VideoItem) {
        _uiState.update { state ->
            val history = if (!state.settings.pauseWatchHistory) {
                (listOf(video.id) + state.watchHistoryIds.filterNot { it == video.id }).take(25)
            } else state.watchHistoryIds
            state.copy(
                activeVideo = video,
                playerExpanded = true,
                watchHistoryIds = history,
                showSettingsScreen = false,
                showDownloadsSheet = false
            )
        }
        if (auth?.currentUser != null && !_uiState.value.settings.pauseWatchHistory) {
            syncLibraryForVideo(video.id)
        }
        loadCommentsForVideo(video)
    }

    fun minimizePlayer() {
        _uiState.update { it.copy(playerExpanded = false) }
    }

    fun expandPlayer() {
        _uiState.update { it.copy(playerExpanded = true) }
    }

    fun closePlayer() {
        _uiState.update { it.copy(activeVideo = null, playerExpanded = false) }
    }

    fun playNextVideo() {
        val current = _uiState.value.activeVideo ?: return
        val list = _uiState.value.feedVideos.ifEmpty { VideoCatalog.videos }
        val idx = list.indexOfFirst { it.id == current.id }
        val next = list[(idx + 1) % list.size]
        openVideo(next)
    }

    fun toggleSubscription(channel: Channel) {
        val currentlySubbed = _uiState.value.subscribedChannelIds.contains(channel.id)
        val nowSubbed = !currentlySubbed
        _uiState.update { state ->
            val updated = if (nowSubbed) state.subscribedChannelIds + channel.id else state.subscribedChannelIds - channel.id
            state.copy(
                subscribedChannelIds = updated,
                statusBanner = if (nowSubbed) "Subscribed to ${channel.name}" else "Unsubscribed from ${channel.name}"
            )
        }
        if (auth?.currentUser != null) {
            viewModelScope.launch {
                cloudRepo?.setSubscription(channel, nowSubbed)
            }
        }
    }

    fun toggleLike(videoId: String) {
        _uiState.update { state ->
            val wasLiked = state.likedVideoIds.contains(videoId)
            val likes = if (wasLiked) state.likedVideoIds - videoId else state.likedVideoIds + videoId
            val dislikes = state.dislikedVideoIds - videoId
            state.copy(
                likedVideoIds = likes,
                dislikedVideoIds = dislikes,
                statusBanner = if (!wasLiked) "Added to Liked Videos" else null
            )
        }
        if (auth?.currentUser != null) syncLibraryForVideo(videoId)
    }

    fun toggleDislike(videoId: String) {
        _uiState.update { state ->
            val wasDisliked = state.dislikedVideoIds.contains(videoId)
            val dislikes = if (wasDisliked) state.dislikedVideoIds - videoId else state.dislikedVideoIds + videoId
            val likes = state.likedVideoIds - videoId
            state.copy(likedVideoIds = likes, dislikedVideoIds = dislikes)
        }
        if (auth?.currentUser != null) syncLibraryForVideo(videoId)
    }

    fun toggleWatchLater(videoId: String) {
        _uiState.update { state ->
            val wasSaved = state.watchLaterVideoIds.contains(videoId)
            val saved = if (wasSaved) state.watchLaterVideoIds - videoId else state.watchLaterVideoIds + videoId
            state.copy(
                watchLaterVideoIds = saved,
                statusBanner = if (!wasSaved) "Saved to Watch Later" else "Removed from Watch Later"
            )
        }
        if (auth?.currentUser != null) syncLibraryForVideo(videoId)
    }

    private fun syncLibraryForVideo(videoId: String) {
        val repo = cloudRepo ?: return
        val state = _uiState.value
        viewModelScope.launch {
            repo.upsertLibraryState(
                videoId = videoId,
                liked = state.likedVideoIds.contains(videoId),
                disliked = state.dislikedVideoIds.contains(videoId),
                savedWatchLater = state.watchLaterVideoIds.contains(videoId),
                watched = state.watchHistoryIds.contains(videoId),
                lastPositionMs = state.resumePositionsMs[videoId] ?: 0L
            )
        }
    }

    fun addComment(videoId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val user = _uiState.value.currentUser
        val newComment = VideoComment(
            id = "c_${UUID.randomUUID().toString().take(8)}",
            videoId = videoId,
            author = user?.displayName ?: "Guest Viewer",
            handle = user?.email?.substringBefore("@")?.let { "@$it" } ?: "@viewer",
            text = trimmed,
            timeAgo = "Just now",
            likes = 1
        )
        _uiState.update { state ->
            state.copy(
                comments = listOf(newComment) + state.comments,
                statusBanner = "Comment posted"
            )
        }
    }

    fun downloadVideo(video: VideoItem, qualityOverride: DownloadQuality? = null) {
        val settings = _uiState.value.settings
        val quality = qualityOverride ?: settings.downloadQuality
        downloadManager.startDownload(
            video = video,
            quality = quality,
            wifiOnly = settings.wifiOnlyDownloads
        )
        _uiState.update { it.copy(statusBanner = "Downloading ${video.title.take(28)}...") }
    }

    fun removeDownload(videoId: String) {
        downloadManager.removeDownload(videoId)
        _uiState.update {
            it.copy(
                statusBanner = "Offline download removed",
                storageUsedBytes = downloadManager.totalUsedBytes()
            )
        }
    }

    fun clearAllDownloads() {
        downloadManager.clearAllDownloads()
        _uiState.update {
            it.copy(
                statusBanner = "All offline downloads deleted",
                storageUsedBytes = 0L
            )
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = updated) }
        viewModelScope.launch {
            prefsStore.save(updated)
            val user = auth?.currentUser
            if (user != null) {
                cloudRepo?.saveProfileSettings(
                    displayName = user.displayName ?: "Echotuber Member",
                    photoUrl = user.photoUrl?.toString(),
                    settings = updated
                )
            }
        }
    }

    fun showSettings(show: Boolean) {
        _uiState.update { it.copy(showSettingsScreen = show, showDownloadsSheet = false) }
    }

    fun showDownloads(show: Boolean) {
        _uiState.update {
            it.copy(
                showDownloadsSheet = show,
                storageUsedBytes = downloadManager.totalUsedBytes(),
                storageAvailableBytes = downloadManager.availableStorageBytes()
            )
        }
    }

    fun showNotifications(show: Boolean) {
        _uiState.update { it.copy(showNotificationsSheet = show) }
    }

    fun showLibrary(filter: LibraryFilter?) {
        _uiState.update { it.copy(showLibraryFilter = filter) }
    }

    fun setAuthBusy(busy: Boolean) {
        _uiState.update { it.copy(authBusy = busy, authError = if (busy) null else it.authError) }
    }

    fun setAuthError(message: String?) {
        _uiState.update { it.copy(authBusy = false, authError = message) }
    }

    fun showStatus(message: String) {
        _uiState.update { it.copy(statusBanner = message) }
    }

    fun consumeStatus() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun localVideoUriOrNull(videoId: String): String? = downloadManager.localFileUriOrNull(videoId)

    override fun onCleared() {
        super.onCleared()
        auth?.removeAuthStateListener(authListener)
        stopCloudSync()
    }

    private companion object {
        const val TAG = "EchotuberVM"
    }
}
