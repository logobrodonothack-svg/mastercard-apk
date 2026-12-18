package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AvatarPreset
import com.example.data.model.ChannelProfile
import com.example.data.model.CommentItem
import com.example.data.model.MediaPost
import com.example.data.model.MediaType
import com.example.data.model.MusicTrack
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.ui.components.AddCommentBar
import com.example.ui.components.CommentRow
import com.example.ui.components.MasterCardCirclesMark
import com.example.ui.components.MasterCardProfileAvatar
import com.example.ui.components.MediaPostVisual
import com.example.ui.components.RichSocialText
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.MasterCardRed
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun HomeScreen(
    account: UserAccount?,
    postsState: UiState<List<MediaPost>>,
    channels: List<ChannelProfile> = emptyList(),
    likedPostIds: Set<String>,
    uploadedTracks: List<MusicTrack> = emptyList(),
    unreadNotifCount: Int,
    currentUserId: String,
    onOpenNotifications: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenCreate: () -> Unit,
    onOpenPost: (MediaPost) -> Unit = {},
    onToggleLike: (MediaPost) -> Unit,
    onOpenComments: (MediaPost) -> Unit,
    onDeletePost: (String) -> Unit
) {
    var filterType by remember { mutableStateOf<MediaType?>(null) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val resolveMentionChannelId: (String) -> String? = remember(channels) {
        { token ->
            val slug = token.trim().removePrefix("@").lowercase()
            channels.firstOrNull { ch ->
                ch.channelSlug().equals(slug, ignoreCase = true) ||
                    ch.handle.removePrefix("@").equals(slug, ignoreCase = true)
            }?.id
        }
    }

    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val filteredPosts = remember(allPosts, filterType, searchQuery) {
        allPosts.filter { post ->
            val matchesType = filterType == null || post.resolvedMediaType() == filterType
            val matchesQuery = searchQuery.isBlank() ||
                post.title.contains(searchQuery, ignoreCase = true) ||
                post.caption.contains(searchQuery, ignoreCase = true) ||
                post.authorName.contains(searchQuery, ignoreCase = true) ||
                post.hashtags.any { it.contains(searchQuery, ignoreCase = true) } ||
                post.mentions.any { it.contains(searchQuery, ignoreCase = true) }
            matchesType && matchesQuery
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar: MasterCard Brand + Search + Notifications Bell + Profile Avatar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MasterCardCirclesMark(height = 24.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "MasterCard",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                showSearch = !showSearch
                                if (!showSearch) searchQuery = ""
                            },
                            modifier = Modifier.testTag("home_search_toggle")
                        ) {
                            Icon(
                                imageVector = if (showSearch) Icons.Filled.Close else Icons.Filled.Search,
                                contentDescription = "Search Feed"
                            )
                        }

                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("home_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotifCount > 0) {
                                        Badge { Text(unreadNotifCount.coerceAtMost(99).toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = "Notifications"
                                )
                            }
                        }

                        Spacer(Modifier.width(4.dp))

                        MasterCardProfileAvatar(
                            avatarPreset = account?.resolvedPreset() ?: AvatarPreset.MASTERCARD_EMBLEM,
                            customPhotoData = account?.customPhotoData,
                            verified = account?.verified ?: true,
                            size = 38.dp,
                            showWordmarkInEmblem = false,
                            onClick = { account?.activeChannelId()?.let(onOpenChannel) },
                            modifier = Modifier.testTag("home_channel_avatar")
                        )
                    }
                }
            }

            if (showSearch) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search videos, photos, or channels...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = filterType == null,
                        onClick = { filterType = null },
                        label = { Text("All") }
                    )
                    MediaType.entries.forEach { type ->
                        FilterChip(
                            selected = filterType == type,
                            onClick = { filterType = if (filterType == type) null else type },
                            label = {
                                Text(if (type == MediaType.MUSIC) "Music" else "${type.displayName}s")
                            }
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = { account?.activeChannelId()?.let(onOpenChannel) },
                        label = { Text(account?.channelRoutePath() ?: "/u/channel/") },
                        modifier = Modifier.testTag("home_channel_route_chip")
                    )
                }
            }

            when (postsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(text = postsState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UiState.Success -> {
                    if (filteredPosts.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.large,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    MasterCardCirclesMark(height = 38.dp)
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = if (allPosts.isEmpty()) "Your Home Feed is Ready"
                                        else "No matching uploads",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Upload a Video, Short, or Photo in Create to share it on Home and your Channel.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    Button(
                                        onClick = onOpenCreate,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MasterCardRed,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.testTag("home_empty_create_button")
                                    ) {
                                        Icon(Icons.Filled.AddCircle, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Upload Video or Photo")
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredPosts, key = { it.id }) { post ->
                            FeedPostCard(
                                post = post,
                                isLiked = post.id in likedPostIds,
                                isOwner = post.userId == currentUserId,
                                uploadedTracks = uploadedTracks,
                                onOpenChannel = { onOpenChannel(post.channelId) },
                                onOpenPost = { onOpenPost(post) },
                                onMentionClick = { token ->
                                    resolveMentionChannelId(token)?.let(onOpenChannel)
                                },
                                onHashtagClick = { tag ->
                                    showSearch = true
                                    searchQuery = tag
                                },
                                onToggleLike = { onToggleLike(post) },
                                onOpenComments = { onOpenComments(post) },
                                onDelete = { onDeletePost(post.id) }
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
fun FeedPostCard(
    post: MediaPost,
    isLiked: Boolean,
    isOwner: Boolean,
    uploadedTracks: List<MusicTrack> = emptyList(),
    musicEnabled: Boolean = true,
    onOpenChannel: () -> Unit,
    onOpenPost: (() -> Unit)? = null,
    onMentionClick: ((String) -> Unit)? = null,
    onHashtagClick: ((String) -> Unit)? = null,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onDelete: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("MMM d", Locale.US) }
    val dateLabel = remember(post.createdAt) {
        post.createdAt?.toDate()?.let { formatter.format(it) } ?: "Today"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MediaPostVisual(
                post = post,
                allowInlineVideoPlay = onOpenPost == null,
                onContainerClick = onOpenPost
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenChannel),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MasterCardProfileAvatar(
                        avatarPreset = post.resolvedAuthorPreset(),
                        customPhotoData = post.authorCustomPhotoData,
                        verified = post.authorVerified,
                        size = 42.dp,
                        showWordmarkInEmblem = false
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        RichSocialText(
                            text = post.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            onMentionClick = onMentionClick,
                            onHashtagClick = onHashtagClick
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (post.authorVerified) {
                                Spacer(Modifier.width(4.dp))
                                VerifiedBadge(size = 14.dp)
                            }
                            Text(
                                text = " • ${post.authorHandle} • $dateLabel",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (isOwner) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete Post",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val musicLabel = post.formattedMusic()
            if (musicEnabled && musicLabel != null) {
                val matchedTrack = remember(post.musicId, uploadedTracks) {
                    uploadedTracks.firstOrNull { it.id == post.musicId }
                }
                com.example.ui.components.MusicTrackBadge(
                    musicId = post.musicId,
                    musicLabel = musicLabel,
                    coverImageData = matchedTrack?.coverImageData
                        ?: if (post.resolvedMediaType() == MediaType.MUSIC) post.thumbnailData else null,
                    localAudioPath = matchedTrack?.localAudioPath
                        ?: if (post.resolvedMediaType() == MediaType.MUSIC) post.localMediaPath else null
                )
            }

            if (post.caption.isNotBlank()) {
                RichSocialText(
                    text = post.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    onMentionClick = onMentionClick,
                    onHashtagClick = onHashtagClick
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextButton(onClick = onToggleLike) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLiked) MasterCardRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isLiked) "Liked" else "Like")
                }

                TextButton(
                    onClick = onOpenComments,
                    modifier = Modifier.testTag("open_post_comments_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Comment,
                        contentDescription = "Comments",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Comments")
                }

                if (onOpenPost != null && post.resolvedMediaType() != MediaType.MUSIC) {
                    TextButton(
                        onClick = onOpenPost,
                        modifier = Modifier.testTag("open_post_up_next_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Up Next",
                            tint = MasterCardRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Up Next")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostCommentsBottomSheet(
    post: MediaPost,
    commentsFlow: Flow<UiState<List<CommentItem>>>,
    onDismiss: () -> Unit,
    onAddComment: (String) -> Unit
) {
    val commentsState by commentsFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Comments on ${post.title}",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            AddCommentBar(
                placeholder = "Add a comment...",
                onSubmit = onAddComment
            )

            when (val state = commentsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        Text(
                            text = "No comments yet. Be the first to add a comment!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(state.data, key = { it.id }) { comment ->
                                CommentRow(comment = comment)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
