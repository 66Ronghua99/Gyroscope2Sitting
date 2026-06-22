# Sensor Realtime Plotting Verification

Date: 2026-06-22

Branch: `codex/sensor-realtime-plotting`

## Commands

```bash
./gradlew test
```

Result: exit 0. JVM tests passed for debug and release unit-test tasks.

```bash
./gradlew assembleDebug
```

Result: exit 0. Debug APK assembled.

```bash
git status --short
```

Result before doc/evidence updates: only repository governance skeleton files
and docs were untracked.

## APK

- `app/build/outputs/apk/debug/app-debug.apk`
- Observed size: 15M

## Covered Locally

- CSV header, encode/decode, malformed input failures, and more-than-four-value
  encode failure.
- Replay window grouping and cursor nearest-at-or-before lookup.
- Recording start/stop and elapsed-time rebasing.
- Android/Compose debug build.

## Requires Real Device

- Physical sensor availability for accelerometer, gyroscope, magnetic field, and
  rotation vector.
- Live chart movement while the phone is moved or rotated.
- CSV export through the Android file picker.
- CSV import through the Android file picker.
- Replay slider/cursor usability on the phone display.
