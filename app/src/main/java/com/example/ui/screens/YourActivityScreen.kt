package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MediaPost
import com.example.data.model.MediaType
import com.example.ui.components.RichSocialText
import com.example.ui.theme.MasterCardRed
import com.example.util.PhotoUtils
import java.text.SimpleDateFormat
import java.util.Locale

private enum class ActivityFilter(val label: String, val mediaType: MediaType?) {
    ALL("All", null),
    VIDEO("Video", MediaType.VIDEO),
    PHOTO("Photo", MediaType.PHOTO),
    SHORT("Short", MediaType.SHORT)
}

@Composable
fun YourActivityScreen(
    allPosts: List<MediaPost>,
    currentUserId: String,
    isSaving: Boolean,
    onBack: () -> Unit,
    onDeleteSelected: (List<String>, () -> Unit) -> Unit,
    onOpenPost: (MediaPost) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    var activeFilter by remember { mutableStateOf(ActivityFilter.ALL) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var showConfirmDeleteDialog by remember { mutableStateOf(false) }

    val ownPosts = remember(allPosts, currentUserId) {
        allPosts.filter { post ->
            post.userId == currentUserId &&
                post.resolvedMediaType() in setOf(MediaType.VIDEO, MediaType.PHOTO, MediaType.SHORT)
        }
    }

    val filteredPosts = remember(ownPosts, activeFilter) {
        val target = activeFilter.mediaType
        if (target == null) ownPosts
        else ownPosts.filter { it.resolvedMediaType() == target }
    }

    val filteredIdSet = remember(filteredPosts) { filteredPosts.map { it.id }.toSet() }
    val allVisibleSelected = filteredPosts.isNotEmpty() && filteredIdSet.all { it in selectedIds }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        bottomBar = {
            if (ownPosts.isNotEmpty()) {
                Surface(
                    tonalElevation = 4.dp,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                selectedIds = if (allVisibleSelected) {
                                    selectedIds - filteredIdSet
                                } else {
                                    selectedIds + filteredIdSet
                                }
                            },
                            enabled = filteredPosts.isNotEmpty() && !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("activity_select_all_button")
                        ) {
                            Icon(Icons.Filled.SelectAll, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (allVisibleSelected) "Deselect All" else "Select All")
                        }

                        Button(
                            onClick = { showConfirmDeleteDialog = true },
                            enabled = selectedIds.isNotEmpty() && !isSaving,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MasterCardRed,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("activity_delete_selected_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Delete (${selectedIds.size})")
                            }
                        }
                    }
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("activity_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                            Spacer(Modifier.width(4.dp))
                            Column {
                                Text("Your activity", style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    text = "Manage Video, Photo & Short uploads",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Filter Tabs: All | Video | Photo | Short
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActivityFilter.entries.forEach { filter ->
                            val count = if (filter.mediaType == null) {
                                ownPosts.size
                            } else {
                                ownPosts.count { it.resolvedMediaType() == filter.mediaType }
                            }
                            FilterChip(
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                label = { Text("${filter.label} ($count)") },
                                modifier = Modifier.testTag("activity_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }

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
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "No ${activeFilter.label.lowercase()} posts found",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Uploaded Videos, Photos, and Shorts appear here so you can Select All or Delete them anytime.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredPosts, key = { it.id }) { post ->
                        val isSelected = post.id in selectedIds
                        ActivityPostRow(
                            post = post,
                            selected = isSelected,
                            onToggleSelect = {
                                selectedIds = if (isSelected) selectedIds - post.id else selectedIds + post.id
                            },
                            onOpen = { onOpenPost(post) }
                        )
                    }
                }

                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }

    if (showConfirmDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteDialog = false },
            title = { Text("Delete ${selectedIds.size} selected item(s)?") },
            text = {
                Text("This permanently removes the selected Video, Photo, or Short posts from your channel and Home feed.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteDialog = false
                        val toDelete = selectedIds.toList()
                        onDeleteSelected(toDelete) {
                            selectedIds = selectedIds - toDelete.toSet()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MasterCardRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("activity_confirm_delete_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ActivityPostRow(
    post: MediaPost,
    selected: Boolean,
    onToggleSelect: () -> Unit,
    onOpen: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }
    val dateLabel = remember(post.createdAt) {
        post.createdAt?.toDate()?.let { formatter.format(it) } ?: "Today"
    }
    val type = post.resolvedMediaType()
    val thumb = remember(post.thumbnailData, post.localMediaPath, type) {
        PhotoUtils.decodeDataUriToBitmap(post.thumbnailData)?.asImageBitmap()
            ?: if (type == MediaType.PHOTO) {
                PhotoUtils.decodeLocalImageFile(post.localMediaPath, 240)?.asImageBitmap()
            } else {
                null
            }
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            else MaterialTheme.colorScheme.surface
        ),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MasterCardRed else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleSelect)
            .testTag("activity_item_${post.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggleSelect() },
                modifier = Modifier.testTag("activity_checkbox_${post.id}")
            )

            Box(
                modifier = Modifier
                    .size(width = 72.dp, height = 54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(onClick = onOpen),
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
                        imageVector = if (type == MediaType.PHOTO) Icons.Filled.Photo else Icons.Filled.Videocam,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (post.isCarousel()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Collections,
                            contentDescription = "Carousel",
                            tint = Color.White,
                            modifier = Modifier
                                .padding(3.dp)
                                .size(12.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                RichSocialText(
                    text = post.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val carouselNote = if (post.isCarousel()) " • Carousel (${post.slideLocalPaths.size})" else ""
                Text(
                    text = "${type.displayName}$carouselNote • $dateLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
