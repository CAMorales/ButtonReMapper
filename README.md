# ButtonReMapper (Android TV)

An installable, non-root Android TV / Google TV app that lets you test which remote-control buttons your device delivers to Android and map supported buttons to launch installed apps.

> **Important Feasibility Notice:** ButtonReMapper uses a standard Android `AccessibilityService` with key-event filtering. **Not every button on every TV remote can be captured or remapped.** Many TV manufacturers and streaming boxes intercept dedicated streaming keys (Netflix, Prime Video, Disney+, YouTube), Voice Assistant, TV Input, or Power keys in hardware or firmware before third-party apps ever see them. Always verify a button in **Test Remote Key** mode on your target device first.

---

## Architecture & Privacy Scope

- **Non-root, standard APK:** No root, no system signing, no `WRITE_SECURE_SETTINGS`, and no ADB commands required during ordinary setup.
- **Minimal AccessibilityService (`RemoteKeyAccessibilityService`):**
  - Uses `flagRequestFilterKeyEvents` / `canRequestFilterKeyEvents="true"` only.
  - Sets `canRetrieveWindowContent="false"`.
  - Does **not** read screen text, capture screenshots, collect browsing activity, or poll foreground apps to replace another app after it opens.
- **Well-formed `onKeyEvent` handling:**
  - Triggers once on `ACTION_DOWN` (`repeatCount == 0`) with a launch cooldown to avoid repeat-key storms and launch loops.
  - Consumes `ACTION_UP` and repeat `ACTION_DOWN` events **only** when the matching initial `ACTION_DOWN` was intentionally handled.
  - Passes all unmapped keys, disabled mappings, and essential navigation keys (`DPAD_*`, `BACK`, `HOME`, `POWER`) through to the system.
- **Narrow package visibility:** Manifest `<queries>` requests only `MAIN` + `LEANBACK_LAUNCHER` and `MAIN` + `LAUNCHER` activities (no `QUERY_ALL_PACKAGES`, no hard-coded streaming package names).

---

## Build & Install Instructions (TV or Emulator)

### Option A: Android Studio
1. Open `~/dev/android/ButtonReMapper` in Android Studio.
2. Let Gradle sync complete.
3. Select an **Android TV** emulator (e.g., Television 1080p, API 31+) or a networked/USB Android TV device.
4. Click **Run (`app`)**.

### Option B: Command Line + Sideload (`adb`)
1. Build the debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
   The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
2. Connect to your Android TV emulator or physical TV over USB/network ADB:
   ```bash
   # For physical TV over Wi-Fi (enable Developer Options -> USB/Network Debugging on TV):
   adb connect <TV_IP_ADDRESS>:5555
   adb devices
   ```
3. Install the APK:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
4. Launch from the TV launcher (or via `adb` for quick testing):
   ```bash
   adb shell am start -n com.example.buttonremapper/.MainActivity
   ```

---

## Setup Guide: Enabling the Accessibility Service

Android requires the user to enable Accessibility services manually in system settings:

1. Open **ButtonReMapper** from your Android TV / Google TV app row.
2. On the home screen, check the **Accessibility Key Service** card (initially **Disabled**).
3. Select **Open Accessibility Settings** (or manually open **TV Settings → Device Preferences / System → Accessibility**).
4. Under **Services** / **Downloaded services**, select **ButtonReMapper Key Service**.
5. Toggle it **On** and confirm the system permission dialog.
6. Press **Back** on your remote to return to ButtonReMapper. The status card updates automatically to **Enabled & Connected**.
7. Open **Test Remote Key**, press the remote buttons you want to check, and verify which `keyCode` values appear before adding mappings.

---

## Known Limitations

1. **Manufacturer & Firmware Key Interception (Primary Limitation):**
   - Branded app keys (Netflix, Prime Video, YouTube, Disney+, etc.), Voice Assistant / Mic, Power, TV Input, and sometimes Home are frequently handled by the TV's IR/Bluetooth receiver, vendor HAL, or system launcher before Android dispatches them to `AccessibilityService.onKeyEvent`.
   - If **Test Remote Key** detects no event when you press a button (while the service is **Enabled & Connected**), a standard non-root app cannot remap that key on that device/firmware.
2. **Key Code Collisions / Keylayout Files:**
   - Mappings are keyed by Android `KeyEvent.keyCode` (`scanCode` is also captured for diagnostics). Depending on a remote's `.kl` keylayout mapping, two different physical buttons may emit the same `keyCode`, or virtual/CEC remotes may report `scanCode = 0`.
3. **Reserved Keys Protected by Design:**
   - Essential navigation and power keys (`KEYCODE_BACK`, `KEYCODE_HOME`, `KEYCODE_POWER`, `KEYCODE_DPAD_UP/DOWN/LEFT/RIGHT/CENTER`, `KEYCODE_ENTER`) cannot be remapped so you can always navigate your TV and exit screens safely.
4. **Firmware Updates & System Settings Restrictions:**
   - Mappings are stored locally in DataStore (`button_remapper_prefs`), but manufacturer OS updates may change key dispatch behavior, revoke accessibility permissions, or restrict accessibility settings on some OEM TV firmwares.
5. **Single Press Only (Current Scope):**
   - Currently supports single press (`SINGLE_PRESS`) on `ACTION_DOWN` (`repeatCount == 0`). Long-press and double-press are intentionally deferred so single-press timing remains fast and predictable.

---

## License

This project is licensed under the [MIT License](LICENSE).

Copyright (c) 2026 ButtonReMapper Contributors
