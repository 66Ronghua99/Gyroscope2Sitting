package com.cory.gyroscope2sitting.data

import com.cory.gyroscope2sitting.domain.SensorSample
import com.cory.gyroscope2sitting.domain.SupportedSensor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorCsvCodecTest {
    @Test
    fun encodeWritesRequiredHeaderInOrder() {
        val csv = SensorCsvCodec.encode(emptyList())

        assertEquals(
            "recording_id,elapsed_ms,event_timestamp_ns,sensor_type,sensor_name,accuracy,value_0,value_1,value_2,value_3\n",
            csv,
        )
    }

    @Test
    fun encodeLeavesFourthValueEmptyForThreeAxisSensor() {
        val csv = SensorCsvCodec.encode(
            listOf(
                SensorSample(
                    recordingId = "rec-1",
                    elapsedMs = 12,
                    eventTimestampNs = 9000,
                    sensor = SupportedSensor.ACCELEROMETER,
                    sensorName = "Accelerometer",
                    accuracy = 3,
                    values = listOf(1.5f, -2f, 0.25f),
                ),
            ),
        )

        assertEquals(
            """
            recording_id,elapsed_ms,event_timestamp_ns,sensor_type,sensor_name,accuracy,value_0,value_1,value_2,value_3
            rec-1,12,9000,accelerometer,Accelerometer,3,1.5,-2.0,0.25,

            """.trimIndent(),
            csv,
        )
    }

    @Test
    fun encodeWritesFourRotationVectorValues() {
        val csv = SensorCsvCodec.encode(
            listOf(
                SensorSample(
                    recordingId = "rec-1",
                    elapsedMs = 20,
                    eventTimestampNs = 12000,
                    sensor = SupportedSensor.ROTATION_VECTOR,
                    sensorName = "Rotation Vector",
                    accuracy = 2,
                    values = listOf(0.1f, 0.2f, 0.3f, 0.4f),
                ),
            ),
        )

        assertTrue(csv.contains("rec-1,20,12000,rotation_vector,Rotation Vector,2,0.1,0.2,0.3,0.4"))
    }

    @Test
    fun encodeFailsWhenSensorHasMoreThanFourValues() {
        val result = runCatching {
            SensorCsvCodec.encode(
                listOf(
                    SensorSample(
                        recordingId = "rec-1",
                        elapsedMs = 0,
                        eventTimestampNs = 1,
                        sensor = SupportedSensor.ROTATION_VECTOR,
                        sensorName = "Rotation Vector",
                        accuracy = 0,
                        values = listOf(1f, 2f, 3f, 4f, 5f),
                    ),
                ),
            )
        }

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("more than 4 values"))
    }

    @Test
    fun decodeReadsExportedRows() {
        val csv = """
            recording_id,elapsed_ms,event_timestamp_ns,sensor_type,sensor_name,accuracy,value_0,value_1,value_2,value_3
            rec-1,12,9000,gyroscope,Gyroscope,3,1.0,2.0,3.0,
            rec-1,20,12000,rotation_vector,Rotation Vector,2,0.1,0.2,0.3,0.4

        """.trimIndent()

        val samples = SensorCsvCodec.decode(csv).getOrThrow()

        assertEquals(2, samples.size)
        assertEquals(SupportedSensor.GYROSCOPE, samples[0].sensor)
        assertEquals(listOf(1.0f, 2.0f, 3.0f), samples[0].values)
        assertEquals(SupportedSensor.ROTATION_VECTOR, samples[1].sensor)
        assertEquals(listOf(0.1f, 0.2f, 0.3f, 0.4f), samples[1].values)
    }

    @Test
    fun decodeFailsWhenRequiredColumnIsMissing() {
        val csv = """
            recording_id,elapsed_ms,event_timestamp_ns,sensor_type,sensor_name,value_0,value_1,value_2,value_3
            rec-1,12,9000,gyroscope,Gyroscope,1.0,2.0,3.0,

        """.trimIndent()

        val result = SensorCsvCodec.decode(csv)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("accuracy"))
    }

    @Test
    fun decodeFailsWithRowNumberForMalformedNumericValue() {
        val csv = """
            recording_id,elapsed_ms,event_timestamp_ns,sensor_type,sensor_name,accuracy,value_0,value_1,value_2,value_3
            rec-1,not-a-number,9000,gyroscope,Gyroscope,3,1.0,2.0,3.0,

        """.trimIndent()

        val result = SensorCsvCodec.decode(csv)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("row 2"))
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("elapsed_ms"))
    }
}
