package com.cory.gyroscope2sitting.ui.replay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cory.gyroscope2sitting.data.ChartPoint
import com.cory.gyroscope2sitting.data.ReplayAnalyzer
import com.cory.gyroscope2sitting.data.SensorChartSeries
import com.cory.gyroscope2sitting.domain.SensorSample
import com.cory.gyroscope2sitting.domain.SupportedSensor
import com.cory.gyroscope2sitting.ui.components.SensorChart

@Composable
fun ReplayScreen(
    samples: List<SensorSample>,
    errorMessage: String?,
    onOpenCsv: () -> Unit,
    onBackLive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var windowStart by remember(samples) { mutableFloatStateOf(0f) }
    var cursorMs by remember(samples) { mutableFloatStateOf(0f) }
    val durationMs = samples.maxOfOrNull { it.elapsedMs } ?: 0L
    val windowDurationMs = durationMs.coerceAtMost(10_000L).coerceAtLeast(1L)
    val maxWindowStart = (durationMs - windowDurationMs).coerceAtLeast(0L).toFloat()

    LaunchedEffect(samples) {
        windowStart = 0f
        cursorMs = 0f
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onOpenCsv) {
                Text("Open CSV")
            }
            OutlinedButton(onClick = onBackLive) {
                Text("Live")
            }
        }

        errorMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        if (samples.isEmpty()) {
            Text("No replay file loaded", style = MaterialTheme.typography.bodyMedium)
            return@Column
        }

        Text(
            text = "Loaded ${samples.size} events over $durationMs ms",
            style = MaterialTheme.typography.bodyMedium,
        )

        Text("Window start: ${windowStart.toLong()} ms")
        Slider(
            value = windowStart.coerceIn(0f, maxWindowStart),
            onValueChange = { windowStart = it },
            valueRange = 0f..maxWindowStart.coerceAtLeast(1f),
            enabled = maxWindowStart > 0f,
        )

        Text("Cursor: ${cursorMs.toLong()} ms")
        Slider(
            value = cursorMs.coerceIn(0f, durationMs.toFloat()),
            onValueChange = { cursorMs = it },
            valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
            enabled = durationMs > 0,
        )

        val windowSeries = ReplayAnalyzer
            .window(samples, windowStart.toLong(), windowDurationMs)
            .withEmptySupportedSensors()
        val cursorValues = ReplayAnalyzer.cursorValues(samples, cursorMs.toLong())

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(windowSeries, key = { it.sensor.csvType }) { series ->
                ReplaySensorCard(
                    series = series,
                    cursorSample = cursorValues[series.sensor],
                )
            }
        }
    }
}

@Composable
private fun ReplaySensorCard(
    series: SensorChartSeries,
    cursorSample: SensorSample?,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(series.sensor.displayName, style = MaterialTheme.typography.titleMedium)
            SensorChart(series = series)
            Text(
                text = cursorSample?.let { sample ->
                    "cursor sample t=${sample.elapsedMs} ms  values=${sample.values.joinToString(prefix = "[", postfix = "]")}"
                } ?: "No sample at or before cursor",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private fun List<SensorChartSeries>.withEmptySupportedSensors(): List<SensorChartSeries> {
    val bySensor = associateBy { it.sensor }
    return SupportedSensor.entries.map { sensor ->
        bySensor[sensor] ?: SensorChartSeries(sensor = sensor, points = emptyList<ChartPoint>())
    }
}
