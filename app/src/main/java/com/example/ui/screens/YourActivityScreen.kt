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
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WarningAmber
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
import com.example.data.model.CreatorAccount
import com.example.data.model.MediaPost
import com.example.data.model.MediaType
import com.example.ui.components.MasterCardCirclesMark
import com.example.ui.components.MasterCardProfileAvatar
import com.example.ui.components.RichSocialText
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.MasterCardRed
import com.example.util.PhotoUtils
import java.text.SimpleDateFormat
import java.util.Locale

private enum class ActivityFilter(val label: String, val mediaType: MediaType?) {
    ALL("All", null),
    VIDEO("Video", MediaType.VIDEO),
    PHOTO("Photo", MediaType.PHOTO),
    SHORT("Short", MediaType.SHORT),
    ACCOUNT("Account", null),
    MASTERCARD_APP("MasterCard App", null)
}

@Composable
fun YourActivityScreen(
    allPosts: List<MediaPost>,
    creatorAccounts: List<CreatorAccount> = emptyList(),
    activeAccountId: String = "",
    currentUserId: String,
    isSaving: Boolean,
    onBack: () -> Unit,
    onDeleteSelected: (List<String>, () -> Unit) -> Unit,
    onDeleteAccounts: (List<String>, () -> Unit) -> Unit = { _, done -> done() },
    onDeleteMasterCardApp: () -> Unit = {},
    onOpenPost: (MediaPost) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    var activeFilter by remember { mutableStateOf(ActivityFilter.ALL) }
    var selectedPostIds by remember { mutableStateOf(setOf<String>()) }
    var selectedAccountIds by remember { mutableStateOf(setOf<String>()) }
    var showConfirmDeletePostsDialog by remember { mutableStateOf(false) }
    var showConfirmDeleteAccountsDialog by remember { mutableStateOf(false) }
    var showConfirmDeleteAppDialog by remember { mutableStateOf(false) }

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

    val isAccountTab = activeFilter == ActivityFilter.ACCOUNT
    val isAppTab = activeFilter == ActivityFilter.MASTERCARD_APP

    val visiblePostIds = remember(filteredPosts) { filteredPosts.map { it.id }.toSet() }
    val allVisiblePostsSelected = filteredPosts.isNotEmpty() && visiblePostIds.all { it in selectedPostIds }

    val visibleAccountIds = remember(creatorAccounts) { creatorAccounts.map { it.id }.toSet() }
    val allAccountsSelected = creatorAccounts.isNotEmpty() && visibleAccountIds.all { it in selectedAccountIds }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        bottomBar = {
            val showSelectionBar = (!isAccountTab && !isAppTab && ownPosts.isNotEmpty()) ||
                (isAccountTab && creatorAccounts.isNotEmpty())
            if (showSelectionBar) {
                val allSelected = if (isAccountTab) allAccountsSelected else allVisiblePostsSelected
                val selectedCount = if (isAccountTab) selectedAccountIds.size else selectedPostIds.size
                val hasVisibleItems = if (isAccountTab) creatorAccounts.isNotEmpty() else filteredPosts.isNotEmpty()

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
                                if (isAccountTab) {
                                    selectedAccountIds = if (allAccountsSelected) {
                                        selectedAccountIds - visibleAccountIds
                                    } else {
                                        selectedAccountIds + visibleAccountIds
                                    }
                                } else {
                                    selectedPostIds = if (allVisiblePostsSelected) {
                                        selectedPostIds - visiblePostIds
                                    } else {
                                        selectedPostIds + visiblePostIds
                                    }
                                }
                            },
                            enabled = hasVisibleItems && !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("activity_select_all_button")
                        ) {
                            Icon(Icons.Filled.SelectAll, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (allSelected) "Deselect All" else "Select All")
                        }

                        Button(
                            onClick = {
                                if (isAccountTab) showConfirmDeleteAccountsDialog = true
                                else showConfirmDeletePostsDialog = true
                            },
                            enabled = selectedCount > 0 && !isSaving,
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
                                Text("Delete ($selectedCount)")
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
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
                                text = "Manage Video, Photo, Short, Account & MasterCard App",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Filter Tabs: All | Video | Photo | Short | Account | MasterCard App
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActivityFilter.entries.forEach { filter ->
                            val labelText = when (filter) {
                                ActivityFilter.ACCOUNT -> "Account (${creatorAccounts.size})"
                                ActivityFilter.MASTERCARD_APP -> "MasterCard App"
                                ActivityFilter.ALL -> "All (${ownPosts.size})"
                                else -> {
                                    val count = ownPosts.count { it.resolvedMediaType() == filter.mediaType }
                                    "${filter.label} ($count)"
                                }
                            }
                            FilterChip(
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                label = { Text(labelText) },
                                modifier = Modifier.testTag("activity_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }

                when (activeFilter) {
                    ActivityFilter.MASTERCARD_APP -> {
                        item {
                            MasterCardAppDeleteCard(
                                totalPostsCount = ownPosts.size,
                                totalAccountsCount = creatorAccounts.size,
                                isSaving = isSaving,
                                onRequestDeleteApp = { showConfirmDeleteAppDialog = true }
                            )
                        }
                    }
                    ActivityFilter.ACCOUNT -> {
                        if (creatorAccounts.isEmpty()) {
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
                                        Icon(
                                            imageVector = Icons.Filled.ManageAccounts,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Text("No creator accounts found", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "Creator profiles you add appear here so you can Select All or Delete them.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(creatorAccounts, key = { it.id }) { creatorAccount ->
                                val isSelected = creatorAccount.id in selectedAccountIds
                                ActivityAccountRow(
                                    account = creatorAccount,
                                    isActive = creatorAccount.id == activeAccountId,
                                    selected = isSelected,
                                    onToggleSelect = {
                                        selectedAccountIds = if (isSelected) {
                                            selectedAccountIds - creatorAccount.id
                                        } else {
                                            selectedAccountIds + creatorAccount.id
                                        }
                                    }
                                )
                            }
                        }
                    }
                    else -> {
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
                                val isSelected = post.id in selectedPostIds
                                ActivityPostRow(
                                    post = post,
                                    selected = isSelected,
                                    onToggleSelect = {
                                        selectedPostIds = if (isSelected) selectedPostIds - post.id else selectedPostIds + post.id
                                    },
                                    onOpen = { onOpenPost(post) }
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }

    if (showConfirmDeletePostsDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDeletePostsDialog = false },
            title = { Text("Delete ${selectedPostIds.size} selected item(s)?") },
            text = {
                Text("This permanently removes the selected Video, Photo, or Short posts from your channel and Home feed.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeletePostsDialog = false
                        val toDelete = selectedPostIds.toList()
                        onDeleteSelected(toDelete) {
                            selectedPostIds = selectedPostIds - toDelete.toSet()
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
                TextButton(onClick = { showConfirmDeletePostsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showConfirmDeleteAccountsDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteAccountsDialog = false },
            title = { Text("Delete ${selectedAccountIds.size} selected account(s)?") },
            text = {
                Text(
                    "This removes the selected creator account(s) and their channel profiles. " +
                        "If your active account is removed, you will be switched to a remaining account or Account Setup."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteAccountsDialog = false
                        val toDelete = selectedAccountIds.toList()
                        onDeleteAccounts(toDelete) {
                            selectedAccountIds = selectedAccountIds - toDelete.toSet()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MasterCardRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("activity_confirm_delete_accounts_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteAccountsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showConfirmDeleteAppDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteAppDialog = false },
            title = { Text("Delete MasterCard App data?") },
            text = {
                Text(
                    "This permanently deletes all your MasterCard posts, accounts, channels, connected social links, " +
                        "music uploads, messages, notifications, and search history, then signs you out."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteAppDialog = false
                        onDeleteMasterCardApp()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MasterCardRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("activity_confirm_delete_mastercard_app_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteAppDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ActivityAccountRow(
    account: CreatorAccount,
    isActive: Boolean,
    selected: Boolean,
    onToggleSelect: () -> Unit
) {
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
            .testTag("activity_account_item_${account.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggleSelect() },
                modifier = Modifier.testTag("activity_account_checkbox_${account.id}")
            )

            MasterCardProfileAvatar(
                avatarPreset = account.resolvedPreset(),
                customPhotoData = account.customPhotoData,
                verified = account.verified,
                size = 46.dp,
                showWordmarkInEmblem = false
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = account.fullName.ifBlank { "Creator Account" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (account.verified) {
                        Spacer(Modifier.width(4.dp))
                        VerifiedBadge(size = 15.dp)
                    }
                    if (isActive) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = MasterCardRed.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = MasterCardRed,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${account.handle} • ${account.email}",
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
private fun MasterCardAppDeleteCard(
    totalPostsCount: Int,
    totalAccountsCount: Int,
    isSaving: Boolean,
    onRequestDeleteApp: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MasterCardRed.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MasterCardCirclesMark(height = 28.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MasterCard App",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$totalPostsCount media posts • $totalAccountsCount creator account(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = MasterCardRed.copy(alpha = 0.08f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = MasterCardRed
                    )
                    Text(
                        text = "Deleting MasterCard App wipes all your uploaded Videos, Shorts, Photos, Music tracks, " +
                            "channels, creator accounts, messages, notifications, and search history from this app.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Button(
                onClick = onRequestDeleteApp,
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MasterCardRed,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("activity_delete_mastercard_app_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Delete MasterCard App")
                }
            }
        }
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
