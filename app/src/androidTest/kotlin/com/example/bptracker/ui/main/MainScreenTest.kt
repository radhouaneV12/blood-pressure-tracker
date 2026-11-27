package com.example.bptracker.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.bptracker.domain.model.BloodPressureRecord
import com.example.bptracker.ui.theme.BPTrackerTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** UI tests for [com.example.bptracker.ui.main.BpTrackerAppContent]. */
class MainScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setup() {
        val sample = listOf(
            BloodPressureRecord(
                id = 1L,
                systolic = 124,
                diastolic = 78,
                pulse = 70,
                weightKg = 79.5f
            )
        )
        composeTestRule.setContent {
            BPTrackerTheme {
                BpTrackerAppContent(
                    uiState = BpUiState(
                        allRecords = sample,
                        filteredHistoryRecords = sample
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
    }

    @Test
    fun dashboardDisplaysLatestReading() {
        composeTestRule.onNodeWithText("Blood Pressure Tracker").assertExists()
        composeTestRule.onNodeWithText("124/78").assertExists()
    }
}
