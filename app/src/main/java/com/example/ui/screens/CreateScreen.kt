package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.data.model.MediaType
import com.example.data.model.MusicCatalog
import com.example.data.model.MusicTrack
import com.example.data.model.UserAccount
import com.example.ui.components.MusicPickerBottomSheet
import com.example.ui.components.MusicTrackBadge
import com.example.ui.components.formatDuration
import com.example.ui.theme.MasterCardAmber
import com.example.ui.theme.MasterCardRed
import com.example.util.CameraTarget
import com.example.util.PhotoUtils
import kotlinx.coroutines.launch

@Composable
fun CreateScreen(
    account: UserAccount?,
    isSaving: Boolean,
    initialMediaType: MediaType = MediaType.VIDEO,
    onPublish: (
        mediaType: MediaType,
        title: String,
        caption: String,
        thumbnailData: String?,
        localMediaPath: String?,
        durationSeconds: Long,
        musicTrack: MusicTrack?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedType by remember(initialMediaType) { mutableStateOf(initialMediaType) }
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var thumbnailData by remember { mutableStateOf<String?>(null) }
    var localVideoPath by remember { mutableStateOf<String?>(null) }
    var durationSeconds by remember { mutableLongStateOf(0L) }
    var selectedMusic by remember { mutableStateOf<MusicTrack?>(null) }
    var showMusicSheet by remember { mutableStateOf(false) }
    var pendingCameraPhotoTarget by remember { mutableStateOf<CameraTarget?>(null) }
    var pendingCameraVideoTarget by remember { mutableStateOf<CameraTarget?>(null) }
    var isProcessingMedia by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val handleVideoUri: (Uri) -> Unit = { uri ->
        isProcessingMedia = true
        scope.launch {
            val processed = PhotoUtils.processVideoUri(context, uri)
            if (selectedType == MediaType.PHOTO) {
                selectedType = MediaType.SHORT
            }
            thumbnailData = processed.thumbnailDataUri
            localVideoPath = processed.localVideoPath
            durationSeconds = processed.durationSeconds
            errorMsg = null
            isProcessingMedia = false
        }
    }

    val handlePhotoUri: (Uri) -> Unit = { uri ->
        isProcessingMedia = true
        scope.launch {
            val encoded = PhotoUtils.encodeFeedPhotoToDataUri(context, uri)
            if (encoded != null) {
                selectedType = MediaType.PHOTO
                thumbnailData = encoded
                localVideoPath = null
                durationSeconds = 0L
                errorMsg = null
            } else {
                errorMsg = "Could not load selected photo."
            }
            isProcessingMedia = false
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) handlePhotoUri(uri) }
    )

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) handleVideoUri(uri) }
    )

    val cameraPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            val target = pendingCameraPhotoTarget
            pendingCameraPhotoTarget = null
            if (success && target != null) {
                handlePhotoUri(target.uri)
            }
        }
    )

    val cameraVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo(),
        onResult = { success ->
            val target = pendingCameraVideoTarget
            pendingCameraVideoTarget = null
            if (success && target != null) {
                if (selectedType != MediaType.VIDEO) {
                    selectedType = MediaType.SHORT
                }
                handleVideoUri(target.uri)
            }
        }
    )

    val previewBitmap = remember(thumbnailData) {
        PhotoUtils.decodeDataUriToBitmap(thumbnailData)?.asImageBitmap()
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
                        text = "Create & Upload",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Upload Shorts, Videos, or Photos with Camera & Music to ${account?.fullName ?: "your channel"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MediaType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                if (type == MediaType.PHOTO) {
                                    localVideoPath = null
                                    durationSeconds = 0L
                                }
                            },
                            label = { Text(type.displayName) },
                            modifier = Modifier.testTag("create_type_${type.name.lowercase()}")
                        )
                    }
                }
            }

            // Camera Capture Row: Camera Video (Shorts) & Camera Photo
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
                            val target = PhotoUtils.createCameraVideoTarget(context)
                            pendingCameraVideoTarget = target
                            cameraVideoLauncher.launch(target.uri)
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
                        onClick = {
                            val target = PhotoUtils.createCameraPhotoTarget(context)
                            pendingCameraPhotoTarget = target
                            cameraPhotoLauncher.launch(target.uri)
                        },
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

            // Gallery Picker Row: Pick Video / Pick Photo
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

            // Add Music Section (Featuring ROSÉ Bruno Mars - APT.)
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
                                Text(if (selectedMusic == null) "Browse Music" else "Change")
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
                                label = { Text("Quick Add: ${MusicCatalog.featuredAptTrack.displayLabel}") },
                                modifier = Modifier.testTag("create_quick_add_apt_chip")
                            )
                        }
                    }
                }
            }

            // Media Preview Card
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
                                    Text(
                                        text = if (selectedType == MediaType.PHOTO) "PHOTO READY"
                                        else "${selectedType.displayName.uppercase()} • ${formatDuration(durationSeconds)}",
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
                                        text = "Use Camera or Pick Video / Photo above",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Title") },
                    placeholder = { Text("Give your ${selectedType.displayName.lowercase()} a title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_title_input")
                )
            }

            item {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(400) },
                    label = { Text("Caption / Description") },
                    placeholder = { Text("Add details for viewers...") },
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_caption_input")
                )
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
                        } else {
                            errorMsg = null
                            onPublish(
                                selectedType,
                                cleanTitle,
                                caption.trim(),
                                thumbnailData,
                                localVideoPath,
                                if (selectedType == MediaType.PHOTO) 0L else durationSeconds.coerceAtLeast(15L),
                                selectedMusic
                            )
                            title = ""
                            caption = ""
                            thumbnailData = null
                            localVideoPath = null
                            durationSeconds = 0L
                            selectedMusic = null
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
                        Text(
                            text = "Publish ${selectedType.displayName}",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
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
}
