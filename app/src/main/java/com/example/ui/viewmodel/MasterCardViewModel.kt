package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.MusicTrackPlayer
import com.example.audio.NotificationSoundPlayer
import com.example.data.model.AppNotification
import com.example.data.model.AvatarPreset
import com.example.data.model.ChannelProfile
import com.example.data.model.ChatMessage
import com.example.data.model.CommentItem
import com.example.data.model.ConnectedSocialAccount
import com.example.data.model.CreatorAccount
import com.example.data.model.DeviceSession
import com.example.data.model.DraftCarouselItem
import com.example.data.model.MediaPost
import com.example.data.model.MediaType
import com.example.data.model.MessageThread
import com.example.data.model.MusicCatalog
import com.example.data.model.MusicTrack
import com.example.data.model.NotifType
import com.example.data.model.NotificationSoundOption
import com.example.data.model.ScheduledUpload
import com.example.data.model.ScheduledUploadStatus
import com.example.data.model.SearchHistoryItem
import com.example.data.model.SearchMode
import com.example.data.model.SocialPlatform
import com.example.data.model.UiState
import com.example.data.model.UploadedMusicTrack
import com.example.data.model.UserAccount
import com.example.data.repository.MasterCardRepository
import com.example.notifications.AppNotificationHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MasterCardViewModel(
    private val repository: MasterCardRepository,
    val currentUserId: String,
    val initialEmail: String,
    val initialDisplayName: String
) : ViewModel() {

    private val _retryTrigger = MutableStateFlow(0)

    fun retryAll() {
        _retryTrigger.value += 1
    }

    private fun <T> Flow<T>.toUiStateFlow(tagLabel: String): StateFlow<UiState<T>> =
        _retryTrigger.flatMapLatest {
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

    val uploadedMusicState: StateFlow<UiState<List<UploadedMusicTrack>>> =
        repository.observeMusicTracks(currentUserId)
            .map { list ->
                MusicTrackPlayer.registerCustomTracks(list.map { it.toMusicTrack() })
                list
            }
            .toUiStateFlow("music")

    val likedPostIdsState: StateFlow<UiState<Set<String>>> =
        repository.observeLikedPostIds(currentUserId).toUiStateFlow("likes")

    val subscribedChannelIdsState: StateFlow<UiState<Set<String>>> =
        repository.observeSubscribedChannelIds(currentUserId).toUiStateFlow("subscriptions")

    val threadsState: StateFlow<UiState<List<MessageThread>>> =
        repository.observeThreads(currentUserId).toUiStateFlow("messages")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId).toUiStateFlow("notifications")

    val searchHistoryState: StateFlow<UiState<List<SearchHistoryItem>>> =
        repository.observeSearchHistory(currentUserId).toUiStateFlow("search history")

    val devicesState: StateFlow<UiState<List<DeviceSession>>> =
        repository.observeDevices(currentUserId).toUiStateFlow("devices")

    val scheduledUploadsState: StateFlow<UiState<List<ScheduledUpload>>> =
        repository.observeScheduledUploads(currentUserId).toUiStateFlow("scheduled uploads")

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

    fun observeConnectedAccounts(channelId: String): Flow<UiState<List<ConnectedSocialAccount>>> =
        repository.observeConnectedAccounts(channelId)
            .map<List<ConnectedSocialAccount>, UiState<List<ConnectedSocialAccount>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load connected accounts"))
            }

    fun saveAccountProfile(
        accountId: String = "primary",
        fullName: String,
        email: String,
        handle: String,
        bio: String,
        avatarPreset: AvatarPreset,
        customPhotoData: String?,
        coverImageData: String? = null,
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
                    coverImageData = coverImageData,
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
                    coverImageData = coverImageData,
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
        slideMediaTypes: List<String> = emptyList(),
        slideLocalPaths: List<String> = emptyList(),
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
                musicTrack = musicTrack,
                slideMediaTypes = slideMediaTypes,
                slideLocalPaths = slideLocalPaths
            )
            if (result.isSuccess) {
                val postId = result.getOrNull()
                val sound = account.resolvedSound()
                val isCarousel = slideLocalPaths.size > 1
                val notifTitle = if (isCarousel) "Carousel (${slideLocalPaths.size} items) Published"
                else "${mediaType.displayName} Published"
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
                _feedbackMessage.value = if (isCarousel) "Carousel (${slideLocalPaths.size} items) uploaded!"
                else "${mediaType.displayName} uploaded!"
                onComplete()
            } else {
                _feedbackMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Upload failed"
            }
            _isSaving.value = false
        }
    }

    fun publishMultiplePosts(
        context: Context,
        account: UserAccount,
        items: List<DraftCarouselItem>,
        title: String,
        caption: String,
        musicTrack: MusicTrack? = null,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.publishMultiplePosts(
                account = account,
                items = items,
                title = title,
                caption = caption,
                musicTrack = musicTrack
            )
            if (result.isSuccess) {
                val count = result.getOrDefault(emptyList()).size
                val sound = account.resolvedSound()
                val notifTitle = "$count Posts Published"
                val notifBody = "Uploaded $count items under \"${title.trim()}\" to ${account.fullName}'s channel."
                repository.createNotification(
                    title = notifTitle,
                    body = notifBody,
                    notifType = NotifType.UPLOAD,
                    soundName = sound.label,
                    channelId = account.activeChannelId(),
                    postId = result.getOrNull()?.firstOrNull()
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
                _feedbackMessage.value = "Published $count posts!"
                onComplete()
            } else {
                _feedbackMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Multiple post upload failed"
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

    fun deletePosts(postIds: List<String>, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.deletePosts(postIds)
            if (res.isSuccess) {
                val count = res.getOrDefault(0)
                _feedbackMessage.value = if (count == 1) "Deleted 1 post" else "Deleted $count posts"
                onComplete()
            } else {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete selected posts"
            }
            _isSaving.value = false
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

    fun uploadMusicMp3(
        context: Context,
        account: UserAccount,
        title: String,
        artist: String,
        caption: String,
        coverImageData: String?,
        localAudioPath: String?,
        fileName: String,
        durationSeconds: Long,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val trackRes = repository.uploadMusicTrack(
                account = account,
                title = title,
                artist = artist,
                coverImageData = coverImageData,
                localAudioPath = localAudioPath,
                fileName = fileName,
                durationSeconds = durationSeconds
            )
            if (trackRes.isSuccess) {
                val track = trackRes.getOrThrow().toMusicTrack()
                MusicTrackPlayer.registerCustomTracks(listOf(track))
                val postRes = repository.publishPost(
                    account = account,
                    mediaType = MediaType.MUSIC,
                    title = title,
                    caption = caption.ifBlank { "${track.displayLabel} • MP3" },
                    thumbnailData = coverImageData,
                    localMediaPath = localAudioPath,
                    durationSeconds = durationSeconds,
                    musicTrack = track
                )
                if (postRes.isSuccess) {
                    val sound = account.resolvedSound()
                    val notifTitle = "Music MP3 Uploaded"
                    val notifBody = "\"${track.displayLabel}\" is live on ${account.channelRoutePath()}."
                    repository.createNotification(
                        title = notifTitle,
                        body = notifBody,
                        notifType = NotifType.UPLOAD,
                        soundName = sound.label,
                        channelId = account.activeChannelId(),
                        postId = postRes.getOrNull()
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
                    _feedbackMessage.value = "Music MP3 published with cover!"
                    onComplete()
                } else {
                    _feedbackMessage.value = postRes.exceptionOrNull()?.localizedMessage ?: "Failed to publish music post"
                }
            } else {
                _feedbackMessage.value = trackRes.exceptionOrNull()?.localizedMessage ?: "Failed to upload MP3"
            }
            _isSaving.value = false
        }
    }

    fun connectSocialAccount(
        account: UserAccount,
        platform: SocialPlatform,
        accountHandle: String,
        profileUrl: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val channelId = account.activeChannelId()
            val res = repository.connectSocialAccount(
                channelId = channelId,
                platform = platform,
                accountHandle = accountHandle,
                profileUrl = profileUrl
            )
            if (res.isSuccess) {
                repository.createNotification(
                    title = "${platform.displayName} Connected",
                    body = "Linked ${platform.normalizeHandle(accountHandle)} to ${account.channelRoutePath()}",
                    notifType = NotifType.ACCOUNT,
                    soundName = account.resolvedSound().label,
                    channelId = channelId
                )
                _feedbackMessage.value = "${platform.displayName} account connected"
            } else {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Could not connect ${platform.displayName}"
            }
            _isSaving.value = false
        }
    }

    fun disconnectSocialAccount(channelId: String, platform: SocialPlatform) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.disconnectSocialAccount(channelId, platform)
            _feedbackMessage.value = if (res.isSuccess) {
                "${platform.displayName} disconnected"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Could not disconnect ${platform.displayName}"
            }
            _isSaving.value = false
        }
    }

    fun saveSearchHistory(
        query: String,
        mode: SearchMode,
        matchedPostId: String? = null,
        thumbnailData: String? = null
    ) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.saveSearchHistory(
                query = trimmed,
                mode = mode,
                matchedPostId = matchedPostId,
                thumbnailData = thumbnailData
            )
        }
    }

    fun deleteSearchHistoryItem(historyId: String) {
        viewModelScope.launch {
            repository.deleteSearchHistoryItem(historyId)
        }
    }

    fun deleteCreatorAccounts(accountIds: List<String>, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.deleteCreatorAccounts(accountIds)
            if (res.isSuccess) {
                val count = res.getOrDefault(0)
                _feedbackMessage.value = if (count == 1) "Deleted 1 account" else "Deleted $count accounts"
                onComplete()
            } else {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete selected accounts"
            }
            _isSaving.value = false
        }
    }

    fun deleteMasterCardApp(context: Context, onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            MusicTrackPlayer.stop()
            NotificationSoundPlayer.stop()
            val res = repository.deleteMasterCardAppData(context)
            _isSaving.value = false
            if (res.isSuccess) {
                onDeleted()
            } else {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete MasterCard App data"
            }
        }
    }

    fun registerCurrentDevice(context: Context) {
        val deviceId = MasterCardRepository.getOrCreateStableDeviceId(context)
        val (name, model, version) = MasterCardRepository.currentDeviceInfo()
        viewModelScope.launch {
            repository.registerOrRefreshDevice(
                deviceId = deviceId,
                deviceName = name,
                deviceModel = model,
                platformVersion = version
            )
        }
    }

    fun logOutDevice(
        deviceId: String,
        isCurrentDevice: Boolean,
        onCurrentDeviceLoggedOut: () -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.logOutDevice(deviceId)
            _isSaving.value = false
            if (isCurrentDevice) {
                onCurrentDeviceLoggedOut()
            } else if (res.isSuccess) {
                _feedbackMessage.value = "Device logged out"
            } else {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Could not log out device"
            }
        }
    }

    fun scheduleUpload(
        mediaType: MediaType,
        title: String,
        caption: String,
        scheduledAtMillis: Long,
        musicTrack: MusicTrack? = null,
        thumbnailData: String? = null,
        localMediaPath: String? = null,
        durationSeconds: Long = 0L,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.createScheduledUpload(
                mediaType = mediaType,
                title = title,
                caption = caption,
                scheduledAtMillis = scheduledAtMillis,
                musicTrack = musicTrack,
                thumbnailData = thumbnailData,
                localMediaPath = localMediaPath,
                durationSeconds = durationSeconds
            )
            if (res.isSuccess) {
                repository.createNotification(
                    title = "Upload Scheduled",
                    body = "\"${title.trim().take(60)}\" queued in Upload Schedule.",
                    notifType = NotifType.UPLOAD,
                    soundName = NotificationSoundOption.CAROL_OF_THE_BELLS.label
                )
                _feedbackMessage.value = "Upload scheduled!"
                onComplete()
            } else {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Could not schedule upload"
            }
            _isSaving.value = false
        }
    }

    fun rescheduleUpload(scheduleId: String, newScheduledAtMillis: Long) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.updateScheduledUpload(
                scheduleId = scheduleId,
                scheduledAtMillis = newScheduledAtMillis,
                status = ScheduledUploadStatus.SCHEDULED
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "Upload rescheduled"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Could not reschedule upload"
            }
            _isSaving.value = false
        }
    }

    fun updateScheduledUploadStatus(scheduleId: String, status: ScheduledUploadStatus) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.updateScheduledUpload(scheduleId = scheduleId, status = status)
            _feedbackMessage.value = if (res.isSuccess) {
                "Marked ${status.displayName}"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Could not update schedule"
            }
            _isSaving.value = false
        }
    }

    fun publishScheduledUploadNow(
        context: Context,
        account: UserAccount,
        item: ScheduledUpload,
        uploadedTracks: List<MusicTrack>
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val track = item.musicId?.let { MusicCatalog.findById(it, uploadedTracks) }
                ?: if (!item.musicTitle.isNullOrBlank()) {
                    MusicTrack(
                        id = item.musicId.orEmpty().ifBlank { "custom" },
                        title = item.musicTitle,
                        artist = item.musicArtist.orEmpty(),
                        displayLabel = item.formattedMusic().orEmpty(),
                        durationLabel = "Audio"
                    )
                } else null
            val postRes = repository.publishPost(
                account = account,
                mediaType = item.resolvedMediaType(),
                title = item.title,
                caption = item.caption,
                thumbnailData = item.thumbnailData,
                localMediaPath = item.localMediaPath,
                durationSeconds = item.durationSeconds,
                musicTrack = track
            )
            if (postRes.isSuccess) {
                repository.updateScheduledUpload(
                    scheduleId = item.id,
                    status = ScheduledUploadStatus.PUBLISHED
                )
                val sound = account.resolvedSound()
                val notifTitle = "Scheduled ${item.resolvedMediaType().displayName} Published"
                val notifBody = "\"${item.title}\" is now live on ${account.fullName}'s channel."
                repository.createNotification(
                    title = notifTitle,
                    body = notifBody,
                    notifType = NotifType.UPLOAD,
                    soundName = sound.label,
                    channelId = account.activeChannelId(),
                    postId = postRes.getOrNull()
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
                _feedbackMessage.value = "Published \"${item.title}\"!"
            } else {
                _feedbackMessage.value = postRes.exceptionOrNull()?.localizedMessage ?: "Failed to publish scheduled upload"
            }
            _isSaving.value = false
        }
    }

    fun deleteScheduledUpload(scheduleId: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.deleteScheduledUpload(scheduleId)
            _feedbackMessage.value = if (res.isSuccess) {
                "Scheduled upload deleted"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to delete scheduled upload"
            }
            _isSaving.value = false
        }
    }

    private companion object {
        const val TAG = "MasterCardVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
