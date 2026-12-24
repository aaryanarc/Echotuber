package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutGoogle
import com.example.data.DownloadStatus
import com.example.data.ThemeMode
import com.example.data.formatBytes
import com.example.ui.EchotuberUiState
import com.example.ui.LibraryFilter
import com.example.ui.components.GlassDivider
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.EchoEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.OutfitFontFamily

@Composable
fun ProfileScreen(
    uiState: EchotuberUiState,
    listState: LazyListState,
    onOpenSettings: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLibrary: (LibraryFilter) -> Unit,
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

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_screen_list"),
        contentPadding = PaddingValues(top = 64.dp, bottom = 160.dp, start = 14.dp, end = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "profile_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.displaySmall,
                    color = glass.textPrimary
                )
                LiquidGlassButton(
                    onClick = onOpenSettings,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    testTag = "profile_settings_top_button"
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Settings", style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp))
                }
            }
        }

        // Google Login & Account Cloud Sync Card
        item(key = "google_auth_card") {
            LiquidGlassSurface(
                shape = RoundedCornerShape(28.dp),
                strong = true,
                elevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(glass.accentSecondary, glass.accentPrimary))
                                )
                                .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (user?.photoUrl != null) {
                                AsyncImage(
                                    model = user.photoUrl,
                                    contentDescription = "Google account photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.AccountCircle,
                                    contentDescription = "Profile avatar",
                                    tint = Color.White,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = user?.displayName ?: "Sign in to Echotuber",
                                style = MaterialTheme.typography.titleLarge,
                                color = glass.textPrimary
                            )
                            Text(
                                text = user?.email ?: "Sync subscriptions, history & settings with Google",
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textMuted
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
                                        text = "Cloud Synced",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EchoEmerald
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.authError != null) {
                        Text(
                            text = uiState.authError,
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.accentPrimary
                        )
                    }

                    if (user == null) {
                        LiquidGlassButton(
                            onClick = {
                                onAuthBusy(true)
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = {
                                        onAuthBusy(false)
                                        onStatus("Signed in with Google")
                                    },
                                    onAuthError = { msg -> onAuthError(msg) },
                                    onAuthCancelled = { onAuthBusy(false) }
                                )
                            },
                            enabled = !uiState.authBusy,
                            accentTint = glass.accentSecondary,
                            strong = true,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "google_sign_in_button"
                        ) {
                            if (uiState.authBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = "G",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Color.White
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Continue with Google",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    } else {
                        LiquidGlassButton(
                            onClick = {
                                signOutGoogle(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = { onStatus("Signed out") }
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

        // Quick Stats / Library Row
        item(key = "library_card") {
            LiquidGlassSurface(shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ProfileActionRow(
                        icon = Icons.Outlined.Download,
                        title = "Offline Downloads",
                        subtitle = "$completedDownloads saved • ${formatBytes(uiState.storageUsedBytes)} used",
                        onClick = onOpenDownloads,
                        testTag = "profile_downloads_row"
                    )
                    GlassDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                    ProfileActionRow(
                        icon = Icons.Outlined.History,
                        title = "Watch History",
                        subtitle = "${uiState.watchHistoryIds.size} videos watched",
                        onClick = { onOpenLibrary(LibraryFilter.HISTORY) },
                        testTag = "profile_history_row"
                    )
                    GlassDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                    ProfileActionRow(
                        icon = Icons.Outlined.BookmarkBorder,
                        title = "Watch Later",
                        subtitle = "${uiState.watchLaterVideoIds.size} videos saved",
                        onClick = { onOpenLibrary(LibraryFilter.WATCH_LATER) },
                        testTag = "profile_watch_later_row"
                    )
                    GlassDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                    ProfileActionRow(
                        icon = Icons.Outlined.ThumbUp,
                        title = "Liked Videos",
                        subtitle = "${uiState.likedVideoIds.size} videos liked",
                        onClick = { onOpenLibrary(LibraryFilter.LIKED) },
                        testTag = "profile_liked_row"
                    )
                }
            }
        }

        // Quick Controls & App Settings Card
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

        // API status info chip
        item(key = "api_status_chip") {
            LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "YouTube Data API v3",
                        style = MaterialTheme.typography.titleSmall,
                        color = glass.textPrimary
                    )
                    Text(
                        text = if (uiState.youtubeApiConfigured) "Connected" else "Demo Feed Active",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = if (uiState.youtubeApiConfigured) EchoEmerald else glass.textMuted
                    )
                }
            }
        }

        // Developer Credit Footer (explicitly requested at the very end of Profile!)
        item(key = "developer_footer") {
            Spacer(Modifier.height(6.dp))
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
