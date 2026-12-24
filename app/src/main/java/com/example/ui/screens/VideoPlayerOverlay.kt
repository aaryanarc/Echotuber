package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.util.Log
import android.view.View
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.AppSettings
import com.example.data.DownloadRecord
import com.example.data.DownloadStatus
import com.example.data.VideoCatalog
import com.example.data.VideoComment
import com.example.data.VideoItem
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.GlassDivider
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.theme.EchoEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlass
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun rememberEchoPlayer(
    video: VideoItem,
    localFileUri: String?,
    defaultSpeed: Float,
    autoplay: Boolean,
    onVideoEnded: () -> Unit,
    onError: (String?) -> Unit = {}
): ExoPlayer {
    val context = LocalContext.current
    val player = remember(context) {
        ExoPlayer.Builder(context).build()
    }

    LaunchedEffect(video.id, localFileUri) {
        onError(null)
        val targetUri = localFileUri ?: video.streamUrl
        player.setMediaItem(MediaItem.fromUri(targetUri))
        player.playbackParameters = PlaybackParameters(defaultSpeed)
        player.prepare()
        player.playWhenReady = true
    }

    LaunchedEffect(defaultSpeed) {
        player.playbackParameters = PlaybackParameters(defaultSpeed)
    }

    DisposableEffect(player, autoplay) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    onError(null)
                } else if (playbackState == Player.STATE_ENDED && autoplay) {
                    onVideoEnded()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.w("EchoPlayer", "Playback failed for ${video.id}: ${error.errorCodeName} - ${error.message}")
                onError("Unable to stream this video right now.")
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    return player
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoPlayerScreen(
    video: VideoItem,
    player: ExoPlayer?,
    playbackError: String? = null,
    onRetryPlayback: () -> Unit = {},
    inPipMode: Boolean,
    settings: AppSettings,
    isSubscribed: Boolean,
    isLiked: Boolean,
    isDisliked: Boolean,
    isWatchLater: Boolean,
    downloadRecord: DownloadRecord?,
    comments: List<VideoComment>,
    loadingComments: Boolean = false,
    upNextVideos: List<VideoItem> = VideoCatalog.videos,
    onMinimize: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleDislike: () -> Unit,
    onToggleWatchLater: () -> Unit,
    onDownloadClick: () -> Unit,
    onRemoveDownload: () -> Unit,
    onAddComment: (String) -> Unit,
    onSelectVideo: (VideoItem) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val glass = LocalLiquidGlass.current
    val context = LocalContext.current
    val channel = VideoCatalog.channelById(video.channelId)
    val isYouTubeEmbed = video.youtubeVideoId != null

    var showControls by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(player?.isPlaying == true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(1L) }
    var playbackSpeed by remember { mutableFloatStateOf(settings.defaultSpeed) }
    var selectedQuality by remember { mutableStateOf("Auto (1080p)") }
    var showPlayerSettingsSheet by remember { mutableStateOf(false) }
    var seekFeedbackText by remember { mutableStateOf<String?>(null) }
    var commentDraft by remember { mutableStateOf("") }
    var showAllComments by remember(video.id) { mutableStateOf(false) }

    BackHandler(enabled = !inPipMode) { onMinimize() }

    LaunchedEffect(player) {
        if (player == null) {
            isPlaying = false
            positionMs = 0L
            durationMs = 1L
            return@LaunchedEffect
        }
        while (true) {
            val playingNow = player.isPlaying
            val pos = player.currentPosition.coerceAtLeast(0L)
            val dur = player.duration.takeIf { it > 0L } ?: 1L
            if (isPlaying != playingNow) isPlaying = playingNow
            if (positionMs != pos) positionMs = pos
            if (durationMs != dur) durationMs = dur
            delay(if (playingNow) 400L else 800L)
        }
    }

    LaunchedEffect(showControls, isPlaying, playbackError) {
        if (showControls && isPlaying && playbackError == null && !isYouTubeEmbed) {
            delay(3600L)
            showControls = false
        }
    }

    LaunchedEffect(seekFeedbackText) {
        if (seekFeedbackText != null) {
            delay(750L)
            seekFeedbackText = null
        }
    }

    // In Picture-in-Picture mode, render strictly the clean video surface with zero chrome
    if (inPipMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (player != null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            this.player = player
                        }
                    },
                    update = { view -> view.player = player },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = video.thumbnailRes),
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        return
    }

    val currentCaption = remember(positionMs, video, settings.captionsEnabled) {
        if (!settings.captionsEnabled || video.sampleCaptions.isEmpty()) null
        else {
            val idx = ((positionMs / 3500L).toInt()) % video.sampleCaptions.size
            video.sampleCaptions[idx]
        }
    }

    val videoComments = remember(comments, video.id) {
        comments.filter { it.videoId == video.id }
    }
    val upNext = remember(video.id, upNextVideos) {
        upNextVideos.ifEmpty { VideoCatalog.videos }.filterNot { it.id == video.id }.take(14)
    }

    LiquidGlassBackdrop(scrollParallax = 0f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Video Viewport Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
                    .then(
                        if (!isYouTubeEmbed && player != null) {
                            Modifier.pointerInput(settings.doubleTapSeconds, player) {
                                detectTapGestures(
                                    onTap = { showControls = !showControls },
                                    onDoubleTap = { offset ->
                                        val deltaMs = settings.doubleTapSeconds * 1000L
                                        if (offset.x < size.width / 2f) {
                                            player.seekTo((player.currentPosition - deltaMs).coerceAtLeast(0L))
                                            seekFeedbackText = "−${settings.doubleTapSeconds}s"
                                        } else {
                                            player.seekTo((player.currentPosition + deltaMs).coerceAtMost(durationMs))
                                            seekFeedbackText = "+${settings.doubleTapSeconds}s"
                                        }
                                        showControls = true
                                    }
                                )
                            }
                        } else Modifier
                    )
            ) {
                if (video.youtubeVideoId != null) {
                    YouTubeEmbedOrFallback(
                        video = video,
                        ytId = video.youtubeVideoId,
                        onMinimize = onMinimize
                    )
                } else if (player != null) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                this.player = player
                            }
                        },
                        update = { view -> view.player = player },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Graceful playback error overlay with Retry
                if (!isYouTubeEmbed && playbackError != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.8f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = video.thumbnailRes),
                            contentDescription = video.title,
                            contentScale = ContentScale.Crop,
                            alpha = 0.35f,
                            modifier = Modifier.fillMaxSize()
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Playback error",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = playbackError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            LiquidGlassButton(
                                onClick = onRetryPlayback,
                                accentTint = glass.accentPrimary,
                                strong = true,
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                                testTag = "player_retry_button"
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Retry playback",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Retry", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                        LiquidGlassIconButton(
                            onClick = onMinimize,
                            icon = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Minimize player",
                            visualSize = 36.dp,
                            tint = Color.White,
                            testTag = "player_minimize_button_error",
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        )
                    }
                }

                // Synced Captions Overlay
                if (currentCaption != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 24.dp, vertical = if (showControls) 56.dp else 14.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = currentCaption,
                            color = Color.White,
                            fontSize = settings.captionSize.scaleSp.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Double-tap seek feedback pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = seekFeedbackText != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(50),
                        strong = true,
                        elevation = 8.dp
                    ) {
                        Text(
                            text = seekFeedbackText ?: "",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                        )
                    }
                }

                // Translucent Liquid Glass Controls Overlay (only for direct ExoPlayer streams)
                androidx.compose.animation.AnimatedVisibility(
                    visible = showControls && !isYouTubeEmbed && player != null && playbackError == null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.58f),
                                        Color.Black.copy(alpha = 0.18f),
                                        Color.Black.copy(alpha = 0.72f)
                                    )
                                )
                            )
                    ) {
                        // Top bar inside player
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassIconButton(
                                onClick = onMinimize,
                                icon = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Minimize player",
                                visualSize = 36.dp,
                                tint = Color.White,
                                testTag = "player_minimize_button"
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                LiquidGlassIconButton(
                                    onClick = {
                                        onUpdateSettings { it.copy(captionsEnabled = !it.captionsEnabled) }
                                    },
                                    icon = if (settings.captionsEnabled) Icons.Rounded.ClosedCaption else Icons.Outlined.ClosedCaption,
                                    contentDescription = "Toggle captions",
                                    visualSize = 36.dp,
                                    tint = if (settings.captionsEnabled) glass.accentSecondary else Color.White,
                                    testTag = "player_cc_button"
                                )
                                LiquidGlassIconButton(
                                    onClick = onEnterPip,
                                    icon = Icons.Rounded.PictureInPictureAlt,
                                    contentDescription = "Enter Picture in Picture",
                                    visualSize = 36.dp,
                                    tint = Color.White,
                                    testTag = "player_pip_button"
                                )
                                LiquidGlassIconButton(
                                    onClick = { showPlayerSettingsSheet = true },
                                    icon = Icons.Rounded.Settings,
                                    contentDescription = "Playback settings",
                                    visualSize = 36.dp,
                                    tint = Color.White,
                                    testTag = "player_settings_button"
                                )
                            }
                        }

                        // Center transport pills
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassIconButton(
                                onClick = {
                                    player?.let { it.seekTo((it.currentPosition - settings.doubleTapSeconds * 1000L).coerceAtLeast(0L)) }
                                },
                                icon = Icons.Rounded.FastRewind,
                                contentDescription = "Rewind",
                                visualSize = 44.dp,
                                tint = Color.White,
                                testTag = "player_rewind_button"
                            )
                            LiquidGlassIconButton(
                                onClick = {
                                    player?.let {
                                        if (it.isPlaying) it.pause() else it.play()
                                        isPlaying = !isPlaying
                                    }
                                },
                                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                visualSize = 56.dp,
                                iconSize = 30.dp,
                                accentTint = glass.accentPrimary,
                                strong = true,
                                tint = Color.White,
                                testTag = "player_play_pause_button"
                            )
                            LiquidGlassIconButton(
                                onClick = {
                                    player?.let { it.seekTo((it.currentPosition + settings.doubleTapSeconds * 1000L).coerceAtMost(durationMs)) }
                                },
                                icon = Icons.Rounded.FastForward,
                                contentDescription = "Fast forward",
                                visualSize = 44.dp,
                                tint = Color.White,
                                testTag = "player_forward_button"
                            )
                        }

                        // Bottom scrubber & time readout
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${formatDuration(positionMs)} / ${formatDuration(durationMs)}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = if (downloadRecord?.status == DownloadStatus.COMPLETED) "OFFLINE • ${playbackSpeed}x"
                                    else "${playbackSpeed}x • $selectedQuality",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = if (downloadRecord?.status == DownloadStatus.COMPLETED) EchoEmerald else Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Slider(
                                value = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
                                onValueChange = { frac ->
                                    player?.seekTo((frac * durationMs).toLong())
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = glass.accentSecondary,
                                    activeTrackColor = glass.accentPrimary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.30f)
                                ),
                                modifier = Modifier.height(28.dp)
                            )
                        }
                    }
                }
            }

            // Scrollable metadata, actions, comments, and queue
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = glass.textPrimary
                            )
                        )
                        Text(
                            text = "${video.viewsLabel} • ${video.uploadedAgo} • ${video.category}",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textMuted
                        )
                    }
                }

                // Channel & Subscribe row inside frosted glass card
                item {
                    LiquidGlassSurface(shape = RoundedCornerShape(22.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ChannelAvatar(channel = channel, fallbackName = video.channelName, size = 42.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = video.channelName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = glass.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "Verified",
                                        tint = glass.accentSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = channel?.subscriberCountLabel ?: "Creator",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textMuted
                                )
                            }
                            LiquidGlassButton(
                                onClick = onToggleSubscribe,
                                accentTint = if (isSubscribed) null else glass.accentPrimary,
                                strong = !isSubscribed,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                testTag = "player_subscribe_button"
                            ) {
                                Text(
                                    text = if (isSubscribed) "Subscribed" else "Subscribe",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = if (isSubscribed) glass.textPrimary else Color.White
                                )
                            }
                        }
                    }
                }

                // Horizontal Liquid Glass Action Pills
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            LiquidGlassButton(
                                onClick = onToggleLike,
                                accentTint = if (isLiked) glass.accentSecondary else null,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                testTag = "player_like_button"
                            ) {
                                Icon(
                                    imageVector = if (isLiked) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                                    contentDescription = "Like video",
                                    tint = if (isLiked) Color.White else glass.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = formatCompactCount(video.likesCount + if (isLiked) 1 else 0),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    color = if (isLiked) Color.White else glass.textPrimary
                                )
                            }
                        }
                        item {
                            LiquidGlassButton(
                                onClick = onToggleDislike,
                                accentTint = if (isDisliked) glass.accentPrimary else null,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                testTag = "player_dislike_button"
                            ) {
                                Icon(
                                    imageVector = if (isDisliked) Icons.Rounded.ThumbDown else Icons.Outlined.ThumbDown,
                                    contentDescription = "Dislike video",
                                    tint = if (isDisliked) Color.White else glass.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        item {
                            LiquidGlassButton(
                                onClick = {
                                    if (downloadRecord?.status == DownloadStatus.COMPLETED) onRemoveDownload()
                                    else onDownloadClick()
                                },
                                accentTint = if (downloadRecord?.status == DownloadStatus.COMPLETED) EchoEmerald else null,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                testTag = "player_download_button"
                            ) {
                                when (downloadRecord?.status) {
                                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                                        CircularProgressIndicator(
                                            progress = { downloadRecord.progress.coerceIn(0.08f, 1f) },
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = glass.accentSecondary
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("${(downloadRecord.progress * 100).toInt()}%", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp)
                                    }
                                    DownloadStatus.COMPLETED -> {
                                        Icon(Icons.Rounded.DownloadDone, contentDescription = "Downloaded", tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Offline", style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), color = Color.White)
                                    }
                                    else -> {
                                        Icon(Icons.Outlined.Download, contentDescription = "Download", modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Download", style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp))
                                    }
                                }
                            }
                        }
                        item {
                            LiquidGlassButton(
                                onClick = onToggleWatchLater,
                                accentTint = if (isWatchLater) glass.accentSecondary else null,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                testTag = "player_save_button"
                            ) {
                                Icon(
                                    imageVector = if (isWatchLater) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = "Watch later",
                                    tint = if (isWatchLater) Color.White else glass.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isWatchLater) "Saved" else "Save",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = if (isWatchLater) Color.White else glass.textPrimary
                                )
                            }
                        }
                        item {
                            LiquidGlassButton(
                                onClick = onEnterPip,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                testTag = "player_pip_pill"
                            ) {
                                Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "PiP", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("PiP", style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp))
                            }
                        }
                        item {
                            LiquidGlassButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Watch \"${video.title}\" on Echotuber")
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share video"))
                                },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                testTag = "player_share_button"
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = "Share", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share", style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp))
                            }
                        }
                    }
                }

                // Description glass panel
                item {
                    LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                        Text(
                            text = video.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textMuted,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                // Comments section
                item {
                    LiquidGlassSurface(shape = RoundedCornerShape(22.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Comments (${videoComments.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(50))
                                    .background(if (glass.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))
                                    .border(0.75.dp, glass.rimTop.copy(alpha = 0.45f), RoundedCornerShape(50))
                                    .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    if (commentDraft.isEmpty()) {
                                        Text(
                                            text = "Add a comment...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = glass.textMuted
                                        )
                                    }
                                    BasicTextField(
                                        value = commentDraft,
                                        onValueChange = { commentDraft = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = glass.textPrimary),
                                        cursorBrush = SolidColor(glass.accentSecondary),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                LiquidGlassIconButton(
                                    onClick = {
                                        if (commentDraft.isNotBlank()) {
                                            onAddComment(commentDraft)
                                            commentDraft = ""
                                        }
                                    },
                                    icon = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Post comment",
                                    visualSize = 34.dp,
                                    iconSize = 17.dp,
                                    accentTint = if (commentDraft.isNotBlank()) glass.accentSecondary else null,
                                    testTag = "post_comment_button"
                                )
                            }

                            if (loadingComments && videoComments.isEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = glass.accentSecondary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Loading YouTube comments...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = glass.textMuted
                                    )
                                }
                            } else if (videoComments.isEmpty()) {
                                Text(
                                    text = "No comments yet — be the first to comment!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textMuted
                                )
                            } else {
                                val displayed = if (showAllComments) videoComments else videoComments.take(6)
                                displayed.forEach { c ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${c.author} • ${c.timeAgo}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = glass.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (c.likes > 0) {
                                                Text(
                                                    text = "👍 ${c.likes}",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 10.sp,
                                                    color = glass.textMuted
                                                )
                                            }
                                        }
                                        Text(
                                            text = c.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = glass.textPrimary
                                        )
                                    }
                                    GlassDivider(Modifier.fillMaxWidth())
                                }
                                if (videoComments.size > 6) {
                                    LiquidGlassButton(
                                        onClick = { showAllComments = !showAllComments },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        testTag = "toggle_all_comments"
                                    ) {
                                        Text(
                                            text = if (showAllComments) "Show fewer comments" else "Show all ${videoComments.size} comments",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = glass.accentSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Up Next Queue
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Up Next",
                            style = MaterialTheme.typography.titleLarge,
                            color = glass.textPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Autoplay",
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.textMuted
                            )
                            LiquidGlassSwitch(
                                checked = settings.autoplayEnabled,
                                onCheckedChange = { enabled -> onUpdateSettings { it.copy(autoplayEnabled = enabled) } }
                            )
                        }
                    }
                }

                items(upNext, key = { it.id }) { nextVideo ->
                    LiquidGlassSurface(shape = RoundedCornerShape(18.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectVideo(nextVideo) }
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (nextVideo.thumbnailUrl != null) {
                                AsyncImage(
                                    model = nextVideo.thumbnailUrl,
                                    contentDescription = nextVideo.title,
                                    placeholder = painterResource(id = nextVideo.thumbnailRes),
                                    error = painterResource(id = nextVideo.thumbnailRes),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(126.dp)
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = nextVideo.thumbnailRes),
                                    contentDescription = nextVideo.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(126.dp)
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = nextVideo.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = glass.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${nextVideo.channelName} • ${nextVideo.durationLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPlayerSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPlayerSettingsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = if (glass.isDark) Color(0xF00E1626) else Color(0xF7F2F7FD)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Playback Options", style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)

                Text("Quality", style = MaterialTheme.typography.labelLarge, color = glass.textMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Auto (1080p)", "1080p HD", "720p", "480p", "360p")) { q ->
                        LiquidGlassChip(
                            label = q,
                            selected = selectedQuality == q,
                            onClick = { selectedQuality = q }
                        )
                    }
                }

                Text("Playback Speed", style = MaterialTheme.typography.labelLarge, color = glass.textMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { spd ->
                        LiquidGlassChip(
                            label = "${spd}x",
                            selected = playbackSpeed == spd,
                            onClick = {
                                playbackSpeed = spd
                                player?.playbackParameters = PlaybackParameters(spd)
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Captions (CC)", style = MaterialTheme.typography.bodyLarge, color = glass.textPrimary)
                    LiquidGlassSwitch(
                        checked = settings.captionsEnabled,
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(captionsEnabled = enabled) } }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Picture-in-Picture (PiP)", style = MaterialTheme.typography.bodyLarge, color = glass.textPrimary)
                    LiquidGlassSwitch(
                        checked = settings.pipEnabled,
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(pipEnabled = enabled) } }
                    )
                }
            }
        }
    }
}

/**
 * YouTube IFrame embed WebView configured with an HTTPS package-name baseUrl/Referer
 * (fixes YouTube Error 153 / "Watch on YouTube") plus safe renderer-crash & error recovery.
 */
@Composable
internal fun YouTubeEmbedOrFallback(
    video: VideoItem,
    ytId: String,
    onMinimize: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val context = LocalContext.current
    var embedFailed by remember(ytId) { mutableStateOf(false) }
    var retryKey by remember(ytId) { mutableStateOf(0) }
    var webViewRef by remember(ytId, retryKey) { mutableStateOf<WebView?>(null) }
    val packageOrigin = remember(context) { "https://${context.packageName}" }
    val embedHtml = remember(ytId, packageOrigin) {
        val safeId = ytId.replace(Regex("[^a-zA-Z0-9_\\-]"), "")
        """
        <!DOCTYPE html>
        <html>
          <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
            <meta name="referrer" content="strict-origin-when-cross-origin">
            <style>
              html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
              iframe { width: 100%; height: 100%; border: 0; display: block; }
            </style>
          </head>
          <body>
            <iframe
              src="https://www.youtube.com/embed/$safeId?autoplay=1&playsinline=1&rel=0&modestbranding=1&origin=$packageOrigin"
              title="Echotuber Player"
              allow="autoplay; encrypted-media; picture-in-picture; fullscreen"
              referrerpolicy="strict-origin-when-cross-origin"
              allowfullscreen>
            </iframe>
          </body>
        </html>
        """.trimIndent()
    }

    DisposableEffect(ytId, retryKey) {
        onDispose {
            webViewRef?.let { wv ->
                try {
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.removeAllViews()
                    wv.destroy()
                } catch (_: Exception) {
                    // Already torn down by renderer crash
                }
            }
            webViewRef = null
        }
    }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        if (!embedFailed) {
            key(ytId, retryKey) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(android.graphics.Color.BLACK)
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            this.settings.javaScriptEnabled = true
                            this.settings.domStorageEnabled = true
                            this.settings.allowFileAccess = false
                            this.settings.allowContentAccess = false
                            this.settings.mediaPlaybackRequiresUserGesture = false
                            this.settings.useWideViewPort = true
                            this.settings.loadWithOverviewMode = true
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    val code = error?.errorCode ?: return
                                    if (request?.isForMainFrame == true &&
                                        (code == ERROR_HOST_LOOKUP || code == ERROR_CONNECT || code == ERROR_TIMEOUT)
                                    ) {
                                        Log.w("YouTubeEmbed", "Main frame network error ($code) for $ytId")
                                        embedFailed = true
                                    }
                                }

                                override fun onRenderProcessGone(
                                    view: WebView?,
                                    detail: RenderProcessGoneDetail?
                                ): Boolean {
                                    Log.w("YouTubeEmbed", "WebView renderer gone for $ytId; falling back cleanly")
                                    embedFailed = true
                                    webViewRef = null
                                    return true
                                }
                            }
                            loadDataWithBaseURL(
                                "$packageOrigin/",
                                embedHtml,
                                "text/html",
                                "UTF-8",
                                null
                            )
                            webViewRef = this
                        }
                    },
                    update = { },
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                if (video.thumbnailUrl != null) {
                    AsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = video.title,
                        placeholder = painterResource(id = video.thumbnailRes),
                        error = painterResource(id = video.thumbnailRes),
                        contentScale = ContentScale.Crop,
                        alpha = 0.4f,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = video.thumbnailRes),
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        alpha = 0.4f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = "Couldn't load embedded player",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassButton(
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://www.youtube.com/watch?v=$ytId")
                                )
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    // No browser/YouTube app available
                                }
                            },
                            accentTint = glass.accentPrimary,
                            strong = true,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            testTag = "youtube_open_external_button"
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = "Open in YouTube",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Open in YouTube", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                        LiquidGlassButton(
                            onClick = {
                                embedFailed = false
                                retryKey += 1
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            testTag = "youtube_retry_embed_button"
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Retry embed",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Retry", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }
                }
            }
        }

        // Always keep a liquid glass minimize button accessible over the YouTube viewport
        if (onMinimize != null) {
            LiquidGlassIconButton(
                onClick = onMinimize,
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Minimize player",
                visualSize = 36.dp,
                tint = Color.White,
                testTag = "player_minimize_button_yt",
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            )
        }
    }
}

/**
 * Floating iOS 26 Liquid Glass Mini-Player hovering smoothly above the bottom nav capsule.
 */
@Composable
fun FloatingGlassMiniPlayer(
    video: VideoItem,
    player: ExoPlayer,
    onExpand: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    var isPlaying by remember { mutableStateOf(player.isPlaying) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(player) {
        while (true) {
            isPlaying = player.isPlaying
            val dur = player.duration.takeIf { it > 0L } ?: 1L
            progress = (player.currentPosition.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            delay(300L)
        }
    }

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(22.dp),
        strong = true,
        elevation = 16.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onExpand)
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = video.thumbnailRes),
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(74.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = glass.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = video.channelName,
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textMuted,
                        maxLines = 1
                    )
                }
                LiquidGlassIconButton(
                    onClick = {
                        if (player.isPlaying) player.pause() else player.play()
                        isPlaying = !isPlaying
                    },
                    icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    visualSize = 36.dp,
                    iconSize = 20.dp,
                    testTag = "mini_player_play_pause"
                )
                LiquidGlassIconButton(
                    onClick = onClose,
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close mini player",
                    visualSize = 34.dp,
                    iconSize = 18.dp,
                    tint = glass.textMuted,
                    testTag = "mini_player_close"
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(glass.hairline)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.5.dp)
                        .background(Brush.horizontalGradient(listOf(glass.accentSecondary, glass.accentPrimary)))
                )
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format("%02d:%02d", min, sec)
}

private fun formatCompactCount(count: Int): String = when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f)
    count >= 1_000 -> String.format("%.1fK", count / 1_000f)
    else -> count.toString()
}
