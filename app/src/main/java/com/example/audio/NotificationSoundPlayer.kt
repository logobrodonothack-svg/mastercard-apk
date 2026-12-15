package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.model.NotificationSoundOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes an instrumental bell chime rendition of "Carol of the Bells (Instrumental)"
 * and a classic chime using Android AudioTrack without external audio asset dependencies.
 */
object NotificationSoundPlayer {
    private const val SAMPLE_RATE = 22050
    private var activeJob: Job? = null
    private var activeTrack: AudioTrack? = null

    private data class BellNote(
        val melodyHz: Double,
        val bassHz: Double,
        val durationMs: Int
    )

    // Iconic Carol of the Bells 3/4 ostinato + descending harmonic progression
    private val carolOfTheBellsPhrase = listOf(
        // Bar 1: B4 - A4 - B4 - G4 (over E3)
        BellNote(493.88, 164.81, 220),
        BellNote(440.00, 0.0, 115),
        BellNote(493.88, 0.0, 115),
        BellNote(392.00, 0.0, 220),
        // Bar 2: B4 - A4 - B4 - G4 (over D3)
        BellNote(493.88, 146.83, 220),
        BellNote(440.00, 0.0, 115),
        BellNote(493.88, 0.0, 115),
        BellNote(392.00, 0.0, 220),
        // Bar 3: B4 - A4 - B4 - G4 (over C3)
        BellNote(493.88, 130.81, 220),
        BellNote(440.00, 0.0, 115),
        BellNote(493.88, 0.0, 115),
        BellNote(392.00, 0.0, 220),
        // Bar 4: E5 - D5 - E5 - C5 (over B2 resolution)
        BellNote(659.25, 123.47, 220),
        BellNote(587.33, 0.0, 115),
        BellNote(659.25, 0.0, 115),
        BellNote(523.25, 0.0, 380)
    )

    private val classicChimePhrase = listOf(
        BellNote(587.33, 293.66, 180),
        BellNote(880.00, 440.00, 380)
    )

    fun play(
        soundOption: NotificationSoundOption,
        scope: CoroutineScope,
        onComplete: () -> Unit = {}
    ) {
        stop()
        if (soundOption == NotificationSoundOption.SILENT) {
            onComplete()
            return
        }

        val notes = when (soundOption) {
            NotificationSoundOption.CAROL_OF_THE_BELLS -> carolOfTheBellsPhrase
            NotificationSoundOption.CLASSIC_CHIME -> classicChimePhrase
            NotificationSoundOption.SILENT -> emptyList()
        }

        activeJob = scope.launch(Dispatchers.IO) {
            try {
                val pcm = synthesizeNotes(notes)
                if (!isActive || pcm.isEmpty()) return@launch

                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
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
                val totalMs = notes.sumOf { it.durationMs } + 150L
                kotlinx.coroutines.delay(totalMs)
            } catch (_: Exception) {
                // Ignore audio hardware issues on headless devices
            } finally {
                stopInternal()
                onComplete()
            }
        }
    }

    fun stop() {
        activeJob?.cancel()
        activeJob = null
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
    }

    private fun synthesizeNotes(notes: List<BellNote>): ShortArray {
        val totalSamples = notes.sumOf { (SAMPLE_RATE * it.durationMs) / 1000 }
        val buffer = DoubleArray(totalSamples)
        var cursor = 0

        for (note in notes) {
            val noteSamples = (SAMPLE_RATE * note.durationMs) / 1000
            val ringSamples = (noteSamples * 1.45).toInt()
            for (i in 0 until ringSamples) {
                val idx = cursor + i
                if (idx >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE.toDouble()
                val attack = (i / (SAMPLE_RATE * 0.008)).coerceAtMost(1.0)
                val env = attack * exp(-t * 6.5)

                // Tubular bell harmonics: fundamental + 2x + 3x + shimmer
                var sample = sin(2.0 * PI * note.melodyHz * t) * 0.55 +
                    sin(2.0 * PI * (note.melodyHz * 2.0) * t) * 0.25 * exp(-t * 9.0) +
                    sin(2.0 * PI * (note.melodyHz * 3.0) * t) * 0.12 * exp(-t * 14.0)

                if (note.bassHz > 0.0) {
                    val bassEnv = attack * exp(-t * 3.2)
                    sample += sin(2.0 * PI * note.bassHz * t) * 0.35 * bassEnv
                }

                buffer[idx] += sample * env
            }
            cursor += noteSamples
        }

        return ShortArray(totalSamples) { idx ->
            val clamped = (buffer[idx] * 0.45).coerceIn(-0.98, 0.98)
            (clamped * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
