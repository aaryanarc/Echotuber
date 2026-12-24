package com.example

import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.attemptAutoSignIn
import com.example.auth.findActivity
import com.example.data.AppTab
import com.example.data.ThemeMode
import com.example.data.VideoCatalog
import com.example.data.toChannel
import com.example.ui.EchotuberViewModel
import com.example.ui.components.EchotuberSplashOverlay
import com.example.ui.components.FloatingGlassBottomNav
import com.example.ui.components.FloatingGlassSideRail
import com.example.ui.components.FloatingGlassTopBar
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.screens.AiAgentScreen
import com.example.ui.screens.DownloadsSheet
import com.example.ui.screens.FloatingGlassMiniPlayer
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryFilterSheet
import com.example.ui.screens.NotificationsSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShortsScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.rememberEchoPlayer
import com.example.ui.theme.EchotuberTheme
import com.example.ui.theme.LocalLiquidGlass
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val viewModel: EchotuberViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EchotuberApp(
                viewModel = viewModel,
                onRequestPip = { enterPipModeIfSupported() }
            )
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val state = viewModel.uiState.value
        if (state.activeVideo != null && state.settings.pipEnabled && state.activeVideo.youtubeVideoId == null) {
            enterPipModeIfSupported()
        }
    }

    private fun enterPipModeIfSupported() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            try {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            } catch (_: Exception) {
                // Device or window configuration declined PiP
            }
        }
    }
}

@Composable
private fun rememberIsInPipMode(): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val activity = LocalContext.current.findActivity() as? ComponentActivity ?: return false
        var inPip by remember { mutableStateOf(activity.isInPictureInPictureMode) }
        DisposableEffect(activity) {
            val observer = Consumer<PictureInPictureModeChangedInfo> { info ->
                inPip = info.isInPictureInPictureMode
            }
            activity.addOnPictureInPictureModeChangedListener(observer)
            onDispose { activity.removeOnPictureInPictureModeChangedListener(observer) }
        }
        return inPip
    }
    return false
}

@Composable
fun EchotuberApp(
    viewModel: EchotuberViewModel,
    onRequestPip: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (uiState.settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val inPipMode = rememberIsInPipMode()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Silent auto sign-in check with GetGoogleIdOption (separate request, one option per request)
    LaunchedEffect(Unit) {
        val cm = CredentialManager.create(context)
        attemptAutoSignIn(
            context = context,
            credentialManager = cm,
            scope = scope,
            onAuthSuccess = {},
            onUnauthenticated = {}
        )
    }

    // Auto-clear transient liquid glass status pill
    LaunchedEffect(uiState.statusBanner) {
        if (uiState.statusBanner != null) {
            delay(2600L)
            viewModel.consumeStatus()
        }
    }

    EchotuberTheme(darkTheme = darkTheme) {
        val glass = LocalLiquidGlass.current
        var showSplash by remember { mutableStateOf(true) }
        val homeListState = rememberLazyListState()
        val subsListState = rememberLazyListState()
        val profileListState = rememberLazyListState()

        val activeScrollParallax by remember(uiState.selectedTab) {
            derivedStateOf {
                val state = when (uiState.selectedTab) {
                    AppTab.HOME -> homeListState
                    AppTab.SUBSCRIPTIONS -> subsListState
                    AppTab.PROFILE -> profileListState
                    AppTab.SHORTS, AppTab.AI_AGENT -> null
                }
                if (state == null) 0f
                else (state.firstVisibleItemIndex * 240f + state.firstVisibleItemScrollOffset).coerceAtLeast(0f)
            }
        }

        // Single shared Media3 ExoPlayer instance while a direct/offline video is open (full or mini-player)
        val activeVideo = uiState.activeVideo
        var activePlayerError by remember(activeVideo?.id) { mutableStateOf<String?>(null) }
        val activePlayer = if (activeVideo != null && activeVideo.youtubeVideoId == null) {
            val localUri = remember(activeVideo.id, uiState.downloads[activeVideo.id]?.status) {
                viewModel.localVideoUriOrNull(activeVideo.id)
            }
            rememberEchoPlayer(
                video = activeVideo,
                localFileUri = localUri,
                defaultSpeed = uiState.settings.defaultSpeed,
                autoplay = uiState.settings.autoplayEnabled,
                onVideoEnded = { viewModel.playNextVideo() },
                onError = { activePlayerError = it }
            )
        } else null

        Box(modifier = Modifier.fillMaxSize()) {
            LiquidGlassBackdrop(scrollParallaxProvider = { activeScrollParallax }) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isExpanded = maxWidth >= 720.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (isExpanded && !inPipMode && uiState.selectedTab != AppTab.SHORTS) {
                            FloatingGlassSideRail(
                                selectedTab = uiState.selectedTab,
                                onSelectTab = { viewModel.selectTab(it) },
                                modifier = Modifier.statusBarsPadding()
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            val contentWidthMod = if (uiState.selectedTab == AppTab.SHORTS) {
                                Modifier.fillMaxSize()
                            } else {
                                Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 840.dp)
                            }

                            AnimatedContent(
                                targetState = uiState.selectedTab,
                                transitionSpec = {
                                    if (targetState == AppTab.SHORTS || initialState == AppTab.SHORTS) {
                                        EnterTransition.None togetherWith ExitTransition.None
                                    } else {
                                        fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                                            fadeOut(spring(stiffness = Spring.StiffnessMediumLow))
                                    }
                                },
                                modifier = contentWidthMod,
                                label = "tab_transition"
                            ) { tab ->
                                when (tab) {
                                    AppTab.HOME -> HomeScreen(
                                        uiState = uiState,
                                        listState = homeListState,
                                        onCategorySelect = { viewModel.selectCategory(it) },
                                        onVideoClick = { viewModel.openVideo(it) },
                                        onOpenShortsTab = { viewModel.selectTab(AppTab.SHORTS) },
                                        onDownloadClick = { viewModel.downloadVideo(it) },
                                        onRemoveDownload = { viewModel.removeDownload(it) },
                                        onWatchLaterClick = { viewModel.toggleWatchLater(it) },
                                        onSearchHistoryClick = { viewModel.submitSearch(it) },
                                        onRemoveSearchHistory = { viewModel.removeSearchHistoryItem(it) },
                                        onClearSearchHistory = { viewModel.clearSearchHistory() },
                                        onRefreshFeed = { viewModel.refreshFromYouTubeApi() },
                                        onLoadMore = { viewModel.loadMoreVideos() }
                                    )
                                    AppTab.SHORTS -> ShortsScreen(
                                        uiState = uiState,
                                        onToggleLike = { viewModel.toggleLike(it) },
                                        onToggleWatchLater = { viewModel.toggleWatchLater(it) },
                                        onToggleSubscribe = { viewModel.toggleSubscription(it) },
                                        onDownloadClick = { viewModel.downloadVideo(it) },
                                        onAddComment = { videoId, text -> viewModel.addComment(videoId, text) },
                                        onLoadMoreShorts = { viewModel.loadMoreShorts() },
                                        onOpenComments = { viewModel.loadCommentsForVideo(it) },
                                        onRefreshShorts = { viewModel.refreshMixedShorts() },
                                        localUriProvider = { viewModel.localVideoUriOrNull(it) }
                                    )
                                    AppTab.SUBSCRIPTIONS -> SubscriptionsScreen(
                                        uiState = uiState,
                                        listState = subsListState,
                                        onSelectChannelFilter = { viewModel.selectChannelFilter(it) },
                                        onSelectSubFilter = { viewModel.selectSubscriptionSubFilter(it) },
                                        onToggleSubscribe = { viewModel.toggleSubscription(it) },
                                        onRefreshSubscriptions = { viewModel.refreshSubscriptionVideos() },
                                        onVideoClick = { viewModel.openVideo(it) },
                                        onDownloadClick = { viewModel.downloadVideo(it) },
                                        onRemoveDownload = { viewModel.removeDownload(it) },
                                        onWatchLaterClick = { viewModel.toggleWatchLater(it) }
                                    )
                                    AppTab.PROFILE -> ProfileScreen(
                                        uiState = uiState,
                                        listState = profileListState,
                                        onOpenSettings = { viewModel.showSettings(true) },
                                        onOpenDownloads = { viewModel.showDownloads(true) },
                                        onOpenLibrary = { viewModel.showLibrary(it) },
                                        onOpenSearch = {
                                            viewModel.selectTab(AppTab.HOME)
                                            viewModel.setSearchActive(true)
                                        },
                                        onOpenNotifications = { viewModel.showNotifications(true) },
                                        onOpenShortsTab = { viewModel.selectTab(AppTab.SHORTS) },
                                        onPlayVideo = { viewModel.openVideo(it) },
                                        onRefreshApi = { viewModel.refreshFromYouTubeApi() },
                                        onToggleDarkMode = {
                                            val next = if (darkTheme) ThemeMode.LIGHT else ThemeMode.DARK
                                            viewModel.updateSettings { it.copy(themeMode = next) }
                                            viewModel.showStatus("Switched to ${next.label}")
                                        },
                                        onTogglePip = {
                                            val next = !uiState.settings.pipEnabled
                                            viewModel.updateSettings { it.copy(pipEnabled = next) }
                                            viewModel.showStatus(if (next) "PiP enabled" else "PiP disabled")
                                        },
                                        onAuthBusy = { viewModel.setAuthBusy(it) },
                                        onAuthError = { viewModel.setAuthError(it) },
                                        onStatus = { viewModel.showStatus(it) }
                                    )
                                    AppTab.AI_AGENT -> AiAgentScreen()
                                }
                            }

                            // Floating Home Header (Left Logo + Liquid Glass Search Bar)
                            if (uiState.selectedTab == AppTab.HOME && !inPipMode) {
                                FloatingGlassTopBar(
                                    searchQuery = uiState.searchQuery,
                                    searchActive = uiState.searchActive,
                                    onSearchActiveChange = { viewModel.setSearchActive(it) },
                                    onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                                    onSearchSubmit = { viewModel.submitSearch(it) },
                                    onNotificationsClick = { viewModel.showNotifications(true) },
                                    hasNotifications = true,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .widthIn(max = 840.dp)
                                        .statusBarsPadding()
                                )
                            }

                            // Floating Mini-Player hovering above bottom nav capsule
                            if (activeVideo != null && !uiState.playerExpanded && activePlayer != null && !inPipMode) {
                                FloatingGlassMiniPlayer(
                                    video = activeVideo,
                                    player = activePlayer,
                                    onExpand = { viewModel.expandPlayer() },
                                    onClose = { viewModel.closePlayer() },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .widthIn(max = 640.dp)
                                        .padding(bottom = if (isExpanded) 20.dp else 94.dp)
                                )
                            }

                            // Floating Liquid Glass Bottom Navigation Capsule (Home | Shorts | Subs | Profile)
                            if (!isExpanded && !inPipMode) {
                                FloatingGlassBottomNav(
                                    selectedTab = uiState.selectedTab,
                                    onSelectTab = { viewModel.selectTab(it) },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .widthIn(max = 540.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Full-Screen Settings Overlay
            AnimatedVisibility(
                visible = uiState.showSettingsScreen && !inPipMode,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
            ) {
                SettingsScreen(
                    uiState = uiState,
                    onBack = { viewModel.showSettings(false) },
                    onUpdateSettings = { viewModel.updateSettings(it) },
                    onDeleteAllDownloads = { viewModel.clearAllDownloads() },
                    onClearWatchHistory = { viewModel.clearWatchHistory() },
                    onClearSearchHistory = { viewModel.clearSearchHistory() },
                    onOpenDownloads = { viewModel.showDownloads(true) },
                    onStatus = { viewModel.showStatus(it) }
                )
            }

            // Full-Screen Video Player Overlay (rendered without alpha layer so WebView/TextureView frames never go black)
            if (activeVideo != null && (uiState.playerExpanded || inPipMode)) {
                val channel = VideoCatalog.channelById(activeVideo.channelId)
                VideoPlayerScreen(
                    video = activeVideo,
                    player = activePlayer,
                    playbackError = activePlayerError,
                    onRetryPlayback = {
                        activePlayerError = null
                        activePlayer?.let { p ->
                            p.prepare()
                            p.playWhenReady = true
                        }
                    },
                    inPipMode = inPipMode,
                    settings = uiState.settings,
                    isSubscribed = uiState.subscribedChannelIds.contains(activeVideo.channelId),
                    isLiked = uiState.likedVideoIds.contains(activeVideo.id),
                    isDisliked = uiState.dislikedVideoIds.contains(activeVideo.id),
                    isWatchLater = uiState.watchLaterVideoIds.contains(activeVideo.id),
                    downloadRecord = uiState.downloads[activeVideo.id],
                    comments = uiState.comments,
                    loadingComments = uiState.loadingCommentsVideoId == activeVideo.id,
                    upNextVideos = uiState.relatedVideos.ifEmpty { uiState.feedVideos },
                    onMinimize = { viewModel.minimizePlayer() },
                    onEnterPip = {
                        if (uiState.settings.pipEnabled && activeVideo.youtubeVideoId == null) {
                            onRequestPip()
                        } else if (!uiState.settings.pipEnabled) {
                            viewModel.showStatus("Enable Picture-in-Picture in Settings")
                        } else {
                            viewModel.showStatus("PiP supports direct & offline videos")
                        }
                    },
                    onToggleSubscribe = {
                        viewModel.toggleSubscription(channel ?: activeVideo.toChannel())
                    },
                    onToggleLike = { viewModel.toggleLike(activeVideo.id) },
                    onToggleDislike = { viewModel.toggleDislike(activeVideo.id) },
                    onToggleWatchLater = { viewModel.toggleWatchLater(activeVideo.id) },
                    onDownloadClick = {
                        if (activeVideo.youtubeVideoId == null) {
                            viewModel.downloadVideo(activeVideo)
                        } else {
                            viewModel.showStatus("Offline download is for direct streams")
                        }
                    },
                    onRemoveDownload = { viewModel.removeDownload(activeVideo.id) },
                    onAddComment = { viewModel.addComment(activeVideo.id, it) },
                    onSelectVideo = { viewModel.openVideo(it) },
                    onUpdateSettings = { viewModel.updateSettings(it) }
                )
            }

            // Transient Frosted Status Toast Pill
            AnimatedVisibility(
                visible = uiState.statusBanner != null && !inPipMode,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 74.dp, start = 24.dp, end = 24.dp)
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(50),
                    strong = true,
                    accentTint = glass.accentSecondary,
                    elevation = 12.dp
                ) {
                    Text(
                        text = uiState.statusBanner ?: "",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }

            // Modals / Sheets
            if (uiState.showDownloadsSheet) {
                DownloadsSheet(
                    uiState = uiState,
                    onDismiss = { viewModel.showDownloads(false) },
                    onPlayVideo = { viewModel.openVideo(it) },
                    onRemoveDownload = { viewModel.removeDownload(it) },
                    onDeleteAll = { viewModel.clearAllDownloads() }
                )
            }
            if (uiState.showNotificationsSheet) {
                NotificationsSheet(
                    onDismiss = { viewModel.showNotifications(false) },
                    onSelectVideo = { viewModel.openVideo(it) }
                )
            }
            uiState.showLibraryFilter?.let { filter ->
                LibraryFilterSheet(
                    filter = filter,
                    uiState = uiState,
                    onDismiss = { viewModel.showLibrary(null) },
                    onSelectVideo = { viewModel.openVideo(it) }
                )
            }

            if (showSplash && !inPipMode) {
                EchotuberSplashOverlay(onFinished = { showSplash = false })
            }
        }
    }
}
