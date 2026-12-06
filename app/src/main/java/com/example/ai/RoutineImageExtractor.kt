package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.BuftDefaultRoutine
import com.example.model.ClassSession
import com.example.model.Weekday
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class ExtractedRoutineResult(
    val studentName: String,
    val studentId: String,
    val sessionName: String,
    val program: String,
    val sessions: List<ClassSession>,
)

object RoutineImageExtractor {

    private const val TAG = "RoutineImageExtractor"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded",
    )

    private val routineSchema = Schema.obj(
        properties = mapOf(
            "studentName" to Schema.string(description = "Student full name if visible, else empty string"),
            "studentId" to Schema.string(description = "Student ID if visible, else empty string"),
            "sessionName" to Schema.string(description = "Academic session/semester name if visible"),
            "program" to Schema.string(description = "Program code if visible"),
            "classes" to Schema.array(
                description = "All weekly class rows extracted from the routine table",
                items = Schema.obj(
                    properties = mapOf(
                        "courseCode" to Schema.string(description = "Course code without line breaks"),
                        "courseTitle" to Schema.string(description = "Full course title"),
                        "teacherInitials" to Schema.string(description = "Teacher code prefix before underscore if present, else empty"),
                        "teacherName" to Schema.string(description = "Teacher full name"),
                        "teacherPhone" to Schema.string(description = "Teacher phone number if shown, else empty"),
                        "teacherEmail" to Schema.string(description = "Teacher email if shown, else empty"),
                        "dayOfWeek" to Schema.enumeration(
                            values = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT"),
                            description = "3-letter uppercase day of week"
                        ),
                        "startMinuteOfDay" to Schema.integer(description = "Start time in minutes since midnight (e.g. 9:00 AM = 540, 2:00 PM = 840)"),
                        "endMinuteOfDay" to Schema.integer(description = "End time in minutes since midnight (e.g. 10:29 AM = 629, 3:29 PM = 929)"),
                        "room" to Schema.string(description = "Classroom or lab number"),
                        "section" to Schema.string(description = "Section name if shown, else empty"),
                        "program" to Schema.string(description = "Program code if shown, else empty"),
                    )
                )
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = routineSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
        )
    }

    suspend fun extractFromBitmap(
        bitmap: Bitmap,
        userId: String,
    ): ExtractedRoutineResult {
        val scaled = scaleBitmapIfNeeded(bitmap)
        val prompt = content {
            image(scaled)
            text(
                "Carefully extract every class session row from this university (BUFT UCAM) class routine screenshot. " +
                    "Do not invent missing fields; use empty string for missing optional contact/section fields. " +
                    "Convert 12-hour times (like '9:0 AM - 10:29 AM' or '2:0 PM - 3:29 PM') accurately into minutes since midnight. " +
                    "Preserve wrapped course codes without newlines and split 'INITIALS_Full Name' into teacherInitials and teacherName."
            )
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty response for the routine image.")
        }

        val root = JSONObject(jsonText)
        val classesJson = root.getJSONArray("classes")
        val courseColors = mutableMapOf<String, Long>()
        val sessions = mutableListOf<ClassSession>()

        for (i in 0 until classesJson.length()) {
            val item = classesJson.getJSONObject(i)
            val code = item.optString("courseCode", "").trim()
            val title = item.optString("courseTitle", "").trim()
            val teacherName = item.optString("teacherName", "").trim().ifBlank { "TBA" }
            val room = item.optString("room", "").trim().ifBlank { "TBA" }
            if (code.isBlank() || title.isBlank()) continue

            val startMin = item.optLong("startMinuteOfDay", 540L).coerceIn(0L, 1430L)
            val endMin = item.optLong("endMinuteOfDay", startMin + 89L)
                .coerceIn(startMin + 1L, 1440L)
            val day = Weekday.fromCode(item.optString("dayOfWeek", "SUN")).code
            val colorIdx = courseColors.getOrPut(code) {
                BuftDefaultRoutine.colorIndexForCourse(code)
            }

            sessions.add(
                ClassSession(
                    id = "scan_${day.lowercase()}_${i}_${System.currentTimeMillis() % 100000}",
                    userId = userId,
                    courseCode = code.take(32),
                    courseTitle = title.take(120),
                    teacherInitials = item.optString("teacherInitials", "").trim().take(16),
                    teacherName = teacherName.take(80),
                    teacherPhone = item.optString("teacherPhone", "").trim().take(32),
                    teacherEmail = item.optString("teacherEmail", "").trim().take(80),
                    dayOfWeek = day,
                    startMinuteOfDay = startMin,
                    endMinuteOfDay = endMin,
                    room = room.take(32),
                    section = item.optString("section", "").trim().take(32),
                    program = item.optString("program", "").trim().take(24),
                    colorIndex = colorIdx,
                )
            )
        }

        if (sessions.isEmpty()) {
            throw IllegalStateException("No class rows could be detected in that image.")
        }

        return ExtractedRoutineResult(
            studentName = root.optString("studentName", "").trim(),
            studentId = root.optString("studentId", "").trim(),
            sessionName = root.optString("sessionName", "").trim(),
            program = root.optString("program", "").trim(),
            sessions = sessions,
        )
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap): Bitmap {
        val maxDim = 2048
        if (bitmap.width <= maxDim && bitmap.height <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
