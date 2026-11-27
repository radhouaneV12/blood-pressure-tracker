package com.example.bptracker.domain.usecase

import com.example.bptracker.domain.model.BloodPressureRecord
import com.example.bptracker.domain.model.BpCategory
import com.example.bptracker.domain.model.BpGuideline
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.roundToInt

enum class AnalyticsRangeOption(
    val label: String,
    val groupTitle: String,
    val daysBack: Int,
    val bucketMode: BucketMode
) {
    DAYS_7("7 Days", "Days", 7, BucketMode.DAILY),
    DAYS_14("14 Days", "Days", 14, BucketMode.DAILY),
    WEEKS_4("4 Weeks", "Weeks", 28, BucketMode.DAILY_OR_WEEKLY),
    WEEKS_8("8 Weeks", "Weeks", 56, BucketMode.WEEKLY),
    MONTHS_3("3 Months", "Months", 90, BucketMode.WEEKLY),
    MONTHS_6("6 Months", "Months", 180, BucketMode.MONTHLY),
    MONTHS_12("12 Months", "Months", 365, BucketMode.MONTHLY)
}

enum class BucketMode {
    DAILY,
    DAILY_OR_WEEKLY,
    WEEKLY,
    MONTHLY
}

data class ChartBucketPoint(
    val label: String,
    val subtitle: String,
    val startEpochMillis: Long,
    val avgSystolic: Float,
    val minSystolic: Int,
    val maxSystolic: Int,
    val avgDiastolic: Float,
    val minDiastolic: Int,
    val maxDiastolic: Int,
    val avgPulse: Float,
    val avgWeightKg: Float?,
    val count: Int
)

data class PeriodAnalyticsSummary(
    val rangeOption: AnalyticsRangeOption,
    val totalReadings: Int,
    val avgSystolic: Int,
    val minSystolic: Int,
    val maxSystolic: Int,
    val avgDiastolic: Int,
    val minDiastolic: Int,
    val maxDiastolic: Int,
    val avgPulse: Int,
    val minPulse: Int,
    val maxPulse: Int,
    val avgPulsePressure: Int,
    val avgMap: Int,
    val avgWeightKg: Float?,
    val minWeightKg: Float?,
    val maxWeightKg: Float?,
    val weightDeltaKg: Float?,
    val morningAvgSystolic: Int?,
    val morningAvgDiastolic: Int?,
    val morningAvgPulse: Int?,
    val morningCount: Int,
    val eveningAvgSystolic: Int?,
    val eveningAvgDiastolic: Int?,
    val eveningAvgPulse: Int?,
    val eveningCount: Int,
    val categoryCounts: Map<BpCategory, Int>,
    val categoryPercentages: Map<BpCategory, Float>,
    val averageCategory: BpCategory?,
    val chartPoints: List<ChartBucketPoint>
)

object BpAnalyticsEngine {

    private val dayFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    private val monthFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)
    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", Locale.US)

    fun analyze(
        allRecords: List<BloodPressureRecord>,
        rangeOption: AnalyticsRangeOption,
        guideline: BpGuideline,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PeriodAnalyticsSummary {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val startDate = today.minusDays(rangeOption.daysBack.toLong() - 1L)
        val startMillis = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()

        val filtered = allRecords
            .filter { it.timestampMillis >= startMillis && it.timestampMillis <= nowMillis + 86_400_000L }
            .sortedBy { it.timestampMillis }

        if (filtered.isEmpty()) {
            return PeriodAnalyticsSummary(
                rangeOption = rangeOption,
                totalReadings = 0,
                avgSystolic = 0,
                minSystolic = 0,
                maxSystolic = 0,
                avgDiastolic = 0,
                minDiastolic = 0,
                maxDiastolic = 0,
                avgPulse = 0,
                minPulse = 0,
                maxPulse = 0,
                avgPulsePressure = 0,
                avgMap = 0,
                avgWeightKg = null,
                minWeightKg = null,
                maxWeightKg = null,
                weightDeltaKg = null,
                morningAvgSystolic = null,
                morningAvgDiastolic = null,
                morningAvgPulse = null,
                morningCount = 0,
                eveningAvgSystolic = null,
                eveningAvgDiastolic = null,
                eveningAvgPulse = null,
                eveningCount = 0,
                categoryCounts = BpCategory.entries.associateWith { 0 },
                categoryPercentages = BpCategory.entries.associateWith { 0f },
                averageCategory = null,
                chartPoints = emptyList()
            )
        }

        val avgSys = filtered.map { it.systolic }.average().roundToInt()
        val minSys = filtered.minOf { it.systolic }
        val maxSys = filtered.maxOf { it.systolic }

        val avgDia = filtered.map { it.diastolic }.average().roundToInt()
        val minDia = filtered.minOf { it.diastolic }
        val maxDia = filtered.maxOf { it.diastolic }

        val avgPul = filtered.map { it.pulse }.average().roundToInt()
        val minPul = filtered.minOf { it.pulse }
        val maxPul = filtered.maxOf { it.pulse }

        val avgPp = filtered.map { it.pulsePressure }.average().roundToInt()
        val avgMap = filtered.map { it.meanArterialPressure }.average().roundToInt()

        val weights = filtered.mapNotNull { it.weightKg }
        val avgWeight = if (weights.isNotEmpty()) weights.average().toFloat() else null
        val minWeight = weights.minOrNull()
        val maxWeight = weights.maxOrNull()
        val weightDelta = if (weights.size >= 2) weights.last() - weights.first() else null

        val morningRecords = filtered.filter { it.isMorning(zoneId) }
        val eveningRecords = filtered.filter { !it.isMorning(zoneId) }

        val counts = BpCategory.entries.associateWith { 0 }.toMutableMap()
        filtered.forEach { rec ->
            val cat = BpClassifier.classify(rec.systolic, rec.diastolic, guideline)
            counts[cat] = (counts[cat] ?: 0) + 1
        }
        val total = filtered.size.toFloat()
        val percentages = counts.mapValues { (_, count) -> (count / total) * 100f }

        val buckets = buildChartBuckets(filtered, rangeOption.bucketMode, zoneId)

        return PeriodAnalyticsSummary(
            rangeOption = rangeOption,
            totalReadings = filtered.size,
            avgSystolic = avgSys,
            minSystolic = minSys,
            maxSystolic = maxSys,
            avgDiastolic = avgDia,
            minDiastolic = minDia,
            maxDiastolic = maxDia,
            avgPulse = avgPul,
            minPulse = minPul,
            maxPulse = maxPul,
            avgPulsePressure = avgPp,
            avgMap = avgMap,
            avgWeightKg = avgWeight,
            minWeightKg = minWeight,
            maxWeightKg = maxWeight,
            weightDeltaKg = weightDelta,
            morningAvgSystolic = morningRecords.takeIf { it.isNotEmpty() }?.map { it.systolic }?.average()?.roundToInt(),
            morningAvgDiastolic = morningRecords.takeIf { it.isNotEmpty() }?.map { it.diastolic }?.average()?.roundToInt(),
            morningAvgPulse = morningRecords.takeIf { it.isNotEmpty() }?.map { it.pulse }?.average()?.roundToInt(),
            morningCount = morningRecords.size,
            eveningAvgSystolic = eveningRecords.takeIf { it.isNotEmpty() }?.map { it.systolic }?.average()?.roundToInt(),
            eveningAvgDiastolic = eveningRecords.takeIf { it.isNotEmpty() }?.map { it.diastolic }?.average()?.roundToInt(),
            eveningAvgPulse = eveningRecords.takeIf { it.isNotEmpty() }?.map { it.pulse }?.average()?.roundToInt(),
            eveningCount = eveningRecords.size,
            categoryCounts = counts,
            categoryPercentages = percentages,
            averageCategory = BpClassifier.classify(avgSys, avgDia, guideline),
            chartPoints = buckets
        )
    }

    private fun buildChartBuckets(
        records: List<BloodPressureRecord>,
        bucketMode: BucketMode,
        zoneId: ZoneId
    ): List<ChartBucketPoint> {
        val grouped: Map<LocalDate, List<BloodPressureRecord>> = when (bucketMode) {
            BucketMode.DAILY, BucketMode.DAILY_OR_WEEKLY -> {
                records.groupBy { rec ->
                    Instant.ofEpochMilli(rec.timestampMillis).atZone(zoneId).toLocalDate()
                }
            }
            BucketMode.WEEKLY -> {
                val weekField = WeekFields.ISO.dayOfWeek()
                records.groupBy { rec ->
                    Instant.ofEpochMilli(rec.timestampMillis).atZone(zoneId).toLocalDate()
                        .with(weekField, 1)
                }
            }
            BucketMode.MONTHLY -> {
                records.groupBy { rec ->
                    Instant.ofEpochMilli(rec.timestampMillis).atZone(zoneId).toLocalDate()
                        .withDayOfMonth(1)
                }
            }
        }

        return grouped.entries
            .sortedBy { it.key }
            .map { (bucketDate, bucketRecords) ->
                val label = when (bucketMode) {
                    BucketMode.DAILY, BucketMode.DAILY_OR_WEEKLY -> bucketDate.format(dayFormatter)
                    BucketMode.WEEKLY -> "Wk ${bucketDate.format(dayFormatter)}"
                    BucketMode.MONTHLY -> bucketDate.format(shortMonthFormatter)
                }
                val subtitle = when (bucketMode) {
                    BucketMode.DAILY, BucketMode.DAILY_OR_WEEKLY -> bucketDate.format(dayFormatter)
                    BucketMode.WEEKLY -> {
                        val endOfWeek = bucketDate.plus(6, ChronoUnit.DAYS)
                        "${bucketDate.format(dayFormatter)} – ${endOfWeek.format(dayFormatter)}"
                    }
                    BucketMode.MONTHLY -> bucketDate.format(monthFormatter)
                }
                val weights = bucketRecords.mapNotNull { it.weightKg }
                ChartBucketPoint(
                    label = label,
                    subtitle = subtitle,
                    startEpochMillis = bucketDate.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                    avgSystolic = bucketRecords.map { it.systolic }.average().toFloat(),
                    minSystolic = bucketRecords.minOf { it.systolic },
                    maxSystolic = bucketRecords.maxOf { it.systolic },
                    avgDiastolic = bucketRecords.map { it.diastolic }.average().toFloat(),
                    minDiastolic = bucketRecords.minOf { it.diastolic },
                    maxDiastolic = bucketRecords.maxOf { it.diastolic },
                    avgPulse = bucketRecords.map { it.pulse }.average().toFloat(),
                    avgWeightKg = if (weights.isNotEmpty()) weights.average().toFloat() else null,
                    count = bucketRecords.size
                )
            }
    }
}
