package com.example.util

import com.example.model.ClassOccurrenceStatus
import com.example.model.ClassSession
import com.example.model.NextClassInfo
import com.example.model.UpcomingNotificationItem
import com.example.model.Weekday
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DhakaTimeUtils {

    val DHAKA_TZ: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

    fun nowDhakaCalendar(nowMillis: Long = System.currentTimeMillis()): Calendar {
        return Calendar.getInstance(DHAKA_TZ).apply { timeInMillis = nowMillis }
    }

    fun currentWeekday(nowMillis: Long = System.currentTimeMillis()): Weekday {
        val cal = nowDhakaCalendar(nowMillis)
        return Weekday.fromCalendarDay(cal.get(Calendar.DAY_OF_WEEK))
    }

    fun formatMinuteOfDay(minuteOfDay: Long): String {
        val clamped = minuteOfDay.coerceIn(0L, 1440L).toInt()
        val hour24 = (clamped / 60) % 24
        val min = clamped % 60
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, min, amPm)
    }

    fun formatTimeRange(startMinute: Long, endMinute: Long): String =
        "${formatMinuteOfDay(startMinute)} – ${formatMinuteOfDay(endMinute)}"

    fun formatDateTimeDhaka(millis: Long): String {
        val fmt = SimpleDateFormat("EEE, dd MMM • h:mm a", Locale.US).apply {
            timeZone = DHAKA_TZ
        }
        return fmt.format(Date(millis))
    }

    fun formatTodayHeader(nowMillis: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.US).apply {
            timeZone = DHAKA_TZ
        }
        return fmt.format(Date(nowMillis))
    }

    fun formatCountdown(millisRemaining: Long): String {
        val totalSeconds = (millisRemaining / 1000L).coerceAtLeast(0L)
        val days = totalSeconds / 86400L
        val hours = (totalSeconds % 86400L) / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            days > 0 -> String.format(Locale.US, "%dd %02dh %02dm", days, hours, minutes)
            hours > 0 -> String.format(Locale.US, "%02dh %02dm %02ds", hours, minutes, seconds)
            else -> String.format(Locale.US, "%02dm %02ds", minutes, seconds)
        }
    }

    /**
     * Parses YYYY-MM-DD in Asia/Dhaka at 00:00:00.
     */
    fun parseIsoDateStartMillis(isoDate: String): Calendar? {
        val parts = isoDate.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return Calendar.getInstance(DHAKA_TZ).apply {
            clear()
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m - 1)
            set(Calendar.DAY_OF_MONTH, d)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun firstOccurrenceStartMillis(
        session: ClassSession,
        recurrenceStartDate: String,
    ): Calendar {
        val base = parseIsoDateStartMillis(recurrenceStartDate) ?: nowDhakaCalendar()
        val targetDay = session.weekday().calendarDay
        var guard = 0
        while (base.get(Calendar.DAY_OF_WEEK) != targetDay && guard < 7) {
            base.add(Calendar.DAY_OF_MONTH, 1)
            guard++
        }
        val startMin = session.startMinuteOfDay.toInt()
        base.set(Calendar.HOUR_OF_DAY, startMin / 60)
        base.set(Calendar.MINUTE, startMin % 60)
        base.set(Calendar.SECOND, 0)
        base.set(Calendar.MILLISECOND, 0)
        return base
    }

    fun findNextClass(
        sessions: List<ClassSession>,
        nowMillis: Long = System.currentTimeMillis(),
    ): NextClassInfo? {
        if (sessions.isEmpty()) return null
        val nowCal = nowDhakaCalendar(nowMillis)
        val todayOrder = currentWeekday(nowMillis).sortOrder
        val currentMinute = nowCal.get(Calendar.HOUR_OF_DAY) * 60L + nowCal.get(Calendar.MINUTE)

        // 1. Check if any class is currently in progress right now
        val inProgress = sessions
            .filter {
                it.weekday().sortOrder == todayOrder &&
                    currentMinute in it.startMinuteOfDay..it.endMinuteOfDay
            }
            .minByOrNull { it.startMinuteOfDay }

        if (inProgress != null) {
            val startCal = (nowCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, (inProgress.startMinuteOfDay / 60).toInt())
                set(Calendar.MINUTE, (inProgress.startMinuteOfDay % 60).toInt())
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endCal = (nowCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, (inProgress.endMinuteOfDay / 60).toInt())
                set(Calendar.MINUTE, (inProgress.endMinuteOfDay % 60).toInt())
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return NextClassInfo(
                session = inProgress,
                status = ClassOccurrenceStatus.IN_PROGRESS,
                occurrenceStartMillis = startCal.timeInMillis,
                occurrenceEndMillis = endCal.timeInMillis,
                millisRemaining = (endCal.timeInMillis - nowMillis).coerceAtLeast(0L),
                dayLabel = "Now • Today",
            )
        }

        // 2. Otherwise find the earliest upcoming occurrence in the next 7 days
        var best: NextClassInfo? = null
        for (session in sessions) {
            val targetOrder = session.weekday().sortOrder
            var dayDelta = (targetOrder - todayOrder + 7) % 7
            if (dayDelta == 0 && session.startMinuteOfDay <= currentMinute) {
                dayDelta = 7
            }
            val occStart = (nowCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, dayDelta)
                set(Calendar.HOUR_OF_DAY, (session.startMinuteOfDay / 60).toInt())
                set(Calendar.MINUTE, (session.startMinuteOfDay % 60).toInt())
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val occEnd = (occStart.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, (session.endMinuteOfDay / 60).toInt())
                set(Calendar.MINUTE, (session.endMinuteOfDay % 60).toInt())
            }
            val remaining = occStart.timeInMillis - nowMillis
            if (best == null || remaining < best.millisRemaining) {
                val label = when (dayDelta) {
                    0 -> "Today"
                    1 -> "Tomorrow"
                    else -> session.weekday().fullLabel
                }
                best = NextClassInfo(
                    session = session,
                    status = ClassOccurrenceStatus.UPCOMING,
                    occurrenceStartMillis = occStart.timeInMillis,
                    occurrenceEndMillis = occEnd.timeInMillis,
                    millisRemaining = remaining.coerceAtLeast(0L),
                    dayLabel = label,
                )
            }
        }
        return best
    }

    fun upcomingNotifications(
        sessions: List<ClassSession>,
        reminderMinutes: Long,
        nowMillis: Long = System.currentTimeMillis(),
        limit: Int = 5,
    ): List<UpcomingNotificationItem> {
        if (sessions.isEmpty()) return emptyList()
        val nowCal = nowDhakaCalendar(nowMillis)
        val todayOrder = currentWeekday(nowMillis).sortOrder
        val items = mutableListOf<UpcomingNotificationItem>()

        for (session in sessions) {
            val targetOrder = session.weekday().sortOrder
            for (weekOffset in 0..1) {
                val dayDelta = ((targetOrder - todayOrder + 7) % 7) + (weekOffset * 7)
                val classStart = (nowCal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_MONTH, dayDelta)
                    set(Calendar.HOUR_OF_DAY, (session.startMinuteOfDay / 60).toInt())
                    set(Calendar.MINUTE, (session.startMinuteOfDay % 60).toInt())
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val triggerMillis = classStart.timeInMillis - reminderMinutes * 60_000L
                if (triggerMillis >= nowMillis) {
                    val label = when (dayDelta) {
                        0 -> "Today"
                        1 -> "Tomorrow"
                        else -> session.weekday().shortLabel
                    }
                    items.add(
                        UpcomingNotificationItem(
                            session = session,
                            triggerTimeMillis = triggerMillis,
                            classStartMillis = classStart.timeInMillis,
                            dayLabel = label,
                            reminderMinutes = reminderMinutes,
                        )
                    )
                    break
                }
            }
        }
        return items.sortedBy { it.triggerTimeMillis }.take(limit)
    }
}
