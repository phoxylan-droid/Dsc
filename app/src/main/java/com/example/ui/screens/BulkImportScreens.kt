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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.model.BulkRowStatus
import com.example.data.model.BulkStudentRow
import com.example.data.security.BulkStudentParser
import com.example.data.util.PhotoAndFileUtils
import com.example.ui.components.FreeTextWithQuickChipsField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.DscAmberSoft
import com.example.ui.theme.DscCrimson
import com.example.ui.theme.DscCrimsonSoft
import com.example.ui.theme.DscEmerald
import com.example.ui.theme.DscEmeraldSoft
import com.example.ui.theme.DscGold
import com.example.ui.theme.DscGoldBright
import com.example.ui.theme.DscGoldSoft
import com.example.ui.theme.DscObsidian
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.BulkImportUiState
import com.example.viewmodel.CoachingDashboardData
import com.example.viewmodel.CoachingViewModel

private enum class BulkImportStep { INPUT, PREVIEW, RESULTS }

@Composable
fun BulkStudentImportFlow(
    bulkState: BulkImportUiState,
    data: CoachingDashboardData,
    viewModel: CoachingViewModel
) {
    val context = LocalContext.current
    var step by remember {
        mutableStateOf(
            when {
                bulkState.lastResult != null -> BulkImportStep.RESULTS
                bulkState.previewRows.isNotEmpty() -> BulkImportStep.PREVIEW
                else -> BulkImportStep.INPUT
            }
        )
    }
    var editingRow by remember { mutableStateOf<BulkStudentRow?>(null) }
    var exportFeedback by remember { mutableStateOf<String?>(null) }

    val classSuggestions = remember(data.classes) {
        (data.classes.map { it.name } + listOf("Class 6", "Class 7", "Class 8", "Class 9", "Class 10", "Class 11", "Class 12")).distinct()
    }
    val timingSuggestions = remember(data.batches) {
        (data.batches.map { it.batchTiming }.filter { it.isNotBlank() } +
            listOf("7:00 AM - 8:30 AM", "8:30 AM - 10:00 AM", "4:00 PM - 5:30 PM", "5:30 PM - 7:00 PM")).distinct()
    }

    // Open TXT / CSV file via zero-permission SAF
    val openFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = PhotoAndFileUtils.readTextFromUri(context, uri)
            if (!content.isNullOrBlank()) {
                viewModel.updateBulkDraft(rawInput = content)
            }
        }
    }

    // Direct Download TXT to Sir's phone storage via SAF CreateDocument
    val saveTxtLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val creds = bulkState.lastResult?.succeeded.orEmpty()
        if (uri != null && creds.isNotEmpty()) {
            val txt = BulkStudentParser.formatCredentialsTxt(creds)
            val ok = PhotoAndFileUtils.writeTextToUri(context, uri, txt)
            exportFeedback = if (ok) "Saved TXT credentials file to your device!" else "Could not write file."
        }
    }

    // Direct Download CSV to Sir's phone storage via SAF CreateDocument
    val saveCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val creds = bulkState.lastResult?.succeeded.orEmpty()
        if (uri != null && creds.isNotEmpty()) {
            val csv = BulkStudentParser.formatCredentialsCsv(creds)
            val ok = PhotoAndFileUtils.writeTextToUri(context, uri, csv)
            exportFeedback = if (ok) "Saved CSV credentials file to your device!" else "Could not write file."
        }
    }

    when (step) {
        BulkImportStep.INPUT -> {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("bulk_import_input_screen")
            ) {
                item {
                    SectionHeader(
                        title = "Bulk Student Import",
                        subtitle = "Paste student list or upload TXT/CSV — auto-generates unique usernames & secure passwords"
                    )
                }

                // File upload + Sample Template actions
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { openFileLauncher.launch(arrayOf("text/plain", "text/csv", "text/*", "application/vnd.ms-excel")) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("bulk_upload_file_button")
                        ) {
                            Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Upload TXT / CSV")
                        }
                        OutlinedButton(
                            onClick = { viewModel.loadBulkSampleTemplate() },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("bulk_sample_template_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Load Sample")
                        }
                    }
                }

                // Default Class & Batch Timing (FREE-TEXT + Quick Chips — never locked!)
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "Default Class & Batch Timing (Type Freely)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Used automatically for any pasted line where Class or Timing is omitted.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FreeTextWithQuickChipsField(
                                value = bulkState.defaultClass,
                                onValueChange = { viewModel.updateBulkDraft(defaultClass = it) },
                                label = "Default Class (Type or pick)",
                                placeholder = "e.g. 10th, 12th Maths, Foundation",
                                suggestions = classSuggestions,
                                testTagName = "bulk_default_class_input"
                            )

                            FreeTextWithQuickChipsField(
                                value = bulkState.defaultBatchTiming,
                                onValueChange = { viewModel.updateBulkDraft(defaultBatchTiming = it) },
                                label = "Default Batch Timing (Type freely)",
                                placeholder = "e.g. 7:00 AM - 8:30 AM",
                                suggestions = timingSuggestions,
                                testTagName = "bulk_default_timing_input"
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = bulkState.defaultBatch,
                                    onValueChange = { viewModel.updateBulkDraft(defaultBatch = it) },
                                    label = { Text("Default Batch Name") },
                                    placeholder = { Text("Morning Batch") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = bulkState.defaultSchoolName,
                                    onValueChange = { viewModel.updateBulkDraft(defaultSchoolName = it) },
                                    label = { Text("School (Optional)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Large Multi-line Paste Box
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Paste Student Data (Line by Line)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Formats supported (Comma, Tab, Pipe, or Semicolon):\n" +
                                    "• Student Name, Father Name, Class, Batch, Timing\n" +
                                    "• Student Name, Father Name, Timing (uses Default Class above)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = bulkState.rawInput,
                                onValueChange = { viewModel.updateBulkDraft(rawInput = it) },
                                label = { Text("Paste lines here") },
                                placeholder = {
                                    Text(
                                        "Rahul Sharma, Suresh Sharma, 10th, Morning Batch, 7:00 AM - 8:30 AM\n" +
                                            "Aman Verma, Rajesh Verma, 10th, Morning Batch, 7:00 AM - 8:30 AM"
                                    )
                                },
                                minLines = 6,
                                maxLines = 14,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bulk_paste_textbox")
                            )

                            Button(
                                onClick = {
                                    if (viewModel.parseBulkInput()) {
                                        step = BulkImportStep.PREVIEW
                                    }
                                },
                                enabled = bulkState.rawInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("bulk_parse_preview_button")
                            ) {
                                Icon(Icons.Filled.Preview, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Detect & Preview Student Accounts", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        BulkImportStep.PREVIEW -> {
            val totalRows = bulkState.previewRows.size
            val validCount = bulkState.previewRows.count { it.status == BulkRowStatus.VALID }
            val needsFixCount = bulkState.previewRows.count { it.status == BulkRowStatus.NEEDS_CORRECTION }
            val dupCount = bulkState.previewRows.count { it.status == BulkRowStatus.DUPLICATE }
            val readyCount = if (bulkState.skipDuplicates) validCount else (validCount + dupCount)

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("bulk_import_preview_screen")
            ) {
                item {
                    SectionHeader(
                        title = "Preview Before Import",
                        subtitle = "Review auto-generated usernames & temporary passwords, edit or remove any row",
                        actionLabel = "Edit Input",
                        onActionClick = { step = BulkImportStep.INPUT }
                    )
                }

                // Clear Summary Bar
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = DscObsidian)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                SummaryBadge("Total", "$totalRows", Color.White)
                                SummaryBadge("Valid", "$validCount", DscGoldBright)
                                SummaryBadge("Needs Fix", "$needsFixCount", Color(0xFFFF8A80))
                                SummaryBadge("Duplicates", "$dupCount", Color(0xFFFFD54F))
                                SummaryBadge("Ready", "$readyCount", Color(0xFF69F0AE))
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = bulkState.skipDuplicates,
                                    onCheckedChange = { viewModel.updateBulkDraft(skipDuplicates = it) }
                                )
                                Text(
                                    "Skip duplicate records automatically",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                items(bulkState.previewRows, key = { "${it.rowIndex}_${it.username}" }) { row ->
                    val borderColor = when (row.status) {
                        BulkRowStatus.VALID -> MaterialTheme.colorScheme.outlineVariant
                        BulkRowStatus.DUPLICATE -> DscGold
                        BulkRowStatus.NEEDS_CORRECTION -> DscCrimson
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.2.dp, borderColor)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${row.rowIndex}  ${row.fullName.ifBlank { "(Missing Name)" }}",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    text = when (row.status) {
                                        BulkRowStatus.VALID -> "READY"
                                        BulkRowStatus.DUPLICATE -> "DUPLICATE"
                                        BulkRowStatus.NEEDS_CORRECTION -> "FIX NEEDED"
                                    },
                                    tone = when (row.status) {
                                        BulkRowStatus.VALID -> "VALID"
                                        BulkRowStatus.DUPLICATE -> "DUPLICATE"
                                        BulkRowStatus.NEEDS_CORRECTION -> "ERROR"
                                    }
                                )
                            }
                            Text(
                                "Father: ${row.fatherName.ifBlank { "Missing" }}  •  Class: ${row.className.ifBlank { "Missing" }}  •  Batch: ${row.batchName} (${row.batchTiming.ifBlank { "Missing" }})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(color = DscGoldSoft, shape = MaterialTheme.shapes.small) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "User: ${row.username.ifBlank { "-" }}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                        color = DscObsidian
                                    )
                                    Text(
                                        "Pass: ${row.temporaryPassword.ifBlank { "-" }}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                        color = DscObsidian
                                    )
                                }
                            }
                            if (row.issueReason.isNotBlank()) {
                                Text(
                                    text = row.issueReason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (row.status == BulkRowStatus.NEEDS_CORRECTION) DscCrimson else DscGold
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { editingRow = row }) {
                                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit Row")
                                }
                                TextButton(onClick = { viewModel.removeBulkPreviewRow(row.rowIndex) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = null, tint = DscCrimson, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Remove", color = DscCrimson)
                                }
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            viewModel.executeBulkImport {
                                step = BulkImportStep.RESULTS
                            }
                        },
                        enabled = !bulkState.isImporting && readyCount > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("bulk_create_all_button")
                    ) {
                        if (bulkState.isImporting) {
                            CircularProgressIndicator(Modifier.size(22.dp), color = DscGoldBright, strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Creating Student Accounts...")
                        } else {
                            Icon(Icons.Filled.GroupAdd, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Create All $readyCount Student Accounts", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        BulkImportStep.RESULTS -> {
            val result = bulkState.lastResult
            val succeeded = result?.succeeded.orEmpty()
            val failed = result?.failed.orEmpty()
            val txtContent = remember(succeeded) { BulkStudentParser.formatCredentialsTxt(succeeded) }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("bulk_import_results_screen")
            ) {
                item {
                    SectionHeader(
                        title = "Bulk Import Complete",
                        subtitle = "Download & save the generated credentials TXT/CSV to your phone now",
                        actionLabel = "New Import",
                        onActionClick = {
                            viewModel.updateBulkDraft(rawInput = "")
                            step = BulkImportStep.INPUT
                        }
                    )
                }

                item {
                    Card(colors = CardDefaults.cardColors(containerColor = DscObsidian)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                SummaryBadge("Created", "${succeeded.size}", Color(0xFF69F0AE))
                                SummaryBadge("Failed", "${failed.size}", Color(0xFFFF8A80))
                                SummaryBadge("Skipped Dups", "${result?.skippedDuplicates ?: 0}", DscGoldBright)
                            }
                            Surface(color = Color.White.copy(alpha = 0.08f), shape = MaterialTheme.shapes.small) {
                                Text(
                                    "Security Reminder: Passwords are NOT stored in plain text in Firestore. Download or share this TXT/CSV file now so you can give students their login details.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }

                if (!exportFeedback.isNullOrBlank()) {
                    item {
                        Surface(color = DscEmeraldSoft, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                            Text(exportFeedback.orEmpty(), color = DscEmerald, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Direct Download TXT, Download CSV, Share, Copy Buttons
                if (succeeded.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    saveTxtLauncher.launch("DSC_Student_Credentials_${PhotoAndFileUtils.todayDateKey()}.txt")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DscGold, contentColor = DscObsidian),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("download_credentials_txt_button")
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Save Credentials .TXT to Mobile", fontWeight = FontWeight.Bold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        saveCsvLauncher.launch("DSC_Student_Credentials_${PhotoAndFileUtils.todayDateKey()}.csv")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("download_credentials_csv_button")
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save .CSV")
                                }
                                OutlinedButton(
                                    onClick = {
                                        PhotoAndFileUtils.shareTextFile(
                                            context,
                                            "DSC_Student_Credentials_${PhotoAndFileUtils.todayDateKey()}.txt",
                                            txtContent
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share TXT")
                                }
                                OutlinedButton(
                                    onClick = {
                                        PhotoAndFileUtils.copyToClipboard(context, "DSC Credentials", txtContent)
                                        exportFeedback = "Copied all ${succeeded.size} credentials to clipboard!"
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy All")
                                }
                            }
                        }
                    }
                }

                // Failed Rows + Retry Button
                if (failed.isNotEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DscCrimsonSoft),
                            border = BorderStroke(1.dp, DscCrimson)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = DscCrimson)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Failed Rows (${failed.size})", style = MaterialTheme.typography.titleMedium, color = DscCrimson)
                                }
                                failed.forEach { f ->
                                    Text("Row #${f.row.rowIndex} (${f.row.fullName}): ${f.reason}", style = MaterialTheme.typography.bodySmall, color = DscCrimson)
                                }
                                Button(
                                    onClick = { viewModel.retryFailedBulkRows() },
                                    enabled = !bulkState.isImporting,
                                    colors = ButtonDefaults.buttonColors(containerColor = DscCrimson, contentColor = Color.White)
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Retry Failed Rows")
                                }
                            }
                        }
                    }
                }

                // Generated Credentials List
                items(succeeded, key = { it.studentId }) { cred ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(cred.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Created", tint = DscEmerald, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                "Father: ${cred.fatherName} • ${cred.className} • ${cred.batchTiming}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Username: ${cred.username}    |    Temp Pass: ${cred.temporaryPassword}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                color = DscObsidian
                            )
                        }
                    }
                }
            }
        }
    }

    // Inline Row Edit Dialog
    val rowToEdit = editingRow
    if (rowToEdit != null) {
        var name by remember(rowToEdit) { mutableStateOf(rowToEdit.fullName) }
        var father by remember(rowToEdit) { mutableStateOf(rowToEdit.fatherName) }
        var cls by remember(rowToEdit) { mutableStateOf(rowToEdit.className) }
        var batch by remember(rowToEdit) { mutableStateOf(rowToEdit.batchName) }
        var timing by remember(rowToEdit) { mutableStateOf(rowToEdit.batchTiming) }
        var uname by remember(rowToEdit) { mutableStateOf(rowToEdit.username) }

        AlertDialog(
            onDismissRequest = { editingRow = null },
            title = { Text("Edit Row #${rowToEdit.rowIndex}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Student Name") }, singleLine = true)
                    OutlinedTextField(value = father, onValueChange = { father = it }, label = { Text("Father's Name") }, singleLine = true)
                    OutlinedTextField(value = cls, onValueChange = { cls = it }, label = { Text("Class") }, singleLine = true)
                    OutlinedTextField(value = batch, onValueChange = { batch = it }, label = { Text("Batch Name") }, singleLine = true)
                    OutlinedTextField(value = timing, onValueChange = { timing = it }, label = { Text("Batch Timing") }, singleLine = true)
                    OutlinedTextField(value = uname, onValueChange = { uname = it }, label = { Text("Username") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateBulkPreviewRow(
                            rowToEdit.rowIndex,
                            rowToEdit.copy(
                                fullName = name,
                                fatherName = father,
                                className = cls,
                                batchName = batch,
                                batchTiming = timing,
                                username = uname
                            )
                        )
                        editingRow = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright)
                ) {
                    Text("Save Row")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingRow = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SummaryBadge(label: String, count: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
            color = color
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
    }
}
