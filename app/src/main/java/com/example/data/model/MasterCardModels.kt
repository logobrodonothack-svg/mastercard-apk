package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AvatarPreset(val displayName: String, val subtitle: String) {
    MASTERCARD_EMBLEM("MasterCard Emblem", "Signature obsidian & circles"),
    OBSIDIAN_GOLD("Obsidian Gold", "Executive dark crest"),
    VERMILION_PULSE("Vermilion Pulse", "Bold crimson aura"),
    CUSTOM_PHOTO("Custom Photo", "Your uploaded picture");

    companion object {
        fun fromRaw(raw: String): AvatarPreset =
            entries.firstOrNull { it.name == raw } ?: MASTERCARD_EMBLEM
    }
}

enum class MediaType(val displayName: String) {
    VIDEO("Video"),
    SHORT("Short"),
    PHOTO("Photo"),
    MUSIC("Music");

    companion object {
        fun fromRaw(raw: String): MediaType = entries.firstOrNull { it.name == raw } ?: VIDEO
    }
}

enum class SocialPlatform(
    val displayName: String,
    val baseUrl: String,
    val handlePrefix: String,
    val placeholderHandle: String,
    val connectWebUrl: String
) {
    YOUTUBE(
        displayName = "YouTube",
        baseUrl = "https://www.youtube.com/",
        handlePrefix = "@",
        placeholderHandle = "@yourchannel",
        connectWebUrl = "https://studio.youtube.com/"
    ),
    TIKTOK(
        displayName = "TikTok",
        baseUrl = "https://www.tiktok.com/",
        handlePrefix = "@",
        placeholderHandle = "@yourtiktok",
        connectWebUrl = "https://www.tiktok.com/login"
    ),
    FACEBOOK(
        displayName = "Facebook",
        baseUrl = "https://www.facebook.com/",
        handlePrefix = "",
        placeholderHandle = "your.page",
        connectWebUrl = "https://www.facebook.com/"
    ),
    INSTAGRAM(
        displayName = "Instagram",
        baseUrl = "https://www.instagram.com/",
        handlePrefix = "",
        placeholderHandle = "your_instagram",
        connectWebUrl = "https://www.instagram.com/"
    ),
    THREADS(
        displayName = "Threads",
        baseUrl = "https://www.threads.net/",
        handlePrefix = "@",
        placeholderHandle = "@yourthreads",
        connectWebUrl = "https://www.threads.net/"
    );

    fun normalizeHandle(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        return if (handlePrefix == "@") {
            if (trimmed.startsWith("@")) trimmed else "@$trimmed"
        } else {
            trimmed.removePrefix("@")
        }
    }

    fun buildProfileUrl(handleInput: String): String {
        val clean = normalizeHandle(handleInput)
        if (clean.isBlank()) return baseUrl
        return when (this) {
            YOUTUBE -> "https://www.youtube.com/$clean"
            TIKTOK -> "https://www.tiktok.com/$clean"
            FACEBOOK -> "https://www.facebook.com/$clean"
            INSTAGRAM -> "https://www.instagram.com/$clean/"
            THREADS -> "https://www.threads.net/$clean"
        }
    }

    companion object {
        fun fromRaw(raw: String): SocialPlatform =
            entries.firstOrNull { it.name == raw } ?: YOUTUBE
    }
}

enum class NotifType(val displayName: String) {
    UPLOAD("Uploads"),
    COMMENT("Comments"),
    ACCOUNT("Account"),
    SYSTEM("System");

    companion object {
        fun fromRaw(raw: String): NotifType = entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class NotificationSoundOption(val label: String) {
    CAROL_OF_THE_BELLS("Carol of the Bells (Instrumental)"),
    CLASSIC_CHIME("Classic Chime"),
    SILENT("Silent");

    companion object {
        fun fromLabel(raw: String): NotificationSoundOption =
            entries.firstOrNull { it.label == raw } ?: CAROL_OF_THE_BELLS
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val activeAccountId: String = "primary",
    val fullName: String = "",
    val email: String = "",
    val handle: String = "@mastercard",
    val avatarPreset: String = AvatarPreset.MASTERCARD_EMBLEM.name,
    val customPhotoData: String? = null,
    val coverImageData: String? = null,
    val verified: Boolean = true,
    val pushNotificationsEnabled: Boolean = true,
    val notificationSound: String = NotificationSoundOption.CAROL_OF_THE_BELLS.label,
    val autoplayShorts: Boolean = true,
    val profileCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedPreset(): AvatarPreset = AvatarPreset.fromRaw(avatarPreset)
    fun resolvedSound(): NotificationSoundOption = NotificationSoundOption.fromLabel(notificationSound)
    fun activeChannelId(): String = "${userId}_$activeAccountId"
    fun channelSlug(): String = handle.trim().removePrefix("@")
        .lowercase()
        .replace(Regex("[^a-z0-9._-]"), "")
        .ifBlank { activeAccountId.ifBlank { "channel" } }
    fun channelRoutePath(): String = "/u/channel/${channelSlug()}"
}

@Keep
@IgnoreExtraProperties
data class CreatorAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val handle: String = "@mastercard",
    val bio: String = "",
    val avatarPreset: String = AvatarPreset.MASTERCARD_EMBLEM.name,
    val customPhotoData: String? = null,
    val coverImageData: String? = null,
    val verified: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedPreset(): AvatarPreset = AvatarPreset.fromRaw(avatarPreset)
}

@Keep
@IgnoreExtraProperties
data class ChannelProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountId: String = "primary",
    val displayName: String = "",
    val handle: String = "@mastercard",
    val bio: String = "",
    val avatarPreset: String = AvatarPreset.MASTERCARD_EMBLEM.name,
    val customPhotoData: String? = null,
    val coverImageData: String? = null,
    val verified: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedPreset(): AvatarPreset = AvatarPreset.fromRaw(avatarPreset)
    fun channelSlug(): String = handle.trim().removePrefix("@")
        .lowercase()
        .replace(Regex("[^a-z0-9._-]"), "")
        .ifBlank { accountId.ifBlank { "channel" } }
    fun channelRoutePath(): String = "/u/channel/${channelSlug()}"
}

@Keep
@IgnoreExtraProperties
data class ConnectedSocialAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channelId: String = "",
    val platform: String = SocialPlatform.YOUTUBE.name,
    val accountHandle: String = "",
    val profileUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedPlatform(): SocialPlatform = SocialPlatform.fromRaw(platform)
}

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val displayLabel: String,
    val durationLabel: String,
    val coverImageData: String? = null,
    val localAudioPath: String? = null,
    val isUploadedMp3: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class UploadedMusicTrack(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channelId: String = "",
    val title: String = "",
    val artist: String = "",
    val coverImageData: String? = null,
    val localAudioPath: String? = null,
    val fileName: String = "",
    val durationSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toMusicTrack(): MusicTrack {
        val mins = (durationSeconds / 60L).coerceAtLeast(0L)
        val secs = (durationSeconds % 60L).coerceAtLeast(0L)
        val dur = if (durationSeconds > 0L) "$mins:${secs.toString().padStart(2, '0')}" else "MP3"
        return MusicTrack(
            id = id,
            title = title,
            artist = artist,
            displayLabel = if (artist.isNotBlank()) "$artist - $title" else title,
            durationLabel = dur,
            coverImageData = coverImageData,
            localAudioPath = localAudioPath,
            isUploadedMp3 = true
        )
    }
}

object MusicCatalog {
    val tracks: List<MusicTrack> = listOf(
        MusicTrack(
            id = "apt_rose_bruno",
            title = "APT",
            artist = "ROSÉ Bruno Mars",
            displayLabel = "ROSÉ Bruno Mars - APT",
            durationLabel = "2:50"
        ),
        MusicTrack(
            id = "carol_bells",
            title = "Carol of the Bells (Instrumental)",
            artist = "MasterCard Holiday Ensemble",
            displayLabel = "Carol of the Bells (Instrumental)",
            durationLabel = "2:15"
        ),
        MusicTrack(
            id = "mastercard_pulse",
            title = "Priceless Pulse",
            artist = "MasterCard Studio",
            displayLabel = "MasterCard Studio - Priceless Pulse",
            durationLabel = "1:45"
        ),
        MusicTrack(
            id = "neon_skyline",
            title = "Neon Skyline",
            artist = "Amber & Crimson",
            displayLabel = "Amber & Crimson - Neon Skyline",
            durationLabel = "2:30"
        )
    )

    val featuredAptTrack: MusicTrack = tracks.first()

    fun findById(id: String?, uploaded: List<MusicTrack> = emptyList()): MusicTrack? =
        uploaded.firstOrNull { it.id == id } ?: tracks.firstOrNull { it.id == id }
}

data class DraftCarouselItem(
    val id: String,
    val mediaType: MediaType,
    val localMediaPath: String?,
    val previewThumbDataUri: String?,
    val durationSeconds: Long = 0L
)

data class MediaSlide(
    val mediaType: MediaType,
    val localPath: String?,
    val fallbackThumbDataUri: String? = null
)

object MentionHashtagUtils {
    val MENTION_REGEX = Regex("@[A-Za-z0-9_.-]+")
    val HASHTAG_REGEX = Regex("#[A-Za-z0-9_]+")
    val TOKEN_REGEX = Regex("(@[A-Za-z0-9_.-]+|#[A-Za-z0-9_]+)")

    val defaultTrendingHashtags: List<String> = listOf(
        "#MasterCard",
        "#Shorts",
        "#Vlog",
        "#PhotoCarousel",
        "#Creators"
    )

    fun extractMentions(vararg texts: String): List<String> =
        texts.asSequence()
            .flatMap { text -> MENTION_REGEX.findAll(text).map { it.value } }
            .distinctBy { it.lowercase() }
            .take(30)
            .toList()

    fun extractHashtags(vararg texts: String): List<String> =
        texts.asSequence()
            .flatMap { text -> HASHTAG_REGEX.findAll(text).map { it.value } }
            .distinctBy { it.lowercase() }
            .take(30)
            .toList()

    fun appendToken(current: String, token: String, maxLen: Int): String {
        val cleanToken = token.trim()
        if (cleanToken.isEmpty()) return current
        val activeAtPrefix = Regex(".*@[A-Za-z0-9_.-]*$")
        val activeHashPrefix = Regex(".*#[A-Za-z0-9_]*$")
        val replaced = when {
            cleanToken.startsWith("@") && activeAtPrefix.matches(current) -> {
                val idx = current.lastIndexOf('@')
                current.substring(0, idx) + cleanToken + " "
            }
            cleanToken.startsWith("#") && activeHashPrefix.matches(current) -> {
                val idx = current.lastIndexOf('#')
                current.substring(0, idx) + cleanToken + " "
            }
            current.isBlank() -> "$cleanToken "
            current.endsWith(" ") || current.endsWith("\n") -> "$current$cleanToken "
            else -> "$current $cleanToken "
        }
        return replaced.take(maxLen)
    }

    fun activeAutocompletePrefix(text: String, prefixChar: Char): String? {
        val tail = text.substringAfterLast(' ').substringAfterLast('\n')
        return if (tail.startsWith(prefixChar)) tail else null
    }
}

@Keep
@IgnoreExtraProperties
data class MediaPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channelId: String = "",
    val authorName: String = "",
    val authorHandle: String = "@mastercard",
    val authorAvatarPreset: String = AvatarPreset.MASTERCARD_EMBLEM.name,
    val authorCustomPhotoData: String? = null,
    val authorVerified: Boolean = true,
    val mediaType: String = MediaType.VIDEO.name,
    val title: String = "",
    val caption: String = "",
    val thumbnailData: String? = null,
    val localMediaPath: String? = null,
    val durationSeconds: Long = 0L,
    val musicId: String? = null,
    val musicTitle: String? = null,
    val musicArtist: String? = null,
    val slideMediaTypes: List<String> = emptyList(),
    val slideLocalPaths: List<String> = emptyList(),
    val hashtags: List<String> = emptyList(),
    val mentions: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedMediaType(): MediaType = MediaType.fromRaw(mediaType)
    fun resolvedAuthorPreset(): AvatarPreset = AvatarPreset.fromRaw(authorAvatarPreset)
    fun isCarousel(): Boolean = slideLocalPaths.size > 1 && slideMediaTypes.size == slideLocalPaths.size
    fun resolvedSlides(): List<MediaSlide> {
        if (slideLocalPaths.isNotEmpty() && slideLocalPaths.size == slideMediaTypes.size) {
            return slideLocalPaths.indices.map { idx ->
                MediaSlide(
                    mediaType = MediaType.fromRaw(slideMediaTypes[idx]),
                    localPath = slideLocalPaths[idx],
                    fallbackThumbDataUri = if (idx == 0) thumbnailData else null
                )
            }
        }
        return listOf(
            MediaSlide(
                mediaType = resolvedMediaType(),
                localPath = localMediaPath,
                fallbackThumbDataUri = thumbnailData
            )
        )
    }

    fun formattedMusic(): String? = when {
        musicId == "apt_rose_bruno" -> "ROSÉ Bruno Mars - APT"
        !musicArtist.isNullOrBlank() && !musicTitle.isNullOrBlank() -> "$musicArtist - $musicTitle"
        !musicTitle.isNullOrBlank() -> musicTitle
        else -> null
    }
}

@Keep
@IgnoreExtraProperties
data class CommentItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetId: String = "",
    val authorName: String = "",
    val authorHandle: String = "@mastercard",
    val authorAvatarPreset: String = AvatarPreset.MASTERCARD_EMBLEM.name,
    val authorCustomPhotoData: String? = null,
    val authorVerified: Boolean = true,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedAuthorPreset(): AvatarPreset = AvatarPreset.fromRaw(authorAvatarPreset)
}

@Keep
@IgnoreExtraProperties
data class MessageThread(
    @DocumentId val id: String = "",
    val userId: String = "",
    val peerName: String = "",
    val peerHandle: String = "",
    val peerAvatarPreset: String = AvatarPreset.MASTERCARD_EMBLEM.name,
    val peerVerified: Boolean = true,
    val lastMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedPreset(): AvatarPreset = AvatarPreset.fromRaw(peerAvatarPreset)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val threadId: String = "",
    val senderName: String = "",
    val text: String = "",
    val mediaType: String? = null,
    val mediaData: String? = null,
    val localMediaPath: String? = null,
    val musicId: String? = null,
    val musicTitle: String? = null,
    val musicArtist: String? = null,
    val outgoing: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedMediaType(): MediaType? = mediaType?.let { MediaType.fromRaw(it) }
    fun formattedMusic(): String? = when {
        musicId == "apt_rose_bruno" -> "ROSÉ Bruno Mars - APT"
        !musicArtist.isNullOrBlank() && !musicTitle.isNullOrBlank() -> "$musicArtist - $musicTitle"
        !musicTitle.isNullOrBlank() -> musicTitle
        else -> null
    }
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val notifType: String = NotifType.SYSTEM.name,
    val channelId: String? = null,
    val postId: String? = null,
    val read: Boolean = false,
    val soundName: String = NotificationSoundOption.CAROL_OF_THE_BELLS.label,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedType(): NotifType = NotifType.fromRaw(notifType)
}

enum class SearchMode(val label: String) {
    TEXT("Search"),
    VOICE("Voice"),
    SONG("Song");

    companion object {
        fun fromRaw(raw: String): SearchMode = entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

@Keep
@IgnoreExtraProperties
data class SearchHistoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val query: String = "",
    val searchMode: String = SearchMode.TEXT.name,
    val matchedPostId: String? = null,
    val thumbnailData: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedMode(): SearchMode = SearchMode.fromRaw(searchMode)
}

enum class DeviceStatus {
    ACTIVE,
    LOGGED_OUT;

    companion object {
        fun fromRaw(raw: String): DeviceStatus = entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

@Keep
@IgnoreExtraProperties
data class DeviceSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceName: String = "",
    val deviceModel: String = "",
    val platformVersion: String = "",
    val status: String = DeviceStatus.ACTIVE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedStatus(): DeviceStatus = DeviceStatus.fromRaw(status)
}

enum class ScheduledUploadStatus(val displayName: String) {
    SCHEDULED("Scheduled"),
    PUBLISHED("Published"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String): ScheduledUploadStatus =
            entries.firstOrNull { it.name == raw } ?: SCHEDULED
    }
}

@Keep
@IgnoreExtraProperties
data class ScheduledUpload(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mediaType: String = MediaType.SHORT.name,
    val title: String = "",
    val caption: String = "",
    val scheduledAtMillis: Long = 0L,
    val status: String = ScheduledUploadStatus.SCHEDULED.name,
    val musicId: String? = null,
    val musicTitle: String? = null,
    val musicArtist: String? = null,
    val thumbnailData: String? = null,
    val localMediaPath: String? = null,
    val durationSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedMediaType(): MediaType = MediaType.fromRaw(mediaType)
    fun resolvedStatus(): ScheduledUploadStatus = ScheduledUploadStatus.fromRaw(status)
    fun formattedMusic(): String? = when {
        musicId == "apt_rose_bruno" -> "ROSÉ Bruno Mars - APT"
        !musicArtist.isNullOrBlank() && !musicTitle.isNullOrBlank() -> "$musicArtist - $musicTitle"
        !musicTitle.isNullOrBlank() -> musicTitle
        else -> null
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
