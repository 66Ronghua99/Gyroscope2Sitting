# Round 0 Contract

## Mainline Objective

Implement the Android-free domain rule engine foundation with real-recording replay tests for the two currently available contexts: idle/no-contact tabletop and computer-operation tabletop micro-vibration.

## Target ACs

- AC-1: Deterministic rule engine emits feature snapshot, observation, event, and state.
- AC-5: Real-recording replay tests and event-level reducer tests cover the first state-machine logic without synthetic IMU waveform fixtures.

## Blocking Side Issues In Scope

- None known.

## Queued Side Issues Out Of Scope

- BitLesson selector returned placeholder text for an empty knowledge base instead of explicit `NONE`.
- Compose Rules page and app mode wiring are out of this round.
- New walk and irregular phone-use recording analysis is out of this round because those recordings do not exist yet.

## Round Success Criteria

- Domain tests are written before production rule-engine code and first fail for missing rule-engine API.
- Rule engine code is Android-free and consumes existing `SensorSample` values.
- Existing real recordings can be replayed through the engine and classify idle/no-contact as `S_STATIONARY_UNCERTAIN` and computer-operation as `S_DESK_ACTIVE`.
- Event-level reducer tests cover `EVT_MOTION_CONFIRMED`, `EVT_HAND_USE_CONFIRMED`, and `EVT_ACTIVITY_LOST`.
- Focused JVM tests for the new domain rule engine pass.
