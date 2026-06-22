package com.cory.gyroscope2sitting.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingReducerTest {
    @Test
    fun startRecordingCreatesEmptyActiveState() {
        val state = RecordingReducer.start(RecordingState(), recordingId = "rec-1")

        assertTrue(state.isRecording)
        assertEquals("rec-1", state.recordingId)
        assertEquals(emptyList<SensorSample>(), state.samples)
    }

    @Test
    fun recordIgnoresSamplesWhenNotRecording() {
        val state = RecordingReducer.record(RecordingState(), liveSample(timestampNs = 10_000_000))

        assertEquals(emptyList<SensorSample>(), state.samples)
    }

    @Test
    fun recordRebasesElapsedTimeToFirstRecordedEvent() {
        val active = RecordingReducer.start(RecordingState(), recordingId = "rec-1")

        val afterFirst = RecordingReducer.record(active, liveSample(timestampNs = 100_000_000))
        val afterSecond = RecordingReducer.record(afterFirst, liveSample(timestampNs = 125_000_000))

        assertEquals(listOf(0L, 25L), afterSecond.samples.map { it.elapsedMs })
        assertEquals(listOf("rec-1", "rec-1"), afterSecond.samples.map { it.recordingId })
    }

    @Test
    fun stopRecordingKeepsCapturedSamplesButDisablesRecording() {
        val active = RecordingReducer.start(RecordingState(), recordingId = "rec-1")
        val withSample = RecordingReducer.record(active, liveSample(timestampNs = 100_000_000))

        val stopped = RecordingReducer.stop(withSample)

        assertFalse(stopped.isRecording)
        assertEquals(1, stopped.samples.size)
    }

    private fun liveSample(timestampNs: Long): SensorSample = SensorSample(
        recordingId = "live",
        elapsedMs = 0,
        eventTimestampNs = timestampNs,
        sensor = SupportedSensor.ACCELEROMETER,
        sensorName = "Accelerometer",
        accuracy = 3,
        values = listOf(1f, 2f, 3f),
    )
}
