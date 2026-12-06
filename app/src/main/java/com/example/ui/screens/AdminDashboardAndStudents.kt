package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GeneratedStudentCredential
import com.example.data.model.StudentRecord
import com.example.data.model.TeacherPermission
import com.example.data.security.BulkStudentParser
import com.example.data.security.CredentialCrypto
import com.example.data.util.PhotoAndFileUtils
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DscLogoBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FreeTextWithQuickChipsField
import com.example.ui.components.LiveNewsTickerBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatSummaryCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.DscCharcoal
import com.example.ui.theme.DscCrimson
import com.example.ui.theme.DscEmerald
import com.example.ui.theme.DscGold
import com.example.ui.theme.DscGoldBright
import com.example.ui.theme.DscGoldSoft
import com.example.ui.theme.DscObsidian
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.BulkImportUiState
import com.example.viewmodel.CoachingDashboardData
import com.example.viewmodel.CoachingViewModel
import kotlinx.coroutines.launch

enum class AdminSection(val label: String, val icon: ImageVector, val requiredPerm: TeacherPermission? = null, val ownerOnly: Boolean = false) {
    DASHBOARD("Dashboard", Icons.Filled.Dashboard),
    STUDENTS("Students", Icons.Filled.People),
    BULK_IMPORT("Bulk Student Import", Icons.Filled.GroupAdd, TeacherPermission.BULK_IMPORT),
    TIMINGS("Today's Timing", Icons.Filled.AccessTime, TeacherPermission.EDIT_TIMINGS),
    NOTICES("Notices & Live Ticker", Icons.Filled.Campaign, TeacherPermission.PUBLISH_NOTICES),
    CLASSES("Classes", Icons.Filled.Class, TeacherPermission.CREATE_BATCHES),
    BATCHES("Batches & Schedules", Icons.Filled.Schedule, TeacherPermission.CREATE_BATCHES),
    LIVE_CLASSES("Live Classes", Icons.Filled.Videocam, TeacherPermission.SCHEDULE_LIVE),
    NOTES("Notes", Icons.Filled.Description, TeacherPermission.UPLOAD_NOTES),
    VIDEOS("Videos", Icons.Filled.PlayCircle, TeacherPermission.UPLOAD_VIDEOS),
    NOTIFICATIONS("Notifications", Icons.Filled.Notifications),
    ATTENDANCE("Attendance", Icons.AutoMirrored.Filled.FactCheck, TeacherPermission.MANAGE_ATTENDANCE),
    TEACHERS("Teachers & Permissions", Icons.Filled.Groups, ownerOnly = true),
    REPORTS("Reports", Icons.Filled.Assessment, TeacherPermission.VIEW_REPORTS),
    ACTIVITY_LOGS("Activity Logs", Icons.Filled.History, ownerOnly = true),
    SETTINGS("Settings & Firebase", Icons.Filled.Settings, ownerOnly = true)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffAdminPortalHost(
    isOwner: Boolean,
    actorName: String,
    data: CoachingDashboardData,
    bulkState: BulkImportUiState,
    lastCreatedCredential: GeneratedStudentCredential?,
    isBusy: Boolean,
    viewModel: CoachingViewModel,
    onPreviewStudentPortal: () -> Unit,
    onSignOut: () -> Unit
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var currentSection by remember { mutableStateOf(AdminSection.DASHBOARD) }
    var editingStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var showAddStudentForm by remember { mutableStateOf(false) }

    val visibleSections = remember(isOwner) {
        AdminSection.entries.filter { sec ->
            when {
                isOwner -> true
                sec.ownerOnly -> false
                sec.requiredPerm == null -> true
                else -> viewModel.hasStaffPermission(sec.requiredPerm)
            }
        }
    }

    if (showAddStudentForm) {
        BackHandler { showAddStudentForm = false }
        StudentEditorScreen(
            existingStudent = null,
            existingPhotoBase64 = null,
            data = data,
            isBusy = isBusy,
            viewModel = viewModel,
            onBack = { showAddStudentForm = false }
        )
        return
    }

    if (editingStudent != null) {
        val target = editingStudent!!
        BackHandler { editingStudent = null }
        StudentEditorScreen(
            existingStudent = target,
            existingPhotoBase64 = data.studentPhotos[target.id],
            data = data,
            isBusy = isBusy,
            viewModel = viewModel,
            onBack = { editingStudent = null }
        )
        return
    }

    if (currentSection != AdminSection.DASHBOARD) {
        BackHandler { currentSection = AdminSection.DASHBOARD }
    }

    val tickerHeadlines = remember(data.timings, data.notices, data.appSettings) {
        data.buildTickerHeadlines()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = DscObsidian,
                drawerContentColor = Color.White
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                        DscLogoBadge(shortName = data.appSettings.shortName, size = 46.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                data.appSettings.coachingName,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (isOwner) "Super Admin • $actorName" else "Teacher • $actorName",
                                style = MaterialTheme.typography.bodySmall,
                                color = DscGoldBright
                            )
                        }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f), modifier = Modifier.padding(vertical = 8.dp))

                    visibleSections.forEach { sec ->
                        NavigationDrawerItem(
                            label = { Text(sec.label) },
                            selected = currentSection == sec,
                            onClick = {
                                currentSection = sec
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(sec.icon, contentDescription = sec.label) },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = DscGold.copy(alpha = 0.22f),
                                selectedIconColor = DscGoldBright,
                                selectedTextColor = DscGoldBright,
                                unselectedIconColor = Color.White.copy(alpha = 0.78f),
                                unselectedTextColor = Color.White.copy(alpha = 0.88f)
                            )
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f), modifier = Modifier.padding(vertical = 8.dp))

                    if (isOwner) {
                        NavigationDrawerItem(
                            label = { Text("Student Login Portal") },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onPreviewStudentPortal()
                            },
                            icon = { Icon(Icons.Filled.School, contentDescription = null) },
                            colors = NavigationDrawerItemDefaults.colors(
                                unselectedIconColor = DscGoldBright,
                                unselectedTextColor = DscGoldBright
                            )
                        )
                    }
                    NavigationDrawerItem(
                        label = { Text("Sign Out") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onSignOut()
                        },
                        icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedIconColor = Color(0xFFFF8A80),
                            unselectedTextColor = Color(0xFFFF8A80)
                        )
                    )
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Column {
                                Text(currentSection.label, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    data.appSettings.coachingName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DscGoldBright
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("admin_drawer_button")
                            ) {
                                Icon(Icons.Filled.Menu, contentDescription = "Open Menu", tint = Color.White)
                            }
                        },
                        actions = {
                            if (currentSection != AdminSection.BULK_IMPORT && viewModel.hasStaffPermission(TeacherPermission.BULK_IMPORT)) {
                                IconButton(
                                    onClick = { currentSection = AdminSection.BULK_IMPORT },
                                    modifier = Modifier.testTag("top_bulk_import_shortcut")
                                ) {
                                    Icon(Icons.Filled.GroupAdd, contentDescription = "Bulk Import", tint = DscGoldBright)
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = DscObsidian,
                            titleContentColor = Color.White
                        )
                    )
                    LiveNewsTickerBar(
                        headlines = tickerHeadlines,
                        onClick = { currentSection = AdminSection.NOTICES }
                    )
                }
            }
        ) { pad ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
            ) {
                when (currentSection) {
                    AdminSection.DASHBOARD -> AdminOverviewDashboard(
                        isOwner = isOwner,
                        data = data,
                        viewModel = viewModel,
                        onNavigate = { currentSection = it },
                        onAddStudent = { showAddStudentForm = true }
                    )
                    AdminSection.STUDENTS -> StudentManagementSection(
                        data = data,
                        viewModel = viewModel,
                        onAddStudent = { showAddStudentForm = true },
                        onBulkImport = { currentSection = AdminSection.BULK_IMPORT },
                        onEditStudent = { editingStudent = it }
                    )
                    AdminSection.BULK_IMPORT -> BulkStudentImportFlow(
                        bulkState = bulkState,
                        data = data,
                        viewModel = viewModel
                    )
                    AdminSection.TIMINGS -> TodayTimingPublisherSection(data = data, viewModel = viewModel, isBusy = isBusy)
                    AdminSection.NOTICES -> NoticeAndTickerPublisherSection(data = data, viewModel = viewModel, isBusy = isBusy)
                    AdminSection.CLASSES -> ClassManagementSection(data = data, viewModel = viewModel, isBusy = isBusy)
                    AdminSection.BATCHES -> BatchManagementSection(data = data, viewModel = viewModel, isBusy = isBusy)
                    AdminSection.LIVE_CLASSES -> LiveClassManagementSection(data = data, viewModel = viewModel, isBusy = isBusy)
                    AdminSection.NOTES -> NotesManagementSection(data = data, viewModel = viewModel, isBusy = isBusy)
                    AdminSection.VIDEOS -> VideosManagementSection(data = data, viewModel = viewModel, isBusy = isBusy)
                    AdminSection.NOTIFICATIONS -> StaffNotificationsOverview(data = data)
                    AdminSection.ATTENDANCE -> AttendanceManagementSection(data = data, viewModel = viewModel)
                    AdminSection.TEACHERS -> TeacherManagementSection(data = data, viewModel = viewModel, isBusy = isBusy)
                    AdminSection.REPORTS -> OwnerReportsSection(data = data)
                    AdminSection.ACTIVITY_LOGS -> ActivityLogsSection(data = data)
                    AdminSection.SETTINGS -> OwnerSettingsSection(data = data, viewModel = viewModel, isBusy = isBusy)
                }
            }
        }
    }

    // Show newly created single-student credential card with Copy & Direct Save TXT
    if (lastCreatedCredential != null) {
        CreatedStudentCredentialDialog(
            credential = lastCreatedCredential,
            onDismiss = { viewModel.clearLastCreatedCredential() }
        )
    }
}

@Composable
private fun AdminOverviewDashboard(
    isOwner: Boolean,
    data: CoachingDashboardData,
    viewModel: CoachingViewModel,
    onNavigate: (AdminSection) -> Unit,
    onAddStudent: () -> Unit
) {
    var quickTickerMsg by remember { mutableStateOf("") }
    var quickTickerClass by remember { mutableStateOf("ALL") }
    var quickTickerTime by remember { mutableStateOf("") }

    val activeStudents = data.students.count { it.accountStatus == "ACTIVE" }
    val liveToday = data.liveClasses.count { it.status == "LIVE_NOW" }
    val upcomingLive = data.liveClasses.count { it.status == "SCHEDULED" }
    val activeNotices = data.notices.count { !it.archived }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_dashboard_screen")
    ) {
        // Quick Action Row
        item {
            SectionHeader(
                title = if (isOwner) "Super Admin Control Center" else "Teacher Dashboard",
                subtitle = "Manage students, live ticker alerts, timings & content"
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (viewModel.hasStaffPermission(TeacherPermission.BULK_IMPORT)) {
                    Button(
                        onClick = { onNavigate(AdminSection.BULK_IMPORT) },
                        colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("dashboard_bulk_import_button")
                    ) {
                        Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bulk Import", fontWeight = FontWeight.Bold)
                    }
                }
                if (viewModel.hasStaffPermission(TeacherPermission.ADD_STUDENTS)) {
                    Button(
                        onClick = onAddStudent,
                        colors = ButtonDefaults.buttonColors(containerColor = DscGold, contentColor = DscObsidian),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("dashboard_add_student_button")
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Student", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Instant Top News Ticker & Today's Timing Publisher right on Dashboard!
        if (viewModel.hasStaffPermission(TeacherPermission.PUBLISH_NOTICES) || viewModel.hasStaffPermission(TeacherPermission.EDIT_TIMINGS)) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, DscGold)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Campaign, contentDescription = null, tint = DscGold)
                            Spacer(Modifier.width(8.dp))
                            Text("Push Live News Ticker / Today's Time Alert", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Type any news, holiday alert, or today's batch time — it scrolls live at the top of students' screens immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = quickTickerClass,
                                onValueChange = { quickTickerClass = it },
                                label = { Text("Class (or ALL)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = quickTickerTime,
                                onValueChange = { quickTickerTime = it },
                                label = { Text("Batch Time (Optional)") },
                                placeholder = { Text("7:00 AM - 8:30 AM") },
                                singleLine = true,
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                        OutlinedTextField(
                            value = quickTickerMsg,
                            onValueChange = { quickTickerMsg = it },
                            label = { Text("Scrolling Headline / Alert Message") },
                            placeholder = { Text("e.g. Aaj Class 10th ka batch 7:30 AM par start hoga!") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_ticker_message_input")
                        )
                        Button(
                            onClick = {
                                if (quickTickerTime.isNotBlank()) {
                                    viewModel.publishTodayTiming(
                                        targetClass = quickTickerClass.ifBlank { "ALL" },
                                        targetBatch = "ALL",
                                        dateText = PhotoAndFileUtils.todayDisplayDate(),
                                        startTime = quickTickerTime,
                                        endTime = "",
                                        timingDisplay = quickTickerTime,
                                        teacherName = viewModel.currentActorName(),
                                        message = quickTickerMsg.ifBlank { "Please join on time." },
                                        showInTicker = true
                                    )
                                } else if (quickTickerMsg.isNotBlank()) {
                                    viewModel.saveNotice(
                                        title = "DSC Live Alert",
                                        description = quickTickerMsg,
                                        noticeType = "Important Announcement",
                                        priority = "URGENT",
                                        targetClass = quickTickerClass.ifBlank { "ALL" },
                                        targetBatch = "ALL",
                                        showInTicker = true,
                                        expiryDate = ""
                                    )
                                }
                                quickTickerMsg = ""
                                quickTickerTime = ""
                            },
                            enabled = quickTickerMsg.isNotBlank() || quickTickerTime.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("push_live_ticker_button")
                        ) {
                            Text("Publish to Live Scrolling Ticker", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 10 Dashboard Summary KPI Cards (2-column grid)
        item {
            SectionHeader(title = "Institute Overview", subtitle = "Real-time Firestore metrics")
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatSummaryCard("Total Students", "${data.students.size}", Icons.Filled.People, DscObsidian, { onNavigate(AdminSection.STUDENTS) }, Modifier.weight(1f))
                    StatSummaryCard("Active Students", "$activeStudents", Icons.Filled.School, DscEmerald, { onNavigate(AdminSection.STUDENTS) }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatSummaryCard("Total Teachers", "${data.teachers.size}", Icons.Filled.Groups, DscGold, { if (isOwner) onNavigate(AdminSection.TEACHERS) }, Modifier.weight(1f))
                    StatSummaryCard("Total Classes", "${data.classes.size}", Icons.Filled.Class, DscObsidian, { onNavigate(AdminSection.CLASSES) }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatSummaryCard("Total Batches", "${data.batches.size}", Icons.Filled.Schedule, DscGold, { onNavigate(AdminSection.BATCHES) }, Modifier.weight(1f))
                    StatSummaryCard("Live Now", "$liveToday", Icons.Filled.Videocam, DscCrimson, { onNavigate(AdminSection.LIVE_CLASSES) }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatSummaryCard("Upcoming Live", "$upcomingLive", Icons.Filled.AccessTime, DscObsidian, { onNavigate(AdminSection.LIVE_CLASSES) }, Modifier.weight(1f))
                    StatSummaryCard("Notes Uploaded", "${data.notes.size}", Icons.Filled.Description, DscEmerald, { onNavigate(AdminSection.NOTES) }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatSummaryCard("Video Lessons", "${data.videos.size}", Icons.Filled.PlayCircle, DscGold, { onNavigate(AdminSection.VIDEOS) }, Modifier.weight(1f))
                    StatSummaryCard("Active Notices", "$activeNotices", Icons.Filled.Campaign, DscCrimson, { onNavigate(AdminSection.NOTICES) }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StudentManagementSection(
    data: CoachingDashboardData,
    viewModel: CoachingViewModel,
    onAddStudent: () -> Unit,
    onBulkImport: () -> Unit,
    onEditStudent: (StudentRecord) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var selectedClassFilter by remember { mutableStateOf("ALL") }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val csv = BulkStudentParser.formatStudentDirectoryCsv(data.students)
            PhotoAndFileUtils.writeTextToUri(context, uri, csv)
        }
    }

    val distinctClasses = remember(data.students) {
        listOf("ALL") + data.students.map { it.className }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filtered = remember(data.students, search, selectedClassFilter) {
        data.students.filter { st ->
            val clsOk = selectedClassFilter == "ALL" || st.className.equals(selectedClassFilter, true)
            val qOk = search.isBlank() ||
                st.fullName.contains(search, true) ||
                st.fatherName.contains(search, true) ||
                st.username.contains(search, true) ||
                st.className.contains(search, true) ||
                st.batchName.contains(search, true) ||
                st.batchTiming.contains(search, true)
            clsOk && qOk
        }
    }

    Scaffold(
        floatingActionButton = {
            if (viewModel.hasStaffPermission(TeacherPermission.ADD_STUDENTS)) {
                FloatingActionButton(
                    onClick = onAddStudent,
                    containerColor = DscObsidian,
                    contentColor = DscGoldBright,
                    modifier = Modifier.testTag("fab_add_student")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Student")
                }
            }
        }
    ) { pad ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (viewModel.hasStaffPermission(TeacherPermission.BULK_IMPORT)) {
                        Button(
                            onClick = onBulkImport,
                            colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bulk Import")
                        }
                    }
                    OutlinedButton(
                        onClick = { exportCsvLauncher.launch("DSC_Students_${PhotoAndFileUtils.todayDateKey()}.csv") },
                        enabled = data.students.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export CSV")
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search name, father, username, class, timing") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    distinctClasses.forEach { cls ->
                        FilterChip(
                            selected = selectedClassFilter == cls,
                            onClick = { selectedClassFilter = cls },
                            label = { Text(cls) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.People,
                        title = "No Students Found",
                        message = "Add students individually or paste a whole class list using Bulk Import.",
                        actionLabel = "Open Bulk Import",
                        onAction = onBulkImport
                    )
                }
            } else {
                items(filtered, key = { it.id }) { st ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditStudent(st) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudentAvatar(
                                fullName = st.fullName,
                                photoBase64 = data.studentPhotos[st.id],
                                photoUrl = st.photoUrl,
                                size = 50.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(st.fullName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    StatusPill(text = st.accountStatus, tone = st.accountStatus)
                                }
                                Text(
                                    "Father: ${st.fatherName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "@${st.username}  •  ${st.className}  •  ${st.batchTiming}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DscGold
                                )
                            }
                            Icon(Icons.Filled.Edit, contentDescription = "Manage Student", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentEditorScreen(
    existingStudent: StudentRecord?,
    existingPhotoBase64: String?,
    data: CoachingDashboardData,
    isBusy: Boolean,
    viewModel: CoachingViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isEditing = existingStudent != null

    var fullName by remember(existingStudent) { mutableStateOf(existingStudent?.fullName ?: "") }
    var fatherName by remember(existingStudent) { mutableStateOf(existingStudent?.fatherName ?: "") }
    var schoolName by remember(existingStudent) { mutableStateOf(existingStudent?.schoolName ?: "") }
    var className by remember(existingStudent) { mutableStateOf(existingStudent?.className ?: "") }
    var batchName by remember(existingStudent) { mutableStateOf(existingStudent?.batchName ?: "Morning Batch") }
    var batchTiming by remember(existingStudent) { mutableStateOf(existingStudent?.batchTiming ?: "") }
    var contactNumber by remember(existingStudent) { mutableStateOf(existingStudent?.contactNumber ?: "") }
    var parentContact by remember(existingStudent) { mutableStateOf(existingStudent?.parentContactNumber ?: "") }
    var isActive by remember(existingStudent) { mutableStateOf((existingStudent?.accountStatus ?: "ACTIVE") == "ACTIVE") }

    val existingUsernames = remember(data.students) { data.students.map { it.username }.toSet() }
    var username by remember(existingStudent) { mutableStateOf(existingStudent?.username ?: "") }
    var usernameEditedManually by remember { mutableStateOf(isEditing) }

    var photoBase64 by remember(existingPhotoBase64) { mutableStateOf(existingPhotoBase64) }
    var removePhoto by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var resetTempPasswordShown by remember { mutableStateOf<String?>(null) }

    val classSuggestions = remember(data.classes) {
        (data.classes.map { it.name } + listOf("Class 6", "Class 7", "Class 8", "Class 9", "Class 10", "Class 11", "Class 12")).distinct()
    }
    val timingSuggestions = remember(data.batches) {
        (data.batches.map { it.batchTiming }.filter { it.isNotBlank() } +
            listOf("7:00 AM - 8:30 AM", "8:30 AM - 10:00 AM", "4:00 PM - 5:30 PM", "5:30 PM - 7:00 PM")).distinct()
    }

    // Zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = PhotoAndFileUtils.compressUriToBase64(context, uri)
            if (encoded != null) {
                photoBase64 = encoded
                removePhoto = false
            }
        }
    }

    // Quick camera capture preview
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            photoBase64 = PhotoAndFileUtils.compressBitmapToBase64(bitmap)
            removePhoto = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit Student Profile" else "Add New Student") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DscObsidian, titleContentColor = Color.White)
            )
        }
    ) { pad ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
        ) {
            // Photo Management Card (Sir has 100% control over student photo!)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudentAvatar(
                            fullName = fullName.ifBlank { "Student" },
                            photoBase64 = if (removePhoto) null else photoBase64,
                            size = 88.dp
                        )
                        Text("Official Student Photo", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.testTag("pick_student_photo_button")
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Gallery")
                            }
                            OutlinedButton(onClick = { cameraLauncher.launch(null) }) {
                                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Camera")
                            }
                            if (!photoBase64.isNullOrBlank() && !removePhoto) {
                                TextButton(onClick = {
                                    photoBase64 = null
                                    removePhoto = true
                                }) {
                                    Text("Remove", color = DscCrimson)
                                }
                            }
                        }
                    }
                }
            }

            // Form Fields
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = {
                                fullName = it
                                if (!isEditing && !usernameEditedManually && it.trim().length >= 2) {
                                    username = CredentialCrypto.generateUniqueUsername(it, existingUsernames)
                                }
                            },
                            label = { Text("Student Full Name *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("student_fullname_input")
                        )

                        OutlinedTextField(
                            value = fatherName,
                            onValueChange = { fatherName = it },
                            label = { Text("Father's Name *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("student_fathername_input")
                        )

                        if (!isEditing) {
                            OutlinedTextField(
                                value = username,
                                onValueChange = {
                                    usernameEditedManually = true
                                    username = it.lowercase()
                                },
                                label = { Text("Auto-Generated Username (Editable)") },
                                supportingText = { Text("A unique strong temporary password is generated automatically upon saving.") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("student_auto_username_input")
                            )
                        } else {
                            OutlinedTextField(
                                value = username,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Student Username") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        FreeTextWithQuickChipsField(
                            value = className,
                            onValueChange = { className = it },
                            label = "Class * (Type freely or tap chip)",
                            placeholder = "e.g. 10th, 12th Science",
                            suggestions = classSuggestions,
                            testTagName = "student_class_input"
                        )

                        OutlinedTextField(
                            value = batchName,
                            onValueChange = { batchName = it },
                            label = { Text("Batch Name *") },
                            placeholder = { Text("e.g. Morning Batch") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        FreeTextWithQuickChipsField(
                            value = batchTiming,
                            onValueChange = { batchTiming = it },
                            label = "Batch Timing * (Type freely or tap chip)",
                            placeholder = "e.g. 7:00 AM - 8:30 AM",
                            suggestions = timingSuggestions,
                            testTagName = "student_timing_input"
                        )

                        OutlinedTextField(
                            value = schoolName,
                            onValueChange = { schoolName = it },
                            label = { Text("School Name (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = contactNumber,
                                onValueChange = { contactNumber = it },
                                label = { Text("Student Phone") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = parentContact,
                                onValueChange = { parentContact = it },
                                label = { Text("Parent Phone") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Account Status", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (isActive) "Active — student can sign in" else "Suspended — login blocked",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isActive) DscEmerald else DscCrimson
                                )
                            }
                            Switch(checked = isActive, onCheckedChange = { isActive = it })
                        }

                        Button(
                            onClick = {
                                val statusStr = if (isActive) "ACTIVE" else "SUSPENDED"
                                if (existingStudent == null) {
                                    viewModel.addStudent(
                                        fullName, fatherName, schoolName, className, batchName, batchTiming,
                                        username, contactNumber, parentContact, statusStr, photoBase64
                                    )
                                    onBack()
                                } else {
                                    viewModel.updateStudent(
                                        student = existingStudent,
                                        fullName = fullName,
                                        fatherName = fatherName,
                                        schoolName = schoolName,
                                        className = className,
                                        batchName = batchName,
                                        batchTiming = batchTiming,
                                        contactNumber = contactNumber,
                                        parentContactNumber = parentContact,
                                        accountStatus = statusStr,
                                        newPhotoBase64 = if (removePhoto) null else photoBase64,
                                        removePhoto = removePhoto,
                                        onDone = onBack
                                    )
                                }
                            },
                            enabled = !isBusy && fullName.trim().length >= 2 && fatherName.trim().length >= 2 &&
                                className.isNotBlank() && batchTiming.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("save_student_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(Modifier.size(20.dp), color = DscGoldBright, strokeWidth = 2.dp)
                            } else {
                                Text(if (isEditing) "Save All Changes" else "Create Student Account", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (existingStudent != null) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.resetStudentPassword(existingStudent) { newPass ->
                                            resetTempPasswordShown = newPass
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Reset Password")
                                }
                                if (viewModel.hasStaffPermission(TeacherPermission.DELETE_STUDENTS)) {
                                    OutlinedButton(
                                        onClick = { showDeleteConfirm = true },
                                        border = BorderStroke(1.dp, DscCrimson),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = null, tint = DscCrimson, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Delete", color = DscCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && existingStudent != null) {
        ConfirmActionDialog(
            title = "Delete Student?",
            message = "Remove ${existingStudent.fullName} (@${existingStudent.username}) and their login access permanently?",
            confirmLabel = "Delete Student",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteStudent(existingStudent, onDone = onBack)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (resetTempPasswordShown != null && existingStudent != null) {
        CreatedStudentCredentialDialog(
            credential = GeneratedStudentCredential(
                studentId = existingStudent.id,
                fullName = existingStudent.fullName,
                fatherName = existingStudent.fatherName,
                className = existingStudent.className,
                batchName = existingStudent.batchName,
                batchTiming = existingStudent.batchTiming,
                username = existingStudent.username,
                temporaryPassword = resetTempPasswordShown!!,
                accountStatus = existingStudent.accountStatus
            ),
            onDismiss = { resetTempPasswordShown = null }
        )
    }
}

@Composable
fun CreatedStudentCredentialDialog(
    credential: GeneratedStudentCredential,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val txtContent = remember(credential) { BulkStudentParser.formatCredentialsTxt(listOf(credential)) }
    val saveTxtLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            PhotoAndFileUtils.writeTextToUri(context, uri, txtContent)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Student Credentials Generated") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Share privately with the student. Temporary passwords are only displayed now.", style = MaterialTheme.typography.bodySmall)
                Surface(color = DscGoldSoft, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Name: ${credential.fullName}", fontWeight = FontWeight.Bold)
                        Text("Father: ${credential.fatherName}", style = MaterialTheme.typography.bodySmall)
                        Text("Class: ${credential.className} • ${credential.batchTiming}", style = MaterialTheme.typography.bodySmall)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text("Username: ${credential.username}", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                        Text("Temp Password: ${credential.temporaryPassword}", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = DscObsidian)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { PhotoAndFileUtils.copyToClipboard(context, "Student Login", txtContent) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy")
                    }
                    OutlinedButton(
                        onClick = { saveTxtLauncher.launch("${credential.username}_credentials.txt") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save TXT")
                    }
                }
                OutlinedButton(
                    onClick = { PhotoAndFileUtils.shareTextFile(context, "${credential.username}_credentials.txt", txtContent) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Credentials")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright)
            ) {
                Text("Done")
            }
        }
    )
}
