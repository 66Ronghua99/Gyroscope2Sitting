package com.cory.gyroscope2sitting.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cory.gyroscope2sitting.data.SensorChartSeries
import com.cory.gyroscope2sitting.domain.RecordingReducer
import com.cory.gyroscope2sitting.domain.RecordingState
import com.cory.gyroscope2sitting.domain.SensorSample
import com.cory.gyroscope2sitting.domain.SupportedSensor
import com.cory.gyroscope2sitting.sensors.AndroidSensorRepository
import com.cory.gyroscope2sitting.ui.live.LiveScreen
import java.util.Locale

@Composable
fun SensorApp(
    onOpenReplay: () -> Unit = {},
    onExportCsv: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val repository = remember {
        AndroidSensorRepository(context.applicationContext)
    }
    val sensorStates by repository.sensorStates().collectAsStateWithLifecycle()
    var liveSamples by remember { mutableStateOf(emptyList<SensorSample>()) }
    var recordingState by remember { mutableStateOf(RecordingState()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(repository) {
        repository.start()
        onDispose { repository.stop() }
    }

    LaunchedEffect(repository) {
        repository.samples().collect { sample ->
            liveSamples = (liveSamples + sample).takeLast(MaxLiveSamples)
            recordingState = RecordingReducer.record(recordingState, sample)
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Text("Gyroscope2Sitting", style = MaterialTheme.typography.headlineSmall)
                LiveScreen(
                    sensorStates = sensorStates,
                    chartSeries = liveSamples.toChartSeries(),
                    latestSamples = liveSamples.latestSamples(),
                    frequencyHz = liveSamples.estimateFrequencyHz(),
                    recordingState = recordingState,
                    errorMessage = errorMessage,
                    onStartRecording = {
                        errorMessage = null
                        recordingState = RecordingReducer.start(
                            recordingState,
                            recordingId = "recording-${System.currentTimeMillis()}",
                        )
                    },
                    onStopRecording = {
                        recordingState = RecordingReducer.stop(recordingState)
                    },
                    onExportCsv = {
                        errorMessage = if (recordingState.samples.isEmpty()) {
                            "No recorded samples to export"
                        } else {
                            onExportCsv(
                                com.cory.gyroscope2sitting.data.SensorCsvCodec.encode(
                                    recordingState.samples,
                                ),
                            )
                            null
                        }
                    },
                    onOpenReplay = onOpenReplay,
                )
            }
        }
    }
}

private const val MaxLiveSamples = 800

private fun List<SensorSample>.toChartSeries(): List<SensorChartSeries> =
    SupportedSensor.entries.map { sensor ->
        SensorChartSeries(
            sensor = sensor,
            points = filter { it.sensor == sensor }
                .map { sample ->
                    com.cory.gyroscope2sitting.data.ChartPoint(
                        elapsedMs = sample.elapsedMs,
                        values = sample.values,
                    )
                },
        )
    }

private fun List<SensorSample>.latestSamples(): Map<SupportedSensor, SensorSample> =
    groupBy { it.sensor }.mapValues { (_, samples) -> samples.maxBy { it.elapsedMs } }

private fun List<SensorSample>.estimateFrequencyHz(): Map<SupportedSensor, Float> =
    groupBy { it.sensor }.mapValuesNotNull { (_, samples) ->
        val tail = samples.takeLast(20)
        if (tail.size < 2) return@mapValuesNotNull null
        val elapsed = tail.last().elapsedMs - tail.first().elapsedMs
        if (elapsed <= 0) null else ((tail.size - 1) * 1000f) / elapsed
    }

private inline fun <K, V, R : Any> Map<K, V>.mapValuesNotNull(
    transform: (Map.Entry<K, V>) -> R?,
): Map<K, R> = mapNotNull { entry ->
    transform(entry)?.let { entry.key to it }
}.toMap()
