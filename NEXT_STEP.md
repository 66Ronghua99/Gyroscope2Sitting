# Next Step

P0: Real-device smoke test
`app/build/outputs/apk/debug/app-debug.apk`.

Checklist:

1. Install and open the debug APK on an Android phone.
2. Confirm Live mode shows the supported sensors available on that phone.
3. Move/rotate the phone and confirm charts update.
4. Tap Record, move/rotate the phone, tap Stop, then export CSV.
5. Open the exported CSV in Replay mode.
6. Move the time-window slider and cursor slider; confirm charts and cursor
   values update.
7. Report any crash, blank chart, missing sensor, export/import issue, or UI
   overlap with the phone model and Android version.
