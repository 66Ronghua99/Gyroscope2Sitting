---
doc_type: plan
status: active
implements:
  - ../specs/2026-06-22-sensor-realtime-plotting-design.md
verified_by: []
supersedes: []
related:
  - ../../project/README.md
  - ../../architecture/overview.md
  - ../../testing/strategy.md
---

# Sensor Realtime Plotting Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Spec Path:** `docs/superpowers/specs/2026-06-22-sensor-realtime-plotting-design.md`

**Goal:** Build the first Android technical debugging demo for realtime no-permission motion sensor plotting, CSV recording/export, and CSV replay inspection.

**Architecture:** Use a small Compose Android app with separated domain models, CSV codec, replay analysis helpers, Android sensor collection, recording state, and UI screens. Live and Replay share chart-facing series models so realtime and imported data render through the same chart components.

**Tech Stack:** Kotlin, Android Gradle Plugin, Jetpack Compose, Kotlin coroutines/Flow, Android `SensorManager`, Android Storage Access Framework, JUnit.

**Allowed Write Scope:** Android project files at repository root, `app/`, `docs/architecture/`, `docs/testing/`, `artifacts/`, `PROGRESS.md`, `MEMORY.md`, and `NEXT_STEP.md`.

**Verification Commands:** `./gradlew test`, `./gradlew assembleDebug`, and later real-device smoke testing by installing `app/build/outputs/apk/debug/app-debug.apk`.

**Evidence Location:** `artifacts/2026-06-22-sensor-realtime-plotting/`.

## Global Constraints

- First-release sensor set: accelerometer, gyroscope, magnetic field, rotation vector.
- UI modes: `Live` and `Replay`.
- Live chart layout: one chart per sensor, with that sensor's values rendered as separate lines.
- Replay chart layout: reuse the Live chart layout for imported CSV data.
- CSV row model: one row represents one sensor event and its values.
- Required CSV columns: `recording_id`, `elapsed_ms`, `event_timestamp_ns`, `sensor_type`, `sensor_name`, `accuracy`, `value_0`, `value_1`, `value_2`, `value_3`.
- `elapsed_ms` is measured from the first recorded event in the recording.
- `event_timestamp_ns` is the raw Android sensor event timestamp.
- Sensors with fewer than four values leave unused `value_*` columns empty.
- Sensors with more than four values fail explicitly rather than silently truncating data.
- Replay cursor values are selected from the nearest available sample at or before the cursor time for each sensor stream.
- CSV import must fail visibly for missing required columns and malformed numeric or timestamp values.
- Keep implementation demo-oriented and do not add background collection, cloud sync, filtering, posture classification, screenshots, event markers, or multi-file comparison.

---

## File Map

- Create: `settings.gradle.kts` for Gradle plugin management and module inclusion.
- Create: `build.gradle.kts` for root plugin aliases.
- Create: `gradle.properties` for AndroidX, Kotlin, and JVM defaults.
- Create: `gradle/wrapper/gradle-wrapper.properties`, `gradlew`, `gradlew.bat`, and `gradle/wrapper/gradle-wrapper.jar`.
- Create: `app/build.gradle.kts` for Android app, Compose, and unit-test dependencies.
- Create: `app/src/main/AndroidManifest.xml` for `MainActivity` without runtime permissions.
- Create: `app/src/main/java/com/cory/gyroscope2sitting/MainActivity.kt` for Compose entrypoint and SAF launchers.
- Create: `app/src/main/java/com/cory/gyroscope2sitting/ui/SensorApp.kt` for the initial Compose placeholder that makes the scaffold build.
- Create: `app/src/main/java/com/cory/gyroscope2sitting/domain/SensorModels.kt` for sensor types, samples, chart series, and recording state models.
- Create: `app/src/main/java/com/cory/gyroscope2sitting/data/SensorCsvCodec.kt` for strict CSV encode/decode.
- Create: `app/src/main/java/com/cory/gyroscope2sitting/data/ReplayAnalyzer.kt` for chart windowing and cursor sample lookup.
- Create: `app/src/main/java/com/cory/gyroscope2sitting/sensors/AndroidSensorRepository.kt` for `SensorManager` listener registration and sample streams.
- Create: `app/src/main/java/com/cory/gyroscope2sitting/ui/SensorApp.kt` for top-level Live/Replay state.
- Create: `app/src/main/java/com/cory/gyroscope2sitting/ui/components/SensorChart.kt` for shared Compose Canvas line charts.
- Create: `app/src/main/java/com/cory/gyroscope2sitting/ui/live/LiveScreen.kt` for realtime chart, availability, and recording controls.
- Create: `app/src/main/java/com/cory/gyroscope2sitting/ui/replay/ReplayScreen.kt` for CSV import, time-window slider, cursor slider, and sample readout.
- Create: `app/src/test/java/com/cory/gyroscope2sitting/data/SensorCsvCodecTest.kt` for CSV contracts and failure policy.
- Create: `app/src/test/java/com/cory/gyroscope2sitting/data/ReplayAnalyzerTest.kt` for replay window and cursor behavior.
- Modify: `docs/architecture/overview.md` to replace skeleton defaults with the app boundaries.
- Modify: `docs/testing/strategy.md` to declare the first verification commands.
- Modify: `PROGRESS.md`, `MEMORY.md`, and `NEXT_STEP.md` after implementation progress.

## Tasks

### Task 1: Android Project Scaffold

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `gradle.properties`
- Create: `gradle/wrapper/gradle-wrapper.properties`
- Create: `gradlew`
- Create: `gradlew.bat`
- Create: `gradle/wrapper/gradle-wrapper.jar`
- Create: `app/build.gradle.kts`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/com/cory/gyroscope2sitting/MainActivity.kt`
- Create: `app/src/main/java/com/cory/gyroscope2sitting/ui/SensorApp.kt`

**Interfaces:**
- Produces: a buildable Android app module named `app` with package `com.cory.gyroscope2sitting`.
- Produces: `MainActivity : ComponentActivity` that calls `setContent { SensorApp() }`.
- Produces: a placeholder `@Composable fun SensorApp()` that later tasks replace with the real Live/Replay app.

- [x] **Step 1: Write scaffold files**

Use Android Gradle Plugin `8.13.2`, Kotlin `2.2.21`, compile SDK `35`, min SDK `26`, and Compose. Add a minimal `SensorApp()` composable with static text so the scaffold has a valid entrypoint before feature code exists.

- [x] **Step 2: Generate or install Gradle wrapper**

Run the cached Gradle binary if needed:

```bash
/Users/cory/.gradle/wrapper/dists/gradle-8.14.3-bin/cv11ve7ro1n3o1j4so8xd9n66/gradle-8.14.3/bin/gradle wrapper --gradle-version 8.14.3 --distribution-type bin
```

Expected: wrapper files exist and `./gradlew --version` exits 0.

- [x] **Step 3: Run scaffold verification**

```bash
./gradlew test
./gradlew assembleDebug
```

Expected: both commands exit 0, even before feature behavior is implemented.

- [x] **Step 4: Commit scaffold**

```bash
git add settings.gradle.kts build.gradle.kts gradle.properties gradle app gradlew gradlew.bat
git commit -m "Build Android Compose scaffold"
```

### Task 2: Domain Models And CSV Contract

**Files:**
- Create: `app/src/main/java/com/cory/gyroscope2sitting/domain/SensorModels.kt`
- Create: `app/src/main/java/com/cory/gyroscope2sitting/data/SensorCsvCodec.kt`
- Create: `app/src/test/java/com/cory/gyroscope2sitting/data/SensorCsvCodecTest.kt`

**Interfaces:**
- Produces: `enum class SupportedSensor(val androidType: Int, val displayName: String, val valueLabels: List<String>)`.
- Produces: `data class SensorSample(...)` with `recordingId`, `elapsedMs`, `eventTimestampNs`, `sensor`, `sensorName`, `accuracy`, and `values`.
- Produces: `object SensorCsvCodec` with `fun encode(samples: List<SensorSample>): String` and `fun decode(csv: String): Result<List<SensorSample>>`.

- [x] **Step 1: Write failing CSV tests**

Cover header order, empty value columns for three-axis sensors, rotation vector four-axis rows, missing required column failure, malformed numeric failure, and more-than-four-values encode failure.

- [x] **Step 2: Run focused test and confirm red**

```bash
./gradlew :app:testDebugUnitTest --tests 'com.cory.gyroscope2sitting.data.SensorCsvCodecTest'
```

Expected: fails because the domain and codec do not exist.

- [x] **Step 3: Implement domain models and strict CSV codec**

Implement required columns exactly as frozen in the spec. Decode must validate headers before rows and return row-level errors for malformed values.

- [x] **Step 4: Run focused test and confirm green**

```bash
./gradlew :app:testDebugUnitTest --tests 'com.cory.gyroscope2sitting.data.SensorCsvCodecTest'
```

Expected: all tests in `SensorCsvCodecTest` pass.

- [x] **Step 5: Commit CSV contract**

```bash
git add app/src/main/java/com/cory/gyroscope2sitting/domain/SensorModels.kt app/src/main/java/com/cory/gyroscope2sitting/data/SensorCsvCodec.kt app/src/test/java/com/cory/gyroscope2sitting/data/SensorCsvCodecTest.kt
git commit -m "Add sensor CSV contract"
```

### Task 3: Replay Analysis Helpers

**Files:**
- Create: `app/src/main/java/com/cory/gyroscope2sitting/data/ReplayAnalyzer.kt`
- Create: `app/src/test/java/com/cory/gyroscope2sitting/data/ReplayAnalyzerTest.kt`

**Interfaces:**
- Consumes: `SensorSample` and `SupportedSensor`.
- Produces: `data class ChartPoint(val elapsedMs: Long, val values: List<Float>)`.
- Produces: `data class SensorChartSeries(val sensor: SupportedSensor, val points: List<ChartPoint>)`.
- Produces: `object ReplayAnalyzer` with `fun window(samples: List<SensorSample>, startMs: Long, durationMs: Long): List<SensorChartSeries>` and `fun cursorValues(samples: List<SensorSample>, cursorMs: Long): Map<SupportedSensor, SensorSample>`.

- [x] **Step 1: Write failing replay tests**

Cover per-sensor grouping, inclusive time window filtering, sorted point output, nearest-at-or-before cursor lookup, and no-future-sample behavior.

- [x] **Step 2: Run focused test and confirm red**

```bash
./gradlew :app:testDebugUnitTest --tests 'com.cory.gyroscope2sitting.data.ReplayAnalyzerTest'
```

Expected: fails because `ReplayAnalyzer` does not exist.

- [x] **Step 3: Implement replay helpers**

Keep helpers pure Kotlin and Android-free so they remain fast unit tests.

- [x] **Step 4: Run focused test and confirm green**

```bash
./gradlew :app:testDebugUnitTest --tests 'com.cory.gyroscope2sitting.data.ReplayAnalyzerTest'
```

Expected: all tests in `ReplayAnalyzerTest` pass.

- [x] **Step 5: Commit replay helpers**

```bash
git add app/src/main/java/com/cory/gyroscope2sitting/data/ReplayAnalyzer.kt app/src/test/java/com/cory/gyroscope2sitting/data/ReplayAnalyzerTest.kt
git commit -m "Add replay analysis helpers"
```

### Task 4: Android Sensor Collection And Recording State

**Files:**
- Create: `app/src/main/java/com/cory/gyroscope2sitting/sensors/AndroidSensorRepository.kt`
- Modify: `app/src/main/java/com/cory/gyroscope2sitting/domain/SensorModels.kt`
- Modify: `app/src/main/java/com/cory/gyroscope2sitting/ui/SensorApp.kt`

**Interfaces:**
- Produces: `class AndroidSensorRepository(context: Context)` with `fun sensorStates(): StateFlow<Map<SupportedSensor, SensorAvailability>>`, `fun samples(): Flow<SensorSample>`, `fun start()`, and `fun stop()`.
- Produces: recording state that buffers received `SensorSample` rows while recording is active.

- [x] **Step 1: Add unit-testable recording reducer tests if Android-free state is introduced**

If recording state is kept in a pure reducer, write tests before implementation. If it stays inside Compose state for the first demo, document that choice in the task evidence.

- [x] **Step 2: Implement repository registration**

Register only the first-release Android sensor types and expose unavailable sensors explicitly.

- [x] **Step 3: Implement sample conversion**

Convert Android `SensorEvent` values into `SensorSample` without truncating more than four values.

- [x] **Step 4: Run JVM tests and assemble**

```bash
./gradlew test
./gradlew assembleDebug
```

Expected: tests pass and debug APK builds.

- [x] **Step 5: Commit sensor collection**

```bash
git add app/src/main/java/com/cory/gyroscope2sitting/sensors app/src/main/java/com/cory/gyroscope2sitting/domain app/src/main/java/com/cory/gyroscope2sitting/ui
git commit -m "Add live sensor collection"
```

### Task 5: Shared Chart And Live Screen

**Files:**
- Create: `app/src/main/java/com/cory/gyroscope2sitting/ui/SensorApp.kt`
- Create: `app/src/main/java/com/cory/gyroscope2sitting/ui/components/SensorChart.kt`
- Create: `app/src/main/java/com/cory/gyroscope2sitting/ui/live/LiveScreen.kt`
- Modify: `app/src/main/java/com/cory/gyroscope2sitting/MainActivity.kt`

**Interfaces:**
- Consumes: `SensorChartSeries`.
- Produces: the full `@Composable fun SensorApp()` replacing the Task 1 placeholder.
- Produces: `@Composable fun SensorChart(series: SensorChartSeries, modifier: Modifier = Modifier)`.
- Produces: `@Composable fun LiveScreen(...)` with latest values, event time, estimated frequency, availability state, and recording controls.

- [ ] **Step 1: Implement shared chart component**

Use Compose Canvas with stable dimensions. Render each value dimension as a distinct line and show an empty/unavailable state when no points are present.

- [ ] **Step 2: Implement Live UI**

Show one chart per supported sensor, latest values, event timestamp, estimated sampling frequency, start/stop recording, and export action.

- [ ] **Step 3: Run build verification**

```bash
./gradlew assembleDebug
```

Expected: debug APK builds.

- [ ] **Step 4: Commit Live UI**

```bash
git add app/src/main/java/com/cory/gyroscope2sitting/MainActivity.kt app/src/main/java/com/cory/gyroscope2sitting/ui
git commit -m "Add live sensor dashboard"
```

### Task 6: CSV Export And Replay Screen

**Files:**
- Modify: `app/src/main/java/com/cory/gyroscope2sitting/MainActivity.kt`
- Modify: `app/src/main/java/com/cory/gyroscope2sitting/ui/SensorApp.kt`
- Create: `app/src/main/java/com/cory/gyroscope2sitting/ui/replay/ReplayScreen.kt`

**Interfaces:**
- Consumes: `SensorCsvCodec.encode` and `SensorCsvCodec.decode`.
- Consumes: `ReplayAnalyzer.window` and `ReplayAnalyzer.cursorValues`.
- Produces: SAF create/open document integration for CSV export/import.

- [ ] **Step 1: Wire export through Storage Access Framework**

Use `ActivityResultContracts.CreateDocument("text/csv")` and write the encoded CSV to the selected URI.

- [ ] **Step 2: Wire import through Storage Access Framework**

Use `ActivityResultContracts.OpenDocument()` with `text/*` and parse selected CSV text through `SensorCsvCodec.decode`.

- [ ] **Step 3: Implement Replay UI**

Show imported recording duration, time-window slider, cursor slider, charts from `ReplayAnalyzer.window`, and cursor value readouts from `ReplayAnalyzer.cursorValues`.

- [ ] **Step 4: Run tests and build**

```bash
./gradlew test
./gradlew assembleDebug
```

Expected: all JVM tests pass and debug APK builds.

- [ ] **Step 5: Commit recording and replay UI**

```bash
git add app/src/main/java/com/cory/gyroscope2sitting/MainActivity.kt app/src/main/java/com/cory/gyroscope2sitting/ui app/src/main/java/com/cory/gyroscope2sitting/data
git commit -m "Add CSV recording export and replay"
```

### Task 7: Docs, Evidence, And Real-Device Handoff

**Files:**
- Modify: `docs/architecture/overview.md`
- Modify: `docs/testing/strategy.md`
- Modify: `PROGRESS.md`
- Modify: `MEMORY.md`
- Modify: `NEXT_STEP.md`
- Create: `artifacts/2026-06-22-sensor-realtime-plotting/verification.md`

**Interfaces:**
- Produces: verification evidence with command, exit code, and key output summary.
- Produces: final handoff telling the user to perform real-device testing.

- [ ] **Step 1: Run final local verification**

```bash
./gradlew test
./gradlew assembleDebug
git status --short
```

Expected: tests/build exit 0; remaining changes are explained.

- [ ] **Step 2: Record evidence**

Write `artifacts/2026-06-22-sensor-realtime-plotting/verification.md` with the commands, outcomes, APK path, and real-device testing checklist.

- [ ] **Step 3: Update repository docs**

Replace architecture/testing skeletons with the implemented boundaries and verification commands. Update `PROGRESS.md` with this implementation pass. Update `NEXT_STEP.md` to point to real-device testing if local verification succeeds.

- [ ] **Step 4: Commit docs and evidence**

```bash
git add docs/architecture/overview.md docs/testing/strategy.md PROGRESS.md MEMORY.md NEXT_STEP.md artifacts/2026-06-22-sensor-realtime-plotting/verification.md
git commit -m "Document sensor demo verification"
```

## Execution Truth

```yaml
schema: harness-execution-truth.v1
claims:
  - claim_id: sensor-demo.frozen-contracts
    source_spec: docs/superpowers/specs/2026-06-22-sensor-realtime-plotting-design.md
    source_anchor: frozen_contracts
    source_hash: 7681793abde7
  - claim_id: sensor-demo.acceptance
    source_spec: docs/superpowers/specs/2026-06-22-sensor-realtime-plotting-design.md
    source_anchor: acceptance
    source_hash: 7681793abde7
```

## Completion Checklist

- [ ] Android project scaffold builds.
- [ ] CSV encode/decode contract tests pass.
- [ ] Replay analyzer tests pass.
- [ ] Live mode shows supported sensor availability and realtime charts.
- [ ] Live mode supports start/stop recording and CSV export.
- [ ] Replay mode imports exported CSV and supports time-window plus cursor inspection.
- [ ] `./gradlew test` passes.
- [ ] `./gradlew assembleDebug` passes.
- [ ] Verification evidence is recorded under `artifacts/2026-06-22-sensor-realtime-plotting/`.
- [ ] Repository state docs are updated.
- [ ] User is notified to perform real-device testing with the generated debug APK.
