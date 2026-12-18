package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.MusicTrackPlayer
import com.example.data.model.ChannelProfile
import com.example.data.model.MediaPost
import com.example.data.model.MediaType
import com.example.data.model.MusicTrack
import com.example.ui.components.MasterCardProfileAvatar
import com.example.ui.components.MediaPostVisual
import com.example.ui.components.MusicTrackBadge
import com.example.ui.components.RichSocialText
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.MasterCardRed
import com.example.ui.theme.ObsidianBlack
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private enum class UpNextFilter(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    PHOTOS("Photos")
}

@Composable
fun MediaDetailWatchScreen(
    post: MediaPost,
    allPosts: List<MediaPost>,
    channels: List<ChannelProfile> = emptyList(),
    likedPostIds: Set<String>,
    subscribedChannelIds: Set<String>,
    uploadedTracks: List<MusicTrack> = emptyList(),
    onSelectPost: (MediaPost) -> Unit,
    onBack: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onToggleSubscribe: (MediaPost) -> Unit,
    onToggleLike: (MediaPost) -> Unit,
    onOpenComments: (MediaPost) -> Unit,
    onOpenCreate: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var expandCaption by remember(post.id) { mutableStateOf(false) }
    var upNextFilter by remember { mutableStateOf(UpNextFilter.ALL) }

    val resolveMentionChannelId: (String) -> String? = remember(channels) {
        { token ->
            val slug = token.trim().removePrefix("@").lowercase()
            channels.firstOrNull { ch ->
                ch.channelSlug().equals(slug, ignoreCase = true) ||
                    ch.handle.removePrefix("@").equals(slug, ignoreCase = true)
            }?.id
        }
    }

    LaunchedEffect(post.id) {
        listState.animateScrollToItem(0)
    }

    val formatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }
    val dateLabel = remember(post.createdAt) {
        post.createdAt?.toDate()?.let { formatter.format(it) } ?: "Today"
    }
    val isLiked = post.id in likedPostIds
    val isSubscribed = post.channelId in subscribedChannelIds

    val upNextQueue = remember(allPosts, post.id, upNextFilter) {
        allPosts
            .filter { candidate ->
                candidate.id != post.id &&
                    candidate.resolvedMediaType() != MediaType.MUSIC &&
                    when (upNextFilter) {
                        UpNextFilter.ALL -> true
                        UpNextFilter.VIDEOS -> {
                            val t = candidate.resolvedMediaType()
                            t == MediaType.VIDEO || t == MediaType.SHORT
                        }
                        UpNextFilter.PHOTOS -> candidate.resolvedMediaType() == MediaType.PHOTO
                    }
            }
    }
    val nextPost = upNextQueue.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Video / Photo Player Stage
            item(key = "player_${post.id}") {
                Box(modifier = Modifier.fillMaxWidth()) {
                    MediaPostVisual(
                        post = post,
                        aspectRatio = 16f / 9f,
                        allowInlineVideoPlay = true,
                        cornerRadius = 0.dp
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.58f)
                        ) {
                            IconButton(
                                onClick = {
                                    MusicTrackPlayer.stop()
                                    onBack()
                                },
                                modifier = Modifier.testTag("watch_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White
                                )
                            }
                        }

                        if (nextPost != null) {
                            Surface(
                                onClick = {
                                    MusicTrackPlayer.stop()
                                    onSelectPost(nextPost)
                                },
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("watch_top_up_next_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipNext,
                                        contentDescription = "Up Next",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Up Next",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Title + Metadata + Expandable Description
            item(key = "meta_${post.id}") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RichSocialText(
                        text = post.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        onMentionClick = { token -> resolveMentionChannelId(token)?.let(onOpenChannel) }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandCaption = !expandCaption },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${post.authorHandle} • ${post.resolvedMediaType().displayName} • $dateLabel",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f, fill = false),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (post.caption.isNotBlank()) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (expandCaption) "less" else "...more",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (expandCaption && post.caption.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RichSocialText(
                                text = post.caption,
                                style = MaterialTheme.typography.bodyMedium,
                                onMentionClick = { token -> resolveMentionChannelId(token)?.let(onOpenChannel) },
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // Creator Row + Subscribe Pill
            item(key = "creator_${post.id}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenChannel(post.channelId) },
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = post.authorName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (post.authorVerified) {
                                    Spacer(Modifier.width(4.dp))
                                    VerifiedBadge(size = 15.dp)
                                }
                            }
                            Text(
                                text = post.authorHandle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    Button(
                        onClick = { onToggleSubscribe(post) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSubscribed) MaterialTheme.colorScheme.surfaceVariant else ObsidianBlack,
                            contentColor = if (isSubscribed) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
                        ),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("watch_subscribe_button")
                    ) {
                        Text(if (isSubscribed) "Subscribed" else "Subscribe")
                    }
                }
            }

            // Action Pill Row: Like | Comments | Share | Music
            item(key = "actions_${post.id}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { onToggleLike(post) },
                        shape = RoundedCornerShape(50),
                        color = if (isLiked) MasterCardRed.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (isLiked) MasterCardRed else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.testTag("watch_like_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "Like",
                                tint = if (isLiked) MasterCardRed else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isLiked) "Liked" else "Like",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    Surface(
                        onClick = { onOpenComments(post) },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.testTag("watch_comments_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Comment,
                                contentDescription = "Comments",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Comments", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Surface(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "${post.title} by ${post.authorName} on MasterCard"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Video or Photo"))
                        },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.testTag("watch_share_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Share", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    val musicLabel = post.formattedMusic()
                    if (musicLabel != null) {
                        val matchedTrack = remember(post.musicId, uploadedTracks) {
                            uploadedTracks.firstOrNull { it.id == post.musicId }
                        }
                        MusicTrackBadge(
                            musicId = post.musicId,
                            musicLabel = musicLabel,
                            coverImageData = matchedTrack?.coverImageData,
                            localAudioPath = matchedTrack?.localAudioPath
                        )
                    }
                }
            }

            // Up Next • More Videos/Photos Header + Filters
            item(key = "up_next_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Up Next",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "More Videos & Photos",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (nextPost != null) {
                            OutlinedButton(
                                onClick = {
                                    MusicTrackPlayer.stop()
                                    scope.launch {
                                        onSelectPost(nextPost)
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("watch_play_next_button")
                            ) {
                                Icon(Icons.Filled.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Next")
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UpNextFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = upNextFilter == filter,
                                onClick = { upNextFilter = filter },
                                label = { Text(filter.label) },
                                modifier = Modifier.testTag("up_next_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (upNextQueue.isEmpty()) {
                item(key = "up_next_empty") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "No more Videos or Photos in Up Next yet.",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Upload another Video, Short, or Photo to build your Up Next queue.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onOpenCreate,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MasterCardRed,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Upload Video or Photo")
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(upNextQueue, key = { _, item -> "upnext_${item.id}" }) { index, itemPost ->
                    UpNextMediaCard(
                        post = itemPost,
                        isFirstUpNext = index == 0,
                        onSelect = {
                            MusicTrackPlayer.stop()
                            onSelectPost(itemPost)
                        },
                        onOpenChannel = { onOpenChannel(itemPost.channelId) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun UpNextMediaCard(
    post: MediaPost,
    isFirstUpNext: Boolean,
    onSelect: () -> Unit,
    onOpenChannel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formatter = remember { SimpleDateFormat("MMM d", Locale.US) }
    val dateLabel = remember(post.createdAt) {
        post.createdAt?.toDate()?.let { formatter.format(it) } ?: "Today"
    }

    Card(
        onClick = onSelect,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(
            width = if (isFirstUpNext) 1.5.dp else 1.dp,
            color = if (isFirstUpNext) MasterCardRed.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("up_next_card_${post.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box {
                MediaPostVisual(
                    post = post,
                    aspectRatio = 16f / 9f,
                    allowInlineVideoPlay = false,
                    cornerRadius = 0.dp,
                    onContainerClick = onSelect
                )
                if (isFirstUpNext) {
                    Surface(
                        color = MasterCardRed,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "UP NEXT",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MasterCardProfileAvatar(
                    avatarPreset = post.resolvedAuthorPreset(),
                    customPhotoData = post.authorCustomPhotoData,
                    verified = post.authorVerified,
                    size = 38.dp,
                    showWordmarkInEmblem = false,
                    onClick = onOpenChannel
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    RichSocialText(
                        text = post.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${post.authorName} • ${post.resolvedMediaType().displayName} • $dateLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
