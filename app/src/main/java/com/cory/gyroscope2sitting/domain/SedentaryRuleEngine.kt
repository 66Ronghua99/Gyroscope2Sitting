package com.cory.gyroscope2sitting.domain

import kotlin.math.sqrt

enum class MotionObservation {
    MOVING_PERIODIC,
    MOVING_IRREGULAR,
    STABLE_MICRO_VIBRATION,
    STABLE_STILL,
    UNCLEAR,
}

enum class SedentaryEvent {
    NONE,
    MOTION_CONFIRMED,
    HAND_USE_CONFIRMED,
    STABLE_CONFIRMED,
    DESK_ACTIVE_CONFIRMED,
    STILL_CONFIRMED,
    ACTIVITY_LOST,
    BREAK_CONFIRMED,
}

enum class SedentaryState {
    UNKNOWN,
    MOVING,
    STABLE_CANDIDATE,
    DESK_ACTIVE,
    STATIONARY_UNCERTAIN,
    HAND_USE_UNCERTAIN,
    ALERT_READY,
    ALERTED,
}

data class SedentaryRuleConfig(
    val shortWindowMs: Long,
    val aggregationWindows: Int,
    val deskActiveRequiredWindows: Int,
    val stillRequiredWindows: Int,
    val motionAggregationWindows: Int,
    val motionRequiredWindows: Int,
    val handUseAggregationWindows: Int,
    val handUseRequiredWindows: Int,
    val breakAggregationWindows: Int,
    val breakRequiredWindows: Int,
    val minSamplesPerSensor: Int,
    val stableAccelStdMax: Float,
    val stableGyroRmsMax: Float,
    val microAccelStdMin: Float,
    val microGyroRmsMin: Float,
    val movingAccelStdMin: Float,
    val movingGyroRmsMin: Float,
    val periodicZeroCrossingMin: Int,
    val irregularAccelStdMin: Float,
    val irregularGyroRmsMin: Float,
    val deskActiveWeight: Float,
    val stationaryUncertainWeight: Float,
    val handUseWeight: Float,
) {
    init {
        require(shortWindowMs > 0) { "shortWindowMs must be positive" }
        require(aggregationWindows > 0) { "aggregationWindows must be positive" }
        require(minSamplesPerSensor > 0) { "minSamplesPerSensor must be positive" }
    }

    companion object {
        fun default(): SedentaryRuleConfig = SedentaryRuleConfig(
            shortWindowMs = 2_000,
            aggregationWindows = 6,
            deskActiveRequiredWindows = 4,
            stillRequiredWindows = 5,
            motionAggregationWindows = 4,
            motionRequiredWindows = 3,
            handUseAggregationWindows = 5,
            handUseRequiredWindows = 3,
            breakAggregationWindows = 10,
            breakRequiredWindows = 8,
            minSamplesPerSensor = 20,
            stableAccelStdMax = 0.08f,
            stableGyroRmsMax = 0.035f,
            microAccelStdMin = 0.0048f,
            microGyroRmsMin = 0.0005f,
            movingAccelStdMin = 0.7f,
            movingGyroRmsMin = 0.25f,
            periodicZeroCrossingMin = 2,
            irregularAccelStdMin = 0.18f,
            irregularGyroRmsMin = 0.08f,
            deskActiveWeight = 1.0f,
            stationaryUncertainWeight = 0.2f,
            handUseWeight = 0.0f,
        )
    }
}

data class MotionFeatureSnapshot(
    val windowStartMs: Long,
    val windowEndMs: Long,
    val windowDurationMs: Long,
    val sampleCount: Int,
    val accelerometerSampleCount: Int,
    val gyroscopeSampleCount: Int,
    val accelMagnitudeMean: Float,
    val accelMagnitudeStd: Float,
    val accelMagnitudeZeroCrossings: Int,
    val gyroRms: Float,
    val unclearReason: String? = null,
)

data class MotionRuleSnapshot(
    val features: MotionFeatureSnapshot,
    val observation: MotionObservation,
    val event: SedentaryEvent,
    val state: SedentaryState,
    val stateChangedAtMs: Long,
    val accumulationWeight: Float,
)

object SedentaryStateReducer {
    fun transition(state: SedentaryState, event: SedentaryEvent): SedentaryState =
        when (event) {
            SedentaryEvent.MOTION_CONFIRMED -> when (state) {
                SedentaryState.UNKNOWN,
                SedentaryState.MOVING,
                SedentaryState.DESK_ACTIVE,
                SedentaryState.STATIONARY_UNCERTAIN,
                SedentaryState.HAND_USE_UNCERTAIN,
                -> SedentaryState.MOVING
                else -> state
            }
            SedentaryEvent.BREAK_CONFIRMED -> when (state) {
                SedentaryState.MOVING,
                SedentaryState.ALERTED,
                -> SedentaryState.MOVING
                else -> state
            }
            SedentaryEvent.HAND_USE_CONFIRMED -> when (state) {
                SedentaryState.STABLE_CANDIDATE,
                SedentaryState.DESK_ACTIVE,
                SedentaryState.STATIONARY_UNCERTAIN,
                SedentaryState.HAND_USE_UNCERTAIN,
                -> SedentaryState.HAND_USE_UNCERTAIN
                else -> state
            }
            SedentaryEvent.DESK_ACTIVE_CONFIRMED -> when (state) {
                SedentaryState.STABLE_CANDIDATE,
                SedentaryState.DESK_ACTIVE,
                SedentaryState.STATIONARY_UNCERTAIN,
                -> SedentaryState.DESK_ACTIVE
                else -> state
            }
            SedentaryEvent.STILL_CONFIRMED -> when (state) {
                SedentaryState.STABLE_CANDIDATE,
                SedentaryState.STATIONARY_UNCERTAIN,
                -> SedentaryState.STATIONARY_UNCERTAIN
                else -> state
            }
            SedentaryEvent.STABLE_CONFIRMED -> when (state) {
                SedentaryState.UNKNOWN,
                SedentaryState.MOVING,
                SedentaryState.HAND_USE_UNCERTAIN,
                -> SedentaryState.STABLE_CANDIDATE
                else -> state
            }
            SedentaryEvent.ACTIVITY_LOST -> when (state) {
                SedentaryState.DESK_ACTIVE -> SedentaryState.STATIONARY_UNCERTAIN
                else -> state
            }
            SedentaryEvent.NONE -> state
        }
}

class SedentaryRuleEngine(
    private val config: SedentaryRuleConfig = SedentaryRuleConfig.default(),
) {
    private var state: SedentaryState = SedentaryState.UNKNOWN
    private var stateChangedAtMs: Long = 0
    private var currentWindowStartMs: Long? = null
    private var lastAcceptedElapsedMs: Long? = null
    private val accelerometerMagnitudes = mutableListOf<Float>()
    private val gyroscopeMagnitudes = mutableListOf<Float>()
    private val observations = mutableListOf<MotionObservation>()

    var latestSnapshot: MotionRuleSnapshot? = emptySnapshot()
        private set

    fun accept(sample: SensorSample): MotionRuleSnapshot? {
        if (sample.sensor != SupportedSensor.ACCELEROMETER && sample.sensor != SupportedSensor.GYROSCOPE) {
            latestSnapshot = latestSnapshot ?: emptySnapshot()
            return null
        }

        val lastElapsed = lastAcceptedElapsedMs
        if (lastElapsed != null && sample.elapsedMs < lastElapsed) {
            latestSnapshot = buildSnapshot(
                features = emptyFeatures(
                    windowStartMs = sample.elapsedMs,
                    windowEndMs = sample.elapsedMs,
                    reason = "sample elapsed time moved backwards",
            ),
            observation = MotionObservation.UNCLEAR,
            event = SedentaryEvent.NONE,
        )
            return null
        }
        lastAcceptedElapsedMs = sample.elapsedMs

        val windowStart = currentWindowStartMs
        if (windowStart == null) {
            currentWindowStartMs = sample.elapsedMs
        } else if (sample.elapsedMs - windowStart >= config.shortWindowMs) {
            val completed = classifyWindow(windowStart, sample.elapsedMs)
            resetWindow(sample.elapsedMs)
            appendSample(sample)
            latestSnapshot = completed
            return completed
        }

        appendSample(sample)
        return null
    }

    private fun classifyWindow(windowStartMs: Long, windowEndMs: Long): MotionRuleSnapshot {
        val features = extractFeatures(windowStartMs, windowEndMs)
        val observation = classifyObservation(features)
        observations.add(observation)
        val maxHistory = maxOf(
            config.aggregationWindows,
            config.motionAggregationWindows,
            config.handUseAggregationWindows,
            config.breakAggregationWindows,
        )
        while (observations.size > maxHistory) {
            observations.removeAt(0)
        }

        val event = aggregateEvent(observation)
        val previousState = state
        state = SedentaryStateReducer.transition(state, event)
        if (state != previousState) {
            stateChangedAtMs = windowEndMs
        }

        return buildSnapshot(features, observation, event)
    }

    private fun extractFeatures(windowStartMs: Long, windowEndMs: Long): MotionFeatureSnapshot {
        val sampleCount = accelerometerMagnitudes.size + gyroscopeMagnitudes.size
        if (
            accelerometerMagnitudes.size < config.minSamplesPerSensor ||
            gyroscopeMagnitudes.size < config.minSamplesPerSensor
        ) {
            return MotionFeatureSnapshot(
                windowStartMs = windowStartMs,
                windowEndMs = windowEndMs,
                windowDurationMs = windowEndMs - windowStartMs,
                sampleCount = sampleCount,
                accelerometerSampleCount = accelerometerMagnitudes.size,
                gyroscopeSampleCount = gyroscopeMagnitudes.size,
                accelMagnitudeMean = accelerometerMagnitudes.meanOrZero(),
                accelMagnitudeStd = accelerometerMagnitudes.stdOrZero(),
                accelMagnitudeZeroCrossings = accelerometerMagnitudes.zeroCrossingsAroundMean(),
                gyroRms = gyroscopeMagnitudes.rmsOrZero(),
                unclearReason = "insufficient accelerometer or gyroscope samples",
            )
        }

        return MotionFeatureSnapshot(
            windowStartMs = windowStartMs,
            windowEndMs = windowEndMs,
            windowDurationMs = windowEndMs - windowStartMs,
            sampleCount = sampleCount,
            accelerometerSampleCount = accelerometerMagnitudes.size,
            gyroscopeSampleCount = gyroscopeMagnitudes.size,
            accelMagnitudeMean = accelerometerMagnitudes.meanOrZero(),
            accelMagnitudeStd = accelerometerMagnitudes.stdOrZero(),
            accelMagnitudeZeroCrossings = accelerometerMagnitudes.zeroCrossingsAroundMean(),
            gyroRms = gyroscopeMagnitudes.rmsOrZero(),
        )
    }

    private fun classifyObservation(features: MotionFeatureSnapshot): MotionObservation {
        if (features.unclearReason != null) return MotionObservation.UNCLEAR

        if (
            (
                features.accelMagnitudeStd >= config.movingAccelStdMin ||
                    features.gyroRms >= config.movingGyroRmsMin
                ) &&
            features.accelMagnitudeZeroCrossings >= config.periodicZeroCrossingMin
        ) {
            return MotionObservation.MOVING_PERIODIC
        }

        if (
            features.accelMagnitudeStd >= config.movingAccelStdMin ||
            features.gyroRms >= config.movingGyroRmsMin ||
            features.accelMagnitudeStd >= config.irregularAccelStdMin ||
            features.gyroRms >= config.irregularGyroRmsMin
        ) {
            return MotionObservation.MOVING_IRREGULAR
        }

        val stableEnvelope =
            features.accelMagnitudeStd <= config.stableAccelStdMax &&
                features.gyroRms <= config.stableGyroRmsMax
        if (!stableEnvelope) return MotionObservation.UNCLEAR

        val hasMicroVibration =
            features.accelMagnitudeStd >= config.microAccelStdMin &&
                features.gyroRms >= config.microGyroRmsMin
        return if (hasMicroVibration) {
            MotionObservation.STABLE_MICRO_VIBRATION
        } else {
            MotionObservation.STABLE_STILL
        }
    }

    private fun aggregateEvent(current: MotionObservation): SedentaryEvent {
        if (countRecent(MotionObservation.MOVING_PERIODIC, config.breakAggregationWindows) >=
            config.breakRequiredWindows
        ) {
            return SedentaryEvent.BREAK_CONFIRMED
        }
        if (countRecent(MotionObservation.MOVING_PERIODIC, config.motionAggregationWindows) >=
            config.motionRequiredWindows
        ) {
            return SedentaryEvent.MOTION_CONFIRMED
        }
        if (countRecent(MotionObservation.MOVING_IRREGULAR, config.handUseAggregationWindows) >=
            config.handUseRequiredWindows
        ) {
            return SedentaryEvent.HAND_USE_CONFIRMED
        }
        if (countRecent(MotionObservation.STABLE_MICRO_VIBRATION, config.aggregationWindows) >=
            config.deskActiveRequiredWindows
        ) {
            return SedentaryEvent.DESK_ACTIVE_CONFIRMED
        }
        if (countRecent(MotionObservation.STABLE_STILL, config.aggregationWindows) >=
            config.stillRequiredWindows
        ) {
            return SedentaryEvent.STILL_CONFIRMED
        }
        if (
            state == SedentaryState.DESK_ACTIVE &&
            current != MotionObservation.STABLE_MICRO_VIBRATION &&
            countRecent(MotionObservation.STABLE_MICRO_VIBRATION, config.aggregationWindows) == 0
        ) {
            return SedentaryEvent.ACTIVITY_LOST
        }
        if (
            current == MotionObservation.STABLE_STILL ||
            current == MotionObservation.STABLE_MICRO_VIBRATION
        ) {
            return SedentaryEvent.STABLE_CONFIRMED
        }
        return SedentaryEvent.NONE
    }

    private fun countRecent(observation: MotionObservation, windowCount: Int): Int =
        observations.takeLast(windowCount).count { it == observation }

    private fun buildSnapshot(
        features: MotionFeatureSnapshot,
        observation: MotionObservation,
        event: SedentaryEvent,
    ): MotionRuleSnapshot = MotionRuleSnapshot(
        features = features,
        observation = observation,
        event = event,
        state = state,
        stateChangedAtMs = stateChangedAtMs,
        accumulationWeight = when (state) {
            SedentaryState.DESK_ACTIVE -> config.deskActiveWeight
            SedentaryState.STATIONARY_UNCERTAIN -> config.stationaryUncertainWeight
            SedentaryState.HAND_USE_UNCERTAIN -> config.handUseWeight
            else -> 0.0f
        },
    )

    private fun appendSample(sample: SensorSample) {
        val magnitude = sample.values.take(3).magnitude()
        when (sample.sensor) {
            SupportedSensor.ACCELEROMETER -> accelerometerMagnitudes.add(magnitude)
            SupportedSensor.GYROSCOPE -> gyroscopeMagnitudes.add(magnitude)
            else -> Unit
        }
    }

    private fun resetWindow(windowStartMs: Long) {
        currentWindowStartMs = windowStartMs
        accelerometerMagnitudes.clear()
        gyroscopeMagnitudes.clear()
    }

    private fun emptySnapshot(): MotionRuleSnapshot = buildSnapshot(
        features = emptyFeatures(0, 0, "no accelerometer or gyroscope samples yet"),
        observation = MotionObservation.UNCLEAR,
        event = SedentaryEvent.NONE,
    )

    private fun emptyFeatures(
        windowStartMs: Long,
        windowEndMs: Long,
        reason: String,
    ): MotionFeatureSnapshot = MotionFeatureSnapshot(
        windowStartMs = windowStartMs,
        windowEndMs = windowEndMs,
        windowDurationMs = windowEndMs - windowStartMs,
        sampleCount = 0,
        accelerometerSampleCount = 0,
        gyroscopeSampleCount = 0,
        accelMagnitudeMean = 0.0f,
        accelMagnitudeStd = 0.0f,
        accelMagnitudeZeroCrossings = 0,
        gyroRms = 0.0f,
        unclearReason = reason,
    )
}

private fun List<Float>.magnitude(): Float {
    require(size >= 3) { "Motion samples must have at least three values" }
    val squared = take(3).sumOf { value -> (value * value).toDouble() }
    return sqrt(squared).toFloat()
}

private fun List<Float>.meanOrZero(): Float {
    if (isEmpty()) return 0.0f
    return (sum() / size)
}

private fun List<Float>.stdOrZero(): Float {
    if (isEmpty()) return 0.0f
    val mean = meanOrZero()
    val variance = sumOf { value ->
        val delta = value - mean
        (delta * delta).toDouble()
    } / size
    return sqrt(variance).toFloat()
}

private fun List<Float>.rmsOrZero(): Float {
    if (isEmpty()) return 0.0f
    val meanSquare = sumOf { value -> (value * value).toDouble() } / size
    return sqrt(meanSquare).toFloat()
}

private fun List<Float>.zeroCrossingsAroundMean(): Int {
    if (size < 2) return 0
    val mean = meanOrZero()
    return zipWithNext().count { (left, right) ->
        val leftDelta = left - mean
        val rightDelta = right - mean
        (leftDelta < 0 && rightDelta >= 0) || (leftDelta > 0 && rightDelta <= 0)
    }
}
