package com.example.ui

import android.content.Intent
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarViewWeek
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.GoogleAuthHelper
import com.example.calendar.CalendarLaunchOutcome
import com.example.calendar.GoogleCalendarHelper
import com.example.calendar.IcsGenerator
import com.example.model.ClassSession
import com.example.model.UiState
import com.example.ui.components.ClassDetailBottomSheet
import com.example.ui.components.ClassSessionEditorDialog
import com.example.ui.screens.CalendarSyncScreen
import com.example.ui.screens.CoursesDirectoryScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.TimetableScreen
import com.example.viewmodel.RoutineViewModel

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    DASHBOARD("Home", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    TIMETABLE("Routine", Icons.Rounded.CalendarViewWeek, Icons.Outlined.CalendarViewWeek),
    COURSES("Directory", Icons.Rounded.School, Icons.Outlined.School),
    CALENDAR("Sync", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: RoutineViewModel,
    userEmail: String?,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val dashboardUiState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val aiScanState by viewModel.aiScanState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.DASHBOARD) }
    var inspectedSession by remember { mutableStateOf<ClassSession?>(null) }
    var editingSession by remember { mutableStateOf<ClassSession?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    var pendingExportContent by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    if (currentTab != AppTab.DASHBOARD) {
        BackHandler { currentTab = AppTab.DASHBOARD }
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val createIcsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/calendar")
    ) { uri ->
        val content = pendingExportContent
        pendingExportContent = null
        if (uri != null && content != null) {
            val saved = GoogleCalendarHelper.writeToSafUri(context, uri, content)
            viewModel.showStatusMessage(
                if (saved) "Saved .ics file!" else "Failed to save .ics file."
            )
        }
    }

    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val content = pendingExportContent
        pendingExportContent = null
        if (uri != null && content != null) {
            val saved = GoogleCalendarHelper.writeToSafUri(context, uri, content)
            viewModel.showStatusMessage(
                if (saved) "Saved JSON routine backup!" else "Failed to save JSON backup."
            )
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                        decoder.isMutableRequired = true
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                viewModel.scanRoutineScreenshot(bitmap)
            } catch (e: Exception) {
                viewModel.showStatusMessage("Could not read image: ${e.localizedMessage}")
            }
        }
    }

    fun launchGoogleCalendar() {
        when (GoogleCalendarHelper.openGoogleCalendarApp(context)) {
            CalendarLaunchOutcome.OPENED_GOOGLE_CALENDAR_APP -> Unit
            CalendarLaunchOutcome.OPENED_BROWSER_FALLBACK ->
                viewModel.showStatusMessage("Google Calendar app not found — opened Google Calendar in browser.")
            CalendarLaunchOutcome.OPENED_SYSTEM_CALENDAR -> Unit
            CalendarLaunchOutcome.FAILED ->
                viewModel.showStatusMessage("Unable to open Google Calendar or a web browser.")
        }
    }

    fun dialPhone(phone: String) {
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
            context.startActivity(intent)
        } catch (_: Exception) {
            viewModel.showStatusMessage("No phone dialer available.")
        }
    }

    fun emailTeacher(email: String) {
        try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email"))
            context.startActivity(intent)
        } catch (_: Exception) {
            viewModel.showStatusMessage("No email app available.")
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "BUFT Routine",
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val state = dashboardUiState) {
                        is UiState.Loading -> {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "Syncing BUFT timetable...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        is UiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Button(onClick = { viewModel.resetToDefaultBuftRoutine() }) {
                                    Text("Reload Routine")
                                }
                            }
                        }

                        is UiState.Success -> {
                            val data = state.data
                            when (currentTab) {
                                AppTab.DASHBOARD -> DashboardScreen(
                                    data = data,
                                    onClassSelected = { inspectedSession = it },
                                    onOpenGoogleCalendar = { launchGoogleCalendar() },
                                    onSyncAllToCalendar = {
                                        val ics = IcsGenerator.generateIcs(data.sessions, data.settings)
                                        val ok = GoogleCalendarHelper.importIcsInGoogleCalendar(context, ics)
                                        if (!ok) {
                                            viewModel.showStatusMessage("Could not open .ics importer.")
                                        }
                                    },
                                    onAddClassToCalendar = { session ->
                                        val outcome = GoogleCalendarHelper.addSingleClassToGoogleCalendar(
                                            context,
                                            session,
                                            data.settings,
                                        )
                                        if (outcome == CalendarLaunchOutcome.OPENED_BROWSER_FALLBACK) {
                                            viewModel.showStatusMessage("Opened Google Calendar web event creator.")
                                        }
                                    },
                                    onOpenNotificationsConfig = { currentTab = AppTab.CALENDAR },
                                    onNavigateToTimetable = { currentTab = AppTab.TIMETABLE },
                                )

                                AppTab.TIMETABLE -> TimetableScreen(
                                    data = data,
                                    onClassSelected = { inspectedSession = it },
                                    onAddClassClicked = {
                                        editingSession = null
                                        showAddDialog = true
                                    },
                                    onQuickAddCalendar = { session ->
                                        GoogleCalendarHelper.addSingleClassToGoogleCalendar(
                                            context,
                                            session,
                                            data.settings,
                                        )
                                    },
                                )

                                AppTab.COURSES -> CoursesDirectoryScreen(
                                    data = data,
                                    onClassSelected = { inspectedSession = it },
                                    onDialTeacher = ::dialPhone,
                                    onEmailTeacher = ::emailTeacher,
                                )

                                AppTab.CALENDAR -> CalendarSyncScreen(
                                    data = data,
                                    aiScanState = aiScanState,
                                    isMutating = isMutating,
                                    userEmail = userEmail,
                                    onOpenGoogleCalendar = { launchGoogleCalendar() },
                                    onImportIcsToGoogleCalendar = {
                                        val ics = IcsGenerator.generateIcs(data.sessions, data.settings)
                                        val ok = GoogleCalendarHelper.importIcsInGoogleCalendar(context, ics)
                                        if (!ok) {
                                            viewModel.showStatusMessage("No calendar importer app found. Try Save .ICS.")
                                        }
                                    },
                                    onDownloadIcs = {
                                        pendingExportContent = IcsGenerator.generateIcs(data.sessions, data.settings)
                                        createIcsLauncher.launch("buft_fall_262_routine.ics")
                                    },
                                    onShareIcs = {
                                        val ics = IcsGenerator.generateIcs(data.sessions, data.settings)
                                        GoogleCalendarHelper.shareTextFile(
                                            context,
                                            ics,
                                            "buft_fall_262_routine.ics",
                                            "text/calendar",
                                        )
                                    },
                                    onExportJson = {
                                        pendingExportContent = IcsGenerator.generateJsonBackup(data.sessions, data.settings)
                                        createJsonLauncher.launch("buft_routine_backup.json")
                                    },
                                    onReminderSelected = { mins ->
                                        viewModel.updateReminderMinutes(mins, data.settings)
                                    },
                                    onSaveSettings = { name, id, sess, prog, rem, start, end ->
                                        viewModel.updateRoutineSettings(name, id, sess, prog, rem, start, end)
                                    },
                                    onPickRoutineScreenshot = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onConfirmScannedRoutine = { extracted ->
                                        viewModel.applyScannedRoutine(extracted, data.settings)
                                    },
                                    onDismissAiScan = { viewModel.dismissAiScan() },
                                    onResetDefaultRoutine = { viewModel.resetToDefaultBuftRoutine() },
                                    onSignOut = {
                                        GoogleAuthHelper.signOut(credentialManager, scope) {
                                            onSignedOut()
                                        }
                                    },
                                )
                            }

                            // Class Detail Bottom Sheet
                            inspectedSession?.let { selected ->
                                ClassDetailBottomSheet(
                                    session = selected,
                                    settings = data.settings,
                                    onDismiss = { inspectedSession = null },
                                    onAddToGoogleCalendar = {
                                        GoogleCalendarHelper.addSingleClassToGoogleCalendar(
                                            context,
                                            selected,
                                            data.settings,
                                        )
                                    },
                                    onEdit = {
                                        inspectedSession = null
                                        editingSession = selected
                                        showAddDialog = true
                                    },
                                    onDelete = {
                                        inspectedSession = null
                                        viewModel.deleteClassSession(selected)
                                    },
                                    onDialTeacher = ::dialPhone,
                                    onEmailTeacher = ::emailTeacher,
                                )
                            }

                            // Add / Edit Class Dialog
                            if (showAddDialog) {
                                ClassSessionEditorDialog(
                                    initialSession = editingSession,
                                    defaultProgram = data.settings.program,
                                    isSaving = isMutating,
                                    onDismiss = {
                                        showAddDialog = false
                                        editingSession = null
                                    },
                                    onSave = { updated ->
                                        viewModel.saveClassSession(updated) {
                                            showAddDialog = false
                                            editingSession = null
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
