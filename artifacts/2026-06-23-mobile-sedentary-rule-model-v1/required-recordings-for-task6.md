# Required Recordings For Task6

Task6 cannot run until labeled real-device recordings exist for walk and
irregular phone-use. Use the new Rules page to observe the live state while
recording, and export CSV files through the existing app recording/export flow.

## Required Sessions

Record at least these four sessions:

| Label | Target Duration | Phone Placement / Action | Purpose |
|---|---:|---|---|
| `walk_carry` | 60-120 seconds | Carry the phone normally while walking continuously. | Validate `MOVING_PERIODIC`, `MOTION_CONFIRMED`, and break-like motion thresholds. |
| `phone_use_irregular` | 60-120 seconds | Stay seated or standing still; pick up, rotate, tap, and use the phone without walking. | Separate irregular hand-use from walking and confirm it does not emit `BREAK_CONFIRMED`. |
| `desk_active_computer_operation` | 60-120 seconds | Place phone still on the desk while typing and using mouse/trackpad. | Re-check tabletop micro-vibration after Rules page implementation. |
| `idle_no_contact` | 60-120 seconds | Place phone still on the same desk with no contact and no typing/mouse activity. | Re-check still tabletop baseline after Rules page implementation. |

## File Placement

Put exported CSV files under `artifacts/recordings/`.

Use filenames that preserve the label, for example:

- `sensor-recording-walk-carry-YYYYMMDD-HHMM.csv`
- `sensor-recording-phone-use-irregular-YYYYMMDD-HHMM.csv`
- `sensor-recording-desk-active-computer-operation-YYYYMMDD-HHMM.csv`
- `sensor-recording-idle-no-contact-YYYYMMDD-HHMM.csv`

## Notes To Capture

For each file, record these notes in the commit message, a nearby markdown
note, or the filename when practical:

- device model
- phone placement or carry style
- desk and room context for tabletop sessions
- whether the Rules page showed `MOVING`, `HAND_USE_UNCERTAIN`,
  `DESK_ACTIVE`, or `STATIONARY_UNCERTAIN`
- accidental taps, bumps, pauses, or interruptions

## Task6 Analysis Entry Criteria

Continue RLCR task6 only after the repository has:

1. at least one `walk_carry` CSV
2. at least one `phone_use_irregular` CSV
3. at least one `desk_active_computer_operation` CSV
4. at least one `idle_no_contact` CSV

Then run the task6 analyze step through the Humanize/Codex route required by
the plan, compare feature ranges and emitted observations/events, and tune only
centralized `SedentaryRuleConfig.default()` values if the real data supports a
change.
