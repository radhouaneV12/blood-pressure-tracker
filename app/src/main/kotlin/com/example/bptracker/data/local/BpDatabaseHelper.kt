package com.example.bptracker.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.bptracker.domain.model.BloodPressureRecord
import com.example.bptracker.domain.model.MealContext
import com.example.bptracker.domain.model.MeasurementArm
import com.example.bptracker.domain.model.MeasurementPosture

class BpDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_RECORDS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_TIMESTAMP INTEGER NOT NULL,
                $COL_SYSTOLIC INTEGER NOT NULL,
                $COL_DIASTOLIC INTEGER NOT NULL,
                $COL_PULSE INTEGER NOT NULL,
                $COL_WEIGHT_KG REAL,
                $COL_ARM TEXT NOT NULL,
                $COL_POSTURE TEXT NOT NULL,
                $COL_MEAL TEXT NOT NULL,
                $COL_MEDICATION INTEGER NOT NULL,
                $COL_NOTES TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX idx_bp_timestamp ON $TABLE_RECORDS($COL_TIMESTAMP DESC)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_RECORDS")
        onCreate(db)
    }

    fun getAllRecords(): List<BloodPressureRecord> {
        val list = mutableListOf<BloodPressureRecord>()
        val db = readableDatabase
        db.query(
            TABLE_RECORDS,
            null,
            null,
            null,
            null,
            null,
            "$COL_TIMESTAMP DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursorToRecord(cursor))
            }
        }
        return list
    }

    fun insertOrUpdate(record: BloodPressureRecord): Long {
        val db = writableDatabase
        val values = recordToContentValues(record)
        return if (record.id == 0L) {
            db.insert(TABLE_RECORDS, null, values)
        } else {
            db.update(
                TABLE_RECORDS,
                values,
                "$COL_ID = ?",
                arrayOf(record.id.toString())
            )
            record.id
        }
    }

    fun insertBatch(records: List<BloodPressureRecord>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            records.forEach { rec ->
                db.insert(TABLE_RECORDS, null, recordToContentValues(rec))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteById(id: Long) {
        val db = writableDatabase
        db.delete(TABLE_RECORDS, "$COL_ID = ?", arrayOf(id.toString()))
    }

    fun deleteAll() {
        val db = writableDatabase
        db.delete(TABLE_RECORDS, null, null)
    }

    private fun recordToContentValues(record: BloodPressureRecord): ContentValues {
        return ContentValues().apply {
            if (record.id != 0L) {
                put(COL_ID, record.id)
            }
            put(COL_TIMESTAMP, record.timestampMillis)
            put(COL_SYSTOLIC, record.systolic)
            put(COL_DIASTOLIC, record.diastolic)
            put(COL_PULSE, record.pulse)
            if (record.weightKg != null) {
                put(COL_WEIGHT_KG, record.weightKg.toDouble())
            } else {
                putNull(COL_WEIGHT_KG)
            }
            put(COL_ARM, record.arm.name)
            put(COL_POSTURE, record.posture.name)
            put(COL_MEAL, record.mealContext.name)
            put(COL_MEDICATION, if (record.medicationTaken) 1 else 0)
            put(COL_NOTES, record.notes)
        }
    }

    private fun cursorToRecord(cursor: Cursor): BloodPressureRecord {
        val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID))
        val timestamp = cursor.getLong(cursor.getColumnIndexOrThrow(COL_TIMESTAMP))
        val systolic = cursor.getInt(cursor.getColumnIndexOrThrow(COL_SYSTOLIC))
        val diastolic = cursor.getInt(cursor.getColumnIndexOrThrow(COL_DIASTOLIC))
        val pulse = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PULSE))
        val weightIdx = cursor.getColumnIndexOrThrow(COL_WEIGHT_KG)
        val weightKg = if (cursor.isNull(weightIdx)) null else cursor.getFloat(weightIdx)
        val armStr = cursor.getString(cursor.getColumnIndexOrThrow(COL_ARM))
        val postureStr = cursor.getString(cursor.getColumnIndexOrThrow(COL_POSTURE))
        val mealStr = cursor.getString(cursor.getColumnIndexOrThrow(COL_MEAL))
        val medInt = cursor.getInt(cursor.getColumnIndexOrThrow(COL_MEDICATION))
        val notes = cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTES)) ?: ""

        return BloodPressureRecord(
            id = id,
            timestampMillis = timestamp,
            systolic = systolic,
            diastolic = diastolic,
            pulse = pulse,
            weightKg = weightKg,
            arm = runCatching { MeasurementArm.valueOf(armStr) }.getOrDefault(MeasurementArm.LEFT),
            posture = runCatching { MeasurementPosture.valueOf(postureStr) }.getOrDefault(MeasurementPosture.SITTING),
            mealContext = runCatching { MealContext.valueOf(mealStr) }.getOrDefault(MealContext.NONE),
            medicationTaken = medInt == 1,
            notes = notes
        )
    }

    companion object {
        private const val DATABASE_NAME = "bp_tracker.db"
        private const val DATABASE_VERSION = 1

        const val TABLE_RECORDS = "bp_records"
        const val COL_ID = "id"
        const val COL_TIMESTAMP = "timestamp_millis"
        const val COL_SYSTOLIC = "systolic"
        const val COL_DIASTOLIC = "diastolic"
        const val COL_PULSE = "pulse"
        const val COL_WEIGHT_KG = "weight_kg"
        const val COL_ARM = "arm"
        const val COL_POSTURE = "posture"
        const val COL_MEAL = "meal_context"
        const val COL_MEDICATION = "medication_taken"
        const val COL_NOTES = "notes"
    }
}
