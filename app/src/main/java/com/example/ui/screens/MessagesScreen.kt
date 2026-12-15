package com.example.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AvatarPreset
import com.example.data.model.ChannelProfile
import com.example.data.model.ChatMessage
import com.example.data.model.MediaType
import com.example.data.model.MessageThread
import com.example.data.model.MusicTrack
import com.example.data.model.UiState
import com.example.ui.components.MasterCardProfileAvatar
import com.example.ui.components.MusicPickerBottomSheet
import com.example.ui.components.MusicTrackBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.MasterCardAmber
import com.example.ui.theme.MasterCardRed
import com.example.util.CameraTarget
import com.example.util.PhotoUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

private data class PendingMediaDraft(
    val mediaType: MediaType,
    val thumbnailData: String?,
    val localMediaPath: String?
)

@Composable
fun MessagesScreen(
    threadsState: UiState<List<MessageThread>>,
    channels: List<ChannelProfile>,
    observeMessages: (String) -> Flow<UiState<List<ChatMessage>>>,
    onStartThread: (
        peerName: String,
        peerHandle: String,
        peerAvatarPreset: AvatarPreset,
        peerVerified: Boolean,
        initialMessage: String,
        mediaType: MediaType?,
        mediaData: String?,
        localMediaPath: String?,
        musicTrack: MusicTrack?,
        onCreated: (String) -> Unit
    ) -> Unit,
    onSendMessage: (
        threadId: String,
        text: String,
        mediaType: MediaType?,
        mediaData: String?,
        localMediaPath: String?,
        musicTrack: MusicTrack?
    ) -> Unit
) {
    var activeThread by remember { mutableStateOf<MessageThread?>(null) }
    var showNewChatSheet by remember { mutableStateOf(false) }

    val openThread = activeThread
    if (openThread != null) {
        BackHandler { activeThread = null }
        ThreadConversationView(
            thread = openThread,
            messagesFlow = observeMessages(openThread.id),
            onBack = { activeThread = null },
            onSend = { text, mediaType, mediaData, localMediaPath, musicTrack ->
                onSendMessage(openThread.id, text, mediaType, mediaData, localMediaPath, musicTrack)
            }
        )
    } else {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Messages", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = "Send music, captioned photos/videos & chats",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { showNewChatSheet = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MasterCardRed,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("messages_new_chat_button")
                        ) {
                            Icon(Icons.Filled.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Chat")
                        }
                    }
                }

                when (threadsState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is UiState.Error -> {
                        item { Text(threadsState.message, color = MaterialTheme.colorScheme.error) }
                    }
                    is UiState.Success -> {
                        if (threadsState.data.isEmpty()) {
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
                                        Icon(
                                            imageVector = Icons.Filled.Forum,
                                            contentDescription = null,
                                            tint = MasterCardRed,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        Text("No Messages Yet", style = MaterialTheme.typography.titleLarge)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Start a chat to send Music (ROSÉ Bruno Mars - APT.) or Media with a Caption.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(16.dp))
                                        Button(
                                            onClick = { showNewChatSheet = true },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MasterCardRed,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text("Start a Message")
                                        }
                                    }
                                }
                            }
                        } else {
                            items(threadsState.data, key = { it.id }) { thread ->
                                ThreadRowCard(
                                    thread = thread,
                                    onClick = { activeThread = thread }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewChatSheet) {
        NewMessageSheet(
            channels = channels,
            onDismiss = { showNewChatSheet = false },
            onStart = { name, handle, preset, verified, text, mediaType, mediaData, localPath, musicTrack ->
                onStartThread(
                    name, handle, preset, verified,
                    text, mediaType, mediaData, localPath, musicTrack
                ) { newId ->
                    showNewChatSheet = false
                    val created = (threadsState as? UiState.Success)?.data?.firstOrNull { it.id == newId }
                    if (created != null) {
                        activeThread = created
                    } else {
                        activeThread = MessageThread(
                            id = newId,
                            peerName = name,
                            peerHandle = handle,
                            peerAvatarPreset = preset.name,
                            peerVerified = verified
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun ThreadRowCard(
    thread: MessageThread,
    onClick: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("MMM d", Locale.US) }
    val dateText = remember(thread.updatedAt, thread.createdAt) {
        (thread.updatedAt ?: thread.createdAt)?.toDate()?.let { formatter.format(it) } ?: "Now"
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
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MasterCardProfileAvatar(
                avatarPreset = thread.resolvedPreset(),
                customPhotoData = null,
                verified = thread.peerVerified,
                size = 48.dp,
                showWordmarkInEmblem = false
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = thread.peerName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (thread.peerVerified) {
                        Spacer(Modifier.width(4.dp))
                        VerifiedBadge(size = 14.dp)
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = thread.lastMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ThreadConversationView(
    thread: MessageThread,
    messagesFlow: Flow<UiState<List<ChatMessage>>>,
    onBack: () -> Unit,
    onSend: (
        text: String,
        mediaType: MediaType?,
        mediaData: String?,
        localMediaPath: String?,
        musicTrack: MusicTrack?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messagesState by messagesFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)

    var draft by remember { mutableStateOf("") }
    var pendingMusic by remember { mutableStateOf<MusicTrack?>(null) }
    var pendingMedia by remember { mutableStateOf<PendingMediaDraft?>(null) }
    var isProcessingMedia by remember { mutableStateOf(false) }
    var showMusicSheet by remember { mutableStateOf(false) }
    var showMediaSheet by remember { mutableStateOf(false) }
    var pendingCameraPhoto by remember { mutableStateOf<CameraTarget?>(null) }
    var pendingCameraVideo by remember { mutableStateOf<CameraTarget?>(null) }

    val handlePhoto: (Uri) -> Unit = { uri ->
        isProcessingMedia = true
        scope.launch {
            val encoded = PhotoUtils.encodeFeedPhotoToDataUri(context, uri)
            if (encoded != null) {
                pendingMedia = PendingMediaDraft(MediaType.PHOTO, encoded, null)
            }
            isProcessingMedia = false
        }
    }
    val handleVideo: (Uri) -> Unit = { uri ->
        isProcessingMedia = true
        scope.launch {
            val processed = PhotoUtils.processVideoUri(context, uri)
            pendingMedia = PendingMediaDraft(
                mediaType = MediaType.VIDEO,
                thumbnailData = processed.thumbnailDataUri,
                localMediaPath = processed.localVideoPath
            )
            isProcessingMedia = false
        }
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) handlePhoto(uri) }
    )
    val pickVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) handleVideo(uri) }
    )
    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { ok ->
            val target = pendingCameraPhoto
            pendingCameraPhoto = null
            if (ok && target != null) handlePhoto(target.uri)
        }
    )
    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo(),
        onResult = { ok ->
            val target = pendingCameraVideo
            pendingCameraVideo = null
            if (ok && target != null) handleVideo(target.uri)
        }
    )

    val canSend = !isProcessingMedia &&
        (draft.isNotBlank() || pendingMusic != null || pendingMedia != null)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Messages")
            }
            MasterCardProfileAvatar(
                avatarPreset = thread.resolvedPreset(),
                customPhotoData = null,
                verified = thread.peerVerified,
                size = 38.dp,
                showWordmarkInEmblem = false
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(thread.peerName, style = MaterialTheme.typography.titleMedium)
                    if (thread.peerVerified) {
                        Spacer(Modifier.width(4.dp))
                        VerifiedBadge(size = 14.dp)
                    }
                }
                Text(
                    text = thread.peerHandle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (val state = messagesState) {
                is UiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                is UiState.Error -> Text(
                    state.message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center)
                )
                is UiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.data, key = { it.id }) { msg ->
                            ChatMessageBubble(msg = msg)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Pending Music / Media Attachment Preview with Caption Hint
        if (isProcessingMedia || pendingMusic != null || pendingMedia != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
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
                                    text = "${media.mediaType.displayName} attached",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "Type a caption below and tap Send",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { pendingMedia = null }) {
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
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            IconButton(onClick = { pendingMusic = null }) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove Music")
                            }
                        }
                    }
                }
            }
        }

        // Composer Quick Actions: Add Music | Add Media
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = { showMusicSheet = true },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = MasterCardAmber,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Add Music") },
                modifier = Modifier.testTag("messages_add_music_button")
            )
            AssistChip(
                onClick = { showMediaSheet = true },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = null,
                        tint = MasterCardRed,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Add Caption Media") },
                modifier = Modifier.testTag("messages_add_media_button")
            )
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(500) },
                placeholder = {
                    Text(
                        if (pendingMedia != null) "Add caption for media..."
                        else if (pendingMusic != null) "Add caption with music..."
                        else "Write a message or caption..."
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("messages_caption_input")
            )
            Surface(
                color = if (canSend) MasterCardRed else MaterialTheme.colorScheme.surfaceVariant,
                shape = CircleShape,
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(
                    onClick = {
                        if (canSend) {
                            onSend(
                                draft.trim(),
                                pendingMedia?.mediaType,
                                pendingMedia?.thumbnailData,
                                pendingMedia?.localMediaPath,
                                pendingMusic
                            )
                            draft = ""
                            pendingMedia = null
                            pendingMusic = null
                        }
                    },
                    enabled = canSend,
                    modifier = Modifier.testTag("messages_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send Message",
                        tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showMusicSheet) {
        MusicPickerBottomSheet(
            selectedTrack = pendingMusic,
            onDismiss = { showMusicSheet = false },
            onSelectTrack = { track ->
                pendingMusic = track
                showMusicSheet = false
            }
        )
    }

    if (showMediaSheet) {
        MediaSourcePickerSheet(
            onDismiss = { showMediaSheet = false },
            onPickPhoto = {
                showMediaSheet = false
                pickPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onPickVideo = {
                showMediaSheet = false
                pickVideoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
            onCameraPhoto = {
                showMediaSheet = false
                val target = PhotoUtils.createCameraPhotoTarget(context)
                pendingCameraPhoto = target
                takePhotoLauncher.launch(target.uri)
            },
            onCameraVideo = {
                showMediaSheet = false
                val target = PhotoUtils.createCameraVideoTarget(context)
                pendingCameraVideo = target
                captureVideoLauncher.launch(target.uri)
            }
        )
    }
}

@Composable
private fun ChatMessageBubble(msg: ChatMessage) {
    val thumbBitmap = remember(msg.mediaData) {
        PhotoUtils.decodeDataUriToBitmap(msg.mediaData)?.asImageBitmap()
    }
    val hasLocalVideo = remember(msg.localMediaPath) {
        !msg.localMediaPath.isNullOrBlank() && File(msg.localMediaPath).exists()
    }
    val isVideo = msg.resolvedMediaType() == MediaType.VIDEO || msg.resolvedMediaType() == MediaType.SHORT
    var isPlayingVideo by remember(msg.id) { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (msg.outgoing) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (msg.outgoing) MasterCardRed else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (thumbBitmap != null || hasLocalVideo) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isVideo && isPlayingVideo && hasLocalVideo) {
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        setVideoURI(Uri.fromFile(File(msg.localMediaPath!!)))
                                        val controller = MediaController(ctx)
                                        controller.setAnchorView(this)
                                        setMediaController(controller)
                                        setOnCompletionListener { isPlayingVideo = false }
                                        start()
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            if (thumbBitmap != null) {
                                Image(
                                    bitmap = thumbBitmap,
                                    contentDescription = msg.text.ifBlank { "Shared media" },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (isVideo && hasLocalVideo) {
                                Surface(
                                    onClick = { isPlayingVideo = true },
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.65f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Play Video", tint = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }

                val musicLabel = msg.formattedMusic()
                if (musicLabel != null) {
                    MusicTrackBadge(
                        musicId = msg.musicId,
                        musicLabel = musicLabel,
                        darkSurface = msg.outgoing
                    )
                }

                if (msg.text.isNotBlank()) {
                    Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (msg.outgoing) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MediaSourcePickerSheet(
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
            Text("Attach Media", style = MaterialTheme.typography.headlineMedium)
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
                    Text("Camera Video")
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewMessageSheet(
    channels: List<ChannelProfile>,
    onDismiss: () -> Unit,
    onStart: (
        peerName: String,
        peerHandle: String,
        peerAvatarPreset: AvatarPreset,
        peerVerified: Boolean,
        initialMessage: String,
        mediaType: MediaType?,
        mediaData: String?,
        localMediaPath: String?,
        musicTrack: MusicTrack?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var recipientName by remember { mutableStateOf("MasterCard Official") }
    var recipientHandle by remember { mutableStateOf("@mastercard") }
    var message by remember { mutableStateOf("") }
    var selectedMusic by remember { mutableStateOf<MusicTrack?>(null) }
    var pendingMedia by remember { mutableStateOf<PendingMediaDraft?>(null) }
    var showMusicSheet by remember { mutableStateOf(false) }
    var showMediaSheet by remember { mutableStateOf(false) }
    var pendingCameraPhoto by remember { mutableStateOf<CameraTarget?>(null) }
    var pendingCameraVideo by remember { mutableStateOf<CameraTarget?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val handlePhoto: (Uri) -> Unit = { uri ->
        scope.launch {
            PhotoUtils.encodeFeedPhotoToDataUri(context, uri)?.let { encoded ->
                pendingMedia = PendingMediaDraft(MediaType.PHOTO, encoded, null)
            }
        }
    }
    val handleVideo: (Uri) -> Unit = { uri ->
        scope.launch {
            val processed = PhotoUtils.processVideoUri(context, uri)
            pendingMedia = PendingMediaDraft(MediaType.VIDEO, processed.thumbnailDataUri, processed.localVideoPath)
        }
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) handlePhoto(uri) }
    )
    val pickVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) handleVideo(uri) }
    )
    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { ok ->
            val target = pendingCameraPhoto
            pendingCameraPhoto = null
            if (ok && target != null) handlePhoto(target.uri)
        }
    )
    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo(),
        onResult = { ok ->
            val target = pendingCameraVideo
            pendingCameraVideo = null
            if (ok && target != null) handleVideo(target.uri)
        }
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("New Direct Message", style = MaterialTheme.typography.headlineMedium)

            if (channels.isNotEmpty()) {
                Text(
                    text = "Quick Select Channel",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                channels.take(3).forEach { ch ->
                    Surface(
                        onClick = {
                            recipientName = ch.displayName
                            recipientHandle = ch.handle
                        },
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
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

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = { showMusicSheet = true },
                    leadingIcon = { Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MasterCardAmber, modifier = Modifier.size(16.dp)) },
                    label = { Text(selectedMusic?.displayLabel ?: "Add Music") }
                )
                AssistChip(
                    onClick = { showMediaSheet = true },
                    leadingIcon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = MasterCardRed, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (pendingMedia != null) "${pendingMedia?.mediaType?.displayName} Ready" else "Add Media") }
                )
            }

            OutlinedTextField(
                value = message,
                onValueChange = { message = it.take(500) },
                label = { Text(if (pendingMedia != null) "Caption" else "Message / Caption") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            if (errorMsg != null) {
                Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    when {
                        recipientName.isBlank() -> errorMsg = "Enter recipient name."
                        recipientHandle.length < 2 -> errorMsg = "Enter recipient handle."
                        message.isBlank() && selectedMusic == null && pendingMedia == null ->
                            errorMsg = "Write a message, add music, or attach media."
                        else -> {
                            errorMsg = null
                            onStart(
                                recipientName,
                                recipientHandle,
                                AvatarPreset.MASTERCARD_EMBLEM,
                                true,
                                message,
                                pendingMedia?.mediaType,
                                pendingMedia?.thumbnailData,
                                pendingMedia?.localMediaPath,
                                selectedMusic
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
            ) {
                Text("Send Message")
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showMusicSheet) {
        MusicPickerBottomSheet(
            selectedTrack = selectedMusic,
            onDismiss = { showMusicSheet = false },
            onSelectTrack = { track ->
                selectedMusic = track
                showMusicSheet = false
            }
        )
    }

    if (showMediaSheet) {
        MediaSourcePickerSheet(
            onDismiss = { showMediaSheet = false },
            onPickPhoto = {
                showMediaSheet = false
                pickPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onPickVideo = {
                showMediaSheet = false
                pickVideoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
            onCameraPhoto = {
                showMediaSheet = false
                val target = PhotoUtils.createCameraPhotoTarget(context)
                pendingCameraPhoto = target
                takePhotoLauncher.launch(target.uri)
            },
            onCameraVideo = {
                showMediaSheet = false
                val target = PhotoUtils.createCameraVideoTarget(context)
                pendingCameraVideo = target
                captureVideoLauncher.launch(target.uri)
            }
        )
    }
}
