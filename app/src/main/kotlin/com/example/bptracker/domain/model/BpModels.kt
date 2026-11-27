package com.example.bptracker.domain.model

import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

enum class BpGuideline(
    val displayName: String,
    val shortName: String,
    val description: String,
    val normalSystolicLimit: Int,
    val normalDiastolicLimit: Int,
    val stage1SystolicLimit: Int,
    val stage1DiastolicLimit: Int
) {
    AHA_ACC(
        displayName = "AHA / ACC (US Guideline)",
        shortName = "AHA/ACC",
        description = "Normal <120/80 • Elevated 120–129/<80 • Stage 1 ≥130/80 • Stage 2 ≥140/90",
        normalSystolicLimit = 120,
        normalDiastolicLimit = 80,
        stage1SystolicLimit = 130,
        stage1DiastolicLimit = 80
    ),
    ESC_ESH(
        displayName = "ESC / ESH (European Guideline)",
        shortName = "ESC/ESH",
        description = "Optimal/Normal <130/85 • High-Normal 130–139/85–89 • Grade 1 ≥140/90 • Grade 2 ≥160/100",
        normalSystolicLimit = 130,
        normalDiastolicLimit = 85,
        stage1SystolicLimit = 140,
        stage1DiastolicLimit = 90
    ),
    WHO_ISH(
        displayName = "WHO / ISH (Global Guideline)",
        shortName = "WHO/ISH",
        description = "Normal <130/85 • High-Normal 130–139/85–89 • Grade 1 ≥140/90 • Grade 2 ≥160/100",
        normalSystolicLimit = 130,
        normalDiastolicLimit = 85,
        stage1SystolicLimit = 140,
        stage1DiastolicLimit = 90
    )
}

enum class BpCategory(
    val severityOrder: Int,
    val defaultLabel: String,
    val shortLabel: String,
    val advice: String
) {
    HYPOTENSION(
        severityOrder = 0,
        defaultLabel = "Low (Hypotension)",
        shortLabel = "Low",
        advice = "Below 90/60 mmHg. Rest and hydrate; consult a doctor if you feel dizzy or faint."
    ),
    NORMAL(
        severityOrder = 1,
        defaultLabel = "Normal",
        shortLabel = "Normal",
        advice = "Healthy blood pressure range. Maintain a balanced diet, regular exercise, and routine checks."
    ),
    ELEVATED(
        severityOrder = 2,
        defaultLabel = "Elevated",
        shortLabel = "Elevated",
        advice = "Slightly above optimal. Consider reducing sodium intake, managing stress, and staying active."
    ),
    STAGE_1(
        severityOrder = 3,
        defaultLabel = "Hypertension Stage 1",
        shortLabel = "Stage 1",
        advice = "Consistently elevated readings. Track daily and discuss lifestyle or medication options with your physician."
    ),
    STAGE_2(
        severityOrder = 4,
        defaultLabel = "Hypertension Stage 2",
        shortLabel = "Stage 2",
        advice = "High blood pressure range. Follow your prescribed treatment plan closely and share your log with your doctor."
    ),
    CRISIS(
        severityOrder = 5,
        defaultLabel = "Hypertensive Crisis",
        shortLabel = "Crisis",
        advice = "Critically high reading (>180/120 mmHg). Wait 5 minutes and retest. Seek immediate medical care if accompanied by symptoms."
    );

    fun labelForGuideline(guideline: BpGuideline): String = when (guideline) {
        BpGuideline.AHA_ACC -> defaultLabel
        BpGuideline.ESC_ESH, BpGuideline.WHO_ISH -> when (this) {
            HYPOTENSION -> "Low (Hypotension)"
            NORMAL -> "Optimal / Normal"
            ELEVATED -> "High-Normal"
            STAGE_1 -> "Hypertension Grade 1"
            STAGE_2 -> "Hypertension Grade 2"
            CRISIS -> "Grade 3 / Hypertensive Crisis"
        }
    }

    fun rangeTextForGuideline(guideline: BpGuideline): String = when (guideline) {
        BpGuideline.AHA_ACC -> when (this) {
            HYPOTENSION -> "< 90 or < 60 mmHg"
            NORMAL -> "90–119 and 60–79 mmHg"
            ELEVATED -> "120–129 and < 80 mmHg"
            STAGE_1 -> "130–139 or 80–89 mmHg"
            STAGE_2 -> "140–180 or 90–120 mmHg"
            CRISIS -> "> 180 or > 120 mmHg"
        }
        BpGuideline.ESC_ESH, BpGuideline.WHO_ISH -> when (this) {
            HYPOTENSION -> "< 90 or < 60 mmHg"
            NORMAL -> "90–129 and 60–84 mmHg"
            ELEVATED -> "130–139 or 85–89 mmHg"
            STAGE_1 -> "140–159 or 90–99 mmHg"
            STAGE_2 -> "160–179 or 100–109 mmHg"
            CRISIS -> "≥ 180 or ≥ 110 mmHg"
        }
    }
}

enum class WeightUnit(val symbol: String, val displayName: String) {
    KG("kg", "Kilograms (kg)"),
    LBS("lbs", "Pounds (lbs)");

    fun fromKg(weightKg: Float): Float = when (this) {
        KG -> weightKg
        LBS -> weightKg * 2.2046225f
    }

    fun toKg(valueInUnit: Float): Float = when (this) {
        KG -> valueInUnit
        LBS -> valueInUnit / 2.2046225f
    }

    fun format(weightKg: Float?): String {
        if (weightKg == null) return "—"
        val converted = fromKg(weightKg)
        return String.format(java.util.Locale.US, "%.1f %s", converted, symbol)
    }
}

enum class EntryInputStyle(val displayName: String) {
    BOTH("Wheel Picker & Keypad"),
    WHEEL("Scroll Wheel Picker"),
    KEYPAD("Numeric Keypad")
}

enum class MeasurementArm(val displayName: String) {
    LEFT("Left Arm"),
    RIGHT("Right Arm")
}

enum class MeasurementPosture(val displayName: String) {
    SITTING("Sitting"),
    LYING("Lying Down"),
    STANDING("Standing")
}

enum class MealContext(val displayName: String) {
    NONE("Unspecified"),
    FASTING("Fasting"),
    BEFORE_MEAL("Before Meal"),
    AFTER_MEAL("After Meal")
}

enum class TimeOfDayFilter(val displayName: String) {
    ALL("All Day"),
    MORNING("Morning (AM)"),
    EVENING("Afternoon / Evening (PM)")
}

data class BloodPressureRecord(
    val id: Long = 0L,
    val timestampMillis: Long = System.currentTimeMillis(),
    val systolic: Int,
    val diastolic: Int,
    val pulse: Int,
    val weightKg: Float? = null,
    val arm: MeasurementArm = MeasurementArm.LEFT,
    val posture: MeasurementPosture = MeasurementPosture.SITTING,
    val mealContext: MealContext = MealContext.NONE,
    val medicationTaken: Boolean = false,
    val notes: String = ""
) {
    val pulsePressure: Int
        get() = systolic - diastolic

    val meanArterialPressure: Int
        get() = (diastolic + (systolic - diastolic) / 3.0).roundToInt()

    fun isMorning(zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        val hour = Instant.ofEpochMilli(timestampMillis).atZone(zoneId).hour
        return hour in 4..11
    }
}

data class UserSettings(
    val guideline: BpGuideline = BpGuideline.AHA_ACC,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val inputStyle: EntryInputStyle = EntryInputStyle.BOTH,
    val morningReminderEnabled: Boolean = false,
    val morningReminderHour: Int = 8,
    val morningReminderMinute: Int = 0,
    val eveningReminderEnabled: Boolean = false,
    val eveningReminderHour: Int = 20,
    val eveningReminderMinute: Int = 0,
    val medicalDisclaimerAccepted: Boolean = false
)
