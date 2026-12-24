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
import kotlinx.coroutines.flow.first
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
    val subscribedChannels: List<Channel> = emptyList(),
    val subscribedChannelIds: Set<String> = emptySet(),
    val subscriptionVideos: List<VideoItem> = emptyList(),
    val isLoadingSubscriptions: Boolean = false,
    val likedVideoIds: Set<String> = emptySet(),
    val dislikedVideoIds: Set<String> = emptySet(),
    val watchLaterVideoIds: Set<String> = emptySet(),
    val watchHistoryIds: List<String> = emptyList(),
    val watchInterestTopics: List<String> = emptyList(),
    val personalizedTopic: String? = null,
    val relatedVideos: List<VideoItem> = emptyList(),
    val resumePositionsMs: Map<String, Long> = emptyMap(),
    val activeVideo: VideoItem? = null,
    val playerExpanded: Boolean = false,
    val downloads: Map<String, DownloadRecord> = emptyMap(),
    val comments: List<VideoComment> = emptyList(),
    val statusBanner: String? = null,
    val showSettingsScreen: Boolean = false,
    val showDownloadsSheet: Boolean = false,
    val showNotificationsSheet: Boolean = false,
    val showLibraryFilter: LibraryFilter? = null,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val storageUsedBytes: Long = 0L,
    val storageAvailableBytes: Long = 0L,
    val feedVideos: List<VideoItem> = emptyList(),
    val shortsFeed: List<VideoItem> = emptyList(),
    val feedError: String? = null,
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
    private var shortsTopicCursor: Int = (0..7).random()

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

        viewModelScope.launch {
            val savedSearch = prefsStore.searchHistory.first()
            val savedWatchIds = prefsStore.watchHistoryIds.first()
            val savedTopics = prefsStore.watchInterestTopics.first()
            val savedSubs = prefsStore.subscribedChannels.first()
            _uiState.update { state ->
                state.copy(
                    searchHistory = if (savedSearch.isNotEmpty()) savedSearch else state.searchHistory,
                    watchHistoryIds = if (savedWatchIds.isNotEmpty()) savedWatchIds else state.watchHistoryIds,
                    watchInterestTopics = if (savedTopics.isNotEmpty()) savedTopics else state.watchInterestTopics,
                    subscribedChannels = savedSubs,
                    subscribedChannelIds = savedSubs.map { it.id }.toSet()
                )
            }
            if (youTubeApi.isConfigured) {
                refreshFromYouTubeApi()
                if (savedSubs.isNotEmpty()) {
                    refreshSubscriptionVideos()
                }
            }
        }
    }

    private fun personalizedSeedQuery(): String? {
        val state = _uiState.value
        val fromSearch = state.searchHistory.firstOrNull()?.takeIf { it.length >= 2 }
        val fromWatch = state.watchInterestTopics.firstOrNull()?.takeIf { it.length >= 2 }
        return fromSearch ?: fromWatch
    }

    private fun extractTopicKeyword(video: VideoItem): String {
        val stopWords = setOf(
            "the", "and", "for", "with", "official", "video", "full", "new", "live",
            "part", "episode", "short", "shorts", "hd", "4k", "how", "why", "what",
            "this", "that", "from", "your", "you", "are", "was", "have", "feat"
        )
        val cleaned = video.title
            .replace(Regex("[^A-Za-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 3 && !stopWords.contains(it.lowercase()) }
            .take(3)
            .joinToString(" ")
        return cleaned.ifBlank { video.channelName }.take(40)
    }

    fun refreshFromYouTubeApi(forceTrending: Boolean = false) {
        if (!youTubeApi.isConfigured) {
            _uiState.update {
                it.copy(
                    isLoadingFeed = false,
                    feedError = "YOUTUBE_API_KEY is not configured."
                )
            }
            return
        }
        searchDebounceJob?.cancel()
        val seed = if (forceTrending) null else personalizedSeedQuery()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFeed = true, feedError = null) }
            val homeRes = if (!seed.isNullOrBlank()) {
                youTubeApi.searchVideosPage(query = seed, pageToken = null)
            } else {
                youTubeApi.fetchTrendingPage(pageToken = null)
            }
            val currentShortsCursor = shortsTopicCursor
            shortsTopicCursor = (shortsTopicCursor + 2) % 8
            val shorts = youTubeApi.fetchMixedShortsPage(topicCursor = currentShortsCursor, pageToken = null)
            val homePage = homeRes.getOrNull()
            val shortsPage = shorts.getOrNull()
            if (homePage != null) {
                feedQueryMode = seed
                feedNextPageToken = homePage.nextPageToken
            }
            if (shortsPage != null) {
                shortsNextPageToken = shortsPage.nextPageToken
            }
            val errorMsg = homeRes.exceptionOrNull()?.message ?: shorts.exceptionOrNull()?.message
            _uiState.update { state ->
                state.copy(
                    isLoadingFeed = false,
                    feedVideos = homePage?.videos ?: state.feedVideos,
                    shortsFeed = shortsPage?.videos ?: state.shortsFeed,
                    personalizedTopic = seed,
                    feedError = if (homePage == null && state.feedVideos.isEmpty()) errorMsg else null,
                    hasMoreVideos = if (homePage != null) !homePage.nextPageToken.isNullOrBlank() else state.hasMoreVideos,
                    hasMoreShorts = true,
                    statusBanner = when {
                        homePage != null && homePage.videos.isNotEmpty() && !seed.isNullOrBlank() -> "Recommended for you: $seed"
                        homePage != null && homePage.videos.isNotEmpty() -> "Feed updated"
                        errorMsg != null -> "Couldn't refresh feed"
                        else -> state.statusBanner
                    }
                )
            }
        }
    }

    fun refreshMixedShorts() {
        if (!youTubeApi.isConfigured) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFeed = true, feedError = null) }
            val cursor = shortsTopicCursor
            shortsTopicCursor = (shortsTopicCursor + 2) % 8
            val res = youTubeApi.fetchMixedShortsPage(topicCursor = cursor, pageToken = null)
            val page = res.getOrNull()
            if (page != null) {
                shortsNextPageToken = page.nextPageToken
            }
            _uiState.update { state ->
                state.copy(
                    isLoadingFeed = false,
                    shortsFeed = page?.videos?.takeIf { it.isNotEmpty() } ?: state.shortsFeed,
                    hasMoreShorts = true,
                    statusBanner = if (page != null && page.videos.isNotEmpty()) "Fresh Shorts loaded" else state.statusBanner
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
                    statusBanner = if (err != null) "Couldn't load more videos" else cur.statusBanner
                )
            }
        }
    }

    fun loadMoreShorts() {
        val state = _uiState.value
        if (!youTubeApi.isConfigured || state.isLoadingMoreShorts || state.isLoadingFeed) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreShorts = true) }
            val cursor = shortsTopicCursor
            val token = shortsNextPageToken
            shortsTopicCursor = (shortsTopicCursor + 1) % 8
            val res = youTubeApi.fetchMixedShortsPage(
                topicCursor = cursor,
                pageToken = if (cursor % 2 == 0) token else null
            )
            val page = res.getOrNull()
            if (page != null) {
                shortsNextPageToken = page.nextPageToken
            }
            _uiState.update { cur ->
                val merged = if (page != null && page.videos.isNotEmpty()) {
                    val seen = cur.shortsFeed.map { it.id }.toHashSet()
                    cur.shortsFeed + page.videos.filter { seen.add(it.id) }.shuffled()
                } else cur.shortsFeed
                cur.copy(
                    shortsFeed = merged,
                    isLoadingMoreShorts = false,
                    hasMoreShorts = true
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
        if (tab == AppTab.SUBSCRIPTIONS && _uiState.value.subscribedChannels.isNotEmpty() && _uiState.value.subscriptionVideos.isEmpty()) {
            refreshSubscriptionVideos()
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
                            statusBanner = if (err != null) "Couldn't load category" else state.statusBanner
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
                            statusBanner = if (err != null) "Search failed" else state.statusBanner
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
        var updatedHistory: List<String> = _uiState.value.searchHistory
        var updatedTopics: List<String> = _uiState.value.watchInterestTopics
        _uiState.update { state ->
            if (trimmed.isNotEmpty() && !state.settings.pauseSearchHistory) {
                updatedHistory = (listOf(trimmed) + state.searchHistory.filterNot { it.equals(trimmed, ignoreCase = true) }).take(20)
                updatedTopics = (listOf(trimmed) + state.watchInterestTopics.filterNot { it.equals(trimmed, ignoreCase = true) }).take(12)
            }
            state.copy(
                searchQuery = trimmed,
                searchHistory = updatedHistory,
                watchInterestTopics = updatedTopics,
                personalizedTopic = trimmed.ifEmpty { state.personalizedTopic }
            )
        }
        if (trimmed.isNotEmpty() && !_uiState.value.settings.pauseSearchHistory) {
            viewModelScope.launch {
                prefsStore.saveSearchHistory(updatedHistory)
                prefsStore.saveWatchInterestTopics(updatedTopics)
            }
        }
        val user = auth?.currentUser
        if (user != null && trimmed.isNotEmpty() && !_uiState.value.settings.pauseSearchHistory) {
            viewModelScope.launch {
                cloudRepo?.addSearchHistory(trimmed)
            }
        }
        if (youTubeApi.isConfigured && trimmed.isNotEmpty()) {
            searchDebounceJob = viewModelScope.launch {
                _uiState.update { it.copy(isLoadingFeed = true, feedError = null) }
                // Search ONLY updates Home search results — never locks or overwrites the diverse Shorts feed!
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
                        statusBanner = if (err != null) "Search failed" else state.statusBanner
                    )
                }
            }
        } else if (trimmed.isEmpty() && youTubeApi.isConfigured) {
            refreshFromYouTubeApi()
        }
    }

    fun removeSearchHistoryItem(query: String) {
        val updated = _uiState.value.searchHistory.filterNot { it.equals(query, ignoreCase = true) }
        _uiState.update { it.copy(searchHistory = updated) }
        viewModelScope.launch { prefsStore.saveSearchHistory(updated) }
    }

    fun clearSearchHistory() {
        _uiState.update { it.copy(searchHistory = emptyList(), personalizedTopic = it.watchInterestTopics.firstOrNull(), statusBanner = "Search history cleared") }
        viewModelScope.launch { prefsStore.saveSearchHistory(emptyList()) }
        if (auth?.currentUser != null) {
            viewModelScope.launch { cloudRepo?.clearSearchHistory() }
        }
    }

    fun clearWatchHistory() {
        _uiState.update { it.copy(watchHistoryIds = emptyList(), watchInterestTopics = emptyList(), personalizedTopic = it.searchHistory.firstOrNull(), statusBanner = "Watch history cleared") }
        viewModelScope.launch {
            prefsStore.saveWatchHistoryIds(emptyList())
            prefsStore.saveWatchInterestTopics(emptyList())
        }
    }

    fun openVideo(video: VideoItem) {
        val topic = extractTopicKeyword(video)
        var savedHistory: List<String> = _uiState.value.watchHistoryIds
        var savedTopics: List<String> = _uiState.value.watchInterestTopics
        _uiState.update { state ->
            if (!state.settings.pauseWatchHistory) {
                savedHistory = (listOf(video.id) + state.watchHistoryIds.filterNot { it == video.id }).take(30)
                savedTopics = (listOf(topic) + state.watchInterestTopics.filterNot { it.equals(topic, ignoreCase = true) }).take(12)
            }
            state.copy(
                activeVideo = video,
                playerExpanded = true,
                watchHistoryIds = savedHistory,
                watchInterestTopics = savedTopics,
                personalizedTopic = if (state.searchHistory.isEmpty() && !state.settings.pauseWatchHistory) topic else state.personalizedTopic,
                relatedVideos = state.feedVideos.filterNot { it.id == video.id }.take(12),
                showSettingsScreen = false,
                showDownloadsSheet = false
            )
        }
        if (!_uiState.value.settings.pauseWatchHistory) {
            viewModelScope.launch {
                prefsStore.saveWatchHistoryIds(savedHistory)
                prefsStore.saveWatchInterestTopics(savedTopics)
            }
        }
        if (auth?.currentUser != null && !_uiState.value.settings.pauseWatchHistory) {
            syncLibraryForVideo(video.id)
        }
        loadCommentsForVideo(video)
        if (youTubeApi.isConfigured && topic.isNotBlank()) {
            viewModelScope.launch {
                val related = youTubeApi.searchVideosPage(query = topic, pageToken = null, maxResults = 10)
                    .getOrNull()?.videos
                    ?.filterNot { it.id == video.id }
                    .orEmpty()
                if (related.isNotEmpty()) {
                    _uiState.update { cur ->
                        if (cur.activeVideo?.id == video.id) cur.copy(relatedVideos = related) else cur
                    }
                }
            }
        }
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
        val list = _uiState.value.feedVideos
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == current.id }
        val next = list[(idx + 1) % list.size]
        openVideo(next)
    }

    fun toggleSubscription(channel: Channel) {
        val currentlySubbed = _uiState.value.subscribedChannelIds.contains(channel.id)
        val nowSubbed = !currentlySubbed
        var updatedChannels: List<Channel> = emptyList()
        _uiState.update { state ->
            updatedChannels = if (nowSubbed) {
                (listOf(channel) + state.subscribedChannels.filterNot { it.id == channel.id })
            } else {
                state.subscribedChannels.filterNot { it.id == channel.id }
            }
            val updatedIds = updatedChannels.map { it.id }.toSet()
            val updatedVideos = if (nowSubbed) {
                state.subscriptionVideos
            } else {
                state.subscriptionVideos.filterNot { it.channelId == channel.id }
            }
            val updatedFilter = if (!nowSubbed && state.selectedChannelFilter == channel.id) null else state.selectedChannelFilter
            state.copy(
                subscribedChannels = updatedChannels,
                subscribedChannelIds = updatedIds,
                subscriptionVideos = updatedVideos,
                selectedChannelFilter = updatedFilter,
                statusBanner = if (nowSubbed) "Subscribed to ${channel.name}" else "Unsubscribed from ${channel.name}"
            )
        }
        viewModelScope.launch {
            prefsStore.saveSubscribedChannels(updatedChannels)
        }
        if (auth?.currentUser != null) {
            viewModelScope.launch {
                cloudRepo?.setSubscription(channel, nowSubbed)
            }
        }
        if (nowSubbed && youTubeApi.isConfigured) {
            viewModelScope.launch {
                val res = youTubeApi.fetchLatestVideosForChannels(listOf(channel), maxPerChannel = 5)
                val fetched = res.getOrNull().orEmpty()
                if (fetched.isNotEmpty()) {
                    _uiState.update { cur ->
                        val seen = cur.subscriptionVideos.map { it.id }.toHashSet()
                        val merged = (fetched.filter { seen.add(it.id) } + cur.subscriptionVideos)
                            .sortedByDescending { it.uploadedAgo }
                        cur.copy(subscriptionVideos = merged)
                    }
                }
            }
        }
    }

    fun refreshSubscriptionVideos() {
        val channels = _uiState.value.subscribedChannels
        if (!youTubeApi.isConfigured || channels.isEmpty()) {
            _uiState.update { it.copy(isLoadingSubscriptions = false, subscriptionVideos = emptyList()) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSubscriptions = true) }
            val res = youTubeApi.fetchLatestVideosForChannels(channels, maxPerChannel = 4)
            val fetched = res.getOrNull()
            _uiState.update { cur ->
                cur.copy(
                    isLoadingSubscriptions = false,
                    subscriptionVideos = fetched ?: cur.subscriptionVideos,
                    statusBanner = if (fetched != null) "Subscriptions updated" else cur.statusBanner
                )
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
