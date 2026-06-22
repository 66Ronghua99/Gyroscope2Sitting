package com.cory.gyroscope2sitting.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.cory.gyroscope2sitting.domain.SensorAvailability
import com.cory.gyroscope2sitting.domain.SensorSample
import com.cory.gyroscope2sitting.domain.SupportedSensor
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class AndroidSensorRepository(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val androidSensors: Map<SupportedSensor, Sensor?> =
        SupportedSensor.entries.associateWith { sensor ->
            sensorManager.getDefaultSensor(sensor.androidType)
        }

    private val _sensorStates = MutableStateFlow(
        androidSensors.mapValues { (sensor, androidSensor) ->
            SensorAvailability(
                sensor = sensor,
                available = androidSensor != null,
                sensorName = androidSensor?.name,
            )
        },
    )
    private val _samples = MutableSharedFlow<SensorSample>(
        extraBufferCapacity = 256,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    private var firstEventTimestampNs: Long? = null

    fun sensorStates(): StateFlow<Map<SupportedSensor, SensorAvailability>> =
        _sensorStates.asStateFlow()

    fun samples(): Flow<SensorSample> = _samples.asSharedFlow()

    fun start() {
        androidSensors.values.filterNotNull().forEach { sensor ->
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val supportedSensor = SupportedSensor.fromAndroidType(event.sensor.type) ?: return
        val values = event.values.toList()
        if (values.size > 4) {
            markSensorError(
                supportedSensor,
                "${supportedSensor.displayName} emitted ${values.size} values; first release supports at most 4",
            )
            return
        }

        val firstTimestamp = firstEventTimestampNs ?: event.timestamp
        firstEventTimestampNs = firstTimestamp

        _samples.tryEmit(
            SensorSample(
                recordingId = "live",
                elapsedMs = (event.timestamp - firstTimestamp) / 1_000_000,
                eventTimestampNs = event.timestamp,
                sensor = supportedSensor,
                sensorName = event.sensor.name,
                accuracy = event.accuracy,
                values = values,
            ),
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun markSensorError(sensor: SupportedSensor, error: String) {
        _sensorStates.value = _sensorStates.value.toMutableMap().also { states ->
            states[sensor] = states.getValue(sensor).copy(error = error)
        }
    }
}
