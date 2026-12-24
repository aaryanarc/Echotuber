package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutGoogle
import com.example.data.DownloadStatus
import com.example.data.VideoItem
import com.example.data.formatBytes
import com.example.ui.EchotuberUiState
import com.example.ui.LibraryFilter
import com.example.ui.components.GlassDivider
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.EchoEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.OutfitFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    uiState: EchotuberUiState,
    listState: LazyListState,
    onOpenSettings: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLibrary: (LibraryFilter) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenShortsTab: () -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onRefreshApi: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onTogglePip: () -> Unit,
    onAuthBusy: (Boolean) -> Unit,
    onAuthError: (String?) -> Unit,
    onStatus: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val user = uiState.currentUser
    val completedDownloads = uiState.downloads.values.count { it.status == DownloadStatus.COMPLETED }

    var showAccountsSheet by remember { mutableStateOf(false) }
    var showRecapBanner by remember { mutableStateOf(true) }
    var selectedLibraryChip by remember { mutableStateOf("Recents") }

    val displayName = user?.displayName?.takeIf { it.isNotBlank() } ?: "Sign in to Echotuber"
    val handleText = user?.email?.substringBefore("@")?.let { "@$it" } ?: "@echotuber.guest"

    val historyVideos = remember(uiState.watchHistoryIds, uiState.feedVideos, uiState.shortsFeed) {
        val all = uiState.feedVideos + uiState.shortsFeed
        val byId = all.associateBy { it.id }
        val watched = uiState.watchHistoryIds.mapNotNull { byId[it] }
        if (watched.isNotEmpty()) watched else uiState.feedVideos.take(6)
    }

    val likedThumb = remember(uiState.likedVideoIds, uiState.feedVideos, uiState.shortsFeed) {
        val all = uiState.feedVideos + uiState.shortsFeed
        all.firstOrNull { uiState.likedVideoIds.contains(it.id) } ?: uiState.feedVideos.firstOrNull()
    }
    val shortsThumb = remember(uiState.shortsFeed) {
        uiState.shortsFeed.firstOrNull()
    }
    val watchLaterThumb = remember(uiState.watchLaterVideoIds, uiState.feedVideos, uiState.shortsFeed) {
        val all = uiState.feedVideos + uiState.shortsFeed
        all.firstOrNull { uiState.watchLaterVideoIds.contains(it.id) } ?: uiState.feedVideos.getOrNull(2)
    }
    val downloadsThumb = remember(uiState.downloads, uiState.feedVideos) {
        uiState.feedVideos.firstOrNull { uiState.downloads[it.id]?.status == DownloadStatus.COMPLETED }
            ?: uiState.feedVideos.getOrNull(1)
    }

    val launchGoogleSignIn: () -> Unit = {
        onAuthBusy(true)
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                onAuthBusy(false)
                showAccountsSheet = false
                onStatus("Signed in with Google")
            },
            onAuthError = { msg -> onAuthError(msg) },
            onAuthCancelled = { onAuthBusy(false) }
        )
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_screen_list"),
        contentPadding = PaddingValues(top = 56.dp, bottom = 156.dp, start = 14.dp, end = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header: Accounts pill (left) + Notifications, pure Liquid Glass Search, Settings (right)
        item(key = "profile_top_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassButton(
                    onClick = { showAccountsSheet = true },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    testTag = "profile_accounts_button"
                ) {
                    Text(
                        text = "Accounts",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = glass.textPrimary
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Switch account",
                        tint = glass.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        LiquidGlassIconButton(
                            onClick = onOpenNotifications,
                            icon = Icons.Outlined.Notifications,
                            contentDescription = "Notifications",
                            visualSize = 40.dp,
                            iconSize = 20.dp,
                            testTag = "profile_notifications_button"
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-9).dp, y = 9.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(glass.accentPrimary)
                                .border(1.dp, Color.White, CircleShape)
                        )
                    }
                    LiquidGlassIconButton(
                        onClick = onOpenSearch,
                        icon = Icons.Outlined.Search,
                        contentDescription = "Search videos",
                        visualSize = 40.dp,
                        iconSize = 20.dp,
                        strong = true,
                        testTag = "profile_search_button"
                    )
                    LiquidGlassIconButton(
                        onClick = onOpenSettings,
                        icon = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        visualSize = 40.dp,
                        iconSize = 20.dp,
                        testTag = "profile_settings_top_button"
                    )
                }
            }
        }

        // Identity Row matching screenshot: large round avatar + bold name + @handle
        item(key = "profile_identity_row") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(glass.accentSecondary, glass.accentPrimary))
                        )
                        .border(2.dp, glass.rimTop, CircleShape)
                        .clickable { showAccountsSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    if (user?.photoUrl != null) {
                        AsyncImage(
                            model = user.photoUrl,
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = "Profile avatar",
                            tint = Color.White,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = displayName,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        lineHeight = 28.sp,
                        color = glass.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = handleText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (user != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudDone,
                                contentDescription = "Cloud synced",
                                tint = EchoEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Google Cloud Synced",
                                style = MaterialTheme.typography.labelSmall,
                                color = EchoEmerald
                            )
                        }
                    }
                }
            }
        }

        if (uiState.authError != null) {
            item(key = "auth_error_banner") {
                LiquidGlassSurface(shape = RoundedCornerShape(16.dp)) {
                    Text(
                        text = uiState.authError,
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.accentPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Two side-by-side liquid glass pills: "View channel" (or Sign in) + "Offline Hub"
        item(key = "profile_two_pills") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassButton(
                    onClick = {
                        if (user == null) launchGoogleSignIn() else showAccountsSheet = true
                    },
                    enabled = !uiState.authBusy,
                    accentTint = if (glass.isDark) glass.accentPrimary else Color(0xFF0E1728),
                    strong = true,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                    testTag = if (user == null) "google_sign_in_button" else "profile_view_channel_button"
                ) {
                    if (uiState.authBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (user == null) "Sign in with Google" else "View channel",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                LiquidGlassButton(
                    onClick = onOpenDownloads,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                    testTag = "profile_offline_hub_button"
                ) {
                    Text(
                        text = "Offline Hub",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = glass.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Dismissible Recap glass card matching "Your 2026 Recap is here!"
        item(key = "recap_banner") {
            AnimatedVisibility(
                visible = showRecapBanner,
                exit = fadeOut() + shrinkVertically()
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenLibrary(LibraryFilter.HISTORY) }
                        .testTag("profile_recap_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(glass.accentPrimary, Color(0xFF8B5CF6), glass.accentSecondary)
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "2026",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color.White
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Your 2026 Recap is here!",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = glass.textPrimary
                            )
                            Text(
                                text = "${uiState.watchHistoryIds.size} watched • ${uiState.likedVideoIds.size} liked • $completedDownloads offline",
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textMuted
                            )
                        }

                        LiquidGlassIconButton(
                            onClick = { showRecapBanner = false },
                            icon = Icons.Rounded.Close,
                            contentDescription = "Dismiss recap",
                            visualSize = 32.dp,
                            iconSize = 16.dp,
                            tint = glass.textMuted,
                            testTag = "profile_recap_dismiss"
                        )
                    }
                }
            }
        }

        // History > horizontal video carousel
        item(key = "profile_history_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenLibrary(LibraryFilter.HISTORY) }
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                        .testTag("profile_history_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (uiState.watchHistoryIds.isNotEmpty()) "History" else "History & Recent",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = glass.textPrimary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Open watch history",
                        tint = glass.textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(historyVideos, key = { "hist_${it.id}" }) { video ->
                        HistoryGlassCard(
                            video = video,
                            onClick = { onPlayVideo(video) }
                        )
                    }
                }
            }
        }

        // Library header + Liquid Glass filter chips
        item(key = "profile_library_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Library",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = glass.textPrimary,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Recents", "Downloaded", "Playlists", "Music"), key = { it }) { label ->
                        LiquidGlassChip(
                            label = label,
                            selected = selectedLibraryChip == label,
                            onClick = { selectedLibraryChip = label },
                            testTag = "profile_lib_chip_${label.lowercase()}"
                        )
                    }
                }
            }
        }

        // Stacked Collection Rows matching screenshot ("Liked videos", "Saved Shorts", "Watch later", "Downloads")
        item(key = "profile_library_collections") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (selectedLibraryChip == "Recents" || selectedLibraryChip == "Playlists") {
                    LibraryStackRow(
                        title = "Liked videos",
                        subtitle = "Private • ${uiState.likedVideoIds.size} videos",
                        badgeIcon = Icons.Outlined.ThumbUp,
                        thumbVideo = likedThumb,
                        onClick = { onOpenLibrary(LibraryFilter.LIKED) },
                        testTag = "profile_liked_row"
                    )
                    LibraryStackRow(
                        title = "Saved Shorts",
                        subtitle = "Private • ${uiState.shortsFeed.size} Shorts ready",
                        badgeIcon = Icons.Rounded.Bolt,
                        thumbVideo = shortsThumb,
                        onClick = onOpenShortsTab,
                        testTag = "profile_saved_shorts_row"
                    )
                    LibraryStackRow(
                        title = "Watch later",
                        subtitle = "Private • ${uiState.watchLaterVideoIds.size} saved",
                        badgeIcon = Icons.Outlined.BookmarkBorder,
                        thumbVideo = watchLaterThumb,
                        onClick = { onOpenLibrary(LibraryFilter.WATCH_LATER) },
                        testTag = "profile_watch_later_row"
                    )
                }

                if (selectedLibraryChip == "Recents" || selectedLibraryChip == "Downloaded") {
                    LibraryStackRow(
                        title = "Offline downloads",
                        subtitle = "$completedDownloads saved • ${formatBytes(uiState.storageUsedBytes)}",
                        badgeIcon = Icons.Outlined.Download,
                        thumbVideo = downloadsThumb,
                        onClick = onOpenDownloads,
                        testTag = "profile_downloads_row"
                    )
                }

                if (selectedLibraryChip == "Music") {
                    val musicVideos = uiState.feedVideos.filter {
                        it.category.equals("Music", ignoreCase = true) ||
                            it.title.contains("music", ignoreCase = true) ||
                            it.title.contains("synth", ignoreCase = true)
                    }.ifEmpty { uiState.feedVideos.take(2) }
                    musicVideos.forEach { mv ->
                        LibraryStackRow(
                            title = mv.title,
                            subtitle = mv.channelName,
                            badgeIcon = Icons.Rounded.Bolt,
                            thumbVideo = mv,
                            onClick = { onPlayVideo(mv) },
                            testTag = "profile_music_${mv.id}"
                        )
                    }
                }
            }
        }

        // Quick Appearance, PiP & All Settings Card
        item(key = "quick_settings_card") {
            LiquidGlassSurface(shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ProfileActionRow(
                        icon = if (glass.isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                        title = "Appearance",
                        subtitle = uiState.settings.themeMode.label + " (tap to switch)",
                        onClick = onToggleDarkMode,
                        testTag = "profile_theme_row"
                    )
                    GlassDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                    ProfileActionRow(
                        icon = Icons.Outlined.PictureInPictureAlt,
                        title = "Picture-in-Picture",
                        subtitle = if (uiState.settings.pipEnabled) "Enabled when leaving player" else "Disabled",
                        onClick = onTogglePip,
                        testTag = "profile_pip_row"
                    )
                    GlassDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                    ProfileActionRow(
                        icon = Icons.Outlined.Settings,
                        title = "App Settings",
                        subtitle = "All YouTube settings • Downloads • Privacy • Captions",
                        onClick = onOpenSettings,
                        testTag = "profile_all_settings_row"
                    )
                }
            }
        }

        // YouTube Data API v3 Live Status Pill (tap to refresh live feed)
        item(key = "api_status_chip") {
            LiquidGlassSurface(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.clickable {
                    if (uiState.youtubeApiConfigured) {
                        onRefreshApi()
                        onStatus("Refreshing YouTube v3 feed...")
                    } else {
                        onStatus("Set YOUTUBE_API_KEY in Secrets for live YouTube search")
                    }
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refresh YouTube API feed",
                            tint = if (uiState.youtubeApiConfigured) EchoEmerald else glass.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "YouTube Data API v3",
                            style = MaterialTheme.typography.titleSmall,
                            color = glass.textPrimary
                        )
                    }
                    Text(
                        text = if (uiState.youtubeApiConfigured) "Connected" else "Add Key in Secrets",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = if (uiState.youtubeApiConfigured) EchoEmerald else glass.textMuted
                    )
                }
            }
        }

        // Developer Credit Footer
        item(key = "developer_footer") {
            Spacer(Modifier.height(4.dp))
            LiquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                elevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = glass.accentSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "DEVELOPED BY",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            letterSpacing = 1.6.sp,
                            color = glass.textMuted
                        )
                    }
                    Text(
                        text = "Aaryan Kumar",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = glass.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Echotuber v1.0.0 • Liquid Glass Edition",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textMuted,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "© 2026 Aaryan Kumar. All rights reserved.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = glass.textMuted.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    // Accounts / View Channel Frosted Liquid Glass Sheet
    if (showAccountsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAccountsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = if (glass.isDark) Color(0xF00E1626) else Color(0xF7F2F7FD)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (user == null) "Accounts" else "Your Channel",
                    style = MaterialTheme.typography.titleLarge,
                    color = glass.textPrimary
                )
                LiquidGlassSurface(shape = RoundedCornerShape(22.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(glass.accentSecondary, glass.accentPrimary))),
                            contentAlignment = Alignment.Center
                        ) {
                            if (user?.photoUrl != null) {
                                AsyncImage(
                                    model = user.photoUrl,
                                    contentDescription = "Account photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.AccountCircle,
                                    contentDescription = "Guest",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(displayName, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                            Text(user?.email ?: handleText, style = MaterialTheme.typography.bodySmall, color = glass.textMuted)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatMiniGlassCard("Watched", uiState.watchHistoryIds.size.toString(), Modifier.weight(1f))
                    StatMiniGlassCard("Liked", uiState.likedVideoIds.size.toString(), Modifier.weight(1f))
                    StatMiniGlassCard("Offline", completedDownloads.toString(), Modifier.weight(1f))
                }
                if (user == null) {
                    LiquidGlassButton(
                        onClick = launchGoogleSignIn,
                        enabled = !uiState.authBusy,
                        accentTint = glass.accentSecondary,
                        strong = true,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "sheet_google_sign_in_button"
                    ) {
                        Text("Continue with Google", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                } else {
                    LiquidGlassButton(
                        onClick = {
                            signOutGoogle(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = {
                                    showAccountsSheet = false
                                    onStatus("Signed out")
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "google_sign_out_button"
                    ) {
                        Icon(Icons.Rounded.Logout, contentDescription = "Sign out", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign out", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryGlassCard(
    video: VideoItem,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    Column(
        modifier = Modifier
            .width(152.dp)
            .clickable(onClick = onClick)
            .testTag("profile_hist_card_${video.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LiquidGlassSurface(shape = RoundedCornerShape(16.dp), elevation = 6.dp) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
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
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = video.durationLabel,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = Color.White
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, lineHeight = 16.sp),
                    color = glass.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = video.channelName,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = glass.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = null,
                tint = glass.textMuted,
                modifier = Modifier.size(16.dp).padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun LibraryStackRow(
    title: String,
    subtitle: String,
    badgeIcon: ImageVector,
    thumbVideo: VideoItem?,
    onClick: () -> Unit,
    testTag: String
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Stacked playlist-card thumbnail matching screenshot
        Box(
            modifier = Modifier
                .width(136.dp)
                .height(82.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .width(114.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                    .background(if (glass.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.14f))
                    .border(0.75.dp, glass.rimTop.copy(alpha = 0.5f), RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
            )
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp),
                shape = RoundedCornerShape(14.dp),
                elevation = 6.dp
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (thumbVideo?.thumbnailUrl != null) {
                        AsyncImage(
                            model = thumbVideo.thumbnailUrl,
                            contentDescription = title,
                            placeholder = painterResource(id = thumbVideo.thumbnailRes),
                            error = painterResource(id = thumbVideo.thumbnailRes),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (thumbVideo != null) {
                        Image(
                            painter = painterResource(id = thumbVideo.thumbnailRes),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.linearGradient(listOf(glass.accentSecondary, glass.accentPrimary)))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = glass.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = glass.textMuted,
                maxLines = 1
            )
        }

        Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = "More options",
            tint = glass.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun StatMiniGlassCard(label: String, value: String, modifier: Modifier = Modifier) {
    val glass = LocalLiquidGlass.current
    LiquidGlassSurface(shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(value, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = glass.textPrimary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = glass.textMuted)
        }
    }
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (glass.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.05f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = glass.accentSecondary, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = glass.textMuted)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = glass.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}
