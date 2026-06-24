# Cold-Start Hand-Use State Machine Verification

## Context

Rules-page real-device smoke testing showed that startup could remain in
`UNKNOWN` even after hand-use evidence appeared. The root cause was that
`HAND_USE_CONFIRMED` was ignored when the current sedentary state was
`UNKNOWN`.

## Change

- Added a regression test for cold-start irregular hand-use windows.
- Allowed `UNKNOWN + HAND_USE_CONFIRMED` to transition to
  `HAND_USE_UNCERTAIN`.

## Verification

### Red Test

Command:

```text
JAVA_HOME=/home/ronghua/.cache/codex-jdks/jdk-17 ANDROID_HOME=/home/ronghua/.cache/android-sdk ./gradlew :app:testDebugUnitTest --tests com.cory.gyroscope2sitting.domain.SedentaryRuleEngineTest.coldStartHandUseWindowsBecomeHandUseUncertain
```

Result:

```text
FAILED
SedentaryRuleEngineTest > coldStartHandUseWindowsBecomeHandUseUncertain FAILED
java.lang.AssertionError at SedentaryRuleEngineTest.kt:233
```

### Green Test

Command:

```text
JAVA_HOME=/home/ronghua/.cache/codex-jdks/jdk-17 ANDROID_HOME=/home/ronghua/.cache/android-sdk ./gradlew :app:testDebugUnitTest --tests com.cory.gyroscope2sitting.domain.SedentaryRuleEngineTest.coldStartHandUseWindowsBecomeHandUseUncertain
```

Result:

```text
BUILD SUCCESSFUL
```

### Rule Engine Regression

Command:

```text
JAVA_HOME=/home/ronghua/.cache/codex-jdks/jdk-17 ANDROID_HOME=/home/ronghua/.cache/android-sdk ./gradlew :app:testDebugUnitTest --tests com.cory.gyroscope2sitting.domain.SedentaryRuleEngineTest
```

Result:

```text
BUILD SUCCESSFUL
```

### Full Local Gates

Command:

```text
JAVA_HOME=/home/ronghua/.cache/codex-jdks/jdk-17 ANDROID_HOME=/home/ronghua/.cache/android-sdk ./gradlew test
```

Result:

```text
BUILD SUCCESSFUL
```

Command:

```text
JAVA_HOME=/home/ronghua/.cache/codex-jdks/jdk-17 ANDROID_HOME=/home/ronghua/.cache/android-sdk ./gradlew assembleDebug
```

Result:

```text
BUILD SUCCESSFUL
```
