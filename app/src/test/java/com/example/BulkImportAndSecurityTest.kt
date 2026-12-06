package com.example

import com.example.data.model.BulkRowStatus
import com.example.data.model.GeneratedStudentCredential
import com.example.data.model.NoticeRecord
import com.example.data.model.StudentRecord
import com.example.data.model.TimingAnnouncement
import com.example.data.security.BulkStudentParser
import com.example.data.security.CredentialCrypto
import com.example.viewmodel.CoachingDashboardData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BulkImportAndSecurityTest {

    @Test
    fun `parses prompt sample lines with unique usernames and strong distinct passwords`() {
        val sample = """
            Rahul Sharma, Suresh Sharma, 10th, Morning Batch
            Aman Verma, Rajesh Verma, 10th, Morning Batch
            Priya Patel, Mahesh Patel, 9th, Evening Batch
        """.trimIndent()

        val rows = BulkStudentParser.parseRawText(
            rawText = sample,
            defaultClass = "10th",
            defaultBatch = "Regular Batch",
            defaultBatchTiming = "7:00 AM - 8:30 AM",
            defaultSchoolName = "DSC Model School",
            existingStudents = emptyList()
        )

        assertEquals(3, rows.size)
        assertTrue(rows.all { it.status == BulkRowStatus.VALID })

        assertEquals("Rahul Sharma", rows[0].fullName)
        assertEquals("Suresh Sharma", rows[0].fatherName)
        assertEquals("10th", rows[0].className)
        assertEquals("Morning Batch", rows[0].batchName)
        assertEquals("7:00 AM - 8:30 AM", rows[0].batchTiming)
        assertEquals("rahul", rows[0].username)

        assertEquals("Priya Patel", rows[2].fullName)
        assertEquals("9th", rows[2].className)
        assertEquals("Evening Batch", rows[2].batchName)
        assertEquals("priya", rows[2].username)

        val usernames = rows.map { it.username }.toSet()
        assertEquals(3, usernames.size)

        val passwords = rows.map { it.temporaryPassword }.toSet()
        assertEquals(3, passwords.size)
        rows.forEach { row ->
            assertTrue("Temporary password should be strong", CredentialCrypto.isStrongPassword(row.temporaryPassword))
            assertNotEquals(row.fullName.lowercase(), row.temporaryPassword.lowercase())
            assertNotEquals(row.fatherName.lowercase(), row.temporaryPassword.lowercase())
        }
    }

    @Test
    fun `parses name father and timing lines using default class and detects collisions and duplicates`() {
        val existing = listOf(
            StudentRecord(
                id = "s1",
                fullName = "Rahul Sharma",
                fatherName = "Suresh Sharma",
                username = "rahul",
                className = "10th",
                batchName = "Morning",
                batchTiming = "7:00 AM"
            ),
            StudentRecord(
                id = "s2",
                fullName = "Rahul Verma",
                fatherName = "Ramesh Verma",
                username = "rahulverma",
                className = "10th",
                batchName = "Morning",
                batchTiming = "7:00 AM"
            )
        )

        val raw = """
            Student Name, Father Name, Batch Time
            Rahul Sharma, Suresh Sharma, 7:00 AM - 8:30 AM
            Rahul Verma, Mohan Verma, 8:30 AM - 10:00 AM
            OnlyOneColumn
        """.trimIndent()

        val rows = BulkStudentParser.parseRawText(
            rawText = raw,
            defaultClass = "10th",
            defaultBatch = "",
            defaultBatchTiming = "7:00 AM",
            defaultSchoolName = "",
            existingStudents = existing
        )

        assertEquals(3, rows.size)
        assertEquals(BulkRowStatus.DUPLICATE, rows[0].status)
        assertEquals(BulkRowStatus.VALID, rows[1].status)
        assertEquals("10th", rows[1].className)
        assertEquals("8:30 AM - 10:00 AM", rows[1].batchTiming)
        assertEquals("rahul02", rows[1].username)
        assertEquals(BulkRowStatus.NEEDS_CORRECTION, rows[2].status)
        assertTrue(rows[2].issueReason.contains("father", ignoreCase = true))
    }

    @Test
    fun `parses tab and pipe delimited rows cleanly`() {
        val raw = "Aarav Singh\tVikram Singh\t12th\tJEE Morning\t6:30 AM - 8:00 AM\n" +
            "Neha Joshi | Deepak Joshi | 11th | Evening | 5:00 PM - 6:30 PM"

        val rows = BulkStudentParser.parseRawText(
            rawText = raw,
            defaultClass = "",
            defaultBatch = "",
            defaultBatchTiming = "",
            defaultSchoolName = "",
            existingStudents = emptyList()
        )

        assertEquals(2, rows.size)
        assertTrue(rows.all { it.status == BulkRowStatus.VALID })
        assertEquals("6:30 AM - 8:00 AM", rows[0].batchTiming)
        assertEquals("Neha Joshi", rows[1].fullName)
        assertEquals("Deepak Joshi", rows[1].fatherName)
        assertEquals("5:00 PM - 6:30 PM", rows[1].batchTiming)
    }

    @Test
    fun `salted sha256 password verification succeeds only for exact match`() {
        val salt = CredentialCrypto.generateSalt()
        val hash = CredentialCrypto.hashPassword("Rahu#4829Ab", salt)

        assertTrue(CredentialCrypto.verifyPassword("Rahu#4829Ab", salt, hash))
        assertFalse(CredentialCrypto.verifyPassword("Rahu#4829Ac", salt, hash))
        assertFalse(CredentialCrypto.verifyPassword("Rahu#4829Ab", CredentialCrypto.generateSalt(), hash))
    }

    @Test
    fun `credential exports include temp passwords while student directory export never exposes passwords`() {
        val creds = listOf(
            GeneratedStudentCredential(
                studentId = "stu_1",
                fullName = "Rahul Sharma",
                fatherName = "Suresh Sharma",
                className = "10th",
                batchName = "Morning Batch",
                batchTiming = "7:00 AM - 8:30 AM",
                username = "rahul",
                temporaryPassword = "Rahu@4592Km"
            )
        )

        val txt = BulkStudentParser.formatCredentialsTxt(creds)
        assertTrue(txt.contains("DSC — DHEERAJ SIR COACHING"))
        assertTrue(txt.contains("Username     : rahul"))
        assertTrue(txt.contains("Temp Password: Rahu@4592Km"))

        val csv = BulkStudentParser.formatCredentialsCsv(creds)
        assertTrue(csv.contains("Student Name,Father Name,Class,Batch,Batch Timing,Username,Temporary Password,Status"))
        assertTrue(csv.contains("rahul,Rahu@4592Km,ACTIVE"))

        val directoryCsv = BulkStudentParser.formatStudentDirectoryCsv(
            listOf(
                StudentRecord(
                    id = "stu_1",
                    fullName = "Rahul Sharma",
                    fatherName = "Suresh Sharma",
                    username = "rahul",
                    className = "10th",
                    batchName = "Morning Batch",
                    batchTiming = "7:00 AM - 8:30 AM"
                )
            )
        )
        assertFalse(directoryCsv.contains("Password", ignoreCase = true))
        assertTrue(directoryCsv.contains("Rahul Sharma,Suresh Sharma,rahul"))
    }

    @Test
    fun `live ticker filters timings and notices strictly by student class and batch`() {
        val dashboard = CoachingDashboardData(
            timings = listOf(
                TimingAnnouncement(
                    id = "t1",
                    targetClass = "10th",
                    targetBatch = "Morning Batch",
                    timingDisplay = "7:00 AM - 8:30 AM",
                    message = "Physics Test Today",
                    showInTicker = true,
                    active = true
                ),
                TimingAnnouncement(
                    id = "t2",
                    targetClass = "9th",
                    targetBatch = "Evening Batch",
                    timingDisplay = "5:00 PM - 6:30 PM",
                    message = "Class 9 Only",
                    showInTicker = true,
                    active = true
                )
            ),
            notices = listOf(
                NoticeRecord(
                    id = "n1",
                    title = "Holiday Notice",
                    description = "Sunday closed",
                    targetClass = "ALL",
                    targetBatch = "ALL",
                    showInTicker = true,
                    archived = false
                ),
                NoticeRecord(
                    id = "n2",
                    title = "Class 9 Assignment",
                    description = "Submit notebook",
                    targetClass = "9th",
                    targetBatch = "ALL",
                    showInTicker = true,
                    archived = false
                )
            )
        )

        val class10Headlines = dashboard.buildTickerHeadlines("10th", "Morning Batch")
        assertTrue(class10Headlines.any { it.contains("Physics Test Today") })
        assertTrue(class10Headlines.any { it.contains("Holiday Notice") })
        assertFalse(class10Headlines.any { it.contains("Class 9 Only") })
        assertFalse(class10Headlines.any { it.contains("Class 9 Assignment") })
    }
}
