# CallTamer Agent Guide

## App structure

- Single Android module: `:app`, application ID `pl.septicwolf818.calltamer`.
- Kotlin/Compose sources are under `app/src/main/java/pl/septicwolf818/calltamer/`. UI/ViewModels live in `ui/`, business logic in `domain/`, persistence/preferences in `data/`, and Android services/receivers in `service/`; expiry reconciliation is in `worker/`.
- `CallTamerApp` initializes notification channels, enqueues expiry reconciliation, and observes active rules to synchronize the foreground screening service.

## Behavior and data constraints

- Call screening requires the Android call-screening role. An unmatched call is allowed; an active matching rule rejects or silences it. All outcomes are recorded in local history.
- Temporary-rule expiry uses exact alarms, a receiver, reboot rescheduling, and WorkManager reconciliation. Preserve behavior across process death and reboot.
- The foreground service and its ongoing notification exist only while at least one active rule exists. Update the notification count when the active-rule count changes; remove it at zero.
- In-app notification preferences control whether CallTamer posts each notification. Android's app-wide and per-channel settings are a separate layer that can also block it. Never change channel importance or recreate channels to override the user's system settings.
- Request only permissions needed by the feature. Contacts, call-log data, rules, and history stay on-device; never commit device databases or real personal data. Use synthetic data for tests/screenshots.
- Room schema changes require a version increment and a proper migration; do not use destructive migration as a shortcut.
- Keep user-visible text in `app/src/main/res/values/strings.xml` and `values-pl/strings.xml` aligned. Preserve English/Polish language and system/light/dark theme settings.

## Build and tests

- Requirements: JDK 25+, Android SDK 37, and the Gradle wrapper version in `gradle/wrapper/gradle-wrapper.properties` (currently 9.6.1).
- Build: `./gradlew :app:assembleDebug`
- JVM tests: `./gradlew :app:testDebugUnitTest`
- Run one test: `./gradlew :app:testDebugUnitTest --tests 'pl.septicwolf818.calltamer.ui.addblock.CallLogEntryTest'`
- For Android-framework or UI behavior, verify on an AVD when practical. Report only checks actually run.

## AVD and screenshots

- Reference AVD: `Medium_Phone_API_36.0` (API 36, x86_64). Launch with `emulator -avd Medium_Phone_API_36.0 -no-audio -port 5555 -no-snapshot`; identify devices with `adb devices -l` and use the matching serial.
- AVD app data persists. `adb shell pm clear pl.septicwolf818.calltamer` deletes the local database, preferences, and runtime permissions; use only for an explicitly requested clean reset.
- For UI checks, inspect `uiautomator dump` output and tap the clickable parent bounds; capture screenshots with `screencap`. If Xiaomi/HyperOS rejects ADB input with `INJECT_EVENTS`, its separate “USB debugging (Security settings)” authorization and reboot may be required; don't bypass the device restriction.
- README screenshots must use synthetic data on the AVD, in English and light theme. Inspect each image and update its README gallery entry/caption when adding or replacing it.

## Git and promotion

- `main` is the release branch; `development` is the integration branch. Fetch and branch feature work from `origin/development`, commit focused changes, and open a PR into `development`; do not push feature work directly to `main`.
- Promote with a PR from `development` to `main` using a merge commit. After it merges, fast-forward `development` to `main` only if `origin/development` is an ancestor of `origin/main`: `git push origin origin/main:refs/heads/development`. Never force-push. Fetch and confirm `origin/main` and `origin/development` hashes match.
