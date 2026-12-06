package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.LiveClassRecord
import com.example.data.model.NoticeRecord
import com.example.data.model.StudentRecord
import com.example.data.util.PhotoAndFileUtils
import com.example.ui.components.DscLogoBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LiveNewsTickerBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.DscCharcoal
import com.example.ui.theme.DscCrimson
import com.example.ui.theme.DscCrimsonSoft
import com.example.ui.theme.DscEmerald
import com.example.ui.theme.DscGold
import com.example.ui.theme.DscGoldBright
import com.example.ui.theme.DscGoldSoft
import com.example.ui.theme.DscObsidian
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.CoachingDashboardData
import com.example.viewmodel.CoachingViewModel

enum class StudentSection(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    LIVE("Live", Icons.Filled.Videocam),
    NOTES("Notes", Icons.Filled.Description),
    VIDEOS("Videos", Icons.Filled.PlayCircle),
    PROFILE("Profile", Icons.Filled.Person),
    NOTICES("Notices", Icons.Filled.Campaign),
    ATTENDANCE("Attendance", Icons.AutoMirrored.Filled.FactCheck),
    NOTIFICATIONS("Alerts", Icons.Filled.Notifications),
    CHANGE_PASSWORD("Password", Icons.Filled.Key)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentPortalHost(
    student: StudentRecord,
    data: CoachingDashboardData,
    viewModel: CoachingViewModel,
    isBusy: Boolean,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var currentSection by remember { mutableStateOf(StudentSection.HOME) }
    var selectedLiveClass by remember { mutableStateOf<LiveClassRecord?>(null) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            PhotoAndFileUtils.showLocalBatchReminder(
                context,
                "DSC Batch Reminders Enabled",
                "You will receive reminders for ${student.className} (${student.batchTiming})."
            )
        }
    }

    val primaryTabs = listOf(
        StudentSection.HOME,
        StudentSection.LIVE,
        StudentSection.NOTES,
        StudentSection.VIDEOS,
        StudentSection.PROFILE
    )

    val unreadCount = remember(data.notifications, viewModel.currentUserId) {
        data.notifications.count { n ->
            data.matchesAudience(n.targetClass, n.targetBatch, student.className, student.batchName) &&
                viewModel.currentUserId !in n.readByUids
        }
    }

    if (selectedLiveClass != null) {
        BackHandler { selectedLiveClass = null }
        StudentLiveClassDetailScreen(
            liveClass = selectedLiveClass!!,
            data = data,
            viewModel = viewModel,
            onBack = { selectedLiveClass = null }
        )
        return
    }

    if (currentSection == StudentSection.CHANGE_PASSWORD) {
        BackHandler { currentSection = StudentSection.PROFILE }
        ForceChangePasswordScreen(
            student = student,
            isForcedFirstLogin = false,
            isBusy = isBusy,
            onSubmitNewPassword = { p1, p2 ->
                viewModel.completePasswordChange(student, p1, p2)
                currentSection = StudentSection.PROFILE
            },
            onCancel = { currentSection = StudentSection.PROFILE }
        )
        return
    }

    if (currentSection != StudentSection.HOME) {
        BackHandler { currentSection = StudentSection.HOME }
    }

    val tickerHeadlines = remember(data.timings, data.notices, data.appSettings, student.className, student.batchName) {
        data.buildTickerHeadlines(student.className, student.batchName)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp
        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = DscObsidian,
                    contentColor = Color.White,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(Modifier.height(16.dp))
                    DscLogoBadge(shortName = data.appSettings.shortName, size = 44.dp)
                    Spacer(Modifier.height(20.dp))
                    primaryTabs.forEach { tab ->
                        NavigationRailItem(
                            selected = currentSection == tab,
                            onClick = { currentSection = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }

            Scaffold(
                topBar = {
                    Column {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (currentSection !in primaryTabs) {
                                        IconButton(onClick = { currentSection = StudentSection.HOME }) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                        }
                                    } else {
                                        DscLogoBadge(shortName = data.appSettings.shortName, size = 36.dp)
                                        Spacer(Modifier.width(10.dp))
                                    }
                                    Column {
                                        Text(
                                            text = if (currentSection == StudentSection.HOME) data.appSettings.coachingName else currentSection.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "${student.className} • ${student.batchName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { currentSection = StudentSection.NOTIFICATIONS },
                                    modifier = Modifier.testTag("student_notifications_bell")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (unreadCount > 0) {
                                                Badge(containerColor = DscCrimson) {
                                                    Text("$unreadCount", color = Color.White)
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                                    }
                                }
                                StudentAvatar(
                                    fullName = student.fullName,
                                    photoBase64 = data.myStudentPhotoBase64,
                                    photoUrl = student.photoUrl,
                                    size = 34.dp,
                                    modifier = Modifier
                                        .padding(end = 12.dp)
                                        .clickable { currentSection = StudentSection.PROFILE }
                                )
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                        // TOP LIVE SCROLLING NEWS / ALERT TICKER BAR
                        LiveNewsTickerBar(
                            headlines = tickerHeadlines,
                            onClick = { currentSection = StudentSection.NOTICES }
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            primaryTabs.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentSection == tab,
                                    onClick = { currentSection = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentSection) {
                        StudentSection.HOME -> StudentHomeDashboard(
                            student = student,
                            data = data,
                            onNavigate = { currentSection = it },
                            onOpenLiveClass = { selectedLiveClass = it },
                            onEnableReminderPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    PhotoAndFileUtils.showLocalBatchReminder(
                                        context,
                                        "DSC Class Reminder",
                                        "${student.className} • ${student.batchTiming}"
                                    )
                                }
                            }
                        )
                        StudentSection.LIVE -> StudentLiveClassesList(
                            student = student,
                            data = data,
                            onOpenLiveClass = { selectedLiveClass = it }
                        )
                        StudentSection.NOTES -> StudentNotesScreen(student = student, data = data)
                        StudentSection.VIDEOS -> StudentVideosScreen(student = student, data = data)
                        StudentSection.NOTICES -> StudentNoticesScreen(student = student, data = data)
                        StudentSection.NOTIFICATIONS -> StudentNotificationsScreen(
                            student = student,
                            data = data,
                            currentUserId = viewModel.currentUserId,
                            onMarkRead = { viewModel.markNotificationRead(it) },
                            onOpenSection = { sectionName ->
                                currentSection = when (sectionName) {
                                    "LIVE_CLASSES" -> StudentSection.LIVE
                                    "NOTES" -> StudentSection.NOTES
                                    "VIDEOS" -> StudentSection.VIDEOS
                                    "NOTICES" -> StudentSection.NOTICES
                                    else -> StudentSection.HOME
                                }
                            }
                        )
                        StudentSection.ATTENDANCE -> StudentAttendanceScreen(data = data)
                        StudentSection.PROFILE -> StudentLockedProfileScreen(
                            student = student,
                            photoBase64 = data.myStudentPhotoBase64,
                            onChangePassword = { currentSection = StudentSection.CHANGE_PASSWORD },
                            onSignOut = onSignOut
                        )
                        StudentSection.CHANGE_PASSWORD -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentHomeDashboard(
    student: StudentRecord,
    data: CoachingDashboardData,
    onNavigate: (StudentSection) -> Unit,
    onOpenLiveClass: (LiveClassRecord) -> Unit,
    onEnableReminderPermission: () -> Unit
) {
    val myTimings = remember(data.timings, student.className, student.batchName) {
        data.timings.filter {
            it.active && data.matchesAudience(it.targetClass, it.targetBatch, student.className, student.batchName)
        }
    }
    val todayTiming = myTimings.firstOrNull()

    val myNotices = remember(data.notices, student.className, student.batchName) {
        data.notices.filter {
            !it.archived && data.matchesAudience(it.targetClass, it.targetBatch, student.className, student.batchName)
        }
    }
    val myLiveClasses = remember(data.liveClasses, student.className, student.batchName) {
        data.liveClasses.filter {
            data.matchesAudience(it.targetClass, it.targetBatch, student.className, student.batchName)
        }
    }
    val attendancePercent = remember(data.attendance) {
        if (data.attendance.isEmpty()) 0 else {
            val present = data.attendance.count { it.status == "PRESENT" }
            (present * 100) / data.attendance.size
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Student Welcome Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudentAvatar(
                        fullName = student.fullName,
                        photoBase64 = data.myStudentPhotoBase64,
                        photoUrl = student.photoUrl,
                        size = 58.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Welcome, ${student.fullName}",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "S/O ${student.fatherName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(text = student.className, tone = "GOLD")
                            StatusPill(text = student.batchTiming, tone = "ACTIVE")
                        }
                    }
                }
            }
        }

        // Prominent TODAY'S CLASS TIMING BANNER
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("todays_timing_banner"),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = DscObsidian)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(DscObsidian, DscCharcoal)))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AccessTime, contentDescription = null, tint = DscGoldBright, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "TODAY'S CLASS TIMING",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = DscGoldBright,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        if (todayTiming != null) {
                            StatusPill(text = todayTiming.dateText.ifBlank { "Today" }, tone = "GOLD")
                        }
                    }

                    if (todayTiming != null) {
                        Text(
                            text = todayTiming.timingDisplay,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                color = Color.White,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Class: ${todayTiming.targetClass}  •  Batch: ${todayTiming.targetBatch}  •  Teacher: ${todayTiming.teacherName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        if (todayTiming.message.isNotBlank()) {
                            Surface(
                                color = Color.White.copy(alpha = 0.08f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = todayTiming.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "No class timing has been announced for today.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Text(
                            text = "Regular Assigned Batch: ${student.batchName} (${student.batchTiming})",
                            style = MaterialTheme.typography.bodySmall,
                            color = DscGoldBright
                        )
                    }

                    // Batch Reminder Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val offsets = data.appSettings.reminderOffsets.joinToString("/") { "${it}m" }
                        Text(
                            text = "Reminders: $offsets before class",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                        OutlinedButton(
                            onClick = onEnableReminderPermission,
                            border = BorderStroke(1.dp, DscGold),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = DscGoldBright, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Enable Alerts", color = DscGoldBright, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Quick Module Grid (2 columns)
        item {
            SectionHeader(title = "Student Modules", subtitle = "Class ${student.className} resources")
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StudentQuickTile(
                        title = "Live Classes",
                        subtitle = "${myLiveClasses.count { it.status == "LIVE_NOW" || it.status == "SCHEDULED" }} active",
                        icon = Icons.Filled.Videocam,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(StudentSection.LIVE) }
                    )
                    StudentQuickTile(
                        title = "Notes",
                        subtitle = "${data.notes.count { data.matchesAudience(it.targetClass, it.targetBatch, student.className, student.batchName) }} materials",
                        icon = Icons.Filled.Description,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(StudentSection.NOTES) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StudentQuickTile(
                        title = "Videos",
                        subtitle = "${data.videos.count { data.matchesAudience(it.targetClass, it.targetBatch, student.className, student.batchName) }} lessons",
                        icon = Icons.Filled.PlayCircle,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(StudentSection.VIDEOS) }
                    )
                    StudentQuickTile(
                        title = "Notices",
                        subtitle = "${myNotices.size} updates",
                        icon = Icons.Filled.Campaign,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(StudentSection.NOTICES) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StudentQuickTile(
                        title = "Attendance",
                        subtitle = if (data.attendance.isEmpty()) "No records" else "$attendancePercent% present",
                        icon = Icons.AutoMirrored.Filled.FactCheck,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(StudentSection.ATTENDANCE) }
                    )
                    StudentQuickTile(
                        title = "My Profile",
                        subtitle = "Official ID Card",
                        icon = Icons.Filled.Person,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(StudentSection.PROFILE) }
                    )
                }
            }
        }

        // Active / Upcoming Live Class Highlight
        val featuredLive = myLiveClasses.firstOrNull { it.status == "LIVE_NOW" || it.status == "SCHEDULED" }
        if (featuredLive != null) {
            item {
                SectionHeader(
                    title = "Upcoming Live Class",
                    actionLabel = "All Live",
                    onActionClick = { onNavigate(StudentSection.LIVE) }
                )
                Spacer(Modifier.height(8.dp))
                LiveClassSummaryCard(liveClass = featuredLive, onClick = { onOpenLiveClass(featuredLive) })
            }
        }

        // Latest Notices
        if (myNotices.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Latest Notices & Alerts",
                    actionLabel = "View All",
                    onActionClick = { onNavigate(StudentSection.NOTICES) }
                )
            }
            items(myNotices.take(3), key = { it.id }) { notice ->
                NoticeDisplayCard(notice = notice)
            }
        }
    }
}

@Composable
private fun StudentQuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = DscGoldSoft,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = DscObsidian, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun StudentLockedProfileScreen(
    student: StudentRecord,
    photoBase64: String?,
    onChangePassword: () -> Unit,
    onSignOut: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("student_locked_profile_screen")
    ) {
        // Official ID Card Header
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = DscObsidian)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudentAvatar(
                        fullName = student.fullName,
                        photoBase64 = photoBase64,
                        photoUrl = student.photoUrl,
                        size = 96.dp
                    )
                    Text(
                        text = student.fullName,
                        style = MaterialTheme.typography.headlineSmall.copy(color = Color.White, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "@${student.username}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = DscGoldBright,
                            fontFamily = MonoFontFamily
                        )
                    )
                    StatusPill(text = student.accountStatus, tone = student.accountStatus)
                }
            }
        }

        // Strict Read-Only Lock Notice
        item {
            Surface(
                color = DscGoldSoft,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, DscGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = "Profile Locked", tint = DscObsidian)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Your profile photo, name, father's name, class, and batch timing are locked and managed exclusively by Dheeraj Sir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DscObsidian
                    )
                }
            }
        }

        // Official Profile Fields (Zero Edit Affordances for Student!)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileReadOnlyRow("Student Full Name", student.fullName)
                    HorizontalDivider()
                    ProfileReadOnlyRow("Father's Name", student.fatherName)
                    HorizontalDivider()
                    ProfileReadOnlyRow("Username", student.username)
                    HorizontalDivider()
                    ProfileReadOnlyRow("Class", student.className)
                    HorizontalDivider()
                    ProfileReadOnlyRow("Batch", student.batchName)
                    HorizontalDivider()
                    ProfileReadOnlyRow("Batch Timing", student.batchTiming)
                    if (student.schoolName.isNotBlank()) {
                        HorizontalDivider()
                        ProfileReadOnlyRow("School Name", student.schoolName)
                    }
                    if (student.contactNumber.isNotBlank()) {
                        HorizontalDivider()
                        ProfileReadOnlyRow("Contact Number", student.contactNumber)
                    }
                    if (student.parentContactNumber.isNotBlank()) {
                        HorizontalDivider()
                        ProfileReadOnlyRow("Parent Contact", student.parentContactNumber)
                    }
                }
            }
        }

        // Allowed Student Account Actions: Change Password & Sign Out
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onChangePassword,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("student_change_password_button")
                ) {
                    Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Change Password")
                }
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = DscCrimson, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("student_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Log Out")
                }
            }
        }
    }
}

@Composable
private fun ProfileReadOnlyRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value.ifBlank { "—" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StudentLiveClassesList(
    student: StudentRecord,
    data: CoachingDashboardData,
    onOpenLiveClass: (LiveClassRecord) -> Unit
) {
    val list = remember(data.liveClasses, student.className, student.batchName) {
        data.liveClasses.filter { data.matchesAudience(it.targetClass, it.targetBatch, student.className, student.batchName) }
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (list.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Videocam,
                    title = "No Live Classes Scheduled",
                    message = "Scheduled live classes for ${student.className} (${student.batchName}) will appear here."
                )
            }
        } else {
            items(list, key = { it.id }) { lc ->
                LiveClassSummaryCard(liveClass = lc, onClick = { onOpenLiveClass(lc) })
            }
        }
    }
}

@Composable
fun LiveClassSummaryCard(
    liveClass: LiveClassRecord,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (liveClass.status == "LIVE_NOW") 1.5.dp else 1.dp,
            color = if (liveClass.status == "LIVE_NOW") DscEmerald else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(liveClass.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                StatusPill(text = liveClass.status.replace("_", " "), tone = liveClass.status)
            }
            Text(
                text = "${liveClass.teacherName} • ${liveClass.targetClass} (${liveClass.targetBatch})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${liveClass.scheduledDate}  |  ${liveClass.startTime}${if (liveClass.endTime.isNotBlank()) " - ${liveClass.endTime}" else ""}",
                style = MaterialTheme.typography.labelMedium,
                color = DscGold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentLiveClassDetailScreen(
    liveClass: LiveClassRecord,
    data: CoachingDashboardData,
    viewModel: CoachingViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var commentText by remember { mutableStateOf("") }

    DisposableEffect(liveClass.id) {
        viewModel.observeCommentsForLiveClass(liveClass.id)
        onDispose { viewModel.observeCommentsForLiveClass(null) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Live Class Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = DscObsidian)) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(text = liveClass.status.replace("_", " "), tone = liveClass.status)
                            Text(liveClass.title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                            Text(
                                text = "Teacher: ${liveClass.teacherName} • ${liveClass.scheduledDate} at ${liveClass.startTime}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DscGoldBright
                            )
                            if (liveClass.description.isNotBlank()) {
                                Text(liveClass.description, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                            }
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = { PhotoAndFileUtils.openExternalUrl(context, liveClass.streamUrl) },
                                enabled = liveClass.status != "CANCELLED" && liveClass.streamUrl.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = DscGold, contentColor = DscObsidian),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("join_live_class_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Join Live Class", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Class Discussion",
                        subtitle = if (liveClass.commentsEnabled) "Ask doubts respectfully" else "Comments disabled by teacher"
                    )
                }

                if (data.activeComments.isEmpty()) {
                    item {
                        Text(
                            "No comments yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(data.activeComments, key = { it.id }) { c ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (c.pinned) DscGoldSoft else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (c.pinned) {
                                        Icon(Icons.Filled.PushPin, contentDescription = "Pinned", tint = DscGold, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(c.authorName, style = MaterialTheme.typography.labelLarge)
                                    Spacer(Modifier.width(6.dp))
                                    StatusPill(text = c.authorRole, tone = if (c.authorRole != "STUDENT") "GOLD" else "NEUTRAL")
                                }
                                Text(c.message, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            if (liveClass.commentsEnabled && liveClass.status != "COMPLETED" && liveClass.status != "CANCELLED") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("Write a doubt or comment...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (commentText.isNotBlank()) {
                                viewModel.postComment(liveClass.id, commentText)
                                commentText = ""
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Comment", tint = DscObsidian)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentNotesScreen(student: StudentRecord, data: CoachingDashboardData) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val notes = remember(data.notes, student.className, student.batchName, query) {
        data.notes
            .filter { data.matchesAudience(it.targetClass, it.targetBatch, student.className, student.batchName) }
            .filter {
                query.isBlank() ||
                    it.title.contains(query, true) ||
                    it.subject.contains(query, true) ||
                    it.chapter.contains(query, true)
            }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search notes by title, subject, or chapter") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (notes.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Description,
                    title = "No Study Notes Yet",
                    message = "Uploaded PDFs and handwritten notes for ${student.className} will appear here."
                )
            }
        } else {
            items(notes, key = { it.id }) { note ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(note.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusPill(text = note.fileType, tone = "GOLD")
                        }
                        Text("${note.subject} • ${note.chapter.ifBlank { note.targetClass }}", style = MaterialTheme.typography.bodySmall, color = DscGold)
                        if (note.description.isNotBlank()) {
                            Text(note.description, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (note.fileUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = { PhotoAndFileUtils.openExternalUrl(context, note.fileUrl) },
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open / Download Note")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentVideosScreen(student: StudentRecord, data: CoachingDashboardData) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val videos = remember(data.videos, student.className, student.batchName, query) {
        data.videos
            .filter { data.matchesAudience(it.targetClass, it.targetBatch, student.className, student.batchName) }
            .filter {
                query.isBlank() ||
                    it.title.contains(query, true) ||
                    it.subject.contains(query, true) ||
                    it.chapter.contains(query, true)
            }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search videos by subject or chapter") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (videos.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.PlayCircle,
                    title = "No Video Lessons Yet",
                    message = "Video lessons assigned to ${student.className} will appear here."
                )
            }
        } else {
            items(videos, key = { it.id }) { v ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(v.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusPill(text = v.provider, tone = "GOLD")
                        }
                        Text("${v.subject} • ${v.chapter.ifBlank { v.targetClass }}", style = MaterialTheme.typography.bodySmall, color = DscGold)
                        if (v.description.isNotBlank()) {
                            Text(v.description, style = MaterialTheme.typography.bodyMedium)
                        }
                        Button(
                            onClick = { PhotoAndFileUtils.openExternalUrl(context, v.videoUrl) },
                            colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright)
                        ) {
                            Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Watch Lesson")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentNoticesScreen(student: StudentRecord, data: CoachingDashboardData) {
    val todayKey = remember { PhotoAndFileUtils.todayDateKey() }
    val notices = remember(data.notices, student.className, student.batchName) {
        data.notices.filter { n ->
            !n.archived &&
                data.matchesAudience(n.targetClass, n.targetBatch, student.className, student.batchName) &&
                (n.expiryDate.isBlank() || n.expiryDate >= todayKey)
        }
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (notices.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Campaign,
                    title = "No Active Notices",
                    message = "Official coaching announcements and alerts will appear here."
                )
            }
        } else {
            items(notices, key = { it.id }) { notice ->
                NoticeDisplayCard(notice = notice)
            }
        }
    }
}

@Composable
fun NoticeDisplayCard(notice: NoticeRecord) {
    val isUrgent = notice.priority == "URGENT"
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isUrgent) DscCrimsonSoft else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isUrgent) 1.5.dp else 1.dp,
            color = if (isUrgent) DscCrimson else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = notice.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isUrgent) DscCrimson else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(text = notice.priority, tone = notice.priority)
            }
            Text(
                text = "${notice.noticeType} • ${notice.targetClass} (${notice.targetBatch})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(notice.description, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun StudentNotificationsScreen(
    student: StudentRecord,
    data: CoachingDashboardData,
    currentUserId: String,
    onMarkRead: (String) -> Unit,
    onOpenSection: (String) -> Unit
) {
    val list = remember(data.notifications, student.className, student.batchName) {
        data.notifications.filter {
            data.matchesAudience(it.targetClass, it.targetBatch, student.className, student.batchName)
        }
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (list.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Notifications,
                    title = "No Notifications",
                    message = "You're all caught up!"
                )
            }
        } else {
            items(list, key = { it.id }) { n ->
                val isRead = currentUserId in n.readByUids
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (!isRead) onMarkRead(n.id)
                            onOpenSection(n.relatedSection)
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isRead) MaterialTheme.colorScheme.surface else DscGoldSoft
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(n.message, style = MaterialTheme.typography.bodySmall)
                        }
                        if (!isRead) {
                            StatusPill(text = "NEW", tone = "GOLD")
                        } else {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Read", tint = DscEmerald, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentAttendanceScreen(data: CoachingDashboardData) {
    val total = data.attendance.size
    val present = data.attendance.count { it.status == "PRESENT" }
    val percent = if (total == 0) 0 else (present * 100) / total

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = DscObsidian)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Attendance Summary", style = MaterialTheme.typography.titleMedium, color = DscGoldBright)
                        Text("$present Present out of $total sessions", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                    }
                    Text(
                        "$percent%",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = Color.White,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
        if (data.attendance.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.FactCheck,
                    title = "No Attendance Records Yet",
                    message = "Daily attendance marked by your teacher will appear here."
                )
            }
        } else {
            items(data.attendance, key = { it.id }) { rec ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(rec.dateKey, style = MaterialTheme.typography.titleSmall, fontFamily = MonoFontFamily)
                            Text("${rec.className} • ${rec.batchName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(text = rec.status, tone = rec.status)
                    }
                }
            }
        }
    }
}
