package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WifiOff
import coil.compose.AsyncImage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppTab
import com.example.data.Channel
import com.example.data.DownloadRecord
import com.example.data.DownloadStatus
import com.example.data.VideoCatalog
import com.example.data.VideoItem
import com.example.ui.theme.EchoEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.OutfitFontFamily

@Composable
fun ChannelAvatar(
    channel: Channel?,
    fallbackName: String,
    size: Dp = 40.dp,
    showUnreadRing: Boolean = false,
    avatarUrl: String? = null,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val accentColor = channel?.let { Color(it.accentHex) } ?: glass.accentSecondary
    val initials = (channel?.name ?: fallbackName)
        .split(" ")
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifEmpty { "E" }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(
                width = if (showUnreadRing) 2.dp else 1.dp,
                brush = if (showUnreadRing) {
                    Brush.linearGradient(listOf(glass.accentSecondary, glass.accentPrimary))
                } else {
                    Brush.linearGradient(listOf(glass.rimTop, accentColor.copy(alpha = 0.55f)))
                },
                shape = CircleShape
            )
            .padding(if (showUnreadRing) 2.dp else 0.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(accentColor.copy(alpha = 0.85f), accentColor.copy(alpha = 0.35f))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = Color.White,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.36f).sp
        )
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = "$fallbackName avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
fun FloatingGlassTopBar(
    searchQuery: String,
    searchActive: Boolean,
    onSearchActiveChange: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onNotificationsClick: () -> Unit,
    hasNotifications: Boolean,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Brand / Logo anchored cleanly on the left corner
        LiquidGlassSurface(
            shape = RoundedCornerShape(50),
            strong = true,
            elevation = 10.dp,
            modifier = Modifier
                .clickable {
                    onSearchActiveChange(false)
                    onSearchQueryChange("")
                }
                .testTag("home_app_logo")
        ) {
            Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                EchotuberLogo(compact = searchActive)
            }
        }

        // Separate Search Bar + Notification Button anchored on the right side
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
            LiquidGlassSurface(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clickable { onSearchActiveChange(true) }
                    .testTag("home_search_bar"),
                shape = RoundedCornerShape(50),
                strong = true,
                elevation = 12.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = if (searchActive) 1.25.dp else 0.9.dp,
                            brush = Brush.linearGradient(
                                colors = if (searchActive) {
                                    listOf(Color.White.copy(alpha = 0.85f), glass.accentSecondary.copy(alpha = 0.8f))
                                } else {
                                    listOf(Color.White.copy(alpha = 0.7f), glass.rimBottom)
                                }
                            ),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search",
                        tint = if (searchActive) glass.accentSecondary else glass.textPrimary.copy(alpha = 0.82f),
                        modifier = Modifier.size(19.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search videos...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = {
                                onSearchActiveChange(true)
                                onSearchQueryChange(it)
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = glass.textPrimary
                            ),
                            cursorBrush = SolidColor(glass.accentSecondary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSearchSubmit(searchQuery) }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_input_field")
                        )
                    }
                    AnimatedVisibility(visible = searchQuery.isNotEmpty() || searchActive, enter = fadeIn(), exit = fadeOut()) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (searchQuery.isNotEmpty()) {
                                        onSearchQueryChange("")
                                    } else {
                                        onSearchActiveChange(false)
                                    }
                                }
                                .testTag("search_clear_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear search",
                                tint = glass.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Box {
                LiquidGlassIconButton(
                    onClick = onNotificationsClick,
                    icon = Icons.Outlined.Notifications,
                    contentDescription = "Notifications",
                    visualSize = 44.dp,
                    iconSize = 20.dp,
                    strong = true,
                    testTag = "notifications_button"
                )
                if (hasNotifications) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-10).dp, y = 10.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(glass.accentPrimary)
                            .border(1.dp, Color.White, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
fun HeroSpotlightCard(
    video: VideoItem,
    downloadRecord: DownloadRecord?,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "hero_scale"
    )

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("hero_spotlight_card"),
        shape = RoundedCornerShape(28.dp),
        elevation = 16.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = glass.accentSecondary),
                    onClick = onPlay
                )
        ) {
            if (video.thumbnailUrl != null) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    placeholder = painterResource(id = video.thumbnailRes),
                    error = painterResource(id = video.thumbnailRes),
                    contentScale = ContentScale.Crop,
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

            // Gradient scrim for crisp glass typography
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = 0.22f),
                                0.45f to Color.Transparent,
                                1.0f to Color(0xFF040710).copy(alpha = 0.92f)
                            )
                        )
                    )
            )

            // Top badges
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(50),
                    accentTint = glass.accentSecondary,
                    elevation = 4.dp
                ) {
                    Text(
                        text = "FEATURED • 4K HDR",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                LiquidGlassSurface(
                    shape = RoundedCornerShape(50),
                    elevation = 2.dp
                ) {
                    Text(
                        text = video.durationLabel,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Bottom title + liquid glass action pills
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        lineHeight = 22.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassButton(
                        onClick = onPlay,
                        accentTint = glass.accentPrimary,
                        strong = true,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        testTag = "hero_play_button"
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play featured video",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Watch Now",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }

                    LiquidGlassButton(
                        onClick = onDownload,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        testTag = "hero_download_button"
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
                                Text(
                                    text = "${(downloadRecord.progress * 100).toInt()}%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    color = Color.White
                                )
                            }
                            DownloadStatus.COMPLETED -> {
                                Icon(
                                    imageVector = Icons.Rounded.DownloadDone,
                                    contentDescription = "Downloaded offline",
                                    tint = EchoEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Offline",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = "Download offline",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Save",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VideoFeedCard(
    video: VideoItem,
    downloadRecord: DownloadRecord?,
    savedWatchLater: Boolean,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onRemoveDownload: () -> Unit,
    onWatchLaterClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val channel = VideoCatalog.channelById(video.channelId)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "card_scale"
    )
    var menuExpanded by remember { mutableStateOf(false) }

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("video_card_${video.id}"),
        shape = RoundedCornerShape(24.dp),
        elevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = glass.accentSecondary),
                    onClick = onClick
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 8.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                if (video.thumbnailUrl != null) {
                    AsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = video.title,
                        placeholder = painterResource(id = video.thumbnailRes),
                        error = painterResource(id = video.thumbnailRes),
                        contentScale = ContentScale.Crop,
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

                // Top-left offline / live indicator
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (video.liveStream) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(glass.accentPrimary)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "● LIVE",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = Color.White
                            )
                        }
                    }
                    if (downloadRecord?.status == DownloadStatus.COMPLETED) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.65f))
                                .border(0.75.dp, EchoEmerald.copy(alpha = 0.8f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Available offline",
                                    tint = EchoEmerald,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "OFFLINE",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    } else if (downloadRecord?.status == DownloadStatus.WAITING_WIFI) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.68f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiOff,
                                    contentDescription = "Waiting for Wi-Fi",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Wi-Fi",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Bottom-right duration pill
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = video.durationLabel,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = Color.White
                    )
                }

                // Thin download progress bar hugging bottom edge of thumbnail
                if (downloadRecord?.status == DownloadStatus.DOWNLOADING) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(downloadRecord.progress.coerceIn(0.04f, 1f))
                                .background(
                                    Brush.horizontalGradient(listOf(glass.accentSecondary, glass.accentPrimary))
                                )
                        )
                    }
                }
            }

            // Metadata row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChannelAvatar(
                    channel = channel,
                    fallbackName = video.channelName,
                    size = 40.dp,
                    showUnreadRing = channel?.hasUnread == true,
                    avatarUrl = video.channelAvatarUrl
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = glass.textPrimary,
                            lineHeight = 20.sp
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = video.channelName,
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (channel?.verified == true) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Verified channel",
                                tint = glass.accentSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = "• ${video.viewsLabel} • ${video.uploadedAgo}",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box {
                    LiquidGlassIconButton(
                        onClick = { menuExpanded = true },
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "More video options",
                        visualSize = 34.dp,
                        iconSize = 18.dp,
                        tint = glass.textMuted,
                        testTag = "video_menu_${video.id}"
                    )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = if (glass.isDark) Color(0xEE141E32) else Color(0xF5FFFFFF)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (downloadRecord?.status == DownloadStatus.COMPLETED) "Remove offline download"
                                    else "Download offline (${video.fileSizeMbLabel})"
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    if (downloadRecord?.status == DownloadStatus.COMPLETED) Icons.Rounded.DownloadDone else Icons.Outlined.Download,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                if (downloadRecord?.status == DownloadStatus.COMPLETED) onRemoveDownload()
                                else onDownloadClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (savedWatchLater) "Remove from Watch Later" else "Save to Watch Later") },
                            leadingIcon = {
                                Icon(
                                    if (savedWatchLater) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onWatchLaterClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Share video link") },
                            onClick = {
                                menuExpanded = false
                                onShareClick()
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Iconic iOS 26 Floating Liquid Glass Bottom Navigation Capsule.
 * Order matches user request strictly:
 * 1. Home (First)
 * 2. Shorts (Right next to Home!)
 * 3. Subscriptions
 * 4. Profile
 */
@Composable
fun FloatingGlassBottomNav(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val tabs = remember { listOf(AppTab.HOME, AppTab.SHORTS, AppTab.SUBSCRIPTIONS, AppTab.PROFILE, AppTab.AI_AGENT) }
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
            shape = RoundedCornerShape(34.dp),
            strong = true,
            elevation = 20.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                val tabWidth = maxWidth / tabs.size
                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "nav_pill_slide"
                )

                // Sliding pure liquid glass active capsule bubble with top meniscus sheen
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = if (glass.isDark) {
                                    listOf(
                                        Color.White.copy(alpha = 0.28f),
                                        glass.pillActiveStart,
                                        glass.pillActiveEnd
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.92f),
                                        glass.pillActiveStart,
                                        glass.pillActiveEnd
                                    )
                                }
                            )
                        )
                        .border(
                            width = 1.1.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(Color.White.copy(alpha = 0.88f), glass.accentSecondary.copy(alpha = 0.42f))
                            ),
                            shape = RoundedCornerShape(28.dp)
                        )
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEach { tab ->
                        val active = tab == selectedTab
                        val icon = when (tab) {
                            AppTab.HOME -> if (active) Icons.Rounded.Home else Icons.Outlined.Home
                            AppTab.SHORTS -> if (active) Icons.Rounded.Bolt else Icons.Outlined.VideoLibrary
                            AppTab.SUBSCRIPTIONS -> if (active) Icons.Rounded.Subscriptions else Icons.Outlined.Subscriptions
                            AppTab.PROFILE -> if (active) Icons.Rounded.AccountCircle else Icons.Outlined.AccountCircle
                            AppTab.AI_AGENT -> if (active) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
                        }
                        val tint = if (active) {
                            if (glass.isDark) Color.White else glass.textPrimary
                        } else {
                            glass.textMuted
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(28.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true, color = glass.accentSecondary),
                                    role = Role.Tab,
                                    onClick = { onSelectTab(tab) }
                                )
                                .testTag("nav_tab_${tab.name.lowercase()}"),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (tab == AppTab.SUBSCRIPTIONS) "Subs" else tab.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Floating Liquid Glass Navigation Rail for expanded/tablet layouts.
 */
@Composable
fun FloatingGlassSideRail(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val tabs = remember { listOf(AppTab.HOME, AppTab.SHORTS, AppTab.SUBSCRIPTIONS, AppTab.PROFILE, AppTab.AI_AGENT) }

    LiquidGlassSurface(
        modifier = modifier
            .padding(14.dp)
            .width(86.dp),
        shape = RoundedCornerShape(30.dp),
        strong = true,
        elevation = 16.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 18.dp, horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EchotuberLogo(compact = true)
            Spacer(Modifier.height(6.dp))
            tabs.forEach { tab ->
                val active = tab == selectedTab
                val icon = when (tab) {
                    AppTab.HOME -> if (active) Icons.Rounded.Home else Icons.Outlined.Home
                    AppTab.SHORTS -> if (active) Icons.Rounded.Bolt else Icons.Outlined.VideoLibrary
                    AppTab.SUBSCRIPTIONS -> if (active) Icons.Rounded.Subscriptions else Icons.Outlined.Subscriptions
                    AppTab.PROFILE -> if (active) Icons.Rounded.AccountCircle else Icons.Outlined.AccountCircle
                    AppTab.AI_AGENT -> if (active) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (active) Brush.linearGradient(listOf(glass.pillActiveStart, glass.pillActiveEnd))
                            else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable { onSelectTab(tab) }
                        .testTag("rail_tab_${tab.name.lowercase()}"),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = if (active) glass.textPrimary else glass.textMuted,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = if (tab == AppTab.SUBSCRIPTIONS) "Subs" else tab.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (active) glass.textPrimary else glass.textMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
