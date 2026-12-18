package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class ProcessedVideoMedia(
    val thumbnailDataUri: String?,
    val localVideoPath: String?,
    val durationSeconds: Long
)

data class ProcessedAudioMedia(
    val fileName: String,
    val localAudioPath: String?,
    val durationSeconds: Long,
    val extractedTitle: String?,
    val extractedArtist: String?,
    val embeddedCoverDataUri: String?
)

data class CameraTarget(
    val uri: Uri,
    val file: File
)

object PhotoUtils {
    private const val MAX_AVATAR_PX = 256
    private const val MAX_MEDIA_PX = 640
    private const val DATA_URI_PREFIX = "data:image/jpeg;base64,"

    fun createCameraPhotoTarget(context: Context): CameraTarget {
        val dir = File(context.filesDir, "camera_captures").apply { mkdirs() }
        val file = File(dir, "cam_img_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return CameraTarget(uri = uri, file = file)
    }

    fun createCameraVideoTarget(context: Context): CameraTarget {
        val dir = File(context.filesDir, "camera_captures").apply { mkdirs() }
        val file = File(dir, "cam_vid_${UUID.randomUUID()}.mp4")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return CameraTarget(uri = uri, file = file)
    }

    suspend fun encodeUriToDataUri(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = MAX_AVATAR_PX,
        maxChars: Int = 175_000
    ): String? = withContext(Dispatchers.IO) {
        try {
            val bitmap = decodeScaledBitmap(context, uri, maxDimensionPx) ?: return@withContext null
            compressBitmapToDataUri(bitmap, maxChars)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun encodeFeedPhotoToDataUri(context: Context, uri: Uri): String? =
        encodeUriToDataUri(context, uri, maxDimensionPx = MAX_MEDIA_PX, maxChars = 210_000)

    suspend fun saveFeedPhotoToFile(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 1080
    ): String? = withContext(Dispatchers.IO) {
        try {
            val bitmap = decodeScaledBitmap(context, uri, maxDimensionPx) ?: return@withContext null
            val uploadsDir = File(context.filesDir, "uploads").apply { mkdirs() }
            val destFile = File(uploadsDir, "img_${UUID.randomUUID()}.jpg")
            destFile.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 84, out)
            }
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun decodeLocalImageFile(path: String?, maxDimensionPx: Int = 900): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            val maxSide = max(bounds.outWidth, bounds.outHeight)
            while (maxSide / sample > maxDimensionPx * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, opts)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun processAudioUri(context: Context, uri: Uri): ProcessedAudioMedia =
        withContext(Dispatchers.IO) {
            var displayName = "track.mp3"
            try {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) {
                                displayName = cursor.getString(idx)?.take(140) ?: displayName
                            }
                        }
                    }
            } catch (_: Exception) {
            }

            var localPath: String? = null
            var durationSec = 0L
            var title: String? = null
            var artist: String? = null
            var coverDataUri: String? = null

            try {
                val uploadsDir = File(context.filesDir, "uploads").apply { mkdirs() }
                val ext = displayName.substringAfterLast('.', "mp3")
                    .lowercase()
                    .takeIf { it.matches(Regex("[a-z0-9]{2,5}")) } ?: "mp3"
                val destFile = File(uploadsDir, "aud_${UUID.randomUUID()}.$ext")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val maxBytes = 25L * 1024L * 1024L
                    var copied = 0L
                    val buffer = ByteArray(16 * 1024)
                    destFile.outputStream().use { out ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            copied += read
                            if (copied > maxBytes) break
                            out.write(buffer, 0, read)
                        }
                    }
                    if (copied in 1..maxBytes) {
                        localPath = destFile.absolutePath
                    } else {
                        destFile.delete()
                    }
                }

                val retriever = MediaMetadataRetriever()
                try {
                    if (localPath != null) {
                        retriever.setDataSource(localPath)
                    } else {
                        retriever.setDataSource(context, uri)
                    }
                    val durationMs = retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_DURATION
                    )?.toLongOrNull() ?: 0L
                    if (durationMs > 0L) {
                        durationSec = (durationMs / 1000L).coerceIn(1L, 3600L)
                    }
                    title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                        ?.trim()
                        ?.takeIf { it.isNotBlank() }
                    artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                        ?.trim()
                        ?.takeIf { it.isNotBlank() }
                    val embeddedBytes = retriever.embeddedPicture
                    if (embeddedBytes != null && embeddedBytes.isNotEmpty()) {
                        val rawBmp = BitmapFactory.decodeByteArray(embeddedBytes, 0, embeddedBytes.size)
                        if (rawBmp != null) {
                            val scaled = scaleBitmap(rawBmp, MAX_MEDIA_PX)
                            coverDataUri = compressBitmapToDataUri(scaled, 210_000)
                            if (scaled != rawBmp) rawBmp.recycle()
                        }
                    }
                } finally {
                    retriever.release()
                }
            } catch (_: Exception) {
            }

            ProcessedAudioMedia(
                fileName = displayName,
                localAudioPath = localPath,
                durationSeconds = durationSec,
                extractedTitle = title ?: displayName.substringBeforeLast('.').takeIf { it.isNotBlank() },
                extractedArtist = artist,
                embeddedCoverDataUri = coverDataUri
            )
        }

    suspend fun processVideoUri(context: Context, uri: Uri): ProcessedVideoMedia =
        withContext(Dispatchers.IO) {
            var localPath: String? = null
            var durationSec = 0L
            var thumbDataUri: String? = null

            try {
                // Copy video into app-internal uploads folder for reliable local VideoView playback
                val uploadsDir = File(context.filesDir, "uploads").apply { mkdirs() }
                val destFile = File(uploadsDir, "vid_${UUID.randomUUID()}.mp4")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val maxBytes = 25L * 1024L * 1024L
                    var copied = 0L
                    val buffer = ByteArray(16 * 1024)
                    destFile.outputStream().use { out ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            copied += read
                            if (copied > maxBytes) break
                            out.write(buffer, 0, read)
                        }
                    }
                    if (copied in 1..maxBytes) {
                        localPath = destFile.absolutePath
                    } else {
                        destFile.delete()
                    }
                }

                val retriever = MediaMetadataRetriever()
                try {
                    if (localPath != null) {
                        retriever.setDataSource(localPath)
                    } else {
                        retriever.setDataSource(context, uri)
                    }
                    val durationMs = retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_DURATION
                    )?.toLongOrNull() ?: 0L
                    durationSec = (durationMs / 1000L).coerceIn(1L, 3600L)

                    val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    if (frame != null) {
                        val scaled = scaleBitmap(frame, MAX_MEDIA_PX)
                        thumbDataUri = compressBitmapToDataUri(scaled, 210_000)
                        if (scaled != frame) frame.recycle()
                    }
                } finally {
                    retriever.release()
                }
            } catch (_: Exception) {
                // Keep best-effort metadata
            }

            ProcessedVideoMedia(
                thumbnailDataUri = thumbDataUri,
                localVideoPath = localPath,
                durationSeconds = durationSec
            )
        }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxPx: Int): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val maxSide = max(info.size.width, info.size.height)
                if (maxSide > maxPx) {
                    val scale = maxPx.toFloat() / maxSide.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).roundToInt().coerceAtLeast(1),
                        (info.size.height * scale).roundToInt().coerceAtLeast(1)
                    )
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            @Suppress("DEPRECATION")
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val raw = BitmapFactory.decodeStream(stream) ?: return null
                val scaled = scaleBitmap(raw, maxPx)
                if (scaled != raw) raw.recycle()
                scaled
            }
        }
    }

    private fun scaleBitmap(raw: Bitmap, maxPx: Int): Bitmap {
        val maxSide = max(raw.width, raw.height)
        if (maxSide <= maxPx) return raw
        val scale = maxPx.toFloat() / maxSide.toFloat()
        return Bitmap.createScaledBitmap(
            raw,
            (raw.width * scale).roundToInt().coerceAtLeast(1),
            (raw.height * scale).roundToInt().coerceAtLeast(1),
            true
        )
    }

    private fun compressBitmapToDataUri(bitmap: Bitmap, maxChars: Int): String? {
        for (quality in listOf(78, 58, 40)) {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            val dataUri = "$DATA_URI_PREFIX$encoded"
            if (dataUri.length <= maxChars) return dataUri
        }
        return null
    }

    fun decodeDataUriToBitmap(dataUri: String?): Bitmap? {
        if (dataUri.isNullOrBlank()) return null
        return try {
            val base64Part = dataUri.substringAfter("base64,", dataUri)
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}
