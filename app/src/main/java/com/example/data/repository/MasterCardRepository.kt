package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.AppNotification
import com.example.data.model.AvatarPreset
import com.example.data.model.ChannelProfile
import com.example.data.model.ChatMessage
import com.example.data.model.CommentItem
import com.example.data.model.CreatorAccount
import com.example.data.model.MediaPost
import com.example.data.model.MediaType
import com.example.data.model.MessageThread
import com.example.data.model.MusicTrack
import com.example.data.model.NotifType
import com.example.data.model.NotificationSoundOption
import com.example.data.model.UserAccount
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
                val userUpdate = mutableMapOf<String, Any?>(
                    "activeAccountId" to accountId,
                    "fullName" to cleanName,
                    "email" to cleanEmail,
                    "handle" to cleanHandle,
                    "avatarPreset" to avatarPreset.name,
                    "customPhotoData" to customPhotoData,
                    "verified" to verified,
                    "profileCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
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
                    "verified" to verified,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(subAccountRef, accCreate)
            } else {
                val accUpdate = mutableMapOf<String, Any?>(
                    "fullName" to cleanName,
                    "email" to cleanEmail,
                    "handle" to cleanHandle,
                    "bio" to cleanBio,
                    "avatarPreset" to avatarPreset.name,
                    "customPhotoData" to customPhotoData,
                    "verified" to verified,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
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
                    "verified" to verified,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(channelRef, chCreate)
            } else {
                val chUpdate = mutableMapOf<String, Any?>(
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "bio" to cleanBio,
                    "avatarPreset" to avatarPreset.name,
                    "customPhotoData" to customPhotoData,
                    "verified" to verified,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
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
        musicTrack: MusicTrack? = null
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
}
