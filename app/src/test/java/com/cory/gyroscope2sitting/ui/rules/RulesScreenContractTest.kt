package com.cory.gyroscope2sitting.ui.rules

import com.cory.gyroscope2sitting.domain.MotionFeatureSnapshot
import com.cory.gyroscope2sitting.domain.MotionObservation
import com.cory.gyroscope2sitting.domain.MotionRuleSnapshot
import com.cory.gyroscope2sitting.domain.SedentaryEvent
import com.cory.gyroscope2sitting.domain.SedentaryState
import com.cory.gyroscope2sitting.ui.SensorAppMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesScreenContractTest {
    @Test
    fun appModesExposeRulesBetweenLiveAndReplay() {
        assertEquals(
            listOf("Live", "Rules", "Replay"),
            SensorAppMode.entries.map { it.label },
        )
    }

    @Test
    fun formatterExposesRuleSnapshotValuesForDisplay() {
        val snapshot = MotionRuleSnapshot(
            features = MotionFeatureSnapshot(
                windowStartMs = 1_000,
                windowEndMs = 3_000,
                windowDurationMs = 2_000,
                sampleCount = 100,
                accelerometerSampleCount = 50,
                gyroscopeSampleCount = 50,
                accelMagnitudeMean = 9.81f,
                accelMagnitudeStd = 0.0123f,
                accelMagnitudeZeroCrossings = 6,
                gyroRms = 0.0017f,
            ),
            observation = MotionObservation.STABLE_MICRO_VIBRATION,
            event = SedentaryEvent.DESK_ACTIVE_CONFIRMED,
            state = SedentaryState.DESK_ACTIVE,
            stateChangedAtMs = 2_500,
            accumulationWeight = 1.0f,
        )

        val rows = RulesDisplayFormatter.snapshotRows(snapshot, nowElapsedMs = 4_000)

        assertTrue(rows.any { it.label == "State" && it.value == "DESK_ACTIVE" })
        assertTrue(rows.any { it.label == "Observation" && it.value == "STABLE_MICRO_VIBRATION" })
        assertTrue(rows.any { it.label == "Event" && it.value == "DESK_ACTIVE_CONFIRMED" })
        assertTrue(rows.any { it.label == "Window" && it.value.contains("2000 ms") })
        assertTrue(rows.any { it.label == "Accel std" && it.value.contains("0.0123") })
        assertTrue(rows.any { it.label == "Gyro RMS" && it.value.contains("0.0017") })
        assertTrue(rows.any { it.label == "State age" && it.value == "1500 ms" })
    }
}
