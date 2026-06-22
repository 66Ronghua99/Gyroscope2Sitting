---
doc_type: spec
status: draft
supersedes: []
related:
  - ../../project/README.md
  - ../../architecture/overview.md
  - ../../testing/strategy.md
---

# Sensor Realtime Plotting Demo Spec

## Problem

Gyroscope2Sitting needs a first product scope for an Android technical debugging
demo. The app should help a developer observe no-permission motion sensor values
in real time under different phone states, record those readings, export them as
CSV, and reopen the CSV for offline inspection.

The first release should prioritize a reliable debugging loop over broad sensor
coverage or consumer-facing polish.

## Success

- A developer can open the app and see live charts for the core no-permission
  motion sensors without granting Android runtime permissions.
- A developer can record live sensor events, export a CSV file, reopen that CSV,
  and inspect the recorded data with a time window and cursor.
- The CSV schema is explicit enough that files exported by the app can be parsed
  back by the app without guessing.
- Invalid CSV files, unavailable sensors, and unsupported states fail visibly
  with useful error messages.

## Out Of Scope

- Runtime-permission data sources such as location, camera, microphone,
  Bluetooth, or nearby-device data.
- Account systems, cloud sync, sharing backends, or background long-duration
  collection.
- Filtering, sensor fusion explanation, posture classification, or statistical
  analysis.
- Event markers, chart screenshot export, multi-file comparison, and advanced
  annotation tools.
- A consumer onboarding flow or educational interpretation of sensor behavior.

## Critical Paths

1. Live inspection: open the app, see the available core motion sensors, and
   inspect current values plus realtime charts.
2. Recording: start recording while live charts update, stop recording, and
   export the captured events to CSV.
3. Replay import: open a previously exported CSV through the Android file picker
   and reconstruct the recorded sensor streams.
4. Replay inspection: slide the visible time window and move a cursor to inspect
   nearby sample values for each sensor.

## Frozen Contracts
<!-- drift_anchor: frozen_contracts -->

- First-release sensor set:
  - accelerometer
  - gyroscope
  - magnetic field
  - rotation vector
- UI modes:
  - `Live`
  - `Replay`
- Live chart layout: one chart per sensor, with that sensor's values rendered as
  separate lines.
- Replay chart layout: reuse the Live chart layout for imported CSV data.
- CSV row model: one row represents one sensor event and its values.
- Required CSV columns:
  - `recording_id`
  - `elapsed_ms`
  - `event_timestamp_ns`
  - `sensor_type`
  - `sensor_name`
  - `accuracy`
  - `value_0`
  - `value_1`
  - `value_2`
  - `value_3`
- `elapsed_ms` is measured from the first recorded event in the recording.
- `event_timestamp_ns` is the raw Android sensor event timestamp.
- Sensors with fewer than four values leave unused `value_*` columns empty.
- Sensors with more than four values are out of scope for the first release and
  must fail explicitly rather than silently truncating data.
- Replay cursor values are selected from the nearest available sample at or
  before the cursor time for each sensor stream.

## Architecture Invariants

- Prefer Jetpack Compose for the first UI implementation.
- Keep sensor collection, recording state, CSV encoding/decoding, chart data
  preparation, and screen UI as separate responsibilities.
- Live and Replay must share the same chart-facing data model where practical.
- UI code must not directly own Android sensor listener registration or CSV file
  parsing details.
- CSV import must validate required headers and value shapes before exposing data
  to Replay UI state.
- Sensor unavailability must be represented in state and UI, not hidden behind an
  empty chart.

## Failure Policy

- If a required CSV column is missing, Replay import fails with a visible error
  naming the missing column.
- If a CSV row has a malformed timestamp, elapsed time, sensor type, accuracy, or
  numeric value, import fails with a visible row-level error.
- If a first-release sensor is unavailable on the device, Live mode shows that
  sensor as unavailable and continues showing any available sensors.
- If no first-release sensors are available, Live mode shows a blocking empty
  state explaining that no supported sensors were found.
- Export errors must show a visible failure state and keep the in-memory
  recording available until the user discards it or retries.
- No broad silent fallback, guessed CSV repair, or implicit schema migration is
  allowed in the first release.

## Acceptance
<!-- drift_anchor: acceptance -->

- Live mode displays one chart per supported first-release sensor and updates
  with realtime sensor events on a device or emulator configuration that exposes
  those sensors.
- Live mode displays latest values, event timing, and estimated sampling
  frequency for each available sensor.
- Recording can be started and stopped from Live mode without stopping chart
  updates.
- Exported CSV contains the required header and one row per recorded sensor
  event.
- Replay mode can open an exported CSV and reconstruct per-sensor chart data.
- Replay mode supports a sliding time window over the recording duration.
- Replay mode supports a cursor and displays nearest-at-or-before sample values
  per sensor at the cursor time.
- CSV import failure cases are covered by tests for missing required columns and
  malformed numeric/timestamp values.
- The implementation has fresh validation evidence recorded before it is marked
  complete.

## Deferred Decisions

- Exact chart rendering library or custom Compose Canvas implementation.
- Exact sampling rate request per sensor and whether the UI exposes sampling-rate
  controls.
- Whether rotation vector should be displayed as raw `value_0..value_3` only or
  transformed into a derived orientation view in a later release.
- Whether to add optional no-permission sensors such as gravity, linear
  acceleration, light, pressure, or proximity.
- Whether to support event markers, chart screenshot export, and multi-file
  comparison.
