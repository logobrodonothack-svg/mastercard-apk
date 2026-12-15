package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MediaPost
import com.example.data.model.MediaType
import com.example.data.model.UiState
import com.example.ui.components.MasterCardProfileAvatar
import com.example.ui.components.MediaPostVisual
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.MasterCardRed
import com.example.ui.theme.ObsidianBlack

@Composable
fun ShortsScreen(
    postsState: UiState<List<MediaPost>>,
    likedPostIds: Set<String>,
    onOpenChannel: (String) -> Unit,
    onOpenCreateShort: () -> Unit,
    onToggleLike: (MediaPost) -> Unit,
    onOpenComments: (MediaPost) -> Unit
) {
    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val shorts = remember(allPosts) {
        val explicitShorts = allPosts.filter { it.resolvedMediaType() == MediaType.SHORT }
        if (explicitShorts.isNotEmpty()) explicitShorts
        else allPosts.filter { it.resolvedMediaType() == MediaType.VIDEO }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentAlignment = Alignment.Center
    ) {
        when (postsState) {
            is UiState.Loading -> CircularProgressIndicator(color = Color.White)
            is UiState.Error -> Text(postsState.message, color = MaterialTheme.colorScheme.error)
            is UiState.Success -> {
                if (shorts.isEmpty()) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayCircle,
                            contentDescription = null,
                            tint = MasterCardRed,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "No Shorts Uploaded Yet",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Upload a Short or Video in Create to swipe through vertical Shorts here.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = onOpenCreateShort,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MasterCardRed,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("shorts_create_button")
                        ) {
                            Icon(Icons.Filled.AddCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Upload Short • Camera")
                        }
                    }
                } else {
                    val pagerState = rememberPagerState(pageCount = { shorts.size })
                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val post = shorts[page]
                        val isLiked = post.id in likedPostIds

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                        ) {
                            MediaPostVisual(
                                post = post,
                                aspectRatio = 9f / 16f,
                                modifier = Modifier.align(Alignment.Center)
                            )

                            // Bottom Gradient Overlay + Channel Info
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomStart)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                                        ),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .padding(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth(0.80f)
                                        .align(Alignment.BottomStart),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable { onOpenChannel(post.channelId) }
                                    ) {
                                        MasterCardProfileAvatar(
                                            avatarPreset = post.resolvedAuthorPreset(),
                                            customPhotoData = post.authorCustomPhotoData,
                                            verified = post.authorVerified,
                                            size = 38.dp,
                                            showWordmarkInEmblem = false
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = post.authorName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (post.authorVerified) {
                                            Spacer(Modifier.width(4.dp))
                                            VerifiedBadge(size = 15.dp)
                                        }
                                    }
                                    Text(
                                        text = post.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (post.caption.isNotBlank()) {
                                        Text(
                                            text = post.caption,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.85f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val musicLabel = post.formattedMusic()
                                    if (musicLabel != null) {
                                        com.example.ui.components.MusicTrackBadge(
                                            musicId = post.musicId,
                                            musicLabel = musicLabel,
                                            darkSurface = true
                                        )
                                    }
                                }
                            }

                            // Top-right Upload / Camera Short Shortcut
                            Surface(
                                onClick = onOpenCreateShort,
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 12.dp, end = 12.dp)
                                    .testTag("shorts_top_create_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AddCircle,
                                        contentDescription = "Upload Short",
                                        tint = MasterCardRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Upload Short • Camera",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }

                            // Right Action Rail
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 10.dp, bottom = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                                ) {
                                    IconButton(onClick = { onToggleLike(post) }) {
                                        Icon(
                                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                            contentDescription = "Like Short",
                                            tint = if (isLiked) MasterCardRed else Color.White
                                        )
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                                ) {
                                    IconButton(
                                        onClick = { onOpenComments(post) },
                                        modifier = Modifier.testTag("shorts_comments_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Comment,
                                            contentDescription = "Short Comments",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
