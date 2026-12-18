package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.MusicTrackPlayer
import com.example.data.model.ChannelProfile
import com.example.data.model.MediaPost
import com.example.data.model.MediaType
import com.example.data.model.MentionHashtagUtils
import com.example.data.model.MusicCatalog
import com.example.data.model.MusicTrack
import com.example.data.model.SearchHistoryItem
import com.example.data.model.SearchMode
import com.example.data.model.UiState
import com.example.ui.components.MasterCardProfileAvatar
import com.example.ui.components.RichSocialText
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.MasterCardRed
import com.example.util.PhotoUtils

private enum class SearchResultFilter(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    SHORTS("Shorts"),
    PHOTOS("Photos"),
    MUSIC("Music"),
    CHANNELS("Channels")
}

@Composable
fun SearchScreen(
    initialQuery: String = "",
    allPosts: List<MediaPost>,
    channels: List<ChannelProfile>,
    uploadedTracks: List<MusicTrack>,
    searchHistoryState: UiState<List<SearchHistoryItem>>,
    onBack: () -> Unit,
    onOpenVoiceSearch: () -> Unit,
    onOpenSongSearch: () -> Unit,
    onSaveSearchHistory: (query: String, mode: SearchMode, matchedPostId: String?, thumbnailData: String?) -> Unit,
    onDeleteSearchHistoryItem: (String) -> Unit,
    onOpenPost: (MediaPost) -> Unit,
    onOpenChannel: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val playingTrackId by MusicTrackPlayer.playingTrackId.collectAsStateWithLifecycle()

    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var submittedMode by remember { mutableStateOf(SearchMode.TEXT) }
    var resultFilter by remember { mutableStateOf(SearchResultFilter.ALL) }
    var historyPendingDelete by remember { mutableStateOf<SearchHistoryItem?>(null) }

    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank()) {
            query = initialQuery
        }
    }

    val historyItems = (searchHistoryState as? UiState.Success)?.data.orEmpty()
    val allTracks = remember(uploadedTracks) { uploadedTracks + MusicCatalog.tracks }

    val matchingChannels = remember(query, channels) {
        val q = query.trim()
        if (q.isEmpty()) emptyList()
        else channels.filter { ch ->
            ch.displayName.contains(q, ignoreCase = true) ||
                ch.handle.contains(q, ignoreCase = true) ||
                ch.bio.contains(q, ignoreCase = true) ||
                ch.channelRoutePath().contains(q, ignoreCase = true)
        }
    }

    val matchingTracks = remember(query, allTracks) {
        val q = query.trim()
        if (q.isEmpty()) emptyList()
        else allTracks.filter { track ->
            track.title.contains(q, ignoreCase = true) ||
                track.artist.contains(q, ignoreCase = true) ||
                track.displayLabel.contains(q, ignoreCase = true)
        }
    }

    val matchingPosts = remember(query, allPosts, resultFilter) {
        val q = query.trim()
        if (q.isEmpty()) emptyList()
        else allPosts.filter { post ->
            val type = post.resolvedMediaType()
            val matchesFilter = when (resultFilter) {
                SearchResultFilter.ALL -> true
                SearchResultFilter.VIDEOS -> type == MediaType.VIDEO
                SearchResultFilter.SHORTS -> type == MediaType.SHORT
                SearchResultFilter.PHOTOS -> type == MediaType.PHOTO
                SearchResultFilter.MUSIC -> type == MediaType.MUSIC || !post.musicTitle.isNullOrBlank()
                SearchResultFilter.CHANNELS -> false
            }
            val matchesText = post.title.contains(q, ignoreCase = true) ||
                post.caption.contains(q, ignoreCase = true) ||
                post.authorName.contains(q, ignoreCase = true) ||
                post.authorHandle.contains(q, ignoreCase = true) ||
                post.musicTitle?.contains(q, ignoreCase = true) == true ||
                post.musicArtist?.contains(q, ignoreCase = true) == true ||
                post.hashtags.any { it.contains(q, ignoreCase = true) } ||
                post.mentions.any { it.contains(q, ignoreCase = true) }
            matchesFilter && matchesText
        }
    }

    val submitQuery: (String, SearchMode) -> Unit = { rawQuery, mode ->
        val clean = rawQuery.trim()
        if (clean.isNotEmpty()) {
            query = clean
            submittedMode = mode
            keyboardController?.hide()
            val firstPost = allPosts.firstOrNull { post ->
                post.title.contains(clean, ignoreCase = true) ||
                    post.caption.contains(clean, ignoreCase = true) ||
                    post.musicTitle?.contains(clean, ignoreCase = true) == true
            }
            onSaveSearchHistory(clean, mode, firstPost?.id, firstPost?.thumbnailData)
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        floatingActionButton = {
            if (query.isBlank()) {
                FloatingActionButton(
                    onClick = onOpenVoiceSearch,
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                    modifier = Modifier.testTag("search_fab_mic_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Voice Search"
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("search_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Search MasterCard",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = {
                                        query = it
                                        submittedMode = SearchMode.TEXT
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MasterCardRed),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = { submitQuery(query, SearchMode.TEXT) }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("search_query_input")
                                )
                            }

                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { query = "" },
                                    modifier = Modifier.testTag("search_clear_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear search",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = onOpenVoiceSearch,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("search_voice_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = "Voice Search"
                            )
                        }
                    }
                }

                if (query.isBlank()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SuggestionChip(
                                    onClick = onOpenVoiceSearch,
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Filled.Mic,
                                            contentDescription = null,
                                            tint = MasterCardRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    label = { Text("Voice Search") },
                                    modifier = Modifier.testTag("search_chip_voice")
                                )
                                SuggestionChip(
                                    onClick = onOpenSongSearch,
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Filled.GraphicEq,
                                            contentDescription = null,
                                            tint = MasterCardRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    label = { Text("Song Search") },
                                    modifier = Modifier.testTag("search_chip_song")
                                )
                                MentionHashtagUtils.defaultTrendingHashtags.take(3).forEach { tag ->
                                    SuggestionChip(
                                        onClick = { submitQuery(tag, SearchMode.TEXT) },
                                        label = { Text(tag) }
                                    )
                                }
                            }
                        }

                        if (historyItems.isEmpty()) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = "Search videos, shorts, photos, music & channels",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Recent searches are saved here so you can revisit them quickly.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(historyItems, key = { it.id }) { item ->
                                val linkedThumb = item.thumbnailData ?: allPosts.firstOrNull {
                                    it.id == item.matchedPostId ||
                                        it.title.contains(item.query, ignoreCase = true)
                                }?.thumbnailData
                                SearchHistoryRow(
                                    item = item,
                                    thumbnailData = linkedThumb,
                                    onSelect = { submitQuery(item.query, item.resolvedMode()) },
                                    onFillQuery = { query = item.query },
                                    onRequestDelete = { historyPendingDelete = item }
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SearchResultFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = resultFilter == filter,
                                onClick = { resultFilter = filter },
                                label = { Text(filter.label) },
                                modifier = Modifier.testTag("search_filter_${filter.name.lowercase()}")
                            )
                        }
                    }

                    val showChannelsSection = resultFilter == SearchResultFilter.ALL || resultFilter == SearchResultFilter.CHANNELS
                    val showMusicSection = resultFilter == SearchResultFilter.ALL || resultFilter == SearchResultFilter.MUSIC
                    val hasAnyMatch = (showChannelsSection && matchingChannels.isNotEmpty()) ||
                        (showMusicSection && matchingTracks.isNotEmpty()) ||
                        matchingPosts.isNotEmpty()

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!hasAnyMatch) {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = MaterialTheme.shapes.large,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "No results for \"$query\"",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "Try searching another keyword, @channel handle, #hashtag, or use Voice / Song Search.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            if (showChannelsSection && matchingChannels.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Channels",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                items(matchingChannels, key = { "ch_${it.id}" }) { channel ->
                                    SearchChannelResultRow(
                                        channel = channel,
                                        onClick = {
                                            onSaveSearchHistory(query.trim(), submittedMode, null, channel.customPhotoData)
                                            onOpenChannel(channel.id)
                                        }
                                    )
                                }
                            }

                            if (showMusicSection && matchingTracks.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Music",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                items(matchingTracks, key = { "track_${it.id}" }) { track ->
                                    val isPlaying = playingTrackId == track.id
                                    SearchMusicResultRow(
                                        track = track,
                                        isPlaying = isPlaying,
                                        onClick = {
                                            onSaveSearchHistory(track.displayLabel, submittedMode, null, track.coverImageData)
                                            MusicTrackPlayer.toggle(track, scope)
                                        }
                                    )
                                }
                            }

                            if (matchingPosts.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Posts",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                items(matchingPosts, key = { "post_${it.id}" }) { post ->
                                    SearchPostResultRow(
                                        post = post,
                                        onClick = {
                                            onSaveSearchHistory(query.trim(), submittedMode, post.id, post.thumbnailData)
                                            onOpenPost(post)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val pending = historyPendingDelete
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { historyPendingDelete = null },
            title = { Text("Remove from search history?") },
            text = { Text("\"${pending.query}\" will be removed from your search history.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSearchHistoryItem(pending.id)
                        historyPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_search_history_button")
                ) {
                    Text("Remove", color = MasterCardRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { historyPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchHistoryRow(
    item: SearchHistoryItem,
    thumbnailData: String?,
    onSelect: () -> Unit,
    onFillQuery: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val thumb = remember(thumbnailData) {
        PhotoUtils.decodeDataUriToBitmap(thumbnailData)?.asImageBitmap()
    }
    val modeIcon = when (item.resolvedMode()) {
        SearchMode.VOICE -> Icons.Filled.Mic
        SearchMode.SONG -> Icons.Filled.MusicNote
        SearchMode.TEXT -> Icons.Filled.History
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onSelect,
                onLongClick = onRequestDelete
            )
            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
            .testTag("search_history_row_${item.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = modeIcon,
            contentDescription = item.resolvedMode().label,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(18.dp))
        Text(
            text = item.query,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (thumb != null) {
            Spacer(Modifier.width(10.dp))
            Image(
                bitmap = thumb,
                contentDescription = item.query,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 58.dp, height = 36.dp)
                    .clip(RoundedCornerShape(6.dp))
            )
        }

        IconButton(
            onClick = onFillQuery,
            modifier = Modifier.testTag("search_history_fill_${item.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.NorthWest,
                contentDescription = "Insert into search bar",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        IconButton(
            onClick = onRequestDelete,
            modifier = Modifier.testTag("search_history_remove_${item.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Remove search history item",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SearchChannelResultRow(
    channel: ChannelProfile,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MasterCardProfileAvatar(
                avatarPreset = channel.resolvedPreset(),
                customPhotoData = channel.customPhotoData,
                verified = channel.verified,
                size = 46.dp,
                showWordmarkInEmblem = false
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = channel.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (channel.verified) {
                        Spacer(Modifier.width(4.dp))
                        VerifiedBadge(size = 14.dp)
                    }
                }
                Text(
                    text = "${channel.handle} • ${channel.channelRoutePath()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SearchMusicResultRow(
    track: MusicTrack,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val cover = remember(track.coverImageData) {
        PhotoUtils.decodeDataUriToBitmap(track.coverImageData)?.asImageBitmap()
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = if (isPlaying) 1.5.dp else 1.dp,
            color = if (isPlaying) MasterCardRed else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MasterCardRed.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                if (cover != null) {
                    Image(
                        bitmap = cover,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = MasterCardRed
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.artist} • ${track.durationLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                tint = MasterCardRed
            )
        }
    }
}

@Composable
private fun SearchPostResultRow(
    post: MediaPost,
    onClick: () -> Unit
) {
    val type = post.resolvedMediaType()
    val thumb = remember(post.thumbnailData, post.localMediaPath, type) {
        PhotoUtils.decodeDataUriToBitmap(post.thumbnailData)?.asImageBitmap()
            ?: if (type == MediaType.PHOTO) {
                PhotoUtils.decodeLocalImageFile(post.localMediaPath, 320)?.asImageBitmap()
            } else {
                null
            }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 112.dp, height = 66.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (thumb != null) {
                    Image(
                        bitmap = thumb,
                        contentDescription = post.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = when (type) {
                            MediaType.PHOTO -> Icons.Filled.Photo
                            MediaType.MUSIC -> Icons.Filled.MusicNote
                            else -> Icons.Filled.Videocam
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                RichSocialText(
                    text = post.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${post.authorName} • ${type.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
