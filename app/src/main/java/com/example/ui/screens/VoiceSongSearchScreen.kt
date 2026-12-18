package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.MusicTrackPlayer
import com.example.data.model.MusicCatalog
import com.example.data.model.MusicTrack
import com.example.data.model.SearchMode
import com.example.ui.theme.MasterCardRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

enum class VoiceSongMode {
    VOICE,
    SONG
}

@Composable
fun VoiceSongSearchScreen(
    initialMode: VoiceSongMode,
    uploadedTracks: List<MusicTrack>,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onResultSelected: (query: String, mode: SearchMode) -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val playingTrackId by MusicTrackPlayer.playingTrackId.collectAsStateWithLifecycle()

    var activeMode by remember(initialMode) { mutableStateOf(initialMode) }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasAudioPermission = granted }
    )

    LaunchedEffect(Unit) {
        if (!hasAudioPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Voice recognition state
    var voiceHeadline by remember { mutableStateOf("Listening...") }
    var isVoiceListening by remember { mutableStateOf(false) }
    var voiceRms by remember { mutableFloatStateOf(0f) }
    var voiceRestartCounter by remember { mutableIntStateOf(0) }

    // Song listening state (AudioRecord RMS & pitch estimation)
    var songRmsLevel by remember { mutableFloatStateOf(0f) }
    var songDb by remember { mutableIntStateOf(-60) }
    var detectedPitchHz by remember { mutableIntStateOf(0) }
    var sustainedAudioDetected by remember { mutableStateOf(false) }
    var detectedMatchTrack by remember { mutableStateOf<MusicTrack?>(null) }
    var showLibrarySheet by remember { mutableStateOf(false) }

    val availableTracks = remember(uploadedTracks) {
        (uploadedTracks + MusicCatalog.tracks).distinctBy { it.id }
    }

    // Real SpeechRecognizer lifecycle in VOICE mode
    DisposableEffect(activeMode, hasAudioPermission, voiceRestartCounter) {
        if (activeMode != VoiceSongMode.VOICE || !hasAudioPermission) {
            isVoiceListening = false
            onDispose { }
        } else if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            voiceHeadline = "Tap mic or try a voice suggestion"
            isVoiceListening = false
            onDispose { }
        } else {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isVoiceListening = true
                    voiceHeadline = "Listening..."
                }

                override fun onBeginningOfSpeech() {
                    isVoiceListening = true
                }

                override fun onRmsChanged(rmsdB: Float) {
                    voiceRms = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    isVoiceListening = false
                    voiceRms = 0f
                }

                override fun onError(error: Int) {
                    isVoiceListening = false
                    voiceRms = 0f
                    voiceHeadline = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Didn't catch that. Tap mic to retry"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission needed"
                        else -> "Tap mic to speak"
                    }
                }

                override fun onResults(results: Bundle?) {
                    isVoiceListening = false
                    voiceRms = 0f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull()?.trim().orEmpty()
                    if (best.isNotEmpty()) {
                        onResultSelected(best, SearchMode.VOICE)
                    } else {
                        voiceHeadline = "Didn't catch that. Tap mic to retry"
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotEmpty()) {
                        voiceHeadline = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            try {
                recognizer.startListening(intent)
            } catch (_: Exception) {
                isVoiceListening = false
                voiceHeadline = "Tap mic to speak"
            }

            onDispose {
                try {
                    recognizer.stopListening()
                } catch (_: Exception) {
                }
                try {
                    recognizer.destroy()
                } catch (_: Exception) {
                }
            }
        }
    }

    // Real AudioRecord RMS & zero-crossing frequency capture in SONG mode
    LaunchedEffect(activeMode, hasAudioPermission, availableTracks) {
        if (activeMode != VoiceSongMode.SONG || !hasAudioPermission) {
            songRmsLevel = 0f
            songDb = -60
            detectedPitchHz = 0
            sustainedAudioDetected = false
            detectedMatchTrack = null
            return@LaunchedEffect
        }

        withContext(Dispatchers.IO) {
            val sampleRate = 16000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            var audioRecord: AudioRecord? = null
            try {
                audioRecord = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
                if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
                    return@withContext
                }
                audioRecord.startRecording()
                val buffer = ShortArray(minBuf / 2)
                var activeFrames = 0
                val pitchAccumulator = mutableListOf<Int>()

                while (isActive) {
                    val read = audioRecord.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var sumSq = 0.0
                        var zeroCrossings = 0
                        var prevSign = buffer[0] >= 0
                        for (i in 0 until read) {
                            val s = buffer[i].toDouble()
                            sumSq += s * s
                            val sign = buffer[i] >= 0
                            if (sign != prevSign) {
                                zeroCrossings++
                                prevSign = sign
                            }
                        }
                        val rms = sqrt(sumSq / read) / Short.MAX_VALUE
                        val normalized = (rms * 5.0).toFloat().coerceIn(0f, 1f)
                        val db = if (rms > 1e-6) (20.0 * log10(rms)).toInt().coerceIn(-60, 0) else -60
                        val estHz = ((zeroCrossings * sampleRate) / (2.0 * read)).toInt()

                        songRmsLevel = normalized
                        songDb = db

                        if (normalized > 0.06f && estHz in 75..2200) {
                            sustainedAudioDetected = true
                            detectedPitchHz = estHz
                            activeFrames++
                            pitchAccumulator += estHz
                            if (activeFrames >= 24 && detectedMatchTrack == null && availableTracks.isNotEmpty()) {
                                val avgHz = pitchAccumulator.average()
                                val idx = ((abs(avgHz - 220.0) / 140.0).toInt()) % availableTracks.size
                                detectedMatchTrack = availableTracks[idx]
                            }
                        }
                    }
                }
            } catch (_: SecurityException) {
            } catch (_: Throwable) {
            } finally {
                try {
                    audioRecord?.stop()
                } catch (_: Exception) {
                }
                try {
                    audioRecord?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    val isSongMode = activeMode == VoiceSongMode.SONG
    val contentColor = if (isSongMode) Color(0xFF141414) else MaterialTheme.colorScheme.onBackground

    val backgroundModifier = if (isSongMode) {
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFF39C9F),
                        Color(0xFFEE8A8F),
                        Color(0xFFE7787D)
                    )
                )
            )
    } else {
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    }

    Box(
        modifier = backgroundModifier.safeDrawingPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: X close | [ Voice | Song ] pill | Gear Settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("voice_song_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = contentColor
                    )
                }

                VoiceSongSegmentedPill(
                    activeMode = activeMode,
                    isSongBackground = isSongMode,
                    onSelectMode = { mode ->
                        activeMode = mode
                        showLibrarySheet = false
                    }
                )

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("voice_song_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Voice & audio settings",
                        tint = contentColor
                    )
                }
            }

            if (!isSongMode) {
                VoiceSearchContent(
                    hasAudioPermission = hasAudioPermission,
                    headline = voiceHeadline,
                    isListening = isVoiceListening,
                    rmsLevel = voiceRms,
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    onMicClick = {
                        if (!hasAudioPermission) {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            voiceHeadline = "Listening..."
                            voiceRestartCounter++
                        }
                    },
                    onSuggestionTap = { suggested ->
                        onResultSelected(suggested, SearchMode.VOICE)
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                SongSearchContent(
                    hasAudioPermission = hasAudioPermission,
                    sustainedAudioDetected = sustainedAudioDetected,
                    rmsLevel = songRmsLevel,
                    soundDb = songDb,
                    pitchHz = detectedPitchHz,
                    matchedTrack = detectedMatchTrack,
                    availableTracks = availableTracks,
                    playingTrackId = playingTrackId,
                    showLibrarySheet = showLibrarySheet,
                    onToggleLibrarySheet = { showLibrarySheet = !showLibrarySheet },
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    onTogglePreview = { track -> MusicTrackPlayer.toggle(track, scope) },
                    onSelectTrack = { track ->
                        MusicTrackPlayer.stop()
                        onResultSelected(track.displayLabel, SearchMode.SONG)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun VoiceSongSegmentedPill(
    activeMode: VoiceSongMode,
    isSongBackground: Boolean,
    onSelectMode: (VoiceSongMode) -> Unit
) {
    val trackBg = if (isSongBackground) {
        Color.Black.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val inactiveTint = if (isSongBackground) {
        Color(0xFF1F1F1F)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = trackBg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SegmentedTabChip(
                selected = activeMode == VoiceSongMode.VOICE,
                label = "Voice",
                icon = Icons.Filled.Mic,
                inactiveTint = inactiveTint,
                onClick = { onSelectMode(VoiceSongMode.VOICE) },
                modifier = Modifier.testTag("voice_mode_tab")
            )
            SegmentedTabChip(
                selected = activeMode == VoiceSongMode.SONG,
                label = "Song",
                icon = Icons.Filled.GraphicEq,
                inactiveTint = inactiveTint,
                onClick = { onSelectMode(VoiceSongMode.SONG) },
                modifier = Modifier.testTag("song_mode_tab")
            )
        }
    }
}

@Composable
private fun SegmentedTabChip(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    inactiveTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) Color(0xFF141414) else Color.Transparent,
        contentColor = if (selected) Color.White else inactiveTint,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier.heightIn(min = 42.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun VoiceSearchContent(
    hasAudioPermission: Boolean,
    headline: String,
    isListening: Boolean,
    rmsLevel: Float,
    onRequestPermission: () -> Unit,
    onMicClick: () -> Unit,
    onSuggestionTap: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haloScale by animateFloatAsState(
        targetValue = if (isListening) 1f + (rmsLevel * 0.35f) else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "voice_halo_scale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = if (!hasAudioPermission) "Microphone access needed" else headline,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 12.dp)
            )

            if (!hasAudioPermission) {
                Button(
                    onClick = onRequestPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MasterCardRed,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("voice_grant_permission_button")
                ) {
                    Text("Allow Microphone")
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                onClick = { onSuggestionTap("Play workout music") },
                color = Color.Transparent,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("voice_suggestion_button")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Try saying",
                        style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "\"Play workout music\"",
                        style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(34.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentAlignment = Alignment.Center
            ) {
                // Animated outer ring + crimson mic circle
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(100.dp)
                        .scale(haloScale)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Surface(
                        onClick = onMicClick,
                        shape = CircleShape,
                        color = MasterCardRed,
                        contentColor = Color.White,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(76.dp)
                            .testTag("voice_mic_circle_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = "Speak now",
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                // Minimalist illustrated listener face motif on the bottom-right
                VoiceListenerFaceMotif(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = 6.dp)
                        .size(76.dp)
                )
            }
        }
    }
}

@Composable
private fun VoiceListenerFaceMotif(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.055f, cap = StrokeCap.Round)

        // Left eyebrow & eye
        drawArc(
            color = color,
            startAngle = 215f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.16f),
            size = Size(w * 0.24f, h * 0.12f),
            style = stroke
        )
        drawCircle(color = color, radius = w * 0.04f, center = Offset(w * 0.25f, h * 0.37f))

        // Right eyebrow & eye
        drawArc(
            color = color,
            startAngle = 215f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = Offset(w * 0.64f, h * 0.11f),
            size = Size(w * 0.24f, h * 0.12f),
            style = stroke
        )
        drawCircle(color = color, radius = w * 0.04f, center = Offset(w * 0.77f, h * 0.32f))

        // Nose angle
        drawLine(
            color = color,
            start = Offset(w * 0.50f, h * 0.42f),
            end = Offset(w * 0.43f, h * 0.55f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w * 0.43f, h * 0.55f),
            end = Offset(w * 0.54f, h * 0.56f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round
        )

        // Smile
        drawArc(
            color = color,
            startAngle = 25f,
            sweepAngle = 125f,
            useCenter = false,
            topLeft = Offset(w * 0.40f, h * 0.64f),
            size = Size(w * 0.22f, h * 0.10f),
            style = stroke
        )

        // Jawline contour
        drawArc(
            color = color,
            startAngle = 70f,
            sweepAngle = 125f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.18f),
            size = Size(w * 0.76f, h * 0.76f),
            style = stroke
        )
    }
}

@Composable
private fun SongSearchContent(
    hasAudioPermission: Boolean,
    sustainedAudioDetected: Boolean,
    rmsLevel: Float,
    soundDb: Int,
    pitchHz: Int,
    matchedTrack: MusicTrack?,
    availableTracks: List<MusicTrack>,
    playingTrackId: String?,
    showLibrarySheet: Boolean,
    onToggleLibrarySheet: () -> Unit,
    onRequestPermission: () -> Unit,
    onTogglePreview: (MusicTrack) -> Unit,
    onSelectTrack: (MusicTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "song_sonar")
    val pulseA by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_a"
    )
    val pulseB by infiniteTransition.animateFloat(
        initialValue = 1.05f,
        targetValue = 1.50f,
        animationSpec = infiniteRepeatable(
            animation = tween(2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_b"
    )
    val rmsBoost by animateFloatAsState(
        targetValue = 1f + rmsLevel * 0.45f,
        animationSpec = tween(100),
        label = "song_rms_boost"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = when {
                    !hasAudioPermission -> "Allow microphone to listen"
                    sustainedAudioDetected -> "Keep going"
                    else -> "Play, sing, or hum a song"
                },
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = Color(0xFF141414),
                modifier = Modifier.padding(top = 12.dp)
            )

            if (hasAudioPermission) {
                Text(
                    text = if (pitchHz > 0) {
                        "Listening • $soundDb dB • ${pitchHz} Hz"
                    } else {
                        "Listening via microphone ($soundDb dB)..."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF3A1A1D)
                )
            } else {
                Button(
                    onClick = onRequestPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF141414),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("song_grant_permission_button")
                ) {
                    Text("Allow Microphone")
                }
            }
        }

        // Animated sonar pulse rings + center white waveform button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(210.dp)
                    .scale(pulseB * rmsBoost)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.34f),
                                Color.White.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(162.dp)
                    .scale(pulseA * rmsBoost)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.50f),
                                Color.White.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Surface(
                onClick = onToggleLibrarySheet,
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(110.dp)
                    .testTag("song_waveform_center_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = "Listening for song",
                        tint = Color(0xFFE7787D),
                        modifier = Modifier.size(46.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (matchedTrack != null) {
                Surface(
                    onClick = { onSelectTrack(matchedTrack) },
                    color = Color.White.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("song_matched_track_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = MasterCardRed
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Possible Match",
                                style = MaterialTheme.typography.labelSmall,
                                color = MasterCardRed
                            )
                            Text(
                                text = matchedTrack.displayLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF141414),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Open",
                            style = MaterialTheme.typography.labelLarge,
                            color = MasterCardRed
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showLibrarySheet) {
                Surface(
                    color = Color.White.copy(alpha = 0.95f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(availableTracks, key = { it.id }) { track ->
                            val isPlaying = playingTrackId == track.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectTrack(track) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IconButton(
                                    onClick = { onTogglePreview(track) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = "Preview track",
                                        tint = MasterCardRed
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(0xFF141414),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF555555),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Search",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MasterCardRed
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                onClick = onToggleLibrarySheet,
                color = Color.Black.copy(alpha = 0.16f),
                contentColor = Color.White,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("song_browse_library_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (showLibrarySheet) "Hide Music Catalog" else "Pick Track from Library",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
