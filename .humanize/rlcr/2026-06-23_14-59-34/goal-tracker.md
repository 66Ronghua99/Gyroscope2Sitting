# Goal Tracker

<!--
This file tracks the ultimate goal, acceptance criteria, and plan evolution.
It prevents goal drift by maintaining a persistent anchor across all rounds.

RULES:
- IMMUTABLE SECTION: Do not modify after initialization
- MUTABLE SECTION: Update each round, but document all changes
- Every task must be in one of: Active, Completed, or Deferred
- Deferred items require explicit justification
-->

## IMMUTABLE SECTION
<!-- Do not modify after initialization -->

### Ultimate Goal

Implement the first explainable IMU rule-state page in the current Android app so it can show live accelerometer/gyroscope samples, distinguish the currently recorded still-tabletop and tabletop computer-operation micro-vibration contexts, keep explicit state-machine paths for walking and irregular phone movement, and expose the current observation/event/state for later real-data tuning.

## Acceptance Criteria

<!-- Each criterion must be independently verifiable -->

- AC-1: The app has a deterministic rule engine that consumes accelerometer and gyroscope samples and emits a debug snapshot containing key feature values, observation label, event label, and state.
  - Positive Tests (expected to PASS):
    - Replaying trimmed real idle/no-contact accelerometer and gyroscope samples from `artifacts/recordings/sensor-recording-1782135676902.csv` over the configured stable confirmation period emits `OBS_STABLE_STILL`, then `EVT_STILL_CONFIRMED`, then `S_STATIONARY_UNCERTAIN`.
    - Replaying trimmed real computer-operation accelerometer and gyroscope samples from `artifacts/recordings/sensor-recording-1782135515933.csv` and `artifacts/recordings/sensor-recording-1782135576828.csv` over the desk-active confirmation period emits `OBS_STABLE_MICRO_VIBRATION`, then `EVT_DESK_ACTIVE_CONFIRMED`, then `S_DESK_ACTIVE`.
    - Feeding `EVT_MOTION_CONFIRMED` into the state reducer moves eligible states to `S_MOVING`, keeping the walking path implemented before walk recordings are collected.
    - Feeding `EVT_HAND_USE_CONFIRMED` into the state reducer moves eligible states to `S_HAND_USE_UNCERTAIN`, keeping the irregular phone-use path implemented before additional phone-use recordings are collected.
  - Negative Tests (expected to FAIL):
    - A single short vibration spike must not emit `EVT_DESK_ACTIVE_CONFIRMED`.
    - A short phone pickup or orientation change must not emit `EVT_BREAK_CONFIRMED`.
    - Magnetic-field or rotation-vector samples alone must not drive the sedentary rule engine.
    - Fabricated accelerometer or gyroscope waveforms must not be used as classifier acceptance fixtures.

- AC-2: Initial v1 numeric defaults are centralized, named, and explicitly tunable rather than scattered through UI code.
  - Positive Tests (expected to PASS):
    - The default config uses a 2 second short feature window and a 12 second event aggregation horizon made from 6 short windows.
    - The default config confirms desk-active after at least 4 positive micro-vibration windows within the last 6 windows, confirms stillness after at least 5 still windows within the last 6 windows, and confirms motion after at least 3 moving-periodic windows within the last 4 windows.
    - The default config treats stationary-uncertain as a lower confidence state than desk-active by assigning different debug confidence or accumulation weights.
  - Negative Tests (expected to FAIL):
    - Threshold values must not be duplicated inside Compose components.
    - Alert threshold and notification delivery must not be required for this v1 page.

- AC-3: Feature extraction reports transparent short-window values: accelerometer magnitude mean/std, gyroscope RMS, sample count, window duration, and explicit unclear reasons for insufficient or invalid windows.

- AC-4: A new Rules app mode displays live accelerometer/gyroscope values, sampling rates, feature values, observation, event, state, and time since state change from the existing live sensor stream.

- AC-5: Real-recording replay tests and event-level reducer tests cover the initial state-machine logic without synthetic IMU waveform fixtures.

- AC-6: Fresh verification evidence is recorded with `./gradlew test`, `./gradlew assembleDebug`, and artifacts under `artifacts/2026-06-23-mobile-sedentary-rule-model-v1/`.

---

## MUTABLE SECTION
<!-- Update each round with justification for changes -->

### Plan Version: 1 (Updated: Round 0)

#### Plan Evolution Log
<!-- Document any changes to the plan with justification -->
| Round | Change | Reason | Impact on AC |
|-------|--------|--------|--------------|
| 0 | Initial plan | - | - |

#### Active Tasks
<!-- Mainline tasks only: each task must directly advance the current round objective and carry routing metadata -->
| Task | Target AC | Status | Tag | Owner | Notes |
|------|-----------|--------|-----|-------|-------|
| task1: Add domain contract tests and replay fixtures for existing real idle/no-contact and computer-operation recordings | AC-1, AC-5 | completed_pending_review | coding | claude | Red test failed for missing rule-engine API; focused test now passes |
| task2: Implement centralized config, feature extraction, observation classification, event aggregation, and state transition reducer | AC-1, AC-2, AC-3, AC-5 | completed_pending_review | coding | claude | Focused test, full JVM test, and debug assemble passed |
| task3: Wire live samples into remembered rule-engine state without changing sensor repository ownership | AC-4 | pending | coding | claude | Later round |
| task4: Add Compose Rules page and third app mode | AC-4 | pending | coding | claude | Later round |
| task5: Run verification gates, store evidence, and sync repository state docs | AC-6 | pending | coding | claude | Final implementation round |
| task6: Compare thresholds after new real-device recordings for walk, irregular phone-use, desk-active, and idle sessions | AC-2, AC-3 | pending | analyze | codex | Deferred until new recordings exist |

### Blocking Side Issues
<!-- Only issues that directly block current mainline progress belong here -->
| Issue | Discovered Round | Blocking AC | Resolution Path |
|-------|-----------------|-------------|-----------------|

### Queued Side Issues
<!-- Non-blocking issues stay queued and must NOT replace the round objective -->
| Issue | Discovered Round | Why Not Blocking | Revisit Trigger |
|-------|-----------------|------------------|-----------------|
| BitLesson selector returned placeholder text for an empty knowledge base instead of explicit NONE | 0 | No reusable lessons exist, so this does not affect implementation choices | If selector output is required by a hook or future round |

### Completed and Verified
<!-- Only move tasks here after Codex verification -->
| AC | Task | Completed Round | Verified Round | Evidence |
|----|------|-----------------|----------------|----------|
| AC-1, AC-5 | task1, task2 Round 0 domain foundation | 0 | pending Codex review | `artifacts/2026-06-23-mobile-sedentary-rule-model-v1/round-0-verification.md` |

### Explicitly Deferred
<!-- Items here require strong justification -->
| Task | Original AC | Deferred Since | Justification | When to Reconsider |
|------|-------------|----------------|---------------|-------------------|
| task6: Compare thresholds after new real-device recordings | AC-2, AC-3 | 0 | Walk and additional irregular phone-use recordings do not exist yet; current implementation must only mark those thresholds as placeholders | After labeled walk and phone-use recordings are added |
