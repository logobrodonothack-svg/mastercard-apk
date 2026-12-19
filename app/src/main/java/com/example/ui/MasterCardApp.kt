package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutUser
import com.example.data.model.DeviceStatus
import com.example.data.model.MediaPost
import com.example.data.model.MediaType
import com.example.data.model.UiState
import com.example.data.repository.MasterCardRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.components.MasterCardCirclesMark
import com.example.ui.components.MasterCardOfflineRetryScreen
import com.example.ui.components.OfflineConnectionBanner
import com.example.ui.components.SessionExpiredDialog
import com.example.ui.screens.AccountSetupScreen
import com.example.ui.screens.ChannelScreen
import com.example.ui.screens.ConnectedAccountsScreen
import com.example.ui.screens.CountdownsScreen
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.DevicesScreen
import com.example.ui.screens.HijriCalendarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MediaDetailWatchScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PostCommentsBottomSheet
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShortsScreen
import com.example.ui.screens.SwitchAccountScreen
import com.example.ui.screens.UploadScheduleScreen
import com.example.ui.screens.VoiceSongMode
import com.example.ui.screens.VoiceSongSearchScreen
import com.example.ui.screens.YourActivityScreen
import com.example.ui.viewmodel.MasterCardViewModel
import com.example.util.NetworkMonitor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private enum class MasterCardTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    SHORTS("Shorts", Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle, "nav_shorts"),
    CREATE("Create", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline, "nav_create"),
    MESSAGES(
        "Messages",
        Icons.AutoMirrored.Filled.Message,
        Icons.AutoMirrored.Outlined.Message,
        "nav_messages"
    ),
    LIBRARY("Library", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_library")
}

@Composable
fun AppNavigation(
    initialChannelSlug: String? = null,
    onConsumeDeepLink: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val observedOnline by remember(context) { NetworkMonitor.observeIsOnline(context) }
        .collectAsStateWithLifecycle(initialValue = NetworkMonitor.isOnline(context))
    var effectiveOnline by remember { mutableStateOf(NetworkMonitor.isOnline(context)) }
    LaunchedEffect(observedOnline) {
        effectiveOnline = observedOnline
    }
    var authRetryNonce by remember { mutableIntStateOf(0) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var checkingAutoSignIn by remember { mutableStateOf(Firebase.auth.currentUser == null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                checkingAutoSignIn = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(authRetryNonce) {
        if (Firebase.auth.currentUser == null && effectiveOnline) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    checkingAutoSignIn = false
                },
                onUnauthenticated = {
                    checkingAutoSignIn = false
                },
                scope = scope
            )
        } else if (!effectiveOnline) {
            checkingAutoSignIn = false
        }
    }

    val user = currentUser
    if (user == null) {
        if (checkingAutoSignIn) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val authSnackbarHost = remember { SnackbarHostState() }
            Box(modifier = Modifier.fillMaxSize()) {
                AuthScreen(
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
                if (!effectiveOnline) {
                    OfflineConnectionBanner(
                        onTryAgain = {
                            val nowOnline = NetworkMonitor.isOnline(context)
                            effectiveOnline = nowOnline
                            if (nowOnline) {
                                authRetryNonce++
                            } else {
                                scope.launch {
                                    authSnackbarHost.showSnackbar("No internet connection")
                                }
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .safeDrawingPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
                SnackbarHost(
                    hostState = authSnackbarHost,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .safeDrawingPadding()
                )
            }
        }
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedMasterCardShell(
                currentUserId = uid,
                initialEmail = user.email.orEmpty(),
                initialDisplayName = user.displayName.orEmpty(),
                initialChannelSlug = initialChannelSlug,
                observedOnline = effectiveOnline,
                onRefreshConnectivity = {
                    val nowOnline = NetworkMonitor.isOnline(context)
                    effectiveOnline = nowOnline
                    nowOnline
                },
                onConsumeDeepLink = onConsumeDeepLink,
                onSignOut = {
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedMasterCardShell(
    currentUserId: String,
    initialEmail: String,
    initialDisplayName: String,
    initialChannelSlug: String?,
    observedOnline: Boolean,
    onRefreshConnectivity: () -> Boolean,
    onConsumeDeepLink: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewModel: MasterCardViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MasterCardViewModel(
                    repository = MasterCardRepository(db),
                    currentUserId = currentUserId,
                    initialEmail = initialEmail,
                    initialDisplayName = initialDisplayName
                )
            }
        }
    )

    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val creatorAccountsState by viewModel.creatorAccountsState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val channelsState by viewModel.channelsState.collectAsStateWithLifecycle()
    val uploadedMusicState by viewModel.uploadedMusicState.collectAsStateWithLifecycle()
    val likedPostIdsState by viewModel.likedPostIdsState.collectAsStateWithLifecycle()
    val subscribedChannelIdsState by viewModel.subscribedChannelIdsState.collectAsStateWithLifecycle()
    val threadsState by viewModel.threadsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val searchHistoryState by viewModel.searchHistoryState.collectAsStateWithLifecycle()
    val devicesState by viewModel.devicesState.collectAsStateWithLifecycle()
    val scheduledUploadsState by viewModel.scheduledUploadsState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val currentDeviceId = remember(context) { MasterCardRepository.getOrCreateStableDeviceId(context) }
    var registeredThisSession by remember(currentUserId) { mutableStateOf(false) }
    var sessionExpired by remember(currentUserId) { mutableStateOf(false) }
    var tokenCheckTick by remember(currentUserId) { mutableIntStateOf(0) }

    LaunchedEffect(currentUserId, observedOnline, tokenCheckTick) {
        if (observedOnline && !registeredThisSession && !sessionExpired) {
            viewModel.registerCurrentDevice(context)
            registeredThisSession = true
        }
    }

    // Monitor current device session revocation in Firestore (Devices -> Log out)
    LaunchedEffect(devicesState, currentDeviceId) {
        val devices = (devicesState as? UiState.Success)?.data ?: return@LaunchedEffect
        val thisDevice = devices.firstOrNull { it.id == currentDeviceId }
        if (thisDevice != null && thisDevice.resolvedStatus() == DeviceStatus.LOGGED_OUT) {
            sessionExpired = true
        }
    }

    // Monitor Firebase Auth token validity without flagging transient offline errors
    DisposableEffect(currentUserId) {
        val idTokenListener = FirebaseAuth.IdTokenListener { auth ->
            val u = auth.currentUser
            if (u == null) {
                sessionExpired = true
            } else {
                u.getIdToken(false).addOnCompleteListener { task ->
                    if (!task.isSuccessful) {
                        val ex = task.exception
                        val isAuthExpiry = ex is FirebaseAuthInvalidUserException ||
                            (ex is FirebaseAuthException && ex.errorCode in setOf(
                                "ERROR_USER_TOKEN_EXPIRED",
                                "ERROR_INVALID_USER_TOKEN",
                                "ERROR_USER_DISABLED",
                                "ERROR_USER_NOT_FOUND"
                            ))
                        if (isAuthExpiry) {
                            sessionExpired = true
                        }
                    }
                }
            }
        }
        Firebase.auth.addIdTokenListener(idTokenListener)
        onDispose { Firebase.auth.removeIdTokenListener(idTokenListener) }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    val triggerRetry: () -> Unit = {
        val onlineNow = onRefreshConnectivity()
        if (onlineNow) {
            viewModel.retryAll()
            tokenCheckTick++
            Firebase.auth.currentUser?.getIdToken(true)?.addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    val ex = task.exception
                    val isAuthExpiry = ex is FirebaseAuthInvalidUserException ||
                        (ex is FirebaseAuthException && ex.errorCode in setOf(
                            "ERROR_USER_TOKEN_EXPIRED",
                            "ERROR_INVALID_USER_TOKEN",
                            "ERROR_USER_DISABLED",
                            "ERROR_USER_NOT_FOUND"
                        ))
                    if (isAuthExpiry) {
                        sessionExpired = true
                    }
                }
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("No internet connection")
            }
        }
    }

    val account = (accountState as? UiState.Success)?.data
    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val channels = (channelsState as? UiState.Success)?.data.orEmpty()
    val uploadedTracks = remember(uploadedMusicState) {
        (uploadedMusicState as? UiState.Success)?.data?.map { it.toMusicTrack() }.orEmpty()
    }
    val likedIds = (likedPostIdsState as? UiState.Success)?.data.orEmpty()
    val subscribedIds = (subscribedChannelIdsState as? UiState.Success)?.data.orEmpty()
    val allNotifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadNotifCount = remember(allNotifications) { allNotifications.count { !it.read } }

    val activeChannelId = account?.activeChannelId().orEmpty()
    val activeConnectedAccountsFlow = remember(activeChannelId, viewModel) {
        if (activeChannelId.isNotBlank()) viewModel.observeConnectedAccounts(activeChannelId)
        else flowOf(UiState.Success(emptyList()))
    }
    val activeConnectedState by activeConnectedAccountsFlow.collectAsStateWithLifecycle(
        initialValue = UiState.Success(emptyList())
    )
    val connectedAccountsCount = (activeConnectedState as? UiState.Success)?.data?.size ?: 0

    var currentTab by remember { mutableStateOf(MasterCardTab.HOME) }
    var createInitialMediaType by remember { mutableStateOf(MediaType.SHORT) }
    var isEditingAccount by remember { mutableStateOf(false) }
    var isAddingNewAccount by remember { mutableStateOf(false) }
    var openChannelId by remember { mutableStateOf<String?>(null) }
    var watchPostId by remember { mutableStateOf<String?>(null) }
    var showConnectedAccounts by remember { mutableStateOf(false) }
    var showYourActivity by remember { mutableStateOf(false) }
    var showDevices by remember { mutableStateOf(false) }
    var showHijriCalendar by remember { mutableStateOf(false) }
    var hijriCalendarInitialYear by remember { mutableIntStateOf(1448) }
    var showUploadSchedule by remember { mutableStateOf(false) }
    var showCountdowns by remember { mutableStateOf(false) }
    var showSwitchAccount by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchInitialQuery by remember { mutableStateOf("") }
    var voiceSongMode by remember { mutableStateOf<VoiceSongMode?>(null) }
    var commentsPost by remember { mutableStateOf<MediaPost?>(null) }

    LaunchedEffect(initialChannelSlug, channels, account) {
        val slug = initialChannelSlug?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        val readyAccount = account ?: return@LaunchedEffect
        if (!readyAccount.profileCompleted) return@LaunchedEffect
        val matched = channels.firstOrNull {
            it.channelSlug().equals(slug, ignoreCase = true) || it.id == slug
        }
        openChannelId = matched?.id ?: readyAccount.activeChannelId()
        onConsumeDeepLink()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            accountState is UiState.Loading && !observedOnline -> {
                MasterCardOfflineRetryScreen(
                    detailMessage = "No internet connection",
                    onTryAgain = triggerRetry,
                    onSignOut = onSignOut
                )
            }
            accountState is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            accountState is UiState.Error -> {
                val errMsg = (accountState as UiState.Error).message
                MasterCardOfflineRetryScreen(
                    detailMessage = if (!observedOnline) "No internet connection" else errMsg,
                    onTryAgain = triggerRetry,
                    onSignOut = onSignOut
                )
            }
            isAddingNewAccount -> {
                AccountSetupScreen(
                    existingAccount = account,
                    initialBio = "",
                    initialCoverImageData = null,
                    defaultName = initialDisplayName,
                    defaultEmail = initialEmail,
                    isSaving = isSaving,
                    isEditingExisting = false,
                    isAddingNewAccount = true,
                    onBack = { isAddingNewAccount = false },
                    onSave = { fullName, email, handle, bio, preset, photoData, coverData, verified ->
                        viewModel.saveAccountProfile(
                            fullName = fullName,
                            email = email,
                            handle = handle,
                            bio = bio,
                            avatarPreset = preset,
                            customPhotoData = photoData,
                            coverImageData = coverData,
                            verified = verified,
                            isNewAccount = true,
                            onComplete = {
                                isAddingNewAccount = false
                                showSwitchAccount = false
                            }
                        )
                    }
                )
            }
            account == null || !account.profileCompleted || isEditingAccount -> {
                val isEditingExisting = account != null && account.profileCompleted
                val currentChannel = remember(channels, account) {
                    channels.firstOrNull { it.id == account?.activeChannelId() }
                }
                AccountSetupScreen(
                    existingAccount = account,
                    initialBio = currentChannel?.bio.orEmpty(),
                    initialCoverImageData = currentChannel?.coverImageData ?: account?.coverImageData,
                    defaultName = initialDisplayName,
                    defaultEmail = initialEmail,
                    isSaving = isSaving,
                    isEditingExisting = isEditingExisting,
                    isAddingNewAccount = false,
                    onBack = if (isEditingExisting) { { isEditingAccount = false } } else null,
                    onSave = { fullName, email, handle, bio, preset, photoData, coverData, verified ->
                        viewModel.saveAccountProfile(
                            accountId = account?.activeAccountId ?: "primary",
                            fullName = fullName,
                            email = email,
                            handle = handle,
                            bio = bio,
                            avatarPreset = preset,
                            customPhotoData = photoData,
                            coverImageData = coverData,
                            verified = verified,
                            isNewAccount = false,
                            onComplete = { isEditingAccount = false }
                        )
                    }
                )
            }
            showDevices -> {
                DevicesScreen(
                    devicesState = devicesState,
                    currentDeviceId = currentDeviceId,
                    isSaving = isSaving,
                    onBack = { showDevices = false },
                    onLogOutDevice = { target ->
                        viewModel.logOutDevice(
                            deviceId = target.id,
                            isCurrentDevice = target.id == currentDeviceId,
                            onCurrentDeviceLoggedOut = {
                                showDevices = false
                                showSettings = false
                                sessionExpired = true
                            }
                        )
                    }
                )
            }
            showHijriCalendar -> {
                HijriCalendarScreen(
                    initialYear = hijriCalendarInitialYear,
                    onBack = { showHijriCalendar = false }
                )
            }
            showUploadSchedule -> {
                UploadScheduleScreen(
                    scheduledUploadsState = scheduledUploadsState,
                    isSaving = isSaving,
                    onBack = { showUploadSchedule = false },
                    onCreateSchedule = { mediaType, title, caption, scheduledAtMillis ->
                        viewModel.scheduleUpload(
                            mediaType = mediaType,
                            title = title,
                            caption = caption,
                            scheduledAtMillis = scheduledAtMillis
                        )
                    },
                    onPublishNow = { item ->
                        viewModel.publishScheduledUploadNow(
                            context = context,
                            account = account,
                            item = item,
                            uploadedTracks = uploadedTracks
                        )
                    },
                    onReschedule = { scheduleId, newMillis ->
                        viewModel.rescheduleUpload(scheduleId, newMillis)
                    },
                    onCancel = { scheduleId ->
                        viewModel.updateScheduledUploadStatus(
                            scheduleId = scheduleId,
                            status = com.example.data.model.ScheduledUploadStatus.CANCELLED
                        )
                    },
                    onDelete = viewModel::deleteScheduledUpload
                )
            }
            showCountdowns -> {
                CountdownsScreen(
                    onBack = { showCountdowns = false }
                )
            }
            showConnectedAccounts -> {
                ConnectedAccountsScreen(
                    account = account,
                    connectedAccountsFlow = activeConnectedAccountsFlow,
                    isSaving = isSaving,
                    onBack = { showConnectedAccounts = false },
                    onConnectPlatform = { platform, accountHandle, profileUrl ->
                        viewModel.connectSocialAccount(
                            account = account,
                            platform = platform,
                            accountHandle = accountHandle,
                            profileUrl = profileUrl
                        )
                    },
                    onDisconnectPlatform = { platform ->
                        viewModel.disconnectSocialAccount(account.activeChannelId(), platform)
                    }
                )
            }
            showYourActivity -> {
                val creatorAccounts = (creatorAccountsState as? UiState.Success)?.data.orEmpty()
                YourActivityScreen(
                    allPosts = allPosts,
                    creatorAccounts = creatorAccounts,
                    activeAccountId = account.activeAccountId,
                    currentUserId = currentUserId,
                    isSaving = isSaving,
                    onBack = { showYourActivity = false },
                    onDeleteSelected = { ids, onDone ->
                        viewModel.deletePosts(ids, onComplete = onDone)
                    },
                    onDeleteAccounts = { accIds, onDone ->
                        viewModel.deleteCreatorAccounts(accIds, onComplete = onDone)
                    },
                    onDeleteMasterCardApp = {
                        viewModel.deleteMasterCardApp(context) {
                            showYourActivity = false
                            showSettings = false
                            onSignOut()
                        }
                    },
                    onOpenPost = { post ->
                        showYourActivity = false
                        showSettings = false
                        watchPostId = post.id
                    }
                )
            }
            voiceSongMode != null -> {
                VoiceSongSearchScreen(
                    initialMode = voiceSongMode ?: VoiceSongMode.VOICE,
                    uploadedTracks = uploadedTracks,
                    onClose = { voiceSongMode = null },
                    onOpenSettings = {
                        voiceSongMode = null
                        showSettings = true
                    },
                    onResultSelected = { resultQuery, mode ->
                        voiceSongMode = null
                        searchInitialQuery = resultQuery
                        showSearch = true
                        val firstPost = allPosts.firstOrNull { post ->
                            post.title.contains(resultQuery, ignoreCase = true) ||
                                post.musicTitle?.contains(resultQuery, ignoreCase = true) == true
                        }
                        viewModel.saveSearchHistory(
                            query = resultQuery,
                            mode = mode,
                            matchedPostId = firstPost?.id,
                            thumbnailData = firstPost?.thumbnailData
                        )
                    }
                )
            }
            showSearch -> {
                SearchScreen(
                    initialQuery = searchInitialQuery,
                    allPosts = allPosts,
                    channels = channels,
                    uploadedTracks = uploadedTracks,
                    searchHistoryState = searchHistoryState,
                    onBack = { showSearch = false },
                    onOpenVoiceSearch = { voiceSongMode = VoiceSongMode.VOICE },
                    onOpenSongSearch = { voiceSongMode = VoiceSongMode.SONG },
                    onSaveSearchHistory = viewModel::saveSearchHistory,
                    onDeleteSearchHistoryItem = viewModel::deleteSearchHistoryItem,
                    onOpenPost = { post ->
                        showSearch = false
                        watchPostId = post.id
                    },
                    onOpenChannel = { chId ->
                        showSearch = false
                        openChannelId = chId
                    }
                )
            }
            showSettings -> {
                SettingsScreen(
                    account = account,
                    onBack = { showSettings = false },
                    onUpdateSettings = viewModel::updateNotificationSettings,
                    onSendTestNotification = { viewModel.sendTestNotification(context, account) },
                    onEditProfile = { isEditingAccount = true },
                    onOpenConnectedAccounts = { showConnectedAccounts = true },
                    onOpenYourActivity = { showYourActivity = true },
                    onOpenDevices = { showDevices = true },
                    onOpenHijriCalendar = {
                        hijriCalendarInitialYear = 1448
                        showHijriCalendar = true
                    },
                    onOpen309AhCalendar = {
                        hijriCalendarInitialYear = 309
                        showHijriCalendar = true
                    },
                    onOpenUploadSchedule = { showUploadSchedule = true },
                    onOpenCountdowns = { showCountdowns = true },
                    onSignOut = onSignOut
                )
            }
            showSwitchAccount -> {
                SwitchAccountScreen(
                    activeUserAccount = account,
                    creatorAccountsState = creatorAccountsState,
                    onBack = { showSwitchAccount = false },
                    onSelectAccount = { target ->
                        viewModel.switchAccount(target) {
                            showSwitchAccount = false
                        }
                    },
                    onAddAccountClicked = { isAddingNewAccount = true },
                    onSignOutGoogleAccount = onSignOut
                )
            }
            showNotifications -> {
                NotificationsScreen(
                    notificationsState = notificationsState,
                    onBack = { showNotifications = false },
                    onMarkAllRead = viewModel::markAllNotificationsRead,
                    onTapNotification = { notif ->
                        viewModel.markNotificationRead(notif.id)
                        val linkedPost = notif.postId?.let { pid ->
                            allPosts.firstOrNull { it.id == pid }
                        }
                        if (linkedPost != null) {
                            commentsPost = linkedPost
                        } else if (!notif.channelId.isNullOrBlank()) {
                            showNotifications = false
                            openChannelId = notif.channelId
                        }
                    },
                    onDeleteNotification = viewModel::deleteNotification
                )
            }
            watchPostId != null -> {
                val activeWatchPost = allPosts.firstOrNull { it.id == watchPostId }
                if (activeWatchPost == null) {
                    LaunchedEffect(watchPostId) { watchPostId = null }
                } else {
                    MediaDetailWatchScreen(
                        post = activeWatchPost,
                        allPosts = allPosts,
                        channels = channels,
                        likedPostIds = likedIds,
                        subscribedChannelIds = subscribedIds,
                        uploadedTracks = uploadedTracks,
                        onSelectPost = { nextPost -> watchPostId = nextPost.id },
                        onBack = { watchPostId = null },
                        onOpenChannel = { chId ->
                            watchPostId = null
                            openChannelId = chId
                        },
                        onToggleSubscribe = { target ->
                            viewModel.toggleSubscribeChannel(
                                channelId = target.channelId,
                                channelName = target.authorName,
                                currentlySubscribed = target.channelId in subscribedIds
                            )
                        },
                        onToggleLike = { target ->
                            viewModel.toggleLikePost(target.id, target.id in likedIds)
                        },
                        onOpenComments = { target -> commentsPost = target },
                        onOpenCreate = {
                            watchPostId = null
                            openChannelId = null
                            createInitialMediaType = MediaType.VIDEO
                            currentTab = MasterCardTab.CREATE
                        }
                    )
                }
            }
            openChannelId != null -> {
                val targetChannelId = openChannelId.orEmpty()
                val channelProfile = channels.firstOrNull { it.id == targetChannelId }
                val channelPosts = remember(allPosts, targetChannelId) {
                    allPosts.filter { it.channelId == targetChannelId }
                }
                val isOwner = channelProfile?.userId == currentUserId ||
                    targetChannelId == account.activeChannelId()

                ChannelScreen(
                    channel = channelProfile,
                    channelId = targetChannelId,
                    channelPosts = channelPosts,
                    likedPostIds = likedIds,
                    uploadedTracks = uploadedTracks,
                    isSubscribed = targetChannelId in subscribedIds,
                    isOwner = isOwner,
                    commentsFlow = viewModel.observeChannelComments(targetChannelId),
                    connectedAccountsFlow = viewModel.observeConnectedAccounts(targetChannelId),
                    onBack = { openChannelId = null },
                    onEditChannel = { isEditingAccount = true },
                    onOpenConnectedAccounts = { showConnectedAccounts = true },
                    onOpenPost = { post -> watchPostId = post.id },
                    onToggleSubscribe = { ch ->
                        viewModel.toggleSubscribeChannel(
                            channelId = ch.id,
                            channelName = ch.displayName,
                            currentlySubscribed = ch.id in subscribedIds
                        )
                    },
                    onToggleLike = { post ->
                        viewModel.toggleLikePost(post.id, post.id in likedIds)
                    },
                    onOpenPostComments = { post -> commentsPost = post },
                    onAddChannelComment = { ch, text ->
                        viewModel.addChannelComment(context, account, ch, text)
                    },
                    onDeletePost = viewModel::deletePost
                )
            }
            else -> {
                if (currentTab != MasterCardTab.HOME) {
                    BackHandler { currentTab = MasterCardTab.HOME }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavigationRail = maxWidth >= 600.dp

                    Scaffold(
                        contentWindowInsets = if (useNavigationRail) {
                            WindowInsets.statusBars.union(WindowInsets.navigationBars)
                        } else {
                            WindowInsets.statusBars
                        },
                        bottomBar = {
                            if (!useNavigationRail) {
                                NavigationBar {
                                    MasterCardTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tab.label,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useNavigationRail) {
                                NavigationRail(
                                    header = {
                                        Spacer(Modifier.padding(top = 12.dp))
                                        MasterCardCirclesMark(height = 24.dp)
                                    }
                                ) {
                                    MasterCardTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tab.label,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                when (currentTab) {
                                    MasterCardTab.HOME -> HomeScreen(
                                        account = account,
                                        postsState = postsState,
                                        channels = channels,
                                        likedPostIds = likedIds,
                                        uploadedTracks = uploadedTracks,
                                        unreadNotifCount = unreadNotifCount,
                                        currentUserId = currentUserId,
                                        onOpenSearch = { q ->
                                            searchInitialQuery = q
                                            showSearch = true
                                        },
                                        onOpenNotifications = { showNotifications = true },
                                        onOpenChannel = { channelId -> openChannelId = channelId },
                                        onOpenCreate = {
                                            createInitialMediaType = MediaType.VIDEO
                                            currentTab = MasterCardTab.CREATE
                                        },
                                        onOpenPost = { post -> watchPostId = post.id },
                                        onToggleLike = { post ->
                                            viewModel.toggleLikePost(post.id, post.id in likedIds)
                                        },
                                        onOpenComments = { post -> commentsPost = post },
                                        onDeletePost = viewModel::deletePost
                                    )
                                    MasterCardTab.SHORTS -> ShortsScreen(
                                        postsState = postsState,
                                        likedPostIds = likedIds,
                                        onOpenChannel = { channelId -> openChannelId = channelId },
                                        onOpenCreateShort = {
                                            createInitialMediaType = MediaType.SHORT
                                            currentTab = MasterCardTab.CREATE
                                        },
                                        onToggleLike = { post ->
                                            viewModel.toggleLikePost(post.id, post.id in likedIds)
                                        },
                                        onOpenComments = { post -> commentsPost = post }
                                    )
                                    MasterCardTab.CREATE -> CreateScreen(
                                        account = account,
                                        channels = channels,
                                        isSaving = isSaving,
                                        initialMediaType = createInitialMediaType,
                                        uploadedTracks = uploadedTracks,
                                        onPublish = { mediaType, title, caption, thumbData, localPath, durationSec, musicTrack, slideTypes, slidePaths ->
                                            viewModel.publishMediaPost(
                                                context = context,
                                                account = account,
                                                mediaType = mediaType,
                                                title = title,
                                                caption = caption,
                                                thumbnailData = thumbData,
                                                localMediaPath = localPath,
                                                durationSeconds = durationSec,
                                                musicTrack = musicTrack,
                                                slideMediaTypes = slideTypes,
                                                slideLocalPaths = slidePaths,
                                                onComplete = { currentTab = MasterCardTab.HOME }
                                            )
                                        },
                                        onPublishMultiple = { items, title, caption, musicTrack ->
                                            viewModel.publishMultiplePosts(
                                                context = context,
                                                account = account,
                                                items = items,
                                                title = title,
                                                caption = caption,
                                                musicTrack = musicTrack,
                                                onComplete = { currentTab = MasterCardTab.HOME }
                                            )
                                        },
                                        onUploadMusicMp3 = { title, artist, caption, coverImageData, localAudioPath, fileName, durationSec ->
                                            viewModel.uploadMusicMp3(
                                                context = context,
                                                account = account,
                                                title = title,
                                                artist = artist,
                                                caption = caption,
                                                coverImageData = coverImageData,
                                                localAudioPath = localAudioPath,
                                                fileName = fileName,
                                                durationSeconds = durationSec,
                                                onComplete = { currentTab = MasterCardTab.HOME }
                                            )
                                        },
                                        onScheduleUpload = { mediaType, title, caption, scheduledAtMillis, musicTrack, thumbData, localPath, durationSec ->
                                            viewModel.scheduleUpload(
                                                mediaType = mediaType,
                                                title = title,
                                                caption = caption,
                                                scheduledAtMillis = scheduledAtMillis,
                                                musicTrack = musicTrack,
                                                thumbnailData = thumbData,
                                                localMediaPath = localPath,
                                                durationSeconds = durationSec,
                                                onComplete = { showUploadSchedule = true }
                                            )
                                        },
                                        onOpenUploadSchedule = { showUploadSchedule = true }
                                    )
                                    MasterCardTab.MESSAGES -> MessagesScreen(
                                        threadsState = threadsState,
                                        channels = channels,
                                        uploadedTracks = uploadedTracks,
                                        observeMessages = viewModel::observeThreadMessages,
                                        onStartThread = { name, handle, preset, verified, initialMsg, mediaType, mediaData, localPath, musicTrack, onCreated ->
                                            viewModel.startThread(
                                                account = account,
                                                peerName = name,
                                                peerHandle = handle,
                                                peerAvatarPreset = preset,
                                                peerVerified = verified,
                                                initialMessage = initialMsg,
                                                mediaType = mediaType,
                                                mediaData = mediaData,
                                                localMediaPath = localPath,
                                                musicTrack = musicTrack,
                                                onCreated = onCreated
                                            )
                                        },
                                        onSendMessage = { threadId, text, mediaType, mediaData, localPath, musicTrack ->
                                            viewModel.sendMessage(
                                                account = account,
                                                threadId = threadId,
                                                text = text,
                                                mediaType = mediaType,
                                                mediaData = mediaData,
                                                localMediaPath = localPath,
                                                musicTrack = musicTrack
                                            )
                                        }
                                    )
                                    MasterCardTab.LIBRARY -> LibraryScreen(
                                        account = account,
                                        postsState = postsState,
                                        likedPostIds = likedIds,
                                        uploadedTracks = uploadedTracks,
                                        connectedAccountsCount = connectedAccountsCount,
                                        unreadNotifCount = unreadNotifCount,
                                        currentUserId = currentUserId,
                                        onOpenChannel = { channelId -> openChannelId = channelId },
                                        onOpenPost = { post -> watchPostId = post.id },
                                        onOpenConnectedAccounts = { showConnectedAccounts = true },
                                        onOpenSwitchAccount = { showSwitchAccount = true },
                                        onOpenSettings = { showSettings = true },
                                        onOpenNotifications = { showNotifications = true },
                                        onToggleLike = { post ->
                                            viewModel.toggleLikePost(post.id, post.id in likedIds)
                                        },
                                        onOpenComments = { post -> commentsPost = post },
                                        onDeletePost = viewModel::deletePost
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!observedOnline && accountState !is UiState.Loading && accountState !is UiState.Error) {
            OfflineConnectionBanner(
                onTryAgain = triggerRetry,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 68.dp)
        )
    }

    if (sessionExpired) {
        SessionExpiredDialog(
            onConfirmOk = {
                sessionExpired = false
                onSignOut()
            }
        )
    }

    val activeCommentsPost = commentsPost
    if (activeCommentsPost != null && account != null) {
        PostCommentsBottomSheet(
            post = activeCommentsPost,
            commentsFlow = viewModel.observePostComments(activeCommentsPost.id),
            onDismiss = { commentsPost = null },
            onAddComment = { text ->
                viewModel.addPostComment(context, account, activeCommentsPost, text)
            }
        )
    }
}
