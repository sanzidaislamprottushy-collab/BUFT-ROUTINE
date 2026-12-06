package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ExtractedRoutineResult
import com.example.ai.RoutineImageExtractor
import com.example.data.BuftDefaultRoutine
import com.example.data.RoutineRepository
import com.example.model.ClassSession
import com.example.model.CourseSummary
import com.example.model.NextClassInfo
import com.example.model.RoutineSettings
import com.example.model.UiState
import com.example.model.UpcomingNotificationItem
import com.example.model.Weekday
import com.example.util.DhakaTimeUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RoutineDashboardData(
    val settings: RoutineSettings,
    val sessions: List<ClassSession>,
    val todayWeekday: Weekday,
    val todayClasses: List<ClassSession>,
    val nextClass: NextClassInfo?,
    val upcomingNotifications: List<UpcomingNotificationItem>,
    val courses: List<CourseSummary>,
    val nowMillis: Long,
)

class RoutineViewModel(
    private val repository: RoutineRepository,
    val currentUserId: String,
) : ViewModel() {

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _aiScanState = MutableStateFlow<UiState<ExtractedRoutineResult>?>(null)
    val aiScanState: StateFlow<UiState<ExtractedRoutineResult>?> = _aiScanState.asStateFlow()

    private val settingsState: StateFlow<UiState<RoutineSettings>> =
        repository.observeSettings(currentUserId)
            .map<RoutineSettings?, UiState<RoutineSettings>> { loaded ->
                UiState.Success(loaded ?: BuftDefaultRoutine.defaultSettings(currentUserId))
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing routine settings", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load routine settings"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private val sessionsState: StateFlow<UiState<List<ClassSession>>> =
        repository.observeSessions(currentUserId)
            .map<List<ClassSession>, UiState<List<ClassSession>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing class sessions", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load timetable"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val dashboardState: StateFlow<UiState<RoutineDashboardData>> = combine(
        settingsState,
        sessionsState,
        tickerFlow,
    ) { settingsUi, sessionsUi, nowMillis ->
        when {
            settingsUi is UiState.Error -> UiState.Error(settingsUi.message)
            sessionsUi is UiState.Error -> UiState.Error(sessionsUi.message)
            settingsUi is UiState.Loading || sessionsUi is UiState.Loading -> UiState.Loading
            settingsUi is UiState.Success && sessionsUi is UiState.Success -> {
                val settings = settingsUi.data
                val sessions = sessionsUi.data
                val today = DhakaTimeUtils.currentWeekday(nowMillis)
                val todayClasses = sessions
                    .filter { it.weekday() == today }
                    .sortedBy { it.startMinuteOfDay }
                val nextClass = DhakaTimeUtils.findNextClass(sessions, nowMillis)
                val notifications = DhakaTimeUtils.upcomingNotifications(
                    sessions = sessions,
                    reminderMinutes = settings.reminderMinutes,
                    nowMillis = nowMillis,
                    limit = 5,
                )
                val courses = sessions
                    .groupBy { it.courseCode }
                    .values
                    .map { group ->
                        val first = group.first()
                        CourseSummary(
                            courseCode = first.courseCode,
                            courseTitle = first.courseTitle,
                            teacherInitials = first.teacherInitials,
                            teacherName = first.teacherName,
                            teacherPhone = first.teacherPhone,
                            teacherEmail = first.teacherEmail,
                            section = first.section,
                            program = first.program,
                            colorIndex = first.colorIndex.toInt(),
                            sessions = group.sortedWith(
                                compareBy<ClassSession> { it.weekday().sortOrder }
                                    .thenBy { it.startMinuteOfDay }
                            ),
                        )
                    }
                    .sortedBy { it.courseCode }

                UiState.Success(
                    RoutineDashboardData(
                        settings = settings,
                        sessions = sessions,
                        todayWeekday = today,
                        todayClasses = todayClasses,
                        nextClass = nextClass,
                        upcomingNotifications = notifications,
                        courses = courses,
                        nowMillis = nowMillis,
                    )
                )
            }
            else -> UiState.Loading
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
    )

    init {
        viewModelScope.launch {
            val seedResult = repository.ensureDefaultRoutineSeeded(currentUserId)
            seedResult.onFailure { e ->
                _statusMessage.value = "Sync note: ${e.localizedMessage ?: "Could not initialize default routine"}"
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showStatusMessage(message: String) {
        _statusMessage.value = message
    }

    fun saveClassSession(session: ClassSession, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveSession(session.copy(userId = currentUserId))
            _isMutating.value = false
            result.onSuccess {
                _statusMessage.value = if (session.id.isBlank()) {
                    "Added ${session.courseCode} to timetable"
                } else {
                    "Updated ${session.courseCode}"
                }
                onSuccess()
            }.onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Failed to save class"
            }
        }
    }

    fun deleteClassSession(session: ClassSession, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteSession(session.id)
            _isMutating.value = false
            result.onSuccess {
                _statusMessage.value = "Removed ${session.courseCode} (${session.weekday().shortLabel})"
                onSuccess()
            }.onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Failed to remove class"
            }
        }
    }

    fun updateReminderMinutes(minutes: Long, currentSettings: RoutineSettings) {
        updateRoutineSettings(
            studentName = currentSettings.studentName,
            studentId = currentSettings.studentId,
            sessionName = currentSettings.sessionName,
            program = currentSettings.program,
            reminderMinutes = minutes,
            recurrenceStartDate = currentSettings.recurrenceStartDate,
            recurrenceEndDate = currentSettings.recurrenceEndDate,
        )
    }

    fun updateRoutineSettings(
        studentName: String,
        studentId: String,
        sessionName: String,
        program: String,
        reminderMinutes: Long,
        recurrenceStartDate: String,
        recurrenceEndDate: String,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateSettings(
                studentName = studentName,
                studentId = studentId,
                sessionName = sessionName,
                program = program,
                reminderMinutes = reminderMinutes,
                recurrenceStartDate = recurrenceStartDate,
                recurrenceEndDate = recurrenceEndDate,
            )
            _isMutating.value = false
            result.onSuccess {
                _statusMessage.value = "Saved routine & reminder settings ($reminderMinutes min)"
                onSuccess()
            }.onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Failed to save settings"
            }
        }
    }

    fun scanRoutineScreenshot(bitmap: Bitmap) {
        viewModelScope.launch {
            _aiScanState.value = UiState.Loading
            try {
                val extracted = RoutineImageExtractor.extractFromBitmap(bitmap, currentUserId)
                _aiScanState.value = UiState.Success(extracted)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Routine screenshot extraction failed", e)
                _aiScanState.value = UiState.Error(
                    e.localizedMessage ?: "Could not extract timetable from image."
                )
            }
        }
    }

    fun dismissAiScan() {
        _aiScanState.value = null
    }

    fun applyScannedRoutine(
        extracted: ExtractedRoutineResult,
        currentSettings: RoutineSettings,
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val updatedSettings = currentSettings.copy(
                studentName = extracted.studentName.ifBlank { currentSettings.studentName },
                studentId = extracted.studentId.ifBlank { currentSettings.studentId },
                sessionName = extracted.sessionName.ifBlank { currentSettings.sessionName },
                program = extracted.program.ifBlank { currentSettings.program },
            )
            val result = repository.replaceRoutine(extracted.sessions, updatedSettings)
            _isMutating.value = false
            result.onSuccess {
                _aiScanState.value = null
                _statusMessage.value = "Imported ${extracted.sessions.size} classes from screenshot!"
            }.onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Failed to save scanned routine"
            }
        }
    }

    fun resetToDefaultBuftRoutine() {
        viewModelScope.launch {
            _isMutating.value = true
            val defaults = BuftDefaultRoutine.defaultSettings(currentUserId)
            val sessions = BuftDefaultRoutine.defaultSessions(currentUserId)
            val result = repository.replaceRoutine(sessions, defaults)
            _isMutating.value = false
            result.onSuccess {
                _statusMessage.value = "Restored official BUFT Fall-262 routine (13 classes)"
            }.onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Failed to restore default routine"
            }
        }
    }

    private companion object {
        const val TAG = "RoutineVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
