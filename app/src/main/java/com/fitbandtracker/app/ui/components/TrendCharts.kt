package com.fitbandtracker.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitbandtracker.app.domain.model.DailyTrendPoint
import com.fitbandtracker.app.domain.usecase.FormatUtils
import com.fitbandtracker.app.ui.theme.AmberAccent
import com.fitbandtracker.app.ui.theme.CoralError
import com.fitbandtracker.app.ui.theme.EmeraldPrimary
import com.fitbandtracker.app.ui.theme.SkySecondary

enum class TrendMetric(val label: String, val unit: String) {
    CALORIES("Calories", "kcal"),
    STEPS("Pas", "pas"),
    WATER("Eau", "ml"),
    BPM("BPM", "bpm")
}

@Composable
fun CompactTrendsCard(
    points: List<DailyTrendPoint>,
    selectedDays: Int,
    selectedMetric: TrendMetric,
    onSelectDays: (Int) -> Unit,
    onSelectMetric: (TrendMetric) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tendances",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedDays == 7,
                        onClick = { onSelectDays(7) },
                        label = { Text("7 j") }
                    )
                    FilterChip(
                        selected = selectedDays == 30,
                        onClick = { onSelectDays(30) },
                        label = { Text("30 j") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TrendMetric.entries.forEach { metric ->
                    FilterChip(
                        selected = selectedMetric == metric,
                        onClick = { onSelectMetric(metric) },
                        label = { Text(metric.label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (selectedMetric) {
                TrendMetric.CALORIES -> {
                    val avgIn = if (points.isNotEmpty()) points.map { it.caloriesConsumed }.average().toInt() else 0
                    val avgOut = if (points.isNotEmpty()) points.map { it.caloriesBurned }.average().toInt() else 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "● Moy. consommé : ${FormatUtils.formatInt(avgIn)} kcal",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldPrimary
                        )
                        Text(
                            text = "● Brûlé : ${FormatUtils.formatInt(avgOut)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberAccent
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    CalorieBarsCanvas(points = points)
                }

                TrendMetric.STEPS -> {
                    val vals = points.map { it.label to it.steps }
                    SingleMetricLineCanvas(vals, "pas", EmeraldPrimary)
                }

                TrendMetric.WATER -> {
                    val vals = points.map { it.label to it.waterMl }
                    SingleMetricLineCanvas(vals, "ml", SkySecondary)
                }

                TrendMetric.BPM -> {
                    val vals = points.map { it.label to (it.avgHeartRate ?: it.restingHeartRate ?: 0) }
                    SingleMetricLineCanvas(vals, "bpm", CoralError)
                }
            }

            if (points.size >= 2) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = points.first().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = points[points.size / 2].label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = points.last().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CalorieBarsCanvas(points: List<DailyTrendPoint>) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val maxVal = points.maxOfOrNull { maxOf(it.caloriesConsumed, it.caloriesBurned) }
        ?.coerceAtLeast(1800)?.toFloat() ?: 2000f

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
    ) {
        val h = size.height
        val w = size.width
        for (i in 1..2) {
            val y = h * (i / 3f)
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
        }
        if (points.isEmpty()) return@Canvas
        val slot = w / points.size
        val barW = (slot * 0.30f).coerceIn(3f, 18f)
        points.forEachIndexed { idx, pt ->
            val cx = idx * slot + slot / 2f
            val inH = (pt.caloriesConsumed / maxVal).coerceIn(0f, 1f) * h
            val outH = (pt.caloriesBurned / maxVal).coerceIn(0f, 1f) * h
            drawRoundRect(
                color = EmeraldPrimary,
                topLeft = Offset(cx - barW - 1.5f, h - inH),
                size = Size(barW, inH),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = AmberAccent.copy(alpha = 0.85f),
                topLeft = Offset(cx + 1.5f, h - outH),
                size = Size(barW, outH),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
    }
}

@Composable
private fun SingleMetricLineCanvas(
    values: List<Pair<String, Int>>,
    unit: String,
    color: Color
) {
    val nonZero = values.map { it.second }.filter { it > 0 }
    val avg = if (nonZero.isNotEmpty()) nonZero.average().toInt() else 0
    Text(
        text = "Moyenne sur la période : ${FormatUtils.formatInt(avg)} $unit",
        style = MaterialTheme.typography.labelMedium,
        color = color,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(modifier = Modifier.height(10.dp))

    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
    ) {
        val h = size.height
        val w = size.width
        drawLine(gridColor, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 1f)
        if (values.size < 2) return@Canvas

        val maxVal = values.maxOf { it.second }.coerceAtLeast(1).toFloat()
        val stepX = w / (values.size - 1)
        val path = Path()
        val fill = Path()
        var lastX = 0f

        values.forEachIndexed { idx, (_, v) ->
            val x = idx * stepX
            val y = h - ((v / maxVal).coerceIn(0f, 1f) * (h - 16f)) - 8f
            if (idx == 0) {
                path.moveTo(x, y)
                fill.moveTo(x, h)
                fill.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fill.lineTo(x, y)
            }
            lastX = x
        }
        fill.lineTo(lastX, h)
        fill.close()

        drawPath(
            path = fill,
            brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent))
        )
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        if (values.size <= 10) {
            values.forEachIndexed { idx, (_, v) ->
                val x = idx * stepX
                val y = h - ((v / maxVal).coerceIn(0f, 1f) * (h - 16f)) - 8f
                drawCircle(color = color, radius = 4.dp.toPx(), center = Offset(x, y))
            }
        }
    }
}
