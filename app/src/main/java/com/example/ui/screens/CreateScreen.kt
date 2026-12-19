package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.MusicTrackPlayer
import com.example.data.model.ChannelProfile
import com.example.data.model.DraftCarouselItem
import com.example.data.model.MediaType
import com.example.data.model.MusicCatalog
import com.example.data.model.MusicTrack
import com.example.data.model.UserAccount
import com.example.ui.components.CameraCaptureMode
import com.example.ui.components.CameraCaptureStudioDialog
import com.example.ui.components.MusicPickerBottomSheet
import com.example.ui.components.MusicTrackBadge
import com.example.ui.components.formatDuration
import com.example.ui.theme.MasterCardAmber
import com.example.ui.theme.MasterCardRed
import com.example.ui.theme.ObsidianBlack
import com.example.util.PhotoUtils
import kotlinx.coroutines.launch
import java.util.UUID

private const val MAX_MULTI_PICK_ITEMS = 100

@Composable
fun CreateScreen(
    account: UserAccount?,
    channels: List<ChannelProfile> = emptyList(),
    isSaving: Boolean,
    initialMediaType: MediaType = MediaType.SHORT,
    uploadedTracks: List<MusicTrack> = emptyList(),
    onPublish: (
        mediaType: MediaType,
        title: String,
        caption: String,
        thumbnailData: String?,
        localMediaPath: String?,
        durationSeconds: Long,
        musicTrack: MusicTrack?,
        slideMediaTypes: List<String>,
        slideLocalPaths: List<String>
    ) -> Unit,
    onPublishMultiple: (
        items: List<DraftCarouselItem>,
        title: String,
        caption: String,
        musicTrack: MusicTrack?
    ) -> Unit,
    onUploadMusicMp3: (
        title: String,
        artist: String,
        caption: String,
        coverImageData: String?,
        localAudioPath: String?,
        fileName: String,
        durationSeconds: Long
    ) -> Unit,
    onScheduleUpload: (
        mediaType: MediaType,
        title: String,
        caption: String,
        scheduledAtMillis: Long,
        musicTrack: MusicTrack?,
        thumbnailData: String?,
        localMediaPath: String?,
        durationSeconds: Long
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onOpenUploadSchedule: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val playingId by MusicTrackPlayer.playingTrackId.collectAsStateWithLifecycle()

    var selectedType by remember(initialMediaType) { mutableStateOf(initialMediaType) }
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf(account?.fullName?.ifBlank { "MasterCard Creator" } ?: "MasterCard Creator") }
    var caption by remember { mutableStateOf("") }
    var thumbnailData by remember { mutableStateOf<String?>(null) }
    var localMediaPath by remember { mutableStateOf<String?>(null) }
    var mp3FileName by remember { mutableStateOf<String?>(null) }
    var durationSeconds by remember { mutableLongStateOf(0L) }
    var draftItems by remember { mutableStateOf<List<DraftCarouselItem>>(emptyList()) }
    var multiPublishMode by remember { mutableStateOf(MultiPublishMode.CAROUSEL) }
    var selectedMusic by remember { mutableStateOf<MusicTrack?>(MusicCatalog.featuredAptTrack) }
    var showMusicSheet by remember { mutableStateOf(false) }
    var activeCameraMode by remember { mutableStateOf<CameraCaptureMode?>(null) }
    var isProcessingMedia by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { MusicTrackPlayer.stop() }
    }

    val handleVideoUri: (Uri) -> Unit = { uri ->
        isProcessingMedia = true
        scope.launch {
            val processed = PhotoUtils.processVideoUri(context, uri)
            if (selectedType == MediaType.PHOTO || selectedType == MediaType.MUSIC) {
                selectedType = MediaType.SHORT
            }
            draftItems = emptyList()
            thumbnailData = processed.thumbnailDataUri
            localMediaPath = processed.localVideoPath
            mp3FileName = null
            durationSeconds = processed.durationSeconds
            errorMsg = null
            isProcessingMedia = false
        }
    }

    // Video-only custom thumbnail picker (does NOT overwrite selectedType or localMediaPath)
    val handleVideoThumbnailUri: (Uri) -> Unit = { uri ->
        isProcessingMedia = true
        scope.launch {
            val encoded = PhotoUtils.encodeFeedPhotoToDataUri(context, uri)
            if (encoded != null) {
                thumbnailData = encoded
                errorMsg = null
            } else {
                errorMsg = "Could not load selected video thumbnail."
            }
            isProcessingMedia = false
        }
    }

    val handlePhotoOrCoverUri: (Uri) -> Unit = { uri ->
        isProcessingMedia = true
        scope.launch {
            val encoded = PhotoUtils.encodeFeedPhotoToDataUri(context, uri)
            if (encoded != null) {
                if (selectedType != MediaType.MUSIC) {
                    val savedPath = PhotoUtils.saveFeedPhotoToFile(context, uri)
                    selectedType = MediaType.PHOTO
                    localMediaPath = savedPath
                    mp3FileName = null
                    durationSeconds = 0L
                    draftItems = listOf(
                        DraftCarouselItem(
                            id = UUID.randomUUID().toString(),
                            mediaType = MediaType.PHOTO,
                            localMediaPath = savedPath,
                            previewThumbDataUri = encoded,
                            durationSeconds = 0L
                        )
                    )
                }
                thumbnailData = encoded
                errorMsg = null
            } else {
                errorMsg = "Could not load selected image."
            }
            isProcessingMedia = false
        }
    }

    val handleMultipleUris: (List<Uri>) -> Unit = { uris ->
        if (uris.isNotEmpty()) {
            isProcessingMedia = true
            scope.launch {
                val remainingCapacity = (MAX_MULTI_PICK_ITEMS - draftItems.size).coerceAtLeast(0)
                val targetUris = uris.take(remainingCapacity)
                val added = mutableListOf<DraftCarouselItem>()
                targetUris.forEachIndexed { idx, uri ->
                    val mime = context.contentResolver.getType(uri).orEmpty()
                    if (mime.startsWith("video/", ignoreCase = true)) {
                        val vid = PhotoUtils.processVideoUri(context, uri)
                        val needInlineThumb = draftItems.isEmpty() && idx == 0
                        added += DraftCarouselItem(
                            id = UUID.randomUUID().toString(),
                            mediaType = MediaType.VIDEO,
                            localMediaPath = vid.localVideoPath,
                            previewThumbDataUri = vid.thumbnailDataUri?.takeIf { needInlineThumb || targetUris.size <= 12 },
                            durationSeconds = vid.durationSeconds
                        )
                    } else {
                        val localPath = PhotoUtils.saveFeedPhotoToFile(context, uri)
                        val previewThumb = if ((draftItems.isEmpty() && idx == 0) || targetUris.size <= 12) {
                            PhotoUtils.encodeFeedPhotoToDataUri(context, uri)
                        } else {
                            null
                        }
                        if (localPath != null || previewThumb != null) {
                            added += DraftCarouselItem(
                                id = UUID.randomUUID().toString(),
                                mediaType = MediaType.PHOTO,
                                localMediaPath = localPath,
                                previewThumbDataUri = previewThumb,
                                durationSeconds = 0L
                            )
                        }
                    }
                }
                val combined = (draftItems + added).take(MAX_MULTI_PICK_ITEMS)
                draftItems = combined
                if (combined.size == 1) {
                    val only = combined.first()
                    selectedType = only.mediaType
                    thumbnailData = only.previewThumbDataUri
                    localMediaPath = only.localMediaPath
                    durationSeconds = only.durationSeconds
                } else if (combined.size > 1) {
                    val first = combined.first()
                    selectedType = if (combined.all { it.mediaType == MediaType.VIDEO }) MediaType.VIDEO else MediaType.PHOTO
                    thumbnailData = first.previewThumbDataUri
                    localMediaPath = first.localMediaPath
                    durationSeconds = combined.sumOf { it.durationSeconds }.coerceAtMost(3600L)
                }
                errorMsg = if (uris.size > remainingCapacity) {
                    "Added $remainingCapacity items (maximum $MAX_MULTI_PICK_ITEMS items)."
                } else {
                    null
                }
                isProcessingMedia = false
            }
        }
    }

    val handleAudioUri: (Uri) -> Unit = { uri ->
        isProcessingMedia = true
        scope.launch {
            val processed = PhotoUtils.processAudioUri(context, uri)
            selectedType = MediaType.MUSIC
            draftItems = emptyList()
            localMediaPath = processed.localAudioPath
            mp3FileName = processed.fileName
            durationSeconds = processed.durationSeconds.coerceAtLeast(15L)
            if (title.isBlank() && !processed.extractedTitle.isNullOrBlank()) {
                title = processed.extractedTitle.take(100)
            }
            if (!processed.extractedArtist.isNullOrBlank()) {
                artist = processed.extractedArtist.take(100)
            }
            if (thumbnailData == null && !processed.embeddedCoverDataUri.isNullOrBlank()) {
                thumbnailData = processed.embeddedCoverDataUri
            }
            errorMsg = if (processed.localAudioPath == null) {
                "Selected file metadata loaded, but audio stream could not be copied."
            } else {
                null
            }
            isProcessingMedia = false
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) handlePhotoOrCoverUri(uri) }
    )

    val videoThumbnailPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) handleVideoThumbnailUri(uri) }
    )

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) handleVideoUri(uri) }
    )

    val multiVisualPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = MAX_MULTI_PICK_ITEMS),
        onResult = { uris -> handleMultipleUris(uris) }
    )

    val mp3PickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) handleAudioUri(uri) }
    )

    val previewBitmap = remember(thumbnailData, localMediaPath, selectedType) {
        PhotoUtils.decodeDataUriToBitmap(thumbnailData)?.asImageBitmap()
            ?: if (selectedType == MediaType.PHOTO) {
                PhotoUtils.decodeLocalImageFile(localMediaPath, 720)?.asImageBitmap()
            } else {
                null
            }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = when {
                            draftItems.size > 1 && multiPublishMode == MultiPublishMode.CAROUSEL ->
                                "Create Carousel (${draftItems.size})"
                            draftItems.size > 1 ->
                                "Add Multiple Posts (${draftItems.size})"
                            selectedType == MediaType.SHORT -> "Upload Short"
                            selectedType == MediaType.MUSIC -> "Upload Music MP3"
                            selectedType == MediaType.PHOTO -> "Upload Photo"
                            else -> "Upload Video"
                        },
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = when (selectedType) {
                            MediaType.MUSIC -> "Pick an MP3 track, add Cover Image, and publish to Home & /u/channel/"
                            else -> "Select up to 100 Photos/Videos, create Carousels, or add Video Thumbnails with @mentions & #hashtags"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(MediaType.SHORT, MediaType.VIDEO, MediaType.PHOTO, MediaType.MUSIC).forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                MusicTrackPlayer.stop()
                                selectedType = type
                                if (type == MediaType.MUSIC) {
                                    draftItems = emptyList()
                                } else {
                                    mp3FileName = null
                                    if (type == MediaType.PHOTO && draftItems.size <= 1) {
                                        durationSeconds = 0L
                                    }
                                }
                            },
                            label = {
                                Text(
                                    when (type) {
                                        MediaType.SHORT -> "Upload Short"
                                        MediaType.VIDEO -> "Video"
                                        MediaType.PHOTO -> "Photo"
                                        MediaType.MUSIC -> "Music MP3"
                                    }
                                )
                            },
                            modifier = Modifier.testTag("create_type_${type.name.lowercase()}")
                        )
                    }
                }
            }

            if (selectedType == MediaType.MUSIC) {
                // Dedicated MP3 Upload & Cover Image Controls
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                mp3PickerLauncher.launch(arrayOf("audio/mpeg", "audio/mp3", "audio/*"))
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MasterCardRed,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("create_pick_mp3_button")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (mp3FileName != null) "Change MP3" else "Select MP3 File",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("create_add_cover_image_button")
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (thumbnailData != null) "Change Cover" else "Add Cover Image",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Cover Image + MP3 Audio Card Preview
                item {
                    val isPreviewPlaying = playingId == "draft_mp3_preview"
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(ObsidianBlack, MasterCardRed.copy(alpha = 0.7f), MasterCardAmber.copy(alpha = 0.45f))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    isProcessingMedia -> CircularProgressIndicator(color = Color.White)
                                    previewBitmap != null -> {
                                        Image(
                                            bitmap = previewBitmap,
                                            contentDescription = "Music Cover Image Preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.25f))
                                        )
                                    }
                                    else -> {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                imageVector = Icons.Filled.AudioFile,
                                                contentDescription = null,
                                                tint = MasterCardAmber,
                                                modifier = Modifier.size(44.dp)
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = "Tap Add Cover Image for Album Art",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color.White.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }

                                if (!localMediaPath.isNullOrBlank()) {
                                    Surface(
                                        onClick = {
                                            if (isPreviewPlaying) {
                                                MusicTrackPlayer.stop()
                                            } else {
                                                MusicTrackPlayer.play(
                                                    trackId = "draft_mp3_preview",
                                                    scope = scope,
                                                    localAudioPath = localMediaPath
                                                )
                                            }
                                        },
                                        shape = CircleShape,
                                        color = if (isPreviewPlaying) MasterCardRed else Color.Black.copy(alpha = 0.72f),
                                        border = BorderStroke(1.5.dp, Color.White),
                                        modifier = Modifier
                                            .size(56.dp)
                                            .testTag("create_mp3_preview_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isPreviewPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                contentDescription = if (isPreviewPlaying) "Stop MP3" else "Preview MP3",
                                                tint = Color.White,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    color = Color.Black.copy(alpha = 0.75f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = if (mp3FileName != null) {
                                            "MP3 • ${formatDuration(durationSeconds)}"
                                        } else {
                                            "COVER ART PREVIEW"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        tint = MasterCardAmber
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = mp3FileName ?: "No MP3 file chosen yet",
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (thumbnailData != null) {
                                    IconButton(onClick = { thumbnailData = null }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Remove Cover Image")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Camera Studio Row: Camera Short & Camera Photo
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (selectedType == MediaType.PHOTO) {
                                    selectedType = MediaType.SHORT
                                }
                                activeCameraMode = CameraCaptureMode.SHORT_VIDEO
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MasterCardRed,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("create_camera_video_button")
                        ) {
                            Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Camera Short", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = { activeCameraMode = CameraCaptureMode.PHOTO },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("create_camera_photo_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Camera Photo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                // Multi-select Photos/Videos (up to 100 items) for Carousel or Multiple Posts
                item {
                    OutlinedButton(
                        onClick = {
                            multiVisualPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("create_pick_multiple_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Collections,
                            contentDescription = null,
                            tint = MasterCardRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Pick Photos/Videos (Up to 100 • Carousel / Batch)")
                    }
                }

                // Single Gallery Picker Row: Pick Video / Pick Photo
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                videoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("create_pick_video_button")
                        ) {
                            Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick Video")
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("create_pick_photo_button")
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick Photo")
                        }
                    }
                }

                // Video-Only Custom Thumbnail Button (Hidden for Shorts, Photos & Multi-item Carousel)
                if (selectedType == MediaType.VIDEO && draftItems.size <= 1) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    videoThumbnailPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("create_add_video_thumbnail_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Image,
                                    contentDescription = null,
                                    tint = MasterCardRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (thumbnailData != null) "Change Video Thumbnail" else "Add Video Thumbnail",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (thumbnailData != null) {
                                IconButton(
                                    onClick = { thumbnailData = null },
                                    modifier = Modifier.testTag("create_clear_video_thumbnail_button")
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove Video Thumbnail")
                                }
                            }
                        }
                    }
                }

                // Selected Multiple Items / Carousel Strip & Publish Mode Toggle
                if (draftItems.isNotEmpty()) {
                    item {
                        MultiMediaSelectionCard(
                            items = draftItems,
                            publishMode = multiPublishMode,
                            maxItems = MAX_MULTI_PICK_ITEMS,
                            onSelectPublishMode = { multiPublishMode = it },
                            onAddMoreClicked = {
                                multiVisualPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            onRemoveItem = { removeId ->
                                val next = draftItems.filterNot { it.id == removeId }
                                draftItems = next
                                if (next.isEmpty()) {
                                    thumbnailData = null
                                    localMediaPath = null
                                    durationSeconds = 0L
                                } else {
                                    val first = next.first()
                                    thumbnailData = first.previewThumbDataUri
                                    localMediaPath = first.localMediaPath
                                }
                            },
                            onClearAll = {
                                draftItems = emptyList()
                                thumbnailData = null
                                localMediaPath = null
                                durationSeconds = 0L
                            }
                        )
                    }
                }

                // Add Music Section (Default/Featured: ROSÉ Bruno Mars - APT + Uploaded MP3s)
                item {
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        tint = MasterCardAmber
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Add Music", style = MaterialTheme.typography.titleMedium)
                                }
                                OutlinedButton(
                                    onClick = { showMusicSheet = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("create_add_music_button")
                                ) {
                                    Text(if (selectedMusic == null) "Add Music" else "Switch Track")
                                }
                            }

                            val music = selectedMusic
                            if (music != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    MusicTrackBadge(
                                        musicId = music.id,
                                        musicLabel = music.displayLabel,
                                        coverImageData = music.coverImageData,
                                        localAudioPath = music.localAudioPath,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    IconButton(onClick = { selectedMusic = null }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Remove Music")
                                    }
                                }
                            } else {
                                FilterChip(
                                    selected = false,
                                    onClick = { selectedMusic = MusicCatalog.featuredAptTrack },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.MusicNote,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("Add: ${MusicCatalog.featuredAptTrack.displayLabel}") },
                                    modifier = Modifier.testTag("create_quick_add_apt_chip")
                                )
                            }
                        }
                    }
                }

                // Single Media Preview Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(MaterialTheme.shapes.large)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                isProcessingMedia -> CircularProgressIndicator()
                                previewBitmap != null -> {
                                    Image(
                                        bitmap = previewBitmap,
                                        contentDescription = "Selected Media Preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(10.dp)
                                    ) {
                                        val pillText = when {
                                            draftItems.size > 1 && multiPublishMode == MultiPublishMode.CAROUSEL ->
                                                "CAROUSEL • ${draftItems.size} ITEMS"
                                            draftItems.size > 1 ->
                                                "BATCH • ${draftItems.size} POSTS"
                                            selectedType == MediaType.PHOTO -> "PHOTO READY"
                                            else -> "${selectedType.displayName.uppercase()} • ${formatDuration(durationSeconds)}"
                                        }
                                        Text(
                                            text = pillText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                else -> {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Filled.CloudUpload,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "Pick Photos/Videos (up to 100) or use Camera above",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Title + Title @Mentions & #Hashtags Assist
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(100) },
                        label = { Text(if (selectedType == MediaType.MUSIC) "Track Title" else "Title") },
                        placeholder = {
                            Text(
                                if (selectedType == MediaType.MUSIC) "Enter song or beat title"
                                else "Add title, @mentions, or #hashtags..."
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_title_input")
                    )

                    if (selectedType != MediaType.MUSIC) {
                        MentionHashtagAssistBar(
                            fieldLabel = "Title",
                            text = title,
                            maxLength = 100,
                            channels = channels,
                            ownHandle = account?.handle,
                            testTagPrefix = "title",
                            onTextChange = { title = it }
                        )
                    }
                }
            }

            if (selectedType == MediaType.MUSIC) {
                item {
                    OutlinedTextField(
                        value = artist,
                        onValueChange = { artist = it.take(100) },
                        label = { Text("Artist Name") },
                        placeholder = { Text("Artist or channel credit") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_artist_input")
                    )
                }
            }

            // Description + Description @Mentions & #Hashtags Assist
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it.take(400) },
                        label = { Text("Description") },
                        placeholder = { Text("Write a description with @mentions and #hashtags...") },
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_caption_input")
                    )

                    if (selectedType != MediaType.MUSIC) {
                        MentionHashtagAssistBar(
                            fieldLabel = "Description",
                            text = caption,
                            maxLength = 400,
                            channels = channels,
                            ownHandle = account?.handle,
                            testTagPrefix = "description",
                            onTextChange = { caption = it }
                        )
                    }
                }
            }

            if (errorMsg != null) {
                item {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        val cleanTitle = title.trim()
                        if (cleanTitle.isEmpty()) {
                            errorMsg = "Please enter a title before publishing."
                        } else if (selectedType == MediaType.MUSIC && mp3FileName == null && localMediaPath == null) {
                            errorMsg = "Please select an MP3 audio file first."
                        } else {
                            errorMsg = null
                            MusicTrackPlayer.stop()
                            if (selectedType == MediaType.MUSIC) {
                                onUploadMusicMp3(
                                    cleanTitle,
                                    artist.trim().ifBlank { account?.fullName ?: "MasterCard Creator" },
                                    caption.trim(),
                                    thumbnailData,
                                    localMediaPath,
                                    mp3FileName ?: "track.mp3",
                                    durationSeconds.coerceAtLeast(15L)
                                )
                            } else if (draftItems.size > 1 && multiPublishMode == MultiPublishMode.MULTIPLE_POSTS) {
                                onPublishMultiple(
                                    draftItems,
                                    cleanTitle,
                                    caption.trim(),
                                    selectedMusic
                                )
                            } else if (draftItems.size > 1 && multiPublishMode == MultiPublishMode.CAROUSEL) {
                                val slideTypes = draftItems.map { it.mediaType.name }
                                val slidePaths = draftItems.map { it.localMediaPath.orEmpty() }
                                val firstThumb = thumbnailData ?: draftItems.firstOrNull()?.previewThumbDataUri
                                onPublish(
                                    if (draftItems.all { it.mediaType == MediaType.VIDEO }) MediaType.VIDEO else MediaType.PHOTO,
                                    cleanTitle,
                                    caption.trim(),
                                    firstThumb,
                                    draftItems.firstOrNull()?.localMediaPath,
                                    draftItems.sumOf { it.durationSeconds }.coerceIn(0L, 3600L),
                                    selectedMusic,
                                    slideTypes,
                                    slidePaths
                                )
                            } else {
                                onPublish(
                                    selectedType,
                                    cleanTitle,
                                    caption.trim(),
                                    thumbnailData,
                                    localMediaPath,
                                    if (selectedType == MediaType.PHOTO) 0L else durationSeconds.coerceAtLeast(15L),
                                    selectedMusic,
                                    emptyList(),
                                    emptyList()
                                )
                            }
                            title = ""
                            caption = ""
                            thumbnailData = null
                            localMediaPath = null
                            mp3FileName = null
                            durationSeconds = 0L
                            draftItems = emptyList()
                            selectedMusic = MusicCatalog.featuredAptTrack
                        }
                    },
                    enabled = !isSaving && !isProcessingMedia,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MasterCardRed,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("create_publish_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        val buttonText = when {
                            selectedType == MediaType.MUSIC -> "Upload Music MP3"
                            draftItems.size > 1 && multiPublishMode == MultiPublishMode.CAROUSEL ->
                                "Publish Carousel (${draftItems.size} Items)"
                            draftItems.size > 1 ->
                                "Publish ${draftItems.size} Posts"
                            else -> "Publish ${selectedType.displayName}"
                        }
                        Text(
                            text = buttonText,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cleanTitle = title.trim()
                            if (cleanTitle.isEmpty()) {
                                errorMsg = "Enter a title before scheduling."
                            } else {
                                errorMsg = null
                                showScheduleDateTimePicker(context) { pickedMillis ->
                                    onScheduleUpload(
                                        selectedType,
                                        cleanTitle,
                                        caption.trim(),
                                        pickedMillis,
                                        selectedMusic,
                                        thumbnailData,
                                        localMediaPath,
                                        if (selectedType == MediaType.PHOTO) 0L else durationSeconds.coerceAtLeast(15L)
                                    )
                                    title = ""
                                    caption = ""
                                    thumbnailData = null
                                    localMediaPath = null
                                    mp3FileName = null
                                    durationSeconds = 0L
                                    draftItems = emptyList()
                                    selectedMusic = MusicCatalog.featuredAptTrack
                                }
                            }
                        },
                        enabled = !isSaving && !isProcessingMedia,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("create_schedule_upload_button")
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Schedule Upload", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = onOpenUploadSchedule,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("create_view_schedule_button")
                    ) {
                        Text("Queue")
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showMusicSheet) {
        MusicPickerBottomSheet(
            selectedTrack = selectedMusic,
            uploadedTracks = uploadedTracks,
            onUploadMp3Clicked = {
                showMusicSheet = false
                selectedType = MediaType.MUSIC
            },
            onDismiss = { showMusicSheet = false },
            onSelectTrack = { track ->
                selectedMusic = track
                showMusicSheet = false
            }
        )
    }

    val camMode = activeCameraMode
    if (camMode != null) {
        CameraCaptureStudioDialog(
            initialMode = camMode,
            selectedMusic = selectedMusic,
            uploadedTracks = uploadedTracks,
            onMusicChanged = { selectedMusic = it },
            onDismiss = { activeCameraMode = null },
            onPhotoCaptured = { uri ->
                activeCameraMode = null
                handlePhotoOrCoverUri(uri)
            },
            onVideoCaptured = { uri ->
                activeCameraMode = null
                if (selectedType != MediaType.VIDEO) {
                    selectedType = MediaType.SHORT
                }
                handleVideoUri(uri)
            }
        )
    }
}
