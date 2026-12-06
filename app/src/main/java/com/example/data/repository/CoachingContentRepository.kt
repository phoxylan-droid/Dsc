package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.ActivityLogRecord
import com.example.data.model.AppSettingsRecord
import com.example.data.model.AttendanceRecord
import com.example.data.model.CoachingBatch
import com.example.data.model.CoachingClass
import com.example.data.model.LiveClassComment
import com.example.data.model.LiveClassRecord
import com.example.data.model.NoticeRecord
import com.example.data.model.NotificationRecord
import com.example.data.model.StudentRecord
import com.example.data.model.StudyNote
import com.example.data.model.TimingAnnouncement
import com.example.data.model.VideoLesson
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

class CoachingContentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    private fun logStreamError(error: Throwable, uid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
    }

    // --- Classes ---
    fun observeClasses(): Flow<List<CoachingClass>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("classes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoachingClass::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayOrder }
                }
                .catch { logStreamError(it, uid, "classes"); throw it }
        )
    }

    suspend fun saveClass(id: String?, name: String, description: String, displayOrder: Long, status: String = "ACTIVE"): Result<Unit> {
        val docRef = if (id.isNullOrBlank()) db.collection("classes").document() else db.collection("classes").document(id)
        return try {
            val uid = requireUserId()
            if (id.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "name" to name.trim(),
                        "description" to description.trim(),
                        "displayOrder" to displayOrder,
                        "status" to status,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to name.trim(),
                        "description" to description.trim(),
                        "displayOrder" to displayOrder,
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteClass(id: String): Result<Unit> = safeDelete("classes", id)

    // --- Batches ---
    fun observeBatches(studentClassFilter: String? = null): Flow<List<CoachingBatch>> = flow {
        val uid = requireUserId()
        val query = if (studentClassFilter.isNullOrBlank()) {
            db.collection("batches")
        } else {
            db.collection("batches").whereIn("className", listOf("ALL", studentClassFilter))
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(CoachingBatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { logStreamError(it, uid, "batches"); throw it }
        )
    }

    suspend fun saveBatch(
        id: String?,
        batchName: String,
        className: String,
        teacherName: String,
        daysOfWeek: String,
        startTime: String,
        endTime: String,
        batchTiming: String,
        room: String,
        status: String,
        reminderMinutes: List<Long> = listOf(60L, 30L, 10L)
    ): Result<Unit> {
        val docRef = if (id.isNullOrBlank()) db.collection("batches").document() else db.collection("batches").document(id)
        return try {
            val uid = requireUserId()
            val displayTiming = batchTiming.trim().ifBlank {
                listOf(startTime.trim(), endTime.trim()).filter { it.isNotBlank() }.joinToString(" - ")
            }
            if (id.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "batchName" to batchName.trim(),
                        "className" to className.trim(),
                        "teacherName" to teacherName.trim().ifBlank { "Dheeraj Sir" },
                        "daysOfWeek" to daysOfWeek.trim(),
                        "startTime" to startTime.trim(),
                        "endTime" to endTime.trim(),
                        "batchTiming" to displayTiming,
                        "room" to room.trim(),
                        "status" to status,
                        "reminderMinutes" to reminderMinutes.take(5),
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "batchName" to batchName.trim(),
                        "className" to className.trim(),
                        "teacherName" to teacherName.trim().ifBlank { "Dheeraj Sir" },
                        "daysOfWeek" to daysOfWeek.trim(),
                        "startTime" to startTime.trim(),
                        "endTime" to endTime.trim(),
                        "batchTiming" to displayTiming,
                        "room" to room.trim(),
                        "status" to status,
                        "reminderMinutes" to reminderMinutes.take(5),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteBatch(id: String): Result<Unit> = safeDelete("batches", id)

    // --- Today's Timings ---
    fun observeTimings(studentClassFilter: String? = null): Flow<List<TimingAnnouncement>> = flow {
        val uid = requireUserId()
        val query = if (studentClassFilter.isNullOrBlank()) {
            db.collection("timings")
        } else {
            db.collection("timings").whereIn("targetClass", listOf("ALL", studentClassFilter))
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(TimingAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { logStreamError(it, uid, "timings"); throw it }
        )
    }

    suspend fun publishTimingAnnouncement(
        targetClass: String,
        targetBatch: String,
        dateText: String,
        startTime: String,
        endTime: String,
        timingDisplay: String,
        teacherName: String,
        message: String,
        showInTicker: Boolean
    ): Result<Unit> {
        val docRef = db.collection("timings").document()
        return try {
            val uid = requireUserId()
            val cleanClass = targetClass.trim().ifBlank { "ALL" }
            val cleanBatch = targetBatch.trim().ifBlank { "ALL" }
            val cleanTiming = timingDisplay.trim().ifBlank {
                listOf(startTime.trim(), endTime.trim()).filter { it.isNotBlank() }.joinToString(" - ")
            }
            docRef.set(
                mapOf(
                    "targetClass" to cleanClass,
                    "targetBatch" to cleanBatch,
                    "dateText" to dateText.trim(),
                    "startTime" to startTime.trim(),
                    "endTime" to endTime.trim(),
                    "timingDisplay" to cleanTiming,
                    "teacherName" to teacherName.trim().ifBlank { "Dheeraj Sir" },
                    "message" to message.trim(),
                    "showInTicker" to showInTicker,
                    "active" to true,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            publishNotificationRecord(
                targetClass = cleanClass,
                targetBatch = cleanBatch,
                type = "TIMING_UPDATED",
                title = "Today's Timing: $cleanClass ($cleanBatch)",
                message = "$cleanTiming — ${message.trim().ifBlank { "Please join on time." }}",
                relatedSection = "TIMINGS"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteTiming(id: String): Result<Unit> = safeDelete("timings", id)

    // --- Live Classes & Comments ---
    fun observeLiveClasses(studentClassFilter: String? = null): Flow<List<LiveClassRecord>> = flow {
        val uid = requireUserId()
        val query = if (studentClassFilter.isNullOrBlank()) {
            db.collection("live_classes")
        } else {
            db.collection("live_classes").whereIn("targetClass", listOf("ALL", studentClassFilter))
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(LiveClassRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { logStreamError(it, uid, "live_classes"); throw it }
        )
    }

    suspend fun saveLiveClass(
        id: String?,
        title: String,
        description: String,
        targetClass: String,
        targetBatch: String,
        teacherName: String,
        scheduledDate: String,
        startTime: String,
        endTime: String,
        streamUrl: String,
        status: String,
        commentsEnabled: Boolean
    ): Result<Unit> {
        val docRef = if (id.isNullOrBlank()) db.collection("live_classes").document() else db.collection("live_classes").document(id)
        return try {
            val uid = requireUserId()
            val cleanClass = targetClass.trim().ifBlank { "ALL" }
            val cleanBatch = targetBatch.trim().ifBlank { "ALL" }
            if (id.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "title" to title.trim(),
                        "description" to description.trim(),
                        "targetClass" to cleanClass,
                        "targetBatch" to cleanBatch,
                        "teacherName" to teacherName.trim().ifBlank { "Dheeraj Sir" },
                        "scheduledDate" to scheduledDate.trim(),
                        "startTime" to startTime.trim(),
                        "endTime" to endTime.trim(),
                        "streamUrl" to streamUrl.trim(),
                        "status" to status,
                        "commentsEnabled" to commentsEnabled,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                publishNotificationRecord(
                    targetClass = cleanClass,
                    targetBatch = cleanBatch,
                    type = "LIVE_CLASS",
                    title = "Live Class: ${title.trim()}",
                    message = "$scheduledDate at $startTime by ${teacherName.ifBlank { "Dheeraj Sir" }}",
                    relatedSection = "LIVE_CLASSES"
                )
            } else {
                docRef.update(
                    mapOf(
                        "title" to title.trim(),
                        "description" to description.trim(),
                        "targetClass" to cleanClass,
                        "targetBatch" to cleanBatch,
                        "teacherName" to teacherName.trim().ifBlank { "Dheeraj Sir" },
                        "scheduledDate" to scheduledDate.trim(),
                        "startTime" to startTime.trim(),
                        "endTime" to endTime.trim(),
                        "streamUrl" to streamUrl.trim(),
                        "status" to status,
                        "commentsEnabled" to commentsEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateLiveClassStatus(liveClassId: String, status: String, commentsEnabled: Boolean): Result<Unit> {
        val path = "live_classes/$liveClassId"
        return try {
            requireUserId()
            db.collection("live_classes").document(liveClassId).update(
                mapOf(
                    "status" to status,
                    "commentsEnabled" to commentsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    fun observeLiveClassComments(liveClassId: String): Flow<List<LiveClassComment>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("live_classes").document(liveClassId).collection("comments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiveClassComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<LiveClassComment> { it.pinned }.thenBy { it.createdAt?.seconds ?: 0L })
                }
                .catch { logStreamError(it, uid, "live_classes/$liveClassId/comments"); throw it }
        )
    }

    suspend fun postLiveClassComment(
        liveClassId: String,
        authorName: String,
        authorRole: String,
        message: String
    ): Result<Unit> {
        val docRef = db.collection("live_classes").document(liveClassId).collection("comments").document()
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "liveClassId" to liveClassId,
                    "authorUid" to uid,
                    "authorName" to authorName.trim(),
                    "authorRole" to authorRole,
                    "message" to message.trim(),
                    "pinned" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun togglePinComment(liveClassId: String, commentId: String, pinned: Boolean): Result<Unit> {
        val path = "live_classes/$liveClassId/comments/$commentId"
        return try {
            requireUserId()
            db.collection("live_classes").document(liveClassId).collection("comments").document(commentId)
                .update(mapOf("pinned" to pinned)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(liveClassId: String, commentId: String): Result<Unit> {
        val path = "live_classes/$liveClassId/comments/$commentId"
        return try {
            requireUserId()
            db.collection("live_classes").document(liveClassId).collection("comments").document(commentId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Study Notes ---
    fun observeNotes(studentClassFilter: String? = null): Flow<List<StudyNote>> = flow {
        val uid = requireUserId()
        val query = if (studentClassFilter.isNullOrBlank()) {
            db.collection("notes")
        } else {
            db.collection("notes").whereIn("targetClass", listOf("ALL", studentClassFilter))
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(StudyNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { logStreamError(it, uid, "notes"); throw it }
        )
    }

    suspend fun saveNote(
        title: String,
        subject: String,
        targetClass: String,
        targetBatch: String,
        chapter: String,
        description: String,
        fileUrl: String,
        fileType: String,
        fileName: String
    ): Result<Unit> {
        val docRef = db.collection("notes").document()
        return try {
            val uid = requireUserId()
            val cleanClass = targetClass.trim().ifBlank { "ALL" }
            val cleanBatch = targetBatch.trim().ifBlank { "ALL" }
            docRef.set(
                mapOf(
                    "title" to title.trim(),
                    "subject" to subject.trim(),
                    "targetClass" to cleanClass,
                    "targetBatch" to cleanBatch,
                    "chapter" to chapter.trim(),
                    "description" to description.trim(),
                    "fileUrl" to fileUrl.trim(),
                    "fileType" to fileType.trim().ifBlank { "PDF" },
                    "fileName" to fileName.trim(),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            publishNotificationRecord(
                targetClass = cleanClass,
                targetBatch = cleanBatch,
                type = "NEW_NOTES",
                title = "New Notes: ${title.trim()}",
                message = "$subject • ${chapter.ifBlank { cleanClass }}",
                relatedSection = "NOTES"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(id: String): Result<Unit> = safeDelete("notes", id)

    // --- Videos ---
    fun observeVideos(studentClassFilter: String? = null): Flow<List<VideoLesson>> = flow {
        val uid = requireUserId()
        val query = if (studentClassFilter.isNullOrBlank()) {
            db.collection("videos")
        } else {
            db.collection("videos").whereIn("targetClass", listOf("ALL", studentClassFilter))
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(VideoLesson::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { logStreamError(it, uid, "videos"); throw it }
        )
    }

    suspend fun saveVideo(
        title: String,
        description: String,
        subject: String,
        targetClass: String,
        targetBatch: String,
        chapter: String,
        videoUrl: String,
        provider: String
    ): Result<Unit> {
        val docRef = db.collection("videos").document()
        return try {
            val uid = requireUserId()
            val cleanClass = targetClass.trim().ifBlank { "ALL" }
            val cleanBatch = targetBatch.trim().ifBlank { "ALL" }
            docRef.set(
                mapOf(
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "subject" to subject.trim(),
                    "targetClass" to cleanClass,
                    "targetBatch" to cleanBatch,
                    "chapter" to chapter.trim(),
                    "videoUrl" to videoUrl.trim(),
                    "provider" to provider.trim().ifBlank { "YouTube" },
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            publishNotificationRecord(
                targetClass = cleanClass,
                targetBatch = cleanBatch,
                type = "NEW_VIDEO",
                title = "New Video: ${title.trim()}",
                message = "$subject • ${chapter.ifBlank { cleanClass }}",
                relatedSection = "VIDEOS"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteVideo(id: String): Result<Unit> = safeDelete("videos", id)

    // --- Notices & Ticker Alerts ---
    fun observeNotices(studentClassFilter: String? = null): Flow<List<NoticeRecord>> = flow {
        val uid = requireUserId()
        val query = if (studentClassFilter.isNullOrBlank()) {
            db.collection("notices")
        } else {
            db.collection("notices").whereIn("targetClass", listOf("ALL", studentClassFilter))
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(NoticeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { logStreamError(it, uid, "notices"); throw it }
        )
    }

    suspend fun saveNotice(
        title: String,
        description: String,
        noticeType: String,
        priority: String,
        targetClass: String,
        targetBatch: String,
        showInTicker: Boolean,
        expiryDate: String
    ): Result<Unit> {
        val docRef = db.collection("notices").document()
        return try {
            val uid = requireUserId()
            val cleanClass = targetClass.trim().ifBlank { "ALL" }
            val cleanBatch = targetBatch.trim().ifBlank { "ALL" }
            docRef.set(
                mapOf(
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "noticeType" to noticeType.trim().ifBlank { "General Notice" },
                    "priority" to priority,
                    "targetClass" to cleanClass,
                    "targetBatch" to cleanBatch,
                    "showInTicker" to showInTicker,
                    "expiryDate" to expiryDate.trim(),
                    "archived" to false,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            publishNotificationRecord(
                targetClass = cleanClass,
                targetBatch = cleanBatch,
                type = "NEW_NOTICE",
                title = title.trim(),
                message = description.trim().take(240),
                relatedSection = "NOTICES"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun archiveNotice(id: String, archived: Boolean): Result<Unit> {
        val path = "notices/$id"
        return try {
            requireUserId()
            db.collection("notices").document(id).update(
                mapOf("archived" to archived, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(id: String): Result<Unit> = safeDelete("notices", id)

    // --- Notifications ---
    fun observeNotifications(studentClassFilter: String? = null): Flow<List<NotificationRecord>> = flow {
        val uid = requireUserId()
        val query = if (studentClassFilter.isNullOrBlank()) {
            db.collection("notifications")
        } else {
            db.collection("notifications").whereIn("targetClass", listOf("ALL", studentClassFilter))
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(NotificationRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { logStreamError(it, uid, "notifications"); throw it }
        )
    }

    suspend fun publishNotificationRecord(
        targetClass: String,
        targetBatch: String,
        type: String,
        title: String,
        message: String,
        relatedSection: String
    ): Result<Unit> {
        val docRef = db.collection("notifications").document()
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "targetClass" to targetClass.trim().ifBlank { "ALL" },
                    "targetBatch" to targetBatch.trim().ifBlank { "ALL" },
                    "type" to type,
                    "title" to title.trim().take(150),
                    "message" to message.trim().take(550),
                    "relatedSection" to relatedSection,
                    "readByUids" to emptyList<String>(),
                    "deliveryStatus" to "DELIVERED",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            val uid = requireUserId()
            db.collection("notifications").document(notificationId)
                .update("readByUids", FieldValue.arrayUnion(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Attendance (Deterministic ID prevents duplicates) ---
    fun observeAllAttendance(): Flow<List<AttendanceRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("attendance")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
                .catch { logStreamError(it, uid, "attendance"); throw it }
        )
    }

    fun observeStudentAttendance(linkedUid: String): Flow<List<AttendanceRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("attendance")
                .whereEqualTo("linkedUid", linkedUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
                .catch { logStreamError(it, uid, "attendance") ; throw it }
        )
    }

    suspend fun markAttendance(
        student: StudentRecord,
        dateKey: String,
        status: String
    ): Result<Unit> {
        val docId = "${dateKey}_${student.id}"
        val docRef = db.collection("attendance").document(docId)
        return try {
            val uid = requireUserId()
            val cleanStatus = if (status == "ABSENT") "ABSENT" else "PRESENT"
            val existing = runCatching { docRef.get().await() }.getOrNull()
            if (existing != null && existing.exists()) {
                docRef.update(
                    mapOf(
                        "status" to cleanStatus,
                        "linkedUid" to student.linkedUid,
                        "markedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "studentId" to student.id,
                        "studentName" to student.fullName,
                        "linkedUid" to student.linkedUid,
                        "className" to student.className,
                        "batchName" to student.batchName,
                        "dateKey" to dateKey,
                        "status" to cleanStatus,
                        "markedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Activity Logs & App Settings ---
    fun observeActivityLogs(): Flow<List<ActivityLogRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("activity_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ActivityLogRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { logStreamError(it, uid, "activity_logs"); throw it }
        )
    }

    suspend fun logActivity(actorName: String, actorRole: String, action: String, details: String) {
        val uid = auth.currentUser?.uid ?: return
        runCatching {
            db.collection("activity_logs").document().set(
                mapOf(
                    "actorUid" to uid,
                    "actorName" to actorName.take(110),
                    "actorRole" to actorRole,
                    "action" to action.take(95),
                    "details" to details.take(480),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    fun observeAppSettings(): Flow<AppSettingsRecord> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("app_settings").document("coaching_profile")
                .snapshots()
                .map { snap ->
                    snap.toObject(AppSettingsRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AppSettingsRecord()
                }
                .catch { logStreamError(it, uid, "app_settings/coaching_profile"); throw it }
        )
    }

    suspend fun saveAppSettings(
        coachingName: String,
        shortName: String,
        tagline: String,
        contactPhone: String,
        contactEmail: String,
        address: String,
        tickerHeadline: String,
        reminderOffsets: List<Long>,
        allowStudentPhotoEdit: Boolean,
        whatsappConfigured: Boolean
    ): Result<Unit> {
        val docRef = db.collection("app_settings").document("coaching_profile")
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "coachingName" to coachingName.trim().ifBlank { "DSC — Dheeraj Sir Coaching" },
                    "shortName" to shortName.trim().ifBlank { "DSC" },
                    "tagline" to tagline.trim(),
                    "contactPhone" to contactPhone.trim(),
                    "contactEmail" to contactEmail.trim(),
                    "address" to address.trim(),
                    "tickerHeadline" to tickerHeadline.trim(),
                    "reminderOffsets" to reminderOffsets.take(5),
                    "allowStudentPhotoEdit" to allowStudentPhotoEdit,
                    "whatsappConfigured" to whatsappConfigured,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun safeDelete(collection: String, id: String): Result<Unit> {
        val path = "$collection/$id"
        return try {
            requireUserId()
            db.collection(collection).document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
