# Memory

## Stable Notes

- This repository was initialized from the local Harness bootstrap pack.
- Required bootstrap files are `AGENTS.md`, `PROGRESS.md`, `MEMORY.md`, `NEXT_STEP.md`, plus `docs/superpowers/templates/`.
- Template files under `docs/superpowers/templates/` define the required document shape.
- Harness skills define governance standards; Superpowers drives workflow execution.
- `harness:doc-health` owns repository truth and pointer consistency.
- `harness:lint-test-design` owns lint/test invariant and hardgate design.
- `harness:refactor` owns architecture-drift review and refactor governance.
- The Android demo's local gates are `./gradlew test` and `./gradlew assembleDebug`.
- The debug APK path is `app/build/outputs/apk/debug/app-debug.apk`.
- CSV replay depends on the frozen required columns in the first product spec; do not rename them casually.
- Rotation-vector events with more than four values are surfaced as sensor errors in the first release rather than silently truncated.
- Cold-start hand-use is an explicit state-machine path: `UNKNOWN + HAND_USE_CONFIRMED` transitions to `HAND_USE_UNCERTAIN`.

## Working Heuristics

- Keep repository-local docs ahead of implementation drift.
- Encode repeated review feedback into templates, lint, tests, or recurring refactor work.
- Prefer explicit failure semantics over silent fallback behavior.
- Route stale docs to `harness:doc-health`, enforceable recurring issues to `harness:lint-test-design`, and architecture erosion to `harness:refactor`.
- Use real-device testing for final sensor behavior because JVM tests cannot prove physical sensor availability or chart movement.
