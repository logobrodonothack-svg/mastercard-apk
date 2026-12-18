package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ConnectedSocialAccount
import com.example.data.model.SocialPlatform
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.InstagramGold
import com.example.ui.theme.InstagramPink
import com.example.ui.theme.MasterCardRed
import com.example.ui.theme.ThreadsInk
import com.example.ui.theme.TikTokCyan
import com.example.ui.theme.TikTokPink
import com.example.ui.theme.YouTubeRed
import kotlinx.coroutines.flow.Flow

@Composable
fun ConnectedAccountsScreen(
    account: UserAccount?,
    connectedAccountsFlow: Flow<UiState<List<ConnectedSocialAccount>>>,
    isSaving: Boolean,
    onBack: () -> Unit,
    onConnectPlatform: (
        platform: SocialPlatform,
        accountHandle: String,
        profileUrl: String
    ) -> Unit,
    onDisconnectPlatform: (SocialPlatform) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val connectedState by connectedAccountsFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
    val connectedList = (connectedState as? UiState.Success)?.data.orEmpty()
    val connectedByPlatform = remember(connectedList) {
        connectedList.associateBy { it.resolvedPlatform() }
    }

    var editingPlatform by remember { mutableStateOf<SocialPlatform?>(null) }

    val openUrlSafely: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 660.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("connected_accounts_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text("Connected Accounts", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Linked to ${account?.channelRoutePath() ?: "/u/channel/"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Link,
                            contentDescription = null,
                            tint = MasterCardRed,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Social Creator Hubs (${connectedByPlatform.size} of ${SocialPlatform.entries.size} connected)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Link YouTube, TikTok, Facebook, Instagram, and Threads directly onto your ${account?.channelRoutePath() ?: "/u/channel/"} page.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (connectedState is UiState.Loading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                if (connectedState is UiState.Error) {
                    item {
                        Text(
                            text = (connectedState as UiState.Error).message,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                items(SocialPlatform.entries, key = { it.name }) { platform ->
                    val linked = connectedByPlatform[platform]
                    SocialPlatformConnectCard(
                        platform = platform,
                        linkedAccount = linked,
                        isBusy = isSaving,
                        onConnectOrEdit = { editingPlatform = platform },
                        onOpenExternal = {
                            openUrlSafely(linked?.profileUrl?.ifBlank { platform.connectWebUrl } ?: platform.connectWebUrl)
                        },
                        onDisconnect = { onDisconnectPlatform(platform) }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    val targetPlatform = editingPlatform
    if (targetPlatform != null) {
        val existing = connectedByPlatform[targetPlatform]
        ConnectPlatformSheet(
            platform = targetPlatform,
            existingAccount = existing,
            isSaving = isSaving,
            onOpenWebLogin = { openUrlSafely(targetPlatform.connectWebUrl) },
            onDismiss = { editingPlatform = null },
            onSave = { handleInput, urlInput ->
                val cleanHandle = targetPlatform.normalizeHandle(handleInput)
                val finalUrl = urlInput.trim().ifBlank { targetPlatform.buildProfileUrl(cleanHandle) }
                onConnectPlatform(targetPlatform, cleanHandle, finalUrl)
                editingPlatform = null
            }
        )
    }
}

@Composable
private fun SocialPlatformConnectCard(
    platform: SocialPlatform,
    linkedAccount: ConnectedSocialAccount?,
    isBusy: Boolean,
    onConnectOrEdit: () -> Unit,
    onOpenExternal: () -> Unit,
    onDisconnect: () -> Unit
) {
    val isConnected = linkedAccount != null
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(
            width = if (isConnected) 1.5.dp else 1.dp,
            color = if (isConnected) EmeraldSuccess.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.testTag("social_card_${platform.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SocialPlatformEmblem(platform = platform, size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = platform.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (isConnected) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Connected",
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = if (linkedAccount != null) {
                            "${linkedAccount.accountHandle} • ${linkedAccount.profileUrl}"
                        } else {
                            "Not connected • Tap Connect to link ${platform.displayName}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isConnected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isConnected) {
                    OutlinedButton(
                        onClick = onOpenExternal,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("social_open_${platform.name.lowercase()}")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open")
                    }
                    OutlinedButton(
                        onClick = onConnectOrEdit,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("social_edit_${platform.name.lowercase()}")
                    ) {
                        Text("Edit")
                    }
                    IconButton(
                        onClick = onDisconnect,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("social_disconnect_${platform.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LinkOff,
                            contentDescription = "Disconnect ${platform.displayName}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    Button(
                        onClick = onConnectOrEdit,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MasterCardRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("social_connect_${platform.name.lowercase()}")
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Connect ${platform.displayName}")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConnectPlatformSheet(
    platform: SocialPlatform,
    existingAccount: ConnectedSocialAccount?,
    isSaving: Boolean,
    onOpenWebLogin: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (handleInput: String, urlInput: String) -> Unit
) {
    var handleInput by remember(platform, existingAccount) {
        mutableStateOf(existingAccount?.accountHandle.orEmpty())
    }
    var customUrlInput by remember(platform, existingAccount) {
        mutableStateOf(existingAccount?.profileUrl.orEmpty())
    }
    var useCustomUrl by remember(platform, existingAccount) {
        mutableStateOf(false)
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    val previewUrl = remember(handleInput, customUrlInput, useCustomUrl, platform) {
        if (useCustomUrl && customUrlInput.isNotBlank()) customUrlInput.trim()
        else platform.buildProfileUrl(handleInput)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SocialPlatformEmblem(platform = platform, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Connect ${platform.displayName}",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Enter your ${platform.displayName} handle or open the app to verify",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = handleInput,
                onValueChange = { handleInput = it.take(80) },
                label = { Text("${platform.displayName} Handle or Username") },
                placeholder = { Text(platform.placeholderHandle) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("connect_social_handle_input")
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Profile Link Preview",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = previewUrl,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { useCustomUrl = !useCustomUrl }) {
                    Text(if (useCustomUrl) "Auto-build URL from handle" else "Edit full URL manually")
                }
                TextButton(onClick = onOpenWebLogin) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open ${platform.displayName}")
                }
            }

            if (useCustomUrl) {
                OutlinedTextField(
                    value = customUrlInput,
                    onValueChange = { customUrlInput = it.take(250) },
                    label = { Text("Profile URL (https://...)") },
                    placeholder = { Text(platform.baseUrl) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("connect_social_url_input")
                )
            }

            if (errorText != null) {
                Text(
                    text = errorText.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Button(
                onClick = {
                    val cleanHandle = platform.normalizeHandle(handleInput)
                    val resolvedUrl = if (useCustomUrl && customUrlInput.isNotBlank()) {
                        customUrlInput.trim()
                    } else {
                        platform.buildProfileUrl(cleanHandle)
                    }
                    when {
                        cleanHandle.isBlank() -> errorText = "Enter your ${platform.displayName} handle or username."
                        !resolvedUrl.startsWith("https://") && !resolvedUrl.startsWith("http://") ->
                            errorText = "Profile URL must start with https:// or http://"
                        else -> {
                            errorText = null
                            onSave(cleanHandle, resolvedUrl)
                        }
                    }
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MasterCardRed,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("connect_social_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Save ${platform.displayName} Connection")
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun SocialPlatformEmblem(
    platform: SocialPlatform,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val backgroundBrush = when (platform) {
        SocialPlatform.YOUTUBE -> Brush.linearGradient(listOf(YouTubeRed, Color(0xFFCC0000)))
        SocialPlatform.TIKTOK -> Brush.linearGradient(listOf(TikTokCyan, TikTokPink))
        SocialPlatform.FACEBOOK -> Brush.linearGradient(listOf(FacebookBlue, Color(0xFF0E53B8)))
        SocialPlatform.INSTAGRAM -> Brush.linearGradient(listOf(InstagramGold, InstagramPink))
        SocialPlatform.THREADS -> Brush.linearGradient(listOf(ThreadsInk, Color(0xFF343844)))
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(backgroundBrush),
        contentAlignment = Alignment.Center
    ) {
        when (platform) {
            SocialPlatform.YOUTUBE -> Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = platform.displayName,
                tint = Color.White,
                modifier = Modifier.size(size * 0.56f)
            )
            SocialPlatform.TIKTOK -> Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = platform.displayName,
                tint = Color.White,
                modifier = Modifier.size(size * 0.52f)
            )
            SocialPlatform.FACEBOOK -> Text(
                text = "f",
                color = Color.White,
                fontSize = (size.value * 0.52f).sp,
                fontWeight = FontWeight.ExtraBold
            )
            SocialPlatform.INSTAGRAM -> Icon(
                imageVector = Icons.Filled.CameraAlt,
                contentDescription = platform.displayName,
                tint = Color.White,
                modifier = Modifier.size(size * 0.48f)
            )
            SocialPlatform.THREADS -> Icon(
                imageVector = Icons.Filled.AlternateEmail,
                contentDescription = platform.displayName,
                tint = Color.White,
                modifier = Modifier.size(size * 0.50f)
            )
        }
    }
}

@Composable
fun SocialAccountBadgePill(
    account: ConnectedSocialAccount,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val platform = account.resolvedPlatform()
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.testTag("channel_social_pill_${platform.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SocialPlatformEmblem(platform = platform, size = 20.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                text = "${platform.displayName}: ${account.accountHandle}",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
