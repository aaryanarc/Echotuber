package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Channel
import com.example.data.DownloadStatus
import com.example.data.VideoCatalog
import com.example.data.VideoItem
import com.example.ui.EchotuberUiState
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.VideoFeedCard
import com.example.ui.theme.LocalLiquidGlass

@Composable
fun SubscriptionsScreen(
    uiState: EchotuberUiState,
    listState: LazyListState,
    onSelectChannelFilter: (String?) -> Unit,
    onSelectSubFilter: (String) -> Unit,
    onToggleSubscribe: (Channel) -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onDownloadClick: (VideoItem) -> Unit,
    onRemoveDownload: (String) -> Unit,
    onWatchLaterClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val context = LocalContext.current

    val subChannels = remember(uiState.subscribedChannelIds) {
        VideoCatalog.channels.filter { uiState.subscribedChannelIds.contains(it.id) }
    }
    val suggestedChannels = remember(uiState.subscribedChannelIds) {
        VideoCatalog.channels.filterNot { uiState.subscribedChannelIds.contains(it.id) }
    }

    val videos = remember(uiState.feedVideos, uiState.subscribedChannelIds, uiState.selectedChannelFilter, uiState.subscriptionSubFilter, uiState.downloads) {
        uiState.feedVideos.filter { v ->
            val inSubs = uiState.subscribedChannelIds.contains(v.channelId)
            val matchesChannel = uiState.selectedChannelFilter == null || v.channelId == uiState.selectedChannelFilter
            val matchesFilter = when (uiState.subscriptionSubFilter) {
                "Today" -> v.uploadedAgo.contains("hour", true) || v.uploadedAgo.contains("now", true) || v.uploadedAgo.contains("day", true)
                "Live" -> v.liveStream
                "Downloads" -> uiState.downloads[v.id]?.status == DownloadStatus.COMPLETED
                else -> true
            }
            inSubs && matchesChannel && matchesFilter
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .testTag("subscriptions_list"),
        contentPadding = PaddingValues(top = 64.dp, bottom = 160.dp, start = 14.dp, end = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "subs_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Subscriptions",
                    style = MaterialTheme.typography.displaySmall,
                    color = glass.textPrimary
                )
                LiquidGlassSurface(shape = RoundedCornerShape(50)) {
                    Text(
                        text = "${subChannels.size} channels",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.accentSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Horizontal subscribed channels strip
        if (subChannels.isNotEmpty()) {
            item(key = "channels_strip") {
                LiquidGlassSurface(shape = RoundedCornerShape(24.dp)) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(subChannels, key = { it.id }) { ch ->
                            val selected = uiState.selectedChannelFilter == ch.id
                            Column(
                                modifier = Modifier
                                    .width(68.dp)
                                    .clickable {
                                        onSelectChannelFilter(if (selected) null else ch.id)
                                    }
                                    .testTag("sub_channel_${ch.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ChannelAvatar(
                                    channel = ch,
                                    fallbackName = ch.name,
                                    size = 52.dp,
                                    showUnreadRing = ch.hasUnread || selected
                                )
                                Text(
                                    text = ch.name.substringBefore(" "),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) glass.accentSecondary else glass.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Filter capsules
        item(key = "subs_filters") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All", "Today", "Live", "Downloads")) { filter ->
                    LiquidGlassChip(
                        label = filter,
                        selected = uiState.subscriptionSubFilter == filter,
                        onClick = { onSelectSubFilter(filter) }
                    )
                }
            }
        }

        if (suggestedChannels.isNotEmpty()) {
            item(key = "suggested_channels") {
                LiquidGlassSurface(shape = RoundedCornerShape(24.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Discover Creators",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                        suggestedChannels.forEach { ch ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ChannelAvatar(channel = ch, fallbackName = ch.name, size = 40.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ch.name, style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                                    Text(ch.subscriberCountLabel, style = MaterialTheme.typography.bodySmall, color = glass.textMuted)
                                }
                                LiquidGlassButton(
                                    onClick = { onToggleSubscribe(ch) },
                                    accentTint = glass.accentPrimary,
                                    strong = true,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("Subscribe", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (videos.isEmpty()) {
            item(key = "subs_empty") {
                LiquidGlassSurface(shape = RoundedCornerShape(24.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Subscriptions,
                            contentDescription = null,
                            tint = glass.textMuted,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "No videos in this view",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                        Text(
                            text = "Subscribe to creators or clear your filter to see new uploads.",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textMuted
                        )
                    }
                }
            }
        } else {
            items(videos, key = { it.id }) { video ->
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
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
