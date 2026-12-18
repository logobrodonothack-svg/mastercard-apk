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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.audio.MusicTrackPlayer
import com.example.data.model.AvatarPreset
import com.example.data.model.ChannelProfile
import com.example.data.model.ChatMessage
import com.example.data.model.MediaType
import com.example.data.model.MessageThread
import com.example.data.model.MusicCatalog
import com.example.data.model.MusicTrack
import com.example.data.model.UiState
import com.example.ui.components.CameraCaptureMode
import com.example.ui.components.CameraCaptureStudioDialog
import com.example.ui.components.MasterCardProfileAvatar
import com.example.ui.components.MusicPickerBottomSheet
import com.example.ui.components.MusicTrackBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.MasterCardAmber
import com.example.ui.theme.MasterCardRed
import com.example.util.PhotoUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun MessagesScreen(
    threadsState: UiState<List<MessageThread>>,
    channels: List<ChannelProfile>,
    uploadedTracks: List<MusicTrack> = emptyList(),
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeThread by remember { mutableStateOf<MessageThread?>(null) }
    var showNewChatSheet by remember { mutableStateOf(false) }
    var newChatInitialMusic by remember { mutableStateOf<MusicTrack?>(null) }
    var newChatOpenMedia by remember { mutableStateOf(false) }

    // Shared media/music state for NewMessageSheet so it survives CameraX / Gallery launches cleanly
    var draftMusic by remember { mutableStateOf<MusicTrack?>(null) }
    var draftMedia by remember { mutableStateOf<PendingMediaDraft?>(null) }
    var isProcessingNewMedia by remember { mutableStateOf(false) }
    var showNewMusicSheet by remember { mutableStateOf(false) }
    var showNewMediaSheet by remember { mutableStateOf(false) }
    var newCameraStudioMode by remember { mutableStateOf<CameraCaptureMode?>(null) }

    val handleNewPhoto: (Uri) -> Unit = { uri ->
        isProcessingNewMedia = true
        scope.launch {
            PhotoUtils.encodeFeedPhotoToDataUri(context, uri)?.let { encoded ->
                draftMedia = PendingMediaDraft(MediaType.PHOTO, encoded, null)
            }
            isProcessingNewMedia = false
        }
    }
    val handleNewVideo: (Uri) -> Unit = { uri ->
        isProcessingNewMedia = true
        scope.launch {
            val processed = PhotoUtils.processVideoUri(context, uri)
            draftMedia = PendingMediaDraft(
                mediaType = MediaType.SHORT,
                thumbnailData = processed.thumbnailDataUri,
                localMediaPath = processed.localVideoPath
            )
            isProcessingNewMedia = false
        }
    }

    val pickNewPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) handleNewPhoto(uri) }
    )
    val pickNewVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) handleNewVideo(uri) }
    )

    val openNewChatWith = { presetMusic: MusicTrack?, promptMedia: Boolean ->
        draftMusic = presetMusic
        draftMedia = null
        newChatInitialMusic = presetMusic
        newChatOpenMedia = promptMedia
        showNewChatSheet = true
        if (promptMedia) {
            showNewMediaSheet = true
        }
    }

    val openThread = activeThread
    if (openThread != null) {
        BackHandler { activeThread = null }
        ThreadConversationView(
            thread = openThread,
            uploadedTracks = uploadedTracks,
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
                                text = "Add Music or Caption Media and tap Send",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { openNewChatWith(null, false) },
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

                // Prominent Messages Page Quick Actions: Add Music -> Send | Add Caption Media -> Send
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { openNewChatWith(MusicCatalog.featuredAptTrack, false) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("messages_home_add_music_send")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = MasterCardAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Add Music • Send", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { openNewChatWith(null, true) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("messages_home_add_media_send")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = null,
                                tint = MasterCardRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Caption Media • Send", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                            text = "Send ROSÉ Bruno Mars - APT or a Photo/Video with a Caption in one tap.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(16.dp))
                                        Button(
                                            onClick = { openNewChatWith(MusicCatalog.featuredAptTrack, false) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MasterCardRed,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text("Send Music or Media")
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
            initialMusic = newChatInitialMusic,
            openMediaPickerImmediately = newChatOpenMedia,
            pendingMedia = draftMedia,
            isProcessingMedia = isProcessingNewMedia,
            selectedMusic = draftMusic,
            onMusicChanged = { draftMusic = it },
            onClearMedia = { draftMedia = null },
            onRequestMusicPicker = { showNewMusicSheet = true },
            onRequestMediaPicker = { showNewMediaSheet = true },
            onDismiss = {
                MusicTrackPlayer.stop()
                showNewChatSheet = false
            },
            onStart = { name, handle, preset, verified, text ->
                val media = draftMedia
                val music = draftMusic
                onStartThread(
                    name, handle, preset, verified,
                    text, media?.mediaType, media?.thumbnailData, media?.localMediaPath, music
                ) { newId ->
                    showNewChatSheet = false
                    draftMedia = null
                    draftMusic = null
                    val created = (threadsState as? UiState.Success)?.data?.firstOrNull { it.id == newId }
                    activeThread = created ?: MessageThread(
                        id = newId,
                        peerName = name,
                        peerHandle = handle,
                        peerAvatarPreset = preset.name,
                        peerVerified = verified
                    )
                }
            }
        )
    }

    if (showNewMusicSheet) {
        MusicPickerBottomSheet(
            selectedTrack = draftMusic,
            uploadedTracks = uploadedTracks,
            onDismiss = { showNewMusicSheet = false },
            onSelectTrack = { track ->
                draftMusic = track
                showNewMusicSheet = false
            }
        )
    }

    if (showNewMediaSheet) {
        MediaSourcePickerSheet(
            onDismiss = { showNewMediaSheet = false },
            onPickPhoto = {
                showNewMediaSheet = false
                pickNewPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onPickVideo = {
                showNewMediaSheet = false
                pickNewVideoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
            onCameraPhoto = {
                showNewMediaSheet = false
                newCameraStudioMode = CameraCaptureMode.PHOTO
            },
            onCameraVideo = {
                showNewMediaSheet = false
                newCameraStudioMode = CameraCaptureMode.SHORT_VIDEO
            }
        )
    }

    val studioMode = newCameraStudioMode
    if (studioMode != null) {
        CameraCaptureStudioDialog(
            initialMode = studioMode,
            selectedMusic = draftMusic,
            uploadedTracks = uploadedTracks,
            onMusicChanged = { draftMusic = it },
            onDismiss = { newCameraStudioMode = null },
            onPhotoCaptured = { uri ->
                newCameraStudioMode = null
                handleNewPhoto(uri)
            },
            onVideoCaptured = { uri ->
                newCameraStudioMode = null
                handleNewVideo(uri)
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
    uploadedTracks: List<MusicTrack>,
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
    val listState = rememberLazyListState()

    var draft by remember { mutableStateOf("") }
    var pendingMusic by remember { mutableStateOf<MusicTrack?>(null) }
    var pendingMedia by remember { mutableStateOf<PendingMediaDraft?>(null) }
    var isProcessingMedia by remember { mutableStateOf(false) }
    var showMusicSheet by remember { mutableStateOf(false) }
    var showMediaSheet by remember { mutableStateOf(false) }
    var cameraStudioMode by remember { mutableStateOf<CameraCaptureMode?>(null) }

    LaunchedEffect((messagesState as? UiState.Success)?.data?.size) {
        val count = (messagesState as? UiState.Success)?.data?.size ?: 0
        if (count > 0) {
            listState.animateScrollToItem(count - 1)
        }
    }

    val handlePhoto: (Uri) -> Unit = { uri ->
        isProcessingMedia = true
        scope.launch {
            PhotoUtils.encodeFeedPhotoToDataUri(context, uri)?.let { encoded ->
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
                mediaType = MediaType.SHORT,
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
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.data, key = { it.id }) { msg ->
                            val matchedTrack = remember(msg.musicId, uploadedTracks) {
                                uploadedTracks.firstOrNull { it.id == msg.musicId }
                            }
                            ChatMessageBubble(msg = msg, matchedTrack = matchedTrack)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        PendingAttachmentsPreview(
            isProcessingMedia = isProcessingMedia,
            pendingMedia = pendingMedia,
            pendingMusic = pendingMusic,
            onClearMedia = { pendingMedia = null },
            onClearMusic = {
                MusicTrackPlayer.stop()
                pendingMusic = null
            }
        )

        // Quick Actions: 1-tap ROSÉ Bruno Mars - APT | Add Music | Add Caption Media
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = { showMusicSheet = true },
                leadingIcon = {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MasterCardAmber, modifier = Modifier.size(16.dp))
                },
                label = { Text("Add Music") },
                modifier = Modifier.testTag("messages_add_music_button")
            )
            AssistChip(
                onClick = {
                    val apt = MusicCatalog.featuredAptTrack
                    val next = if (pendingMusic?.id == apt.id) null else apt
                    pendingMusic = next
                    if (next != null) MusicTrackPlayer.play(next.id, scope) else MusicTrackPlayer.stop()
                },
                leadingIcon = {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MasterCardAmber, modifier = Modifier.size(16.dp))
                },
                label = { Text("ROSÉ Bruno Mars - APT") },
                modifier = Modifier.testTag("messages_apt_music_chip")
            )
            AssistChip(
                onClick = { showMediaSheet = true },
                leadingIcon = {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = MasterCardRed, modifier = Modifier.size(16.dp))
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
            Button(
                onClick = {
                    if (canSend) {
                        MusicTrackPlayer.stop()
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = MasterCardRed,
                    contentColor = Color.White,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("messages_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("Send")
            }
        }
    }

    if (showMusicSheet) {
        MusicPickerBottomSheet(
            selectedTrack = pendingMusic,
            uploadedTracks = uploadedTracks,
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
                cameraStudioMode = CameraCaptureMode.PHOTO
            },
            onCameraVideo = {
                showMediaSheet = false
                cameraStudioMode = CameraCaptureMode.SHORT_VIDEO
            }
        )
    }

    val studioMode = cameraStudioMode
    if (studioMode != null) {
        CameraCaptureStudioDialog(
            initialMode = studioMode,
            selectedMusic = pendingMusic,
            uploadedTracks = uploadedTracks,
            onMusicChanged = { pendingMusic = it },
            onDismiss = { cameraStudioMode = null },
            onPhotoCaptured = { uri ->
                cameraStudioMode = null
                handlePhoto(uri)
            },
            onVideoCaptured = { uri ->
                cameraStudioMode = null
                handleVideo(uri)
            }
        )
    }
}

@Composable
private fun ChatMessageBubble(msg: ChatMessage, matchedTrack: MusicTrack? = null) {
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
                        darkSurface = msg.outgoing,
                        coverImageData = matchedTrack?.coverImageData,
                        localAudioPath = matchedTrack?.localAudioPath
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
