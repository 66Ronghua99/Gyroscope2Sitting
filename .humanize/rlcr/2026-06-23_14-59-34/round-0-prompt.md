Read and execute below with ultrathink

## Goal Tracker Setup (REQUIRED FIRST STEP)

Before starting implementation, you MUST initialize the Goal Tracker:

1. Read @/home/ronghua/codes/Gyroscope2Sitting/.humanize/rlcr/2026-06-23_14-59-34/goal-tracker.md
2. If the "Ultimate Goal" section says "[To be extracted...]", extract a clear goal statement from the plan
3. If the "Acceptance Criteria" section says "[To be defined...]", define 3-7 specific, testable criteria
4. Populate the "Active Tasks" table with MAINLINE tasks from the plan, mapping each to an AC and filling Tag/Owner
5. Record any already-known side issues in either "Blocking Side Issues" or "Queued Side Issues"
6. Write the updated goal-tracker.md

## Round Contract Setup (REQUIRED BEFORE CODING)

Before starting implementation, create @/home/ronghua/codes/Gyroscope2Sitting/.humanize/rlcr/2026-06-23_14-59-34/round-0-contract.md with:

1. **One mainline objective** for this round
2. **Target ACs** (1-2 ACs only)
3. **Blocking side issues in scope** for this round
4. **Queued side issues out of scope** for this round
5. **Round success criteria**

Use this contract to keep the round focused. Do NOT let non-blocking bugs or cleanup work replace the mainline objective.

**IMPORTANT**: The IMMUTABLE SECTION can only be modified in Round 0. After this round, it becomes read-only.

---

## Implementation Plan

For all tasks that need to be completed, please use the Task system (TaskCreate, TaskUpdate, TaskList).

Every task MUST start with exactly one lane tag:
- `[mainline]` for plan-derived work that directly advances the round objective
- `[blocking]` for issues that prevent the mainline objective from succeeding safely
- `[queued]` for non-blocking bugs, cleanup, or follow-up work

Rules:
- `[mainline]` tasks are the primary success condition for the round
- `[blocking]` tasks may be resolved in the round only if they truly block mainline progress
- `[queued]` tasks must NOT become the round objective and do NOT need to be cleared before moving on
- If a new issue is not blocking the current objective, tag it `[queued]` and keep moving on the mainline

## Task Tag Routing (MUST FOLLOW)

Each task must have one routing tag from the plan: `coding` or `analyze`.

- Tag `coding`: Claude executes the task directly.
- Tag `analyze`: Claude must execute via `/humanize:ask-codex`, then integrate Codex output.
- Keep Goal Tracker "Active Tasks" columns **Tag** and **Owner** aligned with execution (`coding -> claude`, `analyze -> codex`).
- If a task has no explicit tag, default to `coding` (Claude executes directly).

---
doc_type: plan
status: draft
implements:
  - docs/project/mobile_sedentary_rule_model_v1.md
verified_by: []
supersedes: []
related:
  - docs/architecture/overview.md
  - docs/testing/strategy.md
  - artifacts/recordings-analysis/analysis.md
---

# Mobile Sedentary Rule Model v1 Implementation Plan

## Goal Description

Implement the first explainable IMU rule-state page in the current Android app so it can show live accelerometer/gyroscope samples, distinguish the currently recorded still-tabletop and tabletop computer-operation micro-vibration contexts, keep explicit state-machine paths for walking and irregular phone movement, and expose the current observation/event/state for later real-data tuning.

## Acceptance Criteria

Following TDD philosophy, each criterion includes positive and negative tests for deterministic verification.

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

- AC-3: The feature extraction layer calculates transparent values that can be compared against recordings later.
  - Positive Tests (expected to PASS):
    - For each short window, the engine reports accelerometer magnitude mean, accelerometer magnitude standard deviation, gyroscope RMS, dominant acceleration period hint or zero-crossing proxy, sample count, and window duration.
    - Windows missing enough accelerometer or gyroscope samples report `OBS_UNCLEAR`.
  - Negative Tests (expected to FAIL):
    - Empty windows must not be classified as stable, moving, or desk-active.
    - Samples with non-monotonic elapsed time must be rejected or ignored with an explicit debug reason.

- AC-4: The new UI page is reachable from the existing app mode switch and displays only live values and current classification state.
  - Positive Tests (expected to PASS):
    - The mode switch includes a third mode, such as `Rules`, next to `Live` and `Replay`.
    - The Rules page shows latest accelerometer values, latest gyroscope values, sampling frequency, short-window feature values, current observation, current event, current state, and time since last state change.
    - The page updates from the same live sensor stream already used by the Live page.
  - Negative Tests (expected to FAIL):
    - The Rules page must not implement reminder notifications, background services, account state, or long-term persistence.
    - The Rules page must not parse CSV or register Android sensor listeners directly.

- AC-5: Real-recording replay tests and event-level reducer tests cover the first state-machine logic without requiring a physical device.
  - Positive Tests (expected to PASS):
    - Existing real recordings cover still tabletop and desk-active micro-vibration classification.
    - Transition tests verify that `EVT_ACTIVITY_LOST` moves `S_DESK_ACTIVE` to `S_STATIONARY_UNCERTAIN`.
    - Transition tests verify that `EVT_HAND_USE_CONFIRMED` pauses desk-active classification without resetting a break.
    - Transition tests verify that `EVT_MOTION_CONFIRMED` moves eligible states to `S_MOVING`.
  - Negative Tests (expected to FAIL):
    - `EVT_BREAK_CONFIRMED` must require sustained moving-periodic evidence rather than a single irregular phone-use burst.
    - State transitions outside the declared table must keep the prior state or move through the explicit unknown/uncertain path.
    - Walking threshold claims must not be treated as validated until a labeled walk recording is added.

- AC-6: Local verification evidence is fresh and recorded.
  - Positive Tests (expected to PASS):
    - `./gradlew test` passes after the rule engine and UI scaffold tests are added.
    - `./gradlew assembleDebug` passes after the new page is wired.
    - Evidence is recorded under `artifacts/2026-06-23-mobile-sedentary-rule-model-v1/`.
  - Negative Tests (expected to FAIL):
    - Completion must not be claimed if either local gate fails.
    - Completion must not be claimed without noting whether real-device smoke testing was performed.

## Path Boundaries

### Upper Bound (Maximum Acceptable Scope)

The implementation may include a small domain-level rule engine, centralized default config, deterministic replay tests using existing real recordings, event-level state reducer tests, a Compose Rules page, and minimal replay helper reuse if it directly supports engine tests. It may display debug scores and feature values to make threshold tuning easier.

### Lower Bound (Minimum Acceptable Scope)

The implementation must classify the two currently recorded situations from live accelerometer and gyroscope input: still tabletop and tabletop computer-operation micro-vibration. It must also implement explicit walking and irregular phone-use state-machine paths so those states can be exercised by live use and calibrated once labeled recordings are captured. It must expose the current classification on a new app page and include JVM tests for real-recording classification plus state transitions.

### Allowed Choices

- Can use: Kotlin domain models, pure JVM rule/state-machine classes, existing `SensorSample` and `SupportedSensor`, existing Compose Material3 UI, checked-in real CSV recordings and trimmed replay fixtures, configurable constants in one domain config object.
- Can use: simple time-domain heuristics for v1 instead of FFT, as long as feature names and thresholds are explicit.
- Cannot use: background services, notification/reminder implementation, ML model inference, remote config, database persistence, new permissions, CSV schema changes, UI-side sensor registration, fabricated IMU waveform fixtures for threshold validation, or silent fallback classification that hides invalid data.

## Feasibility Hints and Suggestions

### Conceptual Approach

Use a pure Kotlin engine with three layers matching the draft:

1. Short-window feature extraction groups live accelerometer and gyroscope samples into 2 second windows.
2. Observation classification maps features to one of the v1 observation labels.
3. Event aggregation keeps a rolling observation history and emits events consumed by a state reducer.

Suggested v1 default values, treated as tuning seeds rather than final physiology claims. The desk-active and still defaults should be initially checked against the existing real recordings; walking and irregular phone-use defaults are placeholders until labeled recordings exist.

| Parameter | Default | Rationale |
|---|---:|---|
| `shortWindowMs` | `2_000` | Long enough for stable energy estimates, short enough for visible debug updates. |
| `aggregationWindows` | `6` | Roughly 12 seconds of evidence for stable states. |
| `deskActiveRequiredWindows` | `4` | Requires repeated micro-vibration, not a single tap. |
| `stillRequiredWindows` | `5` | Stillness should be steadier than desk-active. |
| `motionRequiredWindows` | `3 of last 4` | Walking should switch faster than sedentary evidence. |
| `handUseRequiredWindows` | `3 of last 5` | Irregular use should be visible but not triggered by one adjustment. |
| `breakRequiredWindows` | `8 of last 10` | Effective break should require sustained movement. |
| `stableAccelStdMax` | `0.08 m/s^2` | Initial stable-phone acceleration magnitude threshold. |
| `stableGyroRmsMax` | `0.035 rad/s` | Initial stable-phone angular energy ceiling. |
| `microAccelStdMin` | `0.003 m/s^2` | Initial lower bound to separate micro-vibration from perfect stillness. |
| `microGyroRmsMin` | `0.002 rad/s` | Initial lower bound to detect keyboard/mouse desk vibration. |
| `movingAccelStdMin` | `0.7 m/s^2` | Placeholder walking/carrying movement threshold; not validated until walk data is recorded. |
| `movingGyroRmsMin` | `0.25 rad/s` | Placeholder angular movement threshold for carried motion; not validated until walk data is recorded. |
| `irregularAccelStdMin` | `0.18 m/s^2` | Placeholder hand-use movement threshold below walking; tune with future phone-use recordings. |
| `irregularGyroRmsMin` | `0.08 rad/s` | Placeholder hand-use angular threshold below walking; tune with future phone-use recordings. |
| `deskActiveWeight` | `1.0` | Debug score weight for high-confidence desk activity. |
| `stationaryUncertainWeight` | `0.2` | Debug score weight for still but ambiguous context. |
| `handUseWeight` | `0.0` | Phone use pauses sedentary confidence. |

One possible observation priority:

```text
if insufficient samples:
    OBS_UNCLEAR
else if walking energy and periodic proxy pass:
    OBS_MOVING_PERIODIC
else if irregular movement energy pass:
    OBS_MOVING_IRREGULAR
else if stable envelope and micro-vibration floor pass:
    OBS_STABLE_MICRO_VIBRATION
else if stable envelope pass:
    OBS_STABLE_STILL
else:
    OBS_UNCLEAR
```

### Relevant References

- `docs/project/mobile_sedentary_rule_model_v1.md` - Draft state semantics and state transition table.
- `docs/architecture/overview.md` - Current repository boundaries.
- `app/src/main/java/com/cory/gyroscope2sitting/domain/SensorModels.kt` - Existing domain sample models.
- `app/src/main/java/com/cory/gyroscope2sitting/ui/SensorApp.kt` - Current app mode switch and live sample collection.
- `app/src/main/java/com/cory/gyroscope2sitting/ui/live/LiveScreen.kt` - Current live sensor display style.
- `app/src/test/java/com/cory/gyroscope2sitting/` - Existing JVM test layout.

## Dependencies and Sequence

### Milestones

1. Domain rule contract and red tests
   - Define observation, event, state, feature snapshot, debug snapshot, and config models.
   - Add replay tests for existing real idle/no-contact and computer-operation recordings.
   - Add reducer tests for walking and irregular phone-use event paths without fabricating IMU waveforms.
   - Add tests for invalid or insufficient sample windows.

2. Rule engine implementation
   - Implement feature extraction for accelerometer magnitude and gyroscope RMS.
   - Implement observation classification using centralized defaults.
   - Implement rolling event aggregation and state transition reducer.
   - Add state transition tests for activity loss, hand use, motion, and effective break.

3. App integration
   - Feed the existing live sample stream into the rule engine.
   - Add `Rules` to the app mode switch.
   - Build a compact Compose page that displays live sample values and the latest rule snapshot.

4. Verification and handoff
   - Run focused tests while implementing.
   - Run `./gradlew test`.
   - Run `./gradlew assembleDebug`.
   - Record evidence and update `PROGRESS.md`, `MEMORY.md` if new stable lessons exist, and `NEXT_STEP.md`.

## Task Breakdown

Each task must include exactly one routing tag:
- `coding`: implemented by Claude
- `analyze`: executed via Codex (`/humanize:ask-codex`)

| Task ID | Description | Target AC | Tag (`coding`/`analyze`) | Depends On |
|---------|-------------|-----------|----------------------------|------------|
| task1 | Add domain contract tests and replay fixtures for the existing real idle/no-contact and computer-operation recordings | AC-1, AC-5 | coding | - |
| task2 | Implement centralized config, feature extraction, observation classification, event aggregation, and state transition reducer | AC-1, AC-2, AC-3, AC-5 | coding | task1 |
| task3 | Add app-level wiring so live samples update a remembered rule-engine state without changing sensor repository ownership | AC-4 | coding | task2 |
| task4 | Add the Compose Rules page and third app mode | AC-4 | coding | task3 |
| task5 | Run verification gates, store evidence, and sync repository state docs | AC-6 | coding | task4 |
| task6 | After new real-device recordings, compare thresholds against captured walk, irregular phone-use, desk-active, and idle sessions | AC-2, AC-3 | analyze | task5 |

## Claude-Codex Deliberation

### Agreements

- The first implementation should be rule-based, explainable, and easy to tune from displayed feature values.
- The v1 page should avoid reminder delivery and long-term persistence because the user asked only for live sampling values and state judgment.
- The initial thresholds are tuning defaults, not claims that will remain valid across phones, desks, rooms, typing styles, walking styles, or phone-use patterns.
- Walking should remain an explicit first-version state path, but its numeric threshold validation waits for labeled walk recordings.
- Existing real recordings should drive the first implementation checks for still tabletop and computer-operation desk activity.

### Resolved Disagreements

- Scope of sedentary scoring: the draft includes active and possible sedentary scores, but the requested UI only needs live sampling values and state judgment. Resolution: include optional debug weights in the engine snapshot if cheap, but do not implement alerts or product reminders in this plan.
- Frequency analysis complexity: the draft allows future classifiers or richer signal processing. Resolution: start with time-domain energy and real-recording replay for the currently available states, and keep walk/phone-use thresholds explicitly marked as unvalidated until recordings are collected.

### Convergence Status

- Final Status: `converged`

## Pending User Decisions

- DEC-1: Whether the plan may be treated as approved for implementation immediately.
  - Claude Position: Proceed after user approval because this is a new feature and the repository policy prefers frozen scope before coding.
  - Codex Position: The plan is implementable as written; first thresholds should be treated as tunable defaults.
  - Tradeoff Summary: Immediate implementation is faster, while explicit approval reduces later scope drift around alerts, scoring, and threshold semantics.
  - Decision Status: `PENDING`

- DEC-2: Whether to keep v1 text labels developer-oriented or convert them into Chinese user-facing labels on the Rules page.
  - Claude Position: Use developer-oriented enum labels plus short Chinese captions only if they fit cleanly.
  - Codex Position: Use enum labels for tuning because they match tests and recordings.
  - Tradeoff Summary: Developer labels are easier to debug; Chinese labels are easier to read during real-device experiments.
  - Decision Status: `PENDING`

## Implementation Notes

### Code Style Requirements

- Implementation code and comments must NOT contain plan-specific terminology such as "AC-", "Milestone", "Step", "Phase", or similar workflow markers.
- Use descriptive, domain-appropriate names such as `SedentaryRuleEngine`, `MotionObservation`, `MotionEvent`, `SedentaryState`, and `MotionFeatureSnapshot`.
- Keep the rule engine Android-free so JVM tests can cover it.
- Keep thresholds in one config type with defaults and avoid duplicating numeric literals in UI code.
- Prefer explicit invalid-data reasons over broad fallback classifications.

---

## BitLesson Selection (REQUIRED FOR EACH TASK)

Before executing each task or sub-task, you MUST:

1. Read @/home/ronghua/codes/Gyroscope2Sitting/.humanize/bitlesson.md
2. Run `bitlesson-selector` for each task/sub-task to select relevant lesson IDs
3. Follow the selected lesson IDs (or `NONE`) during implementation

Include a `## BitLesson Delta` section in your summary with:
- Action: none|add|update
- Lesson ID(s): NONE or comma-separated IDs
- Notes: what changed and why (required if action is add or update)

Reference: @/home/ronghua/codes/Gyroscope2Sitting/.humanize/bitlesson.md

---

## Goal Tracker Rules

Throughout your work, you MUST maintain the Goal Tracker:

1. **Before starting a round**: Re-anchor on the original plan and current round contract
2. **Before starting a task**: Mark the relevant mainline task as "in_progress" in Active Tasks
   - Confirm Tag/Owner routing is correct before execution
3. **Active Tasks** are MAINLINE tasks only - side issues do not belong there
4. **Blocking Side Issues** are reserved for issues that truly stop mainline progress
5. **Queued Side Issues** are non-blocking and must not take over the round
6. **After completing a mainline task**: Move it to "Completed and Verified" with evidence (but mark as "pending verification")
7. **If you discover the plan has errors**:
   - Do NOT silently change direction
   - Add entry to "Plan Evolution Log" with justification
   - Explain how the change still serves the Ultimate Goal
8. **If you need to defer a task**:
   - Move it to "Explicitly Deferred" section
   - Provide strong justification
   - Explain impact on Acceptance Criteria
9. **If you discover new issues**:
   - Add to "Blocking Side Issues" only if mainline progress is blocked
   - Otherwise add to "Queued Side Issues" or keep them as `[queued]` tasks/backlog

---

Note: You MUST NOT try to exit `start-rlcr-loop` loop by lying or edit loop state file or try to execute `cancel-rlcr-loop`

After completing the work, please:
0. If you have access to the `code-simplifier` agent, use it to review and optimize the code you just wrote
1. Finalize @/home/ronghua/codes/Gyroscope2Sitting/.humanize/rlcr/2026-06-23_14-59-34/goal-tracker.md (this is Round 0, so you are initializing it - see "Goal Tracker Setup" above)
2. Write your round contract into @/home/ronghua/codes/Gyroscope2Sitting/.humanize/rlcr/2026-06-23_14-59-34/round-0-contract.md
3. Commit your changes with a descriptive commit message
4. Write your work summary into @/home/ronghua/codes/Gyroscope2Sitting/.humanize/rlcr/2026-06-23_14-59-34/round-0-summary.md
