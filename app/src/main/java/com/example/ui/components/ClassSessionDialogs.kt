package com.example.ui.components

import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ClassSession
import com.example.model.RoutineSettings
import com.example.model.Weekday
import com.example.ui.theme.CoursePalettes
import com.example.ui.theme.paletteForIndex
import com.example.util.DhakaTimeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassDetailBottomSheet(
    session: ClassSession,
    settings: RoutineSettings,
    onDismiss: () -> Unit,
    onAddToGoogleCalendar: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDialTeacher: (String) -> Unit,
    onEmailTeacher: (String) -> Unit,
) {
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val palette = paletteForIndex(session.colorIndex.toInt())
    val darkTheme = isSystemInDarkTheme()
    val badgeBg = if (darkTheme) palette.containerDark else palette.containerLight
    val badgeFg = if (darkTheme) palette.onContainerDark else palette.onContainerLight

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg,
                ) {
                    Text(
                        text = session.courseCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                if (session.section.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = session.section,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            Text(
                text = session.courseTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DetailRow(
                        icon = Icons.Rounded.Schedule,
                        label = "${session.weekday().fullLabel} • ${DhakaTimeUtils.formatTimeRange(session.startMinuteOfDay, session.endMinuteOfDay)}",
                        subLabel = "Asia/Dhaka • Reminder ${settings.reminderMinutes} min before",
                    )
                    DetailRow(
                        icon = Icons.Rounded.LocationOn,
                        label = "Room ${session.room}",
                        subLabel = "BUFT Campus • Program ${session.program.ifBlank { settings.program }}",
                    )
                    DetailRow(
                        icon = Icons.Rounded.Person,
                        label = if (session.teacherInitials.isNotBlank()) {
                            "${session.teacherName} (${session.teacherInitials})"
                        } else {
                            session.teacherName
                        },
                        subLabel = listOfNotNull(
                            session.teacherPhone.takeIf { it.isNotBlank() },
                            session.teacherEmail.takeIf { it.isNotBlank() },
                        ).joinToString(" • ").ifBlank { "Faculty contact not listed" },
                    )
                }
            }

            if (session.teacherPhone.isNotBlank() || session.teacherEmail.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (session.teacherPhone.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onDialTeacher(session.teacherPhone) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Call Teacher")
                        }
                    }
                    if (session.teacherEmail.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onEmailTeacher(session.teacherEmail) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Email")
                        }
                    }
                }
            }

            Button(
                onClick = onAddToGoogleCalendar,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sheet_add_google_calendar"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Weekly Class to Google Calendar")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_edit_class"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Class")
                }
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_delete_class"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Remove")
                }
            }
        }
    }
}

@Composable
private fun DetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    subLabel: String,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClassSessionEditorDialog(
    initialSession: ClassSession?,
    defaultProgram: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (ClassSession) -> Unit,
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current

    var courseCode by remember { mutableStateOf(initialSession?.courseCode ?: "") }
    var courseTitle by remember { mutableStateOf(initialSession?.courseTitle ?: "") }
    var teacherInitials by remember { mutableStateOf(initialSession?.teacherInitials ?: "") }
    var teacherName by remember { mutableStateOf(initialSession?.teacherName ?: "") }
    var teacherPhone by remember { mutableStateOf(initialSession?.teacherPhone ?: "") }
    var teacherEmail by remember { mutableStateOf(initialSession?.teacherEmail ?: "") }
    var room by remember { mutableStateOf(initialSession?.room ?: "") }
    var section by remember { mutableStateOf(initialSession?.section ?: "AMM_242_1") }
    var program by remember { mutableStateOf(initialSession?.program ?: defaultProgram) }
    var selectedDay by remember {
        mutableStateOf(initialSession?.weekday() ?: Weekday.SUN)
    }
    var startMinute by remember { mutableLongStateOf(initialSession?.startMinuteOfDay ?: 540L) }
    var endMinute by remember { mutableLongStateOf(initialSession?.endMinuteOfDay ?: 629L) }
    var colorIndex by remember { mutableLongStateOf(initialSession?.colorIndex ?: 0L) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (initialSession == null) "Add Class Session" else "Edit Class Session",
                    style = MaterialTheme.typography.headlineSmall,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = courseCode,
                    onValueChange = { courseCode = it },
                    label = { Text("Course Code *") },
                    placeholder = { Text("e.g. AMM07233101") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = courseTitle,
                    onValueChange = { courseTitle = it },
                    label = { Text("Course Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "Day of Week",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Weekday.entries.forEach { day ->
                        FilterChip(
                            selected = selectedDay == day,
                            onClick = { selectedDay = day },
                            label = { Text(day.shortLabel) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val h = (startMinute / 60).toInt()
                            val m = (startMinute % 60).toInt()
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    val picked = hour * 60L + minute
                                    startMinute = picked
                                    if (endMinute <= picked) {
                                        endMinute = (picked + 89L).coerceAtMost(1440L)
                                    }
                                },
                                h,
                                m,
                                false,
                            ).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Start", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = DhakaTimeUtils.formatMinuteOfDay(startMinute),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val h = (endMinute / 60).toInt()
                            val m = (endMinute % 60).toInt()
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    endMinute = hour * 60L + minute
                                },
                                h,
                                m,
                                false,
                            ).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("End", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = DhakaTimeUtils.formatMinuteOfDay(endMinute),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = room,
                        onValueChange = { room = it },
                        label = { Text("Room *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = section,
                        onValueChange = { section = it },
                        label = { Text("Section") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = teacherInitials,
                        onValueChange = { teacherInitials = it },
                        label = { Text("Initials") },
                        placeholder = { Text("RIM") },
                        singleLine = true,
                        modifier = Modifier.weight(0.38f),
                    )
                    OutlinedTextField(
                        value = teacherName,
                        onValueChange = { teacherName = it },
                        label = { Text("Teacher Name *") },
                        singleLine = true,
                        modifier = Modifier.weight(0.62f),
                    )
                }

                OutlinedTextField(
                    value = teacherPhone,
                    onValueChange = { teacherPhone = it },
                    label = { Text("Teacher Phone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = teacherEmail,
                    onValueChange = { teacherEmail = it },
                    label = { Text("Teacher Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "Course Color",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CoursePalettes.forEachIndexed { idx, p ->
                        val selected = colorIndex.toInt() == idx
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(p.accent)
                                .then(
                                    if (selected) {
                                        Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { colorIndex = idx.toLong() },
                        )
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    when {
                        courseCode.isBlank() -> validationError = "Course code is required."
                        courseTitle.isBlank() -> validationError = "Course title is required."
                        room.isBlank() -> validationError = "Room number is required."
                        teacherName.isBlank() -> validationError = "Teacher name is required."
                        endMinute <= startMinute -> validationError = "End time must be after start time."
                        else -> {
                            validationError = null
                            onSave(
                                ClassSession(
                                    id = initialSession?.id ?: "",
                                    userId = initialSession?.userId ?: "",
                                    courseCode = courseCode.trim(),
                                    courseTitle = courseTitle.trim(),
                                    teacherInitials = teacherInitials.trim(),
                                    teacherName = teacherName.trim(),
                                    teacherPhone = teacherPhone.trim(),
                                    teacherEmail = teacherEmail.trim(),
                                    dayOfWeek = selectedDay.code,
                                    startMinuteOfDay = startMinute,
                                    endMinuteOfDay = endMinute,
                                    room = room.trim(),
                                    section = section.trim(),
                                    program = program.trim(),
                                    colorIndex = colorIndex,
                                    createdAt = initialSession?.createdAt,
                                )
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("save_class_button"),
            ) {
                Text(if (isSaving) "Saving..." else "Save Class")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
