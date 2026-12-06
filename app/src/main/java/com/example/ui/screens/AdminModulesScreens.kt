package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.LiveClassRecord
import com.example.data.util.PhotoAndFileUtils
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FreeTextWithQuickChipsField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.DscCrimson
import com.example.ui.theme.DscEmerald
import com.example.ui.theme.DscGold
import com.example.ui.theme.DscGoldBright
import com.example.ui.theme.DscGoldSoft
import com.example.ui.theme.DscObsidian
import com.example.viewmodel.CoachingDashboardData
import com.example.viewmodel.CoachingViewModel

@Composable
fun TodayTimingPublisherSection(
    data: CoachingDashboardData,
    viewModel: CoachingViewModel,
    isBusy: Boolean
) {
    var targetClass by remember { mutableStateOf("") }
    var targetBatch by remember { mutableStateOf("ALL") }
    var dateText by remember { mutableStateOf(PhotoAndFileUtils.todayDisplayDate()) }
    var timingDisplay by remember { mutableStateOf("") }
    var teacherName by remember { mutableStateOf(viewModel.currentActorName()) }
    var message by remember { mutableStateOf("") }
    var showInTicker by remember { mutableStateOf(true) }
    var confirmInstituteBroadcast by remember { mutableStateOf(false) }

    val classSuggestions = remember(data.classes) {
        (listOf("ALL") + data.classes.map { it.name } + listOf("Class 9", "Class 10", "Class 11", "Class 12")).distinct()
    }
    val timingSuggestions = remember(data.batches) {
        (data.batches.map { it.batchTiming }.filter { it.isNotBlank() } +
            listOf("7:00 AM - 8:30 AM", "8:30 AM - 10:00 AM", "4:00 PM - 5:30 PM", "5:30 PM - 7:00 PM")).distinct()
    }

    fun submit() {
        viewModel.publishTodayTiming(
            targetClass = targetClass.ifBlank { "ALL" },
            targetBatch = targetBatch.ifBlank { "ALL" },
            dateText = dateText,
            startTime = timingDisplay,
            endTime = "",
            timingDisplay = timingDisplay,
            teacherName = teacherName,
            message = message,
            showInTicker = showInTicker
        )
        message = ""
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                title = "Send Today's Timing",
                subtitle = "Type any Class & Batch Timing freely — updates student banners & top ticker live"
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FreeTextWithQuickChipsField(
                        value = targetClass,
                        onValueChange = { targetClass = it },
                        label = "Target Class (Type freely or ALL)",
                        placeholder = "e.g. 10th or ALL",
                        suggestions = classSuggestions,
                        testTagName = "timing_target_class_input"
                    )
                    OutlinedTextField(
                        value = targetBatch,
                        onValueChange = { targetBatch = it },
                        label = { Text("Target Batch (Type batch name or ALL)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FreeTextWithQuickChipsField(
                        value = timingDisplay,
                        onValueChange = { timingDisplay = it },
                        label = "Batch Timing * (Type freely)",
                        placeholder = "e.g. 7:00 AM - 8:30 AM",
                        suggestions = timingSuggestions,
                        testTagName = "timing_display_input"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dateText,
                            onValueChange = { dateText = it },
                            label = { Text("Date") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = teacherName,
                            onValueChange = { teacherName = it },
                            label = { Text("Teacher") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Announcement Message") },
                        placeholder = { Text("Today's class will start at 7:00 AM. All students join on time.") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show in Top Live Scrolling Ticker", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = showInTicker, onCheckedChange = { showInTicker = it })
                    }
                    Button(
                        onClick = {
                            if (targetClass.isBlank() || targetClass.equals("ALL", true)) {
                                confirmInstituteBroadcast = true
                            } else {
                                submit()
                            }
                        },
                        enabled = !isBusy && timingDisplay.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("publish_timing_button")
                    ) {
                        Text("Publish Today's Timing", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { SectionHeader(title = "Published Timings (${data.timings.size})") }

        if (data.timings.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.AccessTime,
                    title = "No Timings Published",
                    message = "Publish today's class timing above."
                )
            }
        } else {
            items(data.timings, key = { it.id }) { t ->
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
                            Text("${t.targetClass} (${t.targetBatch}) • ${t.timingDisplay}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${t.dateText} • ${t.teacherName}", style = MaterialTheme.typography.bodySmall, color = DscGold)
                            if (t.message.isNotBlank()) {
                                Text(t.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        IconButton(onClick = { viewModel.deleteTiming(t.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete Timing", tint = DscCrimson)
                        }
                    }
                }
            }
        }
    }

    if (confirmInstituteBroadcast) {
        ConfirmActionDialog(
            title = "Send to Entire Institute?",
            message = "This timing will be shown to ALL classes across DSC — Dheeraj Sir Coaching.",
            confirmLabel = "Publish to All",
            onConfirm = {
                confirmInstituteBroadcast = false
                submit()
            },
            onDismiss = { confirmInstituteBroadcast = false }
        )
    }
}

@Composable
fun NoticeAndTickerPublisherSection(
    data: CoachingDashboardData,
    viewModel: CoachingViewModel,
    isBusy: Boolean
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var noticeType by remember { mutableStateOf("Important Announcement") }
    var priority by remember { mutableStateOf("URGENT") }
    var targetClass by remember { mutableStateOf("ALL") }
    var targetBatch by remember { mutableStateOf("ALL") }
    var expiryDate by remember { mutableStateOf("") }
    var showInTicker by remember { mutableStateOf(true) }

    val types = listOf("General Notice", "Holiday Notice", "Exam Notice", "Class Cancellation", "Timing Change", "Important Announcement", "Homework Notice")
    val priorities = listOf("NORMAL", "IMPORTANT", "URGENT")

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                title = "Notices & Live News Ticker",
                subtitle = "Publish alerts, holiday notices, and scrolling marquee headlines"
            )
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Notice / Headline Title *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notice_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Notice Description / Ticker Details *") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FreeTextWithQuickChipsField(
                        value = noticeType,
                        onValueChange = { noticeType = it },
                        label = "Notice Type",
                        placeholder = "e.g. Holiday Notice",
                        suggestions = types,
                        testTagName = "notice_type_input"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        priorities.forEach { p ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = { Text(p) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = targetClass,
                            onValueChange = { targetClass = it },
                            label = { Text("Class (or ALL)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = targetBatch,
                            onValueChange = { targetBatch = it },
                            label = { Text("Batch (or ALL)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = expiryDate,
                        onValueChange = { expiryDate = it },
                        label = { Text("Expiry Date Optional (YYYY-MM-DD)") },
                        placeholder = { Text("2026-12-31") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Run in Top Scrolling News Ticker", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Switch(checked = showInTicker, onCheckedChange = { showInTicker = it })
                    }
                    Button(
                        onClick = {
                            viewModel.saveNotice(title, description, noticeType, priority, targetClass, targetBatch, showInTicker, expiryDate)
                            title = ""
                            description = ""
                        },
                        enabled = !isBusy && title.trim().length >= 2 && description.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("publish_notice_button")
                    ) {
                        Text("Publish Notice & Alert", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { SectionHeader(title = "All Notices (${data.notices.size})") }
        items(data.notices, key = { it.id }) { n ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        StatusPill(text = if (n.archived) "ARCHIVED" else n.priority, tone = if (n.archived) "NEUTRAL" else n.priority)
                    }
                    Text("${n.noticeType} • ${n.targetClass} (${n.targetBatch}) ${if (n.showInTicker) "• IN TICKER" else ""}", style = MaterialTheme.typography.labelSmall, color = DscGold)
                    Text(n.description, style = MaterialTheme.typography.bodySmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { viewModel.archiveNotice(n.id, !n.archived) }) {
                            Icon(Icons.Filled.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (n.archived) "Restore" else "Archive")
                        }
                        TextButton(onClick = { viewModel.deleteNotice(n.id) }) {
                            Text("Delete", color = DscCrimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ClassManagementSection(
    data: CoachingDashboardData,
    viewModel: CoachingViewModel,
    isBusy: Boolean
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SectionHeader(title = "Class Management", subtitle = "Add standard classes (6–12) or any custom class")
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FreeTextWithQuickChipsField(
                        value = name,
                        onValueChange = { name = it },
                        label = "Class Name *",
                        placeholder = "e.g. Class 10, Class 12 Maths, IIT Foundation",
                        suggestions = listOf("Class 6", "Class 7", "Class 8", "Class 9", "Class 10", "Class 11", "Class 12"),
                        testTagName = "class_name_input"
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            viewModel.saveClass(null, name, description, (data.classes.size + 1).toLong())
                            name = ""
                            description = ""
                        },
                        enabled = !isBusy && name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add Class")
                    }
                }
            }
        }
        if (data.classes.isEmpty()) {
            item { EmptyStateCard(Icons.Filled.Class, "No Classes Yet", "Create classes above to organize batches and students.") }
        } else {
            items(data.classes, key = { it.id }) { cls ->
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cls.name, style = MaterialTheme.typography.titleMedium)
                            if (cls.description.isNotBlank()) {
                                Text(cls.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (viewModel.isOwner()) {
                            IconButton(onClick = { viewModel.deleteClass(cls.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete Class", tint = DscCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BatchManagementSection(
    data: CoachingDashboardData,
    viewModel: CoachingViewModel,
    isBusy: Boolean
) {
    var batchName by remember { mutableStateOf("") }
    var className by remember { mutableStateOf("") }
    var teacherName by remember { mutableStateOf(viewModel.currentActorName()) }
    var daysOfWeek by remember { mutableStateOf("Mon - Sat") }
    var batchTiming by remember { mutableStateOf("") }
    var room by remember { mutableStateOf("") }

    val classSuggestions = remember(data.classes) {
        (data.classes.map { it.name } + listOf("Class 9", "Class 10", "Class 11", "Class 12")).distinct()
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SectionHeader(title = "Batches & Timings", subtitle = "Multiple batches per class with instant student sync")
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FreeTextWithQuickChipsField(
                        value = className,
                        onValueChange = { className = it },
                        label = "Class *",
                        placeholder = "e.g. Class 10",
                        suggestions = classSuggestions,
                        testTagName = "batch_class_input"
                    )
                    OutlinedTextField(
                        value = batchName,
                        onValueChange = { batchName = it },
                        label = { Text("Batch Name *") },
                        placeholder = { Text("Morning Batch / Evening Batch") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = batchTiming,
                        onValueChange = { batchTiming = it },
                        label = { Text("Batch Timing * (Type freely)") },
                        placeholder = { Text("7:00 AM - 8:30 AM") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = teacherName, onValueChange = { teacherName = it }, label = { Text("Teacher") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = daysOfWeek, onValueChange = { daysOfWeek = it }, label = { Text("Days") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Room / Hall (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            viewModel.saveBatch(null, batchName, className, teacherName, daysOfWeek, batchTiming, "", batchTiming, room, "ACTIVE")
                            batchName = ""
                            batchTiming = ""
                        },
                        enabled = !isBusy && batchName.isNotBlank() && className.isNotBlank() && batchTiming.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Create Batch")
                    }
                }
            }
        }
        if (data.batches.isEmpty()) {
            item { EmptyStateCard(Icons.Filled.Schedule, "No Batches Created", "Create morning, afternoon, or evening batches above.") }
        } else {
            items(data.batches, key = { it.id }) { b ->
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
                                Text("${b.className} — ${b.batchName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                StatusPill(text = b.status, tone = b.status)
                            }
                            Text("${b.batchTiming}  •  ${b.daysOfWeek}", style = MaterialTheme.typography.bodySmall, color = DscGold)
                            Text("Teacher: ${b.teacherName}${if (b.room.isNotBlank()) " • Room: ${b.room}" else ""}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (viewModel.isOwner()) {
                            IconButton(onClick = { viewModel.deleteBatch(b.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete Batch", tint = DscCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiveClassManagementSection(
    data: CoachingDashboardData,
    viewModel: CoachingViewModel,
    isBusy: Boolean
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var targetClass by remember { mutableStateOf("ALL") }
    var targetBatch by remember { mutableStateOf("ALL") }
    var scheduledDate by remember { mutableStateOf(PhotoAndFileUtils.todayDisplayDate()) }
    var startTime by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }
    var moderatingLiveClass by remember { mutableStateOf<LiveClassRecord?>(null) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SectionHeader(title = "Live Classes", subtitle = "Schedule, start, complete, share links & moderate comments") }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Live Class Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = targetClass, onValueChange = { targetClass = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = targetBatch, onValueChange = { targetBatch = it }, label = { Text("Batch") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = scheduledDate, onValueChange = { scheduledDate = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Time *") }, placeholder = { Text("7:00 AM") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(
                        value = streamUrl,
                        onValueChange = { streamUrl = it },
                        label = { Text("Meeting / Live Stream URL *") },
                        placeholder = { Text("https://meet.google.com/... or YouTube Live link") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description (Optional)") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            viewModel.saveLiveClass(
                                null, title, description, targetClass, targetBatch,
                                viewModel.currentActorName(), scheduledDate, startTime, "", streamUrl, "SCHEDULED", true
                            )
                            title = ""
                            streamUrl = ""
                            description = ""
                        },
                        enabled = !isBusy && title.trim().length >= 2 && startTime.isNotBlank() && streamUrl.trim().length >= 4,
                        colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Schedule Live Class")
                    }
                }
            }
        }
        items(data.liveClasses, key = { it.id }) { lc ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(lc.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusPill(text = lc.status.replace("_", " "), tone = lc.status)
                    }
                    Text("${lc.targetClass} (${lc.targetBatch}) • ${lc.scheduledDate} at ${lc.startTime}", style = MaterialTheme.typography.bodySmall, color = DscGold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        if (lc.status == "SCHEDULED") {
                            Button(
                                onClick = { viewModel.updateLiveClassStatus(lc.id, "LIVE_NOW", true) },
                                colors = ButtonDefaults.buttonColors(containerColor = DscEmerald, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Go Live")
                            }
                        }
                        if (lc.status == "LIVE_NOW") {
                            Button(
                                onClick = { viewModel.updateLiveClassStatus(lc.id, "COMPLETED", false) },
                                colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("End Class")
                            }
                        }
                        OutlinedButton(
                            onClick = { moderatingLiveClass = lc },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Comment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Comments")
                        }
                        IconButton(onClick = { PhotoAndFileUtils.shareTextFile(context, "live_link.txt", "${lc.title}\nJoin: ${lc.streamUrl}") }) {
                            Icon(Icons.Filled.Share, contentDescription = "Share Link")
                        }
                        IconButton(onClick = { PhotoAndFileUtils.openExternalUrl(context, lc.streamUrl) }) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open Stream")
                        }
                    }
                }
            }
        }
    }

    val modLc = moderatingLiveClass
    if (modLc != null) {
        DisposableEffect(modLc.id) {
            viewModel.observeCommentsForLiveClass(modLc.id)
            onDispose { viewModel.observeCommentsForLiveClass(null) }
        }
        AlertDialog(
            onDismissRequest = { moderatingLiveClass = null },
            title = { Text("Moderate Comments: ${modLc.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Comments Enabled")
                        Switch(
                            checked = modLc.commentsEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.updateLiveClassStatus(modLc.id, modLc.status, enabled)
                                moderatingLiveClass = modLc.copy(commentsEnabled = enabled)
                            }
                        )
                    }
                    if (data.activeComments.isEmpty()) {
                        Text("No comments posted yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        data.activeComments.take(15).forEach { c ->
                            Card(colors = CardDefaults.cardColors(containerColor = if (c.pinned) DscGoldSoft else MaterialTheme.colorScheme.surfaceVariant)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.authorName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        Text(c.message, style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { viewModel.togglePinComment(modLc.id, c.id, !c.pinned) }) {
                                        Icon(Icons.Filled.PushPin, contentDescription = "Pin", tint = if (c.pinned) DscGold else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { viewModel.deleteComment(modLc.id, c.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = DscCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { moderatingLiveClass = null }) { Text("Close") }
            }
        )
    }
}

@Composable
fun NotesManagementSection(
    data: CoachingDashboardData,
    viewModel: CoachingViewModel,
    isBusy: Boolean
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var targetClass by remember { mutableStateOf("") }
    var targetBatch by remember { mutableStateOf("ALL") }
    var chapter by remember { mutableStateOf("") }
    var fileUrl by remember { mutableStateOf("") }
    var fileType by remember { mutableStateOf("PDF") }
    var description by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SectionHeader(title = "Notes & Study Materials", subtitle = "Publish PDFs, handwritten notes links & documents by class/batch") }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Note Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject *") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("Chapter") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = targetClass, onValueChange = { targetClass = it }, label = { Text("Target Class *") }, placeholder = { Text("10th / ALL") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = targetBatch, onValueChange = { targetBatch = it }, label = { Text("Target Batch") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = fileUrl, onValueChange = { fileUrl = it }, label = { Text("PDF / Drive / Document URL *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description (Optional)") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            viewModel.saveNote(title, subject, targetClass, targetBatch, chapter, description, fileUrl, fileType, "")
                            title = ""
                            fileUrl = ""
                            description = ""
                        },
                        enabled = !isBusy && title.trim().length >= 2 && subject.isNotBlank() && targetClass.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Publish Note")
                    }
                }
            }
        }
        items(data.notes, key = { it.id }) { n ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${n.subject} • ${n.targetClass} (${n.targetBatch})", style = MaterialTheme.typography.bodySmall, color = DscGold)
                    }
                    IconButton(onClick = { viewModel.deleteNote(n.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete Note", tint = DscCrimson)
                    }
                }
            }
        }
    }
}

@Composable
fun VideosManagementSection(
    data: CoachingDashboardData,
    viewModel: CoachingViewModel,
    isBusy: Boolean
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var targetClass by remember { mutableStateOf("") }
    var targetBatch by remember { mutableStateOf("ALL") }
    var chapter by remember { mutableStateOf("") }
    var videoUrl by remember { mutableStateOf("") }
    var provider by remember { mutableStateOf("YouTube") }
    var description by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SectionHeader(title = "Video Lessons", subtitle = "Publish YouTube or recorded video links to specific classes") }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Video Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject *") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("Chapter") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = targetClass, onValueChange = { targetClass = it }, label = { Text("Target Class *") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = targetBatch, onValueChange = { targetBatch = it }, label = { Text("Target Batch") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it }, label = { Text("Video URL (YouTube / Drive) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            viewModel.saveVideo(title, description, subject, targetClass, targetBatch, chapter, videoUrl, provider)
                            title = ""
                            videoUrl = ""
                            description = ""
                        },
                        enabled = !isBusy && title.trim().length >= 2 && subject.isNotBlank() && targetClass.isNotBlank() && videoUrl.trim().length >= 4,
                        colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Publish Video Lesson")
                    }
                }
            }
        }
        items(data.videos, key = { it.id }) { v ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(v.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${v.subject} • ${v.targetClass} (${v.targetBatch})", style = MaterialTheme.typography.bodySmall, color = DscGold)
                    }
                    IconButton(onClick = { viewModel.deleteVideo(v.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete Video", tint = DscCrimson)
                    }
                }
            }
        }
    }
}

@Composable
fun StaffNotificationsOverview(data: CoachingDashboardData) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { SectionHeader(title = "Notification History", subtitle = "Delivery logs across classes and batches") }
        if (data.notifications.isEmpty()) {
            item { EmptyStateCard(Icons.Filled.Notifications, "No Notifications Sent", "Notifications are generated automatically when timings, live classes, notes, videos, or notices are published.") }
        } else {
            items(data.notifications, key = { it.id }) { n ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            StatusPill(text = "${n.readByUids.size} read", tone = "ACTIVE")
                        }
                        Text("${n.targetClass} (${n.targetBatch}) • ${n.type}", style = MaterialTheme.typography.labelSmall, color = DscGold)
                        Text(n.message, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun AttendanceManagementSection(
    data: CoachingDashboardData,
    viewModel: CoachingViewModel
) {
    var dateKey by remember { mutableStateOf(PhotoAndFileUtils.todayDateKey()) }
    var filterClass by remember { mutableStateOf("ALL") }

    val classSuggestions = remember(data.students) {
        (listOf("ALL") + data.students.map { it.className }.filter { it.isNotBlank() }.distinct()).distinct()
    }
    val studentsInScope = remember(data.students, filterClass) {
        data.students.filter {
            it.accountStatus == "ACTIVE" &&
                (filterClass.equals("ALL", true) || it.className.equals(filterClass, true))
        }
    }
    val todayStatusByStudent = remember(data.attendance, dateKey) {
        data.attendance.filter { it.dateKey == dateKey }.associate { it.studentId to it.status }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            SectionHeader(title = "Attendance Management", subtitle = "Mark Present / Absent — deterministic ID prevents duplicates")
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = dateKey,
                        onValueChange = { dateKey = it },
                        label = { Text("Attendance Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FreeTextWithQuickChipsField(
                        value = filterClass,
                        onValueChange = { filterClass = it },
                        label = "Filter Class",
                        placeholder = "ALL or Class name",
                        suggestions = classSuggestions,
                        testTagName = "attendance_class_filter"
                    )
                }
            }
        }
        if (studentsInScope.isEmpty()) {
            item { EmptyStateCard(Icons.AutoMirrored.Filled.FactCheck, "No Active Students", "Add active students to mark daily attendance.") }
        } else {
            items(studentsInScope, key = { it.id }) { st ->
                val marked = todayStatusByStudent[st.id]
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(st.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${st.className} • ${st.batchTiming}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { viewModel.markAttendance(st, dateKey, "PRESENT") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (marked == "PRESENT") DscEmerald else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (marked == "PRESENT") Color.White else MaterialTheme.colorScheme.onSurface
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = "Present", modifier = Modifier.size(16.dp))
                                Text("P")
                            }
                            Button(
                                onClick = { viewModel.markAttendance(st, dateKey, "ABSENT") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (marked == "ABSENT") DscCrimson else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (marked == "ABSENT") Color.White else MaterialTheme.colorScheme.onSurface
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Absent", modifier = Modifier.size(16.dp))
                                Text("A")
                            }
                        }
                    }
                }
            }
        }
    }
}
