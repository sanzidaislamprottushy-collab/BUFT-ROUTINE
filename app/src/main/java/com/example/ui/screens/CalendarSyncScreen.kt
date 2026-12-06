package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ai.ExtractedRoutineResult
import com.example.model.RoutineSettings
import com.example.model.UiState
import com.example.util.DhakaTimeUtils
import com.example.viewmodel.RoutineDashboardData

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarSyncScreen(
    data: RoutineDashboardData,
    aiScanState: UiState<ExtractedRoutineResult>?,
    isMutating: Boolean,
    userEmail: String?,
    onOpenGoogleCalendar: () -> Unit,
    onImportIcsToGoogleCalendar: () -> Unit,
    onDownloadIcs: () -> Unit,
    onShareIcs: () -> Unit,
    onExportJson: () -> Unit,
    onReminderSelected: (Long) -> Unit,
    onSaveSettings: (
        studentName: String,
        studentId: String,
        sessionName: String,
        program: String,
        reminderMinutes: Long,
        startDate: String,
        endDate: String,
    ) -> Unit,
    onPickRoutineScreenshot: () -> Unit,
    onConfirmScannedRoutine: (ExtractedRoutineResult) -> Unit,
    onDismissAiScan: () -> Unit,
    onResetDefaultRoutine: () -> Unit,
    onSignOut: () -> Unit,
) {
    var showLimitationsInfo by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val reminderOptions = listOf(5L, 10L, 15L, 20L, 30L, 45L, 60L)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Google Calendar & Routine Sync",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Timezone: Asia/Dhaka • Recurrence: ${data.settings.recurrenceStartDate} to ${data.settings.recurrenceEndDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Direct Google Calendar Access + ICS Import Card
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Google Calendar Integration",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        TextButton(onClick = { showLimitationsInfo = !showLimitationsInfo }) {
                            Icon(Icons.Rounded.Info, contentDescription = "Intent info", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("How it works")
                        }
                    }

                    AnimatedVisibility(visible = showLimitationsInfo) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        ) {
                            Text(
                                text = "• 'Open in Google Calendar' launches the native Google Calendar Android app via Intent (com.google.android.calendar) and falls back to calendar.google.com in your browser if unavailable.\n" +
                                    "• Android Intents can only pre-fill one event at a time. To import all ${data.sessions.size} recurring weekly classes with ${data.settings.reminderMinutes}-minute reminders at once without entering any Google password, tap 'Import All Classes (.ICS)'.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    Button(
                        onClick = onOpenGoogleCalendar,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("open_google_calendar_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open in Google Calendar")
                    }

                    FilledTonalButton(
                        onClick = onImportIcsToGoogleCalendar,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("import_ics_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.EventRepeat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import All ${data.sessions.size} Classes (.ICS)")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDownloadIcs,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("download_ics_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save .ICS")
                        }
                        OutlinedButton(
                            onClick = onShareIcs,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_ics_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share .ICS")
                        }
                    }

                    OutlinedButton(
                        onClick = onExportJson,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export Routine Backup (.JSON)")
                    }
                }
            }
        }

        // Reminder Settings Card
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                        Column {
                            Text(
                                text = "Class Reminder Timing",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Embedded as VALARM in exported .ICS files (re-export after changing)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        reminderOptions.forEach { mins ->
                            FilterChip(
                                selected = data.settings.reminderMinutes == mins,
                                onClick = { onReminderSelected(mins) },
                                label = { Text("$mins min") },
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Semester & Student Details",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "${data.settings.studentName} (${data.settings.studentId}) • Ends ${data.settings.recurrenceEndDate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { showEditProfileDialog = true }) {
                            Text("Edit")
                        }
                    }
                }
            }
        }

        // AI Routine Screenshot Scanner Card (for future semesters)
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column {
                            Text(
                                text = "Scan Another Routine Screenshot",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Pick a UCAM routine screenshot to extract courses, teachers, times, and rooms automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onPickRoutineScreenshot,
                        enabled = aiScanState !is UiState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("scan_routine_image_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        if (aiScanState is UiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Extracting timetable...")
                        } else {
                            Text("Select Routine Screenshot")
                        }
                    }

                    if (aiScanState is UiState.Error) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                text = aiScanState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
            }
        }

        // Account & Reset Card
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Cloud Account & Routine Reset",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (!userEmail.isNullOrBlank()) {
                        Text(
                            text = "Signed in as $userEmail",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showResetConfirm = true },
                            enabled = !isMutating,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore Fall-262")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sign_out_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showEditProfileDialog) {
        SettingsEditorDialog(
            settings = data.settings,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, id, sess, prog, rem, start, end ->
                onSaveSettings(name, id, sess, prog, rem, start, end)
                showEditProfileDialog = false
            },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Restore Official BUFT Fall-262 Routine?") },
            text = {
                Text("This will reset your timetable back to the 7 verified courses (13 weekly sessions) and 28 Feb 2027 end date.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetDefaultRoutine()
                    }
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (aiScanState is UiState.Success) {
        val extracted = aiScanState.data
        AlertDialog(
            onDismissRequest = onDismissAiScan,
            title = { Text("Confirm Extracted Routine (${extracted.sessions.size} classes)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (extracted.sessionName.isNotBlank()) {
                        Text(
                            text = "Session: ${extracted.sessionName}",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    extracted.sessions.take(8).forEach { s ->
                        Text(
                            text = "• ${s.weekday().shortLabel} ${DhakaTimeUtils.formatTimeRange(s.startMinuteOfDay, s.endMinuteOfDay)} — ${s.courseCode} (Rm ${s.room})",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (extracted.sessions.size > 8) {
                        Text(
                            text = "...and ${extracted.sessions.size - 8} more sessions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmScannedRoutine(extracted) },
                ) {
                    Text("Replace Routine")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissAiScan) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun SettingsEditorDialog(
    settings: RoutineSettings,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Long, String, String) -> Unit,
) {
    var studentName by remember { mutableStateOf(settings.studentName) }
    var studentId by remember { mutableStateOf(settings.studentId) }
    var sessionName by remember { mutableStateOf(settings.sessionName) }
    var program by remember { mutableStateOf(settings.program) }
    var startDate by remember { mutableStateOf(settings.recurrenceStartDate) }
    var endDate by remember { mutableStateOf(settings.recurrenceEndDate) }
    val reminderMinutes by remember { mutableLongStateOf(settings.reminderMinutes) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Routine & Recurrence Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = studentName,
                    onValueChange = { studentName = it },
                    label = { Text("Student Name") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = studentId,
                    onValueChange = { studentId = it },
                    label = { Text("Student ID") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = sessionName,
                    onValueChange = { sessionName = it },
                    label = { Text("Session") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = program,
                    onValueChange = { program = it },
                    label = { Text("Program") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it },
                    label = { Text("Start Date (YYYY-MM-DD)") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = endDate,
                    onValueChange = { endDate = it },
                    label = { Text("End Date (YYYY-MM-DD)") },
                    singleLine = true,
                )
                if (errorText != null) {
                    Text(
                        text = errorText ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
                    when {
                        studentName.isBlank() -> errorText = "Student name cannot be blank."
                        sessionName.isBlank() -> errorText = "Session cannot be blank."
                        !dateRegex.matches(startDate) || !dateRegex.matches(endDate) ->
                            errorText = "Dates must use YYYY-MM-DD format."
                        else -> onSave(
                            studentName.trim(),
                            studentId.trim(),
                            sessionName.trim(),
                            program.trim(),
                            reminderMinutes,
                            startDate.trim(),
                            endDate.trim(),
                        )
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
