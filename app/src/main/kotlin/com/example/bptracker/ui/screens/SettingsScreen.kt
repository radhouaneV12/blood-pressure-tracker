package com.example.bptracker.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.bptracker.domain.model.BloodPressureRecord
import com.example.bptracker.domain.model.BpGuideline
import com.example.bptracker.domain.model.EntryInputStyle
import com.example.bptracker.domain.model.UserSettings
import com.example.bptracker.domain.model.WeightUnit
import com.example.bptracker.domain.usecase.AnalyticsRangeOption
import com.example.bptracker.domain.usecase.BpExportManager
import com.example.bptracker.reminders.BpReminderReceiver
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    allRecords: List<BloodPressureRecord>,
    selectedRange: AnalyticsRangeOption,
    onGuidelineChange: (BpGuideline) -> Unit,
    onWeightUnitChange: (WeightUnit) -> Unit,
    onInputStyleChange: (EntryInputStyle) -> Unit,
    onMorningReminderChange: (Boolean, Int, Int) -> Unit,
    onEveningReminderChange: (Boolean, Int, Int) -> Unit,
    onImportRecords: (List<BloodPressureRecord>) -> Unit,
    onLoadSampleData: () -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showMorningTimePicker by remember { mutableStateOf(false) }
    var showEveningTimePicker by remember { mutableStateOf(false) }
    var showClearConfirmation by remember { mutableStateOf(false) }
    var showDisclaimerDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) {
                    val parsed = BpExportManager.parseCsvContent(text)
                    if (parsed.isNotEmpty()) {
                        onImportRecords(parsed)
                    }
                }
            }
        }
    }

    fun ensureNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Medical Classification Standard (AHA/ACC, ESC/ESH, WHO/ISH)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Medical Classification Standard",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Select the hypertension guideline used for range badges, chart threshold lines, and PDF reports.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    BpGuideline.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.guideline == option,
                                onClick = { onGuidelineChange(option) }
                            )
                            Column(modifier = Modifier.padding(start = 6.dp)) {
                                Text(
                                    text = option.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = option.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Weight Unit (kg default vs lbs) & Entry Input Mode (Wheel + Keypad)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Units & Number Input Preferences",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Body Weight Unit",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 6.dp)
                    ) {
                        WeightUnit.entries.forEach { unit ->
                            FilterChip(
                                selected = settings.weightUnit == unit,
                                onClick = { onWeightUnitChange(unit) },
                                label = {
                                    Text(
                                        text = unit.displayName,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Blood Pressure & Pulse Entry Mode",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 6.dp)
                    ) {
                        EntryInputStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.inputStyle == style,
                                onClick = { onInputStyleChange(style) },
                                label = {
                                    Text(
                                        text = style.displayName,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // 3. Daily Measurement Reminders (Morning & Evening + Test Notification)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Daily Measurement Reminders",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Consistent morning and evening measurements improve hypertension tracking accuracy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Morning Reminder Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Morning Reminder",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        AssistChip(
                            onClick = { showMorningTimePicker = true },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.AccessTime,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%02d:%02d",
                                        settings.morningReminderHour,
                                        settings.morningReminderMinute
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = settings.morningReminderEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) ensureNotificationPermissionIfNeeded()
                                onMorningReminderChange(
                                    enabled,
                                    settings.morningReminderHour,
                                    settings.morningReminderMinute
                                )
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Evening Reminder Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Evening Reminder",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        AssistChip(
                            onClick = { showEveningTimePicker = true },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.AccessTime,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%02d:%02d",
                                        settings.eveningReminderHour,
                                        settings.eveningReminderMinute
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = settings.eveningReminderEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) ensureNotificationPermissionIfNeeded()
                                onEveningReminderChange(
                                    enabled,
                                    settings.eveningReminderHour,
                                    settings.eveningReminderMinute
                                )
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {
                            ensureNotificationPermissionIfNeeded()
                            BpReminderReceiver.showReminderNotification(context, "Test")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Test Notification Now", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        // 4. Doctor PDF Report & CSV Export / Import
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Doctor Report (PDF) & CSV Data Backup",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Share a formatted clinical summary PDF with your physician or export/import raw CSV spreadsheets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            val pdfFile = BpExportManager.exportDoctorReportPdf(
                                context = context,
                                records = allRecords,
                                rangeOption = selectedRange,
                                guideline = settings.guideline,
                                weightUnit = settings.weightUnit
                            )
                            BpExportManager.shareExportedFile(
                                context = context,
                                file = pdfFile,
                                mimeType = "application/pdf",
                                chooserTitle = "Share Doctor Blood Pressure Report (PDF)"
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Export Doctor PDF (${selectedRange.label})",
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val csvFile = BpExportManager.exportToCsvFile(
                                    context = context,
                                    records = allRecords,
                                    guideline = settings.guideline
                                )
                                BpExportManager.shareExportedFile(
                                    context = context,
                                    file = csvFile,
                                    mimeType = "text/csv",
                                    chooserTitle = "Export Blood Pressure CSV"
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export CSV", maxLines = 1, softWrap = false)
                        }

                        OutlinedButton(
                            onClick = { csvImportLauncher.launch("text/*") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import CSV", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // 5. Sample Data & Database Reset
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Data Management & Demo Dataset",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Load 60 days of realistic morning & evening sample readings to explore Day, Week, and Month charts, or clear all records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FilledTonalButton(
                        onClick = onLoadSampleData,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Dataset, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Load 60-Day Sample Dataset", maxLines = 1, softWrap = false)
                    }

                    OutlinedButton(
                        onClick = { showClearConfirmation = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear All Logged Readings", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        // 6. Medical Disclaimer & Privacy Policy (Required for Google Play Health Apps)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Medical Disclaimer & Privacy Policy",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• Not a Measuring Device: This app logs readings manually from an external blood pressure monitor cuff and does not measure blood pressure by itself.\n" +
                            "• Informational Only: AHA/ACC, ESC/ESH, and WHO/ISH classifications are provided for educational reference and do not replace professional medical advice, diagnosis, or treatment.\n" +
                            "• 100% On-Device Privacy: All logged readings, pulse, and weight records are stored locally in your phone's SQLite database and are never uploaded to external servers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { showDisclaimerDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Medical Notice", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://github.com/radhouaneV12/blood-pressure-tracker/blob/main/PRIVACY_POLICY.md")
                                )
                                runCatching { context.startActivity(intent) }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Privacy Policy", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }

    if (showDisclaimerDialog) {
        MedicalDisclaimerDialog(
            onAccept = { showDisclaimerDialog = false }
        )
    }

    if (showMorningTimePicker) {
        val tpState = rememberTimePickerState(
            initialHour = settings.morningReminderHour,
            initialMinute = settings.morningReminderMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showMorningTimePicker = false },
            title = { Text("Set Morning Reminder Time") },
            text = { TimePicker(state = tpState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        ensureNotificationPermissionIfNeeded()
                        onMorningReminderChange(true, tpState.hour, tpState.minute)
                        showMorningTimePicker = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMorningTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showEveningTimePicker) {
        val tpState = rememberTimePickerState(
            initialHour = settings.eveningReminderHour,
            initialMinute = settings.eveningReminderMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showEveningTimePicker = false },
            title = { Text("Set Evening Reminder Time") },
            text = { TimePicker(state = tpState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        ensureNotificationPermissionIfNeeded()
                        onEveningReminderChange(true, tpState.hour, tpState.minute)
                        showEveningTimePicker = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEveningTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("Clear All Blood Pressure Readings?") },
            text = {
                Text("This will permanently remove all ${allRecords.size} readings from the local database. Consider exporting a CSV backup first.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllData()
                        showClearConfirmation = false
                    }
                ) {
                    Text("Clear All", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun MedicalDisclaimerDialog(
    onAccept: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onAccept,
        title = {
            Text(
                text = "Medical Disclaimer & Privacy Notice",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "1. Personal Logging Tool Only: Blood Pressure Tracker does not measure blood pressure by itself. Always use a clinically validated external blood pressure monitor cuff to take measurements.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "2. Not Medical Advice: Blood pressure classifications (AHA/ACC, ESC/ESH, WHO/ISH), Pulse Pressure, and Mean Arterial Pressure (MAP) are displayed for educational and informational tracking only. They do not constitute a medical diagnosis or treatment plan.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "3. Consult Your Physician: Always consult a qualified healthcare professional before starting, stopping, or changing any medication or hypertension treatment. Seek immediate emergency care if you experience symptoms of a hypertensive crisis.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "4. 100% Local Data Privacy: All health records you log remain privately stored on your device. No personal or medical data is transmitted to external servers.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Button(onClick = onAccept) {
                Text("I Understand & Agree", maxLines = 1, softWrap = false)
            }
        }
    )
}
