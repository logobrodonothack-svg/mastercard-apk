package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import com.example.data.model.MusicTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Plays synthesized studio previews for built-in tracks ("ROSÉ Bruno Mars - APT.") and
 * real uploaded MP3/audio files via Android MediaPlayer.
 */
object MusicTrackPlayer {
    private const val SAMPLE_RATE = 22050
    private var activeJob: Job? = null
    private var activeTrack: AudioTrack? = null
    private var activeMediaPlayer: MediaPlayer? = null
    private val customAudioPaths = ConcurrentHashMap<String, String>()

    private val _playingTrackId = MutableStateFlow<String?>(null)
    val playingTrackId: StateFlow<String?> = _playingTrackId.asStateFlow()

    fun registerCustomTracks(tracks: List<MusicTrack>) {
        tracks.forEach { track ->
            val path = track.localAudioPath
            if (!path.isNullOrBlank()) {
                customAudioPaths[track.id] = path
            }
        }
    }

    private data class BeatNote(
        val melodyHz: Double,
        val bassHz: Double,
        val durationMs: Int,
        val percussive: Boolean = true
    )

    // Upbeat 149 BPM pop-synth hook inspired by "ROSÉ Bruno Mars - APT."
    private val aptPopHook: List<BeatNote> = listOf(
        BeatNote(587.33, 146.83, 185),
        BeatNote(659.25, 0.0, 185),
        BeatNote(783.99, 146.83, 210),
        BeatNote(783.99, 0.0, 160),
        BeatNote(659.25, 196.00, 190),
        BeatNote(587.33, 0.0, 190),
        BeatNote(523.25, 130.81, 220),
        BeatNote(587.33, 0.0, 180),
        BeatNote(659.25, 164.81, 185),
        BeatNote(783.99, 0.0, 185),
        BeatNote(880.00, 196.00, 220),
        BeatNote(783.99, 0.0, 180),
        BeatNote(659.25, 146.83, 240),
        BeatNote(587.33, 146.83, 320)
    )

    private val carolPhrase: List<BeatNote> = listOf(
        BeatNote(493.88, 164.81, 220, false),
        BeatNote(440.00, 0.0, 115, false),
        BeatNote(493.88, 0.0, 115, false),
        BeatNote(392.00, 0.0, 220, false),
        BeatNote(493.88, 146.83, 220, false),
        BeatNote(440.00, 0.0, 115, false),
        BeatNote(493.88, 0.0, 115, false),
        BeatNote(392.00, 0.0, 220, false),
        BeatNote(659.25, 123.47, 220, false),
        BeatNote(587.33, 0.0, 115, false),
        BeatNote(659.25, 0.0, 115, false),
        BeatNote(523.25, 0.0, 360, false)
    )

    private val pulseGroove: List<BeatNote> = listOf(
        BeatNote(440.00, 110.00, 200),
        BeatNote(523.25, 0.0, 200),
        BeatNote(659.25, 130.81, 200),
        BeatNote(587.33, 0.0, 200),
        BeatNote(523.25, 146.83, 220),
        BeatNote(659.25, 0.0, 200),
        BeatNote(783.99, 164.81, 340)
    )

    private val neonSkyline: List<BeatNote> = listOf(
        BeatNote(392.00, 98.00, 260, false),
        BeatNote(493.88, 0.0, 260, false),
        BeatNote(587.33, 130.81, 260, false),
        BeatNote(739.99, 146.83, 420, false)
    )

    fun toggle(track: MusicTrack, scope: CoroutineScope) {
        if (_playingTrackId.value == track.id) {
            stop()
        } else {
            play(track.id, scope, track.localAudioPath)
        }
    }

    fun play(trackId: String, scope: CoroutineScope, localAudioPath: String? = null) {
        stop()
        _playingTrackId.value = trackId

        val resolvedPath = localAudioPath ?: customAudioPaths[trackId]
        if (!resolvedPath.isNullOrBlank() && File(resolvedPath).exists()) {
            try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(resolvedPath)
                    setOnCompletionListener {
                        if (_playingTrackId.value == trackId) {
                            _playingTrackId.value = null
                        }
                        stopInternal()
                    }
                    setOnErrorListener { _, _, _ ->
                        if (_playingTrackId.value == trackId) {
                            _playingTrackId.value = null
                        }
                        stopInternal()
                        true
                    }
                    prepare()
                    start()
                }
                activeMediaPlayer = player
                return
            } catch (_: Exception) {
                stopInternal()
            }
        }

        val notes = when (trackId) {
            "apt_rose_bruno" -> aptPopHook
            "carol_bells" -> carolPhrase
            "mastercard_pulse" -> pulseGroove
            else -> neonSkyline
        }

        activeJob = scope.launch(Dispatchers.IO) {
            try {
                val pcm = synthesize(notes)
                if (!isActive || pcm.isEmpty()) return@launch

                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                activeTrack = track
                track.write(pcm, 0, pcm.size)
                track.play()
                val totalMs = notes.sumOf { it.durationMs } + 180L
                delay(totalMs)
            } catch (_: Exception) {
                // Ignore audio hardware limitations on headless environments
            } finally {
                stopInternal()
                if (_playingTrackId.value == trackId) {
                    _playingTrackId.value = null
                }
            }
        }
    }

    fun stop() {
        activeJob?.cancel()
        activeJob = null
        _playingTrackId.value = null
        stopInternal()
    }

    private fun stopInternal() {
        try {
            activeTrack?.stop()
        } catch (_: Exception) {
        }
        try {
            activeTrack?.release()
        } catch (_: Exception) {
        }
        activeTrack = null

        try {
            activeMediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            activeMediaPlayer?.release()
        } catch (_: Exception) {
        }
        activeMediaPlayer = null
    }

    private fun synthesize(notes: List<BeatNote>): ShortArray {
        val totalSamples = notes.sumOf { (SAMPLE_RATE * it.durationMs) / 1000 }
        val buffer = DoubleArray(totalSamples)
        var cursor = 0

        for (note in notes) {
            val noteSamples = (SAMPLE_RATE * note.durationMs) / 1000
            val ringSamples = (noteSamples * 1.25).toInt()
            for (i in 0 until ringSamples) {
                val idx = cursor + i
                if (idx >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE.toDouble()
                val attack = (i / (SAMPLE_RATE * 0.008)).coerceAtMost(1.0)
                val env = attack * exp(-t * if (note.percussive) 5.5 else 4.2)

                var sample = sin(2.0 * PI * note.melodyHz * t) * 0.50 +
                    sin(2.0 * PI * (note.melodyHz * 2.0) * t) * 0.22 * exp(-t * 8.0)

                if (note.bassHz > 0.0) {
                    sample += sin(2.0 * PI * note.bassHz * t) * 0.42 * exp(-t * 3.8)
                    if (note.percussive && t < 0.045) {
                        val kickFreq = 135.0 * exp(-t * 28.0) + 45.0
                        sample += sin(2.0 * PI * kickFreq * t) * 0.35 * exp(-t * 32.0)
                    }
                }

                buffer[idx] += sample * env
            }
            cursor += noteSamples
        }

        return ShortArray(totalSamples) { idx ->
            val clamped = (buffer[idx] * 0.50).coerceIn(-0.98, 0.98)
            (clamped * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
