package com.example.bptracker.ui.main

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.example.bptracker.domain.model.BloodPressureRecord
import com.example.bptracker.domain.model.BpGuideline
import com.example.bptracker.domain.model.WeightUnit
import com.example.bptracker.domain.usecase.AnalyticsRangeOption
import com.example.bptracker.domain.usecase.BpAnalyticsEngine
import com.example.bptracker.domain.usecase.BpExportManager
import com.example.bptracker.ui.screens.AddEditReadingDialog
import com.example.bptracker.ui.screens.AnalyticsScreen
import com.example.bptracker.ui.screens.DashboardScreen
import com.example.bptracker.ui.screens.HistoryScreen
import com.example.bptracker.ui.screens.SettingsScreen
import com.example.bptracker.ui.theme.BPTrackerTheme

enum class BpAppTab(val label: String, val subtitle: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", "Hypertension Overview & 7-Day Trends", Icons.Default.Dashboard),
    HISTORY("History", "Chronological Log & Context Filters", Icons.Default.History),
    ANALYTICS("Charts", "Day, Week & Month Analytics", Icons.Default.Insights),
    SETTINGS("Settings", "Guidelines, Units, Reminders & Export", Icons.Default.Settings)
}

@Composable
fun MainScreen(
    onItemClick: (NavKey) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bpViewModel: BpViewModel = viewModel(factory = BpViewModel.Factory(context))
    val uiState by bpViewModel.uiState.collectAsStateWithLifecycle()

    BpTrackerAppContent(
        uiState = uiState,
        onSaveRecord = bpViewModel::saveRecord,
        onDeleteRecord = bpViewModel::deleteRecord,
        onUndoDelete = bpViewModel::undoDelete,
        onSelectAnalyticsRange = bpViewModel::selectAnalyticsRange,
        onSearchQueryChange = bpViewModel::updateSearchQuery,
        onCategoryFilterChange = bpViewModel::updateCategoryFilter,
        onTimeOfDayFilterChange = bpViewModel::updateTimeOfDayFilter,
        onToggleMedicationOnly = bpViewModel::toggleMedicationOnlyFilter,
        onClearFilters = bpViewModel::clearHistoryFilters,
        onUpdateGuideline = bpViewModel::updateGuideline,
        onUpdateWeightUnit = bpViewModel::updateWeightUnit,
        onUpdateInputStyle = bpViewModel::updateInputStyle,
        onUpdateMorningReminder = bpViewModel::updateMorningReminder,
        onUpdateEveningReminder = bpViewModel::updateEveningReminder,
        onImportCsvRecords = bpViewModel::importCsvRecords,
        onLoadSampleData = { bpViewModel.loadSampleData(60) },
        onClearAllData = bpViewModel::clearAllData,
        onAcceptMedicalDisclaimer = bpViewModel::acceptMedicalDisclaimer,
        onConsumeStatusMessage = bpViewModel::consumeStatusMessage,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BpTrackerAppContent(
    uiState: BpUiState,
    onSaveRecord: (BloodPressureRecord) -> Unit,
    onDeleteRecord: (BloodPressureRecord) -> Unit,
    onUndoDelete: () -> Unit,
    onSelectAnalyticsRange: (AnalyticsRangeOption) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCategoryFilterChange: (com.example.bptracker.domain.model.BpCategory?) -> Unit,
    onTimeOfDayFilterChange: (com.example.bptracker.domain.model.TimeOfDayFilter) -> Unit,
    onToggleMedicationOnly: () -> Unit,
    onClearFilters: () -> Unit,
    onUpdateGuideline: (BpGuideline) -> Unit,
    onUpdateWeightUnit: (WeightUnit) -> Unit,
    onUpdateInputStyle: (com.example.bptracker.domain.model.EntryInputStyle) -> Unit,
    onUpdateMorningReminder: (Boolean, Int, Int) -> Unit,
    onUpdateEveningReminder: (Boolean, Int, Int) -> Unit,
    onImportCsvRecords: (List<BloodPressureRecord>) -> Unit,
    onLoadSampleData: () -> Unit,
    onClearAllData: () -> Unit,
    onAcceptMedicalDisclaimer: () -> Unit = {},
    onConsumeStatusMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(BpAppTab.DASHBOARD) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<BloodPressureRecord?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        val isDelete = msg.contains("deleted", ignoreCase = true)
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = if (isDelete) "Undo" else null,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && isDelete) {
            onUndoDelete()
        }
        onConsumeStatusMessage()
    }

    fun exportAndSharePdf(range: AnalyticsRangeOption) {
        val pdfFile = BpExportManager.exportDoctorReportPdf(
            context = context,
            records = uiState.allRecords,
            rangeOption = range,
            guideline = uiState.settings.guideline,
            weightUnit = uiState.settings.weightUnit
        )
        BpExportManager.shareExportedFile(
            context = context,
            file = pdfFile,
            mimeType = "application/pdf",
            chooserTitle = "Share Doctor Blood Pressure Report (PDF)"
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Blood Pressure Tracker",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = currentTab.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            if (currentTab != BpAppTab.SETTINGS) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingRecord = null
                        showAddEditDialog = true
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = "Log Blood Pressure") },
                    text = { Text("Log BP", fontWeight = FontWeight.Bold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        },
        bottomBar = {
            NavigationBar {
                BpAppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (currentTab == tab) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        when (currentTab) {
            BpAppTab.DASHBOARD -> {
                DashboardScreen(
                    records = uiState.allRecords,
                    sevenDaySummary = uiState.dashboard7DaySummary,
                    guideline = uiState.settings.guideline,
                    weightUnit = uiState.settings.weightUnit,
                    onAddReadingClick = {
                        editingRecord = null
                        showAddEditDialog = true
                    },
                    onEditReadingClick = { record ->
                        editingRecord = record
                        showAddEditDialog = true
                    },
                    onDeleteReadingClick = onDeleteRecord,
                    onCycleGuideline = {
                        val all = BpGuideline.entries
                        val next = all[(all.indexOf(uiState.settings.guideline) + 1) % all.size]
                        onUpdateGuideline(next)
                    },
                    onToggleWeightUnit = {
                        val next = if (uiState.settings.weightUnit == WeightUnit.KG) {
                            WeightUnit.LBS
                        } else {
                            WeightUnit.KG
                        }
                        onUpdateWeightUnit(next)
                    },
                    onExportPdfClick = { exportAndSharePdf(uiState.selectedRange) },
                    onOpenHistoryClick = { currentTab = BpAppTab.HISTORY },
                    onOpenAnalyticsClick = { currentTab = BpAppTab.ANALYTICS },
                    modifier = Modifier.padding(innerPadding)
                )
            }

            BpAppTab.HISTORY -> {
                HistoryScreen(
                    records = uiState.filteredHistoryRecords,
                    totalUnfilteredCount = uiState.allRecords.size,
                    filterState = uiState.historyFilter,
                    guideline = uiState.settings.guideline,
                    weightUnit = uiState.settings.weightUnit,
                    onSearchQueryChange = onSearchQueryChange,
                    onCategoryFilterChange = onCategoryFilterChange,
                    onTimeOfDayFilterChange = onTimeOfDayFilterChange,
                    onToggleMedicationOnly = onToggleMedicationOnly,
                    onClearFilters = onClearFilters,
                    onEditRecord = { record ->
                        editingRecord = record
                        showAddEditDialog = true
                    },
                    onDeleteRecord = onDeleteRecord,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            BpAppTab.ANALYTICS -> {
                AnalyticsScreen(
                    selectedRange = uiState.selectedRange,
                    summary = uiState.analyticsSummary,
                    guideline = uiState.settings.guideline,
                    weightUnit = uiState.settings.weightUnit,
                    onSelectRange = onSelectAnalyticsRange,
                    onExportPeriodPdf = { exportAndSharePdf(uiState.selectedRange) },
                    modifier = Modifier.padding(innerPadding)
                )
            }

            BpAppTab.SETTINGS -> {
                SettingsScreen(
                    settings = uiState.settings,
                    allRecords = uiState.allRecords,
                    selectedRange = uiState.selectedRange,
                    onGuidelineChange = onUpdateGuideline,
                    onWeightUnitChange = onUpdateWeightUnit,
                    onInputStyleChange = onUpdateInputStyle,
                    onMorningReminderChange = onUpdateMorningReminder,
                    onEveningReminderChange = onUpdateEveningReminder,
                    onImportRecords = onImportCsvRecords,
                    onLoadSampleData = onLoadSampleData,
                    onClearAllData = onClearAllData,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }

    if (showAddEditDialog) {
        AddEditReadingDialog(
            initialRecord = editingRecord,
            lastKnownRecord = uiState.allRecords.firstOrNull(),
            guideline = uiState.settings.guideline,
            weightUnit = uiState.settings.weightUnit,
            inputStyle = uiState.settings.inputStyle,
            onInputStyleChange = onUpdateInputStyle,
            onWeightUnitChange = onUpdateWeightUnit,
            onDismiss = {
                showAddEditDialog = false
                editingRecord = null
            },
            onSave = { saved ->
                onSaveRecord(saved)
                showAddEditDialog = false
                editingRecord = null
            }
        )
    }

    if (!uiState.settings.medicalDisclaimerAccepted) {
        com.example.bptracker.ui.screens.MedicalDisclaimerDialog(
            onAccept = onAcceptMedicalDisclaimer
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MainScreenPreview() {
    val sampleRecords = listOf(
        BloodPressureRecord(
            id = 1L,
            timestampMillis = System.currentTimeMillis() - 3_600_000L,
            systolic = 126,
            diastolic = 81,
            pulse = 71,
            weightKg = 80.5f,
            medicationTaken = true,
            notes = "Morning check after 5 min rest"
        ),
        BloodPressureRecord(
            id = 2L,
            timestampMillis = System.currentTimeMillis() - 86_400_000L,
            systolic = 134,
            diastolic = 86,
            pulse = 75,
            weightKg = 80.8f,
            medicationTaken = true,
            notes = "After work"
        )
    )
    val summary = BpAnalyticsEngine.analyze(
        allRecords = sampleRecords,
        rangeOption = AnalyticsRangeOption.DAYS_7,
        guideline = BpGuideline.AHA_ACC
    )
    BPTrackerTheme {
        BpTrackerAppContent(
            uiState = BpUiState(
                allRecords = sampleRecords,
                filteredHistoryRecords = sampleRecords,
                dashboard7DaySummary = summary,
                analyticsSummary = summary
            ),
            onSaveRecord = {},
            onDeleteRecord = {},
            onUndoDelete = {},
            onSelectAnalyticsRange = {},
            onSearchQueryChange = {},
            onCategoryFilterChange = {},
            onTimeOfDayFilterChange = {},
            onToggleMedicationOnly = {},
            onClearFilters = {},
            onUpdateGuideline = {},
            onUpdateWeightUnit = {},
            onUpdateInputStyle = {},
            onUpdateMorningReminder = { _, _, _ -> },
            onUpdateEveningReminder = { _, _, _ -> },
            onImportCsvRecords = {},
            onLoadSampleData = {},
            onClearAllData = {},
            onConsumeStatusMessage = {}
        )
    }
}
