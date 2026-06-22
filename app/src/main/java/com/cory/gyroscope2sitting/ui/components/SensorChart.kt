package com.cory.gyroscope2sitting.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.cory.gyroscope2sitting.data.SensorChartSeries
import kotlin.math.abs

@Composable
fun SensorChart(
    series: SensorChartSeries,
    modifier: Modifier = Modifier,
) {
    val axisColors = listOf(
        Color(0xFFD32F2F),
        Color(0xFF1976D2),
        Color(0xFF2E7D32),
        Color(0xFF7B1FA2),
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (series.points.isEmpty()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
            ) {
                drawLine(
                    color = Color(0xFFBDBDBD),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 2f,
                )
            }
            Text("No samples yet", style = MaterialTheme.typography.bodySmall)
            return@Column
        }

        val valueCount = series.points.maxOf { it.values.size }
        val values = series.points.flatMap { it.values }
        val minValue = values.minOrNull() ?: -1f
        val maxValue = values.maxOrNull() ?: 1f
        val range = (maxValue - minValue).takeIf { abs(it) > 0.0001f } ?: 1f
        val minElapsed = series.points.minOf { it.elapsedMs }
        val maxElapsed = series.points.maxOf { it.elapsedMs }
        val elapsedRange = (maxElapsed - minElapsed).takeIf { it > 0L } ?: 1L

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
        ) {
            drawLine(
                color = Color(0xFFE0E0E0),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 1f,
            )

            repeat(valueCount.coerceAtMost(axisColors.size)) { valueIndex ->
                val path = Path()
                var hasPoint = false
                series.points.forEach { point ->
                    val value = point.values.getOrNull(valueIndex) ?: return@forEach
                    val x = ((point.elapsedMs - minElapsed).toFloat() / elapsedRange) * size.width
                    val y = size.height - ((value - minValue) / range) * size.height
                    if (!hasPoint) {
                        path.moveTo(x, y)
                        hasPoint = true
                    } else {
                        path.lineTo(x, y)
                    }
                }
                drawPath(
                    path = path,
                    color = axisColors[valueIndex],
                    style = Stroke(width = 3f, cap = StrokeCap.Round),
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            series.sensor.valueLabels.take(valueCount).forEachIndexed { index, label ->
                Text(
                    text = label,
                    color = axisColors[index],
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}
