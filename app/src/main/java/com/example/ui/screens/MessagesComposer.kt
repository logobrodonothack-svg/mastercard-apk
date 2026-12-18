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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.MusicTrackPlayer
import com.example.data.model.AvatarPreset
import com.example.data.model.ChannelProfile
import com.example.data.model.MediaType
import com.example.data.model.MusicCatalog
import com.example.data.model.MusicTrack
import com.example.ui.components.MasterCardProfileAvatar
import com.example.ui.components.MusicTrackBadge
import com.example.ui.theme.MasterCardAmber
import com.example.ui.theme.MasterCardRed
import com.example.util.PhotoUtils

internal data class PendingMediaDraft(
    val mediaType: MediaType,
    val thumbnailData: String?,
    val localMediaPath: String?
)

@Composable
internal fun PendingAttachmentsPreview(
    isProcessingMedia: Boolean,
    pendingMedia: PendingMediaDraft?,
    pendingMusic: MusicTrack?,
    onClearMedia: () -> Unit,
    onClearMusic: () -> Unit
) {
    if (!isProcessingMedia && pendingMedia == null && pendingMusic == null) return

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isProcessingMedia) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Preparing media...", style = MaterialTheme.typography.bodyMedium)
                }
            }
            pendingMedia?.let { media ->
                val bmp = remember(media.thumbnailData) {
                    PhotoUtils.decodeDataUriToBitmap(media.thumbnailData)?.asImageBitmap()
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = "Media Attachment",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Filled.Videocam, contentDescription = null, tint = Color.White)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${media.mediaType.displayName} ready",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "Add a caption and tap Send",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onClearMedia) {
                        Icon(Icons.Filled.Close, contentDescription = "Remove Media")
                    }
                }
            }
            pendingMusic?.let { track ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MusicTrackBadge(
                        musicId = track.id,
                        musicLabel = track.displayLabel,
                        coverImageData = track.coverImageData,
                        localAudioPath = track.localAudioPath,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    IconButton(onClick = onClearMusic) {
                        Icon(Icons.Filled.Close, contentDescription = "Remove Music")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MediaSourcePickerSheet(
    onDismiss: () -> Unit,
    onPickPhoto: () -> Unit,
    onPickVideo: () -> Unit,
    onCameraPhoto: () -> Unit,
    onCameraVideo: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Add Caption Media", style = MaterialTheme.typography.headlineMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPickPhoto,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Photo")
                }
                OutlinedButton(
                    onClick = onPickVideo,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Video")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCameraPhoto,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera Photo")
                }
                OutlinedButton(
                    onClick = onCameraVideo,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera Short")
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NewMessageSheet(
    channels: List<ChannelProfile>,
    initialMusic: MusicTrack?,
    openMediaPickerImmediately: Boolean,
    pendingMedia: PendingMediaDraft?,
    isProcessingMedia: Boolean,
    selectedMusic: MusicTrack?,
    onMusicChanged: (MusicTrack?) -> Unit,
    onClearMedia: () -> Unit,
    onRequestMusicPicker: () -> Unit,
    onRequestMediaPicker: () -> Unit,
    onDismiss: () -> Unit,
    onStart: (
        peerName: String,
        peerHandle: String,
        peerAvatarPreset: AvatarPreset,
        peerVerified: Boolean,
        initialMessage: String
    ) -> Unit
) {
    val scope = rememberCoroutineScope()
    var recipientName by remember { mutableStateOf("MasterCard Official") }
    var recipientHandle by remember { mutableStateOf("@mastercard") }
    var recipientPreset by remember { mutableStateOf(AvatarPreset.MASTERCARD_EMBLEM) }
    var recipientVerified by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = when {
                    initialMusic != null -> "Send Music"
                    openMediaPickerImmediately -> "Send Caption Media"
                    else -> "New Direct Message"
                },
                style = MaterialTheme.typography.headlineMedium
            )

            if (channels.isNotEmpty()) {
                Text(
                    text = "Recipient Channel",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                channels.take(3).forEach { ch ->
                    Surface(
                        onClick = {
                            recipientName = ch.displayName
                            recipientHandle = ch.handle
                            recipientPreset = ch.resolvedPreset()
                            recipientVerified = ch.verified
                        },
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = if (recipientHandle == ch.handle) {
                            BorderStroke(1.5.dp, MasterCardRed)
                        } else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MasterCardProfileAvatar(
                                avatarPreset = ch.resolvedPreset(),
                                customPhotoData = ch.customPhotoData,
                                verified = ch.verified,
                                size = 32.dp,
                                showWordmarkInEmblem = false
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("${ch.displayName} (${ch.handle})", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = recipientName,
                onValueChange = { recipientName = it.take(60) },
                label = { Text("Recipient Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = recipientHandle,
                onValueChange = { recipientHandle = it.take(40) },
                label = { Text("Recipient Handle") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = {
                        val apt = MusicCatalog.featuredAptTrack
                        val next = if (selectedMusic?.id == apt.id) null else apt
                        onMusicChanged(next)
                        if (next != null) MusicTrackPlayer.play(next.id, scope) else MusicTrackPlayer.stop()
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MasterCardAmber, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("ROSÉ Bruno Mars - APT") }
                )
                AssistChip(
                    onClick = onRequestMusicPicker,
                    leadingIcon = {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MasterCardAmber, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(if (selectedMusic != null) "Change Music" else "Add Music") }
                )
                AssistChip(
                    onClick = onRequestMediaPicker,
                    leadingIcon = {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = MasterCardRed, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(if (pendingMedia != null) "${pendingMedia.mediaType.displayName} Ready" else "Add Caption Media") }
                )
            }

            PendingAttachmentsPreview(
                isProcessingMedia = isProcessingMedia,
                pendingMedia = pendingMedia,
                pendingMusic = selectedMusic,
                onClearMedia = onClearMedia,
                onClearMusic = {
                    MusicTrackPlayer.stop()
                    onMusicChanged(null)
                }
            )

            OutlinedTextField(
                value = message,
                onValueChange = { message = it.take(500) },
                label = { Text(if (pendingMedia != null) "Caption" else "Caption / Message") },
                placeholder = {
                    Text(
                        if (pendingMedia != null) "Write a caption for this media..."
                        else "Add optional caption with music or write a message..."
                    )
                },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_message_caption_input")
            )
            if (errorMsg != null) {
                Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    when {
                        isProcessingMedia -> errorMsg = "Please wait for media to finish preparing."
                        recipientName.isBlank() -> errorMsg = "Enter recipient name."
                        recipientHandle.length < 2 -> errorMsg = "Enter recipient handle."
                        message.isBlank() && selectedMusic == null && pendingMedia == null ->
                            errorMsg = "Write a message, add music, or attach media."
                        else -> {
                            errorMsg = null
                            MusicTrackPlayer.stop()
                            onStart(
                                recipientName,
                                recipientHandle,
                                recipientPreset,
                                recipientVerified,
                                message.trim()
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MasterCardRed,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("new_message_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Send")
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
