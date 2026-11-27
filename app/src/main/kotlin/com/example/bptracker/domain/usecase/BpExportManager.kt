package com.example.bptracker.domain.usecase

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.bptracker.domain.model.BloodPressureRecord
import com.example.bptracker.domain.model.BpCategory
import com.example.bptracker.domain.model.BpGuideline
import com.example.bptracker.domain.model.MealContext
import com.example.bptracker.domain.model.MeasurementArm
import com.example.bptracker.domain.model.MeasurementPosture
import com.example.bptracker.domain.model.WeightUnit
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object BpExportManager {

    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val displayDateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy HH:mm", Locale.US)

    fun exportToCsvFile(
        context: Context,
        records: List<BloodPressureRecord>,
        guideline: BpGuideline
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "bp_readings_${LocalDate.now().format(dateFormatter)}.csv")
        file.bufferedWriter().use { writer ->
            writer.write(
                "Date,Time,Systolic (mmHg),Diastolic (mmHg),Pulse (BPM),Weight (kg),Weight (lbs)," +
                    "Pulse Pressure,MAP,Category (${guideline.shortName}),Arm,Posture,Meal Context,Medication Taken,Notes\n"
            )
            val zone = ZoneId.systemDefault()
            records.sortedByDescending { it.timestampMillis }.forEach { rec ->
                val zdt = Instant.ofEpochMilli(rec.timestampMillis).atZone(zone)
                val dateStr = zdt.format(dateFormatter)
                val timeStr = zdt.format(timeFormatter)
                val wKg = rec.weightKg?.let { String.format(Locale.US, "%.1f", it) } ?: ""
                val wLbs = rec.weightKg?.let {
                    String.format(Locale.US, "%.1f", WeightUnit.LBS.fromKg(it))
                } ?: ""
                val category = BpClassifier.classify(rec.systolic, rec.diastolic, guideline)
                    .labelForGuideline(guideline)
                val escapedNotes = "\"" + rec.notes.replace("\"", "\"\"") + "\""
                writer.write(
                    "$dateStr,$timeStr,${rec.systolic},${rec.diastolic},${rec.pulse},$wKg,$wLbs," +
                        "${rec.pulsePressure},${rec.meanArterialPressure},\"$category\"," +
                        "${rec.arm.name},${rec.posture.name},${rec.mealContext.name},${rec.medicationTaken},$escapedNotes\n"
                )
            }
        }
        return file
    }

    fun parseCsvContent(csvText: String): List<BloodPressureRecord> {
        val lines = csvText.lines().filter { it.isNotBlank() }
        if (lines.size <= 1) return emptyList()
        val zone = ZoneId.systemDefault()
        val parsed = mutableListOf<BloodPressureRecord>()

        for (i in 1 until lines.size) {
            val cols = splitCsvLine(lines[i])
            if (cols.size < 5) continue
            runCatching {
                val date = LocalDate.parse(cols[0].trim(), dateFormatter)
                val time = LocalTime.parse(cols[1].trim(), timeFormatter)
                val epoch = ZonedDateTime.of(date, time, zone).toInstant().toEpochMilli()
                val sys = cols[2].trim().toInt()
                val dia = cols[3].trim().toInt()
                val pulse = cols[4].trim().toInt()
                val weightKg = cols.getOrNull(5)?.trim()?.takeIf { it.isNotEmpty() }?.toFloatOrNull()
                val arm = cols.getOrNull(10)?.trim()?.let {
                    runCatching { MeasurementArm.valueOf(it) }.getOrNull()
                } ?: MeasurementArm.LEFT
                val posture = cols.getOrNull(11)?.trim()?.let {
                    runCatching { MeasurementPosture.valueOf(it) }.getOrNull()
                } ?: MeasurementPosture.SITTING
                val meal = cols.getOrNull(12)?.trim()?.let {
                    runCatching { MealContext.valueOf(it) }.getOrNull()
                } ?: MealContext.NONE
                val med = cols.getOrNull(13)?.trim()?.equals("true", ignoreCase = true) ?: false
                val notes = cols.getOrNull(14)?.trim()?.removeSurrounding("\"")?.replace("\"\"", "\"") ?: ""

                parsed.add(
                    BloodPressureRecord(
                        timestampMillis = epoch,
                        systolic = sys,
                        diastolic = dia,
                        pulse = pulse,
                        weightKg = weightKg,
                        arm = arm,
                        posture = posture,
                        mealContext = meal,
                        medicationTaken = med,
                        notes = notes
                    )
                )
            }
        }
        return parsed
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    sb.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (c == ',' && !inQuotes) {
                result.add(sb.toString())
                sb.clear()
            } else {
                sb.append(c)
            }
            i++
        }
        result.add(sb.toString())
        return result
    }

    /**
     * Generates a multi-page Physician Blood Pressure Summary & Log PDF report.
     */
    fun exportDoctorReportPdf(
        context: Context,
        records: List<BloodPressureRecord>,
        rangeOption: AnalyticsRangeOption,
        guideline: BpGuideline,
        weightUnit: WeightUnit
    ): File {
        val summary = BpAnalyticsEngine.analyze(records, rangeOption, guideline)
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val startDate = today.minusDays(rangeOption.daysBack.toLong() - 1L)
        val startMillis = startDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val periodRecords = records
            .filter { it.timestampMillis >= startMillis }
            .sortedByDescending { it.timestampMillis }

        val pdf = PdfDocument()
        val pageWidth = 595 // A4 width in points (72 dpi)
        val pageHeight = 842 // A4 height in points

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(18, 52, 86)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(90, 102, 115)
            textSize = 10f
        }
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(18, 52, 86)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(33, 37, 41)
            textSize = 10f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(33, 37, 41)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boxFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(243, 246, 250)
            style = Paint.Style.FILL
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(215, 222, 230)
            strokeWidth = 1f
        }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdf.startPage(pageInfo)
        var canvas: Canvas = page.canvas
        var y = 42f

        // Header Banner
        canvas.drawText("Blood Pressure & Hypertension Clinical Report", 36f, y, titlePaint)
        y += 16f
        canvas.drawText(
            "Period: ${rangeOption.label} (${startDate.format(dateFormatter)} to ${today.format(dateFormatter)})  •  " +
                "Guideline: ${guideline.displayName}",
            36f,
            y,
            subtitlePaint
        )
        y += 14f
        canvas.drawText(
            "Generated on ${ZonedDateTime.now(zone).format(displayDateTimeFormatter)}  •  Total Readings: ${summary.totalReadings}",
            36f,
            y,
            subtitlePaint
        )
        y += 16f
        canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
        y += 20f

        // Executive Summary Card
        canvas.drawText("1. Executive Clinical Summary", 36f, y, sectionTitlePaint)
        y += 10f
        val summaryRect = RectF(36f, y, pageWidth - 36f, y + 84f)
        canvas.drawRoundRect(summaryRect, 8f, 8f, boxFillPaint)

        val avgCatLabel = summary.averageCategory?.labelForGuideline(guideline) ?: "N/A"
        canvas.drawText(
            "Average BP: ${summary.avgSystolic}/${summary.avgDiastolic} mmHg ($avgCatLabel)",
            48f,
            y + 20f,
            boldBodyPaint
        )
        canvas.drawText(
            "Systolic Range: ${summary.minSystolic} – ${summary.maxSystolic} mmHg   |   " +
                "Diastolic Range: ${summary.minDiastolic} – ${summary.maxDiastolic} mmHg",
            48f,
            y + 37f,
            bodyPaint
        )
        canvas.drawText(
            "Average Pulse: ${summary.avgPulse} BPM (${summary.minPulse}–${summary.maxPulse})   |   " +
                "Pulse Pressure (PP): ${summary.avgPulsePressure} mmHg   |   MAP: ${summary.avgMap} mmHg",
            48f,
            y + 54f,
            bodyPaint
        )
        val weightSummaryText = if (summary.avgWeightKg != null) {
            val deltaStr = summary.weightDeltaKg?.let { d ->
                val conv = weightUnit.fromKg(d)
                String.format(Locale.US, " (%+.1f %s change)", conv, weightUnit.symbol)
            } ?: ""
            "Average Weight: ${weightUnit.format(summary.avgWeightKg)}$deltaStr   |   " +
                "Morning Avg: ${summary.morningAvgSystolic ?: "—"}/${summary.morningAvgDiastolic ?: "—"} (${summary.morningCount})   |   " +
                "Evening Avg: ${summary.eveningAvgSystolic ?: "—"}/${summary.eveningAvgDiastolic ?: "—"} (${summary.eveningCount})"
        } else {
            "Morning Avg: ${summary.morningAvgSystolic ?: "—"}/${summary.morningAvgDiastolic ?: "—"} (${summary.morningCount} readings)   |   " +
                "Evening Avg: ${summary.eveningAvgSystolic ?: "—"}/${summary.eveningAvgDiastolic ?: "—"} (${summary.eveningCount} readings)"
        }
        canvas.drawText(weightSummaryText, 48f, y + 71f, bodyPaint)
        y += 104f

        // Category Breakdown
        canvas.drawText("2. Classification Distribution (${guideline.shortName})", 36f, y, sectionTitlePaint)
        y += 16f
        BpCategory.entries.forEach { cat ->
            val count = summary.categoryCounts[cat] ?: 0
            val pct = summary.categoryPercentages[cat] ?: 0f
            canvas.drawText(
                String.format(
                    Locale.US,
                    "%-28s : %3d readings (%5.1f%%)   [%s]",
                    cat.labelForGuideline(guideline),
                    count,
                    pct,
                    cat.rangeTextForGuideline(guideline)
                ),
                48f,
                y,
                bodyPaint
            )
            y += 15f
        }
        y += 12f
        canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
        y += 20f

        // Chronological Log Table
        canvas.drawText("3. Detailed Chronological Reading Log", 36f, y, sectionTitlePaint)
        y += 18f

        fun drawTableHeader(c: Canvas, currentY: Float): Float {
            c.drawText("Date & Time", 36f, currentY, boldBodyPaint)
            c.drawText("BP (mmHg)", 145f, currentY, boldBodyPaint)
            c.drawText("Pulse", 215f, currentY, boldBodyPaint)
            c.drawText("Weight", 260f, currentY, boldBodyPaint)
            c.drawText("PP/MAP", 320f, currentY, boldBodyPaint)
            c.drawText("Category", 375f, currentY, boldBodyPaint)
            c.drawText("Context / Notes", 470f, currentY, boldBodyPaint)
            c.drawLine(36f, currentY + 5f, pageWidth - 36f, currentY + 5f, linePaint)
            return currentY + 18f
        }

        y = drawTableHeader(canvas, y)

        for (rec in periodRecords) {
            if (y > pageHeight - 48f) {
                pdf.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = pdf.startPage(pageInfo)
                canvas = page.canvas
                y = 42f
                canvas.drawText("Detailed Reading Log (Continued — Page $pageNumber)", 36f, y, sectionTitlePaint)
                y += 18f
                y = drawTableHeader(canvas, y)
            }

            val dtStr = Instant.ofEpochMilli(rec.timestampMillis).atZone(zone).format(displayDateTimeFormatter)
            val bpStr = "${rec.systolic}/${rec.diastolic}"
            val pulseStr = "${rec.pulse} bpm"
            val weightStr = weightUnit.format(rec.weightKg)
            val ppMapStr = "${rec.pulsePressure}/${rec.meanArterialPressure}"
            val catStr = BpClassifier.classify(rec.systolic, rec.diastolic, guideline).shortLabel
            val contextNote = buildString {
                if (rec.medicationTaken) append("[Med] ")
                if (rec.notes.isNotBlank()) append(rec.notes)
                else append("${rec.arm.name.lowercase().replaceFirstChar { it.uppercase() }}, ${rec.posture.displayName}")
            }.take(24)

            canvas.drawText(dtStr, 36f, y, bodyPaint)
            canvas.drawText(bpStr, 145f, y, boldBodyPaint)
            canvas.drawText(pulseStr, 215f, y, bodyPaint)
            canvas.drawText(weightStr, 260f, y, bodyPaint)
            canvas.drawText(ppMapStr, 320f, y, bodyPaint)
            canvas.drawText(catStr, 375f, y, bodyPaint)
            canvas.drawText(contextNote, 470f, y, subtitlePaint)
            y += 16f
        }

        pdf.finishPage(page)

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "bp_doctor_report_${today.format(dateFormatter)}.pdf")
        FileOutputStream(file).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()
        return file
    }

    fun shareExportedFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Blood Pressure Tracker Report (${file.name})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
