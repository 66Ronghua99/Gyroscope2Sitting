# Round 3 Threshold Analysis

## Input Recordings

All files are real-device recordings under `artifacts/recordings/`. No
synthetic IMU data was used for classifier threshold validation.

| Label | Files | Plan Category |
|---|---:|---|
| `activedesk` | 3 | desk-active computer operation |
| `deskstill` | 1 | idle/no-contact tabletop |
| `handuse` | 2 | irregular phone-use |
| `walk` | 2 | walking/carrying |
| `pocketsit` | 1 | extra negative/context sample |

The analysis trims the first and last 3 seconds of each recording, sorts by
`elapsed_ms` and sensor type, and uses the same 2 second window size as
`SedentaryRuleEngine`.

User-provided collection context:

- `walk`: walking with the phone in a pocket and walking while hand-held.
- `activedesk`: phone on the desk while naturally operating a laptop.
- `deskstill`: phone on the desk without touching the desk.
- `pocketsit`: phone in a pocket while seated; treated as a contextual
  negative sample, not a required core state.
- Device model was not provided separately; sensor names are preserved in the
  CSV files.

## Feature Ranges By Label

Each range is `Min / P10 / Median / P90 / Max`.

| Label | Windows | Accel Std Min/P10/Median/P90/Max | Gyro RMS Min/P10/Median/P90/Max | Crossings Min/P10/Median/P90/Max |
|---|---:|---|---|---|
| `activedesk` | 73 | 0.003830 / 0.004748 / 0.008398 / 0.028311 / 0.056840 | 0.000968 / 0.001071 / 0.001619 / 0.002585 / 0.005499 | 36 / 41 / 46 / 55 / 68 |
| `deskstill` | 10 | 0.003575 / 0.003665 / 0.004067 / 0.004509 / 0.004629 | 0.000954 / 0.000998 / 0.001052 / 0.001105 / 0.001154 | 38 / 44.3 / 47.5 / 54 / 63 |
| `handuse` | 48 | 0.009491 / 0.025479 / 0.352694 / 1.309142 / 1.666980 | 0.001161 / 0.001616 / 0.372233 / 1.432688 / 2.688889 | 8 / 18 / 27 / 46 / 52 |
| `pocketsit` | 30 | 0.006403 / 0.007158 / 0.016461 / 0.092555 / 0.466045 | 0.002344 / 0.002758 / 0.022159 / 0.142415 / 0.527402 | 17 / 21.7 / 32.5 / 43.1 / 45 |
| `walk` | 11 | 1.571094 / 1.822670 / 3.757959 / 4.391419 / 5.915329 | 0.721495 / 0.846343 / 1.871254 / 2.160583 / 3.376521 | 6 / 7 / 17 / 19 / 24 |

## Sample And Window Ranges By Label

Each range is `Min / P10 / Median / P90 / Max`.

| Label | Total Samples | Acc Samples | Gyro Samples | Window Duration Ms | Accel Mean |
|---|---|---|---|---|---|
| `activedesk` | 197 / 198 / 198 / 198 / 198 | 99 / 99 / 99 / 99 / 99 | 98 / 99 / 99 / 99 / 99 | 2002 / 2009 / 2009 / 2010 / 2010 | 9.752840 / 9.754030 / 9.756550 / 9.788212 / 9.788834 |
| `deskstill` | 198 / 198 / 198 / 198 / 198 | 99 / 99 / 99 / 99 / 99 | 99 / 99 / 99 / 99 / 99 | 2009 / 2009 / 2010 / 2010 / 2010 | 9.755570 / 9.756082 / 9.756731 / 9.757356 / 9.757587 |
| `handuse` | 197 / 198 / 198 / 198 / 198 | 99 / 99 / 99 / 99 / 99 | 98 / 99 / 99 / 99 / 99 | 2001 / 2009 / 2009 / 2010 / 2010 | 9.691234 / 9.771924 / 9.793083 / 9.851050 / 9.977461 |
| `pocketsit` | 198 / 198 / 198 / 198 / 198 | 99 / 99 / 99 / 99 / 99 | 99 / 99 / 99 / 99 / 99 | 2009 / 2009 / 2009 / 2010 / 2010 | 9.812979 / 9.814017 / 9.815354 / 9.819085 / 9.901526 |
| `walk` | 198 / 198 / 198 / 198 / 198 | 99 / 99 / 99 / 99 / 99 | 99 / 99 / 99 / 99 / 99 | 2009 / 2009 / 2009 / 2010 / 2010 | 9.638659 / 9.791737 / 10.647765 / 11.430932 / 11.671200 |

## Baseline Rule Outcomes

The previous defaults already kept tabletop and walk paths alive, but they
over-classified irregular phone-use because `MOVING_PERIODIC` accepted either
high accelerometer energy or high gyroscope energy when crossings were present.
Crossings alone are noisy in these recordings and are not enough to separate
walking from hand-use.

| Label/File | Baseline Final State | Main Problem |
|---|---|---|
| `activedesk` files | `DESK_ACTIVE` | Acceptable |
| `deskstill` file | `STATIONARY_UNCERTAIN` | Acceptable |
| `walk` files | `MOVING` | Acceptable |
| `handuse-1782203808251` | `STABLE_CANDIDATE` | Emitted `BREAK_CONFIRMED` from phone-use movement |
| `handuse-1782203927736` | `DESK_ACTIVE` | Ended as desk-active instead of hand-use uncertain |
| `pocketsit` file | `DESK_ACTIVE` | Pocket sitting was falsely confirmed as desk-active |

## Tuned Defaults And Logic

The accepted v1 tuning is intentionally conservative and centralized in
`SedentaryRuleConfig.default()`:

| Parameter / Rule | Previous | Tuned | Reason |
|---|---:|---:|---|
| `stableGyroRmsMax` | 0.035 | 0.004 | Real desk-active max was 0.005499 with most windows below 0.002585; pocket-sit median was 0.022159, so the old stable envelope was too broad. |
| `movingAccelStdMin` | 0.7 | 1.5 | Walk min was 1.571094; hand-use P90 was 1.309142. |
| `movingGyroRmsMin` | 0.25 | 0.7 | Walk min was 0.721495; hand-use still has some high-gyro bursts, so this is used with acceleration, not alone. |
| `MOVING_PERIODIC` energy gate | accel OR gyro | accel AND gyro | Real hand-use can have high gyro or high acceleration bursts; walking in this dataset has both sustained acceleration and angular energy. |

The irregular movement thresholds remain at `0.18` acceleration std and `0.08`
gyro RMS so hand-use stays visible as `MOVING_IRREGULAR` rather than becoming
unclear.

## Ask-Codex Analysis

The task6 analyze route was run with Humanize ask-codex. Prompt and raw output:

- `artifacts/2026-06-23-mobile-sedentary-rule-model-v1/round-4-task6-ask-codex-prompt.md`
- `artifacts/2026-06-23-mobile-sedentary-rule-model-v1/round-4-task6-ask-codex-analysis.md`

Codex's conclusion:

- The analysis uses real CSV recordings and not synthetic threshold fixtures.
- The tuned defaults are defensible for v1 and no mandatory production
  threshold or logic change is recommended for task6 acceptance.
- Hand-use is not purely irregular: one hand-use file still has 3
  `MOVING_PERIODIC` windows and transient `DESK_ACTIVE_CONFIRMED` events before
  ending correctly as `HAND_USE_UNCERTAIN`.
- The remaining required integration work was to report sample-count,
  accelerometer/gyroscope sample-count, window-duration, and acceleration mean
  ranges. Those fields are included above.

## Tuned Rule Outcomes

| File | Tuned Final State | Key Observations / Events |
|---|---|---|
| `sensor-recording-activedesk-1782135515933.csv` | `DESK_ACTIVE` | 19 `STABLE_MICRO_VIBRATION`; 16 `DESK_ACTIVE_CONFIRMED` |
| `sensor-recording-activedesk-1782135576828.csv` | `DESK_ACTIVE` | 14 `STABLE_MICRO_VIBRATION`, 8 `STABLE_STILL`, 1 `UNCLEAR`; 9 `DESK_ACTIVE_CONFIRMED` |
| `sensor-recording-activedesk-1782214949906.csv` | `DESK_ACTIVE` | 30 `STABLE_MICRO_VIBRATION`, 1 `UNCLEAR`; 27 `DESK_ACTIVE_CONFIRMED` |
| `sensor-recording-deskstill-1782135676902.csv` | `STATIONARY_UNCERTAIN` | 10 `STABLE_STILL`; 6 `STILL_CONFIRMED` |
| `sensor-recording-handuse-1782203808251.csv` | `HAND_USE_UNCERTAIN` | 23 `MOVING_IRREGULAR`, 3 `MOVING_PERIODIC`, 6 `STABLE_MICRO_VIBRATION`, 2 `UNCLEAR`; 22 `HAND_USE_CONFIRMED`, 3 `DESK_ACTIVE_CONFIRMED`; no `BREAK_CONFIRMED` |
| `sensor-recording-handuse-1782203927736.csv` | `HAND_USE_UNCERTAIN` | 8 `MOVING_IRREGULAR`, 6 `STABLE_MICRO_VIBRATION`; 6 `HAND_USE_CONFIRMED`, 5 `DESK_ACTIVE_CONFIRMED`; no `BREAK_CONFIRMED` |
| `sensor-recording-pocketsit-1782215349737.csv` | `STABLE_CANDIDATE` | No `DESK_ACTIVE_CONFIRMED`; kept as contextual negative sample |
| `sensor-recording-walk-1782215008415.csv` | `MOVING` | 5 `MOVING_PERIODIC`; 3 `MOTION_CONFIRMED` |
| `sensor-recording-walk-1782215045259.csv` | `MOVING` | 6 `MOVING_PERIODIC`; 4 `MOTION_CONFIRMED` |

## Test Coverage Added

`SedentaryRuleEngineTest` now locks the accepted real-data behavior:

- tabletop still becomes `STATIONARY_UNCERTAIN`
- all three active-desk recordings become `DESK_ACTIVE`
- both walk recordings become `MOVING`
- both hand-use recordings become `HAND_USE_UNCERTAIN` without
  `BREAK_CONFIRMED`
- pocket-sit does not become `DESK_ACTIVE`
