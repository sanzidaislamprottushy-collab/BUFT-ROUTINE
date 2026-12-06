package com.example.calendar

import com.example.model.ClassSession
import com.example.model.RoutineSettings
import com.example.util.DhakaTimeUtils
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object IcsGenerator {

    private const val CRLF = "\r\n"

    fun generateIcs(
        sessions: List<ClassSession>,
        settings: RoutineSettings,
    ): String {
        val sb = StringBuilder()
        val localFmt = SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.US).apply {
            timeZone = DhakaTimeUtils.DHAKA_TZ
        }
        val utcFmt = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val dtStamp = utcFmt.format(Date())

        val endCal = DhakaTimeUtils.parseIsoDateStartMillis(settings.recurrenceEndDate)
            ?: DhakaTimeUtils.parseIsoDateStartMillis("2027-02-28")!!
        endCal.set(Calendar.HOUR_OF_DAY, 23)
        endCal.set(Calendar.MINUTE, 59)
        endCal.set(Calendar.SECOND, 59)
        val untilUtc = utcFmt.format(endCal.time)

        appendLine(sb, "BEGIN:VCALENDAR")
        appendLine(sb, "VERSION:2.0")
        appendLine(sb, "PRODID:-//BUFT//Smart Class Routine//EN")
        appendLine(sb, "CALSCALE:GREGORIAN")
        appendLine(sb, "METHOD:PUBLISH")
        appendLine(sb, "X-WR-CALNAME:BUFT Routine (${escapeText(settings.sessionName)})")
        appendLine(sb, "X-WR-TIMEZONE:Asia/Dhaka")

        // Standard RFC 5545 VTIMEZONE block for Asia/Dhaka (UTC+06:00, no DST)
        appendLine(sb, "BEGIN:VTIMEZONE")
        appendLine(sb, "TZID:Asia/Dhaka")
        appendLine(sb, "X-LIC-LOCATION:Asia/Dhaka")
        appendLine(sb, "BEGIN:STANDARD")
        appendLine(sb, "TZOFFSETFROM:+0600")
        appendLine(sb, "TZOFFSETTO:+0600")
        appendLine(sb, "TZNAME:+06")
        appendLine(sb, "DTSTART:19700101T000000")
        appendLine(sb, "END:STANDARD")
        appendLine(sb, "END:VTIMEZONE")

        sessions.forEachIndexed { index, session ->
            val startCal = DhakaTimeUtils.firstOccurrenceStartMillis(
                session = session,
                recurrenceStartDate = settings.recurrenceStartDate,
            )
            val durationMinutes = (session.endMinuteOfDay - session.startMinuteOfDay).coerceAtLeast(15L)
            val endClassCal = (startCal.clone() as Calendar).apply {
                add(Calendar.MINUTE, durationMinutes.toInt())
            }

            val uid = "buft-${session.courseCode.lowercase()}-${session.dayOfWeek.lowercase()}-${session.startMinuteOfDay}-$index@buft.edu.bd"
            val summary = "${session.courseCode}: ${session.courseTitle}"
            val location = "BUFT Room ${session.room} (${session.section})"
            val description = buildString {
                append("Course: ${session.courseCode} - ${session.courseTitle}\\n")
                append("Teacher: ${session.teacherName}")
                if (session.teacherInitials.isNotBlank()) append(" (${session.teacherInitials})")
                append("\\n")
                if (session.teacherPhone.isNotBlank()) append("Phone: ${session.teacherPhone}\\n")
                if (session.teacherEmail.isNotBlank()) append("Email: ${session.teacherEmail}\\n")
                append("Room: ${session.room}\\n")
                append("Section: ${session.section} | Program: ${session.program}\\n")
                append("Session: ${settings.sessionName}\\n")
                append("Student: ${settings.studentName} (${settings.studentId})")
            }

            appendLine(sb, "BEGIN:VEVENT")
            appendLine(sb, "UID:${escapeText(uid)}")
            appendLine(sb, "DTSTAMP:$dtStamp")
            appendLine(sb, "DTSTART;TZID=Asia/Dhaka:${localFmt.format(startCal.time)}")
            appendLine(sb, "DTEND;TZID=Asia/Dhaka:${localFmt.format(endClassCal.time)}")
            appendLine(sb, "RRULE:FREQ=WEEKLY;BYDAY=${session.weekday().icsCode};UNTIL=$untilUtc")
            appendLine(sb, "SUMMARY:${escapeText(summary)}")
            appendLine(sb, "LOCATION:${escapeText(location)}")
            appendLine(sb, "DESCRIPTION:$description")
            appendLine(sb, "STATUS:CONFIRMED")
            appendLine(sb, "TRANSP:OPAQUE")

            val reminderMin = settings.reminderMinutes.coerceIn(0L, 180L)
            if (reminderMin > 0L) {
                appendLine(sb, "BEGIN:VALARM")
                appendLine(sb, "ACTION:DISPLAY")
                appendLine(sb, "TRIGGER:-PT${reminderMin}M")
                appendLine(sb, "DESCRIPTION:${escapeText("${session.courseCode} starts in $reminderMin min in Room ${session.room}")}")
                appendLine(sb, "END:VALARM")
            }
            appendLine(sb, "END:VEVENT")
        }

        appendLine(sb, "END:VCALENDAR")
        return sb.toString()
    }

    fun generateJsonBackup(
        sessions: List<ClassSession>,
        settings: RoutineSettings,
    ): String {
        val root = JSONObject().apply {
            put("university", "BGMEA University of Fashion & Technology (BUFT)")
            put("studentName", settings.studentName)
            put("studentId", settings.studentId)
            put("sessionName", settings.sessionName)
            put("program", settings.program)
            put("timezone", settings.timezoneId)
            put("reminderMinutes", settings.reminderMinutes)
            put("recurrenceStartDate", settings.recurrenceStartDate)
            put("recurrenceEndDate", settings.recurrenceEndDate)
            val arr = JSONArray()
            sessions.forEach { s ->
                arr.put(
                    JSONObject().apply {
                        put("courseCode", s.courseCode)
                        put("courseTitle", s.courseTitle)
                        put("teacherInitials", s.teacherInitials)
                        put("teacherName", s.teacherName)
                        put("teacherPhone", s.teacherPhone)
                        put("teacherEmail", s.teacherEmail)
                        put("dayOfWeek", s.dayOfWeek)
                        put("startTime", DhakaTimeUtils.formatMinuteOfDay(s.startMinuteOfDay))
                        put("endTime", DhakaTimeUtils.formatMinuteOfDay(s.endMinuteOfDay))
                        put("room", s.room)
                        put("section", s.section)
                        put("program", s.program)
                    }
                )
            }
            put("classes", arr)
        }
        return root.toString(2)
    }

    private fun escapeText(input: String): String {
        return input
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
    }

    private fun appendLine(sb: StringBuilder, line: String) {
        // Fold lines > 74 chars per RFC 5545
        if (line.length <= 74) {
            sb.append(line).append(CRLF)
        } else {
            var idx = 0
            var first = true
            while (idx < line.length) {
                val maxChunk = if (first) 74 else 73
                val end = (idx + maxChunk).coerceAtMost(line.length)
                if (!first) sb.append(" ")
                sb.append(line.substring(idx, end)).append(CRLF)
                idx = end
                first = false
            }
        }
    }
}
