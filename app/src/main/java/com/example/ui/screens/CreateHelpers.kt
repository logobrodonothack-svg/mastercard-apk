package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.data.model.ChannelProfile
import com.example.data.model.DraftCarouselItem
import com.example.data.model.MediaType
import com.example.data.model.MentionHashtagUtils
import com.example.ui.theme.MasterCardOrange
import com.example.ui.theme.MasterCardRed
import com.example.ui.theme.VerifiedAzure
import com.example.util.PhotoUtils

enum class MultiPublishMode(val label: String) {
    CAROUSEL("Add Carousel"),
    MULTIPLE_POSTS("Add Multiple Posts")
}

@Composable
fun MultiMediaSelectionCard(
    items: List<DraftCarouselItem>,
    publishMode: MultiPublishMode,
    maxItems: Int = 100,
    onSelectPublishMode: (MultiPublishMode) -> Unit,
    onAddMoreClicked: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearAll: () -> Unit
) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Filled.Collections,
                        contentDescription = null,
                        tint = MasterCardRed
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "${items.size} / $maxItems Items Selected",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (items.size > 1) {
                                "Choose Add Carousel or Add Multiple Posts"
                            } else {
                                "Add more photos or videos (up to $maxItems)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(onClick = onClearAll, modifier = Modifier.testTag("create_clear_multi_button")) {
                    Text("Clear")
                }
            }

            if (items.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = publishMode == MultiPublishMode.CAROUSEL,
                        onClick = { onSelectPublishMode(MultiPublishMode.CAROUSEL) },
                        label = { Text("Add Carousel (1 Post)") },
                        modifier = Modifier.testTag("create_mode_carousel")
                    )
                    FilterChip(
                        selected = publishMode == MultiPublishMode.MULTIPLE_POSTS,
                        onClick = { onSelectPublishMode(MultiPublishMode.MULTIPLE_POSTS) },
                        label = { Text("Add Multiple Posts (${items.size})") },
                        modifier = Modifier.testTag("create_mode_multiple_posts")
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                    val thumb = remember(item.previewThumbDataUri, item.localMediaPath, item.mediaType) {
                        PhotoUtils.decodeDataUriToBitmap(item.previewThumbDataUri)?.asImageBitmap()
                            ?: if (item.mediaType == MediaType.PHOTO) {
                                PhotoUtils.decodeLocalImageFile(item.localMediaPath, 240)?.asImageBitmap()
                            } else {
                                null
                            }
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 88.dp, height = 104.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (thumb != null) {
                            Image(
                                bitmap = thumb,
                                contentDescription = "Selected item ${index + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (item.mediaType == MediaType.VIDEO) Icons.Filled.Videocam else Icons.Filled.Photo,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            color = Color.Black.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(4.dp)
                        ) {
                            Text(
                                text = "${index + 1} • ${if (item.mediaType == MediaType.VIDEO) "VID" else "IMG"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }

                        androidx.compose.material3.IconButton(
                            onClick = { onRemoveItem(item.id) },
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.78f),
                                modifier = Modifier.size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove item",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (items.size < maxItems) {
                    item(key = "add_more_slot") {
                        Surface(
                            onClick = onAddMoreClicked,
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .size(width = 88.dp, height = 104.dp)
                                .testTag("create_add_more_multi_slot")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text("+", style = MaterialTheme.typography.headlineSmall, color = MasterCardRed)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Add More",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MentionHashtagAssistBar(
    fieldLabel: String,
    text: String,
    maxLength: Int,
    channels: List<ChannelProfile>,
    ownHandle: String?,
    testTagPrefix: String,
    onTextChange: (String) -> Unit
) {
    var activePickerKind by remember { mutableStateOf<Char?>(null) }

    val availableHandles = remember(channels, ownHandle) {
        val list = mutableListOf<String>()
        if (!ownHandle.isNullOrBlank()) {
            list += if (ownHandle.startsWith("@")) ownHandle else "@$ownHandle"
        }
        channels.forEach { ch ->
            if (ch.handle.isNotBlank()) {
                list += if (ch.handle.startsWith("@")) ch.handle else "@${ch.handle}"
            }
        }
        list += "@mastercard"
        list.distinctBy { it.lowercase() }
    }

    val typedMentionPrefix = MentionHashtagUtils.activeAutocompletePrefix(text, '@')
    val typedHashtagPrefix = MentionHashtagUtils.activeAutocompletePrefix(text, '#')

    val showMentions = typedMentionPrefix != null || activePickerKind == '@'
    val showHashtags = typedHashtagPrefix != null || activePickerKind == '#'

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = showMentions,
                onClick = {
                    activePickerKind = if (activePickerKind == '@') null else '@'
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.AlternateEmail,
                        contentDescription = null,
                        tint = VerifiedAzure,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("$fieldLabel @Mention") },
                modifier = Modifier.testTag("${testTagPrefix}_mention_chip")
            )

            FilterChip(
                selected = showHashtags,
                onClick = {
                    activePickerKind = if (activePickerKind == '#') null else '#'
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Tag,
                        contentDescription = null,
                        tint = MasterCardOrange,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("$fieldLabel #Hashtag") },
                modifier = Modifier.testTag("${testTagPrefix}_hashtag_chip")
            )
        }

        if (showMentions) {
            val query = typedMentionPrefix?.removePrefix("@").orEmpty()
            val matches = availableHandles.filter {
                query.isBlank() || it.contains(query, ignoreCase = true)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                matches.forEach { handle ->
                    AssistChip(
                        onClick = {
                            onTextChange(MentionHashtagUtils.appendToken(text, handle, maxLength))
                            activePickerKind = null
                        },
                        label = { Text(handle, color = VerifiedAzure) }
                    )
                }
            }
        }

        if (showHashtags) {
            val query = typedHashtagPrefix?.removePrefix("#").orEmpty()
            val candidateTags = remember(query) {
                val base = MentionHashtagUtils.defaultTrendingHashtags
                if (query.isNotBlank() && base.none { it.equals("#$query", ignoreCase = true) }) {
                    listOf("#$query") + base.filter { it.contains(query, ignoreCase = true) }
                } else {
                    base.filter { query.isBlank() || it.contains(query, ignoreCase = true) }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                candidateTags.forEach { tag ->
                    AssistChip(
                        onClick = {
                            onTextChange(MentionHashtagUtils.appendToken(text, tag, maxLength))
                            activePickerKind = null
                        },
                        label = { Text(tag, color = MasterCardOrange) }
                    )
                }
            }
        }
    }
}
