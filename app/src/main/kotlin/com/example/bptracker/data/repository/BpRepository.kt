package com.example.bptracker.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.bptracker.data.local.BpDatabaseHelper
import com.example.bptracker.domain.model.BloodPressureRecord
import com.example.bptracker.domain.model.BpGuideline
import com.example.bptracker.domain.model.EntryInputStyle
import com.example.bptracker.domain.model.MealContext
import com.example.bptracker.domain.model.MeasurementArm
import com.example.bptracker.domain.model.MeasurementPosture
import com.example.bptracker.domain.model.UserSettings
import com.example.bptracker.domain.model.WeightUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.roundToInt
import kotlin.random.Random

class BpRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val dbHelper = BpDatabaseHelper(appContext)
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _records = MutableStateFlow<List<BloodPressureRecord>>(emptyList())
    val records: StateFlow<List<BloodPressureRecord>> = _records.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    init {
        scope.launch {
            val initial = dbHelper.getAllRecords()
            if (initial.isEmpty() && !prefs.getBoolean(KEY_INITIAL_SEED_DONE, false)) {
                // Seed 45 days of realistic sample readings on very first launch so charts & analytics are rich right away
                val sample = createRealisticSampleRecords(days = 45)
                dbHelper.insertBatch(sample)
                prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
                _records.value = dbHelper.getAllRecords()
            } else {
                _records.value = initial
            }
        }
    }

    suspend fun saveRecord(record: BloodPressureRecord): Long = withContext(Dispatchers.IO) {
        val id = dbHelper.insertOrUpdate(record)
        _records.value = dbHelper.getAllRecords()
        id
    }

    suspend fun importRecords(newRecords: List<BloodPressureRecord>) = withContext(Dispatchers.IO) {
        dbHelper.insertBatch(newRecords)
        _records.value = dbHelper.getAllRecords()
    }

    suspend fun deleteRecord(id: Long) = withContext(Dispatchers.IO) {
        dbHelper.deleteById(id)
        _records.value = dbHelper.getAllRecords()
    }

    suspend fun clearAllRecords() = withContext(Dispatchers.IO) {
        dbHelper.deleteAll()
        _records.value = emptyList()
    }

    suspend fun loadSampleData(days: Int = 60) = withContext(Dispatchers.IO) {
        val sample = createRealisticSampleRecords(days = days)
        dbHelper.insertBatch(sample)
        _records.value = dbHelper.getAllRecords()
    }

    fun updateGuideline(guideline: BpGuideline) {
        prefs.edit().putString(KEY_GUIDELINE, guideline.name).apply()
        _settings.value = _settings.value.copy(guideline = guideline)
    }

    fun updateWeightUnit(unit: WeightUnit) {
        prefs.edit().putString(KEY_WEIGHT_UNIT, unit.name).apply()
        _settings.value = _settings.value.copy(weightUnit = unit)
    }

    fun updateInputStyle(style: EntryInputStyle) {
        prefs.edit().putString(KEY_INPUT_STYLE, style.name).apply()
        _settings.value = _settings.value.copy(inputStyle = style)
    }

    fun updateMorningReminder(enabled: Boolean, hour: Int, minute: Int) {
        prefs.edit()
            .putBoolean(KEY_MORNING_ENABLED, enabled)
            .putInt(KEY_MORNING_HOUR, hour)
            .putInt(KEY_MORNING_MINUTE, minute)
            .apply()
        _settings.value = _settings.value.copy(
            morningReminderEnabled = enabled,
            morningReminderHour = hour,
            morningReminderMinute = minute
        )
    }

    fun updateEveningReminder(enabled: Boolean, hour: Int, minute: Int) {
        prefs.edit()
            .putBoolean(KEY_EVENING_ENABLED, enabled)
            .putInt(KEY_EVENING_HOUR, hour)
            .putInt(KEY_EVENING_MINUTE, minute)
            .apply()
        _settings.value = _settings.value.copy(
            eveningReminderEnabled = enabled,
            eveningReminderHour = hour,
            eveningReminderMinute = minute
        )
    }

    fun acceptMedicalDisclaimer() {
        prefs.edit().putBoolean(KEY_DISCLAIMER_ACCEPTED, true).apply()
        _settings.value = _settings.value.copy(medicalDisclaimerAccepted = true)
    }

    private fun loadSettings(): UserSettings {
        val guideline = runCatching {
            BpGuideline.valueOf(prefs.getString(KEY_GUIDELINE, BpGuideline.AHA_ACC.name)!!)
        }.getOrDefault(BpGuideline.AHA_ACC)

        val weightUnit = runCatching {
            WeightUnit.valueOf(prefs.getString(KEY_WEIGHT_UNIT, WeightUnit.KG.name)!!)
        }.getOrDefault(WeightUnit.KG)

        val inputStyle = runCatching {
            EntryInputStyle.valueOf(prefs.getString(KEY_INPUT_STYLE, EntryInputStyle.BOTH.name)!!)
        }.getOrDefault(EntryInputStyle.BOTH)

        return UserSettings(
            guideline = guideline,
            weightUnit = weightUnit,
            inputStyle = inputStyle,
            morningReminderEnabled = prefs.getBoolean(KEY_MORNING_ENABLED, false),
            morningReminderHour = prefs.getInt(KEY_MORNING_HOUR, 8),
            morningReminderMinute = prefs.getInt(KEY_MORNING_MINUTE, 0),
            eveningReminderEnabled = prefs.getBoolean(KEY_EVENING_ENABLED, false),
            eveningReminderHour = prefs.getInt(KEY_EVENING_HOUR, 20),
            eveningReminderMinute = prefs.getInt(KEY_EVENING_MINUTE, 0),
            medicalDisclaimerAccepted = prefs.getBoolean(KEY_DISCLAIMER_ACCEPTED, false)
        )
    }

    private fun createRealisticSampleRecords(days: Int): List<BloodPressureRecord> {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val random = Random(42)
        val generated = mutableListOf<BloodPressureRecord>()

        // Simulate gradual improvement over `days` from ~142/91 mmHg & 83.5 kg down to ~123/78 mmHg & 80.4 kg
        for (dayOffset in days - 1 downTo 0) {
            val date = today.minusDays(dayOffset.toLong())
            val progress = 1f - (dayOffset.toFloat() / days.coerceAtLeast(1).toFloat())

            val baseSys = (142f - progress * 19f).roundToInt()
            val baseDia = (91f - progress * 13f).roundToInt()
            val basePulse = (76f - progress * 5f).roundToInt()
            val baseWeight = ((83.5f - progress * 3.1f + (random.nextFloat() - 0.5f) * 0.3f) * 10f).roundToInt() / 10f

            // Morning reading (~7:30 AM)
            val morningTime = LocalTime.of(7, random.nextInt(15, 50))
            val morningEpoch = ZonedDateTime.of(date, morningTime, zone).toInstant().toEpochMilli()
            val mSys = (baseSys + random.nextInt(-6, 8)).coerceIn(95, 175)
            val mDia = (baseDia + random.nextInt(-5, 6)).coerceIn(60, mSys - 20)
            val mPulse = (basePulse + random.nextInt(-5, 6)).coerceIn(55, 105)

            generated.add(
                BloodPressureRecord(
                    timestampMillis = morningEpoch,
                    systolic = mSys,
                    diastolic = mDia,
                    pulse = mPulse,
                    weightKg = baseWeight,
                    arm = MeasurementArm.LEFT,
                    posture = MeasurementPosture.SITTING,
                    mealContext = MealContext.FASTING,
                    medicationTaken = true,
                    notes = if (mSys >= 145) "Woke up early, mild headache" else "Morning check after 5 min rest"
                )
            )

            // Evening reading (~8:15 PM on ~80% of days)
            if (dayOffset % 5 != 2) {
                val eveningTime = LocalTime.of(20, random.nextInt(5, 45))
                val eveningEpoch = ZonedDateTime.of(date, eveningTime, zone).toInstant().toEpochMilli()
                val eSys = (baseSys - 2 + random.nextInt(-7, 7)).coerceIn(95, 175)
                val eDia = (baseDia - 1 + random.nextInt(-5, 5)).coerceIn(58, eSys - 20)
                val ePulse = (basePulse + 2 + random.nextInt(-4, 7)).coerceIn(55, 110)

                generated.add(
                    BloodPressureRecord(
                        timestampMillis = eveningEpoch,
                        systolic = eSys,
                        diastolic = eDia,
                        pulse = ePulse,
                        weightKg = null,
                        arm = MeasurementArm.LEFT,
                        posture = MeasurementPosture.SITTING,
                        mealContext = MealContext.AFTER_MEAL,
                        medicationTaken = true,
                        notes = if (dayOffset % 7 == 0) "Evening walk 30 mins before reading" else ""
                    )
                )
            }
        }
        return generated
    }

    companion object {
        private const val PREFS_NAME = "bp_tracker_prefs"
        private const val KEY_INITIAL_SEED_DONE = "initial_seed_done"
        private const val KEY_GUIDELINE = "guideline"
        private const val KEY_WEIGHT_UNIT = "weight_unit"
        private const val KEY_INPUT_STYLE = "input_style"
        private const val KEY_MORNING_ENABLED = "morning_reminder_enabled"
        private const val KEY_MORNING_HOUR = "morning_reminder_hour"
        private const val KEY_MORNING_MINUTE = "morning_reminder_minute"
        private const val KEY_EVENING_ENABLED = "evening_reminder_enabled"
        private const val KEY_EVENING_HOUR = "evening_reminder_hour"
        private const val KEY_EVENING_MINUTE = "evening_reminder_minute"
        private const val KEY_DISCLAIMER_ACCEPTED = "medical_disclaimer_accepted"

        @Volatile
        private var INSTANCE: BpRepository? = null

        fun getInstance(context: Context): BpRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: BpRepository(context).also { INSTANCE = it }
            }
        }
    }
}
