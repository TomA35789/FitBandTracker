package com.fitbandtracker.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitbandtracker.app.domain.model.DailyTrendPoint
import com.fitbandtracker.app.ui.theme.AmberAccent
import com.fitbandtracker.app.ui.theme.EmeraldPrimary
import com.fitbandtracker.app.ui.theme.SkySecondary

@Composable
fun CalorieComparisonTrendChart(
    points: List<DailyTrendPoint>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Tendance Calorique (Consommé vs Brûlé)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "● Consommé",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldPrimary
                )
                Text(
                    text = "● Brûlé (BMR + Band)",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberAccent
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (points.isEmpty()) {
                Text(
                    text = "Aucune donnée sur la période.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxVal = points.maxOf { maxOf(it.caloriesConsumed, it.caloriesBurned) }
                    .coerceAtLeast(2000)
                    .toFloat()
                val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    val chartHeight = size.height
                    val chartWidth = size.width
                    val count = points.size
                    val slotWidth = chartWidth / count.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.32f).coerceIn(3f, 22f)

                    // Horizontal guide lines
                    for (i in 1..3) {
                        val y = chartHeight * (i / 4f)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(chartWidth, y),
                            strokeWidth = 1f
                        )
                    }

                    points.forEachIndexed { index, pt ->
                        val centerX = index * slotWidth + slotWidth / 2f
                        val inHeight = (pt.caloriesConsumed / maxVal).coerceIn(0f, 1f) * chartHeight
                        val outHeight = (pt.caloriesBurned / maxVal).coerceIn(0f, 1f) * chartHeight

                        drawRoundRect(
                            color = EmeraldPrimary,
                            topLeft = Offset(centerX - barWidth - 1f, chartHeight - inHeight),
                            size = Size(barWidth, inHeight),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        drawRoundRect(
                            color = AmberAccent,
                            topLeft = Offset(centerX + 1f, chartHeight - outHeight),
                            size = Size(barWidth, outHeight),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = points.first().label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (points.size > 2) {
                        Text(
                            text = points[points.size / 2].label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = points.last().label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun MetricLineTrendChart(
    title: String,
    unit: String,
    values: List<Pair<String, Int>>,
    lineColor: Color = SkySecondary,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            val avg = if (values.isNotEmpty()) values.map { it.second }.average().toInt() else 0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Moy. $avg $unit",
                    style = MaterialTheme.typography.labelMedium,
                    color = lineColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (values.size < 2) {
                Text(
                    text = "Données insuffisantes pour la courbe.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxVal = values.maxOf { it.second }.coerceAtLeast(1).toFloat()
                val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val stepX = w / (values.size - 1).coerceAtLeast(1)

                    drawLine(
                        color = gridColor,
                        start = Offset(0f, h * 0.5f),
                        end = Offset(w, h * 0.5f),
                        strokeWidth = 1f
                    )

                    val path = Path()
                    values.forEachIndexed { idx, (_, value) ->
                        val x = idx * stepX
                        val y = h - ((value / maxVal).coerceIn(0f, 1f) * (h - 16f)) - 8f
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }

                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )

                    values.forEachIndexed { idx, (_, value) ->
                        if (values.size <= 10 || idx == 0 || idx == values.lastIndex) {
                            val x = idx * stepX
                            val y = h - ((value / maxVal).coerceIn(0f, 1f) * (h - 16f)) - 8f
                            drawCircle(color = lineColor, radius = 6f, center = Offset(x, y))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = values.first().first,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = values.last().first,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
