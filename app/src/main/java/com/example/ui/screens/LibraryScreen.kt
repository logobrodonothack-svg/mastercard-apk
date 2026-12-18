package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AvatarPreset
import com.example.data.model.MediaPost
import com.example.data.model.MusicTrack
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.ui.components.MasterCardProfileAvatar
import com.example.ui.components.MediaPostVisual
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.MasterCardAmber
import com.example.ui.theme.MasterCardRed

@Composable
fun LibraryScreen(
    account: UserAccount?,
    postsState: UiState<List<MediaPost>>,
    likedPostIds: Set<String>,
    uploadedTracks: List<MusicTrack> = emptyList(),
    connectedAccountsCount: Int = 0,
    unreadNotifCount: Int,
    currentUserId: String,
    onOpenChannel: (String) -> Unit,
    onOpenPost: (MediaPost) -> Unit = {},
    onOpenConnectedAccounts: () -> Unit,
    onOpenSwitchAccount: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onToggleLike: (MediaPost) -> Unit,
    onOpenComments: (MediaPost) -> Unit,
    onDeletePost: (String) -> Unit
) {
    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val myUploads = remember(allPosts, account) {
        val chId = account?.activeChannelId()
        allPosts.filter { it.channelId == chId || it.userId == currentUserId }
    }
    val likedPosts = remember(allPosts, likedPostIds) {
        allPosts.filter { it.id in likedPostIds }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text("Library", style = MaterialTheme.typography.headlineMedium)
            }

            // Active MasterCard Profile Header + View Channel
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    account?.activeChannelId()?.let(onOpenChannel)
                                }
                        ) {
                            MasterCardProfileAvatar(
                                avatarPreset = account?.resolvedPreset() ?: AvatarPreset.MASTERCARD_EMBLEM,
                                customPhotoData = account?.customPhotoData,
                                verified = account?.verified ?: true,
                                size = 72.dp
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = account?.fullName?.ifBlank { "MasterCard Creator" }
                                            ?: "MasterCard Creator",
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (account?.verified != false) {
                                        Spacer(Modifier.width(6.dp))
                                        VerifiedBadge(size = 18.dp)
                                    }
                                }
                                Text(
                                    text = "${account?.handle ?: "@mastercard"} • ${account?.channelRoutePath() ?: "/u/channel/"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Open /u/channel/ Page >",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MasterCardRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenSwitchAccount,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("library_switch_account_button")
                            ) {
                                Icon(Icons.Filled.SwitchAccount, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Switch Account", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { account?.activeChannelId()?.let(onOpenChannel) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("library_view_channel_button")
                            ) {
                                Icon(Icons.Filled.AccountBox, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("/u/channel/", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // Library Quick Navigation Rows: Settings Page, Notifications Page, Switch Account Page
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        LibraryNavRow(
                            icon = Icons.Filled.Link,
                            title = "Connected Accounts",
                            subtitle = "YouTube, TikTok, Facebook, Instagram, Threads • $connectedAccountsCount linked",
                            badgeCount = connectedAccountsCount,
                            onClick = onOpenConnectedAccounts,
                            modifier = Modifier.testTag("library_connected_accounts_row")
                        )
                        LibraryNavRow(
                            icon = Icons.Filled.Settings,
                            title = "Settings",
                            subtitle = "Push Notifications • Sound: ${account?.notificationSound ?: "Carol of the Bells (Instrumental)"}",
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("library_settings_row")
                        )
                        LibraryNavRow(
                            icon = Icons.Filled.Notifications,
                            title = "Notifications",
                            subtitle = "Comments, uploads & account activity",
                            badgeCount = unreadNotifCount,
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("library_notifications_row")
                        )
                        LibraryNavRow(
                            icon = Icons.Filled.SwitchAccount,
                            title = "Switch Account",
                            subtitle = "Other accounts & Add Account",
                            onClick = onOpenSwitchAccount,
                            modifier = Modifier.testTag("library_switch_account_row")
                        )
                    }
                }
            }

            // Your Uploads Section
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = MasterCardRed)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Your Videos & Photos (${myUploads.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }

            if (myUploads.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Uploads you publish in Create will appear here and on your Channel.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(myUploads, key = { "my_${it.id}" }) { post ->
                    FeedPostCard(
                        post = post,
                        isLiked = post.id in likedPostIds,
                        isOwner = post.userId == currentUserId,
                        uploadedTracks = uploadedTracks,
                        onOpenChannel = { onOpenChannel(post.channelId) },
                        onOpenPost = { onOpenPost(post) },
                        onToggleLike = { onToggleLike(post) },
                        onOpenComments = { onOpenComments(post) },
                        onDelete = { onDeletePost(post.id) }
                    )
                }
            }

            if (likedPosts.isNotEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Favorite, contentDescription = null, tint = MasterCardAmber)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Liked (${likedPosts.size})",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }
                items(likedPosts.take(4), key = { "liked_${it.id}" }) { post ->
                    Card(
                        onClick = { onOpenPost(post) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            MediaPostVisual(
                                post = post,
                                allowInlineVideoPlay = false,
                                onContainerClick = { onOpenPost(post) }
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(post.title, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun LibraryNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (badgeCount > 0) {
            Badge { Text(badgeCount.coerceAtMost(99).toString()) }
            Spacer(Modifier.width(6.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
