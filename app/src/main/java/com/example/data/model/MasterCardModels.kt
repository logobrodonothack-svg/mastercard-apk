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
    PHOTO("Photo");

    companion object {
        fun fromRaw(raw: String): MediaType = entries.firstOrNull { it.name == raw } ?: VIDEO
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
    val verified: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedPreset(): AvatarPreset = AvatarPreset.fromRaw(avatarPreset)
}

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val displayLabel: String,
    val durationLabel: String
)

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

    fun findById(id: String?): MusicTrack? = tracks.firstOrNull { it.id == id }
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedMediaType(): MediaType = MediaType.fromRaw(mediaType)
    fun resolvedAuthorPreset(): AvatarPreset = AvatarPreset.fromRaw(authorAvatarPreset)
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

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
