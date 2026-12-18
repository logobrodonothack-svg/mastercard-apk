package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AvatarPreset
import com.example.data.model.UserAccount
import com.example.ui.components.MasterCardProfileAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.MasterCardAmber
import com.example.ui.theme.MasterCardRed
import com.example.ui.theme.ObsidianBlack
import com.example.util.PhotoUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountSetupScreen(
    existingAccount: UserAccount?,
    initialBio: String = "",
    initialCoverImageData: String? = null,
    defaultName: String,
    defaultEmail: String,
    isSaving: Boolean,
    isEditingExisting: Boolean,
    isAddingNewAccount: Boolean = false,
    onBack: (() -> Unit)? = null,
    onSave: (
        fullName: String,
        email: String,
        handle: String,
        bio: String,
        avatarPreset: AvatarPreset,
        customPhotoData: String?,
        coverImageData: String?,
        verified: Boolean
    ) -> Unit
) {
    if ((isEditingExisting || isAddingNewAccount) && onBack != null) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember(existingAccount, isAddingNewAccount) {
        mutableStateOf(
            if (isAddingNewAccount) ""
            else existingAccount?.fullName?.takeIf { it.isNotBlank() }
                ?: defaultName.ifBlank { "MasterCard Creator" }
        )
    }
    var email by remember(existingAccount, isAddingNewAccount) {
        mutableStateOf(
            if (isAddingNewAccount) defaultEmail
            else existingAccount?.email?.takeIf { it.isNotBlank() }
                ?: defaultEmail.ifBlank { "creator@mastercard.app" }
        )
    }
    var handle by remember(existingAccount, isAddingNewAccount) {
        mutableStateOf(
            if (isAddingNewAccount) "@"
            else existingAccount?.handle?.takeIf { it.isNotBlank() }
                ?: "@${defaultName.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "mastercard" }}"
        )
    }
    var bio by remember(initialBio, isAddingNewAccount) {
        mutableStateOf(if (isAddingNewAccount) "" else initialBio)
    }
    var selectedPreset by remember(existingAccount, isAddingNewAccount) {
        mutableStateOf(
            if (isAddingNewAccount) AvatarPreset.MASTERCARD_EMBLEM
            else existingAccount?.resolvedPreset() ?: AvatarPreset.MASTERCARD_EMBLEM
        )
    }
    var customPhotoData by remember(existingAccount, isAddingNewAccount) {
        mutableStateOf(if (isAddingNewAccount) null else existingAccount?.customPhotoData)
    }
    var coverImageData by remember(existingAccount, initialCoverImageData, isAddingNewAccount) {
        mutableStateOf(
            if (isAddingNewAccount) null
            else existingAccount?.coverImageData ?: initialCoverImageData
        )
    }
    var verified by remember(existingAccount, isAddingNewAccount) {
        mutableStateOf(if (isAddingNewAccount) true else existingAccount?.verified ?: true)
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var isProcessingCover by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                isProcessingPhoto = true
                scope.launch {
                    val encoded = PhotoUtils.encodeUriToDataUri(context, uri)
                    if (encoded != null) {
                        customPhotoData = encoded
                        selectedPreset = AvatarPreset.CUSTOM_PHOTO
                        validationError = null
                    } else {
                        validationError = "Could not process selected photo. Please try another image."
                    }
                    isProcessingPhoto = false
                }
            }
        }
    )

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                isProcessingCover = true
                scope.launch {
                    val encoded = PhotoUtils.encodeFeedPhotoToDataUri(context, uri)
                    if (encoded != null) {
                        coverImageData = encoded
                        validationError = null
                    } else {
                        validationError = "Could not process selected cover image. Please try another image."
                    }
                    isProcessingCover = false
                }
            }
        }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if ((isEditingExisting || isAddingNewAccount) && onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("setup_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Column {
                    Text(
                        text = when {
                            isAddingNewAccount -> "Add MasterCard Account"
                            isEditingExisting -> "Edit Channel & Profile"
                            else -> "Create MasterCard Account"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Customize your channel identity & verified profile picture",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // MasterCard Profile Picture Studio
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(MasterCardAmber.copy(alpha = 0.14f), Color.Transparent)
                            )
                        )
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "2. MasterCard Profile Picture",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "MasterCard",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                if (verified) {
                                    Spacer(Modifier.width(4.dp))
                                    VerifiedBadge(size = 15.dp)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Box(contentAlignment = Alignment.Center) {
                        MasterCardProfileAvatar(
                            avatarPreset = selectedPreset,
                            customPhotoData = customPhotoData,
                            verified = verified,
                            size = 120.dp
                        )
                        if (isProcessingPhoto) {
                            CircularProgressIndicator(modifier = Modifier.size(36.dp))
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AvatarPreset.entries.filter { it != AvatarPreset.CUSTOM_PHOTO }.forEach { preset ->
                            FilterChip(
                                selected = selectedPreset == preset,
                                onClick = { selectedPreset = preset },
                                label = { Text(preset.displayName) }
                            )
                        }
                        if (customPhotoData != null) {
                            FilterChip(
                                selected = selectedPreset == AvatarPreset.CUSTOM_PHOTO,
                                onClick = { selectedPreset = AvatarPreset.CUSTOM_PHOTO },
                                label = { Text("Uploaded Photo") }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_profile_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = "Choose profile photo",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Choose Custom Photo")
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { verified = !verified }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Verified Badge Seal", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Display verified badge on channel and posts",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = verified, onCheckedChange = { verified = it })
                    }
                }
            }

            // Channel Cover Image (Edit Channel -> Add Cover Image)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                val coverBitmap = remember(coverImageData) {
                    PhotoUtils.decodeDataUriToBitmap(coverImageData)?.asImageBitmap()
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Channel Cover Image",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        ObsidianBlack,
                                        MasterCardRed.copy(alpha = 0.82f),
                                        MasterCardAmber.copy(alpha = 0.72f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (coverBitmap != null) {
                            Image(
                                bitmap = coverBitmap,
                                contentDescription = "Channel Cover Image Preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Add a wide banner for your channel",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                        if (isProcessingCover) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                coverPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_channel_cover_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (coverImageData == null) "Add Cover Image" else "Change Cover Image")
                        }

                        if (coverImageData != null) {
                            OutlinedButton(
                                onClick = { coverImageData = null },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("remove_channel_cover_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Remove cover image",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Account Details
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "1. Account & Channel Details",
                        style = MaterialTheme.typography.titleMedium
                    )

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it.take(60) },
                        label = { Text("Full Name / Channel Name") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_full_name_input")
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it.take(120) },
                        label = { Text("Email Address") },
                        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_email_input")
                    )

                    OutlinedTextField(
                        value = handle,
                        onValueChange = { handle = it.take(40) },
                        label = { Text("Handle") },
                        leadingIcon = { Icon(Icons.Filled.AlternateEmail, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_handle_input")
                    )

                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it.take(240) },
                        label = { Text("Channel Bio") },
                        leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Button(
                onClick = {
                    val cleanName = fullName.trim()
                    val cleanEmail = email.trim()
                    val cleanHandle = handle.trim()
                    when {
                        cleanName.isEmpty() -> validationError = "Please enter your full name."
                        cleanEmail.length < 3 || !cleanEmail.contains("@") ->
                            validationError = "Please enter a valid email address."
                        cleanHandle.length < 2 ->
                            validationError = "Please enter a handle."
                        else -> {
                            validationError = null
                            onSave(
                                cleanName,
                                cleanEmail,
                                cleanHandle,
                                bio.trim(),
                                selectedPreset,
                                customPhotoData,
                                coverImageData,
                                verified
                            )
                        }
                    }
                },
                enabled = !isSaving && !isProcessingPhoto && !isProcessingCover,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MasterCardRed,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("save_account_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = when {
                            isAddingNewAccount -> "Add & Switch Account"
                            isEditingExisting -> "Save Profile Changes"
                            else -> "Create Account"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
