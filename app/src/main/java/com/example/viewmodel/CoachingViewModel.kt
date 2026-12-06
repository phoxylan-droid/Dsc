package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ActivityLogRecord
import com.example.data.model.AppSettingsRecord
import com.example.data.model.AttendanceRecord
import com.example.data.model.BulkImportResult
import com.example.data.model.BulkRowStatus
import com.example.data.model.BulkStudentRow
import com.example.data.model.CoachingBatch
import com.example.data.model.CoachingClass
import com.example.data.model.GeneratedStudentCredential
import com.example.data.model.LiveClassComment
import com.example.data.model.LiveClassRecord
import com.example.data.model.NoticeRecord
import com.example.data.model.NotificationRecord
import com.example.data.model.StudentRecord
import com.example.data.model.StudyNote
import com.example.data.model.TeacherPermission
import com.example.data.model.TeacherRecord
import com.example.data.model.TimingAnnouncement
import com.example.data.model.VideoLesson
import com.example.data.repository.AuthAndStudentRepository
import com.example.data.repository.CoachingContentRepository
import com.example.data.repository.ResolvedRoleSession
import com.example.data.security.BulkStudentParser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SessionUiState {
    data object Loading : SessionUiState
    data class OwnerActive(val uid: String, val displayName: String, val email: String) : SessionUiState
    data class TeacherActive(val teacher: TeacherRecord) : SessionUiState
    data class StudentActive(val student: StudentRecord) : SessionUiState
    data class StudentForcePasswordChange(val student: StudentRecord) : SessionUiState
    data class Suspended(val reason: String) : SessionUiState
    data object NeedsStudentLogin : SessionUiState
    data class Error(val message: String) : SessionUiState
}

data class CoachingDashboardData(
    val students: List<StudentRecord> = emptyList(),
    val studentPhotos: Map<String, String> = emptyMap(),
    val myStudentPhotoBase64: String? = null,
    val teachers: List<TeacherRecord> = emptyList(),
    val classes: List<CoachingClass> = emptyList(),
    val batches: List<CoachingBatch> = emptyList(),
    val timings: List<TimingAnnouncement> = emptyList(),
    val liveClasses: List<LiveClassRecord> = emptyList(),
    val notes: List<StudyNote> = emptyList(),
    val videos: List<VideoLesson> = emptyList(),
    val notices: List<NoticeRecord> = emptyList(),
    val notifications: List<NotificationRecord> = emptyList(),
    val attendance: List<AttendanceRecord> = emptyList(),
    val activityLogs: List<ActivityLogRecord> = emptyList(),
    val appSettings: AppSettingsRecord = AppSettingsRecord(),
    val activeComments: List<LiveClassComment> = emptyList(),
    val dataError: String? = null
) {
    fun buildTickerHeadlines(studentClass: String? = null, studentBatch: String? = null): List<String> {
        val items = mutableListOf<String>()

        timings
            .filter { it.active && it.showInTicker }
            .filter { matchesAudience(it.targetClass, it.targetBatch, studentClass, studentBatch) }
            .take(5)
            .forEach { t ->
                val scope = if (t.targetClass == "ALL") "ALL CLASSES" else "${t.targetClass} (${t.targetBatch})"
                val msgPart = if (t.message.isNotBlank()) " — ${t.message}" else ""
                items.add("TIMING [$scope]: ${t.timingDisplay}$msgPart")
            }

        notices
            .filter { !it.archived && it.showInTicker }
            .filter { matchesAudience(it.targetClass, it.targetBatch, studentClass, studentBatch) }
            .take(6)
            .forEach { n ->
                val prefix = if (n.priority == "URGENT") "URGENT" else n.noticeType.uppercase()
                items.add("$prefix: ${n.title} — ${n.description}")
            }

        if (items.isEmpty() && appSettings.tickerHeadline.isNotBlank()) {
            items.add(appSettings.tickerHeadline)
        }
        return items
    }

    fun matchesAudience(
        targetClass: String,
        targetBatch: String,
        studentClass: String?,
        studentBatch: String?
    ): Boolean {
        if (studentClass.isNullOrBlank()) return true
        val classOk = targetClass.equals("ALL", ignoreCase = true) ||
            targetClass.equals(studentClass, ignoreCase = true)
        val batchOk = studentBatch.isNullOrBlank() ||
            targetBatch.equals("ALL", ignoreCase = true) ||
            targetBatch.equals(studentBatch, ignoreCase = true)
        return classOk && batchOk
    }
}

data class BulkImportUiState(
    val rawInput: String = "",
    val defaultClass: String = "",
    val defaultBatch: String = "Morning Batch",
    val defaultBatchTiming: String = "",
    val defaultSchoolName: String = "",
    val previewRows: List<BulkStudentRow> = emptyList(),
    val skipDuplicates: Boolean = true,
    val isImporting: Boolean = false,
    val lastResult: BulkImportResult? = null
)

class CoachingViewModel(
    private val authStudentRepo: AuthAndStudentRepository,
    private val contentRepo: CoachingContentRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserName: String
) : ViewModel() {

    private val _sessionState = MutableStateFlow<SessionUiState>(SessionUiState.Loading)
    val sessionState: StateFlow<SessionUiState> = _sessionState.asStateFlow()

    private val _data = MutableStateFlow(CoachingDashboardData())
    val data: StateFlow<CoachingDashboardData> = _data.asStateFlow()

    private val _bulkState = MutableStateFlow(BulkImportUiState())
    val bulkState: StateFlow<BulkImportUiState> = _bulkState.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _lastCreatedCredential = MutableStateFlow<GeneratedStudentCredential?>(null)
    val lastCreatedCredential: StateFlow<GeneratedStudentCredential?> = _lastCreatedCredential.asStateFlow()

    private val listenerJobs = mutableListOf<Job>()
    private var commentListenerJob: Job? = null

    init {
        refreshSession()
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun clearLastCreatedCredential() {
        _lastCreatedCredential.value = null
    }

    fun hasStaffPermission(permission: TeacherPermission): Boolean {
        return when (val s = _sessionState.value) {
            is SessionUiState.OwnerActive -> true
            is SessionUiState.TeacherActive -> permission.name in s.teacher.permissions
            else -> false
        }
    }

    fun isOwner(): Boolean = _sessionState.value is SessionUiState.OwnerActive

    fun currentActorName(): String = when (val s = _sessionState.value) {
        is SessionUiState.OwnerActive -> s.displayName.ifBlank { "Dheeraj Sir" }
        is SessionUiState.TeacherActive -> s.teacher.fullName
        is SessionUiState.StudentActive -> s.student.fullName
        else -> currentUserName.ifBlank { "User" }
    }

    fun currentActorRole(): String = when (_sessionState.value) {
        is SessionUiState.OwnerActive -> "ADMIN"
        is SessionUiState.TeacherActive -> "TEACHER"
        else -> "STUDENT"
    }

    fun refreshSession() {
        viewModelScope.launch {
            _sessionState.value = SessionUiState.Loading
            cancelDataListeners()
            authStudentRepo.resolveCurrentSession()
                .onSuccess { resolved ->
                    applyResolvedSession(resolved)
                }
                .onFailure { error ->
                    _sessionState.value = SessionUiState.Error(error.localizedMessage ?: "Failed to load session")
                }
        }
    }

    private fun applyResolvedSession(resolved: ResolvedRoleSession) {
        when (resolved) {
            is ResolvedRoleSession.Owner -> {
                _sessionState.value = SessionUiState.OwnerActive(resolved.uid, resolved.displayName, resolved.email)
                startStaffListeners(isOwner = true)
            }
            is ResolvedRoleSession.Teacher -> {
                _sessionState.value = SessionUiState.TeacherActive(resolved.teacher)
                startStaffListeners(isOwner = false)
            }
            is ResolvedRoleSession.Student -> {
                if (resolved.mustChangePassword) {
                    _sessionState.value = SessionUiState.StudentForcePasswordChange(resolved.student)
                } else {
                    _sessionState.value = SessionUiState.StudentActive(resolved.student)
                    startStudentListeners(resolved.student)
                }
            }
            is ResolvedRoleSession.Suspended -> {
                _sessionState.value = SessionUiState.Suspended(resolved.reason)
            }
            ResolvedRoleSession.NeedsStudentLogin -> {
                _sessionState.value = SessionUiState.NeedsStudentLogin
                // Still load coaching branding settings
                launchSafeCollector(contentRepo.observeAppSettings()) { settings ->
                    _data.update { it.copy(appSettings = settings) }
                }
            }
        }
    }

    fun loginAsStudent(username: String, password: String) {
        viewModelScope.launch {
            _busy.value = true
            authStudentRepo.loginStudentWithCredentials(username, password)
                .onSuccess { resolved ->
                    applyResolvedSession(resolved)
                }
                .onFailure { error ->
                    _feedbackMessage.value = error.localizedMessage ?: "Student login failed"
                }
            _busy.value = false
        }
    }

    fun completePasswordChange(student: StudentRecord, newPassword: String, confirmPassword: String) {
        if (newPassword != confirmPassword) {
            _feedbackMessage.value = "Passwords do not match."
            return
        }
        viewModelScope.launch {
            _busy.value = true
            authStudentRepo.changeOwnStudentPassword(student.username, student.id, newPassword)
                .onSuccess {
                    val updated = student.copy(mustChangePassword = false)
                    _sessionState.value = SessionUiState.StudentActive(updated)
                    startStudentListeners(updated)
                    _feedbackMessage.value = "Password updated successfully."
                }
                .onFailure { error ->
                    _feedbackMessage.value = error.localizedMessage ?: "Could not update password"
                }
            _busy.value = false
        }
    }

    private fun startStaffListeners(isOwner: Boolean) {
        cancelDataListeners()
        launchSafeCollector(authStudentRepo.observeAllStudents()) { list ->
            _data.update { it.copy(students = list, dataError = null) }
        }
        launchSafeCollector(authStudentRepo.observeAllStudentPhotos()) { map ->
            _data.update { it.copy(studentPhotos = map) }
        }
        launchSafeCollector(contentRepo.observeClasses()) { list ->
            _data.update { it.copy(classes = list) }
        }
        launchSafeCollector(contentRepo.observeBatches(null)) { list ->
            _data.update { it.copy(batches = list) }
        }
        launchSafeCollector(contentRepo.observeTimings(null)) { list ->
            _data.update { it.copy(timings = list) }
        }
        launchSafeCollector(contentRepo.observeLiveClasses(null)) { list ->
            _data.update { it.copy(liveClasses = list) }
        }
        launchSafeCollector(contentRepo.observeNotes(null)) { list ->
            _data.update { it.copy(notes = list) }
        }
        launchSafeCollector(contentRepo.observeVideos(null)) { list ->
            _data.update { it.copy(videos = list) }
        }
        launchSafeCollector(contentRepo.observeNotices(null)) { list ->
            _data.update { it.copy(notices = list) }
        }
        launchSafeCollector(contentRepo.observeNotifications(null)) { list ->
            _data.update { it.copy(notifications = list) }
        }
        launchSafeCollector(contentRepo.observeAllAttendance()) { list ->
            _data.update { it.copy(attendance = list) }
        }
        launchSafeCollector(contentRepo.observeAppSettings()) { settings ->
            _data.update { it.copy(appSettings = settings) }
        }
        if (isOwner) {
            launchSafeCollector(authStudentRepo.observeTeachers()) { list ->
                _data.update { it.copy(teachers = list) }
            }
            launchSafeCollector(contentRepo.observeActivityLogs()) { list ->
                _data.update { it.copy(activityLogs = list) }
            }
        }
    }

    private fun startStudentListeners(student: StudentRecord) {
        cancelDataListeners()
        val myClass = student.className
        launchSafeCollector(authStudentRepo.observeStudentById(student.id)) { fresh ->
            if (fresh != null) {
                if (fresh.accountStatus != "ACTIVE") {
                    _sessionState.value = SessionUiState.Suspended("Your account has been suspended by Dheeraj Sir.")
                } else {
                    _sessionState.value = SessionUiState.StudentActive(fresh)
                }
            }
        }
        launchSafeCollector(authStudentRepo.observeStudentPhoto(student.id)) { photo ->
            _data.update { it.copy(myStudentPhotoBase64 = photo?.photoBase64) }
        }
        launchSafeCollector(contentRepo.observeBatches(myClass)) { list ->
            _data.update { it.copy(batches = list) }
        }
        launchSafeCollector(contentRepo.observeTimings(myClass)) { list ->
            _data.update { it.copy(timings = list) }
        }
        launchSafeCollector(contentRepo.observeLiveClasses(myClass)) { list ->
            _data.update { it.copy(liveClasses = list) }
        }
        launchSafeCollector(contentRepo.observeNotes(myClass)) { list ->
            _data.update { it.copy(notes = list) }
        }
        launchSafeCollector(contentRepo.observeVideos(myClass)) { list ->
            _data.update { it.copy(videos = list) }
        }
        launchSafeCollector(contentRepo.observeNotices(myClass)) { list ->
            _data.update { it.copy(notices = list) }
        }
        launchSafeCollector(contentRepo.observeNotifications(myClass)) { list ->
            _data.update { it.copy(notifications = list) }
        }
        launchSafeCollector(contentRepo.observeStudentAttendance(currentUserId)) { list ->
            _data.update { it.copy(attendance = list) }
        }
        launchSafeCollector(contentRepo.observeAppSettings()) { settings ->
            _data.update { it.copy(appSettings = settings) }
        }
    }

    fun observeCommentsForLiveClass(liveClassId: String?) {
        commentListenerJob?.cancel()
        if (liveClassId.isNullOrBlank()) {
            _data.update { it.copy(activeComments = emptyList()) }
            return
        }
        commentListenerJob = launchSafeCollector(contentRepo.observeLiveClassComments(liveClassId)) { list ->
            _data.update { it.copy(activeComments = list) }
        }
    }

    // Two-tier Flow unwrapping: re-throw pure CancellationException, unwrap FirebaseFirestoreException
    private fun <T> launchSafeCollector(flow: Flow<T>, onEach: (T) -> Unit): Job {
        val job = viewModelScope.launch {
            flow
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    Log.w("CoachingVM", "Stream error: ${root.message}", root)
                    _data.update { it.copy(dataError = root.localizedMessage ?: "Sync error") }
                }
                .collect { onEach(it) }
        }
        listenerJobs.add(job)
        return job
    }

    private fun cancelDataListeners() {
        listenerJobs.forEach { it.cancel() }
        listenerJobs.clear()
        commentListenerJob?.cancel()
        commentListenerJob = null
    }

    // --- Student CRUD Actions ---
    fun addStudent(
        fullName: String,
        fatherName: String,
        schoolName: String,
        className: String,
        batchName: String,
        batchTiming: String,
        desiredUsername: String,
        contactNumber: String,
        parentContactNumber: String,
        accountStatus: String,
        photoBase64: String?
    ) {
        viewModelScope.launch {
            _busy.value = true
            authStudentRepo.createStudentAccount(
                fullName = fullName,
                fatherName = fatherName,
                schoolName = schoolName,
                className = className,
                batchName = batchName,
                batchTiming = batchTiming,
                desiredUsername = desiredUsername,
                contactNumber = contactNumber,
                parentContactNumber = parentContactNumber,
                accountStatus = accountStatus,
                photoBase64 = photoBase64
            ).onSuccess { cred ->
                _lastCreatedCredential.value = cred
                contentRepo.logActivity(currentActorName(), currentActorRole(), "CREATE_STUDENT", "Added ${cred.fullName} (@${cred.username}) to ${cred.className} - ${cred.batchTiming}")
                _feedbackMessage.value = "Student account created for ${cred.fullName}"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to create student"
            }
            _busy.value = false
        }
    }

    fun updateStudent(
        student: StudentRecord,
        fullName: String,
        fatherName: String,
        schoolName: String,
        className: String,
        batchName: String,
        batchTiming: String,
        contactNumber: String,
        parentContactNumber: String,
        accountStatus: String,
        newPhotoBase64: String?,
        removePhoto: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            authStudentRepo.updateStudentDetails(
                student, fullName, fatherName, schoolName, className, batchName, batchTiming,
                contactNumber, parentContactNumber, accountStatus, newPhotoBase64, removePhoto
            ).onSuccess {
                contentRepo.logActivity(currentActorName(), currentActorRole(), "UPDATE_STUDENT", "Updated $fullName ($className, $batchTiming)")
                _feedbackMessage.value = "Student details updated."
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to update student"
            }
            _busy.value = false
        }
    }

    fun resetStudentPassword(student: StudentRecord, onNewTempPassword: (String) -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            authStudentRepo.resetStudentPassword(student)
                .onSuccess { tempPass ->
                    contentRepo.logActivity(currentActorName(), currentActorRole(), "RESET_PASSWORD", "Reset password for ${student.fullName} (@${student.username})")
                    onNewTempPassword(tempPass)
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Password reset failed"
                }
            _busy.value = false
        }
    }

    fun deleteStudent(student: StudentRecord, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            authStudentRepo.deleteStudent(student)
                .onSuccess {
                    contentRepo.logActivity(currentActorName(), currentActorRole(), "DELETE_STUDENT", "Deleted ${student.fullName} (@${student.username})")
                    _feedbackMessage.value = "Removed ${student.fullName}"
                    onDone()
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Failed to remove student"
                }
            _busy.value = false
        }
    }

    // --- Bulk Student Import Actions ---
    fun updateBulkDraft(
        rawInput: String = _bulkState.value.rawInput,
        defaultClass: String = _bulkState.value.defaultClass,
        defaultBatch: String = _bulkState.value.defaultBatch,
        defaultBatchTiming: String = _bulkState.value.defaultBatchTiming,
        defaultSchoolName: String = _bulkState.value.defaultSchoolName,
        skipDuplicates: Boolean = _bulkState.value.skipDuplicates
    ) {
        _bulkState.update {
            it.copy(
                rawInput = rawInput,
                defaultClass = defaultClass,
                defaultBatch = defaultBatch,
                defaultBatchTiming = defaultBatchTiming,
                defaultSchoolName = defaultSchoolName,
                skipDuplicates = skipDuplicates
            )
        }
    }

    fun loadBulkSampleTemplate() {
        updateBulkDraft(
            rawInput = BulkStudentParser.SAMPLE_TEMPLATE,
            defaultClass = "10th",
            defaultBatch = "Morning Batch",
            defaultBatchTiming = "7:00 AM - 8:30 AM"
        )
    }

    fun parseBulkInput(): Boolean {
        val st = _bulkState.value
        val parsed = BulkStudentParser.parseRawText(
            rawText = st.rawInput,
            defaultClass = st.defaultClass,
            defaultBatch = st.defaultBatch,
            defaultBatchTiming = st.defaultBatchTiming,
            defaultSchoolName = st.defaultSchoolName,
            existingStudents = _data.value.students
        )
        if (parsed.isEmpty()) {
            _feedbackMessage.value = "Paste or upload at least one student row first."
            return false
        }
        _bulkState.update { it.copy(previewRows = parsed, lastResult = null) }
        return true
    }

    fun updateBulkPreviewRow(rowIndex: Int, updatedRow: BulkStudentRow) {
        val current = _bulkState.value.previewRows.toMutableList()
        val idx = current.indexOfFirst { it.rowIndex == rowIndex }
        if (idx >= 0) {
            current[idx] = updatedRow
            val revalidated = BulkStudentParser.revalidateRows(current, _data.value.students)
            _bulkState.update { it.copy(previewRows = revalidated) }
        }
    }

    fun removeBulkPreviewRow(rowIndex: Int) {
        val remaining = _bulkState.value.previewRows.filterNot { it.rowIndex == rowIndex }
        val revalidated = BulkStudentParser.revalidateRows(remaining, _data.value.students)
        _bulkState.update { it.copy(previewRows = revalidated) }
    }

    fun executeBulkImport(onComplete: () -> Unit) {
        val st = _bulkState.value
        if (st.previewRows.isEmpty()) return
        viewModelScope.launch {
            _bulkState.update { it.copy(isImporting = true) }
            authStudentRepo.bulkCreateStudents(st.previewRows, st.skipDuplicates)
                .onSuccess { result ->
                    _bulkState.update { it.copy(isImporting = false, lastResult = result) }
                    contentRepo.logActivity(
                        currentActorName(),
                        currentActorRole(),
                        "BULK_IMPORT",
                        "Created ${result.succeeded.size} students (${result.failed.size} failed, ${result.skippedDuplicates} duplicates skipped)"
                    )
                    _feedbackMessage.value = "Created ${result.succeeded.size} accounts (${result.failed.size} failed)"
                    onComplete()
                }
                .onFailure { err ->
                    _bulkState.update { it.copy(isImporting = false) }
                    _feedbackMessage.value = err.localizedMessage ?: "Bulk import failed"
                }
        }
    }

    fun retryFailedBulkRows() {
        val prev = _bulkState.value.lastResult ?: return
        val retryRows = prev.failed.map { it.row.copy(status = BulkRowStatus.VALID) }
        if (retryRows.isEmpty()) return
        viewModelScope.launch {
            _bulkState.update { it.copy(isImporting = true) }
            authStudentRepo.bulkCreateStudents(retryRows, skipDuplicates = false)
                .onSuccess { retryResult ->
                    val merged = BulkImportResult(
                        succeeded = prev.succeeded + retryResult.succeeded,
                        failed = retryResult.failed,
                        skippedDuplicates = prev.skippedDuplicates
                    )
                    _bulkState.update { it.copy(isImporting = false, lastResult = merged) }
                    _feedbackMessage.value = "Retry finished: ${retryResult.succeeded.size} more created"
                }
                .onFailure { err ->
                    _bulkState.update { it.copy(isImporting = false) }
                    _feedbackMessage.value = err.localizedMessage ?: "Retry failed"
                }
        }
    }

    // --- Classes, Batches, Timings, Live Classes, Notes, Videos, Notices, Attendance, Teachers, Settings ---
    fun saveClass(id: String?, name: String, description: String, order: Long) {
        runMutation("Saved class $name") {
            contentRepo.saveClass(id, name, description, order)
        }
    }

    fun deleteClass(id: String) = runMutation("Class removed") { contentRepo.deleteClass(id) }

    fun saveBatch(
        id: String?,
        batchName: String,
        className: String,
        teacherName: String,
        daysOfWeek: String,
        startTime: String,
        endTime: String,
        batchTiming: String,
        room: String,
        status: String
    ) {
        runMutation("Saved batch $batchName ($className)") {
            contentRepo.saveBatch(id, batchName, className, teacherName, daysOfWeek, startTime, endTime, batchTiming, room, status)
        }
    }

    fun deleteBatch(id: String) = runMutation("Batch removed") { contentRepo.deleteBatch(id) }

    fun publishTodayTiming(
        targetClass: String,
        targetBatch: String,
        dateText: String,
        startTime: String,
        endTime: String,
        timingDisplay: String,
        teacherName: String,
        message: String,
        showInTicker: Boolean
    ) {
        runMutation("Today's timing published!") {
            contentRepo.publishTimingAnnouncement(
                targetClass, targetBatch, dateText, startTime, endTime, timingDisplay, teacherName, message, showInTicker
            ).also {
                if (it.isSuccess) {
                    contentRepo.logActivity(currentActorName(), currentActorRole(), "PUBLISH_TIMING", "$targetClass ($targetBatch): $timingDisplay")
                }
            }
        }
    }

    fun deleteTiming(id: String) = runMutation("Timing removed") { contentRepo.deleteTiming(id) }

    fun saveLiveClass(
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
    ) {
        runMutation("Live class saved") {
            contentRepo.saveLiveClass(
                id, title, description, targetClass, targetBatch, teacherName,
                scheduledDate, startTime, endTime, streamUrl, status, commentsEnabled
            )
        }
    }

    fun updateLiveClassStatus(liveClassId: String, status: String, commentsEnabled: Boolean) {
        runMutation("Live class updated to $status") {
            contentRepo.updateLiveClassStatus(liveClassId, status, commentsEnabled)
        }
    }

    fun postComment(liveClassId: String, message: String) {
        if (message.isBlank()) return
        viewModelScope.launch {
            contentRepo.postLiveClassComment(liveClassId, currentActorName(), currentActorRole(), message)
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to post comment" }
        }
    }

    fun togglePinComment(liveClassId: String, commentId: String, pinned: Boolean) {
        viewModelScope.launch {
            contentRepo.togglePinComment(liveClassId, commentId, pinned)
        }
    }

    fun deleteComment(liveClassId: String, commentId: String) {
        viewModelScope.launch {
            contentRepo.deleteComment(liveClassId, commentId)
        }
    }

    fun saveNote(
        title: String,
        subject: String,
        targetClass: String,
        targetBatch: String,
        chapter: String,
        description: String,
        fileUrl: String,
        fileType: String,
        fileName: String
    ) {
        runMutation("Note published!") {
            contentRepo.saveNote(title, subject, targetClass, targetBatch, chapter, description, fileUrl, fileType, fileName)
        }
    }

    fun deleteNote(id: String) = runMutation("Note deleted") { contentRepo.deleteNote(id) }

    fun saveVideo(
        title: String,
        description: String,
        subject: String,
        targetClass: String,
        targetBatch: String,
        chapter: String,
        videoUrl: String,
        provider: String
    ) {
        runMutation("Video lesson published!") {
            contentRepo.saveVideo(title, description, subject, targetClass, targetBatch, chapter, videoUrl, provider)
        }
    }

    fun deleteVideo(id: String) = runMutation("Video deleted") { contentRepo.deleteVideo(id) }

    fun saveNotice(
        title: String,
        description: String,
        noticeType: String,
        priority: String,
        targetClass: String,
        targetBatch: String,
        showInTicker: Boolean,
        expiryDate: String
    ) {
        runMutation("Notice published!") {
            contentRepo.saveNotice(title, description, noticeType, priority, targetClass, targetBatch, showInTicker, expiryDate)
                .also {
                    if (it.isSuccess) {
                        contentRepo.logActivity(currentActorName(), currentActorRole(), "PUBLISH_NOTICE", "$title ($targetClass)")
                    }
                }
        }
    }

    fun archiveNotice(id: String, archived: Boolean) {
        runMutation(if (archived) "Notice archived" else "Notice restored") {
            contentRepo.archiveNotice(id, archived)
        }
    }

    fun deleteNotice(id: String) = runMutation("Notice deleted") { contentRepo.deleteNotice(id) }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            contentRepo.markNotificationRead(notificationId)
        }
    }

    fun markAttendance(student: StudentRecord, dateKey: String, status: String) {
        viewModelScope.launch {
            contentRepo.markAttendance(student, dateKey, status)
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to save attendance" }
        }
    }

    fun saveTeacher(
        teacherDocId: String?,
        uidField: String,
        fullName: String,
        email: String,
        subject: String,
        assignedClasses: List<String>,
        assignedBatches: List<String>,
        permissions: List<String>,
        status: String
    ) {
        runMutation("Teacher saved") {
            authStudentRepo.saveTeacher(
                teacherDocId, uidField, fullName, email, subject, assignedClasses, assignedBatches, permissions, status
            ).also {
                if (it.isSuccess) {
                    contentRepo.logActivity(currentActorName(), currentActorRole(), "SAVE_TEACHER", "Updated teacher $fullName (${permissions.size} permissions)")
                }
            }
        }
    }

    fun deleteTeacher(id: String) = runMutation("Teacher removed") { authStudentRepo.deleteTeacher(id) }

    fun saveAppSettings(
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
    ) {
        runMutation("Settings saved") {
            contentRepo.saveAppSettings(
                coachingName, shortName, tagline, contactPhone, contactEmail,
                address, tickerHeadline, reminderOffsets, allowStudentPhotoEdit, whatsappConfigured
            ).also {
                if (it.isSuccess) {
                    contentRepo.logActivity(currentActorName(), currentActorRole(), "UPDATE_SETTINGS", "Updated coaching settings & ticker")
                }
            }
        }
    }

    private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _busy.value = true
            block()
                .onSuccess { _feedbackMessage.value = successMessage }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Operation failed" }
            _busy.value = false
        }
    }

    override fun onCleared() {
        super.onCleared()
        cancelDataListeners()
    }
}
