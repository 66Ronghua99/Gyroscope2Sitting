package com.cory.gyroscope2sitting.ui.live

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cory.gyroscope2sitting.data.SensorChartSeries
import com.cory.gyroscope2sitting.domain.RecordingState
import com.cory.gyroscope2sitting.domain.SensorAvailability
import com.cory.gyroscope2sitting.domain.SensorSample
import com.cory.gyroscope2sitting.domain.SupportedSensor
import com.cory.gyroscope2sitting.ui.components.SensorChart
import java.util.Locale

@Composable
fun LiveScreen(
    sensorStates: Map<SupportedSensor, SensorAvailability>,
    chartSeries: List<SensorChartSeries>,
    latestSamples: Map<SupportedSensor, SensorSample>,
    frequencyHz: Map<SupportedSensor, Float>,
    recordingState: RecordingState,
    errorMessage: String?,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onExportCsv: () -> Unit,
    onOpenReplay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (recordingState.isRecording) {
                Button(onClick = onStopRecording) {
                    Text("Stop")
                }
            } else {
                Button(onClick = onStartRecording) {
                    Text("Record")
                }
            }
            OutlinedButton(
                onClick = onExportCsv,
                enabled = recordingState.samples.isNotEmpty(),
            ) {
                Text("Export CSV")
            }
            OutlinedButton(onClick = onOpenReplay) {
                Text("Open CSV")
            }
        }

        Text(
            text = if (recordingState.isRecording) {
                "Recording ${recordingState.samples.size} events"
            } else {
                "Captured ${recordingState.samples.size} events"
            },
            style = MaterialTheme.typography.bodyMedium,
        )

        errorMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(chartSeries, key = { it.sensor.csvType }) { series ->
                SensorCard(
                    series = series,
                    availability = sensorStates[series.sensor],
                    latestSample = latestSamples[series.sensor],
                    frequencyHz = frequencyHz[series.sensor],
                )
            }
        }
    }
}

@Composable
private fun SensorCard(
    series: SensorChartSeries,
    availability: SensorAvailability?,
    latestSample: SensorSample?,
    frequencyHz: Float?,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(series.sensor.displayName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        availability?.sensorName ?: "Unavailable",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text(
                    text = frequencyHz?.let { String.format(Locale.US, "%.1f Hz", it) } ?: "-- Hz",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            availability?.error?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            if (availability?.available == false) {
                Text("Sensor unavailable", style = MaterialTheme.typography.bodyMedium)
            }

            SensorChart(series = series)

            latestSample?.let { sample ->
                Text(
                    text = "t=${sample.elapsedMs} ms  values=${sample.values.joinToString(prefix = "[", postfix = "]")}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
