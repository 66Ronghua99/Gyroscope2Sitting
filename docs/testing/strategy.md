# Testing Strategy

## Goal

Protect the CSV/replay contracts, recording semantics, and buildability of the
Android demo before real-device sensor behavior is checked.

## Required Local Gates

1. `./gradlew test`
   - Runs JVM tests for the scaffold, CSV codec, replay analyzer, and recording
     reducer.
2. `./gradlew assembleDebug`
   - Proves the Compose app and Android sensor integration compile into a debug
     APK.
3. Real-device smoke test
   - Install `app/build/outputs/apk/debug/app-debug.apk`.
   - Confirm Live charts update for available supported sensors.
   - Record sensor data, export CSV, reopen it, move the Replay time window and
     cursor, and confirm values are shown.

## Current Test Coverage

- `SensorCsvCodecTest`: required header, three-axis rows, rotation-vector rows,
  missing column failures, malformed numeric failures, and more-than-four-value
  encode failures.
- `ReplayAnalyzerTest`: per-sensor grouping, inclusive time windows, sorted
  points, nearest-at-or-before cursor lookup, and no-future-sample behavior.
- `RecordingReducerTest`: start/stop behavior, inactive recording ignore, and
  elapsed-time rebasing from the first recorded event.
- `ScaffoldTest`: application id stability.

## Evidence Rule

Before claiming completion, record the commands run and the evidence produced.
