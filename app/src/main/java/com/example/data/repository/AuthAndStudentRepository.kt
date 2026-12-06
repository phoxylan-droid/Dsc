package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.BulkImportFailure
import com.example.data.model.BulkImportResult
import com.example.data.model.BulkRowStatus
import com.example.data.model.BulkStudentRow
import com.example.data.model.CredentialClaim
import com.example.data.model.GeneratedStudentCredential
import com.example.data.model.StudentPhotoRecord
import com.example.data.model.StudentRecord
import com.example.data.model.TeacherRecord
import com.example.data.model.UserSessionProfile
import com.example.data.security.CredentialCrypto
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
import java.util.Locale

sealed interface ResolvedRoleSession {
    data class Owner(val uid: String, val displayName: String, val email: String) : ResolvedRoleSession
    data class Teacher(val teacher: TeacherRecord) : ResolvedRoleSession
    data class Student(val student: StudentRecord, val mustChangePassword: Boolean) : ResolvedRoleSession
    data class Suspended(val reason: String) : ResolvedRoleSession
    data object NeedsStudentLogin : ResolvedRoleSession
}

class AuthAndStudentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAP_OWNER_EMAIL = "seemamukati06@gmail.com"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    suspend fun resolveCurrentSession(): Result<ResolvedRoleSession> {
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
            val uid = user.uid
            val email = user.email.orEmpty()
            val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Dheeraj Sir"

            // 1. Check Owner (verified bootstrap email or admins/{uid})
            val isBootstrapOwner = email.equals(BOOTSTRAP_OWNER_EMAIL, ignoreCase = true) && user.isEmailVerified
            val adminSnap = try {
                db.collection("admins").document(uid).get().await()
            } catch (_: Exception) {
                null
            }
            if (isBootstrapOwner || (adminSnap != null && adminSnap.exists())) {
                if (isBootstrapOwner && (adminSnap == null || !adminSnap.exists())) {
                    // Ensure owner record exists cleanly
                    val adminPayload = mapOf(
                        "uid" to uid,
                        "email" to email,
                        "displayName" to displayName,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    runCatching { db.collection("admins").document(uid).set(adminPayload).await() }
                }
                return Result.success(ResolvedRoleSession.Owner(uid, displayName, email))
            }

            // 2. Check Teacher
            val teacherSnap = try {
                db.collection("teachers").document(uid).get().await()
            } catch (_: Exception) {
                null
            }
            if (teacherSnap != null && teacherSnap.exists()) {
                val teacher = teacherSnap.toObject(TeacherRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (teacher != null) {
                    if (teacher.status != "ACTIVE") {
                        return Result.success(ResolvedRoleSession.Suspended("Your teacher account is inactive. Contact Dheeraj Sir."))
                    }
                    return Result.success(ResolvedRoleSession.Teacher(teacher))
                }
            }

            // 3. Check linked Student session in users/{uid}
            val userSnap = try {
                db.collection("users").document(uid).get().await()
            } catch (_: Exception) {
                null
            }
            if (userSnap != null && userSnap.exists()) {
                val session = userSnap.toObject(UserSessionProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (session != null && session.role == "STUDENT" && session.studentId.isNotBlank()) {
                    val studentSnap = db.collection("students").document(session.studentId).get().await()
                    val student = studentSnap.toObject(StudentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (student != null) {
                        if (student.accountStatus != "ACTIVE") {
                            return Result.success(ResolvedRoleSession.Suspended("Your student account is suspended. Please contact Dheeraj Sir Coaching."))
                        }
                        return Result.success(ResolvedRoleSession.Student(student, student.mustChangePassword))
                    }
                }
            }

            Result.success(ResolvedRoleSession.NeedsStudentLogin)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    suspend fun loginStudentWithCredentials(rawUsername: String, password: String): Result<ResolvedRoleSession> {
        val username = rawUsername.trim().lowercase(Locale.ROOT)
        if (username.length < 2 || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter both username and password."))
        }
        val claimPath = "credential_claims/$username"
        return try {
            val uid = requireUserId()
            val claimRef = db.collection("credential_claims").document(username)
            val claimSnap = claimRef.get().await()
            if (!claimSnap.exists()) {
                return Result.failure(IllegalArgumentException("Invalid username or password."))
            }
            val claim = claimSnap.toObject(CredentialClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Account data unavailable."))

            if (claim.accountStatus != "ACTIVE") {
                return Result.success(ResolvedRoleSession.Suspended("Your account is suspended. Contact Dheeraj Sir Coaching."))
            }

            if (claim.claimedByUid.isNotBlank() && claim.claimedByUid != uid) {
                return Result.failure(IllegalStateException("This username is already linked to another Google account. Ask Dheeraj Sir to reset access."))
            }

            if (!CredentialCrypto.verifyPassword(password, claim.passwordSalt, claim.passwordHash)) {
                return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
            }

            // Bind claim & student record if first time claiming
            if (claim.claimedByUid.isBlank()) {
                claimRef.update(
                    mapOf(
                        "claimedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("students").document(claim.studentId).update(
                    mapOf(
                        "linkedUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                runCatching {
                    db.collection("student_photos").document(claim.studentId).update(
                        mapOf(
                            "linkedUid" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val studentSnap = db.collection("students").document(claim.studentId).get().await()
            val student = studentSnap.toObject(StudentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Student profile not found."))

            if (student.accountStatus != "ACTIVE") {
                return Result.success(ResolvedRoleSession.Suspended("Your account is suspended. Contact Dheeraj Sir Coaching."))
            }

            // Save or update users/{uid} session profile with role = STUDENT
            val userDocRef = db.collection("users").document(uid)
            val existingUser = runCatching { userDocRef.get().await() }.getOrNull()
            if (existingUser == null || !existingUser.exists()) {
                val userMap = mapOf(
                    "uid" to uid,
                    "role" to "STUDENT",
                    "studentId" to student.id,
                    "username" to student.username,
                    "displayName" to student.fullName,
                    "email" to (auth.currentUser?.email ?: ""),
                    "className" to student.className,
                    "batchName" to student.batchName,
                    "accountStatus" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDocRef.set(userMap).await()
            } else {
                userDocRef.update(
                    mapOf(
                        "studentId" to student.id,
                        "username" to student.username,
                        "displayName" to student.fullName,
                        "className" to student.className,
                        "batchName" to student.batchName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(ResolvedRoleSession.Student(student, claim.mustChangePassword || student.mustChangePassword))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, claimPath)
            Result.failure(e)
        }
    }

    suspend fun changeOwnStudentPassword(
        username: String,
        studentId: String,
        newPassword: String
    ): Result<Unit> {
        if (!CredentialCrypto.isStrongPassword(newPassword)) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters and include letters and numbers."))
        }
        val cleanUsername = username.trim().lowercase(Locale.ROOT)
        val path = "credential_claims/$cleanUsername"
        return try {
            requireUserId()
            val salt = CredentialCrypto.generateSalt()
            val hash = CredentialCrypto.hashPassword(newPassword, salt)
            db.collection("credential_claims").document(cleanUsername).update(
                mapOf(
                    "passwordHash" to hash,
                    "passwordSalt" to salt,
                    "mustChangePassword" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                db.collection("students").document(studentId).update(
                    mapOf(
                        "mustChangePassword" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAllStudents(): Flow<List<StudentRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("students")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, uid, "students")
                    throw error
                }
        )
    }

    fun observeStudentById(studentId: String): Flow<StudentRecord?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("students").document(studentId)
                .snapshots()
                .map { snap -> snap.toObject(StudentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, uid, "students/$studentId")
                    throw error
                }
        )
    }

    fun observeStudentPhoto(studentId: String): Flow<StudentPhotoRecord?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("student_photos").document(studentId)
                .snapshots()
                .map { snap -> snap.toObject(StudentPhotoRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, uid, "student_photos/$studentId")
                    throw error
                }
        )
    }

    fun observeAllStudentPhotos(): Flow<Map<String, String>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("student_photos")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudentPhotoRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associate { it.studentId to it.photoBase64 }
                }
                .catch { error ->
                    logStreamError(error, uid, "student_photos")
                    throw error
                }
        )
    }

    suspend fun createStudentAccount(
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
    ): Result<GeneratedStudentCredential> {
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim()
            val cleanFather = fatherName.trim()
            val cleanClass = className.trim()
            val cleanBatch = batchName.trim().ifBlank { "Regular Batch" }
            val cleanTiming = batchTiming.trim()
            require(cleanName.length >= 2) { "Student name must be at least 2 characters." }
            require(cleanFather.length >= 2) { "Father's name must be at least 2 characters." }
            require(cleanClass.isNotBlank()) { "Class is required." }
            require(cleanTiming.isNotBlank()) { "Batch timing is required." }

            // Ensure username uniqueness
            val existingClaims = db.collection("credential_claims").get().await().documents.map { it.id }.toSet()
            val candidate = desiredUsername.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9._-]"), "")
            val finalUsername = if (candidate.length >= 2 && candidate !in existingClaims) {
                candidate
            } else {
                CredentialCrypto.generateUniqueUsername(cleanName, existingClaims)
            }
            val tempPassword = CredentialCrypto.generateTemporaryPassword(finalUsername)
            val salt = CredentialCrypto.generateSalt()
            val passwordHash = CredentialCrypto.hashPassword(tempPassword, salt)

            val studentDoc = db.collection("students").document()
            val studentId = studentDoc.id
            val studentPayload = mapOf(
                "fullName" to cleanName,
                "fatherName" to cleanFather,
                "username" to finalUsername,
                "schoolName" to schoolName.trim(),
                "className" to cleanClass,
                "batchName" to cleanBatch,
                "batchTiming" to cleanTiming,
                "photoUrl" to "",
                "contactNumber" to contactNumber.trim(),
                "parentContactNumber" to parentContactNumber.trim(),
                "accountStatus" to if (accountStatus == "SUSPENDED") "SUSPENDED" else "ACTIVE",
                "mustChangePassword" to true,
                "linkedUid" to "",
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val claimPayload = mapOf(
                "username" to finalUsername,
                "studentId" to studentId,
                "passwordHash" to passwordHash,
                "passwordSalt" to salt,
                "claimedByUid" to "",
                "accountStatus" to if (accountStatus == "SUSPENDED") "SUSPENDED" else "ACTIVE",
                "mustChangePassword" to true,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(studentDoc, studentPayload)
            batch.set(db.collection("credential_claims").document(finalUsername), claimPayload)
            if (!photoBase64.isNullOrBlank()) {
                val photoPayload = mapOf(
                    "studentId" to studentId,
                    "linkedUid" to "",
                    "photoBase64" to photoBase64,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(db.collection("student_photos").document(studentId), photoPayload)
            }
            batch.commit().await()

            Result.success(
                GeneratedStudentCredential(
                    studentId = studentId,
                    fullName = cleanName,
                    fatherName = cleanFather,
                    className = cleanClass,
                    batchName = cleanBatch,
                    batchTiming = cleanTiming,
                    username = finalUsername,
                    temporaryPassword = tempPassword,
                    accountStatus = if (accountStatus == "SUSPENDED") "SUSPENDED" else "ACTIVE"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "students")
            Result.failure(e)
        }
    }

    suspend fun updateStudentDetails(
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
        removePhoto: Boolean
    ): Result<Unit> {
        val path = "students/${student.id}"
        return try {
            val uid = requireUserId()
            require(student.id.isNotBlank()) { "Student ID is required." }
            val cleanStatus = if (accountStatus == "SUSPENDED") "SUSPENDED" else "ACTIVE"
            val updateMap = mapOf(
                "fullName" to fullName.trim(),
                "fatherName" to fatherName.trim(),
                "schoolName" to schoolName.trim(),
                "className" to className.trim(),
                "batchName" to batchName.trim().ifBlank { "Regular Batch" },
                "batchTiming" to batchTiming.trim(),
                "contactNumber" to contactNumber.trim(),
                "parentContactNumber" to parentContactNumber.trim(),
                "accountStatus" to cleanStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("students").document(student.id).update(updateMap).await()

            // Sync account status on credential_claims and users/{linkedUid}
            if (student.username.isNotBlank()) {
                runCatching {
                    db.collection("credential_claims").document(student.username.lowercase(Locale.ROOT)).update(
                        mapOf("accountStatus" to cleanStatus, "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            }
            if (student.linkedUid.isNotBlank()) {
                runCatching {
                    db.collection("users").document(student.linkedUid).update(
                        mapOf(
                            "displayName" to fullName.trim(),
                            "className" to className.trim(),
                            "batchName" to batchName.trim().ifBlank { "Regular Batch" },
                            "accountStatus" to cleanStatus,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            if (removePhoto) {
                runCatching { db.collection("student_photos").document(student.id).delete().await() }
            } else if (!newPhotoBase64.isNullOrBlank()) {
                val photoPayload = mapOf(
                    "studentId" to student.id,
                    "linkedUid" to student.linkedUid,
                    "photoBase64" to newPhotoBase64,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("student_photos").document(student.id).set(photoPayload).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetStudentPassword(student: StudentRecord): Result<String> {
        val uname = student.username.trim().lowercase(Locale.ROOT)
        val path = "credential_claims/$uname"
        return try {
            requireUserId()
            val newTempPassword = CredentialCrypto.generateTemporaryPassword(uname)
            val salt = CredentialCrypto.generateSalt()
            val hash = CredentialCrypto.hashPassword(newTempPassword, salt)
            db.collection("credential_claims").document(uname).update(
                mapOf(
                    "passwordHash" to hash,
                    "passwordSalt" to salt,
                    "mustChangePassword" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("students").document(student.id).update(
                mapOf(
                    "mustChangePassword" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(newTempPassword)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(student: StudentRecord): Result<Unit> {
        val path = "students/${student.id}"
        return try {
            requireUserId()
            db.collection("students").document(student.id).delete().await()
            if (student.username.isNotBlank()) {
                runCatching { db.collection("credential_claims").document(student.username.lowercase(Locale.ROOT)).delete().await() }
            }
            runCatching { db.collection("student_photos").document(student.id).delete().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun bulkCreateStudents(
        rows: List<BulkStudentRow>,
        skipDuplicates: Boolean = true
    ): Result<BulkImportResult> {
        return try {
            val uid = requireUserId()
            val existingClaims = db.collection("credential_claims").get().await().documents.map { it.id.lowercase(Locale.ROOT) }.toMutableSet()

            val succeeded = mutableListOf<GeneratedStudentCredential>()
            val failed = mutableListOf<BulkImportFailure>()
            var skippedDuplicates = 0

            val candidateRows = rows.filter { row ->
                if (row.status == BulkRowStatus.DUPLICATE && skipDuplicates) {
                    skippedDuplicates++
                    false
                } else {
                    true
                }
            }

            // Process sequentially in controlled chunks with exact per-row failure tracking
            for (row in candidateRows) {
                if (row.status == BulkRowStatus.NEEDS_CORRECTION) {
                    failed.add(BulkImportFailure(row, row.issueReason.ifBlank { "Invalid row data" }))
                    continue
                }
                val cleanName = row.fullName.trim()
                val cleanFather = row.fatherName.trim()
                val cleanClass = row.className.trim()
                val cleanBatch = row.batchName.trim().ifBlank { "Regular Batch" }
                val cleanTiming = row.batchTiming.trim()

                if (cleanName.length < 2 || cleanFather.length < 2 || cleanClass.isBlank() || cleanTiming.isBlank()) {
                    failed.add(BulkImportFailure(row, "Missing required fields (name, father, class, or timing)"))
                    continue
                }

                try {
                    val requestedUname = row.username.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9._-]"), "")
                    val finalUsername = if (requestedUname.length >= 2 && requestedUname !in existingClaims) {
                        requestedUname
                    } else {
                        CredentialCrypto.generateUniqueUsername(cleanName, existingClaims)
                    }
                    existingClaims.add(finalUsername)

                    val tempPassword = row.temporaryPassword.ifBlank {
                        CredentialCrypto.generateTemporaryPassword(finalUsername)
                    }
                    val salt = CredentialCrypto.generateSalt()
                    val passwordHash = CredentialCrypto.hashPassword(tempPassword, salt)

                    val studentDoc = db.collection("students").document()
                    val studentId = studentDoc.id
                    val studentPayload = mapOf(
                        "fullName" to cleanName,
                        "fatherName" to cleanFather,
                        "username" to finalUsername,
                        "schoolName" to row.schoolName.trim(),
                        "className" to cleanClass,
                        "batchName" to cleanBatch,
                        "batchTiming" to cleanTiming,
                        "photoUrl" to "",
                        "contactNumber" to "",
                        "parentContactNumber" to "",
                        "accountStatus" to "ACTIVE",
                        "mustChangePassword" to true,
                        "linkedUid" to "",
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    val claimPayload = mapOf(
                        "username" to finalUsername,
                        "studentId" to studentId,
                        "passwordHash" to passwordHash,
                        "passwordSalt" to salt,
                        "claimedByUid" to "",
                        "accountStatus" to "ACTIVE",
                        "mustChangePassword" to true,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )

                    val batch = db.batch()
                    batch.set(studentDoc, studentPayload)
                    batch.set(db.collection("credential_claims").document(finalUsername), claimPayload)
                    batch.commit().await()

                    succeeded.add(
                        GeneratedStudentCredential(
                            studentId = studentId,
                            fullName = cleanName,
                            fatherName = cleanFather,
                            className = cleanClass,
                            batchName = cleanBatch,
                            batchTiming = cleanTiming,
                            username = finalUsername,
                            temporaryPassword = tempPassword,
                            accountStatus = "ACTIVE"
                        )
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.CREATE, "students/bulk_row_${row.rowIndex}")
                    failed.add(BulkImportFailure(row, e.localizedMessage ?: "Failed to create account"))
                }
            }

            Result.success(BulkImportResult(succeeded, failed, skippedDuplicates))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "students/bulk_import")
            Result.failure(e)
        }
    }

    // --- Teachers Management (Owner only) ---

    fun observeTeachers(): Flow<List<TeacherRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teachers")
                .snapshots()
                .map { snap -> snap.toObjects(TeacherRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, uid, "teachers")
                    throw error
                }
        )
    }

    suspend fun saveTeacher(
        teacherDocId: String?,
        uidField: String,
        fullName: String,
        email: String,
        subject: String,
        assignedClasses: List<String>,
        assignedBatches: List<String>,
        permissions: List<String>,
        status: String
    ): Result<Unit> {
        val docRef = if (teacherDocId.isNullOrBlank()) {
            if (uidField.isNotBlank()) db.collection("teachers").document(uidField.trim())
            else db.collection("teachers").document()
        } else {
            db.collection("teachers").document(teacherDocId)
        }
        return try {
            val actorUid = requireUserId()
            val cleanStatus = if (status == "INACTIVE") "INACTIVE" else "ACTIVE"
            if (teacherDocId.isNullOrBlank()) {
                val payload = mapOf(
                    "uid" to uidField.trim(),
                    "fullName" to fullName.trim(),
                    "email" to email.trim(),
                    "subject" to subject.trim(),
                    "assignedClasses" to assignedClasses.take(30),
                    "assignedBatches" to assignedBatches.take(30),
                    "permissions" to permissions.take(20),
                    "status" to cleanStatus,
                    "createdBy" to actorUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "uid" to uidField.trim(),
                        "fullName" to fullName.trim(),
                        "email" to email.trim(),
                        "subject" to subject.trim(),
                        "assignedClasses" to assignedClasses.take(30),
                        "assignedBatches" to assignedBatches.take(30),
                        "permissions" to permissions.take(20),
                        "status" to cleanStatus,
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

    suspend fun deleteTeacher(teacherId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("teachers").document(teacherId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "teachers/$teacherId")
            Result.failure(e)
        }
    }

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
}
