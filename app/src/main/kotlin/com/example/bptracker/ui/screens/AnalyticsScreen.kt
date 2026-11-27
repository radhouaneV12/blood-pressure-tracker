package com.example.bptracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bptracker.domain.model.BpGuideline
import com.example.bptracker.domain.model.WeightUnit
import com.example.bptracker.domain.usecase.AnalyticsRangeOption
import com.example.bptracker.domain.usecase.PeriodAnalyticsSummary
import com.example.bptracker.ui.components.BpCategoryBadge
import com.example.bptracker.ui.components.BpCategoryDistributionCard
import com.example.bptracker.ui.components.BpDualTrendChartCard
import com.example.bptracker.ui.components.SingleMetricTrendChartCard
import com.example.bptracker.ui.theme.PulseLineColor
import com.example.bptracker.ui.theme.WeightLineColor
import java.util.Locale

@Composable
fun AnalyticsScreen(
    selectedRange: AnalyticsRangeOption,
    summary: PeriodAnalyticsSummary?,
    guideline: BpGuideline,
    weightUnit: WeightUnit,
    onSelectRange: (AnalyticsRangeOption) -> Unit,
    onExportPeriodPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeGroup = selectedRange.groupTitle

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Scale Selector: Days / Weeks / Months + Granular Window Chips
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Analyze Over Days, Weeks, or Months",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Group Tabs: Days | Weeks | Months
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Days", "Weeks", "Months").forEach { group ->
                            val isSelected = activeGroup == group
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    val firstInGroup = AnalyticsRangeOption.entries.first { it.groupTitle == group }
                                    onSelectRange(firstInGroup)
                                },
                                label = {
                                    Text(
                                        text = group,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Specific Range Options Chips (7 Days, 14 Days | 4 Weeks, 8 Weeks | 3 Months, 6 Months, 12 Months)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnalyticsRangeOption.entries.forEach { option ->
                            FilterChip(
                                selected = selectedRange == option,
                                onClick = { onSelectRange(option) },
                                label = {
                                    Text(
                                        text = option.label,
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

        if (summary != null) {
            // 1. Period Averages, Min/Max, PP, MAP & Weight Change Summary Card
            item {
                PeriodStatisticsCard(
                    summary = summary,
                    guideline = guideline,
                    weightUnit = weightUnit
                )
            }

            // 2. Interactive Dual Systolic & Diastolic Trend Chart
            item {
                BpDualTrendChartCard(
                    points = summary.chartPoints,
                    guideline = guideline,
                    weightUnit = weightUnit
                )
            }

            // 3. Morning (AM) vs. Evening (PM) Comparison Card
            item {
                MorningVsEveningAnalyticsCard(
                    summary = summary
                )
            }

            // 4. Range Classification Distribution Card
            item {
                BpCategoryDistributionCard(
                    categoryCounts = summary.categoryCounts,
                    categoryPercentages = summary.categoryPercentages,
                    totalReadings = summary.totalReadings,
                    guideline = guideline
                )
            }

            // 5. Pulse Rate Trend Chart
            item {
                val pulsePoints = remember(summary.chartPoints) {
                    summary.chartPoints.map { it.label to it.avgPulse }
                }
                SingleMetricTrendChartCard(
                    title = "Pulse Rate Trend",
                    subtitle = "Average resting heart rate over ${selectedRange.label.lowercase()}",
                    unitLabel = "BPM",
                    lineColor = PulseLineColor,
                    points = pulsePoints
                )
            }

            // 6. Body Weight Trend Chart
            item {
                val weightPoints = remember(summary.chartPoints, weightUnit) {
                    summary.chartPoints.mapNotNull { pt ->
                        pt.avgWeightKg?.let { kg -> pt.label to weightUnit.fromKg(kg) }
                    }
                }
                SingleMetricTrendChartCard(
                    title = "Body Weight Trend",
                    subtitle = "Weight progression in ${weightUnit.displayName}",
                    unitLabel = weightUnit.symbol,
                    lineColor = WeightLineColor,
                    points = weightPoints
                )
            }

            // 7. Export Period Doctor Report PDF Button
            item {
                Button(
                    onClick = onExportPeriodPdf,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Export ${selectedRange.label} Doctor Report (PDF)",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodStatisticsCard(
    summary: PeriodAnalyticsSummary,
    guideline: BpGuideline,
    weightUnit: WeightUnit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${summary.rangeOption.label} Averages & Extremes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "${summary.totalReadings} readings • ${guideline.shortName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                if (summary.averageCategory != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    BpCategoryBadge(
                        category = summary.averageCategory,
                        guideline = guideline,
                        useShortLabel = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (summary.totalReadings == 0) {
                Text(
                    text = "No readings recorded in this window.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricStatBox(
                        label = "Avg Systolic",
                        value = "${summary.avgSystolic}",
                        unit = "${summary.minSystolic}–${summary.maxSystolic} mmHg",
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatBox(
                        label = "Avg Diastolic",
                        value = "${summary.avgDiastolic}",
                        unit = "${summary.minDiastolic}–${summary.maxDiastolic} mmHg",
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatBox(
                        label = "Avg Pulse",
                        value = "${summary.avgPulse}",
                        unit = "${summary.minPulse}–${summary.maxPulse} BPM",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricStatBox(
                        label = "Pulse Press.",
                        value = "${summary.avgPulsePressure}",
                        unit = "mmHg (~40)",
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatBox(
                        label = "MAP",
                        value = "${summary.avgMap}",
                        unit = "mmHg (70–100)",
                        modifier = Modifier.weight(1f)
                    )
                    val weightDeltaText = summary.weightDeltaKg?.let { d ->
                        val conv = weightUnit.fromKg(d)
                        String.format(Locale.US, "%+.1f %s", conv, weightUnit.symbol)
                    } ?: weightUnit.symbol
                    MetricStatBox(
                        label = "Avg Weight",
                        value = summary.avgWeightKg?.let {
                            String.format(Locale.US, "%.1f", weightUnit.fromKg(it))
                        } ?: "—",
                        unit = weightDeltaText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MorningVsEveningAnalyticsCard(
    summary: PeriodAnalyticsSummary
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Morning (AM) vs. Evening (PM) Split",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Compare morning surge readings (4:00 AM – 11:59 AM) against evening levels",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.WbSunny,
                                contentDescription = null,
                                tint = Color(0xFFF57C00),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Morning (${summary.morningCount})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (summary.morningAvgSystolic != null) {
                                "${summary.morningAvgSystolic}/${summary.morningAvgDiastolic} mmHg"
                            } else {
                                "—"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = "Pulse: ${summary.morningAvgPulse ?: "—"} BPM",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.WbTwilight,
                                contentDescription = null,
                                tint = Color(0xFF5C6BC0),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Evening (${summary.eveningCount})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (summary.eveningAvgSystolic != null) {
                                "${summary.eveningAvgSystolic}/${summary.eveningAvgDiastolic} mmHg"
                            } else {
                                "—"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = "Pulse: ${summary.eveningAvgPulse ?: "—"} BPM",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
