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

## AVD and ADB UI

- Reference AVD: `Medium_Phone_API_36.0` (API 36, x86_64). Launch with `emulator -avd Medium_Phone_API_36.0 -no-audio -port 5555 -no-snapshot`. Choose the serial from `adb devices -l`; with `-port 5555`, it is `emulator-5555`.
- Set `SERIAL` to the chosen device and `PKG=pl.septicwolf818.calltamer`. Wait for boot, then start/restart without clearing data:
  ```sh
  SERIAL=emulator-5555
  PKG=pl.septicwolf818.calltamer
  adb -s "$SERIAL" shell getprop sys.boot_completed # wait for 1
  adb -s "$SERIAL" shell am force-stop "$PKG"
  adb -s "$SERIAL" shell am start -n "$PKG/.MainActivity"
  ```
- Touch/swipe input uses screen-pixel coordinates; `input text` uses `%s` for spaces. Tap clickable-parent centers from the UI dump, then verify the result:
  ```sh
  adb -s "$SERIAL" shell input tap X Y
  adb -s "$SERIAL" shell input text '14155550124'
  adb -s "$SERIAL" shell input swipe X1 Y1 X2 Y2 MS
  adb -s "$SERIAL" shell input keyevent KEYCODE_BACK
  ```
- Dump/pull the accessibility tree and derive taps from clickable parent bounds (Compose text is often a child, not the clickable node):
  ```sh
  adb -s "$SERIAL" shell uiautomator dump /sdcard/window.xml
  adb -s "$SERIAL" pull /sdcard/window.xml /tmp/opencode/window.xml
  ```
  ```python
  import re
  import xml.etree.ElementTree as ET

  root = ET.parse("/tmp/opencode/window.xml").getroot()
  for node in root.iter("node"):
      if node.get("clickable") != "true" and node.get("checkable") != "true":
          continue
      labels = [
          child.get("text") or child.get("content-desc")
          for child in node.iter("node")
          if child.get("text") or child.get("content-desc")
      ]
      bounds = node.get("bounds")
      coords = list(map(int, re.findall(r"\d+", bounds or "")))
      center = ((coords[0] + coords[2]) // 2, (coords[1] + coords[3]) // 2) if len(coords) == 4 else None
      print(labels, bounds, center, "checked=" + node.get("checked", "false"))
  ```
- CallTamer's in-app history is Room (`block_history`); the “recent calls” picker reads Android's separate call-log provider. Seed the source used by the screen under test.
- Capture and inspect screenshots with `adb -s "$SERIAL" shell screencap -p /sdcard/screen.png` and `adb -s "$SERIAL" pull /sdcard/screen.png /tmp/opencode/screen.png`. README screenshots use synthetic data, English, and light theme; update the gallery link/caption with each changed image.
- AVD data persists. `adb -s "$SERIAL" shell pm clear "$PKG"` deletes the database, preferences, and runtime permission grants; use only for an explicitly requested clean reset. On Xiaomi/HyperOS, `input` may fail with `INJECT_EVENTS`; the separate “USB debugging (Security settings)” authorization and reboot may be required. Do not bypass that restriction.

## Room data on a test device

- Room uses `databases/calltamer.db` (`block_rules`, `block_history`). Prefer the app UI or repository/DAO test fixtures. Directly inserting active rules bypasses expiry-alarm scheduling and foreground-service synchronization.
- For a debug AVD, `run-as` can export the DB. The AVD shell may lack `sqlite3`; stop the app, list/copy the DB and any WAL beside it, then inspect the copy with host Python:
  ```sh
  adb -s "$SERIAL" shell am force-stop "$PKG"
  adb -s "$SERIAL" shell run-as "$PKG" ls databases
  adb -s "$SERIAL" exec-out run-as "$PKG" cat databases/calltamer.db > /tmp/opencode/calltamer.db
  # If ls shows a WAL, also run:
  adb -s "$SERIAL" exec-out run-as "$PKG" cat databases/calltamer.db-wal > /tmp/opencode/calltamer.db-wal
  ```
  ```python
  import sqlite3
  import time

  db = sqlite3.connect("/tmp/opencode/calltamer.db")
  print(db.execute(
      "SELECT name, sql FROM sqlite_master WHERE type='table' ORDER BY name"
  ).fetchall())
  # Optional history-only synthetic fixture on this disposable copy:
  # db.execute(
  #     "INSERT INTO block_history "
  #     "(phoneNumberNormalized, contactName, timestamp, ruleId, action) "
  #     "VALUES (?, ?, ?, NULL, ?)",
  #     ("14155550124", "Synthetic caller", int(time.time() * 1000), "ALLOWED"),
  # )
  # db.commit()
  # db.execute("PRAGMA wal_checkpoint(TRUNCATE)")
  # db.execute("PRAGMA journal_mode=DELETE")
  db.close()
  ```
- If you uncomment the fixture, commit and checkpoint it before closing. To install that modified copy on a disposable AVD only, push it to `/data/local/tmp`, remove stale sidecars, copy it into the app sandbox, then relaunch:
  ```sh
  adb -s "$SERIAL" push /tmp/opencode/calltamer.db /data/local/tmp/calltamer.db
  adb -s "$SERIAL" shell run-as "$PKG" rm -f databases/calltamer.db-wal databases/calltamer.db-shm
  adb -s "$SERIAL" shell run-as "$PKG" cp /data/local/tmp/calltamer.db databases/calltamer.db
  adb -s "$SERIAL" shell rm /data/local/tmp/calltamer.db
  adb -s "$SERIAL" shell am start -n "$PKG/.MainActivity"
  ```
- Never edit a live personal-device DB or commit a database, contact, number, or history row. `pm clear` is a full destructive reset; use only when explicitly requested.

## Git and promotion

- `main` is the release branch; `development` is the integration branch. Fetch and branch feature work from `origin/development`, commit focused changes, and open a PR into `development`; do not push feature work directly to `main`.
- Promote with a PR from `development` to `main` using a merge commit. After it merges, fast-forward `development` to `main` only if `origin/development` is an ancestor of `origin/main`: `git push origin origin/main:refs/heads/development`. Never force-push. Fetch and confirm `origin/main` and `origin/development` hashes match.
