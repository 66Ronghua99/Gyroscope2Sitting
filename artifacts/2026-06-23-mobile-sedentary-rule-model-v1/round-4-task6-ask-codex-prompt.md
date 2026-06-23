# Round 4 Task6 Ask-Codex Prompt

You are reviewing task6 of
`docs/superpowers/plans/2026-06-23-mobile-sedentary-rule-model-v1-implementation.md`.

Task6 is the `analyze` task:

> After new real-device recordings, compare thresholds against captured walk,
> irregular phone-use, desk-active, and idle sessions.

Use the current repository state as source of truth. Important files:

- `artifacts/recordings/`
- `app/src/main/java/com/cory/gyroscope2sitting/domain/SedentaryRuleEngine.kt`
- `app/src/test/java/com/cory/gyroscope2sitting/domain/SedentaryRuleEngineTest.kt`
- `artifacts/2026-06-23-mobile-sedentary-rule-model-v1/round-3-threshold-analysis.md`
- `artifacts/2026-06-23-mobile-sedentary-rule-model-v1/round-3-verification.md`

Please independently assess whether the current Round 3 tuning is justified by
the real recordings and whether task6 is technically satisfied after the
remaining analysis fields are added.

Required checks:

1. Confirm the analysis uses real recordings, not synthetic threshold fixtures.
2. Compare the labeled recording categories: active-desk, desk-still, hand-use,
   walk, and pocket-sit.
3. Evaluate the current tuned defaults:
   - `stableGyroRmsMax = 0.004f`
   - `movingAccelStdMin = 1.5f`
   - `movingGyroRmsMin = 0.7f`
   - `MOVING_PERIODIC` requires both acceleration and gyroscope movement energy.
4. Say whether you recommend any production-code threshold or logic changes.
5. Identify any missing analysis fields required by AC-3, especially
   sample-count and window-duration ranges.
6. State the replay-test and verification evidence you expect before task6 can
   be accepted.

Return a concise review with:

- Verdict
- Threshold assessment
- Missing fields or evidence
- Recommended next actions
