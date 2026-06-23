package com.cory.gyroscope2sitting.domain

import com.cory.gyroscope2sitting.data.SensorCsvCodec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SedentaryRuleEngineTest {
    @Test
    fun replayIdleNoContactRecordingBecomesStationaryUncertain() {
        val snapshots = replayRecording("sensor-recording-1782135676902.csv")

        assertTrue(snapshots.isNotEmpty())
        assertEquals(
            SedentaryState.STATIONARY_UNCERTAIN,
            snapshots.last().state,
        )
        assertTrue(snapshots.any { it.observation == MotionObservation.STABLE_STILL })
        assertTrue(snapshots.any { it.event == SedentaryEvent.STILL_CONFIRMED })
        assertFalse(snapshots.any { it.event == SedentaryEvent.DESK_ACTIVE_CONFIRMED })
    }

    @Test
    fun replayComputerOperationRecordingsBecomeDeskActive() {
        val first = replayRecording("sensor-recording-1782135515933.csv")
        val second = replayRecording("sensor-recording-1782135576828.csv")

        assertEquals(SedentaryState.DESK_ACTIVE, first.last().state)
        assertEquals(SedentaryState.DESK_ACTIVE, second.last().state)
        assertTrue(first.any { it.observation == MotionObservation.STABLE_MICRO_VIBRATION })
        assertTrue(second.any { it.event == SedentaryEvent.DESK_ACTIVE_CONFIRMED })
    }

    @Test
    fun reducerMovesEligibleStatesThroughMotionHandUseAndActivityLoss() {
        assertEquals(
            SedentaryState.MOVING,
            SedentaryStateReducer.transition(
                SedentaryState.DESK_ACTIVE,
                SedentaryEvent.MOTION_CONFIRMED,
            ),
        )
        assertEquals(
            SedentaryState.HAND_USE_UNCERTAIN,
            SedentaryStateReducer.transition(
                SedentaryState.DESK_ACTIVE,
                SedentaryEvent.HAND_USE_CONFIRMED,
            ),
        )
        assertEquals(
            SedentaryState.STATIONARY_UNCERTAIN,
            SedentaryStateReducer.transition(
                SedentaryState.DESK_ACTIVE,
                SedentaryEvent.ACTIVITY_LOST,
            ),
        )
    }

    @Test
    fun defaultConfigUsesTunableV1WindowAndAggregationCounts() {
        val config = SedentaryRuleConfig.default()

        assertEquals(2_000L, config.shortWindowMs)
        assertEquals(6, config.aggregationWindows)
        assertEquals(4, config.deskActiveRequiredWindows)
        assertEquals(5, config.stillRequiredWindows)
        assertEquals(3, config.motionRequiredWindows)
        assertEquals(4, config.motionAggregationWindows)
        assertEquals(1.0f, config.deskActiveWeight)
        assertEquals(0.2f, config.stationaryUncertainWeight)
        assertEquals(0.0f, config.handUseWeight)
    }

    @Test
    fun magnetometerOnlySamplesDoNotDriveClassification() {
        val engine = SedentaryRuleEngine()
        val samples = trimmedRecording("sensor-recording-1782135676902.csv")
            .filter { it.sensor == SupportedSensor.MAGNETIC_FIELD }

        val snapshots = samples.mapNotNull(engine::accept)

        assertTrue(snapshots.isEmpty())
        assertNotNull(engine.latestSnapshot)
        assertEquals(MotionObservation.UNCLEAR, engine.latestSnapshot?.observation)
        assertEquals(SedentaryState.UNKNOWN, engine.latestSnapshot?.state)
    }

    private fun replayRecording(fileName: String): List<MotionRuleSnapshot> {
        val engine = SedentaryRuleEngine()
        return trimmedRecording(fileName).mapNotNull(engine::accept)
    }

    private fun trimmedRecording(fileName: String): List<SensorSample> {
        val csv = recordingFile(fileName).readText()
        val samples = SensorCsvCodec.decode(csv).getOrThrow()
            .filter {
                it.sensor == SupportedSensor.ACCELEROMETER ||
                    it.sensor == SupportedSensor.GYROSCOPE ||
                    it.sensor == SupportedSensor.MAGNETIC_FIELD
            }
        val maxElapsedMs = samples.maxOf { it.elapsedMs }
        return samples
            .filter { it.elapsedMs in 3_000..(maxElapsedMs - 3_000) }
            .sortedWith(compareBy<SensorSample> { it.elapsedMs }.thenBy { it.sensor.csvType })
    }

    private fun recordingFile(fileName: String): File {
        val path = "artifacts/recordings/$fileName"
        val candidates = listOf(File(path), File("../$path"))
        return candidates.firstOrNull { it.isFile }
            ?: error("Missing recording fixture: $path")
    }
}
