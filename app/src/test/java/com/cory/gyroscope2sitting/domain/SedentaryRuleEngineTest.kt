package com.cory.gyroscope2sitting.domain

import com.cory.gyroscope2sitting.data.SensorCsvCodec
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SedentaryRuleEngineTest {
    @Test
    fun replayIdleNoContactRecordingBecomesStationaryUncertain() {
        val snapshots = replayRecording("sensor-recording-deskstill-1782135676902.csv")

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
        val first = replayRecording("sensor-recording-activedesk-1782135515933.csv")
        val second = replayRecording("sensor-recording-activedesk-1782135576828.csv")
        val third = replayRecording("sensor-recording-activedesk-1782214949906.csv")

        assertEquals(SedentaryState.DESK_ACTIVE, first.last().state)
        assertEquals(SedentaryState.DESK_ACTIVE, second.last().state)
        assertEquals(SedentaryState.DESK_ACTIVE, third.last().state)
        assertTrue(first.any { it.observation == MotionObservation.STABLE_MICRO_VIBRATION })
        assertTrue(second.any { it.event == SedentaryEvent.DESK_ACTIVE_CONFIRMED })
        assertTrue(third.any { it.event == SedentaryEvent.DESK_ACTIVE_CONFIRMED })
    }

    @Test
    fun replayWalkRecordingsBecomeMoving() {
        val pocketCarry = replayRecording("sensor-recording-walk-1782215008415.csv")
        val handCarry = replayRecording("sensor-recording-walk-1782215045259.csv")

        assertEquals(SedentaryState.MOVING, pocketCarry.last().state)
        assertEquals(SedentaryState.MOVING, handCarry.last().state)
        assertTrue(pocketCarry.all { it.observation == MotionObservation.MOVING_PERIODIC })
        assertTrue(handCarry.all { it.observation == MotionObservation.MOVING_PERIODIC })
        assertTrue(pocketCarry.any { it.event == SedentaryEvent.MOTION_CONFIRMED })
        assertTrue(handCarry.any { it.event == SedentaryEvent.MOTION_CONFIRMED })
    }

    @Test
    fun replayHandUseRecordingsBecomeHandUseUncertainWithoutBreak() {
        val first = replayRecording("sensor-recording-handuse-1782203808251.csv")
        val second = replayRecording("sensor-recording-handuse-1782203927736.csv")

        assertEquals(SedentaryState.HAND_USE_UNCERTAIN, first.last().state)
        assertEquals(SedentaryState.HAND_USE_UNCERTAIN, second.last().state)
        assertTrue(first.any { it.observation == MotionObservation.MOVING_IRREGULAR })
        assertTrue(second.any { it.observation == MotionObservation.MOVING_IRREGULAR })
        assertTrue(first.any { it.event == SedentaryEvent.HAND_USE_CONFIRMED })
        assertTrue(second.any { it.event == SedentaryEvent.HAND_USE_CONFIRMED })
        assertFalse(first.any { it.event == SedentaryEvent.BREAK_CONFIRMED })
        assertFalse(second.any { it.event == SedentaryEvent.BREAK_CONFIRMED })
    }

    @Test
    fun replayPocketSitRecordingDoesNotBecomeDeskActive() {
        val snapshots = replayRecording("sensor-recording-pocketsit-1782215349737.csv")

        assertTrue(snapshots.isNotEmpty())
        assertFalse(snapshots.any { it.event == SedentaryEvent.DESK_ACTIVE_CONFIRMED })
        assertFalse(snapshots.last().state == SedentaryState.DESK_ACTIVE)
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
        assertEquals(0.004f, config.stableGyroRmsMax)
        assertEquals(1.5f, config.movingAccelStdMin)
        assertEquals(0.7f, config.movingGyroRmsMin)
        assertEquals(1.0f, config.deskActiveWeight)
        assertEquals(0.2f, config.stationaryUncertainWeight)
        assertEquals(0.0f, config.handUseWeight)
    }

    @Test
    fun magnetometerOnlySamplesDoNotDriveClassification() {
        val engine = SedentaryRuleEngine()
        val samples = trimmedRecording("sensor-recording-deskstill-1782135676902.csv")
            .filter { it.sensor == SupportedSensor.MAGNETIC_FIELD }

        val snapshots = samples.mapNotNull(engine::accept)

        assertTrue(snapshots.isEmpty())
        assertNotNull(engine.latestSnapshot)
        assertEquals(MotionObservation.UNCLEAR, engine.latestSnapshot?.observation)
        assertEquals(SedentaryState.UNKNOWN, engine.latestSnapshot?.state)
    }

    @Test
    fun rotationVectorOnlySamplesDoNotDriveClassification() {
        val engine = SedentaryRuleEngine()
        val samples = listOf(
            motionSample(0, SupportedSensor.ROTATION_VECTOR, listOf(0f, 0f, 0f, 1f)),
            motionSample(2_000, SupportedSensor.ROTATION_VECTOR, listOf(0f, 0f, 0f, 1f)),
        )

        val snapshots = samples.mapNotNull(engine::accept)

        assertTrue(snapshots.isEmpty())
        assertEquals(MotionObservation.UNCLEAR, engine.latestSnapshot?.observation)
        assertEquals(SedentaryState.UNKNOWN, engine.latestSnapshot?.state)
    }

    @Test
    fun completedWindowReportsDurationPeriodicProxyAndTrueGyroscopeRms() {
        val snapshot = completeWindow(
            accelerometerMagnitudes = List(25) { 9.81f },
            gyroscopeMagnitudes = List(25) { 0.01f },
        )

        assertEquals(2_000L, snapshot.features.windowDurationMs)
        assertEquals(0, snapshot.features.accelMagnitudeZeroCrossings)
        assertClose(0.01f, snapshot.features.gyroRms)
    }

    @Test
    fun insufficientSamplesProduceUnclearObservationWithDebugReason() {
        val engine = SedentaryRuleEngine()
        engine.accept(motionSample(0, SupportedSensor.ACCELEROMETER, valuesFromMagnitude(9.81f)))
        engine.accept(motionSample(0, SupportedSensor.GYROSCOPE, valuesFromMagnitude(0.001f)))

        val snapshot = engine.accept(
            motionSample(2_000, SupportedSensor.ACCELEROMETER, valuesFromMagnitude(9.81f)),
        )

        assertNotNull(snapshot)
        assertEquals(MotionObservation.UNCLEAR, snapshot?.observation)
        assertTrue(snapshot?.features?.unclearReason.orEmpty().contains("insufficient"))
    }

    @Test
    fun nonMonotonicElapsedTimeProducesExplicitDebugReason() {
        val engine = SedentaryRuleEngine()
        engine.accept(motionSample(100, SupportedSensor.ACCELEROMETER, valuesFromMagnitude(9.81f)))

        engine.accept(motionSample(90, SupportedSensor.GYROSCOPE, valuesFromMagnitude(0.001f)))

        assertEquals(MotionObservation.UNCLEAR, engine.latestSnapshot?.observation)
        assertTrue(engine.latestSnapshot?.features?.unclearReason.orEmpty().contains("backwards"))
    }

    @Test
    fun oneRealMicroVibrationWindowCannotConfirmDeskActive() {
        val engine = SedentaryRuleEngine()
        val firstSnapshot = trimmedRecording("sensor-recording-activedesk-1782135515933.csv")
            .asSequence()
            .mapNotNull(engine::accept)
            .first()

        assertEquals(MotionObservation.STABLE_MICRO_VIBRATION, firstSnapshot.observation)
        assertFalse(firstSnapshot.event == SedentaryEvent.DESK_ACTIVE_CONFIRMED)
    }

    @Test
    fun highEnergyNonPeriodicMovementDoesNotEmitBreakConfirmed() {
        val engine = SedentaryRuleEngine()
        val snapshots = mutableListOf<MotionRuleSnapshot>()

        repeat(3) { window ->
            snapshots += completeWindow(
                engine = engine,
                startMs = window * 2_000L,
                accelerometerMagnitudes = List(25) { index -> 9.81f + index * 0.04f },
                gyroscopeMagnitudes = List(25) { 0.001f },
            )
        }

        assertTrue(snapshots.any { it.observation == MotionObservation.MOVING_IRREGULAR })
        assertFalse(snapshots.any { it.event == SedentaryEvent.BREAK_CONFIRMED })
    }

    @Test
    fun coldStartHandUseWindowsBecomeHandUseUncertain() {
        val engine = SedentaryRuleEngine()
        val snapshots = mutableListOf<MotionRuleSnapshot>()

        repeat(3) { window ->
            snapshots += completeWindow(
                engine = engine,
                startMs = window * 2_000L,
                accelerometerMagnitudes = List(25) { index -> 9.81f + index * 0.04f },
                gyroscopeMagnitudes = List(25) { 0.001f },
            )
        }

        assertTrue(snapshots.any { it.event == SedentaryEvent.HAND_USE_CONFIRMED })
        assertEquals(SedentaryState.HAND_USE_UNCERTAIN, snapshots.last().state)
    }

    @Test
    fun deskActiveBecomesStationaryUncertainAfterActivityLossToStill() {
        val engine = SedentaryRuleEngine()
        val snapshots = mutableListOf<MotionRuleSnapshot>()

        repeat(4) { window ->
            snapshots += completeWindow(
                engine = engine,
                startMs = window * 2_000L,
                accelerometerMagnitudes = microVibrationMagnitudes(),
                gyroscopeMagnitudes = List(25) { 0.001f },
            )
        }

        assertEquals(SedentaryState.DESK_ACTIVE, snapshots.last().state)

        repeat(6) { window ->
            snapshots += completeWindow(
                engine = engine,
                startMs = (window + 4) * 2_000L,
                accelerometerMagnitudes = List(25) { 9.81f },
                gyroscopeMagnitudes = List(25) { 0.001f },
            )
        }

        assertTrue(snapshots.any { it.event == SedentaryEvent.ACTIVITY_LOST })
        assertEquals(SedentaryState.STATIONARY_UNCERTAIN, snapshots.last().state)
        assertEquals(0.2f, snapshots.last().accumulationWeight)
    }

    @Test
    fun reducerPreservesStateForTransitionsOutsideDeclaredTable() {
        assertEquals(
            SedentaryState.UNKNOWN,
            SedentaryStateReducer.transition(
                SedentaryState.UNKNOWN,
                SedentaryEvent.DESK_ACTIVE_CONFIRMED,
            ),
        )
        assertEquals(
            SedentaryState.UNKNOWN,
            SedentaryStateReducer.transition(
                SedentaryState.UNKNOWN,
                SedentaryEvent.STILL_CONFIRMED,
            ),
        )
    }

    private fun replayRecording(fileName: String): List<MotionRuleSnapshot> {
        val engine = SedentaryRuleEngine()
        return trimmedRecording(fileName).mapNotNull(engine::accept)
    }

    private fun completeWindow(
        accelerometerMagnitudes: List<Float>,
        gyroscopeMagnitudes: List<Float>,
    ): MotionRuleSnapshot = completeWindow(
        engine = SedentaryRuleEngine(),
        startMs = 0,
        accelerometerMagnitudes = accelerometerMagnitudes,
        gyroscopeMagnitudes = gyroscopeMagnitudes,
    )

    private fun completeWindow(
        engine: SedentaryRuleEngine,
        startMs: Long,
        accelerometerMagnitudes: List<Float>,
        gyroscopeMagnitudes: List<Float>,
    ): MotionRuleSnapshot {
        require(accelerometerMagnitudes.size == gyroscopeMagnitudes.size)
        accelerometerMagnitudes.indices.forEach { index ->
            val elapsedMs = startMs + index * 80L
            engine.accept(
                motionSample(
                    elapsedMs,
                    SupportedSensor.ACCELEROMETER,
                    valuesFromMagnitude(accelerometerMagnitudes[index]),
                ),
            )
            engine.accept(
                motionSample(
                    elapsedMs,
                    SupportedSensor.GYROSCOPE,
                    valuesFromMagnitude(gyroscopeMagnitudes[index]),
                ),
            )
        }
        return engine.accept(
            motionSample(
                startMs + 2_000,
                SupportedSensor.ACCELEROMETER,
                valuesFromMagnitude(accelerometerMagnitudes.last()),
            ),
        ) ?: error("Expected completed window")
    }

    private fun motionSample(
        elapsedMs: Long,
        sensor: SupportedSensor,
        values: List<Float>,
    ): SensorSample = SensorSample(
        recordingId = "unit",
        elapsedMs = elapsedMs,
        eventTimestampNs = elapsedMs * 1_000_000,
        sensor = sensor,
        sensorName = sensor.displayName,
        accuracy = 3,
        values = values,
    )

    private fun valuesFromMagnitude(magnitude: Float): List<Float> =
        listOf(magnitude, 0f, 0f)

    private fun microVibrationMagnitudes(): List<Float> =
        List(25) { index -> if (index % 2 == 0) 9.82f else 9.80f }

    private fun assertClose(expected: Float, actual: Float, tolerance: Float = 0.0001f) {
        assertTrue(
            "Expected $actual to be within $tolerance of $expected",
            abs(expected - actual) <= tolerance,
        )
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
