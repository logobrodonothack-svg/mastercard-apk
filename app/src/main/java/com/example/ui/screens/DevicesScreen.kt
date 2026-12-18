package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DeviceSession
import com.example.data.model.DeviceStatus
import com.example.data.model.UiState
import com.example.ui.theme.MasterCardAmber
import com.example.ui.theme.MasterCardRed
import com.example.ui.theme.EmeraldSuccess
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun DevicesScreen(
    devicesState: UiState<List<DeviceSession>>,
    currentDeviceId: String,
    isSaving: Boolean,
    onBack: () -> Unit,
    onLogOutDevice: (DeviceSession) -> Unit
) {
    BackHandler(onBack = onBack)

    var pendingLogoutDevice by remember { mutableStateOf<DeviceSession?>(null) }
    val formatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("devices_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text("Devices", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Manage signed-in devices & sessions",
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
                        Surface(
                            color = MasterCardRed.copy(alpha = 0.14f),
                            shape = CircleShape,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Devices,
                                    contentDescription = null,
                                    tint = MasterCardRed
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Active MasterCard Sessions",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Tap Log out on any device to end its active session.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            when (devicesState) {
                is UiState.Loading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = devicesState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                is UiState.Success -> {
                    val sortedDevices = devicesState.data.sortedWith(
                        compareByDescending<DeviceSession> { it.id == currentDeviceId }
                            .thenBy { it.resolvedStatus() != DeviceStatus.ACTIVE }
                    )

                    if (sortedDevices.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = "No registered devices yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        items(sortedDevices, key = { it.id }) { device ->
                            val isCurrentDevice = device.id == currentDeviceId
                            val isActive = device.resolvedStatus() == DeviceStatus.ACTIVE
                            val timeLabel = remember(device.updatedAt, device.createdAt) {
                                (device.updatedAt ?: device.createdAt)?.toDate()?.let { formatter.format(it) }
                                    ?: "Active now"
                            }

                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.large,
                                border = BorderStroke(
                                    width = if (isCurrentDevice) 1.5.dp else 1.dp,
                                    color = if (isCurrentDevice) MasterCardAmber else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("device_card_${device.id}")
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
                                        Surface(
                                            color = if (isCurrentDevice) MasterCardAmber.copy(alpha = 0.16f)
                                            else MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Smartphone,
                                                    contentDescription = null,
                                                    tint = if (isCurrentDevice) MasterCardAmber
                                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = device.deviceName.ifBlank { "Android Device" },
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                if (isCurrentDevice) {
                                                    Surface(
                                                        color = EmeraldSuccess.copy(alpha = 0.16f),
                                                        shape = RoundedCornerShape(50)
                                                    ) {
                                                        Text(
                                                            text = "This device",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = EmeraldSuccess,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "${device.deviceModel} • ${device.platformVersion}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = if (isActive) "Active • $timeLabel" else "Logged out • $timeLabel",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isActive) EmeraldSuccess else MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }

                                    if (isActive) {
                                        OutlinedButton(
                                            onClick = { pendingLogoutDevice = device },
                                            enabled = !isSaving,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("device_logout_${device.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                                contentDescription = null,
                                                tint = MasterCardRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (isCurrentDevice) "Log out this device" else "Log out",
                                                color = MasterCardRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val confirmTarget = pendingLogoutDevice
    if (confirmTarget != null) {
        val isSelf = confirmTarget.id == currentDeviceId
        AlertDialog(
            onDismissRequest = { pendingLogoutDevice = null },
            title = { Text("Log out device?") },
            text = {
                Text(
                    if (isSelf) {
                        "Logging out ${confirmTarget.deviceName} will end this session and prompt you to sign in again."
                    } else {
                        "Log out ${confirmTarget.deviceName}? That session will expire and require signing in again."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingLogoutDevice = null
                        onLogOutDevice(confirmTarget)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MasterCardRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_device_logout_button")
                ) {
                    Text("Log out")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingLogoutDevice = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
