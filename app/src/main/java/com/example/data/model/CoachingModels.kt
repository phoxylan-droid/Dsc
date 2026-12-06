package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole {
    ADMIN,
    TEACHER,
    STUDENT;

    companion object {
        fun safeValueOf(raw: String?): UserRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STUDENT
    }
}

enum class TeacherPermission(val label: String) {
    ADD_STUDENTS("Add Students"),
    EDIT_STUDENTS("Edit Students"),
    DELETE_STUDENTS("Delete / Deactivate Students"),
    BULK_IMPORT("Bulk Import Students"),
    UPLOAD_PHOTOS("Upload Student Photos"),
    CREATE_BATCHES("Create Classes & Batches"),
    EDIT_TIMINGS("Edit Batch Timings"),
    UPLOAD_NOTES("Upload Notes"),
    UPLOAD_VIDEOS("Upload Videos"),
    SCHEDULE_LIVE("Schedule Live Classes"),
    PUBLISH_NOTICES("Publish Notices & Ticker"),
    SEND_MESSAGES("Send Timing Messages"),
    VIEW_REPORTS("View Reports"),
    MANAGE_ATTENDANCE("Manage Attendance");

    companion object {
        fun allNames(): List<String> = entries.map { it.name }
    }
}

@Keep
@IgnoreExtraProperties
data class UserSessionProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val role: String = "STUDENT",
    val studentId: String = "",
    val username: String = "",
    val displayName: String = "",
    val email: String = "",
    val className: String = "",
    val batchName: String = "",
    val accountStatus: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TeacherRecord(
    @DocumentId val id: String = "",
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val subject: String = "",
    val assignedClasses: List<String> = emptyList(),
    val assignedBatches: List<String> = emptyList(),
    val permissions: List<String> = emptyList(),
    val status: String = "ACTIVE",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentRecord(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val fatherName: String = "",
    val username: String = "",
    val schoolName: String = "",
    val className: String = "",
    val batchName: String = "",
    val batchTiming: String = "",
    val photoUrl: String = "",
    val contactNumber: String = "",
    val parentContactNumber: String = "",
    val accountStatus: String = "ACTIVE",
    val mustChangePassword: Boolean = true,
    val linkedUid: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentPhotoRecord(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val linkedUid: String = "",
    val photoBase64: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CredentialClaim(
    @DocumentId val id: String = "",
    val username: String = "",
    val studentId: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val claimedByUid: String = "",
    val accountStatus: String = "ACTIVE",
    val mustChangePassword: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoachingClass(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val displayOrder: Long = 0L,
    val status: String = "ACTIVE",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoachingBatch(
    @DocumentId val id: String = "",
    val batchName: String = "",
    val className: String = "",
    val teacherName: String = "",
    val daysOfWeek: String = "Mon - Sat",
    val startTime: String = "",
    val endTime: String = "",
    val batchTiming: String = "",
    val room: String = "",
    val status: String = "ACTIVE",
    val reminderMinutes: List<Long> = listOf(60L, 30L, 10L),
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TimingAnnouncement(
    @DocumentId val id: String = "",
    val targetClass: String = "ALL",
    val targetBatch: String = "ALL",
    val dateText: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val timingDisplay: String = "",
    val teacherName: String = "Dheeraj Sir",
    val message: String = "",
    val showInTicker: Boolean = true,
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveClassRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val targetClass: String = "ALL",
    val targetBatch: String = "ALL",
    val teacherName: String = "Dheeraj Sir",
    val scheduledDate: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val streamUrl: String = "",
    val status: String = "SCHEDULED",
    val commentsEnabled: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveClassComment(
    @DocumentId val id: String = "",
    val liveClassId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = "STUDENT",
    val message: String = "",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyNote(
    @DocumentId val id: String = "",
    val title: String = "",
    val subject: String = "",
    val targetClass: String = "ALL",
    val targetBatch: String = "ALL",
    val chapter: String = "",
    val description: String = "",
    val fileUrl: String = "",
    val fileType: String = "PDF",
    val fileName: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoLesson(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val subject: String = "",
    val targetClass: String = "ALL",
    val targetBatch: String = "ALL",
    val chapter: String = "",
    val videoUrl: String = "",
    val provider: String = "YouTube",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoticeRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val noticeType: String = "General Notice",
    val priority: String = "NORMAL",
    val targetClass: String = "ALL",
    val targetBatch: String = "ALL",
    val showInTicker: Boolean = false,
    val expiryDate: String = "",
    val archived: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationRecord(
    @DocumentId val id: String = "",
    val targetClass: String = "ALL",
    val targetBatch: String = "ALL",
    val type: String = "NOTICE",
    val title: String = "",
    val message: String = "",
    val relatedSection: String = "NOTICES",
    val readByUids: List<String> = emptyList(),
    val deliveryStatus: String = "DELIVERED",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val linkedUid: String = "",
    val className: String = "",
    val batchName: String = "",
    val dateKey: String = "",
    val status: String = "PRESENT",
    val markedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLogRecord(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = "ADMIN",
    val action: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettingsRecord(
    @DocumentId val id: String = "coaching_profile",
    val coachingName: String = "DSC — Dheeraj Sir Coaching",
    val shortName: String = "DSC",
    val tagline: String = "Learn Today, Lead Tomorrow.",
    val contactPhone: String = "",
    val contactEmail: String = "seemamukati06@gmail.com",
    val address: String = "",
    val tickerHeadline: String = "Welcome to DSC — Dheeraj Sir Coaching • Learn Today, Lead Tomorrow.",
    val reminderOffsets: List<Long> = listOf(60L, 30L, 10L),
    val allowStudentPhotoEdit: Boolean = false,
    val whatsappConfigured: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- Bulk Import Domain Models ---

enum class BulkRowStatus {
    VALID,
    NEEDS_CORRECTION,
    DUPLICATE
}

data class BulkStudentRow(
    val rowIndex: Int,
    val fullName: String,
    val fatherName: String,
    val className: String,
    val batchName: String,
    val batchTiming: String,
    val schoolName: String,
    val username: String,
    val temporaryPassword: String,
    val status: BulkRowStatus,
    val issueReason: String = ""
)

data class GeneratedStudentCredential(
    val studentId: String,
    val fullName: String,
    val fatherName: String,
    val className: String,
    val batchName: String,
    val batchTiming: String,
    val username: String,
    val temporaryPassword: String,
    val accountStatus: String = "ACTIVE"
)

data class BulkImportFailure(
    val row: BulkStudentRow,
    val reason: String
)

data class BulkImportResult(
    val succeeded: List<GeneratedStudentCredential> = emptyList(),
    val failed: List<BulkImportFailure> = emptyList(),
    val skippedDuplicates: Int = 0
)
