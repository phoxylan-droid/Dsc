package com.example.data.security

import com.example.data.model.BulkRowStatus
import com.example.data.model.BulkStudentRow
import com.example.data.model.GeneratedStudentCredential
import com.example.data.model.StudentRecord
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CredentialCrypto {
    private val secureRandom = SecureRandom()
    private val upperChars = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private val lowerChars = "abcdefghijkmnpqrstuvwxyz"
    private val digitChars = "23456789"
    private val symbolChars = "@#$%&*"

    fun generateSalt(byteCount: Int = 12): String {
        val bytes = ByteArray(byteCount)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$password".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(password: String, salt: String, expectedHash: String): Boolean {
        val actual = hashPassword(password, salt)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    /**
     * Generates a clean, memorable unique username from the student's first name (and full name fallback),
     * checking against both existing usernames and usernames already allocated in the current batch.
     */
    fun generateUniqueUsername(
        fullName: String,
        existingUsernames: Set<String>
    ): String {
        val normalizedLower = existingUsernames.map { it.lowercase(Locale.ROOT) }.toSet()
        val parts = fullName.trim().lowercase(Locale.ROOT)
            .split(Regex("\\s+"))
            .map { it.replace(Regex("[^a-z0-9]"), "") }
            .filter { it.isNotBlank() }

        val firstName = parts.firstOrNull()?.take(16) ?: "student"
        val fullCompact = parts.joinToString("").take(22)

        val base = if (firstName.length >= 3) firstName else fullCompact.ifBlank { "student" }
        if (base !in normalizedLower) return base

        if (fullCompact.length > base.length && fullCompact !in normalizedLower) {
            return fullCompact
        }

        var counter = 2
        while (counter < 10000) {
            val suffix = if (counter < 10) "0$counter" else "$counter"
            val candidate = "${base.take(18)}$suffix"
            if (candidate !in normalizedLower) return candidate
            counter++
        }
        return "${base.take(12)}${System.currentTimeMillis() % 10000}"
    }

    /**
     * Generates a strong, unique random temporary password combining username prefix + random secure tokens
     * so each student gets a distinct, non-guessable password (never just plain name or father's name).
     */
    fun generateTemporaryPassword(username: String): String {
        val prefix = username.replace(Regex("[^a-zA-Z0-9]"), "").take(4).ifBlank { "dsc" }
            .replaceFirstChar { it.uppercaseChar() }
        val digits = (1..4).map { digitChars[secureRandom.nextInt(digitChars.length)] }.joinToString("")
        val sym = symbolChars[secureRandom.nextInt(symbolChars.length)]
        val tailUpper = upperChars[secureRandom.nextInt(upperChars.length)]
        val tailLower = lowerChars[secureRandom.nextInt(lowerChars.length)]
        return "$prefix$sym$digits$tailUpper$tailLower"
    }

    fun isStrongPassword(password: String): Boolean {
        return password.length >= 6 &&
            password.any { it.isDigit() } &&
            password.any { it.isLetter() }
    }
}

object BulkStudentParser {

    val SAMPLE_TEMPLATE: String = """
        Student Name, Father Name, Class, Batch, Timing
        Rahul Sharma, Suresh Sharma, 10th, Morning Batch, 7:00 AM - 8:30 AM
        Aman Verma, Rajesh Verma, 10th, Morning Batch, 7:00 AM - 8:30 AM
        Priya Patel, Mahesh Patel, 9th, Evening Batch, 5:00 PM - 6:30 PM
    """.trimIndent()

    private val headerKeywords = setOf(
        "student name", "name", "full name", "father name", "father's name",
        "guardian name", "class", "standard", "grade", "batch", "section", "timing", "batch time", "time"
    )

    fun parseRawText(
        rawText: String,
        defaultClass: String,
        defaultBatch: String,
        defaultBatchTiming: String,
        defaultSchoolName: String,
        existingStudents: List<StudentRecord>
    ): List<BulkStudentRow> {
        val lines = rawText
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        if (lines.isEmpty()) return emptyList()

        val firstParts = splitRow(lines.first())
        val hasHeader = firstParts.count { part ->
            headerKeywords.any { kw -> part.lowercase(Locale.ROOT) == kw }
        } >= 2

        val headerMap = if (hasHeader) detectHeaderIndices(firstParts) else null
        val dataLines = if (hasHeader) lines.drop(1) else lines

        val allocatedUsernames = existingStudents.map { it.username.lowercase(Locale.ROOT) }.toMutableSet()
        val existingIdentityKeys = existingStudents.map {
            identityKey(it.fullName, it.fatherName, it.className)
        }.toMutableSet()
        val seenInCurrentImport = mutableSetOf<String>()

        return dataLines.mapIndexed { idx, line ->
            val cols = splitRow(line)
            val fullName: String
            val fatherName: String
            var className: String
            var batchName: String
            var batchTiming: String

            if (headerMap != null) {
                fullName = cols.getOrNull(headerMap.nameIdx)?.trim().orEmpty()
                fatherName = cols.getOrNull(headerMap.fatherIdx)?.trim().orEmpty()
                className = cols.getOrNull(headerMap.classIdx)?.trim().orEmpty().ifBlank { defaultClass.trim() }
                batchName = cols.getOrNull(headerMap.batchIdx)?.trim().orEmpty().ifBlank { defaultBatch.trim() }
                batchTiming = cols.getOrNull(headerMap.timingIdx)?.trim().orEmpty().ifBlank { defaultBatchTiming.trim() }
            } else {
                fullName = cols.getOrNull(0)?.trim().orEmpty()
                fatherName = cols.getOrNull(1)?.trim().orEmpty()
                val col2 = cols.getOrNull(2)?.trim().orEmpty()
                val col3 = cols.getOrNull(3)?.trim().orEmpty()
                val col4 = cols.getOrNull(4)?.trim().orEmpty()

                // Smart detection: if column 2 looks like a time (e.g. "7:00 AM"), treat it as timing!
                if (cols.size == 3 && looksLikeTiming(col2)) {
                    className = defaultClass.trim()
                    batchName = defaultBatch.trim()
                    batchTiming = col2
                } else {
                    className = col2.ifBlank { defaultClass.trim() }
                    if (cols.size == 4 && looksLikeTiming(col3)) {
                        batchName = defaultBatch.trim().ifBlank { col3 }
                        batchTiming = col3
                    } else {
                        batchName = col3.ifBlank { defaultBatch.trim() }
                        batchTiming = col4.ifBlank { defaultBatchTiming.trim() }
                    }
                }
            }

            if (batchName.isBlank() && batchTiming.isNotBlank()) {
                batchName = batchTiming
            }
            if (batchTiming.isBlank() && batchName.isNotBlank()) {
                batchTiming = defaultBatchTiming.trim().ifBlank { batchName }
            }

            val issues = mutableListOf<String>()
            if (fullName.length < 2) issues.add("Missing student name")
            if (fatherName.length < 2) issues.add("Missing father's name")
            if (className.isBlank()) issues.add("Missing class")
            if (batchTiming.isBlank()) issues.add("Missing batch timing")

            val idKey = identityKey(fullName, fatherName, className)
            val isDuplicateExisting = fullName.isNotBlank() && fatherName.isNotBlank() && idKey in existingIdentityKeys
            val isDuplicateInBatch = fullName.isNotBlank() && fatherName.isNotBlank() && !seenInCurrentImport.add(idKey)

            val status = when {
                issues.isNotEmpty() -> BulkRowStatus.NEEDS_CORRECTION
                isDuplicateExisting -> BulkRowStatus.DUPLICATE
                isDuplicateInBatch -> BulkRowStatus.DUPLICATE
                else -> BulkRowStatus.VALID
            }

            val issueReason = when {
                issues.isNotEmpty() -> issues.joinToString(", ")
                isDuplicateExisting -> "Student already exists in this class"
                isDuplicateInBatch -> "Duplicate row inside this import"
                else -> ""
            }

            val username = if (fullName.length >= 2) {
                CredentialCrypto.generateUniqueUsername(fullName, allocatedUsernames).also {
                    allocatedUsernames.add(it.lowercase(Locale.ROOT))
                }
            } else {
                ""
            }
            val tempPassword = if (username.isNotBlank()) {
                CredentialCrypto.generateTemporaryPassword(username)
            } else {
                ""
            }

            BulkStudentRow(
                rowIndex = idx + 1,
                fullName = fullName,
                fatherName = fatherName,
                className = className,
                batchName = batchName.ifBlank { "Regular Batch" },
                batchTiming = batchTiming,
                schoolName = defaultSchoolName.trim(),
                username = username,
                temporaryPassword = tempPassword,
                status = status,
                issueReason = issueReason
            )
        }
    }

    fun revalidateRows(
        rows: List<BulkStudentRow>,
        existingStudents: List<StudentRecord>
    ): List<BulkStudentRow> {
        val existingUsernames = existingStudents.map { it.username.lowercase(Locale.ROOT) }.toSet()
        val existingKeys = existingStudents.map { identityKey(it.fullName, it.fatherName, it.className) }.toSet()
        val seenUsernames = mutableSetOf<String>()
        val seenKeys = mutableSetOf<String>()

        return rows.mapIndexed { idx, row ->
            val issues = mutableListOf<String>()
            if (row.fullName.trim().length < 2) issues.add("Missing student name")
            if (row.fatherName.trim().length < 2) issues.add("Missing father's name")
            if (row.className.trim().isBlank()) issues.add("Missing class")
            if (row.batchTiming.trim().isBlank()) issues.add("Missing batch timing")
            if (row.username.trim().length < 2) issues.add("Invalid username")

            val key = identityKey(row.fullName, row.fatherName, row.className)
            val uname = row.username.trim().lowercase(Locale.ROOT)
            val dupUsername = uname in existingUsernames || (uname.isNotBlank() && !seenUsernames.add(uname))
            val dupStudent = key in existingKeys || (row.fullName.isNotBlank() && !seenKeys.add(key))

            val status = when {
                issues.isNotEmpty() -> BulkRowStatus.NEEDS_CORRECTION
                dupUsername || dupStudent -> BulkRowStatus.DUPLICATE
                else -> BulkRowStatus.VALID
            }
            val reason = when {
                issues.isNotEmpty() -> issues.joinToString(", ")
                dupUsername -> "Duplicate username"
                dupStudent -> "Duplicate student record"
                else -> ""
            }
            row.copy(
                rowIndex = idx + 1,
                status = status,
                issueReason = reason
            )
        }
    }

    private data class HeaderIndices(
        val nameIdx: Int,
        val fatherIdx: Int,
        val classIdx: Int,
        val batchIdx: Int,
        val timingIdx: Int
    )

    private fun detectHeaderIndices(headers: List<String>): HeaderIndices {
        var nameIdx = -1
        var fatherIdx = -1
        var classIdx = -1
        var batchIdx = -1
        var timingIdx = -1
        headers.forEachIndexed { i, raw ->
            val h = raw.lowercase(Locale.ROOT).trim()
            when {
                h in setOf("student name", "name", "full name", "student") -> nameIdx = i
                h in setOf("father name", "father's name", "fathers name", "guardian name", "father") -> fatherIdx = i
                h in setOf("class", "standard", "grade", "std") -> classIdx = i
                h in setOf("batch", "section", "batch name") -> batchIdx = i
                h in setOf("timing", "batch timing", "batch time", "time") -> timingIdx = i
            }
        }
        return HeaderIndices(nameIdx, fatherIdx, classIdx, batchIdx, timingIdx)
    }

    private fun splitRow(line: String): List<String> {
        val delimiter = when {
            line.contains('\t') -> '\t'
            line.contains('|') -> '|'
            line.contains(';') -> ';'
            else -> ','
        }
        return line.split(delimiter).map { it.trim().trim('"') }
    }

    private fun looksLikeTiming(text: String): Boolean {
        val lower = text.lowercase(Locale.ROOT)
        return Regex("\\d{1,2}(:\\d{2})?\\s*(am|pm)").containsMatchIn(lower) ||
            (lower.contains(":") && lower.any { it.isDigit() })
    }

    private fun identityKey(name: String, father: String, className: String): String {
        return "${name.trim().lowercase(Locale.ROOT)}|${father.trim().lowercase(Locale.ROOT)}|${className.trim().lowercase(Locale.ROOT)}"
    }

    fun formatCredentialsTxt(credentials: List<GeneratedStudentCredential>): String {
        val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        val sb = StringBuilder()
        sb.appendLine("=======================================================")
        sb.appendLine("       DSC — DHEERAJ SIR COACHING")
        sb.appendLine("       STUDENT LOGIN CREDENTIALS (CONFIDENTIAL)")
        sb.appendLine("       Generated: $dateStr")
        sb.appendLine("=======================================================")
        sb.appendLine("NOTE: Share each student's credentials privately.")
        sb.appendLine("Students must change their temporary password on first login.")
        sb.appendLine()
        credentials.forEachIndexed { idx, c ->
            sb.appendLine("${idx + 1}. Student Name : ${c.fullName}")
            sb.appendLine("   Father Name  : ${c.fatherName}")
            sb.appendLine("   Class        : ${c.className}")
            sb.appendLine("   Batch        : ${c.batchName}")
            sb.appendLine("   Batch Timing : ${c.batchTiming}")
            sb.appendLine("   Username     : ${c.username}")
            sb.appendLine("   Temp Password: ${c.temporaryPassword}")
            sb.appendLine("   Status       : ${c.accountStatus}")
            sb.appendLine("-------------------------------------------------------")
        }
        return sb.toString()
    }

    fun formatCredentialsCsv(credentials: List<GeneratedStudentCredential>): String {
        val sb = StringBuilder()
        sb.appendLine("Student Name,Father Name,Class,Batch,Batch Timing,Username,Temporary Password,Status")
        credentials.forEach { c ->
            sb.appendLine(
                listOf(
                    c.fullName,
                    c.fatherName,
                    c.className,
                    c.batchName,
                    c.batchTiming,
                    c.username,
                    c.temporaryPassword,
                    c.accountStatus
                ).joinToString(",") { csvEscape(it) }
            )
        }
        return sb.toString()
    }

    fun formatStudentDirectoryCsv(students: List<StudentRecord>): String {
        val sb = StringBuilder()
        sb.appendLine("Student Name,Father Name,Username,School Name,Class,Batch,Batch Timing,Contact,Parent Contact,Status")
        students.forEach { s ->
            sb.appendLine(
                listOf(
                    s.fullName,
                    s.fatherName,
                    s.username,
                    s.schoolName,
                    s.className,
                    s.batchName,
                    s.batchTiming,
                    s.contactNumber,
                    s.parentContactNumber,
                    s.accountStatus
                ).joinToString(",") { csvEscape(it) }
            )
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return if (clean.contains(",") || clean.contains("\"") || clean.contains("\n")) "\"$clean\"" else clean
    }
}
