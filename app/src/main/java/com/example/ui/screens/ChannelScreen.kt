package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AvatarPreset
import com.example.data.model.ChannelProfile
import com.example.data.model.CommentItem
import com.example.data.model.ConnectedSocialAccount
import com.example.data.model.MediaPost
import com.example.data.model.MediaType
import com.example.data.model.MusicTrack
import com.example.data.model.UiState
import com.example.ui.components.AddCommentBar
import com.example.ui.components.CommentRow
import com.example.ui.components.MasterCardProfileAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.MasterCardAmber
import com.example.ui.theme.MasterCardRed
import com.example.ui.theme.ObsidianBlack
import com.example.util.PhotoUtils
import kotlinx.coroutines.flow.Flow

private enum class ChannelTab(val label: String, val enabled: Boolean = true) {
    HOME("Home"),
    VIDEOS("Videos"),
    PHOTOS("Photos"),
    MUSIC("Music", enabled = false),
    COMMENTS("Comments")
}

@Composable
fun ChannelScreen(
    channel: ChannelProfile?,
    channelId: String,
    channelPosts: List<MediaPost>,
    likedPostIds: Set<String>,
    uploadedTracks: List<MusicTrack> = emptyList(),
    isSubscribed: Boolean,
    isOwner: Boolean,
    commentsFlow: Flow<UiState<List<CommentItem>>>,
    connectedAccountsFlow: Flow<UiState<List<ConnectedSocialAccount>>>,
    onBack: () -> Unit,
    onEditChannel: () -> Unit,
    onOpenConnectedAccounts: () -> Unit,
    onOpenPost: (MediaPost) -> Unit = {},
    onToggleSubscribe: (ChannelProfile) -> Unit,
    onToggleLike: (MediaPost) -> Unit,
    onOpenPostComments: (MediaPost) -> Unit,
    onAddChannelComment: (ChannelProfile, String) -> Unit,
    onDeletePost: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val commentsState by commentsFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
    val connectedAccountsState by connectedAccountsFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
    val connectedAccounts = (connectedAccountsState as? UiState.Success)?.data.orEmpty()

    val resolvedChannel = channel ?: ChannelProfile(
        id = channelId,
        displayName = "MasterCard Creator",
        handle = "@mastercard",
        bio = "Videos, Shorts & Photos on MasterCard",
        avatarPreset = AvatarPreset.MASTERCARD_EMBLEM.name,
        verified = true
    )

    val channelRoutePath = remember(resolvedChannel) { resolvedChannel.channelRoutePath() }
    val channelShareUrl = remember(channelRoutePath) { "https://mastercard.app$channelRoutePath" }

    // Music is disabled on Channel Page: show Videos, Shorts & Photos only
    val visibleChannelPosts = remember(channelPosts) {
        channelPosts.filter { it.resolvedMediaType() != MediaType.MUSIC }
    }
    val videosAndShorts = remember(visibleChannelPosts) {
        visibleChannelPosts.filter {
            val t = it.resolvedMediaType()
            t == MediaType.VIDEO || t == MediaType.SHORT
        }
    }
    val photos = remember(visibleChannelPosts) {
        visibleChannelPosts.filter { it.resolvedMediaType() == MediaType.PHOTO }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Channel Banner & /u/channel/ Route Header
            item {
                val coverBitmap = remember(resolvedChannel.coverImageData) {
                    PhotoUtils.decodeDataUriToBitmap(resolvedChannel.coverImageData)?.asImageBitmap()
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(ObsidianBlack, MasterCardRed.copy(alpha = 0.82f), MasterCardAmber.copy(alpha = 0.72f))
                            )
                        )
                ) {
                    if (coverBitmap != null) {
                        Image(
                            bitmap = coverBitmap,
                            contentDescription = "${resolvedChannel.displayName} cover image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.48f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.42f)
                                        )
                                    )
                                )
                        )
                    }

                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .testTag("channel_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.62f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .testTag("channel_route_badge")
                    ) {
                        Text(
                            text = channelRoutePath,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    if (isOwner) {
                        Surface(
                            onClick = onEditChannel,
                            color = Color.Black.copy(alpha = 0.68f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .testTag("channel_add_cover_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (coverBitmap == null) "Add Cover Image" else "Change Cover",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Channel Identity + /u/channel/ Share URL Bar + Connected Social Accounts + Subscribe / Edit
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MasterCardProfileAvatar(
                            avatarPreset = resolvedChannel.resolvedPreset(),
                            customPhotoData = resolvedChannel.customPhotoData,
                            verified = resolvedChannel.verified,
                            size = 84.dp
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = resolvedChannel.displayName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (resolvedChannel.verified) {
                                    Spacer(Modifier.width(6.dp))
                                    VerifiedBadge(size = 18.dp)
                                }
                            }
                            Text(
                                text = "${resolvedChannel.handle} • ${videosAndShorts.size} videos • ${photos.size} photos • Music disabled",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Canonical /u/channel/ Link Bar
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Channel Page URL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "mastercard.app$channelRoutePath",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MasterCardRed,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("channel_canonical_url")
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(channelShareUrl))
                                    Toast.makeText(context, "Copied $channelRoutePath link", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.testTag("channel_copy_link_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Channel Link")
                            }
                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Check out ${resolvedChannel.displayName} on MasterCard: $channelShareUrl"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share /u/channel/ Link"))
                                },
                                modifier = Modifier.testTag("channel_share_link_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "Share Channel Link")
                            }
                        }
                    }

                    if (resolvedChannel.bio.isNotBlank()) {
                        Text(
                            text = resolvedChannel.bio,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }

                    // Connected Social Accounts (YouTube / TikTok / Facebook / Instagram / Threads)
                    if (connectedAccounts.isNotEmpty() || isOwner) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            connectedAccounts.forEach { linked ->
                                SocialAccountBadgePill(
                                    account = linked,
                                    onClick = {
                                        runCatching {
                                            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(linked.profileUrl)).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(viewIntent)
                                        }
                                    }
                                )
                            }
                            if (isOwner) {
                                AssistChip(
                                    onClick = onOpenConnectedAccounts,
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.Link,
                                            contentDescription = null,
                                            tint = MasterCardRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            if (connectedAccounts.isEmpty()) "Connect YouTube / TikTok / Socials"
                                            else "Manage Socials"
                                        )
                                    },
                                    modifier = Modifier.testTag("channel_manage_socials_chip")
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onToggleSubscribe(resolvedChannel) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSubscribed) MaterialTheme.colorScheme.surfaceVariant else MasterCardRed,
                                contentColor = if (isSubscribed) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("channel_subscribe_button")
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isSubscribed) "Subscribed" else "Subscribe")
                        }

                        if (isOwner) {
                            OutlinedButton(
                                onClick = onEditChannel,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("channel_edit_button")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit")
                            }
                        }
                    }
                }
            }

            // Channel Tabs: Home | Videos | Photos | Music (Disabled) | Comments
            item {
                ScrollableTabRow(
                    selectedTabIndex = selectedTabIndex,
                    edgePadding = 16.dp
                ) {
                    ChannelTab.entries.forEachIndexed { idx, tab ->
                        Tab(
                            selected = selectedTabIndex == idx,
                            enabled = tab.enabled,
                            onClick = {
                                if (tab.enabled) selectedTabIndex = idx
                            },
                            text = {
                                if (tab == ChannelTab.MUSIC) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.MusicOff,
                                            contentDescription = "Music disabled",
                                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Music",
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                        )
                                    }
                                } else {
                                    Text(tab.label)
                                }
                            },
                            modifier = Modifier.testTag("channel_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            when (ChannelTab.entries[selectedTabIndex]) {
                ChannelTab.HOME -> {
                    if (visibleChannelPosts.isEmpty()) {
                        item {
                            ChannelEmptyCard("No videos or photos on this channel yet.")
                        }
                    } else {
                        items(visibleChannelPosts, key = { "ch_home_${it.id}" }) { post ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                FeedPostCard(
                                    post = post,
                                    isLiked = post.id in likedPostIds,
                                    isOwner = isOwner,
                                    uploadedTracks = uploadedTracks,
                                    musicEnabled = false,
                                    onOpenChannel = {},
                                    onOpenPost = { onOpenPost(post) },
                                    onToggleLike = { onToggleLike(post) },
                                    onOpenComments = { onOpenPostComments(post) },
                                    onDelete = { onDeletePost(post.id) }
                                )
                            }
                        }
                    }
                }
                ChannelTab.VIDEOS -> {
                    if (videosAndShorts.isEmpty()) {
                        item { ChannelEmptyCard("No videos or shorts uploaded yet.") }
                    } else {
                        items(videosAndShorts, key = { "ch_vid_${it.id}" }) { post ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                FeedPostCard(
                                    post = post,
                                    isLiked = post.id in likedPostIds,
                                    isOwner = isOwner,
                                    uploadedTracks = uploadedTracks,
                                    musicEnabled = false,
                                    onOpenChannel = {},
                                    onOpenPost = { onOpenPost(post) },
                                    onToggleLike = { onToggleLike(post) },
                                    onOpenComments = { onOpenPostComments(post) },
                                    onDelete = { onDeletePost(post.id) }
                                )
                            }
                        }
                    }
                }
                ChannelTab.PHOTOS -> {
                    if (photos.isEmpty()) {
                        item { ChannelEmptyCard("No photos uploaded yet.") }
                    } else {
                        items(photos, key = { "ch_photo_${it.id}" }) { post ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                FeedPostCard(
                                    post = post,
                                    isLiked = post.id in likedPostIds,
                                    isOwner = isOwner,
                                    uploadedTracks = uploadedTracks,
                                    musicEnabled = false,
                                    onOpenChannel = {},
                                    onOpenPost = { onOpenPost(post) },
                                    onToggleLike = { onToggleLike(post) },
                                    onOpenComments = { onOpenPostComments(post) },
                                    onDelete = { onDeletePost(post.id) }
                                )
                            }
                        }
                    }
                }
                ChannelTab.MUSIC -> {
                    item {
                        ChannelEmptyCard("Music is disabled on Channel Page.")
                    }
                }
                ChannelTab.COMMENTS -> {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            AddCommentBar(
                                placeholder = "Add a comment to ${resolvedChannel.displayName}...",
                                onSubmit = { text -> onAddChannelComment(resolvedChannel, text) }
                            )
                        }
                    }
                    when (val state = commentsState) {
                        is UiState.Loading -> item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                        is UiState.Error -> item {
                            Text(
                                text = state.message,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                        is UiState.Success -> {
                            if (state.data.isEmpty()) {
                                item { ChannelEmptyCard("No channel comments yet. Add one above!") }
                            } else {
                                items(state.data, key = { it.id }) { comment ->
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        CommentRow(comment = comment)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun ChannelEmptyCard(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp)
        )
    }
}
