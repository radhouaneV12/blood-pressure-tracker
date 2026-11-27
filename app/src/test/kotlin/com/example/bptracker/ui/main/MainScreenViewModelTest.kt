package com.example.bptracker.ui.main

import com.example.bptracker.domain.model.BloodPressureRecord
import com.example.bptracker.domain.model.BpCategory
import com.example.bptracker.domain.model.BpGuideline
import com.example.bptracker.domain.model.WeightUnit
import com.example.bptracker.domain.usecase.AnalyticsRangeOption
import com.example.bptracker.domain.usecase.BpAnalyticsEngine
import com.example.bptracker.domain.usecase.BpClassifier
import com.example.bptracker.domain.usecase.BpExportManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class MainScreenViewModelTest {

    @Test
    fun classify_ahaAcc_followsHigherSeverityRule() {
        assertEquals(BpCategory.HYPOTENSION, BpClassifier.classify(85, 58, BpGuideline.AHA_ACC))
        assertEquals(BpCategory.NORMAL, BpClassifier.classify(118, 76, BpGuideline.AHA_ACC))
        assertEquals(BpCategory.ELEVATED, BpClassifier.classify(125, 78, BpGuideline.AHA_ACC))
        // Isolated diastolic stage 1
        assertEquals(BpCategory.STAGE_1, BpClassifier.classify(118, 84, BpGuideline.AHA_ACC))
        // Isolated systolic stage 2
        assertEquals(BpCategory.STAGE_2, BpClassifier.classify(145, 76, BpGuideline.AHA_ACC))
        assertEquals(BpCategory.CRISIS, BpClassifier.classify(185, 110, BpGuideline.AHA_ACC))
    }

    @Test
    fun classify_escEsh_and_whoIsh_thresholds() {
        // 134/84 is Stage 1 in AHA/ACC, but Elevated (High-Normal) in ESC/ESH & WHO/ISH
        assertEquals(BpCategory.STAGE_1, BpClassifier.classify(134, 84, BpGuideline.AHA_ACC))
        assertEquals(BpCategory.ELEVATED, BpClassifier.classify(134, 84, BpGuideline.ESC_ESH))
        assertEquals(BpCategory.ELEVATED, BpClassifier.classify(134, 84, BpGuideline.WHO_ISH))

        // 142/92 is Grade 1 (STAGE_1) in ESC/ESH
        assertEquals(BpCategory.STAGE_1, BpClassifier.classify(142, 92, BpGuideline.ESC_ESH))
        // 164/102 is Grade 2 (STAGE_2) in ESC/ESH
        assertEquals(BpCategory.STAGE_2, BpClassifier.classify(164, 102, BpGuideline.ESC_ESH))
    }

    @Test
    fun derivedClinicalMetrics_ppAndMap_areCalculatedAccurately() {
        val rec = BloodPressureRecord(
            systolic = 120,
            diastolic = 80,
            pulse = 70,
            weightKg = 75.0f
        )
        assertEquals(40, rec.pulsePressure)
        assertEquals(93, rec.meanArterialPressure)
    }

    @Test
    fun weightUnit_conversions_roundTripAccurately() {
        val kg = 80.0f
        val lbs = WeightUnit.LBS.fromKg(kg)
        assertEquals(176.37f, lbs, 0.05f)
        val backToKg = WeightUnit.LBS.toKg(lbs)
        assertEquals(kg, backToKg, 0.01f)
    }

    @Test
    fun validateInput_rejectsInvalidPressureAndWeight() {
        assertNull(BpClassifier.validateInput(120, 80, 72, 75f))
        assertNotNull(BpClassifier.validateInput(80, 90, 72, 75f)) // Diastolic >= Systolic
        assertNotNull(BpClassifier.validateInput(350, 80, 72, 75f)) // Systolic > 300
        assertNotNull(BpClassifier.validateInput(120, 80, 15, 75f)) // Pulse < 30
        assertNotNull(BpClassifier.validateInput(120, 80, 72, 10f)) // Weight < 20 kg
    }

    @Test
    fun analyticsEngine_aggregatesMorningEveningAndCategories() {
        val zone = ZoneId.of("UTC")
        val baseDate = LocalDate.of(2026, 11, 20)
        val morningMillis = ZonedDateTime.of(baseDate, LocalTime.of(8, 0), zone).toInstant().toEpochMilli()
        val eveningMillis = ZonedDateTime.of(baseDate, LocalTime.of(20, 30), zone).toInstant().toEpochMilli()

        val records = listOf(
            BloodPressureRecord(
                id = 1,
                timestampMillis = morningMillis,
                systolic = 120,
                diastolic = 80,
                pulse = 70,
                weightKg = 81.0f
            ),
            BloodPressureRecord(
                id = 2,
                timestampMillis = eveningMillis,
                systolic = 140,
                diastolic = 90,
                pulse = 78,
                weightKg = 80.0f
            )
        )

        val summary = BpAnalyticsEngine.analyze(
            allRecords = records,
            rangeOption = AnalyticsRangeOption.DAYS_7,
            guideline = BpGuideline.AHA_ACC,
            nowMillis = eveningMillis,
            zoneId = zone
        )

        assertEquals(2, summary.totalReadings)
        assertEquals(130, summary.avgSystolic)
        assertEquals(85, summary.avgDiastolic)
        assertEquals(74, summary.avgPulse)
        assertEquals(1, summary.morningCount)
        assertEquals(120, summary.morningAvgSystolic)
        assertEquals(1, summary.eveningCount)
        assertEquals(140, summary.eveningAvgSystolic)
        assertEquals(-1.0f, summary.weightDeltaKg ?: 0f, 0.01f)
        assertTrue(summary.chartPoints.isNotEmpty())
    }

    @Test
    fun csvParser_parsesExportedFormatCleanly() {
        val csv = """
            Date,Time,Systolic (mmHg),Diastolic (mmHg),Pulse (BPM),Weight (kg),Weight (lbs),Pulse Pressure,MAP,Category (AHA/ACC),Arm,Posture,Meal Context,Medication Taken,Notes
            2026-11-24,07:45,128,82,71,80.4,177.2,46,97,"Hypertension Stage 1",LEFT,SITTING,FASTING,true,"Morning check"
        """.trimIndent()
        val parsed = BpExportManager.parseCsvContent(csv)
        assertEquals(1, parsed.size)
        assertEquals(128, parsed[0].systolic)
        assertEquals(82, parsed[0].diastolic)
        assertEquals(71, parsed[0].pulse)
        assertEquals(80.4f, parsed[0].weightKg ?: 0f, 0.01f)
        assertEquals(true, parsed[0].medicationTaken)
        assertEquals("Morning check", parsed[0].notes)
    }
}
