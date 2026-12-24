package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.VideoCatalog
import com.example.data.VideoItem
import com.example.ui.EchotuberUiState
import com.example.ui.components.HeroSpotlightCard
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.VideoFeedCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: EchotuberUiState,
    listState: LazyListState,
    onCategorySelect: (String) -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onOpenShortsTab: () -> Unit,
    onDownloadClick: (VideoItem) -> Unit,
    onRemoveDownload: (String) -> Unit,
    onWatchLaterClick: (String) -> Unit,
    onSearchHistoryClick: (String) -> Unit,
    onRemoveSearchHistory: (String) -> Unit = {},
    onClearSearchHistory: () -> Unit = {},
    onRefreshFeed: () -> Unit,
    onLoadMore: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val context = LocalContext.current

    val filteredVideos = remember(uiState.feedVideos, uiState.selectedCategory, uiState.searchQuery) {
        val q = uiState.searchQuery.trim()
        uiState.feedVideos.filter { video ->
            val matchesCategory = uiState.selectedCategory == "All" ||
                video.youtubeVideoId != null ||
                video.category.equals(uiState.selectedCategory, ignoreCase = true) ||
                (uiState.selectedCategory == "Live" && video.liveStream)
            val matchesQuery = q.isEmpty() ||
                video.youtubeVideoId != null ||
                video.title.contains(q, ignoreCase = true) ||
                video.channelName.contains(q, ignoreCase = true) ||
                video.category.contains(q, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }

    LaunchedEffect(listState, uiState.hasMoreVideos, uiState.isLoadingMoreVideos, uiState.isLoadingFeed) {
        snapshotFlow {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible to layout.totalItemsCount
        }.collect { (lastVisible, total) ->
            if (uiState.hasMoreVideos && !uiState.isLoadingMoreVideos && !uiState.isLoadingFeed &&
                total > 0 && lastVisible >= total - 3
            ) {
                onLoadMore()
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isLoadingFeed,
        onRefresh = onRefreshFeed,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_video_list"),
            contentPadding = PaddingValues(top = 104.dp, bottom = 160.dp, start = 14.dp, end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // Search history quick suggestions while searching (with individual remove & Clear all)
        if (uiState.searchActive && uiState.searchHistory.isNotEmpty() && uiState.searchQuery.isEmpty()) {
            item(key = "search_suggestions") {
                LiquidGlassSurface(shape = RoundedCornerShape(22.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Search History",
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.textMuted
                            )
                            Text(
                                text = "Clear all",
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.accentPrimary,
                                modifier = Modifier
                                    .clickable { onClearSearchHistory() }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                    .testTag("clear_search_history_button")
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.searchHistory.take(10), key = { it }) { query ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    LiquidGlassChip(
                                        label = query,
                                        selected = false,
                                        leadingIcon = Icons.Outlined.History,
                                        onClick = { onSearchHistoryClick(query) }
                                    )
                                    Text(
                                        text = "×",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = glass.textMuted,
                                        modifier = Modifier
                                            .clickable { onRemoveSearchHistory(query) }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Personalized "For You" banner driven by search & watch history
        if (uiState.searchQuery.isBlank() && uiState.selectedCategory == "All" && !uiState.personalizedTopic.isNullOrBlank()) {
            item(key = "for_you_banner") {
                LiquidGlassSurface(shape = RoundedCornerShape(18.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "For you • Based on \"${uiState.personalizedTopic}\"",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Refresh",
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.accentSecondary,
                            modifier = Modifier
                                .clickable { onRefreshFeed() }
                                .padding(start = 10.dp)
                        )
                    }
                }
            }
        }

        // Category Filter Liquid Glass Chips
        item(key = "category_chips") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(VideoCatalog.categories, key = { it }) { category ->
                        LiquidGlassChip(
                            label = category,
                            selected = uiState.selectedCategory == category,
                            onClick = { onCategorySelect(category) },
                            testTag = "category_chip_${category.lowercase()}"
                        )
                    }
                }
                if (uiState.youtubeApiConfigured) {
                    LiquidGlassIconButton(
                        onClick = onRefreshFeed,
                        icon = Icons.Outlined.Refresh,
                        contentDescription = "Refresh YouTube feed",
                        visualSize = 36.dp,
                        iconSize = 18.dp,
                        testTag = "refresh_youtube_feed"
                    )
                }
            }
        }

        // Loading indicator when fetching live YouTube v3 feed
        item(key = "loading_indicator") {
            AnimatedVisibility(visible = uiState.isLoadingFeed, enter = fadeIn(), exit = fadeOut()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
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
                        text = "Loading YouTube Data API v3...",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textMuted
                    )
                }
            }
        }

        // Featured Hero Spotlight Card (only on unfiltered Home feed)
        if (uiState.selectedCategory == "All" && uiState.searchQuery.isBlank() && filteredVideos.isNotEmpty()) {
            val spotlight = filteredVideos.first()
            item(key = "hero_${spotlight.id}") {
                HeroSpotlightCard(
                    video = spotlight,
                    downloadRecord = uiState.downloads[spotlight.id],
                    onPlay = { onVideoClick(spotlight) },
                    onDownload = { onDownloadClick(spotlight) }
                )
            }
        }

        // Shorts Shelf right on Home with quick entry into full-screen liquid glass Shorts
        if (uiState.searchQuery.isBlank() && uiState.shortsFeed.isNotEmpty()) {
            item(key = "home_shorts_shelf") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "Shorts",
                                tint = glass.accentPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Shorts",
                                style = MaterialTheme.typography.titleLarge,
                                color = glass.textPrimary
                            )
                        }
                        LiquidGlassButton(
                            onClick = onOpenShortsTab,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            testTag = "home_shorts_view_all"
                        ) {
                            Text(
                                text = "Open Feed",
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.accentSecondary
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(uiState.shortsFeed, key = { it.id }) { shortItem ->
                            LiquidGlassSurface(
                                modifier = Modifier
                                    .width(136.dp)
                                    .aspectRatio(9f / 15f)
                                    .clickable { onOpenShortsTab() }
                                    .testTag("home_short_card_${shortItem.id}"),
                                shape = RoundedCornerShape(20.dp),
                                elevation = 8.dp
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    if (shortItem.thumbnailUrl != null) {
                                        AsyncImage(
                                            model = shortItem.thumbnailUrl,
                                            contentDescription = shortItem.title,
                                            placeholder = painterResource(id = shortItem.thumbnailRes),
                                            error = painterResource(id = shortItem.thumbnailRes),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = shortItem.thumbnailRes),
                                            contentDescription = shortItem.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                                )
                                            )
                                    )
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = shortItem.title,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = 14.sp
                                            ),
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = shortItem.viewsLabel,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                            color = Color.White.copy(alpha = 0.78f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Loading / Error / Empty Search States (no hardcoded fallback videos)
        if (filteredVideos.isEmpty()) {
            item(key = "empty_search") {
                LiquidGlassSurface(shape = RoundedCornerShape(24.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when {
                            uiState.isLoadingFeed -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(30.dp),
                                    strokeWidth = 2.5.dp,
                                    color = glass.accentSecondary
                                )
                                Text(
                                    text = "Fetching live YouTube videos...",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                            }
                            uiState.feedError != null -> {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Retry loading videos",
                                    tint = glass.accentPrimary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "Couldn't load live YouTube feed",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = uiState.feedError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textMuted
                                )
                                LiquidGlassButton(
                                    onClick = onRefreshFeed,
                                    accentTint = glass.accentPrimary,
                                    strong = true,
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                    testTag = "home_retry_feed_button"
                                ) {
                                    Text("Retry", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Rounded.SearchOff,
                                    contentDescription = "No results",
                                    tint = glass.textMuted,
                                    modifier = Modifier.size(42.dp)
                                )
                                Text(
                                    text = if (uiState.searchQuery.isNotBlank()) "No videos match \"${uiState.searchQuery}\"" else "Pull down to refresh YouTube feed",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = "Try searching another keyword or switching categories.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        val feedRemainder = if (uiState.selectedCategory == "All" && uiState.searchQuery.isBlank() && filteredVideos.size > 1) {
            filteredVideos.drop(1)
        } else {
            filteredVideos
        }

        items(feedRemainder, key = { it.id }) { video ->
            VideoFeedCard(
                video = video,
                downloadRecord = uiState.downloads[video.id],
                savedWatchLater = uiState.watchLaterVideoIds.contains(video.id),
                onClick = { onVideoClick(video) },
                onDownloadClick = { onDownloadClick(video) },
                onRemoveDownload = { onRemoveDownload(video.id) },
                onWatchLaterClick = { onWatchLaterClick(video.id) },
                onShareClick = {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Watch \"${video.title}\" on Echotuber")
                    }
                    context.startActivity(Intent.createChooser(share, "Share video"))
                }
            )
        }

        if (uiState.isLoadingMoreVideos || uiState.hasMoreVideos) {
            item(key = "load_more_footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.isLoadingMoreVideos) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = glass.accentSecondary
                            )
                            Text(
                                text = "Loading more YouTube videos...",
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textMuted
                            )
                        }
                    } else {
                        LiquidGlassButton(
                            onClick = onLoadMore,
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            testTag = "home_load_more_button"
                        ) {
                            Text(
                                text = "Load More Videos",
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.accentSecondary
                            )
                        }
                    }
                }
            }
        }
    }
    }
}
