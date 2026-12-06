package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar

enum class Weekday(
    val code: String,
    val shortLabel: String,
    val fullLabel: String,
    val icsCode: String,
    val calendarDay: Int,
    val sortOrder: Int,
) {
    SUN("SUN", "Sun", "Sunday", "SU", Calendar.SUNDAY, 0),
    MON("MON", "Mon", "Monday", "MO", Calendar.MONDAY, 1),
    TUE("TUE", "Tue", "Tuesday", "TU", Calendar.TUESDAY, 2),
    WED("WED", "Wed", "Wednesday", "WE", Calendar.WEDNESDAY, 3),
    THU("THU", "Thu", "Thursday", "TH", Calendar.THURSDAY, 4),
    FRI("FRI", "Fri", "Friday", "FR", Calendar.FRIDAY, 5),
    SAT("SAT", "Sat", "Saturday", "SA", Calendar.SATURDAY, 6);

    companion object {
        fun fromCode(raw: String): Weekday {
            val normalized = raw.trim().uppercase()
            return entries.firstOrNull {
                it.code == normalized ||
                    it.shortLabel.uppercase() == normalized ||
                    it.fullLabel.uppercase() == normalized
            } ?: SUN
        }

        fun fromCalendarDay(day: Int): Weekday =
            entries.firstOrNull { it.calendarDay == day } ?: SUN
    }
}

@Keep
@IgnoreExtraProperties
data class RoutineSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "Md Salman Shadik Siam",
    val studentId: String = "242-005-111",
    val sessionName: String = "2026, Fall - 262",
    val program: String = "AMM",
    val reminderMinutes: Long = 15L,
    val recurrenceStartDate: String = "2026-12-06",
    val recurrenceEndDate: String = "2027-02-28",
    val timezoneId: String = "Asia/Dhaka",
    val seededDefault: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ClassSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseCode: String = "",
    val courseTitle: String = "",
    val teacherInitials: String = "",
    val teacherName: String = "",
    val teacherPhone: String = "",
    val teacherEmail: String = "",
    val dayOfWeek: String = Weekday.SUN.code,
    val startMinuteOfDay: Long = 540L,
    val endMinuteOfDay: Long = 629L,
    val room: String = "",
    val section: String = "",
    val program: String = "",
    val colorIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun weekday(): Weekday = Weekday.fromCode(dayOfWeek)
}

@Keep
data class CourseSummary(
    val courseCode: String,
    val courseTitle: String,
    val teacherInitials: String,
    val teacherName: String,
    val teacherPhone: String,
    val teacherEmail: String,
    val section: String,
    val program: String,
    val colorIndex: Int,
    val sessions: List<ClassSession>,
)

enum class ClassOccurrenceStatus {
    IN_PROGRESS,
    UPCOMING,
}

data class NextClassInfo(
    val session: ClassSession,
    val status: ClassOccurrenceStatus,
    val occurrenceStartMillis: Long,
    val occurrenceEndMillis: Long,
    val millisRemaining: Long,
    val dayLabel: String,
)

data class UpcomingNotificationItem(
    val session: ClassSession,
    val triggerTimeMillis: Long,
    val classStartMillis: Long,
    val dayLabel: String,
    val reminderMinutes: Long,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
