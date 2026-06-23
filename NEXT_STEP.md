# Next Step

P0: Collect a larger labeled tabletop validation dataset before designing
sitting inference.

Checklist:

1. Keep phone placement, desk, computer, and room conditions fixed.
2. Record at least 5 no-contact idle sessions and 5 computer-operation sessions.
3. Make each session 60-120 seconds so the middle segment remains useful after
   trimming start/end tap artifacts.
4. Label each file with condition, phone placement, activity type, and notes
   about accidental desk contact.
5. Re-run the `artifacts/recordings-analysis/` comparison and decide whether to
   write a frozen spec for a sitting-inference feature.
