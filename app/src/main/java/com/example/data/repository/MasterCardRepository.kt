package com.example.data.repository

import android.content.Context
import android.os.Build
import com.example.R
import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.AppNotification
import com.example.data.model.AvatarPreset
import com.example.data.model.ChannelProfile
import com.example.data.model.ChatMessage
import com.example.data.model.CommentItem
import com.example.data.model.ConnectedSocialAccount
import com.example.data.model.CreatorAccount
import com.example.data.model.DeviceSession
import com.example.data.model.DeviceStatus
import com.example.data.model.MediaPost
import com.example.data.model.MediaType
import com.example.data.model.MessageThread
import com.example.data.model.MusicTrack
import com.example.data.model.NotifType
import com.example.data.model.NotificationSoundOption
import com.example.data.model.ScheduledUpload
import com.example.data.model.ScheduledUploadStatus
import com.example.data.model.SearchHistoryItem
import com.example.data.model.SearchMode
import com.example.data.model.SocialPlatform
import com.example.data.model.UploadedMusicTrack
import com.example.data.model.UserAccount
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MasterCardRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun handleStreamError(error: Throwable, uid: String, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    fun observeAccount(userId: String): Flow<UserAccount?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeCreatorAccounts(userId: String): Flow<List<CreatorAccount>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/accounts"
        emitAll(
            db.collection("users").document(uid).collection("accounts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CreatorAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observePosts(userId: String): Flow<List<MediaPost>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "posts"
        emitAll(
            db.collection("posts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MediaPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeChannels(userId: String): Flow<List<ChannelProfile>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "channels"
        emitAll(
            db.collection("channels")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChannelProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMusicTracks(userId: String): Flow<List<UploadedMusicTrack>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "musicTracks"
        emitAll(
            db.collection("musicTracks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        UploadedMusicTrack::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeConnectedAccounts(channelId: String): Flow<List<ConnectedSocialAccount>> = flow {
        val uid = requireUserId()
        val path = "channels/$channelId/connectedAccounts"
        emitAll(
            db.collection("channels").document(channelId).collection("connectedAccounts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ConnectedSocialAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeLikedPostIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/likedPosts"
        emitAll(
            db.collection("users").document(uid).collection("likedPosts")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeSubscribedChannelIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/subscriptions"
        emitAll(
            db.collection("users").document(uid).collection("subscriptions")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observePostComments(postId: String): Flow<List<CommentItem>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CommentItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeChannelComments(channelId: String): Flow<List<CommentItem>> = flow {
        val uid = requireUserId()
        val path = "channels/$channelId/comments"
        emitAll(
            db.collection("channels").document(channelId).collection("comments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CommentItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeThreads(userId: String): Flow<List<MessageThread>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/threads"
        emitAll(
            db.collection("users").document(uid).collection("threads")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MessageThread::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeThreadMessages(userId: String, threadId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/threads/$threadId/messages"
        emitAll(
            db.collection("users").document(uid).collection("threads")
                .document(threadId).collection("messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AppNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun savePrimaryOrActiveProfile(
        accountId: String = "primary",
        fullName: String,
        email: String,
        handle: String,
        bio: String,
        avatarPreset: AvatarPreset,
        customPhotoData: String?,
        coverImageData: String? = null,
        verified: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim()
            val cleanEmail = email.trim()
            val cleanHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }
            val cleanBio = bio.trim().take(240)
            require(cleanName.length in 1..60) { "Full name must be 1-60 characters." }
            require(cleanEmail.length in 3..120) { "Enter a valid email address." }
            require(cleanHandle.length in 2..40) { "Handle must be 2-40 characters." }
            if (customPhotoData != null) {
                require(customPhotoData.length <= 180_000) { "Selected photo is too large." }
            }
            if (coverImageData != null) {
                require(coverImageData.length <= 220_000) { "Selected cover image is too large." }
            }

            val userRef = db.collection("users").document(uid)
            val subAccountRef = userRef.collection("accounts").document(accountId)
            val channelId = "${uid}_$accountId"
            val channelRef = db.collection("channels").document(channelId)

            val userSnap = userRef.get().await()
            val subSnap = subAccountRef.get().await()
            val channelSnap = channelRef.get().await()

            val batch = db.batch()
            if (!userSnap.exists()) {
                docPath = userRef.path
                val userCreate = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "activeAccountId" to accountId,
                    "fullName" to cleanName,
                    "email" to cleanEmail,
                    "handle" to cleanHandle,
                    "avatarPreset" to avatarPreset.name,
                    "customPhotoData" to customPhotoData,
                    "coverImageData" to coverImageData,
                    "verified" to verified,
                    "pushNotificationsEnabled" to true,
                    "notificationSound" to NotificationSoundOption.CAROL_OF_THE_BELLS.label,
                    "autoplayShorts" to true,
                    "profileCompleted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(userRef, userCreate)
            } else {
                docPath = userRef.path
                val userUpdate = mutableMapOf<String, Any>(
                    "activeAccountId" to accountId,
                    "fullName" to cleanName,
                    "email" to cleanEmail,
                    "handle" to cleanHandle,
                    "avatarPreset" to avatarPreset.name,
                    "verified" to verified,
                    "profileCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (customPhotoData != null) {
                    userUpdate["customPhotoData"] = customPhotoData
                } else if (userSnap.contains("customPhotoData")) {
                    userUpdate["customPhotoData"] = FieldValue.delete()
                }
                if (coverImageData != null) {
                    userUpdate["coverImageData"] = coverImageData
                } else if (userSnap.contains("coverImageData")) {
                    userUpdate["coverImageData"] = FieldValue.delete()
                }
                batch.update(userRef, userUpdate)
            }

            if (!subSnap.exists()) {
                val accCreate = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "email" to cleanEmail,
                    "handle" to cleanHandle,
                    "bio" to cleanBio,
                    "avatarPreset" to avatarPreset.name,
                    "customPhotoData" to customPhotoData,
                    "coverImageData" to coverImageData,
                    "verified" to verified,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(subAccountRef, accCreate)
            } else {
                val accUpdate = mutableMapOf<String, Any>(
                    "fullName" to cleanName,
                    "email" to cleanEmail,
                    "handle" to cleanHandle,
                    "bio" to cleanBio,
                    "avatarPreset" to avatarPreset.name,
                    "verified" to verified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (customPhotoData != null) {
                    accUpdate["customPhotoData"] = customPhotoData
                } else if (subSnap.contains("customPhotoData")) {
                    accUpdate["customPhotoData"] = FieldValue.delete()
                }
                if (coverImageData != null) {
                    accUpdate["coverImageData"] = coverImageData
                } else if (subSnap.contains("coverImageData")) {
                    accUpdate["coverImageData"] = FieldValue.delete()
                }
                batch.update(subAccountRef, accUpdate)
            }

            if (!channelSnap.exists()) {
                val chCreate = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "accountId" to accountId,
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "bio" to cleanBio,
                    "avatarPreset" to avatarPreset.name,
                    "customPhotoData" to customPhotoData,
                    "coverImageData" to coverImageData,
                    "verified" to verified,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(channelRef, chCreate)
            } else {
                val chUpdate = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "bio" to cleanBio,
                    "avatarPreset" to avatarPreset.name,
                    "verified" to verified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (customPhotoData != null) {
                    chUpdate["customPhotoData"] = customPhotoData
                } else if (channelSnap.contains("customPhotoData")) {
                    chUpdate["customPhotoData"] = FieldValue.delete()
                }
                if (coverImageData != null) {
                    chUpdate["coverImageData"] = coverImageData
                } else if (channelSnap.contains("coverImageData")) {
                    chUpdate["coverImageData"] = FieldValue.delete()
                }
                batch.update(channelRef, chUpdate)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addAndSwitchAccount(
        fullName: String,
        email: String,
        handle: String,
        bio: String,
        avatarPreset: AvatarPreset,
        customPhotoData: String?,
        coverImageData: String? = null,
        verified: Boolean
    ): Result<String> {
        val accountId = "acc_${System.currentTimeMillis()}"
        val res = savePrimaryOrActiveProfile(
            accountId = accountId,
            fullName = fullName,
            email = email,
            handle = handle,
            bio = bio,
            avatarPreset = avatarPreset,
            customPhotoData = customPhotoData,
            coverImageData = coverImageData,
            verified = verified
        )
        return res.map { accountId }
    }

    suspend fun switchActiveAccount(account: CreatorAccount): Result<Unit> {
        return savePrimaryOrActiveProfile(
            accountId = account.id,
            fullName = account.fullName,
            email = account.email,
            handle = account.handle,
            bio = account.bio,
            avatarPreset = account.resolvedPreset(),
            customPhotoData = account.customPhotoData,
            coverImageData = account.coverImageData,
            verified = account.verified
        )
    }

    suspend fun updateNotificationSettings(
        pushEnabled: Boolean,
        sound: NotificationSoundOption,
        autoplayShorts: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "pushNotificationsEnabled" to pushEnabled,
                    "notificationSound" to sound.label,
                    "autoplayShorts" to autoplayShorts,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishPost(
        account: UserAccount,
        mediaType: MediaType,
        title: String,
        caption: String,
        thumbnailData: String?,
        localMediaPath: String?,
        durationSeconds: Long,
        musicTrack: MusicTrack? = null,
        slideMediaTypes: List<String> = emptyList(),
        slideLocalPaths: List<String> = emptyList()
    ): Result<String> {
        var docPath = "posts"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanCaption = caption.trim()
            require(cleanTitle.length in 1..100) { "Title must be 1-100 characters." }
            require(cleanCaption.length <= 400) { "Caption must be 400 characters or fewer." }
            if (thumbnailData != null) {
                require(thumbnailData.length <= 220_000) { "Media thumbnail too large." }
            }
            require(slideMediaTypes.size <= 100 && slideLocalPaths.size <= 100) {
                "Carousel supports up to 100 items."
            }
            require(slideMediaTypes.size == slideLocalPaths.size) {
                "Carousel slides mismatch."
            }

            val hashtags = com.example.data.model.MentionHashtagUtils.extractHashtags(cleanTitle, cleanCaption)
            val mentions = com.example.data.model.MentionHashtagUtils.extractMentions(cleanTitle, cleanCaption)

            val postRef = db.collection("posts").document()
            docPath = postRef.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "channelId" to account.activeChannelId(),
                "authorName" to account.fullName.ifBlank { "MasterCard Creator" },
                "authorHandle" to account.handle.ifBlank { "@mastercard" },
                "authorAvatarPreset" to account.avatarPreset,
                "authorCustomPhotoData" to account.customPhotoData,
                "authorVerified" to account.verified,
                "mediaType" to mediaType.name,
                "title" to cleanTitle,
                "caption" to cleanCaption,
                "thumbnailData" to thumbnailData,
                "localMediaPath" to localMediaPath,
                "durationSeconds" to durationSeconds.coerceIn(0L, 3600L),
                "musicId" to musicTrack?.id,
                "musicTitle" to musicTrack?.title,
                "musicArtist" to musicTrack?.artist,
                "slideMediaTypes" to slideMediaTypes.takeIf { it.isNotEmpty() },
                "slideLocalPaths" to slideLocalPaths.takeIf { it.isNotEmpty() },
                "hashtags" to hashtags.takeIf { it.isNotEmpty() },
                "mentions" to mentions.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            postRef.set(payload).await()
            Result.success(postRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishMultiplePosts(
        account: UserAccount,
        items: List<com.example.data.model.DraftCarouselItem>,
        title: String,
        caption: String,
        musicTrack: MusicTrack? = null
    ): Result<List<String>> {
        var docPath = "posts"
        return try {
            val uid = requireUserId()
            require(items.isNotEmpty() && items.size <= 100) {
                "Select between 1 and 100 items to publish."
            }
            val cleanTitle = title.trim()
            val cleanCaption = caption.trim()
            require(cleanTitle.length in 1..100) { "Title must be 1-100 characters." }
            require(cleanCaption.length <= 400) { "Caption must be 400 characters or fewer." }

            val hashtags = com.example.data.model.MentionHashtagUtils.extractHashtags(cleanTitle, cleanCaption)
            val mentions = com.example.data.model.MentionHashtagUtils.extractMentions(cleanTitle, cleanCaption)
            val createdIds = mutableListOf<String>()

            items.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEachIndexed { idx, item ->
                    val globalIndex = createdIds.size + idx + 1
                    val numberedTitle = if (items.size > 1) {
                        val suffix = " ($globalIndex/${items.size})"
                        "${cleanTitle.take((100 - suffix.length).coerceAtLeast(1))}$suffix"
                    } else {
                        cleanTitle
                    }
                    val postRef = db.collection("posts").document()
                    docPath = postRef.path
                    val payload = mutableMapOf<String, Any?>(
                        "userId" to uid,
                        "channelId" to account.activeChannelId(),
                        "authorName" to account.fullName.ifBlank { "MasterCard Creator" },
                        "authorHandle" to account.handle.ifBlank { "@mastercard" },
                        "authorAvatarPreset" to account.avatarPreset,
                        "authorCustomPhotoData" to account.customPhotoData,
                        "authorVerified" to account.verified,
                        "mediaType" to item.mediaType.name,
                        "title" to numberedTitle,
                        "caption" to cleanCaption,
                        "thumbnailData" to item.previewThumbDataUri?.takeIf { it.length <= 220_000 },
                        "localMediaPath" to item.localMediaPath,
                        "durationSeconds" to if (item.mediaType == MediaType.PHOTO) 0L else item.durationSeconds.coerceIn(1L, 3600L),
                        "musicId" to musicTrack?.id,
                        "musicTitle" to musicTrack?.title,
                        "musicArtist" to musicTrack?.artist,
                        "hashtags" to hashtags.takeIf { it.isNotEmpty() },
                        "mentions" to mentions.takeIf { it.isNotEmpty() },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    batch.set(postRef, payload)
                    createdIds += postRef.id
                }
                batch.commit().await()
            }
            Result.success(createdIds)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        var docPath = "posts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank())
            val ref = db.collection("posts").document(postId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePosts(postIds: List<String>): Result<Int> {
        var docPath = "posts"
        return try {
            requireUserId()
            val cleanIds = postIds.filter { it.isNotBlank() }.distinct()
            if (cleanIds.isEmpty()) return Result.success(0)
            cleanIds.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { pid ->
                    val ref = db.collection("posts").document(pid)
                    docPath = ref.path
                    batch.delete(ref)
                }
                batch.commit().await()
            }
            Result.success(cleanIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLikePost(postId: String, currentlyLiked: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/likedPosts/$postId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("likedPosts").document(postId)
            docPath = ref.path
            if (currentlyLiked) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleSubscribeChannel(
        channelId: String,
        channelName: String,
        currentlySubscribed: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/subscriptions/$channelId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("subscriptions").document(channelId)
            docPath = ref.path
            if (currentlySubscribed) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "channelId" to channelId,
                        "channelName" to channelName.take(60),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addPostComment(
        account: UserAccount,
        postId: String,
        text: String
    ): Result<Unit> {
        return addCommentToCollection(
            collectionRef = db.collection("posts").document(postId).collection("comments"),
            targetId = postId,
            account = account,
            text = text
        )
    }

    suspend fun addChannelComment(
        account: UserAccount,
        channelId: String,
        text: String
    ): Result<Unit> {
        return addCommentToCollection(
            collectionRef = db.collection("channels").document(channelId).collection("comments"),
            targetId = channelId,
            account = account,
            text = text
        )
    }

    private suspend fun addCommentToCollection(
        collectionRef: com.google.firebase.firestore.CollectionReference,
        targetId: String,
        account: UserAccount,
        text: String
    ): Result<Unit> {
        var docPath = collectionRef.path
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            require(cleanText.length in 1..300) { "Comment must be 1-300 characters." }
            val ref = collectionRef.document()
            docPath = ref.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "targetId" to targetId,
                "authorName" to account.fullName.ifBlank { "MasterCard Member" },
                "authorHandle" to account.handle.ifBlank { "@mastercard" },
                "authorAvatarPreset" to account.avatarPreset,
                "authorCustomPhotoData" to account.customPhotoData,
                "authorVerified" to account.verified,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun startThreadAndSendMessage(
        account: UserAccount,
        peerName: String,
        peerHandle: String,
        peerAvatarPreset: AvatarPreset,
        peerVerified: Boolean,
        initialMessage: String,
        mediaType: MediaType? = null,
        mediaData: String? = null,
        localMediaPath: String? = null,
        musicTrack: MusicTrack? = null
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/threads"
        return try {
            val uid = requireUserId()
            val cleanPeer = peerName.trim()
            val cleanHandle = peerHandle.trim().let { if (it.startsWith("@")) it else "@$it" }
            val cleanMsg = initialMessage.trim().take(500)
            require(cleanPeer.length in 1..60) { "Recipient name is required." }
            require(cleanHandle.length in 2..40) { "Recipient handle is required." }
            require(cleanMsg.isNotEmpty() || mediaData != null || musicTrack != null) {
                "Enter a message, attach media, or pick music."
            }
            if (mediaData != null) {
                require(mediaData.length <= 220_000) { "Selected media thumbnail is too large." }
            }

            val summaryText = buildThreadSummary(cleanMsg, mediaType, musicTrack)
            val threadRef = db.collection("users").document(uid).collection("threads").document()
            val msgRef = threadRef.collection("messages").document()
            docPath = threadRef.path

            val msgPayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "threadId" to threadRef.id,
                "senderName" to account.fullName.ifBlank { "Me" },
                "text" to cleanMsg,
                "mediaType" to mediaType?.name,
                "mediaData" to mediaData,
                "localMediaPath" to localMediaPath,
                "musicId" to musicTrack?.id,
                "musicTitle" to musicTrack?.title,
                "musicArtist" to musicTrack?.artist,
                "outgoing" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(
                threadRef,
                mapOf(
                    "userId" to uid,
                    "peerName" to cleanPeer,
                    "peerHandle" to cleanHandle,
                    "peerAvatarPreset" to peerAvatarPreset.name,
                    "peerVerified" to peerVerified,
                    "lastMessage" to summaryText.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(msgRef, msgPayload)
            batch.commit().await()
            Result.success(threadRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendMessageInThread(
        account: UserAccount,
        threadId: String,
        text: String,
        mediaType: MediaType? = null,
        mediaData: String? = null,
        localMediaPath: String? = null,
        musicTrack: MusicTrack? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/threads/$threadId/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty() || mediaData != null || musicTrack != null) {
                "Enter a message, attach media, or pick music."
            }
            if (mediaData != null) {
                require(mediaData.length <= 220_000) { "Selected media thumbnail is too large." }
            }

            val summaryText = buildThreadSummary(cleanText, mediaType, musicTrack)
            val threadRef = db.collection("users").document(uid).collection("threads").document(threadId)
            val msgRef = threadRef.collection("messages").document()
            docPath = msgRef.path

            val msgPayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "threadId" to threadId,
                "senderName" to account.fullName.ifBlank { "Me" },
                "text" to cleanText,
                "mediaType" to mediaType?.name,
                "mediaData" to mediaData,
                "localMediaPath" to localMediaPath,
                "musicId" to musicTrack?.id,
                "musicTitle" to musicTrack?.title,
                "musicArtist" to musicTrack?.artist,
                "outgoing" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(
                threadRef,
                mapOf(
                    "lastMessage" to summaryText.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun buildThreadSummary(
        text: String,
        mediaType: MediaType?,
        musicTrack: MusicTrack?
    ): String {
        val parts = mutableListOf<String>()
        if (mediaType != null) parts.add("[${mediaType.displayName}]")
        if (musicTrack != null) parts.add("♪ ${musicTrack.displayLabel}")
        if (text.isNotBlank()) parts.add(text)
        return parts.joinToString(" ").ifBlank { "Message" }
    }

    suspend fun createNotification(
        title: String,
        body: String,
        notifType: NotifType,
        soundName: String,
        channelId: String? = null,
        postId: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notifications").document()
            docPath = ref.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to title.trim().take(80),
                "body" to body.trim().take(240),
                "notifType" to notifType.name,
                "channelId" to channelId?.takeIf { it.isNotBlank() },
                "postId" to postId?.takeIf { it.isNotBlank() },
                "read" to false,
                "soundName" to soundName.ifBlank { NotificationSoundOption.CAROL_OF_THE_BELLS.label },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications/$notifId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notifications").document(notifId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notifId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications/$notifId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notifications").document(notifId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun uploadMusicTrack(
        account: UserAccount,
        title: String,
        artist: String,
        coverImageData: String?,
        localAudioPath: String?,
        fileName: String,
        durationSeconds: Long
    ): Result<UploadedMusicTrack> {
        var docPath = "musicTracks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            val cleanArtist = artist.trim().ifBlank { account.fullName.ifBlank { "MasterCard Creator" } }.take(100)
            val cleanFileName = fileName.trim().ifBlank { "track.mp3" }.take(160)
            require(cleanTitle.isNotEmpty()) { "Track title is required." }
            if (coverImageData != null) {
                require(coverImageData.length <= 220_000) { "Cover image is too large." }
            }

            val ref = db.collection("musicTracks").document()
            docPath = ref.path
            val channelId = account.activeChannelId()
            val cleanDuration = durationSeconds.coerceIn(0L, 3600L)
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "channelId" to channelId,
                "title" to cleanTitle,
                "artist" to cleanArtist,
                "coverImageData" to coverImageData,
                "localAudioPath" to localAudioPath?.take(500),
                "fileName" to cleanFileName,
                "durationSeconds" to cleanDuration,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            ref.set(payload).await()
            Result.success(
                UploadedMusicTrack(
                    id = ref.id,
                    userId = uid,
                    channelId = channelId,
                    title = cleanTitle,
                    artist = cleanArtist,
                    coverImageData = coverImageData,
                    localAudioPath = localAudioPath,
                    fileName = cleanFileName,
                    durationSeconds = cleanDuration
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMusicTrack(trackId: String): Result<Unit> {
        var docPath = "musicTracks/$trackId"
        return try {
            requireUserId()
            require(trackId.isNotBlank())
            val ref = db.collection("musicTracks").document(trackId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun connectSocialAccount(
        channelId: String,
        platform: SocialPlatform,
        accountHandle: String,
        profileUrl: String
    ): Result<Unit> {
        var docPath = "channels/$channelId/connectedAccounts/${platform.name}"
        return try {
            val uid = requireUserId()
            val cleanHandle = platform.normalizeHandle(accountHandle).take(80)
            val rawUrl = profileUrl.trim().ifBlank { platform.buildProfileUrl(cleanHandle) }
            val cleanUrl = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
                rawUrl.take(300)
            } else {
                "https://$rawUrl".take(300)
            }
            require(channelId.isNotBlank()) { "Channel ID is required." }
            require(cleanHandle.isNotEmpty()) { "Enter your ${platform.displayName} handle or username." }
            require(cleanUrl.length >= 8) { "Enter a valid ${platform.displayName} URL." }

            val ref = db.collection("channels").document(channelId)
                .collection("connectedAccounts").document(platform.name)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "channelId" to channelId,
                        "platform" to platform.name,
                        "accountHandle" to cleanHandle,
                        "profileUrl" to cleanUrl,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "accountHandle" to cleanHandle,
                        "profileUrl" to cleanUrl,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun disconnectSocialAccount(
        channelId: String,
        platform: SocialPlatform
    ): Result<Unit> {
        var docPath = "channels/$channelId/connectedAccounts/${platform.name}"
        return try {
            requireUserId()
            val ref = db.collection("channels").document(channelId)
                .collection("connectedAccounts").document(platform.name)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeSearchHistory(userId: String): Flow<List<SearchHistoryItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/searchHistory"
        emitAll(
            db.collection("users").document(uid).collection("searchHistory")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SearchHistoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    private fun deterministicSearchHistoryId(query: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(query.trim().lowercase().toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }.take(32)
        return "q_$hex"
    }

    suspend fun saveSearchHistory(
        query: String,
        mode: SearchMode,
        matchedPostId: String? = null,
        thumbnailData: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/searchHistory"
        return try {
            val uid = requireUserId()
            val cleanQuery = query.trim().take(140)
            require(cleanQuery.isNotEmpty()) { "Search query cannot be empty." }
            val historyId = deterministicSearchHistoryId(cleanQuery)
            val ref = db.collection("users").document(uid)
                .collection("searchHistory").document(historyId)
            docPath = ref.path

            val cleanPostId = matchedPostId?.takeIf { it.isNotBlank() && it.length <= 128 }
            val cleanThumb = thumbnailData?.takeIf { it.isNotBlank() && it.length <= 220_000 }
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "query" to cleanQuery,
                    "searchMode" to mode.name,
                    "matchedPostId" to cleanPostId,
                    "thumbnailData" to cleanThumb,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val update = mutableMapOf<String, Any?>(
                    "query" to cleanQuery,
                    "searchMode" to mode.name,
                    "matchedPostId" to cleanPostId,
                    "thumbnailData" to cleanThumb,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.update(update).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSearchHistoryItem(historyId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/searchHistory/$historyId"
        return try {
            val uid = requireUserId()
            require(historyId.isNotBlank())
            val ref = db.collection("users").document(uid)
                .collection("searchHistory").document(historyId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCreatorAccounts(accountIds: List<String>): Result<Int> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/accounts"
        return try {
            val uid = requireUserId()
            val cleanIds = accountIds.filter { it.isNotBlank() }.distinct()
            if (cleanIds.isEmpty()) return Result.success(0)

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val activeId = userSnap.getString("activeAccountId").orEmpty()
            val existingAccounts = userRef.collection("accounts").get().await()
                .toObjects(CreatorAccount::class.java)

            val deleteRefs = mutableListOf<com.google.firebase.firestore.DocumentReference>()
            cleanIds.forEach { accId ->
                deleteRefs += userRef.collection("accounts").document(accId)
                val channelId = "${uid}_$accId"
                val channelRef = db.collection("channels").document(channelId)
                val connSnap = channelRef.collection("connectedAccounts")
                    .whereEqualTo("userId", uid).get().await()
                connSnap.documents.forEach { deleteRefs += it.reference }
                val chCommentSnap = channelRef.collection("comments")
                    .whereEqualTo("userId", uid).get().await()
                chCommentSnap.documents.forEach { deleteRefs += it.reference }
                val channelSnap = channelRef.get().await()
                if (channelSnap.exists()) {
                    deleteRefs += channelRef
                }
            }

            deleteRefs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }

            if (userSnap.exists() && activeId in cleanIds) {
                val remaining = existingAccounts.filter { it.id !in cleanIds }
                if (remaining.isNotEmpty()) {
                    val nextAcc = remaining.first()
                    val updateMap = mutableMapOf<String, Any>(
                        "activeAccountId" to nextAcc.id,
                        "fullName" to nextAcc.fullName.ifBlank { "MasterCard Creator" },
                        "email" to nextAcc.email.ifBlank { "creator@mastercard.app" },
                        "handle" to nextAcc.handle.ifBlank { "@mastercard" },
                        "avatarPreset" to nextAcc.avatarPreset,
                        "verified" to nextAcc.verified,
                        "profileCompleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (!nextAcc.customPhotoData.isNullOrBlank()) {
                        updateMap["customPhotoData"] = nextAcc.customPhotoData
                    } else if (userSnap.contains("customPhotoData")) {
                        updateMap["customPhotoData"] = FieldValue.delete()
                    }
                    if (!nextAcc.coverImageData.isNullOrBlank()) {
                        updateMap["coverImageData"] = nextAcc.coverImageData
                    } else if (userSnap.contains("coverImageData")) {
                        updateMap["coverImageData"] = FieldValue.delete()
                    }
                    docPath = userRef.path
                    userRef.update(updateMap).await()
                } else {
                    docPath = userRef.path
                    userRef.update(
                        mapOf(
                            "activeAccountId" to "primary",
                            "profileCompleted" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(cleanIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMasterCardAppData(context: Context): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val refsToDelete = mutableListOf<com.google.firebase.firestore.DocumentReference>()

            // 1. User's posts and comments on them
            val postsSnap = db.collection("posts").whereEqualTo("userId", uid).get().await()
            postsSnap.documents.forEach { postDoc ->
                val postComments = postDoc.reference.collection("comments")
                    .whereEqualTo("userId", uid).get().await()
                postComments.documents.forEach { refsToDelete += it.reference }
                refsToDelete += postDoc.reference
            }

            // 2. Uploaded MP3 music tracks
            val tracksSnap = db.collection("musicTracks").whereEqualTo("userId", uid).get().await()
            tracksSnap.documents.forEach { refsToDelete += it.reference }

            // 3. Channels, connected accounts, and channel comments
            val channelsSnap = db.collection("channels").whereEqualTo("userId", uid).get().await()
            channelsSnap.documents.forEach { chDoc ->
                val connected = chDoc.reference.collection("connectedAccounts")
                    .whereEqualTo("userId", uid).get().await()
                connected.documents.forEach { refsToDelete += it.reference }
                val chComments = chDoc.reference.collection("comments")
                    .whereEqualTo("userId", uid).get().await()
                chComments.documents.forEach { refsToDelete += it.reference }
                refsToDelete += chDoc.reference
            }

            // 4. Private /users/{uid} subcollections
            val userRef = db.collection("users").document(uid)
            listOf(
                "accounts",
                "likedPosts",
                "subscriptions",
                "notifications",
                "searchHistory",
                "devices",
                "scheduledUploads"
            ).forEach { sub ->
                val subSnap = userRef.collection(sub).get().await()
                subSnap.documents.forEach { refsToDelete += it.reference }
            }
            val threadsSnap = userRef.collection("threads").get().await()
            threadsSnap.documents.forEach { threadDoc ->
                val msgsSnap = threadDoc.reference.collection("messages").get().await()
                msgsSnap.documents.forEach { refsToDelete += it.reference }
                refsToDelete += threadDoc.reference
            }

            val userSnap = userRef.get().await()
            if (userSnap.exists()) {
                refsToDelete += userRef
            }

            refsToDelete.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref ->
                    docPath = ref.path
                    batch.delete(ref)
                }
                batch.commit().await()
            }

            // 5. Clear local app media caches
            runCatching {
                File(context.filesDir, "uploads").deleteRecursively()
                File(context.filesDir, "camera_captures").deleteRecursively()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeDevices(userId: String): Flow<List<DeviceSession>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/devices"
        emitAll(
            db.collection("users").document(uid).collection("devices")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DeviceSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun registerOrRefreshDevice(
        deviceId: String,
        deviceName: String,
        deviceModel: String,
        platformVersion: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$deviceId"
        return try {
            val uid = requireUserId()
            require(deviceId.isNotBlank() && deviceId.length <= 128)
            val cleanName = deviceName.trim().ifBlank { "Android Device" }.take(80)
            val cleanModel = deviceModel.trim().ifBlank { "Android" }.take(80)
            val cleanVersion = platformVersion.trim().ifBlank { "Android" }.take(40)
            val ref = db.collection("users").document(uid).collection("devices").document(deviceId)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "deviceName" to cleanName,
                        "deviceModel" to cleanModel,
                        "platformVersion" to cleanVersion,
                        "status" to DeviceStatus.ACTIVE.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "deviceName" to cleanName,
                        "deviceModel" to cleanModel,
                        "platformVersion" to cleanVersion,
                        "status" to DeviceStatus.ACTIVE.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logOutDevice(deviceId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$deviceId"
        return try {
            val uid = requireUserId()
            require(deviceId.isNotBlank() && deviceId.length <= 128)
            val ref = db.collection("users").document(uid).collection("devices").document(deviceId)
            docPath = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "status" to DeviceStatus.LOGGED_OUT.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeScheduledUploads(userId: String): Flow<List<ScheduledUpload>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/scheduledUploads"
        emitAll(
            db.collection("users").document(uid).collection("scheduledUploads")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ScheduledUpload::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<ScheduledUpload> {
                            when (it.resolvedStatus()) {
                                ScheduledUploadStatus.SCHEDULED -> 0
                                ScheduledUploadStatus.PUBLISHED -> 1
                                ScheduledUploadStatus.CANCELLED -> 2
                            }
                        }.thenBy { it.scheduledAtMillis }
                    )
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createScheduledUpload(
        mediaType: MediaType,
        title: String,
        caption: String,
        scheduledAtMillis: Long,
        musicTrack: MusicTrack? = null,
        thumbnailData: String? = null,
        localMediaPath: String? = null,
        durationSeconds: Long = 0L
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scheduledUploads"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            val cleanCaption = caption.trim().take(400)
            require(cleanTitle.isNotEmpty()) { "Title is required to schedule an upload." }
            require(scheduledAtMillis > 0L) { "Select a valid schedule date and time." }
            if (thumbnailData != null) {
                require(thumbnailData.length <= 220_000) { "Thumbnail is too large." }
            }

            val ref = db.collection("users").document(uid).collection("scheduledUploads").document()
            docPath = ref.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "mediaType" to mediaType.name,
                "title" to cleanTitle,
                "caption" to cleanCaption,
                "scheduledAtMillis" to scheduledAtMillis,
                "status" to ScheduledUploadStatus.SCHEDULED.name,
                "musicId" to musicTrack?.id?.take(80),
                "musicTitle" to musicTrack?.title?.take(120),
                "musicArtist" to musicTrack?.artist?.take(120),
                "thumbnailData" to thumbnailData,
                "localMediaPath" to localMediaPath?.take(500),
                "durationSeconds" to durationSeconds.coerceIn(0L, 3600L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateScheduledUpload(
        scheduleId: String,
        title: String? = null,
        caption: String? = null,
        scheduledAtMillis: Long? = null,
        status: ScheduledUploadStatus? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scheduledUploads/$scheduleId"
        return try {
            val uid = requireUserId()
            require(scheduleId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("scheduledUploads").document(scheduleId)
            docPath = ref.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            title?.let {
                val clean = it.trim().take(100)
                require(clean.isNotEmpty()) { "Title cannot be empty." }
                updates["title"] = clean
            }
            caption?.let { updates["caption"] = it.trim().take(400) }
            scheduledAtMillis?.let {
                require(it > 0L) { "Select a valid schedule time." }
                updates["scheduledAtMillis"] = it
            }
            status?.let { updates["status"] = it.name }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteScheduledUpload(scheduleId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scheduledUploads/$scheduleId"
        return try {
            val uid = requireUserId()
            require(scheduleId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("scheduledUploads").document(scheduleId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        private const val DEVICE_PREFS = "mastercard_device_prefs"
        private const val KEY_STABLE_DEVICE_ID = "stable_device_id"

        fun getOrCreateStableDeviceId(context: Context): String {
            val prefs = context.applicationContext.getSharedPreferences(DEVICE_PREFS, Context.MODE_PRIVATE)
            val existing = prefs.getString(KEY_STABLE_DEVICE_ID, null)
            if (!existing.isNullOrBlank()) return existing
            val generated = "dev_${UUID.randomUUID().toString().replace("-", "").take(24)}"
            prefs.edit().putString(KEY_STABLE_DEVICE_ID, generated).apply()
            return generated
        }

        fun currentDeviceInfo(): Triple<String, String, String> {
            val manufacturer = Build.MANUFACTURER.orEmpty().trim()
            val model = Build.MODEL.orEmpty().trim().ifBlank { "Android Device" }
            val displayName = if (manufacturer.isNotBlank() && !model.startsWith(manufacturer, ignoreCase = true)) {
                "${manufacturer.replaceFirstChar { it.uppercase() }} $model"
            } else {
                model
            }
            val version = "Android ${Build.VERSION.RELEASE ?: "14"}"
            return Triple(displayName.take(80), model.take(80), version.take(40))
        }
    }
}
