package com.example.bptracker.ui.main

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bptracker.data.repository.BpRepository
import com.example.bptracker.domain.model.BloodPressureRecord
import com.example.bptracker.domain.model.BpCategory
import com.example.bptracker.domain.model.BpGuideline
import com.example.bptracker.domain.model.EntryInputStyle
import com.example.bptracker.domain.model.TimeOfDayFilter
import com.example.bptracker.domain.model.UserSettings
import com.example.bptracker.domain.model.WeightUnit
import com.example.bptracker.domain.usecase.AnalyticsRangeOption
import com.example.bptracker.domain.usecase.BpAnalyticsEngine
import com.example.bptracker.domain.usecase.BpClassifier
import com.example.bptracker.domain.usecase.PeriodAnalyticsSummary
import com.example.bptracker.reminders.BpReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryFilterState(
    val searchQuery: String = "",
    val selectedCategory: BpCategory? = null,
    val timeOfDayFilter: TimeOfDayFilter = TimeOfDayFilter.ALL,
    val medicationOnly: Boolean = false
)

data class BpUiState(
    val allRecords: List<BloodPressureRecord> = emptyList(),
    val filteredHistoryRecords: List<BloodPressureRecord> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val selectedRange: AnalyticsRangeOption = AnalyticsRangeOption.DAYS_14,
    val dashboard7DaySummary: PeriodAnalyticsSummary? = null,
    val analyticsSummary: PeriodAnalyticsSummary? = null,
    val historyFilter: HistoryFilterState = HistoryFilterState(),
    val statusMessage: String? = null
)

class BpViewModel(
    private val appContext: Context,
    private val repository: BpRepository
) : ViewModel() {

    private val selectedRangeFlow = MutableStateFlow(AnalyticsRangeOption.DAYS_14)
    private val historyFilterFlow = MutableStateFlow(HistoryFilterState())
    private val statusMessageFlow = MutableStateFlow<String?>(null)
    private var lastDeletedRecord: BloodPressureRecord? = null

    val uiState: StateFlow<BpUiState> = combine(
        repository.records,
        repository.settings,
        selectedRangeFlow,
        historyFilterFlow,
        statusMessageFlow
    ) { records, settings, selectedRange, filter, statusMsg ->
        val dash7Day = BpAnalyticsEngine.analyze(
            allRecords = records,
            rangeOption = AnalyticsRangeOption.DAYS_7,
            guideline = settings.guideline
        )
        val analytics = BpAnalyticsEngine.analyze(
            allRecords = records,
            rangeOption = selectedRange,
            guideline = settings.guideline
        )
        val filteredHistory = records.filter { rec ->
            val cat = BpClassifier.classify(rec.systolic, rec.diastolic, settings.guideline)
            val matchesCat = filter.selectedCategory == null || cat == filter.selectedCategory
            val matchesTod = when (filter.timeOfDayFilter) {
                TimeOfDayFilter.ALL -> true
                TimeOfDayFilter.MORNING -> rec.isMorning()
                TimeOfDayFilter.EVENING -> !rec.isMorning()
            }
            val matchesMed = !filter.medicationOnly || rec.medicationTaken
            val q = filter.searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                rec.notes.contains(q, ignoreCase = true) ||
                "${rec.systolic}/${rec.diastolic}".contains(q) ||
                cat.labelForGuideline(settings.guideline).contains(q, ignoreCase = true)

            matchesCat && matchesTod && matchesMed && matchesQuery
        }

        BpUiState(
            allRecords = records,
            filteredHistoryRecords = filteredHistory,
            settings = settings,
            selectedRange = selectedRange,
            dashboard7DaySummary = dash7Day,
            analyticsSummary = analytics,
            historyFilter = filter,
            statusMessage = statusMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BpUiState()
    )

    fun saveRecord(record: BloodPressureRecord) {
        viewModelScope.launch {
            repository.saveRecord(record)
            statusMessageFlow.value = if (record.id == 0L) {
                "Blood pressure reading (${record.systolic}/${record.diastolic} mmHg) logged."
            } else {
                "Reading updated."
            }
        }
    }

    fun deleteRecord(record: BloodPressureRecord) {
        viewModelScope.launch {
            lastDeletedRecord = record
            repository.deleteRecord(record.id)
            statusMessageFlow.value = "Reading deleted."
        }
    }

    fun undoDelete() {
        val toRestore = lastDeletedRecord ?: return
        viewModelScope.launch {
            repository.saveRecord(toRestore.copy(id = 0L))
            lastDeletedRecord = null
            statusMessageFlow.value = "Reading restored."
        }
    }

    fun selectAnalyticsRange(range: AnalyticsRangeOption) {
        selectedRangeFlow.value = range
    }

    fun updateSearchQuery(query: String) {
        historyFilterFlow.value = historyFilterFlow.value.copy(searchQuery = query)
    }

    fun updateCategoryFilter(category: BpCategory?) {
        historyFilterFlow.value = historyFilterFlow.value.copy(selectedCategory = category)
    }

    fun updateTimeOfDayFilter(filter: TimeOfDayFilter) {
        historyFilterFlow.value = historyFilterFlow.value.copy(timeOfDayFilter = filter)
    }

    fun toggleMedicationOnlyFilter() {
        historyFilterFlow.value = historyFilterFlow.value.copy(
            medicationOnly = !historyFilterFlow.value.medicationOnly
        )
    }

    fun clearHistoryFilters() {
        historyFilterFlow.value = HistoryFilterState()
    }

    fun updateGuideline(guideline: BpGuideline) {
        repository.updateGuideline(guideline)
        statusMessageFlow.value = "Classification standard switched to ${guideline.shortName}."
    }

    fun updateWeightUnit(unit: WeightUnit) {
        repository.updateWeightUnit(unit)
        statusMessageFlow.value = "Weight unit switched to ${unit.displayName}."
    }

    fun updateInputStyle(style: EntryInputStyle) {
        repository.updateInputStyle(style)
    }

    fun updateMorningReminder(enabled: Boolean, hour: Int, minute: Int) {
        repository.updateMorningReminder(enabled, hour, minute)
        BpReminderScheduler.syncReminders(appContext, repository.settings.value)
        statusMessageFlow.value = if (enabled) {
            String.format("Morning reminder set for %02d:%02d.", hour, minute)
        } else {
            "Morning reminder turned off."
        }
    }

    fun updateEveningReminder(enabled: Boolean, hour: Int, minute: Int) {
        repository.updateEveningReminder(enabled, hour, minute)
        BpReminderScheduler.syncReminders(appContext, repository.settings.value)
        statusMessageFlow.value = if (enabled) {
            String.format("Evening reminder set for %02d:%02d.", hour, minute)
        } else {
            "Evening reminder turned off."
        }
    }

    fun loadSampleData(days: Int = 60) {
        viewModelScope.launch {
            repository.loadSampleData(days)
            statusMessageFlow.value = "Loaded $days days of sample BP, pulse, and weight readings."
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllRecords()
            statusMessageFlow.value = "All blood pressure readings cleared."
        }
    }

    fun importCsvRecords(records: List<BloodPressureRecord>) {
        viewModelScope.launch {
            repository.importRecords(records)
            statusMessageFlow.value = "Imported ${records.size} readings from CSV."
        }
    }

    fun acceptMedicalDisclaimer() {
        repository.acceptMedicalDisclaimer()
    }

    fun consumeStatusMessage() {
        statusMessageFlow.value = null
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appCtx = context.applicationContext
            return BpViewModel(appCtx, BpRepository.getInstance(appCtx)) as T
        }
    }
}
