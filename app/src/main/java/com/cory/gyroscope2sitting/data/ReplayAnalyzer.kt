package com.cory.gyroscope2sitting.data

import com.cory.gyroscope2sitting.domain.SensorSample
import com.cory.gyroscope2sitting.domain.SupportedSensor

data class ChartPoint(
    val elapsedMs: Long,
    val values: List<Float>,
)

data class SensorChartSeries(
    val sensor: SupportedSensor,
    val points: List<ChartPoint>,
)

object ReplayAnalyzer {
    fun window(
        samples: List<SensorSample>,
        startMs: Long,
        durationMs: Long,
    ): List<SensorChartSeries> {
        val endMs = startMs + durationMs
        return samples
            .asSequence()
            .filter { it.elapsedMs in startMs..endMs }
            .sortedWith(compareBy<SensorSample> { it.sensor.ordinal }.thenBy { it.elapsedMs })
            .groupBy { it.sensor }
            .map { (sensor, sensorSamples) ->
                SensorChartSeries(
                    sensor = sensor,
                    points = sensorSamples.map { sample ->
                        ChartPoint(
                            elapsedMs = sample.elapsedMs,
                            values = sample.values,
                        )
                    },
                )
            }
    }

    fun cursorValues(
        samples: List<SensorSample>,
        cursorMs: Long,
    ): Map<SupportedSensor, SensorSample> =
        samples
            .asSequence()
            .filter { it.elapsedMs <= cursorMs }
            .groupBy { it.sensor }
            .mapValues { (_, sensorSamples) -> sensorSamples.maxBy { it.elapsedMs } }
}
