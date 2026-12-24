package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppSettings
import com.example.data.CaptionSize
import com.example.data.DownloadQuality
import com.example.data.DownloadStatus
import com.example.data.PlaybackInFeeds
import com.example.data.ThemeMode
import com.example.data.VideoCatalog
import com.example.data.VideoItem
import com.example.data.VideoQualityPref
import com.example.data.formatBytes
import com.example.ui.EchotuberUiState
import com.example.ui.LibraryFilter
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

@Composable
fun SettingsScreen(
    uiState: EchotuberUiState,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDeleteAllDownloads: () -> Unit,
    onClearWatchHistory: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onOpenDownloads: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val s = uiState.settings
    var showConfirmDeleteDownloads by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    LiquidGlassBackdrop(scrollParallax = 0f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Floating Liquid Glass Header
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                shape = RoundedCornerShape(26.dp),
                strong = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassIconButton(
                        onClick = onBack,
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        visualSize = 38.dp,
                        testTag = "settings_back_button"
                    )
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        color = glass.textPrimary
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("settings_list"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. General & Appearance
                item {
                    SettingsSectionCard(title = "General & Appearance") {
                        Text("Theme (Dark Mode)", style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ThemeMode.entries) { mode ->
                                LiquidGlassChip(
                                    label = mode.label,
                                    selected = s.themeMode == mode,
                                    onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                    testTag = "theme_chip_${mode.name.lowercase()}"
                                )
                            }
                        }
                        GlassDivider(Modifier.fillMaxWidth())
                        SettingsToggleRow(
                            title = "Restricted Mode",
                            subtitle = "Hide potentially mature videos",
                            checked = s.restrictedMode,
                            onChange = { v -> onUpdateSettings { it.copy(restrictedMode = v) } }
                        )
                        GlassDivider(Modifier.fillMaxWidth())
                        Text("Playback in feeds", style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(PlaybackInFeeds.entries) { p ->
                                LiquidGlassChip(
                                    label = p.label,
                                    selected = s.playbackInFeeds == p,
                                    onClick = { onUpdateSettings { it.copy(playbackInFeeds = p) } }
                                )
                            }
                        }
                        GlassDivider(Modifier.fillMaxWidth())
                        Text("Double-tap to seek (${s.doubleTapSeconds}s)", style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(5, 10, 15, 30, 60)) { sec ->
                                LiquidGlassChip(
                                    label = "${sec}s",
                                    selected = s.doubleTapSeconds == sec,
                                    onClick = { onUpdateSettings { it.copy(doubleTapSeconds = sec) } }
                                )
                            }
                        }
                    }
                }

                // 2. Video Quality Preferences
                item {
                    SettingsSectionCard(title = "Video Quality Preferences") {
                        Text("On Wi-Fi", style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(VideoQualityPref.entries) { q ->
                                LiquidGlassChip(
                                    label = q.label,
                                    selected = s.videoQualityWifi == q,
                                    onClick = { onUpdateSettings { it.copy(videoQualityWifi = q) } }
                                )
                            }
                        }
                        GlassDivider(Modifier.fillMaxWidth())
                        Text("On mobile networks", style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(VideoQualityPref.entries) { q ->
                                LiquidGlassChip(
                                    label = q.label,
                                    selected = s.videoQualityMobile == q,
                                    onClick = { onUpdateSettings { it.copy(videoQualityMobile = q) } }
                                )
                            }
                        }
                    }
                }

                // 3. Downloads Settings
                item {
                    SettingsSectionCard(title = "Downloads") {
                        Text("Download quality", style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DownloadQuality.entries) { q ->
                                LiquidGlassChip(
                                    label = q.label,
                                    selected = s.downloadQuality == q,
                                    onClick = { onUpdateSettings { it.copy(downloadQuality = q) } }
                                )
                            }
                        }
                        GlassDivider(Modifier.fillMaxWidth())
                        SettingsToggleRow(
                            title = "Download over Wi-Fi only",
                            subtitle = "Prevent mobile data usage when saving offline",
                            checked = s.wifiOnlyDownloads,
                            onChange = { v -> onUpdateSettings { it.copy(wifiOnlyDownloads = v) } }
                        )
                        GlassDivider(Modifier.fillMaxWidth())
                        SettingsToggleRow(
                            title = "Recommended downloads",
                            subtitle = "Suggest videos for offline viewing",
                            checked = s.recommendedDownloads,
                            onChange = { v -> onUpdateSettings { it.copy(recommendedDownloads = v) } }
                        )
                        GlassDivider(Modifier.fillMaxWidth())
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Storage used", style = MaterialTheme.typography.bodyLarge, color = glass.textPrimary)
                            Text(
                                text = "${formatBytes(uiState.storageUsedBytes)} / ${formatBytes(uiState.storageAvailableBytes)} free",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = glass.textMuted
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassButton(
                                onClick = onOpenDownloads,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("Manage Downloads", style = MaterialTheme.typography.labelMedium)
                            }
                            LiquidGlassButton(
                                onClick = { showConfirmDeleteDownloads = true },
                                accentTint = glass.accentPrimary,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                testTag = "delete_all_downloads_button"
                            ) {
                                Text("Delete All", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    }
                }

                // 4. Playback & Picture-in-Picture
                item {
                    SettingsSectionCard(title = "Playback & Picture-in-Picture") {
                        SettingsToggleRow(
                            title = "Picture-in-picture (PiP)",
                            subtitle = "Float mini video window over other apps",
                            checked = s.pipEnabled,
                            onChange = { v -> onUpdateSettings { it.copy(pipEnabled = v) } }
                        )
                        GlassDivider(Modifier.fillMaxWidth())
                        SettingsToggleRow(
                            title = "Autoplay next video",
                            subtitle = "Play related videos automatically",
                            checked = s.autoplayEnabled,
                            onChange = { v -> onUpdateSettings { it.copy(autoplayEnabled = v) } }
                        )
                        GlassDivider(Modifier.fillMaxWidth())
                        SettingsToggleRow(
                            title = "Background playback",
                            subtitle = "Keep audio running smoothly",
                            checked = s.backgroundAudio,
                            onChange = { v -> onUpdateSettings { it.copy(backgroundAudio = v) } }
                        )
                        GlassDivider(Modifier.fillMaxWidth())
                        SettingsToggleRow(
                            title = "Remind me to take a break",
                            subtitle = "Gentle wellness pause reminder",
                            checked = s.breakReminder,
                            onChange = { v -> onUpdateSettings { it.copy(breakReminder = v) } }
                        )
                        GlassDivider(Modifier.fillMaxWidth())
                        SettingsToggleRow(
                            title = "Remind me when it's bedtime",
                            subtitle = "Nightly viewing limit alert",
                            checked = s.bedtimeReminder,
                            onChange = { v -> onUpdateSettings { it.copy(bedtimeReminder = v) } }
                        )
                        GlassDivider(Modifier.fillMaxWidth())
                        Text("Default speed (${s.defaultSpeed}x)", style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { spd ->
                                LiquidGlassChip(
                                    label = "${spd}x",
                                    selected = s.defaultSpeed == spd,
                                    onClick = { onUpdateSettings { it.copy(defaultSpeed = spd) } }
                                )
                            }
                        }
                    }
                }

                // 5. Captions
                item {
                    SettingsSectionCard(title = "Captions") {
                        SettingsToggleRow(
                            title = "Show captions (CC)",
                            subtitle = "Display live synced subtitles on videos",
                            checked = s.captionsEnabled,
                            onChange = { v -> onUpdateSettings { it.copy(captionsEnabled = v) } }
                        )
                        GlassDivider(Modifier.fillMaxWidth())
                        Text("Caption size", style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CaptionSize.entries) { size ->
                                LiquidGlassChip(
                                    label = size.label,
                                    selected = s.captionSize == size,
                                    onClick = { onUpdateSettings { it.copy(captionSize = size) } }
                                )
                            }
                        }
                        GlassDivider(Modifier.fillMaxWidth())
                        Text("Language", style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("English", "Hindi", "Spanish", "Japanese")) { lang ->
                                LiquidGlassChip(
                                    label = lang,
                                    selected = s.captionLanguage == lang,
                                    onClick = { onUpdateSettings { it.copy(captionLanguage = lang) } }
                                )
                            }
                        }
                    }
                }

                // 6. History & Privacy
                item {
                    SettingsSectionCard(title = "History & Privacy") {
                        SettingsToggleRow(
                            title = "Pause watch history",
                            subtitle = "Stop saving watched videos",
                            checked = s.pauseWatchHistory,
                            onChange = { v -> onUpdateSettings { it.copy(pauseWatchHistory = v) } }
                        )
                        GlassDivider(Modifier.fillMaxWidth())
                        SettingsToggleRow(
                            title = "Pause search history",
                            subtitle = "Stop recording recent searches",
                            checked = s.pauseSearchHistory,
                            onChange = { v -> onUpdateSettings { it.copy(pauseSearchHistory = v) } }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassButton(
                                onClick = onClearWatchHistory,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("Clear Watch History", style = MaterialTheme.typography.labelMedium)
                            }
                            LiquidGlassButton(
                                onClick = onClearSearchHistory,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("Clear Search History", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // 7. Notifications
                item {
                    SettingsSectionCard(title = "Notifications") {
                        SettingsToggleRow(
                            title = "Subscriptions",
                            subtitle = "Notify about new uploads",
                            checked = s.notifySubscriptions,
                            onChange = { v -> onUpdateSettings { it.copy(notifySubscriptions = v) } }
                        )
                        GlassDivider(Modifier.fillMaxWidth())
                        SettingsToggleRow(
                            title = "Recommended videos",
                            subtitle = "Highlights based on your taste",
                            checked = s.notifyRecommended,
                            onChange = { v -> onUpdateSettings { it.copy(notifyRecommended = v) } }
                        )
                        GlassDivider(Modifier.fillMaxWidth())
                        SettingsToggleRow(
                            title = "Activity on comments",
                            subtitle = "Replies and likes on your comments",
                            checked = s.notifyComments,
                            onChange = { v -> onUpdateSettings { it.copy(notifyComments = v) } }
                        )
                    }
                }

                // 8. YouTube Data API v3 & About
                item {
                    SettingsSectionCard(title = "YouTube Data API v3 & About") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("API Status", style = MaterialTheme.typography.bodyLarge, color = glass.textPrimary)
                            Text(
                                text = if (uiState.youtubeApiConfigured) "Configured" else "Add YOUTUBE_API_KEY in AI Studio Secrets",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (uiState.youtubeApiConfigured) EchoEmerald else glass.textMuted
                            )
                        }
                        GlassDivider(Modifier.fillMaxWidth())
                        Text(
                            text = "Echotuber v1.0.0 — iOS 26 Liquid Glass Edition",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textPrimary
                        )
                        Text(
                            text = "Developer: Aaryan Kumar\n© 2026 Aaryan Kumar. All rights reserved.",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textMuted
                        )
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    if (showConfirmDeleteDownloads) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteDownloads = false },
            title = { Text("Delete all downloads?") },
            text = { Text("This frees ${formatBytes(uiState.storageUsedBytes)} by removing all saved offline videos.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmDeleteDownloads = false
                        onDeleteAllDownloads()
                    }
                ) {
                    Text("Delete", color = glass.accentPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteDownloads = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val glass = LocalLiquidGlass.current
    LiquidGlassSurface(shape = RoundedCornerShape(24.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title.uppercase(),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                color = glass.accentSecondary
            )
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = glass.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = glass.textMuted)
        }
        LiquidGlassSwitch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsSheet(
    uiState: EchotuberUiState,
    onDismiss: () -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onRemoveDownload: (String) -> Unit,
    onDeleteAll: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val items = uiState.downloads.values.toList()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (glass.isDark) Color(0xF00E1626) else Color(0xF7F2F7FD)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Offline Downloads", style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
                    Text(
                        "${formatBytes(uiState.storageUsedBytes)} used • ${formatBytes(uiState.storageAvailableBytes)} free",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textMuted
                    )
                }
                if (items.isNotEmpty()) {
                    LiquidGlassButton(
                        onClick = onDeleteAll,
                        accentTint = glass.accentPrimary,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Clear", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }

            if (items.isEmpty()) {
                LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, tint = glass.textMuted, modifier = Modifier.size(36.dp))
                        Text("No offline videos yet", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                        Text(
                            "Tap Save or Download on any video or Short to watch offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textMuted
                        )
                    }
                }
            } else {
                items.forEach { rec ->
                    val video = VideoCatalog.videoById(rec.videoId) ?: return@forEach
                    LiquidGlassSurface(shape = RoundedCornerShape(18.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = rec.status == DownloadStatus.COMPLETED) {
                                    onDismiss()
                                    onPlayVideo(video)
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = video.thumbnailRes),
                                contentDescription = video.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(86.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    video.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = glass.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                when (rec.status) {
                                    DownloadStatus.DOWNLOADING -> {
                                        LinearProgressIndicator(
                                            progress = { rec.progress.coerceIn(0.05f, 1f) },
                                            modifier = Modifier.fillMaxWidth(),
                                            color = glass.accentSecondary
                                        )
                                        Text(
                                            "${(rec.progress * 100).toInt()}% • ${formatBytes(rec.downloadedBytes)}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp,
                                            color = glass.textMuted
                                        )
                                    }
                                    DownloadStatus.COMPLETED -> {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EchoEmerald, modifier = Modifier.size(14.dp))
                                            Text(
                                                "Ready offline • ${formatBytes(rec.totalBytes)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = EchoEmerald
                                            )
                                        }
                                    }
                                    DownloadStatus.QUEUED -> {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                    }
                                    else -> {
                                        Text(
                                            rec.errorMessage ?: rec.status.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = glass.accentPrimary
                                        )
                                    }
                                }
                            }
                            LiquidGlassIconButton(
                                onClick = { onRemoveDownload(rec.videoId) },
                                icon = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete download",
                                visualSize = 34.dp,
                                tint = glass.textMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    onDismiss: () -> Unit,
    onSelectVideo: (VideoItem) -> Unit
) {
    val glass = LocalLiquidGlass.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (glass.isDark) Color(0xF00E1626) else Color(0xF7F2F7FD)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Notifications, contentDescription = null, tint = glass.accentSecondary)
                Text("Notifications", style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
            }
            VideoCatalog.videos.take(4).forEach { video ->
                LiquidGlassSurface(shape = RoundedCornerShape(18.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismiss()
                                onSelectVideo(video)
                            }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = video.thumbnailRes),
                            contentDescription = video.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(72.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${video.channelName} uploaded a new video",
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.accentSecondary
                            )
                            Text(
                                video.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Watch", tint = glass.textMuted)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryFilterSheet(
    filter: LibraryFilter,
    uiState: EchotuberUiState,
    onDismiss: () -> Unit,
    onSelectVideo: (VideoItem) -> Unit
) {
    val glass = LocalLiquidGlass.current
    val ids = when (filter) {
        LibraryFilter.HISTORY -> uiState.watchHistoryIds
        LibraryFilter.WATCH_LATER -> uiState.watchLaterVideoIds.toList()
        LibraryFilter.LIKED -> uiState.likedVideoIds.toList()
    }
    val items = ids.mapNotNull { VideoCatalog.videoById(it) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (glass.isDark) Color(0xF00E1626) else Color(0xF7F2F7FD)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(filter.label, style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
            if (items.isEmpty()) {
                Text(
                    "Nothing here yet. Videos you interact with will show up automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textMuted
                )
            } else {
                items.forEach { video ->
                    LiquidGlassSurface(shape = RoundedCornerShape(18.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onDismiss()
                                    onSelectVideo(video)
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = video.thumbnailRes),
                                contentDescription = video.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(84.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(video.title, style = MaterialTheme.typography.titleSmall, color = glass.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(video.channelName, style = MaterialTheme.typography.bodySmall, color = glass.textMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}
