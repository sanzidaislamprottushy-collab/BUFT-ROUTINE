package com.example

import com.example.calendar.IcsGenerator
import com.example.data.BuftDefaultRoutine
import com.example.util.DhakaTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineCoreUnitTest {

    @Test
    fun defaultRoutine_has7CoursesAnd13Sessions() {
        val sessions = BuftDefaultRoutine.defaultSessions("test_uid")
        assertEquals(13, sessions.size)
        assertEquals(7, sessions.map { it.courseCode }.distinct().size)
    }

    @Test
    fun icsGenerator_producesValidDhakaRecurringEventsWithValarm() {
        val settings = BuftDefaultRoutine.defaultSettings("test_uid")
        val sessions = BuftDefaultRoutine.defaultSessions("test_uid")
        val ics = IcsGenerator.generateIcs(sessions, settings)

        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("TZID:Asia/Dhaka"))
        assertTrue(ics.contains("UNTIL=20270228T175959Z"))
        assertTrue(ics.contains("TRIGGER:-PT15M"))
        assertEquals(13, Regex("BEGIN:VEVENT").findAll(ics).count())
        assertEquals(13, Regex("BEGIN:VALARM").findAll(ics).count())
        assertTrue(ics.contains("BUS02123105"))
        assertTrue(ics.contains("AMM07233102"))
    }

    @Test
    fun dhakaTimeUtils_formatsExactMinutes() {
        assertEquals("9:00 AM", DhakaTimeUtils.formatMinuteOfDay(540))
        assertEquals("10:29 AM", DhakaTimeUtils.formatMinuteOfDay(629))
        assertEquals("12:00 PM", DhakaTimeUtils.formatMinuteOfDay(720))
        assertEquals("2:00 PM", DhakaTimeUtils.formatMinuteOfDay(840))
        assertEquals("3:29 PM", DhakaTimeUtils.formatMinuteOfDay(929))
    }
}
