package com.example.bptracker.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bptracker.domain.model.BloodPressureRecord
import com.example.bptracker.domain.model.BpCategory
import com.example.bptracker.domain.model.BpGuideline
import com.example.bptracker.domain.model.TimeOfDayFilter
import com.example.bptracker.domain.model.WeightUnit
import com.example.bptracker.ui.components.BpReadingCard
import com.example.bptracker.ui.main.HistoryFilterState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val groupHeaderFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.US)

@Composable
fun HistoryScreen(
    records: List<BloodPressureRecord>,
    totalUnfilteredCount: Int,
    filterState: HistoryFilterState,
    guideline: BpGuideline,
    weightUnit: WeightUnit,
    onSearchQueryChange: (String) -> Unit,
    onCategoryFilterChange: (BpCategory?) -> Unit,
    onTimeOfDayFilterChange: (TimeOfDayFilter) -> Unit,
    onToggleMedicationOnly: () -> Unit,
    onClearFilters: () -> Unit,
    onEditRecord: (BloodPressureRecord) -> Unit,
    onDeleteRecord: (BloodPressureRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val zone = ZoneId.systemDefault()
    val groupedByDate = remember(records) {
        records.groupBy { rec ->
            Instant.ofEpochMilli(rec.timestampMillis).atZone(zone).toLocalDate()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Filter Chips Section (No search text input box as requested)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Time-of-day + Medication Filter Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimeOfDayFilter.entries.forEach { tod ->
                    FilterChip(
                        selected = filterState.timeOfDayFilter == tod,
                        onClick = { onTimeOfDayFilterChange(tod) },
                        label = {
                            Text(
                                text = tod.displayName,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                }
                FilterChip(
                    selected = filterState.medicationOnly,
                    onClick = onToggleMedicationOnly,
                    leadingIcon = {
                        Icon(
                            Icons.Default.Medication,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "Med Taken",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                )
            }

            // Category Filter Chips Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = filterState.selectedCategory == null,
                    onClick = { onCategoryFilterChange(null) },
                    label = {
                        Text(
                            text = "All Categories",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                )
                BpCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = filterState.selectedCategory == cat,
                        onClick = {
                            onCategoryFilterChange(
                                if (filterState.selectedCategory == cat) null else cat
                            )
                        },
                        label = {
                            Text(
                                text = cat.labelForGuideline(guideline),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Showing ${records.size} of $totalUnfilteredCount readings",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                val hasActiveFilter = filterState.selectedCategory != null ||
                    filterState.timeOfDayFilter != TimeOfDayFilter.ALL ||
                    filterState.medicationOnly
                if (hasActiveFilter) {
                    TextButton(onClick = onClearFilters) {
                        Icon(
                            Icons.Default.FilterAltOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset Filters", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        if (records.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No blood pressure readings match the selected filters.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                groupedByDate.forEach { (date, dayRecords) ->
                    item(key = "header_${date}") {
                        DayGroupHeader(date = date, dayRecords = dayRecords)
                    }
                    items(dayRecords, key = { it.id }) { record ->
                        BpReadingCard(
                            record = record,
                            guideline = guideline,
                            weightUnit = weightUnit,
                            onEdit = { onEditRecord(record) },
                            onDelete = { onDeleteRecord(record) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayGroupHeader(
    date: LocalDate,
    dayRecords: List<BloodPressureRecord>
) {
    val today = LocalDate.now()
    val dateTitle = when (date) {
        today -> "Today • ${date.format(groupHeaderFormatter)}"
        today.minusDays(1) -> "Yesterday • ${date.format(groupHeaderFormatter)}"
        else -> date.format(groupHeaderFormatter)
    }
    val avgSys = dayRecords.map { it.systolic }.average().roundToInt()
    val avgDia = dayRecords.map { it.diastolic }.average().roundToInt()
    val avgPulse = dayRecords.map { it.pulse }.average().roundToInt()

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dateTitle,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Avg $avgSys/$avgDia • $avgPulse BPM",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
