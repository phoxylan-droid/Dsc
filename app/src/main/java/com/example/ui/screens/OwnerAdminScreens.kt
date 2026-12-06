package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.TeacherPermission
import com.example.data.security.BulkStudentParser
import com.example.data.util.PhotoAndFileUtils
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.DscCrimson
import com.example.ui.theme.DscEmerald
import com.example.ui.theme.DscEmeraldSoft
import com.example.ui.theme.DscGold
import com.example.ui.theme.DscGoldBright
import com.example.ui.theme.DscGoldSoft
import com.example.ui.theme.DscObsidian
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.CoachingDashboardData
import com.example.viewmodel.CoachingViewModel

@Composable
fun TeacherManagementSection(
    data: CoachingDashboardData,
    viewModel: CoachingViewModel,
    isBusy: Boolean
) {
    var teacherUid by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var selectedPerms by remember {
        mutableStateOf(
            setOf(
                TeacherPermission.ADD_STUDENTS.name,
                TeacherPermission.EDIT_TIMINGS.name,
                TeacherPermission.UPLOAD_NOTES.name,
                TeacherPermission.MANAGE_ATTENDANCE.name
            )
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                title = "Teachers & Permissions",
                subtitle = "Grant granular role-based permissions — teachers cannot self-promote"
            )
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Teacher Full Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Teacher Google Email *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Subject") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = teacherUid,
                            onValueChange = { teacherUid = it },
                            label = { Text("Firebase UID (Optional)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text("Assign Permissions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    TeacherPermission.entries.forEach { perm ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = perm.name in selectedPerms,
                                onCheckedChange = { checked ->
                                    selectedPerms = if (checked) selectedPerms + perm.name else selectedPerms - perm.name
                                }
                            )
                            Text(perm.label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.saveTeacher(
                                teacherDocId = null,
                                uidField = teacherUid,
                                fullName = fullName,
                                email = email,
                                subject = subject,
                                assignedClasses = emptyList(),
                                assignedBatches = emptyList(),
                                permissions = selectedPerms.toList(),
                                status = "ACTIVE"
                            )
                            fullName = ""
                            email = ""
                            subject = ""
                            teacherUid = ""
                        },
                        enabled = !isBusy && fullName.trim().length >= 2 && email.contains("@"),
                        colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Teacher Account", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (data.teachers.isEmpty()) {
            item { EmptyStateCard(Icons.Filled.Groups, "No Teachers Added", "Add staff members above and assign permissions.") }
        } else {
            items(data.teachers, key = { it.id }) { t ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(t.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                StatusPill(text = t.status, tone = t.status)
                            }
                            Text("${t.email} • ${t.subject}", style = MaterialTheme.typography.bodySmall, color = DscGold)
                            Text("${t.permissions.size} permissions assigned", style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = { viewModel.deleteTeacher(t.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove Teacher", tint = DscCrimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OwnerReportsSection(data: CoachingDashboardData) {
    val context = LocalContext.current
    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            PhotoAndFileUtils.writeTextToUri(context, uri, BulkStudentParser.formatStudentDirectoryCsv(data.students))
        }
    }

    val activeStudents = data.students.count { it.accountStatus == "ACTIVE" }
    val inactiveStudents = data.students.count { it.accountStatus != "ACTIVE" }
    val byClass = remember(data.students) { data.students.groupBy { it.className.ifBlank { "Unassigned" } } }
    val byBatch = remember(data.students) { data.students.groupBy { "${it.className} • ${it.batchTiming}" } }
    val presentCount = data.attendance.count { it.status == "PRESENT" }
    val attendancePct = if (data.attendance.isEmpty()) 0 else (presentCount * 100) / data.attendance.size

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SectionHeader(
                title = "Institute Reports",
                subtitle = "Student distribution, attendance & content metrics"
            )
        }
        item {
            OutlinedButton(
                onClick = { exportCsvLauncher.launch("DSC_Directory_Report_${PhotoAndFileUtils.todayDateKey()}.csv") },
                enabled = data.students.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Export Student Directory CSV (No Passwords)")
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = DscObsidian)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Summary Snapshot", style = MaterialTheme.typography.titleMedium, color = DscGoldBright)
                    ReportLineDark("Active Students", "$activeStudents")
                    ReportLineDark("Inactive / Suspended", "$inactiveStudents")
                    ReportLineDark("Overall Attendance", "$attendancePct% ($presentCount / ${data.attendance.size})")
                    ReportLineDark("Notes Published", "${data.notes.size}")
                    ReportLineDark("Videos Published", "${data.videos.size}")
                    ReportLineDark("Live Classes Held/Scheduled", "${data.liveClasses.size}")
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Students by Class", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (byClass.isEmpty()) {
                        Text("No student records yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        byClass.forEach { (cls, list) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(cls, style = MaterialTheme.typography.bodyMedium)
                                Text("${list.size} students", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Students by Batch & Timing", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (byBatch.isEmpty()) {
                        Text("No batches yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        byBatch.forEach { (batch, list) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(batch, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Text("${list.size}", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportLineDark(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.82f))
        Text(value, style = MaterialTheme.typography.labelLarge, color = Color.White, fontFamily = MonoFontFamily)
    }
}

@Composable
fun ActivityLogsSection(data: CoachingDashboardData) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { SectionHeader(title = "Activity & Audit Logs", subtitle = "Immutable trail of administrative actions") }
        if (data.activityLogs.isEmpty()) {
            item { EmptyStateCard(Icons.Filled.History, "No Activity Logs Yet", "Administrative actions will be logged automatically.") }
        } else {
            items(data.activityLogs, key = { it.id }) { log ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.action, style = MaterialTheme.typography.labelLarge, color = DscObsidian)
                            StatusPill(text = log.actorRole, tone = "GOLD")
                        }
                        Text(log.details, style = MaterialTheme.typography.bodySmall)
                        Text("By ${log.actorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun OwnerSettingsSection(
    data: CoachingDashboardData,
    viewModel: CoachingViewModel,
    isBusy: Boolean
) {
    val context = LocalContext.current
    val s = data.appSettings
    var coachingName by remember(s) { mutableStateOf(s.coachingName) }
    var shortName by remember(s) { mutableStateOf(s.shortName) }
    var tagline by remember(s) { mutableStateOf(s.tagline) }
    var contactPhone by remember(s) { mutableStateOf(s.contactPhone) }
    var contactEmail by remember(s) { mutableStateOf(s.contactEmail) }
    var address by remember(s) { mutableStateOf(s.address) }
    var tickerHeadline by remember(s) { mutableStateOf(s.tickerHeadline) }
    var reminderText by remember(s) { mutableStateOf(s.reminderOffsets.joinToString(", ")) }
    var allowStudentPhotoEdit by remember(s) { mutableStateOf(s.allowStudentPhotoEdit) }

    val dbId = remember { context.getString(R.string.firestore_database_id) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SectionHeader(title = "Owner Settings & System Status", subtitle = "Branding, reminder timings, security & backend connectivity") }

        // Firebase Connection Status Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DscEmeraldSoft),
                border = BorderStroke(1.dp, DscEmerald)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CloudDone, contentDescription = null, tint = DscEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text("Firebase Cloud Firestore & Auth Connected", style = MaterialTheme.typography.titleSmall, color = DscEmerald, fontWeight = FontWeight.Bold)
                    }
                    Text("Database ID: $dbId", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily)
                    Text("Auth Provider: Google Sign-In (Credential Manager) + Salted SHA-256 Student Credentials", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Branding & Default Ticker Settings
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Coaching Identity & Live Ticker", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = coachingName, onValueChange = { coachingName = it }, label = { Text("Coaching Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = shortName, onValueChange = { shortName = it }, label = { Text("Short Name") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = contactPhone, onValueChange = { contactPhone = it }, label = { Text("Contact Phone") }, singleLine = true, modifier = Modifier.weight(1.4f))
                    }
                    OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Tagline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = contactEmail, onValueChange = { contactEmail = it }, label = { Text("Contact Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Coaching Address") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = tickerHeadline,
                        onValueChange = { tickerHeadline = it },
                        label = { Text("Default Top Scrolling Ticker Headline") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reminderText,
                        onValueChange = { reminderText = it },
                        label = { Text("Default Batch Reminders (minutes before start)") },
                        placeholder = { Text("60, 30, 10") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allow Student Photo Edit", style = MaterialTheme.typography.titleSmall)
                            Text("Keep OFF so only Sir/Teachers control student photos.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = allowStudentPhotoEdit, onCheckedChange = { allowStudentPhotoEdit = it })
                    }
                    Button(
                        onClick = {
                            val parsedOffsets = reminderText.split(",")
                                .mapNotNull { it.trim().toLongOrNull() }
                                .filter { it in 1..180 }
                                .ifEmpty { listOf(60L, 30L, 10L) }
                            viewModel.saveAppSettings(
                                coachingName, shortName, tagline, contactPhone, contactEmail,
                                address, tickerHeadline, parsedOffsets, allowStudentPhotoEdit, false
                            )
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Coaching Settings", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Optional External Services Status (FCM, Cloud Functions, WhatsApp Business Platform)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DscGoldSoft),
                border = BorderStroke(1.dp, DscGold)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = DscObsidian)
                        Spacer(Modifier.width(8.dp))
                        Text("Optional External Services Setup Guide", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = DscObsidian)
                    }
                    Text(
                        "• Firebase Storage / FCM Push / Cloud Functions: Enable in Firebase Console under your project if you want remote background push notifications or large video hosting beyond Firestore.\n" +
                            "• Official WhatsApp Business API (Optional): Not configured. Connect Meta WhatsApp Cloud API credentials on a trusted backend server to send approved template notifications. All core DSC features work fully without WhatsApp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DscObsidian
                    )
                }
            }
        }
    }
}
