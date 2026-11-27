# Testing Guide - Android Focus Lock

This document outlines the testing strategy, automated test suites, physical device verification procedures, and edge-case handling.

---

## 1. Automated Unit Testing

The repository contains focused unit tests covering core business logic, converters, state machines, and edge cases.

### Running Unit Tests
```bash
./gradlew testDebugUnitTest
```

### Automated Test Coverage

| Test Class | Focus Area | Key Verifications |
|---|---|---|
| `DeviceOwnerDetectionAndPrivilegeTest` | DPC Security & Failures | Verifies privileged operations fail immediately when not DO; prevents pretending DO status is present. |
| `AllowlistValidatorTest` | App Validation Engine | Discards non-launchable or uninstalled packages; automatically includes self package. |
| `MissingAndUninstalledAppsTest` | Edge-Case Robustness | Simulates an app being uninstalled after selection; verifies graceful degradation without crash. |
| `FocusSessionTest` | Absolute Timestamps | Validates `isExpired`, `remainingMillis`, `elapsedMillis`, and progress ratios. |
| `SessionLifecycleAndStateTest` | State Transitions | Verifies transitions (`ACTIVE` -> `COMPLETED`, `ACTIVE` -> `CANCELLED`) and statistics calculations. |
| `SessionReconciliationTest` | Expiry Detection | Verifies expired vs active sessions are accurately detected on resume. |
| `RebootRecoveryEngineTest` | Device Reboot Recovery | Verifies behavior when phone reboots after expiry or during active countdown. |
| `LockTaskFeaturesConfigTest` | Lock Task System Features | Validates feature flag bitmasks (system info, global actions, notifications) across API levels. |
| `ConvertersTest` | Room Persistence | Verifies serialization and deserialization of package lists and status enums. |

---

## 2. Physical Device Testing Matrix

To thoroughly verify hardware-level kiosk behavior, execute the following manual tests on a provisioned physical Android device.

### Test 1: Device Owner Detection
1. Install the APK on an unprovisioned phone.
2. Launch the app and verify the badge indicates **"Device Owner Not Active"**.
3. Attempt to start a session. Verify that the app blocks the attempt and directs the user to the provisioning setup screen.
4. Run the ADB provisioning command.
5. Tap **"Re-check Device Owner Status"**. Verify the badge turns green (**"Device Owner Active"**).

### Test 2: Lock Task Kiosk Confinement
1. Start a 15-minute session with only **Phone** and **Calculator** permitted.
2. Verify the device enters **Lock Task Mode** immediately without system dialog prompts.
3. Attempt to:
   - Swipe up for home / back gestures.
   - Pull down the notification shade.
   - Open recent apps overview.
4. **Expected Result**: Gestures are disabled; the user remains strictly in the Focus Lock kiosk.

### Test 3: Permitted App Launching
1. While in the active kiosk, tap **Calculator**.
2. **Expected Result**: Calculator opens normally within Lock Task mode.
3. Tap Back until returning to Focus Lock.
4. **Expected Result**: Returns cleanly to the active countdown screen.

### Test 4: Emergency Calling & Incoming Calls
1. While in the active kiosk, tap **"Emergency Phone Call"**.
2. **Expected Result**: The system dialer opens and allows dialing emergency numbers.
3. Receive an incoming call from another phone.
4. **Expected Result**: The incoming call heads-up screen or full-screen call activity displays, allowing the call to be answered. When hung up, the user returns to the kiosk.

### Test 5: Alarm Functionality
1. Set a standard device clock alarm for 2 minutes in the future.
2. Start an active focus session.
3. **Expected Result**: When the alarm time arrives, the alarm sounds and displays the dismissal dialog cleanly over the kiosk window.

### Test 6: Absolute Expiry & Automatic Exit
1. Start a 2-minute focus session.
2. Observe the countdown timer and progress bar on screen and in the persistent notification.
3. Put the device to sleep (screen off).
4. Wait 2 minutes for the session to expire.
5. Wake the screen.
6. **Expected Result**: The exact alarm has fired. The device has stopped Lock Task Mode. The screen displays the **Completion** view with focus time summary, and normal device access is fully restored.

### Test 7: Device Reboot During Active Session
1. Start a 30-minute focus session.
2. Power off or restart the device (`adb reboot`).
3. Unlock the device after boot.
4. **Expected Result**: `BootCompletedReceiver` triggers. The app restores Lock Task Mode, reschedules the remaining time, and re-engages the active countdown dashboard.

### Test 8: Device Reboot After Session Expired
1. Start a 2-minute focus session.
2. Power off the phone immediately.
3. Wait 5 minutes (allowing the session to expire while powered off).
4. Power on the phone.
5. **Expected Result**: `BootCompletedReceiver` detects that `now > expiryTimestamp`. It marks the session `COMPLETED`, clears the allowlist, lifts restrictions, and normal device access is restored without trapping the user.

