package com.cory.gyroscope2sitting.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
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
import com.cory.gyroscope2sitting.data.SensorCsvCodec
import com.cory.gyroscope2sitting.domain.RecordingReducer
import com.cory.gyroscope2sitting.domain.RecordingState
import com.cory.gyroscope2sitting.domain.SensorSample
import com.cory.gyroscope2sitting.domain.SedentaryRuleEngine
import com.cory.gyroscope2sitting.domain.SupportedSensor
import com.cory.gyroscope2sitting.sensors.AndroidSensorRepository
import com.cory.gyroscope2sitting.ui.live.LiveScreen
import com.cory.gyroscope2sitting.ui.replay.ReplayScreen
import com.cory.gyroscope2sitting.ui.rules.RulesScreen

@Composable
fun SensorApp(
    importedCsv: String? = null,
    externalErrorMessage: String? = null,
    onImportedCsvConsumed: () -> Unit = {},
    onOpenReplay: () -> Unit = {},
    onExportCsv: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val repository = remember {
        AndroidSensorRepository(context.applicationContext)
    }
    val ruleEngine = remember { SedentaryRuleEngine() }
    val sensorStates by repository.sensorStates().collectAsStateWithLifecycle()
    var liveSamples by remember { mutableStateOf(emptyList<SensorSample>()) }
    var replaySamples by remember { mutableStateOf(emptyList<SensorSample>()) }
    var recordingState by remember { mutableStateOf(RecordingState()) }
    var latestRuleSnapshot by remember { mutableStateOf(ruleEngine.latestSnapshot) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var appMode by remember { mutableStateOf(SensorAppMode.Live) }

    DisposableEffect(repository) {
        repository.start()
        onDispose { repository.stop() }
    }

    LaunchedEffect(repository) {
        repository.samples().collect { sample ->
            liveSamples = (liveSamples + sample).takeLast(MaxLiveSamples)
            recordingState = RecordingReducer.record(recordingState, sample)
            latestRuleSnapshot = ruleEngine.accept(sample) ?: ruleEngine.latestSnapshot
        }
    }

    LaunchedEffect(importedCsv) {
        val csv = importedCsv ?: return@LaunchedEffect
        SensorCsvCodec.decode(csv)
            .onSuccess { samples ->
                replaySamples = samples
                appMode = SensorAppMode.Replay
                errorMessage = null
            }
            .onFailure { throwable ->
                errorMessage = throwable.message ?: "CSV import failed"
            }
        onImportedCsvConsumed()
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
                ModeSwitch(
                    appMode = appMode,
                    onLive = { appMode = SensorAppMode.Live },
                    onRules = { appMode = SensorAppMode.Rules },
                    onReplay = { appMode = SensorAppMode.Replay },
                )
                when (appMode) {
                    SensorAppMode.Live -> LiveScreen(
                        sensorStates = sensorStates,
                        chartSeries = liveSamples.toChartSeries(),
                        latestSamples = liveSamples.latestSamples(),
                        frequencyHz = liveSamples.estimateFrequencyHz(),
                        recordingState = recordingState,
                        errorMessage = errorMessage ?: externalErrorMessage,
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
                                onExportCsv(SensorCsvCodec.encode(recordingState.samples))
                                null
                            }
                        },
                        onOpenReplay = onOpenReplay,
                    )
                    SensorAppMode.Rules -> RulesScreen(
                        latestSamples = liveSamples.latestSamples(),
                        frequencyHz = liveSamples.estimateFrequencyHz(),
                        ruleSnapshot = latestRuleSnapshot,
                        nowElapsedMs = liveSamples.maxOfOrNull { it.elapsedMs } ?: 0L,
                    )
                    SensorAppMode.Replay -> ReplayScreen(
                        samples = replaySamples,
                        errorMessage = errorMessage ?: externalErrorMessage,
                        onOpenCsv = onOpenReplay,
                        onBackLive = { appMode = SensorAppMode.Live },
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeSwitch(
    appMode: SensorAppMode,
    onLive: () -> Unit,
    onRules: () -> Unit,
    onReplay: () -> Unit,
) {
    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (appMode == SensorAppMode.Live) {
            Button(onClick = onLive) { Text(SensorAppMode.Live.label) }
        } else {
            OutlinedButton(onClick = onLive) { Text(SensorAppMode.Live.label) }
        }
        if (appMode == SensorAppMode.Rules) {
            Button(onClick = onRules) { Text(SensorAppMode.Rules.label) }
        } else {
            OutlinedButton(onClick = onRules) { Text(SensorAppMode.Rules.label) }
        }
        if (appMode == SensorAppMode.Replay) {
            Button(onClick = onReplay) { Text(SensorAppMode.Replay.label) }
        } else {
            OutlinedButton(onClick = onReplay) { Text(SensorAppMode.Replay.label) }
        }
    }
}

enum class SensorAppMode(val label: String) {
    Live("Live"),
    Rules("Rules"),
    Replay("Replay"),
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
