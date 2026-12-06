package com.example.data

import com.example.model.ClassSession
import com.example.model.RoutineSettings
import com.example.model.Weekday

object BuftDefaultRoutine {

    const val DEFAULT_STUDENT_NAME = "Md Salman Shadik Siam"
    const val DEFAULT_STUDENT_ID = "242-005-111"
    const val DEFAULT_SESSION_NAME = "2026, Fall - 262"
    const val DEFAULT_PROGRAM = "AMM"
    const val DEFAULT_REMINDER_MINUTES = 15L
    const val DEFAULT_START_DATE = "2026-12-06"
    const val DEFAULT_END_DATE = "2027-02-28"
    const val DEFAULT_TIMEZONE = "Asia/Dhaka"

    fun defaultSettings(userId: String): RoutineSettings = RoutineSettings(
        id = "routine_config",
        userId = userId,
        studentName = DEFAULT_STUDENT_NAME,
        studentId = DEFAULT_STUDENT_ID,
        sessionName = DEFAULT_SESSION_NAME,
        program = DEFAULT_PROGRAM,
        reminderMinutes = DEFAULT_REMINDER_MINUTES,
        recurrenceStartDate = DEFAULT_START_DATE,
        recurrenceEndDate = DEFAULT_END_DATE,
        timezoneId = DEFAULT_TIMEZONE,
        seededDefault = true,
    )

    fun colorIndexForCourse(courseCode: String): Long {
        return when (courseCode.trim().uppercase()) {
            "BUS02123105" -> 0L
            "PSY03123105" -> 1L
            "AMM07233103" -> 2L
            "BUS04133101" -> 3L
            "AMM07233101" -> 4L
            "BUS04133103" -> 5L
            "AMM07233102" -> 7L
            else -> ((courseCode.hashCode() and 0x7FFFFFFF) % 8).toLong()
        }
    }

    /**
     * Exact verified 7-course, 13-session BUFT 2026 Fall - 262 timetable
     * extracted from UCAM Class Routine Report for Student 242-005-111.
     */
    fun defaultSessions(userId: String): List<ClassSession> = listOf(
        // SUNDAY
        ClassSession(
            id = "sun_bus02123105_0900",
            userId = userId,
            courseCode = "BUS02123105",
            courseTitle = "Fashion Marketing",
            teacherInitials = "SRY",
            teacherName = "Susmita Roy Prianka",
            teacherPhone = "01748242037",
            teacherEmail = "susmita.roy@buft.edu.bd",
            dayOfWeek = Weekday.SUN.code,
            startMinuteOfDay = 9 * 60L,
            endMinuteOfDay = 10 * 60L + 29L,
            room = "304",
            section = "AMM_242_1",
            program = "AMM",
            colorIndex = 0L,
        ),
        ClassSession(
            id = "sun_psy03123105_1030",
            userId = userId,
            courseCode = "PSY03123105",
            courseTitle = "Industrial Psychology",
            teacherInitials = "TIM",
            teacherName = "Tauhidul Islam",
            teacherPhone = "01863347097",
            teacherEmail = "tauhidul@buft.edu.bd",
            dayOfWeek = Weekday.SUN.code,
            startMinuteOfDay = 10 * 60L + 30L,
            endMinuteOfDay = 11 * 60L + 59L,
            room = "309",
            section = "AMM_242_1",
            program = "AMM",
            colorIndex = 1L,
        ),
        ClassSession(
            id = "sun_amm07233103_1200",
            userId = userId,
            courseCode = "AMM07233103",
            courseTitle = "Special Fabrics",
            teacherInitials = "ZI",
            teacherName = "Zahidul Islam",
            teacherPhone = "01551117557",
            teacherEmail = "zahidul@buft.edu.bd",
            dayOfWeek = Weekday.SUN.code,
            startMinuteOfDay = 12 * 60L,
            endMinuteOfDay = 13 * 60L + 29L,
            room = "309",
            section = "AMM_242_1",
            program = "AMM",
            colorIndex = 2L,
        ),

        // MONDAY
        ClassSession(
            id = "mon_bus04133101_0900",
            userId = userId,
            courseCode = "BUS04133101",
            courseTitle = "International Business",
            teacherInitials = "MAT",
            teacherName = "Mahbub Alam Tiron",
            teacherPhone = "01712600802",
            teacherEmail = "tiron@buft.edu.bd",
            dayOfWeek = Weekday.MON.code,
            startMinuteOfDay = 9 * 60L,
            endMinuteOfDay = 10 * 60L + 29L,
            room = "308",
            section = "AMM_242_1",
            program = "AMM",
            colorIndex = 3L,
        ),
        ClassSession(
            id = "mon_psy03123105_1030",
            userId = userId,
            courseCode = "PSY03123105",
            courseTitle = "Industrial Psychology",
            teacherInitials = "TIM",
            teacherName = "Tauhidul Islam",
            teacherPhone = "01863347097",
            teacherEmail = "tauhidul@buft.edu.bd",
            dayOfWeek = Weekday.MON.code,
            startMinuteOfDay = 10 * 60L + 30L,
            endMinuteOfDay = 11 * 60L + 59L,
            room = "303",
            section = "AMM_242_1",
            program = "AMM",
            colorIndex = 1L,
        ),
        ClassSession(
            id = "mon_amm07233103_1200",
            userId = userId,
            courseCode = "AMM07233103",
            courseTitle = "Special Fabrics",
            teacherInitials = "ZI",
            teacherName = "Zahidul Islam",
            teacherPhone = "01551117557",
            teacherEmail = "zahidul@buft.edu.bd",
            dayOfWeek = Weekday.MON.code,
            startMinuteOfDay = 12 * 60L,
            endMinuteOfDay = 13 * 60L + 29L,
            room = "304",
            section = "AMM_242_1",
            program = "AMM",
            colorIndex = 2L,
        ),
        ClassSession(
            id = "mon_amm07233101_1400",
            userId = userId,
            courseCode = "AMM07233101",
            courseTitle = "Total Quality Control Management (Apparel)",
            teacherInitials = "RIM",
            teacherName = "Md. Rafiqul Islam Manik",
            teacherPhone = "01673771494",
            teacherEmail = "rafiqulislam@buft.edu.bd",
            dayOfWeek = Weekday.MON.code,
            startMinuteOfDay = 14 * 60L,
            endMinuteOfDay = 15 * 60L + 29L,
            room = "408",
            section = "AMM_242_1",
            program = "AMM",
            colorIndex = 4L,
        ),

        // TUESDAY
        ClassSession(
            id = "tue_bus02123105_0900",
            userId = userId,
            courseCode = "BUS02123105",
            courseTitle = "Fashion Marketing",
            teacherInitials = "SRY",
            teacherName = "Susmita Roy Prianka",
            teacherPhone = "01748242037",
            teacherEmail = "susmita.roy@buft.edu.bd",
            dayOfWeek = Weekday.TUE.code,
            startMinuteOfDay = 9 * 60L,
            endMinuteOfDay = 10 * 60L + 29L,
            room = "409",
            section = "AMM_242_1",
            program = "AMM",
            colorIndex = 0L,
        ),
        ClassSession(
            id = "tue_bus04133103_1030",
            userId = userId,
            courseCode = "BUS04133103",
            courseTitle = "Business Communication",
            teacherInitials = "NBH",
            teacherName = "Nashid Bintey Hayder",
            teacherPhone = "01614200322",
            teacherEmail = "nashid@buft.edu.bd",
            dayOfWeek = Weekday.TUE.code,
            startMinuteOfDay = 10 * 60L + 30L,
            endMinuteOfDay = 11 * 60L + 59L,
            room = "309",
            section = "AMM_242_1",
            program = "AMM",
            colorIndex = 5L,
        ),
        ClassSession(
            id = "tue_amm07233102_1200",
            userId = userId,
            courseCode = "AMM07233102",
            courseTitle = "Sewing Machine Attachment Lab",
            teacherInitials = "RAS",
            teacherName = "Rakibul Islam Shifat",
            teacherPhone = "01722866045",
            teacherEmail = "shifat@buft.edu.bd",
            dayOfWeek = Weekday.TUE.code,
            startMinuteOfDay = 12 * 60L,
            endMinuteOfDay = 13 * 60L + 29L,
            room = "904",
            section = "AMM_242_1A",
            program = "AMM",
            colorIndex = 7L,
        ),
        ClassSession(
            id = "tue_amm07233101_1400",
            userId = userId,
            courseCode = "AMM07233101",
            courseTitle = "Total Quality Control Management (Apparel)",
            teacherInitials = "RIM",
            teacherName = "Md. Rafiqul Islam Manik",
            teacherPhone = "01673771494",
            teacherEmail = "rafiqulislam@buft.edu.bd",
            dayOfWeek = Weekday.TUE.code,
            startMinuteOfDay = 14 * 60L,
            endMinuteOfDay = 15 * 60L + 29L,
            room = "408",
            section = "AMM_242_1",
            program = "AMM",
            colorIndex = 4L,
        ),

        // WEDNESDAY
        ClassSession(
            id = "wed_bus04133101_0900",
            userId = userId,
            courseCode = "BUS04133101",
            courseTitle = "International Business",
            teacherInitials = "MAT",
            teacherName = "Mahbub Alam Tiron",
            teacherPhone = "01712600802",
            teacherEmail = "tiron@buft.edu.bd",
            dayOfWeek = Weekday.WED.code,
            startMinuteOfDay = 9 * 60L,
            endMinuteOfDay = 10 * 60L + 29L,
            room = "308",
            section = "AMM_242_1",
            program = "AMM",
            colorIndex = 3L,
        ),
        ClassSession(
            id = "wed_bus04133103_1030",
            userId = userId,
            courseCode = "BUS04133103",
            courseTitle = "Business Communication",
            teacherInitials = "NBH",
            teacherName = "Nashid Bintey Hayder",
            teacherPhone = "01614200322",
            teacherEmail = "nashid@buft.edu.bd",
            dayOfWeek = Weekday.WED.code,
            startMinuteOfDay = 10 * 60L + 30L,
            endMinuteOfDay = 11 * 60L + 59L,
            room = "304",
            section = "AMM_242_1",
            program = "AMM",
            colorIndex = 5L,
        ),
    )
}
