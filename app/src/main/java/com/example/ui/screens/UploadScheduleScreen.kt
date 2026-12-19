package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MediaType
import com.example.data.model.ScheduledUpload
import com.example.data.model.ScheduledUploadStatus
import com.example.data.model.UiState
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MasterCardAmber
import com.example.ui.theme.MasterCardRed
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun showScheduleDateTimePicker(
    context: Context,
    initialMillis: Long = System.currentTimeMillis() + 3_600_000L,
    onPicked: (Long) -> Unit
) {
    val startCal = Calendar.getInstance().apply { timeInMillis = initialMillis }
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            TimePickerDialog(
                context,
                { _, hourOfDay, minute ->
                    val picked = Calendar.getInstance().apply {
                        set(Calendar.YEAR, year)
                        set(Calendar.MONTH, month)
                        set(Calendar.DAY_OF_MONTH, dayOfMonth)
                        set(Calendar.HOUR_OF_DAY, hourOfDay)
                        set(Calendar.MINUTE, minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    onPicked(picked.timeInMillis)
                },
                startCal.get(Calendar.HOUR_OF_DAY),
                startCal.get(Calendar.MINUTE),
                false
            ).show()
        },
        startCal.get(Calendar.YEAR),
        startCal.get(Calendar.MONTH),
        startCal.get(Calendar.DAY_OF_MONTH)
    ).apply {
        datePicker.minDate = System.currentTimeMillis() - 60_000L
    }.show()
}

private fun formatRelativeCountdown(targetMillis: Long, nowMillis: Long): String {
    val diff = targetMillis - nowMillis
    if (diff <= 0L) return "Due now — ready to publish"
    val totalSeconds = diff / 1000L
    val days = totalSeconds / 86_400L
    val hours = (totalSeconds % 86_400L) / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        days > 0 -> "In ${days}d ${hours}h ${minutes}m"
        hours > 0 -> "In ${hours}h ${minutes}m ${seconds}s"
        else -> "In ${minutes}m ${seconds}s"
    }
}

@Composable
fun UploadScheduleScreen(
    scheduledUploadsState: UiState<List<ScheduledUpload>>,
    isSaving: Boolean,
    onBack: () -> Unit,
    onCreateSchedule: (mediaType: MediaType, title: String, caption: String, scheduledAtMillis: Long) -> Unit,
    onPublishNow: (ScheduledUpload) -> Unit,
    onReschedule: (scheduleId: String, newMillis: Long) -> Unit,
    onCancel: (scheduleId: String) -> Unit,
    onDelete: (scheduleId: String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var statusFilter by remember { mutableStateOf<ScheduledUploadStatus?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val dateFormatter = remember {
        SimpleDateFormat("EEE, MMM d, yyyy • h:mm a", Locale.US)
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MasterCardRed,
                contentColor = Color.White,
                modifier = Modifier.testTag("upload_schedule_add_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Schedule Upload")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("upload_schedule_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Spacer(Modifier.width(4.dp))
                        Column {
                            Text("Upload Schedule", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = "Queue Videos, Shorts, Photos & Music MP3s",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            label = { Text("All") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("schedule_filter_all")
                        )
                        ScheduledUploadStatus.entries.forEach { st ->
                            FilterChip(
                                selected = statusFilter == st,
                                onClick = { statusFilter = st },
                                label = { Text(st.displayName) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("schedule_filter_${st.name.lowercase()}")
                            )
                        }
                    }
                }

                when (scheduledUploadsState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                shape = MaterialTheme.shapes.large
                            ) {
                                Text(
                                    text = scheduledUploadsState.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                    is UiState.Success -> {
                        val allItems = scheduledUploadsState.data
                        val filtered = if (statusFilter == null) allItems
                        else allItems.filter { it.resolvedStatus() == statusFilter }

                        if (filtered.isEmpty()) {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = MaterialTheme.shapes.large,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MasterCardAmber.copy(alpha = 0.16f),
                                            modifier = Modifier.size(56.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Schedule,
                                                    contentDescription = null,
                                                    tint = MasterCardAmber,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "No scheduled uploads yet",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Tap + to queue a Video, Short, Photo, or Music track for a future date and time.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = { showAddDialog = true },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MasterCardRed,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("upload_schedule_empty_add_button")
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Schedule Upload")
                                        }
                                    }
                                }
                            }
                        } else {
                            items(filtered, key = { it.id }) { item ->
                                val status = item.resolvedStatus()
                                val statusColor = when (status) {
                                    ScheduledUploadStatus.SCHEDULED -> MasterCardAmber
                                    ScheduledUploadStatus.PUBLISHED -> EmeraldSuccess
                                    ScheduledUploadStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = MaterialTheme.shapes.large,
                                    border = BorderStroke(
                                        1.dp,
                                        if (status == ScheduledUploadStatus.SCHEDULED && item.scheduledAtMillis <= nowMillis) {
                                            MasterCardRed
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("scheduled_upload_card_${item.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    color = MasterCardRed.copy(alpha = 0.14f),
                                                    shape = RoundedCornerShape(50)
                                                ) {
                                                    Text(
                                                        text = item.resolvedMediaType().displayName.uppercase(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MasterCardRed,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                    )
                                                }
                                                Surface(
                                                    color = statusColor.copy(alpha = 0.16f),
                                                    shape = RoundedCornerShape(50)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = when (status) {
                                                                ScheduledUploadStatus.SCHEDULED -> Icons.Filled.Schedule
                                                                ScheduledUploadStatus.PUBLISHED -> Icons.Filled.CheckCircle
                                                                ScheduledUploadStatus.CANCELLED -> Icons.Filled.Cancel
                                                            },
                                                            contentDescription = null,
                                                            tint = statusColor,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(
                                                            text = status.displayName,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = statusColor,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }

                                            IconButton(
                                                onClick = { onDelete(item.id) },
                                                enabled = !isSaving,
                                                modifier = Modifier.testTag("scheduled_delete_${item.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = "Delete Scheduled Upload",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }

                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )

                                        if (item.caption.isNotBlank()) {
                                            Text(
                                                text = item.caption,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2
                                            )
                                        }

                                        item.formattedMusic()?.let { music ->
                                            Text(
                                                text = "♪ $music",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MasterCardAmber
                                            )
                                        }

                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = dateFormatter.format(Date(item.scheduledAtMillis)),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                if (status == ScheduledUploadStatus.SCHEDULED) {
                                                    Text(
                                                        text = formatRelativeCountdown(item.scheduledAtMillis, nowMillis),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (item.scheduledAtMillis <= nowMillis) MasterCardRed else EmeraldSuccess,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }

                                        if (status == ScheduledUploadStatus.SCHEDULED) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = { onPublishNow(item) },
                                                    enabled = !isSaving,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = MasterCardRed,
                                                        contentColor = Color.White
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("scheduled_publish_now_${item.id}")
                                                ) {
                                                    Icon(Icons.Filled.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Publish Now", maxLines = 1)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        showScheduleDateTimePicker(context, item.scheduledAtMillis) { picked ->
                                                            onReschedule(item.id, picked)
                                                        }
                                                    },
                                                    enabled = !isSaving,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("scheduled_reschedule_${item.id}")
                                                ) {
                                                    Icon(Icons.Filled.Update, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Reschedule", maxLines = 1)
                                                }
                                            }
                                            TextButton(
                                                onClick = { onCancel(item.id) },
                                                enabled = !isSaving,
                                                modifier = Modifier
                                                    .align(Alignment.End)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("scheduled_cancel_${item.id}")
                                            ) {
                                                Text("Cancel Schedule", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    }

    if (showAddDialog) {
        var newType by remember { mutableStateOf(MediaType.SHORT) }
        var newTitle by remember { mutableStateOf("") }
        var newCaption by remember { mutableStateOf("") }
        var newTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis() + 3_600_000L * 24) }
        var errorText by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Schedule New Upload") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MediaType.entries.forEach { type ->
                            FilterChip(
                                selected = newType == type,
                                onClick = { newType = type },
                                label = { Text(type.displayName) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it.take(100) },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("schedule_dialog_title_input")
                    )
                    OutlinedTextField(
                        value = newCaption,
                        onValueChange = { newCaption = it.take(400) },
                        label = { Text("Description / #hashtags") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("schedule_dialog_caption_input")
                    )
                    OutlinedButton(
                        onClick = {
                            showScheduleDateTimePicker(context, newTimeMillis) { picked ->
                                newTimeMillis = picked
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("schedule_dialog_datetime_button")
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(dateFormatter.format(Date(newTimeMillis)))
                    }
                    if (errorText != null) {
                        Text(
                            text = errorText.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newTitle.trim()
                        if (clean.isEmpty()) {
                            errorText = "Enter a title first."
                        } else {
                            onCreateSchedule(newType, clean, newCaption.trim(), newTimeMillis)
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MasterCardRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("schedule_dialog_confirm_button")
                ) {
                    Text("Save Schedule")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
