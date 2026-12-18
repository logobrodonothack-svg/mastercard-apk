package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.MusicTrackPlayer
import com.example.data.model.MusicCatalog
import com.example.data.model.MusicTrack
import com.example.ui.theme.MasterCardAmber
import com.example.ui.theme.MasterCardRed
import com.example.ui.theme.ObsidianBlack
import kotlinx.coroutines.delay
import java.io.File
import java.util.UUID

enum class CameraCaptureMode {
    SHORT_VIDEO,
    PHOTO
}

@Composable
fun CameraCaptureStudioDialog(
    initialMode: CameraCaptureMode,
    selectedMusic: MusicTrack?,
    uploadedTracks: List<MusicTrack> = emptyList(),
    onMusicChanged: (MusicTrack?) -> Unit,
    onDismiss: () -> Unit,
    onPhotoCaptured: (Uri) -> Unit,
    onVideoCaptured: (Uri) -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var showMusicSheet by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPermission = granted }
    )

    val galleryFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                MusicTrackPlayer.stop()
                if (mode == CameraCaptureMode.PHOTO) onPhotoCaptured(uri) else onVideoCaptured(uri)
            }
        }
    )

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (isRecording) {
                delay(1000L)
                recordingSeconds += 1
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                activeRecording?.stop()
            } catch (_: Exception) {
            }
            MusicTrackPlayer.stop()
        }
    }

    Dialog(
        onDismissRequest = {
            if (!isRecording) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .safeDrawingPadding()
        ) {
            if (hasCameraPermission && cameraError == null) {
                val previewView = remember {
                    PreviewView(context).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                }

                LaunchedEffect(useFrontCamera, mode, hasCameraPermission) {
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val imgCap = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                .build()
                            val recorder = Recorder.Builder()
                                .setQualitySelector(QualitySelector.from(Quality.HD))
                                .build()
                            val vidCap = VideoCapture.withOutput(recorder)

                            imageCapture = imgCap
                            videoCapture = vidCap

                            val selector = if (useFrontCamera) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }
                            val fallbackSelector = if (useFrontCamera) {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            } else {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            }

                            cameraProvider.unbindAll()
                            val chosenSelector = if (cameraProvider.hasCamera(selector)) {
                                selector
                            } else if (cameraProvider.hasCamera(fallbackSelector)) {
                                fallbackSelector
                            } else {
                                null
                            }

                            if (chosenSelector == null) {
                                cameraError = "No hardware camera detected on this device."
                            } else {
                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    chosenSelector,
                                    preview,
                                    imgCap,
                                    vidCap
                                )
                                cameraError = null
                            }
                        } catch (e: Exception) {
                            Log.w("CameraStudio", "CameraX bind failed", e)
                            cameraError = e.localizedMessage ?: "Unable to start camera preview."
                        }
                    }, ContextCompat.getMainExecutor(context))
                }

                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Permission denied or device has no camera sensor
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = null,
                        tint = MasterCardAmber,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = if (!hasCameraPermission) "Camera Permission Needed"
                        else "Camera Preview Unavailable",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = cameraError
                            ?: "Allow Camera access to record Shorts or capture photos directly with music.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    if (!hasCameraPermission) {
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MasterCardRed,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Enable Camera")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val visualType = if (mode == CameraCaptureMode.PHOTO) {
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            } else {
                                ActivityResultContracts.PickVisualMedia.VideoOnly
                            }
                            galleryFallbackLauncher.launch(PickVisualMediaRequest(visualType))
                        },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("Pick from Gallery", color = Color.White)
                    }
                }
            }

            // Top HUD: Close | Add Music pill (ROSÉ Bruno Mars - APT) | Flip Camera
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f)
                ) {
                    IconButton(
                        onClick = {
                            if (isRecording) activeRecording?.stop()
                            MusicTrackPlayer.stop()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("camera_close_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Camera", tint = Color.White)
                    }
                }

                Surface(
                    onClick = { showMusicSheet = true },
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(
                        1.dp,
                        if (selectedMusic != null) MasterCardRed else Color.White.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.testTag("camera_add_music_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = "Add Music",
                            tint = MasterCardAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = selectedMusic?.displayLabel ?: "Add Music • APT",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f)
                ) {
                    IconButton(
                        onClick = { if (!isRecording) useFrontCamera = !useFrontCamera },
                        modifier = Modifier.testTag("camera_flip_button")
                    ) {
                        Icon(Icons.Filled.Cameraswitch, contentDescription = "Switch Camera", tint = Color.White)
                    }
                }
            }

            // Bottom HUD: Mode Switcher + Shutter / Record Button + Quick APT Music Chip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isRecording) {
                    Surface(
                        color = MasterCardRed,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "REC • 0:${recordingSeconds.toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = mode == CameraCaptureMode.SHORT_VIDEO,
                            onClick = { mode = CameraCaptureMode.SHORT_VIDEO },
                            label = { Text("Short Video") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MasterCardRed,
                                selectedLabelColor = Color.White
                            )
                        )
                        FilterChip(
                            selected = mode == CameraCaptureMode.PHOTO,
                            onClick = { mode = CameraCaptureMode.PHOTO },
                            label = { Text("Photo") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MasterCardRed,
                                selectedLabelColor = Color.White
                            )
                        )
                        FilterChip(
                            selected = selectedMusic?.id == MusicCatalog.featuredAptTrack.id,
                            onClick = {
                                val next = if (selectedMusic?.id == MusicCatalog.featuredAptTrack.id) {
                                    null
                                } else {
                                    MusicCatalog.featuredAptTrack
                                }
                                onMusicChanged(next)
                                if (next != null) MusicTrackPlayer.play(next.id, scope)
                                else MusicTrackPlayer.stop()
                            },
                            label = { Text("ROSÉ Bruno Mars - APT") }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val visualType = if (mode == CameraCaptureMode.PHOTO) {
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            } else {
                                ActivityResultContracts.PickVisualMedia.VideoOnly
                            }
                            galleryFallbackLauncher.launch(PickVisualMediaRequest(visualType))
                        },
                        enabled = !isRecording
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = "Gallery",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    // Main Shutter / Record Button
                    Surface(
                        onClick = {
                            if (cameraError != null || !hasCameraPermission) {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                                return@Surface
                            }
                            if (mode == CameraCaptureMode.PHOTO) {
                                val cap = imageCapture ?: return@Surface
                                val dir = File(context.filesDir, "camera_captures").apply { mkdirs() }
                                val outFile = File(dir, "cam_img_${UUID.randomUUID()}.jpg")
                                val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
                                cap.takePicture(
                                    opts,
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageSavedCallback {
                                        override fun onImageSaved(res: ImageCapture.OutputFileResults) {
                                            MusicTrackPlayer.stop()
                                            onPhotoCaptured(res.savedUri ?: Uri.fromFile(outFile))
                                        }

                                        override fun onError(exc: ImageCaptureException) {
                                            cameraError = exc.localizedMessage ?: "Photo capture failed."
                                        }
                                    }
                                )
                            } else {
                                if (isRecording) {
                                    activeRecording?.stop()
                                    activeRecording = null
                                    isRecording = false
                                    MusicTrackPlayer.stop()
                                } else {
                                    val vidCap = videoCapture ?: return@Surface
                                    val dir = File(context.filesDir, "camera_captures").apply { mkdirs() }
                                    val outFile = File(dir, "cam_short_${UUID.randomUUID()}.mp4")
                                    val fileOpts = FileOutputOptions.Builder(outFile).build()
                                    selectedMusic?.let { MusicTrackPlayer.play(it.id, scope, it.localAudioPath) }
                                    val pending = vidCap.output.prepareRecording(context, fileOpts)
                                    val recording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
                                        when (event) {
                                            is VideoRecordEvent.Start -> isRecording = true
                                            is VideoRecordEvent.Finalize -> {
                                                isRecording = false
                                                activeRecording = null
                                                MusicTrackPlayer.stop()
                                                if (!event.hasError()) {
                                                    onVideoCaptured(Uri.fromFile(outFile))
                                                } else {
                                                    cameraError = "Video capture error (${event.error})."
                                                }
                                            }
                                        }
                                    }
                                    activeRecording = recording
                                    isRecording = true
                                }
                            }
                        },
                        shape = CircleShape,
                        color = if (isRecording) Color.White else MasterCardRed,
                        border = BorderStroke(4.dp, Color.White),
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("camera_shutter_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when {
                                    isRecording -> Icons.Filled.Stop
                                    mode == CameraCaptureMode.PHOTO -> Icons.Filled.CameraAlt
                                    else -> Icons.Filled.Videocam
                                },
                                contentDescription = if (isRecording) "Stop Recording" else "Capture",
                                tint = if (isRecording) MasterCardRed else Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { showMusicSheet = true },
                        enabled = !isRecording
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = "Music Tracks",
                            tint = MasterCardAmber,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }

    if (showMusicSheet) {
        MusicPickerBottomSheet(
            selectedTrack = selectedMusic,
            uploadedTracks = uploadedTracks,
            onDismiss = { showMusicSheet = false },
            onSelectTrack = { track ->
                onMusicChanged(track)
                showMusicSheet = false
            }
        )
    }
}
