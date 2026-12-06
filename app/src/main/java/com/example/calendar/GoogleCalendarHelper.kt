package com.example.calendar

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.core.content.FileProvider
import com.example.model.ClassSession
import com.example.model.RoutineSettings
import com.example.util.DhakaTimeUtils
import java.io.File
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class CalendarLaunchOutcome {
    OPENED_GOOGLE_CALENDAR_APP,
    OPENED_BROWSER_FALLBACK,
    OPENED_SYSTEM_CALENDAR,
    FAILED,
}

object GoogleCalendarHelper {

    private const val GOOGLE_CALENDAR_PACKAGE = "com.google.android.calendar"
    private const val GOOGLE_CALENDAR_WEB_URL = "https://calendar.google.com/calendar/r"

    /**
     * Attempts to launch the Google Calendar Android app directly using Calendar URI / package launch,
     * falling back automatically to https://calendar.google.com in the browser if unavailable.
     */
    fun openGoogleCalendarApp(context: Context): CalendarLaunchOutcome {
        val nowMillis = System.currentTimeMillis()
        val calendarTimeUri = Uri.parse("content://com.android.calendar/time/$nowMillis")

        // 1. Try targeted Google Calendar app View intent (opens right on today's schedule)
        val targetedIntent = Intent(Intent.ACTION_VIEW, calendarTimeUri).apply {
            setPackage(GOOGLE_CALENDAR_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (targetedIntent.resolveActivity(context.packageManager) != null) {
            try {
                context.startActivity(targetedIntent)
                return CalendarLaunchOutcome.OPENED_GOOGLE_CALENDAR_APP
            } catch (_: ActivityNotFoundException) {
            }
        }

        // 2. Try direct Google Calendar package launcher intent
        val launchIntent = context.packageManager.getLaunchIntentForPackage(GOOGLE_CALENDAR_PACKAGE)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(launchIntent)
                return CalendarLaunchOutcome.OPENED_GOOGLE_CALENDAR_APP
            } catch (_: ActivityNotFoundException) {
            }
        }

        // 3. Fallback: Open Google Calendar in the device browser
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(GOOGLE_CALENDAR_WEB_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(browserIntent)
            CalendarLaunchOutcome.OPENED_BROWSER_FALLBACK
        } catch (_: Exception) {
            CalendarLaunchOutcome.FAILED
        }
    }

    /**
     * Launches Google Calendar's event editor pre-populated for a single weekly recurring class,
     * falling back to Google Calendar Web Event Template if no native calendar app is present.
     */
    fun addSingleClassToGoogleCalendar(
        context: Context,
        session: ClassSession,
        settings: RoutineSettings,
    ): CalendarLaunchOutcome {
        val startCal = DhakaTimeUtils.firstOccurrenceStartMillis(session, settings.recurrenceStartDate)
        val durationMin = (session.endMinuteOfDay - session.startMinuteOfDay).coerceAtLeast(15L)
        val endCal = (startCal.clone() as Calendar).apply {
            add(Calendar.MINUTE, durationMin.toInt())
        }

        val utcFmt = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val untilCal = (DhakaTimeUtils.parseIsoDateStartMillis(settings.recurrenceEndDate)
            ?: DhakaTimeUtils.parseIsoDateStartMillis("2027-02-28")!!).apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
        }
        val rrule = "FREQ=WEEKLY;BYDAY=${session.weekday().icsCode};UNTIL=${utcFmt.format(untilCal.time)}"

        val title = "${session.courseCode} - ${session.courseTitle}"
        val location = "BUFT Room ${session.room} (${session.section})"
        val description = buildString {
            appendLine("Teacher: ${session.teacherName} (${session.teacherInitials})")
            if (session.teacherPhone.isNotBlank()) appendLine("Phone: ${session.teacherPhone}")
            if (session.teacherEmail.isNotBlank()) appendLine("Email: ${session.teacherEmail}")
            appendLine("Section: ${session.section} • Program: ${session.program}")
            appendLine("Session: ${settings.sessionName}")
            append("Reminder: ${settings.reminderMinutes} min before class")
        }

        val baseInsertIntent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startCal.timeInMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endCal.timeInMillis)
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.EVENT_LOCATION, location)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.Events.RRULE, rrule)
            putExtra(CalendarContract.Events.EVENT_TIMEZONE, "Asia/Dhaka")
            putExtra(CalendarContract.Events.HAS_ALARM, 1)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val googleIntent = Intent(baseInsertIntent).apply {
            setPackage(GOOGLE_CALENDAR_PACKAGE)
        }
        if (googleIntent.resolveActivity(context.packageManager) != null) {
            try {
                context.startActivity(googleIntent)
                return CalendarLaunchOutcome.OPENED_GOOGLE_CALENDAR_APP
            } catch (_: ActivityNotFoundException) {
            }
        }

        if (baseInsertIntent.resolveActivity(context.packageManager) != null) {
            try {
                context.startActivity(baseInsertIntent)
                return CalendarLaunchOutcome.OPENED_SYSTEM_CALENDAR
            } catch (_: ActivityNotFoundException) {
            }
        }

        // Web URL fallback for Google Calendar Add Event
        val webDates = "${utcFmt.format(startCal.time)}/${utcFmt.format(endCal.time)}"
        val webUrl = buildString {
            append("https://calendar.google.com/calendar/render?action=TEMPLATE")
            append("&text=").append(urlEncode(title))
            append("&dates=").append(urlEncode(webDates))
            append("&ctz=").append(urlEncode("Asia/Dhaka"))
            append("&location=").append(urlEncode(location))
            append("&details=").append(urlEncode(description))
            append("&recur=").append(urlEncode("RRULE:$rrule"))
        }
        return try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            CalendarLaunchOutcome.OPENED_BROWSER_FALLBACK
        } catch (_: Exception) {
            CalendarLaunchOutcome.FAILED
        }
    }

    /**
     * Writes an .ics file into cache/exports and opens it directly in Google Calendar (or chooser)
     * so all 13 weekly recurring classes + VALARM reminders import in one flow.
     */
    fun importIcsInGoogleCalendar(
        context: Context,
        icsContent: String,
        fileName: String = "buft_fall_262_routine.ics",
    ): Boolean {
        val uri = writeExportFileAndGetUri(context, icsContent, fileName) ?: return false

        val targeted = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "text/calendar")
            setPackage(GOOGLE_CALENDAR_PACKAGE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (targeted.resolveActivity(context.packageManager) != null) {
            try {
                context.startActivity(targeted)
                return true
            } catch (_: ActivityNotFoundException) {
            }
        }

        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "text/calendar")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            val chooser = Intent.createChooser(viewIntent, "Import BUFT Routine (.ics) into Calendar").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            shareTextFile(context, icsContent, fileName, "text/calendar")
        }
    }

    fun shareTextFile(
        context: Context,
        content: String,
        fileName: String,
        mimeType: String,
    ): Boolean {
        val uri = writeExportFileAndGetUri(context, content, fileName) ?: return false
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "BUFT Class Routine ($fileName)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            val chooser = Intent.createChooser(shareIntent, "Share $fileName").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun writeToSafUri(context: Context, uri: Uri, content: String): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            } != null
        } catch (_: Exception) {
            false
        }
    }

    private fun writeExportFileAndGetUri(
        context: Context,
        content: String,
        fileName: String,
    ): Uri? {
        return try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, fileName)
            file.writeText(content, Charsets.UTF_8)
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun urlEncode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
