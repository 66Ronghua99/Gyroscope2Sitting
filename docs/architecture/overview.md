# Architecture Overview

## System Goal

Gyroscope2Sitting is a small Android technical debugging app for no-permission
motion sensors. It collects accelerometer, gyroscope, magnetic-field, and
rotation-vector events, renders live per-sensor charts, records samples to CSV,
and reopens exported CSV files for replay analysis.

## Major Boundaries

- `MainActivity`: owns Android Storage Access Framework launchers for CSV import
  and export, then passes file contents or export requests into Compose.
- `domain`: owns stable sensor, sample, availability, and recording reducer
  models. It contains no UI state and no file I/O.
- `data`: owns strict CSV encode/decode and replay analysis helpers. It is
  Android-free except for consuming domain models.
- `sensors`: owns Android `SensorManager` registration and conversion from
  `SensorEvent` into domain `SensorSample` values.
- `ui`: owns Compose screens and shared chart rendering for Live and Replay
  modes.

## Invariants

- UI does not parse CSV directly; it calls `SensorCsvCodec`.
- UI does not register Android sensor listeners directly; it consumes
  `AndroidSensorRepository`.
- Live and Replay chart screens consume the same `SensorChartSeries` shape.
- CSV import validates required columns and malformed values before exposing
  samples to Replay UI.
- Unsupported sensor event value counts are surfaced as sensor errors rather
  than silently truncated.

## Related Docs

- `docs/architecture/layers.md`
- `docs/testing/strategy.md`
- `docs/superpowers/specs/2026-06-22-sensor-realtime-plotting-design.md`
- `docs/superpowers/plans/2026-06-22-sensor-realtime-plotting-implementation.md`
