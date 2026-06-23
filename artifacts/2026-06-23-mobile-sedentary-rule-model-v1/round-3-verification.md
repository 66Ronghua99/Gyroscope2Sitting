# Round 3 Verification

## Scope

Round 3 analyzed the newly collected real-device recordings, tuned the rule
engine from those recordings, and added replay tests for accepted walk,
hand-use, active-desk, desk-still, and pocket-sit behavior.

## TDD Evidence

Focused test after adding real-recording expectations and before production
rule changes:

```bash
GRADLE_USER_HOME=/tmp/codex-gradle \
JAVA_HOME=/home/ronghua/.cache/codex-jdks/jdk-17 \
ANDROID_HOME=/home/ronghua/.cache/android-sdk \
./gradlew :app:testDebugUnitTest --tests com.cory.gyroscope2sitting.domain.SedentaryRuleEngineTest
```

Result: `BUILD FAILED` as expected.

Expected failures:

- `replayHandUseRecordingsBecomeHandUseUncertainWithoutBreak`
- `defaultConfigUsesTunableV1WindowAndAggregationCounts`
- `replayPocketSitRecordingDoesNotBecomeDeskActive`

Focused test after tuning:

```bash
GRADLE_USER_HOME=/tmp/codex-gradle \
JAVA_HOME=/home/ronghua/.cache/codex-jdks/jdk-17 \
ANDROID_HOME=/home/ronghua/.cache/android-sdk \
./gradlew :app:testDebugUnitTest --tests com.cory.gyroscope2sitting.domain.SedentaryRuleEngineTest
```

Result: `BUILD SUCCESSFUL`.

## Full Gates

```bash
GRADLE_USER_HOME=/tmp/codex-gradle \
JAVA_HOME=/home/ronghua/.cache/codex-jdks/jdk-17 \
ANDROID_HOME=/home/ronghua/.cache/android-sdk \
./gradlew test
```

Result: `BUILD SUCCESSFUL`.

```bash
GRADLE_USER_HOME=/tmp/codex-gradle \
JAVA_HOME=/home/ronghua/.cache/codex-jdks/jdk-17 \
ANDROID_HOME=/home/ronghua/.cache/android-sdk \
./gradlew assembleDebug
```

Result: `BUILD SUCCESSFUL`.

```bash
git diff --check
```

Result: passed with no whitespace errors.

## Real-Device Smoke Note

The repository now contains new real-device exported CSV recordings from the
app recording flow. No separate screenshot/manual UI-smoke artifact was added
in this round.

## Round 4 Evidence Refresh

Round 4 added the required Humanize ask-codex analysis route evidence and
completed the missing AC-3 analysis fields. No production code changed in round
4.

Ask-codex artifacts:

- `artifacts/2026-06-23-mobile-sedentary-rule-model-v1/round-4-task6-ask-codex-prompt.md`
- `artifacts/2026-06-23-mobile-sedentary-rule-model-v1/round-4-task6-ask-codex-analysis.md`

Focused replay test:

```bash
GRADLE_USER_HOME=/tmp/codex-gradle \
JAVA_HOME=/home/ronghua/.cache/codex-jdks/jdk-17 \
ANDROID_HOME=/home/ronghua/.cache/android-sdk \
./gradlew :app:testDebugUnitTest --tests com.cory.gyroscope2sitting.domain.SedentaryRuleEngineTest
```

Result: `BUILD SUCCESSFUL`.

Full test:

```bash
GRADLE_USER_HOME=/tmp/codex-gradle \
JAVA_HOME=/home/ronghua/.cache/codex-jdks/jdk-17 \
ANDROID_HOME=/home/ronghua/.cache/android-sdk \
./gradlew test
```

Result: `BUILD SUCCESSFUL`.

Build:

```bash
GRADLE_USER_HOME=/tmp/codex-gradle \
JAVA_HOME=/home/ronghua/.cache/codex-jdks/jdk-17 \
ANDROID_HOME=/home/ronghua/.cache/android-sdk \
./gradlew assembleDebug
```

Result: `BUILD SUCCESSFUL`.

Whitespace:

```bash
git diff --check
```

Result: passed with no whitespace errors.
