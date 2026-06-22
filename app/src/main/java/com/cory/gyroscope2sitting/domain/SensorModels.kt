package com.cory.gyroscope2sitting.domain

import android.hardware.Sensor

enum class SupportedSensor(
    val androidType: Int,
    val csvType: String,
    val displayName: String,
    val valueLabels: List<String>,
) {
    ACCELEROMETER(
        androidType = Sensor.TYPE_ACCELEROMETER,
        csvType = "accelerometer",
        displayName = "Accelerometer",
        valueLabels = listOf("X", "Y", "Z"),
    ),
    GYROSCOPE(
        androidType = Sensor.TYPE_GYROSCOPE,
        csvType = "gyroscope",
        displayName = "Gyroscope",
        valueLabels = listOf("X", "Y", "Z"),
    ),
    MAGNETIC_FIELD(
        androidType = Sensor.TYPE_MAGNETIC_FIELD,
        csvType = "magnetic_field",
        displayName = "Magnetic Field",
        valueLabels = listOf("X", "Y", "Z"),
    ),
    ROTATION_VECTOR(
        androidType = Sensor.TYPE_ROTATION_VECTOR,
        csvType = "rotation_vector",
        displayName = "Rotation Vector",
        valueLabels = listOf("X", "Y", "Z", "W"),
    );

    companion object {
        fun fromCsvType(csvType: String): SupportedSensor? =
            entries.firstOrNull { it.csvType == csvType }

        fun fromAndroidType(androidType: Int): SupportedSensor? =
            entries.firstOrNull { it.androidType == androidType }
    }
}

data class SensorSample(
    val recordingId: String,
    val elapsedMs: Long,
    val eventTimestampNs: Long,
    val sensor: SupportedSensor,
    val sensorName: String,
    val accuracy: Int,
    val values: List<Float>,
) {
    init {
        require(values.size <= 4) {
            "Sensor sample for ${sensor.csvType} has more than 4 values"
        }
    }
}

data class SensorAvailability(
    val sensor: SupportedSensor,
    val available: Boolean,
    val sensorName: String? = null,
    val error: String? = null,
)

data class RecordingState(
    val isRecording: Boolean = false,
    val recordingId: String? = null,
    val firstEventTimestampNs: Long? = null,
    val samples: List<SensorSample> = emptyList(),
)

object RecordingReducer {
    fun start(state: RecordingState, recordingId: String): RecordingState =
        state.copy(
            isRecording = true,
            recordingId = recordingId,
            firstEventTimestampNs = null,
            samples = emptyList(),
        )

    fun stop(state: RecordingState): RecordingState =
        state.copy(isRecording = false)

    fun record(state: RecordingState, liveSample: SensorSample): RecordingState {
        if (!state.isRecording) return state

        val recordingId = requireNotNull(state.recordingId) {
            "Recording state is active without a recording id"
        }
        val firstTimestamp = state.firstEventTimestampNs ?: liveSample.eventTimestampNs
        val rebasedSample = liveSample.copy(
            recordingId = recordingId,
            elapsedMs = (liveSample.eventTimestampNs - firstTimestamp) / 1_000_000,
        )

        return state.copy(
            firstEventTimestampNs = firstTimestamp,
            samples = state.samples + rebasedSample,
        )
    }
}
