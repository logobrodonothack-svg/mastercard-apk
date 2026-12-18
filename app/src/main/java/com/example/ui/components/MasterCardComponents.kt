package com.example.ui.components

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.MusicTrackPlayer
import com.example.data.model.AvatarPreset
import com.example.data.model.CommentItem
import com.example.data.model.MediaPost
import com.example.data.model.MediaType
import com.example.data.model.MusicCatalog
import com.example.data.model.MusicTrack
import com.example.ui.theme.MasterCardAmber
import com.example.ui.theme.MasterCardOrange
import com.example.ui.theme.MasterCardRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.VerifiedAzure
import com.example.util.PhotoUtils
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MasterCardCirclesMark(
    modifier: Modifier = Modifier,
    height: Dp = 28.dp
) {
    Canvas(modifier = modifier.size(width = height * 1.62f, height = height)) {
        val radius = size.height * 0.48f
        val cy = size.height / 2f
        val leftCx = size.width * 0.34f
        val rightCx = size.width * 0.66f

        drawCircle(color = MasterCardRed, radius = radius, center = Offset(leftCx, cy))
        drawCircle(color = MasterCardAmber, radius = radius, center = Offset(rightCx, cy))

        val leftPath = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    leftCx - radius, cy - radius,
                    leftCx + radius, cy + radius
                )
            )
        }
        val rightPath = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    rightCx - radius, cy - radius,
                    rightCx + radius, cy + radius
                )
            )
        }
        val intersection = Path().apply {
            op(leftPath, rightPath, PathOperation.Intersect)
        }
        drawPath(path = intersection, color = MasterCardOrange)
    }
}

@Composable
fun VerifiedBadge(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val path = Path()
            val lobes = 10
            val steps = lobes * 4
            for (i in 0 until steps) {
                val angle = (2.0 * PI * i) / steps
                val wave = 0.88f + 0.12f * cos(lobes * angle).toFloat()
                val px = cx + r * wave * cos(angle).toFloat()
                val py = cy + r * wave * sin(angle).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path = path, color = Color.White)
            drawCircle(color = VerifiedAzure, radius = r * 0.86f, center = Offset(cx, cy))
        }
        Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = "Verified Account",
            tint = Color.White,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

@Composable
fun MasterCardProfileAvatar(
    avatarPreset: AvatarPreset,
    customPhotoData: String?,
    verified: Boolean,
    size: Dp = 88.dp,
    showWordmarkInEmblem: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val decodedBitmap = remember(customPhotoData) {
        PhotoUtils.decodeDataUriToBitmap(customPhotoData)?.asImageBitmap()
    }

    val ringBrush = when (avatarPreset) {
        AvatarPreset.MASTERCARD_EMBLEM -> Brush.linearGradient(listOf(MasterCardRed, MasterCardAmber))
        AvatarPreset.OBSIDIAN_GOLD -> Brush.linearGradient(listOf(MasterCardAmber, Color(0xFFFFD580)))
        AvatarPreset.VERMILION_PULSE -> Brush.linearGradient(listOf(MasterCardRed, Color(0xFFFF6B6B)))
        AvatarPreset.CUSTOM_PHOTO -> Brush.linearGradient(listOf(VerifiedAzure, MasterCardAmber))
    }

    Box(
        modifier = modifier
            .size(size)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(ringBrush)
                .padding(3.dp)
                .clip(CircleShape)
                .background(
                    when (avatarPreset) {
                        AvatarPreset.MASTERCARD_EMBLEM -> ObsidianBlack
                        AvatarPreset.OBSIDIAN_GOLD -> Color(0xFF1A1610)
                        AvatarPreset.VERMILION_PULSE -> Color(0xFF28060B)
                        AvatarPreset.CUSTOM_PHOTO -> ObsidianSurfaceElevated
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (avatarPreset == AvatarPreset.CUSTOM_PHOTO && decodedBitmap != null) {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = "MasterCard Profile Picture",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    MasterCardCirclesMark(height = size * 0.38f)
                    if (showWordmarkInEmblem && size >= 64.dp) {
                        Spacer(Modifier.height((size.value * 0.04f).dp))
                        Text(
                            text = "MasterCard",
                            color = Color.White,
                            fontSize = (size.value * 0.135f).sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (verified) {
            VerifiedBadge(
                size = (size * 0.28f).coerceAtLeast(16.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-2).dp, y = (-2).dp)
            )
        }
    }
}

@Composable
fun MediaPostVisual(
    post: MediaPost,
    aspectRatio: Float = 16f / 9f,
    allowInlineVideoPlay: Boolean = true,
    cornerRadius: Dp = 16.dp,
    onContainerClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val playingMusicId by MusicTrackPlayer.playingTrackId.collectAsStateWithLifecycle()
    val thumbBitmap = remember(post.thumbnailData) {
        PhotoUtils.decodeDataUriToBitmap(post.thumbnailData)?.asImageBitmap()
    }
    val type = post.resolvedMediaType()
    val isMusic = type == MediaType.MUSIC
    val isVideo = type == MediaType.VIDEO || type == MediaType.SHORT
    val hasLocalVideo = remember(post.localMediaPath, isVideo) {
        isVideo && !post.localMediaPath.isNullOrBlank() && File(post.localMediaPath).exists()
    }
    var isPlayingLocalVideo by remember(post.id) { mutableStateOf(false) }

    val musicTrackKey = post.musicId ?: post.id
    val isPlayingThisMusic = isMusic && playingMusicId == musicTrackKey

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(cornerRadius))
            .let { base ->
                if (onContainerClick != null && !(isVideo && isPlayingLocalVideo)) {
                    base.clickable(onClick = onContainerClick)
                } else {
                    base
                }
            }
            .background(
                if (isMusic) {
                    Brush.linearGradient(
                        listOf(ObsidianBlack, MasterCardRed.copy(alpha = 0.65f), MasterCardAmber.copy(alpha = 0.45f))
                    )
                } else {
                    Brush.linearGradient(
                        listOf(Color(0xFF151822), Color(0xFF2B1318))
                    )
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isVideo && isPlayingLocalVideo && hasLocalVideo) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoURI(Uri.fromFile(File(post.localMediaPath!!)))
                        val controller = MediaController(ctx)
                        controller.setAnchorView(this)
                        setMediaController(controller)
                        setOnCompletionListener { isPlayingLocalVideo = false }
                        start()
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            if (thumbBitmap != null) {
                Image(
                    bitmap = thumbBitmap,
                    contentDescription = post.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (isMusic) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.32f))
                    )
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = when {
                            isMusic -> Icons.Filled.AudioFile
                            isVideo -> Icons.Filled.Videocam
                            else -> Icons.Filled.Photo
                        },
                        contentDescription = null,
                        tint = if (isMusic) MasterCardAmber else Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isMusic) "MP3 AUDIO" else type.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            if (isMusic) {
                Surface(
                    onClick = {
                        if (isPlayingThisMusic) {
                            MusicTrackPlayer.stop()
                        } else {
                            MusicTrackPlayer.play(
                                trackId = musicTrackKey,
                                scope = scope,
                                localAudioPath = post.localMediaPath
                            )
                        }
                    },
                    shape = CircleShape,
                    color = if (isPlayingThisMusic) MasterCardRed else Color.Black.copy(alpha = 0.7f),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .size(60.dp)
                        .testTag("music_post_play_${post.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlayingThisMusic) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlayingThisMusic) "Stop Music MP3" else "Play Music MP3",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            } else if (isVideo && allowInlineVideoPlay) {
                Surface(
                    onClick = {
                        if (hasLocalVideo) isPlayingLocalVideo = true
                        else onContainerClick?.invoke()
                    },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.62f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Play Video",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            } else if (isVideo) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.62f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Open Video",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            // Type & duration pill
            Surface(
                color = Color.Black.copy(alpha = 0.74f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            ) {
                val badgeText = when (type) {
                    MediaType.PHOTO -> "PHOTO"
                    MediaType.SHORT -> "SHORT • ${formatDuration(post.durationSeconds)}"
                    MediaType.VIDEO -> formatDuration(post.durationSeconds)
                    MediaType.MUSIC -> "MP3 • ${formatDuration(post.durationSeconds)}"
                }
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

fun formatDuration(seconds: Long): String {
    if (seconds <= 0L) return "0:15"
    val mins = seconds / 60L
    val secs = seconds % 60L
    return "$mins:${secs.toString().padStart(2, '0')}"
}

@Composable
fun AddCommentBar(
    placeholder: String = "Add a comment...",
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it.take(300) },
            placeholder = { Text(placeholder) },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("add_comment_input")
        )
        Surface(
            color = if (draft.isNotBlank()) MasterCardRed else MaterialTheme.colorScheme.surfaceVariant,
            shape = CircleShape,
            modifier = Modifier.size(48.dp)
        ) {
            IconButton(
                onClick = {
                    val clean = draft.trim()
                    if (clean.isNotEmpty()) {
                        onSubmit(clean)
                        draft = ""
                    }
                },
                enabled = draft.isNotBlank(),
                modifier = Modifier.testTag("submit_comment_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Post Comment",
                    tint = if (draft.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CommentRow(comment: CommentItem) {
    val formatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }
    val dateLabel = remember(comment.createdAt) {
        comment.createdAt?.toDate()?.let { formatter.format(it) } ?: "Just now"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        MasterCardProfileAvatar(
            avatarPreset = comment.resolvedAuthorPreset(),
            customPhotoData = comment.authorCustomPhotoData,
            verified = comment.authorVerified,
            size = 36.dp,
            showWordmarkInEmblem = false
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = comment.authorName,
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${comment.authorHandle} • $dateLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = comment.text,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
fun MusicTrackBadge(
    musicId: String?,
    musicLabel: String,
    modifier: Modifier = Modifier,
    darkSurface: Boolean = false,
    coverImageData: String? = null,
    localAudioPath: String? = null
) {
    val scope = rememberCoroutineScope()
    val playingId by MusicTrackPlayer.playingTrackId.collectAsStateWithLifecycle()
    val resolvedId = musicId ?: "apt_rose_bruno"
    val isPlaying = playingId == resolvedId
    val coverBitmap = remember(coverImageData) {
        PhotoUtils.decodeDataUriToBitmap(coverImageData)?.asImageBitmap()
    }

    Surface(
        onClick = {
            if (isPlaying) {
                MusicTrackPlayer.stop()
            } else {
                MusicTrackPlayer.play(resolvedId, scope, localAudioPath)
            }
        },
        color = if (darkSurface) Color.Black.copy(alpha = 0.62f)
        else MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(50),
        border = BorderStroke(
            1.dp,
            if (isPlaying) MasterCardRed
            else if (darkSurface) Color.White.copy(alpha = 0.25f)
            else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier.testTag("music_track_badge_$resolvedId")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (coverBitmap != null) {
                Image(
                    bitmap = coverBitmap,
                    contentDescription = musicLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(6.dp))
            }
            Icon(
                imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.MusicNote,
                contentDescription = if (isPlaying) "Stop Music" else "Play Music",
                tint = if (darkSurface) MasterCardAmber else MasterCardRed,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isPlaying) "Playing: $musicLabel" else musicLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (darkSurface) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicPickerBottomSheet(
    selectedTrack: MusicTrack?,
    uploadedTracks: List<MusicTrack> = emptyList(),
    onUploadMp3Clicked: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onSelectTrack: (MusicTrack?) -> Unit
) {
    val scope = rememberCoroutineScope()
    val playingId by MusicTrackPlayer.playingTrackId.collectAsStateWithLifecycle()
    val allTracks = remember(uploadedTracks) {
        uploadedTracks + MusicCatalog.tracks
    }

    DisposableEffect(Unit) {
        onDispose { MusicTrackPlayer.stop() }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Add Music", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Preview, pick catalog tracks, or upload an MP3",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (selectedTrack != null) {
                    TextButton(onClick = { onSelectTrack(null) }) {
                        Text("Remove")
                    }
                }
            }

            if (onUploadMp3Clicked != null) {
                OutlinedButton(
                    onClick = {
                        MusicTrackPlayer.stop()
                        onUploadMp3Clicked()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("music_picker_upload_mp3_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.UploadFile,
                        contentDescription = null,
                        tint = MasterCardRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Upload Music MP3 & Add Cover Image")
                }
            }

            allTracks.forEach { track ->
                val isSelected = selectedTrack?.id == track.id
                val isPlaying = playingId == track.id
                val coverBmp = remember(track.coverImageData) {
                    PhotoUtils.decodeDataUriToBitmap(track.coverImageData)?.asImageBitmap()
                }
                Surface(
                    onClick = {
                        MusicTrackPlayer.stop()
                        onSelectTrack(track)
                    },
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MasterCardRed else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("music_option_${track.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (coverBmp != null) {
                            Image(
                                bitmap = coverBmp,
                                contentDescription = track.displayLabel,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Surface(
                                color = if (track.id == "apt_rose_bruno" || track.isUploadedMp3) MasterCardRed
                                else MasterCardAmber,
                                shape = CircleShape,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (track.isUploadedMp3) Icons.Filled.AudioFile else Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.displayLabel,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (track.isUploadedMp3) {
                                    "${track.artist} • MP3 • ${track.durationLabel}"
                                } else {
                                    "${track.artist} • ${track.durationLabel}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { MusicTrackPlayer.toggle(track, scope) },
                            modifier = Modifier.testTag("music_preview_${track.id}")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Stop Preview" else "Preview Track",
                                tint = MasterCardRed
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected",
                                tint = MasterCardRed
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}
