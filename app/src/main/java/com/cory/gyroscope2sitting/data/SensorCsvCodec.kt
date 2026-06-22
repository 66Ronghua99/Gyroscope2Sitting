package com.cory.gyroscope2sitting.data

import com.cory.gyroscope2sitting.domain.SensorSample
import com.cory.gyroscope2sitting.domain.SupportedSensor

object SensorCsvCodec {
    private val header = listOf(
        "recording_id",
        "elapsed_ms",
        "event_timestamp_ns",
        "sensor_type",
        "sensor_name",
        "accuracy",
        "value_0",
        "value_1",
        "value_2",
        "value_3",
    )

    fun encode(samples: List<SensorSample>): String = buildString {
        append(header.joinToString(","))
        append('\n')
        samples.forEach { sample ->
            append(
                listOf(
                    sample.recordingId,
                    sample.elapsedMs.toString(),
                    sample.eventTimestampNs.toString(),
                    sample.sensor.csvType,
                    sample.sensorName,
                    sample.accuracy.toString(),
                )
                    .plus(paddedValues(sample.values))
                    .joinToString(",") { it.toCsvCell() },
            )
            append('\n')
        }
    }

    fun decode(csv: String): Result<List<SensorSample>> = runCatching {
        val lines = csv.lineSequence()
            .filter { it.isNotBlank() }
            .toList()
        require(lines.isNotEmpty()) { "CSV is empty" }

        val parsedHeader = parseCsvLine(lines.first())
        val indexes = header.associateWith { required ->
            parsedHeader.indexOf(required).takeIf { it >= 0 }
                ?: throw IllegalArgumentException("Missing required column: $required")
        }

        lines.drop(1).mapIndexed { index, line ->
            val rowNumber = index + 2
            val cells = parseCsvLine(line)
            fun cell(column: String): String {
                val columnIndex = indexes.getValue(column)
                if (columnIndex >= cells.size) {
                    throw IllegalArgumentException("Malformed CSV row $rowNumber: missing $column")
                }
                return cells[columnIndex]
            }

            val sensor = SupportedSensor.fromCsvType(cell("sensor_type"))
                ?: throw IllegalArgumentException("Malformed CSV row $rowNumber: unknown sensor_type")

            SensorSample(
                recordingId = cell("recording_id"),
                elapsedMs = parseLongCell(rowNumber, "elapsed_ms", cell("elapsed_ms")),
                eventTimestampNs = parseLongCell(
                    rowNumber,
                    "event_timestamp_ns",
                    cell("event_timestamp_ns"),
                ),
                sensor = sensor,
                sensorName = cell("sensor_name"),
                accuracy = parseIntCell(rowNumber, "accuracy", cell("accuracy")),
                values = listOf(
                    cell("value_0"),
                    cell("value_1"),
                    cell("value_2"),
                    cell("value_3"),
                )
                    .filter { it.isNotEmpty() }
                    .map { parseFloatCell(rowNumber, "value", it) },
            )
        }
    }

    private fun paddedValues(values: List<Float>): List<String> {
        require(values.size <= 4) { "Sensor sample has more than 4 values" }
        return values.map { it.toString() } + List(4 - values.size) { "" }
    }

    private fun parseLongCell(rowNumber: Int, column: String, value: String): Long =
        value.toLongOrNull()
            ?: throw IllegalArgumentException("Malformed CSV row $rowNumber: $column must be a Long")

    private fun parseIntCell(rowNumber: Int, column: String, value: String): Int =
        value.toIntOrNull()
            ?: throw IllegalArgumentException("Malformed CSV row $rowNumber: $column must be an Int")

    private fun parseFloatCell(rowNumber: Int, column: String, value: String): Float =
        value.toFloatOrNull()
            ?: throw IllegalArgumentException("Malformed CSV row $rowNumber: $column must be a Float")

    private fun String.toCsvCell(): String {
        val needsEscaping = any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsEscaping) return this
        return "\"" + replace("\"", "\"\"") + "\""
    }

    private fun parseCsvLine(line: String): List<String> {
        val cells = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var index = 0

        while (index < line.length) {
            val char = line[index]
            when {
                char == '"' && inQuotes && line.getOrNull(index + 1) == '"' -> {
                    current.append('"')
                    index += 2
                }
                char == '"' -> {
                    inQuotes = !inQuotes
                    index += 1
                }
                char == ',' && !inQuotes -> {
                    cells.add(current.toString())
                    current.clear()
                    index += 1
                }
                else -> {
                    current.append(char)
                    index += 1
                }
            }
        }

        require(!inQuotes) { "Malformed CSV: unclosed quoted cell" }
        cells.add(current.toString())
        return cells
    }
}
