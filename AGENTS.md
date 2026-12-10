# CallTamer Agent Guide

## Project at a glance

CallTamer is an offline-first Android call-screening app. It lets people block a
number temporarily or permanently, either rejecting calls or letting them ring
silently. Active rules and handled-call history are stored locally on the
device. The app does not upload contacts, phone numbers, rules, or call history.

This is a single-module Android project. The Android app ID is
`pl.septicwolf818.calltamer`. It uses Kotlin, Jetpack Compose, Material 3,
Navigation Compose, Hilt, Room, Coroutines/Flow, and WorkManager.

## Important behavior and constraints

- Android must grant CallTamer the call-screening role before the system will
  use its `CallScreeningService`. Do not imply that installing the app alone
  enables call screening.
- An active matching rule either rejects a call or silences it. A call with no
  matching rule is allowed. All three outcomes are recorded in call history.
- Temporary rules have an expiry time. Expiry handling depends on the alarm,
  receiver, reconciliation worker, and persistent foreground-service lifecycle.
  Changes to these paths must preserve behavior across process death and reboot.
- Call screening, contacts, and call-log access are Android permission/role
  boundaries. Request only the permissions needed for a feature, and keep
  contacts and call-log data on-device.
- The Room database is local (`calltamer.db`). Never commit a device database,
  real phone number, contact, or call-history entry. Use synthetic data on an
  emulator for screenshots and tests.
- Room schema changes require a database version increment and a proper
  migration. Do not use destructive migration as a shortcut.
- Keep user-visible text in Android string resources. English is the default in
  `res/values/strings.xml`; Polish translations live in
  `res/values-pl/strings.xml`. Keep resource keys and meaning aligned.
- Preserve the selectable system/light/dark theme and English/Polish language
  settings when changing UI or preferences.

## Project map

All Kotlin application code is under
`app/src/main/java/pl/septicwolf818/calltamer/`.

- `ui/` — Compose screens, navigation, screen state, and formatting.
  - `home/`, `addblock/`, `blockdetail/`, `history/`, `settings/`, and
    `onboarding/` contain feature screens and their ViewModels.
  - `CallTamerNavHost.kt` and `Screen.kt` define app navigation.
  - `theme/` contains the Compose theme, colors, and typography.
- `domain/` — number normalization, expiry calculations/scheduling, and contact
  name/suggestion helpers. Keep business rules out of composables.
- `data/model/` — block type, behavior, and call-action enums.
- `data/local/` — Room database, entities, DAOs, and enum converters.
- `data/repository/` — repository interfaces and Room-backed implementations.
- `data/preferences/` — theme and language settings.
- `service/` — Android call-screening service, foreground service, receivers,
  and notification helpers.
- `worker/` — background reconciliation work.
- `app/src/main/res/` — Android resources, including English and Polish strings,
  themes, icons, and locale configuration.
- `screenshots/` — README screenshots. The README contains the gallery and
  captions; update both when adding or replacing screenshots.
- `gradle/libs.versions.toml` — centralized plugin and dependency versions.

## Build and verification

Requirements are Java 25+, Android SDK 37, and the Gradle version in
`gradle/wrapper/gradle-wrapper.properties` (currently documented as Gradle
9.6.1 in the README).

Run commands from the repository root:

```sh
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Run the unit tests relevant to the change; the project currently has test
dependencies but no checked-in `app/src/test` or `app/src/androidTest` sources.
For UI or Android-framework behavior, verify on an AVD when practical. Do not
claim a test or emulator check that was not actually run.

## UI, localization, and screenshot work

- Follow the surrounding Compose/Material 3 patterns. Keep screen rendering in
  composables and state/business operations in the relevant ViewModel or domain
  class.
- Use `stringResource(...)` for UI text; add matching English and Polish
  resources for new user-facing strings.
- Capture README screenshots from the running app on an AVD, in English and
  light theme, using synthetic data. Verify each PNG itself before committing:
  check the page title and visible content match the intended screenshot, and
  check the README points to that exact file.
- CallTamer's in-app history is stored in Room. The “From recent calls” picker
  reads Android's separate call-log provider. Seed the correct emulator data
  source for the screen being demonstrated; never confuse the two.

## Git and promotion flow

The remote branches have distinct roles:

- `main` is the release/canonical branch.
- `development` is the integration branch for completed feature work.
- `feature/<short-description>` branches are based on the latest
  `origin/development`.

Use this flow:

1. Fetch and branch from `origin/development`.
2. Make a focused change and commit with a clear message (for example,
   `fix: ...`, `docs: ...`, or `chore: ...`).
3. Open a PR from the feature branch into `development`; do not push feature
   work directly to `main`.
4. When development is ready for release, open a promotion PR from
   `development` into `main` and merge it using the repository's merge-commit
   convention.
5. After the promotion, make the branch refs identical with a **fast-forward
   update of `development` to `main`**. Do not create a `main` → `development`
   merge PR for this: that adds another sync-only commit and leaves the branch
   tips different.

After fetching, the fast-forward is appropriate only when `development` is an
ancestor of `main` (and has not advanced since the promotion):

```sh
git fetch origin
git merge-base --is-ancestor origin/development origin/main
git push origin origin/main:refs/heads/development
```

The push is intentionally non-forced. If it is rejected by branch protection
or because `development` has new commits, stop and resolve that explicitly;
never force-push either shared branch to make the counts look clean. Confirm
the result with:

```sh
git fetch origin
git rev-parse origin/main origin/development
```

The two hashes should match immediately after promotion synchronization.
