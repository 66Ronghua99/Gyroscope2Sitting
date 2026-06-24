# Progress

## Active Milestone

M0: Establish repository context, first approved spec, and first invariant baseline.

## Done

- Repository bootstrapped with the governance-only Harness skeleton
- Bootstrap validated with `harness-bootstrap/scripts/validate_bootstrap.sh`
- Project context updated with the Android no-permission sensor realtime plotting demo intent
- Drafted the first product spec for the Android no-permission sensor realtime plotting demo
- User approved the first product spec for implementation planning
- Wrote the first implementation plan and checklist
- Implemented Android Compose scaffold, Live sensor dashboard, CSV recording/export, and CSV replay view
- Added JVM tests for CSV codec, replay analyzer, recording reducer, and scaffold contract
- Ran local verification: `./gradlew test` and `./gradlew assembleDebug`
- Recorded validation evidence under `artifacts/2026-06-22-sensor-realtime-plotting/`
- Analyzed three real-device tabletop recordings for sedentary-behavior signal
  potential; evidence is under `artifacts/recordings-analysis/`
- Started RLCR for the mobile sedentary rule-model v1 implementation plan
- Implemented the Round 0 Android-free domain rule engine foundation with
  real-recording replay tests for idle/no-contact and computer-operation
  tabletop recordings
- Completed Round 1 RLCR implementation for the live Rules mode: the existing
  live sensor stream now feeds the rule engine, the app has a Rules tab, and
  the page displays live accelerometer/gyroscope samples plus rule feature,
  observation, event, state, and weight values
- Documented the exact labeled real-device recordings needed to unblock task6
  threshold analysis in
  `artifacts/2026-06-23-mobile-sedentary-rule-model-v1/required-recordings-for-task6.md`
- Analyzed the new labeled real-device recordings for active-desk,
  desk-still, hand-use, walk, and pocket-sit contexts; evidence is under
  `artifacts/2026-06-23-mobile-sedentary-rule-model-v1/round-3-threshold-analysis.md`
- Tuned the v1 rule defaults from real recordings and added replay tests that
  cover walk, hand-use, active-desk, desk-still, and pocket-sit behavior
- Ran the required Humanize ask-codex analysis route for task6 and integrated
  the missing sample-count, sensor-count, window-duration, and acceleration
  mean ranges into the threshold analysis artifact
- Round 4 Codex alignment review accepted task6 and closed all original
  acceptance criteria for the mobile sedentary rule-model v1 implementation
  plan
- Fixed the Round 5 code-review P2 issue so `ACTIVITY_LOST` wins before
  `STILL_CONFIRMED` when desk-active micro-vibration becomes still; evidence is
  under
  `artifacts/2026-06-23-mobile-sedentary-rule-model-v1/round-5-review-fix-verification.md`
- Humanize RLCR for the mobile sedentary rule-model v1 implementation reached
  complete state after code review, finalize, and methodology-analysis gates
  passed
- Fixed a cold-start Rules-page state-machine gap so
  `HAND_USE_CONFIRMED` can move `UNKNOWN` to `HAND_USE_UNCERTAIN`; evidence is
  under
  `artifacts/2026-06-24-cold-start-handuse-state-machine-verification.md`

## In Progress

- Real-device smoke testing
- Preliminary tabletop sedentary-signal validation

## Pending

- Review real-device results and fix device-only issues
