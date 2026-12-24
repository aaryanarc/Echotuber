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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Channel
import com.example.data.DownloadStatus
import com.example.data.VideoItem
import com.example.ui.EchotuberUiState
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.GlassDivider
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassIconButton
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
    onRefreshSubscriptions: () -> Unit = {},
    onVideoClick: (VideoItem) -> Unit,
    onDownloadClick: (VideoItem) -> Unit,
    onRemoveDownload: (String) -> Unit,
    onWatchLaterClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val context = LocalContext.current
    var showManageChannels by remember { mutableStateOf(false) }

    val subChannels = uiState.subscribedChannels

    val videos = remember(
        uiState.subscriptionVideos,
        uiState.feedVideos,
        uiState.subscribedChannelIds,
        uiState.selectedChannelFilter,
        uiState.subscriptionSubFilter,
        uiState.downloads
    ) {
        val combinedPool = if (uiState.subscriptionVideos.isNotEmpty()) {
            val seen = HashSet<String>()
            (uiState.subscriptionVideos + uiState.feedVideos.filter { uiState.subscribedChannelIds.contains(it.channelId) })
                .filter { seen.add(it.id) }
        } else {
            uiState.feedVideos.filter { uiState.subscribedChannelIds.contains(it.channelId) }
        }
        combinedPool.filter { v ->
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Subscriptions",
                        style = MaterialTheme.typography.displaySmall,
                        color = glass.textPrimary
                    )
                    Text(
                        text = "${subChannels.size} subscribed",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.accentSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (subChannels.isNotEmpty()) {
                        LiquidGlassIconButton(
                            onClick = { showManageChannels = !showManageChannels },
                            icon = Icons.Rounded.Tune,
                            contentDescription = "Manage subscriptions",
                            visualSize = 40.dp,
                            accentTint = if (showManageChannels) glass.accentSecondary else null,
                            tint = if (showManageChannels) Color.White else glass.textPrimary,
                            testTag = "subs_manage_button"
                        )
                    }
                    LiquidGlassIconButton(
                        onClick = onRefreshSubscriptions,
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Refresh subscriptions feed",
                        visualSize = 40.dp,
                        testTag = "subs_refresh_button"
                    )
                }
            }
        }

        // Horizontal subscribed channels strip (shows real saved channels & avatars immediately)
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
                                    .width(72.dp)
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
                                    showUnreadRing = selected,
                                    avatarUrl = ch.avatarUrl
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

        // Expandable Manage Subscriptions card with instant Unsubscribe toggles
        if (showManageChannels && subChannels.isNotEmpty()) {
            item(key = "manage_subscriptions_card") {
                LiquidGlassSurface(shape = RoundedCornerShape(24.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Manage Channels",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                        subChannels.forEachIndexed { idx, ch ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ChannelAvatar(
                                    channel = ch,
                                    fallbackName = ch.name,
                                    size = 40.dp,
                                    avatarUrl = ch.avatarUrl
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ch.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = glass.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = ch.handle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = glass.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                LiquidGlassButton(
                                    onClick = { onToggleSubscribe(ch) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    testTag = "subs_unsubscribe_${ch.id}"
                                ) {
                                    Text(
                                        text = "Unsubscribe",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.textPrimary
                                    )
                                }
                            }
                            if (idx < subChannels.lastIndex) {
                                GlassDivider(Modifier.fillMaxWidth())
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

        if (uiState.isLoadingSubscriptions) {
            item(key = "subs_loading") {
                LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = glass.accentSecondary
                        )
                        Text(
                            text = "Fetching latest uploads from your subscriptions...",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textPrimary
                        )
                    }
                }
            }
        }

        if (videos.isEmpty() && !uiState.isLoadingSubscriptions) {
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
                            text = if (subChannels.isEmpty()) "No subscriptions yet" else "No uploads in this view",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                        Text(
                            text = if (subChannels.isEmpty()) {
                                "Tap Subscribe on any video or Short to follow creators and see their latest uploads here."
                            } else {
                                "Tap refresh or clear your filter to see new uploads from your channels."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textMuted
                        )
                        if (subChannels.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            LiquidGlassButton(
                                onClick = onRefreshSubscriptions,
                                accentTint = glass.accentPrimary,
                                strong = true,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                testTag = "subs_empty_refresh"
                            ) {
                                Text("Refresh feed", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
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
