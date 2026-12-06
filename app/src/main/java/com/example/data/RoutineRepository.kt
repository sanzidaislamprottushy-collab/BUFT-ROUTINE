package com.example.data

import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.ClassSession
import com.example.model.RoutineSettings
import com.example.model.Weekday
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RoutineRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeSettings(userId: String): Flow<RoutineSettings?> = flow {
        val path = "users/$userId/settings/routine_config"
        emitAll(
            db.collection("users").document(userId)
                .collection("settings").document("routine_config")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            RoutineSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSessions(userId: String): Flow<List<ClassSession>> = flow {
        val path = "users/$userId/class_sessions"
        emitAll(
            db.collection("users").document(userId)
                .collection("class_sessions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ClassSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<ClassSession> { it.weekday().sortOrder }
                            .thenBy { it.startMinuteOfDay }
                            .thenBy { it.courseCode }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureDefaultRoutineSeeded(userId: String): Result<Unit> {
        val settingsPath = "users/$userId/settings/routine_config"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user seed." }
            val settingsRef = db.collection("users").document(uid)
                .collection("settings").document("routine_config")
            val existingSnap = settingsRef.get().await()
            if (existingSnap.exists()) {
                return Result.success(Unit)
            }

            val defaults = BuftDefaultRoutine.defaultSettings(uid)
            val sessions = BuftDefaultRoutine.defaultSessions(uid)

            val batch = db.batch()
            batch.set(settingsRef, settingsCreatePayload(uid, defaults))
            val colRef = db.collection("users").document(uid).collection("class_sessions")
            sessions.forEach { session ->
                val docRef = colRef.document(session.id)
                batch.set(docRef, sessionCreatePayload(uid, session))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, settingsPath)
            Result.failure(e)
        }
    }

    suspend fun saveSession(session: ClassSession): Result<Unit> {
        val uidOrPlaceholder = auth.currentUser?.uid ?: "unauthenticated"
        var path = "users/$uidOrPlaceholder/class_sessions"
        return try {
            val uid = requireUserId()
            val cleanCode = session.courseCode.trim().take(32)
            val cleanTitle = session.courseTitle.trim().take(120)
            val cleanTeacher = session.teacherName.trim().take(80)
            val cleanRoom = session.room.trim().take(32)
            require(cleanCode.isNotEmpty()) { "Course code is required." }
            require(cleanTitle.isNotEmpty()) { "Course title is required." }
            require(cleanTeacher.isNotEmpty()) { "Teacher name is required." }
            require(cleanRoom.isNotEmpty()) { "Room number is required." }
            require(session.startMinuteOfDay in 0L..1439L) { "Invalid start time." }
            require(session.endMinuteOfDay in (session.startMinuteOfDay + 1L)..1440L) {
                "End time must be after start time."
            }

            val normalized = session.copy(
                userId = uid,
                courseCode = cleanCode,
                courseTitle = cleanTitle,
                teacherInitials = session.teacherInitials.trim().take(16),
                teacherName = cleanTeacher,
                teacherPhone = session.teacherPhone.trim().take(32),
                teacherEmail = session.teacherEmail.trim().take(80),
                dayOfWeek = Weekday.fromCode(session.dayOfWeek).code,
                room = cleanRoom,
                section = session.section.trim().take(32),
                program = session.program.trim().take(24),
                colorIndex = session.colorIndex.coerceIn(0L, 11L),
            )

            val colRef = db.collection("users").document(uid).collection("class_sessions")
            if (normalized.id.isBlank()) {
                val docRef = colRef.document()
                path = docRef.path
                docRef.set(sessionCreatePayload(uid, normalized)).await()
            } else {
                val docRef = colRef.document(normalized.id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "courseCode" to normalized.courseCode,
                        "courseTitle" to normalized.courseTitle,
                        "teacherInitials" to normalized.teacherInitials,
                        "teacherName" to normalized.teacherName,
                        "teacherPhone" to normalized.teacherPhone,
                        "teacherEmail" to normalized.teacherEmail,
                        "dayOfWeek" to normalized.dayOfWeek,
                        "startMinuteOfDay" to normalized.startMinuteOfDay,
                        "endMinuteOfDay" to normalized.endMinuteOfDay,
                        "room" to normalized.room,
                        "section" to normalized.section,
                        "program" to normalized.program,
                        "colorIndex" to normalized.colorIndex,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(sessionId: String): Result<Unit> {
        val uidOrPlaceholder = auth.currentUser?.uid ?: "unauthenticated"
        var path = "users/$uidOrPlaceholder/class_sessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(sessionId.isNotBlank()) { "Session ID is required." }
            val docRef = db.collection("users").document(uid)
                .collection("class_sessions").document(sessionId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(
        studentName: String,
        studentId: String,
        sessionName: String,
        program: String,
        reminderMinutes: Long,
        recurrenceStartDate: String,
        recurrenceEndDate: String,
    ): Result<Unit> {
        val uidOrPlaceholder = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidOrPlaceholder/settings/routine_config"
        return try {
            val uid = requireUserId()
            val cleanName = studentName.trim().take(100)
            val cleanSession = sessionName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Student name cannot be empty." }
            require(cleanSession.isNotEmpty()) { "Session name cannot be empty." }
            val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
            require(dateRegex.matches(recurrenceStartDate)) { "Start date must be YYYY-MM-DD." }
            require(dateRegex.matches(recurrenceEndDate)) { "End date must be YYYY-MM-DD." }

            val docRef = db.collection("users").document(uid)
                .collection("settings").document("routine_config")
            docRef.update(
                mapOf(
                    "studentName" to cleanName,
                    "studentId" to studentId.trim().take(40),
                    "sessionName" to cleanSession,
                    "program" to program.trim().take(32),
                    "reminderMinutes" to reminderMinutes.coerceIn(0L, 180L),
                    "recurrenceStartDate" to recurrenceStartDate,
                    "recurrenceEndDate" to recurrenceEndDate,
                    "timezoneId" to BuftDefaultRoutine.DEFAULT_TIMEZONE,
                    "seededDefault" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun replaceRoutine(
        newSessions: List<ClassSession>,
        updatedSettings: RoutineSettings?,
    ): Result<Unit> {
        val uidOrPlaceholder = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidOrPlaceholder/class_sessions"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("class_sessions")
            val existingDocs = colRef.get().await()

            val batch = db.batch()
            existingDocs.documents.forEach { doc ->
                batch.delete(doc.reference)
            }
            newSessions.forEachIndexed { idx, s ->
                val safeId = s.id.takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) }
                    ?: "imported_${idx}_${System.currentTimeMillis()}"
                val docRef = colRef.document(safeId)
                batch.set(
                    docRef,
                    sessionCreatePayload(
                        uid,
                        s.copy(
                            userId = uid,
                            colorIndex = if (s.colorIndex in 0L..11L) {
                                s.colorIndex
                            } else {
                                BuftDefaultRoutine.colorIndexForCourse(s.courseCode)
                            }
                        )
                    )
                )
            }
            if (updatedSettings != null) {
                val settingsRef = db.collection("users").document(uid)
                    .collection("settings").document("routine_config")
                val existingSettings = settingsRef.get().await()
                if (existingSettings.exists()) {
                    batch.update(
                        settingsRef,
                        mapOf(
                            "studentName" to updatedSettings.studentName.trim().ifBlank { "BUFT Student" }.take(100),
                            "studentId" to updatedSettings.studentId.trim().take(40),
                            "sessionName" to updatedSettings.sessionName.trim().ifBlank { "2026, Fall - 262" }.take(80),
                            "program" to updatedSettings.program.trim().take(32),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    batch.set(settingsRef, settingsCreatePayload(uid, updatedSettings.copy(userId = uid, seededDefault = true)))
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun settingsCreatePayload(uid: String, s: RoutineSettings): Map<String, Any> = mapOf(
        "userId" to uid,
        "studentName" to s.studentName.trim().ifBlank { BuftDefaultRoutine.DEFAULT_STUDENT_NAME }.take(100),
        "studentId" to s.studentId.trim().take(40),
        "sessionName" to s.sessionName.trim().ifBlank { BuftDefaultRoutine.DEFAULT_SESSION_NAME }.take(80),
        "program" to s.program.trim().take(32),
        "reminderMinutes" to s.reminderMinutes.coerceIn(0L, 180L),
        "recurrenceStartDate" to s.recurrenceStartDate,
        "recurrenceEndDate" to s.recurrenceEndDate,
        "timezoneId" to BuftDefaultRoutine.DEFAULT_TIMEZONE,
        "seededDefault" to s.seededDefault,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun sessionCreatePayload(uid: String, s: ClassSession): Map<String, Any> = mapOf(
        "userId" to uid,
        "courseCode" to s.courseCode.trim().take(32),
        "courseTitle" to s.courseTitle.trim().take(120),
        "teacherInitials" to s.teacherInitials.trim().take(16),
        "teacherName" to s.teacherName.trim().take(80),
        "teacherPhone" to s.teacherPhone.trim().take(32),
        "teacherEmail" to s.teacherEmail.trim().take(80),
        "dayOfWeek" to Weekday.fromCode(s.dayOfWeek).code,
        "startMinuteOfDay" to s.startMinuteOfDay.coerceIn(0L, 1439L),
        "endMinuteOfDay" to s.endMinuteOfDay.coerceIn(1L, 1440L),
        "room" to s.room.trim().take(32),
        "section" to s.section.trim().take(32),
        "program" to s.program.trim().take(24),
        "colorIndex" to s.colorIndex.coerceIn(0L, 11L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}
