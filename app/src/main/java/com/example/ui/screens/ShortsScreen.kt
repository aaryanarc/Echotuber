package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.util.Log
import android.view.LayoutInflater
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Channel
import com.example.data.DownloadStatus
import com.example.data.VideoCatalog
import com.example.data.VideoItem
import com.example.ui.EchotuberUiState
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.GlassDivider
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.EchoEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlass

@kotlin.OptIn(ExperimentalMaterial3Api::class, UnstableApi::class)
@Composable
fun ShortsScreen(
    uiState: EchotuberUiState,
    onToggleLike: (String) -> Unit,
    onToggleWatchLater: (String) -> Unit,
    onToggleSubscribe: (Channel) -> Unit,
    onDownloadClick: (VideoItem) -> Unit,
    onAddComment: (String, String) -> Unit,
    onLoadMoreShorts: () -> Unit = {},
    onOpenComments: (VideoItem) -> Unit = {},
    onRefreshShorts: () -> Unit = {},
    localUriProvider: (String) -> String?,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val context = LocalContext.current
    val shorts = uiState.shortsFeed

    if (shorts.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 28.dp)
            ) {
                if (uiState.isLoadingFeed) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(30.dp),
                        strokeWidth = 2.5.dp,
                        color = glass.accentSecondary
                    )
                    Text(
                        text = "Loading live YouTube Shorts...",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh Shorts",
                        tint = glass.accentPrimary,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = uiState.feedError ?: "No live Shorts loaded yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    LiquidGlassButton(
                        onClick = onRefreshShorts,
                        accentTint = glass.accentPrimary,
                        strong = true,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        testTag = "shorts_retry_feed_button"
                    ) {
                        Text("Load Shorts", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
            }
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { shorts.size })

    LaunchedEffect(pagerState.currentPage, shorts.size, uiState.hasMoreShorts, uiState.isLoadingMoreShorts) {
        if (uiState.hasMoreShorts && !uiState.isLoadingMoreShorts && pagerState.currentPage >= (shorts.size - 3).coerceAtLeast(0)) {
            onLoadMoreShorts()
        }
    }

    var muted by remember { mutableStateOf(false) }
    var activeCommentsShort by remember { mutableStateOf<VideoItem?>(null) }
    var activeDescriptionShort by remember { mutableStateOf<VideoItem?>(null) }
    var commentDraft by remember { mutableStateOf("") }

    VerticalPager(
        state = pagerState,
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("shorts_vertical_pager")
    ) { page ->
        val item = shorts[page]
        val isActivePage = pagerState.currentPage == page
        val isSettledPage = pagerState.settledPage == page && isActivePage
        var mountYouTubeWebView by remember(item.id, isSettledPage) { mutableStateOf(false) }
        LaunchedEffect(isSettledPage, item.id) {
            if (isSettledPage && item.youtubeVideoId != null) {
                kotlinx.coroutines.delay(180L)
                mountYouTubeWebView = true
            } else {
                mountYouTubeWebView = false
            }
        }
        val channel = VideoCatalog.channelById(item.channelId)
        val isLiked = uiState.likedVideoIds.contains(item.id)
        val isSaved = uiState.watchLaterVideoIds.contains(item.id)
        val isSubbed = uiState.subscribedChannelIds.contains(item.channelId)
        val downloadRecord = uiState.downloads[item.id]
        val commentCount = uiState.comments.count { it.videoId == item.id }
        var isPaused by remember { mutableStateOf(false) }

        val localUri = remember(item.id, downloadRecord?.status) { localUriProvider(item.id) }
        val playDirectMp4 = item.youtubeVideoId == null

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (playDirectMp4) Modifier.clickable { isPaused = !isPaused } else Modifier
                )
        ) {
            // Background Poster Thumbnail (visible until active WebView settles & mounts so zero flash/overlap)
            if (!mountYouTubeWebView || playDirectMp4) {
                if (item.thumbnailUrl != null) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.title,
                        placeholder = painterResource(id = item.thumbnailRes),
                        error = painterResource(id = item.thumbnailRes),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = item.thumbnailRes),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Active looping ExoPlayer only on the current visible page
            var playerError by remember(item.id, localUri) { mutableStateOf(false) }
            if (isActivePage && playDirectMp4) {
                val player = remember(item.id, localUri) {
                    ExoPlayer.Builder(context).build().apply {
                        setMediaItem(MediaItem.fromUri(localUri ?: item.streamUrl))
                        repeatMode = Player.REPEAT_MODE_ONE
                        volume = if (muted) 0f else 1f
                        prepare()
                        playWhenReady = !isPaused
                    }
                }
                LaunchedEffect(muted) { player.volume = if (muted) 0f else 1f }
                LaunchedEffect(isPaused) { player.playWhenReady = !isPaused }
                DisposableEffect(player) {
                    val listener = object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            if (playbackState == Player.STATE_READY) playerError = false
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            Log.w("ShortsPlayer", "Short ${item.id} failed: ${error.errorCodeName}")
                            playerError = true
                        }
                    }
                    player.addListener(listener)
                    onDispose {
                        player.removeListener(listener)
                        player.release()
                    }
                }

                if (!playerError) {
                    AndroidView(
                        factory = { ctx ->
                            (LayoutInflater.from(ctx).inflate(R.layout.echo_texture_player_view, null) as PlayerView).apply {
                                useController = false
                                this.player = player
                            }
                        },
                        update = { view -> view.player = player },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    LiquidGlassButton(
                        onClick = {
                            playerError = false
                            player.prepare()
                            player.playWhenReady = true
                        },
                        accentTint = glass.accentPrimary,
                        strong = true,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        testTag = "shorts_retry_${item.id}",
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Retry video",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Retry", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
            } else if (mountYouTubeWebView && item.youtubeVideoId != null) {
                YouTubeEmbedOrFallback(
                    video = item,
                    ytId = item.youtubeVideoId,
                    isLooping = true,
                    isShort = true,
                    onMinimize = null,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Slim edge scrims only (never covers the center video frame)
            if (playDirectMp4) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.42f),
                                    0.35f to Color.Transparent,
                                    0.72f to Color.Black.copy(alpha = 0.35f),
                                    1.0f to Color.Black.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(210.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )
            }

            // Pause Indicator
            AnimatedVisibility(
                visible = isPaused,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                LiquidGlassSurface(
                    shape = CircleShape,
                    strong = true,
                    elevation = 10.dp
                ) {
                    Box(modifier = Modifier.size(68.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Paused",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }

            // Top floating liquid glass header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassSurface(shape = RoundedCornerShape(50), strong = true) {
                    Text(
                        text = "Echotuber Shorts",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.youtubeVideoId != null) {
                        LiquidGlassIconButton(
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://www.youtube.com/shorts/${item.youtubeVideoId}")
                                )
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    // No browser/YouTube app available
                                }
                            },
                            icon = Icons.Rounded.OpenInNew,
                            contentDescription = "Open Short in YouTube",
                            visualSize = 40.dp,
                            tint = Color.White,
                            testTag = "shorts_open_youtube_button"
                        )
                    }
                    LiquidGlassIconButton(
                        onClick = { muted = !muted },
                        icon = if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = if (muted) "Unmute" else "Mute",
                        visualSize = 40.dp,
                        tint = Color.White,
                        testTag = "shorts_sound_button"
                    )
                }
            }

            // Right-Side Vertical Stack of iOS 26 Liquid Glass Action Buttons
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // LIKE
                ShortGlassActionButton(
                    icon = if (isLiked) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                    label = formatShortCount(item.likesCount + if (isLiked) 1 else 0),
                    accentTint = if (isLiked) glass.accentPrimary else null,
                    contentDescription = "Like short",
                    testTag = "shorts_like_${item.id}",
                    onClick = { onToggleLike(item.id) }
                )

                // COMMENT
                ShortGlassActionButton(
                    icon = Icons.AutoMirrored.Rounded.Comment,
                    label = commentCount.toString(),
                    contentDescription = "Comments",
                    testTag = "shorts_comment_${item.id}",
                    onClick = {
                        activeCommentsShort = item
                        onOpenComments(item)
                    }
                )

                // DESCRIPTION
                ShortGlassActionButton(
                    icon = Icons.Outlined.Description,
                    label = "Info",
                    contentDescription = "Description",
                    testTag = "shorts_description_${item.id}",
                    onClick = { activeDescriptionShort = item }
                )

                // DOWNLOAD OFFLINE
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (downloadRecord?.status == DownloadStatus.DOWNLOADING) {
                        LiquidGlassSurface(shape = CircleShape, strong = true) {
                            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    progress = { downloadRecord.progress.coerceIn(0.08f, 1f) },
                                    modifier = Modifier.size(26.dp),
                                    strokeWidth = 2.5.dp,
                                    color = glass.accentSecondary
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "${(downloadRecord.progress * 100).toInt()}%",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = Color.White
                        )
                    } else {
                        ShortGlassActionButton(
                            icon = if (downloadRecord?.status == DownloadStatus.COMPLETED) Icons.Rounded.DownloadDone else Icons.Outlined.Download,
                            label = if (downloadRecord?.status == DownloadStatus.COMPLETED) "Saved" else "Save",
                            accentTint = if (downloadRecord?.status == DownloadStatus.COMPLETED) EchoEmerald else null,
                            contentDescription = "Download short offline",
                            testTag = "shorts_download_${item.id}",
                            onClick = { onDownloadClick(item) }
                        )
                    }
                }

                // WATCH LATER
                ShortGlassActionButton(
                    icon = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    label = "Later",
                    accentTint = if (isSaved) glass.accentSecondary else null,
                    contentDescription = "Save to watch later",
                    testTag = "shorts_save_${item.id}",
                    onClick = { onToggleWatchLater(item.id) }
                )

                // SHARE
                ShortGlassActionButton(
                    icon = Icons.Outlined.Share,
                    label = "Share",
                    contentDescription = "Share short",
                    testTag = "shorts_share_${item.id}",
                    onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Watch \"${item.title}\" on Echotuber Shorts")
                        }
                        context.startActivity(Intent.createChooser(share, "Share Short"))
                    }
                )
            }

            // Bottom Left Translucent Creator & Description Overlay
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.76f)
                    .padding(start = 16.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChannelAvatar(
                        channel = channel,
                        fallbackName = item.channelName,
                        size = 36.dp,
                        avatarUrl = item.channelAvatarUrl
                    )
                    Text(
                        text = item.channelHandle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (channel != null) {
                        LiquidGlassButton(
                            onClick = { onToggleSubscribe(channel) },
                            accentTint = if (isSubbed) null else glass.accentPrimary,
                            strong = !isSubbed,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            testTag = "shorts_subscribe_${item.id}"
                        ) {
                            Text(
                                text = if (isSubbed) "Subscribed" else "Subscribe",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(color = Color.White, lineHeight = 20.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Tappable Liquid Glass Description Preview Pill
                LiquidGlassSurface(
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.clickable { activeDescriptionShort = item }
                ) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                // Audio chip
                LiquidGlassSurface(shape = RoundedCornerShape(50)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = "Audio",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Original Audio • ${item.channelName}",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    // Comments Frosted Liquid Glass Sheet
    activeCommentsShort?.let { shortItem ->
        val sheetComments = uiState.comments.filter { it.videoId == shortItem.id }
        ModalBottomSheet(
            onDismissRequest = { activeCommentsShort = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = if (glass.isDark) Color(0xF00E1626) else Color(0xF7F2F7FD)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Comments (${sheetComments.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = glass.textPrimary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(if (glass.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))
                        .border(0.85.dp, glass.rimTop.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (commentDraft.isEmpty()) {
                            Text("Add a comment...", style = MaterialTheme.typography.bodyMedium, color = glass.textMuted)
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
                                onAddComment(shortItem.id, commentDraft)
                                commentDraft = ""
                            }
                        },
                        icon = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send comment",
                        visualSize = 36.dp,
                        iconSize = 17.dp,
                        accentTint = if (commentDraft.isNotBlank()) glass.accentSecondary else null,
                        testTag = "shorts_send_comment"
                    )
                }

                val isLoadingComments = uiState.loadingCommentsVideoId == shortItem.id
                if (isLoadingComments && sheetComments.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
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
                } else if (sheetComments.isEmpty()) {
                    Text(
                        text = "No comments yet — start the conversation!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textMuted
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(sheetComments, key = { it.id }) { c ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                ChannelAvatar(
                                    channel = null,
                                    fallbackName = c.author,
                                    size = 32.dp,
                                    avatarUrl = c.authorAvatarUrl
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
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
                                    GlassDivider(Modifier.fillMaxWidth().padding(top = 6.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Description Frosted Liquid Glass Sheet
    activeDescriptionShort?.let { shortItem ->
        ModalBottomSheet(
            onDismissRequest = { activeDescriptionShort = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = if (glass.isDark) Color(0xF00E1626) else Color(0xF7F2F7FD)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Description", style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
                Text(shortItem.title, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LiquidGlassSurface(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text("Views", style = MaterialTheme.typography.labelSmall, color = glass.textMuted)
                            Text(shortItem.viewsLabel, style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                        }
                    }
                    LiquidGlassSurface(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text("Likes", style = MaterialTheme.typography.labelSmall, color = glass.textMuted)
                            Text(formatShortCount(shortItem.likesCount), style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                        }
                    }
                    LiquidGlassSurface(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text("Uploaded", style = MaterialTheme.typography.labelSmall, color = glass.textMuted)
                            Text(shortItem.uploadedAgo, style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                        }
                    }
                }
                LiquidGlassSurface(shape = RoundedCornerShape(18.dp)) {
                    Text(
                        text = shortItem.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textPrimary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Text(
                    text = "Channel: ${shortItem.channelName} (${shortItem.channelHandle})",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textMuted
                )
            }
        }
    }
}

@Composable
private fun ShortGlassActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDescription: String,
    testTag: String,
    accentTint: Color? = null,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        LiquidGlassIconButton(
            onClick = onClick,
            icon = icon,
            contentDescription = contentDescription,
            visualSize = 46.dp,
            iconSize = 22.dp,
            accentTint = accentTint,
            strong = accentTint != null,
            tint = Color.White,
            testTag = testTag
        )
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            color = Color.White
        )
    }
}

private fun formatShortCount(count: Int): String = when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f)
    count >= 1_000 -> String.format("%.0fK", count / 1_000f)
    else -> count.toString()
}
