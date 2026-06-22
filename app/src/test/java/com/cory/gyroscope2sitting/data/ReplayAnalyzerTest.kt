package com.cory.gyroscope2sitting.data

import com.cory.gyroscope2sitting.domain.SensorSample
import com.cory.gyroscope2sitting.domain.SupportedSensor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ReplayAnalyzerTest {
    @Test
    fun windowGroupsSamplesBySensorAndSortsPointsByElapsedTime() {
        val samples = listOf(
            sample(SupportedSensor.GYROSCOPE, elapsedMs = 30, values = listOf(3f, 0f, 0f)),
            sample(SupportedSensor.ACCELEROMETER, elapsedMs = 10, values = listOf(1f, 0f, 0f)),
            sample(SupportedSensor.GYROSCOPE, elapsedMs = 20, values = listOf(2f, 0f, 0f)),
        )

        val series = ReplayAnalyzer.window(samples, startMs = 0, durationMs = 40)

        assertEquals(listOf(SupportedSensor.ACCELEROMETER, SupportedSensor.GYROSCOPE), series.map { it.sensor })
        assertEquals(listOf(10L), series[0].points.map { it.elapsedMs })
        assertEquals(listOf(20L, 30L), series[1].points.map { it.elapsedMs })
    }

    @Test
    fun windowIncludesStartAndEndBounds() {
        val samples = listOf(
            sample(SupportedSensor.ACCELEROMETER, elapsedMs = 9),
            sample(SupportedSensor.ACCELEROMETER, elapsedMs = 10),
            sample(SupportedSensor.ACCELEROMETER, elapsedMs = 20),
            sample(SupportedSensor.ACCELEROMETER, elapsedMs = 21),
        )

        val series = ReplayAnalyzer.window(samples, startMs = 10, durationMs = 10)

        assertEquals(listOf(10L, 20L), series.single().points.map { it.elapsedMs })
    }

    @Test
    fun cursorValuesSelectNearestSampleAtOrBeforeCursorPerSensor() {
        val samples = listOf(
            sample(SupportedSensor.ACCELEROMETER, elapsedMs = 10, values = listOf(1f, 0f, 0f)),
            sample(SupportedSensor.ACCELEROMETER, elapsedMs = 30, values = listOf(3f, 0f, 0f)),
            sample(SupportedSensor.GYROSCOPE, elapsedMs = 15, values = listOf(15f, 0f, 0f)),
            sample(SupportedSensor.GYROSCOPE, elapsedMs = 40, values = listOf(40f, 0f, 0f)),
        )

        val cursor = ReplayAnalyzer.cursorValues(samples, cursorMs = 35)

        assertEquals(30L, cursor.getValue(SupportedSensor.ACCELEROMETER).elapsedMs)
        assertEquals(15L, cursor.getValue(SupportedSensor.GYROSCOPE).elapsedMs)
    }

    @Test
    fun cursorValuesIgnoreFutureOnlySensorStreams() {
        val samples = listOf(
            sample(SupportedSensor.ACCELEROMETER, elapsedMs = 50),
        )

        val cursor = ReplayAnalyzer.cursorValues(samples, cursorMs = 10)

        assertFalse(cursor.containsKey(SupportedSensor.ACCELEROMETER))
    }

    private fun sample(
        sensor: SupportedSensor,
        elapsedMs: Long,
        values: List<Float> = listOf(1f, 2f, 3f),
    ): SensorSample = SensorSample(
        recordingId = "rec-1",
        elapsedMs = elapsedMs,
        eventTimestampNs = elapsedMs * 1_000_000,
        sensor = sensor,
        sensorName = sensor.displayName,
        accuracy = 3,
        values = values,
    )
}
