package com.cory.gyroscope2sitting.ui.rules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cory.gyroscope2sitting.domain.MotionRuleSnapshot
import com.cory.gyroscope2sitting.domain.SensorSample
import com.cory.gyroscope2sitting.domain.SupportedSensor
import java.util.Locale

@Composable
fun RulesScreen(
    latestSamples: Map<SupportedSensor, SensorSample>,
    frequencyHz: Map<SupportedSensor, Float>,
    ruleSnapshot: MotionRuleSnapshot?,
    nowElapsedMs: Long,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            MotionSamplesCard(
                latestSamples = latestSamples,
                frequencyHz = frequencyHz,
            )
        }
        item {
            RuleSnapshotCard(
                ruleSnapshot = ruleSnapshot,
                nowElapsedMs = nowElapsedMs,
            )
        }
    }
}

@Composable
private fun MotionSamplesCard(
    latestSamples: Map<SupportedSensor, SensorSample>,
    frequencyHz: Map<SupportedSensor, Float>,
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
            Text("Live samples", style = MaterialTheme.typography.titleMedium)
            listOf(SupportedSensor.ACCELEROMETER, SupportedSensor.GYROSCOPE).forEach { sensor ->
                val sample = latestSamples[sensor]
                val frequency = frequencyHz[sensor]
                KeyValueRow(
                    label = sensor.displayName,
                    value = buildString {
                        append(sample?.values?.formatValues() ?: "--")
                        append("  ")
                        append(frequency?.let { String.format(Locale.US, "%.1f Hz", it) } ?: "-- Hz")
                    },
                )
            }
        }
    }
}

@Composable
private fun RuleSnapshotCard(
    ruleSnapshot: MotionRuleSnapshot?,
    nowElapsedMs: Long,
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
            Text("Rule state", style = MaterialTheme.typography.titleMedium)
            RulesDisplayFormatter.snapshotRows(ruleSnapshot, nowElapsedMs).forEach { row ->
                KeyValueRow(label = row.label, value = row.value)
            }
        }
    }
}

@Composable
private fun KeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

data class RulesDisplayRow(
    val label: String,
    val value: String,
)

object RulesDisplayFormatter {
    fun snapshotRows(
        snapshot: MotionRuleSnapshot?,
        nowElapsedMs: Long,
    ): List<RulesDisplayRow> {
        if (snapshot == null) {
            return listOf(RulesDisplayRow("State", "UNKNOWN"))
        }
        val features = snapshot.features
        return listOf(
            RulesDisplayRow("State", snapshot.state.name),
            RulesDisplayRow("Observation", snapshot.observation.name),
            RulesDisplayRow("Event", snapshot.event.name),
            RulesDisplayRow("Weight", formatFloat(snapshot.accumulationWeight)),
            RulesDisplayRow(
                "State age",
                "${(nowElapsedMs - snapshot.stateChangedAtMs).coerceAtLeast(0)} ms",
            ),
            RulesDisplayRow("Window", "${features.windowDurationMs} ms"),
            RulesDisplayRow(
                "Samples",
                "${features.accelerometerSampleCount} acc / ${features.gyroscopeSampleCount} gyro",
            ),
            RulesDisplayRow("Accel mean", formatFloat(features.accelMagnitudeMean)),
            RulesDisplayRow("Accel std", formatFloat(features.accelMagnitudeStd)),
            RulesDisplayRow("Accel crossings", features.accelMagnitudeZeroCrossings.toString()),
            RulesDisplayRow("Gyro RMS", formatFloat(features.gyroRms)),
            RulesDisplayRow("Reason", features.unclearReason ?: "--"),
        )
    }

    private fun formatFloat(value: Float): String =
        String.format(Locale.US, "%.4f", value)
}

private fun List<Float>.formatValues(): String =
    joinToString(prefix = "[", postfix = "]") { value ->
        String.format(Locale.US, "%.4f", value)
    }
