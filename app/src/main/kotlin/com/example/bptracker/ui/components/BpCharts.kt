package com.example.bptracker.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bptracker.domain.model.BpCategory
import com.example.bptracker.domain.model.BpGuideline
import com.example.bptracker.domain.model.WeightUnit
import com.example.bptracker.domain.usecase.BpClassifier
import com.example.bptracker.domain.usecase.ChartBucketPoint
import com.example.bptracker.ui.theme.DiastolicLineColor
import com.example.bptracker.ui.theme.PulseLineColor
import com.example.bptracker.ui.theme.SystolicLineColor
import com.example.bptracker.ui.theme.WeightLineColor
import com.example.bptracker.ui.theme.accentColor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun BpDualTrendChartCard(
    points: List<ChartBucketPoint>,
    guideline: BpGuideline,
    weightUnit: WeightUnit,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember(points) {
        mutableIntStateOf(if (points.isNotEmpty()) points.lastIndex else -1)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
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
                Column {
                    Text(
                        text = "Systolic & Diastolic Trend",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap any point to inspect period details • Dashed lines = ${guideline.shortName} limits",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Legend row
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartLegendItem("Systolic (mmHg)", SystolicLineColor)
                ChartLegendItem("Diastolic (mmHg)", DiastolicLineColor)
                ChartLegendItem(
                    "Stage 1 (${guideline.stage1SystolicLimit}/${guideline.stage1DiastolicLimit})",
                    Color(0xFFEF6C00)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (points.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No readings in this period yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // Selected Bucket Inspector Pill
                val activePoint = points.getOrNull(selectedIndex.coerceIn(0, points.lastIndex))
                if (activePoint != null) {
                    val avgSys = activePoint.avgSystolic.roundToInt()
                    val avgDia = activePoint.avgDiastolic.roundToInt()
                    val cat = BpClassifier.classify(avgSys, avgDia, guideline)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${activePoint.subtitle} (${activePoint.count} reading${if (activePoint.count == 1) "" else "s"})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Avg $avgSys/$avgDia mmHg  •  Range ${activePoint.minSystolic}–${activePoint.maxSystolic} / ${activePoint.minDiastolic}–${activePoint.maxDiastolic}  •  Pulse ${activePoint.avgPulse.roundToInt()} BPM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BpCategoryBadge(
                                category = cat,
                                guideline = guideline,
                                useShortLabel = true
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                val labelColorInt = android.graphics.Color.GRAY

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .pointerInput(points) {
                            detectTapGestures { tapOffset ->
                                val leftPad = 38.dp.toPx()
                                val rightPad = 14.dp.toPx()
                                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                                if (points.size == 1) {
                                    selectedIndex = 0
                                } else {
                                    val stepX = chartW / (points.size - 1).coerceAtLeast(1)
                                    val nearest = ((tapOffset.x - leftPad) / stepX)
                                        .roundToInt()
                                        .coerceIn(0, points.lastIndex)
                                    selectedIndex = nearest
                                }
                            }
                        }
                ) {
                    val leftPad = 38.dp.toPx()
                    val rightPad = 14.dp.toPx()
                    val topPad = 14.dp.toPx()
                    val bottomPad = 28.dp.toPx()

                    val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    val rawMin = minOf(
                        points.minOf { it.minDiastolic },
                        guideline.normalDiastolicLimit - 10
                    )
                    val rawMax = maxOf(
                        points.maxOf { it.maxSystolic },
                        guideline.stage1SystolicLimit + 20
                    )
                    val yMin = ((rawMin - 10) / 10) * 10f
                    val yMax = (((rawMax + 10) / 10) * 10f).coerceAtLeast(yMin + 40f)

                    fun valueToY(v: Float): Float {
                        val ratio = ((v - yMin) / (yMax - yMin)).coerceIn(0f, 1f)
                        return topPad + chartH * (1f - ratio)
                    }

                    fun indexToX(idx: Int): Float {
                        return if (points.size == 1) {
                            leftPad + chartW / 2f
                        } else {
                            leftPad + (idx.toFloat() / (points.size - 1)) * chartW
                        }
                    }

                    val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = labelColorInt
                        textSize = 10.dp.toPx()
                    }

                    // Horizontal Y grid lines
                    val ySteps = 4
                    for (s in 0..ySteps) {
                        val v = yMin + (yMax - yMin) * (s.toFloat() / ySteps)
                        val y = valueToY(v)
                        drawLine(
                            color = gridColor,
                            start = Offset(leftPad, y),
                            end = Offset(size.width - rightPad, y),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawContext.canvas.nativeCanvas.drawText(
                            v.roundToInt().toString(),
                            4.dp.toPx(),
                            y + 4.dp.toPx(),
                            textPaint
                        )
                    }

                    // Guideline threshold dashed lines
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    val sysLimitY = valueToY(guideline.stage1SystolicLimit.toFloat())
                    drawLine(
                        color = Color(0xFFEF6C00).copy(alpha = 0.65f),
                        start = Offset(leftPad, sysLimitY),
                        end = Offset(size.width - rightPad, sysLimitY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = dashEffect
                    )
                    val diaLimitY = valueToY(guideline.stage1DiastolicLimit.toFloat())
                    drawLine(
                        color = DiastolicLineColor.copy(alpha = 0.45f),
                        start = Offset(leftPad, diaLimitY),
                        end = Offset(size.width - rightPad, diaLimitY),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = dashEffect
                    )

                    // Shaded Pulse Pressure Band between Systolic and Diastolic
                    if (points.size >= 2) {
                        val bandPath = Path().apply {
                            points.forEachIndexed { idx, pt ->
                                val x = indexToX(idx)
                                val y = valueToY(pt.avgSystolic)
                                if (idx == 0) moveTo(x, y) else lineTo(x, y)
                            }
                            for (idx in points.lastIndex downTo 0) {
                                val x = indexToX(idx)
                                val y = valueToY(points[idx].avgDiastolic)
                                lineTo(x, y)
                            }
                            close()
                        }
                        drawPath(
                            path = bandPath,
                            color = SystolicLineColor.copy(alpha = 0.10f)
                        )
                    }

                    // Draw min-max vertical whiskers & connecting lines
                    val sysPath = Path()
                    val diaPath = Path()

                    points.forEachIndexed { idx, pt ->
                        val x = indexToX(idx)
                        val ySys = valueToY(pt.avgSystolic)
                        val yDia = valueToY(pt.avgDiastolic)

                        // Vertical pulse pressure connector bar
                        drawLine(
                            color = SystolicLineColor.copy(alpha = 0.25f),
                            start = Offset(x, valueToY(pt.maxSystolic.toFloat())),
                            end = Offset(x, valueToY(pt.minDiastolic.toFloat())),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        if (idx == 0) {
                            sysPath.moveTo(x, ySys)
                            diaPath.moveTo(x, yDia)
                        } else {
                            sysPath.lineTo(x, ySys)
                            diaPath.lineTo(x, yDia)
                        }
                    }

                    if (points.size >= 2) {
                        drawPath(
                            path = sysPath,
                            color = SystolicLineColor,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawPath(
                            path = diaPath,
                            color = DiastolicLineColor,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Selected vertical cursor & data dots
                    val labelStride = (points.size / 6).coerceAtLeast(1)
                    points.forEachIndexed { idx, pt ->
                        val x = indexToX(idx)
                        val ySys = valueToY(pt.avgSystolic)
                        val yDia = valueToY(pt.avgDiastolic)
                        val isSelected = idx == selectedIndex

                        if (isSelected) {
                            drawLine(
                                color = Color.Gray.copy(alpha = 0.45f),
                                start = Offset(x, topPad),
                                end = Offset(x, topPad + chartH),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = dashEffect
                            )
                        }

                        drawCircle(
                            color = SystolicLineColor,
                            radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx(),
                            center = Offset(x, ySys)
                        )
                        drawCircle(
                            color = DiastolicLineColor,
                            radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx(),
                            center = Offset(x, yDia)
                        )

                        if (idx % labelStride == 0 || idx == points.lastIndex) {
                            val labelW = textPaint.measureText(pt.label)
                            val clampedX = (x - labelW / 2f).coerceIn(leftPad, size.width - labelW)
                            drawContext.canvas.nativeCanvas.drawText(
                                pt.label,
                                clampedX,
                                size.height - 6.dp.toPx(),
                                textPaint
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BpCategoryDistributionCard(
    categoryCounts: Map<BpCategory, Int>,
    categoryPercentages: Map<BpCategory, Float>,
    totalReadings: Int,
    guideline: BpGuideline,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Range Classifications (${guideline.shortName})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = guideline.description,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (totalReadings > 0) {
                // Stacked horizontal distribution bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    BpCategory.entries.forEach { cat ->
                        val pct = categoryPercentages[cat] ?: 0f
                        if (pct > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(pct.coerceAtLeast(0.5f))
                                    .fillMaxHeight()
                                    .background(cat.accentColor())
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }

            BpCategory.entries.forEach { cat ->
                val count = categoryCounts[cat] ?: 0
                val pct = categoryPercentages[cat] ?: 0f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(cat.accentColor())
                        )
                        Column {
                            Text(
                                text = cat.labelForGuideline(guideline),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = cat.rangeTextForGuideline(guideline),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = String.format(Locale.US, "%d (%4.1f%%)", count, pct),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (count > 0) cat.accentColor() else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun SingleMetricTrendChartCard(
    title: String,
    subtitle: String,
    unitLabel: String,
    lineColor: Color,
    points: List<Pair<String, Float>>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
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
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ChartLegendItem(unitLabel, lineColor)
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (points.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No $title data recorded for this period.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    val leftPad = 40.dp.toPx()
                    val rightPad = 14.dp.toPx()
                    val topPad = 12.dp.toPx()
                    val bottomPad = 24.dp.toPx()

                    val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    val minVal = points.minOf { it.second }
                    val maxVal = points.maxOf { it.second }
                    val spread = (maxVal - minVal).coerceAtLeast(4f)
                    val yMin = (minVal - spread * 0.25f).coerceAtLeast(0f)
                    val yMax = maxVal + spread * 0.25f

                    fun valueToY(v: Float): Float {
                        val ratio = ((v - yMin) / (yMax - yMin)).coerceIn(0f, 1f)
                        return topPad + chartH * (1f - ratio)
                    }

                    fun indexToX(idx: Int): Float {
                        return if (points.size == 1) {
                            leftPad + chartW / 2f
                        } else {
                            leftPad + (idx.toFloat() / (points.size - 1)) * chartW
                        }
                    }

                    val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.GRAY
                        textSize = 10.dp.toPx()
                    }

                    for (s in 0..3) {
                        val v = yMin + (yMax - yMin) * (s / 3f)
                        val y = valueToY(v)
                        drawLine(
                            color = gridColor,
                            start = Offset(leftPad, y),
                            end = Offset(size.width - rightPad, y),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawContext.canvas.nativeCanvas.drawText(
                            String.format(Locale.US, "%.1f", v),
                            2.dp.toPx(),
                            y + 4.dp.toPx(),
                            textPaint
                        )
                    }

                    val path = Path()
                    points.forEachIndexed { idx, (_, value) ->
                        val x = indexToX(idx)
                        val y = valueToY(value)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }

                    if (points.size >= 2) {
                        drawPath(
                            path = path,
                            color = lineColor,
                            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    val stride = (points.size / 6).coerceAtLeast(1)
                    points.forEachIndexed { idx, (label, value) ->
                        val x = indexToX(idx)
                        val y = valueToY(value)
                        drawCircle(
                            color = lineColor,
                            radius = 4.dp.toPx(),
                            center = Offset(x, y)
                        )
                        if (idx % stride == 0 || idx == points.lastIndex) {
                            val lw = textPaint.measureText(label)
                            val cx = (x - lw / 2f).coerceIn(leftPad, size.width - lw)
                            drawContext.canvas.nativeCanvas.drawText(
                                label,
                                cx,
                                size.height - 4.dp.toPx(),
                                textPaint
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendItem(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
