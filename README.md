# Android Focus Lock

**Native Kotlin Dual-Engine Focus Application: Standard Soft Lock & Hardware Kiosk**

Android Focus Lock is a native Android application designed to provide distraction-free digital environments for deep work. It features a versatile **Hybrid Lock System**:
1. **Standard Mode (Soft Lock) 🟢**: Works immediately on personal devices with active accounts. Combines Android Screen Pinning with a real-time foreground app interceptor powered by `UsageStatsManager`. **Requires zero ADB commands, zero account removal, and zero factory resets.**
2. **Strict Mode (Hardware Kiosk) 🔒**: Leverages Android Enterprise Device Policy Controller (DPC) capabilities and **Lock Task Mode** for corporate or dedicated test devices where home gestures, status bars, and settings are fully locked down at the hardware level.

---

## Key Features

1. **Hybrid Dual-Engine Focus Architecture**:
   - **Standard Mode (Soft Lock)**: Instantly usable on any user device with 50+ personal/work accounts active. Engages Android Screen Pinning and monitors foreground app transitions, instantly redirecting unapproved app launches back to the focus screen.
   - **Strict Mode (Hardware Kiosk)**: Uses native `DevicePolicyManager.setLockTaskPackages()` and `startLockTask()` for unbypassable kiosk locking on provisioned devices.

2. **Hardware-Grade Application Restrictions**:
   - In Strict Mode: Prevents bypass through navigation gestures, recent apps, notifications, or launcher switching.
   - In Standard Mode: Continually guards the foreground, preventing access to distraction apps without requiring root or device wipe.

2. **Dynamic Application Discovery & Essential Defaults**:
   - Queries installed launchable applications dynamically without hardcoding OEM package names.
   - Categorizes system vs. user apps and detects essential tools: **Phone, Clock, Messages, Calendar, Contacts, and Calculator**.
   - Validates package existence and launcher activities before applying restriction policies.
   - Guarantees the host focus app remains in the allowlist to present the countdown kiosk.

3. **Persistent Session Engine & Absolute Expiry**:
   - Persists session state in Room with absolute timestamps (`expiryTimestamp = now + duration`).
   - Immune to activity recreation, process death, background service interruptions, and device reboots.
   - Exact alarm scheduling via `AlarmManager.setExactAndAllowWhileIdle()` to reliably wake the device from deep doze.
   - Persistent foreground service (`FocusLockService`) providing real-time notification countdown.

4. **Reboot Recovery & Reconciliation**:
   - Automatically detects reboots via `BootCompletedReceiver`.
   - If the session expired while powered off: safely cleans up restrictions, clears allowlists, and marks completed.
   - If the session is still active: restores Lock Task package allowlists, reschedules alarms, and relaunches the kiosk dashboard.

5. **Essential Safety Preserved**:
   - Emergency calling via native dialer (`ACTION_DIAL`) is accessible.
   - Power menu / emergency global actions and status bar battery/clock indicators are configurable.
   - Preserves Device Owner status upon session completion (never factory resets or strips management).

6. **Minimalist Material 3 UI**:
   - Clean, neutral color scheme (slate grays, white, black) with zero distracting animations or excessive cards.
   - Built 100% with Jetpack Compose and Material 3 across 10 dedicated functional screens.

---

## Technology Stack

- **Language**: Kotlin 2.1+
- **UI Framework**: Jetpack Compose with Material 3
- **Architecture**: MVVM with Repository Pattern
- **Device Management**: Android Enterprise `DevicePolicyManager`, `DeviceAdminReceiver`, Lock Task Mode
- **Persistence**: Room Database (with TypeConverters)
- **Preferences**: Jetpack DataStore Preferences
- **Concurrency**: Kotlin Coroutines & Flow
- **Background Execution**: `AlarmManager` (Exact Alarms), Foreground Services, `WorkManager`
- **Build System**: Android Gradle Plugin 9.2.1, Gradle 9.4.1, JDK 21

---

## 10 Dedicated Screens

1. **Onboarding**: Introduction to hardware kiosk restrictions and focus goals.
2. **Device Provisioning Instructions**: Live Device Owner status check, one-click copyable ADB setup commands, and QR guide.
3. **Home Dashboard**: Status banner, quick duration selector, permitted apps counter, and fast session start.
4. **Application Selection**: Search, categorization (Essential, User, System), quick-select presets, and package toggles.
5. **Focus Duration Selection**: Presets (15m, 25m, 45m, 1h, 2h, 3h) plus custom hour/minute stepper with end-time preview.
6. **Session Confirmation**: Pre-flight review of allowed apps, duration, expiry timestamp, and Device Owner verification check.
7. **Active Focus Session**: Locked kiosk dashboard featuring large prominent countdown timer, progress ring, launchable grid of approved applications, and emergency dialer.
8. **Session Completion**: Summary of focus time achieved and notification that restrictions have been lifted.
9. **Focus Statistics**: Historical logs, total sessions completed, total focus hours, and completion rate from Room.
10. **Settings**: Lock Task system feature toggles (system info, notifications, global actions), default duration preferences, and DPC unprovisioning instructions.

---

## Building & Running

### Requirements
- Android Studio Ladybug / Meerkat (or newer)
- JDK 21
- Android SDK 35 (minSdk 24)

### Commands
```bash
# Build the Debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest
```

The compiled APK will be located at:
`app/build/outputs/apk/debug/app-debug.apk`

---

## Documentation Links

- [Architecture Documentation](file:///Users/macbook/AndroidStudioProjects/MyPhoneLock/ARCHITECTURE.md)
- [Provisioning Guide (ADB & QR)](file:///Users/macbook/AndroidStudioProjects/MyPhoneLock/PROVISIONING.md)
- [Testing & Edge Cases Guide](file:///Users/macbook/AndroidStudioProjects/MyPhoneLock/TESTING.md)
- [Permissions & Compatibility](file:///Users/macbook/AndroidStudioProjects/MyPhoneLock/PERMISSIONS_AND_COMPATIBILITY.md)

