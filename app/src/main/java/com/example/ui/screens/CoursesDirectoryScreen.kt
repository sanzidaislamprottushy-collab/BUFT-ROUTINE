package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ClassSession
import com.example.model.CourseSummary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.paletteForIndex
import com.example.util.DhakaTimeUtils
import com.example.viewmodel.RoutineDashboardData

private enum class DirectoryTab(val label: String) {
    COURSES("Courses"),
    TEACHERS("Teachers"),
    ROOMS("Classrooms"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoursesDirectoryScreen(
    data: RoutineDashboardData,
    onClassSelected: (ClassSession) -> Unit,
    onDialTeacher: (String) -> Unit,
    onEmailTeacher: (String) -> Unit,
) {
    var selectedTab by remember { mutableStateOf(DirectoryTab.COURSES) }

    val teachersList = remember(data.courses) {
        data.courses.distinctBy { it.teacherName }
    }

    val roomsMap = remember(data.sessions) {
        data.sessions
            .groupBy { it.room }
            .toSortedMap()
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Academic Directory",
                style = MaterialTheme.typography.headlineMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedTab == DirectoryTab.COURSES,
                    onClick = { selectedTab = DirectoryTab.COURSES },
                    leadingIcon = { Icon(Icons.Rounded.MenuBook, contentDescription = null, Modifier.size(16.dp)) },
                    label = { Text("Courses (${data.courses.size})") },
                )
                FilterChip(
                    selected = selectedTab == DirectoryTab.TEACHERS,
                    onClick = { selectedTab = DirectoryTab.TEACHERS },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, Modifier.size(16.dp)) },
                    label = { Text("Teachers (${teachersList.size})") },
                )
                FilterChip(
                    selected = selectedTab == DirectoryTab.ROOMS,
                    onClick = { selectedTab = DirectoryTab.ROOMS },
                    leadingIcon = { Icon(Icons.Rounded.MeetingRoom, contentDescription = null, Modifier.size(16.dp)) },
                    label = { Text("Rooms (${roomsMap.size})") },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (selectedTab) {
                DirectoryTab.COURSES -> {
                    items(data.courses, key = { it.courseCode }) { course ->
                        CourseDetailCard(
                            course = course,
                            onSessionClick = onClassSelected,
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth(),
                        )
                    }
                }
                DirectoryTab.TEACHERS -> {
                    items(teachersList, key = { it.teacherName }) { teacherCourse ->
                        val coursesByTeacher = data.courses.filter { it.teacherName == teacherCourse.teacherName }
                        TeacherCard(
                            course = teacherCourse,
                            allCourses = coursesByTeacher,
                            onDialTeacher = onDialTeacher,
                            onEmailTeacher = onEmailTeacher,
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth(),
                        )
                    }
                }
                DirectoryTab.ROOMS -> {
                    items(roomsMap.entries.toList(), key = { it.key }) { (room, roomSessions) ->
                        ClassroomCard(
                            room = room,
                            sessions = roomSessions,
                            onSessionClick = onClassSelected,
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth(),
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CourseDetailCard(
    course: CourseSummary,
    onSessionClick: (ClassSession) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = paletteForIndex(course.colorIndex)
    val darkTheme = isSystemInDarkTheme()
    val badgeBg = if (darkTheme) palette.containerDark else palette.containerLight
    val badgeFg = if (darkTheme) palette.onContainerDark else palette.onContainerLight

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                )
                Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                    Text(
                        text = course.courseCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                if (course.section.isNotBlank()) {
                    Text(
                        text = "Sec ${course.section}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = course.courseTitle,
                style = MaterialTheme.typography.titleLarge,
            )

            Text(
                text = if (course.teacherInitials.isNotBlank()) {
                    "Faculty: ${course.teacherName} (${course.teacherInitials})"
                } else {
                    "Faculty: ${course.teacherName}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                course.sessions.forEach { session ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { onSessionClick(session) },
                    ) {
                        Text(
                            text = "${session.weekday().shortLabel} • ${DhakaTimeUtils.formatMinuteOfDay(session.startMinuteOfDay)} • Rm ${session.room}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherCard(
    course: CourseSummary,
    allCourses: List<CourseSummary>,
    onDialTeacher: (String) -> Unit,
    onEmailTeacher: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = paletteForIndex(course.colorIndex)
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = course.teacherInitials.ifBlank {
                            course.teacherName.take(2).uppercase()
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = androidx.compose.ui.graphics.Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = course.teacherName,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = allCourses.joinToString(", ") { "${it.courseCode} (${it.courseTitle})" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (course.teacherPhone.isNotBlank() || course.teacherEmail.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (course.teacherPhone.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onDialTeacher(course.teacherPhone) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(course.teacherPhone, maxLines = 1)
                        }
                    }
                    if (course.teacherEmail.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onEmailTeacher(course.teacherEmail) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Email", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassroomCard(
    room: String,
    sessions: List<ClassSession>,
    onSessionClick: (ClassSession) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "Room $room",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                Text(
                    text = "${sessions.size} weekly ${if (sessions.size == 1) "session" else "sessions"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            sessions.forEach { s ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .clickable { onSessionClick(s) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${s.courseCode} • ${s.courseTitle}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = s.teacherName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = s.weekday().shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = DhakaTimeUtils.formatMinuteOfDay(s.startMinuteOfDay),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                        )
                    }
                }
            }
        }
    }
}
