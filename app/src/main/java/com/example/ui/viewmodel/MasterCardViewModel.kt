package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.repository.MasterCardRepository
import com.example.notifications.AppNotificationHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MasterCardViewModel(
    private val repository: MasterCardRepository,
    val currentUserId: String,
    val initialEmail: String,
    val initialDisplayName: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(tagLabel: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $tagLabel", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $tagLabel"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val accountState: StateFlow<UiState<UserAccount?>> =
        repository.observeAccount(currentUserId).toUiStateFlow("account")

    val creatorAccountsState: StateFlow<UiState<List<CreatorAccount>>> =
        repository.observeCreatorAccounts(currentUserId).toUiStateFlow("creator accounts")

    val postsState: StateFlow<UiState<List<MediaPost>>> =
        repository.observePosts(currentUserId).toUiStateFlow("posts")

    val channelsState: StateFlow<UiState<List<ChannelProfile>>> =
        repository.observeChannels(currentUserId).toUiStateFlow("channels")

    val likedPostIdsState: StateFlow<UiState<Set<String>>> =
        repository.observeLikedPostIds(currentUserId).toUiStateFlow("likes")

    val subscribedChannelIdsState: StateFlow<UiState<Set<String>>> =
        repository.observeSubscribedChannelIds(currentUserId).toUiStateFlow("subscriptions")

    val threadsState: StateFlow<UiState<List<MessageThread>>> =
        repository.observeThreads(currentUserId).toUiStateFlow("messages")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId).toUiStateFlow("notifications")

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun observePostComments(postId: String): Flow<UiState<List<CommentItem>>> =
        repository.observePostComments(postId)
            .map<List<CommentItem>, UiState<List<CommentItem>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load comments"))
            }

    fun observeChannelComments(channelId: String): Flow<UiState<List<CommentItem>>> =
        repository.observeChannelComments(channelId)
            .map<List<CommentItem>, UiState<List<CommentItem>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load channel comments"))
            }

    fun observeThreadMessages(threadId: String): Flow<UiState<List<ChatMessage>>> =
        repository.observeThreadMessages(currentUserId, threadId)
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load messages"))
            }

    fun saveAccountProfile(
        accountId: String = "primary",
        fullName: String,
        email: String,
        handle: String,
        bio: String,
        avatarPreset: AvatarPreset,
        customPhotoData: String?,
        verified: Boolean,
        isNewAccount: Boolean = false,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (isNewAccount) {
                repository.addAndSwitchAccount(
                    fullName = fullName,
                    email = email,
                    handle = handle,
                    bio = bio,
                    avatarPreset = avatarPreset,
                    customPhotoData = customPhotoData,
                    verified = verified
                ).map { Unit }
            } else {
                repository.savePrimaryOrActiveProfile(
                    accountId = accountId,
                    fullName = fullName,
                    email = email,
                    handle = handle,
                    bio = bio,
                    avatarPreset = avatarPreset,
                    customPhotoData = customPhotoData,
                    verified = verified
                )
            }

            if (result.isSuccess) {
                if (isNewAccount) {
                    repository.createNotification(
                        title = "New Account Added",
                        body = "Switched to $fullName ($handle)",
                        notifType = NotifType.ACCOUNT,
                        soundName = NotificationSoundOption.CAROL_OF_THE_BELLS.label
                    )
                }
                _feedbackMessage.value = if (isNewAccount) "Account added & activated" else "Profile saved"
                onComplete()
            } else {
                _feedbackMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to save profile"
            }
            _isSaving.value = false
        }
    }

    fun switchAccount(account: CreatorAccount, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.switchActiveAccount(account)
            _feedbackMessage.value = if (result.isSuccess) {
                onComplete()
                "Switched to ${account.fullName}"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to switch account"
            }
            _isSaving.value = false
        }
    }

    fun updateNotificationSettings(
        pushEnabled: Boolean,
        sound: NotificationSoundOption,
        autoplayShorts: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.updateNotificationSettings(pushEnabled, sound, autoplayShorts)
            if (res.isFailure) {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Could not save settings"
            }
        }
    }

    fun sendTestNotification(context: Context, account: UserAccount?) {
        viewModelScope.launch {
            val sound = account?.resolvedSound() ?: NotificationSoundOption.CAROL_OF_THE_BELLS
            val title = "MasterCard Push Alert"
            val body = "Playing ${sound.label} for your channel notifications."
            repository.createNotification(
                title = title,
                body = body,
                notifType = NotifType.SYSTEM,
                soundName = sound.label,
                channelId = account?.activeChannelId()
            )
            if (account?.pushNotificationsEnabled != false) {
                AppNotificationHelper.showPushNotification(
                    context = context,
                    title = title,
                    body = body,
                    soundOption = sound,
                    scope = viewModelScope
                )
            }
            _feedbackMessage.value = "Notification sent (${sound.label})"
        }
    }

    fun publishMediaPost(
        context: Context,
        account: UserAccount,
        mediaType: MediaType,
        title: String,
        caption: String,
        thumbnailData: String?,
        localMediaPath: String?,
        durationSeconds: Long,
        musicTrack: MusicTrack? = null,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.publishPost(
                account = account,
                mediaType = mediaType,
                title = title,
                caption = caption,
                thumbnailData = thumbnailData,
                localMediaPath = localMediaPath,
                durationSeconds = durationSeconds,
                musicTrack = musicTrack
            )
            if (result.isSuccess) {
                val postId = result.getOrNull()
                val sound = account.resolvedSound()
                val notifTitle = "${mediaType.displayName} Published"
                val musicNote = musicTrack?.let { " with ${it.displayLabel}" }.orEmpty()
                val notifBody = "\"${title.trim()}\"$musicNote is now live on ${account.fullName}'s channel."
                repository.createNotification(
                    title = notifTitle,
                    body = notifBody,
                    notifType = NotifType.UPLOAD,
                    soundName = sound.label,
                    channelId = account.activeChannelId(),
                    postId = postId
                )
                if (account.pushNotificationsEnabled) {
                    AppNotificationHelper.showPushNotification(
                        context = context,
                        title = notifTitle,
                        body = notifBody,
                        soundOption = sound,
                        scope = viewModelScope
                    )
                }
                _feedbackMessage.value = "${mediaType.displayName} uploaded!"
                onComplete()
            } else {
                _feedbackMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Upload failed"
            }
            _isSaving.value = false
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            val res = repository.deletePost(postId)
            _feedbackMessage.value = if (res.isSuccess) "Post deleted"
            else res.exceptionOrNull()?.localizedMessage ?: "Failed to delete post"
        }
    }

    fun toggleLikePost(postId: String, currentlyLiked: Boolean) {
        viewModelScope.launch {
            repository.toggleLikePost(postId, currentlyLiked)
        }
    }

    fun toggleSubscribeChannel(channelId: String, channelName: String, currentlySubscribed: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleSubscribeChannel(channelId, channelName, currentlySubscribed)
            if (res.isSuccess) {
                _feedbackMessage.value = if (currentlySubscribed) "Unsubscribed from $channelName"
                else "Subscribed to $channelName"
            }
        }
    }

    fun addPostComment(
        context: Context,
        account: UserAccount,
        post: MediaPost,
        text: String
    ) {
        viewModelScope.launch {
            val res = repository.addPostComment(account, post.id, text)
            if (res.isSuccess) {
                val sound = account.resolvedSound()
                repository.createNotification(
                    title = "Comment Added",
                    body = "${account.fullName}: \"${text.trim().take(80)}\"",
                    notifType = NotifType.COMMENT,
                    soundName = sound.label,
                    channelId = post.channelId,
                    postId = post.id
                )
                if (account.pushNotificationsEnabled) {
                    AppNotificationHelper.showPushNotification(
                        context = context,
                        title = "New Comment on ${post.title}",
                        body = text.trim(),
                        soundOption = sound,
                        scope = viewModelScope
                    )
                }
                _feedbackMessage.value = "Comment added"
            } else {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Comment failed"
            }
        }
    }

    fun addChannelComment(
        context: Context,
        account: UserAccount,
        channel: ChannelProfile,
        text: String
    ) {
        viewModelScope.launch {
            val res = repository.addChannelComment(account, channel.id, text)
            if (res.isSuccess) {
                val sound = account.resolvedSound()
                repository.createNotification(
                    title = "Channel Comment",
                    body = "${account.fullName} commented on ${channel.displayName}",
                    notifType = NotifType.COMMENT,
                    soundName = sound.label,
                    channelId = channel.id
                )
                if (account.pushNotificationsEnabled) {
                    AppNotificationHelper.showPushNotification(
                        context = context,
                        title = "New Comment on ${channel.displayName}",
                        body = text.trim(),
                        soundOption = sound,
                        scope = viewModelScope
                    )
                }
                _feedbackMessage.value = "Channel comment posted"
            } else {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to comment"
            }
        }
    }

    fun startThread(
        account: UserAccount,
        peerName: String,
        peerHandle: String,
        peerAvatarPreset: AvatarPreset,
        peerVerified: Boolean,
        initialMessage: String,
        mediaType: MediaType? = null,
        mediaData: String? = null,
        localMediaPath: String? = null,
        musicTrack: MusicTrack? = null,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.startThreadAndSendMessage(
                account = account,
                peerName = peerName,
                peerHandle = peerHandle,
                peerAvatarPreset = peerAvatarPreset,
                peerVerified = peerVerified,
                initialMessage = initialMessage,
                mediaType = mediaType,
                mediaData = mediaData,
                localMediaPath = localMediaPath,
                musicTrack = musicTrack
            )
            if (res.isSuccess) {
                onCreated(res.getOrThrow())
            } else {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Could not start chat"
            }
            _isSaving.value = false
        }
    }

    fun sendMessage(
        account: UserAccount,
        threadId: String,
        text: String,
        mediaType: MediaType? = null,
        mediaData: String? = null,
        localMediaPath: String? = null,
        musicTrack: MusicTrack? = null
    ) {
        viewModelScope.launch {
            val res = repository.sendMessageInThread(
                account = account,
                threadId = threadId,
                text = text,
                mediaType = mediaType,
                mediaData = mediaData,
                localMediaPath = localMediaPath,
                musicTrack = musicTrack
            )
            if (res.isFailure) {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Send failed"
            }
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notifId)
        }
    }

    fun markAllNotificationsRead(notifications: List<AppNotification>) {
        viewModelScope.launch {
            notifications.filter { !it.read }.forEach {
                repository.markNotificationRead(it.id)
            }
        }
    }

    fun deleteNotification(notifId: String) {
        viewModelScope.launch {
            repository.deleteNotification(notifId)
        }
    }

    private companion object {
        const val TAG = "MasterCardVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
